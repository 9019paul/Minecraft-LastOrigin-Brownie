"""Check the rebuilt editor models, game assets and ground contacts (standard library only)."""
from pathlib import Path
from math import cos, radians, sin
import json

here = Path(__file__).resolve().parent
assets = here.parents[2]/'src/main/resources/assets/lao_t2_brownie'
def read(path):
    return json.loads(path.read_bytes())

before = read(here.parent/'blocky_v2/equipped/brownie.geo.json')['minecraft:geometry'][0]['bones']
after = read(assets/'geo/brownie.geo.json')['minecraft:geometry'][0]['bones']
assert len(before)==len(after)==36
for a,b in zip(before,after):
    if a.get('parent')!='rifle_root':
        assert a==b
        continue
    assert a['pivot']==b['pivot'] and len(a['cubes'])==len(b['cubes'])
    for cube in b['cubes']:
        assert not any(cube.get('rotation',[])) and min(cube['size'])>0
        assert len(cube['uv'])==6
        for face in cube['uv'].values():
            for start,length in zip(face['uv'],face['uv_size']):
                assert length and 0<=start<=256 and 0<=start+length<=256
for variant,n in [('body',142),('equipped',157)]:
    model = read(here/variant/'brownie.bbmodel')
    assert len({e['uuid'] for e in model['elements']})==n
    assert model['textures'][0]['source'].startswith('data:image/png;base64,')
    assert len({a['uuid'] for a in model['animations']})==len(model['animations'])
clips = read(assets/'animations/brownie_kneel.animation.json')['animations']
assert len(clips)==4
for clip in clips.values():
    assert set(clip['bones']) <= {b['name'] for b in after}
transition = clips['animation.brownie.knee_transition']['bones']
for t,offset in transition['root']['position'].items():
    height = 12+offset[1]
    for side in ('left','right'):
        thigh = -radians(transition['leg_'+side]['rotation'][t][0])
        shin = thigh-radians(transition['leg_bot_'+side]['rotation'][t][0])
        sole = height-5.2*cos(thigh)-6.8*cos(shin)+2.65*sin(shin)
        assert abs(sole)<.001, (t,side,sole)
        for clip in clips.values():
            if clip['bones'] is transition: continue
            for name,track in transition.items():
                for channel,data in track.items():
                    assert clip['bones'][name][channel]==data['1.0']
reload = read(assets/'animations/brownie_reload.animation.json')['animations']
assert set(reload)=={'animation.brownie.rifle.reload','animation.brownie.rifle.reload.prone'}
for clip in reload.values():
    assert set(clip['bones']) <= {b['name'] for b in after}
    for track in clip['bones'].values():
        keys = track['rotation']
        assert keys['0.0']==keys[str(float(clip['animation_length']))]==[0,0,0]
print('V2 geometry, UV, tracks, 33 ground-contact samples and 3 matching lower body poses OK')
