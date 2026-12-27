#!/usr/bin/env python3
"""Tinderhorn, the Burnt Stag: the last thing to walk out of a forest that the lava took, its antlers
still alight and its ribs glowing through the char (cc_do_tinder_stag).

Front is -Z, the model's right is +X. About 6 blocks tall to the antler tips. Times match TinderStag.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "doom"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_do_kit import (SIDES, TAU, bob, finish, hide, hitbox_and_shadow, merge, new_rig, seq,  # noqa: E402
                           side_box, wave, wobble)

R = new_rig("cc_do_tinder_stag")

# ---------------------------------------------------------------- body
R.bone("body", (0, 42, 4), "turn")
R.box("body", (-11, 32, -16), (11, 54, -1), "do_char")                               # chest
R.box("body", (-8.4, 34, -2), (8.4, 52, 13), "do_char_dark")                         # barrel
R.box("body", (-11, 34, 12), (11, 54, 26), "do_char")                                # haunch
R.box("body", (-8, 52, -13), (8, 57, -3), "do_char")                                 # withers
R.box("body", (-9, 29, -18), (9, 41, -13), "do_fur_dark")                            # ruff
R.box("body", (-6, 25, -17), (6, 30, -12), "do_fur_dark")
R.box("body", (-4.4, 34.6, -2), (4.4, 36, 13), "do_magma")                           # the coals inside
for s, side in SIDES:
    for z in (0, 4.6, 9.2):                                                          # ribs
        side_box(R, "body", s, 8.2, 9.6, 36, 50, z, z + 2.2, "do_char", rot=("x", 22.5))
    side_box(R, "body", s, 8.0, 8.8, 37, 49, -1, 12, "do_magma")
    side_box(R, "body", s, 10.6, 11.6, 40, 44, -12, -6, "do_magma")
    side_box(R, "body", s, 10.6, 11.6, 44, 47, 16, 21, "do_magma")
for n, z in enumerate((-11, -3, 4, 11, 18)):                                         # smouldering spine
    R.cbox("body", (0, 57.4 if n < 2 else 54.4, z), (3.4, 4.6, 3.4), "do_crust", rot=("x", 22.5))
    R.cbox("body", (0, 60.2 if n < 2 else 57.2, z + 1), (1.8, 1.8, 1.8), "do_magma", rot=("y", 45))
R.bone("tail", (0, 52, 25), "body")
R.box("tail", (-3.6, 47, 24), (3.6, 55, 31), "do_char_dark")
R.box("tail", (-2.4, 52, 30), (2.4, 60, 34), "do_fur_dark")
R.box("tail", (-1.4, 58, 32), (1.4, 63, 35), "do_magma", rot=("y", 45))

# ---------------------------------------------------------------- neck and head
R.bone("neck", (0, 49, -12), "body", rotation=(-32, 0, 0))
R.box("neck", (-6.6, 45, -18), (6.6, 72, -7), "do_char")
R.box("neck", (-3.4, 46, -8), (3.4, 71, -3), "do_fur_dark")
R.box("neck", (-5, 44, -20), (5, 60, -17), "do_fur_dark")
R.box("neck", (-7, 62, -15), (7, 64.6, -9), "do_magma")
R.bone("head", (0, 70, -13), "neck", rotation=(32, 0, 0))
R.box("head", (-7.4, 66, -22), (7.4, 79, -8), "do_char")
R.box("head", (-4.8, 65, -34), (4.8, 74, -21), "do_char_dark")
R.box("head", (-5.2, 68, -37), (5.2, 73, -33), "do_fur_dark")
R.box("head", (-7.8, 74.6, -23), (7.8, 77.4, -17), "do_crust")                       # heavy brow
for s, side in SIDES:
    side_box(R, "head", s, 1.6, 3.4, 69.4, 71, -37.6, -36.8, "do_magma")             # nostrils
    side_box(R, "head", s, 6.8, 8.2, 71, 74.4, -21.4, -17, "do_glow")                # eyes
    side_box(R, "head", s, 7, 15, 75, 78.6, -12, -8.6, "do_char_dark", rot=("z", 22.5 * s))
R.bone("jaw", (0, 66, -16), "head")
R.box("jaw", (-4, 61.4, -33), (4, 66, -15), "do_char_dark")
R.box("jaw", (-3, 65.6, -31), (3, 66.4, -20), "do_maw")

# ---------------------------------------------------------------- antlers, burning
FIRES = []


def fire(name, parent, x, y, z, size):
    R.bone(name, (x, y, z), parent)
    R.cbox(name, (x, y + size * 0.3, z), (size, size * 1.1, size), "do_magma", rot=("y", 45))
    R.cbox(name, (x, y + size * 1.1, z), (size * 0.55, size * 1.2, size * 0.55), "do_lava")
    FIRES.append(name)


for s, side in SIDES:
    low, high = "antler_" + side, "crown_" + side
    R.bone(low, (5 * s, 78, -13), "head", rotation=(0, 0, -30 * s))
    side_box(R, low, s, 3, 7.4, 76, 97, -15.2, -10.8, "do_horn")
    side_box(R, low, s, 3.6, 6.4, 81, 83.8, -30, -14, "do_horn")                     # brow tine
    side_box(R, low, s, 3.6, 6.4, 81, 92, -30, -27, "do_char")
    side_box(R, low, s, 6, 21, 88, 90.8, -14.4, -11.6, "do_horn")                    # outer tine
    side_box(R, low, s, 18.2, 21, 88, 99, -14.4, -11.6, "do_char")
    fire("fire_%s0" % side, low, 5 * s, 93, -28.5, 4.4)
    fire("fire_%s1" % side, low, 19.6 * s, 100, -13, 4.4)
    R.bone(high, (5 * s, 96, -13), low, rotation=(0, 0, 34 * s))
    side_box(R, high, s, 3.2, 6.8, 95, 108, -14.8, -11.2, "do_horn")
    side_box(R, high, s, 3.8, 6.2, 100, 102.6, -14, -1, "do_horn")                   # back tine
    side_box(R, high, s, 3.8, 6.2, 100, 109, -3.6, -1, "do_char")
    side_box(R, high, s, -3, 4, 106, 108.6, -14.4, -11.8, "do_char", rot=("z", -22.5 * s))
    fire("fire_%s2" % side, high, 5 * s, 108, -13, 5)
    fire("fire_%s3" % side, high, 5 * s, 110, -2.3, 3.8)

# ---------------------------------------------------------------- legs
for s, side in SIDES:
    front, shin = "leg_f" + side, "shin_f" + side
    R.bone(front, (8 * s, 37, -10), "turn")
    side_box(R, front, s, 4.4, 11.8, 19, 42, -14, -6, "do_char")
    side_box(R, front, s, 11.2, 12.4, 26, 36, -11.4, -8.6, "do_magma")
    R.bone(shin, (8 * s, 20, -10), front)
    side_box(R, shin, s, 5, 11, 17.4, 22.6, -13.6, -6.8, "do_char_dark")
    side_box(R, shin, s, 5.8, 10.2, 3, 19, -12.4, -8, "do_char_dark")
    side_box(R, shin, s, 4.8, 11.2, 0, 4.6, -14.6, -7, "do_basalt")
    side_box(R, shin, s, 5.2, 10.8, 4.4, 5.6, -14, -7.4, "do_magma")
    back, hock = "leg_b" + side, "shin_b" + side
    R.bone(back, (9 * s, 41, 17), "turn")
    side_box(R, back, s, 4.6, 13.4, 28, 46, 11, 25, "do_char")
    side_box(R, back, s, 5.4, 11.8, 21, 30, 16, 26, "do_char")
    R.bone(hock, (9 * s, 24, 22), back)
    side_box(R, hock, s, 6, 11, 4, 26, 20, 25, "do_char_dark")
    side_box(R, hock, s, 5.4, 11.8, 0, 4.6, 17, 25.6, "do_basalt")
    side_box(R, hock, s, 5.8, 11.4, 4.4, 5.6, 17.6, 25.2, "do_magma")

hitbox_and_shadow(R, 40, 72, 66, 46)

# ---------------------------------------------------------------- animations


def flicker(anim, amount=0.28, rate=4.0, base=1.0):
    for n, name in enumerate(FIRES):
        def size(t, n=n):
            a = base * (1 + amount * math.sin(TAU * (rate * t / anim.length + n * 0.37)))
            b = base * (1 + amount * 1.3 * math.sin(TAU * (rate * t / anim.length + n * 0.37 + 0.25)))
            return (a, b, a)
        anim.bake(name, "scale", size, dt=0.1)


def fires(size):
    return {name + "@s": size for name in FIRES}


idle = R.anim("idle", 2.8, loop="loop", override=False)
bob(idle, "body", 0.6, rate=1)
idle.bake("neck", "rotation", lambda t: (3 * wobble(t, 2.8, 1), 6 * wobble(t, 2.8, 1, 0.25), 0), dt=0.1)
idle.bake("head", "rotation", lambda t: (4 * wobble(t, 2.8, 2), 8 * wobble(t, 2.8, 1, 0.3), 0), dt=0.1)
wave(idle, "tail", (16, 14, 0), rate=2)
wave(idle, "jaw", (4, 0, 0), rate=2, base=(3, 0, 0))
flicker(idle)

walk = R.anim("walk", 1.1, loop="loop", override=False)
for upper, lower, phase, bend in (("leg_fr", "shin_fr", 0.0, 34), ("leg_bl", "shin_bl", 0.0, -30),
                                  ("leg_fl", "shin_fl", 0.5, 34), ("leg_br", "shin_br", 0.5, -30)):
    walk.bake(upper, "rotation", lambda t, p=phase: (23 * wobble(t, 1.1, 1, p), 0, 0), dt=0.05)
    walk.bake(lower, "rotation", lambda t, p=phase, k=bend: (k * max(0.0, math.cos(TAU * (t / 1.1 + p + 0.5))), 0, 0),
              dt=0.05)
bob(walk, "body", 1.4, rate=2)
wave(walk, "neck", (5, 0, 0), rate=2)
wave(walk, "head", (4, 0, 0), rate=2, phase=0.25)
wave(walk, "tail", (10, 20, 0), rate=2)
flicker(walk)


def stance(front=0.0, front_shin=0.0, back=0.0, back_shin=0.0):
    pose = {}
    for side in ("r", "l"):
        pose["leg_f" + side] = (front, 0, 0)
        pose["shin_f" + side] = (front_shin, 0, 0)
        pose["leg_b" + side] = (back, 0, 0)
        pose["shin_b" + side] = (back_shin, 0, 0)
    return pose


REAR = merge(stance(0, 0, 24, -6), {"turn": (-24, 0, 0), "turn@p": (0, 10, 0), "leg_fr": (-62, 0, 0),
                                    "shin_fr": (96, 0, 0), "leg_fl": (-40, 0, 0), "shin_fl": (104, 0, 0),
                                    "neck": (-6, 0, 0), "head": (-14, 0, 0), "jaw": (30, 0, 0)})
STAMP = merge(stance(-12, 0, 8, 0), {"turn": (7, 0, 0), "turn@p": (0, -2, 0), "body@p": (0, -3, 0),
                                     "neck": (16, 0, 0), "head": (8, 0, 0)})
# lying with its legs under it
LYING = merge(stance(-72, 128, -58, 112), {"turn@p": (0, -23, 0), "neck": (56, 0, 0), "head": (-6, 0, 0),
                                           "tail": (-20, 0, 0)})

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, merge(LYING, fires(0.05))),
    (0.6, merge(LYING, fires(0.1), {"neck": (30, 0, 0)})),
    (1.05, merge(stance(-6, 4, -40, 78), {"turn@p": (0, -10, 0), "turn": (-10, 0, 0), "neck": (-4, 0, 0)},
                 fires(0.4))),
    (1.4, merge(stance(), {"neck": (20, 0, 0)}, fires(0.6))),
    (1.7, merge(stance(), {"neck": (-22, 0, 0), "head": (-18, 0, 0), "jaw": (34, 0, 0)}, fires(2.1))),
    (2.05, merge(stance(), {"neck": (-18, 0, 0), "head": (-14, 0, 0), "jaw": (28, 0, 0)}, fires(1.5))),
    (2.4, merge(stance(), fires(1.0))),
])
spawn.cues.append({"at": 1.7, "name": "roar", "x": 0, "y": 4.0, "z": 1.8})

# paws the ground, puts its antlers down and runs
charge = R.anim("charge", 3.0)
head_down = {"neck": (58, 0, 0), "head": (6, 0, 0), "body@p": (0, -2, 0)}
frames = [(0.0, merge(stance(), fires(1.0)))]
frames += [(0.25, merge(stance(), {"neck": (26, 0, 0), "leg_fr": (-42, 0, 0), "shin_fr": (60, 0, 0)}, fires(1.2))),
           (0.45, merge(stance(), {"neck": (34, 0, 0), "leg_fr": (18, 0, 0), "shin_fr": (10, 0, 0)}, fires(1.3))),
           (0.65, merge(stance(), head_down, {"leg_fr": (-42, 0, 0), "shin_fr": (60, 0, 0)}, fires(1.4))),
           (0.85, merge(stance(), head_down, {"leg_fr": (20, 0, 0), "shin_fr": (10, 0, 0)}, fires(1.6))),
           (1.05, merge(stance(16, 0, -14, 0), head_down, {"turn@p": (0, -3, 3)}, fires(1.8)))]
for n in range(6):
    t = 1.2 + n * 0.16
    if n % 2 == 0:
        legs = stance(-52, 20, 40, -10)
        lift = (0, 5, 0)
    else:
        legs = stance(28, 62, -30, 22)
        lift = (0, 0, 0)
    frames.append((t, merge(legs, head_down, {"turn@p": lift, "tail": (-30, 0, 0)}, fires(1.9))))
frames += [(2.25, merge(stance(-26, 0, 20, 0), {"turn": (-8, 0, 0), "turn@p": (0, 3, 0), "neck": (-20, 0, 0),
                                                "head": (-20, 0, 0), "jaw": (26, 0, 0)}, fires(1.5))),
           (2.6, merge(stance(), {"neck": (-6, 0, 0)}, fires(1.1))),
           (3.0, merge(stance(), fires(1.0)))]
seq(charge, frames)
charge.cues.append({"at": 1.1, "name": "whoosh", "x": 0, "y": 2.0, "z": 2.0})

# two low scythes with the antlers, right to left and back
sweep = R.anim("sweep", 3.6)


def swing(yaw, tilt, bent=1.0):
    return merge(stance(-14 * bent, 30 * bent, 12 * bent, -8 * bent),
                 {"body@p": (0, -9 * bent, 0), "body": (8 * bent, yaw * 0.2, 0), "neck": (66 * bent, yaw, 0),
                  "head": (16 * bent, yaw * 0.25, tilt), "turn@p": (0, -3 * bent, 0)})


seq(sweep, [
    (0.0, merge(stance(), fires(1.0))),
    (0.7, merge(swing(62, -18), fires(1.3))),
    (0.95, merge(swing(72, -22), fires(1.5))),
    (1.2, merge(swing(0, 0), fires(1.8))),
    (1.45, merge(swing(-68, 20), fires(1.5))),
    (2.0, merge(swing(-78, 24), fires(1.2))),
    (2.5, merge(swing(-74, 24), fires(1.5))),
    (2.75, merge(swing(0, 0), fires(1.8))),
    (3.0, merge(swing(68, -20), fires(1.4))),
    (3.6, merge(stance(), fires(1.0))),
])
sweep.cues.append({"at": 1.2, "name": "whoosh", "x": 0, "y": 1.0, "z": 2.5})

# rears, stamps and sets the air alight
kindle = R.anim("kindle", 3.6)
held = merge(stance(-4, 0, 4, 0), {"neck": (-24, 0, 0), "head": (-24, 0, 0), "jaw": (36, 0, 0)})
seq(kindle, [
    (0.0, merge(stance(), fires(1.0))),
    (0.45, merge(REAR, fires(1.3))),
    (0.9, merge(REAR, {"turn": (-28, 0, 0), "turn@p": (0, 11, 0)}, fires(1.6))),
    (1.2, merge(STAMP, fires(2.6))),
    (1.55, merge(held, fires(2.2))),
    (1.9, merge(held, {"neck": (-24, 16, 0)}, fires(2.7))),
    (2.3, merge(held, {"neck": (-24, -16, 0)}, fires(2.1))),
    (2.65, merge(held, fires(2.5))),
    (3.1, merge(stance(), {"neck": (12, 0, 0)}, fires(1.1))),
    (3.6, merge(stance(), fires(1.0))),
])
kindle.cues.append({"at": 1.2, "name": "clang", "x": 0, "y": 0, "z": 1.0})

channel = R.anim("channel", 1.6, loop="loop")
base = merge(stance(), {"neck": (-18, 0, 0), "head": (-10, 0, 0), "jaw": (20, 0, 0)})
seq(channel, [
    (0.0, merge(base, fires(1.3))),
    (0.4, merge(base, {"leg_fr": (-34, 0, 0), "shin_fr": (54, 0, 0), "head": (-16, 10, 0)}, fires(2.0))),
    (0.8, merge(base, {"body@p": (0, -1.5, 0), "tail": (-24, 0, 0)}, fires(1.3))),
    (1.2, merge(base, {"leg_fl": (-34, 0, 0), "shin_fl": (54, 0, 0), "head": (-16, -10, 0)}, fires(2.0))),
    (1.6, merge(base, fires(1.3))),
])

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, merge(stance(), fires(1.0))), (0.65, merge(REAR, fires(2.0))),
    (0.86, merge(REAR, {"turn": (-30, 0, 0), "turn@p": (0, 12, 0), "neck": (-18, 0, 0)}, fires(2.4))),
    (1.0, merge(STAMP, {"jaw": (36, 0, 0)}, fires(3.2))),
    (1.5, merge(stance(), fires(1.0))),
])
blast.cues.append({"at": 1.0, "name": "clang", "x": 0, "y": 0, "z": 1.0})

stunned = R.anim("stunned", 1.8, loop="loop")
kneel = merge(stance(-60, 112, -6, 8), {"turn": (13, 0, 0), "turn@p": (0, -9, 0), "jaw": (26, 0, 0)})
seq(stunned, [
    (0.0, merge(kneel, {"neck": (46, 18, 0), "head": (-10, 0, 14)}, fires(0.25))),
    (0.45, merge(kneel, {"neck": (52, 0, 0), "head": (-4, 0, 0)}, fires(0.45))),
    (0.9, merge(kneel, {"neck": (46, -18, 0), "head": (-10, 0, -14)}, fires(0.2))),
    (1.35, merge(kneel, {"neck": (52, 0, 0), "head": (-4, 0, 0)}, fires(0.4))),
    (1.8, merge(kneel, {"neck": (46, 18, 0), "head": (-10, 0, 14)}, fires(0.25))),
])

death = R.anim("death", 2.6, loop="hold")
down = merge(stance(-46, 70, -30, 54), {"turn": (0, 0, 82), "turn@p": (22, 13, 0), "neck": (34, 0, -18),
                                        "head": (6, 0, -20), "jaw": (30, 0, 0), "tail": (-30, 0, 0)})
seq(death, [
    (0.0, merge(stance(), fires(1.0))),
    (0.45, merge(REAR, fires(2.4))),
    (0.95, merge(kneel, {"neck": (30, 0, 0)}, fires(1.0))),
    (1.6, merge(down, fires(0.7))),
    (1.85, merge(down, {"turn": (0, 0, 76), "turn@p": (22, 16, 0)}, fires(0.4))),
    (2.1, merge(down, fires(0.2))),
    (2.6, merge(down, fires(0.0))),
])
death.cues.append({"at": 1.6, "name": "clang", "x": 0, "y": 0.3, "z": 0})

SHOTS = {"spawn": [0, 1.05, 1.4, 1.7, 2.4], "idle": [0, 0.7, 1.4], "walk": [0, 0.27, 0.55],
         "charge": [0.25, 0.85, 1.2, 1.36, 2.25], "sweep": [0.7, 1.2, 1.45, 2.5, 2.75, 3.0],
         "kindle": [0.45, 0.9, 1.2, 1.9], "channel": [0, 0.4], "blast": [0.65, 1.0], "stunned": [0, 0.9],
         "death": [0.45, 0.95, 1.6, 2.6]}

if __name__ == "__main__":
    finish(R, (7, 8, 2), SHOTS, (0, 50, -6), 66, yaw=48, pitch=14)
