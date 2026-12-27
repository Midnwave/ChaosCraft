#!/usr/bin/env python3
"""Munch, the Hungry Satchel: a school bag that has started eating more than homework
(cc_tu_hungry_satchel).

Front is -Z. About 3.5 blocks tall. Times match MunchSatchel.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "tutorial"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import SIDES, TAU, finish, gait, hitbox_and_shadow, new_rig, octa, seq, wave, bob  # noqa: E402
import gen_cc_tu_kit as tu  # noqa: E402

R = new_rig("cc_tu_hungry_satchel")

# ---------------------------------------------------------------- stubby legs in trainers
for s, side in SIDES:
    leg = "leg_" + side
    x = 9 * s
    R.bone(leg, (x, 12, 2), "turn")
    R.box(leg, (x - 3.4, 3, -1.4), (x + 3.4, 13, 5.4), "satchel_dark")
    R.box(leg, (x - 4.8, 0, -7), (x + 4.8, 5, 6.6), "blue")
    R.box(leg, (x - 4.4, 4.4, -5.6), (x + 4.4, 6, 3), "white_felt")
    R.box(leg, (x - 5, 0, -7.2), (x + 5, 1.6, 6.8), "white_felt")

# ---------------------------------------------------------------- the bag
R.bone("bag", (0, 11, 2), "turn")
R.box("bag", (-18, 11, -10), (18, 33, 14), "satchel")
R.box("bag", (-16.5, 9, -8.5), (16.5, 12, 12.5), "satchel_dark")
for s, side in SIDES:
    R.box("bag", (17.4 * s, 13, -6), (21.4 * s, 27, 8), "satchel")            # side pockets
    R.box("bag", (17.4 * s, 26, -6.6), (22 * s, 30, 8.6), "satchel_dark")
    R.box("bag", (21 * s, 25, -1), (22.6 * s, 28.4, 3), "gold")
R.box("bag", (-12, 13, -13), (12, 25, -9), "satchel_dark")                    # front pocket
R.box("bag", (-12.6, 24, -13.8), (12.6, 27.4, -9), "satchel")
R.box("bag", (-2.4, 22.4, -14.6), (2.4, 26, -13.4), "gold")
R.box("bag", (-8, 15, -13.6), (6, 20.6, -12.8), "paper")                      # name tag
R.box("bag", (8, 14, -13.6), (10.6, 23, -13), "yellow")                       # a pencil tucked in
R.box("bag", (8, 23, -13.6), (10.6, 25, -13), "pink")
# mouth: inside of the bag and lower teeth
R.box("bag", (-16, 32.4, -8), (16, 33.6, 12), "mouth")
for i in range(7):
    x = -15 + i * 5
    R.box("bag", (x - 1.6, 33, -9.6), (x + 1.6, 36.8 if i % 2 == 0 else 35.4, -7.6), "eye_white")
for s, side in SIDES:
    for z in (-3, 3):
        R.box("bag", (14.8 * s, 33, z - 1.4), (16.4 * s, 36, z + 1.4), "eye_white")
R.bone("licker", (0, 33, 4), "bag")
R.box("licker", (-6, 33.4, -10), (6, 35, 8), "tongue")
R.box("licker", (-5, 30, -12.6), (5, 34.6, -9.6), "tongue")
R.box("licker", (-0.5, 34.8, -8), (0.5, 35.3, 6), "mouth")

# ---------------------------------------------------------------- the flap: its top jaw, with eyes
R.bone("flap", (0, 34, 14), "bag", rotation=(22.5 * 0 - 20, 0, 0))
R.box("flap", (-18.6, 37, -11), (18.6, 46, 15), "satchel")
R.box("flap", (-16.5, 45, -8), (16.5, 49, 12), "satchel")
R.box("flap", (-19, 33, -13), (19, 40, -10), "satchel_dark")                  # the lip of the flap
R.box("flap", (-16, 36.2, -9), (16, 37.4, 12), "mouth")
for i in range(6):
    x = -12.5 + i * 5
    R.box("flap", (x - 1.6, 32.4 if i % 2 else 31, -12.4), (x + 1.6, 37, -10.4), "eye_white")
for s, side in SIDES:
    R.box("flap", (6 * s, 32, -13.6), (11 * s, 40, -13), "satchel_dark")      # straps with buckles
    R.box("flap", (6.6 * s, 33.4, -14.6), (10.4 * s, 37.4, -13.4), "gold")
    R.box("flap", (7.6 * s, 34.4, -15), (9.4 * s, 36.4, -14.4), "satchel_dark")
    R.box("flap", (3.4 * s, 44, -14), (13.4 * s, 55, -9), "satchel")          # eye bumps
    tu.eye(R, "flap", 8.4 * s, 50, -16, w=8, h=9, look=-0.9 * s)
    R.box("flap", (3 * s, 54.6, -16.6), (13.8 * s, 57, -13), "satchel_dark")
for i in range(12):                                                           # stitching
    R.box("flap", (-17 + i * 3, 41, -11.6), (-15.6 + i * 3, 41.8, -11), "paper")
R.box("flap", (-7, 48.6, -1), (7, 52, 3), "satchel_dark")                     # carry handle
for s, side in SIDES:
    R.box("flap", (5 * s, 46, -1), (7.4 * s, 50, 3), "satchel_dark")

# ---------------------------------------------------------------- strap arms with buckle fists
for s, side in SIDES:
    arm, fore = "arm_" + side, "fist_" + side
    R.bone(arm, (19 * s, 28, 4), "bag")
    R.box(arm, (19 * s, 16, 1), (23.6 * s, 30, 7), "satchel_dark")
    R.bone(fore, (21.4 * s, 17, 4), arm)
    R.box(fore, (19.8 * s, 6, 2), (23 * s, 18, 6), "satchel_dark")
    R.box(fore, (17.8 * s, 0.6, -0.6), (25.4 * s, 8, 8.6), "gold")
    R.box(fore, (20 * s, 2.6, -1.4), (23.2 * s, 6, -0.4), "satchel_dark")

tu.dizzy(R, 66, 18, 0)
hitbox_and_shadow(R, 40, 50, 40, 46)

# ---------------------------------------------------------------- animations


def mouth(deg):
    """Open the flap by deg degrees (0 = the gentle gape it rests with)."""
    return {"flap": (-deg, 0, 0)}


idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "bag", 0.9, rate=2)
wave(idle, "bag", (0, 0, 2))
wave(idle, "flap", (-6, 0, 0), rate=2, base=(-2, 0, 0))
wave(idle, "licker", (8, 6, 0), phase=0.2)
wave(idle, "arm_r", (0, 0, 8), rate=2, base=(0, 0, 6))
wave(idle, "arm_l", (0, 0, -8), rate=2, base=(0, 0, -6))
wave(idle, "fist_r", (16, 0, 0), rate=2, phase=0.25)
wave(idle, "fist_l", (16, 0, 0), rate=2, phase=0.5)

walk = R.anim("walk", 0.8, loop="loop", override=False)
gait(walk, [("leg_r", None, 0.0), ("leg_l", None, 0.5)], swing=42)
bob(walk, "bag", 3.2, rate=2)
wave(walk, "bag", (0, 0, 9))
wave(walk, "flap", (-18, 0, 0), rate=2, base=(-10, 0, 0))
wave(walk, "arm_r", (36, 0, 0), phase=0.5, base=(0, 0, 12))
wave(walk, "arm_l", (36, 0, 0), base=(0, 0, -12))

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, {"turn@p": (0, 90, 0), "flap": (20, 0, 0)}),
    (0.45, {"turn@p": (0, 0, 0), "flap": (20, 0, 0), "bag@s": (1.3, 0.62, 1.2), "arm_r": (0, 0, 70),
            "arm_l": (0, 0, -70)}),
    (0.75, {"bag@s": (0.9, 1.14, 0.94), "flap": (20, 0, 0), "turn@p": (0, 9, 0)}),
    (1.0, {"flap": (20, 0, 0), "bag@s": (1.1, 0.92, 1.06)}),
    (1.4, {"flap": (-70, 0, 0), "licker": (-30, 0, 0), "arm_r": (-130, 0, 40), "arm_l": (-130, 0, -40),
           "bag": (-10, 0, 0)}),
    (1.8, {"flap": (8, 0, 0)}),
    (2.0, {"flap": (-24, 0, 0)}),
    (2.4, {}),
])

# rear back, mouth wide, then dive and snap shut
chomp = R.anim("chomp", 2.4)
seq(chomp, [
    (0.0, {}),
    (0.5, {"bag": (-12, 0, 0), "flap": (-44, 0, 0), "turn@p": (0, 3, 8), "arm_r": (30, 0, 40),
           "arm_l": (30, 0, -40), "licker": (-14, 0, 0)}),
    (0.95, {"bag": (-18, 0, 0), "flap": (-74, 0, 0), "turn@p": (0, 8, 12), "arm_r": (50, 0, 50),
            "arm_l": (50, 0, -50), "licker": (-34, 0, 0), "bag@s": (1.06, 1.04, 1.0)}),
    (1.2, {"bag": (20, 0, 0), "flap": (20, 0, 0), "turn@p": (0, 0, -20), "arm_r": (-60, 0, 10),
           "arm_l": (-60, 0, -10), "bag@s": (1.2, 0.86, 1.1), "licker": (0, 0, 0)}),
    (1.35, {"bag": (16, 0, 0), "flap": (8, 0, 0), "turn@p": (0, 0, -18)}),
    (1.55, {"bag": (16, 0, 6), "flap": (20, 0, 0), "turn@p": (0, 0, -18)}),
    (1.75, {"bag": (10, 0, -6), "flap": (6, 0, 0), "turn@p": (0, 0, -12)}),
    (2.4, {}),
])

# both straps whipped down in a V
lash = R.anim("lash", 2.4)
seq(lash, [
    (0.0, {}),
    (0.6, {"arm_r": (-150, 0, 60), "arm_l": (-150, 0, -60), "fist_r": (-40, 0, 0), "fist_l": (-40, 0, 0),
           "bag": (-10, 0, 0), "flap": (-24, 0, 0)}),
    (1.1, {"arm_r": (-190, 0, 50), "arm_l": (-190, 0, -50), "fist_r": (-60, 0, 0), "fist_l": (-60, 0, 0),
           "bag": (-16, 0, 0), "flap": (-40, 0, 0), "turn@p": (0, 4, 6)}),
    (1.3, {"arm_r": (-74, 0, 34), "arm_l": (-74, 0, -34), "fist_r": (0, 0, 0), "fist_l": (0, 0, 0),
           "arm_r@s": (1.0, 2.6, 1.0), "arm_l@s": (1.0, 2.6, 1.0), "bag": (16, 0, 0), "flap": (10, 0, 0),
           "turn@p": (0, 0, -6)}),
    (1.6, {"arm_r": (-70, 0, 34), "arm_l": (-70, 0, -34), "arm_r@s": (1.0, 2.4, 1.0), "arm_l@s": (1.0, 2.4, 1.0),
           "bag": (12, 0, 0)}),
    (2.0, {"arm_r": (-20, 0, 10), "arm_l": (-20, 0, -10)}),
    (2.4, {}),
])

pounce = R.anim("pounce", 2.6)
crouch = {"bag@s": (1.18, 0.74, 1.1), "bag@p": (0, -5, 0), "flap": (6, 0, 0), "arm_r": (20, 0, 36),
          "arm_l": (20, 0, -36)}
air = {"turn@p": (0, 26, 0), "bag": (14, 0, 0), "flap": (-60, 0, 0), "arm_r": (-120, 0, 30),
       "arm_l": (-120, 0, -30), "leg_r": (34, 0, 0), "leg_l": (34, 0, 0), "licker": (-24, 0, 0)}
land = {"bag@s": (1.26, 0.68, 1.18), "bag@p": (0, -5, 0), "flap": (18, 0, 0), "arm_r": (0, 0, 70),
        "arm_l": (0, 0, -70)}
seq(pounce, [(0.0, {}), (0.5, crouch), (0.8, air), (1.1, land), (1.35, crouch), (1.6, air), (1.9, land),
             (2.2, {"bag@s": (0.94, 1.08, 0.98)}), (2.6, {})])

# rummaging and licking its lips while it chases its dinner
hungry = R.anim("channel", 1.2, loop="loop")
seq(hungry, [
    (0.0, {"flap": (-30, 0, 0), "licker": (-10, 16, 0), "arm_r": (-70, 0, 20), "arm_l": (-20, 0, -30),
           "bag": (6, 0, -5)}),
    (0.3, {"flap": (8, 0, 0), "licker": (6, 0, 0), "arm_r": (-40, 0, 20), "arm_l": (-40, 0, -20),
           "bag": (8, 0, 0), "bag@s": (1.08, 0.94, 1.04)}),
    (0.6, {"flap": (-30, 0, 0), "licker": (-10, -16, 0), "arm_r": (-20, 0, 30), "arm_l": (-70, 0, -20),
           "bag": (6, 0, 5)}),
    (0.9, {"flap": (8, 0, 0), "licker": (6, 0, 0), "arm_r": (-40, 0, 20), "arm_l": (-40, 0, -20),
           "bag": (8, 0, 0), "bag@s": (1.08, 0.94, 1.04)}),
    (1.2, {"flap": (-30, 0, 0), "licker": (-10, 16, 0), "arm_r": (-70, 0, 20), "arm_l": (-20, 0, -30),
           "bag": (6, 0, -5)}),
])

# a gigantic burp
burp = R.anim("blast", 1.8)
seq(burp, [
    (0.0, {}),
    (0.6, {"flap": (18, 0, 0), "bag@s": (1.2, 1.14, 1.24), "bag": (6, 0, 0), "arm_r": (-30, 0, 30),
           "arm_l": (-30, 0, -30)}),
    (0.95, {"flap": (20, 0, 0), "bag@s": (1.36, 1.26, 1.44), "bag": (10, 0, 0), "arm_r": (-40, 0, 40),
            "arm_l": (-40, 0, -40)}),
    (1.05, {"flap": (-92, 0, 0), "bag@s": (0.86, 1.1, 0.82), "bag": (-24, 0, 0), "turn@p": (0, 14, 6),
            "arm_r": (-80, 0, 90), "arm_l": (-80, 0, -90), "licker": (-50, 0, 0), "licker@s": (1.2, 1.0, 1.4)}),
    (1.45, {"flap": (-60, 0, 0), "bag": (-8, 0, 0), "licker": (-20, 0, 0)}),
    (1.8, {}),
])

stunned = R.anim("stunned", 2.0, loop="loop")
full = {"bag@p": (0, -8, 0), "leg_r": (-86, -16, 0), "leg_l": (-86, 16, 0), "leg_r@p": (0, -7, 0),
        "leg_l@p": (0, -7, 0), "arm_r": (0, 0, 44), "arm_l": (0, 0, -44), "licker": (30, 0, 0),
        "licker@p": (0, 0, -4)}
seq(stunned, [
    (0.0, dict(full, **{"bag": (-8, 0, 8), "flap": (-30, 0, 6), "bag@s": (1.14, 0.94, 1.12)})),
    (0.5, dict(full, **{"bag": (-8, 0, 0), "flap": (-10, 0, 0), "bag@s": (1.2, 0.9, 1.18)})),
    (1.0, dict(full, **{"bag": (-8, 0, -8), "flap": (-30, 0, -6), "bag@s": (1.14, 0.94, 1.12)})),
    (1.5, dict(full, **{"bag": (-8, 0, 0), "flap": (-10, 0, 0), "bag@s": (1.2, 0.9, 1.18)})),
    (2.0, dict(full, **{"bag": (-8, 0, 8), "flap": (-30, 0, 6), "bag@s": (1.14, 0.94, 1.12)})),
])
tu.circle_stars(stunned)

# it gives everything back and folds up
death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, {}),
    (0.4, {"flap": (-96, 0, 0), "bag@s": (0.9, 1.2, 0.9), "turn@p": (0, 16, 0), "arm_r": (-160, 0, 30),
           "arm_l": (-160, 0, -30), "licker": (-60, 0, 0)}),
    (0.9, {"flap": (-60, 0, 0), "bag": (26, 0, 0), "bag@p": (0, -4, 0), "arm_r": (-70, 0, 60),
           "arm_l": (-70, 0, -60), "licker": (20, 0, 0), "licker@p": (0, -4, -10)}),
    (1.4, {"flap": (20, 0, 0), "bag@s": (1.2, 0.56, 1.16), "bag@p": (0, -9, 0), "arm_r": (-10, 0, 80),
           "arm_l": (-10, 0, -80), "leg_r": (0, 0, 40), "leg_l": (0, 0, -40), "licker@p": (0, -6, -12)}),
    (1.65, {"flap": (10, 0, 0), "bag@s": (1.14, 0.64, 1.1), "bag@p": (0, -9, 0), "arm_r": (-10, 0, 76),
            "arm_l": (-10, 0, -76), "leg_r": (0, 0, 40), "leg_l": (0, 0, -40)}),
    (2.4, {"flap": (20, 0, 0), "bag@s": (1.22, 0.52, 1.18), "bag@p": (0, -10, 0), "arm_r": (-10, 0, 86),
           "arm_l": (-10, 0, -86), "leg_r": (0, 0, 60), "leg_l": (0, 0, -60), "licker": (30, 0, 0),
           "licker@p": (0, -8, -12)}),
])

R.hide_unused(("dizzy",))

SHOTS = {"spawn": [0, 0.45, 0.75, 1.4, 2.4], "idle": [0, 0.6, 1.2], "walk": [0, 0.2, 0.6],
         "chomp": [0.5, 0.95, 1.2, 1.55], "lash": [0.6, 1.1, 1.3, 1.6], "pounce": [0.5, 0.8, 1.1, 1.9],
         "channel": [0, 0.3, 0.6], "blast": [0.95, 1.05, 1.45], "stunned": [0, 0.5, 1.0],
         "death": [0.4, 0.9, 1.4, 2.4]}

if __name__ == "__main__":
    finish(R, (6, 5, 1.5), SHOTS, (0, 30, -2), 46, yaw=34, pitch=16)
