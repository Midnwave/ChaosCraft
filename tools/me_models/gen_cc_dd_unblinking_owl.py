#!/usr/bin/env python3
"""The Owl That Never Blinks: a house-high owl with two round unlidded eyes, a third one in its brow
that it does keep shut, long layered wings and hooked talons (cc_dd_unblinking_owl).

Front is -Z. About five blocks tall. Times match UnblinkingOwl.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_dd_kit import (SIDES, bob, done, gait, hitbox_and_shadow, merge, new_rig, octa, seq,  # noqa: E402
                           shake, side_box, wave)

R = new_rig("cc_dd_unblinking_owl")

# ---------------------------------------------------------------- legs and talons
for s, side in SIDES:
    leg, foot = "leg_" + side, "foot_" + side
    R.bone(leg, (8 * s, 20, 0), "turn")
    side_box(R, leg, s, 3.4, 13, 12, 24, -5, 6, "dd_owl")
    side_box(R, leg, s, 5.4, 11, 4, 13, -2.6, 3, "dd_brass")
    R.bone(foot, (8 * s, 4, 0), leg)
    side_box(R, foot, s, 4.6, 11.6, 1, 6, -5, 5, "dd_brass")
    for x0, z0 in ((2.6, -13), (7, -15), (11.4, -12)):
        side_box(R, foot, s, x0, x0 + 2.6, 0, 3.4, z0, -3, "dd_brass")
        side_box(R, foot, s, x0 + 0.4, x0 + 2.2, 0, 5, z0 - 2.6, z0 + 0.4, "black")
    side_box(R, foot, s, 6.6, 9.4, 0, 3, 4, 11, "dd_brass")

# ---------------------------------------------------------------- the barrel of a body
R.bone("body", (0, 22, 0), "turn")
octa(R, "body", (0, 36, 0), 15, 14, "dd_owl")
octa(R, "body", (0, 20, 0.6), 11, 4, "dd_owl")
octa(R, "body", (0, 51, 0), 12.4, 4, "dd_owl")
R.box("body", (-10, 22, -16.6), (10, 46, -13), "dd_owl_pale")
R.box("body", (-7, 45, -16), (7, 51, -12.4), "dd_owl_pale")
for row, y in enumerate((26, 32, 38, 44)):
    for x in ((-7, -1, 5) if row % 2 else (-9, -3, 3, 7)):
        R.box("body", (x, y - 2.4, -17.4), (x + 2.4, y, -16.4), "dd_owl_dark", rot=("z", 45))
R.bone("tail", (0, 24, 12), "body")
for k, (x, mat) in enumerate(((-11, "dd_owl_dark"), (-4, "dd_owl"), (3, "dd_owl_dark"))):
    R.box("tail", (x, 6, 13 + k % 2), (x + 8, 28, 17 + k % 2), mat, rot=("x", -22.5))
R.box("tail", (-9, 24, 10), (9, 34, 16), "dd_owl")

# ---------------------------------------------------------------- the head
R.bone("head", (0, 53, 0), "body")
octa(R, "head", (0, 65, -1), 15, 12, "dd_owl")
R.box("head", (-12, 75, -10), (12, 79.4, 9), "dd_owl_dark")
R.box("head", (-14.4, 53, -15), (14.4, 75, -12), "dd_owl_dark")                # rim of the face
for s, side in SIDES:
    side_box(R, "head", s, 1, 13, 55, 73, -17, -14, "dd_owl_pale")             # facial disc
    R.bone("eye_" + side, (7 * s, 64, -17), "head")
    octa(R, "eye_" + side, (7 * s, 64, -17.4), 5.6, 1.0, "dd_gold", axis="z")
    octa(R, "eye_" + side, (7 * s, 64, -18.6), 2.6, 0.6, "black", axis="z")
    R.cbox("eye_" + side, (7 * s - 1.6, 66, -19.3), (1.4, 1.4, 0.4), "white")
    side_box(R, "head", s, 1.6, 13.4, 70.4, 73.2, -19, -16, "dd_owl_dark", rot=("z", 22.5 * s))
    R.bone("tuft_" + side, (10 * s, 76, -6), "head")
    side_box(R, "tuft_" + side, s, 9, 14, 75, 86, -8, -4, "dd_owl_dark", rot=("z", -22.5 * s))
    side_box(R, "tuft_" + side, s, 12.6, 16, 83, 92, -7.4, -4.6, "dd_owl_pale", rot=("z", -22.5 * s))
R.box("head", (-2.6, 57, -19.6), (2.6, 62, -16.6), "dd_brass")
R.box("head", (-1.8, 53.4, -19.2), (1.8, 58, -16.8), "dd_brass", rot=("x", 22.5))
R.bone("beak", (0, 56, -16), "head")
R.box("beak", (-1.8, 52.6, -18.4), (1.8, 55.4, -14.4), "dd_ivory")

# the third eye, and the two lids that keep it shut
R.bone("third", (0, 74, -15), "head")
R.box("third", (-6, 70, -16.8), (6, 78, -14), "dd_owl_dark")
octa(R, "third", (0, 74, -17), 3.8, 0.7, "dd_red", axis="z")
R.box("third", (-0.9, 70.8, -18.3), (0.9, 77.2, -17.6), "black")
R.bone("lid_top", (0, 78, -18), "head")
R.box("lid_top", (-5, 73.8, -19.4), (5, 78.2, -18.4), "dd_owl")
R.box("lid_top", (-5.4, 73.4, -19.8), (5.4, 74.6, -19), "dd_owl_dark")
R.bone("lid_low", (0, 70, -18), "head")
R.box("lid_low", (-5, 69.8, -19.2), (5, 74.2, -18.2), "dd_owl")

# ---------------------------------------------------------------- wings in three joints, folded at rest
for s, side in SIDES:
    a, b, c = "wing_" + side, "wing2_" + side, "wing3_" + side
    R.bone(a, (15 * s, 48, 1), "body")
    side_box(R, a, s, 14, 21, 31, 51, -8, 10, "dd_owl_dark")
    side_box(R, a, s, 16, 22, 40, 50, -9.6, -6, "dd_owl_pale")
    R.bone(b, (18 * s, 32, 2), a)
    side_box(R, b, s, 15.4, 20.6, 17, 33, -7, 13, "dd_owl")
    for k, z in enumerate((-7, 0, 7)):
        side_box(R, b, s, 16 + k * 0.3, 20 + k * 0.3, 11 - k * 2, 20, z, z + 6, "dd_owl_dark")
    R.bone(c, (18 * s, 17, 3), b)
    side_box(R, c, s, 16.2, 19.8, 6, 18, -4, 14, "dd_owl")
    for k, z in enumerate((-4, 1, 6, 11)):
        side_box(R, c, s, 16.6 + k * 0.2, 19.4 + k * 0.2, -1 + (3 - k), 8, z, z + 4, "dd_owl_dark")
        side_box(R, c, s, 17 + k * 0.2, 19 + k * 0.2, -3 + (3 - k), 0 + (3 - k), z + 1, z + 3, "dd_owl_pale")

hitbox_and_shadow(R, 40, 76, 62, 44)

OPEN = {"lid_top@p": (0, 3.6, 1.2), "lid_low@p": (0, -3.6, 1.2), "lid_top@s": (1, 0.3, 1), "lid_low@s": (1, 0.3, 1),
        "third@s": 1.25}


def wings(lift=0.0, fwd=0.0, elbow=0.0, tip=0.0, twist=0.0):
    """Both wings: raised out to the sides, swung forward, and bent at the two joints."""
    out = {}
    for s, side in SIDES:
        out["wing_" + side] = (twist, -fwd * s, lift * s)
        out["wing2_" + side] = (0, 0, elbow * s)
        out["wing3_" + side] = (0, 0, tip * s)
    return out


def legs(rx=0.0, foot=0.0, spread=0.0):
    return {"leg_r": (rx, 0, spread), "leg_l": (rx, 0, -spread), "foot_r": (foot, 0, 0), "foot_l": (foot, 0, 0)}


def drop(amount):
    return {"body@p": (0, -amount, 0), "leg_r@p": (0, -amount * 0.5, 0), "leg_l@p": (0, -amount * 0.5, 0)}


REST = merge(wings(), legs(), {"body": (0, 0, 0), "head": (0, 0, 0)})
SPREAD = wings(100, 0, 14, 10)

# ---------------------------------------------------------------- animations
idle = R.anim("idle", 4.0, loop="loop", override=False)
wave(idle, "body", (1.6, 0, 0), rate=2)
bob(idle, "body", 0.7, rate=2)
seq(idle, [(0.0, {"head": (0, 0, 0)}), (0.9, {"head": (0, 0, 0)}), (1.3, {"head": (0, 40, 14)}),
           (2.2, {"head": (0, 40, 14)}), (2.6, {"head": (0, -38, -12)}), (3.5, {"head": (0, -38, -12)}),
           (4.0, {"head": (0, 0, 0)})])
for s, side in SIDES:
    wave(idle, "wing_" + side, (0, 0, 3 * s), rate=2, base=(0, 0, 3 * s))
    wave(idle, "tuft_" + side, (0, 0, 8 * s), rate=3, phase=0.2 if s > 0 else 0.5)
wave(idle, "beak", (8, 0, 0), rate=4, base=(8, 0, 0))

walk = R.anim("walk", 1.0, loop="loop", override=False)
gait(walk, [("leg_r", "foot_r", 0.0), ("leg_l", "foot_l", 0.5)], swing=30, knee=24)
bob(walk, "body", 2.0, rate=2)
wave(walk, "body", (3, 0, 9), rate=1, base=(6, 0, 0))
wave(walk, "head", (0, 0, -8), rate=1)
for s, side in SIDES:
    wave(walk, "wing_" + side, (6, 0, 8 * s), rate=2, base=(0, 0, 14 * s))
    wave(walk, "wing2_" + side, (0, 0, 8 * s), rate=2, phase=-0.15)
wave(walk, "tail", (10, 0, 0), rate=2)

spawn = R.anim("spawn", 2.4)
wrapped = merge(REST, wings(14, 62, -6, -6), drop(9), {"head": (30, 0, 0), "body": (10, 0, 0), "eye_r@s": 0.1,
                                                        "eye_l@s": 0.1})
seq(spawn, [(0.0, wrapped), (0.7, wrapped),
            (0.95, merge(wrapped, {"eye_r@s": 1.35, "eye_l@s": 1.35})),
            (1.3, merge(wrapped, {"eye_r@s": 1.0, "eye_l@s": 1.0})),
            (1.65, merge(REST, OPEN, SPREAD, legs(0, 0, 8), {"body": (-10, 0, 0), "head": (-22, 0, 0),
                                                             "beak": (40, 0, 0)})),
            (2.0, merge(REST, wings(84, 0, 20, 14), {"head": (-8, 0, 0), "beak": (26, 0, 0)})),
            (2.4, REST)])

# 1.20 to 1.60 it flies the length of its strip, 2.00 to 2.80 it flaps back overhead
swoop = R.anim("swoop", 3.0)
coil = merge(REST, wings(128, -18, 20, 24), drop(12), legs(-24, 24), {"body": (26, 0, 0), "head": (-26, 0, 0)})
dive = merge(REST, wings(94, -52, 6, -8, 28), legs(70, 30), {"body": (72, 0, 0), "body@p": (0, -4, 0),
                                                              "head": (-66, 0, 0), "beak": (34, 0, 0),
                                                              "tail": (-46, 0, 0)})
up = merge(REST, wings(146, -10, 12, 16), legs(-14, 20), {"body": (16, 0, 0), "head": (-10, 0, 0)})
down = merge(REST, wings(34, 24, -14, -20), legs(-30, 24), {"body": (-4, 0, 0), "head": (8, 0, 0)})
seq(swoop, [(0.0, REST), (0.55, merge(coil, wings(108, -10, 10, 10))), (1.05, coil), (1.22, dive), (1.6, dive),
            (1.85, merge(coil, {"body": (6, 0, 0)})), (2.1, down), (2.3, up), (2.5, down), (2.68, up),
            (2.82, merge(down, legs(0, 0))), (3.0, REST)], interp="linear")

# 1.20, 1.70 and 2.20 the wings beat forward
gale = R.anim("gale", 3.0)
back = merge(REST, wings(112, -44, 20, 18), legs(0, 0, 12), {"body": (-16, 0, 0), "head": (-8, 0, 0)})
beat = merge(REST, wings(76, 66, -12, -20), legs(-6, 6, 12), drop(4), {"body": (20, 0, 0), "head": (-14, 0, 0),
                                                                        "beak": (38, 0, 0)})
frames = [(0.0, REST), (0.5, merge(back, wings(70, -20, 10, 10))), (1.02, back), (1.2, beat), (1.36, beat),
          (1.55, back), (1.7, beat), (1.86, beat), (2.05, back), (2.2, beat), (2.45, beat), (3.0, REST)]
seq(gale, frames, interp="linear")

# 1.40 to 2.60 the third eye is open
glare = R.anim("glare", 3.2)
tall = merge(REST, wings(46, 8, -16, -10), legs(0, 0, 6), {"body": (-6, 0, 0), "body@p": (0, 3, 0),
                                                            "head": (6, 0, 0)})
stare = merge(tall, OPEN, wings(62, 14, -20, -14), {"head": (10, 0, 0), "third@s": 1.7, "tuft_r": (0, 0, 24),
                                                     "tuft_l": (0, 0, -24), "eye_r@s": 1.15, "eye_l@s": 1.15})
seq(glare, [(0.0, REST), (0.6, tall), (1.05, merge(tall, {"lid_top@p": (0, 1.4, 0.4), "lid_low@p": (0, -1.4, 0.4)})),
            (1.4, stare), (1.8, merge(stare, {"third@s": 1.9, "head": (10, 6, 0)})),
            (2.2, merge(stare, {"head": (10, -6, 0)})), (2.6, stare), (2.85, tall), (3.2, REST)])

# 0.90 it leaps, 1.40 it lands talons first, 1.80 its wings strike the floor
talons = R.anim("talons", 3.0)
crouch = merge(REST, wings(40, 0, -10, -10), drop(14), legs(-20, 30), {"body": (18, 0, 0), "head": (-16, 0, 0)})
leap = merge(REST, wings(140, -8, 16, 18), legs(-72, -18, 16), {"body": (-24, 0, 0), "head": (26, 0, 0),
                                                                 "tail": (26, 0, 0)})
land = merge(REST, wings(108, 26, -6, -12), drop(12), legs(-30, 26, 14), {"body": (14, 0, 0), "head": (-10, 0, 0),
                                                                           "beak": (36, 0, 0)})
slap = merge(REST, wings(58, 40, 6, 12), drop(15), legs(-24, 24, 14), {"body": (32, 0, 0), "head": (-30, 0, 0),
                                                                        "beak": (20, 0, 0)})
seq(talons, [(0.0, REST), (0.55, crouch), (0.85, merge(crouch, {"body@p": (0, -16, 0)})), (1.1, leap),
             (1.28, merge(leap, wings(150, 0, 20, 20))), (1.4, land), (1.6, merge(land, wings(128, 10, 4, 0))),
             (1.8, slap), (2.3, merge(slap, {"body": (26, 0, 0)})), (3.0, REST)], interp="linear")

channel = R.anim("channel", 1.2, loop="loop")
high = merge(REST, OPEN, wings(138, 0, 14, 18), legs(0, 0, 10), {"body": (-8, 0, 0), "head": (-6, 0, 10),
                                                                  "beak": (34, 0, 0), "third@s": 1.6})
low = merge(REST, OPEN, wings(92, 6, -6, -12), legs(0, 0, 10), {"body": (-2, 0, 0), "head": (-2, 0, -10),
                                                                 "beak": (14, 0, 0), "third@s": 1.3})
seq(channel, [(0.0, high), (0.3, low), (0.6, high), (0.9, low), (1.2, high)])

blast = R.anim("blast", 1.5)
hold = merge(REST, wings(14, 62, -6, -6), drop(11), {"head": (24, 0, 0), "body": (14, 0, 0)})
clap = merge(REST, OPEN, wings(112, 20, 8, 8), legs(-8, 0, 14), {"body": (-16, 0, 0), "head": (-18, 0, 0),
                                                                  "beak": (48, 0, 0), "third@s": 2.6,
                                                                  "eye_r@s": 1.4, "eye_l@s": 1.4})
seq(blast, [(0.0, high), (0.55, hold), (0.85, merge(hold, {"body@p": (0, -13, 0)})), (1.0, clap),
            (1.2, merge(clap, wings(88, 30, -8, -10))), (1.5, REST)])

stunned = R.anim("stunned", 2.0, loop="loop")
daze = merge(REST, wings(34, 0, -26, -30), drop(12), legs(0, 0, 18), {"body": (14, 0, 0), "head": (18, 0, 30),
                                                                       "beak": (30, 0, 0), "eye_r@s": 1.25,
                                                                       "eye_l@s": 0.55, "tuft_r": (0, 0, 40),
                                                                       "tuft_l": (0, 0, -40)})
seq(stunned, [(0.0, daze), (0.5, merge(daze, {"head": (26, 26, 0), "eye_r@s": 0.55, "eye_l@s": 1.25})),
              (1.0, merge(daze, {"head": (18, 0, -30), "body": (14, 0, 6)})),
              (1.5, merge(daze, {"head": (10, -26, 0), "body": (14, 0, -6), "eye_r@s": 0.55, "eye_l@s": 1.25})),
              (2.0, daze)])

death = R.anim("death", 2.4, loop="hold")
seq(death, [(0.0, REST),
            (0.35, merge(clap, wings(150, 0, 10, 16))),
            (1.0, merge(daze, wings(80, 0, 0, 0), {"body": (-28, 0, 10), "head": (-30, 40, 0)})),
            (1.7, merge(REST, wings(94, -20, 6, 6), legs(-70, -20, 24),
                        {"body": (-78, 0, 0), "body@p": (0, -8, 8), "head": (16, 34, 20), "beak": (40, 0, 0),
                         "eye_r@s": 0.5, "eye_l@s": 0.5})),
            (2.4, merge(REST, wings(90, -26, 0, 0), legs(-84, -26, 30),
                        {"body": (-86, 0, 0), "body@p": (0, -10, 10), "head": (10, 44, 26), "beak": (26, 0, 0),
                         "eye_r@s": 0.06, "eye_l@s": 0.06}))])
death.cues.append({"at": 1.7, "name": "thud", "x": 0, "y": 0.5, "z": 1.0})

SHOTS = {"spawn": [0, 0.95, 1.65, 2.4], "idle": [0, 1.3, 2.6], "walk": [0, 0.25, 0.5],
         "swoop": [1.05, 1.4, 2.1, 2.3], "gale": [1.02, 1.2, 1.55], "glare": [0.6, 1.4, 2.2],
         "talons": [0.85, 1.1, 1.4, 1.8], "channel": [0, 0.3], "blast": [0.85, 1.0], "stunned": [0, 0.5],
         "death": [1.0, 1.7, 2.4]}

if __name__ == "__main__":
    done(R, (9, 8, 3), SHOTS, (0, 44, 0), 62, yaw=36, pitch=12)
