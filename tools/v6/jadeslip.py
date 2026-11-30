"""Jade slip (2.4.13): a long jade strip, set at a slant, carved with a column of script and tied with a red tassel. One 16 x 16 icon, one flat model."""
from PIL import Image
from .ids import *
from .pix import *
from .items import item_def, model_node

JADE = {'l': hx('#d6f6e0'), 'm': hx('#7fd3a0'), 'd': hx('#3f9c6c'), 's': hx('#245c40'), 'r': hx('#f0fff4')}
GOLD = {'l': hx('#ffe58a'), 'm': hx('#e8b53a'), 'd': hx('#b07a1a'), 's': hx('#6e4a10'), 'r': hx('#fff6c8')}
RED = {'l': hx('#ff9a80'), 'm': hx('#d8402a'), 'd': hx('#9a2014'), 's': hx('#5a0e08'), 'r': hx('#ffd8c8')}
INK = (22, 52, 36)


def icon():
    ang = -42
    R = lambda pts: rot(pts, ang)
    strip = mask(16, lambda u: u.poly(R([(0.34, 0.06), (0.66, 0.06), (0.66, 0.94), (0.34, 0.94)])))
    caps = mask(16, lambda u: (u.poly(R([(0.32, 0.04), (0.68, 0.04), (0.68, 0.16), (0.32, 0.16)])), u.poly(R([(0.32, 0.84), (0.68, 0.84), (0.68, 0.96), (0.32, 0.96)]))))
    im = over(bevel(strip, JADE), bevel(caps, GOLD))
    # carved script: three short dashes in a column down the middle, and a longer stroke
    carve = mask(16, lambda u: (u.line([(0.5, 0.26), (0.5, 0.34)], 0.045), u.line([(0.5, 0.42), (0.5, 0.46)], 0.045), u.line([(0.5, 0.54), (0.5, 0.74)], 0.045)))
    carve = carve.rotate(0)
    cm = mask(16, lambda u: (u.line(R([(0.5, 0.26), (0.5, 0.34)]), 0.05), u.line(R([(0.5, 0.42), (0.5, 0.48)]), 0.05), u.line(R([(0.5, 0.56), (0.5, 0.74)]), 0.05)))
    im = over(im, flat(cm, JADE['s']))
    # the tassel at the low end
    cord = mask(16, lambda u: u.line([(0.33, 0.80), (0.24, 0.86)], 0.05))
    tas = mask(16, lambda u: (u.line([(0.24, 0.85), (0.20, 0.93)], 0.045), u.line([(0.26, 0.85), (0.27, 0.94)], 0.045)))
    im = over(im, flat(cord, RED['m']), flat(tas, RED['d']))
    return outline(im, INK)


def write_all(c):
    c.save(icon(), 'item/jade_slip')
    c.w('models/item/jade_slip.json', {"parent": "minecraft:item/generated", "textures": {"layer0": "myriadthunder:item/jade_slip"}})
    item_def(c, 'jade_slip', model_node('jade_slip'))
    return 1
