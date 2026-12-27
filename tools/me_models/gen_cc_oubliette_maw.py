#!/usr/bin/env python3
"""The Oubliette Maw: the pit they threw the forgotten into, grown a mouth - a collar of flagstones with
iron fangs, a barred stone lid that opens like a jaw, a burning gullet and two tongues of chain
(cc_oubliette_maw). Front is -Z. About 4 blocks across. Times match OublietteMaw.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig, octa,  # noqa: E402
                                 seq, side_box, wave, SIDES)

R = new_rig("cc_oubliette_maw")

# ---------------------------------------------------------------- the collar: flagstones round the hole
R.bone("pit", (0, 0, 0), "turn")
for k in range(12):
    a = k * 30
    name = "flag%d" % k
    R.bone(name, (0, 0, 0), "pit", rotation=(0, a, 0))
    h = (9, 11, 8, 10)[k % 4]
    R.box(name, (-7.4, 0, -34), (7.4, h, -23), "flag" if k % 2 else "flag_dark")
    R.box(name, (-6, h, -32.5), (6, h + 1.6, -26), "flag_dark" if k % 2 else "flag")
    R.box(name, (-7.8, 2, -30.5), (7.8, 4.4, -28), "iron_band")
    R.box(name, (-2, h - 1, -25), (2, h + 8, -22), "tooth", rot=("x", 22.5), origin=(0, h - 1, -23.5))
    R.box(name, (-1.2, h + 6, -23.6), (1.2, h + 10.5, -21.8), "iron", rot=("x", 22.5), origin=(0, h - 1, -23.5))
octa(R, "pit", (0, 1, 0), 24, 1, "black")
octa(R, "pit", (0, 3, 0), 17, 1, "gullet")
octa(R, "pit", (0, 4.6, 0), 9, 0.8, "gullet_glow")
for k in range(10):
    a = math.radians(k * 36 + 10)
    R.cbox("pit", (math.sin(a) * 18, 6, math.cos(a) * 18), (3, 5, 3), "tooth")

# ---------------------------------------------------------------- the lid: a domed grate, hinged behind
R.bone("lid", (0, 11, 27), "turn")
for x0, x1, z0, z1, y in ((-18, 18, -22, 22, 13), (-14, 14, -26, -22, 13), (-22, -18, -16, 18, 12.5),
                          (18, 22, -16, 18, 12.5), (-14, 14, 22, 27, 12)):
    R.box("lid", (x0, y, z0), (x1, y + 4, z1), "flag_dark")
R.box("lid", (-13, 17, -18), (13, 21, 16), "flag")
R.box("lid", (-8, 21, -12), (8, 24, 10), "flag_dark")
for x in (-12, -4, 4, 12):
    R.box("lid", (x - 1.4, 20.6, -23), (x + 1.4, 25.6 - abs(x) * 0.2, 19), "iron_dark")
for z in (-19, -6, 8):
    R.box("lid", (-20, 19.6, z), (20, 22.4, z + 2.6), "iron_band")
for s, side in SIDES:
    side_box(R, "lid", s, 4, 12, 17, 24, -26.6, -22, "iron_dark")              # brows
    side_box(R, "lid", s, 5.4, 10.6, 18.2, 21.6, -27.4, -26.4, "hot")          # eyes
    side_box(R, "lid", s, 7.2, 8.8, 18.6, 21.2, -28, -27.4, "black")
    side_box(R, "lid", s, 19, 23, 10, 18, 18, 28, "iron")                      # hinge knuckles
for x, drop in ((-15, 7), (-9, 10), (-3, 6), (3, 6), (9, 10), (15, 7)):
    R.box("lid", (x - 1.8, 13 - drop, -25.6), (x + 1.8, 13.4, -22.6), "tooth")
    R.box("lid", (x - 0.9, 13 - drop - 3, -25), (x + 0.9, 13 - drop, -23.4), "iron")
for s, side in SIDES:
    for z, drop in ((-14, 6), (-5, 8), (4, 5)):
        side_box(R, "lid", s, 19, 21.6, 12.6 - drop, 13, z - 1.6, z + 1.6, "tooth")

# ---------------------------------------------------------------- two tongues of chain, curled in the throat
for s, side in SIDES:
    previous = "turn"
    for i in range(6):
        name = "tongue_%s%d" % (side, i)
        R.bone(name, (7 * s, 4 + i * 6.4, 0), previous)
        link(R, name, (7 * s, 7.2 + i * 6.4, 0), "y", "x" if i % 2 else "z", "iron" if i % 2 else "rust", 9, 6, 2)
        previous = name
    R.bone("hook_" + side, (7 * s, 42.4, 0), previous)
    side_box(R, "hook_" + side, s, 5.6, 8.4, 41, 50, -1.4, 1.4, "iron_dark")
    side_box(R, "hook_" + side, s, 5.8, 8.2, 47.6, 50, -8, -1, "iron_dark")
    side_box(R, "hook_" + side, s, 6, 8, 42.6, 48, -9.6, -7.6, "tooth")

hitbox_and_shadow(R, 52, 30, 18, 80)

# ---------------------------------------------------------------- animations


def lid(open_, z=0, roll=0):
    """open_ degrees: how far the mouth gapes."""
    return {"lid": (-open_, 0, roll)}


def tongue(side, *bends, yaw=0):
    """Degrees each link leans forward; yaw turns the whole tongue."""
    out = {}
    for i, b in enumerate(bends):
        out["tongue_%s%d" % (side, i)] = (b, yaw if i == 0 else 0, 0)
    return out


def tongues(*bends, yaw_r=0, yaw_l=0):
    return merge(tongue("r", *bends, yaw=yaw_r), tongue("l", *bends, yaw=yaw_l))


def gone(side):
    return {"tongue_%s0@s" % side: 0.0}


CURL = (20, 24, 30, 34, 36, 30)
TUCKED = (40, 46, 46, 46, 44, 30)

idle = R.anim("idle", 3.0, loop="loop", override=False)
wave(idle, "lid", (-7, 0, 0), rate=1, base=(-20, 0, 0))
for s, side in SIDES:
    for i in range(6):
        wave(idle, "tongue_%s%d" % (side, i), (7, 0, 9), rate=1, phase=i * 0.12 + (0 if s > 0 else 0.5),
             base=(CURL[i] * 0.6, 0, 3 * s))

walk = R.anim("walk", 1.0, loop="loop", override=False)
wave(walk, "lid", (-5, 0, 0), rate=2, base=(-16, 0, 0))
for s, side in SIDES:
    for i in range(6):
        wave(walk, "tongue_%s%d" % (side, i), (6, 0, 8), rate=1, phase=i * 0.12, base=(CURL[i] * 0.6, 0, 3 * s))

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, merge({"turn@p": (0, -34, 0), "turn@s": 0.5}, lid(0), tongues(*TUCKED))),
    (0.8, merge({"turn@p": (0, -10, 0), "turn@s": 1.06, "turn": (0, 0, 6)}, lid(0), tongues(*TUCKED))),
    (1.2, merge({"turn@p": (0, 6, 0), "turn": (0, 0, -4)}, lid(8), tongues(*TUCKED))),
    (1.5, merge(lid(84), tongues(-10, -10, 0, 10, 20, 30, yaw_r=30, yaw_l=-30))),
    (1.9, merge(lid(50), tongues(16, 20, 26, 30, 36, 30, yaw_r=-20, yaw_l=20))),
    (2.1, merge(lid(0), tongues(*TUCKED))),
    (2.4, merge(lid(20), tongues(12, 14, 18, 20, 22, 18))),
])

lash = R.anim("lash", 2.6)
cocked = merge(lid(62), tongues(-24, -10, -4, 6, 20, 30, yaw_r=-18, yaw_l=18), {"turn@p": (0, 0, 5)})
out_two = merge(lid(44), tongues(68, 14, 6, 2, -4, -10, yaw_r=-20, yaw_l=20), {"turn@p": (0, 0, -5)})
out_mid = merge(lid(44), tongues(72, 14, 4, 0, -6, -10, yaw_r=8, yaw_l=-8), {"turn@p": (0, 0, -5)})
seq(lash, [(0.0, lid(20)), (0.7, cocked), (1.05, merge(cocked, lid(70))), (1.2, out_two), (1.35, merge(out_two, gone("r"), gone("l"))),
           (1.6, merge(cocked, gone("r"), gone("l"))), (1.75, cocked), (1.9, out_mid), (2.05, merge(out_mid, gone("r"), gone("l"))),
           (2.3, merge(lid(30), tongues(*CURL))), (2.6, lid(20))])

swallow = R.anim("swallow", 3.4)
frames = [(0.0, lid(20)), (0.55, merge(lid(92), tongues(*TUCKED), {"turn@s": 1.04}))]
for k in range(12):
    j = 1 if k % 2 else -1
    frames.append((0.65 + k * 0.095, merge(lid(96 + 6 * j), tongues(*TUCKED),
                                           {"turn@s": 1.06 + 0.03 * j, "turn": (0, 0, 2 * j)})))
frames += [(1.8, merge(lid(-4), tongues(*TUCKED), {"turn@s": (1.12, 0.8, 1.12)})),
           (1.95, merge(lid(4), tongues(*TUCKED))), (2.3, merge(lid(0), tongues(*TUCKED), {"turn@s": 0.97})),
           (2.9, merge(lid(30), tongues(*CURL))), (3.4, lid(20))]
seq(swallow, frames)

belch = R.anim("belch", 3.0)
full = merge(lid(0), tongues(*TUCKED), {"turn@s": (1.14, 1.2, 1.14)})
seq(belch, [(0.0, lid(20)), (0.6, full), (0.9, merge(full, {"turn": (0, 0, 5)})), (1.15, merge(full, {"turn": (0, 0, -5)})),
            (1.4, merge(lid(100), tongues(-20, -20, -10, 0, 10, 20, yaw_r=30, yaw_l=-30), {"turn@s": (0.94, 1.1, 0.94)})),
            (1.7, merge(lid(70), tongues(*CURL))),
            (1.9, merge(lid(-6), tongues(*TUCKED), {"turn@s": (1.16, 0.82, 1.16), "turn@p": (0, 0, 0)})),
            (2.2, merge(lid(12), tongues(*TUCKED))), (3.0, lid(20))])

sweep = R.anim("sweep", 3.2)
ready = merge(lid(56), tongue("r", 20, 10, 8, 6, 6, 4, yaw=90), tongue("l", *TUCKED), {"turn": (0, 14, 0)})
low = merge(lid(40), tongue("l", *TUCKED), gone("r"))
high = merge(lid(66), tongue("r", *TUCKED), gone("l"))
seq(sweep, [(0.0, lid(20)), (0.7, ready), (1.1, merge(ready, {"turn": (0, 20, 0)})),
            (1.2, merge(low, {"turn": (0, 18, 0)})), (1.6, merge(low, {"turn": (0, 0, 0)})),
            (2.0, merge(low, {"turn": (0, -18, 0)})),
            (2.1, merge(high, {"turn": (0, -20, 0)})), (2.2, merge(high, {"turn": (0, -18, 0)})),
            (2.6, merge(high, {"turn": (0, 0, 0)})), (3.0, merge(high, {"turn": (0, 18, 0)})),
            (3.2, lid(20))])

channel = R.anim("channel", 0.8, loop="loop")
frames = []
for k in range(9):
    j = 1 if k % 2 else -1
    frames.append((k * 0.1, merge(lid(34 + 30 * j), tongues(4 + 6 * j, 6, 8, 12, 16, 18, yaw_r=24 * j, yaw_l=24 * j),
                                  {"turn@p": (0, 1.2 + j, 0)})))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [(0.0, merge(lid(40), tongues(*CURL))), (0.7, merge(lid(-6), tongues(*TUCKED), {"turn@s": (1.22, 0.76, 1.22)})),
            (1.0, merge(lid(112), tongues(-30, -20, -10, -6, 0, 6, yaw_r=40, yaw_l=-40),
                        {"turn@s": (1.05, 1.3, 1.05), "turn@p": (0, 4, 0)})),
            (1.5, lid(20))])

stunned = R.anim("stunned", 1.8, loop="loop")
limp = merge(lid(66, roll=8), tongue("r", 58, 34, 14, 6, 4, 0, yaw=-34), tongue("l", 66, 36, 16, 6, 4, 0, yaw=44),
             {"turn": (4, 0, -5)})
seq(stunned, [(0.0, limp), (0.45, merge(limp, lid(56, roll=10), {"turn": (0, 6, -5)})), (0.9, merge(limp, {"turn": (-4, 0, -3)})),
              (1.35, merge(limp, lid(58, roll=6), {"turn": (0, -6, -5)})), (1.8, limp)])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, lid(30)),
    (0.4, merge(lid(105), tongues(-40, -20, -10, 0, 10, 20, yaw_r=50, yaw_l=-50), {"turn@p": (0, 6, 0)})),
    (0.8, merge(lid(10), tongues(30, 40, 40, 40, 40, 30), {"turn": (0, 0, 8), "turn@s": (1.1, 0.9, 1.1)})),
    (1.2, merge(lid(80, roll=-12), tongues(60, 34, 16, 6, 0, 0, yaw_r=-40, yaw_l=40), {"turn": (0, 0, -8)})),
    (1.6, merge(lid(2), tongues(*TUCKED), {"turn@p": (0, -6, 0), "turn@s": (1.04, 0.7, 1.04)})),
    (2.2, merge(lid(-8, roll=14), tongues(*TUCKED), {"turn@p": (0, -14, 0), "turn@s": (0.9, 0.5, 0.9), "turn": (0, 0, 10)})),
])

SHOTS = {"spawn": [0, 0.8, 1.5, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.5], "lash": [0.7, 1.2, 1.9],
         "swallow": [0.55, 1.2, 1.8], "belch": [0.6, 1.4, 1.9], "sweep": [0.7, 1.2, 2.1], "channel": [0, 0.1],
         "blast": [0.7, 1.0], "stunned": [0, 0.45], "death": [0.4, 1.2, 2.2]}
KEYS = [("lash", 0.7), ("lash", 1.2), ("swallow", 1.2), ("swallow", 1.8), ("belch", 0.9), ("belch", 1.4),
        ("sweep", 0.7), ("channel", 0.1), ("blast", 1.0), ("stunned", 0.0), ("spawn", 1.5), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (6, 4.5, 1.5), SHOTS, KEYS, (0, 20, -4), 52)
