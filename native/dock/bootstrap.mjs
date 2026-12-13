import {installPixelDock} from './pixel-assist.mjs';
import {createSessionProbe} from './session-probe.mjs';
import {fetchStudioBrains} from './brain-catalog.mjs';

const status = document.getElementById('status');
try {
  const probe = createSessionProbe();
  const stop = installPixelDock({output: status, beforeSubmit: probe.check, notificationBinding: probe.notificationBinding});
  let timer, gone = false;
  async function update() {
    const ready = await probe.check();
    if (gone) return;
    window.kingmakerPixelReady = ready;
    timer = setTimeout(update, window.kingmakerPixelReady ? 7000 : 4000);
  }
  window.kingmakerPixelReady = false;
  window.kingmakerPixelBrainSelection = true;
  window.kingmakerPixelBrains = async()=>window.kingmakerPixelReady===true&&await probe.check()
      ? fetchStudioBrains(location.origin) : [];
  update();
  window.addEventListener('pagehide', () => { gone = true; probe.close(); clearTimeout(timer); stop(); }, {once:true});
} catch {
  status.textContent = 'Open this dock through the paired HTTPS Kingmaker host.';
}
