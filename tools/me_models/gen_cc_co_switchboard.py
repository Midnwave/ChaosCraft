#!/usr/bin/env python3
"""The Switchboard: a telephone exchange that runs itself, four arms and three lamps (cc_co_switchboard).

Front is -Z, the model's right is +X. About 4.7 blocks tall. Times match Switchboard.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "corruption"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_paint  # noqa: E402
from gen_cc_co_kit import (SIDES, finish, hitbox_and_shadow, new_rig, seq, side_box, wave, bob)  # noqa: E402

me_paint.MATERIALS.update({
    "bakelite": ((92, 52, 42), "plastic", False),
    "bakelite_dark": ((54, 32, 30), "plastic", False),
    "brass": ((196, 154, 68), "plastic", False),
    "porcelain": ((222, 214, 208), "plastic", False),
    "dim_r": ((104, 40, 40), "plastic", False),
    "dim_g": ((38, 92, 50), "plastic", False),
    "dim_b": ((40, 56, 110), "plastic", False),
    "lit_r": ((255, 66, 58), "glow", True),
    "lit_g": ((80, 255, 110), "glow", True),
    "lit_b": ((80, 150, 255), "glow", True),
    "lens": ((120, 240, 255), "glow", True),
})

R = new_rig("cc_co_switchboard")

# ---------------------------------------------------------------- it rides on five casters
R.bone("stand", (0, 8, 0), "turn")
R.box("stand", (-4, 7, -4), (4, 20, 4), "casing")
R.box("stand", (-6, 17, -6), (6, 20, 6), "brass")
WHEELS = []
for i in range(5):
    a = math.radians(i * 72)
    spoke, wheel = "spoke%d" % i, "wheel%d" % i
    R.bone(spoke, (0, 9, 0), "stand", rotation=(0, -i * 72, 0))
    R.box(spoke, (-2, 7, -20), (2, 10.4, -2), "casing_dark")
    R.box(spoke, (-2.4, 6.6, -21), (2.4, 10.8, -18), "brass")
    R.bone(wheel, (0, 3.4, -19.5), spoke)
    R.box(wheel, (-2.2, 0, -22.8), (2.2, 6.8, -16.2), "cord")
    R.box(wheel, (-2.6, 2.2, -20.7), (2.6, 4.6, -18.3), "brass")
    WHEELS.append(wheel)

# ---------------------------------------------------------------- the cabinet
R.bone("cabinet", (0, 20, 0), "stand")
R.box("cabinet", (-14, 20, -8), (14, 52, 9), "bakelite")
R.box("cabinet", (-15.6, 20, -9), (-14, 52, 10), "bakelite_dark")
R.box("cabinet", (14, 20, -9), (15.6, 52, 10), "bakelite_dark")
R.box("cabinet", (-16, 52, -10), (16, 55, 11), "brass")
R.box("cabinet", (-15, 28, -15), (15, 31, -8), "bakelite_dark")                 # the desk
R.box("cabinet", (-15.4, 30.6, -15.4), (15.4, 31.6, -14.4), "brass")
R.box("cabinet", (-12, 33, -8.8), (12, 50, -8), "casing")                       # the jack panel
for row in range(4):
    for col in range(6):
        x, y = -10.4 + col * 4, 35 + row * 3.8
        R.box("cabinet", (x, y, -9.4), (x + 1.8, y + 1.8, -8.8), "black")
        if (row * 5 + col * 3) % 7 < 2:
            R.box("cabinet", (x + 0.4, y + 2.2, -9.4), (x + 1.4, y + 3.2, -8.8), "magglow")
for x, m, low in ((-9, "cord_red", 20), (-3, "cord_green", 17), (5, "cord_blue", 23), (10, "cord", 19)):
    R.box("cabinet", (x, low, -12.6), (x + 1.2, 38, -11.4), m)
    R.box("cabinet", (x, 36.8, -12), (x + 1.2, 38, -9), m)
    R.box("cabinet", (x - 0.6, low - 3, -13), (x + 1.8, low, -11), "brass")
R.box("cabinet", (-6, 22, -9), (6, 26, -8), "brass")                            # its name plate
R.box("cabinet", (-14, 40, 9), (-4, 48, 13), "casing")                          # a generator on its back
R.box("cabinet", (4, 26, 9), (12, 34, 12), "brass")

# ---------------------------------------------------------------- the operator's head
R.bone("head", (0, 55, 0), "cabinet")
R.box("head", (-3, 54, -2), (3, 58, 3), "cord")
R.box("head", (-8.5, 57, -8), (8.5, 70, 7), "porcelain")
R.box("head", (-9, 68, -8.6), (9, 72, 8), "bakelite_dark")                      # a bob of hair
R.box("head", (-9.4, 60, 2), (9.4, 68, 8.6), "bakelite_dark")
R.box("head", (-6.8, 61, -9.4), (-0.8, 67, -8), "brass")                        # the monocle
R.box("head", (-5.8, 62, -10), (-1.8, 66, -9.4), "lens")
R.box("head", (-4.4, 63, -10.4), (-3.2, 65, -10), "black")
R.box("head", (2.6, 63, -8.8), (5.8, 65, -8), "black")
R.box("head", (-3.4, 58.6, -8.6), (3.4, 60, -8), "redglow")
for s in (-1, 1):                                                               # the headset
    R.box("head", (9 * s - 1.6, 60, -3), (9 * s + 1.6, 67, 3), "casing")
    R.box("head", (9.4 * s - 0.8, 66, -1), (9.4 * s + 0.8, 73.6, 1), "brass")
R.box("head", (-10, 72.4, -1), (10, 74, 1), "brass")
R.box("head", (8.6, 58.6, -11), (10, 61, -2), "casing")
R.box("head", (3, 57.6, -12), (10, 59, -10.4), "casing")
R.box("head", (1.4, 57, -13), (4, 59.8, -10), "black")

# ---------------------------------------------------------------- three lamps on a rail
R.bone("rail", (0, 55, 8), "cabinet")
R.box("rail", (-20, 56, 7), (20, 57.6, 9), "brass")
for x in (-6, 4.6):
    R.box("rail", (x, 54, 7.3), (x + 1.4, 57, 8.7), "brass")
LAMPS = (("r", -19, 57.6), ("g", 0, 74), ("b", 19, 57.6))
for colour, x, y in LAMPS:
    if colour == "g":
        R.box("rail", (-0.8, 57, 7.3), (0.8, 74, 8.7), "brass")
    else:
        R.box("rail", (x - 0.8, 55, 7.3), (x + 0.8, 64, 8.7), "brass")
        y = 64
    R.box("rail", (x - 3.6, y, 4.4), (x + 3.6, y + 1.6, 11.6), "brass")
    R.box("rail", (x - 3, y + 1.6, 5), (x + 3, y + 7, 11), "dim_" + colour)
    R.bone("lit_" + colour, (x, y + 4.5, 8), "rail")
    R.box("lit_" + colour, (x - 4.2, y + 1, 3.8), (x + 4.2, y + 8.6, 12.2), "lit_" + colour)

# ---------------------------------------------------------------- four arms, each ending in a jack
ARMS = []
for s, side in SIDES:
    for level, y, out in (("up", 47, 30), ("low", 35, 18)):
        arm, fore = "arm_%s_%s" % (level, side), "fore_%s_%s" % (level, side)
        R.bone(arm, (15 * s, y, 0), "cabinet", rotation=(0, 0, out * s - 8 * s))
        side_box(R, arm, s, 13.6, 18.4, y - 2.6, y + 2.6, -2.6, 2.6, "brass")
        side_box(R, arm, s, 14.4, 17.6, y - 15, y - 2, -1.8, 1.8, "cord")
        R.bone(fore, (16 * s, y - 15, 0), arm, rotation=(62, 0, 0))
        side_box(R, fore, s, 13.8, 18.2, y - 17.2, y - 12.8, -2.2, 2.2, "brass")
        side_box(R, fore, s, 14.6, 17.4, y - 28, y - 16, -1.4, 1.4, "cord")
        side_box(R, fore, s, 13.6, 18.4, y - 33, y - 27, -2.6, 2.6, "casing")
        side_box(R, fore, s, 14.8, 17.2, y - 38, y - 33, -1.2, 1.2, "brass")
        side_box(R, fore, s, 15.3, 16.7, y - 41, y - 38, -0.7, 0.7, "cord_copper")
        ARMS.append((arm, fore, s, level))

hitbox_and_shadow(R, 36, 68, 62, 48)

# ---------------------------------------------------------------- animations


def pose(*parts, **more):
    """Merges pose dicts; a name ending _p moves that bone and one ending _s sizes it."""
    merged = {}
    for part in parts:
        merged.update(part)
    for name, value in more.items():
        if isinstance(value, dict):
            merged.update(value)
        else:
            merged[name] = value
    out = {}
    for key, value in merged.items():
        if key.endswith("_p"):
            key = key[:-2] + "@p"
        elif key.endswith("_s"):
            key = key[:-2] + "@s"
        out[key] = value
    return out


def arm(level, side, pitch=0.0, yaw=0.0, out=0.0, elbow=0.0):
    """pitch swings the arm forward and up (positive), out lifts it off its side, elbow bends it further."""
    s = 1 if side == "r" else -1
    return {"arm_%s_%s" % (level, side): (-pitch, yaw * s, out * s), "fore_%s_%s" % (level, side): (-elbow, 0, 0)}


def arms(level, pitch=0.0, yaw=0.0, out=0.0, elbow=0.0):
    return pose(arm(level, "r", pitch, yaw, out, elbow), arm(level, "l", pitch, yaw, out, elbow))


def all_arms(pitch=0.0, yaw=0.0, out=0.0, elbow=0.0):
    return pose(arms("up", pitch, yaw, out, elbow), arms("low", pitch, yaw, out, elbow))


def lamps(r=0.0, g=0.0, b=0.0):
    return {"lit_r@s": r, "lit_g@s": g, "lit_b@s": b}


def rest(*parts, **more):
    return pose(pose(all_arms(), lamps(), head=(0, 0, 0), cabinet=(0, 0, 0)), *parts, **more)


idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "cabinet", 0.8, rate=1)
wave(idle, "cabinet", (0, 3, 1.2), rate=1, phase=0.2)
wave(idle, "head", (4, 8, 7), rate=1, phase=0.5)
for i, (upper, fore, s, level) in enumerate(ARMS):
    phase = i * 0.27
    wave(idle, upper, (9, 0, 4 * s), rate=1, phase=phase)
    wave(idle, fore, (16, 0, 0), rate=2, phase=phase)
for colour in "rgb":
    idle.key("lit_" + colour, "scale", 0, (0, 0, 0), "step")

walk = R.anim("walk", 1.2, loop="loop", override=False)
for wheel in WHEELS:
    for i in range(9):
        walk.key(wheel, "rotation", 1.2 * i / 8, (90.0 * i, 0, 0), "linear")
bob(walk, "cabinet", 1.4, rate=2)
wave(walk, "cabinet", (5, 0, 3), rate=1)
wave(walk, "head", (-5, 0, -3), rate=1)
for upper, fore, s, level in ARMS:
    wave(walk, upper, (16, 0, 0), rate=1, phase=0 if (s > 0) == (level == "up") else 0.5)
for colour in "rgb":
    walk.key("lit_" + colour, "scale", 0, (0, 0, 0), "step")

spawn = R.anim("spawn", 2.4)
shut = rest(all_arms(-10, 0, -12, 50), cabinet_p=(0, -12, 0), head_p=(0, -14, 0), head=(30, 0, 0))
seq(spawn, [
    (0.0, shut),
    (0.5, rest(shut, l=lamps(0, 1, 0))),
    (0.9, rest(shut, cabinet_p=(0, 3, 0), head_p=(0, -6, 0), l=lamps(1, 0, 0))),
    (1.3, rest(all_arms(30, 0, 70, 30), head_p=(0, 3, 0), head=(-14, 0, 0), l=lamps(0, 0, 1))),
    (1.7, rest(all_arms(50, -20, 40, 50), head=(8, 16, 0), l=lamps(1.2, 1.2, 1.2))),
    (2.0, rest(all_arms(16, 0, 10, 10), head=(0, -10, 0))),
    (2.4, rest()),
])

# both pairs of arms rise and hammer the lines down, twice
lines = R.anim("lines", 3.2)
raised = rest(all_arms(150, 0, -52, -52), cabinet=(-8, 0, 0), head=(-14, 0, 0), l=lamps(1, 1, 1))
thrown = rest(arms("up", 62, -8, 6, -44), arms("low", 40, -6, 10, -30), cabinet=(14, 0, 0), head=(10, 0, 0),
              cabinet_p=(0, -3, -2))
seq(lines, [
    (0.0, rest()),
    (0.7, raised),
    (1.15, pose(raised, cabinet=(-13, 0, 0), cabinet_p=(0, 3, 0))),
    (1.4, thrown),
    (1.65, pose(thrown, cabinet=(9, 0, 0))),
    (1.95, pose(raised, cabinet=(-10, 0, 9))),
    (2.2, pose(thrown, cabinet=(14, 0, -6))),
    (2.55, pose(thrown, cabinet=(8, 0, 0))),
    (3.2, rest()),
])
lines.cues.append({"at": 1.4, "name": "slam", "x": 0, "y": 0, "z": 2.0})

# the bell rings twice through its whole body, then it puts a finger on you
ring = R.anim("ring", 2.8)
frames = [(0.0, rest())]
for i in range(20):
    t = 0.5 + i * 0.09
    j = 1 if i % 2 else -1
    loud = 1.0 if i in (7, 8, 18, 19) else 0.45
    frames.append((t, rest(all_arms(16, 0, 44 + 24 * loud, 4), cabinet=(0, j * 4 * loud, j * 7 * loud),
                           head=(0, 0, -j * 12 * loud), l=lamps(1.2 * loud, 1.2 * loud, 1.2 * loud))))
frames += [
    (2.36, rest(arm("up", "r", 150, 0, -52, -52), head=(-8, 0, 0))),
    (2.6, rest(arm("up", "r", 72, -20, 0, -60), arm("up", "l", 20, 0, 40, 40), cabinet=(10, -10, 0),
               head=(8, 0, 0), l=lamps(1, 0, 0))),
    (2.7, rest(arm("up", "r", 72, -20, 0, -60), cabinet=(8, -8, 0))),
    (2.8, rest()),
]
seq(ring, frames, interp="linear")
ring.cues.append({"at": 1.2, "name": "ring", "x": 0, "y": 3.0, "z": 0})

# flings its cords wide to lash the outer floor, then whips them back in at its feet
coil = R.anim("coil", 3.2)
wound = rest(all_arms(44, -46, 16, 16), cabinet=(0, -30, 0), head=(0, 26, 0))
flung = rest(all_arms(46, 30, 74, -50), cabinet=(8, 20, 0), head=(8, -16, 0), cabinet_p=(0, -3, 0),
             l=lamps(0, 0, 1.3))
hugged = rest(all_arms(56, -52, -6, -14), cabinet=(24, -8, 0), head=(14, 0, 0), cabinet_p=(0, -6, -2),
              l=lamps(1.3, 0, 0))
seq(coil, [
    (0.0, rest()),
    (0.8, wound),
    (1.2, pose(wound, cabinet=(-6, -44, 0))),
    (1.4, flung),
    (1.7, pose(flung, cabinet=(6, 44, 0))),
    (2.05, rest(all_arms(130, 0, -60, -44), cabinet=(-12, 0, 0), head=(-12, 0, 0))),
    (2.3, hugged),
    (2.65, pose(hugged, cabinet=(18, 4, 0))),
    (3.2, rest()),
])
coil.cues.append({"at": 1.4, "name": "lash", "x": 0, "y": 1, "z": 0})

# one lamp at a time: the arm on that side flicks up to point at it
for colour, moves in (("r", rest(arm("up", "l", 166, 0, -52, -56), arm("low", "l", 74, 0, 70, -14),
                                 head=(0, -16, 10), cabinet=(0, 0, 5), l=lamps(r=1.35))),
                      ("g", rest(arm("up", "l", 170, 0, -34, -56), arm("up", "r", 170, 0, -34, -56),
                                 head=(-16, 0, 0), cabinet=(-6, 0, 0), l=lamps(g=1.35))),
                      ("b", rest(arm("up", "r", 166, 0, -52, -56), arm("low", "r", 74, 0, 70, -14),
                                 head=(0, 16, -10), cabinet=(0, 0, -5), l=lamps(b=1.35)))):
    flash = R.anim("flash_" + colour, 0.7)
    seq(flash, [(0.0, rest()), (0.1, moves), (0.5, moves), (0.7, rest())], interp="linear")

# hands hovering over its own panel, waiting on you
channel = R.anim("channel", 1.6, loop="loop")
frames = []
for i in range(9):
    j = 0 if i in (0, 8) else (1 if i % 2 else -1)
    frames.append((i * 0.2, rest(arms("up", 30 + 8 * j, -30, 8, 8 + 14 * j), arms("low", 16 - 8 * j, -24, 8, 14),
                                 head=(10, 10 * j, 0), cabinet=(4, 0, 1.6 * j))))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, rest(arms("up", 30, -30, 8, 8))),
    (0.7, rest(all_arms(34, -42, -4, 14), cabinet=(22, 0, 0), head=(24, 0, 0), cabinet_p=(0, -6, 0),
               l=lamps(0.8, 0.8, 0.8))),
    (1.0, rest(all_arms(60, 20, 90, -40), cabinet=(-14, 0, 0), head=(-20, 0, 0), cabinet_p=(0, 4, 0),
               cabinet_s=(1.12, 1.06, 1.12), l=lamps(1.9, 1.9, 1.9))),
    (1.5, rest()),
])

stunned = R.anim("stunned", 1.8, loop="loop")
slack = rest(all_arms(4, 0, -4, -54), cabinet=(16, 0, 0), cabinet_p=(0, -4, 0), head=(34, 0, 20))
seq(stunned, [
    (0.0, pose(slack, l=lamps(1, 0, 0))),
    (0.45, pose(slack, cabinet=(18, 0, 9), head=(30, 14, -4), l=lamps(0, 0, 0))),
    (0.9, pose(slack, cabinet=(20, 0, 0), head=(38, 0, -18), l=lamps(0, 0, 1))),
    (1.35, pose(slack, cabinet=(18, 0, -9), head=(30, -14, -4), l=lamps(0, 0, 0))),
    (1.8, pose(slack, l=lamps(1, 0, 0))),
])

death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, rest()),
    (0.35, rest(all_arms(130, 0, -52, -40), cabinet=(-16, 0, 0), head=(-30, 0, 0), l=lamps(1.6, 1.6, 1.6))),
    (0.8, rest(all_arms(40, -30, 34, -6), cabinet=(12, 0, -12), head=(20, 30, 0), l=lamps(1, 0, 1))),
    (1.4, rest(all_arms(10, 0, 20, -60), cabinet=(46, 0, 8), cabinet_p=(0, -9, -3), head=(30, 0, 26),
               l=lamps(1, 0, 0), stand_s=(1.1, 0.7, 1.1))),
    (2.4, rest(all_arms(4, 0, 30, -62), cabinet=(80, 0, 10), cabinet_p=(0, -13, -5), head=(10, 30, 34),
               head_p=(0, 2, 0), stand_s=(1.2, 0.5, 1.2))),
])

SHOTS = {"spawn": [0, 0.9, 1.3, 2.4], "idle": [0, 0.8], "walk": [0, 0.3], "lines": [0.7, 1.15, 1.4, 2.2],
         "ring": [1.13, 2.21, 2.36, 2.6], "coil": [1.2, 1.4, 2.05, 2.3], "flash_r": [0.3], "flash_g": [0.3],
         "flash_b": [0.3], "channel": [0, 0.4], "blast": [0.7, 1.0], "stunned": [0, 0.9],
         "death": [0.35, 0.8, 1.4, 2.4]}

if __name__ == "__main__":
    finish(R, (7, 7, 2.5), SHOTS, (0, 38, 0), 60, yaw=30, pitch=12)
