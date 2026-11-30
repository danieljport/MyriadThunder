"""Checks of the 32 px item art (2.5.1.10). Run from the repository root:

  python3 tools/items32_check.py lint             every item definition resolves to models and textures that exist, every
                                                  item texture is 32 px (exceptions below), no retired layer is used, every
                                                  item has a lang key, and the installed art equals tools/art/items32
  python3 tools/items32_check.py hash             runs the full generator twice into a scratch copy of src/main/resources:
                                                  once with the art install held back, to prove no generator writes a 32 px
                                                  file, and once normally, to prove the result is the art byte for byte
  python3 tools/items32_check.py sheets <out>     contact sheets for review, one per tier and kind
Exit status 1 on any failure. The client tour (MT_TEST=items32) checks the same against the live item registry.
"""
import hashlib, json, os, shutil, subprocess, sys, tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.dirname(HERE)
RES = os.path.join(REPO, 'src/main/resources')
sys.path.insert(0, HERE)
from v6 import items32  # noqa: E402

# item textures that stay below 32 px, with the reason (the plan: "document the exceptions")
EXCEPTIONS = {
    'robe_': 'sect robe icons: drawn and shipped by 2.5.1.9 (art-concepts/2026-11-29/robes/icons32); 16 px until that base',
}
LARGER = ('_in_hand',)   # held models may be larger than 32 (spears are 32 already; listed so a 64 px one is not an error)


def exception(name):
    return next((why for p, why in EXCEPTIONS.items() if name.startswith(p)), None)


def png_size(p):
    with open(p, 'rb') as f:
        h = f.read(24)
    return int.from_bytes(h[16:20], 'big'), int.from_bytes(h[20:24], 'big')


def models_of(node, out):
    """Every model id named in an item definition tree."""
    if isinstance(node, dict):
        if node.get('type') in ('minecraft:model', 'model') and 'model' in node:
            out.add(node['model'])
        for v in node.values():
            models_of(v, out)
    elif isinstance(node, list):
        for v in node:
            models_of(v, out)
    return out


def lint(res=RES):
    A = os.path.join(res, 'assets/myriadthunder')
    bad = []
    lang = {}
    for f in ('en_us.json', 'en_gb.json'):
        p = os.path.join(A, 'lang', f)
        if os.path.exists(p):
            lang.update(json.load(open(p, encoding='utf-8')))
    item_tex = set()

    def textures_of(model_id, seen):
        ns, path = model_id.split(':', 1) if ':' in model_id else ('minecraft', model_id)
        if ns != 'myriadthunder' or model_id in seen:
            return
        seen.add(model_id)
        p = os.path.join(A, 'models', path + '.json')
        if not os.path.exists(p):
            bad.append(f'missing model {model_id}')
            return
        m = json.load(open(p, encoding='utf-8'))
        for k, t in (m.get('textures') or {}).items():
            if t.startswith('#'):
                continue
            tns, tpath = t.split(':', 1) if ':' in t else ('minecraft', t)
            if tns != 'myriadthunder':
                continue
            tp = os.path.join(A, 'textures', tpath + '.png')
            if not os.path.exists(tp):
                bad.append(f'{model_id}: missing texture {t}')
            elif tpath.startswith('item/'):
                item_tex.add(tpath[5:])
            if tpath[5:] in items32.RETIRED:
                bad.append(f'{model_id}: uses retired layer {t}')
        if 'parent' in m:
            textures_of(m['parent'], seen)

    defs = sorted(f[:-5] for f in os.listdir(os.path.join(A, 'items')) if f.endswith('.json'))
    for n in defs:
        d = json.load(open(os.path.join(A, 'items', n + '.json'), encoding='utf-8'))
        ms = models_of(d.get('model'), set())
        if not ms:
            bad.append(f'items/{n}.json names no model')
        for m in ms:
            textures_of(m, set())
        if f'item.myriadthunder.{n}' not in lang and f'block.myriadthunder.{n}' not in lang:
            bad.append(f'no lang key for {n}')
    small = []
    tex = os.path.join(A, 'textures/item')
    for f in sorted(os.listdir(tex)):
        if not f.endswith('.png'):
            continue
        n = f[:-4]
        w, h = png_size(os.path.join(tex, f))
        if (w, h) != (32, 32) and not (n.endswith(LARGER) and w == h and w >= 32):
            if exception(n):
                small.append(n)
            else:
                bad.append(f'textures/item/{n}.png is {w}x{h}')
        if n in items32.RETIRED:
            bad.append(f'retired layer still present: textures/item/{n}.png')
    for n in sorted(items32.names()):
        a = open(os.path.join(items32.ART, n + '.png'), 'rb').read()
        p = os.path.join(tex, n + '.png')
        if not os.path.exists(p) or open(p, 'rb').read() != a:
            bad.append(f'textures/item/{n}.png differs from tools/art/items32/{n}.png')
    unused = sorted(items32.names() - item_tex)
    print(f'lint: {len(defs)} item definitions, {len(item_tex)} item textures used, {len(items32.names())} art files,'
          f' {len(small)} documented exceptions ({", ".join(sorted({exception(n) and n.split("_")[0] for n in small}))}),'
          f' {len(unused)} art files no model uses: {unused}')
    return bad


def digest(d):
    out = {}
    for f in sorted(os.listdir(d)):
        if f.endswith('.png'):
            out[f] = hashlib.sha256(open(os.path.join(d, f), 'rb').read()).hexdigest()
    return out


def run_generator(res, hold_install):
    env = dict(os.environ)
    if hold_install:
        env['MT_ITEMS32_HOLD'] = '1'
    else:
        env.pop('MT_ITEMS32_HOLD', None)
    r = subprocess.run([sys.executable, '-B', os.path.join(HERE, 'resources.py'), res], env=env, capture_output=True, text=True)
    if r.returncode:
        print(r.stdout[-2000:], r.stderr[-4000:])
        raise SystemExit('generator failed')


def hash_test():
    bad = []
    tmp = tempfile.mkdtemp(prefix='items32_')
    res = os.path.join(tmp, 'resources')
    shutil.copytree(RES, res)
    tex = os.path.join(res, 'assets/myriadthunder/textures/item')
    covered = {n + '.png' for n in items32.names()}
    before = {k: v for k, v in digest(tex).items() if k in covered}
    run_generator(res, hold_install=True)
    after = {k: v for k, v in digest(tex).items() if k in covered}
    changed = sorted(k for k in before if after.get(k) != before[k])
    bad += [f'a generator wrote {k}' for k in changed]
    run_generator(res, hold_install=False)
    art = {n + '.png': hashlib.sha256(open(os.path.join(items32.ART, n + '.png'), 'rb').read()).hexdigest() for n in items32.names()}
    final = digest(tex)
    bad += [f'{k} is not the art after a full run' for k in art if final.get(k) != art[k]]
    # the full run must also leave the committed tree as it is (nothing left to regenerate)
    diff = subprocess.run(['diff', '-rq', RES, res], capture_output=True, text=True).stdout.strip()
    if diff:
        bad.append('a full generator run changes the committed resources:\n' + diff[:3000])
    print(f'hash: {len(before)} 32 px files hashed before and after a full run with the install held back; {len(changed)} changed;'
          f' {len(art)} equal the art after a normal run')
    shutil.rmtree(tmp, ignore_errors=True)
    return bad


# ------------------------------------------------------------------ contact sheets
GRADE_COL = [0x9aa0b8, 0x7fd8b0, 0x6cb8ff, 0xf2c76b]


def region_colours():
    """Data.REGIONS colours, read from the Java so the sheet shows what the game tints."""
    import re
    src = open(os.path.join(REPO, 'src/main/java/com/myriadthunder/core/Data.java'), encoding='utf-8').read()
    i = src.find('Region[] REGIONS')
    block = src[i:src.index('};', i)]
    cols = [int(h, 16) for h in re.findall(r'new Region\(.*?0x([0-9a-fA-F]{6})\)\s*,?\s*\n', block, re.S)]
    assert len(cols) == 10, cols
    return [0] + cols


def sheets(out):
    from PIL import Image, ImageDraw
    A = os.path.join(RES, 'assets/myriadthunder')
    tex = os.path.join(A, 'textures/item')
    os.makedirs(out, exist_ok=True)
    S, P = 4, 8          # 4x nearest neighbour, so each texel shows; never smoothed

    def load(n):
        return Image.open(os.path.join(tex, n + '.png')).convert('RGBA')

    def tint(im, rgb):
        r, g, b = (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255
        px = im.copy()
        d = px.load()
        for x in range(px.width):
            for y in range(px.height):
                q = d[x, y]
                d[x, y] = (q[0] * r // 255, q[1] * g // 255, q[2] * b // 255, q[3])
        return px

    def sheet(name, title, rows):
        """rows: [(label, [(caption, image)])]"""
        cw = 32 * S + P
        cols = max(len(c) for _, c in rows)
        W = 170 + cols * cw + P
        H = 40 + len(rows) * (32 * S + 26)
        im = Image.new('RGB', (W, H), (40, 38, 48))
        d = ImageDraw.Draw(im)
        d.text((P, 10), title, fill=(235, 230, 215))
        for r, (label, cells) in enumerate(rows):
            y = 40 + r * (32 * S + 26)
            d.text((P, y + 50), label, fill=(210, 205, 190))
            for c, (cap, pic) in enumerate(cells):
                x = 170 + c * cw
                bg = Image.new('RGBA', (32 * S, 32 * S), (70, 68, 80, 255))
                bg.alpha_composite(pic.resize((pic.width * S, pic.height * S), Image.NEAREST) if pic.width == 32 else pic.resize((32 * S, 32 * S), Image.NEAREST))
                im.paste(bg.convert('RGB'), (x, y))
                d.text((x, y + 32 * S + 4), cap[:22], fill=(180, 176, 165))
        im.save(os.path.join(out, name + '.png'))

    have = {f[:-4] for f in os.listdir(tex) if f.endswith('.png')}

    def row(label, names):
        return (label, [(n, load(n)) for n in names if n in have])

    def comp(base, layers):
        im = load(base).copy()
        for l, col in layers:
            im.alpha_composite(tint(load(l), col))
        return im

    regions = region_colours()
    # tier 1 to 3 materials: weapons, armour, accessories
    sheet('01_weapons_by_tier', 'Weapons by tier: spirit iron, mystic steel, heaven gold', [
        row(t, [f'{t}_{k}' for k in ('sword', 'sabre', 'spear', 'flying_sword')] + [f'{t}_spear_in_hand'])
        for t in ('spirit_iron', 'mystic_steel', 'heaven_gold')])
    sheet('02_armour_by_tier', 'Spirit armour and accessories by tier: cold iron, spirit steel, meteorite steel, jade', [
        row(t, [f'{t}_spirit_{k}' for k in ('helm', 'vest', 'greaves', 'boots')] + [f'{t}_{k}' for k in ('ring', 'pendant', 'belt_clasp')])
        for t in ('cold_iron', 'spirit_steel', 'meteorite_steel', 'jade')] + [row('rings', ['sumeru_ring', 'spatial_ring', 'qiankun_pouch'])])
    sheet('03_pills_by_grade', 'Pills by grade: Low, Mid, High, Peak (picked by the stack grade)', [
        row(p.replace('_pill', ''), [f'{p}_{g}' for g in items32.GRADES]) for p in items32.GRADED_PILLS] + [row('one grade', list(items32.CONSTANT_PILLS))])
    sheet('04_martial_pills', 'Martial pills by martial realm (1 to 14), fallback first', [
        row('realms', ['martial_pill'] + [f'martial_pill_{m}' for m in range(1, 8)]), row('', [f'martial_pill_{m}' for m in range(8, 15)])])
    tiers = list(range(1, 11))
    sheet('05_region_tiers', 'Region tiers 1 to 10: the tier pip tinted with the region colour, as the game draws it', [
        (n, [(f'tier {t}', comp(n, [('tier_pip', regions[t])])) for t in tiers]) for n in items32.INGREDIENTS] + [
        ('qi gathering mid', [(f'tier {t}', comp('qi_gathering_pill_mid', [('tier_pip', regions[t])])) for t in tiers]),
        ('martial pill 7', [(f'tier {t} {("low", "mid", "high", "peak")[t % 4]}', comp('martial_pill_7', [('tier_pip', regions[t]), ('grade_pip', GRADE_COL[t % 4])])) for t in tiers])])
    sheet('06_scrolls_talismans', 'Scrolls and talismans by grade 0 to 4', [
        row('method scroll', [f'method_scroll_{g}' for g in range(5)]), row('ability scroll', [f'ability_scroll_{g}' for g in range(5)]),
        row('sect talisman', [f'sect_talisman_{g}' for g in range(5)]),
        row('talismans', ['attack_talisman', 'barrier_talisman', 'healing_talisman', 'sealing_talisman', 'method_fragment'])])
    sheet('07_crystals_veins', 'Qi crystals by grade, vein hearts 0 to 4', [
        row('crystals', [f'qi_crystal_{g}' for g in ('lowest', 'low', 'medium', 'high', 'supreme', 'immortal')]),
        row('vein hearts', [f'vein_heart_{g}' for g in range(5)])])
    sheet('08_materials_cloth', 'Materials, cloth and plain robes', [
        row('metals', ['raw_cold_iron', 'cold_iron_ingot', 'spirit_steel_ingot', 'meteorite_steel_ingot', 'gold_essence_copper_ingot']),
        row('jade and cloth', ['jade', 'jade_silk', 'silk_cloth', 'cotton', 'cotton_seeds']),
        row('plain robes', ['cotton_robe', 'silk_robe', 'jade_silk_robe'])])
    sects = sorted(n[len('sect_banner_'):] for n in have if n.startswith('sect_banner_'))
    sheet('09_sect_banners_treasures', 'Sect banners and sect treasures', [
        row('banners', [f'sect_banner_{s}' for s in sects[:9]]), row('', [f'sect_banner_{s}' for s in sects[9:]]),
        row('treasures', sorted(n for n in have if n.startswith('sect_treasure_'))[:9]),
        row('', sorted(n for n in have if n.startswith('sect_treasure_'))[9:])])
    sheet('10_residence_token', 'Residence token: three ranks, sixteen needle turns (base and needle drawn together)', [
        (f'rank {r}', [(f'turn {i}', comp(f'residence_base_{r}', [(f'residence_needle_{i}', 0xffffff)])) for i in range(0, 16, 2)]) for r in range(3)])
    sheet('11_doors_and_wares', 'Doors, paper and other wares', [
        row('doors', sorted(n for n in have if 'door' in n or n.startswith('colossal_gate'))),
        row('paper', ['invitation', 'sealed_letter', 'wanderers_journal', 'jade_slip', 'formation_token']),
        row('festival and war', ['festival_lantern', 'festival_banner', 'truce_banner', 'war_banner'])])
    print('sheets written to', out)


if __name__ == '__main__':
    what = sys.argv[1] if len(sys.argv) > 1 else 'lint'
    if what == 'sheets':
        sheets(sys.argv[2])
        raise SystemExit(0)
    bad = lint() if what == 'lint' else hash_test()
    for b in bad:
        print('FAIL', b)
    print('items32', what, 'ok' if not bad else f'{len(bad)} failures')
    raise SystemExit(1 if bad else 0)
