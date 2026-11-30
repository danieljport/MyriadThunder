"""trees_pack.py <trees.json> <out.json> [--looks looks.json] [--seats seats.json] [--physical physical.json] [--lang out.json]

Packs the reviewed family trees (r1) into the mod's data resource src/main/resources/myriadthunder_family_trees.json
(design 2.1): structure only, no prose. Each person carries a fixed look as indices into the vocabulary of
family_looks.py (Addendum B), which is the one source of the part lists.

Seat classes (D-H13) are derived, never read from the prose `seat` text of trees.json:
  estate  the ids in EstateSeats.ORDER (38)
  town    the ids in Families.SEATS (60: town and city seats)
  palace  House Xuan (1)
  hearth  the tier 2 houses (8)
  hamlet  the branches the families data marks seat_class "hamlet" (41)
  none    the nameless example families (3)
The two Java lists come from seats.json, which tools/derive/SeatLists.java prints from the built classes.

With --lang, the physical descriptions are written as lang keys myriadthunder.person.<house>.<n>.looks (Addendum B.4),
a lang_extra file for the integration package to fold in.

The trees are lore, not world data (D-H9): a later revision may append people and links, never move or delete one."""
import hashlib, importlib.util, json, os, re, sys
from collections import Counter

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = HERE.rsplit('/tools/', 1)[0]
LK_KEYS = ['skin', 'hair', 'style', 'face', 'eyes', 'eye_colour', 'brows', 'mark', 'beard', 'build', 'height', 'cut', 'shade',
           'trim', 'accessory', 'role_mark']
COUNTS = {'estate': 38, 'town': 60, 'palace': 1, 'hearth': 8, 'hamlet': 41, 'none': 3}


def looks_module():
    sys.dont_write_bytecode = True
    spec = importlib.util.spec_from_file_location('family_looks', os.path.join(HERE, 'family_looks.py'))
    m = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(m)
    return m


def uniq(xs):
    out = []
    for x in xs:
        if x not in out: out.append(x)
    return out


def vocabulary(L):
    """The part lists in family_looks.py order. Fixed by the script, not by the data, so an index never moves."""
    return {
        'skin': uniq(L.SKIN),
        'hair': uniq(L.HAIR_DARK + ['silver', 'grey', 'white'] + [b + ' streaked with grey' for b in L.HAIR_DARK]),
        'style': uniq(L.STYLE_F + L.STYLE_M + L.STYLE_CHILD_F + L.STYLE_CHILD_M),
        'face': uniq(L.FACE),
        'eyes': uniq(L.EYES),
        'eye_colour': uniq(L.EYE_COL),
        'brows': uniq(L.BROWS),
        'mark': uniq(L.MARKS),
        'beard': uniq(L.BEARD),
        'build': uniq(L.BUILD + ['small']),
        'height': uniq(L.HEIGHT + ['child']),
        'cut': uniq(L.CUT + ['the inner uniform']),
        'shade': uniq(L.SHADE),
        'trim': uniq(L.TRIM),
        'accessory': uniq(L.ACC_F + L.ACC_M),
        'role_mark': uniq(list(L.ROLE_MARK.values())),
    }


def slug(title):
    return re.sub(r'[^a-z0-9]+', '_', title.lower()).strip('_')


def pid_key(order):
    def k(q):
        h, n = q.rsplit(':', 1)
        return order[h], int(n)
    return k


def seat_classes(fams, seats, data):
    branches = {b['id']: b for b in data['branches']}
    houses = {h['id']: h for h in data['houses']}
    estate, town = set(seats['estate']), set(seats['town'])
    assert not estate & town, ('a seat is both an estate and a town seat', estate & town)
    out = {}
    for f in fams:
        i = f['id']
        if f['kind'] == 'nameless': c = 'none'
        elif i in estate: c = 'estate'
        elif i in town: c = 'town'
        elif i == 'xuan': c = 'palace'
        elif f['kind'] == 'house' and houses[i]['tier'] == 2: c = 'hearth'
        elif f['kind'] == 'branch' and branches[i].get('seat_class') == 'hamlet': c = 'hamlet'
        else: raise SystemExit(f'{i}: no seat class')
        out[i] = c
    # the families data agrees for every branch: estate ones are "estate", town seats are "town" or "city"
    for i, c in out.items():
        sc = branches[i].get('seat_class') if i in branches else None
        if sc is not None:
            want = {'estate': ('estate',), 'town': ('town', 'city'), 'hamlet': ('hamlet',)}[c]
            assert sc in want, (i, c, sc)
    missing = (estate | town) - set(out)
    assert not missing, ('seats with no tree', missing)
    n = Counter(out.values())
    assert dict(n) == COUNTS, n
    return out


def main():
    a = sys.argv[1:]
    opt = {}
    while len(a) > 2 and a[-2].startswith('--'):
        opt[a[-2][2:]] = a[-1]; a = a[:-2]
    src, out = a
    tdir = os.path.dirname(os.path.abspath(src))
    raw = open(src, 'rb').read()
    T = json.loads(raw)
    looks = json.load(open(opt.get('looks', os.path.join(tdir, 'looks.json'))))
    seats = json.load(open(opt.get('seats', os.path.join(tdir, 'seats.json'))))
    data = json.load(open(os.path.join(ROOT, 'src/main/resources/myriadthunder_families.json')))
    P, fams = T['people'], T['families']
    F = {f['id']: f for f in fams}

    classes = seat_classes(fams, seats, data)
    vocab = vocabulary(looks_module())

    def house_of(fid):
        f = F[fid]
        while f['kind'] == 'branch': f = F[f['parent']]
        return f['id']

    order = {}
    for q in P: order.setdefault(q.rsplit(':', 1)[0], len(order))
    pids = sorted(P, key=pid_key(order))

    # every link resolves, and parents, children and partners agree both ways
    for q in pids:
        p = P[q]
        for k in ('father', 'mother'):
            x = p.get(k)
            if x: assert x in P and q in P[x]['children'], (q, k, x)
        for c in p['children']: assert q in (P[c].get('father'), P[c].get('mother')), (q, c)
        for x in p['partners']: assert q in P[x]['partners'], (q, x)
        assert p['family'] in F, (q, p['family'])
    for f in fams:
        for k in ('household', 'elsewhere', 'line'):
            for q in f.get(k) or []: assert q in P, (f['id'], k, q)
        for k in ('head', 'founder'):
            if f.get(k): assert f[k] in P, (f['id'], k)

    titles = {}
    for p in P.values():
        if p['title']:
            s = slug(p['title'])
            assert titles.setdefault(s, p['title']) == p['title'], ('two titles, one slug', s)

    people = []
    for q in pids:
        p, L = P[q], looks[q]
        look = []
        for k in LK_KEYS:
            v = L.get(k)
            if v is None: look.append(-1); continue
            assert v in vocab[k], (q, k, v)
            look.append(vocab[k].index(v))
        people.append({'i': q, 'n': p['name'], 'f': 1 if p['female'] else 0, 'a': 1 if p['alive'] else 0,
                       'g': p.get('age') if p['alive'] else None, 'r': p['realm'], 'o': p['role'],
                       't': slug(p['title']) if p['title'] else None, 'h': p['family'], 'gn': p.get('gen'),
                       'fa': p.get('father'), 'mo': p.get('mother'), 'p': list(p['partners']), 'c': list(p['children']),
                       'look': look, 'la': L.get('looks_age')})
    families = []
    for f in fams:
        kind = 'example' if f['kind'] == 'nameless' else f['kind']
        families.append({'id': f['id'], 'kind': kind, 'house': f['id'] if kind != 'branch' else house_of(f['id']),
                         'parent': f.get('parent'), 'tier': f.get('tier'), 'target': f['members_target'],
                         'head': f.get('head'), 'household': list(f['household']), 'elsewhere': list(f.get('elsewhere') or []),
                         'line': list(f.get('line') or []), 'founder': f.get('founder'), 'seat': classes[f['id']]})
    living = sum(1 for p in P.values() if p['alive'])
    meta = {'version': 'trees 2.5.1.7 r1', 'people': len(people), 'living': living, 'families': len(families),
            'source': 'families-trees 2026-11-27 + lore_realms', 'sha256': hashlib.sha256(raw).hexdigest(),
            'seats': dict(sorted(Counter(classes.values()).items())), 'titles': len(titles)}
    assert (meta['people'], meta['living'], meta['families']) == (2584, 2077, 151), meta
    pack = {'meta': meta, 'lookKeys': LK_KEYS, 'lookVocab': vocab, 'families': families, 'people': people}
    with open(out, 'w', encoding='utf-8') as w:
        json.dump(pack, w, ensure_ascii=False, separators=(',', ':'))
        w.write('\n')
    print(f"packed {out}: {meta['families']} families, {meta['people']} people, {living} living, seats {meta['seats']}, "
          f"{len(titles)} titles, {os.path.getsize(out) // 1024} KB, source sha256 {meta['sha256'][:16]}")

    if 'lang' in opt:
        phys = json.load(open(opt.get('physical', os.path.join(tdir, 'physical.json'))))
        keys = {}
        for q in pids:
            t = (phys.get(q) or '').strip()
            assert t, ('no physical description', q)
            assert not re.search('[–—]', t), ('dash', q)
            h, n = q.rsplit(':', 1)
            keys[f'myriadthunder.person.{h}.{n}.looks'] = t.replace('%', '%%')
        with open(opt['lang'], 'w', encoding='utf-8') as w:
            json.dump(keys, w, ensure_ascii=False, indent=2)
            w.write('\n')
        print(f"lang {opt['lang']}: {len(keys)} keys")


if __name__ == '__main__':
    main()
