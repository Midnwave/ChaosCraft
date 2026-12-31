#!/usr/bin/env python3
"""The red eyes of Blood Night (cc_bn_eye). They grow out of trees and walls and look for players. A socket of
torn flesh holds a ball under two lids of burnt skin that are fringed with needle teeth, and threads of flesh
run out over the wall and round the edges of the block. What looks like the slit of its pupil is a mouth:
once it has seen somebody for long enough, that opens and shrieks.

Front is -Z, away from the wall. The middle of the eye is on the model's origin, and the wall is WALL units
behind it: modes/bloodnight/Eyes.java puts it that far out.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_bn_kit import (SIDES, TAU, flow, hitbox_and_shadow, jitter, me_validate, merge, moved,  # noqa: E402
                           new_rig, shake, side_box, thorn, twitch)

WALL = 5.6                                  # 0.35 blocks
BALL = (0.0, 0.0, 1.2)                      # the middle of the ball
TOP, LOW = 42.0, 34.0                       # how far its lids are open at rest, in degrees
R = new_rig("cc_bn_eye")
H = "hi_head"                               # the plugin turns this one, and what is on it turns with it


def left_over(deg):
    """A cube can only lean 45 degrees either way: (what is left over quarter turns, how many of those)."""
    lean = (deg + 45) % 90 - 45
    return lean, int(round((deg - lean) / 90)) % 4


def rim(deg, radius, length, width, front, mat):
    """A lump of the socket, `length` along its edge and `width` across it, where deg points to."""
    lean, quarters = left_over(deg)
    w, h = (length, width) if quarters % 2 else (width, length)
    x, y = math.cos(math.radians(deg)) * radius, math.sin(math.radians(deg)) * radius
    R.box("flesh", (x - w / 2, y - h / 2, front), (x + w / 2, y + h / 2, WALL + 0.2), mat, rot=("z", lean) if lean else None)


def vein(bone, at, runs, mat="bn_cord", high=1.3):
    """A thread of flesh creeping over the wall: one (way in degrees, length, width) after the other, each lower."""
    x, y = at
    for i, (deg, length, width) in enumerate(runs):
        lean, quarters = left_over(deg)
        dx, dy = ((1, 0), (0, 1), (-1, 0), (0, -1))[quarters]
        lo, hi = -width * 0.35, length + width * 0.2
        across = width / 2
        ends = sorted((lo * (dx + dy), hi * (dx + dy)))
        box = (ends, (-across, across)) if dx else ((-across, across), ends)
        R.box(bone, (x + box[0][0], y + box[1][0], WALL - high * (1 - 0.22 * i)), (x + box[0][1], y + box[1][1], WALL + 0.3), mat,
              rot=("z", lean) if lean else None, origin=(x, y, WALL))
        x, y = x + math.cos(math.radians(deg)) * length, y + math.sin(math.radians(deg)) * length
    return x, y


def round_the_edge(s, y, width, slope):
    """Where a thread goes on round the side of the block. In a flat wall nobody sees that part."""
    side_box(R, "roots_side", s, 7.5, 8.9, y - width / 2, y + width / 2, WALL - 1.0, WALL + 5.5, "bn_cord")
    side_box(R, "roots_side", s, 7.7, 8.6, y + slope - width * 0.35, y + slope + width * 0.35, WALL + 4.8, WALL + 9.8, "bn_cord")
    side_box(R, "roots_side", s, 7.8, 8.4, y + slope * 1.8 - width * 0.2, y + slope * 1.8 + width * 0.2, WALL + 9.2, WALL + 12.8, "bn_raw")


# ------------------------------------------------------------------ the socket
R.bone("flesh", (0, 0, WALL), "turn")
R.cbox("flesh", (0, 0, 4.7), (11.4, 11.4, 2.2), "bn_raw")
R.cbox("flesh", (0, 0, 4.8), (11.4, 11.4, 2.2), "bn_raw", rot=("z", 45))
for deg, radius, length, width, front, mat in (
        (0, 6.0, 4.6, 2.4, 2.2, "bn_hide_dark"), (45, 6.1, 5.2, 2.8, 1.5, "bn_hide"), (90, 6.0, 5.6, 2.8, 0.9, "bn_hide_dark"),
        (135, 6.2, 4.8, 2.6, 1.7, "bn_hide_dark"), (180, 6.0, 5.2, 2.6, 2.5, "bn_hide"), (225, 6.1, 5.4, 2.5, 2.1, "bn_hide_dark"),
        (270, 5.9, 5.0, 2.6, 1.8, "bn_hide"), (315, 6.2, 4.8, 2.8, 2.3, "bn_hide_dark"),
        # torn places between them, where the flesh shows
        (22.5, 5.9, 2.6, 2.0, 1.9, "bn_raw"), (67.5, 6.3, 2.2, 2.2, 2.0, "bn_cord"), (157.5, 5.8, 2.8, 2.0, 2.0, "bn_raw"),
        (202.5, 6.3, 2.4, 2.0, 2.6, "bn_cord"), (247.5, 5.7, 2.6, 2.2, 1.6, "bn_gore"), (292.5, 5.8, 3.0, 2.0, 1.7, "bn_raw"),
        (337.5, 6.3, 2.2, 1.8, 2.7, "bn_cord"),
        # its corners, drawn forward over the sides of the ball
        (0, 5.5, 5.4, 1.7, 0.3, "bn_hide"), (0, 5.3, 3.2, 1.5, -1.5, "bn_cord"), (180, 5.6, 5.6, 1.8, 0.2, "bn_hide_dark"),
        (180, 5.3, 3.4, 1.5, -1.6, "bn_cord")):
    rim(deg, radius, length, width, front, mat)
for deg, length in ((67.5, 4.2), (112.5, 5.6), (157.5, 3.4), (22.5, 3.0)):       # splinters of bone that broke through it
    lean, quarters = left_over(deg)
    way = ("+x", "+y", "-x", "-y")[quarters]
    at = (math.cos(math.radians(deg)) * 6.4, math.sin(math.radians(deg)) * 6.4, 3.2)
    thorn(R, "flesh", at, length, 1.7, way, rot=("z", lean) if lean else None, mats=("bn_horn_low", "bn_horn", "bn_horn_tip"))

# ------------------------------------------------------------------ the threads that hold it
R.bone("roots_up", (0, 5.0, WALL), "turn")
R.bone("roots_down", (0, -5.0, WALL), "turn")
R.bone("roots_side", (0, 0, WALL), "turn")
x, y = vein("roots_up", (-3.2, 5.6), ((112.5, 4.4, 1.8),))
vein("roots_up", (x, y), ((90, 3.2, 1.3), (67.5, 2.8, 0.9)), high=1.0)
vein("roots_up", (x, y), ((135, 2.6, 0.9), (112.5, 2.0, 0.6)), "bn_raw", high=0.8)
vein("roots_up", (1.2, 6.2), ((90, 2.8, 1.6), (67.5, 3.6, 1.1), (90, 2.6, 0.7)))
vein("roots_up", (4.6, 4.4), ((45, 3.0, 1.7), (90, 3.6, 1.2), (112.5, 2.6, 0.7)), "bn_raw")
x, y = vein("roots_down", (-4.4, -4.6), ((247.5, 3.6, 1.8),))
vein("roots_down", (x, y), ((270, 3.6, 1.3), (292.5, 2.6, 0.8)), high=1.0)
vein("roots_down", (-1.0, -6.2), ((270, 3.2, 1.7), (247.5, 2.8, 1.1), (270, 3.8, 0.7)), "bn_raw")
vein("roots_down", (2.6, -5.8), ((292.5, 3.8, 1.7), (270, 4.4, 1.1), (247.5, 2.2, 0.7)))
vein("roots_down", (5.0, -4.0), ((315, 2.4, 1.3), (270, 3.0, 0.9)))
for x, top, bottom, width in ((-2.6, -6.6, -12.4, 0.9), (0.9, -7.0, -14.6, 1.1), (4.2, -6.4, -10.6, 0.7)):
    R.box("roots_down", (x - width / 2, bottom, WALL - 0.45), (x + width / 2, top, WALL + 0.2), "bn_gore")   # what runs out of it
for s, y, deg, length, width, slope in ((1, 1.7, 0, 2.2, 1.7, 0.9), (1, -2.2, 337.5, 2.4, 1.2, -1.1), (-1, 0.9, 180, 2.2, 1.8, -0.8),
                                        (-1, 3.2, 157.5, 2.6, 1.2, 1.3)):
    end = vein("roots_side", (6.0 * s, y), ((deg, length, width),))
    round_the_edge(s, end[1], width, slope)

# ------------------------------------------------------------------ the ball
R.bone("ball", BALL, "turn")                # the animations turn this one
R.bone(H, BALL, "ball")
for half in ((4.4, 2.6, 2.6), (2.6, 4.4, 2.6), (2.6, 2.6, 4.4), (3.8, 3.8, 2.2), (3.8, 2.2, 3.8), (2.2, 3.8, 3.8), (3.2, 3.2, 3.2)):
    R.cbox(H, BALL, tuple(2 * v for v in half), "bn_ball")
FRONT = BALL[2] - 4.4
R.bone("iris", (0, 0, FRONT), H)
R.cbox("iris", (0, 0, FRONT), (5.0, 3.2, 0.3), "bn_void")
R.cbox("iris", (0, 0, FRONT), (3.2, 5.0, 0.3), "bn_void")
R.cbox("iris", (0, 0, FRONT - 0.1), (4.4, 2.2, 0.5), "bn_iris")
R.cbox("iris", (0, 0, FRONT - 0.1), (2.2, 4.4, 0.5), "bn_iris")
R.cbox("iris", (0, 0, FRONT - 0.2), (3.4, 3.4, 0.6), "bn_iris")
R.bone("pupil", (0, 0, FRONT - 0.5), H)
R.cbox("pupil", (0, 0, FRONT - 0.45), (0.9, 2.9, 0.4), "bn_void")
R.cbox("pupil", (0, 0, FRONT - 0.42), (0.5, 3.9, 0.4), "bn_void")
for s, side in SIDES:                       # the teeth of that mouth, folded away inside the ball
    R.bone("teeth_" + side, (0.5 * s, 0, FRONT + 2.4), H)
    for i, (y, length) in enumerate(((1.35, 1.0), (0.5, 1.5), (-0.4, 1.3), (-1.3, 1.1))):
        thorn(R, "teeth_" + side, ((0.5 + 0.1 * (i % 2)) * s, y + 0.2 * s, FRONT + 2.4), length, 0.62, "-x" if s > 0 else "+x",
              mats=("bn_gum", "bn_ivory", "bn_tip"), depth=0.5)


# ------------------------------------------------------------------ the lids
def strip(bone, deg, half, radius, mat, arc=2.5, thick=0.9):
    """A piece of a lid, deg degrees above straight ahead as seen from the middle of the ball."""
    a = math.radians(deg)
    steep = abs(deg) > 45
    lean = deg - math.copysign(90, deg) if steep else deg
    R.cbox(bone, (0, BALL[1] + math.sin(a) * radius, BALL[2] - math.cos(a) * radius), (2 * half, thick, arc) if steep else (2 * half, arc, thick),
           mat, rot=("x", lean) if lean else None)


for bone, sign, grown, needles in (("lid_top", 1, 0.25, ((-3.7, 2.1), (-2.5, 3.0), (-1.2, 3.7), (0.2, 3.3), (1.5, 3.9), (2.8, 2.7), (3.9, 1.8))),
                                   ("lid_low", -1, 0.0, ((-3.2, 1.8), (-1.9, 2.7), (-0.5, 2.3), (0.9, 2.9), (2.2, 2.2), (3.4, 1.6)))):
    R.bone(bone, BALL, "turn", rotation=(TOP, 0, 0) if sign > 0 else (-LOW, 0, 0))
    for i in range(5):
        dark = "bn_hide_dark" if i % 2 else "bn_hide"
        strip(bone, sign * 22.5 * i, 2.5, 5.0 + grown, dark)
        strip(bone, sign * 22.5 * i, 4.0, 4.3 + grown, "bn_hide_dark")
        strip(bone, sign * 22.5 * i, 5.0, 3.2 + grown, dark, arc=2.0)
    edge = math.radians(-7)
    for x, length in needles:               # they grow from its edge and lean out, so that they shut like a trap
        near = 5.0 if abs(x) < 2.5 else 4.4
        at = (x, sign * math.sin(edge) * near, BALL[2] - math.cos(edge) * near - grown)
        thorn(R, bone, at, length, 0.8, "-y" if sign > 0 else "+y", rot=("x", 45.0 * sign), mats=("bn_gum", "bn_ivory", "bn_tip"))
    R.cbox(bone, (0, sign * math.sin(edge) * 5.0, BALL[2] - 5.05 - grown), (4.6, 0.8, 0.9), "bn_gum")       # the wet edge of it

hitbox_and_shadow(R, 17, 17, 8, 2)


# ------------------------------------------------------------------ poses
def lids(top, low=None):
    """How far they are open, in degrees: 0 is shut."""
    low = top * LOW / TOP if low is None else low
    return {"lid_top": (TOP - top, 0, 0), "lid_low": (low - LOW, 0, 0)}


def gaze(right=0.0, up=0.0):
    return {"ball": (-up, right, 0)}


def mouth(wide):
    """Its pupil from a slit (0) to a mouth wide open (1)."""
    pose = {"pupil@s": (1 + 3.6 * wide, 1 + 0.25 * wide, 1)}
    for s, side in SIDES:
        pose["teeth_%s@p" % side] = moved(1.75 * wide * s, 0, 3.15 * min(1.0, wide * 4))
        pose["teeth_%s@s" % side] = 0.6 + 0.5 * wide
    return pose


def sized(flesh=1.0, ball=1.0, lid=1.0, up=1.0, down=1.0, side=1.0):
    return {"flesh@s": flesh, "ball@s": ball, "lid_top@s": lid, "lid_low@s": lid, "roots_up@s": up, "roots_down@s": down, "roots_side@s": side}


def creep(k):
    """The threads: first thin and short, then all there."""
    return (0.3 + 0.7 * k, k, 0.2 + 0.8 * k) if k > 0 else 0.0


# ------------------------------------------------------------------ animations
def _grow():
    a = R.anim("grow", 1.3)
    flow(a, [
        (0.00, merge(sized(0, 0, 0, 0, 0, 0), lids(0))),
        (0.22, merge(sized((0.4, 0.4, 0.3), 0, 0, creep(0.35), creep(0.2), creep(0.3)), lids(0))),
        (0.50, merge(sized((0.9, 0.9, 0.8), 0.45, 0.45, creep(0.8), creep(0.6), creep(0.8)), lids(0))),
        (0.72, merge(sized((1.12, 1.12, 1.1), 0.95, 0.98, creep(1), creep(0.95), creep(1)), lids(0), gaze(0, 24))),
        (0.88, merge(sized(), lids(0), gaze(0, 24))),
        (0.96, merge(sized(), lids(15, 6), gaze(-20, 14))),                      # it opens a little, shuts again,
        (1.04, merge(sized(), lids(3), gaze(-20, 6))),
        (1.16, merge(sized(), lids(74, 56), gaze(0, 0))),                        # and then it is awake
        (1.30, merge(sized(), lids(TOP))),
    ])


def _idle():
    a = R.anim("idle", 4.8, loop="loop", override=False)
    half = lids(33, 25)
    looks = ((0.0, 0, 0), (0.55, 26, 5), (1.25, 30, -8), (1.7, -22, -4), (2.5, -31, 9), (3.1, 6, 15), (3.75, 12, -14), (4.3, 0, 0))
    frames = []
    for (t, right, up), following in zip(looks, looks[1:] + ((4.8, 0, 0),)):    # it does not follow anything, it jumps from place to place
        frames += [(t + (0.05 if t else 0), merge(half, gaze(right, up))), (following[0] - 0.02, merge(half, gaze(right * 1.06, up)))]
    flow(a, frames[:-1] + [(4.8, merge(half, gaze(0, 0)))], dt=0.025)
    for at in (1.62, 3.68, 3.95):                                                # and it blinks when it does
        twitch(a, "lid_top", at, (33, 0, 0), hold=0.04, snap=0.05)
        twitch(a, "lid_low", at, (-25, 0, 0), hold=0.04, snap=0.05)
    a.bake("flesh", "scale", lambda t: (1 + 0.025 * math.sin(TAU * t / 2.4),) * 2 + (1 + 0.05 * math.sin(TAU * t / 2.4),), dt=0.1)


def pulse(t, beat, at, long=0.16):
    """A swell that begins at `at` in each beat."""
    u = (t % beat - at) / long
    return math.sin(math.pi * u) if 0 < u < 1 else 0.0


def _stare():
    a = R.anim("stare", 0.8, loop="loop")
    flow(a, [(0, merge(lids(76, 60), mouth(0))), (0.4, merge(lids(82, 66), mouth(0))), (0.8, merge(lids(76, 60), mouth(0)))])
    # its pupil draws in to a thread, and everything round it throbs, twice as fast as a heart should
    a.bake("pupil", "scale", lambda t: (0.55 + 0.25 * pulse(t, 0.4, 0.05), 1.12, 1), dt=0.05)
    a.bake("iris", "scale", lambda t: (1.12 + 0.08 * pulse(t, 0.4, 0.05),) * 2 + (1,), dt=0.05)
    a.bake("flesh", "scale", lambda t: (1.03 + 0.07 * pulse(t, 0.4, 0.05),) * 2 + (1.05 + 0.12 * pulse(t, 0.4, 0.05),), dt=0.05)
    for bone in ("roots_up", "roots_down", "roots_side"):
        a.bake(bone, "scale", lambda t: (1, 1, 1 + 0.5 * pulse(t, 0.4, 0.14)), dt=0.05)
    jitter(a, "ball", (1.6, 1.6, 1.2), 0, 0.8, seed=3, fade=0.001)


def _shriek():
    a = R.anim("shriek", 1.4, loop="hold")
    out = {"ball@p": moved(0, 0, 2.4)}
    flow(a, [
        (0.00, merge(lids(78, 62), mouth(0), sized())),
        (0.07, merge(lids(58, 44), mouth(0), sized(1.0, 0.9))),                                       # it draws in
        (0.17, merge(lids(112, 96), mouth(1.0), out, sized(1.2, 1.34, 1.08))),                        # and tears itself open
        (0.45, merge(lids(104, 90), mouth(0.86), out, sized(1.12, 1.26, 1.04))),
        (0.80, merge(lids(112, 96), mouth(1.0), out, sized(1.18, 1.32, 1.06))),
        (0.98, merge(lids(100, 84), mouth(0.7), sized(1.1, 1.15))),
        (1.14, merge(lids(30, 24), mouth(0.2), sized((0.8, 0.8, 0.7), 0.6, 0.85, (1, 0.8, 0.8), (1, 0.8, 0.8), (1, 1, 0.8)))),
        (1.27, merge(lids(5), mouth(0), sized((0.5, 0.5, 0.4), 0.2, 0.4, (0.8, 0.4, 0.4), (0.8, 0.4, 0.4), (0.8, 0.8, 0.3)))),
        (1.40, merge(lids(0), mouth(0), sized(0, 0, 0, 0, 0, 0))),
    ], dt=0.025)
    jitter(a, "ball", (7, 7, 9), 0.14, 1.05, seed=11, step=0.04, fade=0.06)
    shake(a, "lid_top", (9, 0, 4), 17, 0.14, 1.05, fade=0.06)
    shake(a, "lid_low", (7, 0, 4), 19, 0.14, 1.05, seed=1.0, fade=0.06)
    jitter(a, "flesh", (0, 0, 5), 0.14, 1.05, seed=5, step=0.04, fade=0.06)


def _burst():
    a = R.anim("burst", 0.35, loop="hold")
    flow(a, [
        (0.00, merge(lids(TOP), sized())),
        (0.05, merge(lids(20, 12), {"ball@p": moved(0, 0, -1.2)}, sized((1.1, 1.1, 0.7), (1.3, 1.3, 0.6)))),    # pushed in,
        (0.11, merge(lids(118, 104), {"ball@p": moved(0, 0, 2.6)}, sized((1.3, 1.3, 1.2), (1.5, 1.5, 1.7), 1.15))),
        (0.15, merge(lids(124, 110), {"ball@p": moved(0, 0, 3.0)}, sized((1.25, 1.25, 1.0), 0.0, 1.1))),        # and gone
        (0.25, merge(lids(70, 40), {"ball@p": moved(0, 0, 3.0)}, sized((0.8, 0.8, 0.5), 0.0, 0.7, (1, 0.7, 0.6), (1, 0.8, 0.6), (1, 1, 0.5)))),
        (0.35, merge(lids(40, 10), {"ball@p": moved(0, 0, 3.0)}, sized(0, 0, 0, 0, 0, 0))),
    ], dt=0.0125)


for animation in (_grow, _idle, _stare, _shriek, _burst):
    animation()

if __name__ == "__main__":
    R.export(visible_box=(3, 3, 0))
    sys.exit(1 if me_validate.validate(R.name) else 0)
