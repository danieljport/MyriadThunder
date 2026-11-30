"""Writes the mod's assets and data: original pixel art drawn here, models, language, recipes and loot tables."""
import json, math, os, random, sys
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from v6 import items32

ROOT = sys.argv[1]
A = os.path.join(ROOT, 'assets/myriadthunder')
D = os.path.join(ROOT, 'data/myriadthunder')
def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f: json.dump(obj, f, indent=2, ensure_ascii=False)
def img(n=16): return Image.new('RGBA', (n, n), (0, 0, 0, 0))
def save(im, rel):
    if items32.covers(rel): return   # drawn 32 px art (tools/art/items32) wins; tools/v6/items32.py installs it
    p = os.path.join(A, 'textures', rel + '.png'); os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p)
def g(v, a=255): return (v, v, v, a)

# ------------------------------------------------------------------ item textures
# The herbs, cores and pills are 32 px drawn art since 2.5.1.10: tools/v6/items32.py installs them with their models
# and item definitions (whole pictures by grade, a tinted tier pip), replacing the 16 px tinted layers drawn here before.

# ------------------------------------------------------------------ blocks
rng = random.Random(7)
def noise_tex(base, var, seed, fn=None):
    r = random.Random(seed); im = Image.new('RGBA', (16, 16)); px = im.load()
    for x in range(16):
        for y in range(16):
            k = r.randint(-var, var)
            c = tuple(max(0, min(255, base[i] + k)) for i in range(3)) + (255,)
            if fn: c = fn(x, y, c)
            px[x, y] = c
    return im
def bronze(x, y, c):
    if y in (0, 15) or x in (0, 15): return (90, 50, 25, 255)
    if y in (4, 11): return (min(255, c[0] + 40), min(255, c[1] + 30), c[2], 255)
    if (x + y) % 7 == 0 and 5 <= y <= 10: return (60, 160, 140, 255)  # verdigris rune lines
    return c
save(noise_tex((170, 100, 45), 14, 1, bronze), 'block/pill_furnace_side')
def furnace_top(x, y, c):
    dx, dy = x - 7.5, y - 7.5
    if dx * dx + dy * dy < 16: return (255, 140 + int(60 * (1 - (dx * dx + dy * dy) / 16)), 40, 255)
    if dx * dx + dy * dy < 25: return (70, 35, 20, 255)
    return bronze(x, y, c)
save(noise_tex((170, 100, 45), 14, 2, furnace_top), 'block/pill_furnace_top')
save(noise_tex((90, 60, 40), 10, 3), 'block/pill_furnace_bottom')
def stone(x, y, c):
    if y % 8 == 0 or (x + (8 if y // 8 % 2 else 0)) % 16 == 0: return (95, 95, 105, 255)
    return c
save(noise_tex((150, 150, 160), 12, 4, stone), 'block/master_altar_side')
def altar_top(x, y, c):
    dx, dy = x - 7.5, y - 7.5
    d = math.sqrt(dx * dx + dy * dy)
    if 5.0 < d < 6.5: return (242, 199, 107, 255)
    if d < 2.2: return (255, 236, 170, 255)
    if abs(abs(dx) - abs(dy)) < 0.8 and d < 5: return (200, 160, 80, 255)
    return stone(x, y, c)
save(noise_tex((150, 150, 160), 12, 5, altar_top), 'block/master_altar_top')
save(noise_tex((120, 120, 130), 10, 6, stone), 'block/master_altar_bottom')

def el(f, t, tex, uv=None):
    faces = {}
    for face in ('north', 'south', 'east', 'west', 'up', 'down'):
        faces[face] = {"texture": "#" + (tex if isinstance(tex, str) else tex[face])}
    return {"from": f, "to": t, "faces": faces}
side3 = {"north": "side", "south": "side", "east": "side", "west": "side", "up": "top", "down": "bottom"}
furnace = {"parent": "minecraft:block/block", "textures": {"particle": "myriadthunder:block/pill_furnace_side", "side": "myriadthunder:block/pill_furnace_side",
    "top": "myriadthunder:block/pill_furnace_top", "bottom": "myriadthunder:block/pill_furnace_bottom"},
    "elements": [
        el([3, 0, 3], [5, 3, 5], "bottom"), el([11, 0, 3], [13, 3, 5], "bottom"), el([3, 0, 11], [5, 3, 13], "bottom"), el([11, 0, 11], [13, 3, 13], "bottom"),
        el([2, 3, 2], [14, 12, 14], side3),
        el([4, 12, 4], [12, 14, 12], side3),
        el([6, 14, 6], [10, 15, 10], "side")]}
altar = {"parent": "minecraft:block/block", "textures": {"particle": "myriadthunder:block/master_altar_side", "side": "myriadthunder:block/master_altar_side",
    "top": "myriadthunder:block/master_altar_top", "bottom": "myriadthunder:block/master_altar_bottom"},
    "elements": [el([0, 0, 0], [16, 4, 16], side3), el([3, 4, 3], [13, 11, 13], "side"), el([1, 11, 1], [15, 14, 15], side3)]}
w(os.path.join(A, 'models/block/pill_furnace.json'), furnace)
w(os.path.join(A, 'models/block/master_altar.json'), altar)
for b in ('pill_furnace', 'master_altar'):
    w(os.path.join(A, 'blockstates', b + '.json'), {"variants": {"": {"model": "myriadthunder:block/" + b}}})
    w(os.path.join(A, 'items', b + '.json'), {"model": {"type": "minecraft:model", "model": "myriadthunder:block/" + b}})
    w(os.path.join(D, 'loot_table/blocks', b + '.json'), {"type": "minecraft:block", "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
        "entries": [{"type": "minecraft:item", "name": "myriadthunder:" + b}]}], "random_sequence": "myriadthunder:blocks/" + b})
w(os.path.join(D, 'recipe/pill_furnace.json'), {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": "minecraft:copper_ingot", "F": "minecraft:furnace", "S": "minecraft:cobblestone"},
    "pattern": ["C C", "CFC", "SSS"], "result": {"id": "myriadthunder:pill_furnace"}})
w(os.path.join(D, 'recipe/master_altar.json'), {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"G": "minecraft:gold_ingot", "L": "minecraft:lapis_lazuli", "B": "minecraft:stone_bricks"},
    "pattern": ["G G", "BLB", "BBB"], "result": {"id": "myriadthunder:master_altar"}})

# ================================================================== 2.0: crystals, veins, mats, formations, baths, stations, weapons
GRADES = ['lowest', 'low', 'medium', 'high', 'supreme', 'immortal']
GRADE_NAMES = ['Lowest', 'Low', 'Medium', 'High', 'Supreme', 'Immortal']
GRADE_RGB = [(0x9a, 0xa7, 0xb0), (0x7f, 0xd0, 0xc0), (0x6f, 0xb4, 0xff), (0xb4, 0x8c, 0xff), (0xff, 0xc8, 0x61), (0xff, 0x7a, 0x9c)]
def mix(a, b, t): return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))
def shade(c, k): return tuple(max(0, min(255, int(c[i] * k))) for i in range(3))
def rgba(c, a=255): return (c[0], c[1], c[2], a)
def block_drop(name, drop=None, lo=1, hi=1):
    entry = {"type": "minecraft:item", "name": "myriadthunder:" + (drop or name)}
    if hi > 1: entry["modifier"] = [{"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}, {"type": "minecraft:explosion_decay"}]
    w(os.path.join(D, 'loot_table/blocks', name + '.json'), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [entry],
        **({"condition": {"type": "minecraft:survives_explosion"}} if hi == 1 else {})}], "random_sequence": "myriadthunder:blocks/" + name})
def simple_state(name): w(os.path.join(A, 'blockstates', name + '.json'), {"variants": {"": {"model": "myriadthunder:block/" + name}}})
def item_of_block(name): w(os.path.join(A, 'items', name + '.json'), {"model": {"type": "minecraft:model", "model": "myriadthunder:block/" + name}})
def flat_item(name, tex=None):
    w(os.path.join(A, 'models/item', name + '.json'), {"parent": "minecraft:item/generated", "textures": {"layer0": "myriadthunder:item/" + (tex or name)}})
    w(os.path.join(A, 'items', name + '.json'), {"model": {"type": "minecraft:model", "model": "myriadthunder:item/" + name}})
def bmodel(name, textures, elements, parent="minecraft:block/block"):
    m = {"parent": parent, "textures": {k: "myriadthunder:block/" + v for k, v in textures.items()}}
    if elements is not None: m["elements"] = elements
    w(os.path.join(A, 'models/block', name + '.json'), m)
def cube_all(name, tex): bmodel(name, {"all": tex}, None, "minecraft:block/cube_all")
def cube_bt(name, side, top, bottom): bmodel(name, {"side": side, "top": top, "bottom": bottom}, None, "minecraft:block/cube_bottom_top")
pickaxe, need_iron, need_diamond = ["myriadthunder:pill_furnace", "myriadthunder:master_altar"], [], []

# ---- qi crystals and vein stone
def crystal_tex(col, seed):
    r = random.Random(seed); im = Image.new('RGBA', (16, 16)); px = im.load()
    for x in range(16):
        for y in range(16):
            facet = ((x * 3 + y * 5) // 7 + (x - y) // 5) % 4
            k = 0.62 + 0.14 * facet + r.uniform(-0.04, 0.04) + (0.25 if (x + y) % 9 == 0 else 0)
            px[x, y] = rgba(shade(mix(col, (255, 255, 255), 0.25), k))
    return im
def crystal_item(col):
    im = img(); d = ImageDraw.Draw(im)
    light, dark, mid = mix(col, (255, 255, 255), 0.6), shade(col, 0.55), col
    d.polygon([(8, 1), (12, 7), (9, 14), (5, 13), (4, 7)], fill=rgba(mid), outline=rgba(dark))
    d.polygon([(8, 1), (9, 14), (5, 13), (4, 7)], fill=rgba(shade(mid, 0.82)))
    d.line([(8, 2), (8, 13)], fill=rgba(light)); d.line([(8, 2), (5, 7)], fill=rgba(light))
    d.polygon([(11, 9), (13, 12), (11, 14), (10, 12)], fill=rgba(shade(mid, 0.9)), outline=rgba(dark))
    im.putpixel((6, 5), rgba((255, 255, 255))); im.putpixel((7, 4), rgba((255, 255, 255)))
    return im
def vein_tex(col, seed, g):
    r = random.Random(seed); im = noise_tex((112, 112, 118), 10, seed); px = im.load()
    for n in range(4 + g):
        x, y = r.randint(1, 14), r.randint(1, 14)
        for step in range(r.randint(4, 7)):
            if 0 <= x < 16 and 0 <= y < 16:
                px[x, y] = rgba(mix(col, (255, 255, 255), 0.35 if step % 2 else 0.0))
                if 0 <= x + 1 < 16 and r.random() < 0.5: px[x + 1, y] = rgba(shade(col, 0.75))
            x += r.choice((-1, 0, 1)); y += r.choice((-1, 1, 1))
    return im
for g, gid in enumerate(GRADES):
    col = GRADE_RGB[g]
    save(crystal_tex(col, 100 + g), 'block/qi_crystal_' + gid); save(crystal_item(col), 'item/qi_crystal_' + gid)
    spikes = [el([6, 0, 6], [10, 13, 10], "c"), el([3, 0, 4], [6, 8, 7], "c"), el([10, 0, 9], [13, 9, 12], "c"), el([4, 0, 10], [7, 6, 13], "c"), el([10, 0, 3], [12, 5, 5], "c")]
    bmodel('qi_crystal_' + gid, {"c": 'qi_crystal_' + gid, "particle": 'qi_crystal_' + gid}, spikes)
    simple_state('qi_crystal_' + gid); flat_item('qi_crystal_' + gid); block_drop('qi_crystal_' + gid)
    save(vein_tex(col, 200 + g, g), 'block/spirit_vein_' + gid); cube_all('spirit_vein_' + gid, 'spirit_vein_' + gid)
    simple_state('spirit_vein_' + gid); item_of_block('spirit_vein_' + gid); block_drop('spirit_vein_' + gid, 'qi_crystal_' + gid, 1, 3)
    pickaxe += ['myriadthunder:qi_crystal_' + gid, 'myriadthunder:spirit_vein_' + gid]
    if g in (2, 3): need_iron.append('myriadthunder:spirit_vein_' + gid)
    if g >= 4: need_diamond.append('myriadthunder:spirit_vein_' + gid)
    # a cultivator can lay a vein of their own: four crystals pressed into a block of vein stone
    w(os.path.join(D, 'recipe/spirit_vein_' + gid + '.json'), {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": "myriadthunder:qi_crystal_" + gid},
        "pattern": ["CC", "CC"], "result": {"id": "myriadthunder:spirit_vein_" + gid}})
    if g < 5:
        w(os.path.join(D, 'recipe/qi_crystal_' + GRADES[g + 1] + '.json'), {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": "myriadthunder:qi_crystal_" + gid},
            "pattern": ["CCC", "CCC", "CCC"], "result": {"id": "myriadthunder:qi_crystal_" + GRADES[g + 1]}})

# ---- cultivation mats
def mat_tex(kind):
    im = Image.new('RGBA', (16, 16)); px = im.load(); r = random.Random(300 + kind)
    for x in range(16):
        for y in range(16):
            dx, dy = x - 7.5, y - 7.5; d = math.sqrt(dx * dx + dy * dy)
            if kind == 0:
                base = (196, 170, 104) if (x // 2 + y // 2) % 2 == 0 else (172, 146, 84)
                c = shade(base, 1 + r.uniform(-0.06, 0.06))
                if x in (0, 15) or y in (0, 15): c = (120, 96, 52)
            elif kind == 1:
                c = shade((168, 36, 44), 1 + r.uniform(-0.05, 0.05))
                if x in (0, 15) or y in (0, 15) or x in (1, 14) or y in (1, 14): c = (228, 186, 92)
                if 4.2 < d < 5.4: c = (240, 208, 120)
                if d < 1.6: c = (250, 232, 170)
            else:
                c = shade((92, 176, 132), 1 + r.uniform(-0.05, 0.05))
                if (x * 3 + y * 7) % 13 == 0: c = (188, 232, 208)
                if x in (0, 15) or y in (0, 15): c = (52, 112, 84)
                if 4.4 < d < 5.6: c = (214, 244, 226)
                if d < 1.4: c = (236, 252, 242)
            px[x, y] = rgba(c)
    return im
for k, mid in enumerate(['reed_mat', 'silk_mat', 'jade_mat']):
    save(mat_tex(k), 'block/' + mid)
    bmodel(mid, {"t": mid, "particle": mid}, [el([0, 0, 0], [16, 1, 16], "t")])
    simple_state(mid); item_of_block(mid); block_drop(mid)
pickaxe.append('myriadthunder:jade_mat')
w(os.path.join(D, 'recipe/reed_mat.json'), {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"S": "minecraft:sugar_cane"}, "pattern": ["SSS", "SSS"], "result": {"id": "myriadthunder:reed_mat"}})
w(os.path.join(D, 'recipe/reed_mat_wheat.json'), {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"S": "minecraft:wheat"}, "pattern": ["SSS", "SSS"], "result": {"id": "myriadthunder:reed_mat"}})
w(os.path.join(D, 'recipe/silk_mat.json'), {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"S": "minecraft:string", "M": "myriadthunder:reed_mat", "C": "myriadthunder:qi_crystal_low"},
    "pattern": [" S ", "SMS", " C "], "result": {"id": "myriadthunder:silk_mat"}})
w(os.path.join(D, 'recipe/jade_mat.json'), {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"E": "minecraft:emerald", "M": "myriadthunder:silk_mat", "C": "myriadthunder:qi_crystal_high"},
    "pattern": ["EEE", "EME", "ECE"], "result": {"id": "myriadthunder:jade_mat"}})

# ---- formation core
def formation_top(x, y, c):
    dx, dy = x - 7.5, y - 7.5; d = math.sqrt(dx * dx + dy * dy); ang = math.atan2(dy, dx)
    if d < 2.0: return (150, 220, 255, 255)
    if 2.0 <= d < 2.8: return (242, 199, 107, 255)
    if 4.6 < d < 6.8 and int((ang + math.pi) / (math.pi / 4) + 0.5) % 1 == 0 and abs(((ang + math.pi) % (math.pi / 4)) - math.pi / 8) < 0.28: return (242, 199, 107, 255)
    if 7.0 < d < 7.8: return (200, 160, 80, 255)
    return c
save(noise_tex((96, 98, 110), 8, 31, formation_top), 'block/formation_core_top'); save(noise_tex((86, 88, 98), 8, 32, stone), 'block/formation_core_side')
bmodel('formation_core', {"top": 'formation_core_top', "side": 'formation_core_side', "bottom": 'formation_core_side', "particle": 'formation_core_side'},
    [el([0, 0, 0], [16, 2, 16], side3), el([5, 2, 5], [11, 3, 11], side3)])
simple_state('formation_core'); item_of_block('formation_core'); block_drop('formation_core'); pickaxe.append('myriadthunder:formation_core')
w(os.path.join(D, 'recipe/formation_core.json'), {"type": "minecraft:crafting_shaped", "category": "misc",
    "key": {"G": "minecraft:gold_ingot", "C": "myriadthunder:qi_crystal_low", "D": "minecraft:diamond", "S": "minecraft:stone_bricks"},
    "pattern": ["GCG", "CDC", "SSS"], "result": {"id": "myriadthunder:formation_core"}})

# ---- herbal bath
def tub_side(x, y, c):
    if y in (3, 12): return (70, 70, 78, 255)
    if x % 4 == 0: return (92, 60, 32, 255)
    return c
def tub_top(x, y, c):
    if x < 2 or x > 13 or y < 2 or y > 13: return (120, 82, 46, 255)
    k = 1 + 0.08 * math.sin(x * 1.3 + y * 0.7)
    base = shade((74, 142, 96), k)
    if (x * 5 + y * 3) % 11 == 0: base = (196, 222, 150)
    return rgba(base)
save(noise_tex((138, 96, 54), 9, 41, tub_side), 'block/herbal_bath_side'); save(noise_tex((110, 76, 44), 6, 42), 'block/herbal_bath_bottom'); save(noise_tex((74, 142, 96), 5, 43, tub_top), 'block/herbal_bath_top')
tubt = {"north": "side", "south": "side", "east": "side", "west": "side", "up": "bottom", "down": "bottom"}
bmodel('herbal_bath', {"side": 'herbal_bath_side', "top": 'herbal_bath_top', "bottom": 'herbal_bath_bottom', "particle": 'herbal_bath_side'},
    [el([0, 0, 0], [16, 4, 16], tubt), el([0, 4, 0], [2, 16, 16], tubt), el([14, 4, 0], [16, 16, 16], tubt), el([2, 4, 0], [14, 16, 2], tubt), el([2, 4, 14], [14, 16, 16], tubt),
     el([2, 4, 2], [14, 13, 14], side3)])
simple_state('herbal_bath'); item_of_block('herbal_bath'); block_drop('herbal_bath')
w(os.path.join(D, 'recipe/herbal_bath.json'), {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"P": "#minecraft:planks", "C": "minecraft:cauldron"},
    "pattern": ["P P", "PCP", "PPP"], "result": {"id": "myriadthunder:herbal_bath"}})

# ---- sect furnishings
def glyphs(im, cols, rows, colour, seed, x0=5, y0=3):
    r = random.Random(seed); px = im.load()
    for cx in range(cols):
        for cy in range(rows):
            for dx in range(2):
                for dy in range(2):
                    if r.random() < 0.72: px[x0 + cx * 3 + dx, y0 + cy * 3 + dy] = colour
def wood(base, seed):
    return noise_tex(base, 7, seed, lambda x, y, c: (max(0, c[0] - 18), max(0, c[1] - 14), max(0, c[2] - 10), 255) if x % 5 == 0 else c)
t = wood((58, 34, 28), 51); glyphs(t, 2, 4, (242, 199, 107, 255), 52, 5, 2); save(t, 'block/ancestral_tablet')
bmodel('ancestral_tablet', {"t": 'ancestral_tablet', "particle": 'ancestral_tablet'}, [el([2, 0, 4], [14, 2, 12], "t"), el([4, 2, 6], [12, 16, 10], "t")])
t = wood((150, 110, 66), 53); d2 = ImageDraw.Draw(t)
for (x0, y0, x1, y1, col) in ((2, 2, 6, 7, (236, 226, 200)), (8, 3, 13, 6, (240, 210, 170)), (3, 9, 7, 13, (232, 216, 186)), (9, 8, 13, 13, (236, 226, 200))):
    d2.rectangle([x0, y0, x1, y1], fill=col + (255,)); d2.line([(x0 + 1, y0 + 2), (x1 - 1, y0 + 2)], fill=(90, 70, 60, 255)); t.putpixel((x0, y0), (190, 40, 40, 255))
save(t, 'block/mission_board'); save(wood((120, 86, 50), 54), 'block/mission_board_post')
bmodel('mission_board', {"t": 'mission_board', "p": 'mission_board_post', "particle": 'mission_board_post'},
    [el([1, 0, 7], [3, 16, 9], "p"), el([13, 0, 7], [15, 16, 9], "p"), el([0, 4, 6], [16, 16, 7], "t"), el([0, 4, 7], [16, 16, 10], "p"), el([0, 4, 9.9], [16, 16, 10], "t")])
def vault_side(x, y, c):
    if x in (0, 15) or y in (0, 15) or x in (5, 10): return (58, 58, 66, 255)
    if 6 <= x <= 9 and 6 <= y <= 10: return (242, 199, 107, 255) if not (7 <= x <= 8 and 8 <= y <= 9) else (60, 40, 20, 255)
    return c
save(noise_tex((96, 44, 40), 8, 55, vault_side), 'block/sect_vault_side'); save(noise_tex((80, 38, 34), 8, 56, lambda x, y, c: (58, 58, 66, 255) if x in (0, 15) or y in (0, 15) or x in (5, 10) else c), 'block/sect_vault_top')
cube_bt('sect_vault', 'sect_vault_side', 'sect_vault_top', 'sect_vault_top')
t = noise_tex((128, 130, 138), 9, 57, stone); glyphs(t, 2, 4, (60, 200, 220, 255), 58, 5, 2); save(t, 'block/trial_stele')
bmodel('trial_stele', {"t": 'trial_stele', "particle": 'trial_stele'}, [el([1, 0, 4], [15, 2, 12], "t"), el([2, 2, 5], [14, 16, 11], "t")])
save(noise_tex((104, 78, 54), 10, 59), 'block/sword_grave_dirt')
t = Image.new('RGBA', (16, 16)); px = t.load()
for x in range(16):
    for y in range(16): px[x, y] = rgba(shade((168, 176, 190), 0.8 + 0.25 * ((x + y) % 3 == 0) + 0.1 * (x % 2)))
save(t, 'block/sword_grave_blade'); save(wood((70, 40, 30), 60), 'block/sword_grave_hilt')
bmodel('sword_grave', {"d": 'sword_grave_dirt', "b": 'sword_grave_blade', "h": 'sword_grave_hilt', "particle": 'sword_grave_dirt'},
    [el([3, 0, 3], [13, 2, 13], "d"), el([5, 2, 5], [11, 3, 11], "d"), el([7, 3, 7.5], [9, 12, 8.5], "b"), el([5, 12, 7], [11, 13, 9], "h"), el([7.5, 13, 7.5], [8.5, 16, 8.5], "h")])
def seal(x, y, c):
    dx, dy = x - 7.5, y - 7.5; d = math.sqrt(dx * dx + dy * dy)
    if 5.0 < d < 6.2 or (abs(dx) < 0.8 and d < 5) or (abs(dy) < 0.8 and d < 5) or (abs(abs(dx) - abs(dy)) < 0.7 and 2 < d < 5): return (230, 60, 50, 255)
    if x in (0, 15) or y in (0, 15): return (90, 90, 100, 255)
    return c
save(noise_tex((34, 26, 44), 6, 61, seal), 'block/seal_stone'); cube_all('seal_stone', 'seal_stone')
def shelf(x, y, c):
    if y in (0, 5, 10, 15) or x in (0, 15): return (92, 60, 32, 255)
    row = y // 5
    k = (x + row * 2) % 4
    if k == 3: return (60, 38, 22, 255)
    return [(226, 212, 176, 255), (200, 60, 54, 255), (86, 120, 180, 255)][(x // 4 + row) % 3] if y % 5 in (1, 2, 3, 4) else c
save(noise_tex((150, 110, 66), 6, 62, shelf), 'block/scripture_shelf_side'); save(wood((120, 86, 50), 63), 'block/scripture_shelf_top')
cube_bt('scripture_shelf', 'scripture_shelf_side', 'scripture_shelf_top', 'scripture_shelf_top')
def forge_side(x, y, c):
    if y < 3: return (60, 60, 68, 255)
    if 5 <= x <= 10 and 6 <= y <= 12: return (255, 150 + 6 * (12 - y), 50, 255) if (x + y) % 2 else (255, 208, 90, 255)
    if x in (4, 11) and 5 <= y <= 13 or y in (5, 13) and 4 <= x <= 11: return (48, 48, 54, 255)
    return bronze(x, y, c) if y > 13 else c
def forge_top(x, y, c):
    dx, dy = x - 7.5, y - 7.5
    if abs(dx) < 5 and abs(dy) < 3: return (70, 72, 82, 255) if abs(dy) < 2 else (50, 52, 60, 255)
    return c
save(noise_tex((104, 100, 104), 9, 64, forge_side), 'block/spirit_forge_side'); save(noise_tex((92, 90, 96), 8, 65, forge_top), 'block/spirit_forge_top')
cube_bt('spirit_forge', 'spirit_forge_side', 'spirit_forge_top', 'pill_furnace_bottom')
STATIONS = ['ancestral_tablet', 'mission_board', 'sect_vault', 'trial_stele', 'sword_grave', 'seal_stone', 'scripture_shelf', 'spirit_forge']
for n in STATIONS:
    simple_state(n); item_of_block(n); block_drop(n); pickaxe.append('myriadthunder:' + n)
w(os.path.join(D, 'recipe/spirit_forge.json'), {"type": "minecraft:crafting_shaped", "category": "misc",
    "key": {"I": "minecraft:iron_ingot", "C": "myriadthunder:qi_crystal_low", "B": "minecraft:blast_furnace", "S": "minecraft:stone_bricks"},
    "pattern": ["III", "CBC", "SSS"], "result": {"id": "myriadthunder:spirit_forge"}})

# ---- weapons: sword (jian), sabre (dao), spear (qiang), flying sword, in three grades
WGRADES = ['spirit_iron', 'mystic_steel', 'heaven_gold']
WPAL = [  # blade, edge light, blade dark, hilt wrap, guard
    ((150, 168, 190), (226, 238, 250), (86, 100, 124), (40, 52, 96), (196, 170, 104)),
    ((150, 132, 214), (214, 240, 255), (84, 66, 150), (74, 34, 110), (120, 220, 230)),
    ((244, 204, 96), (255, 250, 220), (176, 124, 40), (150, 30, 36), (120, 220, 170)),
]
def put(im, x, y, c):
    if 0 <= x < im.size[0] and 0 <= y < im.size[1]: im.putpixel((x, y), rgba(c))
def sword_art(pal, n=16):
    blade, light, dark, wrap, guard = pal; im = img(n)
    for i in range(3, 13):                      # blade from (4,11) up to the tip at (13,2)
        x, y = i + 1, 14 - i
        put(im, x, y, light); put(im, x - 1, y, dark); put(im, x, y + 1, blade)
    put(im, 14, 1, light); put(im, 13, 1, blade); put(im, 14, 2, blade)
    for x, y in ((2, 10), (3, 11), (4, 12), (5, 13), (3, 10), (4, 11), (5, 12)): put(im, x, y, guard)   # guard across the blade
    put(im, 2, 13, wrap); put(im, 3, 12, wrap); put(im, 1, 14, wrap); put(im, 2, 14, shade(wrap, 0.7)); put(im, 3, 13, shade(wrap, 0.7))
    put(im, 0, 15, guard); put(im, 1, 15, shade(guard, 0.7))
    return im
def sabre_art(pal):
    blade, light, dark, wrap, guard = pal; im = img()
    pts = [(4, 11, 1), (5, 10, 1), (6, 9, 2), (7, 8, 2), (8, 7, 2), (9, 6, 3), (10, 5, 3), (11, 4, 3), (12, 3, 2), (13, 3, 1)]
    for x, y, wdt in pts:
        for k in range(wdt):
            put(im, x - k, y - k, blade if k else dark)
        put(im, x - wdt, y - wdt, light)
    put(im, 14, 3, dark); put(im, 13, 2, light)
    for x, y in ((3, 11), (4, 12), (5, 12), (3, 10)): put(im, x, y, guard)
    put(im, 3, 12, wrap); put(im, 2, 13, wrap); put(im, 2, 12, shade(wrap, 0.7)); put(im, 1, 14, wrap)
    for x, y in ((0, 13), (0, 15), (2, 15), (1, 15), (0, 14)): put(im, x, y, guard)      # ring pommel
    return im
def spear_art(pal, n=16):
    blade, light, dark, wrap, guard = pal; im = img(n); s = n // 16
    shaft = (122, 84, 50)
    for i in range(0, 11 * s):
        x, y = 1 * s + i, n - 2 * s - i
        put(im, x, y, shaft); put(im, x, y + 1, shade(shaft, 0.72))
    tx, ty = 12 * s, n - 13 * s                 # the head sits at the top right
    for i in range(0, 3 * s):
        for k in range(-(min(i, 3 * s - 1 - i) // max(1, s)) - (1 if s > 1 else 0), (min(i, 3 * s - 1 - i) // max(1, s)) + 1 + (1 if s > 1 else 0)):
            put(im, tx + i + k, ty - i + k, blade if k else light)
    put(im, tx + 3 * s, ty - 3 * s, light)
    for i in range(0, 2 * s):                   # red tassel under the head
        put(im, tx - 1 - i // 2, ty + 1 + i, (200, 44, 44)); put(im, tx - 2 - i // 2, ty + 1 + i, (150, 30, 36))
    put(im, tx - 1, ty, guard); put(im, tx, ty + 1, guard)
    return im
def flying_art(pal):
    blade, light, dark, wrap, guard = pal; im = img()
    for i in range(2, 13):
        x, y = i + 1, 14 - i
        put(im, x, y, light); put(im, x, y + 1, blade)
    put(im, 14, 1, light); put(im, 13, 1, blade)
    put(im, 2, 13, guard); put(im, 1, 14, wrap); put(im, 2, 14, shade(wrap, 0.7))
    glow = mix(blade, (255, 255, 255), 0.5)
    for x, y in ((5, 6), (8, 3), (10, 9), (12, 6), (6, 12), (3, 8), (14, 4)): im.putpixel((x, y), rgba(glow, 200))
    for x, y in ((9, 2), (11, 10), (4, 7)): im.putpixel((x, y), rgba((255, 255, 255), 235))
    return im
swords_tag, spears_tag = [], []
for gi, gid in enumerate(WGRADES):
    pal = WPAL[gi]
    for kind, art in (('sword', sword_art), ('sabre', sabre_art), ('flying_sword', flying_art)):
        name = gid + '_' + kind
        save(art(pal), 'item/' + name)
        w(os.path.join(A, 'models/item', name + '.json'), {"parent": "minecraft:item/handheld", "textures": {"layer0": "myriadthunder:item/" + name}})
        w(os.path.join(A, 'items', name + '.json'), {"model": {"type": "minecraft:model", "model": "myriadthunder:item/" + name}})
        swords_tag.append('myriadthunder:' + name)
    name = gid + '_spear'
    save(spear_art(pal, 16), 'item/' + name); save(spear_art(pal, 32), 'item/' + name + '_in_hand')
    w(os.path.join(A, 'models/item', name + '.json'), {"parent": "minecraft:item/generated", "textures": {"layer0": "myriadthunder:item/" + name}})
    w(os.path.join(A, 'models/item', name + '_in_hand.json'), {"parent": "minecraft:item/spear_in_hand", "textures": {"layer0": "myriadthunder:item/" + name + "_in_hand"}})
    w(os.path.join(A, 'items', name + '.json'), {"model": {"type": "minecraft:select", "property": "minecraft:display_context",
        "cases": [{"when": ["gui", "ground", "fixed", "on_shelf"], "model": {"type": "minecraft:model", "model": "myriadthunder:item/" + name}}],
        "fallback": {"type": "minecraft:model", "model": "myriadthunder:item/" + name + "_in_hand"}}, "swap_animation_scale": 1.95})
    spears_tag.append('myriadthunder:' + name)
w(os.path.join(ROOT, 'data/minecraft/tags/item/swords.json'), {"replace": False, "values": swords_tag})
w(os.path.join(ROOT, 'data/minecraft/tags/item/spears.json'), {"replace": False, "values": spears_tag})
for kind, pattern, key in (('sword', ["I", "I", "C"], {"I": "minecraft:iron_ingot", "C": "myriadthunder:qi_crystal_lowest"}),
                           ('sabre', [" I", "II", "C "], {"I": "minecraft:iron_ingot", "C": "myriadthunder:qi_crystal_lowest"}),
                           ('spear', ["  I", " S ", "C  "], {"I": "minecraft:iron_ingot", "S": "minecraft:stick", "C": "myriadthunder:qi_crystal_lowest"}),
                           ('flying_sword', ["  I", " I ", "C  "], {"I": "minecraft:iron_ingot", "C": "myriadthunder:qi_crystal_low"})):
    w(os.path.join(D, 'recipe/spirit_iron_' + kind + '.json'), {"type": "minecraft:crafting_shaped", "category": "equipment", "key": key, "pattern": pattern, "result": {"id": "myriadthunder:spirit_iron_" + kind}})

# mineable with a pickaxe, and what the better veins ask of the pickaxe
w(os.path.join(ROOT, 'data/minecraft/tags/block/mineable/pickaxe.json'), {"replace": False, "values": pickaxe})
w(os.path.join(ROOT, 'data/minecraft/tags/block/needs_iron_tool.json'), {"replace": False, "values": need_iron})
w(os.path.join(ROOT, 'data/minecraft/tags/block/needs_diamond_tool.json'), {"replace": False, "values": need_diamond})

# ------------------------------------------------------------------ people: 64x64 skins for sect members and townsfolk
def skin(robe, trim, sash, hair, skin_tone, female, style, seed):
    """style: disciple, inner, elder, town, merchant, guard, imperial, emperor, noble, puppet, phantom"""
    r = random.Random(seed); im = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    def box(x, y, wd, h, dp, col, var=6):
        # a player-model box unwrapped at (x, y): top, bottom, then right, front, left, back
        for (rx, ry, rw, rh, k) in ((x + dp, y, wd, dp, 1.08), (x + dp + wd, y, wd, dp, 0.7), (x, y + dp, dp, h, 0.86), (x + dp, y + dp, wd, h, 1.0), (x + dp + wd, y + dp, dp, h, 0.86), (x + 2 * dp + wd, y + dp, wd, h, 0.8)):
            for px_ in range(rx, rx + rw):
                for py_ in range(ry, ry + rh):
                    im.putpixel((px_, py_), rgba(shade(col, k * (1 + r.uniform(-var, var) / 100))))
    wooden = style == 'puppet'; ghost = style == 'phantom'
    if wooden: skin_tone = (150, 110, 66); robe = (128, 92, 54); trim = (92, 62, 34); sash = (92, 62, 34); hair = (150, 110, 66)
    if ghost: skin_tone = (176, 200, 220); robe = (120, 150, 190); trim = (200, 226, 246); sash = (90, 110, 150); hair = (220, 234, 246)
    box(0, 0, 8, 8, 8, skin_tone, 3)                      # head
    box(16, 16, 8, 12, 4, robe); box(40, 16, 4, 12, 4, robe); box(32, 48, 4, 12, 4, robe)   # body, right arm, left arm
    box(0, 16, 4, 12, 4, robe); box(16, 48, 4, 12, 4, robe)                                   # legs (the robe falls over them)
    dark = shade(robe, 0.62)
    # hair: the top, back and sides of the head, and a fringe
    for (rx, ry, rw, rh) in ((8, 0, 8, 8), (24, 8, 8, 8 if female else 6), (0, 8, 8, 3), (16, 8, 8, 3), (8, 8, 8, 2)):
        d.rectangle([rx, ry, rx + rw - 1, ry + rh - 1], fill=rgba(hair))
    if female:
        d.rectangle([0, 8, 1, 15], fill=rgba(hair)); d.rectangle([22, 8, 23, 15], fill=rgba(hair)); d.rectangle([8, 8, 8, 13], fill=rgba(hair)); d.rectangle([15, 8, 15, 13], fill=rgba(hair))
    if not wooden:
        # face: brows, eyes, mouth
        eye = (240, 244, 255) if ghost else (30, 24, 24)
        for ex in (10, 13): im.putpixel((ex, 12), rgba(eye)); im.putpixel((ex, 11), rgba(shade(hair, 0.8)))
        im.putpixel((11, 14), rgba(shade(skin_tone, 0.72))); im.putpixel((12, 14), rgba(shade(skin_tone, 0.72)))
        if style in ('elder', 'emperor') and not female:
            for bx, by in ((10, 15), (11, 15), (12, 15), (13, 15), (11, 14), (12, 14)): im.putpixel((bx, by), rgba(hair))
    else:
        d.line([(9, 11), (14, 11)], fill=rgba((60, 40, 22))); d.line([(11, 13), (12, 13)], fill=rgba((60, 40, 22)))
    # topknot or bun on the hat layer (top of the head), with a pin in the trim colour
    d.rectangle([43, 2, 44, 5], fill=rgba(hair)); d.rectangle([42, 3, 45, 4], fill=rgba(hair)); im.putpixel((43, 3), rgba(trim)); im.putpixel((44, 4), rgba(trim))
    if style in ('emperor',):
        d.rectangle([40, 0, 47, 7], fill=rgba((40, 36, 44))); d.rectangle([41, 1, 46, 6], fill=rgba((242, 199, 107)))
        d.rectangle([40, 8, 47, 9], fill=rgba((242, 199, 107)))
    if style in ('guard', 'imperial'):
        helm = (120, 124, 134) if style == 'guard' else (200, 60, 50)
        for (rx, ry, rw, rh) in ((40, 0, 8, 8), (32, 8, 8, 3), (40, 8, 8, 2), (48, 8, 8, 3), (56, 8, 8, 5)): d.rectangle([rx, ry, rx + rw - 1, ry + rh - 1], fill=rgba(helm))
        d.rectangle([43, 1, 44, 6], fill=rgba((242, 199, 107) if style == 'imperial' else (200, 50, 50)))
    # the robe's front: a crossed collar, a sash, and trim at the hems
    for i in range(0, 5):
        im.putpixel((20 + i, 20 + i), rgba(trim)); im.putpixel((27 - i, 20 + i), rgba(trim))
    d.rectangle([20, 26, 27, 27], fill=rgba(sash)); d.rectangle([16, 26, 19, 27], fill=rgba(shade(sash, 0.85))); d.rectangle([28, 26, 39, 27], fill=rgba(shade(sash, 0.8)))
    im.putpixel((23, 28), rgba(trim)); im.putpixel((23, 29), rgba(trim))
    for (rx, ry, rw) in ((40, 30, 16), (32, 62, 16), (0, 30, 16), (16, 62, 16)): d.rectangle([rx, ry, rx + rw - 1, ry + 1], fill=rgba(trim if style != 'disciple' else dark))
    # hands and feet
    for (rx, ry) in ((44, 30), (36, 62)): d.rectangle([rx, ry, rx + 3, ry + 1], fill=rgba(skin_tone))
    for (rx, ry) in ((4, 30), (20, 62)): d.rectangle([rx, ry, rx + 3, ry + 1], fill=rgba((40, 34, 34)))
    if style in ('elder', 'emperor', 'noble'):
        # an embroidered emblem on the chest and back, and a bordered hem
        for (ex, ey) in ((23, 22), (24, 22), (22, 23), (25, 23), (23, 24), (24, 24)): im.putpixel((ex, ey), rgba(trim))
        d.rectangle([34, 22, 37, 25], outline=rgba(trim))
        d.rectangle([20, 30, 27, 31], fill=rgba(trim))
    if style in ('guard', 'imperial'):
        plate = (130, 134, 146) if style == 'guard' else (214, 172, 72)
        d.rectangle([20, 20, 27, 25], fill=rgba(plate)); d.rectangle([32, 20, 39, 25], fill=rgba(shade(plate, 0.8)))
        for sx in (44, 36): d.rectangle([sx, 20 if sx == 44 else 52, sx + 3, 22 if sx == 44 else 54], fill=rgba(plate))
        d.line([(20, 22), (27, 22)], fill=rgba(shade(plate, 0.7)))
    if style == 'merchant':
        d.rectangle([20, 21, 27, 25], fill=rgba(shade(robe, 1.15))); im.putpixel((23, 23), rgba((242, 199, 107))); im.putpixel((24, 23), rgba((242, 199, 107)))
    if ghost:
        px = im.load()
        for x in range(64):
            for y in range(64):
                if px[x, y][3]: px[x, y] = px[x, y][:3] + (255,)
    return im
def save_skin(im, name):
    pth = os.path.join(A, 'textures/entity/npc', name + '.png'); os.makedirs(os.path.dirname(pth), exist_ok=True); im.save(pth)
SECT_COLORS = {'thunder': 0x5a78d8, 'furnace': 0xc0462c, 'sword': 0xd8dce6, 'ironmountain': 0x7a6a58, 'tigercrane': 0xd89a3c, 'vajra': 0xc8a030,
               'cauldron': 0x8c3a6e, 'bagua': 0x3c3c48, 'evergreen': 0x3e8c4e, 'starpalace': 0x2c2c6a}
def rgb(h): return ((h >> 16) & 255, (h >> 8) & 255, h & 255)
TONES = [(236, 200, 170), (224, 184, 150), (206, 164, 128), (240, 210, 184)]
HAIR = [(26, 22, 26), (40, 30, 26), (20, 20, 30)]
skins = []
n = 0
from v6 import people
# the sect uniforms: skin() paints the base, people.dress() adds the coat, mantle, head gear, sect motif and emblem of the rank (outer, inner, core, elder, leader)
BASE_STYLE = {'disciple': 'disciple', 'inner': 'inner', 'core': 'elder', 'elder': 'elder', 'leader': 'elder'}
for sid in people.SECT_LIST:
    L_, M_, D_, A_ = people.PAL[sid]
    for tier in people.TIERS:
        robe, trim, sash = {'disciple': (mix(L_, (232, 226, 212), 0.55), M_, shade(M_, 0.8)), 'inner': (M_, L_, shade(M_, 0.55)),
                            'core': (mix(M_, D_, 0.35), A_, A_), 'elder': (mix(D_, M_, 0.4), (242, 199, 107), (242, 199, 107)),
                            'leader': (M_, (250, 214, 120), (250, 214, 120))}[tier]
        for female in (False, True):
            if tier in people.DRAWN_TIERS: n += 1; continue   # 2.5.1.9: drawn by tools/v6/skins25.py (n still counts, so elders and leaders keep their looks)
            name = f"{sid}_{'disciple' if tier == 'disciple' else tier}_{'f' if female else 'm'}"
            hair = (226, 226, 232) if tier == 'elder' and not female else people.HAIR_OF.get(sid, HAIR[n % 3])
            tone = TONES[n % 4]
            im = skin(robe, trim, sash, hair, tone, female, BASE_STYLE[tier], 900 + n)
            save_skin(people.dress(im, sid, tier, female, tone, hair, 900 + n), name); skins.append(name)
            # variants 1..3 of one rank in one sect (leaders keep the single look that names them): another skin tone, a shade or a new colour of hair, a little more or less colour in the robe
            if tier != 'leader':
                for v in range(1, people.VARIANTS):
                    hv = people.hair_variant(sid, hair, v, n, elder_m=(tier == 'elder' and not female))
                    rv = shade(robe, (1.0, 0.92, 1.07)[v - 1])
                    tv = TONES[(n + v) % 4]
                    imv = skin(rv, trim, sash, hv, tv, female, BASE_STYLE[tier], 900 + n + v * 977)
                    save_skin(people.dress(imv, sid, tier, female, tv, hv, 900 + n + v * 977), f"{name}_{v}"); skins.append(f"{name}_{v}")
            n += 1
# 2.5.1.4: named families in the colours of the sect they are friendliest with (Daniel 2026-11-25): the outer robe's colours with no crest
# and no sect marks for the kin (four looks, as a sect's ranks have), the inner robe for the head; ordinary hair, as they are not of the sect
for fi, sid in enumerate(people.SECT_LIST):
    L_, M_, D_, A_ = people.PAL[sid]
    for tier, tag in (('disciple', 'kin'), ('inner', 'head')):
        robe, trim, sash = {'disciple': (mix(L_, (232, 226, 212), 0.55), M_, shade(M_, 0.8)), 'inner': (M_, L_, shade(M_, 0.55))}[tier]
        for female in (False, True):
            name = f"{sid}_family_{tag}_{'f' if female else 'm'}"
            sd = 1500 + fi * 8 + (4 if tier == 'inner' else 0) + female
            hair = HAIR[(fi + female) % 3]; tone = TONES[(fi + female) % 4]
            im = skin(robe, trim, sash, hair, tone, female, tier, sd)
            save_skin(people.dress(im, sid, tier, female, tone, hair, sd, plain=True), name); skins.append(name)
            if tag == 'kin':
                for v in range(1, people.VARIANTS):
                    hv = people.EXTRA_HAIR[(fi + v) % len(people.EXTRA_HAIR)]
                    rv = shade(robe, (1.0, 0.92, 1.07)[v - 1])
                    tv = TONES[(fi + female + v) % 4]
                    imv = skin(rv, trim, sash, hv, tv, female, tier, sd + v * 977)
                    save_skin(people.dress(imv, sid, tier, female, tv, hv, sd + v * 977, plain=True), f"{name}_{v}"); skins.append(f"{name}_{v}")
# rival disciples (2.4.5): the disciple's coat in the same cut but darker, the accent turned towards crimson, so a patrol is known by its colours; one look per sex
for ri, sid in enumerate(x for x in people.SECT_LIST if x != 'tigercrane'):
    L_, M_, D_, A_ = people.PAL[sid]
    dk = (shade(L_, 0.62), shade(M_, 0.55), shade(D_, 0.6), mix(shade(A_, 0.7), (150, 30, 34), 0.45))
    for female in (False, True):
        robe, trim, sash = mix(dk[0], (96, 92, 96), 0.5), dk[1], shade(dk[1], 0.8)
        hair = people.HAIR_OF.get(sid, HAIR[ri % 3]); tone = TONES[(ri + 1 + female) % 4]
        im = skin(robe, trim, sash, hair, tone, female, 'disciple', 1300 + ri * 2 + female)
        was = people.PAL[sid]; people.PAL[sid] = dk
        try: dressed = people.dress(im, sid, 'disciple', female, tone, hair, 1300 + ri * 2 + female)
        finally: people.PAL[sid] = was
        name = f"{sid}_rival_{'f' if female else 'm'}"; save_skin(dressed, name); skins.append(name)
for i, (robe, trim) in enumerate((((132, 104, 78), (90, 70, 52)), ((92, 110, 132), (60, 72, 90)), ((112, 126, 92), (72, 84, 60)))):
    for female in (False, True):
        save_skin(skin(robe, trim, shade(robe, 0.7), HAIR[i], TONES[(i + female) % 4], female, 'town', 1000 + i * 2 + female), f"townsman_{i}_{'f' if female else 'm'}")
for i, (robe, trim) in enumerate((((150, 44, 60), (242, 199, 107)), ((44, 84, 132), (214, 222, 236)), ((70, 44, 104), (242, 199, 107)))):
    for female in (False, True):
        save_skin(skin(robe, trim, trim, HAIR[(i + 1) % 3], TONES[(i + 2 + female) % 4], female, 'noble', 1100 + i * 2 + female), f"family_{i}_{'f' if female else 'm'}")
for female in (False, True):
    save_skin(skin((60, 120, 96), (242, 199, 107), (150, 40, 40), HAIR[0], TONES[1], female, 'merchant', 1200 + female), f"merchant_{'f' if female else 'm'}")
    save_skin(skin((150, 96, 60), (236, 226, 200), (236, 226, 200), HAIR[1], TONES[0], female, 'merchant', 1210 + female), f"innkeeper_{'f' if female else 'm'}")
    # 2.4.16: the judge of a tournament, in a pale robe with gold trim and a dark sash, grey at the temples (the town's tourney_judge and the peak's peak_judge)
    save_skin(skin((236, 232, 218), (214, 160, 40), (40, 36, 44), (176, 176, 182), TONES[0], female, 'elder', 1230 + female), f"judge_{'f' if female else 'm'}")
# 2.4.34: roadside masters (hermit, martial hermit, remnant will), painted by v6/hermits.py
from v6 import hermits
hermits.hermit_skins(skin, save_skin, TONES)
save_skin(skin((70, 76, 92), (150, 40, 40), (150, 40, 40), HAIR[0], TONES[2], False, 'guard', 1220), 'guard_m')
save_skin(skin((150, 34, 38), (242, 199, 107), (242, 199, 107), HAIR[0], TONES[1], False, 'imperial', 1221), 'imperial_guard_m')
save_skin(skin((214, 160, 40), (150, 30, 36), (150, 30, 36), HAIR[2], TONES[0], False, 'emperor', 1222), 'emperor_m')
save_skin(skin((0, 0, 0), (0, 0, 0), (0, 0, 0), (0, 0, 0), (0, 0, 0), False, 'puppet', 1223), 'puppet')
save_skin(skin((0, 0, 0), (0, 0, 0), (0, 0, 0), (0, 0, 0), (0, 0, 0), False, 'phantom', 1224), 'phantom')
# 2.5.1.7 (WP-L): family looks: one part mask per entry of the trees' look vocabulary, laid over the skins above by the client
# (npc_parts/ and its looks.json, tools/v6/looks.py). New files only: none of the skins above changes.
from v6 import looks as family_parts
family_parts.write(A)

# ------------------------------------------------------------------ language
lang = {
    "itemGroup.myriadthunder.main": "Myriad Thunder",
    "item.myriadthunder.spirit_herb": "Spirit Herb", "item.myriadthunder.rare_spirit_herb": "Rare Spirit Herb",
    "item.myriadthunder.beast_core": "Beast Core", "item.myriadthunder.master_core": "Master Core",
    "item.myriadthunder.breakthrough_pill": "Breakthrough Pill", "item.myriadthunder.qi_gathering_pill": "Qi Gathering Pill",
    "item.myriadthunder.enlightenment_pill": "Enlightenment Pill", "item.myriadthunder.thunder_ward_pill": "Thunder Ward Pill",
    "item.myriadthunder.martial_essence_pill": "Martial Essence Pill", "item.myriadthunder.longevity_pill": "Longevity Pill",
    "item.myriadthunder.harmony_pill": "Yin-Yang Harmony Pill", "item.myriadthunder.attribute_pill": "Attribute Pill",
    "item.myriadthunder.martial_pill": "Martial Pill",
    "block.myriadthunder.pill_furnace": "Pill Furnace", "block.myriadthunder.master_altar": "Heaven-Challenging Altar",
    "key.category.myriadthunder.keys": "Myriad Thunder",
    "key.myriadthunder.screen": "Cultivation screen", "key.myriadthunder.codex": "Open the Codex", "key.myriadthunder.circulate": "Circulate (or temper)",
    "key.myriadthunder.guard": "Guard against lightning", "key.myriadthunder.breath": "Breath of Heaven", "key.myriadthunder.storage": "Open spiritual storage",
    "entity.myriadthunder.crimson_serpent": "Twin-Headed Crimson Serpent", "entity.myriadthunder.jadewing_roc": "Jadewing Roc",
    "entity.myriadthunder.flamecrown_lion": "Flamecrown Lion", "entity.myriadthunder.thunder_qilin": "Thunder Qilin",
    "entity.myriadthunder.glacier_kun": "Glacier Kun", "entity.myriadthunder.four_axis_titan": "Four-Axis Titan",
    "entity.myriadthunder.storm_phoenix": "Storm Phoenix", "entity.myriadthunder.star_devouring_toad": "Star-Devouring Toad",
    "entity.myriadthunder.abyssal_devil_lord": "Abyssal Devil Lord", "entity.myriadthunder.will_of_heaven": "Will of Heaven",
    "entity.myriadthunder.heart_demon": "Heart Demon", "entity.myriadthunder.cultivator": "Cultivator",
    "block.myriadthunder.reed_mat": "Reed Cultivation Mat", "block.myriadthunder.silk_mat": "Spirit Silk Cultivation Mat", "block.myriadthunder.jade_mat": "Jade Cultivation Mat",
    "block.myriadthunder.formation_core": "Formation Core", "block.myriadthunder.herbal_bath": "Herbal Bath",
    "block.myriadthunder.ancestral_tablet": "Soul Plaque", "block.myriadthunder.mission_board": "Mission Board", "block.myriadthunder.sect_vault": "Sect Vault",
    "block.myriadthunder.trial_stele": "Trial Stele", "block.myriadthunder.sword_grave": "Sword Grave", "block.myriadthunder.seal_stone": "Seal Stone",
    "block.myriadthunder.scripture_shelf": "Scripture Shelf", "block.myriadthunder.spirit_forge": "Spirit Forge",
}
for g, gid in enumerate(GRADES):
    lang["block.myriadthunder.qi_crystal_" + gid] = GRADE_NAMES[g] + "-Grade Qi Crystal"
    lang["block.myriadthunder.spirit_vein_" + gid] = GRADE_NAMES[g] + "-Grade Qi Vein Stone"
for gi, gid in enumerate(WGRADES):
    for kind, label in (('sword', 'Sword'), ('sabre', 'Sabre'), ('spear', 'Spear'), ('flying_sword', 'Flying Sword')):
        lang["item.myriadthunder." + gid + "_" + kind] = ['Spirit Iron', 'Mystic Steel', 'Heaven Gold'][gi] + " " + label
# version 6 (tools/v6): icons, particles, scrolls, treasures, banners, new stations and their language keys, merged into the lang above
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import v6
lang = v6.generate(ROOT, lang)
w(os.path.join(A, 'lang/en_gb.json'), lang)       # British spelling is the source
w(os.path.join(A, 'lang/en_us.json'), v6.us(lang))

# ------------------------------------------------------------------ icon: a bolt through a pill ring
ic = Image.new('RGBA', (128, 128), (20, 18, 32, 255)); d = ImageDraw.Draw(ic)
for r in range(60, 0, -1):
    t = r / 60
    d.ellipse([64 - r, 64 - r, 64 + r, 64 + r], fill=(int(40 + 60 * (1 - t)), int(30 + 40 * (1 - t)), int(70 + 80 * (1 - t)), 255))
d.ellipse([22, 22, 106, 106], outline=(242, 199, 107, 255), width=5)
d.polygon([(72, 10), (44, 70), (62, 70), (52, 118), (88, 52), (68, 52), (82, 10)], fill=(255, 240, 180, 255), outline=(242, 199, 107, 255))
os.makedirs(A, exist_ok=True); ic.save(os.path.join(A, 'icon.png'))
print('resources written')
