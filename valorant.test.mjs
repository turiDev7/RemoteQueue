import test from 'node:test'
import {valorantPickReady} from './valorant.mjs'
import assert from 'node:assert/strict'
import {valorantFriends,executeValorant,ownedSkinOptions,weaponCollection,agentRole,valorantMember,valorantMap,valorantHistoryView,valorantQueueElapsed,valorantPartyConversation,valorantPregameConversation,valorantScoreboard} from './valorant.mjs'

const id='11111111-1111-1111-1111-111111111111'
const partyId='22222222-2222-2222-2222-222222222222'

test('agent picks wait five seconds per match',()=>{
  assert.equal(valorantPickReady('delay-test-1',1000),false)
  assert.equal(valorantPickReady('delay-test-1',5999),false)
  assert.equal(valorantPickReady('delay-test-1',6000),true)
  assert.equal(valorantPickReady('delay-test-2',6000),false)
})

test('party chat matches full MUC names and never selects a different party',()=>{
  const rooms=[{cid:'other@domain',type:'groupchat'},{cid:'room@domain',type:'groupchat'}]
  assert.equal(valorantPartyConversation({MUCName:'room@domain'},rooms),'room@domain')
  assert.equal(valorantPartyConversation({MUCName:'room'},rooms),'room@domain')
  assert.equal(valorantPartyConversation({MUCName:'missing'},rooms),null)
  assert.equal(valorantPartyConversation({},rooms),null)
})

test('agent select chat matches the current pregame room only',()=>{
  const rooms=[{cid:'old-room@domain',type:'groupchat'},{cid:'room@domain',type:'groupchat'},
    {cid:'whisper',type:'chat'}]
  assert.equal(valorantPregameConversation({MUCName:'room@domain'},rooms),'room@domain')
  assert.equal(valorantPregameConversation({MUCName:'room'},rooms),'room@domain')
  assert.equal(valorantPregameConversation({MUCName:'missing'},rooms),null)
  assert.equal(valorantPregameConversation({},[{cid:'current',type:'groupchat'}]),'current')
})

test('agent select chat reads and sends only the current team conversation',async()=>{
  const matchId='33333333-3333-3333-3333-333333333333'
  const calls=[]
  const session=async()=>({id,remote:async(host,path,method,body)=>{
    if(path==='/pregame/v1/players/'+id)return {MatchID:matchId}
    if(path==='/pregame/v1/matches/'+matchId)return {ID:matchId,MUCName:'team@domain',AllyTeam:{Players:[
      {Subject:id},{Subject:partyId,PlayerIdentity:{Incognito:true}}]}}
    if(path==='/name-service/v2/players')return [{Subject:id,GameName:'Luna',TagLine:'EUW'}]
    throw Error('Unexpected request '+path)
  },local:async(path,method='GET',body)=>{
    calls.push({path,method,body})
    if(path==='/chat/v6/conversations/ares-pregame')return {conversations:[
      {cid:'other@domain',type:'groupchat'},{cid:'team@domain',type:'groupchat'}]}
    if(method==='POST')return {}
    if(path==='/chat/v6/messages?cid=team%40domain')return {messages:[
      {cid:'team@domain',type:'groupchat',puuid:id,body:'Hola'},
      {cid:'team@domain',type:'groupchat',puuid:partyId,game_name:'Hidden',body:'Buenas'},
      {cid:'other@domain',type:'groupchat',body:'Other team'},
      {cid:'team@domain',type:'chat',body:'Whisper'}]}
    throw Error('Unexpected request '+path)
  }})
  const result=await executeValorant({action:'valPregameChat'},session)
  assert.deepEqual(result.messages.map(m=>m.name),['Luna#EUW','Jugador'])
  await executeValorant({action:'valPregameChatSend',a:' Hola '},session)
  assert.deepEqual(calls.at(-1),{path:'/chat/v6/messages',method:'POST',
    body:{cid:'team@domain',message:'Hola',type:'groupchat'}})
  await assert.rejects(executeValorant({action:'valPregameChatSend',a:' '},session))
})

test('party chat resolves public names without exposing incognito members',async()=>{
  const session=async()=>({id,remote:async(host,path,method,body)=>{
    if(path==='/parties/v1/players/'+id)return {CurrentPartyID:partyId}
    if(path==='/parties/v1/parties/'+partyId)return {State:'DEFAULT',Members:[
      {Subject:id},{Subject:partyId,PlayerIdentity:{Incognito:true}}]}
    if(path==='/name-service/v2/players'){
      assert.deepEqual(body,[id])
      return [{Subject:id,GameName:'Luna',TagLine:'EUW'}]
    }
    throw Error('Unexpected request')
  },local:async path=>path.includes('ares-parties')?{conversations:[{cid:'room',type:'groupchat'}]}:
    {messages:[{cid:'room',type:'groupchat',puuid:id,body:'Hola'},
      {cid:'room',type:'groupchat',puuid:partyId,game_name:'Secret',body:'Buenas'}]}})
  const messages=(await executeValorant({action:'valPartyChat'},session)).messages
  assert.deepEqual(messages.map(m=>m.name),['Luna#EUW','Jugador'])
})

test('party chat stays available in queue and uses group messages only',async()=>{
  let state='DEFAULT'
  const calls=[]
  const session=async()=>({id,remote:async(host,path)=>{
    if(path==='/parties/v1/players/'+id)return {CurrentPartyID:partyId}
    if(path==='/parties/v1/parties/'+partyId)return {State:state}
    throw Error('Unexpected request')
  },local:async(path,method='GET',body)=>{
    calls.push({path,method,body})
    if(path==='/chat/v6/conversations/ares-parties')return {conversations:[{cid:'party',type:'groupchat'}]}
    if(method==='POST')return {}
    if(path==='/chat/v6/messages?cid=party')return {messages:[
      {cid:'party',type:'groupchat',game_name:'Luna',game_tag:'EUW',body:'Hola'},
      {cid:'other',type:'chat',body:'private'}]}
    throw Error('Unexpected request')
  }})
  assert.deepEqual((await executeValorant({action:'valPartyChat'},session)).messages,
    [{id:'',time:'',self:false,name:'Luna#EUW',body:'Hola'}])
  state='MATCHMAKING'
  await executeValorant({action:'valPartyChatSend',a:' Hola '},session)
  assert.deepEqual(calls.at(-1),{path:'/chat/v6/messages',method:'POST',
    body:{cid:'party',message:'Hola',type:'groupchat'}})
  await assert.rejects(executeValorant({action:'valPartyChatSend',a:' '},session))
  state='MATCHED'
  await assert.rejects(executeValorant({action:'valPartyChat'},session))
})

test('queue elapsed uses the party entry time only during matchmaking',()=>{
  const start='2026-01-01T00:00:00Z'
  assert.equal(valorantQueueElapsed({State:'MATCHMAKING',QueueEntryTime:start},Date.parse(start)+42000),42000)
  assert.equal(valorantQueueElapsed({State:'DEFAULT',QueueEntryTime:start}),undefined)
  assert.equal(valorantQueueElapsed({State:'MATCHMAKING',QueueEntryTime:'invalid'}),undefined)
})

test('profile requests reject hidden or non-party players',async()=>{
  const guest=partyId
  const session=async()=>({id,remote:async(host,path)=>{
    if(path==='/parties/v1/players/'+id)return {CurrentPartyID:'33333333-3333-3333-3333-333333333333'}
    if(path.startsWith('/parties/v1/parties/'))return {Members:[{Subject:guest,PlayerIdentity:{Incognito:true}}]}
    throw Error('Unexpected request')
  }})
  await assert.rejects(executeValorant({action:'valProfileRank',a:guest},session))
})
test('shows available player cards and map metadata without exposing incognito identities',()=>{
  const member=valorantMember({Subject:id,PlayerIdentity:{PlayerCardID:partyId,AccountLevel:123}},{[id]:'Luna#EUW'})
  assert.equal(member.name,'Luna#EUW')
  assert.equal(member.level,123)
  assert.match(member.cardImage,/wideart\.png$/)
  assert.match(member.cardIcon,/smallart\.png$/)
  const hidden=valorantMember({Subject:id,PlayerIdentity:{Incognito:true,PlayerCardID:partyId,AccountLevel:123}},{[id]:'Luna'})
  assert.equal(hidden.name,'')
  assert.equal(hidden.level,0)
  assert.equal(valorantMember({Subject:id,PlayerIdentity:{AccountLevel:123,HideAccountLevel:true}}).level,0)
  assert.equal(hidden.cardImage,'')
  assert.deepEqual(valorantMap([{uuid:partyId,mapUrl:'/Game/Maps/Ascent/Ascent',
    displayName:'Ascent',splash:'image'}],'/game/maps/ascent/ascent'),{name:'Ascent',image:'image'})
  assert.equal(valorantMap([],null),null)
})
test('reports match found for background search without loading the catalog',async()=>{
  const session=async()=>({id,remote:async(host,path)=>{
    if(path.startsWith('/core-game/'))throw Error('Valorant HTTP 404')
    if(path.startsWith('/pregame/'))return {MatchID:partyId}
    throw Error('Unexpected request')
  }})
  assert.deepEqual(await executeValorant({action:'valAlertState'},session),{phase:'select',match:partyId})
})
test('maps agent roles independently of the catalog language',()=>{
  assert.equal(agentRole({uuid:'DBE8757E-9E92-4ED4-B39F-9DFC589691D4',displayName:'Duelista'}),'Duelist')
  assert.equal(agentRole({uuid:'1b47567f-8f7b-444b-aae3-b0c634622d10'}),'Initiator')
  assert.equal(agentRole(null),'')
})
test('reads lobby and joins only the current party queue',async()=>{
  const calls=[]
  const session=async()=>({id,local:async()=>({}),remote:async(host,path,method='GET',body)=>{
    calls.push({host,path,method,body})
    if(path.startsWith('/pregame/'))throw Error('Valorant HTTP 404')
    if(path==='/parties/v1/players/'+id)return {CurrentPartyID:partyId}
    if(path==='/parties/v1/parties/'+partyId)return {ID:partyId,State:'DEFAULT',
      Members:[{Subject:id,IsOwner:true,IsReady:true}],EligibleQueues:['unrated'],
      MatchmakingData:{QueueID:'unrated'}}
    return {}
  }})
  const state=await executeValorant({action:'valState'},session)
  assert.equal(state.phase,'lobby')
  assert.equal(state.owner,true)
  await executeValorant({action:'valQueue'},session)
  assert.equal(calls.at(-1).path,'/parties/v1/parties/'+partyId+'/matchmaking/join')
  assert.equal(calls.at(-1).method,'POST')
  await assert.rejects(executeValorant({action:'valQueueType',a:'unknown'},session))
})
test('shows locked cosmetics and marks owned and equipped variants',()=>{
  const weapons=[{uuid:'item',displayName:'Item',skins:[
    {uuid:'base',displayName:'Item',levels:[{uuid:'baseLevel'}],chromas:[{uuid:'baseColor'}]},
    {uuid:'paid',displayName:'Paid',levels:[{uuid:'paidLevel'}],chromas:[
      {uuid:'defaultColor'},{uuid:'extraColor'},{uuid:'lockedColor'}]},
    {uuid:'locked',displayName:'Locked',levels:[{uuid:'lockedLevel'}],chromas:[{uuid:'other'}]}]}]
  const options=ownedSkinOptions(weapons,[{ItemID:'paidLevel'}],[{ItemID:'extraColor'}],
    {Guns:[{ID:'item',SkinID:'paid',ChromaID:'extraColor'}]})
  assert.deepEqual(options.map(x=>x.chroma),['baseColor','defaultColor','extraColor','lockedColor','other'])
  assert.deepEqual(options.map(x=>x.available),[true,true,true,false,false])
  assert.equal(options[2].equipped,true)
})

test('collection shows the equipped chroma for every weapon',()=>{
  const weapons=[{uuid:'weapon',displayName:'Vandal',shopData:{category:'Rifles'},skins:[
    {uuid:'skin',displayName:'Skin',chromas:[{uuid:'base',displayIcon:'base.png'},
      {uuid:'color',displayName:'Blue',displayIcon:'blue.png'}]}]}]
  assert.deepEqual(weaponCollection(weapons,{Guns:[{ID:'weapon',SkinID:'skin',ChromaID:'color'}]}),
    [{weapon:'weapon',weaponName:'Vandal',category:'Rifles',skin:'skin',chroma:'color',name:'Blue',image:'blue.png'}])
})

test('lists all variants owned first and only equips available skins of the selected weapon',async()=>{
  const {executeValorant:execute}=await import('./valorant.mjs?collection-test')
  const weapon={uuid:partyId,displayName:'Vandal',shopData:{category:'Rifles'},skins:[
    {uuid:'locked',displayName:'Locked',levels:[{uuid:'lockedLevel'}],chromas:[{uuid:'lockedColor'}]},
    {uuid:'base',displayName:'Vandal',levels:[{uuid:'baseLevel'}],chromas:[{uuid:'baseColor'}]},
    {uuid:'owned',displayName:'Owned',levels:[{uuid:'ownedLevel'}],chromas:[{uuid:'ownedColor'},{uuid:'extra'}]}]}
  const loadout={Guns:[{ID:partyId,SkinID:'base',ChromaID:'baseColor'}]}
  const writes=[]
  const session=async()=>({id,remote:async(host,path,method='GET',body)=>{
    if(method==='PUT'){writes.push(body);return {}}
    if(path.includes('/personalization/'))return loadout
    if(path.includes('/store/v1/entitlements/'))return {Entitlements:[{ItemID:'ownedLevel'},{ItemID:'extra'}]}
    throw Error('Unexpected request')
  }})
  const original=globalThis.fetch
  globalThis.fetch=async()=>new Response(JSON.stringify({data:[weapon]}))
  try{
    const overview=await execute({action:'valCollection'},session)
    assert.equal(overview.weapons[0].chroma,'baseColor')
    const {skins}=await execute({action:'valWeaponSkins',a:partyId},session)
    assert.deepEqual(skins.map(s=>s.available),[true,true,true,false])
    assert.equal(skins[0].chroma,'baseColor')
    await assert.rejects(execute({action:'valEquip',a:partyId,b:'lockedColor'},session),/no disponible/)
    assert.equal(writes.length,0)
    await execute({action:'valEquip',a:partyId,b:'extra'},session)
    assert.equal(writes[0].Guns[0].ChromaID,'extra')
    assert.equal((await execute({action:'valCollection'},session)).weapons[0].chroma,'extra')
  }finally{globalThis.fetch=original}
})
test('reports an active match before trying to open a party',async()=>{
  const session=async()=>({id,remote:async(host,path)=>{
    assert.equal(path,'/core-game/v1/players/'+id)
    return {MatchID:partyId}
  }})
  assert.deepEqual(await executeValorant({action:'valState'},session),{phase:'game',match:partyId})
})
test('returns to the lobby after the active match disappears',async()=>{
  const session=async()=>({id,remote:async(host,path)=>{
    if(path.startsWith('/core-game/') || path.startsWith('/pregame/'))throw Error('Valorant HTTP 404')
    if(path==='/parties/v1/players/'+id)return {CurrentPartyID:partyId}
    return {ID:partyId,State:'DEFAULT',EligibleQueues:['unrated']}
  }})
  assert.equal((await executeValorant({action:'valState'},session)).phase,'lobby')
})
test('reads the current loadout version for the collection',async()=>{
  const paths=[]
  const session=async()=>({id,remote:async(host,path)=>{
    paths.push(path)
    if(path.includes('/personalization/v3/'))return {Guns:[]}
    if(path.includes('/store/v1/entitlements/'))return {Entitlements:[]}
    throw Error('Unexpected request')
  }})
  // The catalog is public and independent of the authenticated client.
  const original=globalThis.fetch
  globalThis.fetch=async()=>new Response(JSON.stringify({data:[]}))
  try{
    assert.deepEqual(await executeValorant({action:'valSkins'},session),{skins:[]})
    assert.ok(paths.some(p=>p.includes('/personalization/v3/')))
  }finally{globalThis.fetch=original}
})
test('rejects invalid agent and invite identifiers',async()=>{
  const session=async()=>({id,local:async()=>({}),remote:async()=>{throw Error('Unexpected request')}})
  await assert.rejects(executeValorant({action:'valSelect',a:'../bad'},session),/Agente inválido/)
  await assert.rejects(executeValorant({action:'valInvite',a:'../bad'},session),/Amigo inválido/)
})

test('reads the current competitive tier and rating',async()=>{
  const session=async()=>({id,remote:async(_,path)=>path.includes('competitiveupdates')?
    {Matches:[{TierAfterUpdate:14,RankedRatingAfterUpdate:42}]}:{QueueSkills:{competitive:{CompetitiveTier:14}}}})
  assert.deepEqual(await executeValorant({action:'valRank'},session),{ranks:[{queue:'competitive',tier:'14',division:'',points:42}]})
})

test('history uses the local player and preserves unavailable results',()=>{
  const entry={QueueID:'competitive',GameStartTime:123}
  const details={MatchInfo:{MapID:'/Game/Maps/Ascent/Ascent'},Players:[{Subject:id,CharacterID:partyId,TeamID:'Blue',Stats:{Kills:4,Deaths:2,Assists:1}}],
    Teams:[{TeamID:'Blue',Won:false}]}
  const view=valorantHistoryView(entry,details,[{uuid:partyId,displayName:'Sage'}],
    [{mapUrl:'/Game/Maps/Ascent/Ascent',displayName:'Ascent'}],id)
  assert.equal(view.name,'Sage');assert.equal(view.agentId,partyId);assert.equal(view.map,'Ascent')
  assert.equal(view.mode,'competitive');assert.equal(view.win,false)
  assert.equal(view.players[0].self,true);assert.equal(view.players[0].kills,4)
  assert.equal(view.deaths,2);assert.equal(view.assists,1)
  assert.equal(valorantHistoryView(entry,null,[],[],id).win,null)
})

test('scoreboard preserves hidden names and separates teams',()=>{
  const rows=valorantScoreboard({Players:[
    {Subject:id,CharacterID:partyId,TeamID:'Blue',GameName:'Luna',Stats:{Score:100}},
    {Subject:partyId,CharacterID:partyId,TeamID:'Red',GameName:'Hidden',PlayerIdentity:{Incognito:true}}]},
    [{uuid:partyId,displayName:'Sage'}],id)
  assert.equal(rows[0].name,'Luna');assert.equal(rows[0].ally,true)
  assert.equal(rows[1].name,'Sage');assert.equal(rows[1].ally,false)
  assert.deepEqual(valorantScoreboard(null,[],id),[])
})

test('friends use current presence, preserve scores and sort online first',()=>{
  const friends=[
    {puuid:'old',game_name:'Old',game_tag:'EU',last_online_ts:123},
    {puuid:'live',game_name:'Live',game_tag:'EU'},
    {puuid:'menu',game_name:'Menu',game_tag:'EU'}
  ]
  const detail={sessionLoopState:'INGAME',queueId:'competitive',partyOwnerMatchScoreAllyTeam:11,
    partyOwnerMatchScoreEnemyTeam:12,playerCardId:'11111111-1111-1111-1111-111111111111'}
  const result=valorantFriends(friends,[
    {puuid:'live',product:'valorant',basic:'online',private:Buffer.from(JSON.stringify(detail)).toString('base64')},
    {puuid:'menu',product:'valorant',basic:'online',private:'invalid'},
    {puuid:'old',product:'valorant',basic:'offline'}
  ])
  assert.deepEqual(result.map(f=>f.id),['live','menu','old'])
  assert.equal(result[0].inGame,true)
  assert.equal(result[0].allyScore,11)
  assert.equal(result[0].enemyScore,12)
  assert.match(result[0].cardIcon,/smallart[.]png$/)
  assert.equal(result[1].inGame,false)
  assert.equal(result[2].online,false)
})
