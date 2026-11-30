"""Give every person in the trees a fixed look: the same parts the game composes on the client (2.5.1.7).
python3 looks.py trees.json looks.json
Deterministic from the person id. Children take after a parent. No two people of one family (house or branch) share a look:
any two differ in at least two visible features. All rules are proposals (†)."""
import json, sys, zlib, random
from collections import defaultdict

LIFE = [80, 100, 130, 220, 450, 700, 1000, 1500]
SKIN = ['porcelain', 'fair', 'ivory', 'wheat', 'tan', 'bronze']
SKIN_W = [10, 22, 24, 22, 14, 8]
HAIR_DARK = ['black', 'blue-black', 'dark brown', 'chestnut', 'auburn']
HAIR_DARK_W = [40, 20, 25, 10, 5]
STYLE_F = ['high bun', 'twin buns', 'low knot', 'long and loose', 'half up with a ribbon', 'single braid', 'crown braid', 'coiled chignon', 'side plait', 'high ponytail']
STYLE_M = ['topknot', 'half up and long', 'long and loose', 'high ponytail', 'low tail', 'cropped short', 'crown knot', 'braided tail', 'swept back and tied']
STYLE_CHILD_F = ['twin tufts', 'short with a fringe', 'two braids', 'small bun']
STYLE_CHILD_M = ['twin tufts', 'short with a fringe', 'small topknot', 'shaved with a forelock']
FACE = ['oval', 'round', 'square', 'long', 'heart-shaped']
EYES = ['almond', 'round', 'narrow', 'hooded', 'upturned', 'deep-set']
EYE_COL = ['dark brown', 'black', 'amber', 'grey', 'hazel']
EYE_COL_W = [45, 30, 10, 8, 7]
BROWS = ['straight', 'arched', 'heavy', 'thin', 'slanting']
MARKS = ['none'] * 14 + ['a mole by the lip', 'a mole under one eye', 'a scar through one brow', 'a scar on the cheek', 'freckles', 'a beauty mark on the cheek', 'a chipped front tooth', 'a burn scar on one hand']
BEARD = ['clean-shaven', 'a thin moustache', 'a goatee', 'a short beard', 'a long beard', 'side whiskers']
BUILD = ['slender', 'lean', 'average', 'sturdy', 'broad', 'stout']
BUILD_W = [14, 22, 30, 16, 12, 6]
HEIGHT = ['very short', 'short', 'average', 'tall', 'very tall']
HEIGHT_W = [6, 22, 42, 22, 8]
CUT = ['cross-collar wrap', 'straight collar', 'wide sleeves', 'fitted sleeves with bracers', 'half-sleeve jacket over a robe', 'layered robes']
SHADE = ['lighter', 'standard', 'darker']
TRIM = ['plain hem', 'embroidered hem', 'cloud-pattern border', 'contrasting collar', 'double band at the cuffs']
ACC_F = ['a jade hairpin', 'a silver hairpin', 'a wooden hairpin', 'a flower hairpin', 'a hair ribbon', 'jade earrings', 'a jade pendant', 'a beaded bracelet', 'a folding fan', 'a sash of a deeper colour']
ACC_M = ['a jade hairpin', 'a wooden hairpin', 'a headband', 'a jade pendant', 'prayer beads', 'a folding fan', 'a leather belt pouch', 'a sash of a deeper colour', 'a jade thumb ring', 'a pipe at the belt']
ROLE_MARK = {'head': 'the inner uniform and a crown of office', 'heir': "the heir's knotted jade cord", 'steward': 'a ring of keys at the belt',
             'office': 'a badge of office at the breast', 'warden': 'lacquered bracers and a short cape', 'servant': 'a plain apron over the robe'}

def rng(*k): return random.Random(zlib.crc32('|'.join(map(str, k)).encode()))
def pick(r, xs, w=None): return r.choices(xs, weights=w)[0] if w else r.choice(xs)

EXEMPT = {'head', 'past_head', 'ancestor'}   # elders and leaders skip curve D (Daniel 2026-11-29 20:34Z)

def apparent(p):
    """How old someone looks: cultivation slows the years; 18 + 62 x share cubed, share = age / realm life (curve D)."""
    a = p.get('age')
    if a is None: return None
    if a < 20: return a
    frac = a / LIFE[p['realm']]
    if p.get('role') in EXEMPT: return int(min(a, 30 + 50 * min(1.0, frac)))   # leaders look their age (style bible, 2026-11-29)
    return int(min(a, 18 + 62 * frac ** 3))   # curve D (Daniel 2026-11-29): young until late in the realm's life

def hair_colour(r, base, look_age):
    if look_age is None: return base
    if look_age >= 74: return 'white'
    if look_age >= 66: return 'grey'
    if look_age >= 56: return base + ' streaked with grey'
    return base

def make(P, q, made):
    p = P[q]; r = rng('look', q)
    # take after a parent who already has a look (born into the family); partners married in do not
    par = [made[x] for x in (p.get('father'), p.get('mother')) if x and x in made]
    la = apparent(p)
    child = la is not None and la < 14
    L = {}
    L['skin'] = (pick(r, par)['skin'] if par and r.random() < 0.8 else pick(r, SKIN, SKIN_W))
    base = (pick(r, par)['hair_base'] if par and r.random() < 0.7 else pick(r, HAIR_DARK, HAIR_DARK_W))
    if p['realm'] >= 5 and r.random() < 0.12: base = 'silver'          # rare mark of a great realm (†)
    L['hair_base'] = base
    L['hair'] = hair_colour(r, base, la) if base != 'silver' else 'silver'
    if child: L['style'] = pick(r, STYLE_CHILD_F if p['female'] else STYLE_CHILD_M)
    else: L['style'] = pick(r, STYLE_F if p['female'] else STYLE_M)
    L['face'] = (pick(r, par)['face'] if par and r.random() < 0.5 else pick(r, FACE))
    L['eyes'] = (pick(r, par)['eyes'] if par and r.random() < 0.6 else pick(r, EYES))
    L['eye_colour'] = (pick(r, par)['eye_colour'] if par and r.random() < 0.7 else pick(r, EYE_COL, EYE_COL_W))
    L['brows'] = pick(r, BROWS)
    L['mark'] = 'none' if child and r.random() < 0.7 else pick(r, MARKS)
    if not p['female'] and not child and (la or 30) >= 18:
        w = [40, 16, 12, 14, 6, 6] if (la or 30) < 45 else [18, 14, 14, 22, 26, 6]
        L['beard'] = pick(r, BEARD, w)
    L['build'] = 'small' if child else pick(r, BUILD, BUILD_W)
    L['height'] = 'child' if child else pick(r, HEIGHT, HEIGHT_W)
    L['cut'] = 'fitted sleeves with bracers' if p['role'] == 'warden' else pick(r, CUT)
    L['shade'] = pick(r, SHADE)
    L['trim'] = pick(r, TRIM)
    acc = [a for a in (ACC_F if p['female'] else ACC_M) if not (child and a in ('a pipe at the belt', 'a jade thumb ring', 'jade earrings', 'a folding fan'))]
    L['accessory'] = pick(r, acc)
    if child and L['mark'] in ('a beauty mark on the cheek', 'a burn scar on one hand'): L['mark'] = 'freckles'
    if p['role'] == 'head': L['cut'] = 'the inner uniform'; L['shade'] = 'standard'
    if p['role'] in ROLE_MARK: L['role_mark'] = ROLE_MARK[p['role']]
    L['looks_age'] = la
    return L

VISIBLE = ['skin', 'hair', 'style', 'face', 'eyes', 'brows', 'mark', 'beard', 'build', 'height', 'cut', 'shade', 'trim', 'accessory']
STRONG = ['hair', 'style', 'mark', 'beard', 'cut', 'trim', 'accessory', 'skin', 'height', 'build']   # features you notice at a glance

def differ(a, b): return sum(1 for k in STRONG if a.get(k) != b.get(k))

def main():
    t = json.load(open(sys.argv[1])); P = t['people']
    order = sorted(P, key=lambda q: (P[q].get('gen') or 0, q.split(':')[0], int(''.join(c for c in q.split(':')[1] if c.isdigit()) or 0)))
    made = {}
    for q in order: made[q] = make(P, q, made)
    # uniqueness within each family seat group (people of one family, living or dead) and within each seat (who lives there)
    groups = defaultdict(list)
    for q, p in P.items():
        groups['fam:' + p['family']].append(q)
        if p.get('seat'): groups['seat:' + p['seat']].append(q)
    fixes = 0
    for _ in range(6):
        clash = 0
        for g, qs in groups.items():
            qs = sorted(qs)
            for i, a in enumerate(qs):
                for b in qs[:i]:
                    if differ(made[a], made[b]) < 2:
                        clash += 1; r = rng('reroll', a, fixes); fixes += 1
                        L = made[a]; pf = P[a]['female']
                        L['trim'] = pick(r, TRIM); L['brows'] = pick(r, BROWS); L['mark'] = pick(r, MARKS[13:])
        if not clash: break
    left = sum(1 for g, qs in groups.items() for i, a in enumerate(qs) for b in qs[:i] if differ(made[a], made[b]) < 2)
    same = sum(1 for g, qs in groups.items() for i, a in enumerate(qs) for b in qs[:i] if all(made[a].get(k) == made[b].get(k) for k in VISIBLE))
    json.dump(made, open(sys.argv[2], 'w'), ensure_ascii=False, indent=0)
    print(len(made), 'looks; rerolls', fixes, '; pairs under two differences', left, '; identical pairs', same)

if __name__ == '__main__': main()
