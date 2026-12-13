import test from 'node:test';
import assert from 'node:assert/strict';
import {createSessionProbe} from './session-probe.mjs';
const pageUrl='https://studio.example/pixel-assist';
const answer=(obj,status=200)=>new Response(JSON.stringify(obj),{status,headers:{'content-type':'application/json'}});
test('paired and authenticated Kingmaker can be ready without the phone model',async()=>{
 const probe=createSessionProbe({pageUrl,async fetchImpl(url,init) {
   assert.equal(url,'https://studio.example/api/paired-device/session');
   assert.equal(init.redirect,'error');
   assert.equal(init.credentials,'same-origin');
   return answer({product:'kingmaker',paired:true,authenticated:true});
 }});
 assert.equal(await probe.check(),true);
 probe.close(); assert.equal(await probe.check(),false);
});
test('downgrade, unpaired, rejected and oversized responses do not mark ready',async()=>{
 for(const response of [answer({product:'solomon',paired:true,authenticated:true}),answer({product:'kingmaker',paired:false,authenticated:true}),answer({},401),answer({product:'kingmaker',paired:true,authenticated:true,padding:'x'.repeat(2000)})]){
  const probe=createSessionProbe({pageUrl,fetchImpl:()=>Promise.resolve(response)});
  assert.equal(await probe.check(),false);
 }
 assert.throws(()=>createSessionProbe({pageUrl:'http://studio.example/pixel-assist'}));
});
