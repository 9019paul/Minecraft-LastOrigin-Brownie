"""Check the saved joint guide, exchange geometry, UVs and hinge markers."""
import base64
import json
import math
from pathlib import Path

from PIL import Image


def verify():
    folder = Path(__file__).resolve().parent
    model = json.loads((folder / "placeholder_joint_rig.bbmodel").read_text())
    geometry = json.loads((folder / "placeholder_joint_rig.geo.json").read_text())
    atlas = folder / "placeholder_joint_rig.png"
    texture, = model["textures"]
    assert (folder / texture["relative_path"]).resolve() == atlas
    assert base64.b64decode(texture["source"].split(",", 1)[1]) == atlas.read_bytes()
    bitmap = Image.open(atlas).convert("RGBA")
    mesh, = geometry["minecraft:geometry"]
    assert bitmap.size == (mesh["description"]["texture_width"], mesh["description"]["texture_height"])
    groups = {g["uuid"]: g for g in model["groups"]}
    cubes = {e["uuid"]: e for e in model["elements"]}
    bones = {b["name"]: b for b in mesh["bones"]}
    assert len(groups) == len(model["groups"]) == len(bones) == len(mesh["bones"])
    assert len(cubes) == len(model["elements"])
    visited, pixels = set(), set()

    def visit(node, parent=None):
        key = node["uuid"]
        assert key not in visited
        visited.add(key)
        group = groups[key]
        bone = bones[group["name"]]
        x, y, z = group["origin"]
        assert bone["pivot"] == [-x, y, z] and bone.get("parent") == parent
        local = [k for k in node["children"] if isinstance(k, str)]
        for eid, cube in zip(local, bone.get("cubes", []), strict=True):
            assert eid not in visited
            visited.add(eid)
            element = cubes[eid]
            lo, hi = element["from"], element["to"]
            assert cube["origin"] == [-hi[0], lo[1], lo[2]]
            assert all(math.isclose(b-a, s) for a, b, s in zip(lo, hi, cube["size"]))
            assert len(element["faces"]) == 6 and element["faces"].keys() == cube["uv"].keys()
            for face, data in element["faces"].items():
                a, b, c, d = data["uv"]
                assert data["texture"] == 0
                assert cube["uv"][face] == {"uv": [a,b], "uv_size": [c-a,d-b]}
                assert 0 <= a < c <= bitmap.width and 0 <= b < d <= bitmap.height
                tile = {(s,t) for s in range(a,c) for t in range(b,d)}
                assert pixels.isdisjoint(tile)
                assert all(bitmap.getpixel(p)[3] == 255 for p in tile)
                pixels.update(tile)
        for child in node["children"]:
            if isinstance(child, dict):
                visit(child, group["name"])

    root, = model["outliner"]
    visit(root)
    assert visited == set(groups) | set(cubes)
    # The parent bar ends exactly on the hinge. Its child marker stays centered
    # there when we rotate the child branch around the local X axis.
    for side in ("left", "right"):
        for hinge, tip in (("forearm", "hand"), ("lower_leg", "foot")):
            joint = bones[f"{hinge}_{side}"]
            pivot = joint["pivot"]
            marker = joint["cubes"][0]
            assert all(math.isclose(a+b/2,c) for a,b,c in zip(marker["origin"], marker["size"], pivot))
            bar = bones[joint["parent"]]["cubes"][1]
            x,y,z = bar["origin"]
            w,_,d = bar["size"]
            assert all(math.isclose(a,b) for a,b in zip((x+w/2,y,z+d/2), pivot))
            distal = bones[f"{tip}_{side}"]
            assert distal["parent"] == joint["name"]
            dy, dz = (distal["pivot"][i] - pivot[i] for i in (1,2))
            assert dy < 0 and dz == 0
            for angle in (30,60,90):
                t = math.radians(angle)
                assert math.isclose(math.hypot(dy*math.cos(t),dy*math.sin(t)), abs(dy))
    print(f"PASS: {len(bones)} bones, {len(cubes)} markers, {len(cubes)*6} faces, four hinges")


if __name__ == "__main__":
    verify()
