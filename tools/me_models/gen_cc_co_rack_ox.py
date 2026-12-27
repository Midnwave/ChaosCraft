#!/usr/bin/env python3
"""The Rack Ox: a great ox hauling an overheating server rack, horned with network cables (cc_co_rack_ox).

Front is -Z, the model's right is +X. About 3.8 blocks tall. Times match RackOx.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "corruption"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_paint  # noqa: E402
from gen_cc_co_kit import (SIDES, finish, hitbox_and_shadow, new_rig, seq, side_box, wave, bob)  # noqa: E402

me_paint.MATERIALS.update({
    "oxhide": ((112, 76, 68), "rotten", False),
    "oxhide_dark": ((70, 46, 48), "fuzz", False),
    "oxmuzzle": ((184, 140, 128), "slimy", False),
    "hoof": ((40, 34, 38), "plastic", False),
    "hot": ((255, 122, 44), "glow", True),
    "cool": ((84, 220, 255), "glow", True),
    "tank": ((132, 142, 150), "plastic", False),
})

R = new_rig("cc_co_rack_ox")

# ---------------------------------------------------------------- the beast
R.bone("body", (0, 24, 4), "turn")
R.box("body", (-13, 18, -14), (13, 37, 22), "oxhide")
R.box("body", (-15, 22, -20), (15, 41, -4), "oxhide_dark")                     # the shoulder hump
R.box("body", (-10, 15, -10), (10, 19, 18), "oxhide_dark")
R.box("body", (-12, 20, 22), (12, 35, 26), "oxhide_dark")
for x, y, z, sx, sy, sz in ((-14, 24, 8, 2, 7, 8), (12.4, 20, -2, 2, 6, 7), (-6, 36.4, 19, 7, 3, 4)):
    R.box("body", (x, y, z), (x + sx, y + sy, z + sz), "fungus")
for x, y, z in ((-14.8, 27, 11), (13.8, 23, 1), (-15.8, 33, -13)):
    R.box("body", (x, y, z), (x + 1.4, y + 1.6, z + 1.6), "magglow")

# the server rack on its back
R.bone("rack", (0, 37, 6), "body")
R.box("rack", (-12, 37, -5), (12, 58, 19), "rackface")
for x in (-13, 11):
    for z in (-6, 18):
        R.box("rack", (x, 36, z), (x + 2, 59.6, z + 2), "casing")
for z in (-6, 18):
    R.box("rack", (-13, 57.6, z), (13, 59.6, z + 2), "casing")
R.box("rack", (-13, 36, -6), (13, 39, 20), "casing_dark")
for y, m in ((53, "limeglow"), (48, "cool"), (43, "limeglow")):
    for x in (-8, 5):
        R.box("rack", (x, y, -5.8), (x + 2.4, y + 1.6, -5), m)
    R.box("rack", (-2, y - 0.4, -5.6), (3, y + 2, -5), "casing_dark")
for x, m in ((-9, "cord_blue"), (-4, "cord_red"), (2, "cord_green"), (7, "cord")):
    R.box("rack", (x, 40, 19), (x + 2.4, 55, 21.6), m)
    R.box("rack", (x, 30, 21.6), (x + 2.4, 42, 24), m)
# vents that glow when it overheats, hidden while cool
R.bone("heat", (0, 47, 6), "rack")
for x0, x1 in ((-12.8, -11.8), (11.8, 12.8)):
    for y in (41, 46, 51):
        R.box("heat", (x0, y, -2), (x1, y + 2.4, 16), "hot")
for z in (0, 6, 12):
    R.box("heat", (-9, 58.2, z), (9, 59, z + 2.4), "hot")
# a fan on each flank of the rack
for s, side in SIDES:
    name = "fan_" + side
    R.bone(name, (13.6 * s, 47, 6), "rack")
    side_box(R, name, s, 12.8, 14.6, 45.4, 48.6, 4.4, 7.6, "casing")
    side_box(R, name, s, 13.2, 14, 46.2, 47.8, -2, 14, "tank")
    side_box(R, name, s, 13.2, 14, 39, 55, 5.2, 6.8, "tank")

# ---------------------------------------------------------------- the head
R.bone("neck", (0, 31, -18), "body")
R.box("neck", (-10, 23, -26), (10, 39, -17), "oxhide")
R.bone("head", (0, 31, -25), "neck")
R.box("head", (-10, 23, -37), (10, 40, -25), "oxhide")
R.box("head", (-11, 36, -38), (11, 41, -30), "oxhide_dark")                    # the brow
R.box("head", (-8, 18, -43), (8, 29, -35), "oxmuzzle")
for s in (-1, 1):
    R.box("head", (4 * s - 1.6, 23.5, -43.6), (4 * s + 1.6, 26.5, -43), "black")
    R.box("head", (6.4 * s - 2.6, 31.5, -38), (6.4 * s + 2.6, 35, -37), "redglow")
    R.box("head", (6 * s - 0.9, 32, -38.6), (6 * s + 0.9, 34.6, -38), "black")
    R.box("head", (10 * s - 0.4, 34, -30), (10 * s + 4.4 * s, 37, -27), "oxhide_dark") if s > 0 else \
        R.box("head", (-14.4, 34, -30), (-9.6, 37, -27), "oxhide_dark")
# the ring through its nose
R.box("head", (-4.4, 17, -44.4), (-2.8, 23.5, -43), "cord_copper")
R.box("head", (2.8, 17, -44.4), (4.4, 23.5, -43), "cord_copper")
R.box("head", (-4.4, 15.6, -44.4), (4.4, 17.4, -43), "cord_copper")
R.bone("jaw", (0, 20, -28), "head")
R.box("jaw", (-7, 15, -40), (7, 19, -28), "oxhide_dark")

# horns: thick cable looms, out, then forward and up, ending in live plugs
for s, side in SIDES:
    horn, tip = "horn_" + side, "tip_" + side
    R.bone(horn, (9 * s, 38, -30), "head", rotation=(0, 0, 22 * s))
    side_box(R, horn, s, 9, 23, 35.6, 40.4, -32.4, -27.6, "cord")
    side_box(R, horn, s, 13, 15.6, 35, 41, -33, -27, "cord_red" if s > 0 else "cord_blue")
    R.bone(tip, (22 * s, 38, -30), horn, rotation=(0, 0, 40 * s))
    side_box(R, tip, s, 21, 33, 36, 40, -32, -28, "cord")
    side_box(R, tip, s, 25, 27, 35.4, 40.6, -32.6, -27.4, "cord_green")
    side_box(R, tip, s, 32, 38, 35, 41, -33, -27, "casing")
    side_box(R, tip, s, 38, 42, 36.2, 37.4, -31, -29, "cord_copper")
    side_box(R, tip, s, 38, 42, 38.6, 39.8, -31, -29, "cord_copper")
    side_box(R, tip, s, 33, 36, 41, 42.6, -31.4, -28.6, "limeglow")

# ---------------------------------------------------------------- legs
LEGS = []
for s, side in SIDES:
    for name, z, knee in (("f", -12, 1), ("h", 17, -1)):
        leg, shin = "leg_%s%s" % (name, side), "shin_%s%s" % (name, side)
        R.bone(leg, (9 * s, 23, z), "turn")
        side_box(R, leg, s, 5.4, 13.6, 10, 25, z - 5, z + 5, "oxhide")
        R.bone(shin, (9.5 * s, 11, z), leg)
        side_box(R, shin, s, 6.4, 12.6, 3, 12, z - 3.4, z + 3.4, "oxhide_dark")
        side_box(R, shin, s, 5.6, 13.4, 0, 4, z - 5.4, z + 3.8, "hoof")
        LEGS.append((leg, shin, s, name))

R.bone("tail", (0, 34, 25), "body", rotation=(-24, 0, 0))
R.box("tail", (-1.4, 14, 24.6), (1.4, 34, 27.4), "cord")
R.box("tail", (-2.8, 8, 23.2), (2.8, 15, 28.8), "casing")
R.box("tail", (-1.6, 5, 25), (1.6, 8, 27), "cord_copper")

hitbox_and_shadow(R, 44, 60, 32, 64)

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


def cool():
    return {"heat@s": 0.0}


def hot(size=1.0):
    # the bars sit on the rack, so they only swell a little or they would float off it
    return {"heat@s": 1.0 + (size - 1.0) * 0.25}


def fans(turn):
    return {"fan_r": (turn, 0, 0), "fan_l": (turn, 0, 0)}


def legs(front=(0, 0), hind=(0, 0)):
    out = {}
    for s, side in SIDES:
        out["leg_f" + side], out["shin_f" + side] = (front[0], 0, 0), (front[1], 0, 0)
        out["leg_h" + side], out["shin_h" + side] = (hind[0], 0, 0), (hind[1], 0, 0)
    return out


def spin(a, turns, start=0.0, end=None):
    """Keys the fans going round between two times."""
    end = a.length if end is None else end
    steps = max(2, int(turns * 8))
    for name in ("fan_r", "fan_l"):
        for i in range(steps + 1):
            t = start + (end - start) * i / steps
            a.key(name, "rotation", t, (360.0 * turns * i / steps, 0, 0), "linear")


idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "body", 0.9, rate=1)
wave(idle, "neck", (5, 6, 0), rate=1, phase=0.15)
wave(idle, "head", (4, 0, 3), rate=1, phase=0.4)
wave(idle, "jaw", (4, 0, 0), rate=2, base=(3, 0, 0))
wave(idle, "tail", (0, 0, 14), rate=1)
spin(idle, 2)
idle.key("heat", "scale", 0, (0, 0, 0), "step")

walk = R.anim("walk", 1.4, loop="loop", override=False)
for leg, shin, s, name in LEGS:
    phase = 0.0 if (name == "f") == (s > 0) else 0.5
    wave(walk, leg, (24, 0, 0), rate=1, phase=phase, dt=0.05)
    wave(walk, shin, (22, 0, 0), rate=1, phase=phase + 0.25, dt=0.05)
bob(walk, "body", 1.6, rate=2)
wave(walk, "body", (2, 0, 2.4), rate=2)
wave(walk, "neck", (8, 0, 0), rate=2, base=(6, 0, 0))
wave(walk, "tail", (0, 0, 20), rate=1)
spin(walk, 1)
walk.key("heat", "scale", 0, (0, 0, 0), "step")

spawn = R.anim("spawn", 2.4)
lying = pose(legs((-80, 140), (80, -30)), cool(), body_p=(0, -16, 0), neck=(34, 0, 0), head=(14, 0, 0))
seq(spawn, [
    (0.0, lying),
    (0.6, pose(lying, hot(), neck=(20, 0, 8))),
    (1.2, pose(legs((-30, 40), (10, -10)), cool(), body_p=(0, -6, 0), body=(-10, 0, 0), neck=(-20, 0, 0),
               head=(-24, 0, 0), jaw=(34, 0, 0))),
    (1.6, pose(legs(), hot(1.2), neck=(-26, 0, 0), head=(-20, 0, 10), jaw=(30, 0, 0))),
    (2.0, pose(legs(), cool(), neck=(18, 0, 0), head=(12, 0, 0))),
    (2.4, pose(legs(), cool())),
])

# winds its head down and rips its horns up and across, twice
gore = R.anim("gore", 3.0)
low = pose(legs((-14, 24), (8, -6)), cool(), body_p=(0, -4, 2), body=(6, 0, 0), neck=(34, 0, 0), head=(20, 0, 0))
seq(gore, [
    (0.0, pose(legs(), cool())),
    (0.6, pose(low, head=(24, -30, -24), neck=(34, -14, 0))),
    (1.05, pose(low, head=(28, -40, -30), neck=(38, -20, 0), body_p=(0, -5, 4))),
    (1.2, pose(low, head=(-24, 30, 30), neck=(-6, 18, 0), body=(-6, 0, 0), body_p=(0, 0, -4), hot=hot())),
    (1.45, pose(low, head=(-20, 34, 30), neck=(-4, 20, 0), body_p=(0, 0, -3))),
    (1.8, pose(low, head=(28, 40, 30), neck=(38, 20, 0), body_p=(0, -5, 4))),
    (2.0, pose(low, head=(-24, -30, -30), neck=(-6, -18, 0), body=(-6, 0, 0), body_p=(0, 0, -4), hot=hot())),
    (2.3, pose(low, head=(-18, -32, -28), neck=(-4, -18, 0), body_p=(0, 0, -3))),
    (3.0, pose(legs(), cool())),
])
spin(gore, 3)
gore.cues.append({"at": 1.2, "name": "gore", "x": 0, "y": 1.6, "z": 2.8})

# rears, stamps a ring out, then drops its head and charges
stomp = R.anim("stomp", 3.2)
rear = pose(legs((-70, 90), (34, -16)), cool(), body=(-30, 0, 0), body_p=(0, 7, 3), neck=(20, 0, 0),
            head=(10, 0, 0))
down = pose(legs((-10, 8), (-6, 4)), hot(), body=(8, 0, 0), body_p=(0, -4, -3), neck=(24, 0, 0), head=(14, 0, 0))
charge = pose(cool(), body=(10, 0, 0), body_p=(0, -3, -4), neck=(40, 0, 0), head=(24, 0, 0))
seq(stomp, [
    (0.0, pose(legs(), cool())),
    (0.9, rear),
    (1.2, pose(rear, body=(-36, 0, 0), body_p=(0, 10, 4), jaw=(30, 0, 0))),
    (1.4, down),
    (1.7, pose(down, body_p=(0, -2, -1))),
    (2.2, pose(charge, legs((30, 16), (-24, 10)), body_p=(0, -5, 5))),
    (2.4, pose(charge, legs((-40, 30), (34, -30)))),
    (2.53, pose(charge, legs((36, 10), (-30, 8)))),
    (2.66, pose(charge, legs((-40, 30), (34, -30)))),
    (2.8, pose(charge, legs((24, 6), (-18, 4)), body=(-4, 0, 0))),
    (3.2, pose(legs(), cool())),
], interp="linear")
spin(stomp, 4)
stomp.cues.append({"at": 1.4, "name": "slam", "x": 0, "y": 0, "z": 1.4})

# fans howl, vents glow white-hot, then it blows the lot out
vent = R.anim("vent", 3.2)
brace = pose(legs((-12, 20), (12, -14)), body_p=(0, -4, 0), neck=(-18, 0, 0), head=(-16, 0, 0))
seq(vent, [
    (0.0, pose(legs(), cool())),
    (0.6, pose(brace, hot(0.8), neck=(26, 0, 0), head=(16, 0, 0))),
    (1.2, pose(brace, hot(1.1), neck=(30, 0, 0), head=(18, 0, 0), rack_s=(1.06, 1.04, 1.06))),
    (1.5, pose(brace, hot(1.35), neck=(-34, 0, 0), head=(-30, 0, 0), jaw=(40, 0, 0), rack_s=(1.18, 1.1, 1.14))),
    (1.75, pose(brace, hot(1.2), neck=(-28, 0, 0), head=(-24, 0, 6), jaw=(34, 0, 0), rack_s=(0.96, 0.98, 0.96))),
    (2.0, pose(brace, hot(1.35), neck=(-34, 0, 0), head=(-26, 0, -8), jaw=(40, 0, 0), rack_s=(1.16, 1.1, 1.12))),
    (2.4, pose(brace, hot(0.9), neck=(-16, 0, 0), head=(-8, 0, 0), jaw=(16, 0, 0))),
    (3.2, pose(legs(), cool())),
])
spin(vent, 10)
vent.cues.append({"at": 1.5, "name": "vent", "x": 0, "y": 3.2, "z": -0.4})

# overheating: shaking all over, head swinging
channel = R.anim("channel", 1.2, loop="loop")
frames = []
for i in range(13):
    j = 0 if i in (0, 12) else (1 if i % 2 else -1)
    frames.append((i * 0.1, pose(brace, hot(1.0 + 0.18 * (i % 3)), neck=(10, j * 8, 0), head=(6, 0, j * 6),
                                 rack=(0, 0, j * 2.6), body_p=(j * 0.9, -4, 0), jaw=(18 + 10 * j, 0, 0))))
seq(channel, frames, interp="linear")
spin(channel, 6)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, pose(brace, hot(1.0))),
    (0.7, pose(legs((-30, 50), (20, -20)), hot(1.3), body_p=(0, -9, 0), neck=(40, 0, 0), head=(22, 0, 0),
               rack_s=(0.94, 0.94, 0.94))),
    (1.0, pose(legs((-24, 8), (20, -8)), hot(1.6), body=(-14, 0, 0), body_p=(0, 3, 0), neck=(-36, 0, 0),
               head=(-28, 0, 0), jaw=(44, 0, 0), rack_s=(1.34, 1.24, 1.3))),
    (1.5, pose(legs(), cool())),
])
spin(blast, 6)

stunned = R.anim("stunned", 1.8, loop="loop")
kneel = pose(legs((-76, 130), (-10, 30)), cool(), body=(14, 0, 0), body_p=(0, -10, 0), neck=(30, 0, 0),
             head=(14, 0, 0), jaw=(20, 0, 0))
seq(stunned, [
    (0.0, kneel),
    (0.45, pose(kneel, head=(16, 14, 14), neck=(32, 10, 0))),
    (0.9, pose(kneel, head=(10, 0, 0), rack=(0, 0, 3))),
    (1.35, pose(kneel, head=(16, -14, -14), neck=(32, -10, 0))),
    (1.8, kneel),
])

death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, pose(legs(), cool())),
    (0.4, pose(legs((-40, 40), (20, -20)), hot(1.5), body=(-18, 0, 0), neck=(-40, 0, 0), head=(-30, 0, 0),
               jaw=(44, 0, 0))),
    (1.0, pose(kneel, hot(1.2), legs((-76, 130), (-76, 130)), body_p=(0, -12, 0))),
    (1.6, pose(legs((-60, 80), (-50, 90)), cool(), body=(4, 0, 34), body_p=(-6, -16, 0), neck=(30, -20, 0),
               head=(20, 0, 20), jaw=(30, 0, 0))),
    (2.4, pose(legs((-40, 50), (-30, 60)), cool(), body=(6, 0, 58), body_p=(-12, -20, 0), neck=(36, -30, 0),
               head=(16, 0, 30), jaw=(36, 0, 0), leg_fr=(-20, 0, 46), leg_fl=(-60, 0, 10), leg_hr=(-10, 0, 46),
               leg_hl=(-40, 0, 10))),
])

SHOTS = {"spawn": [0, 0.6, 1.2, 2.4], "idle": [0, 0.8], "walk": [0, 0.35, 0.7], "gore": [1.05, 1.2, 1.8, 2.0],
         "stomp": [1.2, 1.4, 2.2, 2.66], "vent": [1.2, 1.5, 2.0, 2.4], "channel": [0, 0.1], "blast": [0.7, 1.0],
         "stunned": [0, 0.9], "death": [0.4, 1.0, 1.6, 2.4]}

if __name__ == "__main__":
    finish(R, (9, 6, 2.0), SHOTS, (0, 28, -2), 60, yaw=40, pitch=15)
