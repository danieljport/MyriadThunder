"""Family looks (2.5.1.7, WP-L; design w517 section 3.6 item 6 and Addendum B): one part mask per entry of the trees' look
vocabulary, drawn with people.py's Sk on the player skin's UV, plus looks.json (palettes, heights, the files).

    python3 -m v6.looks <assets/myriadthunder>        (run from tools/; tools/resources.py calls write(A) after the skins)

The vocabulary is tools/derive/family_looks.py's lists, in the order of the pack's lookVocab (trees_pack.py), so mask i of a
key is the part the physical descriptions name. The client (client/creature/NpcLooks) composes a family member's texture from
the robe People.skin picks: it repaints the head and hat in the person's skin tone, then lays these masks over it in this order:
face, eyes, brows, mark, style, beard, cut, build, trim, accessory, role_mark.

A mask pixel is applied by its alpha. Its colour: a grey from 1 to 254 is tinted (the part's tint times grey / 200: a face by the
skin tone, eyes by the eye colour, brows, hair and beards by the hair colour, a cut and some accessories by the robe, a trim by the
robe's own accent); pure black, pure white and any colour are drawn as they are (shadows, whites, jade, gold, leather).
Body masks that touch the arms have a _slim twin for the 3 pixel arms of _f skins. Nothing here touches the 901 robe PNGs.
Deterministic: no random draws."""
import importlib.util, json, os, sys
from PIL import Image

from .people import Sk, PARTS

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = 'textures/entity/npc_parts'
KEYS = ['skin', 'hair', 'style', 'face', 'eyes', 'eye_colour', 'brows', 'mark', 'beard', 'build', 'height', 'cut', 'shade', 'trim', 'accessory', 'role_mark']


def family_looks():
    p = os.path.join(HERE, '..', 'derive', 'family_looks.py')
    spec = importlib.util.spec_from_file_location('family_looks', p)
    m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m)
    return m


def vocabulary(fl):
    """The part lists in the pack's lookVocab order (trees_pack.vocabulary): a style or accessory both sexes wear appears once."""
    def once(*lists):
        out = []
        for l in lists:
            for x in l:
                if x not in out: out.append(x)
        return out
    hair = list(fl.HAIR_DARK) + ['silver', 'grey', 'white'] + [h + ' streaked with grey' for h in fl.HAIR_DARK]
    marks = once([m for m in fl.MARKS])
    return {'skin': list(fl.SKIN), 'hair': hair, 'style': once(fl.STYLE_F, fl.STYLE_M, fl.STYLE_CHILD_F, fl.STYLE_CHILD_M),
            'face': list(fl.FACE), 'eyes': list(fl.EYES), 'eye_colour': list(fl.EYE_COL), 'brows': list(fl.BROWS), 'mark': marks,
            'beard': list(fl.BEARD), 'build': list(fl.BUILD) + ['small'], 'height': list(fl.HEIGHT) + ['child'],
            'cut': list(fl.CUT) + ['the inner uniform'], 'shade': list(fl.SHADE), 'trim': list(fl.TRIM),
            'accessory': once(fl.ACC_F, fl.ACC_M), 'role_mark': list(fl.ROLE_MARK.values())}


# ------------------------------------------------------------------ palettes (†: proposals, named by the vocabulary)
SKIN = {'porcelain': (246, 224, 208), 'fair': (238, 206, 178), 'ivory': (240, 216, 186), 'wheat': (224, 186, 142), 'tan': (198, 150, 108), 'bronze': (164, 114, 76)}
HAIR = {'black': (26, 24, 28), 'blue-black': (28, 32, 56), 'dark brown': (60, 42, 32), 'chestnut': (106, 64, 40), 'auburn': (124, 54, 36),
        'silver': (204, 208, 218), 'grey': (148, 148, 154), 'white': (234, 234, 240)}
STREAK = (164, 164, 170)
EYE = {'dark brown': (62, 38, 26), 'black': (22, 20, 22), 'amber': (178, 120, 40), 'grey': (118, 124, 134), 'hazel': (118, 94, 50)}
HEIGHT = {'very short': 0.96, 'short': 0.98, 'average': 1.00, 'tall': 1.02, 'very tall': 1.04, 'child': 0.86}
SHADE = {'lighter': 1.05, 'standard': 1.00, 'darker': 0.95}      # within +-6 % of the robe (D-L1)
TINT = {'face': 'skin', 'eyes': 'eye', 'brows': 'hair', 'mark': 'skin', 'style': 'hair', 'beard': 'hair', 'cut': 'robe', 'build': 'robe',
        'trim': 'trim', 'accessory': 'robe', 'role_mark': 'robe'}
ORDER = ['face', 'eyes', 'brows', 'mark', 'style', 'beard', 'cut', 'build', 'trim', 'accessory', 'role_mark']

JADE, JADE_L, JADE_D = (96, 178, 130), (156, 222, 184), (56, 128, 88)
GOLD, GOLD_D = (242, 199, 107), (190, 146, 62)
SILVER, SILVER_L = (200, 204, 216), (240, 242, 248)
WOOD, WOOD_L = (118, 80, 48), (152, 108, 66)
LEATHER, LEATHER_D = (110, 74, 46), (70, 48, 32)
RED = (184, 40, 54)
K = {'front': 1.0, 'back': 0.82, 'left': 0.88, 'right': 0.88, 'top': 1.08, 'bottom': 0.72}


def grey(v, a=255):
    v = max(1, min(254, int(round(v))))
    return (v, v, v, a)


def lit(c, a=255): return (int(c[0]), int(c[1]), int(c[2]), a)


class M:
    """One mask: a 64 by 64 clear image with Sk's part and face addressing; f* helpers write tinted greys shaded by side."""
    def __init__(self, slim=False):
        self.im = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); self.s = Sk(self.im, slim)

    def g(self, part, side, x, y, v=200, a=255): self.s.p(part, side, x, y, grey(v * K[side], a))
    def c(self, part, side, x, y, col, a=255): self.s.p(part, side, x, y, lit(col, a))
    def rect(self, part, side, x0, y0, x1, y1, v=200, a=255):
        for y in range(y0, y1):
            for x in range(x0, x1): self.g(part, side, x, y, v, a)
    def crect(self, part, side, x0, y0, x1, y1, col, a=255):
        for y in range(y0, y1):
            for x in range(x0, x1): self.c(part, side, x, y, col, a)
    def rows(self, part, y0, y1, v=200, sides=('front', 'back', 'left', 'right'), a=255):
        for side in sides:
            _, _, w, h = self.s.face(part, side)
            self.rect(part, side, 0, y0, w, min(y1, h), v, a)
    def crows(self, part, y0, y1, col, sides=('front', 'back', 'left', 'right'), a=255):
        for side in sides:
            _, _, w, h = self.s.face(part, side)
            self.crect(part, side, 0, y0, w, min(y1, h), col, a)
    def width(self, part, side): return self.s.face(part, side)[2]


# ------------------------------------------------------------------ the head: face shapes, eyes, brows, marks, beards
def face(name):
    m = M()
    F = 'front'
    if name == 'oval': [m.g('head', F, x, y, v) for x, y, v in ((0, 6, 184), (7, 6, 184), (0, 7, 172), (7, 7, 172), (3, 5, 190))]
    if name == 'round': [m.g('head', F, x, y, v) for x, y, v in ((1, 5, 216), (6, 5, 216), (0, 5, 206), (7, 5, 206))]
    if name == 'square':
        for x, y in ((0, 6), (0, 7), (7, 6), (7, 7)): m.g('head', F, x, y, 160)
        for x, y in ((1, 7), (6, 7)): m.g('head', F, x, y, 176)
    if name == 'long':
        for y in range(1, 8): m.g('head', F, 0, y, 186); m.g('head', F, 7, y, 186)
        m.g('head', F, 3, 7, 186); m.g('head', F, 4, 7, 186)
    if name == 'heart-shaped':
        for x in range(1, 7): m.g('head', F, x, 2, 212)
        for x, y in ((0, 6), (0, 7), (1, 7), (7, 6), (7, 7), (6, 7)): m.g('head', F, x, y, 164)
    for x in (3, 4): m.g('head', F, x, 6, 144)            # the mouth, a shade of the skin
    m.g('head', F, 3, 5, 186) if name != 'oval' else None  # the shadow of the nose
    return m


def eyes(name):
    m = M(); F = 'front'; W = (246, 244, 238)
    def pair(fn):
        fn(1, 2); fn(6, 5)
    if name in ('almond', 'round', 'hooded', 'deep-set'):
        pair(lambda o, i: (m.c('head', F, o, 4, W), m.g('head', F, i, 4, 200)))
    if name == 'round': pair(lambda o, i: m.g('head', F, i, 5, 170))
    if name == 'narrow': pair(lambda o, i: (m.g('head', F, i, 4, 150), m.c('head', F, o, 4, (0, 0, 0), 60)))
    if name == 'hooded': pair(lambda o, i: (m.c('head', F, o, 3, (0, 0, 0), 70), m.c('head', F, i, 3, (0, 0, 0), 70)))
    if name == 'upturned': pair(lambda o, i: (m.g('head', F, i, 4, 200), m.c('head', F, o, 3, W)))
    if name == 'deep-set':
        pair(lambda o, i: (m.c('head', F, o, 5, (0, 0, 0), 70), m.c('head', F, i, 5, (0, 0, 0), 70), m.c('head', F, o, 3, (0, 0, 0), 60)))
    return m


def brows(name):
    m = M(); F = 'front'
    if name == 'straight': [m.g('head', F, x, 3, 160) for x in (1, 2, 5, 6)]
    if name == 'arched': [m.g('head', F, x, y, 160) for x, y in ((1, 3), (2, 2), (5, 2), (6, 3))]
    if name == 'heavy':
        [m.g('head', F, x, 3, 140) for x in (0, 1, 2, 5, 6, 7)]; [m.g('head', F, x, 2, 150) for x in (1, 2, 5, 6)]
    if name == 'thin': [m.g('head', F, x, 3, 180, 200) for x in (2, 5)]
    if name == 'slanting': [m.g('head', F, x, y, 160) for x, y in ((1, 2), (2, 3), (5, 3), (6, 2))]
    return m


def mark(name, slim):
    m = M(slim); F = 'front'
    MOLE = (72, 42, 32); SCAR = (214, 160, 150)
    if name == 'a mole by the lip': m.c('head', F, 5, 6, MOLE)
    if name == 'a mole under one eye': m.c('head', F, 6, 5, MOLE)
    if name == 'a scar through one brow': m.c('head', F, 6, 2, SCAR); m.c('head', F, 6, 3, SCAR); m.c('head', F, 5, 2, SCAR, 160)
    if name == 'a scar on the cheek': m.c('head', F, 1, 5, SCAR); m.c('head', F, 2, 6, SCAR); m.c('head', F, 1, 6, SCAR, 140)
    if name == 'freckles': [m.c('head', F, x, y, (120, 68, 40), 90) for x, y in ((1, 5), (2, 6), (5, 6), (6, 5), (0, 5), (7, 6))]
    if name == 'a beauty mark on the cheek': m.c('head', F, 2, 5, (40, 24, 24))
    if name == 'a chipped front tooth': m.c('head', F, 3, 6, (244, 240, 226)); m.c('head', F, 4, 6, (60, 30, 30))
    if name == 'a burn scar on one hand':
        w = m.width('rarm', 'front')
        for x, y, a in ((0, 10, 255), (1, 10, 200), (0, 11, 200), (w - 1, 11, 160)): m.c('rarm', F, x, y, (198, 120, 110), a)
        m.c('rarm', 'right', 3, 10, (198, 120, 110), 180)
    return m


def beard(name):
    m = M(); F = 'front'
    if name == 'a thin moustache': [m.g('head', F, x, 5, 176) for x in (2, 3, 4, 5)]
    if name == 'a goatee':
        for x, y in ((3, 7), (4, 7)): m.g('head', F, x, y, 190)
        m.g('hat', F, 3, 7, 200); m.g('hat', F, 4, 7, 200)
    if name in ('a short beard', 'a long beard'):
        for x in range(8): m.g('head', F, x, 7, 190)
        for x in (0, 1, 6, 7): m.g('head', F, x, 6, 186)
        for x in (2, 5): m.g('head', F, x, 5, 176)
        for side in ('right', 'left'):
            xs = (5, 6, 7) if side == 'right' else (0, 1, 2)
            for x in xs:
                for y in (5, 6, 7): m.g('head', side, x, y, 186)
    if name == 'a long beard':
        for x in range(1, 7): m.g('hat', F, x, 7, 206)
        for x in range(2, 6): m.g('hat', F, x, 6, 200)
        for y in range(0, 3):
            for x in range(2 + (y > 1), 6 - (y > 1)): m.g('jacket', F, x, y, 196 - y * 6)
    if name == 'side whiskers':
        for y in (4, 5, 6): m.g('head', F, 0, y, 180); m.g('head', F, 7, y, 180)
        for y in (3, 4, 5, 6): m.g('head', 'right', 7, y, 186); m.g('head', 'left', 0, y, 186)
    return m


# ------------------------------------------------------------------ hair styles
def cap(m, fringe, sides, back, top=True):
    """The hair every style has: the top of the head, a fringe of `fringe` rows, the sides and back down to row sides and back."""
    if top:
        for y in range(8):
            for x in range(8): m.g('head', 'top', x, y, 214 if (x + y) % 3 == 0 else 200)
    for y in range(fringe):
        for x in range(8): m.g('head', 'front', x, y, 196 if y == fringe - 1 else 204)
    for side in ('right', 'left'): m.rect('head', side, 0, 0, 8, sides, 200)
    m.rect('head', 'back', 0, 0, 8, back, 200)
    for x in range(0, 8, 3): m.g('head', 'back', x, max(0, back - 1), 176)


def braid(m, part, side, x, y0, y1, w=2):
    for y in range(y0, y1):
        for dx in range(w): m.g(part, side, x + dx, y, 214 if (y + dx) % 2 == 0 else 168)


def style(name):
    m = M()
    T, B, F = 'top', 'back', 'front'
    if name == 'high bun':
        cap(m, 1, 3, 6); m.rect('hat', T, 2, 2, 6, 6, 214); m.rect('hat', T, 3, 3, 5, 5, 230); m.rect('hat', B, 2, 0, 6, 2, 200); m.rect('hat', F, 3, 0, 5, 1, 190)
    elif name == 'twin buns':
        cap(m, 1, 3, 6); m.rect('hat', T, 0, 2, 2, 5, 214); m.rect('hat', T, 6, 2, 8, 5, 214)
        m.rect('hat', 'right', 2, 0, 5, 2, 206); m.rect('hat', 'left', 3, 0, 6, 2, 206)
    elif name == 'low knot':
        cap(m, 2, 4, 7); m.rect('hat', B, 2, 5, 6, 8, 210); m.rect('hat', B, 3, 6, 5, 7, 230)
    elif name == 'long and loose':
        cap(m, 1, 8, 8)
        for y in range(6): m.g('head', F, 0, y, 196); m.g('head', F, 7, y, 196)
        m.rect('hat', 'right', 0, 2, 8, 8, 196, 230); m.rect('hat', 'left', 0, 2, 8, 8, 196, 230); m.rect('hat', B, 0, 1, 8, 8, 204)
        m.rect('jacket', B, 0, 0, 8, 7, 200); [m.g('jacket', B, x, 7, 176) for x in (1, 3, 4, 6)]
    elif name == 'half up with a ribbon':
        cap(m, 1, 6, 8); m.rect('hat', B, 1, 0, 7, 3, 206)
        for x in (3, 4): m.c('hat', B, x, 2, RED)
        m.c('hat', B, 3, 3, RED); m.c('hat', B, 4, 4, RED)
        m.rect('jacket', B, 1, 0, 7, 4, 200)
    elif name == 'single braid':
        cap(m, 1, 4, 8); braid(m, 'hat', B, 3, 4, 8); braid(m, 'jacket', B, 3, 0, 10)
    elif name == 'crown braid':
        cap(m, 1, 3, 6)
        for side in (F, 'right', 'left', B):
            for x in range(8): m.g('hat', side, x, 0, 220 if x % 2 == 0 else 170); m.g('hat', side, x, 1, 170 if x % 2 == 0 else 214) if side != F else None
    elif name == 'coiled chignon':
        cap(m, 1, 4, 7)
        for x, y, v in ((2, 3, 214), (3, 3, 230), (4, 3, 214), (5, 3, 170), (2, 4, 170), (3, 4, 214), (4, 4, 170), (5, 4, 214), (2, 5, 214), (3, 5, 170), (4, 5, 230), (5, 5, 214), (3, 6, 200), (4, 6, 200)):
            m.g('hat', B, x, y, v)
    elif name == 'side plait':
        cap(m, 1, 4, 7); braid(m, 'hat', 'left', 0, 2, 8); braid(m, 'jacket', F, 6, 0, 5)
    elif name == 'high ponytail':
        cap(m, 1, 3, 6); m.rect('hat', T, 3, 5, 5, 8, 220); m.rect('hat', B, 3, 0, 5, 6, 206); m.rect('jacket', B, 3, 0, 5, 4, 196)
    elif name == 'topknot':
        cap(m, 1, 2, 5); m.rect('hat', T, 3, 3, 5, 5, 226); m.rect('hat', F, 3, 0, 5, 1, 210)
    elif name == 'half up and long':
        cap(m, 1, 6, 8); m.rect('hat', T, 3, 2, 5, 5, 220); m.rect('jacket', B, 1, 0, 7, 5, 200)
    elif name == 'low tail':
        cap(m, 1, 3, 6); m.rect('hat', B, 3, 6, 5, 8, 210); m.rect('jacket', B, 3, 0, 5, 6, 196)
    elif name == 'cropped short':
        cap(m, 1, 2, 4)
        for x in range(0, 8, 2): m.g('head', 'top', x, 0, 226)
    elif name == 'crown knot':
        cap(m, 1, 2, 5); m.rect('hat', T, 2, 2, 6, 6, 214); m.rect('hat', T, 3, 3, 5, 5, 232); m.rect('hat', F, 2, 0, 6, 2, 206)
    elif name == 'braided tail':
        cap(m, 1, 3, 6); braid(m, 'hat', B, 3, 5, 8); braid(m, 'jacket', B, 3, 0, 9)
    elif name == 'swept back and tied':
        cap(m, 0, 3, 7)
        for x in range(8): m.g('head', 'top', x, 7, 226)
        m.rect('hat', B, 3, 3, 5, 6, 214); m.g('hat', B, 3, 6, 190)
    elif name == 'twin tufts':
        cap(m, 1, 2, 4)
        for x, y in ((1, 1), (2, 1), (1, 2), (5, 1), (6, 1), (6, 2)): m.g('hat', T, x, y, 224)
        m.rect('hat', 'right', 3, 0, 6, 1, 210); m.rect('hat', 'left', 2, 0, 5, 1, 210)
    elif name == 'short with a fringe':
        cap(m, 2, 3, 5)
    elif name == 'two braids':
        cap(m, 1, 4, 6); braid(m, 'hat', 'right', 5, 3, 8); braid(m, 'hat', 'left', 1, 3, 8)
    elif name == 'small bun':
        cap(m, 1, 3, 5); m.rect('hat', T, 3, 3, 5, 5, 224)
    elif name == 'small topknot':
        cap(m, 1, 2, 4); m.rect('hat', T, 3, 3, 5, 5, 226); m.g('hat', F, 3, 0, 206); m.g('hat', F, 4, 0, 206)
    elif name == 'shaved with a forelock':
        for y in range(8):
            for x in range(8): m.c('head', 'top', x, y, (0, 0, 0), 40)
        for side in ('right', 'left', 'back'): m.crect('head', side, 0, 0, 8, 2, (0, 0, 0), 34)
        m.rect('head', 'top', 3, 5, 5, 8, 206); m.rect('head', F, 3, 0, 5, 2, 200); m.g('head', F, 3, 2, 186)
    else:
        raise ValueError('no mask for the style ' + name)
    return m


# ------------------------------------------------------------------ the robe: cut, build, trim, accessories, marks of rank
def cut(name, slim):
    m = M(slim); F = 'front'
    if name == 'cross-collar wrap':
        for i in range(5): m.g('jacket', F, 2 + i, i, 150); m.g('jacket', F, 1 + i, i, 226) if i < 4 else None
        m.rows('rsleeve', 11, 12, 186); m.rows('lsleeve', 11, 12, 186)
    elif name == 'straight collar':
        m.rect('jacket', F, 3, 0, 5, 12, 168); m.rect('jacket', F, 1, 0, 7, 1, 232)
        m.rect('jacket', 'back', 1, 0, 7, 1, 226)
        for y in (3, 6, 9): m.c('jacket', F, 3, y, (230, 220, 190)); m.c('jacket', F, 4, y, (230, 220, 190))
    elif name == 'wide sleeves':
        for part in ('rsleeve', 'lsleeve'): m.rows(part, 5, 12, 206); m.rows(part, 11, 12, 160); m.rows(part, 5, 6, 186)
    elif name == 'fitted sleeves with bracers':
        for part in ('rsleeve', 'lsleeve'):
            m.crows(part, 7, 12, LEATHER)
            m.crows(part, 8, 9, LEATHER_D); m.crows(part, 10, 11, LEATHER_D)
    elif name == 'half-sleeve jacket over a robe':
        m.rows('jacket', 0, 10, 160); m.rect('jacket', F, 3, 0, 5, 10, 200, 0); m.rows('jacket', 9, 10, 130)
        m.g('jacket', F, 2, 4, 230); m.g('jacket', F, 5, 4, 230)
        for part in ('rsleeve', 'lsleeve'): m.rows(part, 0, 6, 160); m.rows(part, 5, 6, 130)
    elif name == 'layered robes':
        m.rows('jacket', 9, 12, 228); m.rows('jacket', 11, 12, 150)
        for part in ('rpants', 'lpants'): m.rows(part, 0, 4, 228); m.rows(part, 3, 4, 150); m.rows(part, 8, 9, 170)
    elif name == 'the inner uniform':
        pass   # every head wears it: the head robe People.skin picks is the inner uniform
    else:
        raise ValueError('no mask for the cut ' + name)
    _clear_transparent(m)
    return m


def _clear_transparent(m):
    px = m.im.load()
    for y in range(64):
        for x in range(64):
            if px[x, y][3] == 0: px[x, y] = (0, 0, 0, 0)


def build(name, slim):
    m = M(slim); F = 'front'; Wt, Bk = (255, 255, 255), (0, 0, 0)
    if name == 'slender':
        for y in range(12): m.c('body', F, 3, y, Wt, 30); m.c('body', F, 4, y, Wt, 30); m.c('body', F, 0, y, Bk, 40); m.c('body', F, 7, y, Bk, 40)
    elif name == 'lean':
        for y in range(12): m.c('body', F, 0, y, Bk, 36); m.c('body', F, 7, y, Bk, 36)
    elif name == 'sturdy':
        for y in (2, 3, 4):
            for x in range(1, 7): m.c('body', F, x, y, Wt, 28)
        for x in range(8): m.c('body', F, x, 10, Bk, 30); m.c('body', F, x, 11, Bk, 30)
    elif name == 'broad':
        for part in ('rarm', 'larm'):
            w = m.width(part, 'top')
            for x in range(w):
                for y in range(4): m.c(part, 'top', x, y, Wt, 40)
            m.crows(part, 0, 1, Wt, a=34)
        for y in (0, 1): m.c('body', F, 0, y, Wt, 30); m.c('body', F, 7, y, Wt, 30)
    elif name == 'stout':
        for y in range(5, 10):
            for x in range(1, 7): m.c('body', F, x, y, Wt, 28)
            m.c('body', F, 0, y, Bk, 44); m.c('body', F, 7, y, Bk, 44)
    elif name in ('average', 'small'):
        pass
    else:
        raise ValueError('no mask for the build ' + name)
    return m


def trim(name, slim):
    m = M(slim); F = 'front'
    if name == 'embroidered hem':
        for part in ('rpants', 'lpants'):
            for side in ('front', 'back', 'left', 'right'):
                for x in range(m.width(part, side)):
                    for y in (10, 11):
                        if (x + y) % 2 == 0: m.g(part, side, x, y, 200)
        for x in range(0, 8, 2): m.g('jacket', F, x, 11, 200)
    elif name == 'cloud-pattern border':
        for part in ('rpants', 'lpants'):
            m.rows(part, 11, 12, 200)
            for side in ('front', 'back', 'left', 'right'):
                for x in range(m.width(part, side)):
                    if x % 3 == 0: m.g(part, side, x, 10, 214)
        m.rect('jacket', F, 0, 11, 8, 12, 200)
    elif name == 'contrasting collar':
        for x, y in ((1, 0), (2, 1), (3, 2), (6, 0), (5, 1), (4, 2), (2, 0), (5, 0)): m.g('jacket', F, x, y, 230)
        m.rect('jacket', 'back', 0, 0, 8, 1, 230)
    elif name == 'double band at the cuffs':
        for part in ('rsleeve', 'lsleeve'): m.rows(part, 9, 10, 200); m.rows(part, 11, 12, 200)
    elif name == 'plain hem':
        pass
    else:
        raise ValueError('no mask for the trim ' + name)
    return m


def accessory(name, slim):
    m = M(slim); F, T, B = 'front', 'top', 'back'
    def pin(col, light):
        for x in (1, 2, 3): m.c('hat', T, x, 4, col)
        m.c('hat', T, 0, 4, light); m.c('hat', 'right', 6, 1, col); m.c('hat', 'right', 7, 1, light)
    if name == 'a jade hairpin': pin(JADE, JADE_L)
    elif name == 'a silver hairpin': pin(SILVER, SILVER_L)
    elif name == 'a wooden hairpin': pin(WOOD, WOOD_L)
    elif name == 'a flower hairpin':
        pin((150, 110, 70), (180, 140, 90))
        for x, y in ((0, 3), (1, 3), (0, 5), (1, 5)): m.c('hat', T, x, y, (236, 140, 170))
        m.c('hat', T, 0, 4, (250, 220, 100)); m.c('hat', 'right', 6, 0, (236, 140, 170)); m.c('hat', 'right', 7, 0, (236, 140, 170))
    elif name == 'a hair ribbon':
        for x in range(2, 6): m.c('hat', B, x, 1, RED)
        m.c('hat', B, 3, 2, RED); m.c('hat', B, 4, 3, (150, 30, 44)); m.c('hat', B, 2, 2, (150, 30, 44))
    elif name == 'jade earrings':
        m.c('hat', 'right', 3, 5, (200, 180, 120)); m.c('hat', 'right', 3, 6, JADE); m.c('hat', 'left', 4, 5, (200, 180, 120)); m.c('hat', 'left', 4, 6, JADE)
    elif name == 'a jade pendant':
        for x, y in ((2, 0), (2, 1), (5, 0), (5, 1), (3, 2), (4, 2)): m.c('jacket', F, x, y, (70, 56, 44))
        m.c('jacket', F, 3, 3, JADE); m.c('jacket', F, 4, 3, JADE_D); m.c('jacket', F, 3, 4, JADE_L)
    elif name == 'a beaded bracelet':
        for side in ('front', 'back', 'left', 'right'):
            for x in range(m.width('rsleeve', side)): m.c('rsleeve', side, x, 10, (196, 58, 58) if x % 2 == 0 else (238, 222, 184))
    elif name == 'a folding fan':
        for x, y, c in ((6, 7, (236, 226, 200)), (7, 7, (236, 226, 200)), (6, 8, (210, 196, 160)), (7, 8, (236, 226, 200)), (6, 9, (130, 92, 56))): m.c('jacket', F, x, y, c)
        m.c('jacket', 'left', 0, 7, (236, 226, 200)); m.c('jacket', 'left', 0, 8, (130, 92, 56))
    elif name == 'a sash of a deeper colour':
        m.rows('jacket', 6, 8, 124); m.g('jacket', F, 6, 8, 120); m.g('jacket', F, 6, 9, 112); m.g('jacket', F, 5, 8, 132)
    elif name == 'a headband':
        for side in ('front', 'back', 'left', 'right'): m.rect('hat', side, 0, 2, 8, 3, 128)
        m.g('hat', B, 3, 3, 120); m.g('hat', B, 4, 4, 112)
    elif name == 'prayer beads':
        for i, (x, y) in enumerate(((1, 0), (1, 1), (2, 2), (3, 3), (4, 3), (5, 2), (6, 1), (6, 0))): m.c('jacket', F, x, y, (110, 60, 40) if i % 2 else (156, 94, 52))
        m.c('jacket', F, 3, 4, (180, 40, 40))
    elif name == 'a leather belt pouch':
        for x, y in ((1, 7), (2, 7), (1, 8), (2, 8)): m.c('jacket', F, x, y, LEATHER)
        m.c('jacket', F, 1, 6, LEATHER_D); m.c('jacket', F, 2, 6, LEATHER_D); m.c('jacket', F, 1, 9, LEATHER_D)
    elif name == 'a jade thumb ring':
        m.c('rsleeve', F, 0, 11, JADE); m.c('rsleeve', 'right', 3, 11, JADE_D)
    elif name == 'a pipe at the belt':
        for y in range(6, 10): m.c('jacket', 'right', 2, y, (64, 44, 30))
        m.c('jacket', 'right', 1, 6, (40, 30, 24)); m.c('jacket', 'right', 3, 6, (40, 30, 24)); m.c('jacket', F, 0, 7, (64, 44, 30))
    else:
        raise ValueError('no mask for the accessory ' + name)
    return m


def role_mark(name, slim):
    m = M(slim); F, B = 'front', 'back'
    if name == 'the inner uniform and a crown of office':
        for side in ('front', 'back', 'left', 'right'): m.crect('hat', side, 0, 0, 8, 1, GOLD)
        m.c('hat', F, 3, 0, JADE); m.c('hat', F, 4, 0, JADE)
        for x in range(1, 7): m.c('hat', F, x, 1, GOLD_D)
        for x in range(2, 6): m.c('hat', 'top', x, 7, GOLD); m.c('hat', 'top', x, 6, GOLD_D)
    elif name == "the heir's knotted jade cord":
        for x, y, c in ((5, 5, JADE_D), (5, 6, JADE), (5, 7, JADE_D), (5, 8, JADE), (5, 9, RED), (5, 10, RED), (6, 5, JADE_D)): m.c('jacket', F, x, y, c)
    elif name == 'a ring of keys at the belt':
        for x, y, c in ((1, 7, (90, 84, 70)), (1, 8, (190, 178, 140)), (2, 9, (190, 178, 140)), (0, 9, (160, 150, 118)), (1, 10, (90, 84, 70))): m.c('jacket', F, x, y, c)
    elif name == 'a badge of office at the breast':
        m.crect('jacket', F, 1, 2, 3, 4, (220, 180, 90)); m.c('jacket', F, 1, 2, (150, 40, 40)); m.c('jacket', F, 2, 3, (150, 40, 40))
    elif name == 'lacquered bracers and a short cape':
        for part in ('rsleeve', 'lsleeve'): m.crows(part, 7, 12, (120, 40, 34)); m.crows(part, 9, 10, (200, 160, 80))
        m.crect('jacket', B, 0, 0, 8, 6, (62, 40, 40)); m.crect('jacket', B, 0, 5, 8, 6, (40, 26, 26))
        for side in ('left', 'right'): m.crect('jacket', side, 0, 0, 4, 2, (62, 40, 40))
        for part in ('rsleeve', 'lsleeve'): m.crows(part, 0, 2, (62, 40, 40), sides=('back',))
    elif name == 'a plain apron over the robe':
        m.crect('jacket', F, 1, 5, 7, 12, (226, 220, 204)); m.crect('jacket', F, 1, 11, 7, 12, (200, 194, 178))
        m.c('jacket', F, 0, 5, (190, 184, 170)); m.c('jacket', F, 7, 5, (190, 184, 170))
        for side in ('left', 'right'): m.crect('jacket', side, 0, 5, 4, 6, (190, 184, 170))
        m.crect('jacket', B, 0, 5, 8, 6, (190, 184, 170))
    else:
        raise ValueError('no mask for the mark of rank ' + name)
    return m


# ------------------------------------------------------------------ writing
BODY = {'mark': mark, 'cut': cut, 'build': build, 'trim': trim, 'accessory': accessory, 'role_mark': role_mark}
HEAD = {'face': face, 'eyes': eyes, 'brows': brows, 'style': style, 'beard': beard}


def rgb(c): return [int(c[0]), int(c[1]), int(c[2])]


def write(A):
    """Writes the masks and looks.json under A (assets/myriadthunder). Returns how many files it wrote."""
    v = vocabulary(family_looks())
    out = os.path.join(A, OUT); os.makedirs(out, exist_ok=True)
    files, slim, n = {}, [], 0
    for key in ORDER:
        files[key] = []
        for i, name in enumerate(v[key]):
            fn = f'{key}_{i}'
            if key in HEAD: ims = [(fn, HEAD[key](name))]
            else:
                w, s = BODY[key](name, False), BODY[key](name, True)
                ims = [(fn, w)]
                if list(w.im.getdata()) != list(s.im.getdata()): ims.append((fn + '_slim', s)); slim.append(fn)
            empty = all(p[3] == 0 for p in ims[0][1].im.getdata()) and len(ims) == 1
            if empty: files[key].append(None); continue
            for f, m in ims: m.im.save(os.path.join(out, f + '.png')); n += 1
            files[key].append(fn)
    meta = {
        'about': 'Family looks (2.5.1.7): part masks over the player skin UV, one per entry of the trees look vocabulary (tools/v6/looks.py).',
        'keys': KEYS, 'vocab': v, 'order': ORDER, 'tint': TINT, 'files': files, 'slim': slim,
        'skin': [rgb(SKIN[x]) for x in v['skin']],
        'hair': [rgb(HAIR[x]) if x in HAIR else rgb(HAIR[x.replace(' streaked with grey', '')]) for x in v['hair']],
        'streak': rgb(STREAK), 'streaked': [i for i, x in enumerate(v['hair']) if x.endswith(' streaked with grey')],
        'eye_colour': [rgb(EYE[x]) for x in v['eye_colour']],
        'shade': [SHADE[x] for x in v['shade']], 'height': [HEIGHT[x] for x in v['height']],
    }
    with open(os.path.join(out, 'looks.json'), 'w', encoding='utf-8') as f: json.dump(meta, f, indent=1, ensure_ascii=False)
    return n + 1


if __name__ == '__main__':
    print('npc_parts:', write(sys.argv[1]), 'files')
