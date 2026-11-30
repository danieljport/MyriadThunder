"""Particle sprites: glowing 8 and 16 px frame sets, one aura and one impact per element, five combo bursts, the Taiji swirl, qi deviation, sea swirl and soul halo."""
import math, random
from PIL import Image, ImageFilter
from .ids import *
from .pix import soft, mix, rot
from .icons import bez, c_wildfire, c_magma, c_ironmountain, c_mercury, c_springrain


def glowsprite(size, fn, r, blur=None, halo=0.7, mult=1.0):
    core = soft(size, fn)
    b = core.filter(ImageFilter.GaussianBlur(blur if blur is not None else max(0.6, size / 12)))
    out = Image.new('RGBA', (size, size))
    op, cp, bp = out.load(), core.load(), b.load()
    for y in range(size):
        for x in range(size):
            c = cp[x, y] / 255
            h = min(1.0, bp[x, y] / 255 * 1.7)
            a = max(c, h * halo) * mult
            if a <= 0.02: op[x, y] = (0, 0, 0, 0); continue
            col = mix(mix(r['m'], r['g'], min(1, h)), r['l'], min(1, c * 1.15))
            op[x, y] = col + (int(min(1, a) * 255),)
    return out


# ------------------------------------------------------------------ auras (8 px, 4 frames): a mote in the shape of the element
def mote(el, s):
    def fire(u): u.poly(bez((0.5, 0.5 - 0.42 * s), (0.5 - 0.3 * s, 0.5 + 0.05 * s), (0.5, 0.5 + 0.38 * s)) + bez((0.5, 0.5 + 0.38 * s), (0.5 + 0.3 * s, 0.5 + 0.05 * s), (0.5, 0.5 - 0.42 * s)))
    def water(u): u.poly(bez((0.5, 0.5 - 0.4 * s), (0.5 - 0.34 * s, 0.5 + 0.1 * s), (0.5, 0.5 + 0.36 * s)) + bez((0.5, 0.5 + 0.36 * s), (0.5 + 0.34 * s, 0.5 + 0.1 * s), (0.5, 0.5 - 0.4 * s)))
    def wood(u): u.poly(rot([(0.5, 0.5 - 0.4 * s), (0.5 + 0.2 * s, 0.5), (0.5, 0.5 + 0.4 * s), (0.5 - 0.2 * s, 0.5)], 35, 0.5, 0.5))
    def metal(u): u.poly([(0.5, 0.5 - 0.4 * s), (0.5 + 0.25 * s, 0.5), (0.5, 0.5 + 0.4 * s), (0.5 - 0.25 * s, 0.5)])
    def earth(u): u.rect(0.5 - 0.22 * s, 0.5 - 0.2 * s, 0.5 + 0.22 * s, 0.5 + 0.2 * s)
    def lightning(u): u.poly([(0.56, 0.5 - 0.42 * s), (0.5 - 0.2 * s, 0.5 + 0.04), (0.5, 0.5 + 0.04), (0.44, 0.5 + 0.42 * s), (0.5 + 0.24 * s, 0.5 - 0.06), (0.5, 0.5 - 0.06)])
    def wind(u): u.arc(0.5, 0.5, 0.26 * s, 30, 330, 0.12)
    def ice(u): u.line([(0.5, 0.5 - 0.4 * s), (0.5, 0.5 + 0.4 * s)], 0.14); u.line([(0.5 - 0.4 * s, 0.5), (0.5 + 0.4 * s, 0.5)], 0.14)
    return {'fire': fire, 'water': water, 'wood': wood, 'metal': metal, 'earth': earth, 'lightning': lightning, 'wind': wind, 'ice': ice}[el]


AURA_SCALE = [0.85, 1.25, 1.5, 1.15]
AURA_ALPHA = [1.0, 1.0, 1.0, 1.0]


def aura_frames(el):
    return [glowsprite(8, mote(el, AURA_SCALE[i]), RAMP[el], blur=0.7, halo=0.55, mult=AURA_ALPHA[i]) for i in range(4)]


# ------------------------------------------------------------------ impacts (16 px, 5 frames)
IMPACT_ALPHA = [1.0, 1.0, 1.0, 0.9, 0.75]


def spikes(el, t):
    """The element's burst pattern at expansion t (0 to 1)."""
    r0, r1 = 0.17 + 0.15 * t, 0.28 + 0.08 * t
    def fn(u):
        if el == 'ice':
            for i in range(6):
                a = math.radians(i * 60 + 15); c, s = math.cos(a), math.sin(a)
                u.poly([(0.5 + r0 * c - 0.05 * s, 0.5 + r0 * s + 0.05 * c), (0.5 + (r1 + 0.06) * c, 0.5 + (r1 + 0.06) * s), (0.5 + r0 * c + 0.05 * s, 0.5 + r0 * s - 0.05 * c)])
        elif el == 'lightning':
            rnd = random.Random(7)
            for i in range(6):
                a = math.radians(i * 60 + rnd.randint(-10, 10)); pts = [(0.5, 0.5)]
                for k in range(1, 4):
                    rr = (r0 * 0.4 + (r1 + 0.06 - r0 * 0.4) * k / 3)
                    off = rnd.uniform(-0.07, 0.07)
                    pts.append((0.5 + rr * math.cos(a) - off * math.sin(a), 0.5 + rr * math.sin(a) + off * math.cos(a)))
                u.line(pts, 0.06)
        elif el == 'water':
            for i in range(8):
                a = math.radians(i * 45); u.ell(0.5 + (r0 + 0.08) * math.cos(a), 0.5 + (r0 + 0.08) * math.sin(a), 0.05 + 0.02 * (1 - t))
        elif el == 'wind':
            for i in range(3):
                u.arc(0.5, 0.5, 0.14 + 0.1 * i + 0.1 * t, i * 120, i * 120 + 150, 0.06)
        elif el == 'earth':
            for i in range(7):
                a = math.radians(i * 51 + 10); cx, cy = 0.5 + (r0 + 0.06) * math.cos(a), 0.5 + (r0 + 0.06) * math.sin(a)
                u.rect(cx - 0.05, cy - 0.05, cx + 0.05, cy + 0.05)
        elif el == 'wood':
            for i in range(6):
                a = math.radians(i * 60 + 30); cx, cy = 0.5 + (r0 + 0.07) * math.cos(a), 0.5 + (r0 + 0.07) * math.sin(a)
                u.poly(rot([(cx, cy - 0.08), (cx + 0.04, cy), (cx, cy + 0.08), (cx - 0.04, cy)], math.degrees(a) + 90, cx, cy))
        elif el == 'metal':
            u.line([(0.22, 0.22), (0.78, 0.78)], 0.06); u.line([(0.78, 0.22), (0.22, 0.78)], 0.06)
        else:  # fire: tongues
            for i in range(8):
                a = math.radians(i * 45); c, s = math.cos(a), math.sin(a)
                u.poly([(0.5 + r0 * c - 0.06 * s, 0.5 + r0 * s + 0.06 * c), (0.5 + (r1 + 0.06) * c, 0.5 + (r1 + 0.06) * s), (0.5 + r0 * c + 0.06 * s, 0.5 + r0 * s - 0.06 * c)])
    return fn


def impact_frames(r, el, n=5, glyph=None, glyph_ramp=None):
    frames = []
    for i in range(n):
        t = i / (n - 1)
        def fn(u, t=t):
            if i == 0: u.star(0.5, 0.5, 0.34, 0.09, 4)
            else:
                rr = 0.1 + 0.26 * t
                u.ring(0.5, 0.5, rr, max(0.03, 0.1 - 0.07 * t))
            u.ell(0.5, 0.5, 0.12 * (1 - 0.6 * t))
            if i > 0: spikes(el, t)(u)
        f = glowsprite(16, fn, r, halo=0.65, mult=IMPACT_ALPHA[min(i, 4)] if n == 5 else max(0.7, 1.0 - 0.3 * max(0.0, (i - 2) / (n - 3))))
        if glyph is not None and 1 <= i <= n - 3:
            g = glowsprite(16, lambda u: glyph(u), glyph_ramp, halo=0.4, mult=0.9)
            small = g.resize((10, 10), Image.NEAREST)
            f.alpha_composite(small, (3, 3))
        frames.append(f)
    return frames


def combo_frames(name, a, b):
    glyph = {'wildfire': c_wildfire, 'magma': c_magma, 'ironmountain': c_ironmountain, 'mercury': c_mercury, 'springrain': c_springrain}[name]
    return impact_frames(RAMP[b], b, 6, glyph, RAMP[a])


# ------------------------------------------------------------------ the Taiji swirl (8 turns of a yin-yang), qi deviation, sea swirl, soul halo
def taiji_frame(k, size=16):
    ang = math.radians(k * 45)
    ca, sa = math.cos(ang), math.sin(ang)
    out = Image.new('RGBA', (size, size)); op = out.load()
    R = 0.38 * size; S = 4
    for y in range(size):
        for x in range(size):
            acc = [0, 0, 0, 0]
            for sy in range(S):
                for sx in range(S):
                    px = x + (sx + 0.5) / S - size / 2; py = y + (sy + 0.5) / S - size / 2
                    qx, qy = px * ca + py * sa, -px * sa + py * ca
                    d = math.hypot(qx, qy)
                    if d > R + 1.0: continue
                    if d > R:
                        if d <= R + 1.0: acc[0] += 232; acc[1] += 190; acc[2] += 100; acc[3] += 140
                        continue
                    white = (qx < 0 and math.hypot(qx, qy - R / 2) > R / 2) or math.hypot(qx, qy + R / 2) <= R / 2
                    if math.hypot(qx, qy + R / 2) <= R / 6: white = False
                    if math.hypot(qx, qy - R / 2) <= R / 6: white = True
                    c = (246, 242, 232) if white else (34, 30, 52)
                    acc[0] += c[0]; acc[1] += c[1]; acc[2] += c[2]; acc[3] += 235
            n = S * S
            if acc[3]:
                cnt = acc[3] / 235 if acc[3] else 1
                op[x, y] = (acc[0] // max(1, round(acc[3] / 140 if acc[0] and acc[3] < 200 else cnt)), acc[1] // max(1, round(acc[3] / 140 if acc[0] and acc[3] < 200 else cnt)), acc[2] // max(1, round(acc[3] / 140 if acc[0] and acc[3] < 200 else cnt)), min(255, acc[3] // n))
    return out


def deviation_frames():
    frames = []
    for k in range(4):
        rnd = random.Random(40 + k)
        def fn(u):
            for i in range(7):
                a = rnd.uniform(0, 6.283); pts = [(0.5, 0.5)]
                for j in range(1, 4):
                    rr = 0.12 * j + rnd.uniform(0, 0.08)
                    pts.append((0.5 + rr * math.cos(a + rnd.uniform(-0.4, 0.4)), 0.5 + rr * math.sin(a + rnd.uniform(-0.4, 0.4))))
                u.line(pts, 0.07)
            u.ell(0.5, 0.5, 0.1)
        frames.append(glowsprite(16, fn, RAMP['deviation'], halo=0.6, mult=[1, 0.9, 0.8, 0.6][k]))
    return frames


def sea_frames():
    r = RAMP['fire']
    frames = []
    for k in range(6):
        turns = 0.9 + 0.22 * k; rmax = 0.2 + 0.04 * k; arms = 1
        def fn(u):
            for arm in range(arms):
                off = arm * math.pi
                pts = [(0.5 + rmax * (t / 24) * math.cos(off + turns * 2 * math.pi * t / 24), 0.5 + rmax * (t / 24) * math.sin(off + turns * 2 * math.pi * t / 24)) for t in range(25)]
                u.line(pts, 0.075)
            u.ell(0.5, 0.5, 0.05)
        frames.append(glowsprite(16, fn, r, halo=0.6))
    return frames


def soul_frames():
    r = custom('#f2eeff', '#a899f5', '#3a2c7a', '#ffffff', '#c8bcff')
    frames = []
    for k in range(4):
        def fn(u):
            u.ring(0.5, 0.5, 0.36, 0.05)
            for i in range(6):
                a = math.radians(i * 60 + k * 15)
                u.ell(0.5 + 0.36 * math.cos(a), 0.5 + 0.36 * math.sin(a), 0.07)
        frames.append(glowsprite(16, fn, r, halo=0.6))
    return frames


def write_all(save, write_json):
    ids, n = [], 0
    def put(pid, frames):
        nonlocal n
        for i, f in enumerate(frames): save(f, f'particle/{pid}_{i}'); n += 1
        write_json(f'particles/{pid}.json', {"textures": [f"myriadthunder:{pid}_{i}" for i in range(len(frames))]})
        ids.append(pid)
    for el in ELEMENTS:
        put(f'fx_{el}_aura', aura_frames(el))
        put(f'fx_{el}_impact', impact_frames(RAMP[el], el))
    for name, a, b in COMBOS: put(f'fx_combo_{name}', combo_frames(name, a, b))
    put('fx_taiji', [taiji_frame(k) for k in range(8)])
    put('fx_qi_deviation', deviation_frames())
    put('fx_sea_swirl', sea_frames())
    put('fx_soul_halo', soul_frames())
    return ids, n
