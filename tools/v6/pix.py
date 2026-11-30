"""Pixel helpers: draw shapes in unit coordinates at 8x, reduce to a hard-edged mask, shade it with a coloured ramp, outline it."""
import math
from PIL import Image, ImageDraw, ImageFilter, ImageChops
from .ids import mix, shade

SS = 8


class U:
    """A drawing surface in unit coordinates (0 to 1 across the whole image)."""
    def __init__(self, d, S): self.d, self.S = d, S
    def P(self, pts): return [(x * self.S, y * self.S) for x, y in pts]
    def poly(self, pts, fill=255): self.d.polygon(self.P(pts), fill=fill)
    def line(self, pts, w, fill=255):
        self.d.line(self.P(pts), fill=fill, width=max(1, int(round(w * self.S))), joint='curve')
        r = max(0.5, w * self.S / 2)
        for x, y in self.P([pts[0], pts[-1]]): self.d.ellipse([x - r, y - r, x + r, y + r], fill=fill)
    def ell(self, cx, cy, rx, ry=None, fill=255):
        ry = rx if ry is None else ry
        self.d.ellipse([(cx - rx) * self.S, (cy - ry) * self.S, (cx + rx) * self.S, (cy + ry) * self.S], fill=fill)
    def ring(self, cx, cy, r, w, fill=255):
        self.ell(cx, cy, r, fill=fill); self.ell(cx, cy, r - w, fill=0 if fill else 255)
    def pie(self, cx, cy, r, a0, a1, fill=255): self.d.pieslice([(cx - r) * self.S, (cy - r) * self.S, (cx + r) * self.S, (cy + r) * self.S], a0, a1, fill=fill)
    def rect(self, x0, y0, x1, y1, fill=255): self.d.rectangle([x0 * self.S, y0 * self.S, x1 * self.S, y1 * self.S], fill=fill)
    def rrect(self, x0, y0, x1, y1, r, fill=255): self.d.rounded_rectangle([x0 * self.S, y0 * self.S, x1 * self.S, y1 * self.S], radius=r * self.S, fill=fill)
    def arc(self, cx, cy, r, a0, a1, w, fill=255, n=24):
        pts = [(cx + r * math.cos(math.radians(a0 + (a1 - a0) * i / n)), cy + r * math.sin(math.radians(a0 + (a1 - a0) * i / n))) for i in range(n + 1)]
        self.line(pts, w, fill)
    def star(self, cx, cy, ro, ri, n, rot=-90, fill=255):
        pts = []
        for i in range(n * 2):
            a = math.radians(rot + i * 180 / n); r = ro if i % 2 == 0 else ri
            pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
        self.poly(pts, fill)


def mask(size, fn, thr=105):
    """Draw with fn(u) in unit coordinates, return an L mask of size x size with hard edges."""
    S = size * SS
    big = Image.new('L', (S, S), 0)
    fn(U(ImageDraw.Draw(big), S))
    small = big.resize((size, size), Image.BOX)
    return small.point(lambda v: 255 if v >= thr else 0)


def soft(size, fn):
    """Same, but keep the antialiasing: for glows."""
    S = size * SS
    big = Image.new('L', (S, S), 0)
    fn(U(ImageDraw.Draw(big), S))
    return big.resize((size, size), Image.BOX)


def bevel(m, r, bands=3, ys=None):
    """Colour a mask with the ramp r: lit up-left edge, shadowed down-right edge, banded vertical fall-off inside."""
    W, H = m.size
    p = m.load()
    bb = m.getbbox() or (0, 0, W, H)
    y0, y1 = bb[1], bb[3]
    out = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    o = out.load()
    for y in range(H):
        for x in range(W):
            if not p[x, y]: continue
            ul = x == 0 or y == 0 or not p[x - 1, y - 1]
            dr = x == W - 1 or y == H - 1 or not p[x + 1, y + 1]
            t = (y - y0) / max(1, (y1 - y0))
            if ul and not dr: c = r['r']
            elif dr and not ul: c = r['s']
            elif t < 0.34: c = mix(r['l'], r['m'], 0.45)
            elif t < 0.7: c = r['m']
            else: c = r['d']
            o[x, y] = c + (255,)
    return out


def flat(m, c):
    out = Image.new('RGBA', m.size, (0, 0, 0, 0))
    out.paste(Image.new('RGBA', m.size, tuple(c) + (255,)), (0, 0), m)
    return out


def outline(im, c, inner=False):
    """One-pixel outline around the opaque pixels (4-neighbour), inside the canvas."""
    W, H = im.size
    p = im.load()
    out = im.copy()
    o = out.load()
    for y in range(H):
        for x in range(W):
            if p[x, y][3]: continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < W and 0 <= ny < H and p[nx, ny][3] > 200:
                    o[x, y] = tuple(c) + (255,); break
    return out


def glow(m, c, radius=2, alpha=110):
    """A halo: the mask grown by radius pixels and softened, minus the mask itself."""
    W, H = m.size
    big = m.resize((W * 4, H * 4), Image.NEAREST).filter(ImageFilter.MaxFilter(radius * 8 + 1)).filter(ImageFilter.GaussianBlur(radius * 1.6))
    g = big.resize((W, H), Image.BOX).point(lambda v: int(v * alpha / 255))
    g = ImageChops.subtract(g, m)
    out = Image.new('RGBA', (W, H), tuple(c) + (0,))
    out.putalpha(g)
    return out


def over(*layers):
    base = layers[0].copy()
    for l in layers[1:]: base = Image.alpha_composite(base, l)
    return base


def rot(pts, deg, cx=0.5, cy=0.5):
    a = math.radians(deg); ca, sa = math.cos(a), math.sin(a)
    return [(cx + (x - cx) * ca - (y - cy) * sa, cy + (x - cx) * sa + (y - cy) * ca) for x, y in pts]


def scaled_copy(im, n):
    return im.resize((im.width * n, im.height * n), Image.NEAREST)


def hanging(a, b, t): return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(len(a)))
