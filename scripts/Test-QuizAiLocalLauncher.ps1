# Offline regression: production function bodies, mocked process launch, no SQL/provider calls.
Set-StrictMode -Version Latest
$ErrorActionPreference='Stop'
$repository=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$tokens=$null;$errors=$null
$ast=[Management.Automation.Language.Parser]::ParseFile((Join-Path $PSScriptRoot 'Start-QuizAiLocal.ps1'),[ref]$tokens,[ref]$errors)
if($errors.Count -ne 0){throw 'Launcher parse failed'}
foreach($definition in $ast.FindAll({param($node) $node -is [Management.Automation.Language.FunctionDefinitionAst]},$false)){Invoke-Expression $definition.Extent.Text}
function Assert-Local([bool]$Condition,[string]$Code){if(-not $Condition){throw $Code};$script:checks+=$Code}
$script:checks=@()
$script:root=Join-Path $repository ('build/task013/launcher-fixture-'+[Guid]::NewGuid().ToString('N'))
$script:runtime=Join-Path $root 'runtime';New-Item -ItemType Directory -Path $runtime -Force | Out-Null
$script:statePath=Join-Path $runtime 'processes.json';$script:state=@{}
$script:ConfigPath=Join-Path $root 'private.json'
$fixture=Get-Content -LiteralPath (Join-Path $repository 'config/quizai-local.example.json') -Raw -Encoding UTF8 | ConvertFrom-Json
$fixture.QUIZAI_V2_DEV_DB_PASSWORD='fixture-private-db';$fixture.QUIZAI_GEMINI_API_KEY='fixture-private-ai'
$fixture | ConvertTo-Json | Set-Content -LiteralPath $ConfigPath -Encoding UTF8
Read-LocalSettings
Assert-Local ($port -eq 18081 -and $baseUrl -ceq 'http://127.0.0.1:18081') 'TARGET_AND_PORT_VALID'
$fixture.QUIZAI_API_BASE_URL='http://127.0.0.1:19999';$fixture|ConvertTo-Json|Set-Content -LiteralPath $ConfigPath -Encoding UTF8
$rejected=$false;try{Read-LocalSettings}catch{$rejected=$_.Exception.Message -ceq 'LOCAL_API_URL_PORT_INVALID'}
Assert-Local $rejected 'MISMATCHED_PORT_REJECTED'
$fixture.QUIZAI_API_BASE_URL='http://127.0.0.1:18081';$fixture.QUIZAI_V2_DEV_DB_URL='jdbc:postgresql://127.0.0.1:5432/quizai_dev';$fixture|ConvertTo-Json|Set-Content -LiteralPath $ConfigPath -Encoding UTF8
$rejected=$false;try{Read-LocalSettings}catch{$rejected=$_.Exception.Message -ceq 'LOCAL_DEV_TARGET_REJECTED'}
Assert-Local $rejected 'LEGACY_TARGET_REJECTED'
$fixture.QUIZAI_V2_DEV_DB_URL='jdbc:postgresql://127.0.0.1:5432/quizai_v2_dev';$fixture|ConvertTo-Json|Set-Content -LiteralPath $ConfigPath -Encoding UTF8
Read-LocalSettings
foreach($relative in @('build.gradle','settings.gradle','gradle/wrapper/gradle-wrapper.properties','quizai-common/build.gradle','quizai-server/build.gradle','quizai-common/src/main/sample.txt','quizai-server/src/main/sample.txt')){
    $file=Join-Path $root $relative;New-Item -ItemType Directory -Path (Split-Path -Parent $file) -Force|Out-Null;Set-Content -LiteralPath $file -Value 'fixture'
}
$before=Source-Hash 'Backend';$again=Source-Hash 'Backend'
Assert-Local ($before -ceq $again) 'UNCHANGED_SOURCE_HASH_STABLE'
Add-Content -LiteralPath (Join-Path $root 'quizai-common/src/main/sample.txt') -Value 'changed'
Assert-Local ($before -cne (Source-Hash 'Backend')) 'SHARED_SOURCE_CHANGE_INVALIDATES_BUILD'
$script:java='C:\fixture\jdk21\bin\java.exe';$script:lastLaunch=$null
function Start-Process {
    param($FilePath,$ArgumentList,$WorkingDirectory,$WindowStyle,[switch]$PassThru,$RedirectStandardOutput,$RedirectStandardError)
    $script:lastLaunch=[pscustomobject]@{
        KeyPresent=(-not [string]::IsNullOrWhiteSpace($env:QUIZAI_GEMINI_API_KEY));
        DbPresent=(-not [string]::IsNullOrWhiteSpace($env:QUIZAI_V2_DEV_DB_PASSWORD));
        HmacPresent=(-not [string]::IsNullOrWhiteSpace($env:QUIZAI_CLASS_JOIN_CODE_KEY));
        ConfigPresent=(-not [string]::IsNullOrWhiteSpace($env:QUIZAI_LOCAL_CONFIG));
        Api=$env:QUIZAI_API_BASE_URL;Hidden=($WindowStyle -eq 'Hidden');Arguments=$ArgumentList
    }
    $script:fixtureProcess=[pscustomobject]@{Id=424242;StartTime=[DateTime]::UtcNow;Path=$FilePath;HasExited=$false}
    return $fixtureProcess
}
$saved=@{}
foreach($name in @('QUIZAI_GEMINI_API_KEY','QUIZAI_V2_DEV_DB_PASSWORD','QUIZAI_CLASS_JOIN_CODE_KEY')){$saved[$name]=[Environment]::GetEnvironmentVariable($name,'Process');[Environment]::SetEnvironmentVariable($name,'fixture-private-parent','Process')}
try {
    $null=Start-Java 'Teacher' '--module fixture'
    Assert-Local (-not $lastLaunch.KeyPresent -and -not $lastLaunch.DbPresent -and -not $lastLaunch.HmacPresent -and -not $lastLaunch.ConfigPresent) 'DESKTOP_ENV_HAS_NO_BACKEND_SECRETS'
    Assert-Local ($lastLaunch.Api -ceq $baseUrl -and -not $lastLaunch.Hidden) 'DESKTOP_GETS_PUBLIC_API_AND_VISIBLE_WINDOW'
    Assert-Local ($state.ContainsKey('Teacher') -and $env:QUIZAI_GEMINI_API_KEY -ceq 'fixture-private-parent') 'COMPONENT_NAME_AND_PARENT_ENV_PRESERVED'
    $null=Start-Java 'Backend' '-jar fixture.jar'
    Assert-Local ($lastLaunch.ConfigPresent -and -not $lastLaunch.KeyPresent -and -not $lastLaunch.DbPresent -and -not $lastLaunch.HmacPresent) 'BACKEND_READS_PRIVATE_FILE_WITHOUT_SECRET_ARGUMENTS'
    $receipt=Get-Content -LiteralPath $statePath -Raw
    Assert-Local (-not $receipt.Contains('fixture-private')) 'PROCESS_RECEIPT_HAS_NO_SECRETS'
} finally {foreach($name in $saved.Keys){[Environment]::SetEnvironmentVariable($name,$saved[$name],'Process')}}
function Get-Process {param($Id,$ErrorAction) return $script:fixtureProcess}
function Test-Port {param($TargetPort) return $true}
Set-Content -LiteralPath (Join-Path $runtime 'backend.ready.log') -Value 'Started QuizAIServerApplication'
Assert-Local (Backend-Ready) 'OWNED_GUARDED_BACKEND_RECEIPT_MATCHES'
Add-Content -LiteralPath $ConfigPath -Value ' '
Assert-Local (-not (Backend-Ready)) 'CHANGED_CONFIG_CANNOT_REUSE_OLD_BACKEND'
$state.Backend.StartTicks='0';$rejected=$false
try{$null=Owned-Process 'Backend'}catch{$rejected=$_.Exception.Message -like 'LOCAL_PROCESS_IDENTITY_CHANGED*'}
Assert-Local $rejected 'REUSED_PID_IDENTITY_REJECTED'
$fixture.QUIZAI_V2_DEV_DB_URL='jdbc:postgresql://127.0.0.1:5432/quizai_dev'
$fixture|ConvertTo-Json|Set-Content -LiteralPath $ConfigPath -Encoding UTF8
$rejected=$false
try{& (Join-Path $repository 'quizai-server/Invoke-V2ReadinessDiagnostics.ps1') -LocalConfigPath $ConfigPath}catch{$rejected=$_.Exception.Message -like 'LOCAL_CONFIG_TARGET_REJECTED*'}
Assert-Local $rejected 'READONLY_DIAGNOSTIC_REJECTS_WRONG_CONFIG_BEFORE_CONNECTION'
[pscustomobject]@{FixtureOnly=$true;Checks=$checks;ProviderCalls=0;DatabaseCalls=0;RealProcessStarts=0}|ConvertTo-Json -Depth 4
