"""Last step: split the cultivator cut-outs into a JPEG and an alpha PNG, then copy out/ into the mod's assets.
Usage: python3 pack.py <mod root>   (run from the work folder that holds out/)"""
import sys, shutil, os
import numpy as np
from PIL import Image

root = sys.argv[1]
dst = os.path.join(root, 'src/main/resources/assets/myriadthunder/loading')
os.makedirs(dst, exist_ok=True)
for g in 'mf':
    p = f'out/cultivator_{g}.png'
    if os.path.exists(p):
        im = np.asarray(Image.open(p).convert('RGBA')).astype(np.float32) / 255
        a = im[..., 3:4]
        # colour under the soft edge is kept (no black fringe when the game blends it)
        Image.fromarray((im[..., :3] * 255 + 0.5).astype(np.uint8)).save(f'out/cultivator_{g}.jpg', quality=92, subsampling=0, optimize=True)
        Image.fromarray((a[..., 0] * 255 + 0.5).astype(np.uint8), 'L').save(f'out/cultivator_{g}_a.png', optimize=True)
        os.remove(p)
for f in sorted(os.listdir('out')):
    shutil.copy2(os.path.join('out', f), os.path.join(dst, f))
    print(f)
