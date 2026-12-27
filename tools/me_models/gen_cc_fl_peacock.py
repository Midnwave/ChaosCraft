#!/usr/bin/env python3
"""Lord Fancyfeathers: a very vain peacock with a fan full of eyes (cc_fl_peacock).

Front is -Z. About 5 blocks tall with the fan open. Times match FanPeacock.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
os.environ["ME_OUT"] = "fluffy/me_attacks"

from me_jail_kit import SIDES, TAU, finish, gait, hitbox_and_shadow, new_rig, seq, side_box, wave, bob  # noqa: E402
from gen_cc_fl_kit import blob, circle_stars, dizzy, eye, pulse, spin  # noqa: E402

R = new_rig("cc_fl_peacock")

# ---------------------------------------------------------------- body
R.bone("body", (0, 30, 3), "turn")
blob(R, "body", (0, 35, 4), (11, 12, 15), "pk_blue")
blob(R, "body", (0, 37, -5), (9.5, 11.5, 9), "pk_blue")
blob(R, "body", (0, 29, 2), (8.5, 7, 12), "pk_teal")
for i, y in enumerate((33, 39, 45)):
    w = (6, 5, 3)[i]
    R.box("body", (-w, y, -15.4 + i * 0.6), (w, y + 2, -13 + i * 0.6), "pk_skin")
for s, side in SIDES:
    wing = "wing_" + side
    R.bone(wing, (10.5 * s, 43, -3), "body")
    side_box(R, wing, s, 10.2, 13.4, 32, 45, -7, 9, "pk_teal")
    side_box(R, wing, s, 10.6, 13.0, 30, 41, 6, 17, "pk_green")
    side_box(R, wing, s, 10.9, 12.7, 29, 36, 15, 23, "owl_dark")
    for k in range(3):
        side_box(R, wing, s, 13.2, 14.0, 34 + k * 3.4, 36 + k * 3.4, -3 + k * 1.5, 7 + k * 1.5, "pk_gold")

# ---------------------------------------------------------------- neck and head
R.bone("neck", (0, 43, -7), "body")
R.box("neck", (-4.8, 41, -12), (4.8, 54, -4), "pk_skin")
R.box("neck", (-6, 40, -11), (6, 45, -3), "pk_blue")
R.bone("neck2", (0, 53, -8), "neck")
R.box("neck2", (-3.6, 52, -12.4), (3.6, 65, -5.6), "pk_skin")
R.bone("head", (0, 64, -9), "neck2")
blob(R, "head", (0, 68, -11), (6.5, 5.6, 7.5), "pk_skin")
R.bone("eyes", (0, 69, -15), "head")
for s, side in SIDES:
    side_box(R, "head", s, 5.6, 7.0, 70, 72, -17, -9, "white_felt")
    side_box(R, "head", s, 5.6, 7.0, 64.6, 66.4, -16, -10, "white_felt")
    eye(R, "eyes", 4.3 * s, 68.6, -19.4, w=4.2, h=4.6)
R.box("head", (-2.4, 65.4, -23.5), (2.4, 68, -18), "claw")
R.box("head", (-1.4, 64.4, -24.4), (1.4, 66, -22.6), "claw", rot=("x", -22.5))
R.bone("jaw", (0, 65, -17), "head")
R.box("jaw", (-1.8, 63.2, -22), (1.8, 65.2, -17), "ham_dark")
R.bone("crest", (0, 73, -9), "head")
for x, turn, h in ((-3.6, 22.5, 8), (0, 0, 10), (3.6, -22.5, 8)):
    R.box("crest", (x - 0.4, 72.6, -9.4), (x + 0.4, 73 + h, -8.6), "pk_gold", rot=("z", turn), origin=(x, 73, -9))
    top = (x - math.sin(math.radians(turn)) * h, 73 + math.cos(math.radians(turn)) * h, -9)
    R.cbox("crest", top, (3.2, 3.2, 2.2), "pk_teal", rot=("z", 45))
    R.cbox("crest", top, (1.4, 1.4, 2.6), "lamp_aqua")

# ---------------------------------------------------------------- the fan
FAN = []
R.bone("fan", (0, 36, 16), "body", rotation=(10, 0, 0))
COUNT = 13
for i in range(COUNT):
    angle = -96 + 192.0 * i / (COUNT - 1)          # positive leans to the left
    name = "fan%02d" % i
    z = 16 + (i % 2) * 1.6 + abs(i - 6) * 0.05
    R.bone(name, (0, 36, z), "fan", rotation=(0, 0, angle))
    FAN.append((name, angle))
    long = 46 if i % 2 == 0 else 39
    top = 36 + long
    R.box(name, (-0.7, 40, z - 0.5), (0.7, top - 8, z + 0.5), "pk_gold")
    R.box(name, (-2.8, 50, z - 0.8), (2.8, top - 13, z + 0.8), "pk_green")
    R.box(name, (-4.6, top - 17, z - 1.0), (4.6, top - 4, z + 1.0), "pk_teal")
    R.box(name, (-6, top - 14, z - 0.9), (6, top - 6, z + 0.9), "pk_green")
    R.box(name, (-3.4, top - 4, z - 0.9), (3.4, top, z + 0.9), "pk_teal")
    R.box(name, (-4.2, top - 14, z - 1.5), (4.2, top - 4.5, z + 1.5), "pk_gold")
    R.box(name, (-3.0, top - 12.6, z - 1.8), (3.0, top - 5.8, z + 1.8), "lamp_aqua")
    R.box(name, (-1.8, top - 11.4, z - 2.1), (1.8, top - 6.8, z + 2.1), "pk_navy")
    R.box(name, (-0.8, top - 9.6, z - 2.3), (0.4, top - 8.4, z + 2.3), "lamp_white")

# ---------------------------------------------------------------- legs
for s, side in SIDES:
    leg = "leg_" + side
    R.bone(leg, (6 * s, 27, 3), "turn")
    side_box(R, leg, s, 3, 9, 18, 29, 0, 8, "pk_teal")
    shin = "shin_" + side
    R.bone(shin, (6 * s, 19, 4), leg)
    side_box(R, shin, s, 4.8, 7.2, 2, 20, 2.8, 5.2, "ham_dark")
    side_box(R, shin, s, 4.4, 7.6, 9, 11, 2.4, 5.6, "claw")
    for x in (2.2, 5.0, 7.8):
        side_box(R, shin, s, x, x + 2, 0, 2.4, -6, 5, "ham_dark")
        side_box(R, shin, s, x + 0.3, x + 1.7, 0, 1.4, -8.4, -6, "claw")
    side_box(R, shin, s, 5, 7, 0, 2, 5, 11, "ham_dark")

dizzy(R, 84, radius=13, forward=-10)
hitbox_and_shadow(R, 28, 68, 56, 40)


# ---------------------------------------------------------------- animations
def fan(spread=1.0, tilt=0.0, size=1.0, ripple=0.0, phase=0.0):
    """spread 1 is wide open and 0 shut; tilt is how far it lies back (keys are negative)."""
    pose = {"fan": (-tilt, 0, 0), "fan@s": size}
    for i, (name, angle) in enumerate(FAN):
        pose[name] = (0, 0, angle * (spread - 1.0) + ripple * math.sin(TAU * (phase + i / 5.0)))
    return pose


SHUT = fan(0.12, 76)

idle = R.anim("idle", 3.0, loop="loop", override=False)
for i, (name, angle) in enumerate(FAN):
    wave(idle, name, (2.4, 0, 1.8), rate=1, phase=i / 13.0)
wave(idle, "fan", (3, 0, 0), rate=1)
pulse(idle, "body", (0.012, 0.02, 0.012))
wave(idle, "neck", (5, 0, 0), rate=2)
wave(idle, "neck2", (-6, 0, 0), rate=2, phase=0.1)
wave(idle, "head", (3, 14, 6), rate=1, phase=0.3)
wave(idle, "crest", (6, 0, 6), rate=3)
wave(idle, "wing_r", (0, 0, 4), rate=1, base=(0, 0, 3))
wave(idle, "wing_l", (0, 0, -4), rate=1, base=(0, 0, -3))
seq(idle, [(0.0, {"eyes@s": 1}), (2.3, {"eyes@s": 1}), (2.4, {"eyes@s": (1, 0.1, 1)}), (2.52, {"eyes@s": 1}),
           (3.0, {"eyes@s": 1})], "linear")

walk = R.anim("walk", 1.0, loop="loop", override=False)
gait(walk, [("leg_r", "shin_r", 0.0), ("leg_l", "shin_l", 0.5)], swing=30, knee=34)
bob(walk, "body", 1.4, rate=2)
wave(walk, "neck", (9, 0, 0), rate=2)
wave(walk, "neck2", (-9, 0, 0), rate=2, phase=0.12)
wave(walk, "fan", (3, 0, 0), rate=2, base=(-34, 0, 0))
for i, (name, angle) in enumerate(FAN):
    wave(walk, name, (0, 0, 1.6), rate=2, phase=i / 13.0, base=(0, 0, angle * -0.4))

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, dict(SHUT, **{"turn@p": (0, -6, 26), "neck": (36, 0, 0), "head": (20, 0, 0)})),
    (0.4, dict(SHUT, **{"turn@p": (0, 0, 14), "leg_r": (-30, 0, 0), "neck": (20, 0, 0)})),
    (0.8, dict(SHUT, **{"leg_l": (-30, 0, 0), "neck": (-4, 0, 0)})),
    (1.15, dict(fan(0.05, 40), **{"neck": (-16, 0, 0), "head": (-20, 0, 0), "body@p": (0, -3, 0)})),
    (1.45, dict(fan(1.08, -6, 1.14), **{"neck": (-8, 0, 0), "jaw": (30, 0, 0), "body@p": (0, 2, 0),
                                         "wing_r": (0, 0, 70), "wing_l": (0, 0, -70)})),
    (1.8, dict(fan(0.97, 3), **{"jaw": (6, 0, 0), "wing_r": (0, 0, 10), "wing_l": (0, 0, -10)})),
    (2.4, fan()),
])

darts = R.anim("darts", 3.0)
poses = [(0.0, fan())]
for start in (0.45, 1.45):
    k = 0
    t = start
    while t < start + 0.4:
        poses.append((t, dict(fan(1.04, 14, 1.0, ripple=5 if k % 2 else -5), **{"neck": (-10, 0, 0),
                                                                             "body@s": (1.04, 1.04, 1.04)})))
        t += 0.1
        k += 1
    hit = start + 0.75
    poses.append((hit - 0.2, dict(fan(0.9, 34, 1.05), **{"neck": (-18, 0, 0), "head": (-14, 0, 0),
                                                         "body": (-8, 0, 0)})))
    poses.append((hit, dict(fan(1.1, -30, 1.16), **{"neck": (26, 0, 0), "neck2": (14, 0, 0), "jaw": (34, 0, 0),
                                                    "body": (10, 0, 0), "wing_r": (0, 0, 46),
                                                    "wing_l": (0, 0, -46)})))
poses += [(2.4, dict(fan(1.0, 2), **{"neck": (6, 0, 0)})), (3.0, fan())]
seq(darts, poses)
darts.cues.append({"at": 1.2, "name": "snap", "x": 0, "y": 3, "z": 0})

flash = R.anim("flash", 3.8)
shut_up = dict(fan(0.06, 14, 0.94), **{"neck": (30, 0, 0), "head": (22, 0, 0), "wing_r": (0, 0, 4),
                                       "eyes@s": (1, 0.2, 1)})
blaze = dict(fan(1.14, -8, 1.22), **{"neck": (-14, 0, 0), "head": (-12, 0, 0), "jaw": (38, 0, 0), "eyes@s": 1.6,
                                     "wing_r": (0, 0, 92), "wing_l": (0, 0, -92), "body@p": (0, 3, 0)})
seq(flash, [(0.0, fan()), (0.5, shut_up), (1.2, shut_up), (1.4, blaze), (1.75, blaze), (2.15, shut_up),
            (2.45, shut_up), (2.6, blaze), (2.95, blaze), (3.8, fan())])
flash.cues.append({"at": 1.4, "name": "flash", "x": 0, "y": 3.5, "z": 0})

sweep = R.anim("sweep", 3.2)
low = dict(fan(0.34, 94, 1.08), **{"body": (-4, 0, 0), "neck": (-10, 0, 0), "neck2": (12, 0, 0),
                                   "wing_r": (0, 0, 40), "wing_l": (0, 0, -40)})
seq(sweep, [
    (0.0, fan()),
    (0.5, dict(fan(0.6, 46), **{"neck": (10, 0, 0), "body@s": (1.06, 0.92, 1.06)})),
    (0.95, dict(low, **{"body@p": (0, -3, 0), "body": (6, 0, 0)})),
    (1.2, low),
    (2.6, low),
    (2.85, dict(fan(0.6, 40), **{"neck": (-6, 0, 0)})),
    (3.2, fan()),
])
# once round, turning the same way the blocks sweep
sweep.keys("turn", "rotation", [(0.0, (0, 0, 0)), (0.95, (0, -24, 0))])
spin(sweep, "turn", 1.0, 1.2, 2.6, axis=1)
sweep.key("turn", "rotation", 0.0, (0, 0, 0), "linear")
sweep.key("turn", "rotation", 0.95, (0, -24, 0), "linear")
sweep.key("turn", "rotation", 3.2, (0, 360, 0), "linear")

channel = R.anim("channel", 1.2, loop="loop")
show = []
for k in range(9):
    t = 1.2 * k / 8
    show.append((t, dict(fan(1.06, 4, 1.1, ripple=6, phase=k / 8.0),
                         **{"neck": (-12, 0, 0), "head": (-6, 18 * math.sin(TAU * k / 8), 0), "jaw": (20, 0, 0),
                            "wing_r": (0, 0, 30 + 26 * math.sin(TAU * k / 4)),
                            "wing_l": (0, 0, -30 - 26 * math.sin(TAU * k / 4))})))
seq(channel, show)

blast = R.anim("blast", 1.6)
seq(blast, [
    (0.0, fan(1.06, 4, 1.1)),
    (0.6, dict(fan(0.2, 30, 0.9), **{"neck": (26, 0, 0), "head": (20, 0, 0), "body@p": (0, -4, 0)})),
    (1.0, dict(fan(1.2, -16, 1.2), **{"neck": (-24, 0, 0), "head": (-18, 0, 0), "jaw": (46, 0, 0),
                                       "body@p": (0, 5, 0), "wing_r": (0, 0, 110), "wing_l": (0, 0, -110),
                                       "eyes@s": 1.6})),
    (1.6, fan()),
])

stunned = R.anim("stunned", 1.6, loop="loop")
droop = dict(fan(0.82, 56, 0.95), **{"neck": (22, 0, 0), "neck2": (24, 0, 0), "jaw": (22, 0, 0),
                                     "eyes@s": (1, 0.3, 1), "wing_r": (0, 0, 34), "wing_l": (0, 0, -34),
                                     "body@p": (0, -4, 0), "leg_r": (-14, 0, 10), "leg_l": (-14, 0, -10),
                                     "shin_r": (28, 0, 0), "shin_l": (28, 0, 0)})
seq(stunned, [
    (0.0, dict(droop, **{"head": (10, 0, 16), "body": (0, 0, 6)})),
    (0.4, dict(droop, **{"head": (18, 18, 0), "body": (4, 0, 0)})),
    (0.8, dict(droop, **{"head": (10, 0, -16), "body": (0, 0, -6)})),
    (1.2, dict(droop, **{"head": (4, -18, 0), "body": (-4, 0, 0)})),
    (1.6, dict(droop, **{"head": (10, 0, 16), "body": (0, 0, 6)})),
])
circle_stars(stunned)

death = R.anim("death", 2.4, loop="hold")
sat = {"body@p": (0, -18, 0), "leg_r": (-80, 0, 16), "leg_l": (-80, 0, -16), "shin_r": (130, 0, 0),
       "shin_l": (130, 0, 0), "leg_r@p": (0, -16, 0), "leg_l@p": (0, -16, 0)}
tucked = dict(sat, **dict(fan(0.5, 92, 0.92), **{"neck": (40, 0, 0), "neck2": (60, 30, 0), "head": (30, 30, 0),
                                                  "eyes@s": (1, 0.08, 1), "wing_r": (0, 0, 16),
                                                  "wing_l": (0, 0, -16)}))
seq(death, [
    (0.0, fan()),
    (0.4, dict(fan(1.15, -10, 1.15), **{"neck": (-22, 0, 0), "head": (-20, 0, 0), "jaw": (40, 0, 0),
                                         "wing_r": (0, 0, 90), "wing_l": (0, 0, -90), "turn@p": (0, 5, 0)})),
    (1.0, dict(fan(0.6, 40), **{"neck": (10, 0, 14), "neck2": (-10, 0, 14), "body@p": (0, -6, 0),
                                 "eyes@s": (1, 0.4, 1)})),
    (1.7, tucked),
    (2.4, tucked),
])

R.hide_unused(("dizzy",))

SHOTS = {"spawn": [0, 0.8, 1.45, 2.4], "idle": [0, 0.75, 1.5, 2.25], "walk": [0, 0.25, 0.5, 0.75],
         "darts": [0.55, 1.0, 1.2, 2.2], "flash": [0.5, 1.4, 2.15, 2.6], "sweep": [0.95, 1.55, 1.9, 2.25],
         "channel": [0, 0.3, 0.6, 0.9], "blast": [0.6, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.4, 1.0, 1.7, 2.4]}

if __name__ == "__main__":
    finish(R, (7, 6, 2), SHOTS, (0, 42, 4), 54, yaw=32, pitch=14)
