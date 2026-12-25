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
    r = ronin_keyboard(); home(); swipe(.85, .15); up(); time.sleep(1); shot('keyboard'); at = keys(r)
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
