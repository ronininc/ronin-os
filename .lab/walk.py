#!/usr/bin/env python3
"""Walks through Ronin Home on a real Android and keeps a picture and a list of everything on screen for each step."""
from phone import *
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
@step('the wallpaper: with and without Ronin\'s own darkening')
def _():
    said = [l.strip()[:300] for l in sh('dumpsys', 'wallpaper').splitlines() if re.search('color', l, re.I)][:8]; sh('cmd', 'package', 'set-home-activity', OWN); home(); time.sleep(2); shot('own-launcher'); sh('cmd', 'package', 'set-home-activity', HOME); home(); time.sleep(1); return said or True
def another(t=30):
    """Which app came to the front, waiting for slow ones."""
    f = '?'
    for _i in range(t):
        f = front(); top = re.search(r'topResumedActivity=ActivityRecord\{\S+ \S+ (\S+)', sh('dumpsys', 'activity', 'activities')); f = f if '/' in f else top.group(1) if top else '?'
        if '/' in f and not f.startswith(P + '/'): return f
        time.sleep(1)
    return f
def names(ns): return [x['desc'] for x in ns if x['long'] and x['pkg'] == P and x['desc'] and not x['desc'].startswith('Favorite')]
@step('first app page')
def _():
    global one
    home(); swipe(.85, .15); one = names(shot('page-1')); return one if len(one) >= 6 else [False, one]
@step('second app page')
def _():
    dots = [x['desc'] for x in nodes() if re.match('App page', x['desc'])]; swipe(.85, .15); ns = shot('page-2'); two = names(ns)
    if len(dots) == 1: return 'only one page of apps, then Customize' if find('^Tap to customize$', ns) else [False, two]
    return two if two and not set(two) & set(one) else [False, two]
def turned(): m = re.search(r'mCurrentRotation=(\S+)', sh('dumpsys', 'window', 'displays')); return m.group(1) if m else '?'
def whole(ns):
    """Dock, search button and both handles stand on the screen, none of them cut off."""
    return [d for d in ('Open Phone', 'Open Messages', 'Open Browser', 'Open Camera', 'Search apps', 'Unfold left app shortcuts', 'Unfold right app shortcuts') if not any(x['desc'] == d and x['b'][2] - x['b'][0] > 40 and x['b'][3] - x['b'][1] > 40 and x['b'][0] >= 0 and x['b'][1] >= 0 for x in ns)]
@step('turn the phone on an app page')
def _(): turn(1); shot('turned-default'); r = turned(); turn(0); shot('turned-back'); return r if (r == 'ROTATION_0') != wide() else [False, r]
@step('search: swipe up, type, Enter opens the first result')
def _():
    home(); swipe(.85, .15); up(); shot('search-open'); at = field(); sh('input', 'text', 'sett'); time.sleep(1.5); ns = shot('search-sett'); typed = field()
    sh('input', 'keyevent', 'KEYCODE_ENTER'); f = another(12); shot('search-enter'); return [at, typed, f] if typed == 'sett' and 'com.android.settings' in f else [False, at, typed, f]
@step('back home, trays')
def _():
    home(); r = []
    for e in ('left', 'right'):
        tap(find(f'^Unfold {e}')); there = find('^Edit shortcuts$', shot(f'tray-{e}')); sh('input', 'keyevent', 'KEYCODE_BACK'); time.sleep(1.5); left = find('^Edit shortcuts$'); r.append([e, 'opened' if there else 'did not open', 'still open after Back' if left else 'closed by Back'])
    return r if all(x[1:] == ['opened', 'closed by Back'] for x in r) else [False, r]
@step('dock: every button opens its app')
def _():
    r = []
    for d in ('Phone', 'Messages', 'Browser', 'Camera'): home(); tap(find(f'^Open {d}$')); f = another(); shot('dock-' + d.lower()); r.append([d, f])
    want = dict(Phone='dialer', Messages='messaging|mms', Browser='chrome|browser', Camera='camera'); home(); return r if all(re.search(want[d], f, re.I) and not f.startswith(P) for d, f in r) else [False, r]
@step('recent apps')
def _():
    """The key first, then the way a finger does it: up from the edge and hold. Another program has to stand in front, and Home has to bring Ronin back."""
    tried = []
    for way in ('the key', 'swipe up and hold'):
        home()
        if way == 'the key': sh('input', 'keyevent', 'KEYCODE_APP_SWITCH')
        else:
            x = str(W // 2)
            for what, y in (('DOWN', H - 4), ('MOVE', int(H * .9)), ('MOVE', int(H * .75)), ('MOVE', int(H * .62)), ('MOVE', int(H * .6))): sh('input', 'motionevent', what, x, str(y))
            time.sleep(1); sh('input', 'motionevent', 'UP', x, str(int(H * .6)))
        for _i in range(6):
            time.sleep(2); ns = nodes()
            if ns and not any(v['pkg'] == P for v in ns): break
        shot('recents'); f = top(); there = not any(v['pkg'] == P for v in ns) and (bool(ns) or 'Recents' in f); home(); back = P in front(); tried.append([way, f, 'seen' if there else 'not seen', 'Home brings Ronin back' if back else 'did not come back'])
        if there and back: return tried
    return [False] + tried
@step('hold an app')
def _():
    home(); swipe(.85, .15); x = next((v for v in nodes() if v['long'] and v['pkg'] == P), None); tap(x, 900); menu = find('^App info$', shot('hold-app')); sh('input', 'keyevent', 'KEYCODE_BACK'); time.sleep(1); left = find('^App info$', shot('after-hold')); return x['desc'] if menu and not left else [False, x and x['desc'], bool(menu), bool(left)]
@step('hold an app and drop it where the dock was')
def _():
    home(); swipe(.85, .15); ns = nodes(); x = next((v for v in ns if v['long'] and v['pkg'] == P and 'Ronin' not in v['desc']), None); d = find('Open Phone', ns)
    if not x or not d: return False
    (a, b), (c, e) = mid(x), mid(d); sh('input', 'draganddrop', str(a), str(b), str(c), str(e), '2600'); time.sleep(3); shot('dropped-where-the-dock-was'); f = another(8); sh('input', 'keyevent', 'KEYCODE_BACK'); time.sleep(1); home(); return [x['desc'], f] if 'com.android.settings' in f else [False, x['desc'], f]
@step('hold an app and move it to another place')
def _():
    home(); swipe(.85, .15); was = names(nodes()); a, z = was[1], was[4]; (x, y), (v, w) = mid(find(f'^{re.escape(a)}$')), mid(find(f'^{re.escape(z)}$')); sh('input', 'draganddrop', str(x), str(y), str(v), str(w), '2600'); time.sleep(3); now = names(shot('moved')); return [a, 'from', was.index(a), 'to', now.index(a)] if a in now and now.index(a) in (3, 4) and set(now) == set(was) else [False, a, was, now]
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
    if yes: tap(yes); time.sleep(4); shot('widget-allowed'); r.append(own_page('widget-own-page'))
    home(); time.sleep(2); ns = shot('home-with-widget'); placed = bool(find('Edit widget', ns)) and not find('No node widget selected', ns); r.append('placed' if placed else 'not placed')
    tap(find('Edit widget', ns)); shot('widget-edit'); tap('Remove widget'); time.sleep(1); ns = shot('widget-removed'); gone = bool(find('No node widget selected', ns)); r.append('taken away again' if gone else 'still there')
    tap(find(NODE)); time.sleep(2); y = choose(); tap(y); time.sleep(3); f = front(); yes = find('^(Create|Allow|OK)$'); r.append('second time: ' + ('asked again' if yes else 'not asked again')); yes and (tap(yes), time.sleep(4)); own_page('widget-own-page-again'); home(); ns = shot('home-with-widget-again')
    return r if placed and gone and find('Edit widget', ns) else [False, r]
@step('last page: customize')
def _():
    home()
    for _i in range(12):
        swipe(.85, .15)
        if find('^Tap to customize$'): break
    ns = shot('customize'); return bool(find('^Tap to customize$', ns)) or [False, 'no such page']
@step('settings, top to bottom')
def _():
    sh('am', 'start', '-n', SET); time.sleep(3); r = []
    for i in range(9):
        ns = shot(f'settings-{i + 1}'); t = [x['desc'] or x['text'] for x in ns if x['pkg'] == P]
        if r and t == r[-1]: break
        r.append(t); sh('input', 'swipe', str(W // 2), str(int(H * .8)), str(W // 2), str(int(H * .25)), '600'); time.sleep(1.2)
    all_ = {t for x in r for t in x}; lost = [w for w in ('Favorites home', 'App grid', 'Default Home', 'Pale wallpaper', 'Left tray', 'Touch feedback', 'Enable Ronin Keyboard', 'Protection app', 'Ronin Home') if not any(w in t for t in all_)]; return [len(x) for x in r] if not lost else [False, 'not found:', lost]
@step('turning switched on')
def _():
    if wide(): sh('am', 'start', '-n', SET); time.sleep(3); return 'a tablet always turns, no switch' if not find('Turn sideways') else False
    sh('am', 'force-stop', P); sh('am', 'start', '-n', SET); time.sleep(3); x = None
    for i in range(9):
        x = find('Turn sideways')
        if x: break
        sh('input', 'swipe', str(W // 2), str(int(H * .75)), str(W // 2), str(int(H * .35)), '500'); time.sleep(1)
    tap(x); shot('turn-switch'); home(); turn(1); a = whole(shot('landscape-home')); how = [turned()]; sh('input', 'swipe', str(int(H * .8)), str(W // 2), str(int(H * .2)), str(W // 2), '220'); time.sleep(2); b = whole(shot('landscape-page')); turn(3); how.append(turned()); c = whole(shot('landscape-other-side')); turn(0); how.append(turned()); d = whole(shot('upright-again')); return how if x and not (a or b or c or d) and how == ['ROTATION_90', 'ROTATION_270', 'ROTATION_0'] else [False, how, a, b, c, d]
@step('the Ronin keyboard types into Ronin\'s own search')
def _():
    r = ronin_keyboard(); home(); swipe(.85, .15); up(); time.sleep(1); shot('keyboard'); at = keys(r)
    for c in 'set': sh('input', 'tap', *map(str, at[c])); time.sleep(.6)
    time.sleep(1); shot('keyboard-typed'); t = field(); r.append(t); return r if t and t.lower() == 'set' else [False, r]
@step('bigger text')
def _():
    sh('input', 'keyevent', 'KEYCODE_BACK'); r = []
    for s in ('1.3', '1.5', '2.0'):
        sh('settings', 'put', 'system', 'font_scale', s); time.sleep(2); home(); a = whole(shot(f'text-{s}-home')); swipe(.85, .15); ns = shot(f'text-{s}-page'); b = whole(ns); sh('am', 'start', '-n', SET); time.sleep(2.5); c = find('Favorites home', shot(f'text-{s}-settings')); r.append([s, len(names(ns)), 'apps on the first page'] if not (a or b) and c else [s, 'lost:', a, b, bool(c)])
    sh('settings', 'put', 'system', 'font_scale', '1.0'); return r if not any('lost:' in x for x in r) else [False, r]
@step('light and dark')
def _(): sh('cmd', 'uimode', 'night', 'yes'); home(); a = whole(shot('night')); sh('cmd', 'uimode', 'night', 'no'); time.sleep(1); home(); b = whole(shot('day')); return True if not (a or b) else [False, a, b]
@step('Android throws it out of memory and it comes back')
def _():
    home(); swipe(.85, .15); sh('am', 'start', '-n', 'com.android.settings/.Settings'); time.sleep(3); old = sh('pidof', P).strip(); said = sh('su', '0', 'kill', '-9', old); time.sleep(1); gone = sh('pidof', P).strip(); home(); time.sleep(2); a = whole(shot('after-kill')); new = sh('pidof', P).strip(); return [old, 'was cleared,', new, 'came back'] if old and gone != old and new and new != old and not a and P in front() else [False, old, gone, new, a, front(), said]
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
