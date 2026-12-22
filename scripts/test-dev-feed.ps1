$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$base = (Resolve-Path (Join-Path $root 'build/dev')).Path
$sandbox = Join-Path $base ('feed-test-' + [Guid]::NewGuid().ToString('N'))
$original = $env:LOCALAPPDATA
try {
    $homeDir = Join-Path $sandbox 'RemoteQueue-Follower'
    New-Item -ItemType Directory -Force $homeDir | Out-Null
    Add-Type -AssemblyName System.Security
    $invite = Get-Content (Join-Path $base 'feed/setup/invite.json') -Raw | ConvertFrom-Json
    $data = [Text.Encoding]::UTF8.GetBytes(($invite | ConvertTo-Json -Compress))
    [IO.File]::WriteAllBytes((Join-Path $homeDir 'feed.dat'),[Security.Cryptography.ProtectedData]::Protect(
        $data,$null,[Security.Cryptography.DataProtectionScope]::CurrentUser))
    $env:LOCALAPPDATA = $sandbox
    & (Join-Path $PSScriptRoot 'feed-update.ps1') -ReportErrors
    if (!(Test-Path (Join-Path $homeDir 'revision.txt'))) { throw 'No se instaló la revisión de prueba.' }
    foreach ($name in @('DraftLink.exe','DraftLink.apk','bridge.mjs')) {
        if ((Get-FileHash (Join-Path $homeDir ('Windows/' + $name))).Hash -ne
            (Get-FileHash (Join-Path $base ('Windows/' + $name))).Hash) { throw "Hash incorrecto: $name" }
    }
    foreach ($bad in @('token','fingerprint')) {
        $pin = $invite.fingerprint; $token = $invite.token
        if ($bad -eq 'token') { $token = '0' * 64 } else { $pin = '0' * 64 }
        $denied = $false
        try { [RemoteQueueFeedNetwork]::Get($invite.address,'/manifest',$pin,$token,$null,4096) | Out-Null }
        catch { $denied = $true }
        if (!$denied) { throw "Se aceptó una credencial incorrecta: $bad" }
    }
    Write-Host 'Canal privado, instalación aislada y rechazo de credenciales incorrectas verificados.'
} finally {
    $env:LOCALAPPDATA = $original
    $resolved = [IO.Path]::GetFullPath($sandbox)
    if (!$resolved.StartsWith((Join-Path $base 'feed-test-'),[StringComparison]::OrdinalIgnoreCase)) {
        throw 'Ruta temporal inesperada.'
    }
    if (Test-Path -LiteralPath $resolved) { Remove-Item -LiteralPath $resolved -Recurse -Force }
}
