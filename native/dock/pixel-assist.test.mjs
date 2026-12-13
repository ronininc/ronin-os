import test from 'node:test';
import assert from 'node:assert/strict';
import {installPixelDock} from './pixel-assist.mjs';

globalThis.window = {};
globalThis.location = new URL('https://studio.example.invalid/pixel-assist');

test('one draft, one scoped receipt, literal rendering',async()=>{
 const output={textContent:''}; let calls=0;
 const close=installPixelDock({output,client:{async submitDraft(d){calls++;assert.deepEqual(d,{kind:'scope-draft',brief:'Hello',requestId:'client1'});return {ok:true,jobId:'j1'};},async readJob(id){assert.equal(id,'j1');return {ok:true,answer:'<report>'};},close(){}}});
 const request=window.kingmakerPixelSubmit('Hello','client1');
 assert.equal(await window.kingmakerPixelSubmit('duplicate','client2'),false);
 assert.equal(await request,true);
 assert.equal(calls,1);
 assert.equal(output.textContent,'<report>');
 close();
 assert.equal(window.kingmakerPixelSubmit,undefined);
});
test('denied pairing never reads a job',async()=>{
 const output={textContent:''};
 const close=installPixelDock({output,client:{async submitDraft(){return {ok:false,status:403};},async readJob(){assert.fail('read without pairing')},close(){}}});
 assert.equal(await window.kingmakerPixelSubmit('Hello','client1'),false);
 assert.match(output.textContent,/pair this phone/);
 close();
});
test('non-HTTPS and wrong routes fail closed',()=>{
 for(const url of ['http://studio.example.invalid/pixel-assist','https://studio.example.invalid/other']){
  globalThis.location=new URL(url);
  assert.throws(()=>installPixelDock({output:{},client:{}}),/paired Kingmaker HTTPS dock/);
 }
});
