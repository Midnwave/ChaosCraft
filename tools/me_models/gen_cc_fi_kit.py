#!/usr/bin/env python3
"""Ice, snow, fur and cold-light materials for the Freezing Ice boss models, plus a few shapes they share.

Not a model by itself: the gen_cc_fi_* generators import it.
"""

import math
import os
import sys

os.environ.setdefault("ME_OUT", "freezingice/me_attacks")
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import (SIDES, TAU, bob, finish, gait, hitbox_and_shadow, new_rig, octa,  # noqa: E402,F401
                         seq, side_box, wave)
import me_paint  # noqa: E402
from me_paint import Canvas  # noqa: E402

me_paint.MATERIALS.update({
    "fi_ice": ((142, 196, 236), "fi_ice", False),
    "fi_ice_deep": ((76, 130, 196), "fi_ice", False),
    "fi_ice_pale": ((198, 230, 250), "fi_ice", False),
    "fi_snow": ((232, 240, 248), "fi_snow", False),
    "fi_snow_shade": ((188, 204, 230), "fi_snow", False),
    "fi_brick": ((216, 230, 244), "fi_brick", False),
    "fi_brick_dark": ((166, 190, 222), "fi_brick", False),
    "fi_fur": ((220, 228, 240), "fi_fur", False),
    "fi_fur_dark": ((136, 154, 184), "fi_fur", False),
    "fi_fur_night": ((78, 92, 128), "fi_fur", False),
    "fi_skin": ((92, 142, 168), "hide", False),
    "fi_skin_dark": ((58, 96, 126), "hide", False),
    "fi_belly": ((174, 198, 206), "hide", False),
    "fi_feather": ((150, 180, 216), "feather", False),
    "fi_feather_dark": ((82, 108, 154), "feather", False),
    "fi_feather_white": ((214, 228, 244), "feather", False),
    "fi_shell": ((84, 130, 146), "carved", False),
    "fi_shell_dark": ((54, 84, 108), "carved", False),
    "fi_chitin": ((112, 170, 204), "chitin", False),
    "fi_chitin_dark": ((60, 96, 146), "chitin", False),
    "fi_chitin_pale": ((170, 214, 226), "chitin", False),
    "fi_stone": ((104, 112, 132), "stone", False),
    "fi_iron": ((74, 82, 102), "rivet", False),
    "fi_horn": ((212, 204, 188), "bone", False),
    "fi_leg": ((190, 160, 104), "bone", False),
    "fi_wing": ((176, 204, 236), "fi_wing", False),
    "fi_wing_dark": ((104, 126, 188), "fi_wing", False),
    "fi_membrane": ((116, 180, 224), "fi_membrane", False),
    "fi_membrane_deep": ((96, 112, 196), "fi_membrane", False),
    "fi_coal": ((46, 40, 50), "fi_coal", False),
    "fi_throat": ((164, 190, 200), "fi_coal", False),
    "fi_blue": ((86, 196, 255), "glow", True),
    "fi_teal": ((80, 240, 214), "glow", True),
    "fi_pink": ((236, 128, 255), "glow", True),
    "fi_green": ((124, 255, 140), "glow", True),
    "fi_white": ((214, 244, 255), "glow", True),
    "fi_warm": ((255, 168, 56), "glow", True),
})


def _line(c, x, y, dx, dy, length, colour, amount, rng):
    for _ in range(length):
        c.blend(int(x), int(y), colour, amount)
        x += dx + rng.uniform(-0.4, 0.4)
        y += dy + rng.uniform(-0.3, 0.3)


def _ice(c, base, w, h, face, rng):
    """Glassy ice: a lighter top, pale fracture lines, one bright streak and glints."""
    c.noise(rng, 7, 13)
    c.noise(rng, 3, 6)
    if face not in ("up", "down"):
        c.vgrad(24, -34)
    for _ in range(w * h // 190 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        _line(c, x, y, rng.choice((-1, 1)) * 0.8, 0.7, rng.randint(3, 4 + max(w, h) // 3), (236, 250, 255), 0.55, rng)
    start = rng.uniform(0.08, 0.5) * w
    for y in range(1, h - 1):
        x = int(start + y * 0.4)
        c.add(x, y, 40)
        c.add(x + 1, y, 20)
    for _ in range(w * h // 80 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        c.blend(x, y, (255, 255, 255), 0.8)
    c.bevel(48, -40)


def _snow(c, base, w, h, face, rng):
    """Soft packed snow with blue shade gathering underneath."""
    c.noise(rng, 6, 9)
    c.noise(rng, 2.5, 5)
    c.grain(rng, 3)
    if face not in ("up", "down"):
        for y in range(h):
            k = max(0.0, y / max(1, h - 1) - 0.45)
            for x in range(w):
                c.blend(x, y, (150, 172, 214), k * 0.8)
    for _ in range(w * h // 45 + 1):
        c.blend(rng.randrange(w), rng.randrange(h), (255, 255, 255), 0.9)
    c.bevel(12, -20)


def _brick(c, base, w, h, face, rng):
    """Cut blocks of snow, laid in courses."""
    c.noise(rng, 6, 10)
    c.grain(rng, 4)
    if face not in ("up", "down"):
        c.vgrad(10, -16)
    course = 8
    for row, y in enumerate(range(0, h, course)):
        for x in range(w):
            c.blend(x, y + course - 1, (124, 152, 204), 0.7)
            c.add(x, y, 20)
        shift = 6 if row % 2 else 0
        for x in range(shift + 3, w, 13):
            for k in range(course - 1):
                c.blend(x, y + k, (132, 160, 210), 0.65)
                c.add(x + 1, y + k, 14)
    c.bevel(14, -22)


def _fur(c, base, w, h, face, rng):
    """Shaggy strands, lighter at the tips."""
    c.noise(rng, 5, 13)
    if face not in ("up", "down"):
        c.vgrad(16, -26)
    for _ in range(w * h // 7 + 2):
        x, y = rng.randrange(w), rng.randrange(h)
        d = rng.choice((-30, -20, 20, 30))
        for k in range(rng.randint(2, 4)):
            c.add(x + (1 if k > 2 else 0), y + k, d)
    for x in range(w):
        if rng.random() < 0.5:
            c.add(x, h - 1, -28)
    c.bevel(8, -14)


def _wing(c, base, w, h, face, rng):
    """A moth's wing: veins fanning from the root, pale bands and powdery scales."""
    c.noise(rng, 7, 12)
    c.grain(rng, 6)
    for x in range(w):
        band = math.sin(x / max(1, w) * math.pi * 3.0)
        for y in range(h):
            c.add(x, y, int(16 * band))
    for i in range(6):
        ty = (i + 0.5) / 6 * h
        steps = max(w, 2)
        for k in range(steps):
            u = k / steps
            y = h / 2 + (ty - h / 2) * (u ** 0.8)
            c.blend(k, int(y), (64, 80, 140), 0.65)
            c.add(k, int(y) + 1, 16)
    for _ in range(w * h // 18 + 1):
        c.add(rng.randrange(w), rng.randrange(h), rng.choice((34, -26)))
    for x in range(w):
        for y in (0, h - 1):
            c.blend(x, y, (60, 70, 130), 0.75)
    for y in range(h):
        c.blend(w - 1, y, (60, 70, 130), 0.75)


def _membrane(c, base, w, h, face, rng):
    """The bell of a sky jelly: glowing ribs and a bright rim."""
    c.noise(rng, 6, 16)
    c.grain(rng, 3)
    if face not in ("up", "down"):
        for x in range(2, w, 6):
            for y in range(h):
                c.blend(x, y, (214, 248, 255), 0.55 * (0.35 + y / max(1, h)))
                c.add(x + 1, y, -18)
        c.vgrad(-12, 14)
    for _ in range(w * h // 60 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        c.blend(x, y, (228, 180, 255), 0.7)
        c.blend(x + 1, y, (228, 180, 255), 0.4)
    c.bevel(40, -20)


def _coal(c, base, w, h, face, rng):
    """Dark crust split by embers."""
    c.noise(rng, 5, 14)
    c.grain(rng, 7)
    for _ in range(w * h // 70 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        dx, dy = rng.choice(((1, 0.5), (-1, 0.6), (0.4, 1), (1, -0.5)))
        length = rng.randint(3, 8)
        _line(c, x, y + 1, dx, dy, length, (120, 30, 12), 0.8, rng)
        _line(c, x, y, dx, dy, length, (255, 142, 34), 0.9, rng)
    c.bevel(14, -22)


_STYLES = {"fi_ice": _ice, "fi_snow": _snow, "fi_brick": _brick, "fi_fur": _fur, "fi_wing": _wing,
           "fi_membrane": _membrane, "fi_coal": _coal}
_before = me_paint.paint


def _paint(mat, w, h, face, rng):
    base, style, _ = me_paint.MATERIALS[mat]
    if style not in _STYLES:
        return _before(mat, w, h, face, rng)
    c = Canvas(w, h, base)
    _STYLES[style](c, base, w, h, face, rng)
    return c


me_paint.paint = _paint


# ---------------------------------------------------------------------------
# shapes
# ---------------------------------------------------------------------------
def icicle(R, bone, x, top, z, length, width, mats=("fi_ice", "fi_ice_pale")):
    """Hangs from `top`: thick above, sharp below."""
    a, b = length * 0.42, length * 0.33
    for y1, y0, w, mat in ((top, top - a, width, mats[0]), (top - a, top - a - b, width * 0.64, mats[0]),
                           (top - a - b, top - length, width * 0.3, mats[1])):
        R.box(bone, (x - w / 2, y0, z - w / 2), (x + w / 2, y1, z + w / 2), mat)


def spike(R, bone, x, base, z, length, width, mats=("fi_ice", "fi_ice_pale"), rot=None):
    """Stands on `base`; rot = (axis, degrees) leans it about its foot."""
    a, b = length * 0.42, length * 0.33
    origin = (x, base, z)
    for y0, y1, w, mat in ((base, base + a, width, mats[0]), (base + a, base + a + b, width * 0.64, mats[0]),
                           (base + a + b, base + length, width * 0.3, mats[1])):
        R.box(bone, (x - w / 2, y0, z - w / 2), (x + w / 2, y1, z + w / 2), mat, rot=rot, origin=origin)


def run(R, visible, shots, centre, half, yaw=40, pitch=16):
    """Writes the model and its preview sheets."""
    finish(R, visible, shots, centre, half, yaw=yaw, pitch=pitch)
