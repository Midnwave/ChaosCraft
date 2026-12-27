#!/usr/bin/env python3
"""Winch Golem: a squat dockyard golem built round a chain drum, with two grapple claws it can
fire out and reel back in (cc_winch_golem).

Front is -Z, the model's right hand side is +X. About 5 blocks tall. The timings here are the
ones WinchGolem.java uses.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_rig import (Rig, blocks, hitbox_and_shadow, lerp, reduce_keys, seg, smooth,  # noqa: E402
                    vadd, vlen, vlerp, vmul, vnorm, vsub)
from me_boss_kit import aim, chain_bones, keyed, lay_chain, octa, place, polar, times  # noqa: E402
import me_preview  # noqa: E402

R = Rig("cc_winch_golem")
R.share_textures = True
TAU = 2 * math.pi
DOWN = (0.0, -1.0, 0.0)
PORT = 27.0                     # height of the socket under each hand, where the claws sit
LINKS, LINK_LEN, LINK_PITCH = 16, 9.0, 6.6

R.bone("root", (0, 0, 0))
R.bone("turn", (0, 0, 0), "root")
SIDES = ((1, "r"), (-1, "l"))


def sbox(bone, s, x0, x1, y0, y1, z0, z1, mat, **kw):
    R.box(bone, (x0 * s, y0, z0), (x1 * s, y1, z1), mat, **kw)


# ---------------------------------------------------------------- legs: hydraulic pistons
for s, side in SIDES:
    leg, shin = "leg_" + side, "shin_" + side
    R.bone(leg, (11 * s, 28, 0), "turn")
    R.bone(shin, (11 * s, 17, 0), leg)
    sbox(leg, s, 6.4, 15.6, 17, 29, -5, 5, "crane_dark")
    sbox(leg, s, 8.4, 13.6, 14, 18, -3, 3, "iron_band")
    sbox(leg, s, 14.6, 17, 19, 27, -2.4, 2.4, "iron")
    sbox(shin, s, 5.6, 16.4, 6, 17.4, -6, 6, "crane")
    sbox(shin, s, 5.2, 16.8, 13.4, 16, -6.6, 6.6, "hazard")
    sbox(shin, s, 8, 14, 16, 20, -7.4, -4.6, "brass")                       # knee cap
    sbox(shin, s, 9.6, 12.4, 6, 14, 6, 8.4, "iron")                        # calf piston
    sbox(shin, s, 4.2, 18, 0, 6.4, -11, 8, "iron_dark")
    sbox(shin, s, 4.8, 17.4, 4.6, 7.6, -9, 7, "iron_band")
    for x in (5, 9.8, 14.6):                                              # toe plates
        sbox(shin, s, x, x + 2.6, 0, 3.4, -13.4, -10.6, "iron")

# ---------------------------------------------------------------- pelvis
R.bone("hips", (0, 28, 0), "turn")
R.box("hips", (-13, 25.6, -7.4), (13, 34, 7.4), "iron_dark")
R.box("hips", (-13.8, 30, -8.2), (13.8, 33, 8.2), "iron_band")
R.box("hips", (-5, 22, -9), (5, 31, -7.4), "crane_dark")
R.box("hips", (-2.4, 24, -10), (2.4, 28.6, -9), "brass")
for s, side in SIDES:
    octa(R, "hips", (13.6 * s, 29, 0), 4.2, 1.4, "brass", axis="x")

# ---------------------------------------------------------------- torso: a frame round the drum
R.bone("torso", (0, 34, 0), "hips")
R.box("torso", (-17, 33.4, -11), (17, 39.6, 11), "crane_dark")
R.box("torso", (-17.4, 34.6, -11.6), (17.4, 38.2, -10.6), "hazard")
for s, side in SIDES:
    sbox("torso", s, 14.4, 20.4, 39.6, 59, -11.4, 10.6, "crane")
    sbox("torso", s, 13.8, 21, 45.6, 50.4, -12, 11.2, "iron_band")
    for y in (41.6, 55.4):
        for z in (-9.6, -0.8, 8):
            sbox("torso", s, 20.2, 21.6, y - 1, y + 1, z - 1, z + 1, "iron_rivet")
R.box("torso", (-21.6, 58, -11.8), (21.6, 68, 11), "crane")
R.box("torso", (-22.2, 60, -12.6), (22.2, 63.4, -11.6), "hazard")
R.box("torso", (-19, 67.6, -9.6), (19, 70.4, 9), "crane_dark")
R.box("torso", (-13, 40, 6.4), (13, 57.6, 8.4), "black")
R.box("torso", (-11, 42, 5.8), (11, 55.6, 6.8), "amber")                    # the furnace
for x in (-8, -2.7, 2.7, 8):
    R.box("torso", (x - 0.8, 41, 4.8), (x + 0.8, 57, 6.2), "iron_dark")
R.box("torso", (-12, 40, -12.6), (-6, 43.4, -10.8), "brass")                # fairlead rollers
R.box("torso", (6, 40, -12.6), (12, 43.4, -10.8), "brass")

DRUM = (0, 48.6, -4.6)
R.bone("drum", DRUM, "torso")
octa(R, "drum", DRUM, 6.6, 13.4, "iron_dark", axis="x")
for i, x in enumerate((-10.5, -7, -3.5, 0, 3.5, 7, 10.5)):                  # the wound chain
    radius = 8.4 if i % 2 else 9.0
    octa(R, "drum", (x, DRUM[1], DRUM[2]), radius, 1.3, "iron_dark" if i % 2 else "rust", axis="x")
    for k in range(8):                                                     # link backs, staggered ring by ring
        r = math.radians(k * 45 + (22.5 if i % 2 else 0))
        R.cbox("drum", (x, DRUM[1] + (radius + 0.7) * math.cos(r), DRUM[2] + (radius + 0.7) * math.sin(r)),
               (2.2, 3.4, 1.8) if abs(math.sin(r)) > 0.8 else (2.2, 2.2, 2.2), "iron" if i % 2 else "iron_dark",
               rot=None if abs(math.sin(r)) > 0.8 else ("x", 45))
for s in (-1, 1):
    octa(R, "drum", (13.4 * s, DRUM[1], DRUM[2]), 10.8, 0.9, "brass", axis="x")

for s, side in SIDES:
    n = "gear_" + side
    c = (22.6 * s, 48.6, -2)
    R.bone(n, c, "torso")
    octa(R, n, c, 8.2, 1.3, "iron", axis="x")
    octa(R, n, (c[0] + 1.2 * s, c[1], c[2]), 3.4, 1.4, "brass", axis="x")
    for a in range(0, 360, 45):
        r = math.radians(a)
        R.cbox(n, (c[0], c[1] + 9 * math.cos(r), c[2] + 9 * math.sin(r)), (2.6, 2.8, 2.8), "iron_dark",
               rot=("x", 45) if a % 90 else None)
    R.box(n, (c[0] + 2.2 * s, c[1] - 0.9, c[2] - 6), (c[0] + 3.2 * s, c[1] + 0.9, c[2] + 6), "rust")

# ---------------------------------------------------------------- boiler, stacks and valve
R.bone("boiler", (0, 50, 14), "torso")
octa(R, "boiler", (0, 50, 15), 8.6, 13, "copper_dark", axis="x")
for x in (-9, 0, 9):
    octa(R, "boiler", (x, 50, 15), 9.2, 1.1, "brass", axis="x")
for s, side in SIDES:
    n = "stack_" + side
    R.bone(n, (11 * s, 64, 12), "torso")
    octa(R, n, (11 * s, 71, 12), 3.8, 8.5, "iron_dark")
    octa(R, n, (11 * s, 80, 12), 4.8, 1.6, "rust")
    octa(R, n, (11 * s, 72, 12), 4.4, 0.8, "iron_band")
    octa(R, n, (11 * s, 81.8, 12), 2.8, 0.2, "amber")
R.bone("valve", (0, 62, 13), "torso")
octa(R, "valve", (0, 62, 13.4), 5.6, 0.7, "rust", axis="z")
R.box("valve", (-5.2, 61.3, 14), (5.2, 62.7, 15.2), "iron")
R.box("valve", (-0.7, 56.8, 14), (0.7, 67.2, 15.2), "iron")

# ---------------------------------------------------------------- the lamp head
R.bone("head", (0, 70, -4), "torso")
R.box("head", (-7, 69.6, -9), (7, 73, 3), "iron_dark")
R.box("head", (-9, 72, -12), (9, 84, 3), "crane")
R.box("head", (-10, 82.4, -13.8), (10, 85.4, 4), "iron_band")                  # brow
R.box("head", (-6, 85.2, -8), (6, 87, 1), "crane_dark")
for s in (-1, 1):
    octa(R, "head", (9.6 * s, 77.6, -4), 3.4, 1.0, "brass", axis="x")
    R.box("head", (9 * s, 76.6, -5), (12.4 * s, 78.6, -3), "iron")
R.bone("eye", (0, 77.4, -12.4), "head")
octa(R, "head", (0, 77.4, -12.2), 5.8, 0.9, "brass", axis="z")
octa(R, "head", (0, 77.4, -12.8), 4.4, 0.5, "black", axis="z")
octa(R, "eye", (0, 77.4, -13.3), 3.4, 0.4, "amber", axis="z")
R.box("eye", (-1.2, 76.2, -14.2), (1.2, 78.6, -13.6), "goldglow")
for x in (-6.6, -3.1, 0.4, 3.9):                                              # jaw grate
    R.box("head", (x, 70.4, -13), (x + 2.4, 72.4, -11.6), "iron")

# ---------------------------------------------------------------- shoulders, pulleys and arms
for s, side in SIDES:
    pul = "pulley_" + side
    R.bone(pul, (25 * s, 66, 0), "torso")
    octa(R, pul, (25.4 * s, 66, 0), 8.2, 2.4, "iron_dark", axis="x")
    for off in (-2.6, 2.6):
        octa(R, pul, (25.4 * s + off, 66, 0), 9.4, 0.7, "crane", axis="x")
    octa(R, pul, (29 * s, 66, 0), 3.0, 1.0, "brass", axis="x")
    R.box(pul, (28.4 * s, 65.2, -7), (29.6 * s, 66.8, 7), "rust")
    arm, fore, hand = "arm_" + side, "forearm_" + side, "hand_" + side
    R.bone(arm, (25 * s, 62, 0), "torso")
    R.bone(fore, (25.5 * s, 47, 0), arm)
    R.bone(hand, (25.5 * s, 32, 0), fore)
    sbox(arm, s, 21.6, 29, 46, 63, -4.4, 4.4, "iron_band")
    sbox(arm, s, 22.4, 28.2, 50, 60, -5.4, 5.4, "crane_dark")
    sbox(fore, s, 19.6, 31.4, 33, 48, -6.6, 6.6, "crane")
    sbox(fore, s, 19, 32, 35, 38.4, -7.2, 7.2, "hazard")
    sbox(fore, s, 19, 32, 44.4, 47, -7.2, 7.2, "iron_band")
    octa(R, fore, (32.4 * s, 41.6, 0), 3.6, 1.2, "brass", axis="x")
    sbox(hand, s, 21.6, 29.4, 29, 33.4, -4.4, 4.4, "iron_dark")
    sbox(hand, s, 21, 30, 26.6, 29.4, -5, 5, "brass")

# ---------------------------------------------------------------- claws and their chains
CLAW = (0.0, -30.0, 0.0)


def build_claw(side):
    n = "claw_" + side
    R.bone(n, CLAW, "root")
    cx, cy, cz = CLAW
    R.box(n, (-2.2, cy - 4, -2.2), (2.2, cy + 1, 2.2), "iron_dark")
    octa(R, n, (0, cy - 7, 0), 4.8, 3.2, "crane_dark")
    octa(R, n, (0, cy - 7.6, 0), 5.3, 1.0, "brass")
    R.box(n, (-1.6, cy - 13, -1.6), (1.6, cy - 10, 1.6), "amber")
    jaws = []
    for tag, axis, sign in (("o", "x", 1), ("i", "x", -1), ("b", "z", 1), ("f", "z", -1)):
        jaw = "%s_%s" % (n, tag)

        def at(u, y, v, axis=axis, sign=sign):
            return (sign * u, cy + y, v) if axis == "x" else (v, cy + y, sign * u)

        R.bone(jaw, at(3.6, -8, 0), n)
        R.box(jaw, at(3, -10.6, -1.5), at(9.4, -7.6, 1.5), "iron")
        R.box(jaw, at(7.2, -18.4, -1.4), at(10.2, -9.4, 1.4), "iron")
        R.cbox(jaw, at(7.6, -19.2, 0), (3.2, 3.2, 3.0) if axis == "x" else (3.0, 3.2, 3.2), "iron_dark",
               rot=("z" if axis == "x" else "x", 45))
        R.box(jaw, at(4.6, -22, -0.8), at(6.6, -18.6, 0.8), "bone")
        jaws.append((jaw, axis, sign))
    return jaws


JAWS = {side: build_claw(side) for s, side in SIDES}
CHAIN = {side: chain_bones(R, "ch" + side, LINKS, LINK_LEN, 4.4, 1.5, ("iron", "iron_dark"), at=(0, -30, 0))
         for s, side in SIDES}

hitbox_and_shadow(R, 34, 74, 58, 46)


# ---------------------------------------------------------------- posing helpers
def pose(a, t, arm=(-8, 0, 6), fore=(-10, 0, 0), arm_l=None, fore_l=None, torso=(0, 0, 0), head=(0, 0, 0),
         hips=(0, 0, 0), drop=0.0):
    la = arm_l if arm_l else (arm[0], -arm[1], -arm[2])
    lf = fore_l if fore_l else fore
    a.key("arm_r", "rotation", t, arm)
    a.key("forearm_r", "rotation", t, fore)
    a.key("arm_l", "rotation", t, la)
    a.key("forearm_l", "rotation", t, lf)
    a.key("torso", "rotation", t, torso)
    a.key("head", "rotation", t, head)
    a.key("hips", "rotation", t, hips)
    a.key("hips", "position", t, (0, drop, 0))


def legs(a, t, thigh_r=0, shin_r=0, thigh_l=0, shin_l=0, splay=5):
    a.key("leg_r", "rotation", t, (thigh_r, 0, splay))
    a.key("leg_l", "rotation", t, (thigh_l, 0, -splay))
    a.key("shin_r", "rotation", t, (shin_r, 0, -splay))
    a.key("shin_l", "rotation", t, (shin_l, 0, splay))


def port(a, t, side):
    s = 1 if side == "r" else -1
    return R.point("hand_" + side, a, t, (25.5 * s, PORT, 0))


def arm_down(a, t, side):
    s = 1 if side == "r" else -1
    return vnorm(vsub(R.point("hand_" + side, a, t, (25.5 * s, 0, 0)), port(a, t, side)))


def resting(eye, down):
    """A claw that would hang through the floor lies forward along it instead."""
    if eye[1] + down[1] * 22 >= 1.0:
        return down
    y = -max(0.0, min(1.0, (eye[1] - 2.0) / 22.0))
    flat = vnorm((down[0], 0.0, down[2] - 0.6))
    h = math.sqrt(1 - y * y)
    return (flat[0] * h, y, flat[2] * h)


def spin(a, drum_fn, dt=0.05):
    """The drum turns by drum_fn(t) degrees; gears and pulleys follow it."""
    a.bake("drum", "rotation", lambda t: (drum_fn(t), 0, 0), dt=dt, tol=4.0)
    for side in ("r", "l"):
        a.bake("gear_" + side, "rotation", lambda t: (-drum_fn(t) * 0.75, 0, 0), dt=dt, tol=4.0)
        a.bake("pulley_" + side, "rotation", lambda t: (drum_fn(t) * 0.5, 0, 0), dt=dt, tol=4.0)


def claws(a, fire=None, dt=0.05):
    """fire(side, t) -> None while the claw is in its socket, else (eye position, direction, chain points,
    jaw opening in degrees)."""
    for s, side in SIDES:
        cache = {}

        def state(t, side=side, cache=cache):
            key = round(t, 4)
            if key not in cache:
                got = fire(side, t) if fire else None
                if got is None:
                    got = (port(a, t, side), resting(port(a, t, side), arm_down(a, t, side)), [], 8.0)
                cache[key] = got
            return cache[key]

        place(R, a, "claw_" + side, lambda t: state(t)[0], dt=dt)
        aim(R, a, "claw_" + side, lambda t: state(t)[1], dt=dt)
        for jaw, axis, sign in JAWS[side]:
            if axis == "x":
                a.bake(jaw, "rotation", lambda t, sign=sign: (0, 0, sign * state(t)[3]), dt=dt)
            else:
                a.bake(jaw, "rotation", lambda t, sign=sign: (sign * state(t)[3], 0, 0), dt=dt)

        def path(t, side=side, state=state):
            eye, _, via, _ = state(t)
            return [port(a, t, side)] + via + [eye]

        def loose(t, side=side, state=state):
            return vlen(vsub(state(t)[0], port(a, t, side))) > 6.0

        lay_chain(R, a, CHAIN[side], path, LINK_PITCH, dt=dt, visible=loose)


def ground(angle, radius, y=2.2):
    """A point by heading (degrees, + = the golem's right) and distance in blocks."""
    return polar(angle, radius * 16.0, y)


def outward(angle, down=0.35):
    r = math.radians(angle)
    return vnorm((math.sin(r), -down, -math.cos(r)))


def flare(a, t0=0.0, t1=None, amp=0.08, rate=9.0, base=1.0):
    a.bake("eye", "scale", lambda t: (base + math.sin(t * rate) * amp,) * 3, t0=t0, t1=t1, dt=0.05)


# ---------------------------------------------------------------- idle
idle = R.anim("idle", 2.4, loop="loop", override=False)
for t, k, look in ((0, 0, 0), (0.6, 0.7, 10), (1.2, 1, 0), (1.8, 0.7, -10), (2.4, 0, 0)):
    pose(idle, t, arm=(-8 - 3 * k, 0, 6 + 2 * k), fore=(-10 - 4 * k, 0, 0), torso=(2 * k, 0, 0),
         head=(2 * k, look, 0), drop=-0.8 * k)
    legs(idle, t)
spin(idle, lambda t: 24 * math.sin(TAU * t / 2.4), dt=0.1)
flare(idle, rate=TAU / 1.2)
claws(idle, dt=0.2)

# ---------------------------------------------------------------- walk
walk = R.anim("walk", 1.6, loop="loop", override=False)
for t, tr, sr, tl, sl, bob, sway in ((0, -24, 4, 22, 12, -1.6, -5), (0.4, -2, 2, -6, 46, 0.8, 0),
                                     (0.8, 22, 12, -24, 4, -1.6, 5), (1.2, -6, 46, -2, 2, 0.8, 0),
                                     (1.6, -24, 4, 22, 12, -1.6, -5)):
    legs(walk, t, tr, sr, tl, sl, splay=4)
    pose(walk, t, arm=(-8 + tl * 0.7, 0, 8), arm_l=(-8 + tr * 0.7, 0, -8), fore=(-14, 0, 0), torso=(6, sway, -sway * 0.4),
         head=(-5, -sway * 0.6, 0), drop=bob)
spin(walk, lambda t: 30 * math.sin(TAU * t / 1.6))
flare(walk, rate=TAU / 0.8)
claws(walk, dt=0.1)

# ---------------------------------------------------------------- spawn
spawn = R.anim("spawn", 2.4)
for t, drop, bow, head, th, sh, ax, az, fx in ((0, -17, 26, 34, -64, 104, -18, 26, -20),
                                               (0.6, -17, 26, 34, -64, 104, -18, 26, -20),
                                               (1.3, 1, -10, -16, 4, 0, 6, 34, -30),
                                               (1.65, -4, 8, 6, -20, 34, -66, -6, -44),
                                               (1.9, 0, -4, -4, -4, 6, -54, 14, -30),
                                               (2.4, 0, 0, 0, 0, 0, -8, 6, -10)):
    pose(spawn, t, arm=(ax, 0, az), fore=(fx, 0, 0), torso=(bow, 0, 0), head=(head, 0, 0), drop=drop)
    legs(spawn, t, th, sh, th, sh, splay=5 + max(0.0, -drop) * 0.8)
spin(spawn, lambda t: -1080 * smooth(seg(t, 0.25, 1.6)))
spawn.scl("eye", (0, (0, 0, 0)), (0.4, (0, 0, 0)), (0.5, (1.4, 1.4, 1.4)), (0.62, (0, 0, 0)), (0.85, (0.6, 0.6, 0.6)),
          (0.95, (0, 0, 0)), (1.3, (2.0, 2.0, 2.0)), (1.6, (1, 1, 1)), (2.4, (1, 1, 1)))
claws(spawn)
spawn.cues.append({"at": 0.3, "name": "crank", "x": 0, "y": 3.0, "z": 0})
spawn.cues.append({"at": 1.65, "name": "clang", "x": 0, "y": 2.0, "z": 1.5})

# ---------------------------------------------------------------- charge: cast wide, scissor shut, reel yourself in
CHARGE_LEN = 4.0
FIRE, BITE, SNAP, SHUT, GO, ARRIVE, FREE = 1.0, 1.25, 1.7, 2.2, 2.45, 3.25, 3.4
REACH, SPREAD, TRAVEL = 9.0, 32.0, 8.0
charge = R.anim("charge", CHARGE_LEN)
for t, ax, az, fx, bow, head, drop, th, sh in ((0, -8, 6, -10, 0, 0, 0, 0, 0),
                                               (0.55, 36, 30, -54, -12, 6, -2, -10, 20),
                                               (1.0, 50, 38, -66, -16, 10, -2.5, -14, 28),
                                               (1.25, -84, 34, -6, 14, -12, -4, -30, 36),
                                               (1.7, -80, 34, -8, 10, -10, -5, -34, 46),
                                               (2.2, -76, -6, -30, -8, 6, -5, -30, 44),
                                               (2.45, -58, -4, -54, -18, 10, -7, -40, 66),
                                               (2.85, -46, 4, -60, 22, -20, -6, -44, 50),
                                               (3.25, -20, 10, -40, 30, -26, -8, -36, 62),
                                               (3.55, -30, 18, -26, -6, 6, -2, -8, 12),
                                               (4.0, -8, 6, -10, 0, 0, 0, 0, 0)):
    pose(charge, t, arm=(ax, 0, az), fore=(fx, 0, 0), torso=(bow, 0, 0), head=(head, 0, 0), drop=drop)
    legs(charge, t, th, sh, th * 0.3, sh * 0.6, splay=12 if 0 < t < CHARGE_LEN else 5)


def charge_drum(t):
    return (-200 * smooth(seg(t, 0.2, FIRE)) + 900 * seg(t, FIRE, BITE) - 240 * seg(t, SNAP, SHUT)
            - 1600 * smooth(seg(t, GO, ARRIVE)) + 1140 * smooth(seg(t, ARRIVE, 3.9)))


spin(charge, charge_drum)
flare(charge, amp=0.16, rate=18)


def travel(t):
    """Blocks the golem has dragged itself forward."""
    return TRAVEL * smooth(seg(t, GO, ARRIVE))


def anchor_angle(side, t):
    s = 1 if side == "r" else -1
    return s * lerp(SPREAD, 2.5, smooth(seg(t, SNAP, SHUT)))


def charge_fire(side, t):
    if t < FIRE or t >= 3.8:
        return None
    ang = anchor_angle(side, t)
    anchor = ground(ang, REACH, 15.0)
    anchor = (anchor[0], anchor[1], anchor[2] + travel(t) * 16.0)
    if t < BITE:
        k = seg(t, FIRE, BITE)
        start = port(charge, t, side)
        eye = vlerp(start, anchor, k)
        eye = (eye[0], eye[1] + math.sin(math.pi * k) * 14, eye[2])
        return (eye, outward(ang, 0.15), [], 42.0)
    bite = outward(ang, 1.1)
    low = smooth(seg(t, BITE, BITE + 0.2))
    near, far = max(1.2, 2.2 - travel(t)), max(1.4, REACH - travel(t) - 1.0)
    via = [ground(ang, near, lerp(18.0, 2.4, low)), ground(ang, (near + far) / 2, lerp(16.0, 2.4, low)),
           ground(ang, far, lerp(16.0, 2.4, low))]
    if t >= GO:
        via = [ground(ang, max(0.6, (anchor[2] / -16.0) * 0.5), 6.0)]
    jaw = 42.0 if t < BITE + 0.05 else -12.0
    if t > FREE:
        k = smooth(seg(t, FREE, 3.8))
        eye = vlerp(anchor, port(charge, t, side), k)
        return (eye, vnorm(vlerp(bite, arm_down(charge, t, side), k)), [], lerp(-12.0, 8.0, k))
    return (anchor, bite, via, jaw)


claws(charge, charge_fire)
for s, side in SIDES:
    x = round(REACH * math.sin(math.radians(SPREAD)) * s, 3)
    z = round(REACH * math.cos(math.radians(SPREAD)), 3)
    charge.hits.append({"type": "circle", "from": BITE, "to": BITE + 0.15, "x": x, "z": z, "r": 1.6,
                        "yMin": 0.0, "yMax": 1.8})
    charge.hits.append({"type": "sector", "from": SNAP, "to": SHUT, "x": 0, "z": 0, "rMin": 1.6, "rMax": REACH,
                        "yMin": 0.0, "yMax": 0.55, "angleFrom": SPREAD * s, "angleTo": 2.5 * s, "sweep": True})
for i in range(8):
    k0, k1 = i / 8.0, (i + 1) / 8.0
    t0, t1 = lerp(GO, ARRIVE, k0), lerp(GO, ARRIVE, k1)
    charge.hits.append({"type": "circle", "from": round(t0, 3), "to": round(t1, 3), "x": 0,
                        "z": round(travel((t0 + t1) / 2), 2), "r": 1.9, "yMin": 0.0, "yMax": 3.0})
charge.cues.append({"at": FIRE, "name": "whip", "x": 0, "y": 3.0, "z": 1.0})
charge.cues.append({"at": BITE, "name": "clang", "x": 0, "y": 0, "z": 7.5})
charge.cues.append({"at": SNAP, "name": "crank", "x": 0, "y": 2.0, "z": 0})
charge.cues.append({"at": GO, "name": "roar", "x": 0, "y": 3.0, "z": 0})

# ---------------------------------------------------------------- flail: claws out, spin like a top
FLAIL_LEN = 5.4
RAMP, FULL, EASE = 0.4, 1.2, 4.2
OMEGA = 180.0
flail = R.anim("flail", FLAIL_LEN)


def flail_turn(t):
    """Degrees turned by time t; two whole turns by the end."""
    if t < RAMP:
        return 0.0
    if t < FULL:
        return OMEGA * (t - RAMP) ** 2 / (2 * (FULL - RAMP))
    base = OMEGA * (FULL - RAMP) / 2
    if t < EASE:
        return base + OMEGA * (t - FULL)
    v = min(t - EASE, FLAIL_LEN - EASE)
    return base + OMEGA * (EASE - FULL) + OMEGA * (v - v * v / (2 * (FLAIL_LEN - EASE)))


def flail_radius(t):
    """Blocks from the middle to each claw."""
    if t < RAMP:
        return 1.6
    if t < FULL:
        return lerp(1.6, 5.5, smooth(seg(t, RAMP, FULL)))
    if t <= EASE:
        return 5.5 + 2.5 * math.sin(TAU * (t - FULL) / 2.0)
    return lerp(5.5, 1.6, smooth(seg(t, EASE, 5.0)))


flail.bake("turn", "rotation", lambda t: (0, flail_turn(t), 0), dt=0.05, tol=2.0)
_turn = flail.channels[("turn", "rotation")]
_turn[-2] = (_turn[-2][0], _turn[-2][1], "step")      # 720 degrees is 0: do not unwind on the way out
_turn[-1] = (_turn[-1][0], (0.0, 0.0, 0.0), "linear")

for t, ax, az, fx, bow, drop in ((0, -8, 6, -10, 0, 0), (0.4, 10, 40, -30, -6, -2), (1.2, 0, 86, -4, 10, -4),
                                 (2.2, -4, 90, -2, 12, -5), (3.2, 4, 82, -8, 8, -4), (4.2, -2, 88, -4, 10, -4),
                                 (4.8, -30, 30, -40, -6, -1), (5.4, -8, 6, -10, 0, 0)):
    pose(flail, t, arm=(ax, 0, az), fore=(fx, 0, 0), torso=(bow, 0, 0), head=(-bow, 0, 0), drop=drop)
    w = 1.0 if 0 < t < 5.4 else 0.0
    legs(flail, t, -10 * w, 24 * w, -10 * w, 24 * w, splay=5 + 9 * w)
spin(flail, lambda t: -flail_turn(t) * 1.5)
flare(flail, amp=0.18, rate=20)


def claw_heading(side, t):
    s = 1 if side == "r" else -1
    return flail_turn(t) + 90.0 * s


def flail_fire(side, t):
    if t < RAMP or t > 5.0:
        return None
    ang = claw_heading(side, t)
    rad = flail_radius(t)
    eye = ground(ang, rad, 17.0)
    direction = outward(ang, 0.55)
    w = smooth(seg(t, RAMP, RAMP + 0.3)) * (1 - smooth(seg(t, 4.7, 5.0)))
    eye = vlerp(port(flail, t, side), eye, w)
    direction = vnorm(vlerp(arm_down(flail, t, side), direction, w))
    low = smooth(seg(t, 0.9, 1.3)) * (1 - smooth(seg(t, EASE, 4.6)))
    via = []
    for r in (min(2.3, rad * 0.5), min(2.3, rad * 0.5) + (rad - 2.3) * 0.45, rad - 0.7):
        p = ground(ang, max(0.8, r), 3.0)
        straight = vlerp(port(flail, t, side), eye, max(0.0, min(1.0, r / max(rad, 0.1))))
        via.append(vlerp(straight, p, low * w))
    return (eye, direction, via, 30.0)


claws(flail, flail_fire)
steps = 30
for i in range(steps):
    t0 = FULL + (EASE - FULL) * i / steps
    t1 = FULL + (EASE - FULL) * (i + 1) / steps
    for side in ("r", "l"):
        a0, a1 = claw_heading(side, t0), claw_heading(side, t1)
        rad = flail_radius((t0 + t1) / 2)
        mid = math.radians((a0 + a1) / 2)
        flail.hits.append({"type": "circle", "from": round(t0, 3), "to": round(t1, 3),
                           "x": round(rad * math.sin(mid), 2), "z": round(rad * math.cos(mid), 2), "r": 1.1,
                           "yMin": 0.0, "yMax": 1.8})
        flail.hits.append({"type": "sector", "from": round(t0, 3), "to": round(t1, 3), "x": 0, "z": 0,
                           "rMin": 1.6, "rMax": round(max(1.8, rad - 0.8), 2), "yMin": 0.0, "yMax": 0.55,
                           "angleFrom": round(a0, 1), "angleTo": round(a1, 1), "sweep": False})
flail.cues.append({"at": RAMP, "name": "crank", "x": 0, "y": 3.0, "z": 0})
flail.cues.append({"at": FULL, "name": "whoosh", "x": 0, "y": 1.0, "z": 3.0})

# ---------------------------------------------------------------- haul: drag everything in, burst, pay it back out
HAUL_LEN = 5.0
SLAM, BURST, PAY, SPIKES = 0.8, 2.4, 2.8, 4.4
haul = R.anim("haul", HAUL_LEN)
for t, ax, az, fx, bow, head, drop, th, sh in ((0, -8, 6, -10, 0, 0, 0, 0, 0),
                                               (0.5, -150, 20, -20, -16, -8, 0.5, 0, 0),
                                               (0.8, -38, 14, -30, 30, 8, -7, -40, 60),
                                               (1.2, -62, 10, -56, -4, -6, -6, -30, 50),
                                               (1.6, -34, 16, -74, -16, -10, -6, -34, 56),
                                               (2.0, -20, 20, -92, -22, -14, -7, -38, 60),
                                               (2.2, -154, 26, -16, -20, -20, 1, -4, 4),
                                               (2.4, -30, 30, -8, 34, 6, -9, -46, 70),
                                               (2.8, -40, 26, -70, 6, 0, -4, -20, 36),
                                               (3.3, -86, 36, -14, -2, 0, -3, -18, 30),
                                               (3.8, -70, 56, -60, -8, -4, -3, -18, 30),
                                               (4.15, -96, 62, -10, -14, -12, 1, -54, 70),
                                               (4.4, -30, 40, -20, 22, 6, -7, -18, 44),
                                               (5.0, -8, 6, -10, 0, 0, 0, 0, 0)):
    pose(haul, t, arm=(ax, 0, az), fore=(fx, 0, 0), torso=(bow, 0, 0), head=(head, 0, 0), drop=drop)
    wide = 14 if 0 < t < HAUL_LEN else 5
    if abs(t - 4.15) < 0.01:
        legs(haul, t, th, sh, 0, 10, splay=wide)        # one foot raised for the stamp
    else:
        legs(haul, t, th, sh, th, sh, splay=wide)
spin(haul, lambda t: -1800 * smooth(seg(t, SLAM, BURST)) + 2160 * smooth(seg(t, PAY, SPIKES)) - 360 * seg(t, 4.4, 4.9))
haul.scl("eye", (0, (1, 1, 1)), (0.8, (1.8, 1.8, 1.8)), (2.0, (2.2, 2.2, 2.2)), (2.4, (3.0, 3.0, 3.0)),
         (2.7, (1, 1, 1)), (4.2, (1.6, 1.6, 1.6)), (4.4, (2.6, 2.6, 2.6)), (5.0, (1, 1, 1)))
claws(haul)
for i in range(6):
    haul.hits.append({"type": "circle", "from": round(BURST + i * 0.03, 3), "to": round(BURST + 0.03 + i * 0.03, 3),
                      "x": 0, "z": 0, "r": 5.5, "yMin": 0.0, "yMax": 2.5})
haul.hits.append({"type": "sector", "from": SPIKES, "to": SPIKES + 0.3, "x": 0, "z": 0, "rMin": 4.0, "rMax": 11.0,
                  "yMin": 0.0, "yMax": 1.8, "angleFrom": -180.0, "angleTo": 180.0, "sweep": False})
haul.cues.append({"at": SLAM, "name": "clang", "x": 0, "y": 0, "z": 1.5})
haul.cues.append({"at": BURST, "name": "burst", "x": 0, "y": 0, "z": 0})
haul.cues.append({"at": PAY, "name": "crank", "x": 0, "y": 3.0, "z": 0})
haul.cues.append({"at": SPIKES, "name": "clang", "x": 0, "y": 0, "z": 0})

# ---------------------------------------------------------------- death: the drum runs away with itself
death = R.anim("death", 2.0, loop="hold")
for t, ax, az, fx, bow, head, drop, th, sh, tz in ((0, -8, 6, -10, 0, 0, 0, 0, 0, 0),
                                                   (0.2, -70, 60, -20, -18, -20, 1, 0, 0, 0),
                                                   (0.55, -30, 40, -50, 10, 14, -3, -20, 40, 5),
                                                   (0.85, -84, 66, -10, -20, -24, -1, -10, 24, -6),
                                                   (1.25, -6, 30, -30, 30, 26, -13, -70, 104, 4),
                                                   (1.6, 14, 34, -16, 52, 34, -17, -80, 112, 9),
                                                   (2.0, 18, 36, -14, 56, 40, -18, -82, 114, 10)):
    pose(death, t, arm=(ax, 0, az), fore=(fx, 0, 0), torso=(bow, 0, tz), head=(head, 0, -tz * 1.5), drop=drop)
    legs(death, t, th, sh, th * 0.85, sh * 0.9, splay=14)
spin(death, lambda t: 2400 * smooth(seg(t, 0.0, 1.4)) + 60 * math.sin(t * 30) * (1 - seg(t, 1.2, 1.5)))
death.scl("eye", (0, (1, 1, 1)), (0.2, (2.8, 2.8, 2.8)), (0.4, (0.3, 0.3, 0.3)), (0.6, (2.2, 2.2, 2.2)),
          (0.9, (0.2, 0.2, 0.2)), (1.1, (1.4, 1.4, 1.4)), (1.45, (0.1, 0.1, 0.1)), (2.0, (0, 0, 0)))
death.rot("stack_r", (0, (0, 0, 0)), (1.2, (0, 0, 0)), (1.6, (14, 0, 24)), (2.0, (16, 0, 30)))
death.rot("stack_l", (0, (0, 0, 0)), (0.9, (0, 0, 0)), (1.4, (8, 0, -20)), (2.0, (10, 0, -26)))


def death_fire(side, t):
    s = 1 if side == "r" else -1
    if t < 0.25:
        return None
    k = smooth(seg(t, 0.25, 1.1))
    end = ground(s * 62, 4.6, 5.0)
    eye = vlerp(port(death, t, side), end, k)
    eye = (eye[0], eye[1] + math.sin(math.pi * seg(t, 0.25, 1.1)) * 46, eye[2])
    d = vnorm(vlerp(DOWN, outward(s * 62, 0.25), k))
    mid = vlerp(port(death, t, side), eye, 0.5)
    mid = (mid[0], max(2.4, mid[1] - 34 * k), mid[2])
    return (eye, d, [mid], lerp(8.0, 46.0, k))


claws(death, death_fire)
death.cues.append({"at": 0.2, "name": "roar", "x": 0, "y": 4.0, "z": 0})
death.cues.append({"at": 1.25, "name": "clang", "x": 0, "y": 0.5, "z": 0})


def previews(only=None):
    mid, half = (0, 42, 0), 60
    if not only:
        me_preview.turnaround("cc_winch_golem", (0, 44, 0), 60, anim="idle", t=0.0)
    wide, top = ((0, 24, -40), 150), ((0, 0, -30), 180)
    shots = {
        "idle": ([0, 0.6, 1.2, 1.8], mid, half, None, 34, 16),
        "walk": ([0, 0.4, 0.8, 1.2], mid, half, None, 60, 12),
        "spawn": ([0, 0.55, 1.3, 1.65, 2.4], mid, 66, None, 34, 16),
        "charge": ([0.9, 1.15, 1.6, 1.95, 2.3, 2.85, 3.25], (0, 20, -70), 150, top, 46, 30),
        "flail": ([0.8, 1.7, 2.2, 2.7, 3.2, 3.7, 4.8], (0, 24, 0), 140, ((0, 0, 0), 160), 30, 36),
        "haul": ([0.5, 0.8, 2.0, 2.2, 2.4, 3.3, 4.15, 4.4], mid, 68, None, 38, 16),
        "death": ([0.2, 0.55, 0.85, 1.25, 2.0], (0, 36, 0), 84, None, 36, 22),
    }
    for name, (ts, centre, h, tv, yaw, pitch) in shots.items():
        if only and name not in only:
            continue
        me_preview.animation("cc_winch_golem", name, ts, centre, h, yaw=yaw, pitch=pitch, top=tv)


if __name__ == "__main__":
    R.export(visible_box=(24, 9, 3))
    args = sys.argv[1:]
    if "--no-preview" not in args:
        previews([x for x in args if not x.startswith("-")] or None)
