[CmdletBinding()]
param(
    [switch]$ApplyV6ToDev,
    [switch]$ReadOnlyPreflight,
    [string]$PreflightEvidenceDirectory,
    [string]$TestEvidenceDirectory = '.gradle/task011-v6-test/20261210T230340723',
    [string]$BackupReceiptFile,
    [string]$PostgresBin = (Join-Path $env:ProgramFiles 'PostgreSQL/18/bin')
)

# Official Flyway operator task only; TEST is not rerun and the accepted release is never refrozen.
Set-StrictMode -Version Latest
$ErrorActionPreference='Stop'
$repository=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
if($ApplyV6ToDev -and $ReadOnlyPreflight){throw 'Read-only preflight and DEV migration are mutually exclusive.'}
if(-not $ApplyV6ToDev -and -not $ReadOnlyPreflight) {
    Write-Host 'PREVIEW ONLY: verify accepted TEST/source, private backup SHA256/size/PostgreSQL18 TOC, offline guards; exact Terminal confirmation; hidden DEV password; official Flyway V6 only; production readiness/data preservation.'
    Write-Host 'Use -ApplyV6ToDev -BackupReceiptFile <private backup.json> only after stopping all DEV writers. No TEST rerun, HMAC change, Gemini, restore or cleanup.'
    return
}
if([string]::IsNullOrWhiteSpace($BackupReceiptFile)){throw 'Explicit private backup receipt required; no prompt or database connection.'}
if($ApplyV6ToDev -and [string]::IsNullOrWhiteSpace($PreflightEvidenceDirectory)){throw 'Live read-only preflight PASS evidence required before migration; run -ReadOnlyPreflight first.'}
if(-not [IO.Path]::IsPathRooted($TestEvidenceDirectory)){$TestEvidenceDirectory=Join-Path $repository $TestEvidenceDirectory}
$test=[IO.Path]::GetFullPath($TestEvidenceDirectory)
$backup=[IO.Path]::GetFullPath($BackupReceiptFile)
if(-not(Test-Path -LiteralPath $backup -PathType Leaf)){throw 'Private backup receipt missing; no database connection.'}
$summary=Get-Content -LiteralPath (Join-Path $test 'summary.json') -Raw -Encoding UTF8|ConvertFrom-Json
if($summary.Database -cne 'quizai_v2_test' -or $summary.Offline -cne 'PASS' -or $summary.Migration -cne 'PASS' -or $summary.AccountIntegration -cne 'PASS'){throw 'Actual TEST PASS required; no database connection.'}
$v6=(Get-FileHash -LiteralPath (Join-Path $PSScriptRoot 'src/main/resources/db/migration-v2/V6__v2_user_profile_login_identifiers.sql') -Algorithm SHA256).Hash.ToLowerInvariant()
$release=(Get-FileHash -LiteralPath (Join-Path $PSScriptRoot 'src/v2Schema/resources/db/v2-release.properties') -Algorithm SHA256).Hash.ToLowerInvariant()
if($summary.SourceV6Sha256 -cne $v6 -or $summary.SourceReleaseSha256 -cne $release){throw 'TEST source hashes differ. Stop; do not refreeze or conceal drift.'}
if($ApplyV6ToDev) {
    $prior=Get-Content -LiteralPath (Join-Path $PreflightEvidenceDirectory 'summary.json') -Raw -Encoding UTF8|ConvertFrom-Json
    if($null -eq $prior.PSObject.Properties['ReadOnlyPreflight'] -or $null -eq $prior.PSObject.Properties['BackupReceiptSha256']){throw 'Selected evidence is not a successful live read-only preflight.'}
    if($prior.Database -cne 'quizai_v2_dev' -or $prior.ReadOnlyPreflight -cne 'PASS' -or $prior.SourceReleaseSha256 -cne $release -or $prior.BackupReceiptSha256 -cne (Get-FileHash -LiteralPath $backup -Algorithm SHA256).Hash.ToLowerInvariant() -or -not(Test-Path -LiteralPath (Join-Path $PreflightEvidenceDirectory 'read-only-preflight-pass.properties'))){throw 'Live preflight evidence does not match this accepted release and existing backup receipt.'}
}
$run=Join-Path $repository ('.gradle/task011-v6-dev/'+(Get-Date -Format 'yyyyMMddTHHmmssfff')+'-'+[Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $run | Out-Null
$status=[ordered]@{Database='quizai_v2_dev';TestEvidence='PASS';SourceV6Sha256=$v6;SourceReleaseSha256=$release;BackupReceiptSha256=(Get-FileHash -LiteralPath $backup -Algorithm SHA256).Hash.ToLowerInvariant();OfflineAndBackup='RUNNING';ReadOnlyPreflight='NOT_RUN';OwnerConfirmation='NOT_GIVEN';MigrationAndReadiness='NOT_RUN';Runtime='NOT_RUN';Evidence=$run}
$names=@('JAVA_HOME','QUIZAI_V6_TEST_EVIDENCE','QUIZAI_V6_DEV_EVIDENCE','QUIZAI_V6_DEV_BACKUP_RECEIPT','QUIZAI_V6_PG_RESTORE','QUIZAI_V2_ACCOUNT_DEV_AUTHORIZATION','QUIZAI_V2_DEV_DB_URL','QUIZAI_V2_DEV_DB_USERNAME','QUIZAI_V2_DEV_DB_PASSWORD','QUIZAI_V2_TEST_DB_URL','QUIZAI_V2_TEST_DB_USERNAME','QUIZAI_V2_TEST_DB_PASSWORD','QUIZAI_V2_ACCOUNT_TEST_AUTHORIZATION')
$saved=@{};foreach($name in $names){$saved[$name]=[Environment]::GetEnvironmentVariable($name,'Process')}
function Invoke-DevGradle([string[]]$Tasks,[string]$Log) {
    $previous=$ErrorActionPreference
    try {
        $ErrorActionPreference='Continue'
        & (Join-Path $repository 'gradlew.bat') -p $repository @Tasks --offline --console=plain --no-daemon --no-configuration-cache 2>&1|Tee-Object -FilePath (Join-Path $run $Log)
        $code=$LASTEXITCODE
    } finally {$ErrorActionPreference=$previous}
    if($code -ne 0){throw ('DEV gate failed; inspect '+(Join-Path $run $Log)+'. No automatic retry/repair/restore.')}
}
try {
    $candidates=@();if($saved['JAVA_HOME']){$candidates+=$saved['JAVA_HOME']}
    foreach($root in @((Join-Path $env:USERPROFILE '.jdks'),(Join-Path $env:ProgramFiles 'Eclipse Adoptium'),(Join-Path $env:ProgramFiles 'Java'))) {
        if(Test-Path -LiteralPath $root -PathType Container){$candidates+=@(Get-ChildItem -LiteralPath $root -Directory|Sort-Object Name -Descending|ForEach-Object {$_.FullName})}
    }
    $jdk=$null
    foreach($candidate in $candidates){$metadata=Join-Path $candidate 'release';if((Test-Path -LiteralPath $metadata -PathType Leaf) -and ([IO.File]::ReadAllText($metadata) -match '(?m)^JAVA_VERSION="21(?:\.|\+|")') -and (Test-Path -LiteralPath (Join-Path $candidate 'bin/javac.exe'))){$jdk=$candidate;break}}
    if($null -eq $jdk){throw 'Installed Java21 JDK required; no download or system configuration change.'}
    $env:JAVA_HOME=$jdk
    foreach($name in @('QUIZAI_V2_TEST_DB_URL','QUIZAI_V2_TEST_DB_USERNAME','QUIZAI_V2_TEST_DB_PASSWORD','QUIZAI_V2_ACCOUNT_TEST_AUTHORIZATION','QUIZAI_V2_DEV_DB_PASSWORD','QUIZAI_V2_ACCOUNT_DEV_AUTHORIZATION')){[Environment]::SetEnvironmentVariable($name,$null,'Process')}
    $env:QUIZAI_V6_TEST_EVIDENCE=$test
    $env:QUIZAI_V6_DEV_EVIDENCE=$run
    $env:QUIZAI_V6_DEV_BACKUP_RECEIPT=$backup
    $env:QUIZAI_V6_PG_RESTORE=Join-Path $PostgresBin 'pg_restore.exe'
    # No freezeRelease, integrationTest, TEST connection or Flyway migration in this first action.
    Invoke-DevGradle @(':quizai-server:v2Database','-Pv2DatabaseAction=verifyDevUpgradeEvidence',':quizai-server:bootJar') '01-offline-backup.log'
    $status.OfflineAndBackup='PASS'
    Write-Host 'Keep all DEV application writers stopped until migration completes. Backup recovery has been checked by TOC only; no restore is performed.'
    if($ApplyV6ToDev) {
        $phrase=Read-Host 'Type exactly MIGRATE quizai_v2_dev V5 TO V6 to authorize this DEV operation'
        if($phrase -cne 'MIGRATE quizai_v2_dev V5 TO V6'){throw 'DEV confirmation not given; no database connection or migration.'}
        $status.OwnerConfirmation='GIVEN_AT_TERMINAL'
    } else {$status.OwnerConfirmation='NOT_REQUIRED_READ_ONLY'}
    $secure=$null;$pointer=[IntPtr]::Zero
    try {
        $secure=Read-Host -Prompt 'Existing quizai_v2_dev password (hidden; never paste into chat)' -AsSecureString
        $pointer=[Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
        $value=[Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
        if([string]::IsNullOrWhiteSpace($value)){throw 'Password missing; no database connection.'}
        $env:QUIZAI_V2_DEV_DB_PASSWORD=$value
    } finally {$value=$null;if($pointer -ne [IntPtr]::Zero){[Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)};if($null -ne $secure){$secure.Dispose()}}
    $env:QUIZAI_V2_DEV_DB_URL='jdbc:postgresql://127.0.0.1:5432/quizai_v2_dev'
    $env:QUIZAI_V2_DEV_DB_USERNAME='quizai_v2_dev'
    if($ReadOnlyPreflight) {
        $status.ReadOnlyPreflight='RUNNING'
        Invoke-DevGradle @(':quizai-server:v2Database','-Pv2DatabaseAction=devReadOnlyPreflight') '02-dev-read-only-preflight.log'
        if(-not(Test-Path -LiteralPath (Join-Path $run 'read-only-preflight-pass.properties'))){throw 'Live read-only preflight receipt missing.'}
        $status.ReadOnlyPreflight='PASS'
        Write-Host 'DEV READ-ONLY PREFLIGHT PASS. No migration or business writes. Stop and present this evidence for review.'
        return
    }
    $env:QUIZAI_V2_ACCOUNT_DEV_AUTHORIZATION='AUTHORIZE_TASK011_DEV_V6'
    $status.MigrationAndReadiness='RUNNING'
    Invoke-DevGradle @(':quizai-server:v2Database','-Pv2DatabaseAction=devAccountUpgrade') '02-dev-migration.log'
    if(-not(Test-Path -LiteralPath (Join-Path $run 'dev-migration-pass.properties'))){throw 'DEV verification receipt missing; do not start applications.'}
    $status.MigrationAndReadiness='PASS'
    Write-Host 'TASK011 DEV PASS: Flyway V6; production readiness and old data/UUID/FK preservation. Start backend separately with the SAME existing HMAC key.'
} catch {
    foreach($gate in @('OfflineAndBackup','ReadOnlyPreflight','MigrationAndReadiness')){if($status[$gate] -eq 'RUNNING'){$status[$gate]='FAIL'}}
    throw
} finally {
    foreach($name in $names){[Environment]::SetEnvironmentVariable($name,$saved[$name],'Process')}
    $status|ConvertTo-Json -Depth 6|Set-Content -LiteralPath (Join-Path $run 'summary.json') -Encoding UTF8
    Write-Host ('DEV evidence: '+$run)
}
