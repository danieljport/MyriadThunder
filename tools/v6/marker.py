"""The court marker (2.4.8, plan S3): a stone stele a block and three quarters tall that says which court you stand in. One block id, property tier 0 to 3
(outer, inner, core, residences) and a facing; four looks. The colour is the tier colour of S4: outer grey, inner blue, core gold,
residences red. The face carries a round crest and ribbons (one, two, three, and three inside a gold border for the residences)."""
import math
from .items import noisy, item_def

NAMES = ['Outer Court Marker', 'Inner Court Marker', 'Core Court Marker', 'Residence Court Marker']
ACCENT = [(150, 152, 160), (70, 122, 214), (228, 186, 78), (190, 44, 44)]
STONE = [(120, 120, 124), (112, 118, 132), (130, 124, 112), (118, 106, 108)]
GOLD = (228, 186, 78, 255)
RIB = [(7, 8), (6, 9), (5, 7, 8, 10), (5, 7, 8, 10)]   # columns of the ribbons: one, two, three, three


def _front(t):
    a = ACCENT[t] + (255,)
    dark = tuple(max(0, v - 70) for v in ACCENT[t]) + (255,)
    def f(x, y, c):
        # the face is the middle 8 by 11 of the texture: u 4..11, v 2..12
        if not (4 <= x <= 11 and 2 <= y <= 12): return c
        if t == 3 and (x in (4, 11) or y in (2, 12)): return GOLD
        d = math.hypot(x - 7.5, y - 4.5)
        if 1.4 < d < 2.6: return a                # the ring of the crest
        if d <= 1.4: return dark                  # its eye
        if 8 <= y <= 10 and x in RIB[t]: return a if y < 10 else dark   # ribbons hanging under the crest
        return c
    return noisy(STONE[t], 6, 910 + t, f)


def _side(t):
    a = ACCENT[t] + (255,)
    return noisy(STONE[t], 7, 920 + t, lambda x, y, c: a if y in (2, 12) and 3 <= x <= 12 else (tuple(max(0, v - 28) for v in c[:3]) + (255,) if y in (0, 15) else c))


def _top(t):
    a = ACCENT[t] + (255,)
    return noisy(tuple(min(255, v + 12) for v in STONE[t]), 5, 930 + t, lambda x, y, c: a if min(x, y, 15 - x, 15 - y) == 2 else c)


def _el(f, t, faces):
    return {"from": f, "to": t, "faces": faces}


def _model(t):
    tex = {"front": f"court_marker_{t}_front", "side": f"court_marker_{t}_side", "top": f"court_marker_{t}_top", "particle": f"court_marker_{t}_side"}
    plain = lambda: {k: {"texture": "#side"} for k in ('north', 'south', 'east', 'west')}
    def box(f, to, front=None):
        fc = plain(); fc["up"] = {"texture": "#top"}; fc["down"] = {"texture": "#side"}
        if front: fc["north"] = {"texture": "#front", "uv": front}
        return _el(f, to, fc)
    E = [box([3, 0, 4], [13, 3, 12]),                       # plinth
         box([4, 3, 5], [12, 14, 11]),                      # lower shaft, plain
         box([4, 14, 5], [12, 25, 11], [4, 2, 12, 13]),     # upper shaft, crest on the north face (a stele a block and three quarters tall: it has to read at a gate)
         box([3, 25, 4], [13, 28, 12])]                     # cap
    return {"parent": "minecraft:block/block", "textures": {k: "myriadthunder:block/" + v for k, v in tex.items()}, "elements": E}


def write_all(c):
    for t in range(4):
        c.save(_front(t), f'block/court_marker_{t}_front'); c.save(_side(t), f'block/court_marker_{t}_side'); c.save(_top(t), f'block/court_marker_{t}_top')
        c.w(f'models/block/court_marker_{t}.json', _model(t))
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    c.w('blockstates/court_marker.json', {"variants": {f"facing={d},tier={t}": {"model": f"myriadthunder:block/court_marker_{t}", "y": y} for d, y in rot.items() for t in range(4)}})
    node = lambda t: {"type": "minecraft:model", "model": f"myriadthunder:block/court_marker_{t}"}
    item_def(c, 'court_marker', {"type": "minecraft:select", "property": "minecraft:block_state", "block_state_property": "tier",
                                 "cases": [{"when": str(t), "model": node(t)} for t in range(4)], "fallback": node(0)})
    entries = [{"type": "minecraft:item", "name": "myriadthunder:court_marker",
                "condition": {"type": "minecraft:match_block", "blocks": "myriadthunder:court_marker", "state": {"tier": str(t)}},
                "modifier": [{"type": "minecraft:copy_state", "block": "myriadthunder:court_marker", "properties": ["tier"]},
                              {"type": "minecraft:set_components", "components": {"minecraft:item_name": {"translate": f"block.myriadthunder.court_marker.tier_{t}"}}}]} for t in range(4)]
    c.wd('loot_table/blocks/court_marker.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": entries, "condition": {"type": "minecraft:survives_explosion"}}],
                                                  "random_sequence": "myriadthunder:blocks/court_marker"})
    return 4


def lang():
    L = {'block.myriadthunder.court_marker': 'Court Marker'}
    for t, n in enumerate(NAMES): L[f'block.myriadthunder.court_marker.tier_{t}'] = n
    return L
