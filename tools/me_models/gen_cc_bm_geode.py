#!/usr/bin/env python3
"""Hollowrock, the Geode: a walking boulder whose chest splits open on a cave of violet crystal (cc_bm_geode).

Front is -Z, the model's right is +X. About 5 blocks tall. Times match Hollowrock.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "bluemoon"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_bm_kit import (SIDES, TAU, ball, bob, finish, gait, hitbox_and_shadow, moved, new_rig,  # noqa: E402
                           seq, side_box, spike, wave)

R = new_rig("cc_bm_geode")

# ---------------------------------------------------------------- hips and legs
R.bone("hips", (0, 24, 0), "turn")
R.box("hips", (-13, 19, -8), (13, 28, 9), "bm_rock_dark")
R.box("hips", (-10, 17, -6), (10, 21, 7), "bm_rock_dark")
for s, side in SIDES:
    leg = "leg_" + side
    R.bone(leg, (9 * s, 22, 0), "hips")
    side_box(R, leg, s, 5, 15, 8, 23, -6, 7, "bm_rock")
    side_box(R, leg, s, 4, 17, 0, 9, -10, 9, "bm_rock_dark")
    side_box(R, leg, s, 6, 14, 14, 18, -7.4, -5.6, "bm_rock_dark")
    for k in range(3):
        side_box(R, leg, s, 5 + 4 * k, 7.6 + 4 * k, 0, 3, -13, -9.6, "bm_selenite")

# ---------------------------------------------------------------- the split chest
R.bone("torso", (0, 27, 0), "hips")
R.box("torso", (-15, 27, 4), (15, 60, 14), "bm_rock")
R.box("torso", (-12, 30, 13), (12, 56, 18), "bm_rock_dark")
R.box("torso", (-18, 34, 3), (18, 52, 11), "bm_rock_dark")
R.box("torso", (-12, 25, -6), (12, 31, 8), "bm_rock_dark")
R.box("torso", (-12, 58, -6), (12, 63, 8), "bm_rock_dark")
R.box("torso", (-11, 31, 3), (11, 57, 4.6), "bm_amethyst")
for x, y, z, h in ((-7, 56, 14, 14), (6, 58, 12, 18), (0, 46, 16, 9)):
    spike(R, "torso", (x, y, z), h, 6, "bm_amethyst", "bm_glow_violet", "x", 45)

R.bone("core", (0, 44, -2), "torso")
ball(R, "core", (0, 44, -2), 6.5, "bm_moon_violet")
for x, y in ((-7, 50), (7, 39), (6, 52), (-6, 37)):
    R.cbox("core", (x, y, 0), (3, 3, 3), "bm_glow_violet", rot=("z", 45))

for s, side in SIDES:
    shell = "shell_" + side
    R.bone(shell, (16 * s, 44, 4), "torso")
    side_box(R, shell, s, 0.6, 18, 29, 59, -12, 4.2, "bm_rock")
    side_box(R, shell, s, 0.9, 15, 25.5, 63, -10, 2.6, "bm_rock_dark")
    side_box(R, shell, s, 1.2, 20.5, 35, 52, -9.6, 2, "bm_rock")
    side_box(R, shell, s, 2, 12, 33, 55, -15, -11.5, "bm_rock_dark")
    side_box(R, shell, s, 8, 16, 39, 48, -16, -12, "bm_rock", rot=("z", 45), origin=(12 * s, 43.5, -14))
    # the lit seam, and the crystal lining that shows when it opens
    side_box(R, shell, s, 0.1, 1.5, 31, 57, -15.4, -11.8, "bm_glow_violet")
    side_box(R, shell, s, 0.3, 2.4, 30, 58, -11.6, 3.4, "bm_amethyst")
    for y, z, size in ((34, -8, 3.4), (41, -4, 2.6), (49, -9, 3), (54, -3, 3.6), (45, 0, 2.2), (31, -1, 2.4)):
        side_box(R, shell, s, -1.4, 2, y, y + size, z, z + size, "bm_glow_violet", rot=("x", 45))
    R.box(shell, (11 * s - 2, 60, -4), (11 * s + 2, 67, 0), "bm_selenite", rot=("z", -22.5 * s),
          origin=(11 * s, 60, -2))

# ---------------------------------------------------------------- head
R.bone("head", (0, 63, 0), "torso")
R.box("head", (-8.5, 63, -9), (8.5, 75, 7), "bm_rock")
R.box("head", (-9.5, 71, -10.5), (9.5, 75.5, -2), "bm_rock_dark")
R.box("head", (-6, 61, -8), (6, 65, 4), "bm_rock_dark")
for s in (-1, 1):
    R.box("head", (s * 2, 67.6, -9.8), (s * 6.4, 70.8, -8.6), "bm_glow_gold")
    R.box("head", (s * 4.6, 73, -2), (s * 8.2, 80, 2), "bm_amethyst", rot=("z", -22.5 * s),
          origin=(s * 6, 74, 0))
spike(R, "head", (0, 75, 0), 12, 5, "bm_selenite", "bm_glow_white")

# ---------------------------------------------------------------- arms and fists
for s, side in SIDES:
    arm, fore = "arm_" + side, "fore_" + side
    R.bone(arm, (23 * s, 56, 3), "torso", rotation=(0, 0, 10 * s))
    ball(R, arm, (25 * s, 57, 3), 8.5, "bm_rock")
    spike(R, arm, (27 * s, 63, 3), 12, 5, "bm_amethyst", "bm_glow_violet", "z", -22.5 * s)
    side_box(R, arm, s, 21, 29, 38, 52, -1, 7, "bm_rock_dark")
    R.bone(fore, (25 * s, 39, 3), arm)
    side_box(R, fore, s, 20, 31, 20, 40, -2.5, 8.5, "bm_rock")
    side_box(R, fore, s, 17, 34, 4, 22, -7, 11, "bm_rock_dark")
    side_box(R, fore, s, 19, 32, 8, 18, -9.4, -6.8, "bm_rock")
    for k in range(3):
        x = 20 + 4.4 * k
        side_box(R, fore, s, x, x + 2.8, 6, 9, -12, -9, "bm_selenite")
    side_box(R, fore, s, 33.8, 35, 9, 17, -2, 6, "bm_glow_violet", rot=("x", 45))

hitbox_and_shadow(R, 40, 72, 56, 48)


# ---------------------------------------------------------------- animations
def shells(open_by, size=1.0):
    """How far the chest stands open, and the core's size."""
    return {"shell_r": (0, open_by, 0), "shell_l": (0, -open_by, 0), "core@s": size}


def arms(x, z=0.0, fx=0.0):
    out = {}
    for s, side in SIDES:
        out["arm_" + side] = (x, 0, z * s)
        out["fore_" + side] = (fx, 0, 0)
    return out


def squat(down, bend=0.0):
    return {"hips@p": moved(0, -down, 0), "leg_r": (0, 0, bend), "leg_l": (0, 0, -bend)}


idle = R.anim("idle", 2.8, loop="loop", override=False)
wave(idle, "torso", (2.5, 0, 0), rate=1)
wave(idle, "head", (4, 6, 0), rate=1, phase=0.2)
bob(idle, "torso", 1.0, rate=1)
wave(idle, "shell_r", (0, 2.5, 0), rate=2, base=(0, 3, 0))
wave(idle, "shell_l", (0, -2.5, 0), rate=2, base=(0, -3, 0))
wave(idle, "core", (0.08, 0.08, 0.08), rate=2, base=(1, 1, 1), channel="scale")
for s, side in SIDES:
    wave(idle, "arm_" + side, (5, 0, 2 * s), rate=1, phase=0.15 * s)
    wave(idle, "fore_" + side, (7, 0, 0), rate=1, phase=0.15 * s + 0.2)

walk = R.anim("walk", 1.6, loop="loop", override=False)
gait(walk, [("leg_r", None, 0.0), ("leg_l", None, 0.5)], swing=24)
for s, side in SIDES:
    wave(walk, "arm_" + side, (-20 * s, 0, 0), rate=1)
    wave(walk, "fore_" + side, (8, 0, 0), rate=1, phase=0.2 * s, base=(-10, 0, 0))
bob(walk, "hips", 2.2, rate=2)
wave(walk, "torso", (3, 7, 3), rate=1)
wave(walk, "head", (3, -6, 0), rate=1)

spawn = R.anim("spawn", 2.0)
seq(spawn, [
    (0.0, dict({"hips@p": moved(0, -84, 0), "head": (30, 0, 0)}, **dict(arms(-10, 30), **shells(0)))),
    (0.8, dict({"hips@p": moved(0, -30, 0), "torso": (20, 0, 8), "head": (24, 0, 0)},
               **dict(arms(-120, 20, -30), **shells(18)))),
    (1.25, dict({"hips@p": moved(0, 4, 0), "torso": (-12, 0, 0), "head": (-18, 0, 0)},
                **dict(arms(-40, 56, -20), **shells(40, 1.4)))),
    (1.55, dict(squat(6, 8), **dict(arms(-10, 14, -30), **shells(0)))),
    (2.0, {}),
])

# Slam: both fists overhead, down at 1.3, and the crust splits outward at 1.8
slam = R.anim("slam", 2.8)
down = dict({"hips@p": moved(0, -10, 0), "leg_r": (-6, 0, 14), "leg_l": (-6, 0, -14), "torso": (34, 0, 0),
             "head": (-8, 0, 0)}, **dict(arms(-62, 6, -6), **shells(8)))
seq(slam, [
    (0.0, {}),
    (0.9, dict({"hips@p": moved(0, 3, 0), "torso": (-20, 0, 0), "head": (-22, 0, 0)},
               **dict(arms(-178, 6, -20), **shells(14, 1.2)))),
    (1.1, dict({"hips@p": moved(0, 4, 0), "torso": (-24, 0, 0), "head": (-24, 0, 0)},
               **dict(arms(-186, 4, -26), **shells(16, 1.25)))),
    (1.3, down),
    (1.6, dict(down, **{"torso": (38, 7, 0)})),
    (1.8, dict(down, **{"torso": (30, -7, 0), "hips@p": moved(0, -13, 0)})),
    (2.8, {}),
])

# Flare: it braces shut, then throws its chest open at 2.4 and the whole cave shines
flare = R.anim("flare", 3.8)
brace = dict(squat(7, 10), **dict({"torso": (16, 0, 0), "head": (24, 0, 0)}, **dict(arms(-50, -8, -70), **shells(0, 1.0))))
wide = dict(squat(2, 6), **dict({"torso": (-16, 0, 0), "head": (-26, 0, 0)}, **dict(arms(-30, 74, -16), **shells(64, 1.9))))
seq(flare, [
    (0.0, {}),
    (0.6, brace),
    (1.1, dict(brace, **{"torso": (18, 4, 0), "core@s": 1.2})),
    (1.6, dict(brace, **{"torso": (18, -4, 0), "core@s": 1.4, "shell_r": (0, 4, 0), "shell_l": (0, -4, 0)})),
    (2.15, dict(brace, **{"torso": (22, 0, 0), "core@s": 1.6, "shell_r": (0, 9, 0), "shell_l": (0, -9, 0)})),
    (2.4, wide),
    (2.9, dict(wide, **{"core@s": 2.1})),
    (3.8, {}),
])

# Quake: stamps with the right foot at 1.1 and the left at 1.9
quake = R.anim("quake", 2.8)


def stamp(side, up, lean):
    other = "l" if side == "r" else "r"
    s = 1 if side == "r" else -1
    pose = {"hips@p": moved(0, 2 if up else -5, 0), "torso": (-6 if up else 14, 0, lean), "head": (0 if up else 10, 0, 0),
            "leg_" + side + "@p": moved(0, 12 if up else 0, 0), "leg_" + side: (-30 if up else 0, 0, 6 * s),
            "leg_" + other: (0, 0, -6 * s)}
    pose.update(arms(-30 if up else -16, 30 if up else 12, -30))
    pose.update(shells(6 if up else 12, 1.1 if up else 1.35))
    return pose


seq(quake, [
    (0.0, {}),
    (0.75, stamp("r", True, -8)),
    (1.1, stamp("r", False, 6)),
    (1.55, stamp("l", True, 8)),
    (1.9, stamp("l", False, -6)),
    (2.8, {}),
])

channel = R.anim("channel", 1.6, loop="loop")
for s, side in SIDES:
    wave(channel, "arm_" + side, (8, 0, 6 * s), rate=2, base=(-20, 0, 42 * s))
    wave(channel, "fore_" + side, (10, 0, 0), rate=2, phase=0.25, base=(-48, 0, 0))
wave(channel, "shell_r", (0, 5, 0), rate=2, base=(0, 20, 0))
wave(channel, "shell_l", (0, -5, 0), rate=2, base=(0, -20, 0))
wave(channel, "core", (0.25, 0.25, 0.25), rate=4, base=(1.3, 1.3, 1.3), channel="scale")
wave(channel, "torso", (3, 5, 0), rate=2)
wave(channel, "head", (5, 8, 0), rate=2, base=(-8, 0, 0))

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, shells(16, 1.2)),
    (0.7, dict(squat(10, 10), **dict({"torso": (28, 0, 0), "head": (20, 0, 0)}, **dict(arms(-40, -10, -90),
                                                                                       **shells(0, 1.5))))),
    (1.0, dict({"hips@p": moved(0, 4, 0), "torso": (-22, 0, 0), "head": (-30, 0, 0)},
               **dict(arms(-120, 70, -10), **shells(70, 2.3)))),
    (1.5, {}),
])

stunned = R.anim("stunned", 2.0, loop="loop")
slumped = dict({"hips@p": moved(0, -13, 0), "leg_r": (-8, 0, 24), "leg_l": (-8, 0, -24), "torso": (-12, 0, 4),
                "head": (26, 0, 16)}, **dict(arms(-6, 22, -10), **shells(52, 1.25)))
seq(stunned, [
    (0.0, slumped),
    (0.5, dict(slumped, **{"torso": (-10, 6, 0), "head": (28, 8, -6), "core@s": 1.05})),
    (1.0, dict(slumped, **{"torso": (-12, 0, -4), "head": (26, 0, -18), "core@s": 1.3})),
    (1.5, dict(slumped, **{"torso": (-10, -6, 0), "head": (28, -8, -2), "core@s": 1.05})),
    (2.0, slumped),
])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, {}),
    (0.5, dict({"torso": (-16, 0, 0), "head": (-30, 0, 0)}, **dict(arms(-90, 40, -20), **shells(48, 1.8)))),
    (1.1, dict({"hips@p": moved(0, -14, 0), "leg_r": (0, 0, 40), "leg_l": (0, 0, -40), "torso": (10, 0, 10),
                "head": (30, 0, 26), "arm_r@p": moved(8, -22, 0), "arm_l@p": moved(-8, -14, 0)},
               **dict(arms(-20, 30), **shells(60, 0.7)))),
    (1.7, dict({"hips@p": moved(0, -17, 0), "leg_r": (0, 0, 72), "leg_l": (0, 0, -72), "torso": (26, 0, 6),
                "head": (44, 0, 40), "head@p": moved(6, -10, -10), "arm_r@p": moved(10, -34, 0),
                "arm_l@p": moved(-10, -32, 0)}, **dict(arms(-10, 14, -40), **shells(74, 0.2)))),
    (2.2, dict({"hips@p": moved(0, -18, 0), "leg_r": (0, 0, 80), "leg_l": (0, 0, -80), "torso": (30, 0, 4),
                "head": (60, 0, 56), "head@p": moved(9, -20, -16), "arm_r@p": moved(12, -36, -2),
                "arm_l@p": moved(-12, -36, -2)}, **dict(arms(-12, 16, -46), **shells(80, 0)))),
])

SHOTS = {"spawn": [0, 0.8, 1.25, 1.55, 2.0], "idle": [0, 0.7, 1.4, 2.1], "walk": [0, 0.4, 0.8, 1.2],
         "slam": [0.9, 1.1, 1.3, 1.8, 2.3], "flare": [0.6, 1.6, 2.15, 2.4, 2.9], "quake": [0.75, 1.1, 1.55, 1.9],
         "channel": [0, 0.4, 0.8], "blast": [0.7, 1.0, 1.25], "stunned": [0, 0.5, 1.0], "death": [0.5, 1.1, 1.7, 2.2]}

if __name__ == "__main__":
    finish(R, (7, 7, 2), SHOTS, (0, 42, 0), 56, yaw=30, pitch=12)
