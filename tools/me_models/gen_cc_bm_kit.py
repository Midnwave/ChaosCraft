#!/usr/bin/env python3
"""Painted materials and shape helpers shared by the Blue Moon boss generators (gen_cc_bm_*.py).

Import this first: it sends the models to resources/models/bluemoon before the rig kit loads.
Running it on its own does nothing.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "bluemoon"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_paint  # noqa: E402
from me_paint import mix, value_noise  # noqa: E402
from me_jail_kit import (SIDES, TAU, bob, finish, gait, hitbox_and_shadow, new_rig, octa,  # noqa: E402,F401
                         seq, side_box, wave)
from me_rig import aim_down, mat_t, mat_vec, lerp, seg, smooth  # noqa: E402,F401

# name: (base rgb, style, emissive)
me_paint.MATERIALS.update({
    "bm_rock": ((132, 134, 158), "bm_crater", False),
    "bm_rock_dark": ((82, 82, 112), "bm_crater", False),
    "bm_selenite": ((198, 214, 240), "bm_crystal", False),
    "bm_amethyst": ((138, 92, 190), "bm_crystal", False),
    "bm_silver": ((176, 188, 212), "bm_metal", False),
    "bm_silver_dark": ((108, 120, 150), "bm_metal", False),
    "bm_night": ((40, 52, 108), "bm_speckle", False),
    "bm_night_dark": ((24, 28, 66), "bm_speckle", False),
    "bm_dusk": ((88, 62, 138), "oil", False),
    "bm_dusk_dark": ((52, 36, 90), "oil", False),
    "bm_pale": ((210, 214, 232), "oil", False),
    "bm_hide": ((112, 112, 140), "hide", False),
    "bm_hide_dark": ((76, 74, 104), "hide", False),
    "bm_hide_pale": ((164, 160, 176), "hide", False),
    "bm_ivory": ((236, 228, 200), "bone", False),
    "bm_pearl": ((226, 224, 232), "porcelain", False),
    "bm_scale": ((146, 160, 188), "bm_scales", False),
    "bm_scale_dark": ((88, 98, 136), "bm_scales", False),
    "bm_fur": ((48, 46, 92), "bm_fur", False),
    "bm_fur_dark": ((30, 28, 60), "bm_fur", False),
    "bm_fur_pale": ((176, 182, 214), "bm_fur", False),
    "bm_shell": ((226, 214, 200), "bm_shell", False),
    "bm_shell_band": ((168, 98, 78), "bm_shell", False),
    "bm_skin": ((132, 126, 182), "skin", False),
    "bm_void": ((10, 8, 22), "flat", False),
    "bm_glow": ((110, 214, 255), "glow", True),
    "bm_glow_white": ((226, 242, 255), "glow", True),
    "bm_glow_violet": ((180, 112, 255), "glow", True),
    "bm_glow_gold": ((255, 208, 108), "glow", True),
    "bm_glow_red": ((255, 92, 100), "glow", True),
    "bm_moon": ((214, 232, 255), "bm_moon", True),
    "bm_moon_blue": ((110, 170, 255), "bm_moon", True),
    "bm_moon_violet": ((184, 134, 255), "bm_moon", True),
})


def _sides(face):
    return face not in ("up", "down")


def _pit(c, cx, cy, r, depth=34):
    """A little crater: shaded floor, lit lower rim, dark upper rim."""
    for dy in range(-r - 1, r + 2):
        for dx in range(-r - 1, r + 2):
            d = math.hypot(dx, dy)
            if d <= r - 0.6:
                c.add(cx + dx, cy + dy, -depth * 0.6)
            elif d <= r + 0.6:
                c.add(cx + dx, cy + dy, -depth if dy < 0 else depth * 0.8)


def _crater(c, base, w, h, face, rng):
    c.noise(rng, 7, 14)
    c.noise(rng, 3, 8)
    c.grain(rng, 6)
    if _sides(face):
        c.vgrad(14, -20)
    for _ in range(w * h // 150 + 1):
        _pit(c, rng.randrange(w), rng.randrange(h), rng.choice((1, 2, 2, 3)))
    c.bevel(22, -32)


def _crystal(c, base, w, h, face, rng):
    """Cut facets: slanting bands of light and dark with hard glints."""
    c.noise(rng, 5, 8)
    lean = rng.choice((1, -1))
    band = max(3, min(w, h) // 2 + rng.randint(0, 2))
    for y in range(h):
        for x in range(w):
            k = ((x + lean * y) // band) % 3
            c.add(x, y, (26, -4, -28)[k])
            if (x + lean * y) % band == 0:
                c.add(x, y, 30)
    if _sides(face):
        c.vgrad(18, -22)
    for _ in range(w * h // 90 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        for dx, dy, d in ((0, 0, 80), (1, 0, 40), (-1, 0, 40), (0, 1, 40), (0, -1, 40)):
            c.add(x + dx, y + dy, d)
    c.bevel(40, -30)


def _metal(c, base, w, h, face, rng):
    """Brushed moon silver."""
    c.noise(rng, 8, 8)
    for y in range(h):
        d = rng.randint(-9, 9)
        for x in range(w):
            c.add(x, y, d)
    if _sides(face):
        c.vgrad(20, -24)
    sheen = rng.randrange(max(1, w))
    for y in range(h):
        c.add(sheen + y // 3, y, 34)
        c.add(sheen + y // 3 + 1, y, 18)
    c.scratches(rng, w * h // 130, 22)
    c.bevel(36, -40)
    if w >= 10 and h >= 8:
        for x in (2, w - 4):
            c.rivet(x, 2, base)
            c.rivet(x, h - 4, base)


def _speckle(c, base, w, h, face, rng):
    """Deep night hide scattered with stars."""
    c.noise(rng, 7, 13)
    c.noise(rng, 3, 7)
    c.grain(rng, 4)
    if _sides(face):
        c.vgrad(12, -18)
    for _ in range(w * h // 46 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        c.blend(x, y, (190, 220, 255), rng.uniform(0.35, 0.95))
        if rng.random() < 0.12:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                c.blend(x + dx, y + dy, (150, 180, 255), 0.45)
    c.bevel(16, -26)


def _scales(c, base, w, h, face, rng):
    """Rows of overlapping rounded scales, each with a pale lip."""
    c.noise(rng, 5, 9)
    size = 7
    for row, y0 in enumerate(range(-3, h + size, 4)):
        for x0 in range(-(row % 2) * (size // 2), w + size, size):
            for k in range(size):
                drop = int(round(3.2 * math.sqrt(max(0.0, 1 - ((k - 3) / 3.5) ** 2))))
                c.add(x0 + k, y0 + drop, -38)
                c.add(x0 + k, y0 + drop - 1, 24)
                c.add(x0 + k, y0 + drop - 2, 8)
    if _sides(face):
        c.vgrad(12, -20)
    c.bevel(20, -28)


def _fur(c, base, w, h, face, rng):
    c.noise(rng, 6, 10)
    for _ in range(w * h // 5 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        d = rng.choice((-26, -16, 18, 28))
        for k in range(rng.randint(2, 5)):
            c.add(x + (k // 2 if d > 0 else 0), y + k, d * (1 - k * 0.15))
    if _sides(face):
        c.vgrad(14, -20)
    c.bevel(8, -18)


def _shell(c, base, w, h, face, rng):
    """Nacre: soft bands of colour and growth lines."""
    c.noise(rng, 6, 9)
    c.grain(rng, 3)
    for y in range(h):
        for x in range(w):
            v = math.sin((x * 0.5 + y * 0.9) * 0.55)
            if v > 0.55:
                c.blend(x, y, (176, 206, 240), 0.28)
            elif v < -0.6:
                c.blend(x, y, (232, 184, 206), 0.25)
    step = rng.randint(5, 7)
    for x in range(2, w, step):
        for y in range(h):
            c.add(x + int(math.sin(y * 0.3) * 1.5), y, -30)
            c.add(x + 1 + int(math.sin(y * 0.3) * 1.5), y, 20)
    c.bevel(30, -34)


def _moon(c, base, w, h, face, rng):
    """A glowing moon face: bright, with grey seas and craters."""
    hot = mix(base, (255, 255, 255), 0.6)
    dim = mix(base, (60, 70, 130), 0.5)
    for y in range(h):
        for x in range(w):
            c.set(x, y, mix(hot, base, min(1.0, math.hypot((x + 0.5) / w - 0.4, (y + 0.5) / h - 0.4) * 1.6)))
    n = value_noise(rng, w, h, 4)
    for i, v in enumerate(n):
        if v < -0.18:
            c.p[i] = mix(c.p[i], dim, min(0.85, (-v - 0.18) * 1.8))
    for _ in range(w * h // 70 + 1):
        _pit(c, rng.randrange(w), rng.randrange(h), rng.choice((1, 1, 2)), 30)
    c.bevel(20, -24)


_STYLES = {"bm_crater": _crater, "bm_crystal": _crystal, "bm_metal": _metal, "bm_speckle": _speckle,
           "bm_scales": _scales, "bm_fur": _fur, "bm_shell": _shell, "bm_moon": _moon}
_previous = me_paint.paint


def _paint(mat, w, h, face, rng):
    base, style, _ = me_paint.MATERIALS[mat]
    if style not in _STYLES:
        return _previous(mat, w, h, face, rng)
    c = me_paint.Canvas(w, h, base)
    _STYLES[style](c, base, w, h, face, rng)
    return c


me_paint.paint = _paint


# ---------------------------------------------------------------------------
# shapes
# ---------------------------------------------------------------------------
def ball(R, bone, centre, r, mat):
    """A rounded lump: three crossed blocks over a turned core."""
    cx, cy, cz = centre
    a, b = r, r * 0.66
    R.box(bone, (cx - a, cy - b, cz - b), (cx + a, cy + b, cz + b), mat)
    R.box(bone, (cx - b * 0.98, cy - a, cz - b * 0.98), (cx + b * 0.98, cy + a, cz + b * 0.98), mat)
    R.box(bone, (cx - b * 0.96, cy - b * 0.96, cz - a), (cx + b * 0.96, cy + b * 0.96, cz + a), mat)
    k = r * 0.8
    R.box(bone, (cx - k, cy - k * 0.97, cz - k), (cx + k, cy + k * 0.97, cz + k), mat, rot=("y", 45),
          origin=(cx, cy, cz))


def spike(R, bone, base, height, width, mat, tip, axis=None, deg=0):
    """A crystal standing on base, leaned about one axis in a 22.5 step."""
    x, y, z = base
    rot = (axis, deg) if axis else None
    R.box(bone, (x - width / 2, y, z - width / 2), (x + width / 2, y + height * 0.62, z + width / 2), mat,
          rot=rot, origin=base)
    R.box(bone, (x - width * 0.32, y + height * 0.62, z - width * 0.32),
          (x + width * 0.32, y + height * 0.86, z + width * 0.32), mat, rot=rot, origin=base)
    R.box(bone, (x - width * 0.16, y + height * 0.86, z - width * 0.16),
          (x + width * 0.16, y + height, z + width * 0.16), tip, rot=rot, origin=base)


def move(a, bone, t, x=0.0, y=0.0, z=0.0, interp="catmullrom"):
    """A position key given as the offset the bone should visibly take (+x = model's right)."""
    a.key(bone, "position", t, (-x, y, z), interp)


def moved(x=0.0, y=0.0, z=0.0):
    """The same, as a value for a pose given to seq()."""
    return (-x, y, z)


def point_down(R, bone, direction):
    """Sets the bone's rest turn so that what is built hanging below its pivot points along direction."""
    b = R.bones[bone]
    pm, _ = R.transform(b.parent.name) if b.parent else (((1, 0, 0), (0, 1, 0), (0, 0, 1)), None)
    local = mat_vec(mat_t(pm), direction)
    alpha, psi = aim_down(local, 0.0)
    b.rotation = (alpha, psi, 0.0)
