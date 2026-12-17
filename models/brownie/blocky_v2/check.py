"""Validate references, rig continuity and matching game geometry for both variants."""
from shape import BASE, OUT
from pathlib import Path
from collections import Counter
import json,base64,zipfile
def read(p):return json.loads(p.read_bytes())
def links(nodes):
    result=[]
    for node in nodes:
        if isinstance(node,str): result.append(node)
        else: result+=links(node['children'])
    return result
def rig(geo):
    return [{k:v for k,v in b.items() if k!='cubes'} for b in geo]
def cubes(geo):
    return {b['name']:b.get('cubes',[]) for b in geo}
def same_geometry(a,b):
    if isinstance(a,dict):
        return a.keys()==b.keys() and all(same_geometry(a[k],b[k]) for k in a)
    if isinstance(a,list):
        return len(a)==len(b) and all(same_geometry(u,v) for u,v in zip(a,b))
    if isinstance(a,(float,int)):return abs(a-b)<1e-10
    return a==b
def getgeo(folder):
    return read(next(folder.glob('*.geo.json')))['minecraft:geometry'][0]['bones']
for src,target in [('r01_c1','body'),('rifle_shooting','equipped')]:
    old=BASE/src; new=OUT/target
    before=read(next(old.glob('*.bbmodel')))
    after=read(new/'brownie.bbmodel')
    oldgeo,geo=getgeo(old),getgeo(new)
    assert rig(oldgeo)==rig(geo)
    assert after['animations']==before['animations']
    assert after.get('groups')==before.get('groups')
    assert (new/'brownie.animation.json').read_bytes()==next(old.glob('*.animation.json')).read_bytes()
    assert (new/'brownie.png').read_bytes()==next(old.glob('*.png')).read_bytes()==base64.b64decode(after['textures'][0]['source'].split(',')[1])
    ids=[c['uuid'] for c in after['elements']]
    assert Counter(links(after['outliner']))==Counter(ids)
    assert len(set(ids))==len(ids)==sum(len(b.get('cubes',[]))for b in geo)
    assert set(c['uuid']for c in before['elements']).issubset(ids)
    for clip in read(new/'brownie.animation.json')['animations'].values():
        assert set(clip['bones']).issubset(cubes(geo))
    for b in geo:
        for cube in b.get('cubes',[]):
            assert min(cube['size'])>0 and len(cube['uv'])==6
            for f in cube['uv'].values():
                for start,length in zip(f['uv'],f['uv_size']):
                    assert length and 0<=start<=256 and 0<=start+length<=256
    print(target,len(ids),'cubes',len(geo),'bones',len(after['animations']),'clips OK')
    if target=='body': basic=cubes(geo)
    else:
        assert all(same_geometry(cubes(geo)[key],value) for key,value in basic.items())
        assert all(cubes(geo)[key]==cubes(oldgeo)[key] for key in cubes(geo).keys()-basic.keys())
with zipfile.ZipFile(OUT/'Brownie_Blocky_v2.zip') as z:
    assert z.testzip() is None
    assert z.read('assets/lao_t2_brownie/geo/brownie.geo.json')==(OUT/'equipped/brownie.geo.json').read_bytes()
print('resource pack OK')
