"""Formations I (2.4.25, art and data only): four array cores, four paper talismans and the formation token.

Blocks:  barrier_array, attack_array, healing_array, sealing_array (a stone plinth with a glyph disc; light 6, 6, 6, 4)
Items:   barrier_talisman, attack_talisman, healing_talisman, sealing_talisman (yellow paper, a seal in the type's colour; stack 16), formation_token (jade token on a cyan cord)
Data:    block models, blockstates, item definitions, loot (the block itself), shaped and shapeless recipes, the pickaxe tag (in __init__).
"""
import math
import random
from PIL import Image
from .ids import *
from .pix import *
from .items import item_def
from .people import C
from .materials import JADE, shaped, shapeless, self_drop, _box

INK = (34, 28, 26)
TYPES = ['barrier', 'attack', 'healing', 'sealing']
# seal / glyph colours per type: (bright, mid, dark)
COL = {'barrier': (hx('#9ff0ff'), hx('#38b8d8'), hx('#14607a')),
       'attack': (hx('#ffd86a'), hx('#d8402a'), hx('#7a1814')),
       'healing': (hx('#b8ff9a'), hx('#44b05a'), hx('#1c5a30')),
       'sealing': (hx('#d8a8ff'), hx('#8a48d8'), hx('#3a1a6a')),
       # Formations II (2.4.30): thermal, tribulation, sacrifice
       'thermal': (hx('#ffd23a'), hx('#ff6a1a'), hx('#5a1004')),
       'tribulation': (hx('#efe4ff'), hx('#b090f0'), hx('#4a3a8a')),
       'sacrifice': (hx('#f0e6e0'), hx('#8a1a1a'), hx('#4a0a0e'))}
NEW_ARRAYS = ['thermal', 'tribulation', 'sacrifice']
RIM = {'tribulation': (206, 210, 222), 'sacrifice': (232, 226, 206)}   # a silver rim, a bone-white rim; the others take the type's mid colour
# what goes on top of the plinth and into the talisman
INGREDIENT = {'barrier': 'myriadthunder:jade', 'attack': 'myriadthunder:cold_iron_ingot', 'healing': 'myriadthunder:spirit_herb', 'sealing': 'minecraft:ender_pearl'}


def rnd(*k): return random.Random(repr(k))


# ------------------------------------------------------------------ glyphs, in unit coordinates inside a box (x0, y0, x1, y1)
def glyph_mask(kind, S, box):
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    def X(u): return x0 + u * w
    def Y(v): return y0 + v * h

    def draw(u):
        if kind == 'barrier':
            # a ring with a square inside: the ward
            u.ring(X(0.5), Y(0.5), 0.5 * w, 0.12 * w)
            u.line([(X(0.3), Y(0.3)), (X(0.7), Y(0.3)), (X(0.7), Y(0.7)), (X(0.3), Y(0.7)), (X(0.3), Y(0.3))], 0.07 * w)
        elif kind == 'attack':
            # two crossed swords
            u.line([(X(0.14), Y(0.86)), (X(0.86), Y(0.14))], 0.10 * w)
            u.line([(X(0.14), Y(0.14)), (X(0.86), Y(0.86))], 0.10 * w)
            u.line([(X(0.2), Y(0.5)), (X(0.38), Y(0.68))], 0.07 * w)
            u.line([(X(0.8), Y(0.5)), (X(0.62), Y(0.68))], 0.07 * w)
        elif kind == 'healing':
            # a lotus: a tall middle petal, two side petals and a base line
            u.poly([(X(0.5), Y(0.04)), (X(0.68), Y(0.46)), (X(0.5), Y(0.78)), (X(0.32), Y(0.46))])
            u.poly([(X(0.08), Y(0.26)), (X(0.38), Y(0.5)), (X(0.34), Y(0.8)), (X(0.06), Y(0.56))])
            u.poly([(X(0.92), Y(0.26)), (X(0.62), Y(0.5)), (X(0.66), Y(0.8)), (X(0.94), Y(0.56))])
            u.line([(X(0.14), Y(0.94)), (X(0.86), Y(0.94))], 0.1 * h)
        elif kind == 'thermal':
            # a flame with a hollow heart, over one bar of the fire trigram
            u.poly([(X(0.56), Y(0.0)), (X(0.72), Y(0.28)), (X(0.84), Y(0.58)), (X(0.72), Y(0.82)), (X(0.5), Y(0.9)), (X(0.28), Y(0.82)), (X(0.16), Y(0.58)), (X(0.3), Y(0.4)), (X(0.4), Y(0.52)), (X(0.46), Y(0.22))])
            u.poly([(X(0.5), Y(0.42)), (X(0.62), Y(0.62)), (X(0.5), Y(0.76)), (X(0.38), Y(0.62))], fill=0)
            u.rect(X(0.14), Y(0.94), X(0.86), Y(1.0))
        elif kind == 'tribulation':
            # a lightning bolt
            u.poly([(X(0.6), Y(0.0)), (X(0.22), Y(0.58)), (X(0.46), Y(0.58)), (X(0.34), Y(1.0)), (X(0.8), Y(0.38)), (X(0.54), Y(0.38)), (X(0.74), Y(0.0))])
        elif kind == 'sacrifice':
            # a circle round a dot, four ticks outside it: the altar ring
            u.ring(X(0.5), Y(0.5), 0.36 * w, 0.1 * w)
            u.ell(X(0.5), Y(0.5), 0.1 * w)
            for a in (0.0, 0.25, 0.5, 0.75):
                import math as _m
                cx, cy = 0.5 + 0.46 * _m.cos(a * 2 * _m.pi), 0.5 + 0.46 * _m.sin(a * 2 * _m.pi)
                u.ell(X(cx), Y(cy), 0.06 * w)
        else:
            # a lock: the shackle over a body with a keyhole, for sealing and binding
            u.arc(X(0.5), Y(0.32), 0.26 * w, 180, 360, 0.11 * w)
            u.line([(X(0.24), Y(0.32)), (X(0.24), Y(0.46))], 0.11 * w)
            u.line([(X(0.76), Y(0.32)), (X(0.76), Y(0.46))], 0.11 * w)
            u.rect(X(0.12), Y(0.46), X(0.88), Y(0.94))
            u.ell(X(0.5), Y(0.64), 0.07 * w, fill=0)
            u.rect(X(0.46), Y(0.64), X(0.54), Y(0.82), fill=0)
    return mask(S, draw)


# ------------------------------------------------------------------ item icons (16 px)
def talisman_tex(kind):
    bright, mid, dark = COL[kind]
    pl, pm = hx('#f6e49c'), hx('#e2bb52')
    paper = mask(16, lambda u: u.poly([(0.26, 0.04), (0.74, 0.04), (0.74, 0.84), (0.5, 0.74), (0.26, 0.84)]))
    im = bevel(paper, {'l': pl, 'm': pm, 'd': mix(pm, hx('#8a5a20'), 0.35), 's': mix(pm, hx('#5a3a20'), 0.5), 'r': (255, 255, 240)})
    # the seal: a coloured glyph block in the middle, with a thin edge of the same colour at the head
    seal = mask(16, lambda u: u.rect(0.32, 0.12, 0.68, 0.5))
    im = over(im, flat(seal, mix(mid, dark, 0.25)))
    g = glyph_mask(kind, 16, (0.35, 0.15, 0.65, 0.47))
    im = over(im, flat(g, bright))
    # three short strokes of ink below the seal, as a spell is written
    ink = mask(16, lambda u: (u.line([(0.38, 0.56), (0.62, 0.56)], 0.05), u.line([(0.4, 0.64), (0.6, 0.64)], 0.05)))
    im = over(im, flat(ink, shade(mid, 0.8)))
    tassel = mask(16, lambda u: u.line([(0.5, 0.84), (0.5, 0.97)], 0.05))
    im = over(im, flat(tassel, mid))
    return outline(im, shade(mix(dark, (22, 12, 40), 0.5), 0.8))


def token_tex():
    P = JADE
    disc = mask(16, lambda u: u.ell(0.5, 0.56, 0.32))
    hole = mask(16, lambda u: u.ell(0.5, 0.56, 0.1))
    from PIL import ImageChops
    im = bevel(ImageChops.subtract(disc, hole), P)
    rim = ImageChops.subtract(disc, mask(16, lambda u: u.ell(0.5, 0.56, 0.24)))
    im = over(im, flat(ImageChops.subtract(rim, hole), P['l']))
    cord = mask(16, lambda u: (u.line([(0.5, 0.26), (0.4, 0.1), (0.5, 0.04)], 0.06), u.line([(0.5, 0.26), (0.6, 0.1), (0.5, 0.04)], 0.06)))
    knot = mask(16, lambda u: u.ell(0.5, 0.26, 0.06))
    cy = COL['barrier']
    im = over(im, flat(cord, cy[1]), flat(knot, cy[0]))
    tail = mask(16, lambda u: (u.line([(0.5, 0.84), (0.44, 0.97)], 0.05), u.line([(0.5, 0.84), (0.56, 0.97)], 0.05)))
    im = over(im, flat(tail, cy[1]))
    return outline(im, INK)


# ------------------------------------------------------------------ block textures (16 px)
def plinth_tex():
    """Pale carved stone with a darker rim: the plinth every array stands on."""
    im = Image.new('RGBA', (16, 16)); px = im.load(); r = rnd('plinth')
    base = (146, 148, 152)
    for y in range(16):
        for x in range(16):
            c = shade(base, 0.9 + 0.2 * r.random())
            if x in (0, 15) or y in (0, 15): c = shade(base, 0.62)
            elif x in (1, 14) or y in (1, 14): c = shade(base, 1.18)
            px[x, y] = C(c)
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)): px[x, y] = C(shade(base, 0.7))
    return im


def disc_tex(kind):
    """The glyph disc seen from above: a dark round plate in the type's colour with the glyph lit, set on a square of plinth stone."""
    bright, mid, dark = COL[kind]
    im = plinth_tex(); px = im.load(); r = rnd('disc', kind)
    plate = mask(16, lambda u: u.ell(0.5, 0.5, 0.47))
    base = mix(dark, (16, 14, 22), 0.55) if kind != 'barrier' else mix(JADE['d'], (10, 40, 30), 0.35)
    if kind == 'sacrifice': base = mix(dark, (20, 6, 8), 0.3)
    if kind == 'thermal': base = mix(dark, (14, 4, 4), 0.5)
    plate_im = bevel(plate, {'l': shade(base, 1.5), 'm': base, 'd': shade(base, 0.7), 's': shade(base, 0.5), 'r': mix(base, (255, 255, 255), 0.4)})
    im = over(im, plate_im)
    g = glyph_mask(kind, 16, (0.2, 0.2, 0.8, 0.8))
    rim = mask(16, lambda u: u.ring(0.5, 0.5, 0.45, 0.05))
    im = over(im, flat(rim, RIM.get(kind, mid)), flat(g, bright))
    if kind == 'thermal':
        # ember glow at the edge: a few orange sparks on the rim
        px = im.load()
        for (x, y) in ((3, 3), (12, 3), (2, 8), (13, 9), (5, 13), (11, 12), (8, 2), (7, 13)): px[x, y] = C(mid if (x + y) % 2 else bright)
    return im


# ------------------------------------------------------------------ data
def write_all(c):
    n = 0
    # items
    for k in TYPES:
        name = f'{k}_talisman'
        c.save(talisman_tex(k), f'item/{name}')
        c.w(f'models/item/{name}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"myriadthunder:item/{name}"}})
        item_def(c, name, {"type": "minecraft:model", "model": f"myriadthunder:item/{name}"}); n += 1
    c.save(token_tex(), 'item/formation_token')
    c.w('models/item/formation_token.json', {"parent": "minecraft:item/generated", "textures": {"layer0": "myriadthunder:item/formation_token"}})
    item_def(c, 'formation_token', {"type": "minecraft:model", "model": "myriadthunder:item/formation_token"}); n += 1
    # blocks: a plinth with a raised plate; the top face carries the glyph
    c.save(plinth_tex(), 'block/array_plinth')
    for k in TYPES + NEW_ARRAYS:
        name = f'{k}_array'
        c.save(disc_tex(k), f'block/{name}')
        plinth = _box([0, 0, 0], [16, 5, 16], '#plinth')
        plate = {"from": [1, 5, 1], "to": [15, 7, 15], "faces": {
            "up": {"texture": "#top", "uv": [0, 0, 16, 16]}, "down": {"texture": "#plinth"},
            "north": {"texture": "#plinth", "uv": [0, 9, 16, 11]}, "south": {"texture": "#plinth", "uv": [0, 9, 16, 11]},
            "east": {"texture": "#plinth", "uv": [0, 9, 16, 11]}, "west": {"texture": "#plinth", "uv": [0, 9, 16, 11]}}}
        c.w(f'models/block/{name}.json', {"parent": "minecraft:block/block", "textures": {"plinth": "myriadthunder:block/array_plinth", "top": f"myriadthunder:block/{name}",
            "particle": "myriadthunder:block/array_plinth"}, "elements": [plinth, plate]})
        c.w(f'blockstates/{name}.json', {"variants": {"": {"model": f"myriadthunder:block/{name}"}}})
        item_def(c, name, {"type": "minecraft:model", "model": f"myriadthunder:block/{name}"})
        self_drop(c, name); n += 1
    # recipes (†): an array is a plinth of 4 polished stone or andesite, a qi crystal (Low or better) in the middle and the type's ingredient on top
    stone = ["minecraft:smooth_stone", "minecraft:polished_andesite"]
    crystal = [f"myriadthunder:qi_crystal_{g}" for g in ('low', 'medium', 'high', 'supreme', 'immortal')]
    for k in TYPES:
        shaped(c, f'{k}_array', [' I ', 'SCS', 'S S'], {"S": stone, "C": crystal, "I": INGREDIENT[k]}, f'myriadthunder:{k}_array', 1, 'building')
        shapeless(c, f'{k}_talisman', ["minecraft:paper", "minecraft:ink_sac", INGREDIENT[k]], f'myriadthunder:{k}_talisman', 4)
    # Formations II: the attack, barrier and healing cores with the centre (the crystal) swapped for blaze powder, a lightning rod and a bone block
    for k, base, mid in (('thermal', 'attack', 'minecraft:blaze_powder'), ('tribulation', 'barrier', 'minecraft:lightning_rod'), ('sacrifice', 'healing', 'minecraft:bone_block')):
        shaped(c, f'{k}_array', [' I ', 'SCS', 'S S'], {"S": stone, "C": mid, "I": INGREDIENT[base]}, f'myriadthunder:{k}_array', 1, 'building')
    shapeless(c, 'formation_token', ["myriadthunder:jade", "minecraft:string"], 'myriadthunder:formation_token')
    return n
