$ErrorActionPreference = 'Stop'
$mutex = New-Object System.Threading.Mutex($false, 'Local\RemoteQueueDevUpdateServer')
$owned = $false
$child = $null
$stop = $null
try {
    try { $owned = $mutex.WaitOne(0) }
    catch [System.Threading.AbandonedMutexException] { $owned = $true }
    if (!$owned) { return }
    $stop = New-Object System.Threading.EventWaitHandle($false, [System.Threading.EventResetMode]::AutoReset, 'Local\RemoteQueueDevUpdateStop')
    $store = Join-Path $env:LOCALAPPDATA 'DraftLink-Dev/pairing.dat'
    if (!(Test-Path -LiteralPath $store)) { return }
    Add-Type -AssemblyName System.Security
    $bytes = [Security.Cryptography.ProtectedData]::Unprotect(
        [IO.File]::ReadAllBytes($store), $null, [Security.Cryptography.DataProtectionScope]::CurrentUser)
    $saved = [Text.Encoding]::UTF8.GetString($bytes) | ConvertFrom-Json
    if (!$saved.token -or !$saved.pfx -or !$saved.fingerprint -or !$saved.passphrase) { return }
    $ip = $null
    $best = [int]::MinValue
    foreach ($network in [Net.NetworkInformation.NetworkInterface]::GetAllNetworkInterfaces()) {
        if ($network.OperationalStatus -ne 'Up' -or $network.NetworkInterfaceType -in @('Loopback','Tunnel')) { continue }
        $properties = $network.GetIPProperties()
        $score = if ($properties.GatewayAddresses.Count) { 10 } else { 0 }
        if ($network.NetworkInterfaceType -in @('Ethernet','GigabitEthernet','Wireless80211')) { $score += 20 }
        if (($network.Name + ' ' + $network.Description) -match 'virtual|vmware|vpn|tailscale|zerotier|hyper-v') { $score -= 40 }
        foreach ($address in $properties.UnicastAddresses) {
            $value = $address.Address.ToString()
            if ($value -match '^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)' -and $score -gt $best) {
                $ip = $value
                $best = $score
            }
        }
    }
    if (!$ip) { return }
    $directory = Join-Path (Split-Path $PSScriptRoot) 'build/dev/Windows'
    if (!(Test-Path (Join-Path $directory 'update-manifest.json'))) { return }
    $start = New-Object Diagnostics.ProcessStartInfo
    $start.FileName = Join-Path $directory 'node.exe'
    $start.Arguments = 'bridge.mjs'
    $start.WorkingDirectory = $directory
    $start.UseShellExecute = $false
    $start.CreateNoWindow = $true
    $start.RedirectStandardInput = $true
    $start.RedirectStandardOutput = $true
    $start.EnvironmentVariables.Remove('NODE_OPTIONS')
    $start.EnvironmentVariables.Remove('NODE_TLS_REJECT_UNAUTHORIZED')
    $child = [Diagnostics.Process]::Start($start)
    $child.StandardInput.WriteLine((@{ip=$ip;pfx=$saved.pfx;passphrase=$saved.passphrase;
        fingerprint=$saved.fingerprint;token=$saved.token;dev=$true;updateOnly=$true} | ConvertTo-Json -Compress))
    $line = $child.StandardOutput.ReadLineAsync()
    $deadline = [DateTime]::UtcNow.AddMinutes(22)
    while (!$child.HasExited -and [DateTime]::UtcNow -lt $deadline) {
        if ($stop.WaitOne(0)) { break }
        if ($line.Wait(1000)) {
            if ($line.Result -eq 'downloaded' -or $null -eq $line.Result) { break }
            $line = $child.StandardOutput.ReadLineAsync()
        }
    }
} catch {
    # Do not log pairing credentials.
} finally {
    if ($child) {
        try { $child.StandardInput.Close(); if (!$child.WaitForExit(2000)) { $child.Kill() } } catch {}
        $child.Dispose()
    }
    if ($stop) { $stop.Dispose() }
    if ($owned) { $mutex.ReleaseMutex() }
    $mutex.Dispose()
}
