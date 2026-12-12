package com.quizai.server.v2.foundation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** PowerShell 5.1 helper fixtures only. Never prompts for credentials or connects to PostgreSQL. */
@EnabledOnOs(OS.WINDOWS)
class V2ReadinessDiagnosticsScriptTest {
    @TempDir Path temp;

    @Test void v5CatalogReportsTheThreeExactSourceGuardFailures() throws Exception {
        run("""
                $versions=@('1','2','3','4','5')
                $actual.counts.ck=62
                $history=@(1..5 | ForEach-Object { [pscustomobject]@{version=[string]$_;type='SQL';script=('V'+$_+'.sql');checksum=$_;success=$true} })
                $result=Compare-ReadinessContract $actual $history $contract $migrations
                if (($result.FailedSourceGuards -join ',') -ne 'INTEGRITY_OBJECTS,HISTORY_COUNT,MIGRATION_VERSIONS') { throw 'Wrong V5 failure classification' }
                if (($result.MissingSourceVersions -join ',') -ne '6') { throw 'Missing V6 not identified' }
                if ($result.AppliedMigrationProblems.Count -ne 0) { throw 'V5 must not be mislabeled as an applied-checksum error' }
                """);
    }

    @Test void validV6AndMissingHistoryAreDistinguishedWithoutConnecting() throws Exception {
        run("""
                $history=@(1..6 | ForEach-Object { [pscustomobject]@{version=[string]$_;type='SQL';script=('V'+$_+'.sql');checksum=$_;success=$true} })
                $valid=Compare-ReadinessContract $actual $history $contract $migrations
                if ($valid.FailedSourceGuards.Count -ne 0 -or $valid.AppliedMigrationProblems.Count -ne 0) { throw 'Valid V6 rejected' }
                $missing=Compare-ReadinessContract $actual $null $contract $migrations
                if ('HISTORY_QUERY_UNAVAILABLE' -notin $missing.FailedSourceGuards) { throw 'Missing history not diagnosed' }
                $history[5].checksum=999
                $bad=Compare-ReadinessContract $actual $history $contract $migrations
                if ('V6_SCRIPT_OR_CHECKSUM' -notin $bad.AppliedMigrationProblems) { throw 'Changed checksum not detected' }
                $history[5].type='sql'
                $case=Compare-ReadinessContract $actual $history $contract $migrations
                if ('MIGRATION_VERSIONS' -notin $case.FailedSourceGuards) { throw 'SQL type must be case-sensitive like PostgreSQL' }
                $history[5].type='SQL'
                $history[0].script='v1.sql'
                $case=Compare-ReadinessContract $actual $history $contract $migrations
                if ('V1_SCRIPT_OR_CHECKSUM' -notin $case.AppliedMigrationProblems) { throw 'Script filename case drift was accepted' }
                $actual.identity.identity_ok=$false
                $actual.schema_owner_ok=$false
                $owner=Compare-ReadinessContract $actual $history $contract $migrations
                if ('IDENTITY' -notin $owner.FailedSourceGuards -or 'SCHEMA_OWNER' -notin $owner.FailedSourceGuards) { throw 'Ownership bypass' }
                """);
    }

    @Test void contractParserFailsClosedRatherThanGuessingChangedSource() throws Exception {
        run("""
                $source=[IO.File]::ReadAllText($env:READINESS_SOURCE)
                $parsed=Get-ReadinessContract $source
                if ($parsed.Ck -ne 64 -or $parsed.History -ne 6 -or $parsed.Tables.Count -ne 24 -or $parsed.Functions -ne 28 -or $parsed.Triggers -ne 73) { throw 'Source contract not parsed' }
                $rejected=$false
                try { $null=Get-ReadinessContract 'unknown contract' } catch { $rejected=$true }
                if (-not $rejected) { throw 'Parser guessed an unknown source contract' }
                """);
    }

    @Test void computedCrcMatchesSignedFlywayChecksumsWithoutChangingSourceBytes() throws Exception {
        run("""
                $checksumCommand=@($ast.FindAll({param($node) $node -is [System.Management.Automation.Language.CommandAst] -and $node.GetCommandName() -eq 'Add-Type' -and $node.Extent.Text.Contains('-TypeDefinition')},$true))
                if ($checksumCommand.Count -ne 1) { throw 'Missing CRC implementation' }
                Invoke-Expression $checksumCommand[0].Extent.Text
                $function=@($ast.FindAll({param($node) $node -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $node.Name -eq 'Get-MigrationChecksums'},$true))
                Invoke-Expression $function[0].Extent.Text
                $files=@(Get-MigrationChecksums $env:MIGRATION_DIRECTORY)
                $manifest=[IO.File]::ReadAllText($env:RELEASE_MANIFEST)
                if ($files.Count -ne 6) { throw 'Missing migrations' }
                foreach($file in $files) {
                    $expected=[regex]::Match($manifest,('(?m)^migration\\.'+[regex]::Escape($file.Version)+'\\.checksum=(-?\\d+)'))
                    if (-not $expected.Success -or $file.Checksum -ne [int]$expected.Groups[1].Value) { throw 'Flyway checksum mismatch' }
                }
                $utf8=[Text.Encoding]::UTF8
                $lf=[QuizAiV2ReadOnlyChecksum]::Compute($utf8.GetBytes("one`ntwo`n"))
                $crlf=[QuizAiV2ReadOnlyChecksum]::Compute($utf8.GetBytes(([char]0xfeff)+"one`r`ntwo`r`n"))
                if ($lf -ne -1945009851 -or $lf -ne $crlf) { throw 'CRC newline/BOM handling differs from Flyway' }
                """);
    }

    @Test void sqlOnlyReadsCatalogsAndHistoryInsideAReadOnlyTransaction() throws Exception {
        String sql = Files.readString(Path.of("src/test/resources/db/v2/v2_readiness_diagnostics.sql"));
        String statements = sql.replaceAll("(?m)--[^\r\n]*", "");
        assertTrue(statements.contains("BEGIN ISOLATION LEVEL REPEATABLE READ READ ONLY;"));
        assertTrue(statements.contains("ROLLBACK;"));
        // 'CREATE' is a catalog privilege argument, not a DDL statement.
        String sqlTokens = statements.replaceAll("'(?:''|[^'])*'", "''");
        assertFalse(java.util.regex.Pattern.compile("(?i)\\b(INSERT|UPDATE|DELETE|ALTER|DROP|TRUNCATE|CREATE|GRANT|REVOKE)\\b")
                .matcher(sqlTokens).find());
        assertFalse(statements.contains("FROM users"));
        assertFalse(statements.contains("password_hash"));
    }

    @Test void completeScriptUsesHiddenPromptReadOnlyOptionsAndRestoresEnvironmentWithFakePsql() throws Exception {
        run("""
                $server=Join-Path $env:DIAGNOSTIC_FIXTURE_DIRECTORY 'quizai-server'
                $null=New-Item -ItemType Directory -Path $server -Force
                Copy-Item -LiteralPath $env:DIAGNOSTIC_SCRIPT -Destination (Join-Path $server 'Invoke-V2ReadinessDiagnostics.ps1')
                foreach($relative in @('src/main/java/com/quizai/server/v2/foundation/V2Readiness.java','src/test/resources/db/v2/v2_readiness_diagnostics.sql')) {
                    $destination=Join-Path $server $relative
                    $null=New-Item -ItemType Directory -Path (Split-Path -Parent $destination) -Force
                    Copy-Item -LiteralPath (Join-Path (Split-Path -Parent $env:DIAGNOSTIC_SCRIPT) $relative) -Destination $destination
                }
                $sqlDirectory=Join-Path $server 'src/main/resources/db/migration-v2'
                $null=New-Item -ItemType Directory -Path $sqlDirectory -Force
                Get-ChildItem -LiteralPath $env:MIGRATION_DIRECTORY -Filter '*.sql' | Copy-Item -Destination $sqlDirectory
                $fake=Join-Path $env:DIAGNOSTIC_FIXTURE_DIRECTORY 'fake-psql.ps1'
                @'
                if ($env:PGPASSWORD -ne 'private-diagnostic-fixture') { throw 'Hidden password not passed via environment' }
                if ($env:PGOPTIONS -notmatch 'default_transaction_read_only=on') { throw 'Connection not read-only' }
                $db=([string](@($args | Where-Object { $_ -like '--dbname=*' })[0])).Substring(9)
                if ($db -notin @('quizai_v2_dev','quizai_v2_test')) { throw 'Wrong target' }
                $contract=Get-ReadinessContract ([IO.File]::ReadAllText((Join-Path $PSScriptRoot 'quizai-server/src/main/java/com/quizai/server/v2/foundation/V2Readiness.java')))
                $meta=[pscustomobject]@{identity=[pscustomobject]@{database_name=$db;current_role=$db;database_owner=$db;identity_ok=$true};transaction_read_only='on';schema_owner_ok=$true;schema_usage=$true;schema_create=$true;counts=[pscustomobject]@{pk=24;fk=42;uq=28;ck=62};enabled_triggers=73;owned_functions=28;business_tables=$contract.Tables;foreign_owners=0;unexpected_schemas=0;users_columns=@();check_constraints=@()}
                $meta | ConvertTo-Json -Depth 10 -Compress
                $history=@(Get-MigrationChecksums (Join-Path $PSScriptRoot 'quizai-server/src/main/resources/db/migration-v2') | Where-Object { [int]$_.Version -le 5 } | ForEach-Object { [pscustomobject]@{installed_rank=[int]$_.Version;version=$_.Version;type='SQL';script=$_.Script;checksum=$_.Checksum;success=$true} })
                [pscustomobject]@{history=$history} | ConvertTo-Json -Depth 10 -Compress
                $global:LASTEXITCODE=0
                '@ | Set-Content -LiteralPath $fake -Encoding UTF8
                function Read-Host { param([string]$Prompt,[switch]$AsSecureString) if(-not $AsSecureString){throw 'Password prompt must be secure'}; ConvertTo-SecureString 'private-diagnostic-fixture' -AsPlainText -Force }
                $env:PGPASSWORD='original-fixture-password'
                $env:PGOPTIONS='original-fixture-options'
                $env:QUIZAI_CLASS_JOIN_CODE_KEY='unchanged-fixture-hmac'
                & (Join-Path $server 'Invoke-V2ReadinessDiagnostics.ps1') -PsqlPath $fake
                if ($env:PGPASSWORD -ne 'original-fixture-password' -or $env:PGOPTIONS -ne 'original-fixture-options' -or $env:QUIZAI_CLASS_JOIN_CODE_KEY -ne 'unchanged-fixture-hmac') { throw 'Environment or HMAC changed' }
                $reports=@(Get-ChildItem -LiteralPath (Join-Path $env:DIAGNOSTIC_FIXTURE_DIRECTORY '.gradle/task011-readiness-diagnostics') -Recurse -Filter 'summary.json')
                if ($reports.Count -ne 1) { throw 'Missing diagnostic report' }
                $summary=Get-Content -LiteralPath $reports[0].FullName -Raw | ConvertFrom-Json
                if (@($summary).Count -ne 2 -or @($summary | Where-Object { $_.Status -ne 'SOURCE_READINESS_REJECTED' }).Count -ne 0) { throw 'Both V5 databases must be diagnosed' }
                foreach($report in (Get-ChildItem -LiteralPath $reports[0].DirectoryName -File)) {
                    $text=[IO.File]::ReadAllText($report.FullName)
                    if ($text.Contains('private-diagnostic-fixture') -or $text.Contains('original-fixture-password') -or $text.Contains('unchanged-fixture-hmac')) { throw 'Secret in diagnostic output' }
                }
                """);
    }

    private void run(String scenario) throws Exception {
        Path script = temp.resolve("helper-test.ps1");
        Path output = temp.resolve("output.log");
        Files.writeString(script, """
                $ErrorActionPreference='Stop'
                Set-StrictMode -Version Latest
                $tokens=$null; $errors=$null
                $ast=[System.Management.Automation.Language.Parser]::ParseFile($env:DIAGNOSTIC_SCRIPT,[ref]$tokens,[ref]$errors)
                if (@($errors).Count -ne 0) { throw 'Invalid PowerShell 5.1 script' }
                foreach($name in @('Get-RequiredMatch','Get-ReadinessContract','Compare-ReadinessContract')) {
                    $function=@($ast.FindAll({param($node) $node -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $node.Name -eq $name},$true))
                    if ($function.Count -ne 1) { throw 'Missing diagnostic helper' }
                    Invoke-Expression $function[0].Extent.Text
                }
                $contract=[pscustomobject]@{Tables=@('users');Versions=@('1','2','3','4','5','6');History=6;Pk=24;Fk=42;Uq=28;Ck=64;Triggers=73;Functions=28;ValidationCount=6}
                $actual=[pscustomobject]@{identity=[pscustomobject]@{identity_ok=$true};schema_owner_ok=$true;counts=[pscustomobject]@{pk=24;fk=42;uq=28;ck=64};enabled_triggers=73;owned_functions=28;business_tables=@('users');foreign_owners=0;unexpected_schemas=0}
                $migrations=@(1..6 | ForEach-Object { [pscustomobject]@{Version=[string]$_;Script=('V'+$_+'.sql');Checksum=$_} })
                """ + scenario + "\nWrite-Output 'DIAGNOSTIC_FIXTURE_PASS'\n", StandardCharsets.UTF_8);
        var builder = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-File", script.toString());
        builder.environment().put("DIAGNOSTIC_SCRIPT", Path.of("Invoke-V2ReadinessDiagnostics.ps1").toAbsolutePath().toString());
        builder.environment().put("READINESS_SOURCE", Path.of("src/main/java/com/quizai/server/v2/foundation/V2Readiness.java").toAbsolutePath().toString());
        builder.environment().put("MIGRATION_DIRECTORY", Path.of("src/main/resources/db/migration-v2").toAbsolutePath().toString());
        builder.environment().put("RELEASE_MANIFEST", Path.of("src/v2Schema/resources/db/v2-release.properties").toAbsolutePath().toString());
        builder.environment().put("DIAGNOSTIC_FIXTURE_DIRECTORY", temp.resolve("diagnostic-fixture").toString());
        var process = builder.redirectErrorStream(true).redirectOutput(output.toFile()).start();
        if (!process.waitFor(30, TimeUnit.SECONDS)) { process.destroyForcibly(); fail("PowerShell helper test timed out"); }
        assertEquals(0, process.exitValue(), Files.readString(output));
        assertTrue(Files.readString(output).contains("DIAGNOSTIC_FIXTURE_PASS"));
    }
}
