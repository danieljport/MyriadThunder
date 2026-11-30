"""Roadside masters (2.4.34, art only): six NPC skins painted over the generic skin().

Keys:  hermit_m|f (undyed hemp robe, gourd, straw sandals, long grey hair with a wooden pin), martial_hermit_m|f (sleeveless jacket, bound scarred forearms,
       headband, cropped hair), remnant_m|f (the lingering will of a dead master: washed-out blue-grey robes with a cyan cast, glowing eyes).
Data:  none. The skins are saved by tools/resources.py through hermit_skins(skin, save_skin, TONES).
"""
from .ids import *
from .people import Sk, C

HEMP = (198, 182, 150)
STRAW = (206, 174, 96)
WOOD = (112, 76, 42)
BAND = (222, 212, 188)
GREY = (176, 176, 184)


def tint(im, col, k):
    px = im.load()
    for x in range(im.width):
        for y in range(im.height):
            p = px[x, y]
            if p[3]: px[x, y] = C(mix(p[:3], col, k), p[3])


def feet(s, straw, tone):
    """Bare ankles and straw sandals on both legs (the base paints dark shoes and a hem there)."""
    for part in ('rleg', 'lleg'):
        s.sides(part, 10, 11, tone, weave=False)
        s.sides(part, 11, 12, straw)
        fx, fy, w, h = s.face(part, 'bottom')
        for y in range(h):
            for x in range(w): s.px[fx + x, fy + y] = C(shade(straw, 0.7))


def paint_hermit(im, female, tone):
    s = Sk(im, False)
    feet(s, STRAW, tone)
    # long grey hair down the back: the back of the head is already hair; carry it over the shoulders on the jacket layer
    s.rect('jacket', 'back', 1, 0, 7, 6, C(shade(GREY, 0.8)))
    s.rect('jacket', 'back', 2, 6, 6, 8, C(shade(GREY, 0.7)))
    # the gourd at the belt: a brown double bulb with a cord
    s.rect('body', 'front', 6, 6, 8, 7, C((120, 84, 44)))
    s.rect('body', 'front', 6, 7, 8, 10, C((184, 132, 60)))
    s.p('body', 'front', 7, 7, C((226, 178, 96)))
    s.p('body', 'front', 6, 9, C((140, 98, 46)))
    # a patch or two on the hemp, a rope sash
    s.p('body', 'front', 2, 9, C(shade(HEMP, 0.82))); s.p('body', 'front', 3, 9, C(shade(HEMP, 0.82)))
    s.p('rarm', 'front', 1, 7, C(shade(HEMP, 0.82)))
    # calm old face: faint cheek lines and grey brows
    for x in (1, 6): s.p('head', 'front', x, 5, C(shade(tone, 0.88)))
    for x in (2, 5): s.p('head', 'front', x, 3, C(GREY))
    if not female:
        # a long thin beard over the chest
        for x in (3, 4): s.p('head', 'front', x, 7, C(GREY))
        s.rect('body', 'front', 3, 0, 5, 2, C(GREY)); s.p('body', 'front', 3, 2, C(shade(GREY, 0.82)))
    return im


def paint_martial(im, female, tone):
    s = Sk(im, False)
    scar = mix(tone, (232, 150, 140), 0.5)
    pale = shade(tone, 0.82)
    # cropped hair: clear the long back and side hair the base paints, then redo a short crop
    for side in ('back',):
        fx, fy, w, h = s.face('head', 'back')
        for y in range(3, h):
            for x in range(w): s.px[fx + x, fy + y] = C(shade(tone, 0.8))
    for side in ('left', 'right'):
        fx, fy, w, h = s.face('head', side)
        for y in range(3, h):
            for x in range(w): s.px[fx + x, fy + y] = C(shade(tone, 0.88))
    hair = s.get('head', 'back', 3, 1)[:3]
    # sleeveless: bare shoulders and upper arms, bound forearms
    for part in ('rarm', 'larm'):
        s.sides(part, 0, 6, tone, weave=False)
        for y in range(6, 12):
            col = BAND if (y % 2 == 0) else shade(BAND, 0.84)
            s.sides(part, y, y + 1, col, weave=False)
        s.p(part, 'front', 1, 1, C(scar)); s.p(part, 'front', 2, 2, C(scar)); s.p(part, 'front', 1, 4, C(pale))
        s.p(part, 'back', 1, 3, C(scar)); s.p(part, 'back', 2, 4, C(scar))
    # the jacket stays open at the chest: a V of skin with a scar across it
    for (y, x0, x1) in ((0, 2, 6), (1, 3, 5), (2, 3, 5), (3, 3, 4), (4, 3, 4)):
        s.rect('body', 'front', x0, y, x1, y + 1, C(shade(tone, 0.98)))
    s.p('body', 'front', 2, 1, C(scar)); s.p('body', 'front', 4, 2, C(scar)); s.p('body', 'front', 3, 3, C(scar))
    # bound shins above bare feet
    feet(s, (70, 52, 40), tone)
    for part in ('rleg', 'lleg'):
        for y in (7, 8, 9):
            s.sides(part, y, y + 1, BAND if y % 2 else shade(BAND, 0.84), weave=False)
    # the headband (hat layer) with a knot and two short tails at the back
    red = (176, 48, 44)
    for side in ('front', 'left', 'right', 'back'):
        s.rect('hat', side, 0, 2, 8, 4, C(red)); s.rect('hat', side, 0, 2, 8, 3, C(shade(red, 1.15)))
    s.p('hat', 'back', 5, 4, C(shade(red, 0.8))); s.p('hat', 'back', 6, 5, C(shade(red, 0.8))); s.p('hat', 'back', 2, 4, C(shade(red, 0.8)))
    # no topknot: the top of the hat layer is clear
    fx, fy, w, h = s.face('hat', 'top')
    for y in range(h):
        for x in range(w): s.px[fx + x, fy + y] = (0, 0, 0, 0)
    # weathered face: a scar over the left eye, a stubble shadow, a firm mouth
    s.p('head', 'front', 5, 2, C(scar)); s.p('head', 'front', 5, 3, C(scar)); s.p('head', 'front', 5, 4, C(scar))
    for x in (2, 3, 4, 5): s.p('head', 'front', x, 7, C(shade(tone, 0.8)))
    if female: s.p('head', 'front', 3, 6, C((176, 84, 80))); s.p('head', 'front', 4, 6, C((176, 84, 80)))
    return im


def paint_remnant(im, female, tone):
    # a cyan wash over everything, then pale glowing eyes and a lighter edge to the hems: a presence rather than a person
    tint(im, (170, 240, 255), 0.22)
    s = Sk(im, False)
    glow = (214, 255, 255)
    for x in (2, 5):
        s.p('head', 'front', x, 4, C(glow))
        s.p('head', 'front', x, 3, C(mix(glow, (60, 120, 160), 0.5)))
    for part in ('rleg', 'lleg', 'rarm', 'larm'):
        s.sides(part, 10, 12, (196, 230, 244), weave=False)
    s.p('head', 'front', 3, 6, C(shade(tone, 0.8))); s.p('head', 'front', 4, 6, C(shade(tone, 0.8)))
    return im


def hermit_skins(skin, save, tones):
    for female in (False, True):
        sx = 'f' if female else 'm'
        t = tones[2]
        im = skin(HEMP, (150, 132, 100), (130, 100, 62), GREY, t, female, 'town', 1240 + female)
        # the base's topknot pin is in the trim colour: a wooden pin
        im.putpixel((43, 3), C(WOOD)); im.putpixel((44, 4), C(WOOD))
        save(paint_hermit(im, female, t), f'hermit_{sx}')
        t = mix(tones[2], (120, 80, 60), 0.3)
        im = skin((86, 58, 40), (60, 40, 26), (52, 36, 26), (30, 24, 22), t, False, 'disciple', 1242 + female)
        save(paint_martial(im, female, t), f'martial_hermit_{sx}')
        t = (196, 222, 234)
        im = skin((176, 196, 214), (214, 232, 244), (128, 152, 178), (214, 228, 240), t, female, 'elder', 1244 + female)
        save(paint_remnant(im, female, t), f'remnant_{sx}')
