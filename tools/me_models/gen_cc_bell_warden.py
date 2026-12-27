#!/usr/bin/env python3
"""Bell Warden: a tall hooded keeper with a porcelain face and a great bronze bell slung from a
yoke, which he strikes with a mallet (cc_bell_warden).

Front is -Z, the model's right hand side is +X. About 6 blocks tall. The timings here are the
ones BellWarden.java uses.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_rig import (Rig, aim_down, chain_link, euler_from_matrix, euler_zyx, hitbox_and_shadow, lerp,  # noqa: E402
                    mat_t, mat_vec, seg, smooth, vadd, vlen, vlerp, vmul, vnorm, vsub)
from me_boss_kit import aim, keyed, octa, place, times  # noqa: E402
import me_preview  # noqa: E402

R = Rig("cc_bell_warden")
R.share_textures = True
TAU = 2 * math.pi

R.bone("root", (0, 0, 0))
R.bone("turn", (0, 0, 0), "root")
SIDES = ((1, "r"), (-1, "l"))


def sbox(bone, s, x0, x1, y0, y1, z0, z1, mat, **kw):
    R.box(bone, (x0 * s, y0, z0), (x1 * s, y1, z1), mat, **kw)


# ---------------------------------------------------------------- the robe
R.bone("robe", (0, 44, 0), "turn")
R.box("robe", (-9, 3, -6), (9, 44, 6), "robe_dark")
for s in (-1, 1):
    R.box("robe", (3 * s, 0, -10), (8 * s, 4, -3), "iron_dark")                # boots under the hem
for name, sign in (("robe_f", -1), ("robe_b", 1)):
    R.bone(name, (0, 43, 7 * sign), "robe")
    for y0, y1, half, z in ((28, 43, 11.0, 7.2), (14, 28, 13.0, 8.6), (2.4, 14, 15.0, 10.0)):
        R.box(name, (-half, y0, sign * (z - 2.4)), (half, y1, sign * z), "robe")
        for x in (-half * 0.55, half * 0.55):                                  # deep folds
            R.box(name, (x - 1.6, y0, sign * z), (x + 1.6, y1, sign * (z + 0.9)), "robe_dark")
    R.box(name, (-15.4, 2.4, sign * 7.4), (15.4, 5, sign * 10.5), "trim")
    for x in (-13, -5.5, 2, 9.5):                                              # a ragged hem
        R.box(name, (x, 0.2, sign * 8), (x + 3.6, 2.4, sign * 9.8), "robe_dark")
R.box("robe_f", (-3.2, 3, -11.4), (3.2, 43, -10.0), "trim")                    # the stole down the front
for y in (9, 19, 29):
    R.box("robe_f", (-1.4, y, -11.9), (1.4, y + 2.8, -11.3), "violet")
for s, side in SIDES:
    n = "robe_" + side
    R.bone(n, (10 * s, 43, 0), "robe")
    for y0, y1, x0, x1, z in ((28, 43, 8.6, 12, 7.4), (14, 28, 10.4, 14, 8.8), (2.4, 14, 12.4, 16.4, 10)):
        sbox(n, s, x0, x1, y0, y1, -z, z, "robe")
    sbox(n, s, 12.6, 17, 2.4, 5, -10.4, 10.4, "trim")

# ---------------------------------------------------------------- chest and mantle
R.bone("torso", (0, 43, 0), "turn")
R.box("torso", (-11.4, 42, -7.4), (11.4, 66, 7.4), "robe")
R.box("torso", (-12.4, 42, -8.4), (12.4, 47, 8.4), "leather_dark")
R.box("torso", (-4, 41.4, -9.4), (4, 47.6, -8.2), "gold")
R.box("torso", (-1.4, 43, -9.9), (1.4, 46, -9.3), "violet")
for s in (-1, 1):
    R.box("torso", (6 * s, 47, -8.2), (9 * s, 66, -7.2), "trim")
R.box("torso", (-16, 62, -9), (16, 70, 9), "robe_dark")                        # the mantle
R.box("torso", (-19, 64, -7), (19, 68.6, 7), "robe_dark")
R.box("torso", (-16.4, 61, -9.4), (16.4, 62.8, 9.4), "trim")
for x in (-14, -8.5, 5.7, 11.2):
    R.box("torso", (x, 57, -9.2), (x + 2.8, 61, -8.4), "robe_dark")
    R.box("torso", (x + 0.8, 55.4, -9.3), (x + 2, 57, -8.7), "gold")
octa(R, "torso", (0, 64, -9.6), 3.2, 0.8, "gold", axis="z")
octa(R, "torso", (0, 64, -10.4), 1.8, 0.3, "violet", axis="z")

# ---------------------------------------------------------------- hood and mask
R.bone("head", (0, 70, 0), "torso")
R.box("head", (-6, 68, -5), (6, 73, 5), "leather_dark")
R.box("head", (-9.4, 72, -5), (9.4, 89, 10), "robe_dark")
R.box("head", (-7.4, 88.6, -4), (7.4, 92, 8), "robe_dark")
R.box("head", (-4.6, 91.4, -1), (4.6, 94, 9.4), "robe_dark")
for s in (-1, 1):
    R.box("head", (7.4 * s, 71, -10.6), (10.8 * s, 88, -5), "robe")
    R.box("head", (7.0 * s, 71, -11.2), (8.4 * s, 87, -10.2), "trim")
R.box("head", (-10.8, 85.6, -12.4), (10.8, 89.6, -5), "robe")
R.box("head", (-8.4, 85.2, -12.9), (8.4, 86.6, -12), "trim")
R.box("head", (-6.8, 72, -7), (6.8, 86, -5), "black")
R.bone("tassel", (0, 91, 10), "head")
R.box("tassel", (-0.8, 80, 9.6), (0.8, 92, 11.2), "trim")
R.box("tassel", (-2.2, 76, 8.4), (2.2, 80.6, 12.4), "gold")

R.bone("mask", (0, 79, -8), "head")
R.box("mask", (-5.6, 75, -10), (5.6, 85, -7.6), "mask")
R.box("mask", (-4.4, 72.6, -9.8), (4.4, 75, -7.6), "mask")
R.box("mask", (-2.6, 71, -9.6), (2.6, 72.6, -7.8), "mask")
R.box("mask", (-6, 81.6, -10.6), (6, 83, -9.6), "mask")                       # heavy brow
R.box("mask", (-0.8, 76.6, -11), (0.8, 81.6, -10), "mask")                    # nose
R.bone("eyes", (0, 80.2, -10.4), "mask")
for s in (-1, 1):
    R.box("mask", (1.4 * s, 79, -10.3), (4.8 * s, 81.6, -10), "black")
    R.box("eyes", (2 * s, 79.5, -10.6), (4.2 * s, 80.9, -10.3), "violet")
R.box("mask", (-3.4, 74, -10.2), (3.4, 74.7, -9.8), "black")                    # the sewn mouth
for x in (-2.8, -1.2, 0.4, 2.0):
    R.box("mask", (x, 72.9, -10.3), (x + 0.6, 75.8, -10), "rope")

# ---------------------------------------------------------------- the yoke and its chimes
R.bone("yoke", (0, 72, 6), "torso")
R.box("yoke", (-33, 69.4, 4), (33, 74, 9.4), "wood")
R.box("yoke", (-20, 73.4, 4.6), (20, 75.4, 8.8), "wood_dark")
for s, side in SIDES:
    sbox("yoke", s, 31, 36, 68.4, 75, 3, 10.4, "iron_band")
    sbox("yoke", s, 36, 39, 70, 73.4, 5, 8.4, "gold")
    sbox("yoke", s, 9, 12, 68.8, 74.6, 3.4, 10, "iron_dark")
    sbox("yoke", s, 9.6, 11.4, 71, 73, -5, 4, "iron")                          # arms that hold the bell chains
    n = "chime_" + side
    R.bone(n, (33 * s, 69.4, 6.6), "yoke")
    chain_link(R, n, (33 * s, 66, 6.6), 7, 3.4, 1.1, "iron", plane="x")
    chain_link(R, n, (33 * s, 60.6, 6.6), 7, 3.4, 1.1, "iron_dark", plane="z")
    octa(R, n, (33 * s, 56, 6.6), 2.2, 1.6, "bronze_dark")
    octa(R, n, (33 * s, 52, 6.6), 3.4, 2.8, "bronze")
    octa(R, n, (33 * s, 48.8, 6.6), 4.4, 1.0, "bronze")
    R.box(n, (33 * s - 0.8, 45.6, 5.8), (33 * s + 0.8, 48.4, 7.4), "violet")

# ---------------------------------------------------------------- the great bell
BELL = (0.0, 72.0, -4.0)
MOUTH = (0.0, -17.0)            # x, z of the bell's middle
R.bone("bell", BELL, "torso")
MOUTH_Z = -20.0
for s, side in SIDES:
    strap = "strap_" + side
    top = (10.5 * s, 72, -4)
    R.bone(strap, top, "bell", rotation=(30, 0, 0))
    for k in range(5):
        chain_link(R, strap, (top[0], 72 - 3.0 - k * 5.0, -4), 6.4, 3.6, 1.2, "iron" if k % 2 else "iron_dark",
                   plane="x" if k % 2 == 0 else "z")
for s, side in SIDES:
    R.bone("bell_" + side, (0, 48, MOUTH_Z), "bell")


def bell_ring(y0, y1, radius, mat, thick=2.2):
    """A hollow eight sided ring of the bell, split into a right and a left half."""
    width = 2 * radius * 0.4142 + 0.5
    ym, h = (y0 + y1) / 2, y1 - y0
    for a in range(0, 360, 45):
        r = math.radians(a)
        inner = radius - thick / 2
        x, z = inner * math.sin(r), MOUTH_Z + inner * math.cos(r)
        if a in (0, 180):
            for s, side in SIDES:
                R.box("bell_" + side, (0, y0, z - thick / 2), (s * width / 2, y1, z + thick / 2), mat)
        elif a in (90, 270):
            side = "r" if a == 90 else "l"
            R.cbox("bell_" + side, (x, ym, z), (thick, h, width), mat)
        else:
            side = "r" if a < 180 else "l"
            R.cbox("bell_" + side, (x, ym, z), (width, h, thick), mat, rot=("y", 45 if a in (45, 225) else -45))


bell_ring(21.4, 25.0, 15.6, "bronze_dark", 3.0)
bell_ring(25.0, 28.6, 14.0, "bronze")
bell_ring(28.6, 33.0, 12.4, "verdigris")
bell_ring(33.0, 42.6, 11.4, "bronze")
bell_ring(42.6, 46.0, 9.4, "bronze_dark")
bell_ring(46.0, 48.4, 6.8, "bronze")
for s, side in SIDES:
    b = "bell_" + side
    sbox(b, s, 0, 4.6, 48, 49.6, MOUTH_Z - 4.6, MOUTH_Z + 4.6, "bronze_dark")
    sbox(b, s, 1.6, 3.8, 49.4, 53.6, MOUTH_Z - 1.6, MOUTH_Z + 1.6, "iron_band")    # the hanging loops
    sbox(b, s, 7.8, 10.2, 49.6, 52.4, MOUTH_Z - 1.2, MOUTH_Z + 1.2, "iron_dark")
    sbox(b, s, 1.6, 10.2, 50.8, 52.6, MOUTH_Z - 1.0, MOUTH_Z + 1.0, "iron_dark")
    for a in (22.5, 67.5, 112.5, 157.5):                                     # violet runes round the waist
        r = math.radians(a * s)
        x, z = 11.9 * math.sin(r), MOUTH_Z + 11.9 * math.cos(r)
        R.cbox(b, (x, 37.6, z), (1.8, 4.4, 1.8), "violet", rot=("y", 45))
R.bone("clapper", (0, 45, MOUTH_Z), "bell")
R.box("clapper", (-1.1, 22, MOUTH_Z - 1.1), (1.1, 45, MOUTH_Z + 1.1), "iron_dark")
octa(R, "clapper", (0, 19.6, MOUTH_Z), 3.8, 2.8, "iron")
octa(R, "clapper", (0, 16.4, MOUTH_Z), 2.0, 0.8, "violet")

# ---------------------------------------------------------------- arms
L1, L2 = 17.0, 20.0             # shoulder to elbow, elbow to grip
for s, side in SIDES:
    arm, fore, hand = "arm_" + side, "forearm_" + side, "hand_" + side
    R.bone(arm, (18 * s, 66, 0), "torso")
    R.bone(fore, (18 * s, 49, 0), arm)
    R.bone(hand, (18 * s, 32, 0), fore)
    sbox(arm, s, 14, 22, 48, 68, -4.4, 4.4, "robe")
    sbox(arm, s, 13.6, 22.4, 60, 63, -4.8, 4.8, "trim")
    sbox(fore, s, 13.6, 22.4, 42, 50, -4.8, 4.8, "robe")
    sbox(fore, s, 13, 23, 36, 43, -5.6, 5.6, "robe")
    sbox(fore, s, 12.6, 23.4, 33.6, 36.4, -6, 6, "trim")
    sbox(fore, s, 15.4, 20.6, 31, 35, -2.6, 2.6, "leather_dark")
    sbox(hand, s, 14.8, 21.2, 25.4, 32, -3, 3, "bone")
    sbox(hand, s, 14.6, 21.4, 28.6, 31, -3.4, 3.4, "leather_dark")
    sbox(hand, s, 13.2, 15.2, 26, 30, -2.4, 0.4, "bone")
    for x in (15.2, 17.3, 19.4):
        sbox(hand, s, x, x + 1.6, 22.4, 26, -2.6, -0.4, "bone")
R.bone("finger", (-18, 26, -1.5), "hand_l")
R.box("finger", (-19, 16, -2.6), (-16.8, 26, -0.4), "bone")

# ---------------------------------------------------------------- the mallet
MALLET = (0.0, -40.0, 0.0)
MALLET_LEN = 22.0
R.bone("mallet", MALLET, "root")


def mb(x0, x1, y0, y1, z0, z1, mat, **kw):
    R.box("mallet", (x0, MALLET[1] + y0, z0), (x1, MALLET[1] + y1, z1), mat, **kw)


mb(-1.2, 1.2, -MALLET_LEN, 7, -1.2, 1.2, "wood_dark")
mb(-1.8, 1.8, 6, 8.4, -1.8, 1.8, "gold")
mb(-1.6, 1.6, -3, 3, -1.6, 1.6, "leather")
mb(-4.4, 4.4, -MALLET_LEN - 4.4, -MALLET_LEN + 4.4, -6.4, 6.4, "wood")
mb(-5, 5, -MALLET_LEN - 5, -MALLET_LEN + 5, -7.6, -5, "iron_band")
mb(-5, 5, -MALLET_LEN - 5, -MALLET_LEN + 5, 5, 7.6, "iron_band")
mb(-2, 2, -MALLET_LEN - 2, -MALLET_LEN + 2, -8.4, -7.4, "violet")

hitbox_and_shadow(R, 34, 92, 72, 48)


# ---------------------------------------------------------------- posing helpers
def arm_to(a, side, t, target, pole):
    """Keys the arm so the grip of the hand reaches `target` (model space), elbow toward `pole`."""
    s = 1 if side == "r" else -1
    m, _ = R.transform("torso", a, t)
    shoulder = R.point("torso", a, t, (18 * s, 66, 0))
    reach = vsub(target, shoulder)
    dist = max(abs(L1 - L2) + 0.5, min(L1 + L2 - 0.2, vlen(reach)))
    u = vnorm(reach)
    dot = sum(pole[i] * u[i] for i in range(3))
    p = vnorm(tuple(pole[i] - u[i] * dot for i in range(3)))
    cos_a = max(-1.0, min(1.0, (L1 * L1 + dist * dist - L2 * L2) / (2 * L1 * dist)))
    sin_a = math.sqrt(1 - cos_a * cos_a)
    elbow = vadd(shoulder, vadd(vmul(u, L1 * cos_a), vmul(p, L1 * sin_a)))
    alpha, psi = aim_down(mat_vec(mat_t(m), vsub(elbow, shoulder)))
    upper = R.keys_for_euler("arm_" + side, (alpha, psi, 0))
    a.key("arm_" + side, "rotation", t, upper, "linear")
    m2, _ = R.transform("arm_" + side, a, t)
    alpha2, psi2 = aim_down(mat_vec(mat_t(m2), vsub(vadd(shoulder, vmul(u, dist)), elbow)))
    a.key("forearm_" + side, "rotation", t, R.keys_for_euler("forearm_" + side, (alpha2, psi2, 0)), "linear")


def arms(a, right, left, dt=0.05):
    """right / left: fn(t) -> (grip target, elbow direction). Call after the torso has been posed."""
    for side, fn in (("r", right), ("l", left)):
        prev = {}
        for t in times(a, dt):
            target, pole = fn(t)
            arm_to(a, side, t, target, pole)
            for bone in ("arm_" + side, "forearm_" + side):
                keys = a.channels[(bone, "rotation")]
                index = next(i for i, k in enumerate(keys) if abs(k[0] - round(t, 4)) < 1e-4)
                value = keys[index][1]
                if bone in prev:                                        # no spinning the long way round
                    value = tuple(v - 360.0 * round((v - prev[bone][i]) / 360.0) for i, v in enumerate(value))
                    keys[index] = (keys[index][0], value, keys[index][2])
                prev[bone] = value


def grip(a, side, t):
    s = 1 if side == "r" else -1
    return R.point("hand_" + side, a, t, (18 * s, 29, 0))


def mallet(a, dir_fn, at=None, dt=0.05):
    place(R, a, "mallet", at if at else (lambda t: grip(a, "r", t)), dt=dt)
    aim(R, a, "mallet", dir_fn, dt=dt)


def path(points):
    """fn(t) from [(time, (target, pole))]."""
    targets = [(t, p[0]) for t, p in points]
    poles = [(t, p[1]) for t, p in points]
    return lambda t: (keyed(targets, t), keyed(poles, t))


def aimed(points):
    return lambda t: vnorm(keyed(points, t))


def body(a, t, drop=0.0, lean=0.0, twist=0.0, roll=0.0, head=(0, 0, 0)):
    a.key("torso", "rotation", t, (lean, twist, roll))
    a.key("torso", "position", t, (0, drop, 0))
    a.key("robe", "position", t, (0, min(0.0, drop) * 0.3, 0))
    a.key("head", "rotation", t, head)


def skirts(a, t, front=0.0, back=0.0, side=0.0):
    a.key("robe_f", "rotation", t, (front, 0, 0))
    a.key("robe_b", "rotation", t, (back, 0, 0))
    a.key("robe_r", "rotation", t, (0, 0, side))
    a.key("robe_l", "rotation", t, (0, 0, -side))


def eyes(a, *pairs):
    a.scl("eyes", *[(t, (v, v, v)) for t, v in pairs])


# where the hands rest
REST_R = ((26.0, 37.0, -5.0), (0.8, 0.0, 0.6))
REST_L = ((-25.0, 37.0, -5.0), (-0.8, 0.0, 0.6))
REST_MALLET = (0.34, -0.9, -0.28)
# where they go
LOW_BACK = ((33.0, 40.0, 10.0), (0.7, 0.2, 0.7))
LOW_HIT = ((33.0, 32.0, -18.0), (1.0, 0.1, 0.3))
HIGH_UP = ((26.0, 90.0, -2.0), (1.0, -0.2, 0.3))
HIGH_HIT = ((17.0, 62.0, -21.0), (1.0, 0.3, 0.3))
HUSH_L = ((-3.0, 63.0, -17.0), (-1.0, -0.6, 0.2))
STOP_R = ((19.0, 40.0, -21.0), (1.0, -0.1, 0.4))
HOLD_L = ((-19.0, 36.0, -19.0), (-1.0, -0.1, 0.4))
YOKE_R = ((29.0, 75.0, 3.0), (0.6, -1.0, -0.2))
YOKE_L = ((-29.0, 75.0, 3.0), (-0.6, -1.0, -0.2))


def chimes(a, t, r, l):
    a.key("chime_r", "rotation", t, (r * 0.4, 0, r))
    a.key("chime_l", "rotation", t, (l * 0.4, 0, l))


# ---------------------------------------------------------------- idle
idle = R.anim("idle", 3.2, loop="loop", override=False)
for t, k, look, swing in ((0, 0, 0, 0), (0.8, 0.7, 7, 3.5), (1.6, 1, 0, 0), (2.4, 0.7, -7, -3.5), (3.2, 0, 0, 0)):
    body(idle, t, drop=-0.8 * k, lean=1.6 * k, head=(2 * k, look, 0))
    idle.key("bell", "rotation", t, (swing, 0, swing * 0.5))
    idle.key("clapper", "rotation", t, (-swing * 2, 0, -swing))
    chimes(idle, t, swing * 1.6, -swing * 1.2)
    skirts(idle, t, -1.5 * k, 2 * k, 1.5 * k)
    idle.key("tassel", "rotation", t, (swing * 2, 0, swing))
eyes(idle, (0, 1), (1.5, 1), (1.6, 0.2), (1.7, 1), (3.2, 1))
arms(idle, lambda t: ((REST_R[0][0], REST_R[0][1] - 0.8 * math.sin(math.pi * t / 3.2), REST_R[0][2]), REST_R[1]),
     lambda t: ((REST_L[0][0], REST_L[0][1] - 0.8 * math.sin(math.pi * t / 3.2), REST_L[0][2]), REST_L[1]), dt=0.2)
mallet(idle, lambda t: vnorm(REST_MALLET), dt=0.2)

# ---------------------------------------------------------------- glide
glide = R.anim("glide", 1.6, loop="loop", override=False)
for t, k in ((0, 0), (0.4, 1), (0.8, 0), (1.2, -1), (1.6, 0)):
    body(glide, t, drop=1.0 + 0.8 * abs(k), lean=9, roll=2.2 * k, head=(-7, 0, -k))
    glide.key("bell", "rotation", t, (7 + 3 * abs(k), 0, 6 * k))
    glide.key("clapper", "rotation", t, (-10, 0, -12 * k))
    chimes(glide, t, 12 * k + 4, 12 * k - 4)
    skirts(glide, t, 7 + 3 * k, 16 + 4 * abs(k), 3 + 2 * k)
    glide.key("tassel", "rotation", t, (20, 0, 8 * k))
eyes(glide, (0, 1))
arms(glide, lambda t: ((27, 39, 0), REST_R[1]), lambda t: ((-27, 39, 0), REST_L[1]), dt=0.2)
mallet(glide, lambda t: vnorm((0.3, -0.8, 0.5)), dt=0.2)

# ---------------------------------------------------------------- spawn
spawn = R.anim("spawn", 2.4)
spawn.pos("turn", (0, (0, -100, 0)), (0.3, (0, -88, 0)), (1.2, (0, -14, 0)), (1.55, (0, 3, 0)), (1.8, (0, 0, 0)),
          (2.4, (0, 0, 0)))
for t, lean, hx, drop in ((0, 30, 34, -4), (1.0, 24, 30, -4), (1.55, -12, -20, 2), (1.9, -8, -14, 1), (2.4, 0, 0, 0)):
    body(spawn, t, drop=drop, lean=lean, head=(hx, 0, 0))
    skirts(spawn, t, -lean * 0.4, max(0, lean) * 0.6, abs(lean) * 0.6)
spawn.rot("bell", (0, (30, 0, 0)), (1.3, (26, 0, 0)), (1.6, (-22, 0, 0)), (1.85, (12, 0, 0)), (2.1, (-6, 0, 0)),
          (2.4, (0, 0, 0)))
spawn.rot("clapper", (0, (40, 0, 0)), (1.3, (34, 0, 0)), (1.6, (-40, 0, 0)), (1.85, (28, 0, 0)), (2.1, (-14, 0, 0)),
          (2.4, (0, 0, 0)))
for t, r in ((0, 0), (1.2, 10), (1.55, 46), (1.8, -30), (2.05, 16), (2.4, 0)):
    chimes(spawn, t, r, -r)
eyes(spawn, (0, 0), (1.45, 0), (1.6, 2.6), (1.9, 1), (2.4, 1))


def risen(fn):
    """The hands come up through the floor with the rest of the body."""
    def at(t):
        target, pole = fn(t)
        lift = spawn.value("turn", "position", t)[1]
        return (target[0], target[1] + lift, target[2]), pole
    return at


arms(spawn, risen(path([(0, REST_R), (1.1, REST_R), (1.55, ((38, 58, -4), (0.4, -1, 0.5))),
                        (1.9, ((38, 56, -6), (0.4, -1, 0.5))), (2.4, REST_R)])),
     risen(path([(0, REST_L), (1.1, REST_L), (1.55, ((-38, 58, -4), (-0.4, -1, 0.5))),
                 (1.9, ((-38, 56, -6), (-0.4, -1, 0.5))), (2.4, REST_L)])))
mallet(spawn, aimed([(0, REST_MALLET), (1.1, REST_MALLET), (1.55, (0.9, 0.4, -0.2)), (1.9, (0.9, 0.3, -0.2)),
                     (2.4, REST_MALLET)]))
spawn.cues.append({"at": 0.3, "name": "bell", "x": 0, "y": 0, "z": 0})
spawn.cues.append({"at": 1.6, "name": "bell", "x": 0, "y": 2.0, "z": 1.3})

# ---------------------------------------------------------------- toll_low: a crouching swing into the bell's side
STRIKE = 1.0
low = R.anim("toll_low", 2.4)
for t, drop, lean, twist, hx in ((0, 0, 0, 0, 0), (0.65, -5, 14, 30, -6), (0.8, -6, 16, 34, -8), (1.0, -8, 22, -16, -12),
                                 (1.35, -6, 18, -22, -10), (2.4, 0, 0, 0, 0)):
    body(low, t, drop=drop, lean=lean, twist=twist, head=(hx, -twist * 0.7, 0))
    skirts(low, t, -lean * 0.5, lean * 0.8, 6 if 0 < t < 2.4 else 0)
low.rot("bell", (0, (0, 0, 0)), (0.65, (-6, -26, 3)), (1.0, (-10, 14, 0)), (1.18, (-12, 12, -20)),
        (1.45, (-6, 6, 13)), (1.72, (-4, 0, -8)), (2.0, (-2, 0, 4)), (2.4, (0, 0, 0)))
low.rot("clapper", (0, (0, 0, 0)), (1.0, (0, 0, 8)), (1.18, (0, 0, -34)), (1.45, (0, 0, 26)), (1.72, (0, 0, -16)),
        (2.0, (0, 0, 8)), (2.4, (0, 0, 0)))
for t, r in ((0, 0), (0.65, 16), (1.1, -34), (1.45, 22), (1.8, -12), (2.4, 0)):
    chimes(low, t, r, r * 0.8)
eyes(low, (0, 1), (0.8, 0.6), (1.0, 2.4), (1.5, 1.2), (2.4, 1))
arms(low, path([(0, REST_R), (0.65, LOW_BACK), (0.82, LOW_BACK), (1.0, LOW_HIT), (1.2, ((36, 37, -14), LOW_HIT[1])),
                (2.4, REST_R)]),
     path([(0, REST_L), (0.65, ((-30, 46, -12), (-1, -0.2, 0.3))), (1.0, ((-32, 34, 4), (-0.8, 0, 0.6))),
           (1.6, ((-30, 36, 2), (-0.8, 0, 0.6))), (2.4, REST_L)]))
mallet(low, aimed([(0, REST_MALLET), (0.65, (0.5, -0.15, 0.85)), (0.84, (0.6, -0.2, 0.78)), (1.0, (-1.0, -0.12, 0.05)),
                   (1.2, (-0.75, -0.1, 0.6)), (2.4, REST_MALLET)]))
low.cues.append({"at": STRIKE, "name": "toll_low", "x": 0, "y": 2.0, "z": 1.3})

# ---------------------------------------------------------------- toll_high: rears up and hammers the crown
high = R.anim("toll_high", 2.4)
for t, drop, lean, hx in ((0, 0, 0, 0), (0.65, 4, -14, -20), (0.82, 5, -17, -22), (1.0, -3, 20, 8),
                          (1.3, -2, 16, 6), (2.4, 0, 0, 0)):
    body(high, t, drop=drop, lean=lean, head=(hx, 0, 0))
    skirts(high, t, -lean * 0.5, lean * 0.7, 3 if 0 < t < 2.4 else 0)
high.rot("bell", (0, (0, 0, 0)), (0.65, (16, 0, 0)), (1.0, (-4, 0, 0)), (1.18, (-24, 0, 0)), (1.45, (14, 0, 0)),
         (1.72, (-9, 0, 0)), (2.0, (4, 0, 0)), (2.4, (0, 0, 0)))
high.scl("bell", (0, (1, 1, 1)), (1.0, (1, 1, 1)), (1.08, (1.1, 0.9, 1.1)), (1.25, (0.96, 1.05, 0.96)), (1.45, (1, 1, 1)))
high.rot("clapper", (0, (0, 0, 0)), (1.0, (10, 0, 0)), (1.18, (-38, 0, 0)), (1.45, (30, 0, 0)), (1.72, (-18, 0, 0)),
         (2.0, (8, 0, 0)), (2.4, (0, 0, 0)))
for t, r in ((0, 0), (0.7, -10), (1.1, 40), (1.45, -24), (1.8, 12), (2.4, 0)):
    chimes(high, t, r, -r)
eyes(high, (0, 1), (0.65, 1.8), (0.82, 2.2), (1.0, 3.0), (1.5, 1.2), (2.4, 1))
arms(high, path([(0, REST_R), (0.65, HIGH_UP), (0.84, ((24, 94, 2), HIGH_UP[1])), (1.0, HIGH_HIT),
                 (1.3, ((18, 64, -20), HIGH_HIT[1])), (2.4, REST_R)]),
     path([(0, REST_L), (0.65, ((-34, 80, -4), (-1, -0.4, 0.3))), (1.0, ((-33, 42, -8), (-0.8, 0, 0.6))),
           (2.4, REST_L)]))
mallet(high, aimed([(0, REST_MALLET), (0.65, (0.1, 0.8, 0.6)), (0.84, (0.0, 0.55, 0.83)), (1.0, (-0.78, -0.62, -0.04)),
                    (1.3, (-0.7, -0.5, -0.2)), (2.4, REST_MALLET)]))
high.cues.append({"at": STRIKE, "name": "toll_high", "x": 0, "y": 3.0, "z": 1.3})

# ---------------------------------------------------------------- silence: a finger to the mask, the bell stopped
quiet = R.anim("silence", 2.0, loop="hold")
for t, lean, hx, hy, roll in ((0, 0, 0, 0, 0), (0.3, 8, 12, -8, -4), (0.45, 7, 9, -6, -3), (2.0, 7, 10, -6, -3)):
    body(quiet, t, drop=-2 if t > 0 else 0, lean=lean, head=(hx, hy, roll * 2))
    skirts(quiet, t)
quiet.rot("bell", (0, (0, 0, 0)), (0.3, (-4, 0, 0)), (2.0, (-4, 0, 0)))
quiet.rot("clapper", (0, (0, 0, 0)), (2.0, (0, 0, 0)))
chimes(quiet, 0, 0, 0)
chimes(quiet, 2.0, 0, 0)
eyes(quiet, (0, 1), (0.3, 2.4), (0.6, 1.6), (2.0, 1.6))
quiet.scl("finger", (0, (1, 1, 1)), (0.3, (1.5, 1.25, 1.5)), (2.0, (1.5, 1.25, 1.5)))
arms(quiet, path([(0, REST_R), (0.35, STOP_R), (2.0, STOP_R)]), path([(0, REST_L), (0.35, HUSH_L), (2.0, HUSH_L)]))
mallet(quiet, aimed([(0, REST_MALLET), (0.35, (0.5, -0.85, 0.2)), (2.0, (0.5, -0.85, 0.2))]))
quiet.cues.append({"at": 0.3, "name": "hush", "x": 0, "y": 4.6, "z": 0.8})

# ---------------------------------------------------------------- resonate: one beat of the standing wave
BEAT = 1.3
hum = R.anim("resonate", BEAT, loop="loop")
for t, drop, lean, twist in ((0, 0, 4, 0), (0.45, 2, -4, 20), (0.65, -3, 12, -10), (0.85, -2, 9, -8), (1.3, 0, 4, 0)):
    body(hum, t, drop=drop, lean=lean, twist=twist, head=(-10, -twist * 0.6, 0))
    skirts(hum, t, -2, 5, 3)
hum.bake("bell", "rotation", lambda t: (-6 + math.sin(t * 70) * 3 * max(0.0, 1 - abs(t - 0.8) * 2.5), 0,
                                        math.sin(t * 55) * 4 * max(0.0, 1 - abs(t - 0.8) * 2.5)), dt=0.05)
hum.scl("bell", (0, (1, 1, 1)), (0.65, (1, 1, 1)), (0.72, (1.12, 0.92, 1.12)), (0.9, (0.97, 1.04, 0.97)),
        (1.05, (1.04, 0.99, 1.04)), (1.3, (1, 1, 1)))
hum.bake("clapper", "rotation", lambda t: (math.sin(t * 38) * 22 * max(0.0, 1 - abs(t - 0.85) * 2.2), 0, 0), dt=0.05)
for t, r in ((0, 6), (0.65, -18), (0.95, 14), (1.3, 6)):
    chimes(hum, t, r, -r)
eyes(hum, (0, 1.4), (0.65, 2.8), (1.3, 1.4))
arms(hum, path([(0, ((34, 38, -12), LOW_HIT[1])), (0.45, ((36, 46, -4), LOW_HIT[1])), (0.65, LOW_HIT),
                (0.85, ((35, 35, -15), LOW_HIT[1])), (1.3, ((34, 38, -12), LOW_HIT[1]))]),
     lambda t: HOLD_L)
mallet(hum, aimed([(0, (-0.8, -0.2, 0.55)), (0.45, (-0.4, 0.1, 0.9)), (0.65, (-1.0, -0.12, 0.05)),
                   (0.85, (-0.92, -0.14, 0.35)), (1.3, (-0.8, -0.2, 0.55))]))
hum.cues.append({"at": 0.65, "name": "toll_low", "x": 0, "y": 2.0, "z": 1.3})

# ---------------------------------------------------------------- peal: seizes the yoke and shakes the sky
peal = R.anim("peal", 2.8)
for t, drop, lean, hx in ((0, 0, 0, 0), (0.6, 3, -10, -28), (2.1, 3, -10, -28), (2.4, -3, 12, 4), (2.8, 0, 0, 0)):
    body(peal, t, drop=drop, lean=lean, head=(hx, 0, 0))
    skirts(peal, t, -lean * 0.5, lean * 0.6, 8 if 0 < t < 2.8 else 0)
peal.bake("yoke", "rotation", lambda t: (0, 0, math.sin(t * 17) * 9 * smooth(seg(t, 0.55, 0.8))
                                        * (1 - smooth(seg(t, 2.0, 2.3)))), dt=0.05)
for side, s in (("r", 1), ("l", -1)):
    peal.bake("chime_" + side, "rotation",
              lambda t, s=s: (math.cos(t * 17) * 16 * s * smooth(seg(t, 0.55, 0.8)) * (1 - smooth(seg(t, 2.2, 2.7))), 0,
                              math.sin(t * 17) * 52 * smooth(seg(t, 0.55, 0.8)) * (1 - smooth(seg(t, 2.2, 2.7)))),
              dt=0.05)
peal.bake("bell", "rotation", lambda t: (math.sin(t * 17) * 7 * smooth(seg(t, 0.55, 0.8)) * (1 - smooth(seg(t, 2.0, 2.4))),
                                        0, math.cos(t * 17) * 8 * smooth(seg(t, 0.55, 0.8))
                                        * (1 - smooth(seg(t, 2.0, 2.4)))), dt=0.05)
peal.bake("clapper", "rotation", lambda t: (math.cos(t * 17) * 30 * smooth(seg(t, 0.55, 0.8))
                                           * (1 - smooth(seg(t, 2.0, 2.5))), 0, 0), dt=0.05)
eyes(peal, (0, 1), (0.6, 2.4), (2.1, 2.4), (2.8, 1))


def shake(base, t, sign):
    k = smooth(seg(t, 0.55, 0.8)) * (1 - smooth(seg(t, 2.0, 2.3)))
    return ((base[0][0], base[0][1] + math.sin(t * 17) * 4 * k * sign, base[0][2]), base[1])


arms(peal, lambda t: shake(path([(0, REST_R), (0.55, YOKE_R), (2.15, YOKE_R), (2.8, REST_R)])(t), t, 1),
     lambda t: shake(path([(0, REST_L), (0.55, YOKE_L), (2.15, YOKE_L), (2.8, REST_L)])(t), t, -1))
mallet(peal, aimed([(0, REST_MALLET), (0.55, (0.5, -0.6, 0.6)), (2.15, (0.5, -0.6, 0.6)), (2.8, REST_MALLET)]))
for t in (0.8, 1.2, 1.6, 2.0):
    peal.cues.append({"at": t, "name": "chime", "x": 0, "y": 4.5, "z": 0})

# ---------------------------------------------------------------- death: the bell splits and he goes down with it
death = R.anim("death", 2.0, loop="hold")
for t, drop, lean, roll, hx, hy in ((0, 0, 0, 0, 0, 0), (0.25, 2, -18, 0, -30, 0), (0.6, 0, -10, 6, -20, 14),
                                    (1.0, -12, 14, -6, 14, -10), (1.4, -28, 38, -8, 30, 0), (2.0, -33, 48, -10, 36, 6)):
    body(death, t, drop=drop, lean=lean, roll=roll, head=(hx, hy, roll))
death.pos("robe", (0, (0, 0, 0)), (0.6, (0, 0, 0)), (1.4, (0, -22, 0)), (2.0, (0, -26, 0)))
death.scl("robe", (0, (1, 1, 1)), (0.6, (1, 1, 1)), (1.4, (1.25, 0.62, 1.25)), (2.0, (1.32, 0.52, 1.32)))
for t, f, b, s in ((0, 0, 0, 0), (0.6, -4, 6, 4), (1.4, -20, 30, 18), (2.0, -30, 42, 26)):
    skirts(death, t, f, b, s)
death.pos("bell", (0, (0, 0, 0)), (0.5, (0, 3, 0)), (0.95, (0, -8, -6)), (1.3, (0, -13, -9)), (2.0, (0, -13, -9)))
for s, side in SIDES:
    death.scl("strap_" + side, (0, (1, 1, 1)), (0.85, (1, 1, 1)), (0.95, (0, 0, 0)))
death.rot("clapper", (0, (0, 0, 0)), (0.5, (-30, 0, 20)), (0.9, (20, 0, -20)))
death.pos("yoke", (0, (0, 0, 0)), (0.9, (0, 0, 0)), (1.5, (0, -12, 0)), (2.0, (0, -13, 0)))
death.rot("yoke", (0, (0, 0, 0)), (0.6, (0, 0, -9)), (1.1, (0, 0, 14)), (1.6, (0, 0, 27)), (2.0, (0, 0, 25)))
for t, r in ((0, 0), (0.3, 40), (0.7, -30), (1.2, 50), (1.6, 20), (2.0, 24)):
    chimes(death, t, r, -r * 0.6)
eyes(death, (0, 1), (0.25, 3.0), (0.5, 0.3), (0.7, 2.0), (1.0, 0.2), (1.2, 1.0), (1.5, 0), (2.0, 0))
arms(death, path([(0, REST_R), (0.25, ((34, 70, -6), (0.5, -1, 0.4))), (0.6, ((36, 54, -10), (0.6, -0.6, 0.5))),
                  (1.4, ((30, 10, -20), (1, 0.4, 0.2))), (2.0, ((32, 4, -24), (1, 0.5, 0.2)))]),
     path([(0, REST_L), (0.25, ((-34, 70, -6), (-0.5, -1, 0.4))), (0.6, ((-36, 54, -10), (-0.6, -0.6, 0.5))),
           (1.4, ((-30, 10, -20), (-1, 0.4, 0.2))), (2.0, ((-32, 4, -24), (-1, 0.5, 0.2)))]))


def fall(a, bone, t0, t1, end, lie, hop=0.0):
    """From t0 the bone comes loose and drops to `end`, settling at the world angles `lie`."""
    pivot = R.bones[bone].pivot
    start = R.point(bone, a, t0, pivot)
    from_angles = euler_from_matrix(R.transform(bone, a, t0)[0])
    held = a.channels.get((bone, "rotation"))
    before = [k for k in (held or []) if k[0] < t0]
    places, turns = [], []
    for t in times(a, 0.05):
        if t < t0:
            continue
        k = smooth(seg(t, t0, t1))
        fallen = seg(t, t0, t1) ** 2
        world = (lerp(start[0], end[0], k), lerp(start[1], end[1], fallen)
                 + hop * math.sin(math.pi * seg(t, t1, t1 + 0.25)), lerp(start[2], end[2], k))
        angles = tuple(lerp(from_angles[i], lie[i], k) for i in range(3))
        places.append((round(t, 4), R.offset_for(bone, a, t, world), "linear"))
        turns.append((round(t, 4), R.keys_for_world_matrix(bone, a, t, euler_zyx(*angles),
                                                            turns[-1][1] if turns else None), "linear"))
    a.channels[(bone, "position")] = [(0.0, (0.0, 0.0, 0.0), "linear"),
                                      (round(t0 - 0.05, 4), (0.0, 0.0, 0.0), "linear")] + places
    a.channels[(bone, "rotation")] = (before or [(0.0, (0.0, 0.0, 0.0), "linear")]) + turns


for s, side in SIDES:
    fall(death, "bell_" + side, 0.9, 1.35, (19.0 * s, 17.0, -32.0), (0.0, 0.0, 68.0 * s), hop=5)
fall(death, "clapper", 0.95, 1.3, (0.0, 4.0, -40.0), (-90.0, 30.0, 0.0), hop=3)
fall(death, "mask", 0.7, 1.45, (20.0, 9.0, -46.0), (-90.0, 0.0, 25.0), hop=6)


def mallet_fall(t):
    held = grip(death, "r", t)
    k = smooth(seg(t, 0.4, 1.1))
    p = vlerp(held, (38.0, 6.0, -16.0), k)
    return (p[0], p[1] + math.sin(math.pi * seg(t, 0.4, 1.1)) * 14, p[2])


mallet(death, aimed([(0, REST_MALLET), (0.25, (0.6, 0.6, -0.4)), (0.6, (0.9, 0.2, 0.3)), (1.1, (0.3, 0.0, -1.0)),
                     (2.0, (0.3, 0.0, -1.0))]), at=mallet_fall)
death.cues.append({"at": 0.25, "name": "bell", "x": 0, "y": 4.0, "z": 0})
death.cues.append({"at": 1.25, "name": "clang", "x": 0, "y": 1.0, "z": 1.5})


def previews(only=None):
    mid, half = (0, 50, 0), 64
    if not only:
        me_preview.turnaround("cc_bell_warden", (0, 50, 0), 62, anim="idle", t=0.0)
    shots = {
        "idle": ([0, 0.8, 1.6, 2.4], mid, half, None, 30, 12),
        "glide": ([0, 0.4, 1.2], mid, half, None, 74, 10),
        "spawn": ([0.3, 1.0, 1.55, 1.9, 2.4], mid, 72, None, 28, 14),
        "toll_low": ([0.45, 0.8, 1.0, 1.2, 1.7], mid, 68, None, 22, 16),
        "toll_high": ([0.45, 0.82, 1.0, 1.2, 1.7], (0, 56, 0), 74, None, 34, 14),
        "silence": ([0.2, 0.5, 1.5], mid, half, None, 18, 8),
        "resonate": ([0, 0.45, 0.65, 0.9], mid, 68, None, 22, 16),
        "peal": ([0.6, 0.9, 1.1, 1.3], mid, 68, None, 20, 10),
        "death": ([0.25, 0.6, 1.0, 1.4, 2.0], (0, 36, 0), 74, None, 30, 20),
    }
    for name, (ts, centre, h, tv, yaw, pitch) in shots.items():
        if only and name not in only:
            continue
        me_preview.animation("cc_bell_warden", name, ts, centre, h, yaw=yaw, pitch=pitch, top=tv)


if __name__ == "__main__":
    R.export(visible_box=(12, 8, 3))
    args = sys.argv[1:]
    if "--no-preview" not in args:
        previews([x for x in args if not x.startswith("-")] or None)
