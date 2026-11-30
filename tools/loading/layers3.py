import numpy as np, cv2
from PIL import Image
base=np.asarray(Image.open('base4k.png')).astype(np.float32)/255     # 2160x3840x3
Hh,Ww,_=base.shape
m=np.load('fg_small.npy').astype(np.uint8)
h,w=m.shape
yy,xx=np.mgrid[0:h,0:w]; X=xx/w; Y=yy/h
band=(Y>0.68)
mc=cv2.morphologyEx(m,cv2.MORPH_CLOSE,cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(61,31)))
m=np.where(band,mc,m)
# ---------- alpha at 4K (guided filter on luminance)
a=cv2.resize(m.astype(np.float32),(Ww,Hh),interpolation=cv2.INTER_CUBIC).clip(0,1)
lum=cv2.cvtColor(base,cv2.COLOR_RGB2GRAY)
def guided(I,p,r,eps):
    k=(2*r+1,2*r+1); bf=lambda x: cv2.boxFilter(x,-1,k)
    mI=bf(I); mp=bf(p); cov=bf(I*p)-mI*mp; var=bf(I*I)-mI*mI
    A=cov/(var+eps); B=mp-A*mI
    return bf(A)*I+bf(B)
ag=guided(lum,a,6,2e-4).clip(0,1)
# keep guided result only in the edge band
ed=cv2.dilate(a,np.ones((13,13)))-cv2.erode(a,np.ones((13,13)))
alpha=np.where(ed>0.05,ag,a)
alpha=np.clip((alpha-0.08)/0.84,0,1)
alpha=cv2.GaussianBlur(alpha,(0,0),0.7)
# ---------- fg colour bleed (avoid sky halo)
wgt=(alpha>0.92).astype(np.float32)
num=base*wgt[...,None]; col=base.copy()
acc=num.copy(); den=wgt.copy()
for s in (2,4,8,16,32):
    n2=cv2.GaussianBlur(num,(0,0),s); d2=cv2.GaussianBlur(wgt,(0,0),s)
    fill=(den<1e-3)&(d2>1e-3)
    acc[fill]=(n2/np.maximum(d2,1e-6)[...,None])[fill]; den[fill]=1
fgcol=np.where((alpha>0.92)[...,None],base,np.where((den>0)[...,None],acc,base))
# ---------- bg with fg removed (inpaint at quarter res, composite under dilated mask)
hole=cv2.dilate((alpha>0.02).astype(np.uint8),cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(45,45)))
q=cv2.resize(base,(Ww//4,Hh//4),interpolation=cv2.INTER_AREA); hq=cv2.resize(hole,(Ww//4,Hh//4),interpolation=cv2.INTER_NEAREST)
hq=cv2.dilate(hq,np.ones((3,3),np.uint8))
qi=cv2.inpaint((q*255).astype(np.uint8),hq,8,cv2.INPAINT_TELEA).astype(np.float32)/255
qi=cv2.GaussianBlur(qi,(0,0),1.5)
fill=cv2.resize(qi,(Ww,Hh),interpolation=cv2.INTER_CUBIC)
hf=cv2.GaussianBlur(hole.astype(np.float32),(0,0),4)
hf=np.clip(hf*1.6,0,1)[...,None]
rng=np.random.default_rng(7); grain=(rng.normal(0,0.006,(Hh,Ww,1))).astype(np.float32)
bg=base*(1-hf)+(fill+grain)*hf
np.save('alpha4k.npy',alpha.astype(np.float32)); np.save('fgcol4k.npy',fgcol.astype(np.float32)); np.save('bg4k.npy',bg.astype(np.float32))
sv=lambda arr,name: Image.fromarray((np.clip(arr,0,1)*255+0.5).astype(np.uint8)).resize((1600,900),Image.LANCZOS).save(name,quality=88)
sv(bg,'v_bg.jpg')
chk=np.array([0.9,0.2,0.9],np.float32)
sv(fgcol*alpha[...,None]+chk*(1-alpha[...,None]),'v_fg.jpg')
# edge crop at full res
c=(fgcol*alpha[...,None]+chk*(1-alpha[...,None]))[120:920,180:1380]
Image.fromarray((c*255).astype(np.uint8)).save('v_fgcrop.jpg',quality=90)
