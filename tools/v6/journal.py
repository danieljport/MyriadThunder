"""Wanderer's Journal (2.4.18): a leather-bound travel journal closed with a strap. One 16 x 16 icon, one flat model, and its recipe (book, compass, string)."""
from PIL import Image
from .ids import *
from .pix import *
from .items import item_def, model_node

LEATHER = {'l': hx('#b07a48'), 'm': hx('#8a5a2e'), 'd': hx('#5e3a1c'), 's': hx('#33200f'), 'r': hx('#d6a272')}
PAPER = {'l': hx('#fff6dc'), 'm': hx('#ecd9a8'), 'd': hx('#c4a56a'), 's': hx('#7d6334'), 'r': hx('#fffdf0')}
BRASS = {'l': hx('#ffe58a'), 'm': hx('#e8b53a'), 'd': hx('#b07a1a'), 's': hx('#6e4a10'), 'r': hx('#fff6c8')}
INK = (40, 28, 14)


def icon():
    """Painted by hand on the 16 x 16 grid: a closed book seen from the front, a strap across it, brass buckle, pages along the right."""
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); px = im.load()
    def P(x, y, c): px[x, y] = c + (255,)
    # pages (right edge and bottom), then the cover over them
    for y in range(2, 14): P(13, y, PAPER['m']); P(12, y, PAPER['l'])
    for x in range(4, 13): P(x, 14, PAPER['d'])
    for y in range(1, 14):
        for x in range(3, 12):
            c = LEATHER['m']
            if x == 3 or x == 4: c = LEATHER['d']            # the spine
            elif y == 1 or x == 5: c = LEATHER['l']          # the lit top and the hinge
            elif y == 13: c = LEATHER['d']
            P(x, y, c)
    for y in range(2, 13):                                    # a little wear on the face
        if (y * 7) % 5 == 0: P(8, y, LEATHER['r'])
    # the strap across the middle and the brass buckle
    for x in range(3, 13): P(x, 7, LEATHER['s']); P(x, 8, LEATHER['s'])
    for x in range(9, 12): P(x, 6, BRASS['m']); P(x, 9, BRASS['d'])
    P(9, 7, BRASS['l']); P(10, 7, BRASS['m']); P(11, 7, BRASS['l']); P(10, 8, BRASS['d'])
    # a small brass mark on the cover, a compass rose
    P(7, 3, BRASS['m']); P(7, 4, BRASS['m']); P(7, 5, BRASS['m']); P(6, 4, BRASS['m']); P(8, 4, BRASS['m'])
    return outline(im, INK)


def write_all(c):
    c.save(icon(), 'item/wanderers_journal')
    c.w('models/item/wanderers_journal.json', {"parent": "minecraft:item/generated", "textures": {"layer0": "myriadthunder:item/wanderers_journal"}})
    item_def(c, 'wanderers_journal', model_node('wanderers_journal'))
    c.wd('recipe/wanderers_journal.json', {"type": "minecraft:crafting_shapeless", "category": "misc",
         "ingredients": ["minecraft:book", "minecraft:compass", "minecraft:string"], "result": {"id": "myriadthunder:wanderers_journal", "count": 1}})
    return 1
