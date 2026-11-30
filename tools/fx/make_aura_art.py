#!/usr/bin/env python3
"""Generates the cultivation aura art for Myriad Thunder: add strips, strips-aura.json and the wrap films.

Run:  python3 -I tools/fx/make_aura_art.py [tree root] [contact sheet path]
Deterministic. Needs Pillow and the WenQuanYi Zen Hei font. Refuses to overwrite a strip it did not write itself.
"""
import json
import math
import os
import random
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

ROOT = sys.argv[1] if len(sys.argv) > 1 else "/home/user/work/src"
SHEET = (sys.argv[2] if len(sys.argv) > 2 else
         "/tmp/claude-0/-home-user/06f80502-6cef-5324-b201-b96f2638eb00/scratchpad/aura-art-sheet.png")
ASSETS = ROOT + "/src/main/resources/assets/myriadthunder"
FX = ASSETS + "/textures/fx"
AURA = ASSETS + "/textures/entity/aura"
JSON_OUT = ASSETS + "/fx/strips-aura.json"
FONT = "/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc"

strips = {}   # name -> (px, [frame Images L])
films = {}    # name -> Image L


# ---------------------------------------------------------------- helpers
def blank(px):
    return Image.new("L", (px, px), 0)


def clamp(v):
    return max(0, min(255, int(round(v))))


# ---------------------------------------------------------------- han characters
def han(ch, px=64, target=52):
    big = 512
    font = ImageFont.truetype(FONT, 440, index=0)
    img = Image.new("L", (big, big), 0)
    d = ImageDraw.Draw(img)
    d.text((big // 2, big // 2), ch, font=font, fill=255, anchor="mm")
    img = img.filter(ImageFilter.MaxFilter(5))          # brush-like weight
    bb = img.getbbox()
    img = img.crop(bb)
    w, h = img.size
    s = target / max(w, h)
    nw, nh = max(1, round(w * s)), max(1, round(h * s))
    small = img.resize((nw, nh), Image.LANCZOS).point(lambda v: 255 if v >= 110 else 0)
    # fill (white) plus a one pixel darker grey outer edge
    canvas = Image.new("L", (px, px), 0)
    canvas.paste(small, ((px - nw) // 2, (px - nh) // 2))
    grown = canvas.filter(ImageFilter.MaxFilter(3))
    edge = ImageChops.subtract(grown, canvas).point(lambda v: 120 if v else 0)
    return ImageChops.lighter(canvas, edge)


for name, ch in [("han_spring", "春"), ("han_summer", "夏"), ("han_autumn", "秋"), ("han_winter", "冬"),
                 ("han_qian", "乾"), ("han_dui", "兌"), ("han_li", "離"), ("han_zhen", "震"),
                 ("han_xun", "巽"), ("han_kan", "坎"), ("han_gen", "艮"), ("han_kun", "坤")]:
    strips[name] = (64, [han(ch)])


# ---------------------------------------------------------------- trigrams (bars bottom to top)
TRIGRAMS = {"qian": "111", "dui": "110", "li": "101", "zhen": "100",
            "xun": "011", "kan": "010", "gen": "001", "kun": "000"}


def trigram(bits):
    img = blank(32)
    d = ImageDraw.Draw(img)
    bar_h, gap, x0, x1, hole = 5, 4, 3, 28, 6
    top = (32 - (3 * bar_h + 2 * gap)) // 2
    for i, b in enumerate(reversed(bits)):               # i = 0 is the top bar, bits[0] is the bottom bar
        y = top + i * (bar_h + gap)
        if b == "1":
            d.rectangle([x0, y, x1, y + bar_h - 1], fill=255)
        else:
            mid = (x0 + x1 + 1) // 2
            d.rectangle([x0, y, mid - hole // 2 - 1, y + bar_h - 1], fill=255)
            d.rectangle([mid + hole // 2, y, x1, y + bar_h - 1], fill=255)
    return img


for k, bits in TRIGRAMS.items():
    strips["trigram_" + k] = (32, [trigram(bits)])


# ---------------------------------------------------------------- sun and moon
def sun(frame):
    img = blank(32)
    px = img.load()
    c = 15.5
    for y in range(32):
        for x in range(32):
            r = math.hypot(x - c, y - c)
            if r <= 5.2:
                px[x, y] = 255
            elif r <= 6.2:
                px[x, y] = 150
    length = [1, 2, 3, 2][frame]
    bright = [190, 235, 255, 235][frame]
    for k in range(8):
        a = k * math.pi / 4
        for t in range(length):
            r = 8.5 + t * 1.2 if k % 2 == 0 else 8.2 + t * 1.0
            x, y = round(c + math.cos(a) * r), round(c + math.sin(a) * r)
            px[x, y] = clamp(bright - t * 25)
    return img


strips["sun_disc"] = (32, [sun(i) for i in range(4)])


def moon():
    img = blank(32)
    px = img.load()
    for y in range(32):
        for x in range(32):
            if math.hypot(x - 15, y - 16) <= 11.5 and math.hypot(x - 20, y - 14) > 9.5:
                px[x, y] = 255
    grown = img.filter(ImageFilter.MaxFilter(3))
    edge = ImageChops.subtract(grown, img).point(lambda v: 110 if v else 0)
    return ImageChops.lighter(img, edge)


strips["moon_crescent"] = (32, [moon()])


# ---------------------------------------------------------------- soft shapes
def dot_soft():
    img = blank(64)
    px = img.load()
    for y in range(64):
        for x in range(64):
            r = math.hypot(x - 31.5, y - 31.5) / 31.5
            px[x, y] = clamp(255 * max(0.0, 1 - r) ** 2.2) if r < 1 else 0
    return img


def ring_soft():
    img = blank(64)
    px = img.load()
    for y in range(64):
        for x in range(64):
            r = math.hypot(x - 31.5, y - 31.5)
            px[x, y] = clamp(255 * max(0.0, 1 - abs(r - 28) / 2.2) ** 1.3)
    return img


def rays_soft():
    img = blank(64)
    px = img.load()
    for y in range(64):
        for x in range(64):
            dx, dy = x - 31.5, y - 31.5
            r = math.hypot(dx, dy)
            if r < 3 or r > 31.5:
                continue
            a = math.atan2(dy, dx)
            best = 0.0
            for k in range(12):
                ang = k * math.pi / 6
                length = 31 if k % 2 == 0 else 19
                da = abs((a - ang + math.pi) % (2 * math.pi) - math.pi)
                half = 1.2 / max(r, 4) + 0.02
                if da < half * 2 and r < length:
                    across = max(0.0, 1 - da / (half * 2))
                    along = max(0.0, 1 - r / length)
                    best = max(best, across * (0.35 + 0.65 * along ** 0.8) * min(1.0, (r - 3) / 4))
            px[x, y] = clamp(255 * best)
    return img


strips["dot_soft"] = (64, [dot_soft()])
strips["ring_soft"] = (64, [ring_soft()])
strips["rays_soft"] = (64, [rays_soft()])


def spark(frame):
    img = blank(16)
    px = img.load()
    arm = [2, 4, 6, 7][frame]
    bright = [255, 255, 200, 110][frame]
    c = 8
    px[c, c] = 255
    for t in range(1, arm + 1):
        v = clamp(bright * (1 - 0.8 * t / (arm + 1)))
        for x, y in ((c + t, c), (c - t, c), (c, c + t), (c, c - t)):
            if 0 <= x < 16 and 0 <= y < 16:
                px[x, y] = v
    return img


strips["spark_px"] = (16, [spark(i) for i in range(4)])


# ---------------------------------------------------------------- films (seamless noise)
def pnoise(size, cells, seed):
    """Periodic value noise, size x size, floats 0..1, tiles seamlessly."""
    rnd = random.Random(seed)
    g = [[rnd.random() for _ in range(cells)] for _ in range(cells)]
    out = [[0.0] * size for _ in range(size)]
    for y in range(size):
        fy = y * cells / size
        y0 = int(fy)
        ty = fy - y0
        ty = ty * ty * (3 - 2 * ty)
        for x in range(size):
            fx = x * cells / size
            x0 = int(fx)
            tx = fx - x0
            tx = tx * tx * (3 - 2 * tx)
            a = g[y0 % cells][x0 % cells]
            b = g[y0 % cells][(x0 + 1) % cells]
            c = g[(y0 + 1) % cells][x0 % cells]
            d = g[(y0 + 1) % cells][(x0 + 1) % cells]
            out[y][x] = (a * (1 - tx) + b * tx) * (1 - ty) + (c * (1 - tx) + d * tx) * ty
    return out


def to_img(rows):
    img = Image.new("L", (64, 64))
    img.putdata([clamp(v) for row in rows for v in row])
    return img


def film_gang():
    n = pnoise(64, 4, 11)
    n2 = pnoise(64, 8, 12)
    rows = []
    for y in range(64):
        row = []
        for x in range(64):
            ph = 2 * math.pi * (3 * y / 64 + 1 * x / 64) + 2.0 * (n2[y][x] - 0.5)
            band = max(0.0, math.cos(ph)) ** 14                # thin bands
            gate = max(0.0, n[y][x] - 0.35) / 0.65             # breaks the bands up
            row.append(6 + 70 * band * (0.3 + gate))
        rows.append(row)
    for gx, gy, gv in [(10, 12, 230), (41, 5, 200), (26, 36, 220), (55, 47, 190), (6, 58, 210)]:
        for dx, dy, v in [(0, 0, 1.0), (1, 0, 0.55), (-1, 0, 0.55), (0, 1, 0.55), (0, -1, 0.55),
                          (1, -1, 0.3), (-1, 1, 0.3), (2, -2, 0.2), (-2, 2, 0.2)]:
            rows[(gy + dy) % 64][(gx + dx) % 64] = max(rows[(gy + dy) % 64][(gx + dx) % 64], gv * v)
    return to_img(rows)


def film_haze():
    a, b, c = pnoise(64, 4, 21), pnoise(64, 8, 22), pnoise(64, 16, 23)
    rows = [[40 + 52 * (0.55 * a[y][x] + 0.3 * b[y][x] + 0.15 * c[y][x]) for x in range(64)] for y in range(64)]
    return to_img(rows)


def film_crystal():
    n = pnoise(64, 8, 31)
    rows = [[4.0] * 64 for _ in range(64)]
    for y in range(64):
        for x in range(64):
            s, d = (x + y) % 16, (x - y) % 16
            v = 0.0
            if s == 0:
                v = max(v, 0.35 + 0.65 * n[y][x])
            if d == 0:
                v = max(v, 0.35 + 0.65 * n[(y + 7) % 64][x])
            if y % 32 == 0 and (x // 16) % 2 == 0:             # sparse horizontals complete the triangles
                v = max(v, 0.3 + 0.5 * n[y][(x + 3) % 64])
            if v:
                rows[y][x] = 25 + 200 * v
            elif (s == 1 or d == 1) and n[y][x] > 0.8:
                rows[y][x] = 18
    for gx, gy in [(16, 16), (48, 48), (32, 0), (0, 32), (48, 16)]:   # bright lattice nodes
        rows[gy][gx] = 255
    return to_img(rows)


def film_world():
    cl = pnoise(64, 4, 41)
    cl2 = pnoise(64, 8, 42)
    sky = 34
    rows = [[float(sky)] * 64 for _ in range(64)]
    # clouds in the sky band, hard-edged with a lighter top row
    cloud = [[(cl[y][x] * 0.7 + cl2[y][x] * 0.3) > 0.56 and 5 <= y <= 22 for x in range(64)] for y in range(64)]
    for y in range(64):
        for x in range(64):
            if cloud[y][x]:
                rows[y][x] = 92 if not cloud[y - 1][x] else 70
    # mountains: far (light) and near (dark), periodic in x via integer sine frequencies
    def ridge(base, amps, phases):
        h = []
        for x in range(64):
            v = base
            for (f, a), p in zip(amps, phases):
                v -= a * abs(math.sin(2 * math.pi * f * x / 64 + p))   # abs gives pointed peaks
            h.append(int(round(v)))
        return h
    far = ridge(44, [(2, 8), (3, 4)], [0.4, 1.3])
    near = ridge(54, [(2, 7), (3, 4)], [1.9, 0.2])
    for x in range(64):
        for y in range(far[x], 64):
            rows[y][x] = 104 if y == far[x] else 78
        for y in range(near[x], 64):
            rows[y][x] = 66 if y == near[x] else 46
    # mist fades the last rows back to the sky tone so the tile joins top to bottom
    for y in range(56, 64):
        t = (y - 55) / 9.0
        for x in range(64):
            rows[y][x] = rows[y][x] * (1 - t) + sky * t
    return to_img(rows)


films["film_gang"] = film_gang()
films["film_haze"] = film_haze()
films["film_crystal"] = film_crystal()
films["film_world"] = film_world()


# ---------------------------------------------------------------- output
def box_of(px, frames):
    x0 = y0 = px
    x1 = y1 = 0
    for f in frames:
        bb = f.point(lambda v: 255 if v > 8 else 0).getbbox()
        if bb:
            x0, y0, x1, y1 = min(x0, bb[0]), min(y0, bb[1]), max(x1, bb[2]), max(y1, bb[3])
    fl = lambda v: math.floor(v / px * 100 + 1e-9) / 100
    ce = lambda v: math.ceil(v / px * 100 - 1e-9) / 100
    return [fl(x0), fl(y0), ce(x1), ce(y1)]


def save_add(img, path):
    rgb = Image.merge("RGB", (img, img, img))
    rgb.putalpha(255)
    rgb.save(path)


def main():
    os.makedirs(FX, exist_ok=True)
    os.makedirs(AURA, exist_ok=True)
    mine = set()
    if os.path.exists(JSON_OUT):
        mine = set(json.load(open(JSON_OUT)))
    for name in strips:
        if os.path.exists("%s/%s.png" % (FX, name)) and name not in mine:
            sys.exit("STOP: %s.png already exists in fx and is not ours" % name)
    table = {}
    for name, (px, frames) in strips.items():
        sheet = Image.new("L", (px * len(frames), px))
        for i, f in enumerate(frames):
            sheet.paste(f, (i * px, 0))
        save_add(sheet, "%s/%s.png" % (FX, name))
        table[name] = {"blend": "add", "box": box_of(px, frames), "n": len(frames), "px": px}
    with open(JSON_OUT, "w") as fh:
        json.dump(table, fh, indent=1, sort_keys=True)
        fh.write("\n")
    for name, img in films.items():
        save_add(img, "%s/%s.png" % (AURA, name))
    contact_sheet()


def contact_sheet():
    S = 4
    items = []
    for name, (px, frames) in strips.items():
        w = px * len(frames) * S
        items.append((name, w, px * S + 14, lambda im, x, y, px=px, frames=frames: [
            im.paste(f.resize((px * S, px * S), Image.NEAREST), (x + i * px * S, y + 14)) for i, f in enumerate(frames)]))
    for name, f in films.items():
        def draw(im, x, y, f=f):
            t = Image.new("L", (128, 128))
            for i in range(2):
                for j in range(2):
                    t.paste(f, (i * 64, j * 64))
            im.paste(t.resize((512, 512), Image.NEAREST), (x, y + 14))
        items.append((name + " 2x2", 512, 512 + 14, draw))
    W = 1700
    x = y = rowh = 0
    placed = []
    for it in items:
        if x + it[1] > W:
            x, y, rowh = 0, y + rowh + 10, 0
        placed.append((x, y, it))
        x += it[1] + 10
        rowh = max(rowh, it[2])
    im = Image.new("L", (W, y + rowh + 10), 20)
    d = ImageDraw.Draw(im)
    for x, y, (name, w, h, draw) in placed:
        d.text((x, y), name, fill=200)
        draw(im, x, y)
        d.rectangle([x - 1, y + 13, x + w, y + h], outline=60)
    im.save(SHEET)


main()
