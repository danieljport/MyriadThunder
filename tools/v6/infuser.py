"""The herb infuser (2.4.26, art and data only): a small bronze brazier on three legs with a lattice lid over a bundle of green herbs.

Block:  herb_infuser (about 10 px wide and 12 high, light 7, strength 2)
Data:   model (legs, bowl, herbs, lattice lid, knob), blockstate, item definition, loot (the block itself), shaped recipe, pickaxe tag (in __init__).
"""
import random
from PIL import Image
from .ids import *
from .pix import *
from .items import item_def
from .people import C
from .materials import shaped, self_drop, _box


def rnd(*k): return random.Random(repr(k))


def bronze_tex():
    im = Image.new('RGBA', (16, 16)); px = im.load(); r = rnd('infuser-bronze')
    base = (176, 120, 62)
    for y in range(16):
        for x in range(16):
            k = 0.86 + 0.28 * r.random()
            c = shade(base, k * (1.15 if y < 3 else 1.0))
            if r.random() < 0.07: c = (84, 142, 110)             # verdigris
            if y in (6, 7, 8) and x % 4 == 0: c = shade(base, 0.7)  # beaten ribs
            px[x, y] = C(c)
    return im


def herbs_tex():
    """A tied bundle of spirit herbs seen from above and from the side: leaves in three greens, a few pale buds."""
    im = Image.new('RGBA', (16, 16)); px = im.load(); r = rnd('infuser-herbs')
    greens = [(54, 120, 52), (78, 158, 70), (112, 190, 92), (38, 92, 44)]
    for y in range(16):
        for x in range(16):
            px[x, y] = C(greens[r.randrange(4)])
    for _ in range(6):
        x, y = r.randrange(1, 15), r.randrange(1, 15)
        px[x, y] = C((236, 246, 214))
    for x in range(16): px[x, 8] = C((120, 84, 44)) if x % 2 == 0 else C((150, 108, 60))   # the twine
    return im


def write_all(c):
    c.save(bronze_tex(), 'block/herb_infuser')
    c.save(herbs_tex(), 'block/herb_infuser_herbs')
    bars = [_box([3, 10, 3], [13, 11, 4]), _box([3, 10, 12], [13, 11, 13]), _box([3, 10, 4], [4, 11, 12]), _box([12, 10, 4], [13, 11, 12]), _box([7, 10, 4], [9, 11, 12]),
            _box([4, 10, 7], [12, 11, 9])]
    els = [_box([4, 0, 4], [6, 3, 6]), _box([10, 0, 4], [12, 3, 6]), _box([7, 0, 10], [9, 3, 12]),          # three legs
           _box([3, 3, 3], [13, 8, 13]), _box([2, 8, 2], [14, 9, 14]),                                      # the bowl and its rim
           _box([4, 8, 4], [12, 10, 12], '#h')] + bars + [_box([7, 11, 7], [9, 12, 9])]                    # herbs, lattice lid, knob
    c.w('models/block/herb_infuser.json', {"parent": "minecraft:block/block", "textures": {"t": "myriadthunder:block/herb_infuser", "h": "myriadthunder:block/herb_infuser_herbs",
        "particle": "myriadthunder:block/herb_infuser"}, "elements": els})
    c.w('blockstates/herb_infuser.json', {"variants": {"": {"model": "myriadthunder:block/herb_infuser"}}})
    item_def(c, 'herb_infuser', {"type": "minecraft:model", "model": "myriadthunder:block/herb_infuser"})
    self_drop(c, 'herb_infuser')
    # (†) copper ingots in a U for the brazier, a campfire in the middle, a spirit herb on top
    shaped(c, 'herb_infuser', [' H ', 'CFC', 'CCC'], {"C": "minecraft:copper_ingot", "F": "minecraft:campfire", "H": "myriadthunder:spirit_herb"}, 'myriadthunder:herb_infuser', 1, 'building')
    return 1
