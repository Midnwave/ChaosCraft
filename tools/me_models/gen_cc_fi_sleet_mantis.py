#!/usr/bin/env python3
"""The Sleet Mantis: a tall insect of blue ice with two great sickles (cc_fi_sleet_mantis).

Front is -Z, the model's right is +X. About 4.8 blocks to the top of its head.
Times match SleetMantis.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "freezingice/me_attacks"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fi_kit import (SIDES, hitbox_and_shadow, icicle, new_rig, run, seq, side_box, spike,  # noqa: E402
                           wave)

R = new_rig("cc_fi_sleet_mantis")

# ---------------------------------------------------------------- hips and abdomen
R.bone("body", (0, 30, 4), "turn")
R.box("body", (-7, 25, -3), (7, 35, 13), "fi_chitin")
R.box("body", (-5, 34, -1), (5, 37, 11), "fi_chitin_dark")
R.bone("abdomen", (0, 30, 12), "body", rotation=(-8, 0, 0))
for i, (z0, z1, half, y0, y1) in enumerate(((12, 20, 8, 23, 34), (20, 29, 9, 22, 35), (29, 37, 7.6, 23, 34),
                                            (37, 44, 5.6, 25, 33), (44, 50, 3.4, 27, 32))):
    R.box("abdomen", (-half, y0, z0), (half, y1, z1), "fi_chitin" if i % 2 == 0 else "fi_chitin_dark")
    R.box("abdomen", (-half * 0.7, y0 - 1.4, z0 + 1), (half * 0.7, y0 + 0.4, z1 - 1), "fi_chitin_pale")
    spike(R, "abdomen", 0, y1 - 0.4, (z0 + z1) / 2, 7 - i, 3, rot=("x", 22.5))

# ---------------------------------------------------------------- the wings, folded along its back
for s, side in SIDES:
    wing = "wing_" + side
    R.bone(wing, (3 * s, 37, 8), "body", rotation=(-4, 0, -8 * s))
    side_box(R, wing, s, 0.6, 9, 36.6, 37.6, 8, 30, "fi_wing")
    side_box(R, wing, s, 0.8, 7.4, 36.5, 37.5, 30, 45, "fi_wing")
    side_box(R, wing, s, 1, 4.6, 36.4, 37.4, 45, 54, "fi_wing_dark")
    side_box(R, wing, s, 7.6, 9.4, 36.3, 38, 8, 30, "fi_wing_dark")

# ---------------------------------------------------------------- the upright chest
R.bone("thorax", (0, 33, 0), "body", rotation=(-20, 0, 0))
R.box("thorax", (-5.4, 31, -4.6), (5.4, 42, 4), "fi_chitin")
R.box("thorax", (-6.4, 42, -5), (6.4, 56, 3.6), "fi_chitin")
R.box("thorax", (-4, 33, -6), (4, 54, -4), "fi_chitin_pale")
for y in (37, 43, 49):
    R.box("thorax", (-4.6, y, -6.6), (4.6, y + 1.4, -5), "fi_chitin_dark")
R.box("thorax", (-8, 50, -4), (8, 57, 3), "fi_chitin_dark")
for s, side in SIDES:
    spike(R, "thorax", 7 * s, 56, 0, 9, 3, rot=("z", -22.5 * s))
    icicle(R, "thorax", 6 * s, 50.4, 1, 7, 2.6)

# ---------------------------------------------------------------- head
R.bone("neck", (0, 56, -1), "thorax", rotation=(16, 0, 0))
R.box("neck", (-2.6, 55, -3), (2.6, 62, 2), "fi_chitin_dark")
R.bone("head", (0, 61, -1), "neck")
R.box("head", (-11, 66, -6), (11, 73, 2), "fi_chitin")
R.box("head", (-8, 62, -7), (8, 66.4, 1), "fi_chitin")
R.box("head", (-4.4, 58, -8), (4.4, 62.4, -1), "fi_chitin_pale")
R.box("head", (-9, 72.6, -5), (9, 75, 1), "fi_chitin_dark")
for s, side in SIDES:
    side_box(R, "head", s, 7, 13.4, 65, 72.4, -8.4, -2, "fi_blue")
    side_box(R, "head", s, 9.6, 11.4, 67.4, 70, -9, -8.2, "black")
    side_box(R, "head", s, 2.2, 4.4, 56, 59, -9, -6.4, "fi_horn")
    ant = "ant_" + side
    R.bone(ant, (4 * s, 74, -3), "head", rotation=(-30, 0, -24 * s))
    side_box(R, ant, s, 3.5, 4.5, 74, 92, -3.5, -2.5, "fi_chitin_dark")
    side_box(R, ant, s, 3.2, 4.8, 91, 93.4, -3.8, -2.2, "fi_white")
    jaw = "mandible_" + side
    R.bone(jaw, (3 * s, 58, -7), "head")
    side_box(R, jaw, s, 1.4, 3.4, 52.6, 58.4, -9, -7, "fi_ice_pale")

# ---------------------------------------------------------------- the sickle arms
for s, side in SIDES:
    arm, fore, blade = "arm_" + side, "fore_" + side, "blade_" + side
    R.bone(arm, (7 * s, 52, -2), "thorax")
    side_box(R, arm, s, 6.4, 11, 34, 54, -4.4, 0.2, "fi_chitin")
    side_box(R, arm, s, 5.8, 11.6, 48, 55, -5, 1, "fi_chitin_dark")
    R.bone(fore, (9 * s, 36, -2), arm)
    side_box(R, fore, s, 6.8, 11.4, 33, 38.6, -22, 0, "fi_chitin")
    side_box(R, fore, s, 7.6, 10.6, 31, 33.4, -20, -4, "fi_chitin_dark")
    for z in (-17, -12, -7):
        side_box(R, fore, s, 8.4, 9.8, 28.6, 31.4, z, z + 1.6, "fi_ice_pale")
    R.bone(blade, (9 * s, 36, -21), fore)
    side_box(R, blade, s, 7.4, 10.8, 33, 40, -25, -19, "fi_chitin_dark")
    side_box(R, blade, s, 8, 10.2, 38, 52, -26, -20, "fi_ice_deep")
    side_box(R, blade, s, 8.3, 9.9, 50, 58, -30, -24, "fi_ice")
    side_box(R, blade, s, 8.5, 9.7, 55, 60.4, -37, -29, "fi_ice")
    side_box(R, blade, s, 8.6, 9.6, 50, 58, -41, -36, "fi_ice_pale")
    side_box(R, blade, s, 8.7, 9.5, 43, 51, -42.6, -39.6, "fi_ice_pale")
    # The cutting edge glows
    side_box(R, blade, s, 8.6, 9.6, 40, 50, -27, -26, "fi_white")
    side_box(R, blade, s, 8.6, 9.6, 50, 55.4, -31, -30, "fi_white")
    side_box(R, blade, s, 8.7, 9.5, 53.8, 55.2, -36.4, -31, "fi_white")
    side_box(R, blade, s, 8.8, 9.4, 46, 54, -37, -36, "fi_white")

# ---------------------------------------------------------------- four walking legs
LEGS = []
for s, side in SIDES:
    for name, z, yaw in (("m", 1, 22), ("h", 10, -30)):
        leg, shin = "leg_%s%s" % (name, side), "shin_%s%s" % (name, side)
        R.bone(leg, (6 * s, 29, z), "turn", rotation=(0, -yaw * s, 30 * s))
        side_box(R, leg, s, 5, 25, 27, 31.6, z - 2, z + 2, "fi_chitin")
        R.bone(shin, (24 * s, 29, z), leg, rotation=(0, 0, -23 * s))
        side_box(R, shin, s, 22.6, 26, -8, 31, z - 1.6, z + 1.6, "fi_chitin_dark")
        side_box(R, shin, s, 22, 27, -11.4, -8, z - 4, z + 1.8, "fi_chitin")
        LEGS.append((leg, shin, s, name))

hitbox_and_shadow(R, 40, 72, 62, 44)


# ---------------------------------------------------------------- animations
def arm(side, shoulder=(0, 0, 0), elbow=0.0, wrist=0.0, size=1.0, roll=0.0):
    """One sickle: shoulder is (raise forward, swing out, lift sideways) for either side; elbow positive
    folds the forearm up, wrist positive cocks the blade back, roll lays it over flat."""
    s = 1 if side == "r" else -1
    return {"arm_" + side: (-shoulder[0], shoulder[1] * s, shoulder[2] * s), "fore_" + side: (-elbow, 0, 0),
            "blade_" + side: (-wrist, 0, roll * s), "blade_%s@s" % side: size}


def both(shoulder=(0, 0, 0), elbow=0.0, wrist=0.0, size=1.0):
    return dict(arm("r", shoulder, elbow, wrist, size), **arm("l", shoulder, elbow, wrist, size))


def legs(bend):
    """Positive bend drops the body between the knees."""
    pose = {"body@p": (0, -bend * 0.55, 0)}
    for leg, shin, s, _ in LEGS:
        pose[leg] = (0, 0, bend * 0.8 * s)
        pose[shin] = (0, 0, -bend * 0.55 * s)
    return pose


def stalk(a, rate):
    for leg, shin, s, name in LEGS:
        phase = 0.0 if (name == "m") == (s > 0) else 0.5

        def fn(t, s=s, phase=phase):
            u = 2 * math.pi * (rate * t / a.length + phase)
            return (0, -13 * math.sin(u) * s, 12 * max(0.0, math.cos(u)) * s)

        a.bake(leg, "rotation", fn, dt=0.05)


idle = R.anim("idle", 3.2, loop="loop", override=False)
wave(idle, "body", (1.2, 0, 0), rate=1, channel="position")
wave(idle, "thorax", (3, 6, 0), rate=1, phase=0.1)
wave(idle, "head", (4, 14, 8), rate=1, phase=0.35)
wave(idle, "arm_r", (5, 0, 0), rate=2)
wave(idle, "arm_l", (5, 0, 0), rate=2, phase=0.4)
wave(idle, "blade_r", (6, 0, 0), rate=2, phase=0.2)
wave(idle, "blade_l", (6, 0, 0), rate=2, phase=0.6)
wave(idle, "abdomen", (4, 3, 0), rate=2)
wave(idle, "ant_r", (10, 0, 6), rate=3)
wave(idle, "ant_l", (10, 0, -6), rate=3, phase=0.3)

walk = R.anim("walk", 1.2, loop="loop", override=False)
stalk(walk, 1)
wave(walk, "body", (1.6, 1.4, 0), rate=2, channel="position")
wave(walk, "thorax", (4, 0, 3), rate=2)
wave(walk, "head", (6, 0, 0), rate=2, phase=0.3)
wave(walk, "arm_r", (10, 0, 0), rate=1)
wave(walk, "arm_l", (10, 0, 0), rate=1, phase=0.5)
wave(walk, "abdomen", (5, 4, 0), rate=2)

spawn = R.anim("spawn", 2.4)
folded = dict(legs(24), **both((-65, 0, 0), 32, -65), **{"thorax": (79, 0, 0), "neck": (30, 0, 0),
                                                         "head": (26, 0, 0), "abdomen": (-10, 0, 0),
                                                         "ant_r": (80, 0, 0), "ant_l": (80, 0, 0)})
seq(spawn, [
    (0.0, folded),
    (0.6, dict(folded, **{"thorax": (75, 0, 5), "body@p": (0, -13, 0)})),
    (0.8, dict(folded, **{"thorax": (75, 0, -5), "body@p": (0, -13, 0)})),
    # The sickles swing wide on the way round, clear of the ice
    (1.05, dict(legs(17), **both((0, 20, 0), 30, -20), **{"thorax": (45, 0, 0), "neck": (15, 0, 0), "head": (3, 0, 0),
                                                          "abdomen": (-5, 0, 0), "ant_r": (40, 0, 0),
                                                          "ant_l": (40, 0, 0)})),
    (1.3, dict(legs(10), **both((30, 10, 0), 20, -10), **{"thorax": (14, 0, 0), "head": (-20, 0, 0)})),
    (1.65, dict(legs(-8), **both((86, 46, 0), 16, 30, 1.2), **{"thorax": (-20, 0, 0), "neck": (-18, 0, 0),
                                                               "head": (-16, 0, 0), "wing_r": (30, 0, 62),
                                                               "wing_l": (30, 0, -62), "mandible_r": (0, 0, 28),
                                                               "mandible_l": (0, 0, -28)})),
    (2.05, dict(legs(-6), **both((80, 40, 0), 16, 24, 1.2), **{"thorax": (-18, 0, 0), "head": (-12, 0, 0),
                                                               "wing_r": (26, 0, 52), "wing_l": (26, 0, -52)})),
    (2.4, {}),
])
spawn.cues.append({"at": 1.65, "name": "roar", "x": 0, "y": 3.8, "z": 0.8})

# Two sickles cross in an X, then both stab straight down the middle
cross = R.anim("cross", 2.6)
cocked = dict(legs(4), **both((96, 44, 16), 30, 40, 1.15), **{"thorax": (-18, 0, 0), "head": (10, 0, 0),
                                                              "wing_r": (18, 0, 34), "wing_l": (18, 0, -34)})
seq(cross, [
    (0.0, {}),
    (0.6, cocked),
    (0.98, dict(cocked, **{"thorax": (-22, 0, 0)})),
    (1.1, dict(legs(16), **both((43, -34, -6), -24, -20, 1.45), **{"thorax": (34, 0, 0), "head": (-18, 0, 0)})),
    (1.28, dict(legs(12), **both((29, -38, -6), -21, -22, 1.45), **{"thorax": (30, 0, 0), "head": (-18, 0, 0)})),
    (1.55, dict(legs(2), **both((124, 6, 6), 34, 50, 1.2), **{"thorax": (-20, 0, 0), "head": (8, 0, 0)})),
    (1.7, dict(legs(20), **both((59, -2, 0), -21, -10, 1.55), **{"thorax": (41, 0, 0), "head": (-24, 0, 0),
                                                                 "abdomen": (14, 0, 0)})),
    (2.05, dict(legs(19), **both((57, -2, 0), -21, -13, 1.5), **{"thorax": (39, 0, 0), "head": (-22, 0, 0)})),
    (2.6, {}),
], interp="linear")
cross.cues.append({"at": 1.1, "name": "slash", "x": 0, "y": 1.2, "z": 3.0})
cross.cues.append({"at": 1.7, "name": "slam", "x": 0, "y": 0.2, "z": 3.5})

# A high sweep with the right sickle to duck, then a low one back with the left to hop
def high(turn, out):
    """The right sickle held out flat at head height, the whole chest turned."""
    return dict(legs(4), **arm("r", (81, out, 0), -59, -15, 1.75, 85), **arm("l", (20, 20, 0), 20, 0),
                **{"body": (0, turn, 0), "thorax": (8, 0, 0), "head": (0, -turn * 0.5, 0)})


def low(turn, out):
    """The left sickle skimming the ice."""
    return dict(legs(40), **arm("l", (94, out, 0), -34, -27, 1.5, 90), **arm("r", (10, 10, 0), 10, 0),
                **{"body": (0, turn, 0), "thorax": (40, 0, 0), "head": (-30, -turn * 0.5, 0)})


reap = R.anim("reap", 2.8)
seq(reap, [
    (0.0, {}),
    (0.65, high(46, 46)),
    (0.98, high(52, 52)),
    (1.1, high(48, 46)),
    (1.17, high(26, 24)),
    (1.23, high(0, 4)),
    (1.29, high(-26, -20)),
    (1.36, high(-48, -40)),
    (1.68, low(-52, 40)),
    (1.84, low(-50, 46)),
    (1.92, low(-24, 24)),
    (1.98, low(0, 4)),
    (2.04, low(24, -18)),
    (2.12, low(48, -40)),
    (2.8, {}),
], interp="linear")
reap.cues.append({"at": 1.12, "name": "slash", "x": 0, "y": 2.2, "z": 3.0})
reap.cues.append({"at": 1.86, "name": "slash", "x": 0, "y": 0.4, "z": 3.0})
# Crouches, springs (the script lifts it) and drives both sickles into the ice
pounce = R.anim("pounce", 3.0)
seq(pounce, [
    (0.0, {}),
    (0.6, dict(legs(30), **both((20, 18, 0), 40, 10), **{"thorax": (30, 0, 0), "head": (-20, 0, 0),
                                                         "abdomen": (-8, 0, 0)})),
    (0.95, dict(legs(36), **both((26, 24, 0), 46, 16), **{"thorax": (36, 0, 0), "head": (-24, 0, 0)})),
    (1.15, dict(legs(-24), **both((110, 40, 10), 30, 46, 1.2), **{"thorax": (-10, 0, 0), "wing_r": (30, 0, 70),
                                                                  "wing_l": (30, 0, -70)})),
    (1.35, dict(legs(-12), **both((140, 30, 10), 30, 54, 1.3), **{"thorax": (-22, 0, 0), "head": (16, 0, 0),
                                                                  "wing_r": (34, 0, 78), "wing_l": (34, 0, -78)})),
    (1.5, dict(legs(33), **both((59, 6, 0), 0, 6, 1.5), **{"thorax": (47, 0, 0), "head": (-28, 0, 0),
                                                              "wing_r": (8, 0, 20), "wing_l": (8, 0, -20),
                                                              "abdomen": (16, 0, 0)})),
    (1.95, dict(legs(30), **both((53, 6, 0), -3, 2, 1.45), **{"thorax": (45, 0, 0), "head": (-26, 0, 0)})),
    (3.0, {}),
])
pounce.cues.append({"at": 1.5, "name": "slam", "x": 0, "y": 0.1, "z": 2.0})

# Both sickles planted in the ice out in front, drawing the cold up through them
PLANTED = dict(legs(28.4), **both((47.5, 32.6, -2.9), 23, -55, 1.36), **{"thorax": (50, 0, 0), "neck": (-10, 0, 0),
                                                                          "head": (-30, 0, 0),
                                                                          "abdomen": (10, 0, 0)})
channel = R.anim("channel", 1.0, loop="loop")
seq(channel, [
    (0.0, PLANTED),
    (0.25, dict(PLANTED, **{"thorax": (50, 0, 1.5), "head": (-30, 6, 0), "wing_r": (10, 0, 30),
                            "wing_l": (10, 0, -30)})),
    (0.5, PLANTED),
    (0.75, dict(PLANTED, **{"thorax": (50, 0, -1.5), "head": (-30, -6, 0), "wing_r": (10, 0, 30),
                            "wing_l": (10, 0, -30)})),
    (1.0, PLANTED),
], interp="linear")

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, PLANTED),
    (0.6, dict(legs(-12), **both((150, 50, 10), 20, 40, 1.3), **{"thorax": (-30, 0, 0), "head": (-20, 0, 0),
                                                                 "wing_r": (40, 0, 80), "wing_l": (40, 0, -80),
                                                                 "mandible_r": (0, 0, 32),
                                                                 "mandible_l": (0, 0, -32)})),
    (1.0, dict(legs(20), **both((70, 84, 0), -30, -20, 1.6), **{"thorax": (26, 0, 0), "head": (-30, 0, 0),
                                                                "wing_r": (20, 0, 55), "wing_l": (20, 0, -55),
                                                                "mandible_r": (0, 0, 36),
                                                                "mandible_l": (0, 0, -36)})),
    (1.5, {}),
])
blast.cues.append({"at": 1.0, "name": "roar", "x": 0, "y": 3.0, "z": 0.5})

stunned = R.anim("stunned", 1.6, loop="loop")
limp = dict(legs(28), **both((-5, 30, 14), -53, -44), **{"thorax": (61, 0, 8), "neck": (14, 0, 0),
                                                        "head": (18, 0, 26), "abdomen": (-6, 8, 0),
                                                        "ant_r": (70, 0, 20), "ant_l": (80, 0, -10),
                                                        "wing_r": (6, 0, 34), "wing_l": (2, 0, -12)})
limp.update(arm("l", (-20, 30, 14), -62, -48))
seq(stunned, [
    (0.0, limp),
    (0.4, dict(limp, **{"head": (18, 18, 12), "thorax": (59, 0, 3)})),
    (0.8, limp),
    (1.2, dict(limp, **{"head": (18, -18, 40), "thorax": (62, 0, 16)})),
    (1.6, limp),
])

death = R.anim("death", 2.2, loop="hold")
dead = dict(legs(35), **both((30, 60, 20), -30, -44), **{"thorax": (71, 0, 16), "neck": (18, 0, 0),
                                                         "head": (20, 20, 46), "abdomen": (-14, 12, 0),
                                                         "ant_r": (90, 0, 30), "ant_l": (96, 0, -30),
                                                         "wing_r": (0, 0, 66), "wing_l": (0, 0, -50)})
dead.update(arm("l", (-14, 60, 20), -59, -57))
seq(death, [
    (0.0, {}),
    (0.45, dict(legs(-10), **both((140, 40, 0), 30, 30), **{"thorax": (-30, 0, 0), "head": (-30, 0, 0),
                                                            "wing_r": (40, 0, 76), "wing_l": (40, 0, -76)})),
    (0.95, dict(legs(16), **both((40, 30, 0), 0, -10), **{"thorax": (20, 0, -18), "head": (10, 0, -30)})),
    (1.55, dead),
    (2.2, dead),
])
death.cues.append({"at": 1.5, "name": "thud", "x": 0, "y": 0.2, "z": 1.0})

SHOTS = {"spawn": [0, 0.7, 1.3, 1.65], "idle": [0, 0.8, 1.6], "walk": [0, 0.3, 0.6], "cross": [0.6, 1.1, 1.55, 1.7],
         "reap": [0.98, 1.17, 1.29, 1.84, 1.98], "pounce": [0.95, 1.15, 1.35, 1.5], "channel": [0, 0.25],
         "blast": [0.6, 1.0], "stunned": [0, 1.2], "death": [0.45, 0.95, 2.2]}


def tips(anim, t):
    """Where the sickle points end up, in blocks right / up / ahead of its feet."""
    import me_preview
    loaded = me_preview.load(R.name)
    model = loaded[0] if isinstance(loaded, tuple) else loaded
    everything = model.bones
    out = {}
    for name in ("blade_r", "blade_l"):
        # Only that blade keeps its cubes, so only its corners come out
        kept = [dict(b) for b in everything]
        for b in kept:
            if b["name"] != name:
                b["cubes"] = []
            b["parent"] = next((k for k in kept if b["parent"] and k["uuid"] == b["parent"]["uuid"]), None)
        model.bones = kept
        points = [p for quad in model.quads(anim, t) for p in quad[:3]]
        low = min(points, key=lambda p: p[1])
        out[name] = tuple(round(v / 16.0, 2) for v in (low[0], low[1], -low[2]))
        model.bones = everything
    return out

if __name__ == "__main__":
    run(R, (7, 7, 2.5), SHOTS, (0, 40, -6), 54, yaw=44, pitch=16)
    print("channel tips", tips("channel", 0.0))
