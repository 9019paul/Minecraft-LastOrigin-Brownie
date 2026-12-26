"""Build the block models, texture and item icon of the military sleeping bag. Needs Pillow.

python build.py          writes them into the mod
python build.py --check  compares them with the files in the mod instead

Space: x 0..16, y up, z 0 (head) to 32 (foot), in block pixels. The head block holds z 0..16, the foot block the rest.
The texture has two texels per pixel and carries its own shading, because the rounded sides are built from many thin
rows and the game would shade the small steps between them.
"""
import json,math,random,sys
from pathlib import Path
from PIL import Image
GREEN=['#3c4f3b','#54674f','#697d62','#7b8e74','#90a189'];DARK=['#2a3526','#35432f','#42523b','#4a5c42','#5f7455']
H=lambda c:tuple(int(c[i:i+2],16) for i in(1,3,5))+(255,)
# Atlas: seen from above (32x64) and from the side (64x32) for cloth, lining, cord and zip cover. The right half is darker.
TOP={'cloth':(0,0),'lining':(32,0),'cord':(64,0),'cover':(96,0)};SIDE={'cloth':(0,64),'lining':(64,64),'cord':(0,96),'cover':(64,96)}
SIDES,SLOPE=.72,.86

def texture():
    im=Image.new('RGBA',(128,128));p=im.load();r=random.Random(11)
    def cloth(name,tones,noise):
        for (x0,y0),(w,h) in((TOP[name],(32,64)),(SIDE[name],(64,32))):
            for y in range(h):
                for x in range(w):
                    n=r.random();p[x0+x,y0+y]=H(tones[2+(n<noise)-(n>1-noise)])
    cloth('cloth',GREEN,.05);cloth('lining',DARK,.08);cloth('cord',GREEN[:1]+GREEN[:4],.05);cloth('cover',GREEN,0)
    X,Y=TOP['cloth'];U,V=SIDE['cloth']
    for z in range(20,62,7):                                    # quilting, sagging towards the sides
        for x in range(32):
            y=z-round(((x-15.5)/15.5)**2*2.4);p[X+x,Y+y]=H(GREEN[1])
            if r.random()<.6: p[X+x,Y+y+1]=H(GREEN[3])
        for y in range(32): p[U+z-3,V+y]=H(GREEN[1])
    for _ in range(30):                                         # creases pulled towards the zip
        s=r.choice([-1,1]);x=16+s*r.randrange(3,6);y=r.randrange(22,58);k=r.choice([1,3,4])
        for i in range(r.randrange(3,6)):
            if p[X+x+s*i,Y+y-i//2]!=H(GREEN[1]): p[X+x+s*i,Y+y-i//2]=H(GREEN[k])
    X,Y=TOP['cover']
    for z in range(64):
        for x,k in((14,0),(15,3),(16,2),(17,1)): p[X+x,Y+z]=H(GREEN[k])
        if z%7==3: p[X+15,Y+z]=H(GREEN[1])                      # press studs
    X,Y=TOP['cloth'];p[X+10,Y+5]=p[X+11,Y+5]=H('#c2a53a')       # yellow mark on the hood
    shade=lambda im,k:im.point([int(v*k) for v in range(256)]*3+list(range(256)))
    im.paste(shade(im.crop((0,64,128,128)),SIDES),(0,64))
    wide=Image.new('RGBA',(256,128));wide.paste(im,(0,0));wide.paste(shade(im.crop((0,0,128,64)),SLOPE),(128,0));wide.paste(im.crop((0,64,128,128)),(128,64))
    return wide

n3=lambda v:round(float(v),3)+0
class Bag:
    def __init__(s): s.parts={'head':[],'foot':[]}
    def halves(s,z0,z1):
        if z0<16: yield 'head',z0,min(z1,16),0
        if z1>16: yield 'foot',max(z0,16),z1,16
    def uv(s,origin,u0,v0,u1,v1):
        return dict(uv=[n3(v/k) for v,k in zip((origin[0]+u0,origin[1]+v0,origin[0]+u1,origin[1]+v1),(16,8,16,8))],texture='#bag')
    def box(s,lo,hi,mat='cloth'):
        """A cuboid with textures projected straight onto it, cut where the two blocks meet."""
        x0,y0,x1,y1=lo[0]*2,(16-lo[1])*2,hi[0]*2,(16-hi[1])*2;T,S=TOP[mat],SIDE[mat]
        for part,a,b,off in s.halves(lo[2],hi[2]):
            f=dict(up=s.uv(T,x0,a*2,x1,b*2),west=s.uv(S,a*2,y1,b*2,y0),east=s.uv(S,b*2,y1,a*2,y0))
            if a==lo[2]: f['north']=s.uv(S,x1,y1,x0,y0)
            if b==hi[2]: f['south']=s.uv(S,x0,y1,x1,y0)
            if lo[1]==0: f['down']=s.uv(S,a*2,y1,b*2,y0)|dict(cullface='down')
            s.parts[part].append({'from':[n3(lo[0]),n3(lo[1]),n3(a-off)],'to':[n3(hi[0]),n3(hi[1]),n3(b-off)],'shade':False,'faces':f})
    def slopes(s,w,h,r,z0,z1):
        """A plate tilted by 45 degrees over each upper edge."""
        q=math.sqrt(2)*r;T,S=TOP['cloth'],SIDE['cloth'];v=(16-h)*2
        for part,a,b,off in s.halves(z0,z1):
            a+=.015;b-=.015                                     # the ends would otherwise share a plane with the boxes
            for k in(1,-1):
                edge=8+k*(w-r);x0,x1=sorted((edge,edge+k*q));u0,u1=max(0,x0*2),min(32,x1*2)
                f=dict(up=s.uv(T,128+u0,a*2,128+u1,b*2),north=s.uv(S,u0,v,u1,v+2),south=s.uv(S,u0,v,u1,v+2))
                f['east' if k>0 else 'west']=s.uv(S,a*2,v,b*2,v+2)
                s.parts[part].append({'from':[n3(x0),n3(h-.9),n3(a-off)],'to':[n3(x1),n3(h),n3(b-off)],'shade':False,
                    'rotation':dict(origin=[n3(edge),n3(h),8],axis='z',angle=-45*k),'faces':f})
    def row(s,z0,z1,w,h,hole=0,r=2.8):
        r=min(r,h-.2)
        if hole: r=min(r,max(.4,w-hole-.6))
        if not hole: s.box([8-w,0,z0],[8+w,h-r,z1]);s.box([8-w+r,h-r,z0],[8+w-r,h,z1])
        else:
            s.box([8-hole,0,z0],[8+hole,.9,z1],'lining')
            for k in(1,-1):
                span=lambda a,b:sorted((8+k*a,8+k*b))
                a,b=span(hole+.45,w);s.box([a,0,z0],[b,h-r,z1])
                a,b=span(hole+.45,w-r);s.box([a,h-r,z0],[b,h,z1])
                a,b=span(hole,hole+.45);s.box([a,0,z0],[b,h+.2,z1],'lining')
        s.slopes(w,h,r,z0,z1)

def along(*points):
    def f(z):
        for (a,p),(b,q) in zip(points,points[1:]):
            if z<=b: return round((p+(q-p)*max(0,(z-a)/(b-a)))*16)/16
        return points[-1][1]
    return f

def bag(used):
    """Flat with a small hole for the face, or filled by someone lying on their back."""
    s=Bag();foot=30.6
    width=along((.3,3.4),(2.5,5.6),(6,7.3),(11,7.7),(16,7.3),(24,5.7),(foot,3.9))
    if used:
        body=along((9,9),(15,8.5),(21,7),(25,6.2),(27.5,6.6),(foot,4));hood=along((.3,6.2),(1.5,8.3),(3,9.1),(6,8.9),(10,9))
        hole={3:2.6,4:3.4,5:3.8,6:3.9,7:3.9,8:3.7,9:3.2}
    else:
        body=along((9,4),(24,3.8),(foot,2.8));hood=along((.3,1.5),(2.5,2.9),(5,3.6),(10,4));hole={4:1,5:1.7,6:2,7:2,8:1.6}
        s.box([7.2,3.9,9],[8.8,4.2,10],'cover')
    for i in range(10): s.row(max(.3,i),i+1,width(i+.5),hood(i+.5),hole.get(i,0))
    a=10
    while a<foot:                                               # the height changes at the quilting, the width every pixel
        b=a+3.5 if a+4.5<foot else foot;h=body((a+b)/2);z=a
        while z<b: e=b if b-z<1.3 else z+1;s.row(z,e,width((z+e)/2),h);z=e
        s.box([7.2,h-.2,a],[8.8,h+.25,b],'cover');a=b
    s.box([7.1,0,foot],[8.9,1.1,31],'cord')                     # tie cords
    s.box([7.3,0,31],[7.8,.5,31.9],'cord');s.box([8.1,0,31],[8.6,.4,31.6],'cord')
    return s

ROLL=["................","......c...c.....","....kkckkkckk...","..kkhlshhlshkk..",".khlhshlhshkddk.","khllshhlslkdmmdk","kllmslllskdmkkmk","klmmsmlmskmkdkmk",
      "kmmmsmmmskdmmkmk","kdmmsdmmskdkkmdk","kdddsdddskkdddk.",".kddsdddskkkkk..","..kkkkkkkk......","................","................","................"]
def icon():
    """Rolled up and tied with two cords."""
    tone=dict(zip('kdmlh',GREEN),s='#26301f',c='#33432f');im=Image.new('RGBA',(16,16))
    for y,line in enumerate(ROLL):
        for x,c in enumerate(line):
            if c!='.': im.putpixel((x,y),H(tone[c]))
    return im

if __name__=='__main__':
    ASSETS=Path(__file__).resolve().parents[3]/'src/main/resources/assets/lao_t2_brownie';check='--check' in sys.argv
    ID='lao_t2_brownie:block/sleeping_bag';files={}
    for used in(False,True):
        s=bag(used);name='sleeping_bag'+'_used'*used
        for part,elements in s.parts.items():
            files[f'models/block/{name}_{part}.json']=dict(parent='block/block',ambientocclusion=False,textures=dict(bag=ID,particle=ID),elements=elements)
        print(name,sum(map(len,s.parts.values())),'pieces')
    turn=dict(north=0,east=90,south=180,west=270)
    files['blockstates/sleeping_bag.json']=dict(variants={f"facing={d},occupied={str(used).lower()},part={part}":dict(model=f"{ID}{'_used'*used}_{part}",y=y)
        for d,y in turn.items() for used in(False,True) for part in('foot','head')})
    files['models/item/sleeping_bag.json']=dict(parent='item/generated',textures=dict(layer0='lao_t2_brownie:item/sleeping_bag'))
    for name,data in files.items():
        path=ASSETS/name;raw=json.dumps(data,separators=(',',':')).encode()
        if check: assert path.read_bytes()==raw,path
        else: path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(raw)
    for name,im in(('block/sleeping_bag',texture()),('item/sleeping_bag',icon())):
        path=ASSETS/f'textures/{name}.png'
        if check: assert Image.open(path).convert('RGBA').tobytes()==im.tobytes(),path
        else: path.parent.mkdir(parents=True,exist_ok=True);im.save(path)
    print('checked' if check else 'written')
