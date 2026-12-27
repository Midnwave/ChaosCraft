#!/usr/bin/env python3
"""The Forked Daemon: a runaway process, legless, in rags of falling data, behind a split mask (cc_co_fork_daemon).

Front is -Z, the model's right is +X. About 4.5 blocks tall. Times match ForkDaemon.java.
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
    "mask": ((226, 222, 232), "plastic", False),
    "mask_shade": ((168, 160, 190), "plastic", False),
    "claw": ((198, 184, 214), "bone", False),
    "voidskin": ((46, 30, 66), "slimy", False),
    "cyanglow": ((90, 240, 255), "glow", True),
})

R = new_rig("cc_co_fork_daemon")

# ---------------------------------------------------------------- a torso that floats
R.bone("body", (0, 30, 0), "turn")
R.box("body", (-8, 24, -4.6), (8, 33, 5), "voidskin")
R.box("body", (-11, 32, -6), (11, 45, 6), "datacloth")
R.box("body", (-7, 22, -3.6), (7, 25, 4), "datacloth_dark")
R.box("body", (-3.6, 33, -7), (3.6, 41, -6), "casing_dark")
R.box("body", (-2.2, 34.8, -7.6), (2.2, 39.2, -7), "magglow", rot=("z", 45))
for y in (26, 29):
    R.box("body", (-6, y, -5.4), (6, y + 1.4, -4.6), "mask_shade")
for s in (-1, 1):
    R.box("body", (11.5 * s - 4.5, 41, -5.6), (11.5 * s + 4.5, 47, 5.6), "datacloth_dark", rot=("z", 22.5 * s))
    R.box("body", (13 * s - 1.2, 46, -1.2), (13 * s + 1.2, 53, 1.2), "claw", rot=("z", -22.5 * s))

# the rags it trails instead of legs
TATTERS = []
for i, (x, z, w, long) in enumerate(((-7, -3, 4.4, 18), (-2.4, -4, 4.8, 21), (2.8, -3.4, 4.6, 16),
                                     (7, -1.6, 4, 19), (-7.6, 2.6, 4, 15), (-1.6, 4, 5, 22), (4.6, 3.4, 4.6, 17))):
    name, tip = "tatter%d" % i, "tail%d" % i
    R.bone(name, (x, 25, z), "body")
    R.box(name, (x - w / 2, 25 - long * 0.6, z - 0.6), (x + w / 2, 25, z + 0.6), "datacloth_dark")
    R.bone(tip, (x, 25 - long * 0.6, z), name)
    R.box(tip, (x - w * 0.34, 25 - long, z - 0.5), (x + w * 0.34, 25 - long * 0.6, z + 0.5), "datacloth")
    R.box(tip, (x - 0.7, 25 - long - 2.4, z - 0.7), (x + 0.7, 25 - long - 0.8, z + 0.7),
          "cyanglow" if i % 2 else "magglow")
    TATTERS.append((name, tip))

# ---------------------------------------------------------------- the head, its core and the split mask
R.bone("head", (0, 47, 0), "body")
R.box("head", (-2.4, 44, -2.4), (2.4, 49, 2.4), "voidskin")
R.box("head", (-7, 48, -4.4), (7, 62, 6), "voidskin")
R.box("head", (-3.4, 51, -5.4), (3.4, 58, -4.4), "magglow")
for s, side in SIDES:
    name = "mask_" + side
    R.bone(name, (8 * s, 54, -6), "head")
    side_box(R, name, s, 0.2, 8.6, 50, 63, -8, -6, "mask")
    side_box(R, name, s, 0.2, 6.6, 47, 50, -7.8, -6, "mask")
    side_box(R, name, s, 0.2, 4, 45, 47, -7.6, -6, "mask_shade")
    side_box(R, name, s, 8.6, 10, 52, 61, -7, -3, "mask_shade")
    side_box(R, name, s, 2, 6.4, 55.4, 57.4, -8.6, -8, "black")
    side_box(R, name, s, 3, 4.8, 55.8, 57, -9, -8.6, "cyanglow" if s > 0 else "redglow")
    side_box(R, name, s, 1.4, 6, 58.6, 59.6, -8.5, -8, "mask_shade", rot=("z", 22.5 * s))
    side_box(R, name, s, 0.2, 1.2, 47, 63, -8.4, -8, "casing_dark")
    side_box(R, name, s, 1.2, 2.6, 51, 52.4, -8.4, -8, "casing_dark")
    side_box(R, name, s, 1.2, 2.2, 60, 61, -8.4, -8, "casing_dark")
    # each half carries one tine of the fork
    side_box(R, name, s, 3, 5.6, 62, 70, -7.6, -5, "claw")
    side_box(R, name, s, 4.4, 6.6, 69, 74, -7.4, -5.2, "claw")
    side_box(R, name, s, 5, 6, 74, 76, -7, -5.6, "magglow")

# ---------------------------------------------------------------- a halo of garbled characters
R.bone("halo", (0, 55, 9), "body")
for i in range(12):
    a = math.radians(i * 30)
    x, y = math.cos(a) * 18, math.sin(a) * 18 + 55
    R.box("halo", (x - 1.8, y - 2.2, 8.6), (x + 1.8, y + 2.2, 9.6), "screen")
    R.box("halo", (x - 0.9, y - 1.2, 8), (x + 0.9, y - 0.2, 8.6), "cyanglow" if i % 3 else "magglow")
    if i % 2:
        R.box("halo", (x - 0.4, y + 0.4, 8), (x + 1.2, y + 1.4, 8.6), "cyanglow")

# ---------------------------------------------------------------- long arms
for s, side in SIDES:
    arm, fore, hand = "arm_" + side, "fore_" + side, "hand_" + side
    R.bone(arm, (13 * s, 42, 0), "body", rotation=(0, 0, 20 * s))
    side_box(R, arm, s, 11, 15, 27, 43, -2, 2, "voidskin")
    side_box(R, arm, s, 10.4, 15.6, 38, 43, -2.8, 2.8, "datacloth")
    R.bone(fore, (13 * s, 28, 0), arm, rotation=(34, 0, -8 * s))
    side_box(R, fore, s, 11.2, 14.8, 12, 29, -1.8, 1.8, "voidskin")
    side_box(R, fore, s, 10.6, 15.4, 14, 22, -2.6, 2.6, "datacloth_dark")
    side_box(R, fore, s, 15.4, 16.2, 16, 20, -1, 1, "cyanglow")
    R.bone(hand, (13 * s, 13, 0), fore)
    side_box(R, hand, s, 10, 16, 8, 14, -3, 3, "voidskin")
    for x in (10, 12.3, 14.6):
        side_box(R, hand, s, x, x + 1.6, -1, 9, -3.4, -1.8, "claw")
        side_box(R, hand, s, x + 0.2, x + 1.4, -5, -1, -4.8, -3.2, "claw")
    side_box(R, hand, s, 8.6, 10, 4, 11, -1, 0.6, "claw")

hitbox_and_shadow(R, 32, 68, 56, 44)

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


def arm(side, pitch=0.0, out=0.0, elbow=0.0, yaw=0.0, wrist=0.0):
    """pitch swings the arm forward (positive), out lifts it off its side, elbow bends it further."""
    s = 1 if side == "r" else -1
    return {"arm_" + side: (-pitch, yaw * s, out * s), "fore_" + side: (-elbow, 0, 0), "hand_" + side: (-wrist, 0, 0)}


def arms(pitch=0.0, out=0.0, elbow=0.0, yaw=0.0, wrist=0.0):
    return pose(arm("r", pitch, out, elbow, yaw, wrist), arm("l", pitch, out, elbow, yaw, wrist))


def mask(gap=0.0, turn=0.0):
    """gap splits the two halves apart, turn swings each outward."""
    return {"mask_r@p": (gap, 0, 0), "mask_l@p": (-gap, 0, 0), "mask_r": (0, turn, 0), "mask_l": (0, -turn, 0)}


def rags(back=0.0, spread=0.0):
    out = {}
    for i, (name, tip) in enumerate(TATTERS):
        side = -1 if i in (0, 1, 4) else 1
        out[name] = (-back, 0, spread * side)
        out[tip] = (-back * 0.6, 0, spread * side * 0.6)
    return out


def rest(*parts, **more):
    return pose(pose(arms(8, 0, 6), mask(), rags(), body=(0, 0, 0), head=(0, 0, 0)), *parts, **more)


def halo(a, turns):
    steps = max(2, int(abs(turns) * 10))
    for i in range(steps + 1):
        a.key("halo", "rotation", a.length * i / steps, (0, 0, 360.0 * turns * i / steps), "linear")


idle = R.anim("idle", 3.0, loop="loop", override=False)
bob(idle, "body", 2.4, rate=1)
wave(idle, "body", (2, 0, 2), rate=1, phase=0.25)
wave(idle, "head", (3, 8, 4), rate=1, phase=0.4)
for i, (name, tip) in enumerate(TATTERS):
    wave(idle, name, (9, 0, 5), rate=1, phase=i * 0.14)
    wave(idle, tip, (16, 0, 8), rate=2, phase=i * 0.14 + 0.2)
for s, side in SIDES:
    wave(idle, "arm_" + side, (7, 0, 5 * s), rate=1, phase=0 if s > 0 else 0.35, base=(-8, 0, 0))
    wave(idle, "hand_" + side, (14, 0, 0), rate=2, phase=0 if s > 0 else 0.35)
    wave(idle, "mask_" + side, (0.5 * s, 0, 0), rate=1, channel="position")
halo(idle, 1)

walk = R.anim("walk", 1.6, loop="loop", override=False)
bob(walk, "body", 2.0, rate=2)
wave(walk, "body", (3, 0, 3), rate=1, base=(14, 0, 0))
wave(walk, "head", (0, 5, 0), rate=1, base=(-10, 0, 0))
for i, (name, tip) in enumerate(TATTERS):
    wave(walk, name, (8, 0, 4), rate=2, phase=i * 0.14, base=(-30, 0, 0))
    wave(walk, tip, (14, 0, 6), rate=2, phase=i * 0.14 + 0.2, base=(-22, 0, 0))
for s, side in SIDES:
    wave(walk, "arm_" + side, (10, 0, 0), rate=1, phase=0 if s > 0 else 0.5, base=(24, 0, 10 * s))
halo(walk, 1)

spawn = R.anim("spawn", 2.4)
folded = rest(arms(60, -16, 90), rags(0, -6), body=(40, 0, 0), head=(36, 0, 0), body_p=(0, -16, 0),
              body_s=(0.3, 0.2, 0.3), halo_s=0.0)
seq(spawn, [
    (0.0, folded),
    (0.5, rest(folded, body_s=(1.3, 0.5, 1.3), body_p=(0, -10, 0))),
    (0.9, rest(arms(30, 0, 70), body_s=(0.7, 1.35, 0.7), body_p=(0, 6, 0), head=(20, 0, 0), halo_s=0.0)),
    (1.3, rest(arms(40, 70, 20), mask(5, 30), rags(0, 26), head=(-20, 0, 0), halo_s=1.4)),
    (1.7, rest(arms(30, 60, 30), mask(4, 20), rags(0, 14), head=(-12, 0, 0), halo_s=1.0)),
    (2.0, rest(arms(10, 10, 10), head=(6, 0, 0), halo_s=1.0)),
    (2.4, rest(halo_s=1.0)),
])
halo(spawn, 1)

# claws drawn back overhead, raked down the floor in three furrows, then two more between
rake = R.anim("rake", 3.0)
up = rest(arms(166, 36, -20, 0, -30), rags(-10, 6), body=(-16, 0, 0), head=(-12, 0, 0), body_p=(0, 6, 3))
down = rest(arms(46, 26, -18, 0, 20), rags(26, 10), body=(34, 0, 0), head=(-18, 0, 0), body_p=(0, -10, -4),
            mask=mask(2, 12))
seq(rake, [
    (0.0, rest()),
    (0.6, up),
    (1.0, pose(up, body=(-22, 0, 0), body_p=(0, 8, 4))),
    (1.2, down),
    (1.45, pose(down, body=(30, 0, 0))),
    (1.8, rest(arms(150, -10, -10, 0, -30), body=(-14, 0, 0), body_p=(0, 5, 2))),
    (2.0, rest(arms(48, -4, -16, -10, 20), rags(26, 4), body=(34, 0, 0), head=(-18, 0, 0), body_p=(0, -10, -4),
               mask=mask(2, 12))),
    (2.35, rest(arms(30, 10, 0), body=(16, 0, 0), body_p=(0, -4, -2))),
    (3.0, rest()),
])
halo(rake, 1)
rake.cues.append({"at": 1.2, "name": "rake", "x": 0, "y": 0, "z": 2.6})

# pours into the floor, bursts up elsewhere, and stares
vanish = R.anim("vanish", 3.2)
sunk = rest(arms(150, 10, -10), rags(0, -8), body_p=(0, -50, 0), body_s=(0.5, 0.3, 0.5), halo_s=0.0)
seq(vanish, [
    (0.0, rest(halo_s=1.0)),
    (0.4, rest(arms(160, 20, -20), body_s=(0.8, 1.3, 0.8), body_p=(0, 8, 0), halo_s=0.8)),
    (0.9, sunk),
    (1.25, sunk),
    (1.4, rest(arms(20, 100, 10), mask(6, 36), rags(0, 36), body_s=(1.25, 1.1, 1.25), body_p=(0, 6, 0),
               head=(-20, 0, 0), halo_s=1.5)),
    (1.8, rest(arms(10, 40, 20), mask(1, 4), halo_s=1.0)),
    (2.2, rest(arms(70, 50, 30), mask(7, 44), head=(8, 0, 0), body=(10, 0, 0), halo_s=1.3)),
    (2.55, rest(arms(70, 50, 30), mask(7, 44), head=(8, 0, 0), body=(10, 0, 0), halo_s=1.3)),
    (2.8, rest(arms(30, 70, -10), mask(0, 0), body=(26, 0, 0), body_p=(0, -12, 0), halo_s=1.0)),
    (3.2, rest(halo_s=1.0)),
])
halo(vanish, 2)
vanish.cues.append({"at": 1.4, "name": "burst", "x": 0, "y": 0.5, "z": 0})

# tears itself three ways: one arm, the other, then both
fork = R.anim("fork", 3.2)
seq(fork, [
    (0.0, rest()),
    (0.7, rest(arms(70, -20, 70), mask(), body=(24, 0, 0), head=(20, 0, 0), body_s=(0.9, 0.94, 0.9))),
    (1.2, rest(arms(80, -24, 80), body=(28, 0, 0), head=(24, 0, 0), body_s=(0.84, 0.9, 0.84))),
    (1.4, rest(arm("r", 96, 40, -30), arm("l", 70, -20, 70), mask(4, 24), body=(-4, 26, 0), head=(-8, 0, 0))),
    (1.8, rest(arm("l", 96, 40, -30), arm("r", 40, 20, 40), mask(4, 24), body=(-4, -26, 0), head=(-8, 0, 0))),
    (2.2, rest(arms(30, 110, -20), mask(9, 56), rags(0, 30), body=(-16, 0, 0), head=(-18, 0, 0),
               body_s=(1.2, 1.08, 1.2), halo_s=1.5)),
    (2.55, rest(arms(30, 100, -16), mask(8, 50), rags(0, 24), body=(-12, 0, 0), head=(-14, 0, 0), halo_s=1.3)),
    (3.2, rest(halo_s=1.0)),
])
halo(fork, 2)
fork.cues.append({"at": 1.4, "name": "fork", "x": 0, "y": 2.0, "z": 1.4})

# arms wide, mask open, the halo racing
channel = R.anim("channel", 1.5, loop="loop")
frames = []
for i in range(7):
    j = 0 if i in (0, 6) else (1 if i % 2 else -1)
    frames.append((i * 0.25, rest(arms(34 + 8 * j, 76 + 6 * j, -10, 0, 20 * j), mask(5 + j, 26 + 8 * j),
                                  rags(0, 20 + 5 * j), body=(-8, 0, 3 * j), head=(-10, 9 * j, 0),
                                  body_p=(0, 2 + j, 0))))
seq(channel, frames)
halo(channel, 2)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, rest(arms(34, 76, -10), mask(5, 26), halo_s=1.0)),
    (0.7, rest(arms(70, -30, 90), mask(), rags(0, -8), body=(30, 0, 0), head=(28, 0, 0), body_s=(0.74, 0.8, 0.74),
               halo_s=0.5)),
    (1.0, rest(arms(10, 130, -20), mask(12, 70), rags(0, 46), body=(-22, 0, 0), head=(-30, 0, 0),
               body_s=(1.35, 1.2, 1.35), halo_s=2.0)),
    (1.5, rest(halo_s=1.0)),
])
halo(blast, 1)

stunned = R.anim("stunned", 2.0, loop="loop")
limp = rest(arms(8, 6, -8), rags(0, -4), body=(24, 0, 0), body_p=(0, -12, 0), head=(30, 0, 24),
            mask=mask(3, 30), halo_s=0.8)
seq(stunned, [
    (0.0, limp),
    (0.5, pose(limp, body=(26, 0, 9), head=(26, 18, -6))),
    (1.0, pose(limp, body=(30, 0, 0), head=(36, 0, -22))),
    (1.5, pose(limp, body=(26, 0, -9), head=(26, -18, 6))),
    (2.0, limp),
])
halo(stunned, -0.5)

death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, rest(halo_s=1.0)),
    (0.35, rest(arms(10, 120, -10), mask(10, 60), rags(0, 34), head=(-28, 0, 0), body=(-20, 0, 0), halo_s=1.8)),
    (0.8, rest(arms(70, -20, 80), mask(2, 10), body=(24, 0, -14), head=(26, 0, 16), halo_s=1.0)),
    (1.3, rest(arms(150, 30, 0), mask(8, 40), rags(0, 12), body_s=(0.5, 1.5, 0.5), body_p=(0, 10, 0),
               halo_s=0.5)),
    (1.9, rest(arms(160, 0, -10), mask(12, 80), rags(0, -10), body_s=(1.5, 0.18, 1.5), body_p=(0, -26, 0),
               halo_s=0.2)),
    (2.4, rest(arms(160, 0, -10), mask(16, 90), rags(0, -10), body_s=(0.05, 0.02, 0.05), body_p=(0, -30, 0),
               halo_s=0.0)),
])
halo(death, 2)

SHOTS = {"spawn": [0, 0.9, 1.3, 2.4], "idle": [0, 0.8, 1.5], "walk": [0, 0.4], "rake": [0.6, 1.2, 2.0, 2.35],
         "vanish": [0.4, 0.9, 1.4, 2.2], "fork": [1.2, 1.4, 1.8, 2.2], "channel": [0, 0.25], "blast": [0.7, 1.0],
         "stunned": [0, 1.0], "death": [0.35, 0.8, 1.3, 1.9]}

if __name__ == "__main__":
    finish(R, (8, 7, 2.5), SHOTS, (0, 36, 0), 60, yaw=30, pitch=12)
