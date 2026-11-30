import os as _os
ART=_os.environ.get('MT_LOADING_ART','/home/user/art')  # see README.md
import numpy as np, torch, sys
from PIL import Image
sys.argv=['x','a','b']
src=open('upscale6b.py').read().split("src,dst=sys.argv")[0]
exec(src)
m=Net(); sd=torch.load(ART+'/w/RealESRGAN_x4plus_anime_6B.pth',map_location='cpu'); sd=sd.get('params_ema',sd.get('params',sd)); m.load_state_dict(sd); m.eval()
for g in 'mf':
    im=Image.open(ART+f'/merged/library/pose_{g}_seated.webp').convert('RGBA'); w,h=im.size
    arr=np.asarray(im).astype(np.float32)/255; a=arr[...,3]
    # bleed colour under transparent pixels so the upscaler sees no hard black fringe
    rgb=arr[...,:3]*a[...,None]+np.array([0.5,0.42,0.3],np.float32)*(1-a[...,None])
    with torch.no_grad(): o=m(torch.from_numpy(rgb).permute(2,0,1)[None])[0].permute(1,2,0).clamp(0,1).numpy()
    big=Image.fromarray((o*255+0.5).astype(np.uint8)).resize((w*2,h*2),Image.LANCZOS)
    A=im.getchannel('A').resize((w*2,h*2),Image.LANCZOS)
    big.putalpha(A); big.save(f'out/cultivator_{g}.png',optimize=True); print(g,big.size)
