import {createServer} from 'node:https'
import {createSocket} from 'node:dgram'
import {createReadStream,readFileSync,statSync} from 'node:fs'
import {join} from 'node:path'
import {timingSafeEqual} from 'node:crypto'
import {createInterface} from 'node:readline'

// A read-only LAN feed. Its credential never grants access to the game bridge.
const input=createInterface({input:process.stdin})
const privateIp=ip=>/^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)/.test(ip || '')
const authorized=(header,token)=>{
  const a=Buffer.from(header || ''),b=Buffer.from('Bearer '+token)
  return a.length===b.length && timingSafeEqual(a,b)
}
input.once('line',line=>{
  const {pfx,passphrase,fingerprint,token,directory}=JSON.parse(line)
  if(!/^[a-f0-9]{64}$/.test(token) || !/^[A-F0-9]{64}$/.test(fingerprint))throw Error('Invalid feed configuration')
  const server=createServer({pfx:Buffer.from(pfx,'base64'),passphrase,minVersion:'TLSv1.2'},(req,res)=>{
    if(!privateIp(req.socket.remoteAddress) || !authorized(req.headers.authorization,token) ||
       req.method!=='GET' || !['/manifest','/bundle.zip'].includes(req.url)){
      res.writeHead(403);res.end();return
    }
    try{
      const file=join(directory,req.url==='/manifest'?'manifest.json':'Windows.zip')
      const size=statSync(file).size
      res.writeHead(200,{'Content-Length':size,'Cache-Control':'no-store',
        'Content-Type':req.url==='/manifest'?'application/json':'application/zip'})
      createReadStream(file).on('error',()=>res.destroy()).pipe(res)
    }catch{res.writeHead(503);res.end()}
  })
  server.maxConnections=8
  server.setTimeout(30000,s=>s.destroy())
  server.listen(18791,'0.0.0.0')
  const discovery=createSocket('udp4')
  discovery.on('message',(msg,peer)=>{
    if(privateIp(peer.address) && msg.toString()==='RQFEED/1')
      discovery.send('RQFEED/1 '+fingerprint,peer.port,peer.address)
  })
  discovery.bind(18792,'0.0.0.0')
})
