#!/usr/bin/env python3
"""The Blight Peacock: a tall fungal bird whose tail is a fan of glowing spore eyes (cc_co_blight_peacock).

Front is -Z, the model's right is +X. About 4.3 blocks tall with the fan up. Times match BlightPeacock.java.
"""

import os
import sys

os.environ["ME_OUT"] = "corruption"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_paint  # noqa: E402
from gen_cc_co_kit import (SIDES, finish, hitbox_and_shadow, new_rig, seq, side_box, wave, bob)  # noqa: E402

me_paint.MATERIALS.update({
    "plume": ((38, 108, 104), "feather", False),
    "plume_dark": ((34, 52, 78), "feather", False),
    "plume_sick": ((110, 118, 72), "feather", False),
    "plume_pale": ((150, 168, 150), "feather", False),
    "beakbone": ((206, 186, 140), "bone", False),
    "leg": ((140, 118, 100), "bone", False),
})

R = new_rig("cc_co_blight_peacock")

# ---------------------------------------------------------------- body
R.bone("body", (0, 26, 2), "turn")
R.box("body", (-10, 21, -9), (10, 36, 12), "plume")
R.box("body", (-8, 19, -12), (8, 31, -9), "plume_pale")
R.box("body", (-8, 36, -6), (8, 39, 8), "plume_dark")
R.box("body", (-7, 24, 12), (7, 34, 16), "plume_dark")
for x, y, z, sx, sy, sz in ((-11, 30, 2, 3, 6, 6), (9, 23, -6, 3, 5, 5), (-4, 38, 1, 6, 3, 5),
                            (8.6, 31, 5, 3, 4, 4)):
    R.box("body", (x, y, z), (x + sx, y + sy, z + sz), "fungus")
for x, y, z in ((-11.8, 33, 4), (10.8, 25, -4), (-2, 41, 3), (11, 33, 7)):
    R.box("body", (x, y, z), (x + 1.6, y + 1.6, z + 1.6), "magglow")

# ---------------------------------------------------------------- neck and head
R.bone("neck1", (0, 32, -8), "body")
R.box("neck1", (-4, 30, -12.6), (4, 44, -5), "plume")
R.bone("neck2", (0, 43, -10), "neck1")
R.box("neck2", (-3.2, 42, -13.6), (3.2, 54, -7.4), "plume")
R.box("neck2", (-3.8, 44, -12), (3.8, 46.4, -6.8), "fungus_pale")
R.bone("head", (0, 53, -11), "neck2")
R.box("head", (-6, 51, -17), (6, 62, -6), "plume_dark")
R.box("head", (-6.4, 55, -15), (6.4, 60, -9), "plume_pale")
for s in (-1, 1):
    R.box("head", (5.8 * s - 1, 55.6, -15.4), (5.8 * s + 1, 59.4, -11.6), "limeglow")
    R.box("head", (6.6 * s - 0.6, 56.6, -14.6), (6.6 * s + 0.6, 58.4, -12.8), "black")
R.box("head", (-2.6, 52.6, -23), (2.6, 57, -17), "beakbone")
R.box("head", (-1.6, 52, -27), (1.6, 55, -23), "beakbone")
R.bone("jaw", (0, 52.6, -16), "head")
R.box("jaw", (-2.2, 50, -23), (2.2, 52.4, -16), "leg")
R.bone("crest", (0, 62, -10), "head")
for x, lean, h in ((-4, 22.5, 8), (0, 0, 11), (4, -22.5, 8)):
    R.box("crest", (x - 0.7, 61, -10.6), (x + 0.7, 61 + h, -9.2), "fungus_pale", rot=("z", lean),
          origin=(x, 61, -10))
    tip = x - (h + 1) * (0.38 if lean > 0 else -0.38 if lean < 0 else 0)
    R.box("crest", (tip - 2.4, 61 + h - 1, -12), (tip + 2.4, 61 + h + 2.6, -8), "capcap")
    R.box("crest", (tip - 1, 61 + h + 2.6, -11), (tip + 1, 61 + h + 3.6, -9), "magglow")

# ---------------------------------------------------------------- wings and legs
for s, side in SIDES:
    wing = "wing_" + side
    R.bone(wing, (10 * s, 34, -4), "body")
    side_box(R, wing, s, 10, 13.4, 22, 36, -8, 10, "plume_dark")
    side_box(R, wing, s, 10.4, 12.8, 20, 30, 6, 18, "plume_sick")
    side_box(R, wing, s, 10.8, 12.4, 19, 25, 14, 24, "plume")
    side_box(R, wing, s, 13.4, 14.2, 28, 32, -4, -1, "magglow")

    leg, shin = "leg_" + side, "shin_" + side
    R.bone(leg, (5.5 * s, 23, 2), "turn")
    side_box(R, leg, s, 3, 9, 13, 24, -2, 6, "plume_sick")
    R.bone(shin, (6 * s, 14, 3), leg)
    side_box(R, shin, s, 4.6, 7.4, 2, 15, 1.6, 4.6, "leg")
    for x, z0 in ((3, -6), (5.2, -9), (7.4, -6)):
        side_box(R, shin, s, x, x + 1.8, 0, 2.4, z0, 4, "leg")
    side_box(R, shin, s, 5.2, 7, 0, 2, 4, 9, "leg")

# ---------------------------------------------------------------- the fan
R.bone("fan", (0, 31, 13), "body")
FEATHERS = []
for i, (angle, length) in enumerate(((-86, 28), (-66, 33), (-45, 37), (-23, 40), (0, 42), (23, 40), (45, 37),
                                     (66, 33), (86, 28))):
    name = "plume%d" % i
    R.bone(name, (0, 31, 13), "fan", rotation=(10, 0, angle))
    z = 13 + (i % 2) * 1.3
    top = 31 + length
    R.box(name, (-1.4, 33, z + 0.3), (1.4, top - 6, z + 1), "fungus_pale")
    R.box(name, (-4.2, 44, z), (4.2, top - 8, z + 0.9), "plume" if i % 2 else "plume_sick")
    R.box(name, (-6, top - 11, z - 0.5), (6, top + 1, z + 0.7), "plume_dark")
    R.box(name, (-4, top - 9, z - 1.2), (4, top - 1, z - 0.5), "capcap")
    R.box(name, (-2.4, top - 7.4, z - 1.8), (2.4, top - 2.6, z - 1.2), "magglow" if i % 2 else "limeglow")
    R.box(name, (-0.9, top - 6, z - 2.3), (0.9, top - 4, z - 1.8), "black")
    FEATHERS.append((name, angle))

hitbox_and_shadow(R, 34, 66, 56, 48)

# ---------------------------------------------------------------- animations


def pose(*parts, **more):
    """Merges pose dicts; a name ending _p moves that bone and one ending _s sizes it."""
    merged = {}
    for part in parts:
        merged.update(part)
    for name, value in more.items():
        if isinstance(value, dict):
            merged.update(value)
        else:
            merged[name] = value
    out = {}
    for key, value in merged.items():
        if key.endswith("_p"):
            key = key[:-2] + "@p"
        elif key.endswith("_s"):
            key = key[:-2] + "@s"
        out[key] = value
    return out


def fan(spread=1.0, lean=0.0, size=1.0):
    """spread 0 shuts it and 1 opens it; lean lays it back, in degrees from upright."""
    out = {name: (-lean, 0, angle * (spread - 1)) for name, angle in FEATHERS}
    out["fan@s"] = (size, size, size)
    return out


def trail():
    """Shut and trailing behind it."""
    return fan(0.1, 76, 0.9)


def wings(out=0.0, sweep=0.0, lift=0.0):
    """out raises both wings off its sides, sweep swings their tips forward."""
    return {"wing_r": (lift, sweep, out), "wing_l": (lift, -sweep, -out)}


def rest(*parts, **more):
    base = pose(trail(), w=wings(), neck1=(12, 0, 0), neck2=(-10, 0, 0), head=(2, 0, 0), jaw=(0, 0, 0))
    return pose(base, *parts, **more)


idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "body", 0.9, rate=1)
wave(idle, "neck1", (5, 0, 0), rate=1, phase=0.1, base=(12, 0, 0))
wave(idle, "neck2", (-5, 8, 0), rate=1, phase=0.3, base=(-10, 0, 0))
wave(idle, "head", (6, 14, 4), rate=1, phase=0.55, base=(2, 0, 0))
wave(idle, "crest", (8, 0, 0), rate=2)
for name, angle in FEATHERS:
    wave(idle, name, (2.5, 0, 2), rate=1, phase=angle / 180.0, base=(-58, 0, angle * -0.45))
idle.key("fan", "scale", 0, (0.95, 0.95, 0.95), "linear")
for s, side in SIDES:
    wave(idle, "wing_" + side, (0, 0, 3 * s), rate=2)

walk = R.anim("walk", 1.2, loop="loop", override=False)
for s, side in SIDES:
    phase = 0.0 if s > 0 else 0.5
    wave(walk, "leg_" + side, (34, 0, 0), rate=1, phase=phase, dt=0.05)
    wave(walk, "shin_" + side, (30, 0, 0), rate=1, phase=phase + 0.25, dt=0.05)
    wave(walk, "wing_" + side, (0, 0, 5 * s), rate=2)
bob(walk, "body", 1.8, rate=2)
wave(walk, "neck1", (12, 0, 0), rate=2, base=(12, 0, 0))
wave(walk, "neck2", (-14, 0, 0), rate=2, base=(-8, 0, 0))
wave(walk, "head", (6, 0, 0), rate=2, base=(2, 0, 0))
for name, angle in FEATHERS:
    wave(walk, name, (3, 0, 3), rate=2, phase=angle / 180.0, base=(-66, 0, angle * -0.7))
walk.key("fan", "scale", 0, (0.92, 0.92, 0.92), "linear")

spawn = R.anim("spawn", 2.4)
egg = rest(body_p=(0, -16, 0), leg_r=(-60, 0, 0), shin_r=(100, 0, 0), leg_l=(-60, 0, 0), shin_l=(100, 0, 0),
           neck1=(80, 0, 0), neck2=(100, 0, 0), head=(20, 0, 0))
seq(spawn, [
    (0.0, egg),
    (0.6, pose(egg, neck2=(90, 0, 14))),
    (1.1, rest(neck1=(-14, 0, 0), neck2=(-10, 0, 0), head=(-20, 0, 0), jaw=(30, 0, 0), w=wings(62, 20))),
    (1.5, rest(fan(1.12, -6, 1.14), w=wings(70, 0), neck1=(-6, 0, 0), jaw=(34, 0, 0))),
    (1.9, rest(fan(1.0, 0, 1.0), w=wings(20, 0))),
    (2.4, rest()),
])

# three hopping pecks, then a shake that throws the spores off
peck = R.anim("peck", 2.8)
coil = rest(neck1=(-22, 0, 0), neck2=(-16, 0, 0), head=(18, 0, 0), w=wings(16, -10), body=(-8, 0, 0))
strike = rest(neck1=(84, 0, 0), neck2=(48, 0, 0), head=(-18, 0, 0), jaw=(26, 0, 0), body=(22, 0, 0),
              body_p=(0, -3, -3), w=wings(40, -30), f=fan(0.35, 50))
lift = rest(neck1=(2, 0, 0), neck2=(-20, 0, 0), head=(14, 0, 0), body=(0, 0, 0), body_p=(0, 5, 0), w=wings(46, 0),
            f=fan(0.3, 55))
seq(peck, [
    (0.0, rest()),
    (0.6, coil),
    (1.0, pose(coil, neck1=(-32, 0, 0), body_p=(0, 3, 2))),
    (1.2, strike),
    (1.36, lift),
    (1.5, strike),
    (1.66, lift),
    (1.8, strike),
    (2.05, rest(wings(30, 0), f=fan(0.7, 22), neck1=(-10, 0, 0), head=(-10, 0, 0))),
    (2.25, rest(fan(1.05, 0), w=wings(36, 0), body=(0, 0, 8))),
    (2.45, rest(fan(0.95, 4), w=wings(20, 0), body=(0, 0, -8))),
    (2.8, rest()),
])
peck.cues.append({"at": 1.2, "name": "peck", "x": 0, "y": 0, "z": 1.8})

# beats one wing across at head height, then the other low along the floor
beat = R.anim("wings", 3.2)
seq(beat, [
    (0.0, rest()),
    (0.65, rest(wing_r=(-20, -40, 84), wing_l=(0, 0, -30), body=(-6, -48, 0), neck1=(0, 0, 0), head=(0, 30, 0),
                f=fan(0.55, 40))),
    (1.1, rest(wing_r=(-30, -52, 100), wing_l=(0, 0, -40), body=(-10, -62, -6), head=(0, 40, 0), f=fan(0.55, 40))),
    (1.45, rest(wing_r=(0, 40, 92), wing_l=(0, 0, -40), body=(0, 4, 0), f=fan(0.6, 34))),
    (1.75, rest(wing_r=(10, 60, 60), wing_l=(0, -30, -60), body=(8, 52, 8), head=(0, -30, 0), f=fan(0.6, 34))),
    (2.1, rest(wing_l=(30, 80, -96), wing_r=(0, 0, 30), body=(24, 70, 10), body_p=(0, -6, 0), head=(0, -34, 0),
               neck1=(34, 0, 0), leg_r=(-20, 0, 0), shin_r=(34, 0, 0), leg_l=(-20, 0, 0), shin_l=(34, 0, 0),
               f=fan(0.55, 40))),
    (2.45, rest(wing_l=(34, 50, -84), wing_r=(0, 0, 30), body=(26, -10, 0), body_p=(0, -6, 0), neck1=(36, 0, 0),
                leg_r=(-20, 0, 0), shin_r=(34, 0, 0), leg_l=(-20, 0, 0), shin_l=(34, 0, 0), f=fan(0.55, 40))),
    (2.7, rest(wing_l=(24, 0, -60), body=(16, -66, -6), body_p=(0, -4, 0), f=fan(0.55, 40))),
    (3.2, rest()),
], interp="linear")
# the wings stretch out to twice their length while it swings them
for name in ("wing_r", "wing_l"):
    for at, size in ((0.0, 1.0), (0.5, 2.3), (2.75, 2.3), (3.2, 1.0)):
        beat.key(name, "scale", at, (1.0, size, 1.0 + (size - 1.0) * 0.4), "linear")
beat.cues.append({"at": 1.2, "name": "swipe", "x": 0, "y": 2.0, "z": 2.0})

# the fan snaps open: a ring of spores shuts in round the prey, then bursts where it stood
bloom = R.anim("bloom", 3.2)
show = rest(fan(1.0, 0, 1.12), w=wings(28, 0), neck1=(-14, 0, 0), neck2=(-6, 0, 0), head=(-6, 0, 0))
seq(bloom, [
    (0.0, rest()),
    (0.5, rest(fan(0.1, 70), neck1=(40, 0, 0), neck2=(20, 0, 0), body=(14, 0, 0))),
    (1.1, rest(fan(0.15, 40), neck1=(30, 0, 0), body=(10, 0, 0))),
    (1.4, pose(show, f=fan(1.14, -8, 1.2), jaw=(32, 0, 0))),
    (1.7, pose(show, body=(0, 0, 4))),
    (2.0, pose(show, body=(0, 0, -4))),
    (2.3, pose(show, body=(0, 0, 4), f=fan(1.0, 0, 1.12))),
    (2.7, pose(show, f=fan(1.05, -16, 1.16), neck1=(-28, 0, 0), jaw=(10, 0, 0))),
    (2.9, pose(show, f=fan(1.1, 22, 1.2), neck1=(30, 0, 0), jaw=(34, 0, 0))),
    (3.2, rest()),
])
bloom.cues.append({"at": 1.4, "name": "bloom", "x": 0, "y": 3.2, "z": -0.8})

# fan wide, shaking the seeds loose
channel = R.anim("channel", 1.2, loop="loop")
shaking = []
for i in range(9):
    j = 1 if i % 2 else -1
    j = 0 if i in (0, 8) else j
    shaking.append((i * 0.15, pose(rest(fan(1.04 + 0.04 * j, -4, 1.1), w=wings(36 + 6 * j, 0)), body=(0, 0, 5 * j),
                                   neck1=(-12, 4 * j, 0), neck2=(-8, 0, 0), head=(-10, 0, -8 * j),
                                   jaw=(20 if i % 4 < 2 else 4, 0, 0))))
seq(channel, shaking, interp="linear")

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, pose(show)),
    (0.7, rest(fan(0.1, 30), neck1=(56, 0, 0), neck2=(36, 0, 0), body=(16, 0, 0), body_p=(0, -6, 0))),
    (1.0, rest(fan(1.2, -12, 1.35), w=wings(96, 10), neck1=(-34, 0, 0), neck2=(-20, 0, 0), head=(-20, 0, 0),
               jaw=(40, 0, 0), body=(-10, 0, 0), body_p=(0, 3, 0))),
    (1.5, rest()),
])

stunned = R.anim("stunned", 1.8, loop="loop")
droop = rest(fan(0.8, 66, 0.95), wing_r=(0, 0, 34), wing_l=(0, 0, -34), body=(8, 0, 0), body_p=(0, -9, 0),
             leg_r=(-40, 0, 6), shin_r=(66, 0, 0), leg_l=(-40, 0, -6), shin_l=(66, 0, 0), neck1=(76, 0, 0),
             neck2=(30, 0, 0), head=(-40, 0, 20))
seq(stunned, [
    (0.0, droop),
    (0.45, pose(droop, neck1=(70, 22, 0), head=(-36, 0, 34))),
    (0.9, pose(droop, neck1=(80, 0, 0), head=(-44, 0, -10))),
    (1.35, pose(droop, neck1=(70, -22, 0), head=(-36, 0, -34))),
    (1.8, droop),
])

death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, rest()),
    (0.4, rest(fan(1.15, -6, 1.2), w=wings(100, 0), neck1=(-30, 0, 0), head=(-30, 0, 0), jaw=(40, 0, 0),
               body_p=(0, 4, 0))),
    (0.9, rest(fan(0.9, 30), w=wings(50, 0), neck1=(30, 20, 0), body=(10, 0, -14), body_p=(0, -6, 0),
               leg_r=(-40, 0, 0), shin_r=(70, 0, 0), leg_l=(-40, 0, 0), shin_l=(70, 0, 0))),
    (1.5, rest(fan(1.0, 74, 1.0), w=wings(64, -10), neck1=(86, 0, 0), neck2=(30, 0, 0), head=(-20, 0, 40),
               body=(8, 0, -20), body_p=(0, -16, 0), leg_r=(-72, 0, 30), shin_r=(110, 0, 0), leg_l=(-72, 0, -30),
               shin_l=(110, 0, 0))),
    (2.4, rest(fan(1.05, 92, 0.9), w=wings(72, -10), neck1=(96, 16, 0), neck2=(16, 0, 0), head=(-18, 0, 70),
               body=(6, 0, -22), body_p=(0, -19, 0), leg_r=(-78, 0, 40), shin_r=(116, 0, 0), leg_l=(-78, 0, -40),
               shin_l=(116, 0, 0))),
])

SHOTS = {"spawn": [0, 0.6, 1.5, 2.4], "idle": [0, 0.8], "walk": [0, 0.3, 0.6], "peck": [1.0, 1.2, 1.36, 2.25],
         "wings": [1.1, 1.45, 2.1, 2.45], "bloom": [0.5, 1.4, 2.7, 2.9], "channel": [0, 0.15],
         "blast": [0.7, 1.0], "stunned": [0, 0.9], "death": [0.4, 0.9, 1.5, 2.4]}

if __name__ == "__main__":
    finish(R, (9, 7, 2.5), SHOTS, (0, 32, 0), 58, yaw=40, pitch=14)
