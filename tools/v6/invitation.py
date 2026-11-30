"""Invitation (2.4.16): a sealed letter, cream paper with a red wax seal pressed with a peak. One 16 x 16 icon, one flat model."""
from PIL import Image
from .ids import *
from .pix import *
from .items import item_def, model_node

PAPER = {'l': hx('#fff6dc'), 'm': hx('#ecd9a8'), 'd': hx('#c4a56a'), 's': hx('#7d6334'), 'r': hx('#fffdf0')}
WAX = {'l': hx('#ff8a70'), 'm': hx('#d03a24'), 'd': hx('#8e1a10'), 's': hx('#4e0a06'), 'r': hx('#ffcfc0')}
GOLD = {'l': hx('#ffe58a'), 'm': hx('#e8b53a'), 'd': hx('#b07a1a'), 's': hx('#6e4a10'), 'r': hx('#fff6c8')}
INK = (58, 42, 20)


def icon():
    ang = -12
    R = lambda pts: rot(pts, ang)
    body = mask(16, lambda u: u.poly(R([(0.10, 0.22), (0.90, 0.22), (0.90, 0.82), (0.10, 0.82)])))
    im = bevel(body, PAPER)
    # the flap: two creases from the top corners to the middle
    crease = mask(16, lambda u: (u.line(R([(0.10, 0.22), (0.50, 0.54)]), 0.04), u.line(R([(0.90, 0.22), (0.50, 0.54)]), 0.04)))
    im = over(im, flat(crease, PAPER['d']))
    # a gold edge along the bottom, as on a letter of state
    edge = mask(16, lambda u: u.line(R([(0.14, 0.78), (0.86, 0.78)]), 0.05))
    im = over(im, flat(edge, GOLD['m']))
    # the seal: red wax, pressed with a little peak
    cx, cy = R([(0.50, 0.54)])[0]
    seal = mask(16, lambda u: u.ell(cx, cy, 0.125))
    rim = mask(16, lambda u: u.ell(cx, cy, 0.17))
    im = over(im, flat(rim, WAX['d']), flat(seal, WAX['m']))
    hi = mask(16, lambda u: u.ell(cx - 0.05, cy - 0.05, 0.03))
    im = over(im, flat(hi, WAX['l']))
    peak = mask(16, lambda u: (u.line(R([(0.40, 0.60), (0.50, 0.46)]), 0.04), u.line(R([(0.50, 0.46), (0.60, 0.60)]), 0.04)))
    im = over(im, flat(peak, WAX['s']))
    return outline(im, INK)


def write_all(c):
    c.save(icon(), 'item/invitation')
    c.w('models/item/invitation.json', {"parent": "minecraft:item/generated", "textures": {"layer0": "myriadthunder:item/invitation"}})
    item_def(c, 'invitation', model_node('invitation'))
    return 1
