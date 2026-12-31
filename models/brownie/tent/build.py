"""Build the mesh, textures and item icon of the army tent. Needs Pillow.

python build.py          writes them into the mod
python build.py --check  compares them with the files in the mod instead

Space: blocks around the middle of the floor, y up, door towards +z. The mesh is what the camera sees from outside: the
dome, the lowered or the rolled up door, and the darkness behind the open door. It is cut along the block grid, and every
quad ends with the cell outside the tent that lights it. The room seen from inside is built in client/TentRenderer.java.
The atlas has 32 texels per block, camouflage in cells of two, and carries its own shading.
"""
import json,math,random,sys
from pathlib import Path
from PIL import Image
H=lambda c:tuple(int(c[i:i+2],16) for i in(1,3,5))+(255,)
S=32;ATLAS=512
# Outline along the poles: height and half width. The door reaches up to ring DOOR.
P=[(.03,2.94),(.3,2.80),(.8,2.70),(1.35,2.49),(1.85,2.18),(2.25,1.80),(2.62,1.27),(2.88,.68),(3.0,.0)];DOOR=5
L=[0]
for (y0,r0),(y1,r1) in zip(P,P[1:]): L.append(L[-1]+math.hypot(y1-y0,r1-r0))
door=lambda v:1.42-.56*v/L[DOOR]                            # half width of the opening at a distance up the cloth
def radius(v):
    i=next((i for i in range(len(L)-1) if v<L[i+1]),len(L)-2);return P[i][1]+(P[i+1][1]-P[i][1])*(v-L[i])/(L[i+1]-L[i]),i
CAMO=dict(dark='#2b3633',low='#44534e',mid='#57675f',tan='#80806a',light='#a3aa9b')
TARP=['#1f2925','#29352f','#33413a','#3f4e46'];LINING=['#26302c','#313d38','#3a4741','#465550'];POLE=['#23282b','#3a4145','#59636a','#6f7b83','#59636a','#3a4145']
PALE=['#8f9793','#b4bbb7','#cdd3cf','#e2e6e2'];WEB=['#15181a','#212527','#30363a'];ROPE=['#8a7a52','#b3a273','#c9b988','#a5945f']
# Atlas corners. A side is W texels wide and T high.
W,T=192,144;HALF=W/S/2
SIDE=dict(front=(0,0),back=(W,0),left=(0,T),right=(W,T));DARK=(0,2*T);FLOOR=(64,2*T);ROLL=(2*W,0);CORD=(2*W,64)

def field(seed,blur,n=96):
    r=random.Random(seed);g=[[r.random() for _ in range(n)] for _ in range(n)]
    for _ in range(blur): g=[[sum(g[(y+j)%n][(x+i)%n]*(1 if i or j else 2) for j in(-1,0,1) for i in(-1,0,1))/10 for x in range(n)] for y in range(n)]
    rank={v:i/(n*n) for i,v in enumerate(sorted(v for q in g for v in q))};return [[rank[v] for v in q] for q in g]
F=[field(i,b) for i,b in((1,1),(2,2),(3,2),(4,1))]
def camo(x,y):
    """Digital pattern: clusters of square pixels with frayed edges."""
    x%=96;y%=96
    if F[3][y][x]>.72: x=(x+1)%96
    if F[3][y][x]<.2: y=(y+1)%96
    a,b,c=(f[y][x] for f in F[:3])
    return CAMO['light' if a>.925 else 'tan' if a>.84 else 'dark' if b>.77 else 'low' if c>.48 else 'mid']
mul=lambda c,k:tuple(min(255,int(v*k)) for v in c[:3])+(255,)

def atlas():
    im=Image.new('RGBA',(ATLAS,ATLAS),H(CAMO['dark']));p=im.load();r=random.Random(4)
    for k,(name,(x0,y0)) in enumerate(SIDE.items()):
        for y in range(T):
            v=(T-.5-y)/S
            if v>L[-1]: continue
            half,i=radius(v);up=(P[i][1]-P[i+1][1])/(L[i+1]-L[i]);shade=(.70 if name in('left','right') else .82)*(1-up)+1.02*up
            for x in range(W):
                u=(x+.5)/S-HALF;c=H(camo(x//2+k*31,y//2+k*17));e=half-abs(u)
                if e<.035: c=H(WEB[2])                              # pole sleeve along the corners
                elif e<.10: c=mul(c,.80)
                elif e<.13: c=mul(c,1.10)
                if v<.07: c=H(CAMO['dark'])                         # hem
                elif v<.10: c=mul(c,.85)
                if name=='front':
                    d=abs(u)-door(v)
                    if v<L[DOOR]:                                   # zip with white piping on both sides of the door
                        if 0<=d<.032: c=H(PALE[2])
                        elif .032<=d<.10: c=mul(c,.78)
                        elif -.035<=d<0: c=H(WEB[1] if y%2 else PALE[0])
                        elif -.10<=d<-.035: c=mul(c,.88)
                        if d<-.10 and .09<v<.13: c=mul(c,.8)
                    if abs(v-L[DOOR]-.03)<.035 and abs(u)<.93: c=mul(c,.7)
                elif abs(u)<.016: c=mul(c,.82)                      # seam
                p[x0+x,y0+y]=mul(c,shade)
    x0,y0=DARK                                                      # lining behind the open door, almost black
    for y in range(64):
        for x in range(64): p[x0+x,y0+y]=mul(H(LINING[2 if r.random()<.93 else 1]),.13)
    x0,y0=FLOOR                                                     # the floor sinks into the dark behind the door
    for y in range(160):
        for x in range(160): n=r.random();p[x0+x,y0+y]=mul(H(TARP[1 if x%32==0 or y%32==0 else 2 if n<.8 else 3 if n<.9 else 1]),max(.05,.95-(159-y)/160*7))
    x0,y0=ROLL
    for y in range(64):
        for x in range(64):
            f=math.sin(y*.55+math.sin(x*.18)*1.6)+r.uniform(-.35,.35);c=H(PALE[3 if f>.5 else 2 if f>-.35 else 1])
            if x<9 or x>=55: c=H(camo(x//2+5,y//2))
            p[x0+x,y0+y]=mul(c,1-.30*y/63)
    x0,y0=CORD
    for y in range(16):
        for x in range(64): p[x0+x,y0+y]=H(WEB[1+(x//2+y//2)%2])
    return im

def cut(poly,axis,at):
    """Split a polygon of (x,y,z,u,v) corners by a grid plane."""
    parts=[]
    for sign in(1,-1):
        out=[]
        for a,b in zip(poly,poly[1:]+poly[:1]):
            da,db=sign*(a[axis]-at),sign*(b[axis]-at)
            if da>=-1e-9: out.append(a)
            if da*db<0 and abs(da)>1e-9<abs(db): k=da/(da-db);out.append(tuple(p+(q-p)*k for p,q in zip(a,b)))
        clean=[q for i,q in enumerate(out) if math.dist(q[:3],out[i-1][:3])>1e-6]
        if len(clean)>2: parts.append(clean)
    return parts if len(parts)==2 else [poly]
class Mesh:
    def __init__(s): s.out={'always':[],'closed':[],'open':[],'dark':[]}
    def quad(s,when,pts,uv,slice=True):
        """Corners run counterclockwise seen from the visible side."""
        polys=[[tuple(p)+tuple(t) for p,t in zip(pts,uv)]];d=[[b-a for a,b in zip(p,q)] for p,q in((pts[0],pts[2]),(pts[1],pts[3] if len(pts)>3 else pts[0]))]
        n=[d[0][1]*d[1][2]-d[0][2]*d[1][1],d[0][2]*d[1][0]-d[0][0]*d[1][2],d[0][0]*d[1][1]-d[0][1]*d[1][0]];l=math.hypot(*n) or 1
        if slice:
            for axis,planes in((1,(1,2)),(0,range(-2,3)),(2,range(-2,3))):
                for at in planes: polys=[q for poly in polys for q in cut(poly,axis,at)]
        for poly in polys:
            mid=[sum(p[i] for p in poly)/len(poly) for i in range(3)];cell=[math.floor(m+.8*c/l) for m,c in zip(mid,n)]
            # The blocks of the tent are dark inside. Light comes from beside them, or from above the roof.
            cell[1]=max(0,cell[1])
            if all(-3<=c<=2 for c in(cell[0],cell[2])):
                if mid[1]>=2: cell[1]=3
                elif cell[1]<2: k=0 if abs(mid[0])>abs(mid[2]) else 2;cell[k]=3 if mid[k]>0 else -4
            for i in range(1,len(poly)-1,2):
                s.out[when].append([round(float(q),4)+0 for x,y,z,u,v in(poly[0],poly[i],poly[i+1],poly[min(i+2,len(poly)-1)]) for q in(x,y,z,u/ATLAS,v/ATLAS)]+cell)
    def tube(s,when,a,b,r,uv,n=10):
        """A round bar along x."""
        x0,y0,w,h=uv;ring=[2*math.pi*(i+.5)/n for i in range(n+1)];at=lambda c,t:(c[0],c[1]+r*math.sin(t),c[2]+r*math.cos(t));v=lambda t:y0+h*(.5-.5*math.sin(t))*.98
        for p,q in zip(ring,ring[1:]): s.quad(when,[at(a,p),at(b,p),at(b,q),at(a,q)],[(x0,v(p)),(x0+w,v(p)),(x0+w,v(q)),(x0,v(q))],False)
        for c,flip,x in((a,False,x0+1),(b,True,x0+w-2)):
            pts=[at(c,t) for t in ring[:n]];pts=pts[::-1] if flip else pts;s.quad(when,pts,[(x,y0+4+i%3) for i in range(n)],False)
    def cord(s,when,a,b,t,uv):
        """A thin square bar between two points."""
        cross=lambda a,b:[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]];l=math.dist(a,b);d=[(q-p)/l for p,q in zip(a,b)]
        n=cross(d,(0,1,0) if abs(d[1])<.9 else (1,0,0));m=math.hypot(*n);n=[c/m*t for c in n];k=cross(n,d);x,y=uv
        c=[[i*p+j*q for p,q in zip(n,k)] for i,j in((1,1),(1,-1),(-1,-1),(-1,1))];on=lambda o,w:tuple(p+q for p,q in zip(o,w))
        for p,q in zip(c,c[1:]+c[:1]):
            pts=[on(a,p),on(a,q),on(b,q),on(b,p)];uvs=[(x,y),(x,y+3),(x+8,y+3),(x+8,y)];s.quad(when,pts,uvs,False);s.quad(when,pts[::-1],uvs[::-1],False)

def mesh():
    m=Mesh();place=dict(front=lambda u,y,r:(u,y,r),back=lambda u,y,r:(-u,y,-r),right=lambda u,y,r:(r,y,-u),left=lambda u,y,r:(-r,y,u))
    on=lambda o,u,v:(o[0]+(u+HALF)*S,o[1]+T-v*S);black=[(DARK[0]+x,DARK[1]+y) for x,y in((2,60),(60,60),(60,2),(2,2))]
    for name,o in SIDE.items():
        g=place[name]
        for i,((ya,ra),(yb,rb),va,vb) in enumerate(zip(P,P[1:],L,L[1:])):
            opening=name=='front' and i<DOOR;da,db=door(va),door(vb)
            for a0,a1,b0,b1 in([(-ra,-da,-rb,-db),(da,ra,db,rb)] if opening else [(-ra,ra,-rb,rb)]):
                pts=[g(a0,ya,ra),g(a1,ya,ra),g(b1,yb,rb),g(b0,yb,rb)];m.quad('always',pts,[on(o,*c) for c in[(a0,va),(a1,va),(b1,vb),(b0,vb)]]);m.quad('dark',[tuple(c*.985 for c in p) for p in pts[::-1]],black,False)
            if opening:                                             # the lowered door stands slightly proud of the wall
                e=.03;q=[(-da,va),(da,va),(db,vb),(-db,vb)]
                m.quad('closed',[(-da-.02,ya,ra+e),(da+.02,ya,ra+e),(db+.02,yb,rb+e),(-db-.02,yb,rb+e)],[on(o,*c) for c in q])
    f=2.92;x,y=FLOOR;m.quad('dark',[(-f,.035,f),(f,.035,f),(f,.035,-f),(-f,.035,-f)],[(x,y+159),(x+159,y+159),(x+159,y),(x,y)],False)
    y,r=P[DOOR];z=r+.13;sag=[(-1,-.02),(-.62,-.10),(0,-.14),(.62,-.10),(1,-.02)]        # the door rolled up under two straps
    for i,((xa,a),(xb,b)) in enumerate(zip(sag,sag[1:])): m.tube('open',(xa,y+a,z),(xb,y+b,z),.17,(ROLL[0]+i*16,ROLL[1],16,64))
    for x in(-.62,.62): m.tube('open',(x-.045,y-.10,z),(x+.045,y-.10,z),.19,(*CORD,12,16));m.cord('open',(x,y-.25,z+.05),(x+.03,y-.46,z+.04),.018,CORD)
    a,r=door(0),P[0][1]-.03;x,y=FLOOR;uv=[(x+20,y+159),(x+110,y+159),(x+110,y+153),(x+20,y+153)]      # sill of the floor tub
    m.quad('open',[(-a,.03,r),(a,.03,r),(a-.02,.2,r-.09),(.02-a,.2,r-.09)],uv)
    c=P[0][1];peg=(CORD[0]+20,CORD[1])                              # pegs at the corners and beside the door
    for x,z,dx,dz in((c,c,.13,.13),(-c,c,-.13,.13),(c,-c,.13,-.13),(-c,-c,-.13,-.13),(1.44,c,.03,.17),(-1.44,c,-.03,.17)):
        m.cord('always',(x-dx*.3,.12,z-dz*.3),(x+dx,.03,z+dz),.022,CORD);m.cord('always',(x+dx,0,z+dz),(x+dx*1.25,.16,z+dz*1.25),.024,peg);m.cord('always',(x+dx*1.25,.15,z+dz*1.25),(x+dx*.85,.17,z+dz*.85),.022,peg)
    return m.out

PACK=["................","................","......bbbb......",".....b....b.....","..kkkkbkkbkkkk..",".kmgmsmlgmsgmmk.","kglmdsgmmgslmgdk","kmmglsmdglsmgmkk",
      "kdgmmsgmmdsmmlgk","kmlgdsmglmsgdmkk","kgmmdsdmgdsmmgdk","kddmdsmddmsddmkk",".kddksddkdsdkdk.","..kkkbkkkkbkkk..","................","................"]
def tile(paint):
    im=Image.new('RGBA',(16,16));r=random.Random(3)
    for y in range(16):
        for x in range(16): im.putpixel((x,y),H(paint(x,y,r)))
    return im
def lining(x,y,r): return LINING[1 if y==15 or (x+y)%8==0 and r.random()<.6 else 3 if y==0 else 2 if r.random()<.72 else r.choice([1,3])]
def tarp(x,y,r): return TARP[0 if x==0 or y==0 else 3 if (x//2+y//2)%2 and r.random()<.7 else 2 if r.random()<.8 else 1]
def flap(x,y,r): return PALE[0] if y in(0,15) or r.random()<.12 else PALE[1]
def pole(x,y,r): return POLE[min(5,x*6//16)]
def cord(x,y,r): return ROPE[(y+x//4)%4]
def icon():
    """Packed into a bundle with two straps and a handle."""
    tone=dict(k='#1c2422',d='#2b3633',m='#44534e',g='#57675f',l='#a3aa9b',s='#15181a',b='#30363a');im=Image.new('RGBA',(16,16))
    for y,line in enumerate(PACK):
        for x,c in enumerate(line):
            if c!='.': im.putpixel((x,y),H(tone[c]))
    return im

if __name__=='__main__':
    ASSETS=Path(__file__).resolve().parents[3]/'src/main/resources/assets/lao_t2_brownie';check='--check' in sys.argv
    quads=mesh();art=atlas();ID='lao_t2_brownie:block/tent'
    files={'geo/tent.mesh.json':quads,'blockstates/tent.json':dict(variants={'':dict(model=ID)}),
        # Drawn by TentRenderer. The model only names the texture of the particles.
        'models/block/tent.json':dict(textures=dict(particle=ID+'_cloth')),'models/item/tent.json':dict(parent='item/generated',textures=dict(layer0='lao_t2_brownie:item/tent'))}
    for name,data in files.items():
        path=ASSETS/name;raw=json.dumps(data,separators=(',',':')).encode()
        if check: assert path.read_bytes()==raw,path
        else: path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(raw)
    for name,im in(('block/tent',art),('block/tent_cloth',art.crop((250,60,266,76))),('item/tent',icon()),*((f'block/tent_{f.__name__}',tile(f)) for f in(lining,tarp,flap,pole,cord))):
        path=ASSETS/f'textures/{name}.png'
        if check: assert Image.open(path).convert('RGBA').tobytes()==im.tobytes(),path
        else: path.parent.mkdir(parents=True,exist_ok=True);im.save(path)
    print(*(f'{k} {len(v)}' for k,v in quads.items()),'quads,','checked' if check else 'written')
