#!/usr/bin/env python3
"""Old Hearthback: a frost tortoise with a stone stove built on its shell (cc_fi_hearthback).

Front is -Z, the model's right is +X. About 3.8 blocks tall with the chimney and 5 long.
Times match Hearthback.java.
"""

import os
import sys

os.environ["ME_OUT"] = "freezingice/me_attacks"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fi_kit import (SIDES, bob, gait, hitbox_and_shadow, icicle, new_rig, octa, run, seq,  # noqa: E402
                           side_box, spike, wave)
from me_boss_kit import polar  # noqa: E402

R = new_rig("cc_fi_hearthback")

# ---------------------------------------------------------------- the shell, in stepped tiers
R.bone("body", (0, 22, 0), "turn")
R.bone("shell", (0, 22, 2), "body")
octa(R, "shell", (0, 20.5, 2), 27, 3.5, "fi_shell_dark")
octa(R, "shell", (0, 27, 2), 24, 4, "fi_shell")
octa(R, "shell", (0, 34, 2), 19, 4, "fi_shell")
octa(R, "shell", (0, 40, 2), 13.5, 3, "fi_shell_dark")
octa(R, "shell", (0, 44, 2), 8.5, 2, "fi_snow")
for angle in (90, 135, 225, 270, 45, 315):
    x, y, z = polar(angle, 23.2, 28)
    R.cbox("shell", (x, y, z + 2), (7, 7, 7), "fi_shell_dark", rot=("y", 45) if angle % 90 else None)
    x, y, z = polar(angle + 22, 18.6, 35)
    R.cbox("shell", (x, y, z + 2), (6, 5, 6), "fi_shell_dark", rot=("y", 45) if angle % 90 else None)
for x, y, z, w, d in ((-15, 37, -12, 10, 8), (11, 37, -14, 9, 7), (-20, 30, 6, 7, 11), (15, 37, 9, 8, 9),
                      (-3, 43, -9, 9, 6), (20, 30.6, -4, 6, 9)):
    R.cbox("shell", (x, y, z), (w, 2.6, d), "fi_snow")
for angle, length in ((50, 8), (75, 11), (100, 7), (122, 10), (150, 8), (210, 9), (238, 11), (262, 7), (286, 10),
                      (312, 8)):
    x, _, z = polar(angle, 25.4, 0)
    icicle(R, "shell", x, 17.4, z + 2, length, 3.2)

# ---------------------------------------------------------------- chimney and stove door
R.box("shell", (-7.5, 40, 5), (7.5, 56, 19), "fi_stone")
R.box("shell", (-9.5, 55, 3), (9.5, 59, 21), "stone_dark")
R.box("shell", (-5.5, 58.6, 7), (5.5, 60.2, 17), "black")
R.box("shell", (-9.8, 58.4, 2.6), (-4, 60.6, 9), "fi_snow")
R.box("shell", (4, 58.4, 16), (9.8, 60.4, 21.4), "fi_snow")
R.box("shell", (-8.2, 46, 4.4), (8.2, 48.4, 19.6), "fi_iron")
R.box("shell", (-11, 20, 25), (11, 36, 29.4), "fi_iron")
R.box("shell", (-8, 22.5, 28.4), (8, 33, 30), "black")
R.box("shell", (-9, 33.4, 28.6), (9, 36.6, 31), "iron_dark")
for x in (-5, 0, 5):
    R.box("shell", (x - 0.7, 22.5, 30.6), (x + 0.7, 33, 31.6), "iron_dark")
R.bone("fire", (0, 23, 30), "shell")
R.box("fire", (-7, 22.8, 29.6), (7, 26.4, 30.6), "ember")
R.box("fire", (-3.6, 25, 29.8), (3.6, 32, 30.8), "flame")
R.box("fire", (-6.4, 25.4, 29.9), (-3.2, 29.6, 30.7), "flame")
R.box("fire", (3, 24.8, 29.7), (6.2, 28.2, 30.5), "flame")

# ---------------------------------------------------------------- belly, tail
R.box("body", (-19, 11, -17), (19, 18, 21), "fi_belly")
R.bone("tail", (0, 17, 22), "body")
R.box("tail", (-3.6, 12, 21), (3.6, 19, 33), "fi_skin")
R.box("tail", (-2, 13.4, 32), (2, 17, 39), "fi_skin_dark")

# ---------------------------------------------------------------- neck (with a part that stretches), head, jaw
R.bone("throat", (0, 20, -18), "body")
R.box("throat", (-5, 16, -28), (5, 24, -18), "fi_skin_dark")
R.bone("neck", (0, 20, -22), "body")
R.box("neck", (-6.4, 15, -33), (6.4, 25.4, -23), "fi_skin")
R.box("neck", (-7, 17, -30), (7, 23.4, -27), "fi_skin_dark")
R.bone("head", (0, 21, -31), "neck")
R.box("head", (-9, 15.6, -45), (9, 30, -31), "fi_skin")
R.box("head", (-10, 26.4, -44), (10, 31.4, -35), "fi_skin_dark")
R.box("head", (-4.6, 18, -50), (4.6, 23.4, -45), "fi_horn")
R.box("head", (-2.4, 14.4, -52.4), (2.4, 20.6, -49.6), "fi_horn")
R.box("head", (-7.6, 15.6, -46.4), (7.6, 18.4, -44.6), "black")
for x in (-2.6, 1.4):
    R.box("head", (x, 21.4, -50.4), (x + 1.2, 22.6, -49.8), "black")
for s, side in SIDES:
    side_box(R, "head", s, 8.6, 10, 22.4, 26.2, -43, -38.6, "fi_blue")
    side_box(R, "head", s, 8.8, 10.6, 16, 21, -38, -33, "fi_skin_dark")
    spike(R, "head", 5 * s, 31, -39, 9, 3.4, rot=("x", 22.5))
    icicle(R, "head", 5 * s, 15.8, -41, 6, 2.6)
icicle(R, "head", 0, 15.6, -44, 8, 2.8)
R.bone("jaw", (0, 17, -33), "head")
R.box("jaw", (-7.4, 11.6, -46), (7.4, 15.8, -32), "fi_skin_dark")
R.box("jaw", (-4, 12, -50), (4, 15.2, -46), "fi_horn")

# ---------------------------------------------------------------- legs
LEGS = (("fr", 19, -13), ("fl", -19, -13), ("br", 19, 19), ("bl", -19, 19))
for name, x, z in LEGS:
    s = 1 if x > 0 else -1
    leg, foot = "leg_" + name, "foot_" + name
    R.bone(leg, (x, 18, z), "turn")
    R.box(leg, (x - 6, 6, z - 6.5), (x + 6 + 0 * s, 20, z + 6.5), "fi_skin")
    R.box(leg, (x + 2 * s - 5, 13, z - 7.4), (x + 2 * s + 5, 19, z + 7.4), "fi_shell_dark")
    fx = x + 2 * s
    R.bone(foot, (fx, 7.4, z), leg)
    R.box(foot, (fx - 7, 0, z - 8), (fx + 7, 7.4, z + 7), "fi_skin_dark")
    for dx in (-5, -1, 3):
        R.box(foot, (fx + dx, 0, z - 11), (fx + dx + 2.4, 3, z - 7.6), "fi_horn")

hitbox_and_shadow(R, 48, 58, 30, 54)

# ---------------------------------------------------------------- animations
ORDER = [n for n, _, _ in LEGS]


def tucked(amount):
    """Legs pulled in under the shell; amount 1 = right in."""
    pose = {}
    for name, x, _ in LEGS:
        s = 1 if x > 0 else -1
        pose["leg_%s@p" % name] = (8 * s * amount, 6 * amount, 0)
        pose["leg_%s@s" % name] = 1 - 0.45 * amount
    return pose


idle = R.anim("idle", 3.2, loop="loop", override=False)
bob(idle, "body", 0.5)
wave(idle, "shell", (0.012, 0.022, 0.012), base=(1, 1, 1), channel="scale")
wave(idle, "neck", (2, 7, 0), phase=0.2)
wave(idle, "head", (3, 4, 0), phase=0.45)
wave(idle, "jaw", (3, 0, 0), rate=2, base=(3, 0, 0))
wave(idle, "tail", (0, 12, 0), phase=0.6)
wave(idle, "fire", (0.1, 0.2, 0.0), rate=5, base=(0.8, 0.8, 1), channel="scale")

walk = R.anim("walk", 1.6, loop="loop", override=False)
gait(walk, [("leg_fr", "foot_fr", 0.0), ("leg_bl", "foot_bl", 0.0), ("leg_fl", "foot_fl", 0.5),
            ("leg_br", "foot_br", 0.5)], swing=20, knee=18)
bob(walk, "body", 0.9, rate=2)
wave(walk, "shell", (0, 0, 2.6), rate=1)
wave(walk, "neck", (4, 3, 0), rate=2, phase=0.2)
wave(walk, "tail", (0, 18, 0), rate=1)
wave(walk, "fire", (0.1, 0.2, 0.0), rate=3, base=(0.8, 0.8, 1), channel="scale")

spawn = R.anim("spawn", 2.4)
hidden = dict(tucked(1), **{"body@p": (0, -9, 0), "neck@p": (0, -2, 14), "throat@s": (1, 1, 0.2), "head@s": 0.6,
                            "fire@s": 0.1})
seq(spawn, [
    (0.0, hidden),
    (0.5, dict(hidden, **{"shell": (0, 0, 4), "fire@s": 0.3})),
    (0.8, dict(hidden, **{"shell": (0, 0, -4), "fire@s": 0.5})),
    (1.25, {"body@p": (0, 2, 0), "neck@p": (0, 0, 4), "throat@s": (1, 1, 0.8), "fire@s": 1.8}),
    (1.6, {"neck": (-18, 0, 0), "head": (-16, 0, 0), "jaw": (34, 0, 0), "body": (-6, 0, 0), "fire@s": 1.6}),
    (2.0, {"neck": (-14, 0, 0), "head": (-12, 0, 0), "jaw": (30, 0, 0), "body": (-4, 0, 0), "fire@s": 1.0}),
    (2.4, {}),
])
spawn.cues.append({"at": 1.6, "name": "roar", "x": 0, "y": 2.0, "z": 3.0})

snap = R.anim("snap", 2.2)
seq(snap, [
    (0.0, {}),
    (0.5, {"neck@p": (0, 0, 8), "neck": (-8, 0, 0), "throat@s": (1, 1, 0.6), "jaw": (6, 0, 0), "body@p": (0, -1, 3)}),
    (0.95, {"neck@p": (0, 1, 12), "neck": (-14, 0, 0), "head": (-8, 0, 0), "throat@s": (1, 1, 0.3),
            "jaw": (16, 0, 0), "body@p": (0, -1, 4), "shell": (-4, 0, 0)}),
    (1.12, {"neck@p": (0, -4, -26), "neck": (10, 0, 0), "head": (6, 0, 0), "throat@s": (1, 1, 3.8),
            "jaw": (44, 0, 0), "body@p": (0, -2, -5), "shell": (5, 0, 0)}),
    (1.28, {"neck@p": (0, -4, -28), "neck": (10, 0, 0), "head": (8, 0, 0), "throat@s": (1, 1, 4.0),
            "jaw": (2, 0, 0), "body@p": (0, -2, -5), "shell": (5, 0, 0)}),
    (1.65, {"neck@p": (0, -2, -14), "neck": (6, 8, 0), "head": (2, 12, 6), "throat@s": (1, 1, 2.4)}),
    (2.2, {}),
], interp="linear")
snap.cues.append({"at": 1.25, "name": "snap", "x": 0, "y": 1.2, "z": 4.5})

stomp = R.anim("stomp", 2.4)
up = {"leg_fr": (-40, 0, 0), "leg_fl": (-40, 0, 0), "foot_fr": (34, 0, 0), "foot_fl": (34, 0, 0),
      "leg_fr@p": (0, 8, 0), "leg_fl@p": (0, 8, 0)}
seq(stomp, [
    (0.0, {}),
    (0.4, {"body": (5, 0, 0), "body@p": (0, -3, 0), "neck": (10, 0, 0)}),
    (0.9, dict(up, **{"body": (-21, 0, 0), "body@p": (0, 5, 0), "neck": (-10, 0, 0), "head": (-12, 0, 0),
                      "jaw": (28, 0, 0), "fire@s": 1.4})),
    (1.08, dict(up, **{"body": (-24, 0, 0), "body@p": (0, 6, 0), "neck": (-12, 0, 0), "head": (-14, 0, 0),
                       "jaw": (32, 0, 0), "fire@s": 1.6})),
    (1.2, {"body": (6, 0, 0), "body@p": (0, -5, 0), "neck": (16, 0, 0), "head": (8, 0, 0), "shell@s": (1.07, 0.9, 1.07),
           "fire@s": 2.0}),
    (1.55, {"body": (2, 0, 0), "body@p": (0, -2, 0), "neck": (8, 0, 0), "shell@s": (0.98, 1.03, 0.98)}),
    (2.4, {}),
])
stomp.cues.append({"at": 1.2, "name": "clang", "x": 0, "y": 0, "z": 1.5})

spin = R.anim("spin", 3.0)
inside = dict(tucked(1), **{"neck@p": (0, -2, 16), "throat@s": (1, 1, 0.15), "head@s": 0.55, "body@p": (0, -7, 0),
                            "fire@s": 1.8})
seq(spin, [
    (0.0, {}),
    (0.7, inside),
    (1.0, dict(inside, **{"shell": (0, 0, 5)})),
    (1.1, inside),
    (2.4, inside),
    (2.6, {"neck@p": (0, 0, 6), "throat@s": (1, 1, 0.7), "body@p": (0, -2, 0)}),
    (3.0, {}),
])
# One whole turn while it flings frost: the script turns its arms the same way
spin.key("turn", "rotation", 0.0, (0, 0, 0), "linear")
spin.key("turn", "rotation", 1.1, (0, 0, 0), "linear")
spin.key("turn", "rotation", 2.4, (0, 360, 0), "linear")
spin.key("turn", "rotation", 3.0, (0, 360, 0), "linear")

channel = R.anim("channel", 1.6, loop="loop")
cold = {"body@p": (0, -3, 0), "neck": (14, 0, 0), "neck@p": (0, -3, 5), "head": (12, 0, 0), "jaw": (8, 0, 0),
        "fire@s": 0.14, "throat@s": (1, 1, 0.6)}
frames = []
for i in range(9):
    t = i * 0.2
    k = 0 if i == 8 else (1 if i % 2 else -1)
    frames.append((t, dict(cold, **{"shell": (0, 0, 2.4 * k), "head": (12, 3 * k, 0), "body@p": (0.6 * k, -3, 0)})))
seq(channel, frames, interp="linear")

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, cold),
    (0.7, dict(up, **{"body": (-26, 0, 0), "body@p": (0, 7, 0), "neck": (-24, 0, 0), "head": (-22, 0, 0),
                      "jaw": (46, 0, 0), "fire@s": 0.1, "shell@s": 0.95})),
    (1.0, {"body": (8, 0, 0), "body@p": (0, -6, 0), "neck": (-6, 0, 0), "head": (-14, 0, 0), "jaw": (50, 0, 0),
           "shell@s": 1.14, "fire@s": 2.4}),
    (1.5, {}),
])
blast.cues.append({"at": 1.0, "name": "roar", "x": 0, "y": 2.0, "z": 2.0})

stunned = R.anim("stunned", 1.6, loop="loop")
drowsy = {"body@p": (0, -8, 0), "neck": (10, 0, 0), "neck@p": (0, -1, -2), "head": (3, 0, 0), "jaw": (4, 0, 0),
          "fire@s": 1.3}
for name, x, z in LEGS:
    s = 1 if x > 0 else -1
    drowsy["leg_%s" % name] = (0, 0, 28 * s)
    drowsy["leg_%s@p" % name] = (-3 * s, -2, 0)
seq(stunned, [
    (0.0, drowsy),
    (0.4, dict(drowsy, **{"head": (3, 6, 12), "fire@s": 1.7, "shell@s": (1.02, 0.97, 1.02)})),
    (0.8, dict(drowsy, **{"fire@s": 1.2})),
    (1.2, dict(drowsy, **{"head": (3, -6, -12), "fire@s": 1.6, "shell@s": (1.02, 0.97, 1.02)})),
    (1.6, drowsy),
])

death = R.anim("death", 2.2, loop="hold")
gone = dict(tucked(1), **{"body@p": (0, -11, 0), "neck@p": (0, -2, 12), "throat@s": (1, 1, 0.2), "head": (6, 14, 22),
                          "jaw": (7, 0, 0), "shell": (4, 0, 8), "fire@s": 0.0})
seq(death, [
    (0.0, {}),
    (0.45, dict(up, **{"body": (-20, 0, 0), "body@p": (0, 5, 0), "neck": (-28, 0, 0), "head": (-20, 0, 0),
                       "jaw": (48, 0, 0), "fire@s": 2.2})),
    (1.0, {"body": (6, 0, -5), "body@p": (0, -6, 0), "neck": (20, -10, 0), "head": (14, -12, -10), "jaw": (20, 0, 0),
           "fire@s": 0.6}),
    (1.5, gone),
    (2.2, gone),
])
death.cues.append({"at": 1.4, "name": "clang", "x": 0, "y": 0.5, "z": 0})

SHOTS = {"spawn": [0, 0.6, 1.25, 1.7, 2.4], "idle": [0, 0.8, 1.6], "walk": [0, 0.4, 0.8, 1.2],
         "snap": [0.5, 0.95, 1.12, 1.28, 1.65], "stomp": [0.4, 0.9, 1.2, 1.55], "spin": [0.7, 1.4, 1.75, 2.1, 2.6],
         "channel": [0, 0.2], "blast": [0.7, 1.0], "stunned": [0, 0.4, 1.2], "death": [0.45, 1.0, 1.5, 2.2]}

if __name__ == "__main__":
    run(R, (7, 5, 1.5), SHOTS, (0, 28, -12), 58, yaw=52, pitch=16)
