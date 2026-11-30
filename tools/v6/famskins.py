"""Family skins (2.5.1.16): the drawn skin of every person of the family trees, with their 3D pieces, beards and adornments.

  python3 -I -B tools/v6/famskins.py <art root> <repo root>

<art root> is the art-concepts folder. It runs 2026-11-29/beards/kit/family_adorn.py (the beards and adornment engine over the
family kit 2026-11-29/families/kit/family.py, which reads the trees and looks of tools/derive/families-trees through the kit's
own paths) into a temporary folder, then writes under <repo root>/src/main/resources/assets/myriadthunder/:
  textures/entity/npc/fam_<pid with : as _>.png      the person's skin (64x64, wide arms)
  textures/entity/npc/extra/fam_<pid>.png             the picture of their 3D pieces
  npc_extras/fam_<pid>.json                            {"tex", "w", "h", "slim", "cubes"} as tools/v6/skins25.py writes them
Old fam_* files are removed first, so a person dropped from the trees loses their files. Deterministic: the kits seed by pid.
The game gives the skin to a person of the trees outside a sect (world/People.skin); the look composer (NpcLooks) keeps serving
the families that are not of the trees."""
import sys, os, json, glob, subprocess, tempfile, shutil


def main(art, repo):
    A = os.path.join(repo, 'src/main/resources/assets/myriadthunder')
    NPC, EXTRA, JS = os.path.join(A, 'textures/entity/npc'), os.path.join(A, 'textures/entity/npc/extra'), os.path.join(A, 'npc_extras')
    kit = os.path.join(art, '2026-11-29/beards/kit')
    with tempfile.TemporaryDirectory() as out:
        subprocess.run([sys.executable, '-I', '-B', 'family_adorn.py', out], cwd=kit, check=True, stdout=subprocess.DEVNULL)
        man = json.load(open(os.path.join(out, 'manifest.json'), encoding='utf-8'))
        for d in (NPC, EXTRA, JS):
            for f in glob.glob(os.path.join(d, 'fam_*')): os.remove(f)
        n = pieces = 0
        for pid, e in sorted(man.items()):
            name = 'fam_' + e['file']
            shutil.copyfile(os.path.join(out, 'skins', e['file'] + '.png'), os.path.join(NPC, name + '.png'))
            n += 1
            j = os.path.join(out, 'extras', e['file'] + '_extra.json')
            if not os.path.exists(j): continue
            o = json.load(open(j, encoding='utf-8'))
            if not o.get('cubes'): continue
            shutil.copyfile(os.path.join(out, 'extras', e['file'] + '_extra.png'), os.path.join(EXTRA, name + '.png'))
            o = {'tex': name, 'w': o.get('w', 64), 'h': o.get('h', 64), 'slim': False, 'cubes': o['cubes']}
            with open(os.path.join(JS, name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
                json.dump(o, f, indent=1, ensure_ascii=False)
                f.write('\n')
            pieces += 1
    print('family skins:', n, 'skins,', pieces, 'with 3D pieces')


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
