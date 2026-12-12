[CmdletBinding()]
param(
    [switch]$ApplyV6ToTest,
    [string]$PreflightReport = '.gradle/task011-readiness-diagnostics/20261210T221143071/quizai_v2_test.json'
)

# Uses the existing v2Database/testAccountUpgrade Flyway action. No DEV/provision/backup actions.
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$repository = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
if (-not $ApplyV6ToTest) {
    Write-Host 'PREVIEW ONLY: offline checks -> freeze/verify exact signed release -> hidden TEST password -> V6 Flyway upgrade -> real PostgreSQL MVC/security integration and rollback.'
    Write-Host 'Run with -ApplyV6ToTest to authorize TEST only. No DEV connection, password change, HMAC change, Gemini or data deletion.'
    return
}
if (-not [IO.Path]::IsPathRooted($PreflightReport)) { $PreflightReport = Join-Path $repository $PreflightReport }
if (-not (Test-Path -LiteralPath $PreflightReport -PathType Leaf)) { throw 'Confirmed V5 TEST diagnostic report not found; provide -PreflightReport.' }
$report = Get-Content -LiteralPath $PreflightReport -Raw -Encoding UTF8 | ConvertFrom-Json
if ($report.Database -cne 'quizai_v2_test') { throw 'Preflight report must be TEST only.' }
$runDirectory = Join-Path $repository ('.gradle/task011-v6-test/' + (Get-Date -Format 'yyyyMMddTHHmmssfff'))
New-Item -ItemType Directory -Path $runDirectory -Force | Out-Null
$wrapper = Join-Path $repository 'gradlew.bat'
$saved = @{}
$names = @('JAVA_HOME','QUIZAI_V2_TEST_DB_URL','QUIZAI_V2_TEST_DB_USERNAME','QUIZAI_V2_TEST_DB_PASSWORD',
    'QUIZAI_V2_ACCOUNT_TEST_AUTHORIZATION','QUIZAI_V2_ACCOUNT_PREFLIGHT_REPORT','QUIZAI_V2_ACCOUNT_EVIDENCE_DIR',
    'QUIZAI_V2_DEV_DB_URL','QUIZAI_V2_DEV_DB_USERNAME','QUIZAI_V2_DEV_DB_PASSWORD','QUIZAI_V2_DEV_APPROVAL')
foreach ($name in $names) { $saved[$name] = [Environment]::GetEnvironmentVariable($name,'Process') }
$stages = [ordered]@{ Database='quizai_v2_test'; Offline='RUNNING'; Migration='NOT_RUN'; AccountIntegration='NOT_RUN'; Dev='HOLD'; Evidence=$runDirectory; SourceV6Sha256=(Get-FileHash -LiteralPath (Join-Path $PSScriptRoot 'src/main/resources/db/migration-v2/V6__v2_user_profile_login_identifiers.sql') -Algorithm SHA256).Hash.ToLowerInvariant() }
function Invoke-TestGradle([string[]]$Tasks,[string]$Log) {
    $previousPreference = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        & $wrapper -p $repository @Tasks --offline --console=plain --no-daemon --no-configuration-cache 2>&1 | Tee-Object -FilePath (Join-Path $runDirectory $Log)
        $exitCode = $LASTEXITCODE
    } finally { $ErrorActionPreference = $previousPreference }
    if ($exitCode -ne 0) { throw ('TEST gate failed; see ' + (Join-Path $runDirectory $Log) + '. No automatic retry, repair or reset.') }
}
try {
    $candidates = @()
    if ($saved['JAVA_HOME']) { $candidates += $saved['JAVA_HOME'] }
    foreach ($root in @((Join-Path $env:USERPROFILE '.jdks'), (Join-Path $env:ProgramFiles 'Eclipse Adoptium'), (Join-Path $env:ProgramFiles 'Java'))) {
        if (Test-Path -LiteralPath $root -PathType Container) { $candidates += @(Get-ChildItem -LiteralPath $root -Directory | Sort-Object Name -Descending | ForEach-Object {$_.FullName}) }
    }
    $selected = $null
    foreach ($candidate in $candidates) {
        $release = Join-Path $candidate 'release'
        if ((Test-Path -LiteralPath $release -PathType Leaf) -and ([IO.File]::ReadAllText($release) -match '(?m)^JAVA_VERSION="21(?:\.|\+|")') -and (Test-Path -LiteralPath (Join-Path $candidate 'bin/javac.exe'))) { $selected=$candidate; break }
    }
    if ($null -eq $selected) { throw 'Installed Java21 JDK required; no download or system setting change will be performed.' }
    $env:JAVA_HOME = $selected
    # Do not inherit DEV credentials/authorization into the TEST Gradle process. HMAC is untouched.
    foreach ($name in @('QUIZAI_V2_DEV_DB_URL','QUIZAI_V2_DEV_DB_USERNAME','QUIZAI_V2_DEV_DB_PASSWORD','QUIZAI_V2_DEV_APPROVAL')) { [Environment]::SetEnvironmentVariable($name,$null,'Process') }
    Invoke-TestGradle @(':quizai-server:v2SchemaTest',':quizai-server:compileIntegrationTestJava') '01-offline.log'
    Invoke-TestGradle @(':quizai-server:v2Database','-Pv2DatabaseAction=freezeRelease') '02-freeze.log'
    Invoke-TestGradle @(':quizai-server:v2Database','-Pv2DatabaseAction=verifyRelease') '03-verify-release.log'
    $stages.SourceReleaseSha256 = (Get-FileHash -LiteralPath (Join-Path $PSScriptRoot 'src/v2Schema/resources/db/v2-release.properties') -Algorithm SHA256).Hash.ToLowerInvariant()
    $stages.Offline = 'PASS'
    Write-Host 'Stop other TEST writers before continuing. Enter the existing dedicated quizai_v2_test password; never paste it into chat.'
    $secure = $null; $pointer = [IntPtr]::Zero
    try {
        $secure = Read-Host -Prompt 'Existing password for quizai_v2_test (hidden)' -AsSecureString
        $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
        $value = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
        if ([string]::IsNullOrWhiteSpace($value)) { throw 'TEST password missing; no database connection opened.' }
        $env:QUIZAI_V2_TEST_DB_PASSWORD = $value
    } finally {
        $value = $null
        if ($pointer -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer) }
        if ($null -ne $secure) { $secure.Dispose() }
    }
    $env:QUIZAI_V2_TEST_DB_URL = 'jdbc:postgresql://127.0.0.1:5432/quizai_v2_test'
    $env:QUIZAI_V2_TEST_DB_USERNAME = 'quizai_v2_test'
    $env:QUIZAI_V2_ACCOUNT_TEST_AUTHORIZATION = 'AUTHORIZE_TASK011_TEST'
    $env:QUIZAI_V2_ACCOUNT_PREFLIGHT_REPORT = [IO.Path]::GetFullPath($PreflightReport)
    $env:QUIZAI_V2_ACCOUNT_EVIDENCE_DIR = $runDirectory
    $stages.Migration = 'RUNNING'
    Invoke-TestGradle @(':quizai-server:v2Database','-Pv2DatabaseAction=testAccountUpgrade') '04-test-migration.log'
    $stages.Migration = 'PASS'
    # Includes the real production account MVC/security/services test and existing study-summary test.
    $stages.AccountIntegration = 'RUNNING'
    Invoke-TestGradle @(':quizai-server:v2IntegrationTest','--rerun-tasks') '05-real-postgres-integration.log'
    if (-not (Test-Path -LiteralPath (Join-Path $runDirectory 'account-integration-pass.properties'))) { throw 'Real account PostgreSQL rollback receipt missing; TEST not accepted.' }
    $stages.AccountIntegration = 'PASS'
    Write-Host 'TASK011 TEST PASS: V6, Java Flyway validation, real readiness/account REST/security and rollback. DEV REMAINS HOLD.'
} catch {
    foreach ($gate in @('Offline','Migration','AccountIntegration')) { if ($stages[$gate] -eq 'RUNNING') { $stages[$gate]='FAIL' } }
    throw
} finally {
    foreach ($name in $names) { [Environment]::SetEnvironmentVariable($name,$saved[$name],'Process') }
    $stages | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath (Join-Path $runDirectory 'summary.json') -Encoding UTF8
    Write-Host ('TEST evidence: ' + $runDirectory)
}
