#!/usr/bin/env python3
"""The Tooth Collector: a tall, stooped thing in a long coat and leather apron, with a dentist's mirror
on its brow, a grin that is not all its own, giant pliers and a sack of teeth (cc_dd_tooth_collector).

Front is -Z. About five blocks tall. Times match ToothCollector.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_dd_kit import (SIDES, bob, done, gait, hitbox_and_shadow, merge, new_rig, octa, seq,  # noqa: E402
                           shake, side_box, wave)

R = new_rig("cc_dd_tooth_collector")

# ---------------------------------------------------------------- long thin legs
R.bone("hips", (0, 34, 2), "turn")
R.box("hips", (-10, 30, -4), (10, 39, 8), "dd_coat_dark")
R.box("hips", (-10.6, 36, -4.6), (10.6, 39.4, 8.6), "dd_apron")
for s, side in SIDES:
    R.bone("leg_" + side, (6 * s, 33, 2), "turn")
    side_box(R, "leg_" + side, s, 3, 10, 17, 34, -1, 6, "dd_coat_dark")
    R.bone("shin_" + side, (7 * s, 18, 2), "leg_" + side)
    side_box(R, "shin_" + side, s, 4, 9.6, 3, 19, 0, 5, "dd_coat")
    side_box(R, "shin_" + side, s, 3, 11, 0, 6, -5, 7, "dd_apron")
    side_box(R, "shin_" + side, s, 4.5, 9.5, 0, 3.4, -10, -4, "dd_apron")
    side_box(R, "shin_" + side, s, 6, 8, 1, 3, -13, -9.6, "dd_brass")
    R.bone("tail_" + side, (6 * s, 36, 8), "hips")
    side_box(R, "tail_" + side, s, 1, 13, 9, 37, 7, 10, "dd_coat", rot=("x", 22.5))

# ---------------------------------------------------------------- the stooped trunk
R.bone("body", (0, 37, 2), "turn")
R.box("body", (-11, 37, -6), (11, 58, 8), "dd_coat")
R.box("body", (-15, 50, -5), (15, 61, 10), "dd_coat")
R.box("body", (-10, 55, 2), (10, 66, 14), "dd_coat_dark")                      # the hump
R.box("body", (-8.5, 30, -8.6), (8.5, 52, -6), "dd_apron")
R.box("body", (-6, 33, -9.4), (6, 41, -8.4), "dd_sack")                        # apron pocket
for x, h in ((-4.4, 7), (-0.8, 9), (3, 6)):
    R.box("body", (x, 40, -9.8), (x + 1.2, 40 + h, -8.8), "dd_steel")
for s, side in SIDES:
    side_box(R, "body", s, 4, 7, 50, 61, -7.4, -5.6, "dd_apron")               # apron straps
    side_box(R, "body", s, 2, 12, 55, 62, -7, -3, "dd_coat_dark", rot=("x", -22.5))
    for y in (43, 48):
        side_box(R, "body", s, 9, 11, y, y + 2, -6.8, -5.8, "dd_brass")

# ---------------------------------------------------------------- head
R.bone("neck", (0, 59, -4), "body")
R.box("neck", (-3.4, 56, -9), (3.4, 67, -2), "dd_pale_dark")
R.bone("head", (0, 66, -7), "neck")
R.box("head", (-8, 67, -16), (8, 79, -1), "dd_pale")
R.box("head", (-8.6, 76, -16.6), (8.6, 81, -0.4), "dd_coat_dark")              # skull cap
R.box("head", (-7, 80, -13), (7, 83, -3), "dd_coat_dark")
R.box("head", (-8.4, 64, -6), (8.4, 72, -0.6), "dd_pale_dark")
for s, side in SIDES:
    side_box(R, "head", s, 8, 10.4, 68, 74, -9, -5, "dd_pale_dark")            # ears
    side_box(R, "head", s, 1.6, 7, 70.6, 76, -16.6, -15.8, "dd_steel")         # spectacle rims
    side_box(R, "head", s, 2.6, 6, 71.6, 75, -17.2, -16.4, "dd_gold")
    side_box(R, "head", s, 3.8, 4.8, 72.2, 74.4, -17.6, -17, "black")
    side_box(R, "head", s, 2, 7.6, 75.8, 77.4, -17, -15.4, "dd_pale_dark", rot=("z", 22.5 * s))
R.box("head", (-1.6, 72.6, -16.8), (1.6, 73.8, -16), "dd_steel")
R.box("head", (-1.4, 68, -18.4), (1.4, 72, -15.6), "dd_pale_dark")             # nose
R.box("head", (-7.4, 66, -16.4), (7.4, 68.4, -14), "dd_gum")
for k in range(8):
    x = -7 + k * 1.8
    R.box("head", (x, 64.6 + (k % 3) * 0.3, -16.8), (x + 1.3, 67.4, -15.4), "dd_ivory")
R.bone("mirror", (0, 79, -17), "head")
octa(R, "mirror", (0, 80.6, -18), 4.6, 0.8, "dd_steel", axis="z")
octa(R, "mirror", (0, 80.6, -18.8), 3.0, 0.6, "dd_moon", axis="z")
R.box("mirror", (-8.8, 77.6, -17.4), (8.8, 79.2, -16.6), "dd_apron")

R.bone("jaw", (0, 66, -7), "head")
R.box("jaw", (-7, 58.6, -15.6), (7, 63, -5), "dd_pale")
R.box("jaw", (-6, 62.6, -15), (6, 63.6, -7), "dd_gum")
for k in range(7):
    x = -6.3 + k * 1.85
    R.box("jaw", (x, 62.6, -16), (x + 1.3, 65.2 - (k % 2) * 0.5, -14.6), "dd_ivory")

# ---------------------------------------------------------------- the sack on its back
R.bone("sack", (0, 58, 12), "body")
R.box("sack", (-3, 55, 9), (3, 63, 16), "dd_apron")
R.box("sack", (-13, 32, 13), (13, 55, 31), "dd_sack")
R.box("sack", (-15, 35, 15), (15, 50, 29), "dd_sack")
R.box("sack", (-9, 29, 16), (9, 33, 28), "dd_sack")
R.box("sack", (-7, 55, 16), (7, 60, 26), "dd_sack")
R.box("sack", (-8, 56.6, 15), (8, 58.6, 27), "dd_apron")
for x, z, h in ((-5, 18, 5), (-1, 21, 7), (3, 17, 4), (1, 24, 5), (-4, 23, 4)):
    R.box("sack", (x, 59, z), (x + 3, 59 + h, z + 3), "dd_ivory", rot=("y", 45))
for x, y in ((-14, 40), (10, 34), (13, 45)):
    R.box("sack", (x, y, 30.4), (x + 4, y + 4, 32), "dd_coat_dark")
for y in (36, 44, 50):
    R.box("sack", (-1, y, 30.8), (1, y + 3.6, 33.4), "dd_ivory", rot=("x", 22.5))

# ---------------------------------------------------------------- arms, hands and the pliers
for s, side in SIDES:
    arm, fore, hand = "arm_" + side, "fore_" + side, "hand_" + side
    R.bone(arm, (16 * s, 57, 1), "body")
    side_box(R, arm, s, 13.4, 20, 40, 60, -3, 5, "dd_coat")
    side_box(R, arm, s, 13, 20.6, 54, 61.4, -4, 6, "dd_coat_dark")
    R.bone(fore, (17 * s, 41, 1), arm)
    side_box(R, fore, s, 14, 20, 24, 42, -2.6, 4, "dd_coat")
    side_box(R, fore, s, 13, 21, 23, 29, -3.6, 5, "dd_coat_dark")
    R.bone(hand, (17 * s, 23, 0), fore)
    side_box(R, hand, s, 14.6, 20, 17, 24, -3, 3, "dd_pale")
    for k, z in enumerate((-3, -0.6, 1.8)):
        side_box(R, hand, s, 14.6, 16.4, 9 + k, 18, z, z + 1.6, "dd_pale_dark")
    side_box(R, hand, s, 18.6, 20.4, 12, 18, -3, -1.4, "dd_pale_dark")

# pliers in the right hand: two arms crossing on one rivet, jaws reaching forward
R.bone("pliers_a", (17, 18, -8), "hand_r")
R.box("pliers_a", (15.4, 17.6, -8), (18.6, 20.4, 7), "dd_steel_dark")
R.box("pliers_a", (15.6, 18, -30), (18.4, 22, -8), "dd_steel")
R.box("pliers_a", (15.6, 16.6, -34), (18.4, 22, -30), "dd_steel")
for z in (-27, -22, -17):
    R.box("pliers_a", (16, 16.8, z), (18, 18.4, z + 2), "dd_ivory")
R.bone("pliers_b", (17, 18, -8), "hand_r")
R.box("pliers_b", (15.6, 13.6, -8), (18.4, 16.4, 7), "dd_steel_dark")
R.box("pliers_b", (15.4, 12, -30), (18.6, 15.4, -8), "dd_steel")
R.box("pliers_b", (15.4, 12, -34), (18.6, 17.4, -30), "dd_steel")
R.box("pliers_b", (14.6, 15.6, -10), (19.4, 19, -6), "dd_brass")

# floss spool in the left hand
octa(R, "hand_l", (-17.4, 14, -2), 4.2, 3.0, "dd_brass", axis="x")
octa(R, "hand_l", (-17.4, 14, -2), 3.0, 3.6, "dd_moon", axis="x")

hitbox_and_shadow(R, 36, 80, 68, 40)

SNAP = {"pliers_a": (0, 0, 0), "pliers_b": (0, 0, 0)}
GAPE = {"pliers_a": (-24, 0, 0), "pliers_b": (24, 0, 0)}
REST = merge(SNAP, {"jaw": (0, 0, 0), "body": (14, 0, 0), "neck": (-6, 0, 0), "head": (-8, 0, 0),
                    "arm_r": (0, 0, 6), "arm_l": (0, 0, -6), "fore_r": (-18, 0, 0), "fore_l": (-18, 0, 0)})


def legs(bend=0.0, spread=0.0):
    return {"leg_r": (-bend, 0, spread), "leg_l": (-bend, 0, -spread), "shin_r": (bend * 2, 0, 0),
            "shin_l": (bend * 2, 0, 0)}


def drop(amount):
    """Sinks the trunk as far as its bent legs let it."""
    return {"body@p": (0, -amount, 0), "hips@p": (0, -amount, 0), "leg_r@p": (0, -amount, 0),
            "leg_l@p": (0, -amount, 0)}


def arm(side, rx=0.0, ry=0.0, rz=0.0, elbow=-18.0, wrist=0.0):
    s = 1 if side == "r" else -1
    return {"arm_" + side: (rx, ry * s, rz * s), "fore_" + side: (elbow, 0, 0), "hand_" + side: (wrist, 0, 0)}


# ---------------------------------------------------------------- animations
idle = R.anim("idle", 3.0, loop="loop", override=False)
wave(idle, "body", (2.5, 0, 0), rate=1, base=(14, 0, 0))
bob(idle, "body", 0.6, rate=2)
wave(idle, "head", (3, 8, 4), rate=1, phase=0.25, base=(-8, 0, 0))
wave(idle, "neck", (0, 0, 3), rate=1, base=(-6, 0, 0))
wave(idle, "jaw", (6, 0, 0), rate=4, base=(5, 0, 0))
wave(idle, "sack", (3, 0, 3), rate=1, phase=0.4)
wave(idle, "arm_r", (5, 0, 0), rate=1, base=(0, 0, 7))
wave(idle, "arm_l", (-5, 0, 0), rate=1, base=(0, 0, -7))
wave(idle, "fore_r", (6, 0, 0), rate=1, phase=0.2, base=(-22, 0, 0))
wave(idle, "fore_l", (6, 0, 0), rate=1, phase=0.7, base=(-22, 0, 0))
wave(idle, "pliers_a", (-10, 0, 0), rate=2, base=(-10, 0, 0))
wave(idle, "pliers_b", (10, 0, 0), rate=2, base=(10, 0, 0))

walk = R.anim("walk", 1.3, loop="loop", override=False)
gait(walk, [("leg_r", "shin_r", 0.0), ("leg_l", "shin_l", 0.5)], swing=28, knee=34)
bob(walk, "body", 1.6, rate=2)
bob(walk, "hips", 1.6, rate=2)
wave(walk, "body", (3, 6, 2), rate=2, base=(18, 0, 0))
wave(walk, "head", (4, 0, 3), rate=2, phase=0.2, base=(-10, 0, 0))
wave(walk, "sack", (8, 0, 5), rate=2, phase=0.35)
wave(walk, "arm_r", (20, 0, 0), rate=1, phase=0.5, base=(0, 0, 8))
wave(walk, "arm_l", (20, 0, 0), rate=1, base=(0, 0, -8))
wave(walk, "fore_r", (10, 0, 0), rate=1, phase=0.35, base=(-26, 0, 0))
wave(walk, "fore_l", (10, 0, 0), rate=1, phase=0.85, base=(-26, 0, 0))
wave(walk, "tail_r", (14, 0, 0), rate=2, base=(6, 0, 0))
wave(walk, "tail_l", (14, 0, 0), rate=2, phase=0.5, base=(6, 0, 0))

spawn = R.anim("spawn", 2.4)
heap = merge(REST, legs(62, 8), drop(20), arm("r", -30, 0, 14, -70), arm("l", -30, 0, 14, -70),
             {"body": (62, 0, 0), "neck": (30, 0, 0), "head": (20, 0, 0), "sack@s": 1.12})
seq(spawn, [(0.0, heap)]
    + shake(0.3, 0.9, 0.15, merge(heap, {"sack": (0, 0, 8), "head": (26, 8, 0)}),
            merge(heap, {"sack": (0, 0, -8), "head": (16, -8, 0)}))
    + [(1.2, merge(REST, legs(20), drop(5), {"body": (30, 0, 0)})),
       (1.55, merge(REST, GAPE, legs(-4), arm("r", -70, 0, 58, -20), arm("l", -70, 0, 58, -20),
                    {"body": (-12, 0, 0), "neck": (-14, 0, 0), "head": (-22, 0, 0), "jaw": (46, 0, 0)})),
       (1.85, merge(REST, arm("r", -58, 0, 46, -30), arm("l", -58, 0, 46, -30),
                    {"body": (-4, 0, 0), "head": (-10, 0, 8), "jaw": (30, 0, 0)})),
       (2.4, REST)])

# 1.20 and 1.90 the pliers close across the yard
snip = R.anim("snip", 2.8)
open_r = merge(REST, GAPE, legs(14, 6), drop(3), arm("r", -108, -52, 26, -22, 20), arm("l", 20, 0, 24),
               {"body": (8, 34, 0), "head": (-8, -26, 0)})
cut_r = merge(REST, legs(24, 6), drop(7), arm("r", -62, 40, 4, -8, 30), arm("l", 34, 0, 34),
              {"body": (30, -30, 0), "head": (-18, 24, 0), "jaw": (38, 0, 0)})
open_l = merge(REST, GAPE, legs(14, 6), drop(3), arm("r", -108, 56, 10, -22, 20), arm("l", 24, 0, 24),
               {"body": (8, -34, 0), "head": (-8, 26, 0)})
cut_l = merge(REST, legs(24, 6), drop(7), arm("r", -62, -42, 20, -8, 30), arm("l", 34, 0, 34),
              {"body": (30, 30, 0), "head": (-18, -24, 0), "jaw": (38, 0, 0)})
seq(snip, [(0.0, REST), (0.55, open_r), (1.02, merge(open_r, {"body": (2, 40, 0)})), (1.2, cut_r), (1.4, cut_r),
           (1.66, open_l), (1.78, merge(open_l, {"body": (2, -40, 0)})), (1.9, cut_l), (2.2, cut_l), (2.8, REST)],
    interp="linear")

# 1.30 to 2.30 the sack goes all the way round at head height
sack = R.anim("sack", 3.0)
swing = merge(REST, legs(18, 12), drop(4), arm("r", -30, 0, 82, -10), arm("l", -112, -20, 30, -40),
              {"sack@p": (0, 4, 20), "sack": (-52, 0, 0), "sack@s": 1.18, "body": (6, 0, 0), "jaw": (34, 0, 0)})
wound = merge(swing, {"turn": (0, 62, 0), "body": (20, 14, 0), "sack": (-24, 0, 0), "sack@p": (0, 0, 8)})
seq(sack, [(0.0, merge(REST, {"turn": (0, 0, 0)})),
           (0.6, merge(wound, {"turn": (0, 40, 0)})),
           (1.15, wound),
           (1.3, merge(swing, {"turn": (0, 40, 0)})),
           (1.55, merge(swing, {"turn": (0, -50, 0)})),
           (1.8, merge(swing, {"turn": (0, -140, 0)})),
           (2.05, merge(swing, {"turn": (0, -230, 0)})),
           (2.3, merge(swing, {"turn": (0, -320, 0)})),
           (2.55, merge(REST, legs(12, 8), drop(3), {"turn": (0, -360, 0), "sack": (16, 0, 0),
                                                      "body": (22, 0, -6)})),
           (3.0, merge(REST, {"turn": (0, -360, 0)}))], interp="linear")

# 1.20 to 2.40 it drags the floss away from itself along the floor
floss = R.anim("floss", 3.0)
low = merge(REST, legs(48, 14), drop(15), arm("r", -34, -18, 10, -10, 0), arm("l", -34, -18, 10, -10, 0),
            {"body": (52, 0, 0), "neck": (-24, 0, 0), "head": (-26, 0, 0)})
pulled = merge(low, arm("r", 8, 0, 34, -20), arm("l", 8, 0, 34, -20))
pushed = merge(low, arm("r", -68, -26, 4, -4), arm("l", -68, -26, 4, -4), {"body": (58, 0, 0), "jaw": (30, 0, 0)})
seq(floss, [(0.0, REST), (0.6, merge(low, {"jaw": (14, 0, 0)})), (1.05, pulled), (1.2, low),
            (1.8, pushed), (2.4, merge(pushed, {"body": (62, 0, 0)})), (3.0, REST)])

# 0.80 onward a handful of teeth, one every fifth of a second
chatter = R.anim("chatter", 3.2)
dig = merge(REST, legs(14, 8), drop(3), arm("r", 40, 0, 30, -96), {"body": (20, 30, 0), "head": (-10, -24, 0),
                                                                  "sack": (0, 0, 10)})
fling = merge(REST, legs(20, 8), drop(5), arm("r", -96, -6, 16, -6, -30), arm("l", 26, 0, 30),
              {"body": (26, -16, 0), "head": (-18, 10, 0), "jaw": (36, 0, 0)})
ready = merge(REST, legs(12, 8), drop(3), arm("r", -130, 20, 34, -60), {"body": (4, 18, 0), "head": (-6, -10, 0),
                                                                       "jaw": (18, 0, 0)})
frames = [(0.0, REST), (0.45, dig), (0.65, ready)]
for i in range(6):
    at = 0.8 + 0.22 * i
    frames.append((round(at, 3), fling))
    frames.append((round(at + 0.11, 3), ready))
frames += [(2.6, merge(REST, {"jaw": (26, 0, 0)})), (3.2, REST)]
seq(chatter, frames, interp="linear")

channel = R.anim("channel", 1.2, loop="loop")
count_a = merge(REST, GAPE, legs(8, 8), arm("r", -112, -10, 62, -30), arm("l", -112, -10, 62, -30),
                {"body": (-6, 0, 4), "head": (-18, 12, 6), "jaw": (44, 0, 0), "sack@s": 1.1, "sack": (0, 0, 8)})
count_b = merge(REST, legs(8, 8), arm("r", -96, 10, 76, -44), arm("l", -96, 10, 76, -44),
                {"body": (-2, 0, -4), "head": (-14, -12, -6), "jaw": (16, 0, 0), "sack@s": 1.02,
                 "sack": (0, 0, -8)})
seq(channel, shake(0.0, 0.9, 0.3, count_a, count_b) + [(1.2, count_a)])

blast = R.anim("blast", 1.5)
curl = merge(REST, legs(46, 8), drop(14), arm("r", -30, -40, -4, -90), arm("l", -30, -40, -4, -90),
             {"body": (52, 0, 0), "head": (22, 0, 0), "sack@s": 1.3})
burst_pose = merge(REST, GAPE, legs(-4, 14), arm("r", -40, 0, 112, -8), arm("l", -40, 0, 112, -8),
                   {"body": (-24, 0, 0), "neck": (-20, 0, 0), "head": (-28, 0, 0), "jaw": (64, 0, 0),
                    "sack@s": 0.82, "sack@p": (0, 12, 6), "sack": (-40, 0, 0)})
seq(blast, [(0.0, count_a), (0.55, curl), (0.85, merge(curl, {"sack@s": 1.42})), (1.0, burst_pose),
            (1.2, merge(burst_pose, {"body": (-18, 0, 0)})), (1.5, REST)])

stunned = R.anim("stunned", 2.0, loop="loop")
knelt = merge(REST, GAPE, legs(58, 10), drop(19), arm("r", -8, 0, 12, -10), arm("l", -8, 0, 12, -10),
              {"body": (34, 0, 9), "neck": (18, 0, 0), "head": (24, 0, 16), "jaw": (34, 0, 0),
               "sack": (10, 0, -18), "mirror": (34, 0, 14)})
seq(stunned, [(0.0, knelt), (0.5, merge(knelt, {"body": (38, 0, 3), "head": (28, 10, 4)})),
              (1.0, merge(knelt, {"body": (34, 0, -8), "head": (24, 0, -14)})),
              (1.5, merge(knelt, {"body": (38, 0, 0), "head": (28, -10, 2)})), (2.0, knelt)])

death = R.anim("death", 2.4, loop="hold")
seq(death, [(0.0, REST),
            (0.4, merge(burst_pose, {"jaw": (56, 0, 0)})),
            (1.0, merge(knelt, {"body": (10, 0, -14), "sack@p": (-4, -4, 6), "sack@s": 1.1})),
            (1.6, merge(knelt, legs(70, 22), drop(27), arm("r", -40, 0, 56, -10), arm("l", -40, 0, 56, -10),
                        {"body": (74, 0, 6), "head": (26, 20, 20), "sack@p": (-13, -8, -16), "sack": (20, 0, -46),
                         "sack@s": 1.16, "mirror@p": (6, -20, -8)})),
            (2.4, merge(knelt, legs(76, 28), drop(29), arm("r", -48, 0, 70, -6), arm("l", -48, 0, 70, -6),
                        {"body": (86, 0, 8), "head": (16, 34, 26), "jaw": (20, 0, 0), "sack@p": (-17, -10, -20),
                         "sack": (26, 0, -62), "sack@s": (1.3, 0.7, 1.2), "mirror@p": (10, -34, -14),
                         "mirror": (80, 30, 0)}))])
death.cues.append({"at": 1.6, "name": "spill", "x": 0, "y": 0.5, "z": 0})

SHOTS = {"spawn": [0, 1.55, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.33, 0.65],
         "snip": [1.02, 1.2, 1.78, 1.9], "sack": [1.15, 1.55, 2.05, 2.55], "floss": [1.05, 1.8, 2.4],
         "chatter": [0.45, 0.8, 0.91], "channel": [0, 0.3], "blast": [0.85, 1.0], "stunned": [0, 0.5],
         "death": [1.0, 1.6, 2.4]}

if __name__ == "__main__":
    done(R, (7, 7, 2), SHOTS, (0, 42, -2), 58, yaw=38, pitch=12)
