#!/usr/bin/env python3
"""The Kiln Tortoise: an old beast that carries a brick kiln for a shell, still fired, with a chimney
on top (cc_do_kiln_tortoise).

Front is -Z, the model's right is +X. About 4.5 blocks tall and 5 across. Times match KilnTortoise.java.
"""

import os
import sys

os.environ["ME_OUT"] = "doom"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_do_kit import (hide, SIDES, bob, finish, gait, hitbox_and_shadow, merge, new_rig, octa,  # noqa: E402
                           seq, side_box, wave, wobble)

R = new_rig("cc_do_kiln_tortoise")

# ---------------------------------------------------------------- the shell: a domed kiln
R.bone("shell", (0, 20, 0), "turn")
R.box("shell", (-35, 16, -31), (35, 23, 33), "do_kiln_dark")
R.box("shell", (-31, 23, -28), (31, 34, 29), "do_kiln")
R.box("shell", (-25, 34, -22), (25, 44, 23), "do_kiln")
R.box("shell", (-17, 44, -14), (17, 51, 15), "do_kiln_dark")
R.box("shell", (-27, 12, -23), (27, 17, 25), "do_crust_dark")
# iron straps over the dome
for x0, x1, y0, y1 in ((-32, 32, 23, 35), (-26, 26, 34, 45), (-18, 18, 44, 52)):
    R.box("shell", (x0, y0, -2.6), (x1, y1, 3.4), "iron_band")
for z0, z1, y0, y1 in ((-29, 30, 23, 35), (-23, 24, 34, 45), (-15, 16, 44, 52)):
    R.box("shell", (-3, y0, z0), (3, y1, z1), "iron_dark")
for s, side in SIDES:
    for z in (-26, -13, 4, 17):                                                  # rim stones
        side_box(R, "shell", s, 33, 39, 15, 24.4, z, z + 9, "do_basalt")
    for z in (-21, 9):                                                           # fire slots
        side_box(R, "shell", s, 30.6, 31.6, 26, 31, z, z + 12, "do_magma")
        for k in range(3):
            side_box(R, "shell", s, 31.2, 32.4, 25.4, 31.6, z + 2 + k * 3.4, z + 3.2 + k * 3.4, "iron_dark")
        side_box(R, "shell", s, 30.6, 32.6, 31, 33, z - 1, z + 13, "iron_rivet")
        side_box(R, "shell", s, 24.6, 25.6, 37, 40.6, z + 2, z + 9, "do_magma")
for x in (-20, 9):
    R.box("shell", (x, 26, 28.6), (x + 11, 31, 29.6), "do_magma")
    R.box("shell", (x, 26, -28.6), (x + 11, 30, -27.6), "do_magma")
R.box("shell", (-12, 17.6, -31.8), (12, 21, -30.8), "do_magma")

# ---------------------------------------------------------------- chimney
R.bone("chimney", (0, 51, 2), "shell")
octa(R, "chimney", (0, 54, 2), 13, 3.6, "do_basalt")
octa(R, "chimney", (0, 61, 2), 11, 3.8, "do_kiln_dark")
octa(R, "chimney", (0, 67.5, 2), 9.4, 3, "do_kiln")
octa(R, "chimney", (0, 72, 2), 11, 1.8, "iron_dark")
octa(R, "chimney", (0, 74.2, 2), 7.4, 0.6, "do_lava")
octa(R, "chimney", (0, 58, 2), 12.2, 0.9, "iron_band")
R.bone("flare", (0, 74, 2), "chimney")
for x, z, h in ((-4, -2, 14), (3, 3, 18), (0, -4, 11), (-2, 5, 9), (5, -1, 10)):
    R.box("flare", (x - 2, 74, z + 2 - 2), (x + 2, 74 + h, z + 2 + 2), "flame", rot=("y", 45))
R.box("flare", (-6, 73.6, -3), (6, 76, 8), "do_lava")

# ---------------------------------------------------------------- head and neck
R.bone("neck", (0, 22, -28), "turn")
R.box("neck", (-8.6, 14, -42), (8.6, 28, -24), "do_crust_dark")
R.box("neck", (-9.6, 13.4, -35), (9.6, 29, -31), "do_toad_dark")
R.bone("head", (0, 23, -40), "neck")
R.box("head", (-12, 17, -56), (12, 33, -39), "do_crust")
R.box("head", (-13, 29, -58), (13, 34.6, -50), "do_basalt")
R.box("head", (-7, 17, -62), (7, 25, -55), "do_horn")
R.box("head", (-4, 24, -63), (4, 27.6, -56), "do_horn")
for s, side in SIDES:
    side_box(R, "head", s, 4.6, 10, 25, 29, -57, -55.6, "amber")
    side_box(R, "head", s, 6.4, 8, 25.6, 28.4, -57.6, -56.8, "black")
    side_box(R, "head", s, 8, 12, 33, 40, -47, -42, "do_basalt", rot=("z", 22.5 * -s))
    side_box(R, "head", s, 12, 13, 20, 27, -50, -43, "do_magma")
R.bone("jaw", (0, 18, -42), "head")
R.box("jaw", (-10.4, 9.6, -57), (10.4, 17, -40), "do_crust_dark")
R.box("jaw", (-8, 16.6, -55.6), (8, 17.6, -43), "do_magma")
for x in (-8.6, 6.4):
    R.box("jaw", (x, 17, -57), (x + 2.2, 20.6, -54.8), "bone")

# ---------------------------------------------------------------- legs and tail
LEGS = []
for s, side in SIDES:
    for end, z in (("f", -23), ("b", 24)):
        leg = "leg_%s%s" % (end, side)
        R.bone(leg, (27 * s, 19, z), "turn")
        side_box(R, leg, s, 22, 39, 8, 22, z - 9, z + 9, "do_crust")
        side_box(R, leg, s, 21, 40, 0, 9, z - 11, z + 9.6, "do_crust_dark")
        side_box(R, leg, s, 39, 40, 9, 17, z - 5, z + 5, "do_magma")
        for x in (23, 29, 35):
            side_box(R, leg, s, x, x + 3, 0, 4, z - 14, z - 10.6, "do_horn")
        LEGS.append((leg, s, end))
R.bone("tail", (0, 19, 31), "turn")
R.box("tail", (-5.4, 13, 30), (5.4, 22, 43), "do_crust_dark")
R.box("tail", (-2.8, 14, 42), (2.8, 19, 52), "do_basalt")

hitbox_and_shadow(R, 58, 56, 32, 74)

# ---------------------------------------------------------------- animations


def splay(angle, lift=0.0):
    """All four legs pushed out sideways by so many degrees."""
    out = {}
    for leg, s, end in LEGS:
        out[leg] = (0, 0, angle * s)
        out[leg + "@p"] = (0, lift, 0)
    return out


idle = R.anim("idle", 3.0, loop="loop", override=False)
wave(idle, "shell", (0.012, 0.02, 0.012), rate=1, base=(1, 1, 1), channel="scale")
idle.bake("neck", "rotation", lambda t: (3 * wobble(t, 3.0, 1), 7 * wobble(t, 3.0, 1, 0.25), 0), dt=0.1)
wave(idle, "head", (4, 4, 0), rate=1, phase=0.5)
wave(idle, "jaw", (4, 0, 0), rate=2, base=(3, 0, 0))
wave(idle, "tail", (0, 18, 0), rate=1)

walk = R.anim("walk", 1.6, loop="loop", override=False)
gait(walk, [("leg_fr", None, 0.0), ("leg_bl", None, 0.0), ("leg_fl", None, 0.5), ("leg_br", None, 0.5)], swing=20)
for leg, s, end in LEGS:
    phase = 0.0 if (end == "f") == (s > 0) else 0.5
    walk.bake(leg, "position", lambda t, phase=phase: (0, 4 * max(0.0, wobble(t, 1.6, 1, phase + 0.25)), 0), dt=0.05)
bob(walk, "shell", 1.6, rate=2)
walk.bake("shell", "rotation", lambda t: (0, 0, 3 * wobble(t, 1.6, 1)), dt=0.05)
wave(walk, "neck", (4, 5, 0), rate=2)
wave(walk, "tail", (0, 24, 0), rate=1)

TUCKED = merge(splay(-6, 9), {"neck@p": (0, 1, 15), "head@p": (0, 0, 9), "tail@p": (0, 0, -9)})

spawn = R.anim("spawn", 2.2)
seq(spawn, [
    (0.0, merge(TUCKED, {"turn@p": (0, -58, 0)})),
    (0.7, merge(TUCKED, {"turn@p": (0, -12, 0), "shell": (0, 0, 5)})),
    (1.0, merge(TUCKED, {"turn@p": (0, 0, 0), "shell": (0, 0, -3), "flare@s": 0.0})),
    (1.45, {"neck": (-18, 0, 0), "head": (-12, 0, 0), "jaw": (36, 0, 0), "flare@s": 1.0, "shell": (-6, 0, 0)}),
    (1.75, {"neck": (-14, 0, 0), "head": (-8, 0, 0), "jaw": (30, 0, 0), "flare@s": 0.6}),
    (2.2, {"flare@s": 0.0}),
])
spawn.cues.append({"at": 1.45, "name": "roar", "x": 0, "y": 1.5, "z": 3.0})

# rears up on its hind legs and drops, twice
stomp = R.anim("stomp", 2.8)
rear = {"turn": (-17, 0, 0), "turn@p": (0, 9, 0), "leg_fr": (-46, 0, 0), "leg_fl": (-46, 0, 0),
        "leg_br": (17, 0, 0), "leg_bl": (17, 0, 0), "neck": (-12, 0, 0), "head": (-6, 0, 0), "jaw": (24, 0, 0)}
land = {"turn": (6, 0, 0), "turn@p": (0, -3, 0), "leg_fr": (6, 0, 0), "leg_fl": (6, 0, 0),
        "neck": (12, 0, 0), "shell@s": (1.05, 0.9, 1.05)}
small = merge(rear, {"turn": (-11, 0, 0), "turn@p": (0, 6, 0), "leg_fr": (-30, 0, 0), "leg_fl": (-30, 0, 0)})
seq(stomp, [
    (0.0, {}), (0.55, rear), (1.0, merge(rear, {"turn": (-20, 0, 0)})), (1.2, land), (1.36, {}),
    (1.68, small), (1.9, land), (2.2, {"turn@p": (0, 1, 0)}), (2.8, {}),
])
stomp.cues.append({"at": 1.2, "name": "clang", "x": 0, "y": 0, "z": 2.0})

# pulls in and spins across the yard
spin = R.anim("spin", 3.4)
frames_pos = [(0.0, {}), (0.5, merge(splay(8, 2), {"neck@p": (0, 1, 7)}))]
spin_key = merge(TUCKED, {"turn@p": (0, -8, 0)})
seq(spin, frames_pos + [(1.0, spin_key), (2.8, spin_key), (3.1, merge(splay(10, 1), {"turn@p": (0, -2, 0)})),
                        (3.4, {})], "linear")
turns = []
for n in range(0, 35):
    t = n * 0.1
    if t < 0.8:
        a = -18 * (t / 0.8)
    elif t < 2.8:
        k = (t - 0.8) / 2.0
        a = -18 + 1458 * (k * k * (3 - 2 * k))
    else:
        a = 1440
    turns.append((t, a))
for t, a in turns:
    spin.key("turn", "rotation", round(t, 3), (0, a, 0), "linear")
spin.key("turn", "rotation", 3.4, (0, 1440, 0), "linear")

# the chimney swells and blows
erupt = R.anim("erupt", 3.2)
brace = merge(splay(12, -1), {"shell@p": (0, -5, 0), "neck@p": (0, -3, 4), "neck": (14, 0, 0), "flare@s": 0.0})
seq(erupt, [
    (0.0, {"flare@s": 0.0}),
    (0.7, merge(brace, {"chimney@s": (1.12, 0.92, 1.12)})),
    (1.25, merge(brace, {"chimney@s": (1.3, 0.78, 1.3), "shell": (0, 0, 3), "flare@s": 0.15})),
    (1.4, merge(brace, {"chimney@s": (0.82, 1.4, 0.82), "shell@p": (0, -9, 0), "flare@s": 2.0, "jaw": (40, 0, 0)})),
    (1.75, merge(brace, {"chimney@s": (1.1, 0.95, 1.1), "flare@s": 1.1, "jaw": (20, 0, 0)})),
    (1.9, merge(brace, {"chimney@s": (0.9, 1.22, 0.9), "shell@p": (0, -8, 0), "flare@s": 1.8})),
    (2.2, merge(brace, {"flare@s": 1.0})),
    (2.4, merge(brace, {"chimney@s": (0.92, 1.18, 0.92), "flare@s": 1.6})),
    (2.8, merge(brace, {"flare@s": 0.2})),
    (3.2, {"flare@s": 0.0}),
])
erupt.cues.append({"at": 1.4, "name": "roar", "x": 0, "y": 5.0, "z": 0})

# head down and forward, sweeping its furnace breath from its right to its left
breathe = R.anim("breathe", 3.0)


def low(yaw, gape=34):
    return merge({"shell@p": (0, -2, 0), "neck": (-4, yaw * 0.6, 0), "neck@p": (0, 6, -5), "head": (0, yaw * 0.4, 0),
                  "jaw": (gape, 0, 0)})


seq(breathe, [
    (0.0, {}), (0.6, {"neck": (-26, 30, 0), "head": (-16, 16, 0), "jaw": (10, 0, 0), "neck@p": (0, 2, 3)}),
    (1.05, low(58, 12)), (1.2, low(52)), (1.5, low(26)), (1.8, low(0)), (2.1, low(-26)), (2.4, low(-52)),
    (3.0, {}),
])

channel = R.anim("channel", 2.0, loop="loop")
hunkered = merge(splay(26, -3), {"shell@p": (0, -8, 0), "neck": (8, 0, 0), "neck@p": (0, -2, 4), "flare@s": 0.35,
                                 "tail": (-14, 0, 0)})
seq(channel, [
    (0.0, merge(hunkered, {"chimney@s": 1.0, "head": (0, -10, 0)})),
    (0.5, merge(hunkered, {"chimney@s": (1.14, 0.94, 1.14), "flare@s": 0.6, "shell@s": (1.02, 1.03, 1.02)})),
    (1.0, merge(hunkered, {"chimney@s": 1.0, "head": (0, 10, 0), "jaw": (18, 0, 0)})),
    (1.5, merge(hunkered, {"chimney@s": (1.14, 0.94, 1.14), "flare@s": 0.6, "shell@s": (1.02, 1.03, 1.02)})),
    (2.0, merge(hunkered, {"chimney@s": 1.0, "head": (0, -10, 0)})),
])

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, hunkered), (0.65, merge(rear, {"chimney@s": (1.3, 0.8, 1.3), "flare@s": 1.4, "jaw": (44, 0, 0)})),
    (0.86, merge(rear, {"turn": (-23, 0, 0), "chimney@s": (1.4, 0.75, 1.4), "flare@s": 1.6, "jaw": (48, 0, 0)})),
    (1.0, merge(land, {"chimney@s": (0.75, 1.5, 0.75), "flare@s": 2.6, "jaw": (40, 0, 0)})),
    (1.5, {"flare@s": 0.0}),
])
blast.cues.append({"at": 1.0, "name": "clang", "x": 0, "y": 0, "z": 2.0})

stunned = R.anim("stunned", 1.8, loop="loop")
beaten = merge(splay(48, -4), {"shell@p": (0, -10, 0), "neck": (10, 0, 0), "neck@p": (0, -3, 0), "jaw": (20, 0, 0),
                               "tail": (-20, 0, 0), "flare@s": 0.0, "chimney@s": (1.08, 0.86, 1.08)})
seq(stunned, [
    (0.0, merge(beaten, {"head": (6, 16, 10), "shell": (0, 0, 3)})),
    (0.45, merge(beaten, {"head": (10, 0, 0), "shell": (2, 0, 0), "flare@s": 0.25})),
    (0.9, merge(beaten, {"head": (6, -16, -10), "shell": (0, 0, -3)})),
    (1.35, merge(beaten, {"head": (10, 0, 0), "shell": (-2, 0, 0), "flare@s": 0.2})),
    (1.8, merge(beaten, {"head": (6, 16, 10), "shell": (0, 0, 3)})),
])

death = R.anim("death", 2.4, loop="hold")
gone = merge(splay(62, -5), {"shell@p": (0, -11, 0), "shell": (4, 0, 9), "neck": (10, 14, 0), "neck@p": (0, -3, 0),
                             "head": (8, 16, 24), "jaw": (22, 0, 0), "chimney": (0, 0, 46), "chimney@p": (-7, -5, 0),
                             "flare@s": 0.0, "tail": (-26, 20, 0)})
seq(death, [
    (0.0, {"flare@s": 0.0}),
    (0.4, merge(rear, {"jaw": (46, 0, 0), "flare@s": 1.6, "chimney@s": (0.9, 1.2, 0.9)})),
    (0.9, merge(land, {"flare@s": 0.9})),
    (1.5, merge(gone, {"chimney": (0, 0, 8), "chimney@p": (0, 0, 0)})),
    (1.9, gone),
    (2.4, gone),
])
death.cues.append({"at": 1.5, "name": "clang", "x": 0, "y": 0.5, "z": 0})

hide(R, "flare")

SHOTS = {"spawn": [0, 0.7, 1.45, 2.2], "idle": [0, 0.75, 1.5], "walk": [0, 0.4, 0.8],
         "stomp": [0.55, 1.0, 1.2, 1.68, 1.9], "spin": [0.5, 1.0, 1.6, 2.2], "erupt": [0.7, 1.25, 1.4, 1.9, 2.4],
         "breathe": [0.6, 1.2, 1.8, 2.4], "channel": [0, 0.5], "blast": [0.65, 1.0], "stunned": [0, 0.45, 0.9],
         "death": [0.4, 0.9, 1.5, 2.4]}

if __name__ == "__main__":
    finish(R, (7, 7, 2.5), SHOTS, (0, 34, -8), 56, yaw=36, pitch=18)
