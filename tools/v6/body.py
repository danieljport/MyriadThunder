"""Wave 2 icons: the 24 physiques (16 and 32 px), the six Inner Force Seas, the six Martial Souls and the seven Intent roundels.
Original pixel work: every shape is drawn in code. Hues follow the matching concept cuts (see tools/derive/palette.py and ASSETS.md)."""
import math
from PIL import Image
from .ids import *
from .pix import *
from .icons import bez

INK = (22, 12, 40)

# ------------------------------------------------------------------ ramps (light, mid, shadow, rim, glow)
WHITE = custom('#ffffff', '#d6dbe8', '#566078', '#ffffff', '#e8eeff')
BONE = custom('#fff8ec', '#d9d0c0', '#5e5448', '#ffffff', '#ffffff')
VIOLET = custom('#ecdcff', '#a47ce6', '#38206e', '#f6ecff', '#c8a8ff')
VINE = custom('#f2ffb4', '#9cca3c', '#35581a', '#ffffd0', '#d8f070')
LEAF = custom('#d4ffc4', '#5cba5c', '#1e5a30', '#eaffe0', '#8ae890')
GOLD = custom('#fff8c4', '#f4c24c', '#8a5614', '#ffffff', '#ffe27a')
BROWN = custom('#ecd0a8', '#a06e44', '#3c2616', '#f8e0c0', '#d09a64')
STONE = custom('#eed6b4', '#a8805a', '#40281a', '#f8e8d0', '#d0a070')
CRIMSON = custom('#ffb8a8', '#c81c34', '#400818', '#ffd8d0', '#ff6a70')
ORANGE = custom('#ffe4a8', '#f28c32', '#7a2a10', '#fff0c8', '#ffb060')
BLUE_SWORD = custom('#ecfdff', '#7ec2f2', '#284a86', '#ffffff', '#9de4fc')
SKIN = custom('#e8c8b0', '#b8887a', '#4a3430', '#f0d8c8', '#c89a8a')
CLOTH = custom('#b8b0a8', '#7c746e', '#34302e', '#d0c8c0', '#948c86')
SASH = custom('#d8786c', '#a83a30', '#4a1814', '#e89888', '#c05448')
GREY = custom('#d8d8e0', '#8a8a9a', '#3a3a48', '#f0f0f8', '#a8a8b8')
DARK = custom('#6a6478', '#2c2838', '#0c0a14', '#8a84a0', '#4a4458')


def render(size, layers, halo=None, line=INK):
    """layers: list of (draw function in unit coordinates, ramp). Shaded back to front, one-pixel outline round the union."""
    union = Image.new('L', (size, size), 0)
    parts = [Image.new('RGBA', (size, size), (0, 0, 0, 0))]
    for fn, r in layers:
        m = mask(size, fn)
        parts.append(bevel(m, r))
        union.paste(255, (0, 0), m)
    im = outline(over(*parts), line)
    if halo is not None:
        im = over(glow(union, halo, 1 if size <= 16 else 2, 130), im)
    return im


def sh(pts, dx, dy, s=1.0, cx=0.5, cy=0.5):
    return [(cx + (x - cx) * s + dx, cy + (y - cy) * s + dy) for x, y in pts]


def leaf_pts(x, y, ln, w, ang):
    base = bez((0, 0), (ln * 0.5, -w), (ln, 0), 10) + bez((ln, 0), (ln * 0.5, w), (0, 0), 10)
    a = math.radians(ang); c, s = math.cos(a), math.sin(a)
    return [(x + px * c - py * s, y + px * s + py * c) for px, py in base]


def flame_pts(cx, cy, w, h):
    return (bez((cx, cy - h), (cx - w * 1.5, cy - h * 0.1), (cx, cy + h), 12) + bez((cx, cy + h), (cx + w * 1.5, cy - h * 0.1), (cx, cy - h), 12))


def bolt_pts(cx, cy, s):
    return [(cx + 0.1 * s, cy - 0.42 * s), (cx - 0.24 * s, cy + 0.06 * s), (cx - 0.02 * s, cy + 0.06 * s), (cx - 0.12 * s, cy + 0.42 * s),
            (cx + 0.26 * s, cy - 0.1 * s), (cx + 0.04 * s, cy - 0.1 * s)]


def dia(cx, cy, rx, ry): return [(cx, cy - ry), (cx + rx, cy), (cx, cy + ry), (cx - rx, cy)]


def spiral(cx, cy, r0, r1, turns, n=36, start=0.0):
    return [(cx + (r0 + (r1 - r0) * t / n) * math.cos(start + turns * 2 * math.pi * t / n), cy + (r0 + (r1 - r0) * t / n) * math.sin(start + turns * 2 * math.pi * t / n)) for t in range(n + 1)]


def question(u):
    u.arc(0.5, 0.34, 0.2, 170, 395, 0.11)
    u.line([(0.66, 0.52), (0.5, 0.62), (0.5, 0.68)], 0.11)
    u.ell(0.5, 0.86, 0.07)


# ------------------------------------------------------------------ the 24 physiques
def p_ordinary():
    return [(lambda u: u.rrect(0.2, 0.55, 0.8, 0.95, 0.12), CLOTH), (lambda u: u.ell(0.5, 0.32, 0.18), SKIN),
            (lambda u: u.poly([(0.3, 0.58), (0.44, 0.58), (0.78, 0.9), (0.62, 0.9)]), SASH)], None


def p_ironbone():
    return [(lambda u: u.poly(dia(0.5, 0.5, 0.15, 0.4)), BONE), (lambda u: u.poly(rot(dia(0.22, 0.62, 0.1, 0.26), -18, 0.22, 0.62)), WHITE),
            (lambda u: u.poly(rot(dia(0.78, 0.62, 0.1, 0.26), 18, 0.78, 0.62)), WHITE)], hx('#e8eeff')


def p_spirit():
    return [(lambda u: (u.line(bez((0.3, 0.92), (0.0, 0.62), (0.34, 0.4)) + bez((0.34, 0.4), (0.6, 0.2), (0.4, 0.06)), 0.1), u.line(bez((0.66, 0.92), (0.96, 0.62), (0.62, 0.42)) + bez((0.62, 0.42), (0.4, 0.26), (0.62, 0.1)), 0.09)), VIOLET),
            (lambda u: u.ell(0.5, 0.52, 0.13), custom('#ffffff', '#e2d0ff', '#7a5ac0'))], hx('#c8a8ff')


def p_herbkin():
    return [(lambda u: u.line(bez((0.2, 0.92), (0.95, 0.66), (0.4, 0.08)), 0.08), custom('#a8c070', '#5a7a30', '#223414')),
            (lambda u: [u.poly(leaf_pts(*a)) for a in ((0.52, 0.72, 0.34, 0.12, -40), (0.46, 0.46, 0.3, 0.11, 200), (0.44, 0.2, 0.26, 0.1, -50))], VINE)], None


def p_goldenbone():
    return [(lambda u: u.ring(0.5, 0.5, 0.44, 0.08), GOLD), (lambda u: u.poly(dia(0.5, 0.5, 0.12, 0.3)), GOLD),
            (lambda u: u.poly(rot(dia(0.3, 0.56, 0.07, 0.2), -22, 0.3, 0.56)), GOLD), (lambda u: u.poly(rot(dia(0.7, 0.56, 0.07, 0.2), 22, 0.7, 0.56)), GOLD)], hx('#ffe27a')


def p_woodspirit():
    return [(lambda u: u.line([(0.5, 0.94), (0.5, 0.5)], 0.08), BROWN),
            (lambda u: (u.poly(leaf_pts(0.5, 0.62, 0.5, 0.17, -125)), u.poly(leaf_pts(0.5, 0.62, 0.5, 0.17, -55))), LEAF),
            (lambda u: u.poly(leaf_pts(0.5, 0.52, 0.28, 0.1, -90)), VINE)], None


def p_water():
    return [(lambda u: u.line(spiral(0.5, 0.5, 0.02, 0.4, 1.8, 40), 0.1), custom('#dff4ff', '#4a90e6', '#12388a', '#ffffff', '#9ae0fc')),
            (lambda u: u.poly(bez((0.5, 0.74), (0.34, 0.88), (0.5, 0.96)) + bez((0.5, 0.96), (0.66, 0.88), (0.5, 0.74))), RAMP['water'])], hx('#9ae0fc')


def p_fire():
    return [(lambda u: u.poly(flame_pts(0.5, 0.52, 0.3, 0.42)), custom('#ffe488', '#f2541c', '#6a1408', '#fff6c0', '#ff9a4c')),
            (lambda u: u.poly(flame_pts(0.5, 0.68, 0.16, 0.2)), custom('#ffffe0', '#ffd24c', '#e86a14', '#ffffff', '#ffe27a'))], hx('#ff9a4c')


def p_earth():
    return [(lambda u: u.poly([(0.16, 0.9), (0.2, 0.5), (0.4, 0.26), (0.62, 0.3), (0.82, 0.54), (0.86, 0.9)]), STONE),
            (lambda u: u.poly([(0.05, 0.9), (0.1, 0.66), (0.26, 0.62), (0.3, 0.9)]), custom('#e0c8a8', '#8a6444', '#34201a')),
            (lambda u: u.line([(0.5, 0.3), (0.46, 0.52), (0.58, 0.7), (0.52, 0.9)], 0.04, 0), STONE)], None


def p_thunder():
    return [(lambda u: u.poly(bolt_pts(0.5, 0.5, 1.0)), custom('#f6eaff', '#a47cf0', '#3a1e80', '#ffffff', '#d0b0ff')),
            (lambda u: u.poly(bolt_pts(0.8, 0.28, 0.42)), custom('#ffffff', '#d8c4ff', '#6a48b8'))], hx('#b690ff')


def p_wind():
    return [(lambda u: (u.line(bez((0.1, 0.34), (0.5, 0.18), (0.78, 0.3)) + bez((0.78, 0.3), (0.94, 0.4), (0.82, 0.52)), 0.09),
                        u.line(bez((0.08, 0.56), (0.5, 0.42), (0.9, 0.6)) + bez((0.9, 0.6), (1.0, 0.7), (0.84, 0.76)), 0.09),
                        u.line(bez((0.16, 0.8), (0.46, 0.7), (0.66, 0.84)), 0.08)), RAMP['wind'])], hx('#9bdbcd')


def p_ice():
    def f(u):
        for i in range(3):
            a = math.radians(i * 60 - 90)
            u.line([(0.5 - 0.42 * math.cos(a), 0.5 - 0.42 * math.sin(a)), (0.5 + 0.42 * math.cos(a), 0.5 + 0.42 * math.sin(a))], 0.09)
        for i in range(6):
            a = math.radians(i * 60 - 90)
            u.poly(dia(0.5 + 0.3 * math.cos(a), 0.5 + 0.3 * math.sin(a), 0.07, 0.07))
    return [(f, RAMP['ice']), (lambda u: u.poly([(0.5 + 0.12 * math.cos(math.radians(60 * i)), 0.5 + 0.12 * math.sin(math.radians(60 * i))) for i in range(6)]), custom('#ffffff', '#d8f6ff', '#6a9ac8'))], hx('#b6defb')


def p_nineyang():
    def rays(u):
        for i in range(9):
            a = i * 40 - 90
            u.poly(rot([(0.5 - 0.06, 0.5 - 0.3), (0.5, 0.5 - 0.47), (0.5 + 0.06, 0.5 - 0.3)], a + 90, 0.5, 0.5))
    return [(rays, RAMP['yang']), (lambda u: u.ring(0.5, 0.5, 0.27, 0.1), GOLD), (lambda u: u.ell(0.5, 0.5, 0.1), custom('#ffffff', '#fff0a0', '#e6a032'))], hx('#ffd25a')


def p_nineyin():
    return [(lambda u: u.ring(0.5, 0.5, 0.44, 0.07), RAMP['yin']), (lambda u: (u.ell(0.48, 0.5, 0.27), u.ell(0.6, 0.44, 0.23, fill=0)), custom('#f4f8ff', '#b8d0f8', '#4a64a8', '#ffffff', '#d8e8ff')),
            (lambda u: [u.ell(0.5 + 0.34 * math.cos(math.radians(a)), 0.5 + 0.34 * math.sin(math.radians(a)), 0.035) for a in range(0, 360, 40)], WHITE)], hx('#8aa0ff')


def p_sword():
    return [(lambda u: u.ring(0.5, 0.5, 0.45, 0.06), BLUE_SWORD),
            (lambda u: u.poly([(0.5, 0.1), (0.57, 0.22), (0.57, 0.66), (0.43, 0.66), (0.43, 0.22)]), custom('#ffffff', '#cfeaff', '#4a78b8', '#ffffff', '#9de4fc')),
            (lambda u: u.rect(0.32, 0.64, 0.68, 0.7), GOLD), (lambda u: u.rect(0.46, 0.7, 0.54, 0.86), BROWN)], hx('#9de4fc')


def p_thundertempered():
    cloud = lambda u: (u.ell(0.28, 0.32, 0.18, 0.14), u.ell(0.5, 0.26, 0.2, 0.17), u.ell(0.72, 0.34, 0.18, 0.14), u.rect(0.28, 0.32, 0.72, 0.44))
    return [(cloud, custom('#8a7aa8', '#4e4268', '#1c1430', '#b8a8d8', '#6a5a88')), (lambda u: u.poly(bolt_pts(0.52, 0.7, 0.62)), custom('#fffff0', '#ffe24c', '#b86a10', '#ffffff', '#ffe98a'))], hx('#a47cf0')


def p_asura():
    wing = lambda u: u.poly([(0.08, 0.64), (0.3, 0.3), (0.56, 0.08), (0.94, 0.3), (0.8, 0.5), (0.88, 0.7), (0.64, 0.6), (0.6, 0.86), (0.44, 0.64), (0.3, 0.82), (0.22, 0.62)])
    return [(wing, CRIMSON), (lambda u: u.poly(bez((0.5, 0.4), (0.38, 0.54), (0.5, 0.64)) + bez((0.5, 0.64), (0.62, 0.54), (0.5, 0.4))), custom('#ffe0d8', '#ff4a4a', '#7a0818'))], hx('#ff6a70')


def p_longevity():
    def wreath(u):
        for i in range(6):
            a = i * 60 - 90; r = 0.24
            u.poly(leaf_pts(0.5 + r * math.cos(math.radians(a)), 0.5 + r * math.sin(math.radians(a)), 0.3, 0.12, a + 70))
    def wreath2(u):
        for i in range(6):
            a = i * 60 - 60; r = 0.22
            u.poly(leaf_pts(0.5 + r * math.cos(math.radians(a)), 0.5 + r * math.sin(math.radians(a)), 0.24, 0.09, a + 70))
    return [(wreath, LEAF), (wreath2, GOLD), (lambda u: u.ell(0.5, 0.5, 0.07), GOLD)], None


def p_luck():
    return [(lambda u: (u.ell(0.46, 0.56, 0.34), u.rect(0.38, 0.48, 0.54, 0.64, 0)), GOLD), (lambda u: u.ring(0.46, 0.56, 0.3, 0.04), custom('#fffbe0', '#ffe27a', '#b07818')),
            (lambda u: (u.star(0.82, 0.2, 0.17, 0.05, 4), u.star(0.16, 0.2, 0.09, 0.03, 4)), custom('#ffffff', '#fffbe0', '#e8c860', '#ffffff', '#ffffff'))], hx('#ffe27a')


def p_severed():
    return [(lambda u: (u.line([(0.14, 0.18), (0.36, 0.34), (0.3, 0.44)], 0.08), u.line([(0.46, 0.42), (0.62, 0.56), (0.5, 0.66)], 0.08), u.line([(0.64, 0.72), (0.86, 0.9)], 0.08),
                        u.line([(0.7, 0.14), (0.52, 0.28)], 0.06), u.line([(0.2, 0.6), (0.3, 0.78), (0.18, 0.9)], 0.06)), custom('#ffc0b0', '#e0382c', '#480c10', '#ffe0d8', '#ff6a5a'))], hx('#ff6a5a')


def p_chaos():
    spots = [(0.34, 0.34, 0.2, '#ff5a5a'), (0.68, 0.32, 0.17, '#5ab4ff'), (0.7, 0.68, 0.2, '#7ae070'), (0.3, 0.7, 0.17, '#ffd24c'), (0.5, 0.52, 0.15, '#c890ff')]
    return [((lambda u, s=s: u.ell(s[0], s[1], s[2])), custom(mixhex(s[3], '#ffffff', 0.55), s[3], mixhex(s[3], '#201030', 0.65))) for s in spots], None


def mixhex(a, b, t):
    c = mix(hx(a), hx(b), t)
    return '#%02x%02x%02x' % c


def p_dao():
    def black(u):
        u.ell(0.5, 0.5, 0.45)
    def white(u):
        u.pie(0.5, 0.5, 0.45, -90, 90)
        u.ell(0.5, 0.27, 0.225, fill=255); u.ell(0.5, 0.73, 0.225, fill=0)
    return [(black, DARK), (lambda u: (white(u),), custom('#ffffff', '#f0f0f8', '#9a98b0', '#ffffff', '#ffffff')),
            (lambda u: u.ell(0.5, 0.73, 0.07), custom('#ffffff', '#f0f0f8', '#9a98b0')), (lambda u: u.ell(0.5, 0.27, 0.07), DARK)], hx('#c8c8ff')


def p_vajra():
    return [(lambda u: u.poly(dia(0.5, 0.5, 0.17, 0.44)), GOLD), (lambda u: u.poly(rot(dia(0.2, 0.62, 0.1, 0.28), -26, 0.2, 0.62)), GOLD),
            (lambda u: u.poly(rot(dia(0.8, 0.62, 0.1, 0.28), 26, 0.8, 0.62)), GOLD), (lambda u: u.ell(0.5, 0.5, 0.07), custom('#ffffff', '#fff4c0', '#c88a1c'))], hx('#ffe27a')


def p_twin():
    return [(lambda u: u.pie(0.5, 0.5, 0.46, 92, 268), RAMP['water']),
            (lambda u: u.pie(0.5, 0.5, 0.46, -88, 88), ORANGE),
            (lambda u: u.line([(0.5, 0.1), (0.5, 0.9)], 0.04, 0), GOLD)], None


def p_unknown():
    return [(lambda u: u.ell(0.5, 0.5, 0.46), custom('#c8c8d8', '#7a7a90', '#2a2a3a', '#eeeef8', '#9898b0')), (question, custom('#ffffff', '#f0f0f8', '#a8a8c0'))], None


PHYS_FN = {'ordinary': p_ordinary, 'ironbone': p_ironbone, 'spiritsensing': p_spirit, 'herbkin': p_herbkin, 'goldenbone': p_goldenbone, 'woodspirit': p_woodspirit,
           'profoundwater': p_water, 'firespirit': p_fire, 'greatearth': p_earth, 'thunderspirit': p_thunder, 'windspirit': p_wind, 'icesoul': p_ice,
           'nineyang': p_nineyang, 'nineyin': p_nineyin, 'innatesword': p_sword, 'thundertempered': p_thundertempered, 'asurablood': p_asura,
           'evergreenlife': p_longevity, 'heavenfavoured': p_luck, 'severed': p_severed, 'chaos': p_chaos, 'heavendao': p_dao, 'vajrabody': p_vajra,
           'twinpath': p_twin, 'unknown': p_unknown}
# the concept cut each physique follows (Appendix C.1), for ASSETS.md
PHYS_REF = {'ordinary': 'phys_ordinary', 'ironbone': 'phys_iron_bone', 'spiritsensing': 'phys_spirit_sense', 'herbkin': 'phys_herb_kin', 'goldenbone': 'phys_metal',
            'woodspirit': 'phys_wood', 'profoundwater': 'phys_water', 'firespirit': 'phys_fire', 'greatearth': 'phys_earth', 'thunderspirit': 'phys_lightning',
            'windspirit': 'phys_wind', 'icesoul': 'phys_ice', 'nineyang': 'phys_nine_yang', 'nineyin': 'phys_nine_yin', 'innatesword': 'phys_sword',
            'thundertempered': 'phys_thunder', 'asurablood': 'phys_demonic', 'evergreenlife': 'phys_longevity', 'heavenfavoured': 'phys_luck',
            'severed': 'phys_severed', 'chaos': 'phys_chaos', 'heavendao': 'phys_dao', 'vajrabody': 'phys_vajra', 'twinpath': 'phys_dual', 'unknown': 'phys_* (none)'}


def physique_icon(pid, size):
    layers, halo = PHYS_FN[pid]()
    return render(size, layers, halo)


# ------------------------------------------------------------------ Inner Force Sea (6 grades) and Martial Soul (6 grades)
def sea_icon(k, size=32):
    """k from 1 to 6: a disc of qi with a spiral that grows from one pale arm to a crowned, golden sea."""
    t = (k - 1) / 5
    lo = custom('#ffe8e0', '#e8a090', '#7a4038', '#fff4f0', '#ffb0a0'); hi = custom('#ffffe0', '#ffc060', '#e05a18', '#ffffff', '#ffe27a')
    r = {key: mix(lo[key], hi[key], t) for key in lo}
    d0 = custom('#9a5a58', '#5a2428', '#1c0a12', '#b07870', '#7a3a3a'); d1 = custom('#c04a30', '#8a1c18', '#240808', '#e0705a', '#b03828')
    disc = {key: mix(d0[key], d1[key], t) for key in d0}
    turns = 0.85 + 0.2 * k; arms = 1
    def arm_fn(u):
        for a in range(arms):
            u.line(spiral(0.5, 0.5, 0.06, 0.37, turns, 44, a * math.pi), 0.1)
    layers = [(lambda u: u.ell(0.5, 0.5, 0.45), disc), (arm_fn, r), (lambda u: u.ell(0.5, 0.5, 0.07 + 0.014 * k), custom('#ffffff', '#fff6c8', '#f0a040'))]
    if k >= 5:
        layers.insert(1, (lambda u: u.ring(0.5, 0.5, 0.45, 0.05), GOLD))
    if k == 6:
        layers.append((lambda u: [u.ell(0.5 + 0.45 * math.cos(math.radians(a)), 0.5 + 0.45 * math.sin(math.radians(a)), 0.045) for a in range(0, 360, 60)], custom('#ffffff', '#fff4c0', '#e0a830')))
    return render(size, layers, hx('#ff9a4c') if k >= 4 else None)


SOUL_COL = {1: ('#eec8aa', '#8a6a5a', '#392c27'), 2: ('#fce5b6', '#b8905a', '#4a382e'), 3: ('#fde7b0', '#e08a40', '#4b3427'),
            4: ('#e0f2ff', '#6a8cc8', '#233856'), 5: ('#ffb4a0', '#c83a3a', '#3d1a1a'), 6: ('#fff4c4', '#f0b838', '#523b2e')}


def soul_icon(k, size=32):
    l, m, s = SOUL_COL[k]
    r = custom(l, m, s)
    ring = lambda u: u.ring(0.5, 0.5, 0.45, 0.05)
    def petals(n, ln, w, off=0):
        def f(u):
            for i in range(n):
                u.poly(leaf_pts(0.5, 0.5, ln, w, i * 360 / n + off))
        return f
    layers = [(ring, r)]
    if k == 1: layers.append((lambda u: u.ell(0.5, 0.5, 0.2), r))
    elif k == 2: layers += [(petals(4, 0.36, 0.1, 45), r), (lambda u: u.ell(0.5, 0.5, 0.14), GOLD)]
    elif k == 3: layers += [(petals(6, 0.4, 0.11), r), (lambda u: u.ell(0.5, 0.5, 0.13), GOLD)]
    elif k == 4: layers += [(lambda u: u.star(0.5, 0.5, 0.38, 0.14, 8), r), (lambda u: u.ell(0.5, 0.5, 0.12), custom('#ffffff', '#e0f2ff', '#6a8cc8'))]
    elif k == 5: layers += [(lambda u: [u.poly(flame_pts(0.5 + 0.28 * math.cos(math.radians(a - 90)), 0.5 + 0.28 * math.sin(math.radians(a - 90)), 0.07, 0.17)) for a in range(0, 360, 60)], r), (lambda u: u.ell(0.5, 0.5, 0.15), custom('#ffe0d0', '#ff7a5a', '#7a1a1a'))]
    else: layers += [(lambda u: u.star(0.5, 0.5, 0.4, 0.2, 12), r), (lambda u: u.ring(0.5, 0.5, 0.25, 0.05), GOLD), (lambda u: u.ell(0.5, 0.5, 0.11), custom('#ffffff', '#fff4c4', '#e0a830'))]
    return render(size, layers, hx(m), line=INK)


# ------------------------------------------------------------------ the seven Martial Intent roundels
INTENT_IDS = ['sword', 'blade', 'fist', 'palm', 'spear', 'body', 'taiji']
INTENT_COL = {'sword': '#9de4fc', 'blade': '#ffc860', 'fist': '#ff8a5a', 'palm': '#c8a8ff', 'spear': '#8ae890', 'body': '#ffd25a', 'taiji': '#e8e8f4'}


def g_sword(u):
    u.poly([(0.74, 0.04), (0.96, 0.06), (0.94, 0.28), (0.4, 0.82), (0.2, 0.62)])
    u.poly([(0.1, 0.6), (0.4, 0.9), (0.3, 1.0), (0.0, 0.7)])
    u.line([(0.2, 0.8), (0.06, 0.94)], 0.12)
def g_blade(u):
    u.poly(bez((0.96, 0.04), (1.04, 0.7), (0.34, 0.8)) + bez((0.34, 0.8), (0.46, 0.36), (0.96, 0.04))[1:])
    u.line([(0.34, 0.74), (0.1, 0.96)], 0.14); u.rect(0.24, 0.66, 0.46, 0.8)
def g_fist(u):
    for i in range(4): u.rrect(0.2 + i * 0.17, 0.2, 0.34 + i * 0.17, 0.5, 0.05)
    u.rrect(0.2, 0.4, 0.84, 0.88, 0.1)
    u.rrect(0.04, 0.5, 0.36, 0.68, 0.07)
    u.line([(0.4, 0.6), (0.82, 0.6)], 0.05, 0)
def g_palm(u):
    for x, top in ((0.24, 0.16), (0.4, 0.04), (0.56, 0.02), (0.72, 0.12)): u.rrect(x, top, x + 0.12, 0.56, 0.05)
    u.rrect(0.2, 0.46, 0.86, 0.9, 0.1)
    u.poly([(0.22, 0.74), (0.0, 0.5), (0.08, 0.4), (0.3, 0.6)])
def g_spear(u):
    u.line([(0.08, 0.92), (0.66, 0.34)], 0.12)
    u.poly([(0.58, 0.44), (0.5, 0.22), (0.98, 0.02), (0.78, 0.5)])
    u.line([(0.4, 0.56), (0.52, 0.68)], 0.1)
def g_body(u):
    u.ell(0.5, 0.2, 0.11)
    u.poly([(0.18, 0.34), (0.82, 0.34), (0.74, 0.5), (0.64, 0.92), (0.36, 0.92), (0.26, 0.5)])
    u.rrect(0.04, 0.34, 0.22, 0.62, 0.05); u.rrect(0.78, 0.34, 0.96, 0.62, 0.05)
def g_taiji(u):
    u.ring(0.5, 0.5, 0.44, 0.06)
    u.pie(0.5, 0.5, 0.4, -90, 90)
    u.ell(0.5, 0.3, 0.2, fill=255); u.ell(0.5, 0.7, 0.2, fill=0)
    u.ell(0.5, 0.3, 0.06, fill=0); u.ell(0.5, 0.7, 0.06, fill=255)


GLYPH_INTENT = {'sword': g_sword, 'blade': g_blade, 'fist': g_fist, 'palm': g_palm, 'spear': g_spear, 'body': g_body, 'taiji': g_taiji}


def intent_icon(name, size=32):
    c = hx(INTENT_COL[name])
    fg = custom(mixhex(INTENT_COL[name], '#ffffff', 0.7), INTENT_COL[name], mixhex(INTENT_COL[name], '#101020', 0.6))
    back = custom('#3a2e4a', '#2c2438', '#2c2438', '#8a7a9a', '#1a1424')
    def glyph(u):
        s = 0.74
        sub = Scaled(u, 0.13, 0.13, s)
        GLYPH_INTENT[name](sub)
    layers = [(lambda u: u.ell(0.5, 0.5, 0.47), back), (lambda u: u.ring(0.5, 0.5, 0.47, 0.06), GOLD), (glyph, fg)]
    return render(size, layers, c, line=INK)


class Scaled:
    """Forwards drawing calls with coordinates squeezed into a sub-square of the unit canvas."""
    def __init__(self, u, ox, oy, s): self.u, self.ox, self.oy, self.s = u, ox, oy, s
    def _p(self, pts): return [(self.ox + x * self.s, self.oy + y * self.s) for x, y in pts]
    def poly(self, pts, fill=255): self.u.poly(self._p(pts), fill)
    def line(self, pts, w, fill=255): self.u.line(self._p(pts), w * self.s, fill)
    def ell(self, cx, cy, rx, ry=None, fill=255): self.u.ell(self.ox + cx * self.s, self.oy + cy * self.s, rx * self.s, None if ry is None else ry * self.s, fill)
    def ring(self, cx, cy, r, w, fill=255): self.u.ring(self.ox + cx * self.s, self.oy + cy * self.s, r * self.s, w * self.s, fill)
    def rect(self, x0, y0, x1, y1, fill=255): self.u.rect(self.ox + x0 * self.s, self.oy + y0 * self.s, self.ox + x1 * self.s, self.oy + y1 * self.s, fill)
    def rrect(self, x0, y0, x1, y1, r, fill=255): self.u.rrect(self.ox + x0 * self.s, self.oy + y0 * self.s, self.ox + x1 * self.s, self.oy + y1 * self.s, r * self.s, fill)
    def arc(self, cx, cy, r, a0, a1, w, fill=255, n=24): self.u.arc(self.ox + cx * self.s, self.oy + cy * self.s, r * self.s, a0, a1, w * self.s, fill, n)
    def star(self, cx, cy, ro, ri, n, rot=-90, fill=255): self.u.star(self.ox + cx * self.s, self.oy + cy * self.s, ro * self.s, ri * self.s, n, rot, fill)
    def pie(self, cx, cy, r, a0, a1, fill=255): self.u.pie(self.ox + cx * self.s, self.oy + cy * self.s, r * self.s, a0, a1, fill)


def write_all(save):
    n = 0
    for pid in PHYS_FN:
        save(physique_icon(pid, 16), f'gui/physique/{pid}'); save(physique_icon(pid, 32), f'gui/physique32/{pid}'); n += 2
    for k in range(1, 7):
        save(sea_icon(k), f'gui/sea/sea_{k:02d}'); save(soul_icon(k), f'gui/msoul/msoul_{k:02d}'); n += 2
    for name in INTENT_IDS: save(intent_icon(name), f'gui/intent/{name}'); n += 1
    return n
