#!/usr/bin/env python3
"""Captain Pebblepaws: a sea captain otter who never lets go of a clam (cc_fl_otter).

Front is -Z. About 4.5 blocks tall. Times match SailorOtter.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
os.environ["ME_OUT"] = "fluffy/me_attacks"

from me_jail_kit import SIDES, TAU, finish, gait, hitbox_and_shadow, new_rig, seq, side_box, wave, bob  # noqa: E402
from gen_cc_fl_kit import blob, circle_stars, dizzy, eye, pulse, spin  # noqa: E402

R = new_rig("cc_fl_otter")

# ---------------------------------------------------------------- body
R.bone("body", (0, 14, 1), "turn")
blob(R, "body", (0, 28, 1), (13.5, 17, 11.5), "otter")
blob(R, "body", (0, 37, 0), (11.5, 11, 10), "otter")
blob(R, "body", (0, 27, -6), (10, 15, 7), "cream")
# a sailor's neckerchief
R.box("body", (-9, 42.5, -11.8), (9, 45.5, -8), "navy_felt")
R.box("body", (-4.5, 38, -13.4), (0, 43, -11.6), "white_felt", rot=("z", 22.5))
R.box("body", (0, 38, -13.45), (4.5, 43, -11.65), "white_felt", rot=("z", -22.5))
R.box("body", (-1.6, 40.6, -14), (1.6, 44, -11.8), "red_felt")

# ---------------------------------------------------------------- head
R.bone("head", (0, 45, -1), "body")
blob(R, "head", (0, 55, -2), (13, 10.5, 11), "otter")
blob(R, "head", (0, 50.5, -11), (8.5, 5.4, 5), "cream")
R.box("head", (-2.8, 52.6, -17.8), (2.8, 55.8, -15), "nose")
R.box("head", (-1.4, 55, -18.1), (0, 55.8, -17.8), "lamp_white")
R.box("head", (-0.6, 49.4, -16.6), (0.6, 52.8, -15.8), "otter_dark")
R.box("head", (-4, 49.0, -16.4), (4, 50.0, -15.6), "otter_dark")
R.bone("jaw", (0, 48, -9), "head")
R.box("jaw", (-3.4, 45.2, -14.6), (3.4, 48.6, -8), "cream")
R.box("jaw", (-2.6, 48.2, -14.2), (2.6, 49.0, -9), "mouth")
R.box("jaw", (-1.6, 48.4, -14.4), (1.6, 49.4, -13.6), "tooth")
R.bone("eyes", (0, 58, -12), "head")
for s, side in SIDES:
    eye(R, "eyes", 6.2 * s, 58.4, -14.2, w=5, h=5.6)
    side_box(R, "head", s, 3.6, 9.4, 62.2, 63.6, -13.4, -11, "otter_dark", rot=("z", -22.5 * s))
    side_box(R, "head", s, 7, 10, 47.6, 50.4, -14.6, -13.4, "pink")
    ear = "ear_" + side
    R.bone(ear, (11 * s, 62, 0), "head")
    side_box(R, ear, s, 10, 15, 59.5, 65.5, -2.5, 2.5, "otter_dark")
    side_box(R, ear, s, 11.2, 13.8, 60.7, 63.7, -3.1, -2.4, "pink")
    whisk = "whisk_" + side
    R.bone(whisk, (7.5 * s, 51, -14.5), "head")
    for k, turn in enumerate((22.5, 0, -22.5)):
        side_box(R, whisk, s, 7.6, 17.5, 50.6 + (1 - k) * 1.6, 51.2 + (1 - k) * 1.6, -14.9, -14.3, "white_felt",
                 rot=("z", turn * s), origin=(7.6 * s, 51, -14.6))
# the captain's cap
R.bone("hat", (0, 63.5, -1), "head")
R.box("hat", (-9, 63.2, -10), (9, 66.4, 7), "navy_felt")
R.box("hat", (-8.6, 66.2, -9.6), (8.6, 68.4, 6.6), "white_felt")
R.box("hat", (-10.5, 68.2, -11.4), (10.5, 71.6, 8.4), "white_felt")
R.box("hat", (-9, 71.4, -10), (9, 72.8, 7), "white_felt")
R.box("hat", (-7.5, 62.6, -14.6), (7.5, 64, -9.6), "black_felt", rot=("x", 22.5), origin=(0, 63.5, -10))
R.box("hat", (-0.6, 64, -10.8), (0.6, 68, -10), "pk_gold")
R.box("hat", (-2, 66.6, -11.0), (2, 67.6, -10.1), "pk_gold")
R.box("hat", (-2.6, 64, -11.05), (2.6, 65, -10.15), "pk_gold")
R.box("hat", (-3, 64.6, -11.1), (-2, 65.8, -10.2), "pk_gold")
R.box("hat", (2, 64.6, -11.1), (3, 65.8, -10.2), "pk_gold")

# ---------------------------------------------------------------- arms
for s, side in SIDES:
    arm, paw = "arm_" + side, "paw_" + side
    R.bone(arm, (12.5 * s, 39, -2), "body")
    side_box(R, arm, s, 11.5, 17, 28, 41.5, -5, 2, "otter")
    R.bone(paw, (14 * s, 29, -1.5), arm)
    side_box(R, paw, s, 11.8, 16.4, 22, 30, -4.5, 1.4, "otter")
    side_box(R, paw, s, 11.2, 17, 18.6, 22.6, -6, 2.4, "otter_dark")
    for k in range(3):
        side_box(R, paw, s, 11.4 + k * 1.9, 12.8 + k * 1.9, 17, 19, -6.2, -4.2, "otter_dark")

# ---------------------------------------------------------------- the clam
R.bone("clam", (0, 24, -17), "body")
R.box("clam", (-10.5, 20, -20.6), (10.5, 24, -13), "shell")
R.box("clam", (-8, 18.6, -19.6), (8, 20.4, -14), "shell_dark")
R.box("clam", (-9, 23.6, -20), (9, 24.6, -13.6), "shell_in")
R.cbox("clam", (0, 24.8, -17), (4.4, 4.4, 4.4), "lamp_white", rot=("y", 45))
R.bone("clam_lid", (0, 24.4, -13), "clam")
R.box("clam_lid", (-10.5, 24.4, -20.8), (10.5, 27.6, -13), "shell")
R.box("clam_lid", (-8, 27.4, -19.8), (8, 29.4, -14), "shell")
R.box("clam_lid", (-3.4, 29.2, -18.4), (3.4, 30.6, -14.4), "shell_dark")
for x in (-7.2, -1.2, 4.8):
    R.box("clam_lid", (x, 24.6, -21.3), (x + 2.4, 28.4, -20.6), "shell_dark")

# ---------------------------------------------------------------- tail
R.bone("tail", (0, 16, 10), "body")
R.box("tail", (-6.5, 9, 8), (6.5, 19, 20), "otter")
R.bone("tail2", (0, 12, 19), "tail")
R.box("tail2", (-5.5, 6, 18), (5.5, 14, 31), "otter")
R.bone("tail3", (0, 8, 30), "tail2")
R.box("tail3", (-7.5, 4, 29), (7.5, 9, 41), "otter_dark")
R.box("tail3", (-5.5, 4.4, 40), (5.5, 8.4, 45), "otter_dark")

# ---------------------------------------------------------------- legs
for s, side in SIDES:
    leg = "leg_" + side
    R.bone(leg, (8 * s, 16, 1), "turn")
    side_box(R, leg, s, 4, 13, 8, 19, -4, 7, "otter")
    side_box(R, leg, s, 5.5, 11.5, 2, 9, -3, 4, "otter")
    side_box(R, leg, s, 3.6, 13.4, 0, 3, -13, 4, "otter_dark")
    for k in range(3):
        side_box(R, leg, s, 4 + k * 3.4, 6 + k * 3.4, 0, 2, -15.4, -13, "otter_dark")

# ---------------------------------------------------------------- pebbles it juggles
R.bone("pebble", (0, 76, -18), "root")
for i in range(3):
    name = "pebble_%d" % i
    R.bone(name, (0, 76, -18), "pebble")
    blob(R, name, (0, 76, -18), (4.2, 3.6, 4.2), "pebble" if i % 2 == 0 else "pebble_dark")

dizzy(R, 82, radius=14)
hitbox_and_shadow(R, 30, 68, 56, 40)

# ---------------------------------------------------------------- animations
HOLD = {"arm_r": (-34, 0, -20), "arm_l": (-34, 0, 20), "paw_r": (-14, 0, -12), "paw_l": (-14, 0, 12)}
STRETCH = {"arm_r@p": (0, 10, 0), "arm_l@p": (0, 10, 0), "arm_r@s": (1, 1.35, 1), "arm_l@s": (1, 1.35, 1)}
UP = dict(STRETCH, **{"arm_r": (-172, 0, 3), "arm_l": (-172, 0, -3), "paw_r": (0, 0, 0), "paw_l": (0, 0, 0),
                      "clam@p": (0, 57, 15)})

idle = R.anim("idle", 3.0, loop="loop", override=False)
pulse(idle, "body", (0.015, 0.02, 0.015))
wave(idle, "head", (3, 14, 5), rate=1, phase=0.2)
wave(idle, "tail", (0, 14, 0), rate=1)
wave(idle, "tail2", (0, 16, 0), rate=1, phase=0.12)
wave(idle, "tail3", (0, 18, 0), rate=1, phase=0.24)
wave(idle, "whisk_r", (0, 0, 8), rate=4)
wave(idle, "whisk_l", (0, 0, -8), rate=4)
wave(idle, "clam_lid", (7, 0, 0), rate=2, base=(7, 0, 0))
for s, side in SIDES:
    wave(idle, "arm_" + side, (6, 0, 0), rate=2, phase=0.0 if s > 0 else 0.5, base=HOLD["arm_" + side])
    idle.key("paw_" + side, "rotation", 0, HOLD["paw_" + side], "linear")
seq(idle, [(0.0, {"eyes@s": 1}), (2.2, {"eyes@s": 1}), (2.3, {"eyes@s": (1, 0.08, 1)}), (2.42, {"eyes@s": 1}),
           (3.0, {"eyes@s": 1})], "linear")

walk = R.anim("walk", 1.0, loop="loop", override=False)
gait(walk, [("leg_r", None, 0.0), ("leg_l", None, 0.5)], swing=30)
wave(walk, "body", (2, 6, 7), rate=1, base=(8, 0, 0))
bob(walk, "body", 1.8, rate=2)
wave(walk, "head", (4, -6, -5), rate=1)
wave(walk, "tail", (0, 24, 0), rate=1, phase=0.25)
wave(walk, "tail2", (0, 24, 0), rate=1, phase=0.4)
for s, side in SIDES:
    wave(walk, "arm_" + side, (10, 0, 0), rate=2, base=HOLD["arm_" + side])
    walk.key("paw_" + side, "rotation", 0, HOLD["paw_" + side], "linear")

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, dict(UP, **{"turn@p": (0, -84, 0), "tail": (30, 0, 0)})),
    (0.5, dict(UP, **{"turn@p": (0, -38, 0)})),
    (0.95, dict(UP, **{"turn@p": (0, 16, 0), "leg_r": (20, 0, 0), "leg_l": (20, 0, 0)})),
    (1.3, dict(HOLD, **{"turn@p": (0, 0, 0), "body@s": (1.14, 0.84, 1.14), "head": (12, 0, 0)})),
    (1.65, dict(HOLD, **{"body@s": (0.96, 1.06, 0.96), "head": (-14, 0, 10), "jaw": (30, 0, 0),
                         "clam_lid": (40, 0, 0)})),
    (2.4, dict(HOLD)),
])
spawn.keys("turn", "rotation", [(0.0, (0, -360, 0)), (0.5, (0, -190, 0)), (0.95, (0, -40, 0)), (1.3, (0, 0, 0))])

# belly slide: the hit is from 1.2 to 2.0
FLAT = {"turn": (86, 0, 0), "turn@p": (0, 14, 30), "head": (-66, 0, 0), "arm_r": (36, 0, 26),
        "arm_l": (36, 0, -26), "tail": (-18, 0, 0), "tail2": (-10, 0, 0), "leg_r": (16, 0, 4), "leg_l": (16, 0, -4),
        "clam@p": (0, 0, 0)}
slide = R.anim("slide", 3.0)
seq(slide, [
    (0.0, dict(HOLD)),
    (0.45, dict(HOLD, **{"turn": (-18, 0, 0), "turn@p": (0, -2, 6), "head": (8, 0, 0), "tail": (20, 0, 0)})),
    (0.8, dict(HOLD, **{"turn": (-24, 0, 0), "turn@p": (0, -3, 8), "body@s": (1.08, 0.92, 1.08),
                        "jaw": (28, 0, 0)})),
    (1.2, FLAT),
    (1.6, dict(FLAT, **{"turn": (88, 0, 6), "tail2": (-26, 0, 0), "tail3": (-20, 0, 0), "jaw": (36, 0, 0)})),
    (2.0, dict(FLAT, **{"turn": (86, 0, -6)})),
    (2.45, dict(HOLD, **{"turn": (30, 0, 0), "turn@p": (0, 8, 10), "head": (-20, 0, 0)})),
    (3.0, dict(HOLD)),
])
slide.cues.append({"at": 1.2, "name": "splash", "x": 0, "y": 0.4, "z": 0})

# two tail slaps: 1.2 and 2.2
slap = R.anim("slap", 3.0)
cocked = dict(HOLD, **{"turn": (0, 180, 0), "body": (22, 0, 0), "tail": (58, 0, 0), "tail2": (30, 0, 0),
                       "tail3": (24, 0, 0), "head": (-20, 44, 0)})
down = dict(HOLD, **{"turn": (0, 180, 0), "body": (-10, 0, 0), "tail": (-8, 0, 0), "tail2": (-2, 0, 0),
                     "tail3": (6, 0, 0), "head": (6, 44, 0), "body@s": (1.08, 0.9, 1.08)})
seq(slap, [
    (0.0, dict(HOLD, **{"turn": (0, 0, 0)})),
    (0.55, dict(HOLD, **{"turn": (0, 180, 0), "head": (0, 30, 0), "turn@p": (0, 6, 0)})),
    (0.95, cocked),
    (1.08, cocked),
    (1.2, down),
    (1.45, down),
    (1.9, cocked),
    (2.08, cocked),
    (2.2, down),
    (2.5, dict(HOLD, **{"turn": (0, 180, 0)})),
    (3.0, dict(HOLD, **{"turn": (0, 360, 0)})),
], "linear")
slap.cues.append({"at": 1.2, "name": "slap", "x": 0, "y": 0.2, "z": -2})

# juggling: pebbles leave its paws at 1.0, 1.6 and 2.2
juggle = R.anim("juggle", 3.2)
toss_low = {"arm_r": (-92, 0, -6), "arm_l": (-92, 0, 6), "paw_r": (-18, 0, -6), "paw_l": (-18, 0, 6)}
toss_high = {"arm_r": (-128, 0, -6), "arm_l": (-128, 0, 6)}
poses = [(0.0, dict(HOLD)), (0.3, dict(toss_low, **{"head": (-18, 0, 0)}))]
for k in range(5):
    t = 0.45 + k * 0.5
    poses.append((t, dict(toss_high if k % 2 == 0 else toss_low,
                          **{"arm_r": (-128 if k % 2 == 0 else -84, 0, -6),
                             "arm_l": (-84 if k % 2 == 0 else -128, 0, 6),
                             "head": (-22, 16 if k % 2 == 0 else -16, 0), "jaw": (18, 0, 0),
                             "body": (0, 0, 5 if k % 2 == 0 else -5), "clam@p": (0, 0, 0)})))
poses += [(2.8, dict(toss_low)), (3.2, dict(HOLD))]
seq(juggle, poses)
for i in range(3):
    name = "pebble_%d" % i
    leave = 1.0 + 0.6 * i

    def loop(t, i=i):
        a = TAU * (t / 1.1 + i / 3.0)
        return (15 * math.sin(a), 9 * math.cos(a), 0)

    juggle.bake(name, "position", loop, t0=0.2, t1=leave, dt=0.05)
    last = loop(leave)
    juggle.key(name, "position", leave + 0.3, (last[0] * 1.6, last[1] + 34, -34), "linear")
    juggle.keys(name, "scale", [(0.0, (0, 0, 0)), (0.2, (0, 0, 0)), (0.35, (1, 1, 1)), (leave + 0.2, (1, 1, 1)),
                                (leave + 0.3, (0, 0, 0))], "linear")

# a clam lobbed overarm: it leaves at 0.5
toss = R.anim("toss", 1.0)
seq(toss, [
    (0.0, dict(HOLD)),
    (0.3, dict(STRETCH, **{"arm_r": (-194, 0, 0), "arm_l": (-194, 0, 0), "clam@p": (0, 52, 24), "body": (-14, 0, 0),
                           "head": (-10, 0, 0)})),
    (0.5, {"arm_r": (-108, 0, -4), "arm_l": (-108, 0, 4), "clam@p": (0, 30, -18), "body": (16, 0, 0),
           "jaw": (30, 0, 0), "clam_lid": (30, 0, 0)}),
    (0.7, {"arm_r": (-46, 0, 0), "arm_l": (-46, 0, 0), "clam@p": (0, 4, -6), "body": (8, 0, 0)}),
    (1.0, dict(HOLD)),
])

channel = R.anim("channel", 1.2, loop="loop")
show = []
for k in range(9):
    a = TAU * k / 8
    show.append((1.2 * k / 8, dict(UP, **{"body": (-4, 0, 6 * math.sin(a)), "head": (-12, 14 * math.sin(a), 0),
                                           "clam_lid": (34 + 24 * math.sin(a * 2), 0, 0), "jaw": (22, 0, 0),
                                           "tail": (0, 20 * math.sin(a), 0), "turn@p": (0, abs(3 * math.sin(a)), 0)})))
seq(channel, show)

blast = R.anim("blast", 1.6)
seq(blast, [
    (0.0, dict(UP)),
    (0.55, dict(UP, **{"body": (-18, 0, 0), "turn@p": (0, 8, 0), "head": (-16, 0, 0), "clam_lid": (60, 0, 0)})),
    (1.0, {"arm_r": (-52, 0, -18), "arm_l": (-52, 0, 18), "clam@p": (0, -10, -6), "body": (30, 0, 0),
           "body@s": (1.12, 0.86, 1.12), "head": (10, 0, 0), "jaw": (44, 0, 0), "clam_lid": (70, 0, 0)}),
    (1.6, dict(HOLD)),
])

stunned = R.anim("stunned", 1.6, loop="loop")
slump = {"turn@p": (0, -9, 0), "leg_r": (-82, 18, 0), "leg_l": (-82, -18, 0), "leg_r@p": (0, -7, 0),
         "leg_l@p": (0, -7, 0), "arm_r": (-12, 0, 22), "arm_l": (-12, 0, -22), "clam@p": (0, -6, -2),
         "clam_lid": (64, 0, 0), "tail": (-6, 30, 0), "tail2": (0, 24, 0), "jaw": (24, 0, 0),
         "eyes@s": (1, 0.28, 1)}
seq(stunned, [
    (0.0, dict(slump, **{"head": (10, 0, 17), "body": (6, 0, 7)})),
    (0.4, dict(slump, **{"head": (18, 16, 0), "body": (10, 0, 0)})),
    (0.8, dict(slump, **{"head": (10, 0, -17), "body": (6, 0, -7)})),
    (1.2, dict(slump, **{"head": (2, -16, 0), "body": (2, 0, 0)})),
    (1.6, dict(slump, **{"head": (10, 0, 17), "body": (6, 0, 7)})),
])
circle_stars(stunned)

# it rolls onto its back and floats off to sleep, clam on its tummy
death = R.anim("death", 2.4, loop="hold")
floating = {"turn": (-90, 0, 0), "turn@p": (0, 14, -30), "head": (44, 0, 10), "arm_r": (-52, 0, -26),
            "arm_l": (-52, 0, 26), "paw_r": (-20, 0, -14), "paw_l": (-20, 0, 14), "clam@p": (0, 2, -2),
            "tail": (56, 0, 0), "tail2": (16, 0, 0), "eyes@s": (1, 0.07, 1), "leg_r": (-22, 0, 8),
            "leg_l": (-14, 0, -8)}
seq(death, [
    (0.0, dict(HOLD)),
    (0.4, dict(HOLD, **{"head": (-22, 0, 0), "jaw": (36, 0, 0), "turn@p": (0, 8, 0), "body": (-10, 0, 0)})),
    (1.0, dict(HOLD, **{"turn": (-40, 0, 0), "turn@p": (0, 20, -12), "eyes@s": (1, 0.4, 1)})),
    (1.6, floating),
    (2.0, dict(floating, **{"turn@p": (0, 17, -30), "body@s": (1.04, 1.06, 1.04)})),
    (2.4, floating),
])

R.hide_unused(("dizzy", "pebble_"))

SHOTS = {"spawn": [0.3, 0.95, 1.3, 2.4], "idle": [0, 0.75, 1.5, 2.25], "walk": [0, 0.25, 0.5, 0.75],
         "slide": [0.8, 1.2, 1.6, 2.45], "slap": [0.55, 1.0, 1.2, 2.2], "juggle": [0.45, 0.95, 1.6, 2.3],
         "toss": [0.3, 0.5, 0.7], "channel": [0, 0.3, 0.6, 0.9], "blast": [0.55, 1.0], "stunned": [0, 0.4, 0.8],
         "death": [0.4, 1.0, 1.6, 2.4]}

if __name__ == "__main__":
    finish(R, (6, 6, 2), SHOTS, (0, 36, 0), 48, yaw=32, pitch=14)
