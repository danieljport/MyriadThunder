"""Wave 3 (realm jumping) art: the challenge button icon, the honest-odds bar, the Heaven-Defying banner, the chronicle icon,
the realm-pressure haze, the Blood Essence aura swirl and the talisman burst particle. All drawn in code, deterministic."""
import math
from PIL import Image
from .ids import *
from .pix import mask, bevel, outline, flat, over, glow, soft
from .particles import glowsprite
from . import aura as A

GOLD = custom('#fff3c0', '#e6b73c', '#5a3c10', '#ffffff', '#ffd76a')


def challenge(n):
    """A figure stepping up past a bar: a gold up-arrow of three chevrons."""
    def fn(u):
        u.poly([(0.5, 0.06), (0.9, 0.46), (0.68, 0.46), (0.68, 0.62), (0.32, 0.62), (0.32, 0.46), (0.1, 0.46)])
        u.rect(0.32, 0.7, 0.68, 0.8)
        u.rect(0.32, 0.88, 0.68, 0.96)
    m = mask(n, fn)
    return outline(bevel(m, GOLD), RAMP['fire']['o'])


def chronicle(n):
    """A scroll with a star: the line the chronicle keeps of a win above your realm."""
    def fn(u):
        u.rrect(0.2, 0.1, 0.8, 0.9, 0.05)
    page = mask(n, fn)
    r = {'l': (246, 236, 208), 'm': (224, 206, 160), 'd': (190, 168, 120), 's': (110, 84, 50), 'r': (255, 250, 232), 'g': (255, 240, 190), 'o': (60, 40, 24)}
    im = outline(bevel(page, r), r['o'])
    star = mask(n, lambda u: u.star(0.5, 0.5, 0.26, 0.11, 5))
    return over(im, flat(star, GOLD['m']))


def odds_bar():
    """128 x 8: green at the left to red at the right, with a gold tick every tenth."""
    im = Image.new('RGBA', (128, 8)); p = im.load()
    for x in range(128):
        t = x / 127
        c = mix((70, 190, 90), (225, 200, 70), min(1, t * 2)) if t < 0.5 else mix((225, 200, 70), (205, 60, 50), (t - 0.5) * 2)
        for y in range(8):
            k = 1.15 if y < 2 else (0.7 if y > 5 else 1.0)
            p[x, y] = shade(c, k) + (255,)
    for i in range(11):
        x = min(127, round(i * 12.7))
        for y in range(8): p[x, y] = GOLD['l'] + (255,)
    for x in range(128):
        p[x, 0] = shade(p[x, 0][:3], 0.55) + (255,); p[x, 7] = shade(p[x, 7][:3], 0.45) + (255,)
    return im


def banner():
    """128 x 32: a dark ribbon with a gold rising-sun fan, for the Heaven-Defying encounter."""
    im = Image.new('RGBA', (128, 32), (0, 0, 0, 0)); p = im.load()
    for y in range(32):
        for x in range(128):
            edge = min(x, 127 - x)
            if edge < 3 and (y < 4 or y > 27 - 0) and False: continue
            t = abs(y - 15.5) / 15.5
            p[x, y] = mix((34, 18, 46), (84, 40, 90), 1 - t) + (235,)
    for x in range(128):
        for y in (0, 1, 30, 31): p[x, y] = GOLD['m'] + (255,)
        for y in (3, 28): p[x, y] = GOLD['d'] + (255,)
    cx, cy = 64, 16
    for y in range(32):
        for x in range(128):
            dx, dy = x - cx, (y - cy) * 1.6
            r = math.hypot(dx, dy); th = math.atan2(dy, dx)
            if r < 7: p[x, y] = GOLD['l'] + (255,)
            elif r < 9: p[x, y] = GOLD['m'] + (255,)
            elif r < 26 and int((th + math.pi) / (math.pi / 12)) % 2 == 0: p[x, y] = mix(GOLD['m'], GOLD['d'], (r - 9) / 17) + (255,)
    return im


def haze():
    """128 x 128 violet vignette, alpha 0 at the middle to 60 at the edge, for the HUD when realm pressure passes 30%."""
    n = 128
    im = Image.new('RGBA', (n, n)); p = im.load()
    for y in range(n):
        for x in range(n):
            r = max(abs(x - 63.5), abs(y - 63.5)) / 63.5
            r = min(1.0, math.hypot(x - 63.5, y - 63.5) / 90.0 * 0.5 + r * 0.5)
            a = max(0.0, (r - 0.45) / 0.55) ** 1.6
            p[x, y] = (96, 40, 150, int(round(60 * min(1, a))))
    return im


def blood_aura():
    """The Blood Essence swirl, 64 x 64, in the style of the element auras: red, spiralling."""
    r = RAMP['fire']; ns = A.make(404)
    def f(x, y):
        dx, dy = (x - 31.5) / 32, (y - 31.5) / 32
        rad = math.hypot(dx, dy); th = math.atan2(dy, dx)
        v = 0.5 + 0.5 * math.sin(th * 3 + rad * 9 + 3 * A.fbm(ns, x / 12, y / 12))
        return A.smooth(0.35, 0.85, v) * (1 - 0.5 * rad), 1 - rad
    return A.paint({'g': (150, 20, 24), 'l': (255, 110, 90)}, f)


def burst_frames():
    """Four 16 px frames of a ring of sparks widening, gold, for the sect talisman burst."""
    out = []
    for k in range(4):
        rr = 0.16 + 0.1 * k
        def fn(u):
            for i in range(8):
                a = math.radians(i * 45 + 22 * k)
                u.ell(0.5 + rr * math.cos(a), 0.5 + rr * math.sin(a), 0.07 if k < 3 else 0.05)
            u.ell(0.5, 0.5, 0.1 if k < 2 else 0.05)
        out.append(glowsprite(16, fn, GOLD, halo=0.6))
    return out


def write_all(save, write_json):
    n = 0
    for s in (16, 32):
        save(challenge(s), f'gui/jump{"" if s == 16 else "32"}/challenge')
        save(chronicle(s), f'gui/jump{"" if s == 16 else "32"}/chronicle'); n += 2
    save(odds_bar(), 'gui/jump/odds_bar')
    save(banner(), 'gui/jump/heaven_banner')
    save(haze(), 'gui/jump/pressure_haze')
    save(blood_aura(), 'entity/aura/blood_essence'); n += 4
    for i, f in enumerate(burst_frames()): save(f, f'particle/fx_talisman_burst_{i}'); n += 1
    write_json('particles/fx_talisman_burst.json', {"textures": [f"myriadthunder:fx_talisman_burst_{i}" for i in range(4)]})
    return n
