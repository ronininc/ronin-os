#!/usr/bin/env python3
"""What Android 12 says about itself while recent apps are open: the walk could not read that page."""
from phone import *
@step('recent apps open')
def _():
    sh('cmd', 'package', 'set-home-activity', HOME); home(); sh('am', 'start', '-a', 'android.settings.SETTINGS'); time.sleep(3); home(); sh('input', 'keyevent', 'KEYCODE_APP_SWITCH'); time.sleep(5)
    for name, cmd in (('activities', ['dumpsys', 'activity', 'activities']), ('window', ['dumpsys', 'window']), ('windows', ['dumpsys', 'window', 'windows']), ('recents', ['dumpsys', 'activity', 'recents']), ('top', ['dumpsys', 'activity', 'top']), ('accessibility', ['dumpsys', 'accessibility'])): open(f'{OUT}/{name}.txt', 'w').write(sh(*cmd, t=60))
    r = subprocess.run(['adb', 'exec-out', 'uiautomator', 'dump', '/dev/tty'], capture_output=True, timeout=60); open(f'{OUT}/uiautomator.txt', 'wb').write(r.stdout + b'\n--\n' + r.stderr)
    r = subprocess.run(['adb', 'exec-out', 'uiautomator', 'dump', '--windows', '/dev/tty'], capture_output=True, timeout=60); open(f'{OUT}/uiautomator-windows.txt', 'wb').write(r.stdout + b'\n--\n' + r.stderr)
    shot('recents'); return [front(), top()]
