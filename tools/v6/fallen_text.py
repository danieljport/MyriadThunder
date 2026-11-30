#!/usr/bin/env python3
"""2.5.1.9: writes src/main/java/com/myriadthunder/core/FallenText.java from tools/v6/fallen-lines.json (150 lines, Haiku 2026-11-29).
Run from the repo root: python3 -I -B tools/v6/fallen_text.py"""
import json, os
ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
L = json.load(open(os.path.join(ROOT, 'tools/v6/fallen-lines.json'), encoding='utf-8'))
assert len(L) == len(set(L)) and all(len(s) <= 140 and '—' not in s and '–' not in s for s in L)
out = ['package com.myriadthunder.core;', '',
       '/** 2.5.1.9: what each fallen disciple says of how they fell (Haiku, 2026-11-29; written by tools/v6/fallen_text.py from tools/v6/fallen-lines.json). */',
       'public final class FallenText {', '\tprivate FallenText() {}', '', '\tpublic static final String P = Lang.NS + "fallen.";',
       '\tpublic static final int N = %d;' % len(L), '', '\tpublic static void init() {']
for i, s in enumerate(L):
    out.append('\t\tLang.def(P + %d, "\\"%s\\"");' % (i, s.replace('\\', '\\\\').replace('"', '\\"').replace('%', '%%')))
out += ['\t}', '}', '']
open(os.path.join(ROOT, 'src/main/java/com/myriadthunder/core/FallenText.java'), 'w').write('\n'.join(out))
print('FallenText:', len(L), 'lines')
