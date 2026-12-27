#!/usr/bin/env python3
"""Orlo, the Orbit Juggler: a stilt-legged harlequin with four arms who juggles little moons (cc_bm_juggler).

Front is -Z, the model's right is +X. About 5.6 blocks to the bells. Times match OrbitJuggler.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "bluemoon"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_bm_kit import (SIDES, TAU, ball, bob, finish, gait, hitbox_and_shadow, move,  # noqa: E402
                           moved, new_rig, octa, seg, seq, side_box, smooth, wave)

R = new_rig("cc_bm_juggler")

# ---------------------------------------------------------------- hips and stilt legs
R.bone("hips", (0, 34, 0), "turn")
R.box("hips", (-8, 33, -5), (8, 39, 5), "bm_dusk_dark")
R.box("hips", (-8.4, 37, -5.4), (8.4, 39.6, 5.4), "bm_glow_gold")
for s, side in SIDES:
    side_box(R, "hips", s, 1.5, 9.5, 27.5, 34, -5.5, 5.5, "bm_dusk" if s > 0 else "bm_night")
    leg, shin = "leg_" + side, "shin_" + side
    R.bone(leg, (5 * s, 33, 0), "hips")
    side_box(R, leg, s, 3, 7, 17, 28, -2, 2, "bm_pale" if s > 0 else "bm_dusk")
    side_box(R, leg, s, 2.5, 7.5, 24, 26, -2.5, 2.5, "bm_dusk_dark")
    R.bone(shin, (5 * s, 18, 0), leg)
    side_box(R, shin, s, 2.6, 7.4, 16, 20, -2.4, 2.4, "bm_silver")
    for k, mat in enumerate(("bm_dusk", "bm_pale", "bm_dusk", "bm_pale")):
        side_box(R, shin, s, 3.4, 6.6, 3 + k * 3.25, 6.25 + k * 3.25, -1.6 - 0.02 * k, 1.6 + 0.02 * k, mat)
    side_box(R, shin, s, 2.2, 7.8, 0, 3.6, -7, 3, "bm_night_dark")
    side_box(R, shin, s, 3.4, 6.6, 1.5, 5.5, -10, -7, "bm_night_dark", rot=("x", -22.5))
    side_box(R, shin, s, 4, 6, 4.8, 7, -11, -9, "bm_glow_gold")

# ---------------------------------------------------------------- torso, ruff and head
R.bone("torso", (0, 39, 0), "hips")
R.box("torso", (-6, 39, -3.6), (6, 46, 3.6), "bm_dusk_dark")
R.box("torso", (-7.6, 45.5, -4.4), (7.6, 56, 4.4), "bm_dusk")
for i, (x, y) in enumerate(((-3.6, 52), (3.6, 52), (0, 47.5), (-3.6, 43), (3.6, 43))):
    R.cbox("torso", (x, y, -4.55 - 0.03 * i), (3.6, 3.6, 0.8), "bm_pale" if i != 2 else "bm_night",
           rot=("z", 45))
for y in (53.5, 49.5, 45.5):
    R.cbox("torso", (0, y, -5.1), (1.5, 1.5, 0.8), "bm_glow_gold")
R.box("torso", (-4, 40, 3.5), (4, 54, 5), "bm_night")

R.bone("ruff", (0, 57, 0), "torso")
octa(R, "ruff", (0, 57, 0), 9.5, 1.1, "bm_pale")
for k in range(8):
    a = TAU * k / 8
    x, z = 9.8 * math.sin(a), 9.8 * math.cos(a)
    R.cbox("ruff", (x, 56.4, z), (3.6, 1.8, 3.6), "bm_dusk" if k % 2 else "bm_pale", rot=("y", 45))

R.bone("head", (0, 58, 0), "torso")
R.box("head", (-6.5, 58.5, -5.5), (6.5, 72, 6), "bm_dusk_dark")
R.box("head", (-6.8, 59, -7), (0, 71.5, -5.4), "bm_pearl")
R.box("head", (0, 59, -7), (6.8, 71.5, -5.4), "bm_night")
R.box("head", (-4.8, 65, -7.6), (-1.8, 68.2, -6.8), "bm_glow_violet")
R.box("head", (-3.6, 65.6, -7.9), (-2.8, 67.6, -7.5), "bm_void")
R.box("head", (1.8, 65, -7.6), (4.8, 68.2, -6.8), "bm_glow_white")
R.box("head", (2.8, 65.6, -7.9), (3.6, 67.6, -7.5), "bm_void")
R.box("head", (-5.4, 69, -7.5), (-1.4, 70, -6.8), "bm_void", rot=("z", 22.5))
R.box("head", (1.4, 69, -7.5), (5.4, 70, -6.8), "bm_dusk", rot=("z", -22.5))
R.box("head", (-1.1, 62.4, -8.4), (1.1, 65.4, -6.9), "bm_ivory")
R.bone("jaw", (0, 61.5, -5), "head")
R.box("jaw", (-3.6, 59.6, -7.4), (3.6, 60.8, -6.9), "bm_glow_red")
R.box("jaw", (-5, 60.6, -7.3), (-3.2, 61.9, -6.8), "bm_glow_red")
R.box("jaw", (3.2, 60.6, -7.3), (5, 61.9, -6.8), "bm_glow_red")
# the hat: two floppy horns with a bell on each
R.box("head", (-7.2, 70.5, -6.2), (7.2, 74, 6.2), "bm_silver_dark")
R.box("head", (-2, 71, -7), (2, 75.5, -6.1), "bm_glow_white", rot=("z", 45))
for s, side in SIDES:
    a, b = "hat_" + side, "hat2_" + side
    cloth = "bm_dusk" if s > 0 else "bm_night"
    R.bone(a, (3.5 * s, 73, 0), "head", rotation=(0, 0, -38 * s))
    side_box(R, a, s, 0.4, 6.6, 72.5, 82, -3.4, 3.4, cloth)
    R.bone(b, (3.5 * s, 81.5, 0), a, rotation=(0, 0, -48 * s))
    side_box(R, b, s, 1.4, 5.6, 80.5, 90, -2.2, 2.2, cloth)
    side_box(R, b, s, 1.2, 5.8, 89, 90.6, -2.4, 2.4, "bm_silver")
    ball(R, b, (3.5 * s, 93, 0), 3.2, "bm_glow_gold")

# ---------------------------------------------------------------- four arms
for s, side in SIDES:
    arm, fore, hand = "arm_" + side, "fore_" + side, "hand_" + side
    R.bone(arm, (8.5 * s, 53.5, 0), "torso", rotation=(0, 0, 24 * s))
    ball(R, arm, (9 * s, 53, 0), 4, "bm_dusk" if s > 0 else "bm_night")
    side_box(R, arm, s, 7.4, 10.6, 41, 53, -1.6, 1.6, "bm_dusk_dark")
    R.bone(fore, (9 * s, 41, 0), arm)
    side_box(R, fore, s, 7, 11, 30, 42, -2, 2, "bm_pale" if s > 0 else "bm_dusk")
    side_box(R, fore, s, 6.2, 11.8, 30, 33, -2.8, 2.8, "bm_silver")
    R.bone(hand, (9 * s, 30, 0), fore)
    side_box(R, hand, s, 6.4, 11.6, 24.5, 30.2, -3, 2.4, "bm_pearl")
    for k in range(3):
        side_box(R, hand, s, 6.6 + k * 1.75, 7.9 + k * 1.75, 21.8, 24.8, -3, -0.6, "bm_pearl")
    arm, fore = "arm2_" + side, "fore2_" + side
    R.bone(arm, (6.5 * s, 46, 1), "torso", rotation=(0, 0, 50 * s))
    side_box(R, arm, s, 5, 8, 34, 47, -0.5, 2.5, "bm_night")
    R.bone(fore, (6.5 * s, 35, 1), arm)
    side_box(R, fore, s, 5.2, 7.8, 25, 36, -0.3, 2.3, "bm_pale")
    side_box(R, fore, s, 4.4, 8.6, 24.6, 27, -1.1, 3.1, "bm_silver")
    side_box(R, fore, s, 4.6, 8.4, 19.6, 25, -1.6, 2.6, "bm_pearl")

# ---------------------------------------------------------------- the moons it juggles
RESTS = [(0, 72, -18), (16, 56, -18), (10, 40, -18), (-10, 40, -18), (-16, 56, -18)]
SKINS = ("bm_moon", "bm_moon_blue", "bm_moon_violet", "bm_moon", "bm_moon_blue")
for i, (pivot, skin) in enumerate(zip(RESTS, SKINS)):
    name = "b%d" % (i + 1)
    R.bone(name, pivot, "turn")
    ball(R, name, pivot, 4.4, skin)
R.bone("bigmoon", (0, 96, 0), "turn")
ball(R, "bigmoon", (0, 96, 0), 11, "bm_moon")

hitbox_and_shadow(R, 22, 72, 62, 28)


# ---------------------------------------------------------------- animations
def path(a, i, fn, dt=0.05):
    """Moves ball i along fn(t), given in model space."""
    rest = RESTS[i]

    def key(t):
        p = fn(t)
        return (-(p[0] - rest[0]), p[1] - rest[1], p[2] - rest[2])
    a.bake("b%d" % (i + 1), "position", key, dt=dt, tol=0.6)


def cascade(a, i, turns=1, rx=17, ry=17, cy=55, z=-18):
    def fn(t):
        u = TAU * (turns * t / a.length + i / 5.0)
        return (rx * math.sin(u), cy + ry * math.cos(u), z - 3 * math.cos(u))
    path(a, i, fn)


def juggling_arms(a, rate):
    for s, side in SIDES:
        wave(a, "arm_" + side, (10, 0, 0), rate=rate, phase=0.25 * s, base=(-24, 0, 0))
        wave(a, "fore_" + side, (18, 0, 0), rate=rate, phase=0.25 * s + 0.15, base=(-62, 0, 0))
        wave(a, "arm2_" + side, (8, 0, 0), rate=rate, phase=-0.25 * s, base=(-16, 0, 0))
        wave(a, "fore2_" + side, (16, 0, 0), rate=rate, phase=-0.25 * s + 0.2, base=(-50, 0, 0))


idle = R.anim("idle", 2.0, loop="loop", override=False)
for i in range(5):
    cascade(idle, i)
juggling_arms(idle, 2)
bob(idle, "hips", 0.9, rate=2)
wave(idle, "torso", (0, 6, 2), rate=1)
wave(idle, "head", (4, 12, 7), rate=1, phase=0.2)
wave(idle, "hat_r", (0, 0, 8), rate=2, phase=0.3)
wave(idle, "hat_l", (0, 0, 8), rate=2, phase=0.6)
wave(idle, "ruff", (0, 14, 0), rate=1)

walk = R.anim("walk", 1.2, loop="loop", override=False)
gait(walk, [("leg_r", "shin_r", 0.0), ("leg_l", "shin_l", 0.5)], swing=30, knee=55)
bob(walk, "hips", 2.0, rate=2)
wave(walk, "torso", (0, 10, 4), rate=1)
wave(walk, "head", (4, -8, -6), rate=1)
juggling_arms(walk, 2)
for i in range(5):
    cascade(walk, i, rx=15, ry=13, cy=64, z=-14)

CROUCH = {"hips@p": moved(0, -20, 0), "leg_r": (-70, 0, 6), "shin_r": (135, 0, 0), "leg_l": (-70, 0, -6),
          "shin_l": (135, 0, 0), "torso": (34, 0, 0), "head": (30, 0, 0)}


def arms(x, z=0, fx=None, x2=None, z2=None):
    """The same pose on both sides; z spreads outward."""
    out = {}
    for s, side in SIDES:
        out["arm_" + side] = (x, 0, z * s)
        out["fore_" + side] = (x * 0.4 if fx is None else fx, 0, 0)
        out["arm2_" + side] = (x if x2 is None else x2, 0, (z if z2 is None else z2) * s)
        out["fore2_" + side] = (x * 0.4 if fx is None else fx, 0, 0)
    return out


spawn = R.anim("spawn", 2.0)
seq(spawn, [
    (0.0, dict(CROUCH, **arms(-20, 0, -110))),
    (0.5, dict(CROUCH, **arms(-30, 0, -120))),
    (1.1, dict({"hips@p": moved(0, 5, 0), "torso": (-14, 0, 0), "head": (-18, 0, 0)}, **arms(-20, 95, -10, -40, 60))),
    (1.45, dict({"hips@p": moved(0, -3, 0), "torso": (8, 0, 0), "head": (6, 16, 10)}, **arms(-30, 50, -60))),
    (2.0, {}),
])
for i in range(5):
    def up(t, i=i):
        k = smooth(seg(t, 0.5 + 0.08 * i, 1.2 + 0.08 * i))
        u = TAU * (i / 5.0 + 0.3 * seg(t, 1.2, 2.0))
        high = (22 * math.sin(u), 70 + 14 * math.cos(u), -14)
        low = (RESTS[i][0] * 0.4, 4, -12)
        rest = (17 * math.sin(TAU * i / 5.0), 55 + 17 * math.cos(TAU * i / 5.0), -18)
        mid = tuple(low[c] + (high[c] - low[c]) * k for c in range(3))
        m = smooth(seg(t, 1.5, 2.0))
        return tuple(mid[c] + (rest[c] - mid[c]) * m for c in range(3))
    path(spawn, i, up)

# Toss: three moons leave the hands at 1.0, 1.35 and 1.7
toss = R.anim("toss", 3.0)
seq(toss, [
    (0.0, arms(-24, 0, -60)),
    (0.7, dict({"torso": (-14, 26, 0), "head": (-10, -18, 0), "hips@p": moved(0, -2, 0)},
               **arms(-140, 30, -40, -60, 40))),
    (1.0, {"torso": (16, -24, 0), "head": (6, 16, 0), "arm_r": (-95, 0, 10), "fore_r": (-10, 0, 0),
           "arm_l": (-150, 0, -30), "fore_l": (-50, 0, 0), "arm2_r": (-40, 0, 20), "arm2_l": (-60, 0, -30)}),
    (1.35, {"torso": (16, 24, 0), "head": (6, -16, 0), "arm_l": (-95, 0, -10), "fore_l": (-10, 0, 0),
            "arm_r": (-40, 0, 10), "fore_r": (-70, 0, 0), "arm2_r": (-150, 0, 34), "arm2_l": (-40, 0, -20)}),
    (1.7, dict({"torso": (30, 0, 0), "head": (14, 0, 0), "hips@p": moved(0, -3, 0)}, **arms(-90, 24, -8))),
    (2.3, dict({"torso": (6, 0, 0)}, **arms(-30, 20, -40))),
    (3.0, arms(-24, 0, -60)),
])
for i, at in ((0, 1.0), (1, 1.35), (2, 1.7)):
    hand = ((14, 62, -8), (-14, 62, -8), (0, 74, -6))[i]

    def fly(t, at=at, hand=hand, i=i):
        if t < at:
            k = smooth(seg(t, 0.0, at - 0.3))
            back = (hand[0], hand[1] + 14, 8)
            w = smooth(seg(t, at - 0.3, at))
            a = tuple(lerp3(RESTS[i][c], back[c], k) for c in range(3))
            return tuple(a[c] + (hand[c] - a[c]) * w for c in range(3))
        k = seg(t, at, at + 0.3)
        if t < 2.5:
            return (hand[0] * (1 - k) + (hand[0] * 1.6) * k, hand[1] + 30 * math.sin(math.pi * k * 0.7),
                    hand[2] - 62 * k)
        w = smooth(seg(t, 2.55, 3.0))
        return tuple(lerp3(hand[c], RESTS[i][c], w) for c in range(3))

    def lerp3(a, b, k):
        return a + (b - a) * k
    path(toss, i, fly)
    toss.key("b%d" % (i + 1), "scale", 0, (1, 1, 1), "linear")
    toss.key("b%d" % (i + 1), "scale", at + 0.22, (1, 1, 1), "linear")
    toss.key("b%d" % (i + 1), "scale", at + 0.3, (0, 0, 0), "linear")
    toss.key("b%d" % (i + 1), "scale", 2.45, (0, 0, 0), "linear")
    toss.key("b%d" % (i + 1), "scale", 2.7, (1, 1, 1), "linear")
for i in (3, 4):
    def ring(t, i=i):
        u = TAU * (t * 0.9 + (i - 3) * 0.5)
        k = smooth(seg(t, 0.0, 0.5)) * (1 - smooth(seg(t, 2.4, 3.0)))
        high = (15 * math.sin(u), 90, 15 * math.cos(u))
        return tuple(RESTS[i][c] + (high[c] - RESTS[i][c]) * k for c in range(3))
    path(toss, i, ring)

# Orbit: it spins with the moons flung wide, low from 1.2 to 3.0 and head high from 3.2 to 4.6
orbit = R.anim("orbit", 4.8)
spread = dict(arms(-10, 66, -6, -14, 40))
seq(orbit, [
    (0.0, {}),
    (0.8, dict({"hips@p": moved(0, -8, 0), "leg_r": (-30, 0, 14), "shin_r": (55, 0, 0), "leg_l": (-30, 0, -14),
                "shin_l": (55, 0, 0), "torso": (24, -40, 0)}, **arms(-50, 20, -90))),
    (1.2, dict({"hips@p": moved(0, -10, 0), "leg_r": (-34, 0, 16), "shin_r": (62, 0, 0), "leg_l": (-34, 0, -16),
                "shin_l": (62, 0, 0), "torso": (30, 0, 0), "head": (14, 0, 0)}, **arms(-34, 56, -10))),
    (2.9, dict({"hips@p": moved(0, -9, 0), "leg_r": (-32, 0, 16), "shin_r": (58, 0, 0), "leg_l": (-32, 0, -16),
                "shin_l": (58, 0, 0), "torso": (26, 0, 0), "head": (10, 0, 0)}, **arms(-30, 60, -10))),
    (3.2, dict({"hips@p": moved(0, 3, 0), "torso": (-6, 0, 0), "head": (-6, 0, 0)}, **spread)),
    (4.5, dict({"hips@p": moved(0, 2, 0), "torso": (-4, 0, 0)}, **spread)),
    (4.8, {}),
])


def spin(t):
    if t < 1.0:
        return (0, -40 * smooth(t / 0.8), 0)
    turns = (min(t, 4.6) - 1.0) / 3.6
    return (0, -40 + 1480 * turns, 0)


orbit.bake("turn", "rotation", spin, dt=0.05)
for i in range(5):
    def fling(t, i=i):
        out = smooth(seg(t, 0.8, 1.2)) * (1 - smooth(seg(t, 4.5, 4.8)))
        u = TAU * i / 5.0
        low = 7 + 46 * smooth(seg(t, 3.0, 3.25))
        wide = (40 * math.sin(u), min(low, 34), 40 * math.cos(u))
        return tuple(RESTS[i][c] + (wide[c] - RESTS[i][c]) * out for c in range(3))
    path(orbit, i, fling)

# Bounce: a great moon is heaved overhead and hurled at 1.25
bounce = R.anim("bounce", 3.2)
seq(bounce, [
    (0.0, {}),
    (0.6, dict({"hips@p": moved(0, -6, 0), "leg_r": (-24, 0, 8), "shin_r": (44, 0, 0), "leg_l": (-24, 0, -8),
                "shin_l": (44, 0, 0), "torso": (-8, 0, 0), "head": (-20, 0, 0)}, **arms(-168, 6, -8, -150, 24))),
    (1.05, dict({"hips@p": moved(0, 2, 0), "torso": (-28, 0, 0), "head": (-22, 0, 0)}, **arms(-190, 6, -14))),
    (1.3, dict({"hips@p": moved(0, -8, 0), "leg_r": (-40, 0, 8), "shin_r": (60, 0, 0), "leg_l": (10, 0, -8),
                "shin_l": (30, 0, 0), "torso": (46, 0, 0), "head": (-12, 0, 0)}, **arms(-70, 8, -6))),
    (1.9, dict({"hips@p": moved(0, -6, 0), "torso": (36, 0, 0)}, **arms(-50, 14, -14))),
    (3.2, {}),
])
for t, y, z, s in ((0.0, 0, 0, 0.0), (0.2, -20, -16, 0.3), (0.7, 6, -2, 1.0), (1.05, 4, 16, 1.05),
                   (1.25, -4, -26, 1.0), (1.45, -74, -66, 1.0)):
    move(bounce, "bigmoon", t, 0, y, z, "linear")
    bounce.key("bigmoon", "scale", t, (s, s, s), "linear")
bounce.key("bigmoon", "scale", 1.55, (0, 0, 0), "linear")
for i in range(5):
    cascade(bounce, i, turns=2, rx=28, ry=10, cy=40, z=-8)

channel = R.anim("channel", 1.6, loop="loop")
juggling_arms(channel, 4)
bob(channel, "hips", 1.6, rate=4)
wave(channel, "torso", (3, 14, 0), rate=2)
wave(channel, "head", (6, 0, 16), rate=2, base=(-16, 0, 0))
wave(channel, "jaw", (14, 0, 0), rate=4, base=(10, 0, 0))
for i in range(5):
    cascade(channel, i, turns=2, rx=24, ry=9, cy=86, z=-6)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, arms(-30, 0, -60)),
    (0.7, dict({"hips@p": moved(0, -14, 0), "leg_r": (-55, 0, 8), "shin_r": (105, 0, 0), "leg_l": (-55, 0, -8),
                "shin_l": (105, 0, 0), "torso": (30, 0, 0), "head": (20, 0, 0)}, **arms(-40, 0, -120))),
    (1.0, dict({"hips@p": moved(0, 6, 0), "torso": (-22, 0, 0), "head": (-28, 0, 0), "jaw": (26, 0, 0)},
               **arms(-170, 40, 0, -120, 80))),
    (1.5, {}),
])
for i in range(5):
    def burst(t, i=i):
        u = TAU * i / 5.0
        gather = smooth(seg(t, 0.0, 0.7)) * (1 - smooth(seg(t, 0.9, 1.0)))
        out = smooth(seg(t, 0.95, 1.25)) * (1 - smooth(seg(t, 1.3, 1.5)))
        mid, far = (6 * math.sin(u), 40, -12), (46 * math.sin(u), 90, 46 * math.cos(u))
        a = tuple(RESTS[i][c] + (mid[c] - RESTS[i][c]) * gather for c in range(3))
        return tuple(a[c] + (far[c] - a[c]) * out for c in range(3))
    path(blast, i, burst)

stunned = R.anim("stunned", 2.0, loop="loop")
base = dict({"hips@p": moved(0, -12, 0), "leg_r": (-60, 0, 20), "shin_r": (100, 0, 0), "leg_l": (-60, 0, -20),
             "shin_l": (100, 0, 0), "torso": (30, 0, 6), "head": (30, 0, 16), "jaw": (18, 0, 0),
             "hat_r": (0, 0, 30), "hat_l": (0, 0, -30)}, **arms(-12, 14, -10))
seq(stunned, [
    (0.0, base),
    (0.5, dict(base, **{"torso": (34, 8, -2), "head": (28, 14, -4)})),
    (1.0, dict(base, **{"torso": (30, 0, -8), "head": (32, 0, -18)})),
    (1.5, dict(base, **{"torso": (34, -8, -2), "head": (28, -14, 0)})),
    (2.0, base),
])
for i in range(5):
    def stars(t, i=i):
        u = TAU * (t / 2.0 + i / 5.0)
        return (17 * math.sin(u), 74 + 3 * math.sin(2 * u), -6 + 17 * math.cos(u))
    path(stunned, i, stars)

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, {}),
    (0.4, dict({"hips@p": moved(0, 2, 0), "torso": (-18, 0, 0), "head": (-30, 0, 0), "jaw": (24, 0, 0)},
               **arms(-150, 30, -20))),
    (1.1, dict({"hips@p": moved(0, -20, 2), "leg_r": (-80, 0, 14), "shin_r": (140, 0, 0), "leg_l": (-80, 0, -14),
                "shin_l": (140, 0, 0), "torso": (38, 0, 8), "head": (36, 0, 18)}, **arms(-18, 20, -18))),
    (1.6, dict({"hips@p": moved(0, -28, 4), "leg_r": (-92, 0, 24), "shin_r": (110, 0, 0), "leg_l": (-92, 0, -24),
                "shin_l": (110, 0, 0), "torso": (62, 0, 10), "head": (40, 0, 30)}, **arms(-70, 34, -10))),
    (2.2, dict({"hips@p": moved(0, -29, 4), "leg_r": (-92, 0, 26), "shin_r": (108, 0, 0), "leg_l": (-92, 0, -26),
                "shin_l": (108, 0, 0), "torso": (66, 0, 12), "head": (44, 0, 34), "hat_r": (0, 0, 46),
                "hat_l": (0, 0, -46)}, **arms(-76, 40, -6))),
])
for i in range(5):
    def fall(t, i=i):
        u = TAU * i / 5.0
        high = (14 * math.sin(u), 92, -10 + 10 * math.cos(u))
        hit = (10 * math.sin(u), 44 - 5 * i, -20)
        floor = (30 * math.sin(u), 4, -22 + 14 * math.cos(u))
        k = smooth(seg(t, 0.0, 0.5))
        a = tuple(RESTS[i][c] + (high[c] - RESTS[i][c]) * k for c in range(3))
        d = seg(t, 0.6 + 0.12 * i, 1.1 + 0.12 * i)
        if d <= 0:
            return a
        if d < 0.5:
            w = (d * 2) ** 2
            return tuple(a[c] + (hit[c] - a[c]) * w for c in range(3))
        w = d * 2 - 1
        p = tuple(hit[c] + (floor[c] - hit[c]) * w for c in range(3))
        return (p[0], p[1] + 14 * math.sin(math.pi * w), p[2])
    path(death, i, fall)

R.hide_unused(("bigmoon",))

SHOTS = {"spawn": [0, 0.5, 1.1, 1.45, 2.0], "idle": [0, 0.5, 1.0, 1.5], "walk": [0, 0.3, 0.6, 0.9],
         "toss": [0.7, 1.0, 1.35, 1.7, 2.3], "orbit": [0.8, 1.5, 2.4, 3.6, 4.4], "bounce": [0.6, 1.05, 1.3, 1.45, 2.2],
         "channel": [0, 0.4, 0.8], "blast": [0.7, 1.0, 1.25], "stunned": [0, 0.7, 1.4], "death": [0.4, 1.1, 1.6, 2.2]}

if __name__ == "__main__":
    finish(R, (7, 7, 2), SHOTS, (0, 48, -6), 56, yaw=32, pitch=12)
