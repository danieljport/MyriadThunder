"""Spiritual storage (2.4.32, art and data only): the qiankun pouch (27 places), the spatial ring (54) and the Sumeru ring (108).

Items:  qiankun_pouch, spatial_ring, sumeru_ring (registered by the code; the gear component `storage` is Opus's)
Data:   16 px icons, flat item models, item definitions, shaped recipes (category equipment, †). Names in lang file 17.
"""
import math
from PIL import Image, ImageChops
from .ids import *
from .pix import *
from .items import item_def, model_node
from .materials import shaped, SILK, JADE
from .gear import RAMP, GOLD, GEM, INK, pal
from .people import C

SILKP = pal(hx('#9fc2ea'))


def pouch_icon():
    """A drawstring pouch of blue silk: a gathered neck with a gold cord and two tassels, a round belly, the yin and yang mark."""
    body = mask(16, lambda u: u.poly([(0.36, 0.3), (0.64, 0.3), (0.82, 0.5), (0.86, 0.72), (0.74, 0.9), (0.26, 0.9), (0.14, 0.72), (0.18, 0.5)]))
    im = bevel(body, SILKP)
    lip = mask(16, lambda u: u.poly([(0.26, 0.1), (0.38, 0.18), (0.5, 0.12), (0.62, 0.18), (0.74, 0.1), (0.66, 0.3), (0.34, 0.3)]))
    im = over(im, bevel(lip, pal(hx('#b8d4f4'))))
    cord = mask(16, lambda u: u.rect(0.34, 0.28, 0.66, 0.36))
    knot = mask(16, lambda u: u.ell(0.5, 0.32, 0.07))
    tas = mask(16, lambda u: (u.line([(0.5, 0.34), (0.3, 0.5)], 0.04), u.line([(0.5, 0.34), (0.7, 0.5)], 0.04), u.ell(0.3, 0.52, 0.04), u.ell(0.7, 0.52, 0.04)))
    im = over(im, flat(cord, GOLD['m']), flat(tas, GOLD['d']), bevel(knot, GOLD))
    im = outline(im, (26, 40, 72))
    px = im.load()
    # the yin and yang mark: a 5 x 5 disc, half white and half ink, with an eye in each half
    cx, cy = 8, 11
    for dy in range(-2, 3):
        for dx in range(-2, 3):
            if dx * dx + dy * dy > 5: continue
            curve = -0.9 * math.sin(math.pi * dy / 4)
            white = dx > curve
            px[cx + dx, cy + dy] = C((250, 250, 244) if white else (30, 34, 54))
    px[cx + 1, cy - 1] = C((30, 34, 54)); px[cx - 1, cy + 1] = C((250, 250, 244))
    return im


def ring_base(m, band_radius=0.3):
    band = mask(16, lambda u: u.ring(0.5, 0.58, band_radius, 0.1))
    return band, bevel(band, RAMP[m])


def spatial_icon():
    """A jade ring whose hole holds a faint swirl of starlight."""
    band, im = ring_base('jade')
    hole = mask(16, lambda u: u.ell(0.5, 0.58, 0.19))
    sky = flat(hole, (22, 20, 58))
    im = over(sky, im)
    px = im.load()
    for (x, y, c) in ((6, 9, (200, 220, 255)), (8, 8, (255, 255, 255)), (10, 9, (170, 190, 255)), (9, 11, (200, 220, 255)), (7, 11, (140, 160, 240)), (8, 10, (110, 130, 220))):
        if px[x, y][3]: px[x, y] = C(c)
    setting = mask(16, lambda u: u.poly([(0.44, 0.3), (0.56, 0.3), (0.58, 0.38), (0.42, 0.38)]))
    stone = mask(16, lambda u: u.poly([(0.5, 0.08), (0.64, 0.2), (0.5, 0.34), (0.36, 0.2)]))
    im = over(im, bevel(setting, GOLD), bevel(stone, pal(hx('#9fd8ff'))), flat(mask(16, lambda u: u.ell(0.46, 0.18, 0.03)), (255, 255, 255)))
    return outline(im, INK['jade'])


def sumeru_icon():
    """A spirit steel ring set with a tiny galaxy stone on a gold mount, with a faint gold halo around the stone."""
    band = mask(16, lambda u: u.ring(0.5, 0.64, 0.28, 0.1))
    im = bevel(band, RAMP['spirit_steel'])
    stone = mask(16, lambda u: u.poly([(0.5, 0.06), (0.68, 0.24), (0.5, 0.42), (0.32, 0.24)]))
    galaxy = bevel(stone, pal(hx('#5a3aa8')))
    gp = galaxy.load()
    for (x, y, c) in ((8, 2, (255, 255, 255)), (7, 4, (200, 170, 255)), (9, 5, (255, 220, 255)), (8, 4, (120, 200, 255)), (10, 3, (255, 255, 255)), (6, 3, (160, 120, 255))):
        if gp[x, y][3]: gp[x, y] = C(c)
    mount = mask(16, lambda u: u.poly([(0.5, 0.02), (0.74, 0.24), (0.5, 0.48), (0.26, 0.24)]))
    im = over(im, flat(mount, GOLD['d']), galaxy)
    im = outline(im, INK['spirit_steel'])
    halo = glow(mount, hx('#ffd060'), 1, 140)
    return over(halo, im)


ICONS = {'qiankun_pouch': pouch_icon, 'spatial_ring': spatial_icon, 'sumeru_ring': sumeru_icon}


def write_all(c):
    for name, fn in ICONS.items():
        c.save(fn(), f'item/{name}')
        c.w(f'models/item/{name}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"myriadthunder:item/{name}"}})
        item_def(c, name, model_node(name))
    # recipes (†): the pouch is reachable around Qi Building, the rings later
    shaped(c, 'qiankun_pouch', [' S ', 'CQC', ' C '], {"S": "minecraft:string", "C": "myriadthunder:silk_cloth", "Q": "myriadthunder:qi_crystal_low"}, 'myriadthunder:qiankun_pouch', 1, 'equipment')
    shaped(c, 'spatial_ring', [' E ', 'MRM', ' Q '], {"E": "minecraft:ender_pearl", "M": "myriadthunder:meteorite_steel_ingot", "R": "myriadthunder:jade_ring", "Q": "myriadthunder:qi_crystal_medium"}, 'myriadthunder:spatial_ring', 1, 'equipment')
    shaped(c, 'sumeru_ring', ['QEQ', 'SRS', 'QQQ'], {"E": "minecraft:ender_eye", "S": "myriadthunder:spirit_steel_ingot", "R": "myriadthunder:spatial_ring", "Q": "myriadthunder:qi_crystal_high"}, 'myriadthunder:sumeru_ring', 1, 'equipment')
    return len(ICONS)
