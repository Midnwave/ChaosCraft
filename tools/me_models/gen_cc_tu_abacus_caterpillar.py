#!/usr/bin/env python3
"""Tally, the Abacus Caterpillar: counting beads that got up and walked off the frame
(cc_tu_abacus_caterpillar).

Front is -Z. About 6 blocks long and 3 tall. Times match TallyCaterpillar.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "tutorial"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import SIDES, TAU, finish, hitbox_and_shadow, new_rig, octa, seq, wave, bob  # noqa: E402
import gen_cc_tu_kit as tu  # noqa: E402

R = new_rig("cc_tu_abacus_caterpillar")

# ---------------------------------------------------------------- the body: five beads on a wooden rod
BEADS = [(-14, "orange"), (0, "yellow"), (14, "leaf"), (28, "blue"), (41, "purple")]
R.bone("spine", (0, 17, 12), "turn")
legs = []
for i, (z, colour) in enumerate(BEADS):
    b = "bead_%d" % i
    r = 13.0 - i * 0.9
    y = r + 4
    R.bone(b, (0, y, z), "spine")
    octa(R, b, (0, y, z), r, 4.6, colour, axis="z")
    octa(R, b, (0, y, z - 4.8), r * 0.72, 1.0, colour, axis="z")
    octa(R, b, (0, y, z + 4.8), r * 0.72, 1.0, colour, axis="z")
    R.box(b, (-2.2, y - 2.2, z - 7.6), (2.2, y + 2.2, z + 7.6), "wood")       # the rod
    octa(R, b, (0, y, z), r + 0.5, 1.0, "white_felt", axis="z")               # bright waist band
    # pips on top: this bead is number (i + 1)
    n = i + 1
    spots = {1: [(0, 0)], 2: [(-3, -2), (3, 2)], 3: [(-3.6, -2.6), (0, 0), (3.6, 2.6)],
             4: [(-3, -2.4), (3, -2.4), (-3, 2.4), (3, 2.4)],
             5: [(-3.6, -2.6), (3.6, -2.6), (0, 0), (-3.6, 2.6), (3.6, 2.6)]}[n]
    for px, pz in spots:
        R.box(b, (px - 1.2, y + r - 0.4, z + pz - 1.2), (px + 1.2, y + r + 0.8, z + pz + 1.2), "ink")
    for s, side in SIDES:
        leg = "leg_%s%d" % (side, i)
        x = (r - 4) * s
        R.bone(leg, (x, y - r + 4, z), b)
        R.box(leg, (x - 2.2, 2.4, z - 2.2), (x + 2.2, y - r + 5, z + 2.2), "wood_dark")
        R.box(leg, (x - 3, 0, z - 4.6), (x + 3, 3, z + 2.6), "black")
        legs.append((leg, i, s))

R.bone("tip", (0, 12, 48), "bead_4")
R.box("tip", (-1.6, 10.4, 47), (1.6, 13.6, 56), "wood")
for z, r in ((56.5, 3.4), (60, 2.4)):
    octa(R, "tip", (0, 12, z), r, 1.8, "red", axis="z")

# ---------------------------------------------------------------- neck and head
R.bone("neck", (0, 18, -20), "turn")
octa(R, "neck", (0, 22, -23), 9.5, 4.0, "yellow", axis="z")
R.box("neck", (-2.2, 14, -24), (2.2, 24, -19), "wood")
R.bone("head", (0, 30, -27), "neck")
tu.blob(R, "head", (0, 34, -31), (14.5, 13.5, 11), "red", pinch=0.74)
R.box("head", (-10, 24.6, -42.4), (10, 33, -40), "pink")                      # soft muzzle
for s, side in SIDES:
    tu.eye(R, "head", 5.8 * s, 38, -44, w=7, h=8, look=-0.7 * s)
    cx = 6.0 * s
    for x0, y0, x1, y1 in ((-4.8, 4.4, 4.8, 5.6), (-4.8, -5.6, 4.8, -4.4), (-4.8, -4.4, -3.6, 4.4),
                           (3.6, -4.4, 4.8, 4.4)):
        R.box("head", (cx + x0, 38 + y0, -45.4), (cx + x1, 38 + y1, -44.4), "black")
    R.box("head", (10.4 * s - 0.6, 37.4, -44.8), (10.4 * s + 0.6, 38.6, -30), "black")
    R.box("head", (8.5 * s, 27, -43), (11.5 * s, 29.6, -42), "tongue")        # cheeks
R.box("head", (-1.2, 37.4, -45.2), (1.2, 38.6, -44.4), "black")
R.box("head", (-2.4, 30.4, -43.8), (2.4, 33.4, -42.2), "nose")
# green eyeshade
R.box("head", (-12, 45, -40), (12, 47.4, -25), "cham_dark")
R.box("head", (-13, 45.4, -48), (13, 46.8, -39), "leaf")
R.box("head", (-10, 47.2, -37), (10, 49.4, -27), "cham_dark")
R.bone("jaw", (0, 27, -34), "head")
R.box("jaw", (-7, 21.4, -42.6), (7, 25.4, -34), "red")
R.box("jaw", (-5.6, 25, -42), (5.6, 26, -35), "mouth")
for x in (-4.6, -1.5, 1.6):
    R.box("jaw", (x, 25, -42.8), (x + 2.8, 27.2, -41.6), "eye_white")
for s, side in SIDES:
    ant = "ant_" + side
    R.bone(ant, (6 * s, 48, -31), "head", rotation=(0, 0, -24 * s))
    R.box(ant, (6 * s - 0.8, 47, -31.8), (6 * s + 0.8, 60, -30.2), "wood")
    octa(R, ant, (6 * s, 62.5, -31), 3.6, 2.8, "blue" if s > 0 else "leaf")

tu.dizzy(R, 62, 17, -30)
hitbox_and_shadow(R, 40, 44, 36, 56)

# ---------------------------------------------------------------- animations
PARTS = ["neck"] + ["bead_%d" % i for i in range(5)]


def ripple_wave(a, height, rate=1.0, dt=0.1, lag=0.12):
    for i, p in enumerate(PARTS):
        wave(a, p, (0, height, 0), rate=rate, phase=-lag * i, channel="position", dt=dt)


def legs_wave(a, swing, rate=1.0, lift=0.0):
    for leg, i, s in legs:
        phase = -0.12 * (i + 1) + (0.0 if s > 0 else 0.5)
        wave(a, leg, (swing, 0, 0), rate=rate, phase=phase)
        if lift:
            wave(a, leg, (0, lift, 0), rate=rate, phase=phase + 0.25, channel="position")


idle = R.anim("idle", 2.4, loop="loop", override=False)
ripple_wave(idle, 1.2)
wave(idle, "head", (4, 7, 0), phase=0.2)
wave(idle, "jaw", (3, 0, 0), rate=2)
wave(idle, "ant_r", (7, 0, 6), rate=2)
wave(idle, "ant_l", (7, 0, -6), rate=2, phase=0.3)
wave(idle, "tip", (0, 18, 0), rate=2)

walk = R.anim("walk", 1.0, loop="loop", override=False)
ripple_wave(walk, 3.0, lag=0.17)
legs_wave(walk, 28, lift=1.6)
wave(walk, "head", (6, 0, 4), rate=2)
wave(walk, "ant_r", (16, 0, 0), rate=2, phase=0.2)
wave(walk, "ant_l", (16, 0, 0), rate=2, phase=0.4)
wave(walk, "tip", (0, 26, 0))

# beads drop onto the rod one after another
spawn = R.anim("spawn", 2.4)
for i, p in enumerate(["bead_4", "bead_3", "bead_2", "bead_1", "bead_0", "neck"]):
    at = 0.12 + 0.24 * i
    spawn.key(p, "position", 0, (0, 90, 0), "linear")
    spawn.key(p, "position", at, (0, 90, 0), "linear")
    spawn.key(p, "position", at + 0.3, (0, 0, 0), "linear")
    spawn.key(p, "position", at + 0.42, (0, 5, 0), "catmullrom")
    spawn.key(p, "position", at + 0.54, (0, 0, 0), "linear")
    spawn.key(p, "scale", 0, (0, 0, 0), "step")
    spawn.key(p, "scale", at, (1, 1, 1), "step")
    spawn.key(p, "scale", at + 0.3, (1.25, 0.75, 1.1), "linear")
    spawn.key(p, "scale", at + 0.46, (1, 1, 1), "linear")
seq(spawn, [(0.0, {}), (1.7, {"head": (30, 0, 0), "jaw": (0, 0, 0)}), (1.95, {"head": (-20, 0, 0), "jaw": (26, 0, 0),
            "ant_r": (-30, 0, 0), "ant_l": (-30, 0, 0)}), (2.2, {"head": (6, 8, 0)}), (2.4, {})])

chomp = R.anim("chomp", 2.4)
seq(chomp, [
    (0.0, {}),
    (0.5, {"neck": (-22, 0, 0), "neck@p": (0, 6, 6), "head": (-10, 0, 0), "jaw": (16, 0, 0), "spine@p": (0, 0, 6),
           "spine@s": (1.04, 1.04, 0.88)}),
    (0.95, {"neck": (-32, 0, 0), "neck@p": (0, 10, 10), "head": (-14, 0, 0), "jaw": (44, 0, 0),
            "spine@p": (0, 0, 9), "spine@s": (1.08, 1.08, 0.8), "ant_r": (-26, 0, 0), "ant_l": (-26, 0, 0)}),
    (1.2, {"neck": (26, 0, 0), "neck@p": (0, -6, -18), "head": (-6, 0, 0), "jaw": (-4, 0, 0),
           "spine@p": (0, 0, -10), "spine@s": (0.94, 0.94, 1.2), "ant_r": (40, 0, 0), "ant_l": (40, 0, 0)}),
    (1.45, {"neck": (22, 0, 0), "neck@p": (0, -5, -16), "jaw": (8, 0, 0), "spine@p": (0, 0, -8),
            "spine@s": (0.96, 0.96, 1.14)}),
    (1.95, {"neck": (-6, 0, 0), "head": (8, 10, 0), "jaw": (16, 0, 0)}),
    (2.4, {}),
])

ripple = R.anim("ripple", 2.6)
for i, p in enumerate(PARTS):
    d = i * 0.05
    for t, v in ((0.0, 0), (0.35, -3), (0.75 + d, 26 - i), (1.2, 0), (1.3, 2), (1.6 + d, 26 - i), (2.0, 0),
                 (2.12, 3), (2.6, 0)):
        ripple.key(p, "position", min(t, 2.6), (0, v, 0))
    for t, s in ((0.0, (1, 1, 1)), (1.12, (1, 1, 1)), (1.22, (1.3, 0.74, 1.05)), (1.42, (1, 1, 1)),
                 (1.92, (1, 1, 1)), (2.02, (1.3, 0.74, 1.05)), (2.25, (1, 1, 1)), (2.6, (1, 1, 1))):
        ripple.key(p, "scale", t, s)
seq(ripple, [(0.0, {}), (0.75, {"head": (-24, 0, 0), "jaw": (30, 0, 0)}), (1.2, {"head": (14, 0, 0), "jaw": (0, 0, 0)}),
             (1.65, {"head": (-20, 0, 0), "jaw": (26, 0, 0)}), (2.0, {"head": (16, 0, 0)}), (2.6, {})])

# it bunches up and flicks its beads out in five directions
beadshot = R.anim("beadshot", 2.6)
curl = {"neck": (-18, 0, 0), "head": (26, 0, 0), "spine@s": (1.0, 1.06, 0.78), "bead_1@p": (0, 8, 0),
        "bead_2@p": (0, 14, 0), "bead_3@p": (0, 8, 0), "tip": (-40, 0, 0)}
spread = {"neck": (-6, 0, 0), "head": (-22, 0, 0), "jaw": (32, 0, 0), "spine@s": (1.0, 0.94, 1.08),
          "bead_0@s": 1.45, "bead_1@s": 1.45, "bead_2@s": 1.45, "bead_3@s": 1.45, "bead_4@s": 1.45,
          "tip": (30, 0, 0), "ant_r": (-20, 0, 30), "ant_l": (-20, 0, -30)}
seq(beadshot, [
    (0.0, {}), (0.6, curl),
    (0.85, dict(curl, **{"spine": (0, 0, 8), "head": (26, 10, 0)})),
    (1.05, dict(curl, **{"spine": (0, 0, -8), "head": (26, -10, 0)})),
    (1.22, dict(curl, **{"spine@s": (1.04, 1.1, 0.7)})),
    (1.4, spread), (1.75, {"bead_0@s": 0.85, "bead_1@s": 0.85, "bead_2@s": 0.85, "bead_3@s": 0.85,
                            "bead_4@s": 0.85}),
    (2.1, {"head": (6, 0, 0)}), (2.6, {}),
])

# rearing up to count
nod = R.anim("channel", 1.6, loop="loop")
up = {"neck": (-24, 0, 0), "neck@p": (0, 8, 4)}
seq(nod, [
    (0.0, dict(up, **{"head": (-6, 0, 0), "jaw": (4, 0, 0)})),
    (0.4, dict(up, **{"head": (20, -8, 0), "jaw": (26, 0, 0), "bead_1@p": (0, 4, 0), "ant_r": (24, 0, 0)})),
    (0.8, dict(up, **{"head": (-6, 0, 0), "jaw": (4, 0, 0), "bead_2@p": (0, 4, 0)})),
    (1.2, dict(up, **{"head": (20, 8, 0), "jaw": (26, 0, 0), "bead_3@p": (0, 4, 0), "ant_l": (24, 0, 0)})),
    (1.6, dict(up, **{"head": (-6, 0, 0), "jaw": (4, 0, 0)})),
])

blast = R.anim("blast", 1.6)
big = {"bead_0@p": (10, 22, -2), "bead_1@p": (-14, 30, 0), "bead_2@p": (14, 34, 0), "bead_3@p": (-12, 26, 2),
       "bead_4@p": (8, 18, 4), "neck": (-34, 0, 0), "neck@p": (0, 14, 6), "head": (-20, 0, 0), "jaw": (44, 0, 0),
       "bead_1": (0, 0, 40), "bead_2": (0, 0, -40), "bead_3": (0, 0, 30)}
seq(blast, [
    (0.0, {}),
    (0.55, {"neck": (-20, 0, 0), "head": (24, 0, 0), "spine@s": (1.0, 0.95, 0.74), "jaw": (6, 0, 0)}),
    (0.9, {"neck": (-24, 0, 0), "head": (30, 0, 0), "spine@s": (1.0, 0.92, 0.7)}),
    (1.05, big), (1.2, big), (1.45, {"spine@s": (1.1, 0.9, 1.06)}), (1.6, {}),
])

stunned = R.anim("stunned", 2.0, loop="loop")
flop = {"neck": (20, 0, 0), "neck@p": (0, -10, 0), "jaw": (26, 0, 0), "bead_0@p": (0, -3, 0),
        "bead_1@p": (0, -3, 0), "bead_2@p": (0, -3, 0), "bead_3@p": (0, -3, 0), "bead_4@p": (0, -3, 0),
        "ant_r": (40, 0, 30), "ant_l": (50, 0, -34)}
for _, i, s in legs:
    flop["leg_%s%d" % ("r" if s > 0 else "l", i)] = (0, 0, 40 * s)
seq(stunned, [
    (0.0, dict(flop, **{"head": (4, 0, 16), "bead_1": (0, 0, 10), "bead_3": (0, 0, -10)})),
    (0.5, dict(flop, **{"head": (10, 16, 0), "bead_1": (0, 0, 0), "bead_3": (0, 0, 0)})),
    (1.0, dict(flop, **{"head": (4, 0, -16), "bead_1": (0, 0, -10), "bead_3": (0, 0, 10)})),
    (1.5, dict(flop, **{"head": (10, -16, 0), "bead_1": (0, 0, 0), "bead_3": (0, 0, 0)})),
    (2.0, dict(flop, **{"head": (4, 0, 16), "bead_1": (0, 0, 10), "bead_3": (0, 0, -10)})),
])
tu.circle_stars(stunned)

# the rod gives way: the beads roll off to either side
death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, {}),
    (0.35, {"neck": (-30, 0, 0), "head": (-24, 0, 0), "jaw": (40, 0, 0), "bead_0@p": (0, 10, 0),
            "bead_1@p": (0, 16, 0), "bead_2@p": (0, 20, 0), "bead_3@p": (0, 16, 0), "bead_4@p": (0, 10, 0)}),
    (0.8, {"neck": (30, 0, 0), "neck@p": (0, -8, 0), "bead_0@p": (10, -2, 0), "bead_1@p": (-12, -1, 0),
           "bead_2@p": (14, 0, 0), "bead_3@p": (-10, 1, 0), "bead_4@p": (8, 2, 0), "head": (8, 0, 20),
           "bead_0": (0, 0, -50), "bead_1": (0, 0, 60), "bead_2": (0, 0, -70), "bead_3": (0, 0, 50),
           "bead_4": (0, 0, -40)}),
    (1.6, {"neck": (30, 0, 0), "neck@p": (0, -11, -4), "bead_0@p": (24, -3, -4), "bead_1@p": (-30, -2, 0),
           "bead_2@p": (34, -1, 4), "bead_3@p": (-26, 0, 8), "bead_4@p": (18, 1, 14), "head": (10, 0, 58),
           "bead_0": (0, 40, -180), "bead_1": (0, -30, 180), "bead_2": (0, 20, -270), "bead_3": (0, -50, 180),
           "bead_4": (0, 60, -180), "jaw": (30, 0, 0), "ant_r": (50, 0, 30), "ant_l": (50, 0, -30)}),
    (2.4, {"neck": (30, 0, 0), "neck@p": (0, -11, -4), "bead_0@p": (26, -3, -4), "bead_1@p": (-33, -2, 0),
           "bead_2@p": (37, -1, 4), "bead_3@p": (-29, 0, 8), "bead_4@p": (20, 1, 15), "head": (10, 0, 66),
           "bead_0": (0, 40, -180), "bead_1": (0, -30, 180), "bead_2": (0, 20, -270), "bead_3": (0, -50, 180),
           "bead_4": (0, 60, -180), "jaw": (30, 0, 0), "ant_r": (60, 0, 34), "ant_l": (60, 0, -34)}),
])

R.hide_unused(("dizzy",))

SHOTS = {"spawn": [0.5, 1.0, 1.5, 1.95, 2.4], "idle": [0, 0.6, 1.2], "walk": [0, 0.25, 0.5, 0.75],
         "chomp": [0.5, 0.95, 1.2, 1.95], "ripple": [0.8, 1.22, 1.65, 2.02], "beadshot": [0.6, 1.22, 1.4, 1.75],
         "channel": [0, 0.4, 1.2], "blast": [0.9, 1.05, 1.45], "stunned": [0, 0.5, 1.0],
         "death": [0.35, 0.8, 1.6, 2.4]}

if __name__ == "__main__":
    finish(R, (8, 5, 1.5), SHOTS, (0, 28, 4), 54, yaw=58, pitch=18)
