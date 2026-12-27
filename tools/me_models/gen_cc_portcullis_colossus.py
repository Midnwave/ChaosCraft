#!/usr/bin/env python3
"""Portcullis Colossus: a gate-barred furnace on legs with fists on chains (cc_portcullis_colossus).

Front is -Z, the model's right hand side is +X. About 6.4 blocks tall.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_rig import (IDENT, Rig, blocks, chain_link, clamp, euler_zyx, hitbox_and_shadow,  # noqa: E402
                    lerp, mat_mul, mat_vec, seg, smooth, vadd, vlen, vlerp, vmul, vnorm, vsub)
import me_preview  # noqa: E402

R = Rig("cc_portcullis_colossus")
R.share_textures = True      # mirrored parts, rubble and chain links reuse atlas space
TAU = 2 * math.pi
SHOULDER_X, SHOULDER_Y = 30.0, 74.0
CUFF_Y = 46.0
FIST_REST = (34.0, 21.0, -5.0)
CHAIN_LINKS, CHUNKS = 5, 24
UNDER = -20.0


def sbox(bone, s, x0, x1, y0, y1, z0, z1, mat, **kw):
    """A box mirrored to side s (+1 right, -1 left); x0/x1 are given for the right side."""
    if "origin" in kw:
        o = kw["origin"]
        kw["origin"] = (o[0] * s, o[1], o[2])
    if "rot" in kw and kw["rot"][0] in ("y", "z"):
        kw["rot"] = (kw["rot"][0], kw["rot"][1] * s)
    R.box(bone, (x0 * s, y0, z0), (x1 * s, y1, z1), mat, **kw)


# ---------------------------------------------------------------- legs and hips
R.bone("root", (0, 0, 0))
SIDES = ((1, "r"), (-1, "l"))
for s, side in SIDES:
    leg, shin = "leg_" + side, "shin_" + side
    R.bone(leg, (12 * s, 34, 0), "root")
    R.bone(shin, (12 * s, 19, 0), leg)
    sbox(leg, s, 6, 19, 20, 35, -7, 7, "stone")
    sbox(leg, s, 5.4, 19.6, 29, 32.4, -7.6, 7.6, "iron_band")
    sbox(leg, s, 8, 17, 22, 27, -8.2, -7, "stone_dark")
    sbox(shin, s, 6.5, 18.5, 4, 20, -6, 6, "iron_dark")
    sbox(shin, s, 7, 18, 15, 22, -9, -5, "iron_rivet")                   # knee plate
    sbox(shin, s, 10.5, 14.5, 17, 21, -10.2, -9, "bone", rot=("z", 45))
    for x in (8, 11.6, 15.2):
        sbox(shin, s, x, x + 1.8, 7, 15, -7, -6, "bar")
    sbox(shin, s, 5.6, 19.4, 5.6, 8.2, -7.4, 6.8, "rust")
    sbox(shin, s, 4, 22, 0, 6, -12, 8, "stone_dark")                      # foot
    sbox(shin, s, 5, 11, 0, 4.4, -16, -12, "stone")
    sbox(shin, s, 12.4, 21, 0, 4.4, -15, -12, "stone")
    sbox(shin, s, 4.6, 21.4, 3.6, 5, -12.6, 8.6, "iron_band")

R.bone("body", (0, 34, 0), "root")
R.box("body", (-19, 33, -9), (19, 40.5, 9), "iron_band")
R.box("body", (-17, 31, -7.5), (17, 33, 7.5), "iron_dark")
R.box("body", (-6, 31.5, -10.6), (6, 41.5, -9), "rust")
R.box("body", (-2.6, 34, -11.4), (2.6, 39, -10.6), "ember")
R.box("body", (-5.5, 21, -10), (5.5, 32, -8.4), "iron_rivet")             # front tasset
R.box("body", (-3.8, 17, -9.8), (3.8, 21, -8.6), "iron_dark")
for x in (-3.4, -0.7, 2.0):
    R.box("body", (x, 18, -10.6), (x + 1.4, 30, -10), "bar")
for s, side in SIDES:
    sbox("body", s, 13, 21, 25, 34, -9.6, -7.6, "stone_dark")
    sbox("body", s, 18.6, 21, 26, 34, -8, 8, "iron_dark")
    for i, (x, y) in enumerate(((7.4, 33), (10.4, 31), (13.4, 32.4))):    # slung chain
        chain_link(R, "body", (x * s, y, -10), 4.6, 3.4, 1.1, "iron", plane="x" if i % 2 == 0 else "z")

# ---------------------------------------------------------------- torso: a furnace behind a gate
R.bone("torso", (0, 40, 0), "body")
R.box("torso", (-20, 40, 5), (20, 80, 10), "stone_dark")                  # back wall
R.box("torso", (-4, 44, 10), (4, 78, 13), "iron")
for y in (48, 58, 68):
    R.box("torso", (-12, y, 10), (12, y + 3, 11.6), "iron_band")
R.box("torso", (-16, 45, 3), (16, 76, 5.2), "soot")                       # furnace back
R.box("torso", (-16, 44, -7), (16, 46, 4), "soot")                        # grate under the coals
R.bone("coals", (0, 46, -1), "torso")
R.box("coals", (-15.6, 46, -6.6), (15.6, 47.8, 3.6), "ember")             # coal bed, dies with the heart
for x, w in ((-11, 5), (-2, 4), (8, 6)):
    R.box("torso", (x, 47, -5), (x + w, 49.4, 1), "soot", rot=("y", 22.5))
R.box("torso", (-22, 38.5, -10), (22, 45, 9), "stone")                    # sill
R.box("torso", (-22.6, 40.6, -10.6), (22.6, 42.6, 9.6), "iron_band")
for s, side in SIDES:
    sbox("torso", s, 16, 24.5, 42, 79, -9, 8, "stone")
    sbox("torso", s, 24.5, 27, 48, 68, -6, 6, "stone_dark")
    for y in (48, 68):
        sbox("torso", s, 15.4, 25, y, y + 4, -10.2, -9, "iron_rivet")
    sbox("torso", s, 17.6, 22.8, 56, 64, -9.8, -9, "stone_dark")
    sbox("torso", s, 15, 16.6, 47, 76, -6, 3, "rust")
R.box("torso", (-25, 75.5, -11), (25, 83, 10), "stone")                   # lintel
R.box("torso", (-25.6, 78.6, -11.6), (25.6, 80.4, 10.6), "iron_band")
R.box("torso", (-7, 74, -12), (7, 79, -11), "rust")

for s, side in SIDES:                                                     # chimneys on the back
    sbox("torso", s, 8, 15, 58, 94, 9.6, 16, "iron_dark")
    for y in (62, 76, 90):
        sbox("torso", s, 7.4, 15.6, y, y + 2.4, 9, 16.6, "iron_band")
    sbox("torso", s, 9.2, 13.8, 94, 95.2, 10.8, 14.8, "ember")
    sbox("torso", s, 9, 14, 66, 72, 16, 16.8, "rust")
R.box("torso", (-9, 45, 10), (9, 57, 11), "ember")                        # stoke hatch
for x in (-9.6, -4.9, -0.7, 3.5, 8.2):
    R.box("torso", (x, 44.4, 11), (x + 1.4, 57.6, 12.4), "bar")
R.box("torso", (-10.4, 57, 10), (10.4, 59.4, 13), "iron_rivet")
R.box("torso", (-10.4, 43, 10), (10.4, 45.4, 13), "iron_rivet")

R.bone("gate", (0, 76, -9), "torso")
for x in (-12, -6, 0, 6, 12):
    R.box("gate", (x - 1.1, 45.4, -10.4), (x + 1.1, 76, -8.2), "bar")
    R.box("gate", (x - 1.1, 43.4, -10), (x + 1.1, 45.6, -8.6), "iron", rot=("z", 45))
for y in (52, 68):
    R.box("gate", (-15.4, y, -11.2), (15.4, y + 2.2, -8), "iron_band")
    for x in (-12, -6, 0, 6, 12):
        R.box("gate", (x - 0.7, y + 0.4, -11.9), (x + 0.7, y + 1.8, -11.2), "iron_rivet")
R.box("gate", (-3, 46.6, -12.6), (3, 52, -10.8), "brass")                 # padlock
R.box("gate", (-2, 52, -12), (-0.8, 55, -11.2), "iron")
R.box("gate", (0.8, 52, -12), (2, 55, -11.2), "iron")
R.box("gate", (-0.6, 48, -13), (0.6, 50.4, -12.6), "black")

R.bone("heart", (0, 60, -1), "torso")
R.box("heart", (-7, 53, -6), (7, 67, 2), "ember")
R.box("heart", (-5, 51.4, -5), (5, 53, 1), "ember")
R.box("heart", (-7.6, 58.8, -6.6), (7.6, 61, 2.6), "iron_dark")
R.box("heart", (-1.1, 52.4, -6.6), (1.1, 67.6, 2.6), "iron_dark")
R.box("heart", (-4, 56, -7.2), (4, 64, -6), "flame", rot=("z", 45))
FLAMES = ((-9, 48, -3, 11), (-4, 66.4, -4, 7), (3.5, 66.4, 0, 9), (9.5, 48, -4, 13))
for i, (x, y, z, h) in enumerate(FLAMES):
    n = "flame%d" % i
    R.bone(n, (x, y, z), "heart")
    R.box(n, (x - 1.8, y, z - 1.4), (x + 1.8, y + h * 0.6, z + 1.4), "flame")
    R.box(n, (x - 1, y + h * 0.55, z - 0.8), (x + 1, y + h, z + 0.8), "flame", rot=("y", 45))

# ---------------------------------------------------------------- shoulders, head, arms
for s, side in SIDES:
    n = "pauldron_" + side
    R.bone(n, (30 * s, 80, 0), "torso")
    sbox(n, s, 22, 43, 74.5, 89, -12, 12, "stone")
    sbox(n, s, 21.4, 43.6, 74, 77, -12.6, 12.6, "iron_band")
    sbox(n, s, 23, 41, 89, 92, -9, 9, "stone_dark")
    sbox(n, s, 27, 37, 92, 95.4, -5.4, 5.4, "stone", rot=("y", 22.5))
    sbox(n, s, 24, 40, 79, 86, -13, -12, "iron_rivet")
    sbox(n, s, 29.6, 34.4, 80, 85, -14.4, -13, "rust", rot=("z", 45))
    sbox(n, s, 43, 45, 78, 87, -6, 6, "iron_dark")
    for z in (-6, 6):
        sbox(n, s, 38.6, 41.6, 90, 99, z - 1.5, z + 1.5, "iron_dark", rot=("z", -22.5), origin=(40, 90, z))
        sbox(n, s, 39.2, 41, 98.4, 102, z - 0.9, z + 0.9, "bone", rot=("z", -22.5), origin=(40, 90, z))
    for i, y in enumerate((72, 67.6, 63.2)):                              # loose chain off the rim
        chain_link(R, n, (40 * s, y, -11.4), 5.6, 3.8, 1.2, "iron", plane="x" if i % 2 == 0 else "z")

R.bone("h_head", (0, 82, -2), "torso")
R.box("h_head", (-6, 80, -7), (6, 86, 4), "iron_dark")
R.box("h_head", (-10, 85, -10), (10, 98, 7), "iron")
R.box("h_head", (-10.8, 93, -12), (10.8, 95.8, -3), "iron_band")
R.box("h_head", (-8, 89, -10.8), (8, 92.2, -9.8), "eye")
R.box("h_head", (-1.1, 86, -11.6), (1.1, 94, -10.4), "iron_dark")
for x in (-6.6, -3.2, 2, 5.4):
    R.box("h_head", (x, 82.6, -11.2), (x + 1.4, 88.4, -10), "bar")
R.box("h_head", (-8.6, 81, -12), (8.6, 83.4, -6), "iron_rivet")
R.box("h_head", (-7, 98, -7), (7, 100, 4), "iron_dark")
R.box("h_head", (-1.4, 100, -8), (1.4, 103, 4), "rust")
for s, side in SIDES:
    sbox("h_head", s, 9.4, 12, 86, 94, -6, 2, "iron_rivet")
    sbox("h_head", s, 10, 13.2, 94, 101, -3, 0.2, "iron_dark", rot=("z", -22.5), origin=(11, 94, -1.4))
    sbox("h_head", s, 10.8, 12.4, 100.4, 105, -2.2, -0.6, "bone", rot=("z", -22.5), origin=(11, 94, -1.4))

for s, side in SIDES:
    n = "arm_" + side
    R.bone(n, (SHOULDER_X * s, SHOULDER_Y, 0), "torso")
    sbox(n, s, 25, 35, 69, 79, -5, 5, "iron_dark")
    sbox(n, s, 24.4, 35.6, 55, 71, -5.6, 5.6, "stone")
    sbox(n, s, 23.8, 36.2, 62, 64.6, -6.2, 6.2, "iron_band")
    sbox(n, s, 23, 37, 48, 56.4, -7, 7, "iron_rivet")
    sbox(n, s, 22.4, 37.6, 48, 50, -7.6, 7.6, "iron_band")
    sbox(n, s, 27, 33, CUFF_Y - 1, 48.4, -3, 3, "iron_dark")

# ---------------------------------------------------------------- chains and fists (world-space bones)
for s, side in SIDES:
    prefix = "chr" if s > 0 else "chl"
    for i in range(CHAIN_LINKS):
        n = "%s%d" % (prefix, i)
        c = (32 * s, 42 - i * 3.6, -2)
        R.bone(n, c, "root")
        chain_link(R, n, c, 8.6, 6.2, 1.9, "iron" if i % 2 == 0 else "iron_dark",
                   plane="x" if i % 2 == 0 else "z")
    n = "fist_" + side
    cx, cy, cz = FIST_REST[0] * s, FIST_REST[1], FIST_REST[2]
    R.bone(n, (cx, cy, cz), "root")

    def fbox(x0, x1, y0, y1, z0, z1, mat, s=s, n=n, cx=cx, **kw):
        R.box(n, (cx + x0 * s, cy + y0, cz + z0), (cx + x1 * s, cy + y1, cz + z1), mat, **kw)

    fbox(-9, 9, -8, 7, -9, 9, "stone")
    fbox(-9.8, 9.8, -2.6, 1.8, -9.8, 9.8, "iron_band")
    fbox(-7.6, 7.6, 7, 9, -7.6, 7.6, "stone_dark")
    fbox(-4, 4, 8.6, 11.4, -3, 3, "iron_dark")
    fbox(-9.4, 9.4, -8.6, -3.4, -11, -9, "iron_rivet")
    fbox(8.6, 11, -5, 4, -5, 5, "iron_rivet")
    for x in (-8.2, -3.8, 0.6, 5):
        fbox(x, x + 3.2, -11, -8, -8.6, 8, "stone_dark")
        fbox(x + 0.6, x + 2.6, -8, -5, -12.6, -10.6, "bone", rot=("x", 45))
    fbox(-1.6, 1.6, -0.2 - 0.2, 4.4, -10.4, -9.6, "ember")

# ---------------------------------------------------------------- shockwave rubble
for i in range(CHUNKS):
    n = "rubble%02d" % i
    R.bone(n, (0, UNDER, 0), rotation=(0, 360.0 * i / CHUNKS, 0))
    w, h = 10 + (i % 3) * 2, 4.4 + (i % 2) * 1.8
    R.cbox(n, (0, UNDER, 0), (w, h, 5), ("floor", "stone", "stone_dark")[i % 3])
    R.cbox(n, (w * 0.22, UNDER + h * 0.35, -1.4), (w * 0.36, h * 0.7, 3.4), "stone_dark", rot=("y", 22.5))
    R.cbox(n, (0, UNDER - h * 0.1, 2.9), (w * 0.82, h * 0.44, 1.0), "ember" if i % 2 == 0 else "warn")

hitbox_and_shadow(R, 44, 92, 80, 50)


# ---------------------------------------------------------------- posing helpers
def aim(direction):
    """Shortest rotation that turns local -Y onto `direction` (no surprise twisting)."""
    d = vnorm(direction)
    axis = (-d[2], 0.0, d[0])
    sn, cs = vlen(axis), -d[1]
    if sn < 1e-6:
        return IDENT if cs > 0 else euler_zyx(180, 0, 0)
    x, y, z = vmul(axis, 1.0 / sn)
    v = 1 - cs
    return ((cs + x * x * v, x * y * v - z * sn, x * z * v + y * sn),
            (y * x * v + z * sn, cs + y * y * v, y * z * v - x * sn),
            (z * x * v - y * sn, z * y * v + x * sn, cs + z * z * v))


def keyframed(table, t):
    """Piecewise smooth lookup: table = [(time, tuple)]."""
    if t <= table[0][0]:
        return table[0][1]
    for (t0, a), (t1, b) in zip(table, table[1:]):
        if t <= t1:
            return vlerp(a, b, smooth((t - t0) / (t1 - t0)))
    return table[-1][1]


def mirror(p, s):
    return (p[0] * s, p[1], p[2])


def bake_rotation(a, bone, matrix_fn, t0=0.0, t1=None, dt=0.05):
    """Key `bone` so that its world orientation follows matrix_fn(t)."""
    prev = [None]

    def fn(t):
        prev[0] = R.keys_for_world_matrix(bone, a, t, matrix_fn(t), prev[0])
        return prev[0]

    a.bake(bone, "rotation", fn, t0=t0, t1=t1, dt=dt)


def bake_world(a, bone, pos_fn, t0=0.0, t1=None, dt=0.05):
    a.bake(bone, "position", lambda t: R.offset_for(bone, a, t, pos_fn(t)), t0=t0, t1=t1, dt=dt)


def limbs(a, fists, weights, chain_on=None, dt=0.05):
    """Arms aim at their fists, chains hang between cuff and fist.
    fists[s](t) -> fist centre; weights[s](t) 1 = fist hangs along the chain, 0 = knuckles down."""
    for s, side in SIDES:
        arm, fist = "arm_" + side, "fist_" + side
        fist_at, weight = fists[s], weights[s]
        shoulder_local = (SHOULDER_X * s, SHOULDER_Y, 0)

        def arm_matrix(t, fist_at=fist_at, shoulder_local=shoulder_local):
            shoulder = R.point("torso", a, t, shoulder_local)
            return aim(vsub(fist_at(t), shoulder))

        bake_rotation(a, arm, arm_matrix, dt=dt)

        def cuff(t, arm=arm, s=s):
            return R.point(arm, a, t, (SHOULDER_X * s, CUFF_Y, 0))

        def fist_matrix(t, fist_at=fist_at, weight=weight, cuff=cuff):
            d = vnorm(vsub(fist_at(t), cuff(t)))
            w = weight(t)
            return aim(vlerp((0, -1, 0), d, w * 0.6))

        bake_world(a, fist, fist_at, dt=dt)
        bake_rotation(a, fist, fist_matrix, dt=dt)

        def curve(t, u, fist_at=fist_at, fist_matrix=fist_matrix, cuff=cuff, s=s):
            p0 = cuff(t)
            p2 = vadd(fist_at(t), mat_vec(fist_matrix(t), (0, 10, 0)))
            slack = clamp(1 - vlen(vsub(p2, p0)) / 40.0)
            p1 = vadd(vlerp(p0, p2, 0.5), (8 * s * slack, -3 * slack, 7 * slack))
            return vlerp(vlerp(p0, p1, u), vlerp(p1, p2, u), u)

        prefix = "chr" if s > 0 else "chl"
        for i in range(CHAIN_LINKS):
            n = "%s%d" % (prefix, i)
            u = (i + 0.5) / CHAIN_LINKS
            bake_world(a, n, lambda t, u=u, curve=curve: curve(t, u), dt=dt)
            bake_rotation(a, n, lambda t, u=u, curve=curve: aim(vsub(curve(t, min(1, u + 0.06)),
                                                                     curve(t, max(0, u - 0.06)))), dt=dt)

            def stretch(t, curve=curve):
                length = sum(vlen(vsub(curve(t, (k + 1) / 8.0), curve(t, k / 8.0))) for k in range(8))
                on = 1.0 if chain_on is None else chain_on(t)
                return (on, on * max(1.0, length / CHAIN_LINKS / 6.6), on)

            a.bake(n, "scale", stretch, dt=dt)
            if chain_on is not None and i == 0:
                a.bake(fist, "scale", lambda t: (chain_on(t),) * 3, dt=dt)


def fire(a, size_fn=lambda t: 1.0, speed=1.0, dt=0.06):
    """Flickering flames and a beating heart. Whole cycles fit the animation length."""
    cycles = TAU / a.length
    beats = max(1, round(a.length * 1.4 * speed))
    a.bake("heart", "scale", lambda t: (size_fn(t) * (1 + 0.09 * max(0, math.sin(cycles * beats * t)) ** 4),) * 3,
           dt=dt)
    for i in range(4):
        k1 = max(1, round(a.length * (2.3 + 0.4 * i) * speed))
        k2 = max(1, round(a.length * (3.7 - 0.3 * i) * speed))

        def flick(t, i=i, k1=k1, k2=k2):
            y = 1 + 0.32 * math.sin(cycles * k1 * t + i) + 0.2 * math.sin(cycles * k2 * t + i * 2.3)
            return (1 - 0.14 * math.sin(cycles * k1 * t + i), y, 1)

        a.bake("flame%d" % i, "scale", flick, dt=dt)


def no_rubble(a):
    for i in range(CHUNKS):
        a.key("rubble%02d" % i, "scale", 0, (0, 0, 0), "step")


def shockwave(a, centre, t0, t1, r_from, r_to, linger=0.12):
    """Rubble chunks riding the expanding ring edge. Returns the timing entry."""
    cx, _, cz = centre
    for i in range(CHUNKS):
        n = "rubble%02d" % i
        ang = math.radians(360.0 * i / CHUNKS)

        def pos(t, i=i, n=n, ang=ang):
            r = lerp(r_from, r_to, seg(t, t0, t1)) * 16
            hop = math.sin(TAU * (t - t0) * 3.2 + i * 2.2)
            h = 4.4 + (i % 2) * 1.8
            return R.offset_for(n, a, t, (cx + math.sin(ang) * r, h * 0.5 - 0.2 + abs(hop) * 2.2,
                                          cz + math.cos(ang) * r))

        a.bake(n, "position", pos, t0=t0, t1=t1 + linger, dt=0.04)
        a.key(n, "position", 0, pos(t0), "step")
        a.key(n, "scale", 0, (0, 0, 0), "step")
        a.key(n, "scale", t0, (1, 1, 1), "linear")
        a.key(n, "scale", t1 - 0.06, (1, 1, 1), "linear")
        a.key(n, "scale", t1 + linger, (0, 0, 0), "linear")
    p = blocks(centre)
    return {"type": "ring", "from": t0, "to": t1, "x": p[0], "z": p[2], "rFrom": r_from, "rTo": r_to,
            "width": 0.9, "yMin": 0.0, "yMax": 0.6}


# ---------------------------------------------------------------- idle
idle = R.anim("idle", 3.0, loop="loop", override=False)
W = TAU / 3.0
idle.bake("torso", "rotation", lambda t: (1.6 * math.sin(W * t), 2.2 * math.sin(W * t + 1.6), 0), dt=0.1)
idle.bake("torso", "position", lambda t: (0, 0.9 * math.sin(W * t), 0), dt=0.1)
idle.bake("h_head", "rotation", lambda t: (2 * math.sin(W * t + 0.8), 11 * math.sin(W * t + 2.6), 0), dt=0.1)
idle.bake("gate", "rotation", lambda t: (-0.8 * max(0, math.sin(W * t * 2)), 0, 0), dt=0.1)
for s, side in SIDES:
    idle.bake("pauldron_" + side, "position", lambda t: (0, 0.7 * math.sin(W * t + 0.5), 0), dt=0.1)
fists = {s: (lambda t, s=s: (s * (FIST_REST[0] + math.sin(W * t + s) * 1.2),
                             FIST_REST[1] + math.sin(W * t + 1.2 * s) * 2.0,
                             FIST_REST[2] + math.cos(W * t + s) * 1.6)) for s, _ in SIDES}
limbs(idle, fists, {1: lambda t: 1.0, -1: lambda t: 1.0}, dt=0.1)
fire(idle)
no_rubble(idle)

# ---------------------------------------------------------------- single slams
STRIKE, IMPACT = 1.2, 1.45


def single_slam(name, s):
    a = R.anim(name, 2.8)
    o = -s
    a.rot("torso", (0, (0, 0, 0)), (0.5, (-6, 12 * s, 3 * s)), (1.0, (-13, 24 * s, 6 * s)),
          (1.2, (-15, 27 * s, 6 * s)), (1.33, (8, 2 * s, 0)), (IMPACT, (31, -20 * s, -5 * s)),
          (1.6, (26, -17 * s, -4 * s)), (2.0, (28, -18 * s, -4 * s)), (2.4, (10, -6 * s, -1 * s)), (2.8, (0, 0, 0)))
    a.rot("h_head", (0, (0, 0, 0)), (1.0, (6, -20 * s, 0)), (IMPACT, (-8, 14 * s, 0)), (2.1, (-4, 10 * s, 0)),
          (2.8, (0, 0, 0)))
    a.pos("body", (0, (0, 0, 0)), (1.0, (0, 1.5, 0)), (IMPACT, (0, -5, 0)), (1.6, (0, -3.4, 0)),
          (2.1, (0, -4, 0)), (2.8, (0, 0, 0)))
    for side in ("r", "l"):
        a.rot("leg_" + side, (0, (0, 0, 0)), (IMPACT, (-14, 0, 0)), (2.0, (-12, 0, 0)), (2.8, (0, 0, 0)))
        a.rot("shin_" + side, (0, (0, 0, 0)), (IMPACT, (22, 0, 0)), (2.0, (19, 0, 0)), (2.8, (0, 0, 0)))
        a.pos("leg_" + side, (0, (0, 0, 0)), (IMPACT, (0, -2.6, 0)), (2.0, (0, -2.2, 0)), (2.8, (0, 0, 0)))
    a.rot("gate", (0, (0, 0, 0)), (IMPACT, (-9, 0, 0)), (1.62, (4, 0, 0)), (1.8, (-5, 0, 0)), (2.0, (1, 0, 0)),
          (2.3, (0, 0, 0)))
    a.rot("pauldron_" + ("r" if s > 0 else "l"), (0, (0, 0, 0)), (1.0, (0, 0, 9 * s)), (IMPACT, (0, 0, -6 * s)),
          (1.65, (0, 0, 2 * s)), (2.0, (0, 0, 0)))
    impact = (34.0, 11.0, -46.0)
    top = (41.0, 113.0, 18.0)

    def hammer(t):
        if t <= STRIKE:
            p = keyframed([(0, FIST_REST), (0.55, (50, 62, 6)), (1.0, top), (STRIKE, (40, 116, 21))], t)
            shake = math.sin(t * 55) * 1.1 * seg(t, 0.85, 1.2)
            return mirror((p[0] + shake, p[1], p[2]), s)
        if t <= IMPACT:
            k = seg(t, STRIKE, IMPACT) ** 1.7
            start, over = (40.0, 116.0, 21.0), (37.0, 96.0, -52.0)
            return mirror(vlerp(vlerp(start, over, k), vlerp(over, impact, k), k), s)
        return mirror(keyframed([(IMPACT, impact), (1.56, (34, 14.5, -46)), (1.7, impact), (2.1, (34, 11, -45)),
                                 (2.45, (40, 30, -24)), (2.8, FIST_REST)], t), s)

    def other(t):
        return mirror(keyframed([(0, FIST_REST), (1.1, (36, 27, -16)), (IMPACT, (42, 30, 12)),
                                 (1.9, (40, 24, 6)), (2.8, FIST_REST)], t), o)

    def cocked(t):
        return 1.0 - seg(t, 1.24, 1.42) + seg(t, 2.15, 2.6)

    limbs(a, {s: hammer, o: other}, {s: cocked, o: lambda t: 1.0}, dt=0.05)
    fire(a, lambda t: 1 + 0.28 * smooth(seg(t, 0.2, 1.2)) * (1 - smooth(seg(t, 1.45, 2.0))), speed=1.8)
    centre = mirror((impact[0], 0.0, impact[2]), s)
    p = blocks(centre)
    a.hits.append({"type": "circle", "from": 1.4, "to": 1.65, "x": p[0], "z": p[2], "r": 1.8,
                   "yMin": 0.0, "yMax": 3.0})
    a.hits.append(shockwave(a, centre, IMPACT, 2.25, 1.4, 7.0))
    a.cues.append({"at": 0.3, "name": "chain_lift", "x": round(2.5 * s, 2), "y": 4.0, "z": 0.0})
    a.cues.append({"at": IMPACT, "name": "impact", "x": p[0], "y": 0.0, "z": p[2]})


single_slam("slam_right", 1)
single_slam("slam_left", -1)

# ---------------------------------------------------------------- double slam
both = R.anim("slam_both", 3.2)
both.rot("torso", (0, (0, 0, 0)), (0.6, (-9, 0, 0)), (1.3, (-19, 0, 0)), (1.5, (-21, 0, 0)), (1.63, (6, 0, 0)),
         (1.75, (36, 0, 0)), (1.9, (31, 0, 0)), (2.45, (33, 0, 0)), (2.85, (10, 0, 0)), (3.2, (0, 0, 0)))
both.rot("h_head", (0, (0, 0, 0)), (1.3, (16, 0, 0)), (1.75, (-16, 0, 0)), (2.4, (-10, 0, 0)), (3.2, (0, 0, 0)))
both.pos("body", (0, (0, 0, 0)), (1.3, (0, 2.4, 0)), (1.75, (0, -7, 0)), (1.9, (0, -5, 0)), (2.4, (0, -5.6, 0)),
         (3.2, (0, 0, 0)))
for side in ("r", "l"):
    both.rot("leg_" + side, (0, (0, 0, 0)), (1.3, (4, 0, 0)), (1.75, (-22, 0, 0)), (2.4, (-19, 0, 0)),
             (3.2, (0, 0, 0)))
    both.rot("shin_" + side, (0, (0, 0, 0)), (1.3, (-5, 0, 0)), (1.75, (34, 0, 0)), (2.4, (29, 0, 0)),
             (3.2, (0, 0, 0)))
    both.pos("leg_" + side, (0, (0, 0, 0)), (1.75, (0, -4.6, 0)), (2.4, (0, -4, 0)), (3.2, (0, 0, 0)))
both.rot("gate", (0, (0, 0, 0)), (1.75, (-14, 0, 0)), (1.92, (6, 0, 0)), (2.1, (-7, 0, 0)), (2.3, (2, 0, 0)),
         (2.6, (0, 0, 0)))
for s, side in SIDES:
    both.rot("pauldron_" + side, (0, (0, 0, 0)), (1.3, (0, 0, 11 * s)), (1.75, (0, 0, -8 * s)),
             (1.95, (0, 0, 3 * s)), (2.3, (0, 0, 0)))
TWIN = (25.6, 11.0, -46.4)


def twin(t, s):
    if t <= 1.5:
        p = keyframed([(0, FIST_REST), (0.7, (48, 66, 6)), (1.3, (28, 117, 16)), (1.5, (25, 119, 20))], t)
        shake = math.sin(t * 55 + s) * 1.1 * seg(t, 1.1, 1.5)
        return mirror((p[0] + shake, p[1], p[2]), s)
    if t <= 1.75:
        k = seg(t, 1.5, 1.75) ** 1.7
        start, over = (25.0, 119.0, 20.0), (25.0, 98.0, -54.0)
        return mirror(vlerp(vlerp(start, over, k), vlerp(over, TWIN, k), k), s)
    return mirror(keyframed([(1.75, TWIN), (1.86, (25.6, 15, -46.4)), (2.0, TWIN), (2.45, (25.6, 11, -45.4)),
                             (2.85, (36, 30, -24)), (3.2, FIST_REST)], t), s)


def twin_cocked(t):
    return 1.0 - seg(t, 1.54, 1.72) + seg(t, 2.5, 3.0)


limbs(both, {s: (lambda t, s=s: twin(t, s)) for s, _ in SIDES}, {1: twin_cocked, -1: twin_cocked}, dt=0.05)
fire(both, lambda t: 1 + 0.45 * smooth(seg(t, 0.2, 1.5)) * (1 - smooth(seg(t, 1.75, 2.4))), speed=2.0)
for s, side in SIDES:
    p = blocks(mirror(TWIN, s))
    both.hits.append({"type": "circle", "from": 1.7, "to": 1.95, "x": p[0], "z": p[2], "r": 1.6,
                      "yMin": 0.0, "yMax": 3.0})
both.hits.append(shockwave(both, (0.0, 0.0, TWIN[2]), 1.75, 2.85, 2.5, 10.0))
both.cues.append({"at": 0.3, "name": "chain_lift", "x": 0.0, "y": 5.0, "z": 0.0})
both.cues.append({"at": 1.75, "name": "impact", "x": 0.0, "y": 0.0, "z": blocks(TWIN)[2]})

# ---------------------------------------------------------------- spawn: assembles itself
spawn = R.anim("spawn", 2.5)


def drop_in(a, bone, start, t0, t1, bounce=2.6, spin=None):
    """Part appears at t0 offset by `start` (position key units) and slams home at t1."""
    a.key(bone, "scale", 0, (0, 0, 0), "step")
    a.key(bone, "scale", t0, (1, 1, 1), "step")

    def pos(t):
        if t < t1:
            k = 1 - seg(t, t0, t1) ** 2.2
            return (start[0] * k, start[1] * k, start[2] * k)
        k = seg(t, t1, t1 + 0.22)
        n = vnorm(start)
        return vmul(n, -math.sin(k * math.pi) * bounce)

    a.bake(bone, "position", pos, t0=t0, t1=t1 + 0.24, dt=0.04)
    a.key(bone, "position", 0, start, "step")
    if spin:
        a.bake(bone, "rotation", lambda t: vmul(spin, 1 - smooth(seg(t, t0, t1))), t0=t0, t1=t1, dt=0.05)


drop_in(spawn, "leg_r", (26, 30, 0), 0.05, 0.45, spin=(0, 0, 40))
drop_in(spawn, "leg_l", (-26, 30, 0), 0.15, 0.55, spin=(0, 0, -40))
drop_in(spawn, "body", (0, 56, 0), 0.4, 0.75)
drop_in(spawn, "torso", (0, 52, 0), 0.65, 1.02, spin=(0, 50, 0))
drop_in(spawn, "gate", (0, 34, -14), 0.98, 1.24, bounce=4)
drop_in(spawn, "pauldron_r", (46, 14, 0), 1.08, 1.38, spin=(0, 0, -70))
drop_in(spawn, "pauldron_l", (-46, 14, 0), 1.16, 1.46, spin=(0, 0, 70))
drop_in(spawn, "h_head", (0, 40, 0), 1.34, 1.66, spin=(0, 200, 0))
for side in ("r", "l"):
    spawn.key("arm_" + side, "scale", 0, (0, 0, 0), "step")
    spawn.key("arm_" + side, "scale", 1.38, (1, 1, 1), "step")


def heap(s):
    """Where a fist waits on the floor before the arms pick it up."""
    return (44.0 * s, 11.0, -16.0)


def wake(t, s):
    if t < 1.55:
        k = 1 - seg(t, 0.0, 0.35) ** 2
        return (heap(s)[0], heap(s)[1] + 70 * k, heap(s)[2])
    return keyframed([(1.55, heap(s)), (2.0, (50.0 * s, 46.0, -8.0)), (2.22, (48.0 * s, 58.0, -2.0)),
                      (2.5, (FIST_REST[0] * s, FIST_REST[1], FIST_REST[2]))], t)


spawn.rot("torso", (0, (0, 0, 0)), (1.95, (6, 0, 0)), (2.2, (-12, 0, 0)), (2.35, (-13, 0, 0)), (2.5, (0, 0, 0)))
spawn.rot("h_head", (2.0, (8, 0, 0)), (2.2, (24, 0, 0)), (2.36, (22, 0, 0)), (2.5, (0, 0, 0)))
spawn.key("h_head", "rotation", 0, (0, 200, 0), "step")
spawn.bake("h_head", "rotation", lambda t: ((8 * seg(t, 1.66, 2.0) if t < 2.0 else keyframed(
    [(2.0, (8, 0, 0)), (2.2, (24, 0, 0)), (2.36, (22, 0, 0)), (2.5, (0, 0, 0))], t)[0]),
    200 * (1 - smooth(seg(t, 1.34, 1.66))), 0), t0=1.34, t1=2.5, dt=0.05)
limbs(spawn, {s: (lambda t, s=s: wake(t, s)) for s, _ in SIDES}, {1: lambda t: seg(t, 1.55, 1.9),
                                                                  -1: lambda t: seg(t, 1.55, 1.9)}, dt=0.05)
for i in range(CHAIN_LINKS):            # chains only exist once the arms do
    for prefix in ("chr", "chl"):
        n = "%s%d" % (prefix, i)
        keys = spawn.channels[(n, "scale")]
        spawn.channels[(n, "scale")] = [(0.0, (0.0, 0.0, 0.0), "step")] + \
            [(1.5, (1.0, 1.0, 1.0), "linear")] + [k for k in keys if k[0] > 1.55]
fire(spawn, lambda t: 0.0 if t < 1.6 else (1.45 * smooth(seg(t, 1.6, 1.95)) if t < 1.95
                                            else lerp(1.45, 1.0, smooth(seg(t, 1.95, 2.5)))), speed=1.6, dt=0.05)
no_rubble(spawn)
for i in range(CHUNKS):                 # dust kicked up as the torso lands
    n = "rubble%02d" % i
    ang = math.radians(360.0 * i / CHUNKS)

    def kick(t, i=i, n=n, ang=ang):
        k = seg(t, 1.0, 1.55)
        r = lerp(22, 46 + (i % 3) * 8, 1 - (1 - k) ** 2)
        return R.offset_for(n, spawn, t, (math.sin(ang) * r, 2.5 + math.sin(math.pi * k) * (6 + i % 4 * 3),
                                          math.cos(ang) * r))

    spawn.bake(n, "position", kick, t0=1.0, t1=1.55, dt=0.05)
    spawn.key(n, "position", 0, kick(1.0), "step")
    spawn.key(n, "scale", 1.0, (0.7, 0.7, 0.7), "linear")
    spawn.key(n, "scale", 1.35, (0.7, 0.7, 0.7), "linear")
    spawn.key(n, "scale", 1.6, (0, 0, 0), "linear")
spawn.cues.append({"at": 0.1, "name": "rumble", "x": 0, "y": 0, "z": 0})
spawn.cues.append({"at": 1.02, "name": "clang", "x": 0, "y": 2.5, "z": 0})
spawn.cues.append({"at": 1.62, "name": "ignite", "x": 0, "y": 3.75, "z": 0.3})
spawn.cues.append({"at": 2.2, "name": "roar", "x": 0, "y": 5.5, "z": 0})

# ---------------------------------------------------------------- death: the furnace dies and it comes apart
death = R.anim("death", 2.8, loop="hold")
death.pos("body", (0, (0, 0, 0)), (0.6, (0, 1.5, 0)), (1.2, (0, -2, 0)), (1.6, (0, -9, 0)), (1.95, (0, -19, 3)),
          (2.1, (0, -17, 3)), (2.3, (0, -20, 3)), (2.8, (0, -20, 3)))
death.rot("torso", (0, (0, 0, 0)), (0.35, (-9, 6, 0)), (0.65, (-12, -7, 0)), (1.0, (-4, 4, 3)), (1.5, (12, 0, -4)),
          (1.95, (44, 0, -9)), (2.1, (39, 0, -8)), (2.3, (43, 0, -9)), (2.8, (43, 0, -9)))
for s, side in SIDES:
    death.pos("leg_" + side, (0, (0, 0, 0)), (1.2, (0, -1, 0)), (1.95, (s * 3, -12, 0)), (2.8, (s * 3, -12, 0)))
    death.rot("leg_" + side, (0, (0, 0, 0)), (1.2, (-8, 0, 0)), (1.95, (-64, 0, s * 13)), (2.8, (-64, 0, s * 13)))
    death.rot("shin_" + side, (0, (0, 0, 0)), (1.2, (10, 0, 0)), (1.95, (78, 0, 0)), (2.8, (78, 0, 0)))


def limp(t, s):
    return keyframed([(0, (FIST_REST[0] * s, FIST_REST[1], FIST_REST[2])), (0.4, (46 * s, 40, -4)),
                      (0.7, (44 * s, 44, -10)), (1.15, (40 * s, 11, -12)), (2.8, (46 * s, 11, -20))], t)


limbs(death, {s: (lambda t, s=s: limp(t, s)) for s, _ in SIDES},
      {1: lambda t: 1 - seg(t, 0.95, 1.15), -1: lambda t: 1 - seg(t, 0.95, 1.15)}, dt=0.05)


def fall_off(a, bone, t0, t1, end, end_rot, height=10.0):
    """Part rides its parent until t0, then drops in the world to `end`."""
    pivot = R.bones[bone].pivot
    ride = lambda t: R.point(R.bones[bone].parent.name, a, t, pivot)
    start = ride(t0)

    def pos(t):
        if t <= t0:
            return ride(t)
        k = seg(t, t0, t1)
        p = vlerp(start, end, k)
        hop = math.sin(math.pi * seg(t, t1, t1 + 0.25)) * 4
        return (p[0], lerp(start[1], end[1], k * k) + math.sin(math.pi * k) * height + hop, p[2])

    def turn(t):
        pm, _ = R.parent_frame(bone, a, min(t, t0))
        k = smooth(seg(t, t0, t1))
        cols = [vnorm(tuple(pm[r][c] for r in range(3))) for c in range(3)]
        frame = tuple(tuple(cols[c][r] for c in range(3)) for r in range(3))
        if k <= 0:
            return frame
        spin = euler_zyx(end_rot[0] * k, end_rot[1] * k, end_rot[2] * k)
        return mat_mul(spin, frame)

    bake_world(a, bone, pos)
    bake_rotation(a, bone, turn)


fall_off(death, "gate", 0.9, 1.45, (4.0, 3.0, -24.0), (86, 8, 0), height=6)
fall_off(death, "h_head", 1.55, 2.1, (20.0, 6.0, -46.0), (105, -30, 35), height=16)
fall_off(death, "pauldron_r", 1.4, 2.0, (50.0, 4.0, 6.0), (0, 0, -96), height=9)
fall_off(death, "pauldron_l", 1.25, 1.85, (-50.0, 4.0, -4.0), (0, 0, 92), height=9)
fire(death, lambda t: (1 + 0.6 * smooth(seg(t, 0.1, 0.65)) + 0.12 * math.sin(t * 46) * seg(t, 0.3, 0.7))
     * (1 - smooth(seg(t, 0.75, 1.35))), speed=2.6, dt=0.04)
for i in range(4):
    death.channels[("flame%d" % i, "scale")] = [k for k in death.channels[("flame%d" % i, "scale")] if k[0] < 0.75]
    death.key("flame%d" % i, "scale", 1.05, (0, 0, 0), "linear")
death.scl("coals", (0, (1, 1, 1)), (0.75, (1, 1, 1)), (1.35, (0, 0, 0)))
no_rubble(death)
for i in range(CHUNKS):
    n = "rubble%02d" % i
    ang = math.radians(360.0 * i / CHUNKS)

    def crash(t, i=i, n=n, ang=ang):
        k = seg(t, 1.9, 2.45)
        r = lerp(26, 52 + (i % 3) * 9, 1 - (1 - k) ** 2)
        return R.offset_for(n, death, t, (math.sin(ang) * r, 2.5 + math.sin(math.pi * k) * (7 + i % 4 * 3),
                                          math.cos(ang) * r - 10))

    death.bake(n, "position", crash, t0=1.9, t1=2.45, dt=0.05)
    death.key(n, "position", 0, crash(1.9), "step")
    death.key(n, "scale", 1.9, (0.8, 0.8, 0.8), "linear")
death.cues.append({"at": 0.4, "name": "roar", "x": 0, "y": 5.5, "z": 0})
death.cues.append({"at": 1.2, "name": "heart_out", "x": 0, "y": 3.75, "z": 0.3})
death.cues.append({"at": 1.95, "name": "collapse", "x": 0, "y": 0, "z": 1.0})


def previews(only=None):
    if not only:
        me_preview.turnaround("cc_portcullis_colossus", (0, 52, 0), 62, anim="idle", t=0.0)
    wide = ((0, 56, -12), 84)
    shots = {
        "spawn": ([0.3, 0.7, 1.15, 1.45, 1.9, 2.25], (0, 58, -6), 82, None, 30, 16),
        "idle": ([0, 1.0, 2.0], (0, 52, 0), 62, None, 32, 16),
        "slam_right": ([0.6, 1.15, 1.34, 1.46, 1.8, 2.4], wide[0], wide[1], ((20, 0, -46), 130), 48, 16),
        "slam_left": ([1.15, 1.46, 2.0], wide[0], wide[1], ((-20, 0, -46), 130), -48, 16),
        "slam_both": ([0.7, 1.45, 1.64, 1.76, 2.3, 2.9], wide[0], wide[1], ((0, 0, -46), 180), 58, 16),
        "death": ([0.5, 1.05, 1.5, 2.0, 2.75], (0, 46, -10), 72, None, 34, 22),
    }
    for name, (ts, centre, half, tv, yaw, pitch) in shots.items():
        if only and name not in only:
            continue
        me_preview.animation("cc_portcullis_colossus", name, ts, centre, half, yaw=yaw, pitch=pitch, top=tv,
                             size=360)


if __name__ == "__main__":
    R.export(visible_box=(14, 9, 3))
    args = sys.argv[1:]
    if "--no-preview" not in args:
        previews([x for x in args if not x.startswith("-")] or None)
