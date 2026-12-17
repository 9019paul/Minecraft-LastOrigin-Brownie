"""Orthographic software rasterizer for the project geometry and XYZ clips."""
from shape import OUT,BASE
import json,math
from PIL import Image,ImageFont,ImageDraw
import numpy as np
import pathlib
PRE=OUT/'previews';PRE.mkdir(exist_ok=True)
def orient(deg):
    x,y,z=np.radians(deg)
    a,b,c=np.cos([x,y,z]);d,e,f=np.sin([x,y,z])
    return np.array([[c,-f,0],[f,c,0],[0,0,1]]) @ np.array([[b,0,e],[0,1,0],[-e,0,b]]) @ np.array([[1,0,0],[0,a,-d],[0,d,a]])
def rot(v):return orient(np.array(v)*[-1,-1,1])
def pos(v):return np.array(v)*[-1,1,1]
def sample(c,t):
    if not isinstance(c,dict):return c
    kv=sorted((float(k),v)for k,v in c.items())
    return np.array([np.interp(t,[k for k,v in kv],[v[j] for k,v in kv])for j in range(3)])
def scene(folder,clip=None,t=0):
    geo=json.loads(next(folder.glob('*.geo.json')).read_bytes())['minecraft:geometry'][0]
    tex=np.array(Image.open(next(folder.glob('*.png'))).convert('RGBA'))
    tracks={}
    if clip:
        an=json.loads(next(folder.glob('*.animation.json')).read_bytes())['animations']
        tracks=an['animation.brownie.'+clip]['bones']
    absolute={}
    for bone in geo['bones']:
        n=bone['name']; pivot=pos(bone['pivot'])
        parent,off=absolute.get(bone.get('parent'),(np.eye(3),np.zeros(3)))
        motion=tracks.get(n,{})
        R=rot(np.array(bone.get('rotation',[0]*3))+sample(motion.get('rotation',[0]*3),t))
        T=off+parent@(pivot-R@pivot+pos(sample(motion.get('position',[0]*3),t)))
        M=parent@R;absolute[n]=M,T
        for c in bone.get('cubes',[]):
            a=pos(c['origin']);b=a+pos(c['size']);pad=c.get('inflate',0)
            lo=np.minimum(a,b)-pad;hi=np.maximum(a,b)+pad
            corners=np.array([[hi[j] if (i>>j)&1 else lo[j] for j in range(3)] for i in range(8)])
            pc=pos(c.get('pivot',[0]*3));rc=rot(c.get('rotation',[0]*3))
            corners=((corners-pc)@rc.T+pc)@M.T+T
            for side,ids in {'north':[3,2,0,1],'south':[6,7,5,4],'east':[7,3,1,5],'west':[2,6,4,0],'up':[2,3,7,6],'down':[4,5,1,0]}.items():
                if side not in c['uv']:continue
                yield corners[ids], c['uv'][side],tex

def render(folder,angle=0,pitch=0,clip=None,t=0,w=400,h=690,*,portrait=False):
    scale=16.15 if portrait else (h-48)/35
    center=27.55 if portrait else 17.2
    zbuffer=np.full((h,w),-1e6)
    yy,xx=np.mgrid[:h,:w]
    shadow=np.exp(-((xx-w*.5)**2/(scale*5)**2+(yy-(h/2+17.2*scale))**2/(scale*.63)**2))
    rgb=np.uint8(np.array([241,242,236])[None,None,:]-shadow[:,:,None]*55)
    view=orient([-pitch,0,0])@orient([0,angle,0])
    for pts,uv,tex in scene(folder,clip,t):
        q=(pts-[0,center,0])@view.T
        normal=np.cross(q[3]-q[0],q[1]-q[0])
        if normal[2]>-1e-7: continue
        normal/=np.linalg.norm(normal)
        shade=.83+.21*max(0,np.dot(normal,[-.35,.5,-.79]))+.04*normal[1]
        q=q*[-scale,-scale,-1]+[w/2,h/2,0]
        x,y=np.maximum(0,np.floor(q[:,:2].min(0)).astype(int))
        X,Y=np.minimum([w,h],np.ceil(q[:,:2].max(0)).astype(int))
        if X<=x or Y<=y:continue
        U,V=q[1]-q[0],q[3]-q[0]
        inv=np.linalg.inv(np.array([U[:2],V[:2]]).T)
        dx=xx[y:Y,x:X]+.5-q[0,0];dy=yy[y:Y,x:X]+.5-q[0,1]
        u=inv[0,0]*dx+inv[0,1]*dy;v=inv[1,0]*dx+inv[1,1]*dy
        z=q[0,2]+u*U[2]+v*V[2]
        old=zbuffer[y:Y,x:X]
        ok=(u>=0)&(u<1)&(v>=0)&(v<1)&(z>old+1e-6)
        if not ok.any():continue
        i,j=np.nonzero(ok)
        tx=(uv['uv'][0]+u[i,j]*uv['uv_size'][0]).astype(int)
        ty=(uv['uv'][1]+v[i,j]*uv['uv_size'][1]).astype(int)
        values=tex[ty.clip(0,255),tx.clip(0,255)]
        keep=values[:,3]>100
        i,j=i[keep],j[keep]
        old[i,j]=z[i,j]
        rgb[y+i,x+j]=np.minimum(255,values[keep,:3]*shade).astype('uint8')
    if portrait:
        return Image.fromarray(np.dstack((rgb, np.uint8(zbuffer>-1e6)*255)))
    return Image.fromarray(rgb)
def plate(name,panels,labels):
    w,h=panels[0].size
    dest=Image.new('RGB',(len(panels)*(w+6)+6,h+58),'#152930')
    d=ImageDraw.Draw(dest);font=ImageFont.truetype('C:/Windows/Fonts/malgunbd.ttf',19)
    for i,(im,label) in enumerate(zip(panels,labels)):
        x=6+i*(w+6);dest.paste(im,(x,6))
        d.text((x+w/2,h+29),label,font=font,anchor='mm',fill='#f3d283' if i%2 else '#e7efed')
    dest.save(PRE/name)
if __name__=='__main__':
    body=OUT/'body'
    panels=[]
    for name,a in [('front',0),('side',90),('back',180),('perspective',45)]:
        im=render(body,a,0);im.save(PRE/(name+'.png'));panels.append(im)
    plate('four_views.png',panels,['정면','측면','후면','45도'])
    plate('before_after.png',[render(d,a,w=342,h=620)for a in [0,37] for d in [BASE/'r01_c1',body]],['기존  /  정면','수정  /  정면','기존  /  사선','수정  /  사선'])
    poses=[(body,'walk',.025,32),(body,'sprint',.2,70),(body,'crouch',.5,20),(OUT/'equipped','rifle.idle',.5,26)]
    plate('poses.png',[render(d,a,3,k,t,w=405,h=547)for d,k,t,a in poses],['걷기','달리기','웅크리기','장비 착용'])
