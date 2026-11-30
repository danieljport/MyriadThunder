#!/usr/bin/env python3
"""Kept as the record of how the 49 in-house 32 px pictures were drawn (2.5.1.10). Not part of the build: its output
is committed in tools/art/items32 (see SOURCES.json), and it was run against the 2.5.1.7 tree, whose 16 px items it
shows beside the new ones on its contact sheet. To redraw, point SRC at a 2.5.1.7 resources tree and OUT at a scratch folder.

Draws the 49 Myriad Thunder item textures that had no 32 px art (materials, plain robes,
residence tokens, sect banner items).  Deterministic: no randomness except random.Random with fixed seeds.
Run:  python3 -I -B draw_missing32.py
Reads the 16 px items and the 32x64 block banners for colours, writes items/<name>.png (RGBA 32x32)
and contact_missing32.png (new icon at 4x beside its 16 px original at 4x)."""
import os, math, random
import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(os.path.dirname(HERE), 'src/src/main/resources/assets/myriadthunder/textures/')
OUT = os.path.join(HERE, 'items')
os.makedirs(OUT, exist_ok=True)

# ------------------------------------------------------------------ helpers
def hx(s):
    s = s.lstrip('#')
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))

def lerp(c1, c2, t):
    c1 = [int(v) for v in c1]; c2 = [int(v) for v in c2]
    return tuple(int(round(c1[i] + (c2[i] - c1[i]) * t)) for i in range(3))

def new():
    return np.zeros((32, 32, 4), np.uint8)

def put(a, x, y, c):
    if 0 <= x < 32 and 0 <= y < 32:
        a[y, x] = (c[0], c[1], c[2], 255)

def poly_mask(pts, w=32, h=32):
    im = Image.new('L', (w, h), 0)
    ImageDraw.Draw(im).polygon([(int(x), int(y)) for x, y in pts], fill=255)
    return np.array(im) > 0

def ell_mask(cx, cy, rx, ry, ang=0.0, w=32, h=32, sq=2.0):
    """pixel-centre ellipse (optionally rotated, optionally super-elliptic) mask"""
    ys, xs = np.mgrid[0:h, 0:w]
    dx = xs + 0.5 - cx
    dy = ys + 0.5 - cy
    ca, sa = math.cos(math.radians(ang)), math.sin(math.radians(ang))
    u = dx * ca + dy * sa
    v = -dx * sa + dy * ca
    return (np.abs(u / rx) ** sq + np.abs(v / ry) ** sq) <= 1.0

def rect_mask(x0, y0, x1, y1):
    m = np.zeros((32, 32), bool)
    m[y0:y1 + 1, x0:x1 + 1] = True
    return m

def paint(a, m, c):
    a[m] = (c[0], c[1], c[2], 255)

def solid(a):
    return a[..., 3] > 0

def shift(m, dx, dy):
    r = np.zeros_like(m)
    ys, xs = np.nonzero(m)
    for y, x in zip(ys, xs):
        if 0 <= x + dx < m.shape[1] and 0 <= y + dy < m.shape[0]:
            r[y + dy, x + dx] = True
    return r

def edge_of(m, dirs):
    """pixels of m whose neighbour in any of dirs lies outside m"""
    r = np.zeros_like(m)
    for dx, dy in dirs:
        r |= m & ~shift(m, -dx, -dy)
    return r

def outline(a, col):
    s = solid(a)
    n = shift(s, 1, 0) | shift(s, -1, 0) | shift(s, 0, 1) | shift(s, 0, -1)
    m = n & ~s
    a[m] = (col[0], col[1], col[2], 255)

def dist_in(m):
    """distance of each True pixel to the nearest False pixel (euclid), brute force"""
    ys, xs = np.nonzero(~m)
    d = np.zeros(m.shape, float)
    if len(ys) == 0:
        return d + 99
    for y, x in zip(*np.nonzero(m)):
        d[y, x] = np.sqrt(((ys - y) ** 2 + (xs - x) ** 2).min())
    return d

def dome_light(m, R=4.0, L=(-0.55, -0.65, 0.52)):
    """0..1 light over a mask treated as a soft dome (rounded edges), top-left light"""
    d = dist_in(m)
    h = np.minimum(d, R) / R
    h = np.sqrt(np.clip(h, 0, 1)) * R
    gy, gx = np.gradient(h)
    nx, ny, nz = -gx, -gy, np.ones_like(h)
    n = np.sqrt(nx ** 2 + ny ** 2 + nz ** 2)
    lit = (nx * L[0] + ny * L[1] + nz * L[2]) / n
    return np.clip(lit, 0, 1)

def pick(ramp, t):
    t = min(max(t, 0.0), 0.9999)
    return ramp[int(t * len(ramp))]

def sparkle(a, x, y, c, core=None, arm=2):
    put(a, x, y, core or c)
    for k in range(1, arm + 1):
        for dx, dy in ((k, 0), (-k, 0), (0, k), (0, -k)):
            put(a, x + dx, y + dy, c)

# ------------------------------------------------------------------ ingots
def ingot(P, outl, style, seed):
    """P = [deep, dark, mid, light, hi, spec].  One shared ingot shape; style adds the metal's character."""
    a = new()
    rng = random.Random(seed)
    front = poly_mask([(3, 25), (5, 14), (21, 14), (23, 25)])
    top = poly_mask([(5, 14), (11, 8), (27, 8), (21, 14)])
    right = poly_mask([(21, 14), (27, 8), (29, 19), (23, 25)])
    top &= ~front
    right &= ~front & ~top
    ys, xs = np.mgrid[0:32, 0:32]
    # right (end) face
    paint(a, right, P[1])
    paint(a, right & ((xs - 21) * 1.0 + (ys - 14) * 0.0 < ((27 - xs) * 0 + 4)) & (ys + xs < 41 + 0), P[2])
    paint(a, right & (ys >= 21), P[0])
    paint(a, edge_of(right, [(1, 0), (0, 1)]) & right & (ys > 16), P[0])
    # front face, vertical gradient with brighter left bevel
    for y in range(14, 26):
        t = (y - 14) / 11.0
        col = P[4] if y == 14 else P[3] if t < 0.30 else P[2] if t < 0.62 else P[1] if t < 0.92 else P[0]
        paint(a, front & (ys == y), col)
    lx = np.zeros((32, 32), bool)
    for y in range(15, 25):
        x0 = int(round(5 - 2 * (y - 14) / 11.0))
        lx[y, x0:x0 + 2] = True
    paint(a, lx & front, P[4])
    paint(a, front & (ys == 24), P[0])
    # top face: rim light, recessed panel
    paint(a, top, P[3])
    panel = poly_mask([(8, 13), (19, 13), (23, 9), (12, 9)])
    paint(a, panel, lerp(P[2], P[3], 0.35))
    paint(a, edge_of(panel, [(0, -1), (-1, 0)]), P[1])
    paint(a, edge_of(panel, [(0, 1), (1, 0)]) & ~edge_of(panel, [(0, -1), (-1, 0)]), P[4])
    paint(a, top & edge_of(top, [(-1, 0), (0, -1)]), P[4])
    paint(a, top & (ys == 14) & (xs > 6), P[4])
    # specular on the top-left corner
    put(a, 12, 9, P[5]); put(a, 13, 8, P[5]); put(a, 7, 15, P[5]); put(a, 7, 16, P[4])
    # right-front vertical edge shadow
    paint(a, front & (xs >= 20 + (ys - 14) // 5 * 1) & (xs >= 21), P[1])
    style(a, rng, P, dict(front=front, top=top, right=right, panel=panel, xs=xs, ys=ys))
    outline(a, outl)
    return a

def _streaks(a, rng, m, cols, n, ylo, yhi):
    for _ in range(n):
        y = rng.randint(ylo, yhi)
        xs = np.nonzero(m[y])[0]
        if len(xs) < 6:
            continue
        x = rng.randint(xs.min() + 1, xs.max() - 5)
        for k in range(rng.randint(3, 6)):
            if m[y, x + k]:
                put(a, x + k, y, cols[rng.randint(0, len(cols) - 1)])

def style_cold(a, rng, P, g):
    _streaks(a, rng, g['front'], [P[1], P[2]], 3, 18, 23)
    _streaks(a, rng, g['front'], [P[4]], 2, 16, 19)
    for x, y in ((9, 15), (10, 15)):
        put(a, x, y, P[5])

def style_copper(a, rng, P, g):
    gold, gl = hx('ffd54a'), hx('fff3a8')
    _streaks(a, rng, g['front'], [P[1], P[2]], 3, 19, 23)
    sparkle(a, 10, 20, gold, gl, 2)
    sparkle(a, 18, 17, gold, gl, 1)
    sparkle(a, 17, 10, gold, gl, 1)
    for x, y in ((13, 22), (7, 22), (22, 20), (21, 11)):
        put(a, x, y, gold)
    put(a, 14, 22, hx('b87a20'))

def style_meteor(a, rng, P, g):
    orange, yel, wh = hx('ff8c28'), hx('ffd070'), hx('f4f0ff')
    for x, y in ((8, 19), (13, 22), (18, 17), (22, 22), (16, 11), (11, 10), (24, 14)):
        put(a, x, y, orange)
    sparkle(a, 15, 18, orange, yel, 1)
    sparkle(a, 20, 10, hx('b8b0e8'), wh, 1)
    for x, y in ((9, 22), (24, 18), (6, 19)):
        put(a, x, y, hx('8a80b8'))
    put(a, 10, 16, yel); put(a, 20, 21, yel)
    _streaks(a, rng, g['front'], [P[2]], 2, 17, 22)

def style_spirit(a, rng, P, g):
    cy1, cy2, cy3 = hx('b8fcff'), hx('7ae4ec'), hx('4cc0d0')
    ys, xs = g['ys'], g['xs']
    body = g['front'] | g['top'] | g['right']
    # a diagonal cyan sheen band across the whole bar
    band = body & (np.abs((xs + ys * 1.4) - 40) <= 3)
    for y, x in zip(*np.nonzero(band)):
        base = tuple(a[y, x][:3])
        t = 0.55 if abs((x + y * 1.4) - 40) <= 1.5 else 0.35
        a[y, x][:3] = lerp(base, cy2, t)
    sparkle(a, 20, 18, cy1, hx('ffffff'), 2)
    sparkle(a, 12, 10, cy1, hx('ffffff'), 1)
    for x, y in ((8, 22), (25, 13), (17, 22)):
        put(a, x, y, cy3)

# ------------------------------------------------------------------ raw lump
def raw_cold_iron():
    a = new()
    rng = random.Random(7)
    blob = poly_mask([(5, 18), (4, 13), (8, 8), (13, 6), (19, 7), (25, 9), (28, 14), (27, 21), (24, 26), (17, 28), (10, 27), (6, 24)])
    ys, xs = np.mgrid[0:32, 0:32]
    seeds = [(8, 12), (14, 9), (21, 10), (26, 15), (11, 17), (18, 16), (24, 21), (8, 22), (15, 23), (21, 26), (14, 13), (12, 26)]
    # facet normals lean up-left on top facets, down-right on the lower ones
    P = [hx('2a323c'), hx('39424c'), hx('5b6a79'), hx('7e93a8'), hx('91aac2'), hx('cbd4dc'), hx('eef4fa')]
    tone = []
    for sx, sy in seeds:
        base = 3.6 - (sx - 16) * 0.07 - (sy - 18) * 0.16
        tone.append(min(5, max(1, int(round(base + rng.uniform(-0.9, 0.9))))))
    idx = np.zeros((32, 32), int) - 1
    for y, x in zip(*np.nonzero(blob)):
        best, bi = 1e9, 0
        for i, (sx, sy) in enumerate(seeds):
            d = (x - sx) ** 2 * 1.0 + (y - sy) ** 2 * 1.3
            if d < best:
                best, bi = d, i
        idx[y, x] = bi
    for y, x in zip(*np.nonzero(blob)):
        put(a, x, y, P[tone[idx[y, x]]])
    # facet crease lines on the shaded side of each boundary
    for y, x in zip(*np.nonzero(blob)):
        for dx, dy in ((1, 0), (0, 1)):
            nx, ny = x + dx, y + dy
            if nx < 32 and ny < 32 and blob[ny, nx] and idx[ny, nx] != idx[y, x]:
                if tone[idx[ny, nx]] <= tone[idx[y, x]]:
                    put(a, nx, ny, P[max(0, tone[idx[ny, nx]] - 1)])
                else:
                    put(a, x, y, P[max(0, tone[idx[y, x]] - 1)])
    # bottom-right shade and top-left rim light
    d = dist_in(blob)
    for y, x in zip(*np.nonzero(blob)):
        if d[y, x] <= 1.5 and (x - 16) + (y - 17) > 8:
            put(a, x, y, P[1] if d[y, x] <= 1.0 else P[2])
        if d[y, x] <= 1.5 and (x - 16) + (y - 17) < -9:
            put(a, x, y, P[5] if d[y, x] <= 1.0 else P[4])
    # frosty glints, dull ore specks
    for x, y in ((9, 11), (15, 8), (20, 9), (12, 15)):
        put(a, x, y, P[6])
    for x, y in ((10, 12), (16, 9), (21, 10), (13, 15)):
        put(a, x, y, P[5])
    for x, y in ((17, 21), (22, 23), (12, 24), (25, 17)):
        put(a, x, y, P[0])
    sparkle(a, 7, 14, hx('d8ecff'), hx('ffffff'), 1)
    outline(a, hx('1c222b'))
    return a

# ------------------------------------------------------------------ jade
def jade():
    """polished cut stone: octagonal outline, bright table, eight facets lit from the top left"""
    a = new()
    ys, xs = np.mgrid[0:32, 0:32]
    R = [hx('173f2c'), hx('245a3e'), hx('2f7a54'), hx('399063'), hx('4fc88a'), hx('5be69f'), hx('93f2c4'), hx('c9fbe2')]
    cx, cy, rr = 16.0, 16.5, 12.8
    for y in range(32):
        for x in range(32):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            # slightly lopsided octagon so it reads as a tumbled stone, not a gem icon
            ax, ay = abs(dx), abs(dy)
            rho = max(ax, ay, (ax + ay) / 1.38) / rr
            if dx > 0 and dy > 0:
                rho *= 1.02
            if rho > 1.0:
                continue
            ang = (math.degrees(math.atan2(dy, dx)) + 360) % 360
            sector = int(((ang + 22.5) % 360) // 45)          # 0 = east, 2 = south, 4 = west, 6 = north
            nx, ny = math.cos(math.radians(sector * 45)), math.sin(math.radians(sector * 45))
            lit = -(nx * 0.55 + ny * 0.65) / 0.85          # 1 facing the light, -1 away
            if rho < 0.5:
                t = 0.72 - (dy / rr) * 0.35 - (dx / rr) * 0.25
                col = pick(R[2:7], t)
            else:
                t = 0.5 + lit * 0.42
                col = pick(R[:7], t)
            put(a, x, y, col)
    # facet edges: a light line on the lit side, a dark crease on the shaded side
    for y in range(32):
        for x in range(32):
            pass
    for p in ((8, 13), (9, 12), (10, 11), (11, 10), (12, 9), (9, 13), (10, 12), (11, 11)):
        put(a, *p, R[7])
    for p in ((12, 10), (13, 9), (14, 9)):
        put(a, *p, R[6])
    put(a, 11, 12, R[7]); put(a, 12, 11, R[7])
    for p in ((19, 20), (20, 19), (21, 20), (20, 21), (18, 21)):
        put(a, *p, R[5])
    for p in ((22, 24), (23, 23), (24, 22)):
        put(a, *p, R[5])
    # table edge crease
    for y in range(32):
        for x in range(32):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            ax, ay = abs(dx), abs(dy)
            rho = max(ax, ay, (ax + ay) / 1.38) / rr
            if 0.47 <= rho < 0.56 and a[y, x, 3]:
                if dx + dy > 0.5:
                    put(a, x, y, R[1] if rho < 0.52 else R[2])
                elif dx + dy < -0.5:
                    put(a, x, y, R[6] if rho < 0.52 else R[5])
    outline(a, hx('0f2b1d'))
    return a

# ------------------------------------------------------------------ cloth bolts
def bolt(R, band, gold, outl, weave, seed):
    """folded bolt of cloth: three folded layers, wrapped with a ribbon and a gold seal.  R = [deep, dark, mid, light, hi, spec]"""
    a = new()
    ys, xs = np.mgrid[0:32, 0:32]
    X0, X1, Y0, Y1 = 3, 21, 14, 27
    front = rect_mask(X0, Y0, X1, Y1)
    top = poly_mask([(X0, Y0), (X0 + 6, Y0 - 6), (X1 + 6, Y0 - 6), (X1, Y0)]) & ~front
    right = poly_mask([(X1, Y0), (X1 + 6, Y0 - 6), (X1 + 6, Y1 - 6), (X1, Y1)]) & ~front & ~top
    # top face
    paint(a, top, R[3])
    paint(a, top & (ys + xs < 28), R[4])
    # fold crease across the top, light on the upper side
    for x in range(X0, X1 + 7):
        y = 10 + (x - X0) // 3
        if top[y, x] if 0 <= y < 32 else False:
            put(a, x, y, R[2])
    # right side: layer ends
    paint(a, right, R[1])
    for k, y in enumerate((Y0, Y0 + 4, Y0 + 9)):
        sel = right & ((ys + (xs - X1)) >= y - 6 + 0) & ((ys + (xs - X1)) <= y - 6 + 3)
        paint(a, sel, R[2])
    paint(a, right & (ys + (xs - X1) == Y0 - 6 + 4), R[0])
    paint(a, right & (ys + (xs - X1) == Y0 - 6 + 9), R[0])
    # front: three layers, each light on top, shadow at the bottom, rounded fold at the left end
    bounds = [(14, 18), (19, 23), (24, 27)]
    for (ya, yb) in bounds:
        for y in range(ya, yb + 1):
            col = R[4] if y == ya else R[3] if y == ya + 1 else R[2] if y < yb - 1 else R[1] if y == yb - 1 else R[0]
            for x in range(X0, X1 + 1):
                put(a, x, y, col)
        put(a, X0, ya, (0, 0, 0)); a[ya, X0, 3] = 0   # rounded corner
        put(a, X0, yb, (0, 0, 0)); a[yb, X0, 3] = 0
        for y in range(ya + 1, yb):
            put(a, X0, y, R[4] if y < yb - 1 else R[2])
            put(a, X0 + 1, y, R[3] if y < yb - 1 else R[1])
    # shadow side of the front (right end)
    for y in range(Y0, Y1 + 1):
        put(a, X1, y, R[1] if (y - Y0) % 5 else R[0])
    # sheen: a diagonal soft band on the front
    for y in range(Y0 + 1, Y1):
        for x in range(X0 + 2, X1):
            if abs((x + y * 1.2) - 36) < 1.0 and a[y, x, 1] > 0:
                base = tuple(a[y, x][:3])
                put(a, x, y, lerp(base, R[5], 0.55))
    if weave:
        for (ya, yb) in bounds:
            for x in range(X0 + 3, X1 - 1, 4):
                put(a, x, ya + 2, R[4])
                put(a, x + 2, ya + 3 if ya + 3 < yb - 1 else ya + 2, R[3])
    # ribbon band over the front and the top, with a gold seal
    bx0 = 11
    for y in range(Y0 + 1, Y1 + 1):
        for x in range(bx0, bx0 + 3):
            put(a, x, y, band[3] if x == bx0 else band[2] if x == bx0 + 1 else band[1])
    for k in range(7):
        for x in range(bx0, bx0 + 3):
            put(a, x + k, Y0 - 1 - k, band[3] if x == bx0 else band[2] if x == bx0 + 1 else band[1])
    # seal
    for dx, dy, c in ((0, 0, gold[3]), (1, 0, gold[3]), (2, 0, gold[2]), (0, 1, gold[3]), (1, 1, gold[2]), (2, 1, gold[1]), (0, 2, gold[2]), (1, 2, gold[1]), (2, 2, gold[1])):
        put(a, bx0 - 0 + dx, 19 + dy, c)
    put(a, bx0, 19, gold[4])
    # gold selvedge along the bottom of the lowest layer
    for x in range(X0 + 1, 9):
        put(a, x, Y1, gold[2]); put(a, x, Y1 - 1, gold[3])
    outline(a, outl)
    return a

# ------------------------------------------------------------------ cotton seeds
def cotton_seeds():
    a = new()
    ys, xs = np.mgrid[0:32, 0:32]
    W = [hx('9a928c'), hx('c9c3be'), hx('e8e4de'), hx('f8f6f2'), hx('ffffff')]
    # a fluff of cotton behind the pile (three puffs)
    fluff = np.zeros((32, 32), bool)
    for cx, cy, r in ((12, 9.5, 4.4), (18.5, 8.0, 4.8), (22, 12.5, 3.8), (16, 12.5, 4.6)):
        fluff |= ell_mask(cx, cy, r, r)
    lit = dome_light(fluff, 5.0)
    for y, x in zip(*np.nonzero(fluff)):
        put(a, x, y, pick(W[:4], 0.25 + lit[y, x] * 0.9))
    for p in ((11, 6), (12, 6), (17, 4), (18, 4), (10, 8)):
        put(a, *p, W[4])
    e = edge_of(fluff, [(1, 0), (-1, 0), (0, 1), (0, -1)])
    for y, x in zip(*np.nonzero(e)):
        put(a, x, y, W[0])
    seeds = [  # cx, cy, rx, ry, angle
        (9.5, 18, 2.6, 3.7, -50), (15.5, 16.5, 2.6, 3.7, 15), (22, 17.5, 2.6, 3.7, -25),
        (6.5, 23.5, 2.6, 3.6, 70), (12.5, 22.5, 2.6, 3.7, -20), (19, 22, 2.6, 3.7, 40), (25.5, 22.5, 2.6, 3.6, -70),
        (9.5, 27.2, 2.6, 3.0, 85), (16, 26.8, 2.6, 3.2, 20), (22.5, 27, 2.6, 3.0, -80),
    ]
    seeds.sort(key=lambda s: s[1])
    P = [hx('4a3a2a'), hx('7a6446'), hx('a58b60'), hx('c9ae80'), hx('e6d0a4')]
    ol = hx('2e2418')
    for cx, cy, rx, ry, ang in seeds:
        m = ell_mask(cx, cy, rx, ry, ang)
        ca, sa = math.cos(math.radians(ang)), math.sin(math.radians(ang))
        e = edge_of(m, [(1, 0), (-1, 0), (0, 1), (0, -1)])
        for y, x in zip(*np.nonzero(m)):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            u, v = (dx * ca + dy * sa) / rx, (-dx * sa + dy * ca) / ry
            z = math.sqrt(max(0.0, 1 - min(1, u * u + v * v)))
            nx, ny = u * ca - v * sa, u * sa + v * ca
            lt = nx * -0.55 + ny * -0.65 + z * 0.5
            col = ol if e[y, x] else pick(P, 0.42 + lt * 0.5)
            put(a, x, y, col)
        # pale fuzz clinging to both tips
        for sgn in (1, -1):
            tx = int(round(cx + sgn * math.sin(math.radians(ang)) * (ry + 0.2)))
            ty = int(round(cy - sgn * math.cos(math.radians(ang)) * (ry + 0.2)))
            put(a, tx, ty, W[3])
        put(a, int(cx - 1), int(cy - 1), P[4])
    outline(a, hx('2e2418'))
    return a

# ------------------------------------------------------------------ plain robes
def robe(C):
    """Front of a robe, shoulder line to the hem, same framing as the drawn robe icons.
    C: body[hi,light,mid,dark], cuff[hi,mid,dark], sash[light,mid,dark], collar, hem[mid,dark], inner"""
    a = new()
    ys, xs = np.mgrid[0:32, 0:32]
    B = C['body']
    OL = hx('1c1a22')
    # sleeves and torso
    for y in range(0, 23):
        for x in range(0, 32):
            if 8 <= x <= 23:
                col = B[1] if x < 12 else B[2] if x < 20 else B[3] if x < 23 else B[3]
            else:
                col = B[1]
            put(a, x, y, col)
    # sleeve shading: lit left edge, shaded right edge, a fold line each
    for y in range(0, 22):
        put(a, 0, y, B[0]); put(a, 1, y, B[1])
        put(a, 7, y, B[3]); put(a, 6, y, B[2])
        put(a, 24, y, B[2]); put(a, 25, y, B[1])
        put(a, 30, y, B[3]); put(a, 31, y, B[3])
        put(a, 4, y, B[2] if y > 3 else B[1]); put(a, 28, y, B[3])
    # shoulder seam highlight
    for x in range(0, 32):
        put(a, x, 0, B[0] if x < 16 else B[1])
    # torso lights: left chest light, right side shaded
    for y in range(1, 14):
        put(a, 9, y, B[0] if y < 8 else B[1]); put(a, 10, y, B[1])
        put(a, 21, y, B[3]); put(a, 22, y, B[3]); put(a, 23, y, B[3])
    # crossed collar: two lapel bands meeting in a V at the sash, left one over the right, inner garment between
    col = C['collar']
    for y in range(0, 13):
        xl = int(round(10.5 + 5.0 * y / 13.0))
        xr = int(round(20.5 - 5.0 * y / 13.0))
        inner_w = xr - xl - 3
        for x in range(xl + 3, xr - 2):
            put(a, x, y, C['inner'][0] if y < 3 else C['inner'][1])
        for k in range(3):
            put(a, xl + k, y, col[0] if k == 0 else col[1] if k == 1 else col[2])
        for k in range(3):
            put(a, xr - k, y, col[1] if k == 0 else col[2] if k == 1 else col[2])
    for y in range(0, 13):
        xr = int(round(20.5 - 5.0 * y / 13.0))
        put(a, xr - 2, y, col[2])
        put(a, xr + 1, y, B[3])
    # sash
    S = C['sash']
    for y in range(13, 17):
        for x in range(8, 24):
            put(a, x, y, S[0] if y == 13 else S[1] if y < 16 else S[2])
    # knot and tails
    for y in range(14, 19):
        for x in range(17, 21):
            put(a, x, y, S[0] if (y == 14 or x == 17) else S[1] if x < 20 else S[2])
    for y in range(19, 23):
        put(a, 17, y, S[1]); put(a, 18, y, S[1]); put(a, 19, y, S[2]); put(a, 20, y, S[2])
    put(a, 18, 15, S[0]); put(a, 19, 16, S[2])
    # cuffs
    K = C['cuff']
    for y in range(17, 22):
        for x in list(range(0, 8)) + list(range(24, 32)):
            put(a, x, y, K[0] if y == 17 else K[1] if y < 21 else K[2])
        put(a, 0, y, K[0]); put(a, 31, y, K[2])
    # skirt
    for y in range(23, 31):
        for x in range(8, 24):
            col = B[1] if x < 11 else B[2] if x < 16 else B[2] if x < 20 else B[3]
            put(a, x, y, col)
        put(a, 8, y, B[1]); put(a, 9, y, B[1])
        put(a, 16, y, B[3]); put(a, 15, y, B[2])
    put(a, 11, 23, B[1])
    for y in range(23, 29):
        put(a, 12, y, B[0] if y < 26 else B[1])
    for y in range(23, 29):
        put(a, 20, y, B[3])
    H = C['hem']
    for y in range(29, 31):
        for x in range(8, 24):
            put(a, x, y, H[0] if y == 29 else H[1])
    put(a, 8, 29, H[0]); put(a, 8, 30, H[1])
    # sleeve bottoms and flared skirt sides get outlines through the silhouette outline
    s = solid(a)
    outline(a, OL)
    # the drawn robe icons run off the top and sides: keep the full-width sleeves, outline only free edges
    for y in range(0, 22):
        a[y, 0] = a[y, 0]
    return a

# ------------------------------------------------------------------ residence tokens
OLW = hx('361e0e')
def tassel_cord(a, cx):
    """purple cord loop with a knot and two tassel ends, over the top of a plaque"""
    P = [hx('1e1e50'), hx('3a3a8a'), hx('5a5ab8'), hx('7474ce'), hx('c8c8ff')]
    ring = ell_mask(cx, 3.4, 4.6, 3.6) & ~ell_mask(cx, 3.8, 3.0, 2.3)
    for y, x in zip(*np.nonzero(ring)):
        lt = (x + 0.5 - cx) * -0.6 + (y + 0.5 - 3.2) * -0.8
        put(a, x, y, P[4] if lt > 2.6 else P[3] if lt > 0.6 else P[2] if lt > -1.4 else P[1])
    # knot
    for dy in range(0, 3):
        for dx in range(-2, 2):
            put(a, cx + dx, 6 + dy, P[4] if (dy == 0 and dx < 0) else P[3] if dx < 0 else P[2] if dx < 1 else P[1])
    # two tassel strands lying on the plaque, with a fringe
    for y in range(9, 14):
        put(a, cx - 2, y, P[3] if y < 12 else P[2]); put(a, cx - 1, y, P[2] if y < 12 else P[1])
        put(a, cx, y, P[2] if y < 12 else P[1]); put(a, cx + 1, y, P[1] if y < 12 else P[0])
    for dx in (-2, -1, 0, 1):
        put(a, cx + dx, 14, P[0])
    # dark rim so the cord reads against the wood and jade
    s = solid(a)
    m = (shift(s, 1, 0) | shift(s, -1, 0) | shift(s, 0, 1) | shift(s, 0, -1)) & ~s
    cord_only = np.zeros((32, 32), bool)
    cord_only[:15, cx - 5:cx + 5] = True
    a[m & cord_only & (a[..., 3] == 0)] = (18, 16, 58, 255)

def wood_base():
    a = new()
    ys, xs = np.mgrid[0:32, 0:32]
    body = poly_mask([(6, 6), (25, 6), (27, 8), (27, 29), (26, 30), (5, 30), (4, 29), (4, 8)])
    W = [hx('361e0e'), hx('4e3016'), hx('6e4523'), hx('80502a'), hx('a96f3a'), hx('c39156'), hx('f0cd90')]
    paint(a, body, W[4])
    planks = [(6, 11), (12, 17), (18, 23), (24, 29)]
    for i, (ya, yb) in enumerate(planks):
        base = W[5] if i % 2 == 0 else W[4]
        paint(a, body & (ys >= ya) & (ys <= yb), base)
        paint(a, body & (ys == ya), W[6] if i == 0 else lerp(base, W[6], 0.5))
        paint(a, body & (ys == yb), W[2])
        paint(a, body & (ys == yb - 1) & (xs > 5), lerp(base, W[3], 0.5))
    # grain
    rng = random.Random(3)
    for (ya, yb) in planks:
        for _ in range(3):
            y = rng.randint(ya + 2, yb - 2)
            x = rng.randint(7, 20)
            for k in range(rng.randint(3, 6)):
                if body[y, x + k]:
                    put(a, x + k, y, W[3])
    # left lit edge and right shaded edge
    paint(a, body & (xs <= 5) & (ys > 7), W[6])
    paint(a, body & (xs == 6) & (ys > 7), W[5])
    paint(a, body & (xs >= 26), W[2])
    paint(a, body & (xs >= 27), W[1])
    paint(a, body & (ys >= 29), W[1])
    paint(a, body & (ys == 28) & (xs > 5), W[2])
    # nail heads
    for x, y in ((7, 9), (24, 9), (7, 27), (24, 27)):
        put(a, x, y, W[1]); put(a, x - 1, y - 1, W[6])
    outline(a, OLW)
    # cord goes in front of the outline at the top
    tassel_cord(a, 16)
    outline(a, hx('12123a')) if False else None
    return a

def _bevel_panel(a, m, hi, lo, c_in):
    paint(a, m, c_in)
    paint(a, edge_of(m, [(0, -1), (-1, 0)]), lo)
    paint(a, edge_of(m, [(0, 1), (1, 0)]) & ~edge_of(m, [(0, -1), (-1, 0)]), hi)

def _jade_fill(a, m, y0, y1, J):
    ys = np.mgrid[0:32, 0:32][0]
    for y in range(y0, y1 + 1):
        t = (y - y0) / max(1, (y1 - y0))
        paint(a, m & (ys == y), J[3] if t < 0.45 else J[2] if t < 0.8 else J[1])

def _ring_ticks(a, cx, cy, r, c_ring, c_tick, ticks8, c_hi):
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if abs(d - r) < 0.55:
                put(a, x, y, c_ring)
            if abs(d - (r + 1.0)) < 0.5 and (x + y) % 2 == 0 and False:
                put(a, x, y, c_hi)
    ticks = [(0, -1), (1, 0), (0, 1), (-1, 0)]
    if ticks8:
        ticks += [(0.7071, -0.7071), (0.7071, 0.7071), (-0.7071, 0.7071), (-0.7071, -0.7071)]
    for tx, ty in ticks:
        for rr in (r - 1.2, r - 0.2, r + 0.8):
            put(a, int(math.floor(cx + tx * rr)), int(math.floor(cy + ty * rr)), c_tick)

def jade_base():
    a = new()
    ys, xs = np.mgrid[0:32, 0:32]
    J = [hx('273826'), hx('2d6a4a'), hx('4fae78'), hx('8edcaa'), hx('b6eac8'), hx('abe6c0'), hx('f0fff4')]
    body = poly_mask([(7, 5), (24, 5), (27, 8), (27, 28), (24, 31), (7, 31), (4, 28), (4, 8)])
    paint(a, body, J[3])
    _jade_fill(a, body, 6, 30, [None, J[1], J[2], J[3]])
    paint(a, body & (ys < 14) & (ys > 5), J[4])
    # rim: bright top-left, dark bottom-right
    paint(a, edge_of(body, [(0, -1), (-1, 0)]), J[6])
    paint(a, body & ((xs == 5) | (xs == 6)) & (ys > 7) & (ys < 29), J[6])
    paint(a, body & (ys == 6) & (xs > 7) & (xs < 24), J[6])
    paint(a, edge_of(body, [(1, 0), (0, 1)]) & ~edge_of(body, [(0, -1), (-1, 0)]), J[1])
    paint(a, body & (xs >= 25) & (ys > 8) & (ys < 28), J[1])
    paint(a, body & (ys >= 29) & (xs > 6) & (xs < 25), J[1])
    paint(a, body & (xs == 24) & (ys > 8) & (ys < 28), J[2])
    paint(a, body & (ys == 28) & (xs > 6) & (xs < 24), J[2])
    # recessed panel with carved ring and ticks
    panel = rect_mask(9, 10, 22, 27) & body
    paint(a, panel, J[4])
    _jade_fill(a, panel, 10, 27, [None, J[2], J[3], J[4]])
    paint(a, edge_of(panel, [(0, -1), (-1, 0)]), J[2])
    paint(a, edge_of(panel, [(0, 1), (1, 0)]) & ~edge_of(panel, [(0, -1), (-1, 0)]), J[6])
    _ring_ticks(a, 16, 16, 7.0, J[2], hx('e8b53a'), False, J[6])
    # gold cap at the top with the cord hole
    G = [hx('6e4a10'), hx('b07a1a'), hx('e8b53a'), hx('f5cf66'), hx('fff6c8')]
    cap = poly_mask([(12, 1), (19, 1), (20, 6), (11, 6)])
    paint(a, cap, G[2])
    paint(a, cap & (ys <= 2), G[4])
    paint(a, cap & (xs <= 12), G[3])
    paint(a, cap & (xs >= 19), G[1])
    paint(a, cap & (ys >= 5), G[1])
    put(a, 15, 3, G[0]); put(a, 16, 3, G[0]); put(a, 15, 4, G[0]); put(a, 16, 4, G[0])
    outline(a, J[0])
    return a

def gold_base():
    a = new()
    ys, xs = np.mgrid[0:32, 0:32]
    G = [hx('442a0c'), hx('6e4a10'), hx('b07a1a'), hx('e8b53a'), hx('f5cf66'), hx('fff6c8')]
    J = [hx('2d6a4a'), hx('4fae78'), hx('8edcaa'), hx('b6eac8'), hx('f0fff4')]
    body = poly_mask([(7, 5), (24, 5), (27, 8), (27, 28), (24, 31), (7, 31), (4, 28), (4, 8)])
    paint(a, body, G[3])
    # gold frame bevel: three bands
    paint(a, body & (ys < 8), G[4])
    paint(a, body & (xs < 7), G[4])
    paint(a, body & (xs > 24), G[2])
    paint(a, body & (ys > 28), G[2])
    paint(a, edge_of(body, [(0, -1), (-1, 0)]), G[5])
    paint(a, edge_of(body, [(1, 0), (0, 1)]) & ~edge_of(body, [(0, -1), (-1, 0)]), G[1])
    paint(a, body & (xs == 26) & (ys > 8) & (ys < 28), G[1])
    paint(a, body & (ys == 30) & (xs > 6) & (xs < 25), G[1])
    # frame inner groove
    inner = rect_mask(7, 8, 24, 28)
    paint(a, edge_of(inner, [(0, -1), (-1, 0)]), G[1])
    paint(a, edge_of(inner, [(0, 1), (1, 0)]) & ~edge_of(inner, [(0, -1), (-1, 0)]), G[5])
    # jade panel, deeper than the frame
    panel = rect_mask(8, 9, 23, 27)
    paint(a, panel, J[2])
    _jade_fill(a, panel, 9, 27, [None, J[0], J[1], J[2]])
    paint(a, panel & (ys < 14), J[3])
    paint(a, edge_of(panel, [(0, -1), (-1, 0)]), J[0])
    paint(a, edge_of(panel, [(0, 1), (1, 0)]) & ~edge_of(panel, [(0, -1), (-1, 0)]), J[4])
    _ring_ticks(a, 16, 16, 7.0, J[0], G[3], True, J[4])
    # studs on the frame corners and mid-sides
    for x, y in ((5, 9), (26, 9), (5, 27), (26, 27)):
        put(a, x, y, G[5]); put(a, x + 1, y + 1, G[1])
    for x, y in ((5, 18), (26, 18), (15, 29), (16, 29)):
        put(a, x, y, G[5]) if x in (5,) else put(a, x, y, G[5] if y == 18 else G[4])
    outline(a, G[0])
    tassel_cord(a, 16)
    return a

# ------------------------------------------------------------------ needle
CX = CY = 16.0
def needle(i):
    a = new()
    th = math.radians(i * 22.5)
    dx_, dy_ = math.sin(th), -math.cos(th)      # direction the needle points (screen, y down)
    rx_, ry_ = math.cos(th), math.sin(th)       # to its right
    L, W = 10.3, 3.7
    left_lit = (math.cos(th) + math.sin(th)) / math.sqrt(2)
    RED = [hx('5a0e08'), hx('a02010'), hx('e0402a'), hx('f17259'), hx('ffd8c8')]
    BONE = [hx('4a4638'), hx('8a8474'), hx('bcb6a4'), hx('d4cfc1'), hx('ffffff')]
    inside = np.zeros((32, 32), bool)
    info = {}
    for y in range(32):
        for x in range(32):
            cov = 0
            for sy in range(4):
                for sx in range(4):
                    px, py = x + (sx + 0.5) / 4 - CX, y + (sy + 0.5) / 4 - CY
                    v = px * dx_ + py * dy_
                    u = px * rx_ + py * ry_
                    if abs(v) <= L and abs(u) <= W * (1 - abs(v) / L) ** 0.9:
                        cov += 1
            if cov >= 8:
                px, py = x + 0.5 - CX, y + 0.5 - CY
                v = px * dx_ + py * dy_
                u = px * rx_ + py * ry_
                inside[y, x] = True
                info[(x, y)] = (u, v)
    for (x, y), (u, v) in info.items():
        pal = RED if v > 0 else BONE
        left = u < 0
        if abs(left_lit) < 0.2:
            col = pal[2]
        else:
            lit = (left and left_lit > 0) or ((not left) and left_lit < 0)
            col = pal[3] if lit else pal[1]
        wid = W * (1 - abs(v) / L) ** 0.9
        if abs(u) < 0.55 and abs(v) > 1.0:       # ridge catches the light
            col = pal[4] if v > 0 else pal[4]
        if abs(v) > L - 2.2 and v > 0:
            col = pal[4] if abs(u) < 0.7 else col
        put(a, x, y, col)
    outline(a, hx('221008'))
    # pivot cap
    G = [hx('6e4a10'), hx('b07a1a'), hx('e8b53a'), hx('f5cf66'), hx('fff6c8')]
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - CX, y + 0.5 - CY)
            if d <= 3.1:
                lit = (x + 0.5 - CX) * -0.7 + (y + 0.5 - CY) * -0.7
                col = G[4] if lit > 2.0 else G[3] if lit > 0.6 else G[2] if lit > -1.2 else G[1]
                if d > 2.6:
                    col = G[0] if lit < 0 else G[2]
                put(a, x, y, col)
            elif d <= 4.0:
                put(a, x, y, hx('221008'))
    put(a, 15, 15, G[4]);
    for dx in (0, 1):
        for dy in (0, 1):
            put(a, 15 + dx, 15 + dy, hx('4a2a08') if (dx, dy) != (0, 0) else G[4])
    return a

# ------------------------------------------------------------------ sect banners
SECTS = 'bagua bloodmoon cauldron dragon evergreen frost furnace ironmountain phoenix poison soul starpalace sword taijisword thunder vajra verdant wind'.split()

class G12:
    def __init__(self):
        self.im = Image.new('RGBA', (12, 12), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.im)
    def circle(self, cx, cy, r, c):
        self.d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=c + (255,))
    def poly(self, pts, c):
        self.d.polygon([(int(x), int(y)) for x, y in pts], fill=c + (255,))
    def rect(self, x0, y0, x1, y1, c):
        self.d.rectangle([x0, y0, x1, y1], fill=c + (255,))
    def px(self, x, y, c):
        if 0 <= x < 12 and 0 <= y < 12:
            self.im.putpixel((x, y), c + (255,))
    def line(self, p0, p1, c):
        self.d.line([p0, p1], fill=c + (255,))
    def pts(self, lst, c):
        for p in lst:
            self.px(p[0], p[1], c)
    def mirror_poly(self, pts, c):
        self.poly(pts, c); self.poly([(11 - x, y) for x, y in pts], c)

def glyph(s):
    g = G12()
    K = {'bagua': 'bagua'}
    f = globals()['gl_' + s]
    f(g)
    return g.im

def asc(g, rows, legend, mirror=False):
    for y, row in enumerate(rows):
        if mirror:
            row = row + row[::-1]
        for x, ch in enumerate(row):
            if ch in legend:
                g.px(x, y, legend[ch])

def gl_bagua(g):
    K, W, P = hx('0f0f13'), hx('f7f7f4'), hx('d5999a')
    g.poly([(3, 0), (8, 0), (11, 3), (11, 8), (8, 11), (3, 11), (0, 8), (0, 3)], K)
    g.rect(2, 2, 9, 3, W)
    g.rect(2, 5, 4, 6, P); g.rect(7, 5, 9, 6, P)
    g.rect(2, 8, 9, 9, W)

def gl_bloodmoon(g):
    K = hx('0f0a0b')
    g.circle(5.5, 5.5, 5.5, K)
    g.circle(5.5, 6.0, 4.4, hx('dab1a1'))
    g.circle(8.0, 4.2, 3.6, K)
    for y in range(6, 12):
        for x in range(0, 12):
            if (x - 5.5) ** 2 + (y - 6.0) ** 2 <= 4.4 ** 2 and (x - 8.0) ** 2 + (y - 4.2) ** 2 > 3.6 ** 2 and y >= 7:
                g.px(x, y, hx('c8827c'))
    g.pts([(2, 5), (2, 6), (3, 4), (3, 3)], hx('efe4d3'))
    g.pts([(9, 9), (10, 8)], hx('f4d57d'))

def gl_cauldron(g):
    K, L, M = hx('19130d'), hx('e4c880'), hx('a88a50')
    asc(g, ['..LLLLLLLL..',
            '.LKKKKKKKKL.',
            'LLKKKKKKKKLL',
            'L.LKKKKKKL.L',
            '.LKKKKKKKKM.',
            '.LKKKKKKKKM.',
            '.LKKKKKKKKM.',
            '..LKKKKKKM..',
            '...LKKKKM...',
            '..LKM..LKM..',
            '..LKM..LKM..',
            '..LLM..LLM..'], {'K': K, 'L': L, 'M': M})
    g.pts([(5, 0), (6, 0)], hx('c8c0a0'))

def gl_dragon(g):
    N, P1, P2 = hx('0e222a'), hx('c3e5e1'), hx('95d2ce')
    N = hx('0e223a')
    g.circle(5.5, 5.5, 5.5, hx('eff7f4'))
    g.rect(0, 7, 11, 11, P2)
    g.circle(5.5, 5.5, 5.5, P1) if False else None
    for x in range(12):
        y = 5.2 + 2.6 * math.sin((x - 1.0) * 0.62)
        g.rect(x, int(y), x, int(y) + 1, N)
        g.rect(x, int(y) + 2, x, 11, P2 if x % 1 == 0 else P2)
        g.rect(x, 0, x, int(y) - 1, P1 if x > 3 else hx('eff7f4'))
    g.pts([(2, 3), (3, 2), (8, 2), (9, 3)], hx('ffffff'))

def gl_evergreen(g):
    K, B, G_ , Pk = hx('182920'), hx('a7a294'), hx('4e9e6a'), hx('f4c1cc')
    g.circle(5.5, 4, 4.8, K)
    g.rect(5, 7, 6, 10, K)
    g.poly([(1, 11), (4, 8), (7, 8), (10, 11)], G_)
    g.rect(5, 7, 6, 11, K)
    g.pts([(2, 3), (3, 2), (8, 3), (4, 5)], hx('2b4a3a'))
    g.pts([(0, 7), (11, 7), (1, 8), (10, 8)], Pk)
    g.pts([(2, 10), (9, 10)], B)

def gl_frost(g):
    N, W = hx('15264c'), hx('f0f9ff')
    g.poly([(3, 0), (8, 0), (11, 4), (11, 7), (8, 11), (3, 11), (0, 7), (0, 4)], N)
    g.line((5, 1), (5, 10), W); g.line((6, 1), (6, 10), W)
    g.line((1, 3), (10, 8), W); g.line((1, 8), (10, 3), W)
    g.pts([(4, 1), (7, 1), (4, 10), (7, 10), (1, 4), (10, 7), (1, 7), (10, 4)], W)

def gl_furnace(g):
    K, Wg, O = hx('170f0e'), hx('ffad75'), hx('e36b34')
    g.poly([(5, 0), (7, 3), (9, 5), (10, 8), (8, 9), (3, 9), (1, 8), (2, 5), (4, 3)], O)
    g.poly([(5, 1), (7, 4), (9, 6), (9, 8), (7, 8)], Wg) if False else None
    g.poly([(1, 7), (2, 5), (4, 3), (3, 7), (3, 9), (1, 8)], Wg)
    g.poly([(5, 2), (7, 4), (7, 8), (5, 9), (3, 8), (3, 4)], K)
    g.rect(1, 10, 10, 11, Wg); g.rect(2, 11, 9, 11, O)

def gl_ironmountain(g):
    K, M, Sn = hx('201f1e'), hx('a88347'), hx('f0e0b0')
    asc(g, ['.....SK.....',
            '....SSKK....',
            '...SSSKKK...',
            '..SMSMKKKK..',
            '..MMMMMKKK..',
            '.MMMMMMKKKK.',
            '.MMMMMMKKKK.',
            'MMMMMMMKKKKK',
            'MMMMMMMKKKKK',
            'MMMMMMMKKKKK',
            'MMMMMMMKKKKK',
            '............'], {'K': K, 'M': M, 'S': Sn})
    g.pts([(8, 5), (9, 6), (8, 7), (9, 8)], hx('4a4440'))

def gl_phoenix(g):
    O, R, Y = hx('ff9d52'), hx('c8281e'), hx('f4cd6d')
    g.circle(5.5, 5.5, 5.5, hx('200807'))
    asc(g, ['....YY',
            '....YY',
            'O...RY',
            'OR.RRY',
            'ORRRRY',
            '.ORRRR',
            '.ORRRR',
            '..ORRY',
            '...ORY',
            '....RY',
            '...ORY',
            '..O.OY'], {'O': O, 'R': R, 'Y': Y}, mirror=True)
    g.pts([(5, 1), (6, 1)], hx('200807'))

def gl_poison(g):
    K, Gn = hx('22173a'), hx('a3e980')
    g.circle(5.5, 5, 5.0, Gn)
    g.circle(5.5, 5, 4.0, K)
    g.rect(1, 9, 3, 11, Gn); g.rect(8, 9, 10, 11, Gn); g.rect(2, 9, 2, 10, K); g.rect(9, 9, 9, 10, K)
    g.rect(2, 9, 3, 10, K); g.rect(8, 9, 9, 10, K)
    g.pts([(3, 3), (4, 3), (7, 3), (8, 3)], Gn)
    g.pts([(4, 6), (5, 7), (6, 7), (7, 6)], Gn)

def gl_soul(g):
    K, L = hx('181315'), hx('dde2ee')
    g.poly([(5, 0), (6, 0), (8, 2), (9, 6), (11, 9), (0, 9), (2, 6), (3, 2)], K)
    g.pts([(5, 0), (4, 1), (3, 2), (3, 3), (2, 6), (2, 7), (1, 8), (0, 9)], L)
    g.line((0, 9), (11, 9), L)
    g.rect(5, 10, 6, 11, L)

def gl_starpalace(g):
    K, Gd, B = hx('0b0d20'), hx('efd697'), hx('3a3aa0')
    g.circle(5.5, 5.5, 5.5, K)
    cx, cy = 6.0, 5.2
    pts = []
    for k in range(10):
        r = 4.9 if k % 2 == 0 else 2.0
        t = math.radians(-90 + k * 36)
        pts.append((cx + r * math.cos(t), cy + r * math.sin(t)))
    g.poly(pts, Gd)
    g.pts([(5, 4), (4, 4)], hx('fffcd6'))
    g.rect(1, 10, 10, 11, B)

def gl_sword(g):
    K, W, Sh, Gu = hx('18292d'), hx('eef0f4'), hx('aeb8c8'), hx('2c4a52')
    g.circle(5.5, 5.5, 5.5, Gu)
    asc(g, ['.....WS.....',
            '.....WS.....',
            '.WS..WS..WS.',
            '.WS..WS..WS.',
            '.WS..WS..WS.',
            '.WS..WS..WS.',
            '.WS..WS..WS.',
            'GGGGGGGGGGGG',
            '.HH..HH..HH.',
            '.HH..HH..HH.',
            '.PP..PP..PP.',
            '............'], {'W': W, 'S': Sh, 'G': hx('e6b446'), 'H': hx('7a4a28'), 'P': hx('e6b446')})

def gl_taijisword(g):
    K, W = hx('0e0e10'), hx('f7f7f4')
    for y in range(12):
        for x in range(12):
            dx, dy = x + 0.5 - 6, y + 0.5 - 6
            if dx * dx + dy * dy > 6.0 ** 2:
                continue
            c = W if dx < 0 else K
            if dx * dx + (dy + 3) ** 2 <= 3.0 ** 2: c = W
            if dx * dx + (dy - 3) ** 2 <= 3.0 ** 2: c = K
            if dx * dx + (dy + 3) ** 2 <= 1.0: c = K
            if dx * dx + (dy - 3) ** 2 <= 1.0: c = W
            if dx * dx + dy * dy > 5.0 ** 2: c = K
            g.px(x, y, c)

def gl_thunder(g):
    Bg, Bm, Bd = hx('b1c8ff'), hx('7e84ea'), hx('6a4fd0')
    g.circle(5.5, 5.5, 5.5, hx('23222f'))
    asc(g, ['......WWWW..',
            '.....WWWM...',
            '....WWWM....',
            '...WWWM.....',
            '..WWWWWWWM..',
            '..MMMWWWM...',
            '.....WWM....',
            '....WWM.....',
            '...WWM......',
            '..WWD.......',
            '..WD........',
            '..D.........'], {'W': Bg, 'M': Bm, 'D': Bd})

def gl_vajra(g):
    K, G1, G2, G3 = hx('22170b'), hx('e9c26d'), hx('c69433'), hx('d49f30')
    g.rect(5, 0, 6, 11, K)
    g.poly([(1, 3), (3, 0), (4, 1), (4, 9), (3, 11), (1, 8)], G1)
    g.mirror_poly([(1, 3), (3, 0), (4, 1), (4, 9), (3, 11), (1, 8)], G1)
    g.rect(3, 2, 4, 9, G3); g.rect(7, 2, 8, 9, G3)
    g.pts([(1, 5), (1, 6), (2, 6), (10, 6), (10, 5), (9, 6)], G2)
    g.rect(5, 4, 6, 7, G1)

def gl_verdant(g):
    K, W, Pk = hx('172d1a'), hx('f6f4e9'), hx('f6c8c2')
    for k in range(5):
        t = math.radians(-90 + k * 72)
        g.circle(5.5 + 3.3 * math.cos(t), 5.5 + 3.3 * math.sin(t), 2.8, K)
    g.circle(5.5, 5.5, 3.0, K)
    g.circle(5.5, 5.5, 2.0, W)
    g.circle(5.5, 5.5, 1.0, K)
    g.pts([(5, 5)], Pk)

def gl_wind(g):
    K, W, Gn = hx('29321f'), hx('eee4c8'), hx('8bb26a')
    g.circle(5.5, 5.5, 5.5, K)
    # spiral
    px = set()
    for k in range(0, 330):
        t = k / 330 * 2.4 * 2 * math.pi
        r = 0.9 + t * 0.62
        x, y = 5.5 + r * math.cos(t), 5.5 + r * math.sin(t)
        px.add((int(math.floor(x)), int(math.floor(y))))
    for p in px:
        g.px(*p, W)
    g.pts([(2, 9), (3, 10), (4, 10), (8, 10), (9, 9)], Gn)

def banner(sect):
    blk = Image.open(SRC + 'block/sect_banner_%s.png' % sect).convert('RGBA')
    from collections import Counter
    cs = Counter(blk.getpixel((x, y))[:3] for x in range(4, 28) for y in range(38, 52)).most_common(3)
    field = cs[0][0]
    trim = blk.getpixel((1, 30))[:3]
    pat = cs[2][0] if cs[2][0] != trim else cs[1][0]
    if cs[1][0] == trim:
        pat = cs[2][0]
    a = new()
    ys, xs = np.mgrid[0:32, 0:32]
    OL = lerp(field, hx('120c1d'), 0.82)
    # cloth silhouette with a swallow tail
    cloth = rect_mask(5, 4, 26, 27)
    tail = poly_mask([(5, 28), (9, 28), (10, 29), (13, 29), (15, 24), (16, 24), (17, 24), (18, 29), (21, 29), (22, 28), (26, 28)])
    cloth = cloth | (poly_mask([(5, 28), (26, 28), (26, 30), (21, 30), (18, 30), (16, 25), (13, 30), (10, 30), (5, 30)]) & ~poly_mask([(13, 30), (16, 25), (18, 30)]))
    notch = poly_mask([(12, 31), (15, 25), (16, 25), (19, 31)])
    cloth &= ~notch
    cloth[26:, :] &= cloth[26:, :]
    # field with a faint diamond lattice, lit on the left, shaded on the right
    paint(a, cloth, field)
    lat = cloth & (((xs + ys) % 4 == 0) & ((xs - ys) % 4 == 0))
    paint(a, lat, lerp(field, pat, 0.7))
    paint(a, cloth & (xs == 6) & (ys > 5), lerp(field, (255, 255, 255), 0.18))
    paint(a, cloth & (xs >= 24) & (ys > 5), lerp(field, (0, 0, 0), 0.2))
    # trim: side borders and the band under the rod
    paint(a, cloth & ((xs <= 6) | (xs >= 25)) & (ys > 5) & (ys < 27), trim)
    paint(a, cloth & (xs == 5), lerp(trim, (255, 255, 255), 0.25))
    paint(a, cloth & (xs == 6) & (ys > 5), lerp(trim, (255, 255, 255), 0.25))
    paint(a, cloth & (xs >= 25) & (ys > 5) & (ys < 27), lerp(trim, (0, 0, 0), 0.22))
    paint(a, cloth & (ys >= 4) & (ys <= 5), trim)
    paint(a, cloth & (ys == 5), lerp(trim, (0, 0, 0), 0.18))
    # tail edge trim following the swallow tail
    tailzone = cloth & (ys >= 26)
    paint(a, tailzone, trim)
    paint(a, tailzone & (ys == 26) & (xs > 6) & (xs < 25), lerp(trim, (255, 255, 255), 0.2))
    # gold end tips on the tails
    for x, y in ((5, 29), (26, 29), (6, 30), (25, 30)):
        put(a, x, y, hx('e6b446'))
    # three stripes under the emblem
    for y, (x0, x1) in ((22, (10, 21)), (24, (12, 19))):
        for x in range(x0, x1 + 1):
            put(a, x, y, trim)
        put(a, x0, y, lerp(trim, (255, 255, 255), 0.3))
    # emblem: gold ring and a 12 px glyph
    cx, cy = 16, 12
    ring = ell_mask(cx, cy, 8.5, 8.5)
    inner = ell_mask(cx, cy, 7.0, 7.0)
    gold = [hx('64401c'), hx('b4782c'), hx('e6b446'), hx('f4d57d'), hx('fffcd6')]
    for y, x in zip(*np.nonzero(ring & ~inner)):
        lit = (x + 0.5 - cx) * -0.7 + (y + 0.5 - cy) * -0.7
        put(a, x, y, gold[4] if lit > 3.2 else gold[3] if lit > 1.4 else gold[2] if lit > -1.5 else gold[1] if lit > -3.5 else gold[0])
    gl = glyph(sect)
    disc = DISC.get(sect)
    for y, x in zip(*np.nonzero(inner)):
        if disc:
            put(a, x, y, disc)
        else:
            put(a, x, y, a[y, x][:3])
    ox, oy = cx - 6, cy - 6
    for gy in range(12):
        for gx in range(12):
            p = gl.getpixel((gx, gy))
            x, y = ox + gx, oy + gy
            if p[3] and inner[y, x]:
                put(a, x, y, p[:3])
    # rod with gold knobs
    rod = rect_mask(3, 1, 28, 3)
    paint(a, rod, hx('aa7832'))
    paint(a, rod & (ys == 1), hx('ffe696'))
    paint(a, rod & (ys == 3), hx('462c18'))
    for kx in (2, 29):
        for yy in range(0, 5):
            put(a, kx, yy, hx('e6b446') if yy not in (0, 4) else hx('b4782c'))
    put(a, 2, 1, hx('fffcd6')); put(a, 2, 2, hx('f4d57d'))
    put(a, 3, 0, hx('aa7832')); put(a, 28, 0, hx('aa7832'))
    outline(a, OL)
    return a

DISC = {
    'bagua': None, 'bloodmoon': None, 'cauldron': hx('715331'), 'dragon': None, 'evergreen': None, 'frost': hx('639cda'),
    'furnace': hx('903926'), 'ironmountain': hx('5b5a58'), 'phoenix': None, 'poison': hx('9147b5'),
    'soul': hx('5a98ba'), 'starpalace': hx('2e2f7f'), 'sword': hx('8495a2'), 'taijisword': hx('66666c'),
    'thunder': hx('53419c'), 'vajra': hx('84622e'), 'verdant': hx('40864a'), 'wind': hx('76965a'),
}

# ------------------------------------------------------------------ the items
def build():
    items = {}
    # ingots
    items['cold_iron_ingot'] = ingot([hx('2c3946'), hx('4d5f72'), hx('7089a2'), hx('9fb7cc'), hx('cfe0ee'), hx('f4faff')], hx('18212b'), style_cold, 11)
    items['gold_essence_copper_ingot'] = ingot([hx('5a2c18'), hx('8a4a26'), hx('c8783a'), hx('e89a52'), hx('f8c890'), hx('fff0cc')], hx('3a1c0c'), style_copper, 12)
    items['meteorite_steel_ingot'] = ingot([hx('15131d'), hx('272433'), hx('3d394d'), hx('5a5470'), hx('7e7898'), hx('b4aed0')], hx('0c0b12'), style_meteor, 13)
    items['spirit_steel_ingot'] = ingot([hx('4a5866'), hx('7a8a9a'), hx('a8b6c4'), hx('d0dae4'), hx('eaf1f6'), hx('ffffff')], hx('1c3a48'), style_spirit, 14)
    items['raw_cold_iron'] = raw_cold_iron()
    items['jade'] = jade()
    Rg = [hx('346049'), hx('549a75'), hx('74d6a2'), hx('86edbb'), hx('c7efda'), hx('f2fff8')]
    Rb = [hx('485769'), hx('728ca8'), hx('9fc2ea'), hx('b8e0f6'), hx('d9e7f7'), hx('f6fbff')]
    gold = [None, hx('8a5a10'), hx('c8901e'), hx('e8c860'), hx('fff0a8')]
    items['jade_silk'] = bolt(Rg, [None, hx('2a5a44'), hx('3d8060'), hx('56a67c')], gold, hx('1a2b22'), True, 1)
    items['silk_cloth'] = bolt(Rb, [None, hx('3c4a66'), hx('56688c'), hx('7088b0')], gold, hx('1c2330'), False, 2)
    items['cotton_seeds'] = cotton_seeds()
    # plain robes
    items['cotton_robe'] = robe(dict(
        body=[hx('faf8f0'), hx('e8e2ce'), hx('d5d0be'), hx('bab5a5')], cuff=[hx('d0b890'), hx('b09670'), hx('96785a')],
        sash=[hx('b09670'), hx('96785a'), hx('6e5640')], collar=[hx('fffde7'), hx('d0b890'), hx('96785a')],
        hem=[hx('b09670'), hx('96785a')], inner=[hx('fffde7'), hx('d0c0a9')]))
    items['silk_robe'] = robe(dict(
        body=[hx('8fb6f0'), hx('628cce'), hx('5a81be'), hx('4e70a5')], cuff=[hx('f0d070'), hx('deb850'), hx('b08e30')],
        sash=[hx('f4ecd4'), hx('eee2c4'), hx('c8b890')], collar=[hx('ecf2fc'), hx('deb850'), hx('3a5688')],
        hem=[hx('deb850'), hx('b08e30')], inner=[hx('ecf2fc'), hx('c0d0e8')]))
    items['jade_silk_robe'] = robe(dict(
        body=[hx('a8f4c8'), hx('74d2a0'), hx('6bc193'), hx('5da880')], cuff=[hx('f6d878'), hx('eccc60'), hx('c0a030')],
        sash=[hx('4a9a74'), hx('347c5e'), hx('233f30')], collar=[hx('ecfcf2'), hx('eccc60'), hx('347c5e')],
        hem=[hx('eccc60'), hx('c0a030')], inner=[hx('ecfcf2'), hx('b8e0c8')]))
    # residence tokens
    items['residence_base_0'] = wood_base()
    items['residence_base_1'] = jade_base()
    items['residence_base_2'] = gold_base()
    for i in range(16):
        items['residence_needle_%d' % i] = needle(i)
    for s in SECTS:
        if os.path.exists(SRC + 'item/sect_banner_%s.png' % s):
            items['sect_banner_' + s] = banner(s)
    return items

def contact(items, path):
    S = 4
    names = sorted(items)
    cols = 6
    cw, ch = 32 * S + 16 * S + 24, 32 * S + 26
    rows = (len(names) + cols - 1) // cols
    W = Image.new('RGBA', (cols * cw, rows * ch), (112, 112, 112, 255))
    d = ImageDraw.Draw(W)
    f = ImageFont.load_default()
    base1 = Image.fromarray(items['residence_base_1'], 'RGBA')
    old_base1 = Image.open(SRC + 'item/residence_base_1.png').convert('RGBA')
    for k, n in enumerate(names):
        x0, y0 = (k % cols) * cw + 6, (k // cols) * ch + 4
        new_im = Image.fromarray(items[n], 'RGBA')
        old = Image.open(SRC + 'item/%s.png' % n).convert('RGBA')
        if 'needle' in n:
            c = base1.copy(); c.alpha_composite(new_im); new_im = c
            o = old_base1.copy(); o.alpha_composite(old); old = o
        W.alpha_composite(new_im.resize((32 * S, 32 * S), Image.NEAREST), (x0, y0))
        W.alpha_composite(old.resize((16 * S, 16 * S), Image.NEAREST), (x0 + 32 * S + 8, y0))
        d.text((x0, y0 + 32 * S + 4), n, fill=(255, 255, 255, 255), font=f)
    W.convert('RGB').save(path)

if __name__ == '__main__':
    items = build()
    for n, a in items.items():
        assert a.shape == (32, 32, 4)
        Image.fromarray(a, 'RGBA').save(os.path.join(OUT, n + '.png'))
    contact(items, os.path.join(HERE, 'contact_missing32.png'))
    print(len(items), 'icons written to', OUT)
