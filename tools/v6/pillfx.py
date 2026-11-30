#!/usr/bin/env python3
"""Convert the glowing-on-black pill frames to the effects framework's strips (textures/fx/pill_<row>.png, fx/strips-pills.json).

Usage: python3 -I tools/v6/pillfx.py <frames dir> <resources dir> [contact sheet path]
The contact sheet defaults to contact_pillfx_tinted.png beside the parent of the
resources dir's "files" folder (or the current directory).
"""
import json, os, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROWS = ["low", "mid", "high", "peak", "tempering"]
N = 6
KINDS = [("breakthrough", "FFF2C0"), ("qi", "7FE8D8"), ("enlightenment", "C9A8FF"),
         ("ward", "8EC8FF"), ("essence", "E0A060"), ("longevity", "9FE89A"),
         ("harmony", "F0F0F0"), ("attribute", "FFD27F"), ("martial", "FF7A50"),
         ("blood_essence", "E0303A")]
GAMMA = 0.8


def load_row(frames_dir, row):
    out = []
    for i in range(N):
        im = Image.open(os.path.join(frames_dir, f"pill_{row}_{i}.png")).convert("RGB")
        assert im.size == (32, 32), (row, i, im.size)
        out.append(np.asarray(im, dtype=np.float64).max(axis=2))
    return out


def convert_row(vs):
    vmax = max(v.max() for v in vs)
    res = []
    for v in vs:
        r = v / vmax
        a = np.rint(255 * r ** GAMMA).astype(np.int32)
        a[v <= 0] = 0
        rgb = np.rint(255 * (0.75 + 0.25 * r)).astype(np.uint8)
        # clear single stray pixels with alpha under 20
        pad = np.pad(a > 0, 1)
        nb = sum(np.roll(np.roll(pad, dy, 0), dx, 1)
                 for dy in (-1, 0, 1) for dx in (-1, 0, 1) if (dy, dx) != (0, 0))[1:-1, 1:-1]
        a[(a > 0) & (a < 20) & (nb == 0)] = 0
        rgba = np.dstack([rgb, rgb, rgb, a.astype(np.uint8)])
        rgba[a == 0, :3] = 255
        res.append(rgba.astype(np.uint8))
    return res


def font(size):
    for p in ("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",):
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default()


def main():
    frames_dir, res_dir = sys.argv[1], sys.argv[2]
    sheet_path = sys.argv[3] if len(sys.argv) > 3 else "contact_pillfx_tinted.png"
    # 2.5.1.15 on the effects framework (F5): one strip a row, grey light on black for additive blending, tinted in game
    tex_dir = os.path.join(res_dir, "assets/myriadthunder/textures/fx")
    fx_dir = os.path.join(res_dir, "assets/myriadthunder/fx")
    os.makedirs(tex_dir, exist_ok=True)
    os.makedirs(fx_dir, exist_ok=True)
    data = {}
    strips = {}
    for row in ROWS:
        frames = convert_row(load_row(frames_dir, row))
        data[row] = frames
        strip = np.zeros((32, 32 * N, 3), np.uint8)
        for i, f in enumerate(frames):
            a = f[..., 3:4].astype(np.float64) / 255
            strip[:, 32 * i:32 * (i + 1)] = np.rint(f[..., :3] * a).astype(np.uint8)
        Image.fromarray(strip, "RGB").save(os.path.join(tex_dir, f"pill_{row}.png"))
        strips[f"pill_{row}"] = {"blend": "add", "box": [0.0, 0.0, 1.0, 1.0], "n": N, "px": 32}
        al = np.stack([f[..., 3] for f in frames])
        print(f"{row}: alpha {al.min()}..{al.max()}, nonzero min {al[al > 0].min()}")
    with open(os.path.join(fx_dir, "strips-pills.json"), "w") as fh:
        json.dump(strips, fh, indent=1)
        fh.write("\n")

    # contact sheet: columns = kinds, rows = pill rows; cell = 3x2 grid of frames at 4x
    S, BG = 4, (0x20, 0x20, 0x28)
    fw = 32 * S
    cw, ch = 3 * fw + 16, 2 * fw + 16
    lab = 34
    W, H = len(KINDS) * cw + 8, len(ROWS) * (ch + lab) + 8
    sheet = Image.new("RGB", (W, H), (0x10, 0x10, 0x14))
    d = ImageDraw.Draw(sheet)
    f = font(18)
    for ci, (kind, hexc) in enumerate(KINDS):
        tint = np.array([int(hexc[j:j + 2], 16) for j in (0, 2, 4)]) / 255.0
        for ri, row in enumerate(ROWS):
            x0, y0 = 8 + ci * cw, 8 + ri * (ch + lab)
            d.text((x0, y0 + 4), f"{kind} / {row}", fill=(230, 230, 230), font=f)
            cell = Image.new("RGB", (3 * fw, 2 * fw), BG)
            for i, fr in enumerate(data[row]):
                a = fr[..., 3:4] / 255.0
                rgb = fr[..., :3] / 255.0 * tint
                comp = np.rint((BG and np.array(BG)) * (1 - a) + rgb * 255 * a).astype(np.uint8)
                im = Image.fromarray(comp, "RGB").resize((fw, fw), Image.NEAREST)
                cell.paste(im, ((i % 3) * fw, (i // 3) * fw))
            sheet.paste(cell, (x0, y0 + lab))
    sheet.save(sheet_path)
    print("sheet", sheet.size)


if __name__ == "__main__":
    main()
