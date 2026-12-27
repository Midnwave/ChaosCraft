#!/usr/bin/env python3
"""The Clockwork Headsman: a wound-up executioner of brass, with a clock for a heart and a great axe
(cc_clockwork_headsman).

Front is -Z, the model's right is +X. About 5 blocks tall. Times match ClockworkHeadsman.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import (SIDES, bob, finish, hitbox_and_shadow, new_rig, octa, seq, side_box,  # noqa: E402
                         wave)

R = new_rig("cc_clockwork_headsman")

# ---------------------------------------------------------------- legs of rods and pistons
for s, side in SIDES:
    leg, shin = "leg_" + side, "shin_" + side
    R.bone(leg, (6.5 * s, 31, 1), "turn")
    side_box(R, leg, s, 3.4, 10, 17, 32, -3, 4.6, "iron_dark")
    side_box(R, leg, s, 4.6, 8.8, 15, 19, -4.2, 5.4, "brass")
    R.bone(shin, (6.7 * s, 17, 1), leg)
    side_box(R, shin, s, 5, 8.4, 4, 17, -1, 3, "copper")
    side_box(R, shin, s, 8.4, 9.8, 6, 15, 0, 2, "iron_rivet")
    side_box(R, shin, s, 2.8, 11, 0, 5, -10, 6, "iron")
    side_box(R, shin, s, 3.6, 10.2, 3.4, 7, -6, 5, "brass")

# ---------------------------------------------------------------- the clock body
R.bone("hips", (0, 31, 1), "turn")
R.box("hips", (-10, 28, -4), (10, 35, 6), "iron_dark")
R.box("hips", (-8, 22, -5.6), (8, 33, -4.2), "cloth_dark")                      # executioner's apron
R.box("hips", (-6.6, 14, -6), (6.6, 23, -4.8), "cloth_dark")
R.bone("torso", (0, 35, 1), "hips")
R.box("torso", (-11, 35, -6), (11, 58, 8), "brass")
R.box("torso", (-13, 46, -5), (13, 59, 7), "copper")
R.box("torso", (-9, 58, -4), (9, 61, 6), "iron_band")
for x in (-11.6, 10):
    R.box("torso", (x, 35, -6.6), (x + 1.6, 46, -5.4), "iron_rivet")
octa(R, "torso", (0, 47, -7.2), 9.4, 1.0, "brass", axis="z")                   # clock face
octa(R, "torso", (0, 47, -8.4), 7.8, 0.6, "mask", axis="z")
for x, y in ((0, 53.4), (0, 40.6), (6.4, 47), (-6.4, 47)):
    R.cbox("torso", (x, y, -9.2), (1.2, 1.2, 0.4), "black")
R.bone("minute", (0, 47, -9.3), "torso")
R.box("minute", (-0.5, 46, -9.6), (0.5, 54, -9.1), "black")
R.bone("hour", (0, 47, -9.7), "torso")
R.box("hour", (-0.7, 46.3, -10), (0.7, 51.4, -9.5), "iron_dark")
R.cbox("torso", (0, 47, -10), (1.8, 1.8, 0.8), "blood")


def gear(bone, parent, centre, radius, mat):
    R.bone(bone, centre, parent)
    x, y, z = centre
    octa(R, bone, centre, radius, 1.0, mat, axis="z")
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        R.cbox(bone, (x + dx * (radius + 0.9), y + dy * (radius + 0.9), z), (2.2, 2.2, 1.8), mat)
        R.cbox(bone, (x + dx * radius * 0.72 + (dy and radius * 0.72 * dy), y + dy * radius * 0.72 - (dx and radius * 0.72 * dx), z),
               (2.4, 2.4, 1.6), mat, rot=("z", 45))
    R.cbox(bone, (x, y, z - 1.4), (2.4, 2.4, 1.0), "iron_dark")


gear("gear_a", "torso", (8.6, 36, -8.6), 4.2, "iron_band")
gear("gear_b", "torso", (-6, 52, 10), 5.4, "brass")
gear("gear_c", "torso", (4.6, 42, 9.6), 4.0, "copper")

R.bone("key", (0, 46, 10), "torso")
R.box("key", (-1.2, 44.8, 9), (1.2, 47.2, 20), "iron")
for s, _ in SIDES:
    side_box(R, "key", s, 1, 8, 41, 51, 19, 21.4, "brass")
    side_box(R, "key", s, 3, 6, 44, 48, 18.8, 21.6, "black")

# ---------------------------------------------------------------- hooded head
R.bone("head", (0, 61, 1), "torso")
R.box("head", (-6.4, 61, -6), (6.4, 74, 6), "brass")
R.box("head", (-7.6, 63, -4), (7.6, 77, 8), "cloth_dark")                        # hood
R.box("head", (-6, 76, -6.8), (6, 79, 5), "cloth_dark")
R.box("head", (-3.6, 77, 0), (3.6, 82, 9), "cloth_dark", rot=("x", -22.5))
for s, side in SIDES:
    side_box(R, "head", s, 5.6, 7.8, 61, 77, -7, -3, "cloth_dark")
    side_box(R, "head", s, 1.4, 4.4, 68.4, 71, -6.8, -5.6, "black")
    side_box(R, "head", s, 2.2, 3.6, 68.9, 70.6, -7.2, -6.4, "amber")
for x in (-3.6, -1.2, 1.2):
    R.box("head", (x, 63, -6.8), (x + 1.4, 66.6, -5.8), "iron_dark")             # jaw grille

# ---------------------------------------------------------------- arms and the axe
for s, side in SIDES:
    arm, fore = "arm_" + side, "forearm_" + side
    R.bone(arm, (15 * s, 55, 1), "torso")
    side_box(R, arm, s, 11.6, 20.4, 52, 61, -5, 7, "iron_band")
    side_box(R, arm, s, 14, 18.4, 40, 53, -1.4, 3.4, "iron_dark")
    R.bone(fore, (16.2 * s, 41, 1), arm)
    side_box(R, fore, s, 13.4, 19, 27, 42, -2, 4, "brass")
    side_box(R, fore, s, 12.8, 19.6, 27, 31, -2.8, 4.8, "iron_rivet")
    side_box(R, fore, s, 13.6, 18.8, 21, 27.4, -3, 4.4, "leather_dark")          # fist
R.bone("axe", (16.2, 24, 0.7), "forearm_r")
R.box("axe", (15.2, 6, -0.3), (17.2, 68, 1.7), "wood_dark")
for y in (10, 30, 48):
    R.box("axe", (14.8, y, -0.7), (17.6, y + 2, 2.1), "iron_band")
R.box("axe", (14.6, 66, -1), (17.8, 71, 2.4), "iron_dark")
R.box("axe", (15.4, 56, -10), (17, 66, -0.3), "iron")
R.box("axe", (15.5, 51, -17), (16.9, 70, -10), "iron")
R.box("axe", (15.7, 48, -20), (16.7, 73, -17), "iron_rivet")
R.box("axe", (15.6, 58, 1.7), (16.8, 64, 7), "iron_dark")

hitbox_and_shadow(R, 30, 80, 66, 44)


# ---------------------------------------------------------------- posing
def P(**extra):
    pose = {}
    for k, v in extra.items():
        pose[k.replace("__", "@")] = v
    return pose


def spin(a, rate=1.0, dt=0.1):
    """Gears turn a quarter turn (they are alike every quarter) rate times over the animation."""
    for bone, way in (("gear_a", 1), ("gear_b", -1), ("gear_c", 1)):
        def fn(t, way=way):
            return (0, 0, way * 90 * rate * t / a.length)
        a.bake(bone, "rotation", fn, dt=dt, interp="linear")


def turn_key(a, turns, dt=0.1):
    def fn(t):
        return (0, 0, 180 * turns * t / a.length)
    a.bake("key", "rotation", fn, dt=dt, interp="linear")


idle = R.anim("idle", 3.0, loop="loop", override=False)
seq(idle, [
    (0.0, P(head=(0, 0, 0), arm_l=(0, 0, -4))),
    (0.7, P(head=(0, 0, 0), arm_l=(0, 0, -4))),
    (0.75, P(head=(0, 24, 0), arm_l=(-6, 0, -6))),
    (1.8, P(head=(0, 24, 0), arm_l=(-6, 0, -6))),
    (1.85, P(head=(0, -24, 0), arm_l=(0, 0, -4))),
    (2.7, P(head=(0, -24, 0))),
    (3.0, P(head=(0, 0, 0), arm_l=(0, 0, -4))),
], interp="linear")
spin(idle)
turn_key(idle, 2)


def tick_minute(a):
    a.bake("minute", "rotation", lambda t: (0, 0, -30 * int(t / 0.25 + 0.001)), dt=0.05, interp="linear")


def race_hands(a, turns):
    a.bake("minute", "rotation", lambda t: (0, 0, -360 * turns * t / a.length), dt=0.05, interp="linear")
    a.bake("hour", "rotation", lambda t: (0, 0, -360 * t / a.length), dt=0.05, interp="linear")


tick_minute(idle)
walk = R.anim("walk", 1.0, loop="loop", override=False)
seq(walk, [
    (0.0, P(leg_r=(-30, 0, 0), shin_r=(0, 0, 0), leg_l=(22, 0, 0), shin_l=(0, 0, 0), arm_l=(20, 0, -4),
            arm_r=(-10, 0, 0), torso=(4, 6, 0), axe=(10, 0, 0))),
    (0.25, P(leg_r=(0, 0, 0), shin_r=(0, 0, 0), leg_l=(-12, 0, 0), shin_l=(36, 0, 0), turn__p=(0, 2.4, 0),
             torso=(4, 0, 0))),
    (0.5, P(leg_r=(22, 0, 0), shin_r=(0, 0, 0), leg_l=(-30, 0, 0), shin_l=(0, 0, 0), arm_l=(-20, 0, -4),
            arm_r=(6, 0, 0), torso=(4, -6, 0), axe=(-6, 0, 0))),
    (0.75, P(leg_r=(-12, 0, 0), shin_r=(36, 0, 0), leg_l=(0, 0, 0), shin_l=(0, 0, 0), turn__p=(0, 2.4, 0),
             torso=(4, 0, 0))),
    (1.0, P(leg_r=(-30, 0, 0), shin_r=(0, 0, 0), leg_l=(22, 0, 0), shin_l=(0, 0, 0), arm_l=(20, 0, -4),
            arm_r=(-10, 0, 0), torso=(4, 6, 0), axe=(10, 0, 0))),
], interp="linear")
spin(walk)
turn_key(walk, 1)

spawn = R.anim("spawn", 2.4)
wound = P(torso=(52, 0, 0), head=(36, 0, 0), arm_r=(-20, 0, 8), arm_l=(-20, 0, -8), axe=(60, 0, 0),
          hips__p=(0, -8, 0), leg_r=(-40, 0, 0), shin_r=(70, 0, 0), leg_l=(-40, 0, 0), shin_l=(70, 0, 0),
          turn__p=(0, -4, 0))
seq(spawn, [
    (0.0, wound),
    (0.8, wound),
    (1.0, dict(wound, torso=(38, 0, 0), head=(20, 20, 0))),
    (1.2, dict(wound, torso=(30, 0, 0), head=(10, -20, 0))),
    (1.6, P(torso=(-10, 0, 0), head=(-20, 0, 0), arm_r=(-150, 0, 10), forearm_r=(-20, 0, 0), axe=(150, 0, 0),
            arm_l=(-30, 0, -30))),
    (2.0, P(torso=(-12, 0, 0), head=(-20, 0, 0), arm_r=(-150, 0, 10), forearm_r=(-20, 0, 0), axe=(150, 0, 0),
            arm_l=(-30, 0, -30))),
    (2.4, P()),
])
turn_key(spawn, 6)
spin(spawn, 3)
spawn.cues.append({"at": 0.8, "name": "wind", "x": 0, "y": 3.0, "z": -1.0})

chop = R.anim("chop", 2.6)
high = P(torso=(-14, 0, 0), head=(-6, 0, 0), arm_r=(-160, 0, -6), forearm_r=(-24, 0, 0), axe=(148, 0, 0),
         arm_l=(-130, 0, 24), forearm_l=(-30, 0, 0))
down = P(torso=(36, 0, 0), head=(-10, 0, 0), arm_r=(-52, 0, -8), forearm_r=(-12, 0, 0), axe=(138, 0, 0),
         arm_l=(-60, 0, 26), forearm_l=(-20, 0, 0), leg_r=(-26, 0, 0), shin_r=(26, 0, 0))
seq(chop, [
    (0.0, P()),
    (0.9, high),
    (1.15, dict(high, torso=(-18, 0, 0))),
    (1.35, down),
    (1.9, down),
    (2.6, P()),
])
spin(chop, 2)
turn_key(chop, 2)
chop.cues.append({"at": 1.35, "name": "chop", "x": 0, "y": 0, "z": 3})

reap = R.anim("reap", 3.0)


def sweep(yaw, arm, fore, axe, bow, **extra):
    return P(torso=(bow, yaw, 0), head=(-bow * 0.5, -yaw * 0.4, 0), arm_r=(arm, 0, 6), forearm_r=(fore, 0, 0),
             axe=(axe, 0, 0), arm_l=(-30, 0, -24), **extra)


crouch = dict(hips__p=(0, -9, 0), leg_r=(-36, 0, 8), shin_r=(60, 0, 0), leg_l=(-36, 0, -8), shin_l=(60, 0, 0))
seq(reap, [
    (0.0, P()),
    (0.8, sweep(90, -28, -20, 112, 30, **crouch)),
    (1.05, sweep(96, -28, -20, 112, 32, **crouch)),
    (1.35, sweep(-100, -50, -10, 118, 34, **crouch)),
    (1.75, sweep(-108, -74, -10, 160, 4)),
    (2.1, sweep(-20, -78, -8, 170, 2)),
    (2.35, sweep(90, -74, -10, 160, 2)),
    (3.0, P()),
])
spin(reap, 2)
turn_key(reap, 2)
reap.cues.append({"at": 1.2, "name": "reap", "x": 0, "y": 0.4, "z": 2.0})
reap.cues.append({"at": 2.1, "name": "reap", "x": 0, "y": 2.2, "z": 2.0})

throw = R.anim("throw", 3.4)
seq(throw, [
    (0.0, P()),
    (0.8, P(torso=(-8, 62, 0), head=(0, -36, 0), arm_r=(60, 0, 18), forearm_r=(-30, 0, 0), axe=(40, 0, 0),
            arm_l=(-70, 0, -10))),
    (1.05, P(torso=(-10, 68, 0), head=(0, -40, 0), arm_r=(72, 0, 18), forearm_r=(-30, 0, 0), axe=(40, 0, 0),
             arm_l=(-74, 0, -10))),
    (1.2, P(torso=(22, -30, 0), head=(0, 16, 0), arm_r=(-100, 0, -10), forearm_r=(0, 0, 0), axe=(90, 0, 0),
            arm_l=(20, 0, -20), axe__s=1)),
    (1.25, P(torso=(24, -34, 0), arm_r=(-96, 0, -12), axe=(90, 0, 0), arm_l=(22, 0, -20), axe__s=0.0)),
    (2.7, P(torso=(6, -6, 0), arm_r=(-96, 0, 10), forearm_r=(-20, 0, 0), axe=(60, 0, 0), axe__s=0.0)),
    (2.8, P(torso=(-6, 10, 0), arm_r=(-70, 0, 14), forearm_r=(-40, 0, 0), axe=(40, 0, 0), axe__s=1)),
    (3.4, P(axe__s=1)),
], interp="linear")
spin(throw, 2)
turn_key(throw, 2)
throw.cues.append({"at": 1.2, "name": "throw", "x": 0, "y": 2.0, "z": 2.0})

channel = R.anim("channel", 1.2, loop="loop")
both = P(torso=(-8, 0, 0), head=(-22, 0, 0), arm_r=(-56, -30, 4), forearm_r=(-30, 0, 0), axe=(86, 0, 14),
         arm_l=(-60, 34, -4), forearm_l=(-34, 0, 0))
seq(channel, [
    (0.0, both),
    (0.3, dict(both, head=(-22, 14, 6), torso=(-10, 0, 2))),
    (0.6, both),
    (0.9, dict(both, head=(-22, -14, -6), torso=(-10, 0, -2))),
    (1.2, both),
])
spin(channel, 8, dt=0.05)
turn_key(channel, 8, dt=0.05)
race_hands(channel, 4)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, both),
    (0.7, P(torso=(-18, 0, 0), head=(-30, 0, 0), arm_r=(-170, 0, -4), forearm_r=(-20, 0, 0), axe=(140, 0, 0),
            arm_l=(-150, 0, 20))),
    (1.0, P(torso=(44, 0, 0), head=(-14, 0, 0), arm_r=(-44, 0, -8), forearm_r=(-10, 0, 0), axe=(128, 0, 0),
            arm_l=(-50, 0, 24), hips__p=(0, -6, 0), leg_r=(-34, 0, 0), shin_r=(46, 0, 0), leg_l=(-24, 0, 0),
            shin_l=(36, 0, 0))),
    (1.5, P()),
])
spin(blast, 4, dt=0.05)
blast.cues.append({"at": 1.0, "name": "blast", "x": 0, "y": 0.5, "z": 2})

stunned = R.anim("stunned", 2.0, loop="loop")
sprung = P(torso=(20, 0, 14), head=(30, 20, 26), arm_r=(-10, 0, 10), forearm_r=(-4, 0, 0), axe=(70, 0, 30),
           arm_l=(-4, 0, -14), hips__p=(0, -4, 0), leg_r=(-20, 0, 6), shin_r=(30, 0, 0), leg_l=(10, 0, -4),
           shin_l=(16, 0, 0), minute=(0, 0, 140), hour=(0, 0, -70))
seq(stunned, [
    (0.0, sprung),
    (0.5, dict(sprung, head=(34, 24, 30), torso=(22, 0, 16))),
    (0.6, dict(sprung, **P(head=(26, 16, 22), torso=(19, 0, 12), gear_a__p=(1.4, -1, -2), gear_b__p=(-1.6, 1.4, 2)))),
    (0.7, sprung),
    (1.5, dict(sprung, head=(28, 18, 24))),
    (1.6, dict(sprung, **P(head=(34, 26, 30), gear_c__p=(1.4, 1, 2), key=(0, 0, 40)))),
    (2.0, sprung),
])

death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, P()),
    (0.4, P(torso=(-22, 0, 0), head=(-34, 0, 0), arm_r=(-150, 0, 30), axe=(150, 0, 0), arm_l=(-120, 0, -40),
            head__p=(0, 4, 0))),
    (0.9, P(torso=(14, 0, 8), head=(0, 40, 30), head__p=(8, 18, -4), arm_r=(-30, 0, 30), axe=(60, 0, 30),
            arm_l=(-10, 0, -30), gear_a__p=(10, 2, -8), gear_b__p=(-10, 8, 6), gear_c__p=(8, 6, 8),
            key__p=(0, 4, 8), key=(30, 0, 90))),
    (1.6, P(torso=(62, 0, 16), head=(60, 90, 90), head__p=(22, -10, -18), arm_r=(-60, 0, 74), axe=(100, 0, 40),
            arm_l=(-40, 0, -70), forearm_l=(-30, 0, 0), hips__p=(0, -18, 0), leg_r=(-74, 0, 24),
            shin_r=(78, 0, 0), leg_l=(-20, 0, -40), shin_l=(40, 0, 0), gear_a__p=(16, -30, -10),
            gear_b__p=(-18, -40, 8), gear_c__p=(14, -34, 10), key__p=(0, -30, 14), key=(70, 0, 120))),
    (2.4, P(torso=(76, 0, 20), head=(60, 110, 100), head__p=(30, -14, -26), arm_r=(-70, 0, 82), axe=(100, 0, 60),
            arm_l=(-50, 0, -80), forearm_l=(-30, 0, 0), hips__p=(0, -22, 0), leg_r=(-84, 0, 30),
            shin_r=(82, 0, 0), leg_l=(-24, 0, -54), shin_l=(46, 0, 0), gear_a__p=(18, -30, -10),
            gear_b__p=(-20, -42, 8), gear_c__p=(16, -36, 10), key__p=(0, -40, 4), key=(80, 0, 130),
            minute=(0, 0, 180))),
])
death.cues.append({"at": 1.6, "name": "thud", "x": 0, "y": 0, "z": 0})

SHOTS = {"spawn": [0, 1.0, 1.6, 2.4], "idle": [0, 1.0, 2.2], "walk": [0, 0.25, 0.5, 0.75],
         "chop": [0.9, 1.35, 1.9], "reap": [1.05, 1.2, 1.35, 2.1], "throw": [1.05, 1.2, 2.8],
         "channel": [0, 0.3], "blast": [0.7, 1.0], "stunned": [0, 0.6], "death": [0.4, 0.9, 1.6, 2.4]}

if __name__ == "__main__":
    finish(R, (10, 7, 2.5), SHOTS, (0, 42, 0), 60, yaw=34, pitch=16)
