#!/usr/bin/env python3
"""The Widow of the Cells: a great spider that carries her eggs in an iron cage (cc_cell_widow).

Front is -Z, the model's right is +X. About 3 blocks tall and 7 across. Times match CellWidow.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import (SIDES, TAU, bob, finish, hitbox_and_shadow, new_rig, octa, seq,  # noqa: E402
                         side_box, wave)

R = new_rig("cc_cell_widow")
R.bone("body", (0, 22, 0), "turn")

# ---------------------------------------------------------------- head and chest
R.box("body", (-10, 16, -12), (10, 30, 8), "chitin")
R.box("body", (-8, 29, -8), (8, 33, 6), "chitin_dark")
R.box("body", (-10.6, 20, -6), (10.6, 23, 2), "iron_band")                     # shackle round her middle
R.box("body", (-2, 23, -12.6), (2, 33, -11), "chitin_red")
R.bone("head", (0, 23, -12), "body")
R.box("head", (-8, 17, -22), (8, 29, -11), "chitin")
R.box("head", (-6.6, 28, -20), (6.6, 31, -12), "chitin_dark")
for x, y, size in ((-4.4, 25, 3.0), (1.4, 25, 3.0), (-6.8, 27.4, 1.8), (5, 27.4, 1.8),
                   (-2.6, 28.8, 1.4), (1.2, 28.8, 1.4), (-7.2, 22.6, 1.4), (5.8, 22.6, 1.4)):
    R.box("head", (x, y, -22.8), (x + size, y + size, -21.8), "violet" if size > 2 else "blood")
for s, side in SIDES:
    fang = "fang_" + side
    R.bone(fang, (4 * s, 19, -21), "head")
    side_box(R, fang, s, 2.4, 6.4, 13, 20, -26, -20, "chitin_dark")
    side_box(R, fang, s, 3, 5, 6, 14, -27, -24, "bone")
    side_box(R, fang, s, 3.4, 4.6, 3, 7, -26.4, -25, "bone")
    palp = "palp_" + side
    R.bone(palp, (8 * s, 20, -18), "head")
    side_box(R, palp, s, 7.4, 10.4, 17, 20.6, -28, -18, "chitin_red")
    side_box(R, palp, s, 7.6, 10.2, 8, 18, -30, -27, "chitin")

# ---------------------------------------------------------------- the abdomen: a cage full of eggs
R.bone("abdomen", (0, 24, 8), "body")
R.box("abdomen", (-6, 19, 7), (6, 29, 14), "chitin_dark")
R.box("abdomen", (-14, 15, 13), (14, 19, 41), "iron_dark")                     # floor of the cage
R.box("abdomen", (-12, 38, 15), (12, 41, 39), "iron_dark")                     # roof
R.box("abdomen", (-9, 41, 19), (9, 44, 35), "chitin")
R.box("abdomen", (-2, 43.6, 22), (2, 45, 32), "chitin_red")
for x in (-13.6, -7.4, -1.2, 5, 11.2):
    for z in (13.4, 38.6):
        R.box("abdomen", (x, 19, z), (x + 2.4, 38, z + 2), "bar")
for z in (19.6, 26, 32.4):
    for x in (-14, 12):
        R.box("abdomen", (x, 19, z), (x + 2, 38, z + 2.4), "bar")
for y in (27,):
    R.box("abdomen", (-14.4, y, 13), (14.4, y + 2, 14.4), "iron_band")
    R.box("abdomen", (-14.4, y, 39.6), (14.4, y + 2, 41), "iron_band")
R.box("abdomen", (-3, 24, 41), (3, 30, 43), "brass")                           # padlock
for x, y, z, sx in ((-9, 19, 16, 8), (1, 19, 18, 9), (-7, 19, 27, 10), (3, 19, 29, 8),
                    (-4, 27, 20, 8), (-10, 25, 30, 7), (3, 26, 24, 7)):
    n = "egg%d%d" % (x + 20, z)
    R.bone(n, (x + sx / 2, y + sx / 2, z + sx / 2), "abdomen")
    R.box(n, (x, y, z), (x + sx, y + sx, z + sx), "silk")
    R.box(n, (x + 1.6, y + 1.6, z - 0.3), (x + sx - 1.6, y + sx - 1.6, z + 0.2), "green")
    R.box(n, (x + 1.6, y + sx - 0.2, z + 1.6), (x + sx - 1.6, y + sx + 0.3, z + sx - 1.6), "green")
for a, b in (((-14, 37, 13), (-4, 39, 14)), ((6, 16, 41), (14, 20, 42))):
    R.box("abdomen", a, b, "silk")

# ---------------------------------------------------------------- eight legs, two joints each
LEGS = []
for s, side in SIDES:
    for i, (z, yaw) in enumerate(((-8, 46), (-3, 18), (2, -12), (7, -40))):
        femur, tibia = "femur_%s%d" % (side, i + 1), "tibia_%s%d" % (side, i + 1)
        R.bone(femur, (8 * s, 22, z), "body", rotation=(0, yaw * s, 36 * s))
        R.box(femur, (8 * s, 19.6, z - 2.6), (27 * s, 24.4, z + 2.6), "chitin")
        R.box(femur, (17 * s, 19.2, z - 3), (20 * s, 24.8, z + 3), "chitin_red")
        R.bone(tibia, (26 * s, 22, z), femur, rotation=(0, 0, -108 * s))
        R.box(tibia, (25 * s, 20, z - 2.2), (46 * s, 24, z + 2.2), "chitin_dark")
        R.box(tibia, (27 * s, 19.6, z - 2.6), (30 * s, 24.4, z + 2.6), "iron_band")
        R.box(tibia, (46 * s, 20.8, z - 1.4), (63 * s if False else 58 * s, 23.2, z + 1.4), "chitin")
        R.box(tibia, (58 * s, 21.2, z - 0.9), (64 * s, 22.8, z + 0.9), "bone")
        # (tips land close to the floor at rest)
        LEGS.append((femur, tibia, s, i))

hitbox_and_shadow(R, 40, 44, 26, 60)


# ---------------------------------------------------------------- posing
def legs(pose, lift=0, out=0, curl=0, only=None, sweep=0):
    """lift raises the knees, curl bends the shins in, sweep swings forward. only = leg numbers."""
    for femur, tibia, s, i in LEGS:
        if only and (i + 1) not in only:
            continue
        pose[femur] = (0, -sweep * s, lift * s)
        pose[tibia] = (0, 0, -curl * s)
    return pose


def P(lift=0, curl=0, sweep=0, **extra):
    pose = legs({}, lift=lift, curl=curl, sweep=sweep)
    for k, v in extra.items():
        pose[k.replace("__", "@")] = v
    return pose


def walk_legs(a, amp=16, lift=18, rate=1.0):
    for femur, tibia, s, i in LEGS:
        phase = 0.0 if (i % 2 == 0) == (s > 0) else 0.5

        def hip(t, s=s, phase=phase):
            w = TAU * (rate * t / a.length + phase)
            return (0, -s * amp * math.sin(w), s * lift * max(0.0, math.cos(w)))

        def knee(t, s=s, phase=phase):
            w = TAU * (rate * t / a.length + phase)
            return (0, 0, -s * lift * 0.7 * max(0.0, math.cos(w)))

        a.bake(femur, "rotation", hip, dt=0.05)
        a.bake(tibia, "rotation", knee, dt=0.05)


idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "body", 1.2)
wave(idle, "head", (3, 4, 0), phase=0.2)
wave(idle, "abdomen", (4, 0, 2), phase=0.45)
for s, side in SIDES:
    wave(idle, "palp_" + side, (10, 6 * s, 0), rate=2, phase=0.25 * s)
    wave(idle, "fang_" + side, (6, 0, 3 * s), rate=2)
for femur, tibia, s, i in LEGS:
    wave(idle, femur, (0, 0, 2.2 * s), phase=0.13 * i)
    wave(idle, tibia, (0, 0, -2.2 * s), phase=0.13 * i)
for k, bone in enumerate(b for b in R.bones if b.startswith("egg")):
    wave(idle, bone, (0.08, 0.08, 0.08), rate=2, phase=0.14 * k, base=(1, 1, 1), channel="scale")

walk = R.anim("walk", 0.8, loop="loop", override=False)
walk_legs(walk)
bob(walk, "body", 1.2, rate=2)
wave(walk, "abdomen", (3, 6, 0))
wave(walk, "head", (3, 0, 0), rate=2)

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, P(lift=30, curl=60, body__p=(0, 64, 0), body=(-30, 0, 0))),
    (0.9, P(lift=26, curl=50, body__p=(0, 26, 0), body=(-14, 0, 0))),
    (1.45, P(lift=-6, curl=-6, body__p=(0, -8, 0), body=(8, 0, 0), abdomen=(14, 0, 0))),
    (1.75, P(lift=22, curl=8, body__p=(0, 3, 0), body=(-20, 0, 0), fang_r=(-40, 0, 14), fang_l=(-40, 0, -14))),
    (2.4, P()),
])
spawn.cues.append({"at": 1.45, "name": "thud", "x": 0, "y": 0, "z": 0})


def raise_front(height, **extra):
    pose = P(**extra)
    legs(pose, lift=height, curl=-40, sweep=26, only=(1,))
    return pose


stab = R.anim("stab", 2.4)
down = {"body": (10, 0, 0), "body__p": (0, -3, 0), "head": (10, 0, 0)}
up = {"body": (-18, 0, 0), "body__p": (0, 3, 0), "head": (-10, 0, 0), "abdomen": (10, 0, 0)}
seq(stab, [
    (0.0, P()),
    (0.8, raise_front(58, **up)),
    (1.0, raise_front(64, **up)),
    (1.1, raise_front(2, **down)),
    (1.25, raise_front(40, **down)),
    (1.45, raise_front(56, **up)),
    (1.6, raise_front(0, **down)),
    (1.85, raise_front(4, **down)),
    (2.4, P()),
])
stab.cues.append({"at": 1.1, "name": "stab", "x": 0, "y": 0, "z": 3})
stab.cues.append({"at": 1.6, "name": "stab", "x": 0, "y": 0, "z": 3})

web = R.anim("web", 3.0)
spread = []
for k, t in enumerate((1.2, 1.4, 1.6, 1.8, 2.0, 2.2, 2.4, 2.6, 2.8)):
    a, b = (14, 2) if k % 2 == 0 else (2, 14)
    pose = P(lift=-12, curl=-10, body__p=(0, -6, 0), abdomen=(-34, 0, 0), turn=(0, k * 45, 0))
    for femur, tibia, s, i in LEGS:
        pose[femur] = (0, 0, s * (-14 + (a if i % 2 == 0 else b)))
    spread.append((t, pose))
seq(web, [(0.0, P()), (0.7, P(lift=24, curl=20, body__p=(0, 4, 0), abdomen=(-44, 0, 0))),
          (1.05, P(lift=-14, curl=-12, body__p=(0, -7, 0), abdomen=(-36, 0, 0)))] + spread
    + [(3.0, P(turn=(0, 360, 0)))], interp="linear")
web.cues.append({"at": 1.2, "name": "whoosh", "x": 0, "y": 1, "z": 0})

pounce = R.anim("pounce", 2.6)
seq(pounce, [
    (0.0, P()),
    (0.6, P(lift=16, curl=34, body__p=(0, -9, 3), body=(8, 0, 0), abdomen=(-10, 0, 0))),
    (0.82, P(lift=20, curl=40, body__p=(0, -10, 4), body=(10, 0, 0))),
    (1.05, P(lift=-26, curl=-20, sweep=14, body__p=(0, 8, 0), body=(-24, 0, 0), fang_r=(-44, 0, 16),
             fang_l=(-44, 0, -16))),
    (1.3, P(lift=20, curl=24, body__p=(0, -9, 0), body=(14, 0, 0), abdomen=(18, 0, 0))),
    (1.6, P(lift=6, curl=6, body__p=(0, -3, 0), body=(4, 0, 0), abdomen=(-8, 0, 0))),
    (2.6, P()),
])
pounce.cues.append({"at": 1.3, "name": "thud", "x": 0, "y": 0, "z": 0})

channel = R.anim("channel", 1.2, loop="loop")
rear = P(lift=4, curl=4, body=(-16, 0, 0), body__p=(0, 1, 0), fang_r=(-30, 0, 12), fang_l=(-30, 0, -12))
frames = []
for t, shake, size in ((0.0, 0, 1.0), (0.3, 6, 1.35), (0.6, 0, 1.0), (0.9, -6, 1.35), (1.2, 0, 1.0)):
    pose = dict(rear)
    pose["abdomen"] = (14, shake, 0)
    for femur, tibia, s, i in LEGS:
        if i == 0:
            pose[femur] = (0, -20 * s, s * (38 + (10 if (shake > 0) == (s > 0) else -6)))
            pose[tibia] = (0, 0, s * 20)
    for bone in R.bones:
        if bone.startswith("egg"):
            pose[bone + "@s"] = size
    frames.append((t, pose))
seq(channel, frames)

blast = R.anim("blast", 1.5)
burst = P(lift=40, curl=-20, body=(-30, 0, 0), body__p=(0, 8, 0), abdomen=(20, 0, 0), fang_r=(-50, 0, 24),
          fang_l=(-50, 0, -24))
for bone in R.bones:
    if bone.startswith("egg"):
        burst[bone + "@s"] = 2.1
seq(blast, [
    (0.0, rear),
    (0.7, P(lift=-10, curl=20, body__p=(0, -7, 0), body=(6, 0, 0), abdomen=(-14, 0, 0))),
    (1.0, burst),
    (1.5, P()),
])

stunned = R.anim("stunned", 1.6, loop="loop")
flat = P(lift=-20, curl=-26, body__p=(0, -10, 0), body=(8, 0, 5), head=(16, 0, 10), abdomen=(12, 0, -6),
         fang_r=(10, 0, -6), fang_l=(10, 0, 6))
seq(stunned, [
    (0.0, flat),
    (0.4, dict(flat, **{"body": (8, 6, -3), "head": (18, 10, -8)})),
    (0.8, dict(flat, **{"body": (8, 0, -5), "head": (16, 0, -10)})),
    (1.2, dict(flat, **{"body": (8, -6, 3), "head": (18, -10, 8)})),
    (1.6, flat),
])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, P()),
    (0.35, P(lift=44, curl=-30, body__p=(0, 9, 0), body=(-30, 0, 0), fang_r=(-50, 0, 20), fang_l=(-50, 0, -20))),
    (0.9, P(lift=-8, curl=14, body__p=(0, -6, 0), body=(6, 0, 18), turn=(0, 0, 0))),
    (1.5, P(lift=4, curl=30, turn=(0, 0, 150), turn__p=(0, 36, 0), body=(0, 0, 10))),
    (2.2, P(lift=8, curl=52, turn=(0, 0, 180), turn__p=(0, 40, 0), body__p=(0, 2, 0), head=(-14, 0, 0))),
])
death.cues.append({"at": 1.5, "name": "thud", "x": 0, "y": 0, "z": 0})

SHOTS = {"spawn": [0, 0.9, 1.45, 1.75], "idle": [0, 0.8, 1.6], "walk": [0, 0.2, 0.4, 0.6],
         "stab": [0.8, 1.1, 1.45, 1.6], "web": [0.7, 1.4, 1.8], "pounce": [0.82, 1.05, 1.3],
         "channel": [0, 0.3, 0.9], "blast": [0.7, 1.0], "stunned": [0, 0.8], "death": [0.35, 0.9, 1.5, 2.2]}

if __name__ == "__main__":
    finish(R, (9, 4, 1), SHOTS, (0, 24, 4), 58, yaw=42, pitch=28)
