# Actual packaged JavaFX applications, auth screens only. Isolated launcher fixture,
# no backend is started/reused, no login, no PostgreSQL or Gemini acceptance claim.
Set-StrictMode -Version Latest
$ErrorActionPreference='Stop'
$root=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$runtime=Join-Path $root ('build/task013/packaged-desktop-'+[Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $runtime -Force | Out-Null
$statePath=Join-Path $runtime 'processes.json';$state=@{}
$ConfigPath=Join-Path $runtime 'fixture.json'
Copy-Item -LiteralPath (Join-Path $root 'config/quizai-local.example.json') -Destination $ConfigPath
$config=Get-Content -LiteralPath $ConfigPath -Raw | ConvertFrom-Json
$baseUrl='http://127.0.0.1:19999';$port=19999
$tokens=$null;$errors=$null
$ast=[Management.Automation.Language.Parser]::ParseFile((Join-Path $PSScriptRoot 'Start-QuizAiLocal.ps1'),[ref]$tokens,[ref]$errors)
if($errors.Count -ne 0){throw 'Launcher syntax invalid'}
foreach($definition in $ast.FindAll({param($n)$n -is [Management.Automation.Language.FunctionDefinitionAst]},$false)){Invoke-Expression $definition.Extent.Text}
# Only the fixture bypasses a nonexistent backend prerequisite. Production never does.
function Backend-Ready {return $true}
function Ensure-Build([string]$Name){
    $module=if($Name -eq 'Teacher'){'quizai-admin'}else{'quizai-client'}
    return Join-Path $root ($module+'/build/install/'+$module+'/lib')
}
$results=@()
try {
    Find-Java21
    foreach($component in @('Teacher','Student')) {
        Start-Desktop $component
        $process=Owned-Process $component
        $results+=[pscustomobject]@{Application=$component;NativeWindow='PASS';RealPackagedJavaFx=$true}
        $null=$process.CloseMainWindow()
        if(-not $process.WaitForExit(5000)){throw 'Auth window did not close normally'}
        $state.Remove($component);Save-State
    }
    [pscustomobject]@{FixtureOnly=$true;Applications=$results;Backend='NOT_STARTED';Database='NOT_RUN';Provider='NOT_RUN'}|ConvertTo-Json -Depth 4|Set-Content -LiteralPath (Join-Path $runtime 'summary.json') -Encoding UTF8
    Write-Host ('PACKAGED_DESKTOP_NATIVE_FIXTURE_PASS: '+(Join-Path $runtime 'summary.json'))
} finally {
    foreach($component in @('Teacher','Student')) {
        $process=Owned-Process $component
        if($null -ne $process -and -not $process.HasExited){$null=$process.CloseMainWindow();if(-not $process.WaitForExit(2000)){Stop-Process -Id $process.Id}}
    }
}
