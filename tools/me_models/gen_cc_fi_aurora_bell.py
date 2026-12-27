#!/usr/bin/env python3
"""The Aurora Bell: a sky jelly that drifts in the polar night, trailing four coloured lamps (cc_fi_aurora_bell).

Front is -Z, the model's right is +X. It floats with its bell 3 to 5 blocks up.
Times match AuroraBell.java.
"""

import os
import sys

os.environ["ME_OUT"] = "freezingice/me_attacks"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fi_kit import hitbox_and_shadow, new_rig, octa, run, seq, wave  # noqa: E402
from me_boss_kit import polar  # noqa: E402

R = new_rig("cc_fi_aurora_bell")

# ---------------------------------------------------------------- the bell and its cold heart
R.bone("body", (0, 58, 0), "turn")
R.bone("bell", (0, 58, 0), "body")
octa(R, "bell", (0, 61, 0), 22, 4, "fi_membrane")
octa(R, "bell", (0, 68, 0), 19.6, 3.6, "fi_membrane")
octa(R, "bell", (0, 74, 0), 15.4, 3, "fi_membrane_deep")
octa(R, "bell", (0, 78.6, 0), 9.6, 2, "fi_membrane_deep")
octa(R, "bell", (0, 81, 0), 4, 1.2, "fi_white")
for angle in range(0, 360, 45):
    rot = ("y", 45) if angle % 90 else None
    x, y, z = polar(angle, 22.6, 56.4)
    R.cbox("bell", (x, y, z), (9, 5, 9), "fi_membrane_deep", rot=rot)
    x, y, z = polar(angle, 24, 53.2)
    R.cbox("bell", (x, y, z), (3.6, 3.6, 3.6), "fi_white" if angle % 90 else "fi_teal", rot=rot)
    x, y, z = polar(angle, 21.6, 65.6)
    R.cbox("bell", (x, y, z), (2.6, 7, 2.6), "fi_teal" if angle % 90 else "fi_pink", rot=rot)
R.bone("heart", (0, 58, 0), "body")
R.box("heart", (-6, 50, -6), (6, 62, 6), "fi_white")
R.box("heart", (-8, 53, -3), (8, 59, 3), "fi_blue")
R.box("heart", (-3, 53, -8), (3, 59, 8), "fi_blue")
R.box("heart", (-4, 46, -4), (4, 51, 4), "fi_pink")
# Two eyes under the front rim
for s in (-1, 1):
    R.box("bell", (6 * s - 2.4, 55, -23), (6 * s + 2.4, 61, -20.6), "fi_white")
    R.box("bell", (6 * s - 1, 56, -23.6), (6 * s + 1, 59, -22.8), "black")

# ---------------------------------------------------------------- thin frills
FRILLS = []
for n, angle in enumerate((0, 90, 180, 270)):
    name = "frill_%d" % n
    x, _, z = polar(angle, 9, 0)
    R.bone(name, (x, 52, z), "body")
    w, d = (5, 1) if angle % 180 == 0 else (1, 5)
    for i in range(4):
        y = 52 - (i + 1) * 7
        off = (-1, 1, -1, 1)[i] * 1.4
        R.box(name, (x - w / 2 + (off if w > d else 0), y, z - d / 2 + (off if d > w else 0)),
              (x + w / 2 + (off if w > d else 0), y + 7, z + d / 2 + (off if d > w else 0)),
              "fi_membrane" if i < 2 else "fi_membrane_deep")
    FRILLS.append(name)

# ---------------------------------------------------------------- four long arms, each with its own lamp
TENTACLES = []
LAMPS = ("fi_blue", "fi_teal", "fi_pink", "fi_green")
for n, angle in enumerate((45, 135, 225, 315)):
    x, _, z = polar(angle, 16, 0)
    a, b, c, lamp = ("t%d_%s" % (n, part) for part in ("a", "b", "c", "lamp"))
    R.bone(a, (x, 55, z), "body")
    R.box(a, (x - 2.4, 42, z - 2.4), (x + 2.4, 55, z + 2.4), "fi_membrane")
    R.bone(b, (x, 42, z), a)
    R.box(b, (x - 1.8, 29, z - 1.8), (x + 1.8, 42.4, z + 1.8), "fi_membrane")
    R.bone(c, (x, 29, z), b)
    R.box(c, (x - 1.2, 18, z - 1.2), (x + 1.2, 29.4, z + 1.2), "fi_membrane_deep")
    R.bone(lamp, (x, 18, z), c)
    R.box(lamp, (x - 4.6, 15.4, z - 4.6), (x + 4.6, 18, z + 4.6), "fi_iron")
    R.box(lamp, (x - 3.6, 7, z - 3.6), (x + 3.6, 15.4, z + 3.6), LAMPS[n])
    for dx, dz in ((-4.4, -4.4), (3.2, -4.4), (-4.4, 3.2), (3.2, 3.2)):
        R.box(lamp, (x + dx, 7, z + dz), (x + dx + 1.2, 15.4, z + dz + 1.2), "fi_iron")
    R.box(lamp, (x - 4, 5, z - 4), (x + 4, 7, z + 4), "fi_iron")
    R.box(lamp, (x - 1.4, 2, z - 1.4), (x + 1.4, 5, z + 1.4), LAMPS[n])
    TENTACLES.append((a, b, c, lamp, x / 16.0, z / 16.0))

hitbox_and_shadow(R, 36, 72, 58, 32)


# ---------------------------------------------------------------- animations
def splay(amount, curl=0.0):
    """amount swings every long arm out from the middle; curl bends their ends further."""
    pose = {}
    for a, b, c, lamp, x, z in TENTACLES:
        sx, sz = (1 if x > 0 else -1), (1 if z > 0 else -1)
        for bone, share in ((a, 1.0), (b, curl), (c, curl * 0.8)):
            pose[bone] = (amount * share * sz * 0.7, 0, amount * share * sx * 0.7)
    return pose


def squeeze(k):
    """k > 0 draws the bell in tall, k < 0 flings it wide."""
    return {"bell@s": (1 - k * 0.22, 1 + k * 0.3, 1 - k * 0.22)}


def furl(amount):
    """Draws the frills up so they do not go through the floor."""
    return {name + "@s": (1, amount, 1) for name in FRILLS}


def drift(a, rate, amp, lag=0.12):
    for n, (top, mid, end, lamp, x, z) in enumerate(TENTACLES):
        sx, sz = (1 if x > 0 else -1), (1 if z > 0 else -1)
        for i, bone in enumerate((top, mid, end)):
            wave(a, bone, (amp * sz * 0.7, 0, amp * sx * 0.7), rate=rate, phase=(n * 0.13 - i * lag) % 1.0)
        wave(a, lamp, (amp * 0.8, 0, amp * 0.8), rate=rate, phase=(n * 0.21 + 0.5) % 1.0)
    for n, name in enumerate(FRILLS):
        wave(a, name, (amp, 0, amp), rate=rate, phase=(n * 0.25) % 1.0)


idle = R.anim("idle", 3.2, loop="loop", override=False)
wave(idle, "body", (0, 3, 0), rate=1, channel="position")
wave(idle, "bell", (-0.05, 0.07, -0.05), rate=2, base=(1, 1, 1), channel="scale")
wave(idle, "heart", (0.14, 0.14, 0.14), rate=2, phase=0.3, base=(1, 1, 1), channel="scale")
wave(idle, "bell", (3, 0, 3), rate=1, phase=0.2)
drift(idle, 1, 9)

walk = R.anim("walk", 1.6, loop="loop", override=False)
wave(walk, "body", (0, 4, 0), rate=1, channel="position")
wave(walk, "bell", (-0.1, 0.14, -0.1), rate=1, base=(1, 1, 1), channel="scale")
wave(walk, "bell", (4, 0, 0), rate=1, base=(10, 0, 0))
for a, b, c, lamp, x, z in TENTACLES:
    wave(walk, a, (10, 0, 0), rate=1, base=(-14, 0, 0))
    wave(walk, b, (13, 0, 0), rate=1, phase=-0.15, base=(-10, 0, 0))
    wave(walk, c, (15, 0, 0), rate=1, phase=-0.3, base=(-8, 0, 0))

spawn = R.anim("spawn", 2.4)
small = dict(splay(-3, 0.5), **{"body@p": (0, 46, 0), "bell@s": 0.2, "heart@s": 0.2})
seq(spawn, [
    (0.0, small),
    (0.6, dict(splay(-3, 0.5), **{"body@p": (0, 34, 0), "bell@s": 0.35, "heart@s": 1.6})),
    (1.3, dict(splay(36, 0.7), **{"body@p": (0, 10, 0), "bell@s": (1.24, 0.8, 1.24), "heart@s": 1.3})),
    (1.7, dict(splay(-3, 0.5), **squeeze(0.9), **{"body@p": (0, -8, 0), "heart@s": 1.6})),
    (2.05, dict(splay(20, 0.6), **squeeze(-0.5), **{"body@p": (0, 3, 0)})),
    (2.4, {}),
])
spawn.cues.append({"at": 1.3, "name": "roar", "x": 0, "y": 3.6, "z": 0})

# Three great beats: a ring low, a ring high, a ring low
pulse = R.anim("pulse", 3.8)
frames = [(0.0, {})]
for at, high in ((1.1, False), (2.1, True), (3.1, False)):
    drop_to = -6 if not high else 6
    frames.append((at - 0.3, dict(splay(-3, 0.5), **squeeze(1.0), **{"body@p": (0, drop_to + 10, 0),
                                                                     "heart@s": 0.8})))
    frames.append((at + 0.04, dict(splay(46 if not high else 78, 0.3), **squeeze(-0.9),
                                   **{"body@p": (0, drop_to - 6 if not high else 6, 0), "heart@s": 1.6})))
frames.append((3.8, {}))
seq(pulse, frames, interp="linear")
for at in (1.1, 2.1, 3.1):
    pulse.cues.append({"at": at, "name": "clap", "x": 0, "y": 0.5 if at != 2.1 else 2.0, "z": 0})

# Lashes its arms out in a cross, then turns and lashes again
sting = R.anim("sting", 3.0)
drawn = dict(splay(-3, 0.5), **squeeze(0.9), **{"body@p": (0, 8, 0), "heart@s": 0.8})
flung = dict(splay(86, 0.12), **squeeze(-0.7), **{"body@p": (0, -10, 0), "heart@s": 1.6})
seq(sting, [
    (0.0, {}),
    (0.6, drawn),
    (1.05, drawn),
    (1.2, flung),
    (1.45, flung),
    (1.65, dict(drawn, **{"turn": (0, 45, 0)})),
    (1.85, dict(drawn, **{"turn": (0, 45, 0)})),
    (2.0, dict(flung, **{"turn": (0, 45, 0)})),
    (2.3, dict(flung, **{"turn": (0, 45, 0)})),
    (3.0, {}),
], interp="linear")
sting.cues.append({"at": 1.2, "name": "slash", "x": 0, "y": 1.0, "z": 0})
sting.cues.append({"at": 2.0, "name": "slash", "x": 0, "y": 1.0, "z": 0})

# Sinks: four lamps strike the corners, then the heart itself comes down
plunge = R.anim("drop", 3.0)
seq(plunge, [
    (0.0, {}),
    (0.7, dict(splay(-3, 0.5), **squeeze(0.8), **{"body@p": (0, 14, 0)})),
    (1.05, dict(splay(52, 0.25), **{"body@p": (0, 14, 0), "bell@s": (1.1, 0.9, 1.1)})),
    (1.2, dict(splay(56, 0.1), **furl(0.6), **{"body@p": (0, -27, 0), "bell@s": (1.2, 0.84, 1.2)})),
    (1.45, dict(splay(-3, 0.5), **squeeze(1.0), **{"body@p": (0, 16, 0), "heart@s": 1.4})),
    (1.65, dict(splay(-3, 0.5), **squeeze(1.1), **{"body@p": (0, 20, 0), "heart@s": 1.6})),
    (1.8, dict(splay(96, 0.3), **squeeze(-0.6), **furl(0.15), **{"body@p": (0, -40, 0), "heart@s": 1.6})),
    (2.15, dict(splay(92, 0.3), **squeeze(-0.3), **furl(0.15), **{"body@p": (0, -38, 0), "heart@s": 1.3})),
    (3.0, {}),
], interp="linear")
plunge.cues.append({"at": 1.8, "name": "slam", "x": 0, "y": 0.2, "z": 0})

channel = R.anim("channel", 2.4, loop="loop")
for n, (top, mid, end, lamp, x, z) in enumerate(TENTACLES):
    sx, sz = (1 if x > 0 else -1), (1 if z > 0 else -1)
    wave(channel, top, (8 * sz, 0, 8 * sx), rate=1, phase=n * 0.25, base=(24 * sz, 0, 24 * sx))
    wave(channel, mid, (12 * sz, 0, 12 * sx), rate=1, phase=n * 0.25 - 0.15, base=(16 * sz, 0, 16 * sx))
    wave(channel, end, (16 * sz, 0, 16 * sx), rate=1, phase=n * 0.25 - 0.3)
    wave(channel, lamp, (0.3, 0.3, 0.3), rate=2, phase=n * 0.25, base=(1.15, 1.15, 1.15), channel="scale")
wave(channel, "body", (0, 3, 0), rate=1, channel="position", phase=0.2)
wave(channel, "heart", (0.35, 0.35, 0.35), rate=4, base=(1.35, 1.35, 1.35), channel="scale")
wave(channel, "turn", (0, 14, 0), rate=1)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, splay(24, 0.6)),
    (0.7, dict(splay(-3, 0.5), **squeeze(1.2), **{"body@p": (0, 16, 0), "heart@s": 1.6, "turn": (0, 180, 0)})),
    (1.0, dict(splay(100, 0.3), **squeeze(-1.2), **{"body@p": (0, -10, 0), "heart@s": 0.6, "turn": (0, 340, 0)})),
    (1.5, {"turn": (0, 360, 0)}),
])
blast.cues.append({"at": 1.0, "name": "roar", "x": 0, "y": 3.0, "z": 0})

stunned = R.anim("stunned", 1.6, loop="loop")
sunk = dict(splay(70, 0.5), **furl(0.4), **{"body@p": (0, -36, 0), "bell": (14, 0, 12), "bell@s": (1.14, 0.8, 1.14),
                               "heart@s": 0.7})
seq(stunned, [
    (0.0, sunk),
    (0.4, dict(sunk, **{"bell": (0, 0, 16), "heart@s": 1.0})),
    (0.8, dict(sunk, **{"bell": (-14, 0, 6), "heart@s": 0.6})),
    (1.2, dict(sunk, **{"bell": (0, 0, -6), "heart@s": 0.9})),
    (1.6, sunk),
])

death = R.anim("death", 2.2, loop="hold")
spent = dict(splay(96, 0.4), **furl(0.12), **{"body@p": (0, -46, 0), "bell": (10, 0, 16), "bell@s": (1.3, 0.34, 1.3),
                                "heart@s": 0.0})
seq(death, [
    (0.0, {}),
    (0.4, dict(splay(-3, 0.5), **squeeze(1.0), **{"body@p": (0, 16, 0), "heart@s": 1.6})),
    (0.8, dict(splay(40, 0.6), **squeeze(-0.8), **{"body@p": (0, -4, 0), "heart@s": 1.4, "bell": (0, 0, -18)})),
    (1.15, dict(splay(10, 1.0), **squeeze(0.4), **{"body@p": (0, -18, 0), "heart@s": 1.6, "bell": (0, 0, 12)})),
    (1.7, spent),
    (2.2, spent),
])
death.cues.append({"at": 1.65, "name": "thud", "x": 0, "y": 0.2, "z": 0})

SHOTS = {"spawn": [0, 0.6, 1.3, 1.7], "idle": [0, 0.8, 1.6], "walk": [0, 0.8], "pulse": [0.8, 1.14, 2.14, 3.14],
         "sting": [0.6, 1.2, 1.85, 2.0], "drop": [1.05, 1.2, 1.65, 1.8], "channel": [0, 0.6], "blast": [0.7, 1.0],
         "stunned": [0, 0.8], "death": [0.4, 1.15, 2.2]}

if __name__ == "__main__":
    run(R, (9, 9, 3.5), SHOTS, (0, 44, 0), 58, yaw=32, pitch=14)
