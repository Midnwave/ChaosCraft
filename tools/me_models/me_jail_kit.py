#!/usr/bin/env python3
"""Shared parts of the second batch of Chain boss models: a few more painted materials and short
ways to pose, walk, check and preview a rig.

A pose is a dict: {"bone": (rx, ry, rz)} turns a bone, {"bone@p": (x, y, z)} moves it and
{"bone@s": (x, y, z)} or {"bone@s": number} sizes it. Anything a frame leaves out is at rest.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_paint  # noqa: E402
from me_paint import value_noise, mix  # noqa: E402
import me_boss_kit  # noqa: E402,F401  (adds its materials and painters)
from me_boss_kit import octa, polar, times  # noqa: E402,F401
from me_rig import (Rig, chain_link, hitbox_and_shadow, seg, smooth, lerp)  # noqa: E402,F401
import me_preview  # noqa: E402

TAU = 2 * math.pi

me_paint.MATERIALS.update({
    "hide": ((104, 96, 96), "hide", False),
    "hide_dark": ((70, 62, 66), "hide", False),
    "feather": ((48, 42, 62), "feather", False),
    "feather_dark": ((28, 24, 38), "feather", False),
    "feather_tip": ((84, 66, 110), "feather", False),
    "chitin": ((58, 44, 66), "chitin", False),
    "chitin_dark": ((34, 26, 42), "chitin", False),
    "chitin_red": ((150, 32, 40), "chitin", False),
    "carved": ((122, 124, 128), "carved", False),
    "carved_dark": ((84, 86, 94), "carved", False),
    "wig": ((216, 212, 204), "wig", False),
    "silk": ((206, 210, 216), "silk", False),
    "parchment": ((206, 184, 138), "cloth", False),
    "crimson": ((132, 30, 42), "oil", False),
    "green": ((96, 255, 120), "glow", True),
    "white": ((232, 246, 255), "glow", True),
})


def _hide(c, base, w, h, face, rng):
    """Thick wrinkled skin."""
    c.noise(rng, 6, 15)
    c.grain(rng, 6)
    for _ in range(w * h // 40 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        for k in range(rng.randint(3, 9)):
            c.add(x + k, y + int(math.sin(k * 0.9)), -24)
            c.add(x + k, y + int(math.sin(k * 0.9)) + 1, 14)
    if face not in ("up", "down"):
        c.vgrad(14, -24)
    c.bevel(18, -28)


def _feather(c, base, w, h, face, rng):
    """Rows of overlapping barbed feathers."""
    c.noise(rng, 5, 9)
    for row, y0 in enumerate(range(-2, h, 5)):
        for x0 in range(-(row % 2) * 3, w, 6):
            for k in range(6):
                drop = 3 - abs(k - 3)
                c.add(x0 + k, y0 + drop + 2, -30)
                c.add(x0 + k, y0 + drop + 1, 8)
                c.add(x0 + k, y0 + drop, 20 if k == 3 else 2)
            for d in range(4):
                c.add(x0 + 3, y0 + d, 22)
    if face not in ("up", "down"):
        c.vgrad(12, -18)
    c.bevel(14, -26)


def _chitin(c, base, w, h, face, rng):
    """Glossy armour plates with a bright streak."""
    c.noise(rng, 4, 11)
    c.grain(rng, 3)
    if face not in ("up", "down"):
        c.vgrad(22, -28)
    streak = max(1, w // 4)
    for y in range(1, max(2, h // 2)):
        c.add(streak, y, 60)
        c.add(streak + 1, y, 30)
    for y in range(5, h - 2, 7):
        for x in range(w):
            c.add(x, y, -26)
            c.add(x, y + 1, 20)
    for _ in range(w * h // 70 + 1):
        c.add(rng.randrange(w), rng.randrange(h), 46)
    c.bevel(34, -42)


def _carved(c, base, w, h, face, rng):
    """Weathered stone with cut grooves and moss in them."""
    c.noise(rng, 6, 15)
    c.noise(rng, 2.5, 8)
    c.grain(rng, 7)
    if face not in ("up", "down"):
        c.vgrad(14, -20)
    if w >= 8 and h >= 8:
        for x in range(2, w - 2):
            c.add(x, 2, -36)
            c.add(x, 3, 22)
        for y in range(5, h - 3):
            c.add(w // 2, y, -34)
            c.add(w // 2 + 1, y, 20)
    c.cracks(rng, w * h // 220 + 1)
    for _ in range(w * h // 110 + 1):
        x, y = rng.randrange(w), rng.randrange(h // 2, h)
        for dx, dy in ((0, 0), (1, 0), (0, 1), (2, 0)):
            c.blend(x + dx, y + dy, (86, 118, 74), 0.5)
    c.bevel(24, -34)


def _wig(c, base, w, h, face, rng):
    """Powdered curls."""
    c.noise(rng, 4, 8)
    for row, y0 in enumerate(range(1, h + 2, 4)):
        for x0 in range((row % 2) * 2, w + 2, 4):
            for dx, dy, d in ((-1, 0, -34), (0, 1, -30), (1, 0, -18), (0, -1, 22), (0, 0, -8), (-1, -1, 10)):
                c.add(x0 + dx, y0 + dy, d)
    if face not in ("up", "down"):
        c.vgrad(10, -26)


def _silk(c, base, w, h, face, rng):
    c.noise(rng, 5, 12)
    c.grain(rng, 5)
    for _ in range((w + h) // 3 + 2):
        x, y = rng.randrange(w), rng.randrange(h)
        dx, dy = rng.choice(((1, 1), (1, -1), (1, 0), (0, 1), (2, 1)))
        for k in range(rng.randint(4, 12)):
            c.add(x + k * dx, y + k * dy, 34)
            c.add(x + k * dx + 1, y + k * dy, -22)
    c.bevel(12, -26)


_STYLES = {"hide": _hide, "feather": _feather, "chitin": _chitin, "carved": _carved, "wig": _wig, "silk": _silk}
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
def new_rig(name):
    R = Rig(name)
    R.share_textures = True
    R.bone("root", (0, 0, 0))
    R.bone("turn", (0, 0, 0), "root")
    return R


def side_box(R, bone, s, x0, x1, y0, y1, z0, z1, mat, **kw):
    """A box given for the right hand side; s = -1 mirrors it to the left."""
    R.box(bone, (x0 * s, y0, z0), (x1 * s, y1, z1), mat, **kw)


SIDES = ((1, "r"), (-1, "l"))


def eyes(R, bone, centre, mat="amber", size=(2.4, 2.4, 1.0)):
    R.cbox(bone, centre, size, mat)


# ---------------------------------------------------------------------------
# animating
# ---------------------------------------------------------------------------
def _split(key):
    if key.endswith("@p"):
        return key[:-2], "position", (0.0, 0.0, 0.0)
    if key.endswith("@s"):
        return key[:-2], "scale", (1.0, 1.0, 1.0)
    return key, "rotation", (0.0, 0.0, 0.0)


def seq(a, frames, interp="catmullrom"):
    """frames: [(time, pose)]."""
    every = []
    for _, pose in frames:
        every += [k for k in pose if k not in every]
    for t, pose in frames:
        for key in every:
            bone, channel, rest = _split(key)
            value = pose.get(key, rest)
            if isinstance(value, (int, float)):
                value = (value, value, value)
            a.key(bone, channel, t, value, interp)


def wave(a, bone, amp, rate=1.0, phase=0.0, base=(0, 0, 0), channel="rotation", dt=0.1):
    """A smooth sway that loops with the animation: rate whole waves over its length."""
    def fn(t):
        s = math.sin(TAU * (rate * t / a.length + phase))
        return tuple(base[i] + amp[i] * s for i in range(3))
    a.bake(bone, channel, fn, dt=dt)


def bob(a, bone, height, rate=1.0, phase=0.0, dt=0.1):
    wave(a, bone, (0, height, 0), rate, phase, channel="position", dt=dt)


def gait(a, legs, swing=24, knee=30, lift=2.0, dt=0.05):
    """legs: [(upper, lower or None, phase 0..1)]; one stride over the animation."""
    for upper, lower, phase in legs:
        def up(t, phase=phase):
            return (swing * math.sin(TAU * (t / a.length + phase)), 0, 0)
        a.bake(upper, "rotation", up, dt=dt)
        if lower:
            def low(t, phase=phase):
                return (-knee * max(0.0, math.cos(TAU * (t / a.length + phase))), 0, 0)
            a.bake(lower, "rotation", low, dt=dt)


# ---------------------------------------------------------------------------
# previews and export
# ---------------------------------------------------------------------------
def finish(R, visible_box, shots, centre, half, args=None, yaw=35, pitch=18):
    """shots: {animation: [times]}. Writes the model, then its preview sheets unless --no-preview."""
    R.export(visible_box=visible_box)
    args = sys.argv[1:] if args is None else args
    if "--no-preview" in args:
        return
    only = [x for x in args if not x.startswith("-")]
    if not only:
        me_preview.turnaround(R.name, centre, half, anim="idle", t=0.0)
    for name, ts in shots.items():
        if only and name not in only:
            continue
        me_preview.animation(R.name, name, ts, centre, half * 1.12, yaw=yaw, pitch=pitch)
