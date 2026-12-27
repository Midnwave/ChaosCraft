#!/usr/bin/env python3
"""Rimequill: a great porcupine whose quills are icicles (cc_fi_quillback).

Front is -Z, the model's right is +X. About 3 blocks tall and 4 long.
Times match Rimequill.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "freezingice/me_attacks"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fi_kit import (SIDES, gait, hitbox_and_shadow, icicle, new_rig, octa, run, seq,  # noqa: E402
                           side_box, wave)

R = new_rig("cc_fi_quillback")

# ---------------------------------------------------------------- the round back: this is what rolls
R.bone("body", (0, 20, 4), "turn")
R.bone("ball", (0, 20, 4), "body")
octa(R, "ball", (0, 20, 4), 15.6, 13, "fi_fur_night", axis="x")
octa(R, "ball", (0, 20, 4), 17.4, 9, "fi_fur_dark", axis="x")
octa(R, "ball", (0, 20, 4), 12.4, 16, "fi_fur_night", axis="x")
R.box("ball", (-11, 6, -8), (11, 14, 14), "fi_belly")

# ---------------------------------------------------------------- quills in rings over its back
QUILL = ("fi_ice_deep", "fi_ice", "fi_ice_pale")


def quill(bone, angle, across, length, lean):
    """One icicle quill: angle runs over the back from the nose (0) to the tail (180), across is to the side.

    It hangs on its own bone so that it can point straight out of the ball."""
    a = math.radians(angle)
    y = 20 + math.sin(a) * 15.4
    z = 4 - math.cos(a) * 15.4
    R.bone(bone, (across, y, z), "ball", rotation=(angle - 90 + lean, 0, -across * 1.5))
    R.box(bone, (across - 1.6, y, z - 1.6), (across + 1.6, y + length * 0.45, z + 1.6), QUILL[0])
    R.box(bone, (across - 1.0, y + length * 0.45, z - 1.0), (across + 1.0, y + length * 0.78, z + 1.0), QUILL[1])
    R.box(bone, (across - 0.5, y + length * 0.78, z - 0.5), (across + 0.5, y + length, z + 0.5), QUILL[2])


QUILLS = []
for row, (angle, spread, length) in enumerate(((54, (-9, -3, 3, 9), 13), (78, (-13, -6.5, 0, 6.5, 13), 16),
                                               (102, (-11, -3.6, 3.6, 11), 19), (126, (-13, -6.5, 0, 6.5, 13), 18),
                                               (150, (-9, -3, 3, 9), 17), (172, (-7, 0, 7), 14))):
    for i, across in enumerate(spread):
        name = "quill_%d_%d" % (row, i)
        quill(name, angle, across, length + (i % 2) * 2 - 1, 8)
        QUILLS.append((name, row, i, across))

# And a ruff down each flank, so it bristles from every side
for s, side in SIDES:
    for i, (y, z, length) in enumerate(((28, -1, 8), (30, 8, 10), (23, 11, 11), (16, 15, 10), (25, 17, 12))):
        name = "flank_%s%d" % (side, i)
        x = 15.2 * s
        R.bone(name, (x, y, z), "ball", rotation=(34, 0, -60 * s))
        R.box(name, (x - 1.4, y, z - 1.4), (x + 1.4, y + length * 0.45, z + 1.4), QUILL[0])
        R.box(name, (x - 0.9, y + length * 0.45, z - 0.9), (x + 0.9, y + length * 0.78, z + 0.9), QUILL[1])
        R.box(name, (x - 0.45, y + length * 0.78, z - 0.45), (x + 0.45, y + length, z + 0.45), QUILL[2])
        QUILLS.append((name, 0, i, x))

# ---------------------------------------------------------------- head
R.bone("head", (0, 17, -10), "ball")
R.box("head", (-9, 9, -23), (9, 24, -10), "fi_fur")
R.box("head", (-6, 9, -29), (6, 18, -23), "fi_fur_dark")
R.box("head", (-3, 14, -31.4), (3, 18.4, -28.6), "black")
R.box("head", (-8, 23, -20), (8, 26, -11), "fi_fur_dark")
for s, side in SIDES:
    side_box(R, "head", s, 3.6, 7.6, 18.6, 21.8, -23.8, -22.4, "fi_blue")
    side_box(R, "head", s, 5.4, 6.8, 19.2, 21, -24.4, -23.6, "black")
    ear = "ear_" + side
    R.bone(ear, (7 * s, 24, -14), "head", rotation=(0, 0, -22 * s))
    side_box(R, ear, s, 4.8, 10, 23.4, 30, -15, -13, "fi_fur")
    side_box(R, ear, s, 6, 8.8, 24, 28, -15.4, -14.8, "fi_skin")
    side_box(R, "head", s, 1.4, 3, 5.4, 9.4, -28.6, -27, "fi_horn")
R.bone("jaw", (0, 10, -16), "head")
R.box("jaw", (-5, 6.6, -27), (5, 9.2, -14), "fi_fur_dark")
for x, length in ((-6, 5), (6, 5), (0, 4)):
    icicle(R, "head", x, 9.2, -20, length, 2)

# ---------------------------------------------------------------- legs
LEGS = (("fr", 1, -6), ("fl", -1, -6), ("br", 1, 14), ("bl", -1, 14))
for name, s, z in LEGS:
    leg, foot = "leg_" + name, "foot_" + name
    R.bone(leg, (10 * s, 14, z), "turn")
    R.box(leg, (10 * s - 4, 5, z - 4), (10 * s + 4, 15, z + 4), "fi_fur_dark")
    R.bone(foot, (10 * s, 5.4, z), leg)
    R.box(foot, (10 * s - 4.4, 0, z - 6), (10 * s + 4.4, 5.6, z + 4.6), "fi_skin_dark")
    for dx in (-3.6, -1, 1.6):
        R.box(foot, (10 * s + dx, 0, z - 9), (10 * s + dx + 2, 2.2, z - 5.6), "fi_horn")

hitbox_and_shadow(R, 40, 48, 24, 52)


# ---------------------------------------------------------------- animations
def bristle(size, lift=0.0):
    """Every quill grown or laid down; lift tips them up off the back."""
    pose = {}
    for name, row, i, across in QUILLS:
        pose[name + "@s"] = (1, size, 1) if size != 1 else 1
        if lift:
            pose[name] = (lift, 0, 0)
    return pose


def tucked(amount):
    """Legs and head drawn into the ball."""
    pose = {"head@s": 1 - 0.45 * amount, "head@p": (0, 2 * amount, 7 * amount)}
    for name, s, z in LEGS:
        pose["leg_%s@s" % name] = 1 - 0.85 * amount
        pose["leg_%s@p" % name] = (4 * s * amount, 6 * amount, 0)
    return pose


def shiver(a, amount, rate, base=1.0):
    for n, (name, row, i, across) in enumerate(QUILLS):
        wave(a, name, (0, amount, 0), rate=rate, phase=(n * 0.17) % 1.0, base=(1, base, 1), channel="scale")


idle = R.anim("idle", 3.2, loop="loop", override=False)
wave(idle, "body", (0, 0.6, 0), rate=2, channel="position")
wave(idle, "head", (4, 9, 0), rate=1)
wave(idle, "jaw", (4, 0, 0), rate=4, base=(4, 0, 0))
wave(idle, "ear_r", (0, 0, 8), rate=2, phase=0.1)
wave(idle, "ear_l", (0, 0, -8), rate=2, phase=0.45)
shiver(idle, 0.07, 1)

walk = R.anim("walk", 1.2, loop="loop", override=False)
gait(walk, [("leg_fr", "foot_fr", 0.0), ("leg_bl", "foot_bl", 0.0), ("leg_fl", "foot_fl", 0.5),
            ("leg_br", "foot_br", 0.5)], swing=26, knee=22)
wave(walk, "body", (0, 1.1, 0), rate=2, channel="position")
wave(walk, "ball", (0, 0, 4), rate=1)
wave(walk, "head", (5, 6, 0), rate=2, phase=0.25)
shiver(walk, 0.1, 2)

spawn = R.anim("spawn", 2.4)
curled = dict(tucked(1), **bristle(0.3), **{"body@p": (0, -6, 0), "ball": (70, 0, 0)})
seq(spawn, [
    (0.0, curled),
    (0.6, dict(curled, **{"ball": (70, 0, 8)})),
    (0.8, dict(curled, **{"ball": (70, 0, -8)})),
    (1.25, dict(tucked(0.5), **bristle(1.45), **{"ball": (20, 0, 0), "body@p": (0, 2, 0)})),
    (1.65, dict(tucked(0), **bristle(1.3), **{"head": (-26, 0, 0), "jaw": (36, 0, 0), "body@p": (0, 3, 0),
                                              "ball": (-10, 0, 0)})),
    (2.05, dict(tucked(0), **bristle(1.15), **{"head": (-20, 0, 0), "jaw": (30, 0, 0), "ball": (-8, 0, 0)})),
    (2.4, dict(tucked(0), **bristle(1))),
])
spawn.cues.append({"at": 1.65, "name": "roar", "x": 0, "y": 1.2, "z": 1.6})

# Curls up and rolls out, then rolls back beside its own track
roll = R.anim("roll", 3.2)
balled = dict(tucked(1), **bristle(0.85), **{"body@p": (0, -1, 0)})
seq(roll, [
    (0.0, {}),
    (0.5, dict(tucked(0.7), **bristle(1.1), **{"body@p": (0, -3, 0), "head": (20, 0, 0)})),
    (0.9, balled),
    (3.0, balled),
    (3.2, {}),
], interp="linear")
# It winds back a little, then tumbles forward going out, and again coming home
spin = [(0.0, 0), (0.7, -40), (1.0, 0), (1.2, 270), (1.4, 540), (1.6, 810), (1.8, 1080), (2.1, 1040), (2.4, 1080),
        (2.6, 1350), (2.8, 1620), (3.0, 1800), (3.1, 1800), (3.2, 1800)]
for t, deg in spin:
    roll.key("ball", "rotation", t, (deg, 0, 0), "linear")
roll.cues.append({"at": 1.0, "name": "swoop", "x": 0, "y": 0.5, "z": 0})

# Turns its back and shakes, then lets fly: once, then again between
volley = R.anim("volley", 2.8)
frames = [(0.0, {})]
for i in range(1, 8):
    k = 1 if i % 2 else -1
    frames.append((i * 0.13, dict(bristle(1.25 + 0.06 * k), **{"ball": (26, 0, 5 * k), "head": (-10, 0, 0),
                                                               "body@p": (0, -3, 2)})))
fired = dict(bristle(0.25), **{"ball": (-16, 0, 0), "head": (-18, 0, 0), "body@p": (0, 3, -3), "jaw": (30, 0, 0)})
frames += [
    (1.1, dict(bristle(1.5), **{"ball": (30, 0, 0), "head": (-12, 0, 0), "body@p": (0, -2, 3)})),
    (1.2, fired),
    (1.5, dict(bristle(1.1), **{"ball": (10, 0, 0)})),
    (1.8, dict(bristle(1.5), **{"ball": (30, 0, 0), "head": (-12, 0, 0), "body@p": (0, -2, 3)})),
    (1.9, fired),
    (2.3, dict(bristle(0.7), **{"ball": (-4, 0, 0)})),
    (2.8, bristle(1)),
]
seq(volley, frames, interp="linear")
volley.cues.append({"at": 1.2, "name": "puff", "x": 0, "y": 1.6, "z": 0})

# Hunches, then every quill stands out at once and the ice splits round it
burst = R.anim("bristle", 2.6)
hunch = dict(tucked(0.45), **bristle(0.55), **{"body@p": (0, -5, 0), "ball": (16, 0, 0), "head": (24, 0, 0)})
out = dict(tucked(0), **bristle(2.3), **{"body@p": (0, 4, 0), "ball": (-8, 0, 0), "head": (-26, 0, 0),
                                         "jaw": (40, 0, 0), "ball@s": (1.1, 1.1, 1.1)})
seq(burst, [
    (0.0, dict(tucked(0), **bristle(1))),
    (0.6, hunch),
    (1.05, dict(hunch, **bristle(0.45))),
    (1.2, out),
    (1.4, dict(out, **bristle(2.1))),
    (1.75, dict(tucked(0), **bristle(1.2), **{"body@p": (0, -2, 0)})),
    (2.6, dict(tucked(0), **bristle(1))),
], interp="linear")
burst.cues.append({"at": 1.2, "name": "slam", "x": 0, "y": 0.2, "z": 0})

channel = R.anim("channel", 1.6, loop="loop")
low = dict(bristle(1.25), **{"body@p": (0, -4, 0), "head": (18, 0, 0), "ball": (8, 0, 0)})
seq(channel, [
    (0.0, low),
    (0.4, dict(low, **bristle(1.55), **{"ball": (8, 0, 3), "head": (-4, 8, 0), "jaw": (20, 0, 0)})),
    (0.8, low),
    (1.2, dict(low, **bristle(1.55), **{"ball": (8, 0, -3), "head": (-4, -8, 0), "jaw": (20, 0, 0)})),
    (1.6, low),
])

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, low),
    (0.65, dict(tucked(0.7), **bristle(0.5), **{"body@p": (0, -6, 0), "ball": (24, 0, 0), "head": (24, 0, 0)})),
    (1.0, dict(tucked(0), **bristle(2.5), **{"body@p": (0, 7, 0), "ball": (-12, 0, 0), "head": (-28, 0, 0),
                                             "jaw": (44, 0, 0), "ball@s": (1.14, 1.14, 1.14)})),
    (1.5, dict(tucked(0), **bristle(1))),
])
blast.cues.append({"at": 1.0, "name": "roar", "x": 0, "y": 1.6, "z": 0.5})

stunned = R.anim("stunned", 1.6, loop="loop")
dazed = dict(bristle(0.6), **{"body@p": (0, -5, 0), "ball": (-6, 0, 16), "head": (20, 0, 18), "jaw": (26, 0, 0),
                              "leg_fr": (0, 0, 32), "leg_fl": (0, 0, -32), "leg_br": (0, 0, 32),
                              "leg_bl": (0, 0, -32), "ear_r": (0, 0, 30), "ear_l": (0, 0, -6)})
seq(stunned, [
    (0.0, dazed),
    (0.4, dict(dazed, **{"head": (16, 16, 4), "ball": (-6, 0, 10)})),
    (0.8, dazed),
    (1.2, dict(dazed, **{"head": (16, -16, 30), "ball": (-6, 0, 22)})),
    (1.6, dazed),
])

death = R.anim("death", 2.2, loop="hold")
over = dict(bristle(0.2), **{"body@p": (0, -6, 0), "ball": (-6, 0, 58), "head": (30, 10, 30), "jaw": (34, 0, 0),
                             "leg_fr": (0, 0, 60), "leg_fl": (-20, 0, -30), "leg_br": (0, 0, 60),
                             "leg_bl": (20, 0, -30), "leg_fr@p": (4, 8, 0), "leg_br@p": (4, 8, 0)})
seq(death, [
    (0.0, {}),
    (0.45, dict(bristle(1.9), **{"body@p": (0, 6, 0), "ball": (-22, 0, 0), "head": (-30, 0, 0), "jaw": (46, 0, 0)})),
    (0.95, dict(bristle(1.0), **{"body@p": (0, -2, 0), "ball": (0, 0, -16)})),
    (1.5, over),
    (2.2, over),
])
death.cues.append({"at": 1.45, "name": "thud", "x": 0, "y": 0.2, "z": 0})

SHOTS = {"spawn": [0, 1.25, 1.65], "idle": [0, 1.0], "walk": [0, 0.3, 0.6], "roll": [0.5, 0.9, 1.3, 1.7],
         "volley": [0.52, 1.1, 1.2, 1.9], "bristle": [1.05, 1.2, 1.75], "channel": [0, 0.4], "blast": [0.65, 1.0],
         "stunned": [0, 0.4], "death": [0.45, 1.5, 2.2]}

if __name__ == "__main__":
    run(R, (7, 5, 1.5), SHOTS, (0, 24, 0), 46, yaw=52, pitch=18)
