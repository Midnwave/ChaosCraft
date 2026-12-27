#!/usr/bin/env python3
"""Lockjaw: a strongbox that has been shut in the dark too long. It walks on four iron legs, its lid is
its upper jaw, its tongue is a chain with a key on the end and it keeps eating the gaol's money
(cc_lockjaw). Front is -Z. About 2.5 blocks tall and 2.5 wide. Times match Lockjaw.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig,  # noqa: E402
                                 seq, side_box, wave, SIDES)

R = new_rig("cc_lockjaw")

# ---------------------------------------------------------------- the box
R.bone("box", (0, 14, 0), "turn")
R.box("box", (-18, 10, -13), (18, 26, 13), "wood_dark")
R.box("box", (-18.6, 9.4, -13.6), (18.6, 13, 13.6), "iron_band")
R.box("box", (-18.6, 23.4, -13.6), (18.6, 26.4, 13.6), "brass")
for x in (-12, 12):
    R.box("box", (x - 2.2, 12.8, -13.9), (x + 2.2, 23.6, 13.9), "iron_rivet")
for x in (-18, 18):
    for z in (-13, 13):
        R.box("box", (x - 2.4, 9, z - 2.4), (x + 2.4, 27, z + 2.4), "iron_dark")
# the mouth inside
R.box("box", (-15.5, 25.6, -10.5), (15.5, 26.8, 10.5), "gullet_glow")
R.box("box", (-10, 26.4, -4), (10, 27.2, 9), "flesh_dark")
for x in range(-15, 16, 6):
    R.box("box", (x - 1.6, 26.4, -12.8), (x + 1.6, 31, -10.6), "tooth")
    R.box("box", (x - 0.7, 31, -12.3), (x + 0.7, 32.6, -11.1), "tooth")
for z in (-6, 0, 6):
    for s in (-1, 1):
        R.box("box", (s * 16.6 - 1, 26.4, z - 1.4), (s * 16.6 + 1, 29.8, z + 1.4), "tooth")
# coins it has not swallowed
for x, z, y in ((-9, 4, 27), (7, 2, 27), (11, -5, 27), (-4, -6, 27)):
    R.cbox("box", (x, y, z), (4, 1.6, 4), "gold", rot=("y", 45))

R.bone("lock", (0, 23, -14), "box")
R.box("lock", (-4.6, 13, -16.6), (4.6, 21, -14), "brass")
R.box("lock", (-1.2, 15, -17.2), (1.2, 18.6, -16.6), "black")
R.box("lock", (-3.4, 21, -16), (-1.8, 25, -14.4), "iron")
R.box("lock", (1.8, 21, -16), (3.4, 25, -14.4), "iron")

# ---------------------------------------------------------------- the lid, hinged along the back
R.bone("lid", (0, 27, 13), "box")
R.box("lid", (-18, 28.6, -13), (18, 35, 13), "wood")
R.box("lid", (-18.6, 27.4, -13.6), (18.6, 30, 13.6), "brass")
R.box("lid", (-18, 35, -10.5), (18, 39, 10.5), "wood")
R.box("lid", (-18, 39, -6.5), (18, 41.4, 6.5), "wood_dark")
for x in (-12, 12):
    R.box("lid", (x - 2.2, 29.8, -13.9), (x + 2.2, 35.2, 13.9), "iron_rivet")
    R.box("lid", (x - 2.2, 34.8, -11), (x + 2.2, 39.6, 11), "iron_rivet")
    R.box("lid", (x - 2.2, 39.2, -7), (x + 2.2, 42, 7), "iron_rivet")
for x in (-18, 18):
    R.box("lid", (x - 1.2, 28, -14), (x + 1.2, 36, 14), "iron_dark")
for x in range(-12, 13, 6):
    R.box("lid", (x - 1.6, 23.6, -13.2), (x + 1.6, 28, -11), "tooth")
    R.box("lid", (x - 0.7, 22, -12.7), (x + 0.7, 23.6, -11.5), "tooth")
R.box("lid", (-15.5, 27.0, -10.5), (15.5, 27.8, 10.5), "gullet")
for s, side in SIDES:
    side_box(R, "lid", s, 3.4, 10.4, 31, 36.4, -15.4, -13.4, "iron_dark")
    side_box(R, "lid", s, 4.8, 9, 32.2, 35.2, -15.9, -15.4, "hot")
    side_box(R, "lid", s, 6.4, 7.4, 32.4, 35, -16.2, -15.9, "black")
    side_box(R, "lid", s, 3, 11, 36.4, 38, -16, -13, "iron")

# ---------------------------------------------------------------- the tongue, a chain with a key
R.bone("tongue", (0, 27.4, 6), "box")
for i in range(6):
    link(R, "tongue", (0, 27.6, 3 - 4.6 * i), "z", "y" if i % 2 == 0 else "x", "rust" if i % 2 else "iron",
         6.4, 4.6, 1.5)
R.bone("key", (0, 27.6, -23), "box")
R.box("key", (-1.2, 26.6, -30), (1.2, 28.6, -23), "gold")
R.box("key", (-4.5, 26.6, -36), (4.5, 28.6, -34), "gold")
R.box("key", (-4.5, 26.6, -30), (4.5, 28.6, -28), "gold")
for s in (-1, 1):
    R.box("key", (s * 3.5 - 1, 26.6, -34), (s * 3.5 + 1, 28.6, -30), "gold")
R.box("key", (1.2, 26.6, -27), (4.4, 28.6, -25.4), "gold")

# ---------------------------------------------------------------- four jointed iron legs
LEGS = ((19, -10), (-19, -10), (19, 10), (-19, 10))
for i, (x, z) in enumerate(LEGS):
    s = 1 if x > 0 else -1
    name, shin = "leg%d" % i, "shin%d" % i
    R.bone(name, (x, 14, z), "turn")
    R.cbox(name, (x + s * 4, 15.4, z), (11, 5, 5), "iron_dark", rot=("z", 22.5 * s), origin=(x, 14, z))
    R.cbox(name, (x + s * 1, 14, z), (6, 7, 7), "brass")
    R.bone(shin, (x + s * 8.5, 17, z), name)
    R.box(shin, (x + s * 8.5 - 2.2, 2, z - 2.2), (x + s * 8.5 + 2.2, 18, z + 2.2), "iron")
    R.box(shin, (x + s * 8.5 - 3, 15, z - 3), (x + s * 8.5 + 3, 19, z + 3), "brass")
    R.box(shin, (x + s * 8.5 - 3.4, 0, z - 4.6), (x + s * 8.5 + 3.4, 3, z + 3.4), "iron_dark")

hitbox_and_shadow(R, 44, 42, 30, 58)


# ---------------------------------------------------------------- animations
def pose(gape=0, out=1.0, sweep_z=0.0, drop=0, tilt=0, roll=0, spread=0, squash=1.0, lunge=0):
    """gape is how far the lid stands open; out stretches the tongue (1 lies in the mouth)."""
    p = {"lid": (-gape, 0, 0), "box@p": (0, -drop, -lunge), "box": (tilt, 0, roll),
         "box@s": (2 - squash, squash, 2 - squash), "tongue@s": (1.0, 1.0, out),
         "key@p": (0, sweep_z, -29 * (out - 1)), "lock": (gape * 0.4, 0, 0)}
    for i, (x, z) in enumerate(LEGS):
        s = 1 if x > 0 else -1
        p["leg%d" % i] = (0, 0, s * spread)
        p["shin%d" % i] = (0, 0, -s * spread * 0.6)
        p["leg%d@p" % i] = (0, -drop, -lunge * 0.6)
    return p


idle = R.anim("idle", 3.0, loop="loop", override=False)
wave(idle, "lid", (6, 0, 0), rate=1, base=(-7, 0, 0))
bob(idle, "box", 0.9)
wave(idle, "tongue", (0, 6, 0), rate=2)
wave(idle, "key", (0, 0, 14), rate=2)
wave(idle, "lock", (10, 0, 6), rate=1)

walk = R.anim("walk", 0.8, loop="loop", override=False)
for i, phase in enumerate((0.0, 0.5, 0.5, 0.0)):
    wave(walk, "leg%d" % i, (0, 26, 0), rate=1, phase=phase)
    wave(walk, "shin%d" % i, (20, 0, 0), rate=1, phase=phase + 0.25)
    wave(walk, "leg%d" % i, (0, 2.6, 0), rate=1, phase=phase + 0.25, channel="position")
bob(walk, "box", 1.6, rate=2)
wave(walk, "lid", (10, 0, 0), rate=2, base=(-10, 0, 0))
wave(walk, "lock", (22, 0, 0), rate=2)


def shut_box(y):
    """Sat flat on the floor, legs folded away inside: just a chest."""
    p = {"box@p": (0, y, 0), "tongue@s": 0.0, "key@s": 0.0}
    for i, (x, z) in enumerate(LEGS):
        p["leg%d@s" % i] = 0.0
        p["leg%d@p" % i] = (0, y, 0)
    return p


spawn = R.anim("spawn", 2.4)
seq(spawn, [(0.0, shut_box(-10)), (0.6, shut_box(-10)), (0.7, merge(shut_box(-10), {"lid": (-9, 0, 0)})),
            (0.8, shut_box(-10)), (1.05, merge(shut_box(-9), {"lid": (-14, 0, 0), "box": (0, 0, 6)})),
            (1.2, merge(shut_box(-10), {"box": (0, 0, -6)})), (1.5, pose(gape=70, drop=-7, spread=20, out=2.0)),
            (1.8, pose(gape=50, drop=4, out=1.6, squash=0.85)), (2.1, pose(gape=20)), (2.4, {})])

chomp = R.anim("chomp", 2.6)
gaping = pose(gape=82, tilt=-12, drop=2, lunge=-7, out=1.5, spread=8)
seq(chomp, [(0.0, {}), (0.8, gaping), (1.05, merge(gaping, pose(gape=92, tilt=-16, drop=3, lunge=-9, out=1.7))),
            (1.2, pose(gape=-6, tilt=10, drop=4, lunge=30, out=0.4, spread=20)),
            (1.35, pose(gape=16, tilt=10, drop=4, lunge=30, out=0.4)),
            (1.5, pose(gape=-4, tilt=8, drop=4, lunge=28, out=0.4)),
            (2.0, pose(gape=30, lunge=10)), (2.6, {})])

# three bounds; the script carries it through the air
hop = R.anim("hop", 3.6)
crouch = pose(gape=6, drop=7, spread=26, squash=0.86)
air = pose(gape=58, tilt=-10, spread=-16, squash=1.1, out=1.8)
landed = pose(gape=-4, drop=8, spread=32, squash=0.8)
frames = [(0.0, {}), (0.7, crouch)]
for k in range(3):
    t = 1.3 + 0.6 * k
    frames += [(t - 0.4, crouch), (t - 0.2, air), (t, landed), (t + 0.1, pose(gape=26, drop=3, spread=12))]
frames += [(3.1, pose(gape=40)), (3.6, {})]
seq(hop, frames, interp="linear")

coins = R.anim("coins", 3.4)
full = pose(gape=4, drop=4, squash=1.12, tilt=8)
spit = pose(gape=76, tilt=-18, squash=0.9, lunge=-5, out=1.4, spread=10)
frames = [(0.0, {}), (0.4, full), (0.55, merge(full, {"box": (8, 0, 6)})), (0.65, merge(full, {"box": (8, 0, -6)})),
          (0.75, spit), (1.3, spit), (1.7, full), (1.85, merge(full, {"box": (8, 0, 6)})), (1.95, spit), (2.6, spit),
          (3.4, {})]
seq(coins, frames)

tongue = R.anim("tongue", 3.2)


def lash(yaw, out, low):
    """The tongue shot out; low drags the key along the floor, yaw turns the whole box."""
    p = pose(gape=56, out=out, sweep_z=-22 if low else -8, drop=5 if low else 0, tilt=8 if low else 2, spread=14)
    p["turn"] = (0, yaw, 0)
    p["tongue"] = (-12.5 if low else -4, 0, 0)
    p["tongue@p"] = (0, -4 if low else 0, 0)
    return p


swing = math.degrees(1.2)
frames = [(0.0, {}), (0.8, pose(gape=64, tilt=-14, lunge=-6, out=0.6)), (1.2, lash(0, 3.6, False)),
          (1.4, lash(0, 3.6, False)), (1.6, lash(swing * 0.5, 1.6, True)), (1.95, lash(swing, 3.6, True))]
for k in range(1, 7):
    frames.append((2.0 + 0.1 * k, lash(swing - swing * 2 * k / 6.0, 3.7, True)))
frames += [(2.8, lash(-swing * 0.8, 1.4, False)), (3.2, {})]
seq(tongue, frames, interp="linear")

channel = R.anim("channel", 0.8, loop="loop")
frames = []
for k in range(9):
    j = 1 if k % 2 else -1
    frames.append((k * 0.1, merge(pose(gape=34 + 30 * j, out=1.5 + 0.3 * j, spread=8 + 4 * j, squash=1.0 + 0.04 * j),
                                  {"box": (0, 0, 4 * j)})))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [(0.0, pose(gape=30)), (0.7, pose(gape=0, drop=8, spread=34, squash=1.16)),
            (1.0, pose(gape=104, drop=-6, spread=-14, squash=0.86, out=2.8, sweep_z=8)), (1.5, pose(gape=20))])

stunned = R.anim("stunned", 1.6, loop="loop")


def tipped(a):
    p = pose(gape=64 + 10 * a, out=2.6, sweep_z=-22, drop=8, roll=9 * a, spread=44 - 8 * a)
    p["tongue"] = (-14, 14 * a, 0)
    p["key"] = (0, 14 * a, 0)
    return p


seq(stunned, [(0.0, tipped(1)), (0.4, tipped(0)), (0.8, tipped(-1)), (1.2, tipped(0)), (1.6, tipped(1))])

death = R.anim("death", 2.2, loop="hold")
gone = pose(gape=112, out=3.0, sweep_z=-24, drop=9, spread=56)
gone["tongue"] = (-14, 24, 0)
gone["key"] = (0, 30, 0)
gone["lock@p"] = (6, -12, -6)
gone["lock"] = (-80, 30, 0)
half = pose(gape=40, drop=7, spread=40, roll=-10)
seq(death, [(0.0, {}), (0.35, pose(gape=96, drop=-8, spread=-18, out=2.6, sweep_z=6)), (0.8, half),
            (1.1, pose(gape=70, drop=2, spread=20, roll=10, out=2.0)), (1.6, gone),
            (2.2, merge(gone, {"lid@p": (0, -2, 6), "lid": (-132, 0, 8)}))])

SHOTS = {"spawn": [0, 1.05, 1.5, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.2, 0.4], "chomp": [0.8, 1.2, 1.35],
         "hop": [0.9, 1.1, 1.3], "coins": [0.55, 0.9, 2.2], "tongue": [1.3, 2.1, 2.5],
         "channel": [0, 0.1], "blast": [0.7, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.35, 1.6, 2.2]}
KEYS = [("chomp", 1.05), ("chomp", 1.2), ("hop", 1.1), ("hop", 1.3), ("coins", 0.9), ("tongue", 1.3),
        ("channel", 0.1), ("stunned", 0.0), ("spawn", 0.0), ("spawn", 1.5), ("death", 0.8), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (5, 4, 1.5), SHOTS, KEYS, (0, 22, -6), 46)
