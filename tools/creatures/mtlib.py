"""Myriad Thunder creature designer.

Builds blocky entity models for the region masters, paints their textures from palettes and
motifs taken from the game's own art, and writes:
  assets/myriadthunder/creatures/<id>.json     model spec read by SpecModel.java
  assets/myriadthunder/textures/entity/<id>.png        base texture
  assets/myriadthunder/textures/entity/<id>_glow.png   emissive layer (full bright, alpha cut)
It also renders quick previews with a small software rasteriser, so a design can be checked
without starting Minecraft.

Design space follows Minecraft's model space: 16 units to a block, y points down, the ground is
at y = 24 and the creature faces -z (its left side is +x). Everything is given in absolute,
unrotated coordinates; a part's rotation turns the part and all of its children about its pivot.
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

D = 2  # texels per model unit

# ----------------------------------------------------------------------------- colour

def C(h):
    h = h.lstrip('#')
    if len(h) == 3:
        h = ''.join(c * 2 for c in h)
    return np.array([int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)], dtype=np.float64)


def _col(c, n):
    c = np.asarray(c, dtype=np.float64)
    if c.ndim == 1:
        return np.broadcast_to(c, (n, 3)).copy()
    return c.copy()


def _mask(m, n):
    return np.broadcast_to(np.asarray(m, dtype=bool), (n,)).copy()


def mix(a, b, t):
    t = np.asarray(t, dtype=np.float64)
    if t.ndim == 1:
        t = t[:, None]
    return np.asarray(a) * (1 - t) + np.asarray(b) * t


def clamp01(x):
    return np.clip(x, 0.0, 1.0)


def smooth(e0, e1, x):
    t = clamp01((np.asarray(x) - e0) / (e1 - e0))
    return t * t * (3 - 2 * t)

# ----------------------------------------------------------------------------- noise

def _hash(ix, iy, iz, seed):
    h = (ix.astype(np.int64) * 73856093) ^ (iy.astype(np.int64) * 19349663) ^ (iz.astype(np.int64) * 83492791) ^ (seed * 2654435761)
    h = h & 0xffffffff
    h = ((h ^ (h >> 13)) * 1274126177) & 0xffffffff
    h = h ^ (h >> 16)
    return (h & 0xffffff) / float(0x1000000)


def vnoise(p, scale=1.0, seed=0):
    """Value noise in [0,1) over an (n,3) array of points."""
    q = np.asarray(p, dtype=np.float64) / scale
    i = np.floor(q).astype(np.int64)
    f = q - i
    u = f * f * (3 - 2 * f)
    out = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (u[:, 0] if dx else 1 - u[:, 0]) * (u[:, 1] if dy else 1 - u[:, 1]) * (u[:, 2] if dz else 1 - u[:, 2])
                out = out + w * _hash(i[:, 0] + dx, i[:, 1] + dy, i[:, 2] + dz, seed)
    return out


def fbm(p, scale=4.0, octaves=3, seed=0):
    tot, amp, norm = 0, 1.0, 0
    for o in range(octaves):
        tot = tot + amp * vnoise(p, scale / (2 ** o), seed + o * 17)
        norm += amp
        amp *= 0.5
    return tot / norm


def cell_hash(i, j, seed=0):
    return _hash(np.asarray(i), np.asarray(j), np.zeros_like(np.asarray(i)), seed)

# ----------------------------------------------------------------------------- geometry

def rot_matrix(rx, ry, rz):
    """Minecraft's Quaternionf().rotationZYX(z, y, x): R = Rz . Ry . Rx (radians)."""
    cx, sx = math.cos(rx), math.sin(rx)
    cy, sy = math.cos(ry), math.sin(ry)
    cz, sz = math.cos(rz), math.sin(rz)
    Rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


FACES = ('top', 'bottom', 'right', 'front', 'left', 'back')
# right = the creature's right flank (-x, Minecraft's WEST face), left = +x (EAST)
FACE_N = {'top': (0, -1, 0), 'bottom': (0, 1, 0), 'right': (-1, 0, 0), 'front': (0, 0, -1), 'left': (1, 0, 0), 'back': (0, 0, 1)}


def face_layout(w, h, d):
    """Region of each face inside the cube's texture block, in units: (u, v, width, height)."""
    return {
        'top': (d, 0, w, d),
        'bottom': (d + w, 0, w, d),
        'right': (0, d, d, h),
        'front': (d, d, w, h),
        'left': (d + w, d, d, h),
        'back': (2 * d + w, d, w, h),
    }


def face_point(face, o, size, s, t):
    """3D design-space point on a cube face from image coordinates (s right, t down), in units."""
    x0, y0, z0 = o
    w, h, d = size
    s = np.asarray(s, dtype=np.float64)
    t = np.asarray(t, dtype=np.float64)
    if face == 'top':
        return np.stack([x0 + s, np.full_like(s, y0), z0 + d - t], -1)
    if face == 'bottom':
        return np.stack([x0 + s, np.full_like(s, y0 + h), z0 + d - t], -1)
    if face == 'right':
        return np.stack([np.full_like(s, x0), y0 + t, z0 + d - s], -1)
    if face == 'front':
        return np.stack([x0 + s, y0 + t, np.full_like(s, z0)], -1)
    if face == 'left':
        return np.stack([np.full_like(s, x0 + w), y0 + t, z0 + s], -1)
    if face == 'back':
        return np.stack([x0 + w - s, y0 + t, np.full_like(s, z0 + d)], -1)
    raise ValueError(face)


class Cube:
    def __init__(self, part, o, s, mat, infl=0.0, tags=()):
        self.part = part
        self.o = tuple(float(v) for v in o)
        self.s = tuple(float(v) for v in s)
        for v in self.s:
            assert abs(v * D - round(v * D)) < 1e-6, f'cube size {s} must be a multiple of 1/{D}'
        self.mat = mat
        self.infl = infl
        self.tags = set(tags)
        self.uv = None

    @property
    def block(self):
        w, h, d = self.s
        return int(math.ceil(2 * (d + w))), int(math.ceil(d + h))


class Part:
    def __init__(self, model, name, parent, pivot, rot, anim, uvseed=0.0):
        self.model = model
        self.uvseed = uvseed
        self.name = name
        self.parent = parent
        self.pivot = tuple(float(v) for v in pivot)
        self.rot = tuple(float(v) for v in rot)  # degrees
        self.anim = list(anim or [])
        self.cubes = []


class Ctx:
    """What a material sees for one face: arrays over its texels."""

    def __init__(self, cube, face, P, L, N, s, t, fw, fh):
        self.cube, self.face, self.P, self.L, self.N = cube, face, P, L, N
        self.s, self.t, self.fw, self.fh = s, t, fw, fh
        self.n = len(s)
        self.tags = cube.tags
        self.part = cube.part.name

    def plane(self):
        """Face-plane coordinates (a across, b down) in design space, so neighbouring faces line up."""
        L = self.L
        o = self.cube.part.uvseed * 7.31
        if self.face in ('top', 'bottom'):
            return L[:, 0] + o, L[:, 2]
        if self.face in ('front', 'back'):
            return L[:, 0] + o, L[:, 1]
        return L[:, 2] + o, L[:, 1]

    def edge(self):
        """Distance in units to the nearest edge of this face."""
        return np.minimum(np.minimum(self.s, self.fw - self.s), np.minimum(self.t, self.fh - self.t))

    def up(self):
        """How much the (posed) face looks up: 1 for a top face, -1 for a bottom."""
        return -self.N[:, 1]


class Model:
    def __init__(self, ident, scale=1.0, hover=0.0, shadow=1.0, tex_w=None):
        self.id = ident
        self.scale = scale
        self.hover = hover
        self.shadow = shadow
        self.parts = {}
        self.order = []
        self.decals = []
        self.tex_w = tex_w
        self.root = Part(self, 'root', None, (0, 0, 0), (0, 0, 0), None)

    def part(self, name, parent='root', pivot=(0, 24, 0), rot=(0, 0, 0), anim=None, uvseed=0.0):
        assert name not in self.parts and name != 'root', name
        p = Part(self, name, parent, pivot, rot, anim, uvseed)
        self.parts[name] = p
        self.order.append(name)
        return p

    def box(self, part, o, s, mat, infl=0.0, tags=()):
        p = self.parts[part]
        c = Cube(p, o, s, mat, infl, tags)
        p.cubes.append(c)
        return c

    def box_c(self, part, center, size, mat, **kw):
        """Box given by its centre."""
        o = tuple(center[i] - size[i] / 2 for i in range(3))
        return self.box(part, o, size, mat, **kw)

    def decal(self, fn, parts=None, tags=None):
        self.decals.append((fn, parts, tags))

    # ------------------------------------------------------------------ transforms
    def get(self, name):
        return self.root if name == 'root' else self.parts[name]

    def chain(self, part):
        out = []
        p = part
        while p is not None and p.name != 'root':
            out.append(p)
            p = self.parts.get(p.parent) if p.parent != 'root' else None
        return list(reversed(out))

    def rest_xf(self, part, pose=None):
        """(R, T) such that posed = R @ design + T for points in this part (design space, absolute)."""
        # Minecraft: translate(offset) then rotate, for each part from the root down;
        # offset_i = pivot_i - pivot_parent (+ animated offset), cube vertices are x - pivot_k.
        R = np.eye(3)
        T = np.zeros(3)
        prev = np.zeros(3)
        pv = np.zeros(3)
        for p in self.chain(part):
            pv = np.array(p.pivot)
            rot = np.radians(p.rot)
            dpos = np.zeros(3)
            if pose is not None and p.name in pose:
                drot, dpos = pose[p.name]
                rot = rot + drot
            T = T + R @ (pv - prev + dpos)
            R = R @ rot_matrix(*rot)
            prev = pv
        return R, T - R @ pv

    # ------------------------------------------------------------------ uv packing
    def pack(self):
        cubes = [c for n in self.order for c in self.parts[n].cubes]
        items = sorted(cubes, key=lambda c: (-c.block[1], -c.block[0]))
        best = None
        for W in ([self.tex_w] if self.tex_w else [64, 128, 256, 512]):
            if any(c.block[0] > W for c in cubes):
                continue
            x = y = rowh = 0
            pos = {}
            for c in items:
                bw, bh = c.block
                if x + bw > W:
                    x, y, rowh = 0, y + rowh, 0
                pos[id(c)] = (x, y)
                x += bw
                rowh = max(rowh, bh)
            H = y + rowh
            Hp = 16
            while Hp < H:
                Hp *= 2
            if Hp > 512:
                continue
            area = (W * Hp, max(W, Hp))
            if best is None or area < best[0]:
                best = (area, W, Hp, pos)
        assert best, 'textures do not fit'
        _, W, H, pos = best
        for c in cubes:
            c.uv = pos[id(c)]
        self.tw, self.th = W, H
        return W, H

    # ------------------------------------------------------------------ painting
    def faces(self):
        """Yield (cube, face, pixel rect, design points, posed points, posed normal, s, t, fw, fh)."""
        for n in self.order:
            part = self.parts[n]
            R, T = self.rest_xf(part)
            for c in part.cubes:
                w, h, d = c.s
                lay = face_layout(w, h, d)
                for face in FACES:
                    fu, fv, fw, fh = lay[face]
                    pw, ph = int(round(fw * D)), int(round(fh * D))
                    if pw <= 0 or ph <= 0:
                        continue
                    px0 = int(round((c.uv[0] + fu) * D))
                    py0 = int(round((c.uv[1] + fv) * D))
                    jj, ii = np.mgrid[0:ph, 0:pw]
                    s = (ii.ravel() + 0.5) / D
                    t = (jj.ravel() + 0.5) / D
                    L = face_point(face, c.o, c.s, s, t)
                    P = L @ R.T + T
                    N = np.array(FACE_N[face], dtype=np.float64) @ R.T
                    yield c, face, (px0, py0, pw, ph), L, P, np.broadcast_to(N, P.shape), s, t, fw, fh

    def paint(self):
        W, H = self.tw * D, self.th * D
        base = np.zeros((H, W, 4), dtype=np.float64)
        glow = np.zeros((H, W, 4), dtype=np.float64)
        for c, face, (px0, py0, pw, ph), L, P, N, s, t, fw, fh in self.faces():
            ctx = Ctx(c, face, P, L, N, s, t, fw, fh)
            res = c.mat(ctx)
            rgb, gl, al = res if len(res) == 3 else (res[0], res[1], None)
            rgb = _col(rgb, ctx.n)
            a = np.ones(ctx.n) if al is None else np.asarray(al, dtype=np.float64)
            g = np.zeros((ctx.n, 4))
            if gl is not None:
                gl = np.asarray(gl, dtype=np.float64)
                if gl.shape[-1] == 4:
                    g = gl.copy()
                else:
                    g[:, :3] = _col(gl, ctx.n)
                    g[:, 3] = (g[:, :3].max(1) > 0.02).astype(float)
            for fn, parts, tags in self.decals:
                if parts is not None and c.part.name not in parts:
                    continue
                if tags is not None and not (c.tags & set(tags)):
                    continue
                out = fn(ctx, rgb, g, a)
                if out is not None:
                    rgb, g, a = out
            a = (a > 0.5).astype(float)
            g[:, 3] = g[:, 3] * a
            blk = np.concatenate([clamp01(rgb), a[:, None]], 1).reshape(ph, pw, 4)
            base[py0:py0 + ph, px0:px0 + pw] = blk
            glow[py0:py0 + ph, px0:px0 + pw] = clamp01(g).reshape(ph, pw, 4)
        gl = glow.copy()
        gl[..., 3] = (gl[..., 3] > 0.5).astype(float)
        gl[..., :3] *= gl[..., 3:4]
        self.base_img = Image.fromarray((base * 255 + 0.5).astype(np.uint8), 'RGBA')
        self.glow_img = Image.fromarray((gl * 255 + 0.5).astype(np.uint8), 'RGBA')
        return self.base_img, self.glow_img

    # ------------------------------------------------------------------ spec
    def spec(self):
        parts = []
        for n in self.order:
            p = self.parts[n]
            par = self.get(p.parent)
            off = [round(p.pivot[i] - par.pivot[i], 4) for i in range(3)]
            cubes = []
            for c in p.cubes:
                cubes.append({'uv': list(c.uv), 'o': [round(c.o[i] - p.pivot[i], 4) for i in range(3)],
                              's': list(c.s), **({'g': c.infl} if c.infl else {})})
            parts.append({'name': n, 'parent': p.parent, 'pos': off, 'rot': [round(math.radians(r), 5) for r in p.rot],
                          'cubes': cubes, **({'anim': p.anim} if p.anim else {})})
        return {'id': self.id, 'tex': [self.tw, self.th], 'scale': self.scale, 'hover': self.hover,
                'shadow': self.shadow, 'parts': parts}

    def write(self, assets_dir):
        self.pack()
        self.paint()
        os.makedirs(os.path.join(assets_dir, 'creatures'), exist_ok=True)
        os.makedirs(os.path.join(assets_dir, 'textures', 'entity'), exist_ok=True)
        with open(os.path.join(assets_dir, 'creatures', self.id + '.json'), 'w') as f:
            json.dump(self.spec(), f, separators=(',', ':'))
        self.base_img.save(os.path.join(assets_dir, 'textures', 'entity', self.id + '.png'))
        self.glow_img.save(os.path.join(assets_dir, 'textures', 'entity', self.id + '_glow.png'))

    # ------------------------------------------------------------------ animation (mirrors SpecModel.java)
    def pose_at(self, age=0.0, walk_pos=0.0, walk_speed=0.0, yaw=0.0, pitch=0.0, attack=0.0):
        pose = {}
        for n in self.order:
            p = self.parts[n]
            drot = np.zeros(3)
            dpos = np.zeros(3)
            for a in p.anim:
                t = a['t']
                ax = a.get('ax', 0)
                amp = a.get('amp', 0.0)
                f = a.get('f', 0.6662)
                ph = a.get('ph', 0.0)
                if t == 'walk':
                    drot[ax] += math.cos(walk_pos * f + ph) * amp * min(1.0, walk_speed)
                elif t == 'idle':
                    drot[ax] += math.sin(age * f + ph) * amp
                elif t == 'spin':
                    drot[ax] += age * f
                elif t == 'attack':
                    drot[ax] += math.sin(attack * math.pi) * amp
                elif t == 'head':
                    k = a.get('k', 1.0)
                    drot[1] += math.radians(yaw) * k
                    drot[0] += math.radians(pitch) * k
                elif t == 'bob':
                    dpos[ax] += math.sin(age * f + ph) * amp
                elif t == 'walkbob':
                    dpos[ax] += abs(math.cos(walk_pos * f + ph)) * amp * min(1.0, walk_speed)
            pose[n] = (drot, dpos)
        return pose

    # ------------------------------------------------------------------ preview
    def preview(self, path=None, size=520, yaw=35, pitch=18, age=0.0, walk_speed=0.0, attack=0.0, px=None, ground=True, bg='#24222c'):
        if not hasattr(self, 'base_img'):
            self.pack()
            self.paint()
        tex = np.asarray(self.base_img).astype(np.float64) / 255
        gtex = np.asarray(self.glow_img).astype(np.float64) / 255
        pose = self.pose_at(age=age, walk_pos=age * 0.5, walk_speed=walk_speed, attack=attack)
        cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
        cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
        cam = np.array([sy * cp, sp, cy * cp])
        fwd = -cam
        right = np.cross(fwd, [0, 1, 0])
        right /= np.linalg.norm(right)
        up = np.cross(right, fwd)
        light = np.array([0.35, 1.0, 0.55])
        light /= np.linalg.norm(light)

        def to_world(p):
            p = np.asarray(p, dtype=np.float64)
            w = np.empty_like(p)
            w[..., 0] = p[..., 0] * self.scale
            w[..., 1] = (24 - p[..., 1] + self.hover) * self.scale
            w[..., 2] = -p[..., 2] * self.scale
            return w

        faces = []
        allpts = []
        for n in self.order:
            part = self.parts[n]
            R, T = self.rest_xf(part, pose)
            for c in part.cubes:
                w, h, d = c.s
                lay = face_layout(w, h, d)
                g = c.infl
                o = (c.o[0] - g, c.o[1] - g, c.o[2] - g)
                sz = (w + 2 * g, h + 2 * g, d + 2 * g)
                for face in FACES:
                    fu, fv, fw, fh = lay[face]
                    if fw <= 0 or fh <= 0:
                        continue
                    # inflated geometry, original uv
                    gw = {'top': (sz[0], sz[2]), 'bottom': (sz[0], sz[2]), 'right': (sz[2], sz[1]), 'front': (sz[0], sz[1]),
                          'left': (sz[2], sz[1]), 'back': (sz[0], sz[1])}[face]
                    pts = face_point(face, o, sz, np.array([0, gw[0], 0.0]), np.array([0, 0, gw[1]]))
                    pts = pts @ R.T + T
                    wp = to_world(pts)
                    nrm = np.array(FACE_N[face], dtype=np.float64) @ R.T
                    nw = np.array([nrm[0], -nrm[1], -nrm[2]])
                    if np.dot(nw, fwd) >= -1e-6:
                        continue
                    scr = np.stack([wp @ right, -(wp @ up), wp @ fwd], -1)
                    allpts.append(scr)
                    faces.append((scr, (c.uv[0] + fu) * D, (c.uv[1] + fv) * D, fw * D, fh * D, nw))
        if not faces:
            return None
        allp = np.concatenate(allpts)
        if ground:
            gpts = []
            for a in np.linspace(0, 2 * math.pi, 24):
                gp = np.array([math.cos(a) * 20 * self.scale, 0, math.sin(a) * 20 * self.scale])
                gpts.append([gp @ right, -(gp @ up), gp @ fwd])
            allp = np.concatenate([allp, np.array(gpts)])
        lo, hi = allp[:, :2].min(0), allp[:, :2].max(0)
        span = max(hi - lo)
        k = px if px else (size * 0.86) / span
        cx = size / 2 - (lo[0] + hi[0]) / 2 * k
        cyy = size / 2 - (lo[1] + hi[1]) / 2 * k
        img = np.zeros((size, size, 3))
        b0 = C(bg)
        yy = np.linspace(0, 1, size)[:, None, None]
        img[:] = b0 * (1.15 - 0.35 * yy)
        if ground:
            gimg = Image.new('L', (size, size), 0)
            dr = ImageDraw.Draw(gimg)
            rad = self.shadow * 16 * self.scale * k
            g0 = np.array([0, 0, 0.0])
            gx, gy = cx + (g0 @ right) * k, cyy - (g0 @ up) * k
            dr.ellipse([gx - rad, gy - rad * abs(sp) - 2, gx + rad, gy + rad * abs(sp) + 2], fill=140)
            gimg = gimg.filter(ImageFilter.GaussianBlur(6))
            sh = np.asarray(gimg).astype(np.float64)[..., None] / 255
            img = img * (1 - 0.6 * sh)
        zbuf = np.full((size, size), np.inf)
        for scr, u0, v0, tw, th, nw in faces:
            A = scr[0, :2] * k + [cx, cyy]
            B = scr[1, :2] * k + [cx, cyy]
            Cc = scr[2, :2] * k + [cx, cyy]
            e1, e2 = B - A, Cc - A
            det = e1[0] * e2[1] - e1[1] * e2[0]
            if abs(det) < 1e-9:
                continue
            xs = [A[0], B[0], Cc[0], B[0] + e2[0]]
            ys = [A[1], B[1], Cc[1], B[1] + e2[1]]
            x0, x1 = max(0, int(math.floor(min(xs)))), min(size - 1, int(math.ceil(max(xs))))
            y0, y1 = max(0, int(math.floor(min(ys)))), min(size - 1, int(math.ceil(max(ys))))
            if x1 < x0 or y1 < y0:
                continue
            gy, gx = np.mgrid[y0:y1 + 1, x0:x1 + 1]
            px_ = gx + 0.5 - A[0]
            py_ = gy + 0.5 - A[1]
            al = (px_ * e2[1] - py_ * e2[0]) / det
            be = (e1[0] * py_ - e1[1] * px_) / det
            m = (al >= 0) & (al < 1) & (be >= 0) & (be < 1)
            if not m.any():
                continue
            z = scr[0, 2] + al * (scr[1, 2] - scr[0, 2]) + be * (scr[2, 2] - scr[0, 2])
            tu = np.clip((u0 + al * tw).astype(int), 0, tex.shape[1] - 1)
            tv = np.clip((v0 + be * th).astype(int), 0, tex.shape[0] - 1)
            texel = tex[tv, tu]
            m &= texel[..., 3] > 0.5
            m &= z < zbuf[gy, gx]
            if not m.any():
                continue
            lum = 0.55 + 0.45 * max(0.0, float(np.dot(nw, light)))
            if nw[1] < -0.5:
                lum *= 0.75
            col = texel[..., :3] * lum
            gt = gtex[tv, tu]
            col = np.where(gt[..., 3:4] > 0.5, gt[..., :3], col)
            sel = (gy[m], gx[m])
            img[sel] = col[m]
            zbuf[sel] = z[m]
        out = Image.fromarray((clamp01(img) * 255).astype(np.uint8), 'RGB')
        if path:
            out.save(path)
        return out


# ----------------------------------------------------------------------------- material helpers

def flat(col, glow=None):
    def f(ctx):
        return _col(C(col) if isinstance(col, str) else col, ctx.n), (None if glow is None else _col(C(glow) if isinstance(glow, str) else glow, ctx.n))
    return f


def shade_face(ctx, rgb, top=1.08, bottom=0.78, edge=0.86, grad=0.10):
    """Pixel-art finishing: lighter tops, darker undersides, a soft vertical gradient and a dark rim."""
    up = ctx.up()
    k = np.where(up > 0.5, top, np.where(up < -0.5, bottom, 1.0))
    if ctx.face not in ('top', 'bottom'):
        k = k * (1 + grad * 0.5 - grad * ctx.t / max(ctx.fh, 1e-6))
    e = ctx.edge()
    k = k * np.where(e < 1.0 / D, edge, 1.0)
    return rgb * np.asarray(k)[:, None]


# ----------------------------------------------------------------------------- patterns
# Each returns per-texel values for a face; materials combine them.

def stagger_cells(a, b, sw, sh, k=1.0):
    """Nearest centre on a staggered grid. Returns (d1, d2, ci, cj): distance to the nearest and
    second-nearest centres (in cell units) and the nearest cell's indices."""
    j0 = np.floor(b / sh).astype(np.int64)
    best = np.full(a.shape, np.inf)
    second = np.full(a.shape, np.inf)
    bi = np.zeros(a.shape, np.int64)
    bj = np.zeros(a.shape, np.int64)
    for dj in (-1, 0, 1, 2):
        j = j0 + dj
        off = (j % 2) * 0.5
        i0 = np.floor(a / sw - off).astype(np.int64)
        for di in (-1, 0, 1):
            i = i0 + di
            cx = (i + off + 0.5) * sw
            cy = (j + 0.5) * sh
            d = np.sqrt(((a - cx) / sw) ** 2 + (((b - cy) / sh) * k) ** 2)
            nb = d < best
            second = np.where(nb, best, np.minimum(second, d))
            best = np.where(nb, d, best)
            bi = np.where(nb, i, bi)
            bj = np.where(nb, j, bj)
    return best, second, bi, bj


def scale_field(a, b, sw, sh, over=1.45):
    """Imbricate scales: rows of half-ellipses hanging from their top edge, each row overlapping
    the next like roof tiles. Returns (dn, ci, cj): 0 at a scale's top centre, 1 on its rim."""
    j = np.floor(b / sh).astype(np.int64)
    best = np.full(a.shape, 9.0)
    bi = np.zeros(a.shape, np.int64)
    bj = np.zeros(a.shape, np.int64)
    for dj in (0, -1, -2):  # the row above is drawn over this one
        jj = j + dj
        off = (jj % 2) * 0.5
        i = np.floor(a / sw - off).astype(np.int64)
        for di in (-1, 0, 1):
            ii = i + di
            cx = (ii + off + 0.5) * sw
            cy = jj * sh
            dn = np.hypot((a - cx) / (sw * 0.5), (b - cy) / (sh * over))
            ok = (b >= cy) & (dn < 1.0)
            take = ok & ((dj < 0) | (dn < best)) if False else ok
            best = np.where(take, dn, best)
            bi = np.where(take, ii, bi)
            bj = np.where(take, jj, bj)
    return best, bi, bj


def m_scales(base, dark, light, sw=3.0, sh=2.0, seed=1, belly=None, belly_mask=None, belly_dark=None, glow=None, finish=True, over=1.45):
    B, Dk, Lt = C(base), C(dark), C(light)
    Be = C(belly) if belly else None
    BeD = C(belly_dark) if belly_dark else None

    def f(ctx):
        a, b = ctx.plane()
        dn, ci, cj = scale_field(a, b, sw, sh, over)
        v = cell_hash(ci, cj, seed)
        rgb = mix(Lt, B, smooth(0.0, 0.75, dn))
        rgb = rgb * (0.9 + 0.2 * v)[:, None]
        rgb = np.where((dn > 0.78)[:, None], mix(rgb, Dk, 0.8), rgb)
        if Be is not None and belly_mask is not None:
            m = _mask(belly_mask(ctx), ctx.n)
            if np.any(m):
                aa, bb = ctx.plane()
                along = bb if ctx.face not in ('top', 'bottom') else bb
                stripe = np.abs((along / 2.0) % 1.0 - 0.5) > 0.36
                brgb = _col(Be, ctx.n)
                if BeD is not None:
                    brgb = np.where(stripe[:, None], mix(brgb, BeD, 0.75), brgb)
                rgb = np.where(m[:, None], brgb, rgb)
        if finish:
            rgb = shade_face(ctx, rgb)
        return rgb, glow(ctx) if callable(glow) else None
    return f


def m_feathers(base, dark, light, fw=2.5, fh=4.0, seed=3, shaft=True, tip=None, shape=None, glow=None, axis=None, vary=0.25):
    B, Dk, Lt = C(base), C(dark), C(light)
    Tp = C(tip) if tip else None

    def f(ctx):
        a, b = ctx.plane()
        if axis is not None:
            a, b = axis(ctx)
        d1, d2, ci, cj = stagger_cells(a, b, fw, fh, k=1.0)
        cy = (cj + 0.5) * fh
        cx = (ci + 0.5 + (cj % 2) * 0.5) * fw
        along = clamp01((b - (cy - fh * 0.5)) / fh)  # 0 at feather root, 1 at tip
        v = cell_hash(ci, cj, seed)
        rgb = mix(Lt, B, smooth(0.0, 0.7, along))
        rgb = mix(rgb, Dk, smooth(0.65, 1.0, along) * 0.55)
        if Tp is not None:
            rgb = mix(rgb, Tp, smooth(0.55, 1.0, along) * 0.8)
        rgb = rgb * (1 - vary / 2 + vary * v)[:, None]
        if shaft:
            sh_ = (np.abs(a - cx) < 0.3) & (along > 0.15)
            rgb = np.where(sh_[:, None], mix(rgb, Lt, 0.45), rgb)
        rim = (d2 - d1) < 0.12
        rgb = np.where(rim[:, None], mix(rgb, Dk, 0.6), rgb)
        rgb = shade_face(ctx, rgb, edge=0.92)
        al = shape(ctx) if shape else None
        g = glow(ctx) if callable(glow) else None
        return (rgb, g, al)
    return f


def m_fur(base, dark, light, seed=5, sx=1.2, sy=0.35, glow=None, shape=None, contrast=1.0):
    B, Dk, Lt = C(base), C(dark), C(light)

    def f(ctx):
        a, b = ctx.plane()
        p = np.stack([a * sx, b * sy, (ctx.L[:, 0] + ctx.L[:, 2]) * 0.1], -1)
        n = fbm(p, 2.0, 3, seed)
        rgb = mix(B, Dk, (1 - smooth(0.25, 0.55, n)) * contrast)
        rgb = mix(rgb, Lt, smooth(0.6, 0.85, n) * 0.8 * contrast)
        rgb = shade_face(ctx, rgb)
        return rgb, (glow(ctx) if callable(glow) else None), (shape(ctx) if shape else None)
    return f


def m_stone(base, dark, light, cell=5.0, seed=7, glow_cracks=None, glow_amt=0.0, crack=0.14):
    B, Dk, Lt = C(base), C(dark), C(light)
    G = C(glow_cracks) if glow_cracks else None

    def f(ctx):
        a, b = ctx.plane()
        d1, d2, ci, cj = stagger_cells(a + 0.37 * cell * np.sin(b * 0.7), b, cell, cell * 0.8, k=1.0)
        v = cell_hash(ci, cj, seed)
        n = fbm(ctx.L * 1.0, 1.6, 2, seed + 1)
        rgb = mix(B, Lt, (v * 0.5 + n * 0.5) ** 1.5 * 0.7)
        rgb = mix(rgb, Dk, smooth(0.55, 0.95, 1 - n) * 0.25)
        cr = (d2 - d1) < crack
        rgb = np.where(cr[:, None], mix(rgb, Dk, 0.85), rgb)
        g = None
        if G is not None:
            gm = cr & (cell_hash(ci + 5, cj + 9, seed) < glow_amt)
            g = np.where(gm[:, None], G[None, :], 0.0)
        rgb = shade_face(ctx, rgb)
        return rgb, g
    return f


def m_warts(base, dark, light, wart=None, cell=2.5, seed=9, density=0.6, mottle=None, belly=None, belly_mask=None, glow=None):
    B, Dk, Lt = C(base), C(dark), C(light)
    W = C(wart) if wart else Lt
    M = C(mottle) if mottle else Dk
    Be = C(belly) if belly else None

    def f(ctx):
        a, b = ctx.plane()
        n = fbm(ctx.L, 3.0, 3, seed)
        rgb = mix(B, M, smooth(0.45, 0.75, n) * 0.6)
        if Be is not None and belly_mask is not None:
            m = _mask(belly_mask(ctx), ctx.n)
            rgb = np.where(m[:, None], mix(Be, B, smooth(0.5, 0.8, n) * 0.3), rgb)
        i = np.floor(a / cell)
        j = np.floor(b / cell)
        best = np.full(a.shape, 9.0)
        rad = np.zeros(a.shape)
        dxb = np.zeros(a.shape)
        dyb = np.zeros(a.shape)
        for di in (-1, 0, 1):
            for dj in (-1, 0, 1):
                ii, jj = i + di, j + dj
                h1 = cell_hash(ii.astype(np.int64), jj.astype(np.int64), seed)
                h2 = cell_hash(ii.astype(np.int64), jj.astype(np.int64), seed + 1)
                h3 = cell_hash(ii.astype(np.int64), jj.astype(np.int64), seed + 2)
                cx = (ii + 0.2 + 0.6 * h1) * cell
                cy = (jj + 0.2 + 0.6 * h2) * cell
                r = (0.35 + 0.45 * h3) * cell * 0.55
                alive = h3 < density
                dx, dy = a - cx, b - cy
                d = np.sqrt(dx * dx + dy * dy) / np.maximum(r, 1e-6)
                take = alive & (d < best)
                best = np.where(take, d, best)
                dxb = np.where(take, dx / np.maximum(r, 1e-6), dxb)
                dyb = np.where(take, dy / np.maximum(r, 1e-6), dyb)
        inside = best < 1.0
        hl = clamp01(-(dxb + dyb) * 0.7)
        wart_rgb = mix(W, Lt, hl * 0.6)
        wart_rgb = mix(wart_rgb, Dk, clamp01(dyb) * 0.4)
        rgb = np.where(inside[:, None], wart_rgb, rgb)
        ring = (best >= 1.0) & (best < 1.35)
        rgb = np.where(ring[:, None], mix(rgb, Dk, 0.45), rgb)
        rgb = shade_face(ctx, rgb)
        return rgb, (glow(ctx) if callable(glow) else None)
    return f


def m_plates(base, dark, light, pw=4.0, ph=3.0, seed=11, rivet=None, glow_seam=None, seam=0.5, offset=True, glow_amt=1.0, noise=0.12):
    B, Dk, Lt = C(base), C(dark), C(light)
    Rv = C(rivet) if rivet else Lt
    G = C(glow_seam) if glow_seam else None

    def f(ctx):
        a, b = ctx.plane()
        j = np.floor(b / ph)
        aa = a + (j % 2) * pw * 0.5 if offset else a
        i = np.floor(aa / pw)
        fa = aa / pw - i
        fb = b / ph - j
        v = cell_hash(i.astype(np.int64), j.astype(np.int64), seed)
        n = fbm(ctx.L * 2.0, 1.5, 2, seed)
        rgb = mix(B, Lt, v * 0.2)
        rgb = rgb * (1 - noise / 2 + noise * n)[:, None]
        ex = np.minimum(fa, 1 - fa) * pw
        ey = np.minimum(fb, 1 - fb) * ph
        e = np.minimum(ex, ey)
        hi = ((fa * pw < seam + 0.5) | (fb * ph < seam + 0.5)) & (e < seam + 0.5)
        lo = ((fa * pw > pw - seam - 0.5) | (fb * ph > ph - seam - 0.5)) & (e < seam + 0.5)
        rgb = np.where(hi[:, None], mix(rgb, Lt, 0.45), rgb)
        rgb = np.where(lo[:, None], mix(rgb, Dk, 0.55), rgb)
        gap = e < 0.5 / D + 0.01
        rgb = np.where(gap[:, None], mix(rgb, Dk, 0.8), rgb)
        if rivet:
            rv = ((np.abs(fa * pw - 1.0) < 0.5) | (np.abs(fa * pw - (pw - 1.0)) < 0.5)) & (np.abs(fb * ph - 1.0) < 0.5)
            rgb = np.where(rv[:, None], Rv[None, :], rgb)
        g = None
        if G is not None:
            gm = gap & (cell_hash(i.astype(np.int64), j.astype(np.int64), seed + 3) < glow_amt)
            g = np.where(gm[:, None], G[None, :], 0.0)
        rgb = shade_face(ctx, rgb)
        return rgb, g
    return f


def m_metal(base, dark, light, seed=14, axis=1, bands=0.0):
    """Polished metal or horn: a smooth gradient along an axis with a bright streak."""
    B, Dk, Lt = C(base), C(dark), C(light)

    def f(ctx):
        a, b = ctx.plane()
        t = (ctx.t / max(ctx.fh, 1e-6)) if ctx.face not in ('top', 'bottom') else np.full(ctx.n, 0.3)
        s_ = ctx.s / max(ctx.fw, 1e-6)
        rgb = mix(Lt, B, smooth(0.0, 0.6, s_))
        rgb = mix(rgb, Dk, smooth(0.55, 1.0, s_) * 0.7)
        if bands:
            rgb = rgb * (1 - 0.18 * (np.floor(ctx.L[:, axis] / bands) % 2))[:, None]
        rgb = shade_face(ctx, rgb, edge=0.9)
        return rgb, None
    return f


def m_robe(base, dark, light, period=3.0, seed=13, trim=None, trim_mask=None, glow=None, shape=None):
    B, Dk, Lt = C(base), C(dark), C(light)
    Tr = C(trim) if trim else None

    def f(ctx):
        a, b = ctx.plane()
        n = fbm(np.stack([a * 0.6, b * 0.15, ctx.L[:, 0] * 0.0], -1), 2.0, 2, seed)
        w = np.sin(a * 2 * math.pi / period + n * 3.0)
        rgb = mix(B, Lt, clamp01(w) * 0.45)
        rgb = mix(rgb, Dk, clamp01(-w) * 0.45)
        if Tr is not None and trim_mask is not None:
            m = _mask(trim_mask(ctx), ctx.n)
            rgb = np.where(m[:, None], _col(Tr, ctx.n) * (0.85 + 0.3 * n)[:, None], rgb)
        rgb = shade_face(ctx, rgb, grad=0.18)
        return rgb, (glow(ctx) if callable(glow) else None), (shape(ctx) if shape else None)
    return f


def ramp(stops, t):
    """Colour ramp: stops = [(pos, '#hex'), ...]."""
    t = np.asarray(t, dtype=np.float64)
    out = np.zeros(t.shape + (3,))
    ps = [s[0] for s in stops]
    cs = [C(s[1]) for s in stops]
    for i in range(len(stops) - 1):
        lo, hi = ps[i], ps[i + 1]
        m = (t >= lo) & (t <= hi) if i == 0 else (t > lo) & (t <= hi)
        k = clamp01((t - lo) / max(hi - lo, 1e-6))
        out = np.where(m[..., None], mix(cs[i], cs[i + 1], k), out)
    out = np.where((t < ps[0])[..., None], cs[0], out)
    out = np.where((t > ps[-1])[..., None], cs[-1], out)
    return out


def m_flame(stops, y_top, y_bottom, seed=17, shape=None, glow=True, flicker=0.35, design=False):
    """Flame colours by height (hot at the bottom), fully emissive."""

    def f(ctx):
        yy = ctx.L[:, 1] if design else ctx.P[:, 1]
        h = clamp01((yy - y_top) / (y_bottom - y_top))  # 0 at the tips, 1 at the base
        n = fbm(ctx.L * np.array([1.0, 0.5, 1.0]), 2.0, 3, seed)
        t = clamp01(h + (n - 0.5) * flicker)
        rgb = ramp(stops, t)
        al = shape(ctx) if shape else None
        return rgb, (rgb if glow else None), al
    return f


def m_void(base, nebula, star, seed=19, density=0.06, glow_nebula=0.0):
    B, Nb, St = C(base), C(nebula), C(star)

    def f(ctx):
        n = fbm(ctx.L, 3.0, 3, seed)
        rgb = mix(B, Nb, smooth(0.45, 0.85, n))
        h = _hash(np.floor(ctx.L[:, 0] * D).astype(np.int64), np.floor(ctx.L[:, 1] * D).astype(np.int64), np.floor(ctx.L[:, 2] * D).astype(np.int64), seed)
        st = h < density
        rgb = np.where(st[:, None], St[None, :], rgb)
        g = np.where(st[:, None], St[None, :], 0.0)
        if glow_nebula > 0:
            gn = smooth(0.6, 0.9, n) * glow_nebula
            g = np.where((gn > 0.35)[:, None] & ~st[:, None], rgb, g)
        return rgb, g
    return f


# ----------------------------------------------------------------------------- decals

def sphere_decal(center, r, col, glow=False, ring=None, ring_w=0.6, pupil=None, pupil_r=0.0, pupil_shape='round', faces=None, hl=None):
    """Paints texels within r of a point (eyes, gems, spots). Optional dark ring, pupil and highlight."""
    c0 = np.array(center, dtype=np.float64)
    Cc = C(col)
    Rg = C(ring) if ring else None
    Pu = C(pupil) if pupil else None
    Hl = C(hl) if hl else None

    def fn(ctx, rgb, g, a):
        if faces is not None and ctx.face not in faces:
            return None
        d = np.linalg.norm(ctx.L - c0, axis=1)
        m = d < r
        if Rg is not None:
            mr = (d >= r) & (d < r + ring_w)
            rgb = np.where(mr[:, None], Rg[None, :], rgb)
        if not m.any():
            return rgb, g, a
        rgb = np.where(m[:, None], Cc[None, :], rgb)
        if glow:
            g = g.copy()
            g[m, :3] = Cc
            g[m, 3] = 1.0
        if Pu is not None:
            if pupil_shape == 'slit':
                pm = m & (np.abs(ctx.L[:, 0 if ctx.face in ('front', 'back') else 2] - c0[0 if ctx.face in ('front', 'back') else 2]) < pupil_r)
            else:
                pm = d < pupil_r
            rgb = np.where(pm[:, None], Pu[None, :], rgb)
            if glow:
                g[pm, :3] = Pu
                g[pm, 3] = 0.0
        if Hl is not None:
            hm = m & (ctx.L[:, 1] < c0[1] - r * 0.35) & (np.abs(ctx.L[:, 0] - c0[0]) + np.abs(ctx.L[:, 2] - c0[2]) < r * 0.9)
            rgb = np.where(hm[:, None], Hl[None, :], rgb)
            if glow:
                g[hm, :3] = Hl
                g[hm, 3] = 1.0
        return rgb, g, a
    return fn


def box_decal(lo, hi, col, glow=False, faces=None, alpha=None):
    lo = np.array(lo, dtype=np.float64)
    hi = np.array(hi, dtype=np.float64)
    Cc = C(col) if col is not None else None

    def fn(ctx, rgb, g, a):
        if faces is not None and ctx.face not in faces:
            return None
        m = np.all((ctx.L >= lo - 1e-6) & (ctx.L <= hi + 1e-6), axis=1)
        if not m.any():
            return None
        if Cc is not None:
            rgb = np.where(m[:, None], Cc[None, :], rgb)
        if glow:
            g = g.copy()
            g[m, :3] = Cc
            g[m, 3] = 1.0
        if alpha is not None:
            a = np.where(m, alpha, a)
        return rgb, g, a
    return fn


def fn_decal(test, col=None, glow=False, colfn=None, faces=None):
    """Paints texels where test(ctx) is true; colour fixed or from colfn(ctx)."""

    def fn(ctx, rgb, g, a):
        if faces is not None and ctx.face not in faces:
            return None
        m = _mask(test(ctx), ctx.n)
        if not m.any():
            return None
        cc = colfn(ctx) if colfn else _col(C(col), ctx.n)
        rgb = np.where(m[:, None], cc, rgb)
        if glow:
            g = g.copy()
            g[m, :3] = cc[m]
            g[m, 3] = 1.0
        return rgb, g, a
    return fn


def pick(mask_fn, mat_a, mat_b):
    """Material that uses mat_a where mask_fn(ctx) holds and mat_b elsewhere."""

    def f(ctx):
        m = _mask(mask_fn(ctx), ctx.n)
        ra = mat_a(ctx) if m.any() else None
        rb = mat_b(ctx) if (~m).any() else None
        if ra is None:
            return rb
        if rb is None:
            return ra

        def parts(r):
            rgb = _col(r[0], ctx.n)
            g = r[1]
            al = r[2] if len(r) > 2 else None
            if g is not None:
                g = np.asarray(g, dtype=np.float64)
                if g.ndim == 1:
                    g = _col(g, ctx.n)
            return rgb, g, al
        a_rgb, a_g, a_al = parts(ra)
        b_rgb, b_g, b_al = parts(rb)
        rgb = np.where(m[:, None], a_rgb, b_rgb)
        if a_g is None and b_g is None:
            g = None
        else:
            za = a_g if a_g is not None else np.zeros((ctx.n, 3))
            zb = b_g if b_g is not None else np.zeros((ctx.n, 3))
            if za.shape[1] != zb.shape[1]:
                za = za[:, :3]
                zb = zb[:, :3]
            g = np.where(m[:, None], za, zb)
        if a_al is None and b_al is None:
            al = None
        else:
            aa = np.ones(ctx.n) if a_al is None else np.asarray(a_al, dtype=np.float64)
            bb = np.ones(ctx.n) if b_al is None else np.asarray(b_al, dtype=np.float64)
            al = np.where(m, aa, bb)
        return rgb, g, al
    return f


def with_alpha(mat, shape_fn):
    """Cut a material's outline with shape_fn(ctx) -> bool (only on faces where it returns an array)."""

    def f(ctx):
        r = mat(ctx)
        rgb, g = r[0], r[1]
        al = r[2] if len(r) > 2 and r[2] is not None else np.ones(ctx.n)
        s = shape_fn(ctx)
        if s is not None:
            al = np.minimum(al, _mask(s, ctx.n).astype(float))
        return rgb, g, al
    return f


def with_glow(mat, test_fn, col=None, colfn=None):
    """Make texels where test_fn(ctx) holds emissive (their own colour, or col)."""

    def f(ctx):
        r = mat(ctx)
        rgb = _col(r[0], ctx.n)
        al = r[2] if len(r) > 2 else None
        g = np.zeros((ctx.n, 3)) if r[1] is None else np.asarray(r[1], dtype=np.float64)[:, :3].copy()
        m = _mask(test_fn(ctx), ctx.n)
        if m.any():
            cc = colfn(ctx) if colfn else (rgb if col is None else _col(C(col), ctx.n))
            g = np.where(m[:, None], cc, g)
            rgb = np.where(m[:, None], cc, rgb)
        return rgb, g, al
    return f


def tri(x):
    """Triangle wave in [0,1] with period 1."""
    f = x - np.floor(x)
    return 1 - np.abs(2 * f - 1)
