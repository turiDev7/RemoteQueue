param([switch]$Enable)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$directory = Join-Path $root 'build/dev/feed'
$windows = Join-Path $root 'build/dev/Windows'
$pairStore = Join-Path $env:LOCALAPPDATA 'DraftLink-Dev/pairing.dat'
$disabled = Join-Path $env:LOCALAPPDATA 'DraftLink-Dev/private-feed-disabled'
if ($Enable -and (Test-Path $disabled)) { Remove-Item -LiteralPath $disabled }
if (Test-Path $disabled) { return }
if (!(Test-Path $pairStore)) { Write-Host 'Vincula primero RemoteQueue Dev para activar el canal privado.'; return }
Add-Type -AssemblyName System.Security
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$scope = [Security.Cryptography.DataProtectionScope]::CurrentUser
$store = Join-Path $env:LOCALAPPDATA 'DraftLink-Dev/private-feed.dat'
$pair = [Text.Encoding]::UTF8.GetString([Security.Cryptography.ProtectedData]::Unprotect(
    [IO.File]::ReadAllBytes($pairStore),$null,$scope)) | ConvertFrom-Json
$feed = $null
if (Test-Path $store) {
    $feed = [Text.Encoding]::UTF8.GetString([Security.Cryptography.ProtectedData]::Unprotect(
        [IO.File]::ReadAllBytes($store),$null,$scope)) | ConvertFrom-Json
}
if (!$feed) {
    $random = [byte[]]::new(32)
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($random) } finally { $rng.Dispose() }
    $feed = @{token=([BitConverter]::ToString($random)).Replace('-','').ToLowerInvariant();
        pfx=$pair.pfx;passphrase=$pair.passphrase;fingerprint=$pair.fingerprint}
    $bytes = [Text.Encoding]::UTF8.GetBytes(($feed | ConvertTo-Json -Compress))
    [IO.File]::WriteAllBytes($store,[Security.Cryptography.ProtectedData]::Protect($bytes,$null,$scope))
}
New-Item -ItemType Directory -Force $directory | Out-Null
$files = @('DraftLink.exe','node.exe','QRCoder.dll','bridge.mjs','league.mjs','loadout.mjs',
    'pairing.mjs','valorant.mjs','LICENSE-node.txt','LICENSE-QR.txt','DraftLink.apk','update-manifest.json')
$updater = Join-Path $PSScriptRoot 'feed-update.ps1'
$stamp = (($files | ForEach-Object {
    $item = Get-Item -LiteralPath (Join-Path $windows $_)
    "$($_):$($item.Length):$($item.LastWriteTimeUtc.Ticks)"
}) -join '|') + (Get-Item $updater).LastWriteTimeUtc.Ticks
$stampFile = Join-Path $directory 'stamp.txt'
$old = if (Test-Path $stampFile) { [IO.File]::ReadAllText($stampFile) } else { '' }
if ($stamp -ne $old -or !(Test-Path (Join-Path $directory 'manifest.json'))) {
    $temporary = Join-Path $directory 'Windows.zip.tmp'
    $stream = [IO.File]::Create($temporary)
    try {
        $zip = [IO.Compression.ZipArchive]::new($stream,[IO.Compression.ZipArchiveMode]::Create)
        try {
            foreach ($file in $files) {
                [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,(Join-Path $windows $file),
                    "Windows/$file",[IO.Compression.CompressionLevel]::Optimal) | Out-Null
            }
            [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,$updater,'Windows/feed-update.ps1',
                [IO.Compression.CompressionLevel]::Optimal) | Out-Null
        } finally { $zip.Dispose() }
    } finally { $stream.Dispose() }
    $manifestPath = Join-Path $directory 'manifest.json'
    $previous = if (Test-Path $manifestPath) { (Get-Content $manifestPath -Raw | ConvertFrom-Json).revision } else { 0 }
    $revision = [Math]::Max([long]$previous + 1,[DateTimeOffset]::UtcNow.ToUnixTimeSeconds())
    $manifest = @{revision=$revision;hash=(Get-FileHash $temporary -Algorithm SHA256).Hash.ToLowerInvariant();
        size=(Get-Item $temporary).Length} | ConvertTo-Json -Compress
    Move-Item -LiteralPath $temporary -Destination (Join-Path $directory 'Windows.zip') -Force
    [IO.File]::WriteAllText(($manifestPath + '.tmp'),$manifest)
    Move-Item -LiteralPath ($manifestPath + '.tmp') -Destination $manifestPath -Force
    [IO.File]::WriteAllText($stampFile,$stamp)
}
$address = ''
$best = [int]::MinValue
foreach ($network in [Net.NetworkInformation.NetworkInterface]::GetAllNetworkInterfaces()) {
    if ($network.OperationalStatus -ne 'Up' -or $network.NetworkInterfaceType -in @('Loopback','Tunnel')) { continue }
    $properties = $network.GetIPProperties()
    $score = if ($properties.GatewayAddresses.Count) { 10 } else { 0 }
    if ($network.NetworkInterfaceType -in @('Ethernet','GigabitEthernet','Wireless80211')) { $score += 20 }
    if (($network.Name + ' ' + $network.Description) -match 'virtual|vmware|vpn|tailscale|hyper-v') { $score -= 40 }
    foreach ($item in $properties.UnicastAddresses) {
        $ip = $item.Address.ToString()
        if ($ip -match '^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)' -and $score -gt $best) {
            $address = $ip; $best = $score
        }
    }
}
$invite = @{fingerprint=$feed.fingerprint;token=$feed.token;address=$address} | ConvertTo-Json -Compress
$setup = Join-Path $directory 'setup'
New-Item -ItemType Directory -Force $setup | Out-Null
[IO.File]::WriteAllText((Join-Path $setup 'invite.json'),$invite)
Copy-Item (Join-Path $PSScriptRoot 'feed-install.ps1'),$updater -Destination $setup -Force
Copy-Item (Join-Path $PSScriptRoot 'feed-README.txt') -Destination $setup -Force
$installer = @'
Set shell = CreateObject("WScript.Shell")
Set files = CreateObject("Scripting.FileSystemObject")
script = files.BuildPath(files.GetParentFolderName(WScript.ScriptFullName), "feed-install.ps1")
command = "powershell.exe -NoProfile -ExecutionPolicy Bypass -File " & Chr(34) & script & Chr(34)
code = shell.Run(command, 0, True)
If code = 0 Then
    MsgBox "RemoteQueue Dev is installed. Open it from the notification area to pair Android.", 64, "RemoteQueue Dev"
Else
    MsgBox "Installation failed. Please retry on the same private network. Error code " & code, 16, "RemoteQueue Dev"
End If
'@
[IO.File]::WriteAllText((Join-Path $setup 'Instalar.vbs'),$installer,[Text.Encoding]::ASCII)
$oldInstaller = Join-Path $setup 'Instalar.cmd'
if (Test-Path -LiteralPath $oldInstaller) { Remove-Item -LiteralPath $oldInstaller -Force }
$output = Join-Path $root 'outputs/RemoteQueue-Private-Setup.zip'
New-Item -ItemType Directory -Force (Split-Path $output) | Out-Null
if (Test-Path ($output + '.tmp')) { Remove-Item -LiteralPath ($output + '.tmp') }
[IO.Compression.ZipFile]::CreateFromDirectory($setup,($output + '.tmp'))
Move-Item -LiteralPath ($output + '.tmp') -Destination $output -Force
Copy-Item -LiteralPath (Join-Path $windows 'DraftLink.apk') -Destination (Join-Path $root 'outputs/RemoteQueue-Dev.apk') -Force
$scriptPath = Join-Path $PSScriptRoot 'serve-dev-feed.ps1'
$startup = [Environment]::GetFolderPath('Startup')
$shortcut = (New-Object -ComObject WScript.Shell).CreateShortcut((Join-Path $startup 'RemoteQueue Private Feed.lnk'))
$shortcut.TargetPath = "$env:WINDIR/System32/WindowsPowerShell/v1.0/powershell.exe"
$shortcut.Arguments = '-NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File "{0}"' -f $scriptPath
$shortcut.Save()
$running = Get-CimInstance Win32_Process | Where-Object {
    $_.Name -eq 'powershell.exe' -and $_.CommandLine -and
    $_.CommandLine.IndexOf($scriptPath,[StringComparison]::OrdinalIgnoreCase) -ge 0
}
$serverStamp = (Get-FileHash (Join-Path $root 'dev-feed.mjs')).Hash + (Get-FileHash (Join-Path $PSScriptRoot 'serve-dev-feed.ps1')).Hash
$serverStampFile = Join-Path $directory 'server-stamp.txt'
$oldServerStamp = if (Test-Path $serverStampFile) { [IO.File]::ReadAllText($serverStampFile) } else { '' }
if ($running -and $serverStamp -ne $oldServerStamp) {
    try {
        $signal = [Threading.EventWaitHandle]::OpenExisting('Local\RemoteQueuePrivateFeedStop')
        try { $signal.Set() | Out-Null } finally { $signal.Dispose() }
        foreach ($process in $running) { Wait-Process -Id $process.ProcessId -Timeout 8 }
        $running = $null
    } catch { throw 'No se pudo reiniciar el canal privado.' }
}
if (!$running) {
    $arguments = '-NoProfile -ExecutionPolicy Bypass -File "{0}"' -f $scriptPath
    Start-Process -FilePath "$env:WINDIR/System32/WindowsPowerShell/v1.0/powershell.exe" -ArgumentList $arguments -WindowStyle Hidden
    [IO.File]::WriteAllText($serverStampFile,$serverStamp)
}
Write-Host "Canal privado preparado: $output"
