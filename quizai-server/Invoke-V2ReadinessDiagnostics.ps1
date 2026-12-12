[CmdletBinding()]
param([string]$PsqlPath,[string]$LocalConfigPath)

# PowerShell 5.1. This script never starts the backend or changes a database.
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$repository = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$sourcePath = Join-Path $PSScriptRoot 'src/main/java/com/quizai/server/v2/foundation/V2Readiness.java'
$sqlPath = Join-Path $PSScriptRoot 'src/test/resources/db/v2/v2_readiness_diagnostics.sql'
$migrationPath = Join-Path $PSScriptRoot 'src/main/resources/db/migration-v2'
$reportDirectory = Join-Path $repository ('.gradle/task011-readiness-diagnostics/' + (Get-Date -Format 'yyyyMMddTHHmmssfff'))
$localSettings = $null
if (-not [string]::IsNullOrWhiteSpace($LocalConfigPath)) {
    try { $localSettings = Get-Content -LiteralPath $LocalConfigPath -Raw -Encoding UTF8 | ConvertFrom-Json }
    catch { throw 'LOCAL_CONFIG_UNREADABLE: values withheld; no database connection attempted' }
    foreach ($target in @('DEV','TEST')) {
        $databaseName = 'quizai_v2_' + $target.ToLowerInvariant()
        $prefix = 'QUIZAI_V2_' + $target + '_DB_'
        if ($localSettings.($prefix+'USERNAME') -cne $databaseName -or $localSettings.($prefix+'URL') -notmatch ('^jdbc:postgresql://(127\.0\.0\.1|localhost):5432/'+$databaseName+'$')) {
            throw 'LOCAL_CONFIG_TARGET_REJECTED: no database connection attempted'
        }
        if ([string]::IsNullOrWhiteSpace($localSettings.($prefix+'PASSWORD'))) { throw 'LOCAL_CONFIG_PASSWORD_MISSING: fill the private local file; no prompt or connection attempted' }
    }
}

function Get-RequiredMatch([string]$Text, [string]$Pattern, [string]$Group = 'value') {
    $match = [regex]::Match($Text, $Pattern, [Text.RegularExpressions.RegexOptions]::Singleline)
    if (-not $match.Success) { throw 'Readiness source contract changed; update this diagnostic before using it.' }
    return $match.Groups[$Group].Value
}

function Get-ReadinessContract([string]$Text) {
    $tables = Get-RequiredMatch $Text 'TABLES\s*=\s*Set\.of\((?<value>.*?)\);'
    $versions = Get-RequiredMatch $Text 'Set\.of\((?<value>"1"\s*,.*?)\)\.equals\(versions\)'
    return [pscustomobject]@{
        Tables = @([regex]::Matches($tables, '"([a-z_]+)"') | ForEach-Object { $_.Groups[1].Value } | Sort-Object)
        Versions = @([regex]::Matches($versions, '"(\d+)"') | ForEach-Object { $_.Groups[1].Value } | Sort-Object)
        History = [int](Get-RequiredMatch $Text 'Integer\.valueOf\((?<value>\d+)\)\.equals\(history\)')
        Pk = [int](Get-RequiredMatch $Text 'SELECT pk=(?<value>\d+) AND fk=')
        Fk = [int](Get-RequiredMatch $Text 'AND fk=(?<value>\d+) AND uq=')
        Uq = [int](Get-RequiredMatch $Text 'AND uq=(?<value>\d+) AND ck=')
        Ck = [int](Get-RequiredMatch $Text 'AND ck=(?<value>\d+)')
        Triggers = [int](Get-RequiredMatch $Text "t\.tgenabled='O'\)=(?<value>\d+)")
        Functions = [int](Get-RequiredMatch $Text 'p\.proowner\)=current_user\)=(?<value>\d+) FROM counts')
        ValidationCount = [int](Get-RequiredMatch $Text 'validation\.validateCount != (?<value>\d+)')
    }
}

function Compare-ReadinessContract($Actual, $History, $Contract, $Migrations) {
    $failed = [Collections.Generic.List[string]]::new()
    if ($Actual.identity.identity_ok -ne $true) { $failed.Add('IDENTITY') }
    if ($Actual.schema_owner_ok -ne $true) { $failed.Add('SCHEMA_OWNER') }
    if ($Actual.counts.pk -ne $Contract.Pk -or $Actual.counts.fk -ne $Contract.Fk -or
        $Actual.counts.uq -ne $Contract.Uq -or $Actual.counts.ck -ne $Contract.Ck -or
        $Actual.enabled_triggers -ne $Contract.Triggers -or $Actual.owned_functions -ne $Contract.Functions) {
        $failed.Add('INTEGRITY_OBJECTS')
    }
    if ((@($Actual.business_tables | Sort-Object) -join ',') -cne ($Contract.Tables -join ',')) { $failed.Add('BUSINESS_TABLES') }
    if ($Actual.foreign_owners -ne 0) { $failed.Add('RELATION_OWNERS') }
    if ($Actual.unexpected_schemas -ne 0) { $failed.Add('UNEXPECTED_SCHEMAS') }
    if ($null -eq $History) { $failed.Add('HISTORY_QUERY_UNAVAILABLE') }
    elseif (@($History).Count -ne $Contract.History) { $failed.Add('HISTORY_COUNT') }
    $versions = @($History | Where-Object { $null -ne $_ -and $_.success -eq $true -and $_.type -ceq 'SQL' } | ForEach-Object { $_.version } | Sort-Object -Unique)
    if (($versions -join ',') -ne ($Contract.Versions -join ',')) { $failed.Add('MIGRATION_VERSIONS') }
    $checksumProblems = [Collections.Generic.List[string]]::new()
    foreach ($row in @($History)) {
        if ($null -eq $row) { continue }
        $expected = @($Migrations | Where-Object { $_.Version -eq $row.version })
        if ($expected.Count -ne 1 -or $row.success -ne $true -or $row.type -cne 'SQL') {
            $checksumProblems.Add('UNRESOLVED_OR_UNSUCCESSFUL_HISTORY'); continue
        }
        if ($null -eq $row.checksum -or [int]$row.checksum -ne $expected[0].Checksum -or $row.script -cne $expected[0].Script) {
            $checksumProblems.Add('V' + $row.version + '_SCRIPT_OR_CHECKSUM')
        }
    }
    return [pscustomobject]@{
        FailedSourceGuards = @($failed.ToArray())
        AppliedMigrationProblems = @($checksumProblems.ToArray())
        SuccessfulVersions = $versions
        MissingSourceVersions = @($Contract.Versions | Where-Object { $_ -notin $versions })
        JavaFlywayValidate = 'NOT_RUN: catalog/CRC comparison only; no Java application started'
    }
}

if (-not ('QuizAiV2ReadOnlyChecksum' -as [type])) {
    Add-Type -TypeDefinition @'
using System;
using System.IO;
using System.Text;
public static class QuizAiV2ReadOnlyChecksum {
    public static int Compute(byte[] bytes) {
        uint crc = 0xffffffffu;
        using (var reader = new StringReader(Encoding.UTF8.GetString(bytes))) {
            string line; bool first = true;
            while ((line = reader.ReadLine()) != null) {
                if (first && line.Length > 0 && line[0] == '\ufeff') line = line.Substring(1);
                first = false;
                foreach (byte b in Encoding.UTF8.GetBytes(line)) {
                    crc ^= b;
                    for (int i=0; i<8; i++) crc = (crc & 1) != 0 ? (crc >> 1) ^ 0xedb88320u : crc >> 1;
                }
            }
        }
        return unchecked((int)(crc ^ 0xffffffffu));
    }
}
'@
}

function Get-MigrationChecksums([string]$Directory) {
    foreach ($file in (Get-ChildItem -LiteralPath $Directory -Filter 'V*__*.sql' | Sort-Object Name)) {
        if ($file.Name -notmatch '^V(\d+)__') { throw 'Invalid migration filename' }
        [pscustomobject]@{ Version=$Matches[1]; Script=$file.Name; Checksum=[QuizAiV2ReadOnlyChecksum]::Compute([IO.File]::ReadAllBytes($file.FullName)) }
    }
}

function Get-PackagedMigrations([string]$ServerDirectory) {
    $library = Join-Path $ServerDirectory 'build/libs'
    if (-not (Test-Path -LiteralPath $library -PathType Container)) { return }
    $jars = @(Get-ChildItem -LiteralPath $library -Filter '*.jar' | Where-Object { $_.Name -notmatch '-plain\.jar$|-sources\.jar$' })
    if ($jars.Count -ne 1) { return }
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [IO.Compression.ZipFile]::OpenRead($jars[0].FullName)
    try {
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName -match '^BOOT-INF/classes/db/migration-v2/(V(\d+)__[^/]+\.sql)$') {
                $script = $Matches[1]; $version = $Matches[2]
                $stream = $entry.Open(); $buffer = [IO.MemoryStream]::new()
                try { $stream.CopyTo($buffer); [pscustomobject]@{Version=$version;Script=$script;Checksum=[QuizAiV2ReadOnlyChecksum]::Compute($buffer.ToArray())} }
                finally { $stream.Dispose(); $buffer.Dispose() }
            }
        }
    } finally { $zip.Dispose() }
}

if ([string]::IsNullOrWhiteSpace($PsqlPath)) {
    $command = Get-Command psql.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($null -ne $command) { $PsqlPath = $command.Source }
    else {
        $postgres = Join-Path $env:ProgramFiles 'PostgreSQL'
        if (Test-Path -LiteralPath $postgres -PathType Container) {
            foreach ($version in (Get-ChildItem -LiteralPath $postgres -Directory | Sort-Object { [int]($_.Name -replace '\D.*$', '') } -Descending)) {
                $candidate = Join-Path $version.FullName 'bin/psql.exe'
                if (Test-Path -LiteralPath $candidate -PathType Leaf) { $PsqlPath = $candidate; break }
            }
        }
    }
}
if ([string]::IsNullOrWhiteSpace($PsqlPath) -or -not (Test-Path -LiteralPath $PsqlPath -PathType Leaf)) { throw 'psql.exe not found. Install PostgreSQL client or provide -PsqlPath.' }
$source = [IO.File]::ReadAllText($sourcePath, [Text.Encoding]::UTF8)
$contract = Get-ReadinessContract $source
$migrations = @(Get-MigrationChecksums $migrationPath)
$packaged = @(Get-PackagedMigrations $PSScriptRoot)
if ($migrations.Count -ne $contract.ValidationCount) { throw 'Local SQL inventory does not match readiness source; no database connection opened.' }
New-Item -ItemType Directory -Path $reportDirectory -Force | Out-Null
$contract | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath (Join-Path $reportDirectory 'source-contract.json') -Encoding UTF8
Write-Host 'Read-only PostgreSQL metadata diagnosis. Do not paste passwords or HMAC keys into chat.'
Write-Host ('psql: ' + $PsqlPath)
Write-Host ('Source contract: history=' + $contract.History + '; CHECK=' + $contract.Ck + '; tables=' + $contract.Tables.Count)
Write-Host 'Java Flyway validation and database migrations will NOT be executed.'
$summaries = @()
foreach ($database in @('quizai_v2_dev', 'quizai_v2_test')) {
    $saved = @{}
    $variables = @('PGPASSWORD','PGOPTIONS','PGCLIENTENCODING','PGCONNECT_TIMEOUT','PGSERVICE','PGSERVICEFILE','PGPASSFILE')
    foreach ($name in $variables) { $saved[$name] = [Environment]::GetEnvironmentVariable($name, 'Process') }
    $secure = $null; $pointer = [IntPtr]::Zero; $plain = $null
    $previousConsoleEncoding = [Console]::OutputEncoding
    try {
        if ($null -ne $localSettings) {
            $target = if ($database -ceq 'quizai_v2_dev') { 'DEV' } else { 'TEST' }
            $plain = $localSettings.('QUIZAI_V2_'+$target+'_DB_PASSWORD')
        } else {
            $secure = Read-Host -Prompt ('Password for dedicated role ' + $database + ' (hidden)') -AsSecureString
            $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
            $plain = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
        }
        if ([string]::IsNullOrWhiteSpace($plain)) { throw 'Empty password; no connection attempted' }
        [Environment]::SetEnvironmentVariable('PGPASSWORD', $plain, 'Process')
        $plain = $null
        if ($pointer -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer); $pointer = [IntPtr]::Zero }
        $env:PGOPTIONS = '-c default_transaction_read_only=on -c statement_timeout=15000 -c lock_timeout=3000'
        $env:PGCLIENTENCODING = 'UTF8'; $env:PGCONNECT_TIMEOUT = '5'
        [Console]::OutputEncoding = [Text.UTF8Encoding]::new($false)
        $env:PGSERVICE = $null; $env:PGSERVICEFILE = $null
        $env:PGPASSFILE = Join-Path $reportDirectory 'unused-password-file'
        $stderr = Join-Path $reportDirectory ($database + '.psql-error.local.txt')
        # -X forbids psqlrc execution; -w forbids interactive/fallback password prompts.
        # The SQL uses an explicit repeatable-read, read-only transaction and only catalogs/history.
        $previousPreference = $ErrorActionPreference
        try {
            $ErrorActionPreference = 'Continue'
            $output = @(& $PsqlPath -X -q -A -t -w --host=127.0.0.1 --port=5432 --username=$database --dbname=$database --set=ON_ERROR_STOP=1 --set="expected_database=$database" --file=$sqlPath 2>$stderr)
            $psqlExit = $LASTEXITCODE
        } finally { $ErrorActionPreference = $previousPreference; $env:PGPASSWORD = $null }
        if ($psqlExit -ne 0) {
            Write-Host ($database + ': CONNECTION_OR_CATALOG_QUERY_FAILED; exit=' + $psqlExit + '. No version conclusion. Local error: ' + $stderr)
            $summaries += [pscustomobject]@{Database=$database;Status='CONNECTION_OR_CATALOG_QUERY_FAILED'}
            continue
        }
        $jsonLines = @($output | Where-Object { -not [string]::IsNullOrWhiteSpace($_) })
        if ($jsonLines.Count -ne 2) { throw 'Unexpected psql response shape; no readiness conclusion' }
        $actual = $jsonLines[0] | ConvertFrom-Json
        $history = ($jsonLines[1] | ConvertFrom-Json).history
        $comparison = Compare-ReadinessContract $actual $history $contract $migrations
        $artifactComparison = $null
        if ($packaged.Count -gt 0) { $artifactComparison = Compare-ReadinessContract $actual $history $contract $packaged }
        $report = [ordered]@{Database=$database;CollectedAt=(Get-Date).ToString('o');SourceContract=$contract;LocalMigrations=$migrations;PackagedMigrations=$packaged;Catalog=$actual;FlywayHistory=$history;SourceComparison=$comparison;ArtifactComparison=$artifactComparison}
        $reportFile = Join-Path $reportDirectory ($database + '.json')
        $report | ConvertTo-Json -Depth 18 | Set-Content -LiteralPath $reportFile -Encoding UTF8
        Write-Host ('--- ' + $database + ' ---')
        Write-Host ('Identity: database=' + $actual.identity.database_name + '; role=' + $actual.identity.current_role + '; owner=' + $actual.identity.database_owner + '; identity_ok=' + $actual.identity.identity_ok)
        Write-Host ('Identity details (metadata only): ' + ($actual.identity | ConvertTo-Json -Compress))
        Write-Host ('Read-only=' + $actual.transaction_read_only + '; schema_owner_ok=' + $actual.schema_owner_ok + '; usage=' + $actual.schema_usage + '; create=' + $actual.schema_create)
        Write-Host ('PK/FK/UQ/CHECK=' + $actual.counts.pk + '/' + $actual.counts.fk + '/' + $actual.counts.uq + '/' + $actual.counts.ck + '; triggers=' + $actual.enabled_triggers + '; functions=' + $actual.owned_functions)
        Write-Host ('Successful SQL versions: ' + ($comparison.SuccessfulVersions -join ','))
        Write-Host ('Missing source versions: ' + ($comparison.MissingSourceVersions -join ','))
        Write-Host ('FAILED source guards: ' + ($comparison.FailedSourceGuards -join ','))
        Write-Host ('Applied migration problems: ' + ($comparison.AppliedMigrationProblems -join ','))
        if ($null -ne $artifactComparison) { Write-Host ('Packaged migration problems: ' + ($artifactComparison.AppliedMigrationProblems -join ',')) }
        else { Write-Host 'Packaged migration comparison: NOT_AVAILABLE (exactly one bootJar required)' }
        foreach ($column in @('username_normalized','phone_normalized','updated_at')) {
            $found = @($actual.users_columns | Where-Object { $_.column_name -eq $column })
            if ($found.Count -eq 0) { Write-Host ('users.' + $column + ': MISSING') }
            else { Write-Host ('users.' + $column + ': ' + $found[0].data_type + '; nullable=' + $found[0].is_nullable + '; default=' + $found[0].column_default) }
        }
        foreach ($check in @($actual.check_constraints | Where-Object { $_.table_name -eq 'users' })) { Write-Host ($check.constraint_name + ': ' + $check.definition + '; validated=' + $check.validated) }
        Write-Host ('Full catalog CHECK definitions and Flyway history: ' + $reportFile)
        if ($comparison.FailedSourceGuards.Count -gt 0) { $status = 'SOURCE_READINESS_REJECTED' }
        elseif ($comparison.AppliedMigrationProblems.Count -gt 0 -or ($null -ne $artifactComparison -and $artifactComparison.AppliedMigrationProblems.Count -gt 0)) { $status = 'FLYWAY_SCRIPT_OR_CHECKSUM_MISMATCH' }
        else { $status = 'READ_ONLY_CHECKS_MATCH; JAVA_FLYWAY_VALIDATE_AND_STARTUP_NOT_RUN' }
        Write-Host ('Conclusion: ' + $status)
        $summaries += [pscustomobject]@{Database=$database;Status=$status;FailedSourceGuards=$comparison.FailedSourceGuards;MissingVersions=$comparison.MissingSourceVersions}
    } catch {
        # Do not serialize command records or nested exceptions that might carry credentials.
        Write-Host ($database + ': DIAGNOSTIC_FAILED; exception=' + $_.Exception.GetType().Name + '. No readiness conclusion.')
        $summaries += [pscustomobject]@{Database=$database;Status='DIAGNOSTIC_FAILED'}
    } finally {
        $plain = $null
        if ($pointer -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer) }
        if ($null -ne $secure) { $secure.Dispose() }
        [Console]::OutputEncoding = $previousConsoleEncoding
        foreach ($name in $variables) { [Environment]::SetEnvironmentVariable($name, $saved[$name], 'Process') }
    }
}
$summaries | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath (Join-Path $reportDirectory 'summary.json') -Encoding UTF8
Write-Host ('Reports: ' + $reportDirectory)
Write-Host 'Finished: no migration/repair/reset, user-data query, backend launch, HMAC change or Gemini call.'
if (@($summaries | Where-Object { $_.Status -in @('DIAGNOSTIC_FAILED','CONNECTION_OR_CATALOG_QUERY_FAILED') }).Count -gt 0) {
    throw 'At least one database could not be inspected. See summary.json; no version conclusion for that target.'
}
