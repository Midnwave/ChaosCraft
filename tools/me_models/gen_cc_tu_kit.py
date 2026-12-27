#!/usr/bin/env python3
"""Bright painted materials and small shapes shared by the Tutorial boss models (not a model itself).

A generator sets ME_OUT before importing this, then imports me_jail_kit through it.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_jail_kit  # noqa: E402,F401  (adds its materials and painters)
import me_paint  # noqa: E402
from me_paint import mix, value_noise  # noqa: E402
from me_jail_kit import TAU, seq, wave  # noqa: E402
from me_rig import aim_down  # noqa: E402

# name: (base rgb, style, emissive)
me_paint.MATERIALS.update({
    "fur_brown": ((140, 94, 58), "fur", False),
    "fur_tan": ((214, 176, 126), "fur", False),
    "mammoth": ((136, 88, 56), "fur", False),
    "mammoth_dark": ((98, 62, 44), "fur", False),
    "white_fur": ((232, 226, 214), "fur", False),
    "eye_white": ((244, 244, 236), "gloss", False),
    "pupil": ((28, 22, 34), "gloss", False),
    "nose": ((48, 30, 36), "gloss", False),
    "pink": ((246, 134, 158), "gloss", False),
    "red": ((216, 52, 46), "gloss", False),
    "orange": ((240, 132, 34), "gloss", False),
    "yellow": ((250, 200, 38), "gloss", False),
    "leaf": ((66, 168, 72), "gloss", False),
    "blue": ((46, 108, 214), "gloss", False),
    "sky": ((96, 186, 236), "gloss", False),
    "purple": ((140, 78, 196), "gloss", False),
    "snow": ((236, 238, 244), "gloss", False),
    "ink": ((40, 40, 52), "gloss", False),
    "graphite": ((66, 68, 78), "gloss", False),
    "pencil_wood": ((226, 182, 128), "grain", False),
    "desk": ((168, 116, 66), "grain", False),
    "hippo": ((140, 122, 164), "smooth", False),
    "hippo_light": ((196, 158, 176), "smooth", False),
    "tongue": ((230, 90, 112), "smooth", False),
    "mouth": ((118, 30, 46), "felt", False),
    "trunk": ((150, 102, 72), "rings", False),
    "band_red": ((182, 36, 46), "felt", False),
    "navy": ((44, 56, 116), "felt", False),
    "white_felt": ((236, 232, 222), "felt", False),
    "horn_brass": ((218, 172, 58), "brassy", False),
    "horn_brass_dark": ((172, 128, 40), "brassy", False),
    "cham": ((82, 176, 82), "splat", False),
    "cham_dark": ((52, 134, 72), "scale", False),
    "cham_belly": ((216, 214, 112), "scale", False),
    "giraffe": ((236, 186, 66), "patch", False),
    "giraffe_belly": ((244, 218, 152), "fur", False),
    "hoof": ((92, 62, 40), "smooth", False),
    "ref": ((236, 236, 236), "stripe", False),
    "globe": ((52, 118, 196), "world", False),
    "snail": ((126, 192, 172), "smooth", False),
    "snail_belly": ((232, 204, 164), "smooth", False),
    "satchel": ((156, 88, 44), "leather", False),
    "satchel_dark": ((102, 54, 30), "leather", False),
    "paper": ((238, 232, 210), "paper", False),
    "knit_red": ((206, 62, 54), "knit", False),
    "knit_green": ((62, 150, 92), "knit", False),
    "goldstar": ((255, 212, 60), "glow", True),
    "redlamp": ((255, 70, 50), "glow", True),
})


def _gloss(c, base, w, h, face, rng):
    """Shiny painted toy: soft shading with a bright streak."""
    c.noise(rng, 6, 6)
    if face not in ("up", "down"):
        c.vgrad(20, -28)
    elif face == "down":
        c.vgrad(-26, -34)
    if w >= 4 and h >= 4:
        x = max(1, w // 5)
        for y in range(1, max(2, h // 2)):
            c.add(x, y, 46)
            c.add(x + 1, y, 22)
    c.bevel(24, -34)


def _fur(c, base, w, h, face, rng):
    """Short strands, darker toward the bottom."""
    c.noise(rng, 5, 12)
    for _ in range(w * h // 5 + 2):
        x, y = rng.randrange(w), rng.randrange(h)
        d = rng.choice((-26, -16, 18, 28))
        lean = rng.choice((-1, 0, 0, 1))
        for k in range(rng.randint(2, 4)):
            c.add(x + (lean if k > 1 else 0), y + k, d)
    if face not in ("up", "down"):
        c.vgrad(16, -24)
    elif face == "down":
        c.vgrad(-20, -30)
    c.bevel(10, -20)


def _smooth(c, base, w, h, face, rng):
    """Soft skin with a few creases and freckles."""
    c.noise(rng, 7, 9)
    c.grain(rng, 3)
    for _ in range(w * h // 90):
        x, y = rng.randrange(w), rng.randrange(h)
        for k in range(rng.randint(3, 7)):
            c.add(x + k, y + int(math.sin(k * 0.8)), -18)
            c.add(x + k, y + int(math.sin(k * 0.8)) + 1, 10)
    for _ in range(w * h // 70 + 1):
        c.add(rng.randrange(w), rng.randrange(h), rng.choice((-22, 20)))
    if face not in ("up", "down"):
        c.vgrad(18, -28)
    elif face == "down":
        c.vgrad(-24, -34)
    c.bevel(16, -24)


def _felt(c, base, w, h, face, rng):
    """Uniform cloth with a woven fleck."""
    c.noise(rng, 6, 7)
    for y in range(h):
        for x in range(w):
            c.add(x, y, 5 if (x + y) % 2 == 0 else -5)
    if face not in ("up", "down"):
        c.vgrad(12, -20)
    c.bevel(14, -24)


def _knit(c, base, w, h, face, rng):
    """Rows of little knitted v shapes."""
    c.noise(rng, 5, 8)
    for y in range(h):
        for x in range(w):
            k = x % 4
            v = (y + (k if k < 2 else 3 - k)) % 3
            c.add(x, y, -22 if v == 0 else 12 if v == 1 else 0)
    if face not in ("up", "down"):
        c.vgrad(10, -16)
    c.bevel(14, -24)


def _brassy(c, base, w, h, face, rng):
    """Polished horn: bright bands and hard edges."""
    c.noise(rng, 5, 9)
    across = w >= h
    size = w if across else h
    for i in range(size):
        s = math.sin((i + 0.5) / max(1, size) * math.pi * 2.2)
        d = int(30 * s)
        for j in range(h if across else w):
            c.add(i if across else j, j if across else i, d)
    for _ in range(w * h // 60 + 1):
        c.add(rng.randrange(w), rng.randrange(h), 56)
    c.bevel(52, -52)


def _grain(c, base, w, h, face, rng):
    """Planed wood."""
    upright = h >= w
    across, along = (w, h) if upright else (h, w)
    n = value_noise(rng, across, along, 4)
    for a in range(across):
        line = rng.uniform(-16, 12)
        for b in range(along):
            d = line + n[b * across + a] * 12 + rng.randint(-3, 3)
            x, y = (a, b) if upright else (b, a)
            c.add(x, y, d)
    c.bevel(22, -30)


def _splat(c, base, w, h, face, rng):
    """Scaly skin with blobs of spilt paint."""
    _scale(c, base, w, h, face, rng)
    paints = ((228, 64, 60), (60, 130, 228), (250, 204, 44), (168, 84, 208), (250, 140, 40))
    for _ in range(w * h // 110 + 1):
        cx, cy = rng.randrange(w), rng.randrange(h)
        colour = rng.choice(paints)
        r = rng.uniform(1.2, 3.0)
        for dy in range(-3, 4):
            for dx in range(-3, 4):
                d = math.hypot(dx, dy)
                if d <= r and (d < r - 0.8 or rng.random() < 0.5):
                    c.blend(cx + dx, cy + dy, colour, 0.92)
        c.add(cx - 1, cy - 1, 50)
        if rng.random() < 0.5:
            for k in range(2, rng.randint(3, 7)):
                c.blend(cx, cy + k, colour, 0.8)


def _scale(c, base, w, h, face, rng):
    """Overlapping little scales."""
    c.noise(rng, 6, 10)
    for row, y0 in enumerate(range(0, h + 3, 3)):
        for x0 in range(-(row % 2) * 2, w + 4, 4):
            for dx, dy, d in ((0, 1, -28), (1, 2, -30), (2, 2, -30), (3, 1, -24), (1, 0, 18), (2, 0, 14)):
                c.add(x0 + dx, y0 + dy, d)
    if face not in ("up", "down"):
        c.vgrad(16, -24)
    c.bevel(14, -26)


def _patch(c, base, w, h, face, rng):
    """Giraffe coat: brown patches with cream seams."""
    c.noise(rng, 6, 9)
    cell = 9.0
    seeds = []
    for gy in range(-1, int(h / cell) + 2):
        for gx in range(-1, int(w / cell) + 2):
            seeds.append((gx * cell + rng.uniform(1, cell - 1), gy * cell + rng.uniform(1, cell - 1)))
    for y in range(h):
        for x in range(w):
            near = sorted(math.hypot(x - sx, y - sy) for sx, sy in seeds)[:2]
            if near[1] - near[0] > 2.2:
                c.blend(x, y, (146, 82, 34), 0.95)
                if near[1] - near[0] < 3.4:
                    c.add(x, y, -24)
    c.grain(rng, 6)
    if face not in ("up", "down"):
        c.vgrad(14, -22)
    c.bevel(14, -24)


def _stripe(c, base, w, h, face, rng):
    """Referee stripes."""
    c.noise(rng, 6, 5)
    for y in range(h):
        for x in range(w):
            if ((x + 1) // 5) % 2:
                c.blend(x, y, (30, 30, 38), 0.95)
    if face not in ("up", "down"):
        c.vgrad(10, -24)
    c.bevel(16, -26)


def _world(c, base, w, h, face, rng):
    """Ocean with green and sandy land, and faint map lines."""
    c.noise(rng, 5, 12)
    big = value_noise(rng, w, h, 11)
    fine = value_noise(rng, w, h, 4)
    for y in range(h):
        for x in range(w):
            v = big[y * w + x] + fine[y * w + x] * 0.45
            if v > 0.22:
                c.blend(x, y, (78, 164, 72), 0.96)
                if v > 0.62:
                    c.blend(x, y, (190, 170, 96), 0.75)
                c.add(x, y, rng.randint(-8, 8))
            elif v > 0.12:
                c.blend(x, y, (232, 214, 150), 0.8)
    for y in range(6, h, 12):
        for x in range(w):
            c.add(x, y, 26)
    for x in range(8, w, 16):
        for y in range(h):
            c.add(x, y, 20)
    if face not in ("up", "down"):
        c.vgrad(18, -30)
    c.bevel(18, -28)


def _rings(c, base, w, h, face, rng):
    """Wrinkled rings, for a trunk."""
    c.noise(rng, 4, 10)
    for y in range(h):
        for x in range(w):
            k = (y + (1 if (x // 3) % 2 else 0)) % 4
            c.add(x, y, -26 if k == 0 else 14 if k == 1 else 0)
    if face not in ("up", "down"):
        c.vgrad(8, -14)
    c.bevel(12, -22)


def _paper(c, base, w, h, face, rng):
    c.noise(rng, 6, 5)
    for y in range(3, h - 1, 3):
        for x in range(1, w - 1):
            c.blend(x, y, (120, 150, 210), 0.55)
    if w > 8:
        for y in range(h):
            c.blend(3, y, (214, 90, 90), 0.6)
    c.bevel(8, -30)


_STYLES = {"gloss": _gloss, "fur": _fur, "smooth": _smooth, "felt": _felt, "knit": _knit, "brassy": _brassy,
           "grain": _grain, "splat": _splat, "scale": _scale, "patch": _patch, "stripe": _stripe, "world": _world,
           "rings": _rings, "paper": _paper}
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
def blob(R, bone, centre, radius, mat, pinch=0.68):
    """A rounded lump: three crossed boxes whose corners are cut back."""
    cx, cy, cz = centre
    rx, ry, rz = radius
    for sx, sy, sz in ((rx, ry * pinch, rz * pinch), (rx * pinch, ry, rz * pinch), (rx * pinch, ry * pinch, rz)):
        R.box(bone, (cx - sx, cy - sy, cz - sz), (cx + sx, cy + sy, cz + sz), mat)
    k = (1 + pinch) / 2 * 0.99
    R.box(bone, (cx - rx * k * 0.93, cy - ry * k * 0.93, cz - rz * k * 0.93),
          (cx + rx * k * 0.93, cy + ry * k * 0.93, cz + rz * k * 0.93), mat)


def eye(R, bone, x, y, z, w=5.0, h=6.0, look=0.0, lid=None):
    """A round friendly eye facing front, its white's face at z."""
    R.box(bone, (x - w / 2, y - h / 2 + 0.8, z), (x + w / 2, y + h / 2 - 0.8, z + 2), "eye_white")
    R.box(bone, (x - w / 2 + 0.8, y - h / 2, z + 0.2), (x + w / 2 - 0.8, y + h / 2, z + 2.2), "eye_white")
    pw, ph = w * 0.52, h * 0.55
    R.box(bone, (x - pw / 2 + look, y - ph / 2 - 0.4, z - 0.7), (x + pw / 2 + look, y + ph / 2 - 0.4, z + 0.4),
          "pupil")
    R.box(bone, (x + look - pw / 2 + 0.3, y + ph / 2 - 1.7, z - 1.0), (x + look - pw / 2 + 1.5, y + ph / 2 - 0.5,
          z - 0.4), "white")
    if lid:
        R.box(bone, (x - w / 2 - 0.3, y + h / 2 - 1.2, z - 1.1), (x + w / 2 + 0.3, y + h / 2 + 0.6, z + 1), lid)


def star(R, bone, centre, size=4.0, mat="goldstar"):
    """A little five pointed star made of crossed bars."""
    cx, cy, cz = centre
    s = size
    R.box(bone, (cx - s, cy - s * 0.24, cz - 0.7), (cx + s, cy + s * 0.24, cz + 0.7), mat)
    R.box(bone, (cx - s * 0.24, cy - s, cz - 0.75), (cx + s * 0.24, cy + s, cz + 0.75), mat)
    R.box(bone, (cx - s * 0.55, cy - s * 0.55, cz - 0.8), (cx + s * 0.55, cy + s * 0.55, cz + 0.8), mat,
          rot=("z", 45))


def dizzy(R, height, radius=14.0, forward=0.0):
    """Stars that circle its head while it is stunned."""
    R.bone("dizzy", (0, height, forward), "root")
    for i in range(3):
        a = TAU * i / 3
        name = "dizzy_%d" % i
        x, z = math.sin(a) * radius, math.cos(a) * radius + forward
        R.bone(name, (x, height, z), "dizzy")
        star(R, name, (x, height, z), 3.6)


def circle_stars(anim, length=None):
    """Spins the dizzy stars once over an animation and keeps them shown."""
    length = length or anim.length
    n = 12
    for k in range(n + 1):
        t = length * k / n
        anim.key("dizzy", "rotation", t, (0, 360.0 * k / n, 0), "linear")
        anim.key("dizzy", "scale", t, (1, 1, 1), "linear")  # or hide_unused would blank them
        for i in range(3):
            bob = 1.0 + 0.25 * math.sin(TAU * (k / n * 2 + i / 3))
            anim.key("dizzy_%d" % i, "scale", t, (bob, bob, bob), "linear")


def pipe(R, name, parent, p0, p1, radius, mat, over=0.8):
    """A square bar from p0 to p1, on its own bone turned to point that way (parent must be unrotated)."""
    d = (p1[0] - p0[0], p1[1] - p0[1], p1[2] - p0[2])
    length = math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2])
    pitch, yaw = aim_down(d)
    R.bone(name, p0, parent, rotation=(pitch, yaw, 0))
    x, y, z = p0
    R.box(name, (x - radius, y - length - over, z - radius), (x + radius, y + over, z + radius), mat)
    return name


def pose_keys(anim, frames):
    seq(anim, frames)


def sway(anim, bone, amp, rate=1.0, phase=0.0, base=(0, 0, 0), channel="rotation"):
    wave(anim, bone, amp, rate=rate, phase=phase, base=base, channel=channel)
