#!/usr/bin/env python3
"""Old Bellows: a toad as wide as a forge that breathes through its throat and will swallow anything
that is put in front of it (cc_do_bellows_toad).

Front is -Z, the model's right is +X. About 3 blocks tall and 5 across. Times match BellowsToad.java.
"""

import os
import sys

os.environ["ME_OUT"] = "doom"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_do_kit import (SIDES, bob, finish, hide, hitbox_and_shadow, merge, new_rig,  # noqa: E402
                           seq, side_box, wave, wobble)

R = new_rig("cc_do_bellows_toad")

# ---------------------------------------------------------------- body
R.bone("body", (0, 18, 10), "turn")
R.box("body", (-25, 7, -9), (25, 34, 24), "do_toad")
R.box("body", (-19, 33, -4), (19, 42, 19), "do_toad")
R.box("body", (-21, 9, 23), (21, 30, 31), "do_toad_dark")
R.box("body", (-21, 3, -8), (21, 8, 22), "do_belly")
for x, y, z, r in ((-13, 42, 2, 6), (7, 42, 10, 7), (-2, 42, 16, 4.6), (15, 38, -2, 5), (-19, 36, 14, 5),
                   (19, 33, 16, 5.4), (-8, 30, 30, 6), (10, 24, 31, 4.6)):
    R.cbox("body", (x, y, z), (r, r * 0.8, r), "do_toad_dark", rot=("y", 45))
    R.cbox("body", (x, y + r * 0.42, z), (r * 0.42, 1.2, r * 0.42), "do_acid")
for s, side in SIDES:
    for y, z, w in ((22, 2, 8), (16, 12, 7), (27, 13, 5)):
        side_box(R, "body", s, 24.6, 26.6, y, y + 5, z, z + w, "do_sulfur")

# ---------------------------------------------------------------- head, eyes and jaws
R.bone("head", (0, 23, -8), "body")
R.box("head", (-23, 23, -31), (23, 36, -8), "do_toad")
R.box("head", (-21, 21.6, -35), (21, 29, -30), "do_toad_dark")
R.box("head", (-19, 22, -33), (19, 23.4, -10), "do_maw")
for s, side in SIDES:
    side_box(R, "head", s, 4, 8, 28.6, 32, -36, -34, "do_crust_dark")
    eye = "eye_" + side
    R.bone(eye, (13 * s, 35, -21), "head")
    side_box(R, eye, s, 7, 20, 34, 47, -27, -14, "do_toad_dark")
    side_box(R, eye, s, 8.4, 18.6, 36.4, 45.4, -29, -26.6, "amber")
    side_box(R, eye, s, 12.6, 14.6, 37, 45, -29.8, -28.8, "black")
    side_box(R, eye, s, 6.4, 20.6, 45.4, 48.4, -29, -18, "do_toad")                 # heavy lid
R.bone("jaw", (0, 22, -8), "body")
R.box("jaw", (-22, 12, -32), (22, 21.6, -8), "do_toad_dark")
R.box("jaw", (-23, 17, -35), (23, 22, -30), "do_toad")
R.box("jaw", (-19, 21.4, -31), (19, 22.4, -10), "do_maw")
R.box("jaw", (-9, 22, -15), (9, 22.8, -9), "do_magma")
for x in (-17, -11, 9, 15):
    R.box("jaw", (x, 22, -34), (x + 2.4, 24.6, -31.6), "bone")
R.bone("sac", (0, 13, -18), "jaw")
R.box("sac", (-15, 3, -32), (15, 13, -16), "do_belly")
R.box("sac", (-9, 1.6, -29), (9, 4, -19), "do_belly")

# the tongue lives in the back of the mouth until it is wanted
R.bone("tongue", (0, 22, -12), "body")
R.box("tongue", (-4.4, 20.8, -30), (4.4, 23.4, -12), "do_nose")
R.bone("tip", (0, 22, -30), "body")
R.box("tip", (-6.6, 19, -39), (6.6, 25.6, -29), "do_nose")
R.box("tip", (-4.4, 20, -41), (4.4, 24.6, -39), "do_maw")

# ---------------------------------------------------------------- legs
ARMS, HAUNCHES = [], []
for s, side in SIDES:
    arm, leg = "arm_" + side, "leg_" + side
    R.bone(arm, (22 * s, 18, -10), "turn")
    side_box(R, arm, s, 21, 32, 8, 22, -17, -5, "do_toad", rot=("z", -22.5 * s), origin=(23 * s, 18, -11))
    side_box(R, arm, s, 27, 36, 1, 13, -21, -11, "do_toad")
    side_box(R, arm, s, 25, 40, 0, 3.6, -30, -17, "do_toad_dark")
    for x in (25, 30.4, 35.8):
        side_box(R, arm, s, x, x + 4, 0, 3, -36, -29.6, "do_belly")
    ARMS.append((arm, s))
    R.bone(leg, (23 * s, 17, 19), "turn")
    side_box(R, leg, s, 22, 37, 9, 28, 8, 31, "do_toad_dark")
    side_box(R, leg, s, 36, 39.4, 14, 22, 13, 25, "do_sulfur")
    side_box(R, leg, s, 31, 41, 3, 13, -4, 18, "do_toad")
    side_box(R, leg, s, 30, 45, 0, 3.6, -13, 4, "do_toad_dark")
    for x in (30, 35.4, 40.8):
        side_box(R, leg, s, x, x + 4, 0, 3, -19, -12.6, "do_belly")
    HAUNCHES.append((leg, s))

hitbox_and_shadow(R, 56, 48, 30, 72)

# ---------------------------------------------------------------- animations
REACH = 130.0                                                                       # tip travel, units


def tongue(out, droop=0.0):
    """out: 0 in the mouth, 1 at full length."""
    return {"tongue@s": (1.0, 1.0, 1.0 + out * REACH / 18.0), "tip@p": (0, -droop, -out * REACH), "tip@s": 1.0}


def legs(arm=(0, 0, 0), leg=(0, 0, 0), arm_lift=0.0, leg_lift=0.0):
    pose = {}
    for name, s in ARMS:
        pose[name] = (arm[0], arm[1] * s, arm[2] * s)
        pose[name + "@p"] = (0, arm_lift, 0)
    for name, s in HAUNCHES:
        pose[name] = (leg[0], leg[1] * s, leg[2] * s)
        pose[name + "@p"] = (0, leg_lift, 0)
    return pose


def gape(head, jaw):
    return {"head": (-(head + jaw * 0.6), 0, 0), "jaw": (jaw * 0.3, 0, 0)}


idle = R.anim("idle", 2.4, loop="loop", override=False)
wave(idle, "body", (0.012, 0.025, 0.012), rate=1, base=(1, 1, 1), channel="scale")
wave(idle, "sac", (0.14, 0.24, 0.14), rate=3, base=(1.06, 1.08, 1.06), channel="scale")
wave(idle, "head", (3, 0, 0), rate=1)
wave(idle, "jaw", (2, 0, 0), rate=3, base=(1, 0, 0))
for t, v in ((0.0, 1.0), (1.5, 1.0), (1.6, 0.25), (1.7, 1.0), (2.4, 1.0)):
    idle.key("eye_r", "scale", t, (1, v, 1), "linear")
    idle.key("eye_l", "scale", t, (1, v, 1), "linear")

walk = R.anim("walk", 1.2, loop="loop", override=False)
hop = merge(legs((-26, 0, 0), (40, 0, 0), 2, 3), {"turn@p": (0, 15, 0), "turn": (-9, 0, 0)})
squat = merge(legs((6, 0, 0), (-6, 0, 0)), {"turn@p": (0, 0, 0), "turn": (3, 0, 0), "body@p": (0, -3, 0)})
seq(walk, [(0.0, squat), (0.3, hop), (0.6, merge(legs((14, 0, 0), (10, 0, 0)), {"turn@p": (0, 5, 0), "turn": (6, 0, 0)})),
           (0.8, squat), (1.2, squat)])
wave(walk, "sac", (0.1, 0.2, 0.1), rate=2, base=(1.05, 1.05, 1.05), channel="scale")

spawn = R.anim("spawn", 2.4)
buried = merge({"turn@p": (0, -52, 0)}, gape(0, 0))
seq(spawn, [
    (0.0, buried),
    (0.8, {"turn@p": (0, -18, 0), "body@s": (1.05, 0.9, 1.05)}),
    (1.1, {"turn@p": (0, 3, 0), "body@s": (0.95, 1.12, 0.95), "sac@s": 1.0}),
    (1.35, merge(gape(8, 4), {"body@s": (1.04, 0.95, 1.04), "sac@s": 2.0})),
    (1.65, merge(gape(34, 26), {"sac@s": (1.3, 1.2, 1.2), "turn": (-7, 0, 0)})),
    (2.05, merge(gape(30, 24), {"sac@s": (1.2, 1.15, 1.15), "turn": (-6, 0, 0)})),
    (2.4, {"sac@s": 1.0}),
])
spawn.cues.append({"at": 1.65, "name": "roar", "x": 0, "y": 1.6, "z": 2.2})

# the tongue goes out like a whip and comes back
lick = R.anim("tongue", 2.6)
open_wide = merge(gape(26, 20), legs((8, 0, 6), (0, 0, 0)))
seq(lick, [
    (0.0, merge(legs(), {"tongue@s": 0.0, "tip@s": 0.0, "tip@p": (0, 0, 0)})),
    (0.55, merge(open_wide, tongue(0.0), {"body@p": (0, 0, 5), "sac@s": 1.5, "turn": (-5, 0, 0)})),
    (0.95, merge(open_wide, tongue(0.02), {"body@p": (0, 0, 7), "sac@s": 1.7, "turn": (-7, 0, 0)})),
    (1.2, merge(open_wide, tongue(1.0), {"body@p": (0, 0, -6), "turn": (4, 0, 0)})),
    (1.38, merge(open_wide, tongue(1.0), {"body@p": (0, 0, -6), "turn": (4, 0, 0)})),
    (1.75, merge(open_wide, tongue(0.02), {"body@p": (0, 0, 2)})),
    (1.9, merge(gape(4, 0), legs(), tongue(0.0), {"sac@s": 1.2})),
    (2.6, merge(legs(), tongue(0.0), {"sac@s": 1.0})),
], "linear")
lick.cues.append({"at": 1.0, "name": "whoosh", "x": 0, "y": 1.4, "z": 4.0})

# gathers itself and lands on whatever is there
flop = R.anim("flop", 3.0)
crouch = merge(legs((14, 0, 0), (12, 0, 6)), {"body@s": (1.1, 0.8, 1.1), "sac@s": 1.6})
seq(flop, [
    (0.0, legs()),
    (0.6, crouch),
    (0.9, merge(crouch, {"body@s": (1.12, 0.76, 1.12), "turn": (-6, 0, 0)})),
    (1.3, merge(legs((-40, 0, 10), (52, 0, 8), 3, 4), gape(12, 14), {"turn@p": (0, 44, 0), "turn": (-14, 0, 0),
                                                                     "body@s": (0.94, 1.12, 0.94)})),
    (1.5, merge(legs((-20, 0, 22), (20, 0, 20), 3, 4), {"turn@p": (0, 30, 0), "turn": (4, 0, 0)})),
    (1.7, merge(legs((6, 0, 24), (-4, 0, 22), 0, 2), {"turn@p": (0, -1, 0), "body@s": (1.2, 0.68, 1.2),
                                                       "sac@s": 1.8})),
    (2.0, merge(legs((2, 0, 10), (0, 0, 10)), {"body@s": (0.96, 1.08, 0.96)})),
    (2.3, merge(legs(), {"body@s": (1.03, 0.97, 1.03)})),
    (3.0, legs()),
])
flop.cues.append({"at": 1.7, "name": "clang", "x": 0, "y": 0, "z": 0})

# fills up like a forge bellows and lets it all out, high
belch = R.anim("belch", 3.2)
full = {"body@s": (1.14, 1.18, 1.1), "sac@s": (1.9, 1.35, 1.6)}
roar = merge(gape(38, 30), {"turn": (-9, 0, 0), "turn@p": (0, 3, 0)})
seq(belch, [
    (0.0, {}),
    (0.5, merge(full, {"body@s": (1.08, 1.1, 1.05), "sac@s": (1.5, 1.25, 1.3), "turn": (1, 0, 0)})),
    (1.1, merge(full, gape(2, 2), {"turn": (2, 0, 0), "turn@p": (0, 2, 0)})),
    (1.3, merge(roar, {"body@s": (1.0, 1.0, 1.0), "sac@s": (1.5, 1.4, 1.3)})),
    (1.6, merge(roar, {"body@s": (0.96, 0.93, 0.98), "sac@s": 1.2, "head": (-41, 0, 0)})),
    (1.95, merge(roar, {"body@s": (0.95, 0.92, 0.98), "sac@s": 1.35, "head": (-36, 0, 0)})),
    (2.4, merge(roar, {"body@s": (0.94, 0.91, 0.98), "sac@s": 1.0})),
    (3.2, {"sac@s": 1.0}),
])
belch.cues.append({"at": 1.3, "name": "roar", "x": 0, "y": 1.8, "z": 2.5})

# mouth open, waiting to be fed
channel = R.anim("channel", 2.0, loop="loop")
waiting = merge(gape(34, 14), legs((6, 0, 6), (0, 0, 4)), {"turn": (-4, 0, 0)})
seq(channel, [
    (0.0, merge(waiting, {"sac@s": 1.0, "body@s": 1.0})),
    (0.5, merge(waiting, {"sac@s": (1.35, 1.4, 1.2), "body@s": (1.03, 1.04, 1.02), "head": (-37, 0, 0)})),
    (1.0, merge(waiting, {"sac@s": 1.0, "body@s": 1.0})),
    (1.5, merge(waiting, {"sac@s": (1.35, 1.4, 1.2), "body@s": (1.03, 1.04, 1.02), "head": (-37, 0, 0)})),
    (2.0, merge(waiting, {"sac@s": 1.0, "body@s": 1.0})),
])

swallow = R.anim("swallow", 1.0)
seq(swallow, [
    (0.0, merge(gape(34, 14), {"turn": (-4, 0, 0)})),
    (0.18, merge(gape(-4, -2), {"body@s": (1.04, 0.94, 1.04), "sac@s": 1.2})),
    (0.4, merge(gape(10, -4), {"sac@s": (1.9, 1.7, 1.6), "eye_r@s": (1, 0.2, 1), "eye_l@s": (1, 0.2, 1),
                               "turn": (-10, 0, 0)})),
    (0.65, merge(gape(0, 0), {"body@s": (1.14, 1.1, 1.12), "sac@s": 1.0, "eye_r@s": (1, 0.2, 1),
                              "eye_l@s": (1, 0.2, 1)})),
    (1.0, {"sac@s": 1.0, "body@s": 1.0, "eye_r@s": 1.0, "eye_l@s": 1.0}),
])

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, {}),
    (0.65, merge(full, gape(6, 2), {"turn": (-8, 0, 0)})),
    (0.86, merge(full, {"body@s": (1.22, 1.3, 1.16), "sac@s": (2.2, 1.5, 1.8), "turn": (-10, 0, 0)})),
    (1.0, merge(gape(46, 34), legs((6, 0, 20), (0, 0, 16), 0, 1), {"body@s": (1.2, 0.72, 1.14), "sac@s": 1.0,
                                                                   "turn": (6, 0, 0)})),
    (1.5, {"sac@s": 1.0, "body@s": 1.0}),
])
blast.cues.append({"at": 1.0, "name": "clang", "x": 0, "y": 1.0, "z": 2.0})

stunned = R.anim("stunned", 2.0, loop="loop")


def lolling(k, breathe):
    return merge(gape(10, 14), tongue(0.14, 12), legs((4, 0, 26), (0, 0, 20), 0, 2),
                 {"body@p": (0, 0, 0), "body": (-4, 0, 4 * k), "head": (-18, 7 * k, 6 * k), "sac@s": breathe,
                  "eye_r@s": (1, 0.35, 1), "eye_l@s": (1, 0.6, 1), "tongue": (26, 0, 0)})


seq(stunned, [(0.0, lolling(1, 1.0)), (0.5, lolling(0, 1.4)), (1.0, lolling(-1, 1.0)), (1.5, lolling(0, 1.4)),
              (2.0, lolling(1, 1.0))])

death = R.anim("death", 2.6, loop="hold")
spent = merge(gape(6, 18), tongue(0.2, 13), legs((0, 0, 44), (0, 0, 34), 4, 6),
              {"body@s": (1.2, 0.52, 1.14), "body@p": (0, 6, 0), "sac@s": (1.2, 0.5, 1.1), "tongue": (24, 0, 0),
               "eye_r@s": (1, 0.14, 1), "eye_l@s": (1, 0.14, 1)})
seq(death, [
    (0.0, {}),
    (0.45, merge(full, gape(30, 24), {"turn": (-12, 0, 0), "turn@p": (0, 6, 0)})),
    (0.95, merge(full, {"body@s": (1.26, 1.34, 1.2), "sac@s": (2.3, 1.45, 1.9), "turn": (-4, 0, 0), "turn@p": (0, 4, 0)})),
    (1.35, merge(gape(34, 28), {"body@s": (1.0, 0.86, 1.0), "sac@s": 1.0})),
    (2.0, spent),
    (2.2, merge(spent, {"body@s": (1.23, 0.48, 1.16)})),
    (2.6, spent),
])
death.cues.append({"at": 2.0, "name": "clang", "x": 0, "y": 0.3, "z": 0})

hide(R, "tongue", "tip")

SHOTS = {"spawn": [0.8, 1.1, 1.35, 1.65, 2.4], "idle": [0, 0.8, 1.6], "walk": [0, 0.3, 0.6],
         "tongue": [0.55, 0.95, 1.2, 1.75], "flop": [0.6, 1.3, 1.5, 1.7, 2.0], "belch": [0.5, 1.1, 1.6, 2.4],
         "channel": [0, 0.5], "swallow": [0.18, 0.4, 0.65], "blast": [0.65, 1.0], "stunned": [0, 1.0],
         "death": [0.45, 0.95, 1.35, 2.6]}

if __name__ == "__main__":
    finish(R, (7, 6, 2), SHOTS, (0, 26, -10), 56, yaw=40, pitch=20)
