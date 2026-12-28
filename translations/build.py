#!/usr/bin/env python3
"""Builds the Android string files from translations/*.txt. Lines and columns match keys.txt."""
import glob, os, sys
here = os.path.dirname(os.path.abspath(__file__)); res = os.path.join(here, '../app/src/main/res')
read = lambda f: [l.rstrip('\n').split('|') for l in open(f, encoding='utf-8') if l.strip()]
keys = read(os.path.join(here, 'keys.txt')); bad = 0
for f in sorted(glob.glob(os.path.join(here, '*.txt'))):
    lang = os.path.basename(f)[:-4]
    if lang == 'keys': continue
    rows = read(f)
    if len(rows) != len(keys): print(lang, 'has', len(rows), 'of', len(keys), 'lines'); bad = 1
    out = []
    for n, (k, r) in enumerate(zip(keys, rows), 1):
        if len(k) != len(r) or not all(x.strip() for x in r): print(lang, 'line', n, len(r), 'of', len(k)); bad = 1; continue
        for a, b in zip(k, r):
            if ('%s' in b) != (a in ('delete_ask', 'mins', 'selected', 'update_ready')): print(lang, a, 'has a wrong %s'); bad = 1
            b = b.replace('&', '&amp;').replace('<', '&lt;').replace("'", "\\'")
            out.append(f'<string name="{a}" formatted="false">{b}</string>')
    d = os.path.join(res, 'values' if lang == 'en' else 'values-b+fil' if lang == 'fil' else 'values-' + lang); os.makedirs(d, exist_ok=True)
    open(os.path.join(d, 'strings.xml'), 'w', encoding='utf-8').write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + '\n'.join(out) + '\n</resources>\n')
sys.exit(bad)
