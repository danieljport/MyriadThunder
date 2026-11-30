"""Sect robes (2.4.11): the uniform of a sect and rank, issued with the residence token.

One item (myriadthunder:robe) worn in the chest slot. Which robe it is comes from the stack: the custom model data string "<sect>_<rank>"
picks the icon, and the equippable component names the worn layer "myriadthunder:robe_<sect>_<rank>". So there are 19 sects (the palettes of
people.py) by 3 ranks (0 outer, 1 inner, 2 core): a 16 x 16 icon, an item model and a 64 x 32 worn layer for each, drawn from the NPC uniform
palettes so the robe a player gets looks like the one their sect's disciples wear.
"""
from PIL import Image, ImageDraw
from .people import PAL, SECT_LIST, EMBLEM, Sk, emblem, C
from .ids import mix, shade
from .items import item_def

RANKS = 3
WHITE = (240, 240, 244)


def _colours(sect, rank):
    L, M, D, A = PAL[sect]
    cloth = mix(L, (232, 226, 212), 0.55)
    coat = {1: mix(L, (255, 255, 255), 0.25), 2: mix(D, M, 0.45)}.get(rank, cloth)
    trim = A
    return L, M, D, A, coat, trim


def worn(sect, rank):
    """The worn layer (64 x 32, the armour layout): the body and the right arm are drawn, the left arm is the same mirrored."""
    L, M, D, A, coat, trim = _colours(sect, rank)
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    s = Sk(im, False)
    s.sides('body', 0, 12, coat)
    s.sides('rarm', 0, 12, coat)
    s.top('body', shade(coat, 1.0)); s.top('rarm', coat)
    # collar: a light V at the neck, a sash at the waist
    s.rect('body', 'front', 3, 0, 5, 1, mix(L, WHITE, 0.6)); s.rect('body', 'front', 2, 0, 3, 3, mix(L, WHITE, 0.45)); s.rect('body', 'front', 5, 0, 6, 3, mix(L, WHITE, 0.45))
    s.rect('body', 'back', 2, 0, 6, 1, mix(L, WHITE, 0.45))
    belt = mix(M, (130, 100, 70), 0.5) if rank == 0 else mix(trim, WHITE, 0.15)
    for side in ('front', 'back', 'left', 'right'): s.rect('body', side, 0, 9, 8 if side in ('front', 'back') else 4, 11, belt)
    s.p('body', 'front', 4, 11, C(mix(belt, WHITE, 0.3))); s.p('body', 'front', 3, 12 - 1, C(belt))
    if rank == 0:
        # an outer disciple's sleeves stop above the wrist: bare forearms
        for side in ('front', 'back', 'left', 'right'): s.rect('rarm', side, 0, 8, 4, 12, (0, 0, 0, 0))
        s.rect('rarm', 'front', 0, 7, 4, 8, mix(M, L, 0.3))
    else:
        for side in ('front', 'back', 'left', 'right'): s.rect('rarm', side, 0, 9, 4, 12, trim)    # the cuff
        # a trimmed collar edge and shoulder line
        s.rect('body', 'front', 2, 3, 3, 4, trim); s.rect('body', 'front', 5, 3, 6, 4, trim)
        s.rect('rarm', 'front', 0, 0, 4, 1, trim); s.rect('rarm', 'back', 0, 0, 4, 1, trim)
    if rank == 2:
        # a core disciple's robe has a darker mantle across the shoulders and the sect's emblem between the shoulder blades
        s.rect('rarm', 'front', 0, 1, 4, 3, mix(D, M, 0.3)); s.rect('rarm', 'back', 0, 1, 4, 3, mix(D, M, 0.3))
        s.rect('rarm', 'left', 0, 1, 4, 3, mix(D, M, 0.3)); s.rect('rarm', 'right', 0, 1, 4, 3, mix(D, M, 0.3))
        emblem(s, 'body', 'back', 1, 2, trim, WHITE, key=sect)
    elif rank == 1:
        # the pendant on the hip, as the NPC wears it
        s.p('body', 'right', 1, 8, C(mix(A, WHITE, 0.3))); s.p('body', 'front', 6, 8, C(mix(A, WHITE, 0.3)))
        emblem(s, 'body', 'back', 1, 3, trim, mix(L, WHITE, 0.4), key=sect)
    return im.crop((0, 0, 64, 32))


def skirt(sect, rank):
    """The long skirt (2.4.31), a 64 x 32 texture in the leggings layout: the sash row of the body strip and the two legs down to the hem.
    The same palette as the upper robe: coat cloth, the sash of the upper robe, a hem by rank (outer a darker line, inner a trim line, core a rich hem with side stripes)."""
    L, M, D, A, coat, trim = _colours(sect, rank)
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    s = Sk(im, False)
    belt = mix(M, (130, 100, 70), 0.5) if rank == 0 else mix(trim, WHITE, 0.15)
    # the waist: the sash rows (9 to 11) on the body strip, as on the upper robe; the rows above stay clear
    for side in ('front', 'back', 'left', 'right'):
        s.rect('body', side, 0, 9, 8 if side in ('front', 'back') else 4, 11, belt)
        s.rect('body', side, 0, 11, 8 if side in ('front', 'back') else 4, 12, shade(coat, 0.85))
    s.p('body', 'front', 4, 10, C(mix(belt, WHITE, 0.3)))
    for leg in ('rleg',):
        s.sides(leg, 0, 12, coat)
        s.top(leg, coat)
        # soft folds: a darker line down the front and the back of each leg
        for y in range(0, 12):
            s.p(leg, 'front', 1, y, C(shade(coat, 0.9))); s.p(leg, 'back', 2, y, C(shade(coat, 0.72)))
        # the hem
        hem = trim if rank else shade(coat, 0.72)
        for side in ('front', 'back', 'left', 'right'):
            fx, fy, w, h = s.face(leg, side)
            s.rect(leg, side, 0, 11, w, 12, hem)
            if rank == 2: s.rect(leg, side, 0, 9, w, 10, mix(trim, coat, 0.5))
        if rank >= 1:
            # side seams in the trim colour, down the outer face; core robes also carry a front stripe
            s.rect(leg, 'right', 1, 0, 2, 11, trim)
            if rank == 2: s.rect(leg, 'front', 0, 0, 1, 11, mix(trim, coat, 0.4))
        # the underside of the hem
        fx, fy, w, h = s.face(leg, 'bottom')
        for y in range(h):
            for x in range(w): im.putpixel((fx + x, fy + y), C(shade(hem, 0.8)))
    return im.crop((0, 0, 64, 32))


def icon(sect, rank):
    """A folded robe, 16 x 16: sleeves out to the sides, a V collar, a sash, a trimmed hem."""
    L, M, D, A, coat, trim = _colours(sect, rank)
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    ink = mix(D, (20, 12, 8), 0.7)
    # sleeves (a wide T), then the body
    d.rectangle((0, 3, 15, 7), fill=C(coat)); d.rectangle((3, 2, 12, 14), fill=C(coat))
    d.rectangle((0, 3, 15, 3), fill=C(shade(coat, 1.12)))
    # cuffs
    cuff = trim if rank else mix(M, L, 0.3)
    d.rectangle((0, 3, 1, 7), fill=C(cuff)); d.rectangle((14, 3, 15, 7), fill=C(cuff))
    # shade the lower half and the right-hand side of the body
    d.rectangle((3, 8, 12, 14), fill=C(shade(coat, 0.92))); d.rectangle((11, 8, 12, 14), fill=C(shade(coat, 0.8)))
    # the V collar and the sash
    for i in range(3):
        d.point((6 + i, 2 + i), fill=C(mix(L, WHITE, 0.6))); d.point((9 - i, 2 + i), fill=C(mix(L, WHITE, 0.6)))
    d.rectangle((3, 9, 12, 10), fill=C(mix(M, (130, 100, 70), 0.5) if rank == 0 else mix(trim, WHITE, 0.15)))
    d.point((7, 11), fill=C(mix(trim, WHITE, 0.4)))
    # the hem
    d.rectangle((3, 14, 12, 14), fill=C(trim if rank else D))
    if rank == 2:
        d.rectangle((3, 2, 12, 3), fill=C(mix(D, M, 0.3)))
        d.rectangle((6, 6, 9, 7), fill=C(trim))
    # an outline round everything
    px = im.load(); out = im.copy(); op = out.load()
    for y in range(16):
        for x in range(16):
            if px[x, y][3]: continue
            if any(0 <= x + dx < 16 and 0 <= y + dy < 16 and px[x + dx, y + dy][3] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))): op[x, y] = C(ink)
    return out


def write_all(c):
    """2.5.1.9: the item pictures (textures/item/robe_*.png) and the worn layers (entity/equipment/humanoid[_leggings]/robe_*.png) are drawn art from the
    2026-11-29 robe set (robekit.py), so they are no longer written here; this writes only the models, equipment definitions and the item definition.
    Eight Trigrams Hall also has a yang and a yin robe per rank (bagua_yang_0 to bagua_yin_2), the player's pick at the registrar."""
    sects = [s for s in SECT_LIST if s in PAL]
    keys = [f'{s}_{r}' for s in sects for r in range(RANKS)] + [f'bagua_{sx}_{r}' for sx in ('yang', 'yin') for r in range(RANKS)]
    cases = []
    for key in keys:
        c.w(f'models/item/robe_{key}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"myriadthunder:item/robe_{key}"}})
        c.w(f'equipment/robe_{key}.json', {"layers": {"humanoid": [{"texture": f"myriadthunder:robe_{key}"}], "humanoid_leggings": [{"texture": f"myriadthunder:robe_{key}"}]}})
        cases.append({"when": key, "model": {"type": "minecraft:model", "model": f"myriadthunder:item/robe_{key}"}})
    node = {"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": 0, "cases": cases,
            "fallback": {"type": "minecraft:model", "model": "myriadthunder:item/robe_thunder_0"}}
    item_def(c, 'robe', node)
    return len(keys)
