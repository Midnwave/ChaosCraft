#!/usr/bin/env python3
"""Ironhorn, the Siege Ram: a plated beast the warden keeps to break doors down (cc_pit_ram).

Front is -Z. About 3.5 blocks tall and 4 long. Times match PitRam.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import (SIDES, TAU, chain_link, finish, gait, hitbox_and_shadow, new_rig, octa,  # noqa: E402
                         seq, side_box, wave, bob)

R = new_rig("cc_pit_ram")

# ---------------------------------------------------------------- body, hinged at the hips so it can rear
R.bone("body", (0, 28, 14), "turn")
R.box("body", (-13, 19, -16), (13, 40, 22), "hide")
R.box("body", (-14, 33, -18), (14, 46, -2), "hide_dark")                      # shoulder hump
R.box("body", (-11, 17, -12), (11, 20, 18), "hide_dark")                      # belly
R.box("body", (-15, 36, -15), (15, 40, -11), "iron_band")                     # harness straps
R.box("body", (-14, 38, 6), (14, 42, 10), "iron_band")
for z in (-11, -3):
    R.box("body", (-10, 45.5, z), (10, 49, z + 6), "iron")                    # plates over the hump
    R.box("body", (-1.5, 48.5, z + 1.5), (1.5, 54, z + 4.5), "iron_dark", rot=("x", 22.5))
for z in (3, 11):
    R.box("body", (-9, 40, z), (9, 42.5, z + 6), "iron")
    R.box("body", (-1.2, 42, z + 1.6), (1.2, 46, z + 4.4), "iron_dark", rot=("x", 22.5))
for s, side in SIDES:
    side_box(R, "body", s, 12.6, 15, 24, 34, -14, -2, "iron_dark")            # flank plates
    side_box(R, "body", s, 12.6, 14.6, 23, 32, 6, 18, "iron_dark")
    for z in (-11, -6):
        side_box(R, "body", s, 14.8, 16, 28, 30, z, z + 2, "iron_rivet")
R.bone("vents", (0, 42, 17), "body")
for x in (-7, -1.5, 4):
    R.box("vents", (x, 39.6, 12), (x + 3, 40.8, 20), "ember")

# ---------------------------------------------------------------- head, horns and jaw
R.bone("neck", (0, 33, -16), "body")
R.box("neck", (-9, 24, -22), (9, 40, -14), "hide_dark")
R.box("neck", (-10, 35, -20), (10, 42, -16), "iron_band")
R.bone("head", (0, 33, -20), "neck")
R.box("head", (-10, 27, -34), (10, 42, -20), "hide")
R.box("head", (-8.5, 26, -40), (8.5, 36, -34), "hide")                        # muzzle
R.box("head", (-10.6, 38, -36), (10.6, 43, -24), "iron")                      # brow plate
R.box("head", (-3, 36, -41), (3, 41, -36), "iron")
for s, side in SIDES:
    side_box(R, "head", s, 8.6, 10.6, 33.5, 36.5, -33, -30, "amber")          # eyes
    side_box(R, "head", s, 9, 13, 40, 44, -24, -21, "hide_dark", rot=("z", 45 * -s))  # ears
    side_box(R, "head", s, 3, 6, 27, 30, -41, -39, "black")                   # nostrils
    side_box(R, "head", s, 8, 11, 24, 29, -37, -34, "bone")                   # tusks
    side_box(R, "head", s, 9, 11.4, 29, 34, -39, -36.6, "bone", rot=("x", 22.5))
R.bone("horn", (0, 40, -38), "head")
octa(R, "horn", (0, 41.5, -39), 4.2, 2.0, "iron_dark")
R.box("horn", (-3, 41, -43), (3, 50, -37), "bone", rot=("x", 22.5))
R.box("horn", (-2.3, 46, -45.6), (2.3, 56, -40.4), "bone", rot=("x", 22.5))
R.box("horn", (-1.5, 52, -47), (1.5, 61, -43.4), "iron", rot=("x", 22.5))
R.box("horn", (-1.8, 44, -34), (1.8, 50, -30), "bone", rot=("x", -22.5))      # second horn
R.bone("jaw", (0, 27, -24), "head")
R.box("jaw", (-7.5, 21, -39), (7.5, 26, -23), "hide_dark")
R.box("jaw", (-7.5, 25, -39), (7.5, 27, -37), "bone")
R.box("jaw", (-8.2, 20, -36), (8.2, 22, -28), "iron_band")

# ---------------------------------------------------------------- legs
for name, x, z, parent in (("fr", 11, -10, "body"), ("fl", -11, -10, "body"),
                           ("br", 11, 15, "turn"), ("bl", -11, 15, "turn")):
    front = name[0] == "f"
    leg, shin = "leg_" + name, "shin_" + name
    R.bone(leg, (x, 24, z), parent)
    R.box(leg, (x - 4.5, 11, z - 6), (x + 4.5, 28, z + 6), "hide" if front else "hide_dark")
    R.bone(shin, (x, 13, z), leg)
    R.box(shin, (x - 3.4, 3, z - 4), (x + 3.4, 14, z + 4), "hide_dark")
    R.box(shin, (x - 4, 9, z - 5), (x + 4, 12, z + 5), "iron_band")
    R.box(shin, (x - 5, 0, z - 6.5), (x + 5, 4.5, z + 5), "iron_dark")        # hoof
    R.box(shin, (x - 4.4, 4.5, z - 5.6), (x + 4.4, 5.6, z + 4.4), "iron")

# ---------------------------------------------------------------- tail: a chain with a spiked weight
R.bone("tail", (0, 36, 22), "body")
chain_link(R, "tail", (0, 36, 25), 8, 4.4, 1.6, "iron", plane="z")
R.bone("tail2", (0, 33, 27), "tail")
chain_link(R, "tail2", (0, 29, 27), 8, 4.4, 1.6, "iron_dark", plane="x")
R.bone("tail3", (0, 26, 27), "tail2")
octa(R, "tail3", (0, 21, 27), 5, 4, "iron_dark")
for x, y, z in ((6, 21, 27), (-6, 21, 27), (0, 21, 33), (0, 15, 27)):
    R.cbox("tail3", (x, y, z), (2.4, 2.4, 2.4), "iron", rot=("y", 45))

hitbox_and_shadow(R, 34, 50, 36, 44)

# ---------------------------------------------------------------- animations
REST = {}

idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "body", 0.8, rate=1)
wave(idle, "neck", (3, 0, 0), phase=0.1)
wave(idle, "head", (3, 5, 0), rate=1, phase=0.3)
wave(idle, "jaw", (3, 0, 0), rate=2, base=(4, 0, 0))
wave(idle, "tail", (6, 0, 14), phase=0.5)
wave(idle, "tail2", (0, 0, 18), phase=0.65)
wave(idle, "vents", (0.0, 0.25, 0.0), rate=2, base=(1, 1, 1), channel="scale")

walk = R.anim("walk", 1.2, loop="loop", override=False)
gait(walk, [("leg_fr", "shin_fr", 0.0), ("leg_bl", "shin_bl", 0.0), ("leg_fl", "shin_fl", 0.5),
            ("leg_br", "shin_br", 0.5)], swing=24, knee=32)
bob(walk, "body", 1.4, rate=2)
wave(walk, "neck", (4, 0, 0), rate=2, base=(4, 0, 0))
wave(walk, "head", (3, 4, 0), rate=1)
wave(walk, "tail", (0, 0, 22), rate=1)
wave(walk, "tail2", (0, 0, 26), rate=1, phase=-0.15)

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, {"body@p": (0, -14, 0), "body": (6, 0, 0), "neck": (30, 0, 0), "head": (20, 0, 0),
           "leg_fr": (-60, 0, 0), "shin_fr": (100, 0, 0), "leg_fl": (-60, 0, 0), "shin_fl": (100, 0, 0),
           "leg_br": (50, 0, 0), "shin_br": (-90, 0, 0), "leg_bl": (50, 0, 0), "shin_bl": (-90, 0, 0),
           "vents@s": 0.2}),
    (0.6, {"body@p": (0, -12, 0), "body": (6, 0, 0), "neck": (26, 0, 0), "head": (16, 0, 0),
           "leg_fr": (-55, 0, 0), "shin_fr": (95, 0, 0), "leg_fl": (-55, 0, 0), "shin_fl": (95, 0, 0),
           "leg_br": (46, 0, 0), "shin_br": (-84, 0, 0), "leg_bl": (46, 0, 0), "shin_bl": (-84, 0, 0),
           "vents@s": 0.6}),
    (1.2, {"body": (-24, 0, 0), "body@p": (0, 2, 0), "neck": (-20, 0, 0), "head": (-18, 0, 0), "jaw": (28, 0, 0),
           "leg_fr": (-50, 0, 0), "shin_fr": (60, 0, 0), "leg_fl": (-20, 0, 0), "shin_fl": (40, 0, 0),
           "vents@s": 1.6}),
    (1.5, {"body": (4, 0, 0), "body@p": (0, -2, 0), "neck": (16, 0, 0), "head": (10, 0, 0), "jaw": (6, 0, 0),
           "vents@s": 1.2}),
    (2.4, {}),
])

charge = R.anim("charge", 3.0)
paw = {"body": (6, 0, 0), "neck": (22, 0, 0), "head": (14, 0, 0), "leg_fl": (8, 0, 0)}
low = {"body": (7, 0, 0), "body@p": (0, 3, 0), "neck": (30, 0, 0), "head": (24, 0, 0), "vents@s": 1.8}
frames = [(0.0, {}),
          (0.2, dict(paw, **{"leg_fr": (-45, 0, 0), "shin_fr": (70, 0, 0)})),
          (0.4, dict(paw, **{"leg_fr": (25, 0, 0), "shin_fr": (10, 0, 0)})),
          (0.6, dict(paw, **{"leg_fr": (-45, 0, 0), "shin_fr": (70, 0, 0)})),
          (0.8, dict(paw, **{"leg_fr": (25, 0, 0), "shin_fr": (10, 0, 0)})),
          (0.98, dict(low, **{"body@p": (0, 1, 0), "leg_fr": (-20, 0, 0), "leg_fl": (-20, 0, 0),
                              "leg_br": (25, 0, 0), "leg_bl": (25, 0, 0)}))]
for i in range(7):
    t = 1.12 + i * 0.13
    a, b = (-48, 40) if i % 2 == 0 else (38, -44)
    frames.append((t, dict(low, **{"body@p": (0, 5 if i % 2 else 2, 0), "body": (8 + (3 if i % 2 else -3), 0, 0),
                                   "leg_fr": (a, 0, 0), "shin_fr": (30 if i % 2 == 0 else 6, 0, 0),
                                   "leg_fl": (a * 0.8, 0, 0), "shin_fl": (20, 0, 0),
                                   "leg_br": (b, 0, 0), "shin_br": (-20, 0, 0),
                                   "leg_bl": (b * 0.8, 0, 0), "shin_bl": (-10, 0, 0)})))
frames += [(2.15, {"body": (-10, 0, 0), "neck": (4, 0, 0), "head": (-6, 0, 0), "jaw": (20, 0, 0),
                   "leg_fr": (-30, 0, 0), "shin_fr": (6, 0, 0), "leg_fl": (-30, 0, 0), "leg_br": (-16, 0, 0),
                   "leg_bl": (-16, 0, 0)}),
           (3.0, {})]
seq(charge, frames)
charge.cues.append({"at": 1.0, "name": "roar", "x": 0, "y": 2.0, "z": 2.0})

gore = R.anim("gore", 2.2)
seq(gore, [
    (0.0, {}),
    (0.5, {"neck": (18, 24, 0), "head": (16, 26, 12), "body": (4, 8, 0), "jaw": (10, 0, 0)}),
    (1.1, {"neck": (26, 34, 0), "head": (22, 38, 18), "body": (8, 12, 0), "body@p": (0, -2, 0), "jaw": (16, 0, 0),
           "leg_fr": (-12, 0, 0)}),
    (1.3, {"neck": (-18, -20, 0), "head": (-28, -26, -12), "body": (-12, -8, 0), "body@p": (0, 2, 0),
           "jaw": (30, 0, 0), "leg_fr": (-34, 0, 0), "shin_fr": (40, 0, 0)}),
    (1.55, {"neck": (-24, -34, 0), "head": (-30, -34, -14), "body": (-10, -10, 0), "jaw": (24, 0, 0),
            "leg_fr": (-30, 0, 0), "shin_fr": (36, 0, 0)}),
    (2.2, {}),
])

stomp = R.anim("stomp", 2.4)
seq(stomp, [
    (0.0, {}),
    (0.35, {"body": (7, 0, 0), "body@p": (0, 1, 0), "neck": (20, 0, 0), "shin_br": (-30, 0, 0),
            "leg_br": (20, 0, 0), "shin_bl": (-30, 0, 0), "leg_bl": (20, 0, 0)}),
    (0.9, {"body": (-38, 0, 0), "body@p": (0, 3, 0), "neck": (-12, 0, 0), "head": (-10, 0, 0), "jaw": (30, 0, 0),
           "leg_fr": (-50, 0, 0), "shin_fr": (80, 0, 0), "leg_fl": (-30, 0, 0), "shin_fl": (96, 0, 0),
           "vents@s": 2.0, "leg_br": (-14, 0, 0), "leg_bl": (-14, 0, 0)}),
    (1.08, {"body": (-42, 0, 0), "body@p": (0, 4, 0), "neck": (-14, 0, 0), "head": (-12, 0, 0), "jaw": (34, 0, 0),
            "leg_fr": (-20, 0, 0), "shin_fr": (50, 0, 0), "leg_fl": (-56, 0, 0), "shin_fl": (80, 0, 0),
            "vents@s": 2.0, "leg_br": (-16, 0, 0), "leg_bl": (-16, 0, 0)}),
    (1.2, {"body": (9, 0, 0), "body@p": (0, 0, 0), "neck": (24, 0, 0), "head": (16, 0, 0), "jaw": (6, 0, 0),
           "leg_fr": (-8, 0, 0), "leg_fl": (-8, 0, 0), "vents@s": 1.4}),
    (1.7, {"body": (6, 0, 0), "body@p": (0, 1, 0), "neck": (16, 0, 0), "head": (10, 0, 0)}),
    (2.4, {}),
])
stomp.cues.append({"at": 1.2, "name": "clang", "x": 0, "y": 0, "z": 1.5})

channel = R.anim("channel", 1.0, loop="loop")
seq(channel, [
    (0.0, dict(low, **{"leg_fr": (-40, 0, 0), "shin_fr": (64, 0, 0), "jaw": (8, 0, 0), "head": (20, -8, 0)})),
    (0.25, dict(low, **{"leg_fr": (20, 0, 0), "shin_fr": (8, 0, 0), "jaw": (20, 0, 0), "vents@s": 2.4})),
    (0.5, dict(low, **{"leg_fl": (-40, 0, 0), "shin_fl": (64, 0, 0), "jaw": (8, 0, 0), "head": (20, 8, 0)})),
    (0.75, dict(low, **{"leg_fl": (20, 0, 0), "shin_fl": (8, 0, 0), "jaw": (20, 0, 0), "vents@s": 2.4})),
    (1.0, dict(low, **{"leg_fr": (-40, 0, 0), "shin_fr": (64, 0, 0), "jaw": (8, 0, 0), "head": (20, -8, 0)})),
])

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, dict(low)),
    (0.7, {"body": (-44, 0, 0), "body@p": (0, 4, 0), "neck": (-28, 0, 0), "head": (-24, 0, 0), "jaw": (40, 0, 0),
           "leg_fr": (-56, 0, 0), "shin_fr": (90, 0, 0), "leg_fl": (-56, 0, 0), "shin_fl": (90, 0, 0),
           "vents@s": 3.0}),
    (1.0, {"body": (12, 0, 0), "body@p": (0, -5, 0), "neck": (-10, 0, 0), "head": (-20, 0, 0), "jaw": (46, 0, 0),
           "vents@s": (3.0, 5.0, 3.0), "tail": (-60, 0, 0)}),
    (1.5, {}),
])

stunned = R.anim("stunned", 1.6, loop="loop")
base = {"body": (6, 0, 4), "body@p": (0, -2, 0), "neck": (34, 0, 0), "head": (28, 0, 8), "jaw": (24, 0, 0),
        "leg_fr": (-24, 0, 12), "shin_fr": (36, 0, 0), "leg_fl": (-24, 0, -12), "shin_fl": (36, 0, 0),
        "leg_br": (22, 0, 8), "shin_br": (-32, 0, 0), "leg_bl": (22, 0, -8), "shin_bl": (-32, 0, 0),
        "vents@s": 0.3}
seq(stunned, [
    (0.0, base),
    (0.4, dict(base, **{"neck": (36, 9, 0), "head": (30, 14, -6), "body": (6, 0, -3), "tail": (0, 0, 10)})),
    (0.8, dict(base, **{"neck": (33, 0, 0), "head": (26, 0, -8), "body": (6, 0, -4)})),
    (1.2, dict(base, **{"neck": (36, -9, 0), "head": (30, -14, 6), "body": (6, 0, 3), "tail": (0, 0, -10)})),
    (1.6, base),
])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, {}),
    (0.35, {"body": (-30, 0, 0), "body@p": (0, 3, 0), "neck": (-30, 0, 0), "head": (-20, 0, 0), "jaw": (44, 0, 0),
            "leg_fr": (-48, 0, 0), "shin_fr": (80, 0, 0), "leg_fl": (-48, 0, 0), "shin_fl": (80, 0, 0),
            "vents@s": 2.6}),
    (0.9, {"body": (14, 0, 6), "body@p": (0, -10, 0), "neck": (24, 6, 0), "head": (20, 10, 0), "jaw": (20, 0, 0),
           "leg_fr": (-70, 0, 0), "shin_fr": (110, 0, 0), "leg_fl": (-70, 0, 0), "shin_fl": (110, 0, 0),
           "vents@s": 1.0}),
    (1.5, {"turn": (0, 0, 34), "turn@p": (6, 2, 0), "body": (6, 0, 16), "body@p": (0, -12, 0),
           "neck": (30, 12, 10), "head": (24, 16, 14), "jaw": (30, 0, 0), "leg_fr": (-40, 0, 18),
           "leg_fl": (-60, 0, -10), "leg_br": (40, 0, 14), "leg_bl": (50, 0, -8), "shin_br": (-60, 0, 0),
           "shin_bl": (-70, 0, 0), "vents@s": 0.4}),
    (2.2, {"turn": (0, 0, 66), "turn@p": (14, 6, 0), "body": (2, 0, 10), "body@p": (0, -8, 0),
           "neck": (20, 18, 12), "head": (14, 22, 16), "jaw": (34, 0, 0), "leg_fr": (-34, 0, 20),
           "leg_fl": (-50, 0, -6), "leg_br": (30, 0, 18), "leg_bl": (42, 0, -4), "shin_br": (-40, 0, 0),
           "shin_bl": (-50, 0, 0), "vents@s": 0.0}),
])
death.cues.append({"at": 1.4, "name": "clang", "x": 0, "y": 0.5, "z": 0})

SHOTS = {"spawn": [0, 0.6, 1.2, 1.5, 2.4], "idle": [0, 0.6, 1.2, 1.8], "walk": [0, 0.3, 0.6, 0.9],
         "charge": [0.2, 0.4, 0.98, 1.25, 1.51, 2.15], "gore": [0.5, 1.1, 1.3, 1.55],
         "stomp": [0.35, 0.9, 1.2, 1.7], "channel": [0, 0.25, 0.5], "blast": [0.7, 1.0],
         "stunned": [0, 0.4, 1.2], "death": [0.35, 0.9, 1.5, 2.2]}

if __name__ == "__main__":
    finish(R, (6, 5, 1.5), SHOTS, (0, 30, -4), 46, yaw=55, pitch=14)
