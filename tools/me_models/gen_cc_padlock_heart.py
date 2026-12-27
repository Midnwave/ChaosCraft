#!/usr/bin/env python3
"""Padlock Heart: a huge iron bound heart, chained shut behind a brass padlock. Unlock it and it
splits down the middle to show its core (cc_padlock_heart).

Front is -Z, the model's right hand side is +X. About 4.5 blocks tall. The timings here are the
ones PadlockHeart.java uses.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_rig import Rig, hitbox_and_shadow, lerp, seg, smooth  # noqa: E402
from me_boss_kit import keyed, octa, times  # noqa: E402
import me_preview  # noqa: E402

R = Rig("cc_padlock_heart")
R.share_textures = True
TAU = 2 * math.pi

R.bone("root", (0, 0, 0))
R.bone("float", (0, 38, 0), "root")
R.bone("heart", (0, 38, 0), "float")

SIDES = ((1, "r"), (-1, "l"))


def sbox(bone, s, x0, x1, y0, y1, z0, z1, mat, **kw):
    if "rot" in kw and kw["rot"][0] in ("y", "z"):
        kw["rot"] = (kw["rot"][0], kw["rot"][1] * s)
    if "origin" in kw:
        o = kw["origin"]
        kw["origin"] = (o[0] * s, o[1], o[2])
    R.box(bone, (x0 * s, y0, z0), (x1 * s, y1, z1), mat, **kw)


# ---------------------------------------------------------------- the two halves of the heart
for s, side in SIDES:
    half = "half_" + side
    R.bone(half, (11 * s, 38, 0), "heart")
    gap = 0.25                                                          # a seam down the middle
    lobe = (11.4 * s, 49, 0)
    octa(R, half, lobe, 11.4, 8.8, "flesh", axis="z")
    octa(R, half, (lobe[0], lobe[1], 0.3), 9.2, 11.0, "flesh", axis="z")
    octa(R, half, (lobe[0], lobe[1] + 0.6, -0.2), 6.0, 12.6, "flesh", axis="z")
    octa(R, half, (lobe[0], lobe[1] - 2.4, 0), 12.4, 7.0, "flesh", axis="x")          # round front to back
    octa(R, half, (lobe[0], lobe[1] - 16, 0), 10.4, 4.6, "flesh_dark", axis="x")
    for x1, y0, y1, depth in ((22.4, 37, 48, 11.0), (20, 31, 37, 10.4), (16.4, 25, 31, 9.4), (12.4, 20, 25, 8.2),
                              (8.6, 15.4, 20, 6.8), (5, 11.6, 15.4, 5.2), (2.4, 8.6, 11.6, 3.4)):
        sbox(half, s, gap, x1, y0, y1, -depth, depth, "flesh")
    sbox(half, s, gap, 12, 44, 55, -10.6, 10.6, "flesh")
    sbox(half, s, gap, gap + 0.5, 15, 55, -9, 9, "flesh_dark")             # the cut face shown when open
    for y, z in ((22, -4), (30, 3), (40, -2), (47, 5)):
        sbox(half, s, gap, gap + 1.0, y - 1.4, y + 1.4, z - 2, z + 2, "blood")

    # slanted flanks that smooth the staircase down to the point
    edge = "edge_" + side
    R.bone(edge, (12.6 * s, 26, 0), half, rotation=(0, 0, -33 * s))
    R.cbox(edge, (12.6 * s, 26, 0), (6.4, 31, 14), "flesh")
    R.cbox(edge, (12.0 * s, 26, 0), (4.0, 27, 18), "flesh_dark")

    # iron cage: two bands round each half, a rib down the front, rivets
    for y, x1, depth in ((45.4, 23.4, 12.4), (27.4, 18.0, 10.2)):
        sbox(half, s, gap, x1, y - 1.7, y + 1.7, -depth - 1.0, -depth + 0.4, "iron_band")
        sbox(half, s, gap, x1, y - 1.7, y + 1.7, depth - 0.4, depth + 1.0, "iron_band")
        sbox(half, s, x1 - 0.8, x1 + 0.8, y - 1.7, y + 1.7, -depth - 1.0, depth + 1.0, "iron_band")
        for x in (3.4, 9.4, 15.4):
            sbox(half, s, x, x + 2, y - 1, y + 1, -depth - 1.9, -depth - 0.9, "iron_rivet")
    sbox(half, s, 17.2, 19.2, 29, 44, -12.6, -11.4, "iron_dark")
    sbox(half, s, 17.2, 19.2, 29, 44, 11.4, 12.6, "iron_dark")

    # glowing veins over the muscle
    for x0, x1, y0, y1, z in ((5, 6.4, 49, 58.4, -14.6), (6.4, 12, 56.4, 57.8, -14.6), (10.6, 12, 57.8, 61, -10),
                              (8, 9.4, 33, 44, -11.6), (9.4, 14, 33, 34.4, -11.6), (3, 4.4, 17, 25, -9),
                              (4.4, 9, 23.6, 25, -10), (13, 14.4, 49, 56, -13), (7, 8.4, 38, 48, 12.8),
                              (8.4, 15, 38, 39.4, 11.8)):
        sbox(half, s, x0, x1, y0, y1, min(z, z + 0.7), max(z, z + 0.7), "blood")

# ---------------------------------------------------------------- the core inside
R.bone("core", (0, 37, 0), "heart")
R.cbox("core", (0, 37, 0), (9, 9, 9), "core", rot=("y", 45))
R.cbox("core", (0, 37, 0), (12, 6, 6), "core")
R.cbox("core", (0, 37, 0), (6, 12, 6), "core")
R.cbox("core", (0, 37, 0), (6, 6, 12), "core")
R.bone("shards", (0, 37, 0), "core")
for a in range(0, 360, 72):
    r = math.radians(a)
    R.cbox("shards", (9 * math.sin(r), 37 + 4 * math.sin(r * 2), 9 * math.cos(r)), (2.4, 4.4, 2.4), "goldglow",
           rot=("y", 45))
R.bone("spine", (0, 24, 5), "heart")
R.box("spine", (-4, 22, 4), (4, 52, 7), "flesh_dark")                     # back of the hollow
R.box("spine", (-3, 30, 6.6), (3, 44, 7.6), "artery")

# ---------------------------------------------------------------- arteries on top
R.bone("aorta", (1, 56, 2), "heart", rotation=(0, 0, -8))
octa(R, "aorta", (1, 63, 2), 5.4, 7.4, "artery")
octa(R, "aorta", (1, 61, 2), 6.0, 1.3, "iron_band")
R.bone("aorta_bend", (1, 70, 2), "aorta", rotation=(0, 0, 52))
octa(R, "aorta_bend", (1, 74.4, 2), 4.8, 5.4, "artery")
octa(R, "aorta_bend", (1, 79.4, 2), 5.6, 1.2, "brass")
octa(R, "aorta_bend", (1, 80.4, 2), 3.4, 0.6, "core")
R.bone("vessel_l", (-12, 57, -1), "heart", rotation=(0, 0, 24))
octa(R, "vessel_l", (-12, 62, -1), 3.6, 5.6, "artery")
octa(R, "vessel_l", (-12, 67, -1), 4.4, 1.0, "iron_band")
octa(R, "vessel_l", (-12, 68, -1), 2.6, 0.5, "core")
R.bone("vessel_r", (13, 56, 4), "heart", rotation=(-10, 0, -34))
octa(R, "vessel_r", (13, 61, 4), 3.2, 5.6, "artery")
octa(R, "vessel_r", (13, 66, 4), 4.0, 1.0, "brass")
octa(R, "vessel_r", (13, 67, 4), 2.2, 0.5, "core")
R.bone("vessel_b", (-6, 54, 8), "heart", rotation=(-30, 0, 10))
octa(R, "vessel_b", (-6, 60, 8), 2.6, 6.4, "artery")
octa(R, "vessel_b", (-6, 65.6, 8), 3.2, 0.8, "iron_band")


# ---------------------------------------------------------------- chains wrapped across it
def slant_link(bone, centre, angle, mat, length=7.4, width=5.0, thick=1.5, flat=True):
    """An oval link lying along a diagonal; angle is the cube rotation about Z (+-45)."""
    cx, cy, cz = centre
    w, h, t = width / 2.0, length / 2.0, thick / 2.0
    kw = {"rot": ("z", angle), "origin": centre}
    if flat:
        R.box(bone, (cx - w, cy - h + thick, cz - t), (cx - w + thick, cy + h - thick, cz + t), mat, **kw)
        R.box(bone, (cx + w - thick, cy - h + thick, cz - t), (cx + w, cy + h - thick, cz + t), mat, **kw)
        R.box(bone, (cx - w + 0.7, cy + h - thick, cz - t), (cx + w - 0.7, cy + h, cz + t), mat, **kw)
        R.box(bone, (cx - w + 0.7, cy - h, cz - t), (cx + w - 0.7, cy - h + thick, cz + t), mat, **kw)
    else:
        R.box(bone, (cx - t, cy - h + 0.6, cz - w * 0.8), (cx + t, cy + h - 0.6, cz + w * 0.5), mat, **kw)


for name, sign in (("wrap_a", 1), ("wrap_b", -1)):
    R.bone(name, (0, 33, -14), "heart")
    step = 3.9
    k = 0
    d = -26.0
    while d <= 33.0:
        x, y = sign * d * 0.7071, 33 + d * 0.7071
        if abs(d) > 7.5:                                                # the padlock covers the crossing
            depth = -16.2 if y > 26 else -13.6
            slant_link(name, (x, y, depth + (0.02 * sign)), -45 * sign, "iron" if k % 2 else "iron_dark",
                       flat=k % 2 == 0)
        d += step
        k += 1
    # the ends run round to the back
    for x, y in ((sign * 23.4, 56.4), (-sign * 18.4, 14.6)):
        R.box(name, (x - 1.6, y - 1.6, -15.6), (x + 1.6, y + 1.6, -8), "iron_dark")

# ---------------------------------------------------------------- the padlock
R.bone("lock", (0, 31, -18), "heart")
R.box("lock", (-10.4, 22, -21), (10.4, 37.4, -15.4), "gold")
R.box("lock", (-11.2, 23.4, -20.4), (11.2, 36, -16), "gold")
R.box("lock", (-11.6, 36, -21.6), (11.6, 38.6, -14.8), "brass")
R.box("lock", (-11.6, 21, -21.6), (11.6, 23.4, -14.8), "brass")
for x in (-9.6, 7.6):
    for y in (24.6, 32.6):
        R.box("lock", (x, y, -22), (x + 2, y + 2, -21), "iron_rivet")
R.bone("keyhole", (0, 29.6, -22), "lock")
octa(R, "lock", (0, 30.6, -21.4), 4.8, 0.8, "brass", axis="z")
octa(R, "keyhole", (0, 31.4, -22.4), 2.6, 0.4, "black", axis="z")
R.box("keyhole", (-1.2, 25.4, -22.8), (1.2, 31, -22), "black")
octa(R, "keyhole", (0, 31.4, -22.9), 1.5, 0.2, "goldglow", axis="z")
R.box("keyhole", (-0.5, 26.6, -23.1), (0.5, 30.4, -22.8), "goldglow")
R.bone("shackle", (-6.8, 38, -18), "lock")
R.box("shackle", (-8.4, 37, -19.6), (-5.2, 45.4, -16.4), "iron")
R.box("shackle", (5.2, 37, -19.6), (8.4, 45.4, -16.4), "iron")
R.box("shackle", (-5.4, 46.6, -19.6), (5.4, 49.8, -16.4), "iron")
R.cbox("shackle", (-5.8, 46.6, -18), (4.6, 4.6, 3.1), "iron", rot=("z", 45))
R.cbox("shackle", (5.8, 46.6, -18), (4.6, 4.6, 3.1), "iron", rot=("z", 45))

hitbox_and_shadow(R, 36, 62, 38, 40)


# ---------------------------------------------------------------- posing helpers
def beat(a, t, amount, stretch=0.6):
    a.key("heart", "scale", t, (1 + amount, 1 + amount * stretch, 1 + amount))


def lubdub(a, at, size=1.0):
    for t, k in ((0.0, 0), (0.09, 0.09), (0.2, 0.0), (0.3, 0.06), (0.46, 0.0)):
        beat(a, at + t, k * size)


def halves(a, t, apart, turn, tilt=0.0):
    a.key("half_r", "position", t, (-apart, 0, 0))                     # position X is applied negated
    a.key("half_l", "position", t, (apart, 0, 0))
    a.key("half_r", "rotation", t, (0, turn, -tilt))
    a.key("half_l", "rotation", t, (0, -turn, tilt))


def coreglow(a, t, size):
    a.key("core", "scale", t, (size, size, size))


def orbit(a, turns, dt=0.05):
    a.bake("shards", "rotation", lambda t: (0, 360.0 * turns * t / a.length, 0), dt=dt, tol=3.0)


LOCK_OPEN = ((0, 0, 0), (0, 0, 0))
CLOSED_CORE = 0.55


def shut(a):
    """Holds the heart closed for the whole animation."""
    halves(a, 0, 0, 0)
    a.key("core", "scale", 0, (CLOSED_CORE,) * 3)


# ---------------------------------------------------------------- idle
idle = R.anim("idle", 1.6, loop="loop", override=False)
lubdub(idle, 0.0)
beat(idle, 1.6, 0)
idle.pos("float", (0, (0, 0, 0)), (0.4, (0, 1.6, 0)), (0.8, (0, 2.2, 0)), (1.2, (0, 0.8, 0)), (1.6, (0, 0, 0)))
idle.rot("float", (0, (0, -3, 0)), (0.8, (0, 3, 0)), (1.6, (0, -3, 0)))
shut(idle)
orbit(idle, 0.5, dt=0.1)
idle.rot("lock", (0, (0, 0, 0)), (0.4, (0, 0, 2.4)), (1.2, (0, 0, -2.4)), (1.6, (0, 0, 0)))
idle.rot("aorta_bend", (0, (0, 0, 0)), (0.15, (0, 0, 7)), (0.5, (0, 0, 0)), (1.6, (0, 0, 0)))

# ---------------------------------------------------------------- spawn: falls in, gets chained, gets locked
spawn = R.anim("spawn", 2.4)
spawn.pos("float", (0, (0, 56, 0)), (0.55, (0, -5, 0)), (0.75, (0, 3, 0)), (0.95, (0, 0, 0)), (2.4, (0, 0, 0)))
spawn.scl("heart", (0, (0.3, 0.3, 0.3)), (0.4, (1.0, 1.1, 1.0)), (0.55, (1.2, 0.82, 1.2)), (0.75, (0.92, 1.1, 0.92)),
          (0.95, (1, 1, 1)), (1.9, (1, 1, 1)), (2.0, (1.14, 1.08, 1.14)), (2.15, (1, 1, 1)), (2.4, (1, 1, 1)))
shut(spawn)
orbit(spawn, 1.0)
for bone, sign in (("wrap_a", 1), ("wrap_b", -1)):
    start = 0.8 if sign == 1 else 1.05
    spawn.scl(bone, (0, (0, 0, 0)), (start, (0, 0, 0)), (start + 0.05, (1.5, 1.5, 1.3)), (start + 0.35, (1, 1, 1)),
              (2.4, (1, 1, 1)))
    spawn.pos(bone, (0, (-30 * sign, 20, 0)), (start, (-30 * sign, 20, 0)), (start + 0.35, (0, 0, 0)), (2.4, (0, 0, 0)))
spawn.scl("lock", (0, (0, 0, 0)), (1.35, (0, 0, 0)), (1.4, (1.7, 1.7, 1.7)), (1.65, (1, 1, 1)), (2.4, (1, 1, 1)))
spawn.pos("lock", (0, (0, 10, -40)), (1.4, (0, 10, -40)), (1.65, (0, 4, 0)), (1.8, (0, 4, 0)), (1.9, (0, 0, 0)),
          (2.4, (0, 0, 0)))
spawn.pos("shackle", (0, (0, 8, 0)), (1.85, (0, 8, 0)), (1.95, (0, 0, 0)), (2.4, (0, 0, 0)))
spawn.rot("shackle", (0, (0, 70, 0)), (1.7, (0, 70, 0)), (1.85, (0, 0, 0)), (2.4, (0, 0, 0)))
spawn.cues.append({"at": 0.55, "name": "thud", "x": 0, "y": 0, "z": 0})
spawn.cues.append({"at": 1.95, "name": "clang", "x": 0, "y": 2.3, "z": 1.2})

# ---------------------------------------------------------------- beat: one great pulse
pulse = R.anim("beat", 1.2)
for t, sx, sy in ((0, 1, 1), (0.3, 0.86, 0.92), (0.45, 1.24, 1.14), (0.6, 1.02, 1.02), (0.75, 1.1, 1.06), (1.2, 1, 1)):
    pulse.key("heart", "scale", t, (sx, sy, sx))
shut(pulse)
orbit(pulse, 0.5)
pulse.scl("core", (0, (CLOSED_CORE,) * 3), (0.45, (1.0,) * 3), (0.8, (CLOSED_CORE,) * 3), (1.2, (CLOSED_CORE,) * 3))
pulse.rot("aorta_bend", (0, (0, 0, 0)), (0.3, (0, 0, -8)), (0.45, (0, 0, 22)), (0.75, (0, 0, -6)), (1.2, (0, 0, 0)))
pulse.cues.append({"at": 0.45, "name": "beat", "x": 0, "y": 2.0, "z": 0})

# ---------------------------------------------------------------- throw: heaves and spits a clot
throw = R.anim("throw", 2.0)
throw.rot("float", (0, (0, 0, 0)), (0.5, (-18, 0, 0)), (0.8, (-24, 0, 0)), (1.0, (30, 0, 0)), (1.35, (-6, 0, 0)),
          (2.0, (0, 0, 0)))
throw.pos("float", (0, (0, 0, 0)), (0.8, (0, 3, 8)), (1.0, (0, -3, -9)), (1.4, (0, 1, 1)), (2.0, (0, 0, 0)))
throw.scl("heart", (0, (1, 1, 1)), (0.5, (1.12, 1.1, 1.12)), (0.85, (1.22, 1.16, 1.22)), (1.0, (0.84, 0.88, 0.9)),
          (1.3, (1.06, 1.04, 1.06)), (2.0, (1, 1, 1)))
throw.scl("aorta", (0, (1, 1, 1)), (0.8, (1.45, 1.1, 1.45)), (1.0, (0.8, 1.35, 0.8)), (1.4, (1, 1, 1)))
throw.rot("aorta", (0, (0, 0, 0)), (0.8, (-20, 0, 0)), (1.0, (44, 0, 0)), (1.5, (0, 0, 0)), (2.0, (0, 0, 0)))
shut(throw)
orbit(throw, 0.75)
throw.cues.append({"at": 0.95, "name": "spit", "x": 0, "y": 4.6, "z": 0.6})

# ---------------------------------------------------------------- click: the lock turns like a safe dial
click = R.anim("click", 1.6)
for t, z, s in ((0, 0, 1), (0.3, 30, 1), (0.4, 92, 1.12), (0.55, 90, 1), (0.7, 70, 1), (0.8, -4, 1.12),
                (0.95, 0, 1), (1.1, 24, 1), (1.2, -92, 1.12), (1.35, -90, 1), (1.6, 0, 1)):
    click.key("lock", "rotation", t, (0, 0, z))
    click.key("lock", "scale", t, (s, s, s))
for t in (0.4, 0.8, 1.2):
    beat(click, t - 0.08, 0)
    beat(click, t, 0.1)
    beat(click, t + 0.14, 0)
    click.cues.append({"at": t, "name": "click", "x": 0, "y": 2.0, "z": 1.3})
beat(click, 0, 0)
beat(click, 1.6, 0)
shut(click)
orbit(click, 0.5)

# ---------------------------------------------------------------- shock: wrong key
shock = R.anim("shock", 1.4)
shock.bake("float", "rotation", lambda t: (math.sin(t * 61) * 5 * (1 - t / 1.4), math.sin(t * 47) * 9 * (1 - t / 1.4),
                                          math.sin(t * 53) * 8 * (1 - t / 1.4)), dt=0.05)
shock.bake("lock", "rotation", lambda t: (math.sin(t * 40) * 24 * (1 - t / 1.4), 0, math.sin(t * 33) * 20
                                         * (1 - t / 1.4)), dt=0.05)
shock.scl("heart", (0, (1, 1, 1)), (0.12, (1.3, 1.18, 1.3)), (0.35, (0.94, 0.96, 0.94)), (0.6, (1.12, 1.08, 1.12)),
          (1.4, (1, 1, 1)))
shut(shock)
shock.scl("core", (0, (CLOSED_CORE,) * 3), (0.12, (1.2,) * 3), (0.7, (CLOSED_CORE,) * 3))
orbit(shock, 1.5)
shock.cues.append({"at": 0.05, "name": "zap", "x": 0, "y": 2.0, "z": 0})


# ---------------------------------------------------------------- open / opened / close
def unlocked(a, shackle_t, drop_t, chains_t, split_t, end):
    """Keys for coming apart between the given times."""
    a.pos("shackle", (0, (0, 0, 0)), (shackle_t - 0.1, (0, -1.4, 0)), (shackle_t, (0, 9, 0)), (end, (0, 8, 0)))
    a.rot("shackle", (0, (0, 0, 0)), (shackle_t, (0, 0, 0)), (shackle_t + 0.18, (0, 84, 0)), (end, (0, 80, 0)))


opening = R.anim("open", 1.2, loop="hold")
unlocked(opening, 0.22, 0.4, 0.45, 0.6, 1.2)
opening.pos("lock", (0, (0, 0, 0)), (0.22, (0, 2, -3)), (0.42, (0, -4, -10)), (0.78, (0, -33, -14)),
            (0.9, (0, -29, -15)), (1.2, (0, -33, -16)))
opening.rot("lock", (0, (0, 0, 0)), (0.42, (10, 0, -14)), (0.78, (-64, 0, -30)), (1.2, (-84, 0, -38)))
for bone, sign in (("wrap_a", 1), ("wrap_b", -1)):
    opening.pos(bone, (0, (0, 0, 0)), (0.4, (0, 0, -1)), (0.55, (-10 * sign, 3, -9)), (0.95, (-30 * sign, -34, -10)),
                (1.2, (-34 * sign, -44, -10)))
    opening.rot(bone, (0, (0, 0, 0)), (0.4, (0, 0, 0)), (1.2, (-40, 0, 46 * sign)))
    opening.scl(bone, (0, (1, 1, 1)), (0.8, (1, 1, 1)), (1.2, (0.05, 0.05, 0.05)))
for t, apart, turn, tilt in ((0, 0, 0, 0), (0.45, -0.6, 0, 0), (0.6, 0, 0, 0), (0.85, 14, 36, 12), (1.0, 11, 28, 8),
                             (1.2, 12.6, 32, 10)):
    halves(opening, t, apart, turn, tilt)
opening.scl("core", (0, (CLOSED_CORE,) * 3), (0.55, (0.7,) * 3), (0.9, (1.55,) * 3), (1.2, (1.25,) * 3))
opening.scl("heart", (0, (1, 1, 1)), (0.45, (0.9, 0.94, 0.9)), (0.75, (1.1, 1.06, 1.1)), (1.2, (1, 1, 1)))
orbit(opening, 1.0)
opening.cues.append({"at": 0.22, "name": "clang", "x": 0, "y": 2.6, "z": 1.2})
opening.cues.append({"at": 0.75, "name": "roar", "x": 0, "y": 2.4, "z": 0})

gaping = R.anim("opened", 1.2, loop="loop")
for t, k in ((0, 0), (0.15, 1), (0.35, 0), (0.55, 0.6), (0.8, 0), (1.2, 0)):
    halves(gaping, t, 12.6 + 1.4 * k, 32 + 3 * k, 10 + 2 * k)
    coreglow(gaping, t, 1.25 + 0.45 * k)
    beat(gaping, t, 0.05 * k)
gaping.pos("lock", (0, (0, -33, -16)), (1.2, (0, -33, -16)))
gaping.rot("lock", (0, (-84, 0, -38)), (1.2, (-84, 0, -38)))
gaping.pos("shackle", (0, (0, 8, 0)))
gaping.rot("shackle", (0, (0, 80, 0)))
for bone in ("wrap_a", "wrap_b"):
    gaping.scl(bone, (0, (0.0, 0.0, 0.0)))
gaping.pos("float", (0, (0, 0, 0)), (0.3, (0, 1.4, 0)), (0.6, (0, -0.6, 0)), (0.9, (0, 1.0, 0)), (1.2, (0, 0, 0)))
orbit(gaping, 1.0)

closing = R.anim("close", 1.6)
for t, apart, turn, tilt in ((0, 12.6, 32, 10), (0.35, 15, 40, 12), (0.75, -1.2, -4, 0), (0.95, 0.6, 2, 0),
                             (1.1, 0, 0, 0), (1.6, 0, 0, 0)):
    halves(closing, t, apart, turn, tilt)
closing.scl("core", (0, (1.25,) * 3), (0.75, (0.4,) * 3), (1.2, (CLOSED_CORE,) * 3), (1.6, (CLOSED_CORE,) * 3))
for bone, sign in (("wrap_a", 1), ("wrap_b", -1)):
    closing.scl(bone, (0, (0, 0, 0)), (0.7, (0, 0, 0)), (0.75, (1.4, 1.4, 1.3)), (1.1, (1, 1, 1)), (1.6, (1, 1, 1)))
    closing.pos(bone, (0, (-32 * sign, -30, -10)), (0.7, (-32 * sign, -30, -10)), (1.1, (0, 0, 0)), (1.6, (0, 0, 0)))
    closing.rot(bone, (0, (-36, 0, 40 * sign)), (0.7, (-36, 0, 40 * sign)), (1.1, (0, 0, 0)), (1.6, (0, 0, 0)))
closing.pos("lock", (0, (0, -33, -16)), (0.6, (0, -33, -16)), (1.0, (0, 2, -12)), (1.2, (0, 0, -1)), (1.3, (0, 0, 0)),
            (1.6, (0, 0, 0)))
closing.rot("lock", (0, (-84, 0, -38)), (0.6, (-84, 0, -38)), (1.0, (0, 0, 12)), (1.3, (0, 0, -4)), (1.6, (0, 0, 0)))
closing.pos("shackle", (0, (0, 8, 0)), (1.3, (0, 8, 0)), (1.4, (0, -1, 0)), (1.6, (0, 0, 0)))
closing.rot("shackle", (0, (0, 80, 0)), (1.15, (0, 80, 0)), (1.3, (0, 0, 0)), (1.6, (0, 0, 0)))
closing.scl("heart", (0, (1, 1, 1)), (0.75, (0.88, 0.94, 0.88)), (0.9, (1.14, 1.08, 1.14)), (1.1, (1, 1, 1)),
            (1.35, (1, 1, 1)), (1.45, (1.08, 1.05, 1.08)), (1.6, (1, 1, 1)))
orbit(closing, 0.5)
closing.cues.append({"at": 0.75, "name": "thud", "x": 0, "y": 2.4, "z": 0})
closing.cues.append({"at": 1.35, "name": "clang", "x": 0, "y": 2.3, "z": 1.2})

# ---------------------------------------------------------------- death: bursts and falls in pieces
death = R.anim("death", 2.0, loop="hold")
for t, apart, turn, tilt in ((0, 6, 14, 4), (0.3, -1, -4, 0), (0.55, 15, 30, 14), (0.75, 4, 10, 6), (1.0, 20, 46, 30),
                             (1.45, 28, 56, 76), (2.0, 30, 58, 84)):
    halves(death, t, apart, turn, tilt)
for s, side in SIDES:
    death.pos("half_" + side, (0, (-6 * s, 0, 0)), (0.3, (1 * s, 0, 0)), (0.55, (-15 * s, 2, 0)), (0.75, (-4 * s, 0, 0)),
              (1.0, (-20 * s, 3, 0)), (1.45, (-28 * s, -26, 0)), (1.6, (-30 * s, -23, 0)), (2.0, (-30 * s, -27, 0)))
death.scl("core", (0, (1.2,) * 3), (0.3, (0.6,) * 3), (0.55, (2.0,) * 3), (0.75, (0.8,) * 3), (1.0, (2.8,) * 3),
          (1.3, (1.0,) * 3), (1.7, (0.2,) * 3), (2.0, (0, 0, 0)))
death.pos("core", (0, (0, 0, 0)), (1.0, (0, 4, 0)), (1.7, (0, -26, 0)), (2.0, (0, -30, 0)))
death.bake("float", "rotation", lambda t: (math.sin(t * 43) * 6 * (1 - seg(t, 0.9, 1.3)),
                                          math.sin(t * 37) * 10 * (1 - seg(t, 0.9, 1.3)), 0), dt=0.05)
death.pos("float", (0, (0, 0, 0)), (0.9, (0, 5, 0)), (1.5, (0, -8, 0)), (2.0, (0, -10, 0)))
death.pos("lock", (0, (0, 0, 0)), (0.5, (0, 0, -4)), (0.9, (2, 6, -18)), (1.4, (8, -36, -30)), (2.0, (8, -38, -31)))
death.rot("lock", (0, (0, 0, 0)), (0.9, (30, 20, 60)), (1.4, (-86, 30, 110)), (2.0, (-86, 30, 112)))
death.pos("shackle", (0, (0, 0, 0)), (0.5, (0, 9, 0)), (1.0, (-16, 20, -8)), (1.6, (-30, -20, -16)), (2.0, (-30, -22, -16)))
death.rot("shackle", (0, (0, 0, 0)), (0.5, (0, 90, 0)), (1.6, (160, 90, 70)), (2.0, (160, 90, 70)))
for bone, sign in (("wrap_a", 1), ("wrap_b", -1)):
    death.pos(bone, (0, (0, 0, 0)), (0.45, (0, 0, -2)), (0.8, (-22 * sign, 8, -16)), (1.5, (-44 * sign, -40, -20)),
              (2.0, (-46 * sign, -44, -20)))
    death.rot(bone, (0, (0, 0, 0)), (0.45, (0, 0, 0)), (1.5, (-70, 0, 60 * sign)), (2.0, (-74, 0, 62 * sign)))
    death.scl(bone, (0, (1, 1, 1)), (1.4, (1, 1, 1)), (2.0, (0.2, 0.2, 0.2)))
death.rot("aorta", (0, (0, 0, 0)), (1.0, (10, 0, 0)), (1.6, (82, 0, 30)), (2.0, (84, 0, 32)))
death.pos("spine", (0, (0, 0, 0)), (1.0, (0, 0, 0)), (1.5, (0, -22, 0)), (2.0, (0, -23, 0)))
death.rot("spine", (0, (0, 0, 0)), (1.0, (0, 0, 0)), (1.5, (-88, 0, 0)), (2.0, (-88, 0, 0)))
for bone, drop in (("aorta", 50), ("vessel_l", 52), ("vessel_r", 50), ("vessel_b", 48)):
    death.pos(bone, (0, (0, 0, 0)), (1.0, (0, 3, 0)), (1.5, (0, -drop, 0)), (1.7, (0, 4 - drop, 0)),
              (2.0, (0, -drop, 0)))
death.rot("vessel_l", (0, (0, 0, 0)), (1.0, (0, 0, -10)), (1.6, (20, 0, 60)), (2.0, (20, 0, 66)))
death.rot("vessel_r", (0, (0, 0, 0)), (1.0, (0, 0, 12)), (1.6, (20, 0, -56)), (2.0, (20, 0, -62)))
death.scl("heart", (0, (1, 1, 1)), (0.55, (1.14, 1.1, 1.14)), (0.75, (0.95, 0.95, 0.95)), (1.0, (1.2, 1.14, 1.2)),
          (1.5, (1.0, 0.8, 1.0)), (2.0, (0.9, 0.55, 0.9)))
orbit(death, 3.0)
death.cues.append({"at": 0.55, "name": "roar", "x": 0, "y": 2.4, "z": 0})
death.cues.append({"at": 1.0, "name": "burst", "x": 0, "y": 2.4, "z": 0})
death.cues.append({"at": 1.45, "name": "thud", "x": 0, "y": 0, "z": 0})


def previews(only=None):
    mid, half = (0, 38, 0), 54
    if not only:
        me_preview.turnaround("cc_padlock_heart", (0, 40, 0), 52, anim="idle", t=0.0)
    shots = {
        "idle": ([0, 0.09, 0.3, 0.8], mid, half, None, 30, 12),
        "spawn": ([0.3, 0.55, 1.0, 1.5, 1.9, 2.4], mid, 62, None, 26, 14),
        "beat": ([0.3, 0.45, 0.6, 0.75], mid, half, None, 26, 12),
        "throw": ([0.5, 0.85, 1.0, 1.35], mid, 60, None, 62, 12),
        "click": ([0.4, 0.8, 1.2], mid, half, None, 12, 8),
        "shock": ([0.12, 0.4, 0.8], mid, half, None, 26, 12),
        "open": ([0.22, 0.45, 0.65, 0.85, 1.2], mid, 66, None, 24, 16),
        "opened": ([0, 0.15, 0.55], mid, 62, None, 8, 12),
        "close": ([0.2, 0.75, 1.0, 1.3, 1.6], mid, 66, None, 24, 16),
        "death": ([0.3, 0.55, 1.0, 1.45, 2.0], (0, 30, 0), 76, None, 26, 20),
    }
    for name, (ts, centre, h, tv, yaw, pitch) in shots.items():
        if only and name not in only:
            continue
        me_preview.animation("cc_padlock_heart", name, ts, centre, h, yaw=yaw, pitch=pitch, top=tv)


if __name__ == "__main__":
    R.export(visible_box=(12, 7, 2))
    args = sys.argv[1:]
    if "--no-preview" not in args:
        previews([x for x in args if not x.startswith("-")] or None)
