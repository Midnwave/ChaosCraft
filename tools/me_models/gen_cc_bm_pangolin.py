#!/usr/bin/env python3
"""The Crater Pangolin: a burrowing beast in overlapping moon-silver plates that curls into a rolling drum
(cc_bm_pangolin).

Front is -Z, the model's right is +X. About 2.5 blocks tall and 6 long. Times match CraterPangolin.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "bluemoon"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_bm_kit import (SIDES, TAU, ball, bob, finish, gait, hitbox_and_shadow, moved, new_rig,  # noqa: E402
                           seg, seq, side_box, smooth, wave)

R = new_rig("cc_bm_pangolin")

# ---------------------------------------------------------------- the body under its plates
R.bone("body", (0, 20, 4), "turn")
R.box("body", (-13, 11, -13), (13, 29, 20), "bm_hide_dark")
R.box("body", (-11, 9, -11), (11, 31, 18), "bm_hide_dark")
R.box("body", (-10, 8.5, -12), (10, 12, 17), "bm_hide_pale")
# flank plates, overlapping like shingles
for s, side in SIDES:
    for i in range(5):
        z = -13 + 6.6 * i
        side_box(R, "body", s, 12.5 + 0.05 * i, 15.5 + 0.1 * i, 16 - (i % 2), 27, z, z + 8.6,
                 "bm_scale" if i % 2 else "bm_scale_dark", rot=("x", 22.5))
        side_box(R, "body", s, 11.8, 14.2 + 0.1 * i, 11.5 - (i % 2) * 0.4, 18.5, z + 2, z + 9.4, "bm_scale_dark",
                 rot=("x", 22.5))
# back plates on their own bones, so they can bristle
for i in range(6):
    z = -14 + 6.2 * i
    name = "plate%d" % (i + 1)
    high = 30 + (3 if 1 <= i <= 3 else 1 if i == 4 else 0)
    R.bone(name, (0, high - 1, z), "body")
    R.box(name, (-9.5 - 0.1 * i, high - 2, z - 0.5), (9.5 + 0.1 * i, high + 1.6 + 0.05 * i, z + 9), "bm_scale",
          rot=("x", 22.5), origin=(0, high, z))
    R.box(name, (-13 - 0.05 * i, high - 5, z + 0.5), (-7, high - 0.8, z + 8), "bm_scale_dark", rot=("z", 45),
          origin=(-9.5, high - 3, z + 4))
    R.box(name, (7, high - 5, z + 0.5), (13 + 0.05 * i, high - 0.8, z + 8), "bm_scale_dark", rot=("z", -45),
          origin=(9.5, high - 3, z + 4))
    R.box(name, (-2, high + 0.6, z + 4), (2, high + 3.4, z + 8), "bm_glow_violet" if i % 2 else "bm_silver",
          rot=("x", 22.5), origin=(0, high + 1, z + 4))
for x, y, z, s in ((-6, 33.5, -3, 3.6), (5, 34.5, 6, 3), (7, 32.5, -9, 2.4), (-8, 32, 13, 2.8)):
    R.cbox("body", (x, y, z), (s, s, s), "bm_rock", rot=("y", 45))

# ---------------------------------------------------------------- head and snout
R.bone("head", (0, 19, -13), "body")
R.box("head", (-7.5, 13, -26), (7.5, 26, -13), "bm_hide")
R.box("head", (-6.5, 25, -25), (6.5, 28.5, -14), "bm_scale_dark")
R.box("head", (-8, 21, -23), (8, 25.6, -15), "bm_scale")
R.box("head", (-5, 12, -34), (5, 21, -25.5), "bm_hide")
R.box("head", (-3.5, 11.6, -41), (3.5, 17.6, -33.5), "bm_hide_pale")
R.box("head", (-4, 20.6, -35), (4, 22.4, -26), "bm_scale")
R.box("head", (-2.4, 13, -43.5), (2.4, 17, -40.5), "bm_void")
for s, side in SIDES:
    side_box(R, "head", s, 6.8, 8.2, 18.4, 21.4, -24.6, -21.6, "bm_glow_gold")
    side_box(R, "head", s, 8, 8.5, 19, 20.8, -23.6, -22.6, "bm_void")
    ear = "ear_" + side
    R.bone(ear, (5.5 * s, 25, -16), "head")
    side_box(R, ear, s, 5, 8.4, 25, 31, -17, -14.6, "bm_hide_dark", rot=("z", -22.5 * s), origin=(6 * s, 25, -16))
R.bone("tongue", (0, 12, -36), "head")
R.box("tongue", (-1, 11.2, -52), (1, 12.4, -40), "bm_glow_red")

# ---------------------------------------------------------------- legs
for s, side in SIDES:
    for kind, z in (("leg", -8), ("hind", 13)):
        a, b = kind + "_" + side, kind + "2_" + side
        R.bone(a, (11 * s, 16, z), "body")
        side_box(R, a, s, 9.5, 17.5, 7, 19, z - 5, z + 5, "bm_hide")
        side_box(R, a, s, 16, 18.6, 10, 18, z - 4, z + 4, "bm_scale_dark")
        R.bone(b, (13 * s, 8, z), a)
        side_box(R, b, s, 10, 17, 0.5, 9, z - 4.6, z + 3.6, "bm_hide_dark")
        side_box(R, b, s, 9.5, 17.5, 0, 3.5, z - 7, z + 3, "bm_hide")
        for k in range(3):
            x = 10 + 2.7 * k
            side_box(R, b, s, x, x + 1.8, 0.2, 2.6, z - (13 if kind == "leg" else 10), z - 6.8, "bm_ivory")

# ---------------------------------------------------------------- the heavy tail
R.bone("tail", (0, 19, 20), "body")
R.box("tail", (-9, 11, 19), (9, 25, 34), "bm_hide_dark")
for i, (z, w, top) in enumerate(((20, 10.5, 26), (26.5, 9.6, 25))):
    R.box("tail", (-w, top - 4, z), (w, top + 1, z + 9), "bm_scale" if i % 2 else "bm_scale_dark", rot=("x", 22.5),
          origin=(0, top, z))
R.bone("tail2", (0, 16, 34), "tail")
R.box("tail2", (-7, 9, 33.5), (7, 21, 48), "bm_hide_dark")
for i, (z, w, top) in enumerate(((34, 8.4, 22.4), (40.5, 7.6, 21))):
    R.box("tail2", (-w, top - 4, z), (w, top + 1, z + 9), "bm_scale" if i % 2 else "bm_scale_dark", rot=("x", 22.5),
          origin=(0, top, z))
R.bone("tail3", (0, 14, 48), "tail2")
R.box("tail3", (-4.6, 8, 47.5), (4.6, 17, 60), "bm_hide_dark")
R.box("tail3", (-5.6, 14, 49), (5.6, 18.4, 58), "bm_scale", rot=("x", 22.5), origin=(0, 17, 49))
R.box("tail3", (-2.6, 9, 59), (2.6, 14, 68), "bm_scale_dark")
R.box("tail3", (-1.2, 10, 67), (1.2, 12.6, 73), "bm_glow_violet")

# ---------------------------------------------------------------- the curled drum, hidden until it rolls
CY = 21
R.bone("drum", (0, CY, 2), "turn")
for k, deg in enumerate((0, 22.5, 45, -22.5)):
    rot = ("x", deg) if deg else None
    w = 14 - 0.25 * k
    R.box("drum", (-w, CY - 20, -6), (w, CY + 20, 10), "bm_scale_dark", rot=rot, origin=(0, CY, 2))
    R.box("drum", (-w + 0.1, CY - 8, -18), (w - 0.1, CY + 8, 22), "bm_scale_dark", rot=rot, origin=(0, CY, 2))
for k in range(8):
    a = TAU * k / 8
    y, z = CY + 20.6 * math.cos(a), 2 + 20.6 * math.sin(a)
    deg = (k % 2) * 45
    tall, long = (3.4, 13) if k % 4 == 0 else (13, 3.4) if k % 4 == 2 else (3.4, 13)
    if deg:
        tilt = 45 if k in (1, 5) else -45
        R.box("drum", (-11, y - 1.7, z - 6.5), (11, y + 1.7, z + 6.5), "bm_scale", rot=("x", tilt),
              origin=(0, y, z))
    else:
        R.cbox("drum", (0, y, z), (23, tall, long), "bm_scale")
for s, side in SIDES:
    R.box("drum", (13 * s, CY - 11, -9), (16.4 * s, CY + 11, 13), "bm_scale", rot=("x", 45), origin=(14 * s, CY, 2))
    R.box("drum", (16 * s, CY - 6, -4), (18 * s, CY + 6, 8), "bm_scale_dark")
    R.box("drum", (17.6 * s, CY - 2.5, -0.5), (18.8 * s, CY + 2.5, 4.5), "bm_glow_violet", rot=("x", 45),
          origin=(18 * s, CY, 2))

hitbox_and_shadow(R, 30, 40, 26, 44)


# ---------------------------------------------------------------- animations
def legs(front, back=None, fore=None, rear=None):
    """Both sides alike: upper and lower of the front pair, then of the back pair."""
    out = {}
    for s, side in SIDES:
        out["leg_" + side] = (front, 0, 0)
        out["leg2_" + side] = (front * -0.4 if fore is None else fore, 0, 0)
        out["hind_" + side] = (front * -0.5 if back is None else back, 0, 0)
        out["hind2_" + side] = (0 if rear is None else rear, 0, 0)
    return out


def plates(lift):
    return {"plate%d" % (i + 1): (-lift * (1 - 0.06 * i), 0, 0) for i in range(6)}


def tail(x, y=0.0):
    return {"tail": (x, y, 0), "tail2": (x * 0.8, y, 0), "tail3": (x * 0.7, y, 0)}


def curl(a, shut, open_at=None):
    """Swaps the beast for the drum at one moment and back at another."""
    for bone, before, during in (("body", 1, 0), ("drum", 0, 1)):
        a.key(bone, "scale", 0, (before,) * 3, "linear")
        a.key(bone, "scale", shut - 0.16, (before,) * 3, "linear")
        a.key(bone, "scale", shut, (during,) * 3, "linear")
        if open_at is not None:
            a.key(bone, "scale", open_at - 0.16, (during,) * 3, "linear")
            a.key(bone, "scale", open_at, (before,) * 3, "linear")
            a.key(bone, "scale", a.length, (before,) * 3, "linear")


idle = R.anim("idle", 2.4, loop="loop", override=False)
wave(idle, "head", (7, 9, 0), rate=1)
wave(idle, "tongue", (4, 0, 0), rate=3)
wave(idle, "body", (1.5, 0, 0), rate=1, phase=0.2)
bob(idle, "body", 0.8, rate=1)
for i in range(6):
    wave(idle, "plate%d" % (i + 1), (3.5, 0, 0), rate=1, phase=-0.09 * i)
for i, bone in enumerate(("tail", "tail2", "tail3")):
    wave(idle, bone, (2, 8, 0), rate=1, phase=-0.15 * i)
for s, side in SIDES:
    wave(idle, "ear_" + side, (8, 0, 0), rate=2, phase=0.2 * s)

walk = R.anim("walk", 1.2, loop="loop", override=False)
gait(walk, [("leg_r", "leg2_r", 0.0), ("leg_l", "leg2_l", 0.5), ("hind_r", "hind2_r", 0.5),
            ("hind_l", "hind2_l", 0.0)], swing=28, knee=34)
bob(walk, "body", 1.6, rate=2)
wave(walk, "body", (0, 5, 3), rate=1)
wave(walk, "head", (5, -7, 0), rate=2)
for i, bone in enumerate(("tail", "tail2", "tail3")):
    wave(walk, bone, (3, 12, 0), rate=1, phase=-0.18 * i)

spawn = R.anim("spawn", 2.0)
seq(spawn, [
    (0.0, dict({"body@p": moved(0, -48, 0), "body": (-44, 0, 0), "head": (-10, 0, 0)}, **legs(-50, 20))),
    (0.7, dict({"body@p": moved(0, -20, 0), "body": (-34, 0, 0), "head": (-16, 0, 0)}, **legs(-80, 30))),
    (1.0, dict({"body@p": moved(0, -10, 0), "body": (-28, 0, 0), "head": (-10, 0, 0)}, **legs(-10, 20))),
    (1.35, dict({"body@p": moved(0, 5, 0), "body": (6, 0, 0), "head": (-20, 0, 0)}, **dict(legs(-20), **plates(46)))),
    (1.65, dict({"head": (-6, 18, 0)}, **plates(12))),
    (2.0, {}),
])

# Roll: it tucks in by 0.9, then the drum grinds forward from 1.3 to 2.3
roll = R.anim("roll", 3.0)
seq(roll, [
    (0.0, {}),
    (0.5, dict({"body": (14, 0, 0), "head": (34, 0, 0), "body@p": moved(0, -5, 0)}, **dict(legs(30, -30), **tail(-26)))),
    (0.85, dict({"body": (34, 0, 0), "head": (70, 0, 0), "body@p": moved(0, -6, 0)}, **dict(legs(60, -60), **tail(-60)))),
    (2.5, dict({"body": (30, 0, 0), "head": (64, 0, 0), "body@p": moved(0, -6, 0)}, **dict(legs(56, -56), **tail(-55)))),
    (2.75, dict({"body": (-8, 0, 0), "head": (-16, 0, 0)}, **plates(20))),
    (3.0, {}),
])
curl(roll, 0.9, 2.55)


def rolling(t):
    wind = -40 * math.sin(math.pi * seg(t, 0.9, 1.3))
    return (wind + 940 * seg(t, 1.3, 2.4), 0, 0)


roll.bake("drum", "rotation", rolling, dt=0.05)

# Dig: rears, drives both claws into the ground at 1.2, and the crust erupts at 1.9
dig = R.anim("dig", 2.8)
seq(dig, [
    (0.0, {}),
    (0.75, dict({"body": (-30, 0, 0), "head": (6, 0, 0), "body@p": moved(0, 3, 0)},
                **dict(legs(-95, 24, -20), **dict(tail(10), **plates(18))))),
    (1.2, dict({"body": (18, 0, 0), "head": (24, 0, 0), "body@p": moved(0, -4, 0)},
               **dict(legs(-30, -10, 10), **tail(-12)))),
    (1.45, dict({"body": (16, 6, 0), "head": (26, -8, 0), "body@p": moved(0, -4, 0)},
                **{"leg_r": (-55, 0, 0), "leg2_r": (-10, 0, 0), "leg_l": (10, 0, 0), "leg2_l": (40, 0, 0)})),
    (1.65, dict({"body": (16, -6, 0), "head": (26, 8, 0), "body@p": moved(0, -4, 0)},
                **{"leg_l": (-55, 0, 0), "leg2_l": (-10, 0, 0), "leg_r": (10, 0, 0), "leg2_r": (40, 0, 0)})),
    (1.9, dict({"body": (26, 0, 0), "head": (30, 0, 0), "body@p": moved(0, -6, 0)},
               **dict(legs(-40, -20), **dict(tail(24), **plates(34))))),
    (2.3, {"body": (8, 0, 0), "head": (-12, 0, 0)}),
    (2.8, {}),
])

# Bristle: the plates stand on end and loose their edges at 1.3 and again at 2.0
bristle = R.anim("bristle", 2.8)
hunch = dict({"body": (10, 0, 0), "head": (40, 0, 0), "body@p": moved(0, -6, 0)},
             **dict(legs(26, -26), **tail(-16)))
shot = dict({"body": (-8, 0, 0), "body@s": (1.12, 1.1, 1.06), "head": (-16, 0, 0), "body@p": moved(0, 2, 0)},
            **dict(legs(-14, 14), **dict(tail(20), **plates(62))))
seq(bristle, [
    (0.0, {}),
    (0.6, hunch),
    (1.1, dict(hunch, **{"body": (12, 0, 4), "body@p": moved(0, -7, 0)})),
    (1.3, shot),
    (1.65, dict(hunch, **plates(16))),
    (2.0, dict(shot, **{"body": (-8, 14, 0)})),
    (2.35, dict({"head": (10, 0, 0)}, **plates(14))),
    (2.8, {}),
])

# Leap: curls at 0.4, sails as a drum and unrolls where it lands at 1.6
leap = R.anim("leap", 2.2)
seq(leap, [
    (0.0, {}),
    (0.25, dict({"body": (20, 0, 0), "head": (40, 0, 0), "body@p": moved(0, -7, 0)}, **dict(legs(50, -50), **tail(-40)))),
    (1.7, dict({"body": (28, 0, 0), "head": (60, 0, 0), "body@p": moved(0, -6, 0)}, **dict(legs(56, -56), **tail(-55)))),
    (1.95, dict({"body": (-6, 0, 0), "head": (-14, 0, 0)}, **plates(24))),
    (2.2, {}),
])
curl(leap, 0.4, 1.75)
leap.bake("drum", "rotation", lambda t: (1080 * seg(t, 0.4, 1.6), 0, 0), dt=0.05)
leap.key("drum", "scale", 1.6, (1.2, 0.8, 1.2), "linear")

channel = R.anim("channel", 1.6, loop="loop")
wave(channel, "head", (10, 26, 0), rate=2, base=(14, 0, 0))
wave(channel, "tongue", (12, 0, 0), rate=4)
wave(channel, "body", (3, 0, 0), rate=2)
bob(channel, "body", 1.0, rate=4)
for i, bone in enumerate(("tail", "tail2", "tail3")):
    wave(channel, bone, (14, 8, 0), rate=2, phase=-0.1 * i, base=(8, 0, 0))
for i in range(6):
    wave(channel, "plate%d" % (i + 1), (10, 0, 0), rate=2, phase=-0.12 * i, base=(-14, 0, 0))

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, {}),
    (0.7, dict({"body": (-40, 0, 0), "head": (-10, 0, 0), "body@p": moved(0, 8, 0)},
               **dict(legs(-90, 34, -30), **dict(tail(24), **plates(50))))),
    (1.0, dict({"body": (8, 0, 0), "body@s": (1.2, 0.82, 1.14), "head": (20, 0, 0), "body@p": moved(0, -6, 0)},
               **dict(legs(-30, 20), **dict(tail(-14), **plates(64))))),
    (1.5, {}),
])

stunned = R.anim("stunned", 2.0, loop="loop")
flipped = dict({"body": (0, 0, 180), "body@p": moved(0, 2, 0), "head": (-26, 0, 10)}, **dict(tail(-8), **plates(0)))


def kick(a, b):
    return dict(flipped, **{"leg_r": (a, 0, 14), "leg2_r": (b, 0, 0), "leg_l": (b, 0, -14), "leg2_l": (a, 0, 0),
                            "hind_r": (-b, 0, 14), "hind_l": (-a, 0, -14), "body": (0, 0, 180 + a * 0.12)})


seq(stunned, [(0.0, kick(30, -30)), (0.5, kick(-30, 30)), (1.0, kick(34, -26)), (1.5, kick(-26, 34)),
              (2.0, kick(30, -30))], interp="linear")

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, {}),
    (0.4, dict({"body": (-30, 0, 0), "head": (-34, 0, 0)}, **dict(legs(-60, 20), **plates(40)))),
    (0.9, dict({"body": (34, 0, 0), "head": (70, 0, 0), "body@p": moved(0, -6, 0)}, **dict(legs(60, -60), **tail(-60)))),
    (2.2, dict({"body": (34, 0, 0), "head": (70, 0, 0), "body@p": moved(0, -6, 0)}, **dict(legs(60, -60), **tail(-60)))),
])
curl(death, 0.95)
death.keys("drum", "rotation", [(0.95, (0, 0, 0)), (1.3, (70, 0, 0)), (1.65, (30, 0, 14)), (2.2, (46, 0, 26))])
death.keys("drum", "position", [(0.95, (0, 0, 0)), (1.3, (0, 8, 0)), (1.65, (0, -3, 0)), (2.2, (0, -7, 0))])

R.hide_unused(("drum",))

SHOTS = {"spawn": [0, 0.7, 1.0, 1.35, 2.0], "idle": [0, 0.6, 1.2, 1.8], "walk": [0, 0.3, 0.6, 0.9],
         "roll": [0.5, 0.7, 1.3, 1.8, 2.75], "dig": [0.75, 1.2, 1.45, 1.9, 2.3], "bristle": [0.6, 1.1, 1.3, 2.0],
         "leap": [0.25, 0.6, 1.0, 1.6, 1.95], "channel": [0, 0.4, 0.8], "blast": [0.7, 1.0, 1.25],
         "stunned": [0, 0.5, 1.0], "death": [0.4, 0.9, 1.3, 2.2]}

if __name__ == "__main__":
    finish(R, (7, 5, 2), SHOTS, (0, 20, 8), 52, yaw=48, pitch=16)
