#!/usr/bin/env python3
"""Scribbles, the Pencil Porcupine: the class pet whose quills are pencils (cc_tu_pencil_porcupine).

Front is -Z. About 3 blocks tall. Times match ScribblesPorcupine.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "tutorial"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import SIDES, TAU, finish, gait, hitbox_and_shadow, new_rig, octa, seq, wave, bob  # noqa: E402
import gen_cc_tu_kit as tu  # noqa: E402

R = new_rig("cc_tu_pencil_porcupine")

# ---------------------------------------------------------------- body
R.bone("body", (0, 16, 4), "turn")
tu.blob(R, "body", (0, 22, 4), (14.5, 13, 18), "fur_brown")
tu.blob(R, "body", (0, 16.5, -3), (11.5, 8.5, 12.5), "fur_tan")
R.box("body", (-12, 14, 14), (12, 27, 23), "fur_brown")

# ---------------------------------------------------------------- head with spectacles
R.bone("head", (0, 20, -11), "body")
tu.blob(R, "head", (0, 21, -18), (10, 9.5, 8.5), "fur_tan", pinch=0.75)
R.box("head", (-10.4, 26, -24), (10.4, 31, -12), "fur_brown")          # tuft of hair over the brow
R.box("head", (-4, 30, -22), (4, 34, -18), "fur_brown", rot=("x", -22.5))
R.box("head", (-6, 12.5, -31), (6, 20, -25), "fur_tan")                # muzzle
R.box("head", (-3, 17.8, -33.4), (3, 22, -30.6), "nose")
R.box("head", (-1.6, 20.4, -33.8), (-0.4, 21.4, -33.2), "white")
R.box("head", (-3.6, 13.6, -31.5), (3.6, 14.8, -30.9), "mouth")
R.box("head", (-2.2, 11.4, -31.2), (-0.2, 13.8, -30.4), "eye_white")   # two big front teeth
R.box("head", (0.2, 11.4, -31.2), (2.2, 13.8, -30.4), "eye_white")
for s, side in SIDES:
    tu.eye(R, "head", 5.2 * s, 24.2, -28, w=5.4, h=6.2, look=-0.5 * s)
    cx = 5.4 * s
    for x0, y0, x1, y1 in ((-3.8, 3.4, 3.8, 4.4), (-3.8, -4.4, 3.8, -3.4), (-3.8, -3.4, -2.8, 3.4),
                           (2.8, -3.4, 3.8, 3.4)):
        R.box("head", (cx + x0, 24.2 + y0, -29.8), (cx + x1, 24.2 + y1, -29.0), "gold")
    R.box("head", (9.0 * s - 0.5, 24, -29.4), (9.0 * s + 0.5, 25, -18), "gold")
    R.bone("ear_" + side, (8 * s, 28, -15), "head")
    R.box("ear_" + side, (8 * s - 3, 27, -17), (8 * s + 3, 34, -13), "fur_brown")
    R.box("ear_" + side, (8 * s - 1.6, 28.4, -17.6), (8 * s + 1.6, 32.4, -16.6), "pink")
R.box("head", (-1.8, 23.8, -29.6), (1.8, 25, -28.8), "gold")           # bridge
# bow tie
R.bone("bow", (0, 12, -22), "body")
R.box("bow", (-1.6, 10.2, -24.4), (1.6, 13.6, -21.8), "red")
for s, side in SIDES:
    R.box("bow", (1.4 * s, 9.4, -23.8), (5.6 * s, 14.4, -22.4), "red")
    R.box("bow", (5.4 * s, 8.8, -23.6), (7 * s, 15, -22.6), "red")

# ---------------------------------------------------------------- legs
for name, x, z in (("fr", 9.5, -6), ("fl", -9.5, -6), ("br", 10.5, 15), ("bl", -10.5, 15)):
    leg = "leg_" + name
    R.bone(leg, (x, 14, z), "turn")
    R.box(leg, (x - 4.2, 4, z - 4.2), (x + 4.2, 17, z + 4.2), "fur_brown")
    R.box(leg, (x - 4.8, 0, z - 6.2), (x + 4.8, 4.6, z + 4.6), "fur_tan")
    for k in (-3, 0, 3):
        R.box(leg, (x + k - 0.7, 0, z - 7.8), (x + k + 0.7, 1.6, z - 6), "graphite")


# ---------------------------------------------------------------- quills: a back full of pencils
def pencil(name, parent, base, lean, tilt, length, colour):
    bx, by, bz = base
    R.bone(name, base, parent, rotation=(lean, 0, tilt))
    R.box(name, (bx - 1.7, by - 4, bz - 1.7), (bx + 1.7, by + length - 6, bz + 1.7), colour)
    R.box(name, (bx - 1.4, by + length - 6, bz - 1.4), (bx + 1.4, by + length - 3, bz + 1.4), "pencil_wood")
    R.box(name, (bx - 0.85, by + length - 3, bz - 0.85), (bx + 0.85, by + length - 1.2, bz + 0.85), "pencil_wood")
    R.box(name, (bx - 0.55, by + length - 1.2, bz - 0.55), (bx + 0.55, by + length + 0.6, bz + 0.55), "graphite")


COLOURS = ["yellow", "yellow", "red", "yellow", "blue", "yellow", "leaf", "yellow", "purple", "yellow", "orange"]
for g in ("quills_a", "quills_b", "quills_c"):
    R.bone(g, (0, 22, 4), "body")
n = 0
for row, (z, lean, xs, length, group) in enumerate((
        (-8, 6, (-7, 0, 7), 13, "quills_a"),
        (-2, 20, (-11, -4, 4, 11), 15, "quills_a"),
        (5, 36, (-13, -6.5, 0, 6.5, 13), 16, "quills_b"),
        (12, 52, (-11, -4, 4, 11), 17, "quills_b"),
        (17, 68, (-9, -3, 3, 9), 16, "quills_c"),
        (20, 84, (-7, 0, 7), 15, "quills_c"))):
    for k, x in enumerate(xs):
        y = 22 + 11.5 * math.sqrt(max(0.05, 1 - (x / 16.0) ** 2)) - (5 if row >= 5 else 2 if row == 4 else 0)
        pencil("quill_%d" % n, group, (x, y, z), lean + (k % 2) * 7, -x * 2.6, length - (k % 2) * 2,
               COLOURS[(n * 3 + row) % len(COLOURS)])
        n += 1

# ---------------------------------------------------------------- tail: one enormous pencil, eraser end out
R.bone("tail", (0, 21, 20), "body")
octa(R, "tail", (0, 21, 33), 3.8, 13, "yellow", axis="z")
octa(R, "tail", (0, 21, 47.5), 4.2, 2, "iron", axis="z")
for z in (46, 49):
    octa(R, "tail", (0, 21, z), 4.6, 0.6, "gold", axis="z")
octa(R, "tail", (0, 21, 52.5), 4.6, 3.2, "pink", axis="z")

tu.dizzy(R, 46, 13, -12)
hitbox_and_shadow(R, 34, 42, 28, 42)

# ---------------------------------------------------------------- animations
idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "body", 0.7)
wave(idle, "head", (3, 5, 0), phase=0.15)
wave(idle, "quills_a", (3, 0, 0), rate=2)
wave(idle, "quills_b", (4, 0, 0), rate=2, phase=0.2)
wave(idle, "quills_c", (5, 0, 0), rate=2, phase=0.4)
wave(idle, "tail", (3, 9, 0))
wave(idle, "ear_r", (0, 0, 9), rate=2)
wave(idle, "ear_l", (0, 0, -9), rate=2)
wave(idle, "bow", (0, 0, 4), rate=1)

walk = R.anim("walk", 1.0, loop="loop", override=False)
gait(walk, [("leg_fr", None, 0.0), ("leg_bl", None, 0.0), ("leg_fl", None, 0.5), ("leg_br", None, 0.5)], swing=30)
bob(walk, "body", 1.5, rate=2)
wave(walk, "body", (0, 0, 4), rate=1)
wave(walk, "head", (4, 6, 0), rate=2)
wave(walk, "quills_b", (7, 0, 0), rate=2, phase=0.25)
wave(walk, "quills_c", (9, 0, 0), rate=2, phase=0.45)
wave(walk, "tail", (0, 18, 0))

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, {"body@p": (0, -22, 0), "head": (55, 0, 0), "head@p": (0, -6, 4), "quills_a": (60, 0, 0),
           "quills_b": (45, 0, 0), "quills_c": (20, 0, 0), "leg_fr@s": 0.2, "leg_fl@s": 0.2, "leg_br@s": 0.2,
           "leg_bl@s": 0.2, "tail": (-30, 0, 0)}),
    (0.7, {"body@p": (0, -10, 0), "head": (48, 0, 0), "head@p": (0, -4, 3), "quills_a": (50, 0, 0),
           "quills_b": (38, 0, 0), "quills_c": (18, 0, 0), "body": (0, 0, 8)}),
    (1.2, {"body@p": (0, 8, 0), "head": (-16, 0, 0), "quills_a@s": 1.3, "quills_b@s": 1.3, "quills_c@s": 1.3,
           "tail": (24, 0, 0), "body": (-8, 0, -6)}),
    (1.6, {"body@p": (0, -3, 0), "head": (8, 0, 0), "quills_a@s": 0.92, "quills_b@s": 0.92, "quills_c@s": 0.92,
           "body": (4, 0, 3)}),
    (2.0, {"head": (-4, 14, 0)}),
    (2.4, {}),
])

scatter = R.anim("scatter", 2.6)
seq(scatter, [
    (0.0, {}),
    (0.45, {"body": (14, 0, 0), "body@p": (0, -3, 0), "head": (22, 0, 0), "quills_b": (14, 0, 0),
            "quills_c": (20, 0, 0), "tail": (-14, 0, 0)}),
    (0.65, {"body": (14, 0, 9), "body@p": (0, -3, 0), "head": (20, 12, 0), "quills_a@s": 1.1, "quills_b@s": 1.1,
            "quills_c@s": 1.1}),
    (0.85, {"body": (14, 0, -9), "body@p": (0, -3, 0), "head": (20, -12, 0), "quills_a@s": 1.15,
            "quills_b@s": 1.15, "quills_c@s": 1.15}),
    (1.05, {"body": (16, 0, 8), "body@p": (0, -4, 0), "head": (24, 8, 0), "quills_a@s": 1.2, "quills_b@s": 1.2,
            "quills_c@s": 1.2, "tail": (-20, 0, 0)}),
    (1.3, {"body": (-24, 0, 0), "body@p": (0, 6, 0), "head": (-22, 0, 0), "quills_a@s": 0.55, "quills_b@s": 0.55,
           "quills_c@s": 0.55, "quills_a": (-30, 0, 0), "quills_b": (-22, 0, 0), "tail": (30, 0, 0),
           "leg_fr": (-40, 0, 0), "leg_fl": (-40, 0, 0)}),
    (1.9, {"body": (-6, 0, 0), "head": (-10, 0, 0), "quills_a@s": 0.55, "quills_b@s": 0.55, "quills_c@s": 0.55}),
    (2.2, {"quills_a@s": 1.15, "quills_b@s": 1.15, "quills_c@s": 1.15, "head": (4, 0, 0)}),
    (2.6, {}),
])

shake = R.anim("shake", 2.6)
up = {"body": (-22, 0, 0), "body@p": (0, 5, 0), "head": (-14, 0, 0), "leg_fr": (-55, 0, 0), "leg_fl": (-55, 0, 0),
      "quills_a@s": 1.2, "quills_b@s": 1.25, "quills_c@s": 1.3, "tail": (26, 0, 0)}
down = {"body": (10, 0, 0), "body@p": (0, -4, 0), "head": (14, 0, 0), "leg_fr": (8, 0, 0), "leg_fl": (8, 0, 0),
        "quills_a@s": 0.8, "quills_b@s": 0.75, "quills_c@s": 0.7, "tail": (-8, 0, 0)}
seq(shake, [(0.0, {}), (0.4, {"body": (8, 0, 0), "head": (16, 0, 0)}), (0.95, up), (1.2, down),
            (1.45, {"body": (0, 0, 0), "quills_a@s": 1.0, "quills_b@s": 1.0, "quills_c@s": 1.0}), (1.75, up),
            (2.0, down), (2.6, {})])

swipe = R.anim("swipe", 2.4)
seq(swipe, [
    (0.0, {}),
    (0.5, {"tail": (15, 0, 0), "head": (10, 14, 0), "body": (6, 0, 0)}),
    (1.0, {"tail": (17, 0, 0), "head": (16, 22, 0), "body": (8, 0, 6), "quills_b@s": 1.2, "quills_c@s": 1.3}),
    (1.2, {"tail": (15, 0, 0), "head": (10, 0, 0), "body": (6, 0, 0), "quills_c@s": 1.3}),
    (1.8, {"tail": (15, 0, 0), "head": (10, -10, 0), "body": (6, 0, -5), "quills_c@s": 1.2}),
    (2.1, {"tail": (8, 0, 0)}),
    (2.4, {}),
])
# one full turn, so the great pencil goes right round at head height
for t, a in ((0.0, 0), (0.7, -14), (1.0, -26), (1.2, 0)):
    swipe.key("turn", "rotation", t, (0, a, 0), "linear")
for i in range(1, 13):
    swipe.key("turn", "rotation", 1.2 + 0.05 * i, (0, 30 * i, 0), "linear")
swipe.key("turn", "rotation", 2.39, (0, 360, 0), "linear")
swipe.key("turn", "rotation", 2.4, (0, 0, 0), "linear")

# aiming a pencil: nose down, rump up, every quill swung forward
ready = {"body": (20, 0, 0), "body@p": (0, -3, 0), "head": (6, 0, 0), "leg_fr": (-26, 0, 0), "leg_fl": (-26, 0, 0),
         "quills_a": (-46, 0, 0), "quills_b": (-52, 0, 0), "quills_c": (-58, 0, 0), "tail": (34, 0, 0)}
aim = R.anim("aim", 2.2, loop="hold")
seq(aim, [
    (0.0, {}),
    (0.5, {k: tuple(v * 0.6 for v in val) if not k.endswith("@s") else val for k, val in ready.items()}),
    (1.2, ready),
    (1.5, dict(ready, **{"body": (20, 0, 4), "quills_b@s": 1.12})),
    (1.8, dict(ready, **{"body": (20, 0, -4), "quills_b@s": 1.2})),
    (2.2, dict(ready, **{"quills_a@s": 1.2, "quills_b@s": 1.2, "quills_c@s": 1.2})),
])

fire = R.anim("fire", 1.0)
seq(fire, [
    (0.0, dict(ready, **{"quills_a@s": 1.2, "quills_b@s": 1.2, "quills_c@s": 1.2})),
    (0.1, dict(ready, **{"body": (-10, 0, 0), "body@p": (0, 1, 7), "quills_a@s": 0.55, "quills_b@s": 0.55,
                         "quills_c@s": 0.6})),
    (0.45, {"body": (-6, 0, 0), "body@p": (0, 0, 4), "quills_a@s": 0.55, "quills_b@s": 0.55, "head": (-8, 0, 0)}),
    (1.0, {}),
])

channel = R.anim("channel", 1.2, loop="loop")
seq(channel, [
    (0.0, {"head": (14, -14, 0), "body": (6, 0, 0)}),
    (0.3, {"head": (20, 0, 0), "body": (8, 0, 0), "body@p": (0, -2, 0), "leg_fr": (-34, 0, 0), "quills_b@s": 1.1,
           "tail": (10, 20, 0)}),
    (0.6, {"head": (14, 14, 0), "body": (6, 0, 0), "leg_fr": (14, 0, 0)}),
    (0.9, {"head": (20, 0, 0), "body": (8, 0, 0), "body@p": (0, -2, 0), "leg_fl": (-34, 0, 0), "quills_b@s": 1.1,
           "tail": (10, -20, 0)}),
    (1.2, {"head": (14, -14, 0), "body": (6, 0, 0)}),
])

blast = R.anim("blast", 1.6)
seq(blast, [
    (0.0, {}),
    (0.5, {"body": (16, 0, 0), "body@p": (0, -5, 0), "head": (34, 0, 0), "quills_a@s": 0.7, "quills_b@s": 0.7,
           "quills_c@s": 0.7}),
    (0.9, {"body": (18, 0, 0), "body@p": (0, -6, 0), "head": (38, 0, 0), "quills_a@s": 0.65, "quills_b@s": 0.65,
           "quills_c@s": 0.65, "tail": (-20, 0, 0)}),
    (1.05, {"body": (-20, 0, 0), "body@p": (0, 8, 0), "head": (-24, 0, 0), "quills_a@s": 1.7, "quills_b@s": 1.7,
            "quills_c@s": 1.7, "tail": (44, 0, 0), "leg_fr": (-30, 0, 20), "leg_fl": (-30, 0, -20),
            "leg_br": (30, 0, 20), "leg_bl": (30, 0, -20)}),
    (1.6, {}),
])

stunned = R.anim("stunned", 1.6, loop="loop")
base = {"body": (6, 0, 6), "body@p": (0, -6, 0), "head": (22, 0, 12), "leg_fr": (-50, 0, 18),
        "leg_fl": (-50, 0, -18), "leg_br": (50, 0, 18), "leg_bl": (50, 0, -18), "quills_a@s": 0.9,
        "quills_b@s": 0.85, "quills_c@s": 0.85, "ear_r": (0, 0, -30), "ear_l": (0, 0, 30), "tail": (-14, 0, 0)}
seq(stunned, [
    (0.0, base),
    (0.4, dict(base, **{"head": (26, 14, 4), "body": (6, 0, -2)})),
    (0.8, dict(base, **{"head": (20, 0, -12), "body": (6, 0, -6)})),
    (1.2, dict(base, **{"head": (26, -14, -4), "body": (6, 0, 2)})),
    (1.6, base),
])
tu.circle_stars(stunned)

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, {}),
    (0.35, {"body": (-30, 0, 0), "body@p": (0, 9, 0), "head": (-30, 0, 0), "quills_a@s": 1.4, "quills_b@s": 1.4,
            "quills_c@s": 1.4, "tail": (40, 0, 0), "leg_fr": (-50, 0, 0), "leg_fl": (-50, 0, 0)}),
    (0.8, {"turn": (0, 0, -36), "turn@p": (8, 5, 0), "body": (0, 0, -6), "head": (10, 0, 0)}),
    (1.3, {"turn": (0, 0, -88), "turn@p": (20, 15, 0), "head": (16, 0, 20), "leg_fr": (-30, 0, 24),
           "leg_fl": (-30, 0, -24), "leg_br": (30, 0, 24), "leg_bl": (30, 0, -24), "quills_a@s": 0.85,
           "quills_b@s": 0.85, "quills_c@s": 0.85}),
    (1.6, {"turn": (0, 0, -76), "turn@p": (18, 13, 0), "head": (16, 0, 14), "leg_fr": (-44, 0, 12),
           "leg_fl": (-44, 0, -12), "quills_a@s": 0.85, "quills_b@s": 0.85, "quills_c@s": 0.85}),
    (2.2, {"turn": (0, 0, -82), "turn@p": (19, 14, 0), "head": (20, 0, 18), "leg_fr": (-24, 0, 22),
           "leg_fl": (-52, 0, -18), "leg_br": (38, 0, 16), "leg_bl": (22, 0, -28), "quills_a@s": 0.8,
           "quills_b@s": 0.8, "quills_c@s": 0.8, "tail": (-20, 0, 0)}),
])

R.hide_unused(("dizzy",))

SHOTS = {"spawn": [0, 0.7, 1.2, 1.6, 2.4], "idle": [0, 0.6, 1.2, 1.8], "walk": [0, 0.25, 0.5, 0.75],
         "scatter": [0.45, 0.85, 1.3, 1.9], "shake": [0.95, 1.2, 1.75, 2.0], "swipe": [0.5, 1.0, 1.35, 1.5, 1.65],
         "aim": [0.5, 1.2, 2.2], "fire": [0.0, 0.1, 0.45], "channel": [0, 0.3, 0.6], "blast": [0.9, 1.05],
         "stunned": [0, 0.4, 1.2], "death": [0.35, 0.8, 1.3, 2.2]}

if __name__ == "__main__":
    finish(R, (6, 5, 1.5), SHOTS, (0, 24, 4), 40, yaw=48, pitch=16)
