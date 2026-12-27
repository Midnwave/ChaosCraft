#!/usr/bin/env python3
"""Shared parts of the Devil's Dream boss models: their painted materials and a few short helpers.

Import this first: it sets where the models are written (devilsdream) before the rig kit loads.
Run a generator with --sheet to also get every animation on one contact sheet.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "devilsdream"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_paint  # noqa: E402
from me_paint import mix, shade, value_noise  # noqa: E402,F401
from me_jail_kit import (SIDES, TAU, bob, chain_link, finish, gait, hitbox_and_shadow, new_rig,  # noqa: E402,F401
                         octa, seq, side_box, wave)
import me_preview  # noqa: E402

# name: (base rgb, style, emissive)
me_paint.MATERIALS.update({
    "dd_wood": ((104, 46, 48), "dd_wood", False),
    "dd_wood_dark": ((62, 28, 38), "dd_wood", False),
    "dd_panel": ((132, 62, 54), "dd_panel", False),
    "dd_void": ((24, 12, 40), "dd_void", False),
    "dd_ivory": ((228, 218, 190), "bone", False),
    "dd_gum": ((128, 40, 60), "skin", False),
    "dd_brass": ((190, 148, 62), "brass", False),
    "dd_steel": ((132, 138, 156), "plate", False),
    "dd_steel_dark": ((70, 74, 92), "plate", False),
    "dd_hide": ((74, 62, 118), "dd_hide", False),
    "dd_hide_dark": ((42, 34, 72), "dd_hide", False),
    "dd_stripe": ((170, 150, 206), "dd_hide", False),
    "dd_belly": ((140, 116, 170), "dd_cloth", False),
    "dd_coat": ((58, 34, 52), "dd_cloth", False),
    "dd_coat_dark": ((36, 22, 36), "dd_cloth", False),
    "dd_apron": ((126, 92, 66), "leather", False),
    "dd_sack": ((150, 124, 88), "dd_sack", False),
    "dd_pale": ((190, 180, 188), "skin", False),
    "dd_pale_dark": ((146, 134, 152), "skin", False),
    "dd_uniform": ((112, 26, 40), "dd_cloth", False),
    "dd_uniform_dark": ((72, 16, 30), "dd_cloth", False),
    "dd_piping": ((214, 172, 66), "brass", False),
    "dd_owl": ((100, 74, 110), "dd_feather", False),
    "dd_owl_dark": ((58, 40, 72), "dd_feather", False),
    "dd_owl_pale": ((188, 166, 150), "dd_feather", False),
    "dd_ticking": ((198, 190, 172), "dd_ticking", False),
    "dd_linen": ((228, 222, 214), "dd_linen", False),
    "dd_linen_dark": ((178, 170, 176), "dd_linen", False),
    "dd_quilt": ((120, 60, 100), "dd_quilt", False),
    "dd_wax": ((222, 204, 164), "dd_wax", False),
    "dd_stagbone": ((168, 152, 132), "bone", False),
    "dd_stag": ((66, 46, 56), "dd_fur", False),
    "dd_stag_dark": ((40, 28, 38), "dd_fur", False),
    "dd_gown": ((128, 146, 200), "dd_gown", False),
    "dd_gown_dark": ((84, 98, 150), "dd_gown", False),
    "dd_skin": ((206, 164, 150), "skin", False),
    "dd_skin_dark": ((160, 118, 116), "skin", False),
    "dd_hair": ((68, 52, 50), "dd_fur", False),
    "dd_red": ((255, 58, 84), "glow", True),
    "dd_dream": ((190, 116, 255), "glow", True),
    "dd_moon": ((214, 232, 255), "glow", True),
    "dd_gold": ((255, 196, 72), "glow", True),
    "dd_mint": ((110, 255, 196), "glow", True),
})


def _sides(face):
    return face not in ("up", "down")


def _wood(c, base, w, h, face, rng):
    """Old mahogany: long grain, knots, a waxed sheen."""
    upright = h >= w
    across, along = (w, h) if upright else (h, w)
    n = value_noise(rng, across, along, 4)
    for a in range(across):
        line = rng.uniform(-13, 11)
        for b in range(along):
            x, y = (a, b) if upright else (b, a)
            c.add(x, y, line + n[b * across + a] * 11 + rng.randint(-4, 4))
    for _ in range(w * h // 200):
        x, y = rng.randrange(w), rng.randrange(h)
        for dx, dy, d in ((0, 0, -40), (1, 0, -28), (0, 1, -28), (-1, 0, -18), (0, -1, -18), (1, 1, 16)):
            c.add(x + dx, y + dy, d)
    if _sides(face):
        c.vgrad(14, -18)
    for y in range(1, max(2, h // 2)):
        c.add(max(1, w // 5), y, 26)
    c.bevel(24, -34)


def _panel(c, base, w, h, face, rng):
    """A raised panel with a moulding round it and a carved diamond."""
    _wood(c, base, w, h, face, rng)
    if w < 10 or h < 10:
        return
    for x in range(2, w - 2):
        c.add(x, 2, -44)
        c.add(x, 3, 30)
        c.add(x, h - 4, 30)
        c.add(x, h - 3, -44)
    for y in range(3, h - 3):
        c.add(2, y, -44)
        c.add(3, y, 30)
        c.add(w - 4, y, 30)
        c.add(w - 3, y, -44)
    cx, cy, r = w // 2, h // 2, max(2, min(w, h) // 5)
    for k in range(r + 1):
        for x, y in ((cx - r + k, cy - k), (cx + k, cy - r + k), (cx + r - k, cy + k), (cx - k, cy + r - k)):
            c.add(x, y, -40)
            c.add(x, y + 1, 26)


def _void(c, base, w, h, face, rng):
    """The dark inside: deep violet with the faintest stars."""
    c.noise(rng, 6, 9)
    c.noise(rng, 3, 5)
    for _ in range(w * h // 70 + 1):
        c.blend(rng.randrange(w), rng.randrange(h), (150, 110, 220), rng.choice((0.35, 0.6, 0.85)))
    if _sides(face):
        c.vgrad(12, -12)


def _hide(c, base, w, h, face, rng):
    """Soft short velvet hide with creases."""
    c.noise(rng, 6, 12)
    c.noise(rng, 2.5, 6)
    c.grain(rng, 4)
    for _ in range(w * h // 60 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        for k in range(rng.randint(3, 8)):
            c.add(x + k, y + int(round(math.sin(k * 0.7))), -18)
            c.add(x + k, y + int(round(math.sin(k * 0.7))) + 1, 12)
    if _sides(face):
        c.vgrad(22, -26)
    c.bevel(16, -26)


def _cloth(c, base, w, h, face, rng):
    """Heavy cloth: weave, folds and stitching along the hem."""
    c.noise(rng, 6, 9)
    for y in range(h):
        for x in range(w):
            c.add(x, y, 6 if (x + y) % 2 == 0 else -5)
    if _sides(face) and w > 5:
        x = rng.randint(1, 4)
        while x < w:
            top = rng.randrange(max(1, h // 2))
            for y in range(top, h):
                c.add(x, y, -18)
                c.add(x + 1, y, 13)
            x += rng.randint(5, 9)
        c.vgrad(12, -20)
        if h >= 9:
            for x in range(1, w - 1):
                if x % 3:
                    c.add(x, h - 3, 34)
    c.bevel(12, -24)


def _sack(c, base, w, h, face, rng):
    """Coarse sacking with patches."""
    c.noise(rng, 5, 12)
    for y in range(h):
        for x in range(w):
            c.add(x, y, (16 if x % 3 == 0 else -4) + (-16 if y % 3 == 0 else 2))
    if w >= 10 and h >= 10:
        px, py = rng.randrange(1, w - 8), rng.randrange(1, h - 8)
        for y in range(py, py + 7):
            for x in range(px, px + 7):
                c.add(x, y, -22 if x in (px, px + 6) or y in (py, py + 6) else -10)
        for x in range(px, px + 8, 2):
            c.add(x, py - 1, 40)
            c.add(x, py + 7, 40)
    if _sides(face):
        c.vgrad(14, -22)
    c.bevel(18, -30)


def _feather(c, base, w, h, face, rng):
    """Rows of overlapping feathers."""
    c.noise(rng, 5, 9)
    for row, y0 in enumerate(range(-2, h, 5)):
        for x0 in range(-(row % 2) * 3, w, 6):
            for k in range(6):
                drop = 3 - abs(k - 3)
                c.add(x0 + k, y0 + drop + 2, -30)
                c.add(x0 + k, y0 + drop + 1, 8)
                c.add(x0 + k, y0 + drop, 22 if k == 3 else 2)
            for d in range(4):
                c.add(x0 + 3, y0 + d, 22)
    if _sides(face):
        c.vgrad(14, -18)
    c.bevel(12, -24)


def _ticking(c, base, w, h, face, rng):
    """Striped mattress cloth, buttoned and stained."""
    c.noise(rng, 7, 10)
    c.grain(rng, 4)
    for x in range(w):
        if x % 7 in (2, 3):
            for y in range(h):
                c.blend(x, y, (70, 86, 142), 0.75)
        elif x % 7 == 5:
            for y in range(h):
                c.blend(x, y, (150, 74, 80), 0.6)
    for _ in range(w * h // 240 + 1):
        cx, cy = rng.randrange(w), rng.randrange(h)
        r = rng.randint(2, 4)
        for dy in range(-r, r + 1):
            for dx in range(-r, r + 1):
                if dx * dx + dy * dy <= r * r and rng.random() < 0.7:
                    c.blend(cx + dx, cy + dy, (132, 100, 62), 0.3)
    if w >= 12 and h >= 8:
        for x in range(5, w - 3, 10):
            y = h // 2
            for dx, dy, d in ((0, 0, -60), (1, 0, -40), (0, 1, -40), (1, 1, -20), (-1, 0, -20), (0, -1, 24)):
                c.add(x + dx, y + dy, d)
    if _sides(face):
        c.vgrad(12, -22)
    c.bevel(20, -34)


def _linen(c, base, w, h, face, rng):
    """Rumpled linen: soft creases."""
    c.noise(rng, 8, 12)
    c.noise(rng, 3, 5)
    for _ in range((w + h) // 6 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        dx, dy = rng.choice(((1, 1), (1, -1), (1, 0), (2, 1)))
        for k in range(rng.randint(4, 14)):
            c.add(x + k * dx, y + k * dy, -20)
            c.add(x + k * dx, y + k * dy - 1, 14)
    if _sides(face):
        c.vgrad(10, -24)
    c.bevel(14, -30)


def _quilt(c, base, w, h, face, rng):
    """Patchwork with running stitches."""
    colours = ((122, 56, 98), (70, 70, 128), (150, 98, 66), (74, 104, 100), (112, 44, 62), (160, 138, 96))
    size = 9
    patch = {}
    for y in range(h):
        for x in range(w):
            key = (x // size, y // size)
            if key not in patch:
                patch[key] = rng.choice(colours)
            c.set(x, y, patch[key])
    c.grain(rng, 7)
    c.noise(rng, 4, 8)
    for y in range(h):
        for x in range(w):
            if x % size == 0 or y % size == 0:
                c.add(x, y, -34)
            elif (x % size == 1 and y % 3 != 0) or (y % size == 1 and x % 3 != 0):
                c.blend(x, y, (232, 214, 170), 0.6)
    if _sides(face):
        c.vgrad(14, -22)
    c.bevel(16, -30)


def _wax(c, base, w, h, face, rng):
    """Candle wax with long drips."""
    c.noise(rng, 5, 10)
    c.grain(rng, 3)
    if _sides(face):
        c.vgrad(16, -22)
        x = rng.randint(0, 2)
        while x < w:
            length = rng.randint(2, max(3, h * 2 // 3))
            for y in range(length):
                c.add(x, y, 28)
                c.add(x + 1, y, -20)
            c.add(x, length, 40)
            c.add(x, length + 1, -30)
            x += rng.randint(3, 6)
    c.bevel(24, -28)


def _fur(c, base, w, h, face, rng):
    """Short matted hair."""
    c.noise(rng, 5, 10)
    for _ in range(w * h // 5 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        d = rng.choice((-24, -14, 14, 22))
        for k in range(rng.randint(2, 4)):
            c.add(x + (k // 3), y + k, d * (1 - k * 0.2))
    if _sides(face):
        c.vgrad(14, -20)
    c.bevel(10, -18)


def _gown(c, base, w, h, face, rng):
    """Faded nightgown: pinstripes and little stars."""
    _cloth(c, base, w, h, face, rng)
    for x in range(2, w, 6):
        for y in range(h):
            c.add(x, y, 22)
    for _ in range(w * h // 130 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            c.blend(x + dx, y + dy, (255, 236, 160), 0.85 if (dx, dy) == (0, 0) else 0.55)


_STYLES = {"dd_wood": _wood, "dd_panel": _panel, "dd_void": _void, "dd_hide": _hide, "dd_cloth": _cloth,
           "dd_sack": _sack, "dd_feather": _feather, "dd_ticking": _ticking, "dd_linen": _linen,
           "dd_quilt": _quilt, "dd_wax": _wax, "dd_fur": _fur, "dd_gown": _gown}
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
# posing
# ---------------------------------------------------------------------------
def merge(*poses, **extra):
    """Poses laid over one another, the last one winning."""
    out = {}
    for pose in poses:
        out.update(pose)
    out.update(extra)
    return out


def both(name, rx=0.0, ry=0.0, rz=0.0, suffix=""):
    """The same turn on a right and left bone, mirrored."""
    return {name + "_r" + suffix: (rx, ry, rz), name + "_l" + suffix: (rx, -ry, -rz)}


def shake(t0, t1, step, pose_a, pose_b):
    """Frames that flick between two poses, for rattling and trembling."""
    out = []
    i = 0
    t = t0
    while t <= t1 + 1e-6:
        out.append((round(t, 3), pose_a if i % 2 == 0 else pose_b))
        t += step
        i += 1
    return out


def done(R, visible_box, shots, centre, half, yaw=35, pitch=12):
    """Writes the model and its preview sheets; --sheet also puts every animation on one page."""
    args = sys.argv[1:]
    finish(R, visible_box, shots, centre, half, args=[a for a in args if a != "--sheet"], yaw=yaw, pitch=pitch)
    if "--sheet" in args:
        model, _ = me_preview.load(R.name)
        size = 230
        columns = max(len(ts) for ts in shots.values())
        cells = []
        for name, ts in shots.items():
            row = [(me_preview.render(model, name, t, yaw, pitch, size, centre, half * 1.14),
                    "%s %.2f" % (name, t)) for t in ts]
            blank = [me_preview.BG] * (size * size)
            row += [(blank, "") for _ in range(columns - len(row))]
            cells += row
        me_preview.sheet(os.path.join(me_preview.PREVIEW_DIR, R.name + "_all.png"), cells, columns, size)
