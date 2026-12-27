#!/usr/bin/env python3
"""Baroness Nibbles: a hamster in a tiara who goes everywhere in her wheel (cc_fl_hamster).

Front is -Z. The wheel is 4 blocks across. Times match WheelHamster.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
os.environ["ME_OUT"] = "fluffy/me_attacks"

from me_jail_kit import SIDES, TAU, finish, gait, hitbox_and_shadow, new_rig, seq, side_box, wave, bob  # noqa: E402
from gen_cc_fl_kit import blob, circle_stars, dizzy, eye, pulse, spin  # noqa: E402

R = new_rig("cc_fl_hamster")

CY, RIM = 32, 31.5

# ---------------------------------------------------------------- the wheel
R.bone("wheel", (0, CY, 0), "turn")


def ring(x0, x1, outer, thick, half, mat, turns=(-45, -22.5, 0, 22.5)):
    """Bars round the wheel, from each of its four sides turned in 22.5 degree steps."""
    for a in turns:
        kw = dict(rot=("x", a), origin=(0, CY, 0)) if a else {}
        R.box("wheel", (x0, CY + outer - thick, -half), (x1, CY + outer, half), mat, **kw)
        R.box("wheel", (x0, CY - outer, -half), (x1, CY - outer + thick, half), mat, **kw)
        R.box("wheel", (x0, CY - half, -outer), (x1, CY + half, -outer + thick), mat, **kw)
        R.box("wheel", (x0, CY - half, outer - thick), (x1, CY + half, outer), mat, **kw)


for x0, x1 in ((12.6, 16), (-16, -12.6)):
    ring(x0, x1, RIM, 3.2, 6.4, "sky")
    ring(x0 + 0.6, x1 - 0.6, RIM - 3.1, 1.4, 5.8, "white_felt")
ring(-12.8, 12.8, RIM - 1.4, 1.3, 0.65, "yellow", turns=(-45, 0))
for s, side in SIDES:
    x = 14.3 * s
    for turn in (0, 45, -45):
        kw = dict(rot=("x", turn), origin=(0, CY, 0)) if turn else {}
        R.box("wheel", (x - 0.7, CY - 28, -1.1), (x + 0.7, CY + 28, 1.1), "rose", **kw)
    R.box("wheel", (x - 0.7, CY - 1.1, -28), (x + 0.7, CY + 1.1, 28), "rose")
    side_box(R, "wheel", s, 13, 18, CY - 4, CY + 4, -4, 4, "pk_gold")
    side_box(R, "wheel", s, 17.6, 19, CY - 2.2, CY + 2.2, -2.2, 2.2, "lamp_pink")

# ---------------------------------------------------------------- the hamster
R.bone("ham", (0, CY, 0), "turn")
R.bone("chub", (0, 14, 1), "ham")
blob(R, "chub", (0, 18, 2), (10.4, 11.4, 12), "ham")
blob(R, "chub", (0, 16, -5.4), (8, 9, 5.6), "ham_cream")
R.cbox("chub", (0, 19, 15), (5, 5, 5), "ham_cream", rot=("x", 45))
R.bone("head", (0, 27, -4), "chub")
blob(R, "head", (0, 33, -6), (11, 9.6, 9), "ham")
R.box("head", (-2.4, 34, -15.4), (2.4, 42.6, -13), "ham_cream")
R.box("head", (-3.6, 39, -12), (3.6, 43, 2), "ham_dark")
blob(R, "head", (0, 30, -13.6), (4.6, 3.4, 2.8), "ham_cream")
R.box("head", (-1.4, 31.4, -17.2), (1.4, 33.2, -15.8), "pink")
R.bone("jaw", (0, 28.6, -12), "head")
R.box("jaw", (-2.6, 25.6, -15.6), (2.6, 28.6, -11), "ham_cream")
R.box("jaw", (-1.8, 28, -15.3), (1.8, 29, -11.6), "mouth")
R.box("head", (-1.4, 27.6, -16.2), (-0.1, 29.6, -15.4), "tooth")
R.box("head", (0.1, 27.6, -16.2), (1.4, 29.6, -15.4), "tooth")
R.bone("eyes", (0, 35, -15), "head")
for s, side in SIDES:
    eye(R, "eyes", 5.8 * s, 35.4, -15.8, w=4.6, h=5.2)
    ear = "ear_" + side
    R.bone(ear, (8 * s, 41, -4), "head", rotation=(0, 0, -22.5 * s))
    side_box(R, ear, s, 5.2, 11.6, 39.6, 46.6, -5.4, -2.2, "ham_dark")
    side_box(R, ear, s, 6.6, 10.2, 41, 45, -6, -5.3, "pink")
    cheek = "cheek_" + side
    R.bone(cheek, (7 * s, 29, -10), "head")
    blob(R, cheek, (8.2 * s, 28.6, -11), (4.4, 4, 4), "ham_cream")
    side_box(R, cheek, s, 7.6, 10.6, 30, 31.8, -15.4, -14.6, "pink")
    for k, turn in enumerate((22.5, 0, -22.5)):
        side_box(R, "head", s, 4, 12, 30.6 - k * 1.3, 31.1 - k * 1.3, -16.3, -15.8, "white_felt",
                 rot=("z", turn * s), origin=(4 * s, 30, -16))
# her tiara
R.bone("tiara", (0, 43, -7), "head")
R.box("tiara", (-6.4, 42, -10.6), (6.4, 43.8, -8.4), "pk_gold")
for x, h in ((-5, 2.6), (-2.5, 4), (0, 6), (2.5, 4), (5, 2.6)):
    R.box("tiara", (x - 0.8, 43.6, -10.2), (x + 0.8, 43.8 + h, -8.8), "pk_gold")
    R.cbox("tiara", (x, 44.2 + h, -9.5), (2, 2, 1.8), "lamp_pink" if x else "lamp_aqua", rot=("z", 45))
for s, side in SIDES:
    paw, leg = "paw_" + side, "leg_" + side
    R.bone(paw, (5.6 * s, 22, -9), "chub")
    side_box(R, paw, s, 3.4, 7.6, 15, 23, -12.4, -8.4, "ham")
    side_box(R, paw, s, 3.2, 7.8, 13.6, 16.2, -13.6, -9.6, "pink")
    R.bone(leg, (6.4 * s, 12, 0), "chub")
    side_box(R, leg, s, 3.8, 9.4, 4, 13, -3, 4, "ham_dark")
    side_box(R, leg, s, 3.4, 9.8, 3, 6, -9, 3, "pink")

dizzy(R, 74, radius=17)
hitbox_and_shadow(R, 34, 62, 36, 50)

# ---------------------------------------------------------------- animations
idle = R.anim("idle", 3.0, loop="loop", override=False)
wave(idle, "wheel", (7, 0, 0), rate=1)
wave(idle, "ham", (3, 0, 0), rate=1)
pulse(idle, "chub", (0.02, 0.028, 0.02), rate=2)
wave(idle, "head", (4, 16, 6), rate=1, phase=0.2)
wave(idle, "ear_r", (0, 0, 10), rate=3)
wave(idle, "ear_l", (0, 0, -10), rate=3, phase=0.2)
wave(idle, "cheek_r", (0.08, 0.08, 0.08), rate=4, base=(1, 1, 1), channel="scale")
wave(idle, "cheek_l", (0.08, 0.08, 0.08), rate=4, phase=0.5, base=(1, 1, 1), channel="scale")
wave(idle, "paw_r", (12, 0, 0), rate=4, base=(-10, 0, 0))
wave(idle, "paw_l", (12, 0, 0), rate=4, phase=0.5, base=(-10, 0, 0))
seq(idle, [(0.0, {"eyes@s": 1}), (2.0, {"eyes@s": 1}), (2.1, {"eyes@s": (1, 0.1, 1)}), (2.22, {"eyes@s": 1}),
           (3.0, {"eyes@s": 1})], "linear")

# the wheel has bars every 22.5 and spokes every 45, so a quarter turn loops cleanly
walk = R.anim("walk", 0.8, loop="loop", override=False)
spin(walk, "wheel", 0.25)
gait(walk, [("leg_r", None, 0.0), ("leg_l", None, 0.5)], swing=44)
gait(walk, [("paw_r", None, 0.5), ("paw_l", None, 0.0)], swing=40)
bob(walk, "ham", 1.6, rate=2)
wave(walk, "chub", (5, 0, 0), rate=2, base=(10, 0, 0))
wave(walk, "head", (5, 0, 0), rate=2, base=(-10, 0, 0))

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, {"turn@p": (0, 110, 0), "paw_r": (-150, 0, -20), "paw_l": (-150, 0, 20), "jaw": (30, 0, 0)}),
    (0.6, {"turn@p": (0, 0, 0), "wheel": (120, 0, 0), "ham@p": (0, -1, 0), "chub@s": (1.2, 0.76, 1.2)}),
    (0.9, {"turn@p": (0, 18, 0), "wheel": (220, 0, 0), "ham@p": (0, 8, 0), "paw_r": (-150, 0, -20),
           "paw_l": (-150, 0, 20), "chub@s": (0.92, 1.12, 0.92)}),
    (1.2, {"turn@p": (0, 0, 0), "wheel": (300, 0, 0), "chub@s": (1.14, 0.84, 1.14)}),
    (1.6, {"turn@p": (0, 5, 0), "wheel": (344, 0, 0), "head": (-16, 0, 14), "paw_r": (-150, 0, -40),
           "jaw": (26, 0, 0)}),
    (2.0, {"wheel": (362, 0, 0), "head": (-8, 0, -10), "paw_r": (-130, 0, -20)}),
    (2.4, {"wheel": (360, 0, 0)}),
], "linear")
spawn.cues.append({"at": 0.6, "name": "boing", "x": 0, "y": 0.2, "z": 0})

# she revs up, then rolls from 1.2 to 3.2
roll = R.anim("roll", 4.0)
roll.keys("wheel", "rotation", [(0.0, (0, 0, 0)), (0.6, (-90, 0, 0)), (1.2, (270, 0, 0)), (3.2, (1710, 0, 0)),
                                (3.6, (1800, 0, 0)), (4.0, (1800, 0, 0))], "linear")
tuck = {"chub": (30, 0, 0), "head": (16, 0, 0), "paw_r": (-60, 0, -20), "paw_l": (-60, 0, 20), "leg_r": (-60, 0, 0),
        "leg_l": (-60, 0, 0), "eyes@s": (1, 0.3, 1)}
seq(roll, [
    (0.0, {"eyes@s": 1}),
    (0.6, {"chub": (-14, 0, 0), "head": (-8, 0, 0), "leg_r": (40, 0, 0), "leg_l": (-40, 0, 0), "eyes@s": 1}),
    (1.2, tuck),
    (3.2, tuck),
    (3.55, {"chub": (-18, 0, 8), "head": (-10, 0, 14), "paw_r": (-140, 0, -40), "paw_l": (-140, 0, 40),
            "eyes@s": 1.3}),
    (4.0, {"eyes@s": 1}),
], "linear")
roll.keys("ham", "rotation", [(0.0, (0, 0, 0)), (1.2, (0, 0, 0)), (3.2, (1080, 0, 0)), (4.0, (1080, 0, 0))],
          "linear")

# cheeks full, then three seeds: 1.2, 1.8 and 2.4
seeds = R.anim("seeds", 3.0)
full = {"cheek_r@s": 1.7, "cheek_l@s": 1.7, "head": (-16, 0, 0), "chub": (-10, 0, 0), "eyes@s": (1, 0.55, 1),
        "jaw": (0, 0, 0)}
poses = [(0.0, {"cheek_r@s": 1, "cheek_l@s": 1}), (0.7, full), (1.05, full)]
for i, at in enumerate((1.2, 1.8, 2.4)):
    left = 1.7 - 0.25 * (i + 1)
    poses.append((at, {"cheek_r@s": left, "cheek_l@s": left, "head": (20, 12 - 12 * i, 0), "chub": (12, 0, 0),
                       "jaw": (40, 0, 0), "eyes@s": 1}))
    if i < 2:
        poses.append((at + 0.3, {"cheek_r@s": left, "cheek_l@s": left, "head": (-12, 0, 0), "chub": (-8, 0, 0),
                                 "eyes@s": (1, 0.55, 1)}))
poses.append((3.0, {"cheek_r@s": 1, "cheek_l@s": 1}))
seq(seeds, poses, "linear")
for at in (1.2, 1.8, 2.4):
    seeds.cues.append({"at": at, "name": "spit", "x": 0, "y": 1.8, "z": -1.2})

# a squeak that carries: from 1.4 to 2.2
squeak = R.anim("squeak", 3.0)
breath = {"head": (-28, 0, 0), "chub": (-14, 0, 0), "chub@s": (1.16, 1.14, 1.16), "cheek_r@s": 1.4,
          "cheek_l@s": 1.4, "paw_r": (-30, 0, 30), "paw_l": (-30, 0, -30), "eyes@s": (1, 0.08, 1)}
yell = {"head": (6, 0, 0), "chub": (14, 0, 0), "chub@s": (0.98, 0.94, 1.02), "jaw": (58, 0, 0), "jaw@s": 1.5,
        "paw_r": (-110, 0, -50), "paw_l": (-110, 0, 50), "eyes@s": (1.2, 1.3, 1), "ear_r": (0, 0, -30),
        "ear_l": (0, 0, 30)}
seq(squeak, [
    (0.0, {"chub@s": 1, "cheek_r@s": 1, "cheek_l@s": 1, "jaw@s": 1}),
    (0.7, dict(breath, **{"jaw@s": 1})),
    (1.2, dict(breath, **{"chub@s": (1.2, 1.18, 1.2), "jaw@s": 1})),
    (1.4, dict(yell, **{"cheek_r@s": 1, "cheek_l@s": 1})),
    (1.8, dict(yell, **{"head": (6, 0, 6), "cheek_r@s": 1, "cheek_l@s": 1})),
    (2.2, dict(yell, **{"head": (6, 0, -6), "cheek_r@s": 1, "cheek_l@s": 1})),
    (3.0, {"chub@s": 1, "cheek_r@s": 1, "cheek_l@s": 1, "jaw@s": 1}),
], "linear")
squeak.cues.append({"at": 1.4, "name": "squeak", "x": 0, "y": 1.9, "z": -1.4})

hiccup = R.anim("hiccup", 0.8)
seq(hiccup, [
    (0.0, {}),
    (0.2, {"ham@p": (0, 12, 0), "turn@p": (0, 6, 0), "chub@s": (0.9, 1.14, 0.9), "jaw": (34, 0, 0),
           "eyes@s": 1.3, "cheek_r@s": 1.3, "cheek_l@s": 1.3}),
    (0.45, {"ham@p": (0, -1, 0), "chub@s": (1.16, 0.82, 1.16), "head": (14, 0, 0)}),
    (0.8, {}),
])

channel = R.anim("channel", 0.8, loop="loop")
spin(channel, "wheel", -1.0)
gait(channel, [("leg_r", None, 0.0), ("leg_l", None, 0.5)], swing=60)
gait(channel, [("paw_r", None, 0.5), ("paw_l", None, 0.0)], swing=56)
bob(channel, "ham", 3, rate=2)
wave(channel, "chub", (4, 0, 0), rate=2, base=(20, 0, 0))
wave(channel, "head", (6, 0, 0), rate=2, base=(-18, 0, 0))

blast = R.anim("blast", 1.6)
seq(blast, [
    (0.0, {"chub": (18, 0, 0), "head": (-16, 0, 0)}),
    (0.6, {"ham@p": (0, -2, 0), "chub@s": (1.26, 0.7, 1.26), "head": (14, 0, 0), "eyes@s": (1, 0.3, 1),
           "cheek_r@s": 1.6, "cheek_l@s": 1.6}),
    (1.0, {"ham@p": (0, 15, 0), "turn@p": (0, 8, 0), "chub@s": (0.9, 1.16, 0.9), "paw_r": (-156, 0, -50),
           "paw_l": (-156, 0, 50), "leg_r": (20, 0, 30), "leg_l": (20, 0, -30), "jaw": (54, 0, 0),
           "eyes@s": 1.4, "cheek_r@s": 1, "cheek_l@s": 1}),
    (1.3, {"ham@p": (0, -1, 0), "chub@s": (1.18, 0.8, 1.18)}),
    (1.6, {}),
])

stunned = R.anim("stunned", 1.6, loop="loop")
slump = {"ham@p": (0, -2, 0), "leg_r": (-84, 24, 0), "leg_l": (-84, -24, 0), "paw_r": (0, 0, 40),
         "paw_l": (0, 0, -40), "jaw": (26, 0, 0), "eyes@s": (1, 0.25, 1), "ear_r": (0, 0, -26),
         "ear_l": (0, 0, 26), "tiara": (0, 0, 22)}
seq(stunned, [
    (0.0, dict(slump, **{"turn": (0, 0, 8), "head": (8, 0, 17), "chub": (-10, 0, 8), "wheel": (16, 0, 0)})),
    (0.4, dict(slump, **{"turn": (6, 0, 0), "head": (16, 16, 0), "chub": (-6, 0, 0), "wheel": (0, 0, 0)})),
    (0.8, dict(slump, **{"turn": (0, 0, -8), "head": (8, 0, -17), "chub": (-10, 0, -8), "wheel": (-16, 0, 0)})),
    (1.2, dict(slump, **{"turn": (-6, 0, 0), "head": (0, -16, 0), "chub": (-14, 0, 0), "wheel": (0, 0, 0)})),
    (1.6, dict(slump, **{"turn": (0, 0, 8), "head": (8, 0, 17), "chub": (-10, 0, 8), "wheel": (16, 0, 0)})),
])
circle_stars(stunned)

# the wheel creaks to a stop and she flops back for a nap
death = R.anim("death", 2.6, loop="hold")
nap = {"chub": (-74, 0, 0), "chub@p": (0, -5, 6), "head": (44, 0, 12), "eyes@s": (1, 0.07, 1),
       "paw_r": (-40, 0, 10), "paw_l": (-40, 0, -10), "leg_r": (-20, 0, 14), "leg_l": (-20, 0, -14),
       "tiara": (0, 0, 26), "jaw": (14, 0, 0)}
seq(death, [
    (0.0, {}),
    (0.5, {"ham@p": (0, 9, 0), "head": (-22, 0, 0), "jaw": (36, 0, 0), "paw_r": (-150, 0, -30),
           "paw_l": (-150, 0, 30)}),
    (1.1, {"chub": (-12, 0, 14), "head": (12, 0, 18), "eyes@s": (1, 0.4, 1)}),
    (1.7, nap),
    (2.1, dict(nap, **{"chub@s": (1.07, 1.07, 1.07)})),
    (2.6, nap),
])
death.keys("wheel", "rotation", [(0.0, (0, 0, 0)), (0.6, (120, 0, 0)), (1.2, (185, 0, 0)), (1.7, (168, 0, 0)),
                                 (2.1, (180, 0, 0)), (2.6, (180, 0, 0))])

R.hide_unused(("dizzy",))

SHOTS = {"spawn": [0, 0.6, 0.9, 2.4], "idle": [0, 0.75, 1.5, 2.25], "walk": [0, 0.2, 0.4, 0.6],
         "roll": [0.6, 1.5, 2.3, 3.55], "seeds": [0.7, 1.2, 1.8, 2.4], "squeak": [0.7, 1.2, 1.4, 2.2],
         "hiccup": [0.2, 0.45], "channel": [0, 0.2, 0.4, 0.6], "blast": [0.6, 1.0], "stunned": [0, 0.4, 0.8],
         "death": [0.5, 1.1, 1.7, 2.6]}

if __name__ == "__main__":
    finish(R, (6, 6, 2), SHOTS, (0, 34, 0), 46, yaw=40, pitch=14)
