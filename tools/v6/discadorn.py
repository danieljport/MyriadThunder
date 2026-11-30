"""Disciple adornments (2.5.1.16): beards, brows, hair, finery and marks from the character design engine on the drawn disciples.

  python3 -I -B tools/v6/discadorn.py <art root> <repo root>        (after tools/v6/skins25.py)

For every sect, rank (outer, inner, core) and sex, the four looks <sect>_<disciple|inner|core>_<m|f><"" | _1 | _2 | _3> are drawn
again by 2026-11-29/beards/kit/disciples.py one(): true age and realm from the rank, apparent age by curve D, adorn.pick_unique
(one Seat per sect), robekit.dress (wear, shade, ways of wearing), adorn.draw on the worn skin, the engine's 3D pieces merged into
the skin's own. Each look then has its own extras picture (textures/entity/npc/extra/<name>.png) and npc_extras/<name>.json; the
dress's hiding rules drop the base body or head pieces as skins25 does, but never the engine's pieces (keep: 1) or a beard.
The fallen looks (_fallen) stay as skins25 drew them. Deterministic: disciples.one seeds by sect, rank, sex and draw."""
import sys, os, json, base64


def png(uri, path):
    data = base64.b64decode(uri.split(',', 1)[1])
    with open(path, 'wb') as f: f.write(data)


def main(art, repo):
    import subprocess, tempfile
    from PIL import Image
    kit = os.path.join(art, '2026-11-29/beards/kit')
    A = os.path.join(repo, 'src/main/resources/assets/myriadthunder')
    NPC = os.path.join(A, 'textures/entity/npc')
    with tempfile.TemporaryDirectory() as out:
        subprocess.run([sys.executable, '-I', '-B', 'disciples.py', out, '4'], cwd=kit, check=True, stdout=subprocess.DEVNULL)
        people = json.load(open(os.path.join(out, 'disciples.json'), encoding='utf-8'))['people']
    n = pieces = engine = 0
    for key in sorted(people):
        sect, rank, g, k = key.split('|')
        tier = {'outer': 'disciple', 'inner': 'inner', 'core': 'core'}.get(rank)
        if tier is None: continue                      # the elder and leader rows of the review page: the game draws those otherwise
        r = people[key]
        name = f'{sect}_{tier}_{g}' + ('' if k == '0' else '_' + k)
        png(r['skin'], f'{NPC}/{name}.png'); n += 1
        drop = set()
        if r['hide']['body']: drop |= {'body', 'rarm', 'larm'}
        if r['hide']['head']: drop.add('head')
        cubes = [c for c in r['cubes'] if c.get('keep') or c['part'] not in drop or c.get('name', '').startswith('beard')]
        engine += sum(1 for c in cubes if c.get('keep'))
        for c in cubes: c.pop('keep', None)
        old = json.load(open(f'{A}/npc_extras/{name}.json', encoding='utf-8'))
        if r['extra'] is not None and cubes:
            png(r['extra'], f'{NPC}/extra/{name}.png')
            w, h = Image.open(f'{NPC}/extra/{name}.png').size
            obj = {'tex': name, 'w': w, 'h': h, 'slim': old.get('slim', False), 'cubes': cubes}
            pieces += 1
        else:
            obj = {'tex': old['tex'], 'w': old['w'], 'h': old['h'], 'slim': old.get('slim', False), 'cubes': []}
        with open(f'{A}/npc_extras/{name}.json', 'w', encoding='utf-8', newline='\n') as f:
            json.dump(obj, f, indent=1, ensure_ascii=False)
            f.write('\n')
    print('disciple adornments:', n, 'looks,', pieces, 'with 3D pieces,', engine, 'engine pieces')


if __name__ == '__main__':
    main(sys.argv[1], os.path.abspath(sys.argv[2]))
