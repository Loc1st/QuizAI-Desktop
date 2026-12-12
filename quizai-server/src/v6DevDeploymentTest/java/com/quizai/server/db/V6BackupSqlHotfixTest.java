package com.quizai.server.db;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;

/** SQL type regression and native PowerShell error handling; no PostgreSQL connection. */
@EnabledOnOs(OS.WINDOWS)
class V6BackupSqlHotfixTest {
    @TempDir Path temporary;

    @Test void deployedVarcharVersionsAreComparedAsExplicitTextArrays() throws Exception {
        String source=Files.readString(Path.of("Backup-V2DevForV6.ps1"));
        assertTrue(Pattern.compile("array_agg\\(version::text\\s+ORDER BY installed_rank\\)\\s*=\\s*ARRAY\\['1','2','3','4','5'\\]::text\\[\\]",Pattern.CASE_INSENSITIVE).matcher(source).find(),
                "Flyway version is varchar: both sides must explicitly be text[] to avoid PostgreSQL42883");
        // Check every operator script, including future copied preflight queries.
        try(var files=Files.walk(Path.of("."),2)) {
            for(Path file:files.filter(p->p.toString().endsWith(".ps1")).toList()) {
                assertFalse(Pattern.compile("array_agg\\(version\\s+ORDER BY[^)]*\\)\\s*(?:=|<>|IS DISTINCT FROM)\\s*ARRAY\\[",Pattern.CASE_INSENSITIVE).matcher(Files.readString(file)).find(),file.toString());
            }
        }
    }

    @Test void nativePsqlErrorReportsStateAndArrayTypesWithoutPrivateDetails() throws Exception {
        run("""
                $PostgresBin=Join-Path $env:HARNESS_DIR 'tools'
                New-Item -ItemType Directory -Path $PostgresBin | Out-Null
                Add-Type -OutputType ConsoleApplication -OutputAssembly (Join-Path $PostgresBin 'psql.exe') -TypeDefinition @'
                public class FixturePsql {
                    public static int Main(string[] args) {
                        if (System.Array.IndexOf(args, "VERBOSITY=verbose") < 0) return 91;
                        if (System.Array.IndexOf(args, "ON_ERROR_STOP=1") < 0) return 92;
                        System.Console.Error.WriteLine("ERROR:  42883: operator does not exist: character varying[] = text[]");
                        System.Console.Error.WriteLine("DETAIL: fixture-private-value");
                        return 3;
                    }
                }
                '@
                $directory=$env:HARNESS_DIR; $stem='native-fixture'
                $held=$false
                try {$null=Invoke-BackupReadOnlyPsql 'BEGIN READ ONLY; SELECT 1; ROLLBACK;' 'identity'}
                catch {
                    $message=$_.Exception.Message
                    if($message -notlike '*SQLSTATE=42883*' -or -not $message.Contains('operator does not exist: character varying[] = text[]')){throw 'Root cause not surfaced'}
                    if($message.Contains('fixture-private-value')){throw 'Private stderr leaked'}
                    $held=$true
                }
                if(-not $held){throw 'Native SQL failure was accepted'}
                Write-Output 'NATIVE_SQL_DIAGNOSTIC_PASS'
                ""","NATIVE_SQL_DIAGNOSTIC_PASS");
    }

    @Test void unknownAndAuthenticationSqlFailuresDoNotExposePayloads() throws Exception {
        run("""
                foreach($state in @('28P01','23505')) {
                    $file=Join-Path $env:HARNESS_DIR ($state+'.txt')
                    ('ERROR:  '+$state+': fixture-private-value') | Set-Content -LiteralPath $file -Encoding Unicode
                    $message=Format-BackupSqlFailure 'fingerprint' 3 $file
                    if($message -notlike ('*SQLSTATE='+$state+'*') -or $message.Contains('fixture-private-value')){throw 'Unsafe or missing SQL diagnostics'}
                }
                Write-Output 'REDACTED_SQL_DIAGNOSTIC_PASS'
                ""","REDACTED_SQL_DIAGNOSTIC_PASS");
    }

    private void run(String scenario,String marker) throws Exception {
        Path script=temporary.resolve("fixture.ps1"),output=temporary.resolve("output.txt");
        Files.writeString(script,"""
                $ErrorActionPreference='Stop'
                Set-StrictMode -Version Latest
                $tokens=$null;$errors=$null
                $ast=[System.Management.Automation.Language.Parser]::ParseFile($env:BACKUP_SCRIPT,[ref]$tokens,[ref]$errors)
                if($errors.Count){throw 'PowerShell5.1 parse failure'}
                foreach($name in @('Format-BackupSqlFailure','Invoke-BackupReadOnlyPsql')) {
                    $functions=@($ast.FindAll({param($node) $node -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $node.Name -eq $name},$true))
                    if($functions.Count -ne 1){throw ('Missing SQL diagnostic function: '+$name)}
                    Invoke-Expression $functions[0].Extent.Text
                }
                """+scenario);
        var pb=new ProcessBuilder("powershell.exe","-NoLogo","-NoProfile","-NonInteractive","-ExecutionPolicy","Bypass","-File",script.toString());
        pb.environment().put("BACKUP_SCRIPT",Path.of("Backup-V2DevForV6.ps1").toAbsolutePath().toString());
        pb.environment().put("HARNESS_DIR",temporary.toString());
        for(String key:new String[]{"PGPASSWORD","QUIZAI_V2_DEV_DB_PASSWORD","QUIZAI_V2_TEST_DB_PASSWORD","QUIZAI_CLASS_JOIN_CODE_KEY"})pb.environment().remove(key);
        var p=pb.redirectErrorStream(true).redirectOutput(output.toFile()).start();
        if(!p.waitFor(30,TimeUnit.SECONDS)){p.destroyForcibly();fail("Offline native fixture timed out");}
        String text=Files.readString(output);assertEquals(0,p.exitValue(),text);assertTrue(text.contains(marker),text);assertFalse(text.contains("fixture-private-value"),text);
    }
}
