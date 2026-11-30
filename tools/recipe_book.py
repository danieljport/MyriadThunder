"""The recipe book in Markdown, built from the real data: the crafting recipes (data/myriadthunder/recipe/*.json) and the alchemy tables (build/recipes.json from ./gradlew recipedump).
Usage: python3 tools/recipe_book.py <project root> <out.md> [version]"""
import glob, json, os, sys

root, out = sys.argv[1], sys.argv[2]
version = sys.argv[3] if len(sys.argv) > 3 else ''
lang = json.load(open(os.path.join(root, 'src/main/resources/assets/myriadthunder/lang/en_gb.json'), encoding='utf-8'))
alch = json.load(open(os.path.join(root, 'build/recipes.json'), encoding='utf-8'))


def pretty(i):
    ns, _, n = i.partition(':')
    if ns == 'myriadthunder':
        for k in ('item', 'block'):
            if f'{k}.myriadthunder.{n}' in lang: return lang[f'{k}.myriadthunder.{n}']
    return n.replace('_', ' ').title()


def ing(v):
    if isinstance(v, str): return pretty(v[1:] if v.startswith('#') else v) + (' (any)' if v.startswith('#') else '')
    if isinstance(v, list): return ' or '.join(ing(x) for x in v)
    return pretty(v.get('item') or v.get('id') or v.get('tag', '?'))


def crafting():
    rows = []
    for f in sorted(glob.glob(os.path.join(root, 'src/main/resources/data/myriadthunder/recipe/*.json'))):
        r = json.load(open(f, encoding='utf-8')); res = r['result']; rid = res['id'] if isinstance(res, dict) else res
        cnt = res.get('count', 1) if isinstance(res, dict) else 1
        rows.append((os.path.basename(f)[:-5], r, pretty(rid), cnt))
    return rows


def fmt_secs(s):
    s = int(s); return f'{s // 60} min {s % 60} s' if s >= 120 and s % 60 else (f'{s // 60} min' if s >= 120 else f'{s} s')


SECT_IDS = {'thunder','furnace','sword','frost','verdant','ironmountain','bloodmoon','poison','soul','wind','vajra','cauldron','bagua','evergreen','starpalace','taijisword','phoenix','dragon'}
L = []
w = L.append
w('# Myriad Thunder: the recipe book' + (f' (version {version})' if version else ''))
w('')
w('Generated from the mod\'s own data, so it matches the game: the crafting recipes come from `data/myriadthunder/recipe/`, the alchemy tables from `Data.RECIPES` (`./gradlew recipedump`). Rebuild with `python3 tools/recipe_book.py <root> RECIPE_BOOK.md`.')
w('')
w('Contents: 1. Crafting and stonecutting. 2. Alchemy: ingredients by region, grades, brewing, every pill. 3. Other ways to get pills and what is not crafted.')
w('')
w('## 1. Crafting and stonecutting')
w('')
rows = crafting()
groups = [('Stations and mats', ('pill_furnace', 'spirit_forge', 'master_altar', 'herbal_bath', 'reed_mat', 'reed_mat_wheat', 'silk_mat', 'jade_mat', 'formation_core')),
          ('Qi crystals', tuple(r[0] for r in rows if r[0].startswith('qi_crystal'))),
          ('Qi vein stones', tuple(r[0] for r in rows if r[0].startswith('spirit_vein'))),
          ('Spirit iron weapons', tuple(r[0] for r in rows if r[0].startswith('spirit_iron')))]
seen = set()
for title, ids in groups:
    sel = [r for r in rows if r[0] in ids]
    if not sel: continue
    w(f'### {title}'); w('')
    for rid, r, name, cnt in sel:
        seen.add(rid)
        w(f'**{name}**' + (f' x{cnt}' if cnt != 1 else '') + f'  (`{rid}`)'); w('')
        if r['type'].endswith('shaped'):
            w('```'); [w(line) for line in r['pattern']]; w('```')
            w(', '.join(f'`{k}` = {ing(v)}' for k, v in r['key'].items())); w('')
        elif r['type'].endswith('shapeless'):
            w('Shapeless: ' + ', '.join(ing(i) for i in r['ingredients'])); w('')
        else:
            w(f"{r['type']}: " + json.dumps({k: v for k, v in r.items() if k not in ('type', 'result', 'category')}, ensure_ascii=False)); w('')
SB = [r for r in rows if r[1]['type'] == 'minecraft:stonecutting' or any(r[0].endswith(x) for x in ('_tile', '_tile_stairs', '_tile_slab', '_plaster', '_pillar', '_paving', '_paving_stairs', '_paving_slab')) and r[0].split('_')[0] in SECT_IDS]
for r in SB: seen.add(r[0])
if SB:
    w('### Sect building blocks'); w('')
    w('Eighteen sects, eight blocks each, all decorative. The four base blocks are cut at a **stonecutter** (pick the sect in its list), because crafting grids made of vanilla items could not tell sects apart. Stairs and slabs can also be crafted from the sect\'s own roof tiles.'); w('')
    w('| Block | How | Gives |'); w('|---|---|---|')
    for rid, r, name, cnt in SB:
        if r['type'] == 'minecraft:stonecutting':
            res = r['result']; n = res.get('count', 1) if isinstance(res, dict) else 1
            w(f"| {name} | Stonecutter: {ing(r['ingredient'])} | {n} |")
        elif r['type'].endswith('shaped'):
            w(f"| {name} | Crafting: {' / '.join(r['pattern'])} with " + ', '.join(f'`{k}` = {ing(v)}' for k, v in r['key'].items()) + f" | {cnt} |")
    w('')
rest = [r for r in rows if r[0] not in seen]
if rest:
    w('### Other'); w('')
    for rid, r, name, cnt in rest:
        w(f'**{name}** (`{rid}`): ' + (', '.join(f'{k} = {ing(v)}' for k, v in r.get('key', {}).items()) or r['type'])); w('')

w('## 2. Alchemy')
w('')
w('Brewed in the Pill Furnace. A brew takes the ingredients, runs for its brew time (shorter with furnace speed boosts) and succeeds with a chance that starts at the recipe\'s base and rises with your alchemy level; a recipe opens once you have reached its region. Every successful pill has a grade:')
w('')
w('| Grade | Han | Strength |'); w('|---|---|---|')
for g in alch['grades']: w(f"| {g['name']} | {g['han']} | x{g['mult']:g} |")
w('')
w('### Ingredients by region')
w('')
w('Each region (tier) has two herbs, a beast core from its creatures and a master core from its master. A tier-N recipe asks for ingredients of tier N.')
w('')
w('| Tier | Region | Common herb | Rare herb | Beast core | Master core (from) |'); w('|---|---|---|---|---|---|')
for r in alch['regions']: w(f"| {r['tier']} | {r['name']} | {r['herbA']} | {r['herbB']} | {r['core']} | {r['bossCore']} ({r['master']}) |")
w('')
kinds = [('BREAKTHROUGH', 'Breakthrough pills'), ('QI', 'Qi Gathering pills'), ('ENLIGHTENMENT', 'Enlightenment pills'), ('WARD', 'Thunder Ward pills'),
         ('ESSENCE', 'Martial Essence pills'), ('LONGEVITY', 'Longevity pills'), ('HARMONY', 'Yin-Yang Harmony pills'), ('ATTRIBUTE', 'Attribute pills'), ('BLOOD_ESSENCE', 'Blood Essence pills'), ('MARTIAL', 'Martial pills')]
for k, title in kinds:
    rs = [r for r in alch['recipes'] if r['kind'] == k]
    w(f'### {title}'); w('')
    w('| Pill | Tier | Ingredients | Brew time | Base success | Effect |'); w('|---|---|---|---|---|---|')
    for r in rs:
        nm = r['name'] + (f" ({r['attr']})" if r['attr'] else '')
        ins = ', '.join(f"{i['count']} x {i['name']}" for i in r['inputs'])
        w(f"| {nm} | {r['tier']} | {ins} | {fmt_secs(r['seconds'])} | {round(r['base'] * 100)}% | {r['desc']} |")
    w('')
w('Sect help with brewing: Pill Fire (Crimson Furnace Sect: two more furnace slots, and every 5th brew comes out one grade finer). Pill Refinement (Heavenly Cauldron Sect: sneak-use a Pill Furnace and three pills of one kind and grade become one of the next grade; it does not take Blood Essence).')
w('')
w('Success chance in play: base + 3% for each alchemy level above `3 x (tier - 1)`, plus Luck and gear bonuses, kept between 20% and 98%.')
w('')
w('## 3. Other ways to get pills and what is not crafted')
w('')
w('- Blood Essence Pill: brewed from the second region on (only a High or Peak brew holds; a lesser one is lost), and region masters drop one 12% of the time on a win.')
w('- Sect treasures, signature methods and scrolls are earned, not crafted.')
w('')
open(out, 'w', encoding='utf-8').write('\n'.join(L))
print('wrote', out, len(L), 'lines;', len(alch['recipes']), 'alchemy recipes,', len(rows), 'crafting recipes')
