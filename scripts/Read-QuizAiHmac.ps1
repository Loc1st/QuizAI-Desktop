[CmdletBinding()]
param([Parameter(Mandatory=$true)][string]$Path)
# Backend-only pipe helper. Never run interactively or redirect its stdout to a log.
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$secret = $null
$pointer = [IntPtr]::Zero
try {
    $secret = Import-Clixml -LiteralPath $Path
    if ($secret -isnot [Security.SecureString]) { throw 'Unsupported HMAC file type' }
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
    $value = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
    $bytes = [Text.Encoding]::UTF8.GetBytes($value)
    if ($bytes.Length -lt 32 -or $bytes.Length -gt 4096) { throw 'Existing HMAC length invalid' }
    [Console]::Out.Write([Convert]::ToBase64String($bytes))
    [Array]::Clear($bytes,0,$bytes.Length)
    $value = $null
} catch { [Console]::Error.WriteLine('LOCAL_HMAC_DECRYPT_FAILED'); exit 1 }
finally {
    if ($pointer -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer) }
    if ($secret -is [Security.SecureString]) { $secret.Dispose() }
}
