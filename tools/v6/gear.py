"""Spiritual gear (2.4.29, art and data only): 12 armour pieces (helm, vest, greaves, boots in cold iron, meteorite steel, spirit steel) and 9 accessories
(ring, pendant, belt clasp in cold iron, jade, spirit steel). Icons only; the pieces are worn in the menu's slots and are not drawn on the body.

Items:  <m>_spirit_helm|vest|greaves|boots (m = cold_iron, meteorite_steel, spirit_steel), <m>_ring|pendant|belt_clasp (m = cold_iron, jade, spirit_steel)
Data:   16 px icons, flat item models, item definitions, shaped recipes (†). The components (qi, gear), durability and rarity are set in V6Wares.
"""
import random
from PIL import Image, ImageChops
from .ids import *
from .pix import *
from .items import item_def, model_node
from .materials import shaped

ARMOUR_MATS = ['cold_iron', 'meteorite_steel', 'spirit_steel']
ACC_MATS = ['cold_iron', 'jade', 'spirit_steel']
PIECES = ['helm', 'vest', 'greaves', 'boots']
ACCESSORIES = ['ring', 'pendant', 'belt_clasp']
KIND = {'helm': 'head', 'vest': 'body', 'greaves': 'legs', 'boots': 'feet', 'ring': 'ring', 'pendant': 'pendant', 'belt_clasp': 'belt'}
INK = {'cold_iron': (20, 28, 44), 'meteorite_steel': (10, 10, 14), 'spirit_steel': (40, 56, 72), 'jade': (18, 52, 36)}


def pal(base):
    return {'l': shade(base, 1.3), 'm': base, 'd': shade(base, 0.7), 's': shade(base, 0.45), 'r': mix(base, (255, 255, 255), 0.6)}


RAMP = {'cold_iron': pal(hx('#5c7390')), 'meteorite_steel': pal(hx('#3a3844')), 'spirit_steel': pal(hx('#c4d6e6')), 'jade': pal(hx('#4fc88a'))}
GOLD = pal(hx('#e8b53a'))
GEM = {'cold_iron': hx('#9fe8ff'), 'jade': hx('#ffe58a'), 'spirit_steel': hx('#7ff4ff'), 'meteorite_steel': hx('#d8d8e8')}


def rnd(*k): return random.Random(repr(k))


def shape(piece):
    """The mask of a piece in unit coordinates (16 px)."""
    if piece == 'helm':
        return mask(16, lambda u: u.poly([(0.18, 0.84), (0.16, 0.44), (0.28, 0.22), (0.5, 0.12), (0.72, 0.22), (0.84, 0.44), (0.82, 0.84), (0.68, 0.84), (0.68, 0.6), (0.32, 0.6), (0.32, 0.84)]))
    if piece == 'vest':
        return mask(16, lambda u: u.poly([(0.08, 0.2), (0.32, 0.12), (0.42, 0.2), (0.58, 0.2), (0.68, 0.12), (0.92, 0.2), (0.88, 0.44), (0.76, 0.4), (0.76, 0.88), (0.24, 0.88), (0.24, 0.4), (0.12, 0.44)]))
    if piece == 'greaves':
        return mask(16, lambda u: u.poly([(0.22, 0.1), (0.78, 0.1), (0.82, 0.9), (0.56, 0.9), (0.5, 0.46), (0.44, 0.9), (0.18, 0.9)]))
    # boots: a pair, toes out, with a gap between
    left = [(0.22, 0.14), (0.42, 0.14), (0.42, 0.64), (0.46, 0.8), (0.46, 0.9), (0.08, 0.9), (0.08, 0.8), (0.22, 0.66)]
    right = [(1 - x, y) for x, y in left]
    return mask(16, lambda u: (u.poly(left), u.poly(right)))


def decor(im, m, piece, shp):
    """The look of a material over the shaded shape: frost lines, silver flecks, a cyan glow line."""
    r = rnd('gear', m, piece)
    mk = lambda fn: ImageChops.multiply(mask(16, fn), shp)
    if m == 'cold_iron':
        lines = mk(lambda u: (u.line([(0.24, 0.3), (0.34, 0.44)], 0.05), u.line([(0.7, 0.26), (0.62, 0.4)], 0.05), u.line([(0.3, 0.7), (0.4, 0.78)], 0.05), u.line([(0.66, 0.7), (0.74, 0.62)], 0.05)))
        return over(im, flat(lines, hx('#d8f0ff')))
    if m == 'meteorite_steel':
        flecks = Image.new('L', (16, 16), 0); fp = flecks.load(); sp = shp.load()
        for _ in range(60):
            x, y = r.randrange(16), r.randrange(16)
            if sp[x, y] > 100 and r.random() < 0.18: fp[x, y] = 255
        return over(im, flat(flecks, hx('#e8e8f4')))
    if m == 'spirit_steel':
        line = mk(lambda u: u.line([(0.18, 0.5), (0.82, 0.5)], 0.06))
        return over(im, flat(line, hx('#7ff4ff')))
    return im


def armour_icon(m, piece):
    shp = shape(piece)
    im = bevel(shp, RAMP[m])
    im = decor(im, m, piece, shp)
    if piece == 'helm':
        crest = mask(16, lambda u: u.line([(0.5, 0.14), (0.5, 0.42)], 0.07))
        im = over(im, flat(ImageChops.multiply(crest, shp), RAMP[m]['d']))
    if piece == 'greaves':
        band = mask(16, lambda u: u.rect(0.2, 0.2, 0.8, 0.28))
        im = over(im, flat(ImageChops.multiply(band, shp), RAMP[m]['s']))
    if piece == 'vest':
        belt = mask(16, lambda u: u.rect(0.24, 0.7, 0.76, 0.78))
        im = over(im, flat(ImageChops.multiply(belt, shp), RAMP[m]['s']))
    im = outline(im, INK[m])
    if m == 'spirit_steel': im = over(glow(shp, hx('#7ff4ff'), 1, 90), im)
    return im


def ring_icon(m):
    P = RAMP[m]
    band = mask(16, lambda u: u.ring(0.5, 0.58, 0.3, 0.1))
    im = bevel(band, P)
    stone = mask(16, lambda u: u.poly([(0.5, 0.06), (0.66, 0.2), (0.5, 0.36), (0.34, 0.2)]))
    setting = mask(16, lambda u: u.poly([(0.44, 0.3), (0.56, 0.3), (0.58, 0.38), (0.42, 0.38)]))
    im = over(im, bevel(setting, GOLD if m == 'jade' else P), bevel(stone, pal(GEM[m])), flat(mask(16, lambda u: u.ell(0.46, 0.17, 0.03)), (255, 255, 255)))
    return outline(im, INK[m])


def pendant_icon(m):
    P = RAMP[m]
    chain = mask(16, lambda u: (u.line([(0.14, 0.06), (0.3, 0.4), (0.5, 0.52)], 0.05), u.line([(0.86, 0.06), (0.7, 0.4), (0.5, 0.52)], 0.05)))
    im = flat(chain, GOLD['m'] if m == 'jade' else P['l'])
    drop = mask(16, lambda u: u.poly([(0.5, 0.48), (0.7, 0.64), (0.62, 0.86), (0.5, 0.94), (0.38, 0.86), (0.3, 0.64)]))
    frame = mask(16, lambda u: u.poly([(0.5, 0.5), (0.72, 0.65), (0.64, 0.88), (0.5, 0.96), (0.36, 0.88), (0.28, 0.65)]))
    inner = mask(16, lambda u: u.poly([(0.5, 0.58), (0.62, 0.68), (0.57, 0.82), (0.5, 0.88), (0.43, 0.82), (0.38, 0.68)]))
    im = over(im, bevel(frame, GOLD if m == 'jade' else P), bevel(inner, pal(GEM[m])), flat(mask(16, lambda u: u.ell(0.46, 0.68, 0.025)), (255, 255, 255)))
    return outline(im, INK[m])


def clasp_icon(m):
    P = RAMP[m]
    body = mask(16, lambda u: u.rrect(0.1, 0.26, 0.9, 0.74, 0.08))
    hole = mask(16, lambda u: u.rrect(0.3, 0.38, 0.7, 0.62, 0.04))
    im = bevel(ImageChops.subtract(body, hole), P)
    pin = mask(16, lambda u: u.line([(0.34, 0.5), (0.7, 0.5)], 0.07))
    studs = mask(16, lambda u: (u.ell(0.18, 0.5, 0.035), u.ell(0.82, 0.5, 0.035)))
    gem = mask(16, lambda u: u.poly([(0.5, 0.2), (0.58, 0.3), (0.5, 0.4), (0.42, 0.3)]))
    im = over(im, flat(pin, P['d']), flat(studs, GOLD['m']), bevel(gem, pal(GEM[m])))
    return outline(im, INK[m])


def ids():
    out = []
    for m in ARMOUR_MATS:
        for p in PIECES: out.append((f'{m}_spirit_{p}', m, p))
    for m in ACC_MATS:
        for a in ACCESSORIES: out.append((f'{m}_{a}', m, a))
    return out


# the crystal ids used in the recipes: armour by material, accessories one grade lower
ARMOUR_CRYSTAL = {'cold_iron': 'low', 'meteorite_steel': 'medium', 'spirit_steel': 'high'}
ACC_CRYSTAL = {'cold_iron': 'lowest', 'jade': 'low', 'spirit_steel': 'medium'}
INGOT = {'cold_iron': 'myriadthunder:cold_iron_ingot', 'meteorite_steel': 'myriadthunder:meteorite_steel_ingot', 'spirit_steel': 'myriadthunder:spirit_steel_ingot', 'jade': 'myriadthunder:jade'}


def write_all(c):
    n = 0
    for iid, m, p in ids():
        if p in PIECES: im = armour_icon(m, p)
        elif p == 'ring': im = ring_icon(m)
        elif p == 'pendant': im = pendant_icon(m)
        else: im = clasp_icon(m)
        c.save(im, f'item/{iid}')
        c.w(f'models/item/{iid}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"myriadthunder:item/{iid}"}})
        item_def(c, iid, model_node(iid)); n += 1
    # recipes (†): the vanilla armour shapes with the ingot, plus one qi crystal in the gap
    for m in ARMOUR_MATS:
        key = {"I": INGOT[m], "Q": f"myriadthunder:qi_crystal_{ARMOUR_CRYSTAL[m]}"}
        shaped(c, f'{m}_spirit_helm', ['III', 'IQI'], key, f'myriadthunder:{m}_spirit_helm', 1, 'equipment')
        shaped(c, f'{m}_spirit_vest', ['IQI', 'III', 'III'], key, f'myriadthunder:{m}_spirit_vest', 1, 'equipment')
        shaped(c, f'{m}_spirit_greaves', ['III', 'IQI', 'I I'], key, f'myriadthunder:{m}_spirit_greaves', 1, 'equipment')
        shaped(c, f'{m}_spirit_boots', ['I I', 'IQI'], key, f'myriadthunder:{m}_spirit_boots', 1, 'equipment')
    for m in ACC_MATS:
        iq = {"I": INGOT[m], "Q": f"myriadthunder:qi_crystal_{ACC_CRYSTAL[m]}"}
        shaped(c, f'{m}_ring', ['QI ', 'I I', ' I '], iq, f'myriadthunder:{m}_ring', 1, 'equipment')
        shaped(c, f'{m}_pendant', [' S ', 'I I', 'IQI'], {**iq, "S": "minecraft:string"}, f'myriadthunder:{m}_pendant', 1, 'equipment')
        shaped(c, f'{m}_belt_clasp', ['ILI'], {"I": INGOT[m], "L": "minecraft:leather"}, f'myriadthunder:{m}_belt_clasp', 1, 'equipment')
    return n
