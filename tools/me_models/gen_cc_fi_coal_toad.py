#!/usr/bin/env python3
"""Cinderthroat: a squat frost toad that swallowed every fire it found (cc_fi_coal_toad).

Front is -Z, the model's right is +X. About 2.6 blocks tall and 4 wide over its knees.
Times match CinderToad.java.
"""

import os
import sys

os.environ["ME_OUT"] = "freezingice/me_attacks"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fi_kit import (SIDES, hitbox_and_shadow, icicle, new_rig, octa, run, seq, side_box, spike,  # noqa: E402
                           wave)

R = new_rig("cc_fi_coal_toad")

# ---------------------------------------------------------------- the humped body
R.bone("body", (0, 14, 6), "turn")
octa(R, "body", (0, 13, 8), 19, 6, "fi_skin")
octa(R, "body", (0, 21, 10), 15.6, 4, "fi_skin")
octa(R, "body", (0, 26.4, 11), 10.6, 2.6, "fi_skin_dark")
R.box("body", (-13, 4.6, -8), (13, 10, 20), "fi_belly")
for x, y, z, w in ((-11, 27, 4, 6), (8, 28.6, 8, 5), (-4, 29.4, 16, 6), (12, 25, 18, 5), (-15, 23, 15, 5),
                   (3, 29.6, 2, 4.4), (-8, 28, 21, 4.6), (16.4, 17, 4, 4.4), (-17.4, 16, 8, 4.4)):
    R.box("body", (x - w / 2, y - w / 3, z - w / 2), (x + w / 2, y + w / 3, z + w / 2), "fi_shell")
for x, y, z, h in ((0, 28.4, 9, 11), (0, 28.6, 17, 9), (-7, 27.4, 12, 8), (7, 27.4, 13, 8), (0, 24, 24, 7),
                   (-12, 22.6, 7, 6), (12, 22.6, 8, 6)):
    spike(R, "body", x, y - 1, z, h, 3.6, rot=("x", 22.5))

# ---------------------------------------------------------------- head, eyes, jaw, throat and tongue
R.bone("head", (0, 17, -4), "body")
R.box("head", (-15, 16.6, -22), (15, 23, -4), "fi_skin")
R.box("head", (-12, 22.6, -19), (12, 27, -5), "fi_skin")
R.box("head", (-13, 16.4, -24.4), (13, 20.6, -21.6), "fi_skin_dark")
R.box("head", (-12, 15.8, -20), (12, 17, -6), "fi_throat")
for x in (-4.4, 2.4):
    R.box("head", (x, 20.4, -24.8), (x + 2, 21.8, -24), "black")
for s, side in SIDES:
    eye, lid = "eye_" + side, "lid_" + side
    R.bone(eye, (9 * s, 26, -13), "head")
    side_box(R, eye, s, 5, 13.6, 25, 33, -17, -9, "fi_skin_dark")
    side_box(R, eye, s, 6, 12.6, 26, 32, -18.2, -16.6, "fi_warm")
    side_box(R, eye, s, 8.4, 10.2, 26.6, 31.4, -18.8, -18, "black")
    R.bone(lid, (9.3 * s, 32.4, -17.4), eye)
    side_box(R, lid, s, 4.6, 14, 32, 34, -19, -9, "fi_shell")

R.bone("jaw", (0, 15, -5), "body")
R.box("jaw", (-14.4, 9.4, -22.4), (14.4, 14.6, -4), "fi_belly")
R.box("jaw", (-14.8, 13.6, -23), (14.8, 16.2, -20.4), "fi_skin_dark")
for s, side in SIDES:
    side_box(R, "jaw", s, 12.4, 14.8, 13.6, 16.2, -22, -6, "fi_skin_dark")
R.bone("ember", (0, 15, -11), "jaw")
R.box("ember", (-7, 14.4, -18), (7, 16.4, -7), "ember")
R.box("ember", (-3.6, 14.8, -15), (3.6, 19.4, -9), "flame")
R.box("ember", (-6, 15.4, -13), (-3, 18, -10), "flame")
R.bone("throat", (0, 9.4, -13), "jaw")
octa(R, "throat", (0, 8.8, -14), 8.4, 2.6, "fi_belly")
octa(R, "throat", (0, 8.8, -14), 5.6, 4, "fi_belly")

# The tongue lies hidden in the mouth and shoots out level, so it hangs from the body, not the jaw
R.bone("tongue", (0, 15.4, -10), "body")
R.box("tongue", (-4, 14.6, -19), (4, 16.2, -10), "crimson")
R.bone("tongue_tip", (0, 15.4, -19), "body")
R.box("tongue_tip", (-5.6, 13.6, -21.4), (5.6, 17.4, -17), "fi_warm")

# ---------------------------------------------------------------- legs
for s, side in SIDES:
    arm, hand = "arm_" + side, "hand_" + side
    R.bone(arm, (13 * s, 14, -5), "turn", rotation=(0, 0, 10 * s))
    side_box(R, arm, s, 11.6, 18.4, 5, 15, -9, -1.6, "fi_skin")
    R.bone(hand, (15 * s, 6, -5), arm, rotation=(0, 0, -10 * s))
    side_box(R, hand, s, 12.4, 18, 1.6, 7, -9.4, -2.6, "fi_skin_dark")
    side_box(R, hand, s, 10.6, 20, 0, 2.6, -16, -3, "fi_skin")
    for dx in (10.6, 14.2, 17.6):
        side_box(R, hand, s, dx, dx + 2.4, 0, 2, -20, -16, "fi_horn")

    thigh, shank, foot = "thigh_" + side, "shank_" + side, "foot_" + side
    R.bone(thigh, (13 * s, 11, 16), "turn", rotation=(0, -12 * s, 0))
    side_box(R, thigh, s, 12, 24, 6, 18, 2, 20, "fi_skin")
    side_box(R, thigh, s, 17, 25, 14, 20.4, -2, 8, "fi_skin_dark")
    R.bone(shank, (19 * s, 12, 2), thigh)
    side_box(R, shank, s, 18, 24.6, 3, 12, 0, 16, "fi_skin_dark")
    R.bone(foot, (21 * s, 4, 14), shank)
    side_box(R, foot, s, 17, 27, 0, 3.4, -2, 17, "fi_skin")
    for dx in (17, 20.8, 24.6):
        side_box(R, foot, s, dx, dx + 2.4, 0, 2.2, -8, -2, "fi_horn")

for x, length in ((-13, 5), (-7, 4), (8, 4), (13, 6)):
    icicle(R, "head", x, 17, -20.6, length, 2.2)

hitbox_and_shadow(R, 44, 44, 32, 52)


# ---------------------------------------------------------------- animations
def mouth(open_, ember=1.0, up=0.0):
    """open_ drops the jaw, up throws the head back."""
    return {"jaw": (open_, 0, 0), "head": (-up, 0, 0), "ember@s": min(ember * 0.6, 1.5)}


def haunch(spring):
    """0 sat folded, 1 legs shot out behind."""
    pose = {}
    for s, side in SIDES:
        pose["thigh_" + side] = (-30 * spring, 0, 0)
        pose["shank_" + side] = (56 * spring, 0, 0)
        pose["foot_" + side] = (20 * spring, 0, 0)
        pose["arm_" + side] = (-40 * spring, 0, 0)
    return pose


def lids(shut):
    return {"lid_r@p": (0, -4.6 * shut, 0), "lid_l@p": (0, -4.6 * shut, 0)}


def tongue(length, turn=0.0):
    """length in model units beyond rest."""
    return {"tongue@s": (1, 1, 1 + length / 9.0), "tongue_tip@p": (0, 0, -length)}


idle = R.anim("idle", 3.2, loop="loop", override=False)
wave(idle, "body", (0.012, 0.035, 0.012), rate=2, base=(1, 1, 1), channel="scale")
wave(idle, "throat", (0.1, 0.35, 0.1), rate=4, base=(1.1, 1.35, 1.1), channel="scale")
wave(idle, "head", (2, 4, 0), rate=1)
wave(idle, "jaw", (2.4, 0, 0), rate=2, base=(3, 0, 0))
wave(idle, "ember", (0.2, 0.3, 0), rate=5, base=(0.9, 0.9, 1), channel="scale")
wave(idle, "eye_r", (0, 8, 0), rate=1, phase=0.2)
wave(idle, "eye_l", (0, 8, 0), rate=1, phase=0.4)

walk = R.anim("walk", 0.8, loop="loop", override=False)
seq(walk, [
    (0.0, dict(haunch(0), **{"body@p": (0, -1.6, 0), "body": (4, 0, 0)})),
    (0.2, dict(haunch(0.7), **{"body@p": (0, 4, 0), "body": (-9, 0, 0), "jaw": (6, 0, 0)})),
    (0.45, dict(haunch(0.3), **{"body@p": (0, 5, 0), "body": (6, 0, 0)})),
    (0.65, dict(haunch(0), **{"body@p": (0, -2.2, 0), "body@s": (1.07, 0.9, 1.07)})),
    (0.8, dict(haunch(0), **{"body@p": (0, -1.6, 0), "body": (4, 0, 0)})),
])

spawn = R.anim("spawn", 2.4)
asleep = dict(lids(1), **{"body@p": (0, -9, 0), "body@s": (1.1, 0.7, 1.1), "ember@s": 0.2, "throat@s": 0.6})
seq(spawn, [
    (0.0, asleep),
    (0.6, dict(asleep, **{"body@s": (1.12, 0.74, 1.12)})),
    (0.9, dict(asleep, **lids(0), **{"body": (0, 0, 4)})),
    (1.15, dict(lids(0.3), **{"body@p": (0, -6, 0), "body@s": (1.1, 0.8, 1.1), "body": (0, 0, -4)})),
    (1.5, dict(haunch(0.5), **mouth(52, 2.4, 30), **{"body@p": (0, 6, 0), "body": (-16, 0, 0),
                                                     "throat@s": (1.8, 2.2, 1.6)})),
    (2.0, dict(haunch(0.3), **mouth(44, 2.0, 24), **{"body@p": (0, 3, 0), "body": (-10, 0, 0),
                                                     "throat@s": (1.2, 1.35, 1.15)})),
    (2.4, {}),
])
spawn.cues.append({"at": 1.5, "name": "roar", "x": 0, "y": 1.6, "z": 1.4})

# Its tongue straight out, then again a little to its own right
lash = R.anim("tongue", 2.8)
seq(lash, [
    (0.0, tongue(0)),
    (0.6, dict(mouth(6, 0.6, -4), **tongue(0), **{"body@p": (0, -2, 4), "body": (5, 0, 0),
                                                  "throat@s": (1.7, 2.0, 1.5), "lid_r@p": (0, -2, 0),
                                                  "lid_l@p": (0, -2, 0)})),
    (0.96, dict(mouth(12, 0.8, -4), **tongue(0), **{"body@p": (0, -3, 5), "body": (7, 0, 0),
                                                    "throat@s": (1.8, 2.2, 1.6)})),
    (1.1, dict(mouth(46, 1.6, 20), **tongue(122), **{"body@p": (0, 0, -5), "body": (0, 0, 0)})),
    (1.3, dict(mouth(44, 1.6, 18), **tongue(126), **{"body@p": (0, 0, -5), "body": (0, 0, 0)})),
    (1.5, dict(mouth(30, 1.2, 10), **tongue(8), **{"body@p": (0, -1, 2), "throat@s": (1.3, 1.4, 1.2)})),
    (1.75, dict(mouth(12, 0.8, -4), **tongue(0), **{"body": (3, 23, 0), "body@p": (0, -3, 4),
                                                    "throat@s": (1.7, 2.0, 1.5)})),
    (1.9, dict(mouth(46, 1.6, 20), **tongue(122), **{"body": (0, 23, 0), "body@p": (0, 0, -4)})),
    (2.1, dict(mouth(44, 1.6, 18), **tongue(126), **{"body": (0, 23, 0), "body@p": (0, 0, -4)})),
    (2.3, dict(mouth(24, 1.0, 8), **tongue(6), **{"body": (0, 14, 0)})),
    (2.8, tongue(0)),
], interp="linear")
lash.cues.append({"at": 1.1, "name": "snap", "x": 0, "y": 1.0, "z": 4.0})
lash.cues.append({"at": 1.9, "name": "snap", "x": 1.6, "y": 1.0, "z": 3.6})

# Gathers itself, springs (the script lifts it) and lands like a boulder
leap = R.anim("leap", 3.0)
seq(leap, [
    (0.0, {}),
    (0.6, dict(haunch(-0.1), **{"body@p": (0, -5, 3), "body": (-10, 0, 0), "body@s": (1.08, 0.86, 1.08),
                                "throat@s": (1.2, 1.35, 1.15)})),
    (0.98, dict(haunch(-0.15), **{"body@p": (0, -6, 4), "body": (-12, 0, 0), "body@s": (1.1, 0.82, 1.1)})),
    (1.14, dict(haunch(1.1), **mouth(10), **{"body@p": (0, 6, -2), "body": (-22, 0, 0), "body@s": (0.92, 1.1, 1.1)})),
    (1.32, dict(haunch(0.9), **mouth(24, 1.5), **{"body@p": (0, 6, 0), "body": (6, 0, 0)})),
    (1.5, dict(haunch(0), **mouth(40, 2.2, 6), **{"body@p": (0, -6, 0), "body": (8, 0, 0),
                                                  "body@s": (1.22, 0.66, 1.18), "throat@s": (1.9, 0.8, 1.5)})),
    (1.75, dict(haunch(0), **mouth(16), **{"body@p": (0, -1, 0), "body@s": (0.94, 1.1, 0.96)})),
    (2.05, {"body@p": (0, -2, 0), "body@s": (1.04, 0.95, 1.04)}),
    (3.0, {}),
])
leap.cues.append({"at": 1.5, "name": "thud", "x": 0, "y": 0, "z": 0})

# Three great croaks, each a ring across the ice
croak = R.anim("croak", 3.8)
frames = [(0.0, {})]
for i, at in enumerate((1.1, 2.1, 3.1)):
    big = 1.7 + i * 0.18
    frames.append((at - 0.45 if i else 0.6, dict(mouth(4, 0.7, 10), **{"throat@s": (big, big * 1.25, big * 0.8),
                                                                      "body@p": (0, 1, 1), "body": (-7, 0, 0)})))
    frames.append((at - 0.1, dict(mouth(4, 0.7, 14), **{"throat@s": (big + 0.2, big * 1.35, big * 0.85),
                                                        "body@p": (0, 2, 1), "body": (-9, 0, 0)})))
    frames.append((at + 0.04, dict(mouth(50, 2.2, 24), **{"throat@s": (0.9, 0.7, 0.9), "body@p": (0, -4, -1),
                                                          "body": (3, 0, 0), "body@s": (1.1, 0.88, 1.1)})))
frames.append((3.8, {}))
seq(croak, frames, interp="linear")
for at in (1.1, 2.1, 3.1):
    croak.cues.append({"at": at, "name": "roar", "x": 0, "y": 1.2, "z": 1.0})

# Hawks up a coal
spit = R.anim("spit", 1.0)
seq(spit, [
    (0.0, {}),
    (0.28, dict(mouth(8, 1.4, -8), **{"body@p": (0, -2, 3), "throat@s": (2.0, 2.4, 1.7)})),
    (0.45, dict(mouth(56, 2.8, 30), **{"body@p": (0, 2, -5), "body": (-8, 0, 0), "throat@s": (0.9, 0.8, 0.9)})),
    (0.7, dict(mouth(30, 1.6, 14), **{"body@p": (0, 0, -1)})),
    (1.0, {}),
])

# Mouth wide, sucking every bit of warmth out of the air
channel = R.anim("channel", 1.2, loop="loop")
gape = dict(mouth(34, 1.8, 16), **{"body": (-8, 0, 0), "throat@s": (1.6, 1.8, 1.4)})
seq(channel, [
    (0.0, gape),
    (0.3, dict(gape, **mouth(40, 2.3, 18), **{"body@s": (1.05, 1.04, 1.05)})),
    (0.6, gape),
    (0.9, dict(gape, **mouth(40, 2.3, 18), **{"body@s": (1.05, 1.04, 1.05)})),
    (1.2, gape),
])

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, gape),
    (0.65, dict(mouth(6, 0.5, 8), **{"body@s": (1.2, 1.2, 1.2), "body@p": (0, 3, 0),
                                     "throat@s": (2.6, 3.0, 2.0)})),
    (1.0, dict(mouth(66, 3.2, 40), **haunch(0.4), **{"body@s": (0.9, 0.86, 0.9), "body@p": (0, -2, -3),
                                                     "body": (-14, 0, 0), "throat@s": (0.7, 0.6, 0.8)})),
    (1.5, {}),
])
blast.cues.append({"at": 1.0, "name": "roar", "x": 0, "y": 1.6, "z": 1.0})

stunned = R.anim("stunned", 1.6, loop="loop")
flop = dict(lids(0.75), **mouth(30, 0.5), **tongue(26), **{"body@p": (0, -5, 0), "body@s": (1.12, 0.8, 1.08),
                                                           "body": (0, 0, 7), "arm_r": (-10, 0, 38),
                                                           "arm_l": (-10, 0, -38)})
seq(stunned, [
    (0.0, flop),
    (0.4, dict(flop, **{"body": (0, 6, 2), "eye_r": (0, 0, 24), "eye_l": (0, 0, -8)})),
    (0.8, dict(flop, **{"body": (0, 0, -7)})),
    (1.2, dict(flop, **{"body": (0, -6, 2), "eye_r": (0, 0, -8), "eye_l": (0, 0, 24)})),
    (1.6, flop),
])

death = R.anim("death", 2.2, loop="hold")
gone = dict(lids(1), **mouth(38, 0.0), **tongue(34), **{"body@p": (0, -8, 0), "body@s": (1.25, 0.6, 1.2),
                                                        "body": (0, 0, 10), "arm_r": (-20, 0, 56),
                                                        "arm_l": (-20, 0, -56), "thigh_r": (0, 0, 14),
                                                        "thigh_l": (0, 0, -14), "throat@s": 0.6})
seq(death, [
    (0.0, {}),
    (0.45, dict(mouth(62, 3.0, 36), **haunch(0.5), **{"body@p": (0, 7, 0), "body": (-20, 0, 0)})),
    (0.9, dict(mouth(20, 1.4), **{"body@p": (0, -3, 0), "body@s": (1.12, 0.84, 1.1), "body": (4, 0, -8)})),
    (1.5, gone),
    (2.2, gone),
])
death.cues.append({"at": 1.4, "name": "thud", "x": 0, "y": 0, "z": 0})

SHOTS = {"spawn": [0, 0.9, 1.5, 2.0], "idle": [0, 1.0], "walk": [0, 0.2, 0.45, 0.65], "tongue": [0.96, 1.1, 1.75, 1.9],
         "leap": [0.98, 1.14, 1.32, 1.5], "croak": [1.0, 1.14, 2.0, 3.14], "spit": [0.28, 0.45],
         "channel": [0, 0.3], "blast": [0.65, 1.0], "stunned": [0, 0.4], "death": [0.45, 0.9, 2.2]}

if __name__ == "__main__":
    run(R, (10, 5, 1.5), SHOTS, (0, 18, -14), 52, yaw=42, pitch=20)
