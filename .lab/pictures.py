#!/usr/bin/env python3
"""Pictures of Ronin Home for its public page, taken on a real Android: the app under its own name, a calm status bar, nothing drawn in afterwards."""
from phone import *
def calm():
    """The same few minutes on every picture: the phone's own clock is set, so that a clock widget agrees with the status bar."""
    subprocess.run(['adb', 'root'], capture_output=True, timeout=60); subprocess.run(['adb', 'wait-for-device'], timeout=60); time.sleep(3)
    sh('settings', 'put', 'global', 'auto_time', '0'); sh('settings', 'put', 'global', 'auto_time_zone', '0'); sh('date', time.strftime('%m%d') + '0941' + time.strftime('%Y') + '.00')
    sh('settings', 'put', 'global', 'sysui_demo_allowed', '1'); more = ('am', 'broadcast', '-a', 'com.android.systemui.demo', '-e', 'command')
    for a in (('enter',), ('notifications', '-e', 'visible', 'false'), ('battery', '-e', 'level', '100', '-e', 'plugged', 'false'), ('network', '-e', 'mobile', 'hide'), ('network', '-e', 'nosim', 'hide')): sh(*more, *a)
    time.sleep(1); return sh('date').strip()
def page(): home(); swipe(.85, .15)
def pick(names):
    """Ticks apps in a list window and saves."""
    left = list(names)
    for _i in range(9):
        ns = nodes()
        for x in list(left):
            y = find(f'^{x}$', [v for v in ns if v['cls'] in ('CheckedTextView', 'TextView')])
            if y and y['b'][3] < H * .86: tap(y); left.remove(x)
        if not left: break
        sh('input', 'swipe', str(W // 2), str(int(H * .66)), str(W // 2), str(int(H * .4)), '500'); time.sleep(1)
    tap(find('^Save$')); time.sleep(1); return left
@step('its own name, the Home app, a calm status bar')
def _(): r = sh('cmd', 'package', 'set-home-activity', HOME); when = calm(); home(); time.sleep(8); home(); return P in front() and [r.strip(), when]
@step('first page and an app page')
def _(): shot('mission-command'); page(); time.sleep(1); shot('app-page'); return True
@step('left tray with four apps')
def _():
    home(); tap(find('Unfold left')); tap(find('^Edit shortcuts$')); time.sleep(2); left = pick(['Calendar', 'Files', 'Maps', 'YouTube']); home(); time.sleep(1); tap(find('Unfold left')); time.sleep(1); shot('side-tray'); sh('input', 'keyevent', 'KEYCODE_BACK'); return not left or [False, left]
@step('hold an app: the menu, and the two places to drop it')
def _():
    page(); x = find('^Example app$'); tap(x, 900); time.sleep(1); ns = shot('hold-menu'); menu = bool(find('^Delete app$', ns)); sh('input', 'keyevent', 'KEYCODE_BACK'); time.sleep(1); page(); x = find('^Example app$'); a, b = mid(x)
    p = subprocess.Popen(['adb', 'shell', 'input', 'draganddrop', str(a), str(b), str(W // 2), str(int(H * .5)), '7000']); time.sleep(4.5); shot('drag'); p.wait(); time.sleep(2); home(); return menu
@step('search with the Ronin keyboard')
def _():
    r = ronin_keyboard(); page(); up(); time.sleep(2); at = keys(r)
    for c in 'cal': sh('input', 'tap', *map(str, at[c])); time.sleep(.7)
    time.sleep(1); shot('search'); return r if (field() or '').lower() == 'cal' else [False, r, field()]
@step('settings')
def _():
    sh('am', 'start', '-n', SET); time.sleep(3); shot('settings'); sh('input', 'swipe', str(W // 2), str(int(H * .8)), str(W // 2), str(int(H * .25)), '600'); time.sleep(2); shot('settings-more'); return True
@step('the list of widgets, and one on the first page')
def _():
    home(); tap(find(NODE)); time.sleep(2); ns = shot('widget-list'); y = None
    for _i in range(6):
        y = find('^Analog', nodes()); 
        if y: break
        sh('input', 'swipe', str(W // 2), str(int(H * .7)), str(W // 2), str(int(H * .4)), '500'); time.sleep(1)
    tap(y); time.sleep(3); yes = find('^(Create|Allow|OK)$'); tap(yes); time.sleep(4); own_page('clock-own-page'); home(); time.sleep(2); ns = shot('mission-command-with-widget'); return bool(find('Edit widget', ns))
@step('on its side')
def _():
    sh('am', 'force-stop', P); sh('am', 'start', '-n', SET); time.sleep(3); x = None
    for i in range(9):
        x = find('Turn sideways')
        if x: break
        sh('input', 'swipe', str(W // 2), str(int(H * .75)), str(W // 2), str(int(H * .35)), '500'); time.sleep(1)
    tap(x); home(); turn(1); time.sleep(1); shot('on-its-side'); turn(0); return bool(x)
json.dump(steps, open(OUT + '/steps.json', 'w'), indent=1, ensure_ascii=False)
bad = [s['step'] for s in steps if not s['ok'] or s['crashed'] or (isinstance(s['found'], list) and s['found'][:1] == [False])]; print('not as it should be:', bad or 'nothing'); sys.exit(1 if bad else 0)
