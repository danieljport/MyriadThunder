"""physical_r1.py <physical r0.json> <edits.json> <looks r1.json> <looks r0.json> <out physical r1.json>

Applies the r1 re-touches (D-H2 moved realms and ages, so family_looks.py gives some people a new apparent age, hair
or facial hair) to the reviewed physical descriptions, and checks every person whose look moved: each edit applies
exactly once, and the text names the r1 hair colour, grey streak, style, face and facial hair, with no dash."""
import json, re, sys


def check(q, t, L):
    bad = []
    low = t.lower()
    if re.search('[–—]| - ', t): bad.append('dash')
    hair = L['hair']
    base = hair.split(' streaked')[0]
    if base not in low and not (base == 'black' and 'black' in low): bad.append('hair colour not named: ' + hair)
    streak = 'streaked' in hair
    if streak != bool(re.search(r'streaked|grey-streaked', low)): bad.append('grey streak wrong: ' + hair)
    if hair not in ('grey', 'silver') and re.search(r'\bgrey hair\b|\bhis grey\b|\bher grey\b', low): bad.append('grey hair named: ' + hair)
    if not any(w in low for w in L['style'].split() if len(w) > 3): bad.append('style not named: ' + L['style'])
    if L['face'].split('-')[0] not in low: bad.append('face not named: ' + L['face'])
    b = L.get('beard')
    if b:
        key = 'clean-shaven' if b == 'clean-shaven' else [k for k in ('moustache', 'goatee', 'beard', 'whiskers') if k in b][0]
        if key not in low: bad.append('facial hair not named: ' + b)
        for k in ('moustache', 'goatee', 'short beard', 'long beard', 'whiskers'):
            if k in low and k not in b: bad.append('old facial hair still named: ' + k)
    la = L.get('looks_age')
    if la is not None and la < 50 and re.search(r'(?<!un)lined|stoop|lines at the eyes', low): bad.append(f'signs of age at a look of {la}')
    w = len(t.split())
    if w < 20 or w > 75: bad.append(f'{w} words')
    return bad


def main():
    phys, edits, l1, l0 = (json.load(open(a)) for a in sys.argv[1:5])
    out = dict(phys)
    moved = [q for q in l1 if l1[q] != l0.get(q)]
    bad = []
    for q, pairs in edits.items():
        t = out[q]
        for old, new in pairs:
            if t.count(old) != 1: bad.append((q, 'edit does not apply once: ' + old)); continue
            t = t.replace(old, new)
        out[q] = t
    for q in moved:
        for b in check(q, out[q], l1[q]): bad.append((q, b))
    extra = [q for q in edits if q not in moved]
    if extra: bad.append(('edits', 'for people whose look did not move: ' + ', '.join(extra)))
    json.dump(out, open(sys.argv[5], 'w'), ensure_ascii=False, indent=0)
    print(f'{len(moved)} looks moved, {len(edits)} descriptions re-touched, {len(bad)} problems')
    for b in bad: print(*b)
    sys.exit(1 if bad else 0)


if __name__ == '__main__':
    main()
