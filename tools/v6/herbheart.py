"""Sect resources (2.4.15): the spirit herb crop (four stages) and the vein heart (four states of health).

spirit_herb: a CropBlock with ages 0 to 3, drawn with the vanilla crop model (two crossed planes): a low rosette, taller leaves, buds, a ripe glowing herb.
vein_heart: a crystal cluster on a stone base with the block state `health` 0 to 3: dull and nearly dark at 0, bright and full of light at 3.
"""
import zlib
from PIL import Image
from .ids import *
from .pix import *
from .items import item_def, model_node

LEAF = [(40, 110, 54), (64, 150, 72), (104, 190, 96), (160, 226, 140)]       # dark to light
STEM = (52, 120, 70)
BUD = [(200, 230, 255), (150, 200, 250), (96, 150, 224)]
HALO = (210, 250, 255)


def _rnd(*k): return (zlib.crc32(repr(k).encode()) & 0xffff) / 65535.0


def herb_tex(age):
    """16 x 16, transparent around a clump: age 0 a low rosette, 1 taller leaves, 2 tall leaves with pale buds, 3 the ripe herb with a glow."""
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); px = im.load()
    def P(x, y, c, a=255):
        if 0 <= x < 16 and 0 <= y < 16: px[x, y] = c + (a,)
    heights = [4, 7, 10, 12][age]
    stems = [(3, 0.6), (5, 1.0), (8, 0.85), (10, 1.0), (12, 0.65)] if age else [(4, 0.7), (6, 1.0), (8, 0.8), (10, 1.0), (12, 0.6)]
    if age == 3:                                                   # a soft glow behind the ripe herb
        for y in range(2, 15):
            for x in range(1, 15):
                d = ((x - 7.5) / 6.5) ** 2 + ((y - 7.5) / 6.0) ** 2
                if d < 1.0: P(x, y, HALO, int(70 * (1 - d)))
    for i, (sx, hf) in enumerate(stems):
        h = max(2, int(heights * hf))
        for k in range(h):
            y = 15 - k
            lean = 0 if age == 0 else int(round((k / max(1, h)) * (1 if sx < 8 else -1) * (1.0 if i % 2 else -1.0) * 1.5))
            x = sx + lean
            shade = 0 if k < 2 else 1 if k < h * 0.55 else 2
            P(x, y, LEAF[shade] if (k + i) % 3 else STEM)
            if age >= 1 and k > 1 and k % 3 == 1:                  # a leaf blade to each side
                P(x - 1, y, LEAF[1 + (i % 2)]); P(x + 1, y, LEAF[2])
        if age == 2 and i % 2 == 0:                                # buds on the tips
            tx, ty = sx + (0 if age == 0 else int(round(1 * (1 if sx < 8 else -1) * (1.0 if i % 2 else -1.0) * 1.5))), 15 - h
            P(tx, ty, BUD[1]); P(tx, ty - 1, BUD[0])
        if age == 3:                                               # ripe blossoms: a small white-blue cross of petals on each tip
            tx = sx + int(round(1 * (1 if sx < 8 else -1) * (1.0 if i % 2 else -1.0) * 1.5)); ty = 15 - h
            for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)): P(tx + dx, ty + dy, BUD[0] if (dx, dy) != (0, 0) else (255, 255, 255))
            P(tx, ty + 2, BUD[2])
    return im


CRYSTAL = [   # per health: (light, mid, dark, shadow, rim)
    ((120, 132, 150), (84, 96, 116), (56, 66, 84), (30, 36, 50), (160, 170, 186)),
    ((130, 200, 200), (80, 158, 170), (48, 108, 126), (24, 62, 80), (190, 236, 236)),
    ((170, 236, 250), (96, 196, 236), (56, 140, 206), (30, 84, 150), (226, 250, 255)),
    ((236, 255, 255), (150, 232, 255), (90, 184, 244), (60, 120, 210), (255, 255, 255)),
]


BLESSED = ((255, 250, 205), (255, 222, 120), (232, 170, 60), (168, 106, 30), (255, 255, 235))   # 2.4.16: gold, for a vein a champion's sect has been given


def crystal_tex(h):
    """16 x 16 facets of one crystal colour: diagonal bands, a bright rim down the left, shadow on the right; more sparks at higher health (h 4: blessed)."""
    L, M, D, S, R = BLESSED if h == 4 else CRYSTAL[h]
    im = Image.new('RGBA', (16, 16), M + (255,)); px = im.load()
    for y in range(16):
        for x in range(16):
            c = M
            band = (x + y // 2) % 8
            if band in (0, 1): c = L
            elif band in (5, 6): c = D
            if x == 0: c = R
            if x >= 14: c = S
            if x == 15: c = S
            px[x, y] = c + (255,)
    for i in range(2 + min(h, 3) * 3 + (3 if h == 4 else 0)):
        sx, sy = int(_rnd('sx', h, i) * 14) + 1, int(_rnd('sy', h, i) * 14) + 1
        px[sx, sy] = R + (255,)
    return im


def base_tex():
    im = Image.new('RGBA', (16, 16), (96, 98, 104, 255)); px = im.load()
    for y in range(16):
        for x in range(16):
            c = (96, 98, 104)
            if y % 8 == 0 or (x + (y // 8) * 8) % 16 == 0: c = (64, 66, 72)
            elif _rnd('b', x, y) < 0.2: c = (112, 114, 120)
            px[x, y] = c + (255,)
    return im


def heart_icon(h):
    ic = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); p = ic.load()
    L, M, D, S, R = BLESSED if h == 4 else CRYSTAL[h]
    for y in range(12, 15):
        for x in range(2, 14): p[x, y] = (96, 98, 104, 255) if y < 14 else (64, 66, 72, 255)
    for (x0, x1, top) in ((7, 9, 1), (4, 6, 5), (10, 12, 4), (2, 3, 8)):
        for y in range(top, 12):
            for x in range(x0, x1 + 1): p[x, y] = (R if x == x0 else D if x == x1 else M) + (255,)
        p[x0 + (x1 - x0) // 2, top] = R + (255,)
    return outline(ic, (24, 28, 36))


def write_all(c):
    # the spirit herb: four crops
    for a in range(4):
        c.save(herb_tex(a), f'block/spirit_herb_{a}')
        c.w(f'models/block/spirit_herb_{a}.json', {"parent": "minecraft:block/crop", "textures": {"crop": f"myriadthunder:block/spirit_herb_{a}"}})
    c.w('blockstates/spirit_herb.json', {"variants": {f"age={a}": {"model": f"myriadthunder:block/spirit_herb_{a}"} for a in range(4)}})
    c.wd('loot_table/blocks/spirit_herb.json', {"type": "minecraft:block", "pools": [], "random_sequence": "myriadthunder:blocks/spirit_herb"})   # the ledger is the produce
    # the vein heart: a crystal cluster on a stone base, four states
    c.save(base_tex(), 'block/vein_heart_base')
    face = lambda tex: {d: {"texture": tex, "uv": [0, 0, 16, 16]} for d in ("north", "south", "east", "west", "up", "down")}
    boxes = [([6, 4, 6], [10, 15, 10]), ([3, 4, 3], [6, 9, 6]), ([10, 4, 10], [13, 10, 13]), ([3, 4, 10], [6, 8, 13]), ([10, 4, 3], [13, 7, 6])]
    for h in range(5):                           # 0 to 3 by health, 4 the blessed gold
        c.save(crystal_tex(h), f'block/vein_heart_{h}')
        c.save(heart_icon(h), f'item/vein_heart_{h}')
        els = [{"from": [1, 0, 1], "to": [15, 4, 15], "faces": face("#base")}] + [{"from": a, "to": b, "faces": face("#crystal")} for a, b in boxes]
        c.w(f'models/block/vein_heart_{h}.json', {"parent": "minecraft:block/block", "textures": {"base": "myriadthunder:block/vein_heart_base", "crystal": f"myriadthunder:block/vein_heart_{h}", "particle": f"myriadthunder:block/vein_heart_{h}"}, "elements": els})
        c.w(f'models/item/vein_heart_{h}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"myriadthunder:item/vein_heart_{h}"}})
    c.w('blockstates/vein_heart.json', {"variants": {f"blessed={b},health={h}": {"model": f"myriadthunder:block/vein_heart_{4 if b == 'true' else h}"} for h in range(4) for b in ('false', 'true')}})
    item_def(c, 'vein_heart', model_node('vein_heart_3'))
    c.wd('loot_table/blocks/vein_heart.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "myriadthunder:vein_heart"}],
        "condition": {"type": "minecraft:survives_explosion"}}], "random_sequence": "myriadthunder:blocks/vein_heart"})
    return 15
