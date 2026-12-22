param([switch]$Initial,[switch]$ReportErrors)
$ErrorActionPreference = 'Stop'
$homeDir = Join-Path $env:LOCALAPPDATA 'RemoteQueue-Follower'
$mutex = [Threading.Mutex]::new($false,'Local\RemoteQueueFollowerUpdate')
$owned = $false
try {
    try { $owned = $mutex.WaitOne(0) } catch [Threading.AbandonedMutexException] { $owned = $true }
    if (!$owned) { return }
    Add-Type -AssemblyName System.Security
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    $scope = [Security.Cryptography.DataProtectionScope]::CurrentUser
    $config = [Text.Encoding]::UTF8.GetString([Security.Cryptography.ProtectedData]::Unprotect(
        [IO.File]::ReadAllBytes((Join-Path $homeDir 'feed.dat')),$null,$scope)) | ConvertFrom-Json
    if ($config.fingerprint -notmatch '^[A-F0-9]{64}$' -or $config.token -notmatch '^[a-f0-9]{64}$') {
        throw 'Suscripción inválida.'
    }
    if (!('RemoteQueueFeedNetwork' -as [type])) {
        Add-Type -TypeDefinition @'
using System;
using System.IO;
using System.Net;
using System.Net.Sockets;
using System.Security.Cryptography;
using System.Security.Cryptography.X509Certificates;
public static class RemoteQueueFeedNetwork {
    public static bool Private(string s) {
        IPAddress a; if(!IPAddress.TryParse(s,out a) || a.AddressFamily!=AddressFamily.InterNetwork) return false;
        byte[] b=a.GetAddressBytes();
        return b[0]==10 || b[0]==192 && b[1]==168 || b[0]==172 && b[1]>=16 && b[1]<=31;
    }
    public static byte[] Get(string ip,string route,string pin,string token,string output,int limit) {
        if(!Private(ip) || (route!="/manifest" && route!="/bundle.zip")) throw new IOException("Destino inválido");
        var req=(HttpWebRequest)WebRequest.Create("https://"+ip+":18791"+route);
        req.Proxy=null; req.AllowAutoRedirect=false; req.Timeout=6000; req.ReadWriteTimeout=30000;
        req.ServerCertificateValidationCallback=(sender,cert,chain,errors)=>{
            if(cert==null)return false;
            using(var sha=SHA256.Create())
                return BitConverter.ToString(sha.ComputeHash(cert.GetRawCertData())).Replace("-","")==pin;
        };
        req.Headers[HttpRequestHeader.Authorization]="Bearer "+token;
        using(var response=(HttpWebResponse)req.GetResponse()) {
            if(response.StatusCode!=HttpStatusCode.OK || response.ContentLength<0 || response.ContentLength>limit)
                throw new IOException("Respuesta inválida");
            using(var input=response.GetResponseStream())
            using(var dest=String.IsNullOrEmpty(output)?(Stream)new MemoryStream():File.Create(output)) {
                byte[] buf=new byte[65536]; int n; long total=0;
                while((n=input.Read(buf,0,buf.Length))>0) {
                    total+=n; if(total>limit)throw new IOException("Tamaño inválido");
                    dest.Write(buf,0,n);
                }
                if(total!=response.ContentLength)throw new IOException("Descarga incompleta");
                return String.IsNullOrEmpty(output)?((MemoryStream)dest).ToArray():null;
            }
        }
    }
}
'@
    }
    $candidates = [Collections.Generic.List[string]]::new()
    if ($config.address -and [RemoteQueueFeedNetwork]::Private($config.address)) { $candidates.Add($config.address) }
    $udp = [Net.Sockets.UdpClient]::new()
    try {
        $udp.EnableBroadcast = $true
        $hello = [Text.Encoding]::ASCII.GetBytes('RQFEED/1')
        $udp.Send($hello,$hello.Length,[Net.IPEndPoint]::new([Net.IPAddress]::Broadcast,18792)) | Out-Null
        $udp.Client.ReceiveTimeout = 900
        $peer = [Net.IPEndPoint]::new([Net.IPAddress]::Any,0)
        $reply = [Text.Encoding]::ASCII.GetString($udp.Receive([ref]$peer))
        if ($reply -eq ('RQFEED/1 ' + $config.fingerprint) -and [RemoteQueueFeedNetwork]::Private($peer.Address.ToString())) {
            $candidates.Add($peer.Address.ToString())
        }
    } catch { } finally { $udp.Dispose() }
    $manifest = $null
    $address = ''
    $failure = ''
    foreach ($candidate in $candidates) {
        try {
            $raw = [RemoteQueueFeedNetwork]::Get($candidate,'/manifest',$config.fingerprint,$config.token,$null,4096)
            $manifest = [Text.Encoding]::UTF8.GetString($raw) | ConvertFrom-Json
            $address = $candidate
            break
        } catch { $failure = $_.Exception.Message }
    }
    if (!$manifest -and $ReportErrors -and $failure) { throw $failure }
    if (!$manifest) { if ($Initial -or $ReportErrors) { throw 'No se encuentra el PC de origen. Comprueba la red y el canal privado.' }; return }
    if ($manifest.hash -notmatch '^[a-f0-9]{64}$' -or $manifest.revision -le 0 -or
        $manifest.size -le 0 -or $manifest.size -gt 220000000) { throw 'Manifiesto inválido.' }
    $revisionFile = Join-Path $homeDir 'revision.txt'
    $previous = if (Test-Path $revisionFile) { [long](Get-Content $revisionFile -Raw) } else { 0L }
    if ([long]$manifest.revision -le $previous) { return }
    $stage = Join-Path $homeDir ('stage-' + [Guid]::NewGuid().ToString('N'))
    New-Item -ItemType Directory $stage | Out-Null
    try {
        $archive = Join-Path $stage 'Windows.zip'
        [RemoteQueueFeedNetwork]::Get($address,'/bundle.zip',$config.fingerprint,$config.token,$archive,220000000) | Out-Null
        if ((Get-Item $archive).Length -ne $manifest.size -or
            (Get-FileHash $archive -Algorithm SHA256).Hash.ToLowerInvariant() -ne $manifest.hash) { throw 'Hash incorrecto.' }
        $files = @('DraftLink.exe','node.exe','QRCoder.dll','bridge.mjs','league.mjs','loadout.mjs',
            'pairing.mjs','valorant.mjs','LICENSE-node.txt','LICENSE-QR.txt','DraftLink.apk','update-manifest.json','feed-update.ps1')
        $payload = Join-Path $stage 'payload'
        New-Item -ItemType Directory $payload | Out-Null
        $zip = [IO.Compression.ZipFile]::OpenRead($archive)
        try {
            $seen = @{}
            $total = 0L
            foreach ($entry in $zip.Entries) {
                if ($entry.FullName -notmatch '^Windows/([^/\\]+)$') { throw 'Ruta inválida.' }
                $name = $Matches[1]
                if ($files -notcontains $name -or $seen.ContainsKey($name)) { throw 'Archivo inválido.' }
                $seen[$name] = $true
                $total += $entry.Length
                if ($total -gt 220000000) { throw 'Paquete demasiado grande.' }
                $inputStream = $entry.Open()
                try {
                    $output = [IO.File]::Create((Join-Path $payload $name))
                    try { $inputStream.CopyTo($output) } finally { $output.Dispose() }
                } finally { $inputStream.Dispose() }
            }
            foreach ($file in $files) { if (!$seen.ContainsKey($file)) { throw 'Paquete incompleto.' } }
        } finally { $zip.Dispose() }
        $runtime = Join-Path $homeDir 'Windows'
        New-Item -ItemType Directory -Force $runtime | Out-Null
        $exe = Join-Path $runtime 'DraftLink.exe'
        $running = @(Get-Process -Name DraftLink -ErrorAction SilentlyContinue | Where-Object { $_.Path -eq $exe })
        if ($running.Count) {
            $signal = [Threading.EventWaitHandle]::OpenExisting('Local\DraftLinkDevStop')
            try { $signal.Set() | Out-Null } finally { $signal.Dispose() }
            foreach ($process in $running) { if (!$process.WaitForExit(15000)) { throw 'RemoteQueue sigue abierto.' } }
        }
        $backup = Join-Path $stage 'backup'
        New-Item -ItemType Directory $backup | Out-Null
        $existing = @{}
        foreach ($file in $files) {
            $path = Join-Path $runtime $file
            if (Test-Path $path) { Copy-Item -LiteralPath $path -Destination $backup; $existing[$file] = $true }
        }
        try {
            foreach ($file in $files) { Copy-Item -LiteralPath (Join-Path $payload $file) -Destination (Join-Path $runtime $file) -Force }
        } catch {
            foreach ($file in $files) {
                $path = Join-Path $runtime $file
                if ($existing.ContainsKey($file)) { Copy-Item -LiteralPath (Join-Path $backup $file) -Destination $path -Force }
                elseif (Test-Path $path) { Remove-Item -LiteralPath $path }
            }
            if ($running.Count) { Start-Process -FilePath $exe -ArgumentList '--dev --background' }
            throw
        }
        Copy-Item -LiteralPath (Join-Path $runtime 'feed-update.ps1') -Destination (Join-Path $homeDir 'update.ps1') -Force
        $config.address = $address
        $data = [Text.Encoding]::UTF8.GetBytes(($config | ConvertTo-Json -Compress))
        [IO.File]::WriteAllBytes((Join-Path $homeDir 'feed.dat'),[Security.Cryptography.ProtectedData]::Protect($data,$null,$scope))
        [IO.File]::WriteAllText($revisionFile,[string]$manifest.revision)
        if ($running.Count -or $Initial) { Start-Process -FilePath $exe -ArgumentList '--dev --background' }
    } finally { if (Test-Path $stage) { Remove-Item -LiteralPath $stage -Recurse -Force } }
} catch {
    if ($Initial -or $ReportErrors) { throw }
    # Keep the installed version and retry on the next scheduled run.
} finally {
    if ($owned) { $mutex.ReleaseMutex() }
    $mutex.Dispose()
}
