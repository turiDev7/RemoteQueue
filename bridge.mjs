import {createServer} from 'node:https'
import {createSocket} from 'node:dgram'
import {randomBytes,randomInt,timingSafeEqual} from 'node:crypto'
import {createInterface} from 'node:readline'
import {createReadStream,readFileSync,statSync} from 'node:fs'
import {fileURLToPath} from 'node:url'
import {pipeline} from 'node:stream/promises'
import {league,execute,createAutoAccept} from './league.mjs'
import {connectionSession,connectionDenial,pairing,pairingLimiter} from './pairing.mjs'
import {executeValorant} from './valorant.mjs'

const input=createInterface({input:process.stdin})
const privateAddress=address=>typeof address==='string' &&
  /^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)/.test(address)
const allowPair=pairingLimiter()
const matches=(actual,expected)=>{
  const a=Buffer.from(actual || ''),b=Buffer.from('Bearer '+expected)
  return a.length===b.length && timingSafeEqual(a,b)
}
const apk=fileURLToPath(new URL('./DraftLink.apk',import.meta.url))
function updateInfo(){
  try{
    const info=JSON.parse(readFileSync(new URL('./update-manifest.json',import.meta.url),'utf8'))
    if(!/^\d+\.\d+\.\d+$/.test(info.tag) || !/^[a-f0-9]{64}$/.test(info.hash) ||
       !Number.isSafeInteger(info.size) || info.size<=0 || info.size>150000000 ||
       statSync(apk).size!==info.size)return null
    return {tag:info.tag,hash:info.hash,size:info.size}
  }catch{return null}
}
input.on('close',()=>process.exit())
input.once('line',line=>{
  const {ip,pfx,passphrase,fingerprint,token,dev,updateOnly}=JSON.parse(line)
  const secret=()=>randomBytes(24).toString('hex')
  const pin=String(randomInt(100000000)).padStart(8,'0')
  const qr=secret()
  let busy=false,lastHeartbeat=0
  const autoAccept=createAutoAccept(league)
  const session=connectionSession()
  const lease=setInterval(()=>{
    if(session.expire()){
      console.log('suspended')
    }
  },1000)
  lease.unref()
  const pair=pairing(pin,fingerprint)
  const discovery=createSocket('udp4')
  const active=session.active
  discovery.on('message',(msg,peer)=>{
    if(msg.toString()==='DRAFTLINK/3' && /^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)/.test(peer.address)){
      discovery.send('DL3 '+ip+' '+fingerprint,peer.port,peer.address)
      return
    }
    if(active() && msg.toString()==='DRAFTLINK/2' &&
       /^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)/.test(peer.address))
      discovery.send('DL2 '+ip+' '+fingerprint,peer.port,peer.address)
  })
  discovery.bind(updateOnly?18790:dev?18788:8788,'0.0.0.0')
  function claim(){
    if(session.attach())console.log('paired')
    return {token}
  }
  const server=createServer({pfx:Buffer.from(pfx,'base64'),passphrase,minVersion:'TLSv1.2'},async(req,res)=>{
    function send(status,value,done){
      res.writeHead(status,{'Content-Type':'application/json','Cache-Control':'no-store'})
      res.end(JSON.stringify(value),done)
    }
    const denied=(revoked=false)=>send(403,{error:'Código incorrecto, agotado o caducado',...(revoked?{pairingRevoked:true}:{})})
    if(req.method!=='POST' || !['/','/update.apk'].includes(req.url))return denied()
    const auth=req.headers.authorization
    const denial=connectionDenial(session,privateAddress(req.socket.remoteAddress),matches(auth,token),updateOnly)
    if(denial)return denied(denial==='pairing')
    if(req.url==='/update.apk'){
      const info=updateInfo()
      if(!matches(auth,token) || !info)return denied()
      res.writeHead(200,{'Content-Type':'application/vnd.android.package-archive',
        'Content-Length':info.size,'Cache-Control':'no-store'})
      try{await pipeline(createReadStream(apk),res);if(updateOnly)console.log('downloaded')}catch{res.destroy()}
      return
    }
    let locked=false
    try {
      let raw=''
      req.setEncoding('utf8')
      for await(const chunk of req){
        raw+=chunk
        if(raw.length>4096) return send(413,{error:'Solicitud demasiado larga'})
      }
      const command=JSON.parse(raw)
      if(session.revoked)return denied(!updateOnly)
      if(!command || typeof command!=='object' || Array.isArray(command))return denied()
      if(updateOnly){
        if(command.action==='ping')return send(200,{ok:true})
        if(command.action==='updateInfo')return send(200,updateInfo() || {})
        return denied()
      }
      if(active() && matches(auth,qr) && command.action==='claim') return send(200,claim())
      if(active() && command.action==='pair'){
        if(!command.a || typeof command.a!=='object')return denied()
        if(!command.a.id && !allowPair(req.socket.remoteAddress))return send(429,{error:'Demasiados intentos'})
        const result=pair(command.a)
        return result ? send(200,result===true?claim():result) : denied()
      }
      if(!matches(auth,token)) return denied(true)
      if(command.action==='suspend'){
        autoAccept.setEnabled(false)
        if(session.suspend())console.log('suspended')
        return send(200,{ok:true})
      }
      if(command.action==='disconnect'){
        autoAccept.setEnabled(false)
        session.disconnect()
        let notified=false
        const notify=()=>{
          if(!notified){notified=true;console.log('disconnected')}
        }
        res.once('close',notify)
        if(res.destroyed)notify()
        else send(200,{ok:true},notify)
        return
      }
      if(command.action==='attach'){
        if(session.attach())console.log('paired')
        session.contact()
        return send(200,{ok:true})
      }
      if(command.action==='ping'){
        // Older mobile versions used ping to reconnect.
        if(command.b!=='probe' && session.attach())console.log('paired')
        if(session.attached){
          session.contact()
          if(Date.now()-lastHeartbeat>=3000){lastHeartbeat=Date.now();console.log('heartbeat')}
        }
        return send(200,{ok:true,explicitAttach:true,attached:session.attached})
      }
      if(command.action==='updateInfo')return send(200,updateInfo() || {})
      if(command.action==='autoAcceptMode'){
        if(typeof command.a!=='boolean')return send(400,{error:'Acción no válida'})
        autoAccept.setEnabled(command.a)
        return send(200,{ok:true})
      }
      // Ready checks must remain responsive while a slower state or catalog request runs.
      const priority=['readyStatus','autoAccept','chat','lobbyChat','lobbyChatSend','valPartyChat','valPartyChatSend'].includes(command.action)
      if(busy && !priority) return send(409,{error:'Ocupado'})
      if(!priority)busy=locked=true
      const valorant=typeof command.action==='string' && command.action.startsWith('val')
      const result=valorant?await executeValorant(command):await execute(league,command)
      send(200,valorant || ['state','widgetDraft','rank','rankBadge','history','profileRank','profileHistory','readyStatus','autoAccept','catalog','championFavorites','friends','pages','skins','chromaImage','chat','lobbyChat','quickChampions'].includes(command.action)?result:{ok:true})
    } catch(e) {
      send(400,{error:/^(Acción|League HTTP|Valorant HTTP|Página)/.test(e.message)?e.message:'Comprueba el cliente del juego en el PC'})
    } finally {if(locked) busy=false}
  })
  server.requestTimeout=20000
  server.headersTimeout=10000
  server.keepAliveTimeout=5000
  server.maxConnections=12
  server.setTimeout(25000,s=>s.destroy())
  server.listen(updateOnly?18789:dev?18787:8787,'0.0.0.0',()=>{
    console.log([ip,fingerprint,qr,pin].join(' '))
  })
})
