import https from 'node:https'
import {readFile,open} from 'node:fs/promises'
import {join} from 'node:path'

const uuid=/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i
const platform=Buffer.from(JSON.stringify({platformType:'PC',platformOS:'Windows',
  platformOSVersion:'10.0.19042.1.256.64bit',platformChipset:'Unknown'})).toString('base64')
const fail=message=>{throw Error('Acción Valorant: '+message)}
const pickStarts=new Map()
export function valorantPickReady(match,now=Date.now()){
  if(!pickStarts.has(match)){
    if(pickStarts.size>=32)pickStarts.delete(pickStarts.keys().next().value)
    pickStarts.set(match,now)
  }
  return now-pickStarts.get(match)>=5000
}
export function valorantQueueElapsed(party,now=Date.now()){
  if(party?.State!=='MATCHMAKING')return undefined
  const started=Date.parse(party.QueueEntryTime)
  return Number.isFinite(started) && started<=now?now-started:undefined
}
export function valorantConversationByMuc(context,rooms){
  const groups=(Array.isArray(rooms)?rooms:[]).filter(c=>c?.type==='groupchat' && typeof c.cid==='string' && c.cid)
  if(typeof context?.MUCName==='string' && context.MUCName){
    const bare=id=>id.split('@')[0].toLowerCase()
    const matches=groups.filter(c=>c.cid===context.MUCName || bare(c.cid)===bare(context.MUCName))
    return matches.length===1?matches[0].cid:null
  }
  return groups.length===1?groups[0].cid:null
}
export const valorantPartyConversation=(party,rooms)=>valorantConversationByMuc(party,rooms)
export const valorantPregameConversation=(match,rooms)=>valorantConversationByMuc(match,rooms)
const agentRoles={
  'dbe8757e-9e92-4ed4-b39f-9dfc589691d4':'Duelist',
  '1b47567f-8f7b-444b-aae3-b0c634622d10':'Initiator',
  '4ee40330-ecdd-4f2f-98a8-eb1243428373':'Controller',
  '5fc02f99-4091-4486-a531-98459a3e95e9':'Sentinel'
}
export const agentRole=role=>agentRoles[role?.uuid?.toLowerCase()] || ''
let cachedSession, sessionTime=0
async function responseText(response,limit=8000000){
  if(Number(response.headers.get('content-length'))>limit)throw Error('Respuesta demasiado larga')
  const reader=response.body?.getReader()
  if(!reader)return ''
  const chunks=[];let total=0
  try{
    for(;;){
      const {done,value}=await reader.read()
      if(done)break
      total+=value.byteLength
      if(total>limit)throw Error('Respuesta demasiado larga')
      chunks.push(Buffer.from(value))
    }
    return Buffer.concat(chunks,total).toString('utf8')
  }finally{await reader.cancel().catch(()=>{})}
}
async function logTail(path){
  const file=await open(path,'r')
  try{
    const {size}=await file.stat()
    const buffer=Buffer.alloc(Math.min(size,2000000))
    const {bytesRead}=await file.read(buffer,0,buffer.length,Math.max(0,size-buffer.length))
    return buffer.subarray(0,bytesRead).toString('utf8')
  }finally{await file.close()}
}

// Only the Riot Client's loopback certificate is self-signed. Remote TLS is verified normally.
export function localRiotRequest(port,password,method,path,body){
  if(!/^\d+$/.test(String(port)) || !path.startsWith('/'))return Promise.reject(Error('Cliente no disponible'))
  return new Promise((resolve,reject)=>{
    const req=https.request({hostname:'127.0.0.1',port,method,path,auth:'riot:'+password,
      rejectUnauthorized:false,timeout:3500,headers:{'Content-Type':'application/json'}},res=>{
      let data=''
      res.setEncoding('utf8')
      res.on('data',chunk=>{data+=chunk;if(data.length>8000000)req.destroy(Error('Respuesta demasiado larga'))})
      res.on('end',()=>{
        if(res.statusCode>=300)return reject(Error('Valorant HTTP '+res.statusCode))
        try{resolve(data?JSON.parse(data):null)}catch{reject(Error('Respuesta inesperada'))}
      })
    })
    req.on('timeout',()=>req.destroy(Error('Tiempo agotado')))
    req.on('error',reject);req.end(body===undefined?undefined:JSON.stringify(body))
  })
}

export async function riotSession(){
  if(cachedSession && Date.now()-sessionTime<30000)return cachedSession
  const root=process.env.LOCALAPPDATA
  if(!root)fail('Abre Riot Client y VALORANT')
  let lock,log
  try{
    lock=(await readFile(join(root,'Riot Games','Riot Client','Config','lockfile'),'utf8')).trim().split(':')
    log=await logTail(join(root,'VALORANT','Saved','Logs','ShooterGame.log'))
  }catch{fail('Abre VALORANT para detectar la región')}
  if(!lock[3] || !/^\d+$/.test(lock[2]))fail('Riot Client no está disponible')
  const local=(path,method='GET',body)=>localRiotRequest(lock[2],lock[3],method,path,body)
  const token=await local('/entitlements/v1/token')
  if(!uuid.test(token?.subject) || !token.accessToken || !token.token)fail('Inicia sesión en Riot Client')
  const matches=[...log.matchAll(/https:\/\/glz-(na|latam|br|eu|ap|kr)-1\.(na|pbe|eu|ap|kr)\.a\.pvp\.net/g)]
  const deployment=matches.at(-1)
  if(!deployment)fail('No se pudo detectar la región de VALORANT')
  const versions=[...log.matchAll(/CI server version: (\S+)/g)]
  let version=versions.at(-1)?.[1]
  if(!version){
    const response=await fetch('https://valorant-api.com/v1/version',{signal:AbortSignal.timeout(4000),redirect:'error'})
    if(!response.ok)fail('Versión no disponible')
    version=JSON.parse(await responseText(response,1000000)).data.riotClientVersion
  }
  const [,region,shard]=deployment
  const headers={Authorization:'Bearer '+token.accessToken,'X-Riot-Entitlements-JWT':token.token,
    'X-Riot-ClientPlatform':platform,'X-Riot-ClientVersion':version,'Content-Type':'application/json'}
  async function remote(host,path,method='GET',body){
    const base=host==='glz'?'https://glz-'+region+'-1.'+shard+'.a.pvp.net':'https://pd.'+shard+'.a.pvp.net'
    const response=await fetch(base+path,{method,headers,body:body===undefined?undefined:JSON.stringify(body),
      signal:AbortSignal.timeout(5000),redirect:'error'})
    if(!response.ok)throw Error('Valorant HTTP '+response.status)
    const text=await responseText(response)
    return text?JSON.parse(text):null
  }
  cachedSession={id:token.subject,local,remote}
  sessionTime=Date.now()
  return cachedSession
}

const catalogCache=new Map()
const profileCache=new Map()
export function valorantMember(player,names={}){
  const identity=player.PlayerIdentity || player.Identity || {}
  const id=player.Subject
  const hidden=!!identity.Incognito
  const name=hidden?'':names[id] || (identity.GameName?
    identity.GameName+(identity.TagLine?'#'+identity.TagLine:''):'')
  const card=hidden?'':identity.PlayerCardID
  return {id,profile:hidden?'':id,agent:player.CharacterID || '',state:player.CharacterSelectionState || '',
    ready:!!player.IsReady,name,level:!hidden && !identity.HideAccountLevel && Number.isSafeInteger(identity.AccountLevel)?identity.AccountLevel:0,cardImage:typeof card==='string' && uuid.test(card)?
      'https://media.valorant-api.com/playercards/'+card+'/wideart.png':'',
    cardIcon:typeof card==='string' && uuid.test(card)?
      'https://media.valorant-api.com/playercards/'+card+'/smallart.png':''}
}
// Riot Client presence is a current snapshot. last_online_ts only records past activity.
export function valorantFriends(friends,presences){
  const byId=new Map()
  for(const p of Array.isArray(presences)?presences:[]){
    if(!p?.puuid)continue
    const entries=byId.get(p.puuid) || []
    entries.push(p);byId.set(p.puuid,entries)
  }
  return (Array.isArray(friends)?friends:[]).filter(f=>f?.puuid && f.game_name && f.game_tag).map(f=>{
    const entries=(byId.get(f.puuid) || []).filter(p=>!['offline','invisible'].includes(String(p.basic || '').toLowerCase()))
    const online=entries.length>0
    const val=entries.find(p=>String(p.product || '').toLowerCase()==='valorant' || String(p.productName || '').toLowerCase()==='valorant')
    let details={}
    if(val?.private){
      try{
        const raw=String(val.private)
        details=JSON.parse(raw.startsWith('{')?raw:Buffer.from(raw,'base64').toString('utf8')) || {}
      }catch{}
    }
    const inGame=online && String(details.sessionLoopState || '').toUpperCase()==='INGAME'
    const score=n=>n!==null && n!==undefined && n!=='' && /^\d+$/.test(String(n))?Number(n):null
    const card=details.playerCardId || details.playerCardID || ''
    const validCard=typeof card==='string' && uuid.test(card)
    return {id:f.puuid,name:f.game_name+'#'+f.game_tag,online,inGame,
      mode:inGame?String(details.queueId || ''):'',
      allyScore:inGame?score(details.partyOwnerMatchScoreAllyTeam):null,
      enemyScore:inGame?score(details.partyOwnerMatchScoreEnemyTeam):null,
      cardImage:validCard?'https://media.valorant-api.com/playercards/'+card+'/wideart.png':'',
      cardIcon:validCard?'https://media.valorant-api.com/playercards/'+card+'/smallart.png':''}
  }).sort((a,b)=>Number(b.online)-Number(a.online) || a.name.localeCompare(b.name))
}
export function valorantMap(maps,id){
  const key=String(id || '').toLowerCase()
  const map=(maps || []).find(m=>[m.uuid,m.mapUrl].some(v=>typeof v==='string' && v.toLowerCase()===key))
  return map?{name:map.displayName,image:map.splash || map.listViewIcon || ''}:null
}
export function valorantScoreboard(details,agents,id){
  const players=Array.isArray(details?.Players)?details.Players:[]
  const local=players.find(p=>p.Subject===id)
  return players.map(p=>{
    const agent=agents.find(a=>a.uuid===p.CharacterID)
    const hidden=(p.PlayerIdentity || p.Identity)?.Incognito
    const name=(!hidden && p.GameName)?p.GameName+(p.TagLine?'#'+p.TagLine:''):agent?.displayName || 'Jugador'
    return {name,champion:agent?.displayName || '',agentId:p.CharacterID || '',agentImage:agent?.displayIcon || '',
      team:p.TeamID || '',ally:!!local?.TeamID && p.TeamID===local.TeamID,self:p.Subject===id,
      kills:p.Stats?.Kills ?? null,deaths:p.Stats?.Deaths ?? null,assists:p.Stats?.Assists ?? null,
      score:p.Stats?.Score ?? null}
  })
}
export function valorantHistoryView(entry,details,agents,maps,id){
  const player=details?.Players?.find(p=>p.Subject===id)
  const team=details?.Teams?.find(t=>t.TeamID===player?.TeamID)
  const map=maps.find(m=>m.mapUrl?.toLowerCase()===details?.MatchInfo?.MapID?.toLowerCase())
  const agent=agents.find(a=>a.uuid===player?.CharacterID)
  return {name:agent?.displayName || '',agentId:agent?.uuid || '',agentImage:agent?.displayIcon || '',
    players:valorantScoreboard(details,agents,id),map:map?.displayName || '',mode:entry.QueueID || '',date:entry.GameStartTime,
    win:typeof team?.Won==='boolean'?team.Won:null,kills:player?.Stats?.Kills ?? null,
    deaths:player?.Stats?.Deaths ?? null,assists:player?.Stats?.Assists ?? null}
}
const agentType='01bb38e1-da47-4e6a-9b3d-945fe4655707'
const skinType='e7c63390-eda7-46e0-bb7a-a6abdacd2433'
const chromaType='3ad1b2b2-acdb-4524-852f-954a76ddae0a'
const skinImage=(skin,chroma)=>chroma?.displayIcon ||
  (chroma===skin?.chromas?.[0] ? skin?.displayIcon : chroma?.fullRender) || chroma?.fullRender || skin?.displayIcon || ''
async function catalog(kind){
  const old=catalogCache.get(kind)
  if(old && Date.now()-old.time<3600000)return old.data
  const response=await fetch('https://valorant-api.com/v1/'+kind+'?language=es-ES',
    {signal:AbortSignal.timeout(5000),redirect:'error'})
  if(!response.ok)fail('Catálogo no disponible')
  const data=JSON.parse(await responseText(response)).data
  catalogCache.set(kind,{time:Date.now(),data})
  return data
}
export function ownedSkinOptions(weapons,owned,variants,loadout){
  const ids=new Set(owned.map(x=>x.ItemID?.toLowerCase()))
  const chromas=new Set(variants.map(x=>x.ItemID?.toLowerCase()))
  const result=[]
  for(const item of weapons)for(const skin of item.skins || []){
    const levels=skin.levels || []
    const level=levels.filter(l=>ids.has(l.uuid.toLowerCase())).at(-1)
    const base=skin.displayName===item.displayName
    for(const chroma of skin.chromas || []){
      const first=chroma===skin.chromas[0]
      const available=!!(level || base) && (first || chromas.has(chroma.uuid.toLowerCase()))
      result.push({weapon:item.uuid,weaponName:item.displayName,skin:skin.uuid,
        level:level?.uuid || levels[0]?.uuid,chroma:chroma.uuid,name:chroma.displayName || skin.displayName,
        available,image:skinImage(skin,chroma),equipped:loadout.Guns?.some(g=>
          g.ID===item.uuid && g.SkinID===skin.uuid && g.ChromaID===chroma.uuid) || false})
    }
  }
  return result
}

export function weaponCollection(weapons,loadout){
  return weapons.map(weapon=>{
    const gun=loadout.Guns?.find(g=>g.ID===weapon.uuid)
    const skin=weapon.skins?.find(s=>s.uuid===gun?.SkinID)
    const chroma=skin?.chromas?.find(c=>c.uuid===gun?.ChromaID) || skin?.chromas?.[0]
    return {weapon:weapon.uuid,weaponName:weapon.displayName,category:weapon.shopData?.category || 'Melee',
      skin:skin?.uuid || '',chroma:chroma?.uuid || '',name:chroma?.displayName || skin?.displayName || '',
      image:skinImage(skin,chroma) || weapon.displayIcon || ''}
  })
}

export async function executeValorant(command,sessionFactory=riotSession){
  const {action,a,b}=command
  const {id,local,remote}=await sessionFactory()
  const glz=(path,method,body)=>remote('glz',path,method,body)
  const pd=(path,method,body)=>remote('pd',path,method,body)
  const safeId=x=>typeof x==='string' && uuid.test(x)
  const profile=action==='valProfileRank' || action==='valProfileHistory'
  let subject=id
  if(profile){
    if(!safeId(a) || a===id)fail('Acción no válida')
    const self=await glz('/parties/v1/players/'+id)
    if(!safeId(self?.CurrentPartyID))fail('Acción no válida')
    const room=await glz('/parties/v1/parties/'+self.CurrentPartyID)
    const member=room?.Members?.find(p=>p.Subject===a && !(p.PlayerIdentity || p.Identity)?.Incognito)
    if(!member)fail('Acción no válida')
    subject=a
  }
  if(action==='valRank' || action==='valProfileRank'){
    const [mmr,updates]=await Promise.all([
      pd('/mmr/v1/players/'+subject),
      pd('/mmr/v1/players/'+subject+'/competitiveupdates?startIndex=0&endIndex=0&queue=competitive').catch(()=>null)])
    const latest=updates?.Matches?.[0] || mmr?.LatestCompetitiveUpdate
    const tier=mmr?.QueueSkills?.competitive?.CompetitiveTier ?? latest?.TierAfterUpdate ?? 0
    const raw=latest?.TierAfterUpdate===tier?latest?.RankedRatingAfterUpdate:null
    return {ranks:[{queue:'competitive',tier:String(tier),division:'',
      points:Number.isFinite(raw)?(tier<24?raw%100:raw):null}]}
  }
  if(action==='valHistory' || action==='valProfileHistory'){
    const offset=profile?b:a
    const start=Number.isSafeInteger(offset) && offset>=0 && offset<=1000?offset:0
    const history=await pd('/match-history/v1/history/'+subject+'?startIndex='+start+'&endIndex='+(start+4))
    const entries=Array.isArray(history?.History)?history.History:[]
    const [agents,maps]=await Promise.all([catalog('agents').catch(()=>[]),catalog('maps').catch(()=>[])])
    const matches=await Promise.all(entries.map(async entry=>{
      const details=safeId(entry.MatchID)?await pd('/match-details/v1/matches/'+entry.MatchID).catch(()=>null):null
      return valorantHistoryView(entry,details,agents,maps,subject)
    }))
    const next=start+entries.length
    return {matches,next,hasMore:entries.length>0 && next<(history.Total ?? next)}
  }
  const missing=async promise=>{try{return await promise}catch(e){if(e.message==='Valorant HTTP 404')return null;throw e}}
  const preg=()=>missing(glz('/pregame/v1/players/'+id))
  const entitlement=async type=>{
    const data=await pd('/store/v1/entitlements/'+id+'/'+type)
    return data?.Entitlements || []
  }
  const agentsWithOwnership=async()=>{
    const [agents,owned]=await Promise.all([catalog('agents'),entitlement(agentType)])
    const ids=new Set(owned.map(x=>x.ItemID?.toLowerCase()))
    return agents.filter(x=>x.isPlayableCharacter).map(x=>({id:x.uuid,name:x.displayName,
      image:x.displayIcon,role:agentRole(x.role),available:!!x.isBaseContent || ids.has(x.uuid.toLowerCase())}))
  }
  const getLoadout=async()=>{
    const current=await missing(pd('/personalization/v3/players/'+id+'/playerloadout'))
    return current || pd('/personalization/v2/players/'+id+'/playerloadout')
  }
  const party=async()=>{
    const p=await missing(glz('/parties/v1/players/'+id))
    if(!safeId(p?.CurrentPartyID))fail('Abre VALORANT para gestionar la sala')
    return glz('/parties/v1/parties/'+p.CurrentPartyID)
  }
  if(action==='valPartyChat' || action==='valPartyChatSend'){
    const p=await party()
    if(!['DEFAULT','MATCHMAKING'].includes(p.State))fail('No hay sala activa')
    if(action==='valPartyChatSend' && (typeof a!=='string' || !a.trim() || a.length>400))
      fail('Mensaje inválido')
    const info=await local('/chat/v6/conversations/ares-parties')
    const rooms=Array.isArray(info?.conversations)?info.conversations:[]
    const cid=valorantPartyConversation(p,rooms)
    if(!cid)fail('Chat de grupo aún no disponible')
    if(action==='valPartyChatSend'){
      await local('/chat/v6/messages','POST',{cid,message:a.trim(),type:'groupchat'})
      return {ok:true}
    }
    const result=await local('/chat/v6/messages?cid='+encodeURIComponent(cid))
    const members=await memberDetails(Array.isArray(p.Members)?p.Members:[])
    return {conversationId:cid,messages:(Array.isArray(result?.messages)?result.messages:[])
      .filter(m=>m.cid===cid && m.type==='groupchat' && typeof m.body==='string' && m.body.trim())
      .sort((a,b)=>Number(a.time)-Number(b.time)).slice(-50)
      .map(m=>{
        const member=members.find(p=>p.id===m.puuid)
        const hidden=member && !member.profile
        const name=hidden?'Jugador':member?.name || (m.game_name?(m.game_name+(m.game_tag?'#'+m.game_tag:'')):m.name) || 'Jugador'
        return {id:m.id || '',time:m.time || '',self:m.puuid===id,name,body:m.body}
      })}
  }
  if(action==='valPregameChat' || action==='valPregameChatSend'){
    const p=await preg()
    if(!safeId(p?.MatchID))fail('No hay una elección de agente activa')
    const match=await glz('/pregame/v1/matches/'+p.MatchID)
    if(action==='valPregameChatSend' && (typeof a!=='string' || !a.trim() || a.length>400))
      fail('Mensaje inválido')
    const info=await local('/chat/v6/conversations/ares-pregame')
    const rooms=Array.isArray(info?.conversations)?info.conversations:[]
    const cid=valorantPregameConversation(match,rooms)
    if(!cid)fail('Chat del equipo aún no disponible')
    if(action==='valPregameChatSend'){
      await local('/chat/v6/messages','POST',{cid,message:a.trim(),type:'groupchat'})
      return {ok:true}
    }
    const result=await local('/chat/v6/messages?cid='+encodeURIComponent(cid))
    const team=match.AllyTeam || match.Teams?.find(t=>t.Players?.some(x=>x.Subject===id))
    const members=await memberDetails(Array.isArray(team?.Players)?team.Players:[])
    return {conversationId:cid,messages:(Array.isArray(result?.messages)?result.messages:[])
      .filter(m=>m.cid===cid && m.type==='groupchat' && typeof m.body==='string' && m.body.trim())
      .sort((a,b)=>Number(a.time)-Number(b.time)).slice(-50)
      .map(m=>{
        const member=members.find(p=>p.id===m.puuid)
        const hidden=member && !member.profile
        const name=hidden?'Jugador':member?.name || (m.game_name?(m.game_name+(m.game_tag?'#'+m.game_tag:'')):m.name) || 'Jugador'
        return {id:m.id || '',time:m.time || '',self:m.puuid===id,name,body:m.body}
      })}
  }
  async function memberDetails(players){
    const ids=players.filter(p=>safeId(p.Subject) && !(p.PlayerIdentity || p.Identity)?.Incognito)
      .map(p=>p.Subject).sort()
    let names={}
    if(ids.length){
      const key=id+':'+ids.join(',')
      const cached=profileCache.get(key)
      if(cached && Date.now()-cached.time<60000)names=cached.names
      else try{
        const result=await pd('/name-service/v2/players','PUT',ids)
        for(const p of Array.isArray(result)?result:[]){
          if(p.Subject && p.GameName)names[p.Subject]=p.GameName+(p.TagLine?'#'+p.TagLine:'')
        }
        if(profileCache.size>100)profileCache.clear()
        profileCache.set(key,{names,time:Date.now()})
      }catch{}
    }
    return players.map(p=>valorantMember(p,names))
  }
  if(action==='valAlertState'){
    const current=await missing(glz('/core-game/v1/players/'+id))
    if(safeId(current?.MatchID))return {phase:'game'}
    const p=await preg()
    if(safeId(p?.MatchID))return {phase:'select',match:p.MatchID}
    const pty=await party()
    return {phase:pty.State==='MATCHMAKING'?'queue':'lobby',queueElapsedMs:valorantQueueElapsed(pty)}
  }
  const loadPath='/personalization/v2/players/'+id+'/playerloadout'
  if(action==='valState'){
    const current=await missing(glz('/core-game/v1/players/'+id))
    if(safeId(current?.MatchID))return {phase:'game',match:current.MatchID}
    const p=await preg()
    if(p?.MatchID && safeId(p.MatchID)){
      const match=await glz('/pregame/v1/matches/'+p.MatchID)
      const team=match.AllyTeam || match.Teams?.find(t=>t.Players?.some(x=>x.Subject===id))
      const agents=await agentsWithOwnership()
      let map=null
      try{map=valorantMap(await catalog('maps'),match.MapID)}catch{}
      return {phase:'select',match:p.MatchID,pickReady:valorantPickReady(p.MatchID),agents,self:id,remaining:match.PhaseTimeRemainingNS,map,
        team:await memberDetails(team?.Players || [])}
    }
    const pty=await party()
    return {phase:pty.State==='MATCHMAKING'?'queue':'lobby',queueElapsedMs:valorantQueueElapsed(pty),self:id,queue:pty.MatchmakingData?.QueueID,
      queues:pty.EligibleQueues || [],owner:pty.Members?.some(x=>x.Subject===id && x.IsOwner),
      members:await memberDetails(pty.Members || [])}
  }
  if(action==='valSelect' || action==='valLock'){
    if(!safeId(a))fail('Agente inválido')
    const p=await preg()
    if(!safeId(p?.MatchID))fail('No hay selección activa')
    if(!valorantPickReady(p.MatchID))fail('Espera unos segundos antes de elegir agente')
    const match=await glz('/pregame/v1/matches/'+p.MatchID)
    const team=match.AllyTeam || match.Teams?.find(t=>t.Players?.some(x=>x.Subject===id))
    const self=team?.Players?.find(x=>x.Subject===id)
    if(!self || self.CharacterSelectionState==='locked' ||
      team.Players.some(x=>x.Subject!==id && x.CharacterID===a && x.CharacterSelectionState==='locked'))fail('Agente no disponible')
    if(!(await agentsWithOwnership()).some(x=>x.id===a && x.available))fail('Agente no adquirido')
    if(action==='valLock' && self.CharacterID!==a)fail('Preselecciona primero el agente')
    await glz('/pregame/v1/matches/'+p.MatchID+'/'+(action==='valLock'?'lock':'select')+'/'+a,'POST')
    return {ok:true}
  }
  if(action==='valFriends'){
    const [friends,presences]=await Promise.all([local('/chat/v4/friends'),local('/chat/v4/presences')])
    return {friends:valorantFriends(friends?.friends,presences?.presences)}
  }
  if(action==='valInvite'){
    if(!safeId(a))fail('Amigo inválido')
    const friends=await local('/chat/v4/friends')
    const f=friends.friends?.find(x=>x.puuid===a)
    if(!f?.game_name || !f.game_tag)fail('Amigo no disponible')
    const p=await party()
    await glz('/parties/v1/parties/'+p.ID+'/invites/name/'+encodeURIComponent(f.game_name)+'/tag/'+encodeURIComponent(f.game_tag),'POST')
    return {ok:true}
  }
  if(['valQueue','valCancel','valQueueType'].includes(action)){
    const p=await party(),path='/parties/v1/parties/'+p.ID
    if(action==='valQueueType'){
      if(!p.EligibleQueues?.includes(a))fail('Cola no disponible')
      await glz(path+'/queue','POST',{queueID:a})
    }else{
      if(action==='valQueue' && p.State==='MATCHMAKING')fail('Ya estás en cola')
      await glz(path+'/matchmaking/'+(action==='valQueue'?'join':'leave'),'POST')
    }
    return {ok:true}
  }
  if(action==='valCollection'){
    const [loadout,weapons]=await Promise.all([getLoadout(),catalog('weapons')])
    return {weapons:weaponCollection(weapons,loadout)}
  }
  if(action==='valWeaponSkins'){
    if(!safeId(a))fail('Arma inválida')
    const [loadout,skins,variants,weapons]=await Promise.all([getLoadout(),
      entitlement(skinType),entitlement(chromaType),catalog('weapons')])
    const weapon=weapons.find(w=>w.uuid===a)
    if(!weapon)fail('Arma no disponible')
    const options=ownedSkinOptions([weapon],skins,variants,loadout)
    options.sort((x,y)=>Number(y.available)-Number(x.available) || Number(y.equipped)-Number(x.equipped))
    return {skins:options}
  }
  if(action==='valSkins' || action==='valEquip'){
    const [loadout,skins,variants,weapons]=await Promise.all([getLoadout(),
      entitlement(skinType),entitlement(chromaType),catalog('weapons')])
    const options=ownedSkinOptions(action==='valEquip'?weapons.filter(w=>w.uuid===a):weapons,skins,variants,loadout)
    if(action==='valSkins')return {skins:options}
    const chosen=options.find(x=>x.weapon===a && x.chroma===b)
    const gun=loadout.Guns?.find(x=>x.ID===a)
    if(!chosen?.available || !chosen.level || !gun)fail('Aspecto no disponible')
    gun.SkinID=chosen.skin;gun.SkinLevelID=chosen.level;gun.ChromaID=chosen.chroma
    await pd(loadPath,'PUT',{Guns:loadout.Guns,Sprays:loadout.Sprays,Identity:loadout.Identity,Incognito:loadout.Incognito})
    return {ok:true}
  }
  fail('Acción desconocida')
}
