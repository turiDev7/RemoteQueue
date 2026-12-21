param([switch]$AndroidLint)

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
Push-Location $root
try {
    & node --test pairing.test.mjs
    if ($LASTEXITCODE -ne 0) { throw 'Fallaron las pruebas de seguridad del puente.' }

    if ($AndroidLint) {
        $gradleCommand = Get-Command gradle -ErrorAction SilentlyContinue
        if ($gradleCommand) { $gradlePath = $gradleCommand.Source }
        else {
            $cache = Join-Path $env:USERPROFILE '.gradle/wrapper/dists/gradle-9.3.1-bin'
            $batch = Get-ChildItem -LiteralPath $cache -Recurse -Filter gradle.bat -ErrorAction SilentlyContinue | Select-Object -First 1
            if (!$batch) { throw 'No se encontró Gradle 9.3.1.' }
            $gradlePath = $batch.FullName
        }
        $sdkCandidates = @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT)
        $properties = Join-Path $root 'local.properties'
        if (Test-Path -LiteralPath $properties) {
            $line = Get-Content -LiteralPath $properties | Where-Object { $_ -match '^\s*sdk\.dir\s*=' } | Select-Object -First 1
            if ($line) { $sdkCandidates = @(($line -split '=', 2)[1].Trim().Replace('\\', '\').Replace('\:', ':')) + $sdkCandidates }
        }
        if ($env:LOCALAPPDATA) { $sdkCandidates += Join-Path $env:LOCALAPPDATA 'Android/Sdk' }
        $sdk = $sdkCandidates | Where-Object { $_ -and (Test-Path -LiteralPath (Join-Path $_ 'platforms')) } | Select-Object -First 1
        if (!$sdk) { throw 'No se encontro el SDK de Android.' }
        $previousSdk = $env:ANDROID_HOME
        try {
            $env:ANDROID_HOME = $sdk
            & $gradlePath ':app:lintDebug'
            if ($LASTEXITCODE -ne 0) { throw 'Android Lint encontro errores o no pudo ejecutarse.' }
        } finally { $env:ANDROID_HOME = $previousSdk }
    }
} finally {
    Pop-Location
}
