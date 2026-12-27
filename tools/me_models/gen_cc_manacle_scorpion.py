#!/usr/bin/env python3
"""The Manacle Scorpion: a gaol-bred scorpion plated in prison iron, its pincers two hinged manacles and
its sting a spiked ball on a chain tail (cc_manacle_scorpion). Front is -Z. About 2.5 blocks tall and 4
long. Times match ManacleScorpion.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig, octa,  # noqa: E402
                                 seq, side_box, wave, SIDES)

R = new_rig("cc_manacle_scorpion")

# ---------------------------------------------------------------- body: head plate and a segmented back
R.bone("body", (0, 12, 0), "turn")
R.box("body", (-11, 8, -14), (11, 17, 2), "scorp")
R.box("body", (-9, 17, -12), (9, 19, 0), "iron_dark")                       # riveted head plate
R.box("body", (-10, 16.5, -13), (10, 17.5, -11), "iron_rivet")
R.box("body", (-7, 6, -12), (7, 8, 12), "scorp_red")                        # belly
for s, side in SIDES:
    side_box(R, "body", s, 3, 6.4, 17.5, 20.5, -15, -13, "ember")           # main eyes
    side_box(R, "body", s, 7.6, 9.4, 16, 18, -14.6, -13.4, "ember")
    side_box(R, "body", s, 1, 4, 9, 13, -17, -14, "scorp_red")              # mouthparts
    side_box(R, "body", s, 1.6, 3, 6.5, 9, -17.4, -15.8, "tooth")
for i, (z, half, top) in enumerate(((2, 10.5, 18.5), (8, 9.5, 17.5), (14, 8, 16))):
    R.box("body", (-half, 8, z), (half, top, z + 6.4), "scorp")
    R.box("body", (-half - 0.6, top - 3, z + 1.4), (half + 0.6, top - 1.2, z + 3.4), "iron_band")
    R.box("body", (-2, top, z + 1), (2, top + 2.2, z + 5), "scorp_red")
    for s, side in SIDES:
        side_box(R, "body", s, half - 1, half + 1.4, top - 1.5, top + 1.2, z + 1.6, z + 3.2, "rust")

# ---------------------------------------------------------------- eight legs: thigh out, shin down
LEG_Z = (-9, -2, 5, 12)
FAN = (38, 12, -14, -40)
for i, (z, fan) in enumerate(zip(LEG_Z, FAN)):
    for s, side in SIDES:
        leg, shin = "leg%d%s" % (i, side), "shin%d%s" % (i, side)
        R.bone(leg, (9 * s, 11, z), "turn", rotation=(0, -fan * s, 22.5 * s))
        side_box(R, leg, s, 9, 23, 9.6, 13.6, z - 2, z + 2, "scorp")
        side_box(R, leg, s, 19.5, 25, 11, 16, z - 2.6, z + 2.6, "iron_dark")   # knee cop
        R.bone(shin, (22 * s, 13, z), leg, rotation=(0, 0, -22.5 * s))
        side_box(R, shin, s, 21.6, 26.4, 5, 13, z - 1.9, z + 1.9, "scorp")
        side_box(R, shin, s, 23.6, 27.4, -2, 6, z - 1.6, z + 1.6, "scorp_red")
        side_box(R, shin, s, 24.8, 27, -5.6, -1.6, z - 1, z + 1, "tooth")

# ---------------------------------------------------------------- the two manacle pincers
for s, side in SIDES:
    arm, hand = "arm_" + side, "hand_" + side
    R.bone(arm, (9 * s, 12, -11), "body")
    side_box(R, arm, s, 8, 17, 10, 15, -16, -9, "scorp")
    side_box(R, arm, s, 13, 20, 10.5, 15.5, -24, -14, "scorp")
    side_box(R, arm, s, 12.5, 20.5, 14.5, 16.5, -22, -17, "iron_band")
    R.bone(hand, (17 * s, 13, -23), arm)
    side_box(R, hand, s, 14, 20, 10, 16, -29, -22, "iron_dark")             # wrist block and hinge
    side_box(R, hand, s, 15.6, 18.4, 8.6, 17.4, -28, -25, "iron_rivet")
    for half, out in (("out", 1), ("in", -1)):
        jaw = "jaw_%s_%s" % (half, side)
        R.bone(jaw, (17 * s, 13, -28), hand)
        x = lambda v: 17 + out * v                                          # noqa: E731
        lo = lambda a, b: (min(x(a), x(b)), max(x(a), x(b)))                # noqa: E731
        x0, x1 = lo(2.4, 9)
        side_box(R, jaw, s, x0, x1, 10.6, 15.4, -32, -28, "iron")
        x0, x1 = lo(6.6, 11)
        side_box(R, jaw, s, x0, x1, 10.6, 15.4, -42, -31, "iron")
        x0, x1 = lo(2.6, 9)
        side_box(R, jaw, s, x0, x1, 10.6, 15.4, -45, -41, "iron")
        x0, x1 = lo(0.4, 3.2)
        side_box(R, jaw, s, x0, x1, 11.4, 14.6, -44.6, -41.6, "rust")       # hasp
        x0, x1 = lo(8, 11.6)
        side_box(R, jaw, s, x0, x1, 9.8, 16.2, -37.5, -35.5, "iron_band")
        for zz in (-40, -34):
            x0, x1 = lo(4.6, 6.8)
            side_box(R, jaw, s, x0, x1, 12, 14, zz, zz + 1.6, "tooth")      # teeth inside the cuff

# ---------------------------------------------------------------- the chain tail and its stinger
TAIL = ((0, 13, 20), (0, 15, 27), (0, 24, 32), (0, 35, 32), (0, 44, 26), (0, 48, 16), (0, 47, 6))
previous = "body"
for i in range(len(TAIL) - 1):
    a, b = TAIL[i], TAIL[i + 1]
    name = "tail%d" % i
    R.bone(name, a, previous)
    mid = tuple((a[k] + b[k]) / 2 for k in range(3))
    size = 5.6 - i * 0.45
    octa(R, name, mid, size, size * 0.82, "scorp" if i % 2 == 0 else "scorp_red", axis="x")
    R.cbox(name, a, (size * 2.3, 2.6, 2.6), "iron_band")
    previous = name
R.bone("sting", TAIL[-1], previous)
link(R, "sting", (0, 46, 1), "z", "x", "iron", 7, 5, 1.6)
link(R, "sting", (0, 44.5, -3.6), "z", "y", "iron_dark", 7, 5, 1.6)
R.bone("ball", (0, 43, -8), "sting")
octa(R, "ball", (0, 42, -11), 6.4, 4.4, "iron_dark")
octa(R, "ball", (0, 42, -11), 4.6, 6, "iron")
for dx, dy, dz in ((0, 9, 0), (0, -9, 0), (9, 0, 0), (-9, 0, 0), (0, 0, -9)):
    R.cbox("ball", (dx * 0.86, 42 + dy * 0.86, -11 + dz * 0.86),
           (2 if dx == 0 else 4, 2 if dy == 0 else 4, 2 if dz == 0 else 4), "tooth")
R.box("ball", (-1.4, 33.5, -12.4), (1.4, 37, -9.6), "poison")               # the venom drop

hitbox_and_shadow(R, 34, 40, 20, 52)

# ---------------------------------------------------------------- animations
LEGS = [(i, side, s) for i in range(4) for s, side in SIDES]


def jaws(r, l=None):
    l = r if l is None else l
    return {"jaw_out_r": (0, r, 0), "jaw_in_r": (0, -r, 0), "jaw_out_l": (0, -l, 0), "jaw_in_l": (0, l, 0)}


def arms(out_r, out_l=None, lift=0, reach=0):
    """Positive out swings a pincer away from the middle; reach pushes it forward."""
    out_l = out_r if out_l is None else out_l
    return {"arm_r": (lift, out_r, 0), "arm_l": (lift, -out_l, 0), "arm_r@p": (0, 0, -reach),
            "arm_l@p": (0, 0, -reach)}


def tail(*degrees):
    return {"tail%d" % i: (d, 0, 0) for i, d in enumerate(degrees)}


def crouch(down, spread=0):
    out = {"body@p": (0, -down, 0)}
    for i, side, s in LEGS:
        out["leg%d%s" % (i, side)] = (0, 0, s * spread)
        out["shin%d%s" % (i, side)] = (0, 0, -s * spread)
    return out


idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "body", 1.0)
for i in range(6):
    wave(idle, "tail%d" % i, (4, 0, 0), rate=1, phase=i * 0.07)
wave(idle, "tail2", (0, 7, 0), rate=1, phase=0.3)
wave(idle, "sting", (8, 6, 0), rate=2)
for s, side in SIDES:
    wave(idle, "arm_" + side, (4, 6 * s, 0), rate=1, phase=0.25 if s > 0 else 0.6)
    wave(idle, "jaw_out_" + side, (0, 9 * s, 0), rate=2, phase=0.1, base=(0, 10 * s, 0))
    wave(idle, "jaw_in_" + side, (0, -9 * s, 0), rate=2, phase=0.1, base=(0, -10 * s, 0))

walk = R.anim("walk", 0.64, loop="loop", override=False)
bob(walk, "body", 1.2, rate=2)
for i, side, s in LEGS:
    phase = 0.0 if (i + (0 if s > 0 else 1)) % 2 == 0 else 0.5
    wave(walk, "leg%d%s" % (i, side), (0, 20, 0), rate=1, phase=phase)
    wave(walk, "shin%d%s" % (i, side), (0, 0, -13 * s), rate=1, phase=phase + 0.25)
for i in range(6):
    wave(walk, "tail%d" % i, (3, 4, 0), rate=1, phase=i * 0.1)

spawn = R.anim("spawn", 2.4)
dug = merge(crouch(18, -20), tail(50, 40, 30, 30, 20, 10), arms(-20, lift=30), jaws(0))
seq(spawn, [
    (0.0, dug),
    (0.7, merge(crouch(14, -10), tail(40, 30, 20, 20, 10, 0), arms(0, lift=-40), jaws(34))),
    (1.3, merge(crouch(-5, 14), tail(-16, -10, -8, -6, 0, 0), arms(30, lift=-24), jaws(40))),
    (1.6, merge(crouch(2, 0), arms(10), jaws(0))),
    (1.85, merge(jaws(36), arms(14))),
    (2.0, jaws(0)),
    (2.4, {}),
])

snap = R.anim("snap", 2.8)
cocked = merge(crouch(3, 8), arms(58, lift=-14, reach=-4), jaws(46), tail(-10, -8, -6, 0, 0, 0))
sideways = merge(crouch(2, 4), arms(44, lift=4, reach=6), jaws(0))
together = merge(crouch(5, 6), arms(-24, lift=6, reach=11), jaws(0), {"body": (6, 0, 0)})
seq(snap, [
    (0.0, {}),
    (0.6, cocked),
    (1.05, merge(cocked, {"arm_r": (-18, 66, 0), "arm_l": (-18, -66, 0)})),
    (1.2, sideways),
    (1.45, merge(sideways, jaws(8))),
    (1.75, merge(crouch(2, 4), arms(8, lift=-22, reach=-8), jaws(50), {"body": (-8, 0, 0)})),
    (1.9, together),
    (2.3, together),
    (2.8, {}),
])

sting = R.anim("sting", 3.0)
raised = merge(tail(-20, -14, -10, -8, -14, -20), crouch(4, 10), arms(30), jaws(30), {"body": (8, 0, 0)})
stab = merge(tail(14, 16, 16, 18, 24, 30), crouch(1, 4), arms(34, lift=8), jaws(10), {"body": (-6, 0, 0)},
             {"ball@s": 0.0})
drawn = merge(tail(-12, -8, -6, -4, -8, -10), crouch(3, 8), arms(30), jaws(24), {"ball@s": 0.0})
seq(sting, [
    (0.0, {}),
    (0.8, raised),
    (1.05, merge(raised, tail(-26, -18, -12, -10, -16, -24))),
    (1.2, stab),
    (1.45, drawn),
    (1.65, stab),
    (1.9, drawn),
    (2.1, stab),
    (2.4, drawn),
    (2.7, merge(tail(0, 0, 0, 0, 0, 0), {"ball@s": 1.0})),
    (3.0, {}),
])

flail = R.anim("flail", 3.4)
low = merge(tail(34, 30, 14, 2, -2, 0), crouch(4, 14), arms(46), jaws(34), {"ball@s": 0.0, "sting@s": 0.0})
seq(flail, [
    (0.0, {}),
    (0.7, merge(low, {"turn": (0, -76, 0)})),
    (1.1, merge(low, {"turn": (0, -104, 0)})),
    (1.2, merge(low, {"turn": (0, -111, 0)})),
    (1.6, merge(low, {"turn": (0, -166, 0)})),
    (2.0, merge(low, {"turn": (0, -221, 0)})),
    (2.4, merge(low, {"turn": (0, -221, 0)})),
    (2.8, merge(low, {"turn": (0, -166, 0)})),
    (3.2, merge(low, {"turn": (0, -111, 0)})),
    (3.4, {}),
], interp="linear")

# the tail jammed flat behind it while you break it
stuck = R.anim("stuck", 1.0, loop="loop")
flat = merge(tail(-30, -45, -25, -24, -34, -28), crouch(2, 10), arms(30), {"sting": (-10, 0, 0)})
frames = []
for k in range(11):
    j = 1 if k % 2 else -1
    frames.append((k * 0.1, merge(flat, jaws(18 + 14 * j), {"body": (3 * j, 2 * j, 0), "body@p": (0, -2, j)})))
seq(stuck, frames)

channel = R.anim("channel", 1.0, loop="loop")
frames = []
for k in range(11):
    j = 1 if k % 2 else -1
    frames.append((k * 0.1, merge(tail(62, 40, 8, -12, -20, -14), crouch(5, 12 + j), arms(24 + 8 * j, lift=4),
                                  jaws(24 + 18 * j), {"body": (-4, 3 * j, 0), "tail3": (-12, 6 * j, 0)})))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, merge(tail(20, 16, 8, 0, 0, 0), arms(20), jaws(30))),
    (0.7, merge(tail(-30, -22, -16, -10, -12, -20), crouch(8, 18), arms(56, lift=-30), jaws(50),
                {"body": (12, 0, 0)})),
    (1.0, merge(tail(20, 24, 22, 20, 24, 28), crouch(-6, -8), arms(-20, lift=20, reach=8), jaws(0),
                {"body": (-14, 0, 0), "ball@s": 1.5})),
    (1.5, {}),
])

stunned = R.anim("stunned", 1.6, loop="loop")
slump = merge(tail(52, 44, 30, 16, 4, 0), crouch(6, 22), arms(38, lift=12), jaws(44, 30),
              {"body": (4, 0, 8), "sting": (30, 0, 0)})
seq(stunned, [(0.0, slump), (0.4, merge(slump, {"body": (6, 8, 2), "tail3": (16, 14, 0)})),
              (0.8, merge(slump, {"body": (2, 0, -8)})),
              (1.2, merge(slump, {"body": (6, -8, 2), "tail3": (16, -14, 0)})), (1.6, slump)])

death = R.anim("death", 2.2, loop="hold")
curl = {}
for i, side, s in LEGS:
    curl["leg%d%s" % (i, side)] = (0, 0, s * 46)
    curl["shin%d%s" % (i, side)] = (0, 0, s * 52)
seq(death, [
    (0.0, {}),
    (0.5, merge(tail(-30, -20, -16, -12, -16, -24), arms(60, lift=-40), jaws(50), crouch(-6, -8))),
    (0.9, merge(tail(10, 20, 30, 34, 36, 40), arms(30), jaws(10), {"body": (0, 14, -10)})),
    (1.5, merge(curl, tail(34, 40, 34, 30, 30, 36), arms(-20, lift=20), jaws(0),
                {"turn": (0, 0, 172), "turn@p": (0, 18, 0)})),
    (2.2, merge(curl, tail(46, 48, 40, 32, 30, 30), arms(-30, lift=30), jaws(14),
                {"turn": (0, 0, 180), "turn@p": (0, 17, 0), "sting": (30, 0, 0)})),
])

SHOTS = {"spawn": [0, 0.7, 1.3, 2.4], "idle": [0, 0.6, 1.2], "walk": [0, 0.16, 0.32], "snap": [0.6, 1.2, 1.75, 1.9],
         "sting": [0.8, 1.2, 1.65, 2.1], "flail": [0.7, 1.2, 2.0, 2.8], "stuck": [0, 0.1], "channel": [0, 0.1], "blast": [0.7, 1.0],
         "stunned": [0, 0.4, 0.8], "death": [0.5, 1.5, 2.2]}
KEYS = [("walk", 0.16), ("snap", 1.05), ("snap", 1.2), ("snap", 1.9), ("sting", 1.05), ("sting", 1.2),
        ("flail", 1.6), ("stuck", 0.0), ("blast", 1.0), ("stunned", 0.0), ("spawn", 0.7), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (6, 4.5, 1.5), SHOTS, KEYS, (0, 22, -4), 50)
