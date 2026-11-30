"""Festival decor (2.4.12, feature 7): a red paper lantern that hangs from the block above, and a red and gold hanging banner.

Both are plain decorative blocks, placed by the sect-life engine on the `festival` posts of a sect on a festival day and taken down after.
The lantern is lit (light 13). The banner is a WallBannerBlock (FACING and TIER, the tier is ignored) so it hangs like the sect banners.
"""
from PIL import Image, ImageChops, ImageDraw, ImageFont
from .ids import *
from .pix import *
from .items import item_def, model_node, block_loot

RED = {'l': (255, 150, 120), 'm': (214, 52, 38), 'd': (158, 28, 24), 's': (92, 16, 16), 'r': (255, 214, 196)}
GOLD = {'l': (255, 240, 170), 'm': (230, 180, 70), 'd': (180, 120, 44), 's': (100, 64, 28), 'r': (255, 252, 214)}


def lantern_tex():
    """16 x 16, one texture for every face of the model: gold cap rows at the top and bottom, red paper between, a gold rib down the middle."""
    im = Image.new('RGBA', (16, 16), RED['m'] + (255,))
    px = im.load()
    for y in range(16):
        for x in range(16):
            c = RED['m']
            if (x + y) % 5 == 0: c = RED['d']                       # the weave of the paper
            if x in (0, 15): c = RED['s']
            if x in (7, 8): c = GOLD['m'] if x == 7 else GOLD['d']  # a rib down the middle
            if y in (0, 1, 14, 15): c = GOLD['m'] if y in (0, 14) else GOLD['d']      # caps
            if 5 <= y <= 10 and 4 <= x <= 11 and (x in (4, 11) or y in (5, 10)): c = GOLD['l']    # a small gold frame
            px[x, y] = c + (255,)
    return im


def lantern_icon():
    ic = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); p = d.load()
    for y in range(3, 14):
        for x in range(3, 13):
            if (x in (3, 12)) and y in (3, 13): continue
            c = RED['m']
            if x < 5: c = RED['d']
            elif x in (7, 8): c = GOLD['m']
            elif y in (3, 4, 12, 13): c = GOLD['m']
            p[x, y] = c + (255,)
    for y in (1, 2): p[7, y] = GOLD['d'] + (255,); p[8, y] = GOLD['d'] + (255,)
    for y in (14, 15): p[7, y] = RED['l'] + (255,); p[8, y] = RED['m'] + (255,)
    return outline(d, (60, 14, 10))


def banner_tex():
    """32 x 64: red cloth with a gold border, a gold lantern in the middle, a swallow tail and gold tassels."""
    S = 64
    cloth = mask(S, lambda u: u.poly([(0.25, 0.1), (0.75, 0.1), (0.75, 0.97), (0.5, 0.84), (0.25, 0.97)]))
    inner = mask(S, lambda u: u.poly([(0.29, 0.14), (0.71, 0.14), (0.71, 0.9), (0.5, 0.78), (0.29, 0.9)]))
    border = ImageChops.subtract(cloth, inner)
    im = bevel(cloth, RED)
    im = over(im, flat(border, GOLD['m']))
    field = flat(inner, mix(RED['m'], RED['s'], 0.3)); fp = field.load()
    for y in range(S):
        for x in range(S):
            if fp[x, y][3] and ((x + y) % 8 == 0 or (x - y) % 8 == 0) and 12 < y < 56: fp[x, y] = mix(RED['m'], RED['s'], 0.1) + (255,)
    im = over(im, field)
    # the lantern: a cord, a gold cap, a red body with a gold rib, a gold cap and a tassel
    cord = mask(S, lambda u: u.line([(0.5, 0.2), (0.5, 0.27)], 0.025))
    cap = mask(S, lambda u: (u.rrect(0.4, 0.27, 0.6, 0.31, 0.01), u.rrect(0.4, 0.5, 0.6, 0.54, 0.01)))
    body = mask(S, lambda u: u.ell(0.5, 0.405, 0.115))
    rib = mask(S, lambda u: u.rect(0.495, 0.3, 0.505, 0.51))
    tail = mask(S, lambda u: (u.line([(0.5, 0.54), (0.5, 0.64)], 0.025), u.line([(0.46, 0.64), (0.54, 0.64)], 0.02)))
    im = over(im, flat(cord, GOLD['d']), bevel(body, {'l': (255, 190, 150), 'm': (232, 70, 50), 'd': (170, 34, 26), 's': (100, 18, 16), 'r': (255, 226, 210)}),
              flat(rib, GOLD['m']), bevel(cap, GOLD), flat(tail, GOLD['m']))
    # the rod with its finials, and tassels at the tail
    rod = mask(S, lambda u: (u.rect(0.2, 0.03, 0.8, 0.1), u.ell(0.2, 0.065, 0.04), u.ell(0.8, 0.065, 0.04)))
    tassel = mask(S, lambda u: (u.line([(0.27, 0.97), (0.27, 1.0)], 0.03), u.line([(0.73, 0.97), (0.73, 1.0)], 0.03), u.line([(0.5, 0.84), (0.5, 0.99)], 0.025)))
    im = over(im, flat(tassel, GOLD['m']), bevel(rod, {'l': (230, 190, 100), 'm': (170, 120, 50), 'd': (130, 90, 40), 's': (70, 44, 24), 'r': (255, 230, 150)}))
    im = outline(im, (60, 14, 10))
    return im.crop((16, 0, 48, 64))


def banner_icon():
    b = banner_tex()
    ic = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    ic.alpha_composite(b.resize((8, 16), Image.NEAREST), (4, 0))
    return ic


WARRED = {'l': (200, 70, 60), 'm': (140, 24, 28), 'd': (96, 16, 20), 's': (52, 8, 12), 'r': (226, 120, 104)}
WARTRIM = {'l': (96, 96, 108), 'm': (54, 54, 64), 'd': (30, 30, 38), 's': (14, 14, 20), 'r': (150, 150, 164)}
WHITE = {'l': (255, 255, 255), 'm': (240, 242, 246), 'd': (200, 208, 222), 's': (130, 140, 160), 'r': (255, 255, 255)}
PALEBLUE = {'l': (190, 220, 250), 'm': (130, 176, 224), 'd': (84, 130, 188), 's': (44, 76, 120), 'r': (226, 240, 255)}
FONT = '/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc'


def glyph_mask(ch, size=26):
    """The character drawn by the system's CJK font and cut to a hard black and white mask (the font is only used at build time)."""
    f = ImageFont.truetype(FONT, size)
    big = Image.new('L', (64, 64), 0)
    d = ImageDraw.Draw(big)
    bb = d.textbbox((0, 0), ch, font=f)
    d.text(((64 - (bb[2] - bb[0])) // 2 - bb[0], 17 - bb[1] + (34 - (bb[3] - bb[1])) // 2), ch, font=f, fill=255)
    return big.point(lambda v: 255 if v > 120 else 0)


def banner_glyph_tex(cloth, trim, ch, ink):
    """32 x 64, like banner_tex: cloth with a border, one big character in the middle, a swallow tail and tassels."""
    S = 64
    body = mask(S, lambda u: u.poly([(0.25, 0.1), (0.75, 0.1), (0.75, 0.97), (0.5, 0.84), (0.25, 0.97)]))
    inner = mask(S, lambda u: u.poly([(0.29, 0.14), (0.71, 0.14), (0.71, 0.9), (0.5, 0.78), (0.29, 0.9)]))
    border = ImageChops.subtract(body, inner)
    im = bevel(body, cloth)
    im = over(im, bevel(border, trim))
    g = glyph_mask(ch)
    im = over(im, flat(ImageChops.multiply(g, inner), ink))
    rod = mask(S, lambda u: (u.rect(0.2, 0.03, 0.8, 0.1), u.ell(0.2, 0.065, 0.04), u.ell(0.8, 0.065, 0.04)))
    tassel = mask(S, lambda u: (u.line([(0.27, 0.97), (0.27, 1.0)], 0.03), u.line([(0.73, 0.97), (0.73, 1.0)], 0.03), u.line([(0.5, 0.84), (0.5, 0.99)], 0.025)))
    im = over(im, flat(tassel, trim['m']), bevel(rod, {'l': (230, 190, 100), 'm': (170, 120, 50), 'd': (130, 90, 40), 's': (70, 44, 24), 'r': (255, 230, 150)}))
    im = outline(im, (cloth['s'][0] // 2, cloth['s'][1] // 2, cloth['s'][2] // 2))
    return im.crop((16, 0, 48, 64))


def banner_blocks(c, name, tex):
    icon = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); icon.alpha_composite(tex.resize((8, 16), Image.NEAREST), (4, 0))
    c.save(tex, f'block/{name}'); c.save(icon, f'item/{name}')
    c.w(f'models/block/{name}.json', {"parent": "minecraft:block/block", "textures": {"tex": f"myriadthunder:block/{name}", "particle": f"myriadthunder:block/{name}"},
        "elements": [{"from": [0, -16, 15.4], "to": [16, 16, 16], "faces": {"north": {"texture": "#tex", "uv": [0, 0, 16, 16]}, "south": {"texture": "#tex", "uv": [16, 0, 0, 16]}}}]})
    ys = {"north": 0, "east": 90, "south": 180, "west": 270}
    c.w(f'blockstates/{name}.json', {"variants": {f"facing={d},tier={t}": {"model": f"myriadthunder:block/{name}", "y": y} for d, y in ys.items() for t in range(6)}})
    c.w(f'models/item/{name}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"myriadthunder:item/{name}"}})
    item_def(c, name, model_node(name))
    block_loot(c, name)


def write_all(c):
    c.save(lantern_tex(), 'block/festival_lantern'); c.save(lantern_icon(), 'item/festival_lantern')
    c.save(banner_tex(), 'block/festival_banner'); c.save(banner_icon(), 'item/festival_banner')
    tx = {"tex": "myriadthunder:block/festival_lantern", "particle": "myriadthunder:block/festival_lantern"}
    face = lambda: {d: {"texture": "#tex", "uv": [0, 0, 16, 16]} for d in ("north", "south", "east", "west", "up", "down")}
    c.w('models/block/festival_lantern.json', {"parent": "minecraft:block/block", "textures": tx, "elements": [
        {"from": [7, 12, 7], "to": [9, 16, 9], "faces": face()},                       # the cord to the block above
        {"from": [4, 10, 4], "to": [12, 12, 12], "faces": face()},                     # the top cap
        {"from": [3, 2, 3], "to": [13, 10, 13], "faces": face()},                      # the body
        {"from": [4, 0, 4], "to": [12, 2, 12], "faces": face()}]})                     # the bottom cap and tassel
    c.w('blockstates/festival_lantern.json', {"variants": {"": {"model": "myriadthunder:block/festival_lantern"}}})
    c.w('models/item/festival_lantern.json', {"parent": "minecraft:item/generated", "textures": {"layer0": "myriadthunder:item/festival_lantern"}})
    item_def(c, 'festival_lantern', model_node('festival_lantern'))
    # the banner hangs like a sect banner: a quad two blocks tall (the block holds the top half), the same model for every tier
    c.w('models/block/festival_banner.json', {"parent": "minecraft:block/block", "textures": {"tex": "myriadthunder:block/festival_banner", "particle": "myriadthunder:block/festival_banner"},
        "elements": [{"from": [0, -16, 15.4], "to": [16, 16, 16], "faces": {"north": {"texture": "#tex", "uv": [0, 0, 16, 16]}, "south": {"texture": "#tex", "uv": [16, 0, 0, 16]}}}]})
    ys = {"north": 0, "east": 90, "south": 180, "west": 270}
    c.w('blockstates/festival_banner.json', {"variants": {f"facing={d},tier={t}": {"model": "myriadthunder:block/festival_banner", "y": y} for d, y in ys.items() for t in range(6)}})
    c.w('models/item/festival_banner.json', {"parent": "minecraft:item/generated", "textures": {"layer0": "myriadthunder:item/festival_banner"}})
    item_def(c, 'festival_banner', model_node('festival_banner'))
    block_loot(c, 'festival_lantern'); block_loot(c, 'festival_banner')
    # war and truce (2.4.14): the same banner, in dark red with a black 戰 and in white with a pale blue 和
    banner_blocks(c, 'war_banner', banner_glyph_tex(WARRED, WARTRIM, '戰', (22, 8, 10)))
    banner_blocks(c, 'truce_banner', banner_glyph_tex(WHITE, PALEBLUE, '和', (84, 130, 188)))
    return 6
