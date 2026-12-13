// Paired browser client shared by Android and desktop. Host ingress owns login,
// Headscale peer verification, anti-CSRF and scoped enrollment. This client cannot
// enroll a phone or turn the legacy single-owner companion into a tenant session.
const endpoint = '/api/paired-device/jobs';
import {brainId,brainLabel} from './brain-catalog.mjs';
const notificationEndpoint = '/api/paired-device/notification-drafts';
const id = x => typeof x === 'string' && /^[a-zA-Z0-9_-]{1,96}$/.test(x);
const record = x => x && typeof x === 'object' && !Array.isArray(x);
const verdict = value => typeof value === 'string' && /^[a-z][a-z_-]{0,47}$/i.test(value);
const fail = (status, code) => Object.freeze({ ok: false, status, code });

const MAX_RESPONSE_BYTES = 128 * 1024; // Allows JSON escaping of the 16K answer.
async function boundedJson(response, maxBytes = MAX_RESPONSE_BYTES) {
  if (!/^application\/json(?:\s*;|$)/i.test(response.headers.get('content-type') ?? '')) return null;
  if (Number(response.headers.get('content-length')) > maxBytes) return null;
  const reader = response.body?.getReader();
  if (!reader) return null;
  const decoder = new TextDecoder('utf-8', { fatal: true });
  let size = 0, text = '';
  try {
    for (;;) {
      const { value, done } = await reader.read();
      if (done) return JSON.parse(text + decoder.decode());
      size += value.byteLength;
      if (size > maxBytes) { void reader.cancel().catch(() => {}); return null; }
      text += decoder.decode(value, { stream: true });
    }
  } catch { return null; } finally { reader.releaseLock(); }
}

export function createPairedDeviceBrowserClient({
  pageUrl = globalThis.location?.href,
  fetchImpl = globalThis.fetch?.bind(globalThis),
} = {}) {
  let base;
  try { base = new URL(pageUrl); } catch { throw new TypeError('Open Kingmaker in its secure browser session'); }
  if (base.protocol !== 'https:' || base.username || base.password || typeof fetchImpl !== 'function') {
    throw new TypeError('Open Kingmaker in its secure browser session');
  }
  const origin = base.origin;
  let active = true;
  const close = () => { active = false; };
  const wrongSession = () => fail(401, 'paired_sign_in_required');

  async function send(path, method, body, expectedId, binding = null) {
    if (!active) return wrongSession();
    const target = new URL(path, origin).href;
    let response;
    try {
      response = await fetchImpl(target, {
        method, mode: 'same-origin', credentials: 'same-origin', redirect: 'error',
        cache: 'no-store', referrerPolicy: 'no-referrer', signal: AbortSignal.timeout(10_000),
        headers: body ? { accept: 'application/json', 'content-type': 'application/json', ...(binding ? {'x-ronin-notification-binding': binding} : {}) } : { accept: 'application/json' },
        ...(body ? { body: JSON.stringify(body) } : {}),
      });
    } catch { return active ? fail(0, 'private_host_unreachable') : wrongSession(); }
    if (!active) return wrongSession();
    if (response.redirected || (response.url && response.url !== target)) return fail(0, 'unexpected_response');
    if (response.status === 401) { close(); return wrongSession(); }
    if (response.status === 403) {
      // A mutation's policy denial need not mean the account is no longer valid.
      const detail = await boundedJson(response, 512);
      if (detail?.error === 'device_not_paired_for_account') close();
      return fail(403, 'not_authorized');
    }
    if (response.status === 404) return fail(404, 'not_available');
    if (response.status !== (method === 'POST' ? 202 : 200)) return fail(response.status, 'unexpected_response');
    const data = await boundedJson(response);
    if (!active) return wrongSession();
    if (!record(data) || !id(data.jobId) || !verdict(data.status) ||
        (expectedId != null && data.jobId !== expectedId) ||
        (method === 'GET' && data.answer !== null && (typeof data.answer !== 'string' || data.answer.length > 16000))) {
      return fail(response.status, 'unexpected_response');
    }
    return Object.freeze({ ok: true, jobId: data.jobId, status: data.status, ...(method === 'GET' ? { answer: data.answer, ...(brainLabel(data.servedBy)?{servedBy:data.servedBy}:{}) } : {}) });
  }

  return Object.freeze({
    submitDraft(input) {
      if (!record(input) || Object.keys(input).sort().join(',') !== 'brief,kind,requestId' ||
          !id(input.requestId) || !id(input.kind) || typeof input.brief !== 'string' ||
          !input.brief.trim() || input.brief.length > 2400) return Promise.resolve(fail(400, 'invalid_draft_request'));
      return send(endpoint, 'POST', { kind: input.kind, requestId: input.requestId, brief: input.brief });
    },
    submitBrainDraft(input) {
      if(!record(input)||Object.keys(input).sort().join(',')!=='brainId,brief,requestId'||
          !brainId(input.brainId)||!id(input.requestId)||typeof input.brief!=='string'||
          !input.brief.trim()||input.brief.length>2400)return Promise.resolve(fail(400,'invalid_brain_request'));
      return send('/api/paired-device/brain-jobs','POST',input);
    },
    submitNotificationDraft(input, binding) {
      if (!record(input) || Object.keys(input).sort().join(',') !== 'direction,excerpt,requestId' ||
          !id(input.requestId) || typeof input.direction !== 'string' || !input.direction.trim() || input.direction.length>480 ||
          typeof input.excerpt !== 'string' || !input.excerpt.trim() || input.excerpt.length>900 ||
          typeof binding !== 'string' || !/^[A-Za-z0-9_-]{22,96}$/.test(binding))
        return Promise.resolve(fail(400, 'invalid_notification_draft'));
      return send(notificationEndpoint,'POST',{requestId:input.requestId,direction:input.direction,excerpt:input.excerpt},null,binding);
    },
    readJob(jobId) {
      if (!id(jobId)) return Promise.resolve(fail(400, 'invalid_job_id'));
      return send(endpoint + '/' + jobId, 'GET', null, jobId);
    },
    close,
  });
}
