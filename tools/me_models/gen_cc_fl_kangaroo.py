#!/usr/bin/env python3
"""Auntie Boxhop: a kangaroo in boxing gloves with a joey in her pouch (cc_fl_kangaroo).

Front is -Z. About 5 blocks tall with the ears. Times match BoxingRoo.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
os.environ["ME_OUT"] = "fluffy/me_attacks"

from me_jail_kit import SIDES, TAU, finish, gait, hitbox_and_shadow, new_rig, seq, side_box, wave, bob  # noqa: E402
from gen_cc_fl_kit import blob, circle_stars, dizzy, eye, pulse  # noqa: E402

R = new_rig("cc_fl_kangaroo")

# ---------------------------------------------------------------- body
R.bone("body", (0, 22, 4), "turn")
blob(R, "body", (0, 28, 4), (11, 13, 11.5), "roo")
blob(R, "body", (0, 39, 1), (9.5, 11, 9), "roo")
blob(R, "body", (0, 30, -3), (8.4, 13, 7), "roo_cream")
# the pouch
R.box("body", (-9, 19, -12.6), (9, 28.4, -9), "roo_cream")
R.box("body", (-9.6, 28, -13.4), (9.6, 30.2, -9.4), "roo_dark")
R.box("body", (-8, 16.8, -11.8), (8, 19.4, -9), "roo_cream")
# a polka dot scarf
R.box("body", (-7.6, 46, -8.4), (7.6, 49.6, 6), "red_felt")
for x in (-5, 0, 5):
    R.cbox("body", (x, 47.8, -8.6), (1.8, 1.8, 0.6), "white_felt", rot=("z", 45))
R.box("body", (2, 39, -10), (7, 46.4, -8.4), "red_felt", rot=("z", 22.5))

# ---------------------------------------------------------------- the joey
R.bone("joey", (0, 29, -11), "body")
blob(R, "joey", (0, 34, -12), (5, 4.4, 4.2), "fawn")
blob(R, "joey", (0, 32.6, -15.6), (2.6, 2, 2.2), "roo_cream")
R.box("joey", (-1, 32.6, -18.4), (1, 34.2, -17), "nose")
for s, side in SIDES:
    eye(R, "joey", 2.4 * s, 35.6, -16.6, w=2.6, h=3)
    side_box(R, "joey", s, 2, 5, 37.4, 45, -12.4, -10.6, "fawn", rot=("z", -22.5 * s), origin=(3.5 * s, 37.4, -11.5))
    side_box(R, "joey", s, 2.8, 4.2, 39, 43.6, -12.9, -12.3, "pink", rot=("z", -22.5 * s), origin=(3.5 * s, 37.4, -11.5))
    side_box(R, "joey", s, 3.4, 6.6, 29.6, 31.4, -15.4, -12.6, "fawn")

# ---------------------------------------------------------------- head
R.bone("neck", (0, 47, -1), "body")
R.box("neck", (-5, 45, -5.6), (5, 55, 3), "roo")
R.bone("head", (0, 54, -2), "neck")
blob(R, "head", (0, 59, -3), (8.6, 7.6, 8), "roo")
blob(R, "head", (0, 56.4, -11), (4.6, 3.8, 6), "roo_cream")
R.box("head", (-2.2, 57.6, -18), (2.2, 60.4, -15.6), "nose")
R.box("head", (-1.2, 59.6, -18.3), (0, 60.3, -18), "lamp_white")
R.bone("jaw", (0, 55, -8), "head")
R.box("jaw", (-2.8, 52.4, -15.4), (2.8, 54.8, -8), "roo_cream")
R.box("jaw", (-2, 54.4, -15), (2, 55.2, -9), "mouth")
R.bone("eyes", (0, 61, -10), "head")
for s, side in SIDES:
    eye(R, "eyes", 4.6 * s, 61.6, -11.6, w=4.2, h=4.8)
    side_box(R, "head", s, 2, 7.4, 65, 66.4, -11.4, -9.4, "roo_dark", rot=("z", 22.5 * s))
    ear = "ear_" + side
    R.bone(ear, (5 * s, 65, 0), "head", rotation=(0, 0, -22.5 * s))
    side_box(R, ear, s, 2.4, 8, 64, 75, -1.6, 2, "roo")
    side_box(R, ear, s, 3.2, 7.2, 75, 81, -1.2, 1.6, "roo")
    side_box(R, ear, s, 3.8, 6.6, 66, 78, -2.1, -1.5, "pink")
    side_box(R, ear, s, 3.6, 6.8, 80.6, 83, -0.8, 1.2, "roo_dark")

# ---------------------------------------------------------------- arms and gloves
for s, side in SIDES:
    arm, fore, glove = "arm_" + side, "fore_" + side, "glove_" + side
    R.bone(arm, (10 * s, 42, -2), "body")
    side_box(R, arm, s, 9, 13.6, 31, 44, -4, 1, "roo")
    R.bone(fore, (11.6 * s, 32, -1.5), arm)
    side_box(R, fore, s, 9.4, 13.4, 21, 33, -3.6, 0.6, "roo")
    side_box(R, fore, s, 9, 13.8, 21, 24, -4, 1, "white_felt")
    R.bone(glove, (11.6 * s, 22, -1.5), fore)
    blob(R, glove, (12 * s, 16.4, -2.4), (5.6, 6.4, 5.8), "red")
    side_box(R, glove, s, 6.4, 9, 15.6, 20.4, -7, -2.4, "red")

# ---------------------------------------------------------------- legs
for s, side in SIDES:
    leg, shin, foot = "leg_" + side, "shin_" + side, "foot_" + side
    R.bone(leg, (9 * s, 23, 6), "turn")
    blob(R, leg, (10.4 * s, 18, 3), (4.8, 9, 8), "roo")
    R.bone(shin, (10.4 * s, 13, -1), leg)
    side_box(R, shin, s, 8.4, 12.6, 3, 15, -1, 5, "roo_dark", rot=("x", -22.5), origin=(10.4 * s, 13, -1))
    R.bone(foot, (10.4 * s, 3, 6), shin)
    side_box(R, foot, s, 7.6, 13.4, 0, 3.6, -13, 9, "roo_dark")
    for k in range(3):
        side_box(R, foot, s, 7.8 + k * 1.9, 9.2 + k * 1.9, 0, 2.2, -15.4, -13, "claw")

# ---------------------------------------------------------------- tail
R.bone("tail", (0, 21, 13), "body")
R.box("tail", (-5.4, 12, 11), (5.4, 22, 21), "roo", rot=("x", 22.5), origin=(0, 19, 13))
R.bone("tail2", (0, 12, 21), "tail")
R.box("tail2", (-4.4, 5, 18), (4.4, 13, 31), "roo")
R.bone("tail3", (0, 8, 30), "tail2")
R.box("tail3", (-3.4, 1.4, 29), (3.4, 7.4, 43), "roo")
R.box("tail3", (-2.6, 1.6, 42), (2.6, 6, 48), "roo_dark")

dizzy(R, 90, radius=13)
hitbox_and_shadow(R, 30, 74, 62, 42)

# ---------------------------------------------------------------- animations
GUARD = {"arm_r": (-28, 0, 6), "arm_l": (-28, 0, -6), "fore_r": (-100, 0, -18), "fore_l": (-100, 0, 18)}


def guard(**more):
    pose = dict(GUARD)
    for key, value in more.items():
        pose[key.replace("_p__", "@p").replace("_s__", "@s")] = value
    return pose


idle = R.anim("idle", 2.0, loop="loop", override=False)
bob(idle, "body", 1.4, rate=4)
for s, side in SIDES:
    wave(idle, "arm_" + side, (10, 0, 0), rate=4, phase=0.0 if s > 0 else 0.5, base=GUARD["arm_" + side])
    idle.key("fore_" + side, "rotation", 0, GUARD["fore_" + side], "linear")
    wave(idle, "leg_" + side, (6, 0, 0), rate=4, phase=0.0 if s > 0 else 0.5)
wave(idle, "tail", (4, 8, 0), rate=2)
wave(idle, "tail2", (3, 10, 0), rate=2, phase=0.15)
wave(idle, "ear_r", (0, 0, 9), rate=2)
wave(idle, "ear_l", (0, 0, -9), rate=2, phase=0.3)
wave(idle, "head", (3, 12, 0), rate=1)
wave(idle, "joey", (6, 30, 0), rate=1, phase=0.4)

walk = R.anim("walk", 0.8, loop="loop", override=False)


def hop(a):
    """One bound: crouch, spring, fly with the feet swept back, land."""
    seq(a, [
        (0.0, guard(turn_p__=(0, 0, 0), leg_r=(12, 0, 0), leg_l=(12, 0, 0), foot_r=(-14, 0, 0), foot_l=(-14, 0, 0),
                    body=(14, 0, 0), tail=(-10, 0, 0))),
        (0.2, guard(turn_p__=(0, 9, 0), leg_r=(40, 0, 0), leg_l=(40, 0, 0), foot_r=(24, 0, 0), foot_l=(24, 0, 0),
                    body=(4, 0, 0), tail=(14, 0, 0))),
        (0.4, guard(turn_p__=(0, 12, 0), leg_r=(-10, 0, 0), leg_l=(-10, 0, 0), body=(8, 0, 0), tail=(20, 0, 0),
                    ear_r=(30, 0, 0), ear_l=(30, 0, 0))),
        (0.6, guard(turn_p__=(0, 5, 0), leg_r=(-34, 0, 0), leg_l=(-34, 0, 0), foot_r=(14, 0, 0), foot_l=(14, 0, 0),
                    body=(10, 0, 0), tail=(6, 0, 0))),
        (0.8, guard(turn_p__=(0, 0, 0), leg_r=(12, 0, 0), leg_l=(12, 0, 0), foot_r=(-14, 0, 0), foot_l=(-14, 0, 0),
                    body=(14, 0, 0), tail=(-10, 0, 0))),
    ])


hop(walk)

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, guard(turn_p__=(0, 120, 0), leg_r=(34, 0, 0), leg_l=(34, 0, 0), joey_s__=0.01)),
    (0.55, guard(turn_p__=(0, 50, 0), leg_r=(-30, 0, 0), leg_l=(-30, 0, 0), ear_r=(30, 0, 0), ear_l=(30, 0, 0),
                 joey_s__=0.01)),
    (0.85, guard(turn_p__=(0, -5, 0), body_s__=(1.16, 0.82, 1.16), body=(14, 0, 0), leg_r=(10, 0, 0),
                 leg_l=(10, 0, 0), joey_s__=0.01)),
    (1.15, guard(body_s__=(0.96, 1.05, 0.96), joey_s__=0.01)),
    (1.35, guard(arm_r=(-84, 0, -6), fore_r=(-6, 0, 0), turn=(0, -16, 0), joey_s__=0.01)),
    (1.5, guard(joey_s__=0.01)),
    (1.65, guard(arm_l=(-84, 0, 6), fore_l=(-6, 0, 0), turn=(0, 16, 0), joey_s__=0.01)),
    (1.85, guard(joey_p__=(0, -8, 3), joey_s__=0.3)),
    (2.15, guard(joey_p__=(0, 3, 0), joey_s__=1.15, head=(20, 0, 0))),
    (2.4, guard(joey_s__=1)),
], "linear")

# right jab at 1.2, left at 1.6, uppercut down the middle at 2.2
jab = R.anim("jab", 3.0)
seq(jab, [
    (0.0, guard()),
    (0.7, guard(turn=(0, -30, 0), body=(-8, 0, 0), arm_r=(20, 0, 18), fore_r=(-128, 0, -10), head=(0, 26, 0))),
    (1.05, guard(turn=(0, -36, 0), body=(-10, 0, 0), arm_r=(30, 0, 22), fore_r=(-130, 0, -10), head=(0, 30, 0))),
    (1.2, guard(turn=(0, 20, 0), body=(16, 0, 0), arm_r=(-86, 0, -6), fore_r=(-6, 0, 0), head=(-6, -16, 0))),
    (1.4, guard(turn=(0, 34, 0), body=(-4, 0, 0), arm_l=(26, 0, -20), fore_l=(-128, 0, 10), head=(0, -30, 0))),
    (1.6, guard(turn=(0, -20, 0), body=(16, 0, 0), arm_l=(-86, 0, 6), fore_l=(-6, 0, 0), head=(-6, 16, 0))),
    (1.95, guard(body=(30, 0, 0), turn_p__=(0, -5, 0), arm_r=(34, 0, 4), fore_r=(-40, 0, 0), head=(-20, 0, 0),
                 leg_r=(-10, 0, 0), leg_l=(-10, 0, 0))),
    (2.2, guard(body=(-18, 0, 0), turn_p__=(0, 10, 0), arm_r=(-150, 0, -10), fore_r=(-16, 0, 0), jaw=(30, 0, 0),
                head=(-10, 0, 0))),
    (2.55, guard(body=(-6, 0, 0), arm_r=(-118, 0, -6), fore_r=(-40, 0, 0))),
    (3.0, guard()),
], "linear")
jab.cues.append({"at": 1.2, "name": "pow", "x": -1, "y": 2.4, "z": -2})
jab.cues.append({"at": 1.6, "name": "pow", "x": 1, "y": 2.4, "z": -2})
jab.cues.append({"at": 2.2, "name": "pow", "x": 0, "y": 3, "z": -2})

# two big bounds: off at 0.6, down at 1.2; off at 2.0, down at 2.6
leap = R.anim("leap", 3.4)
crouch = guard(body=(24, 0, 0), turn_p__=(0, -6, 0), leg_r=(14, 0, 0), leg_l=(14, 0, 0), foot_r=(-18, 0, 0),
               foot_l=(-18, 0, 0), tail=(-18, 0, 0), ear_r=(34, 0, 0), ear_l=(34, 0, 0), head=(-18, 0, 0))
fly = guard(body=(2, 0, 0), leg_r=(42, 0, 0), leg_l=(42, 0, 0), foot_r=(26, 0, 0), foot_l=(26, 0, 0), tail=(22, 0, 0),
            ear_r=(44, 0, 0), ear_l=(44, 0, 0), arm_r=(-150, 0, 14), arm_l=(-150, 0, -14), fore_r=(-20, 0, 0),
            fore_l=(-20, 0, 0), jaw=(24, 0, 0))
land = guard(body=(20, 0, 0), body_s__=(1.14, 0.84, 1.14), turn_p__=(0, -4, 0), leg_r=(-6, 0, 0), leg_l=(-6, 0, 0),
             arm_r=(-20, 0, 50), arm_l=(-20, 0, -50), tail=(-14, 0, 0), jaw=(30, 0, 0))
seq(leap, [(0.0, guard()), (0.45, crouch), (0.6, crouch), (0.8, fly), (1.0, fly), (1.2, land), (1.55, guard()),
           (1.85, crouch), (2.0, crouch), (2.2, fly), (2.4, fly), (2.6, land), (2.95, guard()), (3.4, guard())],
    "linear")
leap.cues.append({"at": 1.2, "name": "boom", "x": 0, "y": 0.2, "z": 0})
leap.cues.append({"at": 2.6, "name": "boom", "x": 0, "y": 0.2, "z": 0})

# rocks back on her tail and kicks at 1.2, then whips the tail round at 2.2
kick = R.anim("kick", 3.0)
seq(kick, [
    (0.0, guard()),
    (0.7, guard(body=(-20, 0, 0), leg_r=(-34, 0, 0), leg_l=(-34, 0, 0), tail=(-20, 0, 0), head=(16, 0, 0))),
    (0.95, guard(body=(-28, 0, 0), turn_p__=(0, 8, 4), leg_r=(-48, 0, 0), leg_l=(-48, 0, 0), shin_r=(-20, 0, 0),
                 shin_l=(-20, 0, 0), tail=(-24, 0, 0), head=(22, 0, 0))),
    (1.2, guard(body=(-46, 0, 0), turn_p__=(0, 12, -6), leg_r=(-102, 0, 0), leg_l=(-102, 0, 0), shin_r=(34, 0, 0),
                shin_l=(34, 0, 0), foot_r=(24, 0, 0), foot_l=(24, 0, 0), tail=(-34, 0, 0), head=(38, 0, 0),
                jaw=(30, 0, 0))),
    (1.5, guard(body=(-8, 0, 0))),
    (1.9, guard(turn=(0, -70, 0), body=(20, 0, 0), tail=(10, -40, 0), tail2=(0, -30, 0), tail3=(0, -24, 0))),
    (2.2, guard(turn=(0, 150, 0), body=(28, 0, 0), turn_p__=(0, -4, 0), tail=(-12, 20, 0), tail2=(-8, 30, 0),
                tail3=(-4, 30, 0), head=(-20, -30, 0))),
    (2.5, guard(turn=(0, 290, 0), body=(20, 0, 0), tail=(0, 10, 0))),
    (3.0, guard(turn=(0, 360, 0))),
], "linear")
kick.cues.append({"at": 1.2, "name": "kick", "x": 0, "y": 1.4, "z": -2.6})
kick.cues.append({"at": 2.2, "name": "sweep", "x": 0, "y": 0.3, "z": 2})

channel = R.anim("channel", 0.8, loop="loop")
show = []
for k in range(9):
    a = TAU * k / 8
    r, l = max(0.0, math.sin(a)), max(0.0, -math.sin(a))
    show.append((0.8 * k / 8, guard(arm_r=(-28 - 60 * r, 0, 6), fore_r=(-100 + 90 * r, 0, -18),
                                    arm_l=(-28 - 60 * l, 0, -6), fore_l=(-100 + 90 * l, 0, 18),
                                    body=(8, 0, 0), turn=(0, 16 * math.sin(a), 0), head=(0, -12 * math.sin(a), 0),
                                    turn_p__=(0, 3 * abs(math.sin(a)), 0), jaw=(14, 0, 0))))
seq(channel, show)

blast = R.anim("blast", 1.6)
seq(blast, [
    (0.0, guard()),
    (0.55, guard(body=(-20, 0, 0), arm_r=(-176, 0, 8), arm_l=(-176, 0, -8), fore_r=(-10, 0, 0),
                 fore_l=(-10, 0, 0), turn_p__=(0, 14, 0), leg_r=(30, 0, 0), leg_l=(30, 0, 0), head=(-20, 0, 0))),
    (1.0, guard(body=(42, 0, 0), arm_r=(-66, 0, -4), arm_l=(-66, 0, 4), fore_r=(-6, 0, 0), fore_l=(-6, 0, 0),
                turn_p__=(0, -6, 0), body_s__=(1.12, 0.86, 1.12), head=(-30, 0, 0), jaw=(40, 0, 0))),
    (1.6, guard()),
])

stunned = R.anim("stunned", 1.6, loop="loop")
slump = {"turn@p": (0, -10, 0), "leg_r": (-46, 14, 0), "leg_l": (-46, -14, 0), "shin_r": (30, 0, 0),
         "shin_l": (30, 0, 0), "foot_r": (16, 0, 0), "foot_l": (16, 0, 0), "arm_r": (-6, 0, 22),
         "arm_l": (-6, 0, -22), "fore_r": (-20, 0, 0), "fore_l": (-20, 0, 0), "jaw": (26, 0, 0),
         "eyes@s": (1, 0.28, 1), "ear_r": (20, 0, -30), "ear_l": (20, 0, 30), "tail": (-14, 0, 0)}
seq(stunned, [
    (0.0, dict(slump, **{"head": (10, 0, 16), "body": (6, 0, 7)})),
    (0.4, dict(slump, **{"head": (18, 18, 0), "body": (10, 0, 0)})),
    (0.8, dict(slump, **{"head": (10, 0, -16), "body": (6, 0, -7)})),
    (1.2, dict(slump, **{"head": (2, -18, 0), "body": (2, 0, 0)})),
    (1.6, dict(slump, **{"head": (10, 0, 16), "body": (6, 0, 7)})),
])
circle_stars(stunned)

death = R.anim("death", 2.6, loop="hold")
flat = {"turn": (-90, 0, 0), "turn@p": (0, 13, -34), "arm_r": (-30, 0, 66), "arm_l": (-30, 0, -66),
        "fore_r": (-20, 0, 0), "fore_l": (-20, 0, 0), "leg_r": (-30, 0, 14), "leg_l": (-24, 0, -14),
        "head": (20, 0, 14), "tail": (60, 0, 0), "tail2": (20, 0, 0), "eyes@s": (1, 0.07, 1), "jaw": (20, 0, 0),
        "joey@p": (0, 2, -2), "joey": (70, 0, 0), "ear_r": (0, 0, -22), "ear_l": (0, 0, 22)}
seq(death, [
    (0.0, guard()),
    (0.4, guard(head=(-24, 0, 0), jaw=(40, 0, 0), turn_p__=(0, 9, 0), body=(-12, 0, 0))),
    (0.9, guard(body=(6, 0, 12), head=(12, 0, 18), eyes_s__=(1, 0.4, 1))),
    (1.6, flat),
    (1.85, dict(flat, **{"turn@p": (0, 16, -34)})),
    (2.1, flat),
    (2.6, flat),
])

R.hide_unused(("dizzy",))

SHOTS = {"spawn": [0.3, 0.85, 1.35, 2.4], "idle": [0, 0.5, 1.0, 1.5], "walk": [0, 0.2, 0.4, 0.6],
         "jab": [1.05, 1.2, 1.6, 2.2], "leap": [0.6, 0.9, 1.2, 2.6], "kick": [0.95, 1.2, 1.9, 2.2],
         "channel": [0, 0.2, 0.4, 0.6], "blast": [0.55, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.4, 0.9, 1.6, 2.6]}

if __name__ == "__main__":
    finish(R, (5, 7, 2), SHOTS, (0, 42, 4), 54, yaw=32, pitch=14)
