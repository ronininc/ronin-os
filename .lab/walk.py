#!/usr/bin/env python3
"""Walks through Ronin Home on a real Android and keeps a picture and a list of everything on screen for each step."""
import json, os, re, subprocess, sys, time, xml.etree.ElementTree as ET
OUT = os.environ['OUT']; PIC = OUT + '/pictures'; os.makedirs(PIC, exist_ok=True)
P = 'org.ronininc.home.test'; HOME = P + '/org.ronininc.home.MainActivity'; SET = P + '/org.ronininc.home.SettingsActivity'; IME = P + '/org.ronininc.input.RoninInputMethodService'
steps, n = [], 0
def sh(*a, t=40):
    r = subprocess.run(['adb', 'shell', *a], capture_output=True, text=True, timeout=t); return (r.stdout + r.stderr).replace('\r', '')
def tree():
    for _ in range(4):
        r = subprocess.run(['adb', 'exec-out', 'uiautomator', 'dump', '/dev/tty'], capture_output=True, timeout=60).stdout.decode('utf8', 'replace'); m = re.search(r'<\?xml.*</hierarchy>', r, re.S)
        if m:
            try: return ET.fromstring(m.group(0))
            except ET.ParseError: pass
        time.sleep(1)
    return None
def nodes(t=None):
    t = tree() if t is None else t; out = []
    for e in (t.iter('node') if t is not None else []):
        b = list(map(int, re.findall(r'-?\d+', e.get('bounds', '[0,0][0,0]')))); out.append(dict(text=e.get('text', ''), desc=e.get('content-desc', ''), cls=e.get('class', '').split('.')[-1], pkg=e.get('package', ''), click=e.get('clickable') == 'true', long=e.get('long-clickable') == 'true', focus=e.get('focused') == 'true', b=b))
    return out
def find(what, ns=None, exact=False):
    for x in (nodes() if ns is None else ns):
        for v in (x['text'], x['desc']):
            if v and (v == what if exact else re.search(what, v, re.I)): return x
def mid(x): b = x['b']; return (b[0] + b[2]) // 2, (b[1] + b[3]) // 2
def tap(x, hold=0):
    if isinstance(x, str): x = find(x)
    if not x: return None
    a, b = mid(x); sh('input', 'swipe', str(a), str(b), str(a), str(b), str(hold)) if hold else sh('input', 'tap', str(a), str(b)); time.sleep(1.2); return x
def front():
    m = re.search(r'mCurrentFocus=Window\{\S+ \S+ ([^}]+)\}', sh('dumpsys', 'window')); return m.group(1) if m else '?'
def shot(name):
    global n; n += 1; f = f'{n:02d}-{name}'
    open(f'{PIC}/{f}.png', 'wb').write(subprocess.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True, timeout=60).stdout); ns = nodes()
    open(f'{PIC}/{f}.txt', 'w').write('\n'.join(f"{x['b']} {x['cls']}{' tap' if x['click'] else ''}{' hold' if x['long'] else ''}{' focus' if x['focus'] else ''} | {x['text']} | {x['desc']}" for x in ns if x['text'] or x['desc'] or x['click'])); return ns
def step(name):
    def deco(f):
        t = time.time(); r = dict(step=name)
        try: r['found'] = f(); r['ok'] = r['found'] is not False
        except Exception as e: r['ok'] = False; r['error'] = f'{type(e).__name__}: {e}'
        r['front'] = front(); r['seconds'] = round(time.time() - t, 1); r['crashed'] = 'FATAL EXCEPTION' in sh('logcat', '-d', '-s', 'AndroidRuntime:E'); steps.append(r); print(json.dumps(r, ensure_ascii=False)[:900], flush=True)
    return deco
size = list(map(int, re.findall(r'\d+', sh('wm', 'size').split(':')[-1])))[:2]; W, H = size
def home(): sh('input', 'keyevent', 'KEYCODE_HOME'); time.sleep(2)
def swipe(a, b, y=.45, ms=220): sh('input', 'swipe', str(int(W * a)), str(int(H * y)), str(int(W * b)), str(int(H * y)), str(ms)); time.sleep(1.6)
def turn(k): sh('settings', 'put', 'system', 'accelerometer_rotation', '0'); sh('settings', 'put', 'system', 'user_rotation', str(k)); time.sleep(2.5)

@step('make it the Home app and go home')
def _():
    r = sh('cmd', 'package', 'set-home-activity', HOME); home(); shot('home'); return [r.strip(), P in front()] if P in front() else False
@step('how fast it opens')
def _(): sh('am', 'force-stop', P); return re.findall(r'(TotalTime|WaitTime): (\d+)', sh('am', 'start', '-W', '-n', HOME))
@step('first app page')
def _(): home(); swipe(.85, .15); ns = shot('page-1'); return [x['desc'] for x in ns if x['desc'].startswith('App page') or x['long']][:30]
@step('second app page')
def _(): swipe(.85, .15); shot('page-2'); return True
@step('turn the phone on an app page')
def _(): turn(1); shot('turned-default'); r = re.search(r'mCurrentRotation=(\S+)|rotation=(\d)', sh('dumpsys', 'window', 'displays')); turn(0); shot('turned-back'); return r and r.group(0)
@step('search')
def _():
    home(); swipe(.85, .15); x = tap('Search'); shot('search-open'); sh('input', 'text', 'set'); time.sleep(1.5); shot('search-set'); return bool(x)
@step('open the first result')
def _():
    x = next((v for v in nodes() if v['click'] and re.search('setting', v['text'] + v['desc'], re.I) and v['pkg'] == P), None); tap(x) if x else None; time.sleep(2); shot('search-opened'); return front()
@step('back home, trays')
def _():
    home(); ns = nodes(); r = []
    for e in ('left', 'right'):
        x = find(f'Unfold {e}', ns); r.append([e, bool(x)])
        if x: tap(x); shot(f'tray-{e}'); sh('input', 'keyevent', 'KEYCODE_BACK'); time.sleep(1)
    return r
@step('dock: every button opens its app')
def _():
    home(); r = []; names = [x['desc'] for x in nodes() if x['desc'].startswith('Open ')]
    for d in names: home(); x = find(re.escape(d)); tap(x); time.sleep(2.5); r.append([d, front()])
    return r
@step('recent apps')
def _(): sh('input', 'keyevent', 'KEYCODE_APP_SWITCH'); time.sleep(2.5); shot('recents'); home(); return True
@step('hold an app')
def _():
    home(); swipe(.85, .15); x = next((v for v in nodes() if v['long'] and v['pkg'] == P), None); tap(x, 900); shot('hold-app'); sh('input', 'keyevent', 'KEYCODE_BACK'); time.sleep(1); shot('after-hold'); return x and x['desc']
@step('last page: customize')
def _():
    home()
    for _i in range(12):
        swipe(.85, .15)
        if find('Customize page') is None and find('Customize', exact=False): break
    shot('customize'); return True
@step('settings, top to bottom')
def _():
    sh('am', 'start', '-n', SET); time.sleep(3); r = []
    for i in range(9):
        ns = shot(f'settings-{i + 1}'); t = [x['desc'] or x['text'] for x in ns if x['pkg'] == P]
        if r and t == r[-1]: break
        r.append(t); sh('input', 'swipe', str(W // 2), str(int(H * .8)), str(W // 2), str(int(H * .25)), '600'); time.sleep(1.2)
    return [len(x) for x in r]
@step('turning switched on')
def _():
    sh('am', 'force-stop', P); sh('am', 'start', '-n', SET); time.sleep(3); x = None
    for i in range(9):
        x = find('Turn sideways')
        if x: break
        sh('input', 'swipe', str(W // 2), str(int(H * .75)), str(W // 2), str(int(H * .35)), '500'); time.sleep(1)
    tap(x); shot('turn-switch'); home(); turn(1); shot('landscape-home'); sh('input', 'swipe', str(int(H * .8)), str(W // 2), str(int(H * .2)), str(W // 2), '220'); time.sleep(2); shot('landscape-page'); turn(3); shot('landscape-other-side'); turn(0); shot('upright-again'); return bool(x)
@step('Ronin keyboard')
def _():
    r = [sh('ime', 'enable', IME).strip(), sh('ime', 'set', IME).strip()]; home(); swipe(.85, .15); tap('Search'); time.sleep(2); shot('keyboard'); ns = nodes(); r.append([x['text'] or x['desc'] for x in ns if x['pkg'] == P][:60]); return r
@step('keyboard types')
def _():
    r = sh('dumpsys', 'window', 'InputMethod'); m = re.search(r'touchable region=SkRegion\(\(([\d,]+)\)|mFrame=\[?([\d,\-\[\] ]+)', r); shot('keyboard-2'); return m and m.group(0)
@step('bigger text')
def _():
    sh('input', 'keyevent', 'KEYCODE_BACK'); r = []
    for s in ('1.3', '2.0'):
        sh('settings', 'put', 'system', 'font_scale', s); time.sleep(2); home(); shot(f'text-{s}-home'); swipe(.85, .15); shot(f'text-{s}-page'); sh('am', 'start', '-n', SET); time.sleep(2.5); shot(f'text-{s}-settings'); r.append(s)
    sh('settings', 'put', 'system', 'font_scale', '1.0'); return r
@step('light and dark')
def _(): sh('cmd', 'uimode', 'night', 'yes'); home(); shot('night'); sh('cmd', 'uimode', 'night', 'no'); time.sleep(1); shot('day'); return True
@step('Android throws it out of memory and it comes back')
def _():
    home(); swipe(.85, .15); sh('am', 'start', '-n', 'com.android.settings/.Settings'); time.sleep(3); sh('am', 'kill', P); time.sleep(1); home(); shot('after-kill'); return front()
@step('smoothness and memory')
def _():
    sh('dumpsys', 'gfxinfo', P, 'reset'); home()
    for i in range(3): swipe(.85, .15); swipe(.15, .85)
    g = sh('dumpsys', 'gfxinfo', P); m = sh('dumpsys', 'meminfo', P); return [re.findall(r'(Total frames rendered: \d+|Janky frames: [^\n]+|\d+th percentile: \d+ms)', g)[:8], re.findall(r'TOTAL PSS:\s+\d+', m)]
json.dump(steps, open(OUT + '/steps.json', 'w'), indent=1, ensure_ascii=False)
bad = [s['step'] for s in steps if not s['ok'] or s['crashed']]; print('not as it should be:', bad or 'nothing'); sys.exit(1 if bad else 0)
