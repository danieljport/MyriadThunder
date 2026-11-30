"""python3 sheet.py <name>: five views of one creature and its texture, saved as prev/<name>_sheet.png"""
import sys, importlib
from PIL import Image
import beasts
importlib.reload(beasts)
name = sys.argv[1]
fn = getattr(beasts, name)
import os
os.makedirs('prev', exist_ok=True)
m = fn()
m.pack(); m.paint()
views = [(30, 12, 0, 0), (0, 5, 0, 0), (90, 5, 0, 0), (-150, 25, 20, 0), (30, 12, 7, 0.5)]
ims = [m.preview(None, size=420, yaw=y, pitch=p, age=a, attack=at) for y, p, a, at in views]
t = m.base_img
g = m.glow_img
sc = max(1, min(4, 840 // max(t.height, 1)))
tw = t.resize((t.width * sc, t.height * sc), 0)
W = 420 * 3
H = 420 * 2
sheet = Image.new('RGB', (W + tw.width, max(H, tw.height)), (30, 30, 34))
for i, im in enumerate(ims):
    sheet.paste(im, ((i % 3) * 420, (i // 3) * 420))
bg = Image.new('RGBA', tw.size, (60, 60, 70, 255))
bg.alpha_composite(tw)
sheet.paste(bg.convert('RGB'), (W, 0))
sheet.save(f'prev/{m.id}_sheet.png')
print(m.id, m.tw, m.th)
