"""The 32 px item art (2.5.1.10, 2.5.0 items 1 and 3).

The art is drawn, not generated: tools/art/items32/<texture>.png, one file per item texture, named by the texture it
replaces (SOURCES.json says where each came from). Two hooks keep the generators from painting over it:

  covers(rel)   True for 'item/<name>' when the art set has <name>. tools/resources.py and Ctx.save skip those saves,
                so a full generator run never writes a 32 px file (the hash test in tools/items32_check.py proves it).
  install(c)    runs last in v6.generate: copies the art into textures/item/, writes the pill and ingredient models
                and item definitions, draws the two small pips, and removes the retired overlay layers.

Pills no longer stack a tinted body and a tinted mark. Each grade of each pill is its own picture (Low, Mid, High, Peak),
picked by the stack's myriadthunder:grade; the region tier, which used to tint the whole pill, now tints a small pip in
the bottom right corner. Martial pills have one picture per martial realm, so their grade shows as a second pip, bottom
left. Herbs and cores keep their full colour art with the same tier pip.
Never smooth or rescale the art: it is copied byte for byte from the art folder.
"""
import os
import shutil
from PIL import Image

ART = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'art', 'items32'))
GRADES = ('low', 'mid', 'high', 'peak')               # Data.GRADES, index 0 to 3; ModContent.grade() falls back to Mid
GRADED_PILLS = ('qi_gathering_pill', 'breakthrough_pill', 'enlightenment_pill', 'longevity_pill', 'harmony_pill',
                'attribute_pill', 'martial_essence_pill', 'thunder_ward_pill')
CONSTANT_PILLS = ('blood_essence_pill', 'bloodline_awakening_pill', 'body_tempering_pill')   # V6Wares: one pill, no grade on the stack
MARTIAL = range(1, 15)
INGREDIENTS = ('spirit_herb', 'rare_spirit_herb', 'beast_core', 'master_core')   # tinted by region tier, custom_model_data colour 0
TIER_PIP, GRADE_PIP = 'tier_pip', 'grade_pip'
# layers of the 16 px pills and ingredients that the whole pictures replace
RETIRED = (['pill_body', 'core_light', 'herb_sparkle', 'master_core_frame']
           + [p + '_mark' for p in GRADED_PILLS + CONSTANT_PILLS + ('martial_pill',)]
           + [f'martial_pill_mark_{m}' for m in MARTIAL])

_names = None


def names():
    """Texture names the art set covers (file names without .png)."""
    global _names
    if _names is None:
        _names = frozenset(f[:-4] for f in os.listdir(ART) if f.endswith('.png')) if os.path.isdir(ART) else frozenset()
    return _names


def covers(rel):
    """True when rel ('item/<name>') is drawn in the 32 px art set, so a generator must not write it."""
    return rel.startswith('item/') and rel[5:] in names()


# ------------------------------------------------------------------ the two pips (white, so the tint shows the colour)
def _pip(corner):
    """A 7 by 7 faceted gem in a corner of a 32 px layer: light top facet, white body, grey lower facet, black rim."""
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    px = im.load()
    x0, y0 = (25, 25) if corner == 'right' else (0, 25)
    for dy in range(7):
        for dx in range(7):
            d = abs(dx - 3) + abs(dy - 3)
            if d > 3:
                continue
            if d == 3:
                c = (24, 20, 28, 255)                        # rim
            elif dy < 3 and dx <= 3:
                c = (255, 255, 255, 255)                     # lit facet
            elif dy > 3 or dx > 3:
                c = (178, 178, 178, 255)                     # shade facet
            else:
                c = (226, 226, 226, 255)
            px[x0 + dx, y0 + dy] = c
    return im


def _model(c, name, layers):
    c.w(f'models/item/{name}.json', {"parent": "minecraft:item/generated",
                                    "textures": {f"layer{i}": "myriadthunder:item/" + l for i, l in enumerate(layers)}})


def _node(name, tints):
    return {"type": "minecraft:model", "model": "myriadthunder:item/" + name, "tints": tints}


WHITE = {"type": "minecraft:constant", "value": 16777215}


def _cmd(i):
    return {"type": "minecraft:custom_model_data", "index": i, "default": 16777215}


def install(c):
    """Copy the art in and write the pill and ingredient models. Returns the number of art files installed.
    MT_ITEMS32_HOLD=1 holds the install back (the hash test in tools/items32_check.py uses it)."""
    if os.environ.get('MT_ITEMS32_HOLD'):
        return 0
    tex = os.path.join(c.A, 'textures', 'item')
    os.makedirs(tex, exist_ok=True)
    for n in sorted(names()):
        shutil.copyfile(os.path.join(ART, n + '.png'), os.path.join(tex, n + '.png'))
    _pip('right').save(os.path.join(tex, TIER_PIP + '.png'))
    _pip('left').save(os.path.join(tex, GRADE_PIP + '.png'))
    for n in RETIRED:
        for p in (os.path.join(tex, n + '.png'), os.path.join(c.A, 'models', 'item', n + '.json')):
            if os.path.exists(p):
                os.remove(p)

    # graded pills: the picture by grade, the tier pip tinted with the region colour (custom_model_data colour 0)
    for p in GRADED_PILLS:
        for g in GRADES:
            _model(c, f'{p}_{g}', [f'{p}_{g}', TIER_PIP])
        cases = [{"when": i, "model": _node(f'{p}_{g}', [WHITE, _cmd(0)])} for i, g in enumerate(GRADES)]
        c.w(f'items/{p}.json', {"model": {"type": "minecraft:select", "property": "minecraft:component",
                                          "component": "myriadthunder:grade", "cases": cases,
                                          "fallback": _node(f'{p}_mid', [WHITE, _cmd(0)])}})
    # stale single-layer pill models from 2.5.1.7 and before
    for p in GRADED_PILLS:
        old = os.path.join(c.A, 'models', 'item', p + '.json')
        if os.path.exists(old):
            os.remove(old)

    # the three V6Wares pills carry no grade or tier: one picture (drawn at Mid), no pip
    for p in CONSTANT_PILLS:
        _model(c, p, [p])
        c.w(f'items/{p}.json', {"model": {"type": "minecraft:model", "model": "myriadthunder:item/" + p}})

    # martial pills: the picture by martial realm, tier pip (colour 0) and grade pip (colour 1)
    for m in [None] + list(MARTIAL):
        n = 'martial_pill' if m is None else f'martial_pill_{m}'
        _model(c, n, [n, TIER_PIP, GRADE_PIP])
    mnode = lambda n: _node(n, [WHITE, _cmd(0), _cmd(1)])
    c.w('items/martial_pill.json', {"model": {"type": "minecraft:select", "property": "minecraft:component",
                                              "component": "myriadthunder:martial_realm",
                                              "cases": [{"when": m, "model": mnode(f'martial_pill_{m}')} for m in MARTIAL],
                                              "fallback": mnode('martial_pill')}})

    # herbs and cores: the whole picture and the tier pip
    for n in INGREDIENTS:
        _model(c, n, [n, TIER_PIP])
        c.w(f'items/{n}.json', {"model": _node(n, [WHITE, _cmd(0)])})
    return len(names())
