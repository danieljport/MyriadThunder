import os as _os
ART=_os.environ.get('MT_LOADING_ART','/home/user/art')  # see README.md
import sys, torch, numpy as np, time
from torch import nn
import torch.nn.functional as F
from PIL import Image
class RDB(nn.Module):
    def __init__(s,nf=64,gc=32):
        super().__init__()
        s.conv1=nn.Conv2d(nf,gc,3,1,1); s.conv2=nn.Conv2d(nf+gc,gc,3,1,1); s.conv3=nn.Conv2d(nf+2*gc,gc,3,1,1); s.conv4=nn.Conv2d(nf+3*gc,gc,3,1,1); s.conv5=nn.Conv2d(nf+4*gc,nf,3,1,1); s.l=nn.LeakyReLU(0.2,True)
    def forward(s,x):
        x1=s.l(s.conv1(x)); x2=s.l(s.conv2(torch.cat((x,x1),1))); x3=s.l(s.conv3(torch.cat((x,x1,x2),1))); x4=s.l(s.conv4(torch.cat((x,x1,x2,x3),1))); x5=s.conv5(torch.cat((x,x1,x2,x3,x4),1)); return x5*0.2+x
class RRDB(nn.Module):
    def __init__(s): super().__init__(); s.rdb1=RDB(); s.rdb2=RDB(); s.rdb3=RDB()
    def forward(s,x): return s.rdb3(s.rdb2(s.rdb1(x)))*0.2+x
class Net(nn.Module):
    def __init__(s,nb=6,nf=64):
        super().__init__()
        s.conv_first=nn.Conv2d(3,nf,3,1,1); s.body=nn.Sequential(*[RRDB() for _ in range(nb)]); s.conv_body=nn.Conv2d(nf,nf,3,1,1)
        s.conv_up1=nn.Conv2d(nf,nf,3,1,1); s.conv_up2=nn.Conv2d(nf,nf,3,1,1); s.conv_hr=nn.Conv2d(nf,nf,3,1,1); s.conv_last=nn.Conv2d(nf,3,3,1,1); s.l=nn.LeakyReLU(0.2,True)
    def forward(s,x):
        f=s.conv_first(x); f=f+s.conv_body(s.body(f))
        f=s.l(s.conv_up1(F.interpolate(f,scale_factor=2,mode='nearest'))); f=s.l(s.conv_up2(F.interpolate(f,scale_factor=2,mode='nearest')))
        return s.conv_last(s.l(s.conv_hr(f)))
src,dst=sys.argv[1],sys.argv[2]
m=Net(); sd=torch.load(ART+'/w/RealESRGAN_x4plus_anime_6B.pth',map_location='cpu'); sd=sd.get('params_ema',sd.get('params',sd)); m.load_state_dict(sd); m.eval()
im=np.asarray(Image.open(src).convert('RGB')).astype(np.float32)/255
H,W,_=im.shape; out=np.zeros((H*4,W*4,3),np.float32); T=256; P=16
t0=time.time()
with torch.no_grad():
    for y in range(0,H,T):
        for x in range(0,W,T):
            y0,x0=max(0,y-P),max(0,x-P); y1,x1=min(H,y+T+P),min(W,x+T+P)
            t=torch.from_numpy(im[y0:y1,x0:x1].copy()).permute(2,0,1)[None]
            o=m(t)[0].permute(1,2,0).clamp(0,1).numpy()
            oy,ox=(y-y0)*4,(x-x0)*4; h=(min(H,y+T)-y)*4; w=(min(W,x+T)-x)*4
            out[y*4:y*4+h,x*4:x*4+w]=o[oy:oy+h,ox:ox+w]
        print('row',y,time.time()-t0,flush=True)
Image.fromarray((out*255+0.5).astype(np.uint8)).save(dst)
