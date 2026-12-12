[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$TestEvidenceDirectory,
    [string]$BackupDirectory = (Join-Path $env:LOCALAPPDATA 'QuizAI/private-backups'),
    [string]$PostgresBin = (Join-Path $env:ProgramFiles 'PostgreSQL/18/bin')
)

# Backup only, after actual TEST acceptance. Does not migrate or restore any database.
Set-StrictMode -Version Latest
$ErrorActionPreference='Stop'
$repository=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$test=[IO.Path]::GetFullPath($TestEvidenceDirectory)
$summary=Get-Content -LiteralPath (Join-Path $test 'summary.json') -Raw -Encoding UTF8 | ConvertFrom-Json
if ($summary.Database -cne 'quizai_v2_test' -or $summary.Offline -cne 'PASS' -or $summary.Migration -cne 'PASS' -or $summary.AccountIntegration -cne 'PASS') { throw 'Actual TEST migration and account integration PASS required before DEV backup.' }
foreach($name in @('migration-pass.properties','account-integration-pass.properties')) {
    if(-not(Test-Path -LiteralPath (Join-Path $test $name) -PathType Leaf)){throw 'TEST pass receipts missing; no DEV connection opened.'}
}
function Read-Receipt([string]$Path) {
    $properties=@{}
    foreach($line in [IO.File]::ReadAllLines($Path)) {
        if($line -match '^([^#!][^=]*)=(.*)$'){$properties[$matches[1]]=$matches[2]}
    }
    return $properties
}
$migration=Read-Receipt (Join-Path $test 'migration-pass.properties')
$integration=Read-Receipt (Join-Path $test 'account-integration-pass.properties')
if($migration['database'] -cne 'quizai_v2_test' -or $migration['java_flyway_validation'] -cne 'PASS' -or $migration['existing_data_and_catalog'] -cne 'PASS' -or $integration['database'] -cne 'quizai_v2_test' -or $integration['postgres_account_mvc_security'] -cne 'PASS' -or $integration['java_readiness'] -cne 'PASS' -or $integration['transaction_rollback_and_existing_ids'] -cne 'PASS'){throw 'TEST acceptance receipts are incomplete; no DEV connection opened.'}
$release=(Get-FileHash -LiteralPath (Join-Path $PSScriptRoot 'src/v2Schema/resources/db/v2-release.properties') -Algorithm SHA256).Hash.ToLowerInvariant()
if($summary.SourceReleaseSha256 -cne $release -or $migration['release_sha256'] -cne $release){throw 'Release differs from the actual TEST acceptance; repeat controlled verification before DEV work.'}
$v6=(Get-FileHash -LiteralPath (Join-Path $PSScriptRoot 'src/main/resources/db/migration-v2/V6__v2_user_profile_login_identifiers.sql') -Algorithm SHA256).Hash.ToLowerInvariant()
if($summary.SourceV6Sha256 -cne $v6){throw 'V6 source differs from the accepted TEST run.'}
$directory=[IO.Path]::GetFullPath($BackupDirectory)
$repoPrefix=$repository.TrimEnd('\','/')+[IO.Path]::DirectorySeparatorChar
if($directory.Equals($repository,[StringComparison]::OrdinalIgnoreCase) -or $directory.StartsWith($repoPrefix,[StringComparison]::OrdinalIgnoreCase)){throw 'Private database backups must remain outside the Git repository.'}
foreach($tool in @('psql.exe','pg_dump.exe','pg_restore.exe')) {
    $exe=Join-Path $PostgresBin $tool
    if(-not(Test-Path -LiteralPath $exe -PathType Leaf)){throw 'PostgreSQL18 client tools required; provide -PostgresBin.'}
    $version=& $exe --version
    if($LASTEXITCODE -ne 0 -or $version -notmatch '\b18\.'){throw 'Only PostgreSQL18 backup tools are accepted.'}
}
New-Item -ItemType Directory -Path $directory -Force | Out-Null
$stem='quizai_v2_dev-before-v6-'+(Get-Date -Format 'yyyyMMddTHHmmssfff')+'-'+[Guid]::NewGuid().ToString('N')
$dump=Join-Path $directory ($stem+'.dump')
$toc=Join-Path $directory ($stem+'.toc.local.txt')
$receipt=Join-Path $directory ($stem+'.backup.json')
if((Test-Path -LiteralPath $dump) -or (Test-Path -LiteralPath $toc) -or (Test-Path -LiteralPath $receipt)){throw 'Backup destination collision; never overwrite.'}
$names=@('PGPASSWORD','PGOPTIONS','PGSERVICE','PGSERVICEFILE','PGPASSFILE','PGCONNECT_TIMEOUT')
$saved=@{};foreach($name in $names){$saved[$name]=[Environment]::GetEnvironmentVariable($name,'Process')}
function Format-BackupSqlFailure([string]$Stage,[int]$ExitCode,[string]$ErrorPath) {
    # Raw stderr may contain driver/row details. Surface SQLSTATE and safe categories only.
    $raw=if(Test-Path -LiteralPath $ErrorPath -PathType Leaf){[IO.File]::ReadAllText($ErrorPath)}else{''}
    $match=[regex]::Match($raw,'(?i)\b(?:ERROR|FATAL|PANIC):\s*([0-9A-Z]{5}):')
    $state=if($match.Success){$match.Groups[1].Value.ToUpperInvariant()}else{'UNAVAILABLE'}
    $reason=switch($state) {
        '42883' {'undefined PostgreSQL function or operator'}
        '42804' {'PostgreSQL datatype mismatch'}
        '42601' {'SQL syntax error'}
        '42501' {'PostgreSQL permission denied'}
        '42P01' {'required schema relation missing'}
        '42703' {'required schema column missing'}
        '28P01' {'PostgreSQL authentication failed; use the existing DEV password'}
        '3D000' {'target database does not exist'}
        default {'PostgreSQL/client rejected the read-only query'}
    }
    # Allow only known PostgreSQL array type names, never arbitrary error payloads/SQL lines.
    $types='(?:character\s+varying|varchar|text|integer|bigint|smallint|name|uuid|boolean|numeric)\[\]'
    $operator=[regex]::Match($raw,('(?i)operator\s+does\s+not\s+exist:\s*('+$types+')\s*=\s*('+$types+')'))
    if($state -eq '42883' -and $operator.Success){$reason='operator does not exist: '+($operator.Groups[1].Value -replace '\s+',' ')+' = '+($operator.Groups[2].Value -replace '\s+',' ')}
    return ('DEV backup '+$Stage+' SQL failed; exit='+$ExitCode+'; SQLSTATE='+$state+'; '+$reason+'. Private diagnostics: '+$ErrorPath+'. No dump/migration continuation.')
}
function Invoke-BackupReadOnlyPsql([string]$Sql,[string]$Stage) {
    $errorFile=Join-Path $directory ($stem+'.'+$Stage+'-error.local.txt')
    $previous=$ErrorActionPreference
    try {
        $ErrorActionPreference='Continue'
        $raw=@(& (Join-Path $PostgresBin 'psql.exe') -X -q -A -t -w -h 127.0.0.1 -p 5432 -U quizai_v2_dev -d quizai_v2_dev -v ON_ERROR_STOP=1 -v VERBOSITY=verbose -c $Sql 2>$errorFile)
        $code=$LASTEXITCODE
    } finally {$ErrorActionPreference=$previous}
    if($code -ne 0){throw (Format-BackupSqlFailure $Stage $code $errorFile)}
    return $raw
}
function Get-DevFingerprints {
    # Fixed approved allowlist; only counts/opaque aggregate digests leave PostgreSQL.
    $tables=@('ai_conversations','ai_messages','assignment_questions','assignment_recipients','assignments','attempt_answers','attempts','audit_events','auth_sessions','class_members','classes','documents','practice_answers','practice_session_questions','practice_sessions','question_banks','question_options','question_versions','questions','quiz_questions','quizzes','subjects','topics','users')
    $parts=@(foreach($table in $tables){"SELECT '$table' AS name,count(*)::text||'|'||md5(coalesce(string_agg(id::text,',' ORDER BY id),''))||'|'||md5(coalesce(string_agg(md5(to_jsonb(t)::text),'' ORDER BY id),'')) AS fingerprint FROM public.$table t"})
    $query="BEGIN READ ONLY; SET LOCAL TIME ZONE 'UTC'; SET LOCAL statement_timeout='60s'; SELECT json_object_agg(name,fingerprint ORDER BY name) FROM ("+($parts -join ' UNION ALL ')+") x; ROLLBACK;"
    $raw=@(Invoke-BackupReadOnlyPsql $query 'fingerprint')
    return (($raw -join '')|ConvertFrom-Json)
}
$secure=$null;$pointer=[IntPtr]::Zero
try {
    $secure=Read-Host -Prompt 'Existing password for quizai_v2_dev (hidden; backup only)' -AsSecureString
    $pointer=[Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    $value=[Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
    if([string]::IsNullOrWhiteSpace($value)){throw 'Password missing; no database connection opened.'}
    $env:PGPASSWORD=$value;$value=$null
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer);$pointer=[IntPtr]::Zero
    $env:PGOPTIONS='-c default_transaction_read_only=on'
    $env:PGSERVICE=$null;$env:PGSERVICEFILE=$null;$env:PGPASSFILE=Join-Path $directory 'unused-password-file';$env:PGCONNECT_TIMEOUT='5'
    $sql=@'
BEGIN READ ONLY;
SET LOCAL search_path=public,pg_catalog;
SELECT current_database()='quizai_v2_dev' AND current_user='quizai_v2_dev' AND session_user=current_user
 AND (SELECT pg_get_userbyid(datdba)=current_user FROM pg_database WHERE datname=current_database())
 AND current_setting('server_version_num')::int/10000=18
 AND (inet_server_addr()='127.0.0.1'::inet) AND inet_server_port()=5432
 AND (SELECT NOT rolsuper AND NOT rolcreatedb AND NOT rolcreaterole AND NOT rolreplication AND NOT rolbypassrls FROM pg_roles WHERE rolname=current_user)
 AND (SELECT pg_get_userbyid(nspowner) IN ('pg_database_owner',current_user) FROM pg_namespace WHERE nspname='public')
 AND has_schema_privilege(current_user,'public','USAGE') AND has_schema_privilege(current_user,'public','CREATE')
 AND (SELECT count(*)=24 FROM pg_tables WHERE schemaname='public' AND tablename<>'flyway_schema_history')
 AND (SELECT count(*)=62 FROM pg_constraint k JOIN pg_class t ON t.oid=k.conrelid JOIN pg_namespace n ON n.oid=t.relnamespace WHERE n.nspname='public' AND t.relname<>'flyway_schema_history' AND k.contype='c')
 AND (SELECT count(*)=5 AND bool_and(success AND type='SQL') AND array_agg(version::text ORDER BY installed_rank)=ARRAY['1','2','3','4','5']::text[]
      AND array_agg(checksum ORDER BY installed_rank)=ARRAY[-687492251,2042360829,-1945806434,-970986061,-1233916456] FROM public.flyway_schema_history);
ROLLBACK;
'@
    $identity=@(Invoke-BackupReadOnlyPsql $sql 'identity')
    if(($identity -join '').Trim() -cne 't'){throw 'DEV target/owner/V5 history guard rejected (SQL executed successfully); no dump or migration performed.'}
    $before=Get-DevFingerprints
    $oldPreference=$ErrorActionPreference
    try {
        $ErrorActionPreference='Continue'
        & (Join-Path $PostgresBin 'pg_dump.exe') --no-password --host=127.0.0.1 --port=5432 --username=quizai_v2_dev --dbname=quizai_v2_dev --format=custom --file=$dump 2>(Join-Path $directory ($stem+'.dump-error.local.txt'))
        $dumpExit=$LASTEXITCODE
    } finally {$ErrorActionPreference=$oldPreference}
    if($dumpExit -ne 0 -or -not(Test-Path -LiteralPath $dump) -or (Get-Item -LiteralPath $dump).Length -lt 1024){throw 'Backup did not complete; keep artifacts for inspection. DEV remains HOLD.'}
    & (Join-Path $PostgresBin 'pg_restore.exe') --list --file=$toc $dump
    if($LASTEXITCODE -ne 0 -or -not(Select-String -LiteralPath $toc -Pattern 'TABLE public users' -Quiet)){throw 'Backup TOC verification failed. No restore or migration was attempted.'}
    $after=Get-DevFingerprints
    if(($before|ConvertTo-Json -Compress) -cne ($after|ConvertTo-Json -Compress)){throw 'DEV data changed during backup. Keep the archive, stop writers and take a new backup; migration remains HOLD.'}
    [ordered]@{Database='quizai_v2_dev';BeforeVersion='5';Backup=$dump;Bytes=(Get-Item -LiteralPath $dump).Length;Sha256=(Get-FileHash -LiteralPath $dump -Algorithm SHA256).Hash.ToLowerInvariant();PgRestoreList='PASS';RestoreIntoIsolatedDatabase='NOT_RUN';TestEvidence=$test;SourceV6Sha256=$v6;SourceReleaseSha256=$release;DataFingerprints=$before;DevMigration='NOT_AUTHORIZED'} | ConvertTo-Json -Depth 6 | Set-Content -LiteralPath $receipt -Encoding UTF8
    Write-Host ('DEV backup verified for existence/size/SHA256/readable TOC: '+$dump)
    Write-Host ('Private receipt: '+$receipt)
    Write-Host 'Recoverability evidence is TOC-only; no restore has been tested. DEV migration still requires explicit owner confirmation.'
} finally {
    $value=$null
    if($pointer -ne [IntPtr]::Zero){[Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)}
    if($null -ne $secure){$secure.Dispose()}
    foreach($name in $names){[Environment]::SetEnvironmentVariable($name,$saved[$name],'Process')}
}
