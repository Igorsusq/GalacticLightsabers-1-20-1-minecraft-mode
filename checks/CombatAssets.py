"""Run from any directory with Python 3, no dependencies or game client required."""
import json
import math
from pathlib import Path
import struct
from itertools import product

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/galacticlightsabers"


def asset(path):
    return json.loads((ASSETS / path).read_text(encoding="utf-8"))


def multiply(a, b):
    return [sum(a[i * 4 + k] * b[k * 4 + j] for k in range(4)) for i, j in product(range(4), repeat=2)]


def check_clips():
    chain = ["Root", "Torso", "Chest", "Shoulder_R", "Arm_R", "Hand_R", "Tool_R"]
    names = "left right thrust retreat staff_sweep dual_cut bind deflect rising overhead diagonal riposte"
    for name in names.split():
        joints = asset("animmodels/animations/saber/" + name + ".json")["animation"]
        tracks = {joint["name"]: joint for joint in joints}
        assert len(tracks) == 20
        for joint in joints:
            times = joint["time"]
            assert len(times) == len(joint["transform"]) == 5
            assert times == sorted(set(times))
            for m in joint["transform"]:
                assert len(m) == 16 and all(map(math.isfinite, m))
                for i, j in product(range(3), repeat=2):
                    dot = sum(m[4*i+k] * m[4*j+k] for k in range(3))
                    assert abs(dot - int(i == j)) < .00001, (name, joint["name"])
        for index in range(5):
            mat = tracks["Root"]["transform"][index]
            for joint in chain[1:]:
                mat = multiply(mat, tracks[joint]["transform"][index])
            # Export space is Z-up. Do not let a keyframe put the grip behind the torso.
            assert mat[7] < -.25 and .8 < mat[11] < 2, (name, index, mat)
            if index == 2 and name not in ("staff_sweep", "bind", "deflect"):
                # Epic's -90 degree hand basis and the item's -10 degree display transform.
                tilt = math.radians(-100)
                assert mat[5]*math.cos(tilt) + mat[6]*math.sin(tilt) < -.9, name
    clips = asset("animations/plo_koon.animation.json")["animations"]
    assert len({json.dumps(clips[f"animation.plo_koon.cut_{i}"]) for i in range(1,13)}) == 12
    for name, clip in clips.items():
        for bone in clip["bones"].values():
            for keys in bone.values():
                times = list(map(float, keys))
                assert times == sorted(set(times)) and times[-1] <= clip["animation_length"], name
    print("12 Epic clips and",len(clips),"GeckoLib clips OK")


def check_rifle():
    gun = asset("models/item/e11_blaster.json")
    assert len(gun["elements"]) == 72
    display = asset("models/item/blaster_base.json")["display"]
    assert gun["parent"] == "galacticlightsabers:item/blaster_base"
    for side in ("left", "right"):
        assert display["thirdperson_" + side + "hand"]["rotation"][1] == 0
    atlas = ASSETS / "textures" / (gun["textures"]["atlas"].split(":")[1] + ".png")
    assert struct.unpack(">II", atlas.read_bytes()[16:24]) == (128,128)
    for el in gun["elements"]:
        assert all(-16 <= x < y <= 32 for x, y in zip(el["from"], el["to"]))
        assert len(el["faces"]) == 6
        for face in el["faces"].values():
            assert face["texture"] == "#atlas"
            x, y, u, v = face["uv"]
            assert x != u and y != v and all(0 <= n <= 16 for n in face["uv"])
    print("E-11 geometry, texture, display and 432 UV rectangles OK")


if __name__ == "__main__":
    check_clips()
    check_rifle()
