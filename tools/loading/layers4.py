import numpy as np, cv2
from PIL import Image
bg=np.load('bg4k.npy'); alpha=np.load('alpha4k.npy')
Hh,Ww,_=bg.shape
yy,xx=np.mgrid[0:Hh,0:Ww]; Y=(yy/Hh).astype(np.float32); X=(xx/Ww).astype(np.float32)
lum=cv2.cvtColor(bg,cv2.COLOR_RGB2GRAY)
k=lambda n: cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(n,n))
th31=lum-cv2.morphologyEx(lum,cv2.MORPH_OPEN,k(31))
th91=lum-cv2.morphologyEx(lum,cv2.MORPH_OPEN,k(91))
region=(Y<0.62)&(X>0.22)&(X<0.70)
trunk=(th91>0.14)&(lum>0.62)&(X>0.40)&(X<0.56)&(Y<0.45)
strict=(Y>0.375)|((Y>0.19)&(np.abs(X-0.443)<0.035+(Y-0.19)*0.36))
sm=(th31>0.085)&(lum>0.64)
strong=(((th31>0.10)|trunk)&region&(~strict|sm)).astype(np.uint8)
weak=((((th31>0.03)&~strict)|(sm&strict)|trunk)&region).astype(np.uint8)
n,lab=cv2.connectedComponents(weak,connectivity=8)
keep=np.unique(lab[strong>0]); keepm=np.isin(lab,keep[keep>0])
n2,lab2,st,_=cv2.connectedComponentsWithStats(keepm.astype(np.uint8),8)
bm=np.zeros_like(strong)
for i in range(1,n2):
    if st[i,cv2.CC_STAT_AREA]>=300: bm[lab2==i]=1
Image.fromarray(bm*255).resize((1600,900)).save('v_boltmask.png')
bm=cv2.dilate(bm,cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(13,13)))
print('bolt px',bm.sum())
u8=(bg*255).astype(np.uint8)
half=cv2.resize(u8,(Ww//2,Hh//2),interpolation=cv2.INTER_AREA); bmh=cv2.resize(bm,(Ww//2,Hh//2),interpolation=cv2.INTER_NEAREST)
inp=cv2.inpaint(half,bmh,7,cv2.INPAINT_TELEA)
inp=cv2.resize(inp,(Ww,Hh),interpolation=cv2.INTER_CUBIC).astype(np.float32)/255
bf=cv2.GaussianBlur(bm.astype(np.float32),(0,0),2.5)[...,None]
nob=bg*(1-bf)+inp*bf
# --- calm grade: flatten the bolt glow, pull to indigo night
l2=cv2.cvtColor(nob,cv2.COLOR_RGB2GRAY)
low=cv2.GaussianBlur(l2,(0,0),110)
T=0.30
gain=np.clip(T/np.maximum(low,1e-3),0.50,1.0)
sky=np.clip((0.50-Y)/0.10,0,1)         # 1 in sky, 0 below horizon
gain=1-(1-gain)*np.clip(sky+0.35,0,1)
calm=nob*gain[...,None]
calm=calm*np.array([0.66,0.66,0.82],np.float32)        # overall night multiply, bluish
# slight contrast curve to keep cloud highlights soft
calm=np.clip(calm,0,1)**1.05
np.save('calm4k.npy',calm.astype(np.float32)); np.save('boltmask.npy',bm)
sv=lambda arr,name: Image.fromarray((np.clip(arr,0,1)*255+0.5).astype(np.uint8)).resize((1600,900),Image.LANCZOS).save(name,quality=88)
sv(nob,'v_nobolt.jpg'); sv(calm,'v_calm.jpg')
fg=np.load('fgcol4k.npy'); a=alpha[...,None]
sv(calm*(1-a)+fg*0.55*np.array([0.85,0.85,1.0])*a,'v_calm_comp.jpg')
