#!/usr/bin/env python3
"""2.4.46 (Opus): the land of worlds made from 2.4.46 on, with the sect lands (Fable 74).

Usage: python3 tools/sectlands.py <src/main/resources>

Copies the 2.4.23 mountain land (myriadthunder:overworld, written by tools/mountains.py, left byte for byte as it is so
that worlds made from 2.4.23 to 2.4.45 keep their land) to myriadthunder:overworld2, and mixes in the sect lands
(the density function type myriadthunder:sect_land, world/SectLandFunction) where they reach, by the game's lerp:

- offset     = lerp(w, the land's own, (H - 128) / 128)    (rule W1: the surface levels, the aquifers and surface rules follow)
- factor     = lerp(w, the land's own, F)                  (F: little roughness in the fields and on the cones, more in the ring)
- jaggedness = lerp(w, the land's own, 0)
- the router's continents, erosion, temperature and vegetation are lerped towards fixed values (rule B1: no ocean or
  snow biome in the lands); the names the splines read stay as they are.

The "normal" world preset then points at overworld2. Worlds keep their settings by key (world_gen_settings.dat).
"""
import json, pathlib, sys

OLD = "myriadthunder:overworld/"
# rule B1: the climate inside the lands (inland, temperate, a little dry, gentle): plains and their kin
CLIMATE = {"continents": 0.45, "erosion": 0.35, "temperature": 0.1, "vegetation": -0.15}


def leaf(what, v=1):
    d = {"type": "myriadthunder:sect_land", "what": what}
    if v > 1: d["v"] = v   # generation 1 (overworld2) is written without it, as 2.4.46 wrote it
    return d


def lerp(alpha, first, second): return {"type": "minecraft:lerp", "alpha": alpha, "first": first, "second": second}


def mix_second(d, value, w):
    """offset, factor and jaggedness are cache(lerp(blend_alpha, blend, SECOND)): the lands go into SECOND (Fable: keep blend_alpha and the outer cache)."""
    inner = d["input"]
    assert d["type"] == "minecraft:cache" and inner["type"] == "minecraft:lerp", d["type"]
    inner["second"] = lerp(w, inner["second"], value)
    return d


def write(res, gen, climate_leaves):
    """One generation of the sect lands: overworld2 (2.4.46, the fire and water sects) or overworld3 (2.4.47, every sect)."""
    new = "myriadthunder:overworld%d/" % gen
    w = new + "sect_weight"
    wg = res / "data/myriadthunder/worldgen"
    src, out = wg / "density_function/overworld", wg / ("density_function/overworld%d" % gen)
    out.mkdir(parents=True, exist_ok=True)
    for f in sorted(src.glob("*.json")):
        d = json.loads(f.read_text().replace(OLD, new))
        if f.stem == "offset": mix_second(d, new + "sect_offset", w)
        if f.stem == "factor": mix_second(d, new + "sect_factor", w)
        if f.stem == "jaggedness": mix_second(d, 0.0, w)
        (out / f.name).write_text(json.dumps(d, indent=2))
    whats = ("weight", "offset", "factor") + (("temperature", "vegetation") if climate_leaves else ())
    for what in whats:
        (out / ("sect_%s.json" % what)).write_text(json.dumps({"type": "minecraft:cache", "input": leaf(what, gen - 1)}, indent=2))
    ns = json.loads((wg / "noise_settings/overworld.json").read_text().replace(OLD, new))
    router = ns["noise_router"]
    for k, v in CLIMATE.items():
        # 2.4.47: each sect's own temperature and vegetation (SectLand.climate), the rest as 2.4.46's
        router[k] = lerp(w, router[k], new + "sect_" + k if climate_leaves and k in ("temperature", "vegetation") else v)
    if climate_leaves:
        # 2.4.47 (Fable 77 D): weirdness only picks biomes here, so the lands take the plain biome of their climate, no river stripes
        router["ridges"] = lerp(w, router["ridges"], -0.3)
        # (Fable 77 A) the spawn search reads spawn_target, not the router: a place in any land loses to one outside
        for pt in ns["spawn_target"]: pt[w] = [0.0, 0.0]
    (wg / ("noise_settings/overworld%d.json" % gen)).write_text(json.dumps(ns, indent=2))
    return len(list(out.glob("*.json")))


def main(res):
    res = pathlib.Path(res)
    # overworld2 must stay byte for byte as 2.4.46 wrote it (tools/overworld-2.4.46.sha256): it is written only when absent
    if not (res / "data/myriadthunder/worldgen/noise_settings/overworld2.json").exists(): write(res, 2, False)
    # overworld3 likewise as 2.4.49 wrote it (tools/overworld-2.4.49.sha256); 2.4.50 on: overworld4, lands generation 3
    if not (res / "data/myriadthunder/worldgen/noise_settings/overworld3.json").exists(): write(res, 3, True)
    n = write(res, 4, True)
    p = res / "data/minecraft/worldgen/world_preset/normal.json"
    wp = json.loads(p.read_text())
    wp["dimensions"]["minecraft:overworld"]["generator"]["settings"] = "myriadthunder:overworld4"
    p.write_text(json.dumps(wp, indent=2))
    print("sect lands written: overworld4 with", n, "density functions, noise settings, world preset")


if __name__ == "__main__":
    main(sys.argv[1])
