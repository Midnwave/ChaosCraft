#!/usr/bin/env python3
"""Sniffles, the Poorly Mammoth: a very large pupil with a very large cold (cc_tu_poorly_mammoth).

Front is -Z. About 4.5 blocks tall. Times match SnifflesMammoth.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "tutorial"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_jail_kit import SIDES, TAU, finish, gait, hitbox_and_shadow, new_rig, octa, seq, wave, bob  # noqa: E402
import gen_cc_tu_kit as tu  # noqa: E402

R = new_rig("cc_tu_poorly_mammoth")

# ---------------------------------------------------------------- legs
for name, x, z in (("fr", 11.5, -9), ("fl", -11.5, -9), ("br", 11, 19), ("bl", -11, 19)):
    leg = "leg_" + name
    R.bone(leg, (x, 24, z), "turn")
    R.box(leg, (x - 6.5, 12, z - 6.5), (x + 6.5, 30, z + 6.5), "mammoth")
    R.box(leg, (x - 6, 2, z - 6), (x + 6, 13, z + 6), "mammoth_dark")
    R.box(leg, (x - 6.6, 0, z - 6.6), (x + 6.6, 4, z + 6.6), "mammoth_dark")
    for k in (-4, 0, 4):
        R.box(leg, (x + k - 1.6, 0, z - 7.4), (x + k + 1.6, 3.4, z - 6.4), "eye_white")

# ---------------------------------------------------------------- a great woolly body
R.bone("body", (0, 28, 6), "turn")
tu.blob(R, "body", (0, 38, 6), (19, 18, 23), "mammoth", pinch=0.73)
tu.blob(R, "body", (0, 50, -3), (14, 11, 12), "mammoth", pinch=0.72)        # the shoulder hump
tu.blob(R, "body", (0, 28, 6), (16.5, 9, 20), "mammoth_dark", pinch=0.75)    # shaggy skirt
for k, z in enumerate((-10, -2, 6, 14, 22)):
    for s, side in SIDES:
        R.box("body", (15.5 * s, 17 + (k % 2) * 2, z - 3), (18.5 * s, 30, z + 3), "mammoth_dark")
R.bone("tail", (0, 40, 28), "body")
R.box("tail", (-2, 26, 27.5), (2, 41, 31), "mammoth")
R.box("tail", (-3.2, 21, 26.8), (3.2, 27, 32), "mammoth_dark")

# ---------------------------------------------------------------- a knitted scarf
R.bone("scarf", (0, 40, -14), "body")
R.box("scarf", (-15.5, 26, -16), (15.5, 31.5, -9), "knit_red")
R.box("scarf", (-15.5, 55, -16), (15.5, 60, -9), "knit_red")
for s, side in SIDES:
    R.box("scarf", (12 * s, 31, -16.2), (16.5 * s, 55.5, -9), "knit_red")
    R.box("scarf", (12.2 * s, 39, -16.5), (16.8 * s, 43, -8.8), "knit_green")
R.bone("scarf_end", (9, 29, -17), "scarf")
R.box("scarf_end", (5, 6, -18.6), (13, 29, -16.2), "knit_red")
for y in (10, 18):
    R.box("scarf_end", (4.8, y, -18.9), (13.2, y + 4, -15.9), "knit_green")
for k in range(4):
    R.box("scarf_end", (5.4 + k * 2.1, 2.6, -18), (6.6 + k * 2.1, 6.2, -16.8), "knit_green")

# ---------------------------------------------------------------- head with a sorry face
R.bone("head", (0, 42, -13), "body")
tu.blob(R, "head", (0, 46, -22), (13, 14, 11), "mammoth", pinch=0.76)
R.box("head", (-8, 58, -27), (8, 63, -16), "mammoth")
R.box("head", (-5, 62, -25), (5, 66, -18), "mammoth_dark", rot=("x", -22.5))
for s, side in SIDES:
    tu.eye(R, "head", 6.8 * s, 49.5, -34.6, w=6, h=6.6, look=-0.5 * s, lid="mammoth_dark")
    R.box("head", (3.2 * s, 53.6, -35.4), (8 * s, 55.4, -33), "mammoth_dark")
    R.box("head", (7.8 * s, 52, -35.4), (11 * s, 53.8, -33), "mammoth_dark")     # worried brows
    R.box("head", (9 * s, 42, -34), (12 * s, 45, -32.8), "pink")
    ear = "ear_" + side
    R.bone(ear, (12 * s, 52, -18), "head")
    R.box(ear, (12 * s, 38, -20), (19 * s, 56, -16.5), "mammoth")
    R.box(ear, (13.4 * s, 41, -20.6), (17.6 * s, 52, -19.8), "pink")

# ice pack on the sore head
R.bone("icepack", (0, 66, -21), "head", rotation=(0, 0, 14))
octa(R, "icepack", (0, 68, -21), 8.6, 3.2, "sky")
octa(R, "icepack", (0, 71.6, -21), 6.0, 1.0, "sky")
octa(R, "icepack", (0, 73.4, -21), 3.0, 1.4, "white_felt")
for x, z in ((-5, -27), (4.6, -26), (6.4, -18)):
    R.box("icepack", (x - 1.2, 70.8, z - 1.2), (x + 1.2, 73, z + 1.2), "snow")

# ---------------------------------------------------------------- tusks
for s, side in SIDES:
    pts = [(7.5 * s, 38, -31), (11.5 * s, 27, -37), (13 * s, 21, -45), (11.5 * s, 23, -53), (7.5 * s, 30, -56)]
    for i in range(len(pts) - 1):
        tu.pipe(R, "tusk_%s%d" % (side, i), "head", pts[i], pts[i + 1], 2.7 - i * 0.55, "bone", over=1.4)

# ---------------------------------------------------------------- the trunk, in four joints
# each joint's rest angle from hanging straight down; positive swings it forward
REST = (24, 10, -12, 34)
LENGTH = (10, 9, 8, 8)
y, parent = 42, "head"
for i in range(4):
    name = "trunk_%d" % i
    r = 5.0 - i * 0.8
    R.bone(name, (0, y, -32), parent, rotation=(REST[i], 0, 0))
    R.box(name, (-r, y - LENGTH[i] - 1.2, -32 - r), (r, y + 1.2, -32 + r), "trunk")
    y -= LENGTH[i]
    parent = name
R.box("trunk_3", (-3.2, y - 3.4, -35.2), (3.2, y + 0.6, -28.8), "redlamp")    # a very red nose
for s, side in SIDES:
    R.box("trunk_3", (0.6 * s, y - 3.9, -33.4), (2.4 * s, y - 3.2, -30.8), "mouth")
R.bone("drip", (0, y - 4, -32), "trunk_3")
octa(R, "drip", (0, y - 5.4, -32), 1.6, 1.6, "sky")

# thermometer
R.bone("thermo", (-4, 34, -33), "head")
tu.pipe(R, "thermo_glass", "thermo", (-5, 35, -33), (-20, 31, -40), 1.1, "white", over=0.6)
octa(R, "thermo", (-20.6, 30.8, -40.3), 2.2, 2.0, "redlamp")

tu.dizzy(R, 80, 20, -20)
hitbox_and_shadow(R, 44, 60, 48, 56)

# ---------------------------------------------------------------- animations


def trunk(*angles):
    """Pose the trunk: each joint's own angle from the one above, positive swings forward and up."""
    return {"trunk_%d" % i: (REST[i] - a, 0, 0) for i, a in enumerate(angles)}


idle = R.anim("idle", 3.2, loop="loop", override=False)
bob(idle, "body", 0.9, rate=2)
wave(idle, "head", (3, 4, 2), phase=0.15)
for i in range(4):
    wave(idle, "trunk_%d" % i, (6, 0, 4 + i), rate=2, phase=-0.12 * i)
wave(idle, "ear_r", (0, 16, 0), rate=2)
wave(idle, "ear_l", (0, -16, 0), rate=2)
wave(idle, "tail", (0, 0, 12), rate=2)
wave(idle, "scarf_end", (4, 0, 3))
wave(idle, "drip", (0, -1.2, 0), rate=4, channel="position")

walk = R.anim("walk", 1.4, loop="loop", override=False)
gait(walk, [("leg_fr", None, 0.0), ("leg_bl", None, 0.1), ("leg_fl", None, 0.5), ("leg_br", None, 0.6)], swing=22)
bob(walk, "body", 1.4, rate=2)
wave(walk, "body", (0, 0, 3))
wave(walk, "head", (5, 3, 0), rate=2)
for i in range(4):
    wave(walk, "trunk_%d" % i, (5, 0, 9), rate=1, phase=-0.15 * i)
wave(walk, "scarf_end", (10, 0, 4), rate=2)
wave(walk, "tail", (10, 0, 16))

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, dict({"turn@p": (0, -46, 0), "turn": (0, 0, 0), "head": (34, 0, 0)}, **trunk(0, 0, 0, 0))),
    (0.8, dict({"turn@p": (0, -10, 0), "head": (24, 0, 0), "body": (0, 0, 5)}, **trunk(10, 0, 0, 10))),
    (1.15, dict({"turn@p": (0, 6, 0), "head": (-24, 0, 0), "body": (-5, 0, -7), "ear_r": (0, 36, 0),
                 "ear_l": (0, -36, 0)}, **trunk(100, 24, 22, 14))),
    (1.55, dict({"turn@p": (0, 0, 0), "body": (0, 0, 6), "head": (-18, 0, 0)}, **trunk(110, 34, 26, 4))),
    (1.85, {"body": (0, 0, -3), "head": (10, 0, 0)}),
    (2.4, {}),
])

# ah... AH... CHOO
sneeze = R.anim("sneeze", 2.6)
seq(sneeze, [
    (0.0, {}),
    (0.35, dict({"head": (-14, 0, 0), "body@p": (0, 2, 2), "ear_r": (0, 24, 0), "ear_l": (0, -24, 0)},
                **trunk(46, 22, 0, 24))),
    (0.55, dict({"head": (-6, 0, 0), "body@p": (0, 0, 1)}, **trunk(30, 14, -6, 30))),
    (1.15, dict({"head": (-32, 0, 0), "body": (-7, 0, 0), "body@s": (1.1, 1.1, 1.0), "body@p": (0, 4, 6),
                 "ear_r": (0, 46, 0), "ear_l": (0, -46, 0), "icepack@p": (0, 2, 0)}, **trunk(96, 30, 26, 30))),
    (1.4, dict({"head": (26, 0, 0), "body": (8, 0, 0), "body@s": (0.94, 0.94, 1.05), "body@p": (0, -3, -7),
                "ear_r": (0, -20, 0), "ear_l": (0, 20, 0), "icepack@p": (0, 12, 0), "icepack": (0, 0, 40),
                "thermo": (20, 0, 0)}, **trunk(62, 0, 0, 0))),
    (1.65, dict({"head": (20, 0, 0), "body": (6, 0, 0), "body@p": (0, -2, -5), "icepack@p": (0, 7, 0)},
                **trunk(44, -6, -6, 6))),
    (2.1, {"head": (6, 8, 0)}),
    (2.6, {}),
])
sneeze.key("drip", "scale", 0, (1, 1, 1), "linear")
sneeze.key("drip", "scale", 1.2, (2.6, 2.6, 2.6), "linear")
sneeze.key("drip", "scale", 1.4, (0, 0, 0), "linear")
sneeze.key("drip", "scale", 2.6, (1, 1, 1), "linear")

# the trunk held out straight and swung right round in front
swing = R.anim("trunk", 2.6)
out = trunk(74, 6, 4, 0)
seq(swing, [
    (0.0, {}),
    (0.55, dict({"head": (-4, 0, 6), "body": (0, 0, -4)}, **trunk(62, 14, 8, 8))),
    (1.0, dict({"head": (4, 0, 6), "body": (3, 0, -6), "body@p": (0, -4, 0)}, **out)),
    (1.85, dict({"head": (4, 0, -6), "body": (3, 0, 6), "body@p": (0, -4, 0)}, **out)),
    (2.15, dict({"head": (0, 0, 0)}, **trunk(50, 14, 4, 16))),
    (2.6, {}),
])
for t, a in ((0.0, 0), (0.55, -70), (0.95, -104), (1.2, -100), (1.35, -70), (1.5, 0), (1.65, 70), (1.8, 100),
             (2.0, 104), (2.3, 40), (2.6, 0)):
    swing.key("turn", "rotation", t, (0, a, 0), "linear")

stomp = R.anim("stomp", 2.6)
up = dict({"body": (-16, 0, 0), "body@p": (0, 8, 0), "leg_fr": (-44, 0, 0), "leg_fl": (-44, 0, 0),
           "leg_fr@p": (0, 14, 0), "leg_fl@p": (0, 14, 0), "head": (-12, 0, 0)}, **trunk(120, 30, 20, 10))
down = dict({"body": (6, 0, 0), "body@p": (0, -4, 0), "head": (14, 0, 0), "body@s": (1.06, 0.92, 1.04)},
            **trunk(26, 2, -16, 40))
seq(stomp, [(0.0, {}), (0.45, {"body": (6, 0, 0), "head": (10, 0, 0)}), (0.95, up), (1.2, down),
            (1.45, {}), (1.75, up), (2.0, down), (2.6, {})])

# waiting for its medicine: sniff, sniff, a wipe of the nose
snuffle = R.anim("channel", 2.0, loop="loop")
seq(snuffle, [
    (0.0, dict({"head": (14, 0, 0)}, **trunk(24, 10, -12, 34))),
    (0.35, dict({"head": (6, 0, 0), "body@s": (1.05, 1.04, 1.0)}, **trunk(30, 20, -4, 40))),
    (0.55, dict({"head": (16, 0, 0)}, **trunk(24, 10, -12, 34))),
    (1.0, dict({"head": (2, 12, 8), "ear_r": (0, 18, 0)}, **trunk(62, 44, 46, 30))),
    (1.4, dict({"head": (2, -12, -8), "ear_l": (0, -18, 0)}, **trunk(62, 44, 46, 30))),
    (2.0, dict({"head": (14, 0, 0)}, **trunk(24, 10, -12, 34))),
])

blast = R.anim("blast", 1.6)
seq(blast, [
    (0.0, {}),
    (0.6, dict({"head": (-24, 0, 0), "body@s": (1.14, 1.12, 1.02), "body@p": (0, 4, 4)}, **trunk(80, 30, 20, 20))),
    (0.95, dict({"head": (-36, 0, 0), "body@s": (1.26, 1.22, 1.04), "body@p": (0, 6, 6), "ear_r": (0, 60, 0),
                 "ear_l": (0, -60, 0)}, **trunk(110, 36, 30, 30))),
    (1.05, dict({"head": (38, 0, 0), "body@s": (0.86, 0.86, 1.1), "body@p": (0, -5, -10), "icepack@p": (0, 22, 0),
                 "icepack": (0, 0, 180), "leg_fr": (-18, 0, 10), "leg_fl": (-18, 0, -10), "leg_br": (18, 0, 10),
                 "leg_bl": (18, 0, -10)}, **trunk(70, 0, 0, 0))),
    (1.6, {"icepack": (0, 0, 360)}),
])

# all better: it flops down with its trunk in front, very content
stunned = R.anim("stunned", 2.4, loop="loop")
sit = dict({"turn@p": (0, -12, 0), "leg_fr": (-80, 0, 16), "leg_fl": (-80, 0, -16), "leg_br": (80, 0, 16),
            "leg_bl": (80, 0, -16), "leg_fr@p": (0, -8, 0), "leg_fl@p": (0, -8, 0), "leg_br@p": (0, -8, 0),
            "leg_bl@p": (0, -8, 0)}, **trunk(30, 40, 20, 20))
seq(stunned, [
    (0.0, dict(sit, **{"head": (16, 0, 10), "body": (0, 0, 4)})),
    (0.6, dict(sit, **{"head": (22, 10, 0), "body@s": (1.06, 1.05, 1.0), "ear_r": (0, 14, 0)})),
    (1.2, dict(sit, **{"head": (16, 0, -10), "body": (0, 0, -4)})),
    (1.8, dict(sit, **{"head": (22, -10, 0), "body@s": (1.06, 1.05, 1.0), "ear_l": (0, -14, 0)})),
    (2.4, dict(sit, **{"head": (16, 0, 10), "body": (0, 0, 4)})),
])
stunned.key("drip", "scale", 0, (0, 0, 0), "step")
tu.circle_stars(stunned)

death = R.anim("death", 2.6, loop="hold")
seq(death, [
    (0.0, {}),
    (0.5, dict({"head": (-28, 0, 0), "body@p": (0, 4, 0), "ear_r": (0, 40, 0), "ear_l": (0, -40, 0)},
               **trunk(130, 30, 20, 10))),
    (1.2, dict({"turn": (0, 0, -30), "turn@p": (8, 6, 0), "head": (0, 0, 10)}, **trunk(40, 20, 0, 20))),
    (1.75, dict({"turn": (0, 0, -90), "turn@p": (32, 20, 0), "head": (8, 0, 14), "leg_fr": (-24, 0, 8),
                 "leg_fl": (-24, 0, -8), "leg_br": (18, 0, 8), "leg_bl": (18, 0, -8), "icepack@p": (-14, 4, 0)},
                **trunk(30, 8, -4, 10))),
    (1.95, dict({"turn": (0, 0, -80), "turn@p": (30, 20, 0), "head": (6, 0, 10)}, **trunk(30, 8, -4, 10))),
    (2.6, dict({"turn": (0, 0, -88), "turn@p": (31, 20, 0), "head": (14, 0, 16), "leg_fr": (-30, 0, 6),
                "leg_fl": (-12, 0, -10), "leg_br": (26, 0, 6), "leg_bl": (8, 0, -10), "icepack@p": (-18, 6, 0),
                "ear_r": (0, -16, 0), "ear_l": (0, 16, 0)}, **trunk(20, 4, -2, 6))),
])
death.key("drip", "scale", 0, (1, 1, 1), "linear")
death.key("drip", "scale", 1.0, (0, 0, 0), "linear")

R.hide_unused(("dizzy",))

SHOTS = {"spawn": [0, 0.8, 1.15, 1.55, 2.4], "idle": [0, 0.8, 1.6], "walk": [0, 0.35, 0.7, 1.05],
         "sneeze": [0.35, 1.15, 1.4, 1.65], "trunk": [0.55, 1.0, 1.35, 1.65, 2.0], "stomp": [0.95, 1.2, 2.0],
         "channel": [0, 0.35, 1.0], "blast": [0.95, 1.05, 1.3], "stunned": [0, 0.6, 1.2],
         "death": [0.5, 1.2, 1.75, 2.6]}

if __name__ == "__main__":
    finish(R, (8, 6.5, 1.5), SHOTS, (0, 40, -4), 52, yaw=42, pitch=14)
