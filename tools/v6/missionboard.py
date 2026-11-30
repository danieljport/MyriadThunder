"""Mission board (2.4.17): the notice board's wood, three pinned notes, and the sealed letter item.

textures/gui/mission_board.png   256 x 192, a thin frame and a plain wooden backing (the screen stretches it to its panel)
textures/gui/mission_note_0..2   96 x 64, a pinned paper note: 0 plain (any disciple), 1 a blue ribbon and seal (inner), 2 gold (core).
                                 The top 4 rows and the left 6 columns carry no detail: the text sits there.
textures/item/sealed_letter      16 x 16, a folded letter tied with a cord and sealed with wax.
"""
import random
from PIL import Image
from .ids import *
from .pix import *
from .items import item_def, model_node

PAPER = {'l': hx('#fff6dc'), 'm': hx('#ecd9a8'), 'd': hx('#c4a56a'), 's': hx('#7d6334'), 'r': hx('#fffdf0')}
WAX = {'l': hx('#ff8a70'), 'm': hx('#d03a24'), 'd': hx('#8e1a10'), 's': hx('#4e0a06'), 'r': hx('#ffcfc0')}
INK = (58, 42, 20)


def letter_icon():
    """A folded letter, a little turned: a pale body, a fold line, a cord round the middle and a seal on the knot."""
    ang = 8
    R = lambda pts: rot(pts, ang)
    body = mask(16, lambda u: u.poly(R([(0.16, 0.14), (0.84, 0.14), (0.84, 0.86), (0.16, 0.86)])))
    im = bevel(body, PAPER)
    fold = mask(16, lambda u: u.line(R([(0.16, 0.34), (0.84, 0.34)]), 0.03))
    im = over(im, flat(fold, PAPER['d']))
    cord = mask(16, lambda u: (u.line(R([(0.16, 0.56), (0.84, 0.56)]), 0.045), u.line(R([(0.50, 0.14), (0.50, 0.86)]), 0.045)))
    im = over(im, flat(cord, hx('#8a5a2a')))
    cx, cy = R([(0.50, 0.56)])[0]
    seal = mask(16, lambda u: u.ell(cx, cy, 0.13))
    rim = mask(16, lambda u: u.ell(cx, cy, 0.18))
    hi = mask(16, lambda u: u.ell(cx - 0.05, cy - 0.05, 0.03))
    im = over(im, flat(rim, WAX['d']), flat(seal, WAX['m']), flat(hi, WAX['l']))
    return outline(im, INK)


def board():
    """A notice board: a thin frame of lighter wood and a plain, dark, finely grained backing."""
    rnd = random.Random(2417)
    W, H = 256, 192
    im = Image.new('RGBA', (W, H))
    px = im.load()
    base = hx('#4a331e')
    plank = 32
    for x in range(W):
        pk = x // plank
        tone = 0.96 + 0.08 * ((pk * 37) % 5) / 4
        for y in range(H):
            n = rnd.random() * 0.025
            g = 0.012 if (x % plank) in (0, plank - 1) else 0
            px[x, y] = shade(base, tone + n - g * 12) + (255,)
    # grain: faint long lines along each plank
    for pk in range(W // plank):
        for _ in range(7):
            gx = pk * plank + 3 + rnd.randrange(plank - 6)
            y0 = rnd.randrange(H); ln = 20 + rnd.randrange(60)
            for y in range(y0, min(H, y0 + ln)):
                r, g, b, a = px[gx, y]
                px[gx, y] = (r - 5, g - 5, b - 4, 255)
    # the frame: six pixels of lighter wood, lit from the top left
    f = 6
    light, mid, dark = hx('#8a6238'), hx('#6e4a28'), hx('#3e2a16')
    for y in range(H):
        for x in range(W):
            d = min(x, y, W - 1 - x, H - 1 - y)
            if d >= f: continue
            c = mid
            if d == 0: c = dark
            elif d == 1: c = light if (x < W // 2 and y < H // 2) or x < 2 or y < 2 else shade(mid, 0.9)
            elif d >= f - 1: c = dark
            else:
                c = light if (x <= y and x < W - 1 - y and x < f) or (y < f and y <= x and y < W - 1 - x) else mid
                if (x > W - 1 - f) or (y > H - 1 - f): c = shade(mid, 0.85)
            px[x, y] = shade(c, 0.97 + rnd.random() * 0.06) + (255,)
    # a nail in each corner of the frame
    for cx, cy in ((3, 3), (W - 4, 3), (3, H - 4), (W - 4, H - 4)):
        for dy in (-1, 0, 1):
            for dx in (-1, 0, 1):
                px[cx + dx, cy + dy] = hx('#9a9a9a') + (255,) if dx + dy <= 0 else hx('#4a4a4a') + (255,)
        px[cx, cy] = hx('#c8c8c8') + (255,)
    return im


def note(band):
    """A pinned note: pale paper with a shadow, the pin at the top, and for the higher bands a ribbon and seal on the right edge."""
    rnd = random.Random(300 + band)
    W, H = 96, 64
    im = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    px = im.load()
    x0, y0, x1, y1 = 1, 2, 92, 60
    # the shadow, two pixels down and right
    for y in range(y0 + 2, y1 + 3):
        for x in range(x0 + 2, x1 + 3):
            px[x, y] = (0, 0, 0, 90)
    paper = hx('#e9dfc0')
    for y in range(y0, y1 + 1):
        # a ragged torn bottom edge
        cut = y1 - (1 if (y == y1 and rnd.random() < 0.3) else 0)
        for x in range(x0, x1 + 1):
            if y == y1 and (x * 7 + 3) % 11 < 3: continue
            k = 1.0 + (rnd.random() - 0.5) * 0.04 - 0.06 * (y - y0) / (y1 - y0) * (y - y0) / (y1 - y0)
            px[x, y] = shade(paper, k) + (255,)
    # the edge: a darker line round the paper
    edge = hx('#b9aa84')
    for x in range(x0, x1 + 1):
        px[x, y0] = edge + (255,)
    for y in range(y0, y1):
        px[x0, y] = edge + (255,)
        px[x1, y] = shade(edge, 0.9) + (255,)
    # the ribbon and seal of a higher note, down the right edge
    if band > 0:
        rib = hx('#3d6fb0') if band == 1 else hx('#d8a830')
        rd = shade(rib, 0.7)
        rl = shade(rib, 1.2)
        for y in range(y0 + 1, y1 - 1):
            for x in range(x1 - 6, x1 - 1):
                px[x, y] = (rd if x == x1 - 6 or x == x1 - 2 else rib) + (255,)
        for y in range(y0 + 1, y1 - 1, 5):
            px[x1 - 4, y] = rl + (255,)
        sc = (x1 - 4, y0 + 8)
        wax = hx('#2c4f86') if band == 1 else hx('#b07a1a')
        for dy in range(-4, 5):
            for dx in range(-4, 5):
                if dx * dx + dy * dy <= 16:
                    px[sc[0] + dx, sc[1] + dy] = (shade(wax, 0.75) if dx * dx + dy * dy > 9 else wax) + (255,)
        px[sc[0] - 1, sc[1] - 2] = (rl if band == 1 else hx('#ffe58a')) + (255,)
    # the pin: a red head with a highlight, at the top middle
    cx = 48
    for dy in range(-1, 4):
        for dx in range(-2, 3):
            if abs(dx) + max(0, abs(dy - 1) - 0) <= 3 and 0 <= dy + 1 < 6:
                px[cx + dx, 1 + dy] = hx('#a82a1c') + (255,)
    px[cx - 1, 1] = hx('#ff7a62') + (255,)
    px[cx, 3] = hx('#6a1008') + (255,)
    return im


def write_all(c):
    c.save(board(), 'gui/mission_board')
    for b in range(3): c.save(note(b), f'gui/mission_note_{b}')
    c.save(letter_icon(), 'item/sealed_letter')
    c.w('models/item/sealed_letter.json', {"parent": "minecraft:item/generated", "textures": {"layer0": "myriadthunder:item/sealed_letter"}})
    item_def(c, 'sealed_letter', model_node('sealed_letter'))
    return 5
