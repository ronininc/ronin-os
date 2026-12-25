#!/usr/bin/env python3
"""Hands and eyes on a real Android: tap, swipe, read the screen, take a picture. Used by walk.py and pictures.py."""
import json, os, re, subprocess, sys, time, xml.etree.ElementTree as ET
OUT = os.environ['OUT']; PIC = OUT + '/pictures'; os.makedirs(PIC, exist_ok=True)
P = os.environ.get('APP', 'org.ronininc.home.test'); HOME = P + '/org.ronininc.home.MainActivity'; SET = P + '/org.ronininc.home.SettingsActivity'; IME = P + '/org.ronininc.input.RoninInputMethodService'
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
def top():
    """The program that Android itself calls the one in front, also while nothing on the screen can be read."""
    m = re.search(r'topResumedActivity=ActivityRecord\{\S+ \S+ (\S+)', sh('dumpsys', 'activity', 'activities')); return m.group(1).rstrip('}') if m else '?'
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
def own_page(name):
    """Newer clocks ask for their face before the widget stands on Home."""
    for _i in range(3):
        if P in front(): return 'no page of its own' if not _i else 'chose on its own page'
        sh('input', 'tap', str(W // 2) if not wide() else str(int(W * .22)), str(int(H * (.3 if not wide() else .45)))); time.sleep(3); shot(name)
    return 'still on ' + front()
def ronin_keyboard():
    """The test phones claim a keyboard with real keys. Android then hides every keyboard on the screen, unless this setting is on."""
    was = sh('settings', 'get', 'secure', 'show_ime_with_hard_keyboard').strip(); sh('settings', 'put', 'secure', 'show_ime_with_hard_keyboard', '1')
    r = ['a screen keyboard beside one with keys was ' + was, sh('ime', 'enable', IME).strip()[-40:], sh('ime', 'set', IME).strip()[-40:]]; time.sleep(2); return r
def keys(r):
    """Where each letter of the Ronin keyboard stands: read from the screen, or reckoned from its own sizes."""
    seen = [x for x in nodes(tree('--windows')) if x['cls'] == 'TextView' and len(x['desc']) == 1 and x['b'][1] > H * .4]
    if seen: r.append('keys seen: ' + ''.join(k['desc'] for k in seen)); return {k['desc'].lower(): mid(k) for k in seen}
    m = re.search(r'touchable region=SkRegion\(\((\d+),(\d+),(\d+),(\d+)\)', sh('dumpsys', 'window', 'InputMethod')); den = int(re.findall(r'\d+', sh('wm', 'density'))[-1]) / 160
    top = int(m.group(2)) if m else H - int(4 * 58 * den) - int(24 * den); r.append(['keyboard starts at', top, 'of', H]); at = {}
    for i, line in enumerate(('qwertyuiop', 'asdfghjkl', 'zxcvbnm')):
        pad = ((0, 15, 0)[i] + 6) * den; each = (W - 2 * pad) / (len(line) if i < 2 else 9.7); first = pad + (0 if i < 2 else 1.35 * each)
        for j, c in enumerate(line): at[c] = (int(first + (j + .5) * each), int(top + 8 * den + (i + .5) * 58 * den))
    return at
