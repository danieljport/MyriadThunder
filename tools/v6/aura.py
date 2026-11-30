"""Player aura overlays, 64 x 64 and translucent (alpha 30 to 90): one per element and one per physique rarity.
They are procedural noise patterns tinted with the element ramps, so they tile and never carry painted art."""
import math, random
from PIL import Image
from .ids import *

N = 64


class Noise:
    """Smooth value noise on a wrapping grid, deterministic from a seed."""
    def __init__(self, seed, cells):
        r = random.Random(seed); self.c = cells
        self.g = [[r.random() for _ in range(cells)] for _ in range(cells)]
    def at(self, x, y):
        c = self.c
        x, y = x % c, y % c
        x0, y0 = int(x), int(y); fx, fy = x - x0, y - y0
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy)
        g = self.g; x1, y1 = (x0 + 1) % c, (y0 + 1) % c
        a = g[y0][x0] * (1 - fx) + g[y0][x1] * fx; b = g[y1][x0] * (1 - fx) + g[y1][x1] * fx
        return a * (1 - fy) + b * fy


def fbm(ns, x, y):
    return 0.55 * ns[0].at(x, y) + 0.3 * ns[1].at(x * 2, y * 2) + 0.15 * ns[2].at(x * 4, y * 4)


def make(seed): return [Noise(seed, 4), Noise(seed + 1, 8), Noise(seed + 2, 16)]


def paint(r, f):
    """f(x, y) -> (v, t): v 0 to 1 sets alpha 30 to 90, t 0 to 1 mixes the mid colour toward the light one."""
    im = Image.new('RGBA', (N, N)); px = im.load()
    for y in range(N):
        for x in range(N):
            v, t = f(x, y)
            v = max(0.0, min(1.0, v)); t = max(0.0, min(1.0, t))
            px[x, y] = mix(r['g'], r['l'], t) + (int(round(30 + 60 * v)),)
    return im


def smooth(a, b, v): t = max(0.0, min(1.0, (v - a) / (b - a))); return t * t * (3 - 2 * t)


def aura(el):
    r = RAMP[el]; ns = make(sum(map(ord, el)) * 7)
    rng = random.Random(sum(map(ord, el)))
    if el == 'fire':
        return paint(r, lambda x, y: (smooth(0.35, 0.8, fbm(ns, x / 16, y / 5 + 0.6 * math.sin(x / 7))) * (0.4 + 0.6 * (1 - y / N)), 1 - y / N))
    if el == 'water':
        return paint(r, lambda x, y: (0.5 + 0.5 * math.sin((y + 9 * fbm(ns, x / 16, y / 16)) * 0.55), fbm(ns, x / 8, y / 8)))
    if el == 'wind':
        return paint(r, lambda x, y: (smooth(0.4, 0.75, fbm(ns, x / 5, y / 18)), fbm(ns, x / 10, y / 10)))
    if el == 'earth':
        return paint(r, lambda x, y: (smooth(0.3, 0.8, fbm(ns, (x // 4) * 4 / 16, (y // 4) * 4 / 16)), ((x // 4 + y // 4) % 3) / 2))
    if el == 'ice':
        return paint(r, lambda x, y: (smooth(0.45, 0.8, fbm(ns, x / 7 + y / 20, y / 7 - x / 20)) * 0.8, 0.6 + 0.4 * fbm(ns, x / 6, y / 6)))
    base = lambda x, y: 0.25 * fbm(ns, x / 12, y / 12)
    im = paint(r, lambda x, y: (base(x, y), 0.3))
    px = im.load()
    if el == 'wood':
        for _ in range(9):
            cx, cy = rng.randrange(N), rng.randrange(N)
            for k in range(-3, 4):
                for w in range(-(3 - abs(k)) // 2, (3 - abs(k)) // 2 + 1):
                    x, y = (cx + k + w) % N, (cy + k - w) % N
                    px[x, y] = mix(r['m'], r['l'], 0.4) + (86,)
    elif el == 'metal':
        for _ in range(14):
            cx, cy = rng.randrange(N), rng.randrange(N)
            for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
                px[(cx + dx) % N, (cy + dy) % N] = r['l'] + (90 if (dx, dy) == (0, 0) else 62,)
    elif el == 'lightning':
        for _ in range(4):
            x, y = rng.randrange(N), 0
            while y < N:
                px[x % N, y] = r['l'] + (90,)
                x += rng.choice((-1, 0, 1)); y += 1
                if rng.random() < 0.04:
                    px[(x + 1) % N, min(N - 1, y)] = r['g'] + (70,)
    return im


RARITY_COL = {'common': '#b9bbd6', 'uncommon': '#7fd8b0', 'rare': '#6cb8ff', 'legendary': '#f2c76b'}


def rarity_layer(name):
    c = hx(RARITY_COL[name])
    r = custom(mixhex(RARITY_COL[name], '#ffffff', 0.7), RARITY_COL[name], mixhex(RARITY_COL[name], '#101020', 0.6))
    ns = make(sum(map(ord, name)) * 3); rng = random.Random(len(name))
    spark = {'common': 0, 'uncommon': 4, 'rare': 8, 'legendary': 16}[name]
    im = paint(r, lambda x, y: (0.15 + 0.4 * fbm(ns, x / 12, y / 12) + 0.3 * math.sin(y / N * math.pi), 0.25 + 0.3 * fbm(ns, x / 6, y / 6)))
    px = im.load()
    for _ in range(spark):
        cx, cy = rng.randrange(N), rng.randrange(N)
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            px[(cx + dx) % N, (cy + dy) % N] = r['l'] + (90 if (dx, dy) == (0, 0) else 64,)
    return im


def mixhex(a, b, t): return '#%02x%02x%02x' % mix(hx(a), hx(b), t)


def write_all(save):
    n = 0
    for el in ELEMENTS: save(aura(el), f'entity/aura/{el}'); n += 1
    for name in RARITY_COL: save(rarity_layer(name), f'entity/aura/rarity_{name}'); n += 1
    return n
