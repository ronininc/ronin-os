/** This endpoint must be offered by the account-scoped host, not the legacy phone cookie. */
export function createSessionProbe({pageUrl=globalThis.location?.href, fetchImpl=globalThis.fetch?.bind(globalThis)}={}) {
  const page=new URL(pageUrl);
  if(page.protocol!=='https:'||page.pathname!=='/pixel-assist'||page.username||page.password) throw new Error('Private Kingmaker HTTPS dock required');
  const target=new URL('/api/paired-device/session',page.origin).href;
  let active=true;
  let current;
  const fetchStatus=async()=>{
    if(!active)return false;
    try{
      const response=await fetchImpl(target,{
        method:'GET',mode:'same-origin',credentials:'same-origin',redirect:'error',cache:'no-store',
        referrerPolicy:'no-referrer',signal:AbortSignal.timeout(2500),headers:{accept:'application/json'}
      });
      if(!active||response.status!==200||response.redirected||(response.url&&response.url!==target)||
         !/^application\/json(?:;|$)/i.test(response.headers.get('content-type')||''))return false;
      const reader=response.body?.getReader();
      if(!reader)return false;
      const parts=[];
      let bytes=0;
      try{
        for(;;){
          const item=await reader.read();
          if(item.done)break;
          bytes+=item.value.length;
          if(bytes>1024){await reader.cancel();return false;}
          parts.push(item.value);
        }
      }finally{reader.releaseLock();}
      const merged=new Uint8Array(bytes);
      let offset=0;
      for(const part of parts){merged.set(part,offset);offset+=part.length;}
      const state=JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(merged));
      if (!active || !state || state.product!=='kingmaker' || state.paired!==true || state.authenticated!==true) return false;
      const binding=state.notificationDraftBinding;
      return { binding: typeof binding==='string' && /^[A-Za-z0-9_-]{22,96}$/.test(binding) ? binding : null };
    }catch{return false;}
  };
  const read=()=>{if(!active)return Promise.resolve(false);if(!current)current=fetchStatus().finally(()=>{current=null;});return current;};
  return Object.freeze({
    check:async()=>!!await read(),
    notificationBinding:async()=>{const state=await read();return active && state ? state.binding : null;},
    close:()=>{active=false;}
  });
}
