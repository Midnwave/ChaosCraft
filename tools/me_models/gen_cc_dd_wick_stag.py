#!/usr/bin/env python3
"""The Wick Stag: a tall black stag whose antlers are candelabra, wax running down its neck and a
flame where its heart should be, showing between its ribs (cc_dd_wick_stag).

Front is -Z. About three blocks at the shoulder, nearly six to the flames. Times match WickStag.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_dd_kit import (SIDES, bob, done, gait, hitbox_and_shadow, merge, new_rig, octa, seq,  # noqa: E402
                           shake, side_box, wave)

R = new_rig("cc_dd_wick_stag")
FLAMES = []


def candle(parent, name, x, y, z, height):
    """A candle standing on the antler, with its own flame bone so it can gutter and flare."""
    R.box(parent, (x - 2, y, z - 2), (x + 2, y + height, z + 2), "dd_wax")
    R.box(parent, (x - 2.8, y - 1.2, z - 2.8), (x + 2.8, y + 0.4, z + 2.8), "dd_brass")
    R.box(parent, (x + 1.4, y + height - 4, z - 0.8), (x + 3, y + height - 0.4, z + 0.8), "dd_wax")
    R.box(parent, (x - 0.5, y + height, z - 0.5), (x + 0.5, y + height + 1.2, z + 0.5), "black")
    R.bone(name, (x, y + height + 1, z), parent)
    R.box(name, (x - 1.8, y + height + 1, z - 1.8), (x + 1.8, y + height + 5.4, z + 1.8), "dd_gold",
          rot=("y", 45))
    R.box(name, (x - 0.9, y + height + 5, z - 0.9), (x + 0.9, y + height + 8.6, z + 0.9), "dd_moon")
    FLAMES.append(name)


# ---------------------------------------------------------------- the trunk
R.bone("body", (0, 36, 4), "turn")
R.box("body", (-10, 30, 2), (10, 46, 24), "dd_stag")                           # hindquarters
R.box("body", (-8, 44, 8), (8, 49, 22), "dd_stag_dark")
R.box("body", (-7, 40, -12), (7, 46, 4), "dd_stag_dark")                       # spine
R.box("body", (-11, 40, -18), (11, 50, -8), "dd_stag")                         # withers
R.box("body", (-10, 26, -18), (10, 30, -8), "dd_stag_dark")                    # brisket
for z in (-13, -7, -1):
    for s, side in SIDES:
        side_box(R, "body", s, 7.6, 10, 28, 42, z, z + 2.6, "dd_stagbone")     # ribs
        side_box(R, "body", s, 3, 9, 27, 29.4, z + 0.2, z + 2.4, "dd_stagbone")
R.bone("heart", (0, 34, -7), "body")
octa(R, "heart", (0, 34, -7), 4.6, 4.0, "dd_gold")
R.box("heart", (-2, 37, -9), (2, 41, -5), "dd_gold", rot=("y", 45))
R.box("heart", (-1, 40, -8), (1, 43, -6), "dd_moon")
for x, y, z, h in ((-10.6, 38, 4, 7), (9.6, 36, 14, 9), (-10.6, 40, 17, 5), (9.6, 42, -16, 8)):
    R.box("body", (x, y - h, z), (x + 1, y + 5, z + 3), "dd_wax")
R.bone("tail", (0, 45, 23), "body")
R.box("tail", (-3, 38, 23), (3, 47, 28), "dd_wax", rot=("x", 22.5))
R.box("tail", (-1.6, 32, 27), (1.6, 40, 30), "dd_wax")

# ---------------------------------------------------------------- neck and head
R.bone("neck", (0, 45, -14), "body")
R.box("neck", (-6.4, 41, -22), (6.4, 56, -11), "dd_stag")
R.box("neck", (-5.4, 52, -26), (5.4, 64, -16), "dd_stag")
R.box("neck", (-4, 45, -25), (4, 55, -20), "dd_stag_dark")
for x, y, h in ((-7, 53, 9), (6, 50, 7), (-6.4, 61, 6)):
    R.box("neck", (x, y - h, -20), (x + 1.2, y, -17), "dd_wax")

R.bone("head", (0, 62, -22), "neck")
R.box("head", (-7, 58, -30), (7, 71, -18), "dd_stag")
R.box("head", (-4.6, 58, -40), (4.6, 66, -30), "dd_stag")
R.box("head", (-3.6, 58.6, -45), (3.6, 63.6, -40), "dd_stag_dark")
R.box("head", (-2, 61.6, -46), (2, 64.4, -44.6), "black")
R.box("head", (-5.4, 68, -30.6), (5.4, 72.4, -21), "dd_wax")
R.box("head", (-6.4, 66, -30.8), (-4.6, 70, -29), "dd_wax")
for s, side in SIDES:
    side_box(R, "head", s, 4.4, 7.4, 64.4, 67.4, -31, -29, "dd_gold")
    side_box(R, "head", s, 5.2, 6.4, 64.6, 67.2, -31.6, -30.6, "black")
    side_box(R, "head", s, 6, 15, 67, 70, -24, -20, "dd_stag_dark", rot=("z", 22.5 * s))
R.bone("jaw", (0, 58, -26), "head")
R.box("jaw", (-3.6, 54.6, -42), (3.6, 58.2, -26), "dd_stag_dark")
for x in (-3.4, -0.7, 2):
    R.box("jaw", (x, 57.6, -41.6), (x + 1.4, 60, -40), "dd_stagbone")

# ---------------------------------------------------------------- antlers that carry the candles
for s, side in SIDES:
    antler = "antler_" + side
    R.bone(antler, (5 * s, 70, -23), "head")
    side_box(R, antler, s, 4, 8, 69, 80, -25, -21, "dd_stagbone")
    side_box(R, antler, s, 6, 18, 77, 80.4, -24.6, -21.4, "dd_stagbone")
    side_box(R, antler, s, 15, 19, 78, 86, -24.4, -21.6, "dd_stagbone")
    side_box(R, antler, s, 17, 27, 84, 87, -24.2, -21.8, "dd_stagbone")
    side_box(R, antler, s, 25, 28.4, 85, 90, -24, -22, "dd_stagbone")
    side_box(R, antler, s, 5.4, 8.4, 79, 84, -24, -22, "dd_stagbone")
    side_box(R, antler, s, 10, 12.6, 71, 78, -28, -26, "dd_stagbone")
    side_box(R, antler, s, 8, 12, 76, 79, -28, -23, "dd_stagbone")
    candle(antler, "flame_a_" + side, 26.6 * s, 90, -23, 8)
    candle(antler, "flame_b_" + side, 17 * s, 86, -23, 10)
    candle(antler, "flame_c_" + side, 7 * s, 83.4, -23, 7)

# ---------------------------------------------------------------- legs, long and thin
for name, s, z, hind in (("fr", 1, -13, False), ("fl", -1, -13, False), ("br", 1, 17, True), ("bl", -1, 17, True)):
    leg, shin = "leg_" + name, "shin_" + name
    R.bone(leg, (8 * s, 34, z), "turn")
    side_box(R, leg, s, 6, 12, 18, 36, z - (4 if hind else 3), z + (5 if hind else 3), "dd_stag")
    R.bone(shin, (9 * s, 19, z), leg)
    side_box(R, shin, s, 7, 11, 3, 20, z - 2, z + 2.6, "dd_stag_dark")
    side_box(R, shin, s, 6.4, 11.6, 16, 20, z - 2.6, z + 3.2, "dd_stagbone")
    side_box(R, shin, s, 6, 12, 0, 4.4, z - 4, z + 3, "black")
    side_box(R, shin, s, 6.2, 11.8, 4, 8, z - 2.6, z + 3, "dd_wax")

hitbox_and_shadow(R, 30, 78, 60, 40)


def legs(front=0.0, hind=0.0, fknee=0.0, hknee=0.0):
    out = {}
    for n in ("fr", "fl"):
        out["leg_" + n] = (front, 0, 0)
        out["shin_" + n] = (fknee, 0, 0)
    for n in ("br", "bl"):
        out["leg_" + n] = (hind, 0, 0)
        out["shin_" + n] = (hknee, 0, 0)
    return out


def drop(front=0.0, back=None):
    back = front if back is None else back
    out = {"body@p": (0, -(front + back) / 2, 0)}
    for n in ("fr", "fl"):
        out["leg_" + n + "@p"] = (0, -front, 0)
    for n in ("br", "bl"):
        out["leg_" + n + "@p"] = (0, -back, 0)
    return out


def flames(size):
    if isinstance(size, (int, float)):
        size = (size, size, size)
    return {f + "@s": size for f in FLAMES}


REST = merge(legs(), flames(1), {"neck": (0, 0, 0), "head": (0, 0, 0), "jaw": (0, 0, 0), "body": (0, 0, 0),
                                 "heart@s": 1})


def flicker(anim, base=1.0, amount=0.18, rate=6):
    for i, f in enumerate(FLAMES):
        wave(anim, f, (amount * 0.5, amount, amount * 0.5), rate=rate + i % 3, phase=i * 0.17,
             base=(base, base, base), channel="scale", dt=0.05)


# ---------------------------------------------------------------- animations
idle = R.anim("idle", 3.0, loop="loop", override=False)
flicker(idle)
bob(idle, "body", 0.7, rate=2)
wave(idle, "neck", (4, 7, 0), rate=1)
wave(idle, "head", (5, 6, 4), rate=1, phase=0.2)
wave(idle, "jaw", (3, 0, 0), rate=3, base=(3, 0, 0))
wave(idle, "tail", (6, 14, 0), rate=2)
wave(idle, "heart", (0.14, 0.14, 0.14), rate=4, base=(1, 1, 1), channel="scale")

walk = R.anim("walk", 1.2, loop="loop", override=False)
flicker(walk)
gait(walk, [("leg_fr", "shin_fr", 0.0), ("leg_bl", "shin_bl", 0.05), ("leg_fl", "shin_fl", 0.5),
            ("leg_br", "shin_br", 0.55)], swing=30, knee=38)
bob(walk, "body", 1.6, rate=2)
wave(walk, "neck", (7, 0, 0), rate=2)
wave(walk, "head", (6, 0, 0), rate=2, phase=0.25)
wave(walk, "tail", (14, 0, 0), rate=2)

spawn = R.anim("spawn", 2.4)
lying = merge(REST, legs(-76, 70, 130, -120), drop(22, 22), flames(0.02), {"neck": (54, 0, 0), "head": (20, 0, 0),
                                                                          "heart@s": 0.3})
seq(spawn, [(0.0, lying), (0.45, merge(lying, {"heart@s": 1.5})),
            (0.65, merge(lying, {"heart@s": 0.8})),
            (1.0, merge(REST, legs(-30, 34, 60, -60), drop(10, 14), flames(0.02), {"neck": (20, 0, 0)})),
            (1.35, merge(REST, flames(0.02))),
            (1.6, merge(REST, flames((1.6, 2.4, 1.6)), {"neck": (-24, 0, 0), "head": (-26, 0, 0), "jaw": (34, 0, 0),
                                                        "heart@s": 1.6})),
            (2.0, merge(REST, flames(1.2), {"neck": (-14, 0, 0), "head": (-12, 0, 0), "jaw": (20, 0, 0)})),
            (2.4, REST)])

# 1.40 to 1.75 it goes down the strip with its crown low
charge = R.anim("charge", 3.2)
low = merge(REST, drop(5, 2), flames((0.9, 0.8, 0.9)), {"neck": (58, 0, 0), "head": (6, 0, 0), "body": (8, 0, 0)})
paw = merge(low, {"leg_fr": (-44, 0, 0), "shin_fr": (84, 0, 0)})
scrape = merge(low, {"leg_fr": (22, 0, 0), "shin_fr": (16, 0, 0)})
stretch = merge(low, legs(-58, 52, 14, -14), flames((0.8, 0.6, 2.0)), {"body@p": (0, 4, 0)})
gather_up = merge(low, legs(34, -40, 70, -54), flames((0.8, 0.7, 1.8)), {"body@p": (0, 0, 0)})
seq(charge, [(0.0, REST), (0.4, low), (0.6, paw), (0.8, scrape), (1.0, paw), (1.2, scrape),
             (1.4, gather_up), (1.49, stretch), (1.58, gather_up), (1.67, stretch), (1.76, gather_up),
             (2.05, merge(REST, legs(-26, -14, 6, 24), {"body": (-10, 0, 0), "neck": (-10, 0, 0), "head": (-10, 0, 0),
                                                          "jaw": (26, 0, 0)})),
             (2.6, merge(REST, {"neck": (-6, 0, 0)})), (3.2, REST)], interp="linear")

# 1.20 the crown sweeps right round at head height, 1.90 it comes down ahead
antlers = R.anim("antlers", 3.0)
wound = merge(REST, legs(10, -6), {"turn": (0, 40, 0), "neck": (-6, 62, 0), "head": (-6, 26, -16),
                                   "body": (0, 12, 0)})
swept = merge(REST, legs(-8, 8), flames((1, 0.8, 1.8)), {"turn": (0, -44, 0), "neck": (14, -66, 0),
                                                         "head": (0, -28, 18), "body": (0, -14, 0), "jaw": (30, 0, 0)})
raised = merge(REST, legs(-30, 14, 40, 0), drop(-3, 4), flames((1.3, 1.8, 1.3)),
               {"body": (-18, 0, 0), "neck": (-30, 0, 0), "head": (-24, 0, 0), "jaw": (26, 0, 0)})
driven = merge(REST, legs(-22, 26, 34, -14), drop(11, 0), flames((1.1, 0.5, 1.8)),
               {"body": (18, 0, 0), "neck": (66, 0, 0), "head": (18, 0, 0)})
seq(antlers, [(0.0, REST), (0.6, wound), (1.02, merge(wound, {"turn": (0, 48, 0), "neck": (-8, 68, 0)})),
              (1.2, merge(swept, {"turn": (0, 0, 0), "neck": (4, 0, 0), "head": (-4, 0, 0)})), (1.36, swept),
              (1.62, raised), (1.76, merge(raised, {"body": (-22, 0, 0)})), (1.9, driven), (2.25, driven),
              (3.0, REST)], interp="linear")

# 1.20 and 1.90 both forehooves come down
stomp = R.anim("stomp", 3.0)
reared = merge(REST, legs(-72, 26, 96, -16), drop(-12, 5), flames((1.3, 1.7, 1.3)),
               {"body": (-30, 0, 0), "neck": (-8, 0, 0), "head": (10, 0, 0), "jaw": (34, 0, 0)})
struck = merge(REST, legs(-12, 10, 8, -8), drop(7, 0), flames((1.5, 0.6, 1.5)),
               {"body": (10, 0, 0), "neck": (26, 0, 0), "head": (6, 0, 0)})
seq(stomp, [(0.0, REST), (0.35, merge(REST, drop(6, 6), {"neck": (18, 0, 0)})), (0.9, reared),
            (1.06, merge(reared, {"body": (-34, 0, 0)})), (1.2, struck), (1.42, struck), (1.68, reared),
            (1.76, merge(reared, {"body": (-34, 0, 0)})), (1.9, struck), (2.3, merge(struck, {"neck": (16, 0, 0)})),
            (3.0, REST)], interp="linear")

# 0.40 the flames go out, and it paces round you in the dark
snuff = R.anim("snuff", 3.2)
dark = merge(REST, flames(0.1), drop(4, 4), {"neck": (30, 0, 0), "head": (-22, 0, 0), "heart@s": 0.45})


def pace(phase):
    s = 1 if phase % 2 else -1
    return merge(dark, {"leg_fr": (20 * s, 0, 0), "leg_bl": (20 * s, 0, 0), "leg_fl": (-20 * s, 0, 0),
                        "leg_br": (-20 * s, 0, 0), "shin_fr": (26 if s < 0 else 4, 0, 0),
                        "shin_fl": (26 if s > 0 else 4, 0, 0), "shin_br": (-26 if s < 0 else -4, 0, 0),
                        "shin_bl": (-26 if s > 0 else -4, 0, 0)})


frames = [(0.0, REST), (0.3, merge(REST, flames((1.8, 2.2, 1.8)), {"neck": (-14, 0, 0)})), (0.55, dark)]
frames += [(round(0.9 + 0.28 * i, 3), pace(i)) for i in range(7)]
frames += [(2.7, merge(dark, {"head": (-16, 0, 0)})), (2.92, merge(REST, flames((1.6, 2.2, 1.6)), {"jaw": (24, 0, 0)})),
           (3.2, REST)]
seq(snuff, frames)

channel = R.anim("channel", 1.2, loop="loop")
bugle = merge(REST, legs(8, -6), flames((1.5, 2.4, 1.5)), {"neck": (-26, 0, 0), "head": (-30, 0, 6),
                                                           "jaw": (38, 0, 0), "heart@s": 1.5})
breathe = merge(REST, legs(8, -6), flames((1.2, 1.5, 1.2)), {"neck": (-20, 0, 0), "head": (-22, 0, -6),
                                                             "jaw": (22, 0, 0), "heart@s": 1.1})
seq(channel, [(0.0, bugle), (0.3, breathe), (0.6, bugle), (0.9, breathe), (1.2, bugle)])

blast = R.anim("blast", 1.5)
drawn = merge(REST, legs(-20, 26, 30, -28), drop(8, 8), flames(0.25), {"neck": (52, 0, 0), "head": (16, 0, 0),
                                                                      "heart@s": 1.5})
flare = merge(reared, flames((1.8, 2.8, 1.8)), {"neck": (-36, 0, 0), "head": (-30, 0, 0), "jaw": (46, 0, 0),
                                                "heart@s": 1.7})
seq(blast, [(0.0, bugle), (0.6, drawn), (0.85, merge(drawn, {"body@p": (0, -10, 0)})), (1.0, flare),
            (1.2, merge(flare, flames((1.5, 2.2, 1.5)))), (1.5, REST)])

stunned = R.anim("stunned", 2.0, loop="loop")
knees = merge(REST, legs(-52, 8, 104, -8), drop(13, 1), flames((0.6, 0.35, 0.6)),
              {"body": (16, 0, 0), "neck": (50, 14, 0), "head": (8, 10, 24), "jaw": (26, 0, 0), "heart@s": 0.6})
seq(stunned, [(0.0, knees), (0.5, merge(knees, {"neck": (54, 0, 0), "head": (14, 0, 6)}, flames(0.45))),
              (1.0, merge(knees, {"neck": (50, -14, 0), "head": (8, -10, -24)})),
              (1.5, merge(knees, {"neck": (46, 0, 0), "head": (2, 0, -6)}, flames(0.75))), (2.0, knees)])

death = R.anim("death", 2.4, loop="hold")
seq(death, [(0.0, REST),
            (0.4, merge(reared, flames((1.8, 2.6, 1.8)), {"neck": (-34, 0, 0)})),
            (1.1, merge(knees, legs(-72, 30, 130, -50), drop(19, 8), {"body": (20, 0, 8)})),
            (1.7, merge(lying, flames((0.5, 0.3, 0.5)), {"turn": (0, 0, 26), "neck": (56, 22, 0),
                                                         "head": (14, 16, 30), "heart@s": 0.3})),
            (2.4, merge(lying, flames(0.02), {"turn": (0, 0, 32), "neck": (62, 30, 0), "head": (16, 22, 40),
                                              "jaw": (30, 0, 0), "heart@s": 0.02}))])
death.cues.append({"at": 1.7, "name": "thud", "x": 0, "y": 0.5, "z": 0})

SHOTS = {"spawn": [0, 1.0, 1.6, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.3, 0.6],
         "charge": [0.6, 1.4, 1.49, 2.05], "antlers": [1.02, 1.2, 1.36, 1.9], "stomp": [1.06, 1.2],
         "snuff": [0.3, 1.18, 1.46], "channel": [0, 0.3], "blast": [0.85, 1.0], "stunned": [0, 1.0],
         "death": [1.1, 1.7, 2.4]}

if __name__ == "__main__":
    done(R, (7, 8, 2), SHOTS, (0, 48, -6), 64, yaw=52, pitch=12)
