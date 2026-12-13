import test from 'node:test';
import assert from 'node:assert/strict';
import {createStudioIngress} from './studio-ingress.mjs';
import {createSessionProbe} from './session-probe.mjs';
const origin='https://studio.example.test:8443';
const positive={product:'kingmaker',installId:'studio-a',transport:'headscale',authenticated:true,emailVerified:true,
  meshPeerVerified:true,deviceEnrolled:true,membershipActive:true,sessionKind:'launcher',tenantId:'tenant-a',accountId:'alice',deviceId:'pixel-a',meshPeerId:'node-a'};
const req=(path,o)=>new Request(origin+path,o);
const make=(actor=positive,extra={})=>createStudioIngress({origin,installId:'studio-a',resolveSession:async()=>actor,
  handleJob:async()=>new Response(null,{status:202}),...extra});
test('existing Android probe recognizes only the guarded session, and sends no identity details',async()=>{
  const route=make();
  const probe=createSessionProbe({pageUrl:origin+'/pixel-assist',fetchImpl:async(url,init)=>route(new Request(url,init))});
  assert.equal(await probe.check(),true);
  const r=await route(req('/api/paired-device/session'));
  assert.equal(r.headers.get('cache-control'),'no-store');
  assert.deepEqual(await r.json(),{product:'kingmaker',paired:true,authenticated:true});
});
test('display and assets work on the same private URL only',async()=>{
  const route=make();
  assert.match(await (await route(req('/pixel-assist'))).text(),/bootstrap\.mjs/);
  assert.match((await route(req('/pixel-assist-assets/bootstrap.mjs'))).headers.get('content-type'),/javascript/);
  assert.equal((await route(req('/pixel-assist?token=example'))).status,404);
  assert.equal((await route(new Request('http://studio.example.test/pixel-assist'))).status,404);
  assert.equal(await route(req('/api/admin')),null);
});
test('legacy owner, wrong installation, unverified mail, revoked or non-mesh are denied',async()=>{
  for(const patch of [{sessionKind:'legacy-owner'},{installId:'other'},{emailVerified:false},{deviceEnrolled:false},
    {membershipActive:false},{meshPeerVerified:false},{transport:'lan'},{product:'solomon'}]){
    const route=make({...positive,...patch},{handleJob:()=>assert.fail('unverified job dispatched')});
    assert.equal((await route(req('/api/paired-device/session',{headers:{'x-mesh-peer':'node-a'}}))).status,401);
    assert.equal((await route(req('/pixel-assist'))).status,401);
  }
});
test('cross-origin writes are denied, trusted scope is neither parsed from input nor returned',async()=>{
 let called=0;
 const route=make(positive,{handleJob:async(_req,scope)=>{
  called++;assert.equal(scope.tenantId,'tenant-a');assert.equal(scope.accountId,'alice');
  return new Response(null,{status:202});
 }});
 const post=site=>req('/api/paired-device/jobs',{method:'POST',headers:{origin:site,'content-type':'application/json'},body:'{"tenantId":"victim"}'});
 assert.equal((await route(post('https://other.example.test'))).status,403);
 assert.equal(called,0);
 assert.equal((await route(post(origin))).status,202);assert.equal(called,1);
});
test('missing notification writer has no fallback',async()=>{
 const route=make();
 assert.equal((await route(req('/api/paired-device/notification-drafts',{method:'POST',headers:{origin,'content-type':'application/json'},body:'{}'}))).status,404);
});
test('the brain list is from the verified session; a disabled or fake brain is never dispatched',async()=>{
  let calls=0;
  const route=make(positive,{
    listBrains:async scope=>{assert.equal(scope.accountId,'alice');return [
      {id:'local-qwen',label:'Qwen',kind:'local'},
      {id:'approved-cloud',label:'ChatGPT',kind:'cloud'},
      {id:'bad',label:'Bad',kind:'other'}
    ];},
    dispatchBrain:async(_,scope,input)=>{
      assert.equal(scope.tenantId,'tenant-a');assert.equal(input.brain.id,'approved-cloud');calls++;
      return new Response(null,{status:202});
    }
  });
  const catalog=await route(req('/api/paired-device/brains'));
  assert.equal((await catalog.json()).brains.length,2);
  const post=id=>req('/api/paired-device/brain-jobs',{method:'POST',headers:{origin,'content-type':'application/json'},
    body:JSON.stringify({brainId:id,brief:'test request',requestId:'single-request'})});
  assert.equal((await route(post('invented-brain'))).status,403);
  assert.equal((await route(post('approved-cloud'))).status,202);
  assert.equal(calls,1);
  assert.equal((await make({...positive,membershipActive:false})(req('/api/paired-device/brains'))).status,401);
});
