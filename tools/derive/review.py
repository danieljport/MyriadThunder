"""Contact sheets of the generated textures at 1x and 4x, for the 4x review the brief asks for.

  python3 -I tools/derive/review.py RESOURCES_DIR OUT_DIR       (RESOURCES_DIR = src/main/resources/assets/myriadthunder/textures)
Writes OUT_DIR/review_<group>_1x.png and _4x.png for abilities, statuses, items, blocks and particles."""
import os, sys
from PIL import Image

GROUPS = {'abilities': 'gui/ability', 'statuses': 'gui/status', 'status32': 'gui/status32', 'grades': 'gui/grade', 'items': 'item', 'blocks': 'block', 'particles': 'particle'}
ONLY = {'items': lambda n: any(n.startswith(p) for p in ('ability_scroll', 'method_scroll', 'sect_talisman', 'method_fragment', 'sect_treasure', 'blood_essence', 'bloodline', 'body_tempering')) and not n.endswith('_mark'),
        'blocks': lambda n: any(n.startswith(p) for p in ('sect_banner', 'pressure_dummy', 'body_trial', 'treasure_pedestal', 'auction')),
        'abilities': lambda n: n.count('_') < 3 or n.startswith('combo')}


def sheet(files, scale, cols):
    ims = [Image.open(f).convert('RGBA') for f in files]
    w = max(i.width for i in ims) * scale + 4; h = max(i.height for i in ims) * scale + 4
    rows = (len(ims) + cols - 1) // cols
    out = Image.new('RGBA', (cols * w + 4, rows * h + 4), (30, 28, 42, 255))
    for k, im in enumerate(ims):
        im = im.resize((im.width * scale, im.height * scale), Image.NEAREST)
        out.alpha_composite(im, (4 + (k % cols) * w, 4 + (k // cols) * h))
    return out


def main(res, out):
    os.makedirs(out, exist_ok=True)
    for g, rel in GROUPS.items():
        d = os.path.join(res, rel)
        if not os.path.isdir(d): continue
        names = sorted(n[:-4] for n in os.listdir(d) if n.endswith('.png'))
        f = ONLY.get(g)
        names = [n for n in names if f is None or f(n)]
        files = [os.path.join(d, n + '.png') for n in names]
        if not files: continue
        for scale, tag in ((1, '1x'), (4, '4x')):
            sheet(files, scale, 12 if scale == 1 else 8).save(os.path.join(out, f'review_{g}_{tag}.png'))
        print(g, len(files))


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
