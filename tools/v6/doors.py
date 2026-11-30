"""Large doors (2.4.28, art and data only): tall 1 x 3 and grand 2 x 4 leaves in four sect styles, colossal 5 x 7 gate leaves in three.


One leaf picture per door (W*16 by H*16 px) is sliced per part: every part model points at the same texture with its own uv window.

Geometry (facing north, hinge left, as a vanilla door): closed, the 3 px panel stands at the back of the block (z 13 to 16) and the leaf runs along +x from the
hinge at the west edge; open, the leaf is swung 90 degrees about the hinge: the panel stands at the west edge (x 0 to 3) and px runs out along -z (the facing).
Hinge right mirrors x. The blockstate turns the models by facing (y 0, 90, 180, 270).

Blocks:  tall_door_<style>, grand_door_<style> (dark_oak, spruce, cherry, red_lacquer), colossal_gate_<style> (red_lacquer, bronze, stone)
Data:    textures (the leaf pictures), part models (closed and open, both hinges), blockstates, item definitions and icons, loot (the bottom part at the hinge drops the leaf; colossal drops nothing), recipes, axe tag
"""
import random
from PIL import Image, ImageDraw
from .ids import *
from .pix import *
from .items import item_def
from .people import C
from .materials import shaped, shapeless

STYLES = ['dark_oak', 'spruce', 'cherry', 'red_lacquer']
GATES = ['red_lacquer', 'bronze', 'stone']
KINDS = {'tall': (1, 3, STYLES), 'grand': (2, 4, STYLES), 'colossal': (5, 7, GATES)}   # kind -> (W, H, styles)
FACINGS = {'north': 0, 'east': 90, 'south': 180, 'west': 270}


def names():
    """Every door block id, with its kind and style."""
    out = []
    for kind, (w, h, styles) in KINDS.items():
        for st in styles: out.append((f'{kind}_door_{st}' if kind != 'colossal' else f'colossal_gate_{st}', kind, st))
    return out


def rnd(*k): return random.Random(repr(k))


# ------------------------------------------------------------------ leaf pictures
class Pic:
    def __init__(self, w, h, base, seed):
        self.w, self.h = w, h
        self.im = Image.new('RGBA', (w, h), base + (255,)); self.px = self.im.load(); self.r = rnd('door', seed)

    def put(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h: self.px[x, y] = C(c)

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1): self.put(x, y, c)

    def boards(self, base, bw, vertical=True, grain=0.12, gap=0.62, warp=0.0):
        """Fill with boards bw px wide: each its own shade, grain flecks, a dark gap between."""
        n = (self.w if vertical else self.h)
        for i in range(0, n, bw):
            k = 0.92 + 0.16 * self.r.random()
            for j in range(i, min(i + bw, n)):
                edge = (j == i)
                for t in range(self.h if vertical else self.w):
                    x, y = (j, t) if vertical else (t, j)
                    c = shade(base, k * (gap if edge else (1 + grain * (self.r.random() - 0.5) * 2)))
                    if not edge and self.r.random() < 0.05: c = shade(c, 0.82)
                    self.put(x, y, c)

    def strap(self, y0, y1, c, rivets=True, cap=True):
        for y in range(y0, y1):
            for x in range(self.w):
                k = 1.15 if y == y0 else (0.72 if y == y1 - 1 else 1.0)
                self.put(x, y, shade(c, k * (0.94 + 0.12 * self.r.random())))
        if rivets:
            for x in range(2, self.w - 1, 6): self.put(x, (y0 + y1) // 2, shade(c, 1.4))

    def stud(self, x, y, c, size=2):
        for dy in range(size):
            for dx in range(size): self.put(x + dx, y + dy, shade(c, 1.35 if (dx, dy) == (0, 0) else (0.7 if dx == size - 1 and dy == size - 1 else 1.0)))

    def ring(self, cx, cy, r, c):
        """A ring pull: a dark round plate, a bright ring on it and a boss in the middle."""
        for y in range(cy - r - 3, cy + r + 4):
            for x in range(cx - r - 3, cx + r + 4):
                d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
                if d <= r + 2.5: self.put(x, y, shade(c, 0.32))
                if r - 1.2 <= d <= r + 0.6: self.put(x, y, shade(c, 1.25 if (x + y) % 3 else 0.9))
        self.put(cx, cy, shade(c, 1.5)); self.put(cx + 1, cy, c)

    def frame(self, c, t=1):
        """A darker frame round the whole leaf: its edge strips are the leaf's sides."""
        for i in range(t):
            for x in range(self.w): self.put(x, i, shade(c, 0.6)); self.put(x, self.h - 1 - i, shade(c, 0.55))
            for y in range(self.h): self.put(i, y, shade(c, 0.6)); self.put(self.w - 1 - i, y, shade(c, 0.55))


def hinge_straps(p, c, ys):
    """Iron or bronze straps on the hinge side: a long bar with a round end, at the heights given."""
    for y in ys:
        for x in range(0, min(p.w, 10) if p.w < 24 else 18):
            p.put(x, y, shade(c, 1.1)); p.put(x, y + 1, shade(c, 0.85)); p.put(x, y + 2, shade(c, 0.65))
        p.put(1, y, shade(c, 1.5)); p.put(1, y + 1, shade(c, 1.3))


def tall_pic(style, W=1, H=3, seed='t'):
    w, h = W * 16, H * 16
    if style == 'dark_oak':
        p = Pic(w, h, (60, 40, 26), (seed, style)); p.boards((66, 44, 28), 4)
        for y in (6, h - 12): p.strap(y, y + 3, (74, 76, 84))
        p.ring(w - 4, h // 2 + 2, 2, (150, 152, 160)); p.frame((66, 44, 28), 1)
    elif style == 'spruce':
        p = Pic(w, h, (120, 88, 52), (seed, style)); p.boards((128, 94, 56), 5, grain=0.18)
        for y in (5, h - 11):
            for x in range(w):
                for dy in range(2): p.put(x, y + dy, shade((196, 170, 112), (1.1 if (x + dy) % 3 == 0 else 0.78)))
        p.ring(w - 4, h // 2 + 2, 2, (110, 100, 90)); p.frame((120, 88, 52), 1)
    elif style == 'cherry':
        p = Pic(w, h, (214, 160, 160), (seed, style)); p.boards((222, 172, 170), 8, grain=0.07, gap=0.78)
        # a lattice of diamonds over the top third
        for y in range(2, 16):
            for x in range(2, w - 2):
                if (x + y) % 4 == 0 or (x - y) % 4 == 0: p.put(x, y, (120, 66, 70))
                else: p.put(x, y, (196, 142, 146))
        p.rect(0, 16, w, 18, (130, 70, 74))
        p.ring(w - 4, h // 2 + 6, 2, (190, 150, 70)); p.frame((222, 172, 170), 1)
    else:   # red lacquer
        p = Pic(w, h, (170, 34, 28), (seed, style)); p.boards((176, 38, 32), 8, grain=0.06, gap=0.7)
        for y in range(4, h - 3, 7):
            for x in range(3, w - 2, 7): p.stud(x, y, (226, 184, 72))
        p.ring(w - 4, h // 2 + 2, 2, (196, 144, 70)); p.frame((176, 38, 32), 1)
    return p.im


def grand_pic(style):
    """A grand leaf is 2 wide by 4 high: the tall pattern scaled by repetition, with heavier fittings."""
    w, h = 32, 64
    if style == 'dark_oak':
        p = Pic(w, h, (60, 40, 26), ('g', style)); p.boards((66, 44, 28), 4)
        for y in (8, 26, 44, 56): p.strap(y, y + 3, (74, 76, 84))
        p.ring(w - 6, h // 2 + 2, 3, (150, 152, 160)); p.frame((66, 44, 28), 1)
    elif style == 'spruce':
        p = Pic(w, h, (120, 88, 52), ('g', style)); p.boards((128, 94, 56), 5, grain=0.18)
        for y in (6, 22, 42, 58):
            for x in range(w):
                for dy in range(2): p.put(x, y + dy, shade((196, 170, 112), (1.1 if (x + dy) % 3 == 0 else 0.78)))
        p.ring(w - 6, h // 2 + 2, 3, (110, 100, 90)); p.frame((120, 88, 52), 1)
    elif style == 'cherry':
        p = Pic(w, h, (214, 160, 160), ('g', style)); p.boards((222, 172, 170), 8, grain=0.07, gap=0.78)
        for y in range(2, 22):
            for x in range(2, w - 2):
                if (x + y) % 5 == 0 or (x - y) % 5 == 0: p.put(x, y, (120, 66, 70))
                else: p.put(x, y, (196, 142, 146))
        p.rect(0, 22, w, 25, (130, 70, 74))
        for y in (32, 50): p.rect(4, y, w - 4, y + 1, (150, 90, 90))
        p.ring(w - 6, h // 2 + 8, 3, (190, 150, 70)); p.frame((222, 172, 170), 1)
    else:
        p = Pic(w, h, (170, 34, 28), ('g', style)); p.boards((176, 38, 32), 8, grain=0.06, gap=0.7)
        for y in range(5, h - 3, 8):
            for x in range(4, w - 2, 8): p.stud(x, y, (226, 184, 72))
        p.ring(w - 6, h // 2 + 2, 3, (196, 144, 70)); p.frame((176, 38, 32), 1)
    return p.im


def colossal_pic(style):
    w, h = 80, 112
    if style == 'red_lacquer':
        p = Pic(w, h, (170, 34, 28), ('c', style)); p.boards((176, 38, 32), 8, grain=0.06, gap=0.7)
        gold = (226, 184, 72)
        for y in range(8, h - 6, 10):
            for x in range(8, w - 4, 10): p.stud(x, y, gold, 3)
        for y in (30, 84): p.rect(0, y, w, y + 3, (120, 24, 20))
        p.ring(w - 12, h // 2, 6, (196, 144, 70)); p.frame((176, 38, 32), 2)
    elif style == 'bronze':
        p = Pic(w, h, (60, 110, 88), ('c', style))
        for y in range(h):
            for x in range(w):
                k = 0.85 + 0.3 * p.r.random()
                c = shade((70, 124, 98), k)
                if p.r.random() < 0.08: c = (150, 108, 56)
                p.put(x, y, c)
        # cast relief: nested panels and a ring of cloud scrolls in each
        for (x0, y0, x1, y1) in ((6, 8, w - 6, 50), (6, 58, w - 6, h - 8)):
            for i in range(3):
                for x in range(x0 + i * 3, x1 - i * 3):
                    p.put(x, y0 + i * 3, shade((140, 190, 160), 1.0 - i * 0.12)); p.put(x, y1 - 1 - i * 3, shade((30, 62, 50), 1.0 + i * 0.1))
                for y in range(y0 + i * 3, y1 - i * 3):
                    p.put(x0 + i * 3, y, shade((140, 190, 160), 1.0 - i * 0.12)); p.put(x1 - 1 - i * 3, y, shade((30, 62, 50), 1.0 + i * 0.1))
            cx, cy = (x0 + x1) // 2, (y0 + y1) // 2
            import math
            for a in range(0, 360, 10):
                p.put(int(cx + 12 * math.cos(math.radians(a))), int(cy + 12 * math.sin(math.radians(a))), (176, 128, 64))
                p.put(int(cx + 7 * math.cos(math.radians(a + 5))), int(cy + 7 * math.sin(math.radians(a + 5))), (120, 176, 140))
        p.ring(w - 12, h // 2, 6, (186, 132, 66)); p.frame((70, 124, 98), 2)
    else:   # stone
        p = Pic(w, h, (110, 112, 118), ('c', style))
        for y in range(h):
            for x in range(w):
                p.put(x, y, shade((114, 116, 122), 0.88 + 0.24 * p.r.random()))
        for y in range(0, h, 28):
            p.rect(0, y, w, y + 1, (70, 72, 78))
        for x in range(0, w, 40):
            p.rect(x, 0, x + 1, h, (70, 72, 78))
        # carved bands and runes
        for y in (14, 98): p.rect(4, y, w - 4, y + 2, (84, 86, 94))
        r = rnd('runes')
        for i in range(8):
            x, y = 10 + i * 8, 48 + (i % 2) * 6
            for dy in range(r.randrange(6, 12)):
                p.put(x, y + dy, (58, 60, 68)); p.put(x + 1, y + dy, (146, 148, 156))
            p.rect(x - 2, y, x + 3, y + 2, (58, 60, 68)); p.rect(x - 1, y + 4, x + 3, y + 5, (58, 60, 68))
        p.ring(w - 12, h // 2, 5, (74, 76, 84)); p.frame((110, 112, 118), 2)
    return p.im


def leaf_pic(kind, style):
    if kind == 'tall': return tall_pic(style)
    if kind == 'grand': return grand_pic(style)
    return colossal_pic(style)


# ------------------------------------------------------------------ models
def box(f, t, faces):
    return {"from": f, "to": t, "faces": faces}


def part_model(tex, W, H, px, py, hinge, open_):
    """The model of part (px, py) of a leaf W x H for facing north: see the header for the geometry."""
    u0, u1 = px * 16 / W, (px + 1) * 16 / W              # picture columns of the part
    v0, v1 = (H - 1 - py) * 16 / H, (H - py) * 16 / H    # picture rows (top row first)
    left = hinge == 'left'
    t = "#leaf"
    uf = [u0, v0, u1, v1]; ub = [u1, v0, u0, v1]          # front and back as seen by their viewers: the back is the mirror, as through a pane
    if not left: uf, ub = ub, uf
    edge = lambda uu: {"texture": t, "uv": [uu[0], uu[1], uu[2], uu[3]]}
    # the thin faces show the picture's borders, a 3 px strip
    s = 3 / (W * 16) * 16
    top = {"texture": t, "uv": [u0, 0, u1, s]}; bottom = {"texture": t, "uv": [u0, 16 - s, u1, 16]}
    if not open_:
        # closed: the panel z 13..16 across x; front face south (viewer south), back face north
        faces = {"south": edge(uf), "north": edge(ub),
                 "east": {"texture": t, "uv": [0, v0, s, v1]}, "west": {"texture": t, "uv": [0, v0, s, v1]},
                 "up": top, "down": bottom}
        el = box([0, 0, 13], [16, 16, 16], faces)
    else:
        # open (hinge left): the panel x 0..3 along z; the front face is the east one, the back the west; px runs out to the north
        if left:
            faces = {"east": edge(uf), "west": edge(ub),
                     "south": {"texture": t, "uv": [0, v0, s, v1]}, "north": {"texture": t, "uv": [0, v0, s, v1]}, "up": top, "down": bottom}
            el = box([0, 0, 0], [3, 16, 16], faces)
        else:
            faces = {"west": edge(uf), "east": edge(ub),
                     "south": {"texture": t, "uv": [0, v0, s, v1]}, "north": {"texture": t, "uv": [0, v0, s, v1]}, "up": top, "down": bottom}
            el = box([13, 0, 0], [16, 16, 16], faces)
    return {"parent": "minecraft:block/block", "textures": {"leaf": f"myriadthunder:block/{tex}", "particle": f"myriadthunder:block/{tex}"}, "elements": [el]}


def icon(im, W, H):
    """A 16 px icon of the whole leaf: the picture shrunk and set on a transparent square."""
    iw, ih = max(1, int(round(W * 16 * 14 / max(W * 16, H * 16)))), max(1, int(round(H * 16 * 14 / max(W * 16, H * 16))))
    small = im.resize((iw, ih), Image.BOX)
    out = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    ox, oy = (16 - iw) // 2, (16 - ih) // 2
    out.paste(small, (ox, oy))
    return outline(out, (24, 18, 16))


# ------------------------------------------------------------------ data
def write_all(c):
    n = 0
    for bid, kind, style in names():
        W, H, _ = KINDS[kind]
        im = leaf_pic(kind, style)
        assert im.size == (W * 16, H * 16), (bid, im.size)
        c.save(im, f'block/{bid}')
        c.save(icon(im, W, H), f'item/{bid}')
        c.w(f'models/item/{bid}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"myriadthunder:item/{bid}"}})
        item_def(c, bid, {"type": "minecraft:model", "model": f"myriadthunder:item/{bid}"})
        variants = {}
        for hinge in ('left', 'right'):
            for op in (False, True):
                for px in range(W):
                    for py in range(H):
                        name = f'door/{bid}/{hinge}_{"open" if op else "closed"}_{px}_{py}'
                        c.w(f'models/block/{name}.json', part_model(bid, W, H, px, py, hinge, op))
                        for f, y in FACINGS.items():
                            key = f'facing={f},hinge={hinge},open={"true" if op else "false"}' + (f',px={px}' if W > 1 else '') + f',py={py}'   # a tall door has no px: a property needs at least two values
                            variants[key] = {"model": f"myriadthunder:block/{name}", **({"y": y} if y else {})}
        c.w(f'blockstates/{bid}.json', {"variants": variants})
        if kind != 'colossal':
            c.wd(f'loot_table/blocks/{bid}.json', {"type": "minecraft:block", "random_sequence": f"myriadthunder:blocks/{bid}", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"myriadthunder:{bid}"}],
                "condition": {"type": "minecraft:all_of", "terms": [{"type": "minecraft:survives_explosion"},
                    {"type": "minecraft:match_block", "blocks": f"myriadthunder:{bid}", "state": ({"px": "0", "py": "0"} if W > 1 else {"py": "0"})}]}}]})
        n += 1
    # recipes (†): a tall door is three doors of the wood stacked; a grand door is two tall doors of the style and two iron ingots
    wood = {'dark_oak': 'minecraft:dark_oak_door', 'spruce': 'minecraft:spruce_door', 'cherry': 'minecraft:cherry_door', 'red_lacquer': 'minecraft:crimson_door'}
    for st in STYLES:
        if st == 'red_lacquer': shaped(c, f'tall_door_{st}', ['DN', 'D ', 'D '], {"D": wood[st], "N": "minecraft:gold_nugget"}, f'myriadthunder:tall_door_{st}', 1, 'building')
        else: shaped(c, f'tall_door_{st}', ['D', 'D', 'D'], {"D": wood[st]}, f'myriadthunder:tall_door_{st}', 1, 'building')
        shaped(c, f'grand_door_{st}', ['TI', 'TI'], {"T": f"myriadthunder:tall_door_{st}", "I": "minecraft:iron_ingot"}, f'myriadthunder:grand_door_{st}', 1, 'building')
    return n
