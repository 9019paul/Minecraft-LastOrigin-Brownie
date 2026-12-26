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

# Rotation offsets in degrees, keyed by seconds. The game adds them to the current armed pose, so the
# same upright clip works while standing, walking, running and kneeling. Both ends must stay at zero.
RELOAD = {
    'reload': {
        'arm_left': {0: [0, 0, 0], 0.22: [-14.8, 33.5, 14.3], 0.42: [-21.1, 34.5, 14.6], 0.58: [-17.1, 36, 17.1], 0.88: [12.7, 18.2, 16.2], 1.05: [11.7, 11.7, 11.8],
            1.32: [-22.5, 37.3, 18.2], 1.48: [-20.4, 34.1, 14.5], 1.6: [-20.3, 34.4, 14.6], 1.82: [-13.4, 14.4, 6.9], 2: [0, 0, 0]},
        'arm_bot_left': {0: [0, 0, 0], 0.22: [13.9, -0.4, -17.7], 0.42: [15, -1.8, -8.4], 0.58: [24.6, -1.1, -25.5], 0.88: [19.2, -0.2, -19.4], 1.05: [26.8, -1.9, -6.7],
            1.32: [32.2, -3.2, -25.7], 1.48: [15.2, -1.8, -8.6], 1.6: [14.9, -1.8, -8.2], 1.82: [13.2, -1.7, -6.9], 2: [0, 0, 0]},
        'hand_left': {0: [0, 0, 0], 0.22: [-0.4, -0.7, 11.3], 0.42: [0.9, -0.3, 6.4], 0.58: [0, -1, 15.1], 0.88: [-0.1, -0.8, 12.1], 1.05: [2.6, -0.1, 5],
            1.32: [1.2, -0.9, 14.4], 1.48: [0.9, -0.3, 6.5], 1.6: [0.9, -0.3, 6.3], 1.82: [0.9, -0.2, 4.5], 2: [0, 0, 0]},
        'rifle_root': {0: [0, 0, 0], 0.22: [-8.4, 7.6, -0.7], 0.42: [-14, 12.7, -2.7], 0.58: [-14.8, 12.8, -3], 0.88: [-13.3, 10.6, -2.2], 1.05: [-13.3, 10.6, -2.2],
            1.32: [-14.8, 12.8, -3], 1.48: [-11.7, 10.3, -1.7], 1.6: [-13.3, 10.6, -2.2], 1.82: [-3.9, 2.7, 0], 2: [0, 0, 0]},
        'head': {0: [0, 0, 0], 0.22: [5, -1.8, 0], 0.42: [9, -3.1, 0], 0.58: [10, -3.5, 0], 0.88: [11, -3.9, 0], 1.05: [11, -3.9, 0],
            1.32: [9, -3.1, 0], 1.48: [8, -2.8, 0], 1.6: [6, -2.1, 0], 1.82: [2, -0.7, 0], 2: [0, 0, 0]},
        'torso': {0: [0, 0, 0], 0.22: [1, -0.6, 0], 0.42: [2, -1.2, 0], 0.58: [2, -1.2, 0], 0.88: [3, -1.8, 0], 1.05: [3, -1.8, 0],
            1.32: [2, -1.2, 0], 1.48: [3, -1.8, 0], 1.6: [1, -0.6, 0], 1.82: [0.5, -0.3, 0], 2: [0, 0, 0]},
    },
    'reload.prone': {
        'arm_left': {0: [0, 0, 0], 0.25: [26.9, 9.8, -10.3], 0.42: [29.9, 17.4, -13.9], 0.6: [52.7, 13.4, -17.4], 0.75: [76.7, 20.6, -23.4], 0.9: [126.7, -23.9, 17.1],
            1.08: [130.9, -28.8, 18.8], 1.21: [76.7, 20.6, -23.4], 1.34: [49.5, 13, -16.6], 1.48: [30, 17.8, -14.1], 1.6: [29.9, 17.4, -13.9], 1.82: [18.9, 1.5, -4.5], 2: [0, 0, 0]},
        'arm_bot_left': {0: [0, 0, 0], 0.25: [-49.2, 7.1, 4.2], 0.42: [-47.7, 7.5, 4.8], 0.6: [-81.8, 11.8, 2], 0.75: [-110.3, 13.4, -4.5], 0.9: [-119.6, 9.3, -7.7],
            1.08: [-115.3, 9.3, -6.1], 1.21: [-110.3, 13.4, -4.5], 1.34: [-78.8, 11.4, 2.4], 1.48: [-49.1, 7.7, 4.8], 1.6: [-47.7, 7.5, 4.8], 1.82: [-34.6, 4.3, 3.6], 2: [0, 0, 0]},
        'hand_left': {0: [0, 0, 0], 0.25: [-4.2, 1.1, -7.3], 0.42: [-3.9, 1.1, -7.2], 0.6: [-8.4, 0.5, -6.4], 0.75: [-12.6, 0, -4.8], 0.9: [-14.1, -0.3, -8.9],
            1.08: [-13.4, -0.2, -9.6], 1.21: [-12.6, 0, -4.8], 1.34: [-8, 0.6, -6.5], 1.48: [-4.1, 1.1, -7.2], 1.6: [-3.9, 1.1, -7.2], 1.82: [-2.4, 1.4, -7.5], 2: [0, 0, 0]},
        'head': {0: [0, 0, 0], 0.25: [4, -2, 0], 0.42: [6, -3, 0], 0.6: [6, -3, 0], 0.75: [7, -3.5, 0], 0.9: [8, -4, 0],
            1.08: [8, -4, 0], 1.21: [7, -3.5, 0], 1.34: [6, -3, 0], 1.48: [5, -2.5, 0], 1.6: [4, -2, 0], 1.82: [1, -0.5, 0], 2: [0, 0, 0]},
    },
}
reload = {'animation.brownie.rifle.'+name: dict(loop=False, animation_length=2, bones={
    bone:{'rotation':{str(float(t)):v for t,v in keys.items()}} for bone,keys in tracks.items()})
    for name,tracks in RELOAD.items()}
write(assets/'animations/brownie_reload.animation.json', {'format_version':'1.8.0','animations':reload})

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
    if armed:
        # The upright offsets preview correctly on the armed bind pose. The prone set needs fire.prone below it.
        editor_clip(model,prefix+'reload',reload[prefix+'reload'])
        model['animations'][-1]['loop'] = 'once'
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
