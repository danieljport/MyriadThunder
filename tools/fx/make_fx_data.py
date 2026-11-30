#!/usr/bin/env python3
"""Builds the pixel-art effect data for Myriad Thunder: copies the strips, measures them, and writes the
per-ability and per-combo tables the effects renderer reads. Standard library plus Pillow only.

Run from the tree root:  python3 -I tools/fx/make_fx_data.py /home/user/work/src
The tables below (PXB and friends) are copied from the reference renderer, graphics-2.5/viewer/src/stage.js.
"""
import json
import os
import re
import shutil
import sys

from PIL import Image

ART = "/mnt/project-files/graphics-2.5"
STRIP_DIR = ART + "/viewer/lib/mc"
DESIGN = ART + "/design.json"
SKIP = {"icons_tech.png", "icons_realm.png"}

PXFX_EL = ['metal', 'wood', 'water', 'fire', 'earth', 'lightning', 'wind', 'ice', 'martial', 'taiji']
PXFX_COMBO = {'wildfire': 'wildfire', 'magma': 'magma_seal', 'ironmountain': 'iron_mountain', 'mercury': 'mercury_tide', 'springrain': 'spring_rain'}
PXB = {
    "earth_buff_body": [0.12, 0.03, 0.88, 0.75],
    "earth_buff_ground": [0.12, 0.12, 0.91, 0.81],
    "earth_move_end": [0.12, 0.16, 0.88, 0.69],
    "earth_move_start": [0.12, 0.12, 0.88, 0.75],
    "earth_move_trail": [0.09, 0.22, 0.91, 0.5],
    "fire_buff_body": [0.16, 0.0, 0.84, 0.78],
    "fire_buff_ground": [0.12, 0.16, 0.91, 0.81],
    "fire_move_end": [0.16, 0.12, 0.84, 0.72],
    "fire_move_start": [0.16, 0.12, 0.88, 0.78],
    "fire_move_trail": [0.09, 0.25, 0.88, 0.53],
    "ice_buff_body": [0.12, 0.06, 0.88, 0.84],
    "ice_buff_ground": [0.12, 0.06, 0.88, 0.81],
    "ice_move_end": [0.12, 0.12, 0.91, 0.66],
    "ice_move_start": [0.12, 0.12, 0.84, 0.75],
    "ice_move_trail": [0.09, 0.22, 0.88, 0.56],
    "lightning_buff_body": [0.12, 0.06, 0.84, 0.81],
    "lightning_buff_ground": [0.06, 0.09, 0.88, 0.81],
    "lightning_move_end": [0.19, 0.09, 0.84, 0.69],
    "lightning_move_start": [0.19, 0.09, 0.81, 0.84],
    "lightning_move_trail": [0.06, 0.16, 0.91, 0.59],
    "martial_buff_body": [0.16, 0.0, 0.84, 0.75],
    "martial_buff_ground": [0.12, 0.12, 0.91, 0.81],
    "martial_move_end": [0.12, 0.16, 0.88, 0.62],
    "martial_move_start": [0.09, 0.12, 0.88, 0.75],
    "martial_move_trail": [0.06, 0.19, 0.91, 0.62],
    "metal_buff_body": [0.06, 0.06, 0.91, 0.88],
    "metal_buff_ground": [0.06, 0.09, 0.91, 0.84],
    "metal_move_end": [0.12, 0.09, 0.88, 0.91],
    "metal_move_start": [0.19, 0.06, 0.81, 0.88],
    "metal_move_trail": [0.06, 0.28, 0.88, 0.59],
    "qi_bolt": [0.06, 0.28, 0.91, 0.66],
    "qi_bolt_impact": [0.16, 0.19, 0.84, 0.75],
    "qi_palm": [0.03, 0.19, 0.91, 0.84],
    "qi_sense": [0.06, 0.19, 0.91, 0.72],
    "qi_shield": [0.19, 0.12, 0.88, 0.75],
    "taiji_buff_circle": [0.16, 0.09, 0.84, 0.81],
    "taiji_buff_rise": [0.09, 0.06, 0.88, 0.75],
    "ult_cauldron_suppression_fall": [0.09, 0.06, 0.94, 0.88],
    "ult_cauldron_suppression_gather": [0.05, 0.06, 0.95, 0.83],
    "ult_cauldron_suppression_impact": [0.05, 0.16, 0.95, 0.78],
    "ult_eternal_winter_alt_fall": [0.11, 0.09, 0.88, 0.89],
    "ult_eternal_winter_alt_gather": [0.09, 0.11, 0.89, 0.78],
    "ult_eternal_winter_alt_impact": [0.06, 0.16, 0.94, 0.81],
    "ult_eternal_winter_fall": [0.12, 0.11, 0.88, 0.84],
    "ult_eternal_winter_gather": [0.08, 0.06, 0.91, 0.81],
    "ult_eternal_winter_impact": [0.06, 0.14, 0.91, 0.78],
    "ult_falling_star_seal_fall": [0.2, 0.09, 0.8, 0.89],
    "ult_falling_star_seal_gather": [0.05, 0.05, 0.92, 0.84],
    "ult_falling_star_seal_impact": [0.06, 0.12, 0.95, 0.84],
    "ult_five_peaks_fall": [0.06, 0.09, 0.92, 0.81],
    "ult_five_peaks_gather": [0.06, 0.08, 0.92, 0.73],
    "ult_five_peaks_impact": [0.06, 0.17, 0.94, 0.7],
    "ult_great_flood_fall": [0.03, 0.09, 0.92, 0.78],
    "ult_great_flood_gather": [0.03, 0.08, 0.91, 0.77],
    "ult_great_flood_impact": [0.03, 0.14, 0.92, 0.75],
    "ult_great_sun_fall": [0.17, 0.09, 0.84, 0.83],
    "ult_great_sun_gather": [0.09, 0.05, 0.92, 0.73],
    "ult_great_sun_impact": [0.05, 0.11, 0.95, 0.69],
    "ult_heaven_splitting_sword_fall": [0.25, 0.11, 0.75, 0.84],
    "ult_heaven_splitting_sword_gather": [0.06, 0.11, 0.92, 0.72],
    "ult_heaven_splitting_sword_impact": [0.09, 0.14, 0.92, 0.7],
    "ult_heavenly_tempest_fall": [0.05, 0.09, 0.94, 0.78],
    "ult_heavenly_tempest_gather": [0.05, 0.11, 0.94, 0.67],
    "ult_heavenly_tempest_impact": [0.06, 0.09, 0.91, 0.75],
    "ult_hundred_steps_fist_fall": [0.03, 0.14, 0.94, 0.81],
    "ult_hundred_steps_fist_gather": [0.03, 0.03, 0.91, 0.84],
    "ult_hundred_steps_fist_impact": [0.03, 0.09, 0.94, 0.75],
    "ult_judgement_bolt_fall": [0.08, 0.11, 0.92, 0.84],
    "ult_judgement_bolt_gather": [0.05, 0.09, 0.95, 0.78],
    "ult_judgement_bolt_impact": [0.05, 0.11, 0.94, 0.81],
    "ult_phoenix_ascends_fall": [0.03, 0.12, 0.91, 0.78],
    "ult_phoenix_ascends_gather": [0.02, 0.05, 0.92, 0.83],
    "ult_phoenix_ascends_impact": [0.03, 0.08, 0.92, 0.73],
    "ult_supreme_ultimate_fist_fall": [0.05, 0.09, 0.94, 0.88],
    "ult_supreme_ultimate_fist_gather": [0.08, 0.11, 0.91, 0.77],
    "ult_supreme_ultimate_fist_impact": [0.03, 0.14, 0.92, 0.77],
    "ult_ten_thousand_swords_fall": [0.09, 0.09, 0.91, 0.88],
    "ult_ten_thousand_swords_gather": [0.09, 0.09, 0.95, 0.88],
    "ult_ten_thousand_swords_impact": [0.06, 0.11, 0.94, 0.81],
    "ult_thunder_wrath_fall": [0.09, 0.09, 0.92, 0.8],
    "ult_thunder_wrath_gather": [0.06, 0.11, 0.92, 0.69],
    "ult_thunder_wrath_impact": [0.06, 0.11, 0.92, 0.81],
    "ult_world_tree_fall": [0.05, 0.09, 0.94, 0.86],
    "ult_world_tree_gather": [0.05, 0.11, 0.94, 0.7],
    "ult_world_tree_impact": [0.06, 0.12, 0.94, 0.83],
    "ult_yin_yang_sword_circle_fall": [0.17, 0.17, 0.88, 0.78],
    "ult_yin_yang_sword_circle_gather": [0.05, 0.09, 0.94, 0.86],
    "ult_yin_yang_sword_circle_impact": [0.06, 0.12, 0.95, 0.91],
    "water_buff_body": [0.16, 0.06, 0.81, 0.78],
    "water_buff_ground": [0.06, 0.12, 0.94, 0.81],
    "water_move_end": [0.09, 0.09, 0.91, 0.69],
    "water_move_start": [0.16, 0.12, 0.84, 0.75],
    "water_move_trail": [0.09, 0.25, 0.91, 0.59],
    "wind_buff_body": [0.12, 0.09, 0.94, 0.81],
    "wind_buff_ground": [0.09, 0.16, 0.91, 0.81],
    "wind_gust_ride": [0.06, 0.25, 0.94, 0.72],
    "wind_move_start": [0.16, 0.09, 0.84, 0.78],
    "wind_move_trail": [0.09, 0.19, 0.91, 0.59],
    "wood_buff_body": [0.09, 0.06, 0.88, 0.84],
    "wood_buff_ground": [0.09, 0.12, 0.88, 0.81],
    "wood_move_end": [0.12, 0.09, 0.88, 0.72],
    "wood_move_start": [0.16, 0.12, 0.88, 0.81],
    "wood_move_trail": [0.09, 0.19, 0.91, 0.53],
}
PX_BUFF = {
    'abil_metal_resonance': {'body': ['metal_buff_body', 2.4, 'c', 1.15], 'ground': ['metal_buff_ground', 3.2]},
    'abil_spring_renewal': {'body': ['wood_buff_body', 2.6, 'b', 0]},
    'sig_verdant': {'ground': ['wood_buff_ground', 3.8]},
    'abil_still_heart': {'body': ['water_buff_body', 2.4, 'c', 1.2], 'ground': ['water_buff_ground', 3.2]},
    'abil_overheat': {'body': ['fire_buff_body', 2.6, 'b', 0]},
    'abil_scorching_aura': {'ground': ['fire_buff_ground', 3.8]},
    'abil_earth_heart': {'body': ['earth_buff_body', 2.6, 'b', 0], 'ground': ['earth_buff_ground', 3.2]},
    'abil_thunder_heart': {'body': ['lightning_buff_body', 2.4, 'c', 1.2], 'ground': ['lightning_buff_ground', 3.2]},
    'abil_slipstream': {'body': ['wind_buff_body', 2.6, 'c', 1.0], 'ground': ['wind_buff_ground', 3.2]},
    'abil_cold_moon': {'body': ['ice_buff_body', 2.6, 't', 2.4, True], 'ground': ['ice_buff_ground', 3.2]},
    'abil_blood_surge': {'body': ['martial_buff_body', 2.6, 'b', 0], 'ground': ['martial_buff_ground', 3.2]},
    'abil_two_forms': {'body': ['taiji_buff_rise', 3.0, 'b', 0.9], 'then': ['taiji_buff_circle', 1.8, 'c', 2.6]},
    'abil_spirit_sense': {'ground': ['qi_sense', 6.5], 'once': True},
}
PX_OVAL = {'metal_buff_ground': 1.2, 'water_buff_ground': 1.25, 'qi_sense': 1.5}
PX_MOVE = {'abil_flash_step': 'metal', 'abil_root_step': 'wood', 'abil_flowing_step': 'water', 'abil_ember_dash': 'fire',
           'abil_ground_shift': 'earth', 'abil_lightning_step': 'lightning', 'abil_drifting_leaf': 'wind',
           'abil_frozen_lake_step': 'ice', 'abil_light_body': 'martial', 'sig_wind': 'wind'}
PX_TRAIL_Y = {'metal': 1.0, 'lightning': 1.0, 'wind': 0.9}
PX_ULT = {'wrath': 'thunder_wrath', 'abil_heaven_splitting_sword': 'heaven_splitting_sword', 'abil_world_tree': 'world_tree',
          'abil_great_flood': 'great_flood', 'abil_great_sun_descends': 'great_sun', 'abil_five_peaks': 'five_peaks',
          'abil_heavenly_tempest': 'heavenly_tempest', 'abil_eternal_winter': 'eternal_winter',
          'abil_supreme_ultimate': 'supreme_ultimate_fist', 'abil_hundred_steps': 'hundred_steps_fist',
          'sig_thunder': 'judgement_bolt', 'sig_sword': 'ten_thousand_swords', 'sig_cauldron': 'cauldron_suppression',
          'sig_starpalace': 'falling_star_seal', 'sig_taijisword': 'yin_yang_sword_circle', 'sig_phoenix': 'phoenix_ascends'}
PX_ULT_GROUNDED = ['great_flood', 'phoenix_ascends', 'yin_yang_sword_circle']
DEFAULT_ARCH = {'strike': 'bolt', 'area': 'ring', 'ward': 'shell', 'buff': 'mantle', 'movement': 'dash', 'ultimate': 'descent'}
DEFAULT_STAGES = {'strike': 6, 'area': 8, 'ward': 6, 'buff': 6, 'movement': 6, 'ultimate': 11}
ROWS = ['strike', 'impact', 'area', 'ward', 'status']


def px_name(pal, row):
    """The strip for a row of a palette, as the reference renderer's pxName."""
    if pal in PXFX_EL:
        return pal + '_' + row
    if pal == 'none':
        return {'strike': 'qi_bolt', 'impact': 'qi_bolt_impact', 'ward': 'qi_shield'}.get(row)
    return None


# ---------------------------------------------------------------- strips

def r2(v):
    return round(v, 2)


def measure(path):
    im = Image.open(path)
    im.load()
    h = im.size[1]
    w = im.size[0]
    n = max(1, round(w / h))
    if im.mode == "RGB":
        add = True
        rgba = im.convert("RGBA")
    else:
        rgba = im.convert("RGBA")
        alphas = rgba.getchannel("A")
        lo, hi = alphas.getextrema()
        add = lo == 255
    px = rgba.load()
    x0 = y0 = 10 ** 9
    x1 = y1 = -1
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            lit = max(r, g, b) > 24 if add else a > 24
            if lit:
                fx = x % h
                if fx < x0: x0 = fx
                if fx > x1: x1 = fx
                if y < y0: y0 = y
                if y > y1: y1 = y
    if x1 < 0:
        box = [0.0, 0.0, 0.0, 0.0]
    else:
        box = [r2(x0 / h), r2(y0 / h), r2((x1 + 1) / h), r2((y1 + 1) / h)]
    return {"n": n, "px": h, "blend": "add" if add else "alpha", "box": box}


# ---------------------------------------------------------------- the mod's Java

def split_args(s):
    out, cur, depth, q = [], [], 0, False
    i = 0
    while i < len(s):
        c = s[i]
        if q:
            cur.append(c)
            if c == '\\':
                i += 1
                cur.append(s[i])
            elif c == '"':
                q = False
        elif c == '"':
            q = True
            cur.append(c)
        elif c == '(':
            depth += 1
            cur.append(c)
        elif c == ')':
            depth -= 1
            cur.append(c)
        elif c == ',' and depth == 0:
            out.append(''.join(cur).strip())
            cur = []
        else:
            cur.append(c)
        i += 1
    out.append(''.join(cur).strip())
    return out


def call_args(src, start):
    """The text between the parentheses of the call whose '(' is at start."""
    depth, q, i = 0, False, start
    while i < len(src):
        c = src[i]
        if q:
            if c == '\\':
                i += 1
            elif c == '"':
                q = False
        elif c == '"':
            q = True
        elif c == '(':
            depth += 1
        elif c == ')':
            depth -= 1
            if depth == 0:
                return src[start + 1:i]
        i += 1
    raise ValueError("unbalanced call")


def unq(s):
    return None if s == 'null' else json.loads(s)


def parse_abilities(core):
    """Every ability the mod registers, in registration order: Abilities.java, then Sects.java sig_, then Stories.java."""
    found = []
    files = [("Abilities.java", r'(?<![\w.])add\(', ''), ("Sects.java", r'(?<![\w.])ab\(', 'sig_'),
             ("Stories.java", r'Abilities\.add\(', '')]
    for fname, pat, prefix in files:
        src = open(os.path.join(core, fname), encoding="utf-8").read()
        alias_k, alias_e = {}, {}
        for m in re.finditer(r'\b(\w+)\s*=\s*(?:Abilities\.)?(?:Data\.)?Kind\.(\w+)', src):
            alias_k[m.group(1)] = m.group(2)
        for m in re.finditer(r'\b(\w+)\s*=\s*(?:Data\.)?Element\.(\w+)', src):
            alias_e[m.group(1)] = m.group(2)
        for m in re.finditer(pat, src):
            if fname == "Sects.java" and src[max(0, m.start() - 20):m.start()].find("void") >= 0:
                continue
            a = split_args(call_args(src, m.end() - 1))
            if fname == "Abilities.java":
                if len(a) < 15 or not a[0].startswith('"'):
                    continue
            kind_t = a[3] if fname != "Sects.java" else a[3]
            if fname == "Sects.java":
                # ab(sect, name, han, kind, el, rule, pol, cd, mult, status, stacks, p, text, martial)
                if len(a) < 14 or not a[0].startswith('"'):
                    continue
                martial = a[13] == 'true'
            else:
                martial = a[14] == 'true'
            kt = kind_t.split('.')[-1]
            kind = alias_k.get(kt, kt).lower()
            et = a[4]
            if et == 'null':
                el = None
            else:
                et = et.split('.')[-1]
                el = alias_e.get(et, et).lower()
            p = {}
            ptxt = a[11]
            pm = re.match(r'Fx\.of\((.*)\)$', ptxt, re.S)
            if pm and pm.group(1).strip():
                parts = split_args(pm.group(1))
                for i in range(0, len(parts) - 1, 2):
                    p[json.loads(parts[i])] = float(parts[i + 1])
            found.append({"id": prefix + unq(a[0]), "han": unq(a[2]), "kind": kind, "el": el, "rule": unq(a[5]),
                          "status": unq(a[9]), "p": p, "martial": martial})
    seen, out = set(), []
    for f in found:
        if f["id"] not in seen:
            seen.add(f["id"])
            out.append(f)
    return out


def parse_combos(core):
    src = open(os.path.join(core, "Abilities.java"), encoding="utf-8").read()
    return [{"id": m.group(1), "from": m.group(2).lower(), "to": m.group(3).lower()}
            for m in re.finditer(r'new Combo\("(\w+)",\s*"[^"]*",\s*Phase\.(\w+),\s*Phase\.(\w+)\)', src)]


# ---------------------------------------------------------------- main

def num(v):
    if v is None:
        return None
    return int(v) if float(v) == int(v) else v


def main():
    root = os.path.abspath(sys.argv[1] if len(sys.argv) > 1 else ".")
    res = os.path.join(root, "src/main/resources/assets/myriadthunder")
    tex = os.path.join(res, "textures/fx")
    fxd = os.path.join(res, "fx")
    core = os.path.join(root, "src/main/java/com/myriadthunder/core")
    os.makedirs(tex, exist_ok=True)
    os.makedirs(fxd, exist_ok=True)

    # 1 and 2: strips
    names = sorted(f for f in os.listdir(STRIP_DIR) if f.endswith(".png") and f not in SKIP)
    strips = {}
    for f in names:
        shutil.copyfile(os.path.join(STRIP_DIR, f), os.path.join(tex, f))
        k = f[:-4]
        s = measure(os.path.join(STRIP_DIR, f))
        if k in PXB:
            s["box"] = PXB[k]
        strips[k] = s

    def dump(path, obj):
        with open(path, "w", encoding="utf-8", newline="\n") as fh:
            json.dump(obj, fh, indent=1, sort_keys=True, ensure_ascii=False)
            fh.write("\n")

    dump(os.path.join(fxd, "strips.json"), strips)

    # 3: abilities
    design = json.load(open(DESIGN, encoding="utf-8"))
    dab = {a["id"]: a for a in design["abilities"]}
    dst = {s["id"]: s for s in design["statuses"]}
    mod = parse_abilities(core)
    out = {}
    missing_design, kind_diff, status_diff = [], [], []
    for m in mod:
        i = m["id"]
        d = dab.get(i)
        p = m["p"]
        kind = m["kind"]
        entry = {"inferred": True} if d is None else {}
        if d is None:
            missing_design.append(i)
            if m["martial"] and m["el"] is None:
                pal = "martial"
            elif m["el"]:
                pal = m["el"]
            elif m["rule"] == "taiji":
                pal = "taiji"
            elif m["rule"] == "art":
                pal = "root"
            else:
                pal = "none"
            arch, motif, extra = DEFAULT_ARCH[kind], None, None
            stages = DEFAULT_STAGES[kind]
            dp = {}
            dd = {}
        else:
            pal = d["pal"]
            if d["arch"] == "art" and pal == "none":
                pal = "root"
            arch, motif, extra, stages = d["arch"], d["motif"], d["extra"], d["stages"]
            dp = d["p"] or {}
            dd = d
            if d["kind"] != kind:
                kind_diff.append(i)
            if d["status"] != m["status"]:
                status_diff.append(i)
        def pick(key):
            v = dd.get(key) if dd.get(key) is not None else dp.get(key)
            if v is None:
                v = p.get(key)
            return num(v)
        ramp_key = "none" if pal == "root" else pal
        status = m["status"]
        st_el = dst[status]["el"] if status in dst else None
        rows = {}
        for r in ROWS:
            rows[r] = px_name(pal, r) if r != "status" else (px_name(st_el, "status") if st_el else None)
        if i == "palm" or (d is not None and d["motif"] == "palm" and pal == "none"):
            rows["strike"] = "qi_palm"
        entry.update({
            "kind": kind, "arch": arch, "motif": motif, "extra": extra,
            "han": m["han"] or (d or {}).get("han"), "pal": pal, "status": status, "statusEl": st_el,
            "hits": pick("hits"), "chain": pick("chain"),
            "pierce": bool(dp.get("pierce") or p.get("pierce")),
            "radius": pick("radius"), "range": pick("range"), "dist": pick("dist"),
            "stages": stages, "ladder": list(design["ladders"][ramp_key]), "ramp": list(design["ramps"][ramp_key]),
            "rows": rows,
        })
        if i in PX_BUFF:
            b = PX_BUFF[i]
            bo = {}
            if "body" in b:
                x = list(b["body"]) + [False] * (5 - len(b["body"]))
                bo["body"] = x
            if "ground" in b:
                bo["ground"] = list(b["ground"])
                bo["oval"] = PX_OVAL.get(b["ground"][0], 1)
            if "then" in b:
                bo["then"] = list(b["then"]) + [False] * (5 - len(b["then"]))
            bo["once"] = bool(b.get("once", False))
            entry["buff"] = bo
        else:
            entry["buff"] = None
        if i in PX_MOVE:
            e = PX_MOVE[i]
            mv = {"element": e, "trailY": PX_TRAIL_Y.get(e)}
            for part in ("start", "trail", "end"):
                nm = e + "_move_" + part
                mv[part] = nm if nm in strips else None
            entry["move"] = mv
        else:
            entry["move"] = None
        if i in PX_ULT:
            k = PX_ULT[i]
            u = {"key": k, "grounded": k in PX_ULT_GROUNDED, "decal": "decal_ult_" + k}
            for part in ("gather", "fall", "impact"):
                u[part] = "ult_%s_%s" % (k, part)
            if "ult_%s_alt_fall" % k in strips:
                u["alt"] = {part: "ult_%s_alt_%s" % (k, part) for part in ("gather", "fall", "impact")}
                u["alt"]["decal"] = "decal_ult_%s_alt" % k
            entry["ult"] = u
        else:
            entry["ult"] = None
        out[i] = entry
    design_only = sorted(set(dab) - set(out))
    dump(os.path.join(fxd, "abilities.json"), out)

    # 4: combos
    dcombo = design["combos"]
    han = {e["id"]: e["han"] for e in design["elements"]}
    combos, unmatched = {}, []
    for c in parse_combos(core):
        dc = next((x for x in dcombo if x["from"].lower() == c["from"] and x["to"].lower() == c["to"]), None)
        if dc is None:
            unmatched.append(c["id"])
            continue
        nm = PXFX_COMBO[dc["id"]]
        sn = "combo_" + nm
        combos[c["id"]] = {"strip": sn, "decal": "decal_" + nm, "n": strips[sn]["n"], "from": c["from"], "to": c["to"],
                           "hanFrom": han[c["from"]], "hanTo": han[c["to"]]}
    dump(os.path.join(fxd, "combos.json"), combos)

    # 5: report
    refs = set()

    def walk(v, key=None):
        if isinstance(v, dict):
            for k in sorted(v):
                if k == "rows":
                    refs.update(x for x in v[k].values() if x)
                else:
                    walk(v[k], k)
        elif isinstance(v, list):
            if key in ("body", "ground", "then") and v and isinstance(v[0], str):
                refs.add(v[0])
            for x in v:
                walk(x, key)
        elif isinstance(v, str) and key in ("start", "trail", "end", "gather", "fall", "impact", "decal", "strip"):
            refs.add(v)
    walk(out)
    walk(combos)
    absent = sorted(r for r in refs if r not in strips)
    size = 0
    for f in sorted(os.listdir(tex)):
        size += os.path.getsize(os.path.join(tex, f))
    inferred = sorted(k for k, v in out.items() if v.get("inferred"))
    lines = ["# Effects data report", "",
             "Written by tools/fx/make_fx_data.py (design data is from 2.4.37).", "",
             "- Strips copied: %d" % len(strips),
             "- Mod abilities in abilities.json: %d" % len(out),
             "- Design abilities: %d" % len(dab),
             "- Mod abilities with no design entry (inferred): %d" % len(inferred),
             "- Design abilities not in the mod: %d" % len(design_only),
             "- Combos written: %d of %d in the mod" % (len(combos), len(parse_combos(core))),
             "- Strip names referenced by the JSON: %d" % len(refs),
             "- Referenced strips missing on disk: %d" % len(absent),
             "- Total size of textures/fx: %d bytes (%.2f MiB)" % (size, size / 1048576.0), ""]
    lines.append("## Mod abilities with no design entry")
    lines += ["- " + x for x in inferred] or ["- none"]
    lines += ["", "## Design abilities not in the mod"]
    lines += ["- " + x for x in design_only] or ["- none"]
    lines += ["", "## Missing strips"]
    lines += ["- " + x for x in absent] or ["- none"]
    lines += ["", "## Kind differs from the design"]
    lines += ["- " + x for x in kind_diff] or ["- none"]
    lines += ["", "## Status differs from the design (the mod's status is used)"]
    lines += ["- " + x for x in status_diff] or ["- none"]
    lines += ["", "## Mod combos with no design combo"]
    lines += ["- " + x for x in unmatched] or ["- none"]
    with open(os.path.join(root, "tools/fx/REPORT.md"), "w", encoding="utf-8", newline="\n") as fh:
        fh.write("\n".join(lines) + "\n")
    print("strips %d abilities %d combos %d missing %d" % (len(strips), len(out), len(combos), len(absent)))


if __name__ == "__main__":
    main()
