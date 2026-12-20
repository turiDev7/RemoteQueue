param(
    [string]$Avd = 'Medium_Phone',
    [switch]$ShowErrors
)

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$logDirectory = Join-Path $root 'build/dev'
New-Item -ItemType Directory -Force $logDirectory | Out-Null
$log = Join-Path $logDirectory 'android-emulator-launch.log'
$startedSerial = $null

try {
    $sdk = @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT,
        (Join-Path $env:LOCALAPPDATA 'Android/Sdk')) |
        Where-Object { $_ -and (Test-Path (Join-Path $_ 'platforms')) } |
        Select-Object -First 1
    if (!$sdk) { throw 'Android SDK not found.' }
    $adb = Join-Path $sdk 'platform-tools/adb.exe'
    $emulator = Join-Path $sdk 'emulator/emulator.exe'
    if (!(Test-Path $adb) -or !(Test-Path $emulator)) { throw 'ADB or Android Emulator is missing.' }
    $avds = @(& $emulator -list-avds)
    if ($Avd -notin $avds) { throw "Android virtual device not found: $Avd" }

    $gradle = Get-Command gradle -ErrorAction SilentlyContinue
    $gradlePath = if ($gradle) { $gradle.Source } else {
        Get-ChildItem (Join-Path $env:USERPROFILE '.gradle/wrapper/dists/gradle-9.3.1-bin') -Recurse -Filter gradle.bat -ErrorAction SilentlyContinue |
            Select-Object -First 1 -ExpandProperty FullName
    }
    if (!$gradlePath) { throw 'Gradle 9.3.1 not found.' }
    $env:ANDROID_HOME = $sdk
    Push-Location $root
    try {
        & $gradlePath '-PdraftlinkDev=true' ':app:assembleDebug' '--console=plain' *> $log
        if ($LASTEXITCODE -ne 0) { throw 'Android Dev build failed.' }
    } finally { Pop-Location }
    $apk = Join-Path $root 'app/build/outputs/apk/debug/app-debug.apk'
    if (!(Test-Path $apk)) { throw 'Android Dev APK not found.' }

    $serial = $null
    $devices = @(& $adb devices)
    foreach ($line in $devices) {
        if ($line -match '^(emulator-\d+)\s+device$') {
            $candidate = $Matches[1]
            $name = @(& $adb -s $candidate emu avd name) | Select-Object -First 1
            if ($name.Trim() -eq $Avd) { $serial = $candidate; break }
        }
    }
    if (!$serial) {
        $usedPorts = @(Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue |
            Select-Object -ExpandProperty LocalPort)
        $port = 5554..5680 | Where-Object {
            $_ % 2 -eq 0 -and $_ -notin $usedPorts -and ($_ + 1) -notin $usedPorts -and
            "emulator-$_" -notin ($devices | ForEach-Object { ($_ -split '\s+')[0] })
        } | Select-Object -First 1
        if (!$port) { throw 'No emulator port available.' }
        $serial = "emulator-$port"
        $startedSerial = $serial
        Start-Process -FilePath $emulator -ArgumentList @('-avd', $Avd, '-port', "$port", '-no-window', '-no-audio') -WindowStyle Hidden | Out-Null
    }
    $deadline = (Get-Date).AddMinutes(5)
    do {
        Start-Sleep -Seconds 2
        # ADB can report the emulator offline while Android is still starting.
        $ErrorActionPreference = 'Continue'
        try {
            $boot = (& $adb -s $serial shell getprop sys.boot_completed 2>$null)
            $bootCode = $LASTEXITCODE
            $packageService = $false
            if ($bootCode -eq 0 -and $boot -and $boot.Trim() -eq '1') {
                $packageService = (& $adb -s $serial shell service check package 2>$null) -match 'found'
            }
        } finally { $ErrorActionPreference = 'Stop' }
        if ($boot -and $boot.Trim() -eq '1' -and $packageService) { break }
    } while ((Get-Date) -lt $deadline)
    if (!$boot -or $boot.Trim() -ne '1' -or !$packageService) { throw 'Android Emulator boot timed out.' }
    & $adb -s $serial install -r -t $apk >> $log 2>&1
    if ($LASTEXITCODE -ne 0) { throw 'Android Dev installation failed.' }
    # Windows PowerShell treats native stderr as an error even for harmless adb warnings.
    $ErrorActionPreference = 'Continue'
    try {
        & $adb -s $serial shell am start -n 'dev.draftlink.dev/dev.draftlink.MainActivity' >> $log 2>&1
        $launchCode = $LASTEXITCODE
    } finally { $ErrorActionPreference = 'Stop' }
    if ($launchCode -ne 0) { throw 'Android Dev could not be opened.' }
} catch {
    $message = $_.Exception.Message
    Add-Content -LiteralPath $log -Value $message
    Write-Output $message
    if ($startedSerial) { & $adb -s $startedSerial emu kill 2>$null | Out-Null }
    if ($ShowErrors) {
        Add-Type -AssemblyName System.Windows.Forms
        [System.Windows.Forms.MessageBox]::Show("$message`nLog: $log", 'RemoteQueue Android Dev') | Out-Null
    }
    exit 1
}
