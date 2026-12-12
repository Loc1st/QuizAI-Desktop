package com.quizai.server.db;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

@EnabledOnOs(OS.WINDOWS)
class V6DevOperatorScriptTest {
    @TempDir Path temporary;
    @Test void previewDoesNotPromptOrLaunchProcesses()throws Exception {
        run("& $env:DEV_SCRIPT\nWrite-Output 'PREVIEW_PASS'","PREVIEW_PASS");
    }
    @Test void missingBackupStopsBeforeCredentialPrompt()throws Exception {
        run("""
                $held=$false
                try {& $env:DEV_SCRIPT -ApplyV6ToDev}
                catch {if($_.Exception.Message -ne 'Explicit private backup receipt required; no prompt or database connection.'){throw};$held=$true}
                if(-not $held){throw 'Missing backup accepted'}
                Write-Output 'MISSING_BACKUP_PASS'
                ""","MISSING_BACKUP_PASS");
    }
    @Test void readOnlyAndApplyCannotBeCombined()throws Exception {
        run("""
                $held=$false
                try {& $env:DEV_SCRIPT -ReadOnlyPreflight -ApplyV6ToDev}
                catch {if($_.Exception.Message -ne 'Read-only preflight and DEV migration are mutually exclusive.'){throw};$held=$true}
                if(-not $held){throw 'Conflicting modes accepted'}
                Write-Output 'MODES_REJECTED'
                ""","MODES_REJECTED");
    }
    @Test void migrationRequiresPreviousLivePreflightBeforeAnyPrompt()throws Exception {
        run("""
                $held=$false
                try {& $env:DEV_SCRIPT -ApplyV6ToDev -BackupReceiptFile 'not-opened.json'}
                catch {if($_.Exception.Message -ne 'Live read-only preflight PASS evidence required before migration; run -ReadOnlyPreflight first.'){throw};$held=$true}
                if(-not $held){throw 'Migration accepted without live preflight'}
                Write-Output 'PREFLIGHT_REQUIRED'
                ""","PREFLIGHT_REQUIRED");
    }
    private void run(String source,String marker)throws Exception {
        Path script=temporary.resolve("harness.ps1"),out=temporary.resolve("output.txt");
        Files.writeString(script,"""
                $ErrorActionPreference='Stop'
                Set-StrictMode -Version Latest
                function Read-Host {throw 'Unexpected prompt'}
                function Start-Process {throw 'Unexpected runtime launch'}
                """+source);
        var pb=new ProcessBuilder("powershell.exe","-NoLogo","-NoProfile","-NonInteractive","-ExecutionPolicy","Bypass","-File",script.toString());
        pb.environment().put("DEV_SCRIPT",Path.of("Invoke-V6DevUpgrade.ps1").toAbsolutePath().toString());
        for(String key:new String[]{"QUIZAI_V2_DEV_DB_PASSWORD","QUIZAI_V2_TEST_DB_PASSWORD","QUIZAI_CLASS_JOIN_CODE_KEY"})pb.environment().remove(key);
        var p=pb.redirectErrorStream(true).redirectOutput(out.toFile()).start();
        if(!p.waitFor(20,TimeUnit.SECONDS)){p.destroyForcibly();fail("Offline script timed out");}
        String output=Files.readString(out);assertEquals(0,p.exitValue(),output);assertTrue(output.contains(marker),output);
    }
}
