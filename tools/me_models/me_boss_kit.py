#!/usr/bin/env python3
"""Extra materials, painters and building helpers shared by the Chain boss models.

Importing this adds the materials to me_paint, so import it before Rig.export().
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_paint  # noqa: E402
from me_paint import Canvas, mix, shade, value_noise  # noqa: E402
from me_rig import (aim_down, chain_link, clamp, lerp, vadd, vlen, vlerp, vmul, vnorm, vsub)  # noqa: E402

# name: (base rgb, style, emissive)
me_paint.MATERIALS.update({
    "oilskin": ((60, 80, 68), "oil", False),
    "oilskin_dark": ((40, 54, 48), "oil", False),
    "rubber": ((40, 40, 46), "leather", False),
    "copper_helm": ((168, 102, 62), "helm", False),
    "copper_dark": ((112, 68, 46), "helm", False),
    "barnacle": ((168, 164, 140), "barnacle", False),
    "wood": ((124, 84, 48), "wood", False),
    "wood_dark": ((82, 54, 34), "wood", False),
    "rope": ((172, 142, 94), "cloth", False),
    "gold": ((232, 184, 62), "brass", False),
    "bronze": ((172, 116, 56), "bronze", False),
    "bronze_dark": ((116, 76, 40), "bronze", False),
    "verdigris": ((78, 146, 122), "patina", False),
    "flesh": ((142, 36, 46), "flesh", False),
    "flesh_dark": ((96, 22, 34), "flesh", False),
    "artery": ((116, 30, 70), "flesh", False),
    "robe": ((62, 48, 82), "oil", False),
    "robe_dark": ((38, 30, 54), "oil", False),
    "trim": ((164, 126, 60), "cloth", False),
    "mask": ((218, 210, 192), "porcelain", False),
    "teal": ((58, 226, 204), "glow", True),
    "lure": ((140, 255, 214), "glow", True),
    "blood": ((255, 54, 62), "glow", True),
    "core": ((255, 112, 92), "glow", True),
    "violet": ((172, 104, 255), "glow", True),
    "goldglow": ((255, 204, 74), "glow", True),
    "blueglow": ((70, 150, 255), "glow", True),
    "amber": ((255, 146, 36), "glow", True),
    "crane": ((204, 138, 38), "crane", False),
    "crane_dark": ((150, 96, 30), "crane", False),
    "hazard": ((222, 170, 40), "hazard", False),
})


def _oil(c, base, w, h, face, rng):
    """Heavy waxed cloth: soft folds with a wet sheen."""
    c.noise(rng, 7, 12)
    c.grain(rng, 4)
    if face not in ("up", "down") and w > 4:
        x = rng.randint(1, 4)
        while x < w:
            top = rng.randrange(max(1, h // 2))
            for y in range(top, h):
                c.add(x, y, -20)
                c.add(x + 1, y, 15)
            x += rng.randint(5, 9)
        c.vgrad(12, -20)
    for _ in range(w * h // 55 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        for k in range(rng.randint(2, 4)):
            c.add(x + k, y - k // 2, 24)
    c.bevel(12, -24)


def _helm(c, base, w, h, face, rng):
    """Hammered copper, green in the creases, riveted along the seams."""
    c.noise(rng, 4, 13)
    c.grain(rng, 4)
    if face not in ("up", "down"):
        c.vgrad(16, -20)
    for _ in range(w * h // 70 + 1):
        cx, cy = rng.randrange(w), h - 1 - int(rng.random() ** 2 * h)
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                if abs(dx) + abs(dy) <= 2 and rng.random() < 0.6:
                    c.blend(cx + dx, cy + dy, (66, 140, 116), 0.6)
    for x in range(1, w - 1):
        c.add(x, 0, 34)
    c.bevel(30, -40)
    if w >= 10 and h >= 8:
        for x in range(2, w - 3, 6):
            c.rivet(x, 2, base)
            c.rivet(x, h - 4, base)


def _bronze(c, base, w, h, face, rng):
    """Cast bell metal: brushed bands, bright edges, a little patina."""
    c.noise(rng, 5, 14)
    c.grain(rng, 4)
    if face not in ("up", "down"):
        for x in range(w):
            sheen = math.sin((x + 0.5) / max(1, w) * math.pi)
            d = int(34 * sheen ** 3) - 10
            for y in range(h):
                c.add(x, y, d)
        c.vgrad(8, -14)
    for y in range(2, h - 1, 5):
        for x in range(w):
            c.add(x, y, -16)
            c.add(x, y - 1, 10)
    for _ in range(w * h // 90 + 1):
        cx, cy = rng.randrange(w), rng.randrange(h)
        for k in range(rng.randint(2, 6)):
            c.blend(cx, cy + k, (80, 150, 124), 0.55 - k * 0.07)
    c.bevel(40, -44)


def _barnacle(c, base, w, h, face, rng):
    c.noise(rng, 3, 20)
    c.grain(rng, 8)
    for _ in range(w * h // 14 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        c.add(x, y - 1, 34)
        c.add(x - 1, y, 28)
        c.blend(x, y, (60, 54, 46), 0.75)
        c.add(x + 1, y, -30)
        c.add(x, y + 1, -30)
    c.bevel(18, -26)


def _wood(c, base, w, h, face, rng):
    upright = h >= w
    across, along = (w, h) if upright else (h, w)
    n = value_noise(rng, across, along, 4)
    for a in range(across):
        line = rng.uniform(-14, 12)
        for b in range(along):
            d = line + n[b * across + a] * 12 + rng.randint(-4, 4)
            x, y = (a, b) if upright else (b, a)
            c.add(x, y, d)
    for a in range(3, across, 4):
        for b in range(along):
            x, y = (a, b) if upright else (b, a)
            c.add(x, y, -30)
    for _ in range(w * h // 180):
        x, y = rng.randrange(w), rng.randrange(h)
        for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 0), (0, -1)):
            c.blend(x + dx, y + dy, (50, 30, 16), 0.6)
    c.bevel(22, -32)


def _flesh(c, base, w, h, face, rng):
    """Muscle: slanting fibres, dark clots, a wet highlight."""
    c.noise(rng, 6, 20)
    c.noise(rng, 2.5, 8)
    slope = rng.choice((-2, -1, 1, 2))
    for start in range(-h, w + h, 3):
        d = rng.choice((-22, -15, 12))
        for y in range(h):
            x = start + y // slope if abs(slope) > 1 else start + y * slope
            if rng.random() < 0.85:
                c.add(x, y, d)
    for _ in range(w * h // 120 + 1):
        cx, cy = rng.randrange(w), rng.randrange(h)
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                if dx * dx + dy * dy <= 4:
                    c.blend(cx + dx, cy + dy, (54, 8, 24), 0.4)
    if face not in ("up", "down"):
        c.vgrad(16, -22)
    for _ in range(w * h // 80 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        c.blend(x, y, (255, 170, 160), 0.45)
        c.blend(x + 1, y, (255, 140, 140), 0.25)
    c.bevel(20, -30)


def _porcelain(c, base, w, h, face, rng):
    c.noise(rng, 6, 7)
    c.grain(rng, 3)
    if face not in ("up", "down"):
        c.vgrad(14, -30)
    for _ in range(w * h // 160 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        for _k in range(rng.randint(3, 8)):
            c.blend(x, y, (92, 80, 92), 0.55)
            x += rng.choice((-1, 0, 1))
            y += rng.choice((0, 1))
    c.bevel(18, -36)


def _glow(c, base, w, h, face, rng):
    hot = mix(base, (255, 255, 255), 0.78)
    rim = mix(base, (20, 0, 30), 0.42)
    for y in range(h):
        for x in range(w):
            d = math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 2
            col = mix(hot, base, min(1.0, d * 1.5))
            if d > 0.7:
                col = mix(col, rim, min(1.0, (d - 0.7) * 1.8))
            c.set(x, y, col)
    n = value_noise(rng, w, h, 3)
    for i, v in enumerate(n):
        if v > 0.3:
            c.p[i] = mix(c.p[i], hot, (v - 0.3))
        elif v < -0.3:
            c.p[i] = mix(c.p[i], rim, (-v - 0.3))


def _crane(c, base, w, h, face, rng):
    """Painted steel: grime running down, paint chipped off at the edges."""
    c.noise(rng, 5, 12)
    c.grain(rng, 4)
    if face not in ("up", "down"):
        c.vgrad(16, -24)
        for _ in range(w // 5 + 1):
            x, y = rng.randrange(w), rng.randrange(max(1, h // 2))
            for k in range(rng.randint(3, max(4, h // 2))):
                c.blend(x, y + k, (70, 44, 24), 0.45 - k * 0.02)
    for _ in range(w * h // 90 + 2):
        side = rng.random()
        x = rng.randrange(w) if side < 0.5 else rng.choice((0, 1, w - 2, w - 1))
        y = rng.choice((0, 1, h - 2, h - 1)) if side < 0.5 else rng.randrange(h)
        for _k in range(rng.randint(2, 7)):
            c.blend(x, y, (84, 58, 46), 0.85)
            c.add(x, y - 1, 8)
            x += rng.choice((-1, 0, 1))
            y += rng.choice((-1, 0, 1))
    c.bevel(30, -44)
    if w >= 12 and h >= 9:
        for x in (2, w - 4):
            c.rivet(x, 2, base)
            c.rivet(x, h - 4, base)


def _hazard(c, base, w, h, face, rng):
    """Yellow and black warning stripes, scuffed."""
    c.noise(rng, 4, 10)
    for y in range(h):
        for x in range(w):
            if ((x + y) // 4) % 2:
                c.blend(x, y, (24, 22, 24), 0.92)
    for _ in range(w * h // 30 + 1):
        c.add(rng.randrange(w), rng.randrange(h), rng.choice((-30, 24)))
    c.bevel(26, -36)


_STYLES = {"oil": _oil, "helm": _helm, "bronze": _bronze, "barnacle": _barnacle, "wood": _wood,
           "flesh": _flesh, "porcelain": _porcelain, "glow": _glow, "crane": _crane, "hazard": _hazard}
_plain = me_paint.paint


def _paint(mat, w, h, face, rng):
    base, style, _ = me_paint.MATERIALS[mat]
    if style not in _STYLES:
        return _plain(mat, w, h, face, rng)
    c = Canvas(w, h, base)
    _STYLES[style](c, base, w, h, face, rng)
    return c


me_paint.paint = _paint


# ---------------------------------------------------------------------------
# building
# ---------------------------------------------------------------------------
def octa(R, bone, centre, radius, half, mat, axis="y", eps=0.04):
    """An eight sided drum around one axis, made of four crossed slabs."""
    cx, cy, cz = centre
    s = radius * 0.4142
    for i, (deg, long_first) in enumerate(((0, True), (0, False), (45, True), (-45, True))):
        h = half - i * eps
        if axis == "y":
            size = (2 * radius, 2 * h, 2 * s) if long_first else (2 * s, 2 * h, 2 * radius)
        elif axis == "x":
            size = (2 * h, 2 * radius, 2 * s) if long_first else (2 * h, 2 * s, 2 * radius)
        else:
            size = (2 * radius, 2 * s, 2 * h) if long_first else (2 * s, 2 * radius, 2 * h)
        R.cbox(bone, (cx, cy, cz), size, mat, rot=(axis, deg) if deg else None, origin=(cx, cy, cz))


def times(anim, dt=0.05):
    n = int(math.ceil(anim.length / dt - 1e-6))
    return [anim.length * i / n for i in range(n + 1)]


def chain_bones(R, prefix, count, length, width, thick, mats=("iron", "iron_dark"), at=(0, -30, 0),
                parent="root"):
    """Loose links, each on its own bone, to be laid along a path by lay_chain."""
    names = []
    for i in range(count):
        n = "%s%02d" % (prefix, i)
        R.bone(n, at, parent)
        chain_link(R, n, at, length, width, thick, mats[i % 2], plane="x" if i % 2 == 0 else "z")
        names.append(n)
    return names


def polar(angle, radius, y):
    """Degrees: 0 = forward (-Z), positive = the model's right (+X). Radius and y in units."""
    r = math.radians(angle)
    return (radius * math.sin(r), y, -radius * math.cos(r))


def along_path(points, u):
    """Point and direction a fraction u of the way along a polyline."""
    lengths = [vlen(vsub(b, a)) for a, b in zip(points, points[1:])]
    total = sum(lengths) or 1e-6
    s = clamp(u) * total
    for i, length in enumerate(lengths):
        if s <= length or i == len(lengths) - 1:
            k = 0 if length < 1e-6 else clamp(s / length)
            return vlerp(points[i], points[i + 1], k), vnorm(vsub(points[i + 1], points[i])), total
        s -= length
    return points[-1], (0, -1, 0), total


def lay_chain(R, a, names, path_fn, pitch, dt=0.05, visible=None):
    """Bakes the links so they follow path_fn(t) -> polyline. pitch is the length one link covers."""
    tables = {}
    prev = [None] * len(names)
    for t in times(a, dt):
        pts = path_fn(t)
        for i, n in enumerate(names):
            point, direction, total = along_path(pts, (i + 0.5) / len(names))
            alpha, psi = aim_down(direction, prev[i])
            prev[i] = psi
            stretch = clamp(total / len(names) / pitch, 0.45, 1.9)
            if visible and not visible(t):
                stretch = 0.0
            tables.setdefault((n, "position"), {})[round(t, 4)] = R.offset_for(n, a, t, point)
            tables.setdefault((n, "rotation"), {})[round(t, 4)] = R.keys_for_euler(n, (alpha, psi, 0))
            tables.setdefault((n, "scale"), {})[round(t, 4)] = (min(1.0, stretch * 1.6), stretch, min(1.0, stretch * 1.6))
    loose = {"position": 0.7, "rotation": 3.5, "scale": 0.08}     # loose links need fewer keys
    for (bone, channel), table in tables.items():
        a.bake(bone, channel, lambda t, table=table: table[round(t, 4)], dt=dt, tol=loose[channel])


def bake_fn(R, a, bone, channel, fn, dt=0.05, t0=0.0, t1=None):
    """Bake that only ever asks fn for the exact sample times."""
    a.bake(bone, channel, fn, t0=t0, t1=t1, dt=dt)


def place(R, a, bone, world_fn, dt=0.05):
    a.bake(bone, "position", lambda t: R.offset_for(bone, a, t, world_fn(t)), dt=dt)


def aim(R, a, bone, direction_fn, dt=0.05, roll=0.0):
    """Turns a bone built along -Y so it points along direction_fn(t)."""
    prev = [None]
    table = {}
    for t in times(a, dt):
        alpha, psi = aim_down(direction_fn(t), prev[0])
        prev[0] = psi
        table[round(t, 4)] = R.keys_for_euler(bone, (alpha, psi, roll))
    a.bake(bone, "rotation", lambda t: table[round(t, 4)], dt=dt)


def keyed(points, t):
    """Smooth interpolation through [(time, value or tuple)]."""
    if t <= points[0][0]:
        return points[0][1]
    for (t0, v0), (t1, v1) in zip(points, points[1:]):
        if t <= t1:
            k = (t - t0) / (t1 - t0)
            k = k * k * (3 - 2 * k)
            if isinstance(v0, (int, float)):
                return lerp(v0, v1, k)
            return tuple(lerp(x, y, k) for x, y in zip(v0, v1))
    return points[-1][1]
