import {catalog,loadPages,savePage,createPage,friends} from './loadout.mjs'
import https from 'node:https'
import {readFileSync} from 'node:fs'
import {randomInt} from 'node:crypto'

export function league(method, path, body, binary=false) {
  const file = process.env.LEAGUE_LOCKFILE || 'C:/Riot Games/League of Legends/lockfile'
  const [,,port,password] = readFileSync(file,'utf8').trim().split(':')
  if (!password || !/^\d+$/.test(port)) throw Error('Cliente no disponible')
  return new Promise((resolve,reject)=>{
    // Only the fixed loopback destination uses the client's self-signed certificate.
    const req=https.request({hostname:'127.0.0.1', port, path, method,
      auth:'riot:'+password, rejectUnauthorized:false,
      headers:{'Content-Type':'application/json'}},res=>{
      if(binary){
        const chunks=[]
        let size=0
        res.on('data',chunk=>{
          size+=chunk.length
          if(size>1500000)req.destroy(Error('Imagen demasiado grande'))
          else chunks.push(chunk)
        })
        res.on('end',()=>res.statusCode>=300?reject(Error('League HTTP '+res.statusCode)):
          resolve({image:Buffer.concat(chunks).toString('base64')}))
        return
      }
      let data=''
      res.setEncoding('utf8')
      res.on('data',chunk=>{
        data+=chunk
        if(data.length>8000000)req.destroy(Error('Respuesta demasiado larga'))
      })
      res.on('end',()=>{
        if(res.statusCode>=300) return reject(Error('League HTTP '+res.statusCode))
        try { resolve(data ? JSON.parse(data) : null) } catch { reject(Error('Respuesta inesperada')) }
      })
    })
    req.setTimeout(3000,()=>req.destroy(Error('Tiempo agotado')))
    req.on('error',reject)
    req.end(JSON.stringify(body))
  })
}

const draft='/lol-champ-select/v1/session'
const lobby='/lol-lobby/v2/lobby'
const inbox='/lol-lobby/v2/received-invitations'
const quickSlots='/lol-lobby/v1/lobby/members/localMember/player-slots'
const quickRoles=['TOP','JUNGLE','MIDDLE','BOTTOM','UTILITY']
const slotView=slot=>({championId:slot.championId,positionPreference:slot.positionPreference,
  skinId:slot.skinId,spell1:slot.spell1,spell2:slot.spell2})
let quickNames
async function quickChampionNames(get){
  if(!quickNames)quickNames=get('/lol-game-data/assets/v1/champion-summary.json')
    .then(champions=>new Map(champions.map(c=>[c.id,c.name])))
    .catch(()=>{quickNames=null;return new Map()})
  return quickNames
}

export function updateQuickSlot(slots,index,change){
  if(!Array.isArray(slots) || ![0,1].includes(index) || !slots[index] || !change)throw Error('Acción no disponible')
  const {field,value}=change
  const copy=slots.map(s=>({...s})),slot=copy[index]
  if(field==='championId' && Number.isInteger(value) && value>0 && value<1000){
    slot.championId=value;slot.skinId=value*1000
  }else if(field==='positionPreference' && quickRoles.includes(value) && copy[1-index]?.positionPreference!==value){
    slot.positionPreference=value
  }else if(['spell1','spell2'].includes(field) && Number.isInteger(value) && value>0){
    const other=field==='spell1'?'spell2':'spell1'
    if(slot[other]===value)slot[other]=slot[field]
    slot[field]=value
  }else throw Error('Acción no disponible')
  return copy
}
async function pending(get){
  const list=await get(inbox)
  if(!Array.isArray(list))return []
  return Promise.all(list.filter(x=>['Pending','Requested'].includes(x.state) && x.invitationId)
    .map(async x=>({id:x.invitationId,name:x.fromSummonerName || x.fromGameName ||
      (x.fromPuuid || x.fromSummonerId ? await memberName(get,{puuid:x.fromPuuid,summonerId:x.fromSummonerId}) : '') || 'Invocador',
      queue:x.gameConfig?.queueId,allowed:x.canAcceptInvitation!==false})))
}
export async function wardrobe(get,id){
  const [all,ids]=await Promise.all([get('/lol-champ-select/v1/skin-carousel-skins').catch(()=>[]),
     get('/lol-champ-select/v1/pickable-skin-ids').catch(()=>null)])
  const owned=x=>!x.disabled && (x.isBase || (Array.isArray(ids)?ids.includes(x.id):!!(x.unlocked||x.ownership?.owned)))
  const summoner=await get('/lol-summoner/v1/current-summoner').catch(()=>null)
  const sid=summoner?.summonerId
  const root=Number.isSafeInteger(sid) && sid>0?
    '/lol-champions/v1/inventories/'+sid+'/champions/'+id:null
  const inventory=root?await get(root+'/skins').catch(()=>[]):[]
  const inventorySkins=new Map((Array.isArray(inventory)?inventory:[]).map(s=>[s.id,s]))
  const carousel=Array.isArray(all)?all.filter(x=>x.championId===id):[]
  const skins=carousel.length?carousel:[...inventorySkins.values()].filter(x=>x.championId===id)
  const result=[]
  // The carousel can omit chromas. The champion inventory supplies ownership and variants.
  for(let i=0;i<skins.length;i+=6){
    const batch=await Promise.all(skins.slice(i,i+6).map(async x=>{
      const inv=inventorySkins.get(x.id)
      const available=!!(owned(x) || (!x.disabled && inv?.ownership?.owned))
      let variants=Array.isArray(inv?.chromas) && inv.chromas.length?inv.chromas:x.chromas
      if((!Array.isArray(variants) || !variants.length || variants.some(c=>typeof c!=='object')) &&
         root && available && !x.isBase){
        const fetched=await get(root+'/skins/'+x.id+'/chromas').catch(()=>[])
        if(Array.isArray(fetched) && fetched.length)variants=fetched
      }
      return {id:x.id,name:x.name,available,chromas:(Array.isArray(variants)?variants:[])
        .filter(c=>c && Number.isInteger(c.id)).map(c=>({id:c.id,
          name:c.name || c.description || 'Chroma '+c.id,colors:c.colors||[],
          available:!c.disabled && !!(ids?.includes?.(c.id) || c.unlocked || c.ownership?.owned)}))}
    }))
    result.push(...batch)
  }
  return result
}
function equippedSkin(skins,selected){
  return skins.find(s=>s.id===selected || s.chromas.some(c=>c.id===selected))
}
let draftWardrobe={key:'',skins:null}
const roles=['TOP','JUNGLE','MIDDLE','BOTTOM','UTILITY','FILL']
// Champion select uses these aliases in team slot order.
const draftAliases=['Gromp','Murk Wolf','Raptor','Krug','Scuttle Crab']
const draftNames=new Map()
function draftProgress(session,actions){
  const timer=session.timer || {}
  const active=actions.filter(a=>a.isInProgress && !a.completed && ['ban','pick'].includes(a.type))
  const stage=timer.phase==='PLANNING'?'planning':
    active.some(a=>a.type==='ban')?'ban':active.some(a=>a.type==='pick')?'pick':
    timer.phase==='FINALIZATION'?'finalization':'waiting'
  const milliseconds=[timer.adjustedTimeLeftInPhase,timer.timeLeftInPhase].find(Number.isFinite)
  const seconds=[timer.adjustedTimeLeftInPhaseInSec,timer.timeLeftInPhaseInSec].find(Number.isFinite)
  const remaining=milliseconds ?? (seconds===undefined?undefined:seconds*1000)
  const total=Number.isFinite(timer.totalTimeInPhase)?timer.totalTimeInPhase:
    Number.isFinite(timer.totalTimeInPhaseInSec)?timer.totalTimeInPhaseInSec*1000:0
  const activeActions=[]
  for(const type of ['ban','pick']){
    const groups=session.actions || []
    let order=0
    for(const group of groups){
      const matching=(Array.isArray(group)?group:[group]).filter(a=>a?.type===type)
      if(!matching.length)continue
      order++
      for(const a of matching)if(a.isInProgress && !a.completed)
        activeActions.push({cellId:a.actorCellId,type,order})
    }
  }
  return {draftStage:stage,activeActions,
    ...(total>0?{totalMs:total}:{}),
    ...(timer.isInfinite || !Number.isFinite(remaining)?{}:{remainingMs:Math.max(0,remaining)})}
}
function firstPick(session){
  if(session.benchEnabled || session.allowSubsetChampionPicks)return undefined
  const allies=new Set((session.myTeam || []).map(p=>p.cellId))
  const enemies=new Set((session.theirTeam || []).map(p=>p.cellId))
  for(const group of session.actions || []){
    const picks=(Array.isArray(group)?group:[group]).filter(a=>a?.type==='pick')
    if(!picks.length)continue
    if(picks.length!==1)return undefined
    const sides=new Set(picks.map(a=>allies.has(a.actorCellId)?'ally':enemies.has(a.actorCellId)?'enemy':null))
    if(sides.size!==1 || sides.has(null))return undefined
    return {side:[...sides][0],cellId:picks[0].actorCellId}
  }
  return undefined
}
export function draftPickOrder(session){
  if(!session || session.benchEnabled || session.allowSubsetChampionPicks)return []
  const allies=new Set((session.myTeam || []).map(p=>p.cellId))
  const enemies=new Set((session.theirTeam || []).map(p=>p.cellId))
  const entries=[]
  let turn=0
  for(const group of session.actions || []){
    const picks=(Array.isArray(group)?group:[group]).filter(a=>a?.type==='pick')
    if(!picks.length)continue
    turn++
    for(const pick of picks){
      const side=allies.has(pick.actorCellId)?'ally':enemies.has(pick.actorCellId)?'enemy':null
      if(!side)continue
      entries.push({cellId:pick.actorCellId,side,turn,first:turn===1 && picks.length===1,
        status:pick.completed?'done':pick.isInProgress?'current':'upcoming'})
    }
  }
  if(turn===1 && entries.length>1)return []
  const current=entries.find(p=>p.status==='current')
  const started=!!current || entries.some(p=>p.status==='done')
  const next=started?entries.find(p=>p.status==='upcoming' && (!current || p.turn>current.turn))?.turn:undefined
  for(const entry of entries)if(entry.status==='upcoming' && entry.turn===next)entry.status='next'
  return entries
}
function draftBans(session,actions){
  const teams={ally:new Set((session.myTeam||[]).map(p=>p.cellId)),
    enemy:new Set((session.theirTeam||[]).map(p=>p.cellId))}
  const result={ally:[],enemy:[]}
  for(const ban of actions.filter(x=>x.type==='ban' && x.completed && x.championId>0)
    .sort((a,b)=>a.actorCellId-b.actorCellId)){
    const side=teams.ally.has(ban.actorCellId)?'ally':teams.enemy.has(ban.actorCellId)?'enemy':null
    if(side)result[side].push({cellId:ban.actorCellId,championId:ban.championId})
  }
  // The client may retain the team ban lists after individual actions disappear.
  for(const [side,key] of [['ally','myTeamBans'],['enemy','theirTeamBans']]){
    for(const id of session.bans?.[key] || [])
      if(Number.isInteger(id) && id>0 && !result[side].some(b=>b.championId===id))
        result[side].push({championId:id})
  }
  return result
}
export function clearBannedHover(session){
  if(!session)return {session,clears:[],banned:new Set()}
  const actions=(session.actions || []).flat()
  const banned=new Set([
    ...actions.filter(a=>a?.type==='ban' && a.completed && a.championId>0).map(a=>a.championId),
    ...(session.bans?.myTeamBans || []),...(session.bans?.theirTeamBans || [])
  ].filter(id=>Number.isSafeInteger(id) && id>0))
  const clears=[]
  const clean=a=>{
    if(a?.type==='pick' && !a.completed && a.actorCellId===session.localPlayerCellId && banned.has(a.championId)){
      if(Number.isSafeInteger(a.id))clears.push(a.id)
      return {...a,championId:0}
    }
    return a
  }
  const locked=actions.some(a=>a?.type==='pick' && a.completed && a.actorCellId===session.localPlayerCellId)
  const cleaned={...session,actions:(session.actions || []).map(group=>
    Array.isArray(group)?group.map(clean):clean(group)),
    myTeam:(session.myTeam || []).map(p=>p.cellId===session.localPlayerCellId
      ?{...p,championPickIntent:banned.has(p.championPickIntent)?0:p.championPickIntent,
        championId:!locked && banned.has(p.championId)?0:p.championId}:p)}
  return {session:cleaned,clears,banned}
}
export function widgetDraftSnapshot(phase,session){
  if(phase!=='ChampSelect' || !session)return {phase}
  const actions=(session.actions || []).flat()
  const local=session.localPlayerCellId
  const current=actions.find(a=>a.actorCellId===local && a.isInProgress && !a.completed)
  const banDone=actions.some(a=>a.actorCellId===local && a.type==='ban' && a.completed)
  const pickDone=actions.some(a=>a.actorCellId===local && a.type==='pick' && a.completed)
  const intent=!pickDone && (session.timer?.phase==='PLANNING' || (!current && banDone))
  const self=session.myTeam?.find(p=>p.cellId===local)
  const locked=self?.championId>0 && (pickDone || session.timer?.phase==='FINALIZATION' ||
    !actions.some(a=>a.actorCellId===local && a.type==='pick'))
  const members=team=>(team || []).map(p=>{
    const pick=actions.find(a=>a.actorCellId===p.cellId && a.type==='pick' && !a.completed)
    return {cellId:p.cellId,championId:p.championId || pick?.championId || p.championPickIntent || 0,
      assignedPosition:p.assignedPosition || ''}
  })
  return {phase,localCell:local,...(locked?{locked:self.championId}:{}),turn:intent?'intent':current?.type || '',actionId:intent?-1:current?.id ?? -1,
    hover:intent?(pendingPick?.champion || session.myTeam?.find(p=>p.cellId===local)?.championPickIntent || 0):current?.championId || 0,
    team:members(session.myTeam),enemy:members(session.theirTeam),banTeams:draftBans(session,actions),
    activeActions:draftProgress(session,actions).activeActions,pickOrder:draftPickOrder(session),
    positionSwaps:(session.positionSwaps || []).map(({id,cellId,state})=>({id,cellId,state})),
    pickOrderSwaps:(session.pickOrderSwaps || []).map(({id,cellId,state})=>({id,cellId,state}))}
}
let pendingPick=null
let lastHoverClear={key:'',at:0}
let draftQueue={gameId:null,id:null}
let queueAvailability={at:0,unavailable:[]}
async function unavailableModes(get){
  if(Date.now()-queueAvailability.at<30000)return queueAvailability.unavailable
  const queues=await get('/lol-game-queues/v1/queues').catch(()=>null)
  if(!Array.isArray(queues))return []
  const unavailable=[480,4310].filter(id=>{
    const queue=queues.find(q=>q.id===id)
    return !queue || queue.isEnabled===false || queue.isVisible===false ||
      (queue.queueAvailability && queue.queueAvailability!=='Available')
  })
  queueAvailability={at:Date.now(),unavailable}
  return unavailable
}
let benchSwapTime=0,benchSwapGame=''
let autoAcceptRequest=null
let autoAcceptGeneration=0
const waitForAccept=()=>new Promise(resolve=>setTimeout(resolve,randomInt(1000,2001)))
// Keep checking on the PC while the paired device has enabled auto-accept.
export function createAutoAccept(api,{schedule=setTimeout,cancel=clearTimeout,wait=waitForAccept}={}){
  let enabled=false,timer=null,running=false
  const tick=async()=>{
    timer=null
    if(!enabled || running)return
    running=true
    let delay=350
    try{
      const result=await execute(api,{action:'autoAccept'},{wait})
      if(result.phase==='ReadyCheck' && !result.accepted)delay=250
    }catch{delay=300}
    finally{
      running=false
      if(enabled && timer===null)timer=schedule(tick,delay)
      timer?.unref?.()
    }
  }
  return {
    setEnabled(value){
      enabled=value===true
      if(!enabled)autoAcceptGeneration++
      if(timer!==null){cancel(timer);timer=null}
      if(enabled && !running)void tick()
    }
  }
}
let chatCache={path:'',sent:[]}
function chatPlayer(message,players){
  const pairs=[['fromPuuid','puuid'],['fromObfuscatedPuuid','obfuscatedPuuid'],
    ['fromSummonerId','summonerId'],['fromObfuscatedSummonerId','obfuscatedSummonerId'],
    ['fromPid','pid'],['fromId','chatId']]
  for(const [source,target] of pairs){
    const value=message?.[source]
    if(value===undefined || value===null || value==='' || String(value)==='0')continue
    const player=players.find(p=>p?.[target]!==undefined && String(p[target])===String(value))
    if(player)return player
  }
  return null
}
async function draftMember(get,player,actions){
  const {cellId,assignedPosition,championId,spell1Id,spell2Id}=player
  const pick=actions.find(a=>a.actorCellId===cellId && a.type==='pick' && !a.completed)
  const pickHover=pick?.championId || player.championPickIntent || 0
  const visibility=String(player.nameVisibilityType || '').toUpperCase()
  let name=''
  if(!visibility || visibility==='VISIBLE' || visibility==='UNHIDDEN'){
    const info=player.summonerInfo || {}
    name=player.gameName || info.gameName || player.displayName || info.displayName ||
      player.summonerName || info.summonerName || ''
    if(!name && (visibility==='VISIBLE' || visibility==='UNHIDDEN') && (player.puuid || player.summonerId>0)){
      const key=player.puuid || 'id:'+player.summonerId
      name=draftNames.get(key) || await memberName(get,player) || ''
      if(name){
        if(draftNames.size>=100)draftNames.clear()
        draftNames.set(key,name)
      }
    }
  }
  if(!name)name=draftAliases[((cellId%5)+5)%5] || 'Jugador'
  return {cellId,assignedPosition,championId,pickHover,spell1Id,spell2Id,name}
}
function memberAction(room,id){
  const local=room.localMember || room.members?.find(p=>p.isLocalPlayer)
  if(!local?.isLeader)return
  const target=room.members?.find(p=>String(p.puuid || p.summonerId)===id)
  if(!target || target.isLocalPlayer || target.isLeader || target===local ||
    (local.puuid && target.puuid===local.puuid) ||
    (local.summonerId>0 && target.summonerId===local.summonerId))return
  if(target.puuid)return '/lol-lobby/v3/lobby/members/'+encodeURIComponent(target.puuid)
  if(target.summonerId>0)return lobby+'/members/'+target.summonerId
}
async function memberName(get,p){
  if(p.gameName || p.summonerName)return p.gameName || p.summonerName
  const key=p.puuid?'v2/summoners/puuid/'+encodeURIComponent(p.puuid):
    p.summonerId>0?'v1/summoners/'+p.summonerId:null
  const profile=key?await get('/lol-summoner/'+key).catch(()=>null):null
  return profile?.gameName || profile?.displayName || profile?.internalName
}
async function lobbySelf(get,room){
  const members=room?.members || []
  const matches=(p,local)=>!!local && ((!!p.puuid && p.puuid===local.puuid) ||
    (p.summonerId>0 && p.summonerId===local.summonerId))
  if(members.some(p=>p.isLocalPlayer))return p=>!!p.isLocalPlayer
  if(members.every(p=>p.nameVisibilityType && !['VISIBLE','UNHIDDEN'].includes(String(p.nameVisibilityType).toUpperCase())))
    return ()=>false
  let local=room?.localMember
  if(!members.some(p=>matches(p,local)) && members.length)
    local=await get('/lol-summoner/v1/current-summoner').catch(()=>null)
  return p=>matches(p,local)
}
async function draftChat(get,session){
  const rooms=await get('/lol-chat/v1/conversations')
  const active=session.chatDetails?.multiUserChatId
  const list=Array.isArray(rooms)?rooms:rooms?.conversations || []
  const room=list.find(c=>c.id && c.id===active) ||
    list.find(c=>c.id && active && c.id.split('@')[0]===active.split('@')[0]) ||
    list.find(c=>c.id && c.type==='championSelect')
  const id=room?.id || active
  return id?{path:'/lol-chat/v1/conversations/'+encodeURIComponent(id)+'/messages',room}:null
}

export function lobbyConversation(lobbyRoom,rooms){
  const active=lobbyRoom?.multiUserChatId || lobbyRoom?.chatRoomId
  if(typeof active==='string' && active){
    const bare=id=>String(id || '').split('@')[0].toLowerCase()
    const exact=rooms.find(c=>c?.id===active)
    const matching=rooms.filter(c=>c?.id && bare(active) && bare(c.id)===bare(active))
    return exact || (matching.length===1?matching[0]:{id:active})
  }
  const candidates=rooms.filter(c=>c?.type==='lobby' && typeof c.id==='string' && c.id)
  return candidates.length===1?candidates[0]:null
}
export function championFavorites(grid){
  const positions={top:'TOP',jungle:'JUNGLE',middle:'MIDDLE',bottom:'BOTTOM',support:'UTILITY',utility:'UTILITY'}
  const favorites={}
  for(const champion of Array.isArray(grid)?grid:[]){
    if(!Number.isInteger(champion?.id) || champion.id<=0 || !Array.isArray(champion.positionsFavorited))continue
    const roles=[...new Set(champion.positionsFavorited
      .map(p=>typeof p==='string'?positions[p.toLowerCase()]:null).filter(Boolean))]
    if(roles.length)favorites[champion.id]=roles
  }
  return favorites
}

export async function equippedPage(get){
  const current=await get('/lol-perks/v1/currentpage').catch(()=>null)
  if(current?.name?.trim())return {id:current.id,name:current.name}
  const pages=await get('/lol-perks/v1/pages').catch(()=>[])
  const list=Array.isArray(pages)?pages:[]
  const selected=(current?.id!=null && list.find(p=>p.id===current.id)) ||
    list.find(p=>p.current===true || p.isActive===true)
  const page=selected || current
  return page?{id:page.id,name:page.name||''}:null
}

async function subsetChoices(get,session){
  if(!session.allowSubsetChampionPicks && !session.benchEnabled)return []
  const subset=await get('/lol-lobby-team-builder/champ-select/v1/subset-champion-list').catch(()=>null)
  const ids=Array.isArray(subset) && subset.length?subset:
    session.allowSubsetChampionPicks?await get('/lol-champ-select/v1/pickable-champion-ids').catch(()=>[]):[]
  return [...new Set((Array.isArray(ids)?ids:[]).filter(id=>Number.isInteger(id) && id>0))]
}

export function leagueScoreboard(game,localId,names=new Map()){
  const participants=Array.isArray(game?.participants)?game.participants:[]
  const identities=new Map((Array.isArray(game?.participantIdentities)?game.participantIdentities:[]).map(x=>[x.participantId,x.player]))
  const local=participants.find(p=>p.participantId===localId)
  return participants.map(p=>{
    const identity=identities.get(p.participantId) || {},stats=p.stats || {}
    const champion=names.get(p.championId) || '#'+p.championId
    const name=identity.gameName || identity.summonerName || identity.displayName || champion
    return {name,champion,championId:p.championId,team:String(p.teamId ?? ''),
      ally:!!local && p.teamId===local.teamId,self:p.participantId===localId,
      kills:stats.kills ?? null,deaths:stats.deaths ?? null,assists:stats.assists ?? null,
      cs:stats.totalMinionsKilled==null && stats.neutralMinionsKilled==null?null:
        (stats.totalMinionsKilled || 0)+(stats.neutralMinionsKilled || 0)}
  })
}
export async function execute(api,{action,a,b},{wait=waitForAccept}={}) {
  if(action==='profileRank' || action==='profileHistory'){
    const room=await api('GET',lobby)
    const member=room?.members?.find(p=>typeof p.puuid==='string' && p.puuid===a && !p.isLocalPlayer &&
      (!p.nameVisibilityType || ['VISIBLE','UNHIDDEN'].includes(String(p.nameVisibilityType).toUpperCase())))
    if(!member || !/^[A-Za-z0-9_-]{1,128}$/.test(a))throw new Error('Acción no válida')
    if(action==='profileRank'){
      const data=await api('GET','/lol-ranked/v1/ranked-stats/'+encodeURIComponent(a))
      return {ranks:Object.entries(data?.queueMap || {}).filter(([key])=>['RANKED_SOLO_5x5','RANKED_FLEX_SR'].includes(key))
        .map(([queue,r])=>({queue,tier:r.tier || '',division:r.division || '',points:r.leaguePoints ?? 0,
          wins:r.wins ?? 0,losses:r.losses ?? 0}))}
    }
  }
  if(action==='rank' || action==='rankBadge'){
    const data=await api('GET','/lol-ranked/v1/current-ranked-stats')
    const ranks=Object.entries(data?.queueMap || {}).filter(([key])=>['RANKED_SOLO_5x5','RANKED_FLEX_SR'].includes(key))
      .map(([queue,r])=>({queue,tier:r.tier || '',division:r.division || '',points:r.leaguePoints ?? 0,
        wins:r.wins ?? 0,losses:r.losses ?? 0}))
    if(action==='rankBadge'){
      const self=await api('GET','/lol-summoner/v1/current-summoner').catch(()=>null)
      const icon=Number.isSafeInteger(self?.profileIconId) && self.profileIconId>=0
        ?await api('GET','/lol-game-data/assets/v1/profile-icons/'+self.profileIconId+'.jpg',undefined,true).catch(()=>null):null
      return {ranks,name:self?.gameName || self?.displayName || self?.summonerName || '',level:self?.summonerLevel || 0,
        profileImage:icon?.image || ''}
    }
    return {ranks}
  }
  if(action==='history' || action==='profileHistory'){
    const offset=action==='profileHistory'?b:a
    const start=Number.isSafeInteger(offset) && offset>=0 && offset<=1000?offset:0
    const [self,data,champions]=await Promise.all([
      action==='profileHistory'?{puuid:a}:api('GET','/lol-summoner/v1/current-summoner'),
      api('GET','/lol-match-history/v1/products/lol/'+(action==='profileHistory'?encodeURIComponent(a):'current-summoner')+'/matches?begIndex='+start+'&endIndex='+(start+9)),
      api('GET','/lol-game-data/assets/v1/champion-summary.json').catch(()=>[])])
    const names=new Map((Array.isArray(champions)?champions:[]).map(c=>[c.id,c.name]))
    const games=data?.games?.games || []
    const matches=games.map(g=>{
      const identity=g.participantIdentities?.find(p=>(self.puuid && p.player?.puuid===self.puuid) ||
        (self.summonerId && p.player?.summonerId===self.summonerId))
      const p=g.participants?.find(p=>p.participantId===identity?.participantId)
      if(!p)return null
      return {name:names.get(p.championId) || '#'+p.championId,championId:p.championId,
        players:leagueScoreboard(g,p.participantId,names),mode:String(g.queueId || ''),date:g.gameCreation,
        win:p.stats?.win ?? g.teams?.find(t=>t.teamId===p.teamId)?.win==='Win',
        kills:p.stats?.kills ?? 0,deaths:p.stats?.deaths ?? 0,assists:p.stats?.assists ?? 0}
    }).filter(Boolean)
    return {matches,next:start+games.length,hasMore:games.length===10}
  }
  const generation=autoAcceptGeneration
  const get=path=>api('GET',path)
  const post=(path,data)=>api('POST',path,data)

  const phase=await get('/lol-gameflow/v1/gameflow-phase')
  if(phase!=='ChampSelect')pendingPick=null
  if(phase!=='ChampSelect')chatCache={path:'',sent:[]}
  if(action==='lobbyChat' || action==='lobbyChatSend'){
    if(!['Lobby','Matchmaking'].includes(phase))throw Error('Acción no disponible: no hay sala activa')
    if(action==='lobbyChatSend' && (typeof a!=='string' || !a.trim() || a.length>400))
      throw Error('Acción no válida')
    const lobbyRoom=await get(lobby)
    const rooms=await get('/lol-chat/v1/conversations').catch(()=>[])
    const list=Array.isArray(rooms)?rooms:Array.isArray(rooms?.conversations)?rooms.conversations:[]
    const room=lobbyConversation(lobbyRoom,list)
    if(!room)throw Error('Acción no disponible: chat de sala aún no disponible')
    const path='/lol-chat/v1/conversations/'+encodeURIComponent(room.id)+'/messages'
    if(action==='lobbyChatSend')return post(path,{body:a.trim(),type:'chat'})
    const messages=await get(path)
    const listMessages=Array.isArray(messages)?messages:messages?.messages || messages?.data
    const history=Array.isArray(listMessages)?[...listMessages]:[]
    if(room.lastMessage?.body && !history.some(m=>m.id && m.id===room.lastMessage.id))history.push(room.lastMessage)
    const members=Array.isArray(lobbyRoom?.members)?lobbyRoom.members:[]
    const self=lobbyRoom?.localMember || members.find(p=>p.isLocalMember)
    const visible=history.filter(m=>m && typeof m.body==='string' && m.body.trim() &&
      !['system','error','notice'].includes(String(m.type || '').toLowerCase()))
      .sort((a,b)=>String(a.timestamp || '').localeCompare(String(b.timestamp || ''))).slice(-50)
    return {conversationId:room.id,messages:await Promise.all(visible.map(async m=>{
      const member=chatPlayer(m,members)
      const local=!!(member?.isLocalMember || member?.isLocalPlayer || (self && chatPlayer(m,[self])))
      const hidden=member?.nameVisibilityType && !['VISIBLE','UNHIDDEN'].includes(String(member.nameVisibilityType).toUpperCase())
      const key=member && !hidden && (member.puuid || (member.summonerId>0?'id:'+member.summonerId:''))
      let name=member && !hidden && (member.gameName || member.summonerName || (key && draftNames.get(key)))
      if(!name && member && !hidden){
        name=await memberName(get,member)
        if(name && key){if(draftNames.size>=100)draftNames.clear();draftNames.set(key,name)}
      }
      if(!name && !member && !m.fromObfuscatedPuuid && !m.fromObfuscatedSummonerId &&
        (m.fromPuuid || m.fromSummonerId>0)){
        const key=m.fromPuuid || 'id:'+m.fromSummonerId
        name=draftNames.get(key) || await memberName(get,{puuid:m.fromPuuid,summonerId:m.fromSummonerId})
        if(name){if(draftNames.size>=100)draftNames.clear();draftNames.set(key,name)}
      }
      if(!name && !hidden && !m.fromObfuscatedPuuid && !m.fromObfuscatedSummonerId)name=m.fromSummonerName || m.fromName
      return {id:m.id || '',time:m.timestamp || '',self:local,name:name || (local?'Tú':'Jugador'),body:m.body}
    }))}
  }
  if(action==='readyStatus' || action==='autoAccept'){
    // The ready-check endpoint can update before gameflow leaves matchmaking.
    const early=action==='autoAccept' && ['Lobby','Matchmaking'].includes(phase)
    if(phase!=='ReadyCheck' && !early)return {phase,pending:false}
    const checkStatus=async()=>{
      let check
      try{check=await get('/lol-matchmaking/v1/ready-check')}
      catch(error){if(early)return {phase,pending:false};throw error}
      if(!check)return {phase,pending:false}
      const pending=check.state==='InProgress' && (!check.playerResponse || ['None','Pending'].includes(check.playerResponse))
      const readyPhase=pending?'ReadyCheck':phase
      if(action==='autoAccept' && pending){
        await wait()
        if(generation!==autoAcceptGeneration)return {phase:readyPhase,pending:false}
        const currentPhase=await get('/lol-gameflow/v1/gameflow-phase')
        if(!['ReadyCheck','Lobby','Matchmaking'].includes(currentPhase))return {phase:currentPhase,pending:false}
        const current=await get('/lol-matchmaking/v1/ready-check')
        if(generation!==autoAcceptGeneration || current?.state!=='InProgress' ||
          (current.playerResponse && !['None','Pending'].includes(current.playerResponse)))
          return {phase:currentPhase,pending:false,...(current?.playerResponse==='Accepted'?{accepted:true}:{})}
        await post('/lol-matchmaking/v1/ready-check/accept')
        return {phase:readyPhase,pending:false,sent:true}
      }
      return {phase:readyPhase,pending,...(check.playerResponse==='Accepted'?{accepted:true}:{})}
    }
    if(action==='readyStatus')return checkStatus()
    if(!autoAcceptRequest)autoAcceptRequest=checkStatus().finally(()=>{autoAcceptRequest=null})
    return autoAcceptRequest
  }
  let session=null
  if(phase==='ChampSelect'){
    try{session=await get(draft)}catch(error){
      // The client can remove the draft session before the next phase is read.
      if(action==='state'){
        const next=await get('/lol-gameflow/v1/gameflow-phase').catch(()=>null)
        if(['GameStart','InProgress','Reconnect','WaitingForStats'].includes(next))
          return {phase:next,turn:'',actionId:-1}
      }
      throw error
    }
  }
  const sessionReadAt=session ? performance.now() : 0
  const hoverCheck=clearBannedHover(session)
  session=hoverCheck.session
  if(pendingPick && hoverCheck.banned.has(pendingPick.champion))pendingPick=null
  if(['state','widgetDraft'].includes(action))for(const id of hoverCheck.clears){
    const key=String(session?.gameId ?? '')+':'+id
    if(lastHoverClear.key===key && Date.now()-lastHoverClear.at<5000)continue
    lastHoverClear={key,at:Date.now()}
    try{await api('PATCH',draft+'/actions/'+id,{championId:0,completed:false})}catch{}
  }
  if(action==='championFavorites' && session){
    return {favorites:championFavorites(await get('/lol-champ-select/v1/all-grid-champions'))}
  }
  if(action==='catalog' && session){
    const game=await get('/lol-gameflow/v1/session').catch(()=>null)
    const data=await catalog(api,game?.gameData?.queue?.id)
    const [owned,pickable,grid]=await Promise.all([
      get('/lol-champions/v1/owned-champions-minimal').catch(()=>null),
      get('/lol-champ-select/v1/pickable-champion-ids').catch(()=>null),
      get('/lol-champ-select/v1/all-grid-champions').catch(()=>null)])
    data.favorites=championFavorites(grid)
    if(Array.isArray(owned)){
      const ids=new Set(owned.filter(c=>c.ownership?.owned || c.owned).map(c=>c.id))
      const selectable=Array.isArray(pickable)?new Set(pickable):null
      data.champions=data.champions.map(c=>({...c,owned:ids.has(c.id),
        available:selectable?selectable.has(c.id):ids.has(c.id)}))
    }
    return data
  }
  const local=session?.myTeam?.find(p=>p.cellId===session.localPlayerCellId)
  const current=session?.actions.flat().find(x=>x.actorCellId===session.localPlayerCellId && x.isInProgress && !x.completed)
  const actions=session?.actions?.flat() || []
  const nextPick=actions.find(x=>x.actorCellId===session?.localPlayerCellId && x.type==='pick' && !x.completed)
  const banDone=actions.some(x=>x.actorCellId===session?.localPlayerCellId && x.type==='ban' && x.completed)
  const pickDone=actions.some(x=>x.actorCellId===session?.localPlayerCellId && x.type==='pick' && x.completed)
  const intent=!pickDone && (session?.timer?.phase==='PLANNING' || (!current && banDone))
  const pickKey=session ? String(session.gameId ?? '')+':'+session.localPlayerCellId : ''
  if(pendingPick && pendingPick.key!==pickKey)pendingPick=null
  if((action==='state' || action==='widgetDraft') && current?.type==='pick' && pendingPick){
    if(current.championId===pendingPick.champion)pendingPick=null
    else {
      try{
        await api('PATCH',draft+'/actions/'+current.id,{championId:pendingPick.champion,completed:false})
        current.championId=pendingPick.champion
        pendingPick=null
      }catch{} // The client may still be transitioning into the pick turn.
    }
  }
  if(action==='widgetDraft'){
    const snapshot=widgetDraftSnapshot(phase,session)
    if(phase==='Matchmaking'){
      const search=await get('/lol-matchmaking/v1/search').catch(()=>null)
      if(search?.isCurrentlyInQueue!==false && Number.isFinite(search?.timeInQueue) && search.timeInQueue>=0)
        snapshot.queueElapsedMs=search.timeInQueue*1000
    }
    if(['Lobby','Matchmaking'].includes(phase)){
      const room=await get(lobby).catch(()=>null)
      const isSelf=await lobbySelf(get,room)
      snapshot.members=await Promise.all((room?.members || []).map(async p=>{
        const hidden=p.nameVisibilityType && !['VISIBLE','UNHIDDEN'].includes(String(p.nameVisibilityType).toUpperCase())
        const key=p.puuid || (p.summonerId>0?'id:'+p.summonerId:'')
        let name=hidden?'':p.gameName || p.summonerName || (key && draftNames.get(key)) || await memberName(get,p)
        if(!hidden && key && name){
          if(draftNames.size>=100)draftNames.clear()
          draftNames.set(key,name)
        }
        return {
        name:name || (isSelf(p)?'Tú':'Invocador'),
        self:isSelf(p),leader:!!p.isLeader,
        first:p.firstPositionPreference || (isSelf(p)?room?.localMember?.firstPositionPreference:'') || '',
        second:p.secondPositionPreference || (isSelf(p)?room?.localMember?.secondPositionPreference:'') || ''
        }
      }))
    }
    return snapshot
  }
  const locked=local?.championId>0 && (session.actions.flat().some(x=>x.type==='pick' &&
    x.actorCellId===local.cellId && x.completed) || session.timer?.phase==='FINALIZATION' ||
    !session.actions.flat().some(x=>x.type==='pick' && x.actorCellId===local.cellId))
  if(action==='state') {
    const state={phase,turn:intent?'intent':current?.type || '',actionId:intent?-1:current?.id ?? -1}
    if(['None','Lobby'].includes(phase))state.unavailableModes=await unavailableModes(get)
    if(['None','Lobby'].includes(phase))state.invites=await pending(get).catch(()=>[])
    if(['None','Lobby','Matchmaking','ChampSelect'].includes(phase)){
      const search=await get('/lol-matchmaking/v1/search').catch(()=>null)
      if(search){
        if(phase==='Matchmaking' && search.isCurrentlyInQueue!==false &&
          Number.isFinite(search.timeInQueue) && search.timeInQueue>=0)state.queueElapsedMs=search.timeInQueue*1000
        if(phase==='Matchmaking' && search.readyCheck?.state==='InProgress')state.phase='ReadyCheck'
        const errors=Array.isArray(search.errors)?search.errors:[]
        const priority=search.lowPriorityData
        const seconds=x=>Number.isFinite(Number(x))?Math.max(0,Number(x)):0
        const dodge=Math.max(
          /dodge/i.test(priority?.reason || '')?seconds(priority?.penaltyTimeRemaining):0,
          ...errors.filter(e=>/dodge/i.test(e?.errorType || '')).map(e=>seconds(e?.penaltyTimeRemaining)))
        const remaining=Math.max(dodge,...errors.map(e=>seconds(e?.penaltyTimeRemaining)))
        state.penaltySeconds=Math.ceil(remaining)
        state.dodgePenaltySeconds=Math.ceil(dodge)
      }
    }
    if(phase==='ReadyCheck' || state.phase==='ReadyCheck'){
      const ready=await get('/lol-matchmaking/v1/ready-check').catch(()=>null)
      if(ready?.state==='InProgress'){
        state.readyPending=!ready.playerResponse || ['None','Pending'].includes(ready.playerResponse)
        // The client reports elapsed seconds since the ready check began.
        if(Number.isFinite(ready.timer) && ready.timer>=0){
          state.readyTotalMs=10000
          state.readyRemainingMs=Math.max(0,10000-ready.timer*1000)
        }
      }
    }
    if(phase==='Lobby'){
      const room=await get(lobby)
      state.queue=room.gameConfig?.gameMode==='PRACTICETOOL' ? -1 : room.gameConfig?.queueId
      if(room.gameConfig?.showQuickPlaySlotSelection || state.queue===480){
        state.quickPartySize=(room.members||[]).length
        const slots=await get(quickSlots).catch(()=>null)
        if(Array.isArray(slots)){
          const names=await quickChampionNames(get)
          state.quickSlots=slots.map(s=>({...slotView(s),championName:names.get(s.championId)||''}))
        }
      }
      const isSelf=await lobbySelf(get,room)
      const selfEntry=(room.members||[]).find(isSelf)
      const localMember=room.localMember || selfEntry
      if(['open','closed'].includes(room.partyType)){
        state.partyType=room.partyType
        state.canChangePrivacy=localMember?.isLeader===true
      }
      state.first=localMember?.firstPositionPreference || selfEntry?.firstPositionPreference || ''
      state.second=localMember?.secondPositionPreference || selfEntry?.secondPositionPreference || ''
      state.third=localMember?.thirdPositionPreference || ''
      state.priorityRoles=Array.isArray(room.scarcePositions)?room.scarcePositions.filter(p=>roles.slice(0,5).includes(p)):[]
      if([400,420,440].includes(state.queue) && localMember){
        const protectedFill=localMember.autoFillProtectedForPromos || localMember.autoFillProtectedForRemedy ||
          localMember.autoFillProtectedForSoloing || localMember.autoFillProtectedForStreaking
        if(protectedFill || localMember.autoFillEligible===false)state.autofill='protected'
        else if(localMember.autoFillEligible===true)state.autofill='possible'
      }
      state.members=await Promise.all((room.members||[]).map(async p=>({
        name:((p.nameVisibilityType && !['VISIBLE','UNHIDDEN'].includes(String(p.nameVisibilityType).toUpperCase()))
          ? 'Invocador' : await memberName(get,p)) || (isSelf(p)?'Tú':'Invocador'),
        manage:memberAction(room,String(p.puuid || p.summonerId))?String(p.puuid || p.summonerId):undefined,
        profile:!isSelf(p) && p.puuid && (!p.nameVisibilityType ||
          ['VISIBLE','UNHIDDEN'].includes(String(p.nameVisibilityType).toUpperCase()))?p.puuid:undefined,
        icon:p.summonerIconId,leader:!!p.isLeader,self:isSelf(p),
        first:p.firstPositionPreference || (isSelf(p)?localMember?.firstPositionPreference:undefined),
        second:p.secondPositionPreference || (isSelf(p)?localMember?.secondPositionPreference:undefined)
      })))
    }
    if(session) {
      Object.assign(state,draftProgress(session,actions))
      if(session.gameId!==undefined && draftQueue.gameId!==session.gameId){
        const flow=await get('/lol-gameflow/v1/session').catch(()=>null)
        if(flow?.gameData?.queue?.id!==undefined)draftQueue={gameId:session.gameId,id:flow.gameData.queue.id}
      }
      if(draftQueue.gameId===session.gameId && session.gameId!==undefined)state.queue=draftQueue.id
      if(![450,2400].includes(state.queue)){
        const first=firstPick(session)
        if(first)state.firstPick=first
        state.pickOrder=draftPickOrder(session)
      }
      if(state.queue===4310)state.classic=true
      const page=state.classic?null:await equippedPage(get)
      if(page)state.page=page
      state.spells=[local?.spell1Id||0,local?.spell2Id||0]
      state.localCell=session.localPlayerCellId
      state.locked=locked?local.championId:0
      state.skin=local?.selectedSkinId||0
      if(locked && action==='state'){
        const selection=await get(draft+'/my-selection').catch(()=>null)
        if(Number.isSafeInteger(selection?.selectedSkinId) && selection.selectedSkinId>0)
          state.skin=selection.selectedSkinId
        if(!state.skin)state.skin=local.championId*1000
        const key=String(session.gameId ?? '')+':'+local.championId
        if(!draftWardrobe.skins || draftWardrobe.key!==key){
          try{draftWardrobe={key,skins:await wardrobe(get,local.championId)}}catch{}
        }
        const skin=equippedSkin(draftWardrobe.key===key && draftWardrobe.skins || [],state.skin)
        if(skin)state.skinBase=skin.id
        state.canChooseChroma=!!(skin?.available && skin.chromas.length)
      }
      state.hover=intent?(pendingPick?.champion || local?.championPickIntent || 0):current?.championId || 0
      state.enemy=(session.theirTeam||[]).map(({cellId,championId})=>({cellId,championId}))
      state.banTeams=draftBans(session,actions)
      state.team=await Promise.all(session.myTeam.map(p=>draftMember(get,p,actions)))
      if(session.benchEnabled || session.allowSubsetChampionPicks){
        state.aram=true
        state.benchEnabled=!!session.benchEnabled
        state.bench=(session.benchChampions||[]).map(({championId})=>championId).filter(id=>id>0)
        state.benchCooldownMs=benchSwapGame===String(session.gameId)?Math.max(0,3000-(performance.now()-benchSwapTime)):0
        const trades=await get(draft+'/champion-swaps').catch(()=>[])
        state.championTrades=Array.isArray(trades)?trades.map(({id,cellId,state})=>({id,cellId,state})):[]
        if(nextPick){
          state.choices=await subsetChoices(get,session)
          state.choiceActionId=nextPick.id
        }
      }
      for(const field of ['pickOrderSwaps','positionSwaps'])
        state[field]=(session[field]||[]).map(({id,cellId,state})=>({id,cellId,state}))
      if(state.remainingMs!==undefined)state.timerAgeMs=Math.max(0,Math.round(performance.now()-sessionReadAt))
      if(session.gameId!==undefined)state.draftId=String(session.gameId)
    }
    return state
  }
  if(action==='reply' && ['None','Lobby'].includes(phase) && ['accept','decline'].includes(b)){
    const invite=(await pending(get)).find(x=>x.id===a)
    if(invite && (b==='decline'||invite.allowed))return post(inbox+'/'+encodeURIComponent(a)+'/'+b)
  }
  if(action==='lobby' && ['None','Lobby'].includes(phase) && a===-1)
    return post(lobby,{queueId:3140,isCustom:true,customGameLobby:{lobbyName:'DraftLink Practice',lobbyPassword:null,
      configuration:{gameMode:'PRACTICETOOL',gameMutator:'',gameServerRegion:'',mapId:11,
        mutators:{id:1},spectatorPolicy:'AllAllowed',teamSize:5}}})
  if(action==='lobby' && ['None','Lobby'].includes(phase) && [480,400,420,440,4310,2400,450,1700,1750].includes(a))
    return post(lobby,{queueId:a})
  if(phase==='Lobby') {
    if(action==='classicRoles' && (await get(lobby)).gameConfig?.queueId===4310 &&
      Array.isArray(a) && a.length===3 && new Set(a).size===3 && a.every(r=>quickRoles.includes(r)))
      return api('PUT',lobby+'/members/localMember/position-preferences',
        {firstPreference:a[0],secondPreference:a[1],thirdPreference:a[2]})
    if(['quickChampions','quickSlot'].includes(action)){
      const room=await get(lobby)
      if(!room.gameConfig?.showQuickPlaySlotSelection && room.gameConfig?.queueId!==480)
        throw Error('Acción no disponible')
      if(action==='quickChampions'){
        const champs=await get('/lol-champions/v1/owned-champions-minimal')
        return {champions:champs.filter(c=>c.id>0 && c.id<1000 && c.active &&
          (c.ownership?.owned || c.freeToPlay) && !c.disabledQueues?.includes(480))
          .map(({id,name})=>({id,name,available:true})).sort((x,y)=>x.name.localeCompare(y.name))}
      }
      const slots=await get(quickSlots)
      if(b?.field==='championId'){
        const champs=await get('/lol-champions/v1/owned-champions-minimal')
        if(!champs.some(c=>c.id===b.value && c.active && (c.ownership?.owned || c.freeToPlay) &&
          !c.disabledQueues?.includes(480)))throw Error('Acción no disponible')
      }
      const updated=updateQuickSlot(slots,a,b),slot=updated[a]
      if(['championId','positionPreference'].includes(b?.field) && slot.championId>0){
        const path='/champion/'+slot.championId+'/position/'+slot.positionPreference
        const perks=await get('/lol-perks/v1/quick-play-selections'+path)
        if(typeof perks!=='string' || !perks)throw Error('Acción no disponible')
        slot.perks=perks
        if(!slot.spell1 || !slot.spell2){
          const pages=await get('/lol-perks/v1/recommended-pages'+path+'/map/11')
          const spells=pages?.[0]?.summonerSpellIds
          if(!Array.isArray(spells) || spells.length<2)throw Error('Acción no disponible')
          slot.spell1=spells[0];slot.spell2=spells[1]
        }
      }
      return api('PUT',quickSlots,updated)
    }
    if(action==='partyType' && ['open','closed'].includes(a)){
      const room=await get(lobby)
      const local=room.localMember || (room.members||[]).find(p=>p.isLocalPlayer)
      if(local?.isLeader===true && ['open','closed'].includes(room.partyType))
        return api('PUT',lobby+'/partyType',a)
      throw Error('Solo el líder puede cambiar la privacidad de la sala')
    }
    if(['kick','promote'].includes(action) && typeof a==='string'){
      const target=memberAction(await get(lobby),a)
      if(target)return post(target+'/'+action)
    }
    if(action==='leave')return api('DELETE',lobby)
    if(action==='practice' && (await get(lobby)).gameConfig?.gameMode==='PRACTICETOOL')
      return post('/lol-lobby/v1/lobby/custom/start-champ-select')
    if(action==='friends') return friends(api)
    if(action==='invite' && typeof a==='string' && (await friends(api)).friends.some(f=>f.id===a)){
      const id=/^\d+$/.test(a)?Number(a):(await get('/lol-summoner/v2/summoners/puuid/'+encodeURIComponent(a))).summonerId
      if(Number.isSafeInteger(id) && id>0) return post(lobby+'/invitations',[{toSummonerId:id}])
    }
    if(action==='roles' && phase==='Lobby' && roles.includes(a) && roles.includes(b) && a!==b)
      return api('PUT',lobby+'/members/localMember/position-preferences',{firstPreference:a,secondPreference:b})
    if(action==='invite' && Number.isSafeInteger(a) && a>0)
      return post(lobby+'/invitations',[{toSummonerId:a}])
    if(action==='search') return post(lobby+'/matchmaking/search')
  }
  if(phase==='EndOfGame' && ['playAgain','leaveAfterGame'].includes(action))
    return post('/lol-lobby/v2/'+(action==='playAgain'?'play-again':'play-again-decline'))
  if(phase==='Matchmaking' && action==='cancel') return api('DELETE',lobby+'/matchmaking/search')
  if(phase==='ChampSelect' && action==='dodge') return api('DELETE',lobby)
  if(phase==='ReadyCheck' && ['accept','decline'].includes(action)){
    if(b==='notification'){
      const check=await get('/lol-matchmaking/v1/ready-check')
      if(check?.state!=='InProgress'||(check.playerResponse && !['None','Pending'].includes(check.playerResponse)))
        throw Error('Acción caducada')
    }
    return post('/lol-matchmaking/v1/ready-check/'+action)
  }
  if(session) {
    if(action==='pick' && (session.allowSubsetChampionPicks || session.benchEnabled) && nextPick && nextPick.id===b && Number.isInteger(a)){
      const choices=await subsetChoices(get,session)
      if(choices.includes(a))
        return api('PATCH',draft+'/actions/'+b,{championId:a,completed:true})
      throw Error('Acción no disponible: campeón fuera de las opciones')
    }
    if(action==='bench' && session.benchEnabled && Number.isInteger(a) &&
       session.benchChampions?.some(c=>c.championId===a)){
      if(benchSwapGame===String(session.gameId) && performance.now()-benchSwapTime<3000)
        throw Error('Acción no disponible: espera antes de cambiar de campeón')
      const result=await post(draft+'/bench/swap/'+a)
      benchSwapGame=String(session.gameId);benchSwapTime=performance.now()
      return result
    }
    if(action==='trade' && session.benchEnabled && Number.isInteger(a) &&
       ['request','accept','decline'].includes(b) &&
       (await get(draft+'/champion-swaps')).some(t=>t.id===a))
      return post(draft+'/champion-swaps/'+a+'/'+b)
    if(action==='chat' || (action==='chatSend' && typeof a==='string' && a.trim() && a.length<=400)){
      const conversation=await draftChat(get,session)
      if(!conversation)throw Error('Acción no disponible: no hay chat de selección activo')
      const {path,room}=conversation
      if(chatCache.path!==path)chatCache={path,sent:[]}
      if(action==='chatSend'){
        const result=await post(path,{body:a.trim(),type:'chat'})
        chatCache.sent.push({body:a.trim(),time:Date.now()})
        chatCache.sent=chatCache.sent.slice(-30)
        return result
      }
      const messages=await get(path)
      const list=Array.isArray(messages)?messages:messages?.messages || messages?.data || []
      const history=Array.isArray(list)?[...list]:[]
      if(room?.lastMessage?.body && !history.some(m=>m && m.id && m.id===room.lastMessage.id))history.push(room.lastMessage)
      const players=[...(session.myTeam || []),...(session.theirTeam || [])]
      const localPlayer=session.myTeam?.find(p=>p.cellId===session.localPlayerCellId)
      const isLocal=m=>!!localPlayer && chatPlayer(m,[localPlayer])===localPlayer
      chatCache.sent=chatCache.sent.filter(s=>Date.now()-s.time<30000 &&
        !history.some(m=>m && isLocal(m) && m.body===s.body && Date.parse(m.timestamp)>=s.time-5000))
      for(const s of chatCache.sent)history.push({id:'local:'+s.time,self:true,body:s.body,fromName:'Tú',timestamp:new Date(s.time).toISOString()})
      const names=new Map()
      return {conversationId:path,messages:await Promise.all(history.filter(m=>m && !['system','error','notice'].includes(String(m.type || '').toLowerCase()) && typeof m.body==='string' && m.body.trim())
        .sort((a,b)=>String(a.timestamp || '').localeCompare(String(b.timestamp || '')))
        .slice(-30).map(async m=>{
          const player=chatPlayer(m,players)
          if(player && !names.has(player))names.set(player,draftMember(get,player,[]))
          const name=player? (await names.get(player)).name:
            (!m.fromObfuscatedPuuid && !m.fromObfuscatedSummonerId && (m.fromSummonerName || m.fromName)) || 'Jugador'
          return {id:m.id || '',time:m.timestamp || '',self:!!(m.self || isLocal(m)),
            name,body:m.body}
        }))}
    }
    if(locked && action==='skins' && a===local.championId){
      const key=String(session.gameId ?? '')+':'+a
      return {skins:draftWardrobe.key===key && draftWardrobe.skins || await wardrobe(get,a)}
    }
    if(locked && action==='chromaImage' && Number.isSafeInteger(a) &&
      a>=0 && Math.floor(a/1000)===local.championId)
      return api('GET','/lol-game-data/assets/v1/champion-chroma-images/'+local.championId+'/'+a+'.png',undefined,true)
    if(locked && action==='skin' && b===local.championId){
      const key=String(session.gameId ?? '')+':'+b
      const skins=draftWardrobe.key===key && draftWardrobe.skins || await wardrobe(get,b)
      const target=skins.find(s=>s.available && s.id===a)
      if(target)return api('PATCH',draft+'/my-selection',{selectedSkinId:a})
      const selection=await get(draft+'/my-selection').catch(()=>null)
      const selected=selection?.selectedSkinId || local.selectedSkinId || local.championId*1000
      const equipped=equippedSkin(skins,selected)
      if(equipped?.available && equipped.chromas.some(c=>c.id===a && c.available))
        return api('PATCH',draft+'/my-selection',{selectedSkinId:a})
    }
    if(action==='pages') return loadPages(api)
    if(action==='savePage') return savePage(api,a,b)
    if(action==='createPage') return createPage(api,a,b)
    if(intent && action==='hover' && b===-1 && Number.isInteger(a) && a>0){
      if(hoverCheck.banned.has(a))throw Error('Acción no disponible: campeón vetado')
      if(!nextPick){pendingPick={key:pickKey,champion:a};return {ok:true}}
      try{
        const result=await api('PATCH',draft+'/actions/'+nextPick.id,{championId:a,completed:false})
        pendingPick={key:pickKey,champion:a}
        return result
      }catch(error){
        // Some client phases reject a pick action until its turn begins.
        if(!/^League HTTP (400|403|404|409)$/.test(error.message))throw error
        pendingPick={key:pickKey,champion:a}
        return {ok:true}
      }
    }
    if(!intent && ['ban','pick','hover'].includes(action) && current && current.id===b &&
      (action===current.type || (action==='hover' && ['pick','ban'].includes(current.type))) && Number.isInteger(a) && a>0){
      if(hoverCheck.banned.has(a))throw Error('Acción no disponible: campeón vetado')
      if(current.type==='pick')pendingPick=null
      return api('PATCH',draft+'/actions/'+current.id,{championId:a,completed:action!=='hover'})
    }
    if(action==='spell' && local && [0,1].includes(a) && Number.isInteger(b) && b>0){
      const ids=[local.spell1Id,local.spell2Id]
      if(ids[1-a]===b) ids[1-a]=ids[a]
      ids[a]=b
      if(ids.every(x=>Number.isInteger(x)&&x>0) && ids[0]!==ids[1])
        return api('PATCH',draft+'/my-selection',{spell1Id:ids[0],spell2Id:ids[1]})
    }
    if(action==='spells' && [a,b].every(x=>Number.isInteger(x)&&x>0) && a!==b)
      return api('PATCH',draft+'/my-selection',{spell1Id:a,spell2Id:b})
    if(action==='runes' && Number.isInteger(a) && (await get('/lol-perks/v1/pages')).some(p=>p.id===a))
      return api('PUT','/lol-perks/v1/currentpage',a)
    if(['position','order'].includes(action) && ['request','accept','decline'].includes(b)){
      const order=action==='order'
      const swaps=order?session.pickOrderSwaps:session.positionSwaps
      if(swaps?.some(s=>s.id===a && Number.isInteger(a)))
        return post(draft+(order?'/pick-order-swaps/':'/position-swaps/')+a+'/'+b)
    }
  }
  throw Error('Acción no disponible o turno caducado')
}
