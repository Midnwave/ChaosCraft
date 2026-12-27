#!/usr/bin/env python3
"""The Pale Lantern Moth: a great snow moth that carries a cold lantern in its tail (cc_fi_lantern_moth).

Front is -Z, the model's right is +X. It hovers with its body 2.5 blocks up; 6 blocks across the wings.
Times match LanternMoth.java.
"""

import os
import sys

os.environ["ME_OUT"] = "freezingice/me_attacks"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fi_kit import SIDES, hitbox_and_shadow, new_rig, run, seq, side_box, wave  # noqa: E402

R = new_rig("cc_fi_lantern_moth")

# ---------------------------------------------------------------- thorax and head
R.bone("body", (0, 40, 0), "turn")
R.box("body", (-7, 34, -8), (7, 47, 8), "fi_fur_night")
R.box("body", (-8.6, 36, -10.4), (8.6, 48.6, -6), "fi_fur")
R.box("body", (-5, 46.4, -6), (5, 49.6, 5), "fi_fur_dark")
R.box("body", (-3, 32, -5), (3, 34.6, 5), "fi_fur")

R.bone("head", (0, 42, -10), "body")
R.box("head", (-5.6, 36.4, -18), (5.6, 46.4, -10), "fi_fur_dark")
R.box("head", (-3.4, 45.8, -17), (3.4, 48, -11.6), "fi_fur")
for s, side in SIDES:
    side_box(R, "head", s, 3.6, 8.4, 38.6, 45.4, -19, -13.6, "fi_white")
    side_box(R, "head", s, 5.6, 7.4, 40.4, 43, -19.6, -18.8, "black")
    side_box(R, "head", s, 1, 2.6, 33.6, 37, -18.6, -17, "fi_coal")
R.box("head", (-2.6, 32, -18.2), (2.6, 34, -16.6), "fi_coal")

for s, side in SIDES:
    ant = "ant_" + side
    R.bone(ant, (3 * s, 46, -15), "head", rotation=(-34, 0, -30 * s))
    R.box(ant, (3 * s - 0.6, 46, -15.6), (3 * s + 0.6, 66, -14.4), "fi_fur_dark")
    for i, half in enumerate((3.2, 4.4, 4.8, 4.2, 3.0, 1.8)):
        y = 50 + i * 3
        R.box(ant, (3 * s - half, y, -15.4), (3 * s + half, y + 1.1, -14.6), "fi_fur")
    R.box(ant, (3 * s - 1.2, 65.4, -16), (3 * s + 1.2, 67.8, -13.6), "fi_white")

# ---------------------------------------------------------------- abdomen and its lantern
R.bone("abdomen", (0, 40, 7), "body")
R.box("abdomen", (-6.2, 34, 7), (6.2, 45.4, 15), "fi_fur")
R.box("abdomen", (-6.6, 33.6, 10), (6.6, 45.8, 12), "fi_fur_night")
R.box("abdomen", (-5.2, 34.4, 15), (5.2, 44, 22), "fi_fur_dark")
R.bone("lantern", (0, 39, 22), "abdomen")
R.box("lantern", (-3.4, 35.6, 21), (3.4, 42.4, 24), "fi_iron")
R.box("lantern", (-4.6, 34, 24), (4.6, 43.6, 33), "fi_teal")
for x, y in ((-5.2, 33.4), (3.8, 33.4), (-5.2, 42.8), (3.8, 42.8)):
    R.box("lantern", (x, y, 23.4), (x + 1.4, y + 1.4, 33.6), "fi_iron")
R.box("lantern", (-5.4, 33.2, 33), (5.4, 44.4, 34.6), "fi_iron")
R.box("lantern", (-2.6, 36, 34.4), (2.6, 41.6, 37), "fi_teal")

# ---------------------------------------------------------------- wings
for s, side in SIDES:
    fore, hind = "wing_f" + side, "wing_b" + side
    R.bone(fore, (5 * s, 43, -4), "body", rotation=(0, 0, 13 * s))
    for x0, x1, z0, z1, y in ((5, 18, -12, 4, 42.4), (18, 32, -18, 3, 42.5), (32, 43, -21, -2, 42.4),
                              (43, 50, -20, -9, 42.5)):
        side_box(R, fore, s, x0, x1, y, y + 1.1, z0, z1, "fi_wing")
    for x0, x1, z0 in ((5, 18, -13.6), (18, 32, -19.6), (32, 44, -22.6)):
        side_box(R, fore, s, x0, x1, 42.1, 44, z0, z0 + 2, "fi_wing_dark")
    side_box(R, fore, s, 44, 51.4, 42.1, 43.9, -21.4, -19.4, "fi_wing_dark")
    for x, z in ((8, 4), (14, 4), (21, 3), (27, 3), (34, -2), (39, -2), (45, -9)):
        side_box(R, fore, s, x, x + 3.6, 42.6, 43.4, z, z + 2.6, "fi_snow_shade")
    side_box(R, fore, s, 29, 40, 42, 44, -15.6, -5.6, "fi_wing_dark")
    side_box(R, fore, s, 31, 38, 41.8, 44.2, -13.8, -7.4, "fi_blue")
    side_box(R, fore, s, 33, 36, 41.6, 44.4, -12.2, -9, "black")
    for x0, x1, z0, z1 in ((10, 22, -5, -2.6), (20, 27, -12, -9.6), (42, 47, -14, -12)):
        side_box(R, fore, s, x0, x1, 42.2, 43.8, z0, z1, "fi_snow")

    R.bone(hind, (5 * s, 41.6, 4), "body", rotation=(0, 0, 7 * s))
    for x0, x1, z0, z1, y in ((5, 20, 4.4, 18, 40.8), (20, 31, 8, 22, 40.9), (9, 20, 18, 26, 40.9)):
        side_box(R, hind, s, x0, x1, y, y + 1.1, z0, z1, "fi_wing")
    side_box(R, hind, s, 13, 16.4, 40.9, 41.9, 26, 36, "fi_wing_dark")
    side_box(R, hind, s, 12, 17.4, 40.7, 42.1, 36, 40, "fi_wing")
    side_box(R, hind, s, 13.6, 15.8, 40.5, 42.3, 37, 39, "fi_pink")
    side_box(R, hind, s, 17, 27, 40.4, 42.4, 10, 19, "fi_wing_dark")
    side_box(R, hind, s, 19, 25, 40.2, 42.6, 11.8, 17.2, "fi_pink")
    side_box(R, hind, s, 21, 23, 40, 42.8, 13.4, 15.6, "black")
    for x, z in ((21, 22), (26, 22), (9, 26), (15, 26), (31, 11), (31, 17)):
        side_box(R, hind, s, x, x + 3, 40.9, 41.7, z, z + 2.4, "fi_snow_shade")

# ---------------------------------------------------------------- legs, curled under it
for s, side in SIDES:
    for i, z in enumerate((-6, 0, 6)):
        leg = "leg_%s%d" % (side, i)
        R.bone(leg, (4.6 * s, 35, z), "body", rotation=((-18, 0, 18)[i], 0, 34 * s))
        R.box(leg, (4.6 * s - 1, 26, z - 1), (4.6 * s + 1, 35, z + 1), "fi_fur_dark")
        R.bone("foot_%s%d" % (side, i), (4.6 * s, 26.4, z), leg, rotation=(0, 0, -52 * s))
        R.box("foot_%s%d" % (side, i), (4.6 * s - 0.8, 17, z - 0.8), (4.6 * s + 0.8, 26.4, z + 0.8), "fi_coal")

hitbox_and_shadow(R, 40, 64, 42, 36)


# ---------------------------------------------------------------- animations
def wings(z, y=0, hz=None, hy=None):
    """z raises both pairs, y sweeps them back."""
    hz = z * 0.75 if hz is None else hz
    hy = y if hy is None else hy
    return {"wing_fr": (0, y, z), "wing_fl": (0, -y, -z), "wing_br": (0, hy, hz), "wing_bl": (0, -hy, -hz)}


def legs(x, z=0):
    pose = {}
    for s, side in SIDES:
        for i in range(3):
            pose["leg_%s%d" % (side, i)] = (x, 0, z * s)
    return pose


def flap(a, amp, rate, base=4):
    for s, side in SIDES:
        wave(a, "wing_f" + side, (0, 0, amp * s), rate=rate, base=(0, 0, base * s), dt=0.05)
        wave(a, "wing_b" + side, (0, 0, amp * 0.75 * s), rate=rate, phase=-0.1, base=(0, 0, base * s), dt=0.05)


def antennae(a, rate=1.0):
    wave(a, "ant_r", (8, 0, 5), rate=rate)
    wave(a, "ant_l", (8, 0, -5), rate=rate, phase=0.25)


def lantern(a, rate):
    wave(a, "lantern", (0.08, 0.08, 0.08), rate=rate, base=(1, 1, 1), channel="scale")


idle = R.anim("idle", 1.6, loop="loop", override=False)
flap(idle, 24, 2)
wave(idle, "body", (0, 2.2, 0), rate=2, phase=0.55, channel="position", dt=0.05)
wave(idle, "abdomen", (6, 4, 0), rate=1, phase=0.2)
wave(idle, "head", (4, 5, 0), rate=1)
antennae(idle)
lantern(idle, 2)

walk = R.anim("walk", 1.2, loop="loop", override=False)
flap(walk, 32, 2)
wave(walk, "body", (0, 2.6, 0), rate=2, phase=0.55, base=(0, 0, 0), channel="position", dt=0.05)
wave(walk, "abdomen", (8, 0, 0), rate=2, base=(-8, 0, 0))
wave(walk, "head", (3, 0, 0), rate=2, base=(8, 0, 0))
antennae(walk, 2)

spawn = R.anim("spawn", 2.4)
wrapped = dict(wings(78, -8), **{"body@p": (0, -26, 0), "head": (26, 0, 0), "abdomen": (-30, 0, 0),
                                 "ant_r": (50, 0, 0), "ant_l": (50, 0, 0), "lantern@s": 0.3})
seq(spawn, [
    (0.0, wrapped),
    (0.7, dict(wrapped, **{"lantern@s": 1.3, "body@p": (0, -24, 0)})),
    (1.0, dict(wrapped, **{"body": (0, 0, 7), "lantern@s": 0.8})),
    (1.5, dict(wings(-22, 6), **{"body@p": (0, -6, 0), "lantern@s": 1.4})),
    (1.75, dict(wings(58), **{"body@p": (0, 8, 0), "head": (-14, 0, 0)})),
    (2.05, dict(wings(-34), **{"body@p": (0, 4, 0), "abdomen": (14, 0, 0)})),
    (2.4, wings(0)),
])
spawn.cues.append({"at": 1.75, "name": "roar", "x": 0, "y": 2.8, "z": 0.8})

# Rears up, folds its wings back and stoops along the ground
dive = R.anim("dive", 2.8)
seq(dive, [
    (0.0, wings(0)),
    (0.3, dict(wings(48), **{"body@p": (0, 6, 2), "body": (-14, 0, 0)})),
    (0.55, dict(wings(-20), **{"body@p": (0, 9, 4), "body": (-22, 0, 0)})),
    (0.85, dict(wings(62, 12), **{"body@p": (0, 12, 6), "body": (-28, 0, 0), "head": (-14, 0, 0), "lantern@s": 1.5,
                                  "ant_r": (20, 0, 0), "ant_l": (20, 0, 0)})),
    (1.05, dict(wings(40, 62), **{"body@p": (0, -18, -4), "body": (30, 0, 0), "head": (-10, 0, 0),
                                  "abdomen": (14, 0, 0), "ant_r": (60, 0, 0), "ant_l": (60, 0, 0), **legs(30)})),
    (1.4, dict(wings(30, 66), **{"body@p": (0, -23, -3), "body": (14, 0, 0), "head": (-12, 0, 0),
                                 "ant_r": (64, 0, 0), "ant_l": (64, 0, 0), **legs(40)})),
    (1.8, dict(wings(36, 58), **{"body@p": (0, -20, -2), "body": (8, 0, 0), "ant_r": (50, 0, 0),
                                 "ant_l": (50, 0, 0), **legs(30)})),
    (2.15, dict(wings(-32, 14), **{"body@p": (0, -4, 2), "body": (-18, 0, 0), "abdomen": (16, 0, 0)})),
    (2.45, dict(wings(44), **{"body@p": (0, 4, 1), "body": (-6, 0, 0)})),
    (2.8, wings(0)),
])
dive.cues.append({"at": 1.05, "name": "swoop", "x": 0, "y": 1.2, "z": 1.0})

# Two great claps of its wings, each throwing a ring
buffet = R.anim("buffet", 2.9)
high = dict(wings(66, -6), **{"body@p": (0, 8, 3), "body": (-20, 0, 0), "head": (-10, 0, 0), "abdomen": (-18, 0, 0),
                              **legs(-24, 14)})
low = dict(wings(-44, -10), **{"body@p": (0, -10, -2), "body": (10, 0, 0), "head": (6, 0, 0), "abdomen": (24, 0, 0),
                               "lantern@s": 1.6, **legs(20)})
seq(buffet, [
    (0.0, wings(0)),
    (0.5, dict(high, **{"body@p": (0, 4, 2)})),
    (0.95, high),
    (1.08, high),
    (1.2, low),
    (1.65, high),
    (2.05, high),
    (2.2, low),
    (2.5, dict(wings(14), **{"body@p": (0, -3, 0)})),
    (2.9, wings(0)),
], interp="linear")
buffet.cues.append({"at": 1.2, "name": "clap", "x": 0, "y": 1.5, "z": 0.5})

# Shivers the frost off its wings, then flings it: once at one, again all round
dust = R.anim("dust", 2.8)
frames = [(0.0, wings(0))]
for i in range(1, 9):
    k = 1 if i % 2 else -1
    frames.append((i * 0.11, dict(wings(30 + 9 * k, 0, hz=20 - 8 * k), **{"body": (-8, 0, 2 * k), "lantern@s": 1.25,
                                                                          "ant_r": (-16, 0, 0),
                                                                          "ant_l": (-16, 0, 0)})))
frames += [
    (1.05, dict(wings(62, -10), **{"body@p": (0, 6, 5), "body": (-30, 0, 0), "abdomen": (-14, 0, 0)})),
    (1.2, dict(wings(-12, -46), **{"body@p": (0, -2, -5), "body": (16, 0, 0), "abdomen": (30, 0, 0),
                                   "head": (8, 0, 0)})),
    (1.55, dict(wings(20, -20), **{"body": (4, 0, 0)})),
    (1.75, dict(wings(64, 6), **{"body@p": (0, 8, 0), "body": (-18, 0, 0), "lantern@s": 1.6})),
    (1.9, dict(wings(-40, 0), **{"body@p": (0, -6, 0), "body": (6, 0, 0), "abdomen": (26, 0, 0)})),
    (2.3, dict(wings(16), **{"body@p": (0, -2, 0)})),
    (2.8, wings(0)),
]
seq(dust, frames, interp="linear")
dust.cues.append({"at": 1.2, "name": "puff", "x": 0, "y": 2.0, "z": 3.0})

# Hangs wide and still, drinking the light
channel = R.anim("channel", 1.6, loop="loop")
for s, side in SIDES:
    wave(channel, "wing_f" + side, (0, 0, 7 * s), rate=3, base=(0, -8 * s, 26 * s), dt=0.05)
    wave(channel, "wing_b" + side, (0, 0, 6 * s), rate=3, phase=-0.1, base=(0, 0, 18 * s), dt=0.05)
wave(channel, "body", (0, 1.4, 0), rate=1, channel="position")
wave(channel, "lantern", (0.35, 0.35, 0.35), rate=2, base=(1.35, 1.35, 1.35), channel="scale")
wave(channel, "abdomen", (6, 0, 0), rate=2, base=(20, 0, 0))
wave(channel, "head", (3, 8, 0), rate=1, base=(-12, 0, 0))
wave(channel, "ant_r", (6, 0, 8), rate=3, base=(-20, 0, 0))
wave(channel, "ant_l", (6, 0, -8), rate=3, base=(-20, 0, 0))

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, dict(wings(26, -8), **{"lantern@s": 1.4})),
    (0.65, dict(wings(76, -4), **{"body@p": (0, 8, 0), "body": (-26, 0, 0), "head": (-20, 0, 0),
                                  "lantern@s": 0.5, **legs(-30, 20)})),
    (1.0, dict(wings(-30, -30), **{"body@p": (0, -6, 0), "body": (12, 0, 0), "abdomen": (30, 0, 0),
                                   "lantern@s": 2.4, **legs(30, 30)})),
    (1.5, wings(0)),
])
blast.cues.append({"at": 1.0, "name": "roar", "x": 0, "y": 2.0, "z": 0})

stunned = R.anim("stunned", 1.6, loop="loop")
down = dict(wings(-15, 6, hz=-9), **{"body@p": (0, -27, 0), "body": (0, 0, 6), "head": (16, 0, 14),
                                     "abdomen": (10, 14, 0), "ant_r": (44, 0, 20), "ant_l": (60, 0, -14),
                                     "lantern@s": 0.75, **legs(0, 40)})
seq(stunned, [
    (0.0, down),
    (0.4, dict(down, **wings(-8, 6, hz=-5), **{"head": (16, 8, 4), "lantern@s": 1.0})),
    (0.8, down),
    (1.2, dict(down, **wings(-18, 6, hz=-12), **{"head": (16, -8, 20), "lantern@s": 0.6})),
    (1.6, down),
])

death = R.anim("death", 2.2, loop="hold")
dead = dict(wings(-22, 26, hz=-12), **{"body@p": (0, -24, 0), "body": (6, 0, 14), "head": (34, 10, 20),
                                       "abdomen": (6, 24, 0), "ant_r": (80, 0, 20), "ant_l": (86, 0, -30),
                                       "lantern@s": 0.25, **legs(-30, -20)})
seq(death, [
    (0.0, wings(0)),
    (0.4, dict(wings(72, -10), **{"body@p": (0, 10, 0), "body": (-34, 0, 0), "head": (-30, 0, 0), "lantern@s": 2.0})),
    (0.8, dict(wings(20, 10), **{"body@p": (0, -4, 0), "body": (10, 0, -14), "lantern@s": 1.2})),
    (1.15, dict(wings(50, 20), **{"body@p": (0, -18, 0), "body": (16, 0, 10), "lantern@s": 0.8})),
    (1.55, dead),
    (2.2, dead),
])
death.cues.append({"at": 1.5, "name": "thud", "x": 0, "y": 0.3, "z": 0})

SHOTS = {"spawn": [0, 0.7, 1.5, 1.75, 2.05], "idle": [0, 0.2, 0.6], "walk": [0, 0.3], "dive": [0.55, 0.85, 1.05, 1.4, 2.15],
         "buffet": [0.95, 1.2, 2.05, 2.2], "dust": [0.55, 1.05, 1.2, 1.75, 1.9], "channel": [0, 0.4], "blast": [0.65, 1.0],
         "stunned": [0, 0.4, 1.2], "death": [0.4, 0.8, 1.15, 2.2]}

if __name__ == "__main__":
    run(R, (8, 6, 2.5), SHOTS, (0, 36, 0), 56, yaw=36, pitch=24)
