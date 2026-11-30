"""trees_changed.py <r0 trees.json> <r1 trees.json> <descriptions.json> <out.json> [<looks r0> <looks r1> <physical r0> <physical r1>]

The r0 to r1 change list for 2.5.1.7 (D-H2): every person whose realm or age moved, with old and new values, and
every sentence of any person's paragraph or family line that names a moved person (full name, given name, or the
person's own paragraph) together with that person's old realm name or old age. WP-X re-touches those sentences.
With the looks and physical files: every person whose look moved (family_looks.py's apparent age reads realm and age),
the parts that moved, and whether the physical description was re-touched (physical_r1.py)."""
import json, re, sys

LEAD = {'The', 'His', 'Her', 'Its', 'Their', 'And', 'But', 'When', 'While', 'Only', 'Even', 'Since', 'Of', 'For', 'As', 'At', 'So'}
WORDS = {20: 'twenty', 24: 'twenty-four', 27: 'twenty-seven', 28: 'twenty-eight', 71: 'seventy-one'}


def sentences(text):
    return [s.strip() for s in re.split(r'(?<=[.!?])\s+', text or '') if s.strip()]


def main():
    A, B = json.load(open(sys.argv[1])), json.load(open(sys.argv[2]))
    D = json.load(open(sys.argv[3]))
    pa, pb = A['people'], B['people']
    assert list(pa) == list(pb) and A['families'] == B['families'], 'a pid or family moved'
    changed = []
    for pid, p in pa.items():
        q = pb[pid]
        diff = sorted(k for k in p if p[k] != q[k])
        assert set(diff) <= {'realm', 'realm_name', 'age'}, (pid, diff)
        for k in ('name', 'father', 'mother', 'partners', 'children'): assert p[k] == q[k]
        if diff: changed.append(pid)
    texts = [('person', k, v) for k, v in D['people'].items()] + [('line', k, v) for k, v in D['lines'].items()]
    out = []
    for pid in changed:
        p, q = pa[pid], pb[pid]
        olds = []
        if p['realm'] != q['realm']: olds.append(p['realm_name'])
        if p.get('age') != q.get('age') and p.get('age') is not None:
            olds.append(str(p['age']))
            if p['age'] in WORDS: olds.append(WORDS[p['age']])
        house = pid.split(':')[0]
        full = re.compile(r'(?<![\w-])' + re.escape(p['name']) + r'(?![\w-])')
        # the given name alone counts only in the person's own house, and not as part of another full name ("Ning Tao")
        given = re.compile(r'(?:^|(?<=[^\w-]))(?P<pre>(?:[A-Z][a-z]+ )?)' + re.escape(p['given']) + r"(?![\w-])(?! [A-Z][a-z])")
        hits = []
        for kind, key, text in texts:
            own = kind == 'person' and key == pid
            home = key.split(':')[0].split('_')[0] == house
            for s in sentences(text):
                if not (own or full.search(s) or (home and any(not m.group('pre') or m.group('pre').strip() in LEAD for m in given.finditer(s)))): continue
                # a number may run on as "24-year-old"; a word may not run on ("twenty" is not "twenty-two")
                said = [o for o in olds if re.search(r'(?<![\w-])' + re.escape(o) + (r'(?!\w)(?!-(?!year))' if o.isdigit() else r'(?![\w-])'), s, re.I)]
                if said: hits.append({'in': key, 'kind': kind, 'own': own, 'states': said, 'sentence': s})
        out.append({'pid': pid, 'name': p['name'], 'house': pid.split(':')[0], 'role': p['role'],
                    'realm': [p['realm'], q['realm']], 'realm_name': [p['realm_name'], q['realm_name']],
                    'age': [p.get('age'), q.get('age')], 'sentences': hits})
    own = sum(1 for c in out if any(h['own'] for h in c['sentences']))
    other = sum(1 for c in out for h in c['sentences'] if not h['own'])
    meta = {'r0': 'trees.json (families-trees 2026-11-27)', 'r1': 'trees-r1.json (+ lore_realms, D-H2)', 'changed': len(out),
            'age_bumps': sum(1 for c in out if c['age'][0] != c['age'][1]), 'own_paragraphs': own, 'other_sentences': other,
            'sentences': sum(len(c['sentences']) for c in out),
            'rule': 'a sentence naming a moved person (or in their own paragraph) together with their old realm name or old age'}
    looks = []
    if len(sys.argv) > 8:
        l0, l1, ph0, ph1 = (json.load(open(a)) for a in sys.argv[5:9])
        assert set(l0) == set(l1) and set(ph0) == set(ph1)
        for q in l1:
            if l1[q] != l0[q]:
                assert q in changed, ('a look moved for an unmoved person', q)
                looks.append({'pid': q, 'parts': {k: [l0[q].get(k), l1[q].get(k)] for k in sorted(set(l0[q]) | set(l1[q])) if l0[q].get(k) != l1[q].get(k)},
                              'physical': [ph0[q], ph1[q]] if ph0[q] != ph1[q] else None})
            else:
                assert ph0[q] == ph1[q], ('a physical text moved for an unmoved look', q)
        meta['looks_moved'] = len(looks)
        meta['physical_retouched'] = sum(1 for x in looks if x['physical'])
    json.dump({'meta': meta, 'changed': out, 'looks': looks}, open(sys.argv[4], 'w'), ensure_ascii=False, indent=1)
    print(json.dumps(meta))


if __name__ == '__main__':
    main()
