#!/usr/bin/env python3
"""Soft plush materials and small shapes shared by the Fluffy boss models (not a model itself).

A generator sets ME_OUT before importing this.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_jail_kit  # noqa: E402,F401  (adds its materials and painters)
import me_paint  # noqa: E402
from me_paint import mix, value_noise  # noqa: E402,F401
from me_jail_kit import TAU, seq, wave  # noqa: E402

# name: (base rgb, style, emissive)
me_paint.MATERIALS.update({
    "owl": ((142, 98, 64), "feather", False),
    "owl_dark": ((96, 66, 48), "feather", False),
    "owl_cream": ((236, 212, 170), "feather", False),
    "pk_blue": ((26, 104, 186), "feather", False),
    "pk_teal": ((22, 150, 142), "feather", False),
    "pk_green": ((56, 156, 86), "feather", False),
    "pk_gold": ((232, 184, 56), "gloss", False),
    "pk_navy": ((34, 38, 126), "gloss", False),
    "pk_skin": ((30, 92, 196), "gloss", False),
    "otter": ((134, 90, 58), "fur", False),
    "otter_dark": ((94, 62, 42), "fur", False),
    "cream": ((240, 222, 184), "fur", False),
    "coon": ((136, 130, 142), "fur", False),
    "coon_dark": ((76, 70, 84), "fur", False),
    "coon_black": ((36, 32, 44), "fur", False),
    "coon_white": ((236, 234, 236), "fur", False),
    "sloth": ((170, 134, 98), "fur", False),
    "sloth_dark": ((108, 80, 60), "fur", False),
    "sloth_face": ((234, 218, 188), "fur", False),
    "moss": ((110, 162, 78), "fur", False),
    "roo": ((206, 142, 86), "fur", False),
    "roo_dark": ((156, 102, 64), "fur", False),
    "roo_cream": ((244, 220, 178), "fur", False),
    "ham": ((236, 154, 66), "fur", False),
    "ham_dark": ((188, 108, 44), "fur", False),
    "ham_cream": ((250, 236, 206), "fur", False),
    "wool": ((244, 236, 222), "wool", False),
    "wool_shade": ((224, 210, 194), "wool", False),
    "fawn": ((212, 178, 140), "fur", False),
    "eye_white": ((246, 246, 240), "gloss", False),
    "pupil": ((30, 22, 36), "gloss", False),
    "nose": ((52, 32, 40), "gloss", False),
    "pink": ((246, 140, 168), "gloss", False),
    "rose": ((214, 76, 112), "gloss", False),
    "red": ((214, 48, 50), "gloss", False),
    "orange": ((240, 136, 36), "gloss", False),
    "yellow": ((250, 204, 44), "gloss", False),
    "mint": ((110, 214, 170), "gloss", False),
    "sky": ((92, 180, 236), "gloss", False),
    "blue": ((50, 100, 210), "gloss", False),
    "purple": ((146, 84, 200), "gloss", False),
    "tooth": ((250, 246, 228), "gloss", False),
    "claw": ((232, 222, 196), "gloss", False),
    "mouth": ((124, 34, 52), "felt", False),
    "tongue": ((232, 92, 116), "felt", False),
    "red_felt": ((188, 38, 52), "felt", False),
    "navy_felt": ((42, 52, 112), "felt", False),
    "white_felt": ((238, 234, 226), "felt", False),
    "black_felt": ((38, 34, 46), "felt", False),
    "teal_felt": ((46, 150, 150), "felt", False),
    "purple_felt": ((110, 70, 160), "felt", False),
    "shell": ((240, 208, 196), "shell", False),
    "shell_in": ((250, 232, 236), "shell", False),
    "shell_dark": ((206, 160, 158), "shell", False),
    "burlap": ((174, 132, 80), "burlap", False),
    "burlap_dark": ((128, 94, 58), "burlap", False),
    "cookie": ((204, 146, 82), "crumb", False),
    "choc": ((88, 54, 40), "crumb", False),
    "pebble": ((160, 160, 174), "gloss", False),
    "pebble_dark": ((112, 112, 128), "gloss", False),
    "goldstar": ((255, 214, 64), "glow", True),
    "lamp_aqua": ((110, 244, 228), "glow", True),
    "lamp_pink": ((255, 120, 200), "glow", True),
    "lamp_white": ((244, 250, 255), "glow", True),
    "lamp_amber": ((255, 170, 40), "glow", True),
})


def _fur(c, base, w, h, face, rng):
    """Short soft strands, darker toward the bottom."""
    c.noise(rng, 5, 10)
    for _ in range(w * h // 5 + 2):
        x, y = rng.randrange(w), rng.randrange(h)
        d = rng.choice((-24, -14, 18, 28))
        lean = rng.choice((-1, 0, 0, 1))
        for k in range(rng.randint(2, 4)):
            c.add(x + (lean if k > 1 else 0), y + k, d)
    if face not in ("up", "down"):
        c.vgrad(16, -22)
    elif face == "down":
        c.vgrad(-20, -30)
    c.bevel(9, -16)


def _wool(c, base, w, h, face, rng):
    """Tight little curls."""
    c.noise(rng, 6, 7)
    for row, y0 in enumerate(range(0, h + 4, 4)):
        for x0 in range(-(row % 2) * 2, w + 4, 4):
            x, y = x0 + rng.randint(-1, 1), y0 + rng.randint(-1, 1)
            for dx, dy, d in ((0, 0, 20), (1, 0, 16), (-1, 1, 10), (2, 1, -10), (-1, 2, -18), (0, 3, -26),
                              (1, 3, -22), (2, 2, -16)):
                c.add(x + dx, y + dy, d)
    if face not in ("up", "down"):
        c.vgrad(10, -22)
    elif face == "down":
        c.vgrad(-20, -30)
    c.bevel(8, -14)


def _gloss(c, base, w, h, face, rng):
    """Shiny button or painted toy with a bright streak."""
    c.noise(rng, 6, 5)
    if face not in ("up", "down"):
        c.vgrad(18, -26)
    elif face == "down":
        c.vgrad(-24, -32)
    if w >= 4 and h >= 4:
        x = max(1, w // 5)
        for y in range(1, max(2, h // 2)):
            c.add(x, y, 44)
            c.add(x + 1, y, 22)
    c.bevel(22, -30)


def _felt(c, base, w, h, face, rng):
    """Woven cloth with a fleck."""
    c.noise(rng, 6, 7)
    for y in range(h):
        for x in range(w):
            c.add(x, y, 5 if (x + y) % 2 == 0 else -5)
    if face not in ("up", "down"):
        c.vgrad(12, -18)
    c.bevel(14, -22)


def _shell(c, base, w, h, face, rng):
    """Ribs fanning out from the hinge at the bottom."""
    c.noise(rng, 5, 8)
    for y in range(h):
        for x in range(w):
            a = math.atan2(x - w / 2 + 0.5, h - y + 1.5)
            r = math.sin(a * 11)
            c.add(x, y, int(22 * r))
    for y in range(2, h, 5):
        for x in range(w):
            c.add(x, y + int(abs(x - w / 2) * 0.2), -14)
    c.bevel(24, -30)


def _burlap(c, base, w, h, face, rng):
    c.noise(rng, 6, 12)
    for y in range(h):
        for x in range(w):
            c.add(x, y, (14 if x % 3 == 0 else -6) + (-18 if y % 3 == 0 else 6))
    c.grain(rng, 8)
    if face not in ("up", "down"):
        c.vgrad(12, -22)
    c.bevel(14, -28)


def _crumb(c, base, w, h, face, rng):
    c.noise(rng, 4, 12)
    c.grain(rng, 7)
    for _ in range(w * h // 18 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        c.add(x, y, -38)
        c.add(x, y - 1, 24)
    c.bevel(20, -28)


_STYLES = {"fur": _fur, "wool": _wool, "gloss": _gloss, "felt": _felt, "shell": _shell, "burlap": _burlap,
           "crumb": _crumb}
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
def blob(R, bone, centre, radius, mat, pinch=0.66):
    """A rounded lump: three crossed boxes and a core, so the corners are cut back."""
    cx, cy, cz = centre
    rx, ry, rz = radius
    for sx, sy, sz in ((rx, ry * pinch, rz * pinch), (rx * pinch, ry, rz * pinch), (rx * pinch, ry * pinch, rz)):
        R.box(bone, (cx - sx, cy - sy, cz - sz), (cx + sx, cy + sy, cz + sz), mat)
    k = (1 + pinch) / 2 * 0.985
    R.box(bone, (cx - rx * k * 0.93, cy - ry * k * 0.93, cz - rz * k * 0.93),
          (cx + rx * k * 0.93, cy + ry * k * 0.93, cz + rz * k * 0.93), mat)


def puff(R, bone, centre, r, mat="wool", shade="wool_shade"):
    """A pom-pom: a lump with little tufts sticking out of it."""
    cx, cy, cz = centre
    blob(R, bone, centre, (r, r, r), mat)
    t = r * 0.46
    for i, (dx, dy, dz) in enumerate(((0.78, 0.5, 0.1), (-0.78, 0.45, -0.1), (0.1, 0.86, 0.3), (-0.3, 0.6, -0.7),
                                      (0.35, -0.3, -0.82), (-0.2, 0.2, 0.86))):
        R.cbox(bone, (cx + dx * r, cy + dy * r, cz + dz * r), (t, t, t), mat if i % 2 else shade,
               rot=("y", 45) if i % 2 else ("x", 45))


def eye(R, bone, x, y, z, w=5.0, h=6.0, iris=None, look=0.0, lid=None, down=0.4):
    """A round friendly eye facing front, its white's face at z."""
    R.box(bone, (x - w / 2, y - h / 2 + 0.8, z), (x + w / 2, y + h / 2 - 0.8, z + 2), "eye_white")
    R.box(bone, (x - w / 2 + 0.8, y - h / 2, z + 0.2), (x + w / 2 - 0.8, y + h / 2, z + 2.2), "eye_white")
    pw, ph = w * 0.56, h * 0.6
    if iris:
        R.box(bone, (x - pw / 2 - 0.4 + look, y - ph / 2 - 0.4 - down, z - 0.5),
              (x + pw / 2 + 0.4 + look, y + ph / 2 + 0.4 - down, z + 0.4), iris)
        pw, ph = pw * 0.58, ph * 0.62
    R.box(bone, (x - pw / 2 + look, y - ph / 2 - down, z - 0.8), (x + pw / 2 + look, y + ph / 2 - down, z + 0.3),
          "pupil")
    R.box(bone, (x + look - pw / 2 + 0.2, y + ph / 2 - down - 1.3, z - 1.1),
          (x + look - pw / 2 + 1.4, y + ph / 2 - down - 0.1, z - 0.6), "lamp_white")
    if lid:
        R.box(bone, (x - w / 2 - 0.3, y + h / 2 - 1.3, z - 1.3), (x + w / 2 + 0.3, y + h / 2 + 0.5, z + 1), lid)


def star(R, bone, centre, size=4.0, mat="goldstar"):
    cx, cy, cz = centre
    s = size
    R.box(bone, (cx - s, cy - s * 0.24, cz - 0.7), (cx + s, cy + s * 0.24, cz + 0.7), mat)
    R.box(bone, (cx - s * 0.24, cy - s, cz - 0.75), (cx + s * 0.24, cy + s, cz + 0.75), mat)
    R.box(bone, (cx - s * 0.55, cy - s * 0.55, cz - 0.8), (cx + s * 0.55, cy + s * 0.55, cz + 0.8), mat,
          rot=("z", 45))


def dizzy(R, height, radius=14.0, forward=0.0, size=3.6):
    """Stars that circle its head while it is stunned."""
    R.bone("dizzy", (0, height, forward), "root")
    for i in range(3):
        a = TAU * i / 3
        name = "dizzy_%d" % i
        x, z = math.sin(a) * radius, math.cos(a) * radius + forward
        R.bone(name, (x, height, z), "dizzy")
        star(R, name, (x, height, z), size)


def circle_stars(anim):
    """Spins the dizzy stars over an animation and keeps them shown."""
    n = 16
    for k in range(n + 1):
        t = anim.length * k / n
        anim.key("dizzy", "rotation", t, (0, 360.0 * k / n, 0), "linear")
        anim.key("dizzy", "scale", t, (1, 1, 1), "linear")   # or hide_unused would blank them
        for i in range(3):
            bob = 1.0 + 0.3 * math.sin(TAU * (k / n * 2 + i / 3))
            anim.key("dizzy_%d" % i, "scale", t, (bob, bob, bob), "linear")


def sway(anim, bone, amp, rate=1.0, phase=0.0, base=(0, 0, 0), channel="rotation"):
    wave(anim, bone, amp, rate=rate, phase=phase, base=base, channel=channel)


def pulse(anim, bone, amount, rate=1.0, phase=0.0, base=(1.0, 1.0, 1.0)):
    """Breathing: the bone swells and shrinks."""
    wave(anim, bone, amount, rate=rate, phase=phase, base=base, channel="scale")


def spin(anim, bone, turns, t0=0.0, t1=None, axis=0, start=0.0):
    """Turns a bone about one axis at a steady rate."""
    t1 = anim.length if t1 is None else t1

    def fn(t):
        v = [0.0, 0.0, 0.0]
        v[axis] = start + 360.0 * turns * (t - t0) / max(1e-6, t1 - t0)
        return tuple(v)
    anim.bake(bone, "rotation", fn, t0=t0, t1=t1, dt=0.05)


def frames(anim, pairs, interp="catmullrom"):
    seq(anim, pairs, interp)
