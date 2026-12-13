import {createHmac,timingSafeEqual} from 'node:crypto';

// Adapter for the private Kingmaker host. The injected resolver must use the
// same authoritative session, membership and mesh peer checks as paired jobs.
export function notificationDraftRoute({origin,key,resolveAuthorizedSession,commitDraft}){
  const allowedOrigin=new URL(origin);
  if(allowedOrigin.protocol!=='https:'||allowedOrigin.origin!==origin||!Buffer.isBuffer(key)||key.length<32)
    throw new TypeError('A private HTTPS origin and server-owned binding key are required');
  const id=x=>typeof x==='string'&&/^[A-Za-z0-9_-]{1,96}$/.test(x);
  const valid=actor=>actor?.emailVerified===true&&actor?.membershipActive===true&&actor?.meshPeerVerified===true&&
    actor?.deviceEnrolled===true&&[actor.accountId,actor.tenantId,actor.deviceId,actor.sessionVersion].every(id);
  const bindingFor=actor=>valid(actor)?createHmac('sha256',key)
    .update(JSON.stringify(['notification-draft-v1',actor.tenantId,actor.accountId,actor.deviceId,actor.sessionVersion]))
    .digest('base64url'):null;
  const response=(status,data)=>new Response(JSON.stringify(data),{status,headers:{'content-type':'application/json','cache-control':'no-store'}});
  async function body(req){
    if(!/^application\/json(?:\s*;|$)/i.test(req.headers.get('content-type')||''))return null;
    const reader=req.body?.getReader();if(!reader)return null;
    const dec=new TextDecoder('utf-8',{fatal:true});let size=0,text='';
    try{
      for(;;){
        const x=await reader.read();
        if(x.done)return JSON.parse(text+dec.decode());
        size+=x.value.byteLength;
        if(size>8192){void reader.cancel().catch(()=>{});return null;}
        text+=dec.decode(x.value,{stream:true});
      }
    }catch{return null;}finally{reader.releaseLock();}
  }
  const post=async req=>{
    const expected=new URL('/api/paired-device/notification-drafts',origin).href;
    if(req.method!=='POST'||req.url!==expected||req.headers.get('origin')!==origin||
       ![null,'same-origin'].includes(req.headers.get('sec-fetch-site')))return response(403,{error:'wrong_origin'});
    const actor=await resolveAuthorizedSession(req);
    const serverBinding=bindingFor(actor), clientBinding=req.headers.get('x-ronin-notification-binding')||'';
    if(!serverBinding||!/^[A-Za-z0-9_-]{43}$/.test(clientBinding)||
        !timingSafeEqual(Buffer.from(clientBinding),Buffer.from(serverBinding)))return response(403,{error:'wrong_pairing'});
    const input=await body(req);
    if(!input||typeof input!=='object'||Object.keys(input).sort().join(',')!=='direction,excerpt,requestId'||
        !id(input.requestId)||typeof input.excerpt!=='string'||!input.excerpt.trim()||input.excerpt.length>900||
        typeof input.direction!=='string'||!input.direction.trim()||input.direction.length>480)
       return response(400,{error:'invalid_notification_context'});
    // commitDraft must atomically recheck sessionVersion, device and tenant, and
    // deduplicate requestId under that scope before any insert. It may only
    // create a draft, not dispatch tools or send an Instagram message.
    const receipt=await commitDraft({
      scope:{tenantId:actor.tenantId,accountId:actor.accountId,deviceId:actor.deviceId,sessionVersion:actor.sessionVersion},
      requestId:input.requestId, kind:'scope-draft', executionAllowed:false,
      userDirection:input.direction, untrustedSource:{type:'instagram-notification',text:input.excerpt}
    });
    if(!receipt||!id(receipt.jobId))return response(403,{error:'draft_not_accepted'});
    return response(202,{jobId:receipt.jobId,status:'accepted'});
  };
  return Object.freeze({bindingFor,post});
}
