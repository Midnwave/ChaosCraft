#!/usr/bin/env python3
"""The Iron Matron: an iron maiden that walks, with spiked doors she swings open and chains for hands
(cc_iron_matron).

Front is -Z, the model's right is +X. About 5 blocks tall. Times match IronMatron.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import (SIDES, bob, chain_link, finish, hitbox_and_shadow, new_rig,  # noqa: E402
                         octa, seq, side_box, wave)

R = new_rig("cc_iron_matron")

# ---------------------------------------------------------------- feet and skirt
for s, side in SIDES:
    foot = "foot_" + side
    R.bone(foot, (7 * s, 5, -8), "turn")
    side_box(R, foot, s, 3.5, 11, 0, 4.6, -20, 2, "iron_dark")
    side_box(R, foot, s, 4.5, 10, 4.6, 7, -15, -2, "iron_band")
    for x in (4, 6.4, 8.8):
        side_box(R, foot, s, x, x + 1.6, 0.4, 2.4, -23, -20, "iron_rivet")

R.bone("skirt", (0, 8, 0), "turn")
octa(R, "skirt", (0, 15, 0), 16.4, 9.6, "iron")
octa(R, "skirt", (0, 6.4, 0), 17.8, 1.6, "iron_band")
octa(R, "skirt", (0, 15.5, 0), 17.0, 1.0, "iron_band")
octa(R, "skirt", (0, 24.4, 0), 15.6, 1.4, "iron_rivet")
for x in (-9, -3, 3, 9):
    R.box("skirt", (x - 0.6, 7, -17.4), (x + 0.6, 24, -16.4), "iron_dark")

# ---------------------------------------------------------------- the coffin of her body
R.bone("torso", (0, 26, 0), "skirt")
R.box("torso", (-13, 25, -4), (13, 28, 10), "iron_dark")                        # floor of it
R.box("torso", (-13, 28, 6), (13, 62, 10), "iron")                              # back
R.box("torso", (-11, 28, 5.4), (11, 60, 6), "soot")
for s, side in SIDES:
    side_box(R, "torso", s, 11, 13.4, 28, 62, -4, 6, "iron")
    side_box(R, "torso", s, 12.4, 14, 30, 33, -4.4, 10.4, "iron_rivet")
    side_box(R, "torso", s, 12.4, 14, 55, 58, -4.4, 10.4, "iron_rivet")
R.box("torso", (-13.4, 60, -4), (13.4, 64, 10.4), "iron_band")                   # lintel
R.box("torso", (-9, 63, -1), (9, 66, 9), "iron_dark")
for x in (-7.5, -2.5, 2.5, 7.5):
    for y in (34, 46, 56):
        R.box("torso", (x - 0.7, y - 0.7, 2.2), (x + 0.7, y + 0.7, 5.6), "bar")
R.box("torso", (-10, 34, 10), (10, 37, 11.6), "iron_rivet")
R.box("torso", (-10, 50, 10), (10, 53, 11.6), "iron_rivet")
R.bone("heart", (0, 43, 3), "torso")
R.cbox("heart", (0, 43, 3), (7, 9, 4), "core")
R.cbox("heart", (0, 43, 2.6), (4, 5, 4.4), "blood", rot=("z", 45))
chain_link(R, "heart", (0, 53, 3), 11, 3, 1.0, "rust")

# ---------------------------------------------------------------- the doors, hinged at her sides
for s, side in SIDES:
    door = "door_" + side
    R.bone(door, (13 * s, 44, -5), "torso")
    side_box(R, door, s, 0.3, 13, 26, 61, -8, -4.2, "iron")
    side_box(R, door, s, 1.4, 11.6, 58, 63.4, -7.4, -4.6, "iron_dark")
    for y in (28, 41, 54):
        side_box(R, door, s, 0.2, 13.4, y, y + 3.2, -9, -7.8, "iron_band")
    side_box(R, door, s, 0.3, 1.8, 27, 60, -8.8, -7.6, "iron_rivet")
    side_box(R, door, s, 4.4, 9.4, 45, 51, -8.8, -7.8, "iron_dark")              # a carved plate
    side_box(R, door, s, 5.8, 8.0, 46.6, 49.4, -9.2, -8.6, "brass")
    for x in (3, 7.4, 11):
        for y in (33, 40, 47, 55):
            side_box(R, door, s, x - 0.7, x + 0.7, y - 0.7, y + 0.7, -4.4, 0.6, "bar")
    side_box(R, door, s, 12.2, 14.8, 30, 34, -6.6, -3, "rust")                   # hinges
    side_box(R, door, s, 12.2, 14.8, 53, 57, -6.6, -3, "rust")

# ---------------------------------------------------------------- the matron's head
R.bone("head", (0, 65, 1), "torso")
octa(R, "head", (0, 66, 0), 8.4, 1.6, "iron_band")
R.box("head", (-6, 67, -8), (6, 79, 1), "mask")
R.box("head", (-8, 66, -3), (8, 81, 8), "cloth_dark")                            # wimple
R.box("head", (-6.8, 79, -8.6), (6.8, 82, -1), "cloth_dark")
for s, side in SIDES:
    side_box(R, "head", s, 6, 8.4, 66, 78, -7.4, -2, "cloth_dark")
    side_box(R, "head", s, 1.4, 4.4, 73, 75.2, -8.5, -7.8, "black")
    side_box(R, "head", s, 2.2, 3.6, 73.3, 74.8, -8.9, -8.3, "amber")
    side_box(R, "head", s, 1.2, 4.8, 75.6, 76.6, -8.6, -7.9, "black")
R.box("head", (-0.7, 70.4, -8.8), (0.7, 74, -7.9), "mask")                        # nose
R.box("head", (-2.6, 68.6, -8.4), (2.6, 69.6, -7.9), "black")                     # thin mouth
for x, h in ((-6, 5), (-3, 7), (-0.8, 10), (1.4, 7), (4.4, 5)):
    R.box("head", (x, 81, 0), (x + 1.6, 81 + h, 1.6), "iron_rivet")

# ---------------------------------------------------------------- arms ending in chains
for s, side in SIDES:
    arm, fore, chain = "arm_" + side, "forearm_" + side, "chain_" + side
    R.bone(arm, (16 * s, 56, 2), "torso")
    side_box(R, arm, s, 13.4, 21, 53, 61, -3, 7, "iron_band")
    side_box(R, arm, s, 16, 19, 39, 53, 0.4, 3.6, "iron_dark")
    side_box(R, arm, s, 15.4, 19.6, 45, 48, -0.2, 4.2, "rust")
    R.bone(fore, (17.5 * s, 39, 2), arm)
    side_box(R, fore, s, 15.6, 19.4, 22, 39, 0, 4, "iron")
    side_box(R, fore, s, 14.6, 20.4, 20, 25, -1.2, 5.2, "iron_rivet")             # cuff
    R.bone(chain, (17.5 * s, 21, 2), fore)
    for i, plane in enumerate(("x", "z", "x")):
        chain_link(R, chain, (17.5 * s, 18.4 - i * 4.4, 2), 5.6, 3.6, 1.2, "rust", plane=plane)
    R.cbox(chain, (17.5 * s, 5, 2), (6.4, 6.4, 6.4), "iron_dark")
    R.cbox(chain, (17.5 * s, 5, 2), (8.6, 1.6, 1.6), "bar")
    R.cbox(chain, (17.5 * s, 5, 2), (1.6, 8.6, 1.6), "bar")
    R.cbox(chain, (17.5 * s, 5, 2), (1.6, 1.6, 8.6), "bar")

hitbox_and_shadow(R, 32, 76, 68, 46)


# ---------------------------------------------------------------- posing
def P(doors=0.0, arms=(0, 0, 0), fore=(0, 0, 0), **extra):
    """doors: degrees each has swung open. arms/fore are (swing forward is -x, turn, spread out is +z)."""
    pose = {"door_r": (0, doors, 0), "door_l": (0, -doors, 0),
            "arm_r": (arms[0], arms[1], arms[2]), "arm_l": (arms[0], -arms[1], -arms[2]),
            "forearm_r": (fore[0], fore[1], fore[2]), "forearm_l": (fore[0], -fore[1], -fore[2])}
    for k, v in extra.items():
        pose[k.replace("__", "@")] = v
    return pose


idle = R.anim("idle", 3.2, loop="loop", override=False)
seq(idle, [
    (0.0, P(arms=(0, 0, 4))),
    (0.8, P(arms=(-3, 0, 7), head=(0, 0, 7), doors=0)),
    (1.3, P(arms=(-4, 0, 8), head=(3, 16, 8), doors=16)),
    (1.6, P(arms=(-2, 0, 6), head=(3, 16, 8), doors=2)),
    (2.4, P(arms=(2, 0, 4), head=(0, -14, -6), doors=0)),
    (3.2, P(arms=(0, 0, 4))),
])
bob(idle, "torso", 0.7, rate=2)
wave(idle, "chain_r", (5, 0, 4), rate=1)
wave(idle, "chain_l", (5, 0, 4), rate=1, phase=0.5)
wave(idle, "heart", (0.06, 0.06, 0.06), rate=4, base=(1, 1, 1), channel="scale")

walk = R.anim("walk", 0.9, loop="loop", override=False)
seq(walk, [
    (0.0, P(arms=(12, 0, 8), skirt=(3, 0, 5), head=(0, 0, -4), foot_r__p=(0, 0, -4), foot_l__p=(0, 0, 4))),
    (0.225, P(arms=(0, 0, 8), skirt=(3, 0, 0), foot_r__p=(0, 0, 0), foot_l__p=(0, 4, 0), turn__p=(0, 1.6, 0))),
    (0.45, P(arms=(-12, 0, 8), skirt=(3, 0, -5), head=(0, 0, 4), foot_r__p=(0, 0, 4), foot_l__p=(0, 0, -4))),
    (0.675, P(arms=(0, 0, 8), skirt=(3, 0, 0), foot_r__p=(0, 4, 0), foot_l__p=(0, 0, 0), turn__p=(0, 1.6, 0))),
    (0.9, P(arms=(12, 0, 8), skirt=(3, 0, 5), head=(0, 0, -4), foot_r__p=(0, 0, -4), foot_l__p=(0, 0, 4))),
])
wave(walk, "chain_r", (22, 0, 4), rate=1)
wave(walk, "chain_l", (22, 0, 4), rate=1, phase=0.5)

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, P(turn__p=(0, -84, 0), head=(30, 0, 0))),
    (0.9, P(turn__p=(0, 0, 0), head=(30, 0, 0))),
    (1.3, P(doors=110, arms=(-30, 0, 60), fore=(-20, 0, 10), head=(-20, 0, 0), torso=(-8, 0, 0))),
    (1.75, P(doors=120, arms=(-34, 0, 70), fore=(-24, 0, 10), head=(-24, 0, 0), torso=(-10, 0, 0))),
    (1.95, P(doors=-3, arms=(0, 0, 10), torso=(6, 0, 0))),
    (2.4, P()),
])
spawn.cues.append({"at": 1.95, "name": "clang", "x": 0, "y": 2.8, "z": 1.0})

snap = R.anim("snap", 2.4)
seq(snap, [
    (0.0, P()),
    (0.6, P(doors=80, arms=(10, 0, 40), torso=(-14, 0, 0), head=(-12, 0, 0))),
    (1.1, P(doors=125, arms=(24, 0, 56), fore=(10, 0, 10), torso=(-18, 0, 0), head=(-16, 0, 0))),
    (1.35, P(doors=118, arms=(-20, 0, 66), torso=(24, 0, 0), head=(14, 0, 0), skirt=(10, 0, 0))),
    (1.5, P(doors=-4, arms=(-70, -20, 20), fore=(-30, 0, 0), torso=(30, 0, 0), head=(18, 0, 0), skirt=(12, 0, 0))),
    (1.75, P(doors=4, arms=(-60, -20, 18), fore=(-30, 0, 0), torso=(26, 0, 0), head=(10, 0, 0), skirt=(10, 0, 0))),
    (2.4, P()),
])
snap.cues.append({"at": 1.5, "name": "clang", "x": 0, "y": 2.0, "z": 3.0})

lash = R.anim("lash", 3.0)
out = dict(arms=(0, 0, 54), fore=(0, 0, 0), torso__p=(0, -6, 0), chain_r__s=(1, 3.2, 1), chain_l__s=(1, 3.2, 1))
seq(lash, [
    (0.0, P()),
    (0.5, P(arms=(0, 0, 30), turn=(0, -14, 0), torso__p=(0, -3, 0), chain_r__s=(1, 1.6, 1), chain_l__s=(1, 1.6, 1))),
    (1.0, P(turn=(0, -28, 0), **out)),
    (1.2, P(turn=(0, -20, 0), **out)),
    (2.4, P(turn=(0, 200, 0), **out)),
    (2.7, P(arms=(0, 0, 30), turn=(0, 310, 0), torso__p=(0, -2, 0), chain_r__s=(1, 1.6, 1), chain_l__s=(1, 1.6, 1))),
    (3.0, P(turn=(0, 360, 0), torso__p=(0, 0, 0), chain_r__s=1, chain_l__s=1)),
], interp="linear")

spikes = R.anim("spikes", 2.8)
up = dict(arms=(-160, 0, 24), fore=(-10, 0, 0), torso=(-12, 0, 0), head=(-18, 0, 0))
down = dict(arms=(-40, 0, 16), fore=(-20, 0, 0), torso=(26, 0, 0), head=(14, 0, 0), skirt=(8, 0, 0))
seq(spikes, [
    (0.0, P()),
    (0.8, P(doors=20, **up)),
    (1.05, P(doors=24, **up)),
    (1.2, P(doors=60, **down)),
    (1.45, P(doors=30, **down)),
    (1.85, P(doors=20, **up)),
    (2.0, P(doors=22, **up)),
    (2.15, P(doors=60, **down)),
    (2.35, P(doors=20, **down)),
    (2.8, P()),
])
spikes.cues.append({"at": 1.2, "name": "thud", "x": 0, "y": 0, "z": 2})
spikes.cues.append({"at": 2.15, "name": "thud", "x": 0, "y": 0, "z": 2})
channel = R.anim("channel", 1.6, loop="loop")
seq(channel, [
    (0.0, P(doors=115, arms=(-60, 0, 46), fore=(-30, 0, 0), torso=(-6, 0, 0), head=(-10, 0, 0))),
    (0.4, P(doors=122, arms=(-76, 0, 40), fore=(-20, 0, 0), torso=(-9, 0, 0), head=(-14, 8, 6))),
    (0.8, P(doors=115, arms=(-60, 0, 46), fore=(-30, 0, 0), torso=(-6, 0, 0), head=(-10, 0, 0))),
    (1.2, P(doors=122, arms=(-76, 0, 40), fore=(-20, 0, 0), torso=(-9, 0, 0), head=(-14, -8, -6))),
    (1.6, P(doors=115, arms=(-60, 0, 46), fore=(-30, 0, 0), torso=(-6, 0, 0), head=(-10, 0, 0))),
])
wave(channel, "heart", (0.35, 0.35, 0.35), rate=4, base=(1.25, 1.25, 1.25), channel="scale")
wave(channel, "chain_r", (30, 0, 14), rate=2)
wave(channel, "chain_l", (30, 0, 14), rate=2, phase=0.5)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, P(doors=115, arms=(-60, 0, 46))),
    (0.7, P(doors=138, arms=(-130, 0, 70), torso=(-22, 0, 0), head=(-30, 0, 0), heart__s=1.9)),
    (1.0, P(doors=-6, arms=(-40, -30, 6), fore=(-50, 0, 0), torso=(28, 0, 0), head=(20, 0, 0), heart__s=1)),
    (1.2, P(doors=6, arms=(-30, -20, 10), fore=(-40, 0, 0), torso=(22, 0, 0), head=(14, 0, 0))),
    (1.5, P()),
])
blast.cues.append({"at": 1.0, "name": "clang", "x": 0, "y": 2.8, "z": 1.0})

stunned = R.anim("stunned", 1.8, loop="loop")
slump = P(doors=52, arms=(-16, 0, 16), fore=(-8, 0, 0), torso=(20, 0, 6), head=(30, 0, 18), skirt=(6, 0, 4))
seq(stunned, [
    (0.0, slump),
    (0.45, dict(slump, torso=(22, 8, 0), head=(32, 14, 0), door_r=(0, 66, 0), door_l=(0, -40, 0))),
    (0.9, dict(slump, torso=(20, 0, -6), head=(30, 0, -18))),
    (1.35, dict(slump, torso=(22, -8, 0), head=(32, -14, 0), door_r=(0, 40, 0), door_l=(0, -66, 0))),
    (1.8, slump),
])
wave(stunned, "chain_r", (10, 0, 6), rate=1)
wave(stunned, "chain_l", (10, 0, 6), rate=1, phase=0.3)

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, P()),
    (0.4, P(doors=130, arms=(-120, 0, 60), torso=(-18, 0, 0), head=(-32, 0, 0), heart__s=1.8)),
    (0.8, P(doors=90, arms=(-20, 0, 40), torso=(8, 0, 0), head=(10, 0, 20), heart__s=0.5,
            door_r__p=(3, -4, -2), door_l__p=(-3, -2, -2))),
    (1.3, {"door_r": (60, 110, 0), "door_l": (78, -100, 0), "door_r@p": (7, -30, -8), "door_l@p": (-9, -34, -6),
           "arm_r": (-10, 0, 66), "arm_l": (-26, 0, -54), "forearm_r": (-20, 0, 0), "forearm_l": (-40, 0, 0),
           "torso": (30, 0, 10), "head": (40, 20, 30), "skirt": (8, 0, 6), "turn@p": (0, -4, 0), "heart@s": 0.2}),
    (2.2, {"door_r": (90, 118, 0), "door_l": (90, -108, 0), "door_r@p": (9, -41, -10), "door_l@p": (-11, -41, -8),
           "arm_r": (-4, 0, 80), "arm_l": (-8, 0, -74), "forearm_r": (-30, 0, 0), "forearm_l": (-20, 0, 0),
           "torso": (62, 0, 8), "torso@p": (0, -6, 0), "head": (34, 46, 62), "head@p": (0, -3, -4),
           "skirt": (10, 0, 6), "turn@p": (0, -6, 0), "heart@s": 0.1}),
])
death.cues.append({"at": 1.3, "name": "thud", "x": 0, "y": 0, "z": 0})

SHOTS = {"spawn": [0.45, 1.3, 1.95, 2.4], "idle": [0, 1.3, 2.4], "walk": [0, 0.225, 0.45, 0.675],
         "snap": [0.6, 1.1, 1.35, 1.5], "lash": [0.5, 1.2, 1.8, 2.4], "spikes": [0.8, 1.2, 2.15],
         "channel": [0, 0.4], "blast": [0.7, 1.0], "stunned": [0, 0.9], "death": [0.4, 0.8, 1.3, 2.2]}

if __name__ == "__main__":
    finish(R, (10, 7, 2.5), SHOTS, (0, 42, 0), 62, yaw=34, pitch=16)
