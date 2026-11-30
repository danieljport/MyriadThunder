import numpy as np, cv2
from PIL import Image
up=Image.open('peak_x4_6b.png')
base=up.resize((3840,2160),Image.LANCZOS); base.save('base4k.png')
small=np.asarray(base.resize((1920,1080),Image.LANCZOS))
bgr=cv2.cvtColor(small,cv2.COLOR_RGB2BGR)
hsv=cv2.cvtColor(bgr,cv2.COLOR_BGR2HSV).astype(np.float32); H=hsv[...,0]*2; S=hsv[...,1]/255; V=hsv[...,2]/255
r,g,b=[small[...,i].astype(np.float32)/255 for i in range(3)]
green=(g>=b*0.98)&(g>r*0.9)          # green/teal dominance
purple=(b>g*1.12)&(r>g*1.0)
dark=V<0.24
h,w=V.shape
yy,xx=np.mgrid[0:h,0:w]; X=xx/w; Y=yy/h
# geometric priors: where fg may exist
zone=np.zeros((h,w),bool)
zone|=(X<0.24)&(Y<0.42)       # left canopy
zone|=(X<0.075)               # left trunk
zone|=(X>0.54)&(Y<0.40)       # right canopy
zone|=(X>0.86)                # right side
zone|=(Y>0.66)                # platform
sure_fg=zone&((dark&~purple)|(green&(V<0.5)&(S>0.12)))
sure_fg|=(Y>0.80)
sure_bg=~zone
sure_bg|=(V>0.62)&(S<0.35)&(Y<0.78)&(Y>0.4)   # bright clouds
gc=np.full((h,w),cv2.GC_PR_BGD,np.uint8)
gc[zone]=cv2.GC_PR_BGD
gc[sure_fg]=cv2.GC_FGD
gc[zone&~sure_fg&(V<0.3)]=cv2.GC_PR_FGD
gc[sure_bg]=cv2.GC_BGD
vis=small.copy(); vis[sure_fg]=(vis[sure_fg]*0.4+np.array([0,255,0])*0.6).astype(np.uint8); vis[sure_bg]=(vis[sure_bg]*0.6+np.array([255,0,0])*0.4).astype(np.uint8)
Image.fromarray(vis).resize((1600,900)).save('seed.jpg',quality=85)
np.save('gc_init.npy',gc)
