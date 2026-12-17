"""Rebuild the two editable variants from the untouched R01 sources."""
from pathlib import Path
from copy import deepcopy
import json, uuid, shutil, base64, zipfile

OUT=Path(__file__).resolve().parent
BASE=OUT.parent

# Bottom to top. (top height, inner X, outer X, front Z, back Z).
# Side pieces use distances from the centerline. None denotes a centered piece.
def profile(name):
    stem=name.removesuffix('_left').removesuffix('_right')
    return {
        'thigh': (6.8,[(8.1,.43,3.27,-1.88,1.74),(9.75,.33,3.43,-2.03,1.91),(12.04,.22,3.54,-2.09,2.10)]),
        'pelvis_bodysuit': (11.6,[(13.4,None,3.58,-2.10,2.16),(14.42,None,3.29,-1.99,2.0),(15.62,None,2.82,-1.79,1.78)]),
        'waist_pouch': (12.08,[(14.45,1.04,2.54,-2.74,-1.65)]),
        'rear_belt_pack': (12.43,[(14.51,None,2.17,1.65,3.16)]),
        'jacket_hip_flap': (10.25,[(13.6,3.48,4.13,-2.29,2.43),(14.65,3.18,3.8,-2.20,2.21),(15.58,2.72,3.32,-2.05,2.08)]),
        'jacket_front_skirt': (10.58,[(13.6,2.64,3.94,-2.59,-1.91),(14.65,2.44,3.66,-2.49,-1.82),(15.58,2.01,3.19,-2.31,-1.59)]),
        'cargo_pocket': (10.7,[(13.52,4.03,4.84,-1.5,1.64)]),
        'jacket_back_hem': (10.4,[(13.51,None,3.72,1.92,2.85),(14.66,None,3.42,1.82,2.60),(15.6,None,3.01,1.63,2.21)]),
        'midriff': (15.25,[(16.86,0,2.37,-1.71,1.57),(18.13,0,2.55,-1.91,1.79),(19.3,0,2.84,-2.11,1.92)]),
        'chest_core': (19,[(21.63,None,3.03,-2.19,2.05),(23.2,None,3.13,-2.06,2.07)]),
        'chest_bust': (18.65,[(19.22,None,2.32,-2.69,-1.48),(20.72,None,2.64,-3.26,-1.5),(21.3,None,2.53,-2.88,-1.45)]),
        'jacket_lapel': (15.38,[(17.05,1.87,2.93,-2.18,-1.39),(18.44,2.05,3.13,-2.36,-1.51),(21.57,2.45,3.48,-2.81,-1.63),(23.22,2.20,3.59,-2.51,-1.63)]),
        'jacket_side': (15.34,[(17.05,2.27,2.87,-1.94,1.86),(18.44,2.44,3.10,-2.02,2.02),(20.68,2.78,3.39,-2.14,2.24),(23.17,2.88,3.59,-2.18,2.33)]),
        'jacket_back': (15.35,[(17.05,None,2.81,1.45,1.99),(18.44,None,3,1.57,2.17),(20.68,None,3.24,1.74,2.41),(23.34,None,3.48,1.85,2.56)]),
        'jacket_epaulet': (22.73,[(23.55,2.38,4.14,-2.2,2.19)]),
        'hood_back_main': (20.62,[(22,None,3.19,2,3.91),(23.97,None,3.63,2,4.37)]),
        'hood_back_lower_fold': (19.59,[(21.22,None,2.64,2.1,3.60)]),
        'hood_collar': (22.32,[(23.67,2.38,4.52,-1.55,2.64),(24.94,2.08,4.83,-1.54,2.53)]),
        'bang_center': (27.72,[(28.47,None,.70,-4.46,-3.77),(31.63,None,1.12,-4.51,-3.83)]),
        'bang_mid': (27.77 if name.endswith('_left') else 28.04,[(28.86,1.20,2.39,-4.37,-3.71),(31.60,1.05,2.41,-4.38,-3.74)]),
        'bang_outer': (27.53,[(28.63,2.61,3.69,-4.29,-3.66),(31.5,2.32,3.72,-4.31,-3.69)]),
        'bob_side_upper': (26.6,[(31.51,3.55,4.66,-3.57,3.97)]),
        'bob_side_lower': (23.96,[(25.27,3.51,4.16,-3.14,3.76),(26.81,3.54,4.49,-3.28,3.84)]),
        'bob_cheek_lock': (24.12,[(25.23,3.08,3.93,-4.03,-3.01),(28.56,2.99,4.28,-4.15,-3.08)]),
        'bob_back_upper': (26.73,[(31.78,None,4.06,3.48,4.82)]),
        'bob_back_lower': (23.94,[(25.34,None,3.47,3.41,4.29),(26.92,None,3.85,3.35,4.59)]),
        'bob_back_corner': (24.62,[(26.7,3.21,4.22,2.72,4.21),(31.21,3.21,4.51,2.75,4.48)]),
        'headset_band_top': (31.56,[(32.92,None,4.35,-2.64,-.41)]),
        'headset_arm': (29.09,[(32.45,3.79,4.91,-2.76,-.73)]),
        'headset_pod': (26.68,[(29.59,4.19,5.26,-2.39,-.25)]),
        'goggle_bridge': (31.93,[(33.38,None,1.04,-4.14,-1.75)]),
        'goggle_housing': (31.66,[(33.95,.92,3.38,-4.40,-1.16)]),
        'goggle_lens_barrel': (32.20,[(33.82,1.29,3.01,-4.86,-2.84)])
    }.get(stem)

def split(c):
    spec=profile(c['name'])
    if not spec: return [c]
    bottom,steps=spec
    y=bottom
    parts=[]
    for i,(top,inner,outer,front,back) in enumerate(steps):
        p=deepcopy(c)
        if i:
            p['name']+=f'_tier{i+1}'
            p['uuid']=str(uuid.uuid5(uuid.UUID(c['uuid']),p['name']))
        x0,x1=(-outer,outer) if inner is None else ((-outer,-inner) if c['name'].endswith('_left') else (inner,outer))
        p.update({'from':[x0,y,front],'to':[x1,top,back],'rotation':[0,0,0]})
        # Keep one continuous vertical strip of the original cloth/hair on split faces.
        for side in ('north','east','south','west'):
            uv=p['faces'][side]['uv']
            v,h=uv[1],uv[3]-uv[1]
            uv[1],uv[3]=[round(v+h*(steps[-1][0]-t)/(steps[-1][0]-bottom),5) for t in (top,y)]
        parts.append(p)
        y=top
    return parts

def geometry(c):
    a,b=c['from'],c['to']
    result={'origin':[-b[0],a[1],a[2]],'size':[round(q-p,6) for p,q in zip(a,b)],'uv':{}}
    for k,f in c['faces'].items():
        u,v,U,V=f['uv']
        if k in ('up','down'):u,v,U,V=U,V,u,v
        result['uv'][k]={'uv':[u,v],'uv_size':[round(U-u,6),round(V-v,6)]}
    return result

def build(armed):
    folder=BASE/('rifle_shooting' if armed else 'r01_c1')
    out=OUT/('equipped' if armed else 'body')
    out.mkdir(exist_ok=True)
    data=json.loads(next(folder.glob('*.bbmodel')).read_bytes())
    geo=json.loads(next(folder.glob('*.geo.json')).read_bytes())
    bones={b['name']:b for b in geo['minecraft:geometry'][0]['bones']}
    groups={b['uuid']:b['name'] for b in data.get('groups',[])}
    old={c['uuid']:c for c in data['elements']}
    changes={k:split(c) for k,c in old.items()}
    def visit(node):
        b=bones[groups[node['uuid']] if armed else node['name']]
        src=iter(b.get('cubes',[])); cubes=[]; children=[]
        for sub in node['children']:
            if isinstance(sub,dict):
                visit(sub); children.append(sub); continue
            orig=next(src);c=old[sub]
            assert max(abs(q-p) for q,p in zip(orig['origin'],[-c['to'][0],*c['from'][1:]]))<1e-4,c['name']
            for new in changes[sub]:
                children.append(new['uuid'])
                cubes.append(orig if new is c else geometry(new))
        assert next(src,None) is None
        if cubes:b['cubes']=cubes
        node['children']=children
    for t in data['outliner']:visit(t)
    data['elements']=[x for k in old for x in changes[k]]
    tex=data['textures'][0]
    tex.update(name='brownie.png',relative_path='brownie.png',path='')
    png=next(folder.glob('*.png')).read_bytes()
    tex['source']='data:image/png;base64,'+base64.b64encode(png).decode()
    (out/'brownie.png').write_bytes(png)
    shutil.copyfile(next(folder.glob('*.animation.json')),out/'brownie.animation.json')
    for f,obj in [('brownie.bbmodel',data),('brownie.geo.json',geo)]:
        (out/f).write_text(json.dumps(obj,separators=(',',':')),encoding='utf-8')
    for c in data['elements']:
        assert all(u>v for u,v in zip(c['to'],c['from']))
        for face in c['faces'].values():
            x,y,X,Y=face['uv']
            assert x!=X and y!=Y and all(0<=a<=256 for a in (x,y,X,Y)),c['name']
    print(out.name,len(old),len(data['elements']),len(bones),len(data['animations']))
if __name__=='__main__':
    build(False);build(True)
    with zipfile.ZipFile(OUT/'Brownie_Blocky_v2.zip','w',zipfile.ZIP_DEFLATED) as pack:
        pack.writestr('pack.mcmeta',json.dumps({'pack':{'pack_format':34,'description':'T-2 Brownie | Blocky silhouette v2'}}))
        pack.write(OUT/'equipped/brownie.geo.json','assets/lao_t2_brownie/geo/brownie.geo.json')
