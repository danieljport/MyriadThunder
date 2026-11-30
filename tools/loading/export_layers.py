import numpy as np
from PIL import Image
u8=lambda a:(np.clip(a,0,1)*255+0.5).astype(np.uint8)
calm=np.load('calm4k.npy'); strike=np.load('bg4k.npy'); fg=np.load('fgcol4k.npy'); al=np.load('alpha4k.npy')
Image.fromarray(u8(calm)).save('out/bg_calm.jpg',quality=91,subsampling=1,optimize=True)
Image.fromarray(u8(strike)).save('out/bg_strike.jpg',quality=91,subsampling=1,optimize=True)
# foreground colour only matters where alpha > 0: flatten the rest so the JPEG stays small
m=(al>0.003)[...,None]
flat=np.where(m,fg,np.array([0.12,0.11,0.15],np.float32))
Image.fromarray(u8(flat)).save('out/fg.jpg',quality=91,subsampling=1,optimize=True)
Image.fromarray(u8(al),'L').save('out/fg_a.png',optimize=True)
