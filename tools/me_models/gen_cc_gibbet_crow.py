#!/usr/bin/env python3
"""The Gibbet Crow: a crow as big as a cart, beaked in iron, with a gibbet cage dragging from one leg
(cc_gibbet_crow).

Front is -Z, the model's right is +X. About 4 blocks tall, 8 across the wings. Times match GibbetCrow.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import (SIDES, TAU, bob, chain_link, finish, gait, hitbox_and_shadow, new_rig,  # noqa: E402
                         octa, seq, side_box, wave)

R = new_rig("cc_gibbet_crow")

# ---------------------------------------------------------------- body, tail
R.bone("body", (0, 30, 2), "turn")
R.box("body", (-11, 22, -12), (11, 42, 14), "feather")
R.box("body", (-9, 41, -9), (9, 45, 9), "feather_dark")
R.box("body", (-9, 19, -8), (9, 23, 10), "feather_dark")
R.box("body", (-10, 24, -16), (10, 40, -11), "feather_tip")                    # breast
R.box("body", (-7, 20, -15), (7, 26, -11), "feather")
R.bone("tail", (0, 34, 13), "body")
for i, x in enumerate((-9, -4.6, -0.2, 4.2)):
    R.box("tail", (x, 30 - (i % 2), 12), (x + 4.8, 33 - (i % 2), 34 - abs(i - 1.5) * 3), "feather_dark")
R.box("tail", (-7, 33, 12), (7, 36, 24), "feather")
R.box("tail", (-3, 31, 30), (3, 32.6, 40), "feather_tip")

# ---------------------------------------------------------------- neck, head, iron beak
R.bone("neck", (0, 38, -11), "body")
R.box("neck", (-7, 34, -19), (7, 50, -9), "feather")
R.box("neck", (-8, 36, -20), (8, 40, -12), "iron_band")                        # collar
for x in (-7, -2, 3):
    R.box("neck", (x, 30, -20), (x + 4, 37, -17), "feather_tip", rot=("x", 22.5))
R.bone("head", (0, 49, -15), "neck")
R.box("head", (-7.5, 45, -25), (7.5, 58, -12), "feather")
R.box("head", (-6, 57, -22), (6, 60, -13), "feather_dark")
for s, side in SIDES:
    side_box(R, "head", s, 6.6, 8.2, 50, 55, -23, -18, "black")
    side_box(R, "head", s, 7.4, 8.6, 51, 54, -22, -19, "blood")
for x, z, h in ((-3, -18, 7), (0.6, -16, 9), (-1.4, -13, 6)):                  # crest
    R.box("head", (x, 58, z), (x + 2.6, 58 + h, z + 2.6), "feather_tip", rot=("x", 22.5))
R.box("head", (-4.4, 48, -38), (4.4, 55, -24), "iron_dark")                    # upper beak
R.box("head", (-3, 49, -44), (3, 53.4, -37), "iron")
R.box("head", (-1.6, 45.4, -46), (1.6, 51, -43), "iron")                       # hooked tip
R.box("head", (-4.8, 52.6, -34), (4.8, 56, -24), "iron_rivet")
R.bone("jaw", (0, 47, -24), "head")
R.box("jaw", (-3.6, 44, -37), (3.6, 47, -24), "iron_dark")
R.box("jaw", (-2, 44.6, -42), (2, 46.4, -37), "iron")

# ---------------------------------------------------------------- wings, built spread and folded at rest
WING_REST = {}
for s, side in SIDES:
    wing, tip = "wing_" + side, "tip_" + side
    R.bone(wing, (11 * s, 39, -6), "body", rotation=(90, -78 * s, -10 * s))
    side_box(R, wing, s, 10, 30, 38, 41, -9, -3, "feather")
    for i, x in enumerate((10, 15, 20, 25)):
        side_box(R, wing, s, x, x + 5.6, 37.4 + i * 0.3, 38.8 + i * 0.3, -5, 11 + i, "feather_dark")
        side_box(R, wing, s, x, x + 5.2, 39.2 + i * 0.2, 40.4 + i * 0.2, -5, 3 + i, "feather_tip")
    side_box(R, wing, s, 9, 31, 39, 42.4, -10, -8, "iron_band")
    R.bone(tip, (30 * s, 39.5, -6), wing, rotation=(0, -10 * s, 0))
    side_box(R, tip, s, 30, 46, 38.4, 40.6, -8.6, -4, "feather")
    for i, (x, length) in enumerate(((30, 17), (34.6, 18), (39.2, 17), (43.8, 14), (48.4, 10))):
        side_box(R, tip, s, x, x + 4.8, 37.6 + i * 0.25, 39 + i * 0.25, -5, -5 + length, "feather_dark")
        side_box(R, tip, s, x + 1, x + 3.8, 37.8 + i * 0.25, 38.8 + i * 0.25, -5 + length, -1 + length, "feather_tip")
    side_box(R, tip, s, 45, 55, 38.6, 40.2, -8, -3, "feather_dark")

# ---------------------------------------------------------------- legs, talons and the gibbet cage
for s, side in SIDES:
    leg, foot = "leg_" + side, "foot_" + side
    R.bone(leg, (6 * s, 23, 2), "turn")
    side_box(R, leg, s, 3.6, 9, 14, 25, -1, 6, "feather_dark")
    side_box(R, leg, s, 4.8, 7.6, 3, 15, 1, 4, "bronze_dark")
    R.bone(foot, (6.2 * s, 3, 2), leg)
    side_box(R, foot, s, 3, 9.6, 0, 3.2, -2, 6, "bronze_dark")
    for x in (2.2, 5.2, 8.2):
        side_box(R, foot, s, x, x + 2.2, 0, 2.2, -10, -1, "bronze")
        side_box(R, foot, s, x + 0.4, x + 1.8, 0, 1.6, -13, -10, "iron")
    side_box(R, foot, s, 5.2, 7.4, 0, 2.2, 6, 12, "bronze")
R.bone("cage", (8.6, 20, 4), "leg_r")
chain_link(R, "cage", (13, 18.4, 4), 7, 3.4, 1.2, "iron", plane="z")
R.box("cage", (8.4, 20, 3.4), (13.4, 21.4, 4.6), "iron_band")
octa(R, "cage", (13, 14.4, 4), 5.4, 0.8, "iron_dark")
octa(R, "cage", (13, 2.4, 4), 5.4, 0.8, "iron_dark")
for x, z in ((8.6, -0.4), (16.4, -0.4), (8.6, 7.4), (16.4, 7.4), (12.5, -1.4), (12.5, 8.4), (7.6, 3.5),
             (17.4, 3.5)):
    R.box("cage", (x, 2, z), (x + 1, 14, z + 1), "bar")
R.cbox("cage", (13, 6, 4), (5.4, 5.4, 5.4), "bone", rot=("y", 45))
for x in (11.4, 13.6):
    R.box("cage", (x, 6, 0), (x + 1.2, 7.2, 0.8), "black")
hitbox_and_shadow(R, 34, 62, 50, 44)


# ---------------------------------------------------------------- posing
def wings(pose, spread=0.0, flap=0.0, sweep=0.0, tip=None):
    """spread 0 folded .. 1 open; flap raises them; sweep draws them back; tip bends the ends."""
    for s, side in SIDES:
        total = (90 * (1 - spread), -78 * s * (1 - spread) - sweep * s * spread, -10 * s * (1 - spread) + flap * s)
        rest = (90, -78 * s, -10 * s)
        pose["wing_" + side] = (rest[0] - total[0], rest[1] - total[1], total[2] - rest[2])
        bend = flap * 0.5 if tip is None else tip
        total = (0, -10 * s * (1 - spread), bend * s)
        rest = (0, -10 * s, 0)
        pose["tip_" + side] = (rest[0] - total[0], rest[1] - total[1], total[2] - rest[2])
    return pose


def P(spread=0.0, flap=0.0, sweep=0.0, tip=None, **extra):
    pose = wings({}, spread, flap, sweep, tip)
    for k, v in extra.items():
        pose[k.replace("__", "@")] = v
    return pose


idle = R.anim("idle", 3.2, loop="loop", override=False)
frames = []
for t, look, tilt, open_ in ((0, 0, 0, 0), (0.5, 0, 0, 0), (0.7, 30, 14, 0), (1.3, 30, 14, 0), (1.5, -8, 0, 0.06),
                             (2.1, -28, -16, 0), (2.7, -28, -16, 0), (3.2, 0, 0, 0)):
    frames.append((t, P(spread=open_, head=(0, look, tilt), neck=(2, look * 0.3, 0), tail=(4 if t % 1.0 < 0.5 else -2, 0, 0))))
seq(idle, frames)
bob(idle, "body", 0.9, rate=2)
wave(idle, "cage", (0, 0, 8), rate=1)

walk = R.anim("walk", 0.8, loop="loop", override=False)
seq(walk, [
    (0.0, P(spread=0.12, flap=-6, body__p=(0, 0, 0), leg_r=(0, 0, 0), leg_l=(0, 0, 0), neck=(6, 0, 0))),
    (0.2, P(spread=0.3, flap=20, body__p=(0, 6, 0), turn__p=(0, 4, 0), leg_r=(-30, 0, 0), leg_l=(-20, 0, 0),
            foot_r=(30, 0, 0), foot_l=(20, 0, 0), neck=(-8, 0, 0), tail=(10, 0, 0))),
    (0.4, P(spread=0.3, flap=-14, body__p=(0, 4, 0), turn__p=(0, 3, 0), leg_r=(18, 0, 0), leg_l=(10, 0, 0),
            neck=(-4, 0, 0))),
    (0.6, P(spread=0.1, flap=-6, body__p=(0, -3, 0), neck=(14, 0, 0), tail=(-8, 0, 0))),
    (0.8, P(spread=0.12, flap=-6, body__p=(0, 0, 0), leg_r=(0, 0, 0), leg_l=(0, 0, 0), neck=(6, 0, 0))),
])
wave(walk, "cage", (20, 0, 10), rate=1)

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, P(spread=1, flap=40, turn__p=(0, 90, -40), body=(-20, 0, 0), leg_r=(-30, 0, 0), leg_l=(-30, 0, 0))),
    (0.35, P(spread=1, flap=-30, turn__p=(0, 64, -26), body=(-24, 0, 0), leg_r=(-40, 0, 0), leg_l=(-40, 0, 0))),
    (0.7, P(spread=1, flap=38, turn__p=(0, 40, -14), body=(-28, 0, 0), leg_r=(-50, 0, 0), leg_l=(-50, 0, 0))),
    (1.05, P(spread=1, flap=-30, turn__p=(0, 18, -4), body=(-26, 0, 0), leg_r=(-46, 0, 0), leg_l=(-46, 0, 0))),
    (1.4, P(spread=0.9, flap=30, turn__p=(0, 0, 0), body=(10, 0, 0), neck=(14, 0, 0))),
    (1.75, P(spread=1, flap=34, body=(-16, 0, 0), neck=(-24, 0, 0), head=(-22, 0, 0), jaw=(30, 0, 0))),
    (2.4, P()),
])
spawn.cues.append({"at": 1.75, "name": "caw", "x": 0, "y": 3.0, "z": 1.0})

dive = R.anim("dive", 2.8)
seq(dive, [
    (0.0, P()),
    (0.35, P(spread=0.5, flap=10, body__p=(0, -6, 0), neck=(16, 0, 0), leg_r=(-24, 0, 0), leg_l=(-24, 0, 0))),
    (0.6, P(spread=1, flap=48, body=(-22, 0, 0), leg_r=(-10, 0, 0), leg_l=(-10, 0, 0))),
    (0.8, P(spread=1, flap=-36, body=(-18, 0, 0), leg_r=(20, 0, 0), leg_l=(20, 0, 0))),
    (1.05, P(spread=1, flap=40, sweep=10, body=(10, 0, 0))),
    (1.3, P(spread=0.85, flap=22, sweep=44, body=(46, 0, 0), neck=(-20, 0, 0), head=(-16, 0, 0), jaw=(24, 0, 0),
            leg_r=(40, 0, 0), leg_l=(40, 0, 0))),
    (1.6, P(spread=0.85, flap=6, sweep=50, body=(30, 0, 0), neck=(-14, 0, 0), jaw=(30, 0, 0), leg_r=(-50, 0, 0),
            leg_l=(-50, 0, 0))),
    (1.95, P(spread=1, flap=-34, body=(-24, 0, 0), leg_r=(-30, 0, 0), leg_l=(-30, 0, 0))),
    (2.3, P(spread=0.9, flap=26, body=(-8, 0, 0))),
    (2.8, P()),
])
dive.cues.append({"at": 1.0, "name": "caw", "x": 0, "y": 4.0, "z": 0})
dive.cues.append({"at": 1.3, "name": "whoosh", "x": 0, "y": 1.0, "z": 2.0})

gust = R.anim("gust", 2.8)
frames = [(0.0, P()), (0.6, P(spread=0.8, flap=20, body=(-10, 0, 0), neck=(-8, 0, 0))),
          (1.0, P(spread=1, flap=56, sweep=26, body=(-28, 0, 0), neck=(6, 0, 0), leg_r=(20, 0, 0), leg_l=(20, 0, 0)))]
for i, t in enumerate((1.2, 1.45, 1.7, 1.95, 2.2)):
    down = i % 2 == 0
    frames.append((t, P(spread=1, flap=-22 if down else 46, sweep=-30 if down else 18, tip=-30 if down else 30,
                        body=(-24, 0, 0), body__p=(0, 4 if down else -1, 0), neck=(14, 0, 0), jaw=(34, 0, 0),
                        leg_r=(18, 0, 0), leg_l=(18, 0, 0))))
frames.append((2.8, P()))
seq(gust, frames)
gust.cues.append({"at": 1.2, "name": "whoosh", "x": 0, "y": 2.0, "z": 3.0})

peck = R.anim("peck", 2.6)
ready = {"spread": 0.45, "flap": 16}
seq(peck, [
    (0.0, P()),
    (0.7, P(**ready, neck=(-30, 0, 0), head=(-20, 0, 0), body=(-10, 0, 0), jaw=(20, 0, 0))),
    (1.1, P(**ready, neck=(56, 16, 0), head=(16, 8, 0), body=(24, 0, 0), leg_r=(-22, 0, 0), leg_l=(-22, 0, 0))),
    (1.3, P(**ready, neck=(-24, -8, 0), head=(-18, 0, 0), body=(-6, 0, 0), jaw=(26, 0, 0))),
    (1.5, P(**ready, neck=(62, -14, 0), head=(18, -8, 0), body=(30, 0, 0), leg_r=(-28, 0, 0), leg_l=(-28, 0, 0))),
    (1.7, P(**ready, neck=(-26, 6, 0), head=(-20, 0, 0), body=(-8, 0, 0), jaw=(30, 0, 0))),
    (1.9, P(**ready, neck=(66, 0, 0), head=(22, 0, 0), body=(34, 0, 0), leg_r=(-32, 0, 0), leg_l=(-32, 0, 0))),
    (2.6, P()),
])
for at in (1.1, 1.5, 1.9):
    peck.cues.append({"at": at, "name": "peck", "x": 0, "y": 0, "z": 3})

channel = R.anim("channel", 1.2, loop="loop")
seq(channel, [
    (0.0, P(spread=1, flap=38, body=(-18, 0, 0), neck=(-20, 0, 0), head=(-24, 0, 0), jaw=(36, 0, 0))),
    (0.3, P(spread=1, flap=8, body=(-14, 0, 0), neck=(-6, 14, 0), head=(-6, 10, 0), jaw=(4, 0, 0),
            body__p=(0, 3, 0))),
    (0.6, P(spread=1, flap=38, body=(-18, 0, 0), neck=(-20, 0, 0), head=(-24, 0, 0), jaw=(36, 0, 0))),
    (0.9, P(spread=1, flap=8, body=(-14, 0, 0), neck=(-6, -14, 0), head=(-6, -10, 0), jaw=(4, 0, 0),
            body__p=(0, 3, 0))),
    (1.2, P(spread=1, flap=38, body=(-18, 0, 0), neck=(-20, 0, 0), head=(-24, 0, 0), jaw=(36, 0, 0))),
])
wave(channel, "cage", (24, 0, 16), rate=2)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, P(spread=1, flap=30, body=(-16, 0, 0))),
    (0.7, P(spread=1, flap=76, sweep=30, body=(-34, 0, 0), neck=(30, 0, 0), head=(20, 0, 0))),
    (1.0, P(spread=1, flap=-40, sweep=-44, tip=-40, body=(16, 0, 0), neck=(-34, 0, 0), head=(-26, 0, 0),
            jaw=(52, 0, 0), body__p=(0, 4, 0), tail=(-30, 0, 0))),
    (1.5, P()),
])

stunned = R.anim("stunned", 1.8, loop="loop")
slump = P(spread=0.75, flap=-34, sweep=-10, tip=-24, body__p=(0, -12, 0), body=(12, 0, 6), neck=(44, 0, 0),
          head=(26, 0, 12), jaw=(30, 0, 0), leg_r=(-52, 0, 8), leg_l=(-52, 0, -8), foot_r=(52, 0, 0),
          foot_l=(52, 0, 0), tail=(-14, 0, 0))
seq(stunned, [
    (0.0, slump),
    (0.45, dict(slump, **{"neck": (46, 12, 0), "head": (28, 16, -8), "body": (12, 0, -4)})),
    (0.9, dict(slump, **{"neck": (42, 0, 0), "head": (24, 0, -14)})),
    (1.35, dict(slump, **{"neck": (46, -12, 0), "head": (28, -16, 8), "body": (12, 0, 4)})),
    (1.8, slump),
])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, P()),
    (0.3, P(spread=1, flap=60, body=(-30, 0, 0), neck=(-34, 0, 0), head=(-30, 0, 0), jaw=(48, 0, 0),
            turn__p=(0, 14, 0))),
    (0.7, P(spread=1, flap=-20, tip=40, body=(-8, 0, 0), neck=(-10, 0, 0), turn__p=(0, 4, 0))),
    (1.3, P(spread=1, flap=-6, tip=-30, turn=(0, 0, 34), turn__p=(8, -2, 0), body__p=(0, -12, 0),
            neck=(36, 16, 14), head=(26, 20, 18), jaw=(30, 0, 0), leg_r=(-50, 0, 0), leg_l=(20, 0, 0))),
    (2.2, P(spread=1, flap=-2, tip=-6, body__p=(0, -19, 0), body=(8, 0, 6), neck=(48, 30, 20),
            head=(20, 26, 26), jaw=(36, 0, 0), leg_r=(-86, 0, 10), leg_l=(-86, 0, -10), foot_r=(80, 0, 0),
            foot_l=(80, 0, 0), tail=(14, 0, 0), cage=(80, 0, 30))),
])
death.cues.append({"at": 1.3, "name": "thud", "x": 0, "y": 0, "z": 0})

SHOTS = {"spawn": [0.35, 0.7, 1.75, 2.4], "idle": [0, 0.9, 2.3], "walk": [0, 0.2, 0.4, 0.6],
         "dive": [0.6, 0.8, 1.3, 1.6], "gust": [1.0, 1.2, 1.45], "peck": [0.7, 1.1, 1.9],
         "channel": [0, 0.3], "blast": [0.7, 1.0], "stunned": [0, 0.9], "death": [0.3, 0.7, 1.3, 2.2]}

if __name__ == "__main__":
    finish(R, (10, 6, 2), SHOTS, (0, 34, 0), 62, yaw=34, pitch=18)
