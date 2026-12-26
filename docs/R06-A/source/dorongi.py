"""R06-A design study: hood and dorongi (straw rain cape) ghillie for the V2 model.

Writes the leaf atlas (128x128, two pixels per model unit) and the cubes per bone.
"""
import json,random,sys
from pathlib import Path
from PIL import Image
TONES={'dark':['#22301a','#324520','#435a2a','#567235'],'mid':['#31431f','#4a632c','#628038','#7f9f49'],
 'light':['#3e5524','#5f7d35','#7d9b47','#9dbb5c'],'dry':['#4a3f22','#6f6030','#90803f','#b3a25a']}
H=lambda c:tuple(int(c[i:i+2],16) for i in(1,3,5))+(255,)
A=Image.new('RGBA',(128,128),(0,0,0,0));P=A.load()
STRIP={}
def strip(name,tone,x0,y0,seed,w=64,h=21,dry=.2):
    r=random.Random(seed);x=0
    while x<w:
        t=[H(c) for c in TONES['dry' if r.random()<dry else tone]]
        k=r.choice([1,1,2,2]);n=h-r.choice([0,0,1,2,3,5,7]);knot=r.randrange(4,12) if r.random()<.45 else 99
        for i in range(k):
            for y in range(n-(r.choice([0,1,2]) if i else 0)):
                if x+i>=w: continue
                # Long straight stalks: shaded at the root, lighter to the tip, a leaf joint now and then.
                c=t[1] if y<4 else t[2] if (i==0 or y>n-6) else t[1]
                if y<2 and (x+i)%2: c=t[0]
                if y==knot or y==knot+9: c=t[3]
                elif y==knot+1 or y==knot+10: c=t[1]
                if y>=n-2: c=t[3]
                P[x0+x+i,y0+y]=c
        x+=k
        if r.random()<.16: x+=1                       # a gap, so the layer below shows
    STRIP[name]=(x0,y0,w,h)
for i,n in enumerate(['dark','mid','light','dry']):
    strip(n+'0',n,0,i*21,10+i);strip(n+'1',n,64,i*21,40+i)
def leafy(x0,y0,w,h,seed):
    r=random.Random(seed);b=[H(c) for c in TONES['dark']]
    for y in range(h):
        for x in range(w): P[x0+x,y0+y]=b[0] if (x*7+y*3)%4 else b[1]
    for _ in range(int(w*h/14)):
        t=[H(c) for c in TONES[r.choice(['dark','mid','mid','light','dry'])]];x,y=r.randrange(w),r.randrange(h);n=r.randrange(3,7)
        for i in range(n): P[x0+x,y0+(y+i)%h]=t[1+(i>1)+(i==n-1)]
leafy(0,84,64,28,3)
SPR=["...a....","..aba...",".abca.a.","..bcaba.","...cbca.","..acb...","...c....","...c...."],["....a...","...aba..",".a.bca..","abacb...",".bcca...","..cb....","...c....","...c...."]
for k,tone in enumerate(['mid','light','dark','dry']):
    t=[H(c) for c in TONES[tone]]
    for j,s in enumerate(SPR):
        for y,row in enumerate(s):
            for x,ch in enumerate(row):
                if ch!='.': P[(k*2+j)*8+x,112+y]={'a':t[3],'b':t[2],'c':t[1]}[ch]
for y in range(6):
    for x in range(64): P[x,120+y]=H(['#5a4d2a','#8a7a48','#a8965c','#8a7a48','#6d5f36','#453a1f'][y] if (x+y)%4 else '#5a4d2a')
PX=2
class Suit:
    def __init__(s,seed): s.c={};s.r=random.Random(seed)
    def add(s,piece,bone,o,sz,uv,rot=None,piv=None):
        c=dict(origin=[round(float(v),3) for v in o],size=[round(float(v),3) for v in sz],uv=uv)
        if rot: c['rotation']=rot;c['pivot']=[round(float(v),3) for v in piv]
        s.c.setdefault((piece,bone),[]).append(c)
    def patch(s,name,w,h):
        x0,y0,W,H=STRIP.get(name) or {'leaf':(0,84,64,28),'band':(0,120,64,6)}[name]
        w=min(max(1,round(w*PX)),W);h=min(max(1,round(h*PX)),H)
        return x0+s.r.randrange(W-w+1),(y0 if name in STRIP or name=='band' else y0+s.r.randrange(H-h+1)),w,h
    def shell(s,piece,bone,lo,hi,mat='leaf',skip=()):
        sx,sy,sz=[hi[i]-lo[i] for i in range(3)];uv={}
        for f,(w,h) in dict(north=(sx,sy),south=(sx,sy),east=(sz,sy),west=(sz,sy),up=(sx,sz),down=(sx,sz)).items():
            if f in skip: continue
            x,y,pw,ph=s.patch(mat,w,h);uv[f]=dict(uv=[x,y],uv_size=[pw,ph])
        s.add(piece,bone,lo,[sx,sy,sz],uv)
    def flap(s,piece,bone,side,a,b,at,top,drop,tone,tilt=9,flip=True):
        """Hanging fringe on one side. a..b along the face, at = depth, top = upper edge."""
        w=b-a;x,y,pw,ph=s.patch(tone,w,drop)
        q=dict(uv=[x,y],uv_size=[pw,ph]);m=dict(uv=[x+pw,y],uv_size=[-pw,ph])
        if side in('north','south'):
            t=tilt if side=='north' else -tilt
            s.add(piece,bone,[a,top-drop,at],[w,drop,0],dict(north=q,south=m),[t,0,0],[(a+b)/2,top,at])
        else:
            t=tilt if side=='west' else -tilt      # west is +x in this format's face names
            s.add(piece,bone,[at,top-drop,a],[0,drop,w],dict(east=q,west=m),[0,0,t],[at,top,(a+b)/2])
    def tufts(s,piece,bone,side,a,b,at,top,drop,tones,tilt=12,width=2.4,wild=7):
        """The fringe split into clumps with their own length and angle."""
        n=max(1,round((b-a)/width));w=(b-a)/n
        for i in range(n):
            d=drop*s.r.uniform(.72,1.18);x=a+i*w
            s.flap(piece,bone,side,x-.25,x+w+.25,at+(s.r.uniform(0,.28))*(-1 if side in('north','east') else 1),top+s.r.uniform(-.35,.35),min(d,10.4),s.r.choice(tones)+s.r.choice('01'),tilt+s.r.uniform(-wild,wild))
    def ring(s,piece,bone,lo,hi,top,drop,tones,sides='nsew',out=.1,tilt=12,width=2.4,wild=7):
        for k in sides:
            if k=='n': s.tufts(piece,bone,'north',lo[0]-.1,hi[0]+.1,lo[2]-out,top,drop,tones,tilt,width,wild)
            if k=='s': s.tufts(piece,bone,'south',lo[0]-.1,hi[0]+.1,hi[2]+out,top,drop,tones,tilt,width,wild)
            if k=='e': s.tufts(piece,bone,'west',lo[2]-.1,hi[2]+.1,hi[0]+out,top,drop,tones,tilt,width,wild)
            if k=='w': s.tufts(piece,bone,'east',lo[2]-.1,hi[2]+.1,lo[0]-out,top,drop,tones,tilt,width,wild)
    def sprig(s,piece,bone,p,size,k,yaw=0,lean=0):
        x=(k%8)*8;q=dict(uv=[x,112],uv_size=[8,8]);m=dict(uv=[x+8,112],uv_size=[-8,8])
        for a in(yaw,yaw+90): s.add(piece,bone,[p[0]-size/2,p[1],p[2]],[size,size,0],dict(north=q,south=m),[lean,a,0],p)
    def geo(s): return [dict(piece=p,bone=b,cubes=c) for (p,b),c in s.c.items()]
def mir(lo,hi): return [-hi[0],lo[1],lo[2]],[-lo[0],hi[1],hi[2]]
L=('left',1),('right',-1)
def side(lo,hi,s): return (lo,hi) if s>0 else mir(lo,hi)
T=('dark','mid','mid','mid','light')
def dorongi(g,long=0):
    """Hood and straw rain cape. Everything hangs from the head, chest and coat tails, so the arms move freely below it."""
    # Hood: strands run from the crown down onto the shoulders.
    B=[([-5.2,24.2,-1.0],[5.2,30.8,5.1]),([-4.8,30.8,-.8],[4.8,32.4,4.95]),([-3.9,32.4,-.4],[3.9,33.5,3.9])]
    for lo,hi in B: g.shell('head','head',lo,hi,skip=('north','down'))
    g.ring('head','head',*B[2],33.7,6.4,T,'sew',tilt=36,width=2.4,wild=6)
    g.ring('head','head',*B[1],32.0,9.4,T,'sew',tilt=13,width=2.4,wild=4)
    g.ring('head','head',*B[0],28.6,8.4,T,'sew',tilt=10,width=2.4,wild=4)
    for x0,x1 in((-5.7,-4.1),(4.1,5.7)):
        g.tufts('head','head','north',x0,x1,-1.3,32.6,8.0,T,9,1.6);g.tufts('head','head','north',x0,x1,-1.5,28.6,7.4,T,11,1.6)
    # Yoke over the shoulders, open at the throat.
    g.shell('chest','torso',[-5.0,23.3,-1.6],[5.0,24.5,4.5],skip=('down','north'))
    g.shell('chest','torso',[-6.7,21.0,-1.8],[6.7,23.3,4.7],skip=('down','north'))
    for s in(1,-1):
        a,b=side([2.0,21.0,-3.5],[6.7,23.3,-1.8],s);g.shell('chest','torso',a,b,skip=('down','south'))
        a,b=side([2.2,23.3,-3.2],[4.9,24.1,-1.6],s);g.shell('chest','torso',a,b,skip=('down','south'))
    # Tiers, lowest first: back, sides, then the two front edges.
    back=[(24.8,4.8,4.6,7.8,20),(22.2,6.7,4.8,8.8,11),(19.0,7.0,5.0,8.8,8)]
    for top,x,z,d,t in back[::-1]: g.tufts('chest','torso','south',-x,x,z,top,d,T,t,2.1,5)
    for s in(1,-1):
        k='west' if s>0 else 'east'
        for top,x,d,t in((18.6,7.5,6.6+long,7),(21.8,6.9,8.2,15),(23.9,5.3,6.8,38)): g.tufts('chest','torso',k,-3.2,4.8,s*x,top,d,T,t,2.1,5)
        for top,x0,x1,z,d,t in((18.0,3.0,7.4,-3.5,7.0+long,8),(21.2,2.5,7.0,-3.6,7.6,10),(24.0,2.1,5.6,-3.3,6.6,17)):
            a,b=(x0,x1) if s>0 else(-x1,-x0);g.tufts('chest','torso','north',a,b,z,top,d,T,t,1.8,5)
    # Tail on the coat flaps, so it swings with the jacket.
    g.tufts('chest','coat_flap_back','south',-5.4,5.4,3.6,15.6,8.2+long,T,9,2.1,5);g.tufts('chest','coat_flap_back','south',-4.6,4.6,3.3,13.6,7.6+long,T,7,2.1,5)
    # Straw rope at the throat.
    g.shell('chest','torso',[-2.5,22.3,-4.0],[2.5,23.1,-3.5],'band');g.shell('chest','torso',[-.8,21.9,-4.4],[.6,23.3,-3.7],'band')
    g.shell('chest','torso',[-.9,19.2,-4.15],[-.3,22.0,-3.85],'band');g.shell('chest','torso',[.1,19.9,-4.15],[.6,22.0,-3.85],'band')
    for p,k in(((-4.6,30.6,2.6),2),((4.4,31.4,1.4),0),((1.8,32.6,3.4),3)): g.sprig('head','head',p,3.4,k,g.r.uniform(0,60),g.r.uniform(-16,16))
    for p,k,s in(((5.6,22.6,1.6),0,1),((-5.4,22.6,2.2),2,-1),((2.6,23.6,4.4),3,1)): g.sprig('chest','torso',p,3.4,k,g.r.uniform(0,60),-14*s)
if __name__=='__main__':
    # Usage: python dorongi.py OUTPUT_FOLDER. Needs Pillow. Bones match brownie.geo.json.
    out=Path(sys.argv[1]);out.mkdir(parents=True,exist_ok=True)
    suit=Suit(11);dorongi(suit)
    (out/'dorongi.json').write_text(json.dumps(suit.geo()))
    A.save(out/'dorongi.png')
    print(sum(len(x['cubes']) for x in suit.geo()),'pieces')
