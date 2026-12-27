#!/usr/bin/env python3
"""The Anvil Tortoise: an old forge tortoise, its shell plated over with riveted iron, an anvil bedded in the
top and a chimney still smoking behind it (cc_anvil_tortoise). Front is -Z. About 2.8 blocks tall and 4.5
long. Times match AnvilTortoise.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig, octa,  # noqa: E402
                                 seq, side_box, wave, SIDES)

R = new_rig("cc_anvil_tortoise")

# ---------------------------------------------------------------- the shell: eight-sided tiers of iron
R.bone("shell", (0, 16, 2), "turn")
octa(R, "shell", (0, 9.5, 2), 20, 2.6, "shell_dark")                          # underside
octa(R, "shell", (0, 14, 2), 25, 3, "iron_band")                              # rim
octa(R, "shell", (0, 20, 2), 22, 4, "shell")
octa(R, "shell", (0, 27, 2), 17.5, 3.6, "iron_dark")
octa(R, "shell", (0, 32.6, 2), 11, 2.6, "shell")
for k in range(8):
    a = math.radians(k * 45 + 22.5)
    R.cbox("shell", (math.sin(a) * 22.5, 17.5, 2 + math.cos(a) * 22.5), (4.4, 4.4, 4.4), "iron_rivet",
           rot=("y", 45))
    R.cbox("shell", (math.sin(a) * 17, 24.4, 2 + math.cos(a) * 17), (3, 3, 3), "rust", rot=("y", 22.5))
for k in range(4):
    a = math.radians(k * 90 + 45)
    R.cbox("shell", (math.sin(a) * 24.6, 15, 2 + math.cos(a) * 24.6), (2.6, 7, 2.6), "tooth")
# the anvil
R.box("shell", (-7, 35, -4), (7, 38, 8), "iron_dark")
R.box("shell", (-4, 38, -2), (4, 43, 6), "iron_dark")
R.box("shell", (-6, 43, -9), (6, 48, 11), "iron")
R.box("shell", (-4, 43.6, -15), (4, 47.4, -9), "iron")
R.box("shell", (-2, 44.4, -19), (2, 46.8, -15), "iron")
R.box("shell", (-6.4, 46.8, -9.2), (6.4, 48.4, 11.2), "iron_rivet")
# the chimney
R.bone("stack", (0, 28, 18), "shell")
R.box("stack", (-5, 26, 14), (5, 46, 24), "stone_dark")
R.box("stack", (-6, 44, 13), (6, 48, 25), "iron_band")
R.box("stack", (-3.4, 47.6, 15.6), (3.4, 48.4, 22.4), "ember")
R.box("stack", (-5.6, 30, 13.4), (5.6, 32.4, 24.6), "iron_band")

# ---------------------------------------------------------------- neck and head
R.bone("neck", (0, 16, -20), "turn")
R.box("neck", (-6, 11, -30), (6, 21, -16), "hide")
R.box("neck", (-6.8, 13, -27), (6.8, 19, -24), "leather_dark")
# the slack of the neck, drawn out when the head shoots forward
R.bone("throat", (0, 16, -20), "turn")
R.box("throat", (-5, 12, -28), (5, 20, -20), "hide")
R.bone("head", (0, 17, -30), "neck")
R.box("head", (-9, 11, -43), (9, 25, -29), "hide_dark")
R.box("head", (-9.8, 20, -44), (9.8, 26, -32), "iron_dark")                    # brow plate
R.box("head", (-6, 14, -50), (6, 20, -43), "iron")                             # beak
R.box("head", (-4, 12, -49), (4, 14, -45), "iron_band")
R.box("head", (-2, 25.6, -40), (2, 29, -34), "rust")
for s, side in SIDES:
    side_box(R, "head", s, 4, 8, 19, 22, -44.6, -43.6, "hot")
    side_box(R, "head", s, 5, 7, 19.6, 21.4, -45.2, -44.6, "black")
R.bone("jaw", (0, 12, -32), "head")
R.box("jaw", (-7, 7, -46), (7, 11.6, -31), "hide")
for x in (-5, -1.2, 2.6):
    R.box("jaw", (x, 11.4, -45), (x + 2.4, 13.4, -43), "tooth")

# ---------------------------------------------------------------- four pillar legs and a stub of tail
for i, (x, z) in enumerate(((17, -13), (-17, -13), (17, 17), (-17, 17))):
    s = 1 if x > 0 else -1
    name = "leg%d" % i
    R.bone(name, (x, 14, z), "turn")
    R.box(name, (x - 6, 3, z - 6), (x + 6, 16, z + 6), "hide")
    R.box(name, (x - 6.8, 7, z - 6.8), (x + 6.8, 11, z + 6.8), "iron_band")
    R.box(name, (x - 7.4, 0, z - 8), (x + 7.4, 4, z + 7), "hide_dark")
    for t in (-5.6, -1.2, 3.2):
        R.box(name, (x + t, 0, z - 10), (x + t + 2.4, 2.6, z - 8), "tooth")
R.bone("tail", (0, 13, 25), "turn")
R.box("tail", (-3, 10, 24), (3, 15, 33), "hide")
link(R, "tail", (0, 11, 37), "z", "x", "rust", 8, 5, 1.6)

hitbox_and_shadow(R, 48, 46, 20, 64)


# ---------------------------------------------------------------- animations
def head(stretch=0, pitch=0, yaw=0, open_=0, drop=0):
    return {"neck@p": (0, -drop, -stretch), "neck": (pitch, yaw, 0), "head": (-pitch * 0.5, yaw * 0.3, 0),
            "jaw": (open_, 0, 0), "throat@p": (0, -drop, 0),
            "throat@s": (1.0, 1.0, 1.0 + max(0, stretch) / 8.0)}


def legs(swing=0, spread=0, lift=0):
    out = {}
    for i, (x, z) in enumerate(((1, -1), (-1, -1), (1, 1), (-1, 1))):
        out["leg%d" % i] = (swing * z, 0, spread * x)
        out["leg%d@p" % i] = (0, lift, 0)
    return out


def tucked():
    out = {"neck@s": 0.0, "throat@s": 0.0, "tail@s": 0.0}
    for i in range(4):
        out["leg%d@s" % i] = 0.3
        out["leg%d@p" % i] = (0, 8, 0)
    return out


idle = R.anim("idle", 3.0, loop="loop", override=False)
bob(idle, "shell", 0.9)
wave(idle, "neck", (5, 12, 0), rate=1)
wave(idle, "head", (4, 8, 0), rate=1, phase=0.3)
wave(idle, "jaw", (7, 0, 0), rate=2, base=(7, 0, 0))
wave(idle, "tail", (0, 14, 0), rate=2)

walk = R.anim("walk", 1.0, loop="loop", override=False)
for i, phase in enumerate((0.0, 0.5, 0.5, 0.0)):
    wave(walk, "leg%d" % i, (24, 0, 0), rate=1, phase=phase)
    wave(walk, "leg%d" % i, (0, 2.4, 0), rate=1, phase=phase + 0.25, channel="position")
bob(walk, "shell", 1.6, rate=2)
wave(walk, "shell", (0, 0, 3.4), rate=1)
wave(walk, "neck", (6, 0, 0), rate=2)

spawn = R.anim("spawn", 2.4)
inside = merge(tucked(), {"shell@p": (0, -10, 0)})
seq(spawn, [
    (0.0, merge(inside, {"turn@p": (0, 60, 0), "turn": (0, 0, 14)})),
    (0.55, inside),
    (0.7, merge(inside, {"shell@p": (0, -10, 0), "shell@s": (1.12, 0.82, 1.12), "turn": (0, 0, -5)})),
    (1.0, merge(inside, {"turn": (0, 40, 4)})),
    (1.5, merge(head(stretch=10, pitch=-20, open_=30), legs(spread=16), {"shell@p": (0, 2, 0)})),
    (1.9, merge(head(stretch=4, pitch=8), {"shell@p": (0, -2, 0)})),
    (2.4, {}),
])

bite = R.anim("bite", 2.6)
drawn = merge(head(stretch=-9, pitch=-14, open_=38), legs(swing=-8), {"shell": (-6, 0, 0), "shell@p": (0, 1, 3)})
lunge = merge(head(stretch=34, pitch=4, open_=44, drop=3), legs(swing=14), {"shell": (8, 0, 0), "shell@p": (0, -2, -6)})
snap = merge(head(stretch=36, pitch=6, open_=-2, drop=3), legs(swing=14), {"shell": (8, 0, 0), "shell@p": (0, -2, -6)})
seq(bite, [(0.0, {}), (0.7, drawn), (1.05, merge(drawn, head(stretch=-12, pitch=-18, open_=44))), (1.2, lunge),
           (1.3, snap), (1.6, snap), (2.1, merge(head(stretch=8, open_=10))), (2.6, {})])

spin = R.anim("spin", 3.4)
frames = [(0.0, {}), (0.7, merge(head(stretch=-12, pitch=10), legs(spread=10), {"shell@p": (0, -3, 0)})),
          (1.1, merge(tucked(), {"shell@p": (0, -6, 0), "shell": (0, -40, 0)}))]
turns = 0
for k in range(18):
    t = 1.3 + k * 0.1
    turns += 100
    frames.append((t, merge(tucked(), {"shell@p": (0, -6, 0), "shell": (0, turns, 4 if k % 2 else -4)})))
frames += [(3.1, merge(tucked(), {"shell@p": (0, -5, 0), "shell": (0, 1980, 0)})), (3.4, {"shell": (0, 2160, 0)})]
seq(spin, frames, interp="linear")

quake = R.anim("quake", 3.3)
rear = merge(head(pitch=-34, open_=34), {"turn": (-20, 0, 0), "turn@p": (0, 9, 5), "leg0": (-30, 0, 0),
                                         "leg1": (-30, 0, 0)})
slam = merge(head(pitch=14, drop=4), legs(spread=22), {"turn@p": (0, -5, 0), "shell@s": (1.07, 0.92, 1.07)})
seq(quake, [(0.0, {}), (0.8, rear), (1.15, merge(rear, {"turn": (-24, 0, 0)})), (1.3, slam), (1.55, slam),
            (1.95, merge(rear, {"turn": (-16, 0, 0), "turn@p": (0, 6, 4)})), (2.3, slam), (2.65, slam), (3.3, {})])

steam = R.anim("steam", 3.2)
full = {"shell@s": (1.06, 1.1, 1.06), "stack@s": (1.1, 1.14, 1.1)}


def blow(yaw):
    return merge(head(stretch=8, pitch=-30, yaw=yaw, open_=42), {"stack@s": (0.94, 0.9, 0.94)})


seq(steam, [(0.0, {}), (0.8, merge(full, head(stretch=-4, pitch=-22, yaw=-60))), (1.15, merge(full, head(pitch=-30, yaw=-70))),
            (1.3, blow(-72)), (1.6, blow(-36)), (1.9, blow(0)), (2.2, blow(36)), (2.5, blow(72)),
            (3.2, {})])

# the shell flung across the yard, legs and head drawn in
whirl = R.anim("whirl", 0.6, loop="loop")
frames = []
for k in range(7):
    frames.append((k * 0.1, merge(tucked(), {"shell@p": (0, -6, 0), "shell": (0, 60 * k, 6 if k % 2 else -6)})))
seq(whirl, frames, interp="linear")

channel = R.anim("channel", 1.0, loop="loop")
frames = []
for k in range(11):
    j = 1 if k % 2 else -1
    frames.append((k * 0.1, merge(head(stretch=6, pitch=-30 + 8 * j, open_=34 + 8 * j), legs(spread=8),
                                  {"shell@p": (0, j * 1.4, 0), "stack@s": (1.0 + 0.06 * j, 1.1 + 0.08 * j, 1.0 + 0.06 * j)})))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [(0.0, head(pitch=-30, open_=30)), (0.7, merge(tucked(), {"shell@p": (0, -9, 0), "shell@s": (0.92, 0.9, 0.92)})),
            (1.0, merge(head(stretch=18, pitch=-34, open_=46), legs(spread=30), {"shell@p": (0, 10, 0),
                                                                                "shell@s": (1.18, 1.18, 1.18)})),
            (1.5, {})])

stunned = R.anim("stunned", 1.6, loop="loop")
over = {"turn": (0, 0, 180), "turn@p": (0, 44, 0)}


def kick(a, b):
    return {"leg0": (a, 0, b), "leg1": (-b, 0, -a), "leg2": (-a, 0, b), "leg3": (b, 0, -a)}


seq(stunned, [(0.0, merge(over, kick(30, 10), head(stretch=12, pitch=30, open_=40))),
              (0.4, merge(over, kick(-10, 34), head(stretch=12, pitch=26, yaw=30, open_=30), {"turn": (0, 14, 172)})),
              (0.8, merge(over, kick(-34, -8), head(stretch=12, pitch=30, open_=44))),
              (1.2, merge(over, kick(8, -30), head(stretch=12, pitch=26, yaw=-30, open_=30), {"turn": (0, -14, 188)})),
              (1.6, merge(over, kick(30, 10), head(stretch=12, pitch=30, open_=40)))])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, {}),
    (0.4, merge(head(stretch=16, pitch=-40, open_=46), legs(spread=20), {"shell@p": (0, 6, 0)})),
    (0.9, merge(head(stretch=14, pitch=10, open_=30, drop=6), legs(spread=44), {"shell@p": (0, -7, 0)})),
    (1.4, merge(head(stretch=16, pitch=22, open_=36, drop=10), legs(spread=72), {"shell@p": (0, -9, 0), "shell": (0, 0, 8),
                "stack": (-20, 0, 30)})),
    (2.2, merge(head(stretch=16, pitch=24, open_=38, drop=11), legs(spread=80), {"shell@p": (0, -9, 0), "shell": (0, 0, 9),
                "stack": (-34, 0, 74), "stack@p": (6, -8, 0)})),
])

SHOTS = {"spawn": [0, 0.55, 1.5, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.25, 0.5], "bite": [0.7, 1.2, 1.3],
         "spin": [0.7, 1.4, 2.0], "quake": [0.8, 1.3, 1.95], "steam": [0.8, 1.3, 1.9, 2.5], "whirl": [0, 0.2],
         "channel": [0, 0.1], "blast": [0.7, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.4, 1.4, 2.2]}
KEYS = [("bite", 0.9), ("bite", 1.3), ("spin", 1.6), ("quake", 1.15), ("quake", 1.3), ("steam", 1.3),
        ("channel", 0.1), ("blast", 1.0), ("stunned", 0.0), ("spawn", 1.5), ("death", 1.4), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (6, 4, 1.5), SHOTS, KEYS, (0, 22, -8), 58)
