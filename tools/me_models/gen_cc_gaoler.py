#!/usr/bin/env python3
"""The Gaoler: hunched iron-masked jailer swinging a ring of keys (cc_gaoler)."""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_rig import (Rig, aim_down, blocks, chain_link, clamp, euler_zyx, hitbox_and_shadow,  # noqa: E402
                    lerp, mat_t, mat_vec, seg, smooth, vadd, vlen, vlerp, vmul, vnorm, vsub)
import me_preview  # noqa: E402

R = Rig("cc_gaoler")
HAND = (13.5, 13.5, -1)          # where the key chain leaves the right hand
SHOULDER = (13.5, 39, 0)
RING = 4.5                       # key ring radius
LINKS = 6


def sym(fn):
    """Build a right/left pair; fn(side, sign) with sign +1 for the model's right."""
    fn("r", 1)
    fn("l", -1)


def sbox(bone, s, x0, x1, y0, y1, z0, z1, mat, **kw):
    R.box(bone, (x0 * s, y0, z0), (x1 * s, y1, z1), mat, **kw)


# ---------------------------------------------------------------- skeleton
R.bone("root", (0, 0, 0))
R.bone("body", (0, 22, 0), "root")
R.box("body", (-9, 20, -5), (9, 25.5, 5), "leather_dark")
R.box("body", (-2.6, 20.6, -6), (2.6, 25, -5), "brass")
R.box("body", (-1, 21.8, -6.4), (1, 23.8, -6), "black")
R.box("body", (8, 16.5, -4.5), (11.5, 22, -1), "leather")
R.box("body", (8.3, 20.4, -5), (11.2, 22.6, -4.5), "leather_dark")
R.box("body", (-11.5, 17, -1), (-8, 22, 3), "leather")
R.bone("apron", (0, 21.5, -5.8), "body")
R.box("apron", (-7, 9, -6.6), (7, 21.5, -5.6), "leather")
R.box("apron", (-4.5, 13, -7), (4.5, 18, -6.6), "leather_dark")
R.box("apron", (-6, 7.2, -6.5), (6, 9, -5.7), "leather_dark")
R.bone("skirt", (0, 21.5, 5.6), "body")
R.box("skirt", (-8.5, 12, 5), (8.5, 21.5, 6.2), "cloth_dark")
R.box("skirt", (-6, 9, 5.1), (-1, 12, 6.1), "cloth_dark")
R.box("skirt", (2, 10, 5.1), (7, 12, 6.1), "cloth_dark")

R.bone("torso", (0, 25, 0), "body", rotation=(-16, 0, 0))
R.box("torso", (-8, 24, -4.5), (8, 31, 4.5), "cloth")
R.box("torso", (-11, 30, -6), (11, 42, 6), "iron_dark")
R.box("torso", (-9, 30.5, -7), (9, 40.5, -6), "iron_rivet")
R.box("torso", (-8, 25.5, -5.6), (8, 29.6, -4.5), "iron_band")
R.box("torso", (-2.4, 32.8, -7.5), (2.4, 39, -7), "brass")
R.box("torso", (-1.1, 35.6, -7.8), (1.1, 37.8, -7.5), "eye")
R.box("torso", (-0.55, 33.8, -7.8), (0.55, 35.6, -7.5), "eye")
R.box("torso", (-8.2, 40.6, -6.8), (8.2, 43.6, 6.2), "iron_band")
R.box("torso", (-9.5, 31, 6), (9.5, 43, 8.2), "rust")
R.box("torso", (-6.5, 35, 8.2), (6.5, 43.5, 10), "rust")
for x in (-7.5, 7.5):
    for i, y in enumerate((39, 34, 29)):
        chain_link(R, "torso", (x, y, 9 - i * 1.2), 6.5, 3.6, 1.1, "iron", plane="x" if i % 2 == 0 else "z")


def shoulder(side, s):
    n = "pauldron_" + side
    R.bone(n, (12 * s, 40, 0), "torso")
    sbox(n, s, 9.8, 18.5, 37.5, 44.5, -6.5, 6.5, "iron_rivet")
    sbox(n, s, 11, 17.5, 44.5, 46.6, -4.6, 4.6, "iron_band")
    sbox(n, s, 17.5, 19.8, 36, 40.5, -5.6, 5.6, "rust")
    sbox(n, s, 13.4, 16, 46, 50.5, -1.4, 1.4, "iron_dark", rot=("z", -22.5 * s))
    sbox(n, s, 14.1, 15.4, 50, 52.5, -0.7, 0.7, "iron", rot=("z", -22.5 * s), origin=(14.7 * s, 48, 0))


sym(shoulder)

R.bone("h_head", (0, 43, -2.4), "torso", rotation=(13, 0, 0))
R.box("h_head", (-3, 40, -3), (3, 44, 3), "skin")
R.box("h_head", (-5, 43, -6), (5, 53, 4), "skin")
R.box("h_head", (-5.5, 44, -7.4), (5.5, 52.4, -6), "iron_rivet")
R.box("h_head", (-6, 50, -8.3), (6, 52.2, -7.4), "iron_band")
R.box("h_head", (-3.9, 47.6, -7.7), (-1.3, 49.6, -7.4), "eye")
R.box("h_head", (1.3, 47.6, -7.7), (3.9, 49.6, -7.4), "eye")
R.box("h_head", (-0.7, 44.5, -8.1), (0.7, 50, -7.4), "iron_dark")
for x in (-3.4, -2, 2, 3.4):
    R.box("h_head", (x - 0.4, 44.3, -7.9), (x + 0.4, 46.6, -7.4), "iron_dark")
R.box("h_head", (-4.2, 42.6, -7.9), (4.2, 44.2, -5.8), "iron_dark")
# hood: low crown, drooping brim, peaked back and a drape over the shoulders
R.box("h_head", (-6.2, 52.4, -5.4), (6.2, 54.2, 4.4), "cloth_dark")
R.box("h_head", (-6.4, 51.8, -7.8), (6.4, 53.4, -4.6), "cloth_dark", rot=("x", -22.5))
R.box("h_head", (-6.6, 43, -4.6), (-5, 52.8, 4.4), "cloth_dark")
R.box("h_head", (5, 43, -4.6), (6.6, 52.8, 4.4), "cloth_dark")
R.box("h_head", (-6.2, 43, 4), (6.2, 52.8, 6), "cloth_dark")
R.box("h_head", (-4.4, 50.4, 3.4), (4.4, 54.6, 8), "cloth_dark", rot=("x", 45))
R.box("torso", (-9, 41.6, 4.6), (9, 46, 9), "cloth_dark", rot=("x", -22.5))
R.box("torso", (-10.6, 40.6, -3), (-6.6, 45, 5), "cloth_dark", rot=("z", 22.5))
R.box("torso", (6.6, 40.6, -3), (10.6, 45, 5), "cloth_dark", rot=("z", -22.5))


def arm(side, s):
    a, f, h = "arm_" + side, "forearm_" + side, "hand_" + side
    R.bone(a, (13.5 * s, 39, 0), "torso", rotation=(12, 0, 0))
    sbox(a, s, 10.4, 16.6, 29, 40, -3.1, 3.1, "cloth")
    sbox(a, s, 10, 17, 31.5, 34, -3.5, 3.5, "iron_band")
    R.bone(f, (13.5 * s, 29.5, 0), a)
    sbox(f, s, 10.8, 16.2, 19, 30, -2.7, 2.7, "skin")
    sbox(f, s, 9.9, 17.1, 20.5, 27, -3.6, 3.6, "iron_rivet")
    R.bone(h, (13.5 * s, 19.5, 0), f)
    sbox(h, s, 10.2, 16.8, 13.5, 19.6, -3.8, 2.8, "skin")
    sbox(h, s, 10.4, 16.6, 15, 18.4, -4.6, -3.8, "iron_dark")
    sbox(h, s, 9, 10.2, 14.8, 18, -3.4, -0.8, "skin")


sym(arm)

R.bone("lantern_chain", (-13.5, 14, -1), "hand_l")
chain_link(R, "lantern_chain", (-13.5, 11.8, -1), 5, 3, 0.9, "iron", plane="x")
R.bone("lantern", (-13.5, 10, -1), "lantern_chain")
R.box("lantern", (-17, 8.4, -4.5), (-10, 10, 2.5), "iron_dark")
R.box("lantern", (-15.5, 10, -3), (-11.5, 10.8, 1), "iron_band")
R.box("lantern", (-16, 2.6, -3.5), (-11, 8.4, 1.5), "ember")
for x in (-16.6, -11.2):
    for z in (-4.1, 1.3):
        R.box("lantern", (x, 2.2, z), (x + 0.8, 8.6, z + 0.8), "iron_dark")
R.box("lantern", (-17, 1, -4.5), (-10, 2.6, 2.5), "iron_dark")


def leg(side, s):
    t, k = "leg_" + side, "shin_" + side
    R.bone(t, (6 * s, 22, 0), "body")
    sbox(t, s, 3, 9.6, 11.6, 22.5, -3.4, 3.4, "cloth_dark")
    R.bone(k, (6 * s, 12, 0), t)
    sbox(k, s, 3.2, 9.3, 10, 14.4, -4.6, -2.8, "iron_rivet")
    sbox(k, s, 3.4, 8.9, 4, 12.2, -3, 3, "cloth")
    sbox(k, s, 2.6, 9.7, 0, 5.4, -5.4, 3.6, "leather_dark")
    sbox(k, s, 2.4, 9.9, 5, 6.6, -3.8, 3.8, "leather")
    sbox(k, s, 2.8, 9.5, 0, 3.4, -7.2, -5.4, "iron_band")


sym(leg)

# ---------------------------------------------------------------- key ring, chain, props
R.bone("keyring", (13.5, 9, -1), "root")
cx, cy, cz = 13.5, 9, -1
for y in (cy + RING, cy - RING):
    R.box("keyring", (cx - 2.1, y - 0.7, cz - 0.8), (cx + 2.1, y + 0.7, cz + 0.8), "brass")
for x in (cx + RING, cx - RING):
    R.box("keyring", (x - 0.7, cy - 2.1, cz - 0.8), (x + 0.7, cy + 2.1, cz + 0.8), "brass")
for sx, sy, ang in ((1, 1, -45), (-1, 1, 45), (1, -1, 45), (-1, -1, -45)):
    R.cbox("keyring", (cx + sx * 3.3, cy + sy * 3.3, cz), (3.6, 1.35, 1.55), "brass", rot=("z", ang))
for i, ang in enumerate((-62, -31, 0, 31, 62)):
    kx = cx + RING * math.sin(math.radians(ang))
    ky = cy - RING * math.cos(math.radians(ang))
    kz = cz + (i - 2) * 0.75
    n = "key_%d" % i
    R.bone(n, (kx, ky, kz), "keyring")
    mat = "brass" if i % 2 == 0 else "iron"
    long = 6.5 if i % 2 == 0 else 5.6
    R.box(n, (kx - 1.4, ky - 0.7, kz - 0.35), (kx + 1.4, ky + 0.1, kz + 0.35), mat)
    R.box(n, (kx - 1.4, ky - 2.6, kz - 0.35), (kx + 1.4, ky - 1.9, kz + 0.35), mat)
    R.box(n, (kx - 1.4, ky - 1.9, kz - 0.35), (kx - 0.7, ky - 0.7, kz + 0.35), mat)
    R.box(n, (kx + 0.7, ky - 1.9, kz - 0.35), (kx + 1.4, ky - 0.7, kz + 0.35), mat)
    R.box(n, (kx - 0.45, ky - long, kz - 0.35), (kx + 0.45, ky - 2.6, kz + 0.35), mat)
    R.box(n, (kx + 0.45, ky - long, kz - 0.3), (kx + 1.8, ky - long + 0.9, kz + 0.3), mat)
    R.box(n, (kx + 0.45, ky - long + 1.6, kz - 0.3), (kx + 1.4, ky - long + 2.4, kz + 0.3), mat)

for i in range(LINKS):
    n = "kchain%d" % i
    R.bone(n, (0, -24, 0), "root")
    chain_link(R, n, (0, -24, 0), 9, 4.6, 1.3, "iron" if i % 2 == 0 else "iron_dark",
               plane="x" if i % 2 == 0 else "z")


def flat_link(bone, c, length, width, thick, mat):
    x, y, z = c
    w, l, t = width / 2, length / 2, thick
    R.box(bone, (x - w, y, z - l + t), (x - w + t, y + t, z + l - t), mat)
    R.box(bone, (x + w - t, y, z - l + t), (x + w, y + t, z + l - t), mat)
    R.box(bone, (x - w + t / 2, y, z - l), (x + w - t / 2, y + t, z - l + t), mat)
    R.box(bone, (x - w + t / 2, y, z + l - t), (x + w - t / 2, y + t, z + l), mat)


R.bone("chain_pile", (0, -24, 0), "root")
piles = (("pile_a", 0, [(-9, 0, -4), (7, 0, 6), (0, 3.6, 0), (12, 0, -7)]),
         ("pile_b", 40, [(-6, 1.8, 7), (8, 1.8, -5), (-13, 0, 2), (1, 5.4, 3)]),
         ("pile_c", -65, [(5, 1.8, 9), (-8, 1.8, -8), (14, 0, 3), (-1, 7, -2)]),
         ("pile_d", 85, [(-4, 0, 13), (10, 3.6, 4), (-11, 3.6, -5), (2, 9, 2)]))
for name, yaw, spots in piles:
    R.bone(name, (0, -24, 0), "chain_pile", rotation=(0, yaw, 0))
    for i, (x, y, z) in enumerate(spots):
        flat_link(name, (x, -24 + y, z), 11, 6.4, 1.8, ("iron", "rust", "iron_dark")[i % 3])

R.bone("drop_key", (0, -24, 0), "root")
R.box("drop_key", (-0.8, -24.6, -5), (0.8, -23.2, 3), "brass")
R.box("drop_key", (-3, -24.6, 3), (3, -23.2, 4.4), "brass")
R.box("drop_key", (-3, -24.6, 7.6), (3, -23.2, 9), "brass")
R.box("drop_key", (-3, -24.6, 4.4), (-1.6, -23.2, 7.6), "brass")
R.box("drop_key", (1.6, -24.6, 4.4), (3, -23.2, 7.6), "brass")
R.box("drop_key", (0.8, -24.5, -5), (3.6, -23.3, -3.4), "brass")
R.box("drop_key", (0.8, -24.5, -2.2), (2.8, -23.3, -0.8), "brass")
R.box("drop_key", (-0.7, -23.2, 5.3), (0.7, -22.9, 6.7), "eye")

R.bone("drop_mask", (0, -24, 0), "root")
R.box("drop_mask", (-5.5, -28, -0.8), (5.5, -20, 0.8), "iron_rivet")
R.box("drop_mask", (-6, -22.4, -1.6), (6, -20.2, -0.8), "iron_band")
R.box("drop_mask", (-3.9, -24.8, -1), (-1.3, -22.8, -0.8), "black")
R.box("drop_mask", (1.3, -24.8, -1), (3.9, -22.8, -0.8), "black")
R.box("drop_mask", (-0.7, -27.5, -1.5), (0.7, -22, -0.8), "iron_dark")

for i in range(3):
    n = "star%d" % i
    R.bone(n, (0, -24, 0), "root")
    R.cbox(n, (0, -24, 0), (3.4, 0.9, 0.9), "eye")
    R.cbox(n, (0, -24, 0), (0.9, 3.4, 0.9), "eye")
    R.cbox(n, (0, -24, 0), (0.9, 0.9, 3.4), "eye")

for i in range(8):
    n = "debris%d" % i
    R.bone(n, (0, -24, 0), "root")
    R.cbox(n, (0, -24, 0), (4, 3, 4) if i % 2 else (2.6, 2.6, 2.6), "floor" if i % 2 else "stone_dark",
           rot=("y", 22.5 if i % 3 else -45))

hitbox_and_shadow(R, 22, 52, 46, 24)


# ---------------------------------------------------------------- animation helpers
def times(a, dt=0.05):
    n = int(math.ceil(a.length / dt - 1e-6))
    return [a.length * i / n for i in range(n + 1)]


def bake_table(a, bone, channel, table, dt, interp="linear"):
    a.bake(bone, channel, lambda t: table[round(t, 4)], dt=dt, interp=interp)


def hidden_at(a, t):
    return min(a.value("body", "scale", t)) < 0.2


def followers(a, ring_fn=None, dt=0.05, sway=1.0, cycles=1, bulge_fn=None, lantern=True):
    """Ring, chain, keys and lantern follow the posed skeleton."""
    tables = {}

    def put(bone, channel, t, value):
        tables.setdefault((bone, channel), {})[round(t, 4)] = value

    prev_psi, link_psi = None, [None] * LINKS
    for t in times(a, dt):
        phase = 2 * math.pi * cycles * t / a.length
        hand = R.point("hand_r", a, t, HAND)
        hang = (hand[0] + math.sin(phase) * 0.9 * sway, hand[1] - RING,
                hand[2] + math.cos(phase) * 0.7 * sway)
        ring = ring_fn(t, hand, hang) if ring_fn else hang
        d = vsub(ring, hand)
        alpha, psi = aim_down(d, prev_psi)
        prev_psi = psi
        put("keyring", "position", t, R.offset_for("keyring", a, t, ring))
        put("keyring", "rotation", t, R.keys_for_euler("keyring", (alpha, psi, 0)))
        stretch = vlen(d) - RING
        attach = vsub(ring, vmul(vnorm(d), RING * 0.9))
        bulge = bulge_fn(t) if bulge_fn else (0, 0, 0)

        def along(f):
            p = vlerp(hand, attach, f)
            k = math.sin(math.pi * f)
            sag = min(5.0, stretch * 0.12)
            return (p[0] + bulge[0] * k, max(1.6, p[1] - sag * k + bulge[1] * k), p[2] + bulge[2] * k)

        for i in range(LINKS):
            f = (i + 0.5) / LINKS
            point = along(f)
            al, ps = aim_down(vsub(along(min(1, f + 0.05)), along(max(0, f - 0.05))), link_psi[i])
            link_psi[i] = ps
            size = 0.0 if stretch < 7 else clamp(stretch / 40.0, 0.35, 1.12)
            n = "kchain%d" % i
            put(n, "position", t, R.offset_for(n, a, t, point))
            put(n, "rotation", t, R.keys_for_euler(n, (al, ps, 0)))
            put(n, "scale", t, (size, size, size))
        if lantern:
            sw = (math.sin(phase + 0.9) * 7 * sway, 0, math.sin(phase * 1 + 2.2) * 5 * sway)
            if hidden_at(a, t):
                put("lantern_chain", "rotation", t, (0, 0, 0))
            else:
                put("lantern_chain", "rotation", t,
                    R.keys_for_world_matrix("lantern_chain", a, t, euler_zyx(*sw)))
            put("lantern", "rotation", t, (math.sin(phase - 0.6) * 5 * sway, 0, 0))
        for i in range(5):
            put("key_%d" % i, "rotation", t,
                (math.sin(phase * 2 + i * 1.7) * 9 * sway, 0, math.sin(phase * 2 + i * 1.1) * 12 * sway))
    for (bone, channel), table in tables.items():
        bake_table(a, bone, channel, table, dt)


def legs(a, t, thigh_r, shin_r, thigh_l, shin_l, splay=0):
    a.key("leg_r", "rotation", t, (thigh_r, 0, splay))
    a.key("leg_l", "rotation", t, (thigh_l, 0, -splay))
    a.key("shin_r", "rotation", t, (shin_r, 0, 0))
    a.key("shin_l", "rotation", t, (shin_l, 0, 0))


# ---------------------------------------------------------------- idle / walk
idle = R.anim("idle", 2.4, loop="loop", override=False)
idle.pos("body", (0, (0, 0, 0)), (1.2, (0, -0.8, 0)), (2.4, (0, 0, 0)))
idle.rot("torso", (0, (0, 0, 0)), (1.2, (3.5, 0, 0)), (2.4, (0, 0, 0)))
idle.rot("h_head", (0, (0, 0, 0)), (0.6, (2, 10, 0)), (1.2, (4, 0, -3)), (1.8, (-1, -10, 0)), (2.4, (0, 0, 0)))
idle.rot("arm_r", (0, (-3, 0, 6)), (1.2, (-7, 0, 9)), (2.4, (-3, 0, 6)))
idle.rot("arm_l", (0, (-6, 0, -7)), (1.2, (-9, 0, -10)), (2.4, (-6, 0, -7)))
idle.rot("forearm_r", (0, (-8, 0, 0)), (1.2, (-14, 0, 0)), (2.4, (-8, 0, 0)))
idle.rot("forearm_l", (0, (-22, 0, 0)), (1.2, (-27, 0, 0)), (2.4, (-22, 0, 0)))
idle.rot("apron", (0, (0, 0, 0)), (1.2, (-3, 0, 0)), (2.4, (0, 0, 0)))
followers(idle, dt=0.1)

walk = R.anim("walk", 1.2, loop="loop", override=False)
for t, tr, sr, tl, sl in ((0, -30, 4, 26, 14), (0.3, -4, 2, -2, 55), (0.6, 26, 14, -30, 4),
                          (0.9, -2, 55, -4, 2), (1.2, -30, 4, 26, 14)):
    legs(walk, t, tr, sr, tl, sl)
walk.pos("body", (0, (0, -1, 0)), (0.3, (0, 1.2, 0)), (0.6, (0, -1, 0)), (0.9, (0, 1.2, 0)), (1.2, (0, -1, 0)))
walk.rot("torso", (0, (5, 6, 3)), (0.6, (5, -6, -3)), (1.2, (5, 6, 3)))
walk.rot("h_head", (0, (-3, -5, -2)), (0.6, (-3, 5, 2)), (1.2, (-3, -5, -2)))
walk.rot("arm_r", (0, (20, 0, 6)), (0.6, (-22, 0, 6)), (1.2, (20, 0, 6)))
walk.rot("arm_l", (0, (-22, 0, -7)), (0.6, (16, 0, -7)), (1.2, (-22, 0, -7)))
walk.rot("forearm_r", (0, (-10, 0, 0)), (0.6, (-26, 0, 0)), (1.2, (-10, 0, 0)))
walk.rot("forearm_l", (0, (-30, 0, 0)), (0.6, (-18, 0, 0)), (1.2, (-30, 0, 0)))
walk.rot("apron", (0, (-12, 0, 0)), (0.3, (-4, 0, 0)), (0.6, (-12, 0, 0)), (0.9, (-4, 0, 0)), (1.2, (-12, 0, 0)))
walk.rot("skirt", (0, (8, 0, 0)), (0.3, (3, 0, 0)), (0.6, (8, 0, 0)), (0.9, (3, 0, 0)), (1.2, (8, 0, 0)))
followers(walk, dt=0.1, sway=2.6)


# ---------------------------------------------------------------- swings
STRIKE = (1.2, 1.8)
SWING_R = 56.0


def swing_angle(t, sign):
    """Degrees, 0 = forward, + = right. Low swing runs right to left (sign 1)."""
    if t < 0.95:
        a = lerp(40, 128, smooth(seg(t, 0.15, 0.95)))
    elif t < STRIKE[0]:
        a = lerp(128, 100, seg(t, 0.95, STRIKE[0]) ** 1.6)
    elif t <= STRIKE[1]:
        a = lerp(100, -100, seg(t, *STRIKE))
    else:
        a = lerp(-100, -128, smooth(seg(t, STRIKE[1], 2.05)))
    return a * sign


def swing_weight(t):
    return smooth(seg(t, 0.12, 0.8)) * (1 - smooth(seg(t, 1.92, 2.4)))


def swing(name, sign, ring_y, reach, reach_y, pose):
    a = R.anim(name, 2.4)
    for t in (0, 0.3, 0.95, 1.2, 1.5, 1.8, 2.05, 2.4):
        w = swing_weight(t)
        if t in (0.95, 1.2, 1.5, 1.8, 2.05):
            w = 1.0
        angle = swing_angle(t, sign)
        a.key("torso", "rotation", t, (pose["bow"] * w, clamp(angle * 0.42, -52, 52) * w, 0))
        a.key("h_head", "rotation", t, (pose["head"] * w, clamp(-angle * 0.2, -28, 28) * w, 0))
        a.key("body", "position", t, (0, pose["drop"] * w, 0))
        a.key("body", "rotation", t, (0, clamp(angle * 0.16, -20, 20) * w, 0))
        legs(a, t, pose["thigh"] * w, pose["shin"] * w, pose["thigh"] * 0.35 * w, pose["shin"] * 0.75 * w,
             splay=9 * w)
        a.key("arm_l", "rotation", t, (lerp(-6, 25, w), 0, lerp(-7, -48, w)))
        a.key("forearm_l", "rotation", t, (lerp(-22, -40, w), 0, 0))
        a.key("forearm_r", "rotation", t, (lerp(-8, 0, w), 0, 0))
        a.key("apron", "rotation", t, (pose["drop"] * 3 * w, 0, 0))

    def polar(angle, radius, y):
        r = math.radians(angle)
        return (radius * math.sin(r), y, -radius * math.cos(r))

    # right arm reaches along the line of the chain
    table, prev = {}, None
    for t in times(a, 0.05):
        w = swing_weight(t)
        m, _ = R.transform("torso", a, t)
        shoulder_pos = R.point("torso", a, t, SHOULDER)
        d = mat_vec(mat_t(m), vsub(polar(swing_angle(t, sign), reach, reach_y), shoulder_pos))
        alpha, psi = aim_down(d, prev)
        prev = psi
        table[round(t, 4)] = R.keys_for_euler("arm_r", (lerp(12, alpha, w), psi * w, 0))
    bake_table(a, "arm_r", "rotation", table, 0.05)

    def ring(t, hand, hang):
        w = swing_weight(t)
        radius = lerp(38, SWING_R, smooth(seg(t, 0.95, 1.2))) - 16 * smooth(seg(t, 1.95, 2.3))
        return vlerp(hang, polar(swing_angle(t, sign), radius, ring_y), w)

    def bulge(t):
        # near the hand the chain runs ahead of the ring
        k = seg(t, 1.1, 1.3) * (1 - seg(t, 1.75, 1.95)) * 6.0
        ang = math.radians(swing_angle(t, sign))
        return (-sign * math.cos(ang) * k, 0, -sign * math.sin(ang) * k)

    followers(a, ring, sway=0.5, bulge_fn=bulge)
    return a


low = swing("swing_low", 1, 5.6, 17, 2, {"bow": 40, "head": -30, "drop": -6.5, "thigh": -38, "shin": 74})
high = swing("swing_high", -1, 30.5, 54, 33, {"bow": -9, "head": 4, "drop": -0.5, "thigh": -9, "shin": 16})


def swing_hit(a, sign):
    """Sector read straight off the posed ring, keys and chain."""
    bones = R.subtree("keyring") + ["kchain%d" % i for i in range(LINKS)]
    rmin_b = 1.3
    lo, hi, far = 1e9, -1e9, 0.0
    for k in range(13):
        t = lerp(STRIKE[0], STRIKE[1], k / 12)
        live = [b for b in bones if not b.startswith("kchain") or min(a.value(b, "scale", t)) > 0.05]
        for v in R.vertices(live, a, t):
            radius = math.hypot(v[0], v[2])
            if radius < rmin_b * 16:
                continue
            lo, hi, far = min(lo, v[1]), max(hi, v[1]), max(far, radius)
    print("  %s strike spans y %.2f..%.2f, reach %.2f blocks" % (a.name, lo / 16, hi / 16, far / 16))
    y_min, y_max = lo / 16, hi / 16
    if a.name == "swing_low":
        if y_max > 0.75:
            raise SystemExit("low swing is too high: %.2f" % y_max)
        y_min, y_max = 0.0, max(0.65, round(y_max, 2))
    else:
        if y_min < 1.55 or y_max > 2.4:
            raise SystemExit("high swing cannot be sneaked under: %.2f..%.2f" % (y_min, y_max))
        y_min, y_max = round(max(1.55, y_min - 0.03), 2), round(min(2.4, y_max + 0.1), 2)
    a.hits.append({"type": "sector", "from": STRIKE[0], "to": STRIKE[1], "x": 0, "z": 0, "rMin": rmin_b,
                   "rMax": round(far / 16, 2), "yMin": y_min, "yMax": y_max,
                   "angleFrom": 100 * sign, "angleTo": -100 * sign, "sweep": True})
    a.cues.append({"at": STRIKE[0], "name": "whoosh", "x": 0, "y": round(y_max, 2), "z": 2.5})


swing_hit(low, 1)
swing_hit(high, -1)

# ---------------------------------------------------------------- slam
slam = R.anim("slam", 2.8)
IMPACT = 1.4
RING_DOWN = (4.0, 4.6, -44.0)
for t, bow, drop, head, thigh, shin in (
        (0, 0, 0, 0, 0, 0), (0.45, -10, 0.5, -8, -6, 10), (1.0, -26, 1.2, -18, -10, 16),
        (1.2, -29, 1.4, -20, -10, 16), (1.4, 46, -6.5, -24, -38, 74), (1.6, 40, -5.8, -16, -36, 70),
        (2.2, 38, -5.8, -18, -36, 70), (2.8, 0, 0, 0, 0, 0)):
    slam.key("torso", "rotation", t, (bow, 0, 0))
    slam.key("body", "position", t, (0, drop, 0))
    slam.key("h_head", "rotation", t, (head, 0, 0))
    legs(slam, t, thigh, shin, thigh * 0.4, shin * 0.8, splay=abs(drop))
for t, ax, az, fx in ((0, -6, -7, -22), (0.45, -95, -18, -35), (1.0, -168, -16, -30), (1.2, -172, -15, -30),
                      (1.4, -92, -10, -8), (2.2, -88, -10, -10), (2.8, -6, -7, -22)):
    slam.key("arm_l", "rotation", t, (ax, 0, az))
    slam.key("forearm_l", "rotation", t, (fx, 0, 0))

# the right arm follows the ring up and down
arm_path = ((0, (-3, 0, 6)), (0.45, (-100, 0, 14)), (1.0, (-170, 0, 10)), (1.2, (-176, 0, 8)),
            (1.3, (-120, 0, 5)), (1.4, (-58, 0, 2)), (2.2, (-54, 0, 2)), (2.8, (-3, 0, 6)))
slam.keys("arm_r", "rotation", arm_path)
slam.rot("forearm_r", (0, (-8, 0, 0)), (1.0, (-30, 0, 0)), (1.2, (-34, 0, 0)), (1.4, (0, 0, 0)),
         (2.2, (0, 0, 0)), (2.8, (-8, 0, 0)))


def slam_ring(t, hand, hang):
    up = (hand[0] - 2, hand[1] + 8, hand[2] + 13)
    if t < 1.2:
        return vlerp(hang, up, smooth(seg(t, 0.15, 0.85)))
    if t < IMPACT:
        k = seg(t, 1.2, IMPACT) ** 1.4
        start = up
        ctrl = (8, 74, -38)
        a1 = vlerp(start, ctrl, k)
        a2 = vlerp(ctrl, RING_DOWN, k)
        return vlerp(a1, a2, k)
    if t <= 2.2:
        rattle = math.sin((t - IMPACT) * 38) * max(0, 1 - (t - IMPACT) / 0.3) * 1.8
        return (RING_DOWN[0], RING_DOWN[1] + abs(rattle), RING_DOWN[2])
    return vlerp(RING_DOWN, hang, smooth(seg(t, 2.2, 2.75)))


followers(slam, slam_ring, sway=0.5)

KEY_LAND = (24.0, 0.7, -35.0)


def key_flight(t):
    k = seg(t, 1.55, 1.95)
    p = vlerp((RING_DOWN[0] + 3, 6, RING_DOWN[2]), KEY_LAND, k)
    return (p[0], p[1] + math.sin(math.pi * k) * 17, p[2])


slam.bake("drop_key", "position", lambda t: R.offset_for("drop_key", slam, t, key_flight(t)), t0=1.55, dt=0.05)
slam.bake("drop_key", "rotation", lambda t: (-360 * seg(t, 1.55, 1.95), -30 - 180 * seg(t, 1.55, 1.95), 0),
          t0=1.55, dt=0.05)
slam.key("drop_key", "position", 0, (0, 0, 0), "step")

for i in range(8):
    n = "debris%d" % i
    ang = math.radians(i * 45 + 14)
    far = 13 + (i * 7) % 11

    def burst(t, ang=ang, far=far, n=n, i=i):
        k = seg(t, IMPACT, IMPACT + 0.6)
        p = (RING_DOWN[0] + math.sin(ang) * far * k, 1.5 + math.sin(math.pi * k) * (9 + i % 3 * 4),
             RING_DOWN[2] + math.cos(ang) * far * k)
        return R.offset_for(n, slam, t, p)

    slam.bake(n, "position", burst, t0=IMPACT, t1=2.1, dt=0.05)
    slam.key(n, "position", 0, (0, 0, 0), "step")
    slam.key(n, "position", 2.15, (0, 0, 0), "step")
    slam.scl(n, (0, (1, 1, 1)), (1.8, (1, 1, 1)), (2.1, (0.2, 0.2, 0.2)))
    slam.rot(n, (IMPACT, (0, 0, 0)), (2.1, (220 + i * 20, 130, 0)))

slam.hits.append({"type": "circle", "from": IMPACT, "to": 1.65, "x": round(RING_DOWN[0] / 16, 2),
                  "z": round(-RING_DOWN[2] / 16, 2), "r": 2.0, "yMin": 0.0, "yMax": 2.2})
lx, ly, lz = blocks(KEY_LAND)
slam.cues.append({"at": IMPACT, "name": "impact", "x": round(RING_DOWN[0] / 16, 2), "y": 0.0,
                  "z": round(-RING_DOWN[2] / 16, 2)})
slam.cues.append({"at": 1.95, "name": "keydrop", "x": lx, "y": ly, "z": lz})

# ---------------------------------------------------------------- stunned
stun = R.anim("stunned", 2.0, loop="loop", override=True)
for k in range(5):
    t = k * 0.5
    ang = 2 * math.pi * k / 4
    stun.key("body", "position", t, (math.sin(ang) * 0.8, -6.5 - math.cos(2 * ang) * 0.4, 0))
    stun.key("torso", "rotation", t, (19 + math.cos(ang) * 4, 0, math.sin(ang) * 7))
    stun.key("h_head", "rotation", t, (-12 + math.cos(ang) * 12, math.sin(ang) * 12, math.sin(ang + 1.3) * 20))
    stun.key("arm_r", "rotation", t, (-30 + math.sin(ang) * 4, 0, 18))
    stun.key("arm_l", "rotation", t, (-52 - math.sin(ang) * 4, 0, -34))
    stun.key("forearm_r", "rotation", t, (-4, 0, 0))
    stun.key("forearm_l", "rotation", t, (-24, 0, 0))
    legs(stun, t, -38, 74, -34, 66, splay=10)
followers(stun, lambda t, hand, hang: (hang[0] + 4, max(5.0, hang[1] - 3), hang[2] - 4), dt=0.1, sway=0.6)
for i in range(3):
    n = "star%d" % i

    def orbit(t, i=i, n=n):
        ang = 2 * math.pi * (t / 2.0 + i / 3.0)
        head = R.point("h_head", stun, t, (0, 57, -1))
        return R.offset_for(n, stun, t, (head[0] + math.cos(ang) * 11, head[1] + 3 + math.sin(ang * 2) * 1.5,
                                         head[2] + math.sin(ang) * 11))

    stun.bake(n, "position", orbit, dt=0.1, interp="catmullrom")
    stun.rot(n, (0, (0, 0, 0)), (1.0, (180, 180, 0)), (2.0, (360, 360, 0)))

# ---------------------------------------------------------------- spawn
spawn = R.anim("spawn", 2.4)
for t, drop, bow, head, spread, thigh, shin in (
        (0, -66, 40, 34, 0, -40, 78), (0.4, -62, 40, 34, 0, -40, 78), (1.0, -30, 30, 22, 6, -40, 78),
        (1.45, -5, 4, 0, 16, -34, 66), (1.75, 1.2, -18, -32, 58, -8, 14), (2.0, 0, -15, -26, 52, -6, 10),
        (2.4, 0, 0, 0, 7, 0, 0)):
    spawn.key("body", "position", t, (0, drop, 0))
    spawn.key("torso", "rotation", t, (bow, 0, 0))
    spawn.key("h_head", "rotation", t, (head, 0, 0))
    spawn.key("arm_r", "rotation", t, (-12 - spread * 0.4, 0, spread))
    spawn.key("arm_l", "rotation", t, (-12 - spread * 0.4, 0, -spread))
    spawn.key("forearm_r", "rotation", t, (-20, 0, 0))
    spawn.key("forearm_l", "rotation", t, (-24, 0, 0))
    legs(spawn, t, thigh, shin, thigh, shin, splay=6)
spawn.pos("chain_pile", (0, (0, 14, 0)), (0.35, (0, 25, 0)), (1.0, (0, 23, 0)), (1.5, (0, 24, 0)),
          (2.0, (0, 8, 0)), (2.4, (0, 0, 0)))
spawn.rot("chain_pile", (0, (0, 0, 0)), (0.8, (0, 70, 0)), (1.6, (0, 130, 0)), (2.4, (0, 150, 0)))
spawn.scl("chain_pile", (0, (0.5, 0.5, 0.5)), (0.5, (1.15, 1.15, 1.15)), (1.5, (1, 1, 1)), (2.0, (0.5, 0.5, 0.5)))
followers(spawn, dt=0.05, sway=2.0, cycles=2)
spawn.cues.append({"at": 0.35, "name": "rumble", "x": 0, "y": 0.0, "z": 0})
spawn.cues.append({"at": 1.75, "name": "roar", "x": 0, "y": 3.0, "z": 0})

# ---------------------------------------------------------------- death
death = R.anim("death", 2.8, loop="hold")
for t, drop, bow, head, ax, az, thigh, shin in (
        (0, 0, 0, 0, -6, 6, 0, 0), (0.3, 1.5, -24, -34, -60, 66, -8, 10), (0.6, 0, -16, -20, -48, 52, -10, 20),
        (1.0, -9, 14, 16, -14, 20, -42, 84), (1.5, -17, 58, 34, -62, 18, -62, 118),
        (2.0, -24, 74, 44, -76, 22, -70, 130), (2.8, -30, 78, 46, -80, 24, -70, 130)):
    death.key("body", "position", t, (0, drop, 0))
    death.key("torso", "rotation", t, (bow, 0, 0))
    death.key("h_head", "rotation", t, (head, 0, head * 0.3))
    death.key("arm_r", "rotation", t, (ax, 0, az))
    death.key("arm_l", "rotation", t, (ax * 0.8, 0, -az))
    death.key("forearm_r", "rotation", t, (-18, 0, 0))
    death.key("forearm_l", "rotation", t, (-30, 0, 0))
    legs(death, t, thigh, shin, thigh * 0.8, shin * 0.85, splay=10)
death.scl("body", (0, (1, 1, 1)), (1.45, (1, 1, 1)), (1.9, (0.72, 0.6, 0.72)), (2.35, (0, 0, 0)))
death.pos("chain_pile", (0, (0, 0, 0)), (0.9, (0, 4, 0)), (1.5, (0, 21, 0)), (1.95, (0, 25.5, 0)), (2.2, (0, 24, 0)))
death.scl("chain_pile", (0, (0.6, 0.6, 0.6)), (1.5, (0.9, 0.9, 0.9)), (2.2, (1.2, 1.1, 1.2)))
RING_REST = (19.0, 5.0, -15.0)
followers(death, lambda t, hand, hang: vlerp(hang, RING_REST, smooth(seg(t, 0.7, 1.4))), sway=0.8)


def mask_path(t):
    start = R.point("h_head", death, 1.35, (0, 48, -7))
    k = seg(t, 1.35, 2.15)
    p = vlerp(start, (-3, 12.5, -10), k)
    bounce = math.sin(math.pi * seg(t, 2.15, 2.4)) * 3
    return (p[0], lerp(start[1], 12.5, k * k) + bounce, p[2])


death.bake("drop_mask", "position", lambda t: R.offset_for("drop_mask", death, t, mask_path(t)), t0=1.35, dt=0.05)
death.key("drop_mask", "position", 0, (0, 0, 0), "step")
# rotation keys: negative x tips the top of the mask backwards so it lands face up
death.rot("drop_mask", (1.35, (20, 0, 0)), (2.15, (-68, 25, 12)), (2.8, (-68, 25, 12)))
death.cues.append({"at": 2.15, "name": "clang", "x": -0.19, "y": 0.7, "z": 0.62})


R.hide_unused(("pile_", "drop_", "star", "debris"))


def previews(only=None):
    mid, half = (0, 30, 0), 46
    if not only:
        me_preview.turnaround("cc_gaoler", (0, 28, 0), 34, anim="idle", t=0.0)
    wide, top = ((0, 24, -8), 66), ((0, 0, -8), 84)
    shots = {
        "idle": ([0, 0.6, 1.2, 1.8], mid, half, None),
        "walk": ([0, 0.3, 0.6, 0.9], mid, half, None),
        "swing_low": ([0.6, 1.0, 1.3, 1.5, 1.7], wide[0], wide[1], top),
        "swing_high": ([0.6, 1.0, 1.3, 1.5, 1.7], (0, 30, -8), wide[1], top),
        "slam": ([0.7, 1.15, 1.3, 1.45, 1.95], (0, 34, -14), 60, top),
        "stunned": ([0, 0.5, 1.0, 1.5], mid, half, None),
        "spawn": ([0.2, 0.9, 1.4, 1.75, 2.4], mid, half, None),
        "death": ([0.3, 1.0, 1.6, 2.1, 2.8], mid, half, None),
    }
    for name, (ts, centre, h, tv) in shots.items():
        if only and name not in only:
            continue
        me_preview.animation("cc_gaoler", name, ts, centre, h, top=tv)


if __name__ == "__main__":
    R.export(visible_box=(12, 7, 3))
    args = sys.argv[1:]
    if "--no-preview" not in args:
        previews([x for x in args if not x.startswith("-")] or None)
