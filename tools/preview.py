import sys, os
from PIL import Image
T = sys.argv[1] + '/assets/myriadthunder/textures/'
def tint(im, rgb):
    im = im.copy(); px = im.load()
    for x in range(im.width):
        for y in range(im.height):
            r, g, b, a = px[x, y]
            px[x, y] = (r * rgb[0] // 255, g * rgb[1] // 255, b * rgb[2] // 255, a)
    return im
def hexc(h): return ((h >> 16) & 255, (h >> 8) & 255, h & 255)
items = [  # 32 px since 2.5.1.10: whole pictures, plus the tier pip tinted with a region colour
 (['item/spirit_herb', 'item/tier_pip'], [None, 0x6fbf73]), (['item/rare_spirit_herb', 'item/tier_pip'], [None, 0xe87a4f]),
 (['item/beast_core', 'item/tier_pip'], [None, 0x9c8cff]), (['item/master_core', 'item/tier_pip'], [None, 0xb06bd8]),
]
for n in ['breakthrough_pill','qi_gathering_pill','enlightenment_pill','thunder_ward_pill','martial_essence_pill','longevity_pill','harmony_pill','attribute_pill']:
    items.append((['item/' + n + '_peak', 'item/tier_pip'], [None, 0x7cc8f2]))
items.append((['item/martial_pill_7', 'item/tier_pip', 'item/grade_pip'], [None, 0x7cc8f2, 0xf2c76b]))
blocks = ['block/pill_furnace_side','block/pill_furnace_top','block/master_altar_side','block/master_altar_top']
sheet = Image.new('RGBA', ((len(items) + len(blocks)) * 72 + 8, 80), (60, 60, 70, 255))
for i, (layers, tints) in enumerate(items):
    base = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    for l, t in zip(layers, tints):
        im = Image.open(T + l + '.png').convert('RGBA')
        if t is not None: im = tint(im, hexc(t))
        base.alpha_composite(im)
    sheet.alpha_composite(base.resize((64, 64), Image.NEAREST), (8 + i * 72, 8))
for j, b in enumerate(blocks):
    sheet.alpha_composite(Image.open(T + b + '.png').convert('RGBA').resize((64, 64), Image.NEAREST), (8 + (len(items) + j) * 72, 8))
sheet.save(sys.argv[2])
