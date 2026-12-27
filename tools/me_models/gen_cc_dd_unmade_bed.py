#!/usr/bin/env python3
"""The Unmade Bed: a great four-poster nobody has made in years, standing on its posts, its mattress
split into a mouth, springs poking out, a quilt hanging off it, pillows for fists and a carved
headboard for a crest (cc_dd_unmade_bed).

Front is -Z. About four blocks tall. Times match UnmadeBed.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_dd_kit import (SIDES, bob, done, gait, hitbox_and_shadow, merge, new_rig, octa, seq,  # noqa: E402
                           shake, side_box, wave)

R = new_rig("cc_dd_unmade_bed")


def spring(bone, x, y, z, turns, radius=3.0, step=2.2):
    """A coil: thin square turns stacked, each nudged a little off the one below."""
    for i in range(turns):
        dy = y + i * step
        off = 0.4 if i % 2 else -0.4
        for x0, x1, z0, z1 in ((-radius, radius, -radius, -radius + 0.9), (-radius, radius, radius - 0.9, radius),
                               (-radius, -radius + 0.9, -radius, radius), (radius - 0.9, radius, -radius, radius)):
            R.box(bone, (x + x0 + off, dy, z + z0), (x + x1 + off, dy + 0.9, z + z1), "dd_steel")


# ---------------------------------------------------------------- four bedposts for legs
for name, s, z in (("fr", 1, -12), ("fl", -1, -12), ("br", 1, 14), ("bl", -1, 14)):
    leg, shin = "leg_" + name, "shin_" + name
    R.bone(leg, (20 * s, 22, z), "turn")
    side_box(R, leg, s, 17, 25, 11, 25, z - 4, z + 4, "dd_wood_dark")
    R.bone(shin, (21 * s, 12, z), leg)
    side_box(R, shin, s, 18, 24, 4, 13, z - 3, z + 3, "dd_wood")
    side_box(R, shin, s, 17, 25, 0, 4.4, z - 4, z + 4, "dd_brass")
    side_box(R, shin, s, 18.6, 23.4, 4, 6, z - 3.6, z + 3.6, "dd_brass")

# ---------------------------------------------------------------- the frame and the lower mattress (jaw)
R.bone("body", (0, 24, 2), "turn")
R.box("body", (-24, 20, -18), (24, 27, 22), "dd_wood")
R.box("body", (-25, 22, -19), (25, 24, 23), "dd_wood_dark")
R.box("body", (-22, 27, -17), (22, 33, 20), "dd_ticking")
R.box("body", (-20, 32.6, -15), (20, 34, -2), "dd_gum")                        # inside of the mouth
for k in range(7):
    x = -19 + k * 6.2
    R.box("body", (x, 32, -18), (x + 2.6, 37 - (k % 2), -15.6), "dd_ivory")
for x, z in ((-12, -8), (8, -6), (-2, 0)):
    spring("body", x, 33, z, 3, 2.4, 1.8)

# ---------------------------------------------------------------- the upper mattress, hinged at the back
R.bone("top", (0, 34, 18), "body")
R.box("top", (-22, 40, -17), (22, 50, 20), "dd_ticking")
R.box("top", (-20, 49.6, -13), (20, 53, 16), "dd_linen")
R.box("top", (-20, 38.6, -15), (20, 40.4, -2), "dd_void")
for k in range(6):
    x = -16 + k * 6.2
    R.box("top", (x, 35.6 + (k % 2), -17.6), (x + 2.6, 40.6, -15.2), "dd_ivory")
for s, side in SIDES:
    side_box(R, "top", s, 6, 15, 42, 48, -18.2, -16.4, "black")
    R.bone("eye_" + side, (10.5 * s, 45, -18), "top")
    side_box(R, "eye_" + side, s, 7.5, 13.5, 43, 47.4, -19.2, -17.8, "dd_gold")
    side_box(R, "eye_" + side, s, 9.6, 11.4, 43.4, 47, -19.8, -18.8, "black")
    side_box(R, "top", s, 5, 17, 47.6, 50.4, -20, -16, "dd_linen_dark", rot=("z", 22.5 * s))
    side_box(R, "top", s, 18, 22.4, 34, 41, 12, 20, "dd_ticking")              # hinge cheeks

# ---------------------------------------------------------------- quilt thrown over the back and sides
R.bone("quilt", (0, 50, 8), "top")
R.box("quilt", (-23, 49, 0), (23, 55, 21), "dd_quilt")
R.box("quilt", (-18, 54, 4), (10, 57, 16), "dd_quilt")
for s, side in SIDES:
    R.bone("flap_" + side, (23 * s, 52, 10), "quilt")
    side_box(R, "flap_" + side, s, 21.4, 25.4, 34, 54, 1, 20, "dd_quilt")
    side_box(R, "flap_" + side, s, 22, 25, 28, 35, 4, 12, "dd_quilt")
R.bone("flap_back", (0, 52, 20), "quilt")
R.box("flap_back", (-20, 30, 20), (20, 54, 23), "dd_quilt")
R.box("flap_back", (-14, 24, 20.6), (2, 31, 22.6), "dd_quilt")

# ---------------------------------------------------------------- the headboard standing up behind
R.bone("headboard", (0, 30, 24), "body")
R.box("headboard", (-24, 24, 23), (24, 62, 28), "dd_wood_dark")
R.box("headboard", (-20, 56, 22.4), (20, 66, 28.6), "dd_wood")
R.box("headboard", (-12, 64, 22.8), (12, 71, 28.2), "dd_wood")
octa(R, "headboard", (0, 72, 25.6), 6, 2.6, "dd_wood_dark", axis="z")
octa(R, "headboard", (0, 72, 22.8), 2.8, 0.8, "dd_red", axis="z")
for x in (-17, -9, -1, 7, 15):
    R.box("headboard", (x, 50, 21.8), (x + 2.6, 58, 23), "dd_panel")
for s, side in SIDES:
    side_box(R, "headboard", s, 23, 29, 18, 68, 22, 29, "dd_wood")
    octa(R, "headboard", (26 * s, 71.6, 25.5), 4.4, 3.6, "dd_brass")

# ---------------------------------------------------------------- loose springs for hair
R.bone("coil_a", (-14, 53, 2), "top")
spring("coil_a", -14, 53, 2, 5, 3.0, 2.4)
R.cbox("coil_a", (-14, 66, 2), (4, 3, 4), "dd_red")
R.bone("coil_b", (13, 53, -5), "top")
spring("coil_b", 13, 53, -5, 4, 3.0, 2.4)
R.cbox("coil_b", (13, 63.4, -5), (4, 3, 4), "dd_red")

# ---------------------------------------------------------------- arms of twisted sheet with pillow fists
for s, side in SIDES:
    arm, fore = "arm_" + side, "fore_" + side
    R.bone(arm, (25 * s, 38, -4), "body")
    side_box(R, arm, s, 24, 31, 28, 41, -8, 0, "dd_linen_dark")
    R.bone(fore, (28 * s, 29, -4), arm)
    side_box(R, fore, s, 25, 31, 17, 30, -7, -1, "dd_linen")
    side_box(R, fore, s, 24.4, 31.6, 21, 23, -7.6, -0.4, "dd_linen_dark")
    R.bone("pillow_" + side, (28 * s, 16, -4), fore)
    side_box(R, "pillow_" + side, s, 21, 36, 4, 18, -13, 5, "dd_linen")
    side_box(R, "pillow_" + side, s, 19.4, 37.6, 7, 15, -11, 3, "dd_linen")
    side_box(R, "pillow_" + side, s, 23, 34, 3, 19, -14, 6, "dd_linen_dark")

hitbox_and_shadow(R, 56, 60, 46, 60)

LEGS = (("fr", 1), ("fl", -1), ("br", 1), ("bl", -1))


def legs(splay=0.0, fold=0.0):
    out = {}
    for n, s in LEGS:
        out["leg_" + n] = (0, 0, splay * s)
        out["shin_" + n] = (0, 0, -(splay - fold) * s)
    return out


def drop(amount):
    out = {"body@p": (0, -amount, 0)}
    for n, _ in LEGS:
        out["leg_" + n + "@p"] = (0, -amount * 0.45, 0)
    return out


def arm(side, rx=0.0, rz=0.0, elbow=0.0):
    s = 1 if side == "r" else -1
    return {"arm_" + side: (rx, 0, rz * s), "fore_" + side: (elbow, 0, 0)}


def arms(rx=0.0, rz=0.0, elbow=0.0):
    return merge(arm("r", rx, rz, elbow), arm("l", rx, rz, elbow))


def flaps(spread):
    return {"flap_r": (0, 0, spread), "flap_l": (0, 0, -spread)}


REST = merge(arms(0, 8, -14), legs(), flaps(0), {"top": (0, 0, 0), "body": (0, 0, 0)})


def gape(angle):
    """Lifts the front of the upper mattress."""
    return {"top": (-angle, 0, 0)}


# ---------------------------------------------------------------- animations
idle = R.anim("idle", 3.0, loop="loop", override=False)
wave(idle, "top", (-5, 0, 0), rate=1, base=(-6, 0, 0))
bob(idle, "body", 0.7, rate=1, phase=0.2)
wave(idle, "coil_a", (8, 0, 10), rate=2)
wave(idle, "coil_b", (10, 0, 8), rate=2, phase=0.35)
wave(idle, "coil_a", (0, 0.12, 0), rate=3, base=(1, 1, 1), channel="scale")
wave(idle, "flap_r", (0, 0, 4), rate=1, base=(0, 0, 3))
wave(idle, "flap_l", (0, 0, -4), rate=1, phase=0.2, base=(0, 0, -3))
for s, side in SIDES:
    wave(idle, "arm_" + side, (6, 0, 3 * s), rate=1, phase=0.3 if s > 0 else 0.6, base=(0, 0, 9 * s))
    wave(idle, "fore_" + side, (6, 0, 0), rate=1, phase=0.45, base=(-16, 0, 0))

walk = R.anim("walk", 1.2, loop="loop", override=False)
gait(walk, [("leg_fr", "shin_fr", 0.0), ("leg_bl", "shin_bl", 0.0), ("leg_fl", "shin_fl", 0.5),
            ("leg_br", "shin_br", 0.5)], swing=24, knee=18)
bob(walk, "body", 2.0, rate=2)
wave(walk, "body", (2, 0, 5), rate=1)
wave(walk, "top", (-12, 0, 0), rate=2, base=(-12, 0, 0))
wave(walk, "headboard", (3, 0, -4), rate=1, phase=0.2)
wave(walk, "coil_a", (18, 0, 14), rate=2, phase=0.2)
wave(walk, "coil_b", (18, 0, 14), rate=2, phase=0.6)
wave(walk, "flap_back", (10, 0, 0), rate=2)
for s, side in SIDES:
    wave(walk, "arm_" + side, (26 * s, 0, 0), rate=1, base=(0, 0, 12 * s))
    wave(walk, "fore_" + side, (14 * s, 0, 0), rate=1, phase=-0.15, base=(-20, 0, 0))
    wave(walk, "flap_" + side, (0, 0, 9 * s), rate=2, phase=0.2, base=(0, 0, 6 * s))

spawn = R.anim("spawn", 2.4)
made = merge(REST, legs(64, -10), arms(-70, -4, -60), drop(19), {"coil_a@s": 0.1, "coil_b@s": 0.1, "eye_r@s": 0.02,
                                                              "eye_l@s": 0.02, "headboard": (0, 0, 0)})
seq(spawn, [(0.0, made)]
    + shake(0.3, 0.9, 0.2, merge(made, gape(10), {"quilt": (0, 0, 5)}), merge(made, gape(2), {"quilt": (0, 0, -5)}))
    + [(1.2, merge(made, gape(16), {"eye_r@s": 1.3, "eye_l@s": 1.3})),
       (1.55, merge(REST, gape(50), legs(-8), arms(-30, 70, -10), flaps(30), {"body@p": (0, 4, 0),
                                                                           "coil_a@s": (1.2, 1.7, 1.2),
                                                                           "coil_b@s": (1.2, 1.6, 1.2)})),
       (1.9, merge(REST, gape(38), arms(-16, 48, -10), flaps(14))),
       (2.4, REST)])

# 1.20 it pitches onto its face, 1.60 the floor ripples
flop = R.anim("flop", 3.0)
rear = merge(REST, gape(38), legs(6), arms(-160, 16, -20), {"body": (-28, 0, 0), "body@p": (0, 7, 6)})
slam = merge(REST, gape(4), legs(48, 10), arms(-92, 24, 0), flaps(44),
             {"body": (38, 0, 0), "body@p": (0, -13, -18), "coil_a@s": (1.1, 1.5, 1.1), "coil_b@s": (1.1, 1.5, 1.1)})
seq(flop, [(0.0, REST), (0.4, merge(REST, gape(16), {"body": (8, 0, 0), "body@p": (0, -5, 0)})),
           (0.9, rear), (1.04, merge(rear, {"body": (-33, 0, 0)})), (1.2, slam),
           (1.32, merge(slam, {"body": (32, 0, 0), "body@p": (0, -8, -18)})), (1.45, slam),
           (1.6, slam), (2.1, merge(slam, {"body": (36, 0, 3)})), (2.55, merge(REST, gape(20), {"body": (10, 0, -3)})),
           (3.0, REST)], interp="linear")

# 1.20, 1.70 and 2.20 the springs burst out in rings
pop = R.anim("springs", 3.0)
squash = merge(REST, gape(-2), legs(30, -6), arms(-20, 36, -40), drop(9), {"coil_a@s": (1.2, 0.4, 1.2),
                                                                           "coil_b@s": (1.2, 0.4, 1.2)})
burstp = merge(REST, gape(46), legs(-6), arms(-30, 96, -6), flaps(36), {"body@p": (0, 4, 0),
                                                                        "coil_a@s": (1.3, 2.3, 1.3),
                                                                        "coil_b@s": (1.3, 2.4, 1.3),
                                                                        "eye_r@s": 1.35, "eye_l@s": 1.35})
seq(pop, [(0.0, REST), (0.5, squash), (1.02, merge(squash, {"body@p": (0, -12, 0)})), (1.2, burstp),
          (1.5, squash), (1.7, burstp), (2.0, squash), (2.2, burstp), (2.45, merge(burstp, {"body@p": (0, 1, 0)})),
          (3.0, REST)], interp="linear")

# 1.20 it whips the quilt away from itself at head height
blanket = R.anim("blanket", 3.0)
gather = merge(REST, gape(24), arms(34, 40, -30), {"body": (-12, 0, 0), "quilt": (-18, 0, 0), "quilt@p": (0, 6, 8),
                                                    "quilt@s": (1.1, 1.2, 1.1)})
cast = merge(REST, gape(8), legs(14), arms(-112, 20, -4), {"body": (20, 0, 0), "body@p": (0, -5, -6),
                                                            "quilt@s": 0.35, "flap_back": (-46, 0, 0)})
seq(blanket, [(0.0, REST), (0.6, gather), (1.02, merge(gather, {"body": (-16, 0, 0)})), (1.2, cast), (1.9, cast),
              (2.45, merge(cast, {"body": (8, 0, 0), "quilt@s": 0.5})), (3.0, REST)])

# 0.60 to 1.50 it flings pillows, one every fifth of a second
toss = R.anim("pillows", 3.0)
frames = [(0.0, REST), (0.42, merge(REST, gape(18), arms(46, 20, -70), {"body": (-6, 0, 0)}))]
for i in range(5):
    at = 0.6 + 0.22 * i
    side = "r" if i % 2 == 0 else "l"
    other = "l" if side == "r" else "r"
    lean = -8 if side == "r" else 8
    frames.append((round(at, 3), merge(REST, gape(34), arm(side, -150, 26, -6), arm(other, 40, 20, -70),
                                       {"body": (6, 0, lean), "pillow_" + side + "@s": 0.35})))
    frames.append((round(at + 0.11, 3), merge(REST, gape(14), arm(side, -96, 14, -30), arm(other, -20, 24, -60),
                                              {"body": (10, 0, 0)})))
frames += [(2.1, merge(REST, gape(10), arms(-24, 24, -30))), (3.0, REST)]
seq(toss, frames, interp="linear")

channel = R.anim("channel", 1.2, loop="loop")
thrash_a = merge(REST, gape(46), legs(10), arm("r", -140, 40, -20), arm("l", -40, 60, -40), flaps(24),
                 {"body": (0, 0, 6), "coil_a@s": (1.2, 1.8, 1.2), "coil_b@s": (1.1, 1.2, 1.1), "eye_r@s": 1.3,
                  "eye_l@s": 1.3})
thrash_b = merge(REST, gape(14), legs(10), arm("r", -40, 60, -40), arm("l", -140, 40, -20), flaps(10),
                 {"body": (0, 0, -6), "coil_a@s": (1.1, 1.2, 1.1), "coil_b@s": (1.2, 1.8, 1.2)})
seq(channel, shake(0.0, 0.9, 0.3, thrash_a, thrash_b) + [(1.2, thrash_a)])

blast = R.anim("blast", 1.5)
clench = merge(REST, gape(-3), legs(46, -8), arms(-66, -6, -60), drop(15), {"coil_a@s": (1.2, 0.3, 1.2),
                                                                             "coil_b@s": (1.2, 0.3, 1.2)})
blow = merge(REST, gape(66), legs(-12), arms(-36, 112, 0), flaps(62), {"body": (-14, 0, 0), "body@p": (0, 7, 0),
                                                                       "coil_a@s": (1.4, 2.8, 1.4),
                                                                       "coil_b@s": (1.4, 2.8, 1.4),
                                                                       "eye_r@s": 1.6, "eye_l@s": 1.6})
seq(blast, [(0.0, thrash_a), (0.6, clench), (0.85, merge(clench, {"body@p": (0, -17, 0)})), (1.0, blow),
            (1.2, merge(blow, gape(52))), (1.5, REST)])

stunned = R.anim("stunned", 2.0, loop="loop")
flat = merge(REST, gape(30), legs(44, 6), arms(-10, 30, -6), flaps(18), drop(12),
             {"body": (4, 0, 7), "coil_a": (20, 0, 40), "coil_b": (-10, 0, -44), "coil_a@s": (1, 1.5, 1),
              "coil_b@s": (1, 1.4, 1), "eye_r@s": (1, 0.3, 1), "eye_l@s": (1, 1.2, 1), "headboard": (-6, 0, -6)})
seq(stunned, [(0.0, flat), (0.5, merge(flat, gape(38), {"body": (4, 0, 2), "coil_a": (0, 0, 24)})),
              (1.0, merge(flat, {"body": (4, 0, -7), "coil_a": (20, 0, -30), "coil_b": (-10, 0, 40),
                                 "eye_r@s": (1, 1.2, 1), "eye_l@s": (1, 0.3, 1)})),
              (1.5, merge(flat, gape(38))), (2.0, flat)])

death = R.anim("death", 2.4, loop="hold")
seq(death, [(0.0, REST),
            (0.4, merge(blow, {"body": (-20, 0, 0)})),
            (1.1, merge(flat, legs(66, 14), drop(17), {"headboard": (-30, 0, -8), "coil_a@p": (-8, 10, 0),
                                                      "coil_b@p": (10, 12, -4)})),
            (1.8, merge(flat, gape(8), legs(84, 26), arms(-4, 46, 4), flaps(56), drop(20),
                        {"headboard": (-84, 0, -12), "headboard@p": (0, -8, 4), "body": (0, 0, 0),
                         "coil_a@p": (-22, -44, 6), "coil_b@p": (24, -46, -12), "coil_a": (80, 0, 40),
                         "coil_b": (-70, 0, -60), "eye_r@s": 0.2, "eye_l@s": 0.2})),
            (2.4, merge(flat, gape(2), legs(86, 30), arms(-2, 56, 6), flaps(68), drop(20),
                        {"headboard": (-90, 0, -14), "headboard@p": (0, -10, 5), "body": (0, 0, 0),
                         "coil_a@p": (-28, -52, 8), "coil_b@p": (30, -52, -16), "coil_a": (90, 0, 50),
                         "coil_b": (-80, 0, -70), "eye_r@s": 0.02, "eye_l@s": 0.02}))])
death.cues.append({"at": 1.8, "name": "crash", "x": 0, "y": 0.5, "z": 1.0})

SHOTS = {"spawn": [0, 1.2, 1.55, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.3, 0.6],
         "flop": [0.9, 1.2, 1.6], "springs": [1.02, 1.2, 1.5], "blanket": [1.02, 1.2, 1.9],
         "pillows": [0.42, 0.6, 0.82], "channel": [0, 0.3], "blast": [0.85, 1.0], "stunned": [0, 1.0],
         "death": [1.1, 1.8, 2.4]}

if __name__ == "__main__":
    done(R, (8, 7, 2), SHOTS, (0, 36, 0), 62, yaw=36, pitch=14)
