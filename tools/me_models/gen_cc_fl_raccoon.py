#!/usr/bin/env python3
"""Biscuit the Bandit: a raccoon with a loot sack and a dustbin lid (cc_fl_raccoon).

Front is -Z. About 3.8 blocks tall. Times match BanditRaccoon.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
os.environ["ME_OUT"] = "fluffy/me_attacks"

from me_jail_kit import SIDES, TAU, finish, gait, hitbox_and_shadow, new_rig, seq, side_box, wave, bob  # noqa: E402
from gen_cc_fl_kit import blob, circle_stars, dizzy, eye, pulse, spin  # noqa: E402

R = new_rig("cc_fl_raccoon")

# ---------------------------------------------------------------- body
R.bone("body", (0, 12, 1), "turn")
blob(R, "body", (0, 23, 1), (12, 13, 10), "coon")
blob(R, "body", (0, 30, 0), (10.5, 8, 9), "coon")
blob(R, "body", (0, 21, -6), (8, 10, 5), "coon_white")
# a burglar's belt
R.box("body", (-9.6, 15.4, -12.2), (9.6, 18.2, -9), "burlap_dark")
R.box("body", (-12.6, 15.4, -7), (12.6, 18.2, 6), "burlap_dark")
R.box("body", (-2.6, 14.8, -12.9), (2.6, 18.8, -12), "brass")

# ---------------------------------------------------------------- head
R.bone("head", (0, 36, -1), "body")
blob(R, "head", (0, 46, -2), (13.5, 10.5, 10), "coon")
for s, side in SIDES:
    # the bandit mask and the white brows over it
    side_box(R, "head", s, 1.4, 12.6, 43.6, 50.4, -13.2, -10.8, "coon_black")
    side_box(R, "head", s, 8, 14.2, 42, 46.4, -12.6, -9.8, "coon_black", rot=("z", -22.5 * s))
    side_box(R, "head", s, 2.2, 11, 50.2, 52.6, -13.0, -10.6, "coon_white", rot=("z", 22.5 * s))
    side_box(R, "head", s, 7, 15.4, 38.6, 41.4, -9.6, -6.8, "coon_white", rot=("z", -22.5 * s))
R.box("head", (-1.3, 46, -13.5), (1.3, 55.4, -11), "coon_dark")
blob(R, "head", (0, 40, -10.5), (6.4, 4.6, 4.6), "coon_white")
R.box("head", (-2.6, 41.6, -17.2), (2.6, 44.4, -14.4), "coon_black")
R.box("head", (-1.4, 43.6, -17.5), (0, 44.4, -17.2), "lamp_white")
R.bone("jaw", (0, 38, -9), "head")
R.box("jaw", (-3, 35.4, -13.6), (3, 38, -8), "coon_white")
R.box("jaw", (-2.2, 37.6, -13.2), (2.2, 38.4, -9), "mouth")
R.box("jaw", (1, 37.8, -13.6), (2.2, 39.6, -12.6), "tooth")
R.bone("eyes", (0, 47, -13), "head")
for s, side in SIDES:
    eye(R, "eyes", 5.8 * s, 47, -14.4, w=5, h=5.4, iris="lamp_amber")
    ear = "ear_" + side
    R.bone(ear, (9.5 * s, 54, -1), "head", rotation=(0, 0, -22.5 * s))
    side_box(R, ear, s, 6, 13, 53, 59, -3, 2, "coon_dark")
    side_box(R, ear, s, 7.6, 11.4, 59, 63, -2.4, 1.4, "coon_dark")
    side_box(R, ear, s, 7.6, 11.4, 54, 59.5, -3.6, -2.8, "coon_white")
    side_box(R, "head", s, 13, 17, 42, 45, -5, -2, "coon", rot=("z", -22.5 * s))

# ---------------------------------------------------------------- arms
for s, side in SIDES:
    arm, paw = "arm_" + side, "paw_" + side
    R.bone(arm, (11 * s, 31, -2), "body")
    side_box(R, arm, s, 10, 14.6, 23, 33, -4.5, 1, "coon")
    R.bone(paw, (12.5 * s, 24, -2), arm)
    side_box(R, paw, s, 10.4, 14.2, 19, 25, -4, 0.6, "coon_dark")
    side_box(R, paw, s, 9.8, 14.8, 16, 19.6, -5.4, 1.4, "coon_black")
    for k in range(3):
        side_box(R, paw, s, 10 + k * 1.7, 11.2 + k * 1.7, 14.2, 16.4, -5.6, -3.8, "coon_black")

# ---------------------------------------------------------------- the lid he swipes
R.bone("lid", (-16, 18, -6), "paw_l")


def disc(bone, x, y, z, r, mat, depth=2.0, inset=0.0):
    R.box(bone, (x - r, y - r * 0.45, z + inset), (x + r, y + r * 0.45, z + depth + inset), mat)
    R.box(bone, (x - r * 0.45, y - r, z + 0.05 + inset), (x + r * 0.45, y + r, z + depth + 0.05 + inset), mat)
    R.box(bone, (x - r * 0.78, y - r * 0.78, z + 0.1 + inset), (x + r * 0.78, y + r * 0.78, z + depth + 0.1 + inset),
          mat)


disc("lid", -16, 18, -8, 12, "pebble_dark")
disc("lid", -16, 18, -9, 9.4, "pebble", 1.4)
disc("lid", -16, 18, -10, 5, "pebble_dark", 1.2)
R.box("lid", (-19, 17, -12), (-13, 19, -10), "brass")

# ---------------------------------------------------------------- the sack of loot
R.bone("sack", (14, 40, 8), "body")
blob(R, "sack", (15, 31, 14), (9.5, 11, 8.5), "burlap")
R.box("sack", (12, 40, 9), (19, 44, 15), "burlap")
R.box("sack", (11.4, 41.4, 8.6), (19.6, 43, 15.4), "burlap_dark")
R.box("sack", (12.6, 43.6, 8), (18, 47, 14), "burlap", rot=("z", -22.5))
R.cbox("sack", (20, 45, 12), (4.6, 4.6, 2), "pink", rot=("z", 45))
R.box("sack", (19.4, 39, 11.6), (20.6, 44, 12.4), "white_felt")
R.cbox("sack", (11, 46, 11), (4.4, 4.4, 2), "cookie", rot=("z", 45))
R.cbox("sack", (15.5, 47.5, 12.5), (3, 6, 2), "mint", rot=("z", -22.5))
R.box("sack", (18.6, 24, 19.8), (22.6, 30, 22.8), "burlap_dark", rot=("z", 22.5))

# ---------------------------------------------------------------- tail
parent, z, y = "body", 8, 15
R.bone("tail", (0, 15, 9), "body")
R.bone("tail2", (0, 19, 18), "tail")
R.bone("tail3", (0, 27, 24), "tail2")
for i, (bone, centre, r) in enumerate((
        ("tail", (0, 16, 12), 4.6), ("tail", (0, 18.5, 17), 5.6), ("tail2", (0, 22.5, 21), 6.2),
        ("tail2", (0, 27, 24), 6.4), ("tail3", (0, 32, 25.5), 6), ("tail3", (0, 37, 25.5), 5),
        ("tail3", (0, 41.5, 24), 3.4))):
    blob(R, bone, centre, (r, r * 0.82, r), "coon_black" if i % 2 else "coon")

# ---------------------------------------------------------------- legs
for s, side in SIDES:
    leg = "leg_" + side
    R.bone(leg, (7 * s, 14, 1), "turn")
    side_box(R, leg, s, 3.6, 11.6, 7, 17, -3, 6, "coon")
    side_box(R, leg, s, 4.6, 10.4, 2, 8, -2, 4, "coon_dark")
    side_box(R, leg, s, 3.4, 11.8, 0, 3, -10, 4, "coon_black")
    for k in range(3):
        side_box(R, leg, s, 3.8 + k * 2.8, 5.8 + k * 2.8, 0, 2, -12.4, -10, "coon_black")

dizzy(R, 70, radius=15)
hitbox_and_shadow(R, 30, 58, 47, 38)

# ---------------------------------------------------------------- animations
HOLD = {"arm_r": (-194, 0, -24), "paw_r": (-30, 0, 0), "arm_l": (-8, 0, -12), "paw_l": (-6, 0, 0)}

idle = R.anim("idle", 3.0, loop="loop", override=False)
pulse(idle, "body", (0.015, 0.025, 0.015), rate=2)
seq(idle, [(0.0, {"head": (4, 0, 0), "eyes@s": 1}), (0.5, {"head": (6, 32, 6)}), (1.1, {"head": (6, 32, 6)}),
           (1.6, {"head": (2, -32, -6)}), (2.3, {"head": (2, -32, -6), "eyes@s": 1}),
           (2.4, {"eyes@s": (1, 0.1, 1)}), (2.52, {"eyes@s": 1}), (3.0, {"head": (4, 0, 0), "eyes@s": 1})])
wave(idle, "tail", (0, 16, 0), rate=1)
wave(idle, "tail2", (6, 20, 0), rate=1, phase=0.15)
wave(idle, "tail3", (8, 24, 0), rate=1, phase=0.3)
wave(idle, "ear_r", (0, 0, 7), rate=3)
wave(idle, "ear_l", (0, 0, -7), rate=3, phase=0.4)
for bone, value in HOLD.items():
    wave(idle, bone, (4, 0, 0), rate=2, base=value)

walk = R.anim("walk", 1.0, loop="loop", override=False)
gait(walk, [("leg_r", None, 0.0), ("leg_l", None, 0.5)], swing=38)
wave(walk, "body", (3, 5, 5), rate=1, base=(14, 0, 0))
bob(walk, "body", 2.2, rate=2)
wave(walk, "head", (5, -5, -4), rate=2, base=(-12, 0, 0))
wave(walk, "tail", (0, 22, 0), rate=1, phase=0.2)
wave(walk, "tail2", (0, 24, 0), rate=1, phase=0.35)
for bone, value in HOLD.items():
    wave(walk, bone, (7, 0, 0), rate=2, base=value)

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, dict(HOLD, **{"turn@p": (0, -56, 0)})),
    (0.35, dict(HOLD, **{"turn@p": (0, -30, 0), "head": (0, 0, 0), "ear_r": (0, 0, 14), "ear_l": (0, 0, -14)})),
    (0.7, dict(HOLD, **{"turn@p": (0, -30, 0), "head": (0, 45, 8)})),
    (1.05, dict(HOLD, **{"turn@p": (0, -30, 0), "head": (0, -45, -8)})),
    (1.3, dict(HOLD, **{"turn@p": (0, -36, 0), "body@s": (1.1, 0.86, 1.1)})),
    (1.65, dict(HOLD, **{"turn@p": (0, 18, 0), "leg_r": (-34, 0, 12), "leg_l": (-34, 0, -12),
                         "tail": (-30, 0, 0), "body@s": (0.94, 1.1, 0.94)})),
    (1.95, dict(HOLD, **{"turn@p": (0, 0, 0), "body@s": (1.14, 0.84, 1.14), "head": (10, 0, 0)})),
    (2.4, dict(HOLD)),
])

# the lid leaves his paw at 1.0 and is back at 2.4
lid = R.anim("lid", 2.8)
seq(lid, [
    (0.0, dict(HOLD)),
    (0.45, dict(HOLD, **{"turn": (0, -44, 0), "arm_l": (20, 0, -70), "body": (-6, 0, 0), "head": (0, 36, 0)})),
    (0.8, dict(HOLD, **{"turn": (0, -64, 0), "arm_l": (34, 0, -88), "body": (-10, 0, 8), "head": (0, 54, 0),
                        "leg_r": (-14, 0, 0)})),
    (1.0, dict(HOLD, **{"turn": (0, 8, 0), "arm_l": (-96, 0, -30), "body": (14, 0, -6), "head": (-6, -6, 0),
                        "jaw": (30, 0, 0)})),
    (1.25, dict(HOLD, **{"turn": (0, 40, 0), "arm_l": (-84, 30, 24), "body": (10, 0, -8), "head": (0, -34, 0),
                         "jaw": (20, 0, 0)})),
    (1.8, dict(HOLD, **{"turn": (0, 0, 0), "arm_l": (-60, 0, -40)})),
    (2.4, dict(HOLD, **{"arm_l": (-100, 0, -26), "head": (-8, 0, 0)})),
    (2.8, dict(HOLD)),
])
lid.keys("lid", "scale", [(0.0, (1, 1, 1)), (1.0, (1, 1, 1)), (1.05, (0, 0, 0)), (2.3, (0, 0, 0)),
                          (2.4, (1, 1, 1))], "linear")
lid.cues.append({"at": 1.0, "name": "throw", "x": 0, "y": 1.2, "z": -1})

# the sack goes over his head and comes down at 1.2
sack = R.anim("sack", 2.6)
seq(sack, [
    (0.0, dict(HOLD)),
    (0.55, {"arm_r": (-168, 0, 6), "arm_l": (-168, 0, -6), "sack@p": (10, 26, -6), "sack": (-30, 0, 0),
            "body": (-12, 0, 0), "head": (-14, 0, 0)}),
    (0.95, {"arm_r": (-196, 0, 6), "arm_l": (-196, 0, -6), "sack@p": (14, 30, 6), "sack": (-60, 0, 0),
            "body": (-22, 0, 0), "head": (-16, 0, 0), "turn@p": (0, 5, 0), "jaw": (26, 0, 0)}),
    (1.2, {"arm_r": (-62, 0, -18), "arm_l": (-62, 0, 18), "sack@p": (15, -24, -44), "sack@s": (1.25, 0.82, 1.25),
           "body": (34, 0, 0), "head": (-22, 0, 0), "jaw": (36, 0, 0), "tail": (30, 0, 0)}),
    (1.55, {"arm_r": (-58, 0, -18), "arm_l": (-58, 0, 18), "sack@p": (15, -24, -44), "body": (30, 0, 0),
            "head": (-18, 0, 0)}),
    (2.1, {"arm_r": (-130, 0, 4), "arm_l": (-70, 0, 0), "sack@p": (6, 8, -18), "body": (4, 0, 0)}),
    (2.6, dict(HOLD)),
])
sack.cues.append({"at": 1.2, "name": "thud", "x": 0, "y": 0.2, "z": -2.4})

# he cups an ear: hold still from 1.2 to 2.6
listen = R.anim("listen", 3.2)
cup = dict(HOLD, **{"arm_l": (-166, 0, 6), "paw_l": (-20, 0, 40), "body": (8, 0, -10), "head": (6, 0, -20),
                    "ear_l": (0, 0, 26), "eyes@s": (1, 0.12, 1)})
cup.update({"ear_l@s": 1.6, "lid@s": 0.01})
seq(listen, [
    (0.0, dict(HOLD, **{"ear_l@s": 1, "lid@s": 1})),
    (0.6, cup),
    (1.2, dict(cup, **{"head": (6, 30, -20), "body": (8, 8, -10)})),
    (1.9, dict(cup, **{"head": (6, -30, -20), "body": (8, -8, -10)})),
    (2.6, dict(cup, **{"head": (6, 16, -20), "eyes@s": 1.3})),
    (3.2, dict(HOLD, **{"ear_l@s": 1, "lid@s": 1})),
])

# a spin, a puff and he is gone
vanish = R.anim("vanish", 1.4, loop="hold")
seq(vanish, [
    (0.0, dict(HOLD, **{"turn@s": 1})),
    (0.3, dict(HOLD, **{"body@s": (1.14, 0.82, 1.14), "head": (14, 0, 0)})),
    (0.6, dict(HOLD, **{"turn@p": (0, 20, 0), "body@s": (0.9, 1.14, 0.9)})),
    (1.0, dict(HOLD, **{"turn@p": (0, 30, 0), "turn@s": 0.5})),
    (1.2, dict(HOLD, **{"turn@p": (0, 30, 0), "turn@s": 0})),
    (1.4, dict(HOLD, **{"turn@s": 0})),
])
vanish.keys("turn", "rotation", [(0.0, (0, 0, 0)), (0.3, (0, -40, 0)), (0.6, (0, 200, 0)), (0.9, (0, 560, 0)),
                                 (1.2, (0, 1080, 0))], "linear")

channel = R.anim("channel", 1.2, loop="loop")
show = []
for k in range(9):
    a = TAU * k / 8
    rub = 14 * math.sin(a * 2)
    show.append((1.2 * k / 8, {"arm_r": (-64 + rub, 0, -30), "arm_l": (-64 - rub, 0, 30), "body": (12, 0, 3 * math.sin(a)),
                               "head": (4 + 6 * math.sin(a * 2), 10 * math.sin(a), 0), "jaw": (20 + 14 * math.sin(a * 2), 0, 0),
                               "tail": (0, 18 * math.sin(a), 0), "eyes@s": (1, 0.5, 1)}))
seq(channel, show)

blast = R.anim("blast", 1.6)
seq(blast, [
    (0.0, dict(HOLD)),
    (0.55, {"arm_r": (-130, 0, -30), "arm_l": (-20, 0, -30), "sack@p": (6, 8, 4), "body@s": (1.12, 0.84, 1.12),
            "head": (16, 0, 0), "turn": (0, -60, 0)}),
    (1.0, {"arm_r": (-150, 0, -70), "arm_l": (-150, 0, 70), "sack@p": (12, 24, -4), "sack": (0, 0, -40),
           "body@s": (0.94, 1.12, 0.94), "head": (-24, 0, 0), "jaw": (44, 0, 0), "turn@p": (0, 8, 0),
           "turn": (0, 360, 0)}),
    (1.6, dict(HOLD, **{"turn": (0, 360, 0)})),
])

stunned = R.anim("stunned", 1.6, loop="loop")
slump = {"turn@p": (0, -8, 0), "leg_r": (-80, 20, 0), "leg_l": (-80, -20, 0), "leg_r@p": (0, -6, 0),
         "leg_l@p": (0, -6, 0), "arm_r": (-10, 0, 30), "arm_l": (-10, 0, -30), "sack@p": (2, -16, 2),
         "jaw": (26, 0, 0), "eyes@s": (1, 0.28, 1), "tail": (-20, 30, 0), "tail2": (0, 30, 0),
         "ear_r": (0, 0, -20), "ear_l": (0, 0, 20)}
seq(stunned, [
    (0.0, dict(slump, **{"head": (10, 0, 17), "body": (6, 0, 7)})),
    (0.4, dict(slump, **{"head": (18, 16, 0), "body": (10, 0, 0)})),
    (0.8, dict(slump, **{"head": (10, 0, -17), "body": (6, 0, -7)})),
    (1.2, dict(slump, **{"head": (2, -16, 0), "body": (2, 0, 0)})),
    (1.6, dict(slump, **{"head": (10, 0, 17), "body": (6, 0, 7)})),
])
circle_stars(stunned)

# he curls up on his loot and dozes off
death = R.anim("death", 2.4, loop="hold")
curled = {"turn@p": (0, -10, 0), "turn": (0, 0, 0), "body": (30, 0, -14), "head": (30, -26, -22),
          "leg_r": (-84, 18, 0), "leg_l": (-84, -18, 0), "leg_r@p": (0, -6, 0), "leg_l@p": (0, -6, 0),
          "arm_r": (-70, 0, -30), "arm_l": (-70, 0, 30), "sack@p": (-12, -18, -30), "tail": (-24, 64, 0),
          "tail2": (-16, 66, 0), "tail3": (0, 54, 0), "eyes@s": (1, 0.07, 1), "lid@s": 1}
seq(death, [
    (0.0, dict(HOLD)),
    (0.4, dict(HOLD, **{"head": (-24, 0, 0), "jaw": (40, 0, 0), "turn@p": (0, 9, 0), "body": (-12, 0, 0),
                        "arm_l": (-130, 0, 50)})),
    (1.0, dict(HOLD, **{"body": (10, 0, 12), "head": (14, 0, 16), "eyes@s": (1, 0.4, 1)})),
    (1.7, curled),
    (2.05, dict(curled, **{"body@s": (1.05, 1.07, 1.05)})),
    (2.4, curled),
])

R.hide_unused(("dizzy",))

SHOTS = {"spawn": [0.35, 1.05, 1.65, 2.4], "idle": [0, 0.75, 1.6, 2.25], "walk": [0, 0.25, 0.5, 0.75],
         "lid": [0.45, 0.8, 1.0, 1.25], "sack": [0.55, 0.95, 1.2, 2.1], "listen": [0.6, 1.2, 1.9, 2.6],
         "vanish": [0.3, 0.6, 0.9, 1.1], "channel": [0, 0.3, 0.6, 0.9], "blast": [0.55, 1.0],
         "stunned": [0, 0.4, 0.8], "death": [0.4, 1.0, 1.7, 2.4]}

if __name__ == "__main__":
    finish(R, (5, 5, 2), SHOTS, (0, 31, 0), 42, yaw=32, pitch=14)
