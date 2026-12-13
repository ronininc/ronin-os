import { createPairedDeviceBrowserClient } from './paired-device-browser-client.mjs';

export function installPixelDock({client = createPairedDeviceBrowserClient(), output, beforeSubmit = async () => true, notificationBinding = async () => null, getWait = ms => new Promise(r => setTimeout(r, ms))} = {}) {
    if (location.protocol !== 'https:' || location.pathname !== '/pixel-assist' || !output)
        throw new Error('Use the paired Kingmaker HTTPS dock');
    let running = false;
    let live = true;
    const write = text => { if (live) output.textContent = text; };
    const run = async (post, allowed) => {
        if (!live || running) return false;
        running = true;
        write('Asking Kingmaker on the Studio…');
        try {
            if (!await allowed() || !live) { write('Studio pairing is not ready. Nothing sent.'); return false; }
            const result = await post();
            if (!result.ok) { write(result.status === 401 || result.status === 403 ? 'Sign in and pair this phone with the Studio.' : 'Studio did not accept the request. Check the private mesh.'); return false; }
            for (let i = 0; i < 24 && live; i++) {
                const next = await client.readJob(result.jobId);
                if (!next.ok) { write('Could not read that receipt. No new request was sent.'); return false; }
                if (next.answer !== null) { write(next.servedBy ? 'Answered by '+next.servedBy+'\n\n'+next.answer : next.answer); return true; }
                if (['denied','rejected','failed','cancelled'].includes(next.status)) { write('Kingmaker stopped this request: ' + next.status); return false; }
                await getWait(650);
            }
            write('Still waiting for the Studio. No new request was sent.');
        } catch { write('Private Studio route unavailable. No cloud fallback.'); }
        finally { running = false; }
        return false;
    };
    const submit=(brief,requestId,brainId)=>run(
        ()=>brainId ? client.submitBrainDraft({brief,requestId,brainId}) : client.submitDraft({kind:'scope-draft',brief,requestId}),
        beforeSubmit);
    const notification=(excerpt,direction,requestId,expected)=>run(
        ()=>client.submitNotificationDraft({excerpt,direction,requestId},expected),
        async()=>typeof expected==='string' && expected===await notificationBinding());
    Object.defineProperty(window,'kingmakerPixelSubmit',{value:submit,configurable:true});
    Object.defineProperty(window,'kingmakerPixelNotificationBinding',{value:notificationBinding,configurable:true});
    Object.defineProperty(window,'kingmakerPixelSubmitNotification',{value:notification,configurable:true});
    return () => {
      live=false;client.close();
      if(window.kingmakerPixelSubmit===submit)delete window.kingmakerPixelSubmit;
      if(window.kingmakerPixelNotificationBinding===notificationBinding)delete window.kingmakerPixelNotificationBinding;
      if(window.kingmakerPixelSubmitNotification===notification)delete window.kingmakerPixelSubmitNotification;
    };
}
