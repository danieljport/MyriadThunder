"""The cloud block: soft white, translucent, no collision. The sect builder lays it where it needs cloud as a block (Blueprint role CLOUD),
and clouds that float are display entities. The texture has soft alpha (110 to 200), so the game draws it in the translucent layer by itself."""
import random
from PIL import Image
from .items import item_def, block_loot


def tex():
    rnd = random.Random(520)
    im = Image.new('RGBA', (16, 16)); px = im.load()
    puff = [[rnd.random() for _ in range(4)] for _ in range(4)]
    for x in range(16):
        for y in range(16):
            gx, gy = x / 4.0, y / 4.0
            x0, y0 = int(gx) % 4, int(gy) % 4; x1, y1 = (x0 + 1) % 4, (y0 + 1) % 4
            fx, fy = gx - int(gx), gy - int(gy)
            a = puff[y0][x0] * (1 - fx) + puff[y0][x1] * fx; b = puff[y1][x0] * (1 - fx) + puff[y1][x1] * fx
            v = a * (1 - fy) + b * fy                       # smooth noise 0 to 1, wraps on the 16 px tile
            k = rnd.random() * 0.08
            c = int(round(246 - 26 * v - 255 * k * 0.1))
            px[x, y] = (c, min(255, c + 2), min(255, c + 8), int(round(150 + 80 * v)))
    return im


def write_all(c):
    c.save(tex(), 'block/cloud_block')
    c.w('models/block/cloud_block.json', {"parent": "minecraft:block/cube_all", "textures": {"all": "myriadthunder:block/cloud_block"}})
    c.w('blockstates/cloud_block.json', {"variants": {"": {"model": "myriadthunder:block/cloud_block"}}})
    item_def(c, 'cloud_block', {"type": "minecraft:model", "model": "myriadthunder:block/cloud_block"})
    block_loot(c, 'cloud_block')
    return 1


def lang(): return {'block.myriadthunder.cloud_block': 'Cloud'}
