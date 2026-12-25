// What the phone sends when the owner talks with the camera open: the same
// four-key turn as a phone text file, with one picture in the file's place.
// The Studio's own route lives elsewhere; after it has authenticated the
// device it can read the body with this. See ../docs/look-and-talk.md.
export const pictureCapability='phone-picture-turn-v1';
export const maxPicture=8_000_000, maxPictureTurn=11_500_000;
const uuid=/^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/;
const png=Buffer.from([0x89,0x50,0x4e,0x47,0x0d,0x0a,0x1a,0x0a]);
const exact=(x,keys)=>x!==null&&typeof x==='object'&&!Array.isArray(x)&&Object.keys(x).sort().join()===keys;
/** The picture's own first bytes decide its type; null for anything else, or over 8 MB. */
export function pictureFormat(bytes){
 if(bytes.length<12||bytes.length>maxPicture)return null;
 if(bytes[0]===0xff&&bytes[1]===0xd8&&bytes[2]===0xff)return 'image/jpeg';
 return bytes.subarray(0,png.length).equals(png)?'image/png':null;
}
/** Null for anything but one brief with exactly one JPEG or PNG. */
export function readPictureTurn(raw){
 if(typeof raw!=='string'||Buffer.byteLength(raw,'utf8')>maxPictureTurn)return null;
 let turn;
 try{turn=JSON.parse(raw);}catch{return null;}
 if(!exact(turn,'phoneFile,prompt,requestId,workspace')||turn.workspace!=='ronin'||
    typeof turn.requestId!=='string'||!uuid.test(turn.requestId)||
    typeof turn.prompt!=='string'||!turn.prompt.trim()||Buffer.byteLength(turn.prompt,'utf8')>2400||
    !exact(turn.phoneFile,'data,format')||typeof turn.phoneFile.data!=='string')return null;
 const bytes=Buffer.from(turn.phoneFile.data,'base64'), format=pictureFormat(bytes);
 // Buffer.from skips what is not base64, so the text must be exactly what these bytes encode to.
 if(!format||format!==turn.phoneFile.format||bytes.toString('base64')!==turn.phoneFile.data)return null;
 return Object.freeze({requestId:turn.requestId,prompt:turn.prompt,picture:Object.freeze({format,bytes})});
}
