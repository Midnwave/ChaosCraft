#!/usr/bin/env python3
"""The blood hearts of Blood Night (cc_bn_heart). One stands out in the open on threads of flesh, a man high, with
torn arteries on top and embers showing in its splits. Six ribs have come up out of the ground around it and
hold it like the fingers of a hand. Players have to reach in between them and squeeze it, five times, always
between two beats.

Front is -Z, its foot is at y = 0. How long its animations are has to fit modes/bloodnight/Hearts.java: "beat"
beats twice, SECOND apart, like the sound (tools/bloodnight/make_sounds.py), and "stop" is over when it is taken away.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_bn_kit import (TAU, flow, hitbox_and_shadow, jitter, me_validate, merge, moved, new_rig, shake,  # noqa: E402
                           thorn)

SECOND = 0.3
R = new_rig("cc_bn_heart")


def left_over(deg):
    """A cube can only lean 45 degrees either way: (what is left over quarter turns, how many of those)."""
    lean = (deg + 45) % 90 - 45
    return lean, int(round((deg - lean) / 90)) % 4


# ------------------------------------------------------------------ what it stands on
def thread(deg, start, runs, mat="bn_cord", high=2.2):
    """A thread of flesh over the ground: one (way in degrees, length, width) after the other, each lower than the
    last. 0 degrees is to the right, 90 to the front."""
    x, z = math.cos(math.radians(deg)) * start, -math.sin(math.radians(deg)) * start
    for i, (way, length, width) in enumerate(runs):
        lean, quarters = left_over(way)
        dx, dz = ((1, 0), (0, -1), (-1, 0), (0, 1))[quarters]
        ends = sorted((-width * 0.35 * (dx + dz), (length + width * 0.2) * (dx + dz)))
        across = (-width / 2, width / 2)
        bx, bz = (ends, across) if dx else (across, ends)
        R.box("roots", (x + bx[0], -0.6, z + bz[0]), (x + bx[1], high * (1 - 0.28 * i), z + bz[1]), mat, rot=("y", lean) if lean else None,
              origin=(x, 0, z))
        x, z = x + math.cos(math.radians(way)) * length, z - math.sin(math.radians(way)) * length


R.bone("roots", (0, 0, 0), "turn")
for deg, first, second, third, mat in ((10, (0, 5.0, 3.0), (22.5, 4.2, 2.0), (0, 3.2, 1.1), "bn_cord"),
                                       (62, (67.5, 5.6, 2.8), (45, 4.0, 1.9), (67.5, 3.4, 1.0), "bn_raw"),
                                       (118, (112.5, 5.0, 3.2), (135, 5.0, 2.0), (112.5, 3.0, 1.1), "bn_cord"),
                                       (170, (180, 5.4, 2.8), (157.5, 4.4, 1.8), (180, 3.0, 1.0), "bn_raw"),
                                       (205, (202.5, 4.4, 2.4), (225, 4.6, 1.6), (202.5, 3.2, 0.9), "bn_cord"),
                                       (255, (247.5, 5.4, 3.0), (270, 4.2, 2.0), (247.5, 3.6, 1.1), "bn_cord"),
                                       (290, (292.5, 5.0, 2.6), (270, 4.0, 1.7), (292.5, 3.0, 1.0), "bn_raw"),
                                       (330, (337.5, 5.0, 2.8), (315, 4.6, 1.8), (337.5, 3.0, 1.0), "bn_cord")):
    thread(deg, 4.0, (first, second, third), mat)
R.box("roots", (-5.6, -0.5, -5.2), (5.6, 3.0, 5.2), "bn_cord")
R.box("roots", (-5.2, -0.5, -5.2), (5.2, 2.7, 5.2), "bn_raw", rot=("y", 45))
R.box("roots", (-4.0, 2.0, -3.6), (3.6, 5.4, 3.8), "bn_cord", rot=("y", 22.5))
for x, z, width, high, axis, lean in ((-3.2, -2.6, 2.0, 8.5, "z", -22.5), (2.4, -2.2, 1.8, 9.0, "z", 22.5), (-0.6, 3.0, 2.0, 8.5, "x", -22.5),
                                      (0.4, -3.4, 1.6, 8.0, "x", 22.5), (3.0, 1.8, 1.6, 8.0, "z", 22.5), (-3.8, 1.4, 1.8, 8.0, "z", -22.5)):
    # cords that run up from there to the tip of the heart
    R.box("roots", (x - width / 2, 1.5, z - width / 2), (x + width / 2, 1.5 + high, z + width / 2), "bn_raw", rot=(axis, lean), origin=(x, 1.5, z))

# ------------------------------------------------------------------ the heart: a lump of muscle that leans to its right
def disc(bone, middle, low, high, radius, mat, turned=False):
    """A round slice, as round as four boxes laid across each other are. Every other one is turned a little, so
    that no edge runs on from one to the next."""
    x, z = middle
    for swapped, deg in ((0, 22.5), (1, 22.5), (0, -22.5), (1, -22.5)) if turned else ((0, 0), (0, 45), (1, 0), (0, -45)):
        w, d = (radius * 0.415, radius) if swapped else (radius, radius * 0.415)
        R.box(bone, (x - w, low, z - d), (x + w, high, z + d), mat, rot=("y", deg) if deg else None)


def split(bone, middle, deg, pieces):
    """A glowing crack that runs down the slices, on the side that deg points to (0 is the front, 90 the right).
    Each piece is (low, high, how far out, how far to the side, width)."""
    a = math.radians(deg)
    for low, high, out, aside, width in pieces:
        x = middle[0] + math.sin(a) * out + math.cos(a) * aside
        z = middle[1] - math.cos(a) * out + math.sin(a) * aside
        w, d = (1.0, width) if deg % 180 == 90 else (width, 1.0)
        R.box(bone, (x - w / 2, low, z - d / 2), (x + w / 2, high, z + d / 2), "bn_coal", rot=("y", -(deg % 90) if deg % 180 < 90 else 90 - deg % 180) if deg % 90 else None)


R.bone("heart", (-2.4, 6.5, 0), "turn", rotation=(4, 0, -13))
BIG, SMALL = (-2.4, 0.6), (1.7, -2.9)
SLICES = ((6.6, 9.2, 2.3, "bn_cord"), (9.0, 11.4, 4.0, "bn_raw"), (11.2, 14.0, 5.7, "bn_cord"), (13.8, 16.8, 7.0, "bn_raw"), (16.6, 20.0, 7.9, "bn_raw"),
          (19.8, 23.0, 7.7, "bn_cord"), (22.8, 25.2, 6.4, "bn_cord"))
for i, (low, high, radius, mat) in enumerate(SLICES):
    disc("heart", BIG, low, high, radius, mat, i % 2 > 0)
for i, (low, high, radius, mat) in enumerate(((11.8, 14.2, 3.4, "bn_cord"), (14.0, 17.4, 4.9, "bn_raw"), (17.2, 21.0, 5.7, "bn_raw"), (20.8, 23.8, 4.9, "bn_cord"))):
    disc("heart", SMALL, low, high, radius, mat, i % 2 > 0)                                   # the smaller chamber bulges out in front of it
for centre, size, axis, lean in (((-6.6, 17.6, -4.6), (2.4, 13.0, 2.0), "z", -22.5), ((5.2, 18.8, -6.6), (2.2, 9.0, 2.0), "z", -22.5),
                                 ((1.0, 13.4, -6.0), (2.0, 7.5, 1.8), "z", -22.5), ((4.9, 17.0, 2.2), (2.0, 13.0, 2.6), "x", 22.5),
                                 ((-9.6, 17.4, 1.6), (2.0, 12.5, 2.8), "x", 22.5), ((-9.2, 16.6, -2.4), (1.8, 9.0, 2.0), "x", -22.5),
                                 ((-5.4, 17.8, 7.2), (2.6, 13.0, 2.0), "z", -22.5), ((0.8, 17.0, 7.0), (2.2, 12.0, 2.0), "z", 22.5),
                                 ((-2.6, 12.0, 4.6), (2.0, 7.0, 1.8), "x", -22.5)):
    R.cbox("heart", centre, size, "bn_raw", rot=(axis, lean))                                 # strands of muscle, wound round it from its top to its tip
for centre, size, lean in (((-2.9, 18.4, -6.6), (1.2, 10.5, 1.4), -22.5), ((-5.2, 20.0, -5.6), (0.9, 5.4, 1.3), 45), ((3.0, 18.0, -8.4), (1.1, 7.4, 1.0), 22.5),
                           ((0.6, 15.6, -7.5), (0.9, 5.4, 1.0), -45), ((-3.4, 18.2, 8.3), (1.3, 10.5, 1.0), -22.5), ((-0.4, 20.0, 8.0), (1.0, 6.0, 1.0), 45)):
    R.cbox("heart", centre, size, "bn_gore", rot=("z", lean))                                 # the veins that lie on it

R.bone("glow", (-2.0, 16.0, 0), "heart")                                                      # the fire in its splits
split("glow", BIG, 45, ((20.2, 23.4, 7.4, 1.4, 0.9), (17.0, 20.4, 7.6, 0.6, 1.5), (14.2, 17.2, 6.7, -0.6, 1.2), (11.8, 14.4, 5.4, 0.4, 0.9)))
split("glow", BIG, 90, ((18.0, 21.6, 7.6, -1.4, 1.2), (15.0, 18.2, 6.8, -0.4, 0.9)))
split("glow", BIG, 135, ((19.4, 22.8, 7.4, 1.6, 0.9), (16.4, 19.6, 7.6, 0.5, 1.4), (13.2, 16.6, 6.6, 1.0, 1.0)))
split("glow", BIG, 180, ((16.8, 20.4, 7.6, -2.6, 1.1), (13.6, 17.0, 6.7, -1.6, 1.4), (10.6, 13.8, 5.3, -0.8, 0.9)))
split("glow", BIG, 225, ((18.6, 22.6, 7.4, -0.8, 1.3), (15.2, 18.8, 6.8, 0.4, 0.9)))
split("glow", BIG, 270, ((19.6, 22.8, 7.4, 1.2, 1.0), (16.4, 19.8, 7.6, 0.2, 1.6), (13.4, 16.6, 6.7, 1.1, 1.1), (10.4, 13.6, 5.3, 0.4, 0.8)))
split("glow", BIG, 315, ((18.8, 22.2, 7.5, -1.2, 1.1), (15.6, 19.0, 7.0, -0.2, 1.5), (12.2, 15.8, 5.6, -1.0, 1.0), (9.4, 12.4, 3.9, 0.0, 0.8)))
split("glow", SMALL, 0, ((19.0, 22.0, 5.4, 1.5, 0.9), (16.0, 19.2, 5.3, 0.6, 1.4), (13.0, 16.2, 4.4, 1.2, 0.9)))
split("glow", SMALL, 45, ((17.0, 20.4, 5.5, -0.6, 1.0), (14.2, 17.2, 4.7, 0.5, 0.8)))

R.bone("top", (-1.6, 23.5, 0), "heart")                                                       # the two small chambers, like ears
for middle, slices in (((4.0, -0.6), ((21.4, 23.4, 3.6, "bn_raw"), (23.2, 26.0, 4.7, "bn_raw"), (25.8, 28.0, 3.7, "bn_cord"))),
                       ((-7.4, 1.0), ((20.8, 23.0, 3.2, "bn_cord"), (22.8, 25.6, 4.4, "bn_cord"), (25.4, 27.4, 3.4, "bn_raw"))),
                       ((-1.8, 0.4), ((24.6, 27.2, 5.0, "bn_cord"),))):
    for low, high, radius, mat in slices:
        disc("top", middle, low, high, radius, mat)


def pipe(bone, base, width, runs, mat="bn_gum", inside="bn_void"):
    """A torn artery: one (degrees it leans to the left, length) after the other, open at its end."""
    x, y, z = base

    def along(lo, hi, side, deep, what):
        ends, across = sorted((lo * (dx + dy), hi * (dx + dy))), (-side, side)
        bx, by = (ends, across) if dx else (across, ends)
        R.box(bone, (x + bx[0], y + by[0], z - deep), (x + bx[1], y + by[1], z + deep), what, rot=("z", lean) if lean else None, origin=(x, y, z))
    for i, (deg, length) in enumerate(runs):
        lean, quarters = left_over(deg)
        dx, dy = ((0, 1), (-1, 0), (0, -1), (1, 0))[quarters]
        w = width / 2 * (1 - 0.06 * i)
        along(-0.6, length, w, w * 0.62, mat)                                                 # two flat boxes, so that it has no corners
        along(-0.6, length, w * 0.62, w, mat)
        if i == len(runs) - 1:                                                                # a ragged wet rim, and what is in it
            along(length - 1.3, length + 0.25, w + 0.35, w * 0.62 + 0.35, "bn_gore")
            along(length - 1.0, length + 0.35, w * 0.62 + 0.35, w + 0.35, "bn_gore")
            along(length - 0.2, length + 0.45, w * 0.66, w * 0.66, inside)
        x, y = x - math.sin(math.radians(deg)) * length, y + math.cos(math.radians(deg)) * length


R.bone("aorta", (-1.6, 26.6, 0), "top")
pipe("aorta", (-1.8, 26.0, 0.6), 4.8, ((0, 4.8), (45, 3.8), (90, 3.2), (135, 2.8)), inside="bn_coal")
pipe("aorta", (2.6, 26.4, -1.4), 3.6, ((-22.5, 4.2), (-45, 2.6)), "bn_raw", inside="bn_coal")
pipe("aorta", (-5.0, 25.6, 2.6), 3.0, ((22.5, 4.0), (0, 2.4)), "bn_cord")
pipe("aorta", (1.2, 26.0, 3.2), 2.6, ((0, 3.2), (-22.5, 2.8)), "bn_cord")
thorn(R, "aorta", (-2.8, 26.6, -3.8), 5.4, 1.5, "+y", rot=("x", 22.5))
# ------------------------------------------------------------------ the ribs that hold it
RIBS = (("a", 32, 1.0), ("b", 88, 0.93), ("c", 146, 1.05), ("d", 214, 0.96), ("e", 270, 1.02), ("f", 326, 0.9))
OUT = 8.6                                                                                     # how far from the middle they come up
for name, deg, grown in RIBS:                                                                 # deg: 0 is the front, 90 its right
    a = math.radians(deg)
    foot = (math.sin(a) * OUT, 0.0, -math.cos(a) * OUT)
    R.bone("foot_" + name, foot, "turn", rotation=(0, 90 - deg, 0))                           # with +x out from the heart
    R.bone("rib_" + name, foot, "foot_" + name)
    x, y, z = foot
    # like the giant's own spikes: black where they come out, bone at their points
    for i, (lean, length, width, mat) in enumerate(((-22.5, 11.5, 3.5, "bn_horn_low"), (0, 10.0, 2.9, "bn_horn"), (22.5, 9.0, 2.2, "bn_horn_tip"),
                                                    (45, 8.0, 1.5, "bn_wet_tip"))):
        length *= grown
        R.box("rib_" + name, (x - width / 2, y - (3.0 if i == 0 else 0.7), z - width * 0.36), (x + width / 2, y + length, z + width * 0.36), mat,
              rot=("z", lean) if lean else None, origin=(x, y, z))
        if i in (1, 2):                                                                       # a spur where it bends
            thorn(R, "rib_" + name, (x + width * 0.3, y + 0.4, z), 3.4 - i, 1.3, "+x", rot=("z", 45), depth=0.9)
        x, y = x - math.sin(math.radians(lean)) * length, y + math.cos(math.radians(lean)) * length
    R.box("rib_" + name, (foot[0] - 2.6, -1.0, foot[2] - 2.2), (foot[0] + 2.2, 1.9, foot[2] + 2.2), "bn_cord", rot=("y", 22.5))   # the ground it broke

hitbox_and_shadow(R, 27, 34, 20, 26)


# ------------------------------------------------------------------ poses
def ribs(out=0.0, each=None, up=0.0):
    """out swings them open, in degrees (negative shuts them on the heart), up pushes them out of the ground."""
    pose = {}
    for i, (name, _, _) in enumerate(RIBS):
        way = out if each is None else out + each[i]
        pose["rib_" + name] = (0, 0, -way)
        if up:
            pose["rib_%s@p" % name] = (0, up, 0)
    return pose


def heart(wide=1.0, high=1.0, top=1.0, glow=1.0, sink=0.0, lean=0.0):
    """wide and high size the big chamber, top the small ones; glow lights up its splits."""
    across, up = top / max(wide, 0.55), top / max(high, 0.55)         # they hang on the big one, but do not swell with it
    fire = 1.0 + 0.09 * (glow - 1)
    return {"heart@s": (wide, high, wide), "top@s": (across, up, across), "glow@s": (fire, min(glow, 1.2), fire), "heart@p": (0, -sink, 0),
            "heart": (0, 0, lean)}


def hoses(back=0.0, side=0.0):
    return {"aorta": (-back, 0, side)}


# ------------------------------------------------------------------ animations
def _idle():
    a = R.anim("idle", 3.2, loop="loop", override=False)

    def breath(t, at=0.0):
        return math.sin(TAU * t / 3.2 + at)
    a.bake("heart", "rotation", lambda t: (0.8 * breath(t, 1), 0, 0.9 * breath(t)), dt=0.1)
    a.bake("aorta", "rotation", lambda t: (2.5 * breath(t, 2), 0, 3.0 * breath(t, 0.6)), dt=0.1)
    for i, (name, _, _) in enumerate(RIBS):
        a.bake("rib_" + name, "rotation", lambda t, i=i: (0, 0, 1.3 * breath(t, i * 1.9)), dt=0.1)


def _beat():
    a = R.anim("beat", 0.9)
    flow(a, [
        (0.00, merge(heart(), ribs(), hoses())),
        (0.07, merge(heart(1.05, 0.98, 0.84, 1.1), ribs(1), hoses(3, -2))),                   # the small ones first,
        (0.15, merge(heart(0.84, 1.07, 1.08, 1.45, lean=2), ribs(-3), hoses(-6, 4))),         # then all of it
        (0.24, merge(heart(1.07, 0.97, 1.02, 1.2, lean=-1), ribs(4), hoses(4, -3))),
        (SECOND + 0.02, merge(heart(1.02, 1.0, 1.0, 1.05), ribs(2), hoses(1, 0))),
        (SECOND + 0.10, merge(heart(0.9, 1.04, 1.12, 1.35, lean=1.5), ribs(-2), hoses(-5, 3))),
        (SECOND + 0.20, merge(heart(1.06, 0.98, 1.03, 1.1, lean=-1), ribs(3), hoses(3, -2))),
        (0.68, merge(heart(1.0, 1.0, 1.0, 1.0), ribs(0.5), hoses(-1, 1))),
        (0.90, merge(heart(), ribs(), hoses())),
    ], dt=0.025)
    a.bake("roots", "scale", lambda t: (1, 1 + 0.35 * bump(t, 0.12, 0.2) + 0.25 * bump(t, SECOND + 0.1, 0.2), 1), dt=0.05)


def bump(t, at, long):
    u = (t - at) / long
    return math.sin(math.pi * u) if 0 < u < 1 else 0.0


def _squeezed():
    a = R.anim("squeezed", 0.6)
    flow(a, [
        (0.00, merge(heart(), ribs(), hoses())),
        (0.08, merge(heart(0.62, 1.16, 0.95, 1.7), ribs(-7), hoses(-14, 9))),                 # what a hand does to it
        (0.20, merge(heart(0.72, 1.1, 1.22, 1.5, lean=-3), ribs(-4), hoses(16, -12))),
        (0.32, merge(heart(1.13, 0.94, 0.96, 0.7, lean=3), ribs(8), hoses(-9, 6))),
        (0.45, merge(heart(0.95, 1.02, 1.03, 0.85, lean=-1), ribs(-2), hoses(4, -3))),
        (0.60, merge(heart(), ribs(), hoses())),
    ], dt=0.025)


def _wrong():
    a = R.anim("wrong", 0.6)
    flow(a, [
        (0.00, merge(heart(), ribs(), hoses())),
        (0.05, merge(heart(1.12, 1.03, 1.1, 1.8), ribs(12), hoses(8, 0))),                    # it swells,
        (0.13, merge(heart(1.22, 1.06, 1.2, 2.2), ribs(-19, (3, 0, -3, 2, -2, 1)), hoses(-18, 12))),   # and the ribs snap shut on the hand
        (0.34, merge(heart(1.14, 1.04, 1.12, 1.9), ribs(-16, (-2, 2, 1, -2, 2, 0)), hoses(-12, -8))),
        (0.48, merge(heart(1.02, 1.0, 1.02, 1.3), ribs(3), hoses(4, 2))),
        (0.60, merge(heart(), ribs(), hoses())),
    ], dt=0.02)
    jitter(a, "heart", (3.5, 2, 4.5), 0.06, 0.5, seed=2, step=0.04, fade=0.05)
    jitter(a, "aorta", (9, 6, 9), 0.06, 0.5, seed=8, step=0.04, fade=0.05)


def _stop():
    a = R.anim("stop", 2.5, loop="hold")
    fallen = (("a", 1.30, 74), ("b", 1.62, 83), ("c", 1.46, 79), ("d", 1.18, 80), ("e", 1.52, 76), ("f", 1.38, 85))
    flow(a, [
        (0.00, merge(heart(), hoses())),
        (0.08, merge(heart(0.56, 1.18, 0.9, 1.8), hoses(-16, 10))),                           # the last squeeze
        (0.24, merge(heart(0.8, 1.06, 1.2, 1.3, lean=-4), hoses(18, -14))),
        (0.42, merge(heart(1.05, 0.96, 1.0, 0.8), hoses(2, 0))),
        (0.62, merge(heart(0.9, 1.02, 0.94, 0.9), hoses(-4, 3))),                             # it tries once more
        (0.78, merge(heart(1.04, 0.95, 1.02, 0.5), hoses(6, -2))),
        (1.05, merge(heart(0.96, 0.95, 0.97, 0.55), hoses(3, 2))),                            # and hardly
        (1.18, merge(heart(1.03, 0.9, 0.98, 0.2, lean=2), hoses(9, 4))),
        (1.55, merge(heart(1.08, 0.72, 0.86, 0.0, sink=1, lean=8), hoses(30, 12))),           # then all of it goes slack
        (1.95, merge(heart(1.12, 0.55, 0.78, 0.0, sink=2, lean=13), hoses(48, 20))),
        (2.20, merge(heart(1.1, 0.42, 0.7, 0.0, sink=4, lean=14), hoses(52, 22))),
        (2.50, merge(heart(0.7, 0.05, 0.5, 0.0, sink=9, lean=14), hoses(55, 24))),
    ], dt=0.05)
    for name, at, far in fallen:                                                              # its ribs drop open, one by one
        def fall(t, at=at, far=far):
            u = (t - at) / 0.34
            if u <= 0:
                return (0, 0, 7 * bump(t, 0.02, 0.2) - 3 * bump(t, 0.24, 0.2))
            if u < 1:
                return (0, 0, -far * u * u)
            return (0, 0, -far + 9 * bump(t, at + 0.34, 0.2) + 3 * bump(t, at + 0.54, 0.12))
        a.bake("rib_" + name, "rotation", fall, dt=0.025, tol=0.6)
        a.bake("rib_" + name, "position", lambda t: (0, -24.0 * max(0.0, (t - 2.12) / 0.38) ** 1.5, 0), dt=0.05)
    a.bake("roots", "scale", lambda t: (1 - 0.75 * max(0.0, (t - 2.05) / 0.45), max(0.02, 1 - 0.95 * max(0.0, (t - 1.7) / 0.8)), 1 - 0.75 * max(0.0, (t - 2.05) / 0.45)), dt=0.05)


def _grow():
    a = R.anim("grow", 1.0)
    flow(a, [
        (0.00, merge(heart(0.0, 0.0, 1.0, 0.2), hoses())),
        (0.28, merge(heart(0.12, 0.1, 1.0, 0.2), hoses(20, 10))),
        (0.55, merge(heart(0.72, 0.6, 0.9, 0.4), hoses(-14, 8))),
        (0.72, merge(heart(1.12, 1.08, 1.05, 1.8), hoses(9, -6))),
        (0.86, merge(heart(0.95, 0.97, 1.02, 1.2), hoses(-4, 3))),
        (1.00, merge(heart(), hoses())),
    ], dt=0.025)
    for i, (name, _, _) in enumerate(RIBS):                                                   # they break out of the ground around it
        start = 0.08 + 0.06 * ((i * 5) % 6)

        def rise(t, start=start):
            u = min(1.0, max(0.0, (t - start) / 0.32))
            return (0, -42.0 * (1 - u) ** 2, 0)

        def lean(t, start=start):
            return (0, 0, -16 * bump(t, start + 0.12, 0.36) + 6 * bump(t, start + 0.46, 0.2))
        a.bake("rib_" + name, "position", rise, dt=0.025)
        a.bake("rib_" + name, "rotation", lean, dt=0.025)
    a.bake("roots", "scale", lambda t: (min(1.0, 0.05 + t / 0.45), min(1.0, 0.05 + t / 0.3) + 0.4 * bump(t, 0.3, 0.3), min(1.0, 0.05 + t / 0.45)), dt=0.05)
    shake(a, "heart", (2.5, 0, 2.5), 13, 0.45, 0.95, fade=0.1)


for animation in (_idle, _beat, _squeezed, _wrong, _stop, _grow):
    animation()

if __name__ == "__main__":
    R.export(visible_box=(4, 4, 1))
    sys.exit(1 if me_validate.validate(R.name) else 0)
