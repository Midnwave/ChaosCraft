#!/usr/bin/env python3
"""The Night Porter: a faceless hotel porter in a red coat and pillbox cap, a pair of numbered doors
strapped to his back, a ring of keys as long as his arm and a hand bell (cc_dd_night_porter).

Front is -Z. About four and a half blocks tall. Times match NightPorter.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_dd_kit import (SIDES, bob, chain_link, done, gait, hitbox_and_shadow, merge, new_rig, octa,  # noqa: E402
                           seq, shake, side_box, wave)

R = new_rig("cc_dd_night_porter")

# ---------------------------------------------------------------- legs
R.bone("hips", (0, 30, 0), "turn")
R.box("hips", (-10, 27, -5), (10, 35, 6), "dd_uniform_dark")
R.box("hips", (-10.6, 32, -5.6), (10.6, 35.4, 6.6), "black")
R.box("hips", (-2.4, 31.6, -6.4), (2.4, 35.8, -5.4), "dd_piping")
for s, side in SIDES:
    R.bone("leg_" + side, (6 * s, 30, 0), "turn")
    side_box(R, "leg_" + side, s, 2.4, 10, 15, 30, -4, 4.6, "dd_uniform_dark")
    side_box(R, "leg_" + side, s, 9.4, 10.6, 15, 30, -1, 1, "dd_piping")
    R.bone("shin_" + side, (6.4 * s, 16, 0), "leg_" + side)
    side_box(R, "shin_" + side, s, 2.8, 9.8, 3, 17, -3.4, 4, "dd_uniform_dark")
    side_box(R, "shin_" + side, s, 2, 10.6, 0, 6, -4.6, 5, "black")
    side_box(R, "shin_" + side, s, 2.6, 10, 0, 4, -10, -4, "black")

# ---------------------------------------------------------------- coat
R.bone("body", (0, 33, 0), "turn")
R.box("body", (-11, 33, -6), (11, 56, 7), "dd_uniform")
R.box("body", (-14, 48, -5.4), (14, 57, 6.4), "dd_uniform")
R.box("body", (-9, 26, -6.6), (-1, 36, 6.6), "dd_uniform")
R.box("body", (1, 26, -6.6), (9, 36, 6.6), "dd_uniform")
R.box("body", (-1.2, 33, -7), (1.2, 55, -5.8), "dd_piping")
for y in (37, 42, 47, 52):
    for x in (-6.6, 4.4):
        R.box("body", (x, y, -7.4), (x + 2.2, y + 2.2, -5.8), "dd_piping")
R.box("body", (-7, 54, -6.8), (7, 58, -5), "dd_uniform_dark")
for s, side in SIDES:
    side_box(R, "body", s, 11, 17, 55.4, 58.6, -5, 6, "dd_piping")             # epaulettes
    for z in (-5, -1.6, 1.8, 4.6):
        side_box(R, "body", s, 16, 17.2, 51.4, 55.6, z, z + 1.2, "dd_piping")
    side_box(R, "body", s, 7, 9.4, 33, 57, 6.8, 8.6, "dd_apron")               # straps

# ---------------------------------------------------------------- a head with nothing on it but a keyhole
R.bone("neck", (0, 57, 0), "body")
R.box("neck", (-3, 56, -3), (3, 62, 3), "dd_pale_dark")
R.bone("head", (0, 61, 0), "neck")
R.box("head", (-7, 61, -7), (7, 75, 6), "dd_pale")
R.box("head", (-6, 59.6, -6), (6, 61.4, 5), "dd_pale_dark")
R.box("head", (-5.6, 75, -5.6), (5.6, 76.6, 4.6), "dd_pale")
R.bone("keyhole", (0, 69, -7), "head")
octa(R, "keyhole", (0, 70.4, -7.4), 2.2, 0.6, "black", axis="z")
R.box("keyhole", (-1.2, 64.6, -7.9), (1.2, 69.4, -6.9), "black")
R.box("keyhole", (-0.6, 69.6, -8.4), (0.6, 71.2, -7.8), "dd_gold")
R.bone("cap", (0, 75, 0), "head")
octa(R, "cap", (0, 79, -0.4), 6.6, 3.6, "dd_uniform")
octa(R, "cap", (0, 76.2, -0.4), 6.9, 1.0, "dd_piping")
R.box("cap", (-1.4, 82.4, -1.8), (1.4, 84.4, 1.0), "dd_piping")

# ---------------------------------------------------------------- the two doors on his back
for s, side in SIDES:
    door = "door_" + side
    R.bone(door, (8 * s, 20, 13), "turn")
    side_box(R, door, s, 0.3, 17, 20, 76, 10.6, 15, "dd_wood")
    side_box(R, door, s, 3, 14.4, 54, 71, 15, 16.2, "dd_panel")
    side_box(R, door, s, 3, 14.4, 25, 48, 15, 16.2, "dd_panel")
    side_box(R, door, s, 3, 14.4, 54, 71, 9.4, 10.6, "dd_panel")
    side_box(R, door, s, 3, 14.4, 25, 48, 9.4, 10.6, "dd_panel")
    side_box(R, door, s, 1.6, 4.4, 45, 49, 15, 18.4, "dd_brass")               # knob
    side_box(R, door, s, 1.6, 4.4, 45, 49, 7.2, 10.6, "dd_brass")
    side_box(R, door, s, 5, 12, 62, 68, 16.2, 17, "dd_piping")                 # room number plate
    for y in (26, 66):
        side_box(R, door, s, 15.4, 18, y, y + 5, 9.8, 15.8, "dd_brass")

# ---------------------------------------------------------------- arms
for s, side in SIDES:
    arm, fore, hand = "arm_" + side, "fore_" + side, "hand_" + side
    R.bone(arm, (15 * s, 54, 0), "body")
    side_box(R, arm, s, 13, 19.4, 38, 56, -3.6, 4, "dd_uniform")
    R.bone(fore, (16 * s, 39, 0), arm)
    side_box(R, fore, s, 13.4, 19, 23, 40, -3, 3.4, "dd_uniform")
    side_box(R, fore, s, 12.8, 19.6, 23, 27, -3.6, 4, "dd_piping")
    R.bone(hand, (16 * s, 23, 0), fore)
    side_box(R, hand, s, 13, 19.4, 16, 23.4, -3.4, 3.4, "dd_linen")
    side_box(R, hand, s, 13.4, 19, 13, 16.4, -3.4, 0, "dd_linen")
    side_box(R, hand, s, 11.6, 13.4, 17, 21, -3.4, -1, "dd_linen")

# the great key ring in the left hand: a ring, and one key long enough to sweep the floor with
R.bone("keys", (-16, 18, -2), "hand_l")
for i, (x, y) in enumerate(((0, 0), (1, -1), (-1, -1))):
    chain_link(R, "keys", (-16 + x * 4, 14 + y * 3, -3 - i * 0.3), 9, 6, 1.4, "dd_brass", plane="x")
R.box("keys", (-17.2, 8.8, -36), (-14.8, 11.2, -4), "dd_piping")
R.box("keys", (-18.4, 7.8, -12), (-13.6, 12.2, -8), "dd_brass")
for z, h in ((-36, 8), (-31, 6), (-27, 4)):
    R.box("keys", (-17, 11 - h - 1, z), (-15, 9.4, z + 2.4), "dd_piping")
for x, drop in ((-20, 6), (-12, 4)):
    R.box("keys", (x - 0.8, 1 + drop, -4), (x + 0.8, 13, -2.4), "dd_brass")
    R.box("keys", (x - 2, 1 + drop, -4.4), (x + 2, 4 + drop, -2), "dd_brass")

# a hand bell in the right hand
R.bone("bell", (16, 17, -2), "hand_r")
R.box("bell", (15, 14, -3), (17, 20, -1), "dd_wood_dark")
octa(R, "bell", (16, 11.4, -2), 3.2, 2.6, "dd_piping")
octa(R, "bell", (16, 8.2, -2), 4.6, 1.4, "dd_piping")
R.box("bell", (15.2, 4.6, -2.8), (16.8, 7, -1.2), "dd_steel")

hitbox_and_shadow(R, 40, 72, 64, 44)

REST = merge({"body": (0, 0, 0), "head": (0, 0, 0), "arm_r": (0, 0, 8), "arm_l": (0, 0, -8),
              "fore_r": (-12, 0, 0), "fore_l": (-12, 0, 0)})


def legs(bend=0.0, spread=0.0):
    return {"leg_r": (-bend, 0, spread), "leg_l": (-bend, 0, -spread), "shin_r": (bend * 2, 0, 0),
            "shin_l": (bend * 2, 0, 0)}


def drop(amount):
    return {"body@p": (0, -amount, 0), "hips@p": (0, -amount, 0), "leg_r@p": (0, -amount, 0),
            "leg_l@p": (0, -amount, 0)}


def arm(side, rx=0.0, ry=0.0, rz=0.0, elbow=-12.0, wrist=0.0):
    s = 1 if side == "r" else -1
    return {"arm_" + side: (rx, ry * s, rz * s), "fore_" + side: (elbow, 0, 0), "hand_" + side: (wrist, 0, 0)}


def doors(rx=0.0, ry=0.0, rz=0.0, p=(0, 0, 0)):
    """Both leaves together: tipped, turned outward and moved."""
    return {"door_r": (rx, ry, rz), "door_l": (rx, -ry, -rz), "door_r@p": p, "door_l@p": (-p[0], p[1], p[2])}


# flat on the floor in front of him, and flat on the floor to either side
FRONT = doors(92, 0, 0, (0, -17, -26))
SIDEWAYS = doors(0, 0, -90, (-8, -17, -14))
RAISED = doors(34, 0, 0, (0, 26, -10))
UP = merge(arm("r", -168, 0, 12, -8), arm("l", -168, 0, 12, -8))

# ---------------------------------------------------------------- animations
idle = R.anim("idle", 3.0, loop="loop", override=False)
wave(idle, "body", (1.6, 0, 1.2), rate=1)
bob(idle, "body", 0.5, rate=2)
wave(idle, "head", (0, 0, 9), rate=1, phase=0.2)
wave(idle, "cap", (0, 0, 3), rate=1, phase=0.35)
wave(idle, "arm_r", (4, 0, 0), rate=1, base=(0, 0, 8))
wave(idle, "arm_l", (-4, 0, 0), rate=1, base=(0, 0, -8))
wave(idle, "keys", (0, 0, 9), rate=2)
wave(idle, "bell", (6, 0, 6), rate=2, phase=0.3)
wave(idle, "door_r", (0, 3, 0), rate=1)
wave(idle, "door_l", (0, -3, 0), rate=1)

walk = R.anim("walk", 1.2, loop="loop", override=False)
gait(walk, [("leg_r", "shin_r", 0.0), ("leg_l", "shin_l", 0.5)], swing=24, knee=28)
bob(walk, "body", 1.4, rate=2)
bob(walk, "hips", 1.4, rate=2)
wave(walk, "body", (3, 5, 3), rate=1, base=(8, 0, 0))
wave(walk, "head", (0, 0, 6), rate=2)
wave(walk, "arm_r", (22, 0, 0), rate=1, phase=0.5, base=(0, 0, 9))
wave(walk, "arm_l", (16, 0, 0), rate=1, base=(0, 0, -9))
wave(walk, "keys", (14, 0, 12), rate=2)
wave(walk, "bell", (18, 0, 8), rate=2, phase=0.2)
wave(walk, "door_r", (4, 6, 0), rate=2, phase=0.2, base=(6, 4, 0))
wave(walk, "door_l", (4, -6, 0), rate=2, phase=0.7, base=(6, -4, 0))

spawn = R.anim("spawn", 2.4)
tucked = merge(REST, legs(58, 4), drop(18), arm("r", -40, -20, -4, -80), arm("l", -40, -20, -4, -80),
               doors(0, 0, 0, (0, -14, -26)), {"body": (30, 0, 0), "head": (24, 0, 0), "cap@p": (0, 0, 0)})
seq(spawn, [(0.0, tucked)]
    + shake(0.35, 0.95, 0.2, merge(tucked, doors(0, 0, 3, (0, -14, -26))),
            merge(tucked, doors(0, 0, -3, (0, -14, -26))))
    + [(1.3, merge(REST, legs(6), doors(-6, 100, 0, (10, 0, -10)), {"head": (-6, 0, 0)})),
       (1.6, merge(REST, legs(10), doors(0, 70, 0, (6, 0, -4)), arm("r", -34, -40, 0, -84), {"body": (38, 0, 0),
                                                                          "head": (10, 0, 0)})),
       (1.95, merge(REST, legs(10), doors(0, 20, 0), arm("r", -34, -40, 0, -84), {"body": (38, 0, 0),
                                                                                 "cap@p": (0, 5, -2)})),
       (2.4, REST)])

# 1.20 the doors come down in front of him, 2.00 one to each side
slam = R.anim("doorslam", 3.0)
heave = merge(REST, legs(20, 8), drop(5), UP, RAISED, {"body": (-14, 0, 0), "head": (-10, 0, 0)})
smash = merge(REST, legs(34, 8), drop(9), arm("r", -62, 0, 8, -6), arm("l", -62, 0, 8, -6), FRONT,
              {"body": (30, 0, 0), "head": (-18, 0, 0)})
wide = merge(REST, legs(6, 6), arm("r", -20, 0, 150, -10), arm("l", -20, 0, 150, -10), doors(0, 0, -20, (-6, 14, -14)),
             {"body": (-8, 0, 0)})
split = merge(REST, legs(30, 18), drop(8), arm("r", 0, 0, 84, -4), arm("l", 0, 0, 84, -4), SIDEWAYS,
              {"body": (16, 0, 0), "head": (-6, 0, 0)})
seq(slam, [(0.0, REST), (0.45, merge(REST, legs(26, 6), drop(6), doors(-10, 0, 0, (0, 4, 4)), {"body": (20, 0, 0)})),
           (0.9, heave), (1.05, merge(heave, {"body": (-20, 0, 0)})), (1.2, smash), (1.45, smash),
           (1.75, wide), (2.0, split), (2.25, split), (2.65, merge(REST, doors(0, 20, -16, (0, 8, 0)), {"body": (6, 0, 0)})),
           (3.0, REST)], interp="linear")

# 1.20 to 2.40 the key goes round along the floor, a turn and a quarter
keys = R.anim("keys", 3.0)
reach = merge(REST, legs(36, 16), drop(10), arm("l", -46, 0, 14, -6, 4), arm("r", 24, 0, 46),
              doors(10, 34, 0, (3, 0, 0)), {"body": (30, 0, 0), "head": (-22, 0, 0), "keys": (6, 0, 0),
                                            "keys@s": 1.35})
seq(keys, [(0.0, merge(REST, {"turn": (0, 0, 0)})),
           (0.6, merge(REST, legs(20, 10), drop(5), arm("l", 40, 0, 74, -10), {"turn": (0, 60, 0),
                                                                                "keys@s": 1.2})),
           (1.05, merge(reach, {"turn": (0, 52, 0), "body": (24, 20, 0)})),
           (1.2, merge(reach, {"turn": (0, 10, 0)})),
           (1.44, merge(reach, {"turn": (0, -80, 0)})),
           (1.68, merge(reach, {"turn": (0, -170, 0)})),
           (1.92, merge(reach, {"turn": (0, -260, 0)})),
           (2.16, merge(reach, {"turn": (0, -350, 0)})),
           (2.4, merge(reach, {"turn": (0, -440, 0)})),
           (2.65, merge(REST, legs(8, 6), {"turn": (0, -372, 0), "body": (8, -20, 0)})),
           (3.0, merge(REST, {"turn": (0, -360, 0)}))], interp="linear")

# knocks at 0.60, 1.30 and 2.10, with the doors stood up in front of him
knock = R.anim("knock", 3.0)
stood = merge(REST, doors(0, 0, 0, (0, -16, -42)), legs(10, 6), drop(2))
cocked = merge(stood, arm("r", -74, 0, 16, -108), {"body": (-2, 22, 0), "head": (0, -16, 14)})
rap = merge(stood, arm("r", -92, -12, 4, -18), {"body": (16, -10, 0), "head": (6, 8, -10),
                                                "door_r@p": (0, -16, -45), "door_l@p": (0, -16, -45)})
seq(knock, [(0.0, REST), (0.3, merge(REST, doors(20, 80, 0, (10, 8, -20)))), (0.48, cocked), (0.6, rap),
            (0.74, cocked), (1.0, merge(cocked, {"head": (0, -16, -18)})), (1.18, cocked), (1.3, rap),
            (1.46, cocked), (1.75, merge(cocked, {"head": (0, -16, 26)})), (1.98, cocked), (2.1, rap),
            (2.28, cocked), (2.6, merge(REST, doors(20, 70, 0, (8, 6, -16)))), (3.0, REST)], interp="linear")

# 1.20 and 1.90 the hand bell rings over his head
ring = R.anim("bell", 3.0)
high = merge(REST, legs(2, 4), arm("r", -164, 0, 22, -10, -30), arm("l", 10, 0, 30),
             {"body": (-10, 0, -4), "head": (-16, 0, -8)})
clang = merge(REST, legs(14, 4), drop(3), arm("r", -148, 0, 34, -24, 40), arm("l", 16, 0, 40),
              doors(0, 26, 0, (3, 0, 0)), {"body": (-2, 0, 6), "head": (-6, 0, 12), "bell@s": 1.7, "cap@p": (0, 3, 0)})
seq(ring, [(0.0, REST), (0.5, merge(REST, arm("r", -40, 0, 40, -70))), (1.0, merge(high, {"bell@s": 1.5})),
           (1.2, clang), (1.35, merge(high, {"bell@s": 1.6})), (1.5, merge(clang, {"cap@p": (0, 0, 0)})),
           (1.72, merge(high, {"bell@s": 1.5})), (1.9, clang), (2.05, merge(high, {"bell@s": 1.6})),
           (2.2, merge(clang, {"cap@p": (0, 0, 0)})), (3.0, REST)], interp="linear")

channel = R.anim("channel", 1.2, loop="loop")
ding = merge(REST, legs(12, 10), drop(3), arm("r", -154, 0, 36, -20, 36), arm("l", -120, 0, 46, -30),
             doors(0, 54, 0, (8, 0, 0)), {"body": (-6, 0, 6), "head": (-10, 0, 20), "bell@s": 1.6, "keys": (0, 0, 24)})
dong = merge(REST, legs(12, 10), drop(3), arm("r", -154, 0, 20, -20, -36), arm("l", -120, 0, 62, -30),
             doors(0, 16, 0, (2, 0, 0)), {"body": (-6, 0, -6), "head": (-10, 0, -20), "bell@s": 1.6,
                                          "keys": (0, 0, -24)})
seq(channel, shake(0.0, 0.9, 0.15, ding, dong) + [(1.2, ding)], interp="linear")

blast = R.anim("blast", 1.5)
huddle = merge(REST, legs(44, 8), drop(13), arm("r", -50, -34, -4, -96), arm("l", -50, -34, -4, -96),
               doors(8, 0, 0, (0, -12, 0)), {"body": (36, 0, 0), "head": (28, 0, 0)})
flung = merge(REST, legs(-4, 16), arm("r", -30, 0, 128, -6), arm("l", -30, 0, 128, -6),
              doors(-10, 122, -14, (16, 6, -6)), {"body": (-20, 0, 0), "head": (-32, 0, 0), "cap@p": (0, 14, 4),
                                                   "keyhole@s": 2.4})
seq(blast, [(0.0, ding), (0.6, huddle), (0.85, merge(huddle, {"body@p": (0, -15, 0)})), (1.0, flung),
            (1.2, merge(flung, {"body": (-14, 0, 0), "cap@p": (0, 10, 3)})), (1.5, REST)])

stunned = R.anim("stunned", 2.0, loop="loop")
slumped = merge(REST, legs(50, 10), drop(15), arm("r", -6, 0, 18, -8), arm("l", -6, 0, 18, -8),
                doors(-30, 44, -10, (8, -12, 8)), {"body": (28, 0, 10), "head": (20, 0, 26), "cap": (12, 0, 40),
                                                   "cap@p": (-3, -2, 0)})
seq(stunned, [(0.0, slumped), (0.5, merge(slumped, {"body": (32, 0, 2), "head": (24, 14, 8)})),
              (1.0, merge(slumped, {"body": (28, 0, -10), "head": (20, 0, -26)})),
              (1.5, merge(slumped, {"body": (32, 0, 0), "head": (24, -14, 2)})), (2.0, slumped)])

death = R.anim("death", 2.4, loop="hold")
seq(death, [(0.0, REST),
            (0.4, merge(flung, {"cap@p": (0, 8, 0)})),
            (1.0, merge(slumped, {"door_r@p": (10, -6, 4), "door_l@p": (-10, -6, 4), "cap@p": (-10, -8, -4)})),
            (1.6, merge(REST, legs(72, 20), drop(24), arm("r", -130, 0, 40), arm("l", -130, 0, 40),
                        doors(48, 30, -10, (6, 6, -2)), {"body": (78, 0, 0), "head": (10, 30, 14),
                                                         "cap": (60, 0, 80), "cap@p": (-22, -52, -20)})),
            (2.4, merge(REST, legs(84, 24), drop(27), arm("r", -150, 0, 52), arm("l", -150, 0, 52),
                        doors(90, 12, -6, (3, -13, -6)), {"body": (86, 0, 0), "head": (6, 40, 16),
                                                          "cap": (100, 0, 120), "cap@p": (-28, -68, -26),
                                                          "keyhole@s": 0.1}))])
death.cues.append({"at": 2.1, "name": "slam", "x": 0, "y": 0.4, "z": -1.5})

SHOTS = {"spawn": [0, 1.3, 1.95, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.3, 0.6],
         "doorslam": [0.45, 1.05, 1.2, 2.0], "keys": [0.6, 1.2, 1.68, 2.4], "knock": [0.48, 0.6, 1.3],
         "bell": [1.0, 1.2, 1.9], "channel": [0, 0.15], "blast": [0.85, 1.0], "stunned": [0, 0.5],
         "death": [1.0, 1.6, 2.4]}

if __name__ == "__main__":
    done(R, (8, 7, 2), SHOTS, (0, 40, -6), 62, yaw=40, pitch=14)
