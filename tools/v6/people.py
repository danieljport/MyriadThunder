"""Sect uniforms (wave 2b). Extends the skin generator in tools/resources.py: skin() still paints the base (head, face, hair, robe, collar, sash, hem)
and dress() adds what tells sects and ranks apart: overlay layers (coat, mantle, shoulder pieces, long robe), head gear, hair, face marks, sect
motifs and an emblem. Five tiers, outer to leader, so an outer, an inner and a core disciple are different at a glance:

  disciple  pale undyed cloth, bare forearms, trousers, a plain headband              (outer disciples)
  inner     robe in the sect colour, light collar, accent cuffs and hem, hairpin, jade pendant
  core      dark coat over the sect robe, accent trim, shoulder pieces, hair crown, emblem on chest and back
  elder     long layered coat, heavy gold trim, shoulder mantle, white hair, emblem
  leader    bright coat, gold double trim, wide mantle, crown with tassels, large emblem   (leaders and ancestors)

The second skin layer is used (hat, jacket, sleeves, pants), which the NPC renderer draws. Everything is drawn here; no painted art is copied."""
import zlib
import random
from .ids import SECT_RAMP, SECT_ACCENT, custom, hx, mix, shade

TIERS = ['disciple', 'inner', 'core', 'elder', 'leader']
DRAWN_TIERS = ('disciple', 'inner', 'core')   # 2.5.1.9: written from the drawn gender skins by tools/v6/skins25.py, no longer generated here
PARTS = {'head': (0, 0, 8, 8, 8), 'body': (16, 16, 8, 12, 4), 'rarm': (40, 16, 4, 12, 4), 'larm': (32, 48, 4, 12, 4), 'rleg': (0, 16, 4, 12, 4), 'lleg': (16, 48, 4, 12, 4),
         'hat': (32, 0, 8, 8, 8), 'jacket': (16, 32, 8, 12, 4), 'rsleeve': (40, 32, 4, 12, 4), 'lsleeve': (48, 48, 4, 12, 4), 'rpants': (0, 32, 4, 12, 4), 'lpants': (0, 48, 4, 12, 4)}
SLIM = ('rarm', 'larm', 'rsleeve', 'lsleeve')
SIDES = ('front', 'back', 'left', 'right')

# the palettes of Appendix A, plus the legacy dojo
PAL = {s: (SECT_RAMP[s]['l'], SECT_RAMP[s]['m'], SECT_RAMP[s]['s'], SECT_ACCENT[s]) for s in SECT_RAMP}
PAL['tigercrane'] = (hx('#fbeac0'), hx('#e0902c'), hx('#4a2a10'), hx('#2a1a12'))
SECT_LIST = ['thunder', 'furnace', 'sword', 'ironmountain', 'tigercrane', 'vajra', 'cauldron', 'bagua', 'evergreen', 'starpalace',
             'bloodmoon', 'poison', 'soul', 'wind', 'frost', 'verdant', 'taijisword', 'phoenix', 'dragon']
VARIANTS = 4   # looks per rank and sex within a sect: the base one and three more, picked by the member's id (People.skin)
EXTRA_HAIR = [(70, 44, 30), (96, 64, 40), (34, 28, 24), (120, 86, 52)]
def hair_variant(sect, hair, v, n, elder_m=False):
    """The hair of look v: grey and white heads stay grey and white, sects with a signature hair keep its hue but shift its depth, the rest take a brown or black."""
    if elder_m: return tuple(max(0, min(255, int(c * (0.92, 1.0, 0.84)[v - 1]))) for c in hair)
    if sect in HAIR_OF: return tuple(max(0, min(255, int(c * (0.8, 1.2, 0.9)[v - 1]))) for c in hair)
    return EXTRA_HAIR[(n + v) % len(EXTRA_HAIR)]
HAIR_OF = {'thunder': (24, 26, 60), 'frost': (206, 224, 240), 'bloodmoon': (52, 12, 16), 'poison': (52, 26, 72), 'soul': (190, 200, 214), 'wind': (92, 66, 40),
           'phoenix': (92, 26, 22), 'dragon': (22, 52, 58), 'furnace': (46, 24, 20), 'verdant': (60, 44, 34), 'starpalace': (30, 30, 70)}
WHITE_HAIR = (232, 232, 238)
EMBLEM = {   # 5 x 5, # accent, + light
    'thunder': ['..#..', '.##..', '####.', '..##.', '.#...'], 'furnace': ['..#..', '.###.', '.#+#.', '#+++#', '.###.'],
    'sword': ['..#..', '..#..', '#####', '..#..', '..#..'], 'ironmountain': ['..#..', '.###.', '.#+#.', '#####', '#####'],
    'tigercrane': ['#.#.#', '#.#.#', '#.#.#', '#.#.#', '.###.'], 'vajra': ['..#..', '.#+#.', '#+++#', '.#+#.', '..#..'],
    'cauldron': ['#####', '#+++#', '.###.', '.###.', '#...#'], 'bagua': ['#####', '.....', '##.##', '.....', '#####'],
    'evergreen': ['.#...', '.##..', '.+##.', '..##.', '..#..'], 'starpalace': ['..#..', '..#..', '#####', '.###.', '.#.#.'],
    'bloodmoon': ['.###.', '#....', '#....', '#....', '.###.'], 'poison': ['.###.', '#+#+#', '.###.', '.#.#.', '.....'],
    'soul': ['..#..', '.#+#.', '#+++#', '#+++#', '#.#.#'], 'wind': ['.###.', '#...#', '#.##.', '#....', '.###.'],
    'frost': ['#.#.#', '.###.', '#####', '.###.', '#.#.#'], 'verdant': ['.#.#.', '#+#+#', '.###.', '..#..', '..#..'],
    'taijisword': ['.###.', '#+++#', '#+#.#', '#...#', '.###.'], 'phoenix': ['#...#', '##.##', '.###.', '..#..', '.#.#.'],
    'dragon': ['##...', '.##..', '..##.', '.###.', '#..##'],
}


def C(c, a=255): return (int(c[0]), int(c[1]), int(c[2]), a)


class Sk:
    def __init__(self, im, slim):
        self.im, self.px, self.slim = im, im.load(), slim

    def box(self, part):
        ox, oy, w, h, d = PARTS[part]
        return ox, oy, (3 if self.slim and part in SLIM else w), h, d

    def face(self, part, side):
        ox, oy, w, h, d = self.box(part)
        return {'top': (ox + d, oy, w, d), 'bottom': (ox + d + w, oy, w, d), 'right': (ox, oy + d, d, h), 'front': (ox + d, oy + d, w, h),
                'left': (ox + d + w, oy + d, d, h), 'back': (ox + 2 * d + w, oy + d, w, h)}[side]

    def p(self, part, side, x, y, c):
        fx, fy, w, h = self.face(part, side)
        if 0 <= x < w and 0 <= y < h: self.px[fx + x, fy + y] = c if len(c) == 4 else C(c)

    def get(self, part, side, x, y):
        fx, fy, w, h = self.face(part, side)
        return self.px[fx + x, fy + y]

    def rect(self, part, side, x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1): self.p(part, side, x, y, c)

    def sides(self, part, y0, y1, c, faces=SIDES, weave=True):
        """Paint rows y0 to y1 on the four upright faces of a part, with a faint weave so cloth is not flat."""
        for side in faces:
            fx, fy, w, h = self.face(part, side)
            k = {'front': 1.0, 'back': 0.82, 'left': 0.88, 'right': 0.88}[side]
            for y in range(y0, min(y1, h)):
                for x in range(w):
                    col = shade(c, k * (1.05 if weave and (x + y) % 2 == 0 else 1.0))
                    self.px[fx + x, fy + y] = C(col)

    def top(self, part, c):
        for side in ('top', 'bottom'):
            fx, fy, w, h = self.face(part, side)
            for y in range(h):
                for x in range(w): self.px[fx + x, fy + y] = C(shade(c, 1.08 if side == 'top' else 0.7))


def emblem(s, part, side, ox, oy, acc, light, rows=EMBLEM, key=None, scale=1):
    for y, row in enumerate(rows[key]):
        for x, ch in enumerate(row):
            if ch == '.': continue
            c = acc if ch == '#' else light
            for dy in range(scale):
                for dx in range(scale): s.p(part, side, ox + x * scale + dx, oy + y * scale + dy, c)


def dress(im, sect, tier, female, skin_tone, hair, seed=0, plain=False):
    """Add the uniform of (sect, tier) to a skin painted by resources.skin(). im is edited and returned.
    plain (2.5.1.4, Daniel 2026-11-25): the cut and colours only, with no emblem and no sect marks, for a family dressed in the colours of the sect it is friendliest with."""
    s = Sk(im, female)
    L, M, D, A = PAL[sect]
    rng = random.Random(seed * 7 + zlib.crc32(sect.encode()) % 997)
    WHITE = (240, 240, 244)
    cloth = mix(L, (232, 226, 212), 0.55)
    skin_c = skin_tone
    hair_c = WHITE_HAIR if tier in ('elder',) else hair
    # which tier-specific colours the overlays use
    coat = {'core': mix(D, M, 0.45), 'elder': mix(D, M, 0.62), 'leader': mix(M, L, 0.1)}.get(tier)
    trim = {'core': A, 'elder': mix(A, (242, 199, 107), 0.5), 'leader': (250, 214, 120)}.get(tier, A)
    mantle = {'elder': mix(M, L, 0.15), 'leader': mix(L, M, 0.35)}.get(tier)

    # ------------------------------------------------------------ rank
    if tier == 'disciple':
        # trousers and wrapped ankles, bare forearms, a rope belt
        trou = mix(shade(D, 1.5), (110, 108, 112), 0.5)
        s.sides('rleg', 0, 12, trou); s.sides('lleg', 0, 12, trou)
        for part in ('rleg', 'lleg'):
            s.sides(part, 9, 11, L, faces=SIDES); s.sides(part, 11, 12, (46, 38, 36), faces=SIDES)
        for part in ('rarm', 'larm'): s.sides(part, 8, 12, skin_c)
        s.rect('body', 'front', 0, 6, 8, 8, mix(M, (130, 100, 70), 0.5)); s.rect('body', 'back', 0, 6, 8, 8, mix(M, (130, 100, 70), 0.5))
        s.rect('head', 'front', 0, 1, 8, 2, mix(M, L, 0.2))          # a headband on the forehead
        for part in ('hat',): s.rect(part, 'right', 0, 1, 8, 2, mix(M, L, 0.2)); s.rect(part, 'left', 0, 1, 8, 2, mix(M, L, 0.2)); s.rect(part, 'back', 0, 1, 8, 2, mix(M, L, 0.2))
        s.p('hat', 'back', 7, 2, C(mix(M, L, 0.2))); s.p('hat', 'back', 7, 3, C(mix(M, L, 0.2)))   # the headband's tail
    elif tier == 'inner':
        for part in ('rarm', 'larm'): s.sides(part, 9, 12, A)       # accent cuffs
        for part in ('rleg', 'lleg'): s.sides(part, 10, 12, A)      # hem
        s.rect('body', 'front', 3, 0, 5, 4, mix(L, (255, 255, 255), 0.5))    # a light under-collar
        s.p('jacket', 'front', 5, 9, C(mix(A, (255, 255, 255), 0.3))); s.p('jacket', 'front', 5, 10, C(A)); s.p('jacket', 'front', 5, 11, C(A))   # a pendant on the hip
        for part in ('rsleeve', 'lsleeve'): s.rect(part, 'front', 0, 0, 4, 1, C(A))                                 # a line across the shoulder
        s.p('hat', 'top', 3, 3, C(mix(A, (255, 255, 255), 0.4))); s.p('hat', 'top', 4, 3, C(A))                       # a hairpin
    else:
        # core, elder and leader: a coat over the robe, open at the front, with trim on both edges
        for part in ('jacket',):
            s.sides(part, 0, 12, coat)
            s.rect(part, 'front', 3, 0, 5, 12, (0, 0, 0, 0))                   # the opening shows the robe
            s.rect(part, 'front', 2, 0, 3, 12, C(trim)); s.rect(part, 'front', 5, 0, 6, 12, C(trim))
            s.rect(part, 'front', 0, 11, 8, 12, C(trim))
            s.rect(part, 'front', 3, 11, 5, 12, (0, 0, 0, 0))
            for side in ('left', 'right', 'back'): s.rect(part, side, 0, 11, 4 if side != 'back' else 8, 12, C(trim))
        for part in ('rpants', 'lpants'):
            s.sides(part, 0, 12, coat)
            s.sides(part, 11, 12, trim)
        for part in ('rsleeve', 'lsleeve'):
            s.sides(part, 0, 3, trim if tier == 'core' else mantle or coat)      # shoulder pieces (core) or the start of a mantle
            s.sides(part, 3, 4, shade(D, 0.8))
            if tier in ('elder', 'leader'):
                s.sides(part, 4, 7, mantle); s.sides(part, 7, 8, shade(mantle, 0.7))
            s.sides(part, 9, 12, trim if tier != 'core' else shade(trim, 0.85))
        if tier in ('elder', 'leader'):      # the mantle also wraps the shoulders of the coat
            s.sides('jacket', 0, 3, mantle); s.rect('jacket', 'front', 3, 0, 5, 3, (0, 0, 0, 0)); s.sides('jacket', 3, 4, shade(D, 0.8))
        # emblems: small on the chest panel, large on the back
        if not plain: emblem(s, 'jacket', 'back', 2, 3, trim, WHITE, key=sect)
        s.p('jacket', 'front', 1, 4, C(trim)); s.p('jacket', 'front', 6, 4, C(trim))
        # hair: a crown or, for elders, long white hair down the back
        if tier == 'core':
            s.rect('hat', 'front', 0, 0, 8, 1, C(A)); s.rect('hat', 'right', 0, 0, 8, 1, C(A)); s.rect('hat', 'left', 0, 0, 8, 1, C(A)); s.rect('hat', 'back', 0, 0, 8, 1, C(A))
            s.p('hat', 'front', 3, 0, C(mix(A, (255, 255, 255), 0.6))); s.p('hat', 'front', 4, 0, C(mix(A, (255, 255, 255), 0.6)))
        elif tier == 'elder':
            s.rect('jacket', 'back', 1, 0, 7, 9 if female else 6, C(hair_c)); s.rect('jacket', 'back', 0, 0, 1, 3, C(hair_c)); s.rect('jacket', 'back', 7, 0, 8, 3, C(hair_c))
            s.rect('hat', 'front', 0, 0, 8, 1, C(trim)); s.rect('hat', 'right', 0, 0, 8, 1, C(trim)); s.rect('hat', 'left', 0, 0, 8, 1, C(trim)); s.rect('hat', 'back', 0, 0, 8, 1, C(trim))
            if not female:
                for x in range(3, 5): s.p('hat', 'front', x, 6, C(WHITE_HAIR))   # a white beard
                for x in range(2, 6): s.p('hat', 'front', x, 7, C(WHITE_HAIR))
        else:   # leader
            for side in ('front', 'right', 'left', 'back'): s.rect('hat', side, 0, 0, 8, 1, C(trim)); s.rect('hat', side, 0, 1, 8, 2, C(shade(trim, 0.8)) if side != 'front' else C(trim))
            s.p('hat', 'front', 3, 1, C(mix(A, (255, 255, 255), 0.6))); s.p('hat', 'front', 4, 1, C(mix(A, (255, 255, 255), 0.6)))
            for y in range(2, 6):               # tassels over the ears
                s.p('hat', 'right', 1, y, C(trim)); s.p('hat', 'left', 6, y, C(trim))

    # ------------------------------------------------------------ sect
    if plain: return im
    def band(part, y0, y1, c, faces=SIDES): s.sides(part, y0, y1, c, faces=faces)
    def hood(c, rim):
        for side in ('right', 'left', 'back'): s.rect('hat', side, 0, 0, 8, 8, C(c))
        s.rect('hat', 'front', 0, 0, 8, 2, C(c)); s.rect('hat', 'front', 0, 2, 1, 8, C(c)); s.rect('hat', 'front', 7, 2, 8, 8, C(c))
        s.rect('hat', 'front', 1, 2, 7, 3, C(rim)); s.top('hat', c)
    ful = tier in ('core', 'elder', 'leader')
    if sect == 'thunder':
        for part in ('rsleeve', 'lsleeve'):
            if tier != 'disciple':
                for y, x in ((2, 1), (3, 2), (4, 1), (5, 2), (6, 1), (7, 2)): s.p(part, 'front', x, y, C(A)); s.p(part, 'back', 3 - x, y, C(A))
        if tier == 'disciple':
            for y, x in ((2, 5), (3, 4), (4, 5), (5, 4)): s.p('jacket', 'front', x, y + 0, C(A))
    elif sect == 'furnace':
        if tier in ('disciple', 'inner'):
            s.rect('jacket', 'front', 1, 4, 7, 12, C((54, 40, 36))); s.rect('jacket', 'front', 3, 6, 5, 8, C((78, 58, 46)))
            for _ in range(5): s.p('jacket', 'front', rng.randrange(1, 7), rng.randrange(8, 12), C(A))        # embers
        for part in ('rsleeve', 'lsleeve'): s.sides(part, 9, 12, (54, 40, 36))                                  # sooty cuffs
        if ful:
            for x in range(0, 8, 2): s.p('jacket', 'front', x, 11, C((255, 150, 60))); s.p('jacket', 'back', x, 11, C((255, 150, 60)))
    elif sect == 'sword':
        s.rect('jacket', 'back', 5, 0, 7, 3, C(A)); s.p('jacket', 'back', 6, 3, C((60, 70, 80)))                # the hilt over the shoulder
        for i in range(8): s.p('jacket', 'back', 6 - i // 2, 3 + i, C((60, 70, 80)))                            # the scabbard
        s.rect('jacket', 'back', 3, 0, 4, 5, C(hair_c))                                                          # a high ponytail
    elif sect == 'frost':
        for part in ('jacket', 'rsleeve', 'lsleeve'): s.sides(part, 0, 2, (244, 250, 255))                       # a fur collar and fur shoulders
        for _ in range(8): s.p('jacket', 'front', rng.randrange(8), rng.randrange(0, 2), C((200, 226, 246)))
    elif sect == 'verdant':
        for side in ('front', 'back'): s.p('hat', side, 2, 1, C((248, 168, 190))); s.p('hat', side, 3, 1, C((255, 210, 220)))   # a flower in the hair
        s.p('hat', 'right', 4, 1, C((248, 168, 190))); s.p('hat', 'right', 5, 1, C((255, 210, 220)))
        for part in ('rsleeve', 'lsleeve'):
            fx, fy, w, h = s.face(part, 'front')
            for side in SIDES:
                for y in range(7, 12):
                    for x in range(s.face(part, side)[2]): s.p(part, side, x, y, C(mix(L, (255, 255, 255), 0.5), 150))      # sheer sleeves
    elif sect == 'ironmountain':
        if tier in ('disciple', 'inner'):
            for part in ('rarm', 'larm'): s.sides(part, 0, 12, skin_c)                                            # bare arms
            for part in ('rsleeve', 'lsleeve'): s.sides(part, 7, 10, mix(D, (60, 50, 44), 0.5)); s.sides(part, 8, 9, A)   # bracers
            for x in range(1, 7): s.p('jacket', 'front', x, 1 + (1 if x in (3, 4) else 0), C(A if x % 2 else (236, 226, 200)))      # a necklace of beads
        else:
            for part in ('rsleeve', 'lsleeve'): s.sides(part, 0, 5, (126, 108, 90)); s.sides(part, 5, 6, (86, 72, 60))
            for _ in range(10): s.p('jacket', 'front', rng.randrange(8), rng.randrange(0, 3), C((150, 130, 108)))
    elif sect == 'tigercrane':
        for part in ('rsleeve', 'lsleeve'):
            for y in (9, 11): s.sides(part, y, y + 1, (30, 22, 18))
            s.p(part, 'front', 1, 0, C(WHITE)); s.p(part, 'front', 2, 1, C(WHITE)); s.p(part, 'front', 1, 1, C(WHITE))   # a crane's feather
    elif sect == 'vajra':
        s.sides('rarm', 0, 12, skin_c); s.sides('rsleeve', 0, 12, skin_c, weave=False); s.rect('rsleeve', 'front', 0, 0, 4, 12, (0, 0, 0, 0))   # the right arm is bare
        for side in ('right', 'left', 'back'): s.rect('head', side, 0, 0, 8, 8, C(skin_c))                       # a shaved head
        s.rect('head', 'front', 0, 0, 8, 3, C(skin_c)); s.top('head', mix(skin_c, (200, 160, 130), 0.15))
        for side in SIDES: s.rect('hat', side, 0, 0, 8, 8, (0, 0, 0, 0))
        s.p('hat', 'top', 3, 3, (0, 0, 0, 0));
        for x, y in ((3, 1), (4, 1)): s.p('head', 'front', x, y, C(shade(skin_c, 0.78)))                          # a monk's mark
        for x, y in ((1, 1), (2, 2), (3, 3), (4, 3), (5, 2), (6, 1)): s.p('jacket', 'front', x, y, C(A))          # a loop of prayer beads
    elif sect == 'cauldron':
        s.rect('hat', 'front', 0, 1, 8, 3, C((78, 142, 134))); s.rect('hat', 'right', 0, 1, 8, 3, C((78, 142, 134))); s.rect('hat', 'left', 0, 1, 8, 3, C((78, 142, 134)))
        s.p('hat', 'front', 2, 2, C(L)); s.p('hat', 'front', 5, 2, C(L))                                               # goggles on the headband
        if tier in ('disciple', 'inner'): s.rect('jacket', 'front', 2, 3, 6, 7, C(mix(A, D, 0.3))); s.rect('jacket', 'front', 3, 4, 5, 6, C(L))          # a bronze apron plate
    elif sect == 'bagua':
        s.rect('hat', 'front', 0, 0, 8, 2, C((28, 28, 34))); s.top('hat', (28, 28, 34))                          # a black cap
        for part in ('rsleeve', 'lsleeve'):
            for y in (2, 4, 6): s.rect(part, 'front', 0, y, 1 if y == 4 else 4, y + 1, C((236, 236, 232)))         # trigram lines
        for y in (1, 3): s.rect('jacket', 'front', 5, y, 7, y + 1, C((236, 236, 232)))
    elif sect == 'evergreen':
        for x in range(1, 7, 2): s.p('hat', 'front', x, 0, C((90, 190, 100))); s.p('hat', 'front', x + 1, 1, C((248, 168, 190)))   # a leaf crown
        for part in ('rsleeve', 'lsleeve'): s.sides(part, 8, 12, mix(L, (248, 168, 190), 0.4), faces=SIDES)
    elif sect == 'starpalace':
        for _ in range(14):
            part = rng.choice(('jacket', 'rsleeve', 'lsleeve', 'rpants', 'lpants'))
            s.p(part, rng.choice(('front', 'back')), rng.randrange(3), rng.randrange(12), C((232, 232, 255)))        # a field of stars
        s.p('hat', 'front', 3, 1, C((255, 236, 150))); s.p('hat', 'front', 4, 1, C((255, 236, 150))); s.p('hat', 'front', 3, 0, C((255, 236, 150)))
    elif sect == 'bloodmoon':
        s.rect('hat', 'front', 0, 5, 8, 8, C((112, 18, 28)))
        s.rect('hat', 'front', 3, 6, 5, 7, C((50, 8, 14)))                                                             # a red mask over the lower face
        for part in ('rpants', 'lpants', 'jacket'):
            for x in range(0, 4, 2): s.p(part, 'front', x, 11, (0, 0, 0, 0))                                          # torn hems
        for side in ('front', 'back'): s.p('jacket', side, 1, 11, (0, 0, 0, 0)); s.p('jacket', side, 6, 11, (0, 0, 0, 0))
    elif sect == 'poison':
        hood((70, 40, 100), (123, 224, 74))
        for y in (9, 10): s.p('jacket', 'front', 1, y, C((123, 224, 74))); s.p('jacket', 'front', 2, y, C((200, 255, 150)))   # vials at the belt
    elif sect == 'soul':
        hood((84, 100, 122), (111, 208, 255))
        for i in range(8): s.p('jacket', 'front', i, 3 + i // 2 + (i % 2) * 0, C((150, 160, 176) if i % 2 else (96, 106, 120)))   # a chain across the chest
        s.p('head', 'front', 2, 4, C((140, 230, 255))); s.p('head', 'front', 5, 4, C((140, 230, 255)))                    # pale cyan eyes
    elif sect == 'wind':
        s.top('hat', (200, 170, 100)); s.rect('hat', 'front', 0, 0, 8, 3, C((214, 184, 112)))
        for side in ('front', 'right', 'left', 'back'): s.rect('hat', side, 0, 3, 8, 4, C((150, 112, 60)))              # a straw hat with a brim
        for x in range(0, 8, 2): s.p('hat', 'front', x, 1, C((178, 142, 82)))
        s.sides('jacket', 0, 2, (176, 53, 44)); s.rect('jacket', 'back', 5, 2, 7, 8, C((176, 53, 44)))                  # a red scarf with a tail
    elif sect == 'taijisword':
        if tier in ('disciple', 'inner'):                                                                          # half white, half black
            for y in range(12):
                for x in range(4): s.p('jacket', 'front', x, y, C((240, 240, 238))); s.p('jacket', 'front', x + 4, y, C((28, 28, 32)))
            s.sides('rsleeve', 0, 12, (240, 240, 238)); s.sides('lsleeve', 0, 12, (28, 28, 32))
    elif sect == 'phoenix':
        for part in ('rsleeve', 'lsleeve', 'jacket'):
            fw = s.face(part, 'front')[2]
            for x in range(fw): s.p(part, 'front', x, 0, C((240, 184, 46))); s.p(part, 'front', x, 1, C((200, 40, 30) if x % 2 else (240, 184, 46))); s.p(part, 'front', x, 2, C((200, 40, 30)) if x % 2 else (0, 0, 0, 0))
        for x in (3, 4): s.p('hat', 'top', x, 3, C((255, 122, 36))); s.p('hat', 'top', x, 2, C((240, 184, 46)))
    elif sect == 'dragon':
        for part in ('rsleeve', 'lsleeve'):
            for y in range(0, 4):
                for x in range(4): s.p(part, 'front', x, y, C(mix(M, L, 0.5))) if (x + y) % 2 == 0 else None                 # scales on the shoulders
        for side in ('right', 'left'): s.p('hat', side, 3, 1, C((232, 112, 140))); s.p('hat', side, 4, 0, C((232, 240, 236)))   # horn hairpins
    return im


# ------------------------------------------------------------------ preview: a front and a back view of a skin, for the contact sheet
def mannequin(im, slim, back=False):
    from PIL import Image
    out = Image.new('RGBA', (16, 32), (0, 0, 0, 0))
    s = Sk(im, slim)
    def blit(base, over, dx, dy, w, h, side):
        for part in (base, over):
            fx, fy, fw, fh = s.face(part, side)
            crop = im.crop((fx, fy, fx + min(fw, w), fy + min(fh, h)))
            out.alpha_composite(crop, (dx, dy))
    side = 'back' if back else 'front'
    aw = 3 if slim else 4
    blit('head', 'hat', 4, 0, 8, 8, side); blit('body', 'jacket', 4, 8, 8, 12, side)
    first, second = ('larm', 'rarm') if back else ('rarm', 'larm')
    ov = {'rarm': 'rsleeve', 'larm': 'lsleeve'}
    blit(first, ov[first], 4 - aw, 8, aw, 12, side); blit(second, ov[second], 12, 8, aw, 12, side)
    lf, ls = ('lleg', 'rleg') if back else ('rleg', 'lleg')
    pv = {'rleg': 'rpants', 'lleg': 'lpants'}
    blit(lf, pv[lf], 4, 20, 4, 12, side); blit(ls, pv[ls], 8, 20, 4, 12, side)
    return out
