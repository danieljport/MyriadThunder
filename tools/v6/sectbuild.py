"""Wave 2.4.3: what the sects are built of. Per sect six blocks, all decorative:
   <sect>_tile (roof block) with _tile_stairs and _tile_slab, <sect>_plaster (walls), <sect>_pillar (lacquered column, axis) and <sect>_paving (floors).
Textures are drawn in code from hand-set colours (hex below) in the spirit of the sect's concept art; no concept art is in the game.
Deterministic: noise is seeded from the sect name with zlib.crc32 (never hash())."""
import math, random, zlib
from PIL import Image
from .ids import *
from .items import item_def

NAMES = {'thunder': 'Thunder', 'furnace': 'Furnace', 'sword': 'Sword', 'frost': 'Frost', 'verdant': 'Verdant', 'ironmountain': 'Iron Mountain',
         'bloodmoon': 'Blood Moon', 'poison': 'Poison', 'soul': 'Soul', 'wind': 'Wind', 'vajra': 'Vajra', 'cauldron': 'Cauldron', 'bagua': 'Bagua',
         'evergreen': 'Evergreen', 'starpalace': 'Star Palace', 'taijisword': 'Taiji Sword', 'phoenix': 'Phoenix', 'dragon': 'Dragon'}

# per sect: roof (style, hi, mid, lo, vein), plaster (base, band), pillar (lacquer, trim), paving (stone, joint, kind)
LOOK = {
    'thunder':      dict(roof=('slab',  '#4c4a66', '#34324a', '#1e1c2e', '#b38cff'), plaster=('#d9d7e4', '#6a4fd0'), pillar=('#2a2840', '#c9a24a'), paving=('#55536e', '#2e2c42', 'plain')),
    'furnace':      dict(roof=('tile',  '#d0583a', '#a8362a', '#5e1c18', '#ff9a3a'), plaster=('#e8d2b4', '#a8362a'), pillar=('#8a2a20', '#e8a040'), paving=('#8a5a4a', '#4a2a22', 'plain')),
    'sword':        dict(roof=('plate', '#d8e2ee', '#aab8c8', '#6a7a8c', '#7fb0e0'), plaster=('#eef1f5', '#7fb0e0'), pillar=('#8696aa', '#e6e9ef'), paving=('#c4ccd6', '#7a8696', 'plain')),
    'frost':        dict(roof=('marble','#d6f2f8', '#9adcec', '#5aa6c8', '#ffffff'), plaster=('#f2fafc', '#7fc4ff'), pillar=('#bfe4f0', '#6fd8d0'), paving=('#d8eef6', '#8cc4dc', 'plain')),
    'verdant':      dict(roof=('scale', '#7ec276', '#4a9e56', '#2a5a34', '#c8f0a8'), plaster=('#f2efe0', '#4a9e56'), pillar=('#3e7a48', '#f2b7c4'), paving=('#a8b090', '#5a6a4a', 'plain')),
    'ironmountain': dict(roof=('slab',  '#8a8480', '#6b6664', '#3c3836', '#b8893f'), plaster=('#b8a890', '#6b6664'), pillar=('#5a3c2a', '#b8893f'), paving=('#7c7874', '#3c3836', 'plain')),
    'bloodmoon':    dict(roof=('tile',  '#7a1a28', '#5a1020', '#2a0a12', '#e8d8c0'), plaster=('#d8c4b4', '#5a0f1c'), pillar=('#4a0c18', '#c8a888'), paving=('#3a2a30', '#1b1214', 'plain')),
    'poison':       dict(roof=('spots', '#c26ae0', '#9a3fc0', '#5a2a8a', '#9be860'), plaster=('#d8c8e4', '#7be04a'), pillar=('#5a3a7a', '#7be04a'), paving=('#6a4a80', '#3a2a5a', 'plain')),
    'soul':         dict(roof=('slab',  '#6a7480', '#4a525e', '#2a2e38', '#6fd0ff'), plaster=('#c8ccd4', '#6fd0ff'), pillar=('#3a3a46', '#cfd6e6'), paving=('#5a6068', '#2c2e34', 'plain')),
    'wind':         dict(roof=('swirl', '#c4e0b8', '#8bb26a', '#4a6a38', '#f0f4d8'), plaster=('#f0e8cc', '#b0352c'), pillar=('#6a8a50', '#e6d8b0'), paving=('#c8c0a0', '#8a8460', 'plain')),
    'vajra':        dict(roof=('tile',  '#f0c04a', '#d49a2a', '#8a5a14', '#fff0a0'), plaster=('#f4e4b8', '#4e9a86'), pillar=('#a8742a', '#4e9a86'), paving=('#c8a868', '#7a5a2a', 'plain')),
    'cauldron':     dict(roof=('plate', '#c88a4a', '#9a6a34', '#5a3a1c', '#4e8f86'), plaster=('#e0c8a0', '#9a6a34'), pillar=('#5a3a1c', '#4e8f86'), paving=('#9a7a54', '#4a3420', 'plain')),
    'bagua':        dict(roof=('tile',  '#c84a50', '#b02a30', '#601418', '#f4f4f0'), plaster=('#f4f4f0', '#1c1c22'), pillar=('#1c1c22', '#b02a30'), paving=('#f4f4f0', '#1c1c22', 'bagua')),
    'evergreen':    dict(roof=('scale', '#f6b8c6', '#e08aa0', '#9a4a6a', '#ffe0e8'), plaster=('#f8f0ec', '#4e9e6a'), pillar=('#4e8a62', '#f0a6b6'), paving=('#d8c8c0', '#8aa070', 'plain')),
    'starpalace':   dict(roof=('marble','#6a6ac8', '#3a3aa0', '#14183a', '#e8e8ff'), plaster=('#e4e4f4', '#3a3aa0'), pillar=('#22266a', '#e8c56a'), paving=('#2a2a6a', '#14183a', 'star')),
    'taijisword':   dict(roof=('tile',  '#f4f4f0', '#d4d4d8', '#8a8a90', '#1a1a1e'), plaster=('#f4f4f0', '#1a1a1e'), pillar=('#1a1a1e', '#b0352c'), paving=('#e8e8e4', '#1a1a1e', 'taiji')),
    'phoenix':      dict(roof=('tile',  '#e8402a', '#c8281e', '#6a1410', '#f0b82e'), plaster=('#f4d8b0', '#c8281e'), pillar=('#a8281e', '#f0b82e'), paving=('#c87a4a', '#6a3a20', 'plain')),
    'dragon':       dict(roof=('scale', '#4ec8c4', '#2fa8a4', '#1a5a80', '#e8f4f0'), plaster=('#e8f4f0', '#2fa8a4'), pillar=('#1a5a80', '#e8708c'), paving=('#8ac4c8', '#2a6a80', 'plain')),
}


def rgb(h): return hx(h)
def rnd_of(sect, salt): return random.Random(zlib.crc32((sect + salt).encode()))
def jitter(c, r, k=6): d = r.randint(-k, k); return tuple(max(0, min(255, v + d)) for v in c) + (255,)


def roof_tile(sect):
    style, hi, mid, lo, vein = LOOK[sect]['roof']
    hi, mid, lo, vein = rgb(hi), rgb(mid), rgb(lo), rgb(vein)
    r = rnd_of(sect, 'roof'); im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16):
            c = mid
            if style == 'tile':                                  # curved tiles: columns of 4, rows of 4, staggered
                row = y // 4; xx = (x + (2 if row % 2 else 0)) % 4
                c = hi if xx == 1 else (lo if xx == 3 else mid)
                if y % 4 == 3: c = lo
                if y % 4 == 0 and xx in (1, 2): c = mix(c, hi, 0.4)
            elif style == 'scale':                               # fish scales
                row = y // 4; xx = (x + (4 if row % 2 else 0)) % 8
                d = math.hypot(xx - 3.5, (y % 4) - 0.5 * 0)
                c = mix(hi, mid, min(1, d / 6))
                if y % 4 == 3 or (xx in (0, 7) and y % 4 >= 1): c = lo
            elif style == 'plate':                               # plates with rivets
                if x % 8 == 0 or y % 8 == 0: c = lo
                elif x % 8 == 1 or y % 8 == 1: c = hi
                elif x % 8 in (2, 6) and y % 8 in (2, 6): c = hi
            elif style == 'slab':                                # rough slate with cracks
                if y % 6 == 5: c = lo
                elif (x + (3 if (y // 6) % 2 else 0)) % 8 == 0: c = lo
                elif y % 6 == 0: c = hi
            elif style == 'marble':
                v = 0.5 + 0.5 * math.sin((x * 0.9 + y * 1.4) + 2.2 * math.sin(x * 0.5 - y * 0.3))
                c = mix(lo, hi, v)
                if abs(math.sin((x * 1.1 - y * 0.7) * 0.9 + math.sin(y * 0.6))) < 0.1: c = mix(c, vein, 0.55)
            elif style == 'spots':
                c = mix(mid, hi, 0.5 + 0.5 * math.sin(x * 0.7 + y * 0.4))
                if y % 8 == 7: c = lo
            elif style == 'swirl':
                a = math.sin((x * 0.6 + y * 0.35) + 1.6 * math.sin(y * 0.55))
                c = hi if a > 0.6 else (lo if a < -0.8 else mid)
            px[x, y] = jitter(c, r, 5)
    # a mark of the sect in the roof
    if sect == 'thunder':                                         # faint violet cracks
        for (x, y) in ((2, 1), (3, 2), (3, 3), (4, 4), (11, 9), (10, 10), (11, 11), (10, 12), (12, 5), (13, 6)): px[x, y] = vein + (255,)
    elif sect == 'bloodmoon':
        for (x, y) in ((7, 5), (6, 6), (6, 7), (6, 8), (7, 9), (8, 10), (7, 8), (7, 6)): px[x, y] = vein + (255,)
    elif sect == 'poison':
        for (x, y) in ((3, 3), (4, 3), (3, 4), (4, 4), (11, 10), (12, 10), (11, 11), (12, 11), (8, 14)): px[x, y] = vein + (255,)
    elif sect == 'phoenix' or sect == 'vajra':
        for x in range(16): px[x, 0] = vein + (255,)
    elif sect == 'cauldron':
        for (x, y) in ((4, 12), (5, 12), (12, 4), (13, 4)): px[x, y] = vein + (255,)
    return im


def plaster(sect):
    base, band = LOOK[sect]['plaster']; base, band = rgb(base), rgb(band)
    r = rnd_of(sect, 'plaster'); im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16):
            c = base
            if y in (0, 1): c = mix(base, band, 0.55)            # a coloured cornice line under the roof
            elif y == 2: c = shade(base, 0.88)
            elif y == 15: c = shade(base, 0.8)
            elif x == 0 or x == 15: c = shade(base, 0.93)
            px[x, y] = jitter(c, r, 4)
    return im


def pillar_side(sect):
    lac, trim = LOOK[sect]['pillar']; lac, trim = rgb(lac), rgb(trim)
    r = rnd_of(sect, 'pillar'); im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16):
            c = lac
            if x in (3, 4): c = shade(lac, 1.18)                 # a highlight down the round
            elif x in (12, 13): c = shade(lac, 0.78)
            if y in (1, 2, 13, 14): c = trim if y in (1, 14) else shade(trim, 0.7)
            px[x, y] = jitter(c, r, 3)
    return im


def pillar_top(sect):
    lac, trim = LOOK[sect]['pillar']; lac, trim = rgb(lac), rgb(trim)
    im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            c = shade(lac, 0.9)
            if d > 7: c = shade(lac, 0.7)
            elif d > 5.5: c = trim
            elif d < 2: c = trim
            px[x, y] = c + (255,)
    return im


def paving(sect):
    stone, joint, kind = LOOK[sect]['paving']; stone, joint = rgb(stone), rgb(joint)
    r = rnd_of(sect, 'paving'); im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16):
            c = stone
            if x % 8 == 0 or y % 8 == 0: c = joint
            elif x % 8 == 1 or y % 8 == 1: c = shade(stone, 1.08)
            px[x, y] = jitter(c, r, 4)
    if kind == 'bagua':                                           # trigram lines
        for y in (3, 6, 9, 12):
            for x in range(2, 14):
                if not (y == 6 and 7 <= x <= 8): px[x, y] = joint + (255,)
    elif kind == 'taiji':
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                if d < 6.5:
                    left = x < 7.5 + 2.8 * math.sin((y - 7.5) / 7.5 * math.pi)
                    px[x, y] = (joint if left else stone) + (255,)
                if abs(d - 6.6) < 0.7: px[x, y] = joint + (255,)
        px[5, 4] = stone + (255,); px[10, 11] = joint + (255,)
    elif kind == 'star':
        for y in range(16):
            for x in range(16):
                if (x * 7 + y * 13) % 29 == 0: px[x, y] = (232, 232, 255, 255)
        for (x, y) in ((7, 3), (7, 4), (6, 5), (8, 5), (5, 6), (9, 6), (7, 7), (7, 8), (4, 9), (10, 9)): px[x, y] = (232, 197, 106, 255)
    return im


KINDS = ['tile', 'tile_stairs', 'tile_slab', 'plaster', 'pillar', 'paving', 'paving_stairs', 'paving_slab']
PART = {'tile': 'Roof Tile', 'tile_stairs': 'Roof Tile Stairs', 'tile_slab': 'Roof Tile Slab', 'plaster': 'Plaster', 'pillar': 'Pillar', 'paving': 'Paving', 'paving_stairs': 'Paving Stairs', 'paving_slab': 'Paving Slab'}


def cube(c, name, tex): 
    c.w(f'models/block/{name}.json', {"parent": "minecraft:block/cube_all", "textures": {"all": "myriadthunder:block/" + tex}})


def stairs_state(name):
    """The vanilla stairs blockstate, pointed at this block's three models."""
    v = {}
    base = {'east': 0, 'south': 90, 'west': 180, 'north': 270}
    kind = {'straight': '', 'inner_left': '_inner', 'inner_right': '_inner', 'outer_left': '_outer', 'outer_right': '_outer'}
    for facing, by in base.items():
        for half in ('bottom', 'top'):
            for shape, suffix in kind.items():
                left = shape.endswith('left'); right = shape.endswith('right')
                if half == 'bottom': y = (by + 270) % 360 if left else by
                else: y = (by + 90) % 360 if right else by
                e = {"model": f"myriadthunder:block/{name}{suffix}", "y": y, "uvlock": True}
                if half == 'top': e["x"] = 180
                v[f"facing={facing},half={half},shape={shape}"] = e
    return {"variants": v}


def write_all(c):
    n = 0
    for s in SECTS:
        c.save(roof_tile(s), f'block/{s}_tile'); c.save(plaster(s), f'block/{s}_plaster')
        c.save(pillar_side(s), f'block/{s}_pillar_side'); c.save(pillar_top(s), f'block/{s}_pillar_top'); c.save(paving(s), f'block/{s}_paving')
        # full blocks
        for k, tex in (('tile', f'{s}_tile'), ('plaster', f'{s}_plaster'), ('paving', f'{s}_paving')):
            cube(c, f'{s}_{k}', tex)
            c.w(f'blockstates/{s}_{k}.json', {"variants": {"": {"model": f"myriadthunder:block/{s}_{k}"}}})
            item_def(c, f'{s}_{k}', {"type": "minecraft:model", "model": f"myriadthunder:block/{s}_{k}"})
        # pillar: a column on an axis
        c.w(f'models/block/{s}_pillar.json', {"parent": "minecraft:block/cube_column", "textures": {"end": f"myriadthunder:block/{s}_pillar_top", "side": f"myriadthunder:block/{s}_pillar_side"}})
        c.w(f'models/block/{s}_pillar_horizontal.json', {"parent": "minecraft:block/cube_column_horizontal", "textures": {"end": f"myriadthunder:block/{s}_pillar_top", "side": f"myriadthunder:block/{s}_pillar_side"}})
        c.w(f'blockstates/{s}_pillar.json', {"variants": {"axis=y": {"model": f"myriadthunder:block/{s}_pillar"},
            "axis=z": {"model": f"myriadthunder:block/{s}_pillar_horizontal", "x": 90}, "axis=x": {"model": f"myriadthunder:block/{s}_pillar_horizontal", "x": 90, "y": 90}}})
        item_def(c, f'{s}_pillar', {"type": "minecraft:model", "model": f"myriadthunder:block/{s}_pillar"})
        # stairs and slab of the roof tile, and of the paving (the clean stair of a sect, plan S19)
        for part in ('tile', 'paving'):
            t = {"bottom": f"myriadthunder:block/{s}_{part}", "top": f"myriadthunder:block/{s}_{part}", "side": f"myriadthunder:block/{s}_{part}"}
            st = f'{s}_{part}_stairs'
            c.w(f'models/block/{st}.json', {"parent": "minecraft:block/stairs", "textures": t})
            c.w(f'models/block/{st}_inner.json', {"parent": "minecraft:block/inner_stairs", "textures": t})
            c.w(f'models/block/{st}_outer.json', {"parent": "minecraft:block/outer_stairs", "textures": t})
            c.w(f'blockstates/{st}.json', stairs_state(st))
            item_def(c, st, {"type": "minecraft:model", "model": f"myriadthunder:block/{st}"})
            sl = f'{s}_{part}_slab'
            c.w(f'models/block/{sl}.json', {"parent": "minecraft:block/slab", "textures": t})
            c.w(f'models/block/{sl}_top.json', {"parent": "minecraft:block/slab_top", "textures": t})
            c.w(f'blockstates/{sl}.json', {"variants": {"type=bottom": {"model": f"myriadthunder:block/{sl}"}, "type=top": {"model": f"myriadthunder:block/{sl}_top"},
                "type=double": {"model": f"myriadthunder:block/{s}_{part}"}}})
            item_def(c, sl, {"type": "minecraft:model", "model": f"myriadthunder:block/{sl}"})
        for k in KINDS:
            name = f'{s}_{k}'
            if k.endswith('_slab'):
                c.wd(f'loot_table/blocks/{name}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "myriadthunder:" + name, "modifier": [
                    {"type": "minecraft:set_count", "condition": {"type": "minecraft:match_block", "blocks": "myriadthunder:" + name, "state": {"type": "double"}}, "count": 2},
                    {"type": "minecraft:explosion_decay"}]}]}], "random_sequence": "myriadthunder:blocks/" + name})
            else:
                c.wd(f'loot_table/blocks/{name}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "myriadthunder:" + name}],
                    "condition": {"type": "minecraft:survives_explosion"}}], "random_sequence": "myriadthunder:blocks/" + name})
            n += 1
    return n


def lang():
    out = {'itemGroup.myriadthunder.sect_building': 'Sect Building'}
    for s in SECTS:
        for k in KINDS: out[f'block.myriadthunder.{s}_{k}'] = f'{NAMES[s]} {PART[k]}'
    return out


def tag_ids(kind):
    return [f'myriadthunder:{s}_{k}' for s in SECTS for k in KINDS if (k == 'pillar') == (kind == 'axe')]
