# Loading animation art (Fable, 2.4.14)

These scripts made the pictures in `src/main/resources/assets/myriadthunder/loading/` and the reference video. They are **not** run by `tools/resources.py`: the upscale needs PyTorch and about twenty minutes of CPU, so the pictures are kept in the tree and only remade when the art changes.

The game draws the scene live from these layers (`client/loading/ThunderBackdrop.java`). `preview.py` is the same arithmetic in Python: change one, change the other.

## What is needed

- Python 3 with `numpy`, `pillow`, `opencv-python-headless`, `torch` (CPU is enough).
- A folder of inputs, named by `MT_LOADING_ART` (default `/home/user/art`):
  - `w/RealESRGAN_x4plus_anime_6B.pth` (Real-ESRGAN anime model, from the Real-ESRGAN releases on GitHub),
  - `fonts/Cinzel[wght].ttf` (Cinzel, SIL Open Font Licence, from the google/fonts repository),
  - `merged/library/pose_m_seated.webp` and `pose_f_seated.webp` (from `myriad-thunder-all-images.zip` in the Library),
  - the key art `higgsfield_sheets/hf_20261023_104326_c96c4abf-6e11-45a5-b1e9-5370c28ee9d5.png` (the thunder peak, 2048x1152, from the Higgsfield sheets zips in the Library).

## Order (run in an empty work folder; every script reads and writes there)

| Step | Script | Makes |
| --- | --- | --- |
| 1 | `upscale6b.py <key art> peak_x4_6b.png` | the key art four times larger |
| 2 | `layers1.py` | `base4k.png` (3840x2160) and the first guess at the foreground |
| 3 | `layers2.py` | the foreground mask (GrabCut; platform, pines, near rocks) |
| 4 | `layers3.py` | soft alpha, foreground colour bled outwards, the sky repainted behind the foreground |
| 5 | `layers4.py` | the calm sky: the bolt found and painted out, the night grade |
| 6 | `export_layers.py` | `out/bg_calm.jpg`, `bg_strike.jpg`, `fg.jpg`, `fg_a.png` |
| 7 | `sprites.py` | fog tiles, glow, mote, leaf, vignette, the two side bolts, the title |
| 8 | `cult.py` | the two seated cultivators, twice the size of the library cuts |
| 9 | `pack.py <mod root>` | splits the cultivators into JPEG and alpha, copies `out/` into the mod |

## Preview

`python3 preview.py 1920 1080 stills 0.45,1.21,3.4,8.3` writes stills to `stills/`; `python3 preview.py 3840 2160 video 30 16 0 1` writes frames to `frames/` (then `ffmpeg -framerate 30 -i frames/f%05d.png -c:v libx264 -crf 17 -pix_fmt yuv420p out.mp4`). The last two numbers split the frames over several processes (part, parts).

## The picture in the game

Scene space is 3840x2160, fitted to cover the window. Layers from the back: calm sky, the lit sky (by the strike), cloud shadows, sheet lightning, two side bolts, far mist, the foreground, the seated cultivator with a gold breath, near mist, leaves, qi motes, the flash, the vignette, the title. The times of the strikes are in `ThunderBackdrop` (`MAIN`, `SIDE_A`, `SIDE_B`, `SHEET_1`, `SHEET_2`) and repeat only after many minutes.
