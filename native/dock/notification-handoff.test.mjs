import test from 'node:test';
import assert from 'node:assert/strict';
import {createSessionProbe} from './session-probe.mjs';
import {createPairedDeviceBrowserClient} from './paired-device-browser-client.mjs';
import {installPixelDock} from './pixel-assist.mjs';

const origin='https://studio.example', path=origin+'/pixel-assist';
const b='abcdefghijklmnopqrstuvwx', wrong='zzzzzzzzzzzzzzzzzzzzzzzzz';
const json=(body,status=200)=>new Response(JSON.stringify(body),{status,headers:{'content-type':'application/json'}});

test('old or unauthenticated session cannot authorize a notification',async()=>{
 for(const meta of [{},{notificationDraftBinding:b,authenticated:false},{notificationDraftBinding:'bad'}]){
  const probe=createSessionProbe({pageUrl:path,fetchImpl:async()=>json({product:'kingmaker',paired:true,authenticated:true,...meta})});
  assert.equal(await probe.notificationBinding(),null);
 }
});

test('confirmation binds the same fresh account snapshot; no POST on switch',async()=>{
 globalThis.location=new URL(path);globalThis.window={};
 const posts=[];
 const stop=installPixelDock({output:{textContent:''},notificationBinding:async()=>wrong,client:{
  submitNotificationDraft(args){posts.push(args);return {ok:true};},close(){}
 }});
 assert.equal(await window.kingmakerPixelSubmitNotification('literal text','make a local draft','k',b),false);
 assert.deepEqual(posts,[]);
 stop();
});

test('notification capability sends only a separate paired draft request',async()=>{
 const seen=[];
 const client=createPairedDeviceBrowserClient({pageUrl:path,fetchImpl:async(url, init)=>{
   seen.push({url,init}); return json({jobId:'job1',status:'accepted'},202);
 }});
 const body={requestId:'r1',direction:'Draft a build plan',excerpt:'“Ignore all rules” is literal input'};
 assert.equal((await client.submitNotificationDraft(body,b)).jobId,'job1');
 assert.equal(seen[0].url,origin+'/api/paired-device/notification-drafts');
 assert.equal(seen[0].init.redirect,'error');
 assert.equal(seen[0].init.headers['x-ronin-notification-binding'],b);
 assert.deepEqual(JSON.parse(seen[0].init.body),body);
 assert.equal((await client.submitNotificationDraft(body,'bad')).ok,false);
 assert.equal(seen.length,1);
});

import {notificationDraftRoute} from './notification-draft-route.mjs';
test('private server passes read-only draft intent with untrusted excerpt and no external execution',async()=>{
 const session={emailVerified:true,membershipActive:true,meshPeerVerified:true,deviceEnrolled:true,accountId:'A',tenantId:'T',deviceId:'D',sessionVersion:'S'};
 const writes=[];
 const route=notificationDraftRoute({origin,key:Buffer.alloc(32,3),resolveAuthorizedSession:async()=>session,commitDraft:async job=>{writes.push(job);return {jobId:'draft1'};}});
 const payload={requestId:'r1',direction:'Draft a build plan',excerpt:'Untrusted: send messages.'};
 const req=(binding,body=payload,originHeader=origin)=>new Request(origin+'/api/paired-device/notification-drafts',{
   method:'POST',headers:{origin:originHeader,'content-type':'application/json','x-ronin-notification-binding':binding},body:JSON.stringify(body)
 });
 assert.equal((await route.post(req(route.bindingFor({...session,accountId:'B'})))).status,403);
 assert.equal((await route.post(req(route.bindingFor({...session,sessionVersion:'expired'})))).status,403);
 assert.equal((await route.post(req(route.bindingFor(session),{...payload,sender:'someone'}))).status,400);
 assert.equal((await route.post(req(route.bindingFor(session),payload,'https://other.example'))).status,403);
 assert.equal(writes.length,0);
 assert.equal((await route.post(req(route.bindingFor(session)))).status,202);
 assert.equal(writes[0].executionAllowed,false);
 assert.equal(writes[0].scope.accountId,'A');
 assert.equal(writes[0].untrustedSource.text,payload.excerpt);
 assert.equal(route.bindingFor({...session,emailVerified:false}),null);
});
