"""Ability, combo, Taiji, status and grade icons. Original pixel work: shapes are drawn in code, coloured with ramps sampled from the references."""
import math, os
from PIL import Image
from .ids import *
from .pix import *


def bez(p0, p1, p2, n=16):
    return [((1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0], (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1]) for t in [i / n for i in range(n + 1)]]


# ------------------------------------------------------------------ glyphs: 6 kinds x 3 variants, white-ish shapes in unit coordinates
def g_strike_a(u):
    outer = bez((0.14, 0.86), (0.18, 0.2), (0.86, 0.14)); inner = bez((0.14, 0.86), (0.5, 0.5), (0.86, 0.14))
    u.poly(outer + inner[::-1])
    u.star(0.78, 0.22, 0.13, 0.04, 4)
def g_strike_b(u):
    for x0 in (0.2, 0.4, 0.6):
        u.poly([(x0, 0.14), (x0 + 0.12, 0.14), (x0 + 0.3, 0.86), (x0 + 0.24, 0.86)])
def g_strike_c(u):
    u.line([(0.16, 0.84), (0.7, 0.3)], 0.07)
    u.poly([(0.62, 0.16), (0.86, 0.14), (0.84, 0.38), (0.78, 0.3), (0.7, 0.22)])
    u.line([(0.14, 0.58), (0.38, 0.34)], 0.04); u.line([(0.42, 0.88), (0.66, 0.64)], 0.04)
def g_area_a(u):
    u.ring(0.5, 0.5, 0.27, 0.09)
    for i in range(8):
        a = math.radians(i * 45 + 22.5); c, s = math.cos(a), math.sin(a)
        u.poly([(0.5 + 0.25 * c - 0.05 * s, 0.5 + 0.25 * s + 0.05 * c), (0.5 + 0.42 * c, 0.5 + 0.42 * s), (0.5 + 0.25 * c + 0.05 * s, 0.5 + 0.25 * s - 0.05 * c)])
def g_area_b(u):
    u.ell(0.5, 0.72, 0.4, 0.17); u.ell(0.5, 0.72, 0.32, 0.12, 0); u.ell(0.5, 0.72, 0.2, 0.08)
    u.star(0.5, 0.4, 0.22, 0.07, 6)
def g_area_c(u):
    for r in (0.2, 0.34, 0.48): u.arc(0.5, 0.82, r, 205, 335, 0.07)
    u.ell(0.5, 0.82, 0.07)
def g_ward_a(u):
    pts = [(0.5, 0.12), (0.84, 0.22), (0.82, 0.54), (0.5, 0.88), (0.18, 0.54), (0.16, 0.22)]
    u.poly(pts)
    u.poly([(0.5 + (x - 0.5) * 0.66, 0.5 + (y - 0.5) * 0.66) for x, y in pts], 0)
    u.ell(0.5, 0.45, 0.1)
def g_ward_b(u):
    u.ell(0.5, 0.5, 0.29, 0.31); u.rect(0.21, 0.5, 0.79, 0.68); u.poly([(0.16, 0.74), (0.84, 0.74), (0.79, 0.66), (0.21, 0.66)])
    u.ring(0.5, 0.17, 0.07, 0.03); u.ell(0.5, 0.82, 0.06)
    u.line([(0.5, 0.34), (0.5, 0.58)], 0.03, 0)
def g_ward_c(u):
    u.ring(0.5, 0.5, 0.36, 0.07)
    hexa = lambda r: [(0.5 + r * math.cos(math.radians(60 * i + 30)), 0.5 + r * math.sin(math.radians(60 * i + 30))) for i in range(6)]
    u.poly(hexa(0.22)); u.poly(hexa(0.12), 0)
def g_buff_a(u):
    for dy in (0.0, 0.24):
        u.poly([(0.5, 0.14 + dy), (0.84, 0.46 + dy), (0.84, 0.6 + dy), (0.5, 0.28 + dy), (0.16, 0.6 + dy), (0.16, 0.46 + dy)])
def g_buff_b(u):
    for ang, ln in ((-62, 0.5), (-31, 0.6), (0, 0.66), (31, 0.6), (62, 0.5)):
        pts = [(0.5, 0.86), (0.5 - 0.1, 0.86 - ln * 0.45), (0.5, 0.86 - ln), (0.5 + 0.1, 0.86 - ln * 0.45)]
        u.poly(rot(pts, ang, 0.5, 0.86))
def g_buff_c(u):
    u.star(0.5, 0.3, 0.2, 0.06, 4); u.star(0.27, 0.64, 0.14, 0.045, 4); u.star(0.73, 0.62, 0.12, 0.04, 4)
def g_move_a(u):
    for dy, ln in ((-0.2, 0.34), (0.0, 0.46), (0.2, 0.3)): u.line([(0.14, 0.5 + dy), (0.14 + ln, 0.5 + dy)], 0.07)
    u.poly([(0.56, 0.24), (0.88, 0.5), (0.56, 0.76), (0.66, 0.5)])
def g_move_b(u):
    u.arc(0.48, 0.5, 0.3, 20, 320, 0.08); u.arc(0.52, 0.5, 0.15, 40, 330, 0.07); u.line([(0.18, 0.84), (0.46, 0.84)], 0.05)
def g_move_c(u):
    for ang, ln in ((-78, 0.5), (-52, 0.62), (-26, 0.66), (0, 0.6)):
        pts = [(0.26, 0.8), (0.26 + ln * 0.5, 0.8 - 0.07), (0.26 + ln, 0.8), (0.26 + ln * 0.5, 0.8 + 0.07)]
        u.poly(rot(pts, ang, 0.26, 0.8))
def g_ult_a(u):
    u.star(0.5, 0.5, 0.38, 0.17, 12); u.ell(0.5, 0.5, 0.13, fill=0); u.ell(0.5, 0.5, 0.06)
def g_ult_b(u):
    u.star(0.5, 0.5, 0.42, 0.22, 8); u.ring(0.5, 0.5, 0.2, 0.08, 0); u.ell(0.5, 0.5, 0.12)
def g_ult_c(u):
    dia = lambda r: [(0.5, 0.5 - r), (0.5 + r, 0.5), (0.5, 0.5 + r), (0.5 - r, 0.5)]
    u.poly(dia(0.38)); u.poly(dia(0.27), 0); u.poly(dia(0.18)); u.poly(dia(0.09), 0)

GLYPH = {('strike', 'a'): g_strike_a, ('strike', 'b'): g_strike_b, ('strike', 'c'): g_strike_c,
         ('area', 'a'): g_area_a, ('area', 'b'): g_area_b, ('area', 'c'): g_area_c,
         ('ward', 'a'): g_ward_a, ('ward', 'b'): g_ward_b, ('ward', 'c'): g_ward_c,
         ('buff', 'a'): g_buff_a, ('buff', 'b'): g_buff_b, ('buff', 'c'): g_buff_c,
         ('movement', 'a'): g_move_a, ('movement', 'b'): g_move_b, ('movement', 'c'): g_move_c,
         ('ultimate', 'a'): g_ult_a, ('ultimate', 'b'): g_ult_b, ('ultimate', 'c'): g_ult_c}


# ------------------------------------------------------------------ tile backgrounds: one subtle pattern per element
def pattern(el, size):
    def fire(u):
        for i in range(6):
            x = 0.08 + i * 0.17
            u.poly([(x, 1.0), (x + 0.08, 0.66 - 0.08 * (i % 2)), (x + 0.16, 1.0)])
    def metal(u):
        for k in (-0.1, 0.35, 0.8): u.poly([(k, 0), (k + 0.14, 0), (k + 0.64, 1), (k + 0.5, 1)])
    def wood(u):
        for cx, cy, a in ((0.2, 0.25, 30), (0.78, 0.3, -30), (0.3, 0.8, -40), (0.82, 0.78, 35), (0.5, 0.52, 0)):
            u.poly(rot([(cx, cy - 0.08), (cx + 0.05, cy), (cx, cy + 0.08), (cx - 0.05, cy)], a, cx, cy))
    def water(u):
        for y in (0.22, 0.5, 0.78): u.arc(0.25, y + 0.1, 0.25, 215, 325, 0.03); u.arc(0.75, y + 0.1, 0.25, 215, 325, 0.03)
    def earth(u):
        for y, x0, x1 in ((0.2, 0.0, 0.7), (0.4, 0.3, 1.0), (0.62, 0.0, 0.55), (0.82, 0.4, 1.0)): u.rect(x0, y, x1, y + 0.05)
    def lightning(u):
        u.line([(0.1, 0.2), (0.3, 0.4), (0.2, 0.5), (0.45, 0.78)], 0.035); u.line([(0.62, 0.1), (0.8, 0.32), (0.7, 0.4), (0.9, 0.6)], 0.03)
    def wind(u):
        for y in (0.25, 0.55, 0.85): u.arc(0.3, y, 0.2, 180, 380, 0.03)
    def ice(u):
        for p in ((0.0, 0.0, 0.5, 0.0, 0.0, 0.5), (1.0, 1.0, 0.5, 1.0, 1.0, 0.5), (1.0, 0.0, 0.7, 0.0, 1.0, 0.3)): u.poly([(p[0], p[1]), (p[2], p[3]), (p[4], p[5])])
    fn = {'fire': fire, 'metal': metal, 'wood': wood, 'water': water, 'earth': earth, 'lightning': lightning, 'wind': wind, 'ice': ice}.get(el)
    return mask(size, fn) if fn else None


def tint(im, m, c, a):
    """Blend colour c over the pixels of im under mask m, with strength a (0 to 1)."""
    if m is None: return im
    px, mp = im.load(), m.load()
    for y in range(im.height):
        for x in range(im.width):
            if mp[x, y] and px[x, y][3]:
                p = px[x, y]
                px[x, y] = tuple(int(round(p[i] + (c[i] - p[i]) * a)) for i in range(3)) + (p[3],)
    return im


def tile(el, size=32):
    r = RAMP[el]
    m = mask(size, lambda u: u.rrect(0.02, 0.02, 0.98, 0.98, 0.14))
    bg = {'l': r['r'], 'm': mix(r['s'], r['m'], 0.6), 'd': mix(r['s'], r['m'], 0.32), 's': r['s'], 'r': mix(r['m'], r['r'], 0.55)}
    im = bevel(m, bg)
    # clip the pattern inside the one-pixel rim
    inner = mask(size, lambda u: u.rrect(0.07, 0.07, 0.93, 0.93, 0.1))
    pat = pattern(el, size)
    if pat is not None:
        from PIL import ImageChops
        im = tint(im, ImageChops.multiply(pat, inner), r['l'], 0.2)
    return outline(im, r['o']), m


def glyph_layer(m, r, size):
    gr = {'l': (255, 255, 255), 'm': mix(r['l'], (255, 255, 255), 0.35), 'd': r['l'], 's': mix(r['l'], r['m'], 0.45), 'r': (255, 255, 255)}
    g = bevel(m, gr)
    g = outline(g, shade(r['s'], 0.75))
    return over(glow(m, r['g'], 2, 150), g)


def ability_icon(kind, el, var, size=32):
    t, _ = tile(el, size)
    m = mask(size, lambda u: GLYPH[(kind, var)](u))
    # keep the glyph off the one-pixel frame
    return over(t, glyph_layer(m, RAMP[el], size))


def combo_icon(name, a, b, size=32):
    ta, _ = tile(a, size); tb, _ = tile(b, size)
    px, pa, pb = ta.copy(), ta.load(), tb.load()
    o = px.load()
    for y in range(size):
        for x in range(size):
            if x + y >= size - 1 and pb[x, y][3]: o[x, y] = pb[x, y]
    # the gold ring that marks a combo
    frame = mask(size, lambda u: (u.rrect(0.02, 0.02, 0.98, 0.98, 0.14), u.rrect(0.1, 0.1, 0.9, 0.9, 0.09, 0)))
    gold = {'l': (255, 240, 170), 'm': (240, 190, 80), 'd': (190, 130, 50), 's': (110, 70, 30), 'r': (255, 250, 210)}
    px = over(px, bevel(frame, gold))
    gl = {'wildfire': c_wildfire, 'magma': c_magma, 'ironmountain': c_ironmountain, 'mercury': c_mercury, 'springrain': c_springrain}[name]
    m = mask(size, gl)
    r = RAMP[b]
    return over(px, glyph_layer(m, {'l': (255, 246, 220), 'm': (255, 236, 190), 's': (200, 150, 70), 'g': (255, 220, 120)}, size))
def c_wildfire(u):
    u.poly(bez((0.5, 0.12), (0.2, 0.5), (0.3, 0.8)) + bez((0.3, 0.8), (0.5, 0.92), (0.7, 0.8)) + bez((0.7, 0.8), (0.82, 0.5), (0.5, 0.12)))
    u.poly(bez((0.5, 0.4), (0.4, 0.58), (0.5, 0.74)) + bez((0.5, 0.74), (0.58, 0.66), (0.5, 0.4)), 0)
    u.poly(rot([(0.5, 0.74), (0.62, 0.7), (0.56, 0.82)], 60, 0.5, 0.74))
def c_magma(u):
    u.poly([(0.12, 0.84), (0.42, 0.22), (0.58, 0.22), (0.88, 0.84)])
    u.line([(0.5, 0.24), (0.42, 0.44), (0.56, 0.56), (0.46, 0.84)], 0.045, 0); u.ell(0.5, 0.2, 0.06)
def c_ironmountain(u):
    u.poly([(0.1, 0.84), (0.4, 0.3), (0.5, 0.42), (0.62, 0.2), (0.9, 0.84)])
    u.rect(0.2, 0.76, 0.8, 0.8, 0); u.poly([(0.66, 0.1), (0.7, 0.2), (0.8, 0.22), (0.7, 0.26), (0.66, 0.36), (0.62, 0.26), (0.52, 0.22), (0.62, 0.2)], 255)
def c_mercury(u):
    u.poly(bez((0.5, 0.1), (0.2, 0.52), (0.5, 0.58)) + bez((0.5, 0.58), (0.8, 0.52), (0.5, 0.1)))
    u.arc(0.3, 0.78, 0.2, 200, 340, 0.06); u.arc(0.7, 0.78, 0.2, 200, 340, 0.06)
def c_springrain(u):
    u.ell(0.36, 0.3, 0.16, 0.12); u.ell(0.54, 0.26, 0.18, 0.14); u.ell(0.68, 0.34, 0.14, 0.1); u.rect(0.3, 0.3, 0.74, 0.42)
    for x in (0.34, 0.52, 0.7): u.line([(x, 0.52), (x - 0.03, 0.62)], 0.045)
    u.poly(rot([(0.5, 0.88), (0.6, 0.76), (0.7, 0.88), (0.6, 0.84)], -20, 0.5, 0.88)); u.line([(0.5, 0.88), (0.46, 0.7)], 0.04)


def taiji_icon(kind, var, size=32):
    t, m0 = tile('earth', size)
    # a neutral ink-and-paper tile instead of an element colour
    px = t.load()
    for y in range(size):
        for x in range(size):
            if px[x, y][3] and px[x, y][:3] != (0, 0, 0):
                p = px[x, y]
                lum = (p[0] + p[1] + p[2]) / 3
                v = int(30 + lum * 0.35)
                px[x, y] = (v, v - 2, v + 8, 255)
    m = mask(size, lambda u: GLYPH[(kind, var)](u))
    bgr = {'l': (255, 255, 255), 'm': (236, 232, 222), 'd': (200, 196, 190), 's': (120, 116, 112), 'r': (255, 255, 255), 'g': (240, 236, 220)}
    g = over(t, glyph_layer(m, {'l': (250, 246, 236), 'm': (30, 30, 40), 's': (90, 90, 100), 'g': (230, 226, 210)}, size))
    # the yin-yang badge in the corner
    badge = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    bp = badge.load()
    cx = cy = 0.78 * size
    R = 0.17 * size
    for y in range(size):
        for x in range(size):
            qx, qy = x + 0.5 - cx, y + 0.5 - cy
            if math.hypot(qx, qy) > R: continue
            white = (qx < 0 and math.hypot(qx, qy - R / 2) > R / 2) or math.hypot(qx, qy + R / 2) <= R / 2
            if math.hypot(qx, qy + R / 2) <= R / 6: white = False
            if math.hypot(qx, qy - R / 2) <= R / 6: white = True
            bp[x, y] = (244, 240, 230, 255) if white else (24, 24, 34, 255)
    badge = outline(badge, (200, 160, 80))
    return over(g, badge)


# ------------------------------------------------------------------ statuses (no tile: a coloured shape with an outline)
def s_sunder(u):
    u.poly([(0.5, 0.1), (0.86, 0.22), (0.84, 0.56), (0.5, 0.92), (0.16, 0.56), (0.14, 0.22)])
    u.poly([(0.46, 0.1), (0.58, 0.34), (0.44, 0.48), (0.6, 0.66), (0.5, 0.92), (0.44, 0.66), (0.54, 0.48), (0.4, 0.36), (0.5, 0.1)], 0)
def s_entangle(u):
    u.ring(0.36, 0.5, 0.26, 0.09); u.ring(0.64, 0.5, 0.26, 0.09)
    u.poly(rot([(0.5, 0.12), (0.58, 0.2), (0.5, 0.3), (0.42, 0.2)], 0, 0.5, 0.2)); u.poly([(0.5, 0.9), (0.58, 0.8), (0.5, 0.7), (0.42, 0.8)])
def s_chill(u):
    u.poly(bez((0.5, 0.06), (0.14, 0.56), (0.3, 0.84)) + bez((0.3, 0.84), (0.5, 0.98), (0.7, 0.84)) + bez((0.7, 0.84), (0.86, 0.56), (0.5, 0.06)))
    u.line([(0.5, 0.42), (0.5, 0.82)], 0.07, 0); u.line([(0.32, 0.62), (0.68, 0.62)], 0.07, 0)
def s_burn(u):
    u.poly(bez((0.52, 0.04), (0.14, 0.5), (0.26, 0.8)) + bez((0.26, 0.8), (0.5, 1.0), (0.76, 0.8)) + bez((0.76, 0.8), (0.88, 0.54), (0.64, 0.34)) + [(0.64, 0.5), (0.52, 0.04)])
def s_stagger(u):
    u.poly([(0.3, 0.2), (0.7, 0.2), (0.9, 0.5), (0.7, 0.86), (0.3, 0.86), (0.1, 0.5)])
    u.line([(0.5, 0.22), (0.4, 0.46), (0.56, 0.58), (0.46, 0.84)], 0.07, 0)
    for a in (-70, 0, 70): pass
def s_paralyse(u):
    u.ring(0.5, 0.5, 0.44, 0.1)
    u.poly([(0.58, 0.12), (0.3, 0.54), (0.46, 0.54), (0.38, 0.9), (0.72, 0.42), (0.54, 0.42), (0.66, 0.12)])
def s_gale(u):
    u.arc(0.46, 0.33, 0.19, 190, 430, 0.13); u.line([(0.1, 0.33), (0.46, 0.14)], 0.13)
    u.arc(0.54, 0.68, 0.19, -50, 190, 0.13); u.line([(0.9, 0.68), (0.54, 0.87)], 0.13)
def s_frost(u):
    for a in (0, 60, 120):
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        u.line([(0.5 - 0.42 * c, 0.5 - 0.42 * s), (0.5 + 0.42 * c, 0.5 + 0.42 * s)], 0.09)
    u.ell(0.5, 0.5, 0.12)
    for a in range(6):
        ang = math.radians(a * 60)
        px, py = 0.5 + 0.28 * math.cos(ang), 0.5 + 0.28 * math.sin(ang)
        u.line([(px, py), (px + 0.1 * math.cos(ang + 1.0), py + 0.1 * math.sin(ang + 1.0))], 0.06)
def s_poison(u):
    u.ell(0.5, 0.4, 0.34, 0.32); u.rrect(0.3, 0.58, 0.7, 0.9, 0.05)
    u.ell(0.36, 0.42, 0.09, 0.1, 0); u.ell(0.64, 0.42, 0.09, 0.1, 0); u.poly([(0.5, 0.52), (0.45, 0.62), (0.55, 0.62)], 0)
    for x in (0.42, 0.5, 0.58): u.line([(x, 0.72), (x, 0.9)], 0.03, 0)
def s_yin(u):
    u.ell(0.5, 0.5, 0.42); u.ell(0.64, 0.42, 0.34, 0.34, 0)
def s_yang(u):
    u.ell(0.5, 0.5, 0.24)
    for i in range(8):
        a = math.radians(i * 45); c, s = math.cos(a), math.sin(a)
        u.poly([(0.5 + 0.3 * c - 0.07 * s, 0.5 + 0.3 * s + 0.07 * c), (0.5 + 0.48 * c, 0.5 + 0.48 * s), (0.5 + 0.3 * c + 0.07 * s, 0.5 + 0.3 * s - 0.07 * c)])
def s_deviation(u):
    u.arc(0.5, 0.5, 0.34, 20, 300, 0.1); u.arc(0.5, 0.5, 0.17, 100, 380, 0.1)
    u.line([(0.8, 0.2), (0.62, 0.4), (0.74, 0.46), (0.52, 0.72)], 0.06)

STATUS_GLYPH = {'sunder': s_sunder, 'entangle': s_entangle, 'chill': s_chill, 'burn': s_burn, 'stagger': s_stagger, 'paralyse': s_paralyse,
                'gale': s_gale, 'frost': s_frost, 'poison': s_poison, 'yin_extreme': s_yin, 'yang_extreme': s_yang, 'qi_deviation': s_deviation}
STATUS_RAMP = {k: RAMP[STATUS_EL[k]] for k in STATUSES}
STATUS_RAMP.update({'yin_extreme': RAMP['yin'], 'yang_extreme': RAMP['yang'], 'qi_deviation': RAMP['deviation']})


def status_icon(name, size=16):
    r = STATUS_RAMP[name]
    m = mask(size, STATUS_GLYPH[name], thr=100)
    # lighter body than the tile glyphs: a status must read on any HUD background
    body = {'l': r['l'], 'm': mix(r['m'], r['l'], 0.35), 'd': mix(r['m'], r['s'], 0.2), 's': r['s'], 'r': mix(r['l'], (255, 255, 255), 0.5)}
    im = outline(bevel(m, body), r['o'])
    if name == 'burn':
        inner = mask(size, lambda u: u.poly(bez((0.52, 0.34), (0.34, 0.62), (0.42, 0.82)) + bez((0.42, 0.82), (0.52, 0.9), (0.62, 0.8)) + bez((0.62, 0.8), (0.68, 0.62), (0.52, 0.34))))
        im = over(im, flat(inner, r['g']))
    if name == 'stagger':
        for (cx, cy) in ((0.14, 0.14), (0.88, 0.14), (0.5, 0.06)):
            sm = mask(size, lambda u, cx=cx, cy=cy: u.star(cx, cy, 0.1, 0.03, 4))
            im = over(im, flat(sm, r['r']))
    return im


# ------------------------------------------------------------------ grade pips: 8 x 8 corner marks, a different shape and colour per grade
PIP_COL = [(185, 187, 214), (242, 208, 74), (154, 107, 255), (111, 207, 122), (255, 223, 138)]


def grade_pip(g, size=8):
    shapes = [lambda u: u.rect(0.2, 0.2, 0.8, 0.8), lambda u: u.ell(0.5, 0.5, 0.34), lambda u: u.poly([(0.5, 0.08), (0.92, 0.5), (0.5, 0.92), (0.08, 0.5)]),
              lambda u: u.poly([(0.5 + 0.42 * math.cos(math.radians(60 * i)), 0.5 + 0.42 * math.sin(math.radians(60 * i))) for i in range(6)]),
              lambda u: u.star(0.5, 0.5, 0.5, 0.22, 8)]
    m = mask(size, shapes[g], thr=90)
    c = PIP_COL[g]
    im = bevel(m, {'l': mix(c, (255, 255, 255), 0.6), 'm': c, 'd': shade(c, 0.8), 's': shade(c, 0.55), 'r': mix(c, (255, 255, 255), 0.85)})
    return outline(im, shade(c, 0.28))


def write_all(save):
    """save(image, relpath) writes under textures/."""
    n = 0
    for el in ELEMENTS:
        for kind in KINDS:
            for var in VARIANTS:
                im = ability_icon(kind, el, var)
                save(im, f'gui/ability/{kind}_{el}_{var}')
                if var == 'a': save(im, f'gui/ability/{kind}_{el}')
                n += 1
    for name, a, b in COMBOS: save(combo_icon(name, a, b), f'gui/ability/combo_{name}'); n += 1
    for kind in KINDS:
        for var in VARIANTS:
            im = taiji_icon(kind, var)
            save(im, f'gui/ability/taiji_{kind}_{var}')
            if var == 'a': save(im, f'gui/ability/taiji_{kind}')
            n += 1
    for name in STATUS_GLYPH:
        save(status_icon(name, 16), f'gui/status/{name}'); save(status_icon(name, 32), f'gui/status32/{name}'); n += 2
    for g in range(5): save(grade_pip(g), f'gui/grade/{g}'); n += 1
    return n
