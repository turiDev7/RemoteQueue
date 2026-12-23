import {createHash,randomBytes,timingSafeEqual} from 'node:crypto'

// Network and update-server rejection do not revoke a game pairing.
export function connectionDenial(session,privatePeer,authenticated,updateOnly){
  if(!privatePeer)return 'network'
  if(session.revoked || ((!session.active() || updateOnly) && !authenticated))
    return updateOnly?'update':'pairing'
  return null
}

export function connectionSession(now=Date.now){
  const expires=now()+180000
  let revoked=false,attached=false,lastContact=0
  return {
    // Keep the pairing code valid for its full lifetime so another phone can
    // join after the first one has connected.
    active:()=>!revoked && now()<expires,
    get revoked(){return revoked},
    get attached(){return attached && !revoked},
    attach(){
      if(revoked || attached)return false
      attached=true;lastContact=now()
      return true
    },
    contact(){if(attached && !revoked)lastContact=now()},
    expire(){
      if(!attached || revoked || now()-lastContact<15000)return false
      attached=false
      return true
    },
    suspend(){
      if(revoked || !attached)return false
      attached=false
      return true
    },
    disconnect(){
      if(revoked)return false
      revoked=true
      return true
    }
  }
}

// SRP-6a, RFC 5054 2048-bit group. Bind the proof to the TLS certificate.
const N=BigInt('0xAC6BDB41324A9A9BF166DE5E1389582FAF72B6651987EE07FC3192943DB56050A37329CBB4A099ED8193E0757767A13DD52312AB4B03310DCD7F48A9DA04FD50E8083969EDB767B0CF6095179A163AB3661A05FBD5FAAAE82918A9962F0B93B855F97993EC975EEAA80D740ADBF4FF747359D041D5C33EA71D281E446B14773BCA97B43A23FB801676BD207A436C6481F1D2B9078717461A5B9D32E688F87748544523B524B0D57D5EA77A2775D2ECFA032CFBDBF52FB3786160279004E57AE6AF874E7303CE53299CCC041C7BC308D82A5698F3A8D0C38271AE35F8E9DBFBB694B5C803D89F7AE435DE236D525F54759B65E372FCD68EF20FA7111F9E4AFF73')
const pad=n=>Buffer.from(n.toString(16).padStart(512,'0'),'hex')
const hash=(...parts)=>parts.reduce((h,p)=>h.update(p),createHash('sha256')).digest()
const int=b=>BigInt('0x'+b.toString('hex'))
const k=int(hash(pad(N),pad(2n)))
// Bound unauthenticated work and memory even when peers change addresses.
export function pairingLimiter(now=Date.now){
  const peers=new Map()
  return address=>{
    const time=now()
    for(const [key,value] of peers)if(value.until<=time)peers.delete(key)
    if(!peers.has(address)){
      if(peers.size>=256)return false
      peers.set(address,{count:0,until:time+60000})
    }
    const peer=peers.get(address)
    if(peer.count>=6)return false
    peer.count++
    return true
  }
}
function pow(x,y){
  let r=1n
  for(;y;y>>=1n,x=x*x%N) if(y&1n) r=r*x%N
  return r
}

export function pairing(pin,fingerprint){
  let attempts=0
  const pending=new Map()
  const salt=randomBytes(16)
  const v=pow(2n,int(hash(salt,hash('DraftLink:'+pin))))
  return function pair({A,id,proof}){
    if(id){
      const entry=pending.get(id)
      pending.delete(id)
      if(!entry || entry.expires<Date.now() || !/^[a-f0-9]{64}$/.test(proof) ||
          !timingSafeEqual(entry.expected,Buffer.from(proof,'hex'))) return null
      return true
    }
    if(typeof A!=='string' || !/^[a-f0-9]{512}$/.test(A) || attempts>=6) return null
    for(const [key,value] of pending)if(value.expires<=Date.now())pending.delete(key)
    if(pending.size>=24)return null
    const a=BigInt('0x'+A)
    if(a<=1n || a>=N-1n) return null
    attempts++
    const b=int(randomBytes(32))
    const B=(k*v+pow(2n,b))%N
    const u=int(hash(pad(a),pad(B)))
    const key=hash(pad(pow(a*pow(v,u)%N,b)))
    const expected=hash(pad(a),pad(B),key,fingerprint)
    const nonce=randomBytes(16).toString('hex')
    pending.set(nonce,{expected,expires:Date.now()+15000})
    return {salt:salt.toString('hex'),B:pad(B).toString('hex'),id:nonce}
  }
}
