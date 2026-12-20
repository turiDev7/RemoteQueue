import test from 'node:test'
import assert from 'node:assert/strict'
import {connectionSession,connectionDenial,pairing,pairingLimiter} from './pairing.mjs'

test('network and update rejections never revoke a saved game pairing',()=>{
  const session=connectionSession()
  session.attach()
  assert.equal(connectionDenial(session,false,false,false),'network')
  assert.equal(connectionDenial(session,false,true,false),'network')
  assert.equal(connectionDenial(session,true,false,true),'update')
  assert.equal(connectionDenial(session,true,false,false),'pairing')
  assert.equal(connectionDenial(session,true,true,false),null)
  session.disconnect()
  assert.equal(connectionDenial(session,true,true,false),'pairing')
  assert.equal(connectionDenial(session,false,true,false),'network')
})

test('disconnect revokes the session once and a new session can pair',()=>{
  let time=0
  const session=connectionSession(()=>time)
  assert.equal(session.active(),true)
  assert.equal(session.attach(),true)
  assert.equal(session.attach(),false)
  assert.equal(session.active(),false)
  assert.equal(session.suspend(),true)
  assert.equal(session.suspend(),false)
  assert.equal(session.active(),false)
  assert.equal(session.attach(),true)
  assert.equal(session.disconnect(),true)
  assert.equal(session.revoked,true)
  assert.equal(session.disconnect(),false)
  assert.equal(session.attach(),false)
  assert.equal(session.active(),false)
  const renewed=connectionSession(()=>time)
  assert.equal(renewed.active(),true)
  time=180000
  assert.equal(renewed.active(),false)
})

test('pairing requests are limited per address and expire',()=>{
  let time=0
  const allow=pairingLimiter(()=>time)
  for(let i=0;i<6;i++)assert.equal(allow('one'),true)
  assert.equal(allow('one'),false)
  assert.equal(allow('two'),true)
  time=60000
  assert.equal(allow('one'),true)
})

test('a saved connection expires without contact and can reconnect after a restart',()=>{
  let time=0
  const session=connectionSession(()=>time)
  session.attach()
  time=14000
  session.contact()
  time=28999
  assert.equal(session.expire(),false)
  time=29000
  assert.equal(session.expire(),true)
  assert.equal(session.expire(),false)
  assert.equal(session.attach(),true)
  assert.equal(connectionSession(()=>time).attach(),true)
  session.disconnect()
  assert.equal(session.attach(),false)
})

test('a late contact cannot revive a suspended connection',()=>{
  let time=0
  const session=connectionSession(()=>time)
  session.attach()
  assert.equal(session.attached,true)
  session.suspend()
  time=5000
  session.contact()
  assert.equal(session.attached,false)
  assert.equal(session.attach(),true)
  time=20000
  assert.equal(session.expire(),true)
  assert.equal(session.attached,false)
})

test('pairing rejects invalid public keys and consumes failed challenges',()=>{
  const pair=pairing('12345678','A'.repeat(64))
  assert.equal(pair({A:'0'.repeat(512)}),null)
  assert.equal(pair({A:'not-a-key'}),null)
  const challenge=pair({A:'2'.padStart(512,'0')})
  assert.ok(challenge?.id)
  assert.equal(pair({id:challenge.id,proof:'0'.repeat(64)}),null)
  assert.equal(pair({id:challenge.id,proof:'0'.repeat(64)}),null)
})
