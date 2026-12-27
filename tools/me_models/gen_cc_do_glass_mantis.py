#!/usr/bin/env python3
"""The Obsidian Mantis: a tall hunter grown out of volcanic glass, with two scythes, eyes that see
behind it and wings painted to look like a bigger pair (cc_do_glass_mantis).

Front is -Z, the model's right is +X. About 5 blocks tall. Times match ObsidianMantis.java.
"""

import os
import sys

os.environ["ME_OUT"] = "doom"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_do_kit import (SIDES, bob, finish, hide, hitbox_and_shadow, merge, new_rig,  # noqa: E402
                           seq, side_box, wave, wobble)

R = new_rig("cc_do_glass_mantis")

# ---------------------------------------------------------------- hips and abdomen
R.bone("body", (0, 34, 8), "turn")
R.box("body", (-7, 28, 2), (7, 40, 17), "do_obsidian")
R.box("body", (-8, 33, 6), (8, 35.4, 13), "do_obsidian_edge")
R.bone("abdomen", (0, 34, 15), "body")
R.box("abdomen", (-8, 27, 15), (8, 39, 29), "do_obsidian")
R.box("abdomen", (-9, 25, 28), (9, 38, 43), "do_obsidian")
R.box("abdomen", (-6.4, 26, 42), (6.4, 35, 54), "do_obsidian")
R.box("abdomen", (-3, 27.6, 53), (3, 33, 61), "do_obsidian_edge")
for z, w in ((27, 9), (41, 9.4)):
    R.box("abdomen", (-w, 25.6, z), (w, 38.6, z + 2.4), "do_obsidian_edge")
for s, side in SIDES:
    for z, y in ((19, 31), (32, 30), (45, 29.4)):
        side_box(R, "abdomen", s, 8.6 if z == 32 else 7.6, 9.6 if z == 32 else 8.6, y, y + 1.8, z, z + 7,
                 "do_violet")

# ---------------------------------------------------------------- thorax and head
R.bone("thorax", (0, 36, 6), "body", rotation=(-20, 0, 0))
R.box("thorax", (-5, 34, 1), (5, 68, 11), "do_obsidian")
R.box("thorax", (-2.4, 36, -0.8), (2.4, 66, 1.4), "do_obsidian_edge")
R.box("thorax", (-7, 60, 0), (7, 68, 12), "do_obsidian")
R.box("thorax", (-1.8, 52, -1.6), (1.8, 58, -0.4), "do_violet")
for y in (40, 46):
    R.box("thorax", (-6.4, y, 2), (6.4, y + 2, 10), "do_obsidian_edge")
R.bone("head", (0, 70, 5), "thorax", rotation=(20, 0, 0))
R.box("head", (-13, 75, -4), (13, 83, 9), "do_obsidian")
R.box("head", (-9, 70, -3), (9, 75, 8), "do_obsidian")
R.box("head", (-4.4, 66, -4.6), (4.4, 70, 4), "do_obsidian_edge")
R.box("head", (-1.6, 78, -5), (1.6, 81, -3.6), "do_white")
for s, side in SIDES:
    side_box(R, "head", s, 7.6, 15, 75.4, 84.4, -6.4, 0, "do_violet")               # great eyes
    side_box(R, "head", s, 11.4, 13.4, 78, 81, -7, -6, "black")
    side_box(R, "head", s, 1.4, 4.4, 62.4, 67, -5.6, -3, "do_horn", rot=("z", -22.5 * s))
    ant = "antenna_" + side
    R.bone(ant, (4 * s, 83, -2), "head", rotation=(-20, 0, 18 * s))
    side_box(R, ant, s, 3.4, 4.8, 82, 102, -3, -1.6, "do_obsidian_edge")
    side_box(R, ant, s, 3.1, 5.1, 101.6, 103.6, -3.3, -1.3, "do_violet")

# ---------------------------------------------------------------- the scythes
for s, side in SIDES:
    arm, fore, blade = "arm_" + side, "fore_" + side, "blade_" + side
    R.bone(arm, (8 * s, 64, 5), "thorax", rotation=(8, 0, 16 * s))
    side_box(R, arm, s, 5.4, 11, 45, 66.4, 2, 8, "do_obsidian")
    side_box(R, arm, s, 5, 11.4, 60, 68, 1.4, 8.6, "do_obsidian_edge")
    R.bone(fore, (8 * s, 47, 5), arm, rotation=(8, 0, 0))
    side_box(R, fore, s, 5.8, 10.2, 44, 50.6, -18, 6, "do_obsidian")
    side_box(R, fore, s, 7, 9, 42, 44.4, -14, -2, "do_obsidian_edge")
    R.bone(blade, (8 * s, 47, -17), fore, rotation=(-24, 0, 0))
    side_box(R, blade, s, 6.6, 9.4, 18, 49, -23, -16, "do_obsidian")
    side_box(R, blade, s, 7.2, 8.8, 20, 48, -25.4, -22.6, "do_violet")               # the edge
    side_box(R, blade, s, 6.8, 9.2, 8, 20, -22, -17, "do_obsidian", rot=("x", 22.5))
    side_box(R, blade, s, 7.3, 8.7, 6, 13, -23, -20.4, "do_violet", rot=("x", 22.5))
    for y in (26, 34, 42):
        side_box(R, blade, s, 7.2, 8.8, y, y + 2.2, -17, -12.4, "do_horn", rot=("x", -22.5))

# ---------------------------------------------------------------- four walking legs
LEGS = []
for s, side in SIDES:
    for end, z, turned in (("f", 7, 34), ("b", 15, -36)):
        femur, tibia = "leg_%s%s" % (end, side), "shin_%s%s" % (end, side)
        R.bone(femur, (5 * s, 34, z), "turn", rotation=(0, turned * s, 34 * s))
        side_box(R, femur, s, 4, 24, 32.2, 36, z - 1.8, z + 1.8, "do_obsidian")
        R.bone(tibia, (23 * s, 34, z), femur, rotation=(0, 0, -20 * s))
        side_box(R, tibia, s, 21.4, 25, 32, 37, z - 2, z + 2, "do_violet")
        side_box(R, tibia, s, 22, 24.6, -8, 33, z - 1.3, z + 1.3, "do_obsidian_edge")
        side_box(R, tibia, s, 22.4, 24.2, -12, -7, z - 0.9, z + 0.9, "do_horn")
        LEGS.append((femur, tibia, s, end))

# ---------------------------------------------------------------- wings, with false eyes on them
for s, side in SIDES:
    wing, flash = "wing_" + side, "flash_" + side
    R.bone(wing, (3 * s, 41, 8), "body", rotation=(0, 6 * s, 0))
    side_box(R, wing, s, 0.4, 12, 40.6, 41.4, 8, 50, "do_obsidian_edge")
    side_box(R, wing, s, 4, 17, 40.8, 41.6, 22, 44, "do_obsidian_edge")
    side_box(R, wing, s, 0.8, 9, 41.4, 42, 12, 54, "do_obsidian")
    side_box(R, wing, s, 4, 13, 41.8, 42.4, 30, 40, "do_white")
    side_box(R, wing, s, 6, 11, 42.2, 42.8, 32, 38, "do_violet")
    side_box(R, wing, s, 7.6, 9.4, 42.6, 43.2, 34, 36.4, "black")
    R.bone(flash, (8.5 * s, 43, 35), wing)
    R.cbox(flash, (8.5 * s, 43.4, 35), (14, 0.6, 7), "do_white")
    R.cbox(flash, (8.5 * s, 43.5, 35), (7, 0.6, 14), "do_white")
    R.cbox(flash, (8.5 * s, 43.6, 35), (9, 0.6, 9), "do_violet", rot=("y", 45))

hitbox_and_shadow(R, 36, 80, 72, 48)

# ---------------------------------------------------------------- animations


def arm(side, a=(0, 0, 0), f=(0, 0, 0), b=(0, 0, 0)):
    """One scythe, given for the right side and mirrored for the left."""
    m = 1 if side == "r" else -1
    return {"arm_" + side: (a[0], a[1] * m, a[2] * m), "fore_" + side: (f[0], f[1] * m, f[2] * m),
            "blade_" + side: (b[0], b[1] * m, b[2] * m)}


def arms(a=(0, 0, 0), f=(0, 0, 0), b=(0, 0, 0)):
    return merge(arm("r", a, f, b), arm("l", a, f, b))


def legs(spread=0.0, lift=0.0, knee=0.0):
    pose = {}
    for femur, tibia, s, end in LEGS:
        pose[femur] = (0, 0, spread * s)
        pose[femur + "@p"] = (0, lift, 0)
        pose[tibia] = (0, 0, knee * s)
    return pose


def wings(up, out, flash=0.0):
    return {"wing_r": (up, 0, -out), "wing_l": (up, 0, out), "flash_r@s": flash, "flash_l@s": flash}


idle = R.anim("idle", 2.6, loop="loop", override=False)
bob(idle, "body", 0.7, rate=1)
idle.bake("thorax", "rotation", lambda t: (2 * wobble(t, 2.6, 1), 5 * wobble(t, 2.6, 1, 0.25), 0), dt=0.1)
for t, v in ((0.0, (0, 0, 0)), (0.5, (0, 0, 0)), (0.6, (6, 32, 10)), (1.3, (6, 32, 10)), (1.42, (-4, -28, -8)),
             (2.1, (-4, -28, -8)), (2.2, (0, 0, 0)), (2.6, (0, 0, 0))):
    idle.key("head", "rotation", t, v, "linear")
wave(idle, "arm_r", (5, 0, 0), phase=0.1)
wave(idle, "arm_l", (5, 0, 0), phase=0.6)
wave(idle, "fore_r", (6, 0, 0), rate=2)
wave(idle, "fore_l", (6, 0, 0), rate=2, phase=0.5)
wave(idle, "abdomen", (4, 3, 0), rate=2)
wave(idle, "antenna_r", (12, 0, 6), rate=2)
wave(idle, "antenna_l", (12, 0, -6), rate=2, phase=0.4)

walk = R.anim("walk", 1.0, loop="loop", override=False)
for femur, tibia, s, end in LEGS:
    phase = 0.0 if (end == "f") == (s > 0) else 0.5
    walk.bake(femur, "rotation", lambda t, s=s, p=phase: (
        0, 18 * s * wobble(t, 1.0, 1, p), 14 * s * max(0.0, wobble(t, 1.0, 1, p + 0.25))), dt=0.05)
bob(walk, "body", 1.6, rate=2)
walk.bake("thorax", "rotation", lambda t: (4 * wobble(t, 1.0, 2), 0, 0), dt=0.05)
wave(walk, "arm_r", (10, 0, 0), rate=1)
wave(walk, "arm_l", (10, 0, 0), rate=1, phase=0.5)
wave(walk, "abdomen", (5, 7, 0), rate=1)

FOLDED = merge(arms((20, 0, -6), (-30, 0, 0), (40, 0, 0)), legs(26, -6, -52), {"thorax": (50, 0, 0),
                                                                             "head": (-30, 0, 0)})
spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, merge(FOLDED, {"turn@p": (0, -76, 0)})),
    (0.6, merge(FOLDED, {"turn@p": (0, -22, 0)})),
    (1.0, merge(FOLDED, {"turn@p": (0, -18, 0)})),
    (1.5, merge(arms((-60, 0, 34), (-10, 0, 0), (40, 0, 0)), legs(), wings(76, 40, 0.0),
                {"thorax": (-14, 0, 0), "head": (-10, 0, 0)})),
    (1.7, merge(arms((-66, 0, 40), (-14, 0, 0), (50, 0, 0)), legs(), wings(80, 44, 1.3), {"thorax": (-18, 0, 0)})),
    (2.0, merge(arms((-60, 0, 34), (-10, 0, 0), (40, 0, 0)), legs(), wings(76, 40, 0.0), {"thorax": (-14, 0, 0)})),
    (2.4, merge(arms(), legs(), wings(0, 0))),
])
spawn.cues.append({"at": 1.5, "name": "roar", "x": 0, "y": 4.0, "z": 0.8})

# one scythe down across, then the other
slash = R.anim("slash", 2.8)
UP = {"a": (-160, 0, -26), "f": (20, 0, 0), "b": (0, 0, 0)}
CUT = {"a": (-42, -46, -14), "f": (10, 0, 0), "b": (6, 0, 0)}
THROUGH = {"a": (-14, -54, -20), "f": (16, 0, 0), "b": (-10, 0, 0)}


def scythe(side, p):
    return arm(side, p["a"], p["f"], p["b"])


seq(slash, [
    (0.0, merge(arm("r"), arm("l"), legs())),
    (0.55, merge(scythe("r", UP), arm("l"), legs(), {"thorax": (-10, 24, 0), "head": (0, -14, 0)})),
    (0.86, merge(scythe("r", UP), arm("l", (-30, 0, 16)), legs(), {"thorax": (-14, 30, 0), "head": (0, -16, 0)})),
    (1.0, merge(scythe("r", CUT), arm("l", (-60, 0, 22)), legs(4, -2), {"thorax": (20, -18, 0), "head": (-8, 6, 0)})),
    (1.14, merge(scythe("r", THROUGH), scythe("l", UP), legs(4, -2), {"thorax": (16, -28, 0)})),
    (1.36, merge(scythe("r", THROUGH), scythe("l", UP), legs(), {"thorax": (-10, -30, 0), "head": (0, 16, 0)})),
    (1.5, merge(scythe("r", THROUGH), scythe("l", CUT), legs(4, -2), {"thorax": (20, 18, 0), "head": (-8, -6, 0)})),
    (1.66, merge(scythe("r", THROUGH), scythe("l", THROUGH), legs(4, -2), {"thorax": (18, 26, 0)})),
    (2.1, merge(scythe("r", THROUGH), scythe("l", THROUGH), legs(), {"thorax": (12, 14, 0)})),
    (2.8, merge(arm("r"), arm("l"), legs())),
])
slash.cues.append({"at": 1.0, "name": "whoosh", "x": 0, "y": 2.0, "z": 3.0})

# coils and springs, coming down on both scythes
lunge = R.anim("lunge", 2.8)
coil = merge(legs(12, -12, -26), arms((-30, 0, 30), (-30, 0, 0), (50, 0, 0)), wings(18, 12),
             {"thorax": (20, 0, 0), "head": (-18, 0, 0)})
seq(lunge, [
    (0.0, merge(legs(), arms(), wings(0, 0))),
    (0.7, coil),
    (1.0, merge(coil, {"thorax": (26, 0, 0), "body@p": (0, -2, 3)})),
    (1.3, merge(legs(-10, 4, 30), arms((-160, 0, -20), (10, 0, 0), (0, 0, 0)), wings(68, 34),
                {"turn@p": (0, 34, 0), "thorax": (-18, 0, 0)})),
    (1.6, merge(legs(14, -9, -28), arms((-34, -12, 4), (8, 0, 0), (0, 0, 0)), wings(30, 20),
                {"turn@p": (0, 0, 0), "thorax": (34, 0, 0), "head": (-24, 0, 0)})),
    (2.0, merge(legs(8, -5, -16), arms((-24, -10, 2), (10, 0, 0), (-6, 0, 0)), wings(6, 4),
                {"thorax": (26, 0, 0), "head": (-16, 0, 0)})),
    (2.8, merge(legs(), arms(), wings(0, 0))),
])
lunge.cues.append({"at": 1.6, "name": "clang", "x": 0, "y": 0, "z": 1.6})

# the wings come up and the false eyes flash
stare = R.anim("stare", 3.2)
shown = merge(arms((-44, 0, 62), (-20, 0, 0), (54, 0, 0)), legs(10, -4, -12), {"thorax": (-12, 0, 0),
                                                                              "head": (6, 0, 0)})
seq(stare, [
    (0.0, merge(arms(), legs(), wings(0, 0))),
    (0.5, merge(shown, wings(46, 24, 0.0))),
    (0.9, merge(shown, wings(86, 42, 0.0))),
    (1.2, merge(shown, wings(84, 40, 0.45), {"thorax": (-14, 6, 0)})),
    (1.4, merge(shown, wings(90, 48, 1.7), {"head": (-10, 0, 0), "thorax": (-18, 0, 0)})),
    (1.7, merge(shown, wings(88, 46, 1.3), {"head": (-10, 0, 0), "thorax": (-18, 0, 0)})),
    (2.0, merge(shown, wings(90, 48, 1.7), {"head": (-10, 0, 0), "thorax": (-18, 0, 0)})),
    (2.2, merge(shown, wings(84, 40, 0.0))),
    (3.2, merge(arms(), legs(), wings(0, 0))),
])
stare.cues.append({"at": 1.4, "name": "roar", "x": 0, "y": 4.0, "z": 0.8})

# scythes spread wide at head height, round one way and back
reap = R.anim("reap", 3.2)
wide = merge(arms((-115, 60, -66), (12, 0, 0), (0, 0, 0)), legs(8, -3, -10), {"thorax": (6, 0, 0)})
seq(reap, [
    (0.0, merge(arms(), legs())),
    (0.55, merge(wide, {"turn": (0, -20, 0)})),
    (0.95, merge(wide, {"turn": (0, -74, 0)})),
    (1.2, merge(wide, {"turn": (0, 0, 0)})),
    (1.45, merge(wide, {"turn": (0, 70, 0)})),
    (1.75, merge(wide, {"turn": (0, 74, 0)})),
    (2.0, merge(wide, {"turn": (0, 0, 0)})),
    (2.25, merge(wide, {"turn": (0, -70, 0)})),
    (2.6, merge(wide, {"turn": (0, -40, 0)})),
    (3.2, merge(arms(), legs())),
])
reap.cues.append({"at": 1.2, "name": "whoosh", "x": 0, "y": 2.5, "z": 2.0})

# springs straight up
leap = R.anim("leap", 1.0, loop="hold")
seq(leap, [
    (0.0, merge(legs(), arms(), wings(0, 0))),
    (0.4, merge(legs(14, -14, -30), arms((-10, 0, 20), (-30, 0, 0), (40, 0, 0)), {"thorax": (26, 0, 0)})),
    (0.6, merge(legs(-30, 0, 20), arms((-70, 0, 30), (-20, 0, 0), (40, 0, 0)), wings(72, 36),
                {"thorax": (-10, 0, 0)})),
    (1.0, merge(legs(-24, 0, -14), arms((-70, 0, 26), (-24, 0, 0), (46, 0, 0)), wings(66, 34))),
])

# hanging in the air, one scythe held high: the sign the copies give too
HANG = merge(legs(-20, 0, -26), {"head": (6, 0, 0)})
for who, other in (("r", "l"), ("l", "r")):
    signal = R.anim("signal_" + who, 1.6, loop="loop")
    raised = merge(HANG, arm(who, (-170, 0, -28), (35, 0, 0), (-30, 0, 0)), arm(other, (6, 0, 4), (-26, 0, 0), (20, 0, 0)))
    for n, t in enumerate((0.0, 0.4, 0.8, 1.2, 1.6)):
        beat = 1 if n % 2 else -1
        pose = merge(raised, wings(66 + 12 * beat, 34 + 6 * beat), {"body@p": (0, 1.6 * beat, 0)})
        for key, value in pose.items():
            bone, channel = ((key[:-2], "position") if key.endswith("@p") else
                             (key[:-2], "scale") if key.endswith("@s") else (key, "rotation"))
            v = (value, value, value) if isinstance(value, (int, float)) else value
            signal.key(bone, channel, t, v)

channel = R.anim("channel", 1.6, loop="loop")
base = merge(arms((-96, 0, 44), (-16, 0, 0), (60, 0, 0)), legs(8, -3, -8))
seq(channel, [
    (0.0, merge(base, wings(80, 40), {"thorax": (-10, 0, 0), "head": (0, -16, 0)})),
    (0.4, merge(base, wings(62, 30), {"thorax": (-6, 8, 0)})),
    (0.8, merge(base, wings(80, 40), {"thorax": (-10, 0, 0), "head": (0, 16, 0)})),
    (1.2, merge(base, wings(62, 30), {"thorax": (-6, -8, 0)})),
    (1.6, merge(base, wings(80, 40), {"thorax": (-10, 0, 0), "head": (0, -16, 0)})),
])

blast = R.anim("blast", 1.5)
high = merge(arms((-160, 0, -30), (20, 0, 0), (0, 0, 0)), legs(), wings(88, 48, 1.0),
             {"thorax": (-20, 0, 0), "head": (-14, 0, 0)})
seq(blast, [
    (0.0, merge(arms(), legs(), wings(0, 0))),
    (0.65, high),
    (0.86, merge(high, {"thorax": (-26, 0, 0), "body@p": (0, 3, 0)})),
    (1.0, merge(arms((-36, -10, 8), (10, 0, 0), (0, 0, 0)), legs(16, -11, -30), wings(40, 30, 2.0),
                {"thorax": (38, 0, 0), "head": (-26, 0, 0)})),
    (1.5, merge(arms(), legs(), wings(0, 0))),
])
blast.cues.append({"at": 1.0, "name": "clang", "x": 0, "y": 0, "z": 1.6})

stunned = R.anim("stunned", 1.8, loop="loop")
limp = merge(legs(30, -16, -34), arm("r", (14, 0, 36), (-10, 0, 0), (30, 0, 0)),
             arm("l", (14, 0, 36), (-10, 0, 0), (30, 0, 0)), {"thorax": (46, 0, 0), "abdomen": (-12, 0, 0)})
seq(stunned, [
    (0.0, merge(limp, wings(12, 22), {"head": (6, 24, 34)})),
    (0.45, merge(limp, wings(8, 18), {"head": (14, 0, 6), "thorax": (50, 6, 0)})),
    (0.9, merge(limp, wings(12, 22), {"head": (6, -24, -34)})),
    (1.35, merge(limp, wings(8, 18), {"head": (14, 0, -6), "thorax": (50, -6, 0)})),
    (1.8, merge(limp, wings(12, 22), {"head": (6, 24, 34)})),
])

death = R.anim("death", 2.6, loop="hold")
curled = merge(legs(30, -20, -80), arms((30, 0, 30), (-40, 0, 0), (30, 0, 0)))
seq(death, [
    (0.0, merge(legs(), arms(), wings(0, 0))),
    (0.45, merge(legs(), arms((-156, 0, -32), (20, 0, 0), (0, 0, 0)), wings(88, 46),
                 {"thorax": (-24, 0, 0), "head": (-20, 0, 0)})),
    (1.0, merge(legs(24, -14, -30), arms((-20, 0, 20), (-10, 0, 0), (20, 0, 0)), wings(40, 26),
                {"thorax": (34, 0, 0), "head": (20, 10, 16)})),
    (1.7, merge(curled, wings(4, 26), {"thorax": (96, 0, 10), "head": (-8, 30, 24), "abdomen": (-8, 8, 0)})),
    (1.9, merge(curled, wings(14, 30), {"thorax": (88, 0, 10), "head": (-8, 30, 24), "abdomen": (-4, 8, 0)})),
    (2.1, merge(curled, wings(4, 28), {"thorax": (98, 0, 10), "head": (-10, 30, 24), "abdomen": (-8, 8, 0)})),
    (2.6, merge(curled, wings(4, 28), {"thorax": (98, 0, 10), "head": (-10, 30, 24), "abdomen": (-8, 8, 0)})),
])
death.cues.append({"at": 1.7, "name": "clang", "x": 0, "y": 0.3, "z": 1.5})

hide(R, "flash_r", "flash_l")

SHOTS = {"spawn": [0.6, 1.0, 1.5, 1.7, 2.4], "idle": [0, 0.8, 1.6], "walk": [0, 0.25, 0.5],
         "slash": [0.55, 1.0, 1.36, 1.5, 2.1], "lunge": [0.7, 1.3, 1.6, 2.0], "stare": [0.5, 0.9, 1.4, 2.2],
         "reap": [0.55, 0.95, 1.2, 1.45], "leap": [0.4, 0.6, 1.0], "signal_r": [0, 0.4], "signal_l": [0],
         "channel": [0, 0.4], "blast": [0.65, 1.0], "stunned": [0, 0.9], "death": [0.45, 1.0, 1.7, 2.6]}

if __name__ == "__main__":
    finish(R, (7, 8, 2), SHOTS, (0, 50, 2), 60, yaw=42, pitch=14)
