#!/usr/bin/env python3
"""to-pages.py <results folder of the picture run> <docs/screenshots/ronin-home-1.15>: the chosen pictures, smaller, with a list of their fingerprints."""
import sys, os, json, hashlib
from PIL import Image
src, dst = sys.argv[1] + '/pictures/', sys.argv[2]; os.makedirs(dst, exist_ok=True); sha = lambda f: hashlib.sha256(open(f, 'rb').read()).hexdigest(); rows = []
for name, step in (('01-mission-command', 'mission-command'), ('02-app-page', 'app-page'), ('03-hold-an-app', 'hold-menu'), ('04-search', 'search'), ('05-side-tray', 'side-tray'), ('06-settings', 'settings'), ('07-widget-list', 'widget-list'), ('08-widget', 'mission-command-with-widget'), ('09-on-its-side', 'on-its-side')):
    f = next(src + x for x in sorted(os.listdir(src)) if x[3:] == step + '.png'); im = Image.open(f).convert('RGB'); k = 1800 / max(im.size); out = f'{dst}/{name}.jpg'
    im.resize((round(im.width * k), round(im.height * k)), Image.LANCZOS).save(out, quality=90, subsampling=0, optimize=True); rows.append({'path': name + '.jpg', 'sha256': sha(out), 'bytes': os.path.getsize(out), 'original_sha256': sha(f)})
json.dump(rows, open(dst + '/screenshots-manifest.json', 'w'), indent=2); print(sum(r['bytes'] for r in rows) // 1000, 'KB in', len(rows), 'pictures')
