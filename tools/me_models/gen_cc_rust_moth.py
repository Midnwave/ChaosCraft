#!/usr/bin/env python3
"""The Rust Moth: a moth the size of a cart that eats the gaol's iron, its wings grown over with chain mail
and marked with two burning eyes (cc_rust_moth). Front is -Z. Six blocks across the wings. Times match
RustMoth.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig, octa,  # noqa: E402
                                 seq, side_box, wave, SIDES)

R = new_rig("cc_rust_moth")

# ---------------------------------------------------------------- body
R.bone("body", (0, 24, 0), "turn")
octa(R, "body", (0, 24, -2), 8, 8, "moth_dark", axis="z")                      # thorax
octa(R, "body", (0, 25, -2), 9, 4, "cream", axis="z")                          # the ruff of fur
R.box("body", (-6, 30, -6), (6, 33, 4), "moth")
R.bone("abdomen", (0, 22, 6), "body")
for i, (y, z, r) in enumerate(((21.5, 10, 6.8), (19.8, 16, 6.2), (17.6, 21.5, 5.2), (15.4, 26.5, 4), (13.4, 30.5, 2.6))):
    octa(R, "abdomen", (0, y, z), r, 3.1, "moth" if i % 2 == 0 else "moth_dark", axis="z")
    R.cbox("abdomen", (0, y + r - 0.2, z), (r * 1.2, 1.4, 2.2), "rust")
R.box("abdomen", (-1, 11, 32), (1, 13.4, 36), "iron")

R.bone("head", (0, 25, -10), "body")
R.box("head", (-6, 20, -18), (6, 31, -9), "moth")
R.box("head", (-4.5, 29, -16), (4.5, 33, -10), "cream")
for s, side in SIDES:
    side_box(R, "head", s, 3.6, 8.6, 22.5, 29.5, -18.6, -13, "spirit")        # great eyes
    side_box(R, "head", s, 5, 7, 24.5, 27.5, -19.2, -18.6, "black")
    feeler = "feeler_" + side
    R.bone(feeler, (3.5 * s, 31, -15), "head")
    for k in range(6):
        x, y, z = 4 + k * 2.6, 32.5 + k * 3.2, -16 - k * 1.6
        side_box(R, feeler, s, x, x + 2.8, y, y + 3.6, z - 1, z + 1, "moth_dark")
        side_box(R, feeler, s, x + 2.6, x + 6.4 - k * 0.3, y + 1, y + 2.2, z - 0.4, z + 0.4, "cream")
        side_box(R, feeler, s, x - 3.6 + k * 0.3, x + 0.2, y + 1.6, y + 2.8, z - 0.4, z + 0.4, "cream")
# mouth: a coil of rusty wire
link(R, "head", (0, 19, -18), "y", "x", "rust", 6, 4, 1.2)
link(R, "head", (0, 15.6, -18.6), "y", "z", "iron", 6, 4, 1.2)

# six thin legs, hanging
for i, z in enumerate((-8, -2, 4)):
    for s, side in SIDES:
        leg = "leg%d%s" % (i, side)
        R.bone(leg, (5 * s, 18, z), "body", rotation=(0, 0, 22.5 * s))
        side_box(R, leg, s, 4.2, 6, 10, 18.5, z - 0.9, z + 0.9, "iron_dark")
        R.bone(leg + "_b", (5 * s, 10.4, z), leg, rotation=(0, 0, -45 * s))
        side_box(R, leg + "_b", s, 4.4, 5.8, 1, 10.6, z - 0.7, z + 0.7, "iron")
        side_box(R, leg + "_b", s, 3.6, 6.6, 0, 1.4, z - 1.6, z + 0.8, "tooth")

# ---------------------------------------------------------------- four wings of mail
for s, side in SIDES:
    wing = "wing_" + side
    R.bone(wing, (6 * s, 28, -5), "body")
    for x0, x1, z0, z1, mat, y in ((5, 16, -12, 4, "mail", 28), (16, 28, -18, 4, "mail", 28.1),
                                   (28, 40, -23, 1, "mail_rust", 28.2), (40, 49, -25, -8, "mail_rust", 28.3),
                                   (49, 54, -24, -14, "mail_rust", 28.4), (8, 24, 4, 9, "mail", 27.9)):
        side_box(R, wing, s, x0, x1, y - 0.6, y + 0.6, z0, z1, mat)
    # leading edge: a rib of chain
    for k in range(6):
        link(R, wing, ((9 + k * 8) * s, 28.6, -12.6 - k * 2.4), "x", "y", "iron" if k % 2 else "iron_dark", 9, 4.4, 1.4)
    # the staring eye on it, both faces
    for r, mat, t in ((7.6, "iron_dark", 0.9), (5.6, "hot", 1.1), (3.2, "black", 1.3), (1.2, "lamp", 1.5)):
        side_box(R, wing, s, 32 - r, 32 + r, 28.2 - t, 28.2 + t, -10 - r, -10 + r, mat)
    low = "low_" + side
    R.bone(low, (6 * s, 24, 2), "body")
    for x0, x1, z0, z1, mat, y in ((5, 16, 1, 18, "mail_rust", 24), (16, 27, 4, 24, "mail_rust", 23.9),
                                   (27, 34, 9, 22, "mail", 23.8), (9, 20, 18, 27, "mail", 23.7)):
        side_box(R, low, s, x0, x1, y - 0.5, y + 0.5, z0, z1, mat)
    for r, mat, t in ((5, "iron_dark", 0.8), (3.2, "spirit", 1.0), (1.4, "black", 1.2)):
        side_box(R, low, s, 19 - r, 19 + r, 24 - t, 24 + t, 13 - r, 13 + r, mat)
    link(R, low, (30 * s, 23, 21), "z", "x", "rust", 8, 5, 1.4)
    link(R, low, (30 * s, 22.4, 26), "z", "y", "iron", 8, 5, 1.4)

hitbox_and_shadow(R, 30, 36, 24, 48)


# ---------------------------------------------------------------- animations
def wings(up, sweep=0, low=None, low_sweep=None):
    """Positive up raises the wing tips; positive sweep draws them back."""
    low = up * 0.8 if low is None else low
    low_sweep = sweep * 0.7 if low_sweep is None else low_sweep
    return {"wing_r": (0, -sweep, up), "wing_l": (0, sweep, -up), "low_r": (0, -low_sweep, low),
            "low_l": (0, low_sweep, -low)}


def flap(a, rate, amp, base=0):
    for s, side in SIDES:
        wave(a, "wing_" + side, (0, 0, s * amp), rate=rate, base=(0, 0, s * base), dt=0.05)
        wave(a, "low_" + side, (0, 0, s * amp * 0.8), rate=rate, phase=-0.12, base=(0, 0, s * base * 0.7), dt=0.05)


def legs(tuck):
    out = {}
    for i in range(3):
        for s, side in SIDES:
            out["leg%d%s" % (i, side)] = (0, 0, s * tuck)
    return out


idle = R.anim("idle", 2.4, loop="loop", override=False)
flap(idle, 2, 26, 8)
bob(idle, "body", 2.6, rate=2, phase=-0.25)
wave(idle, "abdomen", (5, 0, 0), rate=2, phase=0.2)
wave(idle, "feeler_r", (9, 0, 6), rate=1)
wave(idle, "feeler_l", (9, 0, 6), rate=1, phase=0.4)

walk = R.anim("walk", 0.6, loop="loop", override=False)
flap(walk, 1, 46, 6)
bob(walk, "body", 3.4, rate=1, phase=-0.25)
wave(walk, "abdomen", (8, 0, 0), rate=1, phase=0.25)

spawn = R.anim("spawn", 2.4)
wrapped = merge(wings(-74, 26), legs(-20), {"turn@p": (0, 46, 0), "body": (40, 0, 0)})
seq(spawn, [
    (0.0, wrapped),
    (0.6, merge(wrapped, {"turn@p": (0, 30, 0), "turn": (0, 180, 0)})),
    (1.2, merge(wings(52, -10), legs(10), {"turn@p": (0, 6, 0), "body": (-44, 0, 0), "turn": (0, 360, 0)})),
    (1.5, merge(wings(-30, 0), {"turn@p": (0, 0, 0), "body": (-20, 0, 0), "turn": (0, 360, 0)})),
    (1.8, merge(wings(36), {"turn": (0, 360, 0)})),
    (2.1, merge(wings(-14), {"turn": (0, 360, 0)})),
    (2.4, {"turn": (0, 360, 0)}),
])

tiles = R.anim("tiles", 3.0)
high = merge(wings(66, -6), legs(-16), {"body": (-24, 0, 0), "turn@p": (0, 8, 0)})
beat = merge(wings(-52, 4), legs(20), {"body": (14, 0, 0), "turn@p": (0, -6, 0), "abdomen": (26, 0, 0)})
seq(tiles, [(0.0, {}), (0.8, high), (1.2, merge(high, wings(78, -8))), (1.4, beat), (1.6, beat),
            (1.95, merge(high, {"turn@p": (0, 6, 0)})), (2.1, beat), (2.4, beat), (3.0, {})])

swoop = R.anim("swoop", 3.0)
dive = merge(wings(16, 44), legs(-30), {"body": (32, 0, 0), "turn@p": (0, -10, 0), "abdomen": (-16, 0, 0)})
seq(swoop, [(0.0, {}), (0.6, merge(wings(50), {"body": (-30, 0, 0), "turn@p": (0, 14, 0)})),
            (1.15, merge(wings(62, 16), {"body": (-6, 0, 0), "turn@p": (0, 12, 0)})), (1.3, dive),
            (1.6, merge(dive, wings(-10, 40))), (1.9, merge(dive, wings(30, 40))),
            (2.3, merge(wings(-30, 10), {"body": (-24, 0, 0), "turn@p": (0, 6, 0)})), (3.0, {})])

flare = R.anim("flare", 2.8)
shut = merge(wings(-66, 30), {"body": (16, 0, 0), "head": (20, 0, 0)})
open_ = merge(wings(20, -14, low=-6, low_sweep=10), legs(24),
              {"body": (-66, 0, 0), "body@p": (0, 6, 0), "head": (46, 0, 0), "abdomen": (30, 0, 0)})
seq(flare, [(0.0, {}), (0.8, shut), (1.2, merge(shut, {"body@s": 0.92})), (1.4, merge(open_, {"body@s": 1.14})),
            (1.55, open_), (1.75, merge(open_, {"body@s": 1.08})), (2.0, open_), (2.8, {})])

channel = R.anim("channel", 0.8, loop="loop")
frames = []
for k in range(9):
    j = 1 if k % 2 else -1
    frames.append((k * 0.1, merge(wings(30 + 26 * j, -4), {"body": (-28, 0, 3 * j), "body@p": (0, 4 + j, 0),
                                                           "feeler_r": (-20 + 10 * j, 0, 14),
                                                           "feeler_l": (-20 - 10 * j, 0, -14),
                                                           "abdomen": (16 + 6 * j, 0, 0)})))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, merge(wings(40), {"body": (-28, 0, 0)})),
    (0.7, merge(wings(-70, 36), legs(-24), {"body": (30, 0, 0), "body@s": 0.86, "abdomen": (34, 0, 0)})),
    (1.0, merge(wings(74, -20), legs(26), {"body": (-46, 0, 0), "body@s": 1.18})),
    (1.5, {}),
])

stunned = R.anim("stunned", 1.6, loop="loop")
grounded = merge(wings(-20, -4, low=-14), legs(30), {"turn@p": (0, -15, 0), "body": (6, 0, 7), "head": (16, 0, 10),
                                                    "abdomen": (-14, 0, 0), "feeler_r": (40, 0, -20),
                                                    "feeler_l": (40, 0, 10)})
seq(stunned, [(0.0, grounded), (0.4, merge(grounded, wings(-8, -4, low=-6))), (0.8, merge(grounded, {"body": (6, 0, -7)})),
              (1.2, merge(grounded, wings(-28, -4, low=-20))), (1.6, grounded)])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, {}),
    (0.3, merge(wings(70, -16), {"body": (-40, 0, 0), "turn@p": (0, 10, 0)})),
    (0.7, merge(wings(-40, 20), {"body": (10, 0, 34), "turn": (0, 80, 0), "turn@p": (0, 6, 0)})),
    (1.1, merge(wings(56, 10), {"body": (30, 0, -30), "turn": (0, 170, 0), "turn@p": (0, -6, 0)})),
    (1.6, merge(wings(-18, 6, low=-12), legs(40), {"body": (4, 0, 16), "turn": (0, 220, 0), "turn@p": (0, -16, 0)})),
    (2.2, merge(wings(-24, 40, low=-16), legs(50), {"body": (10, 0, 14), "turn": (0, 220, 0), "turn@p": (0, -17, 0),
                                                    "body@s": 0.92, "head": (30, 0, 20)})),
])

SHOTS = {"spawn": [0, 0.6, 1.2, 2.4], "idle": [0, 0.3, 0.6], "walk": [0, 0.15, 0.45], "tiles": [0.8, 1.2, 1.4, 1.95],
         "swoop": [0.6, 1.3, 1.9, 2.3], "flare": [0.8, 1.2, 1.4, 1.75], "channel": [0, 0.1], "blast": [0.7, 1.0],
         "stunned": [0, 0.4, 0.8], "death": [0.3, 1.1, 2.2]}
KEYS = [("walk", 0.15), ("tiles", 1.2), ("tiles", 1.4), ("swoop", 1.3), ("flare", 0.8), ("flare", 1.55),
        ("channel", 0.1), ("blast", 1.0), ("stunned", 0.0), ("spawn", 0.6), ("death", 1.1), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (10, 5, 1.5), SHOTS, KEYS, (0, 24, -2), 62)
