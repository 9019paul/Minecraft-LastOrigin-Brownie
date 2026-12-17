"""Generate the game assets and editable variants without changing the approved V2 originals."""
import copy, json, math, sys, uuid
from pathlib import Path

out = Path(__file__).resolve().parent
base = out.parent / 'blocky_v2'
assets = out.parents[2] / 'src/main/resources/assets/lao_t2_brownie'
sys.path.insert(0, str(base))
from shape import geometry

def read(p):
    return json.loads(p.read_bytes())

def write(p, data):
    raw = json.dumps(data, separators=(',',':')).encode()
    if '--check' in sys.argv:
        assert p.read_bytes() == raw, p
    else:
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_bytes(raw)

def uid(text):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, 'brownie/bound_v2/' + text))

def straighten(model):
    geo = read(base/'equipped/brownie.geo.json')
    bones = {b['name']:b for b in geo['minecraft:geometry'][0]['bones']}
    groups = {g['uuid']:g['name'] for g in model['groups']}
    elements = {e['uuid']:e for e in model['elements']}
    prop = []
    def visit(node):
        bone = bones[groups[node['uuid']]]
        direct = [elements[c] for c in node['children'] if isinstance(c,str)]
        if bone.get('parent') == 'rifle_root':
            for cube in direct:
                cube['rotation'] = [0,0,0]
                for key in ['from','to']:
                    cube[key] = [round(v*8)/8 for v in cube[key]]
                assert all(b>a for a,b in zip(cube['from'],cube['to']))
            bone['cubes'] = list(map(geometry, direct))
            prop.extend(direct)
        for c in node['children']:
            if isinstance(c,dict): visit(c)
    visit(model['outliner'][0])
    assert len(prop)==15
    write(out/'equipped/brownie.geo.json', geo)
    write(assets/'geo/brownie.geo.json', geo)
    # Inventory icon also uses the supplied atlas. The attached stack is never put into a slot.
    def corner(v):
        return [round(8+(x-center)*.65,5) for x,center in zip(v,[4.9,13.5,-5.4])]
    write(assets/'models/item/bound_rifle.json', {
        'textures':{'body':'lao_t2_brownie:entity/brownie','particle':'#body'},
        'display':{'gui':{'rotation':[15,75,0]}},
        'elements':[{'from':corner(c['from']),'to':corner(c['to']),
          'faces':{k:{'uv':[x/16 for x in f['uv']],'texture':'#body'} for k,f in c['faces'].items()}}
          for c in prop]})

def lower(p):
    # Move the shin's authored front-edge pivot to the centre during flexion.
    height = 12 - 4.68*p
    tracks = {'root':{'position':[0,height-12,0]}}
    for side in ('left','right'):
        if side == 'left':
            thigh = math.degrees(math.acos((height-6.8)/5.2))
            shin = 0
        else:
            # Solve the back boot contact, allowing the toe to roll across the floor.
            shin = -93.5*p
            angle = math.radians(shin)
            knee = 6.8*math.cos(angle)-2.65*math.sin(angle)
            thigh = -math.degrees(math.acos(min(1,(height-knee)/5.2)))
        bend = shin-thigh
        a = math.radians(bend)
        tracks['leg_'+side]={'rotation':[-thigh,0,0]}
        tracks['leg_bot_'+side]={'rotation':[-bend,0,0],
            'position':[0,1.9*math.sin(a),1.9*(1-math.cos(a))]}
        tracks['foot_'+side]={'rotation':[0,0,0]}
    return tracks

def editor_clip(model, name, source):
    ids = {g['name']:g['uuid'] for g in model.get('groups',[])}
    def collect(n):
        if 'name' in n: ids[n['name']]=n['uuid']
        for c in n['children']:
            if isinstance(c,dict): collect(c)
    collect(model['outliner'][0])
    result = dict(model['animations'][0], name=name, uuid=uid(name), selected=False,
                  length=source['animation_length'], animators={})
    for bone, channels in source['bones'].items():
        keys = []
        for kind, sequence in channels.items():
            for t, (x,y,z) in (sequence if isinstance(sequence,dict) else {'0':sequence}).items():
                pt = dict(x=str(-x),y=str(-y if kind=='rotation' else y),z=str(z))
                keys.append(dict(channel=kind, time=float(t), data_points=[pt], color=-1,
                                 uuid=uid(name+bone+kind+t), interpolation='linear'))
        result['animators'][ids[bone]]=dict(name=bone,type='bone',keyframes=keys)
    model['animations'].append(result)

clips = {}
for folder in ('body','equipped'):
    armed = folder=='equipped'
    model = read(base/folder/'brownie.bbmodel')
    if armed: straighten(model)
    original = read(base/folder/'brownie.animation.json')['animations']
    prefix = 'animation.brownie.'+('rifle.' if armed else '')
    for src,dst in [('idle','kneel')]+([('fire.standing','fire.kneel')] if armed else []):
        clip = copy.deepcopy(original[prefix+src])
        tracks = clip['bones']
        tracks.update(lower(1))
        tracks['coat_flap_left']={'rotation':[37,0,-10]}
        tracks['coat_flap_right']={'rotation':[3,0,4]}
        if src=='idle':
            for key,delta in [('torso',6),('head',-5)]:
                for point in tracks[key]['rotation'].values(): point[0]+=delta
            if not armed:
                for key,delta in [('arm_left',-19),('arm_bot_left',-30),('arm_right',-8)]:
                    for point in tracks[key]['rotation'].values(): point[0]+=delta
        clips[prefix+dst]=clip
        editor_clip(model,prefix+dst,clip)
    write(out/folder/'brownie.bbmodel',model)
    print(folder,len(model['elements']),'cubes',len(model['animations']),'clips')
transition = {}
for i in range(33):
    phase = i/32
    for name, channels in lower(phase).items():
        for channel, value in channels.items():
            transition.setdefault(name,{}).setdefault(channel,{})[str(phase)] = value
clips['animation.brownie.knee_transition'] = dict(loop=False,animation_length=1,bones=transition)
write(assets/'animations/brownie_kneel.animation.json', {'format_version':'1.8.0','animations':clips})
