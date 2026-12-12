[CmdletBinding()]
param(
    [ValidateSet('Backend','Teacher','Student','All','Stop','Restart','Inspect')][string]$Action = 'All',
    [string]$ConfigPath,
    [switch]$Prepared
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$root = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$runtime = Join-Path $root 'build/local-run'
$statePath = Join-Path $runtime 'processes.json'
$script:state = @{}

function Read-LocalSettings {
    if ([string]::IsNullOrWhiteSpace($ConfigPath)) { $script:ConfigPath = Join-Path $root 'config/quizai-local.json' }
    try { $script:config = Get-Content -LiteralPath $ConfigPath -Raw -Encoding UTF8 | ConvertFrom-Json }
    catch { throw 'LOCAL_CONFIG_MISSING_OR_INVALID: fill config/quizai-local.json from config/quizai-local.example.json' }
    foreach ($target in @('DEV','TEST')) {
        $db = 'quizai_v2_' + $target.ToLowerInvariant()
        $prefix = 'QUIZAI_V2_' + $target + '_DB_'
        $url = $config.($prefix+'URL'); $role = $config.($prefix+'USERNAME')
        if ($url -notmatch ('^jdbc:postgresql://(127\.0\.0\.1|localhost):5432/' + $db + '$') -or $role -cne $db) { throw ('LOCAL_' + $target + '_TARGET_REJECTED') }
    }
    $script:port = [int]$config.QUIZAI_BACKEND_PORT
    $script:baseUrl = [string]$config.QUIZAI_API_BASE_URL
    if ($port -lt 1024 -or $port -gt 65535 -or $baseUrl -notin @(('http://127.0.0.1:'+$port),('http://localhost:'+$port))) { throw 'LOCAL_API_URL_PORT_INVALID' }
}

function Find-Java21 {
    $candidates = @([string]$config.JAVA_HOME,$env:JAVA_HOME)
    foreach ($folder in @((Join-Path $env:USERPROFILE '.jdks'),(Join-Path $env:ProgramFiles 'Java'),(Join-Path $env:ProgramFiles 'Eclipse Adoptium'))) {
        if (Test-Path -LiteralPath $folder) { $candidates += @(Get-ChildItem -LiteralPath $folder -Directory | ForEach-Object {$_.FullName}) }
    }
    foreach ($candidate in $candidates) {
        if ([string]::IsNullOrWhiteSpace($candidate)) { continue }
        $exe = Join-Path $candidate 'bin/java.exe'
        if (-not (Test-Path -LiteralPath $exe)) { continue }
        $info = New-Object Diagnostics.ProcessStartInfo
        $info.FileName=$exe; $info.Arguments='-version'; $info.UseShellExecute=$false
        $info.CreateNoWindow=$true; $info.RedirectStandardError=$true; $info.RedirectStandardOutput=$true
        $p = [Diagnostics.Process]::Start($info)
        $version = $p.StandardError.ReadToEnd() + $p.StandardOutput.ReadToEnd(); $p.WaitForExit()
        $ok = $p.ExitCode -eq 0 -and $version -match 'version "21[.\"]'; $p.Dispose()
        if ($ok) { $script:java=$exe; $env:JAVA_HOME=$candidate; return }
    }
    throw 'JAVA_21_REQUIRED: set JAVA_HOME in the local JSON to your installed JDK21 directory'
}

function Test-Port([int]$TargetPort) {
    $client = New-Object Net.Sockets.TcpClient
    try { $connect=$client.BeginConnect('127.0.0.1',$TargetPort,$null,$null); if(-not $connect.AsyncWaitHandle.WaitOne(800)){return $false};$client.EndConnect($connect);return $true }
    catch { return $false } finally { $client.Dispose() }
}

function Load-State {
    if(Test-Path -LiteralPath $statePath) {
        try { $data=Get-Content -LiteralPath $statePath -Raw | ConvertFrom-Json; foreach($entry in $data.PSObject.Properties){$script:state[$entry.Name]=$entry.Value} }
        catch { throw 'LOCAL_PROCESS_RECEIPT_INVALID: refusing to control unknown processes' }
    }
}
function Save-State { $state | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath $statePath -Encoding UTF8 }
function Owned-Process([string]$Name) {
    if(-not $state.ContainsKey($Name)){return $null}
    $entry=$state[$Name]
    $process=Get-Process -Id $entry.Pid -ErrorAction SilentlyContinue
    if($null -eq $process){return $null}
    if($process.StartTime.ToUniversalTime().Ticks.ToString() -cne [string]$entry.StartTicks -or $process.Path -cne [string]$entry.Executable){throw 'LOCAL_PROCESS_IDENTITY_CHANGED: no process stopped or reused'}
    return $process
}

function Source-Hash([string]$Name) {
    $module = @{Backend='quizai-server';Teacher='quizai-admin';Student='quizai-client'}[$Name]
    $files = @((Join-Path $root 'build.gradle'),(Join-Path $root 'settings.gradle'),(Join-Path $root 'gradle/wrapper/gradle-wrapper.properties'),(Join-Path $root 'quizai-common/build.gradle'),(Join-Path $root ($module+'/build.gradle')))
    foreach($folder in @('quizai-common/src/main',($module+'/src/main'))) { $files+=@(Get-ChildItem -LiteralPath (Join-Path $root $folder) -Recurse -File | ForEach-Object {$_.FullName}) }
    $lines=@($files | Sort-Object -Unique | ForEach-Object {$_+'='+(Get-FileHash -LiteralPath $_ -Algorithm SHA256).Hash})
    $algorithm=[Security.Cryptography.SHA256]::Create()
    try { return [Convert]::ToBase64String($algorithm.ComputeHash([Text.Encoding]::UTF8.GetBytes(($lines -join "`n")))) }
    finally {$algorithm.Dispose()}
}
function Ensure-Build([string]$Name) {
    $module = @{Backend='quizai-server';Teacher='quizai-admin';Student='quizai-client'}[$Name]
    $task = if($Name -eq 'Backend'){':quizai-server:bootJar'}else{':'+$module+':installDist'}
    $artifact = if($Name -eq 'Backend'){Join-Path $root 'quizai-server/build/libs/quizai-server-0.1.0-SNAPSHOT.jar'}else{Join-Path $root ($module+'/build/install/'+$module+'/lib')}
    $stamp=Join-Path $runtime ($Name+'.source.sha256'); $hash=Source-Hash $Name
    $same=(Test-Path -LiteralPath $stamp) -and (Get-Content -LiteralPath $stamp -Raw).Trim() -ceq $hash
    if(-not $Prepared -and (-not $same -or -not (Test-Path -LiteralPath $artifact))) {
        Write-Host ('Building changed '+$Name+' sources (Gradle incremental).')
        & (Join-Path $root 'gradlew.bat') -p $root $task --offline --console=plain --no-daemon --no-configuration-cache | Out-Host
        if($LASTEXITCODE -ne 0){throw 'LOCAL_BUILD_FAILED: inspect Gradle output; no stale application launched'}
    } else { Write-Host ($Name+': using prepared artifacts.') }
    if(-not (Test-Path -LiteralPath $artifact)){throw 'LOCAL_ARTIFACT_MISSING'}
    Set-Content -LiteralPath $stamp -Value $hash -Encoding ASCII
    return $artifact
}

function Start-Java([string]$Name,[string]$Arguments) {
    # Only the backend reads the private file. Desktop children inherit only the public API URL.
    $saved=@{}
    foreach($entry in Get-ChildItem Env:) {
        if($entry.Name -like 'QUIZAI_*' -or $entry.Name -like 'SPRING_*' -or $entry.Name -in @('PGPASSWORD','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS')){$saved[$entry.Name]=$entry.Value}
    }
    try {
        foreach($environmentName in $saved.Keys){[Environment]::SetEnvironmentVariable($environmentName,$null,'Process')}
        if($Name -eq 'Backend'){$env:QUIZAI_LOCAL_CONFIG=[IO.Path]::GetFullPath($ConfigPath)}
        else{$env:QUIZAI_API_BASE_URL=$baseUrl}
        $runId=Get-Date -Format 'yyyyMMddTHHmmssfff'
        $executable=$java;$windowStyle='Hidden'
        if($Name -ne 'Backend') {
            $javaw=Join-Path (Split-Path -Parent $java) 'javaw.exe'
            if(Test-Path -LiteralPath $javaw){$executable=$javaw}
            $windowStyle='Normal'
        }
        $stdoutPath=Join-Path $runtime ($Name+'-'+$runId+'.stdout.log')
        $process=Start-Process -FilePath $executable -ArgumentList $Arguments -WorkingDirectory $root -WindowStyle $windowStyle -PassThru -RedirectStandardOutput $stdoutPath -RedirectStandardError (Join-Path $runtime ($Name+'-'+$runId+'.stderr.log'))
    } finally {
        $env:QUIZAI_LOCAL_CONFIG=$null;$env:QUIZAI_API_BASE_URL=$null
        foreach($environmentName in $saved.Keys){[Environment]::SetEnvironmentVariable($environmentName,$saved[$environmentName],'Process')}
    }
    $configFile=Get-Item -LiteralPath $ConfigPath
    $script:state[$Name]=[ordered]@{Pid=$process.Id;StartTicks=$process.StartTime.ToUniversalTime().Ticks.ToString();Executable=$executable;Stdout=$stdoutPath;Port=$port;ConfigWriteTicks=$configFile.LastWriteTimeUtc.Ticks.ToString();ConfigLength=$configFile.Length}
    Save-State
    return $process
}

function Backend-Ready {
    $process=Owned-Process 'Backend'
    if($null -eq $process -or $process.HasExited -or [int]$state.Backend.Port -ne $port){return $false}
    $configFile=Get-Item -LiteralPath $ConfigPath
    if($null -eq $state.Backend.PSObject.Properties['ConfigWriteTicks'] -and $state.Backend -isnot [System.Collections.IDictionary]){return $false}
    if([string]$state.Backend.ConfigWriteTicks -cne $configFile.LastWriteTimeUtc.Ticks.ToString() -or [long]$state.Backend.ConfigLength -ne $configFile.Length){return $false}
    $ready=Join-Path $runtime 'backend.ready.log'
    return (Test-Path -LiteralPath $ready) -and (Select-String -LiteralPath $ready -SimpleMatch 'Started QuizAIServerApplication' -Quiet) -and (Test-Port $port)
}
function Start-Backend {
    if(Backend-Ready){Write-Host ('Backend already ready: '+$baseUrl);return}
    if($null -ne (Owned-Process 'Backend')){throw 'LOCAL_BACKEND_STILL_STARTING_OR_CONFIG_CHANGED: stop the owned system before restarting'}
    if([string]::IsNullOrWhiteSpace($config.QUIZAI_V2_DEV_DB_PASSWORD)){throw 'LOCAL_DEV_PASSWORD_MISSING: fill config/quizai-local.json once'}
    if(Test-Port $port){throw 'LOCAL_PORT_OCCUPIED: refusing to reuse or stop an unverified backend'}
    if(-not (Test-Port 5432)){throw 'POSTGRESQL_NOT_REACHABLE: start the existing PostgreSQL18 service; no provisioning attempted'}
    $jar=Ensure-Build 'Backend'
    $log=Join-Path $runtime 'backend.ready.log'
    if(Test-Path -LiteralPath $log){Move-Item -LiteralPath $log -Destination ($log+'.'+[Guid]::NewGuid().ToString('N')+'.archive')}
    # Spring's own file logger records the successful guarded startup. No credential in arguments.
    $arguments='-jar "'+$jar+'" --quizai.local.enabled=true --logging.file.name="'+$log+'"'
    $process=Start-Java 'Backend' $arguments
    $deadline=[DateTime]::UtcNow.AddSeconds(75)
    while([DateTime]::UtcNow -lt $deadline){
        $process.Refresh()
        if($process.HasExited){$state.Remove('Backend');Save-State;throw 'LOCAL_BACKEND_STARTUP_FAILED: inspect build/local-run/backend.ready.log; no migration attempted'}
        if(Backend-Ready){Write-Host ('Backend V6 guarded startup PASS: '+$baseUrl);return}
        Start-Sleep -Milliseconds 250
    }
    throw 'LOCAL_BACKEND_STARTUP_TIMEOUT: no desktops launched; use Stop-All before retry'
}
function Start-Desktop([string]$Name) {
    if($null -ne (Owned-Process $Name)){Write-Host ($Name+' already running.');return}
    if(-not (Backend-Ready)){throw 'LOCAL_BACKEND_NOT_READY: run Start-All or Start-Backend first'}
    $lib=Ensure-Build $Name
    $module=if($Name -eq 'Teacher'){'com.quizai.admin/com.quizai.admin.QuizAIAdminApplication'}else{'com.quizai.client/com.quizai.client.QuizAIClientApplication'}
    $process=Start-Java $Name ('--module-path "'+$lib+'" --module '+$module)
    $deadline=[DateTime]::UtcNow.AddSeconds(15)
    while([DateTime]::UtcNow -lt $deadline) {
        $process.Refresh()
        if($process.HasExited){$state.Remove($Name);Save-State;throw ('LOCAL_'+$Name.ToUpperInvariant()+'_STARTUP_FAILED: inspect build/local-run desktop logs')}
        if((Test-Path -LiteralPath $state[$Name].Stdout) -and (Select-String -LiteralPath $state[$Name].Stdout -SimpleMatch ('QUIZAI_DESKTOP_READY '+$Name) -Quiet)){Write-Host ($Name+' JavaFX Stage shown; backend secrets are not in its environment.');return}
        Start-Sleep -Milliseconds 150
    }
    throw ('LOCAL_'+$Name.ToUpperInvariant()+'_WINDOW_NOT_CONFIRMED: inspect build/local-run desktop logs')
}
function Stop-OwnedSystem {
    foreach($name in @('Teacher','Student')){
        $process=Owned-Process $name
        if($null -eq $process){$state.Remove($name);continue}
        $null=$process.CloseMainWindow()
        if(-not $process.WaitForExit(4000)){throw 'LOCAL_DESKTOP_CLOSE_PENDING: confirm unsaved-work/exam dialog in the application, then run Stop-All again'}
        $state.Remove($name);Save-State
    }
    $process=Owned-Process 'Backend'
    if($null -ne $process){Stop-Process -Id $process.Id; $null=$process.WaitForExit(5000)}
    $state.Remove('Backend');Save-State;Write-Host 'Owned QuizAI applications stopped. PostgreSQL and unrelated processes untouched.'
}

$mutex=$null;$locked=$false
try {
    New-Item -ItemType Directory -Path $runtime -Force | Out-Null
    $algorithm=[Security.Cryptography.SHA256]::Create()
    try{$identity=([BitConverter]::ToString($algorithm.ComputeHash([Text.Encoding]::UTF8.GetBytes($root)))).Replace('-','')}finally{$algorithm.Dispose()}
    $mutex=New-Object Threading.Mutex($false,('Local\QuizAI-'+$identity))
    $locked=$mutex.WaitOne(10000)
    if(-not $locked){throw 'LOCAL_LAUNCH_ALREADY_RUNNING'}
    Load-State
    if($Action -in @('Stop','Restart')){Stop-OwnedSystem;if($Action -eq 'Stop'){exit 0}}
    Read-LocalSettings
    if($Action -eq 'Inspect') {
        [pscustomobject]@{Configuration='VALID_TARGETS';DevPasswordPresent=(-not [string]::IsNullOrWhiteSpace($config.QUIZAI_V2_DEV_DB_PASSWORD));TestPasswordPresent=(-not [string]::IsNullOrWhiteSpace($config.QUIZAI_V2_TEST_DB_PASSWORD));GeminiKeyPresent=(-not [string]::IsNullOrWhiteSpace($config.QUIZAI_GEMINI_API_KEY));DatabaseConnection='NOT_RUN';ProviderCalls=0} | ConvertTo-Json
        exit 0
    }
    Find-Java21
    if($Action -in @('Backend','All','Restart')){Start-Backend}
    if($Action -in @('Teacher','All','Restart')){Start-Desktop 'Teacher'}
    if($Action -in @('Student','All','Restart')){Start-Desktop 'Student'}
} catch {
    # All launcher failures are operator codes. Do not print config/parser/driver exception values.
    $message=[string]$_.Exception.Message
    if($message -match '^(LOCAL_|JAVA_21_|POSTGRESQL_)[A-Z0-9_]+(?:: [A-Za-z0-9 ,./;:_-]+)?$'){[Console]::Error.WriteLine($message)}
    else{[Console]::Error.WriteLine('LOCAL_LAUNCH_FAILED: check the private configuration shape and installed JDK; values withheld')}
    exit 1
} finally {if($locked -and $null -ne $mutex){$mutex.ReleaseMutex()};if($null -ne $mutex){$mutex.Dispose()}}
