"""The eighteen signature ability icons (gui/ability/sig_<sect>.png, 32 px): the sect's colour tile with a gold rim and one glyph
for what the ability does. Same recipe as the combo icons, so they sit with the other ability icons on the bar."""
import math
from PIL import ImageChops
from .ids import *
from .pix import mask, bevel, outline, flat, over, glow
from .icons import bez, glyph_layer

GOLD = {'l': (255, 240, 170), 'm': (240, 190, 80), 'd': (190, 130, 50), 's': (110, 70, 30), 'r': (255, 250, 210)}


def pts(f, n=24): return [f(i / n) for i in range(n + 1)]


def g_thunder(u):          # a bolt from a cloud
    u.poly([(0.56, 0.22), (0.3, 0.56), (0.47, 0.56), (0.36, 0.9), (0.72, 0.46), (0.54, 0.46), (0.68, 0.22)])
    u.ell(0.35, 0.2, 0.12, 0.08); u.ell(0.52, 0.16, 0.14, 0.1); u.ell(0.68, 0.2, 0.12, 0.08)

def g_furnace(u):          # a burst of pill flame over a small bowl
    u.poly(bez((0.5, 0.1), (0.14, 0.5), (0.5, 0.72)) + bez((0.5, 0.72), (0.86, 0.5), (0.5, 0.1)))
    u.poly([(0.24, 0.76), (0.76, 0.76), (0.66, 0.9), (0.34, 0.9)])

def g_sword(u):            # swords falling, tips down
    for x, top in ((0.28, 0.14), (0.5, 0.06), (0.72, 0.18)):
        u.poly([(x - 0.045, top), (x + 0.045, top), (x + 0.045, top + 0.5), (x, top + 0.66), (x - 0.045, top + 0.5)])
        u.rect(x - 0.1, top + 0.5, x + 0.1, top + 0.55, 255)

def g_frost(u):            # an ice prism with cold rays
    u.poly([(0.5, 0.1), (0.78, 0.34), (0.78, 0.7), (0.5, 0.92), (0.22, 0.7), (0.22, 0.34)])
    u.poly([(0.5, 0.26), (0.62, 0.38), (0.62, 0.66), (0.5, 0.78), (0.38, 0.66), (0.38, 0.38)], 0)
    u.line([(0.5, 0.36), (0.5, 0.68)], 0.06)

def g_verdant(u):          # a blossom
    for i in range(5):
        a = math.radians(-90 + i * 72)
        u.ell(0.5 + 0.2 * math.cos(a), 0.5 + 0.2 * math.sin(a), 0.14)
    u.ell(0.5, 0.5, 0.09, fill=0)
    u.ell(0.5, 0.5, 0.05)

def g_ironmountain(u):     # a mountain with a fist-sized crack
    u.poly([(0.08, 0.84), (0.36, 0.28), (0.5, 0.5), (0.64, 0.2), (0.92, 0.84)])
    u.line([(0.64, 0.3), (0.58, 0.5), (0.66, 0.62), (0.6, 0.82)], 0.05, 0)

def g_bloodmoon(u):        # a crescent with a drop
    u.ell(0.5, 0.46, 0.34); u.ell(0.62, 0.4, 0.3, fill=0)
    u.poly(bez((0.5, 0.64), (0.4, 0.82), (0.5, 0.92)) + bez((0.5, 0.92), (0.6, 0.82), (0.5, 0.64)))

def g_poison(u):           # a mist of three clouds and a drop
    u.ell(0.34, 0.5, 0.2, 0.14); u.ell(0.6, 0.44, 0.24, 0.16); u.ell(0.5, 0.62, 0.3, 0.14)
    for x in (0.3, 0.5, 0.7): u.ell(x, 0.84, 0.045, 0.06, 255)

def g_soul(u):             # a bell
    u.poly(bez((0.24, 0.72), (0.26, 0.18), (0.5, 0.18)) + bez((0.5, 0.18), (0.74, 0.18), (0.76, 0.72)))
    u.rect(0.18, 0.7, 0.82, 0.78); u.ell(0.5, 0.88, 0.07); u.rect(0.46, 0.08, 0.54, 0.18)

def g_wind(u):             # three curling gusts
    u.arc(0.42, 0.34, 0.2, 200, 440, 0.07); u.line([(0.14, 0.34), (0.42, 0.34)], 0.07)
    u.arc(0.56, 0.62, 0.18, 190, 430, 0.07); u.line([(0.2, 0.62), (0.56, 0.62)], 0.07)
    u.line([(0.3, 0.84), (0.7, 0.84)], 0.07)

def g_vajra(u):            # a vajra: a rod with four prongs at each end
    u.line([(0.5, 0.3), (0.5, 0.7)], 0.1); u.ell(0.5, 0.5, 0.1)
    for y, s in ((0.3, -1), (0.7, 1)):
        for dx in (-0.2, -0.07, 0.07, 0.2):
            u.line([(0.5 + dx * 0.4, y), (0.5 + dx, y + s * 0.18)], 0.05)
        u.line([(0.5, y), (0.5, y + s * 0.2)], 0.05)

def g_cauldron(u):         # a three-legged cauldron
    u.ell(0.5, 0.5, 0.32, 0.26); u.rect(0.16, 0.34, 0.84, 0.42)
    u.rect(0.24, 0.66, 0.32, 0.9); u.rect(0.68, 0.66, 0.76, 0.9); u.rect(0.46, 0.7, 0.54, 0.9)
    u.rect(0.36, 0.18, 0.64, 0.3)

def g_bagua(u):            # an octagon with the heaven trigram
    pts8 = [(0.5 + 0.44 * math.cos(math.radians(22.5 + 45 * i)), 0.5 + 0.44 * math.sin(math.radians(22.5 + 45 * i))) for i in range(8)]
    u.poly(pts8)
    u.poly([(0.5 + 0.34 * math.cos(math.radians(22.5 + 45 * i)), 0.5 + 0.34 * math.sin(math.radians(22.5 + 45 * i))) for i in range(8)], 0)
    for y, gap in ((0.34, False), (0.5, True), (0.66, False)):
        if gap: u.rect(0.3, y - 0.035, 0.46, y + 0.035); u.rect(0.54, y - 0.035, 0.7, y + 0.035)
        else: u.rect(0.3, y - 0.035, 0.7, y + 0.035)

def g_evergreen(u):        # a tree whose leaves fall
    u.rect(0.46, 0.5, 0.54, 0.9); u.ell(0.4, 0.38, 0.2, 0.18); u.ell(0.6, 0.34, 0.2, 0.18); u.ell(0.5, 0.22, 0.17, 0.13)
    u.ell(0.76, 0.76, 0.06, 0.035); u.ell(0.24, 0.84, 0.06, 0.035)

def g_starpalace(u):       # a star with a trail
    u.star(0.6, 0.4, 0.28, 0.12, 5)
    u.poly([(0.36, 0.6), (0.44, 0.64), (0.12, 0.92)]); u.poly([(0.3, 0.46), (0.38, 0.5), (0.1, 0.62)])

def g_taijisword(u):       # yin and yang with a sword through it
    u.ell(0.5, 0.5, 0.38); u.ell(0.5, 0.5, 0.33, fill=0); u.pie(0.5, 0.5, 0.31, 90, 270); u.ell(0.5, 0.35, 0.15, 0.15); u.ell(0.5, 0.65, 0.15, 0.15, 0)
    u.ell(0.5, 0.35, 0.05, fill=0); u.ell(0.5, 0.65, 0.05)

def g_phoenix(u):          # a phoenix with spread wings
    u.poly([(0.5, 0.2), (0.57, 0.46), (0.5, 0.88), (0.43, 0.46)])
    u.poly(bez((0.5, 0.42), (0.2, 0.12), (0.06, 0.26)) + [(0.16, 0.4), (0.22, 0.52), (0.3, 0.56), (0.36, 0.66), (0.48, 0.6)])
    u.poly(bez((0.5, 0.42), (0.8, 0.12), (0.94, 0.26)) + [(0.84, 0.4), (0.78, 0.52), (0.7, 0.56), (0.64, 0.66), (0.52, 0.6)])
    u.ell(0.5, 0.2, 0.06)

def g_dragon(u):           # a dragon's coil with its head
    u.line(pts(lambda t: (0.2 + 0.6 * t, 0.62 - 0.26 * math.sin(t * 2 * math.pi) * (1 - 0.3 * t))), 0.11)
    u.poly([(0.76, 0.46), (0.9, 0.34), (0.86, 0.5), (0.9, 0.62), (0.76, 0.58)])
    u.ell(0.2, 0.62, 0.06)


GLYPH = {'thunder': g_thunder, 'furnace': g_furnace, 'sword': g_sword, 'frost': g_frost, 'verdant': g_verdant, 'ironmountain': g_ironmountain,
         'bloodmoon': g_bloodmoon, 'poison': g_poison, 'soul': g_soul, 'wind': g_wind, 'vajra': g_vajra, 'cauldron': g_cauldron, 'bagua': g_bagua,
         'evergreen': g_evergreen, 'starpalace': g_starpalace, 'taijisword': g_taijisword, 'phoenix': g_phoenix, 'dragon': g_dragon}


def icon(sect, size=32):
    r = SECT_RAMP[sect]
    m = mask(size, lambda u: u.rrect(0.02, 0.02, 0.98, 0.98, 0.14))
    bg = {'l': r['r'], 'm': mix(r['s'], r['m'], 0.6), 'd': mix(r['s'], r['m'], 0.32), 's': r['s'], 'r': mix(r['m'], r['r'], 0.55)}
    im = bevel(m, bg)
    frame = mask(size, lambda u: (u.rrect(0.02, 0.02, 0.98, 0.98, 0.14), u.rrect(0.09, 0.09, 0.91, 0.91, 0.09, 0)))
    im = over(im, bevel(frame, GOLD))
    gm = mask(size, GLYPH[sect], thr=100)
    inner = mask(size, lambda u: u.rrect(0.1, 0.1, 0.9, 0.9, 0.08))
    gm = ImageChops.multiply(gm, inner)
    return outline(over(im, glyph_layer(gm, r, size)), r['o'])


def write_all(save):
    for s in SECTS: save(icon(s), f'gui/ability/sig_{s}')
    return len(SECTS)
