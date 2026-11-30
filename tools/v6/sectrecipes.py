"""Wave 2.4.3 recipes for the sect building blocks (Haiku thread; stonecutting by Sonnet after the in-game check showed that identical crafting grids
   gave every player only the first sect's block). Eight blocks per sect, 144 in all (six, 108, before 2.4.8):
   <sect>_tile, _plaster, _pillar, _paving   at the stonecutter, one vanilla block each way, so the stonecutter lists all 18 sects' blocks to choose from:
                                              bricks -> tile, smooth sandstone -> plaster, any log -> pillar, stone bricks -> paving
   <sect>_tile_stairs   crafted: 4 from 6 roof tiles (the vanilla stair shape), or 1 from a tile at the stonecutter
   <sect>_tile_slab     crafted: 6 from 3 roof tiles in a row, or 2 from a tile at the stonecutter
   <sect>_paving_stairs and _paving_slab (2.4.8, the clean stair role of plan S19): the same two ways from the sect's paving
Crafting grids that need no sect-specific item would match the same recipe for every sect, so only the stairs and slab (which take a sect's own tile) are crafted.
write_all(recipe_dir) writes one JSON file per recipe, in the same format as tools/resources.py.
Deterministic: SECTS order from ids, no hash() and no sets."""
import json, os

from .ids import SECTS


def _shaped(pattern, key, result, count=1):
    obj = {"type": "minecraft:crafting_shaped", "category": "building", "key": key, "pattern": pattern}
    res = {"id": result}
    if count != 1: res["count"] = count
    obj["result"] = res
    return obj


def _cut(ingredient, result, count=1):
    return {"type": "minecraft:stonecutting", "ingredient": ingredient, "result": {"id": result, "count": count}}


def recipes(s):
    """The recipes of one sect: (file name without .json, recipe object)."""
    tile, stairs, slab = f'myriadthunder:{s}_tile', f'myriadthunder:{s}_tile_stairs', f'myriadthunder:{s}_tile_slab'
    paving, pstairs, pslab = f'myriadthunder:{s}_paving', f'myriadthunder:{s}_paving_stairs', f'myriadthunder:{s}_paving_slab'
    return [
        (f'{s}_tile', _cut("minecraft:bricks", tile)),
        (f'{s}_tile_stairs', _shaped(["T  ", "TT ", "TTT"], {"T": tile}, stairs, 4)),
        (f'{s}_tile_stairs_from_tile', _cut(tile, stairs)),
        (f'{s}_tile_slab', _shaped(["TTT"], {"T": tile}, slab, 6)),
        (f'{s}_tile_slab_from_tile', _cut(tile, slab, 2)),
        (f'{s}_plaster', _cut("minecraft:smooth_sandstone", f'myriadthunder:{s}_plaster')),
        (f'{s}_pillar', _cut("#minecraft:logs", f'myriadthunder:{s}_pillar')),
        (f'{s}_paving', _cut("minecraft:stone_bricks", f'myriadthunder:{s}_paving')),
        (f'{s}_paving_stairs', _shaped(["P  ", "PP ", "PPP"], {"P": paving}, pstairs, 4)),
        (f'{s}_paving_stairs_from_paving', _cut(paving, pstairs)),
        (f'{s}_paving_slab', _shaped(["PPP"], {"P": paving}, pslab, 6)),
        (f'{s}_paving_slab_from_paving', _cut(paving, pslab, 2)),
    ]


def write_all(recipe_dir):
    """Writes data/myriadthunder/recipe/<sect>_<part>.json under recipe_dir. Returns the number written."""
    os.makedirs(recipe_dir, exist_ok=True)
    n = 0
    for s in SECTS:
        for name, obj in recipes(s):
            with open(os.path.join(recipe_dir, name + '.json'), 'w', encoding='utf-8') as f:
                json.dump(obj, f, indent=2, ensure_ascii=False)
            n += 1
    return n
