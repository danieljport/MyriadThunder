"""Writes tools/derive/ASSETS.md: one row per asset, `id | reference | size | status`, grouped by release. Edit the status here and rerun.

  python3 tools/derive/assets_log.py            (from the repository root)
Statuses: todo, placeholder (registered and drawn, real art due), done (reviewed at 1x and 4x)."""
import os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from v6.ids import *

rows = {}  # release -> list of (id, reference, size, status)
def add(rel, i, ref, size, status): rows.setdefault(rel, []).append((i, ref, size, status))

# ---- 2.1.0 (waves 0 and 1)
for el in ELEMENTS:
    for k in KINDS:
        add('2.1.0', f'gui/ability/{k}_{el}_a, _b, _c (and {k}_{el})', f'fx_{el}_strike, fx_{el}_aura, fx_{el}_impact (palette only)', '32', 'done')
for n, a, b in COMBOS: add('2.1.0', f'gui/ability/combo_{n}', f'fx_combo_{n}', '32', 'done')
for k in KINDS: add('2.1.0', f'gui/ability/taiji_{k}_a, _b, _c (and taiji_{k})', 'fx_taiji, icon_taiji', '32', 'done')
add('2.1.0', 'gui/ability/<ability id> (one per id with an element, 61 in 2.1.0; neutral ids use the kind icon)', 'base icon of the id kind and element', '32', 'done')
for s in list(STATUSES) + ['yin_extreme', 'yang_extreme', 'qi_deviation']:
    ref = {'yin_extreme': 'fx_yin_extreme', 'yang_extreme': 'fx_yang_extreme', 'qi_deviation': 'fx_qi_deviation'}.get(s, f'fx_{STATUS_EL.get(s, "wood")}_status')
    add('2.1.0', f'gui/status/{s}, gui/status32/{s}', ref, '16 and 32', 'done')
for g in range(5): add('2.1.0', f'gui/grade/{g} (pip)', 'item_grade_* (colour ladder)', '8', 'done')
for el in ELEMENTS:
    add('2.1.0', f'particle fx_{el}_aura', f'fx_{el}_aura', '8, 4 frames', 'done')
    add('2.1.0', f'particle fx_{el}_impact', f'fx_{el}_impact', '16, 5 frames', 'done')
for n, a, b in COMBOS: add('2.1.0', f'particle fx_combo_{n}', f'fx_combo_{n}', '16, 6 frames', 'done')
add('2.1.0', 'particle fx_taiji', 'fx_taiji', '16, 8 frames', 'done')
add('2.1.0', 'particle fx_qi_deviation', 'fx_qi_deviation', '16, 4 frames', 'done')
add('2.1.0', 'particle fx_sea_swirl', 'sea_01 to sea_06, sheet S84', '16, 6 frames', 'placeholder')
add('2.1.0', 'particle fx_soul_halo', 'msoul_01 to msoul_06', '16, 4 frames', 'placeholder')
for i, g in enumerate(GRADES):
    add('2.1.0', f'item/ability_scroll_{i} ({g})', f'item_scroll_{g}', '16', 'done')
    add('2.1.0', f'item/method_scroll_{i} ({g})', f'item_scroll_{g}', '16', 'done')
for i, r in enumerate(RARITIES): add('2.1.0', f'item/sect_talisman_{i} ({r})', f'item_talisman_{r}', '16', 'done')
add('2.1.0', 'item/method_fragment', 'item_fragment', '16', 'done')
for n, r in (('blood_essence_pill', 'item_pill_blood'), ('bloodline_awakening_pill', 'item_pill_bloodline'), ('body_tempering_pill', 'item_pill_temper')):
    add('2.1.0', f'item/{n}', r, '16 (uses pill_body, tinted)', 'placeholder')
for s in SECTS: add('2.1.0', f'item/sect_treasure_{s}', f'treasure_{ART_KEY[s]}', '32', 'placeholder')
for s in SECTS: add('2.1.0', f'block/sect_banner_{s}', f'seal_{ART_KEY[s]}', '16 x 32', 'placeholder')
for b, r in (('pressure_dummy', 'icon_strength'), ('body_trial_pillar', 'bg_sect_fist'), ('treasure_pedestal', 'treasure_*'), ('auction_block', 'bg_auction')):
    add('2.1.0', f'block/{b}', r, '16', 'placeholder')
add('2.1.0', 'data chests: jade_slip_den, sealed_cave_abode, inheritance_trial, dying_elder', 'contents section 11', 'data', 'done')

# ---- 2.2.0
from v6.body import PHYS_REF
for p in PHYSIQUES: add('2.2.0', f'gui/physique/{p} (16) and gui/physique32/{p} (32)', PHYS_REF[p], '16, 32', 'done')
add('2.2.0', 'gui/physique/unknown (16) and gui/physique32/unknown (32), the dormant body', 'none (grey roundel with a question mark)', '16, 32', 'done')
for el in ELEMENTS: add('2.2.0', f'entity/aura/{el} (translucent overlay, alpha 30 to 90)', f'fx_{el}_aura (hue only)', '64', 'done')
for r in ('common', 'uncommon', 'rare', 'legendary'): add('2.2.0', f'entity/aura/rarity_{r}', 'physique rarity colour', '64', 'done')
add('2.2.0', 'gui/points/body (parchment figure, 36 vital points)', 'figure sheets (style only)', '128 x 256', 'done')
for i, n in enumerate(['feet', 'legs', 'hips', 'hands', 'arms', 'shoulders', 'abdomen', 'back', 'chest', 'throat', 'face', 'crown'], 1):
    add('2.2.0', f'gui/points/pp_region_{i:02d} ({n}), white on transparent', 'figure sheets (style only)', '128 x 256', 'done')
for i in range(1, 7): add('2.2.0', f'gui/sea/sea_0{i} and gui/msoul/msoul_0{i}', f'sea_0{i}, msoul_0{i}', '32', 'done')
for i in ('sword', 'blade', 'fist', 'palm', 'spear', 'body', 'taiji'): add('2.2.0', f'gui/intent/{i}', 'icon_taiji and the intent hues (drawn glyphs)', '32', 'done')
add('2.2.0', 'item/martial_pill_mark_1 to 14 (picked by martial_realm) and harmony_pill_mark', 'item_pill_mart4 to mart14, limitless, harmony (hue only)', '16', 'done')
add('2.2.0', 'gui/core/* (six golden cores, optional in the brief)', 'core_*', '32', 'not needed in 2.2.0: no screen reads core icons')
# ---- 2.2.1 (sect uniforms and dining tables, patch against 2.2.0)
for s in SECTS + ['tigercrane']:
    add('2.2.1', f'entity/npc/{s}_<disciple|inner|core|elder|leader>_<m|f> (10 skins)', f'disciple_{ART_KEY.get(s, "fist")} (palette hue only; cut drawn in code)', '64', 'done')
add('2.2.1', 'block/dining_table (hall 0 to 3): models, 8 table textures, 6 ware textures, blockstate, item definition, loot table', 'bg_courtyard (mood only)', '16', 'placeholder')
# ---- 2.3.0
_J = {'challenge button icon': 'gui/jump/challenge (16), gui/jump32/challenge (32), art done, Opus wires it',
      'honest-odds bar': 'gui/jump/odds_bar (128 x 8), art done, Opus wires it',
      'heaven-defying banner': 'gui/jump/heaven_banner (128 x 32), art done, Opus wires it',
      'chronicle icon': 'gui/jump/chronicle (16), gui/jump32/chronicle (32), art done, Opus wires it',
      'realm pressure haze': 'gui/jump/pressure_haze (128 x 128, alpha 0 to 60), art done, Opus wires it',
      'blood essence aura': 'entity/aura/blood_essence (64 x 64), art done, Opus wires it',
      'talisman burst particle': 'particle/fx_talisman_burst_0..3 and particles/fx_talisman_burst.json, art done, Opus wires it'}
for i, note in _J.items(): add('2.3.0', i, note, '16 to 128', 'placeholder')
# ---- 2.4.1 (cloud block, sect layouts, the Wandering Wind's camp)
add('2.4.1', 'block/cloud_block: texture, model, blockstate, item definition, loot table, lang', 'sky and cloud cuts (mood only)', '16', 'done')
add('2.4.1', 'world/NomadCamp: the Wandering Wind great camp (felt hall, yurts, fire plaza, horse pens, wind mast)', 'none (blocks only)', 'world', 'placeholder')
for s in SECTS:
    add('2.4.1', f'sect layout {s}: palette, roofs, plaza emblem, landmark, crown (world/SectLayouts)', f'bg_sect_{ART_KEY.get(s, s)}', 'world', 'placeholder')
# ---- 2.4.2 (signature methods and treasures)
for s in SECTS: add('2.4.2', f'gui/ability/sig_{s} (32 px signature ability icon)', f'sect colour tile, gold rim, glyph drawn in code', '32', 'done')
# ---- 2.4.3 (building and banner texture overhaul)
for s in SECTS:
    add('2.4.3', f'block/{s}_tile, _tile_stairs, _tile_slab, _plaster, _pillar, _paving (sect building blocks, 16 px)', f'bg_sect_{ART_KEY.get(s, s)} (colour only)', '16', 'done')
    add('2.4.3', f'block/sect_banner_{s} (32 x 64 hanging banner with the sect seal, replaces the 16 x 32 one)', f'bg_sect_{ART_KEY.get(s, s)}', '32 x 64', 'done')
# ---- 2.4.4 (NPC skin variance within a sect)
for s in SECTS: add('2.4.4', f'textures/entity/npc/{s}_<disciple|inner|core|elder>_<m|f>_1..3 (3 more looks per rank and sex; leaders keep one)', 'skin tone, hair and robe shade vary', '64', 'done')
# ---- 2.4.5 (rival disciples)
for s in SECTS: add('2.4.5', f'textures/entity/npc/{s}_rival_<m|f> (rival disciple: the disciple coat, darker, crimson accent)', 'disciple skin of the sect', '64', 'done')
add('2.4.4', 'data/recipe: 144 recipes for the sect building blocks (tools/v6/sectrecipes.py: stonecutter for tile, plaster, pillar, paving; crafted or cut stairs and slabs)', 'none (data only)', '-', 'done')
# ---- 2.4.8
add('2.4.8', 'block/<sect>_paving_stairs and _paving_slab reuse the paving texture (clean stairs for gates and the main way)', 'bg_sect_* (none new)', '16', 'placeholder')
add('2.4.8', 'block/court_marker_0 to 3 (stele with the court crest and ribbons, one model per court) and item/court_marker', 'seal_*, bg_court_marker', '16 x 16, 28 tall model', 'placeholder')
add('2.4.8', 'block/sect_banner_<sect>_0 to 3 (banner with the court trim in grey, blue, gold, red and a pennant of 16, 22, 27, 32 sixteenths)', 'seal_*', '16 x 32', 'placeholder')
add('2.4.9', 'farm, market, bazaar, training field and arena teaching area (world/SectYards.java): vanilla blocks and the sect palette only, no new textures', 'none', '-', 'done')
add('2.4.10', 'item/residence_base_0 to 2 (wooden tag, jade tablet, gold-bound jade seal) and item/residence_needle_0 to 15 (16 needle frames), models residence_token_<rank>_<frame>, items/residence_token.json (tools/v6/residence.py)', 'none', '16 x 16', 'placeholder')
add('2.4.10', 'block/notice_board_front, _post, _back, model, blockstate, item and loot table (tools/v6/notice.py)', 'none', '16 x 16', 'placeholder')
add('2.4.10', 'token hall, sect office and Hall of Sects (world/SectPieces.java, SectYards.java): vanilla blocks and the sect palette only, no new textures', 'none', '-', 'done')
add('2.4.11', 'item/robe_<sect>_<rank> (19 sects x outer, inner, core: a folded robe, 16 x 16), entity/equipment/humanoid/robe_<sect>_<rank> (the worn layer, 64 x 32), models, equipment json and items/robe.json (tools/v6/robe.py)', 'none', '16 x 16 and 64 x 32', 'placeholder')
# ---- 2.4.0
for s in SECTS + ['tigercrane']: add('2.4.0', f'palette and blocks: {s}', f'bg_sect_{ART_KEY.get(s, "fist")}', '16', 'todo')
for s in SECTS: add('2.4.0', f'skins {s}: rival, examiner x m, f (disciple, inner, core, elder, leader are done in 2.2.1)', f'disciple_{ART_KEY[s]}', '64', 'todo')
for s in SECTS: add('2.4.0', f'plan {s}: world/plans/*Plan.java', f'bg_sect_{ART_KEY[s]}', 'structure', 'todo')
for s in SECTS: add('2.4.0', f'item/sect_treasure_{s} and block/sect_banner_{s} final art', f'treasure_{ART_KEY[s]}, seal_{ART_KEY[s]}', '32, 16 x 32', 'todo (banner done in 2.4.3)')
# ---- 2.4.25 (Formations I, Sonnet's s-2.4.25a)
for t in ('barrier', 'attack', 'healing', 'sealing'):
    add('2.4.25', f'block/{t}_array (plinth and glyph disc)', 'jade disc on a stone plinth', '16', 'done')
    add('2.4.25', f'item/{t}_talisman', 'yellow paper talisman with a coloured seal', '16', 'done')
add('2.4.25', 'item/formation_token', 'jade token with a cyan cord', '16', 'done')
# ---- 2.4.26 (the great bath, Sonnet's s-2.4.26a)
add('2.4.26', 'block/herb_infuser', 'bronze herb censer on a stone foot', '16', 'done')
# ---- 2.4.28 (large doors, Sonnet's s-2.4.28a: one leaf picture per door, sliced per part by tools/v6/doors.py)
for st in ('dark_oak', 'spruce', 'cherry', 'red_lacquer'):
    add('2.4.28', f'block/tall_door_{st}', 'sect hall door, one leaf 1 x 3', '16x48', 'done')
    add('2.4.28', f'block/grand_door_{st}', 'sect hall door, one leaf 2 x 4', '32x64', 'done')
for st in ('red_lacquer', 'bronze', 'stone'):
    add('2.4.28', f'block/colossal_gate_{st}', 'great gate leaf 5 x 7', '80x112', 'done')
# ---- 2.5.1.6 (the family estates)
add('2.5.1.6', 'entity/npc/<sect>_family_head_m, _f and <sect>_family_kin_m, _f (each kin skin with variants _1 to _3) for all 19 sects, 190 skins: the sect outer robe (kin) or inner robe (head) with no emblem (tools/resources.py)', 'the sect robe skins of 2.4.11', '64', 'done')
add('2.5.1.6', '38 family estates (world/Estate*.java): vanilla blocks and the friend sect palette only, no new textures', 'none', '-', 'done')
# ---- 2.5.1.7 (households from the family trees: looks, the Charter Courts, the Inner Court)
add('2.5.1.7', 'entity/npc_parts/<key>_<n>.png (97 part masks: one per entry of the trees\' look vocabulary, with _slim twins for the arm masks) and npc_parts/looks.json (palettes, tints, heights), drawn by tools/v6/looks.py; the client lays them over the family robe skins at run time (client/creature/NpcLooks)', 'tools/derive/family_looks.py vocabulary; the robe skins of 2.5.1.6', '64', 'done at 1x (preview sheet), 4x review due')
add('2.5.1.7', 'The Charter Courts and the Inner Court (world/TownWards.java, style 5 and the palace wing): vanilla blocks and the Pillars\' family palettes, no new textures', 'none', '-', 'done')
# ---- 2.5.1.9 (the drawn sect robes and skins, 2.5.0 item 7)
add('2.5.1.9', 'entity/npc/<sect>_<disciple|inner|core>_<m|f>[_1.._3] (456, redrawn) and _fallen (114) for all 19 sects: the drawn Section B skins dressed by robekit (shade, wear, ways of wearing), tools/v6/skins25.py', 'art-concepts/2026-11-25/B/hand, art-concepts/2026-11-29/robes', '64', 'done')
add('2.5.1.9', 'entity/npc/<sect>_<leader|second|elder_1|elder_2>_drawn (76): the Group A leaders and elders', 'art-concepts/2026-11-23/skins', '64', 'done')
add('2.5.1.9', 'entity/npc/extra/*.png (188) and npc_extras/<skin>.json (644): the 3D pieces (hair, crowns, hats, beards, scabbards) drawn by client/creature/NpcExtras', 'the art kits of Sections A and B', '64x64 and 64x128', 'done')
add('2.5.1.9', 'worn robes (57 + Eight Trigrams yin and yang 6) and their item icons (63, textures/item)', 'the drawn disciple skins', '64 and 32', 'done')
# ---- 2.5.1.10 to 2.5.1.12 (32 px items, the effects framework, attack graphics)
add('2.5.1.10', 'item/* at 32 px (214 pictures; 191 from tools/art/items32/, installed by tools/v6/items32.py), tier_pip and grade_pip, graded pill pictures <pill>_<grade>', 'art-concepts sections M, pill_grades_32, pills_32, doors_32; 49 drawn in house (tools/art/draw_missing32.py)', '32', 'done')
add('2.5.1.12', 'fx strips (266 PNGs) and fx/strips.json, abilities.json, combos.json for the 110 techniques (tools/fx/make_fx_data.py)', 'the pixel art strips (preview v11, v12)', 'mixed', 'done')
# ---- 2.5.1.13 to 2.5.1.15 (aura, attack movement, pill effects)
add('2.5.1.13', 'aura strips (26, Sonnet) and skin films (4) in textures/fx', 'the aura design v10 (preview)', 'mixed', 'done')
add('2.5.1.14', 'motion/poses.json (40 poses for the 110 techniques, melee and item use)', 'work-2.5.1.14-15/POSE-SPEC.md', '-', 'done')
add('2.5.1.15', 'pill strips pill_low, pill_mid, pill_high, pill_peak, pill_tempering (tools/v6/pillfx.py)', 'art-concepts/2026-11-24/game/fx', 'mixed', 'done')
# ---- 2.5.0, 3.0.0
for i in ('encounter marker (3 tiers)', 'encounter sites (4)', 'market stall set', 'auction block final', 'sect war camp props'): add('2.5.0', i, 'bg_*, map_encounter', 'mixed', 'todo')
for i in ('texture pass 2 at 4x', 'SETUP.md v6 sections', 'screenshot list', 'release notes with proposals'): add('3.0.0', i, '-', '-', 'todo')

out = ['# Asset log', '', 'Rows are `id | reference | size | status`. Status: `todo`, `placeholder` (registered and drawn, real art due), `done` (reviewed at 1x and 4x). Generated by `tools/derive/assets_log.py`.', '']
for rel in sorted(rows):
    out += [f'## {rel}', '', '| id | reference | size | status |', '| --- | --- | --- | --- |']
    out += [f'| {a} | {b} | {c} | {d} |' for a, b, c, d in rows[rel]]
    out.append('')
here = os.path.dirname(os.path.abspath(__file__))
open(os.path.join(here, 'ASSETS.md'), 'w', encoding='utf-8').write('\n'.join(out))
print('rows:', {k: len(v) for k, v in rows.items()})
