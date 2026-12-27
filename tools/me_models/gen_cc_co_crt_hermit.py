#!/usr/bin/env python3
"""The Tube Hermit: a crab that has moved into a dead computer monitor (cc_co_crt_hermit).

Front is -Z, the model's right (+X) carries the big claw. About 3.6 blocks tall. Times match CrtHermit.java.
"""

import os
import sys

os.environ["ME_OUT"] = "corruption"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_co_kit import (SIDES, finish, gait, hitbox_and_shadow, new_rig, octa, seq, side_box,  # noqa: E402
                           wave, bob)

R = new_rig("cc_co_crt_hermit")

# ---------------------------------------------------------------- the shell: a monitor
R.bone("shell", (0, 22, 8), "turn")
R.box("shell", (-22, 23, -5), (22, 57, 22), "plastic")
R.box("shell", (-22, 53, -9), (22, 57, -5), "plastic")                        # bezel
R.box("shell", (-22, 23, -9), (22, 29, -5), "plastic")
R.box("shell", (-22, 29, -9), (-17, 53, -5), "plastic")
R.box("shell", (17, 29, -9), (22, 53, -5), "plastic")
R.box("shell", (-17, 29, -7), (17, 53, -4.6), "screen")
R.box("shell", (-16, 24.5, -9.8), (-12, 27.5, -9), "casing")                   # knobs and a power lamp
R.box("shell", (-9, 24.5, -9.8), (-5, 27.5, -9), "casing")
R.box("shell", (13, 25, -9.6), (16, 27, -9), "limeglow")
for x, y, length, turn in ((-17, 50, 9, -45), (-12, 45.5, 8, -22.5), (-15, 49.5, 5, 45), (8, 31.5, 8, 22.5),
                           (13, 34, 6, -45)):
    R.box("shell", (x, y, -7.8), (x + length, y + 0.7, -7), "black", rot=("z", turn))
R.box("shell", (-16, 27, 22), (16, 52, 31), "plastic_dark")                    # the tube's hump
R.box("shell", (-10, 31, 31), (10, 46, 39), "casing_dark")
for x in range(-17, 14, 6):
    R.box("shell", (x, 56.6, 2), (x + 3.4, 57.8, 18), "casing_dark")
R.box("shell", (-20.5, 57, -6), (-14, 60, 2), "crab_dark")                    # a chipped corner with growth
R.box("shell", (-22.5, 50, 6), (-20, 58, 14), "fungus")
R.box("shell", (-24, 53, 8), (-22, 57, 12), "magglow")
for x, m in ((-7, "cord_red"), (0, "cord"), (6, "cord_blue")):
    R.box("shell", (x, 20, 34), (x + 2.6, 36, 36.6), m)
    R.box("shell", (x, 18, 36), (x + 2.6, 21, 46), m)

R.bone("face", (0, 41, -8), "shell")
for s, side in SIDES:
    side_box(R, "face", s, 4.5, 11.5, 42, 48, -8.2, -7.2, "limeglow")
    side_box(R, "face", s, 6.5, 9, 43, 46, -8.6, -8.2, "black")
for i, y in enumerate((34, 36, 34, 36, 34)):
    R.box("face", (-10 + i * 4, y, -8.2), (-6 + i * 4, y + 2, -7.4), "limeglow")
R.bone("facex", (0, 41, -8), "shell")
for s, side in SIDES:
    for turn in (45, -45):
        R.box("facex", (8 * s - 5.5, 44, -8.9), (8 * s + 5.5, 46.4, -8.1), "redglow", rot=("z", turn))
R.box("facex", (-9, 34, -8.8), (9, 36.4, -8.2), "redglow")
R.bone("glare", (0, 41, -10), "shell")
R.box("glare", (-19, 27, -10.6), (19, 55, -10), "white")

# ---------------------------------------------------------------- the crab under it
R.bone("body", (0, 16, 0), "turn")
R.box("body", (-14, 9, -13), (14, 22, 12), "crab")
R.box("body", (-11, 20, -17), (11, 25, -3), "crab_dark")
R.box("body", (-12, 7, -12), (12, 10, 10), "crab_pale")
for x in (-9, -3, 3):
    R.box("body", (x, 24.6, -15), (x + 4, 26.6, -10), "crab")
for s, side in SIDES:
    side_box(R, "body", s, 2, 7, 6, 13, -17, -13, "crab_dark", rot=("z", 22.5 * s))
    stalk = "stalk_" + side
    R.bone(stalk, (6 * s, 21, -16), "body", rotation=(14, 0, -16 * s))
    side_box(R, stalk, s, 5, 7.4, 21, 31, -17.2, -14.8, "crab_pale")
    side_box(R, stalk, s, 3.6, 8.8, 30, 35.4, -19, -13.6, "black")
    side_box(R, stalk, s, 4.4, 6.4, 33, 35, -19.4, -19, "white")

# ---------------------------------------------------------------- claws: a big right one and a small left one
for s, side, k in ((1, "r", 1.0), (-1, "l", 0.68)):
    arm, fore, hand, pinch = "arm_" + side, "fore_" + side, "hand_" + side, "pinch_" + side
    R.bone(arm, (13 * s, 15, -9), "body")
    side_box(R, arm, s, 11, 11 + 8 * k, 15 - 4 * k, 15 + 4 * k, -20, -7, "crab_dark")
    R.bone(fore, (16 * s, 15, -19), arm)
    side_box(R, fore, s, 13, 13 + 10 * k, 15 - 5 * k, 15 + 5 * k, -29, -17, "crab")
    side_box(R, fore, s, 12.6, 13.4 + 10 * k, 15 - 2 * k, 15 + 2 * k, -26, -22, "crab_dark")
    R.bone(hand, (18 * s, 15, -28), fore)
    side_box(R, hand, s, 18 - 7 * k, 18 + 12 * k, 15 - 7 * k, 15 + 9 * k, -28 - 18 * k, -27, "crab")
    side_box(R, hand, s, 18 - 5 * k, 18 + 10 * k, 15 + 9 * k, 15 + 10.6 * k, -28 - 15 * k, -30, "crab_dark")
    side_box(R, hand, s, 18 - 6 * k, 18 + 3 * k, 15 - 6 * k, 15 - 1 * k, -28 - 30 * k, -28 - 17 * k, "crab_pale")
    for i in range(3):
        z = -28 - (21 + i * 3.4) * k
        side_box(R, hand, s, 18 - 3 * k, 18 - 1 * k, 15 - 1.4 * k, 15 + 1 * k, z, z + 1.4, "antler")
    R.bone(pinch, (23 * s, 15 + 5 * k, -28 - 17 * k), hand)
    side_box(R, pinch, s, 18 - 2 * k, 18 + 11 * k, 15 + 2 * k, 15 + 8 * k, -28 - 30 * k, -28 - 16 * k, "crab_pale")
    side_box(R, pinch, s, 18, 18 + 8 * k, 15 + 1 * k, 15 + 6 * k, -28 - 35 * k, -28 - 30 * k, "crab_dark")

# ---------------------------------------------------------------- six walking legs
LEGS = []
for s, side in SIDES:
    for i, (z, yaw) in enumerate(((-2, 22), (7, -6), (15, -34))):
        leg, shin = "leg_%s%d" % (side, i + 1), "shin_%s%d" % (side, i + 1)
        R.bone(leg, (12 * s, 14, z), "body", rotation=(0, yaw * s, 24 * s))
        side_box(R, leg, s, 12, 29, 11.6, 16.4, z - 2.6, z + 2.6, "crab")
        R.bone(shin, (28 * s, 14, z), leg, rotation=(0, 0, -86 * s))
        side_box(R, shin, s, 27, 42, 12, 16, z - 2, z + 2, "crab_dark")
        side_box(R, shin, s, 41, 47, 12.8, 15.2, z - 1.2, z + 1.2, "crab_pale")
        LEGS.append((leg, shin, s, i))

hitbox_and_shadow(R, 40, 56, 32, 52)

# ---------------------------------------------------------------- animations


def claws(rx=0.0, ry=0.0, high=0.0, open_=0.0):
    """Both claws the same way: rx dips them, ry swings them outward, high lifts the forearms, open_ the pincers."""
    return {"arm_r": (rx, ry, 0), "arm_l": (rx, -ry, 0), "fore_r": (high, 0, 0), "fore_l": (high, 0, 0),
            "pinch_r": (-open_, 0, 0), "pinch_l": (-open_, 0, 0)}


def pose(*parts, **more):
    """Merges pose dicts; a name ending _p moves that bone and one ending _s sizes it."""
    merged = {}
    for p in parts:
        merged.update(p)
    merged.update(more)
    out = {}
    for key, value in merged.items():
        if key.endswith("_p"):
            key = key[:-2] + "@p"
        elif key.endswith("_s"):
            key = key[:-2] + "@s"
        out[key] = value
    return out


ON = {"face_s": 1.0, "facex_s": 0.0, "glare_s": 0.0}
BAD = {"face_s": 0.0, "facex_s": 1.0, "glare_s": 0.0}

idle = R.anim("idle", 2.0, loop="loop", override=False)
bob(idle, "shell", 0.9, rate=1)
wave(idle, "shell", (1.6, 0, 1.6), rate=1, phase=0.2)
for s, side in SIDES:
    wave(idle, "stalk_" + side, (8, 0, 10 * s), rate=1, phase=0.1 if s > 0 else 0.55)
    wave(idle, "pinch_" + side, (-12, 0, 0), rate=2, base=(-10, 0, 0), phase=0 if s > 0 else 0.5)
    wave(idle, "arm_" + side, (3, 4 * s, 0), rate=1, phase=0.3)

walk = R.anim("walk", 1.0, loop="loop", override=False)
for leg, shin, s, i in LEGS:
    phase = 0.0 if (i + (s > 0)) % 2 == 0 else 0.5
    wave(walk, leg, (0, 18, 10 * s), rate=1, phase=phase, dt=0.05)
    wave(walk, shin, (0, 0, 12 * s), rate=1, phase=phase + 0.2, dt=0.05)
bob(walk, "shell", 1.6, rate=2)
wave(walk, "shell", (2, 0, 4), rate=1)
bob(walk, "body", 1.0, rate=2, phase=0.1)
for s, side in SIDES:
    wave(walk, "arm_" + side, (6, 5 * s, 0), rate=1, phase=0 if s > 0 else 0.5)
    wave(walk, "stalk_" + side, (10, 0, 0), rate=2)

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, pose(claws(10, -30), shell_p=(0, -16, 0), body_p=(0, -9, 8), stalk_r_s=0.2, stalk_l_s=0.2,
               shell=(0, 0, 0), face_s=0.0, facex_s=0.0, glare_s=0.0)),
    (0.8, pose(claws(12, -26), shell_p=(0, -12, 0), body_p=(0, -7, 6), stalk_r_s=1.0, stalk_l_s=1.0,
               shell=(6, 0, -8), face_s=0.0, facex_s=0.0, glare_s=0.0)),
    (1.3, pose(claws(-44, 30, -26, 34), shell_p=(0, 4, 0), body_p=(0, 2, 0), shell=(-10, 0, 6), face_s=0.0,
               facex_s=0.0, glare_s=0.0)),
    (1.45, pose(claws(-48, 34, -30, 36), shell_p=(0, 2, 0), shell=(-6, 0, -4), face_s=0.0, facex_s=0.0,
                glare_s=1.0)),
    (1.65, pose(claws(-34, 22, -16, 18), ON, shell=(2, 0, 0))),
    (2.4, pose(claws(), ON)),
])

claw = R.anim("claw", 2.8)
seq(claw, [
    (0.0, pose(claws(), ON)),
    (0.55, pose(ON, arm_r=(-42, 14, 0), fore_r=(-30, 0, 0), pinch_r=(-30, 0, 0), arm_l=(12, -20, 0),
                shell=(-6, -5, 4), body=(-6, -10, 0))),
    (1.0, pose(ON, arm_r=(-70, 10, 0), fore_r=(-40, 0, 0), hand_r=(-16, 0, 0), pinch_r=(-40, 0, 0),
               arm_l=(14, -26, 0), shell=(-10, -7, 6), body=(-10, -12, 0), body_p=(0, 3, 0))),
    (1.2, pose(ON, arm_r=(26, -6, 0), fore_r=(6, 0, 0), hand_r=(6, 0, 0), pinch_r=(-4, 0, 0),
               arm_l=(-6, -10, 0), shell=(12, 3, -2), body=(10, 6, 0), body_p=(0, -3, -4))),
    (1.5, pose(ON, arm_r=(24, -6, 0), fore_r=(4, 0, 0), arm_l=(-4, -8, 0), shell=(8, 2, 0), body=(7, 5, 0),
               body_p=(0, -2, -3))),
    (2.8, pose(claws(), ON)),
])
claw.cues.append({"at": 1.2, "name": "slam", "x": 0, "y": 0, "z": 2.8})

sweep = R.anim("sweep", 3.0)
seq(sweep, [
    (0.0, pose(claws(), ON)),
    (0.55, pose(claws(8, 46, 4, 20), ON, shell=(-4, 0, 0), body_p=(0, -2, 0))),
    (1.05, pose(claws(20, 62, 8, 34), ON, shell=(-6, 0, 0), body_p=(0, -4, 2))),
    (1.3, pose(claws(22, -34, 6, 6), ON, shell=(10, 0, 0), body_p=(0, -4, -4))),
    (1.55, pose(claws(10, -40, -8, 4), ON, shell=(8, 0, 0), body_p=(0, -2, -3))),
    (1.85, pose(claws(-46, -26, -26, 26), BAD, shell=(-8, 0, 0), body_p=(0, 5, 2))),
    (2.1, pose(claws(-40, 52, -22, 30), BAD, shell=(-4, 0, 0), body_p=(0, 5, -3))),
    (2.4, pose(claws(-32, 58, -16, 22), ON, shell=(0, 0, 0), body_p=(0, 3, -2))),
    (3.0, pose(claws(), ON)),
])
sweep.cues.append({"at": 1.2, "name": "swipe", "x": 0, "y": 0.5, "z": 2.4})

degauss = R.anim("degauss", 3.2)
frames = [(0.0, pose(claws(), ON))]
for i in range(9):
    t = 0.4 + i * 0.12
    j = 1 if i % 2 else -1
    frames.append((t, pose(claws(-14 - i * 3, 40 + i * 3, -10, 30), BAD if i % 3 else ON,
                           shell=(6 + i, j * 3, j * (3 + i * 0.6)), shell_p=(j * 1.4, i * 0.3, 0),
                           body_p=(j * 0.8, 0, 0))))
frames += [
    (1.5, pose(claws(30, 70, 14, 10), BAD, shell=(18, 0, 0), shell_p=(0, -7, -4), body_p=(0, -6, 0))),
    (1.75, pose(claws(26, 66, 12, 10), BAD, shell=(12, 0, 0), shell_p=(0, -5, -3), body_p=(0, -4, 0))),
    (2.15, pose(claws(-24, 30, -30, 30), ON, shell=(-18, 0, 0), shell_p=(0, 4, 4))),
    (2.4, pose(claws(-34, 44, -34, 40), face_s=0.0, facex_s=0.0, glare_s=1.0, shell=(12, 0, 0),
               shell_p=(0, 2, -6))),
    (2.7, pose(claws(-30, 40, -30, 34), face_s=0.0, facex_s=0.0, glare_s=1.0, shell=(10, 0, 0),
               shell_p=(0, 2, -5))),
    (2.85, pose(claws(-16, 20, -14, 16), BAD, shell=(4, 0, 0))),
    (3.2, pose(claws(), ON)),
]
seq(degauss, frames, interp="linear")
degauss.cues.append({"at": 2.4, "name": "flash", "x": 0, "y": 2.6, "z": 0.6})

channel = R.anim("channel", 1.0, loop="loop")
frames = []
for i in range(11):
    j = 1 if i % 2 else -1
    frames.append((i * 0.1, pose(claws(-52, 30, -20, 34 if i % 4 < 2 else 4), BAD if i % 4 < 2 else ON,
                                 shell=(-5, j * 2, j * 2.4), shell_p=(j * 1.2, 2, 0), body_p=(0, 2, 0),
                                 stalk_r=(0, 0, j * 12), stalk_l=(0, 0, j * 12))))
frames[-1] = (1.0, frames[0][1])
seq(channel, frames, interp="linear")

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, pose(claws(-52, 30, -20, 20), BAD, shell=(-5, 0, 0))),
    (0.7, pose(claws(10, -44, 10, 0), BAD, shell=(-24, 0, 0), shell_p=(0, 6, 6), body_p=(0, -5, 0))),
    (1.0, pose(claws(-30, 80, -26, 44), face_s=0.0, facex_s=0.0, glare_s=1.15, shell=(24, 0, 0),
               shell_p=(0, 3, -10), body_p=(0, 3, 0))),
    (1.5, pose(claws(), ON)),
])

stunned = R.anim("stunned", 1.6, loop="loop")
slump = pose(claws(20, 28, 12, 34), BAD, shell=(8, 0, 16), shell_p=(0, -6, 0), body_p=(0, -6, 0),
             stalk_r=(30, 0, -30), stalk_l=(30, 0, 30))
seq(stunned, [
    (0.0, slump),
    (0.4, pose(slump, shell=(12, 6, 10), stalk_r=(24, 0, -10), face_s=0.0, facex_s=0.6)),
    (0.8, pose(slump, shell=(8, 0, 4), stalk_r=(30, 0, -34), stalk_l=(30, 0, 12))),
    (1.2, pose(slump, shell=(4, -6, 10), stalk_l=(24, 0, 10), face_s=0.0, facex_s=0.6)),
    (1.6, slump),
])

death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, pose(claws(), ON)),
    (0.35, pose(claws(-60, 40, -30, 44), BAD, shell=(-22, 0, 0), shell_p=(0, 8, 0), body_p=(0, 4, 0))),
    (0.8, pose(claws(10, 30, 0, 20), BAD, shell=(10, 0, -14), shell_p=(0, -2, 0))),
    (1.4, pose(claws(26, 56, 16, 30), BAD, shell=(6, 0, 52), shell_p=(-8, -6, 0), body_p=(0, -8, 0),
               stalk_r=(50, 0, -20), stalk_l=(50, 0, 20))),
    (2.4, pose(claws(30, 64, 18, 34), face_s=0.0, facex_s=0.05, glare_s=0.0, shell=(4, 0, 66),
               shell_p=(-14, -8, 0), body_p=(0, -9, 0), stalk_r=(70, 0, -20), stalk_l=(70, 0, 20),
               shin_r1=(0, 0, 50), shin_r2=(0, 0, 50), shin_r3=(0, 0, 50), shin_l1=(0, 0, -50),
               shin_l2=(0, 0, -50), shin_l3=(0, 0, -50))),
])

for a in R.anims:
    for name in ("facex", "glare"):
        if (name, "scale") not in a.channels:
            a.key(name, "scale", 0, (0, 0, 0), "step")

SHOTS = {"spawn": [0, 0.8, 1.45, 2.4], "idle": [0, 0.5, 1.0], "walk": [0, 0.25, 0.5],
         "claw": [0.55, 1.0, 1.2, 1.5], "sweep": [1.05, 1.3, 1.85, 2.1], "degauss": [0.88, 1.5, 2.15, 2.4],
         "channel": [0, 0.1, 0.3], "blast": [0.7, 1.0], "stunned": [0, 0.4, 1.2], "death": [0.35, 0.8, 1.4, 2.4]}

if __name__ == "__main__":
    finish(R, (7, 5, 1.5), SHOTS, (0, 28, -6), 52, yaw=35, pitch=16)
