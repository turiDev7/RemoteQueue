param(
    [switch]$Once,
    [switch]$SkipWindows,
    [switch]$SkipAndroid,
    [switch]$BuildOnly,
    [string]$Serial,
    [string]$Gradle
)

$ErrorActionPreference = 'Stop'
if ($PSVersionTable.PSVersion.Major -lt 6) {
    # Windows PowerShell may inherit PowerShell 7 module paths from its parent.
    $env:PSModulePath = (Join-Path $PSHOME 'Modules') + ';' +
        (Join-Path $env:USERPROFILE 'Documents\WindowsPowerShell\Modules') + ';' +
        (Join-Path $env:ProgramFiles 'WindowsPowerShell\Modules')
}
$root = Split-Path $PSScriptRoot
$dev = Join-Path $root 'build/dev'
$windows = Join-Path $dev 'Windows'
$stage = Join-Path $dev 'stage'
New-Item -ItemType Directory -Force $dev,$stage | Out-Null

function Test-DevAutomaticUpdates {
    $key = [Microsoft.Win32.Registry]::CurrentUser.OpenSubKey('Software\DraftLink-Dev')
    if (!$key) { return $true }
    try { return [int]$key.GetValue('AutoUpdate', 1) -eq 1 }
    finally { $key.Dispose() }
}

function Get-SourceStamp([string[]]$Paths) {
    $files = foreach ($path in $Paths) {
        $full = Join-Path $root $path
        if (Test-Path -LiteralPath $full -PathType Container) {
            Get-ChildItem -LiteralPath $full -Recurse -File
        } elseif (Test-Path -LiteralPath $full -PathType Leaf) {
            Get-Item -LiteralPath $full
        }
    }
    return (($files | Sort-Object FullName | ForEach-Object {
        "$($_.FullName):$($_.Length):$($_.LastWriteTimeUtc.Ticks)"
    }) -join [Environment]::NewLine)
}

function Stop-DevTray {
    $exe = Join-Path $windows 'DraftLink.exe'
    $processes = @(Get-Process -Name DraftLink -ErrorAction SilentlyContinue | Where-Object { $_.Path -eq $exe })
    if (!$processes.Count) { return }
    try {
        $signal = [System.Threading.EventWaitHandle]::OpenExisting('Local\DraftLinkDevStop')
        try { $signal.Set() | Out-Null } finally { $signal.Dispose() }
    } catch { throw 'No se pudo cerrar el proceso de desarrollo. Ciérralo desde la bandeja.' }
    foreach ($process in $processes) {
        if (!$process.WaitForExit(15000)) { throw 'RemoteQueue Dev no se cerró a tiempo.' }
    }
}

function Publish-DevWindows {
    $dependencies = Join-Path $root 'build/Windows'
    $cached = Join-Path $dev 'dependencies'
    if (!(Test-Path (Join-Path $dependencies 'QRCoder.dll')) -and (Test-Path (Join-Path $cached 'QRCoder.dll'))) {
        $dependencies = $cached
    }
    if (!(Test-Path (Join-Path $dependencies 'QRCoder.dll')) -or !(Test-Path (Join-Path $dependencies 'node.exe'))) {
        $archive = Join-Path $root 'outputs/DraftLink-Windows.zip'
        if (Test-Path $archive) {
            $dependencies = Join-Path $dev 'dependencies'
            New-Item -ItemType Directory -Force $dependencies | Out-Null
            Add-Type -AssemblyName System.IO.Compression.FileSystem
            $zip = [IO.Compression.ZipFile]::OpenRead($archive)
            try {
                foreach ($name in 'node.exe','QRCoder.dll','LICENSE-node.txt','LICENSE-QR.txt') {
                    $entry = $zip.GetEntry("Windows\$name")
                    if (!$entry) { $entry = $zip.GetEntry("Windows/$name") }
                    if (!$entry) { throw "Falta $name en el ZIP local." }
                    $inputStream = $entry.Open()
                    $outputStream = [IO.File]::Create((Join-Path $dependencies $name))
                    try { $inputStream.CopyTo($outputStream) }
                    finally { $outputStream.Dispose(); $inputStream.Dispose() }
                }
            } finally { $zip.Dispose() }
        } else {
            & (Join-Path $root 'windows/build.ps1')
        }
    }
    $signature = Get-AuthenticodeSignature (Join-Path $dependencies 'node.exe')
    if ($signature.Status -ne 'Valid' -or $signature.SignerCertificate.Subject -notmatch 'O=OpenJS Foundation(?:,|$)') {
        throw 'La firma de Node.js no es válida.'
    }
    $nodeVersion = & (Join-Path $dependencies 'node.exe') -p 'process.versions.node'
    if ($LASTEXITCODE -ne 0 -or $nodeVersion -notmatch '^24\.\d+\.\d+$') {
        throw 'Se necesita Node.js 24 para el puente de desarrollo.'
    }
    $payload = Join-Path $stage 'Windows'
    New-Item -ItemType Directory -Force $payload | Out-Null
    foreach ($file in 'node.exe','QRCoder.dll','LICENSE-node.txt','LICENSE-QR.txt') {
        Copy-Item (Join-Path $dependencies $file) $payload -Force
    }
    foreach ($file in 'bridge.mjs','league.mjs','loadout.mjs','pairing.mjs','valorant.mjs') {
        Copy-Item (Join-Path $root $file) $payload -Force
    }
    $compiler = "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe"
    $arguments = @('/nologo','/target:winexe','/codepage:65001','/optimize+',
        "/out:$payload\DraftLink.exe","/r:$payload\QRCoder.dll",'/r:System.Security.dll',
        '/r:System.Web.Extensions.dll','/r:System.IO.Compression.dll','/r:System.IO.Compression.FileSystem.dll',
        "$root\windows\Tray.cs","$root\windows\TrayDesign.cs","$root\windows\Updates.cs")
    & $compiler @arguments
    if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación de Windows.' }
    if ($BuildOnly) { Write-Host 'Windows Dev compilado.'; return }
    Stop-DevTray
    New-Item -ItemType Directory -Force $windows | Out-Null
    foreach ($file in Get-ChildItem $payload -File) {
        Copy-Item $file.FullName $windows -Force
    }
    $start = New-Object System.Diagnostics.ProcessStartInfo
    $start.FileName = Join-Path $windows 'DraftLink.exe'
    $start.Arguments = '--background'
    $start.WorkingDirectory = $windows
    $start.UseShellExecute = $false
    $start.EnvironmentVariables['DRAFTLINK_DEV'] = '1'
    [System.Diagnostics.Process]::Start($start) | Out-Null
    Write-Host 'Windows Dev actualizado.'
}

function Find-Gradle {
    if ($Gradle) { return $Gradle }
    $command = Get-Command gradle -ErrorAction SilentlyContinue
    if ($command) { return $command.Source }
    $cache = Join-Path $env:USERPROFILE '.gradle/wrapper/dists/gradle-9.3.1-bin'
    if (Test-Path $cache) {
        $batch = Get-ChildItem $cache -Recurse -Filter gradle.bat | Select-Object -First 1
        if ($batch) { return $batch.FullName }
    }
    throw 'Instala Gradle 9.3.1 o indica su ruta con -Gradle.'
}

function Find-AndroidSdk {
    $candidates = @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT)
    $properties = Join-Path $root 'local.properties'
    if (Test-Path -LiteralPath $properties) {
        $line = Get-Content -LiteralPath $properties | Where-Object { $_ -match '^\s*sdk\.dir\s*=' } | Select-Object -First 1
        if ($line) {
            $path = ($line -split '=', 2)[1].Trim().Replace('\\', '\').Replace('\:', ':')
            $candidates = @($path) + $candidates
        }
    }
    $candidates += Join-Path $env:USERPROFILE 'AppData/Local/Android/Sdk'
    if ($env:LOCALAPPDATA) { $candidates += Join-Path $env:LOCALAPPDATA 'Android/Sdk' }
    foreach ($candidate in $candidates) {
        if ($candidate -and (Test-Path -LiteralPath (Join-Path $candidate 'platforms') -PathType Container)) {
            return $candidate
        }
    }
    throw 'No se encontró el SDK de Android. Configura ANDROID_HOME o sdk.dir en local.properties.'
}

function Publish-DevAndroid {
    $env:ANDROID_HOME = Find-AndroidSdk
    $gradleCommand = Find-Gradle
    $revisionFile = Join-Path $dev 'android-revision.txt'
    $previous = if (Test-Path $revisionFile) { [long](Get-Content $revisionFile -Raw) } else { 22L }
    $now = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds() - 1577836800L
    $revision = [Math]::Max($previous + 1L, [Math]::Max(23L, $now))
    Set-Content -LiteralPath $revisionFile -Value $revision
    & $gradleCommand '-PdraftlinkDev=true' "-PdevRevision=$revision" ':app:assembleDebug'
    if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación Android.' }
    $apk = Join-Path $root 'app/build/outputs/apk/debug/app-debug.apk'
    if (!(Test-Path $apk)) { throw 'No se encontró el APK de desarrollo.' }
    Copy-Item $apk (Join-Path $dev 'DraftLink-Dev.apk') -Force
    $metadata = Get-Content (Join-Path $root 'app/build/outputs/apk/debug/output-metadata.json') -Raw | ConvertFrom-Json
    $tag = $metadata.elements[0].versionName
    $manifest = @{tag=$tag;hash=(Get-FileHash $apk -Algorithm SHA256).Hash.ToLowerInvariant();size=(Get-Item $apk).Length} | ConvertTo-Json -Compress
    foreach ($directory in $windows,(Join-Path $stage 'Windows')) {
        if (!(Test-Path $directory)) { continue }
        $temporary = Join-Path $directory 'DraftLink.apk.tmp'
        Copy-Item $apk $temporary -Force
        Move-Item $temporary (Join-Path $directory 'DraftLink.apk') -Force
        [IO.File]::WriteAllText((Join-Path $directory 'update-manifest.json.tmp'), $manifest)
        Move-Item (Join-Path $directory 'update-manifest.json.tmp') (Join-Path $directory 'update-manifest.json') -Force
    }
    Write-Host 'Android Dev compilado.'
}

function Install-DevAndroid {
    $sdk = Find-AndroidSdk
    $adb = Join-Path $sdk 'platform-tools/adb.exe'
    if (!(Test-Path $adb)) { throw 'No se encontró adb. Instala Android SDK Platform Tools.' }
    $devices = @(& $adb devices | Where-Object { $_ -match '^\S+\s+device$' } |
        ForEach-Object { ($_ -split '\s+')[0] })
    if ($LASTEXITCODE -ne 0) { throw 'ADB no pudo listar los dispositivos.' }
    if ($Serial) { $devices = @($devices | Where-Object { $_ -eq $Serial }) }
    if (!$devices.Count) { return }
    if ($devices.Count -gt 1) { throw 'Hay varios dispositivos. Selecciona uno con -Serial.' }
    $device = $devices[0]
    $apk = Join-Path $dev 'DraftLink-Dev.apk'
    $hash = (Get-FileHash $apk -Algorithm SHA256).Hash
    if ($script:installedHash -eq $hash -and $script:installedDevice -eq $device) { return }
    $wasRunning = [bool](& $adb -s $device shell pidof dev.draftlink.dev)
    & $adb -s $device install -r -t $apk
    if ($LASTEXITCODE -ne 0) { throw 'ADB no pudo instalar el APK de desarrollo.' }
    if ($wasRunning -or !$script:installedHash) {
        & $adb -s $device shell am start -n 'dev.draftlink.dev/dev.draftlink.MainActivity' | Out-Null
    }
    $script:installedHash = $hash
    $script:installedDevice = $device
    Write-Host "Android Dev instalado en $device."
}

$windowsPaths = @('windows/Tray.cs','windows/TrayDesign.cs','windows/Updates.cs','bridge.mjs','league.mjs','loadout.mjs','pairing.mjs','valorant.mjs')
$androidPaths = @('app/src','app/build.gradle','settings.gradle')
$windowsStamp = ''
$androidStamp = ''
$script:installedHash = ''
$script:installedDevice = ''
$previousAndroidHome = $env:ANDROID_HOME
$watcher = New-Object System.Threading.Mutex($false, 'Local\RemoteQueueDevWatcher')
$ownsWatcher = $false
try { $ownsWatcher = $watcher.WaitOne(0) }
catch [System.Threading.AbandonedMutexException] { $ownsWatcher = $true }
if (!$ownsWatcher) {
    $watcher.Dispose()
    throw 'RemoteQueue Dev ya está vigilando el proyecto en otra consola.'
}
Push-Location $root
try {
    Write-Host 'RemoteQueue Dev activo. Ctrl+C detiene la vigilancia.'
    do {
        if (!$Once -and !$BuildOnly -and !(Test-DevAutomaticUpdates)) {
            Start-Sleep -Seconds 5
            continue
        }
        if (!$SkipWindows) {
            $stamp = Get-SourceStamp $windowsPaths
            if ($stamp -ne $windowsStamp) {
                try { Publish-DevWindows; $windowsStamp = $stamp }
                catch { Write-Warning $_.Exception.Message; if ($Once) { throw } }
            }
        }
        if (!$SkipAndroid) {
            $stamp = Get-SourceStamp $androidPaths
            if ($stamp -ne $androidStamp) {
                try { Publish-DevAndroid; $androidStamp = $stamp }
                catch { Write-Warning $_.Exception.Message; if ($Once) { throw } }
            }
            if ($androidStamp) {
                if (!$BuildOnly) {
                    try { Install-DevAndroid }
                    catch { Write-Warning $_.Exception.Message; if ($Once) { throw } }
                }
            }
        }
        if (!$Once) { Start-Sleep -Seconds 5 }
    } while (!$Once)
} finally {
    $env:ANDROID_HOME = $previousAndroidHome
    Pop-Location
    $watcher.ReleaseMutex()
    $watcher.Dispose()
}
