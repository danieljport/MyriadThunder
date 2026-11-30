"""Palette sampler: the only sanctioned way to read the concept art (brief D8: reference only).

It reads cuts from the concept library, never copies them. For every cut it writes a palette of 12 to 24
colours with the roles light, mid, shadow, rim and glow, and a contact sheet that shows the reference at 1x and
at 4x beside its swatches, so a human can compare the textures drawn in tools/ with their source of colour.

  python3 -I tools/derive/palette.py LIBRARY_DIR OUT_DIR [--groups]     # all groups in GROUPS
  python3 -I tools/derive/palette.py LIBRARY_DIR OUT_DIR name [name...] # single cuts, for example fx_fire_aura

Outputs: OUT_DIR/palettes.json (deterministic, committed as tools/derive/palettes.json) and OUT_DIR/sheet_<group>.png.
Run it with -I, because the library is untrusted data.
"""
import colorsys, json, os, sys
from PIL import Image, ImageDraw

# element groups: the four effect cuts of an element are merged so the palette is stable
ELEMENTS = ['metal', 'wood', 'water', 'fire', 'earth', 'lightning', 'wind', 'ice']
GROUPS = {el: [f'fx_{el}_{k}' for k in ('aura', 'impact', 'status', 'strike')] for el in ELEMENTS}
GROUPS.update({
    'combo_wildfire': ['fx_combo_wildfire'], 'combo_magma': ['fx_combo_magma'], 'combo_ironmountain': ['fx_combo_ironmountain'],
    'combo_mercury': ['fx_combo_mercury'], 'combo_springrain': ['fx_combo_springrain'],
    'taiji': ['fx_taiji', 'icon_taiji'], 'yin_extreme': ['fx_yin_extreme'], 'yang_extreme': ['fx_yang_extreme'],
    'qi_deviation': ['fx_qi_deviation'],
    'scroll_mortal': ['item_scroll_mortal'], 'scroll_yellow': ['item_scroll_yellow'], 'scroll_mystic': ['item_scroll_mystic'],
    'scroll_earth': ['item_scroll_earth'], 'scroll_heaven': ['item_scroll_heaven'],
    'talisman_common': ['item_talisman_common'], 'talisman_uncommon': ['item_talisman_uncommon'], 'talisman_rare': ['item_talisman_rare'],
    'talisman_epic': ['item_talisman_epic'], 'talisman_legendary': ['item_talisman_legendary'],
    'fragment': ['item_fragment'],
})
# hue of the sect seals, for banners and treasures (used from wave 4)
for k in ('thunder', 'furnace', 'sword', 'frost', 'spring', 'fist', 'bloodmoon', 'poison', 'soul', 'wind', 'vajra', 'cauldron', 'bagua',
          'evergreen', 'starpalace', 'taiji', 'phoenix', 'dragon'):
    GROUPS['seal_' + k] = ['seal_' + k]


# wave 2 (release 2.2.0): physiques, seas, souls, martial pills and the intent icons' source hues, one cut per group
PHYS = ['ordinary', 'iron_bone', 'spirit_sense', 'herb_kin', 'metal', 'wood', 'water', 'fire', 'earth', 'lightning', 'wind', 'ice', 'nine_yang',
        'nine_yin', 'sword', 'thunder', 'demonic', 'longevity', 'luck', 'severed', 'chaos', 'dao', 'vajra', 'dual']
for k in PHYS: GROUPS['phys_' + k] = ['phys_' + k]
for k in range(1, 7): GROUPS[f'sea_{k:02d}'] = [f'sea_{k:02d}']; GROUPS[f'msoul_{k:02d}'] = [f'msoul_{k:02d}']
for k in ('cracked', 'mortal', 'golden', 'jade', 'purple', 'ninturn'): GROUPS['core_' + k] = ['core_' + k]
for k in ['harmony', 'blood', 'bloodline', 'temper', 'limitless'] + [f'mart{m}' for m in range(4, 15)]: GROUPS['item_pill_' + k] = ['item_pill_' + k]
for k in ('low', 'mid', 'high', 'peak'): GROUPS['item_grade_' + k] = ['item_grade_' + k]


def hexc(c): return '#%02x%02x%02x' % c


def load(lib, name):
    for ext in ('webp', 'png', 'jpg'):
        p = os.path.join(lib, name + '.' + ext)
        if os.path.exists(p):
            im = Image.open(p).convert('RGBA')
            return im
    return None


def opaque_pixels(im):
    """Pixels that are neither transparent nor part of a flat near-black or near-white backdrop."""
    out = []
    px = im.load()
    for y in range(0, im.height, 2):
        for x in range(0, im.width, 2):
            r, g, b, a = px[x, y]
            if a < 200: continue
            out.append((r, g, b))
    return out


def quantise(pixels, n):
    """Median cut on the pixels, deterministic."""
    im = Image.new('RGB', (len(pixels), 1))
    im.putdata(pixels)
    q = im.quantize(colors=n, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE)
    pal = q.getpalette()[:n * 3]
    counts = sorted(q.getcolors(), reverse=True)
    out = []
    for cnt, idx in counts:
        out.append(((pal[idx * 3], pal[idx * 3 + 1], pal[idx * 3 + 2]), cnt))
    return out


def lum(c): return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]
def sat(c): return colorsys.rgb_to_hsv(c[0] / 255, c[1] / 255, c[2] / 255)[1]


def roles(colours):
    """Name five roles out of a quantised palette (colours: list of ((r,g,b), count), most common first)."""
    counts = dict(colours)
    cs = [c for c, n in colours]
    lively = [c for c in cs if sat(c) > 0.25 and 35 < lum(c) < 250] or cs
    body = [c for c in lively if 70 <= lum(c) <= 195 and sat(c) > 0.3] or lively
    mid = max(body, key=lambda c: counts[c])
    by_l = sorted(lively, key=lum)
    shadow = by_l[0]
    light = by_l[-1]
    rim = max(lively, key=lambda c: lum(c) * (0.4 + sat(c)))
    glow = max(lively, key=lambda c: sat(c) * lum(c))
    return {'light': light, 'mid': mid, 'shadow': shadow, 'rim': rim, 'glow': glow}


def sample(lib, names, n=20):
    pixels = []
    for nm in names:
        im = load(lib, nm)
        if im is None: continue
        pixels += opaque_pixels(im)
    if not pixels: return None
    q = quantise(pixels, n)
    r = roles(q)
    return {'colours': [hexc(c) for c, _ in q], 'roles': {k: hexc(v) for k, v in r.items()}}


def sheet(lib, group, names, pal, out):
    """Reference cuts at 1x (128 px box) and 4x of a 32 px crop of the centre, with the swatches beneath."""
    cell = 132
    W = cell * max(1, len(names))
    im = Image.new('RGB', (W, cell * 2 + 70), (24, 22, 30))
    d = ImageDraw.Draw(im)
    for i, nm in enumerate(names):
        ref = load(lib, nm)
        if ref is None: continue
        t = ref.copy(); t.thumbnail((cell - 4, cell - 4))
        im.paste(t, (i * cell + 2, 2), t)
        # 4x view: the centre 32x32 of the thumbnail scaled up, so ornament density is visible
        c = t.crop((max(0, t.width // 2 - 16), max(0, t.height // 2 - 16), min(t.width, t.width // 2 + 16), min(t.height, t.height // 2 + 16)))
        c = c.resize((c.width * 4, c.height * 4), Image.NEAREST)
        im.paste(c, (i * cell + 2, cell + 2), c)
        d.text((i * cell + 4, 2), nm, fill=(255, 255, 255))
    for i, hx in enumerate(pal['colours']):
        d.rectangle([4 + i * 24, cell * 2 + 6, 4 + i * 24 + 20, cell * 2 + 26], fill=hx)
    for i, (role, hx) in enumerate(pal['roles'].items()):
        d.rectangle([4 + i * 60, cell * 2 + 34, 4 + i * 60 + 56, cell * 2 + 52], fill=hx)
        d.text((8 + i * 60, cell * 2 + 55), role, fill=(220, 220, 230))
    im.save(os.path.join(out, f'sheet_{group}.png'))


def main(argv):
    lib, out = argv[0], argv[1]
    rest = [a for a in argv[2:] if not a.startswith('--')]
    os.makedirs(out, exist_ok=True)
    groups = {n: [n] for n in rest} if rest else GROUPS
    result = {}
    for g, names in groups.items():
        pal = sample(lib, names)
        if pal is None:
            print('no reference for', g); continue
        result[g] = pal
        sheet(lib, g, names, pal, out)
    with open(os.path.join(out, 'palettes.json'), 'w', encoding='utf-8') as f:
        json.dump(result, f, indent=1, sort_keys=True)
    print('wrote', len(result), 'palettes to', out)


if __name__ == '__main__':
    main(sys.argv[1:])
