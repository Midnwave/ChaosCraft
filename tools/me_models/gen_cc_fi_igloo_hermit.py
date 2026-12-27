#!/usr/bin/env python3
"""The Igloo Hermit: a great snow crab that wears an igloo for its shell (cc_fi_igloo_hermit).

Front is -Z, the model's right is +X. About 3.2 blocks tall and 4.5 wide over the legs.
Times match IglooHermit.java.
"""

import os
import sys

os.environ["ME_OUT"] = "freezingice/me_attacks"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fi_kit import (SIDES, hitbox_and_shadow, icicle, new_rig, octa, run, seq, side_box,  # noqa: E402
                           spike, wave)

R = new_rig("cc_fi_igloo_hermit")

# ---------------------------------------------------------------- the crab's own body
R.bone("body", (0, 14, 0), "turn")
octa(R, "body", (0, 12, 1), 17, 4.5, "fi_chitin_dark")
R.box("body", (-11, 16, -9), (11, 21, 13), "fi_belly")
R.box("body", (-10, 7, -20), (10, 17.6, -13), "fi_chitin")
R.box("body", (-7.6, 16.6, -21), (7.6, 19, -15), "fi_chitin_pale")
for x in (-7, -2.6, 1.4, 5.4):
    R.box("body", (x, 5, -20.6), (x + 1.8, 9, -18.4), "fi_chitin_dark")
R.box("body", (-5.4, 9.4, -20.8), (5.4, 11, -20), "black")
for s, side in SIDES:
    eye = "eye_" + side
    R.bone(eye, (4.6 * s, 18, -19), "body", rotation=(-20, 0, -12 * s))
    R.box(eye, (4.6 * s - 1.2, 18, -20.2), (4.6 * s + 1.2, 28, -17.8), "fi_chitin_pale")
    R.box(eye, (4.6 * s - 3, 27, -22), (4.6 * s + 3, 33, -16), "fi_white")
    R.box(eye, (4.6 * s - 1.4, 28.4, -22.8), (4.6 * s + 1.4, 31.2, -21.8), "black")
    R.box(eye, (4.6 * s - 3.6, 32.4, -22.4), (4.6 * s + 3.6, 34.4, -15.6), "fi_chitin")

# ---------------------------------------------------------------- the igloo on its back
R.bone("house", (0, 18, 2), "body")
octa(R, "house", (0, 22, 3), 23, 4, "fi_brick")
octa(R, "house", (0, 29.6, 3), 21.4, 3.6, "fi_brick")
for side_x in (-1, 1):
    R.box("house", (side_x * 8.6, 17, -26), (side_x * 14, 33, -15), "fi_brick_dark")
R.box("house", (-14, 33, -26), (14, 38, -15), "fi_brick_dark")
R.box("house", (-10, 37.6, -26.6), (10, 40.4, -17), "fi_snow")
for x, length in ((-11, 6), (-6, 4), (7, 5), (12, 7)):
    icicle(R, "house", x, 33.4, -25, length, 2.4)
R.bone("cap", (0, 33, 3), "house")
octa(R, "cap", (0, 36.4, 3), 17.4, 3.2, "fi_brick")
octa(R, "cap", (0, 42, 3), 12.4, 2.6, "fi_brick")
octa(R, "cap", (0, 45.6, 3), 6.6, 1.4, "fi_snow")
R.box("cap", (5, 42, 8), (12, 53, 15), "fi_stone")
R.box("cap", (4, 52, 7), (13, 55, 16), "stone_dark")
R.box("cap", (6.4, 54.6, 9.4), (10.6, 55.8, 13.6), "black")
R.box("cap", (3.6, 54.6, 6.6), (8, 56.4, 10), "fi_snow")
for x, y, z, w, d in ((-14, 34.6, -8, 9, 7), (10, 34, 14, 10, 9), (-9, 41, 9, 8, 8), (15, 27, -6, 6, 9),
                      (-21, 27, 8, 5, 10), (-4, 45, -6, 7, 6)):
    R.box("house" if y < 33 else "cap", (x - w / 2, y, z - d / 2), (x + w / 2, y + 2.4, z + d / 2), "fi_snow")

# ---------------------------------------------------------------- claws: a great right one, a lesser left
for s, side in SIDES:
    k = 1.0 if s > 0 else 0.74
    arm, claw, thumb = "arm_" + side, "claw_" + side, "thumb_" + side
    R.bone(arm, (14 * s, 13, -12), "body")
    # The upper arm runs well back under the dome, so a claw thrown forward stays joined on
    side_box(R, arm, s, 12, 20.6, 9.6, 16.4, -24, 2, "fi_chitin_dark")
    side_box(R, arm, s, 13.4, 22.6, 12, 18, -22, -16, "fi_chitin")
    R.bone(claw, (19 * s, 13, -23), arm)

    def part(bone, x0, x1, y0, y1, z0, z1, mat):
        """Sizes measured from the wrist, so the lesser claw is the same shape, smaller."""
        R.box(bone, ((19 + x0 * k) * s, 13 + y0 * k, -23 + z0 * k), ((19 + x1 * k) * s, 13 + y1 * k, -23 + z1 * k), mat)

    part(claw, -5, 9, -6, 8, -15, 1, "fi_chitin")
    part(claw, -3, 7, 7, 10, -13, -2, "fi_chitin_pale")
    part(claw, -2, 8, 2, 7.4, -30, -15, "fi_chitin")
    part(claw, 0, 6, 3, 6, -35, -30, "fi_ice_pale")
    for z in (-19, -23, -27):
        part(claw, 1, 5, 0, 2.2, z, z + 2, "fi_ice_pale")
    R.bone(thumb, (19 * s + 2 * k * s, 13 - 3 * k, -23 - 14 * k), claw)
    part(thumb, -2, 7, -6.6, -1.4, -28, -13, "fi_chitin_dark")
    part(thumb, 0, 5, -6, -2.8, -33, -28, "fi_ice_pale")
    for z in (-19, -24):
        part(thumb, 0.6, 4.6, -1.4, 0.4, z, z + 2, "fi_ice_pale")
    spike(R, claw, 24 * s, 13 + 8 * k, -23 - 7 * k, 7 * k, 3.2 * k, rot=("z", -22.5 * s))

# ---------------------------------------------------------------- six legs
LEGS = []
for s, side in SIDES:
    for i, (z, spread) in enumerate(((-5, 14), (6, -8), (15, -34))):
        leg, shin = "leg_%s%d" % (side, i), "shin_%s%d" % (side, i)
        R.bone(leg, (14 * s, 13, z), "turn", rotation=(0, -spread * s, 0))
        side_box(R, leg, s, 14, 27, 11, 16, z - 2.6, z + 2.6, "fi_chitin")
        side_box(R, leg, s, 23, 29, 13, 19, z - 3, z + 3, "fi_chitin_dark")
        R.bone(shin, (27 * s, 15, z), leg)
        side_box(R, shin, s, 26, 31, 6, 17, z - 2.2, z + 2.2, "fi_chitin")
        side_box(R, shin, s, 28, 32, 0, 7, z - 1.6, z + 1.6, "fi_chitin_dark")
        LEGS.append((leg, shin, s, i))

hitbox_and_shadow(R, 46, 52, 30, 56)


# ---------------------------------------------------------------- animations
def legs(lift, swing=0.0, knee=0.0):
    """lift raises the knees, swing turns every leg toward the front, knee bends the shins out."""
    pose = {}
    for leg, shin, s, _ in LEGS:
        pose[leg] = (0, -swing * s, lift * s)
        pose[shin] = (0, 0, knee * s)
    return pose


def arms(out, up=0.0, reach=0.0, open_=0.0, size=1.0, which="rl"):
    """out swings the claws apart, up raises them, reach pushes them forward, open_ drops the thumbs."""
    pose = {}
    for s, side in SIDES:
        if side not in which:
            continue
        pose["arm_" + side] = (-up, out * s, 0)
        pose["arm_%s@p" % side] = (0, 0, -reach)
        pose["claw_%s@s" % side] = size
        pose["thumb_" + side] = (open_, 0, 0)
    return pose


def step(a, rate, lift=16, swing=15):
    """Three legs up while three push: the tripods take turns."""
    import math
    for leg, shin, s, i in LEGS:
        phase = 0.0 if (i + (s > 0)) % 2 == 0 else 0.5

        def fn(t, s=s, phase=phase):
            u = 2 * math.pi * (rate * t / a.length + phase)
            return (0, -swing * math.sin(u) * s, lift * max(0.0, math.cos(u)) * s)

        a.bake(leg, "rotation", fn, dt=0.05)


idle = R.anim("idle", 3.2, loop="loop", override=False)
wave(idle, "body", (0, 0.7, 0), rate=2, channel="position")
wave(idle, "eye_r", (6, 0, 9), rate=1)
wave(idle, "eye_l", (6, 0, -9), rate=1, phase=0.3)
wave(idle, "house", (0, 0, 1.4), rate=1, phase=0.2)
wave(idle, "arm_r", (3, 5, 0), rate=1)
wave(idle, "arm_l", (3, -5, 0), rate=1, phase=0.4)
wave(idle, "thumb_r", (8, 0, 0), rate=2, base=(8, 0, 0))
wave(idle, "thumb_l", (8, 0, 0), rate=3, base=(8, 0, 0))

walk = R.anim("walk", 1.2, loop="loop", override=False)
step(walk, 2)
wave(walk, "body", (0, 1.2, 0), rate=4, channel="position")
wave(walk, "house", (0, 0, 3), rate=2)
wave(walk, "cap", (0, 0, 2), rate=2, phase=0.2)
wave(walk, "arm_r", (4, 6, 0), rate=2)
wave(walk, "arm_l", (4, -6, 0), rate=2, phase=0.5)

HIDDEN = dict(legs(46, 0, -60), **arms(-30, -8, -20, 0, 0.45), **{"body@p": (0, -8, 0), "body": (0, 0, 0),
                                                                  "eye_r@s": 0.2, "eye_l@s": 0.2})

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, HIDDEN),
    (0.45, dict(HIDDEN, **{"house": (0, 0, 5)})),
    (0.65, dict(HIDDEN, **{"house": (0, 0, -5)})),
    (0.9, dict(HIDDEN, **{"eye_r@s": 1.2, "eye_l@s": 0.2, "body@p": (0, -6, 0)})),
    (1.15, dict(HIDDEN, **{"eye_r@s": 1.0, "eye_l@s": 1.2, "body@p": (0, -5, 0)})),
    (1.6, dict(legs(-8, 0, 6), **arms(34, 30, 4, 40), **{"body@p": (0, 6, 0), "cap@p": (0, 5, 0)})),
    (1.9, dict(legs(4), **arms(30, 36, 4, 0), **{"body@p": (0, 0, 0), "cap@p": (0, -1, 0)})),
    (2.1, dict(arms(24, 26, 2, 34))),
    (2.4, {}),
])
spawn.cues.append({"at": 1.6, "name": "roar", "x": 0, "y": 1.8, "z": 1.6})

# Left claw first, then the great right one
pinch = R.anim("pinch", 2.4)
seq(pinch, [
    (0.0, {}),
    (0.55, dict(arms(44, 34, -3, 44, which="l"), **arms(12, 10, -2, 20, which="r"),
                **{"body": (-4, -9, 0), "body@p": (0, 2, 2)})),
    (0.98, dict(arms(58, 36, -4, 52, 1.15, which="l"), **arms(16, 14, -2, 20, which="r"),
                **{"body": (-5, -12, 0), "body@p": (0, 2, 3)})),
    (1.1, dict(arms(-10, 2, 15, 2, 1.6, which="l"), **arms(48, 34, -4, 48, which="r"),
               **{"body": (6, 10, 0), "body@p": (0, -2, -3), "cap": (0, 0, -4)})),
    (1.3, dict(arms(-34, 0, 11, 2, 1.5, which="l"), **arms(58, 38, -4, 52, 1.15, which="r"),
               **{"body": (4, 16, 0), "body@p": (0, -1, -1)})),
    (1.56, dict(arms(-18, 4, 4, 0, which="l"), **arms(62, 40, -4, 54, 1.2, which="r"),
                **{"body": (-4, 16, 0), "body@p": (0, 2, 2)})),
    (1.7, dict(arms(8, 6, 0, 16, which="l"), **arms(-8, 0, 16, 2, 1.6, which="r"),
               **{"body": (7, -12, 0), "body@p": (0, -2, -4), "cap": (0, 0, 5)})),
    (1.9, dict(arms(10, 6, 0, 16, which="l"), **arms(-38, -2, 11, 2, 1.45, which="r"),
               **{"body": (4, -18, 0), "body@p": (0, -1, -1)})),
    (2.4, {}),
], interp="linear")
pinch.cues.append({"at": 1.1, "name": "snap", "x": -1.5, "y": 0.8, "z": 2.5})
pinch.cues.append({"at": 1.7, "name": "snap", "x": 1.5, "y": 0.8, "z": 2.5})

# Sidles low and fast with its claws up; the script turns it sideways to where it is going
barge = R.anim("barge", 3.0)
import math  # noqa: E402

for leg, shin, s, i in LEGS:
    phase = 0.0 if (i + (s > 0)) % 2 == 0 else 0.5
    for n in range(61):
        t = n * 0.05
        run_ = 1.0 if 1.1 <= t <= 2.2 else 0.0
        u = 2 * math.pi * (t / 0.3 + phase)
        ready = max(0.0, min(1.0, t / 0.8)) * max(0.0, min(1.0, (2.9 - t) / 0.5))
        barge.key(leg, "rotation", t, (0, -20 * math.sin(u) * s * run_,
                                       (-10 * ready + 24 * max(0.0, math.cos(u)) * run_) * s), "linear")
seq(barge, [
    (0.0, {}),
    (0.6, dict(arms(36, 40, -2, 40), **{"body": (0, 0, 8), "body@p": (-4, 2, 0)})),
    (0.98, dict(arms(44, 46, -2, 52, 1.2), **{"body": (0, 0, 12), "body@p": (-6, 3, 0), "cap": (0, 0, 6)})),
    (1.15, dict(arms(40, 44, 0, 50, 1.2), **{"body": (0, 0, -11), "body@p": (3, -3, 0), "cap": (0, 0, -6)})),
    (2.2, dict(arms(40, 44, 0, 50, 1.2), **{"body": (0, 0, -11), "body@p": (3, -3, 0), "cap": (0, 0, -6)})),
    (2.4, dict(arms(20, 24, 0, 20), **{"body": (0, 0, 9), "body@p": (-2, 0, 0), "cap": (0, 0, 8)})),
    (3.0, {}),
])
barge.cues.append({"at": 1.1, "name": "swoop", "x": 0, "y": 0.5, "z": 0})

# Crouches, springs (the script lifts it) and lands flat
drop = R.anim("drop", 3.0)
seq(drop, [
    (0.0, {}),
    (0.6, dict(legs(20, 0, -18), **arms(26, -2, -4, 14), **{"body@p": (0, -6, 0), "cap": (-5, 0, 0)})),
    (0.92, dict(legs(24, 0, -22), **arms(30, -2, -5, 14), **{"body@p": (0, -8, 0), "house": (0, 0, 3)})),
    (1.1, dict(legs(-30, 0, 26), **arms(44, 40, 0, 50), **{"body@p": (0, 6, 0), "cap@p": (0, -2, 0)})),
    (1.28, dict(legs(12, 0, -16), **arms(52, 44, 0, 50, 1.15), **{"body@p": (0, 6, 0), "cap@p": (0, 7, 0)})),
    (1.45, dict(legs(26, 0, -30), **arms(58, -6, 8, 0, 1.25), **{"body@p": (0, -9, 0), "cap@p": (0, -3, 0),
                                                                 "house@s": (1.1, 0.86, 1.1)})),
    (1.7, dict(legs(12, 0, -12), **arms(36, 4, 4, 20), **{"body@p": (0, -4, 0), "cap@p": (0, 3, 0),
                                                         "house@s": (0.97, 1.05, 0.97)})),
    (2.0, dict(legs(16, 0, -16), **arms(30, 2, 2, 20), **{"body@p": (0, -5, 0)})),
    (3.0, {}),
])
drop.cues.append({"at": 1.45, "name": "thud", "x": 0, "y": 0, "z": 0})

# Coughs snow out of its chimney, four lumps in a line
lob = R.anim("lob", 2.6)
back = dict(arms(30, 30, -4, 40), **{"body": (-9, 0, 0), "body@p": (0, -2, 3), "cap": (-12, 0, 0),
                                     "cap@s": (1.1, 0.86, 1.1), "eye_r": (14, 0, 0), "eye_l": (14, 0, 0)})
seq(lob, [
    (0.0, {}),
    (0.7, back),
    (1.05, dict(back, **{"cap@s": (1.18, 0.76, 1.18)})),
    (1.2, dict(arms(14, 10, 8, 10), **{"body": (13, 0, 0), "body@p": (0, -1, -4), "cap": (16, 0, 0),
                                       "cap@s": (0.9, 1.2, 0.9), "cap@p": (0, 4, 0)})),
    (1.35, dict(back, **{"body": (-4, 0, 0), "cap@s": (1.1, 0.88, 1.1)})),
    (1.5, dict(arms(14, 10, 8, 10), **{"body": (12, 0, 0), "cap": (14, 0, 0), "cap@s": (0.92, 1.18, 0.92),
                                       "cap@p": (0, 3, 0)})),
    (1.65, dict(back, **{"body": (-3, 0, 0), "cap@s": (1.08, 0.9, 1.08)})),
    (1.8, dict(arms(14, 10, 8, 10), **{"body": (11, 0, 0), "cap": (12, 0, 0), "cap@s": (0.93, 1.15, 0.93),
                                       "cap@p": (0, 3, 0)})),
    (2.6, {}),
], interp="linear")
lob.cues.append({"at": 1.2, "name": "puff", "x": 0.6, "y": 3.4, "z": 0})

# Pulled right in: just an igloo
channel = R.anim("channel", 1.6, loop="loop")
seq(channel, [
    (0.0, HIDDEN),
    (0.8, dict(HIDDEN, **{"house@s": (1.015, 0.985, 1.015)})),
    (1.6, HIDDEN),
])

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, HIDDEN),
    (0.55, dict(legs(-18, 0, 20), **arms(64, 52, 0, 56, 1.3), **{"body@p": (0, 8, 0), "cap@p": (0, 9, 0),
                                                                 "body": (-12, 0, 0)})),
    (1.0, dict(legs(20, 0, -24), **arms(-24, 56, 8, 0, 1.5), **{"body@p": (0, -6, 0), "cap@p": (0, -2, 0),
                                                               "house@s": (1.12, 0.9, 1.12)})),
    (1.5, {}),
])
blast.cues.append({"at": 1.0, "name": "clap", "x": 0, "y": 2.5, "z": 1.5})

# Knocked out of its house: the soft back shows
stunned = R.anim("stunned", 1.6, loop="loop")
bare = dict(legs(-6, 0, 22), **arms(34, -3, 0, 10), **{"body@p": (0, -6, 0), "house": (-6, 0, -34),
                                                        "house@p": (-20, -3, 8), "eye_r": (30, 0, -34),
                                                        "eye_l": (46, 0, 30)})
seq(stunned, [
    (0.0, bare),
    (0.4, dict(bare, **{"eye_r": (20, 0, -20), "eye_l": (30, 0, 44), "body": (0, 0, 4), "house": (-6, 0, -31)})),
    (0.8, bare),
    (1.2, dict(bare, **{"eye_r": (40, 0, -46), "eye_l": (24, 0, 18), "body": (0, 0, -4), "house": (-6, 0, -37)})),
    (1.6, bare),
])

death = R.anim("death", 2.2, loop="hold")
flat = dict(legs(-4, 0, 34), **arms(46, -3, -2, 12), **{"body@p": (0, -8, 0), "house": (-4, 0, -24),
                                                          "house@p": (-14, -8, 6), "house@s": (1.06, 0.82, 1.06),
                                                          "cap": (10, 0, -52), "cap@p": (-18, -5, 0),
                                                          "eye_r": (80, 0, -30), "eye_l": (86, 0, 30)})
seq(death, [
    (0.0, {}),
    (0.45, dict(legs(-24, 0, 24), **arms(50, 56, 0, 58, 1.2), **{"body@p": (0, 8, 0), "cap@p": (0, 10, 0)})),
    (0.9, dict(legs(6), **arms(20, 6, 0, 30), **{"body@p": (0, -4, 0), "house": (0, 0, -12),
                                                 "cap": (0, 0, -20), "cap@p": (-6, 4, 0)})),
    (1.5, flat),
    (2.2, flat),
])
death.cues.append({"at": 1.4, "name": "thud", "x": 0, "y": 0, "z": 0})

SHOTS = {"spawn": [0, 0.9, 1.6, 2.1], "idle": [0, 1.0], "walk": [0, 0.15, 0.3], "pinch": [0.55, 0.98, 1.1, 1.56, 1.7],
         "barge": [0.6, 0.98, 1.25, 1.7, 2.4], "drop": [0.92, 1.28, 1.45, 1.7], "lob": [0.7, 1.05, 1.2, 1.5],
         "channel": [0], "blast": [0.55, 1.0], "stunned": [0, 0.4], "death": [0.45, 0.9, 2.2]}

if __name__ == "__main__":
    run(R, (7, 5, 1.5), SHOTS, (0, 26, -6), 52, yaw=34, pitch=18)
