#!/usr/bin/env python3
"""The Pale Ray: a great pale manta that swims through the moonlit air, trailing a barbed tail (cc_bm_ray).

Front is -Z, the model's right is +X. The body floats about 2.75 blocks up, wings about 9 blocks across.
Times match PaleRay.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "bluemoon"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_bm_kit import (SIDES, TAU, ball, bob, finish, hitbox_and_shadow, moved, new_rig, seg,  # noqa: E402
                           seq, side_box, smooth, wave)

R = new_rig("cc_bm_ray")

# ---------------------------------------------------------------- the body
R.bone("body", (0, 44, 0), "turn")
R.box("body", (-12, 40.5, -22), (12, 48.5, 18), "bm_pale")
R.box("body", (-9, 39, -25), (9, 49.5, 14), "bm_pale")
R.box("body", (-10.5, 38, -18), (10.5, 41, 14), "bm_pearl")
R.box("body", (-6, 49, -16), (6, 52, 12), "bm_silver")
R.box("body", (-3, 51.5, -10), (3, 54, 8), "bm_silver_dark")
R.box("body", (-7, 41.5, 17), (7, 47.5, 24), "bm_pale")
# a crescent burning on its back
for x0, z0, x1, z1 in ((-4.5, -6, -1.5, 5), (-2, -9, 4, -6), (-2, 5, 4, 8), (2.5, -10, 5, -8), (2.5, 7, 5, 9)):
    R.box("body", (x0, 53.6, z0), (x1, 55, z1), "bm_moon_violet")
# mouth and gill slits beneath
R.box("body", (-7, 37.5, -23), (7, 39, -19), "bm_void")
for s in (-1, 1):
    for k in range(3):
        R.box("body", (s * 2.5, 37.6, -12 + 5 * k), (s * 8, 38.4, -10.4 + 5 * k), "bm_dusk_dark")

R.bone("head", (0, 44, -22), "body")
R.box("head", (-9.5, 40, -30), (9.5, 49, -23), "bm_pale")
R.box("head", (-7.5, 41, -32.5), (7.5, 47, -29), "bm_silver")
for s, side in SIDES:
    side_box(R, "head", s, 9, 12.4, 43.5, 48.5, -29, -24, "bm_dusk_dark")
    side_box(R, "head", s, 12, 13.2, 44.5, 47.5, -28.4, -25.2, "bm_glow_violet")
    horn = "horn_" + side
    R.bone(horn, (7 * s, 44, -30), "head", rotation=(0, -10 * s, 0))
    side_box(R, horn, s, 5, 10, 41.5, 45.5, -41, -30, "bm_pale")
    side_box(R, horn, s, 4.4, 8.4, 40.5, 44.5, -46, -40, "bm_silver", rot=("y", 22.5 * s), origin=(7 * s, 43, -41))
    side_box(R, horn, s, 2.6, 5.4, 41, 43.6, -49.5, -44.5, "bm_glow_white", rot=("y", 45 * s),
             origin=(5.4 * s, 42, -45))

# ---------------------------------------------------------------- wings, three lengths each
for s, side in SIDES:
    a, b, c = "wing_" + side, "wing2_" + side, "wing3_" + side
    R.bone(a, (11 * s, 44, 0), "body")
    side_box(R, a, s, 10.5, 30, 43.6, 47, -17, 17, "bm_pale")
    side_box(R, a, s, 10.5, 30, 41.6, 43.8, -15.5, 16, "bm_pearl")
    side_box(R, a, s, 10.5, 30, 42.8, 46.2, -20, -16.5, "bm_dusk")
    side_box(R, a, s, 14, 24, 46.6, 47.8, -6, 1, "bm_amethyst", rot=("y", 45), origin=(19 * s, 47, -2.5))
    side_box(R, a, s, 22, 27, 46.7, 47.7, 8, 13, "bm_glow_violet", rot=("y", 45), origin=(24.5 * s, 47, 10.5))
    R.bone(b, (30 * s, 44, 0), a)
    side_box(R, b, s, 29.6, 48, 43.8, 46.4, -10, 18, "bm_pale")
    side_box(R, b, s, 29.6, 48, 42.2, 43.9, -9, 17, "bm_pearl")
    side_box(R, b, s, 29.6, 47, 43, 45.8, -13.5, -9.5, "bm_dusk")
    side_box(R, b, s, 34, 38, 46.1, 47.2, 4, 8, "bm_glow_violet", rot=("y", 45), origin=(36 * s, 46.6, 6))
    side_box(R, b, s, 41, 44, 46.1, 47, -3, 0, "bm_glow", rot=("y", 45), origin=(42.5 * s, 46.5, -1.5))
    R.bone(c, (48 * s, 44, 2), b)
    side_box(R, c, s, 47.6, 60, 43.8, 46, -2, 18, "bm_pale")
    side_box(R, c, s, 59, 68, 44, 45.8, 6, 19, "bm_dusk")
    side_box(R, c, s, 66, 74, 44.2, 45.6, 13, 21, "bm_dusk_dark")
    side_box(R, c, s, 47.6, 58, 43.2, 45.4, -5, -1.5, "bm_dusk")
    side_box(R, c, s, 71, 76, 44.4, 45.4, 18, 24, "bm_glow_violet")

# ---------------------------------------------------------------- tail and barb
R.bone("tail", (0, 44, 20), "body")
R.box("tail", (-3.8, 41.6, 20), (3.8, 46.8, 39), "bm_pale")
R.box("tail", (-1, 46.5, 24), (1, 50, 30), "bm_dusk", rot=("x", -22.5), origin=(0, 47, 27))
R.bone("tail2", (0, 44, 38), "tail")
R.box("tail2", (-2.8, 42, 37.6), (2.8, 46, 57), "bm_silver")
R.bone("tail3", (0, 44, 56), "tail2")
R.box("tail3", (-2, 42.4, 55.6), (2, 45.6, 75), "bm_pale")
R.bone("tail4", (0, 44, 74), "tail3")
R.box("tail4", (-1.4, 42.8, 73.6), (1.4, 45.2, 90), "bm_dusk")
R.box("tail4", (-3.6, 43.2, 86), (3.6, 44.8, 90), "bm_ivory")
R.box("tail4", (-1.8, 42.4, 89), (1.8, 45.6, 96), "bm_ivory")
R.box("tail4", (-0.8, 43.2, 95.6), (0.8, 44.8, 101), "bm_glow_violet")

hitbox_and_shadow(R, 40, 56, 44, 48)


# ---------------------------------------------------------------- animations
def wings(a1=0.0, a2=None, a3=None, sweep=0.0):
    """Both wings: positive lifts the tips; sweep turns them back."""
    a2 = a1 if a2 is None else a2
    a3 = a2 if a3 is None else a3
    out = {}
    for s, side in SIDES:
        out["wing_" + side] = (0, sweep * s, a1 * s)
        out["wing2_" + side] = (0, 0, a2 * s)
        out["wing3_" + side] = (0, 0, a3 * s)
    return out


def tail(a1=0.0, a2=None, a3=None, a4=None, yaw=0.0):
    """The tail: positive lifts it."""
    a2 = a1 if a2 is None else a2
    a3 = a2 if a3 is None else a3
    a4 = a3 if a4 is None else a4
    return {"tail": (a1, yaw, 0), "tail2": (a2, yaw, 0), "tail3": (a3, yaw, 0), "tail4": (a4, yaw, 0)}


def swim(a, rate, amp, base=0.0):
    """A wave running out along each wing."""
    for s, side in SIDES:
        for i, (bone, k) in enumerate((("wing_", 0.7), ("wing2_", 1.0), ("wing3_", 1.25))):
            wave(a, bone + side, (0, 0, amp * k * s), rate=rate, phase=-0.13 * i, base=(0, 0, base * s * (1 - i * 0.3)),
                 dt=0.08)


def sway(a, rate, side_amp, lift_amp=0.0, base=0.0):
    for i, bone in enumerate(("tail", "tail2", "tail3", "tail4")):
        wave(a, bone, (lift_amp, side_amp, 0), rate=rate, phase=-0.14 * i, base=(base, 0, 0), dt=0.08)


idle = R.anim("idle", 2.4, loop="loop", override=False)
swim(idle, 1, 13)
bob(idle, "body", 3.0, rate=1, phase=0.25)
sway(idle, 1, 7, 3)
wave(idle, "head", (3, 0, 0), rate=1, phase=0.5)
for s, side in SIDES:
    wave(idle, "horn_" + side, (8, 8 * s, 0), rate=1, phase=0.2)

walk = R.anim("walk", 1.2, loop="loop", override=False)
swim(walk, 1, 24)
bob(walk, "body", 4.0, rate=1, phase=0.25)
wave(walk, "body", (5, 0, 0), rate=1)
sway(walk, 1, 9, 6)

spawn = R.anim("spawn", 2.0)
seq(spawn, [
    (0.0, dict({"body@p": moved(0, -74, 0), "body": (-44, 0, 0)}, **wings(-58, -20, -12), **tail(-10))),
    (0.8, dict({"body@p": moved(0, -16, 0), "body": (-40, 0, 0)}, **wings(-40, -30, -20), **tail(-6))),
    (1.3, dict({"body@p": moved(0, 10, 0), "body": (6, 0, 0)}, **wings(36, 16, 10), **tail(12))),
    (1.65, dict({"body@p": moved(0, -3, 0)}, **wings(-18, -12, -10), **tail(-4))),
    (2.0, {}),
])

# Swoop: rears, then dives and skims along at head height from 1.3 to 2.1
swoop = R.anim("swoop", 3.0)
low = dict({"body@p": moved(0, -22, 0), "body": (6, 0, 0), "head": (6, 0, 0)}, **wings(8, 4, 2, 8), **tail(10, 4, 2, 0))
seq(swoop, [
    (0.0, {}),
    (0.6, dict({"body@p": moved(0, 8, 0), "body": (-22, 0, 0)}, **wings(34, 14, 10), **tail(-14))),
    (1.0, dict({"body@p": moved(0, 6, 0), "body": (20, 0, 0)}, **wings(-30, -18, -14), **tail(8))),
    (1.3, low),
    (1.7, dict(low, **wings(13, 7, 4, 10))),
    (2.1, low),
    (2.5, dict({"body@p": moved(0, 4, 0), "body": (-20, 0, 0)}, **wings(-28, -16, -10), **tail(-10))),
    (3.0, {}),
])

# Lash: the tail drops to the floor and the whole ray turns once, from 1.2 to 3.2
lash = R.anim("lash", 3.6)
dropped = {"tail": (-27, 0, 0), "tail2": (-1, 0, 0), "tail3": (0, 0, 0), "tail4": (1, 0, 0)}
seq(lash, [
    (0.0, {}),
    (0.7, dict({"body@p": moved(0, 5, 0), "body": (10, 0, 0)}, **wings(30, 14, 8), **tail(16, 8, 6, 4))),
    (1.2, dict({"body@p": moved(0, -8, 0)}, **wings(16, 10, 6), **dropped)),
    (2.2, dict({"body@p": moved(0, -8, 0)}, **wings(22, 16, 12), **dropped)),
    (3.2, dict({"body@p": moved(0, -8, 0)}, **wings(16, 10, 6), **dropped)),
    (3.6, {}),
])


def turning(t):
    return (0, 360 * min(1.0, max(0.0, (t - 1.2) / 2.0)), 0)


lash.bake("turn", "rotation", turning, dt=0.05)

# Sting: the tail comes over the top and stabs the floor in front at 1.5
sting = R.anim("sting", 3.0)
stab = dict({"body@p": moved(0, -14, 0), "body": (20, 0, 0), "head": (-10, 0, 0)}, **wings(26, 14, 10, -8),
            **tail(150, 30, 20, 10))
seq(sting, [
    (0.0, {}),
    (0.9, dict({"body@p": moved(0, 6, 0), "body": (-12, 0, 0)}, **wings(-16, -8, -6), **tail(56, 36, 30, 22))),
    (1.25, dict({"body@p": moved(0, 8, 0), "body": (-18, 0, 0)}, **wings(-26, -14, -10), **tail(82, 34, 30, 24))),
    (1.5, stab),
    (2.2, dict(stab, **{"body": (17, 0, 0)})),
    (3.0, {}),
])

channel = R.anim("channel", 1.6, loop="loop")
swim(channel, 2, 9, base=26)
bob(channel, "body", 2.0, rate=2)
wave(channel, "body", (4, 8, 0), rate=1)
sway(channel, 2, 8, 0, base=10)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, dict({}, **wings(14))),
    (0.7, dict({"body@p": moved(0, 10, 0), "body": (-24, 0, 0)}, **wings(52, 26, 18), **tail(-20))),
    (1.0, dict({"body@p": moved(0, -14, 0), "body": (10, 0, 0)}, **wings(-38, -22, -16), **tail(24, 12, 8, 6))),
    (1.5, {}),
])

stunned = R.anim("stunned", 2.0, loop="loop")
flat = dict({"body@p": moved(0, -34, 0), "body": (2, 0, 6), "head": (10, 0, 0)}, **wings(-9, 1, 2), **tail(-9, 1, 0, 1))
flat["wing_l"] = (0, 0, 5)
seq(stunned, [
    (0.0, flat),
    (0.5, dict(flat, **{"wing3_r": (0, 0, 14), "tail3": (8, 10, 0), "body": (2, 3, 6)})),
    (1.0, flat),
    (1.5, dict(flat, **{"wing3_l": (0, 0, -16), "tail3": (6, -10, 0), "body": (2, -3, 6)})),
    (2.0, flat),
])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, {}),
    (0.45, dict({"body@p": moved(0, 9, 0), "body": (-28, 0, 0)}, **wings(46, 30, 22), **tail(30, 20, 14, 10))),
    (1.2, dict({"body@p": moved(0, -28, 0), "body": (10, 0, 24)}, **wings(24, 30, 26), **tail(8))),
    (1.6, dict({"body@p": moved(0, -36, 0), "body": (0, 0, 8)}, **wings(-10, 0, 4), **tail(-12, 0, 0, 0))),
    (2.2, dict({"body@p": moved(0, -36, 0), "body": (0, 0, 8)}, **wings(-11, 1, 3), **tail(-12, 0, 0, 1))),
])

SHOTS = {"spawn": [0, 0.8, 1.3, 1.65, 2.0], "idle": [0, 0.6, 1.2, 1.8], "walk": [0, 0.3, 0.6, 0.9],
         "swoop": [0.6, 1.0, 1.3, 1.7, 2.5], "lash": [0.7, 1.2, 1.7, 2.2, 2.7], "sting": [0.9, 1.25, 1.5, 2.2],
         "channel": [0, 0.4, 0.8], "blast": [0.7, 1.0, 1.25], "stunned": [0, 0.5, 1.5], "death": [0.45, 1.2, 1.6, 2.2]}

if __name__ == "__main__":
    finish(R, (11, 6, 2), SHOTS, (0, 34, 10), 80, yaw=42, pitch=20)
