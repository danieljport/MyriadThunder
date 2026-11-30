import numpy as np, cv2
from PIL import Image
base=Image.open('base4k.png')
small=np.asarray(base.resize((1920,1080),Image.LANCZOS))
bgr=cv2.cvtColor(small,cv2.COLOR_RGB2BGR)
hsv=cv2.cvtColor(bgr,cv2.COLOR_BGR2HSV).astype(np.float32); S=hsv[...,1]/255; V=hsv[...,2]/255
r,g,b=[small[...,i].astype(np.float32)/255 for i in range(3)]
green=(g>=b*0.98)&(g>r*0.9)
purple=(b>g*1.12)&(r>g*1.0)
dark=V<0.24
h,w=V.shape
yy,xx=np.mgrid[0:h,0:w]; X=xx/w; Y=yy/h
edge=0.702+((X-0.5)/0.5)**2*0.075      # platform top edge estimate (fraction of height)
zone=np.zeros((h,w),bool)
zone|=(X<0.30)&(Y<0.42)
zone|=(X<0.075)&(Y<0.5)
zone|=(X<0.052)
zone|=(X>0.54)&(Y<0.40)
zone|=(X>0.86)
zone|=(Y>edge-0.035)
zone|=(X<0.15)&(Y>0.66)
zone|=(X<0.145)&(Y>0.49)
sure_fg=zone&((dark&~purple)|(green&(V<0.5)&(S>0.12)))
sure_fg|=(Y>edge+0.03)
sure_fg|=(Y>0.697)&(S>0.10)&(X>0.1)&(X<0.9)
sure_bg=~zone
sure_bg|=(V>0.62)&(S<0.35)&(Y<edge-0.01)&(Y>0.4)
gc=np.full((h,w),cv2.GC_PR_BGD,np.uint8)
gc[zone&~sure_fg&(V<0.3)]=cv2.GC_PR_FGD
gc[sure_fg]=cv2.GC_FGD
gc[sure_bg]=cv2.GC_BGD
bgd=np.zeros((1,65),np.float64); fgd=np.zeros((1,65),np.float64)
cv2.grabCut(bgr,gc,None,bgd,fgd,4,cv2.GC_INIT_WITH_MASK)
m=((gc==cv2.GC_FGD)|(gc==cv2.GC_PR_FGD)).astype(np.uint8)
# remove specks
n,lab,st,_=cv2.connectedComponentsWithStats(m,8)
for i in range(1,n):
    if st[i,cv2.CC_STAT_AREA]<60: m[lab==i]=0
inv=1-m
n,lab,st,_=cv2.connectedComponentsWithStats(inv,8)
for i in range(1,n):
    if st[i,cv2.CC_STAT_AREA]<40: m[lab==i]=1
np.save('fg_small.npy',m)
vis=small.copy().astype(np.float32); vis[m==0]=vis[m==0]*0.25+np.array([255,0,255])*0.75
Image.fromarray(vis.astype(np.uint8)).save('fgvis.jpg',quality=88)
