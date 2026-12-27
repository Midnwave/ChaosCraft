#!/usr/bin/env python3
"""Painted materials and small helpers shared by the Corruption boss generators (gen_cc_co_*.py).

A generator sets ME_OUT to "corruption" before it imports this. Running this file alone does nothing.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_paint  # noqa: E402
from me_paint import Canvas, mix, value_noise  # noqa: E402
from me_jail_kit import (SIDES, TAU, bob, finish, gait, hitbox_and_shadow, new_rig, octa,  # noqa: E402,F401
                         seq, side_box, wave)

me_paint.MATERIALS.update({
    "tvnoise": ((128, 122, 144), "tvnoise", False),
    "tvglow": ((214, 96, 255), "tvglow", True),
    "membrane": ((64, 48, 92), "membrane", False),
    "membrane_pale": ((132, 116, 160), "membrane", False),
    "fuzz": ((92, 74, 112), "fuzz", False),
    "fuzz_pale": ((188, 172, 200), "fuzz", False),
    "plastic": ((200, 189, 158), "plastic", False),
    "plastic_dark": ((146, 136, 112), "plastic", False),
    "casing": ((54, 56, 68), "plastic", False),
    "casing_dark": ((34, 34, 44), "plastic", False),
    "screen": ((22, 58, 52), "screen", True),
    "crab": ((184, 78, 62), "carapace", False),
    "crab_dark": ((118, 44, 52), "carapace", False),
    "crab_pale": ((222, 164, 122), "carapace", False),
    "rat": ((112, 98, 104), "fuzz", False),
    "rat_dark": ((72, 60, 70), "fuzz", False),
    "pink": ((206, 122, 138), "skin", False),
    "cord": ((40, 36, 48), "braid", False),
    "cord_red": ((178, 48, 58), "braid", False),
    "cord_green": ((56, 146, 78), "braid", False),
    "cord_blue": ((52, 100, 184), "braid", False),
    "cord_copper": ((184, 104, 58), "braid", False),
    "suit": ((220, 180, 42), "suit", False),
    "suit_dark": ((158, 124, 34), "suit", False),
    "visor": ((46, 74, 86), "visor", False),
    "fungus": ((172, 44, 146), "fungus", False),
    "fungus_pale": ((214, 176, 196), "fungus", False),
    "capcap": ((214, 104, 54), "fungus", False),
    "rot": ((96, 108, 78), "rotten", False),
    "rot_dark": ((60, 66, 54), "rotten", False),
    "antler": ((188, 170, 138), "bone", False),
    "slime": ((110, 156, 84), "slimy", False),
    "slime_pale": ((172, 196, 126), "slimy", False),
    "slime_dark": ((70, 108, 66), "slimy", False),
    "rackface": ((58, 62, 74), "rackface", False),
    "datacloth": ((74, 44, 112), "datacloth", False),
    "datacloth_dark": ((42, 26, 70), "datacloth", False),
    "magglow": ((255, 62, 214), "glow", True),
    "limeglow": ((158, 255, 66), "glow", True),
    "redglow": ((255, 66, 66), "glow", True),
})


def _tvnoise(c, base, w, h, face, rng):
    """Snow off a dead channel: speckle in bands, with stray coloured dots."""
    for y in range(h):
        band = -26 if (y // 3) % 3 == 0 else 0
        for x in range(w):
            c.add(x, y, rng.randint(-62, 62) + band)
    for _ in range(w * h // 26 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        tint = rng.choice(((255, 70, 220), (60, 230, 255), (20, 8, 34)))
        for k in range(rng.randint(1, 4)):
            c.blend(x + k, y, tint, 0.7)
    c.bevel(12, -30)


def _tvglow(c, base, w, h, face, rng):
    for y in range(h):
        for x in range(w):
            d = math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 2
            col = mix((255, 236, 255), base, min(1.0, d * 1.3))
            if d > 0.8:
                col = mix(col, (70, 20, 120), min(1.0, (d - 0.8) * 2))
            c.set(x, y, col)
    for y in range(0, h, 2):
        for x in range(w):
            if rng.random() < 0.45:
                c.blend(x, y, rng.choice(((40, 0, 70), (255, 255, 255), (60, 230, 255))), 0.55)


def _membrane(c, base, w, h, face, rng):
    """A thin wing: veins fanning out, dust in the cells between them."""
    c.noise(rng, 5, 12)
    c.grain(rng, 7)
    length = max(w, h)
    for i in range(5):
        slope = (i - 2) * 0.22 + rng.uniform(-0.06, 0.06)
        for k in range(length):
            x, y = (k, int(h / 2 + slope * k)) if w >= h else (int(w / 2 + slope * k), k)
            c.add(x, y, -36)
            c.add(x, y + 1, 18)
    for _ in range(w * h // 30 + 1):
        c.blend(rng.randrange(w), rng.randrange(h), (210, 190, 230), 0.35)
    c.bevel(20, -34)


def _fuzz(c, base, w, h, face, rng):
    """Thick short fur."""
    c.noise(rng, 4, 12)
    for _ in range(w * h // 3 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        d = rng.choice((-26, -16, 14, 24))
        c.add(x, y, d)
        c.add(x, y + 1, d * 0.6)
    if face not in ("up", "down"):
        c.vgrad(14, -22)
    c.bevel(8, -18)


def _plastic(c, base, w, h, face, rng):
    """Old moulded casing: yellowed patches, seams and scratches."""
    c.noise(rng, 8, 9)
    c.grain(rng, 3)
    if face not in ("up", "down"):
        c.vgrad(12, -18)
    for _ in range(w * h // 200 + 1):
        cx, cy = rng.randrange(w), rng.randrange(h)
        for dy in range(-3, 4):
            for dx in range(-3, 4):
                if dx * dx + dy * dy <= 7:
                    c.blend(cx + dx, cy + dy, (120, 92, 40), 0.16)
    if w >= 12 and h >= 12:
        for x in range(2, w - 2):
            c.add(x, h - 4, -30)
            c.add(x, h - 3, 16)
    c.scratches(rng, w * h // 150, 22)
    c.bevel(30, -36)


def _screen(c, base, w, h, face, rng):
    """A dim tube: scan lines and a few lines of garbage text."""
    for y in range(h):
        for x in range(w):
            d = math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 2
            c.set(x, y, mix((52, 128, 108), base, min(1.0, d)))
            if y % 3 == 0:
                c.add(x, y, -26)
    for row in range(3, h - 2, 6):
        x = 2
        while x < w - 3:
            n = rng.randint(1, 4)
            if rng.random() < 0.6:
                for k in range(n):
                    c.blend(x + k, row, (120, 255, 190), 0.55)
            x += n + 2


def _carapace(c, base, w, h, face, rng):
    """Shell plate: mottled, glossy, ridged along the edge."""
    c.noise(rng, 5, 16)
    c.noise(rng, 2.2, 9)
    if face not in ("up", "down"):
        c.vgrad(24, -30)
    for _ in range(w * h // 40 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        c.add(x, y, 40)
        c.add(x + 1, y + 1, -36)
    for x in range(1, max(2, w // 2)):
        c.add(x, 2, 44)
    c.bevel(36, -44)


def _braid(c, base, w, h, face, rng):
    """Woven sleeving."""
    c.noise(rng, 4, 8)
    for y in range(h):
        for x in range(w):
            over = ((x + y) // 2) % 2 == 0
            under = ((x - y) // 2) % 2 == 0
            c.add(x, y, 22 if over and under else -26 if not over and not under else 0)
    if face not in ("up", "down"):
        c.vgrad(10, -14)
    c.bevel(26, -36)


def _suit(c, base, w, h, face, rng):
    """A sealed suit: folds, taped seams and grime from the knees up."""
    c.noise(rng, 7, 13)
    c.grain(rng, 4)
    if face not in ("up", "down"):
        c.vgrad(16, -24)
        x = rng.randint(2, 6)
        while x < w - 1:
            for y in range(rng.randrange(max(1, h // 2)), h):
                c.add(x, y, -18)
                c.add(x + 1, y, 14)
            x += rng.randint(6, 11)
        for _ in range(w // 4 + 1):
            x = rng.randrange(w)
            for k in range(rng.randint(2, max(3, h // 3))):
                c.blend(x, h - 1 - k, (70, 56, 34), 0.5 - k * 0.03)
    if w >= 10 and h >= 10:
        for x in range(1, w - 1):
            c.add(x, 3, -34)
            if x % 3:
                c.add(x, 4, 26)
    c.bevel(24, -36)


def _visor(c, base, w, h, face, rng):
    for y in range(h):
        for x in range(w):
            c.set(x, y, mix((104, 154, 168), (16, 26, 38), y / max(1, h - 1)))
    for k in range(min(w, h)):
        c.add(2 + k, h - 3 - k, 60)
        c.add(3 + k, h - 3 - k, 30)
    c.cracks(rng, w * h // 90 + 1)
    c.bevel(30, -40)


def _fungus(c, base, w, h, face, rng):
    """Spongy growth: pale pores ringed in shadow."""
    c.noise(rng, 4, 16)
    c.grain(rng, 6)
    if face not in ("up", "down"):
        c.vgrad(18, -28)
    for _ in range(w * h // 18 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        c.blend(x, y, (250, 232, 214), 0.6)
        for dx, dy in ((1, 0), (0, 1), (1, 1)):
            c.add(x + dx, y + dy, -28)
    c.bevel(20, -30)


def _rotten(c, base, w, h, face, rng):
    """Sick hide: blotches, sores and moss."""
    c.noise(rng, 6, 16)
    c.grain(rng, 6)
    if face not in ("up", "down"):
        c.vgrad(12, -24)
    for _ in range(w * h // 80 + 1):
        cx, cy = rng.randrange(w), rng.randrange(h)
        tint = rng.choice(((60, 30, 62), (128, 150, 62), (44, 40, 40)))
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                if dx * dx + dy * dy <= 4 and rng.random() < 0.7:
                    c.blend(cx + dx, cy + dy, tint, 0.55)
    for _ in range(w * h // 120 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        c.blend(x, y, (196, 92, 108), 0.8)
        c.add(x, y + 1, -40)
    c.bevel(16, -28)


def _slimy(c, base, w, h, face, rng):
    """Wet skin: soft lumps with a hard highlight."""
    c.noise(rng, 6, 17)
    c.noise(rng, 2.5, 7)
    if face not in ("up", "down"):
        c.vgrad(20, -26)
    for _ in range(w * h // 46 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        c.blend(x, y, (236, 255, 210), 0.65)
        c.blend(x + 1, y, (236, 255, 210), 0.3)
        c.add(x, y + 2, -24)
        c.add(x + 1, y + 2, -24)
    c.bevel(20, -30)


def _rackface(c, base, w, h, face, rng):
    """A stack of server units: slots, screws and status lamps."""
    c.noise(rng, 5, 9)
    c.grain(rng, 3)
    for y in range(3, h - 2, 6):
        for x in range(w):
            c.add(x, y, -34)
            c.add(x, y + 1, 22)
        for x in range(3, w - 2, 3):
            if rng.random() < 0.4:
                for k in range(2):
                    c.add(x, y - 2 + k, -30)
        lamp = rng.choice(((90, 255, 120), (255, 80, 80), (90, 200, 255), (255, 190, 60)))
        c.blend(1, y - 2, lamp, 0.9)
        c.blend(2, y - 2, lamp, 0.9)
    c.bevel(30, -40)


def _datacloth(c, base, w, h, face, rng):
    """Cloth woven out of falling characters."""
    c.noise(rng, 6, 10)
    if face not in ("up", "down"):
        c.vgrad(16, -22)
    for x in range(1, w - 1, 3):
        y = rng.randrange(max(1, h // 2))
        while y < h:
            if rng.random() < 0.55:
                c.blend(x, y, (176, 120, 255), 0.6)
                c.blend(x + rng.choice((0, 1)), y + 1, (110, 240, 220), 0.4)
            y += 3
    c.bevel(14, -28)


_STYLES = {"tvnoise": _tvnoise, "tvglow": _tvglow, "membrane": _membrane, "fuzz": _fuzz, "plastic": _plastic,
           "screen": _screen, "carapace": _carapace, "braid": _braid, "suit": _suit, "visor": _visor,
           "fungus": _fungus, "rotten": _rotten, "slimy": _slimy, "rackface": _rackface, "datacloth": _datacloth}
_previous = me_paint.paint


def _paint(mat, w, h, face, rng):
    base, style, _ = me_paint.MATERIALS[mat]
    if style not in _STYLES:
        return _previous(mat, w, h, face, rng)
    c = Canvas(w, h, base)
    _STYLES[style](c, base, w, h, face, rng)
    return c


me_paint.paint = _paint


def beam_along(R, bone, start, step, count, size, mat, shrink=0.0):
    """A run of boxes from a point, each one step further: a neck, a stalk, a branch."""
    for i in range(count):
        s = max(1.0, size - shrink * i)
        c = tuple(start[k] + step[k] * i for k in range(3))
        R.cbox(bone, c, (s, s, s), mat)


def shake(amount, rate=8.0):
    """A quick tremble for a pose value, as a function of time."""
    return lambda t: amount * math.sin(TAU * rate * t)


def trembling(a, bone, amp, rate=6.0, base=(0, 0, 0), channel="rotation"):
    wave(a, bone, amp, rate=rate * a.length, base=base, channel=channel, dt=0.04)
