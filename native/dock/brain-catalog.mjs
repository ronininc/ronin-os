// A transport description, not an authority: only publish models the signed
// Studio router authorizes for this verified Launcher tenant and device.
export const brainId = v => typeof v==='string' && /^[A-Za-z0-9_-]{1,64}$/.test(v);
export const brainLabel = v => typeof v==='string' && v.length<=64 && !!v.trim() && !/[\p{Cc}\p{Cf}]/u.test(v);
export function verifiedBrains(rows) {
 if(!Array.isArray(rows))return [];
 const out=new Map();
 for(const row of rows.slice(0,24)){
  if(!brainId(row?.id)||!brainLabel(row.label)||!['local','cloud'].includes(row.kind))continue;
  if(!out.has(row.id))out.set(row.id,{id:row.id,label:row.label,kind:row.kind});
 }
 return [...out.values()];
}
export async function readSmallJson(body,max=8000){
 const reader=body?.getReader();
 if(!reader)return null;
 const dec=new TextDecoder('utf-8',{fatal:true});
 let data='', size=0;
 try{
  for(;;){
   const item=await reader.read();
   if(item.done)return JSON.parse(data+dec.decode());
   size+=item.value.byteLength;
   if(size>max){void reader.cancel().catch(()=>{});return null;}
   data+=dec.decode(item.value,{stream:true});
  }
 }catch{return null;}finally{reader.releaseLock();}
}
export async function fetchStudioBrains(origin,fetchImpl=globalThis.fetch?.bind(globalThis)){
 try{
  const base=new URL(origin);
  if(base.protocol!=='https:'||base.origin!==origin)return [];
  const target=origin+'/api/paired-device/brains';
  const resp=await fetchImpl(target,{method:'GET',mode:'same-origin',credentials:'same-origin',redirect:'error',cache:'no-store',signal:AbortSignal.timeout(2500)});
  if(resp.status!==200||resp.redirected||(resp.url&&resp.url!==target)||!/^application\/json(?:;|$)/i.test(resp.headers.get('content-type')??''))return [];
  const data=await readSmallJson(resp.body);
  return data?.selection===true?verifiedBrains(data.brains):[];
 }catch{return [];}
}
