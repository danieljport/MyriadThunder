"""Contact sheet of the in-game creature screenshots: python3 contact.py <screenshot dir> <out.png>"""
import sys, os, glob
from PIL import Image, ImageDraw, ImageFont
src, out = sys.argv[1], sys.argv[2]
shots = [('08-crimson_serpent', 'Twin-Headed Crimson Serpent'), ('08-jadewing_roc', 'Jadewing Roc'),
         ('08-flamecrown_lion', 'Flamecrown Lion'), ('08-thunder_qilin', 'Thunder Qilin'),
         ('08-glacier_kun', 'Glacier Kun'), ('08-four_axis_titan', 'Four-Axis Titan'),
         ('08-storm_phoenix', 'Storm Phoenix'), ('08-star_devouring_toad', 'Star-Devouring Toad'),
         ('08-abyssal_devil_lord', 'Abyssal Devil Lord'), ('08-will_of_heaven', 'Will of Heaven'),
         ('08-heart_demon', 'Heart Demon (your own skin)'), ('09-four_axis_titan-night', 'Four-Axis Titan by night')]
W, H = 640, 360
cols = 2
rows = (len(shots) + cols - 1) // cols
sheet = Image.new('RGB', (W * cols, (H + 28) * rows), (24, 22, 30))
d = ImageDraw.Draw(sheet)
try:
    font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 18)
except Exception:
    font = ImageFont.load_default()
for i, (name, title) in enumerate(shots):
    x, y = (i % cols) * W, (i // cols) * (H + 28)
    found = sorted(glob.glob(os.path.join(src, f'*{name}.png')))
    if found:
        im = Image.open(found[-1]).convert('RGB')
        # crop the middle of the frame where the creature stands (the shots are taken with the HUD hidden)
        w, h = im.size
        box = (int(w * 0.18), int(h * 0.19), int(w * 0.82), int(h * 0.19) + int((w * 0.64) * H / W))
        im = im.crop(box).resize((W, H), Image.LANCZOS)
        sheet.paste(im, (x, y + 28))
    d.text((x + 10, y + 5), f'{i + 1}. {title}', fill=(240, 228, 200), font=font)
sheet.save(out)
print(out, sheet.size)
