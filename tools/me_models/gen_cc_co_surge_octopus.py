#!/usr/bin/env python3
"""The Surge Octopus: a swollen live octopus whose arms are power cables ending in plugs (cc_co_surge_octopus).

Front is -Z, the model's right is +X. About 3.8 blocks tall. Times match SurgeOctopus.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "corruption"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_paint  # noqa: E402
from gen_cc_co_kit import (finish, hitbox_and_shadow, new_rig, octa, seq, wave, bob)  # noqa: E402

me_paint.MATERIALS.update({
    "octo": ((124, 62, 148), "slimy", False),
    "octo_dark": ((76, 38, 100), "slimy", False),
    "octo_pale": ((178, 124, 188), "slimy", False),
    "cord_violet": ((92, 58, 128), "braid", False),
    "ceramic": ((214, 214, 222), "plastic", False),
    "boltglow": ((255, 226, 72), "glow", True),
})

R = new_rig("cc_co_surge_octopus")

# ---------------------------------------------------------------- the head
R.bone("body", (0, 14, 0), "turn")
R.box("body", (-12, 10, -12), (12, 19, 12), "octo_dark")
R.box("body", (-15, 19, -15), (15, 38, 14), "octo")
R.box("body", (-13, 38, -13), (13, 48, 13), "octo")
R.box("body", (-9, 48, -9), (9, 54, 11), "octo")
R.box("body", (-10, 24, 14), (10, 44, 21), "octo_dark")
R.box("body", (-7, 28, 21), (7, 40, 26), "octo_dark")
for x, y, z, m in ((-16, 27, 3, "magglow"), (-16, 34, -4, "boltglow"), (15, 30, 6, "magglow"),
                   (15, 23, -6, "boltglow"), (-10, 49, 2, "magglow"), (7, 54, 3, "boltglow")):
    R.box("body", (x, y, z), (x + 1.4, y + 3, z + 3), m)
# a socket for a mouth
R.box("body", (-7, 19.5, -17), (7, 27, -14), "ceramic")
R.box("body", (-4.4, 21.5, -17.6), (-2.4, 25.5, -17), "casing_dark")
R.box("body", (2.4, 21.5, -17.6), (4.4, 25.5, -17), "casing_dark")
R.box("body", (-1, 20, -17.6), (1, 21.8, -17), "casing_dark")
# a lightning bolt on its brow
for x0, y0, x1, y1 in ((0, 46, 4, 49), (-2, 43, 2, 46), (-3, 41.5, 4, 43.5), (-1, 39, 2, 41.5),
                       (-3, 37, 0, 39)):
    R.box("body", (x0, y0, -14), (x1, y1, -13), "boltglow")
# two insulator stacks with live tips
for s in (-1, 1):
    x = 7.5 * s
    R.box("body", (x - 2, 52, -2), (x + 2, 60, 2), "casing")
    for y in (54, 57):
        R.box("body", (x - 4, y, -4), (x + 4, y + 1.6, 4), "ceramic")
    R.box("body", (x - 2.4, 60, -2.4), (x + 2.4, 64, 2.4), "boltglow")

R.bone("eyes", (0, 32, -15), "body")
for s in (-1, 1):
    R.box("eyes", (10 * s - 5, 27, -17), (10 * s + 5, 36, -14.6), "limeglow")
    R.box("eyes", (9 * s - 1.4, 28, -17.6), (9 * s + 1.4, 35, -17), "black")
    R.box("eyes", (10 * s - 6.5, 35.5, -18), (10 * s + 6.5, 38.5, -14), "octo_dark", rot=("z", 22.5 * s))
R.bone("xeyes", (0, 32, -15), "body")
for s in (-1, 1):
    R.box("xeyes", (10 * s - 6, 26, -16), (10 * s + 6, 37, -14.8), "casing_dark")
    for turn in (45, -45):
        R.box("xeyes", (10 * s - 5.5, 30.4, -17), (10 * s + 5.5, 32.6, -16.2), "redglow", rot=("z", turn))

# ---------------------------------------------------------------- eight cable arms
BASE_Y = 13
REST = (25.0, -45.0, -45.0, 65.0)      # each joint's own pitch at rest, positive up
ARMS = []                                # (index, heading from the front toward +X, is a lashing arm)
JOINTS = (14.0, 13.0, 12.0)
BANDS = ("cord_red", "cord_blue", "cord_green", "cord_copper")
for i, phi in enumerate((-22.5, 22.5, -67.5, 67.5, -112.5, 112.5, -157.5, 157.5)):
    px, pz = math.sin(math.radians(phi)) * 8, -math.cos(math.radians(phi)) * 8
    front = i < 2
    band = BANDS[(i // 2 + i % 2 * 2) % 4]
    thick = (8.6, 7.0, 5.6) if front else (7.6, 6.2, 5.0)
    names = ["a%d" % i, "b%d" % i, "c%d" % i, "p%d" % i]
    parent, along = "turn", 0.0
    for k in range(3):
        h = thick[k] / 2
        R.bone(names[k], (px, BASE_Y, pz - along), parent,
               rotation=(REST[k], -phi, 0) if k == 0 else (REST[k], 0, 0))
        R.box(names[k], (px - h, BASE_Y - h, pz - along - JOINTS[k] - 0.6),
              (px + h, BASE_Y + h, pz - along + 1), "cord_violet")
        R.box(names[k], (px - h - 0.7, BASE_Y - h - 0.7, pz - along - JOINTS[k] * 0.62),
              (px + h + 0.7, BASE_Y + h + 0.7, pz - along - JOINTS[k] * 0.62 + 2.6), band)
        R.box(names[k], (px - 1, BASE_Y + h, pz - along - 8), (px + 1, BASE_Y + h + 0.8, pz - along - 5),
              "magglow" if i % 4 < 2 else "boltglow")
        parent = names[k]
        along += JOINTS[k]
    tip = pz - along
    R.bone(names[3], (px, BASE_Y, tip), parent, rotation=(REST[3], 0, 0))
    R.box(names[3], (px - 4, BASE_Y - 3.6, tip - 7), (px + 4, BASE_Y + 3.6, tip + 0.6), "casing")
    R.box(names[3], (px - 4.6, BASE_Y - 4.2, tip - 3), (px + 4.6, BASE_Y + 4.2, tip - 1), band)
    for s in (-1, 1):
        R.box(names[3], (px + 1.6 * s - 0.8, BASE_Y - 2, tip - 11.5), (px + 1.6 * s + 0.8, BASE_Y + 2, tip - 7),
              "cord_copper")
    R.box(names[3], (px - 1, BASE_Y + 3.6, tip - 6), (px + 1, BASE_Y + 4.6, tip - 4), "limeglow")
    if front:
        # the extension it whips out along the floor
        start = tip - 11
        R.bone("whip%d" % i, (px, BASE_Y, start), names[3])
        for j in range(2):
            z0 = start - 43 * (j + 1)
            if j:
                R.bone("whipend%d" % i, (px, BASE_Y, start - 43), "whip%d" % i)
            part = "whipend%d" % i if j else "whip%d" % i
            R.box(part, (px - 2, BASE_Y - 2, z0), (px + 2, BASE_Y + 2, z0 + 43.4), "cord_violet")
            for z in range(4, 43, 11):
                R.box(part, (px - 2.8, BASE_Y - 2.8, z0 + z), (px + 2.8, BASE_Y + 2.8, z0 + z + 2), "boltglow")
    ARMS.append((i, phi, front))

hitbox_and_shadow(R, 40, 56, 32, 60)

# ---------------------------------------------------------------- animations


def arm(i, a, b, c, p, yaw=0.0):
    """One arm by the angle each piece lies at, up from flat; yaw swings it toward its right."""
    own = (a, b - a, c - b, p - c)
    names = ("a%d" % i, "b%d" % i, "c%d" % i, "p%d" % i)
    out = {names[k]: (REST[k] - own[k], 0, 0) for k in range(4)}
    out[names[0]] = (REST[0] - own[0], yaw, 0)
    return out


def arms(a, b, c, p, which=None):
    out = {}
    for i, _, _ in ARMS:
        if which is None or i in which:
            out.update(arm(i, a, b, c, p))
    return out


def merge(*parts, **more):
    out = {}
    for part in parts:
        out.update(part)
    for key, value in more.items():
        if key.endswith("_p"):
            key = key[:-2] + "@p"
        elif key.endswith("_s"):
            key = key[:-2] + "@s"
        out[key] = value
    return out


REAR = [i for i, _, front in ARMS if not front]


def still():
    return arms(25, -20, -65, 0)


def whips(left=0.0, right=0.0):
    return {"whip0@s": (1, 1, left), "whip1@s": (1, 1, right)}


AWAKE = {"eyes@s": 1.0, "xeyes@s": 0.0}
OUT = {"eyes@s": 0.0, "xeyes@s": 1.0}

idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "body", 1.6, rate=1)
wave(idle, "body", (1.5, 0, 2), rate=1, phase=0.2)
for i, phi, front in ARMS:
    phase = i * 0.137
    wave(idle, "a%d" % i, (4, 5, 0), rate=1, phase=phase)
    wave(idle, "c%d" % i, (9, 0, 0), rate=1, phase=phase + 0.3)
    wave(idle, "p%d" % i, (-8, 0, 0), rate=2, phase=phase)

walk = R.anim("walk", 1.2, loop="loop", override=False)
bob(walk, "body", 2.4, rate=2)
wave(walk, "body", (5, 0, 4), rate=1)
for i, phi, front in ARMS:
    phase = 0.0 if i % 4 in (0, 3) else 0.5
    wave(walk, "a%d" % i, (14, 10, 0), rate=1, phase=phase, dt=0.05)
    wave(walk, "b%d" % i, (10, 0, 0), rate=1, phase=phase + 0.2, dt=0.05)
    wave(walk, "c%d" % i, (16, 0, 0), rate=1, phase=phase + 0.35, dt=0.05)

spawn = R.anim("spawn", 2.4)
curled = merge(arms(60, 110, 160, 180), body_p=(0, -10, 0), body_s=(0.7, 0.55, 0.7), eyes_s=0.0, xeyes_s=0.0)
seq(spawn, [
    (0.0, merge(curled, whips())),
    (0.6, merge(curled, whips(), body_s=(0.85, 0.8, 0.85))),
    (1.2, merge(arms(55, 40, 10, 20), AWAKE, whips(), body_p=(0, 6, 0), body_s=(1.12, 1.18, 1.12))),
    (1.6, merge(arms(10, -30, -55, 10), AWAKE, whips(), body_p=(0, -3, 0), body_s=(1.14, 0.88, 1.14))),
    (2.4, merge(still(), AWAKE, whips())),
])

# the left arm lashes, then the right, then both together down the middle
lash = R.anim("lash", 3.0)
HIGH = (65, 90, 115, 130)
FLAT = (-8, -16, -18, 0)
seq(lash, [
    (0.0, merge(still(), AWAKE, whips(), body=(0, 0, 0))),
    (0.7, merge(still(), arm(0, *HIGH), arm(1, 45, 30, -20, 10), AWAKE, whips(), body=(-8, 0, -8))),
    (1.02, merge(still(), arm(0, 75, 100, 125, 140), arm(1, 55, 55, 30, 40), AWAKE, whips(), body=(-10, 0, -10))),
    (1.2, merge(still(), arm(0, *FLAT), arm(1, 60, 75, 80, 90), AWAKE, whips(1.0, 0), body=(8, 0, 6))),
    (1.42, merge(still(), arm(0, *FLAT), arm(1, 70, 95, 120, 135), AWAKE, whips(1.0, 0), body=(4, 0, 8))),
    (1.6, merge(still(), arm(0, 30, 10, -30, 10), arm(1, 75, 100, 125, 140), AWAKE, whips(), body=(-8, 0, 10))),
    (1.8, merge(still(), arm(0, 30, 0, -40, 0), arm(1, *FLAT), AWAKE, whips(0, 1.0), body=(8, 0, -6))),
    (2.02, merge(still(), arm(0, 55, 60, 70, 80), arm(1, *FLAT), AWAKE, whips(0, 1.0), body=(-4, 0, -4))),
    (2.24, merge(still(), arm(0, 75, 100, 125, 140, yaw=18), arm(1, 75, 100, 125, 140, yaw=-18), AWAKE, whips(),
                 body=(-16, 0, 0), body_p=(0, 4, 0))),
    (2.4, merge(still(), arm(0, *FLAT, yaw=22.5), arm(1, *FLAT, yaw=-22.5), AWAKE, whips(1.0, 1.0),
                body=(14, 0, 0), body_p=(0, -3, -3))),
    (2.66, merge(still(), arm(0, *FLAT, yaw=22.5), arm(1, *FLAT, yaw=-22.5), AWAKE, whips(1.0, 1.0),
                 body=(11, 0, 0), body_p=(0, -2, -2))),
    (3.0, merge(still(), AWAKE, whips())),
])
lash.cues.append({"at": 1.2, "name": "slam", "x": 0, "y": 0, "z": 4.0})

# rears up on nothing and brings the whole lot down, then pulses twice
slam = R.anim("slam", 3.0)
seq(slam, [
    (0.0, merge(still(), AWAKE, whips())),
    (0.55, merge(arms(55, 45, 10, 10), AWAKE, whips(), body=(-10, 0, 0), body_p=(0, 8, 0),
                 body_s=(0.94, 1.1, 0.94))),
    (1.1, merge(arms(70, 80, 70, 90), AWAKE, whips(), body=(-18, 0, 0), body_p=(0, 14, 0),
                body_s=(0.92, 1.16, 0.92))),
    (1.3, merge(arms(-6, -14, -20, 0), AWAKE, whips(), body=(8, 0, 0), body_p=(0, -7, 0),
                body_s=(1.24, 0.72, 1.24))),
    (1.45, merge(arms(30, -10, -50, 0), AWAKE, whips(), body_p=(0, 0, 0), body_s=(0.9, 1.14, 0.9))),
    (1.75, merge(arms(45, 20, -20, 0), AWAKE, whips(), body_p=(0, 5, 0), body_s=(1.0, 1.05, 1.0))),
    (2.1, merge(arms(-4, -12, -26, 0), AWAKE, whips(), body_p=(0, -5, 0), body_s=(1.18, 0.8, 1.18))),
    (2.4, merge(arms(28, -18, -60, 0), AWAKE, whips(), body_s=(0.95, 1.06, 0.95))),
    (3.0, merge(still(), AWAKE, whips())),
])
slam.cues.append({"at": 1.3, "name": "slam", "x": 0, "y": 0, "z": 0})

# swells, spits its ink, then stirs the puddle with its front plugs
ink = R.anim("ink", 3.2)
seq(ink, [
    (0.0, merge(still(), AWAKE, whips())),
    (0.55, merge(still(), arm(0, 40, 20, -30, 0), arm(1, 40, 20, -30, 0), AWAKE, whips(), body=(-12, 0, 0),
                 body_s=(1.14, 1.1, 1.14))),
    (1.15, merge(still(), arm(0, 55, 40, -10, 0), arm(1, 55, 40, -10, 0), AWAKE, whips(), body=(-22, 0, 0),
                 body_p=(0, 3, 3), body_s=(1.3, 1.2, 1.3), eyes_s=(1.0, 0.4, 1.0))),
    (1.4, merge(still(), AWAKE, whips(), body=(24, 0, 0), body_p=(0, -2, -5), body_s=(0.82, 0.88, 0.82))),
    (1.65, merge(still(), AWAKE, whips(), body=(14, 0, 0), body_s=(0.92, 0.94, 0.92))),
    (1.95, merge(still(), arm(0, 45, 20, -40, 0, yaw=20), arm(1, 5, -15, -45, 0, yaw=20), AWAKE, whips(),
                 body=(4, 8, 0))),
    (2.3, merge(still(), arm(0, 5, -15, -45, 0, yaw=-20), arm(1, 45, 20, -40, 0, yaw=-20), AWAKE, whips(),
                body=(4, -8, 0))),
    (2.65, merge(still(), arm(0, 45, 20, -40, 0, yaw=16), arm(1, 5, -15, -45, 0, yaw=16), AWAKE, whips(),
                 body=(4, 8, 0))),
    (3.2, merge(still(), AWAKE, whips())),
])
ink.cues.append({"at": 1.4, "name": "spit", "x": 0, "y": 1.4, "z": 1.4})

# plugged in: arms stretched out flat, the head throbbing
channel = R.anim("channel", 1.2, loop="loop")
plugged = arms(22, -6, -34, 0)
seq(channel, [
    (0.0, merge(plugged, AWAKE, whips(), body_s=(1.0, 1.0, 1.0), body=(0, 0, 0))),
    (0.3, merge(plugged, AWAKE, whips(), body_s=(1.14, 1.08, 1.14), body=(-4, 0, 3))),
    (0.6, merge(plugged, AWAKE, whips(), body_s=(0.96, 0.98, 0.96), body=(0, 0, 0))),
    (0.9, merge(plugged, AWAKE, whips(), body_s=(1.14, 1.08, 1.14), body=(-4, 0, -3))),
    (1.2, merge(plugged, AWAKE, whips(), body_s=(1.0, 1.0, 1.0), body=(0, 0, 0))),
])

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, merge(plugged, AWAKE, whips())),
    (0.7, merge(arms(10, -20, -50, 0), AWAKE, whips(), body_s=(0.8, 0.82, 0.8), body_p=(0, -4, 0))),
    (1.0, merge(arms(55, 50, 30, 40), AWAKE, whips(), body_s=(1.42, 1.32, 1.42), body_p=(0, 6, 0),
                body=(-10, 0, 0))),
    (1.5, merge(still(), AWAKE, whips())),
])

stunned = R.anim("stunned", 1.6, loop="loop")
limp = merge(arms(8, -28, -40, -5), OUT, whips())
seq(stunned, [
    (0.0, merge(limp, body=(10, 0, 18), body_p=(0, -5, 0), body_s=(1.08, 0.86, 1.08))),
    (0.4, merge(limp, body=(16, 8, 8), body_p=(0, -6, 0), body_s=(1.1, 0.82, 1.1))),
    (0.8, merge(limp, body=(10, 0, -16), body_p=(0, -5, 0), body_s=(1.08, 0.86, 1.08))),
    (1.2, merge(limp, body=(4, -8, 4), body_p=(0, -6, 0), body_s=(1.1, 0.82, 1.1))),
    (1.6, merge(limp, body=(10, 0, 18), body_p=(0, -5, 0), body_s=(1.08, 0.86, 1.08))),
])

death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, merge(still(), AWAKE, whips())),
    (0.35, merge(arms(70, 80, 70, 80), OUT, whips(), body=(-22, 0, 0), body_p=(0, 10, 0),
                 body_s=(1.2, 1.2, 1.2))),
    (0.8, merge(arms(30, 0, -20, 20), OUT, whips(), body=(8, 0, -10), body_s=(1.0, 0.9, 1.0))),
    (1.4, merge(arms(0, -24, -30, -5), OUT, whips(), body=(6, 0, 22), body_p=(0, -7, 0),
                body_s=(1.18, 0.6, 1.18))),
    (2.4, merge(arms(-4, -20, -24, 0), OUT, whips(), body=(4, 0, 26), body_p=(0, -10, 0),
                body_s=(1.3, 0.38, 1.3))),
])

for a in R.anims:
    for name, size in (("xeyes", (0, 0, 0)), ("whip0", (1, 1, 0)), ("whip1", (1, 1, 0))):
        if (name, "scale") not in a.channels:
            a.key(name, "scale", 0, size, "step")

SHOTS = {"spawn": [0, 0.6, 1.2, 2.4], "idle": [0, 0.8], "walk": [0, 0.3, 0.6],
         "lash": [1.02, 1.2, 1.8, 2.4], "slam": [1.1, 1.3, 1.75, 2.1], "ink": [1.15, 1.4, 1.95, 2.3],
         "channel": [0, 0.3], "blast": [0.7, 1.0], "stunned": [0, 0.8], "death": [0.35, 0.8, 1.4, 2.4]}

if __name__ == "__main__":
    finish(R, (9, 5, 1.5), SHOTS, (0, 26, 0), 58, yaw=35, pitch=20)
