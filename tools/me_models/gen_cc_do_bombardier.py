#!/usr/bin/env python3
"""The Brimstone Bombardier: a beetle the size of a cart that brews sulphur in its belly and fires it
from a mortar in its tail (cc_do_bombardier).

Front is -Z, the model's right is +X. About 3.5 blocks tall and 5 long. Times match Bombardier.java.
"""

import os
import sys

os.environ["ME_OUT"] = "doom"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_do_kit import (SIDES, bob, finish, hide, hitbox_and_shadow, merge, new_rig, octa,  # noqa: E402
                           seq, side_box, wave, wobble)

R = new_rig("cc_do_bombardier")

# ---------------------------------------------------------------- body
R.bone("body", (0, 22, 2), "turn")
R.box("body", (-15, 15, -2), (15, 31, 26), "do_beetle_dark")
R.box("body", (-11, 17, 25), (11, 29, 32), "do_beetle_dark")
for z in (3, 11, 19):                                                               # sulphur belly bands
    R.box("body", (-15.8, 14.2, z), (15.8, 19, z + 4.6), "do_sulfur")
    R.box("body", (-13, 13.4, z + 0.8), (13, 14.6, z + 3.8), "do_acid")
R.box("body", (-13, 17, -16), (13, 33, -1), "do_beetle")                             # thorax
R.box("body", (-10, 32, -13), (10, 36, -3), "do_beetle")
R.box("body", (-13.6, 23, -10), (13.6, 26, -6), "do_sulfur")
R.box("body", (-2, 35.6, -13), (2, 37.6, -3), "do_beetle_dark")

# the wing cases, one each side, and the thin wings under them
for s, side in SIDES:
    case = "elytra_" + side
    R.bone(case, (1.5 * s, 35, -1), "body")
    side_box(R, case, s, 0.6, 18, 29, 37, -1, 28, "do_beetle")
    side_box(R, case, s, 0.6, 13, 36.6, 41, 2, 24, "do_beetle")
    side_box(R, case, s, 2, 14, 28, 35, 27.6, 33, "do_beetle")
    side_box(R, case, s, 0.6, 9, 40.6, 44, 6, 20, "do_beetle")
    side_box(R, case, s, 17.4, 19, 27, 31, 1, 25, "do_beetle_dark")
    for x, y, z, w in ((5, 44, 9, 5), (5, 44, 17, 3.4), (11.4, 40.8, 4.6, 4), (10.6, 40.8, 21, 4.4), (15.6, 36.8, 13, 3.4)):
        side_box(R, case, s, x - w / 2, x + w / 2, y, y + 1, z - w / 2, z + w / 2, "do_sulfur")
    side_box(R, case, s, 0.4, 1.8, 41, 44.6, 2, 24, "do_sulfur")
    wing = "wing_" + side
    R.bone(wing, (2 * s, 32, 2), "body")
    side_box(R, wing, s, 2, 30, 31.6, 32.2, 2, 14, "do_violet")
    side_box(R, wing, s, 4, 26, 31.6, 32.2, 13.6, 24, "do_violet")

# ---------------------------------------------------------------- head, horn and jaws
R.bone("head", (0, 24, -16), "body")
R.box("head", (-10, 16, -30), (10, 30, -15), "do_beetle")
R.box("head", (-7, 29, -27), (7, 32, -17), "do_beetle_dark")
for s, side in SIDES:
    side_box(R, "head", s, 7, 12, 22, 28, -30.6, -24, "amber")
    side_box(R, "head", s, 9, 11, 23, 27, -31, -30.4, "black")
    ant = "antenna_" + side
    R.bone(ant, (6 * s, 29, -28), "head", rotation=(0, -34 * s, 0))
    side_box(R, ant, s, 5.2, 6.8, 29, 37, -29.2, -27.6, "do_beetle_dark", rot=("x", 22.5))
    side_box(R, ant, s, 5.2, 6.8, 35, 36.6, -38, -30, "do_beetle_dark")
    side_box(R, ant, s, 4.8, 7.2, 34.6, 37.4, -40.6, -37.6, "do_sulfur")
    jaw = "mand_" + side
    R.bone(jaw, (6 * s, 18, -29), "head")
    side_box(R, jaw, s, 4.4, 8.4, 15.6, 20, -40, -29, "do_horn")
    side_box(R, jaw, s, 2, 5, 15.8, 19.6, -44, -39.4, "do_horn")
R.box("head", (-4.6, 28, -33), (4.6, 36, -23), "do_beetle")                          # horn
R.box("head", (-3.6, 33, -40), (3.6, 42, -31), "do_beetle")
R.box("head", (-2.8, 39, -45), (2.8, 51, -38), "do_beetle_dark")
R.box("head", (-7, 48, -44), (-1.6, 55, -39), "do_sulfur")
R.box("head", (1.6, 48, -44), (7, 55, -39), "do_sulfur")
R.box("head", (-1.2, 40, -46), (1.2, 46, -44), "do_acid")
# ---------------------------------------------------------------- the mortar in its tail
R.bone("nozzle", (0, 24, 29), "body", rotation=(42, 0, 0))
octa(R, "nozzle", (0, 28, 29), 7, 5, "do_beetle_dark")
octa(R, "nozzle", (0, 35, 29), 5.6, 4, "iron_dark")
octa(R, "nozzle", (0, 39.6, 29), 7.4, 1.6, "iron_band")
octa(R, "nozzle", (0, 41.4, 29), 4.8, 0.4, "do_lava")
R.bone("jet", (0, 42, 29), "nozzle")
for x, y, z, r in ((0, 47, 29, 7), (3, 56, 27, 9), (-3, 66, 31, 11), (1, 78, 29, 12)):
    R.cbox("jet", (x, y, z), (r, r, r), "do_acid", rot=("y", 45))
    R.cbox("jet", (x, y + 1, z), (r * 0.55, r * 1.2, r * 0.55), "do_lava")

# ---------------------------------------------------------------- six legs
LEGS = []
for s, side in SIDES:
    for n, (z, spread) in enumerate(((-11, 30), (4, 0), (19, -30))):
        leg = "leg_%d%s" % (n, side)
        R.bone(leg, (12 * s, 18, z), "turn", rotation=(0, spread * s, 0))
        side_box(R, leg, s, 11, 26, 17, 23, z - 3, z + 3, "do_beetle", rot=("z", 22.5 * s), origin=(12 * s, 20, z))
        side_box(R, leg, s, 22, 27, 2, 27, z - 2.4, z + 2.4, "do_beetle_dark", rot=("z", 22.5 * s),
                 origin=(24.5 * s, 25, z))
        side_box(R, leg, s, 22.6, 26.4, 21.4, 27.4, z - 2.8, z + 2.8, "do_sulfur", rot=("z", 22.5 * s),
                 origin=(24.5 * s, 25, z))
        side_box(R, leg, s, 30, 40, 0, 4, z - 2.4, z + 2.4, "do_horn")
        LEGS.append((leg, s, n))

hitbox_and_shadow(R, 40, 44, 28, 64)

# ---------------------------------------------------------------- animations


def rest_y(s, n):
    return (30, 0, -30)[n] * s


def legs(lift=0.0, out=0.0, swing=(0, 0, 0)):
    """All six legs: pushed out by `out` degrees, lifted, and swung per pair."""
    pose = {}
    for leg, s, n in LEGS:
        pose[leg] = (0, swing[n] * s, out * s)
        pose[leg + "@p"] = (0, lift, 0)
    return pose


def cases(up, out):
    """The wing cases opened: raised by `up` degrees and flared by `out`."""
    return {"elytra_r": (0, -out, up), "elytra_l": (0, out, -up)}


def buzz(anim, t0, t1, up=22.0):
    """Wings out and beating between two times."""
    n = 0
    t = t0
    while t <= t1 + 1e-6:
        a = up if n % 2 else -10
        anim.key("wing_r", "rotation", round(t, 3), (0, -14, a), "linear")
        anim.key("wing_l", "rotation", round(t, 3), (0, 14, -a), "linear")
        anim.key("wing_r", "scale", round(t, 3), (1, 1, 1), "step")
        anim.key("wing_l", "scale", round(t, 3), (1, 1, 1), "step")
        t += 0.07
        n += 1
    for bone in ("wing_r", "wing_l"):
        if t0 > 0.01:
            anim.key(bone, "scale", 0.0, (0, 0, 0), "step")
        anim.key(bone, "scale", round(t, 3), (0, 0, 0), "step")


idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "body", 0.8, rate=1)
idle.bake("head", "rotation", lambda t: (4 * wobble(t, 2.4, 1), 7 * wobble(t, 2.4, 1, 0.25), 0), dt=0.1)
wave(idle, "antenna_r", (10, 9, 0), rate=2)
wave(idle, "antenna_l", (10, -9, 0), rate=2, phase=0.3)
wave(idle, "mand_r", (0, 10, 0), rate=2)
wave(idle, "mand_l", (0, -10, 0), rate=2)
wave(idle, "nozzle", (3, 0, 0), rate=2, phase=0.5)

walk = R.anim("walk", 0.8, loop="loop", override=False)
for leg, s, n in LEGS:
    phase = 0.0 if (n + (s > 0)) % 2 == 0 else 0.5
    walk.bake(leg, "rotation", lambda t, s=s, phase=phase: (0, 20 * s * wobble(t, 0.8, 1, phase), 0), dt=0.05)
    walk.bake(leg, "position", lambda t, phase=phase: (0, 4 * max(0.0, wobble(t, 0.8, 1, phase + 0.25)), 0), dt=0.05)
bob(walk, "body", 1.2, rate=2)
walk.bake("body", "rotation", lambda t: (0, 4 * wobble(t, 0.8, 1), 0), dt=0.05)
wave(walk, "antenna_r", (12, 0, 0), rate=2)
wave(walk, "antenna_l", (12, 0, 0), rate=2, phase=0.5)

SUNK = merge(legs(2, -20), {"turn@p": (0, -48, 0)})
spawn = R.anim("spawn", 2.2)
seq(spawn, [
    (0.0, SUNK),
    (0.55, merge(SUNK, {"turn@p": (0, -18, 0)})),
    (0.95, merge(legs(0, 6), {"turn@p": (0, 2, 0), "head": (-12, 0, 0)})),
    (1.2, merge(legs(), cases(46, 34), {"head": (-26, 0, 0), "mand_r": (0, 34, 0), "mand_l": (0, -34, 0),
                                       "nozzle": (-24, 0, 0), "body": (-6, 0, 0)})),
    (1.75, merge(legs(), cases(40, 30), {"head": (-20, 0, 0), "mand_r": (0, 26, 0), "mand_l": (0, -26, 0)})),
    (2.2, {}),
])
buzz(spawn, 1.2, 1.75)
spawn.cues.append({"at": 1.2, "name": "roar", "x": 0, "y": 1.5, "z": 1.8})

# head down, then the horn tossed up
gore = R.anim("gore", 2.4)
down = merge(legs(0, 8, (8, 0, -8)), {"head": (30, 0, 0), "body": (9, 0, 0), "body@p": (0, -5, 0),
                                      "turn@p": (0, 0, 7), "mand_r": (0, 30, 0), "mand_l": (0, -30, 0)})
toss = merge(legs(0, 2, (-16, 0, 16)), {"head": (-44, 0, 0), "body": (-16, 0, 0), "body@p": (0, 5, 0),
                                        "turn@p": (0, 3, -10), "mand_r": (0, -6, 0), "mand_l": (0, 6, 0)})
seq(gore, [(0.0, {}), (0.6, down), (1.0, merge(down, {"head": (34, 0, 0), "turn@p": (0, 0, 9)})), (1.2, toss),
           (1.55, merge(toss, {"head": (-36, 0, 0)})), (2.4, {})])
gore.cues.append({"at": 1.2, "name": "whoosh", "x": 0, "y": 1.6, "z": 2.4})

# turns its back and hoses the yard
spray = R.anim("spray", 3.4)


def aimed(yaw, up=40, pump=1.0):
    return merge(legs(0, 12), cases(up, 26), {"turn": (0, yaw, 0), "body": (16, 0, 0), "nozzle": (-50, 0, 0),
                                              "nozzle@s": pump, "head": (12, 0, 0), "body@p": (0, -2, 0)})


seq(spray, [
    (0.0, {"jet@s": 0.0}),
    (0.45, merge(aimed(100, 30), {"jet@s": 0.0})),
    (0.85, merge(aimed(200), {"jet@s": 0.0, "nozzle@s": (1.25, 0.8, 1.25)})),
    (1.15, merge(aimed(200, 46), {"jet@s": 0.0, "nozzle@s": (1.3, 0.75, 1.3)})),
    (1.2, merge(aimed(200), {"jet@s": 0.8, "nozzle@s": (0.85, 1.3, 0.85)})),
    (1.55, merge(aimed(190), {"jet@s": 1.1})),
    (1.9, merge(aimed(180), {"jet@s": 0.9, "nozzle@s": (1.1, 0.95, 1.1)})),
    (2.25, merge(aimed(170), {"jet@s": 1.1})),
    (2.6, merge(aimed(160), {"jet@s": 0.9})),
    (2.75, merge(aimed(160), {"jet@s": 0.0})),
    (3.4, {"turn": (0, 0, 0), "jet@s": 0.0}),
], "linear")
spray.cues.append({"at": 1.2, "name": "whoosh", "x": 0, "y": 1.5, "z": -1.5})

# three shells lobbed, one after another
mortar = R.anim("mortar", 3.2)
brace = merge(legs(0, 14), cases(52, 20), {"body": (-6, 0, 0), "body@p": (0, -4, 0), "nozzle": (34, 0, 0),
                                           "head": (14, 0, 0)})
frames = [(0.0, {"jet@s": 0.0}), (0.55, merge(brace, {"jet@s": 0.0}))]
for at in (0.9, 1.15, 1.4):
    frames += [(at - 0.1, merge(brace, {"nozzle@s": (1.25, 0.8, 1.25), "jet@s": 0.0})),
               (at, merge(brace, {"nozzle@s": (0.82, 1.35, 0.82), "body@p": (0, -8, 0), "jet@s": 0.7})),
               (at + 0.08, merge(brace, {"nozzle@s": 1.0, "jet@s": 0.0}))]
frames += [(2.3, merge(brace, {"jet@s": 0.0})), (3.2, {"jet@s": 0.0})]
seq(mortar, frames, "linear")
mortar.cues.append({"at": 0.9, "name": "clang", "x": 0, "y": 2.5, "z": -1.8})

# takes off and comes down on the far end of its run
dive = R.anim("dive", 2.8)
airborne = merge(legs(3, -16, (-20, 6, 20)), cases(62, 40))
seq(dive, [
    (0.0, {}),
    (0.5, merge(legs(0, 16), cases(40, 24), {"body@p": (0, -6, 0), "head": (10, 0, 0)})),
    (1.2, merge(airborne, {"turn@p": (0, 34, 0), "turn": (-14, 0, 0)})),
    (1.6, merge(airborne, {"turn@p": (0, 40, 0), "turn": (16, 0, 0), "head": (16, 0, 0)})),
    (2.0, merge(legs(0, 22), cases(50, 30), {"turn@p": (0, 0, 0), "turn": (6, 0, 0), "body@p": (0, -8, 0),
                                             "head": (20, 0, 0)})),
    (2.25, merge(legs(0, 10), cases(20, 12), {"body@p": (0, 1, 0)})),
    (2.8, {}),
])
buzz(dive, 0.55, 2.0, 28)
dive.cues.append({"at": 2.0, "name": "clang", "x": 0, "y": 0, "z": 1.0})

# rolling out sulphur bombs
channel = R.anim("channel", 1.6, loop="loop")
low = merge(legs(0, 16), {"body": (-12, 0, 0), "body@p": (0, -3, 0), "head": (20, 0, 0), "nozzle": (-44, 0, 0)})
seq(channel, [
    (0.0, merge(low, cases(24, 14), {"nozzle@s": 1.0})),
    (0.4, merge(low, cases(40, 20), {"nozzle@s": (1.35, 0.75, 1.35), "head": (24, 10, 0)})),
    (0.55, merge(low, cases(30, 18), {"nozzle@s": (0.85, 1.3, 0.85), "body@p": (0, -5, 0)})),
    (1.2, merge(low, cases(36, 18), {"nozzle@s": (1.15, 0.9, 1.15), "head": (24, -10, 0)})),
    (1.6, merge(low, cases(24, 14), {"nozzle@s": 1.0})),
])

blast = R.anim("blast", 1.5)
swell = merge(legs(0, 10), cases(70, 40), {"body": (-14, 0, 0), "body@p": (0, 4, 0), "head": (-30, 0, 0),
                                           "nozzle": (20, 0, 0), "nozzle@s": (1.4, 0.8, 1.4), "jet@s": 0.0})
seq(blast, [
    (0.0, {"jet@s": 0.0}), (0.65, swell), (0.86, merge(swell, {"nozzle@s": (1.5, 0.7, 1.5)})),
    (1.0, merge(legs(0, 26), cases(30, 30), {"body@p": (0, -9, 0), "body": (6, 0, 0), "nozzle@s": (0.75, 1.5, 0.75),
                                             "jet@s": 1.6, "head": (10, 0, 0)})),
    (1.5, {"jet@s": 0.0}),
])
blast.cues.append({"at": 1.0, "name": "clang", "x": 0, "y": 1.0, "z": -1.0})

# flat on its belly, cases sprung, seeing stars
stunned = R.anim("stunned", 1.8, loop="loop")
flat = merge(legs(2, 30, (26, -4, -26)), {"body@p": (0, -12, 0), "nozzle": (-20, 0, 0), "jet@s": 0.0})
seq(stunned, [
    (0.0, merge(flat, cases(52, 28), {"head": (16, 14, 8), "body": (0, 0, 4), "antenna_r": (30, 0, 0),
                                      "antenna_l": (16, 0, 0)})),
    (0.45, merge(flat, cases(38, 22), {"head": (20, 0, 0), "body": (3, 0, 0), "antenna_r": (16, 0, 0),
                                       "antenna_l": (34, 0, 0)})),
    (0.9, merge(flat, cases(52, 28), {"head": (16, -14, -8), "body": (0, 0, -4), "antenna_r": (34, 0, 0),
                                      "antenna_l": (20, 0, 0)})),
    (1.35, merge(flat, cases(40, 22), {"head": (20, 0, 0), "body": (-3, 0, 0), "antenna_r": (18, 0, 0),
                                       "antenna_l": (30, 0, 0)})),
    (1.8, merge(flat, cases(52, 28), {"head": (16, 14, 8), "body": (0, 0, 4), "antenna_r": (30, 0, 0),
                                      "antenna_l": (16, 0, 0)})),
])

death = R.anim("death", 2.4, loop="hold")
over = merge(legs(0, 46, (10, 0, -10)), cases(30, 24), {"turn": (0, 0, 176), "turn@p": (0, 44, 0),
                                                        "head": (24, 10, 0), "nozzle": (-30, 0, 0), "jet@s": 0.0})
seq(death, [
    (0.0, {"jet@s": 0.0}),
    (0.45, merge(cases(68, 40), {"head": (-30, 0, 0), "body@p": (0, 3, 0), "jet@s": 0.9, "nozzle@s": 1.2})),
    (0.8, merge(legs(1, 12), {"body@p": (0, -6, 0), "turn": (0, 0, -16), "jet@s": 0.0})),
    (1.2, merge(legs(0, 20), cases(40, 30), {"turn": (0, 0, 84), "turn@p": (0, 34, 0), "jet@s": 0.0})),
    (1.6, over),
    (1.85, merge(over, legs(0, 62, (20, 6, -16)))),
    (2.1, merge(over, legs(0, 58, (6, -4, -6)))),
    (2.4, merge(over, legs(0, 72, (14, 0, -14)))),
])
death.cues.append({"at": 1.6, "name": "clang", "x": 0, "y": 0.3, "z": 0})

hide(R, "jet", "wing_r", "wing_l")

SHOTS = {"spawn": [0, 0.55, 0.95, 1.2, 1.75], "idle": [0, 0.6, 1.2], "walk": [0, 0.2, 0.4],
         "gore": [0.6, 1.0, 1.2, 1.55], "spray": [0.45, 0.85, 1.2, 1.9, 2.6], "mortar": [0.55, 0.8, 0.9, 1.4, 2.3],
         "dive": [0.5, 1.2, 1.6, 2.0, 2.25], "channel": [0, 0.4, 0.55], "blast": [0.65, 1.0],
         "stunned": [0, 0.45, 0.9], "death": [0.45, 1.2, 1.6, 2.4]}

if __name__ == "__main__":
    finish(R, (6, 6, 2), SHOTS, (0, 30, -2), 52, yaw=38, pitch=20)
