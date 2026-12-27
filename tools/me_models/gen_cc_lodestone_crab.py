#!/usr/bin/env python3
"""The Lodestone Crab: a broad black crab grown over a lodestone, its shell stuck all over with the iron it
has dragged out of the gaol, one claw a horseshoe magnet (cc_lodestone_crab). Front is -Z. About 2.6 blocks
tall and 5 across. Times match LodestoneCrab.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig, octa,  # noqa: E402
                                 seq, side_box, wave, SIDES)

R = new_rig("cc_lodestone_crab")

# ---------------------------------------------------------------- the shell: a domed back in three steps
R.bone("body", (0, 14, 0), "turn")
R.box("body", (-22, 10, -13), (22, 20, 13), "lode")
R.box("body", (-19, 20, -11), (19, 26, 11), "lode_dark")
R.box("body", (-13, 26, -8), (13, 30, 8), "lode")
R.box("body", (-18, 6, -10), (18, 10, 10), "shell_dark")
R.box("body", (-23, 13, -14), (23, 15.5, -12), "iron_band")                  # an old strap round the rim
R.box("body", (-23, 13, 12), (23, 15.5, 14), "iron_band")
for s, side in SIDES:
    side_box(R, "body", s, 21, 27, 14, 19, -8, -2, "lode_dark")              # rim spikes
    side_box(R, "body", s, 21, 25, 14, 18, 3, 8, "lode_dark")
    side_box(R, "body", s, 26.5, 29, 15.5, 17.5, -6, -4, "magnet")
    side_box(R, "body", s, 6, 8, 12, 15, -15, -13, "magnet")                 # glowing seams
    side_box(R, "body", s, 12, 13.6, 17, 19, -14, -13, "magnet")
# iron it has pulled to itself: an anvil, chain loops, bars, a manacle, a key
R.box("body", (-9, 30, -5), (1, 33, 3), "iron_dark")
R.box("body", (-7, 33, -3), (-1, 36, 1), "iron_dark")
R.box("body", (-10, 36, -5), (4, 40, 3), "iron", rot=("y", 22.5))
for x, y, z, ax, fl in ((8, 30, -4, "x", "y"), (12, 28, 3, "z", "x"), (-16, 26, 5, "x", "y"), (15, 24, -7, "x", "z"),
                        (-6, 30, 6, "x", "y")):
    link(R, "body", (x, y + 1, z), ax, fl, "rust", 9, 6.4, 2)
for x, z, rot in ((6, 5, ("z", -22.5)), (10, -2, ("x", 22.5)), (-18, -4, ("z", 22.5))):
    R.box("body", (x, 24, z), (x + 2, 41, z + 2), "bar", rot=rot, origin=(x + 1, 26, z + 1))
R.box("body", (14, 25, 4), (20, 27, 10), "rust", rot=("y", 45))
R.cbox("body", (3, 38, 6), (2, 14, 2), "brass", rot=("x", -22.5))
R.cbox("body", (3, 45, 3), (8, 6, 2), "brass", rot=("x", -22.5))
R.cbox("body", (3, 45, 2), (3, 2, 2), "black", rot=("x", -22.5))
# face: mandibles and two eye stalks
R.box("body", (-7, 7, -16), (7, 11, -12), "shell")
for s, side in SIDES:
    side_box(R, "body", s, 1, 4, 4, 9, -16.5, -14, "tooth")
    stalk = "stalk_" + side
    R.bone(stalk, (8 * s, 20, -11), "body")
    side_box(R, stalk, s, 6.8, 9.4, 19, 30, -13.4, -10.8, "shell")
    side_box(R, stalk, s, 5.6, 10.6, 29, 34, -15, -10, "lode_dark")
    side_box(R, stalk, s, 6.6, 9.6, 30, 33, -15.8, -15, "magnet")

# ---------------------------------------------------------------- six legs
for i, (z, fan) in enumerate(((-4, 20), (3, -6), (10, -32))):
    for s, side in SIDES:
        leg, shin = "leg%d%s" % (i, side), "shin%d%s" % (i, side)
        R.bone(leg, (19 * s, 11, z), "turn", rotation=(0, -fan * s, 22.5 * s))
        side_box(R, leg, s, 18, 32, 9, 13.6, z - 2.2, z + 2.2, "shell")
        side_box(R, leg, s, 28, 34, 10.4, 16, z - 2.8, z + 2.8, "lode_dark")
        R.bone(shin, (31 * s, 13, z), leg, rotation=(0, 0, -22.5 * s))
        side_box(R, shin, s, 30, 35, 3, 13, z - 2, z + 2, "shell")
        side_box(R, shin, s, 32.4, 36, -6, 5, z - 1.6, z + 1.6, "shell_dark")
        side_box(R, shin, s, 33.4, 35.6, -9.6, -5.6, z - 1, z + 1, "iron")

# ---------------------------------------------------------------- right claw: the horseshoe magnet
R.bone("arm_r", (19, 16, -10), "body")
R.box("arm_r", (17, 13, -20), (26, 20, -9), "shell")
R.box("arm_r", (21, 14, -27), (29, 21, -18), "shell_dark")
R.bone("magnet", (25, 18, -26), "arm_r")
R.box("magnet", (16, 13, -32), (34, 23, -26), "red_iron")                      # the bend
R.box("magnet", (18, 13.5, -26.5), (32, 22.5, -25), "iron_band")
for x0, x1 in ((16, 22), (28, 34)):
    R.box("magnet", (x0, 13, -46), (x1, 23, -32), "red_iron")
    R.box("magnet", (x0 - 0.4, 12.6, -53), (x1 + 0.4, 23.4, -46), "white_iron")
    R.box("magnet", (x0 + 1.4, 14.4, -54.4), (x1 - 1.4, 21.6, -53), "magnet")
link(R, "magnet", (25, 24, -29), "z", "x", "iron_dark", 9, 5.6, 1.8)

# ---------------------------------------------------------------- left claw: a pincer
R.bone("arm_l", (-19, 16, -10), "body")
R.box("arm_l", (-26, 13, -20), (-17, 20, -9), "shell")
R.box("arm_l", (-28, 14, -27), (-21, 21, -18), "shell_dark")
R.bone("claw", (-24, 18, -26), "arm_l")
R.box("claw", (-33, 12, -36), (-19, 24, -25), "lode")
R.box("claw", (-34, 15, -33), (-33, 21, -28), "magnet")
for name, x0, x1, tooth in (("pincer_out", -34, -28, -28), ("pincer_in", -24, -18, -25)):
    R.bone(name, ((x0 + x1) / 2, 18, -35), "claw")
    R.box(name, (x0, 14, -46), (x1, 22, -35), "lode_dark")
    R.box(name, (x0 + 1, 15.4, -53), (x1 - 1, 20.6, -46), "iron")
    for z in (-50, -44, -39):
        R.box(name, (tooth, 16.6, z), (tooth + 2, 19.4, z + 2), "tooth")

hitbox_and_shadow(R, 48, 34, 22, 70)

# ---------------------------------------------------------------- animations
LEGS = [(i, side, s) for i in range(3) for s, side in SIDES]


def arms(r, l=None, lift=0, lift_l=None):
    """Positive swings a claw outward; positive lift raises it."""
    l = r if l is None else l
    lift_l = lift if lift_l is None else lift_l
    return {"arm_r": (lift, r, 0), "arm_l": (lift_l, -l, 0)}


def pincer(open_):
    return {"pincer_out": (0, -open_, 0), "pincer_in": (0, open_, 0)}


def legs(spread=0, bend=0):
    out = {}
    for i, side, s in LEGS:
        out["leg%d%s" % (i, side)] = (0, 0, s * spread)
        out["shin%d%s" % (i, side)] = (0, 0, s * bend)
    return out


def down(d):
    return {"body@p": (0, -d, 0)}


def stalks(x=0, z=0):
    return {"stalk_r": (x, 0, -z), "stalk_l": (x, 0, z)}


idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "body", 1.1)
wave(idle, "stalk_r", (7, 0, 6), rate=1)
wave(idle, "stalk_l", (7, 0, 6), rate=1, phase=0.45)
wave(idle, "arm_r", (5, 3, 0), rate=1, phase=0.2)
wave(idle, "arm_l", (5, 3, 0), rate=1, phase=0.7)
wave(idle, "pincer_out", (0, 10, 0), rate=2, base=(0, -10, 0))
wave(idle, "pincer_in", (0, 10, 0), rate=2, phase=0.5, base=(0, 10, 0))

walk = R.anim("walk", 0.6, loop="loop", override=False)
bob(walk, "body", 1.4, rate=2)
wave(walk, "body", (0, 0, 3), rate=1)
for i, side, s in LEGS:
    phase = 0.0 if (i + (0 if s > 0 else 1)) % 2 == 0 else 0.5
    wave(walk, "leg%d%s" % (i, side), (0, 14, 15), rate=1, phase=phase, base=(0, 0, 4 * s))
    wave(walk, "shin%d%s" % (i, side), (0, 0, 12), rate=1, phase=phase + 0.25)

spawn = R.anim("spawn", 2.4)
buried = merge(down(14), legs(-26, 0), arms(30, lift=-10), stalks(40))
seq(spawn, [
    (0.0, merge(buried, {"turn@p": (0, -26, 0)})),
    (0.8, merge(buried, {"turn@p": (0, -10, 0), "body": (0, 0, 6)})),
    (1.3, merge(legs(14, -10), arms(20, lift=40), pincer(34), stalks(-14), {"body@p": (0, 6, 0), "body": (10, 0, 0)})),
    (1.6, merge(down(3), arms(-30, lift=8), pincer(0))),
    (1.85, merge(arms(14, lift=20), pincer(30))),
    (2.0, merge(arms(-26, lift=8), pincer(0))),
    (2.4, {}),
])

drag = R.anim("drag", 3.2)
aim = merge(down(2), legs(8, -6), {"arm_r": (8, -30, 0), "magnet": (0, 0, 0), "arm_l": (-10, -30, 0),
                                   "body": (4, -6, 0)}, stalks(-6))
frames = [(0.0, {}), (0.5, merge(aim, {"arm_r": (34, -26, 0)}))]
for k in range(11):
    j = 1 if k % 2 else -1
    frames.append((0.55 + k * 0.095, merge(aim, {"magnet": (2 * j, 3 * j, 8 * j), "body@p": (j * 0.8, -2, 6 + j),
                                                 "stalk_r": (14 + 4 * j, 0, 0), "stalk_l": (14 - 4 * j, 0, 0)})))
frames += [(1.55, merge(down(-4), arms(20, lift=52), {"body": (16, 0, 0)}, pincer(30))),
           (1.68, merge(down(8), legs(-16, 8), arms(-28, lift=-16), {"body": (-12, 0, 0)}, pincer(0))),
           (2.3, merge(down(6), legs(-12, 6), arms(-24, lift=-12), {"body": (-8, 0, 0)})), (3.2, {})]
seq(drag, frames)

scuttle = R.anim("scuttle", 2.8)
ready = merge(down(5), legs(-16, 10), arms(-8, lift=-6), pincer(30), stalks(10))
frames = [(0.0, {}), (0.6, ready), (1.1, merge(ready, down(7)))]
for k in range(9):
    t = 1.2 + k * 0.1
    pose = merge(down(2), arms(30, lift=24), pincer(36 if k % 2 else 6), {"body": (0, 0, 9 if k % 2 else -9)})
    for i, side, s in LEGS:
        a = 26 if (i + k + (0 if s > 0 else 1)) % 2 == 0 else -12
        pose["leg%d%s" % (i, side)] = (0, 0, s * a)
        pose["shin%d%s" % (i, side)] = (0, 0, s * (-a * 0.5))
    frames.append((t, pose))
frames += [(2.25, merge(down(4), arms(10), {"body": (0, 0, 12)})), (2.8, {})]
seq(scuttle, frames)

clang = R.anim("clang", 3.1)
wide = merge(down(-3), arms(58, lift=30), pincer(36), {"body": (12, 0, 0)}, stalks(-16))
shut = merge(down(6), legs(-14, 6), arms(-34, lift=-4), pincer(0), {"body": (-10, 0, 0)}, stalks(14))
seq(clang, [(0.0, {}), (0.7, wide), (1.05, merge(wide, {"body": (16, 0, 0)})), (1.2, shut), (1.4, shut),
            (1.9, merge(wide, {"body": (8, 0, 0)})), (2.05, wide), (2.2, shut), (2.6, shut), (3.1, {})])

shed = R.anim("shed", 3.0)
frames = [(0.0, {}), (0.5, merge(down(6), legs(-18, 10), arms(20)))]
for k in range(7):
    j = 1 if k % 2 else -1
    frames.append((0.6 + k * 0.1, merge(down(5 - k), legs(-14 + k * 3, 8), arms(24 + 6 * j, lift=k * 4),
                                        {"body": (0, 8 * j, 7 * j)}, stalks(8 * j, 10 * j))))
frames += [(1.4, merge(down(-9), legs(24, -18), arms(50, lift=44), pincer(36), {"body": (6, 0, 0)}, stalks(-24, 16))),
           (1.75, merge(down(4), legs(-10, 4), arms(14))), (2.2, {}), (3.0, {})]
seq(shed, frames)

channel = R.anim("channel", 1.0, loop="loop")
frames = []
for k in range(11):
    j = 1 if k % 2 else -1
    frames.append((k * 0.1, merge(down(-2), arms(-6, lift=14, lift_l=50 + 6 * j), pincer(20 + 14 * j),
                                  {"arm_r": (58 + 4 * j, -20, 0), "magnet": (0, 0, 36 * k),
                                   "body": (12, 2 * j, 0), "body@p": (0, 2 + j, 0)}, stalks(-10 + 6 * j))))
seq(channel, frames, interp="linear")

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, merge(arms(0, lift=50), {"body": (12, 0, 0)})),
    (0.7, merge(down(9), legs(-24, 14), arms(-30, lift=-10), pincer(0), stalks(30))),
    (1.0, merge(down(-10), legs(30, -24), arms(64, lift=40), pincer(40), stalks(-30, 24), {"body@s": 1.1})),
    (1.5, {}),
])

stunned = R.anim("stunned", 1.6, loop="loop")
slump = merge(down(9), legs(-30, 6), arms(22, lift=-14), pincer(26), {"body": (-6, 0, 10), "magnet": (-10, 0, 20)},
              stalks(34, 18))
seq(stunned, [(0.0, slump), (0.4, merge(slump, {"body": (-4, 7, 6)}, stalks(30, -6))),
              (0.8, merge(slump, {"body": (-6, 0, -10)}, stalks(34, -18))),
              (1.2, merge(slump, {"body": (-4, -7, 6)}, stalks(30, 6))), (1.6, slump)])

death = R.anim("death", 2.2, loop="hold")
flip = {"turn": (0, 0, 180), "turn@p": (0, 33, 0)}
curled = {}
for i, side, s in LEGS:
    curled["leg%d%s" % (i, side)] = (0, 0, s * 50)
    curled["shin%d%s" % (i, side)] = (0, 0, s * 60)
kicking = {}
for i, side, s in LEGS:
    kicking["leg%d%s" % (i, side)] = (0, 0, s * (20 if i % 2 else 55))
    kicking["shin%d%s" % (i, side)] = (0, 0, s * (60 if i % 2 else 10))
seq(death, [
    (0.0, {}),
    (0.4, merge(down(-8), legs(26, -20), arms(60, lift=50), pincer(40), stalks(-30, 20))),
    (1.0, merge(flip, kicking, arms(40, lift=-20), pincer(30), {"turn": (0, 0, 120), "turn@p": (0, 44, 0)})),
    (1.4, merge(flip, curled, arms(20, lift=-30), pincer(20))),
    (1.7, merge(flip, kicking, arms(30, lift=-30), pincer(10), stalks(40, 30))),
    (2.2, merge(flip, curled, arms(12, lift=-36), stalks(46, 34))),
])

SHOTS = {"spawn": [0, 0.8, 1.3, 2.4], "idle": [0, 0.6, 1.2], "walk": [0, 0.15, 0.3], "drag": [0.5, 1.0, 1.55, 1.68],
         "scuttle": [0.6, 1.2, 1.3, 2.25], "clang": [0.7, 1.2, 1.9, 2.2], "shed": [0.5, 1.0, 1.4, 1.75],
         "channel": [0, 0.2, 0.4], "blast": [0.7, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.4, 1.0, 2.2]}
KEYS = [("walk", 0.15), ("drag", 1.0), ("drag", 1.68), ("scuttle", 1.3), ("clang", 0.7), ("clang", 1.2),
        ("shed", 1.4), ("channel", 0.2), ("blast", 1.0), ("stunned", 0.0), ("spawn", 0.8), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (7, 4, 1.5), SHOTS, KEYS, (0, 20, -8), 56)
