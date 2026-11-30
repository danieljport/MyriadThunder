"""Materials and cloth (2.4.19, data only): jade, cold iron and the metals, cotton, silk, jade silk, the cotton bush and three robes.

Items:   jade, raw_cold_iron, cold_iron_ingot, meteorite_steel_ingot, gold_essence_copper_ingot, spirit_steel_ingot, cotton, silk_cloth, jade_silk,
         cotton_seeds, cotton_robe, silk_robe, jade_silk_robe
Blocks:  jade_ore, deepslate_jade_ore, cold_iron_ore, deepslate_cold_iron_ore, jade_tiles, jade_pillar, jade_formation_core, cotton_bush (4 ages)
Data:    loot tables, recipes, mineable tags, the two ore features (worldgen JSON; the Java side adds them to the biomes), equipment models of the robes.
"""
import random
from PIL import Image
from .ids import *
from .pix import *
from .items import item_def, model_node
from .people import Sk, C

INK = (34, 28, 26)


def rnd(*k): return random.Random(repr(k))


def pal(base):
    return {'l': shade(base, 1.28), 'm': base, 'd': shade(base, 0.72), 's': shade(base, 0.45), 'r': mix(base, (255, 255, 255), 0.6)}


# ------------------------------------------------------------------ item icons (16 px)
JADE = pal(hx('#4fc88a')); COLD = pal(hx('#7e93a8')); METEOR = pal(hx('#4a4452')); COPPER = pal(hx('#d98a4a')); SPIRIT = pal(hx('#9fb8c8'))
CLOTH = pal(hx('#f2efe4')); SILK = pal(hx('#9fc2ea')); JSILK = pal(hx('#74d6a2'))


def gem(P):
    """A cut jade gem: a rounded hexagon with a bright facet."""
    body = mask(16, lambda u: u.poly([(0.50, 0.08), (0.84, 0.30), (0.84, 0.70), (0.50, 0.92), (0.16, 0.70), (0.16, 0.30)]))
    im = bevel(body, P)
    facet = mask(16, lambda u: u.poly([(0.50, 0.20), (0.66, 0.34), (0.50, 0.46), (0.34, 0.34)]))
    glint = mask(16, lambda u: u.ell(0.40, 0.30, 0.04))
    return outline(over(im, flat(facet, P['r']), flat(glint, (255, 255, 255))), INK)


def ingot(P, glow=None, speck=None, seed=0):
    """An ingot in the vanilla pose: a slanted bar with a lit top face."""
    body = mask(16, lambda u: u.poly([(0.10, 0.62), (0.32, 0.30), (0.92, 0.30), (0.70, 0.62)]))
    side = mask(16, lambda u: u.poly([(0.10, 0.62), (0.70, 0.62), (0.70, 0.78), (0.10, 0.78)]))
    top = bevel(body, P)
    face = flat(side, P['d'])
    im = over(face, top)
    hi = mask(16, lambda u: u.line([(0.34, 0.36), (0.84, 0.36)], 0.035))
    im = over(im, flat(hi, P['r']))
    if speck:
        r = rnd('ing', seed)
        sp = mask(16, lambda u: [u.ell(0.30 + 0.5 * r.random(), 0.38 + 0.18 * r.random(), 0.03) for _ in range(5)])
        im = over(im, flat(sp, speck))
    if glow:
        g = glow16(glow)
        im = over(g, im)
    return outline(im, INK)


def glow16(c):
    return glow(mask(16, lambda u: u.poly([(0.10, 0.62), (0.32, 0.30), (0.92, 0.30), (0.70, 0.62)])), c, 2, 80)


def raw_lump(P, seed=0):
    r = rnd('raw', seed)
    body = mask(16, lambda u: (u.ell(0.42, 0.56, 0.26, 0.22), u.ell(0.64, 0.44, 0.2, 0.18), u.ell(0.52, 0.68, 0.22, 0.16)))
    im = bevel(body, P)
    spots = mask(16, lambda u: [u.ell(0.3 + 0.4 * r.random(), 0.4 + 0.3 * r.random(), 0.035) for _ in range(6)])
    return outline(over(im, flat(spots, P['s'])), INK)


def cotton_ball():
    r = rnd('cotton')
    body = mask(16, lambda u: (u.ell(0.36, 0.56, 0.2), u.ell(0.62, 0.52, 0.22), u.ell(0.5, 0.36, 0.2), u.ell(0.5, 0.68, 0.2)))
    im = bevel(body, CLOTH)
    sh = mask(16, lambda u: [u.ell(0.3 + 0.4 * r.random(), 0.3 + 0.4 * r.random(), 0.03) for _ in range(5)])
    return outline(over(im, flat(sh, CLOTH['d'])), (90, 86, 80))


def cloth_folded(P, trim=None):
    """A folded length of cloth: a soft rectangle with a fold line and a hem."""
    body = mask(16, lambda u: u.poly([(0.12, 0.26), (0.88, 0.22), (0.90, 0.78), (0.14, 0.80)]))
    im = bevel(body, P)
    fold = mask(16, lambda u: u.line([(0.14, 0.52), (0.88, 0.50)], 0.03))
    im = over(im, flat(fold, P['d']))
    if trim:
        edge = mask(16, lambda u: u.line([(0.14, 0.76), (0.90, 0.74)], 0.045))
        im = over(im, flat(edge, trim))
    sheen = mask(16, lambda u: u.line([(0.20, 0.32), (0.56, 0.30)], 0.03))
    return outline(over(im, flat(sheen, P['r'])), INK)


def seeds():
    r = rnd('seeds')
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); px = im.load()
    for (x, y) in ((5, 6), (9, 5), (7, 9), (11, 9), (4, 11), (9, 12)):
        for dx, dy, c in ((0, 0, (236, 230, 214)), (1, 0, (200, 192, 172)), (0, 1, (200, 192, 172)), (1, 1, (150, 142, 124))):
            px[x + dx, y + dy] = c + (255,)
    return outline(im, (80, 74, 62))


# robes: the folded icon and the worn layer
ROBES = {
    'cotton_robe': dict(coat=(232, 226, 206), trim=(176, 150, 112), collar=(250, 248, 240), sash=(150, 120, 90)),
    'silk_robe': dict(coat=(98, 140, 206), trim=(222, 184, 80), collar=(236, 242, 252), sash=(238, 226, 196)),
    'jade_silk_robe': dict(coat=(116, 210, 160), trim=(236, 204, 96), collar=(236, 252, 242), sash=(52, 124, 94)),
}


def robe_icon(k):
    c = ROBES[k]; coat, trim, collar, sash = c['coat'], c['trim'], c['collar'], c['sash']
    from PIL import ImageDraw
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rectangle((0, 3, 15, 7), fill=C(coat)); d.rectangle((3, 2, 12, 14), fill=C(coat))
    d.rectangle((0, 3, 15, 3), fill=C(shade(coat, 1.12)))
    d.rectangle((0, 3, 1, 7), fill=C(trim)); d.rectangle((14, 3, 15, 7), fill=C(trim))
    d.rectangle((3, 8, 12, 14), fill=C(shade(coat, 0.92))); d.rectangle((11, 8, 12, 14), fill=C(shade(coat, 0.8)))
    for i in range(3):
        d.point((6 + i, 2 + i), fill=C(collar)); d.point((9 - i, 2 + i), fill=C(collar))
    d.rectangle((3, 9, 12, 10), fill=C(sash)); d.point((7, 11), fill=C(mix(trim, (255, 255, 255), 0.4)))
    d.rectangle((3, 14, 12, 14), fill=C(trim))
    px = im.load(); out = im.copy(); op = out.load(); ink = shade(coat, 0.3)
    for y in range(16):
        for x in range(16):
            if px[x, y][3]: continue
            if any(0 <= x + dx < 16 and 0 <= y + dy < 16 and px[x + dx, y + dy][3] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))): op[x, y] = C(ink)
    return out


def robe_worn(k):
    c = ROBES[k]; coat, trim, collar, sash = c['coat'], c['trim'], c['collar'], c['sash']
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); s = Sk(im, False)
    s.sides('body', 0, 12, coat); s.sides('rarm', 0, 12, coat)
    s.top('body', coat); s.top('rarm', coat)
    s.rect('body', 'front', 3, 0, 5, 1, collar); s.rect('body', 'front', 2, 0, 3, 3, mix(collar, coat, 0.3)); s.rect('body', 'front', 5, 0, 6, 3, mix(collar, coat, 0.3))
    s.rect('body', 'back', 2, 0, 6, 1, mix(collar, coat, 0.3))
    for side in ('front', 'back', 'left', 'right'): s.rect('body', side, 0, 9, 8 if side in ('front', 'back') else 4, 11, sash)
    for side in ('front', 'back', 'left', 'right'): s.rect('rarm', side, 0, 9, 4, 12, trim)
    s.rect('body', 'front', 2, 3, 3, 4, trim); s.rect('body', 'front', 5, 3, 6, 4, trim)
    return im.crop((0, 0, 64, 32))


# ------------------------------------------------------------------ block textures (16 px)
def stone(seed, deep):
    r = rnd('stone', seed, deep)
    base = (74, 74, 82) if deep else (126, 126, 126)
    im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16):
            k = 1 + (r.random() - 0.5) * 0.16
            if deep and y % 4 == 0: k *= 0.9                       # the bands of deepslate
            px[x, y] = C(shade(base, k))
    return im


def ore(seed, deep, P, hi=None):
    r = rnd('ore', seed)
    im = stone(seed, deep); px = im.load()
    for _ in range(5):
        cx, cy = r.randrange(2, 14), r.randrange(2, 14)
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1), (-1, 0)):
            x, y = cx + dx, cy + dy
            if 0 <= x < 16 and 0 <= y < 16 and r.random() < 0.85:
                px[x, y] = C(P['m'] if (dx + dy) % 2 == 0 else P['d'])
        if 0 <= cx < 16 and 0 <= cy < 16: px[cx, cy] = C(hi or P['l'])
    return im


def tiles():
    im = Image.new('RGBA', (16, 16)); px = im.load(); r = rnd('jtiles')
    for y in range(16):
        for x in range(16):
            edge = x % 8 == 0 or y % 8 == 0
            c = JADE['d'] if edge else mix(JADE['m'], JADE['l'], 0.3 + 0.25 * r.random())
            if not edge and (x % 8 in (1, 2)) and (y % 8 in (1, 2)): c = JADE['r']
            px[x, y] = C(c)
    return im


def pillar_side():
    im = Image.new('RGBA', (16, 16)); px = im.load(); r = rnd('jpillar')
    for y in range(16):
        for x in range(16):
            band = 0.75 + 0.25 * (1 if x in (3, 4, 5) or x in (10, 11, 12) else 0)
            c = mix(JADE['d'], JADE['l'], band * (0.6 + 0.3 * r.random()))
            if y in (0, 1, 14, 15): c = mix(JADE['s'], JADE['d'], 0.6)          # the collars top and bottom
            px[x, y] = C(c)
    return im


def pillar_top():
    im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5))
            c = JADE['s'] if d > 6 else JADE['d'] if d > 4.5 else JADE['m'] if d > 2.5 else JADE['l']
            px[x, y] = C(c)
    return im


def formation_core():
    """A block of dark jade with a bright carved formation ring and a glowing middle."""
    im = Image.new('RGBA', (16, 16)); px = im.load(); r = rnd('fcore')
    for y in range(16):
        for x in range(16):
            px[x, y] = C(mix(JADE['s'], JADE['d'], 0.4 + 0.4 * r.random()))
    import math
    for a in range(0, 360, 6):
        x = int(round(7.5 + 5.2 * math.cos(math.radians(a)))); y = int(round(7.5 + 5.2 * math.sin(math.radians(a))))
        px[x, y] = C(JADE['l'])
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)): px[x, y] = C((236, 255, 244))
    for x, y in ((6, 7), (9, 8), (7, 6), (8, 9), (7, 9), (8, 6), (6, 8), (9, 7)): px[x, y] = C(JADE['r'])
    for i in (3, 12):
        for j in (3, 12): px[i, j] = C(JADE['m'])
    return im


def cotton_tex(age):
    """A bush of four ages in the crop model: a sprout, a green shrub, a flowering shrub, and one with open white bolls."""
    r = rnd('cbush', age)
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); px = im.load()
    green = (74, 140, 58); dgreen = (46, 98, 40)
    h = (4, 8, 12, 14)[age]
    for x in (4, 7, 11):
        for y in range(16 - h, 16):
            px[x + (1 if (y + x) % 5 == 0 else 0), y] = C(dgreen if y % 3 == 0 else green)
    for _ in range(10 + age * 12):
        x, y = r.randrange(2, 14), r.randrange(16 - h, 16)
        px[x, y] = C(green if r.random() < 0.7 else dgreen)
    if age == 2:
        for (x, y) in ((4, 6), (9, 5), (12, 8)): px[x, y] = C((246, 240, 200))
    if age == 3:
        for (x, y) in ((3, 4), (8, 3), (12, 5), (5, 8), (10, 8)):
            for dx, dy, c in ((0, 0, (255, 255, 252)), (1, 0, (236, 232, 222)), (0, 1, (236, 232, 222)), (1, 1, (200, 196, 186))): px[x + dx, y + dy] = C(c)
    return im


# ------------------------------------------------------------------ data
ITEMS = ['jade', 'raw_cold_iron', 'cold_iron_ingot', 'meteorite_steel_ingot', 'gold_essence_copper_ingot', 'spirit_steel_ingot', 'cotton', 'silk_cloth', 'jade_silk', 'cotton_seeds',
         'cotton_robe', 'silk_robe', 'jade_silk_robe']
CUBES = ['jade_ore', 'deepslate_jade_ore', 'cold_iron_ore', 'deepslate_cold_iron_ore', 'jade_tiles', 'jade_formation_core']


def shapeless(c, name, ings, out, count=1, cat='misc'):
    c.wd(f'recipe/{name}.json', {"type": "minecraft:crafting_shapeless", "category": cat, "ingredients": ings, "result": {"id": out, "count": count}})


def shaped(c, name, pattern, key, out, count=1, cat='misc'):
    c.wd(f'recipe/{name}.json', {"type": "minecraft:crafting_shaped", "category": cat, "key": key, "pattern": pattern, "result": {"id": out, "count": count}})


def cook(c, name, kind, ing, out, xp, t):
    c.wd(f'recipe/{name}.json', {"type": f"minecraft:{kind}", "category": "misc", "ingredient": ing, "result": {"id": out}, "experience": xp, "cookingtime": t})


def ore_loot(drop, lo, hi, fortune_uniform):
    """A block loot table in the 26.3 format (one `condition`, `modifier` for functions)."""
    mods = []
    if hi > lo: mods.append({"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
    elif lo != 1: mods.append({"type": "minecraft:set_count", "count": lo})
    mods.append({"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:uniform_bonus_count" if fortune_uniform else "minecraft:ore_drops",
                 **({"parameters": {"bonusMultiplier": 1}} if fortune_uniform else {})})
    mods.append({"type": "minecraft:explosion_decay"})
    entries = [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": "__BLOCK__"},
        {"type": "minecraft:item", "modifier": mods, "name": drop}]}]
    return {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": entries}], "random_sequence": "__SEQ__"}


def self_drop(c, b):
    c.wd(f'loot_table/blocks/{b}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"myriadthunder:{b}"}],
        "condition": {"type": "minecraft:survives_explosion"}}], "random_sequence": f"myriadthunder:blocks/{b}"})


def write_loot(c, block, drop, lo, hi, uniform):
    t = ore_loot(drop, lo, hi, uniform)
    t['random_sequence'] = f'myriadthunder:blocks/{block}'
    t['pools'][0]['entries'][0]['children'][0]['name'] = f'myriadthunder:{block}'
    c.wd(f'loot_table/blocks/{block}.json', t)


def write_all(c):
    n = 0
    # item icons
    icons = {'jade': gem(JADE), 'raw_cold_iron': raw_lump(COLD, 1), 'cold_iron_ingot': ingot(COLD, seed=1), 'meteorite_steel_ingot': ingot(METEOR, speck=hx('#ff9a4a'), seed=2),
             'gold_essence_copper_ingot': ingot(COPPER, glow=hx('#ffd060'), speck=hx('#ffe58a'), seed=3), 'spirit_steel_ingot': ingot(SPIRIT, glow=hx('#7fe8d0'), seed=4),
             'cotton': cotton_ball(), 'silk_cloth': cloth_folded(SILK, hx('#e8c860')), 'jade_silk': cloth_folded(JSILK, hx('#f0e090')), 'cotton_seeds': seeds()}
    for k in ROBES: icons[k] = robe_icon(k)
    for name, im in icons.items():
        c.save(im, f'item/{name}')
        c.w(f'models/item/{name}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"myriadthunder:item/{name}"}})
        item_def(c, name, model_node(name)); n += 1
    # robes: worn layer and equipment model
    for k in ROBES:
        c.save(robe_worn(k), f'entity/equipment/humanoid/{k}')
        c.w(f'equipment/{k}.json', {"layers": {"humanoid": [{"texture": f"myriadthunder:{k}"}]}}); n += 1
    # cube blocks
    tex = {'jade_ore': ore(1, False, JADE), 'deepslate_jade_ore': ore(2, True, JADE), 'cold_iron_ore': ore(3, False, COLD, hx('#d8e4f0')),
           'deepslate_cold_iron_ore': ore(4, True, COLD, hx('#d8e4f0')), 'jade_tiles': tiles(), 'jade_formation_core': formation_core()}
    for name, im in tex.items():
        c.save(im, f'block/{name}')
        c.w(f'models/block/{name}.json', {"parent": "minecraft:block/cube_all", "textures": {"all": f"myriadthunder:block/{name}"}})
        c.w(f'blockstates/{name}.json', {"variants": {"": {"model": f"myriadthunder:block/{name}"}}})
        item_def(c, name, model_node(f'../block/{name}') if False else {"type": "minecraft:model", "model": f"myriadthunder:block/{name}"}); n += 1
    # the pillar: an axis block
    c.save(pillar_side(), 'block/jade_pillar'); c.save(pillar_top(), 'block/jade_pillar_top')
    c.w('models/block/jade_pillar.json', {"parent": "minecraft:block/cube_column", "textures": {"end": "myriadthunder:block/jade_pillar_top", "side": "myriadthunder:block/jade_pillar"}})
    c.w('models/block/jade_pillar_horizontal.json', {"parent": "minecraft:block/cube_column_horizontal", "textures": {"end": "myriadthunder:block/jade_pillar_top", "side": "myriadthunder:block/jade_pillar"}})
    c.w('blockstates/jade_pillar.json', {"variants": {"axis=y": {"model": "myriadthunder:block/jade_pillar"},
        "axis=z": {"model": "myriadthunder:block/jade_pillar_horizontal", "x": 90},
        "axis=x": {"model": "myriadthunder:block/jade_pillar_horizontal", "x": 90, "y": 90}}})
    item_def(c, 'jade_pillar', {"type": "minecraft:model", "model": "myriadthunder:block/jade_pillar"}); n += 1
    # the cotton bush
    for a in range(4):
        c.save(cotton_tex(a), f'block/cotton_bush_{a}')
        c.w(f'models/block/cotton_bush_{a}.json', {"parent": "minecraft:block/crop", "textures": {"crop": f"myriadthunder:block/cotton_bush_{a}"}})
    c.w('blockstates/cotton_bush.json', {"variants": {f"age={a}": {"model": f"myriadthunder:block/cotton_bush_{a}"} for a in range(4)}}); n += 1
    # loot
    write_loot(c, 'jade_ore', 'myriadthunder:jade', 1, 2, True); write_loot(c, 'deepslate_jade_ore', 'myriadthunder:jade', 1, 2, True)
    write_loot(c, 'cold_iron_ore', 'myriadthunder:raw_cold_iron', 1, 1, False); write_loot(c, 'deepslate_cold_iron_ore', 'myriadthunder:raw_cold_iron', 1, 1, False)
    for b in ('jade_tiles', 'jade_pillar', 'jade_formation_core'): self_drop(c, b)
    ripe = {"type": "minecraft:match_block", "blocks": "myriadthunder:cotton_bush", "state": {"age": "3"}}
    c.wd('loot_table/blocks/cotton_bush.json', {"type": "minecraft:block", "modifier": {"type": "minecraft:explosion_decay"}, "random_sequence": "myriadthunder:blocks/cotton_bush", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "condition": ripe, "name": "minecraft:string", "modifier": {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2, "max": 4}}},
            {"type": "minecraft:item", "name": "myriadthunder:cotton_seeds"}]}]},
        {"rolls": 1, "condition": ripe, "entries": [{"type": "minecraft:item", "name": "myriadthunder:cotton_seeds",
            "modifier": {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:binomial_with_bonus_count", "parameters": {"extra": 2, "probability": 0.5714286}}}]}]})
    # seeds from tall grass and short grass at a low rate (an add to the grass blocks' loot is Java-side: Fabric LootTableEvents)
    # recipes
    shaped(c, 'jade_tiles', ['JJ', 'JJ'], {"J": "myriadthunder:jade"}, 'myriadthunder:jade_tiles', 4, 'building')
    shaped(c, 'jade_pillar', ['T', 'T'], {"T": "myriadthunder:jade_tiles"}, 'myriadthunder:jade_pillar', 1, 'building')
    shaped(c, 'jade_formation_core', [' J ', 'JCJ', ' J '], {"J": "myriadthunder:jade", "C": "myriadthunder:qi_crystal_low"}, 'myriadthunder:jade_formation_core', 1, 'building')
    shapeless(c, 'cotton', ["minecraft:string"] * 9, 'myriadthunder:cotton')
    shaped(c, 'silk_cloth', ['CC', 'CC'], {"C": "myriadthunder:cotton"}, 'myriadthunder:silk_cloth', 1)
    shapeless(c, 'jade_silk', ["myriadthunder:silk_cloth"] * 4 + ["myriadthunder:jade"] * 4, 'myriadthunder:jade_silk')
    shapeless(c, 'gold_essence_copper_ingot', ["minecraft:copper_ingot", "minecraft:gold_ingot", "myriadthunder:spirit_herb"], 'myriadthunder:gold_essence_copper_ingot')
    shapeless(c, 'spirit_steel_ingot', ["myriadthunder:cold_iron_ingot", "myriadthunder:meteorite_steel_ingot", "myriadthunder:qi_crystal_medium"], 'myriadthunder:spirit_steel_ingot')
    for robe, cloth in (('cotton_robe', 'cotton'), ('silk_robe', 'silk_cloth'), ('jade_silk_robe', 'jade_silk')):
        shaped(c, robe, ['C C', '   ', 'C C'], {"C": f"myriadthunder:{cloth}"}, f'myriadthunder:{robe}', 1, 'equipment')
    for src, nm in (('myriadthunder:raw_cold_iron', 'raw'), ('myriadthunder:cold_iron_ore', 'ore'), ('myriadthunder:deepslate_cold_iron_ore', 'deepslate_ore')):
        cook(c, f'cold_iron_ingot_from_smelting_{nm}', 'smelting', src, 'myriadthunder:cold_iron_ingot', 0.7, 200)
        cook(c, f'cold_iron_ingot_from_blasting_{nm}', 'blasting', src, 'myriadthunder:cold_iron_ingot', 0.7, 100)
    # worldgen: a vein of jade about as rich as redstone's and a vein of cold iron below Y 0, rarer than iron
    def feature(name, size, ore_b, deep_b):
        c.wd(f'worldgen/feature/{name}.json', {"type": "minecraft:ore", "size": size, "discard_chance_on_air_exposure": 0.0, "targets": [
            {"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"}, "state": f"myriadthunder:{ore_b}"},
            {"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables"}, "state": f"myriadthunder:{deep_b}"}]})
    feature('jade_ore', 8, 'jade_ore', 'deepslate_jade_ore')
    feature('cold_iron_ore', 6, 'cold_iron_ore', 'deepslate_cold_iron_ore')
    c.wd('worldgen/placed_feature/jade_ore.json', {"feature": "myriadthunder:jade_ore", "placement": [
        {"type": "minecraft:count", "count": 6}, {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:trapezoid", "min_inclusive": {"absolute": -48}, "max_inclusive": {"absolute": 48}}}, {"type": "minecraft:biome"}]})
    c.wd('worldgen/placed_feature/cold_iron_ore.json', {"feature": "myriadthunder:cold_iron_ore", "placement": [
        {"type": "minecraft:count", "count": 4}, {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"above_bottom": 0}, "max_inclusive": {"absolute": -1}}}, {"type": "minecraft:biome"}]})
    return n + 1 + write_furniture(c)

# ------------------------------------------------------------------ 2.4.20: the lecture podium and the incense burner
def podium_tex():
    im = Image.new('RGBA', (16, 16)); px = im.load(); r = rnd('podium')
    dark, gold = (74, 48, 32), (226, 184, 72)
    for y in range(16):
        for x in range(16):
            c = shade(dark, 0.92 + 0.16 * r.random() + (0.06 if y % 4 == 0 else 0))
            if x in (1, 14) or y in (1, 14): c = gold if (x + y) % 2 == 0 or x in (1, 14) and y in (1, 14) else shade(gold, 0.82)
            px[x, y] = C(c)
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8), (6, 7), (9, 8)): px[x, y] = C(gold)
    return im


def burner_tex():
    im = Image.new('RGBA', (16, 16)); px = im.load(); r = rnd('burner')
    bronze = (150, 104, 52)
    for y in range(16):
        for x in range(16):
            k = 0.86 + 0.28 * r.random()
            c = shade(bronze, k * (1.15 if y < 4 else 1.0))
            if r.random() < 0.08: c = (70, 130, 104)                  # verdigris
            if x % 5 == 0 and 5 < y < 11: c = shade(bronze, 0.7)       # the ribs of the bowl
            px[x, y] = C(c)
    return im


def _box(f, t, tex='#t', rot=None):
    el = {"from": f, "to": t, "faces": {d: {"texture": tex} for d in ("north", "south", "east", "west", "up", "down")}}
    if rot: el["rotation"] = rot
    return el


def write_furniture(c):
    c.save(podium_tex(), 'block/lecture_podium'); c.save(burner_tex(), 'block/incense_burner')
    podium = [_box([1, 0, 1], [15, 3, 15]), _box([5, 3, 5], [11, 12, 11]), _box([2, 12, 3], [14, 13, 13], rot={"origin": [8, 12, 8], "axis": "x", "angle": -22.5}), _box([2, 13, 12], [14, 15, 14])]
    c.w('models/block/lecture_podium.json', {"parent": "minecraft:block/block", "textures": {"t": "myriadthunder:block/lecture_podium", "particle": "myriadthunder:block/lecture_podium"}, "elements": podium})
    burner = [_box([4, 0, 4], [6, 2, 6]), _box([10, 0, 4], [12, 2, 6]), _box([4, 0, 10], [6, 2, 12]), _box([10, 0, 10], [12, 2, 12]),
              _box([3, 2, 3], [13, 7, 13]), _box([2, 7, 2], [14, 8, 14]), _box([5, 8, 5], [11, 10, 11]), _box([7, 10, 7], [9, 11, 9])]
    c.w('models/block/incense_burner.json', {"parent": "minecraft:block/block", "textures": {"t": "myriadthunder:block/incense_burner", "particle": "myriadthunder:block/incense_burner"}, "elements": burner})
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    c.w('blockstates/lecture_podium.json', {"variants": {f"facing={d}": {"model": "myriadthunder:block/lecture_podium", "y": y} for d, y in rot.items()}})
    c.w('blockstates/incense_burner.json', {"variants": {"": {"model": "myriadthunder:block/incense_burner"}}})
    for b in ('lecture_podium', 'incense_burner'):
        item_def(c, b, {"type": "minecraft:model", "model": f"myriadthunder:block/{b}"})
        self_drop(c, b)
    shapeless(c, 'lecture_podium', ["minecraft:lectern", "minecraft:gold_ingot"], 'myriadthunder:lecture_podium', 1, 'building')
    shaped(c, 'incense_burner', ['C C', 'CKC', ' C '], {"C": "minecraft:copper_ingot", "K": "minecraft:charcoal"}, 'myriadthunder:incense_burner', 1, 'building')
    return 2

