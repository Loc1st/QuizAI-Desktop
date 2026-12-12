package com.quizai.server.db;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class V6ReadOnlyPreflightTest {
    @TempDir Path temporary;
    @Test void mismatchesNameTheTableAndComponentWithoutPublishingDigests(){
        String[] values={"1","a".repeat(32),"b".repeat(32)};
        for(int i=0;i<3;i++){
            String[] changed=values.clone();changed[i]=i==0?"2":"c".repeat(32);
            var report=new V6DevPreflight.Report();
            var error=assertThrows(V6DevPreflight.GuardFailure.class,()->V6DevPreflight.compareFingerprints(Map.of("users",String.join("|",values)),Map.of("users",String.join("|",changed)),report));
            assertEquals("TABLE_users_"+List.of("RECORD_COUNT","UUID_ORDER_DIGEST","ROW_CONTENT_DIGEST").get(i),error.code);
            assertFalse(report.values.toString().contains("a".repeat(32)));assertFalse(error.getMessage().contains("b".repeat(32)));
        }
    }
    @Test void rejectedReadOnlyTransactionRollsBackAndNeverReachesHistoryOrData()throws Exception{
        var c=mock(Connection.class);var statement=mock(Statement.class);var rows=mock(ResultSet.class);
        when(c.createStatement()).thenReturn(statement);when(statement.executeQuery(anyString())).thenReturn(rows);when(rows.next()).thenReturn(true);when(rows.getBoolean(1)).thenReturn(false);
        var env=Map.of("QUIZAI_V2_DEV_DB_URL","jdbc:postgresql://127.0.0.1:5432/quizai_v2_dev","QUIZAI_V2_DEV_DB_USERNAME","quizai_v2_dev","QUIZAI_V2_DEV_DB_PASSWORD","offline-fixture-password");
        var report=new V6DevPreflight.Report();
        var failure=assertThrows(V6DevPreflight.GuardFailure.class,()->V6DevPreflight.verify(env,V2ReleaseManifest.frozen(),temporary,Map.of(),report,()->c));
        assertEquals("TRANSACTION_READ_ONLY",failure.code);
        verify(c).setReadOnly(true);verify(c).setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);verify(c).setAutoCommit(false);verify(c).rollback();verify(c).close();
        assertEquals("NOT_RUN",report.values.getProperty("guard.V5_HISTORY_QUERY"));
        verify(statement,times(1)).executeQuery("SELECT current_setting('transaction_read_only')='on'");
    }
    @Test @EnabledOnOs(OS.WINDOWS)
    void realPowerShellBackupSqlAndJsonMatchJavaForEveryV5Table()throws Exception{
        Path harness=temporary.resolve("compatibility.ps1"),query=temporary.resolve("query.txt"),receipt=temporary.resolve("receipt.json"),log=temporary.resolve("output.txt");
        Files.writeString(harness,"""
                $ErrorActionPreference='Stop'
                $tokens=$null;$errors=$null
                $ast=[System.Management.Automation.Language.Parser]::ParseFile($env:BACKUP_SOURCE,[ref]$tokens,[ref]$errors)
                if($errors.Count){throw 'PS5.1 syntax error'}
                $f=@($ast.FindAll({param($n)$n -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $n.Name -eq 'Get-DevFingerprints'},$true))
                Invoke-Expression $f[0].Extent.Text
                function Invoke-BackupReadOnlyPsql([string]$Sql,[string]$Stage){[IO.File]::WriteAllText($env:QUERY_OUT,$Sql);return '{"users":"1|aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa|bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"}'}
                $data=Get-DevFingerprints
                [ordered]@{DataFingerprints=$data}|ConvertTo-Json -Depth 6|Set-Content -LiteralPath $env:RECEIPT_OUT -Encoding UTF8
                """);
        var pb=new ProcessBuilder("powershell.exe","-NoProfile","-NonInteractive","-ExecutionPolicy","Bypass","-File",harness.toString());
        pb.environment().put("BACKUP_SOURCE",Path.of("Backup-V2DevForV6.ps1").toAbsolutePath().toString());pb.environment().put("QUERY_OUT",query.toString());pb.environment().put("RECEIPT_OUT",receipt.toString());
        for(String key:List.of("PGPASSWORD","QUIZAI_V2_DEV_DB_PASSWORD","QUIZAI_CLASS_JOIN_CODE_KEY"))pb.environment().remove(key);
        var p=pb.redirectErrorStream(true).redirectOutput(log.toFile()).start();if(!p.waitFor(20,TimeUnit.SECONDS)){p.destroyForcibly();fail("Compatibility fixture timed out");}assertEquals(0,p.exitValue(),Files.readString(log));
        String sql=Files.readString(query);assertTrue(sql.startsWith("BEGIN READ ONLY; SET LOCAL TIME ZONE 'UTC';"));assertTrue(sql.endsWith("ROLLBACK;"));
        for(String table:V2SchemaPreparation.inventory().tables()){
            var match=Pattern.compile("SELECT '"+table+"' AS name,(.*?) AS fingerprint FROM public\\."+table+" t").matcher(sql);assertTrue(match.find(),table);
            String actual="SELECT "+match.group(1)+" FROM public."+table+" t";
            String expected=V6DevPreflight.fingerprintSql(table).replace("(to_jsonb(t)-'username_normalized'-'phone_normalized'-'updated_at')","to_jsonb(t)");
            assertEquals(expected,actual,table);
        }
        assertEquals("1|"+"a".repeat(32)+"|"+"b".repeat(32),V6DevDeployment.stringMap(V6DevDeployment.json(receipt).get("DataFingerprints")).get("users"));
    }
}
