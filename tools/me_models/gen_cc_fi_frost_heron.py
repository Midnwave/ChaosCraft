#!/usr/bin/env python3
"""Longshanks: a towering heron of the frozen marsh (cc_fi_frost_heron).

Front is -Z, the model's right is +X. About 6 blocks to the crest.
Times match Longshanks.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "freezingice/me_attacks"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fi_kit import (SIDES, hitbox_and_shadow, icicle, new_rig, octa, run, seq, side_box,  # noqa: E402
                           spike, wave)

R = new_rig("cc_fi_frost_heron")

# ---------------------------------------------------------------- body and tail
R.bone("body", (0, 46, 4), "turn")
octa(R, "body", (0, 48, 4), 9.6, 7, "fi_feather")
R.box("body", (-7, 40, -7), (7, 55, 10), "fi_feather")
R.box("body", (-6, 39, -9), (6, 49, -6), "fi_feather_white")
R.box("body", (-5.4, 54, -5), (5.4, 58, 9), "fi_feather_dark")
R.bone("tail", (0, 50, 12), "body", rotation=(14, 0, 0))
R.box("tail", (-5.4, 46, 10), (5.4, 53, 20), "fi_feather_dark")
R.box("tail", (-3.6, 47, 20), (3.6, 51.6, 28), "fi_feather_dark")
R.box("tail", (-2, 48, 28), (2, 50.6, 35), "fi_ice_deep")

# ---------------------------------------------------------------- wings, folded along its sides
for s, side in SIDES:
    wing, prim = "wing_" + side, "primaries_" + side
    R.bone(wing, (9.6 * s, 55, -2), "body")
    side_box(R, wing, s, 8.4, 12, 41, 57, -5, 9, "fi_feather")
    side_box(R, wing, s, 9, 12.6, 52, 58, -6, 4, "fi_feather_white")
    side_box(R, wing, s, 9, 12.4, 39, 50, 3, 16, "fi_feather_dark")
    R.bone(prim, (10.6 * s, 50, 10), wing, rotation=(12, 0, 0))
    side_box(R, prim, s, 9.4, 11.8, 41, 52, 10, 24, "fi_feather_dark")
    side_box(R, prim, s, 9.6, 11.6, 42, 49, 24, 34, "fi_feather_dark")
    side_box(R, prim, s, 9.8, 11.4, 43, 46.4, 34, 42, "fi_ice_deep")
    for z in (14, 22, 30):
        side_box(R, prim, s, 9.8, 11.4, 37, 42, z, z + 5, "fi_ice_pale")

# ---------------------------------------------------------------- the long neck and head
R.bone("neck_low", (0, 53, -6), "body", rotation=(-30, 0, 0))
R.box("neck_low", (-3.6, 52, -9.6), (3.6, 71, -2.4), "fi_feather_white")
R.box("neck_low", (-4.2, 52, -9), (4.2, 58, -2), "fi_feather")
R.bone("neck_high", (0, 70, -6), "neck_low", rotation=(46, 0, 0))
R.box("neck_high", (-2.8, 69, -9), (2.8, 86, -3.4), "fi_feather_white")
R.box("neck_high", (-1.2, 71, -10), (1.2, 84, -8.6), "fi_feather_dark")
R.bone("head", (0, 85, -6), "neck_high", rotation=(-16, 0, 0))
R.box("head", (-5, 82, -13), (5, 91, -2), "fi_feather_white")
R.box("head", (-5.6, 88, -12), (5.6, 92, -3), "fi_feather_dark")
for s, side in SIDES:
    side_box(R, "head", s, 4.6, 5.8, 84.6, 88.4, -11, -7, "fi_blue")
    side_box(R, "head", s, 5.4, 6.2, 85.6, 87.6, -10.4, -8.6, "black")
R.bone("crest", (0, 91, -4), "head")
for x, length, y in ((0, 18, 91), (-2.6, 13, 89.6), (2.6, 13, 89.6)):
    R.box("crest", (x - 0.7, y, -4), (x + 0.7, y + 1.4, -4 + length), "fi_ice_deep")
    R.box("crest", (x - 1, y - 0.2, -4 + length), (x + 1, y + 1.6, -1 + length), "fi_white")
# The beak: a long spear of ice
R.box("head", (-2.8, 84, -22), (2.8, 88, -13), "fi_horn")
R.box("head", (-2, 84.4, -33), (2, 87, -22), "fi_ice_pale")
R.box("head", (-1.2, 84.8, -42), (1.2, 86.4, -33), "fi_ice")
R.bone("jaw", (0, 84, -13), "head")
R.box("jaw", (-2.4, 81.8, -24), (2.4, 84, -13), "fi_horn")
R.box("jaw", (-1.4, 82.4, -36), (1.4, 84, -24), "fi_ice_pale")

# ---------------------------------------------------------------- stilt legs
for s, side in SIDES:
    thigh, shin, foot = "thigh_" + side, "shin_" + side, "foot_" + side
    R.bone(thigh, (6 * s, 44, 5), "turn", rotation=(24, 0, 0))
    side_box(R, thigh, s, 3.6, 8.4, 24, 45, 2.6, 7.4, "fi_feather_dark")
    R.bone(shin, (6 * s, 25, 5), thigh, rotation=(-40, 0, 0))
    side_box(R, shin, s, 4.4, 7.6, 2, 26, 3.4, 6.6, "fi_leg")
    side_box(R, shin, s, 3.8, 8.2, 22, 27, 2.8, 7.2, "fi_leg")
    R.bone(foot, (6 * s, 3, 5), shin, rotation=(16, 0, 0))
    side_box(R, foot, s, 4.6, 7.4, 0.2, 4, 3.6, 6.4, "fi_leg")
    side_box(R, foot, s, 5, 7, 0, 2, -9, 4, "fi_leg")
    side_box(R, foot, s, 0.4, 5, 0, 1.6, -5, -3, "fi_leg")
    side_box(R, foot, s, 7, 11.6, 0, 1.6, -5, -3, "fi_leg")
    side_box(R, foot, s, 5.2, 6.8, 0, 1.6, 6, 12, "fi_leg")
    side_box(R, foot, s, 5.2, 6.8, 0, 2.4, -12, -9, "fi_ice")
for x, length in ((-6, 6), (0, 8), (6, 5)):
    icicle(R, "body", x, 40.4, -3, length, 2.4)

hitbox_and_shadow(R, 32, 92, 80, 32)


# ---------------------------------------------------------------- animations
def neck(low, high, head):
    """Positive bends each part of the neck down and forward."""
    return {"neck_low": (low, 0, 0), "neck_high": (high, 0, 0), "head": (head, 0, 0)}


def wings(spread, sweep=0.0, droop=0.0):
    """spread lifts both wings out from its sides; sweep swings their tips forward."""
    return {"wing_r": (droop, -sweep, spread), "wing_l": (droop, sweep, -spread),
            "primaries_r": (0, 0, spread * 0.25), "primaries_l": (0, 0, -spread * 0.25)}


def squat(amount):
    """Bends the legs and lowers the body; amount 1 is right down."""
    pose = {"body@p": (0, -18 * amount, 0)}
    for s, side in SIDES:
        pose["thigh_" + side] = (-52 * amount, 0, 0)
        pose["shin_" + side] = (100 * amount, 0, 0)
        pose["foot_" + side] = (-48 * amount, 0, 0)
        pose["thigh_%s@p" % side] = (0, -18 * amount, 0)
    return pose


def stride(a, rate):
    for s, side in SIDES:
        phase = 0.0 if s > 0 else 0.5

        def hip(t, phase=phase):
            return (24 * math.sin(2 * math.pi * (rate * t / a.length + phase)), 0, 0)

        def knee(t, phase=phase):
            return (-46 * max(0.0, math.cos(2 * math.pi * (rate * t / a.length + phase))), 0, 0)

        def ankle(t, phase=phase):
            u = 2 * math.pi * (rate * t / a.length + phase)
            return (-24 * math.sin(u) + 46 * max(0.0, math.cos(u)), 0, 0)

        a.bake("thigh_" + side, "rotation", hip, dt=0.05)
        a.bake("shin_" + side, "rotation", knee, dt=0.05)
        a.bake("foot_" + side, "rotation", ankle, dt=0.05)


idle = R.anim("idle", 3.2, loop="loop", override=False)
wave(idle, "body", (0, 0.8, 0), rate=1, channel="position")
wave(idle, "neck_low", (5, 0, 0), rate=1, phase=0.1)
wave(idle, "neck_high", (7, 8, 0), rate=1, phase=0.35)
wave(idle, "head", (5, 14, 0), rate=1, phase=0.55)
wave(idle, "wing_r", (0, 0, 2.4), rate=2, base=(0, 0, 2.4))
wave(idle, "wing_l", (0, 0, -2.4), rate=2, base=(0, 0, -2.4))
wave(idle, "crest", (6, 0, 0), rate=2)
wave(idle, "tail", (4, 6, 0), rate=2)

walk = R.anim("walk", 1.2, loop="loop", override=False)
stride(walk, 1)
wave(walk, "body", (0, 1.6, 0), rate=2, channel="position")
wave(walk, "neck_low", (7, 0, 0), rate=2, phase=0.15)
wave(walk, "neck_high", (9, 0, 0), rate=2, phase=0.45)
wave(walk, "head", (6, 0, 0), rate=2, phase=0.7)
wave(walk, "crest", (8, 0, 0), rate=2)

spawn = R.anim("spawn", 2.4)
curled = dict(squat(1), **neck(-40, 120, 40), **wings(0), **{"crest": (-20, 0, 0)})
seq(spawn, [
    (0.0, curled),
    (0.6, dict(curled, **{"body@p": (0, -17, 0), "body": (0, 0, 4)})),
    (0.9, dict(curled, **{"body@p": (0, -18, 0), "body": (0, 0, -4)})),
    (1.4, dict(squat(0.4), **neck(10, 30, 10), **wings(30))),
    (1.75, dict(neck(-24, -34, -22), **wings(100, 0), **{"jaw": (34, 0, 0), "body": (-12, 0, 0),
                                                         "body@p": (0, 3, 0), "crest": (30, 0, 0)})),
    (2.1, dict(neck(-18, -24, -14), **wings(76), **{"jaw": (26, 0, 0), "body": (-8, 0, 0), "crest": (24, 0, 0)})),
    (2.4, {}),
])
spawn.cues.append({"at": 1.75, "name": "roar", "x": 0, "y": 5.0, "z": 0.8})

# Three stabs of the beak: ahead, then to its right, then to its left
jab = R.anim("jab", 3.0)


def cocked(turn):
    return dict(neck(-44, -30, 56), **{"body": (-8, turn * 0.5, 0), "neck_low": (-44, turn * 0.3, 0),
                                       "head": (50, turn * 0.2, 0), "crest": (24, 0, 0)})


def stab(turn):
    """The beak driven into the ice about four and a half blocks out."""
    pose = dict(squat(0.62), **{"body": (44, turn * 0.6, 0), "neck_low": (66, turn * 0.4, 0),
                                "neck_high": (-20, 0, 0), "head": (-44, 0, 0), "crest": (-10, 0, 0),
                                "tail": (-24, 0, 0)})
    pose.update(wings(26, -10))
    return pose


seq(jab, [
    (0.0, {}),
    (0.6, cocked(0)),
    (0.96, cocked(0)),
    (1.1, stab(0)),
    (1.28, stab(0)),
    (1.45, cocked(44)),
    (1.6, stab(44)),
    (1.78, stab(44)),
    (1.95, cocked(-44)),
    (2.1, stab(-44)),
    (2.4, stab(-44)),
    (3.0, {}),
], interp="linear")
jab.cues.append({"at": 1.1, "name": "snap", "x": 0, "y": 0.2, "z": 4.5})

# Dips its head to the ice and drags it round in an arc, then back again
sweep = R.anim("sweep", 3.1)


def scythe(turn):
    pose = dict(squat(0.85), **{"body": (46, turn, 0), "neck_low": (62, 0, 0), "neck_high": (-10, 0, 0),
                                "head": (-60, 0, 0), "tail": (-30, -turn * 0.3, 0)})
    pose.update(wings(44, -16))
    return pose


seq(sweep, [
    (0.0, {}),
    (0.7, scythe(84)),
    (1.0, scythe(92)),
    (1.1, scythe(78)),
    (1.25, scythe(0)),
    (1.4, scythe(-78)),
    (2.0, scythe(-92)),
    (2.2, scythe(-78)),
    (2.35, scythe(0)),
    (2.5, scythe(78)),
    (3.1, {}),
], interp="linear")
sweep.cues.append({"at": 1.1, "name": "slash", "x": 0, "y": 0.3, "z": 3.5})
sweep.cues.append({"at": 2.2, "name": "slash", "x": 0, "y": 0.3, "z": 3.5})

# Two mighty beats of its wings send the wind across the yard in lanes
gale = R.anim("gale", 3.0)
back = dict(wings(112, -30), **neck(-20, -10, 14), **{"body": (-18, 0, 0), "body@p": (0, 4, 4), "crest": (26, 0, 0)})
beat = dict(wings(54, 70), **neck(24, 10, -14), **{"body": (14, 0, 0), "body@p": (0, -3, -4), "crest": (-14, 0, 0)})
seq(gale, [
    (0.0, {}),
    (0.6, back),
    (1.0, dict(back, **wings(124, -36))),
    (1.2, beat),
    (1.45, dict(beat, **wings(20, 30))),
    (1.75, back),
    (1.85, dict(back, **wings(124, -36))),
    (2.0, beat),
    (2.3, dict(beat, **wings(20, 30))),
    (3.0, {}),
], interp="linear")
gale.cues.append({"at": 1.2, "name": "clap", "x": 0, "y": 3.0, "z": 1.0})

# Stands on one leg, head drawn down on its breast, and lets the cold gather
channel = R.anim("channel", 2.0, loop="loop")
rest = dict(neck(-36, 96, -34), **wings(8), **{"thigh_l": (-60, 0, 0), "shin_l": (118, 0, 0), "foot_l": (20, 0, 0),
                                               "crest": (-10, 0, 0)})
seq(channel, [
    (0.0, rest),
    (0.5, dict(rest, **{"body": (0, 0, 2), "body@p": (0.6, 0, 0), "head": (-30, 6, 0)})),
    (1.0, rest),
    (1.5, dict(rest, **{"body": (0, 0, -2), "body@p": (-0.6, 0, 0), "head": (-38, -6, 0)})),
    (2.0, rest),
])

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, rest),
    (0.6, dict(neck(-30, -40, -30), **wings(132, -20), **{"body": (-20, 0, 0), "body@p": (0, 6, 0),
                                                          "jaw": (30, 0, 0), "crest": (34, 0, 0)})),
    (1.0, dict(neck(36, 6, -18), **wings(64, 76), **{"body": (16, 0, 0), "body@p": (0, -5, -2), "jaw": (40, 0, 0),
                                                     "crest": (-20, 0, 0)})),
    (1.5, {}),
])
blast.cues.append({"at": 1.0, "name": "roar", "x": 0, "y": 4.0, "z": 1.0})

stunned = R.anim("stunned", 1.6, loop="loop")
reel = dict(squat(0.8), **neck(56, 46, 10), **wings(48, 20), **{"body": (12, 0, 10), "jaw": (22, 0, 0),
                                                                "crest": (-24, 0, 0)})
seq(stunned, [
    (0.0, reel),
    (0.4, dict(reel, **{"neck_low": (56, 22, 0), "head": (10, 0, 24), "body": (12, 0, 4)})),
    (0.8, reel),
    (1.2, dict(reel, **{"neck_low": (56, -22, 0), "head": (10, 0, -24), "body": (12, 0, 16)})),
    (1.6, reel),
])

death = R.anim("death", 2.2, loop="hold")
fallen = dict(squat(1), **neck(64, 26, -66), **wings(72, 6), **{"body": (8, 0, 22), "body@p": (0, -27, 0),
                                                                "jaw": (30, 0, 0), "crest": (-30, 0, 0),
                                                                "thigh_r": (-66, 0, 30), "thigh_l": (-40, 0, -20),
                                                                "thigh_r@p": (4, -27, 0), "thigh_l@p": (-4, -27, 0)})
seq(death, [
    (0.0, {}),
    (0.45, dict(neck(-34, -44, -30), **wings(124, -10), **{"body": (-24, 0, 0), "body@p": (0, 6, 0),
                                                           "jaw": (44, 0, 0), "crest": (34, 0, 0)})),
    (1.0, dict(squat(0.6), **neck(20, 40, 0), **wings(60), **{"body": (14, 0, -10)})),
    (1.6, fallen),
    (2.2, fallen),
])
death.cues.append({"at": 1.55, "name": "thud", "x": 0, "y": 0.2, "z": 1.0})

SHOTS = {"spawn": [0, 0.9, 1.4, 1.75], "idle": [0, 0.8, 1.6], "walk": [0, 0.3, 0.6, 0.9], "jab": [0.6, 1.1, 1.6, 2.1],
         "sweep": [1.0, 1.1, 1.25, 1.4], "gale": [1.0, 1.2, 1.85, 2.0], "channel": [0, 0.5], "blast": [0.6, 1.0],
         "stunned": [0, 0.4], "death": [0.45, 1.0, 2.2]}


def beak(anim, t):
    """Where the beak's point is, in blocks right / up / ahead of its feet."""
    import me_preview
    loaded = me_preview.load(R.name)
    model = loaded[0] if isinstance(loaded, tuple) else loaded
    everything = model.bones
    kept = [dict(b) for b in everything]
    for b in kept:
        if b["name"] != "head":
            b["cubes"] = []
        b["parent"] = next((k for k in kept if b["parent"] and k["uuid"] == b["parent"]["uuid"]), None)
    model.bones = kept
    points = [p for quad in model.quads(anim, t) for p in quad[:3]]
    model.bones = everything
    low = min(points, key=lambda p: p[1])
    return tuple(round(v / 16.0, 2) for v in (low[0], low[1], -low[2]))


if __name__ == "__main__":
    run(R, (9, 8, 3), SHOTS, (0, 48, -10), 66, yaw=62, pitch=14)
    print("jab beak", beak("jab", 1.1), "right", beak("jab", 1.6), "left", beak("jab", 2.1))
    print("sweep beak", beak("sweep", 1.1), beak("sweep", 1.25), beak("sweep", 1.4))
