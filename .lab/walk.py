#!/usr/bin/env python3
"""Walks through Ronin Home on a real Android and keeps a picture and a list of everything on screen for each step."""
import json, os, re, subprocess, sys, time, xml.etree.ElementTree as ET
OUT = os.environ['OUT']; PIC = OUT + '/pictures'; os.makedirs(PIC, exist_ok=True)
P = 'org.ronininc.home.test'; HOME = P + '/org.ronininc.home.MainActivity'; SET = P + '/org.ronininc.home.SettingsActivity'; IME = P + '/org.ronininc.input.RoninInputMethodService'
steps, n = [], 0
def sh(*a, t=40):
    r = subprocess.run(['adb', 'shell', *a], capture_output=True, text=True, timeout=t); return (r.stdout + r.stderr).replace('\r', '')
def tree(*more):
    for _ in range(4):
        r = subprocess.run(['adb', 'exec-out', 'uiautomator', 'dump', *more, '/dev/tty'], capture_output=True, timeout=60).stdout.decode('utf8', 'replace'); m = re.search(r'<\?xml.*</(hierarchy|displays)>', r, re.S)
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
        r['front'] = front(); r['seconds'] = round(time.time() - t, 1); r['crashed'] = f'Process: {P}' in sh('logcat', '-d', '-s', 'AndroidRuntime:E'); steps.append(r); print(json.dumps(r, ensure_ascii=False)[:900], flush=True)
    return deco
size = list(map(int, re.findall(r'\d+', sh('wm', 'size').split(':')[-1])))[:2]; W, H = size
def home(): sh('input', 'keyevent', 'KEYCODE_HOME'); time.sleep(2)
def swipe(a, b, y=.45, ms=220): sh('input', 'swipe', str(int(W * a)), str(int(H * y)), str(int(W * b)), str(int(H * y)), str(ms)); time.sleep(1.6)
def turn(k): sh('settings', 'put', 'system', 'accelerometer_rotation', '0'); sh('settings', 'put', 'system', 'user_rotation', str(k)); time.sleep(2.5)

NODE = 'Choose a widget for your home node'; OWN = 'com.google.android.apps.nexuslauncher/.NexusLauncherActivity'
def up(): sh('input', 'swipe', str(W // 2), str(int(H * .72)), str(W // 2), str(int(H * .32)), '260'); time.sleep(2.5)
def field(): return next((x['text'] for x in nodes() if x['cls'] == 'EditText'), None)
def wide(): return min(W, H) * 160 / int(re.findall(r'\d+', sh('wm', 'density'))[-1]) >= 600
@step('make it the Home app and go home')
def _():
    r = sh('cmd', 'package', 'set-home-activity', HOME); home(); time.sleep(6); shot('home'); return [r.strip(), P in front()] if P in front() else False
@step('how fast it opens')
def _():
    r = []
    for name, pkg, act, other in (('Ronin', P, HOME, OWN), ("the phone's own", OWN.split('/')[0], OWN, HOME)):
        sh('cmd', 'package', 'set-home-activity', other); home(); times = []
        for i in range(3): sh('am', 'force-stop', pkg); time.sleep(1); times += [int(x) for x in re.findall(r'TotalTime: (\d+)', sh('am', 'start', '-W', '-n', act))]; time.sleep(1.5)
        r.append([name, times])
    sh('cmd', 'package', 'set-home-activity', HOME); home(); return r if len(r[0][1]) == 3 and min(r[0][1]) > 0 else [False, r]
@step('first app page')
def _(): home(); swipe(.85, .15); ns = shot('page-1'); return [x['desc'] for x in ns if x['desc'].startswith('App page') or x['long']][:30]
@step('second app page')
def _(): swipe(.85, .15); shot('page-2'); return True
@step('turn the phone on an app page')
def _(): turn(1); shot('turned-default'); r = re.search(r'mCurrentRotation=(\S+)|rotation=(\d)', sh('dumpsys', 'window', 'displays')); turn(0); shot('turned-back'); return r and r.group(0)
@step('search: swipe up, type, Enter opens the first result')
def _():
    home(); swipe(.85, .15); up(); shot('search-open'); at = field(); sh('input', 'text', 'sett'); time.sleep(1.5); ns = shot('search-sett'); typed = field()
    sh('input', 'keyevent', 'KEYCODE_ENTER'); time.sleep(3); shot('search-enter'); f = front(); return [at, typed, f] if typed == 'sett' and P + '/org.ronininc.home.MainActivity' not in f else False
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
@step('hold an app and drop it where the dock was')
def _():
    home(); swipe(.85, .15); ns = nodes(); x = next((v for v in ns if v['long'] and v['pkg'] == P and 'Ronin' not in v['desc']), None); d = find('Open Phone', ns) or find('^Open ', ns)
    if not x or not d: return False
    (a, b), (c, e) = mid(x), mid(d); sh('input', 'draganddrop', str(a), str(b), str(c), str(e), '2600'); time.sleep(3); shot('dropped-where-the-dock-was'); f = front(); sh('input', 'keyevent', 'KEYCODE_BACK'); time.sleep(1); home(); return [x['desc'], f]
@step('a widget for the home computer card')
def _():
    def choose():
        for _i in range(6):
            ns = nodes(); y = next((v for w in ('^Analog', '^Digital', 'clock', 'Battery', 'Calendar', 'schedule') for v in ns if re.search(w, v['text'], re.I) and v['pkg'] == P), None)
            if y: return y
            sh('input', 'swipe', str(W // 2), str(int(H * .7)), str(W // 2), str(int(H * .4)), '500'); time.sleep(1)
    home(); tap(find(NODE)); time.sleep(2); ns = shot('widget-list'); r = ['list: ' + ', '.join(v['text'] for v in ns if v['pkg'] == P and v['cls'] == 'TextView')[:300]]
    if not find('^Choose a widget$', ns): return [False, 'no list', front()]
    y = choose(); tap(y); time.sleep(3); f = front(); ns = shot('widget-permission'); r += [y and y['text'], f]; yes = find('^(Create|Allow|OK)$', ns)
    if yes: tap(yes); time.sleep(4); shot('widget-allowed')
    home(); time.sleep(2); ns = shot('home-with-widget'); placed = bool(find('Edit widget', ns)) and not find('No node widget selected', ns); r.append('placed' if placed else 'not placed')
    tap(find('Edit widget', ns)); shot('widget-edit'); tap('Remove widget'); time.sleep(1); ns = shot('widget-removed'); gone = bool(find('No node widget selected', ns)); r.append('taken away again' if gone else 'still there')
    tap(find(NODE)); time.sleep(2); y = choose(); tap(y); time.sleep(3); f = front(); yes = find('^(Create|Allow|OK)$'); r.append('second time: ' + ('asked again' if yes else 'not asked again')); yes and (tap(yes), time.sleep(3)); home(); ns = shot('home-with-widget-again')
    return r if placed and gone and find('Edit widget', ns) else [False, r]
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
    if wide(): sh('am', 'start', '-n', SET); time.sleep(3); return 'a tablet always turns, no switch' if not find('Turn sideways') else False
    sh('am', 'force-stop', P); sh('am', 'start', '-n', SET); time.sleep(3); x = None
    for i in range(9):
        x = find('Turn sideways')
        if x: break
        sh('input', 'swipe', str(W // 2), str(int(H * .75)), str(W // 2), str(int(H * .35)), '500'); time.sleep(1)
    tap(x); shot('turn-switch'); home(); turn(1); shot('landscape-home'); sh('input', 'swipe', str(int(H * .8)), str(W // 2), str(int(H * .2)), str(W // 2), '220'); time.sleep(2); shot('landscape-page'); turn(3); shot('landscape-other-side'); turn(0); shot('upright-again'); return bool(x)
@step('the Ronin keyboard types into Ronin\'s own search')
def _():
    r = [sh('ime', 'enable', IME).strip()[-40:], sh('ime', 'set', IME).strip()[-40:]]; home(); swipe(.85, .15); up(); time.sleep(1); shot('keyboard'); keys = [x for x in nodes(tree('--windows')) if x['cls'] == 'TextView' and len(x['desc']) == 1 and x['b'][1] > H * .4]
    if keys: r.append('keys seen: ' + ''.join(k['desc'] for k in keys)); at = {k['desc'].lower(): mid(k) for k in keys}
    else:
        m = re.search(r'touchable region=SkRegion\(\((\d+),(\d+),(\d+),(\d+)\)', sh('dumpsys', 'window', 'InputMethod')); den = int(re.findall(r'\d+', sh('wm', 'density'))[-1]) / 160
        top = int(m.group(2)) if m else H - int(4 * 58 * den) - int(24 * den); r.append(['keyboard starts at', top, 'of', H]); at = {}
        for i, line in enumerate(('qwertyuiop', 'asdfghjkl')):
            pad = (15 * den if i else 0) + 6 * den
            for j, c in enumerate(line): at[c] = (int(pad + (j + .5) * (W - 2 * pad) / len(line)), int(top + 8 * den + (i + .5) * 58 * den))
    for c in 'set': sh('input', 'tap', *map(str, at[c])); time.sleep(.6)
    time.sleep(1); shot('keyboard-typed'); t = field(); r.append(t); return r if t and t.lower() == 'set' else [False, r]
@step('bigger text')
def _():
    sh('input', 'keyevent', 'KEYCODE_BACK'); r = []
    for s in ('1.3', '1.5', '2.0'):
        sh('settings', 'put', 'system', 'font_scale', s); time.sleep(2); home(); shot(f'text-{s}-home'); swipe(.85, .15); shot(f'text-{s}-page'); sh('am', 'start', '-n', SET); time.sleep(2.5); shot(f'text-{s}-settings'); r.append(s)
    sh('settings', 'put', 'system', 'font_scale', '1.0'); return r
@step('light and dark')
def _(): sh('cmd', 'uimode', 'night', 'yes'); home(); shot('night'); sh('cmd', 'uimode', 'night', 'no'); time.sleep(1); shot('day'); return True
@step('Android throws it out of memory and it comes back')
def _():
    home(); swipe(.85, .15); sh('am', 'start', '-n', 'com.android.settings/.Settings'); time.sleep(3); sh('am', 'kill', P); time.sleep(1); home(); shot('after-kill'); return front()
@step('smoothness and memory')
def _():
    r = []; other = 'com.google.android.apps.nexuslauncher'
    for name, pkg, act in (('Ronin', P, HOME), ("the phone's own", other, other + '/.NexusLauncherActivity')):
        sh('cmd', 'package', 'set-home-activity', act); home(); sh('dumpsys', 'gfxinfo', pkg, 'reset')
        for i in range(3): swipe(.85, .15); swipe(.15, .85)
        g = sh('dumpsys', 'gfxinfo', pkg); m = sh('dumpsys', 'meminfo', pkg); r.append([name, re.findall(r'(Total frames rendered: \d+|Janky frames: [^\n]+|\d+th percentile: \d+ms)', g)[:8], re.findall(r'TOTAL PSS:\s+\d+', m)])
    sh('cmd', 'package', 'set-home-activity', HOME); home(); return r
json.dump(steps, open(OUT + '/steps.json', 'w'), indent=1, ensure_ascii=False)
bad = [s['step'] for s in steps if not s['ok'] or s['crashed'] or (isinstance(s['found'], list) and s['found'][:1] == [False])]; print('not as it should be:', bad or 'nothing'); sys.exit(1 if bad else 0)
