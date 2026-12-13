// Mount inside the signed Studio ingress, never as an open loopback proxy.
// resolveSession must read the product's account verifier and authenticated
// mesh transport identity. Do not synthesize either from request headers.
import {readFileSync} from 'node:fs';
import {brainId,verifiedBrains,readSmallJson} from './brain-catalog.mjs';
const display='/pixel-assist';
const api='/api/paired-device/';
const versionedAssets='/pixel-assist-assets/';
const assets=Object.freeze(Object.fromEntries(
  ['bootstrap.mjs','pixel-assist.mjs','session-probe.mjs','paired-device-browser-client.mjs','brain-catalog.mjs']
    .map(name=>[versionedAssets+name,readFileSync(new URL(name,import.meta.url),'utf8')])
));
const html='<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Kingmaker Studio</title><main><h1>Kingmaker Studio</h1><p id="status" role="status">Checking this device’s private Studio session…</p><script type="module" src="/pixel-assist-assets/bootstrap.mjs"></script></main></html>';
const policy={'cache-control':'no-store','x-content-type-options':'nosniff','referrer-policy':'no-referrer','x-robots-tag':'noindex',
 'content-security-policy':"default-src 'none'; script-src 'self'; connect-src 'self'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'"};
const send=(data,status,type)=>new Response(data,{status,headers:{...policy,'content-type':type}});
const json=(data,status)=>send(JSON.stringify(data),status,'application/json; charset=utf-8');
const validId=x=>typeof x==='string'&&/^[a-zA-Z0-9_-]{1,96}$/.test(x);
const exactJob=x=>/^\/api\/paired-device\/jobs\/[a-zA-Z0-9_-]{1,96}$/.test(x);
export function createStudioIngress({origin,installId,resolveSession,handleJob,handleNotificationDraft,notificationBinding,listBrains,dispatchBrain}){
  const configured=new URL(origin);
  if(configured.protocol!=='https:'||configured.origin!==origin||!validId(installId)||
    [resolveSession,handleJob].some(x=>typeof x!=='function')) throw new Error('Account-scoped private Studio ingress required');
  return async function route(request){
    const target=new URL(request.url), path=target.pathname;
    const asset=Object.hasOwn(assets,path), isJob=path===api+'jobs'||exactJob(path);
    const isSession=path===api+'session', isNotice=path===api+'notification-drafts';
    const isBrains=path===api+'brains', isBrainJob=path===api+'brain-jobs';
    if(!(path===display||asset||isJob||isSession||isNotice||isBrains||isBrainJob))return null;
    if(configured.origin!==target.origin||target.username||target.password||target.search||target.hash)return json({error:'not_found'},404);
    const get=path===display||asset||isSession||isBrains||exactJob(path);
    if(request.method!==(get?'GET':'POST'))return json({error:'method_not_allowed'},405);
    if(!get && (request.headers.get('origin')!==origin || !/^application\/json(?:;|$)/i.test(request.headers.get('content-type')??'')))
      return json({error:'same_origin_json_required'},403);
    try{
      const actor=await resolveSession(request);
      if(!actor||actor.product!=='kingmaker'||actor.installId!==installId||actor.transport!=='headscale'||
         actor.authenticated!==true||actor.emailVerified!==true||actor.meshPeerVerified!==true||
         actor.deviceEnrolled!==true||actor.membershipActive!==true||actor.sessionKind!=='launcher'||
         ![actor.tenantId,actor.accountId,actor.deviceId,actor.meshPeerId].every(validId))return json({error:'verified_device_pairing_required'},401);
      const scope=Object.freeze({tenantId:actor.tenantId,accountId:actor.accountId,deviceId:actor.deviceId,meshPeerId:actor.meshPeerId,installId});
      if(path===display)return send(html,200,'text/html; charset=utf-8');
      if(asset)return send(assets[path],200,'text/javascript; charset=utf-8');
      if(isSession){
        const binding=typeof notificationBinding==='function'?await notificationBinding(request,scope):null;
        return json({product:'kingmaker',paired:true,authenticated:true,...(
          typeof binding==='string'&&/^[A-Za-z0-9_-]{22,96}$/.test(binding)?{notificationDraftBinding:binding}:{}
        )},200);
      }
      if(isBrains||isBrainJob){
        if(typeof listBrains!=='function'||typeof dispatchBrain!=='function')return json({error:'brain_selection_unavailable'},404);
        const brains=verifiedBrains(await listBrains(scope));
        if(isBrains)return json({selection:true,brains},200);
        const body=await readSmallJson(request.body);
        if(!body||Object.keys(body).sort().join(',')!=='brainId,brief,requestId'||
            !brainId(body.brainId)||!validId(body.requestId)||typeof body.brief!=='string'||
            !body.brief.trim()||body.brief.length>2400) return json({error:'invalid_brain_request'},400);
        const brain=brains.find(x=>x.id===body.brainId);
        if(!brain)return json({error:'brain_not_allowed'},403);
        // The broker must record the actual responding brain and must not
        // silently substitute a different or external one.
        return (await dispatchBrain(request,scope,Object.freeze({brain:Object.freeze(brain),brief:body.brief,requestId:body.requestId})))
            ??json({error:'selected_brain_unavailable'},503);
      }
      // These are draft jobs; the Studio default is local-only. The host
      // router must enforce this context server-side, not in prompt text.
      if(isJob) return (await handleJob(request,scope,Object.freeze({localOnly:true})))??json({error:'not_found'},404);
      if(typeof handleNotificationDraft==='function')return (await handleNotificationDraft(request,scope))??json({error:'not_found'},404);
      return json({error:'not_found'},404);
    }catch{return json({error:'studio_dock_unavailable'},503);}
  };
}
