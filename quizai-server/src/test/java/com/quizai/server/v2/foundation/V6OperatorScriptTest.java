package com.quizai.server.v2.foundation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

/** Offline Windows PowerShell5.1 guard tests; never connects or migrates. */
@EnabledOnOs(OS.WINDOWS)
class V6OperatorScriptTest {
    @TempDir Path temporary;

    @Test void previewNeverPromptsOrStartsRuntime() throws Exception {
        run("""
                & $env:UPGRADE_SCRIPT
                Write-Output 'PREVIEW_GUARD_PASS'
                """, "PREVIEW_GUARD_PASS");
    }

    @Test void wrongTargetReportIsRejectedBeforeCredentialPrompt() throws Exception {
        run("""
                $report=Join-Path $env:HARNESS_DIR 'wrong-target.json'
                '{"Database":"quizai_v2_dev"}' | Set-Content -LiteralPath $report -Encoding UTF8
                $held=$false
                try { & $env:UPGRADE_SCRIPT -ApplyV6ToTest -PreflightReport $report }
                catch {if($_.Exception.Message -ne 'Preflight report must be TEST only.'){throw};$held=$true}
                if(-not $held){throw 'Wrong target accepted'}
                Write-Output 'WRONG_TARGET_GUARD_PASS'
                """, "WRONG_TARGET_GUARD_PASS");
    }

    @Test void backupRequiresActualTestAcceptanceBeforeCredentialsOrTools() throws Exception {
        run("""
                $test=Join-Path $env:HARNESS_DIR 'incomplete-evidence'
                New-Item -ItemType Directory -Path $test | Out-Null
                '{"Database":"quizai_v2_test","Offline":"PASS","Migration":"NOT_RUN","AccountIntegration":"NOT_RUN"}' | Set-Content -LiteralPath (Join-Path $test 'summary.json') -Encoding UTF8
                $held=$false
                try { & $env:BACKUP_SCRIPT -TestEvidenceDirectory $test -PostgresBin 'does-not-exist' }
                catch {if($_.Exception.Message -ne 'Actual TEST migration and account integration PASS required before DEV backup.'){throw};$held=$true}
                if(-not $held){throw 'Incomplete TEST acceptance authorized DEV backup'}
                Write-Output 'BACKUP_GUARD_PASS'
                """, "BACKUP_GUARD_PASS");
    }

    private void run(String source,String marker) throws Exception {
        Path harness=temporary.resolve("harness.ps1"), output=temporary.resolve("output.txt");
        Files.writeString(harness,"""
                $ErrorActionPreference='Stop'
                Set-StrictMode -Version Latest
                function Read-Host {throw 'Unexpected credential prompt'}
                function Start-Process {throw 'Unexpected process launch'}
                """+source, StandardCharsets.UTF_8);
        ProcessBuilder command=new ProcessBuilder("powershell.exe","-NoLogo","-NoProfile","-NonInteractive","-ExecutionPolicy","Bypass","-File",harness.toString());
        command.environment().put("UPGRADE_SCRIPT",Path.of("Invoke-V6AccountUpgrade.ps1").toAbsolutePath().toString());
        command.environment().put("BACKUP_SCRIPT",Path.of("Backup-V2DevForV6.ps1").toAbsolutePath().toString());
        command.environment().put("HARNESS_DIR",temporary.toString());
        command.environment().remove("QUIZAI_V2_TEST_DB_PASSWORD");
        command.environment().remove("QUIZAI_V2_DEV_DB_PASSWORD");
        command.environment().remove("QUIZAI_CLASS_JOIN_CODE_KEY");
        Process process=command.redirectErrorStream(true).redirectOutput(output.toFile()).start();
        if(!process.waitFor(20,TimeUnit.SECONDS)){process.destroyForcibly();fail("Offline PowerShell guard timed out");}
        String text=Files.readString(output,StandardCharsets.UTF_8);
        assertEquals(0,process.exitValue(),text);
        assertTrue(text.contains(marker),text);
    }
}
