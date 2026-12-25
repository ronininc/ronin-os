import test from 'node:test';
import assert from 'node:assert/strict';
import {maxPicture,maxPictureTurn,pictureFormat,readPictureTurn} from './phone-picture-turn.mjs';
const id='11111111-2222-4333-8444-555555555555';
const jpeg=(size=400)=>{const b=Buffer.alloc(size,0x5a);b.set([0xff,0xd8,0xff,0xe0]);return b;};
const png=(size=400)=>{const b=Buffer.alloc(size,0x5a);b.set([0x89,0x50,0x4e,0x47,0x0d,0x0a,0x1a,0x0a]);return b;};
const file=(bytes,format)=>({format,data:bytes.toString('base64')});
const turn=(patch={})=>({prompt:'What is this part?',requestId:id,workspace:'ronin',phoneFile:file(jpeg(),'image/jpeg'),...patch});
// Android's own JSON writer escapes every slash, and base64 is full of them.
const asAndroid=x=>JSON.stringify(x).replaceAll('/','\\/');
const read=x=>readPictureTurn(asAndroid(x));
test('the words and their one picture arrive together',()=>{
 const seen=read(turn());
 assert.equal(seen.prompt,'What is this part?');assert.equal(seen.requestId,id);
 assert.equal(seen.picture.format,'image/jpeg');assert.deepEqual(seen.picture.bytes,jpeg());
 assert.equal(read(turn({phoneFile:file(png(),'image/png')})).picture.format,'image/png');
 assert.ok(readPictureTurn(JSON.stringify(turn())),'plain slashes are the same JSON');
});
test('only a real JPEG or PNG under its own name is a picture',()=>{
 const other=text=>Buffer.concat([Buffer.from(text,'latin1'),Buffer.alloc(40)]);
 for(const [bytes,format] of [[jpeg(),'image/png'],[png(),'image/jpeg'],[jpeg(),'image/jpg'],[other('GIF89a'),'image/gif'],
   [other('RIFF\x10\0\0\0WEBPVP8 '),'image/webp'],[other('<svg xmlns='),'image/svg+xml'],[other('%PDF-1.7'),'image/jpeg'],
   [Buffer.from('ffd8ff','hex'),'image/jpeg'],[Buffer.alloc(0),'image/jpeg'],[other('text'),null],[jpeg(),undefined]])
  assert.equal(read(turn({phoneFile:file(bytes,format)})),null,String(format));
});
test('8 MB is the most a picture may have, and the whole turn has its own limit',()=>{
 assert.equal(pictureFormat(jpeg(maxPicture)),'image/jpeg');assert.equal(pictureFormat(jpeg(maxPicture+1)),null);
 const largest=asAndroid(turn({prompt:'é'.repeat(1200),phoneFile:file(jpeg(maxPicture),'image/jpeg')}));
 assert.ok(Buffer.byteLength(largest)<maxPictureTurn);
 assert.equal(readPictureTurn(largest).picture.bytes.length,maxPicture);
 assert.equal(read(turn({phoneFile:file(jpeg(maxPicture+1),'image/jpeg')})),null);
 assert.equal(readPictureTurn(asAndroid(turn())+' '.repeat(maxPictureTurn)),null);
});
test('nothing rides along and no part may be missing',()=>{
 for(const patch of [{tools:['shell']},{picture:'x'},{workspace:'orosolu'},{workspace:undefined},{prompt:undefined},{prompt:' '},{prompt:7},
   {prompt:'é'.repeat(1201)},{requestId:undefined},{requestId:'one'},{requestId:id.replace(/1/g,'A')},{requestId:[id]},
   {phoneFile:undefined},{phoneFile:null},{phoneFile:[file(jpeg(),'image/jpeg')]},{phoneFile:{format:'text/plain',text:'a'}},
   {phoneFile:{...file(jpeg(),'image/jpeg'),text:'a'}},{phoneFile:{...file(jpeg(),'image/jpeg'),name:'a.jpg'}}])
  assert.equal(read(turn(patch)),null,JSON.stringify(patch).slice(0,60));
 for(const raw of ['','null','[]','"x"','{',undefined,Buffer.from('{}')])assert.equal(readPictureTurn(raw),null);
});
test('the picture is exact base64, not something that merely decodes',()=>{
 const good=file(jpeg(),'image/jpeg').data;
 for(const data of ['data:image/jpeg;base64,'+good,good.slice(0,40)+'\n'+good.slice(40),good.replace(/=+$/,''),good.replaceAll('/','_'),good+'AAAA=',[good],7])
  assert.equal(read(turn({phoneFile:{format:'image/jpeg',data}})),null,String(data).slice(0,30));
});
