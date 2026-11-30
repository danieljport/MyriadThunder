"""Items, blocks and data of wave 0 and 1: scrolls, fragments, talismans, three pills, sect treasures, banners and the four new stations. Models, item definitions, blockstates, loot."""
import json, math, os, random
from PIL import Image
from .ids import *
from .pix import *
from .icons import bez
from . import items32


class Ctx:
    """Where to write: the resources root, plus helpers shared with tools/resources.py."""
    def __init__(self, root):
        self.root = root = os.path.abspath(root)   # a relative root once sent the loot tables to assets/.../src/main/resources/data (fixed in 2.2.1)
        self.A = os.path.join(root, 'assets/myriadthunder')
        self.D = os.path.join(root, 'data/myriadthunder')
    def w(self, rel_or_abs, obj):
        p = rel_or_abs if os.path.isabs(rel_or_abs) else os.path.join(self.A, rel_or_abs)
        os.makedirs(os.path.dirname(p), exist_ok=True)
        with open(p, 'w', encoding='utf-8') as f: json.dump(obj, f, indent=2, ensure_ascii=False)
    def wd(self, rel, obj): self.w(os.path.join(self.D, rel), obj)
    def save(self, im, rel):
        if items32.covers(rel): return   # drawn 32 px art wins (tools/art/items32, installed by items32.install)
        p = os.path.join(self.A, 'textures', rel + '.png'); os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p)


def model(c, name, layers, parent='minecraft:item/generated'):
    c.w(f'models/item/{name}.json', {"parent": parent, "textures": {f"layer{i}": "myriadthunder:item/" + l for i, l in enumerate(layers)}})
def item_def(c, name, node): c.w(f'items/{name}.json', {"model": node})
def model_node(name): return {"type": "minecraft:model", "model": "myriadthunder:item/" + name}
def by_grade(prefix, n=5, comp='myriadthunder:grade'):
    """An item definition that picks its model from the int component myriadthunder:grade (0 to n-1)."""
    return {"type": "minecraft:select", "property": "minecraft:component", "component": comp,
            "cases": [{"when": i, "model": model_node(f'{prefix}_{i}')} for i in range(n)], "fallback": model_node(f'{prefix}_0')}


# ------------------------------------------------------------------ scrolls, fragment, talismans (16 px)
PAPER = [  # (paper light, paper mid, ribbon, cap, glow or None)
    ('#f0e0b8', '#d4b886', '#8a6a44', '#5a3a20', None),
    ('#f8e89a', '#e2c05a', '#d09a2a', '#7a4a18', None),
    ('#dcecff', '#9cbcf0', '#4a6cc0', '#2a2a4a', '#6ea0ff'),
    ('#e0f6d8', '#9ad4a0', '#2d8962', '#3a4a2a', '#5fcfa0'),
    ('#fff4c0', '#f2d070', '#e8a020', '#b07818', '#ffd060'),
]


def scroll_tex(g):
    pl, pm, rib, cap, gl = [hx(x) if x else None for x in PAPER[g]]
    angle = -38
    R = lambda pts: rot(pts, angle)
    body = mask(16, lambda u: u.poly(R([(0.14, 0.34), (0.86, 0.34), (0.86, 0.66), (0.14, 0.66)])))
    caps = mask(16, lambda u: (u.poly(R([(0.06, 0.26), (0.16, 0.26), (0.16, 0.74), (0.06, 0.74)])), u.poly(R([(0.84, 0.26), (0.94, 0.26), (0.94, 0.74), (0.84, 0.74)]))))
    band = mask(16, lambda u: u.poly(R([(0.44, 0.31), (0.56, 0.31), (0.56, 0.69), (0.44, 0.69)])))
    paper = bevel(body, {'l': pl, 'm': pm, 'd': mix(pm, rib, 0.25), 's': mix(pm, cap, 0.5), 'r': (255, 255, 255)})
    im = over(paper, bevel(caps, {'l': mix(cap, (255, 255, 255), 0.45), 'm': cap, 'd': shade(cap, 0.75), 's': shade(cap, 0.5), 'r': mix(cap, (255, 255, 255), 0.7)}), bevel(band, {'l': mix(rib, (255, 255, 255), 0.4), 'm': rib, 'd': shade(rib, 0.8), 's': shade(rib, 0.55), 'r': mix(rib, (255, 255, 255), 0.6)}))
    union = Image.new('L', (16, 16)); union.paste(255, (0, 0), body); union.paste(255, (0, 0), caps)
    im = outline(im, shade(mix(cap, (22, 12, 40), 0.4), 0.8))
    if gl: im = over(glow(union, hx(PAPER[g][4]), 1, 140), im)
    return im


def method_scroll_tex(g):
    pl, pm, rib, cap, gl = [hx(x) if x else None for x in PAPER[g]]
    slip_cols = [('#b8c46a', '#8a9a48'), ('#ecd078', '#c4a040'), ('#6a58a8', '#463a7a'), ('#74d0a0', '#3ea072'), ('#fada78', '#d0a030')][g]
    sl, sd = hx(slip_cols[0]), hx(slip_cols[1])
    slips = mask(16, lambda u: [u.rect(0.0625 + i * 0.1875, 0.12, 0.0625 + i * 0.1875 + 0.125, 0.88) for i in range(5)], thr=90)
    im = bevel(slips, {'l': sl, 'm': mix(sl, sd, 0.4), 'd': sd, 's': shade(sd, 0.6), 'r': mix(sl, (255, 255, 255), 0.5)})
    cord = mask(16, lambda u: (u.rect(0.06, 0.28, 0.94, 0.34), u.rect(0.06, 0.66, 0.94, 0.72)), thr=60)
    cc = hx('#c8c8e8') if g == 2 else hx('#c03a30')
    im = over(im, flat(cord, cc))
    tag = mask(16, lambda u: u.rect(0.56, 0.44, 0.94, 0.58))
    im = over(im, bevel(tag, {'l': pl, 'm': rib, 'd': shade(rib, 0.8), 's': shade(rib, 0.55), 'r': (255, 255, 255)}))
    im = outline(im, shade(mix(sd, (22, 12, 40), 0.5), 0.8))
    if gl: im = over(glow(slips, hx(PAPER[g][4]), 1, 130), im)
    return im


def fragment_tex():
    r = custom('#e8fff0', '#58b890', '#1c4a40', '#ffffff', '#f9c277')
    shard = mask(16, lambda u: u.poly([(0.18, 0.32), (0.48, 0.1), (0.84, 0.26), (0.9, 0.62), (0.64, 0.9), (0.3, 0.82), (0.1, 0.56)]))
    im = bevel(shard, r)
    crack = mask(16, lambda u: u.line([(0.52, 0.14), (0.44, 0.42), (0.6, 0.56), (0.5, 0.86)], 0.06))
    im = over(im, flat(crack, hx('#ffe9a0')))
    return over(glow(shard, r['g'], 1, 150), outline(im, r['o']))


def talisman_tex(r):
    pal = [('#f6e6a8', '#e0bc5c', '#c0282a', None), ('#f6ecc0', '#e4cc7a', '#3a9a5a', None), ('#f2ecd0', '#dcd0a0', '#3a78d8', '#6aa0ff'),
           ('#f2e4f4', '#d8bcec', '#8a50d8', '#b890ff'), ('#fff4c0', '#ffd860', '#e0501a', '#ffd060')][r]
    pl, pm, edge = hx(pal[0]), hx(pal[1]), hx(pal[2])
    paper = mask(16, lambda u: u.poly([(0.3, 0.06), (0.7, 0.06), (0.7, 0.86), (0.5, 0.74), (0.3, 0.86)]))
    im = bevel(paper, {'l': pl, 'm': pm, 'd': mix(pm, edge, 0.2), 's': mix(pm, hx('#5a3a20'), 0.4), 'r': (255, 255, 255)})
    inner = mask(16, lambda u: u.poly([(0.36, 0.12), (0.64, 0.12), (0.64, 0.7), (0.5, 0.6), (0.36, 0.7)]))
    from PIL import ImageChops
    ring = ImageChops.subtract(paper, inner)
    im = over(im, flat(ring, edge))
    glyph = mask(16, lambda u: (u.line([(0.5, 0.18), (0.5, 0.52)], 0.07), u.line([(0.42, 0.26), (0.58, 0.26)], 0.06), u.line([(0.42, 0.38), (0.58, 0.38)], 0.06), u.line([(0.44, 0.52), (0.56, 0.52)], 0.05)))
    im = over(im, flat(glyph, shade(edge, 0.75) if r == 0 else hx('#c0282a')))
    tassel = mask(16, lambda u: (u.line([(0.5, 0.84), (0.5, 0.96)], 0.05), ))
    im = over(im, flat(tassel, edge))
    im = outline(im, shade(mix(edge, (22, 12, 40), 0.6), 0.8))
    if pal[3]: im = over(glow(paper, hx(pal[3]), 1, 140), im)
    return im


# ------------------------------------------------------------------ treasure and banner placeholders (real art arrives in wave 4: status `placeholder`)
def treasure_tex(sect):
    r = SECT_RAMP[sect]; S = 32
    ring = mask(S, lambda u: u.ring(0.5, 0.5, 0.42, 0.07))
    gem = mask(S, lambda u: u.poly([(0.5, 0.2), (0.74, 0.5), (0.5, 0.8), (0.26, 0.5)]))
    spark = mask(S, lambda u: u.star(0.76, 0.24, 0.1, 0.03, 4))
    gold = {'l': (255, 240, 170), 'm': (230, 180, 70), 'd': (180, 120, 44), 's': (100, 64, 28), 'r': (255, 252, 214)}
    im = over(bevel(ring, gold), bevel(gem, {'l': r['l'], 'm': r['m'], 'd': r['d'], 's': r['s'], 'r': mix(r['l'], (255, 255, 255), 0.6)}), flat(spark, (255, 255, 255)))
    return over(glow(gem, mix(r['m'], r['l'], 0.5), 2, 130), outline(im, r['o']))


TIER_TRIM = [(150, 152, 160), (70, 122, 214), (228, 186, 78), (190, 44, 44), None, (236, 236, 240)]   # plan S4: outer grey, inner blue, core gold, residences red; 5 the great banner of the main gate, silver
TIER_LEN = [16, 22, 27, 32, 16, 32]                                                     # S10: pennant length in sixteenths of a block, outer short, residences long


def banner_tex(sect, tier=None):
    """32 x 64 (the block model maps it by fraction, so any size works): a hanging cloth in the sect colours with the sect's seal on a disc,
    a pattern border, a swallow tail and gold tassels. Drawn on a 64 x 64 canvas and cropped, so the shapes share the unit helpers."""
    from . import sig
    from PIL import ImageChops
    r = SECT_RAMP[sect]; acc = SECT_ACCENT[sect]; S = 64
    trim = TIER_TRIM[tier] if tier is not None else None      # a tiered banner has its border and bands in the tier colour; the sect's cloth and seal stay
    gold = {'l': (255, 240, 170), 'm': (230, 180, 70), 'd': (180, 120, 44), 's': (100, 64, 28), 'r': (255, 252, 214)}
    cloth = mask(S, lambda u: u.poly([(0.25, 0.1), (0.75, 0.1), (0.75, 0.97), (0.5, 0.84), (0.25, 0.97)]))
    inner = mask(S, lambda u: u.poly([(0.29, 0.14), (0.71, 0.14), (0.71, 0.9), (0.5, 0.78), (0.29, 0.9)]))
    border = ImageChops.subtract(cloth, inner)
    im = bevel(cloth, {'l': mix(r['m'], r['l'], 0.35), 'm': r['m'], 'd': mix(r['m'], r['s'], 0.4), 's': r['s'], 'r': mix(r['m'], r['l'], 0.6)})
    im = over(im, flat(border, trim if trim else mix(acc, (255, 240, 190), 0.25)))
    # a darker field inside the border with a fine diamond pattern
    field = ImageChops.multiply(inner, mask(S, lambda u: u.rect(0.0, 0.14, 1.0, 0.9)))
    fl = flat(field, mix(r['m'], r['s'], 0.32)); px = fl.load()
    for y in range(S):
        for x in range(S):
            if px[x, y][3] and ((x + y) % 8 == 0 or (x - y) % 8 == 0) and 36 < y < 56: px[x, y] = mix(r['m'], r['s'], 0.12) + (255,)
    im = over(im, fl)
    # the seal: a gold ring round a disc, with the sect's glyph in it
    disc = mask(S, lambda u: u.ell(0.5, 0.34, 0.15)); ring = mask(S, lambda u: u.ring(0.5, 0.34, 0.185, 0.035))
    im = over(im, bevel(ring, gold), bevel(disc, {'l': r['l'], 'm': mix(r['l'], r['m'], 0.45), 'd': r['m'], 's': r['s'], 'r': (255, 255, 255)}))
    gm = mask(S, sig.GLYPH[sect], thr=100).crop((8, 8, 56, 56)).resize((22, 22), Image.BOX).point(lambda v: 255 if v > 100 else 0)
    gl = Image.new('L', (S, S), 0); gl.paste(gm, (S // 2 - 11, int(S * 0.34) - 11))
    im = over(im, outline(flat(gl, shade(r['s'], 0.55)), mix(r['l'], (255, 255, 255), 0.3)))
    # bands under the seal and a pair of stripes near the tail
    bands = mask(S, lambda u: (u.rect(0.36, 0.58, 0.64, 0.6), u.rect(0.38, 0.63, 0.62, 0.65), u.rect(0.4, 0.68, 0.6, 0.7)))
    im = over(im, flat(bands, trim if trim else mix(acc, (255, 240, 190), 0.3)))
    # the rod with its two finials, and tassels
    rod = mask(S, lambda u: (u.rect(0.2, 0.03, 0.8, 0.1), u.ell(0.2, 0.065, 0.04), u.ell(0.8, 0.065, 0.04)))
    tassel = mask(S, lambda u: (u.line([(0.27, 0.97), (0.27, 1.0)], 0.03), u.line([(0.73, 0.97), (0.73, 1.0)], 0.03), u.line([(0.5, 0.84), (0.5, 0.99)], 0.025)))
    im = over(im, flat(tassel, gold['m']), bevel(rod, {'l': (230, 190, 100), 'm': (170, 120, 50), 'd': (130, 90, 40), 's': (70, 44, 24), 'r': (255, 230, 150)}))
    im = outline(im, r['o'])
    return im.crop((16, 0, 48, 64))


def banner_icon(sect):
    b = banner_tex(sect)
    ic = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    ic.alpha_composite(b.resize((8, 16), Image.NEAREST), (4, 0))
    return ic


# ------------------------------------------------------------------ block textures
def noisy(base, var, seed, fn=None, size=16):
    rnd = random.Random(seed); im = Image.new('RGBA', (size, size)); px = im.load()
    for x in range(size):
        for y in range(size):
            k = rnd.randint(-var, var)
            c = tuple(max(0, min(255, base[i] + k)) for i in range(3)) + (255,)
            if fn: c = fn(x, y, c)
            px[x, y] = c
    return im


def block_textures(c):
    # a training dummy: wood post and a straw bundle
    wood = lambda x, y, col: (max(0, col[0] - 22), max(0, col[1] - 16), max(0, col[2] - 10), 255) if x % 5 == 0 else col
    c.save(noisy((126, 88, 52), 8, 301, wood), 'block/pressure_dummy_wood')
    straw = lambda x, y, col: (col[0] - 30, col[1] - 26, col[2] - 14, 255) if y % 4 == 3 else col
    c.save(noisy((214, 182, 96), 14, 302, straw), 'block/pressure_dummy_straw')
    # the trial pillar: granite with carved bands and a gold line
    def pillar(x, y, col):
        if y in (2, 3) or y in (12, 13): return (74, 72, 70, 255)
        if y == 7: return (200, 160, 70, 255)
        if x in (0, 15): return (86, 84, 84, 255)
        return col
    c.save(noisy((124, 122, 120), 10, 303, pillar), 'block/body_trial_pillar_side')
    def ptop(x, y, col):
        dx, dy = x - 7.5, y - 7.5; d = math.hypot(dx, dy)
        if 4.5 < d < 6: return (200, 160, 70, 255)
        if d < 2: return (232, 200, 110, 255)
        return col
    c.save(noisy((112, 110, 108), 8, 304, ptop), 'block/body_trial_pillar_top')
    # the treasure pedestal: white marble with a gold rim
    def marble(x, y, col):
        if (x * 3 + y * 5) % 17 == 0: return (200, 204, 214, 255)
        if y == 0 or y == 15: return (220, 184, 96, 255)
        return col
    c.save(noisy((236, 236, 240), 6, 305, marble), 'block/treasure_pedestal_side')
    def mtop(x, y, col):
        dx, dy = x - 7.5, y - 7.5; d = math.hypot(dx, dy)
        if 5 < d < 6.5: return (220, 184, 96, 255)
        return col
    c.save(noisy((228, 228, 236), 6, 306, mtop), 'block/treasure_pedestal_top')
    # the auction block: a drum with iron hoops and a red cloth with a gold fringe
    def drum(x, y, col):
        if y in (3, 12): return (60, 56, 60, 255)
        if x % 4 == 0: return (col[0] - 18, col[1] - 14, col[2] - 10, 255)
        return col
    c.save(noisy((140, 98, 58), 8, 307, drum), 'block/auction_drum')
    def cloth(x, y, col):
        if y == 15: return (232, 190, 80, 255) if x % 2 == 0 else (190, 140, 50, 255)
        return col
    c.save(noisy((170, 34, 36), 8, 308, cloth), 'block/auction_cloth')
    def clothtop(x, y, col):
        dx, dy = x - 7.5, y - 7.5
        if abs(dx) + abs(dy) < 3.5 and abs(abs(dx) - abs(dy)) < 1.6: return (232, 190, 80, 255)
        return col
    c.save(noisy((176, 36, 38), 8, 309, clothtop), 'block/auction_cloth_top')


def el(f, t, tex, uv=None):
    faces = {}
    for face in ('north', 'south', 'east', 'west', 'up', 'down'):
        faces[face] = {"texture": "#" + (tex if isinstance(tex, str) else tex[face])}
    return {"from": f, "to": t, "faces": faces}


def block_models(c):
    side3 = {"north": "side", "south": "side", "east": "side", "west": "side", "up": "top", "down": "bottom"}
    M = lambda tex, els: {"parent": "minecraft:block/block", "textures": {k: "myriadthunder:block/" + v for k, v in tex.items()}, "elements": els}
    c.w('models/block/pressure_dummy.json', M({"wood": "pressure_dummy_wood", "straw": "pressure_dummy_straw", "particle": "pressure_dummy_wood"}, [
        el([5, 0, 5], [11, 3, 11], "wood"), el([7, 3, 7], [9, 14, 9], "wood"), el([1, 8, 7], [15, 10, 9], "wood"),
        el([4, 6, 4], [12, 13, 12], "straw"), el([5, 13, 5], [11, 16, 11], "straw")]))
    c.w('models/block/body_trial_pillar.json', M({"side": "body_trial_pillar_side", "top": "body_trial_pillar_top", "bottom": "body_trial_pillar_top", "particle": "body_trial_pillar_side"}, [
        el([1, 0, 1], [15, 16, 15], side3)]))
    c.w('models/block/treasure_pedestal.json', M({"side": "treasure_pedestal_side", "top": "treasure_pedestal_top", "bottom": "treasure_pedestal_top", "particle": "treasure_pedestal_side"}, [
        el([1, 0, 1], [15, 3, 15], side3), el([4, 3, 4], [12, 10, 12], "side"), el([2, 10, 2], [14, 13, 14], side3)]))
    c.w('models/block/auction_block.json', M({"drum": "auction_drum", "cloth": "auction_cloth", "clothtop": "auction_cloth_top", "particle": "auction_drum"}, [
        el([2, 0, 2], [14, 10, 14], "drum"), el([1, 10, 1], [15, 13, 15], {"north": "cloth", "south": "cloth", "east": "cloth", "west": "cloth", "up": "clothtop", "down": "drum"})]))
    for b in ('pressure_dummy', 'body_trial_pillar', 'treasure_pedestal', 'auction_block'):
        c.w(f'blockstates/{b}.json', {"variants": {"": {"model": "myriadthunder:block/" + b}}})
        item_def(c, b, {"type": "minecraft:model", "model": "myriadthunder:block/" + b})
    # banners: a quad two blocks tall (the block holds the top half, the cloth hangs below it), model range is -16 to 32
    for s in SECTS:
        n = 'sect_banner_' + s
        c.save(banner_tex(s), 'block/' + n); c.save(banner_icon(s), 'item/' + n)
        c.w(f'models/block/{n}.json', {"parent": "minecraft:block/block", "textures": {"tex": "myriadthunder:block/" + n, "particle": "myriadthunder:block/" + n},
            "elements": [{"from": [0, -16, 15.4], "to": [16, 16, 16], "faces": {
                "north": {"texture": "#tex", "uv": [0, 0, 16, 16]},
                "south": {"texture": "#tex", "uv": [16, 0, 0, 16]}}}]})
        # tier 0 to 3: border and bands in the tier colour and a pennant that gets longer with the court (same shape, scaled); tier 4 is the plain banner of 2.4.7
        for t in (0, 1, 2, 3, 5):
            c.save(banner_tex(s, t), f'block/{n}_{t}')
            L = TIER_LEN[t]; hw = L / 4.0
            c.w(f'models/block/{n}_{t}.json', {"parent": "minecraft:block/block", "textures": {"tex": f"myriadthunder:block/{n}_{t}", "particle": f"myriadthunder:block/{n}_{t}"},
                "elements": [{"from": [8 - hw, 16 - L, 15.4], "to": [8 + hw, 16, 16], "faces": {
                    "north": {"texture": "#tex", "uv": [0, 0, 16, 16]},
                    "south": {"texture": "#tex", "uv": [16, 0, 0, 16]}}}]})
        ys = {"north": 0, "east": 90, "south": 180, "west": 270}
        mod = lambda t: n if t == 4 else f'{n}_{t}'
        c.w(f'blockstates/{n}.json', {"variants": {f"facing={d},tier={t}": {"model": "myriadthunder:block/" + mod(t), "y": y} for d, y in ys.items() for t in range(6)}})
        c.w(f'models/item/{n}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": "myriadthunder:item/" + n}})
        item_def(c, n, model_node(n))


def block_loot(c, name):
    c.wd(f'loot_table/blocks/{name}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "myriadthunder:" + name}],
        "condition": {"type": "minecraft:survives_explosion"}}], "random_sequence": "myriadthunder:blocks/" + name})


# ------------------------------------------------------------------ chest loot: data only, the Opus thread decides when a chest is rolled
RARITY_NAME = ['common', 'uncommon', 'rare', 'epic', 'epic']


def scroll_entry(item, grade, weight):
    return {"type": "minecraft:item", "name": "myriadthunder:" + item, "weight": weight, "modifier": [
        {"type": "minecraft:set_components", "components": {"myriadthunder:grade": grade, "minecraft:rarity": RARITY_NAME[grade]}}]}


def loot_tables(c):
    def table(name, pools):
        c.wd(f'loot_table/chests/{name}.json', {"type": "minecraft:chest", "pools": pools, "random_sequence": "myriadthunder:chests/" + name})
    table('jade_slip_den', [{"rolls": 1, "entries": [scroll_entry('ability_scroll', g, w) for g, w in enumerate((50, 30, 14, 5, 1))]}])
    table('sealed_cave_abode', [
        {"rolls": 1, "entries": [scroll_entry('method_scroll', g, w) for g, w in ((1, 35), (2, 40), (3, 20), (4, 5))]},
        {"rolls": {"type": "minecraft:uniform", "min": 0, "max": 2}, "entries": [{"type": "minecraft:item", "name": "myriadthunder:method_fragment", "modifier": [
            {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}}]}]}])
    table('inheritance_trial', [{"rolls": 1, "entries": [scroll_entry('method_scroll', g, w) for g, w in ((2, 20), (3, 50), (4, 30))]},
                                {"rolls": 1, "entries": [scroll_entry('ability_scroll', g, w) for g, w in ((2, 40), (3, 45), (4, 15))]}])
    table('dying_elder', [{"rolls": 1, "entries": [scroll_entry('method_scroll', g, w) for g, w in ((1, 25), (2, 45), (3, 25), (4, 5))]}])


def write_all(c):
    n = 0
    for g in range(5):
        c.save(scroll_tex(g), f'item/ability_scroll_{g}'); model(c, f'ability_scroll_{g}', [f'ability_scroll_{g}'])
        c.save(method_scroll_tex(g), f'item/method_scroll_{g}'); model(c, f'method_scroll_{g}', [f'method_scroll_{g}'])
        c.save(talisman_tex(g), f'item/sect_talisman_{g}'); model(c, f'sect_talisman_{g}', [f'sect_talisman_{g}'])
        n += 3
    item_def(c, 'ability_scroll', by_grade('ability_scroll')); item_def(c, 'method_scroll', by_grade('method_scroll')); item_def(c, 'sect_talisman', by_grade('sect_talisman'))
    c.save(fragment_tex(), 'item/method_fragment'); model(c, 'method_fragment', ['method_fragment']); item_def(c, 'method_fragment', model_node('method_fragment'))
    # blood essence, bloodline awakening and body tempering pills: 32 px pictures, written by items32.install
    for s in SECTS:
        c.save(treasure_tex(s), f'item/sect_treasure_{s}'); model(c, f'sect_treasure_{s}', [f'sect_treasure_{s}']); item_def(c, f'sect_treasure_{s}', model_node(f'sect_treasure_{s}')); n += 1
    block_textures(c); block_models(c)
    for b in ['pressure_dummy', 'body_trial_pillar', 'treasure_pedestal', 'auction_block'] + ['sect_banner_' + s for s in SECTS]: block_loot(c, b)
    loot_tables(c)
    return n
