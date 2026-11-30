import os as _os
ART=_os.environ.get('MT_LOADING_ART','/home/user/art')  # see README.md
"""Sprites for the loading animation: fog tiles, glow, mote, leaf, bolts, vignette, title."""
import numpy as np, cv2, zlib
from PIL import Image, ImageDraw, ImageFont, ImageFilter
OUT='out/'
def rng(name): return np.random.default_rng(zlib.crc32(name.encode()))
def save_l(a,name): Image.fromarray((np.clip(a,0,1)*255+0.5).astype(np.uint8),'L').save(OUT+name,optimize=True)
def save_rgba(rgb,a,name):
    arr=np.dstack([np.clip(rgb,0,1),np.clip(a,0,1)[...,None]]); Image.fromarray((arr*255+0.5).astype(np.uint8),'RGBA').save(OUT+name,optimize=True)

# ---- tileable fbm noise (wraps in x)
def fbm(w,h,name,octs=6,base=4,ybase=2,gain=0.55):
    r=rng(name); out=np.zeros((h,w),np.float32); amp=1; tot=0
    for o in range(octs):
        gx=base*2**o; gy=max(1,ybase*2**o)
        g=r.random((gy+1,gx)).astype(np.float32)
        g=np.concatenate([g,g[:,:1]],axis=1)                    # wrap in x
        xs=np.linspace(0,gx,w,endpoint=False); ys=np.linspace(0,gy,h,endpoint=False)
        x0=xs.astype(int); y0=ys.astype(int); fx=xs-x0; fy=ys-y0
        fx=fx*fx*(3-2*fx); fy=fy*fy*(3-2*fy)
        a=g[y0][:,x0]; b=g[y0][:,x0+1]; c=g[y0+1][:,x0]; d=g[y0+1][:,x0+1]
        out+=amp*((a*(1-fx)+b*fx)*(1-fy)[:,None]+(c*(1-fx)+d*fx)*fy[:,None]); tot+=amp; amp*=gain
    return out/tot
def fog(name,w=2048,h=512,thr=0.46,soft=0.30):
    n=fbm(w,h,name)
    a=np.clip((n-thr)/soft,0,1); a=a*a*(3-2*a)
    y=np.linspace(0,1,h)[:,None]
    env=np.clip(np.sin(np.pi*y),0,1)**0.8                         # fades to nothing at top and bottom
    save_l(a*env,name+'.png')
fog('fog_a'); fog('fog_b',thr=0.50,soft=0.26)

# ---- soft glow and mote
def radial(n,p):
    y,x=np.mgrid[0:n,0:n]; d=np.hypot(x-(n-1)/2,y-(n-1)/2)/((n-1)/2); return np.clip(1-d,0,1)**p
save_l(radial(256,2.2),'glow.png')
m=radial(64,3.0)*0.9
y,x=np.mgrid[0:64,0:64]; cx=31.5
cross=np.exp(-((y-cx)**2)/1.2)*np.exp(-np.abs(x-cx)/9)+np.exp(-((x-cx)**2)/1.2)*np.exp(-np.abs(y-cx)/9)
save_l(np.clip(m+cross*0.32,0,1),'mote.png')
# vignette: alpha grows towards the corners
y,x=np.mgrid[0:256,0:256]; d=np.hypot((x-127.5)/127.5,(y-127.5)/127.5)/1.4142
save_l(np.clip((d-0.45)/0.55,0,1)**1.7,'vignette.png')

# ---- leaf
S=96; im=Image.new('L',(S*4,S*4),0); d=ImageDraw.Draw(im)
pts=[]
for i in range(41):
    t=i/40; xx=0.12+0.76*t; wdt=0.19*np.sin(np.pi*t)**0.8*(1-0.35*t); pts.append((xx,0.5-wdt))
for i in range(41):
    t=1-i/40; xx=0.12+0.76*t; wdt=0.19*np.sin(np.pi*t)**0.8*(1-0.35*t); pts.append((xx,0.5+wdt))
d.polygon([(px*S*4,py*S*4) for px,py in pts],fill=255)
a=np.asarray(im.resize((S,S),Image.LANCZOS)).astype(np.float32)/255
yy,xx=np.mgrid[0:S,0:S]
vein=np.exp(-((yy-S/2)**2)/2.0)
col=np.zeros((S,S,3),np.float32); col[...,0]=0.16+0.10*xx/S; col[...,1]=0.26+0.10*xx/S; col[...,2]=0.20
col=col*(1-0.35*vein[...,None])
save_rgba(col,a,'leaf.png')

# ---- lightning bolts (midpoint displacement with forks)
def bolt(name,w=640,h=1024,seed_forks=5):
    r=rng(name); SS=2
    core=np.zeros((h*SS,w*SS),np.float32)
    def path(p0,p1,disp,depth):
        pts=[p0,p1]
        for _ in range(depth):
            nxt=[pts[0]]
            for a,b in zip(pts[:-1],pts[1:]):
                mx=(a[0]+b[0])/2; my=(a[1]+b[1])/2; dx=b[0]-a[0]; dy=b[1]-a[1]; L=np.hypot(dx,dy)+1e-6
                off=(r.random()-0.5)*2*disp
                nxt+= [(mx-dy/L*off,my+dx/L*off),b]
            pts=nxt; disp*=0.54
        return pts
    def draw(pts,width,val):
        p=np.array([[x*SS,y*SS] for x,y in pts],np.float32)
        n=len(p)
        for i in range(n-1):
            wd=max(1,int(round(width*(1-0.55*i/n)*SS)))
            cv2.line(core,tuple(np.round(p[i]).astype(int)),tuple(np.round(p[i+1]).astype(int)),float(val),wd,cv2.LINE_AA)
    main=path((w*0.5+(r.random()-0.5)*w*0.2,h*0.02),(w*0.5+(r.random()-0.5)*w*0.35,h*0.97),w*0.16,7)
    draw(main,5.0,1.0)
    for f in range(seed_forks):
        i=int(len(main)*(0.12+0.7*r.random())); p0=main[i]
        ang=(r.random()-0.5)*1.9; ln=h*(0.14+0.24*r.random())
        p1=(p0[0]+np.sin(ang)*ln,p0[1]+np.cos(ang)*ln*0.9)
        br=path(p0,p1,ln*0.16,5); draw(br,2.2,0.8)
        if r.random()<0.7:
            j=int(len(br)*(0.3+0.5*r.random())); q0=br[j]; a2=ang+(r.random()-0.5)*1.4; l2=ln*0.45
            draw(path(q0,(q0[0]+np.sin(a2)*l2,q0[1]+np.cos(a2)*l2),l2*0.18,4),1.2,0.6)
    core=cv2.resize(core,(w,h),interpolation=cv2.INTER_AREA)
    g1=cv2.GaussianBlur(core,(0,0),3); g2=cv2.GaussianBlur(core,(0,0),10); g3=cv2.GaussianBlur(core,(0,0),30)
    a=np.clip(core*1.0+g1*1.1+g2*1.3+g3*1.6,0,1)
    hot=np.clip(core*1.2+g1*0.9,0,1)[...,None]
    col=np.array([0.62,0.42,1.0],np.float32)*(1-hot)+np.array([1.0,0.97,1.0],np.float32)*hot
    edge=np.minimum(1,np.minimum(np.arange(w)[None,:],w-1-np.arange(w)[None,:])/40.0)*np.minimum(1,np.minimum(np.arange(h)[:,None],h-1-np.arange(h)[:,None])/24.0)
    save_rgba(col,a*edge,name+'.png')
bolt('bolt_a'); bolt('bolt_b',seed_forks=4)

# ---- title
def title():
    W,H=2400,720; SS=2
    f=ImageFont.truetype(ART+'/fonts/Cinzel[wght].ttf',int(196*SS)); f.set_variation_by_axes([700])
    fs=ImageFont.truetype(ART+'/fonts/Cinzel[wght].ttf',int(44*SS)); fs.set_variation_by_axes([500])
    def spaced(text,font,track):
        ws=[font.getlength(c) for c in text]; total=sum(ws)+track*(len(text)-1)
        return ws,total
    mask=Image.new('L',(W*SS,H*SS),0); d=ImageDraw.Draw(mask)
    text='MYRIAD THUNDER'; track=14*SS
    ws,total=spaced(text,f,track); x=(W*SS-total)/2; base=int(300*SS)
    for c,wc in zip(text,ws): d.text((x,base),c,font=f,fill=255,anchor='ls'); x+=wc+track
    sub=Image.new('L',(W*SS,H*SS),0); d2=ImageDraw.Draw(sub)
    text2='A XIANXIA CULTIVATION JOURNEY'; tr2=17*SS
    ws2,tot2=spaced(text2,fs,tr2); x=(W*SS-tot2)/2; b2=int(452*SS)
    for c,wc in zip(text2,ws2): d2.text((x,b2),c,font=fs,fill=255,anchor='ls'); x+=wc+tr2
    # ornament line with a diamond
    orn=Image.new('L',(W*SS,H*SS),0); d3=ImageDraw.Draw(orn); cy=int(366*SS); cx=W*SS//2; half=int(520*SS)
    for sgn in (-1,1):
        for i in range(half):
            t=i/half; th=max(1,int(round(3*SS*(1-t)**0.6)))
            xx=cx+sgn*(int(34*SS)+i); d3.line([(xx,cy-th//2),(xx,cy+th//2)],fill=int(255*(1-t)**0.5))
    r=int(15*SS); d3.polygon([(cx,cy-r),(cx+r,cy),(cx,cy+r),(cx-r,cy)],fill=255)
    r2=int(7*SS); d3.polygon([(cx,cy-r2),(cx+r2,cy),(cx,cy+r2),(cx-r2,cy)],fill=0)
    down=lambda im: np.asarray(im.resize((W,H),Image.LANCZOS)).astype(np.float32)/255
    m=down(mask); s=down(sub); o=down(orn)
    yy=np.mgrid[0:H,0:W][0].astype(np.float32)
    # gold ramp over the cap height of the main line
    t=np.clip((yy-158)/(300-158),0,1)[...,None]
    stops=[(0.0,(1.0,0.97,0.80)),(0.42,(0.98,0.84,0.46)),(0.58,(0.80,0.56,0.20)),(0.62,(1.0,0.92,0.62)),(1.0,(0.72,0.47,0.16))]
    gold=np.zeros((H,W,3),np.float32)
    for (t0,c0),(t1,c1) in zip(stops[:-1],stops[1:]):
        k=np.clip((t-t0)/(t1-t0),0,1); sel=(t>=t0)&(t<=t1)
        gold=np.where(sel,np.array(c0,np.float32)*(1-k)+np.array(c1,np.float32)*k,gold)
    # bevel light from the top edge
    er=cv2.erode(m,np.ones((5,5),np.uint8)); rim=np.clip(m-er,0,1)
    top=np.clip(m-np.roll(m,3,axis=0),0,1)
    gold=np.clip(gold+top[...,None]*0.35+rim[...,None]*0.08,0,1)
    pale=np.array([0.93,0.88,1.0],np.float32); og=np.array([0.98,0.86,0.55],np.float32)
    ink=np.array([0.07,0.04,0.12],np.float32)
    allm=np.clip(m+s+o,0,1)
    outline=cv2.GaussianBlur(cv2.dilate(allm,cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(9,9))),(0,0),1.6)
    shadow=cv2.GaussianBlur(np.roll(allm,6,axis=0),(0,0),9)*0.85
    halo=cv2.GaussianBlur(allm,(0,0),26)*0.55
    # layers bottom to top: halo (violet), shadow, outline, fills
    rgb=np.zeros((H,W,3),np.float32); a=np.zeros((H,W),np.float32)
    def over(c,al):
        nonlocal rgb,a
        al=np.clip(al,0,1); na=al+a*(1-al)
        rgb=np.where(na[...,None]>1e-5,(np.asarray(c,np.float32)*al[...,None]+rgb*a[...,None]*(1-al[...,None]))/np.maximum(na,1e-5)[...,None],rgb); a=na
    over(np.array([0.45,0.28,0.85],np.float32),halo*0.6)
    over(ink,shadow)
    over(ink,outline)
    over(gold,m); over(pale,s*0.95); over(og,o)
    save_rgba(rgb,a,'title.png')
title()
print('sprites ok')
