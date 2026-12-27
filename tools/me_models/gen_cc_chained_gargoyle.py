#!/usr/bin/env python3
"""The Chained Gargoyle: a horned stone beast that broke its chains off the prison wall
(cc_chained_gargoyle).

Front is -Z, the model's right is +X. About 4 blocks tall, 7 across the wings. Times match ChainedGargoyle.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import (SIDES, bob, chain_link, finish, hitbox_and_shadow, new_rig,  # noqa: E402
                         seq, side_box, wave)

R = new_rig("cc_chained_gargoyle")

# ---------------------------------------------------------------- body and tail
R.bone("body", (0, 26, 8), "turn")
R.box("body", (-10, 23, -2), (10, 39, 15), "carved_dark")                       # haunches and belly
R.box("body", (-14, 27, -15), (14, 46, 0), "carved")                            # chest
R.box("body", (-11, 24, -13), (11, 28, -1), "carved_dark")
R.box("body", (-12, 45, -12), (12, 48, -2), "carved_dark")
for z, h in ((-9, 7), (-3, 6), (3, 5), (9, 4)):                                  # spine ridge
    y = 47 if z < 0 else 38
    R.box("body", (-1.4, y, z), (1.4, y + h, z + 3.4), "stone_dark", rot=("x", 22.5))
for x in (-9, 2):                                                                # cracked breast plates
    R.box("body", (x, 31, -16.6), (x + 7, 42, -15), "carved_dark")
R.box("body", (-1, 30, -16), (1, 44, -15), "ember")                             # a fire in the crack
R.bone("tail", (0, 30, 14), "body")
R.box("tail", (-4, 26, 13), (4, 34, 26), "carved_dark")
R.bone("tail_tip", (0, 29, 26), "tail")
R.box("tail_tip", (-2.6, 26.4, 25), (2.6, 31.6, 39), "carved_dark")
R.box("tail_tip", (-7, 28, 38), (7, 30, 44), "stone_dark")
R.box("tail_tip", (-3.4, 28.1, 43), (3.4, 29.9, 49), "stone_dark")

# ---------------------------------------------------------------- head
R.bone("head", (0, 42, -13), "body")
R.box("head", (-6, 36, -18), (6, 46, -9), "carved_dark")                        # neck
R.box("head", (-8.5, 40, -29), (8.5, 54, -15), "carved")
R.box("head", (-9.4, 49, -30.4), (9.4, 52.4, -26), "stone_dark")                 # brow
R.box("head", (-4, 42, -33), (4, 47, -29), "carved_dark")                        # snout
for s, side in SIDES:
    side_box(R, "head", s, 2.4, 6.4, 46.4, 49.4, -29.8, -28.6, "amber")
    side_box(R, "head", s, 1.2, 2.6, 45, 46.4, -33.6, -32.6, "black")
    side_box(R, "head", s, 7, 11.4, 50, 55, -24, -19, "stone_dark")              # horns, in three lengths
    side_box(R, "head", s, 9.4, 13, 53, 62, -23, -19.6, "stone_dark")
    side_box(R, "head", s, 8.8, 11.4, 60, 68, -26, -23.4, "bone")
    side_box(R, "head", s, 8.4, 15, 43, 46, -20, -17, "carved_dark")             # ears
    side_box(R, "head", s, 4.4, 6, 37.6, 41.6, -29.4, -27.8, "bone")             # upper fangs
R.bone("jaw", (0, 41, -17), "head")
R.box("jaw", (-7, 34.4, -29), (7, 38.6, -16), "carved_dark")
R.box("jaw", (-6, 38.4, -28), (6, 39.4, -19), "blood")
for x in (-5.6, -2.4, 1, 4.2):
    R.box("jaw", (x, 38.6, -29), (x + 1.4, 42, -27.6), "bone")

# ---------------------------------------------------------------- wings, built spread, rest half raised
WING = (0, -48, 40)
TIP = (0, -24, -76)
for s, side in SIDES:
    wing, tip = "wing_" + side, "tip_" + side
    R.bone(wing, (10 * s, 45, -3), "body", rotation=(WING[0], WING[1] * s, WING[2] * s))
    side_box(R, wing, s, 9, 32, 43.4, 47, -5, -1.6, "stone_dark")
    for i, (x, drop) in enumerate(((11, 15), (16, 19), (21, 21), (26, 17))):
        side_box(R, wing, s, x, x + 5.2, 44.6 - drop, 44.6, -3.6 + i * 0.1, -2.4 + i * 0.1, "carved_dark")
        side_box(R, wing, s, x + 2.1, x + 3.1, 44 - drop, 44, -4.2, -2, "stone_dark")
    R.bone(tip, (31 * s, 45, -3), wing, rotation=(TIP[0], TIP[1] * s, TIP[2] * s))
    side_box(R, tip, s, 30, 50, 44, 46.6, -4.6, -2, "stone_dark")
    for i, (x, drop) in enumerate(((31, 17), (36, 14), (41, 11), (46, 7))):
        side_box(R, tip, s, x, x + 5.2, 44.6 - drop, 44.6, -3.4 + i * 0.1, -2.6 + i * 0.1, "carved_dark")
    side_box(R, tip, s, 49, 54, 44.4, 45.8, -4.2, -2.6, "bone")

# ---------------------------------------------------------------- forelegs like arms, with broken chains
for s, side in SIDES:
    arm, fore, hand, chain = "arm_" + side, "forearm_" + side, "hand_" + side, "chain_" + side
    R.bone(arm, (15 * s, 41, -8), "body")
    side_box(R, arm, s, 12.6, 22, 34, 46, -13, -2, "carved")
    side_box(R, arm, s, 14, 21, 24, 35, -11, -3.6, "carved_dark")
    R.bone(fore, (17.5 * s, 25, -8), arm)
    side_box(R, fore, s, 13.4, 22, 6, 26, -12.4, -3.4, "carved")
    side_box(R, fore, s, 12.8, 22.6, 9, 14, -13.2, -2.6, "iron_band")            # shackle
    R.bone(hand, (17.5 * s, 6, -8), fore)
    side_box(R, hand, s, 12.6, 23, 0, 6.4, -15, -3, "carved_dark")
    for x in (12.8, 16.4, 20):
        side_box(R, hand, s, x, x + 2.6, 0, 3, -21, -15, "stone_dark")
        side_box(R, hand, s, x + 0.6, x + 2, 0, 2, -24, -21, "bone")
    R.bone(chain, (23 * s, 11.5, -8), fore)
    for i, plane in enumerate(("z", "x")):
        chain_link(R, chain, (23.4 * s, 8.6 - i * 4.4, -8), 5.8, 3.8, 1.2, "rust", plane=plane)

# ---------------------------------------------------------------- hind legs
for s, side in SIDES:
    leg, shin = "leg_" + side, "shin_" + side
    R.bone(leg, (9 * s, 27, 9), "turn")
    side_box(R, leg, s, 7, 16, 14, 30, 2, 16, "carved")
    R.bone(shin, (11.5 * s, 15, 13), leg)
    side_box(R, shin, s, 8.4, 14.6, 3, 17, 9, 16, "carved_dark")
    side_box(R, shin, s, 7.6, 15.4, 0, 4, 0, 17, "stone_dark")
    for x in (8, 11, 14):
        side_box(R, shin, s, x - 0.2, x + 1.8, 0, 2.4, -4, 0, "bone")

hitbox_and_shadow(R, 32, 58, 46, 46)


# ---------------------------------------------------------------- posing
def wings(pose, ry, rz, tip_ry=None, tip_rz=None):
    """Absolute angles of the right wing: ry negative sweeps it back, rz positive raises it."""
    tip_ry = TIP[1] if tip_ry is None else tip_ry
    tip_rz = TIP[2] if tip_rz is None else tip_rz
    for s, side in SIDES:
        total, rest = (0, ry * s, rz * s), (0, WING[1] * s, WING[2] * s)
        pose["wing_" + side] = (rest[0] - total[0], rest[1] - total[1], total[2] - rest[2])
        total, rest = (0, tip_ry * s, tip_rz * s), (0, TIP[1] * s, TIP[2] * s)
        pose["tip_" + side] = (rest[0] - total[0], rest[1] - total[1], total[2] - rest[2])
    return pose


FOLDED = (WING[1], WING[2], TIP[1], TIP[2])
WIDE = (-8, 22, -8, 6)
HIGH = (-20, 62, -10, 14)
DOWN = (14, -26, 6, -30)


def P(w=FOLDED, **extra):
    pose = wings({}, *w)
    for k, v in extra.items():
        pose[k.replace("__", "@")] = v
    return pose


def both(name, x, y=0, z=0):
    """A pair of limbs doing the same: y and z mirrored."""
    return {name + "_r": (x, y, z), name + "_l": (x, -y, -z)}


idle = R.anim("idle", 3.2, loop="loop", override=False)
seq(idle, [
    (0.0, P(head=(0, 0, 0), tail=(0, 12, 0), tail_tip=(0, 18, 0))),
    (0.8, P(w=(-44, 46, -22, -72), head=(4, 18, 6), tail=(0, 0, 0), tail_tip=(0, 0, 0), jaw=(8, 0, 0))),
    (1.6, P(head=(0, 0, 0), tail=(0, -12, 0), tail_tip=(0, -18, 0))),
    (2.4, P(w=(-52, 36, -26, -80), head=(2, -20, -6), tail=(0, 0, 0), tail_tip=(0, 0, 0), jaw=(14, 0, 0))),
    (3.2, P(head=(0, 0, 0), tail=(0, 12, 0), tail_tip=(0, 18, 0))),
])
bob(idle, "body", 0.8, rate=2)
wave(idle, "chain_r", (10, 0, 6), rate=1)
wave(idle, "chain_l", (10, 0, 6), rate=1, phase=0.4)

walk = R.anim("walk", 0.9, loop="loop", override=False)
seq(walk, [
    (0.0, P(arm_r=(-28, 0, 0), forearm_r=(8, 0, 0), arm_l=(22, 0, 0), forearm_l=(0, 0, 0), leg_r=(20, 0, 0),
            leg_l=(-20, 0, 0), body=(0, 0, 4), head=(0, 0, -3), tail=(0, 12, 0))),
    (0.225, P(arm_r=(0, 0, 0), arm_l=(0, 0, 0), forearm_l=(-30, 0, 0), leg_r=(0, 0, 0), leg_l=(0, 0, 0),
              body__p=(0, 3, 0), arm_l__p=(0, 3, 0), tail=(0, 0, 0))),
    (0.45, P(arm_r=(22, 0, 0), forearm_r=(0, 0, 0), arm_l=(-28, 0, 0), forearm_l=(8, 0, 0), leg_r=(-20, 0, 0),
             leg_l=(20, 0, 0), body=(0, 0, -4), head=(0, 0, 3), tail=(0, -12, 0))),
    (0.675, P(arm_r=(0, 0, 0), arm_l=(0, 0, 0), forearm_r=(-30, 0, 0), leg_r=(0, 0, 0), leg_l=(0, 0, 0),
              body__p=(0, 3, 0), arm_r__p=(0, 3, 0), tail=(0, 0, 0))),
    (0.9, P(arm_r=(-28, 0, 0), forearm_r=(8, 0, 0), arm_l=(22, 0, 0), forearm_l=(0, 0, 0), leg_r=(20, 0, 0),
            leg_l=(-20, 0, 0), body=(0, 0, 4), head=(0, 0, -3), tail=(0, 12, 0))),
])
wave(walk, "chain_r", (30, 0, 6), rate=1)
wave(walk, "chain_l", (30, 0, 6), rate=1, phase=0.5)

statue = P(w=(-70, 20, -40, -90), head=(34, 0, 0), body=(10, 0, 0), body__p=(0, -5, 0))
spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, statue),
    (0.5, dict(statue, **{"head": (34, 6, 6)})),
    (0.65, dict(statue, **{"head": (34, -6, -6), "body": (10, 0, 3)})),
    (0.8, dict(statue, **{"head": (30, 8, 4), "body": (10, 0, -3)})),
    (1.3, P(w=HIGH, head=(-30, 0, 0), jaw=(40, 0, 0), body=(-16, 0, 0), body__p=(0, 4, 0), **both("arm", -24, 0, 34))),
    (1.8, P(w=WIDE, head=(-34, 0, 0), jaw=(48, 0, 0), body=(-18, 0, 0), body__p=(0, 4, 0), **both("arm", -30, 0, 40))),
    (2.4, P()),
])
spawn.cues.append({"at": 1.3, "name": "roar", "x": 0, "y": 3.0, "z": 1.0})

swipe = R.anim("swipe", 2.6)
seq(swipe, [
    (0.0, P()),
    (0.7, P(w=(-30, 52, -18, -50), arm_r=(-40, 50, 70), forearm_r=(-30, 0, 0), body=(-10, 26, 0), head=(0, -14, 0),
            jaw=(16, 0, 0))),
    (1.1, P(w=(-44, 36, -26, -70), arm_r=(-70, -46, 16), forearm_r=(-6, 0, 0), body=(16, -30, 0), head=(0, 10, 0),
            jaw=(30, 0, 0))),
    (1.3, P(arm_r=(-20, -40, -6), arm_l=(-40, -50, -70), forearm_l=(-30, 0, 0), body=(-6, -26, 0), head=(0, 14, 0))),
    (1.6, P(w=(-44, 36, -26, -70), arm_l=(-70, 46, -16), forearm_l=(-6, 0, 0), body=(16, 30, 0), head=(0, -10, 0),
            jaw=(30, 0, 0))),
    (1.85, P(arm_l=(-20, 40, 6), body=(6, 22, 0))),
    (2.6, P()),
])
swipe.cues.append({"at": 1.1, "name": "swipe", "x": 2, "y": 1.0, "z": 2.0})
swipe.cues.append({"at": 1.6, "name": "swipe", "x": -2, "y": 1.0, "z": 2.0})

dive = R.anim("dive", 3.0)
seq(dive, [
    (0.0, P()),
    (0.55, P(w=(-30, 66, -14, -30), body=(14, 0, 0), body__p=(0, -7, 0), head=(-18, 0, 0),
             **dict(both("leg", -34), **both("shin", 30)))),
    (0.85, P(w=DOWN, body=(-30, 0, 0), head=(14, 0, 0), **dict(both("arm", -90, 0, 30), **both("leg", 30)))),
    (1.15, P(w=HIGH, body=(-18, 0, 0), head=(10, 0, 0), jaw=(30, 0, 0), **dict(both("arm", -140, 0, 24),
                                                                              **both("leg", -20)))),
    (1.4, P(w=WIDE, body=(18, 0, 0), head=(-10, 0, 0), jaw=(40, 0, 0), **both("arm", -120, 0, 16))),
    (1.6, P(w=DOWN, body=(30, 0, 0), body__p=(0, -8, 0), head=(-28, 0, 0), jaw=(44, 0, 0),
            **dict(both("arm", -34, 0, 22), **both("leg", -26)))),
    (2.1, P(w=(14, -10, 0, -30), body=(22, 0, 0), body__p=(0, -5, 0), head=(-12, 0, 0),
            **both("arm", -24, 0, 18))),
    (3.0, P()),
])
dive.cues.append({"at": 1.6, "name": "slam", "x": 0, "y": 0, "z": 1.0})

screech = R.anim("screech", 4.0)
rear = dict(body=(-24, 0, 0), body__p=(0, 3, 0), **both("arm", -34, 0, 24))
loud = dict(head=(-18, 0, 0), jaw=(56, 0, 0), **rear)
soft = dict(head=(16, 0, 0), jaw=(10, 0, 0), **rear)
seq(screech, [
    (0.0, P()),
    (0.8, P(w=HIGH, **soft)),
    (1.2, P(w=WIDE, **loud)),
    (1.65, P(w=HIGH, **soft)),
    (2.15, P(w=WIDE, **loud)),
    (2.6, P(w=HIGH, **soft)),
    (3.1, P(w=WIDE, **loud)),
    (4.0, P()),
])
for at in (1.2, 2.15, 3.1):
    screech.cues.append({"at": at, "name": "screech", "x": 0, "y": 2.8, "z": 1.8})
channel = R.anim("channel", 1.2, loop="loop")
rage = dict(body=(-18, 0, 0), head=(-26, 0, 0), jaw=(46, 0, 0), **both("arm", -20, 0, 36))
seq(channel, [
    (0.0, P(w=HIGH, **rage)),
    (0.3, P(w=WIDE, **dict(rage, head=(-20, 10, 8)))),
    (0.6, P(w=HIGH, **rage)),
    (0.9, P(w=WIDE, **dict(rage, head=(-20, -10, -8)))),
    (1.2, P(w=HIGH, **rage)),
])
wave(channel, "chain_r", (40, 0, 24), rate=2)
wave(channel, "chain_l", (40, 0, 24), rate=2, phase=0.5)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, P(w=HIGH, body=(-18, 0, 0))),
    (0.7, P(w=(-34, 80, -20, 20), body=(-34, 0, 0), head=(-36, 0, 0), jaw=(56, 0, 0), body__p=(0, 5, 0),
            **both("arm", -130, 0, 34))),
    (1.0, P(w=(30, -34, 14, -10), body=(28, 0, 0), head=(-20, 0, 0), jaw=(56, 0, 0), body__p=(0, -7, 0),
            **both("arm", -30, 0, 30))),
    (1.5, P()),
])
blast.cues.append({"at": 1.0, "name": "slam", "x": 0, "y": 1.0, "z": 0})

stunned = R.anim("stunned", 2.0, loop="loop")
stone = P(w=(-30, 8, -14, -100), head=(40, 0, 14), jaw=(30, 0, 0), body=(16, 0, 7), body__p=(0, -6, 0),
          **both("arm", -10, 0, 18))
seq(stunned, [
    (0.0, stone),
    (0.9, stone),
    (1.0, dict(stone, **{"head": (40, 7, 16), "body": (16, 0, 10)})),
    (1.1, dict(stone, **{"head": (40, -5, 12), "body": (16, 0, 4)})),
    (1.25, stone),
    (2.0, stone),
])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, P()),
    (0.4, P(w=HIGH, head=(-34, 0, 0), jaw=(56, 0, 0), body=(-26, 0, 0), body__p=(0, 4, 0), **both("arm", -90, 0, 40))),
    (0.9, P(w=(-30, -10, -20, -70), head=(10, 0, 10), body=(4, 0, 0), body__p=(0, -4, 0), **both("arm", -30, 0, 30))),
    (1.3, {"body@p": (0, -16, 0), "body": (14, 0, 16), "head": (30, 20, 30), "head@p": (4, -6, -6),
           "wing_r@p": (8, -8, 0), "wing_r": (20, -20, -40), "wing_l@p": (-6, -10, 2), "wing_l": (10, 30, 50),
           "arm_r": (-20, 0, 60), "arm_l": (-40, 0, -50), "arm_r@p": (4, -6, 0), "arm_l@p": (-4, -6, 0),
           "leg_r": (-60, 0, 30), "leg_l": (40, 0, -30), "leg_r@p": (3, -7, 0), "leg_l@p": (-3, -7, 0),
           "jaw": (60, 0, 0), "tail@p": (0, -4, 0)}),
    (2.2, {"body@p": (0, -21, 0), "body": (6, 0, 20), "head": (26, 40, 50), "head@p": (10, -8, -14),
           "wing_r@p": (12, -10, 4), "wing_r": (50, -30, -30), "wing_l@p": (-10, -14, 6), "wing_l": (40, 40, 40),
           "arm_r": (-16, 0, 84), "arm_l": (-64, 0, -80), "arm_r@p": (8, -8, -4), "arm_l@p": (-8, -9, 0),
           "forearm_r": (-30, 0, 0), "forearm_l": (-40, 0, 0), "leg_r": (-86, 0, 50), "leg_l": (70, 0, -40),
           "leg_r@p": (5, -11, 0), "leg_l@p": (-5, -11, 0), "jaw": (70, 0, 0), "jaw@p": (0, -2, -4),
           "tail": (-4, 30, 0), "tail@p": (0, -7, 0), "tail_tip": (-2, 30, 0)}),
])
death.cues.append({"at": 1.3, "name": "crumble", "x": 0, "y": 0.5, "z": 0})

SHOTS = {"spawn": [0, 0.65, 1.3, 1.8], "idle": [0, 0.8, 2.4], "walk": [0, 0.225, 0.45, 0.675],
         "swipe": [0.7, 1.1, 1.6], "dive": [0.55, 1.15, 1.6, 2.1], "screech": [0.8, 1.2, 1.65],
         "channel": [0, 0.3], "blast": [0.7, 1.0], "stunned": [0, 1.0], "death": [0.4, 0.9, 1.3, 2.2]}

if __name__ == "__main__":
    finish(R, (10, 6, 2), SHOTS, (0, 34, 0), 56, yaw=34, pitch=18)
