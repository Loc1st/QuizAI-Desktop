[CmdletBinding()]
param()

# Windows PowerShell 5.1. Run interactively in the BACKEND Terminal only.
# No database connection, SQL, migration, application launch or content generation.
# Secret values are stored only in this process environment; never written to evidence.
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

function Set-Task013PrivateEnvironment([string]$Name, [string]$Prompt) {
    if (-not [string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($Name, 'Process'))) {
        Write-Host ($Name + ': already configured; value withheld')
        return
    }
    $secret = Read-Host -Prompt $Prompt -AsSecureString
    $pointer = [IntPtr]::Zero
    try {
        if ($secret.Length -eq 0) { throw 'Empty secret; configuration stopped.' }
        $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
        [Environment]::SetEnvironmentVariable($Name, [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer), 'Process')
    } finally {
        if ($pointer -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer) }
        $secret.Dispose()
    }
}

function Set-Task013DatabaseTarget([string]$Target) {
    $urlName = 'QUIZAI_V2_' + $Target + '_DB_URL'
    $roleName = 'QUIZAI_V2_' + $Target + '_DB_USERNAME'
    $database = 'quizai_v2_' + $Target.ToLowerInvariant()
    if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($urlName, 'Process'))) {
        [Environment]::SetEnvironmentVariable($urlName, ('jdbc:postgresql://127.0.0.1:5432/' + $database), 'Process')
    }
    if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($roleName, 'Process'))) {
        [Environment]::SetEnvironmentVariable($roleName, $database, 'Process')
    }
    $url = [Environment]::GetEnvironmentVariable($urlName, 'Process')
    $role = [Environment]::GetEnvironmentVariable($roleName, 'Process')
    $pattern = '^jdbc:postgresql://(127\.0\.0\.1|localhost):5432/' + [regex]::Escape($database) + '$'
    if ($url -notmatch $pattern -or $role -cne $database) {
        throw ('Existing ' + $Target + ' target differs from the dedicated local V2 contract; value withheld. Do not use postgres or a legacy database.')
    }
    Set-Task013PrivateEnvironment ('QUIZAI_V2_' + $Target + '_DB_PASSWORD') ('PostgreSQL password for role ' + $database + ' (hidden)')
}

Write-Host 'TASK013: configure BACKEND process environment. Do not paste secrets into chat.'
Set-Task013DatabaseTarget 'DEV'
Set-Task013DatabaseTarget 'TEST'
Set-Task013PrivateEnvironment 'QUIZAI_CLASS_JOIN_CODE_KEY' 'EXISTING persistent class HMAC key (hidden); do NOT generate a replacement'
if ([Text.Encoding]::UTF8.GetByteCount($env:QUIZAI_CLASS_JOIN_CODE_KEY) -lt 32) {
    throw 'Existing HMAC key must meet the current minimum32-byte contract. Stop; do not replace the old key.'
}
Set-Task013PrivateEnvironment 'QUIZAI_GEMINI_API_KEY' 'Gemini API key (hidden; backend only)'

# Generic model metadata only; no private document or generateContent call.
$oldTls = [Net.ServicePointManager]::SecurityProtocol
$headers = @{ 'x-goog-api-key' = $env:QUIZAI_GEMINI_API_KEY }
$names = New-Object 'Collections.Generic.HashSet[string]'
$seenTokens = New-Object 'Collections.Generic.HashSet[string]'
$token = ''
$listedAt = $null
try {
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    for ($page = 0; $page -lt 3; $page++) {
        $uri = 'https://generativelanguage.googleapis.com/v1beta/models?pageSize=100'
        if ($token) { $uri += '&pageToken=' + [Uri]::EscapeDataString($token) }
        try {
            $catalog = Invoke-RestMethod -Method Get -Uri $uri -Headers $headers -TimeoutSec 10 -MaximumRedirection 0 -ErrorAction Stop
        } catch {
            $httpStatus = 'NETWORK_OR_TLS_FAILURE'
            $responseProperty = $_.Exception.PSObject.Properties['Response']
            if ($null -ne $responseProperty -and $null -ne $responseProperty.Value) {
                try { $httpStatus = [string][int]$responseProperty.Value.StatusCode } catch { }
            }
            throw ('MODELS_LIST_FAILED: ' + $httpStatus + '. Raw response and headers withheld. No generation or database operation attempted.')
        }
        if ($null -eq $catalog.PSObject.Properties['models']) { throw 'Invalid model catalog; no generation attempted.' }
        foreach ($model in @($catalog.models)) {
            if ($null -eq $model.PSObject.Properties['name'] -or $null -eq $model.PSObject.Properties['supportedGenerationMethods']) { continue }
            $name = ([string]$model.name) -replace '^models/', ''
            if (@($model.supportedGenerationMethods) -contains 'generateContent' -and
                $name -match '^gemini-[A-Za-z0-9.]+-flash(?:-lite)?(?:-[0-9]+)?$' -and $name -cne 'gemini-2.5-flash') {
                [void]$names.Add($name)
            }
        }
        $token = ''
        if ($null -ne $catalog.PSObject.Properties['nextPageToken']) { $token = [string]$catalog.nextPageToken }
        if (-not $token) { break }
        if ($token.Length -gt 2048 -or -not $seenTokens.Add($token) -or $page -eq 2) {
            throw 'Catalog pagination exceeds the current reviewed limit. Stop; no model selected.'
        }
    }
    $listedAt = [DateTimeOffset]::UtcNow.ToString('o')
} finally {
    $headers.Clear()
    [Net.ServicePointManager]::SecurityProtocol = $oldTls
}
if ($names.Count -eq 0) { throw 'No stable text Flash/Flash-Lite candidate listed for this key. No generation attempted.' }
Write-Host 'Listed candidates ONLY (generation access/JSON/text/quota/cost are NOT yet verified):'
@($names | Sort-Object) | ForEach-Object { Write-Host ('  ' + $_) }
Write-Host 'Review Google AI Studio access/billing before authorizing models. Use at least two if available for real fallback.'
$inputModels = Read-Host 'Comma-separated model IDs you approve for this acceptance'
$selected = @($inputModels.Split(',') | ForEach-Object { $_.Trim() -replace '^models/', '' } | Where-Object { $_ } | Sort-Object -Unique)
if ($selected.Count -lt 1 -or $selected.Count -gt 8) { throw 'Choose1 to8 listed approved model IDs.' }
foreach ($name in $selected) { if (-not $names.Contains($name)) { throw 'A selected model was not in the filtered catalog; configuration stopped.' } }
$env:QUIZAI_GEMINI_ALLOWED_MODELS = $selected -join ','
$env:QUIZAI_GEMINI_MODEL = '' # Prefer automatic selection inside this explicit approved list.

if ($env:QUIZAI_TEACHER_AI_ACCEPTED -ine 'true') {
    $acceptance = Read-Host 'Type ENABLE_TEACHER_AI only if you authorize live Teacher AI calls; Enter keeps the existing flag'
    if ($acceptance -ceq 'ENABLE_TEACHER_AI') { $env:QUIZAI_TEACHER_AI_ACCEPTED = 'true' }
}
$teacherEnabled = $env:QUIZAI_TEACHER_AI_ACCEPTED -ieq 'true'
$repository = Split-Path -Parent $PSScriptRoot
$evidence = Join-Path $repository ('.gradle/task013-live/setup-' + (Get-Date -Format 'yyyyMMddTHHmmssfff'))
New-Item -ItemType Directory -Path $evidence -Force | Out-Null
$summary = [ordered]@{
    Stage = 'ENVIRONMENT_PREPARED'
    CollectedAtUtc = $listedAt
    ModelsList = 'PASS'
    ModelGenerationProbe = 'NOT_RUN'
    ApprovedModels = $selected
    TeacherAiAccepted = $teacherEnabled
    DatabaseTargets = @('quizai_v2_dev', 'quizai_v2_test')
    DatabaseReadiness = 'NOT_RUN'
    Backend = 'NOT_STARTED'
    RealAiAcceptance = 'NOT_RUN'
    SecretValuesWrittenToEvidence = $false
}
$summary | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath (Join-Path $evidence 'summary.json') -Encoding UTF8
Write-Host ('Safe setup summary: ' + (Join-Path $evidence 'summary.json'))
Write-Host ('Teacher AI accepted: ' + $teacherEnabled)
Write-Host 'Environment prepared only. Next run the existing read-only V2 diagnostics, then start backend in THIS Terminal.'
Write-Host 'Start Student/Admin in fresh separate Terminals with only QUIZAI_API_BASE_URL; do not pass these secrets to desktops.'
