#!/usr/bin/env python3
"""Snoozy Marmalade: a very sleepy sloth in a nightcap (cc_fl_sloth).

Front is -Z. About 4.5 blocks tall. Times match SleepySloth.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
os.environ["ME_OUT"] = "fluffy/me_attacks"

from me_jail_kit import SIDES, TAU, finish, gait, hitbox_and_shadow, new_rig, seq, side_box, wave, bob  # noqa: E402
from gen_cc_fl_kit import blob, circle_stars, dizzy, eye, puff, pulse  # noqa: E402

R = new_rig("cc_fl_sloth")

# ---------------------------------------------------------------- body
R.bone("body", (0, 14, 2), "turn")
blob(R, "body", (0, 27, 2), (14.5, 16, 12.5), "sloth")
blob(R, "body", (0, 37, 2), (12, 10, 11), "sloth")
blob(R, "body", (0, 26, -7), (10, 12, 6.4), "sloth_face")
# moss growing on its back
for x, y, z, w in ((-7, 36, 11.4, 9), (3, 30, 13, 8), (-3, 22, 12.4, 7), (8, 40, 9, 6)):
    R.box("body", (x - w / 2, y - 3, z), (x + w / 2, y + 3, z + 2.4), "moss")
    R.cbox("body", (x + 1, y + 2, z + 1.6), (3, 3, 3), "moss", rot=("z", 45))
R.box("body", (6, 42, 9), (6.8, 47, 9.8), "moss")
R.cbox("body", (6.4, 48, 9.4), (3.4, 3.4, 1.6), "pink", rot=("z", 45))

# ---------------------------------------------------------------- head
R.bone("head", (0, 44, -1), "body")
blob(R, "head", (0, 54, -2), (13, 11, 11), "sloth")
blob(R, "head", (0, 52.5, -9.4), (11, 8.6, 4.4), "sloth_face")
for s, side in SIDES:
    side_box(R, "head", s, 2.2, 11.8, 52.4, 57.6, -14.4, -13, "sloth_dark", rot=("z", -22.5 * s))
    side_box(R, "head", s, 6.6, 9.6, 46.6, 49.4, -14.2, -13.2, "pink")
R.box("head", (-3, 50.6, -16.4), (3, 53.8, -13.4), "nose")
R.box("head", (-1.6, 52.8, -16.7), (-0.2, 53.6, -16.4), "lamp_white")
R.box("head", (-0.6, 48.4, -14.4), (0.6, 50.8, -13.6), "sloth_dark")
R.bone("jaw", (0, 48.4, -10), "head")
R.box("jaw", (-4.6, 45, -14), (4.6, 48.4, -8), "sloth_face")
R.box("jaw", (-3.8, 48, -13.9), (3.8, 49, -9), "mouth")
R.box("jaw", (-2.4, 48.2, -13.4), (2.4, 49.3, -9.4), "tongue")
for s, side in SIDES:
    side_box(R, "head", s, 3.2, 6.6, 48.4, 49.6, -14.3, -13.4, "sloth_dark", rot=("z", 22.5 * s))
R.bone("eyes", (0, 55.4, -14), "head")
for s, side in SIDES:
    eye(R, "eyes", 6 * s, 55, -15.6, w=4.6, h=5, lid="sloth_dark")

# ---------------------------------------------------------------- nightcap
R.bone("cap", (0, 63, -1), "head")
R.box("cap", (-10, 62, -10.6), (10, 65.4, 8), "white_felt")
R.box("cap", (-8.6, 65, -9), (8.6, 69, 6.4), "purple_felt")
R.box("cap", (-6.4, 68.6, -6.6), (6.4, 72, 4.6), "purple_felt")
R.bone("cap2", (3, 71, -1), "cap", rotation=(0, 0, -45))
R.box("cap2", (-0.5, 70, -4.4), (6.5, 78, 2.4), "purple_felt")
R.bone("cap3", (3, 78, -1), "cap2", rotation=(0, 0, -45))
R.box("cap3", (0.6, 77, -3.2), (5.4, 85, 1.2), "purple_felt")
puff(R, "cap3", (3, 87.4, -1), 3.8)
for x, y in ((-6, 66.8), (1, 70), (4, 66.6)):
    R.cbox("cap", (x, y, -9.3), (2.4, 2.4, 0.8), "goldstar", rot=("z", 45))

# ---------------------------------------------------------------- long arms
for s, side in SIDES:
    arm, fore = "arm_" + side, "fore_" + side
    R.bone(arm, (13 * s, 40, 0), "body")
    side_box(R, arm, s, 11.6, 19, 24, 43, -4, 4, "sloth")
    R.bone(fore, (16 * s, 25, 0), arm)
    side_box(R, fore, s, 12.6, 18.4, 9, 27, -3.4, 3.2, "sloth")
    side_box(R, fore, s, 12.2, 18.8, 6, 11, -4, 3.6, "sloth_dark")
    for k in range(3):
        x0 = 12.4 + k * 2.3
        side_box(R, fore, s, x0, x0 + 1.6, 1.6, 7, -3.4, -1.6, "claw")
        side_box(R, fore, s, x0 + 0.1, x0 + 1.5, 0.4, 2.2, -6.4, -2.6, "claw")

# ---------------------------------------------------------------- legs
for s, side in SIDES:
    leg = "leg_" + side
    R.bone(leg, (8 * s, 15, 2), "turn")
    side_box(R, leg, s, 4, 13, 4, 17, -3, 7, "sloth")
    side_box(R, leg, s, 3.6, 13.4, 0, 5, -7, 6, "sloth_dark")
    for k in range(3):
        side_box(R, leg, s, 4.4 + k * 3.1, 6 + k * 3.1, 0, 2, -11, -7, "claw")

# ---------------------------------------------------------------- the pillow it throws
R.bone("pillow", (0, 38, -24), "body")
R.box("pillow", (-11, 31, -28), (11, 45, -20), "white_felt")
R.box("pillow", (-9, 32.6, -29.2), (9, 43.4, -18.8), "white_felt")
for x, y in ((-11, 31), (11, 31), (-11, 45), (11, 45)):
    R.cbox("pillow", (x, y, -24), (3.4, 3.4, 3), "sky", rot=("z", 45))
R.cbox("pillow", (0, 38, -29.6), (5, 5, 0.8), "goldstar", rot=("z", 45))

dizzy(R, 80, radius=17)
hitbox_and_shadow(R, 34, 70, 54, 46)

# ---------------------------------------------------------------- animations
HANG = {"arm_r": (-6, 0, 8), "arm_l": (-6, 0, -8), "fore_r": (-10, 0, -4), "fore_l": (-10, 0, 4)}

idle = R.anim("idle", 4.0, loop="loop", override=False)
pulse(idle, "body", (0.025, 0.035, 0.025), rate=1)
for s, side in SIDES:
    wave(idle, "arm_" + side, (3, 0, 3 * s), rate=1, phase=0.1, base=HANG["arm_" + side])
    idle.key("fore_" + side, "rotation", 0, HANG["fore_" + side], "linear")
seq(idle, [(0.0, {"head": (0, 0, 0), "eyes@s": (1, 0.6, 1)}), (1.6, {"head": (20, 0, 12), "eyes@s": (1, 0.1, 1),
                                                                     "cap2": (0, 0, -14)}),
           (2.4, {"head": (28, 0, 16), "eyes@s": (1, 0.08, 1), "cap2": (0, 0, -18)}),
           (2.6, {"head": (-12, 0, -4), "eyes@s": 1.2, "cap2": (0, 0, 22)}),
           (3.0, {"head": (0, 0, 0), "eyes@s": (1, 0.8, 1), "cap2": (0, 0, -8)}),
           (4.0, {"head": (0, 0, 0), "eyes@s": (1, 0.6, 1)})])

walk = R.anim("walk", 1.6, loop="loop", override=False)
gait(walk, [("leg_r", None, 0.0), ("leg_l", None, 0.5)], swing=20)
for s, side in SIDES:
    wave(walk, "arm_" + side, (30, 0, 0), rate=1, phase=0.5 if s > 0 else 0.0, base=(-8, 0, 10 * s))
    wave(walk, "fore_" + side, (16, 0, 0), rate=1, phase=0.75 if s > 0 else 0.25, base=(-24, 0, -4 * s))
wave(walk, "body", (3, 6, 6), rate=1, base=(12, 0, 0))
bob(walk, "body", 1.6, rate=2)
wave(walk, "head", (4, -4, -7), rate=1, phase=0.1, base=(-8, 0, 0))
wave(walk, "cap2", (0, 0, 14), rate=2)

spawn = R.anim("spawn", 2.8)
ball = {"turn@p": (0, -9, 0), "body": (44, 0, 0), "head": (46, 0, 10), "arm_r": (-62, 0, -22),
        "arm_l": (-62, 0, 22), "fore_r": (-54, 0, 0), "fore_l": (-54, 0, 0), "leg_r": (-70, 14, 0),
        "leg_l": (-70, -14, 0), "eyes@s": (1, 0.06, 1), "body@s": (1.08, 0.9, 1.08), "pillow@s": 0}
seq(spawn, [
    (0.0, ball),
    (0.7, dict(ball, **{"body@s": (1.12, 0.94, 1.12)})),
    (1.3, {"body": (-8, 0, 0), "head": (-10, 0, 0), "eyes@s": (1, 0.3, 1), "pillow@s": 0}),
    (1.7, {"arm_r": (-176, 0, -22), "arm_l": (-176, 0, 22), "fore_r": (-8, 0, -14), "fore_l": (-8, 0, 14),
           "body": (-16, 0, 0), "head": (-28, 0, 0), "jaw": (52, 0, 0), "eyes@s": (1, 0.06, 1),
           "turn@p": (0, 3, 0), "pillow@s": 0}),
    (2.2, {"arm_r": (-164, 0, -40), "arm_l": (-164, 0, 40), "body": (-12, 0, 0), "head": (-18, 0, 0),
           "jaw": (44, 0, 0), "eyes@s": (1, 0.06, 1), "pillow@s": 0}),
    (2.8, dict(HANG, **{"eyes@s": (1, 0.6, 1), "pillow@s": 0})),
])
spawn.cues.append({"at": 1.6, "name": "yawn", "x": 0, "y": 3.2, "z": -0.5})

# a high swipe at 1.2 (duck it) and a low one at 2.2 (jump it)
swipe = R.anim("swipe", 3.2)
seq(swipe, [
    (0.0, dict(HANG, **{"pillow@s": 0})),
    (0.7, {"turn": (0, -70, 0), "arm_r": (-90, 0, 92), "fore_r": (0, 0, 10), "arm_l": (-20, 0, -24),
           "body": (-6, 0, 6), "head": (0, 56, 0), "eyes@s": 1, "pillow@s": 0}),
    (1.05, {"turn": (0, -84, 0), "arm_r": (-94, 0, 100), "fore_r": (0, 0, 14), "arm_l": (-20, 0, -30),
            "body": (-8, 0, 8), "head": (-4, 66, 0), "jaw": (24, 0, 0), "pillow@s": 0}),
    (1.2, {"turn": (0, 0, 0), "arm_r": (-98, 0, 60), "arm_l": (-20, 0, -50), "head": (-4, 0, 0),
           "jaw": (34, 0, 0), "pillow@s": 0}),
    (1.45, {"turn": (0, 80, 0), "arm_r": (-92, 0, 20), "arm_l": (-24, 0, -60), "head": (-4, -54, 0),
            "pillow@s": 0}),
    (1.9, {"turn": (0, 92, 0), "body": (34, 0, 0), "turn@p": (0, -5, 0), "arm_l": (-34, 0, -70),
           "fore_l": (-6, 0, -10), "arm_r": (-30, 0, 20), "head": (-26, -56, 0), "pillow@s": 0}),
    (2.2, {"turn": (0, 0, 0), "body": (44, 0, 0), "turn@p": (0, -8, 0), "arm_l": (-66, 0, -42),
           "fore_l": (-4, 0, 0), "arm_r": (-30, 0, 24), "head": (-34, 0, 0), "jaw": (30, 0, 0),
           "leg_r": (-12, 0, 8), "leg_l": (-12, 0, -8), "pillow@s": 0}),
    (2.45, {"turn": (0, -84, 0), "body": (42, 0, 0), "turn@p": (0, -8, 0), "arm_l": (-70, 0, -10),
            "arm_r": (-30, 0, 30), "head": (-30, 50, 0), "pillow@s": 0}),
    (3.2, dict(HANG, **{"turn": (0, 0, 0), "eyes@s": (1, 0.6, 1), "pillow@s": 0})),
])
swipe.cues.append({"at": 1.2, "name": "whoosh", "x": 0, "y": 2.4, "z": -2})
swipe.cues.append({"at": 2.2, "name": "drag", "x": 0, "y": 0.3, "z": -2})

# a huge yawn that sucks you in (0.8 to 2.4), then the mouth snaps shut at 2.6
yawn = R.anim("yawn", 3.6)
gape = {"arm_r": (-166, 0, -46), "arm_l": (-166, 0, 46), "fore_r": (-30, 0, -24), "fore_l": (-30, 0, 24),
        "body": (-14, 0, 0), "head": (-24, 0, 0), "jaw": (58, 0, 0), "jaw@s": (1.5, 1.3, 1.1),
        "eyes@s": (1, 0.05, 1), "body@s": (1.1, 1.06, 1.14), "pillow@s": 0}
seq(yawn, [
    (0.0, dict(HANG, **{"jaw@s": 1, "body@s": 1, "pillow@s": 0})),
    (0.8, gape),
    (1.4, dict(gape, **{"body": (-18, 0, 4), "body@s": (1.16, 1.08, 1.2)})),
    (2.0, dict(gape, **{"body": (-18, 0, -4), "body@s": (1.2, 1.1, 1.24)})),
    (2.4, gape),
    (2.6, {"arm_r": (-92, 0, -20), "arm_l": (-92, 0, 20), "body": (26, 0, 0), "head": (-8, 0, 0),
           "jaw@s": 1, "body@s": (1.04, 0.92, 1.04), "eyes@s": (1, 0.3, 1), "pillow@s": 0}),
    (3.0, dict(HANG, **{"body": (10, 0, 0), "jaw@s": 1, "body@s": 1, "pillow@s": 0})),
    (3.6, dict(HANG, **{"jaw@s": 1, "body@s": 1, "pillow@s": 0})),
], "linear")
yawn.cues.append({"at": 0.8, "name": "yawn", "x": 0, "y": 3.2, "z": -0.8})

# it flings a pillow at 1.2
dream = R.anim("dream", 3.0)
grab = {"arm_r": (-82, 0, -18), "arm_l": (-82, 0, 18), "fore_r": (-14, 0, -8), "fore_l": (-14, 0, 8)}
seq(dream, [
    (0.0, dict(HANG, **{"pillow@s": 0})),
    (0.35, dict(grab, **{"pillow@s": 1, "head": (8, 0, 0)})),
    (0.85, {"arm_r": (-186, 0, -6), "arm_l": (-186, 0, 6), "pillow@p": (0, 46, 30), "pillow@s": 1,
            "body": (-18, 0, 0), "head": (-10, 0, 0), "jaw": (20, 0, 0)}),
    (1.2, {"arm_r": (-96, 0, -4), "arm_l": (-96, 0, 4), "pillow@p": (0, 8, -18), "pillow@s": 1,
           "body": (22, 0, 0), "head": (-10, 0, 0), "jaw": (40, 0, 0)}),
    (1.3, {"arm_r": (-70, 0, -4), "arm_l": (-70, 0, 4), "pillow@p": (0, 0, -46), "pillow@s": 0,
           "body": (20, 0, 0), "head": (-6, 0, 0)}),
    (1.8, {"arm_r": (-150, 0, -40), "arm_l": (-20, 0, -10), "body": (-6, 0, 6), "head": (-8, 20, 10),
           "jaw": (30, 0, 0), "pillow@s": 0}),
    (2.3, {"arm_l": (-150, 0, 40), "arm_r": (-20, 0, 10), "body": (-6, 0, -6), "head": (-8, -20, -10),
           "jaw": (30, 0, 0), "pillow@s": 0}),
    (3.0, dict(HANG, **{"pillow@s": 0})),
])
dream.cues.append({"at": 1.2, "name": "fling", "x": 0, "y": 2.6, "z": -2})

channel = R.anim("channel", 2.0, loop="loop")
show = []
for k in range(9):
    a = TAU * k / 8
    show.append((2.0 * k / 8, {"arm_r": (-108 + 22 * math.sin(a * 2), 0, 26 + 20 * math.sin(a)),
                               "arm_l": (-108 - 22 * math.sin(a * 2), 0, -26 + 20 * math.sin(a)),
                               "fore_r": (-40, 0, 0), "fore_l": (-40, 0, 0), "body": (0, 0, 8 * math.sin(a)),
                               "head": (6, 10 * math.sin(a), 12 * math.sin(a)), "eyes@s": (1, 0.12, 1),
                               "jaw": (16 + 10 * math.sin(a * 2), 0, 0), "cap2": (0, 0, 20 * math.sin(a)),
                               "pillow@s": 0}))
seq(channel, show)

blast = R.anim("blast", 1.6)
seq(blast, [
    (0.0, {"arm_r": (-108, 0, 26), "arm_l": (-108, 0, -26), "pillow@s": 0}),
    (0.6, {"arm_r": (-70, 0, -36), "arm_l": (-70, 0, 36), "fore_r": (-70, 0, 0), "fore_l": (-70, 0, 0),
           "body": (30, 0, 0), "head": (24, 0, 0), "body@s": (1.1, 0.86, 1.1), "eyes@s": (1, 0.06, 1),
           "pillow@s": 0}),
    (1.0, {"arm_r": (-130, 0, -100), "arm_l": (-130, 0, 100), "fore_r": (0, 0, -20), "fore_l": (0, 0, 20),
           "body": (-20, 0, 0), "head": (-26, 0, 0), "jaw": (58, 0, 0), "body@s": (0.94, 1.1, 0.94),
           "turn@p": (0, 6, 0), "eyes@s": 1.4, "pillow@s": 0}),
    (1.6, dict(HANG, **{"eyes@s": (1, 0.6, 1), "pillow@s": 0})),
])

stunned = R.anim("stunned", 2.0, loop="loop")
slump = {"turn@p": (0, -9, 0), "leg_r": (-82, 20, 0), "leg_l": (-82, -20, 0), "leg_r@p": (0, -6, 0),
         "leg_l@p": (0, -6, 0), "arm_r": (-8, 0, 36), "arm_l": (-8, 0, -36), "fore_r": (-26, 0, 0),
         "fore_l": (-26, 0, 0), "jaw": (28, 0, 0), "eyes@s": (1, 0.24, 1), "pillow@s": 0}
seq(stunned, [
    (0.0, dict(slump, **{"head": (10, 0, 18), "body": (6, 0, 7), "cap2": (0, 0, 16)})),
    (0.5, dict(slump, **{"head": (18, 16, 0), "body": (10, 0, 0), "cap2": (0, 0, 0)})),
    (1.0, dict(slump, **{"head": (10, 0, -18), "body": (6, 0, -7), "cap2": (0, 0, -16)})),
    (1.5, dict(slump, **{"head": (2, -16, 0), "body": (2, 0, 0), "cap2": (0, 0, 0)})),
    (2.0, dict(slump, **{"head": (10, 0, 18), "body": (6, 0, 7), "cap2": (0, 0, 16)})),
])
circle_stars(stunned)

death = R.anim("death", 2.8, loop="hold")
seq(death, [
    (0.0, dict(HANG, **{"pillow@s": 0})),
    (0.6, {"arm_r": (-170, 0, -30), "arm_l": (-170, 0, 30), "body": (-14, 0, 0), "head": (-24, 0, 0),
           "jaw": (54, 0, 0), "eyes@s": (1, 0.08, 1), "pillow@s": 0}),
    (1.3, {"body": (16, 0, 10), "head": (18, 0, 16), "eyes@s": (1, 0.2, 1), "arm_r": (-20, 0, 14),
           "arm_l": (-20, 0, -14), "pillow@s": 0}),
    (2.0, dict(ball, **{"body": (36, 0, 22), "head": (34, 0, 30), "pillow@s": 1, "pillow@p": (13, -30, -2)})),
    (2.4, dict(ball, **{"body": (36, 0, 22), "head": (34, 0, 30), "body@s": (1.13, 0.94, 1.13), "pillow@s": 1,
                        "pillow@p": (13, -30, -2)})),
    (2.8, dict(ball, **{"body": (36, 0, 22), "head": (34, 0, 30), "pillow@s": 1, "pillow@p": (13, -30, -2)})),
])

R.hide_unused(("dizzy", "pillow"))

SHOTS = {"spawn": [0, 1.3, 1.7, 2.8], "idle": [0, 1.6, 2.6, 3.0], "walk": [0, 0.4, 0.8, 1.2],
         "swipe": [0.7, 1.2, 1.9, 2.2], "yawn": [0.8, 2.0, 2.6, 3.0], "dream": [0.35, 0.85, 1.2, 2.3],
         "channel": [0, 0.5, 1.0, 1.5], "blast": [0.6, 1.0], "stunned": [0, 0.5, 1.0], "death": [0.6, 1.3, 2.0, 2.8]}

if __name__ == "__main__":
    finish(R, (6, 7, 2), SHOTS, (0, 40, 0), 50, yaw=32, pitch=14)
