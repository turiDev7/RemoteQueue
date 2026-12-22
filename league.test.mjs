import test from 'node:test'
import assert from 'node:assert/strict'
import {execute,createAutoAccept,championFavorites,updateQuickSlot,equippedPage,wardrobe,widgetDraftSnapshot,draftPickOrder,leagueScoreboard,clearBannedHover} from './league.mjs'

test('a completed ban clears local hover and pending preselection',async()=>{
  const session={gameId:99001,localPlayerCellId:0,timer:{phase:'BAN_PICK'},
    myTeam:[{cellId:0,championPickIntent:103}],theirTeam:[{cellId:5}],
    actions:[[{actorCellId:0,id:1,type:'ban',completed:true}],
      [{actorCellId:0,id:2,type:'pick',championId:103}]]}
  const patches=[]
  const api=async(method,path,body)=>{
    if(method==='PATCH'){patches.push({path,body});return {}}
    if(path.endsWith('phase'))return 'ChampSelect'
    return session
  }
  await execute(api,{action:'hover',a:103,b:-1})
  session.actions.push([{actorCellId:5,id:3,type:'ban',completed:true,championId:103}])
  const state=await execute(api,{action:'widgetDraft'})
  assert.equal(state.hover,0)
  assert.ok(patches.some(p=>p.path.endsWith('/2') && p.body.championId===0 && !p.body.completed))
  await assert.rejects(execute(api,{action:'hover',a:103,b:-1}))
  const locked={...session,myTeam:[{cellId:0,championId:103}],
    actions:[...session.actions,[{actorCellId:0,type:'pick',completed:true,championId:103}]]}
  assert.equal(clearBannedHover(locked).session.myTeam[0].championId,103)
})

test('scoreboard groups participants relative to the selected player',()=>{
  const game={participants:[
    {participantId:1,teamId:100,championId:103,stats:{kills:3,deaths:2,assists:1,totalMinionsKilled:80,neutralMinionsKilled:4}},
    {participantId:2,teamId:200,championId:99,stats:{kills:1}}],
    participantIdentities:[{participantId:1,player:{gameName:'Luna'}}]}
  const rows=leagueScoreboard(game,1,new Map([[103,'Ahri'],[99,'Lux']]))
  assert.equal(rows[0].name,'Luna');assert.equal(rows[0].cs,84);assert.equal(rows[0].self,true)
  assert.equal(rows[1].name,'Lux');assert.equal(rows[1].ally,false);assert.equal(rows[1].cs,null)
  assert.deepEqual(leagueScoreboard(null,1),[])
})

test('draft pick order keeps first pick and marks current, next and simultaneous turns',()=>{
  const first={type:'pick',actorCellId:5,completed:true}
  const current={type:'pick',actorCellId:0,isInProgress:true}
  const next=[{type:'pick',actorCellId:1},{type:'pick',actorCellId:2}]
  const session={myTeam:[0,1,2,3,4].map(cellId=>({cellId})),
    theirTeam:[5,6,7,8,9].map(cellId=>({cellId})),
    actions:[[{type:'ban',actorCellId:0}],[first],[current],next,[{type:'pick',actorCellId:6}]]}
  assert.deepEqual(draftPickOrder(session).map(p=>[p.cellId,p.turn,p.status,p.first]),[
    [5,1,'done',true],[0,2,'current',false],[1,3,'next',false],[2,3,'next',false],[6,4,'upcoming',false]])
  current.completed=true;current.isInProgress=false
  assert.equal(draftPickOrder(session)[2].status,'next')
  assert.equal(draftPickOrder(session)[0].side,'enemy')
  assert.deepEqual(draftPickOrder({...session,benchEnabled:true}),[])
  assert.deepEqual(draftPickOrder({...session,actions:[next]}),[])
  assert.deepEqual(draftPickOrder({...session,actions:[]}),[])
})

test('lobby chat uses only the lobby conversation during lobby and matchmaking',async()=>{
  let phase='Lobby'
  const calls=[]
  const api=async(method,path,body)=>{
    calls.push({method,path,body})
    if(path==='/lol-gameflow/v1/gameflow-phase')return phase
    if(path==='/lol-lobby/v2/lobby')return {multiUserChatId:'party'}
    if(path==='/lol-chat/v1/conversations')return [
      {id:'draft',type:'championSelect'},{id:'party',type:'lobby'}]
    if(path==='/lol-chat/v1/conversations/party/messages')
      return method==='POST'?{}:{messages:[{fromName:'Luna',body:'Hola'},{type:'system',body:'notice'}]}
    throw Error('Unexpected request')
  }
  assert.deepEqual((await execute(api,{action:'lobbyChat'})).messages,[{id:'',time:'',self:false,name:'Luna',body:'Hola'}])
  phase='Matchmaking'
  await execute(api,{action:'lobbyChatSend',a:' Hola '})
  assert.deepEqual(calls.at(-1).body,{body:'Hola',type:'chat'})
  await assert.rejects(execute(api,{action:'lobbyChatSend',a:' '.repeat(2)}))
  phase='ChampSelect'
  await assert.rejects(execute(api,{action:'lobbyChat'}))
})

test('lobby chat follows the active room even when League calls it customGame',async()=>{
  const calls=[]
  const api=async(method,path,body)=>{
    calls.push({method,path,body})
    if(path==='/lol-gameflow/v1/gameflow-phase')return 'Lobby'
    if(path==='/lol-lobby/v2/lobby')return {multiUserChatId:'room@lol-pre-game.eu1.pvp.net'}
    if(path==='/lol-chat/v1/conversations')return {conversations:[
      {id:'friend@eu1.pvp.net',type:'chat'},
      {id:'room@lol-pre-game.eu1.pvp.net',type:'customGame'}]}
    if(path.includes('/room%40lol-pre-game.eu1.pvp.net/messages'))return method==='POST'?{}:[]
    throw Error('Unexpected request')
  }
  assert.equal((await execute(api,{action:'lobbyChat'})).conversationId,'room@lol-pre-game.eu1.pvp.net')
  await execute(api,{action:'lobbyChatSend',a:'Hola'})
  assert.equal(calls.at(-1).method,'POST')
})

test('widget draft reports visible picks, bans and the local turn',()=>{
  const session={localPlayerCellId:0,timer:{phase:'BAN_PICK'},
    positionSwaps:[{id:101,cellId:1,state:'RECEIVED',extra:'ignored'}],
    pickOrderSwaps:[{id:201,cellId:1,state:'AVAILABLE'}],
    myTeam:[{cellId:0,championId:0,assignedPosition:'MIDDLE'},{cellId:1,championId:64,assignedPosition:'JUNGLE'}],
    theirTeam:[{cellId:5,championId:103,assignedPosition:'TOP'}],
    actions:[[{actorCellId:1,type:'ban',completed:true,championId:30},
      {actorCellId:5,type:'ban',completed:true,championId:22}],
      [{actorCellId:0,type:'pick',id:7,isInProgress:true,championId:99}]]}
  const data=widgetDraftSnapshot('ChampSelect',session)
  assert.equal(data.turn,'pick');assert.equal(data.actionId,7);assert.equal(data.hover,99)
  assert.equal(data.team[0].championId,99);assert.equal(data.enemy[0].championId,103)
  assert.equal(data.localCell,0);assert.equal(data.team[0].assignedPosition,'MIDDLE')
  assert.equal(data.team[1].assignedPosition,'JUNGLE');assert.equal(data.enemy[0].assignedPosition,'TOP')
  assert.deepEqual(data.positionSwaps,[{id:101,cellId:1,state:'RECEIVED'}])
  assert.deepEqual(data.pickOrderSwaps,[{id:201,cellId:1,state:'AVAILABLE'}])
  assert.equal(data.banTeams.ally[0].championId,30);assert.equal(data.banTeams.enemy[0].championId,22)
  assert.equal(data.locked,undefined)
  session.myTeam[0].championId=99
  session.actions[1][0].completed=true
  assert.equal(widgetDraftSnapshot('ChampSelect',session).locked,99)
  assert.deepEqual(widgetDraftSnapshot('Lobby',null),{phase:'Lobby'})
})

test('wardrobe loads owned and locked chromas from inventory when the carousel omits them',async()=>{
  const root='/lol-champions/v1/inventories/123/champions/164'
  const get=async path=>{
    if(path.endsWith('skin-carousel-skins'))return [{id:164002,championId:164,name:'Skin',chromas:[]}]
    if(path.endsWith('pickable-skin-ids'))return [164002,164003]
    if(path.endsWith('current-summoner'))return {summonerId:123}
    if(path===root+'/skins')return [{id:164002,ownership:{owned:true}}]
    if(path===root+'/skins/164002/chromas')return [
      {id:164003,name:'Blue',ownership:{owned:true}},
      {id:164004,name:'Red',ownership:{owned:false}}]
    throw Error('Unexpected request')
  }
  const [skin]=await wardrobe(get,164)
  assert.equal(skin.available,true)
  assert.deepEqual(skin.chromas.map(c=>[c.id,c.available]),[[164003,true],[164004,false]])
})

test('lobby profiles require a visible current member',async()=>{
  const calls=[]
  const api=async(method,path)=>{
    calls.push(path)
    if(path==='/lol-lobby/v2/lobby')return {members:[{puuid:'guest',nameVisibilityType:'VISIBLE'},
      {puuid:'hidden',nameVisibilityType:'HIDDEN'}]}
    if(path.endsWith('/ranked-stats/guest'))return {queueMap:{RANKED_SOLO_5x5:{tier:'MASTER',division:'NA',leaguePoints:258}}}
    throw Error('Unexpected request')
  }
  const result=await execute(api,{action:'profileRank',a:'guest'})
  assert.equal(result.ranks[0].points,258)
  await assert.rejects(execute(api,{action:'profileRank',a:'hidden'}))
  await assert.rejects(execute(api,{action:'profileHistory',a:'stranger',b:0}))
  assert.equal(calls.filter(p=>p.includes('ranked-stats')).length,1)
})

test('equipped rune page uses the current page name, including system pages',async()=>{
  assert.deepEqual(await equippedPage(async()=>({id:0,name:'Recomendada'})),{id:0,name:'Recomendada'})
  assert.deepEqual(await equippedPage(async path=>path.endsWith('currentpage')?{id:7,name:''}:
    [{id:6,name:'Otra'},{id:7,name:'Mi página'}]),{id:7,name:'Mi página'})
  assert.deepEqual(await equippedPage(async path=>path.endsWith('currentpage')?null:
    [{id:4,name:'Activa',isActive:true}]),{id:4,name:'Activa'})
  assert.equal(await equippedPage(async()=>{throw Error('offline')}),null)
})

test('Swiftplay edits slots independently and keeps distinct spells and positions',()=>{
  const slots=[{championId:22,positionPreference:'BOTTOM',spell1:4,spell2:21},
    {championId:64,positionPreference:'JUNGLE',spell1:11,spell2:4}]
  const changed=updateQuickSlot(slots,0,{field:'championId',value:103})
  assert.equal(changed[0].skinId,103000)
  assert.equal(slots[0].championId,22)
  assert.throws(()=>updateQuickSlot(slots,0,{field:'positionPreference',value:'JUNGLE'}))
  assert.deepEqual(updateQuickSlot(slots,0,{field:'spell1',value:21})[0],
    {...slots[0],spell1:21,spell2:4})
})

test('Swiftplay initializes empty slots with client recommendations',async()=>{
  const calls=[]
  const api=async(method,path,body)=>{
    calls.push({method,path,body})
    if(path.endsWith('gameflow-phase'))return 'Lobby'
    if(path==='/lol-lobby/v2/lobby')return {gameConfig:{queueId:480}}
    if(path.endsWith('player-slots') && method==='GET')return [
      {championId:0,positionPreference:'BOTTOM',spell1:0,spell2:0},
      {championId:0,positionPreference:'MIDDLE',spell1:0,spell2:0}]
    if(path.endsWith('owned-champions-minimal'))return [{id:22,active:true,freeToPlay:true}]
    if(path.includes('quick-play-selections'))return '{"perkIds":[1]}'
    if(path.includes('recommended-pages'))return [{summonerSpellIds:[4,21]}]
  }
  await execute(api,{action:'quickSlot',a:0,b:{field:'championId',value:22}})
  const put=calls.at(-1)
  assert.equal(put.method,'PUT')
  assert.equal(put.body[0].perks,'{"perkIds":[1]}')
  assert.equal(put.body[0].spell2,21)
  assert.equal(put.body[1].championId,0)
})

test('Classic uses three distinct position preferences',async()=>{
  let written
  const api=async(method,path,body)=>{
    if(path.endsWith('gameflow-phase'))return 'Lobby'
    if(method==='GET')return {gameConfig:{queueId:4310}}
    written=body
  }
  await execute(api,{action:'classicRoles',a:['TOP','MIDDLE','JUNGLE']})
  assert.deepEqual(written,{firstPreference:'TOP',secondPreference:'MIDDLE',thirdPreference:'JUNGLE'})
  await assert.rejects(execute(api,{action:'classicRoles',a:['TOP','TOP','JUNGLE']}))
})

test('mode availability follows the client for Swiftplay and Classic',async()=>{
  const state=await execute(async(_,path)=>{
    if(path.endsWith('gameflow-phase'))return 'None'
    if(path.endsWith('/queues'))return [
      {id:480,isEnabled:true,isVisible:true,queueAvailability:'Available'},
      {id:4310,isEnabled:false,isVisible:true,queueAvailability:'Unavailable'}]
  },{action:'state'})
  assert.deepEqual(state.unavailableModes,[4310])
})

test('ARAM bench swaps respect cooldown and champion trades use the client endpoint',async()=>{
  const calls=[]
  const api=async(method,path)=>{
    if(path.endsWith('gameflow-phase'))return 'ChampSelect'
    if(path.endsWith('/session'))return {gameId:987654,localPlayerCellId:0,
      myTeam:[],actions:[],benchEnabled:true,benchChampions:[{championId:22}]}
    if(path.endsWith('/champion-swaps'))return [{id:9,cellId:1,state:'AVAILABLE'}]
    if(method==='POST'){calls.push(path);return {ok:true}}
    throw Error('Unexpected request '+path)
  }
  await execute(api,{action:'bench',a:22})
  await assert.rejects(execute(api,{action:'bench',a:22}),/espera/)
  await execute(api,{action:'trade',a:9,b:'request'})
  assert.deepEqual(calls,['/lol-champ-select/v1/session/bench/swap/22',
    '/lol-champ-select/v1/session/champion-swaps/9/request'])
})

test('ARAM initial picks are restricted to the client offering',async()=>{
  const api=async(method,path,body)=>{
    if(path.endsWith('gameflow-phase'))return 'ChampSelect'
    if(path.endsWith('/session'))return {localPlayerCellId:0,myTeam:[{cellId:0}],
      actions:[[{id:2,actorCellId:0,type:'pick',isInProgress:true}]],allowSubsetChampionPicks:true}
    if(path.endsWith('/pickable-champion-ids'))return [22,30]
    if(method==='PATCH')return {path,body}
    throw Error('Unexpected request '+path)
  }
  assert.deepEqual(await execute(api,{action:'pick',a:22,b:2}),{
    path:'/lol-champ-select/v1/session/actions/2',body:{championId:22,completed:true}})
  await assert.rejects(execute(api,{action:'pick',a:64,b:2}))
})

test('Mayhem shows and validates the offered cards separately from the bench',async()=>{
  const session={gameId:99881,localPlayerCellId:0,myTeam:[{cellId:0,championId:64}],
    actions:[[{id:7,actorCellId:0,type:'pick',isInProgress:true}]],
    benchEnabled:true,allowSubsetChampionPicks:false,benchChampions:[{championId:22}]}
  const api=async(method,path,body)=>{
    if(path.endsWith('gameflow-phase'))return 'ChampSelect'
    if(path==='/lol-champ-select/v1/session')return session
    if(path.endsWith('/subset-champion-list'))return [30,103,30]
    if(path==='/lol-gameflow/v1/session')return {gameData:{queue:{id:2400}}}
    if(method==='PATCH')return {path,body}
    return null
  }
  const state=await execute(api,{action:'state'})
  assert.deepEqual(state.choices,[30,103])
  assert.deepEqual(state.bench,[22])
  assert.equal(state.choiceActionId,7)
  assert.deepEqual(await execute(api,{action:'pick',a:103,b:7}),{
    path:'/lol-champ-select/v1/session/actions/7',body:{championId:103,completed:true}})
  await assert.rejects(execute(api,{action:'pick',a:22,b:7}),/fuera de las opciones/)
  session.actions[0][0].completed=true
  assert.equal((await execute(api,{action:'state'})).choices,undefined)
})

test('reads per-position favorites from the champion grid without using champion archetypes',async()=>{
  const grid=[{id:30,positionsFavorited:['bottom','jungle','bottom']},
    {id:22,positionsFavorited:['support']},{id:1,roles:['mage']},{id:-1,positionsFavorited:['top']}]
  const expected={30:['BOTTOM','JUNGLE'],22:['UTILITY']}
  assert.deepEqual(championFavorites(grid),expected)
  const api=async(method,path)=>{
    if(path.endsWith('gameflow-phase'))return 'ChampSelect'
    if(path.endsWith('/session'))return {}
    if(path.endsWith('/all-grid-champions'))return grid
    throw Error('Unexpected request '+path)
  }
  assert.deepEqual(await execute(api,{action:'championFavorites'}),{favorites:expected})
  assert.deepEqual(championFavorites(null),{})
})

test('uses each player-selected position for any champion',()=>{
  assert.deepEqual(championFavorites([
    {id:99,positionsFavorited:['bottom','middle']},
    {id:64,positionsFavorited:['bottom','utility']},
    {id:30,positionsFavorited:[]}
  ]),{64:['BOTTOM','UTILITY'],99:['BOTTOM','MIDDLE']})
})

test('accept a ready check before gameflow changes and retry transient client failures',async()=>{
  let posts=0,scheduled
  const api=async(method,path)=>{
    if(path.endsWith('gameflow-phase'))return 'Matchmaking'
    if(method==='GET')return {state:'InProgress',playerResponse:'Pending'}
    if(++posts===1)throw Error('League HTTP 503')
    return null
  }
  const monitor=createAutoAccept(api,{wait:async()=>{},schedule:cb=>{scheduled=cb;return 1},cancel:()=>{scheduled=null}})
  monitor.setEnabled(true)
  await new Promise(resolve=>setImmediate(resolve))
  assert.equal(posts,1)
  await scheduled()
  assert.equal(posts,2)
  monitor.setEnabled(false)
})

test('PC auto-accept retries blocked requests until the client confirms, and stops when disabled',async()=>{
  let response='None',posts=0,fail=true,scheduled=null
  const api=async(method,path)=>{
    if(path.endsWith('gameflow-phase'))return 'ReadyCheck'
    if(method==='GET')return {state:'InProgress',playerResponse:response}
    posts++
    if(fail)throw Error('League HTTP 503')
    response='Accepted'
    return null
  }
  const monitor=createAutoAccept(api,{
    wait:async()=>{},
    schedule:callback=>{scheduled=callback;return 1},
    cancel:()=>{scheduled=null}
  })
  monitor.setEnabled(true)
  await new Promise(resolve=>setImmediate(resolve))
  assert.equal(posts,1)
  assert.ok(scheduled)
  fail=false
  await scheduled()
  assert.equal(posts,2)
  await scheduled()
  assert.equal(posts,2)
  monitor.setEnabled(false)
  assert.equal(scheduled,null)
})
test('group completed bans by team and actor cell, and report active penalties',async()=>{
  const session={localPlayerCellId:5,myTeam:[{cellId:5,gameName:'Luna'},{cellId:6}],
    theirTeam:[{cellId:0},{cellId:1}],actions:[[
      {type:'ban',completed:true,actorCellId:1,championId:22},
      {type:'ban',completed:true,actorCellId:6,championId:64},
      {type:'ban',completed:true,actorCellId:5,championId:10},
      {type:'ban',completed:false,actorCellId:0,championId:99},
      {type:'ban',completed:true,actorCellId:99,championId:88}]]}
  const api=async(_,path)=>{
    if(path.endsWith('gameflow-phase'))return 'ChampSelect'
    if(path.endsWith('/session'))return session
    if(path.endsWith('/search'))return {errors:[{penaltyTimeRemaining:360}]}
    return null
  }
  const state=await execute(api,{action:'state'})
  assert.deepEqual(state.banTeams,{ally:[{cellId:5,championId:10},{cellId:6,championId:64}],
    enemy:[{cellId:1,championId:22}]})
  assert.equal(state.penaltySeconds,360)
  session.bans={myTeamBans:[10,64,30,-1],theirTeamBans:[22,99]}
  const updated=await execute(api,{action:'state'})
  assert.deepEqual(updated.banTeams,{ally:[{cellId:5,championId:10},{cellId:6,championId:64},{championId:30}],
    enemy:[{cellId:1,championId:22},{championId:99}]})
})
test('dodge only leaves during champion select',async()=>{
  assert.deepEqual(await execute(fake('ChampSelect'),{action:'dodge'}),
    {method:'DELETE',path:'/lol-lobby/v2/lobby',body:undefined})
  await assert.rejects(execute(fake('InProgress'),{action:'dodge'}))
})
test('reports dodge waits from search errors and priority data',async()=>{
  const api=async(_,path)=>{
    if(path.endsWith('gameflow-phase'))return 'None'
    if(path.endsWith('/search'))return {errors:[{errorType:'QUEUE_DODGE',penaltyTimeRemaining:29.2}],
      lowPriorityData:{reason:'LeaverBusted',penaltyTimeRemaining:90}}
    return []
  }
  const state=await execute(api,{action:'state'})
  assert.equal(state.penaltySeconds,30)
  assert.equal(state.dodgePenaltySeconds,30)
  const priority=async(_,path)=>path.endsWith('gameflow-phase')?'None':
    path.endsWith('/search')?{errors:[],lowPriorityData:{reason:'QueueDodge',penaltyTimeRemaining:360}}:[]
  assert.equal((await execute(priority,{action:'state'})).dodgePenaltySeconds,360)
})
function fake(phase){
  return async(method,path,body)=>{
    if(method!=='GET') return {method,path,body}
    if(path.endsWith('phase')) return phase
    return {localPlayerCellId:2,actions:[[1,2].map(id=>({id,actorCellId:id,type:'pick',isInProgress:true}))]}
  }
}
test('only lock the local turn',async()=>{
  const api=fake('ChampSelect')
  const pick={action:'pick',a:22,b:2}
  assert.deepEqual(await execute(api,pick),{method:'PATCH',path:'/lol-champ-select/v1/session/actions/2',body:{championId:22,completed:true}})
  await assert.rejects(execute(api,{...pick,b:1}))
  await assert.rejects(execute(api,{...pick,action:'ban'}))
})
test('reject invalid lobby and ready check commands',async()=>{
  await assert.rejects(execute(fake('Lobby'),{action:'accept'}))
  await assert.rejects(execute(fake('Lobby'),{action:'roles',a:'TOP',b:'TOP'}))
  assert.equal((await execute(fake('ReadyCheck'),{action:'accept'})).method,'POST')
})

test('read lobby privacy and allow only the leader to change it',async()=>{
  const room={partyType:'closed',localMember:{isLeader:true,firstPositionPreference:'BOTTOM',
    secondPositionPreference:'MIDDLE'},members:[]}
  const api=async(method,path,body)=>{
    if(method==='PUT')return {method,path,body}
    if(path.endsWith('gameflow-phase'))return 'Lobby'
    if(path==='/lol-lobby/v2/lobby')return room
    return []
  }
  const state=await execute(api,{action:'state'})
  assert.equal(state.partyType,'closed')
  assert.equal(state.canChangePrivacy,true)
  assert.equal(state.first,'BOTTOM')
  assert.equal(state.second,'MIDDLE')
  assert.deepEqual(await execute(api,{action:'partyType',a:'open'}),
    {method:'PUT',path:'/lol-lobby/v2/lobby/partyType',body:'open'})
  room.localMember.isLeader=false
  await assert.rejects(execute(api,{action:'partyType',a:'open'}))
  await assert.rejects(execute(api,{action:'partyType',a:'public'}))
})
test('report phase and only offer unanswered ready checks to the monitor',async()=>{
  const calls=[]
  const api=(phase,response='None')=>async(method,path)=>{
    calls.push(path)
    if(path.endsWith('gameflow-phase'))return phase
    if(path.endsWith('ready-check'))return {state:'InProgress',playerResponse:response}
    throw Error('Unexpected request')
  }
  assert.deepEqual(await execute(api('ChampSelect'),{action:'readyStatus'}),{phase:'ChampSelect',pending:false})
  assert.equal(calls.length,1)
  assert.deepEqual(await execute(api('ReadyCheck'),{action:'readyStatus'}),{phase:'ReadyCheck',pending:true})
  assert.deepEqual(await execute(api('ReadyCheck','Accepted'),{action:'readyStatus'}),{phase:'ReadyCheck',pending:false,accepted:true})
  await assert.rejects(execute(api('ReadyCheck','Accepted'),{action:'accept',b:'notification'}))
  for(const action of ['accept','decline']){
    const requests=[]
    const pending=async(method,path)=>{
      requests.push([method,path])
      if(path.endsWith('gameflow-phase'))return 'ReadyCheck'
      if(method==='GET')return {state:'InProgress',playerResponse:'Pending'}
      return null
    }
    await execute(pending,{action,b:'notification'})
    assert.deepEqual(requests.at(-1),['POST','/lol-matchmaking/v1/ready-check/'+action])
  }
})
test('auto-accepts a pending ready check once across concurrent requests and retries failures',async()=>{
  let response='None',fail=true,posts=0
  const api=async(method,path)=>{
    if(path.endsWith('gameflow-phase'))return 'ReadyCheck'
    if(method==='GET')return {state:'InProgress',playerResponse:response}
    posts++
    if(fail)throw Error('League HTTP 500')
    await new Promise(resolve=>setTimeout(resolve,10))
    response='Accepted'
    return null
  }
  const options={wait:async()=>{}}
  await assert.rejects(execute(api,{action:'autoAccept'},options))
  fail=false
  const results=await Promise.all([execute(api,{action:'autoAccept'},options),execute(api,{action:'autoAccept'},options)])
  assert.ok(results.every(r=>r.sent))
  assert.equal(posts,2)
  assert.equal((await execute(api,{action:'autoAccept'})).accepted,true)
  assert.equal(posts,2)
  assert.deepEqual(await execute(async()=> 'Lobby',{action:'autoAccept'}),{phase:'Lobby',pending:false})
})

test('auto-accept waits and rechecks the ready check before sending',async()=>{
  let release,started,check={state:'InProgress',playerResponse:'Pending'},posts=0
  const waiting=new Promise(resolve=>{started=resolve})
  const wait=()=>new Promise(resolve=>{release=resolve;started()})
  const api=async(method,path)=>{
    if(path.endsWith('gameflow-phase'))return 'ReadyCheck'
    if(method==='GET')return check
    posts++
  }
  const result=execute(api,{action:'autoAccept'},{wait})
  await waiting
  assert.equal(posts,0)
  check={state:'InProgress',playerResponse:'Accepted'}
  release()
  assert.equal((await result).accepted,true)
  assert.equal(posts,0)
})

test('disabling auto-accept cancels a pending delay',async()=>{
  let release,started,posts=0
  const waiting=new Promise(resolve=>{started=resolve})
  const monitor=createAutoAccept(async(method,path)=>{
    if(path.endsWith('gameflow-phase'))return 'ReadyCheck'
    if(method==='GET')return {state:'InProgress',playerResponse:'Pending'}
    posts++
  },{wait:()=>new Promise(resolve=>{release=resolve;started()})})
  monitor.setEnabled(true)
  await waiting
  monitor.setEnabled(false)
  release()
  await new Promise(resolve=>setImmediate(resolve))
  assert.equal(posts,0)
})

test('only expose display fields for lobby members',async()=>{
  const state=await execute(async(_,path)=>path.endsWith('phase')?'Lobby':{
    gameConfig:{queueId:420},members:[{summonerName:'Luna',puuid:'private',firstPositionPreference:'TOP'}]
  },{action:'state'})
  assert.equal(state.queue,420)
  assert.equal(state.members[0].name,'Luna')
  assert.equal(state.members[0].first,'TOP')
  assert.ok(!('puuid' in state.members[0]))
})

test('widget roster includes local and preferred roles in lobby and matchmaking',async()=>{
  for(const phase of ['Lobby','Matchmaking']){
    const state=await execute(async(_,path)=>path.endsWith('gameflow-phase')?phase:{
      members:[
        {gameName:'Local',isLocalPlayer:true,firstPositionPreference:'MIDDLE',secondPositionPreference:'TOP'},
        {gameName:'Ally',firstPositionPreference:'JUNGLE'},
        {gameName:'Hidden',nameVisibilityType:'HIDDEN',firstPositionPreference:'UTILITY'}
      ]
    },{action:'widgetDraft'})
    assert.equal(state.members[0].self,true)
    assert.equal(state.members[0].first,'MIDDLE')
    assert.equal(state.members[0].second,'TOP')
    assert.equal(state.members[1].self,false)
    assert.notEqual(state.members[2].name,'Hidden')
  }
})

test('changes distinct lobby positions before matchmaking only',async()=>{
  const calls=[]
  const api=async(method,path,body)=>{
    if(path.endsWith('gameflow-phase'))return 'Lobby'
    calls.push({method,path,body});return {}
  }
  await execute(api,{action:'roles',a:'MIDDLE',b:'UTILITY'})
  assert.deepEqual(calls[0],{method:'PUT',path:'/lol-lobby/v2/lobby/members/localMember/position-preferences',
    body:{firstPreference:'MIDDLE',secondPreference:'UTILITY'}})
  await assert.rejects(execute(api,{action:'roles',a:'TOP',b:'TOP'}))
  await assert.rejects(execute(async()=> 'Matchmaking',{action:'roles',a:'TOP',b:'JUNGLE'}))
})

test('identifies the local lobby player by ID when the client omits the local flag',async()=>{
  const room={localMember:{summonerId:42,firstPositionPreference:'MIDDLE',secondPositionPreference:'UTILITY'},members:[
    {summonerId:9,summonerName:'Ally',firstPositionPreference:'TOP'},
    {summonerId:42,summonerName:'Local'}
  ]}
  for(const action of ['widgetDraft','state']){
    const state=await execute(async(_,path)=>path.endsWith('gameflow-phase')?'Lobby':room,{action})
    assert.equal(state.members[0].self,false)
    assert.equal(state.members[1].self,true)
    assert.equal(state.members[1].second,'UTILITY')
  }
})
test('expose the local position preferences for lobby controls',async()=>{
  const state=await execute(async(_,path)=>path.endsWith('phase')?'Lobby':{
    gameConfig:{queueId:420},localMember:{firstPositionPreference:'MIDDLE',secondPositionPreference:'TOP'},
    members:[{firstPositionPreference:'JUNGLE'}]
  },{action:'state'})
  assert.equal(state.first,'MIDDLE')
  assert.equal(state.second,'TOP')
})

test('expose priority positions and local autofill protection for role queues',async()=>{
  const room={gameConfig:{queueId:420},scarcePositions:['JUNGLE','UTILITY','INVALID'],
    localMember:{autoFillEligible:true},members:[]}
  const api=async(_,path)=>path.endsWith('phase')?'Lobby':path.endsWith('received-invitations')?[]:room
  let state=await execute(api,{action:'state'})
  assert.deepEqual(state.priorityRoles,['JUNGLE','UTILITY'])
  assert.equal(state.autofill,'possible')
  room.localMember.autoFillProtectedForStreaking=true
  state=await execute(api,{action:'state'})
  assert.equal(state.autofill,'protected')
  room.localMember={autoFillEligible:false}
  assert.equal((await execute(api,{action:'state'})).autofill,'protected')
  room.gameConfig.queueId=450
  assert.equal((await execute(api,{action:'state'})).autofill,undefined)
  room.gameConfig.queueId=420
  room.localMember={}
  assert.equal((await execute(api,{action:'state'})).autofill,undefined)
})
test('uses the client queue time when attaching during matchmaking',async()=>{
  const search={isCurrentlyInQueue:true,timeInQueue:125.5}
  const api=async(_,path)=>path.endsWith('gameflow-phase')?'Matchmaking':path.endsWith('/search')?search:null
  assert.equal((await execute(api,{action:'state'})).queueElapsedMs,125500)
  search.isCurrentlyInQueue=false
  assert.equal((await execute(api,{action:'state'})).queueElapsedMs,undefined)
})

test('converts elapsed ready-check seconds into a remaining countdown',async()=>{
  const ready={state:'InProgress',playerResponse:'None',timer:3.25}
  let phase='ReadyCheck'
  const api=async(_,path)=>path.endsWith('gameflow-phase')?phase:
    path.endsWith('ready-check')?ready:path.endsWith('/search')?{readyCheck:ready}:null
  let state=await execute(api,{action:'state'})
  assert.equal(state.readyRemainingMs,6750)
  assert.equal(state.readyTotalMs,10000)
  assert.equal(state.readyPending,true)
  phase='Matchmaking';ready.playerResponse='Accepted';ready.timer=12
  state=await execute(api,{action:'state'})
  assert.equal(state.phase,'ReadyCheck')
  assert.equal(state.readyRemainingMs,0)
  assert.equal(state.readyPending,false)
})

test('expose draft countdown and active action order without inventing infinite timers',async()=>{
  const session={timer:{phase:'PLANNING',adjustedTimeLeftInPhase:12500,totalTimeInPhase:30000},localPlayerCellId:0,
    myTeam:[{cellId:0}],actions:[[{type:'ban',actorCellId:0}],
      [{type:'pick',actorCellId:1,completed:true}],
      [{type:'pick',actorCellId:0,isInProgress:true},{type:'pick',actorCellId:2,isInProgress:true}]]}
  const api=async(_,path)=>path.endsWith('phase')?'ChampSelect':
    path.endsWith('session')?session:null
  let state=await execute(api,{action:'state'})
  assert.equal(state.draftStage,'planning')
  assert.equal(state.remainingMs,12500)
  assert.equal(state.totalMs,30000)
  assert.deepEqual(state.activeActions,[{cellId:0,type:'pick',order:2},{cellId:2,type:'pick',order:2}])
  session.timer={phase:'BAN_PICK',timeLeftInPhase:-10}
  state=await execute(api,{action:'state'})
  assert.equal(state.draftStage,'pick')
  assert.equal(state.remainingMs,0)
  session.timer={phase:'FINALIZATION',isInfinite:true,timeLeftInPhase:5000}
  session.actions=[]
  state=await execute(api,{action:'state'})
  assert.equal(state.draftStage,'finalization')
  assert.equal(state.remainingMs,undefined)
})
test('preserve both simultaneous enemy picks for the countdown indicators',async()=>{
  const session={timer:{phase:'BAN_PICK',timeLeftInPhase:7000,totalTimeInPhase:30000},
    localPlayerCellId:0,myTeam:[{cellId:0}],theirTeam:[{cellId:5},{cellId:6}],
    actions:[[{type:'pick',actorCellId:0,completed:true}],
      [{type:'pick',actorCellId:5,isInProgress:true},{type:'pick',actorCellId:6,isInProgress:true}]]}
  const api=async(_,path)=>path.endsWith('phase')?'ChampSelect':path.endsWith('session')?session:null
  const state=await execute(api,{action:'state'})
  assert.equal(state.remainingMs,7000)
  assert.equal(state.totalMs,30000)
  assert.deepEqual(state.activeActions,[{cellId:5,type:'pick',order:2},{cellId:6,type:'pick',order:2}])
})

test('reports the first pick from the original pick order throughout the draft',async()=>{
  const session={timer:{phase:'PLANNING'},localPlayerCellId:0,
    myTeam:[{cellId:0},{cellId:1}],theirTeam:[{cellId:5}],
    actions:[[{type:'ban',actorCellId:0}], [{type:'pick',actorCellId:5,completed:true}],
      [{type:'pick',actorCellId:1,isInProgress:true}]]}
  const api=async(_,path)=>path.endsWith('phase')?'ChampSelect':path.endsWith('session')?session:null
  assert.deepEqual((await execute(api,{action:'state'})).firstPick,{side:'enemy',cellId:5})
  session.actions[1]=[{type:'pick',actorCellId:1,completed:true}]
  assert.deepEqual((await execute(api,{action:'state'})).firstPick,{side:'ally',cellId:1})
  session.actions[1].push({type:'pick',actorCellId:5})
  assert.equal((await execute(api,{action:'state'})).firstPick,undefined)
  session.benchEnabled=true
  assert.equal((await execute(api,{action:'state'})).firstPick,undefined)
})

test('follows game loading when the draft session disappears during the transition',async()=>{
  let phases=0
  const api=async(_,path)=>{
    if(path.endsWith('gameflow-phase'))return ++phases===1?'ChampSelect':'GameStart'
    if(path.endsWith('champ-select/v1/session'))throw Error('League HTTP 404')
    return null
  }
  assert.deepEqual(await execute(api,{action:'state'}),{phase:'GameStart',turn:'',actionId:-1})
  const stillDraft=async(_,path)=>{
    if(path.endsWith('gameflow-phase'))return 'ChampSelect'
    throw Error('League HTTP 404')
  }
  await assert.rejects(execute(stillDraft,{action:'state'}),/404/)
})
test('reports time spent processing the draft snapshot',async()=>{
  const session={gameId:123,timer:{phase:'BAN_PICK',timeLeftInPhase:7000},
    localPlayerCellId:0,myTeam:[{cellId:0}],actions:[]}
  const api=async(_,path)=>{
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('/session'))return session
    if(path.includes('matchmaking'))await new Promise(resolve=>setTimeout(resolve,25))
    return null
  }
  const state=await execute(api,{action:'state'})
  assert.equal(state.draftId,'123')
  assert.ok(state.timerAgeMs>=15)
})
function draftTurn(type){
  return async(method,path,body)=>{
    if(method!=='GET')return {path,body}
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('currentpage'))return {id:12,name:'Mid'}
    return {localPlayerCellId:1,myTeam:[{cellId:1,spell1Id:14,spell2Id:4}],
      actions:[[{actorCellId:1,id:70,type,isInProgress:true,championId:22}]]}
  }
}
test('exposes allied pick hovers before lock without exposing ban intents or enemy hovers',async()=>{
  const api=async(_,path)=>{
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('currentpage'))return null
    return {localPlayerCellId:0,myTeam:[
      {cellId:0,championId:0,championPickIntent:22},
      {cellId:1,championId:0,championPickIntent:0},
      {cellId:2,championId:64,championPickIntent:0}],
      theirTeam:[{cellId:5,championId:0,championPickIntent:99}],
      actions:[[{actorCellId:1,type:'ban',championId:11,isInProgress:true}],
        [{actorCellId:1,type:'pick',championId:103}],
        [{actorCellId:2,type:'pick',championId:64,completed:true}]]}
  }
  const state=await execute(api,{action:'state'})
  assert.deepEqual(state.team.map(p=>p.pickHover),[22,103,0])
  assert.deepEqual(state.enemy,[{cellId:5,championId:0}])
})

test('shows public draft names and client aliases for hidden allies',async()=>{
  const calls=[]
  const api=async(_,path)=>{
    calls.push(path)
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('currentpage'))return null
    if(path.endsWith('/session'))return {localPlayerCellId:0,actions:[],myTeam:[
      {cellId:0,nameVisibilityType:'UNHIDDEN',gameName:'Me',assignedPosition:'MIDDLE'},
      {cellId:1,nameVisibilityType:'UNHIDDEN',gameName:'angeldust',assignedPosition:'UTILITY'},
      {cellId:2,nameVisibilityType:'HIDDEN',gameName:'Private',puuid:'secret',assignedPosition:'TOP'},
      {cellId:3,nameVisibilityType:'HIDDEN',summonerName:'Private2',assignedPosition:'JUNGLE'},
      {cellId:4,nameVisibilityType:'HIDDEN',assignedPosition:'BOTTOM'}]}
    throw Error('Unexpected request')
  }
  const {team}=await execute(api,{action:'state'})
  assert.deepEqual(team.map(p=>p.name),['Me','angeldust','Raptor','Krug','Scuttle Crab'])
  assert.deepEqual(team.map(p=>p.assignedPosition),['MIDDLE','UTILITY','TOP','JUNGLE','BOTTOM'])
  assert.ok(!calls.some(path=>path.includes('/lol-summoner/')))
})

test('shows visible duo names from nested champion select summoner info',async()=>{
  const calls=[]
  const api=async(_,path)=>{
    calls.push(path)
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('currentpage'))return null
    if(path.endsWith('/session'))return {localPlayerCellId:0,actions:[],myTeam:[
      {cellId:0,nameVisibilityType:'UNHIDDEN',summonerInfo:{gameName:'Local'}},
      {cellId:1,nameVisibilityType:'VISIBLE',puuid:'duo',summonerInfo:{gameName:'Duo',displayName:'Old name'}},
      {cellId:2,nameVisibilityType:'VISIBLE',summonerInfo:{displayName:'Friend'}},
      {cellId:3,nameVisibilityType:'HIDDEN',puuid:'secret',summonerInfo:{gameName:'Private'}}]}
    throw Error('Unexpected request')
  }
  const {team}=await execute(api,{action:'state'})
  assert.deepEqual(team.map(p=>p.name),['Local','Duo','Friend','Krug'])
  assert.ok(!calls.some(path=>path.includes('/lol-summoner/')))
})

test('never resolve an explicitly hidden lobby member',async()=>{
  const calls=[]
  const api=async(_,path)=>{
    calls.push(path)
    if(path.endsWith('phase'))return 'Lobby'
    if(path.endsWith('/lobby'))return {members:[{nameVisibilityType:'HIDDEN',puuid:'secret',gameName:'Private'}]}
    return []
  }
  const {members}=await execute(api,{action:'state'})
  assert.equal(members[0].name,'Invocador')
  assert.ok(!calls.some(path=>path.includes('/lol-summoner/')))
})
test('resolve lobby names and restrict management to the local leader',async()=>{
  const localMember={puuid:'local',isLeader:true,gameName:'Local'}
  const room={localMember,members:[localMember,{puuid:'guest'}]}
  const api=async(method,path)=>{
    if(method==='POST')return path
    if(path.endsWith('phase'))return 'Lobby'
    if(path.endsWith('/puuid/guest'))return {gameName:'Luna'}
    return room
  }
  const {members}=await execute(api,{action:'state'})
  assert.equal(members[1].name,'Luna')
  assert.equal(await execute(api,{action:'kick',a:members[1].manage}),'/lol-lobby/v3/lobby/members/guest/kick')
  assert.equal(await execute(api,{action:'promote',a:members[1].manage}),'/lol-lobby/v3/lobby/members/guest/promote')
  await assert.rejects(execute(api,{action:'kick',a:'local'}))
  localMember.isLeader=false
  await assert.rejects(execute(api,{action:'kick',a:'guest'}))
})

test('use the legacy summoner endpoint for lobby members without a puuid',async()=>{
  const localMember={summonerId:1,isLeader:true}
  const api=async(method,path)=>{
    if(method==='POST')return path
    if(path.endsWith('phase'))return 'Lobby'
    return {localMember,members:[localMember,{summonerId:2}]}
  }
  assert.equal(await execute(api,{action:'kick',a:'2'}),'/lol-lobby/v2/lobby/members/2/kick')
  assert.equal(await execute(api,{action:'promote',a:'2'}),'/lol-lobby/v2/lobby/members/2/promote')
})
test('send chat only to the active champion select conversation',async()=>{
  const api=async(method,path,body)=>{
    if(method==='POST')return {path,body}
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('/session'))return {actions:[],chatDetails:{multiUserChatId:'active'}}
    return [{type:'championSelect',id:'old'},{type:'championSelect',id:'active@chat'}]
  }
  assert.deepEqual(await execute(api,{action:'chatSend',a:' Hola '}),{
    path:'/lol-chat/v1/conversations/active%40chat/messages',body:{type:'chat',body:'Hola'}
  })
})
test('read team messages from the active conversation in chronological order',async()=>{
  const api=async(method,path)=>{
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('/session'))return {actions:[],chatDetails:{multiUserChatId:'active@chat'},
      myTeam:[{cellId:1,summonerId:42,gameName:'Aliado'}]}
    if(path.endsWith('/conversations'))return [{type:'championSelect',id:'active'}]
    assert.equal(path,'/lol-chat/v1/conversations/active/messages')
    return {messages:[{type:'chat',body:'Segundo',fromSummonerId:42,timestamp:'2026-02'},
      {type:'chat',body:'Primero',fromName:'Yo',timestamp:'2026-01'},
      {type:'system',body:'Aviso'}]}
  }
  assert.deepEqual(await execute(api,{action:'chat'}),{conversationId:'/lol-chat/v1/conversations/active/messages',messages:[
    {id:'',time:'2026-01',self:false,name:'Yo',body:'Primero'},
    {id:'',time:'2026-02',self:false,name:'Aliado',body:'Segundo'}]})
})

test('chat uses public draft names and the same aliases as Champ Select for hidden players',async()=>{
  const api=async(method,path)=>{
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('/session'))return {actions:[],localPlayerCellId:0,
      myTeam:[{cellId:0,puuid:'me',gameName:'Publico'},
        {cellId:2,obfuscatedPuuid:'hidden',nameVisibilityType:'HIDDEN',gameName:'Secret'},
        {cellId:5,obfuscatedSummonerId:77,nameVisibilityType:'HIDDEN'}],
      chatDetails:{multiUserChatId:'room'}}
    if(path.endsWith('/conversations'))return [{id:'room',type:'championSelect'}]
    if(path.endsWith('/messages'))return [
      {fromPuuid:'me',body:'Uno'},
      {fromObfuscatedPuuid:'hidden',fromName:'Secret',body:'Dos'},
      {fromObfuscatedSummonerId:77,body:'Tres'}]
    throw Error('Unexpected request')
  }
  const messages=(await execute(api,{action:'chat'})).messages
  assert.deepEqual(messages.map(m=>m.name),['Publico','Raptor','Gromp'])
  assert.equal(messages[0].self,true)
})

test('lobby chat resolves public names from the current room members',async()=>{
  const api=async(method,path)=>{
    if(path.endsWith('phase'))return 'Lobby'
    if(path==='/lol-lobby/v2/lobby')return {multiUserChatId:'room',members:[{puuid:'ally',gameName:'Luna'}]}
    if(path.endsWith('/conversations'))return [{id:'room',type:'lobby'}]
    if(path.endsWith('/messages'))return [{fromPuuid:'ally',body:'Hola'}]
    throw Error('Unexpected request')
  }
  assert.equal((await execute(api,{action:'lobbyChat'})).messages[0].name,'Luna')
})

test('show sent messages while the client history catches up and accept group chat messages',async()=>{
  let history=[]
  const api=async(method,path)=>{
    if(method==='POST')return {ok:true}
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('/session'))return {actions:[],localPlayerCellId:0,
      myTeam:[{cellId:0,puuid:'me'},{cellId:1,puuid:'ally',gameName:'Aliado'}],chatDetails:{multiUserChatId:'room'}}
    if(path.endsWith('/conversations'))return [{id:'room',type:'championSelect'}]
    return history
  }
  await execute(api,{action:'chatSend',a:'Hola'})
  history=[{type:'groupchat',body:'Buenas',fromPuuid:'ally'}]
  let messages=(await execute(api,{action:'chat'})).messages
  assert.ok(messages.some(m=>m.name==='Tú' && m.body==='Hola'))
  assert.ok(messages.some(m=>m.name==='Aliado' && m.body==='Buenas'))
  history.push({type:'chat',body:'Hola',fromPuuid:'me',timestamp:new Date().toISOString()})
  messages=(await execute(api,{action:'chat'})).messages
  assert.equal(messages.filter(m=>m.body==='Hola').length,1)
})
for(const type of ['pick','ban'])test('preview before confirming '+type,async()=>{
  const api=draftTurn(type)
  const hover={action:'hover',a:22,b:70}
  assert.deepEqual((await execute(api,hover)).body,{championId:22,completed:false})
  await assert.rejects(execute(api,{...hover,b:69}))
  assert.equal((await execute(api,{...hover,action:type})).body.completed,true)
  const state=await execute(api,{action:'state'})
  assert.equal(state.hover,22)
  assert.equal(state.page.name,'Mid')
})
test('set Exhaust immediately, preserving the other slot or swapping on duplicates',async()=>{
  const api=draftTurn('pick')
  assert.deepEqual((await execute(api,{action:'spell',a:0,b:3})).body,{spell1Id:3,spell2Id:4})
  assert.deepEqual((await execute(api,{action:'spell',a:1,b:14})).body,{spell1Id:4,spell2Id:14})
  await assert.rejects(execute(api,{action:'spell',a:2,b:4}))
})
test('open supported queues and isolate practice from matchmaking',async()=>{
  for(const a of [480,400,420,440,4310,2400,450,1700,1750])
    assert.equal((await execute(fake('None'),{action:'lobby',a})).body.queueId,a)
  const room=await execute(fake('None'),{action:'lobby',a:-1})
  assert.equal(room.body.customGameLobby.configuration.gameMode,'PRACTICETOOL')
  await assert.rejects(execute(fake('Lobby'),{action:'practice'}))
  const api=async(method,path)=>method==='POST'?path:path.endsWith('phase')?'Lobby':{gameConfig:{gameMode:'PRACTICETOOL'}}
  assert.match(await execute(api,{action:'practice'}),/start-champ-select$/)
})
test('leave a lobby and respond only to a current invitation',async()=>{
  const api=async(method,path)=>{
    if(method!=='GET')return [method,path]
    if(path.endsWith('phase'))return 'Lobby'
    return [{invitationId:'a/b',state:'Pending',canAcceptInvitation:true},{invitationId:'old',state:'Revoked'}]
  }
  for(const b of ['accept','decline'])
    assert.deepEqual(await execute(api,{action:'reply',a:'a/b',b}),['POST','/lol-lobby/v2/received-invitations/a%2Fb/'+b])
  await assert.rejects(execute(api,{action:'reply',a:'old',b:'accept'}))
  assert.deepEqual(await execute(api,{action:'leave'}),['DELETE','/lol-lobby/v2/lobby'])
  await assert.rejects(execute(fake('Matchmaking'),{action:'leave'}))
})
test('only equip an available skin for the currently locked champion',async()=>{
  let completed=false
  const api=async(method,path,body)=>{
    if(method==='PATCH')return body
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('my-selection'))return {selectedSkinId:22000}
    if(path.endsWith('skin-ids'))return [22000,22001]
    if(path.endsWith('skins'))return [22000,22001,22002].map(id=>({id,championId:22,name:'Ashe'}))
    return {localPlayerCellId:1,myTeam:[{cellId:1,championId:22}],actions:[[{type:'pick',actorCellId:1,completed}]]}
  }
  const cmd={action:'skin',a:22001,b:22}
  await assert.rejects(execute(api,cmd))
  completed=true
  assert.equal((await execute(api,{action:'skins',a:22})).skins.filter(s=>s.available).length,2)
  assert.deepEqual(await execute(api,cmd),{selectedSkinId:22001})
  await assert.rejects(execute(api,{...cmd,a:22002}))
  await assert.rejects(execute(api,{...cmd,b:23}))
})
test('expose chroma ownership and equip only owned chromas of the locked champion',async()=>{
  const api=async(method,path,body)=>{
    if(method==='PATCH')return body
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('skin-ids'))return [22000,22001]
    if(path.endsWith('skins'))return [{id:22000,championId:22,chromas:[{id:22001},{id:22002}]}]
    return {localPlayerCellId:1,myTeam:[{cellId:1,championId:22}],actions:[[{type:'pick',actorCellId:1,completed:true}]]}
  }
  const skins=(await execute(api,{action:'skins',a:22})).skins
  assert.deepEqual(skins[0].chromas.map(c=>c.available),[true,false])
  assert.deepEqual(await execute(api,{action:'skin',a:22001,b:22}),{selectedSkinId:22001})
  await assert.rejects(execute(api,{action:'skin',a:22002,b:22}))
})

test('offers chromas only for the equipped skin, including an equipped chroma',async()=>{
  let selected=164000
  const api=async(method,path,body)=>{
    if(method==='PATCH')return body
    if(path.endsWith('gameflow-phase'))return 'ChampSelect'
    if(path.endsWith('my-selection'))return {selectedSkinId:selected}
    if(path.endsWith('skin-ids'))return [164000,164002,164003]
    if(path.endsWith('skin-carousel-skins'))return [
      {id:164000,championId:164,isBase:true},
      {id:164002,championId:164,chromas:[{id:164003}]},
      {id:164010,championId:164,chromas:[{id:164011}]}]
    if(path.endsWith('/session'))return {gameId:99201,localPlayerCellId:0,
      myTeam:[{cellId:0,championId:164}],actions:[[{type:'pick',actorCellId:0,completed:true}]]}
    return null
  }
  assert.equal((await execute(api,{action:'state'})).canChooseChroma,false)
  await assert.rejects(execute(api,{action:'skin',a:164003,b:164}))
  selected=164002
  assert.equal((await execute(api,{action:'state'})).canChooseChroma,true)
  assert.deepEqual(await execute(api,{action:'skin',a:164003,b:164}),{selectedSkinId:164003})
  selected=164003
  assert.equal((await execute(api,{action:'state'})).canChooseChroma,true)
  selected=164010
  assert.equal((await execute(api,{action:'state'})).canChooseChroma,false)
})

test('load chroma images only for the locked champion',async()=>{
  const api=async(method,path,body,binary)=>{
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.includes('champion-chroma-images'))return {image:'aW1hZ2U=',path,binary}
    return {localPlayerCellId:1,myTeam:[{cellId:1,championId:164}],actions:[[{type:'pick',actorCellId:1,completed:true}]]}
  }
  assert.deepEqual(await execute(api,{action:'chromaImage',a:164003}),{
    image:'aW1hZ2U=',path:'/lol-game-data/assets/v1/champion-chroma-images/164/164003.png',binary:true})
  await assert.rejects(execute(api,{action:'chromaImage',a:103003}))
  await assert.rejects(execute(api,{action:'chromaImage',a:'../../secret'}))
})
test('planning exposes pick intent and rejects premature bans',async()=>{
  const api=async(method,path,body)=>{
    if(method==='PATCH')return {path,body}
    if(path.endsWith('phase'))return 'ChampSelect'
    return {timer:{phase:'PLANNING'},localPlayerCellId:1,myTeam:[{cellId:1,championPickIntent:22}],
      actions:[[{actorCellId:1,id:70,type:'ban',isInProgress:true}],[{actorCellId:1,id:71,type:'pick'}]]}
  }
  const state=await execute(api,{action:'state'})
  assert.equal(state.turn,'intent')
  assert.equal(state.hover,22)
  assert.deepEqual((await execute(api,{action:'hover',a:103,b:-1})).body,{championId:103,completed:false})
  await assert.rejects(execute(api,{action:'ban',a:103,b:70}))
})
test('uses second-based timers when millisecond fields are absent',async()=>{
  const session={timer:{phase:'BAN_PICK',adjustedTimeLeftInPhaseInSec:7,totalTimeInPhaseInSec:30},
    localPlayerCellId:0,myTeam:[{cellId:0}],actions:[[{type:'pick',actorCellId:0,isInProgress:true}]]}
  const api=async(_,path)=>path.endsWith('phase')?'ChampSelect':path.endsWith('session')?session:null
  const state=await execute(api,{action:'state'})
  assert.equal(state.remainingMs,7000)
  assert.equal(state.totalMs,30000)
})

test('stores a prepick after banning even before the pick action exists',async()=>{
  let hasPick=false
  const api=async(method,path)=>{
    if(method==='PATCH')return {}
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('currentpage'))return null
    return {gameId:555,localPlayerCellId:0,myTeam:[{cellId:0}],timer:{phase:'BAN_PICK'},
      actions:[[{actorCellId:0,id:1,type:'ban',completed:true}],
        ...(hasPick?[[{actorCellId:0,id:2,type:'pick',isInProgress:true}]]:[])]}
  }
  assert.equal((await execute(api,{action:'state'})).turn,'intent')
  await execute(api,{action:'hover',a:103,b:-1})
  assert.equal((await execute(api,{action:'state'})).hover,103)
  hasPick=true
  assert.equal((await execute(api,{action:'state'})).hover,103)
})

test('preselects after a completed ban and hovers when the pick turn starts',async()=>{
  let turn=false
  const patches=[]
  const api=async(method,path,body)=>{
    if(method==='PATCH'){
      patches.push({path,body})
      if(!turn)throw Error('League HTTP 400')
      return {}
    }
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('currentpage'))return null
    return {gameId:123,timer:{phase:'BAN_PICK'},localPlayerCellId:1,myTeam:[{cellId:1}],
      actions:[[{actorCellId:1,id:70,type:'ban',completed:true}],
        [{actorCellId:1,id:71,type:'pick',isInProgress:turn}]]}
  }
  assert.equal((await execute(api,{action:'state'})).turn,'intent')
  await execute(api,{action:'hover',a:103,b:-1})
  assert.equal((await execute(api,{action:'state'})).hover,103)
  turn=true
  const state=await execute(api,{action:'state'})
  assert.equal(state.turn,'pick')
  assert.equal(state.hover,103)
  assert.ok(patches.every(p=>p.path.endsWith('/71') && p.body.completed===false))
  assert.equal(patches.at(-1).body.championId,103)
})
test('does not preselect before the local ban or after the pick is completed',async()=>{
  const api=async(_,path)=>{
    if(path.endsWith('phase'))return 'ChampSelect'
    if(path.endsWith('currentpage'))return null
    return {timer:{phase:'BAN_PICK'},localPlayerCellId:1,myTeam:[{cellId:1}],
      actions:[[{actorCellId:1,id:70,type:'ban',isInProgress:true}],
        [{actorCellId:1,id:71,type:'pick',completed:true}]]}
  }
  await assert.rejects(execute(api,{action:'hover',a:103,b:-1}))
})

test('reads solo and flex rank and paginated personal history',async()=>{
  const api=async(method,path)=>{
    assert.equal(method,'GET')
    if(path.endsWith('current-ranked-stats'))return {queueMap:{RANKED_SOLO_5x5:{tier:'GOLD',division:'II',leaguePoints:42,wins:4,losses:2},RANKED_TFT:{tier:'GOLD'}}}
    if(path.endsWith('current-summoner'))return {puuid:'me'}
    if(path.includes('/matches?')){
      assert.match(path,/begIndex=10&endIndex=19/)
      return {games:{games:[{gameCreation:123,queueId:420,participantIdentities:[{participantId:2,player:{puuid:'me'}}],
        participants:[{participantId:2,championId:103,stats:{win:false,kills:2,deaths:3,assists:4}}]}]}}
    }
    return [{id:103,name:'Ahri'}]
  }
  assert.deepEqual((await execute(api,{action:'rank'})).ranks,[{queue:'RANKED_SOLO_5x5',tier:'GOLD',division:'II',points:42,wins:4,losses:2}])
  const history=await execute(api,{action:'history',a:10})
  assert.equal(history.next,11);assert.equal(history.hasMore,false)
  const {players,championId,...match}=history.matches[0]
  assert.deepEqual(match,{name:'Ahri',mode:'420',date:123,win:false,kills:2,deaths:3,assists:4})
  assert.equal(championId,103);assert.equal(players[0].self,true)
})

test('rank badge includes the current profile and its icon when available',async()=>{
  const api=async(method,path,body,binary)=>{
    assert.equal(method,'GET')
    if(path.endsWith('current-ranked-stats'))return {queueMap:{RANKED_SOLO_5x5:{tier:'DIAMOND',division:'II',leaguePoints:75,wins:109,losses:116}}}
    if(path.endsWith('current-summoner'))return {gameName:'Player',summonerLevel:87,profileIconId:1}
    assert.equal(path,'/lol-game-data/assets/v1/profile-icons/1.jpg')
    assert.equal(binary,true)
    return {image:'aW1hZ2U='}
  }
  const badge=await execute(api,{action:'rankBadge'})
  assert.equal(badge.name,'Player')
  assert.equal(badge.level,87)
  assert.equal(badge.profileImage,'aW1hZ2U=')
  assert.equal(badge.ranks[0].points,75)
})
