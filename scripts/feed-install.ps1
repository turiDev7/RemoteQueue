$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Security
$homeDir = Join-Path $env:LOCALAPPDATA 'RemoteQueue-Follower'
$invite = Get-Content (Join-Path $PSScriptRoot 'invite.json') -Raw | ConvertFrom-Json
if ($invite.fingerprint -notmatch '^[A-F0-9]{64}$' -or $invite.token -notmatch '^[a-f0-9]{64}$') {
    throw 'Invitación inválida.'
}
New-Item -ItemType Directory -Force $homeDir | Out-Null
if (!$invite.PSObject.Properties['address']) { $invite | Add-Member -NotePropertyName address -NotePropertyValue '' }
$other = @(Get-Process -Name DraftLink -ErrorAction SilentlyContinue | Where-Object {
    $_.Path -ne (Join-Path $homeDir 'Windows/DraftLink.exe')
})
if ($other.Count) { throw 'Cierra primero las otras instancias de RemoteQueue antes de instalar.' }
$data = [Text.Encoding]::UTF8.GetBytes(($invite | ConvertTo-Json -Compress))
[IO.File]::WriteAllBytes((Join-Path $homeDir 'feed.dat'),[Security.Cryptography.ProtectedData]::Protect(
    $data,$null,[Security.Cryptography.DataProtectionScope]::CurrentUser))
$update = Join-Path $homeDir 'update.ps1'
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'feed-update.ps1') -Destination $update -Force
& $update -Initial
$user = [Security.Principal.WindowsIdentity]::GetCurrent().Name
$arguments = '-NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File "{0}"' -f $update
$action = New-ScheduledTaskAction -Execute 'powershell.exe' -Argument $arguments
$trigger = New-ScheduledTaskTrigger -Once -At (Get-Date).AddMinutes(5) -RepetitionInterval (New-TimeSpan -Minutes 5)
$settings = New-ScheduledTaskSettingsSet -StartWhenAvailable -MultipleInstances IgnoreNew `
    -Hidden -Priority 7
$principal = New-ScheduledTaskPrincipal -UserId $user -LogonType Interactive -RunLevel Limited
Register-ScheduledTask -TaskName 'RemoteQueue Private Updates' -Action $action -Trigger $trigger -Settings $settings `
    -Principal $principal -Force | Out-Null
$startup = [Environment]::GetFolderPath('Startup')
$shortcut = (New-Object -ComObject WScript.Shell).CreateShortcut((Join-Path $startup 'RemoteQueue Dev.lnk'))
$shortcut.TargetPath = Join-Path $homeDir 'Windows/DraftLink.exe'
$shortcut.Arguments = '--dev --background'
$shortcut.WorkingDirectory = Join-Path $homeDir 'Windows'
$shortcut.Save()
Write-Host 'RemoteQueue instalado. Abre RemoteQueue Dev desde la bandeja y vincula tu móvil por QR.'
