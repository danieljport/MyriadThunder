"""The pressure point diagram: a front-view acupuncture figure on parchment (128 x 256), twelve region masks on the same canvas
(white on transparent, so the client can tint opened and unopened regions) and 36 vital points as red dots.
Style only follows the figure sheets of the library: every outline here is drawn in code."""
import random
from PIL import Image, ImageDraw, ImageChops

W, H = 128, 256
REGIONS = ['feet', 'legs', 'hips', 'hands', 'arms', 'shoulders', 'abdomen', 'back', 'chest', 'throat', 'face', 'crown']   # pp_region_01 to 12
INK = (30, 22, 24, 255)
GOLD = (206, 154, 44, 255)
GOLD_D = (140, 98, 24, 255)
PARCH = (232, 214, 170, 255)
PARCH_L = (244, 232, 196, 255)
RED = (214, 40, 36, 255)
RED_D = (96, 14, 18, 255)


def mirror(pts): return [(W - 1 - x, y) for x, y in pts]


def draw_region(name):
    m = Image.new('L', (W, H), 0)
    d = ImageDraw.Draw(m)
    def both(pts):
        d.polygon(pts, fill=255); d.polygon(mirror(pts), fill=255)
    if name in ('crown', 'face'):
        d.ellipse([49, 10, 78, 46], fill=255)
        cut = Image.new('L', (W, H), 0)
        ImageDraw.Draw(cut).rectangle([0, 0, W, 20 if name == 'crown' else 255], fill=255)
        if name == 'crown': m = ImageChops.multiply(m, cut)
        else:
            top = Image.new('L', (W, H), 0); ImageDraw.Draw(top).rectangle([0, 21, W, H], fill=255); m = ImageChops.multiply(m, top)
    elif name == 'throat': d.polygon([(58, 46), (70, 46), (72, 60), (56, 60)], fill=255)
    elif name == 'shoulders': both([(26, 64), (46, 60), (46, 80), (28, 82), (22, 72)])
    elif name == 'chest': d.polygon([(48, 62), (80, 62), (82, 106), (46, 106)], fill=255)
    elif name == 'abdomen': d.polygon([(46, 106), (82, 106), (80, 142), (48, 142)], fill=255)
    elif name == 'back': d.rectangle([60, 58, 67, 144], fill=255)
    elif name == 'hips': d.polygon([(44, 142), (84, 142), (86, 162), (64, 168), (42, 162)], fill=255)
    elif name == 'arms': both([(27, 82), (45, 84), (42, 130), (29, 130)])
    elif name == 'hands': both([(28, 131), (42, 131), (44, 150), (34, 156), (26, 149)])
    elif name == 'legs': both([(46, 164), (63, 168), (60, 230), (48, 230)])
    elif name == 'feet': both([(46, 231), (61, 231), (63, 244), (38, 247), (42, 239)])
    return m


def masks():
    """Twelve disjoint masks: the spine strip wins over chest and abdomen, which lose the strip."""
    out = {n: draw_region(n) for n in REGIONS}
    inv = out['back'].point(lambda v: 255 - v)
    for n in ('chest', 'abdomen'): out[n] = ImageChops.multiply(out[n], inv)
    return out


# three vital points per region, in pixels on the 128 x 256 canvas
VITAL = {
    'feet': [(52, 238), (75, 238), (48, 243)], 'legs': [(54, 190), (73, 190), (55, 214)], 'hips': [(50, 152), (77, 152), (64, 162)],
    'hands': [(36, 142), (91, 142), (33, 151)], 'arms': [(36, 100), (91, 100), (36, 120)], 'shoulders': [(34, 70), (93, 70), (40, 64)],
    'abdomen': [(54, 114), (74, 114), (54, 130)], 'back': [(64, 66), (64, 98), (64, 128)], 'chest': [(54, 74), (74, 74), (74, 94)],
    'throat': [(64, 50), (60, 56), (68, 56)], 'face': [(56, 28), (72, 28), (64, 38)], 'crown': [(64, 12), (56, 16), (72, 16)],
}


def edge(m):
    """The one-pixel boundary of a mask."""
    er = m.filter(__import__('PIL.ImageFilter', fromlist=['MinFilter']).MinFilter(3))
    return ImageChops.subtract(m, er)


def body_png():
    rng = random.Random(24)
    im = Image.new('RGBA', (W, H), PARCH)
    px = im.load()
    for y in range(H):
        for x in range(W):                      # a faint paper grain
            k = rng.randint(-5, 5)
            r, g, b, _ = PARCH
            px[x, y] = (r + k, g + k, b + k, 255)
    d = ImageDraw.Draw(im)
    ms = masks()
    for n in REGIONS:
        im.paste(Image.new('RGBA', (W, H), PARCH_L), (0, 0), ms[n])
    # gold meridians: the spine, and a line down each arm and leg
    for pts in ([(64, 12), (64, 60), (64, 144), (64, 168)], [(40, 66), (35, 100), (36, 142)], [(87, 66), (92, 100), (91, 142)],
                [(54, 168), (54, 230), (50, 244)], [(73, 168), (73, 230), (77, 244)], [(50, 62), (50, 106), (54, 142)], [(77, 62), (77, 106), (73, 142)]):
        d.line(pts, fill=GOLD, width=1)
    for n in REGIONS:
        e = edge(ms[n])
        im.paste(Image.new('RGBA', (W, H), INK), (0, 0), e)
    for n in REGIONS:
        for x, y in VITAL[n]:
            d.rectangle([x - 2, y - 2, x + 2, y + 2], fill=RED_D)
            d.rectangle([x - 1, y - 1, x + 1, y + 1], fill=RED)
            d.point((x - 1, y - 1), fill=(255, 150, 130, 255))
    # a double frame, ink outside and gold inside
    d.rectangle([0, 0, W - 1, H - 1], outline=INK)
    d.rectangle([2, 2, W - 3, H - 3], outline=GOLD_D)
    for x, y in ((4, 4), (W - 5, 4), (4, H - 5), (W - 5, H - 5)): d.rectangle([x - 1, y - 1, x + 1, y + 1], fill=GOLD)
    return im


def region_png(m):
    out = Image.new('RGBA', (W, H), (255, 255, 255, 0))
    out.putalpha(m)
    return out


def check():
    ms = masks()
    for n in REGIONS:
        for x, y in VITAL[n]:
            assert ms[n].getpixel((x, y)) == 255, (n, x, y)
    total = ImageChops.add(*[ms[n].point(lambda v: v // 255) for n in REGIONS[:2]])
    acc = Image.new('L', (W, H), 0)
    for n in REGIONS:
        one = ms[n].point(lambda v: 1 if v else 0)
        assert max(ImageChops.multiply(acc, one).getdata()) == 0, ('overlap', n)
        acc = ImageChops.add(acc, one)


def write_all(save):
    check()
    save(body_png(), 'gui/points/body')
    ms = masks()
    for i, n in enumerate(REGIONS): save(region_png(ms[n]), f'gui/points/pp_region_{i + 1:02d}')
    return 13
