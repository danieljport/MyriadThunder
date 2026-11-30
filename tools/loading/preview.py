"""Reference renderer for the loading animation. Mirrors ThunderBackdrop.java draw for draw."""
import numpy as np, cv2, math, sys, os, zipfile
from PIL import Image
OUT='out/'
SW,SH=3840,2160
def hash01(n):
    x=math.sin(n*127.1+311.7)*43758.5453; return x-math.floor(x)
def smooth(x): x=min(1,max(0,x)); return x*x*(3-2*x)
def lerp(a,b,k): return a+(b-a)*k
def lerp3(a,b,k): return tuple(a[i]+(b[i]-a[i])*k for i in range(3))
def pulse(dt,s,r,f):
    x=dt-s
    if x<0: return 0.0
    if x<r: return x/r
    return math.exp(-(x-r)/f)
def env_main(dt):
    if dt<0: return 0.0
    return min(1.0,max(pulse(dt,0,0.04,0.09),0.72*pulse(dt,0.15,0.03,0.11),0.5*pulse(dt,0.33,0.04,0.35)))
def env_side(dt):
    if dt<0: return 0.0
    return max(pulse(dt,0,0.03,0.07),0.6*pulse(dt,0.12,0.03,0.18))
def env_sheet(dt):
    if dt<0: return 0.0
    return max(pulse(dt,0,0.05,0.12),0.7*pulse(dt,0.2,0.05,0.2))
def sched(t,first,period,jit,salt):
    """latest event at or before t in a jittered schedule: returns (k, time)"""
    best=(-1,-1e9)
    k0=int(math.floor((t-first)/period))
    for k in (k0-1,k0,k0+1):
        if k<0: continue
        tk=first if k==0 else first+period*k+jit*(hash01(k*salt)-0.5)
        if tk<=t and tk>best[1]: best=(k,tk)
    return best
MAIN=(1.15,9.5,3.0,7.13); SIDE_A=(4.6,11.0,4.0,3.7); SIDE_B=(7.9,12.5,4.0,5.3); SHEET_1=(3.1,6.3,2.0,2.3); SHEET_2=(5.2,7.7,2.5,4.1)

class Tex:
    def __init__(s,name,scale=1.0,alpha_only=False,alpha=None):
        im=Image.open(OUT+name)
        if alpha_only:
            a=np.asarray(im.convert('L')).astype(np.float32)/255; rgb=np.ones(a.shape+(3,),np.float32)
        else:
            arr=np.asarray(im.convert('RGBA')).astype(np.float32)/255; rgb=arr[...,:3]; a=arr[...,3]
            if alpha: a=np.asarray(Image.open(OUT+alpha).convert('L')).astype(np.float32)/255
        s.w,s.h=im.size                          # nominal size (what the Java side sees)
        if scale!=1.0:
            nw,nh=max(1,int(round(s.w*scale))),max(1,int(round(s.h*scale)))
            rgb=cv2.resize(rgb,(nw,nh),interpolation=cv2.INTER_AREA); a=cv2.resize(a,(nw,nh),interpolation=cv2.INTER_AREA)
        s.px=np.dstack([rgb,a]); s.k=s.px.shape[1]/s.w

class R:
    def __init__(s,W,H):
        s.W,s.H=W,H; s.S=max(W/SW,H/SH); q=min(1.0,s.S*1.15)
        big=dict(scale=q)
        s.t={'calm':Tex('bg_calm.jpg',**big),'strike':Tex('bg_strike.jpg',**big),'fg':Tex('fg.jpg',alpha='fg_a.png',**big),
             'fog_a':Tex('fog_a.png',alpha_only=True),'fog_b':Tex('fog_b.png',alpha_only=True),'glow':Tex('glow.png',alpha_only=True),
             'mote':Tex('mote.png',alpha_only=True),'vignette':Tex('vignette.png',alpha_only=True),'leaf':Tex('leaf.png'),
             'cultivator_m':Tex('cultivator_m.jpg',alpha='cultivator_m_a.png',scale=min(1,s.S*1.3)),'cultivator_f':Tex('cultivator_f.jpg',alpha='cultivator_f_a.png',scale=min(1,s.S*1.3)),
             'bolt_a':Tex('bolt_a.png',scale=min(1,s.S*1.5)),'bolt_b':Tex('bolt_b.png',scale=min(1,s.S*1.5)),'title':Tex('title.png',scale=min(1,W/3840*1.6))}
    def quad(s,name,x0,y0,x1,y1,u0=0,v0=0,u1=1,v1=1,tint=(1,1,1),alpha=1.0,rot=0.0,wrap=False):
        """axis-aligned destination rectangle in screen pixels (floats), texture rectangle in 0..1, optional rotation about the centre"""
        if alpha<=0.002: return
        T=s.t[name]; tw,th=T.px.shape[1],T.px.shape[0]
        # texture px -> screen: first to unit uv, then to dst
        sx=(x1-x0)/((u1-u0)*tw); sy=(y1-y0)/((v1-v0)*th)
        M=np.array([[sx,0,x0-u0*tw*sx],[0,sy,y0-v0*th*sy]],np.float64)
        if rot:
            cx,cy=(x0+x1)/2,(y0+y1)/2; c,sn=math.cos(rot),math.sin(rot)
            Rm=np.array([[c,-sn,cx-c*cx+sn*cy],[sn,c,cy-sn*cx-c*cy]]); M=(np.vstack([Rm,[0,0,1]])@np.vstack([M,[0,0,1]]))[:2]
            rad=math.hypot(x1-x0,y1-y0)/2; bx0,by0,bx1,by1=cx-rad,cy-rad,cx+rad,cy+rad
        else: bx0,by0,bx1,by1=min(x0,x1),min(y0,y1),max(x0,x1),max(y0,y1)
        ix0,iy0=max(0,int(math.floor(bx0))),max(0,int(math.floor(by0))); ix1,iy1=min(s.W,int(math.ceil(bx1))),min(s.H,int(math.ceil(by1)))
        if ix1<=ix0 or iy1<=iy0: return
        M2=M.copy(); M2[0,2]-=ix0; M2[1,2]-=iy0
        src=T.px
        if wrap:
            # tile horizontally enough to cover the u range, then warp without wrap
            ua,ub=min(u0,u1),max(u0,u1); k0=int(math.floor(ua)); k1=int(math.ceil(ub))
            src=np.concatenate([T.px]*(k1-k0),axis=1); M2[0,2]+=k0*tw*sx
        piece=cv2.warpAffine(src,M2,(ix1-ix0,iy1-iy0),flags=cv2.INTER_LINEAR,borderMode=cv2.BORDER_CONSTANT,borderValue=0)
        a=piece[...,3:4]*alpha
        dst=s.buf[iy0:iy1,ix0:ix1]
        dst*= (1-a); dst+= piece[...,:3]*np.asarray(tint,np.float32)*a
    def fill(s,col,alpha):
        if alpha<=0.002: return
        s.buf*= (1-alpha); s.buf+= np.asarray(col,np.float32)*alpha
    def scene(s,zoom,px,py):
        """returns a function mapping a scene rectangle to screen coordinates"""
        S=s.S*zoom; ox=s.W/2+px*s.S; oy=s.H/2+py*s.S
        return lambda x0,y0,x1,y1:((x0-SW/2)*S+ox,(y0-SH/2)*S+oy,(x1-SW/2)*S+ox,(y1-SH/2)*S+oy)

    def frame(s,t,progress=None,status=None,tip=None,title=True,opts=None):
        W,H=s.W,s.H; s.buf=np.zeros((H,W,3),np.float32)
        km,tm=sched(t,*MAIN); F=env_main(t-tm) if km>=0 else 0.0
        push=1-math.exp(-t/6.0)
        zb=1.040-0.018*push+0.003*math.sin(t*0.21); zf=zb+0.040-0.018*push
        dt=t-tm; shake=math.exp(-dt*9)*7 if (km>=0 and dt<0.6) else 0.0
        panx=14*math.sin(t*0.13)+shake*math.sin(dt*90); pany=5*math.sin(t*0.17+1)+shake*math.cos(dt*77)
        bg=s.scene(zb,panx,pany); mid=s.scene(lerp(zb,zf,0.35),panx*1.5,pany*1.3); mid2=s.scene(lerp(zb,zf,0.6),panx*1.9,pany*1.6)
        fgx=s.scene(zf,panx*2.4,pany*2.0); near=s.scene(zf+0.02,panx*3.0,pany*2.4)
        s.quad('calm',*bg(0,0,SW,SH))
        s.quad('strike',*bg(0,0,SW,SH),alpha=F)
        calmFog=(0.60,0.60,0.80); fogc=lerp3(calmFog,(1,1,1),F)
        s.quad('fog_b',*bg(-200,-150,4040,850),u0=t*0.004,u1=t*0.004+1.1,tint=(0.05,0.03,0.12),alpha=0.50*(1-0.6*F),wrap=True)
        s.quad('fog_a',*bg(-200,100,4040,1000),u0=0.37+t*0.007,u1=0.37+t*0.007+1.6,tint=(0.05,0.03,0.12),alpha=0.30*(1-0.6*F),wrap=True)
        for (cx,cy,w,h,sc,amp) in ((1500,180,1500,600,SHEET_1,0.50),(2900,330,1300,520,SHEET_2,0.45)):
            k,tk=sched(t,*sc)
            if k>=0:
                e=env_sheet(t-tk); jx=(hash01(k*9.1+sc[3])-0.5)*500
                s.quad('glow',*bg(cx+jx-w/2,cy-h/2,cx+jx+w/2,cy+h/2),tint=(0.74,0.62,1.0),alpha=amp*e)
        for (name,x,y,w,h,sc) in (('bolt_a',1110,380,300,480,SIDE_A),('bolt_b',2560,420,300,470,SIDE_B)):
            k,tk=sched(t,*sc)
            if k>=0:
                e=env_side(t-tk)
                if e>0.004:
                    jx=(hash01(k*6.7+sc[3])-0.5)*130; flip=hash01(k*1.9+sc[3])>0.5
                    s.quad('glow',*bg(x+jx+w/2-700,y-330,x+jx+w/2+700,y+370),tint=(0.74,0.62,1.0),alpha=0.5*e)
                    s.quad(name,*bg(x+jx,y,x+jx+w,y+h),u0=1 if flip else 0,u1=0 if flip else 1,alpha=min(1,e*1.2))
        s.quad('fog_a',*mid(-200,860,4040,1560),u0=t*0.010,u1=t*0.010+1.25,tint=fogc,alpha=0.55,wrap=True)
        s.quad('fog_b',*mid2(-200,1000,4040,1640),u0=0.5+t*0.017,u1=0.5+t*0.017+0.9,tint=fogc,alpha=0.45,wrap=True)
        s.quad('fg',*fgx(0,0,SW,SH),tint=lerp3((0.56,0.56,0.70),(1,1,1),F))
        who=(opts or {}).get('who','m'); T=s.t['cultivator_'+who]; fs=s.S*1.07
        ch=min(500.0,0.25*H/fs)*(1+0.006*math.sin(t*1.6)); cw=ch*T.w/T.h; by=max(1610.0,min(1750.0,1080+0.335*H/fs))
        breath=0.5+0.5*math.sin(t*1.6)
        s.quad('glow',*fgx(1920-cw*0.85,by-ch*0.22,1920+cw*0.85,by+ch*0.10),tint=(0,0,0),alpha=0.55)
        s.quad('glow',*fgx(1920-cw*1.1,by-ch*1.05,1920+cw*1.1,by+ch*0.25),tint=(1.0,0.80,0.42),alpha=0.16+0.12*breath)
        s.quad('cultivator_'+who,*fgx(1920-cw/2,by-ch,1920+cw/2,by),tint=lerp3((0.80,0.78,0.90),(1,1,1),F))
        s.quad('fog_a',*near(-200,1500,4040,2260),u0=0.2+t*0.028,u1=0.2+t*0.028+0.7,tint=lerp3((0.5,0.5,0.68),(0.95,0.95,1),F),alpha=0.22,wrap=True)
        u=H/1080.0
        for i in range(6):
            h1,h2,h3,h4=hash01(i*1.91+0.2),hash01(i*3.17+0.6),hash01(i*4.73+0.4),hash01(i*6.31+0.8)
            life=7+5*h2; ph=t/life+h1; uu=ph-math.floor(ph)
            x=(1.08-uu*1.25)*W; y=((0.15+0.6*h3)+0.06*math.sin(uu*9+i)+0.12*uu)*H; sz=(14+12*h4)*u
            s.quad('leaf',x-sz,y-sz,x+sz,y+sz,tint=lerp3((0.5,0.5,0.62),(1,1,1),F),alpha=min(1,6*uu,6*(1-uu))*0.9,rot=t*(1.5+2*h4)+i)
        for i in range(34):
            h1,h2,h3,h4=hash01(i*1.37+0.11),hash01(i*2.71+0.53),hash01(i*4.19+0.97),hash01(i*5.93+0.31)
            life=9+8*h2; ph=t/life+h1; cyc=math.floor(ph); uu=ph-cyc
            xb=h3+0.37*cyc; xb-=math.floor(xb)
            x=(xb+0.025*math.sin(t*0.5+i*1.7)+0.03*(uu-0.5))*W; y=(1.02-uu*(0.75+0.3*h4))*H; sz=(5+11*h4)*u*2
            a=math.sin(math.pi*uu)**0.7*(0.55+0.45*math.sin(t*(1.3+2*h1)+i))*0.85
            s.quad('mote',x-sz,y-sz,x+sz,y+sz,tint=(1,0.86,0.55) if h2>0.72 else (0.80,0.72,1.0),alpha=a)
        s.fill((0.86,0.80,1.0),0.20*F**3)
        s.quad('vignette',0,0,W,H,tint=(0,0,0),alpha=0.55)
        if title:
            a=smooth((t-1.35)/1.0)
            if a>0:
                tw=min(W*0.56,H*1.05)*(1.05-0.05*a); th=tw*720/2400; cx=W/2; cy=H*0.155
                # the main line sits at 229/720 of the texture height
                s.quad('title',cx-tw/2,cy-th*229/720,cx+tw/2,cy+th*(1-229/720),alpha=a)
        s.fill((0,0,0),1-smooth(t/0.7))
        if progress is not None: s.ui(progress,status,tip)
        return s.buf
    # ---- loading bar and text (the game draws these with its own font)
    def ui(s,p,status,tip):
        W,H=s.W,s.H; bw=W*0.34; x0=W/2-bw/2; y=H*0.905; th=max(2.0,H/360.0)
        gs=max(1,int(round(H/360)))                      # stand-in for the GUI scale
        # on a very wide window the figure stands lower: the bar and its words move down to clear it (as in ThunderBackdrop.bar)
        fit=max(W/3840.0,H/2160.0); fs=fit*1.07; base=H/2+(max(1610.0,min(1750.0,1080.0+0.335*H/fs))-1080.0)*fs
        drop=min(max(base+4*gs-(y-th-12*gs),0.0),H*0.03) if status else 0.0
        y+=drop
        s.rect(x0,y-th/2,x0+bw,y+th/2,(1,1,1),0.18)
        s.rect(x0,y-th/2,x0+bw*p,y+th/2,(0.98,0.84,0.46),0.95)
        g=th*7; hx=x0+bw*p
        s.quad('glow',hx-g*1.6,y-g,hx+g*1.6,y+g,tint=(1,0.93,0.70),alpha=0.9)
        if status: s.text(status,W/2,y-th-12*gs,gs,(0.93,0.90,1.0),centre=True)
        s.text('%d%%'%int(p*100),x0+bw+6*gs,y-4*gs,gs,(0.98,0.84,0.46))
        if tip: s.text(tip,W/2,H*0.94+drop,gs,(0.78,0.74,0.92),centre=True)
    def rect(s,x0,y0,x1,y1,col,alpha):
        ix0,iy0,ix1,iy1=[int(round(v)) for v in (x0,y0,x1,y1)]
        if ix1<=ix0 or iy1<=iy0: return
        d=s.buf[iy0:iy1,ix0:ix1]; d*=(1-alpha); d+=np.asarray(col,np.float32)*alpha
    FONT=None
    def text(s,txt,x,y,gs,col,centre=False):
        if R.FONT is None:
            jar='/root/.gradle/caches/fabric-loom/26.3/minecraft-client-only.jar'
            import io
            with zipfile.ZipFile(jar) as z: im=Image.open(io.BytesIO(z.read('assets/minecraft/textures/font/ascii.png'))).convert('RGBA')
            a=np.asarray(im)[...,3]>0; cell=im.size[0]//16; R.FONT=(a,cell)
        a,cell=R.FONT; glyphs=[]
        for ch in txt:
            c=ord(ch)
            if ch==' ' or c>255: glyphs.append((None,4)); continue
            g=a[(c//16)*cell:(c//16+1)*cell,(c%16)*cell:(c%16+1)*cell]; cols=np.where(g.any(axis=0))[0]
            wdt=(cols.max()+1) if len(cols) else 3
            glyphs.append((g[:,:wdt],wdt+1))
        total=sum(w for _,w in glyphs)*gs
        if centre: x-=total/2
        x=int(round(x)); y=int(round(y))
        for pass_,(ox,oy,k) in enumerate(((gs,gs,0.25),(0,0,1.0))):
            cx=x
            for g,w in glyphs:
                if g is not None:
                    big=np.kron(g,np.ones((gs,gs),bool)); hh,ww=big.shape
                    yy0,xx0=y+oy,cx+ox
                    if 0<=yy0 and yy0+hh<=s.H and 0<=xx0 and xx0+ww<=s.W:
                        reg=s.buf[yy0:yy0+hh,xx0:xx0+ww]; reg[big]=np.asarray(col,np.float32)*k
                cx+=w*gs

if __name__=='__main__':
    W,H=int(sys.argv[1]),int(sys.argv[2]); r=R(W,H)
    mode=sys.argv[3]
    if mode=='stills':
        os.makedirs('stills',exist_ok=True)
        for t in [float(x) for x in sys.argv[4].split(',')]:
            f=r.frame(t,progress=min(1,t/12),status='Loading terrain',tip='Thunder tempers what it does not break.')
            Image.fromarray((np.clip(f,0,1)*255+0.5).astype(np.uint8)).save('stills/t%05.2f.jpg'%t,quality=90)
    else:
        fps=int(sys.argv[4]); dur=float(sys.argv[5]); part=int(sys.argv[6]); parts=int(sys.argv[7]); os.makedirs('frames',exist_ok=True)
        n=int(dur*fps)
        for i in range(part,n,parts):
            t=i/fps
            f=r.frame(t,progress=smooth(t/13.5),status='Loading terrain',tip='Thunder tempers what it does not break.')
            cv2.imwrite('frames/f%05d.png'%i,cv2.cvtColor((np.clip(f,0,1)*255+0.5).astype(np.uint8),cv2.COLOR_RGB2BGR),[cv2.IMWRITE_PNG_COMPRESSION,1])
