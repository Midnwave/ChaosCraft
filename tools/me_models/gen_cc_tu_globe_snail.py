#!/usr/bin/env python3
"""Atlas, the Globe Snail: it carries the whole world from one geography lesson to the next
(cc_tu_globe_snail).

Front is -Z. About 4 blocks tall. Times match AtlasSnail.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "tutorial"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import SIDES, TAU, finish, hitbox_and_shadow, new_rig, octa, seq, wave, bob  # noqa: E402
import gen_cc_tu_kit as tu  # noqa: E402

R = new_rig("cc_tu_globe_snail")

# ---------------------------------------------------------------- the soft foot
R.bone("foot", (0, 4, 4), "turn")
R.box("foot", (-13, 0, -22), (13, 6, 26), "snail_belly")
R.box("foot", (-11.5, 5.5, -20), (11.5, 11, 22), "snail")
R.box("foot", (-8, 0, 25), (8, 5, 32), "snail_belly")
R.box("foot", (-4, 0, 31), (4, 3.4, 37), "snail_belly")
for s, side in SIDES:
    for z in (-14, -2, 10, 20):
        R.box("foot", (10.8 * s, 6, z - 2), (12.6 * s, 9.4, z + 2), "cham_belly")     # spots

R.bone("neck", (0, 8, -16), "foot")
R.box("neck", (-8.5, 5, -26), (8.5, 22, -13), "snail")
R.box("neck", (-6, 5, -27), (6, 20, -25.6), "snail_belly")

R.bone("head", (0, 24, -20), "neck")
tu.blob(R, "head", (0, 27, -22), (12, 10.5, 11), "snail", pinch=0.74)
R.box("head", (-7, 18.6, -33.6), (7, 26, -30), "snail_belly")
R.box("head", (-4.6, 22, -34.2), (4.6, 23.4, -33.2), "mouth")
for s, side in SIDES:
    R.box("head", (3.6 * s, 22.6, -34.2), (5.4 * s, 24.4, -33.2), "mouth")           # a smile
    R.box("head", (7.6 * s, 24, -33), (10.6 * s, 27, -31.8), "pink")
    stalk, ball = "stalk_" + side, "peeper_" + side
    R.bone(stalk, (5.6 * s, 35, -22), "head", rotation=(0, 0, -16 * s))
    R.box(stalk, (5.6 * s - 2, 33, -24), (5.6 * s + 2, 51, -20), "snail")
    R.bone(ball, (5.6 * s, 52, -22), stalk, rotation=(0, 0, 16 * s))
    tu.blob(R, ball, (5.6 * s, 54, -22), (5.6, 5.8, 5.0), "snail", pinch=0.76)
    tu.eye(R, ball, 5.6 * s, 54.4, -28.4, w=7.4, h=8.4, look=-0.6 * s)

# ---------------------------------------------------------------- the shell: a school globe on its stand
C = (0, 36, 9)
R.bone("stand", (0, 11, 9), "foot")
octa(R, "stand", (0, 12.4, 9), 11, 1.8, "horn_brass_dark")
octa(R, "stand", (0, 15, 9), 4.6, 2.4, "horn_brass")
R.bone("shell", C, "stand", rotation=(0, 0, 18))
R.bone("globe", C, "shell")
RADIUS = 21.0
for k in range(9):
    y = -18.0 + k * 4.5
    r = math.sqrt(max(9.0, RADIUS * RADIUS - (abs(y) - 0.6) ** 2))
    octa(R, "globe", (C[0], C[1] + y, C[2]), r, 2.3, "globe")
for y in (-21.0, 21.0):
    octa(R, "globe", (C[0], C[1] + y, C[2]), 8.0, 1.2, "snow")                       # ice caps
# the brass meridian: a half ring behind, from pole to pole
for i in range(9):
    a = math.pi * i / 8
    y, z = C[1] + math.cos(a) * 24.5, C[2] + math.sin(a) * 24.5
    deg = math.degrees(a)
    if deg <= 45 or deg >= 135:                       # mostly level pieces near the poles
        turn = deg if deg <= 45 else deg - 180
        R.box("shell", (-1.6, y - 1.3, z - 5.4), (1.6, y + 1.3, z + 5.4), "horn_brass",
              rot=("x", turn) if turn else None)
    else:                                             # mostly upright pieces round the back
        turn = deg - 90
        R.box("shell", (-1.6, y - 5.4, z - 1.3), (1.6, y + 5.4, z + 1.3), "horn_brass",
              rot=("x", turn) if turn else None)
for y in (-25.4, 25.4):
    octa(R, "shell", (C[0], C[1] + y, C[2]), 3.0, 2.0, "horn_brass_dark")

# ---------------------------------------------------------------- the low sweepers for the big spin
for name, sign in (("rod_f", -1), ("rod_b", 1)):
    R.bone(name, (0, 5, 0), "turn")
    R.box(name, (-3, 3, min(0, 54 * sign)), (3, 7, max(0, 54 * sign)), "horn_brass")
    R.box(name, (-4.2, 1.8, min(46 * sign, 56 * sign)), (4.2, 8.2, max(46 * sign, 56 * sign)), "redlamp")

R.bone("goo", (0, 22, -36), "head")
octa(R, "goo", (0, 22, -38), 4.6, 3.0, "leaf", axis="z")
for x, y, r in ((-6, 25, 2.4), (6, 20, 2.8), (2, 27, 1.8), (-4, 17, 2.0)):
    octa(R, "goo", (x, y, -40), r, r * 0.8, "leaf", axis="z")

tu.dizzy(R, 68, 18, -20)
hitbox_and_shadow(R, 42, 50, 36, 56)

# ---------------------------------------------------------------- animations


def spin_keys(anim, frames, bone="globe"):
    for t, a in frames:
        anim.key(bone, "rotation", t, (0, a, 0), "linear")


idle = R.anim("idle", 3.2, loop="loop", override=False)
spin_keys(idle, [(3.2 * k / 8, 45.0 * k) for k in range(9)])
wave(idle, "neck", (3, 0, 0), rate=2)
wave(idle, "head", (3, 5, 0), phase=0.2)
wave(idle, "stalk_r", (6, 0, 9), rate=2)
wave(idle, "stalk_l", (6, 0, -9), rate=2, phase=0.35)
wave(idle, "shell", (0, 0, 2))

walk = R.anim("walk", 1.2, loop="loop", override=False)
spin_keys(walk, [(1.2 * k / 8, 45.0 * k) for k in range(9)])
wave(walk, "foot", (0, 0, 0.0))
walk.bake("foot", "scale", lambda t: (1.0 - 0.05 * math.sin(TAU * t / 1.2), 1.0,
                                      1.0 + 0.12 * math.sin(TAU * t / 1.2)))
wave(walk, "neck", (8, 0, 0), rate=1, phase=0.25)
wave(walk, "head", (-6, 0, 0), rate=1, phase=0.3)
wave(walk, "shell", (6, 0, 3), rate=1, phase=0.6)
wave(walk, "stalk_r", (12, 0, 6), rate=1, phase=0.4)
wave(walk, "stalk_l", (12, 0, -6), rate=1, phase=0.55)

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, {"turn@p": (0, 70, 0), "neck@s": 0.05, "foot@s": (0.6, 0.6, 0.5)}),
    (0.5, {"turn@p": (0, 0, 0), "neck@s": 0.05, "foot@s": (0.8, 0.5, 0.7), "shell": (0, 0, -20)}),
    (0.7, {"neck@s": 0.05, "foot@s": (0.7, 0.8, 0.6), "turn@p": (0, 8, 0), "shell": (0, 0, 18)}),
    (1.0, {"neck@s": 0.05, "foot@s": (0.8, 0.6, 0.7), "shell": (0, 0, -8)}),
    (1.5, {"neck@s": (1.1, 1.3, 1.1), "head": (-18, 0, 0), "stalk_r": (-20, 0, 24), "stalk_l": (-20, 0, -24),
           "foot@s": (1.06, 1.0, 1.08)}),
    (1.9, {"neck@s": 0.95, "head": (8, 0, 0)}),
    (2.4, {}),
])
spin_keys(spawn, [(0.0, 0), (0.5, 270), (1.0, 480), (1.5, 630), (1.9, 700), (2.4, 720)])

# rods out along the ground and round it goes, flicking two thirds of a turn and more
spin = R.anim("spin", 3.4)
tucked = {"neck": (-22, 0, 0), "head": (14, 0, 0), "stalk_r": (-30, 0, 20), "stalk_l": (-30, 0, -20)}
seq(spin, [
    (0.0, {}),
    (0.6, dict(tucked, **{"shell": (0, 0, -10), "foot@s": (1.06, 0.92, 0.94)})),
    (1.2, dict(tucked, **{"foot@s": (1.04, 0.94, 0.96)})),
    (2.7, dict(tucked, **{"shell": (0, 0, 8), "foot@s": (1.04, 0.94, 0.96)})),
    (3.0, {"head": (-8, 0, 0)}),
    (3.4, {}),
])
for t, a in ((0.0, 0), (0.6, -12), (1.0, -16), (1.2, 0), (1.45, 33), (1.7, 67), (1.95, 100), (2.2, 133),
             (2.45, 167), (2.7, 200), (3.0, 290), (3.35, 360)):
    spin.key("turn", "rotation", t, (0, a, 0), "linear")
spin.key("turn", "rotation", 3.4, (0, 360, 0), "linear")
spin_keys(spin, [(0.0, 0), (1.2, -360), (2.0, -900), (2.7, -1260), (3.4, -1440)])
for rod in ("rod_f", "rod_b"):
    spin.key(rod, "scale", 0, (0, 0, 0), "step")
    spin.key(rod, "scale", 0.5, (1, 1, 0.2), "linear")
    spin.key(rod, "scale", 1.0, (1, 1, 2.3), "linear")
    spin.key(rod, "scale", 2.75, (1, 1, 2.3), "linear")
    spin.key(rod, "scale", 3.05, (0, 0, 0), "linear")

slime = R.anim("slime", 2.4)
seq(slime, [
    (0.0, {}),
    (0.55, {"neck": (-16, 0, 0), "head": (-18, 0, 0), "neck@s": (1.1, 1.14, 1.1), "stalk_r": (-24, 0, 16),
            "stalk_l": (-24, 0, -16)}),
    (1.05, {"neck": (-26, 0, 0), "head": (-22, 0, 0), "neck@s": (1.24, 1.2, 1.24), "stalk_r": (-34, 0, 20),
            "stalk_l": (-34, 0, -20), "foot@s": (1.0, 1.06, 0.9)}),
    (1.3, {"neck": (24, 0, 0), "head": (6, 0, 0), "neck@s": (0.9, 0.94, 1.1), "stalk_r": (34, 0, 8),
           "stalk_l": (34, 0, -8), "foot@s": (1.0, 0.94, 1.1)}),
    (1.6, {"neck": (18, 0, 0), "head": (6, 0, 0), "stalk_r": (20, 0, 0), "stalk_l": (20, 0, 0)}),
    (2.4, {}),
])
slime.key("goo", "scale", 0, (0, 0, 0), "step")
slime.key("goo", "scale", 0.8, (0.3, 0.3, 0.3), "linear")
slime.key("goo", "scale", 1.2, (1.2, 1.2, 1.2), "linear")
slime.key("goo", "scale", 1.3, (1.8, 1.8, 1.8), "linear")
slime.key("goo", "scale", 1.75, (0, 0, 0), "linear")
slime.key("goo", "position", 0, (0, 0, 0), "linear")
slime.key("goo", "position", 1.22, (0, 0, 0), "linear")
slime.key("goo", "position", 1.75, (0, -12, -60), "linear")
spin_keys(slime, [(0.0, 0), (1.3, 100), (2.4, 360)])

quake = R.anim("quake", 3.2)
lift = {"shell@p": (0, 18, 0), "neck": (-10, 0, 0), "head": (-8, 0, 0), "foot@s": (0.94, 1.12, 0.94),
        "stalk_r": (34, 0, 30), "stalk_l": (34, 0, -30)}
slam = {"shell@p": (0, -5, 0), "neck": (16, 0, 0), "head": (12, 0, 0), "foot@s": (1.24, 0.66, 1.14),
        "stalk_r": (30, 0, 20), "stalk_l": (30, 0, -20)}
seq(quake, [(0.0, {}), (0.5, {"foot@s": (1.1, 0.86, 1.04)}), (1.2, lift), (1.5, slam), (1.75, {}), (2.2, lift),
            (2.5, slam), (2.75, {"foot@s": (0.96, 1.05, 0.98)}), (3.2, {})])
spin_keys(quake, [(0.0, 0), (1.2, 270), (1.5, 300), (2.2, 560), (2.5, 600), (3.2, 720)])

study = R.anim("channel", 2.0, loop="loop")
seq(study, [
    (0.0, {"neck": (4, 0, 0), "head": (6, -18, 0), "stalk_r": (10, 0, 0), "stalk_l": (-10, 0, 0),
           "shell@p": (0, 0, 0)}),
    (0.5, {"neck": (8, 0, 0), "head": (10, 0, 0), "stalk_r": (-14, 0, 14), "stalk_l": (-14, 0, -14),
           "shell@p": (0, 5, 0)}),
    (1.0, {"neck": (4, 0, 0), "head": (6, 18, 0), "stalk_r": (-10, 0, 0), "stalk_l": (10, 0, 0),
           "shell@p": (0, 0, 0)}),
    (1.5, {"neck": (8, 0, 0), "head": (10, 0, 0), "stalk_r": (-14, 0, 14), "stalk_l": (-14, 0, -14),
           "shell@p": (0, 5, 0)}),
    (2.0, {"neck": (4, 0, 0), "head": (6, -18, 0), "stalk_r": (10, 0, 0), "stalk_l": (-10, 0, 0),
           "shell@p": (0, 0, 0)}),
])
spin_keys(study, [(2.0 * k / 8, 90.0 * k) for k in range(9)])

# the whole world spins
blast = R.anim("blast", 1.8)
seq(blast, [
    (0.0, {}),
    (0.6, {"shell@p": (0, 14, 0), "neck": (-10, 0, 0), "head": (-8, 0, 0), "shell@s": 1.12,
           "stalk_r": (30, 0, 40), "stalk_l": (30, 0, -40)}),
    (0.95, {"shell@p": (0, 24, 0), "shell@s": 1.3, "neck": (-12, 0, 0), "head": (-10, 0, 0),
            "stalk_r": (36, 0, 52), "stalk_l": (36, 0, -52)}),
    (1.05, {"shell@p": (0, -6, 0), "shell@s": 1.45, "neck": (20, 0, 0), "head": (14, 0, 0),
            "foot@s": (1.3, 0.6, 1.2), "stalk_r": (40, 0, 30), "stalk_l": (40, 0, -30)}),
    (1.35, {"shell@p": (0, 4, 0), "foot@s": (0.95, 1.08, 0.96)}),
    (1.8, {}),
])
spin_keys(blast, [(0.0, 0), (0.6, 360), (0.95, 1080), (1.2, 1800), (1.8, 2160)])

stunned = R.anim("stunned", 2.4, loop="loop")
droop = {"neck": (20, 0, 0), "head": (10, 0, 0), "foot@s": (1.1, 0.86, 1.06), "shell@p": (0, -3, 0)}
seq(stunned, [
    (0.0, dict(droop, **{"shell": (0, 0, 16), "stalk_r": (60, 0, 40), "stalk_l": (20, 0, -12)})),
    (0.6, dict(droop, **{"shell": (14, 0, 0), "head": (14, 12, 8), "stalk_r": (30, 0, 14), "stalk_l": (56, 0, -34)})),
    (1.2, dict(droop, **{"shell": (0, 0, -16), "stalk_r": (20, 0, 12), "stalk_l": (60, 0, -40)})),
    (1.8, dict(droop, **{"shell": (-14, 0, 0), "head": (14, -12, -8), "stalk_r": (56, 0, 34),
                         "stalk_l": (30, 0, -14)})),
    (2.4, dict(droop, **{"shell": (0, 0, 16), "stalk_r": (60, 0, 40), "stalk_l": (20, 0, -12)})),
])
spin_keys(stunned, [(0.0, 0), (0.6, 30), (1.2, 0), (1.8, -30), (2.4, 0)])
tu.circle_stars(stunned)

# the globe rolls off its stand and the snail sighs flat
death = R.anim("death", 2.8, loop="hold")
seq(death, [
    (0.0, {}),
    (0.4, {"shell@p": (0, 12, 0), "neck": (-24, 0, 0), "head": (-18, 0, 0), "stalk_r": (-20, 0, 36),
           "stalk_l": (-20, 0, -36)}),
    (0.9, {"shell@p": (20, 2, 6), "shell": (0, 0, -40), "neck": (-6, 0, 0)}),
    (1.3, {"shell@p": (34, -12, 9), "shell": (0, 0, -110), "neck": (22, 0, 0), "head": (16, 0, 10),
           "stalk_r": (50, 0, 30), "stalk_l": (50, 0, -30), "foot@s": (1.14, 0.8, 1.06)}),
    (1.55, {"shell@p": (36, -6, 9), "shell": (0, 0, -130), "neck": (30, 0, 0), "head": (20, 0, 12),
            "stalk_r": (66, 0, 40), "stalk_l": (66, 0, -40), "foot@s": (1.2, 0.7, 1.08)}),
    (1.9, {"shell@p": (40, -14, 10), "shell": (0, 0, -170), "neck": (42, 0, 0), "neck@s": (1.1, 0.8, 1.1),
           "head": (16, 0, 16), "stalk_r": (80, 0, 50), "stalk_l": (80, 0, -50), "foot@s": (1.3, 0.56, 1.12)}),
    (2.8, {"shell@p": (44, -14, 10), "shell": (0, 0, -188), "neck": (46, 0, 0), "neck@s": (1.12, 0.74, 1.12),
           "head": (14, 0, 18), "stalk_r": (90, 0, 54), "stalk_l": (90, 0, -54), "foot@s": (1.34, 0.5, 1.14)}),
])
spin_keys(death, [(0.0, 0), (0.9, 180), (1.9, 420), (2.8, 450)])

for a in R.anims:
    for part in ("rod_f", "rod_b", "goo"):
        if (part, "scale") not in a.channels:
            a.key(part, "scale", 0, (0, 0, 0), "step")

R.hide_unused(("dizzy",))

SHOTS = {"spawn": [0, 0.7, 1.5, 2.4], "idle": [0, 0.8, 1.6], "walk": [0, 0.3, 0.9],
         "spin": [0.6, 1.2, 1.7, 2.2, 2.7], "slime": [0.55, 1.05, 1.3, 1.5], "quake": [1.2, 1.5, 2.2, 2.5],
         "channel": [0, 0.5, 1.0], "blast": [0.95, 1.05, 1.35], "stunned": [0, 0.6, 1.2],
         "death": [0.4, 0.9, 1.55, 2.8]}

if __name__ == "__main__":
    finish(R, (9, 5, 1.5), SHOTS, (0, 32, 0), 48, yaw=50, pitch=16)
