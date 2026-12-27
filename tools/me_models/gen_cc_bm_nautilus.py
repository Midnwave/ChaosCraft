#!/usr/bin/env python3
"""The Nautilus Oracle: a drifting spiral shell with one great eye and a skirt of tentacles (cc_bm_nautilus).

Front is -Z, the model's right is +X. About 4.5 blocks tall. Times match NautilusOracle.java.
"""

import math
import os
import sys

os.environ["ME_OUT"] = "bluemoon"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_bm_kit import (SIDES, TAU, ball, bob, finish, hitbox_and_shadow, moved, new_rig, seg,  # noqa: E402
                           seq, side_box, smooth, wave)

R = new_rig("cc_bm_nautilus")

R.bone("body", (0, 40, 0), "turn")
R.bone("shell", (0, 44, 2), "body")


def arc_box(bone, centre, a, radius, length, thick, width, mat, dx=0.0):
    """A plank lying along a circle in the side view, a degrees round from the top (toward the back)."""
    turn = ((a + 45) % 90) - 45
    swapped = int(round((a - turn) / 90)) % 2 == 1
    y = centre[1] + radius * math.cos(math.radians(a))
    z = centre[2] + radius * math.sin(math.radians(a))
    tall, deep = (length, thick) if swapped else (thick, length)
    R.box(bone, (centre[0] + dx - width / 2, y - tall / 2, z - deep / 2),
          (centre[0] + dx + width / 2, y + tall / 2, z + deep / 2), mat,
          rot=("x", turn) if turn else None, origin=(centre[0] + dx, y, z))


# ---------------------------------------------------------------- the shell: a tightening spiral
HUB = (0, 46, 10)
for k in range(30):
    a = -45 + 22.5 * k
    radius = 24.0 * (0.937 ** k)
    thick = max(2.4, 11.5 * (0.93 ** k))
    width = max(6.0, 25.0 * (0.945 ** k)) - 0.07 * (k % 3)
    mat = "bm_shell_band" if k % 4 == 1 else "bm_shell"
    arc_box("shell", HUB, a, radius, radius * 0.46 + 2.2, thick, width, mat)
    if k % 2 == 0 and radius > 9:
        for s in (-1, 1):
            arc_box("shell", HUB, a, radius + thick * 0.46, radius * 0.16, 2.2, 3.0, "bm_pearl",
                    dx=s * (width / 2 - 2.4))
for s, side in SIDES:
    R.box("shell", (s * 2.5, 42, 6), (s * 9.6, 50, 14), "bm_shell", rot=("x", 45), origin=(s * 6, 46, 10))
    R.box("shell", (s * 9.4, 44, 8), (s * 10.8, 48, 12), "bm_glow_violet", rot=("x", 45), origin=(s * 10, 46, 10))

# ---------------------------------------------------------------- hood, face and the eye
R.bone("hood", (0, 56, -4), "body")
R.box("hood", (-14, 50, -20), (14, 57, -2), "bm_shell_band")
R.box("hood", (-12, 56, -17), (12, 60, -4), "bm_shell_band")
R.box("hood", (-15, 46, -14), (15, 52, -3), "bm_shell")
R.box("hood", (-9, 52.5, -23), (9, 56, -18), "bm_shell_band", rot=("x", 22.5), origin=(0, 55, -19))
for s in (-1, 1):
    R.box("hood", (s * 6, 59.5, -14), (s * 8.4, 68, -11.6), "bm_dusk", rot=("z", -22.5 * s), origin=(s * 7, 60, -13))
    R.box("hood", (s * 8.6, 66, -13.8), (s * 11.4, 69, -11.8), "bm_glow_violet", rot=("z", -22.5 * s),
          origin=(s * 7, 60, -13))

R.box("body", (-12, 29, -18), (12, 51, -1), "bm_skin")
R.box("body", (-10, 26, -15), (10, 30, -1), "bm_skin")
R.box("body", (-8, 30, -2), (8, 40, 7), "bm_dusk")
R.bone("eye", (0, 40, -19), "body")
R.box("eye", (-8.5, 33, -21.5), (8.5, 47, -18), "bm_pearl")
R.box("eye", (-5.5, 34.5, -23), (5.5, 45.5, -21), "bm_glow_violet")
R.box("eye", (-6.8, 37, -22.4), (6.8, 43, -21.2), "bm_glow_violet")
R.box("eye", (-1.7, 35.5, -24), (1.7, 44.5, -22.6), "bm_void")
R.box("eye", (1.8, 42, -24.4), (3.6, 43.8, -23.2), "bm_glow_white")
# lids: parked above and below the eye, sliding over it to shut
R.bone("lid_top", (0, 51, -23), "body")
R.box("lid_top", (-10, 47, -25.6), (10, 52, -22.4), "bm_skin")
R.box("lid_top", (-9, 46.2, -26), (9, 47.4, -23.4), "bm_dusk_dark")
R.bone("lid_bot", (0, 29, -23), "body")
R.box("lid_bot", (-10, 28, -25.4), (10, 33, -22.2), "bm_skin")
R.box("lid_bot", (-9, 32.6, -25.8), (9, 33.8, -23.2), "bm_dusk_dark")
for s, side in SIDES:
    side_box(R, "body", s, 9.5, 13, 34, 46, -20, -15, "bm_skin")
    side_box(R, "body", s, 11.6, 13.4, 38, 41, -19, -16.6, "bm_glow")

# ---------------------------------------------------------------- eight arms
ROOTS = [(3.4, 29, -15), (9, 30, -12), (10.5, 30, -5), (5, 29, -2)]
ARMS = []
n = 0
for s, side in SIDES:
    for k, (x, y, z) in enumerate(ROOTS):
        n += 1
        a, b = "tent%d" % n, "tentb%d" % n
        lean = (-18, -7, 4, 14)[k]
        out = (5, 15, 24, 14)[k]
        R.bone(a, (x * s, y, z), "body", rotation=(lean, 0, out * s))
        side_box(R, a, s, x - 2.3 + 0.07 * k, x + 2.3 - 0.05 * k, y - 15, y + 1, z - 2.3, z + 2.3, "bm_skin")
        side_box(R, a, s, x - 2.7, x + 2.7, y - 6, y - 4, z - 2.7, z + 2.7, "bm_dusk")
        R.bone(b, (x * s, y - 14, z), a, rotation=(-lean * 0.7, 0, -out * 0.4 * s))
        side_box(R, b, s, x - 1.7, x + 1.7, y - 27, y - 13, z - 1.7, z + 1.7, "bm_skin")
        side_box(R, b, s, x - 2.1, x + 2.1, y - 20, y - 18.6, z - 2.1, z + 2.1, "bm_dusk")
        side_box(R, b, s, x - 1.2, x + 1.2, y - 31, y - 26.6, z - 1.2, z + 1.2, "bm_glow")
        ARMS.append((a, b, s, k))

hitbox_and_shadow(R, 32, 66, 42, 40)


# ---------------------------------------------------------------- animations
def arms(x=0.0, z=0.0, bx=None, bz=0.0, front=None):
    """All eight alike: x swings them back (+) or forward (-), z spreads them out."""
    out = {}
    for a, b, s, k in ARMS:
        ax = x if front is None or k > 1 else front
        out[a] = (ax, 0, z * s)
        out[b] = (ax * 0.6 if bx is None else bx, 0, bz * s)
    return out


def lids(shut):
    """0 wide open, 1 closed."""
    return {"lid_top@p": moved(0, -7.4 * shut, -0.3 * shut), "lid_bot@p": moved(0, 6.6 * shut, -0.3 * shut)}


def writhe(a, rate, amp, base=0.0, spread=0.0):
    for i, (up, low, s, k) in enumerate(ARMS):
        phase = i * 0.17
        wave(a, up, (amp, 0, amp * 0.5 * s), rate=rate, phase=phase, base=(base, 0, spread * s), dt=0.08)
        wave(a, low, (amp * 1.6, 0, amp * 0.6 * s), rate=rate, phase=phase - 0.18, base=(base * 0.5, 0, 0), dt=0.08)


idle = R.anim("idle", 2.4, loop="loop", override=False)
writhe(idle, 1, 9)
bob(idle, "body", 3.0, rate=1)
wave(idle, "shell", (3, 0, 2), rate=1, phase=0.3)
wave(idle, "hood", (3, 0, 0), rate=1, phase=0.15)
wave(idle, "eye", (0, 7, 0), rate=1, phase=0.6)

walk = R.anim("walk", 1.2, loop="loop", override=False)
writhe(walk, 1, 16, base=30)
bob(walk, "body", 3.6, rate=1, phase=0.2)
wave(walk, "body", (5, 0, 0), rate=1, base=(9, 0, 0))
wave(walk, "shell", (5, 0, 3), rate=1, phase=0.4)

spawn = R.anim("spawn", 2.0)
seq(spawn, [
    (0.0, dict({"body@p": moved(0, -66, 0), "body": (-50, 0, 0)}, **dict(arms(-40, -8, -70), **lids(1)))),
    (0.8, dict({"body@p": moved(0, -12, 0), "body": (-34, 0, 0)}, **dict(arms(34, 4, 30), **lids(1)))),
    (1.3, dict({"body@p": moved(0, 8, 0), "body": (6, 0, 0)}, **dict(arms(-20, 62, -30), **lids(1)))),
    (1.55, dict({"body@p": moved(0, 2, 0), "eye@s": 1.3}, **dict(arms(-6, 30, -10), **lids(0)))),
    (2.0, {}),
])

# Lash: the arms rear back and whip the floor at 1.3, then again, narrower, at 2.1
lash = R.anim("lash", 3.0)
back = dict({"body": (-18, 0, 0), "hood": (-10, 0, 0), "body@p": moved(0, 6, 0)}, **arms(46, 34, 60, 0))
whip = dict({"body": (20, 0, 0), "body@p": moved(0, -5, 0), "shell": (-8, 0, 0)}, **arms(-84, 44, -26, 0))
tight = dict({"body": (24, 0, 0), "body@p": moved(0, -6, 0), "shell": (-10, 0, 0)}, **arms(-90, 14, -30, 0))
seq(lash, [
    (0.0, {}),
    (0.9, back),
    (1.3, whip),
    (1.55, whip),
    (1.85, dict({"body": (-14, 0, 0), "body@p": moved(0, 4, 0)}, **arms(30, 10, 50, 0))),
    (2.1, tight),
    (2.4, tight),
    (3.0, {}),
])

# Gaze: the eye shuts, then opens wide from 1.5 to 2.5
gaze = R.anim("gaze", 3.4)
seq(gaze, [
    (0.0, lids(0)),
    (0.5, dict({"body": (8, 0, 0), "body@p": moved(0, 4, 0)}, **dict(arms(-30, -12, -70), **lids(1)))),
    (1.2, dict({"body": (12, 0, 0), "body@p": moved(0, 6, 0), "eye@s": 1.0}, **dict(arms(-36, -14, -84), **lids(1)))),
    (1.5, dict({"body": (-6, 0, 0), "body@p": moved(0, 8, 0), "eye@s": 1.55, "hood": (-16, 0, 0)},
               **dict(arms(20, 78, 10), **lids(-0.2)))),
    (2.5, dict({"body": (-6, 0, 0), "body@p": moved(0, 8, 0), "eye@s": 1.6, "hood": (-16, 0, 0)},
               **dict(arms(24, 80, 14), **lids(-0.2)))),
    (2.8, dict({"eye@s": 1.0}, **dict(arms(0, 16), **lids(0.8)))),
    (3.4, lids(0)),
])

# Spin: it whirls with two ropes of arms flung out, from 1.2 to 3.2
spin = R.anim("spin", 3.8)
flung = {}
for up, low, s, k in ARMS:
    reach = k in (1, 2)
    flung[up] = (10 if reach else 30, 0, (78 if reach else 20) * s)
    flung[low] = (0, 0, (10 if reach else 0) * s)
seq(spin, [
    (0.0, {}),
    (0.8, dict({"body@p": moved(0, 6, 0), "body": (-8, 0, 0)}, **arms(-30, -14, -60))),
    (1.2, dict({"body@p": moved(0, -13, 0)}, **flung)),
    (3.2, dict({"body@p": moved(0, -13, 0)}, **flung)),
    (3.8, {}),
])


def whirl(t):
    # half a turn with the two ropes out, then it unwinds on the way back
    wind = -30 * math.sin(math.pi * seg(t, 0.4, 1.2))
    return (0, wind + 180 * seg(t, 1.2, 3.2) + 180 * smooth(seg(t, 3.2, 3.8)), 0)


spin.bake("turn", "rotation", whirl, dt=0.05)

channel = R.anim("channel", 1.6, loop="loop")
writhe(channel, 2, 8, base=-12, spread=46)
bob(channel, "body", 2.4, rate=2, phase=0.1)
wave(channel, "shell", (6, 0, 0), rate=2)
wave(channel, "eye", (0.14, 0.14, 0), rate=4, base=(1.15, 1.15, 1), channel="scale")
wave(channel, "hood", (6, 0, 0), rate=2, base=(-12, 0, 0))

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, {}),
    (0.7, dict({"body@p": moved(0, 9, 0), "body": (14, 0, 0), "eye@s": 0.8},
               **dict(arms(-50, -16, -96), **lids(0.7)))),
    (1.0, dict({"body@p": moved(0, -4, 0), "body": (-16, 0, 0), "eye@s": 1.7, "hood": (-22, 0, 0)},
               **dict(arms(-10, 92, -10), **lids(-0.3)))),
    (1.5, {}),
])

stunned = R.anim("stunned", 2.0, loop="loop")
limp = dict({"body@p": moved(0, -20, 0), "body": (6, 0, 14), "hood": (14, 0, 0), "eye@s": 0.95},
            **dict(arms(-46, 56, -40, 14), **lids(0.55)))
seq(stunned, [
    (0.0, limp),
    (0.5, dict(limp, **{"body": (4, 10, 6), "eye": (0, 0, 40)})),
    (1.0, dict(limp, **{"body": (6, 0, -14), "eye": (0, 0, 0)})),
    (1.5, dict(limp, **{"body": (4, -10, -4), "eye": (0, 0, -40)})),
    (2.0, limp),
])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, {}),
    (0.4, dict({"body@p": moved(0, 9, 0), "body": (-22, 0, 0), "eye@s": 1.5}, **arms(30, 70, 40))),
    (1.2, dict({"body@p": moved(0, -20, 0), "body": (10, 0, 30), "shell": (0, 0, 8)},
               **dict(arms(-60, 40, -30), **lids(0.6)))),
    (1.6, dict({"body@p": moved(0, -26, 0), "body": (2, 0, 68)}, **dict(arms(-74, 20, -20), **lids(0.9)))),
    (2.2, dict({"body@p": moved(-4, -24, 0), "body": (0, 0, 80)}, **dict(arms(-80, 10, -40), **lids(1)))),
])

SHOTS = {"spawn": [0, 0.8, 1.3, 1.55, 2.0], "idle": [0, 0.6, 1.2, 1.8], "walk": [0, 0.3, 0.6, 0.9],
         "lash": [0.9, 1.3, 1.85, 2.1, 2.6], "gaze": [0.5, 1.2, 1.5, 2.5, 2.8], "spin": [0.8, 1.2, 1.7, 2.4, 3.4],
         "channel": [0, 0.4, 0.8], "blast": [0.7, 1.0, 1.25], "stunned": [0, 0.5, 1.5], "death": [0.4, 1.2, 1.6, 2.2]}

if __name__ == "__main__":
    finish(R, (7, 7, 2), SHOTS, (0, 34, 2), 52, yaw=38, pitch=12)
