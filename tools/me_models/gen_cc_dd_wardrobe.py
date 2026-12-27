#!/usr/bin/env python3
"""What Lives in the Wardrobe: a walking mahogany wardrobe with coat-hanger arms, a drawer for a jaw,
eyes among the coats and a tongue it keeps in the bottom (cc_dd_wardrobe).

Front is -Z. About five and a half blocks tall. Times match Wardrobe.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_dd_kit import (SIDES, bob, done, gait, hitbox_and_shadow, merge, new_rig, seq,  # noqa: E402
                           shake, side_box, wave)

R = new_rig("cc_dd_wardrobe")

# ---------------------------------------------------------------- the carcass, hollow so the doors show in
R.bone("body", (0, 40, 0), "turn")
R.box("body", (-22, 16, 8), (22, 70, 12), "dd_wood_dark")                      # back
R.box("body", (-21, 29, 6), (21, 68, 8.2), "dd_void")                          # the dark
for s, side in SIDES:
    side_box(R, "body", s, 21, 25, 16, 70, -11, 12, "dd_wood")
    side_box(R, "body", s, 24.6, 26, 32, 62, -7, 8, "dd_panel")
    side_box(R, "body", s, 20, 26, 16, 70, -13, -9, "dd_wood_dark")            # front posts
    side_box(R, "body", s, 21, 27, 16, 20, -14, -8, "dd_brass")
R.box("body", (-25, 66, -12), (25, 70, 12), "dd_wood")                         # top
R.box("body", (-25, 15, -12), (25, 19, 12), "dd_wood_dark")                    # bottom
R.box("body", (-22, 29, -12), (22, 32, 8), "dd_wood")                          # shelf over the drawer
R.box("body", (-20, 63, -2), (20, 64.6, 0), "dd_brass")                        # coat rail
for x, mat, low in ((-16, "dd_coat", 36), (-8, "dd_coat_dark", 40), (13, "dd_coat", 38)):
    R.box("body", (x - 1, 61, -2), (x + 1, 64, 0), "dd_brass")
    R.box("body", (x - 5, 56, -1), (x + 5, 61, 4), mat)
    R.box("body", (x - 4, low, 0), (x + 4, 56, 3.5), mat)

R.bone("eyes", (0, 50, 2), "body")
for x, y, w in ((-5, 50, 6), (6, 50, 6)):
    R.box("eyes", (x - w / 2, y - 2.5, 2), (x + w / 2, y + 2.5, 5), "dd_red")
    R.box("eyes", (x - 0.8, y - 2.2, 1.4), (x + 0.8, y + 2.2, 2.2), "black")
for x, y in ((-14, 46), (-10, 33.5), (15, 34), (10, 59), (-13, 58), (2, 41)):
    R.box("eyes", (x - 2.2, y, 3), (x - 0.7, y + 1.5, 5), "dd_dream")
    R.box("eyes", (x + 0.7, y, 3), (x + 2.2, y + 1.5, 5), "dd_dream")

# ---------------------------------------------------------------- the crown
R.bone("crown", (0, 70, 0), "body")
R.box("crown", (-28, 70, -15), (28, 74, 14), "dd_wood_dark")
R.box("crown", (-26, 74, -13), (26, 77, 13), "dd_wood")
for s, side in SIDES:
    side_box(R, "crown", s, 3, 22, 76, 81, -13, -9, "dd_wood")
    side_box(R, "crown", s, 3, 13, 80, 85, -12.8, -9.2, "dd_wood_dark")
    side_box(R, "crown", s, 20, 26, 76, 82, -13.4, -8.6, "dd_brass", rot=("z", 22.5 * s))
    side_box(R, "crown", s, 22.5, 27.5, 77, 82, 7, 12, "dd_brass")             # finials
    side_box(R, "crown", s, 23.5, 26.5, 82, 86, 8, 11, "dd_brass", rot=("y", 45))
    side_box(R, "crown", s, 3.5, 10, 77, 80, -14.6, -12.6, "dd_red", rot=("z", -22.5 * s))
R.box("crown", (-4, 76, -14), (4, 89, -10), "dd_brass")
R.box("crown", (-6, 80, -13.4), (6, 85, -10.6), "dd_brass", rot=("z", 45))

# ---------------------------------------------------------------- doors, hinged at the outer edges
for s, side in SIDES:
    door = "door_" + side
    R.bone(door, (21 * s, 48, -12), "body")
    side_box(R, door, s, 0.3, 21, 31, 66, -13.4, -10.4, "dd_wood")
    side_box(R, door, s, 3, 18, 50, 63, -14.6, -13.2, "dd_panel")
    side_box(R, door, s, 3, 18, 34, 47, -14.6, -13.2, "dd_panel")
    side_box(R, door, s, 2, 5, 45, 52, -16.4, -14, "dd_brass")                 # handle
    side_box(R, door, s, 1.6, 5.4, 43, 45.4, -16.8, -14, "dd_brass", rot=("z", 45))
    side_box(R, door, s, 19, 22, 35, 39, -14, -12, "dd_brass")                 # hinges
    side_box(R, door, s, 19, 22, 58, 62, -14, -12, "dd_brass")
    for k in range(4):
        side_box(R, door, s, 1 + k * 5, 3.6 + k * 5, 63.4, 66.4, -11.6, -9.8, "dd_ivory", rot=("z", 45))

# ---------------------------------------------------------------- the drawer it chews with
R.bone("drawer", (0, 24, -10), "body")
R.box("drawer", (-20, 19.4, -14.4), (20, 28.6, -10.4), "dd_wood")
R.box("drawer", (-17, 21, -15.6), (17, 27, -14.2), "dd_panel")
R.box("drawer", (-19, 19.6, -11), (19, 22, 6), "dd_wood_dark")
for x in (-11, 8):
    R.box("drawer", (x, 23, -17.6), (x + 3, 26, -15.2), "dd_brass")
for k in range(9):
    x = -18 + k * 4.2
    R.box("drawer", (x, 28.4, -13.8), (x + 2.4, 32 if k % 2 else 31, -11.8), "dd_ivory")
    R.box("drawer", (x + 0.4, 31, -13.6), (x + 2.0, 33 if k % 2 else 32, -12.0), "dd_ivory")

# ---------------------------------------------------------------- tongue, kept rolled up out of sight
R.bone("tongue", (0, 26, -11), "drawer", rotation=(0, 0, 0))
R.box("tongue", (-5, 22, -24), (5, 25, -11), "dd_gum")
R.bone("tongue2", (0, 23, -23), "tongue")
R.box("tongue2", (-4.6, 18, -30), (4.6, 24, -23), "dd_gum", rot=("x", -22.5))
R.bone("tongue3", (0, 20, -29), "tongue2")
R.box("tongue3", (-4.2, 17, -46), (4.2, 20, -28), "dd_gum")
R.box("tongue3", (-6.5, 17, -56), (-1.5, 19.6, -44), "dd_gum")
R.box("tongue3", (1.5, 17, -56), (6.5, 19.6, -44), "dd_gum")
R.box("tongue3", (-1, 20, -44), (1, 21, -30), "dd_red")
# ---------------------------------------------------------------- coat-hanger arms
for s, side in SIDES:
    arm, fore = "arm_" + side, "fore_" + side
    R.bone(arm, (25 * s, 58, 0), "body")
    side_box(R, arm, s, 24, 29, 55, 62, -3.5, 3.5, "dd_brass")
    side_box(R, arm, s, 27, 39, 52, 56, -2, 2, "dd_wood", rot=("z", -22.5 * s))
    side_box(R, arm, s, 34, 40, 40, 52, -2.4, 2.4, "dd_wood_dark")
    R.bone(fore, (37 * s, 42, 0), arm)
    side_box(R, fore, s, 33, 41, 24, 43, -4.5, 4.5, "dd_coat")                 # an empty sleeve
    side_box(R, fore, s, 32, 42, 22, 27, -5.5, 5.5, "dd_coat_dark")
    for z, lean in ((-5, -22.5), (-1, 0), (3, 22.5)):
        side_box(R, fore, s, 35, 37.4, 12, 23, z, z + 2, "dd_brass", rot=("x", lean))
        side_box(R, fore, s, 32.6, 37.4, 10, 12.6, z + lean / 6, z + 2 + lean / 6, "dd_brass")

# ---------------------------------------------------------------- four clawed legs
for name, x, z in (("fr", 19, -8), ("fl", -19, -8), ("br", 19, 8), ("bl", -19, 8)):
    s = 1 if x > 0 else -1
    zs = -1 if z < 0 else 1
    leg, shin = "leg_" + name, "shin_" + name
    R.bone(leg, (x, 17, z), "turn")
    R.box(leg, (x - 3, 11, z - 4), (x + 8 * s, 19, z + 4), "dd_wood_dark")
    R.bone(shin, (x + 5 * s, 12, z), leg)
    R.box(shin, (x + 2 * s, 3, z - 3), (x + 9 * s, 14, z + 3), "dd_wood")
    R.box(shin, (x + 1.4 * s, 10, z - 3.6), (x + 9.6 * s, 13, z + 3.6), "dd_brass")
    R.box(shin, (x + 1 * s, 0, z - 5 if zs < 0 else z - 3), (x + 11 * s, 4, z + 3 if zs < 0 else z + 5), "dd_brass")
    for k in (0, 4, 8):
        front = z - 8 if zs < 0 else z + 4.6
        R.box(shin, (x + (1.2 + k) * s, 0, front), (x + (3.4 + k) * s, 2.4, front + 3.4), "dd_ivory")

hitbox_and_shadow(R, 44, 72, 52, 56)

LEGS = ("fr", "fl", "br", "bl")


def doors(angle, left=None):
    return {"door_r": (0, angle, 0), "door_l": (0, -(angle if left is None else left), 0)}


def arms(rz=0.0, ry=0.0, rx=0.0, bend=0.0, rz_l=None):
    other = rz if rz_l is None else rz_l
    return {"arm_r": (rx, ry, rz), "arm_l": (rx, -ry, -other), "fore_r": (0, 0, bend), "fore_l": (0, 0, -bend)}


def legs(fold=0.0, splay=0.0, drop=0.0):
    out = {}
    for n in LEGS:
        s = 1 if n[1] == "r" else -1
        out["leg_" + n] = (0, 0, fold * s)
        out["shin_" + n] = (0, 0, -(fold + splay) * s)
        if drop:
            out["leg_" + n + "@p"] = (0, -drop, 0)
    return out


HIDDEN = {"tongue@s": 0.02}
REST = merge(HIDDEN, doors(0), arms(0), legs())

# ---------------------------------------------------------------- animations
idle = R.anim("idle", 3.0, loop="loop", override=False)
wave(idle, "body", (0, 0, 2), rate=1)
bob(idle, "body", 0.8, rate=2)
wave(idle, "door_r", (0, 6, 0), rate=1, base=(0, 9, 0))
wave(idle, "door_l", (0, -6, 0), rate=1, phase=0.12, base=(0, -7, 0))
wave(idle, "eyes", (0.06, 0.25, 0), rate=2, base=(1, 1, 1), channel="scale")
for s, side in SIDES:
    wave(idle, "arm_" + side, (5, 0, 5 * s), rate=1, phase=0.3 if s > 0 else 0.55, base=(0, 0, 6 * s))
    wave(idle, "fore_" + side, (8, 0, 0), rate=1, phase=0.45)
wave(idle, "drawer", (0, 0, 1.6), rate=2, base=(0, 0, -0.6), channel="position")
idle.key("tongue", "scale", 0, (0.02, 0.02, 0.02), "step")

walk = R.anim("walk", 1.2, loop="loop", override=False)
gait(walk, [("leg_fr", "shin_fr", 0.0), ("leg_bl", "shin_bl", 0.0), ("leg_fl", "shin_fl", 0.5),
            ("leg_br", "shin_br", 0.5)], swing=26, knee=20)
bob(walk, "body", 1.6, rate=2)
wave(walk, "body", (3, 0, 5), rate=1)
wave(walk, "door_r", (0, 8, 0), rate=2, base=(0, 12, 0))
wave(walk, "door_l", (0, -8, 0), rate=2, phase=0.3, base=(0, -12, 0))
for s, side in SIDES:
    wave(walk, "arm_" + side, (20 * s, 0, 0), rate=1, base=(0, 0, 10 * s))
    wave(walk, "fore_" + side, (12 * s, 0, 0), rate=1, phase=-0.15)
walk.key("tongue", "scale", 0, (0.02, 0.02, 0.02), "step")

spawn = R.anim("spawn", 2.4)
crouched = merge(HIDDEN, doors(0), arms(-4), legs(34, 10), {"body@p": (0, -13, 0)})
seq(spawn, [(0.0, crouched)]
    + shake(0.3, 0.9, 0.15, merge(crouched, doors(16, 2), {"body": (0, 0, 4)}),
            merge(crouched, doors(2, 14), {"body": (0, 0, -4)}))
    + [(1.2, merge(HIDDEN, doors(0), arms(10), legs(8), {"body@p": (0, -2, 0)})),
       (1.55, merge(HIDDEN, doors(128), arms(80, 0, 0, 20), legs(-6), {"body@p": (0, 4, 0), "eyes@s": 1.6,
                                                                        "drawer@p": (0, 0, -9)})),
       (1.9, merge(HIDDEN, doors(110), arms(66, 0, 0, 16), legs(), {"eyes@s": 1.3, "drawer@p": (0, 0, -6)})),
       (2.4, merge(REST, doors(8)))])

# 1.20 the arms whirl round at head height, 1.85 the tongue whirls back along the floor
hangers = R.anim("hangers", 2.4)
out = {"tongue@s": 1.0}
seq(hangers, [
    (0.0, merge(REST, {"turn": (0, 0, 0)})),
    (0.5, merge(REST, arms(78, 40, 0, -10), doors(20), {"turn": (0, -34, 0), "body": (0, 0, -3)})),
    (1.05, merge(REST, arms(96, 50, 0, -16), doors(30), {"turn": (0, -52, 0), "eyes@s": 1.5})),
    (1.2, merge(REST, arms(62, -20, 0, 8), doors(40), {"turn": (0, 60, 0), "body@p": (0, -6, 0)})),
    (1.3, merge(REST, arms(60, -30, 0, 8), doors(40), {"turn": (0, 200, 0), "body@p": (0, -6, 0)})),
    (1.45, merge(REST, arms(58, -30, 0, 8), doors(30), {"turn": (0, 372, 0), "body@p": (0, -5, 0)})),
    (1.66, merge(out, doors(8), arms(24), legs(14, 4), {"turn": (0, 400, 0), "body@p": (0, -10, 0),
                                                        "drawer@p": (0, -3, -7)})),
    (1.85, merge(out, doors(8), arms(30), legs(20, 6), {"turn": (0, 280, 0), "body@p": (0, -12, 0),
                                                        "drawer@p": (0, -3, -9), "body": (8, 0, 0)})),
    (2.0, merge(out, doors(8), arms(26), legs(18, 6), {"turn": (0, 40, 0), "body@p": (0, -11, 0),
                                                       "drawer@p": (0, -3, -9), "body": (8, 0, 0)})),
    (2.1, merge(out, arms(14), legs(8), {"turn": (0, -10, 0), "body@p": (0, -6, 0), "drawer@p": (0, -1, -6)})),
    (2.25, merge(REST, {"turn": (0, 0, 0)})),
    (2.4, merge(REST, {"turn": (0, 0, 0)})),
], interp="linear")

# 1.20 it lands on its face
slam = R.anim("slam", 2.6)
flat = merge(HIDDEN, doors(-4), arms(108, -30, 0, -20), legs(46, 14), {"body": (82, 0, 0), "body@p": (0, -31, -30)})
seq(slam, [
    (0.0, REST),
    (0.35, merge(REST, arms(30, 20), {"body": (-6, 0, 3), "body@p": (0, 2, 0)})),
    (0.85, merge(REST, doors(14), arms(128, 30, 0, 10), legs(-8), {"body": (-20, 0, 0), "body@p": (0, 1, 8),
                                                                    "eyes@s": 1.6})),
    (1.02, merge(REST, doors(10), arms(136, 20, 0, 10), legs(-4), {"body": (-10, 0, 0), "body@p": (0, 2, 4)})),
    (1.2, flat),
    (1.32, merge(flat, {"body": (76, 0, 0), "body@p": (0, -28, -30), "drawer@p": (0, 0, -8)})),
    (1.45, flat),
    (1.75, merge(flat, {"body": (80, 0, 2)})),
    (2.25, merge(REST, arms(40), legs(12), {"body": (22, 0, -3), "body@p": (0, -6, -8)})),
    (2.6, REST),
])

# 0.50-2.10 the open doors drag everything in, 2.20 they bite
gulp = R.anim("gulp", 3.2)
wide = merge(HIDDEN, doors(132), arms(72, -38, 0, -18), legs(10, 2), {"body": (-9, 0, 0), "eyes@s": 1.8,
                                                                      "drawer@p": (0, -2, -11)})
frames = [(0.0, REST), (0.3, merge(REST, doors(6), {"body": (6, 0, 0)}))]
frames += [(0.55, wide)]
frames += shake(0.75, 1.95, 0.2, merge(wide, {"body": (-11, 0, 2.5), "drawer@p": (0, -2, -13), "eyes@s": 2.2}),
                merge(wide, {"body": (-7, 0, -2.5), "drawer@p": (0, -2, -9), "eyes@s": 1.5}))
frames += [(2.05, merge(wide, doors(150), {"body": (-16, 0, 0)})),
           (2.2, merge(HIDDEN, doors(-6), arms(36, -80, 0, -30), legs(), {"body": (16, 0, 0), "body@p": (0, -3, -6)})),
           (2.45, merge(HIDDEN, doors(4), arms(30, -70, 0, -20), legs(), {"body": (12, 0, 0), "body@p": (0, -2, -5)})),
           (2.75, merge(REST, doors(14), {"body": (-4, 0, 0)})),
           (3.2, REST)]
seq(gulp, frames, interp="linear")

# 0.60 to 1.60 the drawer spits a ball every fifth of a second
moth = R.anim("mothballs", 2.8)
frames = [(0.0, REST),
          (0.45, merge(REST, doors(44), arms(34, 0, -26), legs(12, 2), {"body": (14, 0, 0), "drawer@p": (0, 0, -4)}))]
for i in range(6):
    at = 0.6 + 0.2 * i
    hunch = merge(HIDDEN, doors(44), arms(34, 0, -26), legs(12, 2))
    frames.append((round(at, 2), merge(hunch, {"body": (7, 0, 3 if i % 2 else -3), "drawer@p": (0, 1, -17),
                                               "eyes@s": 1.6})))
    frames.append((round(at + 0.1, 2), merge(hunch, {"body": (16, 0, 0), "drawer@p": (0, 0, -6)})))
frames += [(2.0, merge(REST, doors(20), {"body": (-6, 0, 0), "drawer@p": (0, 0, -2)})), (2.8, REST)]
seq(moth, frames, interp="linear")
moth.cues.append({"at": 0.6, "name": "spit", "x": 0, "y": 1.6, "z": 1.0})

channel = R.anim("channel", 1.2, loop="loop")
rattle_a = merge(HIDDEN, doors(34, 8), arms(100, 14, 0, -14, 76), legs(8), {"body": (0, 0, 5), "eyes@s": 2.0,
                                                                            "drawer@p": (0, 0, -8)})
rattle_b = merge(HIDDEN, doors(8, 34), arms(76, -14, 0, 14, 100), legs(8), {"body": (0, 0, -5), "eyes@s": 1.1,
                                                                            "drawer@p": (0, 0, -1)})
seq(channel, shake(0.0, 1.05, 0.15, rattle_a, rattle_b) + [(1.2, rattle_a)], interp="linear")

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, merge(REST, doors(20), arms(90))),
    (0.6, merge(REST, doors(-4), arms(20, -70, 0, -40), legs(26, 6), {"body": (10, 0, 0), "body@p": (0, -10, 0),
                                                                      "eyes@s": 0.6})),
    (0.85, merge(REST, doors(-6), arms(16, -76, 0, -40), legs(30, 8), {"body": (12, 0, 0), "body@p": (0, -12, 0)})),
    (1.0, merge(REST, doors(155), arms(138, 30, 0, 20), legs(-10), {"body": (-18, 0, 0), "body@p": (0, 2, 0),
                                                                    "eyes@s": 3.0, "drawer@p": (0, -2, -16),
                                                                    "crown@p": (0, 4, 0)})),
    (1.2, merge(REST, doors(140), arms(120, 20, 0, 20), legs(-6), {"body": (-12, 0, 0), "body@p": (0, 1, 0),
                                                                   "eyes@s": 2.0, "drawer@p": (0, -2, -12)})),
    (1.5, REST),
])

stunned = R.anim("stunned", 1.8, loop="loop")
slump = merge(HIDDEN, doors(96, 52), arms(8, 0, 6, -6), legs(22, 8), {"body": (10, 0, 7), "body@p": (0, -8, 0),
                                                                      "eyes@s": 0.45, "drawer@p": (0, -3, -13),
                                                                      "crown": (0, 0, 6)})
seq(stunned, [
    (0.0, slump),
    (0.45, merge(slump, doors(84, 66), {"body": (13, 8, 2), "crown": (0, 0, -3)})),
    (0.9, merge(slump, doors(100, 50), {"body": (10, 0, -7), "crown": (0, 0, -6), "eyes@s": 0.6})),
    (1.35, merge(slump, doors(86, 68), {"body": (7, -8, 2), "crown": (0, 0, 3)})),
    (1.8, slump),
])

death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, REST),
    (0.3, merge(REST, doors(140), arms(130, 30), legs(-8), {"body": (-14, 0, 0), "body@p": (0, 6, 0),
                                                            "eyes@s": 2.6})),
    (0.8, merge(REST, doors(40, 130), arms(30), legs(30, 10), {"body": (8, 0, -10), "body@p": (0, -10, 0),
                                                               "eyes@s": 0.7})),
    (1.3, merge(REST, doors(90), arms(60), legs(52, 18), {"body": (-30, 0, 4), "body@p": (0, -17, 4), "eyes@s": 0.3,
                                                          "drawer@p": (0, -8, -18), "crown@p": (0, 3, 3)})),
    (1.7, merge(HIDDEN, doors(112, 100), arms(84, 0, 0, 10), legs(62, 24),
                {"body": (-86, 0, 0), "body@p": (0, -27, 20), "eyes@s": 0.1, "drawer@p": (0, -16, -22),
                 "drawer": (-30, 14, 0), "crown@p": (10, 10, 8), "crown": (0, 0, 22),
                 "door_r@p": (-8, -2, -4), "door_l@p": (7, -4, -3)})),
    (2.4, merge(HIDDEN, doors(116, 104), arms(86, 0, 0, 12), legs(64, 26),
                {"body": (-84, 0, 0), "body@p": (0, -28, 20), "eyes@s": 0.02, "drawer@p": (0, -17, -23),
                 "drawer": (-32, 16, 0), "crown@p": (13, 10, 10), "crown": (0, 0, 28),
                 "door_r@p": (-10, -3, -5), "door_l@p": (9, -5, -4)})),
])
death.cues.append({"at": 1.7, "name": "clang", "x": 0, "y": 0.5, "z": -1.0})

SHOTS = {"spawn": [0, 0.6, 1.55, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.3, 0.6],
         "hangers": [1.05, 1.2, 1.85, 2.0], "slam": [0.85, 1.02, 1.2, 1.75], "gulp": [0.55, 1.35, 2.2],
         "mothballs": [0.6, 1.1, 1.6], "channel": [0, 0.15], "blast": [0.85, 1.0], "stunned": [0, 0.9],
         "death": [0.8, 1.3, 2.4]}

if __name__ == "__main__":
    done(R, (7, 7, 2), SHOTS, (0, 40, -4), 58, yaw=38, pitch=14)
