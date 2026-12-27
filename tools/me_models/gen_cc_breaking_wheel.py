#!/usr/bin/env python3
"""The Breaking Wheel: the gaol's great spiked wheel, which has grown a face at the hub and two hooked
chains and decided it would rather do the chasing (cc_breaking_wheel). Front is -Z, the way the face
looks; it turns edge on to roll. About 5.5 blocks tall. Times match BreakingWheel.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (end, hitbox_and_shadow, link, merge, new_rig,  # noqa: E402
                                 run, seq, side_box, wave, SIDES)

R = new_rig("cc_breaking_wheel")
HY = 42

R.bone("wheel", (0, HY, 0), "turn")


def round_box(bone, base, turn_, r0, r1, half, z0, z1, mat):
    """A box standing out from the hub: base is 0 up, 90 left, 180 down, 270 right; turn_ tilts it on."""
    if base == 0:
        lo, hi = (-half, HY + r0, z0), (half, HY + r1, z1)
    elif base == 180:
        lo, hi = (-half, HY - r1, z0), (half, HY - r0, z1)
    elif base == 90:
        lo, hi = (-r1, HY - half, z0), (-r0, HY + half, z1)
    else:
        lo, hi = (r0, HY - half, z0), (r1, HY + half, z1)
    if turn_:
        R.box(bone, lo, hi, mat, rot=("z", turn_), origin=(0, HY, 0))
    else:
        R.box(bone, lo, hi, mat)


for base in (0, 90, 180, 270):
    for turn_ in (-22.5, 0, 22.5, 45):
        even = turn_ in (0, 45)
        round_box("wheel", base, turn_, 29, 35.6, 7.3, -4.4 if even else -4, 4.4 if even else 4, "wood_dark")
        round_box("wheel", base, turn_, 35, 37.6, 7.6, -5.4 if even else -5, 5.4 if even else 5, "iron_band")
        round_box("wheel", base, turn_, 27.6, 29.6, 6, -5 if even else -4.6, 5 if even else 4.6, "iron_dark")
    for turn_ in (0, 45):
        round_box("wheel", base, turn_, 10, 29, 2.2, -2.6, 2.6, "wood")
        round_box("wheel", base, turn_, 17, 21, 3, -3.2, 3.2, "rust")
        round_box("wheel", base, turn_, 37, 43, 2.6, -2.6, 2.6, "iron")
        round_box("wheel", base, turn_, 43, 47, 1.2, -1.2, 1.2, "iron_rivet")
    for turn_ in (-22.5, 22.5):
        round_box("wheel", base, turn_, 30.6, 34, 1.8, -5.8, 5.8, "brass")

# ---------------------------------------------------------------- the face at the hub (does not roll)
R.bone("face", (0, HY, 0), "turn")
for turn_ in (0, 45):
    if turn_:
        R.box("face", (-11.5, HY - 11.5, -6), (11.5, HY + 11.5, 6), "iron_dark", rot=("z", 45), origin=(0, HY, 0))
    else:
        R.box("face", (-11.5, HY - 11.5, -6.6), (11.5, HY + 11.5, 6.6), "iron_rivet")
R.box("face", (-8.6, HY - 4, -10), (8.6, HY + 9, -6.6), "iron")
R.box("face", (-10, HY + 5, -11.6), (10, HY + 9.4, -8), "iron_dark")
R.box("face", (-1.6, HY - 2, -12), (1.6, HY + 5, -10), "iron_band")
for s, side in SIDES:
    side_box(R, "face", s, 2.6, 7.4, HY + 1, HY + 5, -10.6, -10, "black")
    side_box(R, "face", s, 3.6, 6.4, HY + 2, HY + 4, -11, -10.6, "hot")
    side_box(R, "face", s, 9, 12, HY + 8, HY + 14, -8, -4, "rust")
for x in (-6.4, -2.6, 1.2, 5):
    R.box("face", (x, HY - 6, -10.2), (x + 1.6, HY - 3.4, -9), "tooth")
R.box("face", (-7, HY - 4.6, -9.6), (7, HY - 3.8, -8), "black")
R.bone("jaw", (0, HY - 5, -6), "face")
R.box("jaw", (-7.4, HY - 12, -10.8), (7.4, HY - 7.4, -6), "iron")
for x in (-5, -1.4, 2.4):
    R.box("jaw", (x, HY - 8, -10.4), (x + 1.8, HY - 5.6, -9.2), "tooth")
R.box("face", (-6, HY - 6, 6.6), (6, HY + 6, 9), "brass")

# ---------------------------------------------------------------- two hooked chains
for s, side in SIDES:
    name = "chain_%s" % side
    R.bone(name, (s * 12, HY - 9, -8), "face")
    run(R, name, (s * 12, HY - 11, -8), "-y", 5, ("iron", "rust"), 7, 4.6, 1.6, step=4.8)
    y = HY - 11 - 4.8 * 5
    R.box(name, (s * 12 - 1.2, y - 4, -9.2), (s * 12 + 1.2, y + 2, -6.8), "iron_dark")
    R.box(name, (s * 12 - 1.2, y - 4, -13), (s * 12 + 1.2, y - 1.8, -9), "iron_dark")
    R.box(name, (s * 12 - 0.8, y - 2, -13), (s * 12 + 0.8, y + 1, -11.4), "iron_rivet")

hitbox_and_shadow(R, 40, 70, 42, 80)


# ---------------------------------------------------------------- animations
def held(spin=0, gape=0, left=0, right=0, lift=0, lean=0, yaw=0, sway=0, glare=0):
    """left and right swing the two chains out from the sides."""
    return {"wheel": (0, 0, spin), "turn": (lean, yaw, sway), "turn@p": (0, lift, 0), "jaw": (gape, 0, 0),
            "chain_l": (0, 0, -left), "chain_r": (0, 0, right), "face@p": (0, 0, -glare)}


idle = R.anim("idle", 3.0, loop="loop", override=False)
wave(idle, "wheel", (0, 0, 7), rate=1)
wave(idle, "face", (4, 9, 0), rate=1, phase=0.3)
wave(idle, "jaw", (8, 0, 0), rate=2, base=(8, 0, 0))
wave(idle, "chain_l", (8, 0, 5), rate=1, base=(0, 0, -6))
wave(idle, "chain_r", (8, 0, 5), rate=1, phase=0.5, base=(0, 0, 6))

# edge on and rolling
walk = R.anim("walk", 1.0, loop="loop")
seq(walk, [(k / 8.0, {"turn": (0, 90, 4 * math.sin(k / 8.0 * math.tau)), "wheel": (0, 0, 45 * k),
                      "chain_l": (30 * math.sin(k / 4.0 * math.pi), 0, -18),
                      "chain_r": (-30 * math.sin(k / 4.0 * math.pi), 0, 18)}) for k in range(9)], interp="linear")

spawn = R.anim("spawn", 2.4)
seq(spawn, [(0.0, held(lean=-90, lift=2)), (0.5, held(lean=-90, lift=2)), (0.9, held(lean=-60, sway=20, spin=90)),
            (1.3, held(lean=-24, sway=-16, spin=200, left=40, right=40)), (1.6, held(lean=10, sway=8, spin=300, gape=40)),
            (1.9, held(lean=-6, sway=-4, spin=345, gape=30, left=20, right=20)), (2.4, held(spin=360))])

roll = R.anim("roll", 3.4)
frames = [(0.0, held()), (0.6, held(yaw=90, spin=-60, lean=0)), (1.05, held(yaw=90, spin=-120)),
          (1.2, held(yaw=90, spin=-120))]
for k in range(1, 9):
    frames.append((1.2 + 0.1 * k, held(yaw=90, spin=-120 + 135 * k, left=50, right=50)))
frames += [(2.3, held(yaw=90, spin=960))]
for k in range(1, 9):
    frames.append((2.3 + 0.1 * k, held(yaw=90, spin=960 - 135 * k, left=50, right=50)))
frames += [(3.4, held(yaw=0, spin=-120))]
seq(roll, frames, interp="linear")

topple = R.anim("topple", 4.4)
flat = held(lean=90, lift=4, left=80, right=80, gape=36)
frames = [(0.0, held()), (0.7, held(lean=-22, gape=30, left=36, right=36)), (1.0, held(lean=-28, gape=40)),
          (1.2, held(lean=26)), (1.4, flat), (1.5, held(lean=72, lift=10, left=60, right=60))]
for t in (1.6, 2.6, 3.6):
    frames.append((t, flat))
    if t < 3.5:
        frames.append((t + 0.3, held(lean=80, lift=12, left=60, right=60, gape=20)))
        frames.append((t + 0.6, held(lean=62, lift=14, left=50, right=50)))
frames += [(3.8, held(lean=60, lift=8)), (4.4, held())]
seq(topple, frames, interp="linear")

spokes = R.anim("spokes", 3.2)
crouch = held(sway=0, gape=10, lift=-3, left=10, right=10, glare=-1)
up = held(lift=22, gape=44, left=62, right=62)
down = held(lift=-6, gape=2, left=30, right=30, glare=2)
turned = lambda p: merge(p, {"wheel": (0, 0, 22.5)})  # noqa: E731
seq(spokes, [(0.0, held()), (0.6, crouch), (0.95, up), (1.2, down), (1.5, down), (1.9, turned(up)),
             (2.2, turned(down)), (2.5, turned(down)), (3.2, turned(held()))])

# spinning on the spot, the chains flung out level
flail = R.anim("flail", 3.2)
frames = [(0.0, held()), (0.7, held(yaw=-60, lean=-6, left=30, right=30, gape=20)), (1.1, held(yaw=-80, left=54, right=54))]
for k in range(1, 15):
    t = 1.1 + 0.1 * k
    frames.append((t, held(yaw=-80 + 100 * k, left=100, right=100, lift=4, gape=34)))
frames += [(2.9, held(yaw=1380, left=40, right=40)), (3.2, held(yaw=1440))]
seq(flail, frames, interp="linear")

jam = R.anim("jam", 1.2)
seq(jam, [(0.0, held(yaw=90, spin=0)), (0.1, held(yaw=90, lean=0, sway=-26, spin=-30, gape=44, left=70, right=70)),
          (0.3, held(yaw=90, sway=18, spin=10, gape=30, left=20, right=20)), (0.55, held(yaw=90, sway=-12, spin=-10)),
          (0.8, held(yaw=90, sway=7, gape=14)), (1.2, held(yaw=90))])

channel = R.anim("channel", 1.0, loop="loop")
frames = []
for k in range(11):
    j = 1 if k % 2 else -1
    frames.append((k * 0.1, held(spin=14 * j, gape=26 + 18 * j, left=30 + 14 * j, right=30 - 14 * j, lift=1 + j)))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [(0.0, held(gape=20)), (0.7, held(yaw=-70, lift=-6, lean=-12, gape=6)),
            (1.0, held(yaw=400, lift=20, left=130, right=130, gape=46, glare=3)), (1.5, held(yaw=720))])

stunned = R.anim("stunned", 1.6, loop="loop")
frames = []
for k in range(9):
    a = math.tau * k / 8
    frames.append((0.2 * k, held(lean=72 + 9 * math.cos(a), sway=12 * math.sin(a), lift=10, spin=45 * k,
                                 gape=30, left=60, right=60)))
seq(stunned, frames, interp="linear")

death = R.anim("death", 2.2, loop="hold")
seq(death, [(0.0, held()), (0.4, held(yaw=200, lean=-14, gape=44, left=80, right=80)),
            (0.8, held(yaw=420, lean=20, sway=26, spin=120, left=70, right=70, gape=30)),
            (1.2, held(yaw=600, lean=50, sway=-22, spin=200, left=60, right=60)),
            (1.6, held(yaw=720, lean=90, lift=6, spin=250, left=80, right=80, gape=46)),
            (1.8, held(yaw=720, lean=82, lift=10, spin=250, left=80, right=80, gape=40)),
            (2.2, held(yaw=720, lean=90, lift=5, spin=250, left=86, right=86, gape=52))])

SHOTS = {"spawn": [0, 1.3, 1.6, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.25, 0.5], "roll": [1.05, 1.5, 2.6],
         "topple": [1.0, 1.4, 1.9], "spokes": [0.95, 1.2, 1.9], "flail": [0.7, 1.5, 2.0], "jam": [0.1, 0.55],
         "channel": [0, 0.1], "blast": [0.7, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.4, 1.2, 2.2]}
KEYS = [("roll", 1.4), ("topple", 1.0), ("topple", 1.4), ("spokes", 0.95), ("flail", 1.5), ("jam", 0.1),
        ("channel", 0.1), ("stunned", 0.0), ("spawn", 1.3), ("death", 1.2), ("death", 2.2), ("walk", 0.25)]

if __name__ == "__main__":
    end(R, (7, 6, 2.5), SHOTS, KEYS, (0, 40, -4), 66)
