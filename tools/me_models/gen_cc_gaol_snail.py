#!/usr/bin/env python3
"""The Gaol Snail: a snail that has crept off with a whole gaol tower on its back, lit cells and all
(cc_gaol_snail). Front is -Z. About 4.5 blocks tall and 4.5 long. Times match GaolSnail.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig, octa,  # noqa: E402
                                 run, seq, side_box, wave, SIDES)

R = new_rig("cc_gaol_snail")

# ---------------------------------------------------------------- the foot, in three lengths
R.bone("foot", (0, 4, 0), "turn")
R.box("foot", (-14, 0, -20), (14, 7, 18), "slime_dark")
R.box("foot", (-12, 6, -19), (12, 12, 16), "slime")
R.bone("tail", (0, 4, 18), "foot")
R.box("tail", (-11, 0, 18), (11, 7, 32), "slime_dark")
R.box("tail", (-8, 6, 17), (8, 10, 28), "slime")
R.box("tail", (-6, 0, 32), (6, 4, 42), "slime_dark")
for x, z in ((-13, -12), (13, -4), (-13, 8), (12, 16), (-9, 26)):
    R.cbox("foot" if z < 18 else "tail", (x, 7, z), (4, 3, 5), "slime")

# ---------------------------------------------------------------- neck and head, reared up in front
R.bone("neck", (0, 8, -18), "foot")
R.box("neck", (-9, 4, -30), (9, 24, -17), "slime")
R.box("neck", (-7, 6, -32), (7, 20, -30), "slime_dark")
R.bone("head", (0, 24, -24), "neck")
R.box("head", (-10, 20, -34), (10, 34, -18), "slime")
R.box("head", (-8, 33, -32), (8, 36, -20), "slime_dark")
R.box("head", (-6, 22, -35), (6, 26, -34), "black")
for x in (-4.6, -1.4, 1.8):
    R.box("head", (x, 25, -35.4), (x + 2.6, 27, -34.2), "tooth")
for s, side in SIDES:
    name, knob = "stalk_%s" % side, "eye_%s" % side
    R.bone(name, (s * 6, 34, -28), "head")
    R.box(name, (s * 6 - 2.2, 33, -30.2), (s * 6 + 2.2, 48, -25.8), "slime_dark")
    R.bone(knob, (s * 6, 48, -28), name)
    R.cbox(knob, (s * 6, 51.6, -28), (8, 8, 8), "slime")
    R.box(knob, (s * 6 - 2.8, 49, -33), (s * 6 + 2.8, 54.6, -32), "lamp")
    R.box(knob, (s * 6 - 1, 50, -33.5), (s * 6 + 1, 53.4, -33), "black")
    R.box("head", (s * 9 - 1, 21, -37), (s * 9 + 1, 24, -33), "slime_dark")

# ---------------------------------------------------------------- the gaol tower it wears
R.bone("shell", (0, 12, 6), "turn")
octa(R, "shell", (0, 16, 6), 19, 5, "stone_dark")
octa(R, "shell", (0, 27, 7), 17, 6, "stone")
octa(R, "shell", (0, 39, 8), 15, 6, "stone_dark")
octa(R, "shell", (0, 50, 8), 13, 5, "stone")
octa(R, "shell", (0, 56.4, 8), 16, 1.6, "iron_band")
for k in range(8):
    a = math.radians(k * 45)
    R.cbox("shell", (math.sin(a) * 14.6, 60.6, 8 + math.cos(a) * 14.6), (6, 6.6, 6), "stone",
           rot=("y", 45) if k % 2 else None)
# lit cells with their bars, round the middle storeys
for y, radius, z0, turns in ((27, 17, 7, (90, 180, 270)), (39, 15, 8, (0, 90, 180, 270))):
    for turn_ in turns:
        a = math.radians(turn_)
        cx, cz = math.sin(a) * (radius + 0.4), z0 - math.cos(a) * (radius + 0.4)
        along = turn_ in (90, 270)
        half = (0.8, 4.6, 3.6) if along else (3.6, 4.6, 0.8)
        R.box("shell", (cx - half[0], y - half[1], cz - half[2]), (cx + half[0], y + half[1], cz + half[2]), "lamp")
        for d in (-1.8, 0, 1.8):
            bx, bz = (cx + math.sin(a) * 0.8, cz + d) if along else (cx + d, cz - math.cos(a) * 0.8)
            R.box("shell", (bx - 0.4, y - 5, bz - 0.4), (bx + 0.4, y + 5, bz + 0.4), "iron_dark")
R.box("shell", (-5, 11, -15), (5, 24, -12), "wood_dark")
R.box("shell", (-6, 23, -15.6), (6, 25, -12), "iron_rivet")
R.bone("banner", (0, 57, 8), "shell")
R.box("banner", (-0.8, 57, 7.2), (0.8, 76, 8.8), "iron_dark")
R.box("banner", (0.8, 67, 7.6), (13, 75, 8.4), "rag_red")
R.box("banner", (13, 68.6, 7.7), (17, 73.4, 8.3), "rag_red")
for s, side in SIDES:
    name = "chain_%s" % side
    R.bone(name, (s * 17, 54, 8), "shell")
    run(R, name, (s * 18, 52, 8), "-y", 6, ("iron", "rust"), 7, 4.6, 1.5, step=4.8)

hitbox_and_shadow(R, 48, 62, 30, 70)


# ---------------------------------------------------------------- animations
def held(rear=0, nod=0, look=0, stalk=0, splay=0, long=1.0, tip=0, sway=0, lift=0, in_=1.0, squash=1.0,
         drag=0, chains=0):
    """rear lifts the neck back, long stretches the eye stalks, tip rocks the tower forward, in_ draws the
    head into the shell."""
    p = {"neck": (-rear, look * 0.5, 0), "head": (nod, look * 0.5, 0), "neck@s": in_,
         "stalk_l": (stalk, 0, -splay), "stalk_r": (stalk, 0, splay), "stalk_l@s": (1.0, long, 1.0),
         "stalk_r@s": (1.0, long, 1.0), "shell": (tip, 0, sway), "shell@p": (0, lift, 0), "turn@s": (2 - squash, squash,
         2 - squash), "tail@p": (0, 0, drag), "banner": (0, look * 0.4, sway * 2),
         "chain_l": (chains, 0, -abs(chains) * 0.4), "chain_r": (chains, 0, abs(chains) * 0.4)}
    return p


idle = R.anim("idle", 3.2, loop="loop", override=False)
wave(idle, "neck", (5, 10, 0), rate=1)
wave(idle, "head", (6, 14, 0), rate=1, phase=0.3)
wave(idle, "stalk_l", (10, 0, 12), rate=1, phase=0.1, base=(0, 0, -10))
wave(idle, "stalk_r", (10, 0, 12), rate=1, phase=0.6, base=(0, 0, 10))
wave(idle, "shell", (2, 0, 2.4), rate=1)
wave(idle, "banner", (0, 14, 6), rate=2)
wave(idle, "chain_l", (6, 0, 4), rate=1)
wave(idle, "chain_r", (6, 0, 4), rate=1, phase=0.5)

walk = R.anim("walk", 1.6, loop="loop", override=False)
wave(walk, "tail", (0, 0, 5), rate=1, channel="position")
wave(walk, "foot", (0, 0, 3), rate=1, phase=0.25, channel="position")
wave(walk, "neck", (9, 0, 0), rate=1, phase=0.4)
wave(walk, "shell", (5, 0, 3.4), rate=1, phase=0.6)
wave(walk, "stalk_l", (16, 0, 6), rate=1, base=(0, 0, -10))
wave(walk, "stalk_r", (16, 0, 6), rate=1, phase=0.5, base=(0, 0, 10))
wave(walk, "chain_l", (20, 0, 0), rate=1, phase=0.3)
wave(walk, "chain_r", (20, 0, 0), rate=1, phase=0.8)
wave(walk, "banner", (0, 16, 6), rate=2)

spawn = R.anim("spawn", 2.4)
hidden = held(in_=0.0, long=0.0)
hidden.update({"foot@s": 0.05, "shell@p": (0, -10, 0)})
dropped = merge(hidden, {"shell@p": (0, 46, 0), "shell": (0, 0, 8)})
seq(spawn, [(0.0, dropped), (0.45, merge(hidden, {"turn@s": (1.14, 0.8, 1.14)})), (0.65, merge(hidden, {"shell": (0, 0, -6)})),
            (0.85, merge(hidden, {"shell": (0, 0, 4)})), (1.3, merge(held(in_=0.6, long=0.0), {"foot@s": 1.0})),
            (1.7, held(rear=18, nod=-14, long=0.5, chains=20)), (2.0, held(rear=8, long=1.25, splay=20)),
            (2.4, {})])

slime = R.anim("slime", 3.0)
reared = held(rear=40, nod=-26, long=0.8, stalk=-24, tip=-8, squash=1.06, drag=4)
heaved = held(rear=-28, nod=8, long=1.3, stalk=4, tip=12, squash=0.92, drag=-4, chains=24)
seq(slime, [(0.0, {}), (0.8, reared), (1.05, merge(reared, {"neck": (-48, 0, 0)})), (1.2, heaved), (1.5, heaved),
            (1.95, reared), (2.2, heaved), (2.5, heaved), (3.0, {})])

# the whole tower is tipped forward and shakes its stones loose, then to either side
topple = R.anim("topple", 3.2)
back = held(rear=18, tip=-20, long=0.6, stalk=-20, chains=-26)
over = held(rear=-20, nod=30, tip=38, long=0.5, stalk=40, lift=4, squash=0.94, chains=54)
seq(topple, [(0.0, {}), (0.9, back), (1.2, merge(back, {"shell": (-26, 0, 0)})), (1.4, over), (1.6, over),
             (1.9, held(sway=-24, look=-30, lift=3, chains=10)), (2.15, held(sway=26, look=30, lift=3)),
             (2.3, held(sway=-28, look=-30, lift=2, squash=0.95)), (2.55, held(sway=24, look=30)), (3.2, {})])

# the stalks draw out and its eyes sweep the yard
glare = R.anim("glare", 3.4)
wide = held(rear=14, long=1.7, splay=26, stalk=34)
frames = [(0.0, {}), (0.7, held(rear=24, nod=-18, long=0.6, stalk=-20)), (1.1, merge(wide, {"neck": (-20, -40, 0)}))]
for k in range(1, 15):
    t = 1.3 + 0.1 * (k - 1)
    frames.append((t, held(rear=12, long=1.75, splay=30 - 3.6 * k, stalk=40, look=0)))
frames += [(2.9, held(long=1.3, splay=-12, stalk=20)), (3.4, {})]
seq(glare, frames, interp="linear")

ring = R.anim("ring", 3.8)
up_ = held(rear=26, lift=10, long=1.3, splay=20, squash=1.12, chains=-30)
down = held(rear=-12, nod=18, long=0.6, stalk=36, squash=0.82, chains=40)
frames = [(0.0, {}), (0.7, up_)]
for t in (1.2, 2.2, 3.2):
    frames += [(t - 0.15, up_), (t, down), (t + 0.2, down)]
    if t < 3:
        frames.append((t + 0.6, held(rear=14, lift=4, squash=1.04)))
frames.append((3.8, {}))
seq(ring, frames, interp="linear")

channel = R.anim("channel", 1.6, loop="loop")
frames = []
for k in range(17):
    a = math.tau * k / 16
    frames.append((0.1 * k, held(rear=16 * math.sin(a * 2), look=30 * math.sin(a), long=1.2 + 0.3 * math.sin(a * 2),
                                 stalk=16 * math.cos(a * 2), splay=18 + 14 * math.sin(a), sway=5 * math.sin(a),
                                 squash=1.0 + 0.05 * math.sin(a * 4))))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [(0.0, held(rear=10)), (0.7, held(in_=0.4, long=0.1, squash=1.16, lift=-6)),
            (1.0, held(rear=40, nod=-24, long=1.8, splay=50, lift=16, squash=0.86, chains=-60, tip=-12)), (1.5, {})])

stunned = R.anim("stunned", 1.6, loop="loop")
frames = []
for k in range(9):
    a = math.tau * k / 8
    frames.append((0.2 * k, held(rear=-50 + 6 * math.sin(a), nod=20 + 10 * math.cos(a), look=24 * math.sin(a),
                                 long=0.8, stalk=66, splay=40 + 20 * math.sin(a), sway=16 + 5 * math.cos(a),
                                 squash=0.9)))
seq(stunned, frames)

death = R.anim("death", 2.2, loop="hold")
gone = held(in_=0.25, long=0.0, squash=0.86, sway=4)
fallen = merge(gone, {"shell": (0, 0, 74), "shell@p": (-26, -6, 0), "foot@s": (1.25, 0.45, 1.1),
                      "banner": (0, 0, 40), "chain_l": (0, 0, -70), "chain_r": (0, 0, -70)})
seq(death, [(0.0, {}), (0.4, held(rear=44, nod=-30, long=1.8, splay=50, lift=8, chains=-40)),
            (0.9, merge(gone, {"shell": (0, 0, -10)})), (1.2, merge(gone, {"shell": (0, 0, 18)})),
            (1.7, fallen), (1.85, merge(fallen, {"shell": (0, 0, 64)})), (2.2, fallen)])

SHOTS = {"spawn": [0, 0.45, 1.7, 2.4], "idle": [0, 0.8, 1.6], "walk": [0, 0.4, 0.8], "slime": [1.0, 1.2, 2.2],
         "topple": [1.2, 1.4, 2.15], "glare": [0.7, 1.5, 2.3], "ring": [0.9, 1.2, 1.8], "channel": [0, 0.4],
         "blast": [0.7, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.4, 1.2, 2.2]}
KEYS = [("slime", 1.0), ("slime", 1.2), ("topple", 1.4), ("topple", 2.15), ("glare", 1.6), ("ring", 1.2),
        ("channel", 0.4), ("blast", 1.0), ("stunned", 0.0), ("spawn", 0.45), ("death", 0.9), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (6, 6, 2.5), SHOTS, KEYS, (0, 36, 2), 60)
