#!/usr/bin/env python3
"""The Blood Night giant (cc_bn_giant): a burnt, starved thing more than ten blocks tall. It
stands hunched on long legs, wide in the shoulder and drawn in at the waist, its arms hanging out from its
body and ending in sickle claws, a small dark grey skull of a head under a crest of spikes. It is skin,
muscle and bone: nothing on it is a plate or a ring, nothing on it glows but its red eyes and its throat,
and its chest is only a chest. It is very fast, and it runs the way a man sprints. It goes on all fours,
squeezes through holes, digs itself into the ground head first and climbs walls.

Front is -Z, the model's right is +X. The parts are built standing straight and their rest turns pose them.

    BN_SHAPE=1     write the body only, without animations (quick, to look at its shape)
    BN_ONLY=a,b    write only these animations
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_bn_kit import (BLADE, SIDES, TAU, Arm, Curve, Leg, claw, flow, hitbox_and_shadow,  # noqa: E402,F401
                           jitter, lock, me_validate, merge, moved, new_rig, plant, point_down, point_up,
                           pose_point, reach, seg, shake, side_box, smooth, still, stutter, thorn, toe, tooth,
                           turned, twist, twitch, upright)
import me_rig  # noqa: E402
from me_rig import Anim, clamp, euler_zyx, mat_mul, mat_vec, vadd, vlen, vlerp, vmul, vnorm, vsub  # noqa: E402,F401

R = new_rig("cc_bn_giant")
H = "hi_head"                          # its jaw, its eyes and its quills turn with it: with h_head they would stay behind
SHAPE_ONLY = bool(os.environ.get("BN_SHAPE"))
ONLY = tuple(x for x in os.environ.get("BN_ONLY", "").split(",") if x)


def out(s):
    return "+x" if s > 0 else "-x"


def tear(bone, x, top, bottom, front, wide):
    """Where the skin has split and the muscle under it shows: ragged, widest in its middle, never a stripe.
    front is how far forward the skin it lies on is."""
    third = (top - bottom) / 3.0
    for i, (part, dx) in enumerate(((0.45, 0.5), (1.0, 0.0), (0.6, -0.6))):
        w = wide * part
        R.box(bone, (x + dx - w / 2, top - (i + 1) * third - (0.4 if i < 2 else 0.0), front - 0.6),
              (x + dx + w / 2, top - i * third, front + 0.6), "bn_raw")


# ------------------------------------------------------------------ pelvis
R.bone("hips", (0, 86, 6), "turn")
R.box("hips", (-9.5, 78.5, 1), (9.5, 89.5, 12), "bn_hide_dark")
R.box("hips", (-6, 73, 2.5), (6, 79.5, 10.5), "bn_hide")
for y, w in ((79.5, 1.6), (84.5, 2.1)):
    R.box("hips", (-w, y, 11.6), (w, y + 3.4, 14.2), "bn_knob")                   # the end of its spine, under the skin
for x0, x1, y0, z0, mat in ((-5.5, -3.2, 60, 4, "bn_raw"), (2.4, 4.6, 56, 7, "bn_hide"), (-1.2, 1.2, 63, 9.5, "bn_raw"),
                            (4.8, 6.4, 64, 3.5, "bn_hide_dark"), (-3.4, -1.8, 66, 8, "bn_hide_dark")):
    R.box("hips", (x0, y0, z0), (x1, 73.5, z0 + 1.4), mat)                        # torn strips hanging between the legs
for s, side in SIDES:
    # the wing of its hip, standing out under the skin
    side_box(R, "hips", s, 6, 17, 86, 90.5, 0.5, 12.5, "bn_hide", rot=("z", -22.5 * s), origin=(6 * s, 90.5, 6))

# ------------------------------------------------------------------ waist: nothing in it, drawn in under the ribs
# One line from the ribs in to the waist and out again to the hips: no step in it, and nothing that could be
# a ring or a post.
R.bone("belly", (0, 90, 6), "hips", rotation=(-6, 0, 0))
R.box("belly", (-5.8, 87.5, 1.6), (5.8, 111, 11), "bn_hide_dark")                 # the hollow of it
for s, side in SIDES:
    # its flanks: falling in from the last rib,
    side_box(R, "belly", s, 3.2, 7.4, 97, 110.5, 0.6, 12, "bn_hide", rot=("z", -22.5 * s), origin=(7.4 * s, 97, 6))
    # and spreading again on to the hips
    side_box(R, "belly", s, 3.4, 7.4, 86.5, 97.6, 0.9, 11.6, "bn_hide_dark", rot=("z", 22.5 * s),
             origin=(7.4 * s, 97.3, 6))
for y, w in ((90, 1.7), (95.5, 2.1), (101, 1.5), (106.5, 1.9)):
    R.box("belly", (-w, y, 10.6), (w, y + 3.4, 13.6), "bn_knob")                  # its spine, standing up under the skin

# ------------------------------------------------------------------ chest: only a chest, starved, the ribs showing through the skin
# Nothing on it is square to anything else: the front of the ribs is narrow with the corners behind it cut
# away, the breast above it falls back to the neck, the sides fall in to the waist.
R.bone("chest", (0, 110, 6), "belly", rotation=(-10, 0, 0))
R.box("chest", (-12.5, 108, -2.4), (12.5, 126, 16), "bn_ribs")                    # the barrel of its ribs
R.box("chest", (-7.4, 107.5, -6.2), (7.4, 125.6, -1.8), "bn_ribs")                # and the front of it
R.box("chest", (-20.5, 125.5, 0.3), (20.5, 140, 17.8), "bn_hide")                 # the width of its shoulders
R.box("chest", (-14, 139, 0.4), (14, 144, 17), "bn_hide")
R.box("chest", (-8.5, 142, -1.5), (8.5, 148, 15.5), "bn_hide_dark")               # the root of the neck
R.box("chest", (-12, 124, 15), (12, 142.5, 21.5), "bn_hide_dark")                 # the hump of its back
for i, (y, z) in enumerate(((110, 16), (116, 16), (122, 16.4), (128.5, 21), (134, 21), (139.4, 20.4))):
    w = 2.3 - 0.25 * (i % 3)                                                       # its spine: no two knobs the same
    R.box("chest", (-w, y, z), (w, y + 3.7 - 0.3 * (i % 2), z + 2.6 + 0.4 * (i % 2)), "bn_knob")
for s, side in SIDES:
    # the corner of the ribs, cut away, with the ribs running on round it
    side_box(R, "chest", s, 6.15, 13.75, 108, 125.4, -3.6, -0.4, "bn_ribs_" + side, rot=("y", -45 * s),
             origin=(9.95 * s, 116, -3.6))
    # its breast: flat muscle falling back from the ribs to the root of the neck, one side hanging lower
    low, front = (124.6, -6.3) if s > 0 else (125.7, -5.9)
    side_box(R, "chest", s, 0, 15.5, low, low + 16.3, front, front + 6.6, "bn_hide", rot=("x", 22.5),
             origin=(0, low, front))
    side_box(R, "chest", s, 7, 25, 139.5, 145.5, 0, 16.5, "bn_hide", rot=("z", -22.5 * s), origin=(7 * s, 145.5, 8))
    # its sides, falling in from the armpit to the waist
    side_box(R, "chest", s, 11.5, 17.5, 107.5, 128, -1.5, 15.4, "bn_hide_dark", rot=("z", -22.5 * s),
             origin=(14.5 * s, 118, 6))
    side_box(R, "chest", s, 5.5, 17.5, 125.5, 138, 17.2, 19.2, "bn_hide_dark")    # shoulder blade

# spines down the back, each on its own bone so that they can bristle
FINS = (("fin_1", "chest", (0, 144, 14.5), 15, (0, 0.85, 0.53)), ("fin_2", "chest", (0, 135, 21.5), 18, (0, 0.6, 0.8)),
        ("fin_3", "chest", (0, 123, 19), 15, (0, 0.42, 0.9)), ("fin_4", "chest", (0, 113, 17.5), 11, (0, 0.3, 0.95)),
        ("fin_5", "belly", (0, 100, 13.5), 8, (0, 0.2, 0.98)))
for name, parent, at, length, way in FINS:
    R.bone(name, at, parent)
    thorn(R, name, (at[0], at[1] - 1.5, at[2]), length, 3.6, "+y", depth=length * 0.4)
    point_up(R, name, way)

# ------------------------------------------------------------------ neck and head
R.bone("neck", (0, 145, 4), "chest", rotation=(4, 0, 0))
R.box("neck", (-3.4, 143, 0.6), (3.4, 155, 7.4), "bn_hide_dark")
for s, side in SIDES:
    side_box(R, "neck", s, 2.2, 4.8, 143.5, 154.6, -0.2, 3.4, "bn_cord")          # the cords of its neck
    side_box(R, "neck", s, 2.6, 4.4, 144, 153.5, 4.4, 8, "bn_hide")
R.box("neck", (-1.6, 144.5, -0.8), (1.6, 153.5, 0.8), "bn_raw")                   # its throat, laid open
for y in (145.5, 150):
    R.box("neck", (-1.9, y, 8.2), (1.9, y + 3, 10.4), "bn_knob")

R.bone(H, (0, 153.5, 2), "neck")
R.box(H, (-7.5, 160, -9), (7.5, 170, 9.5), "bn_skull")                            # the vault of the skull
R.box(H, (-6, 169.6, -7), (6, 171.4, 8), "bn_skull_dark")
R.box(H, (-6.6, 153.6, -3), (6.6, 160.4, 8.6), "bn_skull_dark")                   # and its base
R.box(H, (-8.2, 163.4, -12), (8.2, 165.8, -8.6), "bn_skull")                      # brow
R.box(H, (-7.9, 157.2, -10.2), (7.9, 163.6, -9.1), "bn_void")                     # the dark its eyes sit in
R.box(H, (-1.2, 156.6, -12.2), (1.2, 163.8, -9.8), "bn_skull")                    # bridge of the nose
R.box(H, (-5.6, 150.4, -12.2), (5.6, 157.6, -3), "bn_skull_dark", faces={"down": "bn_coal"})    # upper jaw
R.box(H, (-0.6, 155.6, -12.5), (0.6, 157, -12.1), "bn_void")                      # the hole where a nose was
R.box(H, (-1.3, 153.4, -12.5), (1.3, 155.8, -12.1), "bn_void")
R.box(H, (-5.8, 150.2, -12.4), (5.8, 151.4, -9.6), "bn_gum")                      # gums, drawn back
R.box(H, (-3.8, 143.8, -1.7), (3.8, 150.4, -0.9), "bn_coal")                      # the fire down its throat
for s, side in SIDES:
    side_box(R, H, s, 5.2, 8.6, 154.6, 157.4, -11.8, -1, "bn_skull")              # cheekbone
    side_box(R, H, s, 7.3, 8.9, 157.2, 163.6, -9.4, -5.5, "bn_skull_dark")        # the rim of the socket
    tooth(R, H, (5.2 * s, 150.5, -11.4), 6.6, "-y", width=1.3, depth=1.4)         # a long fang at each corner
    for z, n in ((-9.4, 3.2), (-7.4, 2.4), (-5.4, 3.0)):
        tooth(R, H, (5.2 * s, 150.5, z), n, "-y", width=1.1, depth=1.0)
for x, n in ((-3.5, 3.6), (-2.1, 5.2), (-0.7, 3.0), (0.7, 4.0), (2.1, 4.6), (3.5, 3.2)):
    tooth(R, H, (x, 150.5, -11.6), n, "-y", width=1.0, depth=1.2)

# the jaw: one hinge to drop it, and two halves that can part. It hangs a little open.
R.bone("jaw", (0, 154, 1.5), H, rotation=(-10, 0, 0))
R.box("jaw", (-3.8, 143.9, -10), (3.8, 144.9, 0.6), "bn_gum")                     # the skin between the halves
R.box("jaw", (-1.3, 144.9, -9.4), (1.3, 145.8, -0.5), "bn_raw")                   # tongue
for s, side in SIDES:
    half = "jaw_" + side
    R.bone(half, (5.8 * s, 150, 1.5), "jaw")
    side_box(R, half, s, 5.1, 6.9, 145.2, 155, -1.6, 2.6, "bn_skull")             # where it hinges
    side_box(R, half, s, 3.9, 6.4, 143.4, 146.6, -10.4, 1.2, "bn_skull")          # the bone of the jaw
    side_box(R, half, s, 0.3, 4.4, 143, 146.4, -13, -9.6, "bn_skull_dark")        # its half of the chin
    side_box(R, half, s, 0.3, 3.2, 142.8, 144.6, -13.2, -10.6, "bn_raw")          # what has dried on it
    thorn(R, half, (2.4 * s, 143.2, -11.4), 5, 2.2, "-y")
    thorn(R, half, (5.9 * s, 145.6, 1.6), 5.5, 2.4, "+z", rot=("y", 22.5 * s))    # a barb at the corner of the jaw
    for z, n in ((-8.4, 2.6), (-6.4, 3.4), (-4.4, 2.4)):
        tooth(R, half, (4.45 * s, 146.5, z), n, "+y", width=1.0, depth=1.0)
    for x, n in ((1.4, 4.2), (2.8, 3.0), (4.0, 4.6)):
        tooth(R, half, (x * s, 146.3, -10.4), n, "+y", width=1.0, depth=1.1)

# its eyes: no ball, no lid, only a small red light a long way back in each socket
for s, side in SIDES:
    ex = 4.5 * s
    R.bone("eye_" + side, (ex, 160.4, -10.4), H)
    R.box("eye_" + side, (ex - 1.5, 158.9, -10.45), (ex + 1.5, 161.9, -10.25), "bn_halo")
    R.box("eye_" + side, (ex - 0.7, 159.7, -10.9), (ex + 0.7, 161.1, -10.3), "bn_eye")

# the crest: long quills swept back over its skull
R.bone("crown", (0, 169.5, 3), H, rotation=(22, 0, 0))
for z, n, w, lean in ((-5.5, 17, 3.0, 0), (-1.5, 25, 3.6, 0), (3.5, 32, 4.0, 22.5), (8, 24, 3.4, 45)):
    thorn(R, "crown", (0, 170.6, z), n, w, "+y", rot=("x", lean) if lean else None, depth=w * 1.4)
for s, side in SIDES:
    thorn(R, "crown", (3.8 * s, 170.2, -3.5), 16, 2.6, "+y", rot=("z", -22.5 * s))
    thorn(R, "crown", (5.6 * s, 169.6, 2), 21, 2.8, "+y", rot=("z", -45 * s))
    thorn(R, "crown", (4.4 * s, 170.2, 6.5), 14, 2.4, "+y", rot=("z", -22.5 * s))
    thorn(R, "crown", (6.6 * s, 167, -2), 11, 2.2, "+y", rot=("z", -45 * s))
upright(R, H, 10)

# ------------------------------------------------------------------ shoulders and arms
GROW = {"r": (1.0, 1.0, 0.86, 1.1, 1.0), "l": (0.82, 1.1, 1.0, 0.9, 1.16)}          # no two of its spikes are alike
for s, side in SIDES:
    sh, arm, fore, hand = "shoulder_" + side, "arm_" + side, "forearm_" + side, "hand_" + side
    grow = GROW[side]
    R.bone(sh, (18.5 * s, 138, 6), "chest")
    # the cap of the shoulder, slung from the collar and falling away outward
    side_box(R, sh, s, 19, 36, 126.5, 143, -2.5, 14.5, "bn_hide", rot=("z", -22.5 * s), origin=(19 * s, 143, 6))
    side_box(R, sh, s, 16, 27.5, 127, 139.5, -1.5, 13.5, "bn_hide_dark")
    thorn(R, sh, (27 * s, 139.2, 6), 31 * grow[0], 7.0, "+y", rot=("z", -22.5 * s))
    thorn(R, sh, (25.5 * s, 138.9, 12.5), 19 * grow[1], 5.4, "+y", rot=("x", 22.5))
    thorn(R, sh, (25 * s, 139.2, -0.5), 12.5 * grow[2], 4.4, "+y", rot=("x", -22.5))
    thorn(R, sh, (33 * s, 136, 6), 19 * grow[3], 5.6, "+y", rot=("z", -45 * s))
    thorn(R, sh, (21.5 * s, 140.6, 7), 12 * grow[4], 4.0, "+y")
    upright(R, sh, 2, -9 * s)                                                     # shoulders that hang

    ax = 29.5 * s
    R.bone(arm, (ax, 137, 6), sh)
    R.box(arm, (ax - 4, 96, 2), (ax + 4, 138, 10), "bn_hide_dark")                # bone, with the skin shrunk on to it
    R.box(arm, (ax - 5.8, 116, 0.2), (ax + 5.8, 136, 11.8), "bn_hide")            # what muscle it has left, high on the arm
    R.box(arm, (ax - 4.9, 105, 1.1), (ax + 4.9, 118, 10.9), "bn_hide_dark")
    tear(arm, ax + 1.4 * s, *((133, 118, 0.2, 3.4) if s > 0 else (117, 107, 1.1, 2.6)))
    point_down(R, arm, (0.64 * s, -0.72, -0.27))

    R.bone(fore, (ax, 97, 6), arm)
    R.box(fore, (ax - 4.8, 93, 1), (ax + 4.8, 100.5, 11), "bn_cord")              # the knot of its elbow
    thorn(R, fore, (ax, 98, 10), 17 * grow[2], 5.2, "+y", rot=("x", 22.5))        # and the spur that grows from it
    R.box(fore, (ax - 5.4, 78, 0.6), (ax + 5.4, 94, 11.4), "bn_hide")             # the muscle below the elbow
    R.box(fore, (ax - 4.4, 67, 1.6), (ax + 4.4, 80, 10.4), "bn_hide_dark")
    R.box(fore, (ax - 3.6, 58, 2.4), (ax + 3.6, 69, 9.6), "bn_cord")              # skinned to the wrist, and wet
    for y, n in ((85.5, 11.5 * grow[3]), (74.5, 7.5 * grow[1])):                  # spurs of bone down the outside
        thorn(R, fore, (ax + 4.2 * s, y, 6), n, 4.2, out(s), rot=("z", 22.5 * s), depth=2.4)
    point_down(R, fore, (-0.16 * s, -0.86, -0.48))

    R.bone(hand, (ax, 59, 6), fore)
    R.box(hand, (ax - 4.4, 54, 2.4), (ax + 4.4, 60.5, 9.6), "bn_cord")            # wrist
    R.box(hand, (ax - 8, 46, 2.6), (ax + 8, 56, 10.4), "bn_gore")                 # a palm as wide as a door, wet with what it has been into
    # the back of its hand is the same burnt skin as its arm, over all of it: the wet is only underneath
    R.box(hand, (ax - 8.5, 46.6, 0.8), (ax + 8.5, 57.2, 5.6), "bn_hide_dark")
    R.box(hand, (ax - 6, 52.5, 0.2), (ax + 6, 59, 4.6), "bn_hide")                # and the cords that work its claws
    for i, off in enumerate((-6.0, 0.0, 6.0)):
        f = "finger_%s%d" % (side, i + 1)
        fx = ax + off * s
        R.bone(f, (fx, 47, 6), hand, rotation=(-6, 0, 1.7 * off * s))
        R.box(f, (fx - 2.1, 38, 3.8), (fx + 2.1, 48.5, 8.2), "bn_cord", faces={"south": "bn_gore"})
        R.box(f, (fx - 2.6, 44.4, 0.3), (fx + 2.6, 48.9, 5.4), "bn_knob")         # knuckle
        claw(R, f, (fx, 39, 6), ((12, 3.8), (11, 3.1), (10, 2.4), (9, 1.6)), mats=BLADE)
    th = "thumb_" + side
    tx = ax - 8.2 * s
    R.bone(th, (tx, 56, 5.5), hand, rotation=(-10, 0, -34 * s))
    R.box(th, (tx - 2.2, 46, 3.2), (tx + 2.2, 57, 7.8), "bn_cord", faces={"south": "bn_gore"})
    claw(R, th, (tx, 47, 5.5), ((10, 3.4), (9, 2.6), (8, 1.7)), mats=("bn_claw", "bn_ivory", "bn_wet_tip"))
    point_down(R, hand, (-0.10 * s, -0.92, -0.38))
    twist(R, hand, -45 * s)

# ------------------------------------------------------------------ legs
THIGH, SHIN, FOOT = 40, 38, 14
LEGS = []
for s, side in SIDES:
    th, sn, ft, to = "thigh_" + side, "shin_" + side, "foot_" + side, "toes_" + side
    hx = 14 * s
    R.bone(th, (hx, 82, 6), "hips")
    R.box(th, (hx - 4.6, 41, 1.4), (hx + 4.6, 84, 10.6), "bn_hide_dark")          # bone, with the skin shrunk on to it
    R.box(th, (hx - 7, 62, -1.4), (hx + 7, 84, 13), "bn_hide")                    # the muscle of its thigh, wasting toward the knee
    R.box(th, (hx - 5.6, 50, -0.2), (hx + 5.6, 64, 11.8), "bn_hide_dark")
    tear(th, hx + 1.2 * s, *((80, 65, -1.4, 3.2) if s > 0 else (63, 51.5, -0.2, 4.0)))
    point_down(R, th, (0.24 * s, -0.90, -0.38))

    R.bone(sn, (hx, 42, 6), th)
    R.box(sn, (hx - 5, 38, -1.2), (hx + 5, 46, 9), "bn_cord")                     # the knot of its knee
    thorn(R, sn, (hx, 43.5, -0.6), 10.5, 4.4, "-z", rot=("x", 45))
    R.box(sn, (hx - 3.4, 5, 2.2), (hx + 3.4, 40, 8.8), "bn_hide_dark")            # shin
    R.box(sn, (hx - 4.8, 22, 4.6), (hx + 4.8, 39, 12.6), "bn_hide")               # what calf it has
    R.box(sn, (hx - 3.9, 12, 5.2), (hx + 3.9, 24, 11.2), "bn_hide_dark")
    R.box(sn, (hx - 1.2, 3.5, 9.4), (hx + 1.2, 14, 10.8), "bn_raw")               # the cord at the back of its heel
    point_down(R, sn, (0.03 * s, -0.915, 0.40))

    R.bone(ft, (hx, 4, 6), sn)
    R.box(ft, (hx - 5, 0.5, 1), (hx + 5, 7, 11.4), "bn_cord")                     # ankle
    R.box(ft, (hx - 5.2, -11.5, 1.2), (hx + 5.2, 2, 9.6), "bn_hide_dark")         # the arch of the foot
    R.box(ft, (hx - 4.8, -1, 8), (hx + 4.8, 5.5, 16.5), "bn_hide")                # heel
    thorn(R, ft, (hx, 4.5, 14), 8, 4, "+y", rot=("x", 22.5))                      # a spur behind the ankle
    upright(R, ft, -65)                                                           # square to the floor, heel behind

    R.bone(to, (hx, -10, 6), ft)
    R.box(to, (hx - 6.4, -15.3, -2.5), (hx + 6.4, -9.6, 8.6), "bn_hide_dark")
    for dx in (-4.4, 0.0, 4.4):
        toe(R, to, (hx + dx, -12.7, -1.5), 9 if dx else 11, 4.0, 4.6, deg=-22.5 if dx > 0 else 22.5 if dx < 0 else 0,
            nail=9, mat="bn_hide")
    upright(R, to)
    LEGS.append(Leg(R, side, th, sn, ft, to))

hitbox_and_shadow(R, 44, 170, 150, 76)
ARM = {side: Arm(R, side, "shoulder_" + side, "arm_" + side, "forearm_" + side, "hand_" + side) for s, side in SIDES}
ARMS = list(ARM.values())
LEG = {leg.side: leg for leg in LEGS}
FIN_NAMES = tuple(f[0] for f in FINS)
REST_HEAD = R.transform(H)[0]


REACH = ARM["r"].length                 # how far a wrist gets from its shoulder with the arm straight


# ------------------------------------------------------------------ poses
# Turning a part's x bows it forward (or swings a hanging part back), y turns it to the model's right,
# z rolls its right side up. The helpers below hide those signs.
def arm(side, fwd=0.0, out=0.0, bend=0.0, roll=0.0):
    """fwd and out swing the upper arm, roll turns it about itself (which swings a bent forearm forward),
    bend closes the elbow further than it is at rest."""
    s = 1 if side == "r" else -1
    return {"arm_" + side: (-fwd, roll * s, out * s), "forearm_" + side: ARM[side].bend(bend)}


def hand(side, back=0.0, curl=0.0, splay=0.0, thumb=None, ripple=0.0):
    """back bends the wrist the way the knuckles face; curl closes the claws, splay fans them."""
    s = 1 if side == "r" else -1
    pose = {"hand_" + side: (-back, 0, 0), "thumb_" + side: (curl * 0.8 if thumb is None else thumb, 0, -splay * 1.3 * s)}
    for i in (1, 2, 3):
        pose["finger_%s%d" % (side, i)] = (curl + ripple * (i - 2), 0, splay * (i - 2) * s)
    return pose


def both(fn, *args, **kw):
    return merge(fn("r", *args, **kw), fn("l", *args, **kw))


def spine(lean=0.0, turn=0.0, tilt=0.0):
    return {"belly": (0.45 * lean, 0.4 * turn, 0.4 * tilt), "chest": (0.55 * lean, 0.6 * turn, 0.6 * tilt)}


def shrug(up=0.0):
    return {"shoulder_r": (0, 0, up), "shoulder_l": (0, 0, -up)}


def fins(lift=0.0, spread=0.0):
    return {name: (lift * (1 - 0.1 * i), 0, spread * (1 if i % 2 else -1)) for i, name in enumerate(FIN_NAMES)}


def quills(lift=0.0):
    return {"crown": (lift, 0, 0)}


def jaws(gape=0.0, split=0.0):
    """gape drops the jaw (it hangs 10 open at rest, so -10 shuts it); split parts its two halves."""
    return {"jaw": (gape, 0, 0), "jaw_r": (0, split, 0), "jaw_l": (0, -split, 0)}


def eyes(look=(0.0, 0.0), lids=1.0, size=1.0):
    """look = (right, up) from -2 to 2; lids 1 lit, 0 out; size swells or shrinks the lights."""
    pose = {}
    for s, side in SIDES:
        pose["eye_%s@p" % side] = moved(look[0] * 0.9, look[1] * 0.8, 0)
        pose["eye_%s@s" % side] = (size, size * lids, 1)
    return pose


def path(a, side, *points):
    """A wrist's way through [(time, where)]. where is "home" (hanging as at rest from wherever the shoulder
    is by then), ("to", (out, up, forward), stretch) for that far along that way from the shoulder (stretch 1
    is the whole arm), or a spot (x, y, z) in the world, given for the right arm, which holds the hand on
    something while the body moves."""
    s = 1 if side == "r" else -1
    bone = "arm_" + side
    pivot = R.bones[bone].pivot
    home = vsub(ARM[side].home, R.point(bone, None, 0, pivot))

    def joint(t):
        return R.point(bone, a, t, pivot)

    offs, spots, held = [], [], []
    for t, p in points:
        j = joint(t)
        if p == "home":
            off, k = home, 0.0
        elif p[0] == "to":
            off, k = vmul(vnorm((p[1][0] * s, p[1][1], -p[1][2])), REACH * p[2]), 0.0
        else:
            off, k = vsub((p[0] * s, p[1], p[2]), j), 1.0
        offs.append((t, off))
        spots.append((t, vadd(j, off)))
        held.append((t, k))
    off_at, spot_at, held_at = Curve(offs), Curve(spots), Curve(held)

    def fn(t):
        k = held_at(t)
        free = vadd(joint(t), off_at(t))
        return free if k <= 0.0 else vlerp(free, spot_at(t), min(1.0, k))
    return fn


def flat(side, tilt=0.0, splay=0.0, roll=0.0):
    """How a hand is turned when it lies palm down with its claws forward: tilt drops the claws below the
    wrist, splay turns them outward, roll lifts the hand's outer edge."""
    s = 1 if side == "r" else -1
    return euler_zyx(90 - tilt, -splay * s, roll * s)


def held(matrix, *points):
    """For reach(hands=): the hand is kept turned to matrix in the world, as firmly as [(time, 0 to 1)] says."""
    firm = Curve(list(points))
    return lambda t: (matrix, clamp(firm(t)))


def squat(a, lift=0.22):
    """Feet where they stand, the heels coming off the floor as the hips sink."""
    def make(leg):
        def fn(t):
            return leg.home, lift * max(0.0, -a.value("hips", "position", t)[1]), 0.0
        return fn
    return {leg.side: make(leg) for leg in LEGS}


def bake(a, bone, fn, channel="rotation", dt=0.1, tol=0.12):
    a.bake(bone, channel, fn, dt=dt, tol=tol)


# A leg that does not stand under it (crawling, climbing, head down) is worked out like an arm: from where the
# foot is and which way the knee points.
LIMB = {side: Arm(R, side, "hips", "thigh_" + side, "shin_" + side, "foot_" + side) for s, side in SIDES}


def sole(side, heel=0.0, out=0.0, roll=0.0):
    """How a foot is turned in the world. heel tips it up on to its ball (90 stands it on its toes, -90 lays it
    against a wall in front of it), out turns the toes outward."""
    s = 1 if side == "r" else -1
    return euler_zyx(-heel, -out * s, roll * s)


def knees(a, feet, dt=0.05, loop=False, tol=0.4):
    """feet[side](t) -> (where the ball of the foot is, how the foot is turned, how its toes are, which way its
    knee points), all in the world. Returns how far a foot misses at the most."""
    ankles, soles, poles = {}, {}, {}
    for leg in LEGS:
        fn, arch = feet[leg.side], vsub(leg.ball, leg.ankle)
        ankles[leg.side] = lambda t, fn=fn, leg=leg, arch=arch: vsub(
            fn(t)[0], mat_vec(mat_mul(fn(t)[1], leg.foot_rest), arch))
        soles[leg.side] = lambda t, fn=fn, leg=leg: (mat_mul(fn(t)[1], leg.foot_rest), 1.0)
        poles[leg.side] = lambda t, fn=fn: fn(t)[3]
    miss = reach(R, a, list(LIMB.values()), ankles, dt=dt, drivers=("root", "turn"), loop=loop, hands=soles,
                 poles=poles, tol=tol)
    for leg in LEGS:
        lock(R, a, leg.toes, lambda t, fn=feet[leg.side], leg=leg: mat_mul(fn(t)[2], leg.toes_rest), dt=dt, tol=tol)
    return miss


def climbing(side, tilt=0.0, splay=0.0, roll=0.0):
    """How a hand is turned when it holds on to a wall in front of it: claws up, tilt drives them into it."""
    s = 1 if side == "r" else -1
    return euler_zyx(180 - tilt, -splay * s, roll * s)


def cue(a, at, name, right=0.0, up=0.0, forward=0.0):
    a.cues.append({"at": at, "name": name, "x": right, "y": up, "z": forward})


def check(a, legs=0.0, arms=0.0):
    if legs > 1.0 or arms > 1.5:
        print("   %s: a foot misses by %.1f, a wrist by %.1f %s" % (a.name, legs, arms, getattr(reach, "at", "")))
    jump, between = getattr(reach, "jump", (0.0, None)), getattr(reach, "between", (0.0, None))
    slip = getattr(plant, "between", (0.0, None))
    if os.environ.get("BN_DEBUG") and jump[0] > 60.0:
        print("   %s: an arm turns %.0f degrees in one step %s" % (a.name, jump[0], jump[1]))
    if between[0] > 2.5:
        print("   %s: a wrist strays %.1f between two keys %s" % (a.name, between[0], between[1]))
    if slip[0] > 2.5:
        print("   %s: a foot strays %.1f between two keys %s" % (a.name, slip[0], slip[1]))
    reach.jump = reach.between = plant.between = (0.0, None)


TRAIL = {"fin_1": 0.03, "fin_2": 0.06, "fin_3": 0.09, "fin_4": 0.12, "fin_5": 0.15, "crown": 0.05, "finger": 0.05,
         "thumb": 0.05}
ANIMS = []


def animation(name):
    def add(fn):
        ANIMS.append((name, fn))
        return fn
    return add


# ------------------------------------------------------------------ idle: it breathes, its claws work, its head jerks
@animation("idle")
def _idle():
    a = R.anim("idle", 6.0, loop="loop", override=False)

    def breath(t, lag=0.0):
        return math.sin(TAU * (t / 3.0 - lag))

    def drift(t, lag=0.0):
        return math.sin(TAU * (t / 6.0 - lag))

    # nothing alive stands square: its weight is on one leg, one shoulder hangs, its head is a little over
    bake(a, "hips", lambda t: moved(2.4 + 1.8 * drift(t, 0.1), -1.0 + 0.7 * breath(t, 0.04), 0), "position", tol=0.04)
    bake(a, "hips", lambda t: (0, 0, 2.0 + 1.4 * drift(t, 0.1)))
    bake(a, "belly", lambda t: (-0.8 * breath(t, 0.03), 0.8 * drift(t), -1.5 - 0.7 * drift(t, 0.1)))
    bake(a, "chest", lambda t: (-2.2 * breath(t), 4.0 + 1.4 * drift(t, 0.06), -2.5 - 0.7 * drift(t, 0.1)))
    bake(a, "neck", lambda t: (1.2 * breath(t, 0.05), -2.0, 0))
    bake(a, H, lambda t: (2.0 + 1.0 * breath(t, 0.08) + 1.5 * drift(t, -0.16), -7.0 - 4.0 * drift(t, 0.14),
                          6.0 + 2.0 * drift(t, -0.05)))
    twitch(a, H, 1.7, (0, 5, -12), hold=0.42, snap=0.05)                # its head jerks over, stays, jerks back
    twitch(a, H, 4.35, (-3, -8, 9), hold=0.3, snap=0.05)
    bake(a, "jaw", lambda t: (2.0 - 3.0 * breath(t, 0.12), 0, 0))
    bake(a, "crown", lambda t: (1.8 * breath(t, 0.15), 0, 0))
    for i, name in enumerate(FIN_NAMES):
        bake(a, name, lambda t, i=i: (2.6 * breath(t, 0.06 * (i + 1)), 0, 1.2 * drift(t, 0.07 * i)))
    for s, side in SIDES:
        ph = 0.0 if s > 0 else 0.37
        hang, fore = (2.0, 3.0) if s > 0 else (4.0, -6.0)   # the left shoulder is the lower one, and that arm hangs further forward
        bake(a, "shoulder_" + side, lambda t, s=s, hang=hang: (0, 0, hang + 1.6 * s * breath(t, 0.03)))
        bake(a, "arm_" + side, lambda t, s=s, ph=ph, fore=fore: (fore + 1.4 * breath(t, 0.1 + ph * 0.2), 0,
                                                                1.4 * s * breath(t, 0.06)))
        bake(a, "forearm_" + side, lambda t, side=side, ph=ph: ARM[side].bend(1.5 - 2.6 * breath(t, 0.2 + ph * 0.3)))
        bake(a, "hand_" + side, lambda t, ph=ph: (2.0 * breath(t, 0.3 + ph), 0, 0))
        for i in (1, 2, 3):
            bake(a, "finger_%s%d" % (side, i), lambda t, i=i, ph=ph: (4 + 10 * breath(t, 0.11 * i + ph), 0, 0), tol=0.3)
        bake(a, "thumb_" + side, lambda t, ph=ph: (4 + 7 * breath(t, 0.5 + ph), 0, 0), tol=0.3)
    for at in (2.9, 3.1, 3.3):
        twitch(a, "finger_l1", at, (-24, 0, 0), hold=0.03, snap=0.04)
    glance = Curve([(0, (0, 0)), (1.68, (0, 0)), (1.76, (1.6, -0.4)), (2.2, (1.6, -0.4)), (2.3, (0, 0)), (4.33, (0, 0)),
                    (4.4, (-1.8, 0.3)), (4.75, (-1.8, 0.3)), (4.85, (0, 0)), (6, (0, 0))])
    for s, side in SIDES:
        bake(a, "eye_" + side, lambda t: moved(glance(t)[0] * 0.9, glance(t)[1] * 0.8, 0), "position", dt=0.025,
             tol=0.02)
    check(a, plant(R, a, LEGS, squat(a), dt=0.1, loop=True, tol=0.05))


# ------------------------------------------------------------------ watch: dead still, while its head rolls over too far
@animation("watch")
def _watch():
    a = R.anim("watch", 8.0, loop="loop")
    # drawn up to its full height, but still not square: its weight on one leg, one shoulder lower, one arm forward
    loom = merge({"hips@p": moved(2.4, 3.5, 0), "hips": (0, 0, 2), "neck": (-3, 0, 0), H: (5, 0, 0)}, spine(-9),
                 {"belly": (-4.05, 0, -1.5), "chest": (-4.95, 4, -2.5), "shoulder_r": (0, 0, -1), "shoulder_l": (0, 0, 5)},
                 jaws(-6), quills(-4), arm("r", -3, -4, 4), arm("l", 6, -2, 7), hand("r", 0, -12, 7),
                 hand("l", 4, -4, 5), fins(-6))
    flow(a, [(0, loom), (a.length, loom)])
    roll = Curve([(0, 0), (1.2, 0), (5.2, 54), (6.3, 60), (6.38, -7), (6.52, 2.5), (6.7, 0), (8, 0)])
    bake(a, H, lambda t: (5 + 4 * roll(t) / 60, 9 * roll(t) / 60, roll(t)), dt=0.02, tol=0.15)
    bake(a, "neck", lambda t: (-3, 2 * roll(t) / 60, 0.3 * roll(t)), dt=0.02, tol=0.15)
    drop = Curve([(0, -6), (6.3, -6), (6.42, 16), (7.5, -6), (8, -6)])
    bake(a, "jaw", lambda t: (drop(t), 0, 0), dt=0.02, tol=0.15)
    # only its eyes move: they find you, leave you, come back, and draw in to two points while its head goes over
    dim, pin = dict(size=0.85), dict(size=0.5)
    flow(a, [(0, eyes(**dim)), (1.6, eyes(**dim)), (1.68, eyes((1.8, 0), **dim)), (2.5, eyes((1.8, 0), **dim)),
             (2.58, eyes((-1.8, 0.4), **dim)), (3.4, eyes((-1.8, 0.4), **dim)), (3.48, eyes((0, -0.6), **dim)),
             (4.4, eyes((0, -0.6), **pin)), (6.3, eyes((0, -0.6), size=0.4)), (6.38, eyes(size=1.5)),
             (7.2, eyes(**dim)), (8, eyes(**dim))], dt=0.02)
    flow(a, [(0, {}), (4.5, {}), (4.6, {"finger_r1": (-26, 0, 0)}), (4.68, {"finger_r1": (10, 0, 0)}),
             (4.8, {"finger_r1": (-22, 0, 0)}), (4.88, {"finger_r1": (10, 0, 0)}), (5.15, {}), (8, {})], dt=0.02)
    still(a, ("hips", "belly", "chest", "crown") + FIN_NAMES, loom)
    check(a, plant(R, a, LEGS, dt=0.5, loop=True, tol=0.05))
    cue(a, 4.68, "click", 3.6, 1.6, 2.0)
    cue(a, 4.88, "click", 3.6, 1.6, 2.0)
    cue(a, 6.34, "crack", 0, 9.8, 1.4)


# ------------------------------------------------------------------ walk: a heavy stride, two steps in 2.4 s, its head never moving
STRIDE = 52.0      # how far a foot travels on the floor: it covers 2.3 blocks a second at normal speed
SWING = -12.0      # how far the upper arms turn about themselves, which swings the hanging forearms (- is back)


@animation("walk")
def _walk():
    a = R.anim("walk", 2.4, loop="loop", override=False)

    def step(leg, phase):
        home = leg.home

        def fn(t):
            u = (t / a.length + phase) % 1.0
            if u < 0.6:                                     # standing on it while the body passes over
                k = u / 0.6
                land = 1 - smooth(seg(k, 0.0, 0.16))        # the heel comes down first
                push = smooth(seg(k, 0.66, 1.0))            # and leaves the floor first
                return ((home[0], home[1] + 4.6 * land, home[2] - STRIDE / 2 + STRIDE * k), 34 * push - 14 * land,
                        -14 * land)
            p = (u - 0.6) / 0.4                             # carrying it forward
            lift = 11 * max(0.0, math.sin(math.pi * p)) ** 0.8
            heel = 34 * (1 - smooth(seg(p, 0.0, 0.5))) - 14 * smooth(seg(p, 0.55, 1.0))
            droop = (26 * math.sin(math.pi * min(1.0, p / 0.6)) * (1 - smooth(seg(p, 0.5, 0.8)))
                     - 14 * smooth(seg(p, 0.6, 1.0)))
            return ((home[0], home[1] + lift + 4.6 * smooth(seg(p, 0.75, 1.0)), home[2] + STRIDE / 2 - STRIDE * smooth(p)),
                    heel, droop)
        return fn

    def stride(t):
        return TAU * t / a.length

    bake(a, "hips", lambda t: moved(3.4 * math.sin(stride(t) + 0.25), -4.2 - 2.6 * math.cos(2 * stride(t) - 0.5), 0),
         "position", dt=0.05, tol=0.06)
    bake(a, "hips", lambda t: (4 + 1.5 * math.cos(2 * stride(t) - 0.9), -8 * math.cos(stride(t)),
                               3.2 * math.sin(stride(t) + 0.2)), dt=0.05)
    bake(a, "belly", lambda t: (2, 5 * math.cos(stride(t)), -1.6 * math.sin(stride(t) + 0.2)), dt=0.05)
    bake(a, "chest", lambda t: (3 + 2.2 * math.cos(2 * stride(t) - 1.1), 9 * math.cos(stride(t) - 0.15),
                                -2.2 * math.sin(stride(t) + 0.2)), dt=0.05)
    bake(a, "neck", lambda t: (-1.5 * math.cos(2 * stride(t) - 1.3), 0, 0), dt=0.05)
    bake(a, "jaw", lambda t: (3 + 3 * math.cos(2 * stride(t) - 1.0), 0, 0), dt=0.05)
    bake(a, "crown", lambda t: (2.4 * math.cos(2 * stride(t) - 1.6), 0, 0), dt=0.05)
    for i, name in enumerate(FIN_NAMES):
        bake(a, name, lambda t, i=i: (2.5 * math.cos(2 * stride(t) - 1.2 - 0.25 * i), 0,
                                      4 * math.sin(stride(t) - 0.35 * i)), dt=0.05)
    for s, side in SIDES:
        w0 = 0.0 if s > 0 else math.pi                      # the right arm goes back as the right foot goes forward
        bake(a, "shoulder_" + side, lambda t, s=s, w0=w0: (3 * math.cos(stride(t) + w0), 0,
                                                           2 * s * math.cos(2 * stride(t) - 1.0)), dt=0.05)
        bake(a, "arm_" + side, lambda t, s=s, w0=w0: (7 * math.cos(stride(t) + w0 - 0.2),
                                                      SWING * s * math.cos(stride(t) + w0 - 0.5),
                                                      s * (-3 + 2.5 * math.cos(2 * stride(t) - 0.8))), dt=0.05)
        bake(a, "forearm_" + side, lambda t, side=side, w0=w0: ARM[side].bend(4 - 5 * math.cos(2 * stride(t) + w0)),
             dt=0.05)
        bake(a, "hand_" + side, lambda t, w0=w0: (7 * math.cos(stride(t) + w0 - 1.2), 0, 0), dt=0.05)
        for i in (1, 2, 3):
            bake(a, "finger_%s%d" % (side, i), lambda t, i=i, w0=w0: (6 + 9 * math.cos(stride(t) + w0 - 1.6 - 0.25 * i),
                                                                     0, 0), dt=0.05, tol=0.3)
        bake(a, "thumb_" + side, lambda t, w0=w0: (5 + 6 * math.cos(stride(t) + w0 - 2.0), 0, 0), dt=0.05, tol=0.3)
    check(a, plant(R, a, LEGS, {"r": step(LEG["r"], 0.0), "l": step(LEG["l"], 0.5)}, dt=0.05, loop=True, tol=0.3))
    aim = mat_mul(euler_zyx(-4, 0, 0), REST_HEAD)           # the head stays on you while the body under it walks
    lock(R, a, H, lambda t: aim)
    a.speed = round(STRIDE / 0.6 / a.length / 16, 2)
    cue(a, 0.0, "step", 1.5, 0, 1.9)
    cue(a, 1.2, "step", -1.5, 0, 1.9)


# ------------------------------------------------------------------ run: the way a man sprints, and at a sprinter's rate. It lands on the ball of the foot under itself, drives off behind, and between two feet nothing of it is on the floor; its arms pump at its sides and its head never moves
RUN = 266.0        # units a second: more than sixteen blocks
PACE = 0.4         # seconds for two strides: five footfalls a second, which is what a sprinter does
DOWN = 0.3125      # the part of a stride a foot spends on the floor (ten of the 32 moments it is worked out at)
NARROW = 8.5       # how far from its middle a foot lands: nearly on one line, as a runner's do
AHEAD = 11.5       # and how far in front of its own hip
RISE, BOB = 6.5, 2.6    # how much taller it runs than it stands, and how far it rises and falls on each stride
SPRING, STRIKE = 175.0, 140.0       # how fast a foot comes up off the floor and goes down on to it, units a second
# A leg coming forward, by how far through that it is: (thigh ahead of straight down, bend of the knee, how
# far the foot is tipped up on to its ball), in degrees, as seen from the side. The heel flicks up behind,
# the knee drives through, the shin unfolds, and the foot is already going back when it meets the floor.
CARRY = ((0.06, -5, 36, 54), (0.132, 1, 56, 66), (0.22, 9.5, 80, 82), (0.316, 19.5, 101, 96), (0.41, 30, 113, 92),
         (0.50, 39.5, 115, 80), (0.59, 46, 106, 62), (0.684, 48, 90, 42), (0.78, 42, 69, 26), (0.868, 29.5, 46.5, 14),
         (0.94, 18.8, 33, 11))
# The foot while it is on the floor, by how far through the whole stride: it comes down on the ball, the heel
# sinks as the weight comes on, then it rolls up on to the toes.
TREAD = ((0.0, 12), (0.09, 9.5), (0.16, 11), (0.23, 22), (0.28, 34), (DOWN, 46))


@animation("run")
def _run():
    a = R.anim("run", PACE, loop="loop", override=False)
    fine = a.length / 32                                    # every tick of the game is one of these moments
    lead = DOWN / 2 - 0.125                                 # the game shows eight moments of this: so placed, they
    mid = DOWN / 2                                          # are the middle of each stance and of each flight
    travel = RUN * DOWN * a.length                          # how far the floor goes by under a planted foot

    def stride(t, side="r"):
        """How far a leg is through its stride: 0 as its foot lands, DOWN as it leaves the floor."""
        return (t / a.length + lead + (0.5 if side == "l" else 0.0)) % 1.0

    def when(u, side="r"):
        """The other way round: the moment at which that leg is so far through."""
        return ((u - lead - (0.5 if side == "l" else 0.0)) % 1.0) * a.length

    def beat(t, peak, twice=False):
        """1 when the right leg is `peak` of the way through its stride and -1 half a stride later; twice: once
        for each foot."""
        return math.cos((2 if twice else 1) * TAU * (t / a.length + lead - peak))

    held = merge({"neck": (-6, 0, 0)}, eyes(size=0.9))
    flow(a, [(0, held), (a.length, held)])
    # It runs tall, on legs that are nearly straight: lowest as a foot takes its weight, highest in the air.
    # The hips turn with the leg that is coming forward, the chest turns the other way with the arms.
    bake(a, "hips", lambda t: moved(1.5 * beat(t, mid), RISE - BOB * beat(t, mid, True), 4), "position", dt=fine, tol=0.04)
    bake(a, "hips", lambda t: (7 + 1.5 * beat(t, DOWN, True), -6 * beat(t, DOWN + 0.5), 3 * beat(t, mid + 0.02)), dt=fine)
    bake(a, "belly", lambda t: (-2.5, 5 * beat(t, DOWN + 0.5), -1.5 * beat(t, mid + 0.02)), dt=fine)
    bake(a, "chest", lambda t: (-4 + 1.2 * beat(t, 0.10, True), 10 * beat(t, DOWN + 0.52), -2 * beat(t, mid + 0.02)),
         dt=fine)
    # what hangs from it is a moment behind it
    bake(a, "jaw", lambda t: (14 + 3 * beat(t, mid + 0.07, True), 0, 0), dt=fine)
    bake(a, "crown", lambda t: (-10 + 3 * beat(t, mid + 0.09, True), 0, 0), dt=fine)
    for i, name in enumerate(FIN_NAMES):
        bake(a, name, lambda t, i=i: (-7 * (1 - 0.1 * i) + 3 * beat(t, mid + 0.07 + 0.03 * i, True), 0,
                                      2.5 * beat(t, mid + 0.25 + 0.05 * i)), dt=fine)

    # ---- legs. On the floor a foot is pinned to it. In the air the leg is folded as CARRY says, starting
    # from the way it was folded as it left the floor and ending the way it will be as it lands.
    heel = Curve([(u + n, v) for n in (-1, 0, 1)
                  for u, v in TREAD + tuple((DOWN + (1 - DOWN) * p, tip) for p, _, _, tip in CARRY)])

    def sole(leg, tip):
        """From the ankle to the ball of the foot, when the foot is tipped that far up."""
        return mat_vec(mat_mul(euler_zyx(-tip, 0, 0), leg.foot_rest), vsub(leg.ball, leg.ankle))

    def bent(hip, ball, off):
        """How a leg is folded, seen from the side, with the ball of its foot there: (thigh, knee)."""
        back, drop = ball[2] - off[2] - hip[2], hip[1] - ball[1] + off[1]
        far = min(math.hypot(back, drop), (THIGH + SHIN) * 0.9995)
        knee = 180 - math.degrees(math.acos(clamp((THIGH ** 2 + SHIN ** 2 - far ** 2) / (2 * THIGH * SHIN), -1.0, 1.0)))
        gap = math.acos(clamp((THIGH ** 2 + far ** 2 - SHIN ** 2) / (2 * THIGH * far), -1.0, 1.0))
        return math.degrees(math.atan2(-back, drop) + gap), knee

    def put(hip, thigh, knee, off):
        """And the other way: where the ball of the foot is (its height, its z) with the leg folded so."""
        th, sh = math.radians(thigh), math.radians(thigh - knee)
        return (hip[1] - THIGH * math.cos(th) - SHIN * math.cos(sh) + off[1],
                hip[2] - THIGH * math.sin(th) - SHIN * math.sin(sh) + off[2])

    def hip(side, t):
        return R.point("thigh_" + side, a, t, R.bones["thigh_" + side].pivot)

    under = sum(hip(side, fine * i)[2] for s, side in SIDES for i in range(32)) / 64     # where its hips are, front to back

    def step(leg):
        side = leg.side
        s = 1 if side == "r" else -1
        floor = leg.home[1]
        # the toes as they stand: how far each corner of them is in front of the ball of the foot and above it
        corners = [vsub(v, leg.home) for v in R.vertices([leg.toes], None, 0.0)]

        def planted(u, up=0.0):                             # the floor goes back under it dead straight: no sliding
            return (NARROW * s, floor + up, under - AHEAD + travel * u / DOWN)

        def fold(u, up=0.0):
            return bent(hip(side, when(u, side)), planted(u if u < 0.5 else u - 1.0, up), sole(leg, heel(u % 1.0)))

        # It leaves the floor going back at the floor's speed and springing up off it, and it comes down on
        # to the floor the same way: the foot never slides, and it strikes.
        e = 0.004
        off, land = fold(DOWN), fold(0.0)
        carry = Curve([(0.0, off)] + [(p, (thigh, knee)) for p, thigh, knee, _ in CARRY] + [(1.0, land)])
        after, before = fold(DOWN + e, SPRING * e * a.length), fold(1.0 - e, STRIKE * e * a.length)
        for i in (0, 1):
            carry.ms[i][0] = (after[i] - off[i]) / e * (1 - DOWN)
            carry.ms[i][-1] = (land[i] - before[i]) / e * (1 - DOWN)

        def droop(tip, p, height):
            """The toes spring straight as the foot leaves the floor, but they are the last of it to leave:
            they are never turned further down than the floor under them lets them."""
            want = 0.65 * max(0.0, tip - 12.0) * smooth(seg(p, 0.0, 0.15))
            room = height - 0.6 - min(6.0, 0.5 * (height - floor))
            for _ in range(60):
                c, sn = math.cos(math.radians(want)), math.sin(math.radians(want))
                if want <= 0.0 or min(v[1] * c + v[2] * sn for v in corners) + room >= 0.0:
                    break
                want = max(0.0, want - 1.5)
            return want

        def fn(t):
            u = stride(t, side)
            tip = heel(u)
            if u < DOWN:
                return planted(u), tip, 0.0
            p = (u - DOWN) / (1 - DOWN)
            thigh, knee = carry(p)
            y, z = put(hip(side, t), thigh, knee, sole(leg, tip))
            y = max(y, floor)
            wide = NARROW + 2.5 * math.sin(math.pi * p) ** 2            # it swings round the leg that is standing
            return (wide * s, y, z), tip, droop(tip, p, y)
        fn.carry = carry
        return fn

    # ---- arms: elbows bent square and held in to the body, driven from the shoulder. An arm is furthest
    # forward as the foot on its own side leaves the floor behind, which is when the other knee is highest.
    def pump(side):
        """Returns where the wrist is, which way the upper arm points, and the swing itself (1 in front, -1
        behind; late: so much later, for what trails)."""
        s = 1 if side == "r" else -1
        pivot = R.bones["arm_" + side].pivot
        peak = DOWN + 0.01 + (0.0 if side == "r" else 0.5)

        def swing(t, late=0.0):
            return beat(t, peak + late)

        def ways(t):
            k, after = swing(t), swing(t, 0.08)             # the forearm is a moment behind the arm that carries it
            lift = math.radians(-16 + 36 * k)               # the upper arm: this far forward of straight down
            fold = lift + math.radians(86 + 9 * after)      # the forearm likewise: the elbow is tighter in front
            wide = math.radians(15 - 3 * k)
            upper = (math.sin(wide) * s, -math.cos(wide) * math.cos(lift), -math.cos(wide) * math.sin(lift))
            lower = (-0.02 * (1 + k) * s, -math.cos(fold), -math.sin(fold))      # in front the hand comes in a little
            return upper, vnorm(lower)

        def wrist(t):
            upper, lower = ways(t)
            return vadd(R.point("arm_" + side, a, t, pivot),
                        vadd(vmul(upper, ARM[side].upper), vmul(lower, ARM[side].lower)))

        return wrist, lambda t: ways(t)[0], swing

    paths, poles = {}, {}
    for s, side in SIDES:
        paths[side], poles[side], swing = pump(side)
        bake(a, "shoulder_" + side, lambda t, s=s, swing=swing: (0, 0, s * (3 + 1.5 * swing(t))), dt=fine)
        # its hands are held like blades, the way a sprinter holds his: the claws lie along the arm, a little
        # more closed as they come up in front, a little more open as they trail
        bake(a, "hand_" + side, lambda t, swing=swing: (-1 + 3 * swing(t, 0.10), 0, 0), dt=fine)
        for i in (1, 2, 3):
            bake(a, "finger_%s%d" % (side, i), lambda t, i=i, s=s, swing=swing: (-13 + 2 * swing(t, 0.09 + 0.02 * i), 0,
                                                                                 4 * (i - 2) * s), dt=fine, tol=0.3)
        bake(a, "thumb_" + side, lambda t, s=s, swing=swing: (2 + 3 * swing(t, 0.11), 0, -4 * s), dt=fine, tol=0.3)
    steps = {leg.side: step(leg) for leg in LEGS}
    legs = plant(R, a, LEGS, steps, dt=fine, loop=True, tol=0.1)
    arms = reach(R, a, ARMS, paths, dt=fine, loop=True, poles=poles, tol=0.4)
    check(a, legs, arms)
    aim = euler_zyx(-7, 0, 0)                               # the head does not bob: it stays on you
    lock(R, a, H, lambda t: aim, dt=fine)
    a.speed = round(RUN / 16, 2)
    cue(a, round(when(0.0, "r"), 3), "step", NARROW / 16, 0, (AHEAD - under) / 16)
    cue(a, round(when(0.0, "l"), 3), "step", -NARROW / 16, 0, (AHEAD - under) / 16)
    _run.made = (a, steps, stride, when, hip)
    # how its arms pump, for what it does while it runs: where each wrist is as seen from its shoulder, and which way the elbow points
    _run.pump = {side: (lambda t, side=side: vsub(paths[side](t), R.point("arm_" + side, a, t, R.bones["arm_" + side].pivot)), poles[side])
                 for s, side in SIDES}


# ------------------------------------------------------------------ hunt: down on all fours, and faster still
SCUTTLE = 58.0     # how far a hand or foot travels on the floor: nine blocks a second


@animation("hunt")
def _hunt():
    a = R.anim("hunt", 0.8, loop="loop")

    def gait(t):
        return TAU * t / a.length

    low = merge({"hips@p": moved(0, -30, 14), "hips": (48, 0, 0), "neck": (-38, 0, 0)}, spine(58), shrug(8),
                quills(12), jaws(30, 10), eyes(size=0.75))
    flow(a, [(0, low), (a.length, low)])
    bake(a, "hips", lambda t: moved(2.2 * math.sin(gait(t)), -30 + 2.8 * math.cos(2 * gait(t) - 0.6), 14), "position",
         dt=0.05, tol=0.06)
    bake(a, "hips", lambda t: (48 + 2.5 * math.cos(2 * gait(t)), -7 * math.cos(gait(t)), 4 * math.sin(gait(t))), dt=0.05)
    bake(a, "belly", lambda t: (26.1, 4 * math.cos(gait(t)), 0), dt=0.05)
    bake(a, "chest", lambda t: (31.9 + 2.5 * math.cos(2 * gait(t) - 1.0), 9 * math.cos(gait(t)),
                                -5 * math.sin(gait(t))), dt=0.05)
    for i, name in enumerate(FIN_NAMES):
        bake(a, name, lambda t, i=i: (24 * (1 - 0.1 * i) + 5 * math.cos(2 * gait(t) - 0.5 * i), 0,
                                      5 * (1 if i % 2 else -1)), dt=0.05)

    def foot(leg, phase):
        s = 1 if leg.side == "r" else -1
        home = (30.0 * s, leg.home[1], 26.0)                # its legs drive from behind it, knees clear of the floor

        def fn(t):
            u = (t / a.length + phase) % 1.0
            if u < 0.5:
                k = u / 0.5
                return ((home[0], home[1], home[2] - SCUTTLE / 2 + SCUTTLE * k), 12 + 34 * smooth(seg(k, 0.4, 1.0)), 0.0)
            p = (u - 0.5) / 0.5
            up = max(0.0, math.sin(math.pi * p))
            return ((home[0], home[1] + 9 * up, home[2] + SCUTTLE / 2 - SCUTTLE * smooth(p)),
                    46 - 34 * smooth(seg(p, 0.3, 1.0)), 20 * up)
        return fn

    grid = [a.length * i / 16 for i in range(16)]
    joints = [R.point("arm_r", a, t, R.bones["arm_r"].pivot) for t in grid]
    mid = (sum(j[1] for j in joints) / 16, sum(j[2] for j in joints) / 16)
    if os.environ.get("BN_DEBUG"):
        print("   hunt: shoulders at height %.1f, %.1f ahead" % (mid[0], -mid[1]))

    def paw(side, phase):
        s = 1 if side == "r" else -1
        home = (47.0 * s, 12.0, mid[1] - 8.0)

        def fn(t):
            u = (t / a.length + phase) % 1.0
            if u < 0.5:
                return (home[0], home[1], home[2] - SCUTTLE / 2 + SCUTTLE * u / 0.5)
            p = (u - 0.5) / 0.5
            return (home[0], home[1] + 16 * max(0.0, math.sin(math.pi * p)), home[2] + SCUTTLE / 2 - SCUTTLE * smooth(p))
        return fn

    def carried(side, phase):
        """0 while a hand bears weight, rising to 1 and back while it is carried forward."""
        def fn(t):
            u = (t / a.length + phase) % 1.0
            return max(0.0, math.sin(math.pi * (u - 0.5) / 0.5)) if u >= 0.5 else 0.0
        return fn

    phases = {"r": 0.0, "l": 0.5}
    lie = {}
    for s, side in SIDES:
        up = carried(side, phases[side])
        # palm down and claws forward on the floor; the claws come off it first and stab back down last
        lie[side] = lambda t, side=side, up=up: (flat(side, 32 - 24 * up(t), 14), 1.0)
        for i in (1, 2, 3):
            bake(a, "finger_%s%d" % (side, i), lambda t, up=up, i=i, s=s: (-54 + 10 * up(t), 0, 12 * (i - 2) * s),
                 dt=0.05, tol=0.3)
        bake(a, "thumb_" + side, lambda t, up=up, s=s: (-34 + 10 * up(t), 0, -16 * s), dt=0.05, tol=0.3)
    legs = plant(R, a, LEGS, {"r": foot(LEG["r"], 0.55), "l": foot(LEG["l"], 0.05)}, dt=0.05, loop=True, tol=0.3)
    arms = reach(R, a, ARMS, {side: paw(side, phases[side]) for s, side in SIDES}, dt=0.05, loop=True, hands=lie)
    check(a, legs, arms)
    aim = euler_zyx(-6, 0, 0)                               # whatever the body does, the face comes straight at you
    lock(R, a, H, lambda t: aim, dt=0.05)
    jitter(a, H, (1.5, 2.0, 3.0), 0.0, a.length, seed=2.0, step=0.05, fade=0.04)
    a.speed = round(SCUTTLE / 0.5 / a.length / 16, 2)
    for at, name, x in ((0.0, "scrape", 2.9), (0.4, "scrape", -2.9)):
        cue(a, at, name, x, 0, 4.0)


# How it is when it is down on all fours, and where its hands and feet are then. What it does like that begins and ends there.
LOW = merge({"hips@p": moved(0, -33, 14), "hips": (48, 0, 0), "neck": (-38, 0, 0)}, spine(58), shrug(8), quills(2), jaws(0), eyes(size=0.75))


def on_fours(a):
    """One hand further ahead than the other, and one foot further back: it is ready to go."""
    ahead = -R.point("arm_r", a, 0, R.bones["arm_r"].pivot)[2]
    paws = {"r": (50.0, 12.0, -ahead - 22.0), "l": (44.0, 12.0, -ahead + 6.0)}
    feet = {"r": lambda t: ((29.0, LEG["r"].home[1], 38.0), 26.0, 0.0), "l": lambda t: ((-31.0, LEG["l"].home[1], 14.0), 16.0, 0.0)}
    return paws, feet


# ------------------------------------------------------------------ crouch: down on all fours and not moving, but for its breath, its head and one claw
@animation("crouch")
def _crouch():
    a = R.anim("crouch", 4.0, loop="loop")

    def breath(t, lag=0.0):
        return math.sin(TAU * (t / 2.0 - lag))

    def drift(t, lag=0.0):
        return math.sin(TAU * (t / 4.0 - lag))

    flow(a, [(0, LOW), (a.length, LOW)])
    bake(a, "hips", lambda t: moved(3.0 * drift(t), -33 + 1.2 * breath(t, 0.1), 14), "position", tol=0.05)
    bake(a, "hips", lambda t: (48, 2.0 * drift(t, 0.1), 3.0 + 1.5 * drift(t)))
    bake(a, "belly", lambda t: (26.1 - 2.0 * breath(t), 2.0 * drift(t, 0.05), 0))
    bake(a, "chest", lambda t: (31.9 + 2.6 * breath(t, 0.04), 5.0 * drift(t, 0.12), -3.0 - 2.0 * drift(t)))
    bake(a, "jaw", lambda t: (5 - 5 * breath(t, 0.12), 0, 0))
    for i, name in enumerate(FIN_NAMES):
        bake(a, name, lambda t, i=i: (12 * (1 - 0.1 * i) + 4 * breath(t, 0.07 * (i + 1)), 0, 4 * (1 if i % 2 else -1)))
    spots, feet = on_fours(a)
    paws = {side: path(a, side, (0, spots[side]), (a.length, spots[side])) for s, side in SIDES}
    tap = Curve([(0, 0), (2.3, 0), (2.42, 1), (2.48, 0), (2.7, 0), (2.82, 1), (2.88, 0), (4, 0)])
    for s, side in SIDES:
        for i in (1, 2, 3):
            bake(a, "finger_%s%d" % (side, i), lambda t, i=i, s=s, side=side: (
                -54 + 2 * breath(t, 0.1 * i) - (26 * tap(t) if side == "r" and i == 1 else 0), 0, 12 * (i - 2) * s), dt=0.05, tol=0.3)
        bake(a, "thumb_" + side, lambda t, s=s: (-34, 0, -16 * s), dt=0.1, tol=0.3)
    legs = plant(R, a, LEGS, feet, dt=0.1, loop=True, tol=0.1)
    arms = reach(R, a, ARMS, paws, dt=0.1, loop=True, hands={side: (lambda t, side=side: (flat(side, 32, 14), 1.0)) for s, side in SIDES},
                 tol=0.2)
    check(a, legs, arms)
    # its face goes slowly from one side to the other, and jerks over on the way
    lock(R, a, H, lambda t: euler_zyx(-6, -13 * drift(t, 0.2), -7 * drift(t, 0.05)), dt=0.1, tol=0.2)
    twitch(a, H, 1.3, (0, 7, 16), hold=0.34, snap=0.05)
    twitch(a, H, 3.3, (-3, -6, -12), hold=0.24, snap=0.05)
    for at in (2.48, 2.88):
        cue(a, at, "tap", 2.6, 0, 6.6)


# ------------------------------------------------------------------ flat: through a hole that is far too small for it, elbows and knees sticking up beside its back
SLITHER = 32.0     # how far a hand or foot travels on the floor: four blocks a second
LAID = 64.0        # how far behind the middle of its tunnel its hips are, so that its face is where the tunnel is
LYING = merge({"hips@p": moved(0, -57, 6 - LAID), "hips": (87, 0, 0), "neck": (-44, 0, 0)}, spine(8), shrug(34), quills(-40),
              jaws(16, 6), fins(-34), eyes(size=0.8))


@animation("flat")
def _flat():
    a = R.anim("flat", 1.0, loop="loop")

    def gait(t, lag=0.0):
        return TAU * (t / a.length - lag)

    flow(a, [(0, LYING), (a.length, LYING)])
    # its whole body winds from side to side, the hips first and the shoulders after them
    bake(a, "hips", lambda t: moved(3.0 * math.sin(gait(t)), -57 + 1.4 * math.cos(2 * gait(t)), 6 - LAID), "position", dt=0.05, tol=0.06)
    bake(a, "hips", lambda t: (87, 7 * math.sin(gait(t)), 5 * math.sin(gait(t, 0.1))), dt=0.05)
    bake(a, "belly", lambda t: (3.6, 4 * math.sin(gait(t, 0.15)), 8 * math.sin(gait(t, 0.1))), dt=0.05)
    bake(a, "chest", lambda t: (4.4 + 2.0 * math.cos(2 * gait(t, 0.1)), 7 * math.sin(gait(t, 0.2)), 9 * math.sin(gait(t, 0.2))), dt=0.05)
    for i, name in enumerate(FIN_NAMES):
        bake(a, name, lambda t, i=i: (-34 + 4 * math.cos(2 * gait(t, 0.05 * i)), 0, 6 * math.sin(gait(t, 0.1 * i))), dt=0.05)

    def drag(phase):
        """How far back a limb is, from 0 to 1, and how far off the floor: it pulls for a little more than half the time."""
        def fn(t):
            u = (t / a.length + phase) % 1.0
            if u < 0.5:
                return u / 0.5, 0.0
            p = (u - 0.5) / 0.5
            return 1 - smooth(p), max(0.0, math.sin(math.pi * p))
        return fn

    grid = [a.length * i / 16 for i in range(16)]
    ahead = sum(R.point("arm_r", a, t, R.bones["arm_r"].pivot)[2] for t in grid) / 16
    paws, lie, elbows, feet = {}, {}, {}, {}
    for s, side in SIDES:
        pull, push = drag(0.0 if s > 0 else 0.5), drag(0.5 if s > 0 else 0.0)
        paws[side] = lambda t, s=s, pull=pull: ((25.0 + 3.0 * pull(t)[1]) * s, 9.0 + 9.0 * pull(t)[1], ahead - 57.0 + SLITHER * pull(t)[0])
        lie[side] = lambda t, side=side, pull=pull: (flat(side, 18 - 20 * pull(t)[1], 6), 1.0)
        elbows[side] = lambda t, s=s: (0.06 * s, 0.98, 0.2)
        for i in (1, 2, 3):
            bake(a, "finger_%s%d" % (side, i), lambda t, pull=pull, i=i, s=s: (-38 + 26 * pull(t)[1], 0, 9 * (i - 2) * s), dt=0.05, tol=0.3)
        bake(a, "thumb_" + side, lambda t, s=s: (-24, 0, -10 * s), dt=0.1, tol=0.3)

        def foot(t, s=s, side=side, push=push):
            back, up = push(t)
            ball = ((21.0 + 3.0 * up) * s, 3.0 + 7.0 * up, LAID + 37.0 + SLITHER * back)
            return ball, sole(side, 64 + 12 * back, 24), sole(side, 6 + 20 * up, 24), (0.14 * s, 0.98, 0.1)
        feet[side] = foot
    arms = reach(R, a, ARMS, paws, dt=0.05, loop=True, hands=lie, poles=elbows, tol=0.3)
    check(a, 0, arms)
    check(a, knees(a, feet, loop=True))
    lock(R, a, H, lambda t: euler_zyx(2, 5 * math.sin(gait(t, 0.3)), 9 * math.sin(gait(t, 0.25))), dt=0.05)
    jitter(a, H, (1.5, 2.0, 3.0), 0.0, a.length, seed=9.0, step=0.05, fade=0.04)
    a.speed = round(SLITHER / 0.5 / a.length / 16, 2)
    cue(a, 0.0, "scrape", 2.0, 0, 3.4)
    cue(a, 0.5, "scrape", -2.0, 0, 3.4)


# ------------------------------------------------------------------ burrow: straight down head first, throwing the ground out behind it
@animation("burrow")
def _burrow():
    a = R.anim("burrow", 0.5, loop="loop")
    fine = 0.025

    def gait(t, lag=0.0):
        return TAU * (t / a.length - lag)

    deep = merge({"hips@p": moved(0, 44, 0), "hips": (166, 0, 0), "neck": (-26, 0, 0)}, spine(10), shrug(10), quills(-34), jaws(34, 10),
                 fins(-20), eyes(size=1.2), both(hand, 0, 0, 8))
    flow(a, [(0, deep), (a.length, deep)])
    bake(a, "hips", lambda t: moved(2.5 * math.sin(gait(t)), 44 + 2.5 * math.cos(2 * gait(t)), 0), "position", dt=fine, tol=0.06)
    bake(a, "hips", lambda t: (166 + 2 * math.cos(2 * gait(t)), 0, 5 * math.sin(gait(t))), dt=fine)
    bake(a, "belly", lambda t: (4.5, 8 * math.sin(gait(t, 0.05)), 0), dt=fine)
    bake(a, "chest", lambda t: (5.5, 15 * math.sin(gait(t, 0.1)), 0), dt=fine)
    where = R.point("arm_r", a, 0, R.bones["arm_r"].pivot)
    if os.environ.get("BN_DEBUG"):
        print("   burrow: shoulders at height %.1f, %.1f ahead" % (where[1], -where[2]))

    def dig(side, phase):
        s = 1 if side == "r" else -1
        # down in front of its face, through under it, out behind it, and round the outside to the front again
        way = Curve([(0.0, (20, 38, -42)), (0.16, (15, 22, -26)), (0.30, (11, 16, -2)), (0.44, (17, 34, 24)), (0.62, (26, 56, 18)),
                     (0.80, (28, 60, -20)), (1.0, (20, 38, -42))])
        claws = Curve([(0.0, -16), (0.12, 4), (0.32, 30), (0.46, 34), (0.62, 10), (0.86, -20), (1.0, -16)])

        def fn(t):
            x, y, z = way((t / a.length + phase) % 1.0)
            return (x * s, y, z)
        return fn, lambda t: claws((t / a.length + phase) % 1.0)

    paws = {}
    for s, side in SIDES:
        paws[side], claws = dig(side, 0.0 if s > 0 else 0.5)
        bake(a, "hand_" + side, lambda t, claws=claws: (0.8 * claws(t), 0, 0), dt=fine)
        for i in (1, 2, 3):
            bake(a, "finger_%s%d" % (side, i), lambda t, i=i, s=s, claws=claws: (claws(t), 0, 6 * (i - 2) * s), dt=fine, tol=0.3)
        bake(a, "thumb_" + side, lambda t, s=s, claws=claws: (0.7 * claws(t), 0, -8 * s), dt=fine, tol=0.3)
    check(a, 0, reach(R, a, ARMS, paws, dt=fine, loop=True, tol=0.4, poles={side: (lambda t, s=s: (0.4 * s, 0.5, 0.77)) for s, side in SIDES}))
    # what is still above the ground kicks, and holds on to the walls of the hole
    feet = {}
    for s, side in SIDES:
        def foot(t, s=s, side=side):
            k = math.sin(gait(t, 0.0 if s > 0 else 0.5))
            ball = ((20 + 3 * k) * s, 186 + 8 * k, -20 - 16 * k)
            turn = mat_mul(sole(side, 0, 20), euler_zyx(160 + 14 * k, 0, 0))
            return ball, turn, turn, (0.2 * s, 0.1, 0.97)
        feet[side] = foot
    check(a, knees(a, feet, dt=fine, loop=True))
    lock(R, a, H, lambda t: euler_zyx(-76, 0, 7 * math.sin(gait(t, 0.1))), dt=fine)
    jitter(a, H, (2.0, 2.0, 4.0), 0.0, a.length, seed=4.0, step=0.05, fade=0.04)
    cue(a, 0.08, "scrape", 1.0, 0, 1.0)
    cue(a, 0.33, "scrape", -1.0, 0, 1.0)


# ------------------------------------------------------------------ climb: up a wall like a spider, one hand and the other foot at a time
HAUL = 51.2        # how far a hand or foot stays where it is on the wall: eight blocks a second
WALL = -44.0       # where the wall is


@animation("climb")
def _climb():
    a = R.anim("climb", 0.8, loop="loop")

    def gait(t, lag=0.0):
        return TAU * (t / a.length - lag)

    up = merge({"hips@p": moved(0, -10, 16), "hips": (-8, 0, 0), "neck": (-14, 0, 0)}, spine(6), shrug(10), quills(-14), jaws(20, 6),
               fins(6), eyes(size=0.9))
    flow(a, [(0, up), (a.length, up)])
    bake(a, "hips", lambda t: moved(3.0 * math.sin(gait(t)), -10 + 2.5 * math.cos(2 * gait(t)), 16), "position", dt=0.05, tol=0.06)
    bake(a, "hips", lambda t: (-8, -6 * math.sin(gait(t)), 9 * math.cos(gait(t))), dt=0.05)
    bake(a, "belly", lambda t: (3, 5 * math.sin(gait(t)), -7 * math.cos(gait(t))), dt=0.05)
    bake(a, "chest", lambda t: (3, 9 * math.sin(gait(t, 0.05)), -12 * math.cos(gait(t, 0.03))), dt=0.05)
    for i, name in enumerate(FIN_NAMES):
        bake(a, name, lambda t, i=i: (4 + 4 * math.cos(2 * gait(t, 0.05 * i)), 0, 5 * math.sin(gait(t, 0.08 * i))), dt=0.05)

    def hold(phase):
        """How far down the wall has carried a limb, from 0 to 1, and how far it is off the wall."""
        def fn(t):
            u = (t / a.length + phase) % 1.0
            if u < 0.5:
                return u / 0.5, 0.0
            p = (u - 0.5) / 0.5
            return 1 - smooth(p), max(0.0, math.sin(math.pi * p))
        return fn

    paws, grips, elbows, feet = {}, {}, {}, {}
    for s, side in SIDES:
        pull, push = hold(0.0 if s > 0 else 0.5), hold(0.5 if s > 0 else 0.0)
        paws[side] = lambda t, s=s, pull=pull: ((33.0 + 6.0 * pull(t)[1]) * s, 194.0 - HAUL * pull(t)[0], WALL + 6.0 + 17.0 * pull(t)[1])
        grips[side] = lambda t, side=side, pull=pull: (climbing(side, 10 - 26 * pull(t)[1], 8), 1.0)
        elbows[side] = lambda t, s=s: (0.9 * s, -0.1, 0.42)
        for i in (1, 2, 3):
            bake(a, "finger_%s%d" % (side, i), lambda t, pull=pull, i=i, s=s: (8 - 26 * pull(t)[1], 0, 9 * (i - 2) * s), dt=0.05, tol=0.3)
        bake(a, "thumb_" + side, lambda t, s=s: (14, 0, -12 * s), dt=0.1, tol=0.3)

        def foot(t, s=s, side=side, push=push):
            down, off = push(t)
            ball = ((27.0 + 5.0 * off) * s, 66.0 - HAUL * down, WALL + 4.0 + 13.0 * off)
            return ball, sole(side, -62 + 22 * off, 20), sole(side, -84 + 20 * off, 20), (0.9 * s, 0.36, 0.24)
        feet[side] = foot
    check(a, 0, reach(R, a, ARMS, paws, dt=0.05, loop=True, hands=grips, poles=elbows, tol=0.3))
    check(a, knees(a, feet, loop=True))
    lock(R, a, H, lambda t: euler_zyx(30, 6 * math.sin(gait(t, 0.1)), 6 * math.sin(gait(t))), dt=0.05)
    jitter(a, H, (1.5, 2.0, 3.0), 0.0, a.length, seed=6.0, step=0.05, fade=0.04)
    a.speed = round(HAUL / 0.5 / a.length / 16, 2)
    cue(a, 0.0, "scrape", 2.0, 11.0, 2.6)
    cue(a, 0.4, "scrape", -2.0, 11.0, 2.6)


# ------------------------------------------------------------------ tear: it stands in front of what is in its way and rakes it down, one claw after the other
@animation("tear")
def _tear():
    a = R.anim("tear", 0.7, loop="loop")
    fine = 0.025

    def gait(t, lag=0.0):
        return TAU * (t / a.length - lag)

    # the right claws come through at the start and the left ones half a loop later; the body throws itself after each
    base = merge({"hips@p": moved(0, -15, 8), "hips": (9, 0, 0), "neck": (-14, 0, 0)}, spine(16), shrug(6), quills(8), jaws(38, 12), fins(20, 4),
                 eyes(size=1.3))
    flow(a, [(0, base), (a.length, base)])
    bake(a, "hips", lambda t: moved(-4.0 * math.cos(gait(t, 0.2)), -15 - 3.0 * math.cos(2 * gait(t, 0.16)), 8), "position", dt=fine, tol=0.06)
    bake(a, "hips", lambda t: (9 + 2.0 * math.cos(2 * gait(t, 0.16)), 9 * math.cos(gait(t, 0.98)), 0), dt=fine)
    bake(a, "belly", lambda t: (7.2, 12 * math.cos(gait(t, 0.99)), 0), dt=fine)
    bake(a, "chest", lambda t: (8.8 + 5.0 * math.cos(2 * gait(t, 0.17)), 26 * math.cos(gait(t)), -5 * math.cos(gait(t))), dt=fine)

    def rake(phase):
        # from up beside its head, down across what is in front of it, and back up past its hip
        way = Curve([(0.0, (47, 172, -26)), (0.08, (34, 160, -66)), (0.17, (8, 122, -84)), (0.27, (-14, 84, -62)), (0.36, (-8, 72, -36)),
                     (0.55, (40, 88, -8)), (0.78, (62, 138, 2)), (1.0, (47, 172, -26))])
        claws = Curve([(0.0, -24), (0.08, -10), (0.20, 26), (0.34, 34), (0.60, 6), (1.0, -24)])
        return (lambda t: way((t / a.length + phase) % 1.0)), (lambda t: claws((t / a.length + phase) % 1.0))

    paws = {}
    for s, side in SIDES:
        way, claws = rake(0.0 if s > 0 else 0.5)
        paws[side] = lambda t, s=s, way=way: (way(t)[0] * s, way(t)[1], way(t)[2])
        bake(a, "hand_" + side, lambda t, claws=claws: (0.7 * claws(t), 0, 0), dt=fine)
        for i in (1, 2, 3):
            bake(a, "finger_%s%d" % (side, i), lambda t, i=i, s=s, claws=claws: (claws(t), 0, 9 * (i - 2) * s), dt=fine, tol=0.3)
        bake(a, "thumb_" + side, lambda t, s=s, claws=claws: (0.8 * claws(t), 0, -12 * s), dt=fine, tol=0.3)
    # one foot in front of the other, dug in
    feet = {"r": lambda t: ((20.0, LEG["r"].home[1], 22.0), 24.0, 0.0), "l": lambda t: ((-20.0, LEG["l"].home[1], -20.0), 0.0, 0.0)}
    legs = plant(R, a, LEGS, feet, dt=0.05, loop=True, tol=0.2)
    check(a, legs, reach(R, a, ARMS, paws, dt=fine, loop=True, tol=0.5))
    lock(R, a, H, lambda t: euler_zyx(-8, 8 * math.cos(gait(t, 0.1)), 6 * math.sin(gait(t))), dt=fine)
    jitter(a, H, (2.0, 2.0, 4.0), 0.0, a.length, seed=8.0, step=0.05, fade=0.04)
    cue(a, 0.07, "scrape", 1.0, 8.0, 4.0)
    cue(a, 0.42, "scrape", -1.0, 8.0, 4.0)


# ------------------------------------------------------------------ leap: in the air, its claws already where it is going to land
@animation("leap")
def _leap():
    a = R.anim("leap", 0.6, loop="loop")

    def flutter(t, lag=0.0):
        return math.sin(TAU * (t / a.length - lag))

    out_ = merge({"hips@p": moved(0, 8, 0), "hips": (34, -6, 0), "neck": (-20, 0, 0)}, spine(-14, 8), shrug(10), quills(-22), jaws(46, 14),
                 fins(-16), eyes(size=1.5), both(hand, 24, -28, 18))
    flow(a, [(0, out_), (a.length, out_)])
    bake(a, "hips", lambda t: moved(0, 8 + 1.5 * flutter(t), 0), "position", dt=0.05, tol=0.05)
    bake(a, "chest", lambda t: (-7.7 + 2.0 * flutter(t, 0.1), 5.0, 2.0 * flutter(t, 0.2)), dt=0.05)
    bake(a, "crown", lambda t: (-22 + 4 * flutter(t, 0.3), 0, 0), dt=0.05)
    for i, name in enumerate(FIN_NAMES):
        bake(a, name, lambda t, i=i: (-16 + 5 * flutter(t, 0.12 * i), 0, 3 * flutter(t, 0.3 + 0.1 * i)), dt=0.05)
    flung = {"r": (0.42, 0.5, 0.78), "l": (0.6, 0.12, 0.8)}
    paws = {}
    for s, side in SIDES:
        way, lag = flung[side], 0.0 if s > 0 else 0.4
        joint = R.point("arm_" + side, a, 0, R.bones["arm_" + side].pivot)
        spot = vadd(joint, vmul(vnorm((way[0] * s, way[1], -way[2])), REACH * 0.93))
        paws[side] = lambda t, spot=spot, lag=lag: vadd(spot, (1.5 * flutter(t, lag + 0.2), 3.0 * flutter(t, lag), 0))
    check(a, 0, reach(R, a, ARMS, paws, dt=0.05, loop=True, tol=0.3))

    def foot(t, s, side):
        k = flutter(t, 0.1 if s > 0 else 0.6)
        if s > 0:                                           # the right knee is up in front, the left leg trails
            return (20.0, 50.0 + 2 * k, -26.0), sole(side, 34, 8), sole(side, 62, 8), (0.3, 0.2, -0.93)
        return (-19.0, 20.0 + 3 * k, 66.0 + 2 * k), sole(side, 106, 6), sole(side, 132, 6), (-0.3, -0.4, -0.86)
    check(a, knees(a, {side: (lambda t, s=s, side=side: foot(t, s, side)) for s, side in SIDES}, loop=True))
    lock(R, a, H, lambda t: euler_zyx(-12, 0, 5 * flutter(t)), dt=0.05)
    jitter(a, H, (1.5, 1.5, 3.0), 0.0, a.length, seed=12.0, step=0.05, fade=0.04)


# ------------------------------------------------------------------ emerge: a claw comes out of the ground, then the other one, and it pulls the rest of itself up after them
@animation("emerge")
def _emerge():
    a = R.anim("emerge", 1.8)
    under = merge({"hips@p": moved(0, -226, 6), "hips": (0, 0, 0), "neck": (16, 0, 0), H: (20, 0, 0)}, jaws(-10), quills(-40), spine(10),
                  shrug(12), fins(-30), eyes(size=1.5))
    grips = merge(under, {"hips@p": moved(0, -182, 6)})
    heave = merge({"hips@p": moved(0, -112, 4), "hips": (14, 0, 0), "neck": (-26, 0, 0), H: (-8, 0, 0)}, jaws(10), quills(-20), spine(26),
                  shrug(14), fins(-10), eyes(size=1.5))
    crawl = merge({"hips@p": moved(0, -46, 6), "hips": (30, 0, 0), "neck": (-30, 0, 0), H: (-14, 0, 0)}, jaws(44, 14), quills(10), spine(38),
                  shrug(8), fins(18, 4), eyes(size=1.6))
    blast = merge({"hips@p": moved(0, -12, 8), "hips": (10, 0, 0), "belly": (6, 0, 0), "chest": (4, 0, 0), "neck": (-14, 0, 0),
                   H: (-8, 0, 0)}, jaws(62, 22), quills(18), shrug(-2), fins(28, 6), both(hand, 26, -26, 15), eyes(size=1.6))
    flow(a, [(0, under), (0.1, grips), (0.36, merge(grips, {"hips@p": moved(0, -172, 6)})), (0.7, heave), (0.95, crawl), (1.15, blast), (1.45, blast), (1.8, {})],
         lag=merge(TRAIL, {"fin_": 0.05}), dt=0.025)

    def step(leg, start, end, spot):
        s = 1 if leg.side == "r" else -1

        def fn(t):
            sunk = a.value("hips", "position", t)[1]
            hang = (15.0 * s, 82.0 + sunk - 72.0, 20.0)      # its legs hang under it until there is ground to stand on
            k = smooth(seg(t, start, end))
            lands = (spot[0] * s, leg.home[1], spot[1])
            home = smooth(seg(t, 1.45, 1.8))
            ball = vlerp(vlerp(hang, lands, k), leg.home, home)
            return ball, (50 * (1 - k) + 0.2 * max(0.0, -sunk) * k) * (1 - home), 20 * (1 - k)
        return fn

    legs = plant(R, a, LEGS, {"r": step(LEG["r"], 0.72, 0.92, (26, -20)), "l": step(LEG["l"], 0.9, 1.08, (24, 18))}, dt=0.025)
    flung = {"r": ((0.74, 0.5, -0.12), 0.8), "l": ((0.76, -0.52, -0.22), 0.9)}
    arms = {}
    for s, side in SIDES:
        late = 0.0 if s > 0 else 0.12                       # the left hand comes a little later, and closer in
        spot = (40, 12, -46) if s > 0 else (43, 12, -36)
        arms[side] = path(a, side, (0, ("to", (-0.1, 0.92, 0.25), 0.5)), (0.02 + late, ("to", (-0.1, 0.92, 0.25), 0.5)), (0.11 + late, (26, 20, -26)), (0.17 + late, (28, 24, -30)),
                          (0.26 + late, spot), (0.98 + 0.5 * late, spot), (1.15, ("to",) + flung[side]), (1.45, ("to",) + flung[side]), (1.8, "home"))
    palms = {side: held(flat(side, 24, 14), (0, 0), (0.18 + (0 if s > 0 else 0.12), 0), (0.26 + (0 if s > 0 else 0.12), 1), (0.96, 1), (1.1, 0), (1.8, 0))
             for s, side in SIDES}
    first = {side: held(climbing(side, -6, 6), (0, 1), (0.17 + (0 if s > 0 else 0.12), 1), (0.24 + (0 if s > 0 else 0.12), 0), (1.8, 0)) for s, side in SIDES}

    def turned_(side):
        def fn(t):
            return palms[side](t) if palms[side](t)[1] > first[side](t)[1] else first[side](t)
        return fn
    check(a, legs, reach(R, a, ARMS, arms, dt=0.025, hands={side: turned_(side) for s, side in SIDES}))
    for s, side in SIDES:
        late = 0.0 if s > 0 else 0.12
        for i in (1, 2, 3):
            keys = list(a.channels.get(("finger_%s%d" % (side, i), "rotation"), []))
            grab = Curve([(0, 0), (0.05 + late, -20), (0.17 + late, -24), (0.27 + late, -40), (0.9, -46), (1.1, 0), (1.8, 0)])
            bake(a, "finger_%s%d" % (side, i), lambda t, keys=keys, grab=grab: vadd(me_rig.sample_keys(keys, t, (0, 0, 0)), (grab(t), 0, 0)), dt=0.025,
                 tol=0.4)
    jitter(a, H, (2.5, 2.5, 5.0), 1.12, 1.5, seed=3.0)
    jitter(a, "jaw", (3.5, 0, 0), 1.12, 1.5, seed=5.0)
    cue(a, 0.06, "crack", 1.6, 0, 1.6)
    cue(a, 0.26, "thud", 2.4, 0, 4.0)
    cue(a, 0.38, "thud", -2.6, 0, 3.4)
    cue(a, 0.92, "step", 1.6, 0, 1.4)
    cue(a, 1.06, "step", -1.5, 0, -1.0)
    cue(a, 1.1, "scream", 0, 9.4, 2.6)


# ------------------------------------------------------------------ reach: it kneels at a hole, and one arm comes in after you as far as it goes
@animation("reach")
def _reach():
    a = R.anim("reach", 2.8)
    # down with its shoulder at the wall, the arm drawn back; it turns its face in to look first
    kneel = merge({"hips@p": moved(3, -36, -14), "hips": (40, 0, 0), "belly": (20, 6, 0), "chest": (22, 16, 0), "neck": (-34, 0, 0), H: (-26, 0, 16)},
                  jaws(-6), quills(-8), shrug(6), fins(-8), hand("r", 26, -24, 14), eyes(size=0.7))
    look_ = merge(kneel, {H: (-30, 0, -22)})
    shoved = merge({"hips@p": moved(-5, -42, 2), "hips": (46, -8, 0), "belly": (24, -12, 0), "chest": (26, -26, 6), "neck": (-20, 14, 0),
                    H: (-20, 34, 30)}, jaws(30, 8), quills(6), {"shoulder_r": (0, 0, 10), "shoulder_l": (0, 0, 0)}, fins(16, 3),
                   hand("r", 6, -14, 14), eyes((-1.2, 0), size=1.4))
    grab = merge(shoved, hand("r", -6, 44, 0), jaws(6))
    flow(a, [(0, {}), (0.5, kneel), (0.8, look_), (1.0, look_), (1.12, shoved), (1.78, shoved), (1.86, grab), (2.0, grab), (2.2, kneel), (2.8, {})],
         lag=merge(TRAIL, {"finger": 0.0, "thumb": 0.0}), dt=0.02)
    spots = {"r": (27.0, 24.0, 30.0), "l": (-27.0, -10.0, 12.0)}

    def kneels(leg):
        def fn(t):
            k = smooth(seg(t, 0.05, 0.5)) * (1 - smooth(seg(t, 2.25, 2.8)))
            x, z, heel = spots[leg.side]
            return vlerp(leg.home, (x, leg.home[1], z), k), heel * k, 0.0
        return fn
    legs = plant(R, a, LEGS, {leg.side: kneels(leg) for leg in LEGS}, dt=0.02)
    # its claws feel about in there from one side to the other before they close
    right = path(a, "r", (0, "home"), (0.5, ("to", (0.62, 0.1, -0.34), 0.62)), (1.0, ("to", (0.6, 0.16, -0.4), 0.58)), (1.06, ("to", (0.24, -0.1, 0.9), 0.8)),
                 (1.12, ("to", (0.0, -0.06, 1.0), 0.985)), (1.34, ("to", (0.26, -0.1, 0.96), 0.98)), (1.56, ("to", (-0.26, -0.1, 0.96), 0.98)),
                 (1.76, ("to", (0.04, -0.08, 0.99), 0.985)), (1.9, ("to", (0.0, -0.08, 0.99), 0.97)), (2.08, ("to", (0.34, -0.2, 0.6), 0.6)), (2.8, "home"))
    left = path(a, "l", (0, "home"), (0.42, (46, 12, -62)), (2.2, (46, 12, -62)), (2.8, "home"))
    check(a, legs, reach(R, a, ARMS, {"r": right, "l": left}, dt=0.02,
                         hands={"r": held(flat("r", 6, 0), (0, 0), (1.0, 0), (1.1, 1), (1.9, 1), (2.1, 0), (2.8, 0)),
                                "l": held(flat("l", 30, 14), (0, 0), (0.3, 0), (0.42, 1), (2.2, 1), (2.45, 0), (2.8, 0))}))
    for i in (1, 2, 3):
        bake(a, "finger_l%d" % i, lambda t, i=i: (-52 * smooth(seg(t, 0.2, 0.45)) * (1 - smooth(seg(t, 2.2, 2.6))), 0, -10 * (i - 2) * smooth(seg(t, 0.2, 0.45))
                                                  * (1 - smooth(seg(t, 2.2, 2.6)))), dt=0.05, tol=0.3)
    jitter(a, "hand_r", (4, 0, 6), 1.16, 1.76, seed=2.0)
    tip = R.point("finger_r2", a, 1.12, (R.bones["finger_r2"].pivot[0], 5, 6))
    cue(a, 0.44, "thud", -2.8, 0, 3.8)
    cue(a, 1.08, "swipe", round(tip[0] / 16, 2), round(tip[1] / 16, 2), round(-tip[2] / 16, 2))
    cue(a, 1.34, "scrape", 1.0, 0.6, round(-tip[2] / 16, 2))
    cue(a, 1.56, "scrape", -1.0, 0.6, round(-tip[2] / 16, 2))


# ------------------------------------------------------------------ spawn: a knot on the floor that unfolds in jerks, and screams
@animation("spawn")
def _spawn():
    a = R.anim("spawn", 5.0)
    knot = merge({"hips@p": moved(0, -46, -4), "hips": (10, 0, 0), "neck": (22, 0, 0), H: (30, 0, 0)}, jaws(-10),
                 quills(-16), spine(62), shrug(8), fins(-24), both(hand, 10, 60))
    half = merge({"hips@p": moved(0, -20, -2), "hips": (5, 0, 0), "neck": (8, 0, 0), H: (6, 0, 12)}, jaws(-10),
                 quills(-6), spine(30), shrug(4), fins(-10), both(hand, 0, 26))
    tall = merge({"hips@p": moved(0, 5, 4), "hips": (-2, 0, 0), "belly": (-8, 0, 0), "chest": (-10, 0, 0),
                  "neck": (-6, 0, 0), H: (-6, 0, 0)}, jaws(60, 22), quills(18), shrug(8), fins(26, 5),
                 both(hand, 24, -24, 14))
    settle = merge({"hips@p": moved(0, -3, 0)}, jaws(4), spine(5), fins(-3), both(hand, 0, 10))
    flow(a, [(0, knot), (1.2, knot), (2.3, half), (3.3, tall), (4.2, tall), (4.62, settle), (5.0, {})],
         lag=merge(TRAIL, {"jaw": 0.06}))
    dark, lit = eyes(lids=0.04), eyes(size=1.5)
    flow(a, [(0, dark), (0.62, dark), (0.7, lit), (2.4, lit), (3.3, eyes(size=1.6)), (4.2, eyes(size=1.6)),
             (5.0, eyes())], dt=0.02)
    flung = {"r": ((0.86, 0.44, -0.18), 0.92), "l": ((0.94, 0.2, -0.26), 0.97)}   # thrown wide, one claw higher than the other
    check(a, plant(R, a, LEGS, squat(a)),
          reach(R, a, ARMS, {side: path(a, side, (0, (30, 14, -40)), (1.5, (30, 14, -40)),
                                        (2.3, ("to", (0.45, -0.85, 0.3), 0.85)), (3.3, ("to",) + flung[side]),
                                        (4.2, ("to", vadd(flung[side][0], (0, -0.04, -0.05)), flung[side][1])),
                                        (4.62, ("to", (0.6, -0.7, 0.3), 0.92)), (5.0, "home")) for s, side in SIDES}))
    stutter(a, 1.2, 3.23, step=0.17)                        # it does not rise: it is somewhere else every few frames
    jitter(a, H, (2.5, 2.5, 4.5), 3.35, 4.25, seed=3.0)
    jitter(a, "jaw", (3.5, 0, 0), 3.35, 4.25, seed=5.0)
    cue(a, 0.66, "eyes", 0, 2.6, 2.4)
    for at in (1.2, 1.54, 1.88, 2.22, 2.56, 2.9):
        cue(a, at, "crack", 0, 5.0, 1.0)
    cue(a, 3.3, "scream", 0, 9.6, 2.0)


# ------------------------------------------------------------------ roar: it draws breath, and its jaw comes apart
@animation("roar")
def _roar():
    a = R.anim("roar", 3.4)
    gulp = merge({"hips@p": moved(0, -8, -3), "neck": (8, 0, 0), H: (12, 0, 0)}, jaws(-10), quills(-8), spine(18),
                 shrug(6), fins(-10), both(hand, 0, 46), eyes(size=0.7))
    blast = merge({"hips@p": moved(0, -4, 12), "hips": (10, 0, 0), "belly": (6, 0, 0), "chest": (4, 0, 0),
                   "neck": (-12, 0, 0), H: (-8, 0, 0)}, jaws(62, 22), quills(18), shrug(-4), fins(28, 6),
                  both(hand, 26, -26, 15), eyes(size=1.6))
    ease = merge({"hips@p": moved(0, -2, 0)}, jaws(8, 0), spine(6), fins(4), both(hand, 0, 8))
    flow(a, [(0, {}), (0.62, gulp), (0.92, merge(gulp, spine(22))), (1.1, blast), (2.5, blast), (3.0, ease), (3.4, {})],
         lag=TRAIL)
    check(a, plant(R, a, LEGS, squat(a)),
          reach(R, a, ARMS, {side: path(a, side, (0, "home"), (0.62, ("to", (0.3, -0.62, 0.72), 0.6)),
                                        (0.92, ("to", (0.28, -0.6, 0.75), 0.56)), (1.1, ("to", (0.8, -0.46, -0.3), 0.86)),
                                        (2.5, ("to", (0.8, -0.42, -0.34), 0.86)), (3.0, ("to", (0.75, -0.6, 0.2), 0.94)),
                                        (3.4, "home")) for s, side in SIDES}))
    jitter(a, H, (3.0, 3.0, 6.0), 1.08, 2.55, seed=1.0)     # its head shakes too fast to follow
    jitter(a, "jaw", (4, 0, 0), 1.08, 2.55, seed=4.0)
    jitter(a, "crown", (3, 0, 0), 1.08, 2.55, seed=6.0)
    for bone, amp, rate in (("chest", (0.9, 0, 0.7), 10), ("fin_1", (2.5, 0, 0), 10), ("fin_2", (2.5, 0, 0), 11),
                            ("fin_3", (2.5, 0, 0), 10.5)):
        shake(a, bone, amp, rate, 1.05, 2.6)
    cue(a, 1.05, "scream", 0, 8.6, 3.2)


# ------------------------------------------------------------------ swipe: the right claws rake across the ground in front, and it is fast
# Its arm is back in three ticks and through before the seventh: the whole thing is over in 0.85 s. Every
# other mode gives a hit a full second of warning. Here it is where you are that keeps you alive: behind
# something, or right between its legs.
@animation("swipe")
def _swipe():
    a = R.anim("swipe", 0.85)
    cock = merge({"hips@p": moved(4, -8, -3), "hips": (0, 8, 0), "belly": (5, 12, 0), "chest": (3, 27, -4),
                  "neck": (0, -10, 0), H: (4, -28, 0)}, jaws(8), {"shoulder_r": (0, 0, 8)}, fins(8),
                 hand("r", 22, -28, 16), hand("l", 0, 30), eyes(size=0.7))
    rake = merge({"hips@p": moved(-4, -24, 14), "hips": (10, -10, 0), "belly": (18, -14, 0), "chest": (16, -32, 8),
                  "neck": (-10, 8, 0), H: (-14, 30, 0)}, jaws(46, 12), fins(18, 4), hand("r", 10, 4, 12),
                 hand("l", 0, -10, 8), eyes(size=1.4))
    past = merge({"hips@p": moved(-5, -20, 12), "hips": (10, -13, 0), "belly": (16, -17, 0), "chest": (14, -38, 8),
                  "neck": (-8, 12, 0), H: (-10, 36, 0)}, jaws(24), fins(6), hand("r", -10, 30), hand("l", 0, 0))
    flow(a, [(0, {}), (0.135, cock), (0.2, merge(cock, {"chest": (3, 31, -5)})), (0.312, rake), (0.45, past), (0.85, {})],
         lag={"fin_": 0.03, "crown": 0.02, "finger": 0.02, "thumb": 0.02, H: -0.02}, dt=0.0125)
    right = path(a, "r", (0, "home"), (0.135, ("to", (0.8, 0.42, -0.42), 0.96)), (0.2, ("to", (0.76, 0.46, -0.46), 0.96)),
                 (0.224, ("to", (0.93, -0.36, 0.05), 0.97)), (0.248, ("to", (0.62, -0.5, 0.6), 0.97)),
                 (0.272, ("to", (0.12, -0.56, 0.82), 0.97)), (0.296, ("to", (-0.42, -0.56, 0.72), 0.97)),
                 (0.32, ("to", (-0.78, -0.5, 0.38), 0.95)), (0.45, ("to", (-0.8, -0.42, 0.42), 0.8)), (0.85, "home"))
    left = path(a, "l", (0, "home"), (0.135, ("to", (0.5, -0.6, 0.62), 0.7)), (0.2, ("to", (0.5, -0.6, 0.62), 0.7)),
                (0.312, ("to", (0.8, -0.3, -0.52), 0.95)), (0.45, ("to", (0.8, -0.34, -0.5), 0.93)), (0.85, "home"))
    check(a, plant(R, a, LEGS, squat(a), dt=0.025), reach(R, a, ARMS, {"r": right, "l": left}, dt=0.00625))
    a.hits.append({"type": "sector", "from": 0.2, "to": 0.32, "x": 0, "z": 0, "rMin": 2.5, "rMax": 9.5, "yMin": -1.0, "yMax": 4.5,
                   "angleFrom": 85, "angleTo": -65, "sweep": True})
    cue(a, 0.2, "swipe", 2.0, 1.5, 4.0)


# ------------------------------------------------------------------ rake: it swings at you while it runs. Below the waist nothing changes, two rounds of its run. Above it the right arm goes up and back, hangs there for a moment, and rips across in front of it as high as your head
@animation("rake")
def _rake():
    if not hasattr(_run, "made"):                           # only this one is wanted, but it is made of the run
        _run()
        R.anims.remove(_run.made[0])
    run = _run.made[0]
    a = R.anim("rake", 2 * PACE)
    fine = PACE / 32
    for part, keys in run.channels.items():
        a.channels[part] = keys[:-1] + [(round(t + PACE, 4), v, way) for t, v, way in keys]
    takes = Curve([(0, 0), (0.12, 1), (0.6, 1), (a.length, 0)])         # how much of it the swing has taken over from the run

    def ran(bone, channel="rotation"):
        return lambda t: run.value(bone, channel, t % PACE)

    # its body goes on turning and bobbing as it does when it runs, and the swing comes on top of that
    for bone, *points in (("belly", (0.3, (12, 16, 0)), (0.4, (12, 18, 0)), (0.53, (24, -18, 0)), (0.62, (20, -20, 0))),
                          ("chest", (0.3, (10, 30, -5)), (0.4, (10, 34, -6)), (0.53, (24, -36, 8)), (0.62, (20, -40, 8))),
                          ("neck", (0.3, (-10, 0, 0)), (0.4, (-10, 0, 0)), (0.53, (-20, 0, 0)), (0.62, (-18, 0, 0)))):
        more = Curve([(0, (0, 0, 0))] + points + [(a.length, (0, 0, 0))])
        bake(a, bone, lambda t, was=ran(bone), more=more: vadd(was(t), more(t)), dt=fine)
    cock = merge(jaws(10), fins(8), {"shoulder_r": (0, 0, 12)}, hand("r", 22, -28, 16), eyes(size=0.7), quills(4))
    rips = merge(jaws(50, 14), fins(20, 4), {"shoulder_r": (0, 0, 0)}, hand("r", 54, 2, 12), eyes(size=1.5), quills(-16))
    past = merge(jaws(26, 4), fins(6), {"shoulder_r": (0, 0, 0)}, hand("r", -10, 30), eyes(size=1.0), quills(-10))
    for key in cock:
        bone, _, kind = key.partition("@")
        channel = {"": "rotation", "p": "position", "s": "scale"}[kind]
        own = Curve([(0, cock[key]), (0.4, cock[key]), (0.47, rips[key]), (0.54, rips[key]), (0.64, past[key])])
        bake(a, bone, lambda t, was=ran(bone, channel), own=own: vlerp(was(t), own(t), takes(t)), channel, dt=fine,
             tol={"rotation": 0.3, "position": 0.05, "scale": 0.01}[channel])

    def arm_way(side, *points):
        """Out of how it pumps in the run into a way of its own, and back again."""
        s, pivot = (1 if side == "r" else -1), R.bones["arm_" + side].pivot
        own = Curve([(t, vmul(vnorm((to[0] * s, to[1], -to[2])), REACH * far)) for t, to, far in points])
        pump, elbow = _run.pump[side]

        def off(t):
            return vlerp(pump(t % PACE), own(t), takes(t))
        return (lambda t: vadd(R.point("arm_" + side, a, t, pivot), off(t)),
                lambda t: vlerp(elbow(t % PACE), ARM[side].aside(vnorm(off(t))), takes(t)))

    right = arm_way("r", (0, (0.62, 0.62, -0.3), 0.93), (0.16, (0.62, 0.62, -0.3), 0.93), (0.3, (0.7, 0.62, -0.45), 0.96),
                    (0.4, (0.68, 0.62, -0.5), 0.96), (0.43, (0.95, -0.2, 0.05), 0.95), (0.457, (0.68, -0.54, 0.49), 0.91),
                    (0.485, (0.16, -0.68, 0.71), 0.87), (0.512, (-0.44, -0.64, 0.62), 0.89), (0.54, (-0.78, -0.5, 0.36), 0.9),
                    (0.64, (-0.75, -0.42, 0.47), 0.8))
    left = arm_way("l", (0, (0.5, -0.6, 0.62), 0.7), (0.4, (0.5, -0.6, 0.62), 0.7), (0.54, (0.8, -0.3, -0.52), 0.95), (0.64, (0.8, -0.34, -0.5), 0.93))
    check(a, 0, reach(R, a, ARMS, {"r": right[0], "l": left[0]}, dt=fine / 2, poles={"r": right[1], "l": left[1]}, tol=0.4))
    lock(R, a, H, lambda t: euler_zyx(-7, 0, 0), dt=fine)   # it does not take its eyes off you
    a.hits.append({"type": "sector", "from": 0.4, "to": 0.54, "x": 0, "z": 0, "rMin": 1.0, "rMax": 9.5, "yMin": -1.0, "yMax": 5.0,
                   "angleFrom": 80, "angleTo": -65, "sweep": True})
    cue(a, 0.02, "scrape", *me_rig.blocks(R.point("hand_r", a, 0.02, R.bones["hand_r"].pivot)))
    cue(a, 0.4, "swipe", 2.0, 3.5, 4.0)
    for i in (0, 1):
        for step in run.cues:
            cue(a, round(step["at"] + i * PACE, 3), step["name"], step["x"], step["y"], step["z"])
    a.cues.sort(key=lambda one: one["at"])


# ------------------------------------------------------------------ stomp: you are right under it, so it looks down between its legs, and puts its foot there
@animation("stomp")
def _stomp():
    a = R.anim("stomp", 1.5)
    peers = merge({"hips@p": moved(-7, -6, -4), "hips": (6, 0, 5), "neck": (22, 0, 0), H: (38, -8, 10)}, spine(30, -6, -4), jaws(10), quills(-8),
                  both(hand, 10, -10, 10), eyes(size=0.6))
    lifted = merge(peers, {"hips@p": moved(-9, -2, -5), "hips": (2, 0, 8)}, fins(12))
    down = merge({"hips@p": moved(-2, -20, 4), "hips": (10, 0, -3), "neck": (10, 0, 0), H: (30, 4, -8)}, spine(34, 6, 3), jaws(46, 14),
                 fins(24, 5), both(hand, 20, -26, 14), eyes(size=1.5))
    flow(a, [(0, {}), (0.3, peers), (0.55, lifted), (0.76, lifted), (0.84, down), (1.05, down), (1.5, {})], lag=TRAIL, dt=0.0125)
    up = Curve([(0, 0), (0.28, 0), (0.55, 1), (0.76, 1.05), (0.84, 0), (1.5, 0)])
    in_ = Curve([(0, 0), (0.28, 0), (0.55, 1), (1.05, 1), (1.3, 0), (1.5, 0)])
    home = LEG["r"].home

    def foot(t):                                            # it comes down where you are, in the middle
        k = up(t)
        return (home[0] - 14 * in_(t), home[1] + 50 * k, home[2] - 8 * k), 6 * k, 18 * k
    legs = plant(R, a, LEGS, {"r": foot, "l": squat(a)["l"]}, dt=0.0125)
    out_ = {"r": ((0.86, -0.2, -0.3), 0.9), "l": ((0.9, 0.1, -0.2), 0.9)}
    check(a, legs, reach(R, a, ARMS, {side: path(a, side, (0, "home"), (0.3, ("to", (0.6, -0.7, 0.2), 0.8)), (0.76, ("to",) + out_[side]),
                                                 (0.86, ("to", (0.8, -0.5, 0.1), 0.92)), (1.05, ("to", (0.8, -0.5, 0.1), 0.92)), (1.5, "home"))
                                      for s, side in SIDES}, dt=0.025))
    for bone, amp in (("chest", (1.4, 0, 0)), ("jaw", (4, 0, 0)), ("crown", (3, 0, 0))):
        shake(a, bone, amp, 14, 0.83, 1.15, fade=0.03)
    a.hits.append({"type": "circle", "from": 0.82, "to": 0.95, "x": 0.4, "z": 0.4, "r": 3.4, "yMin": -1.0, "yMax": 3.0})
    cue(a, 0.84, "slam", 0.6, 0, 0.6)


# ------------------------------------------------------------------ swat: you are above it, so it goes up on its toes and pulls you down with one claw
@animation("swat")
def _swat():
    a = R.anim("swat", 1.3)
    sunk = merge({"hips@p": moved(2, -16, -2), "hips": (12, 0, 0), "neck": (-6, 0, 0), H: (-26, -8, 0)}, spine(24, 14), jaws(6), quills(4),
                 hand("r", 26, -14, 12), eyes(size=0.6))
    up = merge({"hips@p": moved(-3, 7, 4), "hips": (-3, -5, 0), "neck": (-12, 6, 0), H: (-30, 8, 0)}, spine(-10, -24, 6), jaws(50, 16), quills(-10), fins(18),
               hand("r", -4, -26, 18), eyes(size=1.5))
    down = merge({"hips@p": moved(-3, -18, 14), "hips": (18, -6, 0), "neck": (-16, 8, 0), H: (-4, 12, 0)}, spine(36, -22), jaws(26, 8), fins(-8),
                 hand("r", -14, 40, 4), eyes(size=1.2))
    flow(a, [(0, {}), (0.2, sunk), (0.28, sunk), (0.4, up), (0.5, up), (0.64, down), (0.82, down), (1.3, {})], lag=merge(TRAIL, {"finger": 0.0, "thumb": 0.0}), dt=0.0125)
    toes = Curve([(0, 0), (0.28, 0.2), (0.4, 1), (0.5, 1), (0.64, 0.2), (1.3, 0)])

    def foot(leg):
        return lambda t: (leg.home, 36 * toes(t) + 0.22 * max(0.0, -a.value("hips", "position", t)[1]), 0.0)
    right = path(a, "r", (0, "home"), (0.2, ("to", (0.5, -0.66, 0.3), 0.72)), (0.28, ("to", (0.5, -0.6, 0.36), 0.72)), (0.34, ("to", (0.3, 0.34, 0.8), 0.86)),
                 (0.4, ("to", (0.0, 1.0, 0.2), 0.985)), (0.5, ("to", (-0.06, 1.0, 0.26), 0.99)), (0.56, ("to", (-0.1, 0.66, 0.74), 0.98)),
                 (0.63, ("to", (-0.16, -0.24, 0.96), 0.96)), (0.82, ("to", (-0.2, -0.5, 0.84), 0.9)), (1.3, "home"))
    left = path(a, "l", (0, "home"), (0.24, ("to", (0.6, -0.6, 0.3), 0.8)), (0.42, ("to", (0.76, -0.5, -0.4), 0.92)), (0.64, ("to", (0.8, -0.4, -0.3), 0.9)), (1.3, "home"))
    check(a, plant(R, a, LEGS, {leg.side: foot(leg) for leg in LEGS}, dt=0.0125), reach(R, a, ARMS, {"r": right, "l": left}, dt=0.0125))
    tip = R.point("finger_r2", a, 0.46, (R.bones["finger_r2"].pivot[0], 5, 6))
    high = round(tip[1] / 16, 2)
    a.hits.append({"type": "lane", "from": 0.38, "to": 0.64, "x": 0, "z": -1.5, "length": 8.5, "width": 5.0, "yMin": 3.0, "yMax": round(high + 0.5, 2)})
    cue(a, 0.38, "swipe", 0.6, round(high - 3, 2), 1.6)
    cue(a, 0.62, "scrape", 0, 4, 5)


# ------------------------------------------------------------------ snatch: on all fours in its tunnel, one arm shoots along it
@animation("snatch")
def _snatch():
    a = R.anim("snatch", 1.3)
    cocked = merge(LOW, {"hips@p": moved(4, -35, 2), "hips": (46, 6, 0), "belly": (28, 8, 0), "chest": (33, 24, -6)}, shrug(10), jaws(8), quills(-6),
                   hand("r", 20, -26, 14), eyes(size=0.5))
    struck = merge(LOW, {"hips@p": moved(-4, -37, 30), "hips": (53, -6, 0), "belly": (24, -10, 0), "chest": (24, -28, 8)}, jaws(46, 14), quills(10),
                   fins(16, 3), hand("r", 4, -18, 16), eyes(size=1.5))
    shut = merge(struck, hand("r", -6, 46, 0), jaws(14, 4))
    flow(a, [(0, LOW), (0.26, cocked), (0.4, cocked), (0.5, struck), (0.6, struck), (0.68, shut), (0.8, shut), (1.3, LOW)],
         lag=merge(TRAIL, {"finger": 0.0, "thumb": 0.0}), dt=0.0125)
    spots, feet = on_fours(a)
    back = ("to", (0.62, 0.2, -0.2), 0.62)
    right = path(a, "r", (0, spots["r"]), (0.1, spots["r"]), (0.26, back), (0.4, back), (0.45, ("to", (0.32, -0.06, 0.9), 0.84)), (0.5, ("to", (0.02, -0.2, 1.0), 0.985)),
                 (0.6, ("to", (-0.1, -0.2, 1.0), 0.985)), (0.82, ("to", (0.1, -0.42, 0.8), 0.8)), (1.1, spots["r"]), (1.3, spots["r"]))
    left = path(a, "l", (0, spots["l"]), (a.length, spots["l"]))
    arms = reach(R, a, ARMS, {"r": right, "l": left}, dt=0.0125,
                 hands={"r": held(flat("r", 14, 8), (0, 1), (0.1, 1), (0.2, 0), (0.44, 0), (0.5, 1), (0.8, 1), (0.95, 0.4), (1.1, 1), (1.3, 1)),
                        "l": held(flat("l", 32, 14), (0, 1), (1.3, 1))})
    check(a, plant(R, a, LEGS, feet, dt=0.0125), arms)
    lock(R, a, H, lambda t: euler_zyx(-6, 10 * seg(t, 0.1, 0.26) * (1 - seg(t, 0.4, 0.5)), -14 * seg(t, 0.1, 0.26) * (1 - seg(t, 0.4, 0.5))), dt=0.025, tol=0.3)
    jitter(a, H, (3, 3, 6), 0.5, 0.8, seed=4.0)
    tip = R.point("finger_r2", a, 0.5, (R.bones["finger_r2"].pivot[0], 5, 6))
    far = round(-tip[2] / 16, 2)
    a.hits.append({"type": "lane", "from": 0.46, "to": 0.66, "x": 0, "z": -1.0, "length": round(far + 1.0, 2), "width": 3.0, "yMin": -1.5, "yMax": 4.0})
    cue(a, 0.45, "swipe", 0.6, 1.0, 5.0)
    cue(a, 0.95, "scrape", 1.0, 0, round(far * 0.6, 2))


# ------------------------------------------------------------------ snap: squeezed flat it cannot swing at anything, so its whole body throws its jaws forward
@animation("snap")
def _snap():
    a = R.anim("snap", 1.0)
    drawn = merge(LYING, {"hips@p": moved(0, -55, -8 - LAID), "neck": (-52, 0, 0)}, spine(14), jaws(52, 18), quills(-20), eyes(size=0.55))
    thrown = merge(LYING, {"hips@p": moved(0, -57, 66 - LAID), "neck": (-30, 0, 0)}, spine(-4), jaws(72, 26), quills(-44), fins(-20), eyes(size=1.7))
    bitten = merge(thrown, {"hips@p": moved(0, -58, 62 - LAID)}, jaws(-10, 0), eyes(size=1.1))
    flow(a, [(0, LYING), (0.2, drawn), (0.27, drawn), (0.36, thrown), (0.39, thrown), (0.43, bitten), (0.62, bitten), (1.0, LYING)], lag=TRAIL, dt=0.0125)
    ahead = R.point("arm_r", a, 0, R.bones["arm_r"].pivot)[2]
    off = {"r": 8.0, "l": 24.0}
    slides = Curve([(0, 0), (0.27, 0), (0.36, 1), (0.62, 1), (1.0, 0)])       # hands and feet are dragged along a little
    paws = {side: (lambda t, s=s, side=side: (25.0 * s, 9.0, ahead - 57.0 + off[side] - 48.0 * slides(t))) for s, side in SIDES}
    arms = reach(R, a, ARMS, paws, dt=0.0125, hands={side: (lambda t, side=side: (flat(side, 18, 6), 1.0)) for s, side in SIDES},
                 poles={side: (lambda t, s=s: (0.06 * s, 0.98, 0.2)) for s, side in SIDES}, tol=0.3)
    check(a, 0, arms)
    check(a, knees(a, {side: (lambda t, s=s, side=side: ((21.0 * s, 3.0, LAID + 37.0 + 32.0 - off[side] - 48.0 * slides(t)), sole(side, 70, 24), sole(side, 6, 24),
                                                         (0.14 * s, 0.98, 0.1)))
                       for s, side in SIDES}, dt=0.0125))
    worry = Curve([(0, 0), (0.43, 0), (0.48, 16), (0.54, -15), (0.6, 9), (0.66, 0), (1.0, 0)])
    lock(R, a, H, lambda t: euler_zyx(2 - 6 * seg(t, 0.27, 0.36) * (1 - seg(t, 0.6, 0.9)), worry(t), 0.6 * worry(t)), dt=0.0125, tol=0.3)
    chin = R.point("jaw", a, 0.36, R.bones["jaw"].pivot)
    far = round(-chin[2] / 16 + 2.4, 2)
    a.hits.append({"type": "lane", "from": 0.33, "to": 0.45, "x": 0, "z": -1.0, "length": round(far + 1.0, 2), "width": 2.8, "yMin": -1.0, "yMax": 3.5})
    cue(a, 0.3, "lunge", 0, 1.4, 2.0)
    cue(a, 0.41, "bite", 0, 1.2, round(far - 1.4, 2))


# ------------------------------------------------------------------ throw: it tears a piece out of the ground, and throws it at you
@animation("throw")
def _throw():
    a = R.anim("throw", 2.2)
    bent = merge({"hips@p": moved(4, -34, 10), "hips": (22, 4, 0), "neck": (-20, 0, 0), H: (-16, 0, 10)}, spine(50, 12), shrug(4), jaws(4), fins(-8),
                 hand("r", 10, -20, 16), hand("l", 0, 20), eyes(size=0.8))
    grips = merge(bent, hand("r", -4, 40, 4))
    pulls = merge(grips, {"hips@p": moved(4, -28, 4)}, spine(42, 14), jaws(24, 6), fins(10))
    high = merge({"hips@p": moved(4, -5, -8), "hips": (-6, 6, 0), "neck": (4, -14, 0), H: (4, -22, 0)}, spine(-16, 34), shrug(8), jaws(6), quills(8), fins(14),
                 hand("r", 24, 36, 4), hand("l", 0, -10, 10), eyes(size=0.55))
    thrown = merge({"hips@p": moved(-4, -12, 18), "hips": (14, -10, 0), "neck": (-10, 12, 0), H: (-10, 20, 0)}, spine(24, -36), jaws(56, 18), quills(-6), fins(20, 5),
                   hand("r", -10, -24, 18), hand("l", 0, 0), eyes(size=1.6))
    flow(a, [(0, {}), (0.34, bent), (0.42, grips), (0.54, grips), (0.62, pulls), (1.0, high), (1.1, high), (1.22, thrown), (1.4, merge(thrown, jaws(30))), (2.2, {})],
         lag=merge(TRAIL, {"finger": 0.0, "thumb": 0.0}), dt=0.0125)
    spot = (24.0, 14.0, -58.0)
    right = path(a, "r", (0, "home"), (0.26, ("to", (0.4, -0.6, 0.7), 0.7)), (0.38, spot), (0.56, spot), (0.68, ("to", (0.45, -0.5, 0.74), 0.76)),
                 (0.84, ("to", (0.8, 0.2, 0.3), 0.8)), (1.0, ("to", (0.46, 0.8, -0.4), 0.94)), (1.1, ("to", (0.42, 0.78, -0.5), 0.95)),
                 (1.16, ("to", (0.3, 0.95, 0.24), 0.97)), (1.22, ("to", (0.04, 0.55, 0.85), 0.99)), (1.28, ("to", (-0.2, -0.05, 0.95), 0.98)),
                 (1.36, ("to", (-0.46, -0.5, 0.7), 0.94)), (1.56, ("to", (-0.46, -0.55, 0.66), 0.88)), (2.2, "home"))
    left = path(a, "l", (0, "home"), (0.38, (44, 12, -40)), (0.62, (44, 12, -40)), (1.0, ("to", (0.4, 0.16, 0.9), 0.92)), (1.1, ("to", (0.4, 0.16, 0.9), 0.92)),
                (1.24, ("to", (0.84, -0.3, -0.42), 0.92)), (1.5, ("to", (0.84, -0.34, -0.4), 0.9)), (2.2, "home"))
    check(a, plant(R, a, LEGS, squat(a), dt=0.025),
          reach(R, a, ARMS, {"r": right, "l": left}, dt=0.0125, hands={"r": held(flat("r", 50, 0), (0, 0), (0.28, 0), (0.38, 1), (0.56, 1), (0.7, 0), (2.2, 0)),
                                                                     "l": held(flat("l", 24, 14), (0, 0), (0.26, 0), (0.38, 1), (0.64, 1), (0.8, 0), (2.2, 0))}))
    jitter(a, "hand_r", (3, 0, 3), 0.42, 0.6, seed=6.0)
    grip = R.bones["finger_r2"].pivot

    def held_at(t):                                         # where the piece is that it has torn out
        p = R.point("finger_r2", a, t, grip)
        return round(p[0] / 16, 2), round(p[1] / 16, 2), round(-p[2] / 16, 2)
    cue(a, 0.4, "thud", 1.5, 0, 3.6)
    cue(a, 0.58, "rip", 1.5, 0, 3.8)
    for t in (0.6, 0.7, 0.8, 0.9, 1.0, 1.1, 1.16):
        cue(a, t, "carry", *held_at(t))
    cue(a, 1.17, "swipe", *held_at(1.17))
    cue(a, 1.22, "throw", *held_at(1.22))


# ------------------------------------------------------------------ drop: through the ceiling, claws first
FALLS = 200.0      # from how far up it comes
LANDS = 0.3        # when it is down


@animation("drop")
def _drop():
    a = R.anim("drop", 1.7)
    falls = merge({"hips": (30, 0, 0), "neck": (-24, 0, 0)}, spine(30), shrug(12), quills(30), jaws(50, 16), fins(-24), both(hand, 24, -28, 18), eyes(size=1.6))
    landed = merge({"hips": (42, 0, 0), "neck": (-30, 0, 0), H: (-6, 0, 0)}, spine(54), shrug(14), jaws(16), quills(-12), fins(26, 5), both(hand, 0, -34, 14), eyes(size=1.5))
    screams = merge({"hips": (34, 0, 0), "neck": (-34, 0, 0), H: (-22, 0, 0)}, spine(38), shrug(8), jaws(64, 22), quills(18), fins(28, 6), both(hand, 0, -36, 16), eyes(size=1.6))
    flow(a, [(0, falls), (0.24, falls), (LANDS, landed), (0.5, landed), (0.62, screams), (1.15, screams), (1.7, {})], lag=merge(TRAIL, {"finger": 0.0, "thumb": 0.0}), dt=0.0125)
    after = Curve([(LANDS, -46), (0.38, -50), (0.5, -44), (0.62, -36), (1.15, -34), (1.7, 0)])
    on = Curve([(0, 4), (LANDS, 8), (1.15, 10), (1.7, 0)])

    def height(t):
        return FALLS - (FALLS + 46.0) * (t / LANDS) ** 1.6 if t < LANDS else after(t)
    bake(a, "hips", lambda t: moved(0, height(t), on(t)), "position", dt=0.0125, tol=0.3)

    def foot(leg):
        s = 1 if leg.side == "r" else -1
        lands = (30.0 * s, leg.home[1], 26.0 if s > 0 else 6.0)

        def fn(t):
            hang = (17.0 * s, max(leg.home[1], 86.0 + height(t) - 62.0), 8.0)      # drawn up under it until there is a floor
            k, home = smooth(seg(t, 0.2, LANDS)), smooth(seg(t, 1.2, 1.7))
            return vlerp(vlerp(hang, lands, k), leg.home, home), (40 * (1 - k) + 22 * k) * (1 - home), 24 * (1 - k)
        return fn
    legs = plant(R, a, LEGS, {leg.side: foot(leg) for leg in LEGS}, dt=0.0125)
    spots = {"r": (46.0, 12.0, -52.0), "l": (42.0, 12.0, -40.0)}
    arms = {side: path(a, side, (0, ("to", (0.4, -0.5, 0.76), 0.92)), (0.2, ("to", (0.4, -0.6, 0.7), 0.92)), (LANDS, spots[side]), (1.15, spots[side]), (1.7, "home")) for s, side in SIDES}
    check(a, legs, reach(R, a, ARMS, arms, dt=0.0125, hands={side: held(flat(side, 24, 16), (0, 0), (0.2, 0), (LANDS, 1), (1.15, 1), (1.4, 0), (1.7, 0)) for s, side in SIDES}))
    jitter(a, H, (3, 3, 6), 0.62, 1.15, seed=2.0)
    jitter(a, "jaw", (4, 0, 0), 0.62, 1.15, seed=5.0)
    a.hits.append({"type": "circle", "from": 0.26, "to": 0.42, "x": 0, "z": 1.0, "r": 4.4, "yMin": -1.0, "yMax": 5.0})
    cue(a, LANDS, "slam", 0, 0, 1.6)
    cue(a, 0.62, "scream", 0, 5.6, 3.6)


# ------------------------------------------------------------------ slam: both hands from over its head
@animation("slam")
def _slam():
    a = R.anim("slam", 3.2)
    gather = merge({"hips@p": moved(0, -8, -2)}, spine(10), jaws(-10), both(hand, 0, 40), eyes(size=0.7))
    high = merge({"hips@p": moved(0, 5, -4), "hips": (-4, 0, 0), "belly": (-10, 0, 0), "chest": (-14, 0, 0),
                  "neck": (6, 0, 0), H: (14, 0, 0)}, jaws(14), quills(10), shrug(10), fins(16),
                 both(hand, -20, -20, 12), eyes(size=0.6))
    down = merge({"hips@p": moved(0, -30, 16), "hips": (14, 0, 0), "belly": (26, 0, 0), "chest": (22, 0, 0),
                  "neck": (-18, 0, 0), H: (-18, 0, 0)}, jaws(48, 14), quills(-4), shrug(-3), fins(26, 5),
                 both(hand, 0, -36, 14), eyes(size=1.5))
    flow(a, [(0, {}), (0.55, gather), (1.2, high), (1.32, high), (1.5, down), (2.2, merge(down, jaws(22))), (3.2, {})],
         lag=merge(TRAIL, {"jaw": 0.04}))
    check(a, plant(R, a, LEGS, squat(a)),
          reach(R, a, ARMS, {side: path(a, side, (0, "home"), (0.55, ("to", (0.4, -0.7, 0.6), 0.62)),
                                        (1.2, ("to", (0.3, 0.93, 0.2), 0.97)), (1.32, ("to", (0.28, 0.95, 0.12), 0.97)),
                                        (1.42, ("to", (0.1, 0.3, 0.95), 0.99)),     # out over the front, not down past its chin
                                        (1.5, ("to", (-0.12, -0.9, 0.42), 0.97)), (2.2, ("to", (-0.12, -0.9, 0.42), 0.97)),
                                        (3.2, "home")) for s, side in SIDES}, dt=0.025,
                hands={side: held(flat(side, 18, 26), (0, 0), (1.42, 0), (1.5, 1), (2.3, 1), (2.9, 0), (3.2, 0))
                       for s, side in SIDES}))                  # palms flat on the floor where they land
    jitter(a, H, (2.5, 0, 2.5), 1.48, 2.0, seed=2.0, fade=0.03)
    for bone, amp in (("chest", (1.2, 0, 0)), ("jaw", (4, 0, 0)), ("crown", (3, 0, 0))):
        shake(a, bone, amp, 14, 1.47, 2.0, fade=0.03)
    a.hits.append({"type": "circle", "from": 1.5, "to": 1.8, "x": 0, "z": 5.6, "r": 3.6, "yMin": 0, "yMax": 3.0})
    cue(a, 1.5, "slam", 0, 0, 5.6)


# ------------------------------------------------------------------ peek: it folds down to look in at you
@animation("peek")
def _peek():
    a = R.anim("peek", 5.2)
    low = merge({"hips@p": moved(0, -44, 6), "hips": (16, 0, 0), "belly": (26, 0, 0), "chest": (18, 0, 0),
                 "neck": (-22, 0, 0), H: (-34, 0, 0)}, jaws(-8), quills(-6), fins(-14), hand("l", 0, -37, 12),
                hand("r", 14, 26, 6))
    flow(a, [(0, {}), (1.3, low), (2.1, merge(low, {H: (-34, 8, 38)})), (3.0, merge(low, {H: (-32, -10, -30)})),
             (3.9, merge(low, {H: (-34, 0, 6)}, jaws(16, 6))), (5.2, {})], lag=merge(TRAIL, {"fin_": 0.2}))
    peer = dict(size=1.3)
    flow(a, [(0, eyes()), (1.2, eyes(**peer)), (1.7, eyes(**peer)), (1.78, eyes((2, 0), **peer)),
             (2.3, eyes((2, 0), **peer)), (2.38, eyes((-2, 0.6), **peer)), (2.9, eyes((-2, 0.6), **peer)),
             (2.98, eyes((1.4, -0.8), **peer)), (3.4, eyes((1.4, -0.8), **peer)), (3.46, eyes((0, 0), size=0.5)),
             (4.1, eyes(size=0.5)), (5.2, eyes())], dt=0.02)
    check(a, plant(R, a, LEGS, squat(a)),
          reach(R, a, ARMS, {"l": path(a, "l", (0, "home"), (1.3, ("to", (0.42, -0.72, 0.55), 0.95)),
                                       (3.9, ("to", (0.42, -0.72, 0.55), 0.95)), (5.2, "home")),
                             "r": path(a, "r", (0, "home"), (1.3, ("to", (0.8, 0.15, -0.5), 0.82)),
                                       (3.9, ("to", (0.8, 0.15, -0.5), 0.82)), (5.2, "home"))},
                hands={"l": held(flat("l", 20, 20), (0, 0), (1.0, 0), (1.3, 1), (3.9, 1), (4.4, 0), (5.2, 0))}))
    cue(a, 1.3, "thud", -2.6, 0, 4.4)


# ------------------------------------------------------------------ tap: one claw, three times, on whatever you hide behind
@animation("tap")
def _tap():
    a = R.anim("tap", 3.2)
    lean = merge({"hips@p": moved(0, -14, 6), "neck": (-8, 0, 0), H: (-6, 6, -16)}, spine(20, -6), jaws(-8),
                 {"finger_r2": (58, 0, 0), "finger_r3": (62, 0, 0), "thumb_r": (34, 0, 0), "hand_r": (-14, 0, 0)})
    flow(a, [(0, {}), (0.8, lean), (2.4, lean), (3.2, {})], lag={"fin_": 0.1, "crown": 0.06})
    knocks = (1.05, 1.4, 1.75)
    beats = [(0, {}), (0.8, {"finger_r1": (-26, 0, 0)}), (0.95, {"finger_r1": (-26, 0, 0)})]
    for k in knocks:
        beats += [(k, {"finger_r1": (16, 0, 0), "hand_r@p": moved(0, -1.5, 0)}), (k + 0.15, {"finger_r1": (-24, 0, 0)})]
        cue(a, k, "tap", 0.5, 1.6, 3.8)
    flow(a, beats + [(2.4, {"finger_r1": (-6, 0, 0)}), (3.2, {})], dt=0.02)
    flow(a, [(0, eyes()), (0.8, eyes((1.2, -1), size=0.8)), (2.4, eyes((1.2, -1), size=0.8)), (3.2, eyes())])
    check(a, plant(R, a, LEGS, squat(a)),
          reach(R, a, [ARM["r"]], {"r": path(a, "r", (0, "home"), (0.8, ("to", (-0.1, -0.62, 0.78), 0.93)),
                                             (2.4, ("to", (-0.1, -0.62, 0.78), 0.93)), (3.2, "home"))}))


# ------------------------------------------------------------------ lunge: it draws itself up, goes still, and is suddenly at your face
@animation("lunge")
def _lunge():
    a = R.anim("lunge", 2.6)
    rear = merge({"hips@p": moved(0, 5, -8), "hips": (-6, 0, 0), "neck": (-4, 0, 0), H: (2, 0, 0)}, spine(-16),
                 jaws(-10), quills(12), shrug(6), fins(14), both(hand, 14, -26, 16), eyes(size=0.55))
    still_ = merge(rear, {H: (4, -6, 26), "neck": (-4, 0, 6)})
    strike = merge({"hips@p": moved(0, -40, 38), "hips": (38, 0, 0), "belly": (30, 0, 0), "chest": (34, 0, 0),
                    "neck": (-30, 0, 0), H: (-40, 0, 0)}, jaws(74, 26), quills(-10), shrug(-6), fins(30, 6),
                   both(hand, 30, -30, 18), eyes(size=1.7))
    bitten = merge(strike, jaws(-10, 0), {H: (-30, 0, 0)}, eyes(size=1.0))
    flow(a, [(0, {}), (0.5, rear), (1.0, still_), (1.06, still_), (1.2, strike), (1.3, strike), (1.36, bitten),
             (1.85, bitten), (2.6, {})], lag=merge(TRAIL, {"fin_": 0.02}), dt=0.02)
    # its claws come up beside its head, elbows bent, one higher than the other: nothing about it is a cross
    up = {"r": ((0.7, 0.56, -0.2), 0.78), "l": ((0.84, 0.3, -0.3), 0.86)}
    check(a, plant(R, a, LEGS, squat(a), dt=0.02),
          reach(R, a, ARMS, {side: path(a, side, (0, "home"), (0.5, ("to",) + up[side]),
                                        (1.06, ("to", vadd(up[side][0], (0, 0.05, -0.05)), up[side][1])),
                                        (1.2, ("to", (0.55, 0.3, -0.78), 0.97)),
                                        (1.85, ("to", (0.6, 0.2, -0.77), 0.95)), (2.6, "home")) for s, side in SIDES},
                dt=0.02))
    worry = Curve([(0, 0), (1.36, 0), (1.44, 24), (1.52, -22), (1.6, 20), (1.68, -16), (1.76, 8), (1.85, 0), (2.6, 0)])
    keys = list(a.channels[(H, "rotation")])
    bake(a, H, lambda t: vadd(me_rig.sample_keys(keys, t, (0, 0, 0)), (0, worry(t), 0.4 * worry(t))), dt=0.02, tol=0.3)
    twitch(a, "shoulder_l", 0.82, (0, 0, -7), hold=0.05, snap=0.04)
    a.hits.append({"type": "circle", "from": 1.12, "to": 1.4, "x": 0, "z": 6.3, "r": 1.8, "yMin": 0, "yMax": 4.0})
    cue(a, 1.1, "lunge", 0, 3.0, 5.6)
    cue(a, 1.36, "bite", 0, 1.8, 6.2)


# ------------------------------------------------------------------ death: it buckles, falls on its face and its eyes go out
@animation("death")
def _death():
    a = R.anim("death", 4.6, loop="hold")
    recoil = merge({"hips@p": moved(0, 3, -6), "belly": (-10, 0, 0), "chest": (-16, 0, 6), "neck": (-8, 0, 0),
                    H: (-22, 0, -10)}, jaws(56, 18), quills(10), fins(24, 6), both(hand, 20, -24, 14), eyes(size=1.6))
    reel = merge({"hips@p": moved(-5, -8, 2), "hips": (4, -6, -4), "belly": (10, 8, 4), "chest": (8, 6, 4),
                  "neck": (10, 0, 0), H: (14, -8, 12)}, jaws(20, 6), fins(4), both(hand, 0, 40),
                 eyes((-1, -1), size=0.9))
    kneel = merge({"hips@p": moved(2, -50, 8), "hips": (10, 4, 3), "belly": (12, 0, -3), "chest": (10, 0, -3),
                   "neck": (14, 0, 0), H: (16, 6, -8)}, jaws(14), fins(-6), both(hand, 0, 14),
                  eyes((0, -1.5), size=0.7))
    prone = merge({"hips@p": moved(0, -70, 30), "hips": (58, 0, 0), "belly": (12, 0, 0), "chest": (10, 0, 6),
                   "neck": (-30, 0, 0), H: (-34, 30, 24)}, jaws(26, 4), quills(-12), fins(-18),
                  both(hand, 0, -25, 10), eyes((0, -1.5), size=0.5))
    dead = merge(prone, jaws(32, 8), fins(-30), eyes((0, -1.5), lids=0.02, size=0.4))
    flow(a, [(0, {}), (0.35, recoil), (1.1, reel), (1.9, kneel), (2.25, merge(kneel, {"belly": (6, 0, -3)})),
             (3.0, prone), (3.3, merge(prone, {"belly": (9, 0, 0)})), (4.6, dead)], lag=merge(TRAIL, {"jaw": 0.06}))

    def slide(leg):
        def fn(t):
            k = smooth(seg(t, 2.2, 3.0))                     # its feet go out from under it
            return ((leg.home[0], leg.home[1] + 3 * math.sin(math.pi * k), leg.home[2] + 62 * k),
                    0.22 * max(0.0, -a.value("hips", "position", t)[1]) * (1 - k) + 70 * k, 0.0)
        return fn

    check(a, plant(R, a, LEGS, {leg.side: slide(leg) for leg in LEGS}),
          reach(R, a, ARMS, {"r": path(a, "r", (0, "home"), (0.35, ("to", (0.9, 0.2, -0.38), 0.95)),
                                       (1.1, ("to", (-0.3, -0.5, 0.8), 0.5)), (1.9, ("to", (0.3, -0.9, 0.3), 0.72)),
                                       (3.0, ("to", (0.55, -0.2, 0.82), 0.95)), (4.6, ("to", (0.55, -0.2, 0.82), 0.95))),
                             "l": path(a, "l", (0, "home"), (0.35, ("to", (0.9, 0.26, -0.34), 0.95)),
                                       (1.1, ("to", (0.5, -0.8, 0.3), 0.8)), (1.9, ("to", (0.4, -0.9, 0.2), 0.7)),
                                       (3.0, ("to", (0.8, -0.2, 0.55), 0.93)), (4.6, ("to", (0.8, -0.2, 0.55), 0.93)))},
                hands={side: held(flat(side, 4, 30), (0, 0), (2.5, 0), (3.0, 1), (4.6, 1)) for s, side in SIDES}))
    jitter(a, H, (2, 2, 4), 0.2, 1.0, seed=7.0)
    jitter(a, "jaw", (3, 0, 0), 0.2, 1.0, seed=8.0)
    cue(a, 0.3, "shriek", 0, 9.6, 2.4)
    cue(a, 1.9, "kneel", 0, 0, 0.5)
    cue(a, 3.0, "fall", 0, 0, 5.0)


# ------------------------------------------------------------------ small ones, to play over anything else
@animation("blink")
def _blink():                                   # its eyes go out for a moment
    a = R.anim("blink", 0.4)
    flow(a, [(0, eyes()), (0.06, eyes(lids=0.03)), (0.2, eyes(lids=0.03)), (0.26, eyes()), (0.4, eyes())], dt=0.02)
    for key in [k for k in a.channels if k[1] != "scale"]:
        del a.channels[key]


@animation("glare")
def _glare():                                   # they draw in to two points
    a = R.anim("glare", 1.0, loop="hold")
    flow(a, [(0, eyes()), (0.3, eyes(size=0.45)), (1.0, eyes(size=0.45))], dt=0.025)


@animation("wide")
def _wide():                                    # they flare
    a = R.anim("wide", 1.0, loop="hold")
    flow(a, [(0, eyes()), (0.1, eyes(size=1.9)), (1.0, eyes(size=1.7))], dt=0.02)


@animation("dart")
def _dart():                                    # they hunt about
    a = R.anim("dart", 2.4, loop="loop")
    spots = ((0, (0, 0)), (0.3, (2, 0.4)), (0.7, (-2, 0)), (1.0, (-1, -1)), (1.4, (2, -0.6)), (1.9, (0.5, 1)), (2.2, (0, 0)))
    frames = []
    for i, (t, spot) in enumerate(spots):
        end = spots[i + 1][0] if i + 1 < len(spots) else a.length
        frames += [(t, eyes(spot)), (end - 0.07, eyes(spot))]
    flow(a, frames + [(a.length, eyes((0, 0)))], dt=0.02)
    for key in [k for k in a.channels if k[1] != "position"]:
        del a.channels[key]


@animation("twitch")
def _twitch():                                  # a jerk of the head and one shoulder
    a = R.anim("twitch", 0.6)
    flow(a, [(0, {}), (0.04, {H: (-4, 10, -24), "neck": (0, 4, -8), "shoulder_r": (0, 0, 9), "finger_r2": (-30, 0, 0),
                              "finger_r3": (-22, 0, 0)}),
             (0.22, {H: (-4, 10, -24), "neck": (0, 4, -8), "shoulder_r": (0, 0, 9), "finger_r2": (-30, 0, 0),
                     "finger_r3": (-22, 0, 0)}),
             (0.27, {H: (2, -5, 12), "neck": (0, -2, 3)}), (0.36, {H: (2, -5, 12), "neck": (0, -2, 3)}),
             (0.42, {}), (0.6, {})], dt=0.02)
    cue(a, 0.04, "crack", 0, 9.6, 1.2)


for _name, _make in ANIMS:
    if not SHAPE_ONLY and (not ONLY or _name in ONLY):
        _make()

if __name__ == "__main__":
    R.export(visible_box=(15, 14, 6))
    me_validate.validate(R.name)
