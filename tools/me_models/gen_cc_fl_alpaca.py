#!/usr/bin/env python3
"""Duchess Fluffernoodle: a very grand alpaca with a long neck and a woven blanket (cc_fl_alpaca).

Front is -Z. About 5.5 blocks tall. Times match NoodleAlpaca.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
os.environ["ME_OUT"] = "fluffy/me_attacks"

from me_jail_kit import SIDES, TAU, finish, gait, hitbox_and_shadow, new_rig, seq, side_box, wave, bob  # noqa: E402
from gen_cc_fl_kit import blob, circle_stars, dizzy, eye, puff, pulse  # noqa: E402

R = new_rig("cc_fl_alpaca")

# ---------------------------------------------------------------- body
R.bone("body", (0, 30, 6), "turn")
blob(R, "body", (0, 33, 5), (12.5, 11.5, 17), "wool")
for x, y, z, r in ((-8, 41, -4, 5.4), (7, 42, 2, 5.8), (-6, 43, 12, 5.6), (8, 39, 15, 5.2), (0, 31, -11, 6),
                   (0, 34, 21, 5)):
    puff(R, "body", (x, y, z), r)
# a woven blanket with stripes and tassels
R.box("body", (-13.4, 30, -3), (13.4, 44.8, 13), "red_felt")
R.box("body", (-13.7, 41, -3.3), (13.7, 45.1, 13.3), "red_felt")
for z, mat in ((-1.5, "yellow"), (2.5, "teal_felt"), (6.5, "yellow"), (10, "purple_felt")):
    R.box("body", (-13.9, 29.8, z), (13.9, 45.4, z + 1.8), mat)
for s, side in SIDES:
    for z in (-1, 4.4, 9.8):
        side_box(R, "body", s, 13.4, 14.4, 25, 30.4, z, z + 1.4, "white_felt")
        side_box(R, "body", s, 12.9, 15, 22.6, 25.4, z - 0.4, z + 1.8, "pink" if z != 4.4 else "sky")
R.bone("tail", (0, 37, 21), "body")
puff(R, "tail", (0, 40, 25), 4.6)

# ---------------------------------------------------------------- neck and head
R.bone("neck", (0, 38, -7), "body")
R.box("neck", (-5.6, 36, -13), (5.6, 54, -3), "wool")
puff(R, "neck", (0, 41, -11), 5.4)
R.bone("neck2", (0, 53, -8), "neck")
R.box("neck2", (-4.6, 52, -12.6), (4.6, 68, -3.6), "wool")
R.box("neck2", (-5, 57, -13), (5, 59.4, -3.2), "lamp_white")
for x in (-4, -1.3, 1.3, 4):
    R.cbox("neck2", (x, 56.4, -13.2), (1.8, 1.8, 1.4), "lamp_white", rot=("z", 45))
R.cbox("neck2", (0, 54.6, -13.6), (3.2, 3.2, 1.4), "lamp_pink", rot=("z", 45))
R.bone("head", (0, 67, -9), "neck2")
blob(R, "head", (0, 71, -10), (7, 7, 7), "fawn")
blob(R, "head", (0, 68.4, -17), (4.4, 3.8, 5), "wool_shade")
R.box("head", (-2.4, 69.6, -22.4), (2.4, 71.8, -21), "nose")
R.box("head", (-0.5, 67.4, -22.2), (0.5, 69.8, -21.6), "nose")
R.bone("jaw", (0, 67, -13), "head")
R.box("jaw", (-2.8, 63.8, -20.6), (2.8, 66.6, -13), "wool_shade")
R.box("jaw", (-2, 66.2, -20.2), (2, 67, -14), "mouth")
R.box("jaw", (-1.6, 66.4, -20.8), (1.6, 68, -19.8), "tooth")
R.bone("eyes", (0, 73, -16), "head")
for s, side in SIDES:
    eye(R, "eyes", 4.2 * s, 73, -18.2, w=4, h=4.4, lid="fawn")
    side_box(R, "head", s, 5.6, 7.4, 68.4, 70.4, -17.6, -16.2, "pink")
    ear = "ear_" + side
    R.bone(ear, (5 * s, 76, -8), "head", rotation=(0, 0, -16 * s))
    side_box(R, ear, s, 3, 7.4, 75, 83, -9.4, -6.4, "fawn")
    side_box(R, ear, s, 2.2, 5.6, 82, 87.4, -9.2, -6.6, "fawn")
    side_box(R, ear, s, 3.8, 6.4, 76.4, 82, -9.9, -9.3, "pink")
puff(R, "head", (0, 79, -10), 4.4)
R.box("head", (-3.4, 82, -12.6), (3.4, 83.4, -8), "pk_gold")
for x, h in ((-2.6, 2.4), (0, 3.8), (2.6, 2.4)):
    R.box("head", (x - 0.6, 83.2, -11), (x + 0.6, 83.4 + h, -9.6), "pk_gold")
    R.cbox("head", (x, 83.8 + h, -10.3), (1.7, 1.7, 1.5), "lamp_aqua" if x == 0 else "lamp_pink", rot=("z", 45))

# ---------------------------------------------------------------- legs
LEGS = (("leg_fr", 1, -6), ("leg_fl", -1, -6), ("leg_br", 1, 16), ("leg_bl", -1, 16))
for name, s, z in LEGS:
    R.bone(name, (7.4 * s, 26, z), "turn")
    puff(R, name, (7.4 * s, 23, z), 4.6)
    side_box(R, name, s, 4.8, 10, 2.4, 24, z - 2.6, z + 2.6, "fawn")
    side_box(R, name, s, 4.6, 10.2, 0, 3, z - 4, z + 2.8, "nose")

dizzy(R, 96, radius=12, forward=-10)
hitbox_and_shadow(R, 30, 82, 72, 44)

# ---------------------------------------------------------------- animations
idle = R.anim("idle", 3.0, loop="loop", override=False)
pulse(idle, "body", (0.018, 0.022, 0.012))
wave(idle, "neck", (4, 0, 3), rate=1)
wave(idle, "neck2", (-5, 0, 3), rate=1, phase=0.15)
wave(idle, "head", (3, 14, 5), rate=1, phase=0.35)
wave(idle, "jaw", (6, 0, 0), rate=4, base=(6, 0, 0))
wave(idle, "ear_r", (0, 0, 10), rate=2)
wave(idle, "ear_l", (0, 0, -10), rate=2, phase=0.25)
wave(idle, "tail", (0, 24, 0), rate=3)
seq(idle, [(0.0, {"eyes@s": 1}), (1.7, {"eyes@s": 1}), (1.8, {"eyes@s": (1, 0.1, 1)}), (1.92, {"eyes@s": 1}),
           (3.0, {"eyes@s": 1})], "linear")

walk = R.anim("walk", 1.2, loop="loop", override=False)
gait(walk, [("leg_fr", None, 0.0), ("leg_bl", None, 0.0), ("leg_fl", None, 0.5), ("leg_br", None, 0.5)], swing=26)
bob(walk, "body", 1.4, rate=2)
wave(walk, "neck", (8, 0, 0), rate=2, base=(4, 0, 0))
wave(walk, "neck2", (-9, 0, 0), rate=2, phase=0.14)
wave(walk, "head", (4, 0, 0), rate=2, phase=0.3)
wave(walk, "tail", (10, 20, 0), rate=2)

spawn = R.anim("spawn", 2.4)
lying = {"turn@p": (0, -19, 0), "leg_fr": (-88, 0, 8), "leg_fl": (-88, 0, -8), "leg_br": (-88, 0, 16),
         "leg_bl": (-88, 0, -16)}
seq(spawn, [
    (0.0, dict(lying, **{"neck": (66, 0, 0), "neck2": (40, 0, 0), "head": (-10, 0, 0), "eyes@s": (1, 0.08, 1)})),
    (0.6, dict(lying, **{"neck": (30, 0, 0), "neck2": (10, 0, 0), "eyes@s": (1, 0.5, 1)})),
    (1.1, {"turn@p": (0, -10, 0), "body": (-18, 0, 0), "leg_fr": (-20, 0, 0), "leg_fl": (-20, 0, 0),
           "leg_br": (-88, 0, 16), "leg_bl": (-88, 0, -16), "neck": (20, 0, 0), "eyes@s": 1}),
    (1.5, {"body": (8, 0, 0), "neck": (-6, 0, 0), "eyes@s": 1}),
    (1.85, {"neck": (-18, 0, 0), "neck2": (-10, 0, 0), "head": (-16, 0, 14), "jaw": (30, 0, 0),
            "body@s": (1.1, 1.08, 1.04), "eyes@s": (1, 0.2, 1)}),
    (2.4, {"eyes@s": 1, "body@s": 1}),
])
spawn.cues.append({"at": 1.85, "name": "hum", "x": 0, "y": 4.5, "z": -1})

# she rears back and sprays from side to side, 1.2 to 2.4
spit = R.anim("spit", 3.2)
seq(spit, [
    (0.0, {}),
    (0.55, {"neck": (-22, 0, 0), "neck2": (-14, 0, 0), "head": (-10, -40, 0), "jaw@s": 1, "eyes@s": (1, 0.4, 1),
            "turn": (0, -20, 0)}),
    (1.0, {"neck": (-28, 0, 0), "neck2": (-18, 0, 0), "head": (-12, -46, 0), "jaw": (6, 0, 0), "turn": (0, -34, 0)}),
    (1.2, {"neck": (16, 0, 0), "neck2": (16, 0, 0), "head": (-22, -10, 0), "jaw": (36, 0, 0), "turn": (0, -44, 0)}),
    (1.8, {"neck": (18, 0, 0), "neck2": (18, 0, 0), "head": (-24, 0, 0), "jaw": (36, 0, 0), "turn": (0, 0, 0)}),
    (2.4, {"neck": (16, 0, 0), "neck2": (16, 0, 0), "head": (-22, 10, 0), "jaw": (36, 0, 0), "turn": (0, 44, 0)}),
    (2.7, {"neck": (-4, 0, 0), "head": (-6, 20, 0), "turn": (0, 24, 0)}),
    (3.2, {"eyes@s": 1}),
])
spit.cues.append({"at": 1.2, "name": "spit", "x": 0, "y": 3.4, "z": -1.6})

# the neck comes down like a mallet at 1.2, then sweeps along the floor at 2.2
noodle = R.anim("noodle", 3.2)
seq(noodle, [
    (0.0, {}),
    (0.6, {"neck": (-30, 0, 0), "neck2": (-22, 0, 0), "head": (-14, 0, 0), "body": (-8, 0, 0)}),
    (0.95, {"neck": (-40, 0, 0), "neck2": (-30, 0, 0), "head": (-20, 0, 0), "body": (-12, 0, 0),
            "leg_fr": (-24, 0, 0), "leg_fl": (-24, 0, 0), "jaw": (24, 0, 0)}),
    (1.2, {"neck": (86, 0, 0), "neck2": (26, 0, 0), "head": (-40, 0, 0), "body": (14, 0, 0), "turn@p": (0, -5, 0),
           "jaw": (34, 0, 0), "eyes@s": (1, 0.3, 1)}),
    (1.5, {"neck": (82, 0, 0), "neck2": (24, 0, 0), "head": (-36, 0, 0), "body": (12, 0, 0), "turn@p": (0, -5, 0)}),
    (1.9, {"turn": (0, -80, 0), "neck": (92, 0, 0), "neck2": (22, 0, 0), "head": (-44, 0, 0), "body": (14, 0, 0),
           "turn@p": (0, -9, 0), "leg_fr": (0, 0, 14), "leg_fl": (0, 0, -14)}),
    (2.2, {"turn": (0, 0, 0), "neck": (94, 0, 0), "neck2": (22, 0, 0), "head": (-46, 0, 0), "body": (14, 0, 0),
           "turn@p": (0, -10, 0), "jaw": (30, 0, 0)}),
    (2.5, {"turn": (0, 80, 0), "neck": (92, 0, 0), "neck2": (22, 0, 0), "head": (-44, 0, 0), "body": (14, 0, 0),
           "turn@p": (0, -9, 0)}),
    (3.2, {"eyes@s": 1}),
])
noodle.cues.append({"at": 1.2, "name": "bonk", "x": 0, "y": 0.4, "z": -3})
noodle.cues.append({"at": 2.2, "name": "sweep", "x": 0, "y": 0.4, "z": -3})

# a shake that flings fluff: 1.0 to 2.6
shake = R.anim("shake", 3.2)
poses = [(0.0, {}), (0.7, {"body@s": (0.9, 1.06, 0.95), "neck": (-10, 0, 0), "head": (10, 0, 0),
                           "eyes@s": (1, 0.3, 1)})]
for i in range(9):
    t = 1.0 + 0.2 * i
    k = 1 if i % 2 == 0 else -1
    poses.append((t, {"body": (0, 0, 13 * k), "body@s": (1.2, 1.12, 1.08), "neck": (-4, 0, -16 * k),
                      "neck2": (0, 0, -12 * k), "head": (0, 20 * k, -18 * k), "ear_r": (0, 0, 40 * k),
                      "ear_l": (0, 0, 40 * k), "tail": (0, 40 * k, 0), "turn": (0, 9 * k, 0),
                      "eyes@s": (1, 0.1, 1)}))
poses.append((3.2, {"body@s": 1, "eyes@s": 1}))
seq(shake, poses, "linear")
shake.cues.append({"at": 1.0, "name": "shake", "x": 0, "y": 2.4, "z": 0})

channel = R.anim("channel", 1.6, loop="loop")
show = []
for k in range(9):
    a = TAU * k / 8
    show.append((1.6 * k / 8, {"neck": (-10, 0, 18 * math.sin(a)), "neck2": (-6, 0, 16 * math.sin(a - 0.6)),
                               "head": (-8 + 8 * math.sin(a * 2), 16 * math.sin(a), 10 * math.sin(a - 1.2)),
                               "jaw": (18 + 12 * math.sin(a * 2), 0, 0), "body": (0, 0, 5 * math.sin(a)),
                               "leg_fr": (-22 * max(0.0, math.sin(a)), 0, 0),
                               "leg_fl": (-22 * max(0.0, -math.sin(a)), 0, 0), "tail": (0, 30 * math.sin(a * 2), 0),
                               "eyes@s": (1, 0.3, 1)}))
seq(channel, show)

blast = R.anim("blast", 1.6)
seq(blast, [
    (0.0, {}),
    (0.6, {"body": (-30, 0, 0), "turn@p": (0, 14, 4), "leg_fr": (-70, 0, 0), "leg_fl": (-70, 0, 0),
           "leg_br": (20, 0, 0), "leg_bl": (20, 0, 0), "neck": (-6, 0, 0), "head": (20, 0, 0)}),
    (1.0, {"body": (10, 0, 0), "turn@p": (0, -3, 0), "leg_fr": (-10, 0, 0), "leg_fl": (-10, 0, 0),
           "body@s": (1.22, 0.9, 1.1), "neck": (30, 0, 0), "head": (-20, 0, 0), "jaw": (44, 0, 0), "eyes@s": 1.3}),
    (1.6, {"body@s": 1, "eyes@s": 1}),
])

stunned = R.anim("stunned", 1.6, loop="loop")
slump = {"turn@p": (0, -10, 0), "leg_fr": (-10, 0, 34), "leg_fl": (-10, 0, -34), "leg_br": (10, 0, 30),
         "leg_bl": (10, 0, -30), "jaw": (26, 0, 0), "eyes@s": (1, 0.25, 1), "ear_r": (0, 0, -40),
         "ear_l": (0, 0, 40)}
seq(stunned, [
    (0.0, dict(slump, **{"neck": (24, 0, 20), "neck2": (8, 0, 18), "head": (10, 0, 14)})),
    (0.4, dict(slump, **{"neck": (40, 0, 0), "neck2": (14, 0, 0), "head": (6, 22, 0)})),
    (0.8, dict(slump, **{"neck": (24, 0, -20), "neck2": (8, 0, -18), "head": (10, 0, -14)})),
    (1.2, dict(slump, **{"neck": (10, 0, 0), "neck2": (2, 0, 0), "head": (0, -22, 0)})),
    (1.6, dict(slump, **{"neck": (24, 0, 20), "neck2": (8, 0, 18), "head": (10, 0, 14)})),
])
circle_stars(stunned)

death = R.anim("death", 2.6, loop="hold")
asleep = dict(lying, **{"neck": (72, 0, 14), "neck2": (34, 0, 22), "head": (-12, 0, 24), "eyes@s": (1, 0.07, 1),
                        "ear_r": (0, 0, -30), "ear_l": (0, 0, 30)})
seq(death, [
    (0.0, {}),
    (0.5, {"neck": (-20, 0, 0), "neck2": (-14, 0, 0), "head": (-22, 0, 0), "jaw": (36, 0, 0)}),
    (1.1, {"turn@p": (0, -8, 0), "leg_fr": (-60, 0, 10), "leg_fl": (-60, 0, -10), "body": (16, 0, 0),
           "neck": (10, 0, 10), "eyes@s": (1, 0.4, 1)}),
    (1.8, asleep),
    (2.2, dict(asleep, **{"body@s": (1.06, 1.08, 1.03)})),
    (2.6, asleep),
])

R.hide_unused(("dizzy",))

SHOTS = {"spawn": [0, 1.1, 1.85, 2.4], "idle": [0, 0.75, 1.5, 2.25], "walk": [0, 0.3, 0.6, 0.9],
         "spit": [0.55, 1.2, 1.8, 2.4], "noodle": [0.95, 1.2, 1.9, 2.5], "shake": [0.7, 1.2, 1.4, 1.6],
         "channel": [0, 0.4, 0.8, 1.2], "blast": [0.6, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.5, 1.1, 1.8, 2.6]}

if __name__ == "__main__":
    finish(R, (6, 7, 2), SHOTS, (0, 46, 2), 56, yaw=40, pitch=12)
