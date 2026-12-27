#!/usr/bin/env python3
"""The Shackle Mantis: a mantis as tall as a gatehouse, its killing arms grown round a pair of iron scythes
and an irons on each of its four ankles (cc_shackle_mantis). Front is -Z. About 4.5 blocks tall and 4 long.
Times match ShackleMantis.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig, octa,  # noqa: E402
                                 run, seq, side_box, wave, SIDES)

R = new_rig("cc_shackle_mantis")


def limb(bone, a, b, width, mat, joint=None):
    """A straight jointed piece from a to b: a run of overlapping blocks, so it can lie at any angle."""
    n = max(1, int(math.dist(a, b) / (width * 0.6)) + 1)
    for i in range(n + 1):
        k = i / n
        c = tuple(a[j] + (b[j] - a[j]) * k for j in range(3))
        R.cbox(bone, c, (width, width, width), mat)
    if joint:
        R.cbox(bone, a, (width + 2, width + 2, width + 2), joint)


# ---------------------------------------------------------------- the long abdomen
R.bone("abdomen", (0, 28, 6), "turn")
R.box("abdomen", (-6, 22, 4), (6, 32, 16), "mantis_dark")
R.box("abdomen", (-9, 20, 15), (9, 33, 28), "mantis")
R.box("abdomen", (-8, 21, 27), (8, 32, 38), "mantis")
R.box("abdomen", (-5.6, 23, 37), (5.6, 30, 46), "mantis_dark")
R.box("abdomen", (-3, 24.6, 45), (3, 28.6, 52), "mantis_dark")
for z in (18, 26, 34):
    R.box("abdomen", (-9.6, 19.6, z), (9.6, 33.6, z + 2), "mantis_dark")
R.box("abdomen", (-7, 33, 12), (-0.6, 34.6, 44), "mantis_pale")
R.box("abdomen", (0.6, 33, 12), (7, 34.6, 44), "mantis_pale")

# ---------------------------------------------------------------- the upright thorax
R.bone("thorax", (0, 28, 4), "turn")
limb("thorax", (0, 28, 3), (0, 50, -8), 9, "mantis")
for k, y in enumerate((32, 39, 46)):
    z = 3 - 11 * (y - 28) / 22.0
    R.box("thorax", (-5.6, y, z - 6), (5.6, y + 3, z - 4), "mantis_pale")
    R.box("thorax", (-5.4, y, z + 4), (5.4, y + 2, z + 6), "iron_band")

R.bone("head", (0, 54, -9), "thorax")
R.box("head", (-10, 56, -16), (10, 63, -7), "mantis")
R.box("head", (-7, 51, -16), (7, 56, -8), "mantis")
R.box("head", (-3.4, 46.6, -16), (3.4, 51, -10), "mantis_dark")
for s, side in SIDES:
    side_box(R, "head", s, 7, 13, 57, 65, -18, -10, "poison")
    side_box(R, "head", s, 9, 11.4, 59.4, 62.6, -18.6, -18, "black")
    side_box(R, "head", s, 1, 3.4, 46, 49, -18, -15, "tooth")
    name = "feeler_%s" % side
    R.bone(name, (s * 4, 63, -13), "head")
    limb(name, (s * 4, 63, -13), (s * 13, 76, -18), 1.6, "mantis_dark")
    limb(name, (s * 13, 76, -18), (s * 17, 80, -10), 1.2, "mantis_dark")

# ---------------------------------------------------------------- the scythe arms
for s, side in SIDES:
    arm, blade = "arm_%s" % side, "blade_%s" % side
    R.bone(arm, (s * 6, 47, -8), "thorax")
    limb(arm, (s * 7, 47, -8), (s * 14, 34, -20), 5, "mantis", "iron_band")
    R.bone(blade, (s * 14, 34, -20), arm)
    limb(blade, (s * 14, 34, -20), (s * 14, 50, -25), 4.4, "mantis_dark", "iron_rivet")
    # the shackle at the wrist and the curved iron beyond it
    R.box(blade, (s * 14 - 3.6, 47, -28.6), (s * 14 + 3.6, 53, -21.4), "iron_dark")
    limb(blade, (s * 14, 53, -25), (s * 14, 63, -27), 2.8, "iron")
    limb(blade, (s * 14, 63, -27), (s * 14, 68, -34), 2.4, "iron")
    limb(blade, (s * 14, 68, -34), (s * 14, 66, -42), 2, "white_iron")
    limb(blade, (s * 14, 66, -42), (s * 14, 61, -46), 1.4, "white_iron")
    for k in range(3):
        R.cbox(blade, (s * 14, 38 + 4 * k, -25.6 - k), (1.4, 1.4, 3.4), "tooth")

# ---------------------------------------------------------------- four walking legs, each in irons
LEGS = (((6, 27, 2), (18, 38, -6), (26, 0, -13)), ((-6, 27, 2), (-18, 38, -6), (-26, 0, -13)),
        ((6, 27, 9), (20, 38, 18), (26, 0, 26)), ((-6, 27, 9), (-20, 38, 18), (-26, 0, 26)))
for i, (hip, knee, foot) in enumerate(LEGS):
    name, shin = "leg%d" % i, "shin%d" % i
    R.bone(name, hip, "turn")
    limb(name, hip, knee, 4, "mantis_dark")
    R.bone(shin, knee, name)
    limb(shin, knee, foot, 3, "mantis_dark", "mantis")
    ankle = tuple(knee[j] + (foot[j] - knee[j]) * 0.78 for j in range(3))
    R.cbox(shin, ankle, (7, 4, 7), "iron_rivet")
    link(R, shin, (ankle[0], ankle[1] - 4.6, ankle[2]), "y", "x", "rust", 6, 4, 1.4)
    R.cbox(shin, (foot[0], 1, foot[2]), (5, 2, 6), "mantis_dark")

hitbox_and_shadow(R, 48, 66, 56, 70)


# ---------------------------------------------------------------- animations
def held(lean=0, nod=0, look=0, turn_=0, lift=0, fwd=0, al=(0, 0, 0), ar=(0, 0, 0), bl=0, br=0, tail=0, crouch=0,
         feel=0, sway=0):
    """al and ar swing the arms at the shoulder, bl and br open the scythes (positive straightens them out
    forward), crouch bends the legs."""
    p = {"turn": (0, turn_, sway), "turn@p": (0, lift, -fwd), "thorax": (lean, 0, 0), "thorax@p": (0, -crouch, 0),
         "abdomen": (tail, 0, 0), "abdomen@p": (0, -crouch, 0), "head": (nod, look, 0), "arm_l": al, "arm_r": ar,
         "blade_l": (bl, 0, 0), "blade_r": (br, 0, 0), "feeler_l": (feel, 0, 0), "feeler_r": (feel, 0, 0)}
    for i, x in enumerate((1, -1, 1, -1)):
        p["leg%d" % i] = (0, 0, x * crouch * 1.6)
        p["shin%d" % i] = (0, 0, -x * crouch * 2.4)
        p["leg%d@p" % i] = (0, -crouch * 0.4, 0)
    return p


def arms(x=0, y=0, z=0):
    return {"al": (x, y, z), "ar": (x, -y, -z)}


idle = R.anim("idle", 3.0, loop="loop", override=False)
wave(idle, "thorax", (4, 0, 3), rate=1)
wave(idle, "head", (6, 22, 8), rate=1, phase=0.3)
wave(idle, "abdomen", (5, 4, 0), rate=2)
wave(idle, "arm_l", (7, 0, 0), rate=2)
wave(idle, "arm_r", (7, 0, 0), rate=2, phase=0.5)
wave(idle, "blade_l", (9, 0, 0), rate=2, phase=0.2)
wave(idle, "blade_r", (9, 0, 0), rate=2, phase=0.7)
wave(idle, "feeler_l", (16, 0, 8), rate=3)
wave(idle, "feeler_r", (16, 0, 8), rate=3, phase=0.4)

walk = R.anim("walk", 1.0, loop="loop", override=False)
for i, phase in enumerate((0.0, 0.5, 0.5, 0.0)):
    wave(walk, "leg%d" % i, (0, 20, 0), rate=1, phase=phase)
    wave(walk, "leg%d" % i, (0, 0, 9), rate=1, phase=phase + 0.25)
    wave(walk, "shin%d" % i, (14, 0, 0), rate=1, phase=phase)
bob(walk, "thorax", 1.4, rate=2)
wave(walk, "thorax", (0, 0, 4), rate=1, base=(8, 0, 0))
wave(walk, "abdomen", (6, 8, 0), rate=1)
wave(walk, "head", (0, 10, 0), rate=1)

spawn = R.anim("spawn", 2.4)
ball = held(lean=70, nod=40, crouch=16, tail=-18, bl=-40, br=-40, **arms(30))
seq(spawn, [(0.0, merge(ball, {"turn@p": (0, -40, 0)})), (0.6, ball),
            (1.1, held(lean=30, nod=30, crouch=8, bl=-20, br=-20)),
            (1.5, held(lean=-20, nod=-26, lift=4, bl=70, br=70, tail=14, feel=-30, **arms(-70, 0, 40))),
            (1.9, held(lean=-14, nod=-18, bl=64, br=64, tail=10, **arms(-60, 0, 36))), (2.4, {})])

# both scythes slash out to the sides, then stab down the middle
scythe = R.anim("scythe", 3.0)
drawn = held(lean=-24, nod=10, fwd=-4, bl=-24, br=-24, al=(-60, -40, 30), ar=(-60, 40, -30))
slash = held(lean=30, nod=-20, fwd=6, crouch=4, bl=74, br=74, al=(-10, 34, 0), ar=(-10, -34, 0))
poise = held(lean=-30, nod=14, fwd=-6, bl=-30, br=-30, **arms(-96, 0, -6))
stab = held(lean=44, nod=-30, fwd=14, crouch=6, bl=82, br=82, **arms(2, -14, 0))
seq(scythe, [(0.0, {}), (0.8, drawn), (1.05, merge(drawn, held(lean=-28, bl=-30, br=-30, al=(-70, -46, 34),
                                                                   ar=(-70, 46, -34)))),
             (1.2, slash), (1.45, slash), (1.8, poise), (1.92, merge(poise, {"thorax": (-34, 0, 0)})), (2.0, stab),
             (2.4, stab), (3.0, {})])

leap = R.anim("leap", 3.0)
coil = held(lean=36, nod=-20, crouch=13, tail=-10, bl=-20, br=-20)
flying = held(lean=20, nod=-6, tail=20, bl=66, br=66, **arms(-56, 0, 30))
slammed = held(lean=42, nod=-24, crouch=14, tail=-14, bl=86, br=86, **arms(10, 0, 24))
seq(leap, [(0.0, {}), (0.6, coil), (0.85, merge(coil, {"thorax": (42, 0, 0)})), (1.05, flying), (1.3, slammed),
           (1.6, slammed), (1.85, held(lean=-10, crouch=4, bl=30, br=30, **arms(-60, 0, 46))),
           (2.2, held(lean=10, crouch=8, **arms(-10, 0, 30))), (3.0, {})], interp="linear")

# it rears up and fixes you with both eyes, stock still
stare = R.anim("stare", 3.0)
fixed = held(lean=-26, nod=24, lift=3, feel=-44, tail=18, bl=6, br=6, **arms(-84, 26, 44))
seq(stare, [(0.0, {}), (0.6, held(look=50, lean=-8)), (0.9, held(look=-50, lean=-12)), (1.4, fixed), (2.3, fixed),
            (3.0, {})])

watch = R.anim("watch", 1.6, loop="hold")
seq(watch, [(0.0, {}), (0.3, held(look=56, lean=-8, feel=-20)), (0.55, held(look=-56, lean=-12, feel=-30)),
            (0.8, fixed), (1.6, fixed)])

# one scythe across high, the other back low
shear = R.anim("shear", 3.0)
high_ = held(turn_=66, lean=-8, al=(-88, -20, 20), ar=(-88, 30, -16), bl=20, br=20)
high_done = held(turn_=-66, lean=-4, al=(-92, 30, 10), ar=(-92, -20, -20), bl=70, br=70)
low_ = held(turn_=-66, lean=46, crouch=12, al=(6, 30, 10), ar=(6, -20, -20), bl=40, br=40)
low_done = held(turn_=66, lean=50, crouch=13, al=(8, -30, 20), ar=(8, 36, -16), bl=82, br=82)
seq(shear, [(0.0, {}), (0.8, high_), (1.1, merge(high_, {"turn": (0, 80, 0)})), (1.3, high_done), (1.55, high_done),
            (1.95, low_), (2.1, merge(low_, {"turn": (0, -80, 0)})), (2.3, low_done), (2.55, low_done), (3.0, {})])

channel = R.anim("channel", 1.2, loop="loop")
frames = []
for k in range(13):
    j = 1 if k % 2 else -1
    frames.append((0.1 * k, held(lean=12, nod=16 + 6 * j, look=14 * math.sin(k / 6.0 * math.pi), bl=36 + 22 * j,
                                 br=36 - 22 * j, feel=14 * j, **arms(-36, 0, 14))))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [(0.0, held(**arms(-60))), (0.7, held(lean=40, crouch=12, nod=30, bl=-30, br=-30, **arms(20))),
            (1.0, held(lean=-34, nod=-34, lift=8, bl=88, br=88, tail=26, feel=-50, **arms(-110, 0, 66))), (1.5, {})])

stunned = R.anim("stunned", 1.6, loop="loop")
frames = []
for k in range(9):
    a = math.tau * k / 8
    frames.append((0.2 * k, held(lean=50 + 7 * math.sin(a), nod=26 + 12 * math.cos(a), look=26 * math.sin(a),
                                 crouch=14, sway=7 * math.sin(a), tail=-16, bl=70, br=70, feel=30,
                                 **arms(26, 0, 34))))
seq(stunned, frames)

death = R.anim("death", 2.2, loop="hold")


def keeled(roll, over, shift, head_):
    """Over on its side with the legs drawn up."""
    p = held(lean=20, nod=head_, look=head_, crouch=4, tail=-20, bl=72, br=72, feel=50, **arms(24, 0, 30))
    p.update({"turn": (0, 0, roll), "turn@p": (shift, over, 0)})
    for i, x in enumerate((1, -1, 1, -1)):
        p["leg%d" % i] = (0, 0, -x * 28)
        p["shin%d" % i] = (0, 0, -x * 46)
    return p


seq(death, [(0.0, {}), (0.4, held(lean=-30, nod=-40, lift=6, bl=80, br=80, **arms(-100, 0, 60))),
            (0.9, held(lean=34, nod=20, crouch=12, sway=-14, bl=20, br=50, **arms(-20, 0, 40))),
            (1.5, keeled(92, 11, -30, 14)), (1.7, keeled(80, 10, -28, 24)), (2.2, keeled(90, 11, -30, 34))])
SHOTS = {"spawn": [0, 1.1, 1.5, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.25, 0.5], "scythe": [1.0, 1.2, 2.0],
         "leap": [0.6, 1.05, 1.3], "stare": [0.9, 1.6], "watch": [0.3, 1.0], "shear": [0.8, 1.3, 2.3],
         "channel": [0, 0.1], "blast": [0.7, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.4, 1.5, 2.2]}
KEYS = [("scythe", 1.0), ("scythe", 1.2), ("scythe", 2.0), ("leap", 0.85), ("leap", 1.3), ("stare", 1.6),
        ("shear", 1.3), ("shear", 2.3), ("stunned", 0.0), ("spawn", 0.6), ("death", 0.9), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (6, 6, 2.5), SHOTS, KEYS, (0, 38, 2), 60)
