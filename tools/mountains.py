#!/usr/bin/env python3
"""2.4.23 (Opus): the mountain land of new worlds, made from the game's own overworld terrain.

Usage: python3 tools/mountains.py <minecraft-common-deobf-26.3.jar> <src/main/resources>

Copies the 26.3 overworld density functions that shape the land into the myriadthunder namespace, widens and
deepens them, and writes the noise settings myriadthunder:overworld and the "normal" world preset that points at
it. A world keeps the noise settings it was made with (level.dat names them), so worlds made before 2.4.23 keep
minecraft:overworld and their land; only new worlds get the mountains.

Changes against the game (the knobs are below):
- erosion: two and a half times the size (xz_scale 0.25 to 0.1) and biased low, so mountain land covers far wider areas;
- ridges: larger (0.25 to 0.15), so ranges run longer with broad valleys between them;
- continents: nudged inland (INLAND), so there is more land for the ranges and a little less sea.
"""
import json, sys, zipfile, pathlib

EROSION_SCALE, EROSION_BIAS, RIDGE_SCALE, INLAND = 0.1, -0.3, 0.15, 0.1
SHAPE = ["continents", "erosion", "ridges", "ridges_folded", "offset", "factor", "jaggedness", "depth",
         "sloped_cheese", "final_density", "preliminary_surface_level", "chunk_surface_level"]
SRC = "data/minecraft/worldgen/"


def rename(text):
    for n in SHAPE: text = text.replace('"minecraft:overworld/%s"' % n, '"myriadthunder:overworld/%s"' % n)
    return text


def main(jar, res):
    res = pathlib.Path(res)
    z = zipfile.ZipFile(jar)
    out = res / "data/myriadthunder/worldgen/density_function/overworld"
    out.mkdir(parents=True, exist_ok=True)
    for n in SHAPE:
        d = json.loads(rename(z.read(SRC + "density_function/overworld/%s.json" % n).decode()))
        if n == "erosion":
            d["input"]["xz_scale"] = EROSION_SCALE
            d["input"] = {"type": "minecraft:add", "left": d["input"], "right": EROSION_BIAS}
        if n == "continents":
            d["input"] = {"type": "minecraft:add", "left": d["input"], "right": INLAND}
        if n == "ridges":
            d["input"]["xz_scale"] = RIDGE_SCALE
        (out / ("%s.json" % n)).write_text(json.dumps(d, indent=2))
    ns = json.loads(rename(z.read(SRC + "noise_settings/overworld.json").decode()))
    p = res / "data/myriadthunder/worldgen/noise_settings"
    p.mkdir(parents=True, exist_ok=True)
    (p / "overworld.json").write_text(json.dumps(ns, indent=2))
    wp = json.loads(z.read(SRC + "world_preset/normal.json").decode())
    wp["dimensions"]["minecraft:overworld"]["generator"]["settings"] = "myriadthunder:overworld"
    p = res / "data/minecraft/worldgen/world_preset"
    p.mkdir(parents=True, exist_ok=True)
    (p / "normal.json").write_text(json.dumps(wp, indent=2))
    print("mountain land written:", len(SHAPE), "density functions, noise settings, world preset")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
