"""Drawn disciple and sect skins (2.5.1.9): replaces the script-made uniforms of outer, inner and core disciples, and adds the drawn leaders and elders.

  python3 -I -B tools/v6/skins25.py <art root> <repo root>

<art root> is the art-concepts folder (it holds 2026-11-29/robes and 2026-11-23/hand and skins). Writes under <repo root>/src/main/resources/assets/myriadthunder/:
  textures/entity/npc/<sect>_<disciple|inner|core>_<m|f><"" | _1 | _2 | _3>.png   made with robekit.dress(): wear, shade and ways of wearing, seeded by crc32 of the name,
                                                                                    never a fallen roll (fallen=False)
  textures/entity/npc/<sect>_<disciple|inner|core>_<m|f>_fallen.png                the same skin dressed as a fallen disciple (fallen=True, role reject)
  textures/entity/npc/extra/<sect>_<disciple|inner|core>_<m|f>.png                 the shared 3D-piece picture of the source skin
  npc_extras/<texture name>.json                                                    {"tex", "w", "h", "slim", "cubes"}; body and arm cubes left out when the dress hides body
                                                                                    pieces, head cubes when it hides head pieces
  textures/entity/npc/<sect>_<leader|second|elder_1|elder_2>_drawn.png (+ extra/ and npc_extras/ for those with 3D pieces)
  npc_catalogue.json                                                                 the drawn leaders and elders per sect
Eight Trigrams: genders/bagua_* (yang men, yin women, byte-identical to robes/bagua/). Deterministic: no clock, no unseeded randomness, sorted output."""
import sys, os, json, re, zlib, shutil
from PIL import Image

RANK_OF = {'outer': 'disciple', 'inner': 'inner', 'core': 'core'}
VARS = ['', '_1', '_2', '_3']
SLOTS = ['leader', 'second', 'elder_1', 'elder_2']
TITLE_FALLBACK = {('taijisword', 'leader'): 'Master of the Taiji Sword Palace', ('taijisword', 'second'): 'Grand Elder of the Taiji Sword Palace'}


def is_slim(im):
    """3-pixel arms leave the last column of the front face of each arm empty (base layer; right arm front x 44..47 at y 20..31, left arm front x 36..39 at y 52..63)."""
    px = im.convert('RGBA').load()
    right = any(px[47, y][3] for y in range(20, 32))
    left = any(px[39, y][3] for y in range(52, 64))
    return not (right or left)


def female_of(entry):
    if (entry['sect'], entry['slot']) in TITLE_FALLBACK:      # their manifest text is only 'the man.' / 'the woman.'
        return 'woman' in entry['title']
    t = ' '.join((entry['office'], entry['desc'], entry['title'])).lower()
    f = bool(re.search(r'\b(woman|nun|she|her|mistress|matriarch|lady)\b', t))
    m = bool(re.search(r'\b(man|monk|he|his|lord)\b', t))
    assert f != m, entry
    return f


def w_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, indent=1, ensure_ascii=False)
        f.write('\n')


def copy(src, dst):
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    with open(src, 'rb') as a, open(dst, 'wb') as b: b.write(a.read())


def main(art, repo):
    sys.path.insert(0, os.path.join(art, '2026-11-29/robes/tools'))
    import robekit
    G = os.path.join(art, '2026-11-29/robes/genders')
    H = os.path.join(art, '2026-11-23/hand')
    A = os.path.join(repo, 'src/main/resources/assets/myriadthunder')
    NPC = os.path.join(A, 'textures/entity/npc')
    stats = {'textures': 0, 'fallen': 0, 'shared': 0, 'json': 0, 'wear': {0: 0, 1: 0, 2: 0, 3: 0}, 'slim': 0, 'wide': 0, 'empty_cubes': 0}

    for sect in robekit.SECTS:
        for rank, rname in RANK_OF.items():
            for g in ('m', 'f'):
                src = f'{sect}_{rank}_{g}'
                skin = Image.open(f'{G}/{src}.png').convert('RGBA')
                extra = json.load(open(f'{G}/{src}_extra.json'))
                slim = is_slim(skin)
                stats['slim' if slim else 'wide'] += 1
                base = f'{sect}_{rname}_{g}'
                copy(f'{G}/{src}_extra.png', f'{NPC}/extra/{base}.png'); stats['shared'] += 1
                for v in VARS + ['_fallen']:
                    name = base + v
                    fallen = v == '_fallen'
                    out, info = robekit.dress(skin, rank, zlib.crc32(name.encode()), fallen=fallen)
                    assert info['role'] == ('reject' if fallen else rank), (name, info)
                    out.save(f'{NPC}/{name}.png')
                    stats['fallen' if fallen else 'textures'] += 1
                    if not fallen: stats['wear'][info['wear']] += 1
                    drop = set()
                    if info['hide_body_pieces']: drop |= {'body', 'rarm', 'larm'}
                    if info['hide_head_pieces']: drop.add('head')
                    cubes = [c for c in extra['cubes'] if c['part'] not in drop]
                    if extra['cubes'] and not cubes: stats['empty_cubes'] += 1
                    w_json(f'{A}/npc_extras/{name}.json', {'tex': base, 'w': extra['w'], 'h': extra['h'], 'slim': slim, 'cubes': cubes}); stats['json'] += 1

    manifest = json.load(open(f'{art}/2026-11-23/skins/manifest.json'))
    cat = {}
    drawn = 0
    for sect in robekit.SECTS:
        rows = []
        for slot in SLOTS:
            key = f'{sect}_{slot}'
            e = manifest[key]; assert not e['alt'] and e['sect'] == sect and e['slot'] == slot
            name = key + '_drawn'
            copy(f'{H}/skins/{key}.png', f'{NPC}/{name}.png'); drawn += 1
            ej = f'{H}/extras/{key}_extra.json'
            if os.path.exists(ej):
                x = json.load(open(ej))
                copy(f'{H}/extras/{key}_extra.png', f'{NPC}/extra/{name}.png')
                w_json(f'{A}/npc_extras/{name}.json', {'tex': name, 'w': x['w'], 'h': x['h'], 'slim': False, 'cubes': x['cubes']}); stats['json'] += 1
            title = TITLE_FALLBACK.get((sect, slot), e['title'])
            rows.append({'skin': name, 'slot': 'elder' if slot.startswith('elder') else slot, 'female': female_of(e), 'title': title})
        cat[sect] = rows
    w_json(f'{A}/npc_catalogue.json', cat)
    print(json.dumps({'disciple_textures': stats['textures'], 'fallen_textures': stats['fallen'], 'shared_extras': stats['shared'], 'extras_json_total': stats['json'],
                      'drawn_leader_elder_skins': drawn, 'wear': stats['wear'], 'slim_sources': stats['slim'], 'wide_sources': stats['wide'], 'empty_after_hide': stats['empty_cubes']}, sort_keys=True))


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
