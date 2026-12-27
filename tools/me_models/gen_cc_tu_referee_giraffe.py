#!/usr/bin/env python3
"""Stretch, the Referee Giraffe: nothing on the sports field gets past that neck (cc_tu_referee_giraffe).

Front is -Z. About 6.5 blocks tall. Times match StretchGiraffe.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "tutorial"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import SIDES, TAU, finish, gait, hitbox_and_shadow, new_rig, octa, seq, wave, bob  # noqa: E402
import gen_cc_tu_kit as tu  # noqa: E402

R = new_rig("cc_tu_referee_giraffe")

# ---------------------------------------------------------------- long legs, two joints each
for name, x, z in (("fr", 7.5, -9), ("fl", -7.5, -9), ("br", 7.5, 14), ("bl", -7.5, 14)):
    leg, low = "leg_" + name, "shin_" + name
    R.bone(leg, (x, 40, z), "turn")
    R.box(leg, (x - 3.8, 21, z - 3.8), (x + 3.8, 45, z + 3.8), "giraffe")
    R.bone(low, (x, 22, z), leg)
    R.box(low, (x - 2.8, 4, z - 2.8), (x + 2.8, 23, z + 2.8), "giraffe")
    R.box(low, (x - 3.3, 19.5, z - 3.3), (x + 3.3, 24, z + 3.3), "giraffe_belly")
    R.box(low, (x - 3.8, 0, z - 4.6), (x + 3.8, 5, z + 3.6), "hoof")

# ---------------------------------------------------------------- body in a striped shirt
R.bone("body", (0, 42, 2), "turn")
tu.blob(R, "body", (0, 45, 3), (11, 11, 18), "giraffe", pinch=0.74)
tu.blob(R, "body", (0, 45.6, -5), (11.8, 11.6, 11), "ref", pinch=0.76)
R.box("body", (-8, 33.6, -8), (8, 37, 14), "giraffe_belly")
R.box("body", (-12.2, 40, -12), (12.2, 41.4, 3), "black")                  # waistband of the shirt
R.box("body", (5.5, 45, -16.6), (9.5, 50, -15.6), "goldstar")              # badge
R.bone("tail", (0, 50, 20), "body", rotation=(-20, 0, 0))
R.box("tail", (-1.1, 30, 19.4), (1.1, 51, 21.6), "giraffe")
R.box("tail", (-2.4, 23, 18.6), (2.4, 31, 22.4), "snail_belly")
R.box("tail", (-1.6, 20, 19.2), (1.6, 24, 21.8), "satchel_dark")

# ---------------------------------------------------------------- the neck
R.bone("neck_0", (0, 49, -10), "body", rotation=(-22, 0, 0))
R.box("neck_0", (-5.6, 46, -15.6), (5.6, 73, -4.4), "giraffe")
R.box("neck_0", (-6.4, 46, -16.4), (6.4, 55, -3.6), "ref")
R.box("neck_0", (-6.8, 54, -16.8), (6.8, 56.4, -3.2), "black")            # collar
for y in (58, 63, 68):
    R.box("neck_0", (-1.2, y, -5), (1.2, y + 3.6, -2), "satchel_dark")    # mane
R.bone("neck_1", (0, 71, -10), "neck_0")
R.box("neck_1", (-4.8, 70, -14.8), (4.8, 95, -5.2), "giraffe")
for y in (73, 78, 83, 88):
    R.box("neck_1", (-1.2, y, -5.8), (1.2, y + 3.6, -2.6), "satchel_dark")

# ---------------------------------------------------------------- head, cap and whistle
R.bone("head", (0, 93, -10), "neck_1", rotation=(22, 0, 0))
tu.blob(R, "head", (0, 98, -12), (8.5, 8, 9), "giraffe", pinch=0.78)
R.box("head", (-6, 91, -30), (6, 99, -17), "giraffe")
R.box("head", (-6.4, 90.4, -32), (6.4, 97, -26), "giraffe_belly")
for s, side in SIDES:
    R.box("head", (2.2 * s, 95, -32.5), (4.2 * s, 96.6, -31.6), "mouth")
    tu.eye(R, "head", 4.6 * s, 101, -22.4, w=5.4, h=6, look=-0.4 * s)
    R.box("head", (2 * s, 103.6, -23.8), (7.4 * s, 104.8, -22), "black")     # heavy lashes
    R.box("head", (6.8 * s, 104.4, -23.4), (8.6 * s, 106.4, -22.2), "black")
    R.box("head", (3.6 * s, 105, -10), (5.4 * s, 113, -8), "giraffe")       # ossicones
    R.box("head", (3 * s, 112.4, -10.6), (6 * s, 115.6, -7.4), "satchel_dark")
    ear = "ear_" + side
    R.bone(ear, (8 * s, 102, -9), "head", rotation=(0, 0, -28 * s))
    R.box(ear, (7.4 * s, 100.4, -10.4), (16 * s, 104.4, -7.4), "giraffe")
    R.box(ear, (9 * s, 101.2, -10.8), (14.6 * s, 103.4, -10.2), "pink")
R.bone("cap", (0, 105, -14), "head")
R.box("cap", (-6.6, 104.4, -19), (6.6, 109, -6), "black")
R.box("cap", (-6.8, 105.8, -19.2), (6.8, 107, -5.8), "white_felt")
R.box("cap", (-5.4, 104.4, -27), (5.4, 105.8, -18.6), "black")
R.bone("whistle", (0, 92, -31), "head")
R.box("whistle", (-2.4, 89.4, -37), (2.4, 93.2, -31), "iron")
R.box("whistle", (-1.4, 93, -34), (1.4, 94.2, -32), "iron_dark")
R.box("whistle", (2.2, 90, -36), (4.4, 92.6, -33), "iron")
R.box("whistle", (-0.5, 84, -30.6), (0.5, 90, -29.6), "red")
R.bone("tweet", (0, 91, -38), "head")                                        # sound bursts
for x, y, w in ((-7, 94, 5), (7, 94, 5), (0, 98, 2), (-8, 87, 4), (8, 87, 4)):
    R.box("tweet", (x - w / 2, y - 0.8, -40), (x + w / 2, y + 0.8, -38.6), "goldstar")

# ---------------------------------------------------------------- the card it keeps in its sock
R.bone("card", (7.5, 6, -13), "shin_fr")
R.box("card", (3.5, 0, -15.4), (11.5, 12, -14), "redlamp")

tu.dizzy(R, 118, 17, -30)
hitbox_and_shadow(R, 36, 64, 56, 48)

# ---------------------------------------------------------------- animations
idle =R.anim("idle", 3.2, loop="loop", override=False)
wave(idle, "neck_0", (3, 0, 4))
wave(idle, "neck_1", (-2, 0, 5), phase=-0.12)
wave(idle, "head", (4, 9, -6), phase=-0.24)
wave(idle, "tail", (6, 0, 16), rate=2)
wave(idle, "ear_r", (0, 0, 14), rate=3)
wave(idle, "ear_l", (0, 0, -14), rate=3, phase=0.3)
bob(idle, "body", 0.7, rate=2)

walk = R.anim("walk", 1.2, loop="loop", override=False)
gait(walk, [("leg_fr", "shin_fr", 0.0), ("leg_bl", "shin_bl", 0.05), ("leg_fl", "shin_fl", 0.5),
            ("leg_br", "shin_br", 0.55)], swing=24, knee=28)
bob(walk, "body", 1.4, rate=2)
wave(walk, "neck_0", (7, 0, 0), rate=2)
wave(walk, "head", (-6, 0, 0), rate=2, phase=0.15)
wave(walk, "tail", (8, 0, 20))

fold = {"body@p": (0, -30, 0), "leg_fr": (-84, 0, 0), "leg_fl": (-84, 0, 0), "shin_fr": (150, 0, 0),
        "shin_fl": (150, 0, 0), "leg_br": (84, 0, 0), "leg_bl": (84, 0, 0), "shin_br": (-150, 0, 0),
        "shin_bl": (-150, 0, 0), "leg_fr@p": (0, -30, 0), "leg_fl@p": (0, -30, 0), "leg_br@p": (0, -30, 0),
        "leg_bl@p": (0, -30, 0)}
spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, dict(fold, **{"neck_0": (118, 0, 0), "neck_1": (20, 0, 0), "head": (-60, 0, 0)})),
    (0.8, dict(fold, **{"neck_0": (108, 0, 0), "neck_1": (10, 0, 0), "head": (-54, 0, 0), "ear_r": (0, 0, 20)})),
    (1.5, {"neck_0": (60, 0, 0), "neck_1": (-30, 0, 0), "head": (-10, 0, 0)}),
    (1.9, {"neck_0": (-16, 0, 0), "neck_1": (6, 0, 0), "head": (16, 0, 0)}),
    (2.4, {}),
])

# the neck goes down and right across the front
neck = R.anim("neck", 2.8)
reach = {"neck_0": (92, 0, 0), "neck_1": (-2, 0, 0), "head": (-84, 0, 0), "body": (6, 0, 0),
         "leg_fr": (0, 0, 10), "leg_fl": (0, 0, -10)}
seq(neck, [
    (0.0, {}),
    (0.5, {"neck_0": (-22, 0, 0), "head": (-10, 0, 0)}),
    (1.05, reach),
    (2.05, reach),
    (2.45, {"neck_0": (20, 0, 0), "head": (-10, 0, 0)}),
    (2.8, {}),
])
for t, a in ((0.0, 0), (0.55, -60), (1.0, -90), (1.2, -90), (1.4, -45), (1.6, 0), (1.8, 45), (2.0, 90),
             (2.3, 74), (2.8, 0)):
    neck.key("turn", "rotation", t, (0, a, 0), "linear")

stomp = R.anim("stomp", 2.6)
rear = {"body": (-16, 0, 0), "body@p": (0, 7, 0), "leg_fr": (-56, 0, 0), "leg_fl": (-40, 0, 0),
        "shin_fr": (84, 0, 0), "shin_fl": (64, 0, 0), "leg_fr@p": (0, 12, 0), "leg_fl@p": (0, 12, 0),
        "neck_0": (-10, 0, 0), "head": (14, 0, 0)}
slam = {"body": (7, 0, 0), "body@p": (0, -3, 0), "neck_0": (24, 0, 0), "head": (-6, 0, 0), "leg_fr": (-8, 0, 6),
        "leg_fl": (-8, 0, -6)}
seq(stomp, [(0.0, {}), (0.45, {"neck_0": (14, 0, 0)}), (0.95, rear), (1.2, slam), (1.45, {}), (1.75, rear),
            (2.0, slam), (2.6, {})])

# a great long blast: freeze!
blow = R.anim("whistle", 2.8)
seq(blow, [
    (0.0, {}),
    (0.6, {"neck_0": (30, 0, 0), "neck_1": (10, 0, 0), "head": (-20, 0, 0)}),
    (1.1, {"neck_0": (-20, 0, 0), "neck_1": (-8, 0, 0), "head": (-12, 0, 0), "leg_fr": (-38, 0, 0),
           "shin_fr": (70, 0, 0)}),
    (1.3, {"neck_0": (-4, 0, 0), "head": (12, 0, 0), "ear_r": (0, 0, 30), "ear_l": (0, 0, -30),
           "leg_fr": (-38, 0, 0), "shin_fr": (70, 0, 0)}),
    (2.2, {"neck_0": (-4, 0, 0), "head": (12, 0, 0), "ear_r": (0, 0, 30), "ear_l": (0, 0, -30),
           "leg_fr": (-38, 0, 0), "shin_fr": (70, 0, 0)}),
    (2.8, {}),
])

# a flick of the hoof and the red card is away
card = R.anim("card", 2.4)
seq(card, [
    (0.0, {}),
    (0.55, {"leg_fr": (-20, 0, 6), "shin_fr": (100, 0, 0), "neck_0": (34, 0, 0), "head": (-20, 0, 0),
            "body": (0, 0, -3)}),
    (0.95, {"leg_fr": (-96, 0, 12), "shin_fr": (10, 0, 0), "neck_0": (-10, 0, 0), "head": (10, 0, 0),
            "body": (-6, 0, -5)}),
    (1.2, {"leg_fr": (-62, 0, 4), "shin_fr": (6, 0, 0), "neck_0": (28, 0, 0), "head": (-10, 0, 0),
           "body": (6, 0, 0)}),
    (1.7, {"leg_fr": (-30, 0, 4), "neck_0": (10, 0, 0)}),
    (2.4, {}),
])
card.key("card", "scale", 0, (0, 0, 0), "step")
card.key("card", "scale", 0.5, (1, 1, 1), "step")
card.key("card", "scale", 1.2, (1, 1, 1), "linear")
card.key("card", "scale", 1.34, (0, 0, 0), "linear")

watch = R.anim("channel", 2.0, loop="loop")
seq(watch, [
    (0.0, {"neck_0": (30, 0, 0), "head": (-18, -30, 0)}),
    (0.5, {"neck_0": (34, 0, -10), "head": (-14, -12, 0), "leg_fr": (-22, 0, 0), "shin_fr": (44, 0, 0)}),
    (1.0, {"neck_0": (30, 0, 0), "head": (-18, 30, 0)}),
    (1.5, {"neck_0": (34, 0, 10), "head": (-14, 12, 0), "leg_fr": (-22, 0, 0), "shin_fr": (44, 0, 0)}),
    (2.0, {"neck_0": (30, 0, 0), "head": (-18, -30, 0)}),
])

blast = R.anim("blast", 1.8)
seq(blast, [
    (0.0, {}),
    (0.6, {"neck_0": (44, 0, 0), "neck_1": (26, 0, 0), "head": (-34, 0, 0), "body": (6, 0, 0),
           "body@p": (0, -3, 0)}),
    (1.05, {"neck_0": (-32, 0, 0), "neck_1": (-14, 0, 0), "head": (14, 0, 0), "body": (-20, 0, 0),
            "body@p": (0, 9, 0), "leg_fr": (-60, 0, 16), "leg_fl": (-60, 0, -16), "shin_fr": (70, 0, 0),
            "shin_fl": (70, 0, 0), "leg_fr@p": (0, 15, 0), "leg_fl@p": (0, 15, 0), "cap@p": (0, 14, 0),
            "ear_r": (0, 0, 40), "ear_l": (0, 0, -40)}),
    (1.3, {"neck_0": (10, 0, 0), "body": (6, 0, 0), "body@p": (0, -3, 0), "cap@p": (0, 6, 0)}),
    (1.8, {}),
])

# its neck gives up and ties itself in a droop
stunned = R.anim("stunned", 2.4, loop="loop")
droop = {"body@p": (0, -6, 0), "leg_fr": (0, 0, 16), "leg_fl": (0, 0, -16), "leg_br": (0, 0, 16),
         "leg_bl": (0, 0, -16), "leg_fr@p": (0, -6, 0), "leg_fl@p": (0, -6, 0), "leg_br@p": (0, -6, 0),
         "leg_bl@p": (0, -6, 0), "cap": (0, 0, 24), "ear_r": (0, 0, -26), "ear_l": (0, 0, 26)}
seq(stunned, [
    (0.0, dict(droop, **{"neck_0": (80, 0, 14), "neck_1": (38, 0, 0), "head": (-96, 0, 10)})),
    (0.6, dict(droop, **{"neck_0": (84, 0, 0), "neck_1": (34, 0, 8), "head": (-96, 14, 0)})),
    (1.2, dict(droop, **{"neck_0": (80, 0, -14), "neck_1": (38, 0, 0), "head": (-96, 0, -10)})),
    (1.8, dict(droop, **{"neck_0": (84, 0, 0), "neck_1": (34, 0, -8), "head": (-96, -14, 0)})),
    (2.4, dict(droop, **{"neck_0": (80, 0, 14), "neck_1": (38, 0, 0), "head": (-96, 0, 10)})),
])
tu.circle_stars(stunned)
for t in (0.0, 2.4):
    stunned.key("dizzy", "position", t, (0, -68, -18), "linear")          # round the drooping head

death =R.anim("death", 2.6, loop="hold")
splay = {"body@p": (0, -26, 0), "leg_fr": (-20, 0, 58), "leg_fl": (-20, 0, -58), "leg_br": (20, 0, 58),
         "leg_bl": (20, 0, -58), "leg_fr@p": (0, -22, 0), "leg_fl@p": (0, -22, 0), "leg_br@p": (0, -22, 0),
         "leg_bl@p": (0, -22, 0), "shin_fr": (0, 0, 20), "shin_fl": (0, 0, -20), "shin_br": (0, 0, 20),
         "shin_bl": (0, 0, -20)}
seq(death, [
    (0.0, {}),
    (0.45, {"neck_0": (-26, 0, 0), "neck_1": (-12, 0, 0), "head": (20, 0, 0), "cap@p": (0, 16, 0),
            "body@p": (0, 3, 0)}),
    (1.1, dict(splay, **{"neck_0": (-30, 0, 0), "neck_1": (-10, 0, 0), "head": (26, 0, 0), "cap@p": (8, 10, 0)})),
    (1.7, dict(splay, **{"neck_0": (84, 0, 0), "neck_1": (22, 0, 0), "head": (-80, 0, 0), "cap@p": (18, -50, -14),
                         "cap": (0, 0, 40)})),
    (1.95, dict(splay, **{"neck_0": (72, 0, 0), "neck_1": (16, 0, 0), "head": (-70, 0, 0),
                          "cap@p": (20, -70, -16), "cap": (0, 0, 70)})),
    (2.6, dict(splay, **{"neck_0": (90, 0, 4), "neck_1": (20, 0, 8), "head": (-82, 0, 20),
                         "cap@p": (22, -84, -18), "cap": (0, 0, 90)})),
])

for a in R.anims:
    if ("card", "scale") not in a.channels:
        a.key("card", "scale", 0, (0, 0, 0), "step")
    if a.name == "whistle":
        a.key("tweet", "scale", 0, (0, 0, 0), "step")
        for k, t in enumerate((1.3, 1.5, 1.7, 1.9, 2.1)):
            a.key("tweet", "scale", t, (1.3, 1.3, 1.3) if k % 2 == 0 else (0.7, 0.7, 0.7), "step")
        a.key("tweet", "scale", 2.25, (0, 0, 0), "step")
    elif a.name == "blast":
        a.key("tweet", "scale", 0, (0, 0, 0), "step")
        a.key("tweet", "scale", 1.0, (2.0, 2.0, 2.0), "step")
        a.key("tweet", "scale", 1.4, (0, 0, 0), "step")
    else:
        a.key("tweet", "scale", 0, (0, 0, 0), "step")

R.hide_unused(("dizzy",))

SHOTS = {"spawn": [0, 0.8, 1.5, 1.9, 2.4], "idle": [0, 0.8, 1.6], "walk": [0, 0.3, 0.6, 0.9],
         "neck": [0.5, 1.2, 1.6, 2.0], "stomp": [0.95, 1.2, 2.0], "whistle": [0.6, 1.3, 1.9],
         "card": [0.55, 0.95, 1.2], "channel": [0, 0.5, 1.0], "blast": [0.6, 1.05, 1.3], "stunned": [0, 0.6, 1.2],
         "death": [0.45, 1.1, 1.7, 2.6]}

if __name__ == "__main__":
    finish(R, (9, 8, 1.5), SHOTS, (0, 56, -12), 68, yaw=55, pitch=10)
