$ErrorActionPreference = 'Stop'
$directory = Join-Path $env:LOCALAPPDATA 'DraftLink-Dev'
New-Item -ItemType Directory -Force $directory | Out-Null
[IO.File]::WriteAllText((Join-Path $directory 'private-feed-disabled'),'disabled')
try {
    $signal = [Threading.EventWaitHandle]::OpenExisting('Local\RemoteQueuePrivateFeedStop')
    try { $signal.Set() | Out-Null } finally { $signal.Dispose() }
} catch [Threading.WaitHandleCannotBeOpenedException] { }
$server = Join-Path $PSScriptRoot 'serve-dev-feed.ps1'
Get-CimInstance Win32_Process | Where-Object {
    $_.Name -eq 'powershell.exe' -and $_.CommandLine -and
    $_.CommandLine.IndexOf($server,[StringComparison]::OrdinalIgnoreCase) -ge 0
} | ForEach-Object { Wait-Process -Id $_.ProcessId -Timeout 8 }
$startup = Join-Path ([Environment]::GetFolderPath('Startup')) 'RemoteQueue Private Feed.lnk'
foreach ($file in @($startup,(Join-Path $directory 'private-feed.dat'),
    (Join-Path (Split-Path $PSScriptRoot) 'build/dev/feed/setup/invite.json'),
    (Join-Path (Split-Path $PSScriptRoot) 'outputs/RemoteQueue-Private-Setup.zip'))) {
    if (Test-Path -LiteralPath $file) { Remove-Item -LiteralPath $file }
}
Write-Host 'Canal privado desactivado. Para crear una nueva invitación, ejecuta publish-dev-feed.ps1 -Enable.'
