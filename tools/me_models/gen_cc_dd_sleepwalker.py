#!/usr/bin/env python3
"""The Sleepwalker: a giant in a faded nightgown and a long nightcap, eyes shut, mouth open, arms out
ahead and a candle in its fist (cc_dd_sleepwalker).

Front is -Z. About six blocks tall. Times match Sleepwalker.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_dd_kit import (SIDES, bob, done, gait, hitbox_and_shadow, merge, new_rig, octa, seq,  # noqa: E402
                           shake, side_box, wave)

R = new_rig("cc_dd_sleepwalker")

# ---------------------------------------------------------------- bare shins and slippers
for s, side in SIDES:
    leg, shin = "leg_" + side, "shin_" + side
    R.bone(leg, (7 * s, 34, 0), "turn")
    side_box(R, leg, s, 3.4, 11.4, 18, 34, -4, 4.6, "dd_skin")
    R.bone(shin, (7.4 * s, 19, 0), leg)
    side_box(R, shin, s, 4, 10.8, 4, 20, -3, 3.8, "dd_skin")
    side_box(R, shin, s, 3, 12, 0, 6, -10, 6, "dd_uniform")
    side_box(R, shin, s, 3.6, 11.4, 5.6, 7.4, -3.8, 4.6, "dd_linen")
    octa(R, shin, (7.5 * s, 5.4, -11), 3.0, 2.4, "dd_linen")

# ---------------------------------------------------------------- the nightgown
R.bone("body", (0, 40, 0), "turn")
R.box("body", (-13, 40, -8), (13, 66, 9), "dd_gown")
R.box("body", (-16, 58, -7), (16, 70, 8), "dd_gown")
R.box("body", (-7, 66, -8.6), (7, 70.6, -6), "dd_linen")                       # collar
for y in (47, 54, 61):
    R.box("body", (-1.2, y, -9.2), (1.2, y + 2.4, -7.8), "dd_brass")
R.bone("skirt", (0, 41, 0), "body")
R.box("skirt", (-15, 26, -10), (15, 42, 11), "dd_gown")
R.box("skirt", (-17, 17, -11.6), (17, 28, 12.6), "dd_gown")
R.box("skirt", (-17.6, 15.6, -12.2), (17.6, 18.4, 13.2), "dd_gown_dark")
R.bone("hem", (0, 18, 0), "skirt")
for x in (-17, -8.6, -0.2, 8.2):
    R.box("hem", (x, 11.6, -11.8), (x + 7, 16.6, -10.4), "dd_gown_dark")
    R.box("hem", (x + 1.4, 11.6, 11.4), (x + 8.4, 16.6, 12.8), "dd_gown_dark")

# ---------------------------------------------------------------- the sleeping head
R.bone("neck", (0, 69, 0), "body")
R.box("neck", (-4.4, 68, -4), (4.4, 74, 4), "dd_skin_dark")
R.bone("head", (0, 73, 0), "neck")
R.box("head", (-9, 73, -9), (9, 90, 8), "dd_skin")
R.box("head", (-10, 77, -3), (-8.6, 84, 2), "dd_skin_dark")
R.box("head", (8.6, 77, -3), (10, 84, 2), "dd_skin_dark")
R.box("head", (-9.6, 74, 4), (9.6, 89, 9), "dd_hair")
R.box("head", (-2, 78, -11.6), (2, 83, -8.8), "dd_skin_dark")                  # nose
for s, side in SIDES:
    R.bone("lid_" + side, (4.6 * s, 84, -9), "head")
    side_box(R, "lid_" + side, s, 2, 7.4, 82.6, 85.4, -9.6, -8.8, "dd_skin_dark")
    side_box(R, "lid_" + side, s, 2.2, 7.2, 82, 83, -10, -9.2, "dd_hair")
    side_box(R, "head", s, 1.8, 8, 86, 87.6, -9.8, -8.8, "dd_hair", rot=("z", -22.5 * s))
    side_box(R, "head", s, 3, 8, 79, 80.4, -9.4, -8.8, "dd_pale_dark")
R.bone("jaw", (0, 78, -5), "head")
R.box("jaw", (-6, 72, -10), (6, 76.6, -3), "dd_skin")
R.box("jaw", (-4, 76.2, -9.6), (4, 77.4, -4), "black")
R.box("jaw", (-2.6, 75.4, -10.4), (-0.6, 76.8, -9.6), "dd_ivory")
R.bone("bubble", (4.6, 78, -11), "head")
octa(R, "bubble", (6, 77, -13), 3.0, 2.4, "dd_dream", axis="z")

# the nightcap, flopping in three lengths
R.bone("cap", (0, 89, 0), "head")
R.box("cap", (-10, 87, -10), (10, 91, 9.6), "dd_linen")
R.box("cap", (-8.4, 91, -8), (8.4, 98, 8), "dd_uniform")
R.bone("cap2", (0, 97, 2), "cap")
R.box("cap2", (-6, 95, -1), (6, 103, 10), "dd_uniform")
R.box("cap2", (-6.4, 98, 2), (6.4, 100, 8), "dd_linen")
R.bone("cap3", (0, 101, 8), "cap2")
R.box("cap3", (-4, 92, 8), (4, 102, 15), "dd_uniform")
R.box("cap3", (-2.6, 82, 12), (2.6, 93, 16), "dd_uniform")
octa(R, "cap3", (0, 80, 14), 4.6, 4.0, "dd_linen")

# ---------------------------------------------------------------- long arms
for s, side in SIDES:
    arm, fore, hand = "arm_" + side, "fore_" + side, "hand_" + side
    R.bone(arm, (18 * s, 66, 0), "body")
    side_box(R, arm, s, 14.6, 23, 48, 69, -5, 5.6, "dd_gown")
    side_box(R, arm, s, 14, 23.6, 46, 50, -5.6, 6.2, "dd_gown_dark")
    R.bone(fore, (19 * s, 48, 0), arm)
    side_box(R, fore, s, 15.6, 22, 29, 49, -3, 3.6, "dd_skin")
    R.bone(hand, (19 * s, 29, 0), fore)
    side_box(R, hand, s, 14.6, 23, 20, 30, -3.6, 3.6, "dd_skin")
    for k, x in enumerate((14.6, 17.4, 20.2)):
        side_box(R, hand, s, x, x + 2.4, 13 + (k % 2), 21, -3.6, -0.6, "dd_skin_dark")
    side_box(R, hand, s, 12.4, 15, 22, 28, -4.4, -1.6, "dd_skin_dark")

# the candlestick in the right fist
R.bone("candlestick", (19, 24, -4), "hand_r")
octa(R, "candlestick", (19, 21, -8), 6, 1.0, "dd_brass")
R.box("candlestick", (17.6, 17, -9.4), (20.4, 22, -6.6), "dd_brass")
R.box("candlestick", (16.8, 22, -10.2), (21.2, 36, -5.8), "dd_wax")
R.box("candlestick", (20.4, 28, -9), (22.4, 35, -7), "dd_wax")
R.box("candlestick", (18.6, 36, -8.4), (19.4, 37.6, -7.6), "black")
R.bone("flame", (19, 37, -8), "candlestick")
R.box("flame", (16.8, 37, -10.2), (21.2, 44, -5.8), "dd_gold", rot=("y", 45))
R.box("flame", (18, 43, -9), (20, 48, -7), "dd_moon")

hitbox_and_shadow(R, 40, 96, 82, 48)


def legs(bend=0.0, spread=0.0):
    return {"leg_r": (-bend, 0, spread), "leg_l": (-bend, 0, -spread), "shin_r": (bend * 2, 0, 0),
            "shin_l": (bend * 2, 0, 0)}


def drop(amount):
    return {"body@p": (0, -amount, 0), "leg_r@p": (0, -amount, 0), "leg_l@p": (0, -amount, 0)}


def arm(side, rx=0.0, ry=0.0, rz=0.0, elbow=0.0, wrist=0.0):
    s = 1 if side == "r" else -1
    return {"arm_" + side: (rx, ry * s, rz * s), "fore_" + side: (elbow, 0, 0), "hand_" + side: (wrist, 0, 0)}


# arms held out ahead, the candle kept upright
OUT = merge(arm("r", -72, 0, 4, -14, 24), arm("l", -84, 0, 4, -8, -8), {"candlestick": (62, 0, 0)})
DOWN = merge(arm("r", -14, 0, 12, -58, 10), arm("l", -6, 0, 10, -14), {"candlestick": (62, 0, 0)})
REST = merge(OUT, legs(), {"body": (0, 0, 0), "head": (14, 0, 12), "jaw": (10, 0, 0), "bubble@s": 0.6,
                           "flame@s": 1, "cap2": (10, 0, 0), "cap3": (14, 0, 0)})


def flicker(anim, rate=6):
    wave(anim, "flame", (0.12, 0.24, 0.12), rate=rate, base=(1, 1, 1), channel="scale", dt=0.05)


# ---------------------------------------------------------------- animations
idle = R.anim("idle", 4.0, loop="loop", override=False)
wave(idle, "body", (3, 0, 4), rate=1)
wave(idle, "head", (4, 0, 8), rate=1, phase=0.15, base=(14, 0, 8))
wave(idle, "jaw", (7, 0, 0), rate=2, base=(12, 0, 0))
wave(idle, "bubble", (0.45, 0.45, 0.45), rate=2, phase=-0.25, base=(0.75, 0.75, 0.75), channel="scale")
wave(idle, "cap2", (4, 0, 10), rate=1, phase=0.35, base=(10, 0, 0))
wave(idle, "cap3", (6, 0, 16), rate=1, phase=0.5, base=(14, 0, 0))
wave(idle, "arm_r", (4, 0, 0), rate=1, phase=0.3, base=(-72, 0, 4))
wave(idle, "arm_l", (7, 0, 0), rate=1, base=(-84, 0, -4))
wave(idle, "skirt", (2, 0, 3), rate=1, phase=0.4)
flicker(idle, 8)

walk = R.anim("walk", 1.6, loop="loop", override=False)
gait(walk, [("leg_r", "shin_r", 0.0), ("leg_l", "shin_l", 0.5)], swing=22, knee=20)
bob(walk, "body", 1.6, rate=2)
wave(walk, "body", (2, 6, 7), rate=1, base=(5, 0, 0))
wave(walk, "head", (5, 0, 14), rate=1, phase=0.2, base=(14, 0, 0))
wave(walk, "jaw", (6, 0, 0), rate=2, base=(10, 0, 0))
wave(walk, "cap2", (6, 0, 14), rate=1, phase=0.3, base=(14, 0, 0))
wave(walk, "cap3", (10, 0, 22), rate=1, phase=0.45, base=(18, 0, 0))
wave(walk, "arm_r", (8, 0, 0), rate=2, base=(-76, 0, 4))
wave(walk, "arm_l", (12, 0, 0), rate=2, phase=0.5, base=(-86, 0, -4))
wave(walk, "skirt", (5, 0, 4), rate=2)
wave(walk, "hem", (10, 0, 0), rate=2, phase=-0.2)
flicker(walk, 4)

spawn = R.anim("spawn", 2.4)
flat = merge(REST, arm("r", -6, 0, 8), arm("l", -6, 0, 8), {"turn": (-90, 0, 0), "turn@p": (0, 10, -36),
                                                           "flame@s": 0.05, "head": (10, 0, 0), "candlestick": (0, 0, 0)})
seq(spawn, [(0.0, flat), (0.35, merge(flat, {"jaw": (30, 0, 0), "bubble@s": 1.4})),
            (0.6, merge(flat, {"jaw": (4, 0, 0), "bubble@s": 0.5})),
            (0.9, merge(flat, {"turn": (-84, 0, 0)})),
            (1.55, merge(REST, {"turn": (8, 0, 0), "flame@s": 1.6, "cap2": (40, 0, 0), "cap3": (50, 0, 0)})),
            (1.8, merge(REST, {"turn": (-5, 0, 0), "cap2": (-10, 0, 0), "cap3": (-20, 0, 0)})),
            (2.1, merge(REST, {"turn": (2, 0, 0)})), (2.4, merge(REST, {"turn": (0, 0, 0)}))])

# 1.20 the left arm gropes across, 2.00 the right
grope = R.anim("grope", 3.0)
wind_l = merge(REST, arm("l", -80, -76, 6, -6, -8), arm("r", -30, 0, 20, -60, 24), legs(8, 4),
               {"body": (6, -34, 0), "head": (10, 20, 6)})
swipe_l = merge(REST, arm("l", -70, 40, -4, -4, -8), arm("r", -30, 20, 24, -60, 24), legs(22, 8), drop(5),
                {"body": (26, 36, 0), "head": (8, -16, -6), "jaw": (24, 0, 0)})
wind_r = merge(REST, arm("r", -84, -74, 8, -8, 24), arm("l", -24, 0, 22, -40), legs(12, 6),
               {"body": (8, 38, 0), "head": (10, -22, -8)})
swipe_r = merge(REST, arm("r", -70, 42, -4, -4, 24), arm("l", -24, 20, 26, -40), legs(22, 8), drop(5),
                {"body": (26, -38, 0), "head": (8, 18, 8), "jaw": (24, 0, 0)})
seq(grope, [(0.0, REST), (0.6, wind_l), (1.02, merge(wind_l, {"body": (2, -42, 0)})), (1.2, swipe_l),
            (1.4, swipe_l), (1.78, wind_r), (1.88, merge(wind_r, {"body": (4, 44, 0)})), (2.0, swipe_r),
            (2.25, swipe_r), (3.0, REST)], interp="linear")

# 1.20 a snore rolls along the floor, 2.30 another at head height
snore = R.anim("snore", 3.4)
in_breath = merge(REST, DOWN, legs(-2), {"body": (-18, 0, 0), "head": (-24, 0, 0), "jaw": (40, 0, 0),
                                        "bubble@s": 2.2, "cap2": (34, 0, 0), "cap3": (46, 0, 0)})
out_low = merge(REST, arm("r", 22, 0, 34, -30, 10), arm("l", 24, 0, 34, -16), legs(36, 8), drop(12),
                {"body": (44, 0, 0), "head": (-6, 0, 0), "jaw": (46, 0, 0), "bubble@s": 0.02, "cap2": (-20, 0, 0),
                 "cap3": (-34, 0, 0)})
out_high = merge(REST, arm("r", -20, 0, 70, -26, 10), arm("l", -20, 0, 70, -10), legs(8, 6),
                 {"body": (10, 0, 0), "head": (-10, 0, 0), "jaw": (48, 0, 0), "bubble@s": 0.02,
                  "cap2": (-14, 0, 0), "cap3": (-30, 0, 0)})
seq(snore, [(0.0, REST), (0.9, in_breath), (1.05, merge(in_breath, {"bubble@s": 2.6})), (1.2, out_low),
            (1.55, out_low), (2.1, in_breath), (2.3, out_high), (2.65, out_high), (3.4, REST)], interp="linear")

# 1.40 it goes flat on its face, 1.90 the floor ripples
topple = R.anim("topple", 3.4)
tall = merge(REST, arm("r", 14, 0, 16, -20, 10), arm("l", 14, 0, 16), {"turn": (-12, 0, 0), "head": (-18, 0, 10),
                                                                      "jaw": (26, 0, 0)})
felled = merge(REST, arm("r", -168, 0, 14, 0, 0), arm("l", -168, 0, 14), {"turn": (90, 0, 0),
                                                                           "turn@p": (0, 11, 0), "head": (-30, 0, 0),
                                                                           "cap2": (-60, 0, 0), "cap3": (-40, 0, 0),
                                                                           "candlestick": (10, 0, 0),
                                                                           "bubble@s": 0.02, "flame@s": 0.5})
seq(topple, [(0.0, merge(REST, {"turn": (0, 0, 0)})), (0.55, merge(tall, {"turn": (-6, 0, 0)})), (1.0, tall),
             (1.18, merge(tall, {"turn": (16, 0, 0)})), (1.3, merge(felled, {"turn": (54, 0, 0)})), (1.4, felled),
             (1.52, merge(felled, {"turn": (84, 0, 0)})), (1.64, felled), (2.35, merge(felled, {"jaw": (30, 0, 0)})),
             (2.85, merge(REST, DOWN, legs(20), drop(6), {"turn": (30, 0, 0)})),
             (3.4, merge(REST, {"turn": (0, 0, 0)}))], interp="linear")

# 1.20 the candle sweeps close, 2.00 wide
candle = R.anim("candle", 3.2)
drawn = merge(REST, arm("r", -76, -110, 4, -64, 40), arm("l", -30, 0, 26, -40), legs(8, 6),
              {"body": (0, 46, 0), "head": (8, -28, 6), "flame@s": 1.6})
near = merge(REST, arm("r", -44, 70, 0, -56, 40), arm("l", -20, 0, 40, -30), legs(20, 8), drop(5),
             {"body": (24, -46, 0), "head": (6, 22, 8), "flame@s": (1.4, 2.0, 1.4), "jaw": (22, 0, 0)})
again = merge(drawn, {"body": (4, 54, 0)})
far = merge(REST, arm("r", -84, 76, 4, -2, 30), arm("l", -20, 0, 52, -20), legs(30, 10), drop(9),
            {"body": (32, -52, 0), "head": (4, 26, 10), "flame@s": (1.6, 2.4, 1.6), "jaw": (30, 0, 0)})
seq(candle, [(0.0, REST), (0.6, drawn), (1.02, merge(drawn, {"body": (0, 52, 0)})), (1.2, near), (1.45, near),
             (1.8, again), (2.0, far), (2.35, far), (3.2, REST)], interp="linear")

# 0.00 its foot catches, it pitches and catches itself
stumble = R.anim("stumble", 1.5)
catch = merge(REST, arm("r", -130, 0, 70, -20, 10), arm("l", -140, 0, 70, -10), {"leg_r": (-52, 0, 0),
              "shin_r": (80, 0, 0), "leg_l": (34, 0, 0), "shin_l": (20, 0, 0), "body": (38, 0, 8),
              "body@p": (0, -8, -6), "head": (-22, 0, -16), "jaw": (44, 0, 0), "bubble@s": 0.02,
              "cap2": (-40, 0, 16), "cap3": (-56, 0, 30), "lid_r@p": (0, 2.4, 0)})
pitch = merge(catch, arm("r", -60, 0, 110, -20, 10), arm("l", -64, 0, 110, -10),
              {"body": (56, 0, -8), "body@p": (0, -15, -10), "leg_r@p": (0, -6, -6)})
seq(stumble, [(0.0, merge(REST, {"leg_r": (26, 0, 0)})), (0.2, catch), (0.45, pitch),
              (0.75, merge(catch, arm("r", -170, 0, 40, -20, 10), {"body": (26, 0, 10)})),
              (1.05, merge(REST, legs(16, 8), drop(4), {"body": (-10, 0, -4), "head": (6, 0, -14)})),
              (1.5, REST)])

channel = R.anim("channel", 1.2, loop="loop")
mutter_a = merge(REST, arm("r", -130, 0, 30, -30, 40), arm("l", -140, 0, 40, -20), {"body": (-6, 0, 6),
                 "head": (-10, 14, 16), "jaw": (30, 0, 0), "flame@s": 1.6})
mutter_b = merge(REST, arm("r", -100, 0, 44, -50, 20), arm("l", -112, 0, 26, -40), {"body": (-4, 0, -6),
                 "head": (-8, -14, -16), "jaw": (12, 0, 0), "flame@s": 1.2})
seq(channel, [(0.0, mutter_a), (0.3, mutter_b), (0.6, mutter_a), (0.9, mutter_b), (1.2, mutter_a)])

blast = R.anim("blast", 1.5)
curled = merge(REST, arm("r", -50, -30, -6, -110, 20), arm("l", -50, -30, -6, -110), legs(40, 6), drop(13),
               {"body": (34, 0, 0), "head": (26, 0, 0), "jaw": (0, 0, 0), "bubble@s": 2.4})
awake = merge(REST, arm("r", -150, 0, 66, -6, 0), arm("l", -150, 0, 66), legs(-4, 10),
              {"body": (-20, 0, 0), "head": (-22, 0, 0), "jaw": (58, 0, 0), "bubble@s": 0.02, "flame@s": 2.4,
               "lid_r@p": (0, 3, 0), "lid_l@p": (0, 3, 0), "cap2": (-40, 0, 0), "cap3": (-60, 0, 0)})
seq(blast, [(0.0, mutter_a), (0.55, curled), (0.85, merge(curled, {"body@p": (0, -16, 0)})), (1.0, awake),
            (1.2, merge(awake, {"body": (-12, 0, 0)})), (1.5, REST)])

stunned = R.anim("stunned", 2.0, loop="loop")
dazed = merge(REST, DOWN, legs(56, 14), drop(22), {"body": (22, 0, 10), "head": (20, 0, 32), "jaw": (34, 0, 0),
              "bubble@s": 1.0, "lid_r@p": (0, 2.6, 0), "cap": (0, 0, 16), "cap2": (6, 0, 44), "cap3": (10, 0, 60),
              "flame@s": 0.6})
seq(stunned, [(0.0, dazed), (0.5, merge(dazed, {"body": (26, 0, 2), "head": (24, 14, 8), "bubble@s": 1.8})),
              (1.0, merge(dazed, {"body": (22, 0, -10), "head": (20, 0, -30), "bubble@s": 0.5})),
              (1.5, merge(dazed, {"body": (26, 0, 0), "head": (24, -14, 4), "bubble@s": 1.6})), (2.0, dazed)])

death = R.anim("death", 2.4, loop="hold")
seq(death, [(0.0, merge(REST, {"turn": (0, 0, 0)})),
            (0.5, merge(awake, {"turn": (-6, 0, 0)})),
            (1.1, merge(dazed, {"turn": (0, 0, 0), "head": (30, 0, 14)})),
            (1.8, merge(REST, arm("r", -10, 0, 50, -10, 0), arm("l", -10, 0, 50), legs(6, 8),
                        {"turn": (-90, 0, 0), "turn@p": (0, 10, -30), "head": (6, 26, 0), "jaw": (26, 0, 0),
                         "cap2": (30, 0, 30), "cap3": (20, 0, 40), "flame@s": 0.4, "candlestick": (20, 0, 40),
                         "bubble@s": 1.6})),
            (2.4, merge(REST, arm("r", -4, 0, 56, -6, 0), arm("l", -4, 0, 56), legs(2, 9),
                        {"turn": (-90, 0, 0), "turn@p": (0, 9, -30), "head": (4, 30, 0), "jaw": (20, 0, 0),
                         "cap2": (34, 0, 36), "cap3": (24, 0, 48), "flame@s": 0.02, "candlestick": (30, 0, 66),
                         "bubble@s": 0.02}))])
death.cues.append({"at": 1.8, "name": "thud", "x": 0, "y": 0.5, "z": 1.5})

SHOTS = {"spawn": [0, 0.9, 1.55, 2.4], "idle": [0, 1.0, 2.0], "walk": [0, 0.4, 0.8],
         "grope": [1.02, 1.2, 1.88, 2.0], "snore": [1.05, 1.2, 2.3], "topple": [1.0, 1.4, 2.85],
         "candle": [1.02, 1.2, 2.0], "stumble": [0.2, 0.45, 1.05], "channel": [0, 0.3], "blast": [0.85, 1.0],
         "stunned": [0, 1.0], "death": [1.1, 1.8, 2.4]}

if __name__ == "__main__":
    done(R, (8, 8, 3), SHOTS, (0, 50, -8), 72, yaw=44, pitch=12)
