#!/usr/bin/env python3
"""The Moonstrider: a giant pond skater on six stilted legs that walks on moonlight (cc_bm_strider).

Front is -Z, the model's right is +X. About 4.5 blocks tall and 9 across. Times match Moonstrider.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "bluemoon"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_bm_kit import (SIDES, TAU, ball, bob, finish, hitbox_and_shadow, moved, new_rig, point_down,  # noqa: E402
                           seg, seq, side_box, smooth, wave)
from me_rig import Anim  # noqa: E402

R = new_rig("cc_bm_strider")

# ---------------------------------------------------------------- thorax, abdomen, head
R.bone("body", (0, 40, 0), "turn")
R.box("body", (-8, 36, -11), (8, 46, 10), "bm_night")
R.box("body", (-6, 45, -9), (6, 49, 8), "bm_silver_dark")
R.box("body", (-10, 37.5, -8), (10, 43, 7), "bm_night_dark")
R.box("body", (-5, 33.5, -8), (5, 36.5, 8), "bm_silver_dark")
for z in (-6, 0, 6):
    R.cbox("body", (0, 49.6, z), (3, 2.4, 3), "bm_glow", rot=("y", 45))

R.bone("abdomen", (0, 41, 10), "body", rotation=(8, 0, 0))
R.box("abdomen", (-7.5, 35, 10), (7.5, 46, 21), "bm_night_dark")
R.box("abdomen", (-6.8, 35.6, 20.5), (6.8, 45.4, 25), "bm_glow")
R.box("abdomen", (-6.4, 36, 24.5), (6.4, 45, 34), "bm_night")
R.box("abdomen", (-5.4, 36.6, 33.5), (5.4, 44.2, 38), "bm_glow")
R.box("abdomen", (-4.4, 37.4, 37.5), (4.4, 43.4, 46), "bm_night_dark")
R.box("abdomen", (-2.6, 38.4, 45.5), (2.6, 42.4, 51), "bm_glow_white")

R.bone("head", (0, 41, -11), "body")
R.box("head", (-6, 36, -22), (6, 46, -10.5), "bm_night")
R.box("head", (-4, 45, -20), (4, 48, -13), "bm_silver_dark")
R.box("head", (-3, 33, -23), (3, 37, -19), "bm_silver")
for s, side in SIDES:
    ball(R, "head", (7 * s, 43.5, -18), 4.4, "bm_glow_gold")
    R.box("head", (s * 8.6, 42.5, -22.6), (s * 10.2, 45, -21.6), "bm_void")
    fang = "fang_" + side
    R.bone(fang, (2.4 * s, 34, -21), "head")
    side_box(R, fang, s, 1.4, 3.6, 27, 35, -23, -20.6, "bm_ivory")
    side_box(R, fang, s, 0.6, 2.4, 24.5, 28, -23.2, -20.8, "bm_ivory", rot=("z", 22.5 * s), origin=(2.4 * s, 27, -22))
    ant = "ant_" + side
    R.bone(ant, (3 * s, 46, -20), "head", rotation=(0, 16 * s, -20 * s))
    side_box(R, ant, s, 2.4, 3.6, 46, 66, -20.6, -19.4, "bm_silver")
    R.bone(ant + "2", (3 * s, 65, -20), ant, rotation=(46, 0, 0))
    side_box(R, ant + "2", s, 2.5, 3.5, 64, 82, -20.5, -19.5, "bm_silver")
    side_box(R, ant + "2", s, 1.8, 4.2, 81, 85, -21.2, -18.8, "bm_glow_white")

# ---------------------------------------------------------------- six stilts
FEMUR, TIBIA, FOOT = 30, 54, 12
LEGS = []
for s, side in SIDES:
    for name, z, lean in (("fore", -8, -0.62), ("mid", 0, 0.02), ("rear", 8, 0.66)):
        a, b, c = "%s_%s" % (name, side), "%s2_%s" % (name, side), "%s3_%s" % (name, side)
        x = 9 * s
        R.bone(a, (x, 41, z), "body")
        R.box(a, (x - 2.4, 41 - FEMUR - 1, z - 2.4), (x + 2.4, 42, z + 2.4), "bm_silver_dark")
        R.box(a, (x - 3, 41 - 4, z - 3), (x + 3, 41 + 1, z + 3), "bm_night_dark")
        point_down(R, a, (0.86 * s, 0.4, lean * 0.86))
        R.bone(b, (x, 41 - FEMUR, z), a)
        R.box(b, (x - 1.8, 41 - FEMUR - TIBIA, z - 1.8), (x + 1.8, 41 - FEMUR + 1, z + 1.8), "bm_night")
        R.box(b, (x - 2.6, 41 - FEMUR - 2.6, z - 2.6), (x + 2.6, 41 - FEMUR + 2.6, z + 2.6), "bm_glow")
        point_down(R, b, (0.4 * s, -0.9, lean * 0.4))
        R.bone(c, (x, 41 - FEMUR - TIBIA, z), b)
        R.box(c, (x - 1.4, 41 - FEMUR - TIBIA - FOOT, z - 1.4), (x + 1.4, 41 - FEMUR - TIBIA + 1, z + 1.4),
              "bm_silver")
        R.box(c, (x - 2.2, 41 - FEMUR - TIBIA - FOOT - 2, z - 2.2), (x + 2.2, 41 - FEMUR - TIBIA - FOOT + 2, z + 2.2),
              "bm_glow_white")
        point_down(R, c, (0.98 * s, -0.12, lean * 0.7))
        LEGS.append((name, side, s))

hitbox_and_shadow(R, 34, 52, 42, 52)


# ---------------------------------------------------------------- animations
def leg(name, side, lift=0.0, swing=0.0, knee=0.0, foot=0.0):
    """lift raises the thigh, swing carries it forward, knee opens the shin outward."""
    s = 1 if side == "r" else -1
    return {"%s_%s" % (name, side): (0, -swing * s, lift * s), "%s2_%s" % (name, side): (0, 0, knee * s),
            "%s3_%s" % (name, side): (0, 0, foot * s)}


def stance(lift=0.0, knee=0.0, body=0.0, foot=None):
    """All six alike; body is how far the thorax is raised."""
    out = {"body@p": moved(0, body, 0)}
    for name, side, s in LEGS:
        out.update(leg(name, side, lift, 0, knee, -knee if foot is None else foot))
    return out


def with_legs(base, *legs):
    out = dict(base)
    for part in legs:
        out.update(part)
    return out


def point(pose, bone, v):
    """Where a point built on a bone ends up in a pose."""
    a = Anim("probe", 1.0, "once", True)
    for key, value in pose.items():
        name, _, kind = key.partition("@")
        if not isinstance(value, (tuple, list)):
            value = (value, value, value)
        a.key(name, {"": "rotation", "p": "position", "s": "scale"}[kind], 0, value)
    return R.point(bone, a, 0, v)


def hip(name, side):
    return (9 if side == "r" else -9), {"fore": -8, "mid": 0, "rear": 8}[name]


def toe(pose, name, side):
    x, z = hip(name, side)
    return point(pose, "%s3_%s" % (name, side), (x, 41 - FEMUR - TIBIA - FOOT - 2, z))


def solve(pose, name, side, target, knee_y=None):
    """The turns that put one stilt's toe on a target; the knee can be held at a height too."""
    x, z = hip(name, side)

    def turned(v):
        out = leg(name, side, v[1], v[0], v[2], -v[2])
        thigh = "%s_%s" % (name, side)
        out[thigh] = (v[3],) + out[thigh][1:]  # pitch: raises a stilt that has swung to point forward
        return out

    def cost(v):
        trial = with_legs(pose, turned(v))
        d = sum((a - b) ** 2 for a, b in zip(toe(trial, name, side), target))
        ankle = point(trial, "%s3_%s" % (name, side), (x, 41 - FEMUR - TIBIA, z))[1]
        d += 4 * max(0.0, 3.0 - ankle) ** 2  # a toe on the floor is no good with the ankle under it
        if knee_y is not None:
            d += (point(trial, "%s2_%s" % (name, side), (x, 41 - FEMUR, z))[1] - knee_y) ** 2
        return d + 0.003 * (v[1] ** 2 + v[2] ** 2 + v[3] ** 2)

    best, score, step = [0.0, 0.0, 0.0, 0.0], None, 24.0
    score = cost(best)
    while step > 0.3:
        moved_on = False
        for i in range(4):
            for sign in (1, -1):
                trial = list(best)
                trial[i] += sign * step
                c = cost(trial)
                if c < score:
                    best, score, moved_on = trial, c, True
        if not moved_on:
            step /= 2
    return turned(best)


def planted(base, spread=1.0, targets=None, keep=(), knees=None):
    """A pose with every stilt standing where it always stands (or on its own target) however the body sits.
    Legs named in keep are left as base has them."""
    out = dict(base)
    for name, side, s in LEGS:
        if (name, side) in keep:
            continue
        target = (targets or {}).get((name, side))
        if target is None:
            home = HOME[(name, side)]
            target = (home[0] * spread, home[1], home[2] * spread)
        out.update(solve(base, name, side, target, (knees or {}).get((name, side))))
    return out


HOME = {(name, side): toe({}, name, side) for name, side, s in LEGS}


def ahead(forward, right):
    """A spot on the floor so many blocks ahead and to the model's right."""
    return (right * 16, 2.0, -forward * 16)


idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "body", 2.2, rate=1)
wave(idle, "body", (1.5, 0, 1.5), rate=1, phase=0.2)
wave(idle, "abdomen", (5, 6, 0), rate=1, phase=0.35)
wave(idle, "head", (4, 8, 0), rate=1, phase=0.15)
for s, side in SIDES:
    wave(idle, "ant_" + side, (10, 6 * s, 0), rate=2, phase=0.2 * s)
    wave(idle, "fang_" + side, (0, 0, 9 * s), rate=3)
for i, (name, side, s) in enumerate(LEGS):
    wave(idle, "%s_%s" % (name, side), (0, 0, -3.4 * s), rate=1, phase=0.02)
    wave(idle, "%s2_%s" % (name, side), (0, 0, 3.4 * s), rate=1, phase=0.02)

walk = R.anim("walk", 1.0, loop="loop", override=False)
TRIPOD = {("fore", "r"): 0.0, ("mid", "l"): 0.0, ("rear", "r"): 0.0, ("fore", "l"): 0.5, ("mid", "r"): 0.5,
          ("rear", "l"): 0.5}
for (name, side), phase in TRIPOD.items():
    s = 1 if side == "r" else -1

    def thigh(t, s=s, phase=phase):
        u = TAU * (t + phase)
        return (0, -s * 18 * math.sin(u), s * 16 * max(0.0, math.cos(u)))

    def shin(t, s=s, phase=phase):
        u = TAU * (t + phase)
        return (0, 0, -s * 6 * max(0.0, math.cos(u)))
    walk.bake("%s_%s" % (name, side), "rotation", thigh, dt=0.05)
    walk.bake("%s2_%s" % (name, side), "rotation", shin, dt=0.05)
bob(walk, "body", 2.0, rate=2)
wave(walk, "abdomen", (4, 8, 0), rate=1)
wave(walk, "head", (3, -5, 0), rate=2)

spawn = R.anim("spawn", 2.0)
seq(spawn, [
    (0.0, with_legs(stance(52, -60, 100), {"head": (30, 0, 0)})),
    (0.8, with_legs(stance(44, -46, 24), {"head": (18, 0, 0)})),
    (1.2, planted({"body@p": moved(0, -15, 0), "head": (-14, 0, 0), "abdomen": (18, 0, 0)}, spread=1.08)),
    (1.55, planted({"body@p": moved(0, 6, 0)})),
    (2.0, stance()),
])

# Stab: the fore legs come down one, the other, then both, at 1.2, 1.7 and 2.2, each on the circle it marks
stab = R.anim("stab", 3.0)
UP = {side: leg("fore", side, 62, 26, -40, 20) for s, side in SIDES}
rear_back = {"body": (-13, 0, 0), "body@p": moved(0, 4, 0), "abdomen": (16, 0, 0)}
drive = {"body": (10, 0, 0), "body@p": moved(0, -4, 0), "abdomen": (-6, 0, 0)}


def poised(*raised):
    """Reared back with those fore legs cocked."""
    out = with_legs(rear_back, *[UP[side] for side in raised])
    return planted(out, keep=[("fore", side) for side in raised])


def struck(targets):
    return planted(drive, targets={("fore", side): spot for side, spot in targets.items()})


last = struck({"r": ahead(4.5, 3.0), "l": ahead(4.5, -0.6)})
seq(stab, [
    (0.0, stance()),
    (0.85, poised("r")),
    (1.2, struck({"r": ahead(4.5, 0.6)})),
    (1.45, poised("l")),
    (1.7, struck({"l": ahead(4.5, -3.0)})),
    (1.95, poised("r", "l")),
    (2.2, last),
    (2.5, last),
    (3.0, stance()),
])

# Sweep: one hind stilt is laid out along the floor and it turns right round, from 1.0 to 2.8
sweep = R.anim("sweep", 3.4)
STILT = math.pi + 0.86  # as in Moonstrider.java: heading of the laid-out stilt from the way it faces
LAID = ahead(5.3 * math.cos(STILT), -5.3 * math.sin(STILT))
low = planted({"body@p": moved(0, -12, 0), "abdomen": (14, 0, 0), "head": (6, 0, 0)},
              targets={("rear", "r"): LAID}, knees={("rear", "r"): 5.0})
cocked = planted(with_legs({"body@p": moved(0, -4, 0)}, leg("rear", "r", 38, -10, 10, 0)), keep=[("rear", "r")])
seq(sweep, [
    (0.0, stance()),
    (0.55, cocked),
    (1.0, low),
    (2.8, low),
    (3.4, stance()),
])


def round_about(t):
    wind = -36 * math.sin(math.pi * seg(t, 0.3, 1.0))
    return (0, wind + 360 * seg(t, 1.0, 2.8), 0)


sweep.bake("turn", "rotation", round_about, dt=0.05)

# Listen: it drops low and goes utterly still while its feelers stand up; it hears from 1.8 to 2.8
listen = R.anim("listen", 3.4)
hush = planted({"body@p": moved(0, -13, 0), "ant_r": (0, 0, -6), "ant_l": (0, 0, 6), "ant_r2": (20, 0, 0),
                "ant_l2": (20, 0, 0), "head": (-12, 0, 0), "abdomen": (20, 0, 0), "abdomen@s": 1.0})
# Feelers bolt upright and stretch: it is hearing now
sharp = dict(hush, **{"ant_r": (0, 0, -16), "ant_l": (0, 0, 16), "ant_r2": (46, 0, 0), "ant_l2": (46, 0, 0),
                      "ant_r@s": (1, 1.35, 1), "ant_l@s": (1, 1.35, 1), "abdomen@s": 1.18, "head": (-18, 0, 0)})
seq(listen, [
    (0.0, stance()),
    (0.8, hush),
    (1.5, hush),
    (1.8, sharp),
    (2.8, sharp),
    (3.4, stance()),
])

channel = R.anim("channel", 1.6, loop="loop")
bob(channel, "body", 3.0, rate=2)
wave(channel, "body", (3, 7, 0), rate=2)
wave(channel, "abdomen", (12, 0, 0), rate=4, base=(12, 0, 0))
wave(channel, "head", (6, 10, 0), rate=2, base=(-8, 0, 0))
wave(channel, "abdomen", (0.12, 0.12, 0.08), rate=4, base=(1.06, 1.06, 1), channel="scale")
for s, side in SIDES:
    wave(channel, "ant_" + side, (22, 0, 10 * s), rate=3, phase=0.2 * s)
    wave(channel, "fang_" + side, (0, 0, 20 * s), rate=4)
    wave(channel, "fore_" + side, (0, -20 * s, 20 * s), rate=2, phase=0.25 * s, base=(0, -20 * s, 30 * s))

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, stance()),
    (0.7, planted({"body@p": moved(0, -20, 0), "abdomen": (24, 0, 0), "head": (16, 0, 0)})),
    (1.0, planted({"body@p": moved(0, 14, 0), "abdomen": (-24, 0, 0), "head": (-22, 0, 0), "abdomen@s": 1.3})),
    (1.5, stance()),
])

stunned = R.anim("stunned", 2.0, loop="loop")


def sprawled(head, body):
    """Down on its belly with its feet still on the floor, however it lolls."""
    return planted({"body@p": moved(0, -26, 0), "body": body, "head": head, "ant_r": (40, 0, 20),
                    "ant_l": (40, 0, -20), "abdomen": (-10, 8, 0)}, spread=1.15)


sprawl = sprawled((18, 0, 14), (0, 0, 8))
seq(stunned, [
    (0.0, sprawl),
    (0.5, sprawled((16, 14, 4), (0, 3, 6))),
    (1.0, sprawled((20, 0, -14), (0, 0, -4))),
    (1.5, sprawled((16, -14, 0), (0, -3, 4))),
    (2.0, sprawl),
])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, stance()),
    (0.4, planted({"body@p": moved(0, 14, 0), "head": (-26, 0, 0), "abdomen": (30, 0, 0)})),
    (1.1, planted({"body@p": moved(0, -24, 0), "body": (6, 0, 16), "head": (20, 0, 10)}, spread=1.1)),
    (1.6, with_legs(stance(44, -74, -27, 24), {"body": (0, 0, 4), "head": (30, 0, 20), "abdomen": (-14, 0, 0)})),
    (2.2, with_legs(stance(56, -104, -30, 36), {"body": (0, 0, 2), "head": (34, 0, 26), "abdomen": (-16, 0, 0),
                                                "ant_r": (70, 0, 24), "ant_l": (70, 0, -24)})),
])

SHOTS = {"spawn": [0, 0.8, 1.2, 1.55, 2.0], "idle": [0, 0.6, 1.2, 1.8], "walk": [0, 0.25, 0.5, 0.75],
         "stab": [0.85, 1.2, 1.7, 1.95, 2.2], "sweep": [0.55, 1.0, 1.5, 2.2, 3.1], "listen": [0.8, 1.8, 2.5, 3.1],
         "channel": [0, 0.4, 0.8], "blast": [0.7, 1.0, 1.25], "stunned": [0, 0.5, 1.5], "death": [0.4, 1.1, 1.6, 2.2]}

if __name__ == "__main__":
    finish(R, (11, 7, 2), SHOTS, (0, 30, 6), 80, yaw=34, pitch=22)
