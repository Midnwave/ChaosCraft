#!/usr/bin/env python3
"""Oompah, the Tuba Hippo: the school band in one very round player (cc_tu_tuba_hippo).

Front is -Z. About 5 blocks tall with the horn. Times match OompahHippo.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "tutorial"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import SIDES, TAU, finish, gait, hitbox_and_shadow, new_rig, octa, seq, wave, bob  # noqa: E402
import gen_cc_tu_kit as tu  # noqa: E402

R = new_rig("cc_tu_tuba_hippo")

# ---------------------------------------------------------------- legs in big shiny band shoes
R.bone("hips", (0, 18, 0), "turn")
for s, side in SIDES:
    leg = "leg_" + side
    x = 9.5 * s
    R.bone(leg, (x, 18, 1), "turn")
    R.box(leg, (x - 6, 4, -4.5), (x + 6, 20, 7.5), "navy")
    R.box(leg, (x + 5.6 * s, 4, 0), (x + 6.4 * s, 20, 3), "goldstar")
    R.box(leg, (x - 6.8, 0, -9.5), (x + 6.8, 5, 8), "black")
    R.box(leg, (x - 6, 4.6, -8.5), (x + 6, 6.4, 6.5), "black")
    R.box(leg, (x - 5, 5, -9.9), (x + 5, 6, -9.3), "white_felt")

# ---------------------------------------------------------------- a very round middle in a red jacket
R.bone("body", (0, 18, 0), "turn")
tu.blob(R, "body", (0, 30, 0), (17, 14, 14), "band_red", pinch=0.74)
tu.blob(R, "body", (0, 40, 0), (15, 9, 12), "band_red", pinch=0.74)
R.box("body", (-17.6, 20.5, -11), (17.6, 24.5, 11), "white_felt")          # belt
R.box("body", (-4, 20, -14.8), (4, 25.4, -13.4), "goldstar")               # buckle
for y in (28.5, 34.5, 40.5):
    for x in (-6, 6):
        z = -14.6 if y < 38 else -12.8
        R.box("body", (x - 1.6, y - 1.6, z - 0.6), (x + 1.6, y + 1.6, z + 1.2), "goldstar")
    z = -14.3 if y < 38 else -12.5
    R.box("body", (-6, y - 0.6, z), (6, y + 0.6, z + 0.8), "white_felt")   # frogging
for s, side in SIDES:
    R.box("body", (10 * s, 45, -8), (18 * s, 48.4, 8), "goldstar")         # epaulettes
    for k in range(4):
        R.box("body", (17.4 * s, 41.5, -6.5 + k * 3.6), (18.6 * s, 45.4, -4.9 + k * 3.6), "horn_brass")
tu.blob(R, "body", (0, 27, 13), (6, 6, 5), "hippo")                        # little tail end

# ---------------------------------------------------------------- arms
for s, side in SIDES:
    arm, fore = "arm_" + side, "fore_" + side
    R.bone(arm, (16 * s, 43, 0), "body")
    R.box(arm, (14 * s, 31, -5), (23 * s, 46, 5), "band_red")
    R.box(arm, (14.6 * s, 29.5, -4.4), (22.4 * s, 32, 4.4), "goldstar")
    R.bone(fore, (18.5 * s, 31, 0), arm)
    R.box(fore, (15 * s, 19, -4.2), (22.2 * s, 31, 4.2), "hippo")
    R.box(fore, (14.2 * s, 13.5, -5), (23 * s, 20.5, 5), "white_felt")     # gloves
    R.box(fore, (13.2 * s, 15, -6), (16 * s, 18.5, -2), "white_felt")

# ---------------------------------------------------------------- head
R.bone("head", (0, 46, -1), "body")
R.box("head", (-12, 45, -11), (12, 61, 9), "hippo")
R.box("head", (-13.5, 47, -9), (13.5, 58, 7), "hippo")
R.box("head", (-13, 48, -25), (13, 57, -10), "hippo_light")                # snout
R.box("head", (-11.5, 56.5, -24), (11.5, 58.6, -11), "hippo_light")
for s, side in SIDES:
    R.box("head", (4 * s, 58, -24.6), (9.4 * s, 61, -19), "hippo_light")   # nostrils
    R.box("head", (5.4 * s, 60.6, -23.4), (8 * s, 61.4, -20.6), "mouth")
    tu.eye(R, "head", 6.4 * s, 62.5, -13, w=6, h=7, look=-0.6 * s)
    R.box("head", (2.8 * s, 58.4, -11.4), (10.4 * s, 66.6, -7), "hippo")
    R.bone("ear_" + side, (11.5 * s, 59, 2), "head")
    R.box("ear_" + side, (10 * s, 58, 0), (16 * s, 65, 4), "hippo")
    R.box("ear_" + side, (11.6 * s, 59.4, -0.6), (14.6 * s, 63.4, 0.4), "pink")
    R.box("head", (8.5 * s, 49, -25.4), (10.5 * s, 51, -24.8), "pink")     # rosy bit
R.bone("jaw", (0, 48, -9), "head")
R.box("jaw", (-11.5, 41, -23.5), (11.5, 48, -8), "hippo_light")
R.box("jaw", (-9.5, 47.6, -22), (9.5, 48.4, -10), "mouth")
R.box("jaw", (-4.5, 47.9, -21), (4.5, 49, -12), "tongue")
for s, side in SIDES:
    R.box("jaw", (6 * s, 48, -22.6), (9 * s, 51.6, -19.8), "eye_white")    # two stubby tusks

# ---------------------------------------------------------------- tall band hat with a plume
R.bone("hat", (0, 61, 1), "head")
octa(R, "hat", (0, 68, 1), 9.0, 7.0, "band_red")
octa(R, "hat", (0, 62.4, 1), 9.6, 1.6, "black")
octa(R, "hat", (0, 74.4, 1), 9.6, 1.0, "goldstar")
R.box("hat", (-7, 61, -12.5), (7, 62.4, -7), "black")                      # peak
tu.star(R, "hat", (0, 68.5, -8.8), 4.2)
R.bone("plume", (0, 75, 1), "hat")
for y, r in ((77, 2.4), (80.5, 3.6), (84.5, 3.9), (88, 3.0), (90.6, 1.6)):
    octa(R, "plume", (0, y, 1), r, 2.0, "white_felt")

# ---------------------------------------------------------------- the sousaphone
R.bone("horn", (0, 34, 0), "body")
RING = [(-18.6, 46, 2), (-12, 40, -15.4), (2, 31, -17.6), (16, 25, -13.5), (20.5, 24, 2), (13, 27, 16),
        (-4, 35, 17.5), (-17, 43, 13)]
for i, p in enumerate(RING):
    tu.pipe(R, "coil_%d" % i, "horn", p, RING[(i + 1) % len(RING)], 2.7, "horn_brass", over=1.8)
    octa(R, "horn", p, 3.3, 1.6, "horn_brass_dark")
NECK = [(-17, 43, 13), (-20, 58, 14), (-21, 72, 11), (-20, 80, 3), (-18, 82, -6)]
for i in range(len(NECK) - 1):
    tu.pipe(R, "neck_%d" % i, "horn", NECK[i], NECK[i + 1], 3.1 + i * 0.25, "horn_brass", over=2.0)
tu.pipe(R, "mouthpipe", "horn", (-12, 40, -15.4), (-7, 46, -24.5), 1.3, "horn_brass", over=0.6)
for k, x in enumerate((-2.5, 1.5, 5.5)):                                     # valves
    R.box("horn", (x - 1.2, 30 - k * 1.6, -20.6), (x + 1.2, 37 - k * 1.6, -18), "horn_brass_dark")
    R.box("horn", (x - 1.5, 37 - k * 1.6, -20.9), (x + 1.5, 38.6 - k * 1.6, -17.7), "white_felt")
R.bone("bell", (-18, 82, -5), "horn")
for z, r, half, mat in ((-8, 5.4, 3.0, "horn_brass"), (-13, 8.0, 2.4, "horn_brass"),
                        (-17, 11.6, 2.0, "horn_brass"), (-19.6, 14.8, 1.0, "horn_brass_dark")):
    octa(R, "bell", (-18, 82, z), r, half, mat, axis="z")
octa(R, "bell", (-18, 82, -20.4), 11.4, 0.4, "brass", axis="z")
octa(R, "bell", (-18, 82, -20.9), 5.0, 0.4, "black", axis="z")

# ---------------------------------------------------------------- notes that pop out of the bell
for i in range(3):
    n = "puff_%d" % i
    R.bone(n, (-18, 82, -24), "bell")
    cx, cy = -18 + (-9, 1, 10)[i], 82 + (5, -7, 8)[i]
    octa(R, n, (cx, cy, -26), 3.0, 1.0, "purple" if i == 1 else "ink", axis="z")
    R.box(n, (cx + 1.8, cy, -26.6), (cx + 3.2, cy + 11, -25.4), "ink")
    R.box(n, (cx + 3, cy + 8, -26.5), (cx + 7, cy + 11, -25.5), "ink")

tu.dizzy(R, 80, 17, -2)
hitbox_and_shadow(R, 40, 62, 54, 48)

# ---------------------------------------------------------------- animations
idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "body", 0.9, rate=2)
wave(idle, "body", (0, 0, 2))
wave(idle, "head", (3, 0, -3), phase=0.2)
wave(idle, "jaw", (2, 0, 0), rate=2)
wave(idle, "plume", (0, 0, 10), rate=2, phase=0.3)
wave(idle, "arm_r", (0, 0, 5), rate=2)
wave(idle, "arm_l", (0, 0, -5), rate=2)
wave(idle, "bell", (0, 6, 0))
wave(idle, "ear_r", (0, 0, 12), rate=3)
wave(idle, "ear_l", (0, 0, -12), rate=3)

walk = R.anim("walk", 1.0, loop="loop", override=False)
gait(walk, [("leg_r", None, 0.0), ("leg_l", None, 0.5)], swing=30)
bob(walk, "body", 2.0, rate=2)
wave(walk, "body", (0, 0, 7))
wave(walk, "head", (5, 0, -5), rate=2)
wave(walk, "arm_r", (-24, 0, 4), rate=1, phase=0.5)
wave(walk, "arm_l", (-24, 0, -4), rate=1)
wave(walk, "plume", (14, 0, 8), rate=2, phase=0.25)

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, {"turn@p": (0, 70, 0), "body@s": (0.9, 1.15, 0.9), "arm_r": (0, 0, 130), "arm_l": (0, 0, -130),
           "leg_r": (-25, 0, 8), "leg_l": (-25, 0, -8), "plume": (-30, 0, 0)}),
    (0.55, {"turn@p": (0, 0, 0), "body@s": (1.22, 0.72, 1.22), "head@p": (0, -4, 0), "arm_r": (0, 0, 60),
            "arm_l": (0, 0, -60), "jaw": (20, 0, 0), "hat@p": (0, 12, 0), "plume": (30, 0, 0)}),
    (0.9, {"body@s": (0.92, 1.12, 0.92), "arm_r": (0, 0, 24), "arm_l": (0, 0, -24), "hat@p": (0, 4, 0)}),
    (1.2, {"body@s": 1.0, "head": (-18, 0, 0), "jaw": (32, 0, 0), "bell@s": 1.35, "arm_r": (-70, 0, 0),
           "arm_l": (-70, 0, 0)}),
    (1.7, {"head": (6, 0, 0), "bell@s": 1.0, "arm_r": (-10, 0, 0), "arm_l": (-10, 0, 0)}),
    (2.4, {}),
])


def notes(anim, at):
    """The little notes fly out of the bell from time `at`."""
    for i in range(3):
        n = "puff_%d" % i
        start = at + i * 0.09
        end = min(anim.length, start + 0.6)
        anim.key(n, "scale", 0, (0, 0, 0), "step")
        anim.key(n, "scale", start, (0.4, 0.4, 0.4), "linear")
        anim.key(n, "scale", (start + end) / 2 - 0.06, (1.2, 1.2, 1.2), "linear")
        anim.key(n, "scale", end, (0, 0, 0), "linear")
        anim.key(n, "position", start, (0, 0, 0), "linear")
        anim.key(n, "position", end, ((-10, 2, 11)[i], (8, -6, 10)[i], -34), "linear")


blare = R.anim("blare", 2.4)
seq(blare, [
    (0.0, {}),
    (0.5, {"head": (-14, 0, 0), "body": (-8, 0, 0), "body@s": (1.08, 1.02, 1.1), "arm_r": (-30, 0, 24),
           "arm_l": (-30, 0, -24), "jaw": (6, 0, 0)}),
    (1.05, {"head": (-22, 0, 0), "body": (-14, 0, 0), "body@s": (1.2, 1.06, 1.24), "arm_r": (-44, 0, 30),
            "arm_l": (-44, 0, -30), "bell@s": 0.82, "bell": (-10, 0, 0)}),
    (1.3, {"head": (8, 0, 0), "body": (12, 0, 0), "body@s": (0.9, 0.98, 0.86), "bell@s": 1.55,
           "jaw": (22, 0, 0), "arm_r": (-70, 0, 8), "arm_l": (-70, 0, -8), "bell": (10, 0, 0),
           "plume": (34, 0, 0)}),
    (1.55, {"head": (6, 0, 0), "body": (10, 0, 0), "bell@s": 1.35, "jaw": (20, 0, 0), "arm_r": (-68, 0, 8),
            "arm_l": (-68, 0, -8)}),
    (2.4, {}),
])
notes(blare, 1.28)

oompah = R.anim("oompah", 2.6)
lift_r = {"leg_r": (-55, 0, 0), "leg_r@p": (0, 6, 0), "body": (-6, 0, -10), "arm_r": (-20, 0, 70),
          "arm_l": (-20, 0, -30), "head": (-10, 0, 6)}
lift_l = {"leg_l": (-55, 0, 0), "leg_l@p": (0, 6, 0), "body": (-6, 0, 10), "arm_l": (-20, 0, -70),
          "arm_r": (-20, 0, 30), "head": (-10, 0, -6)}
stamp = {"body@s": (1.15, 0.86, 1.15), "body@p": (0, -4, 0), "head": (14, 0, 0), "jaw": (26, 0, 0),
         "bell@s": 1.3, "arm_r": (-10, 0, 20), "arm_l": (-10, 0, -20)}
seq(oompah, [(0.0, {}), (0.75, lift_r), (0.95, lift_r), (1.1, stamp), (1.3, {"bell@s": 1.0}), (1.65, lift_l),
             (1.78, lift_l), (1.9, stamp), (2.15, {"body@s": (0.97, 1.03, 0.97)}), (2.6, {})])
notes(oompah, 1.1)

bellyflop = R.anim("bellyflop", 2.6)
seq(bellyflop, [
    (0.0, {}),
    (0.45, {"body@s": (1.14, 0.84, 1.14), "body@p": (0, -5, 0), "leg_r@s": (1, 0.8, 1), "leg_l@s": (1, 0.8, 1),
            "arm_r": (40, 0, 30), "arm_l": (40, 0, -30), "head": (10, 0, 0)}),
    (0.8, {"turn@p": (0, 26, 0), "turn": (20, 0, 0), "arm_r": (-150, 0, 20), "arm_l": (-150, 0, -20),
           "leg_r": (30, 0, 6), "leg_l": (30, 0, -6), "jaw": (22, 0, 0)}),
    (1.15, {"turn@p": (0, 34, 4), "turn": (62, 0, 0), "arm_r": (-140, 0, 46), "arm_l": (-140, 0, -46),
            "leg_r": (38, 0, 12), "leg_l": (38, 0, -12), "head": (-30, 0, 0), "jaw": (30, 0, 0),
            "plume": (-40, 0, 0)}),
    (1.4, {"turn@p": (0, 17, 6), "turn": (88, 0, 0), "body@s": (1.2, 1.0, 0.82), "arm_r": (-120, 0, 70),
           "arm_l": (-120, 0, -70), "leg_r": (6, 0, 20), "leg_l": (6, 0, -20), "head": (-58, 0, 0),
           "jaw": (34, 0, 0), "plume": (20, 0, 0)}),
    (1.6, {"turn@p": (0, 17, 6), "turn": (88, 0, 0), "arm_r": (-110, 0, 70), "arm_l": (-110, 0, -70),
           "leg_r": (-12, 0, 18), "leg_l": (-12, 0, -18), "head": (-52, 0, 0), "jaw": (10, 0, 0)}),
    (2.05, {"turn@p": (0, 8, 3), "turn": (34, 0, 0), "arm_r": (-60, 0, 30), "arm_l": (-60, 0, -30),
            "head": (-14, 0, 0)}),
    (2.6, {}),
])

note = R.anim("note", 1.2)
seq(note, [
    (0.0, {}),
    (0.35, {"head": (-16, 0, 0), "body": (-8, 0, 0), "body@s": (1.14, 1.03, 1.18), "bell@s": 0.85,
            "arm_r": (-46, 0, 10), "arm_l": (-46, 0, -10)}),
    (0.5, {"head": (8, 0, 0), "body": (8, 0, 0), "body@s": (0.92, 0.98, 0.9), "bell@s": 1.5, "jaw": (16, 0, 0),
           "arm_r": (-56, 0, 6), "arm_l": (-56, 0, -6)}),
    (0.8, {"bell@s": 1.1, "arm_r": (-30, 0, 0), "arm_l": (-30, 0, 0)}),
    (1.2, {}),
])
notes(note, 0.46)

channel = R.anim("channel", 1.6, loop="loop")
play = {"arm_r": (-58, -10, 6), "arm_l": (-58, 10, -6), "fore_r": (-40, 0, 0), "fore_l": (-40, 0, 0)}
seq(channel, [
    (0.0, dict(play, **{"body": (0, 0, -7), "head": (-6, 0, 6), "body@s": (1.0, 1.0, 1.0), "leg_r": (-8, 0, 0)})),
    (0.4, dict(play, **{"body@p": (0, -2.5, 0), "body@s": (1.12, 0.98, 1.14), "jaw": (10, 0, 0),
                        "bell@s": 1.22, "fore_r": (-52, 0, 0)})),
    (0.8, dict(play, **{"body": (0, 0, 7), "head": (-6, 0, -6), "body@s": (1.0, 1.0, 1.0), "leg_l": (-8, 0, 0)})),
    (1.2, dict(play, **{"body@p": (0, -2.5, 0), "body@s": (1.12, 0.98, 1.14), "jaw": (10, 0, 0),
                        "bell@s": 1.22, "fore_l": (-52, 0, 0)})),
    (1.6, dict(play, **{"body": (0, 0, -7), "head": (-6, 0, 6), "body@s": (1.0, 1.0, 1.0), "leg_r": (-8, 0, 0)})),
])
notes(channel, 0.4)

blast = R.anim("blast", 1.6)
seq(blast, [
    (0.0, {}),
    (0.55, {"head": (-20, 0, 0), "body": (-12, 0, 0), "body@s": (1.28, 1.08, 1.34), "bell@s": 0.75,
            "arm_r": (-30, 0, 40), "arm_l": (-30, 0, -40)}),
    (0.9, {"head": (-24, 0, 0), "body": (-16, 0, 0), "body@s": (1.42, 1.12, 1.5), "bell@s": 0.7,
           "arm_r": (-30, 0, 48), "arm_l": (-30, 0, -48), "hat@p": (0, 2, 0)}),
    (1.05, {"head": (16, 0, 0), "body": (18, 0, 0), "body@s": (0.82, 0.96, 0.76), "bell@s": 2.2,
            "jaw": (38, 0, 0), "arm_r": (-90, 0, 40), "arm_l": (-90, 0, -40), "hat@p": (0, 16, 0),
            "plume": (50, 0, 0), "leg_r": (20, 0, 8), "leg_l": (20, 0, -8)}),
    (1.6, {}),
])
notes(blast, 1.02)

stunned = R.anim("stunned", 2.0, loop="loop")
sat = {"body@p": (0, -13, 2), "hips@p": (0, -10, 0), "leg_r": (-86, 0, 14), "leg_l": (-86, 0, -14),
       "leg_r@p": (0, -10, 0), "leg_l@p": (0, -10, 0), "arm_r": (10, 0, 34), "arm_l": (10, 0, -34),
       "jaw": (20, 0, 0), "hat": (0, 0, 24), "hat@p": (6, -2, 0), "bell": (26, 0, 0), "plume": (0, 0, 50)}
seq(stunned, [
    (0.0, dict(sat, **{"body": (-8, 0, 6), "head": (14, 0, 12)})),
    (0.5, dict(sat, **{"body": (-4, 0, 0), "head": (20, 16, 0), "jaw": (26, 0, 0)})),
    (1.0, dict(sat, **{"body": (-8, 0, -6), "head": (14, 0, -12)})),
    (1.5, dict(sat, **{"body": (-4, 0, 0), "head": (20, -16, 0), "jaw": (26, 0, 0)})),
    (2.0, dict(sat, **{"body": (-8, 0, 6), "head": (14, 0, 12)})),
])
tu.circle_stars(stunned)

death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, {}),
    (0.4, {"body@s": (1.3, 1.1, 1.3), "head": (-24, 0, 0), "jaw": (36, 0, 0), "arm_r": (-30, 0, 90),
           "arm_l": (-30, 0, -90), "bell@s": 1.7, "hat@p": (0, 14, 0)}),
    (0.9, {"turn": (-30, 0, 0), "turn@p": (0, 4, 4), "body@s": 1.0, "arm_r": (-90, 0, 70),
           "arm_l": (-90, 0, -70), "leg_r": (-30, 0, 8), "leg_l": (-30, 0, -8), "hat@p": (0, 8, 12),
           "hat": (-60, 0, 20)}),
    (1.35, {"turn": (-86, 0, 0), "turn@p": (0, 17, 8), "arm_r": (-30, 0, 100), "arm_l": (-30, 0, -100),
            "leg_r": (-50, 0, 14), "leg_l": (-50, 0, -14), "jaw": (30, 0, 0), "hat@p": (8, -10, 20),
            "hat": (-30, 0, 50)}),
    (1.55, {"turn": (-74, 0, 0), "turn@p": (0, 17, 8), "arm_r": (-40, 0, 90), "arm_l": (-40, 0, -90),
            "leg_r": (-70, 0, 14), "leg_l": (-70, 0, -14), "hat@p": (10, -12, 22), "hat": (-20, 0, 60)}),
    (1.85, {"turn": (-86, 0, 0), "turn@p": (0, 17, 8), "arm_r": (-20, 0, 100), "arm_l": (-20, 0, -100),
            "leg_r": (-40, 0, 16), "leg_l": (-40, 0, -16), "jaw": (24, 0, 0), "hat@p": (12, -14, 22),
            "hat": (-10, 0, 66)}),
    (2.4, {"turn": (-86, 0, 0), "turn@p": (0, 17, 8), "arm_r": (-10, 0, 104), "arm_l": (-10, 0, -104),
           "leg_r": (-22, 0, 18), "leg_l": (-58, 0, -12), "jaw": (30, 0, 0), "hat@p": (12, -14, 22),
           "hat": (-10, 0, 66), "body@s": (1.1, 1.0, 0.9)}),
])
notes(death, 0.4)

R.hide_unused(("dizzy",))
for a in R.anims:                                   # the notes only show while it is blowing
    for i in range(3):
        if ("puff_%d" % i, "scale") not in a.channels:
            a.key("puff_%d" % i, "scale", 0, (0, 0, 0), "step")

SHOTS = {"spawn": [0, 0.55, 0.9, 1.2, 2.4], "idle": [0, 0.6, 1.2], "walk": [0, 0.25, 0.75],
         "blare": [0.5, 1.05, 1.3, 1.55], "oompah": [0.85, 1.1, 1.65, 1.9], "bellyflop": [0.45, 0.8, 1.15, 1.4, 2.05],
         "note": [0.35, 0.5, 0.75], "channel": [0, 0.4, 0.8], "blast": [0.9, 1.05, 1.2], "stunned": [0, 0.5, 1.0],
         "death": [0.4, 0.9, 1.35, 2.4]}

if __name__ == "__main__":
    finish(R, (7, 7, 1.5), SHOTS, (0, 50, 0), 56, yaw=34, pitch=14)
