"""Residence token (2.4.10): the item that names a disciple's bed and points to it.

Three bases by rank (0 outer: a wooden tag, 1 inner: a jade tablet, 2 core: a gold-bound jade seal) and sixteen needle frames shared by all of them.
The item definition picks the base by the int component myriadthunder:residence_rank and the needle by the compass property toward the
lodestone_tracker's target (a token with no target, a withdrawn one, shows the needle spinning, as a compass does).
"""
from PIL import Image
from .ids import *
from .pix import *

N = 16                                   # needle frames
BASES = 3
RAMPS = [
    {'l': '#d9ad6c', 'm': '#a96f3a', 'd': '#80502a', 's': '#4e3016', 'r': '#f0cd90'},     # wood
    {'l': '#d6f6e0', 'm': '#8edcaa', 'd': '#4fae78', 's': '#2d6a4a', 'r': '#f0fff4'},     # jade
    {'l': '#ffe58a', 'm': '#e8b53a', 'd': '#b07a1a', 's': '#6e4a10', 'r': '#fff6c8'},     # gold
]
NEEDLE = {'l': '#ff9a80', 'm': '#e0402a', 'd': '#a02010', 's': '#5a0e08', 'r': '#ffd8c8'}
TAIL = {'l': '#e8e4d8', 'm': '#bcb6a4', 'd': '#8a8474', 's': '#4a4638', 'r': '#ffffff'}
INK = (34, 16, 8)
CORD = {'l': hx('#8a8ae0'), 'm': hx('#5a5ab8'), 'd': hx('#3a3a8a'), 's': hx('#1e1e50'), 'r': hx('#c8c8ff')}   # an indigo cord: the needle is the red thing


def _ramp(r): return {k: hx(v) for k, v in r.items()}


def base_tex(rank):
    r = _ramp(RAMPS[rank])
    if rank == 0:
        body = mask(16, lambda u: u.rrect(0.20, 0.17, 0.80, 0.92, 0.07))
        im = bevel(body, r)
        grain = mask(16, lambda u: (u.line([(0.30, 0.34), (0.70, 0.34)], 0.05), u.line([(0.28, 0.72), (0.66, 0.72)], 0.05)))
        im = over(im, flat(grain, mix(hx(RAMPS[0]['d']), hx(RAMPS[0]['s']), 0.35)))
        cord = mask(16, lambda u: (u.ring(0.5, 0.11, 0.12, 0.06), u.line([(0.5, 0.2), (0.5, 0.3)], 0.06)))
        cordc = CORD
        im = over(im, bevel(cord, cordc))
    elif rank == 1:
        body = mask(16, lambda u: u.rrect(0.22, 0.12, 0.78, 0.92, 0.09))
        im = bevel(body, r)
        inner = mask(16, lambda u: u.rrect(0.31, 0.23, 0.69, 0.81, 0.04))
        im = over(im, flat(inner, mix(hx(RAMPS[1]['m']), hx(RAMPS[1]['l']), 0.4)))
        gold = {k: hx(v) for k, v in RAMPS[2].items()}
        cord = mask(16, lambda u: (u.ring(0.5, 0.07, 0.1, 0.05), u.rect(0.46, 0.1, 0.54, 0.2)))
        im = over(im, bevel(cord, gold))
    else:
        body = mask(16, lambda u: u.rrect(0.16, 0.16, 0.84, 0.92, 0.05))
        im = bevel(body, _ramp(RAMPS[2]))                                    # the gold binding
        inner = mask(16, lambda u: u.rrect(0.27, 0.27, 0.73, 0.81, 0.03))
        im = over(im, bevel(inner, _ramp(RAMPS[1])))                         # the jade inside
        cord = mask(16, lambda u: (u.ring(0.5, 0.09, 0.1, 0.05), u.line([(0.5, 0.17), (0.5, 0.26)], 0.07)))
        im = over(im, bevel(cord, CORD))
    im = outline(im, mix(hx(RAMPS[rank]['s']), INK, 0.55))
    return im


def needle_tex(i):
    deg = i * 360.0 / N
    head = rot([(0.5, 0.14), (0.60, 0.50), (0.40, 0.50)], deg)
    tail = rot([(0.40, 0.50), (0.60, 0.50), (0.5, 0.80)], deg)
    mh = mask(16, lambda u: u.poly(head))
    mt = mask(16, lambda u: u.poly(tail))
    hub = mask(16, lambda u: u.ell(0.5, 0.5, 0.075))
    layers = [bevel(mt, _ramp(TAIL)), bevel(mh, _ramp(NEEDLE)), bevel(hub, _ramp(RAMPS[2]))]
    im = over(Image.new('RGBA', (16, 16), (0, 0, 0, 0)), *layers)
    return outline(im, INK)


def write_all(c):
    for r in range(BASES): c.save(base_tex(r), f'item/residence_base_{r}')
    for i in range(N): c.save(needle_tex(i), f'item/residence_needle_{i}')
    for r in range(BASES):
        for i in range(N):
            c.w(f'models/item/residence_token_{r}_{i}.json', {"parent": "minecraft:item/generated", "textures": {
                "layer0": f"myriadthunder:item/residence_base_{r}", "layer1": f"myriadthunder:item/residence_needle_{i}"}})

    def compass(r):
        # frame i points i / N of a turn clockwise from straight ahead; the first frame also answers just under a full turn
        entries = [{"threshold": 0.0, "model": {"type": "minecraft:model", "model": f"myriadthunder:item/residence_token_{r}_0"}}]
        for i in range(1, N):
            entries.append({"threshold": round((i - 0.5) / N, 5), "model": {"type": "minecraft:model", "model": f"myriadthunder:item/residence_token_{r}_{i}"}})
        entries.append({"threshold": round((N - 0.5) / N, 5), "model": {"type": "minecraft:model", "model": f"myriadthunder:item/residence_token_{r}_0"}})
        return {"type": "minecraft:range_dispatch", "property": "minecraft:compass", "target": "lodestone", "entries": entries}

    node = {"type": "minecraft:select", "property": "minecraft:component", "component": "myriadthunder:residence_rank",
            "cases": [{"when": r, "model": compass(r)} for r in range(BASES)], "fallback": compass(0)}
    c.w('items/residence_token.json', {"model": node})
    return BASES + N
