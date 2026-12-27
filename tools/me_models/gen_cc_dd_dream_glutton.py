#!/usr/bin/env python3
"""The Dream Glutton: a six legged beast with a belly full of other people's dreams, a long funnel
snout, floppy ears and a mouth that unhinges (cc_dd_dream_glutton).

Front is -Z. About three and a half blocks tall and six long. Times match DreamGlutton.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_dd_kit import (SIDES, bob, done, gait, hitbox_and_shadow, merge, new_rig, octa, seq,  # noqa: E402
                           shake, side_box, wave)

R = new_rig("cc_dd_dream_glutton")

# ---------------------------------------------------------------- the body and the belly that hangs from it
R.bone("body", (0, 30, 4), "turn")
R.box("body", (-20, 36, -18), (20, 52, 24), "dd_hide")                         # back
R.box("body", (-14, 50, -12), (14, 57, 18), "dd_hide")
R.box("body", (-8, 55, -6), (8, 60, 12), "dd_hide_dark")
for i, z in enumerate((-10, 1, 12)):
    R.box("body", (-21, 44, z), (21, 53.2, z + 4), "dd_stripe")
    R.box("body", (-3, 58 - abs(i - 1) * 2, z), (3, 66 - abs(i - 1) * 2, z + 5), "dd_ivory", rot=("x", -22.5))
R.box("body", (-18, 26, 18), (18, 46, 32), "dd_hide")                          # haunches
R.box("body", (-17, 28, -24), (17, 48, -16), "dd_hide")                        # chest

for x, z, m in ((-13, -6, "dd_dream"), (11, 0, "dd_mint"), (-12, 9, "dd_gold"), (12, 13, "dd_dream"),
                (-5, 17, "dd_red")):
    R.box("body", (x - 2.6, 56.6 if abs(x) < 9 else 52.6, z - 2.6), (x + 2.6, 58.2 if abs(x) < 9 else 54.2, z + 2.6), m)

R.bone("belly", (0, 34, 4), "body")
R.box("belly", (-27, 16, -16), (27, 40, 22), "dd_belly")
R.box("belly", (-22, 12, -12), (22, 18, 18), "dd_belly")
R.box("belly", (-23, 18, -20), (23, 38, -15), "dd_belly")
R.box("belly", (-30, 20, -10), (30, 36, 16), "dd_belly")
for s, side in SIDES:
    # a thin patch of skin the dreams show through
    side_box(R, "belly", s, 29.6, 30.6, 20, 35, -9, 15, "dd_void")
    for y, z, m in ((30, -7, "dd_dream"), (23, -5, "dd_gold"), (29, 1, "dd_mint"), (22, 3, "dd_red"),
                    (30, 8, "dd_gold"), (23, 11, "dd_dream")):
        side_box(R, "belly", s, 30.4, 31.2, y, y + 2.6, z, z + 2.6, m)
        side_box(R, "belly", s, 30.4, 31.0, y + 2.6, y + 3.8, z + 0.7, z + 1.9, m)
    for k, z in enumerate((-13, 18)):
        side_box(R, "belly", s, 22, 28.4, 18, 39, z, z + 3, "dd_hide_dark")
R.box("belly", (-12, 20, -21), (12, 34, -19.6), "dd_void")
for x, y, m in ((-7, 28, "dd_gold"), (3, 23, "dd_dream"), (6, 30, "dd_mint"), (-3, 22, "dd_red")):
    R.box("belly", (x, y, -21.8), (x + 3, y + 3, -20.6), m)

# ---------------------------------------------------------------- neck, head and the funnel snout
R.bone("neck", (0, 38, -20), "body")
R.box("neck", (-13, 30, -30), (13, 50, -18), "dd_hide")
R.bone("head", (0, 40, -30), "neck")
R.box("head", (-15, 34, -44), (15, 54, -27), "dd_hide")
R.box("head", (-11, 52, -41), (11, 58, -30), "dd_hide_dark")
R.box("head", (-12, 30, -44), (12, 35, -30), "dd_gum")                         # roof of the mouth
for x in (-11, -6, 3.6, 8.6):
    R.box("head", (x, 27, -43), (x + 2.4, 31, -40.6), "dd_ivory")
R.bone("eyes", (0, 49, -44), "head")
for s, side in SIDES:
    side_box(R, "eyes", s, 6, 12, 46, 51, -45.2, -43.6, "dd_gold")
    side_box(R, "eyes", s, 8, 10, 46.4, 50.6, -45.8, -45, "black")
    side_box(R, "head", s, 5, 13, 51, 54, -45.6, -43, "dd_hide_dark", rot=("z", 22.5 * s))
    R.bone("ear_" + side, (14 * s, 52, -32), "head")
    side_box(R, "ear_" + side, s, 13, 24, 49, 53, -36, -28, "dd_hide_dark", rot=("z", -22.5 * s))
    side_box(R, "ear_" + side, s, 21, 27, 36, 49, -35, -29, "dd_stripe")
    side_box(R, "ear_" + side, s, 22, 26, 31, 37, -34, -30, "dd_hide_dark")

R.bone("snout", (0, 42, -43), "head")
R.box("snout", (-8, 34, -54), (8, 48, -42), "dd_hide")
R.box("snout", (-8.6, 39, -50), (8.6, 43, -47), "dd_stripe")
R.bone("snout2", (0, 39, -53), "snout")
R.box("snout2", (-6, 32, -63), (6, 43, -52), "dd_hide")
R.bone("snout3", (0, 36, -62), "snout2")
R.box("snout3", (-5, 28, -70), (5, 39, -61), "dd_hide_dark")
for s, side in SIDES:
    side_box(R, "snout3", s, 4, 10, 25, 42, -76, -68, "dd_stripe", rot=("y", -22.5 * s))
R.box("snout3", (-8, 39, -76), (8, 43, -68), "dd_stripe", rot=("x", 22.5))
R.box("snout3", (-8, 24, -76), (8, 28, -68), "dd_stripe", rot=("x", -22.5))
R.box("snout3", (-4.6, 28.4, -71), (4.6, 38.6, -69.6), "dd_void")
R.box("snout3", (-2, 31.5, -71.6), (2, 35.5, -70.6), "dd_dream")

R.bone("jaw", (0, 31, -29), "head")
R.box("jaw", (-13, 23, -45), (13, 28, -28), "dd_hide_dark")
R.box("jaw", (-11, 27.6, -43), (11, 29.4, -29), "dd_gum")
for x in (-12, -7, 4.6, 9.6):
    R.box("jaw", (x, 28, -45), (x + 2.4, 33, -42.6), "dd_ivory")
R.bone("tongue", (0, 29, -36), "jaw")
R.box("tongue", (-5, 28.6, -52), (5, 30.6, -36), "dd_gum")
R.bone("tongue2", (0, 29.5, -51), "tongue")
R.box("tongue2", (-4, 28.4, -62), (4, 30.2, -51), "dd_gum")

# ---------------------------------------------------------------- tail
R.bone("tail", (0, 40, 30), "body")
R.box("tail", (-4, 36, 30), (4, 44, 42), "dd_hide_dark", rot=("x", 22.5))
R.bone("tail2", (0, 35, 41), "tail")
R.box("tail2", (-3, 31, 40), (3, 37, 52), "dd_hide")
R.box("tail2", (-6, 28, 50), (6, 40, 58), "dd_stripe")

# ---------------------------------------------------------------- six stumpy legs
LEGS = (("fr", 1, -13), ("fl", -1, -13), ("mr", 1, 5), ("ml", -1, 5), ("br", 1, 23), ("bl", -1, 23))
for name, s, z in LEGS:
    leg, shin = "leg_" + name, "shin_" + name
    R.bone(leg, (21 * s, 30, z), "turn")
    side_box(R, leg, s, 22, 33, 18, 34, z - 4, z + 4, "dd_hide")
    R.bone(shin, (30 * s, 19, z), leg)
    side_box(R, shin, s, 27, 34, 4, 21, z - 3.4, z + 3.4, "dd_hide_dark")
    side_box(R, shin, s, 25.4, 36, 0, 5, z - 6, z + 4, "dd_hide")
    for k in (0, 3.8, 7.6):
        side_box(R, shin, s, 26 + k, 28.2 + k, 0, 2.6, z - 9, z - 5.6, "dd_ivory")

hitbox_and_shadow(R, 60, 64, 42, 70)


def legs(splay=0.0, fold=0.0, tuck=0.0):
    out = {}
    for name, s, _ in LEGS:
        out["leg_" + name] = (tuck * (1 if name[0] != "b" else -1), 0, splay * s)
        out["shin_" + name] = (-tuck * (1 if name[0] != "b" else -1), 0, -(splay - fold) * s)
    return out


def ears(angle):
    return {"ear_r": (0, 0, angle), "ear_l": (0, 0, -angle)}


def snout(a=0.0, b=0.0, c=0.0, turn=0.0):
    return {"snout": (a, turn * 0.3, 0), "snout2": (b, turn * 0.3, 0), "snout3": (c, turn * 0.3, 0)}


REST = merge({"tongue@s": 0.4, "tongue2@s": 0.4, "jaw": (0, 0, 0)}, legs(), ears(0), snout(), {"eyes@s": 1})

# ---------------------------------------------------------------- animations
idle = R.anim("idle", 3.0, loop="loop", override=False)
wave(idle, "belly", (0.04, 0.05, 0.03), rate=1, base=(1, 1, 1), channel="scale")
bob(idle, "body", 0.8, rate=1)
wave(idle, "neck", (3, 6, 0), rate=1, phase=0.2)
wave(idle, "snout", (6, 4, 0), rate=2)
wave(idle, "snout2", (8, 4, 0), rate=2, phase=0.15)
wave(idle, "snout3", (10, 6, 0), rate=2, phase=0.3)
wave(idle, "jaw", (3, 0, 0), rate=2, base=(3, 0, 0))
wave(idle, "tail", (0, 16, 0), rate=2)
wave(idle, "tail2", (0, 18, 0), rate=2, phase=-0.15)
for s, side in SIDES:
    wave(idle, "ear_" + side, (0, 0, 7 * s), rate=1, phase=0.1 * s)
idle.key("tongue", "scale", 0, (0.4, 0.4, 0.4), "step")

walk = R.anim("walk", 1.0, loop="loop", override=False)
gait(walk, [("leg_" + n, "shin_" + n, p) for n, p in (("fr", 0.0), ("ml", 0.0), ("br", 0.0), ("fl", 0.5),
                                                    ("mr", 0.5), ("bl", 0.5))], swing=22, knee=22)
bob(walk, "body", 1.8, rate=2)
wave(walk, "body", (2, 0, 4), rate=1)
wave(walk, "belly", (0.05, 0.07, 0.02), rate=2, phase=0.2, base=(1, 1, 1), channel="scale")
wave(walk, "neck", (6, 8, 0), rate=1)
wave(walk, "snout2", (12, 0, 0), rate=2, phase=0.2)
wave(walk, "tail", (0, 24, 0), rate=1)
for s, side in SIDES:
    wave(walk, "ear_" + side, (0, 0, 14 * s), rate=2, phase=0.2)

spawn = R.anim("spawn", 2.4)
asleep = merge(REST, legs(48, -20), ears(-20), snout(24, 26, 20),
               {"body@p": (0, -14, 0), "neck": (24, 0, 0), "eyes@s": (1, 0.1, 1), "belly@s": (1.1, 0.82, 1.06)})
seq(spawn, [(0.0, asleep)]
    + shake(0.3, 0.9, 0.2, merge(asleep, {"belly@s": (1.18, 0.9, 1.1)}), merge(asleep, {"belly@s": (1.06, 0.8, 1.04)}))
    + [(1.2, merge(REST, legs(20), {"body@p": (0, -6, 0), "neck": (14, 0, 0), "eyes@s": 1.4})),
       (1.55, merge(REST, legs(-4), ears(34), snout(-30, -30, -20),
                    {"body@p": (0, 3, 0), "neck": (-34, 0, 0), "head": (-18, 0, 0), "jaw": (52, 0, 0),
                     "belly@s": (1.14, 1.12, 1.1), "eyes@s": 1.5, "tongue@s": 1.0, "tongue2@s": 1.0})),
       (1.95, merge(REST, ears(20), {"neck": (-26, 0, 0), "jaw": (44, 0, 0), "tongue@s": 0.9})),
       (2.4, REST)])

# 1.20 to 2.00 the snout sweeps its right to its left, 2.30 to 3.10 back again
snuffle = R.anim("snuffle", 3.4)


def sniff(side, dip=0.0):
    return merge(REST, snout(18 + dip, 6, -12, side * 0.5), ears(12),
                 {"turn": (0, side * 0.22, 0), "neck": (20, side * 0.45, 0), "head": (6, side * 0.35, 0),
                  "jaw": (8, 0, 0)})


seq(snuffle, [(0.0, REST), (0.5, merge(sniff(50), {"neck": (-8, 40, 0)})), (0.95, sniff(82)), (1.2, sniff(75, 4)),
              (1.4, sniff(38, -4)), (1.6, sniff(0, 4)), (1.8, sniff(-38, -4)), (2.0, sniff(-75, 2)),
              (2.15, sniff(-86, -8)), (2.3, sniff(-75, 4)), (2.5, sniff(-38, -4)), (2.7, sniff(0, 4)),
              (2.9, sniff(38, -4)), (3.1, sniff(75)), (3.4, REST)], interp="linear")

# 1.20 and 2.20 it belches a ripple
belch = R.anim("belch", 3.0)
full = merge(REST, snout(-34, -34, -24), ears(-12), legs(8),
             {"neck": (-30, 0, 0), "head": (-16, 0, 0), "belly@s": (1.28, 1.2, 1.18), "body": (-9, 0, 0),
              "jaw": (6, 0, 0), "eyes@s": (1, 0.3, 1)})
out = merge(REST, snout(-48, -30, -16), ears(38), legs(22),
            {"neck": (6, 0, 0), "head": (-8, 0, 0), "belly@s": (0.94, 0.86, 0.96), "body": (8, 0, 0),
             "body@p": (0, -5, -5), "jaw": (58, 0, 0), "eyes@s": 1.5, "tongue@s": 1.0, "tongue2@s": 1.0})
seq(belch, [(0.0, REST), (0.6, merge(full, {"belly@s": (1.18, 1.1, 1.1)})), (1.05, full), (1.2, out),
            (1.45, merge(out, {"jaw": (48, 0, 0), "body@p": (0, -3, -3)})), (2.05, full), (2.2, out),
            (2.5, merge(out, {"jaw": (36, 0, 0), "body@p": (0, -2, -2)})), (3.0, REST)])

# 0.90 it springs, 1.40 it lands on its belly, 1.80 the floor ripples
flop = R.anim("flop", 3.0)
crouch = merge(REST, legs(34, -6), ears(-16), {"body@p": (0, -11, 0), "neck": (12, 0, 0),
                                                "belly@s": (1.12, 0.84, 1.08), "eyes@s": 1.3})
air = merge(REST, legs(58, 24, 22), ears(48), snout(-22, -22, -18),
            {"body": (-10, 0, 0), "neck": (-16, 0, 0), "jaw": (30, 0, 0), "tail": (30, 0, 0)})
splat = merge(REST, legs(66, -8), ears(-30), snout(20, 14, 8),
              {"body": (6, 0, 0), "body@p": (0, -13, 0), "neck": (20, 0, 0), "belly@s": (1.34, 0.66, 1.24),
               "jaw": (26, 0, 0), "eyes@s": (1, 0.25, 1), "tongue@s": 1.0, "tongue2@s": 1.0})
seq(flop, [(0.0, REST), (0.6, crouch), (0.85, merge(crouch, {"body@p": (0, -13, 0)})), (1.05, air),
           (1.25, merge(air, {"body": (8, 0, 0)})), (1.4, splat),
           (1.58, merge(splat, {"belly@s": (1.18, 0.82, 1.12), "body@p": (0, -9, 0)})),
           (1.8, splat), (2.3, merge(REST, legs(30), {"body@p": (0, -8, 0), "belly@s": (1.1, 0.9, 1.06)})),
           (3.0, REST)])

# 0.40 to 2.60 an enormous yawn
drowse = R.anim("drowse", 3.2)
yawn = merge(REST, snout(-42, -38, -30), ears(-26), legs(10),
             {"neck": (-36, 0, 0), "head": (-22, 0, 0), "jaw": (64, 0, 0), "eyes@s": (1.1, 0.12, 1),
              "belly@s": (1.2, 1.16, 1.14), "body": (-7, 0, 0), "tongue@s": 1.0, "tongue2@s": 1.0,
              "tongue": (-16, 0, 0), "tongue2": (-20, 0, 0)})
seq(drowse, [(0.0, REST), (0.45, merge(REST, {"neck": (10, 0, 0), "eyes@s": (1, 0.3, 1)})), (1.0, yawn),
             (1.4, merge(yawn, {"body": (-8, 0, 5), "head": (-20, 0, 9)})),
             (1.9, merge(yawn, {"body": (-7, 0, -5), "head": (-24, 0, -9)})),
             (2.4, merge(yawn, {"body": (-8, 0, 3), "head": (-20, 0, 6)})),
             (2.7, merge(REST, {"jaw": (6, 0, 0), "eyes@s": (1, 0.3, 1), "neck": (12, 0, 0)})), (3.2, REST)])

channel = R.anim("channel", 1.2, loop="loop")
hunger_a = merge(REST, snout(-16, -20, -14), ears(22), legs(12),
                 {"neck": (-12, 9, 0), "jaw": (50, 0, 0), "body": (0, 0, 3), "belly@s": (1.14, 1.1, 1.08),
                  "eyes@s": 1.6, "tongue@s": 1.0, "tongue2@s": 1.0, "tongue": (0, 12, 0), "tongue2": (0, 18, 0)})
hunger_b = merge(REST, snout(-10, -12, -8), ears(6), legs(12),
                 {"neck": (-6, -9, 0), "jaw": (36, 0, 0), "body": (0, 0, -3), "belly@s": (1.03, 1.0, 1.02),
                  "eyes@s": 1.2, "tongue@s": 1.0, "tongue2@s": 1.0, "tongue": (10, -12, 0), "tongue2": (0, -18, 0)})
seq(channel, shake(0.0, 0.9, 0.3, hunger_a, hunger_b) + [(1.2, hunger_a)])

blast = R.anim("blast", 1.5)
seq(blast, [(0.0, hunger_a),
            (0.55, merge(full, {"belly@s": (1.34, 1.28, 1.24), "body@p": (0, 2, 0)})),
            (0.85, merge(full, {"belly@s": (1.46, 1.36, 1.3), "body@p": (0, 4, 0), "eyes@s": (1, 0.1, 1)})),
            (1.0, merge(out, {"belly@s": (0.84, 0.76, 0.9), "jaw": (74, 0, 0), "eyes@s": 2.2,
                              "neck": (-4, 0, 0), "body@p": (0, -6, -8)})),
            (1.2, merge(out, {"belly@s": (0.9, 0.84, 0.94)})),
            (1.5, REST)])

stunned = R.anim("stunned", 2.0, loop="loop")
sick = merge(REST, legs(62, -22), ears(-28), snout(22, 24, 18),
             {"body": (0, 0, 9), "body@p": (0, -13, 0), "neck": (22, -14, 0), "head": (10, -8, 0),
              "jaw": (34, 0, 0), "belly@s": (1.3, 0.96, 1.2), "eyes@s": (1, 0.3, 1), "tongue@s": 1.15,
              "tongue2@s": 1.15, "tongue": (18, -10, 0), "tongue2": (16, -14, 0)})
seq(stunned, [(0.0, sick), (0.5, merge(sick, {"belly@s": (1.36, 1.04, 1.24), "jaw": (40, 0, 0)})),
              (1.0, merge(sick, {"body": (0, 0, 6), "neck": (20, 12, 0), "belly@s": (1.28, 0.94, 1.18)})),
              (1.5, merge(sick, {"belly@s": (1.36, 1.04, 1.24), "neck": (24, 2, 0)})), (2.0, sick)])

death = R.anim("death", 2.4, loop="hold")
seq(death, [(0.0, REST),
            (0.35, merge(full, {"belly@s": (1.34, 1.3, 1.22), "body@p": (0, 6, 0), "eyes@s": 1.8})),
            (0.9, merge(out, legs(20, 0), {"body": (0, 0, 40), "body@p": (6, -4, 0), "turn": (0, 0, 18),
                                           "belly@s": (1.0, 0.9, 1.0)})),
            (1.4, merge(sick, legs(70, 20), {"turn": (0, 0, 34), "body": (0, 0, 14), "belly@s": (0.9, 0.74, 0.94),
                                             "eyes@s": (1, 0.12, 1)})),
            (2.4, merge(sick, legs(78, 30), {"turn": (0, 0, 40), "body": (0, 0, 12), "body@p": (0, -16, 0),
                                             "belly@s": (0.82, 0.6, 0.9), "eyes@s": (1, 0.02, 1),
                                             "neck": (30, -24, 0), "jaw": (48, 0, 0)}))])
death.cues.append({"at": 1.4, "name": "thud", "x": 0, "y": 0.5, "z": 0})

SHOTS = {"spawn": [0, 1.55, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.25, 0.5],
         "snuffle": [0.95, 1.6, 2.15, 2.7], "belch": [1.05, 1.2, 2.2], "flop": [0.85, 1.05, 1.4, 1.8],
         "drowse": [0.45, 1.0, 1.9], "channel": [0, 0.3], "blast": [0.85, 1.0], "stunned": [0, 0.5],
         "death": [0.9, 1.4, 2.4]}

if __name__ == "__main__":
    done(R, (8, 6, 2), SHOTS, (0, 34, -8), 66, yaw=44, pitch=14)
