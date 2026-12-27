#!/usr/bin/env python3
"""The Censer Penitent: a hooded thing in ash robes that never touches the floor, wound in its own chains
and swinging a great smoking censer (cc_censer_penitent). Front is -Z. About 4 blocks tall with the air
under it. Times match CenserPenitent.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig, octa,  # noqa: E402
                                 run, seq, side_box, wave, SIDES)

R = new_rig("cc_censer_penitent")

# ---------------------------------------------------------------- the robe, tapering to rags
R.bone("body", (0, 26, 0), "turn")
R.box("body", (-9, 26, -6), (9, 44, 6), "robe_ash")
R.box("body", (-11, 39, -7), (11, 45, 7), "robe_black")
R.box("body", (-10, 25, -7), (10, 29, 7), "rope")
for y, x, z in ((19, 10.5, 7.6), (13, 9, 6.6)):
    R.box("body", (-x, y, -z), (x, y + 7, z), "robe_ash")
# chains wound round it
for turn_ in (-45, 45):
    R.box("body", (-1.4, 26, -7.6), (1.4, 45, -6.6), "iron_band", rot=("z", turn_ / 2), origin=(0, 35, -7))
for y in (31, 37):
    R.box("body", (-10, y, -6.8), (10, y + 1.6, 6.8), "iron_dark")
R.box("body", (-2.6, 31.6, -8.4), (2.6, 36.6, -7.4), "brass")
for i, (x, z) in enumerate(((-7, -4), (0, -5), (7, -4), (-6, 4), (5, 5))):
    name = "rag%d" % i
    R.bone(name, (x, 14, z), "body")
    R.box(name, (x - 3, 5 + (i % 2) * 2, z - 1), (x + 3, 14, z + 1), "robe_black")
    R.box(name, (x - 1.6, 1 + (i % 3), z - 0.7), (x + 1.2, 6 + (i % 2) * 2, z + 0.7), "robe_black")

# ---------------------------------------------------------------- the hood
R.bone("hood", (0, 45, 0), "body")
R.box("hood", (-8, 45, -5), (8, 58, 8), "robe_black")
R.box("hood", (-8.8, 56, -8), (8.8, 60, 8.8), "robe_ash")
R.box("hood", (-8.8, 45, -8), (-6, 56, -5), "robe_ash")
R.box("hood", (6, 45, -8), (8.8, 56, -5), "robe_ash")
R.box("hood", (-5, 60, -3), (5, 63, 7), "robe_ash")
R.box("hood", (-6, 45, -5.6), (6, 56, -5), "black")
for s, side in SIDES:
    side_box(R, "hood", s, 1.4, 4.4, 50.6, 52.6, -6.2, -5.6, "spirit")
R.box("hood", (-3, 46.4, -6.4), (3, 48.4, -5.6), "iron")
for x in (-2.2, -0.4, 1.4):
    R.box("hood", (x, 46.4, -6.8), (x + 0.8, 48.4, -6.4), "iron_dark")

# ---------------------------------------------------------------- arms held out over the censer
for s, side in SIDES:
    arm, fore = "arm_%s" % side, "fore_%s" % side
    R.bone(arm, (s * 11, 42, 0), "body")
    R.box(arm, (s * 11 - 3, 32, -3), (s * 11 + 3, 44, 3), "robe_ash")
    R.bone(fore, (s * 11, 33, 0), arm)
    R.box(fore, (s * 9 - 2.6, 30.6, -13), (s * 9 + 2.6, 36, 1), "robe_ash")
    R.box(fore, (s * 9 - 3.2, 30, -12), (s * 9 + 3.2, 36.6, -9), "iron_rivet")
    R.box(fore, (s * 6 - 2, 30.8, -17), (s * 6 + 2, 34.8, -13), "bone")

# ---------------------------------------------------------------- the chain and the censer
R.bone("swing", (0, 33, -16), "turn")
R.box("swing", (-6, 32, -17), (6, 34, -15), "iron_dark")
run(R, "swing", (0, 30, -16), "-y", 4, ("brass", "iron"), 6.4, 4.4, 1.5, step=4.4)
R.bone("censer", (0, 14, -16), "swing")
octa(R, "censer", (0, 8, -16), 8.4, 4, "brass")
octa(R, "censer", (0, 8, -16), 9.2, 1.2, "iron_dark")
octa(R, "censer", (0, 13.4, -16), 6, 1.8, "bronze")
octa(R, "censer", (0, 16.4, -16), 3.2, 1.4, "bronze_dark")
R.box("censer", (-1.2, 17, -17.2), (1.2, 20, -14.8), "gold")
octa(R, "censer", (0, 3.2, -16), 4.6, 1.2, "bronze_dark")
for k in range(8):
    a = math.radians(k * 45)
    R.cbox("censer", (math.sin(a) * 8.5, 8.4, -16 + math.cos(a) * 8.5), (2.2, 3.4, 2.2), "flame", rot=("y", 45))
    R.cbox("censer", (math.sin(a + 0.39) * 5.9, 13.6, -16 + math.cos(a + 0.39) * 5.9), (1.4, 1.6, 1.4), "ember",
           rot=("y", 45))

hitbox_and_shadow(R, 40, 62, 50, 56)


# ---------------------------------------------------------------- animations
def held(lean=0, turn_=0, up=0, nod=0, al=(0, 0, 0), ar=(0, 0, 0), fl=0, fr=0, sw=(0, 0, 0), sw_up=0,
         sw_fwd=0, sc=1.0, rags=0, sway=0):
    """sw swings the censer about the hands; sw_up and sw_fwd move the hands themselves."""
    p = {"body": (lean, turn_, sway), "body@p": (0, up, 0), "hood": (nod, -turn_ * 0.4, 0),
         "arm_l": al, "arm_r": ar, "fore_l": (fl, 0, 0), "fore_r": (fr, 0, 0),
         "swing": sw, "swing@p": (0, sw_up + up, -sw_fwd), "swing@s": sc}
    for i in range(5):
        p["rag%d" % i] = (rags * (1 if i < 3 else 0.7), 0, rags * 0.3 * (i - 2))
    return p


def both(x, z=0):
    return {"al": (-x, 0, z), "ar": (-x, 0, -z)}


idle = R.anim("idle", 3.0, loop="loop", override=False)
bob(idle, "body", 1.6)
bob(idle, "swing", 1.6)
wave(idle, "body", (0, 0, 3), rate=1)
wave(idle, "hood", (5, 12, 0), rate=1, phase=0.3)
wave(idle, "swing", (8, 0, 14), rate=1, phase=0.15)
wave(idle, "censer", (0, 40, 8), rate=1)
for i in range(5):
    wave(idle, "rag%d" % i, (10, 0, 8), rate=2, phase=i * 0.2)

walk = R.anim("walk", 1.2, loop="loop", override=False)
bob(walk, "body", 2.4)
wave(walk, "body", (0, 0, 5), rate=1, base=(12, 0, 0))
wave(walk, "swing", (30, 0, 10), rate=1)
for i in range(5):
    wave(walk, "rag%d" % i, (14, 0, 6), rate=2, phase=i * 0.2, base=(30, 0, 0))

spawn = R.anim("spawn", 2.4)
folded = held(lean=55, nod=40, up=40, sc=0.0, rags=-24, **both(-30))
seq(spawn, [(0.0, merge(folded, {"turn@s": 0.05})), (0.3, merge(folded, {"turn@s": 0.5, "turn": (0, 180, 0)})),
            (0.8, merge(folded, {"turn@s": 1.0, "turn": (0, 360, 0)})),
            (1.3, merge(held(lean=-14, nod=-22, up=12, rags=30, sc=1.0, **both(70, 34)), {"turn": (0, 360, 0)})),
            (1.55, merge(held(lean=20, up=-6, rags=-16, sw=(-40, 0, 0), **both(20)), {"turn": (0, 360, 0)})),
            (2.4, {"turn": (0, 360, 0)})])

# the censer flies out on its long chain; the arms follow it round (the script draws that chain)
swing = R.anim("swing", 3.4)
right_ = held(turn_=-62, sway=-10, sw=(0, 0, 80), al=(-40, 0, -20), ar=(-60, 0, -50))
left_ = held(turn_=62, sway=10, sw=(0, 0, -80), al=(-60, 0, 50), ar=(-40, 0, 20))


def gone(p):
    return merge(p, {"swing@s": 0.0})


high = held(turn_=62, sway=10, up=6, al=(-120, 0, 40), ar=(-110, 0, 10))
low = held(turn_=-62, sway=-10, up=6, al=(-110, 0, -10), ar=(-120, 0, -40))
seq(swing, [(0.0, {}), (0.8, right_), (1.15, merge(right_, {"body": (10, -72, -12)})), (1.2, gone(right_)),
            (1.6, gone(held(lean=16, up=-6, **both(50)))), (2.0, gone(left_)), (2.3, gone(high)),
            (2.65, gone(held(up=4, **both(110)))), (3.0, gone(low)), (3.1, low), (3.4, {})], interp="linear")

# whirled overhead till the yard is thick with it
smoke = R.anim("smoke", 3.6)
frames = [(0.0, {}), (0.7, held(up=6, nod=-24, sw_up=20, sw=(-90, 0, 0), **both(150, 16)))]
for k in range(21):
    t = 1.0 + 0.1 * k
    frames.append((t, held(up=8, nod=-26, sw_up=24, sw=(0, 90 * k, 118), sway=6 * math.sin(k), rags=16,
                           **both(160, 14))))
frames += [(3.2, held(sw_up=8, sw=(0, 1800, 40), **both(70))), (3.6, {"swing": (0, 1800, 0)})]
seq(smoke, frames, interp="linear")

toll = R.anim("toll", 3.2)
raised = held(lean=-16, up=10, nod=-18, sw_up=22, sw_fwd=-4, sw=(120, 0, 0), rags=18, **both(150, 12))
struck_ = held(lean=30, up=-8, nod=8, sw_up=-8, sw_fwd=14, sw=(-64, 0, 0), rags=-14, **both(48))
seq(toll, [(0.0, {}), (0.8, raised), (1.1, merge(raised, {"swing": (140, 0, 0)})), (1.2, struck_), (1.45, struck_),
           (1.95, raised), (2.1, merge(raised, {"swing": (140, 0, 0)})), (2.2, struck_), (2.6, struck_), (3.2, {})])

channel = R.anim("channel", 1.6, loop="loop")
frames = []
for k in range(17):
    a = math.tau * k / 16
    frames.append((0.1 * k, held(lean=-10, nod=-26, up=4 + 3 * math.sin(a), rags=14 * math.cos(a),
                                 sw=(40 * math.sin(a * 2), 0, 40 * math.cos(a * 2)), **both(40, 74))))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [(0.0, held(**both(40))), (0.7, held(lean=34, nod=30, up=-10, sc=0.8, rags=-20, **both(90, -30))),
            (1.0, held(lean=-24, nod=-36, up=16, sc=1.7, sw_up=10, rags=40, **both(20, 110))), (1.5, {})])

stunned = R.anim("stunned", 1.6, loop="loop")
frames = []
for k in range(9):
    a = math.tau * k / 8
    frames.append((0.2 * k, merge(held(lean=34 + 6 * math.sin(a), nod=30 + 14 * math.cos(a), up=-11, sway=10 * math.cos(a),
                                       rags=-34, fl=30, fr=30, **both(14, 20)),
                                  {"swing": (-86, 20 * math.sin(a), 0), "swing@p": (0, -24, -6)})))
seq(stunned, frames)

death = R.anim("death", 2.2, loop="hold")
down = held(lean=80, nod=40, up=-18, rags=-70, fl=40, fr=40, **both(40, 60))
seq(death, [
    (0.0, {}),
    (0.5, held(lean=-28, nod=-44, up=14, rags=34, sw=(60, 0, 40), **both(130, 60))),
    (1.1, merge(held(lean=30, nod=20, up=-6, rags=-30, **both(30, 40)), {"swing": (-60, 0, 30), "swing@p": (8, -20, -4)})),
    (1.6, merge(down, {"swing": (-90, 40, 0), "swing@p": (14, -26, -12), "censer": (0, 200, 60)})),
    (2.2, merge(down, {"body@s": (1.2, 0.5, 1.1), "swing": (-90, 56, 0), "swing@p": (20, -26, -18),
                       "censer": (0, 320, 80)})),
])

SHOTS = {"spawn": [0, 0.3, 1.3, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.3, 0.6], "swing": [0.8, 1.6, 2.3],
         "smoke": [0.7, 1.5, 2.0], "toll": [0.8, 1.2, 2.2], "channel": [0, 0.4], "blast": [0.7, 1.0],
         "stunned": [0, 0.4, 0.8], "death": [0.5, 1.6, 2.2]}
KEYS = [("swing", 0.8), ("swing", 1.6), ("smoke", 1.4), ("toll", 0.8), ("toll", 1.2), ("walk", 0.3),
        ("channel", 0.2), ("blast", 1.0), ("stunned", 0.0), ("spawn", 1.3), ("death", 1.1), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (5, 5, 2), SHOTS, KEYS, (0, 32, -6), 52)
