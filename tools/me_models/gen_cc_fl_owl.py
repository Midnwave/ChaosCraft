#!/usr/bin/env python3
"""Professor Plumpernickel: a round owl in a mortarboard who sets pop quizzes (cc_fl_owl).

Front is -Z. About 4.5 blocks tall. Times match LectureOwl.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
os.environ["ME_OUT"] = "fluffy/me_attacks"

from me_jail_kit import SIDES, finish, gait, hitbox_and_shadow, new_rig, seq, side_box, wave, bob  # noqa: E402
from gen_cc_fl_kit import blob, circle_stars, dizzy, eye, pulse  # noqa: E402

R = new_rig("cc_fl_owl")

# ---------------------------------------------------------------- body
R.bone("body", (0, 14, 0), "turn")
blob(R, "body", (0, 29, 1), (17, 18, 14), "owl")
blob(R, "body", (0, 26, -8), (13, 14, 8), "owl_cream")
for row, (y, n) in enumerate(((17, 3), (22, 4), (27, 3), (32, 4))):
    for i in range(n):
        x = (i - (n - 1) / 2) * 6
        R.box("body", (x - 2, y, -17.0), (x + 0.2, y + 1.6, -15.6), "owl_dark", rot=("z", -45))
        R.box("body", (x - 0.2, y, -17.05), (x + 2, y + 1.6, -15.65), "owl_dark", rot=("z", 45))
# a professor's bow tie
R.box("body", (-7, 40, -17.4), (-1, 45, -14.4), "red_felt", rot=("z", -22.5))
R.box("body", (1, 40, -17.4), (7, 45, -14.4), "red_felt", rot=("z", 22.5))
R.box("body", (-1.8, 40.4, -17.8), (1.8, 44, -14.6), "rose")
R.bone("tail", (0, 20, 12), "body")
for x, w, mat in ((-8, 5, "owl_dark"), (-2.5, 5, "owl"), (3, 5, "owl_dark")):
    R.box("tail", (x, 8, 11), (x + w, 22, 14), mat, rot=("x", -45), origin=(0, 20, 12))

# ---------------------------------------------------------------- head
R.bone("head", (0, 45, 0), "body")
blob(R, "head", (0, 55, 0), (17.5, 13, 13), "owl")


def disc(bone, x, y, z, r, mat):
    R.box(bone, (x - r, y - r * 0.55, z), (x + r, y + r * 0.55, z + 2), mat)
    R.box(bone, (x - r * 0.55, y - r, z + 0.05), (x + r * 0.55, y + r, z + 2.05), mat)
    R.box(bone, (x - r * 0.83, y - r * 0.83, z + 0.1), (x + r * 0.83, y + r * 0.83, z + 2.1), mat)


R.bone("eyes", (0, 55, -14), "head")
for s, side in SIDES:
    disc("head", 7.6 * s, 55, -14, 8.6, "owl_cream")
    eye(R, "eyes", 7.6 * s, 55, -15.6, w=8, h=9, iris="lamp_amber", down=0.2)
    # round spectacles
    cx = 7.6 * s
    R.box("head", (cx - 3.4, 60.4, -17.6), (cx + 3.4, 61.8, -16.6), "pk_gold")
    R.box("head", (cx - 3.4, 48.2, -17.6), (cx + 3.4, 49.6, -16.6), "pk_gold")
    R.box("head", (cx - 6.6, 51.6, -17.6), (cx - 5.2, 58.4, -16.6), "pk_gold")
    R.box("head", (cx + 5.2, 51.6, -17.6), (cx + 6.6, 58.4, -16.6), "pk_gold")
    for dx, dy, turn in ((-4.6, 4.6, 45), (4.6, 4.6, -45), (-4.6, -4.6, -45), (4.6, -4.6, 45)):
        R.cbox("head", (cx + dx, 55 + dy, -17.1), (4.4, 1.35, 0.9), "pk_gold", rot=("z", turn))
    side_box(R, "head", s, 14, 18.6, 54, 55.4, -17, -8, "pk_gold")
    side_box(R, "head", s, 2.5, 14, 63, 65.8, -15.6, -12, "owl_dark", rot=("z", 22.5 * s))
R.box("head", (-2, 54.4, -17.5), (2, 55.8, -16.6), "pk_gold")
R.box("head", (-2.4, 47.5, -17), (2.4, 52, -13), "orange")
R.box("head", (-1.5, 45, -16.4), (1.5, 48, -13.6), "orange", rot=("x", -22.5))
R.bone("jaw", (0, 47, -13), "head")
R.box("jaw", (-1.8, 44, -15.4), (1.8, 46.4, -12.4), "ham_dark")
for s, side in SIDES:
    name = "tuft_" + side
    R.bone(name, (11 * s, 65, 0), "head", rotation=(0, 0, -30 * s))
    side_box(R, name, s, 8, 14, 64, 72, -3, 3, "owl_dark")
    side_box(R, name, s, 9, 12.6, 71, 76, -2, 2, "owl")

R.bone("cap", (0, 67, 1), "head")
R.box("cap", (-9, 65.5, -7), (9, 70.5, 9), "black_felt")
R.box("cap", (-11.5, 70.4, -10.5), (11.5, 72, 12.5), "black_felt", rot=("y", 45))
R.box("cap", (-2, 71.8, -1), (2, 73.2, 3), "pk_gold")
R.bone("tassel", (0, 72.6, 1), "cap")
R.box("tassel", (1, 72, 0.3), (14, 73, 1.7), "pk_gold")
R.box("tassel", (13, 62, 0.2), (14.4, 73, 1.8), "pk_gold")
R.box("tassel", (11.8, 57, -1), (15.6, 62.5, 3), "goldstar")

# ---------------------------------------------------------------- wings
for s, side in SIDES:
    wing, tip = "wing_" + side, "wingtip_" + side
    R.bone(wing, (16 * s, 39, 1), "body")
    side_box(R, wing, s, 15.6, 21, 30, 43, -8, 9, "owl_dark")
    side_box(R, wing, s, 16.6, 21.8, 23, 33, -9, 10, "owl")
    R.bone(tip, (19 * s, 25, 1), wing)
    for i, (z, length) in enumerate(((-8, 12), (-3, 15), (2, 17), (7, 14))):
        side_box(R, tip, s, 17 + i * 0.06, 20.6 + i * 0.06, 25 - length, 26, z, z + 4.6,
                 "owl_dark" if i % 2 else "owl")
        side_box(R, tip, s, 17.4, 20.2, 23 - length, 25 - length, z + 0.8, z + 3.8, "owl_cream")

# the pointer it lectures with, held in its right wing
R.bone("pointer", (19.5, 16, 0), "wingtip_r")
R.box("pointer", (18.8, 15, -30), (20.4, 16.6, 4), "wood")
R.box("pointer", (18.4, 14.6, -33), (20.8, 17, -29.6), "lamp_white")

# ---------------------------------------------------------------- legs
for s, side in SIDES:
    leg = "leg_" + side
    R.bone(leg, (7 * s, 14, 1), "turn")
    side_box(R, leg, s, 4, 10, 3, 15, -2, 5, "owl_cream")
    for x in (2.6, 6, 9.4):
        side_box(R, leg, s, x, x + 2.4, 0, 3, -11, 3, "orange")
        side_box(R, leg, s, x + 0.4, x + 2, 0, 1.6, -13.6, -11, "claw")
    side_box(R, leg, s, 6, 8.4, 0, 2.6, 3, 10, "orange")

dizzy(R, 80, radius=17)
hitbox_and_shadow(R, 36, 68, 52, 44)

# ---------------------------------------------------------------- animations
SPREAD = {"wing_r": (0, 0, 98), "wing_l": (0, 0, -98), "wingtip_r": (0, 0, 8), "wingtip_l": (0, 0, -8)}
FOLD = {"wing_r": (0, 0, 6), "wing_l": (0, 0, -6)}

idle = R.anim("idle", 3.0, loop="loop", override=False)
pulse(idle, "body", (0.015, 0.025, 0.015), rate=1)
wave(idle, "head", (2, 16, 4), rate=1, phase=0.1)
wave(idle, "tuft_r", (0, 0, 6), rate=3)
wave(idle, "tuft_l", (0, 0, -6), rate=3, phase=0.1)
wave(idle, "wing_r", (0, 0, 4), rate=1, base=(0, 0, 4))
wave(idle, "wing_l", (0, 0, -4), rate=1, base=(0, 0, -4))
wave(idle, "tassel", (6, 0, 10), rate=2)
seq(idle, [(0.0, {"eyes@s": 1}), (1.9, {"eyes@s": 1}), (2.0, {"eyes@s": (1, 0.08, 1)}),
           (2.12, {"eyes@s": 1}), (3.0, {"eyes@s": 1})], "linear")

walk = R.anim("walk", 1.0, loop="loop", override=False)
gait(walk, [("leg_r", None, 0.0), ("leg_l", None, 0.5)], swing=28)
wave(walk, "body", (3, 0, 8), rate=1, base=(4, 0, 0))
bob(walk, "body", 1.6, rate=2)
wave(walk, "head", (3, 4, -6), rate=1)
wave(walk, "wing_r", (10, 0, 6), rate=2, base=(0, 0, 10))
wave(walk, "wing_l", (10, 0, -6), rate=2, base=(0, 0, -10))
wave(walk, "tassel", (10, 0, 18), rate=1)

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, dict(SPREAD, **{"turn@p": (0, 62, 0), "leg_r": (-30, 0, 0), "leg_l": (-30, 0, 0)})),
    (0.35, {"turn@p": (0, 46, 0), "wing_r": (0, 0, 140), "wing_l": (0, 0, -140), "leg_r": (-24, 0, 0),
            "leg_l": (-24, 0, 0)}),
    (0.6, {"turn@p": (0, 34, 0), "wing_r": (0, 0, 50), "wing_l": (0, 0, -50), "leg_r": (-18, 0, 0),
           "leg_l": (-18, 0, 0)}),
    (0.9, {"turn@p": (0, 18, 0), "wing_r": (0, 0, 130), "wing_l": (0, 0, -130), "leg_r": (-10, 0, 0),
           "leg_l": (-10, 0, 0)}),
    (1.3, {"turn@p": (0, 0, 0), "wing_r": (0, 0, 60), "wing_l": (0, 0, -60), "body@s": (1.12, 0.86, 1.12),
           "head@p": (0, -3, 0)}),
    (1.65, {"body@s": (0.96, 1.06, 0.96), "wing_r": (0, 0, 20), "wing_l": (0, 0, -20), "head": (-12, 0, 0),
            "tassel": (0, 0, 30)}),
    (2.4, dict(FOLD)),
])


def hoot(at):
    return [(at - 0.34, {"head": (-22, 0, 0), "body@s": (1.1, 1.06, 1.1), "jaw": (0, 0, 0), "wing_r": (0, 0, 22),
                         "wing_l": (0, 0, -22), "tuft_r": (0, 0, 14), "tuft_l": (0, 0, -14)}),
            (at - 0.08, {"head": (-26, 0, 0), "body@s": (1.14, 1.08, 1.14), "wing_r": (0, 0, 30),
                         "wing_l": (0, 0, -30), "tuft_r": (0, 0, 16), "tuft_l": (0, 0, -16)}),
            (at + 0.04, {"head": (20, 0, 0), "jaw": (38, 0, 0), "body@s": (0.94, 0.96, 0.94), "body": (10, 0, 0),
                         "wing_r": (0, 0, 70), "wing_l": (0, 0, -70), "eyes@s": 1.2}),
            (at + 0.34, {"head": (10, 0, 0), "jaw": (20, 0, 0), "wing_r": (0, 0, 40), "wing_l": (0, 0, -40)})]


call = R.anim("hoot", 3.5)
seq(call, [(0.0, {})] + hoot(1.2) + hoot(2.3) + [(3.5, {})])
call.cues.append({"at": 1.2, "name": "hoot", "x": 0, "y": 3, "z": 1})

swoop = R.anim("swoop", 3.2)
glide = dict(SPREAD, **{"body": (64, 0, 0), "body@p": (0, 6, 0), "head": (-52, 0, 0), "turn@p": (0, 8, 0),
                        "leg_r": (52, 0, 0), "leg_l": (52, 0, 0), "tail": (-30, 0, 0)})
seq(swoop, [
    (0.0, {}),
    (0.55, {"body": (-12, 0, 0), "body@p": (0, -5, 0), "body@s": (1.08, 0.9, 1.08), "wing_r": (30, 0, 55),
            "wing_l": (30, 0, -55), "head": (14, 0, 0)}),
    (0.95, {"body": (26, 0, 0), "turn@p": (0, 20, 0), "wing_r": (0, 0, 150), "wing_l": (0, 0, -150),
            "head": (-20, 0, 0), "leg_r": (20, 0, 0), "leg_l": (20, 0, 0)}),
    (1.2, glide),
    (1.6, dict(glide, **{"wing_r": (0, 0, 84), "wing_l": (0, 0, -84), "turn@p": (0, 5, 0)})),
    (2.0, glide),
    (2.35, {"body": (-14, 0, 0), "wing_r": (-30, 0, 120), "wing_l": (-30, 0, -120), "turn@p": (0, 12, 0),
            "leg_r": (-34, 0, 0), "leg_l": (-34, 0, 0), "head": (6, 0, 0)}),
    (2.7, {"body@s": (1.1, 0.88, 1.1), "wing_r": (0, 0, 30), "wing_l": (0, 0, -30), "head": (10, 0, 0)}),
    (3.2, dict(FOLD)),
])

glare = R.anim("glare", 3.2)
wide = {"eyes@s": (1.4, 1.4, 1.6), "tuft_r": (0, 0, 24), "tuft_l": (0, 0, -24), "wing_r": (0, 0, 72),
        "wing_l": (0, 0, -72), "body": (-8, 0, 0), "body@s": (1.08, 1.06, 1.08), "head": (6, 0, 0),
        "cap@p": (0, 5, 0)}
seq(glare, [
    (0.0, {}),
    (0.5, {"body@s": (1.04, 0.92, 1.04), "head": (16, 0, 0), "eyes@s": (1, 0.4, 1)}),
    (1.1, {"body@s": (1.06, 1.02, 1.06), "eyes@s": (1, 0.3, 1), "wing_r": (0, 0, 24), "wing_l": (0, 0, -24)}),
    (1.45, {"body@s": (1.06, 1.04, 1.06), "eyes@s": (1.1, 0.2, 1), "tuft_r": (0, 0, 16), "tuft_l": (0, 0, -16),
            "wing_r": (0, 0, 40), "wing_l": (0, 0, -40)}),
    (1.6, wide),
    (1.9, dict(wide, **{"head": (6, 0, 8)})),
    (2.2, dict(wide, **{"eyes@s": 1.2, "head": (6, 0, -8)})),
    (3.2, dict(FOLD)),
])
glare.cues.append({"at": 1.6, "name": "flash", "x": 0, "y": 3.4, "z": 1})

channel = R.anim("channel", 1.2, loop="loop")
lecture = {"wing_r": (-78, 0, 30), "wingtip_r": (-22, 0, 0), "wing_l": (0, 0, -24), "body": (4, 0, 0)}
seq(channel, [
    (0.0, dict(lecture, **{"head": (4, -10, 6), "pointer": (0, 24, 0), "jaw": (6, 0, 0)})),
    (0.3, dict(lecture, **{"head": (-8, 0, 0), "pointer": (-22, 0, 0), "jaw": (26, 0, 0), "wing_l": (0, 0, -50)})),
    (0.6, dict(lecture, **{"head": (4, 10, -6), "pointer": (0, -24, 0), "jaw": (6, 0, 0)})),
    (0.9, dict(lecture, **{"head": (10, 0, 0), "pointer": (22, 0, 0), "jaw": (26, 0, 0), "wing_l": (0, 0, -50)})),
    (1.2, dict(lecture, **{"head": (4, -10, 6), "pointer": (0, 24, 0), "jaw": (6, 0, 0)})),
])

blast = R.anim("blast", 1.6)
seq(blast, [
    (0.0, dict(lecture)),
    (0.6, {"wing_r": (0, 0, 165), "wing_l": (0, 0, -165), "body": (-18, 0, 0), "head": (-26, 0, 0),
           "jaw": (44, 0, 0), "turn@p": (0, 8, 0), "body@s": (1.12, 1.14, 1.12), "eyes@s": 1.4}),
    (1.0, {"wing_r": (-40, 0, 40), "wing_l": (-40, 0, -40), "body": (24, 0, 0), "head": (16, 0, 0),
           "jaw": (40, 0, 0), "body@s": (1.2, 0.84, 1.2), "cap@p": (0, 8, 0), "eyes@s": 1.4}),
    (1.6, dict(FOLD)),
])
blast.cues.append({"at": 1.0, "name": "clang", "x": 0, "y": 0, "z": 0})

stunned = R.anim("stunned", 1.6, loop="loop")
base = {"wing_r": (0, 0, 34), "wing_l": (0, 0, -34), "body@s": (1.06, 0.9, 1.06), "eyes@s": (1, 0.32, 1),
        "cap": (0, 0, 24), "cap@p": (-4, -1, 0), "tuft_r": (0, 0, -20), "tuft_l": (0, 0, 20), "jaw": (20, 0, 0)}
seq(stunned, [
    (0.0, dict(base, **{"head": (12, 0, 14), "body": (6, 0, 7)})),
    (0.4, dict(base, **{"head": (18, 14, 0), "body": (10, 0, 0)})),
    (0.8, dict(base, **{"head": (12, 0, -14), "body": (6, 0, -7)})),
    (1.2, dict(base, **{"head": (6, -14, 0), "body": (2, 0, 0)})),
    (1.6, dict(base, **{"head": (12, 0, 14), "body": (6, 0, 7)})),
])
circle_stars(stunned)

death = R.anim("death", 2.4, loop="hold")
asleep = {"body@p": (0, -7, 0), "body@s": (1.1, 0.86, 1.1), "head": (24, 0, 16), "eyes@s": (1, 0.06, 1),
          "cap": (26, 0, 0), "cap@p": (0, -3, -4), "wing_r": (0, 0, 52), "wing_l": (0, 0, -52),
          "leg_r": (-74, 16, 0), "leg_l": (-74, -16, 0), "tuft_r": (0, 0, -26), "tuft_l": (0, 0, 26)}
seq(death, [
    (0.0, {}),
    (0.4, {"head": (-18, 0, 0), "wing_r": (0, 0, 80), "wing_l": (0, 0, -80), "eyes@s": 1.2, "turn@p": (0, 6, 0)}),
    (0.9, {"head": (10, 0, -10), "eyes@s": (1, 0.35, 1), "body": (0, 0, 8), "wing_r": (0, 0, 40),
           "wing_l": (0, 0, -40)}),
    (1.6, asleep),
    (2.0, dict(asleep, **{"body@s": (1.13, 0.84, 1.13)})),
    (2.4, asleep),
])

R.hide_unused(("dizzy",))

SHOTS = {"spawn": [0, 0.6, 1.3, 2.4], "idle": [0, 0.75, 1.5, 2.0], "walk": [0, 0.25, 0.5, 0.75],
         "hoot": [0.86, 1.12, 1.24, 1.54], "swoop": [0.55, 0.95, 1.2, 1.6, 2.35], "glare": [0.5, 1.45, 1.6, 2.2],
         "channel": [0, 0.3, 0.6, 0.9], "blast": [0.6, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.4, 0.9, 1.6, 2.4]}

if __name__ == "__main__":
    finish(R, (6, 6, 2), SHOTS, (0, 38, 0), 48, yaw=32, pitch=14)
