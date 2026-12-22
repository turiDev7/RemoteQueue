$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$mutex = [Threading.Mutex]::new($false,'Local\RemoteQueuePrivateFeed')
$owned = $false
$stop = $null
try {
    try { $owned = $mutex.WaitOne(0) } catch [Threading.AbandonedMutexException] { $owned = $true }
    if (!$owned) { return }
    $stop = [Threading.EventWaitHandle]::new($false,[Threading.EventResetMode]::AutoReset,'Local\RemoteQueuePrivateFeedStop')
    Add-Type -AssemblyName System.Security
    $store = Join-Path $env:LOCALAPPDATA 'DraftLink-Dev/private-feed.dat'
    $bytes = [Security.Cryptography.ProtectedData]::Unprotect(
        [IO.File]::ReadAllBytes($store),$null,[Security.Cryptography.DataProtectionScope]::CurrentUser)
    $feed = [Text.Encoding]::UTF8.GetString($bytes) | ConvertFrom-Json
    $start = [Diagnostics.ProcessStartInfo]::new()
    $start.FileName = Join-Path $root 'build/dev/Windows/node.exe'
    $start.Arguments = '"{0}"' -f (Join-Path $root 'dev-feed.mjs')
    $start.UseShellExecute = $false
    $start.CreateNoWindow = $true
    $start.RedirectStandardInput = $true
    $start.EnvironmentVariables.Remove('NODE_OPTIONS')
    $start.EnvironmentVariables.Remove('NODE_TLS_REJECT_UNAUTHORIZED')
    $child = [Diagnostics.Process]::Start($start)
    try {
        $child.StandardInput.WriteLine((@{pfx=$feed.pfx;passphrase=$feed.passphrase;
            fingerprint=$feed.fingerprint;token=$feed.token;directory=(Join-Path $root 'build/dev/feed')} | ConvertTo-Json -Compress))
        $child.StandardInput.Close()
        while (!$child.WaitForExit(1000)) { if ($stop.WaitOne(0)) { $child.Kill(); $child.WaitForExit(); break } }
    } finally { $child.Dispose() }
} finally {
    if ($stop) { $stop.Dispose() }
    if ($owned) { $mutex.ReleaseMutex() }
    $mutex.Dispose()
}
