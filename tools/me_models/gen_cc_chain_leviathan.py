#!/usr/bin/env python3
"""Chain Leviathan: a serpent of interlocking links with anchor jaws (cc_chain_leviathan).

The model origin is the breach point. The serpent bursts up there, arcs forward
along +z and dives back in 9 blocks ahead.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_rig import (Rig, chain_link, clamp, hitbox_and_shadow, lerp, seg, smooth, vlerp)  # noqa: E402
import me_preview  # noqa: E402

R = Rig("cc_chain_leviathan")
HEAD_Y = -40.0               # rest pose lies this far under the floor
SEGMENTS = 11
FIRST, GAP = 9.0, 8.6        # link positions measured back from the neck
TAIL_AT = FIRST + SEGMENTS * GAP
NAMES = ["head"] + ["link%02d" % i for i in range(SEGMENTS)] + ["tail"]
BACK = [0.0] + [FIRST + i * GAP for i in range(SEGMENTS)] + [TAIL_AT]


def at(x, y, z):
    return (x, HEAD_Y + y, z)


def hb(bone, x0, x1, y0, y1, z0, z1, mat, **kw):
    if "origin" in kw:
        kw["origin"] = at(*kw["origin"])
    R.box(bone, at(x0, y0, z0), at(x1, y1, z1), mat, **kw)


# ---------------------------------------------------------------- head
R.bone("head", at(0, 0, 0))
# neck ring
chain_link(R, "head", at(0, 0, -1), 17, 15, 3.4, "iron_dark", plane="x")
R.bone("upper_jaw", at(0, 0, -3), "head")
hb("upper_jaw", -10, 10, -1, 8, -13, -2, "iron_rivet")          # skull
hb("upper_jaw", -11.4, 11.4, 6, 9.6, -15, -6, "rust")           # brow
hb("upper_jaw", -7.6, 7.6, -1, 5.4, -22, -13, "iron")           # snout
hb("upper_jaw", -5.4, 5.4, -1, 3.6, -28, -22, "iron_rivet")     # nose
hb("upper_jaw", -3, 3, 3.6, 5.4, -28.5, -23, "iron_band")
hb("upper_jaw", -2.2, 2.2, 8.6, 11.6, -13, -4, "iron_band")     # crest
hb("upper_jaw", -1.3, 1.3, 9.6, 13.8, -9, -5, "iron_dark", rot=("x", -22.5))
for s in (-1, 1):
    hb("upper_jaw", 9.8 * s, 11 * s, 1.6, 5.4, -13, -8, "eye")
    hb("upper_jaw", 9.4 * s, 11.6 * s, 5.4, 7, -14, -7, "iron_dark")
    hb("upper_jaw", 9.4 * s, 11.6 * s, 0.2, 1.6, -13.6, -7.4, "iron_dark")
    hb("upper_jaw", 7.2 * s, 8.4 * s, 1.4, 3.6, -22.4, -18, "vein")
    hb("upper_jaw", 2.4 * s, 3.6 * s, 3.4, 5.6, -22, -16, "vein")
    hb("upper_jaw", 4.6 * s, 5.8 * s, 7.9, 9.9, -12, -3, "vein")
    # teeth: two rows of hooked iron fangs
    for i, z in enumerate((-27, -23.4, -19.8, -16.2, -12.6)):
        x = 4.6 if z <= -22 else 6.8 if z <= -13 else 8.8
        long = 4.4 if i in (0, 2) else 2.8
        hb("upper_jaw", (x - 0.8) * s, (x + 0.6) * s, -1 - long, -0.6, z - 0.8, z + 0.8, "bone")
        hb("upper_jaw", (x - 0.6) * s, (x + 0.2) * s, -1 - long - 1.4, -1 - long, z - 0.5, z + 0.5, "bone")
    # anchor horn: shank sweeping back with a barbed fluke
    hb("upper_jaw", 9 * s, 12 * s, 6, 9, -8, 6, "iron_dark")
    hb("upper_jaw", 11 * s, 19 * s, 6.3, 8.7, 3.4, 6.2, "iron_dark")
    hb("upper_jaw", 17 * s, 19.8 * s, 6.3, 8.7, -6, 3.4, "iron")
    hb("upper_jaw", 15.6 * s, 21.2 * s, 6, 9, -9.4, -6, "iron_rivet", rot=("y", 45))
    hb("upper_jaw", 10 * s, 13 * s, 8.6, 14, -1, 2, "iron_dark", rot=("z", -22.5 * s))
    hb("upper_jaw", 11.6 * s, 13.4 * s, 13.4, 17, -0.4, 1.4, "bone", rot=("z", -22.5 * s), origin=(11.5 * s, 11, 0.5))

for z in (-25, -20.4, -15.8, -11.2, -6.6):                      # ribbed palate
    w = 3.6 if z < -22 else 5.2 if z < -13 else 6.8
    hb("upper_jaw", -w, w, -2, -0.9, z - 0.9, z + 0.9, "rust")
hb("upper_jaw", -1, 1, -1.7, -0.95, -24, -5, "vein")
hb("head", -6, 6, -6.5, 1.5, -5, -2.8, "ember")                 # throat furnace
R.bone("lower_jaw", at(0, -2, -3), "head")
hb("lower_jaw", -9, 9, -8, -3, -12, -2, "iron_dark")
hb("lower_jaw", -6.6, 6.6, -8, -4.4, -21, -12, "iron_rivet")
hb("lower_jaw", -4.6, 4.6, -8.4, -4.8, -26, -21, "iron_band")
hb("lower_jaw", -2, 2, -12, -8, -24, -20, "iron_dark", rot=("x", 22.5))
hb("lower_jaw", -5, 5, -4.6, -3.8, -20, -4, "ember")            # furnace glow in the gullet
hb("lower_jaw", -11.6, 11.6, -9.4, -6.8, -18.6, -15.4, "iron_band")     # anchor crossbar through the chin
hb("lower_jaw", -1.6, 1.6, -10, -7.6, -28.5, -12, "iron")
for s in (-1, 1):
    hb("lower_jaw", 10.4 * s, 13 * s, -9.4, -1.5, -18.4, -15.6, "iron_rivet")
    hb("lower_jaw", 9.8 * s, 13.6 * s, -2.4, 1, -18.9, -15.1, "rust", rot=("y", 45))
    hb("lower_jaw", 11.1 * s, 12.3 * s, 1, 3.6, -17.6, -16.4, "bone")
for s in (-1, 1):
    hb("lower_jaw", 8.4 * s, 9.6 * s, -6.6, -4.8, -11, -4, "vein")
    for i, z in enumerate((-24.6, -20.6, -16.6, -12.6)):
        x = 3.8 if z <= -21 else 5.6 if z <= -13 else 8
        long = 4.2 if i in (0, 2) else 2.6
        hb("lower_jaw", (x - 0.6) * s, (x + 0.8) * s, -4.6, -4.4 + long, z - 0.8, z + 0.8, "bone")


# ---------------------------------------------------------------- body links
def taper(i):
    return lerp(1.12, 0.66, i / (SEGMENTS - 1))


for i in range(SEGMENTS):
    n = NAMES[1 + i]
    k = taper(i)
    z = BACK[1 + i]
    R.bone(n, at(0, 0, z))
    mat = "iron" if i % 2 == 0 else "iron_dark"
    w, h = 8.4 * k, 7.6 * k
    thick = 3.4 * k
    if i % 2 == 0:   # link lying flat (XZ)
        hb(n, -w, -w + thick, -thick / 2, thick / 2, z - 4.6, z + 4.6, mat)
        hb(n, w - thick, w, -thick / 2, thick / 2, z - 4.6, z + 4.6, mat)
        hb(n, -w + thick / 2, w - thick / 2, -thick / 2, thick / 2, z - 6.4, z - 4.2, "iron_rivet")
        hb(n, -w + thick / 2, w - thick / 2, -thick / 2, thick / 2, z + 4.2, z + 6.4, "iron_rivet")
        for s in (-1, 1):
            hb(n, (w - 0.2) * s, (w + 0.7) * s, -0.8, 0.8, z - 3.6, z + 3.6, "vein")
    else:            # link standing (YZ)
        hb(n, -thick / 2, thick / 2, -h, -h + thick, z - 4.6, z + 4.6, mat)
        hb(n, -thick / 2, thick / 2, h - thick, h, z - 4.6, z + 4.6, mat)
        hb(n, -thick / 2, thick / 2, -h + thick / 2, h - thick / 2, z - 6.4, z - 4.2, "iron_rivet")
        hb(n, -thick / 2, thick / 2, -h + thick / 2, h - thick / 2, z + 4.2, z + 6.4, "iron_rivet")
        hb(n, -0.8, 0.8, h - 0.2, h + 0.7, z - 3.6, z + 3.6, "vein")
    core = 3.6 * k
    hb(n, -core, core, -core, core, z - 3, z + 3, "rust" if i % 3 == 2 else "iron_dark")
    hb(n, -core - 0.5, core + 0.5, -0.7 * k, 0.7 * k, z - 0.8, z + 0.8, "vein")
    hb(n, -0.9, 0.9, core, core + 4.6 * k, z - 1.4, z + 1.8, "iron_dark", rot=("x", 22.5))
    hb(n, -0.5, 0.5, core + 4.2 * k, core + 6.6 * k, z - 0.6, z + 1, "bone", rot=("x", 22.5),
       origin=(0, core + 2.3 * k, z + 0.2))

# ---------------------------------------------------------------- anchor tail
R.bone("tail", at(0, 0, TAIL_AT))
tz = TAIL_AT
chain_link(R, "tail", at(0, 0, tz - 2), 9, 8, 2, "iron_dark", plane="x")
hb("tail", -2, 2, -2, 2, tz - 2, tz + 12, "iron")
hb("tail", -2.6, 2.6, -2.6, 2.6, tz + 3, tz + 5, "iron_band")
hb("tail", -13, 13, -1.6, 1.6, tz + 11, tz + 14.6, "iron_rivet")
for s in (-1, 1):
    hb("tail", 10 * s, 13.4 * s, -1.5, 1.5, tz + 5, tz + 11, "iron_dark")
    hb("tail", 8.6 * s, 14.8 * s, -1.2, 1.2, tz + 2.4, tz + 6.4, "rust", rot=("y", 45))
    hb("tail", 4 * s, 5.4 * s, 1.5, 2.3, tz + 11.4, tz + 14, "vein")
hb("tail", -1.4, 1.4, -1.4, 1.4, tz + 14.6, tz + 18, "bone")

# ---------------------------------------------------------------- floor effects (hidden under the floor at rest)
UNDER = -18.0


def plate(n, size, mat, yaw, glow=None):
    R.bone(n, (0, UNDER, 0), rotation=(0, yaw, 0))
    w, h, d = size
    R.cbox(n, (0, UNDER, 0), (w, h, d), mat)
    R.cbox(n, (1, UNDER + h * 0.55, -0.4), (w * 0.55, h * 0.8, d * 0.6), mat, rot=("y", 22.5))
    if glow:
        R.cbox(n, (0, UNDER - 0.2, d * 0.5 + 0.4), (w * 0.8, h * 0.5, 1.1), glow)


RIPPLE, LAND = 14, 10
for i in range(RIPPLE):
    a = 360.0 * i / RIPPLE
    plate("ripple%02d" % i, (6.5 + (i % 3), 2.2 + (i % 2) * 1.2, 4.4), ("floor", "stone_dark", "stone")[i % 3],
          a, "vein" if i % 2 == 0 else None)
for i in range(LAND):
    plate("land%02d" % i, (7, 1.6, 3.4), "soot", 360.0 * i / LAND, "warn")
for i in range(3):
    n = "hump%d" % i
    R.bone(n, (0, UNDER, 0))
    chain_link(R, n, (0, UNDER, 0), 19, 13, 3.6, "iron_dark", plane="z")
    R.cbox(n, (0, UNDER, 0), (1.8, 13.4, 1.8), "vein")

hitbox_and_shadow(R, 30, 30, 20, 34)

# ---------------------------------------------------------------- the arc
SPAN, APEX = 144.0, 80.0       # 9 blocks long, head peaks 5 blocks up


def _arc_table():
    pts, total = [], 0.0
    prev = None
    for i in range(401):
        zf = SPAN * i / 400
        y = APEX * (1 - ((zf - SPAN / 2) / (SPAN / 2)) ** 2)
        if prev:
            total += math.hypot(zf - prev[0], y - prev[1])
        pts.append((total, zf, y))
        prev = (zf, y)
    return pts, total


ARC, ARC_LEN = _arc_table()
SLOPE = math.atan2(4 * APEX, SPAN)      # entry and exit angle


def path(s):
    """(forward, up) at distance s along the arc; straight tunnels before and after."""
    c, sn = math.cos(SLOPE), math.sin(SLOPE)
    if s <= 0:
        return s * c, s * sn
    if s >= ARC_LEN:
        d = s - ARC_LEN
        return SPAN + d * c, -d * sn
    lo, hi = 0, len(ARC) - 1
    while hi - lo > 1:
        mid = (lo + hi) // 2
        if ARC[mid][0] <= s:
            lo = mid
        else:
            hi = mid
    a, b = ARC[lo], ARC[hi]
    k = (s - a[0]) / (b[0] - a[0])
    return lerp(a[1], b[1], k), lerp(a[2], b[2], k)


def pitch_at(s):
    z0, y0 = path(s - 3)
    z1, y1 = path(s + 3)
    return math.degrees(math.atan2(y1 - y0, z1 - z0))


def place(a, bone, t, world):
    return R.offset_for(bone, a, t, world)


def park(a, bones, times_=(0,)):
    for b in bones:
        for t in times_:
            a.key(b, "position", t, (0, 0, 0), "step")


def times(t0, t1, dt):
    n = int(math.ceil((t1 - t0) / dt - 1e-6))
    return [t0 + (t1 - t0) * i / n for i in range(n + 1)]


def ripple(a, centre_fn, radius_fn, size_fn, t0=0.0, t1=None, names=None, lift=0.0, spin=0.0, dt=0.05):
    """A ring of broken floor plates. centre_fn(t) -> (x, z_forward)."""
    t1 = a.length if t1 is None else t1
    names = names or ["ripple%02d" % i for i in range(RIPPLE)]
    for i, n in enumerate(names):
        def pos(t, i=i, n=n):
            cx, cf = centre_fn(t)
            ang = math.radians(360.0 * i / len(names) + spin * t)
            rad = radius_fn(t)
            bob = math.sin(t * 13 + i * 1.9) * 0.8
            return place(a, n, t, (cx + math.sin(ang) * rad, 1.1 + bob + lift, -cf + math.cos(ang) * rad))

        a.bake(n, "position", pos, t0=t0, t1=t1, dt=dt)
        a.bake(n, "scale", lambda t: (size_fn(t),) * 3, t0=t0, t1=t1, dt=dt)
        if spin:
            a.bake(n, "rotation", lambda t: (0, -spin * t, 0), t0=t0, t1=t1, dt=dt)


def humps(a, centre_fn, visible_fn, t1=None, dt=0.05):
    """Links breaking the surface as something swims underneath."""
    t1 = a.length if t1 is None else t1
    for i in range(3):
        n = "hump%d" % i

        def pos(t, i=i, n=n):
            cx, cf = centre_fn(t)
            wave = math.sin(t * 9 - i * 1.7)
            return place(a, n, t, (cx + math.sin(t * 7 + i) * 2, -4 + 9 * max(0, wave),
                                   -(cf - 9 - i * 19)))

        a.bake(n, "position", pos, t1=t1, dt=dt)
        a.bake(n, "rotation", lambda t, i=i: (-math.cos(t * 9 - i * 1.7) * 30, 0, 0), t1=t1, dt=dt)
        a.bake(n, "scale", lambda t: (visible_fn(t),) * 3, t1=t1, dt=dt)


def submerged(a):
    """Body parked below the floor."""
    for n in NAMES:
        a.key(n, "scale", 0, (0, 0, 0), "step")


# ---------------------------------------------------------------- spawn: the ripple swims in and stops
spawn = R.anim("spawn", 2.0)
submerged(spawn)


def swim(t):
    k = seg(t, 0.0, 1.6)
    z = lerp(-96, 0, 1 - (1 - k) ** 1.6)
    return (math.sin(t * 6) * 7 * (1 - k), z)


ripple(spawn, swim, lambda t: lerp(16, 27, smooth(seg(t, 1.5, 2.0))) + math.sin(t * 9) * 1.6 * (1 - seg(t, 1.6, 2.0)),
       lambda t: lerp(0.5, 1.15, smooth(seg(t, 0.0, 0.5))), spin=50)
humps(spawn, swim, lambda t: clamp(seg(t, 0.1, 0.4) - seg(t, 1.45, 1.75)))
ripple(spawn, lambda t: (0, SPAN), lambda t: lerp(44, 32, smooth(seg(t, 1.3, 2.0))),
       lambda t: smooth(seg(t, 1.3, 1.6)), t0=1.3, names=["land%02d" % i for i in range(LAND)], spin=-40)
for i in range(LAND):
    spawn.key("land%02d" % i, "position", 0, (0, 0, 0), "step")
    spawn.key("land%02d" % i, "scale", 0, (0, 0, 0), "step")
spawn.cues.append({"at": 0.1, "name": "rumble", "x": 0, "y": 0, "z": -6.0})
spawn.cues.append({"at": 1.6, "name": "ripple_stop", "x": 0, "y": 0, "z": 0})

# ---------------------------------------------------------------- idle: lurking under the breach point
idle = R.anim("idle", 1.6, loop="loop", override=False)
submerged(idle)
TAU = 2 * math.pi
for i in range(RIPPLE):
    n = "ripple%02d" % i

    def lurk(t, i=i, n=n):
        ang = math.radians(360.0 * i / RIPPLE)
        rad = 24 + math.sin(TAU * t / 1.6 + i * 0.9) * 2
        return place(idle, n, t, (math.sin(ang) * rad, 0.6 + math.sin(TAU * t / 0.8 + i * 1.9) * 0.9,
                                  math.cos(ang) * rad))

    idle.bake(n, "position", lurk, dt=0.1, interp="catmullrom")
for i in range(LAND):
    n = "land%02d" % i
    ang = math.radians(360.0 * i / LAND)
    idle.key(n, "position", 0, place(idle, n, 0, (math.sin(ang) * 30, 0.6, math.cos(ang) * 30 - SPAN)))
    idle.pos(n, (1.6, place(idle, n, 0, (math.sin(ang) * 30, 0.6, math.cos(ang) * 30 - SPAN))))
    idle.scl(n, (0, (0.85,) * 3), (0.8, (1.05,) * 3), (1.6, (0.85,) * 3))

# ---------------------------------------------------------------- breach
breach = R.anim("breach", 4.2)
ERUPT = 1.15
T_END = 3.9
S_START, S_END = -34.0, ARC_LEN + TAIL_AT + 34.0


def _head_table():
    """Head distance over time: fast out of the floor, hang at the apex, fast back down."""
    def speed(s):
        u = clamp(s / ARC_LEN)
        return 1.0 - 0.45 * math.sin(math.pi * u) ** 2

    total, table = 0.0, [(S_START, 0.0)]
    steps = 600
    ds = (S_END - S_START) / steps
    for i in range(steps):
        total += ds / speed(S_START + ds * (i + 0.5))
        table.append((S_START + ds * (i + 1), total))
    scale = (T_END - (ERUPT - 0.12)) / total
    return [(s, (ERUPT - 0.12) + u * scale) for s, u in table]


HEAD_TABLE = _head_table()


def head_s(t):
    if t <= HEAD_TABLE[0][1]:
        return S_START
    for (s0, t0), (s1, t1) in zip(HEAD_TABLE, HEAD_TABLE[1:]):
        if t <= t1:
            return lerp(s0, s1, (t - t0) / (t1 - t0))
    return S_END


def time_at_s(s):
    for (s0, t0), (s1, t1) in zip(HEAD_TABLE, HEAD_TABLE[1:]):
        if s <= s1:
            return lerp(t0, t1, (s - s0) / (s1 - s0))
    return T_END


def wiggle(s, t):
    return math.sin(s * 0.075 - t * 5) * 3.4


def body_pose(t, i):
    s = head_s(t) - BACK[i]
    zf, y = path(s)
    x = 0.0 if i == 0 else wiggle(s, t)
    return s, (x, y, -zf)


for i, n in enumerate(NAMES):
    breach.bake(n, "position", lambda t, i=i, n=n: place(breach, n, t, body_pose(t, i)[1]),
                t0=ERUPT - 0.15, t1=T_END, dt=0.05)

    def turn(t, i=i):
        s = head_s(t) - BACK[i]
        yaw = 0.0 if i == 0 else math.degrees(math.atan(math.cos(s * 0.075 - t * 5) * 0.26))
        roll = math.sin(s * 0.05 - t * 3) * 7 if i else 0.0
        return (-pitch_at(s), yaw, roll)

    breach.bake(n, "rotation", turn, t0=ERUPT - 0.15, t1=T_END, dt=0.05)
    breach.key(n, "scale", 0, (0, 0, 0), "step")
    breach.key(n, "scale", ERUPT - 0.15, (1, 1, 1), "step")
    breach.key(n, "position", 0, (0, 0, 0), "step")
    breach.key(n, "scale", T_END + 0.01, (0, 0, 0), "step")

top = time_at_s(ARC_LEN * 0.55)
breach.rot("upper_jaw", (0, (0, 0, 0)), (ERUPT, (-8, 0, 0)), (ERUPT + 0.35, (-34, 0, 0)), (top, (-30, 0, 0)),
           (top + 0.45, (-4, 0, 0)), (top + 0.8, (-30, 0, 0)), (4.2, (0, 0, 0)))
breach.rot("lower_jaw", (0, (0, 0, 0)), (ERUPT, (8, 0, 0)), (ERUPT + 0.35, (38, 0, 0)), (top, (34, 0, 0)),
           (top + 0.45, (2, 0, 0)), (top + 0.8, (36, 0, 0)), (4.2, (0, 0, 0)))

land_head = time_at_s(ARC_LEN)
land_gone = time_at_s(ARC_LEN + TAIL_AT + 16)


def ring_radius(t):
    if t < ERUPT:
        k = seg(t, 0.0, ERUPT)
        return lerp(25, 17, smooth(k)) + math.sin(t * 30) * 1.8 * k
    return lerp(17, 36, 1 - (1 - seg(t, ERUPT, ERUPT + 0.45)) ** 2)


ripple(breach, lambda t: (0, 0), ring_radius,
       lambda t: (1.0 + 0.35 * seg(t, 0.3, ERUPT)) * (1 - smooth(seg(t, 2.5, 3.1))))
for i in range(RIPPLE):
    n = "ripple%02d" % i

    def jump(t, i=i, n=n):
        ang = math.radians(360.0 * i / RIPPLE)
        rad = ring_radius(t)
        hop = math.sin(math.pi * seg(t, ERUPT, ERUPT + 0.55)) * (10 + (i % 3) * 7)
        shake = math.sin(t * 34 + i * 2.1) * 1.3 * seg(t, 0.2, ERUPT) * (1 - seg(t, ERUPT, ERUPT + 0.2))
        return place(breach, n, t, (math.sin(ang) * rad, 1.1 + abs(shake) + hop, math.cos(ang) * rad))

    breach.bake(n, "position", jump, dt=0.05)
    breach.rot(n, (0, (0, 0, 0)), (ERUPT, (0, 0, 0)), (ERUPT + 0.55, (50 + i * 9, 0, (-1) ** i * 40)),
               (ERUPT + 0.9, (0, 0, 0)))
land_names = ["land%02d" % i for i in range(LAND)]


def land_radius(t):
    return 32 + 10 * math.sin(math.pi * seg(t, land_head, land_head + 0.4)) + 6 * seg(t, land_head, land_head + 0.4)


ripple(breach, lambda t: (0, SPAN), land_radius,
       lambda t: (1.0 + 0.3 * seg(t, land_head - 0.4, land_head)) * (1 - smooth(seg(t, 3.75, 4.1))),
       names=land_names, spin=-40)
for i, n in enumerate(land_names):
    def slamup(t, i=i, n=n):
        ang = math.radians(360.0 * i / LAND - 40 * t)
        rad = land_radius(t)
        hop = math.sin(math.pi * seg(t, land_head, land_head + 0.5)) * (9 + (i % 3) * 6)
        return place(breach, n, t, (math.sin(ang) * rad, 1.1 + hop, -SPAN + math.cos(ang) * rad))

    breach.bake(n, "position", slamup, dt=0.05)
humps(breach, lambda t: (0, lerp(-26, 6, seg(t, 0.0, ERUPT))),
      lambda t: clamp(seg(t, 0.05, 0.3) - seg(t, ERUPT - 0.3, ERUPT)), t1=ERUPT)
for i in range(3):
    breach.key("hump%d" % i, "scale", ERUPT + 0.02, (0, 0, 0), "step")


# ---- hit windows, measured from the same path the keyframes use
def near_time(s_of_part, z_centre, radius, height):
    """First and last time any part of the body is inside the circle below `height` units."""
    first, last = None, None
    for k in range(int(4.2 * 100) + 1):
        t = k / 100.0
        if t < ERUPT - 0.12 or t > T_END:
            continue
        hs = head_s(t)
        inside = False
        for i in range(len(BACK)):
            s = hs - BACK[i]
            zf, y = path(s)
            if abs(zf - z_centre) <= radius and -6 <= y <= height:
                inside = True
                break
        if inside:
            first = t if first is None else first
            last = t
    return first, last


RADIUS_UP, RADIUS_DOWN = 1.8, 2.0
LAND_Z = 8.5
up0, up1 = near_time(0, 0, RADIUS_UP * 16, 40)
dn0, dn1 = near_time(0, LAND_Z * 16, RADIUS_DOWN * 16, 40)
up0 = max(up0, 1.0)
breach.hits.append({"type": "circle", "from": round(up0, 2), "to": round(up1, 2), "x": 0, "z": 0.0,
                    "r": RADIUS_UP, "yMin": 0.0, "yMax": 3.5})
breach.hits.append({"type": "circle", "from": round(dn0, 2), "to": round(dn1, 2), "x": 0, "z": LAND_Z,
                    "r": RADIUS_DOWN, "yMin": 0.0, "yMax": 3.0})
breach.cues.append({"at": round(up0, 2), "name": "breach", "x": 0, "y": 0, "z": 0})
breach.cues.append({"at": round(top, 2), "name": "roar", "x": 0, "y": 5.0, "z": 4.5})
breach.cues.append({"at": round(dn0, 2), "name": "land", "x": 0, "y": 0, "z": LAND_Z})
print("  breach: up %.2f-%.2f, down %.2f-%.2f" % (up0, up1, dn0, dn1))

# ---------------------------------------------------------------- death: rears up, then comes apart
death = R.anim("death", 2.6, loop="hold")
BREAK = 1.15


def rear_path(s):
    """A rising S shape; negative distances stay under the floor."""
    if s <= 0:
        return 0.0, s
    return math.sin(s / 30.0) * 12.0, s * 0.74


def rear_pose(t, i):
    head = lerp(-6, 82, 1 - (1 - seg(t, 0.0, 0.9)) ** 2)
    s = head - BACK[i]
    zf, y = rear_path(s)
    shudder = math.sin(t * 42 + i) * 1.6 * seg(t, 0.7, 1.0)
    return (shudder + math.sin(t * 5 - i * 0.6) * 3, y, -zf)


for i, n in enumerate(NAMES):
    spread = math.radians(i * 137.5 + 20)
    reach = 8 + (i * 11) % 26
    rest = (math.sin(spread) * reach, 3.0, math.cos(spread) * reach)
    fall_at = BREAK + i * 0.035

    def fall(t, i=i, n=n, rest=rest, fall_at=fall_at):
        start = rear_pose(min(t, BREAK), i)
        if t <= fall_at:
            return place(death, n, t, start)
        k = seg(t, fall_at, fall_at + 0.55)
        top_y = max(start[1], rest[1])
        x, z = lerp(start[0], rest[0], k), lerp(start[2], rest[2], k)
        y = lerp(top_y, rest[1], k * k)
        sink = smooth(seg(t, 2.1, 2.6)) * 14
        return place(death, n, t, (x, y - sink, z))

    death.bake(n, "position", fall, dt=0.05)

    def tumble(t, i=i, fall_at=fall_at):
        zf0, y0 = rear_path(lerp(-6, 82, 1 - (1 - seg(min(t, BREAK), 0.0, 0.9)) ** 2) - BACK[i] - 3)
        head = lerp(-6, 82, 1 - (1 - seg(min(t, BREAK), 0.0, 0.9)) ** 2)
        zf1, y1 = rear_path(head - BACK[i] + 3)
        pitch = math.degrees(math.atan2(y1 - y0, zf1 - zf0))
        k = smooth(seg(t, fall_at, fall_at + 0.55))
        if i == 0:      # the head levels out as it rears, then drops on its side
            pitch = lerp(18, 0, k)
            return (-pitch, 0, 38 * k)
        return (-lerp(pitch, 0, k), ((i * 67) % 180 - 90) * k, ((i % 3) - 1) * 24 * k)

    death.bake(n, "rotation", tumble, dt=0.05)
    death.scl(n, (0, (1, 1, 1)), (2.2, (1, 1, 1)), (2.6, (0, 0, 0)))
death.rot("upper_jaw", (0, (0, 0, 0)), (0.9, (-32, 0, 0)), (1.15, (-38, 0, 0)), (1.7, (-6, 0, 0)), (2.6, (-6, 0, 0)))
death.rot("lower_jaw", (0, (0, 0, 0)), (0.9, (36, 0, 0)), (1.15, (44, 0, 0)), (1.7, (4, 0, 0)), (2.6, (4, 0, 0)))
ripple(death, lambda t: (0, 0), lambda t: lerp(22, 34, smooth(seg(t, 0, 0.6))),
       lambda t: clamp(seg(t, 0, 0.2)) * (1 - smooth(seg(t, 1.9, 2.5))))
death.cues.append({"at": 0.5, "name": "roar", "x": 0, "y": 3.0, "z": 0})
death.cues.append({"at": BREAK, "name": "shatter", "x": 0, "y": 2.0, "z": 0})


R.hide_unused(("ripple", "land", "hump"))


def previews(only=None):
    if not only:
        # the rest pose is underground, so turn around it mid-leap
        me_preview.turnaround("cc_chain_leviathan", (0, 42, -52), 74, anim="breach", t=2.1)
    side = ((0, 34, -72), 100)
    shots = {
        "spawn": ([0.3, 0.9, 1.4, 2.0], (0, 0, -30), 110, ((0, 0, -44), 130), 38, 28),
        "breach": ([0.7, 1.3, 1.6, 2.1, 2.6, 3.0, 3.5], side[0], side[1], ((0, 0, -68), 100), 68, 14),
        "idle": ([0, 0.8], (0, 0, -60), 100, None, 38, 28),
        "death": ([0.5, 1.0, 1.4, 1.9, 2.5], (0, 24, 0), 56, None, 38, 22),
    }
    for name, (ts, centre, half, tv, yaw, pitch) in shots.items():
        if only and name not in only:
            continue
        me_preview.animation("cc_chain_leviathan", name, ts, centre, half, yaw=yaw, pitch=pitch, top=tv,
                             size=330 if name == "breach" else 360)


if __name__ == "__main__":
    R.export(visible_box=(24, 9, 3))
    args = sys.argv[1:]
    if "--no-preview" not in args:
        previews([x for x in args if not x.startswith("-")] or None)
