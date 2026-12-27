#!/usr/bin/env python3
"""The Hollow Magistrate: an empty robe, a porcelain face and a wig, holding a gavel and a pair of
scales, hovering over the court (cc_hollow_magistrate).

Front is -Z, the model's right is +X. About 5.5 blocks tall. Times match HollowMagistrate.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import (SIDES, TAU, bob, chain_link, finish, hitbox_and_shadow, new_rig, octa,  # noqa: E402
                         polar, seq, side_box, wave)

R = new_rig("cc_hollow_magistrate")
R.bone("float", (0, 30, 0), "turn")

# ---------------------------------------------------------------- the robe, in three swaying tiers
R.bone("torso", (0, 40, 0), "float")
R.box("torso", (-11, 38, -7), (11, 62, 7), "robe")
R.box("torso", (-14, 56, -8.6), (14, 64, 8.6), "robe_dark")                   # shoulders
R.box("torso", (-11.6, 38, -7.6), (11.6, 42, 7.6), "trim")                    # sash
R.box("torso", (-2.6, 38.6, -8.6), (2.6, 41.4, -7.4), "gold")
R.box("torso", (-4.4, 42, -7.9), (4.4, 58, -7.2), "crimson")                  # front panel
R.box("torso", (-1.6, 52, -8.8), (1.6, 55, -7.6), "gold")
for x in (-4.4, 0.8):
    R.box("torso", (x, 58, -9.6), (x + 3.6, 64, -8.4), "white")               # collar bands
R.bone("skirt", (0, 39, 0), "torso")
R.box("skirt", (-13, 22, -9), (13, 39, 9), "robe")
R.box("skirt", (-13.6, 22, -9.6), (13.6, 24.6, 9.6), "trim")
for x in (-9, -1.2, 6.6):
    R.box("skirt", (x, 24, -10), (x + 2.4, 38, -9), "robe_dark")
R.bone("hem", (0, 23, 0), "skirt")
R.box("hem", (-15, 10, -11), (15, 23, 11), "robe_dark")
for i, x in enumerate((-14, -8, -2, 4, 10)):                                  # ragged ends
    R.box("hem", (x, 4 + (i % 2) * 3, -11.4), (x + 4, 11, -10), "robe_dark")
    R.box("hem", (x, 4 + ((i + 1) % 2) * 3, 10), (x + 4, 11, 11.4), "robe_dark")
for z in (-7, 0, 7):
    R.box("hem", (-15.4, 5, z - 2), (-14, 11, z + 2), "robe_dark")
    R.box("hem", (14, 6, z - 2), (15.4, 11, z + 2), "robe_dark")

# ---------------------------------------------------------------- head: mask and wig
R.bone("head", (0, 65, 0), "torso")
R.box("head", (-6.5, 64, -6), (6.5, 80, 6), "black")
R.box("head", (-6, 65, -8), (6, 79, -6), "mask")
R.box("head", (-1.2, 68, -9.2), (1.2, 74, -7.8), "mask")                      # nose
for s, side in SIDES:
    side_box(R, "head", s, 1.8, 4.8, 72, 74.4, -8.4, -7.8, "black")
    side_box(R, "head", s, 2.6, 4.0, 72.4, 73.8, -8.7, -8.2, "violet")
    side_box(R, "head", s, 1.6, 5.2, 75, 76, -8.6, -7.8, "black")             # brows
R.box("head", (-3, 66.6, -8.6), (3, 67.6, -7.8), "crimson")
R.box("head", (-8.5, 78, -8.6), (8.5, 84, 8), "wig")                          # wig crown
R.box("head", (-6, 83.6, -6), (6, 86, 6), "wig")
R.box("head", (-7.6, 62, 4.6), (7.6, 80, 9), "wig")
for s, side in SIDES:
    lock = "lock_" + side
    R.bone(lock, (8 * s, 80, 0), "head")
    side_box(R, lock, s, 6.4, 10.4, 68, 81, -6, 5, "wig")
    octa(R, lock, (8.6 * s, 66, -2.6), 2.8, 3.4, "wig", axis="x")
    octa(R, lock, (8.6 * s, 62.4, 2), 2.4, 2.8, "wig", axis="x")

# ---------------------------------------------------------------- arms: gavel and scales
for s, side in SIDES:
    arm, fore = "arm_" + side, "fore_" + side
    R.bone(arm, (15 * s, 60, 0), "torso")
    side_box(R, arm, s, 12.6, 19, 46, 62, -4, 4, "robe")
    R.bone(fore, (16 * s, 47, 0), arm)
    side_box(R, fore, s, 12.4, 20, 34, 48, -5, 5, "robe_dark")
    side_box(R, fore, s, 11.8, 20.6, 34, 37, -5.6, 5.6, "trim")
    side_box(R, fore, s, 14, 18.4, 29, 34, -2.6, 2.6, "mask")                 # hand

R.bone("gavel", (16.2, 31, 0), "fore_r")
R.box("gavel", (15.2, 30, -18), (17.2, 32, 6), "wood_dark")
octa(R, "gavel", (16.2, 31, -22), 6, 9, "wood", axis="x")
for x in (8.6, 23.8):
    octa(R, "gavel", (x, 31, -22), 6.6, 1.2, "gold", axis="x")

R.bone("scales", (-16.2, 31, 0), "fore_l")
R.box("scales", (-17.2, 30, -12), (-15.2, 32, 2), "gold")
R.box("scales", (-17.4, 24, -12.4), (-15, 40, -10), "gold")
R.bone("beam", (-16.2, 39, -11.2), "scales")
R.box("beam", (-30, 38, -12), (-2.4, 40, -10.4), "gold")
R.box("beam", (-17.6, 37.4, -12.6), (-14.8, 40.6, -9.8), "brass")
for tag, x in (("pan_r", -3.6), ("pan_l", -28.8)):
    R.bone(tag, (x, 39, -11.2), "beam")
    chain_link(R, tag, (x, 34.6, -11.2), 8, 3.2, 1, "gold")
    chain_link(R, tag, (x, 28.6, -11.2), 8, 3.2, 1, "brass", plane="z")
    octa(R, tag, (x, 23.6, -11.2), 6, 1.0, "gold")
    octa(R, tag, (x, 25, -11.2), 3.4, 0.6, "violet" if tag == "pan_r" else "blood")

# ---------------------------------------------------------------- a ring of chain and seals about the waist
R.bone("ring", (0, 36, 0), "float")
for i in range(12):
    a = i * 30
    x, y, z = polar(a, 25, 36)
    if i % 3 == 0:
        R.cbox("ring", (x, y, z), (6, 7.6, 6), "parchment", rot=("y", 45) if (a % 90) else None)
        R.cbox("ring", (x, y - 5, z), (3, 3, 3), "crimson")
    else:
        R.cbox("ring", (x, y, z), (7, 2.2, 7), "iron" if i % 2 else "iron_dark", rot=("y", 45))

hitbox_and_shadow(R, 32, 84, 72, 36)

# ---------------------------------------------------------------- animations
REST = {"arm_r": (-14, 0, 14), "fore_r": (-34, 0, 0), "arm_l": (-24, 0, -18), "fore_l": (-44, 0, 0),
        "beam": (0, 0, 0)}


def rest(**extra):
    pose = dict(REST)
    pose.update(extra)
    return pose


def spin_ring(a, turns):
    a.bake("ring", "rotation", lambda t: (0, 360.0 * turns * t / a.length, 0), dt=a.length / 24, tol=0.5)


idle = R.anim("idle", 3.2, loop="loop", override=False)
bob(idle, "float", 2.4)
wave(idle, "torso", (2, 3, 0), phase=0.2)
wave(idle, "skirt", (4, 0, 3), phase=0.45)
wave(idle, "hem", (6, 0, 5), phase=0.65)
wave(idle, "head", (3, 7, 3), phase=0.3)
for s, side in SIDES:
    wave(idle, "arm_" + side, (4, 0, 2 * s), phase=0.1 * s, base=REST["arm_" + side])
    wave(idle, "fore_" + side, (5, 0, 0), phase=0.2, base=REST["fore_" + side])
    wave(idle, "lock_" + side, (0, 0, 5 * s), phase=0.55)
wave(idle, "beam", (0, 0, 9), phase=0.1)
wave(idle, "pan_r", (0, 0, -9), phase=0.1)
wave(idle, "pan_l", (0, 0, -9), phase=0.1)
spin_ring(idle, 0.5)

walk = R.anim("walk", 1.6, loop="loop", override=False)
bob(walk, "float", 1.6, rate=2)
wave(walk, "torso", (2, 4, 2), base=(10, 0, 0))
wave(walk, "skirt", (4, 0, 4), base=(14, 0, 0), rate=1)
wave(walk, "hem", (7, 0, 7), base=(18, 0, 0), phase=-0.2)
wave(walk, "head", (2, 4, 0), base=(-8, 0, 0))
for s, side in SIDES:
    wave(walk, "arm_" + side, (6, 0, 0), phase=0.25 * s, base=REST["arm_" + side])
    wave(walk, "fore_" + side, (0, 0, 0), base=REST["fore_" + side])
    wave(walk, "lock_" + side, (8, 0, 4 * s), rate=2)
wave(walk, "beam", (0, 0, 14), rate=2)
spin_ring(walk, 0.5)

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, rest(**{"float@p": (0, 30, 0), "torso@s": (0.05, 0.05, 0.05), "ring@s": 2.4, "ring": (0, 0, 0),
                  "hem": (0, 0, 0), "arm_r": (0, 0, 0), "arm_l": (0, 0, 0)})),
    (0.6, rest(**{"float@p": (0, 22, 0), "torso@s": (0.2, 1.4, 0.2), "ring@s": 1.8, "ring": (0, 160, 0),
                  "head": (30, 0, 0), "arm_r": (10, 0, 4), "arm_l": (10, 0, -4)})),
    (1.3, rest(**{"float@p": (0, 6, 0), "torso@s": (1.12, 0.94, 1.12), "ring@s": 0.9, "ring": (0, 300, 0),
                  "head": (-20, 0, 0), "arm_r": (-30, 0, 80), "arm_l": (-30, 0, -80), "hem": (-20, 0, 0),
                  "skirt": (-10, 0, 0)})),
    (1.5, rest(**{"float@p": (0, -3, 0), "ring": (0, 340, 0), "head": (10, 0, 0), "arm_r": (-70, 0, 20),
                  "hem": (10, 0, 0)})),
    (2.4, rest(**{"ring": (0, 360, 0)})),
], interp="catmullrom")
spawn.cues.append({"at": 1.3, "name": "chime", "x": 0, "y": 4.0, "z": 0})

gavel = R.anim("gavel", 3.2)
seq(gavel, [
    (0.0, rest()),
    (0.5, rest(arm_r=(-90, 0, 30), fore_r=(-40, 0, 0), torso=(-6, 20, 0), head=(0, -14, 0))),
    (1.1, rest(arm_r=(-190, 0, 16), fore_r=(-36, 0, 0), torso=(-18, 24, 0), head=(-14, -18, 0),
               **{"float@p": (0, 6, 0), "hem": (-14, 0, 0)})),
    (1.3, rest(arm_r=(-60, 0, -8), fore_r=(-6, 0, 0), torso=(36, -12, 0), head=(-18, 10, 0),
               **{"float@p": (0, -6, 0), "hem": (26, 0, 0), "skirt": (12, 0, 0)})),
    (1.8, rest(arm_r=(-84, 0, -4), fore_r=(-20, 0, 0), torso=(22, -8, 0), head=(-10, 6, 0),
                **{"float@p": (0, -2, 0)})),
    (2.05, rest(arm_r=(-150, 0, 6), fore_r=(-30, 0, 0), torso=(-6, 6, 0), head=(-8, -4, 0),
                **{"float@p": (0, 2, 0)})),
    (2.25, rest(arm_r=(-54, 0, -8), fore_r=(-6, 0, 0), torso=(32, -10, 0), head=(-16, 8, 0),
               **{"float@p": (0, -6, 0), "hem": (20, 0, 0)})),
    (3.2, rest()),
])
gavel.cues.append({"at": 1.3, "name": "clang", "x": 0, "y": 0, "z": 3.0})

verdict = R.anim("verdict", 2.4)
seq(verdict, [
    (0.0, rest()),
    (0.9, rest(arm_r=(-150, 0, 50), arm_l=(-150, 0, -50), fore_r=(-30, 0, 0), fore_l=(-30, 0, 0), torso=(-14, 0, 0),
               head=(-18, 0, 0), **{"float@p": (0, 8, 0), "ring@s": 0.5, "ring": (0, 90, 0), "hem": (-10, 0, 0)})),
    (1.3, rest(arm_r=(-86, 0, 6), arm_l=(-86, 0, -6), fore_r=(-4, 0, 0), fore_l=(-4, 0, 0), torso=(16, 0, 0),
               head=(-6, 0, 0), **{"ring@s": 1.6, "ring": (0, 180, 0), "float@p": (0, 0, 0), "hem": (18, 0, 0)})),
    (1.65, rest(arm_r=(-140, 0, 40), arm_l=(-140, 0, -40), fore_r=(-30, 0, 0), fore_l=(-30, 0, 0),
                torso=(-10, 0, 0), **{"ring@s": 0.7, "ring": (0, 240, 0), "float@p": (0, 6, 0)})),
    (1.9, rest(arm_r=(-76, 0, 36), arm_l=(-76, 0, -36), fore_r=(-4, 0, 0), fore_l=(-4, 0, 0), torso=(20, 0, 0),
               **{"ring@s": 1.8, "ring": (0, 330, 0), "float@p": (0, -2, 0), "hem": (22, 0, 0)})),
    (2.4, rest(ring=(0, 360, 0))),
])


def weigh(name, s):
    """s = 1 dips the pan on his right, -1 the pan on his left. The head turns that way too."""
    a = R.anim(name, 2.8)
    lift = {"arm_l": (-92, 0, -6), "fore_l": (-12, 0, 0), "arm_r": (-30, 0, 30), "fore_r": (-60, 0, 0)}

    def p(tilt, **extra):
        pose = dict(lift)
        pose.update({"beam": (0, 0, -tilt), "pan_r": (0, 0, tilt), "pan_l": (0, 0, tilt)})
        pose.update(extra)
        return pose

    seq(a, [
        (0.0, rest()),
        (0.45, p(0, torso=(-6, 0, 0))),
        (0.75, p(-14 * s, torso=(-4, 0, 0), head=(0, -8 * s, 0))),
        (1.15, p(30 * s, torso=(4, -12 * s, 4 * s), head=(6, -28 * s, 8 * s))),
        (1.5, p(46 * s, torso=(10, -20 * s, 6 * s), head=(10, -40 * s, 12 * s), **{"float@p": (0, -3, 0)})),
        (2.2, p(44 * s, torso=(10, -20 * s, 6 * s), head=(10, -40 * s, 12 * s), **{"float@p": (0, -3, 0)})),
        (2.8, rest()),
    ])
    a.cues.append({"at": 1.5, "name": "chime", "x": 0, "y": 3.0, "z": 0})


weigh("weigh_r", 1)
weigh("weigh_l", -1)

channel = R.anim("channel", 1.6, loop="loop")
court = {"arm_r": (-128, 0, 56), "arm_l": (-128, 0, -56), "fore_r": (-24, 0, 0), "fore_l": (-24, 0, 0)}
seq(channel, [
    (0.0, dict(court, **{"float@p": (0, 8, 0), "head": (-12, 0, 0), "ring@s": 1.3, "ring": (0, 0, 0),
                         "hem": (-6, 0, 6), "beam": (0, 0, 20)})),
    (0.4, dict(court, **{"float@p": (0, 10, 0), "head": (-14, 14, 0), "ring@s": 1.45, "ring": (0, 90, 0),
                         "torso": (-6, 6, 0), "hem": (-10, 0, 0), "beam": (0, 0, -6)})),
    (0.8, dict(court, **{"float@p": (0, 8, 0), "head": (-12, 0, 0), "ring@s": 1.3, "ring": (0, 180, 0),
                         "hem": (-6, 0, -6), "beam": (0, 0, -20)})),
    (1.2, dict(court, **{"float@p": (0, 10, 0), "head": (-14, -14, 0), "ring@s": 1.45, "ring": (0, 270, 0),
                         "torso": (-6, -6, 0), "hem": (-10, 0, 0), "beam": (0, 0, 6)})),
    (1.6, dict(court, **{"float@p": (0, 8, 0), "head": (-12, 0, 0), "ring@s": 1.3, "ring": (0, 360, 0),
                         "hem": (-6, 0, 6), "beam": (0, 0, 20)})),
], interp="linear")

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, dict(court, **{"float@p": (0, 8, 0), "ring@s": 1.3})),
    (0.75, {"arm_r": (-30, 0, -20), "arm_l": (-30, 0, 20), "fore_r": (-100, 0, 0), "fore_l": (-100, 0, 0),
            "torso": (24, 0, 0), "head": (30, 0, 0), "ring@s": 0.35, "ring": (0, 200, 0), "float@p": (0, 14, 0)}),
    (1.0, {"arm_r": (-100, 0, 104), "arm_l": (-100, 0, -104), "torso": (-24, 0, 0), "head": (-30, 0, 0),
           "ring@s": 3.0, "ring": (0, 300, 0), "float@p": (0, -2, 0), "hem": (-30, 0, 0), "skirt": (-16, 0, 0),
           "lock_r": (0, 0, 60), "lock_l": (0, 0, -60)}),
    (1.5, rest(ring=(0, 360, 0))),
])

stunned = R.anim("stunned", 2.0, loop="loop")
slack = {"float@p": (0, -10, 0), "torso": (22, 0, 0), "head": (34, 0, 16), "arm_r": (10, 0, 6),
         "arm_l": (10, 0, -6), "fore_r": (-8, 0, 0), "fore_l": (-8, 0, 0), "hem": (10, 0, 0),
         "ring@p": (0, -22, 0), "ring": (8, 0, 6), "beam": (0, 0, 30)}
seq(stunned, [
    (0.0, slack),
    (0.5, dict(slack, **{"float@p": (0, -8, 0), "torso": (24, 8, 4), "head": (36, 10, -6), "beam": (0, 0, 8)})),
    (1.0, dict(slack, **{"head": (32, 0, -16), "beam": (0, 0, -30), "ring": (-8, 0, -6)})),
    (1.5, dict(slack, **{"float@p": (0, -8, 0), "torso": (24, -8, -4), "head": (36, -10, 6), "beam": (0, 0, -8)})),
    (2.0, slack),
])

death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, rest()),
    (0.4, rest(arm_r=(-120, 0, 80), arm_l=(-120, 0, -80), torso=(-22, 0, 0), head=(-34, 0, 0),
               **{"float@p": (0, 12, 0), "ring@s": 1.8, "ring": (0, 140, 0)})),
    (1.0, rest(arm_r=(-20, 0, 40), arm_l=(-20, 0, -40), torso=(10, 20, 8), head=(20, -30, 14),
               **{"float@p": (0, 0, 0), "torso@s": (0.9, 0.85, 0.9), "ring@s": 2.4, "ring": (10, 250, 8),
                  "ring@p": (0, -10, 0)})),
    (1.6, rest(arm_r=(20, 0, 70), arm_l=(20, 0, -70), torso=(20, 30, 14), head=(30, -20, 30),
               **{"float@p": (0, -12, 0), "torso@s": (1.1, 0.45, 1.1), "skirt@s": (1.3, 0.6, 1.3),
                  "hem@s": (1.4, 0.7, 1.4), "ring@p": (0, -32, 0), "ring": (6, 300, 4), "ring@s": 2.6,
                  "head@p": (0, -6, -8)})),
    (2.4, rest(arm_r=(30, 0, 86), arm_l=(30, 0, -86), torso=(28, 34, 18), head=(70, -10, 40),
               **{"float@p": (0, -26, 0), "torso@s": (1.2, 0.18, 1.2), "skirt@s": (1.6, 0.25, 1.6),
                  "hem@s": (1.7, 0.3, 1.7), "ring@p": (0, -34, 0), "ring": (0, 320, 0), "ring@s": 2.6,
                  "head@s": (1.0, 4.5, 1.0), "head@p": (4, -20, -18)})),
])
death.cues.append({"at": 1.6, "name": "clang", "x": 0, "y": 0.5, "z": 1.0})

# the scales hang level however the arm that holds them is posed
for a in R.anims:
    def level(t, a=a):
        total = [sum(a.value(bone, "rotation", t)[i] for bone in ("torso", "arm_l", "fore_l")) for i in range(3)]
        return (-total[0], 0, -total[2])
    a.bake("scales", "rotation", level, dt=0.1)

SHOTS = {"spawn": [0.3, 0.6, 1.3, 2.4], "idle": [0, 0.8, 1.6, 2.4], "walk": [0, 0.4, 0.8, 1.2],
         "gavel": [1.1, 1.3, 2.05, 2.25], "verdict": [0.9, 1.3, 1.65, 1.9], "weigh_r": [0.45, 1.15, 1.6],
         "weigh_l": [1.6], "channel": [0, 0.4, 0.8], "blast": [0.75, 1.0], "stunned": [0, 0.5, 1.5],
         "death": [0.4, 1.0, 1.6, 2.4]}

if __name__ == "__main__":
    finish(R, (5, 7, 2), SHOTS, (0, 44, 0), 52, yaw=28, pitch=12)
