#!/usr/bin/env python3
"""The Crucible Smith: a forge built into a man, with a hammer in one hand and a ladle in the other
(cc_crucible_smith).

Front is -Z, the model's right is +X. About 5 blocks tall. Times match CrucibleSmith.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import (SIDES, TAU, bob, finish, gait, hitbox_and_shadow, new_rig, octa, seq,  # noqa: E402
                         side_box, wave)

R = new_rig("cc_crucible_smith")

# ---------------------------------------------------------------- legs
for s, side in SIDES:
    leg, shin = "leg_" + side, "shin_" + side
    R.bone(leg, (9 * s, 25, 0), "turn")
    side_box(R, leg, s, 4.5, 14, 13, 27, -5.5, 5.5, "leather_dark")
    R.bone(shin, (9.5 * s, 14, 0), leg)
    side_box(R, shin, s, 4.8, 13.8, 3, 15, -5, 5, "iron_dark")
    side_box(R, shin, s, 4.4, 14.4, 11, 16, -6, 6, "iron_band")
    side_box(R, shin, s, 3.6, 15.4, 0, 5, -9, 6, "iron")                     # boots
    side_box(R, shin, s, 3.6, 15.4, 0, 2.4, -11, -9, "iron_rivet")

# ---------------------------------------------------------------- hips and apron
R.bone("hips", (0, 25, 0), "turn")
R.box("hips", (-12, 23, -7), (12, 30, 7), "leather_dark")
R.box("hips", (-12.6, 27, -7.6), (12.6, 29.6, 7.6), "iron_band")
R.box("hips", (-2.6, 26, -8.6), (2.6, 30, -7.4), "brass")
R.bone("apron", (0, 27, -8), "hips")
R.box("apron", (-8, 8, -9), (8, 27, -7.8), "leather")
R.box("apron", (-8.6, 8, -9.4), (8.6, 10, -7.6), "iron_rivet")

# ---------------------------------------------------------------- torso: the forge
R.bone("torso", (0, 30, 0), "hips")
R.box("torso", (-15, 30, -9), (15, 52, 10), "iron_dark")
R.box("torso", (-18, 46, -10), (18, 58, 11), "iron")                          # chest and shoulders
R.box("torso", (-15.6, 30, -9.8), (15.6, 33, 10.8), "iron_band")
R.box("torso", (-12, 33, -10.4), (12, 36, -8.6), "iron_rivet")                # lip of the firebox
R.box("torso", (-12, 45, -10.4), (12, 48, -8.6), "iron_rivet")
for x in (-12, 9.4):
    R.box("torso", (x, 36, -10.4), (x + 2.6, 45, -8.6), "iron_rivet")
R.box("torso", (-9.4, 36, -9.4), (9.4, 45, -8.9), "ember")                    # the fire
R.bone("fire", (0, 40, -9.8), "torso")
for x, h in ((-6, 5), (-2.4, 8), (1.6, 6), (5, 4)):
    R.box("fire", (x - 1.4, 36, -10.2), (x + 1.4, 36 + h, -9.8), "flame")
for s, side in SIDES:
    door = "door_" + side
    R.bone(door, (9.6 * s, 40.5, -10.4), "torso")
    side_box(R, door, s, 0.2, 9.6, 36, 45, -11.4, -10.4, "soot")
    for y in (37.4, 40, 42.6):
        side_box(R, door, s, 1, 8.6, y, y + 1.2, -12, -11.2, "iron_band")
    side_box(R, door, s, 1.2, 2.8, 39, 42, -12.6, -11.8, "brass")
R.box("torso", (-6, 52, 10), (6, 56, 14), "iron_band")
R.bone("chimney", (0, 56, 13), "torso")
octa(R, "chimney", (0, 66, 13), 5, 10, "iron_dark")
octa(R, "chimney", (0, 76.5, 13), 6.4, 1.6, "rust")
octa(R, "chimney", (0, 66, 13), 5.8, 1.0, "iron_band")
octa(R, "chimney", (0, 78.2, 13), 3.6, 0.3, "ember")
for s, side in SIDES:
    side_box(R, "torso", s, 17, 24, 52, 60, -8, 8, "iron_band")               # pauldrons
    side_box(R, "torso", s, 19, 25, 58, 61, -6, 6, "rust")
    side_box(R, "torso", s, 20.6, 22.8, 60, 66, -1.2, 1.2, "iron", rot=("z", 22.5 * -s))

# ---------------------------------------------------------------- head: an iron mask
R.bone("head", (0, 58, -3), "torso")
R.box("head", (-7, 58, -10), (7, 71, 3), "iron")
R.box("head", (-7.8, 68, -10.8), (7.8, 72, 3.8), "iron_band")
R.box("head", (-6, 63, -10.8), (6, 65.4, -9.8), "black")
for s, side in SIDES:
    side_box(R, "head", s, 1.4, 5, 63.4, 65, -11.2, -10.4, "amber")
    side_box(R, "head", s, 7, 9, 61, 67, -5, 1, "brass")
R.box("head", (-1, 58, -11), (1, 63, -10), "iron_rivet")
R.box("head", (-5, 52, -12), (5, 59, -8), "soot")                             # beard
R.box("head", (-3.4, 47, -11.6), (3.4, 53, -9), "soot")

# ---------------------------------------------------------------- arms, hammer and ladle
for s, side in SIDES:
    arm, fore = "arm_" + side, "fore_" + side
    R.bone(arm, (21 * s, 53, 0), "torso")
    side_box(R, arm, s, 17.6, 25, 39, 55, -4.4, 4.4, "leather")
    side_box(R, arm, s, 17.2, 25.4, 44, 47, -4.8, 4.8, "iron_band")
    R.bone(fore, (21.5 * s, 40, 0), arm)
    side_box(R, fore, s, 17.4, 26, 26, 41, -5, 5, "iron_dark")
    side_box(R, fore, s, 16.8, 26.6, 27, 30, -5.6, 5.6, "brass")
    side_box(R, fore, s, 17.6, 25.4, 21, 26, -4.4, 4.4, "leather_dark")       # fist

R.bone("hammer", (21.5, 23, 0), "fore_r")
R.box("hammer", (20.3, 22, -28), (22.7, 24.4, 6), "wood_dark")
R.box("hammer", (19.6, 21.3, 4), (23.4, 25.1, 8), "iron_band")
R.box("hammer", (15, 15, -38), (28, 31, -26), "iron")
R.box("hammer", (14, 16.5, -36), (15, 29.5, -28), "iron_rivet")
R.box("hammer", (28, 16.5, -36), (29, 29.5, -28), "iron_rivet")
R.box("hammer", (15.6, 14, -37), (27.4, 15, -27), "ember")

R.bone("ladle", (-21.5, 23, 0), "fore_l")
R.box("ladle", (-22.6, 22, -26), (-20.4, 24.2, 8), "iron")
octa(R, "ladle", (-21.5, 23, -31), 7, 4, "iron_dark")
octa(R, "ladle", (-21.5, 27.4, -31), 7.8, 0.8, "iron_band")
R.bone("slag", (-21.5, 27, -31), "ladle")
octa(R, "slag", (-21.5, 28.4, -31), 5.6, 0.4, "ember")

hitbox_and_shadow(R, 36, 76, 62, 44)

# ---------------------------------------------------------------- animations
idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "torso", 0.9)
wave(idle, "torso", (1.5, 0, 0), phase=0.2)
wave(idle, "head", (3, 6, 0), phase=0.35)
for s, side in SIDES:
    wave(idle, "arm_" + side, (4, 0, 2 * s), phase=0.1, base=(-4, 0, 6 * s))
    wave(idle, "fore_" + side, (4, 0, 0), phase=0.2, base=(-16, 0, 0))
wave(idle, "fire", (0, 0.2, 0), rate=3, base=(1, 1, 1), channel="scale")
wave(idle, "apron", (4, 0, 0), phase=0.4)
wave(idle, "slag", (0, 0.3, 0), rate=2, base=(1, 1, 1), channel="scale")

walk = R.anim("walk", 1.4, loop="loop", override=False)
gait(walk, [("leg_r", "shin_r", 0.0), ("leg_l", "shin_l", 0.5)], swing=26, knee=38)
bob(walk, "hips", 1.6, rate=2)
wave(walk, "torso", (3, 7, 0), base=(5, 0, 0))
wave(walk, "arm_r", (-16, 0, 0), base=(-6, 0, 8))
wave(walk, "arm_l", (16, 0, 0), base=(-6, 0, -8))
wave(walk, "fore_r", (-8, 0, 0), base=(-20, 0, 0))
wave(walk, "fore_l", (8, 0, 0), base=(-20, 0, 0))
wave(walk, "apron", (14, 0, 0), rate=2, base=(-6, 0, 0))

HOLD = {"arm_r": (-4, 0, 8), "arm_l": (-4, 0, -8), "fore_r": (-16, 0, 0), "fore_l": (-16, 0, 0)}


def with_hold(**extra):
    pose = dict(HOLD)
    pose.update(extra)
    return pose


spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, {"hips@p": (0, -12, 0), "torso": (40, 0, 0), "head": (34, 0, 0), "arm_r": (-30, 0, 14),
           "arm_l": (-30, 0, -14), "fore_r": (-30, 0, 0), "fore_l": (-30, 0, 0), "leg_r": (-60, 0, 6),
           "shin_r": (104, 0, 0), "leg_l": (-60, 0, -6), "shin_l": (104, 0, 0), "fire@s": 0.1}),
    (0.7, {"hips@p": (0, -12, 0), "torso": (40, 0, 0), "head": (34, 0, 0), "arm_r": (-30, 0, 14),
           "arm_l": (-30, 0, -14), "fore_r": (-30, 0, 0), "fore_l": (-30, 0, 0), "leg_r": (-60, 0, 6),
           "shin_r": (104, 0, 0), "leg_l": (-60, 0, -6), "shin_l": (104, 0, 0), "fire@s": 0.4}),
    (1.3, {"torso": (-14, 0, 0), "head": (-18, 0, 0), "arm_r": (-30, 0, 66), "arm_l": (-30, 0, -66),
           "fore_r": (-40, 0, 0), "fore_l": (-40, 0, 0), "fire@s": 2.0, "door_r": (0, 80, 0),
           "door_l": (0, -80, 0)}),
    (1.5, {"torso": (10, 0, 0), "head": (8, 0, 0), "arm_r": (-44, 0, 20), "arm_l": (-44, 0, -20),
           "fore_r": (-50, 0, 0), "fore_l": (-50, 0, 0), "fire@s": 1.4, "door_r": (0, 10, 0),
           "door_l": (0, -10, 0)}),
    (2.4, with_hold()),
])
spawn.cues.append({"at": 1.5, "name": "clang", "x": 0, "y": 2.0, "z": 1.0})

slam = R.anim("slam", 2.4)
seq(slam, [
    (0.0, with_hold()),
    (0.45, with_hold(arm_r=(-70, 0, 20), fore_r=(-50, 0, 0), torso=(-6, 18, 0), head=(0, -14, 0))),
    (1.0, with_hold(arm_r=(-176, 0, 14), fore_r=(-46, 0, 0), torso=(-18, 24, 0), head=(-8, -20, 0),
                    arm_l=(-70, 0, -30), **{"hips@p": (0, 1, 0)})),
    (1.2, with_hold(arm_r=(-52, 0, 0), fore_r=(-8, 0, 0), torso=(34, -10, 0), head=(-14, 8, 0),
                    **{"hips@p": (0, -6, 0), "leg_r": (-36, 0, 6), "shin_r": (52, 0, 0), "leg_l": (-10, 0, -8),
                       "shin_l": (40, 0, 0), "arm_l": (10, 0, -34), "fire@s": 1.8})),
    (1.7, with_hold(arm_r=(-48, 0, 0), fore_r=(-10, 0, 0), torso=(30, -8, 0), head=(-10, 6, 0),
                    **{"hips@p": (0, -5, 0), "leg_r": (-32, 0, 6), "shin_r": (46, 0, 0), "leg_l": (-10, 0, -8),
                       "shin_l": (36, 0, 0)})),
    (2.4, with_hold()),
])
slam.cues.append({"at": 1.2, "name": "clang", "x": 0, "y": 0, "z": 3.0})

breathe = R.anim("breathe", 2.8)
braced = {"leg_r": (-14, 0, 14), "leg_l": (-14, 0, -14), "shin_r": (26, 0, 0), "shin_l": (26, 0, 0),
          "hips@p": (0, -3, 0), "arm_r": (26, 0, 44), "arm_l": (26, 0, -44), "fore_r": (-40, 0, 0),
          "fore_l": (-40, 0, 0)}
seq(breathe, [
    (0.0, with_hold()),
    (0.8, dict(braced, **{"torso": (-24, 0, 0), "head": (-22, 0, 0), "door_r": (0, 30, 0), "door_l": (0, -30, 0),
                          "fire@s": 0.5})),
    (1.1, dict(braced, **{"torso": (6, 34, 0), "head": (6, -20, 0), "door_r": (0, 112, 0), "door_l": (0, -112, 0),
                          "fire@s": (1.6, 2.4, 3.0)})),
    (1.7, dict(braced, **{"torso": (9, 0, 0), "head": (4, 0, 0), "door_r": (0, 116, 0), "door_l": (0, -116, 0),
                          "fire@s": (1.8, 2.8, 3.4)})),
    (2.3, dict(braced, **{"torso": (6, -34, 0), "head": (6, 20, 0), "door_r": (0, 112, 0), "door_l": (0, -112, 0),
                          "fire@s": (1.6, 2.4, 3.0)})),
    (2.8, with_hold()),
])
breathe.cues.append({"at": 1.1, "name": "roar", "x": 0, "y": 2.5, "z": 1.0})

pour = R.anim("pour", 2.4)
seq(pour, [
    (0.0, with_hold()),
    (0.6, with_hold(arm_l=(-30, 0, -30), fore_l=(-60, 0, 0), torso=(6, -24, 0), head=(0, 18, 0),
                    **{"slag@s": 1.8})),
    (1.05, with_hold(arm_l=(30, 0, -44), fore_l=(-34, 0, 0), torso=(-6, -44, 0), head=(0, 34, 0),
                     **{"slag@s": 2.0, "leg_l": (16, 0, -6), "shin_l": (10, 0, 0)})),
    (1.3, with_hold(arm_l=(-124, 0, 6), fore_l=(-8, 0, 0), torso=(10, 26, 0), head=(0, -18, 0), ladle=(0, 0, 70),
                    **{"slag@s": 0.2, "leg_l": (-24, 0, -6), "shin_l": (30, 0, 0)})),
    (1.7, with_hold(arm_l=(-70, 0, 26), fore_l=(-20, 0, 0), torso=(12, 34, 0), head=(0, -22, 0), ladle=(0, 0, 90),
                    **{"slag@s": 0.1})),
    (2.4, with_hold()),
])
pour.cues.append({"at": 1.3, "name": "whoosh", "x": 0, "y": 2.0, "z": 2.0})

channel = R.anim("channel", 1.2, loop="loop")
heave = {"arm_r": (-20, 0, 52), "arm_l": (-20, 0, -52), "fore_r": (-70, 0, 0), "fore_l": (-70, 0, 0),
         "door_r": (0, 112, 0), "door_l": (0, -112, 0), "leg_r": (-8, 0, 10), "leg_l": (-8, 0, -10),
         "shin_r": (14, 0, 0), "shin_l": (14, 0, 0), "hips@p": (0, -2, 0)}
seq(channel, [
    (0.0, dict(heave, **{"torso": (-12, 0, 0), "head": (-10, 0, 0), "fire@s": (1.3, 1.6, 2.0)})),
    (0.6, dict(heave, **{"torso": (6, 0, 0), "head": (4, 0, 0), "fire@s": (1.7, 2.8, 3.2), "hips@p": (0, -4, 0)})),
    (1.2, dict(heave, **{"torso": (-12, 0, 0), "head": (-10, 0, 0), "fire@s": (1.3, 1.6, 2.0)})),
])

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, dict(heave)),
    (0.7, dict(heave, **{"torso": (34, 0, 0), "head": (20, 0, 0), "arm_r": (-70, 0, -8), "arm_l": (-70, 0, 8),
                         "door_r": (0, 0, 0), "door_l": (0, 0, 0), "fire@s": 0.3, "hips@p": (0, -8, 0),
                         "leg_r": (-34, 0, 10), "leg_l": (-34, 0, -10), "shin_r": (60, 0, 0),
                         "shin_l": (60, 0, 0)})),
    (1.0, dict(heave, **{"torso": (-26, 0, 0), "head": (-24, 0, 0), "arm_r": (-60, 0, 100),
                         "arm_l": (-60, 0, -100), "fore_r": (-10, 0, 0), "fore_l": (-10, 0, 0),
                         "door_r": (0, 130, 0), "door_l": (0, -130, 0), "fire@s": (3.0, 3.6, 5.0)})),
    (1.5, with_hold()),
])

stunned = R.anim("stunned", 1.8, loop="loop")
slump = {"torso": (24, 0, 0), "head": (26, 0, 8), "arm_r": (-24, 0, 4), "arm_l": (-24, 0, -4),
         "fore_r": (-6, 0, 0), "fore_l": (-6, 0, 0), "door_r": (0, 96, 0), "door_l": (0, -96, 0),
         "leg_r": (-30, 0, 8), "leg_l": (-30, 0, -8), "shin_r": (54, 0, 0), "shin_l": (54, 0, 0),
         "hips@p": (0, -7, 0), "fire@s": 0.5}
seq(stunned, [
    (0.0, slump),
    (0.45, dict(slump, **{"torso": (26, 8, 3), "head": (30, 10, -8), "fire@s": 0.2})),
    (0.9, dict(slump, **{"torso": (22, 0, 0), "head": (24, 0, -8)})),
    (1.35, dict(slump, **{"torso": (26, -8, -3), "head": (30, -10, 8), "fire@s": 0.8})),
    (1.8, slump),
])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, with_hold()),
    (0.3, {"torso": (-22, 0, 0), "head": (-24, 0, 0), "arm_r": (-120, 0, 60), "arm_l": (-120, 0, -60),
           "door_r": (0, 120, 0), "door_l": (0, -120, 0), "fire@s": (2.4, 3.2, 4.0)}),
    (0.9, {"torso": (16, 0, 6), "head": (18, 0, 8), "arm_r": (-20, 0, 30), "arm_l": (-20, 0, -30),
           "door_r": (0, 100, 0), "door_l": (0, -60, 0), "fire@s": 0.6, "hips@p": (0, -8, 0),
           "leg_r": (-46, 0, 10), "shin_r": (84, 0, 0), "leg_l": (-20, 0, -10), "shin_l": (50, 0, 0)}),
    (1.4, {"torso": (44, 0, 8), "head": (36, 0, 12), "arm_r": (-64, 0, 18), "arm_l": (-48, 0, -26),
           "door_r": (0, 90, 30), "door_l": (0, -40, 0), "fire@s": 0.3, "hips@p": (0, -14, 0),
           "leg_r": (-84, 0, 14), "shin_r": (112, 0, 0), "leg_l": (-76, 0, -14), "shin_l": (108, 0, 0),
           "chimney": (14, 0, -20)}),
    (2.2, {"torso": (58, 0, 12), "head": (44, 0, 18), "arm_r": (-76, 0, 24), "arm_l": (-60, 0, -34),
           "door_r": (0, 90, 40), "door_l": (0, -30, -16), "fire@s": 0.0, "hips@p": (0, -16, 0),
           "leg_r": (-86, 0, 16), "shin_r": (114, 0, 0), "leg_l": (-80, 0, -16), "shin_l": (110, 0, 0),
           "chimney": (30, 0, -44), "chimney@p": (-3, -3, 0), "slag@s": 0.0}),
])
death.cues.append({"at": 1.4, "name": "clang", "x": 0, "y": 0.5, "z": 1.5})

SHOTS = {"spawn": [0, 0.7, 1.3, 2.4], "idle": [0, 0.6, 1.2, 1.8], "walk": [0, 0.35, 0.7, 1.05],
         "slam": [0.45, 1.0, 1.2, 1.7], "breathe": [0.8, 1.1, 1.7, 2.3], "pour": [0.6, 1.05, 1.3, 1.7],
         "channel": [0, 0.6], "blast": [0.7, 1.0], "stunned": [0, 0.45, 1.35], "death": [0.3, 0.9, 1.4, 2.2]}

if __name__ == "__main__":
    finish(R, (5, 7, 2), SHOTS, (0, 40, -4), 52, yaw=34, pitch=14)
