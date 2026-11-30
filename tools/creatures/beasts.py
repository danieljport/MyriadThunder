"""The ten region masters of Myriad Thunder as Minecraft models.

Palettes and motifs come from the game's own art: the bestiary drawings (bestiary.js, regions 1 to 6
and the heaven eye of region 10) and the painted boss art of regions 7 to 10.
Run: python3 beasts.py <assets dir> [preview dir]
"""
import math
import sys

import numpy as np

from mtlib import (C, Model, box_decal, clamp01, fbm, fn_decal, m_feathers, m_flame, m_fur, m_metal, m_plates, m_robe,
                   m_scales, m_stone, m_void, m_warts, mix, ramp, shade_face, smooth, sphere_decal, _col, flat,
                   pick, with_alpha, with_glow, tri, vnoise, cell_hash)

OUTLINE = '#1a1228'

# ============================================================================ 1. Twin-Headed Crimson Serpent

def crimson_serpent():
    m = Model('crimson_serpent', scale=0.95, shadow=1.3)
    red, dark, deep, light, rim = '#c23a3a', '#7e2e46', '#4a0e18', '#e0405a', '#ff9a7a'
    belly, belly_d = '#f2c26b', '#c9963f'

    def side_belly(ctx):  # the pale underside shows as a stripe low on the coil's flanks
        return (ctx.face not in ('top', 'bottom')) & (ctx.L[:, 1] > ctx.cube.o[1] + ctx.cube.s[1] * 0.62) & (ctx.face not in ('back',))

    coil = m_scales(red, deep, rim, sw=2.5, sh=2.0, belly=belly, belly_mask=side_belly, belly_dark=belly_d)
    trunk_belly = lambda ctx: (ctx.face == 'front') & (np.abs(ctx.L[:, 0] - (ctx.cube.o[0] + ctx.cube.s[0] / 2)) < ctx.cube.s[0] * 0.34)
    trunk = m_scales(red, deep, rim, sw=2.5, sh=2.0, belly=belly, belly_mask=trunk_belly, belly_dark=belly_d, seed=4)
    head = m_scales(red, deep, light, sw=2.0, sh=1.5, seed=6, belly=belly, belly_mask=lambda c: c.face == 'bottom')

    def hood_mat(ctx):
        a, b = ctx.plane()
        rgb, _ = m_scales(red, deep, rim, sw=2.0, sh=1.8, seed=8)(ctx)
        if ctx.face == 'front':  # inner face of the hood: warm red-gold with dark spectacle marks
            base = mix(C(rim), C(red), clamp01(np.abs(ctx.L[:, 0] - (ctx.cube.o[0] + ctx.cube.s[0] / 2)) / (ctx.cube.s[0] / 2)) * 0.9)
            base = mix(base, C(belly), smooth(0.5, 1.0, ctx.t / ctx.fh) * 0.5)
            cx = ctx.cube.o[0] + ctx.cube.s[0] / 2
            d1 = np.hypot((ctx.L[:, 0] - (cx - 3.2)) / 1.6, (ctx.L[:, 1] - (ctx.cube.o[1] + 3.5)) / 1.3)
            d2 = np.hypot((ctx.L[:, 0] - (cx + 3.2)) / 1.6, (ctx.L[:, 1] - (ctx.cube.o[1] + 3.5)) / 1.3)
            mark = (np.abs(d1 - 1) < 0.35) | (np.abs(d2 - 1) < 0.35)
            rgb = np.where(mark[:, None], C(deep), base)
            rgb = shade_face(ctx, rgb)
        # rounded hood outline (cut-out)
        cx = ctx.cube.o[0] + ctx.cube.s[0] / 2
        top = ctx.cube.o[1]
        u = (ctx.L[:, 0] - cx) / (ctx.cube.s[0] / 2)
        v = (ctx.L[:, 1] - top) / ctx.cube.s[1]
        inside = (u ** 2) * (0.55 + 0.6 * v) + (1 - v) ** 2 * 0.0 < 1.0
        inside &= ~((v < 0.35) & (np.abs(u) > 0.55 + v))
        return rgb, None, inside.astype(float) if ctx.face in ('front', 'back') else np.ones(ctx.n)

    # coil: two stacked octagonal rings, the lower one larger
    for ring, (R, L, T, y0, h) in enumerate([(11.5, 11, 8, 16.5, 7.5), (7.0, 7, 6.5, 10.5, 6.5)]):
        for k in range(8):
            name = f'coil{ring}_{k}'
            m.part(name, pivot=(0, 24, 0), rot=(0, k * 45 + ring * 22.5, 0), uvseed=k + ring * 8)
            m.box(name, (-L / 2, y0, -R - T / 2), (L, h, T), coil)
    # trunk rising from the coil, swaying
    m.part('trunk1', pivot=(0, 12, 1.5), anim=[{'t': 'idle', 'ax': 2, 'amp': 0.05, 'f': 0.05}, {'t': 'attack', 'ax': 0, 'amp': -0.25}])
    m.box('trunk1', (-4.5, 1, -3), (9, 12, 9), trunk)
    m.part('trunk2', 'trunk1', pivot=(0, 1.5, 1.5), rot=(-6, 0, 0), anim=[{'t': 'idle', 'ax': 2, 'amp': 0.06, 'f': 0.05, 'ph': 0.8}, {'t': 'idle', 'ax': 0, 'amp': 0.04, 'f': 0.07}, {'t': 'attack', 'ax': 0, 'amp': -0.35}])
    m.box('trunk2', (-4, -9.5, -2.5), (8, 11.5, 8), trunk)
    m.part('trunk3', 'trunk2', pivot=(0, -9, 1.5), rot=(-8, 0, 0), anim=[{'t': 'idle', 'ax': 2, 'amp': 0.07, 'f': 0.05, 'ph': 1.6}, {'t': 'attack', 'ax': 0, 'amp': -0.3}])
    m.box('trunk3', (-3.5, -19, -2), (7, 10.5, 7), trunk)

    def neck_and_head(side, length, lean, phase):
        sx = 1 if side == 'l' else -1
        px = 1.5 * sx
        neck = 'neck_' + side
        m.part(neck, 'trunk3', pivot=(px, -18, 1.5), rot=(0, 0, lean * sx), anim=[
            {'t': 'idle', 'ax': 2, 'amp': 0.09, 'f': 0.06, 'ph': phase}, {'t': 'idle', 'ax': 0, 'amp': 0.06, 'f': 0.045, 'ph': phase},
            {'t': 'head', 'k': 0.4}, {'t': 'attack', 'ax': 0, 'amp': -0.45}])
        m.box(neck, (px - 3, -18 - length, -1.5), (6, length, 6), trunk)
        top = -18 - length
        # cobra hood flaring from the upper neck
        m.box(neck, (px - 7.5, top - 1, 2.5), (15, 12, 0), hood_mat)
        hd = 'head_' + side
        m.part(hd, neck, pivot=(px, top, 1.5), rot=(0, 0, -lean * sx), anim=[{'t': 'head', 'k': 0.6}, {'t': 'attack', 'ax': 0, 'amp': 0.35}])
        hx0 = px - 4.5
        m.box(hd, (hx0, top - 6, -6), (9, 5.5, 9), head)            # skull
        m.box(hd, (hx0 + 1, top - 5, -11), (7, 4.5, 5), head)       # snout
        m.box(hd, (hx0 - 0.5, top - 6.5, -5), (2.5, 2, 4), head)     # brow ridges
        m.box(hd, (hx0 + 7, top - 6.5, -5), (2.5, 2, 4), head)
        # jaw
        jw = 'jaw_' + side
        m.part(jw, hd, pivot=(px, top - 0.5, 1.5), anim=[{'t': 'attack', 'ax': 0, 'amp': 0.75}, {'t': 'idle', 'ax': 0, 'amp': 0.06, 'f': 0.11, 'ph': phase}])
        m.box(jw, (hx0 + 1, top - 0.5, -10.5), (7, 2, 11.5), m_scales(red, deep, light, sw=2.0, sh=1.5, seed=9, belly=belly, belly_mask=lambda c: c.face == 'bottom'))
        m.box(jw, (px - 1, top - 1, -15), (2, 0, 5), tongue_mat)  # forked tongue
        # fangs under the upper jaw
        for fx in (hx0 + 1.5, hx0 + 6.5):
            m.box(hd, (fx, top - 0.5, -10.5), (1, 2.5, 1), flat('#fff4e0'))
        # eyes: gold with a slit pupil, glowing
        for ex in (hx0, hx0 + 9):
            m.decal(sphere_decal((ex, top - 4.2, -4.0), 1.35, '#ffe36b', glow=True, pupil='#1a1228', pupil_r=0.3, pupil_shape='slit', ring=deep, ring_w=0.5, faces=('left', 'right')), parts=(hd,))
        # nostrils and mouth line on the snout
        m.decal(box_decal((hx0 + 2, top - 4.5, -11.1), (hx0 + 3, top - 3.5, -10.9), deep, faces=('front',)), parts=(hd,))
        m.decal(box_decal((hx0 + 6, top - 4.5, -11.1), (hx0 + 7, top - 3.5, -10.9), deep, faces=('front',)), parts=(hd,))
        m.decal(box_decal((hx0 - 0.1, top - 1.0, -11.1), (hx0 + 9.1, top - 0.5, 3), deep, faces=('front', 'left', 'right')), parts=(hd,))
        # a glowing crest mark on the crown
        m.decal(box_decal((px - 0.5, top - 6.1, -9), (px + 0.5, top - 5.9, 3), '#ff6a4a', glow=True, faces=('top',)), parts=(hd,))

    def tongue_mat(ctx):
        rgb = _col(C('#e0405a'), ctx.n)
        u = ctx.L[:, 0] - (ctx.cube.o[0] + 1)
        z = ctx.L[:, 2] - ctx.cube.o[2]
        al = (np.abs(u) < 0.5) | ((z < 2) & (np.abs(np.abs(u) - (2 - z) * 0.45) < 0.5))
        return rgb, None, al.astype(float)

    neck_and_head('r', 14, 32, 0.0)
    neck_and_head('l', 11, 30, 2.1)

    # tail: leaves the lower ring at the front right and curls forward along the ground
    tail = m_scales(red, deep, rim, sw=2.0, sh=1.6, seed=12, belly=belly, belly_mask=side_belly, belly_dark=belly_d)
    m.part('tail1', pivot=(-11, 24, -9), rot=(0, -20, 0), anim=[{'t': 'idle', 'ax': 1, 'amp': 0.08, 'f': 0.07}])
    m.box('tail1', (-23, 18, -12), (12, 6, 6), tail)
    m.part('tail2', 'tail1', pivot=(-22.5, 24, -9), rot=(0, -45, 0), anim=[{'t': 'idle', 'ax': 1, 'amp': 0.14, 'f': 0.07, 'ph': 0.7}])
    m.box('tail2', (-32.5, 19, -11.5), (10, 5, 5), tail)
    m.part('tail3', 'tail2', pivot=(-32, 24, -9), rot=(0, -50, 0), anim=[{'t': 'idle', 'ax': 1, 'amp': 0.2, 'f': 0.07, 'ph': 1.4}])
    m.box('tail3', (-40, 20, -11), (8, 4, 4), tail)
    m.part('tail4', 'tail3', pivot=(-39.5, 24, -9), rot=(0, -40, 0), anim=[{'t': 'idle', 'ax': 1, 'amp': 0.28, 'f': 0.07, 'ph': 2.1}])
    m.box('tail4', (-46, 21.5, -10), (6.5, 2.5, 2), tail)
    return m


# ============================================================================ shared bird parts

def bird_wing(m, side, parent, shoulder, inner, outer, rest_z, outer_z, flap, mats, phase=0.0, bone=None, sweep=0.0, tips=3.0, depth_tip=3.5):
    """A two-segment feathered wing. inner/outer = (length, depth). Wings are thin sheets with a
    leading-edge bone; the trailing edge is cut into feather tips."""
    sx = 1 if side == 'l' else -1
    x0, y0, z0 = shoulder
    li, di = inner
    lo, do = outer
    top_mat, bone_mat = mats

    def trailing(z_back, length_from, period, depth):
        def shape(ctx):
            if ctx.face not in ('top', 'bottom'):
                return None
            u = np.abs(ctx.L[:, 0] - length_from)
            edge = z_back - depth * tri(u / period + 0.5)
            return ctx.L[:, 2] < edge
        return shape

    wi = f'wing_{side}'
    m.part(wi, parent, pivot=shoulder, rot=(0, sweep * sx, rest_z * sx), anim=[
        {'t': 'idle', 'ax': 2, 'amp': flap * sx, 'f': 0.13, 'ph': phase}, {'t': 'attack', 'ax': 2, 'amp': -0.5 * sx}])
    xa = x0 if sx > 0 else x0 - li
    m.box(wi, (xa, y0 - 1, z0 - 1.5), (li, 2, 3), bone_mat)
    m.box(wi, (xa, y0, z0), (li, 0, di), with_alpha(top_mat, trailing(z0 + di, x0, tips, depth_tip * 0.6)))
    wo = f'wingtip_{side}'
    ex = x0 + li * sx
    m.part(wo, wi, pivot=(ex, y0, z0), rot=(0, 0, outer_z * sx), anim=[
        {'t': 'idle', 'ax': 2, 'amp': flap * 0.6 * sx, 'f': 0.13, 'ph': phase - 0.6}])
    xb = ex if sx > 0 else ex - lo
    m.box(wo, (xb, y0 - 0.75, z0 - 1), (lo, 1.5, 2), bone_mat)

    def primaries(ctx):
        if ctx.face not in ('top', 'bottom'):
            return None
        u = np.abs(ctx.L[:, 0] - ex)  # distance out along the wing
        back = z0 + do - depth_tip * tri(u / tips + 0.5)
        # the tip of the wing rounds off toward the leading edge
        tipcut = ctx.L[:, 2] < z0 + do * np.sqrt(clamp01(1 - (u / lo) ** 4)) + 0.01
        return (ctx.L[:, 2] < back) & tipcut
    m.box(wo, (xb, y0, z0), (lo, 0, do), with_alpha(top_mat, primaries))
    return wi, wo


# ============================================================================ 2. Jadewing Roc

def jadewing_roc():
    m = Model('jadewing_roc', scale=1.15, shadow=1.0)
    body, dark, deep, light = '#3fae8f', '#23786a', '#164a44', '#7fe0b8'
    chest, chest_d, cov, rim = '#d8f6e8', '#9fd8c4', '#5fd3a6', '#c8ffe8'
    beak, beak_d, leg, leg_d = '#f2c94c', '#b8862a', '#e8b04a', '#a8701a'
    plum = m_feathers(body, deep, light, fw=2.5, fh=3.5, seed=21)
    chest_m = m_feathers(chest, chest_d, '#ffffff', fw=2.0, fh=2.5, seed=22, shaft=False)

    def is_chest(ctx):
        cx = ctx.cube.o[0] + ctx.cube.s[0] / 2
        front = (ctx.face == 'front') & (np.abs(ctx.L[:, 0] - cx) < 4.2 + (ctx.L[:, 1] - ctx.cube.o[1]) * 0.12) & (ctx.L[:, 1] > ctx.cube.o[1] + 2.5)
        return front | ((ctx.face == 'bottom') & (np.abs(ctx.L[:, 0] - cx) < 4.5))
    body_m = pick(is_chest, chest_m, plum)
    m.part('body', pivot=(0, 7, 2), rot=(-18, 0, 0), anim=[{'t': 'idle', 'ax': 0, 'amp': 0.03, 'f': 0.1}, {'t': 'attack', 'ax': 0, 'amp': 0.35}])
    m.box('body', (-6.5, -1, -8), (13, 13, 18), body_m)
    m.part('neck', 'body', pivot=(0, 0, -5), rot=(12, 0, 0), anim=[{'t': 'head', 'k': 0.3}, {'t': 'idle', 'ax': 0, 'amp': 0.05, 'f': 0.1, 'ph': 1}])
    m.box('neck', (-3.5, -9, -9), (7, 10, 7), pick(lambda c: c.face == 'front', chest_m, plum))
    m.part('head', 'neck', pivot=(0, -8, -5.5), rot=(6, 0, 0), anim=[{'t': 'head', 'k': 0.7}])
    head_m = m_feathers(body, deep, light, fw=1.5, fh=2.0, seed=23, shaft=False)
    m.box('head', (-4, -15, -11), (8, 8, 10), head_m)
    m.box('head', (-4.5, -15.5, -10.5), (9, 2, 5), m_feathers(dark, deep, body, fw=1.5, fh=1.5, seed=31, shaft=False))  # brow
    beak_m = m_scales(beak, beak_d, '#fff0a0', sw=4, sh=3, seed=24)
    m.box('head', (-2.5, -13, -17), (5, 4, 6), beak_m)
    m.box('head', (-2, -11, -19), (4, 3, 2.5), flat(beak_d))
    m.box('head', (-1.5, -9, -18.5), (3, 1.5, 1.5), flat(beak_d))
    m.part('beak_low', 'head', pivot=(0, -9, -11), anim=[{'t': 'attack', 'ax': 0, 'amp': 0.6}])
    m.box('beak_low', (-2, -9, -16.5), (4, 1.5, 5.5), flat(beak_d))
    for ex in (-4, 4):
        m.decal(sphere_decal((ex, -12.3, -7.5), 1.4, '#ffe36b', glow=True, pupil='#1a1228', pupil_r=0.6, ring=deep, ring_w=0.5, faces=('left', 'right')), parts=('head',))

    def crest_shape(ctx):
        if ctx.face not in ('left', 'right'):
            return None
        z = ctx.L[:, 2] - (-9)
        y = -ctx.L[:, 1] + (-15)  # height above the head top
        ok = np.zeros(ctx.n, bool)
        for k, (h, lean) in enumerate([(7.5, 0.9), (6.0, 1.1), (4.5, 1.3)]):
            zc = 1.5 + k * 2.6 + y * lean
            ok |= (np.abs(z - zc) < 1.3 - y / (h * 1.6)) & (y < h) & (y >= -0.5)
        return ok
    crest_m = with_glow(m_feathers('#7fe0b8', '#3fae8f', '#e6fff4', fw=2.5, fh=3, seed=25, shaft=False), lambda c: -c.L[:, 1] + (-15) > 4.5, col='#bfffe6')
    m.box('head', (0, -24, -9), (0, 9.5, 14), with_alpha(crest_m, crest_shape))
    wing_top = m_feathers(body, deep, cov, fw=2.5, fh=4.5, seed=26, tip=deep)
    bone = m_feathers(cov, dark, rim, fw=2, fh=2, seed=27, shaft=False)
    bird_wing(m, 'l', 'body', (6.5, 1, -4), (14, 12), (17, 16), -58, 24, 0.28, (wing_top, bone), phase=0.0, sweep=-12)
    bird_wing(m, 'r', 'body', (-6.5, 1, -4), (14, 12), (17, 16), -58, 24, 0.28, (wing_top, bone), phase=0.0, sweep=-12)
    # tail fan
    tail_m = m_feathers(body, deep, light, fw=2.5, fh=5, seed=28, tip=deep)

    def fan(ctx):
        if ctx.face not in ('top', 'bottom'):
            return None
        u = ctx.L[:, 0] / 6.5
        back = ctx.cube.o[2] + ctx.cube.s[2] - 3.0 * tri(ctx.L[:, 0] / 2.6 + 0.5) - 2 * u * u
        return ctx.L[:, 2] < back
    m.part('tail', 'body', pivot=(0, 6, 9), rot=(8, 0, 0), anim=[{'t': 'idle', 'ax': 0, 'amp': 0.08, 'f': 0.09}, {'t': 'walk', 'ax': 1, 'amp': 0.15}])
    m.box('tail', (-7, 6, 8), (14, 0, 20), with_alpha(tail_m, fan))
    m.box('tail', (-4.5, 5, 8), (9, 1, 10), with_alpha(m_feathers(cov, dark, rim, fw=2, fh=3, seed=29), fan))
    # legs
    leg_m = m_scales(leg, leg_d, '#ffd890', sw=1.5, sh=1.0, seed=30)
    for side, sx in (('l', 1), ('r', -1)):
        th = 'thigh_' + side
        m.part(th, pivot=(3.2 * sx, 12, 3), anim=[{'t': 'walk', 'ax': 0, 'amp': 0.55, 'ph': 0 if sx > 0 else math.pi}])
        m.box(th, (3.2 * sx - 2.5, 10, 0.5), (5, 6, 5), plum)
        m.box(th, (3.2 * sx - 1, 16, 2), (2, 7, 2), leg_m)
        m.box(th, (3.2 * sx - 2, 23, -2.5), (4, 1, 6), leg_m)
        for tx in (-1.6, 0, 1.6):
            m.box(th, (3.2 * sx + tx - 0.5, 22.5, -4), (1, 1.5, 1.5), flat('#2a1c2a'))
    return m


# ============================================================================ shared four-legged parts

def four_legs(m, parent, xs, z_front, z_back, top, leg, paw, leg_mat, paw_mat, claws=None, stride=0.6):
    """Legs that swing in a trot: front left with back right."""
    lw, lh = leg
    pw, ph, pd = paw
    for side, sx in (('l', 1), ('r', -1)):
        for end, z in (('f', z_front), ('b', z_back)):
            name = f'leg_{end}{side}'
            phase = 0.0 if (side == 'l') == (end == 'f') else math.pi
            m.part(name, parent, pivot=(xs * sx, top, z), anim=[{'t': 'walk', 'ax': 0, 'amp': stride, 'ph': phase}])
            m.box(name, (xs * sx - lw / 2, top, z - lw / 2), (lw, lh, lw), leg_mat)
            m.box(name, (xs * sx - pw / 2, top + lh, z - pd / 2 - 1), (pw, ph, pd), paw_mat)
            if claws:
                for cx in (-pw / 2 + 0.5, -0.5, pw / 2 - 1.5):
                    m.box(name, (xs * sx + cx, top + lh + ph - 1, z - pd / 2 - 2), (1, 1, 1), flat(claws))


def flame_tuft(m, part, center, size, stops, seed=40):
    """Two crossed flame-shaped sheets, fully emissive."""
    cx, cy, cz = center
    w, h = size
    y_top, y_bot = cy - h, cy

    def shape(ctx):
        if ctx.face in ('top', 'bottom'):
            return None
        u = (ctx.L[:, 0] - cx) if ctx.face in ('front', 'back') else (ctx.L[:, 2] - cz)
        v = clamp01((y_bot - ctx.L[:, 1]) / h)  # 0 at the base, 1 at the top
        n = vnoise(np.stack([u * 0.8, ctx.L[:, 1] * 0.4, np.full(ctx.n, seed)], -1), 1.0, seed)
        width = (w / 2) * (1 - v) ** 0.7 * (0.75 + 0.5 * n)
        tongues = np.abs(np.sin(u * 1.3 + seed)) * v * 2.5
        return (np.abs(u) < width) & (v < 1 - tongues * 0.12)
    mat = m_flame(stops, y_top, y_bot, seed=seed, shape=shape, design=True)
    m.box(part, (cx - w / 2, cy - h, cz), (w, h, 0), mat)
    m.box(part, (cx, cy - h, cz - w / 2), (0, h, w), mat)


FIRE = [(0.0, '#ff3a1a'), (0.35, '#ff7a1a'), (0.7, '#ffc040'), (1.0, '#fff4b0')]
STORM = [(0.0, '#5a3ac8'), (0.4, '#8a6aff'), (0.75, '#c8b8ff'), (1.0, '#ffffff')]


# ============================================================================ 3. Flamecrown Lion

def flamecrown_lion():
    m = Model('flamecrown_lion', scale=1.25, shadow=1.2)
    fur, fur_d, fur_l, belly = '#d8903a', '#9a5a20', '#f2b860', '#f0c888'
    mane, mane_d, mane_l = '#e8501a', '#9a2a0a', '#ff9a3a'
    body_m = m_fur(fur, fur_d, fur_l, seed=41, sx=0.5, sy=0.25, contrast=0.55)
    belly_m = m_fur(belly, fur, '#fff0c8', seed=42, sx=0.5, sy=0.3, contrast=0.5)
    under = lambda c: (c.face == 'bottom') | ((c.face in ('left', 'right')) & (c.L[:, 1] > c.cube.o[1] + c.cube.s[1] * 0.75))
    m.part('body', pivot=(0, 8, 0), anim=[{'t': 'walk', 'ax': 2, 'amp': 0.04}, {'t': 'attack', 'ax': 0, 'amp': 0.12}])
    m.box('body', (-7, 1, -11), (14, 13, 25), pick(under, belly_m, body_m))
    four_legs(m, 'body', 4.5, -6.5, 9.5, 12, (5.5, 10), (6.5, 2, 7), m_fur(fur, fur_d, fur_l, seed=43, sx=0.5, sy=0.3, contrast=0.55), m_fur(belly, fur_d, '#fff0c8', seed=44, contrast=0.5), claws='#fff4e0')
    # head inside a mane of fire
    m.part('head', 'body', pivot=(0, 3, -11), anim=[{'t': 'head', 'k': 1.0}, {'t': 'attack', 'ax': 0, 'amp': 0.3}])
    mane_m = with_glow(m_fur(mane, mane_d, mane_l, seed=45, sx=0.7, sy=0.25), lambda c: fbm(c.L * np.array([0.6, 0.25, 0.6]), 2.0, 2, 46) > 0.66, col='#ffb03a')
    m.box('head', (-8, -6, -16.5), (16, 18, 7), mane_m)

    def mane_ring(ctx):
        if ctx.face not in ('front', 'back'):
            return None
        u = ctx.L[:, 0]
        v = ctx.L[:, 1] - 3
        r = np.hypot(u, v)
        ang = np.arctan2(v, u)
        edge = 13 + 2.6 * np.abs(np.sin(ang * 5.5)) + 1.2 * np.sin(ang * 13 + 1)
        return r < edge
    ring_m = m_flame(FIRE[::-1], -13, 13, seed=47, shape=mane_ring)

    def ring_colour(ctx):
        u = ctx.L[:, 0]
        v = ctx.L[:, 1] - 3
        r = np.hypot(u, v)
        n = fbm(ctx.L * 0.5, 2.0, 2, 48)
        t = clamp01((r - 8) / 8 + (n - 0.5) * 0.4)
        rgb = ramp([(0.0, '#ffd060'), (0.4, '#ff8a1a'), (0.8, '#e8401a'), (1.0, '#a81a0a')], t)
        return rgb, rgb, mane_ring(ctx)
    m.box('head', (-17.5, -15, -12.5), (35, 35, 0), ring_colour)

    def side_ring(ctx):
        if ctx.face not in ('left', 'right'):
            return None
        u = ctx.L[:, 2] + 12.5
        v = ctx.L[:, 1] - 3
        r = np.hypot(u * 1.25, v)
        ang = np.arctan2(v, u)
        edge = 13 + 2.6 * np.abs(np.sin(ang * 5.5 + 0.7)) + 1.2 * np.sin(ang * 11)
        return (r < edge) & (u > -6)

    def side_colour(ctx):
        u = ctx.L[:, 2] + 12.5
        v = ctx.L[:, 1] - 3
        r = np.hypot(u * 1.25, v)
        n = fbm(ctx.L * 0.5, 2.0, 2, 49)
        t = clamp01((r - 8) / 8 + (n - 0.5) * 0.4)
        rgb = ramp([(0.0, '#ffd060'), (0.4, '#ff8a1a'), (0.8, '#e8401a'), (1.0, '#a81a0a')], t)
        return rgb, rgb, side_ring(ctx)
    m.box('head', (0, -15, -20), (0, 35, 22), side_colour)
    skin = m_fur(fur, fur_d, fur_l, seed=49, sx=0.6, sy=0.6, contrast=0.5)
    m.box('head', (-5.5, -3, -20), (11, 11, 9), skin)
    m.box('head', (-3.5, 2.5, -24), (7, 5.5, 4.5), m_fur(belly, fur, '#fff0c8', seed=50, contrast=0.5))
    m.box('head', (-1.5, 2.2, -24.5), (3, 2, 1), flat('#3a1a14'))
    m.part('jaw', 'head', pivot=(0, 8, -14), anim=[{'t': 'attack', 'ax': 0, 'amp': 0.55}])
    m.box('jaw', (-3, 8, -23.5), (6, 2, 9.5), m_fur(belly, fur, '#fff0c8', seed=51, contrast=0.5))
    for fx in (-2.5, 1.5):
        m.box('head', (fx, 8, -23.8), (1, 1.5, 1), flat('#fff8e8'))
    for ex in (-2.8, 2.8):
        m.decal(sphere_decal((ex, 0.6, -20), 1.25, '#ffe36b', glow=True, pupil='#2a1010', pupil_r=0.45, ring='#5a2a10', ring_w=0.45, faces=('front',)), parts=('head',))
    m.decal(box_decal((-5.6, -1.6, -20.2), (5.6, -0.8, -19.8), '#7a3a10', faces=('front',)), parts=('head',))  # brow
    # golden horns rising from the mane
    horn = m_metal('#f2c94c', '#a8701a', '#fff4b0', bands=1.5)
    for sx in (-1, 1):
        hn = 'horn_' + ('l' if sx > 0 else 'r')
        m.part(hn, 'head', pivot=(4.5 * sx, -6, -13), rot=(-20, 0, 18 * sx))
        m.box(hn, (4.5 * sx - 1.25, -12, -14.25), (2.5, 6, 2.5), horn)
        m.box(hn, (4.5 * sx - 0.75, -15, -13.75), (1.5, 3, 1.5), horn)
    # tail with a burning tip
    m.part('tail1', 'body', pivot=(0, 3, 13.5), rot=(-40, 0, 0), anim=[{'t': 'idle', 'ax': 1, 'amp': 0.25, 'f': 0.09}, {'t': 'walk', 'ax': 0, 'amp': 0.2}])
    m.box('tail1', (-1.25, 1.75, 13.5), (2.5, 2.5, 10), m_fur(fur, fur_d, fur_l, seed=53, sx=0.6, sy=0.6, contrast=0.5))
    m.part('tail2', 'tail1', pivot=(0, 3, 23), rot=(-35, 0, 0), anim=[{'t': 'idle', 'ax': 1, 'amp': 0.3, 'f': 0.09, 'ph': 0.8}])
    m.box('tail2', (-1, 2, 23), (2, 2, 8), m_fur(fur, fur_d, fur_l, seed=54, sx=0.6, sy=0.6, contrast=0.5))
    flame_tuft(m, 'tail2', (0, 4, 31), (6, 10), FIRE, seed=55)
    return m


# ============================================================================ 4. Thunder Qilin

def thunder_qilin():
    m = Model('thunder_qilin', scale=1.2, shadow=1.1)
    col, dark, light = '#4a5aa8', '#2a3070', '#7e88d0'
    mane, mane_d, mane_l = '#a493ff', '#6a58c8', '#e0d8ff'
    antler, hoof = '#e8e0ff', '#3a2a20'
    scales = m_scales(col, dark, light, sw=2.5, sh=2.0, seed=61)
    belly = m_scales('#8a94d8', '#4a5aa8', '#c8ccf0', sw=2.0, sh=1.5, seed=62)
    under = lambda c: (c.face == 'bottom') | ((c.face in ('left', 'right')) & (c.L[:, 1] > c.cube.o[1] + c.cube.s[1] * 0.72))
    m.part('body', pivot=(0, 6, 0), anim=[{'t': 'walk', 'ax': 2, 'amp': 0.04}, {'t': 'attack', 'ax': 0, 'amp': -0.15}])
    m.box('body', (-6, 0, -11), (12, 11.5, 23), pick(under, belly, scales))
    four_legs(m, 'body', 4, -7, 8.5, 10, (4, 11), (5, 3, 5), m_scales(col, dark, light, sw=1.5, sh=1.5, seed=63), flat(hoof), stride=0.7)
    def fetlock(ctx):
        if ctx.face not in ('left', 'right'):
            return None
        y = ctx.L[:, 1] - ctx.cube.o[1]
        z = ctx.L[:, 2] - ctx.cube.o[2]
        return z < 1 + 3 * tri(y / 2.2) * (y / ctx.cube.s[1])
    tuftm = with_alpha(m_fur(mane, mane_d, mane_l, seed=70, sx=0.5, sy=0.5), fetlock)
    for nm in ('leg_fl', 'leg_fr', 'leg_bl', 'leg_br'):
        p = m.parts[nm]
        m.box(nm, (p.pivot[0], 16, p.pivot[2] + 1.5), (0, 5, 4), tuftm)
    # neck leaning forward, the head levelled again
    m.part('neck', 'body', pivot=(0, 3, -8.5), rot=(28, 0, 0), anim=[{'t': 'head', 'k': 0.3}, {'t': 'attack', 'ax': 0, 'amp': 0.3}])
    m.box('neck', (-3.5, -10, -12), (7, 14, 7), pick(lambda c: c.face == 'front', belly, scales))

    def mane_shape(ctx):
        if ctx.face not in ('left', 'right'):
            return None
        y = ctx.L[:, 1]
        z = ctx.L[:, 2] - ctx.cube.o[2]
        reach = 2 + 5 * tri((y + 40) / 3.2) + 0.4 * (y - ctx.cube.o[1])
        return z < reach
    mane_m = with_glow(m_fur(mane, mane_d, mane_l, seed=64, sx=0.5, sy=0.4), lambda c: (c.L[:, 2] - c.cube.o[2]) > 4.5, col='#d8ccff')
    for sx in (-1, 1):
        mn = 'mane_n' + ('l' if sx > 0 else 'r')
        m.part(mn, 'neck', pivot=(1.5 * sx, -12, -5), rot=(0, 18 * sx, 0), anim=[{'t': 'idle', 'ax': 1, 'amp': 0.05 * sx, 'f': 0.1, 'ph': 0.5}])
        m.box(mn, (1.5 * sx, -14, -5), (0, 17, 9), with_alpha(mane_m, mane_shape))
    m.part('head', 'neck', pivot=(0, -10, -8.5), rot=(-28, 0, 0), anim=[{'t': 'head', 'k': 0.7}])
    m.box('head', (-5, -18, -16), (10, 9, 10), scales)
    m.box('head', (-4, -14.5, -24.5), (8, 6, 8.5), m_scales(col, dark, light, sw=1.5, sh=1.2, seed=65))
    m.box('head', (-5.5, -18.5, -17), (11, 2, 4.5), m_scales(dark, '#1a1a48', col, sw=1.5, sh=1, seed=66))  # brow ridge
    m.box('head', (-3, -15.5, -24), (6, 1.5, 6), m_scales(dark, '#1a1a48', col, sw=1.5, sh=1, seed=69))     # snout ridge
    for nx in (-2.7, 1.7):
        m.decal(box_decal((nx, -14.4, -24.6), (nx + 1, -13.4, -24.4), '#1a1a48', faces=('front',)), parts=('head',))
    m.part('jaw_q', 'head', pivot=(0, -8.5, -15), anim=[{'t': 'attack', 'ax': 0, 'amp': 0.5}])
    m.box('jaw_q', (-3.5, -8.5, -23.5), (7, 1.5, 8.5), belly)
    for fx in (-3, 2):
        m.box('head', (fx, -8.5, -24), (1, 1.5, 1), flat('#f4f0ff'))
    for ex in (-5, 5):
        m.decal(sphere_decal((ex, -14.8, -13.0), 1.45, '#ffffff', glow=True, pupil='#3a2aa0', pupil_r=0.6, ring='#1a1a48', ring_w=0.45, faces=('left', 'right')), parts=('head',))
    # mane tufts behind the skull
    def head_mane(ctx):
        if ctx.face not in ('left', 'right'):
            return None
        y = ctx.L[:, 1] - ctx.cube.o[1]
        z = ctx.L[:, 2] - ctx.cube.o[2]
        return z < 2 + 4.5 * tri(y / 3.0) + y * 0.15
    for sx in (-1, 1):
        mn = 'mane_h' + ('l' if sx > 0 else 'r')
        m.part(mn, 'head', pivot=(4 * sx, -16, -8), rot=(0, 25 * sx, 0), anim=[{'t': 'idle', 'ax': 1, 'amp': 0.06 * sx, 'f': 0.12}])
        m.box(mn, (4 * sx, -19, -8), (0, 12, 9), with_alpha(mane_m, head_mane))
    # branching antlers, white with glowing tips
    ant = with_glow(m_scales(antler, '#a8a0d8', '#ffffff', sw=1.5, sh=1.5, seed=67), lambda c: c.L[:, 1] < -27.5, col='#f4f0ff')
    for sx in (-1, 1):
        a = 'antler_' + ('l' if sx > 0 else 'r')
        m.part(a, 'head', pivot=(2.5 * sx, -18, -12), rot=(-30, 0, 24 * sx), anim=[{'t': 'idle', 'ax': 2, 'amp': 0.02, 'f': 0.2}])
        m.box(a, (2.5 * sx - 1, -32, -13), (2, 14, 2), ant)
        for k, (y, rx, rz, ln) in enumerate([(-22.5, -45, 40, 6), (-26.5, 35, -15, 5.5), (-29.5, -40, 45, 4.5)]):
            t = f'{a}_t{k}'
            m.part(t, a, pivot=(2.5 * sx, y, -12), rot=(rx, 0, rz * sx))
            m.box(t, (2.5 * sx - 0.5, y - ln, -12.5), (1, ln, 1), ant)
    # flowing whiskers
    for sx in (-1, 1):
        w = 'whisker_' + ('l' if sx > 0 else 'r')
        m.part(w, 'head', pivot=(3.5 * sx, -11, -20), rot=(30, 30 * sx, 0), anim=[{'t': 'idle', 'ax': 0, 'amp': 0.12, 'f': 0.1, 'ph': sx}])
        m.box(w, (3.5 * sx - 0.25, -11.25, -20), (0.5, 0.5, 11), flat(mane_l, mane_l))
    # tail with a lavender tuft
    m.part('tail', 'body', pivot=(0, 2, 12), rot=(-30, 0, 0), anim=[{'t': 'idle', 'ax': 1, 'amp': 0.25, 'f': 0.08}, {'t': 'walk', 'ax': 0, 'amp': 0.2}])
    m.box('tail', (-1, 1, 12), (2, 2, 11), scales)

    def tuft(ctx):
        if ctx.face in ('top', 'bottom'):
            return None
        u = (ctx.L[:, 0]) if ctx.face in ('front', 'back') else (ctx.L[:, 1] - 2)
        z = ctx.L[:, 2] - 21
        return (np.abs(u) < 3.2 * np.sin(np.clip(z / 9, 0, 1) * math.pi) + 0.4) & (z > 0)
    tuft_m = with_alpha(with_glow(m_fur(mane, mane_d, mane_l, seed=68, sx=0.5, sy=0.5), lambda c: c.L[:, 2] > 26, col='#e0d8ff'), tuft)
    m.box('tail', (-3.5, 2, 21), (7, 0, 9), tuft_m)
    m.box('tail', (0, -1.5, 21), (0, 7, 9), tuft_m)
    return m


# ============================================================================ 5. Glacier Kun

def glacier_kun():
    m = Model('glacier_kun', scale=1.2, hover=9, shadow=1.3)
    col, dark, light = '#5a8ac8', '#2e4f86', '#8ab4e8'
    belly, line = '#e8f6ff', '#bfe6ff'

    def lower(ctx):
        y0 = ctx.cube.o[1]
        h = ctx.cube.s[1]
        wave = 0.6 * np.sin(ctx.L[:, 2] * 0.45)
        return (ctx.face == 'bottom') | ((ctx.face in ('left', 'right', 'front')) & (ctx.L[:, 1] > y0 + h * 0.62 + wave))
    sc = m_scales(col, dark, light, sw=3.0, sh=2.2, seed=81)
    bl = m_fur(belly, line, '#ffffff', seed=82, sx=0.3, sy=0.3, contrast=0.4)
    skin = pick(lower, bl, sc)

    def frost(ctx):  # frost specks on the back
        h = cell_hash(np.floor(ctx.L[:, 0] * 2).astype(np.int64), np.floor(ctx.L[:, 2] * 2).astype(np.int64), 83)
        return (ctx.face == 'top') & (h < 0.08)
    skin = with_glow(skin, frost, col='#f4fbff')
    m.part('body', pivot=(0, 5, 0), anim=[{'t': 'bob', 'ax': 1, 'amp': 1.2, 'f': 0.07}, {'t': 'idle', 'ax': 1, 'amp': 0.05, 'f': 0.06}, {'t': 'attack', 'ax': 0, 'amp': 0.2}])
    m.box('body', (-9, -2, -19), (18, 15, 15), skin)                  # head
    m.box('body', (-7, 1, -22.5), (14, 11, 3.5), skin)                # snout
    m.box('body', (-10, -4, -4), (20, 18, 16), skin)                  # middle
    for ex in (-9, 9):
        m.decal(sphere_decal((ex, 3.2, -14.5), 2.0, '#ffffff', glow=True, pupil='#1a2a48', pupil_r=0.9, ring=dark, ring_w=0.6, faces=('left', 'right')), parts=('body',))
    m.decal(box_decal((-9.1, 8.5, -22.6), (9.1, 9.2, -13), '#1a2a48', faces=('front', 'left', 'right')), parts=('body',))  # mouth
    for k in range(3):  # gills
        z = -9.5 + k * 1.6
        m.decal(fn_decal(lambda c, z=z: (np.abs(c.L[:, 2] - z) < 0.3) & (c.L[:, 1] > 1) & (c.L[:, 1] < 9), col=dark, faces=('left', 'right')), parts=('body',))
    m.part('tail1', 'body', pivot=(0, 5, 12), anim=[{'t': 'idle', 'ax': 1, 'amp': 0.14, 'f': 0.12}])
    m.box('tail1', (-7, -1, 12), (14, 13, 12), skin)
    m.part('tail2', 'tail1', pivot=(0, 5, 24), anim=[{'t': 'idle', 'ax': 1, 'amp': 0.22, 'f': 0.12, 'ph': -0.9}])
    m.box('tail2', (-3.5, 1.5, 24), (7, 8, 8), skin)
    fin = m_feathers('#4a78b8', '#24447a', '#bfe6ff', fw=2.0, fh=6, seed=84, shaft=True, tip='#e8f6ff')

    def fluke(ctx):
        if ctx.face not in ('left', 'right'):
            return None
        z = ctx.L[:, 2] - 31
        y = ctx.L[:, 1] - 5.5
        lobe = np.abs(y) < 2.5 + z * 0.95
        fork = z < 13 - 7 * clamp01(1 - np.abs(y) / 14) ** 1.5
        return lobe & fork & (np.abs(y) < 14)
    m.part('fluke', 'tail2', pivot=(0, 5.5, 31), anim=[{'t': 'idle', 'ax': 1, 'amp': 0.3, 'f': 0.12, 'ph': -1.8}])
    m.box('fluke', (0, -8.5, 30.5), (0, 28, 14), with_alpha(fin, fluke))

    def dorsal(ctx):
        if ctx.face not in ('left', 'right'):
            return None
        z = ctx.L[:, 2] + 4
        h = -ctx.L[:, 1] - 4  # height above the back
        return (h < 10 - np.abs(z - 4) * 0.9) & (z > 0) & (h < 11 - z * 0.45)
    m.box('body', (0, -15, -4), (0, 11, 16), with_alpha(fin, dorsal))

    def pec(ctx):
        if ctx.face not in ('top', 'bottom'):
            return None
        u = np.abs(ctx.L[:, 0]) - 9.5
        z = ctx.L[:, 2] + 9
        return (z > u * 0.55) & (z < 9 - u * 0.2) & (u < 13)
    for sx in (-1, 1):
        pn = 'fin_' + ('l' if sx > 0 else 'r')
        m.part(pn, 'body', pivot=(9.5 * sx, 9, -9), rot=(0, 18 * sx, 28 * sx), anim=[{'t': 'idle', 'ax': 2, 'amp': 0.3 * sx, 'f': 0.11}])
        m.box(pn, (9.5 * sx if sx > 0 else -22.5, 9, -9), (13, 0, 10), with_alpha(fin, pec))
    # ice crystals along the ridge, glowing faintly
    ice = with_glow(m_metal('#dff4ff', '#7ab4e8', '#ffffff'), lambda c: c.L[:, 1] < c.cube.o[1] + 1.5, col='#eaf8ff')
    for k, (z, h) in enumerate([(-15, 4), (-11, 6), (-8, 4.5), (9, 3.5), (14, 3)]):
        m.box('body' if z < 12 else 'tail1', (-1, (-2 if z < -4 else -4 if z < 12 else -1) - h, z), (2, h, 2), ice)
    return m


# ============================================================================ 6. Four-Axis Titan

def four_axis_titan():
    m = Model('four_axis_titan', scale=1.3, shadow=1.3)
    rock, rock_d, rock_l, gold = '#7a6a58', '#3e342c', '#9a8a76', '#ffd06b'
    stone = m_stone(rock, rock_d, rock_l, cell=4.5, seed=91, glow_cracks=gold, glow_amt=0.12)
    stone_b = m_stone('#6e5f52', rock_d, rock_l, cell=3.5, seed=92, glow_cracks=gold, glow_amt=0.08)
    for side, sx in (('l', 1), ('r', -1)):
        lg = 'leg_' + side
        m.part(lg, pivot=(5 * sx, 12, 0), anim=[{'t': 'walk', 'ax': 0, 'amp': 0.45, 'ph': 0 if sx > 0 else math.pi}])
        m.box(lg, (5 * sx - 4, 12, -4), (8, 12, 8), stone_b)
        m.box(lg, (5 * sx - 4.5, 21, -5.5), (9, 3, 10), stone)
    m.part('body', pivot=(0, 12, 0), anim=[{'t': 'walk', 'ax': 2, 'amp': 0.05}])
    m.box('body', (-8, 7, -5), (16, 6, 10), stone_b)
    m.part('chest', 'body', pivot=(0, 8, 0), anim=[{'t': 'walk', 'ax': 1, 'amp': 0.08}, {'t': 'attack', 'ax': 0, 'amp': 0.3}])
    m.box('chest', (-11, -9, -6), (22, 17, 12), stone)
    # the golden heart of the construct

    def gem(ctx):
        d = np.abs(ctx.L[:, 0]) / 2.0 + np.abs(ctx.L[:, 1] + 1.5) / 3.2
        rgb = ramp([(0.0, '#fffbe0'), (0.5, '#ffd06b'), (1.0, '#c8902a')], clamp01(d))
        return rgb, rgb, None
    m.box('chest', (-2, -4.5, -7), (4, 6, 1), gem)
    m.decal(fn_decal(lambda c: np.abs(np.abs(c.L[:, 0]) / 4.5 + np.abs(c.L[:, 1] + 1.5) / 6.5 - 1) < 0.09, col=gold, glow=True, faces=('front',)), parts=('chest',))
    m.part('head', 'chest', pivot=(0, -9, -1), anim=[{'t': 'head', 'k': 1.0}])
    m.box('head', (-4.5, -17, -6), (9, 8.5, 9), stone_b)
    m.box('head', (-5, -14.5, -6.5), (10, 1.5, 3), m_stone(rock_d, '#241c18', rock, cell=2, seed=93))  # brow
    for ex in (-2.2, 2.2):
        m.decal(box_decal((ex - 1.2, -13.2, -6.2), (ex + 1.2, -12.2, -5.8), gold, glow=True, faces=('front',)), parts=('head',))
    for side, sx in (('l', 1), ('r', -1)):
        m.box('chest', (11 * sx if sx > 0 else -20, -11, -5), (9, 9, 10), stone)  # boulder shoulders
        ar = 'arm_' + side
        m.part(ar, 'chest', pivot=(15.5 * sx, -6, 0), anim=[{'t': 'walk', 'ax': 0, 'amp': -0.45, 'ph': 0 if sx > 0 else math.pi}, {'t': 'attack', 'ax': 0, 'amp': -1.5}, {'t': 'idle', 'ax': 2, 'amp': 0.03 * sx, 'f': 0.08}])
        m.box(ar, (15.5 * sx - 3.5, -3, -3.5), (7, 18, 7), stone_b)
        m.box(ar, (15.5 * sx - 4.5, 15, -4.5), (9, 7, 9), stone)
    # four pillars of heaven turning about the titan
    def pillar_mat(ctx):
        rgb, g = m_stone('#8a7a66', rock_d, '#b0a08a', cell=3, seed=94)(ctx)
        a, b = ctx.plane()
        flute = (np.abs(((a + 0.25) / 1.25) % 1.0 - 0.5) < 0.12) & (ctx.face not in ('top', 'bottom'))
        rgb = np.where(flute[:, None], rgb * 0.75, rgb)
        rune = (ctx.face not in ('top', 'bottom')) & (np.abs(ctx.s - ctx.fw / 2) < 0.8) & ((np.floor(ctx.L[:, 1] / 2.5) % 3) == 0) & (np.abs((ctx.L[:, 1] / 2.5) % 1 - 0.5) < 0.3)
        g = np.zeros((ctx.n, 3))
        g = np.where(rune[:, None], C('#ffe0a0')[None, :], g)
        rgb = np.where(rune[:, None], C('#ffe0a0')[None, :], rgb)
        return rgb, g
    cap = m_metal('#f2c94c', '#a8701a', '#fff4b0')
    m.part('orbit', pivot=(0, 24, 0), anim=[{'t': 'spin', 'ax': 1, 'f': 0.012}])
    for k in range(4):
        ang = math.radians(45 + 90 * k)
        px, pz = 24 * math.cos(ang), 24 * math.sin(ang)
        pn = f'pillar{k}'
        m.part(pn, 'orbit', pivot=(px, 6, pz), anim=[{'t': 'bob', 'ax': 1, 'amp': 1.5, 'f': 0.06, 'ph': k * 1.6}])
        m.box(pn, (px - 2.5, -14, pz - 2.5), (5, 30, 5), pillar_mat)
        m.box(pn, (px - 3.5, -16.5, pz - 3.5), (7, 2.5, 7), cap)
        m.box(pn, (px - 3.5, 16, pz - 3.5), (7, 2.5, 7), cap)
    return m


# ============================================================================ 7. Storm Phoenix (painted boss art, region 7)

def storm_phoenix():
    m = Model('storm_phoenix', scale=1.25, shadow=1.0)
    white, shade, cream, gold, gold_d = '#f5edef', '#bbb8dd', '#f3d6ad', '#efbd75', '#b07a38'
    indigo, blue, deep, spark = '#333765', '#4855b2', '#211e34', '#8183db'
    plume = m_feathers(white, shade, '#ffffff', fw=2.0, fh=3.0, seed=101, shaft=False)
    breast = m_feathers(cream, gold, '#fff6e6', fw=2.0, fh=2.5, seed=102, shaft=False)

    def lightning(seed, width=0.35):
        """Glowing zigzag streaks across a surface."""
        def test(ctx):
            a, b = ctx.plane()
            lane = np.floor(a / 7.0)
            off = (cell_hash(lane.astype(np.int64), np.floor(b / 2.5).astype(np.int64), seed) - 0.5) * 3.0
            x = (lane + 0.5) * 7.0 + off
            pick_ = cell_hash(lane.astype(np.int64), np.zeros_like(lane, dtype=np.int64), seed + 1) < 0.45
            return pick_ & (np.abs(a - x) < width + 0.25 * np.abs(np.sin(b * 1.7)))
        return test

    m.part('body', pivot=(0, 7, 2), rot=(-24, 0, 0), anim=[{'t': 'idle', 'ax': 0, 'amp': 0.03, 'f': 0.1}, {'t': 'attack', 'ax': 0, 'amp': 0.3}])
    m.box('body', (-5.5, 0, -7), (11, 12, 17), pick(lambda c: (c.face in ('front', 'bottom')), breast, with_glow(plume, lightning(103), col='#aab4ff')))
    m.part('neck', 'body', pivot=(0, 1, -5), rot=(8, 0, 0), anim=[{'t': 'head', 'k': 0.3}, {'t': 'idle', 'ax': 0, 'amp': 0.06, 'f': 0.1, 'ph': 1}])
    m.box('neck', (-2.75, -12, -8), (5.5, 14, 5.5), pick(lambda c: c.face == 'front', breast, plume))
    m.part('head', 'neck', pivot=(0, -11, -5.5), rot=(12, 0, 0), anim=[{'t': 'head', 'k': 0.7}])
    m.box('head', (-3.5, -17.5, -11), (7, 7, 9), plume)
    m.box('head', (-1.75, -15.5, -15.5), (3.5, 3, 4.5), m_metal(gold, gold_d, '#fff0c0'))
    m.box('head', (-1.25, -13.5, -16.5), (2.5, 2.5, 1.5), flat(gold_d))
    m.part('beak_lo', 'head', pivot=(0, -12.5, -11), anim=[{'t': 'attack', 'ax': 0, 'amp': 0.6}])
    m.box('beak_lo', (-1.25, -12.5, -15), (2.5, 1, 4), flat(gold_d))
    for ex in (-3.5, 3.5):
        m.decal(sphere_decal((ex, -15.0, -8.0), 1.2, '#8ab8ff', glow=True, pupil='#1a1240', pupil_r=0.5, ring=indigo, ring_w=0.45, faces=('left', 'right')), parts=('head',))
    m.decal(box_decal((-3.6, -16.5, -11), (3.6, -16, -5), gold, faces=('left', 'right', 'top')), parts=('head',))  # gold brow

    def crest(ctx):
        if ctx.face not in ('left', 'right'):
            return None
        z = ctx.L[:, 2] + 9
        y = -ctx.L[:, 1] - 17.5
        ok = np.zeros(ctx.n, bool)
        for k, (h, lean) in enumerate([(10, 0.55), (8.5, 0.8), (7, 1.05), (5, 1.3)]):
            zc = 0.5 + k * 2.0 + y * lean
            ok |= (np.abs(z - zc) < 1.1 - y / (h * 2.2)) & (y < h) & (y >= -0.5)
        return ok

    def crest_col(ctx):
        y = clamp01((-ctx.L[:, 1] - 17.5) / 10)
        rgb = ramp([(0.0, gold), (0.55, '#ffe9b0'), (1.0, '#ffffff')], y)
        return rgb, np.where((y > 0.45)[:, None], rgb, 0.0), crest(ctx)
    m.box('head', (0, -28, -9), (0, 11, 16), crest_col)

    def wing_col(ctx):
        # white coverts by the body, gold across the middle, storm-blue primaries at the tips
        r = np.abs(ctx.L[:, 0])
        chord = (ctx.L[:, 2] - ctx.cube.o[2]) / max(ctx.cube.s[2], 1e-6)
        t = clamp01((r - 8) / 30 + chord * 0.25)
        a, b = ctx.plane()
        from mtlib import scale_field
        dn, ci, cj = scale_field(a, b, 2.4, 3.2, 1.5)
        base = ramp([(0.0, '#ffffff'), (0.3, white), (0.5, cream), (0.62, gold), (0.78, blue), (1.0, indigo)], t)
        rgb = mix(base * 1.08, base * 0.8, smooth(0.0, 0.9, dn))
        rgb = np.where((dn > 0.8)[:, None], mix(rgb, C(deep), 0.55), rgb)
        rgb = shade_face(ctx, rgb, edge=0.92)
        g = np.zeros((ctx.n, 3))
        lt = lightning(104, 0.3)(ctx) & (t > 0.55)
        g = np.where(lt[:, None], C('#b4c0ff')[None, :], g)
        rgb = np.where(lt[:, None], C('#b4c0ff')[None, :], rgb)
        return rgb, g
    bone = m_feathers(white, shade, '#ffffff', fw=2, fh=2, seed=105, shaft=False)
    bird_wing(m, 'l', 'body', (5.5, 1, -4), (16, 13), (20, 18), -62, 22, 0.3, (wing_col, bone), phase=0.0, sweep=-15, tips=3.2, depth_tip=4.5)
    bird_wing(m, 'r', 'body', (-5.5, 1, -4), (16, 13), (20, 18), -62, 22, 0.3, (wing_col, bone), phase=0.0, sweep=-15, tips=3.2, depth_tip=4.5)

    # three long tail streamers ending in storm eyes
    def streamer_shape(length, width):
        def shape(ctx):
            if ctx.face not in ('top', 'bottom'):
                return None
            z = ctx.L[:, 2] - ctx.cube.o[2]
            x = ctx.L[:, 0] - (ctx.cube.o[0] + ctx.cube.s[0] / 2)
            w = width * (0.35 + 0.65 * z / length)
            eye = np.hypot(x / (width * 0.9), (z - (length - width)) / width) < 1.0
            return ((np.abs(x) < w / 2) & (z < length - width)) | eye
        return shape

    def streamer_col(length, width):
        def f(ctx):
            z = ctx.L[:, 2] - ctx.cube.o[2]
            x = ctx.L[:, 0] - (ctx.cube.o[0] + ctx.cube.s[0] / 2)
            t = clamp01(z / length)
            rgb = ramp([(0.0, white), (0.45, cream), (0.75, gold), (1.0, blue)], t)
            spine = np.abs(x) < 0.3
            rgb = np.where(spine[:, None], mix(rgb, C(gold_d), 0.5), rgb)
            e = np.hypot(x / (width * 0.9), (z - (length - width)) / width)
            ring = (e < 1.0) & (e > 0.62)
            core = e < 0.45
            rgb = np.where(ring[:, None], C(gold)[None, :], rgb)
            rgb = np.where(((e <= 0.62) & (e >= 0.45))[:, None], C(blue)[None, :], rgb)
            rgb = np.where(core[:, None], C('#c8d0ff')[None, :], rgb)
            g = np.where(((e < 1.0))[:, None], rgb, 0.0)
            return shade_face(ctx, rgb, edge=0.95), g, streamer_shape(length, width)(ctx)
        return f
    for k, (yaw, length, width, ph) in enumerate([(0, 30, 5, 0.0), (-16, 25, 4.5, 1.1), (16, 25, 4.5, 2.2)]):
        tn = f'streamer{k}'
        m.part(tn, 'body', pivot=(0, 8, 9.5), rot=(18 + abs(yaw) * 0.4, yaw, 0), anim=[{'t': 'idle', 'ax': 0, 'amp': 0.12, 'f': 0.09, 'ph': ph}, {'t': 'walk', 'ax': 0, 'amp': 0.15}])
        m.box(tn, (-width / 2, 8, 9.5), (width, 0, length), streamer_col(length, width))
    # gold talons
    leg_m = m_scales(gold, gold_d, '#ffe8b0', sw=1.5, sh=1.0, seed=106)
    for side, sx in (('l', 1), ('r', -1)):
        th = 'thigh_' + side
        m.part(th, pivot=(3 * sx, 12, 3), anim=[{'t': 'walk', 'ax': 0, 'amp': 0.55, 'ph': 0 if sx > 0 else math.pi}])
        m.box(th, (3 * sx - 2, 10, 1), (4, 6, 4.5), plume)
        m.box(th, (3 * sx - 1, 16, 2.5), (2, 7, 2), leg_m)
        m.box(th, (3 * sx - 2, 23, -2), (4, 1, 6), leg_m)
        for tx in (-1.6, 0, 1.6):
            m.box(th, (3 * sx + tx - 0.5, 22.5, -3.5), (1, 1.5, 1.5), flat(deep))
    return m


# ============================================================================ 8. Star-Devouring Toad (painted boss art, region 8)

def star_devouring_toad():
    m = Model('star_devouring_toad', scale=1.4, shadow=1.6)
    skin, skin_d, skin_l = '#6a4e58', '#2b1938', '#8a6a6e'
    wart, wart_l = '#c89a5a', '#efbd75'
    throat, throat_d = '#eecba7', '#d5a278'
    gold, gold_d, gold_l = '#c8963a', '#7f4a2c', '#f0d080'
    hide = m_warts(skin, skin_d, skin_l, wart=wart, cell=2.6, seed=111, density=0.55, mottle='#4e3b4b')
    under = lambda c: (c.face == 'bottom') | ((c.face in ('front',)) & (c.L[:, 1] > c.cube.o[1] + c.cube.s[1] * 0.45))
    belly = m_fur(throat, throat_d, '#fff4e4', seed=112, sx=0.3, sy=1.2, contrast=0.6)
    plates = m_plates(gold, gold_d, gold_l, pw=4, ph=3, seed=113, rivet='#fff0b0', offset=True)
    m.part('body', pivot=(0, 14, 4), anim=[{'t': 'walkbob', 'ax': 1, 'amp': -2.0, 'f': 0.6662}, {'t': 'idle', 'ax': 0, 'amp': 0.03, 'f': 0.08}])
    m.box('body', (-14, 4, -6), (28, 16, 22), pick(under, belly, hide))
    m.box('body', (-11, 0.5, -3), (22, 4, 16), hide)
    for k, z in enumerate((-2, 3.5, 9)):  # gold armour plates down the back
        m.box('body', (-6, -1, z), (12, 2, 4.5), plates)
        m.box('body', (-12.5, 3, z), (4, 2, 4.5), plates)
        m.box('body', (8.5, 3, z), (4, 2, 4.5), plates)
    # the void it swallows stars with
    m.box('body', (-12, 6.5, -20), (24, 6, 15), m_void('#1a0c26', '#513086', '#ffffff', seed=114, density=0.07, glow_nebula=1.0))
    m.part('skull', 'body', pivot=(0, 8, -4), rot=(-7, 0, 0), anim=[{'t': 'attack', 'ax': 0, 'amp': -0.55}, {'t': 'idle', 'ax': 0, 'amp': -0.04, 'f': 0.07}])
    m.box('skull', (-14, 0.5, -22), (28, 8, 18), hide)
    m.box('skull', (-13, 7.5, -21), (26, 1.5, 16.5), flat('#e8b8a0'))  # pale gums
    for sx in (-1, 1):
        ex = 9 * sx
        m.box('skull', (ex - 3, -4, -17), (6, 5, 6), hide)
        m.decal(sphere_decal((ex, -1.6, -17), 1.9, '#f5df8f', glow=True, pupil='#130813', pupil_r=0.45, pupil_shape='slit', ring='#7f4a2c', ring_w=0.5, faces=('front',)), parts=('skull',))
        m.decal(sphere_decal((ex + 3 * sx, -1.6, -14), 1.9, '#f5df8f', glow=True, pupil='#130813', pupil_r=0.45, pupil_shape='slit', ring='#7f4a2c', ring_w=0.5, faces=('left', 'right')), parts=('skull',))
    m.box('skull', (-8, -0.5, -12), (16, 1, 7), plates)
    m.part('jaw', 'body', pivot=(0, 14, -4), anim=[{'t': 'attack', 'ax': 0, 'amp': 0.25}])
    m.box('jaw', (-13.5, 12.5, -21.5), (27, 6, 17.5), pick(lambda c: c.face in ('bottom', 'front'), belly, hide))
    m.box('jaw', (-12.5, 11.5, -20.5), (25, 1, 15.5), flat('#e8b8a0'))
    for side, sx in (('l', 1), ('r', -1)):
        ar = 'arm_' + side
        m.part(ar, 'body', pivot=(12.5 * sx, 13, -8), rot=(0, 0, -14 * sx), anim=[{'t': 'walk', 'ax': 0, 'amp': 0.45, 'ph': 0 if sx > 0 else math.pi}])
        m.box(ar, (12.5 * sx - 2.5, 13, -10.5), (5, 9, 5), hide)
        m.box(ar, (12.5 * sx - 5, 21, -14), (10, 3, 9), hide)
        for cx in (-3.5, -0.75, 2):
            m.box(ar, (12.5 * sx + cx, 21.5, -17), (1.5, 2, 3), m_metal(gold_l, gold_d, '#fff6d0'))
        hl = 'haunch_' + side
        m.part(hl, 'body', pivot=(15 * sx, 15, 9), anim=[{'t': 'walk', 'ax': 0, 'amp': 0.35, 'ph': math.pi if sx > 0 else 0}])
        m.box(hl, (15 * sx - 4.5, 9, 2), (9, 12, 16), hide)
        m.box(hl, (15 * sx - 5, 21, -3), (10, 3, 11), hide)
        for cx in (-3.5, -0.75, 2):
            m.box(hl, (15 * sx + cx, 21.5, -6), (1.5, 2, 3), m_metal(gold_l, gold_d, '#fff6d0'))
    return m


# ============================================================================ 9. Abyssal Devil Lord (painted boss art, region 9)

def abyssal_devil_lord():
    m = Model('abyssal_devil_lord', scale=1.3, shadow=0.9)
    arm, arm_d, arm_l = '#2f1e21', '#0f0404', '#6e5256'
    blood, red, glow_r = '#6c1114', '#dc1a20', '#ff3a2a'
    trim = '#a07a50'
    plate = m_plates(arm, arm_d, arm_l, pw=6, ph=5, seed=121, glow_seam=glow_r, glow_amt=0.1, rivet=trim)
    plate_s = m_plates(arm, arm_d, arm_l, pw=4, ph=3.5, seed=122, glow_seam=glow_r, glow_amt=0.05)
    gilt = m_metal(trim, '#5a3a20', '#e0b880')
    for side, sx in (('l', 1), ('r', -1)):
        lg = 'leg_' + side
        m.part(lg, pivot=(4 * sx, 10, 0), anim=[{'t': 'walk', 'ax': 0, 'amp': 0.5, 'ph': 0 if sx > 0 else math.pi}])
        m.box(lg, (4 * sx - 3, 10, -3), (6, 11.5, 6), plate_s)
        m.box(lg, (4 * sx - 3.5, 21, -4.5), (7, 3, 7.5), plate)
        m.box(lg, (4 * sx - 1, 14, -4.5), (2, 2.5, 2), flat(arm_l))  # knee spike
    m.part('body', pivot=(0, 10, 0), anim=[{'t': 'walk', 'ax': 1, 'amp': 0.06}])
    m.box('body', (-7, 6, -4), (14, 5, 8), plate)
    m.part('chest', 'body', pivot=(0, 7, 0), anim=[{'t': 'attack', 'ax': 1, 'amp': -0.35}, {'t': 'idle', 'ax': 0, 'amp': 0.02, 'f': 0.08}])
    m.box('chest', (-8.5, -9, -5), (17, 16, 10), plate)
    m.decal(sphere_decal((0, -2.5, -5), 2.6, '#ff6a4a', glow=True, ring=arm_d, ring_w=0.7, pupil='#ffd0a0', pupil_r=1.0), parts=('chest',))
    m.decal(fn_decal(lambda c: np.abs(np.hypot(c.L[:, 0], c.L[:, 1] + 2.5) - 4.6) < 0.35, col=glow_r, glow=True, faces=('front',)), parts=('chest',))

    def tattered(ctx):
        if ctx.face not in ('front', 'back'):
            return None
        y = ctx.L[:, 1] - ctx.cube.o[1]
        h = ctx.cube.s[1]
        n = vnoise(np.stack([ctx.L[:, 0] * 1.3, np.zeros(ctx.n), np.zeros(ctx.n)], -1), 1.0, 123)
        return y < h - 3.5 * tri(ctx.L[:, 0] / 2.3) - 2.5 * n

    def cloth(ctx):
        t = clamp01((ctx.L[:, 1] - ctx.cube.o[1]) / ctx.cube.s[1])
        n = fbm(ctx.L * 0.7, 2.0, 2, 124)
        rgb = ramp([(0.0, '#220c0d'), (0.6, '#440a0b'), (1.0, blood)], clamp01(t + (n - 0.5) * 0.3))
        folds = np.sin(ctx.L[:, 0] * 1.4 + n * 3) * 0.12
        rgb = rgb * (1 + folds)[:, None]
        edge = (ctx.L[:, 1] - ctx.cube.o[1]) > ctx.cube.s[1] - 3.5 - 3.5 * tri(ctx.L[:, 0] / 2.3) - 2.5 * 0.5
        g = np.where((edge & (n > 0.62))[:, None], C(glow_r)[None, :] * 0.9, 0.0)
        return shade_face(ctx, rgb, edge=0.95), g, tattered(ctx)
    m.box('body', (-5, 9, -4.5), (10, 11, 0), cloth)  # tabard
    m.part('cape', 'chest', pivot=(0, -8, 5.5), rot=(8, 0, 0), anim=[{'t': 'idle', 'ax': 0, 'amp': 0.06, 'f': 0.07}, {'t': 'walk', 'ax': 0, 'amp': 0.25}])
    m.box('cape', (-10, -8, 5.5), (20, 31, 0), cloth)

    def wing_mem(ctx):
        if ctx.face not in ('front', 'back'):
            return None
        u = np.abs(ctx.L[:, 0]) - 4
        y = ctx.L[:, 1] + 18  # 0 at the top bone
        bottom = 22 - u * 0.5 - 4 * tri(u / 5.0)
        return (y > u * 0.18) & (y < bottom) & (u < 19)

    def wing_col(ctx):
        u = np.abs(ctx.L[:, 0]) - 4
        y = ctx.L[:, 1] + 18
        n = fbm(ctx.L * 0.5, 2.0, 2, 125)
        rgb = mix(C('#3a0a14'), C(blood), clamp01(y / 22 + (n - 0.5) * 0.4))
        bones = (np.abs(((u + 0.0) / 5.0) % 1.0 - 0.0) < 0.07) | (y < 1.0)
        rgb = np.where(bones[:, None], C(arm)[None, :], rgb)
        vein = (np.abs(np.sin(u * 0.9 + y * 0.35 + n * 4)) < 0.06) & ~bones
        g = np.where(vein[:, None], C('#c81a20')[None, :], 0.0)
        return shade_face(ctx, rgb, edge=0.95), g, wing_mem(ctx)
    for side, sx in (('l', 1), ('r', -1)):
        wn = 'bat_' + side
        m.part(wn, 'chest', pivot=(3 * sx, -6, 5), rot=(0, -28 * sx, -12 * sx), anim=[{'t': 'idle', 'ax': 1, 'amp': -0.12 * sx, 'f': 0.1}])
        m.box(wn, (4 * sx if sx > 0 else -23, -18, 6), (19, 24, 0), wing_col)
        m.box(wn, (4 * sx if sx > 0 else -23, -18.5, 5.5), (19, 1, 1), plate_s)
        # spiked pauldrons
        m.box('chest', (8 * sx if sx > 0 else -15.5, -12, -5.5), (7.5, 7, 11), plate)
        m.box('chest', (8.5 * sx if sx > 0 else -15, -10, -5), (6.5, 1, 10), gilt)
        for k, z in enumerate((-3, 0.5, 4)):
            sp = f'spike_{side}{k}'
            m.part(sp, 'chest', pivot=(12 * sx, -12, z), rot=(0, 0, (28 + 10 * k) * sx))
            m.box(sp, (12 * sx - 0.75, -18 + k, z - 0.75), (1.5, 6 - k, 1.5), pick(lambda c: c.L[:, 1] < c.cube.o[1] + 1.5, flat(red, glow_r), flat(arm_l)))
        ar = 'arm_' + side
        m.part(ar, 'chest', pivot=(11.5 * sx, -7, 0), anim=[{'t': 'walk', 'ax': 0, 'amp': -0.45, 'ph': 0 if sx > 0 else math.pi}] + ([{'t': 'attack', 'ax': 0, 'amp': -1.6}] if sx < 0 else [{'t': 'attack', 'ax': 0, 'amp': -0.4}]))
        m.box(ar, (11.5 * sx - 2.5, -5, -2.5), (5, 14, 5), plate_s)
        m.box(ar, (11.5 * sx - 3, 7, -3), (6, 6, 6), plate)
        for k in range(3):
            m.box(ar, (11.5 * sx - 2.2 + k * 1.7, 13, -3), (1, 3, 1), flat(arm_l))
    # the abyssal spear in the right hand
    m.box('arm_r', (-12.25, -19, -9.75), (1.5, 44, 1.5), gilt)
    m.box('arm_r', (-14.5, -18, -10.5), (6, 1.5, 3), gilt)

    def blade(ctx):
        if ctx.face not in ('left', 'right'):
            return None
        y = -ctx.L[:, 1] - 19.5  # height above the guard
        z = ctx.L[:, 2] + 9
        w = 2.4 * (1 - clamp01(y / 12) ** 1.6)
        return (np.abs(z) < w) & (y >= 0) & (y < 12)

    def blade_col(ctx):
        z = np.abs(ctx.L[:, 2] + 9)
        rgb = mix(C('#3a2a2e'), C('#9c8a90'), clamp01(1 - z / 2.4))
        edge = z > 1.6
        g = np.where(edge[:, None], C(red)[None, :], 0.0)
        rgb = np.where(edge[:, None], C(red)[None, :], rgb)
        return rgb, g, blade(ctx)
    m.box('arm_r', (-11.5, -32, -12), (0, 13, 6), blade_col)
    # horned helm
    m.part('head', 'chest', pivot=(0, -9, -0.5), anim=[{'t': 'head', 'k': 1.0}])
    m.box('head', (-4.5, -18, -5), (9, 9, 9), plate)
    for sx in (-1, 1):
        m.decal(fn_decal(lambda c, sx=sx: (np.abs(c.L[:, 1] - (-14 + 0.35 * sx * (c.L[:, 0] - 2.5 * sx))) < 0.45) & (np.abs(c.L[:, 0] - 2.2 * sx) < 1.6), col=glow_r, glow=True, faces=('front',)), parts=('head',))
        h1 = 'horn_' + ('l' if sx > 0 else 'r')
        m.part(h1, 'head', pivot=(4 * sx, -15, -1), rot=(-10, 0, -70 * sx))
        m.box(h1, (4 * sx - 1.5, -21, -2.5), (3, 6, 3), gilt)
        h2 = h1 + '2'
        m.part(h2, h1, pivot=(4 * sx, -20.5, -1), rot=(-15, 0, 50 * sx))
        m.box(h2, (4 * sx - 1.25, -26, -2.25), (2.5, 6, 2.5), m_metal('#3a2a2e', arm_d, '#8a7a80'))
        h3 = h1 + '3'
        m.part(h3, h2, pivot=(4 * sx, -25.5, -1), rot=(-10, 0, 35 * sx))
        m.box(h3, (4 * sx - 0.75, -30, -1.75), (1.5, 5, 1.5), pick(lambda c: c.L[:, 1] < -28.5, flat(red, glow_r), flat('#3a2a2e')))
    for k, x in enumerate((-3, -1.5, 0, 1.5, 3)):
        hgt = 3 if x == 0 else 2.5 if abs(x) < 2 else 2
        m.box('head', (x - 0.5, -18 - hgt, -3.5), (1, hgt, 1), pick(lambda c: c.L[:, 1] < c.cube.o[1] + 1, flat(red, glow_r), flat(arm_l)))
    return m


# ============================================================================ 10. Will of Heaven (painted boss art and the heaven eye, region 10)

def will_of_heaven():
    m = Model('will_of_heaven', scale=1.3, hover=4, shadow=1.1)
    white, lav, lav_d, cream = '#fbf6f6', '#c6b8de', '#a093a6', '#f8ead6'
    gold, gold_d, purple, violet = '#e7be86', '#be9266', '#a58af1', '#6f5ed0'
    hand, hand_d, hand_l = '#867071', '#3c2c30', '#c5b2b1'

    def bolt(ctx):  # the purple lightning that runs down its centre in the boss art
        x = ctx.L[:, 0] + 1.2 * np.sin(ctx.L[:, 1] * 0.9) + 0.6 * np.sin(ctx.L[:, 1] * 2.3)
        return (ctx.face == 'front') & (np.abs(x) < 0.45)
    robe = with_glow(m_robe(white, lav, '#ffffff', period=3.5, seed=131, trim=gold, trim_mask=lambda c: (c.L[:, 1] > c.cube.o[1] + c.cube.s[1] - 1.5)), bolt, col=purple)
    m.part('clouds', pivot=(0, 24, 0), anim=[{'t': 'spin', 'ax': 1, 'f': 0.01}])
    cloud = m_fur('#f4f0f8', '#b8b0cc', '#ffffff', seed=132, sx=0.4, sy=0.4, contrast=0.6)
    for k in range(7):
        ang = k * 2 * math.pi / 7
        r = 9 + (k % 2) * 3
        cx, cz = r * math.cos(ang), r * math.sin(ang)
        w = 8 + (k % 3) * 2
        m.box('clouds', (cx - w / 2, 19 - (k % 2) * 2, cz - w / 2), (w, 5 + (k % 2) * 2, w), cloud)
    m.part('body', pivot=(0, 10, 0), anim=[{'t': 'bob', 'ax': 1, 'amp': 1.0, 'f': 0.06}])
    m.box('body', (-10, 13, -7.5), (20, 7, 15), robe)
    m.box('body', (-8, 1, -6), (16, 13, 12), robe)
    m.part('chest', 'body', pivot=(0, 2, 0), anim=[{'t': 'attack', 'ax': 0, 'amp': 0.2}])
    m.box('chest', (-7, -10, -5), (14, 13, 10), robe)
    m.box('chest', (-9.5, -12, -6), (19, 4, 12), m_robe(cream, gold_d, '#fff8e8', period=2.5, seed=133, trim=gold, trim_mask=lambda c: (c.L[:, 1] > c.cube.o[1] + c.cube.s[1] - 1)))
    m.part('head', 'chest', pivot=(0, -11, 0), anim=[{'t': 'head', 'k': 1.0}])
    hood = m_robe(white, lav, '#ffffff', period=3.0, seed=134)
    m.box('head', (-5.5, -24, -6), (11, 13, 12), hood)
    m.box('head', (-2.5, -27, -3), (5, 3, 7), hood)
    # the face is a single heavenly eye in a dark hollow

    def face(ctx, rgb, g, a):
        if ctx.face != 'front':
            return None
        x, y = ctx.L[:, 0], ctx.L[:, 1] + 17
        hollow = (np.abs(x) < 4.2) & (y > -5.5) & (y < 6) & ((y > -2.5) | (np.hypot(x, y + 2.5) < 4.2))
        rgb = np.where(hollow[:, None], C('#140c1c')[None, :], rgb)
        e = np.hypot(x / 3.6, y / 2.2)
        sclera = e < 1.0
        iris = np.hypot(x, y) < 1.7
        pupil = np.hypot(x, y) < 0.75
        col = np.where(iris[:, None], C('#e8a33a')[None, :], C('#fff8ea')[None, :])
        col = np.where((np.hypot(x, y) < 1.15)[:, None] & iris[:, None], C('#ffd06b')[None, :], col)
        col = np.where(pupil[:, None], C('#1a1228')[None, :], col)
        rgb = np.where(sclera[:, None], col, rgb)
        g = g.copy()
        lit = sclera & ~pupil
        g[lit, :3] = col[lit]
        g[lit, 3] = 1.0
        return rgb, g, a
    m.decal(face, parts=('head',))
    for side, sx in (('l', 1), ('r', -1)):
        sl = 'sleeve_' + side
        m.part(sl, 'chest', pivot=(8 * sx, -9, 0), rot=(-35, 0, -32 * sx), anim=[{'t': 'idle', 'ax': 2, 'amp': 0.06 * sx, 'f': 0.07}, {'t': 'attack', 'ax': 0, 'amp': -0.8}])
        m.box(sl, (8 * sx - 2.5, -9, -3), (5, 12, 6), robe)
        m.box(sl, (8 * sx - 3.5, 2, -4), (7, 4, 8), robe)
        m.box(sl, (8 * sx - 3, 6, -2), (6, 6, 3), m_stone(hand, hand_d, hand_l, cell=2.5, seed=135))
        for k in range(4):
            m.box(sl, (8 * sx - 2.8 + k * 1.5, 11, -2.5), (1, 4.5, 1.5), m_metal(hand_l, hand_d, '#e8dcd8'))
        m.box(sl, (8 * sx + 3.2 * sx - (1 if sx > 0 else 0), 7, -2.5), (1, 3.5, 1.5), m_metal(hand_l, hand_d, '#e8dcd8'))

    # halo wheel with the eight trigrams, turning behind it
    TRIGRAMS = ['111', '011', '101', '001', '110', '010', '100', '000']

    def halo(ctx):
        if ctx.face not in ('front', 'back'):
            return None, None
        x, y = ctx.L[:, 0], ctx.L[:, 1] + 16
        r = np.hypot(x, y)
        ang = np.arctan2(y, x)
        outer = (r > 20.5) & (r < 22.5)
        inner = (r > 14) & (r < 15)
        spokes = (np.abs(((ang / (2 * math.pi) * 8) % 1.0) - 0.5) > 0.47) & (r > 15) & (r < 20.5)
        crosses = np.zeros(ctx.n, bool)
        for k in range(8):
            a0 = k * math.pi / 4 + math.pi / 8
            cx, cy = 23.0 * math.cos(a0), 23.0 * math.sin(a0)
            crosses |= ((np.abs(x - cx) < 0.5) & (np.abs(y - cy) < 2.4)) | ((np.abs(y - cy - 0.6) < 0.5) & (np.abs(x - cx) < 1.6))
        bars = np.zeros(ctx.n, bool)
        sector = np.floor(((ang + math.pi / 8) % (2 * math.pi)) / (math.pi / 4)).astype(int)
        for k, code in enumerate(TRIGRAMS):
            a0 = k * math.pi / 4
            u = x * math.cos(a0) + y * math.sin(a0)       # radial
            v = -x * math.sin(a0) + y * math.cos(a0)      # tangential
            for line, bit in enumerate(code):
                rr = 16.2 + line * 1.4
                on = (np.abs(u - rr) < 0.4) & (np.abs(v) < 2.6)
                if bit == '0':
                    on &= np.abs(v) > 0.6
                bars |= on & (sector == k)
        shape = outer | inner | spokes | crosses | bars
        return shape, r
    def halo_col(ctx):
        shape, r = halo(ctx)
        if shape is None:
            return _col(C(gold), ctx.n), None, None
        rgb = mix(C('#fff4d0'), C(gold), clamp01((r - 14) / 9))
        return rgb, rgb, shape
    m.part('halo', 'chest', pivot=(0, -16, 9), anim=[{'t': 'spin', 'ax': 2, 'f': 0.02}])
    m.box('halo', (-24, -40, 9), (48, 48, 0), halo_col)

    def ring2(ctx):
        if ctx.face not in ('front', 'back'):
            return _col(C(gold), ctx.n), None, None
        x, y = ctx.L[:, 0], ctx.L[:, 1] + 16
        r = np.hypot(x, y)
        ang = np.arctan2(y, x)
        dash = (np.abs(r - 11.5) < 0.5) & ((np.floor((ang + math.pi) / (2 * math.pi) * 36) % 2) == 0)
        rgb = _col(C('#fff0c0'), ctx.n)
        return rgb, rgb, dash
    m.part('halo2', 'chest', pivot=(0, -16, 8.5), anim=[{'t': 'spin', 'ax': 2, 'f': -0.035}])
    m.box('halo2', (-12.5, -28.5, 8.5), (25, 25, 0), ring2)
    return m


ALL = [crimson_serpent, jadewing_roc, flamecrown_lion, thunder_qilin, glacier_kun, four_axis_titan,
       storm_phoenix, star_devouring_toad, abyssal_devil_lord, will_of_heaven]

def heart_demon_glow(path):
    """Burning eyes and a cracked heart for the heart demon, in the player-skin layout (64 x 64)."""
    from PIL import Image
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    px = im.load()
    eye, heart = (255, 48, 40, 255), (200, 26, 40, 255)
    for ox, oy in ((8, 8), (40, 8)):          # face and hat layer
        for x in (1, 2, 5, 6):
            px[ox + x, oy + 4] = eye
    outline = [(1, 0), (2, 0), (4, 0), (5, 0), (0, 1), (3, 1), (6, 1), (1, 2), (3, 3), (5, 2), (2, 3), (4, 3), (3, 4)]
    for ox, oy in ((20, 21), (20, 37)):       # chest and jacket layer
        for x, y in outline:
            px[ox + x, oy + y] = heart
    im.save(path)


if __name__ == '__main__':
    assets = sys.argv[1]
    prev = sys.argv[2] if len(sys.argv) > 2 else None
    only = sys.argv[3].split(',') if len(sys.argv) > 3 else None
    import os
    os.makedirs(os.path.join(assets, 'textures', 'entity'), exist_ok=True)
    heart_demon_glow(os.path.join(assets, 'textures', 'entity', 'heart_demon_glow.png'))
    for fn in ALL:
        if only and fn.__name__ not in only:
            continue
        m = fn()
        m.write(assets)
        print(m.id, 'texture', m.tw, 'x', m.th, 'parts', len(m.order))
        if prev:
            import os
            os.makedirs(prev, exist_ok=True)
            m.preview(os.path.join(prev, m.id + '_a.png'), yaw=35, pitch=15)
            m.preview(os.path.join(prev, m.id + '_b.png'), yaw=-140, pitch=25, age=20)

