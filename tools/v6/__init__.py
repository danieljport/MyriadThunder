"""Version 6 asset generators (Sonnet thread). Called from tools/resources.py; everything here is deterministic.

  generate(root, lang) writes icons, particles, items, blocks, loot tables and tags under root (src/main/resources) and returns lang with the v6 keys added.
  us(lang) derives the US-spelling file from the GB source.
"""
import glob, json, os

from . import items32
from . import aura, body, cloud, dining, jump, marker, sectbuild, sectrecipes, sig, figure, icons, items, lang as langmod, particles, residence, notice, robe, festival, jadeslip, herbheart, invitation, missionboard, journal, materials, formations, infuser, doors, gear, storage
from .ids import *

HERE = os.path.dirname(os.path.abspath(__file__))


def _extend_tag(root, rel, values):
    p = os.path.join(root, 'data/minecraft/tags', rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    cur = {"replace": False, "values": []}
    if os.path.exists(p): cur = json.load(open(p, encoding='utf-8'))
    for v in values:
        if v not in cur['values']: cur['values'].append(v)
    with open(p, 'w', encoding='utf-8') as f: json.dump(cur, f, indent=2)


def ability_ids():
    """Ability ids with their kind and element, from tools/v6/abilities.json (written from the Opus thread's list). Empty until that list exists."""
    p = os.path.join(HERE, 'abilities.json')
    return json.load(open(p, encoding='utf-8')) if os.path.exists(p) else {}


def per_ability_icons(c):
    """textures/gui/ability/<id>.png for every ability id: the base icon of its kind and element, glyph variant chosen by the order among its siblings."""
    from PIL import Image
    table = ability_ids()
    seen, n = {}, 0
    for aid, info in table.items():
        kind, el = info['kind'], info['element']
        if el not in ELEMENTS and el != 'taiji': continue
        key = (kind, el); i = seen.get(key, 0); seen[key] = i + 1
        var = VARIANTS[i % 3]
        src = os.path.join(c.A, 'textures/gui/ability', f'{"taiji_" if el == "taiji" else ""}{kind}{"" if el == "taiji" else "_" + el}_{var}.png')
        if not os.path.exists(src): continue
        c.save(Image.open(src), f'gui/ability/{aid}'); n += 1
    return n


def generate(root, lang):
    c = items.Ctx(root)
    stats = {}
    stats['icons'] = icons.write_all(c.save)
    ids, n = particles.write_all(c.save, c.w)
    stats['particles'] = n
    stats['items'] = items.write_all(c)
    stats['ability_ids'] = per_ability_icons(c)
    stats['body_icons'] = body.write_all(c.save)
    stats['pressure'] = figure.write_all(c.save)
    stats['aura'] = aura.write_all(c.save)
    stats['dining'] = dining.write_all(c)
    stats['marker'] = marker.write_all(c)
    stats['jump'] = jump.write_all(c.save, c.w)
    stats['cloud'] = cloud.write_all(c)
    stats['sig'] = sig.write_all(c.save)
    stats['residence'] = residence.write_all(c)
    stats['notice'] = notice.write_all(c)
    stats["robe"] = robe.write_all(c)
    stats["festival"] = festival.write_all(c)
    stats["jadeslip"] = jadeslip.write_all(c)
    stats["herbheart"] = herbheart.write_all(c)
    stats["invitation"] = invitation.write_all(c)
    stats["missionboard"] = missionboard.write_all(c)
    stats["journal"] = journal.write_all(c)
    stats["materials"] = materials.write_all(c)
    stats["formations"] = formations.write_all(c)
    stats["infuser"] = infuser.write_all(c)
    stats["doors"] = doors.write_all(c)
    stats["gear"] = gear.write_all(c)
    stats["storage"] = storage.write_all(c)
    stats['sectbuild'] = sectbuild.write_all(c)
    stats['sectrecipes'] = sectrecipes.write_all(os.path.join(root, 'data/myriadthunder/recipe'))
    stats['items32'] = items32.install(c)   # last: the 32 px item art, pills by grade, the tier pip (2.5.1.10)
    _extend_tag(root, 'block/mineable/pickaxe.json', ['myriadthunder:body_trial_pillar', 'myriadthunder:treasure_pedestal'] + sectbuild.tag_ids('pickaxe'))
    _extend_tag(root, 'block/mineable/axe.json', sectbuild.tag_ids('axe') + [f'myriadthunder:{k}_door_{st}' for k in ('tall', 'grand') for st in ('dark_oak', 'spruce', 'cherry', 'red_lacquer')])
    _extend_tag(root, 'block/stairs.json', [f'myriadthunder:{s}_{p}_stairs' for s in SECTS for p in ('tile', 'paving')])
    _extend_tag(root, 'block/slabs.json', [f'myriadthunder:{s}_{p}_slab' for s in SECTS for p in ('tile', 'paving')])
    _extend_tag(root, 'block/mineable/axe.json', ['myriadthunder:pressure_dummy', 'myriadthunder:auction_block', 'myriadthunder:dining_table', 'myriadthunder:notice_board'])
    _extend_tag(root, 'block/mineable/pickaxe.json', ['myriadthunder:court_marker', 'myriadthunder:jade_ore', 'myriadthunder:deepslate_jade_ore', 'myriadthunder:cold_iron_ore', 'myriadthunder:deepslate_cold_iron_ore', 'myriadthunder:jade_tiles', 'myriadthunder:jade_pillar', 'myriadthunder:jade_formation_core', 'myriadthunder:barrier_array', 'myriadthunder:attack_array', 'myriadthunder:healing_array', 'myriadthunder:sealing_array', 'myriadthunder:thermal_array', 'myriadthunder:tribulation_array', 'myriadthunder:sacrifice_array', 'myriadthunder:herb_infuser'])
    _extend_tag(root, 'block/needs_iron_tool.json', ['myriadthunder:jade_ore', 'myriadthunder:deepslate_jade_ore', 'myriadthunder:cold_iron_ore', 'myriadthunder:deepslate_cold_iron_ore'])
    _extend_tag(root, 'block/mineable/hoe.json', ['myriadthunder:cotton_bush'])
    out = dict(lang)
    out.update(langmod.build())
    out.update(dining.lang())
    out.update(marker.lang())
    out.update(cloud.lang())
    out.update(sectbuild.lang())
    for p in sorted(glob.glob(os.path.join(HERE, 'lang_extra', '*.json'))):
        out.update(json.load(open(p, encoding='utf-8')))
    langmod.check_dashes(out)
    print('v6 generated:', stats)
    return out


def us(lang): return {k: langmod.to_us(v) for k, v in lang.items()}
