#!/usr/bin/env python3
"""Shared parts of the Doom boss models: their painted materials and a few short helpers.

Import this first: it sets where the models are written (doom) before the rig kit loads.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "doom"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_paint  # noqa: E402
from me_paint import mix, value_noise  # noqa: E402
from me_jail_kit import (SIDES, TAU, bob, chain_link, finish, gait, hitbox_and_shadow, new_rig,  # noqa: E402,F401
                         octa, seq, side_box, wave)

# name: (base rgb, style, emissive)
me_paint.MATERIALS.update({
    "do_crust": ((58, 44, 42), "do_crust", False),
    "do_crust_dark": ((34, 26, 28), "do_crust", False),
    "do_basalt": ((66, 64, 70), "do_basalt", False),
    "do_scoria": ((112, 56, 42), "do_scoria", False),
    "do_scoria_dark": ((74, 36, 30), "do_scoria", False),
    "do_obsidian": ((30, 20, 44), "do_glass", False),
    "do_obsidian_edge": ((88, 62, 122), "do_glass", False),
    "do_fur": ((46, 38, 38), "do_fur", False),
    "do_fur_dark": ((28, 23, 25), "do_fur", False),
    "do_fur_pale": ((118, 96, 80), "do_fur", False),
    "do_char": ((52, 36, 30), "do_char", False),
    "do_char_dark": ((30, 22, 20), "do_char", False),
    "do_kiln": ((148, 74, 48), "do_brick", False),
    "do_kiln_dark": ((94, 48, 36), "do_brick", False),
    "do_beetle": ((34, 52, 40), "do_shine", False),
    "do_beetle_dark": ((20, 28, 26), "do_shine", False),
    "do_sulfur": ((188, 166, 36), "do_shine", False),
    "do_toad": ((104, 72, 44), "do_warts", False),
    "do_toad_dark": ((68, 46, 34), "do_warts", False),
    "do_belly": ((196, 142, 82), "do_scales", False),
    "do_scale": ((90, 32, 30), "do_scales", False),
    "do_scale_dark": ((52, 22, 26), "do_scales", False),
    "do_horn": ((188, 160, 128), "bone", False),
    "do_nose": ((168, 92, 86), "skin", False),
    "do_maw": ((122, 34, 30), "skin", False),
    "do_magma": ((255, 122, 22), "do_magma", True),
    "do_lava": ((255, 176, 40), "do_magma", True),
    "do_glow": ((255, 214, 90), "glow", True),
    "do_violet": ((186, 110, 255), "glow", True),
    "do_acid": ((196, 255, 64), "glow", True),
    "do_white": ((255, 244, 220), "glow", True),
})


def _sides(face):
    return face not in ("up", "down")


def _crust(c, base, w, h, face, rng):
    """Cooled lava: a black skin split by glowing cracks."""
    c.noise(rng, 6, 16)
    c.noise(rng, 2.5, 8)
    c.grain(rng, 6)
    if _sides(face):
        c.vgrad(14, -16)
    c.bevel(26, -34)
    for _ in range(w * h // 260 + (1 if w * h > 80 else 0)):
        x, y = rng.randrange(w), rng.randrange(h)
        dx = rng.choice((-1, 1))
        for _k in range(rng.randint(5, max(6, (w + h) // 3))):
            c.blend(x, y, (255, 128, 24), 0.92)
            c.blend(x, y - 1, (20, 8, 6), 0.55)
            c.blend(x, y + 1, (176, 48, 10), 0.55)
            if rng.random() < 0.16:
                c.blend(x, y, (255, 224, 120), 0.8)
            x += dx if rng.random() < 0.75 else 0
            y += rng.choice((-1, 0, 0, 1))


def _basalt(c, base, w, h, face, rng):
    """Columns of dark stone."""
    c.noise(rng, 4, 12)
    c.grain(rng, 6)
    if _sides(face):
        x = rng.randint(2, 5)
        while x < w - 1:
            for y in range(h):
                c.add(x, y, -30)
                c.add(x + 1, y, 22)
            x += rng.randint(4, 7)
        for _ in range(w // 6 + 1):
            y = rng.randrange(h)
            x = rng.randrange(w)
            for k in range(rng.randint(2, 5)):
                c.add(x + k, y, -28)
        c.vgrad(14, -20)
    c.bevel(28, -34)


def _scoria(c, base, w, h, face, rng):
    """Rock full of gas holes."""
    c.noise(rng, 5, 16)
    c.grain(rng, 8)
    if _sides(face):
        c.vgrad(14, -20)
    for _ in range(w * h // 26 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        for dx, dy, d in ((0, 0, -46), (1, 0, -40), (0, 1, -28), (1, 1, -18), (0, -1, -12), (1, 2, 26), (0, 2, 18)):
            c.add(x + dx, y + dy, d)
    c.bevel(24, -34)


def _glass(c, base, w, h, face, rng):
    """Volcanic glass: deep, with hard streaks of light."""
    c.noise(rng, 8, 10)
    c.grain(rng, 3)
    if _sides(face):
        c.vgrad(20, -18)
    for _ in range(w * h // 150 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        for k in range(rng.randint(4, 12)):
            c.add(x + k, y - k, 58 if k < 5 else 28)
            c.add(x + k + 1, y - k, 24)
    for _ in range(w * h // 90 + 1):
        c.blend(rng.randrange(w), rng.randrange(h), (170, 120, 230), 0.6)
    c.bevel(56, -30)


def _fur(c, base, w, h, face, rng):
    """Short coarse hair in tufts."""
    c.noise(rng, 5, 10)
    for _ in range(w * h // 5 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        d = rng.choice((-26, -16, 16, 24))
        for k in range(rng.randint(2, 4)):
            c.add(x + (k // 3), y + k, d * (1 - k * 0.2))
    if _sides(face):
        c.vgrad(14, -20)
        for x in range(w):
            if rng.random() < 0.45:
                c.add(x, h - 1, -34)
    c.bevel(10, -18)


def _char(c, base, w, h, face, rng):
    """Burnt bark with embers in its splits."""
    c.noise(rng, 4, 13)
    c.grain(rng, 6)
    if _sides(face):
        c.vgrad(10, -14)
    x = rng.randint(1, 3)
    while x < w:
        y = 0
        while y < h:
            run = rng.randint(3, 8)
            lit = rng.random() < 0.09
            for k in range(run):
                if lit:
                    c.blend(x, y + k, (255, 120, 26), 0.85)
                else:
                    c.add(x, y + k, -30)
                c.add(x + 1, y + k, 20)
            y += run + rng.randint(0, 2)
            x += rng.choice((-1, 0, 0, 1))
        x += rng.randint(3, 6)
    c.bevel(20, -30)


def _brick(c, base, w, h, face, rng):
    """Fired bricks, soot in the mortar."""
    c.noise(rng, 3, 10)
    c.grain(rng, 6)
    for row, y0 in enumerate(range(0, h + 6, 6)):
        shift = (row % 2) * 5
        for x0 in range(-shift, w, 10):
            tone = rng.randint(-18, 16)
            for y in range(y0 + 1, y0 + 6):
                for x in range(x0 + 1, x0 + 10):
                    c.add(x, y, tone + (18 if y == y0 + 1 else 0) - (14 if y == y0 + 5 else 0))
            for y in range(y0, y0 + 6):
                c.blend(x0, y, (44, 30, 28), 0.85)
        for x in range(w):
            c.blend(x, y0, (44, 30, 28), 0.85)
    if _sides(face):
        c.vgrad(10, -18)
    c.bevel(18, -30)


def _shine(c, base, w, h, face, rng):
    """Glossy shell plates, pitted."""
    c.noise(rng, 5, 12)
    c.grain(rng, 3)
    if _sides(face):
        c.vgrad(24, -28)
    streak = max(1, w // 5)
    for y in range(1, max(2, h * 2 // 3)):
        c.add(streak, y, 56)
        c.add(streak + 1, y, 30)
    for _ in range(w * h // 34 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        c.add(x, y, -34)
        c.add(x + 1, y + 1, 24)
    c.bevel(36, -40)


def _warts(c, base, w, h, face, rng):
    """Lumpy hide."""
    c.noise(rng, 6, 14)
    c.grain(rng, 5)
    if _sides(face):
        c.vgrad(14, -22)
    for _ in range(w * h // 34 + 1):
        cx, cy = rng.randrange(w), rng.randrange(h)
        r = rng.choice((1, 1, 2))
        for dy in range(-r, r + 1):
            for dx in range(-r, r + 1):
                if dx * dx + dy * dy <= r * r:
                    c.add(cx + dx, cy + dy, 26 - 14 * (dy + r))
        for dx in range(-r, r + 1):
            c.add(cx + dx, cy + r + 1, -30)
    c.bevel(14, -26)


def _scales(c, base, w, h, face, rng):
    """Rows of overlapping scales."""
    c.noise(rng, 5, 9)
    c.grain(rng, 4)
    for row, y0 in enumerate(range(-1, h + 3, 4)):
        for x0 in range(-(row % 2) * 3, w + 3, 6):
            for k in range(6):
                drop = 2 - abs(k - 2.5) * 0.8
                y = y0 + int(round(drop))
                c.add(x0 + k, y + 1, -30)
                c.add(x0 + k, y, 16)
            c.add(x0 + 2, y0, 18)
    if _sides(face):
        c.vgrad(14, -20)
    c.bevel(16, -28)


def _magma(c, base, w, h, face, rng):
    """Molten rock: bright, with dark skin floating on it."""
    hot = mix(base, (255, 248, 190), 0.6)
    n = value_noise(rng, w, h, 3.5)
    m = value_noise(rng, w, h, 6)
    for y in range(h):
        for x in range(w):
            i = y * w + x
            col = base
            if n[i] > 0.15:
                col = mix(base, hot, min(1, (n[i] - 0.15) * 2.2))
            if m[i] < -0.22:
                col = mix(col, (112, 26, 8), min(1, (-m[i] - 0.22) * 2.6))
            c.set(x, y, col)
    c.grain(rng, 8)


_STYLES = {"do_crust": _crust, "do_basalt": _basalt, "do_scoria": _scoria, "do_glass": _glass, "do_fur": _fur,
           "do_char": _char, "do_brick": _brick, "do_shine": _shine, "do_warts": _warts, "do_scales": _scales,
           "do_magma": _magma}
_previous = me_paint.paint


def _paint(mat, w, h, face, rng):
    base, style, _ = me_paint.MATERIALS[mat]
    if style not in _STYLES:
        return _previous(mat, w, h, face, rng)
    c = me_paint.Canvas(w, h, base)
    _STYLES[style](c, base, w, h, face, rng)
    return c


me_paint.paint = _paint


def hide(R, *bones):
    """Effect parts stay out of sight in every animation that does not size them itself."""
    for a in R.anims:
        for name in bones:
            if (name, "scale") not in a.channels:
                a.key(name, "scale", 0, (0, 0, 0), "step")


def legs_pose(names, **channels):
    """The same pose on several bones: legs_pose(["leg_a", "leg_b"], rot=(..), pos=(..))."""
    out = {}
    for name in names:
        if "rot" in channels:
            out[name] = channels["rot"]
        if "pos" in channels:
            out[name + "@p"] = channels["pos"]
        if "scale" in channels:
            out[name + "@s"] = channels["scale"]
    return out


def merge(*poses, **extra):
    """Poses laid over one another, the last one winning."""
    out = {}
    for pose in poses:
        out.update(pose)
    out.update(extra)
    return out


def wobble(t, length, rate, phase=0.0):
    return math.sin(TAU * (rate * t / length + phase))
