#!/usr/bin/env python3
"""to-walk.py <results folder of a walk> <version> <out.md>: the written walk, from what each phone really said. Refuses when a step did not pass."""
import json, re, sys, pathlib
res, version, out = pathlib.Path(sys.argv[1]), sys.argv[2], pathlib.Path(sys.argv[3])
DEV = [('android-12-phone', 'Android 12 phone'), ('android-15-phone', 'Android 15 phone'), ('android-16-phone', 'Android 16 phone'), ('android-15-tablet', 'Android 15 tablet')]
all_ = {d: {s['step']: s for s in json.load(open(res / d / 'steps.json'))} for d, _ in DEV}
def ok(s): return s['ok'] and not s['crashed'] and not (isinstance(s['found'], list) and s['found'][:1] == [False])
bad = [(d, k) for d, m in all_.items() for k, s in m.items() if not ok(s)]
names = [k for k in all_['android-16-phone']]; missing = [(d, k) for d, m in all_.items() for k in names if k not in m]
if bad or missing: sys.exit(f'not every step passed: {bad} {missing}')
def apps(p): return p.split('/')[0]
def f(d, k): return all_[d][k]['found']
def ms(v): v = sorted(v); return f'{v[len(v) // 2] / 1000:.1f}'.replace('.0', '')
def pss(d, i): m = re.search(r'(\d+)', f(d, 'smoothness and memory')[i][2][0]); return round(int(m.group(1)) / 1024)
SAY = [
 ('make it the Home app and go home', 'Made the Home app, then the Home key', lambda d, r: 'Mission Command'),
 ('first app page', 'Swiped to the first page of apps', lambda d, r: f'{len(r)} apps, each with its name'),
 ('second app page', 'Swiped on', lambda d, r: 'Customize' if isinstance(r, str) else f'{len(r)} more apps'),
 ('turn the phone on an app page', 'Turned the device', lambda d, r: 'turns along' if d.endswith('tablet') else 'stays upright until it is switched on'),
 ('search: swipe up, type, Enter opens the first result', 'Swiped up, typed "sett", pressed Enter', lambda d, r: 'Android\'s Settings open'),
 ('back home, trays', 'Unfolded both side trays, then Back', lambda d, r: 'both open, both close'),
 ('dock: every button opens its app', 'Pressed all four dock buttons', lambda d, r: 'phone, messages, browser and camera open'),
 ('recent apps', 'Opened the recent apps, then Home', lambda d, r: 'Android\'s own list, then Mission Command'),
 ('hold an app', 'Held an app', lambda d, r: 'its menu opens, Back closes it'),
 ('hold an app and drop it where the dock was', 'Dragged an app onto App info', lambda d, r: 'Android\'s page about that app opens'),
 ('hold an app and move it to another place', 'Dragged an app to another place', lambda d, r: 'it stands there, no app is lost'),
 ('a widget for the home computer card', 'Added a widget, removed it, added it again', lambda d, r: 'on the card, gone, on the card again'),
 ('last page: customize', 'Swiped to the last page', lambda d, r: 'Customize'),
 ('settings, top to bottom', 'Scrolled through Settings', lambda d, r: 'every part is there'),
 ('turning switched on', 'Switched turning on, turned to both sides and back', lambda d, r: 'always turns, needs no switch' if d.endswith('tablet') else 'dock, search button and both handles stay whole'),
 ("the Ronin keyboard types into Ronin's own search", 'Typed on the Ronin keyboard', lambda d, r: 'every letter arrives'),
 ('bigger text', 'Text at 1.3, 1.5 and 2 times its size', lambda d, r: 'nothing is lost at the edges'),
 ('light and dark', 'Dark and light system colors', lambda d, r: 'nothing is lost'),
 ('Android throws it out of memory and it comes back', 'Cleared from memory by Android', lambda d, r: 'back on the Home key'),
]
o = [f'# Ronin Home {version}: the walk', '',
 'Every step was done by a script on emulators of four devices, built from the source of this version, and every step checks what it then finds on the screen. A step that does not find what it expects stops the release. The Android builds are Google\'s own.', '',
 '| What was done | ' + ' | '.join(n for _, n in DEV) + ' |', '|---|' + '---|' * len(DEV)]
for k, words, tell in SAY:
    cells = [tell(d, f(d, k)) for d, _ in DEV]; o.append(f'| {words} | ' + ' | '.join(cells) + ' |')
left = [k for k in names if k not in [x[0] for x in SAY] and k not in ('how fast it opens', "the wallpaper: with and without Ronin's own darkening", 'smoothness and memory')]
if left: sys.exit(f'no words for: {left}')
o += ['', 'Nothing crashed on any of them.', '', '## How fast, how large', '',
 'Opening from nothing, the middle of three tries, and the memory in use. The machines behind the emulators are slow and have no graphics card, so only the two columns side by side mean something, not the seconds themselves.', '',
 '| | Ronin Home opens in | The device\'s own Home app | Ronin Home uses | The device\'s own |', '|---|---|---|---|---|']
for d, n in DEV: r = f(d, 'how fast it opens'); o.append(f'| {n} | {ms(r[0][1])} s | {ms(r[1][1])} s | {pss(d, 0)} MB | {pss(d, 1)} MB |')
o += ['', '## Not checked', '',
 '- On a phone in the hand: how the vibration feels, how smooth the swipes look, a game controller, a keyboard with real keys, a folding phone.',
 '- Putting a GIF into another app.', '- A widget that shows a real home computer. The widgets used here were the clock and calendar that come with Android.',
 '- Homes of other makers: Samsung, Xiaomi and others change parts of Android.', '']
out.write_text('\n'.join(o)); print(out, len(o), 'lines')
