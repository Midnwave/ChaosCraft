#!/usr/bin/env python3
"""Shared by the fifteen gen_cc_* "warren" boss generators: more painted materials, chain links that
run any way, a collapse-and-rise helper and a one-picture overview sheet. Not a model by itself.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_paint  # noqa: E402
from me_jail_kit import (SIDES, TAU, chain_link, finish, gait, hitbox_and_shadow, new_rig, octa,  # noqa: E402,F401
                         polar, seq, side_box, wave, bob)
import me_preview  # noqa: E402
from me_rig import PREVIEW_DIR  # noqa: E402

me_paint.MATERIALS.update({
    "fur": ((104, 84, 72), "fur", False),
    "fur_dark": ((66, 52, 50), "fur", False),
    "fur_grey": ((118, 108, 112), "fur", False),
    "moth": ((168, 118, 74), "fur", False),
    "moth_dark": ((104, 68, 52), "fur", False),
    "cream": ((214, 190, 150), "fur", False),
    "pink": ((204, 128, 126), "skin", False),
    "mail": ((126, 122, 128), "mail", False),
    "mail_rust": ((150, 94, 56), "mail", False),
    "shell": ((110, 92, 76), "shell", False),
    "shell_dark": ((74, 60, 54), "shell", False),
    "red_iron": ((170, 40, 40), "crane", False),
    "white_iron": ((216, 216, 224), "crane", False),
    "lode": ((52, 48, 68), "carved", False),
    "lode_dark": ((34, 30, 46), "carved", False),
    "flag": ((118, 112, 104), "carved", False),
    "flag_dark": ((76, 72, 70), "carved", False),
    "slime": ((126, 158, 96), "flesh", False),
    "slime_dark": ((84, 110, 72), "flesh", False),
    "gullet": ((104, 22, 36), "flesh", False),
    "salt": ((232, 232, 238), "barnacle", False),
    "stripes": ((196, 190, 176), "stripes", False),
    "rag": ((92, 80, 66), "cloth", False),
    "rag_red": ((128, 42, 36), "cloth", False),
    "robe_ash": ((86, 80, 90), "oil", False),
    "robe_black": ((34, 28, 40), "oil", False),
    "mantis": ((88, 118, 70), "chitin", False),
    "mantis_dark": ((50, 68, 48), "chitin", False),
    "mantis_pale": ((158, 170, 108), "chitin", False),
    "scorp": ((58, 54, 66), "chitin", False),
    "scorp_red": ((138, 46, 36), "chitin", False),
    "tooth": ((226, 214, 184), "bone", False),
    "hot": ((255, 118, 28), "glow", True),
    "gullet_glow": ((255, 70, 40), "glow", True),
    "poison": ((150, 255, 70), "glow", True),
    "magnet": ((90, 220, 255), "glow", True),
    "spirit": ((196, 170, 255), "glow", True),
    "lamp": ((255, 216, 110), "glow", True),
})


def _fur(c, base, w, h, face, rng):
    """Short, clumped hair lying downward."""
    c.noise(rng, 5, 16)
    c.grain(rng, 6)
    for _ in range(w * h // 7 + 2):
        x, y = rng.randrange(w), rng.randrange(h)
        d = rng.choice((-30, -20, 18, 28))
        for k in range(rng.randint(2, 4)):
            c.add(x + (k // 3), y + k, d)
    if face not in ("up", "down"):
        c.vgrad(16, -26)
    c.bevel(10, -20)


def _mail(c, base, w, h, face, rng):
    """Rows of little interlocking rings."""
    c.noise(rng, 6, 10)
    for row, y0 in enumerate(range(0, h + 3, 3)):
        for x0 in range((row % 2) * 2, w + 4, 4):
            for dx, dy, d in ((0, 0, 30), (1, 0, 34), (-1, 1, 14), (2, 1, -12), (0, 2, -34), (1, 2, -36),
                              (0, 1, -46), (1, 1, -46)):
                c.add(x0 + dx, y0 + dy, d)
    if face not in ("up", "down"):
        c.vgrad(12, -20)
    c.rust(rng, 0.12)
    c.bevel(20, -28)


def _shell(c, base, w, h, face, rng):
    """Layered horn with growth ridges."""
    c.noise(rng, 6, 14)
    c.grain(rng, 5)
    cx, cy = w / 2.0, h / 2.0
    for y in range(h):
        for x in range(w):
            d = math.hypot(x - cx, (y - cy) * 1.15)
            band = int(d) % 6
            if band == 0:
                c.add(x, y, -34)
            elif band == 1:
                c.add(x, y, 22)
    c.cracks(rng, w * h // 300 + 1)
    c.bevel(26, -36)


def _stripes(c, base, w, h, face, rng):
    """Convict's cloth: broad dark bands, stained."""
    c.noise(rng, 5, 10)
    for y in range(h):
        for x in range(w):
            if (y // 4) % 2:
                c.blend(x, y, (44, 40, 46), 0.88)
            c.add(x, y, 6 if (x + y) % 2 == 0 else -5)
    for _ in range(w * h // 80 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1), (2, 1)):
            c.blend(x + dx, y + dy, (84, 60, 40), 0.35)
    if face not in ("up", "down"):
        c.vgrad(10, -20)
    c.bevel(12, -22)


_STYLES = {"fur": _fur, "mail": _mail, "shell": _shell, "stripes": _stripes}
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
# building
# ---------------------------------------------------------------------------
def link(R, bone, c, axis, flat, mat, length=7.0, width=5.0, thick=1.6):
    """One oval chain link centred on c. axis is the way the chain runs; flat is the axis the link is
    thin along (so alternate it down a chain)."""
    a = "xyz".index(axis)
    t = "xyz".index(flat)
    b = 3 - a - t

    def box(da0, da1, db0, db1):
        lo, hi = [0, 0, 0], [0, 0, 0]
        lo[a], hi[a] = c[a] + da0, c[a] + da1
        lo[b], hi[b] = c[b] + db0, c[b] + db1
        lo[t], hi[t] = c[t] - thick / 2, c[t] + thick / 2
        R.box(bone, tuple(lo), tuple(hi), mat)

    h, w = length / 2, width / 2
    box(-h + thick, h - thick, -w, -w + thick)
    box(-h + thick, h - thick, w - thick, w)
    box(h - thick, h, -w + thick / 2, w - thick / 2)
    box(-h, -h + thick, -w + thick / 2, w - thick / 2)


def run(R, bone, start, axis, count, mats=("iron", "iron_dark"), length=7.0, width=5.0, thick=1.6, step=None):
    """A straight chain from start, count links the way axis points (\"-y\" for hanging)."""
    sign = -1 if axis.startswith("-") else 1
    ax = axis[-1]
    step = step or length - thick * 1.4
    others = [n for n in "xyz" if n != ax]
    for i in range(count):
        c = list(start)
        c["xyz".index(ax)] += sign * step * i
        link(R, bone, tuple(c), ax, others[i % 2], mats[i % len(mats)], length, width, thick)


def tail(R, prefix, parent, points, mats=("iron", "iron_dark"), width=5.0, thick=1.7):
    """A chain as nested bones, one link each, along the points (mostly forward or back, up or down), so
    turning the first swings the whole chain. Returns the bone names."""
    names = []
    for i in range(len(points) - 1):
        a, b = points[i], points[i + 1]
        name = "%s%d" % (prefix, i)
        dz, dy, dx = b[2] - a[2], b[1] - a[1], b[0] - a[0]
        ax = max((abs(dx), "x"), (abs(dy), "y"), (abs(dz), "z"))[1]
        R.bone(name, a, parent if i == 0 else names[-1])
        centre = tuple((a[k] + b[k]) / 2 for k in range(3))
        length = math.sqrt(dx * dx + dy * dy + dz * dz) + thick
        others = [n for n in "xyz" if n != ax]
        link(R, name, centre, ax, others[i % 2], mats[i % len(mats)], length, width, thick)
        names.append(name)
    return names


# ---------------------------------------------------------------------------
# animating
# ---------------------------------------------------------------------------
def merge(*poses):
    out = {}
    for p in poses:
        out.update(p)
    return out


def scaled(pose, k):
    """A pose eased toward rest by k (1 = the pose itself)."""
    out = {}
    for key, value in pose.items():
        rest = 1.0 if key.endswith("@s") else 0.0
        if isinstance(value, (int, float)):
            out[key] = rest + (value - rest) * k
        else:
            out[key] = tuple(rest + (v - rest) * k for v in value)
    return out


# ---------------------------------------------------------------------------
# previews
# ---------------------------------------------------------------------------
def overview(name, keys, centre, half, size=300):
    """Four views at rest, then one frame of each (animation, seconds) pair, in one picture."""
    model, _ = me_preview.load(name)
    cells = []
    for label, yaw, pitch in (("front", 0, 8), ("side", 90, 2), ("three quarter", 35, 22), ("above", 0, 89)):
        cells.append((me_preview.render(model, "idle", 0.0, yaw, pitch, size, centre, half), label))
    for anim, t in keys:
        cells.append((me_preview.render(model, anim, t, 38, 18, size, centre, half * 1.12),
                      "%s %.2f" % (anim, t)))
    me_preview.sheet(os.path.join(PREVIEW_DIR, name + "_overview.png"), cells, 6, size)


def end(R, visible_box, shots, keys, centre, half, yaw=40, pitch=16):
    """Writes the model; unless --no-preview, its preview sheets and the overview. --quick draws only
    the overview."""
    finish(R, visible_box, shots, centre, half, args=["--no-preview"] if "--quick" in sys.argv else None,
           yaw=yaw, pitch=pitch)
    need = {"spawn", "idle", "walk", "channel", "blast", "stunned", "death"}
    names = set(R.anims if isinstance(R.anims, dict) else [a.name for a in R.anims])
    if need - names or len(names - need) < 3:
        raise SystemExit("missing animations: %s" % sorted(need - names))
    if "--no-preview" not in sys.argv:
        overview(R.name, keys, centre, half)
