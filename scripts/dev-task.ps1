param([Parameter(Mandatory=$true)][ValidateSet('Begin','Publish','Finish')][string]$Action)

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$dev = Join-Path $root 'build/dev'
New-Item -ItemType Directory -Force $dev | Out-Null
$active = Join-Path $dev 'task-active'
if ($Action -eq 'Begin') {
    if (!(Test-Path $active)) { [IO.File]::WriteAllText($active, [DateTime]::UtcNow.ToString('o')) }
    return
}
$publisher = Join-Path $PSScriptRoot 'dev.ps1'
$log = Join-Path $dev 'publication.log'
$errors = Join-Path $dev 'publication-errors.log'
$arguments = '-NoProfile -ExecutionPolicy Bypass -File "{0}" -Once' -f $publisher
function Stop-DevPrivateFeed {
    $signal = $null
    try { $signal = [System.Threading.EventWaitHandle]::OpenExisting('Local\RemoteQueuePrivateFeedStop') }
    catch [System.Threading.WaitHandleCannotBeOpenedException] { return $false }
    try { $signal.Set() | Out-Null } finally { $signal.Dispose() }

    $mutex = $null
    try { $mutex = [System.Threading.Mutex]::OpenExisting('Local\RemoteQueuePrivateFeed') }
    catch [System.Threading.WaitHandleCannotBeOpenedException] { return $true }
    try {
        $deadline = [DateTime]::UtcNow.AddSeconds(10)
        do {
            $owned = $false
            try { $owned = $mutex.WaitOne(0) }
            catch [System.Threading.AbandonedMutexException] { $owned = $true }
            if ($owned) { $mutex.ReleaseMutex(); return $true }
            Start-Sleep -Milliseconds 100
        } while ([DateTime]::UtcNow -lt $deadline)
        throw 'El servidor privado Dev no se cerró a tiempo.'
    } finally { $mutex.Dispose() }
}

$feedWasRunning = Stop-DevPrivateFeed
try {
    $process = Start-Process -FilePath "$env:WINDIR/System32/WindowsPowerShell/v1.0/powershell.exe" `
        -ArgumentList $arguments -WindowStyle Hidden -RedirectStandardOutput $log `
        -RedirectStandardError $errors -PassThru
    $null = $process.Handle
    $process.WaitForExit()
    if ($process.ExitCode -ne 0) { throw "Falló la publicación Dev. Consulta $errors y $log." }
    & "$env:WINDIR/System32/WindowsPowerShell/v1.0/powershell.exe" -NoProfile -ExecutionPolicy Bypass -File (Join-Path $PSScriptRoot 'publish-dev-feed.ps1')
    if ($LASTEXITCODE -ne 0) { throw 'Falló la publicación del canal privado.' }
} catch {
    if ($feedWasRunning) {
        $feedServer = Join-Path $PSScriptRoot 'serve-dev-feed.ps1'
        $feedArguments = '-NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File "{0}"' -f $feedServer
        Start-Process -FilePath "$env:WINDIR/System32/WindowsPowerShell/v1.0/powershell.exe" `
            -ArgumentList $feedArguments -WindowStyle Hidden | Out-Null
    }
    throw
}
if ($Action -eq 'Finish' -and (Test-Path $active)) { Remove-Item -LiteralPath $active }
Write-Host 'Publicación Dev completada.'
