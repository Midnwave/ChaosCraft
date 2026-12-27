#!/usr/bin/env python3
"""Duskmane, the Eclipse Lion: a night-blue lion whose mane is a black moon with a burning rim (cc_bm_lion).

Front is -Z, the model's right is +X. About 4 blocks tall and 6 long with its tail. Times match DuskLion.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "bluemoon"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_bm_kit import (SIDES, TAU, ball, bob, finish, gait, hitbox_and_shadow, moved, new_rig,  # noqa: E402
                           seg, seq, side_box, smooth, wave)

R = new_rig("cc_bm_lion")

# ---------------------------------------------------------------- body
R.bone("body", (0, 30, 6), "turn")
R.box("body", (-12, 20, -15), (12, 41, 4), "bm_fur")
R.box("body", (-10, 18, -13), (10, 43, 0), "bm_fur")
R.box("body", (-9, 22, 2), (9, 37, 14), "bm_fur_dark")
R.box("body", (-11, 20, 11), (11, 39, 23), "bm_fur")
R.box("body", (-7, 17, -11), (7, 21, 14), "bm_fur_pale")
for i in range(5):
    R.cbox("body", (0, 43.5 - 0.8 * i, -6 + 6 * i), (2.6, 2.6, 3), "bm_glow_gold", rot=("x", 45))

# ---------------------------------------------------------------- head and the eclipse mane
R.bone("neck", (0, 36, -14), "body")
R.box("neck", (-9, 30, -22), (9, 47, -12), "bm_fur_dark")
R.bone("head", (0, 43, -20), "neck")
R.bone("mane", (0, 43, -20), "head")
CY, CZ = 43, -19
for k, deg in enumerate((0, 22.5, 45, -22.5)):
    rot = ("z", deg) if deg else None
    R.box("mane", (-18, CY - 8, CZ - 2.4 + 0.1 * k), (18, CY + 8, CZ + 2.4 + 0.1 * k), "bm_void", rot=rot,
          origin=(0, CY, CZ))
    R.box("mane", (-8, CY - 18, CZ - 2.2 + 0.1 * k), (8, CY + 18, CZ + 2.2 + 0.1 * k), "bm_void", rot=rot,
          origin=(0, CY, CZ))


def ray(bone, a, inner, outer, width, mat, z):
    """A flame of the rim, a degrees round from the right."""
    turn = ((a + 45) % 90) - 45
    swapped = int(round((a - turn) / 90)) % 2 == 1
    mid = (inner + outer) / 2
    x, y = mid * math.cos(math.radians(a)), CY + mid * math.sin(math.radians(a))
    sx, sy = (width, outer - inner) if swapped else (outer - inner, width)
    R.box(bone, (x - sx / 2, y - sy / 2, z - 1.2), (x + sx / 2, y + sy / 2, z + 1.2), mat,
          rot=("z", turn) if turn else None, origin=(x, y, z))


for k in range(16):
    a = 22.5 * k
    long = k % 2 == 0
    ray("mane", a, 17.4, 26 if long else 22.5, 4.2 if long else 3, "bm_glow_gold" if long else "bm_glow_white",
        CZ + 1.2 + 0.05 * (k % 3))
    ray("mane", a, 16.4, 19, 6, "bm_glow_gold", CZ + 2.8)

R.box("head", (-8.5, 35, -32), (8.5, 51, -20), "bm_fur")
R.box("head", (-7, 48, -33), (7, 52.6, -26), "bm_fur_dark")
R.box("head", (-5.2, 35.5, -39), (5.2, 43, -31), "bm_fur_pale")
R.box("head", (-2.4, 40.4, -40), (2.4, 43.6, -38), "bm_void")
for s in (-1, 1):
    R.box("head", (s * 2.4, 44.4, -32.8), (s * 6.4, 47.6, -31.8), "bm_glow_gold")
    R.box("head", (s * 3.8, 44.6, -33.2), (s * 4.8, 47.4, -32.6), "bm_void")
    R.box("head", (s * 2, 47.6, -33.4), (s * 7.6, 49.2, -31.6), "bm_fur_dark", rot=("z", 22.5 * s),
          origin=(s * 4.5, 48, -32.5))
    R.box("head", (s * 5.5, 50, -27), (s * 10, 57, -23.5), "bm_fur", rot=("z", -22.5 * s), origin=(s * 7, 50, -25))
    R.box("head", (s * 6.4, 51, -27.6), (s * 9, 55, -26.6), "bm_dusk", rot=("z", -22.5 * s), origin=(s * 7, 50, -25))
    for k in range(3):
        R.box("head", (s * 5, 37 + 2.2 * k, -39.2 + k * 0.3), (s * 11.5, 37.5 + 2.2 * k, -38.6 + k * 0.3), "bm_pearl")
    R.box("head", (s * 2.6, 32.6, -38), (s * 4.4, 36.4, -36.2), "bm_ivory")

R.bone("jaw", (0, 36, -24), "head")
R.box("jaw", (-4.6, 31, -37), (4.6, 34.8, -24), "bm_fur")
R.box("jaw", (-3.6, 34.4, -35.6), (3.6, 35.2, -28), "bm_glow_red")
for s in (-1, 1):
    R.box("jaw", (s * 2, 34.4, -36.4), (s * 3.4, 37, -35), "bm_ivory")

# ---------------------------------------------------------------- legs
for s, side in SIDES:
    a, b = "leg_" + side, "shin_" + side
    R.bone(a, (10 * s, 30, -10), "body")
    side_box(R, a, s, 7, 16, 17, 33, -15, -5, "bm_fur")
    R.bone(b, (11 * s, 18, -10), a)
    side_box(R, b, s, 8, 14.4, 3, 19, -13.6, -6.6, "bm_fur_dark")
    side_box(R, b, s, 7, 16, 0, 5, -18, -6, "bm_fur")
    side_box(R, b, s, 7.6, 15.4, 8, 10, -14.2, -6, "bm_silver")
    for k in range(3):
        side_box(R, b, s, 7.8 + 2.9 * k, 9.4 + 2.9 * k, 0, 2.4, -22, -17.8, "bm_ivory")
    a, b = "hind_" + side, "hock_" + side
    R.bone(a, (9 * s, 30, 17), "body")
    side_box(R, a, s, 7, 15, 17, 36, 10, 24, "bm_fur")
    R.bone(b, (11 * s, 19, 18), a)
    side_box(R, b, s, 8, 13.6, 3, 20, 17, 23.6, "bm_fur_dark")
    side_box(R, b, s, 7, 15, 0, 5, 11, 23, "bm_fur")
    for k in range(3):
        side_box(R, b, s, 7.6 + 2.6 * k, 9 + 2.6 * k, 0, 2.2, 7.6, 11.2, "bm_ivory")

# ---------------------------------------------------------------- tail with its own black moon
R.bone("tail", (0, 36, 22), "body", rotation=(14, 0, 0))
R.box("tail", (-3, 33.5, 21), (3, 38.5, 36), "bm_fur")
R.bone("tail2", (0, 36, 35), "tail", rotation=(18, 0, 0))
R.box("tail2", (-2.4, 34, 34), (2.4, 38, 49), "bm_fur_dark")
R.bone("tail3", (0, 36, 48), "tail2", rotation=(22.5, 0, 0))
R.box("tail3", (-1.8, 34.5, 47), (1.8, 37.5, 58), "bm_fur")
ball(R, "tail3", (0, 36, 63), 6.5, "bm_void")
for k, deg in enumerate((0, 45)):
    rot = ("x", deg) if deg else None
    R.box("tail3", (-0.8 - 0.1 * k, 36 - 8, 61), (0.8 + 0.1 * k, 36 + 8, 65), "bm_glow_gold", rot=rot,
          origin=(0, 36, 63))
    R.box("tail3", (-0.8 - 0.1 * k, 34, 55.4), (0.8 + 0.1 * k, 38, 70.6), "bm_glow_gold", rot=rot, origin=(0, 36, 63))

hitbox_and_shadow(R, 30, 54, 46, 46)


# ---------------------------------------------------------------- animations
def legs(fa, fb, ha, hb):
    out = {}
    for s, side in SIDES:
        out["leg_" + side] = (fa, 0, 0)
        out["shin_" + side] = (fb, 0, 0)
        out["hind_" + side] = (ha, 0, 0)
        out["hock_" + side] = (hb, 0, 0)
    return out


def tail(x, y=0.0):
    return {"tail": (x, y, 0), "tail2": (x * 0.6, y, 0), "tail3": (x * 0.5, y, 0)}


CROUCH = dict({"body@p": moved(0, -9, 0), "neck": (14, 0, 0), "head": (-12, 0, 0)},
              **dict(legs(-52, 84, 36, -66), **tail(-10)))
AIR = dict({"body": (-14, 0, 0), "neck": (6, 0, 0), "head": (8, 0, 0), "jaw": (24, 0, 0)},
           **dict(legs(-78, 20, 62, -20), **tail(22)))
LAND = dict({"body@p": moved(0, -8, 0), "body": (14, 0, 0), "body@s": (1.1, 0.86, 1.05), "head": (-8, 0, 0),
             "jaw": (30, 0, 0)}, **dict(legs(-40, 40, -24, 30), **tail(30)))

idle = R.anim("idle", 2.4, loop="loop", override=False)
wave(idle, "body", (1.6, 0, 0), rate=1)
bob(idle, "body", 0.9, rate=1)
wave(idle, "neck", (3, 0, 0), rate=1, phase=0.2)
wave(idle, "head", (3, 8, 0), rate=1, phase=0.35)
wave(idle, "mane", (0, 0, 7), rate=1)
wave(idle, "jaw", (4, 0, 0), rate=2, base=(3, 0, 0))
for i, bone in enumerate(("tail", "tail2", "tail3")):
    wave(idle, bone, (5, 12, 0), rate=1, phase=-0.16 * i)

walk = R.anim("walk", 1.2, loop="loop", override=False)
gait(walk, [("leg_r", "shin_r", 0.0), ("leg_l", "shin_l", 0.5), ("hind_r", "hock_r", 0.55),
            ("hind_l", "hock_l", 0.05)], swing=30, knee=36)
bob(walk, "body", 1.8, rate=2)
wave(walk, "body", (2.5, 4, 2), rate=1)
wave(walk, "head", (4, -5, 0), rate=2)
wave(walk, "mane", (0, 0, 10), rate=1)
for i, bone in enumerate(("tail", "tail2", "tail3")):
    wave(walk, bone, (4, 16, 0), rate=1, phase=-0.2 * i)

spawn = R.anim("spawn", 2.0)
seq(spawn, [
    (0.0, dict({"body@p": moved(0, -66, 0), "body": (-30, 0, 0), "mane@s": 0.4}, **legs(-30, 40, 30, -50))),
    (0.8, dict({"body@p": moved(0, -16, 0), "body": (-22, 0, 0), "mane@s": 0.6}, **legs(-60, 70, 36, -60))),
    (1.25, dict({"body@p": moved(0, 4, 0), "mane@s": 1.35, "neck": (-18, 0, 0), "head": (-22, 0, 0),
                 "jaw": (40, 0, 0)}, **dict(legs(-20, 10, 10, -10), **tail(30)))),
    (1.65, {"mane@s": 1.2, "neck": (-14, 0, 0), "head": (-18, 10, 0), "jaw": (36, 0, 0)}),
    (2.0, {}),
])

# Pounce: two leaps, leaving the ground at 0.9 and 2.5 and landing at 1.4 and 3.0
pounce = R.anim("pounce", 3.8)
seq(pounce, [
    (0.0, {}),
    (0.7, CROUCH),
    (0.9, dict(CROUCH, **{"body": (-24, 0, 0)})),
    (1.15, AIR),
    (1.4, LAND),
    (1.8, {"neck": (6, 0, 0), "head": (0, 18, 0)}),
    (2.3, CROUCH),
    (2.5, dict(CROUCH, **{"body": (-24, 0, 0)})),
    (2.75, AIR),
    (3.0, LAND),
    (3.8, {}),
])

# Roar: three waves of sound over your head, at 1.3, 1.8 and 2.3
roar = R.anim("roar", 3.2)
breath = dict({"body": (-6, 0, 0), "neck": (-24, 0, 0), "head": (-20, 0, 0), "mane@s": 0.9, "jaw": (6, 0, 0)},
              **tail(18))
loud = dict({"body": (6, 0, 0), "body@p": moved(0, -3, 0), "neck": (-4, 0, 0), "head": (-10, 0, 0), "mane@s": 1.32,
             "jaw": (52, 0, 0)}, **dict(legs(-16, 16, 12, -18), **tail(34)))
soft = dict(loud, **{"mane@s": 1.12, "jaw": (26, 0, 0), "head": (-16, 0, 0)})
seq(roar, [
    (0.0, {}),
    (0.95, breath),
    (1.3, loud),
    (1.55, soft),
    (1.8, dict(loud, **{"head": (-10, 14, 0)})),
    (2.05, soft),
    (2.3, dict(loud, **{"head": (-10, -14, 0)})),
    (2.7, soft),
    (3.2, {}),
])

# Swipe: the right paw rakes across the floor at 1.2, the left back again at 2.8
swipe = R.anim("swipe", 3.6)


def paw(side, s, wound):
    other = "l" if side == "r" else "r"
    if wound:
        pose = {"body": (-6, 22 * s, 0), "head": (6, -14 * s, 0), "leg_" + side: (-44, 0, 62 * s),
                "shin_" + side: (30, 0, 0), "leg_" + other: (6, 0, 0)}
    else:
        pose = {"body": (10, -30 * s, 0), "head": (10, 18 * s, 0), "leg_" + side: (-62, 0, -40 * s),
                "shin_" + side: (-6, 0, 0), "leg_" + other: (10, 0, 0)}
    pose["body@p"] = moved(0, -5, 0)
    pose["hind_r"] = (-16, 0, 0)
    pose["hind_l"] = (-16, 0, 0)
    pose.update(tail(16, -24 * s if wound else 24 * s))
    return pose


seq(swipe, [
    (0.0, {}),
    (0.85, paw("r", 1, True)),
    (1.15, paw("r", 1, True)),
    (1.4, paw("r", 1, False)),
    (1.9, {"body@p": moved(0, -3, 0)}),
    (2.45, paw("l", -1, True)),
    (2.75, paw("l", -1, True)),
    (3.0, paw("l", -1, False)),
    (3.6, {}),
])

# Veil: it crouches and springs up out of sight at 0.6
veil = R.anim("veil", 1.4)
seq(veil, [
    (0.0, {}),
    (0.45, CROUCH),
    (0.75, dict(AIR, **{"body": (-48, 0, 0), "mane@s": 1.2})),
    (1.4, dict(AIR, **{"body": (-20, 0, 0)})),
])

channel = R.anim("channel", 1.6, loop="loop")
for k in ("leg_r", "leg_l", "shin_r", "shin_l", "hind_r", "hind_l", "hock_r", "hock_l"):
    pose = CROUCH.get(k, (0, 0, 0))
    wave(channel, k, (2, 0, 0), rate=2, base=(pose[0] * 0.55, 0, 0))
bob(channel, "body", 1.0, rate=4)
wave(channel, "neck", (4, 0, 0), rate=2, base=(10, 0, 0))
wave(channel, "head", (4, 14, 0), rate=2, base=(-6, 0, 0))
wave(channel, "jaw", (10, 0, 0), rate=4, base=(14, 0, 0))
channel.bake("mane", "rotation", lambda t: (0, 0, 360 * t / 1.6 / 4), dt=0.1)
wave(channel, "mane", (0.1, 0.1, 0), rate=4, base=(1.08, 1.08, 1), channel="scale")
for i, bone in enumerate(("tail", "tail2", "tail3")):
    wave(channel, bone, (8, 22, 0), rate=2, phase=-0.18 * i)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, {}),
    (0.7, dict({"body": (-44, 0, 0), "body@p": moved(0, 8, 0), "neck": (-10, 0, 0), "jaw": (24, 0, 0), "mane@s": 0.8},
               **dict(legs(-100, 40, 34, -30), **tail(36)))),
    (1.0, dict({"body": (8, 0, 0), "body@p": moved(0, -7, 0), "neck": (-18, 0, 0), "head": (-16, 0, 0),
                "jaw": (56, 0, 0), "mane@s": 1.6}, **dict(legs(-30, 30, -20, 24), **tail(44)))),
    (1.5, {}),
])

stunned = R.anim("stunned", 2.0, loop="loop")
lying = dict({"body@p": moved(0, -16, 0), "body": (0, 0, 7), "neck": (26, 0, 0), "head": (16, 0, 18),
              "jaw": (20, 0, 0), "mane@s": 0.82}, **dict(legs(-82, 4, -74, 88), **tail(-22, 20)))
seq(stunned, [
    (0.0, lying),
    (0.5, dict(lying, **{"head": (14, 10, 6), "mane": (0, 0, 12)})),
    (1.0, dict(lying, **{"head": (18, 0, -16), "mane": (0, 0, 0)})),
    (1.5, dict(lying, **{"head": (14, -10, -4), "mane": (0, 0, -12)})),
    (2.0, lying),
])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, {}),
    (0.5, dict({"body": (-36, 0, 0), "body@p": moved(0, 6, 0), "neck": (-20, 0, 0), "head": (-22, 0, 0),
                "jaw": (46, 0, 0), "mane@s": 1.4}, **dict(legs(-80, 40, 30, -34), **tail(30)))),
    (1.2, dict({"body": (0, 0, 30), "body@p": moved(-4, -8, 0), "neck": (10, 0, 6), "jaw": (20, 0, 0),
                "mane@s": 0.9}, **dict(legs(-40, 40, -20, 30), **tail(0)))),
    (1.7, dict({"body": (0, 0, 84), "body@p": moved(-11, -17, 0), "neck": (16, 0, 8), "head": (16, 0, 10),
                "jaw": (26, 0, 0), "mane@s": 0.55}, **dict(legs(-26, 22, 20, -20), **tail(-20, 14)))),
    (2.2, dict({"body": (0, 0, 88), "body@p": moved(-12, -18, 0), "neck": (20, 0, 10), "head": (20, 0, 14),
                "jaw": (30, 0, 0), "mane@s": 0.3}, **dict(legs(-20, 16, 16, -14), **tail(-24, 18)))),
])

SHOTS = {"spawn": [0, 0.8, 1.25, 1.65, 2.0], "idle": [0, 0.6, 1.2, 1.8], "walk": [0, 0.3, 0.6, 0.9],
         "pounce": [0.7, 0.9, 1.15, 1.4, 2.3], "roar": [0.95, 1.3, 1.55, 1.8, 2.3], "swipe": [0.85, 1.4, 2.45, 3.0],
         "veil": [0.45, 0.75, 1.4], "channel": [0, 0.4, 0.8], "blast": [0.7, 1.0, 1.25], "stunned": [0, 0.5, 1.5],
         "death": [0.5, 1.2, 1.7, 2.2]}

if __name__ == "__main__":
    finish(R, (7, 6, 2), SHOTS, (0, 34, 8), 54, yaw=40, pitch=14)
