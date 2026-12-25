#!/usr/bin/env python3
"""Apps that Android keeps out of its ordinary list, on a real Android: those of a work profile, a second copy of an app, and from Android 15 on an archived one."""
from phone import *
SHELF = 'org.example.app'; APK = 'review/ronin-home-local/build/example.apk'; API = int(sh('getprop', 'ro.build.version.sdk'))
def host(*a, t=120): r = subprocess.run(['adb', *a], capture_output=True, text=True, timeout=t); return (r.stdout + r.stderr).replace('\r', '').strip()[-400:]
def who():
    """User and program that Android calls the one in front."""
    m = re.search(r'topResumedActivity=ActivityRecord\{\S+ (u\d+) (\S+)', sh('dumpsys', 'activity', 'activities')); return m.group(1) + ' ' + m.group(2).rstrip('}') if m else '?'
def seen(name, ns): return next((x for x in ns if x['long'] and x['pkg'] == P and x['desc'] == name), None)
def tile(name, wait=1):
    """The app's tile, looked for page by page as a finger would. It stays on that page."""
    for _i in range(wait):
        home(); dots = len([x for x in nodes() if re.match('App page', x['desc'])])
        for p in range(max(1, dots)):
            swipe(.85, .15); x = seen(name, nodes())
            if x: return dict(x, page=p + 1)
        time.sleep(2)
def opened(want, t=25):
    w = '?'
    for _i in range(t):
        w = who()
        if re.search(want, w): return w
        time.sleep(1)
    return w
@step('make it the Home app')
def _(): r = sh('cmd', 'package', 'set-home-activity', HOME); home(); time.sleep(5); shot('home'); return [r.strip(), P in front(), 'Android API', API] if P in front() else False
@step('a work profile, and an app that comes into it while Home is in sight')
def _():
    global U
    said = sh('pm', 'create-user', '--profileOf', '0', '--managed', 'Work'); m = re.search(r'id (\d+)', said); U = m.group(1) if m else None
    if not U: return [False, said]
    r = [said.strip(), sh('am', 'start-user', '-w', U, t=120).strip()]; time.sleep(5); home(); swipe(.85, .15); before = who()
    r += [sh('pm', 'install-existing', '--user', U, 'com.android.chrome').strip()]; time.sleep(4); after = who(); x = tile('Work Chrome', 3); shot('work-tile'); own = tile('Chrome'); shot('own-tile')
    return r + [before, after, 'Work Chrome on page %s, Chrome on page %s' % (x['page'], own['page'])] if x and own else [False, r, [y['desc'] for y in nodes() if y['long']]]
@step('it opens in its own profile, the other copy in the owner\'s')
def _():
    r = []
    for name, want in (('Work Chrome', 'u' + U + ' com.android.chrome'), ('Chrome', 'u0 com.android.chrome')): tap(tile(name)); w = opened(want); shot('opened-' + name.replace(' ', '-').lower()); r.append([name, w])
    home(); return r if ('u' + U + ' ') in r[0][1] and 'u0 ' in r[1][1] and all('chrome' in x[1] for x in r) else [False, r]
@step('holding it: App info of that copy, and no Delete')
def _():
    x = tile('Work Chrome'); tap(x, 900); ns = shot('work-menu'); says = [y['text'] for y in ns if y['text']]; info = find('^App info', ns); no = find('^Delete app', ns)
    if info: tap(info)
    w = opened('settings', 15); time.sleep(2); page = [y['text'] for y in shot('work-info') if y['text']][:14]; home(); return [says, w, page] if info and not no and 'settings' in w and any('Chrome' in t for t in page) else [False, says, w, page]
@step('both copies can be chosen and told apart')
def _():
    sh('am', 'start', '-n', SET); time.sleep(3); tap('^Favorites home'); time.sleep(1); got = set()
    for i in range(6):
        ns = nodes(); got |= {y['text'].replace('\u25cf', '').strip() for y in ns if y['cls'] == 'CheckedTextView' and 'Chrome' in y['text']}
        if len(got) > 1: break
        sh('input', 'swipe', str(W // 2), str(int(H * .65)), str(W // 2), str(int(H * .4)), '400'); time.sleep(1)
    shot('choose'); sh('input', 'keyevent', 'KEYCODE_BACK'); home(); return sorted(got) if len(got) > 1 else [False, sorted(got)]
@step('search finds both')
def _():
    home(); up(); sh('input', 'text', 'chrome'); time.sleep(2); ns = shot('search-chrome'); got = sorted({y['desc'] for y in ns if y['long'] and 'Chrome' in y['desc']}); sh('input', 'keyevent', 'KEYCODE_ENTER'); w = opened('chrome', 12); home(); return [got, 'Enter opens', w] if got == ['Chrome', 'Work Chrome'] and w.startswith('u0') else [False, got, w]
@step('the work profile is asleep')
def _():
    r = [sh('am', 'stop-user', '-w', '-f', U, t=120).strip()]; time.sleep(3); x = tile('Work Chrome'); shot('asleep')
    if x: tap(x); time.sleep(4); r.append(['tapped', who(), front(), [y['text'] for y in shot('asleep-tapped') if y['text']][:10]])
    else: r.append('no tile while it is stopped')
    home(); return r if P in front() else [False, r]
@step('the work profile is taken away')
def _(): r = sh('pm', 'remove-user', U, t=90).strip(); time.sleep(4); home(); time.sleep(1); x = tile('Work Chrome'); shot('without-work'); return [r, 'its tiles are gone'] if not x and tile('Chrome') else [False, r, x]
if API >= 35:
    @step('an app from the store')
    def _(): r = host('install', '-i', 'com.android.vending', APK); x = tile('Example app', 3); shot('example'); tap(x); w = opened('org.example'); home(); return [r, x and x['page'], w] if x and 'org.example' in w else [False, r, x, w]
    @step('Android archives it: it stays in its place, with the sign')
    def _():
        global WAS
        WAS = tile('Example app'); r = sh('pm', 'archive', SHELF, t=90).strip(); time.sleep(4); there = [y['desc'] for y in nodes() if y['long'] and 'Example' in y['desc']]; shot('archived-in-sight'); x = tile('Example app, archived', 2); ns = shot('archived')
        return [r, 'without leaving the page: ' + str(there), x['page'], x['b'] == WAS['b']] if x and x['b'] == WAS['b'] and x['page'] == WAS['page'] else [False, r, there, x, WAS, sh('dumpsys', 'package', SHELF)[-600:]]
    @step('a tap leads to Restore')
    def _(): tap(tile('Example app, archived')); w = opened('settings', 12); ns = shot('restore'); b = find('^Restore$', ns); says = [y['text'] for y in ns if y['text']][:14]; home(); return [w, says] if b and 'settings' in w else [False, w, says]
    @step('and it can be deleted for good')
    def _():
        tap(tile('Example app, archived'), 900); ns = shot('archived-menu'); says = [y['text'] for y in ns if y['text']]; d = find('^Delete app$', ns)
        if d: tap(d); time.sleep(3)
        ask = shot('archived-delete'); q = [y['text'] for y in ask if y['text']]; w = front(); ok = find('^(OK|Uninstall|Delete)$', ask)
        if ok: tap(ok); time.sleep(5)
        home(); gone = not tile('Example app, archived') and not tile('Example app'); shot('deleted'); return [says, q, w, 'gone'] if ok and gone else [False, says, q, w, 'gone' if gone else 'still there']
    @step('it comes back from the store')
    def _(): r = [host('install', '-i', 'com.android.vending', APK), sh('pm', 'archive', SHELF, t=90).strip()]; a = tile('Example app, archived', 2); r.append(host('install', '-r', '-i', 'com.android.vending', APK)); x = tile('Example app', 3); y = tile('Example app, archived'); shot('back'); return r if a and x and not y else [False, r, a, x, y]
json.dump(steps, open(OUT + '/steps.json', 'w'), indent=1, ensure_ascii=False)
bad = [s['step'] for s in steps if not s['ok'] or s['crashed'] or (isinstance(s['found'], list) and s['found'][:1] == [False])]; print(f'{len(steps) - len(bad)} of {len(steps)} steps right; not as it should be:', bad or 'nothing'); sys.exit(1 if bad else 0)
