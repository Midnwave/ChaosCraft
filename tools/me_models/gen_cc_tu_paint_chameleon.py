#!/usr/bin/env python3
"""Doodle, the Paint Chameleon: it has been in the art cupboard again (cc_tu_paint_chameleon).

Front is -Z. About 3.5 blocks tall and 5 long. Times match DoodleChameleon.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "tutorial"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import SIDES, TAU, finish, gait, hitbox_and_shadow, new_rig, octa, seq, wave, bob  # noqa: E402
import gen_cc_tu_kit as tu  # noqa: E402

R = new_rig("cc_tu_paint_chameleon")

# ---------------------------------------------------------------- body: tall and narrow, paint all over
R.bone("body", (0, 20, 2), "turn")
tu.blob(R, "body", (0, 26, 2), (10.5, 13, 17), "cham", pinch=0.72)
tu.blob(R, "body", (0, 19.5, 0), (8.5, 7.5, 13.5), "cham_belly", pinch=0.7)
for k, (z, h) in enumerate(((-10, 4), (-4.5, 6), (1, 7), (6.5, 6), (12, 4.5))):    # ridge along the back
    y = 37.6 if -6 < z < 8 else 35.6
    R.box("body", (-1.4, y, z - 2), (1.4, y + h * 0.55, z + 2), "cham_dark")
    R.box("body", (-1.0, y + h * 0.55 - 0.3, z - 1.1), (1.0, y + h * 0.8, z + 1.1), ("red", "yellow", "blue",
          "purple", "orange")[k])

# ---------------------------------------------------------------- head, casque, turret eyes, beret
R.bone("head", (0, 31, -13), "body")
R.box("head", (-9, 25, -28), (9, 41, -12), "cham")
R.box("head", (-7.5, 26, -36), (7.5, 36, -27), "cham")
R.box("head", (-5.5, 31, -40), (5.5, 36.6, -35), "cham")
R.box("head", (-2.4, 34.6, -41.4), (2.4, 37.6, -39), "cham_dark")          # nose bump
for s, side in SIDES:
    R.box("head", (2.4 * s, 34, -40.6), (3.8 * s, 35.4, -39.8), "black")
R.box("head", (-6, 40.5, -24), (6, 45, -12), "cham")                       # the casque at the back
R.box("head", (-4, 44.5, -19), (4, 49, -9), "cham_dark")
R.box("head", (-2.4, 48.5, -14), (2.4, 52, -7), "cham_dark")
for s, side in SIDES:
    eye = "eye_" + side
    R.bone(eye, (9 * s, 36, -23), "head")
    cx = 9 * s
    octa(R, eye, (cx + 2.4 * s, 36, -23), 7.0, 2.6, "cham", axis="x")
    octa(R, eye, (cx + 5.6 * s, 36, -23), 5.4, 1.0, "cham_dark", axis="x")
    octa(R, eye, (cx + 7.0 * s, 36, -23.4), 3.8, 0.8, "eye_white", axis="x")
    R.box(eye, (cx + 7.4 * s, 33.8, -26), (cx + 8.6 * s, 38.2, -21.6), "pupil")
    R.box(eye, (cx + 8.4 * s, 36.4, -25.2), (cx + 9.0 * s, 37.6, -24), "white")
    octa(R, eye, (cx + 3.0 * s, 36, -29.4), 3.4, 0.6, "eye_white", axis="z")    # seen from the front too
    R.box(eye, (cx + 1.6 * s, 34.4, -30.8), (cx + 4.4 * s, 37.6, -29.6), "pupil")
R.bone("jaw", (0, 27, -16), "head")
R.box("jaw", (-7.4, 21.6, -35), (7.4, 26, -16), "cham_belly")
R.box("jaw", (-5.4, 22.6, -38.6), (5.4, 26.2, -34), "cham_belly")
R.box("jaw", (-6.4, 25.8, -34), (6.4, 26.6, -18), "mouth")
R.box("jaw", (-7.8, 24.6, -34.2), (7.8, 25.4, -28), "cham_dark")
# the beret, worn at a jaunty angle
R.bone("beret", (0, 49, -18), "head", rotation=(0, 0, -18))
octa(R, "beret", (2, 51, -20), 10.5, 1.8, "red")
octa(R, "beret", (2.6, 53.4, -20), 7.6, 0.9, "red")
octa(R, "beret", (2, 49.4, -20), 7.0, 0.7, "black")
R.box("beret", (1.6, 54, -20.8), (3.4, 57, -19), "black")

# ---------------------------------------------------------------- the long tongue (short until it strikes)
R.bone("tongue", (0, 27, -26), "head")
R.box("tongue", (-2.2, 26, -36), (2.2, 28.4, -26), "tongue")
R.bone("lick", (0, 27.2, -35), "head")
octa(R, "lick", (0, 27.2, -35.5), 3.4, 2.6, "pink", axis="z")

# ---------------------------------------------------------------- legs with pincer feet
for name, x, z, out in (("fr", 9, -9, 1), ("fl", -9, -9, -1), ("br", 9, 13, 1), ("bl", -9, 13, -1)):
    leg = "leg_" + name
    R.bone(leg, (x, 22, z), "turn")
    R.box(leg, (x, 16, z - 3), (x + 9 * out, 23, z + 3), "cham")
    R.box(leg, (x + 5.5 * out, 3, z - 2.6), (x + 10.6 * out, 18, z + 2.6), "cham")
    fx = x + 8 * out
    R.box(leg, (fx - 3.4, 0, z - 8), (fx + 3.4, 4.4, z - 1.5), "cham_dark")
    R.box(leg, (fx - 3.4, 0, z + 1.5), (fx + 3.4, 4.4, z + 7), "cham_dark")
    for dx in (-2.4, 1.2):
        R.box(leg, (fx + dx, 0, z - 10), (fx + dx + 1.2, 1.6, z - 8), "black")
        R.box(leg, (fx + dx, 0, z + 7), (fx + dx + 1.2, 1.6, z + 9), "black")

# ---------------------------------------------------------------- the tail, curled up, ending in a paintbrush
SEGS = ((12, 7.0, 10), (11, 6.0, 40), (11, 5.0, 46), (10, 4.0, 46), (9, 3.2, 26))
z = 16
parent = "body"
for i, (length, r, pitch) in enumerate(SEGS):
    name = "tail_%d" % i
    R.bone(name, (0, 25, z), parent, rotation=(-pitch, 0, 0))      # negative lifts a part that points back
    R.box(name, (-r * 0.75, 25 - r, z - 1.5), (r * 0.75, 25 + r, z + length + 1), "cham" if i % 2 == 0
          else "cham_dark")
    z += length
    parent = name
R.bone("brush", (0, 25, z), parent)
R.box("brush", (-2.6, 22.4, z), (2.6, 27.6, z + 4), "iron")
R.box("brush", (-3.2, 21.8, z + 1.2), (3.2, 28.2, z + 2.4), "gold")
R.box("brush", (-4.2, 21.6, z + 4), (4.2, 28.4, z + 8), "wood")
R.box("brush", (-3.6, 22.2, z + 8), (3.6, 27.8, z + 12), "red")
R.box("brush", (-2.2, 23.4, z + 12), (2.2, 26.6, z + 15), "red")
R.box("brush", (-1, 24.2, z + 15), (1, 25.8, z + 17.4), "red")

tu.dizzy(R, 58, 15, -20)
hitbox_and_shadow(R, 34, 48, 34, 48)

# ---------------------------------------------------------------- animations
REST = [p for _, _, p in SEGS]


def tail(*angles):
    """Pose the tail by the angle each joint should end up at (degrees, positive curls up and forward)."""
    return {"tail_%d" % i: (a - REST[i], 0, 0) for i, a in enumerate(angles)}


idle = R.anim("idle", 3.2, loop="loop", override=False)
bob(idle, "body", 0.8, rate=2)
wave(idle, "head", (3, 5, 0), phase=0.2)
wave(idle, "eye_r", (0, 26, 14), rate=2)
wave(idle, "eye_l", (16, 22, 0), rate=3, phase=0.4)
wave(idle, "jaw", (3, 0, 0), rate=2)
for i in range(5):
    wave(idle, "tail_%d" % i, (6, 3 + i * 2, 0), phase=-0.1 * i)

walk = R.anim("walk", 1.2, loop="loop", override=False)
gait(walk, [("leg_fr", None, 0.0), ("leg_bl", None, 0.08), ("leg_fl", None, 0.5), ("leg_br", None, 0.58)], swing=26)
wave(walk, "body", (0, 0, 5))
wave(walk, "body", (0, 1.6, 2.4), rate=2, channel="position")
wave(walk, "head", (4, 0, -4), rate=2)
wave(walk, "eye_r", (0, 20, 0), rate=1)
wave(walk, "eye_l", (0, 20, 0), rate=1, phase=0.5)
for i in range(5):
    wave(walk, "tail_%d" % i, (5, 8, 0), phase=-0.12 * i)

spawn = R.anim("spawn", 2.4)
flat = {"turn@s": (1.5, 0.08, 1.5), "eye_r": (0, 0, 0)}
seq(spawn, [
    (0.0, {"turn@s": (0.02, 0.02, 0.02)}),
    (0.35, {"turn@s": (1.7, 0.08, 1.7)}),
    (0.8, {"turn@s": (1.3, 0.3, 1.3), "eye_r": (0, 60, 30), "eye_l": (0, -60, -30)}),
    (1.2, {"turn@s": (0.8, 1.32, 0.8), "head": (-14, 0, 0), "eye_r": (0, -50, 0), "eye_l": (0, 50, 0)}),
    (1.5, dict({"turn@s": (1.14, 0.86, 1.14), "jaw": (30, 0, 0), "eye_r": (30, 0, 0), "eye_l": (-30, 0, 0)},
               **tail(0, 0, 0, 0, 0))),
    (1.9, {"turn@s": (0.95, 1.05, 0.95)}),
    (2.4, {}),
])


def lash(anim, start, reach, back):
    """The tongue: out to `reach` times its length at `start`, held a moment, then home by `back`."""
    anim.key("tongue", "scale", 0, (1, 1, 1), "linear")
    anim.key("tongue", "scale", start - 0.2, (1, 1, 1), "linear")
    anim.key("tongue", "scale", start, (1, 1, reach), "linear")
    anim.key("tongue", "scale", start + 0.25, (1, 1, reach), "linear")
    anim.key("tongue", "scale", back, (1, 1, 1), "linear")
    anim.key("lick", "position", 0, (0, 0, 0), "linear")
    anim.key("lick", "position", start - 0.2, (0, 0, 0), "linear")
    anim.key("lick", "position", start, (0, 0, -(reach - 1) * 10), "linear")
    anim.key("lick", "position", start + 0.25, (0, 0, -(reach - 1) * 10), "linear")
    anim.key("lick", "position", back, (0, 0, 0), "linear")


tongue = R.anim("tongue", 2.4)
seq(tongue, [
    (0.0, {}),
    (0.6, {"head": (-12, 0, 0), "body@p": (0, -2, 5), "jaw": (12, 0, 0), "eye_r": (0, 34, 0),
           "eye_l": (0, -34, 0)}),
    (1.0, {"head": (-16, 0, 0), "body@p": (0, -3, 8), "jaw": (26, 0, 0), "eye_r": (0, 36, 0),
           "eye_l": (0, -36, 0)}),
    (1.2, {"head": (8, 0, 0), "body@p": (0, -1, -6), "jaw": (34, 0, 0), "eye_r": (0, 36, 0),
           "eye_l": (0, -36, 0)}),
    (1.5, {"head": (8, 0, 0), "body@p": (0, -1, -5), "jaw": (34, 0, 0)}),
    (1.9, {"jaw": (6, 0, 0)}),
    (2.4, {}),
])
lash(tongue, 1.2, 11.0, 1.8)

splat = R.anim("splat", 2.6)
seq(splat, [
    (0.0, {}),
    (0.5, dict({"head": (16, 0, 0), "body@s": (1.1, 1.06, 1.0), "jaw": (-4, 0, 0)}, **tail(10, 40, 40, 40, 30))),
    (0.85, {"head": (20, 0, 0), "body@s": (1.3, 1.14, 1.04), "eye_r": (40, 0, 0), "eye_l": (40, 0, 0)}),
    (1.0, {"head": (-34, 0, 0), "body@s": (0.88, 0.94, 1.1), "jaw": (40, 0, 0), "body@p": (0, 3, 0)}),
    (1.3, {"head": (-28, 0, 0), "jaw": (30, 0, 0)}),
    (1.7, {"head": (2, 14, 0), "jaw": (8, 0, 0)}),
    (2.6, {}),
])

# it turns its back and drags the brush right across the floor in front
brush = R.anim("brush", 2.6)
low = tail(-22, -4, 0, 2, 0)
seq(brush, [
    (0.0, {}),
    (0.6, dict({"body": (4, 0, 8), "head": (0, -30, 0)}, **tail(-4, 10, 20, 20, 10))),
    (1.0, dict({"body": (8, 0, 10), "head": (0, -40, 0), "body@p": (0, -3, 0)}, **low)),
    (1.5, dict({"body": (8, 0, -10), "head": (0, 40, 0), "body@p": (0, -3, 0)}, **low)),
    (1.9, dict({"head": (0, 10, 0)}, **tail(0, 20, 30, 30, 20))),
    (2.6, {}),
])
for t, a in ((0.0, 0), (0.55, 70), (0.9, 90), (1.0, 90), (1.25, 180), (1.5, 270), (1.75, 284), (2.1, 320),
             (2.55, 360)):
    brush.key("turn", "rotation", t, (0, a, 0), "linear")
brush.key("turn", "rotation", 2.6, (0, 360, 0), "linear")

# painting away with the tail while it hides
paint = R.anim("channel", 1.6, loop="loop")
seq(paint, [
    (0.0, dict({"head": (4, 12, 0), "eye_r": (0, 30, 0), "eye_l": (0, 30, 0)}, **tail(20, 50, 40, 30, 10))),
    (0.4, dict({"head": (6, 0, 4), "eye_r": (-20, 0, 0), "eye_l": (20, 0, 0)}, **tail(36, 56, 36, 10, -20))),
    (0.8, dict({"head": (4, -12, 0), "eye_r": (0, -30, 0), "eye_l": (0, -30, 0)}, **tail(20, 40, 50, 44, 30))),
    (1.2, dict({"head": (6, 0, -4), "eye_r": (20, 0, 0), "eye_l": (-20, 0, 0)}, **tail(36, 56, 36, 10, -20))),
    (1.6, dict({"head": (4, 12, 0), "eye_r": (0, 30, 0), "eye_l": (0, 30, 0)}, **tail(20, 50, 40, 30, 10))),
])

blast = R.anim("blast", 1.6)
seq(blast, [
    (0.0, {}),
    (0.55, {"body@s": (1.2, 1.12, 1.0), "head": (18, 0, 0), "eye_r": (0, 90, 0), "eye_l": (0, -90, 0)}),
    (0.9, {"body@s": (1.55, 1.3, 1.08), "head": (22, 0, 0), "eye_r": (0, 180, 0), "eye_l": (0, -180, 0),
           "beret@p": (0, 3, 0)}),
    (1.05, dict({"body@s": (0.82, 0.88, 1.1), "head": (-32, 0, 0), "jaw": (46, 0, 0), "eye_r": (0, 360, 0),
                 "eye_l": (0, -360, 0), "beret@p": (0, 20, 0), "leg_fr": (0, 0, 28), "leg_fl": (0, 0, -28),
                 "leg_br": (0, 0, 28), "leg_bl": (0, 0, -28)}, **tail(-10, 0, 0, 0, 0))),
    (1.6, {"eye_r": (0, 360, 0), "eye_l": (0, -360, 0)}),
])

stunned = R.anim("stunned", 2.0, loop="loop")
flop = dict({"body@p": (0, -9, 0), "body": (0, 0, 8), "leg_fr": (0, 0, 40), "leg_fl": (0, 0, -40),
             "leg_br": (0, 0, 40), "leg_bl": (0, 0, -40), "leg_fr@p": (0, -6, 0), "leg_fl@p": (0, -6, 0),
             "leg_br@p": (0, -6, 0), "leg_bl@p": (0, -6, 0), "jaw": (30, 0, 0), "beret@p": (6, -4, 0),
             "beret": (0, 0, -30), "tongue": (30, 0, 0)}, **tail(-14, -4, 0, 0, 0))
seq(stunned, [
    (0.0, dict(flop, **{"head": (14, 0, 12), "eye_r": (0, 0, 0), "eye_l": (0, 0, 0)})),
    (0.5, dict(flop, **{"head": (18, 14, 0), "eye_r": (90, 0, 0), "eye_l": (-90, 0, 0)})),
    (1.0, dict(flop, **{"head": (14, 0, -12), "eye_r": (180, 0, 0), "eye_l": (-180, 0, 0)})),
    (1.5, dict(flop, **{"head": (18, -14, 0), "eye_r": (270, 0, 0), "eye_l": (-270, 0, 0)})),
    (2.0, dict(flop, **{"head": (14, 0, 12), "eye_r": (360, 0, 0), "eye_l": (-360, 0, 0)})),
])
for t, s in ((0.0, 2.2), (1.0, 2.6), (2.0, 2.2)):
    stunned.key("tongue", "scale", t, (1, 1, s))
    stunned.key("lick", "position", t, (0, -(s - 1) * 4.6, -(s - 1) * 8.6))
tu.circle_stars(stunned)

death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, {}),
    (0.4, dict({"turn@p": (0, 8, 0), "head": (-30, 0, 0), "jaw": (40, 0, 0), "eye_r": (0, 180, 0),
                "eye_l": (0, -180, 0)}, **tail(0, 0, 0, 0, 0))),
    (1.0, {"turn": (0, 0, -96), "turn@p": (22, 20, 0), "head": (10, 0, 18), "leg_fr": (0, 0, 20),
           "leg_fl": (0, 0, -20), "beret@p": (-10, 6, 0)}),
    (1.5, dict({"turn": (0, 0, -178), "turn@p": (0, 45, 0), "head": (-4, 0, 0), "jaw": (30, 0, 0),
                "leg_fr": (16, 0, 26), "leg_fl": (-16, 0, -26), "leg_br": (-20, 0, 26), "leg_bl": (20, 0, -26),
                "beret@p": (0, -6, 0)}, **tail(20, 40, 50, 40, 20))),
    (1.75, dict({"turn": (0, 0, -166), "turn@p": (4, 44, 0), "jaw": (20, 0, 0)}, **tail(20, 40, 50, 40, 20))),
    (2.4, dict({"turn": (0, 0, -180), "turn@p": (0, 45, 0), "head": (-10, 0, 0), "jaw": (34, 0, 0),
                "eye_r": (90, 0, 0), "eye_l": (-90, 0, 0), "leg_fr": (26, 0, 14), "leg_fl": (-8, 0, -34),
                "leg_br": (-30, 0, 30), "leg_bl": (12, 0, -16)}, **tail(14, 24, 30, 36, 30))),
])
death.key("tongue", "scale", 0, (1, 1, 1), "linear")
death.key("tongue", "scale", 1.6, (1, 1, 1), "linear")
death.key("tongue", "scale", 2.0, (1, 1, 2.6), "linear")
death.key("lick", "position", 0, (0, 0, 0), "linear")
death.key("lick", "position", 1.6, (0, 0, 0), "linear")
death.key("lick", "position", 2.0, (0, 0, -15), "linear")

R.hide_unused(("dizzy",))

SHOTS = {"spawn": [0.35, 0.8, 1.2, 1.5, 2.4], "idle": [0, 0.8, 1.6, 2.4], "walk": [0, 0.3, 0.6, 0.9],
         "tongue": [0.6, 1.0, 1.2, 1.5], "splat": [0.5, 0.85, 1.0, 1.3], "brush": [0.6, 1.0, 1.25, 1.5, 1.9],
         "channel": [0, 0.4, 0.8], "blast": [0.9, 1.05], "stunned": [0, 0.5, 1.0], "death": [0.4, 1.0, 1.5, 2.4]}

if __name__ == "__main__":
    finish(R, (9, 5, 1.5), SHOTS, (0, 30, 2), 50, yaw=62, pitch=16)
