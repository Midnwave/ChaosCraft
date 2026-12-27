#!/usr/bin/env python3
"""Old Brine, the Tide Walrus: a huge moon-walrus with long tusks and selenite growing from its back (cc_bm_walrus).

Front is -Z, the model's right is +X. About 3.5 blocks tall and 6 long. Times match TideWalrus.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "bluemoon"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_bm_kit import (SIDES, TAU, ball, bob, finish, hitbox_and_shadow, moved, new_rig,  # noqa: E402
                           octa, seg, seq, side_box, smooth, spike, wave)

R = new_rig("cc_bm_walrus")

# ---------------------------------------------------------------- the great round body
R.bone("body", (0, 14, 8), "turn")
R.box("body", (-20, 4, -8), (20, 28, 26), "bm_hide")
R.box("body", (-17, 1.5, -6), (17, 32, 24), "bm_hide")
R.box("body", (-22.5, 7, -4), (22.5, 23, 22), "bm_hide")
R.box("body", (-16, 0, -7), (16, 4.5, 27), "bm_hide_pale")
R.box("body", (-15, 2.5, 25), (15, 24, 34), "bm_hide_dark")
R.box("body", (-20.6, 12, 4), (20.6, 17, 6), "bm_hide_dark")
R.box("body", (-20.4, 11, 14), (20.4, 16, 16), "bm_hide_dark")
# moon crystals along the spine
spike(R, "body", (0, 31, 2), 20, 7, "bm_selenite", "bm_glow_white")
spike(R, "body", (-8, 30, 9), 15, 5, "bm_selenite", "bm_glow", "z", 22.5)
spike(R, "body", (8, 30, 11), 17, 5.5, "bm_selenite", "bm_glow", "z", -22.5)
spike(R, "body", (0, 31, 17), 13, 5, "bm_amethyst", "bm_glow_violet", "x", 22.5)
spike(R, "body", (13, 27, 0), 10, 4, "bm_selenite", "bm_glow_white", "z", -45)
spike(R, "body", (-13, 27, 18), 10, 4, "bm_selenite", "bm_glow_white", "z", 45)
for x, y, z, s in ((-18, 26, 8, 4), (15, 29, 20, 3), (-10, 31, 22, 3.4), (21.5, 20, 12, 3), (-22, 18, 0, 3.6),
                   (6, 31.5, -2, 3), (19, 24.5, 18, 2.6)):
    R.cbox("body", (x, y, z), (s, s, s), "bm_rock", rot=("y", 45))
    R.cbox("body", (x, y + s * 0.45, z), (s * 0.45, s * 0.45, s * 0.45), "bm_void", rot=("y", 45))

R.bone("tail", (0, 11, 32), "body")
R.box("tail", (-10, 2, 32), (10, 16, 41), "bm_hide_dark")
R.box("tail", (-7, 2.5, 40), (7, 11, 47), "bm_hide_dark")
for s, side in SIDES:
    fin = "fin_" + side
    R.bone(fin, (4 * s, 6, 45), "tail", rotation=(0, 20 * s, 0))
    side_box(R, fin, s, 1, 13, 2.5, 5.5, 44, 56, "bm_hide_dark")
    side_box(R, fin, s, 7, 17, 2, 4.6, 52, 62, "bm_hide")
    for k in range(3):
        side_box(R, fin, s, 8 + 3 * k, 10 + 3 * k, 2.4, 4.2, 61.5, 65, "bm_ivory")

# ---------------------------------------------------------------- chest, neck, head
R.bone("chest", (0, 16, -4), "body")
R.box("chest", (-19, 5, -22), (19, 34, -3), "bm_hide")
R.box("chest", (-16, 3, -25), (16, 37, -6), "bm_hide")
R.box("chest", (-12, 2, -26.5), (12, 24, -20), "bm_hide_pale")
R.box("chest", (-20, 14, -19), (20, 24, -8), "bm_hide_dark")
octa(R, "chest", (0, 37, -14), 9, 3, "bm_hide_dark")

R.bone("neck", (0, 30, -16), "chest")
R.box("neck", (-13.5, 24, -29), (13.5, 44, -12), "bm_hide")
R.box("neck", (-14.5, 27, -24), (14.5, 40, -16), "bm_hide")
R.box("neck", (-12, 21, -27), (12, 27, -15), "bm_hide_pale")

R.bone("head", (0, 36, -26), "neck")
R.box("head", (-12, 32, -41), (12, 50, -25), "bm_hide")
R.box("head", (-10, 49, -39), (10, 53, -28), "bm_hide")
R.box("head", (-12.6, 45.5, -41.6), (12.6, 49.4, -34), "bm_hide_dark")
for s, side in SIDES:
    side_box(R, "head", s, 5, 10, 41, 45.4, -41.8, -40.6, "bm_void")
    side_box(R, "head", s, 6, 9, 42, 44.4, -42.3, -41.6, "bm_glow")
    side_box(R, "head", s, 0.4, 11.4, 31, 40.5, -47.5, -39, "bm_hide_pale")
    for row, y in enumerate((33, 36, 38.6)):
        for k, x in enumerate((3, 6.4, 9.4)):
            side_box(R, "head", s, x, x + 0.9, y, y + 0.9, -48.4 - 0.1 * k, -47.3, "bm_ivory")
    # long whiskers
    side_box(R, "head", s, 10, 19, 34.2, 35, -46, -45.2, "bm_ivory", rot=("z", -22.5 * s), origin=(10 * s, 34.6, -45.6))
    side_box(R, "head", s, 10, 18, 37, 37.7, -44, -43.3, "bm_ivory", origin=(10 * s, 37.3, -43.6))
    side_box(R, "head", s, 9, 17, 31.6, 32.3, -45, -44.3, "bm_ivory", rot=("z", -45 * s), origin=(9 * s, 32, -44.6))
R.box("head", (-4, 39, -48.2), (4, 43.6, -41), "bm_hide_dark")
for s in (-1, 1):
    R.box("head", (s * 1.2, 40, -48.6), (s * 2.8, 42.4, -48), "bm_void")
# a crescent mark on the brow
for x, y, w, h in ((-3.5, 50, 2, 5), (-2, 54, 5, 2), (-2, 49.4, 5, 2)):
    R.box("head", (x, y - 2, -41.2), (x + w, y - 2 + h, -40), "bm_moon")

for s, side in SIDES:
    a, b = "tusk_" + side, "tusk2_" + side
    R.bone(a, (6 * s, 33, -44), "head")
    side_box(R, a, s, 4, 8, 19, 34, -46.5, -42.5, "bm_ivory")
    side_box(R, a, s, 3.6, 8.4, 30, 33.6, -47, -42, "bm_hide_dark")
    R.bone(b, (6 * s, 20, -44.5), a, rotation=(16, 0, 4 * s))
    side_box(R, b, s, 4.4, 7.6, 9, 20.5, -46, -43, "bm_ivory")
    side_box(R, b, s, 5, 7, 4, 9.5, -45.6, -43.4, "bm_pearl")

R.bone("jaw", (0, 32, -30), "head")
R.box("jaw", (-8.5, 26, -42), (8.5, 31.6, -27), "bm_hide_dark")
R.box("jaw", (-3.6, 31.2, -41), (3.6, 32.2, -31), "bm_void")
R.box("jaw", (-2.5, 30.8, -42.8), (2.5, 32, -36), "bm_glow_violet")

# ---------------------------------------------------------------- front flippers
for s, side in SIDES:
    a, b = "flip_" + side, "flip2_" + side
    R.bone(a, (17 * s, 20, -14), "chest")
    side_box(R, a, s, 15, 25, 8, 24, -20, -8, "bm_hide_dark")
    side_box(R, a, s, 18, 27, 4, 14, -21, -10, "bm_hide_dark")
    R.bone(b, (23 * s, 6, -15), a, rotation=(0, -16 * s, 0))
    side_box(R, b, s, 19, 34, 0.5, 6, -26, -9, "bm_hide")
    side_box(R, b, s, 24, 39, 0, 4, -31, -16, "bm_hide_dark")
    for k in range(4):
        side_box(R, b, s, 25 + 3.6 * k, 27.4 + 3.6 * k, 0.3, 3.4, -35, -30.6, "bm_ivory")

hitbox_and_shadow(R, 42, 52, 40, 60)


# ---------------------------------------------------------------- animations
def flippers(z=0, x=0, tip=0):
    """Both front flippers: z lifts them off the floor, negative x swings them forward."""
    out = {}
    for s, side in SIDES:
        out["flip_" + side] = (x, 0, z * s)
        out["flip2_" + side] = (0, 0, tip * s)
    return out


idle = R.anim("idle", 2.4, loop="loop", override=False)
wave(idle, "chest", (2.5, 0, 0), rate=1)
wave(idle, "neck", (-3, 3, 0), rate=1, phase=0.15)
wave(idle, "head", (4, 6, 0), rate=1, phase=0.3)
wave(idle, "jaw", (4, 0, 0), rate=2, base=(3, 0, 0))
wave(idle, "tail", (0, 8, 0), rate=1, phase=0.4)
for s, side in SIDES:
    wave(idle, "fin_" + side, (6, 0, 0), rate=1, phase=0.25 * s)
    wave(idle, "tusk_" + side, (1.5, 0, 0), rate=2)

walk = R.anim("walk", 1.4, loop="loop", override=False)
for s, side in SIDES:
    phase = 0.0 if s > 0 else 0.5

    def haul(t, phase=phase, s=s):
        u = TAU * (t / 1.4 + phase)
        return (-28 * math.sin(u), 0, s * max(0.0, 14 * math.cos(u)))
    walk.bake("flip_" + side, "rotation", haul, dt=0.05)
wave(walk, "body", (4, 4, 3), rate=2)
bob(walk, "body", 2.0, rate=2)
wave(walk, "chest", (6, 0, 0), rate=2, phase=0.2)
wave(walk, "neck", (-5, 0, 0), rate=2, phase=0.35)
wave(walk, "head", (6, 5, 0), rate=2, phase=0.5)
wave(walk, "tail", (10, 6, 0), rate=2, phase=0.6)

spawn = R.anim("spawn", 2.0)
seq(spawn, [
    (0.0, dict({"body@p": moved(0, -58, 0), "body": (-30, 0, 0), "neck": (-30, 0, 0), "head": (-30, 0, 0)}, **flippers(40))),
    (0.7, dict({"body@p": moved(0, -16, 0), "body": (-24, 0, 0), "neck": (-24, 0, 0), "head": (-24, 0, 0),
                "jaw": (34, 0, 0)}, **flippers(50, -30))),
    (1.2, dict({"body@p": moved(0, 0, 0), "body@s": (1.12, 0.82, 1.08), "neck": (12, 0, 0), "head": (14, 0, 0),
                "jaw": (6, 0, 0)}, **flippers(0, 0))),
    (1.6, {"body@s": (0.96, 1.06, 0.98), "neck": (-18, 0, 0), "head": (-18, 10, 0), "jaw": (38, 0, 0)}),
    (2.0, {}),
])

# Flop: it gathers itself, leaves the ground at 0.7 and lands flat at 1.4
flop = R.anim("flop", 3.2)
seq(flop, [
    (0.0, {}),
    (0.6, dict({"body@s": (1.08, 0.84, 1.04), "chest": (10, 0, 0), "neck": (10, 0, 0), "head": (16, 0, 0),
                "tail": (16, 0, 0)}, **flippers(0, 26))),
    (1.0, dict({"body@s": (0.94, 1.1, 1.0), "body": (-20, 0, 0), "neck": (-24, 0, 0), "head": (-20, 0, 0),
                "jaw": (30, 0, 0), "tail": (-22, 0, 0)}, **flippers(58, -40, 20))),
    (1.3, dict({"body": (16, 0, 0), "neck": (8, 0, 0), "head": (-6, 0, 0), "jaw": (34, 0, 0), "tail": (26, 0, 0)},
               **flippers(34, -20))),
    (1.45, dict({"body@s": (1.18, 0.72, 1.1), "neck": (20, 0, 0), "head": (14, 0, 0), "jaw": (8, 0, 0)},
                **flippers(-4, -34))),
    (1.75, dict({"body@s": (0.95, 1.08, 0.97), "neck": (-10, 0, 0), "head": (-6, 0, 0)}, **flippers(14, -16))),
    (2.3, dict({"neck": (6, 0, 0), "head": (6, 0, 0)}, **flippers(0, -6))),
    (3.2, {}),
])

# Furrow: two tusks down the flanks at 1.2, then both straight ahead at 1.9
furrow = R.anim("furrow", 3.0)
seq(furrow, [
    (0.0, {}),
    (0.85, dict({"chest": (-18, 0, 0), "neck": (-30, 0, 0), "head": (-28, 0, 0), "jaw": (10, 0, 0)}, **flippers(20, -20))),
    (1.2, dict({"chest": (14, 0, 0), "neck": (30, 0, 0), "head": (22, 0, 0), "body@s": (1.04, 0.92, 1.02)},
               **flippers(6, -30))),
    (1.55, dict({"chest": (-6, 0, 0), "neck": (-18, 20, 0), "head": (-20, 24, 0)}, **flippers(0, -10))),
    (1.9, dict({"chest": (16, 0, 0), "neck": (34, 0, 0), "head": (26, 0, 0), "body@s": (1.06, 0.9, 1.03)},
               **flippers(8, -30))),
    (2.4, {"chest": (6, 0, 0), "neck": (12, -12, 0), "head": (4, -16, 0)}),
    (3.0, {}),
])

# Bellow: a deep breath, then a roar across the yard from 1.4 to 2.4
bellow = R.anim("bellow", 3.2)
breath = dict({"chest": (-18, 0, 0), "chest@s": (1.12, 1.1, 1.06), "neck": (-22, 0, 0), "head": (-18, 0, 0)},
              **flippers(16, -10))
roar = dict({"chest": (4, 0, 0), "neck": (6, 0, 0), "head": (-8, 0, 0), "jaw": (46, 0, 0), "chest@s": (0.96, 0.96, 1.0)},
            **flippers(30, -20, 16))
seq(bellow, [
    (0.0, {}),
    (0.6, breath),
    (1.15, dict(breath, **{"neck": (-28, 0, 0), "head": (-24, 0, 0)})),
    (1.4, roar),
    (1.7, dict(roar, **{"head": (-8, 16, 4)})),
    (2.0, dict(roar, **{"head": (-8, -16, -4)})),
    (2.3, dict(roar, **{"head": (-8, 10, 0)})),
    (2.6, {"neck": (6, 0, 0), "head": (10, 0, 0), "jaw": (6, 0, 0)}),
    (3.2, {}),
])

channel = R.anim("channel", 1.6, loop="loop")
wave(channel, "chest", (4, 0, 0), rate=2, base=(-12, 0, 0))
wave(channel, "neck", (4, 10, 0), rate=2, base=(-20, 0, 0))
wave(channel, "head", (6, 14, 6), rate=2, phase=0.2, base=(-14, 0, 0))
wave(channel, "jaw", (12, 0, 0), rate=4, base=(20, 0, 0))
wave(channel, "tail", (10, 10, 0), rate=2)
for s, side in SIDES:
    wave(channel, "flip_" + side, (0, 0, 14 * s), rate=4, phase=0.25 * s, base=(-10, 0, 16 * s))

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, {"chest": (-12, 0, 0), "neck": (-20, 0, 0)}),
    (0.7, dict({"body": (-30, 0, 0), "chest": (-18, 0, 0), "neck": (-20, 0, 0), "head": (-10, 0, 0), "jaw": (40, 0, 0),
                "body@p": moved(0, 6, 0)}, **flippers(62, -40, 24))),
    (1.0, dict({"body@s": (1.2, 0.72, 1.12), "chest": (12, 0, 0), "neck": (16, 0, 0), "head": (6, 0, 0),
                "jaw": (44, 0, 0)}, **flippers(-4, -36))),
    (1.5, {}),
])

stunned = R.anim("stunned", 2.0, loop="loop")
slump = dict({"body@s": (1.08, 0.9, 1.04), "chest": (10, 0, 4), "neck": (20, 0, 8), "head": (16, 0, 14),
              "jaw": (22, 0, 0), "tail": (8, 14, 0)}, **flippers(-2, -46))
seq(stunned, [
    (0.0, slump),
    (0.5, dict(slump, **{"neck": (22, 8, 4), "head": (18, 12, 6)})),
    (1.0, dict(slump, **{"neck": (20, 0, -8), "head": (16, 0, -14)})),
    (1.5, dict(slump, **{"neck": (22, -8, -2), "head": (18, -12, -4)})),
    (2.0, slump),
])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, {}),
    (0.5, dict({"body": (-22, 0, 0), "neck": (-28, 0, 0), "head": (-26, 0, 0), "jaw": (42, 0, 0)}, **flippers(48, -30))),
    (1.2, dict({"body": (0, 0, 28), "neck": (8, 0, 6), "head": (10, 0, 8), "jaw": (20, 0, 0)}, **flippers(10, -20))),
    (1.7, dict({"body": (0, 0, 62), "body@p": moved(-6, 6, 0), "neck": (16, 0, 10), "head": (20, 0, 12),
                "jaw": (28, 0, 0), "tail": (0, -18, 0)}, **flippers(-24, 10))),
    (2.2, dict({"body": (0, 0, 70), "body@p": moved(-7, 7, 0), "body@s": (1.02, 0.96, 1.0), "neck": (20, 0, 14),
                "head": (24, 0, 16), "jaw": (30, 0, 0), "tail": (0, -22, 0)}, **flippers(-30, 14))),
])

SHOTS = {"spawn": [0, 0.7, 1.2, 1.6, 2.0], "idle": [0, 0.6, 1.2, 1.8], "walk": [0, 0.35, 0.7, 1.05],
         "flop": [0.6, 1.0, 1.3, 1.45, 2.3], "furrow": [0.85, 1.2, 1.55, 1.9, 2.4], "bellow": [0.6, 1.15, 1.5, 2.0, 2.6],
         "channel": [0, 0.4, 0.8], "blast": [0.7, 1.0, 1.25], "stunned": [0, 0.5, 1.0], "death": [0.5, 1.2, 1.7, 2.2]}

if __name__ == "__main__":
    finish(R, (8, 6, 2), SHOTS, (0, 26, 4), 56, yaw=42, pitch=16)
