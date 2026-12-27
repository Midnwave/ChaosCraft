#!/usr/bin/env python3
"""Gritmaw, the Coal Mole: a burly digger from the burnt seams, with a star of a nose that glows, paws
like shovels and a dented miner's lamp it dug up and kept (cc_do_coal_mole).

Front is -Z, the model's right is +X. About 3.5 blocks tall. Times match CoalMole.java.
"""

import os
import sys

os.environ["ME_OUT"] = "doom"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_do_kit import (SIDES, bob, finish, gait, hitbox_and_shadow, merge, new_rig,  # noqa: E402
                           seq, side_box, wave, wobble)

R = new_rig("cc_do_coal_mole")

# ---------------------------------------------------------------- body
R.bone("body", (0, 14, 4), "turn")
R.box("body", (-16, 8, -10), (16, 33, 14), "do_fur")
R.box("body", (-13, 31, -6), (13, 40, 12), "do_fur_dark")
R.box("body", (-12, 8, 10), (12, 28, 20), "do_fur_dark")
R.box("body", (-10, 11, -12.4), (10, 30, -9.6), "do_fur_pale")
R.box("body", (-18, 14, -6), (18, 27, 10), "do_fur")
for x, y, z, r in ((-7, 40, 0, 5), (3, 41, 6, 6), (7, 37, -5, 4), (-4, 34, 14, 5), (8, 28, 18, 4), (-9, 24, 18, 3.4)):
    R.cbox("body", (x, y, z), (r, r, r), "do_crust", rot=("y", 45))              # coal stuck in the fur
    R.cbox("body", (x + 0.4, y + r / 2, z), (r * 0.45, 0.8, r * 0.45), "do_magma")
R.bone("tail", (0, 15, 19), "body")
R.box("tail", (-2.6, 12, 18), (2.6, 17, 28), "do_nose")
R.box("tail", (-1.6, 13, 27), (1.6, 15.8, 34), "do_nose")

# ---------------------------------------------------------------- head, star nose and lamp
R.bone("head", (0, 33, -8), "body")
R.box("head", (-11, 28, -23), (11, 46, -6), "do_fur")
R.box("head", (-13.4, 29, -18), (13.4, 37, -9), "do_fur_dark")
R.box("head", (-6.4, 29.6, -30), (6.4, 40, -21), "do_nose")
R.box("head", (-2.4, 32.6, -32.6), (2.4, 37.4, -30), "do_glow")
for dx, dy, w, h in ((0, 6, 2.6, 4.6), (0, -5.6, 2.6, 3.6), (6.2, 0, 4.6, 2.6), (-6.2, 0, 4.6, 2.6)):
    R.cbox("head", (dx, 35 + dy, -31.2), (w, h, 2), "do_nose")
    R.cbox("head", (dx * 1.25, 35 + dy * 1.25, -32.4), (1.6, 1.6, 0.8), "do_glow")
for dx, dy in ((4.6, 4.6), (-4.6, 4.6), (4.6, -4.4), (-4.6, -4.4)):
    R.cbox("head", (dx, 35 + dy, -31), (2.6, 2.6, 1.8), "do_nose", rot=("z", 45))
    R.cbox("head", (dx * 1.3, 35 + dy * 1.3, -32), (1.3, 1.3, 0.8), "do_glow", rot=("z", 45))
for s, side in SIDES:
    side_box(R, "head", s, 3, 5.6, 41, 43, -23.6, -23, "do_white")               # small bright eyes
    side_box(R, "head", s, 2.4, 6.4, 43, 44.6, -24, -22.6, "do_fur_dark")
    side_box(R, "head", s, 9, 13, 42, 47, -13, -9, "do_nose")                    # ears
    for k, (y, tilt) in enumerate(((31, -22.5), (33.6, 0), (36, 22.5))):
        side_box(R, "head", s, 6, 17, y, y + 0.5, -27 + k * 0.3, -26.4 + k * 0.3, "do_horn", rot=("z", tilt * s))
R.box("head", (-1.2, 45.6, -16), (1.2, 49, -13.6), "iron_dark")
R.box("head", (-4.4, 48.4, -19), (4.4, 50, -10.6), "iron")
R.box("head", (-3, 50, -17.6), (3, 56, -12), "goldglow")
for x in (-3.8, 2.6):
    for z in (-18.4, -12.4):
        R.box("head", (x, 49.6, z), (x + 1.2, 56.4, z + 1.2), "iron_dark")
R.box("head", (-4.4, 56, -19), (4.4, 58, -10.6), "rust")
R.box("head", (-1.4, 58, -16), (1.4, 60.4, -13.6), "iron_dark")
R.bone("jaw", (0, 30, -20), "head")
R.box("jaw", (-6, 24.4, -28), (6, 29, -16), "do_fur_dark")
R.box("jaw", (-4.6, 28.8, -27), (4.6, 29.4, -20), "do_maw")
for x in (-4, -1.2, 1.6):
    R.box("jaw", (x, 29, -28.4), (x + 2.2, 32.6, -27.2), "bone")

# ---------------------------------------------------------------- arms: shovel paws with drill claws
for s, side in SIDES:
    arm, hand = "arm_" + side, "hand_" + side
    R.bone(arm, (16 * s, 27, -3), "body")
    side_box(R, arm, s, 14, 24, 19, 31, -9, 3, "do_fur")
    side_box(R, arm, s, 15, 25, 16, 22, -11, -1, "do_fur_dark")
    R.bone(hand, (20 * s, 19, -7), arm)
    side_box(R, hand, s, 15, 30, 9, 20, -18, -4, "do_nose")
    side_box(R, hand, s, 14.6, 30.4, 18, 21.4, -14, -5, "do_fur_dark")
    for k, x in enumerate((15.4, 19.2, 23, 26.8)):
        side_box(R, hand, s, x, x + 2.8, 9.4, 13.8, -27, -17, "do_horn")
        side_box(R, hand, s, x + 0.6, x + 2.2, 8, 11.6, -33, -26.6, "iron")
        side_box(R, hand, s, x + 0.9, x + 1.9, 6.6, 9, -35, -32.6, "do_magma")

# ---------------------------------------------------------------- hind legs
for s, side in SIDES:
    leg = "leg_" + side
    R.bone(leg, (10 * s, 13, 8), "turn")
    side_box(R, leg, s, 7, 19, 4, 17, 1, 16, "do_fur_dark")
    side_box(R, leg, s, 8, 19.6, 0, 4.6, -8, 12, "do_nose")
    for x in (9, 12.6, 16.2):
        side_box(R, leg, s, x, x + 2, 0, 2.4, -11.6, -8, "do_horn")

# ---------------------------------------------------------------- the heap it throws up (stays on the floor)
R.bone("rubble", (0, 0, 0), "root")
import math  # noqa: E402
for n in range(14):
    a = math.tau * n / 14
    far = 23 + (n % 3) * 3.5
    x, z = math.sin(a) * far, math.cos(a) * far
    big = 7 + (n * 5) % 4
    R.cbox("rubble", (x, big * 0.34, z), (big, big * 0.9, big), "do_crust" if n % 3 else "do_scoria_dark",
           rot=("y", 45 if n % 2 else 22.5))
    if n % 2 == 0:
        R.cbox("rubble", (x * 1.22, 1.8, z * 1.22), (4, 3.6, 4), "soot", rot=("x", 22.5))
    if n % 4 == 1:
        R.cbox("rubble", (x * 0.92, big * 0.8, z * 0.92), (2.4, 1.0, 2.4), "do_magma")

hitbox_and_shadow(R, 40, 56, 40, 46)

# ---------------------------------------------------------------- animations
idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "body", 0.7, rate=1)
idle.bake("head", "rotation", lambda t: (4 * wobble(t, 2.4, 4), 9 * wobble(t, 2.4, 1), 0), dt=0.05)
wave(idle, "jaw", (4, 0, 0), rate=2, base=(3, 0, 0))
wave(idle, "arm_r", (4, 0, 2), phase=0.2)
wave(idle, "arm_l", (4, 0, -2), phase=0.7)
wave(idle, "tail", (0, 16, 0), rate=1)

walk = R.anim("walk", 1.0, loop="loop", override=False)
gait(walk, [("leg_r", None, 0.0), ("leg_l", None, 0.5)], swing=28)
walk.bake("arm_r", "rotation", lambda t: (22 * wobble(t, 1.0, 1, 0.5), 0, 0), dt=0.05)
walk.bake("arm_l", "rotation", lambda t: (22 * wobble(t, 1.0, 1), 0, 0), dt=0.05)
bob(walk, "body", 1.6, rate=2)
walk.bake("body", "rotation", lambda t: (6, 0, 5 * wobble(t, 1.0, 1)), dt=0.05)
wave(walk, "head", (3, 5, 0), rate=1)

SUNK = {"turn@p": (0, -64, 0)}
dug = merge(SUNK, {"turn": (44, 0, 0), "arm_r": (-30, 0, 0), "arm_l": (-30, 0, 0)})

spawn = R.anim("spawn", 2.0)
seq(spawn, [
    (0.0, merge(SUNK, {"rubble@s": 0.2, "arm_r": (-110, 0, 20), "arm_l": (-110, 0, -20)})),
    (0.55, merge({"turn@p": (0, -40, 0), "rubble@s": 1.0, "arm_r": (-130, 0, 20), "arm_l": (-130, 0, -20)})),
    (0.95, {"turn@p": (0, 14, 0), "rubble@s": 1.3, "arm_r": (-120, 0, 45), "arm_l": (-120, 0, -45),
            "head": (-20, 0, 0), "jaw": (30, 0, 0), "leg_r": (16, 0, 0), "leg_l": (16, 0, 0)}),
    (1.25, {"turn@p": (0, -3, 0), "rubble@s": 1.1, "arm_r": (-20, 0, 10), "arm_l": (-20, 0, -10),
            "body": (8, 0, 0)}),
    (1.6, {"rubble@s": 0.7, "head": (-12, 0, 0), "jaw": (26, 0, 0)}),
    (2.0, {"rubble@s": 0.0}),
])
spawn.cues.append({"at": 0.95, "name": "roar", "x": 0, "y": 2.0, "z": 1.0})

# one paw, then the other: its right side first
swipe = R.anim("swipe", 2.6)
ready = {"body": (-8, 22, 0), "arm_r": (-92, 40, 10), "hand_r": (-24, 0, 0), "head": (0, 14, 0),
         "arm_l": (-14, 20, 0)}
done = {"body": (12, -24, 0), "arm_r": (-24, -58, -8), "hand_r": (20, 0, 0), "head": (6, -18, 0),
        "arm_l": (-70, -34, -14), "body@p": (0, -2, 0)}
second = {"body": (12, 26, 0), "arm_l": (-24, 58, 8), "hand_l": (20, 0, 0), "head": (6, 20, 0),
          "arm_r": (-30, 30, 0), "body@p": (0, -2, 0), "jaw": (20, 0, 0)}
seq(swipe, [
    (0.0, {}), (0.45, ready), (0.88, merge(ready, {"arm_r": (-106, 48, 12), "body": (-11, 28, 0)})),
    (1.04, done), (1.3, merge(done, {"arm_l": (-96, -42, -16), "hand_l": (-24, 0, 0)})),
    (1.48, merge(done, {"arm_l": (-108, -50, -18), "hand_l": (-24, 0, 0)})),
    (1.64, second), (2.0, second), (2.6, {}),
])

# head first into the floor, along under it, and up
burrow = R.anim("burrow", 3.0)
frames = [(0.0, {"rubble@s": 0.0}),
          (0.3, {"turn": (-10, 0, 0), "arm_r": (-120, 0, 14), "arm_l": (-120, 0, -14), "rubble@s": 0.3,
                 "head": (-16, 0, 0)}),
          (0.6, {"turn": (46, 0, 0), "turn@p": (0, -10, 0), "arm_r": (-60, 0, 0), "arm_l": (-100, 0, 0),
                 "rubble@s": 1.0, "leg_r": (30, 0, 0), "leg_l": (-10, 0, 0)}),
          (0.92, merge(dug, {"rubble@s": 1.15})),
          (1.2, merge(dug, {"rubble@s": 0.9})), (1.45, merge(dug, {"rubble@s": 1.1})),
          (1.7, merge(dug, {"rubble@s": 0.9})), (1.98, merge(dug, {"rubble@s": 1.2})),
          (2.14, {"turn@p": (0, 10, 0), "rubble@s": 1.5, "arm_r": (-130, 0, 48), "arm_l": (-130, 0, -48),
                  "head": (-24, 0, 0), "jaw": (36, 0, 0), "turn": (-14, 0, 0)}),
          (2.34, {"turn@p": (0, 18, 0), "rubble@s": 1.3, "arm_r": (-120, 0, 30), "arm_l": (-120, 0, -30),
                  "head": (-10, 0, 0), "jaw": (30, 0, 0), "leg_r": (20, 0, 0), "leg_l": (20, 0, 0)}),
          (2.55, {"turn@p": (0, -3, 0), "rubble@s": 0.8, "body": (10, 0, 0)}),
          (3.0, {"rubble@s": 0.0})]
seq(burrow, frames)
burrow.cues.append({"at": 2.1, "name": "clang", "x": 0, "y": 0, "z": 1.0})

# it drums the ground, then stops dead to listen
drum = R.anim("drum", 3.2)
frames = [(0.0, {})]
for n in range(8):
    t = 0.2 + n * 0.13
    up_r = n % 2 == 0
    frames.append((t, {"body": (14, 0, 6 if up_r else -6), "body@p": (0, -2, 0), "head": (10, 0, 0),
                       "arm_r": (-82 if up_r else -16, 0, 6), "arm_l": (-16 if up_r else -82, 0, -6)}))
listen = {"body": (-14, 0, 0), "body@p": (0, 3, 0), "head": (-18, 34, 14), "arm_r": (-34, -16, 0),
          "arm_l": (-34, 16, 0), "jaw": (0, 0, 0)}
frames += [(1.4, listen), (1.7, merge(listen, {"head": (-18, 40, 16)})), (2.0, merge(listen, {"head": (-18, -36, -15)})),
           (2.4, merge(listen, {"head": (-16, -30, -12)})),
           (2.65, {"body": (8, 0, 0), "head": (10, 0, 0), "jaw": (24, 0, 0)}), (3.2, {})]
seq(drum, frames, "linear")

dig = R.anim("dig", 0.8, loop="hold")
seq(dig, [
    (0.0, {"rubble@s": 0.6}),
    (0.25, {"turn": (30, 0, 0), "turn@p": (0, -8, 0), "arm_r": (-96, 0, 10), "arm_l": (-30, 0, 0), "rubble@s": 1.0}),
    (0.45, {"turn": (48, 0, 0), "turn@p": (0, -28, 0), "arm_r": (-30, 0, 0), "arm_l": (-96, 0, -10), "rubble@s": 1.1}),
    (0.8, merge(dug, {"rubble@s": 1.0})),
])

peek = R.anim("peek", 2.4, loop="hold")
out = {"turn@p": (0, -17, 0), "arm_r": (-64, -20, 26), "arm_l": (-64, 20, -26), "hand_r": (58, 0, 0),
       "hand_l": (58, 0, 0), "rubble@s": 1.1}
seq(peek, [
    (0.0, merge(SUNK, {"rubble@s": 1.0})),
    (0.22, merge(out, {"turn@p": (0, -8, 0), "head": (-18, 0, 0), "jaw": (22, 0, 0)})),
    (0.4, out),
    (0.8, merge(out, {"head": (0, 34, 6)})),
    (1.25, merge(out, {"head": (4, -34, -6)})),
    (1.65, merge(out, {"head": (-14, 0, 0), "jaw": (30, 0, 0), "turn@p": (0, -13, 0)})),
    (1.95, merge(out, {"head": (14, 0, 0), "body": (8, 0, 0)})),
    (2.4, out),
])

channel = R.anim("channel", 0.8, loop="loop")
for n, t in enumerate((0.0, 0.2, 0.4, 0.6, 0.8)):
    for bone, chan, value in (("turn", "position", (0, -64, 0)), ("turn", "rotation", (44, 0, 0)),
                              ("rubble", "scale", (1.15, 1.3, 1.15) if n % 2 else (0.95, 0.8, 0.95)),
                              ("rubble", "rotation", (0, n * 11, 0))):
        channel.key(bone, chan, t, value)

blast = R.anim("blast", 1.5)
reared = {"body": (-22, 0, 0), "body@p": (0, 8, 0), "head": (-22, 0, 0), "jaw": (40, 0, 0), "arm_r": (-150, 0, 22),
          "arm_l": (-150, 0, -22), "rubble@s": 0.0}
seq(blast, [
    (0.0, {"rubble@s": 0.0}), (0.65, reared), (0.86, merge(reared, {"arm_r": (-162, 0, 24), "arm_l": (-162, 0, -24),
                                                                     "body": (-28, 0, 0)})),
    (1.0, {"body": (24, 0, 0), "body@p": (0, -5, 0), "head": (10, 0, 0), "jaw": (30, 0, 0), "arm_r": (-16, 0, 6),
           "arm_l": (-16, 0, -6), "rubble@s": 1.6}),
    (1.5, {"rubble@s": 0.0}),
])
blast.cues.append({"at": 1.0, "name": "clang", "x": 0, "y": 0, "z": 1.2})

# flat on its back with its feet going
stunned = R.anim("stunned", 1.6, loop="loop")
back = {"turn": (-78, 0, 0), "turn@p": (0, 27, 8), "head": (18, 0, 0), "jaw": (26, 0, 0), "rubble@s": 0.0}
seq(stunned, [
    (0.0, merge(back, {"arm_r": (-30, 0, 62), "arm_l": (-70, 0, -62), "leg_r": (-44, 0, 0), "leg_l": (10, 0, 0),
                       "head": (18, 16, 0)})),
    (0.4, merge(back, {"arm_r": (-52, 0, 70), "arm_l": (-48, 0, -54), "leg_r": (-10, 0, 0), "leg_l": (-40, 0, 0),
                       "head": (22, 0, 8)})),
    (0.8, merge(back, {"arm_r": (-72, 0, 58), "arm_l": (-30, 0, -66), "leg_r": (12, 0, 0), "leg_l": (-48, 0, 0),
                       "head": (18, -16, 0)})),
    (1.2, merge(back, {"arm_r": (-48, 0, 52), "arm_l": (-52, 0, -70), "leg_r": (-34, 0, 0), "leg_l": (-6, 0, 0),
                       "head": (22, 0, -8)})),
    (1.6, merge(back, {"arm_r": (-30, 0, 62), "arm_l": (-70, 0, -62), "leg_r": (-44, 0, 0), "leg_l": (10, 0, 0),
                       "head": (18, 16, 0)})),
])

death = R.anim("death", 2.2, loop="hold")
flat = {"turn": (0, 0, 84), "turn@p": (10, 16, 0), "head": (20, 12, 16), "jaw": (30, 0, 0), "arm_r": (-24, 0, -20),
        "arm_l": (-10, 30, 90), "leg_r": (-20, 0, -14), "leg_l": (24, 0, 0), "rubble@s": 0.0}
seq(death, [
    (0.0, {"rubble@s": 0.0}),
    (0.4, {"body": (-20, 0, 0), "head": (-24, 0, 0), "jaw": (40, 0, 0), "arm_r": (-130, 0, 30),
           "arm_l": (-130, 0, -30), "turn@p": (0, 5, 0)}),
    (0.9, {"turn": (0, 0, -12), "body": (14, 0, 0), "head": (20, 0, 0), "arm_r": (-30, 0, 0), "arm_l": (-30, 0, 0)}),
    (1.45, flat),
    (1.65, merge(flat, {"turn@p": (10, 19, 0), "turn": (0, 0, 78)})),
    (1.85, flat),
    (2.2, flat),
])
death.cues.append({"at": 1.45, "name": "clang", "x": 0, "y": 0.3, "z": 0})

R.hide_unused(("rubble",))

SHOTS = {"spawn": [0.0, 0.55, 0.95, 1.6], "idle": [0, 0.6, 1.2], "walk": [0, 0.25, 0.5],
         "swipe": [0.45, 0.88, 1.04, 1.48, 1.64], "burrow": [0.3, 0.6, 1.2, 2.14, 2.34, 2.55],
         "drum": [0.2, 0.33, 1.4, 2.0], "dig": [0.0, 0.25, 0.45, 0.8], "peek": [0.22, 0.8, 1.65, 1.95],
         "channel": [0, 0.2], "blast": [0.65, 1.0], "stunned": [0, 0.8], "death": [0.4, 0.9, 1.45, 2.2]}

if __name__ == "__main__":
    finish(R, (5, 5, 1.5), SHOTS, (0, 28, -6), 40, yaw=34, pitch=18)
