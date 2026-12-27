#!/usr/bin/env python3
"""The Static Moth: a moth whose wings show a dead channel, drawn to any light (cc_co_static_moth).

Front is -Z. It hovers about two blocks up with a wingspan near seven. Times match StaticMoth.java.
"""

import os
import sys

os.environ["ME_OUT"] = "corruption"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_co_kit import (SIDES, TAU, finish, hitbox_and_shadow, new_rig, seq, side_box,  # noqa: E402
                           wave, bob)

R = new_rig("cc_co_static_moth")

# ---------------------------------------------------------------- thorax, abdomen
R.bone("body", (0, 34, 0), "turn")
R.box("body", (-7, 28, -8), (7, 41, 6), "fuzz")
R.box("body", (-5, 40, -5), (5, 44, 4), "fuzz")
R.box("body", (-5.5, 25.5, -6), (5.5, 29, 4), "fuzz_pale")
R.box("body", (-9, 31, -11), (9, 43, -6), "fuzz_pale")                        # ruff
for s, side in SIDES:
    side_box(R, "body", s, 6.6, 9.4, 33, 40, -5, 2, "fuzz", rot=("z", 22.5 * s))
R.bone("abdo", (0, 32, 6), "body")
R.box("abdo", (-6, 26, 5), (6, 38, 14), "fuzz")
R.box("abdo", (-6.4, 25.6, 10.5), (6.4, 38.4, 12.5), "tvglow")
R.bone("abdo2", (0, 30, 14), "abdo")
R.box("abdo2", (-5, 24, 13), (5, 34, 22), "fuzz")
R.box("abdo2", (-5.4, 23.6, 18.5), (5.4, 34.4, 20.5), "tvglow")
R.bone("abdo3", (0, 28, 22), "abdo2")
R.box("abdo3", (-3.5, 23, 21), (3.5, 30, 29), "membrane")
R.box("abdo3", (-1.5, 24, 28), (1.5, 27, 34), "cord")

# ---------------------------------------------------------------- head, eyes, antennae, proboscis
R.bone("head", (0, 36, -10), "body")
R.box("head", (-6, 30, -19), (6, 41, -10), "fuzz_pale")
R.box("head", (-2, 40, -18), (2, 43, -12), "fuzz")
for s, side in SIDES:
    side_box(R, "head", s, 2.6, 9, 33, 40.5, -22, -15.5, "magglow")
    side_box(R, "head", s, 3.6, 8, 32, 33, -21, -16, "cord")
    ant = "ant_" + side
    R.bone(ant, (3 * s, 42, -15), "head", rotation=(-18, 0, -30 * s))
    side_box(R, ant, s, 2.4, 3.8, 41, 60, -15.8, -14.4, "cord")
    for k, y in enumerate((45, 49, 53, 57)):
        half = 4.4 - k * 0.6
        R.box(ant, (3.1 * s - half, y, -15.6), (3.1 * s + half, y + 1.2, -14.6), "fuzz_pale")
    side_box(R, ant, s, 1.8, 4.4, 59.4, 62, -16.4, -13.8, "tvglow")
R.bone("probo", (0, 31, -18), "head")
R.box("probo", (-1, 24.5, -20), (1, 31.5, -18.4), "cord")
R.box("probo", (-1, 22.5, -19), (1, 25, -15), "cord")

# ---------------------------------------------------------------- four wings
for s, side in SIDES:
    wing = "wing_" + side
    R.bone(wing, (6 * s, 38, -2), "body", rotation=(28, 0, 17 * s))
    side_box(R, wing, s, 6, 20, 37.4, 38.6, -10, 6, "membrane")
    side_box(R, wing, s, 20, 36, 37.3, 38.5, -16, 5, "membrane")
    side_box(R, wing, s, 36, 50, 37.4, 38.4, -20, -2, "membrane")
    side_box(R, wing, s, 50, 55, 37.5, 38.3, -23, -13, "tvnoise")
    side_box(R, wing, s, 22, 34, 37.5, 38.3, 5, 11, "membrane_pale")
    side_box(R, wing, s, 36, 46, 37.5, 38.3, -2, 3, "membrane_pale")
    side_box(R, wing, s, 14, 30, 37.0, 38.9, -8, 3, "tvnoise")
    side_box(R, wing, s, 6, 22, 37.0, 39.2, -12, -10, "cord")
    side_box(R, wing, s, 20, 38, 37.0, 39.2, -18, -16, "cord")
    side_box(R, wing, s, 36, 52, 37.0, 39.2, -22, -20, "cord")
    spot = "spot_" + side
    R.bone(spot, (40 * s, 38, -10), wing)
    side_box(R, spot, s, 33.6, 46.4, 36.9, 39.1, -16.4, -3.6, "cord")
    side_box(R, spot, s, 36, 44, 36.4, 39.6, -14, -6, "tvglow")
    side_box(R, spot, s, 38.4, 41.6, 36.0, 40.0, -11.6, -8.4, "black")

    hind = "hind_" + side
    R.bone(hind, (6 * s, 34, 4), "body", rotation=(14, 0, 5 * s))
    side_box(R, hind, s, 6, 20, 33.5, 34.5, 2, 18, "membrane_pale")
    side_box(R, hind, s, 18, 32, 33.4, 34.4, 8, 24, "membrane")
    side_box(R, hind, s, 32, 37, 33.5, 34.3, 12, 22, "tvnoise")
    side_box(R, hind, s, 20, 28, 33.0, 34.8, 13, 21, "cord")
    side_box(R, hind, s, 22, 26, 32.6, 35.2, 15, 19, "tvglow")
    side_box(R, hind, s, 22, 26, 33.6, 34.4, 24, 34, "membrane")

    legs = "legs_" + side
    R.bone(legs, (5 * s, 29, -2), "body")
    for z in (-7, -2, 3):
        side_box(R, legs, s, 4.6, 6.4, 22.5, 29, z, z + 1.8, "cord")
        side_box(R, legs, s, 6, 7.8, 15, 23.5, z - 1.6, z, "cord")
        side_box(R, legs, s, 6, 8.4, 13.4, 15.4, z - 3.4, z, "fuzz")

hitbox_and_shadow(R, 30, 48, 36, 36)


# ---------------------------------------------------------------- animations
def W(rz=0.0, rx=0.0, ry=0.0, spots=None, **more):
    """Both wing pairs: rz lifts the tips, rx turns the wings to face forward when negative, ry sweeps back."""
    pose = {"wing_r": (rx, ry, rz), "wing_l": (rx, -ry, -rz),
            "hind_r": (rx * 0.5, ry * 0.7, rz * 0.65), "hind_l": (rx * 0.5, -ry * 0.7, -rz * 0.65)}
    if spots is not None:
        pose["spot_r@s"] = (spots, 1.0, spots)
        pose["spot_l@s"] = (spots, 1.0, spots)
    for key, value in more.items():
        pose[key.replace("_p", "@p") if key.endswith("_p") else key] = value
    return pose


idle = R.anim("idle", 1.6, loop="loop", override=False)
for s, side in SIDES:
    wave(idle, "wing_" + side, (0, 0, 22 * s), rate=2)
    wave(idle, "hind_" + side, (0, 0, 16 * s), rate=2, phase=-0.1)
    wave(idle, "ant_" + side, (6, 0, 4 * s), rate=1, phase=0.2)
    wave(idle, "legs_" + side, (7, 0, 4 * s), rate=1, phase=0.4)
bob(idle, "body", 2.2, rate=2, phase=0.25)
wave(idle, "abdo", (5, 0, 0), rate=1)
wave(idle, "abdo2", (7, 0, 0), rate=1, phase=-0.15)
wave(idle, "probo", (10, 0, 0), rate=1)

walk = R.anim("walk", 0.8, loop="loop", override=False)
for s, side in SIDES:
    wave(walk, "wing_" + side, (0, 8 * s, 36 * s), rate=2)
    wave(walk, "hind_" + side, (0, 0, 26 * s), rate=2, phase=-0.12)
    wave(walk, "legs_" + side, (8, 0, 0), rate=1, base=(26, 0, 0))
    wave(walk, "ant_" + side, (5, 0, 0), rate=2, base=(-14, 0, 0))
wave(walk, "body", (4, 0, 0), rate=2, base=(12, 0, 0))
bob(walk, "body", 2.6, rate=2, phase=0.25)
wave(walk, "abdo", (6, 0, 0), rate=2)

spawn = R.anim("spawn", 2.4)
wrapped = W(rz=-66, ry=48, rx=-10, spots=0.3, body=(34, 0, 0), body_p=(0, -16, 0), head=(26, 0, 0),
            abdo=(36, 0, 0), abdo2=(34, 0, 0), legs_r=(40, 0, -18), legs_l=(40, 0, 18))
seq(spawn, [
    (0.0, wrapped),
    (0.7, W(rz=-62, ry=46, rx=-6, spots=0.4, body=(30, 0, 8), body_p=(0, -14, 0), head=(20, 0, 0),
            abdo=(30, 0, 0), abdo2=(30, 0, 0), legs_r=(30, 0, -14), legs_l=(30, 0, 14))),
    (1.0, W(rz=-50, ry=40, spots=0.6, body=(24, 0, -8), body_p=(0, -10, 0), head=(12, 0, 0),
            abdo=(22, 0, 0), abdo2=(24, 0, 0))),
    (1.5, W(rz=44, rx=-48, spots=2.0, body=(-18, 0, 0), body_p=(0, 8, 0), head=(-12, 0, 0))),
    (1.9, W(rz=-16, spots=1.2, body_p=(0, 2, 0))),
    (2.4, W(spots=1.0)),
])

gust = R.anim("gust", 3.0)
seq(gust, [
    (0.0, W(spots=1.0)),
    (0.45, W(rz=30, ry=22, body=(-10, 0, 0))),
    (0.95, W(rz=52, ry=40, rx=-14, spots=1.3, body=(-24, 0, 0), body_p=(0, 6, 4), head=(-10, 0, 0))),
    (1.08, W(rz=56, ry=44, rx=-16, spots=1.4, body=(-26, 0, 0), body_p=(0, 7, 5), head=(-10, 0, 0))),
    (1.2, W(rz=4, ry=-46, rx=-50, spots=1.8, body=(16, 0, 0), body_p=(0, 2, -6), head=(12, 0, 0),
            abdo=(-18, 0, 0))),
    (1.45, W(rz=-6, ry=-54, rx=-40, body=(18, 0, 0), body_p=(0, 0, -7), abdo=(-20, 0, 0))),
    (1.85, W(rz=60, ry=6, rx=-8, spots=1.4, body=(-10, 0, 0), body_p=(0, 9, 0))),
    (2.0, W(rz=-44, ry=-10, rx=-10, spots=1.8, body=(16, 0, 0), body_p=(0, -10, -2), abdo=(22, 0, 0))),
    (2.3, W(rz=-36, ry=-6, body=(10, 0, 0), body_p=(0, -8, 0))),
    (3.0, W(spots=1.0)),
])
gust.cues.append({"at": 1.2, "name": "gust", "x": 0, "y": 2.0, "z": 1.5})

dust = R.anim("dust", 3.4)
frames = [(0.0, W(spots=1.0)), (0.55, W(rz=44, rx=-12, spots=1.4, body=(-12, 0, 0), body_p=(0, 14, 0)))]
for i in range(20):
    t = 0.8 + i * 0.12
    up = 34 if i % 2 == 0 else -18
    frames.append((t, W(rz=up, rx=-6, spots=1.3 if i % 2 else 1.7, body=(4 if i % 2 else -6, 0, 6 if i % 4 < 2 else -6),
                        body_p=(0, 13 if i % 2 else 16, 0), abdo=(20 if i % 2 else -12, 0, 0),
                        abdo2=(14 if i % 2 else -10, 0, 0))))
frames.append((3.4, W(spots=1.0)))
seq(dust, frames)

flash = R.anim("flash", 3.2)
seq(flash, [
    (0.0, W(spots=1.0)),
    (0.6, W(rz=10, rx=-52, ry=-4, spots=1.3, body=(-18, 0, 0), body_p=(0, 8, 2), head=(-8, 0, 0))),
    (1.2, W(rz=20, rx=-58, ry=-6, spots=0.7, body=(-22, 0, 0), body_p=(0, 10, 3), head=(-10, 0, 0))),
    (1.4, W(rz=12, rx=-64, ry=-10, spots=2.7, body=(-10, 0, 0), body_p=(0, 10, 0))),
    (1.7, W(rz=14, rx=-62, ry=-8, spots=2.4, body=(-12, 0, 0), body_p=(0, 10, 0))),
    (2.1, W(rz=54, rx=-10, ry=20, spots=1.2, body=(-20, 0, 0), body_p=(0, 14, 4))),
    (2.4, W(rz=8, rx=10, ry=56, body=(36, 0, 0), body_p=(0, -10, -6), head=(-14, 0, 0))),
    (2.65, W(rz=4, rx=10, ry=60, body=(32, 0, 0), body_p=(0, -12, -8), head=(-14, 0, 0))),
    (3.2, W(spots=1.0)),
])
flash.cues.append({"at": 1.4, "name": "flash", "x": 0, "y": 2.4, "z": 0})

swoop = R.anim("swoop", 2.4)
seq(swoop, [
    (0.0, W(spots=1.0)),
    (0.55, W(rz=50, rx=-18, spots=1.6, body=(-28, 0, 0), body_p=(0, 14, 6), head=(-12, 0, 0),
             legs_r=(-30, 0, 0), legs_l=(-30, 0, 0))),
    (0.8, W(rz=56, rx=-20, spots=2.0, body=(-30, 0, 0), body_p=(0, 16, 8), head=(-14, 0, 0))),
    (1.05, W(rz=10, ry=58, rx=10, spots=1.2, body=(40, 0, 0), body_p=(0, -14, -6), head=(-20, 0, 0),
             legs_r=(46, 0, 0), legs_l=(46, 0, 0))),
    (1.6, W(rz=16, ry=54, rx=8, body=(34, 0, 0), body_p=(0, -14, -4), head=(-18, 0, 0),
            legs_r=(40, 0, 0), legs_l=(40, 0, 0))),
    (1.95, W(rz=-30, ry=10, body=(-14, 0, 0), body_p=(0, 4, 0))),
    (2.4, W(spots=1.0)),
])

channel = R.anim("channel", 1.2, loop="loop")
frames = []
for i in range(13):
    frames.append((i * 0.1, W(rz=30 + (9 if i % 2 else -9), rx=-36, spots=1.9 if i % 4 < 2 else 1.1,
                              body=(-8, 0, 5 if i % 2 else -5), body_p=(1.4 if i % 2 else -1.4, 8, 0),
                              abdo=(16 if i % 4 < 2 else 4, 0, 0))))
frames[-1] = (1.2, frames[0][1])
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, W(rz=30, rx=-36, spots=1.6, body=(-8, 0, 0), body_p=(0, 8, 0))),
    (0.7, W(rz=-58, ry=44, rx=-10, spots=0.5, body=(30, 0, 0), body_p=(0, 14, 0), head=(20, 0, 0),
            abdo=(34, 0, 0))),
    (1.0, W(rz=36, rx=-66, ry=-12, spots=3.0, body=(-24, 0, 0), body_p=(0, 10, 0), head=(-18, 0, 0),
            abdo=(-22, 0, 0))),
    (1.5, W(spots=1.0)),
])

stunned = R.anim("stunned", 1.6, loop="loop")
base = W(rz=-42, ry=16, spots=0.35, body=(14, 0, 8), body_p=(0, -16, 0), head=(26, 0, 10), abdo=(22, 0, 0),
         abdo2=(20, 0, 0), legs_r=(20, 0, -34), legs_l=(20, 0, 34), ant_r=(30, 0, -20), ant_l=(30, 0, 20))


def tipped(roll, droop):
    out = dict(base)
    out["body"] = (14, 0, roll)
    out["wing_r"] = (0, 16, -42 + droop)
    out["wing_l"] = (0, -16, 42 + droop)
    return out


seq(stunned, [(0.0, tipped(8, 0)), (0.4, tipped(0, 6)), (0.8, tipped(-8, 0)), (1.2, tipped(0, -4)),
              (1.6, tipped(8, 0))])

death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, W(spots=1.0)),
    (0.3, W(rz=52, rx=-40, spots=2.4, body=(-30, 0, 0), body_p=(0, 14, 0), head=(-24, 0, 0))),
    (0.7, W(rz=-30, ry=20, spots=0.6, body=(20, 0, 30), body_p=(0, 4, 0))),
    (1.0, W(rz=40, ry=30, spots=1.6, body=(10, 0, -30), body_p=(0, -6, 0))),
    (1.5, W(rz=-36, ry=24, spots=0.3, body=(40, 0, 26), body_p=(0, -22, 0), head=(30, 0, 0),
            abdo=(20, 0, 0), legs_r=(40, 0, -30), legs_l=(40, 0, 30))),
    (2.4, W(rz=-30, ry=30, spots=0.05, body=(16, 0, 62), body_p=(0, -24, 0), head=(36, 0, 0),
            abdo=(26, 0, 0), abdo2=(20, 0, 0), legs_r=(60, 0, -20), legs_l=(60, 0, 40),
            ant_r=(50, 0, 0), ant_l=(50, 0, 0))),
])

SHOTS = {"spawn": [0, 0.7, 1.5, 2.4], "idle": [0, 0.2, 0.6], "walk": [0, 0.1, 0.3],
         "gust": [0.95, 1.2, 1.45, 2.0], "dust": [0.55, 1.4, 1.52], "flash": [0.6, 1.4, 2.4, 2.65],
         "swoop": [0.8, 1.05, 1.95], "channel": [0, 0.1], "blast": [0.7, 1.0], "stunned": [0, 0.8],
         "death": [0.3, 1.0, 1.5, 2.4]}

if __name__ == "__main__":
    finish(R, (8, 6, 2), SHOTS, (0, 32, 0), 58, yaw=35, pitch=12)
