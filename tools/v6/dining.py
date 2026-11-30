"""The dining table block (hall 0 to 3): one block id, four looks, richer at each tier.
0 outer hall: plain wood with clay bowls. 1 inner hall: pale pine with a jade inlay, porcelain and a jade teapot.
2 core hall: red lacquer with gold, plates of food and a gold stand. 3 leader and elder residences: black lacquer with a gold lattice,
a red runner, a tiered gold centrepiece, goblets and plates. Textures are noise and lines drawn in code."""
import math
from .items import noisy, el, item_def

NAMES = ['Plain Dining Table', 'Jade Inlaid Dining Table', 'Lacquered Dining Table', 'Banquet Table']
GOLD = (226, 184, 76, 255)
GOLD_D = (168, 124, 40, 255)
JADE = (92, 176, 138, 255)


def _top(h):
    if h == 0:      # planks running along the table
        return noisy((152, 110, 66), 7, 410, lambda x, y, c: (112, 78, 46, 255) if x % 4 == 0 else c)
    if h == 1:
        def f(x, y, c):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 2: return JADE
            if edge == 1: return (150, 110, 70, 255)
            if edge == 0: return (122, 88, 54, 255)
            return c
        return noisy((196, 156, 100), 6, 411, f)
    if h == 2:
        def f(x, y, c):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 1: return GOLD
            if edge == 0: return (110, 18, 22, 255)
            d = math.hypot(x - 7.5, y - 7.5)
            if 2.4 < d < 3.6: return GOLD
            return c
        return noisy((160, 30, 32), 5, 412, f)
    def f(x, y, c):          # black lacquer with a gold lattice
        edge = min(x, y, 15 - x, 15 - y)
        if edge == 1: return GOLD
        if edge == 0: return (10, 8, 12, 255)
        if edge >= 3 and (x % 4 == 3 or y % 4 == 3) and (x + y) % 2 == 0: return GOLD_D
        return c
    return noisy((28, 24, 32), 4, 413, f)


def _side(h):
    if h == 0: return noisy((120, 86, 52), 7, 420, lambda x, y, c: (90, 62, 38, 255) if y in (0, 15) else c)
    if h == 1: return noisy((168, 128, 80), 6, 421, lambda x, y, c: JADE if y == 3 else ((120, 90, 56, 255) if y in (0, 15) else c))
    if h == 2: return noisy((150, 26, 28), 5, 422, lambda x, y, c: GOLD if y in (2, 13) else c)
    return noisy((24, 20, 28), 4, 423, lambda x, y, c: GOLD if y in (2, 13) else (GOLD_D if y in (4, 11) and x % 2 == 0 else c))


def _ware():
    out = {}
    out['clay'] = noisy((166, 116, 74), 8, 430, lambda x, y, c: (132, 90, 56, 255) if y in (0, 15) else c)
    out['porcelain'] = noisy((236, 238, 244), 4, 431, lambda x, y, c: (84, 128, 196, 255) if y in (2, 3) else c)
    out['jade'] = noisy((104, 188, 146), 8, 432, lambda x, y, c: (150, 220, 184, 255) if (x + y) % 7 == 0 else c)
    out['gold'] = noisy((228, 186, 78), 8, 433, lambda x, y, c: (172, 128, 44, 255) if y in (0, 15) else c)
    def food(x, y, c):
        k = (x * 7 + y * 13) % 11
        if k < 2: return (196, 52, 40, 255)
        if k < 4: return (84, 152, 64, 255)
        if k == 5: return (236, 206, 120, 255)
        return c
    out['food'] = noisy((244, 238, 220), 6, 434, food)
    out['runner'] = noisy((158, 28, 30), 5, 435, lambda x, y, c: GOLD if x in (0, 15) else c)
    return out


def _models(h):
    ware = ["clay", "porcelain", "jade", "gold", "food", "runner"]
    tex = {"top": f"dining_table_{h}_top", "side": f"dining_table_{h}_side", "particle": f"dining_table_{h}_side"}
    tex.update({w: f"dining_ware_{w}" for w in ware})
    top = {"north": "side", "south": "side", "east": "side", "west": "side", "up": "top", "down": "side"}
    E = [el([0, 11, 0], [16, 15, 16], top)]
    for x, z in ((1, 1), (13, 1), (1, 13), (13, 13)): E.append(el([x, 0, z], [x + 2, 11, z + 2], "side"))
    if h >= 2:       # a stretcher between the legs
        E.append(el([3, 4, 1.5], [13, 6, 2.5], "side")); E.append(el([3, 4, 13.5], [13, 6, 14.5], "side"))
    def bowl(x, z, t="clay", s=3): return el([x, 15, z], [x + s, 17, z + s], t)
    def plate(x, z, f=True):
        r = [el([x, 15, z], [x + 4, 15.6, z + 4], "porcelain")]
        if f: r.append(el([x + 1, 15.6, z + 1], [x + 3, 16.4, z + 3], "food"))
        return r
    if h == 0:
        E += [bowl(3, 3), bowl(10, 4), bowl(6, 10), el([11, 15, 11], [14, 18, 14], "clay"), el([12, 18, 12], [13, 19, 13], "clay")]
    elif h == 1:
        E += [bowl(2, 2, "porcelain"), bowl(11, 2, "porcelain"), bowl(2, 11, "porcelain"), bowl(11, 11, "porcelain")]
        E += [el([6.5, 15, 6.5], [9.5, 19, 9.5], "jade"), el([7.5, 19, 7.5], [8.5, 20, 8.5], "jade"), el([5.5, 15, 7.5], [6.5, 16.5, 8.5], "jade"), el([9.5, 16, 7.5], [11, 17, 8.5], "jade")]
        E += [el([7, 15, 2.5], [9, 16.5, 4.5], "jade"), el([7, 15, 11.5], [9, 16.5, 13.5], "jade")]
    elif h == 2:
        E += plate(2, 2) + plate(10, 2) + plate(2, 10) + plate(10, 10)
        E += [el([6.5, 15, 6.5], [9.5, 16, 9.5], "gold"), el([7.5, 16, 7.5], [8.5, 19, 8.5], "gold"), el([6.5, 19, 6.5], [9.5, 19.6, 9.5], "gold")]
        E += [bowl(6.5, 2, "porcelain", 3), bowl(6.5, 11, "porcelain", 3)]
    else:
        E.append(el([5, 15, 0], [11, 15.2, 16], "runner"))
        E += [el([5.5, 15.2, 5.5], [10.5, 16.4, 10.5], "gold"), el([6.5, 16.4, 6.5], [9.5, 18.2, 9.5], "gold"), el([7.5, 18.2, 7.5], [8.5, 20, 8.5], "gold"),
              el([5.5, 20, 5.5], [10.5, 20.6, 10.5], "gold"), el([6.5, 20.6, 6.5], [9.5, 21.6, 9.5], "food")]
        E += plate(0.5, 0.5) + plate(11.5, 0.5) + plate(0.5, 11.5) + plate(11.5, 11.5)
        for x, z in ((3.5, 6), (12, 6), (3.5, 9.5), (12, 9.5)): E.append(el([x, 15.2, z], [x + 0.5 + 1, 17, z + 1.5], "gold"))
        E += [el([2, 15.2, 6.8], [3.2, 16.6, 8], "jade"), el([12.8, 15.2, 8], [14, 16.6, 9.2], "jade")]
    return {"parent": "minecraft:block/block", "textures": {k: "myriadthunder:block/" + v for k, v in tex.items()}, "elements": E}


def write_all(c):
    for h in range(4):
        c.save(_top(h), f'block/dining_table_{h}_top'); c.save(_side(h), f'block/dining_table_{h}_side')
    for k, im in _ware().items(): c.save(im, f'block/dining_ware_{k}')
    for h in range(4): c.w(f'models/block/dining_table_{h}.json', _models(h))
    c.w('blockstates/dining_table.json', {"variants": {f"hall={h}": {"model": f"myriadthunder:block/dining_table_{h}"} for h in range(4)}})
    node = lambda h: {"type": "minecraft:model", "model": f"myriadthunder:block/dining_table_{h}"}
    item_def(c, 'dining_table', {"type": "minecraft:select", "property": "minecraft:block_state", "block_state_property": "hall",
                                 "cases": [{"when": str(h), "model": node(h)} for h in range(4)], "fallback": node(0)})
    entries = [{"type": "minecraft:item", "name": "myriadthunder:dining_table",
                "condition": {"type": "minecraft:match_block", "blocks": "myriadthunder:dining_table", "state": {"hall": str(h)}},
                "modifier": [{"type": "minecraft:copy_state", "block": "myriadthunder:dining_table", "properties": ["hall"]},
                              {"type": "minecraft:set_components", "components": {"minecraft:item_name": {"translate": f"block.myriadthunder.dining_table.hall_{h}"}}}]} for h in range(4)]
    c.wd('loot_table/blocks/dining_table.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": entries, "condition": {"type": "minecraft:survives_explosion"}}],
                                                  "random_sequence": "myriadthunder:blocks/dining_table"})
    return 4


def lang():
    L = {'block.myriadthunder.dining_table': 'Dining Table'}
    for h, n in enumerate(NAMES): L[f'block.myriadthunder.dining_table.hall_{h}'] = n
    return L
