#!/usr/bin/env python3
"""The Gallows Strider: the gaol's gallows got up and walking, two long stilt legs under its crossbeam, a
hooded head hung from the middle and iron weights swinging from nooses of chain (cc_gallows_strider). Front
is -Z. About 6 blocks tall. Times match GallowsStrider.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig, octa,  # noqa: E402
                                 seq, side_box, wave, SIDES)

R = new_rig("cc_gallows_strider")

# ---------------------------------------------------------------- hips and the upright post
R.bone("hips", (0, 52, 0), "turn")
R.box("hips", (-17, 49, -5), (17, 57, 5), "wood_dark")
R.box("hips", (-18, 51, -5.8), (18, 54, 5.8), "iron_band")
R.box("hips", (-6, 44, -6), (6, 50, 6), "rag")
R.box("hips", (-4, 36, -5.6), (4, 45, -4.6), "rag_red")                      # a tattered sash
R.bone("torso", (0, 56, 0), "hips")
R.box("torso", (-5, 55, -5), (5, 84, 5), "wood")
for y in (60, 70, 79):
    R.box("torso", (-6, y, -6), (6, y + 2.6, 6), "iron_band")
for s, side in SIDES:
    R.box("torso", (min(s * 3, s * 14), 66, -2.4), (max(s * 3, s * 14), 70, 2.4), "wood_dark", rot=("z", 45 * s),
          origin=(s * 4, 66, 0))                                            # braces under the beam
    link(R, "torso", (9 * s, 63, -4), "y", "z", "rust", 10, 6, 1.8)
    link(R, "torso", (9 * s, 57, -4), "y", "x", "iron", 10, 6, 1.8)

# the crossbeam
R.bone("beam", (0, 84, 0), "torso")
R.box("beam", (-34, 82, -5), (34, 90, 5), "wood")
R.box("beam", (-8, 90, -5.6), (8, 94, 5.6), "wood_dark")
for x in (-34, -22, 22, 34):
    R.box("beam", (x - 2, 81, -6), (x + 2, 91, 6), "iron_band")
for s, side in SIDES:
    side_box(R, "beam", s, 34, 39, 84, 88, -2, 2, "iron_dark")               # hooked ends
    side_box(R, "beam", s, 37, 39, 78, 84, -1.4, 1.4, "iron_dark")
    side_box(R, "beam", s, 26, 29, 94, 97.6, -1.6, 1.6, "iron")              # ravens' perches
    side_box(R, "beam", s, 25, 30, 90, 94, -2, 2, "black")

# the hooded head, hung low off the front of the beam
R.bone("head", (0, 80, -6), "beam")
link(R, "head", (0, 77, -8), "y", "x", "iron", 9, 5, 1.6)
R.box("head", (-9, 57, -16), (9, 73, -2), "robe_black")
R.box("head", (-10, 70, -17), (10, 75, -3), "robe_black")
R.box("head", (-6, 75, -13), (6, 79, -5), "robe_black")
R.box("head", (-7.2, 59, -16.4), (7.2, 70, -16), "black")
for s, side in SIDES:
    side_box(R, "head", s, 2, 5.6, 65, 67.8, -17.2, -16.4, "spirit")
    side_box(R, "head", s, 9, 10.6, 54, 70, -12, -6, "robe_ash")
R.box("head", (-6, 49, -14), (6, 57, -8), "robe_ash")
R.box("head", (-7.4, 55.6, -15), (7.4, 58, -7), "rope")

# ---------------------------------------------------------------- arms: a noose of chain and weight from each end
for s, side in SIDES:
    arm = "rope_" + side
    R.bone(arm, (30 * s, 82, 0), "beam")
    for k in range(5):
        link(R, arm, (30 * s, 79 - k * 6.4, 0), "y", "x" if k % 2 else "z", "iron" if k % 2 else "iron_dark", 9, 6, 1.8)
    weight = "weight_" + side
    R.bone(weight, (30 * s, 48, 0), arm)
    octa(R, weight, (30 * s, 39, 0), 8.4, 7, "iron_dark")
    octa(R, weight, (30 * s, 39, 0), 6, 9.4, "iron")
    R.cbox(weight, (30 * s, 49, 0), (5, 3, 5), "rust")
    for dx, dz in ((9.4, 0), (-9.4, 0), (0, 9.4), (0, -9.4)):
        R.cbox(weight, (30 * s + dx, 39, dz), (3, 3, 3), "tooth")

# ---------------------------------------------------------------- the two stilt legs
for s, side in SIDES:
    leg, shin, foot = "leg_" + side, "shin_" + side, "foot_" + side
    R.bone(leg, (13 * s, 52, 0), "hips")
    side_box(R, leg, s, 10, 16.5, 26, 53, -3.2, 3.2, "wood_dark")
    side_box(R, leg, s, 9, 17.5, 44, 47, -4.2, 4.2, "iron_band")
    R.bone(shin, (13.2 * s, 27, 0), leg)
    side_box(R, shin, s, 9, 17.4, 24, 31, -4.6, 4.6, "iron_dark")            # knee
    side_box(R, shin, s, 10.4, 16, 25.6, 29.4, -5.6, -4.6, "lamp")            # the lashing that can be cut
    side_box(R, shin, s, 8.6, 17.8, 29, 30.6, -5.2, 5.2, "rope")
    side_box(R, shin, s, 8.6, 17.8, 24.4, 26, -5.2, 5.2, "rope")
    side_box(R, shin, s, 10.8, 15.6, 3, 25, -2.6, 2.6, "wood")
    side_box(R, shin, s, 9.8, 16.6, 10, 12.4, -3.6, 3.6, "iron_band")
    R.bone(foot, (13.2 * s, 4, 0), shin)
    side_box(R, foot, s, 7, 19.4, 0, 4.4, -9, 6, "iron_dark")
    side_box(R, foot, s, 9, 11.4, 0, 2.6, -13, -9, "iron")
    side_box(R, foot, s, 15, 17.4, 0, 2.6, -13, -9, "iron")

hitbox_and_shadow(R, 34, 84, 66, 52)


# ---------------------------------------------------------------- animations
def ropes(x=0, z=0, rx=None, rz=None, lx=None, lz=None):
    """x swings a weight forward (negative) or back; z lifts it out from the middle."""
    rx = x if rx is None else rx
    rz = z if rz is None else rz
    lx = x if lx is None else lx
    lz = z if lz is None else lz
    return {"rope_r": (rx, 0, rz), "rope_l": (lx, 0, -lz)}


def stance(thigh_r=0, knee_r=0, thigh_l=None, knee_l=None, drop=0):
    thigh_l = thigh_r if thigh_l is None else thigh_l
    knee_l = knee_r if knee_l is None else knee_l
    return {"leg_r": (thigh_r, 0, 0), "shin_r": (knee_r, 0, 0), "foot_r": (-thigh_r - knee_r, 0, 0),
            "leg_l": (thigh_l, 0, 0), "shin_l": (knee_l, 0, 0), "foot_l": (-thigh_l - knee_l, 0, 0),
            "hips@p": (0, -drop, 0)}


def splay(z, drop):
    return {"leg_r": (0, 0, z), "leg_l": (0, 0, -z), "foot_r": (0, 0, -z), "foot_l": (0, 0, z), "hips@p": (0, -drop, 0)}


idle = R.anim("idle", 3.0, loop="loop", override=False)
wave(idle, "torso", (2.4, 0, 2.4), rate=1)
wave(idle, "beam", (0, 4, 2), rate=1, phase=0.3)
wave(idle, "head", (6, 8, 0), rate=1, phase=0.6)
wave(idle, "rope_r", (10, 0, 4), rate=1, phase=0.1, base=(0, 0, 6))
wave(idle, "rope_l", (10, 0, 4), rate=1, phase=0.55, base=(0, 0, -6))
wave(idle, "weight_r", (8, 0, 0), rate=2)
wave(idle, "weight_l", (8, 0, 0), rate=2, phase=0.4)

walk = R.anim("walk", 1.2, loop="loop", override=False)
for s, side, phase in ((1, "r", 0.0), (-1, "l", 0.5)):
    wave(walk, "leg_" + side, (26, 0, 0), rate=1, phase=phase)
    wave(walk, "shin_" + side, (18, 0, 0), rate=1, phase=phase + 0.28, base=(12, 0, 0))
    wave(walk, "foot_" + side, (16, 0, 0), rate=1, phase=phase + 0.6, base=(-10, 0, 0))
bob(walk, "hips", 3, rate=2)
wave(walk, "torso", (3, 6, 3), rate=1)
wave(walk, "rope_r", (26, 0, 0), rate=1, phase=0.4, base=(0, 0, 6))
wave(walk, "rope_l", (26, 0, 0), rate=1, phase=0.9, base=(0, 0, -6))
wave(walk, "head", (8, 0, 0), rate=2)

spawn = R.anim("spawn", 2.4)
folded = merge(stance(-74, 144, drop=34), {"torso": (44, 0, 0), "head": (30, 0, 0)}, ropes(z=10))
seq(spawn, [
    (0.0, folded),
    (0.5, merge(folded, ropes(x=18, z=16))),
    (1.2, merge(stance(-34, 66, drop=10), {"torso": (20, 0, 0), "head": (20, 0, 0)}, ropes(x=-20, z=20))),
    (1.7, merge(stance(0, 0, drop=-4), {"torso": (-10, 0, 0), "head": (-26, 0, 0)}, ropes(x=30, z=62))),
    (2.0, merge({"torso": (4, 0, 0)}, ropes(x=-22, z=30))),
    (2.4, ropes(z=6)),
])

stride = R.anim("stride", 3.2)
high_r = merge(stance(-62, 84, 6, 8), {"torso": (-6, 0, -5)}, ropes(x=26, z=16))
down_r = merge(stance(-22, 12, 20, 24, drop=8), {"torso": (14, 0, 3), "head": (12, 0, 0)}, ropes(x=-34, z=12))
high_l = merge(stance(6, 8, -62, 84), {"torso": (-6, 0, 5)}, ropes(x=26, z=16))
down_l = merge(stance(20, 24, -22, 12, drop=8), {"torso": (14, 0, -3), "head": (12, 0, 0)}, ropes(x=-34, z=12))
seq(stride, [(0.0, ropes(z=6)), (0.8, high_r), (1.05, merge(high_r, stance(-70, 92, 8, 10))), (1.2, down_r),
             (1.6, high_l), (1.8, down_l), (2.2, high_r), (2.4, down_r), (2.75, stance(drop=4)), (3.2, ropes(z=6))])

sway = R.anim("sway", 3.7)
out = ropes(z=96)
low_ = ropes(z=62)
wind = merge(out, {"torso": (-4, 84, 0), "beam": (0, 18, 0)}, stance(-8, 16, drop=4))
through = merge(out, {"torso": (0, -90, 0), "beam": (0, -18, 0)}, stance(-8, 16, drop=4))
bent = merge(low_, stance(-40, 78, drop=17), {"torso": (22, -90, 0), "beam": (0, -18, 0)})
back = merge(low_, stance(-40, 78, drop=17), {"torso": (22, 90, 0), "beam": (0, 18, 0)})
seq(sway, [(0.0, ropes(z=6)), (0.8, wind), (1.2, merge(wind, {"torso": (-4, 100, 0)})), (1.3, merge(wind, {"torso": (-4, 96, 0)})),
           (1.6, merge(out, {"torso": (0, 0, 0)}, stance(-8, 16, drop=4))), (1.9, through), (2.2, bent),
           (2.7, merge(low_, stance(-40, 78, drop=17), {"torso": (22, 0, 0)})), (3.2, back), (3.7, ropes(z=6))])

drop = R.anim("drop", 3.0)
hoist = merge(ropes(x=-150, z=14), stance(drop=-3), {"torso": (-20, 0, 0), "head": (-30, 0, 0)})
slam = merge(ropes(x=-62, z=8), stance(-30, 54, drop=12), {"torso": (40, 0, 0), "head": (20, 0, 0)})
seq(drop, [(0.0, ropes(z=6)), (0.9, hoist), (1.2, merge(hoist, ropes(x=-164, z=18))), (1.4, slam), (2.0, slam),
           (2.5, merge(ropes(x=-20, z=12), stance(-10, 20, drop=3))), (3.0, ropes(z=6))])

straddle = R.anim("straddle", 2.8)
coiled = merge(splay(16, 9), ropes(z=16), {"torso": (0, 60, 0), "head": (20, 0, 0)})
spun = merge(splay(24, 12), ropes(z=104), {"head": (-10, 0, 0)})
seq(straddle, [(0.0, ropes(z=6)), (0.7, coiled), (1.1, merge(coiled, {"torso": (0, 80, 0)})),
               (1.3, merge(spun, {"torso": (0, -20, 0)})), (1.5, merge(spun, {"torso": (0, -200, 0)})),
               (1.9, merge(spun, {"torso": (0, -330, 0)})), (2.3, merge(splay(10, 5), ropes(z=30), {"torso": (0, -360, 0)})),
               (2.8, merge(ropes(z=6), {"torso": (0, -360, 0)}))])

channel = R.anim("channel", 1.2, loop="loop")
frames = []
for k in range(13):
    j = [0, 1, 1.7, 2, 1.7, 1, 0, -1, -1.7, -2, -1.7, -1, 0][k] / 2.0
    frames.append((k * 0.1, merge(stance(-14, 28, drop=5), ropes(rz=70 + 30 * j, lz=70 - 30 * j, x=-20),
                                  {"torso": (-8, 24 * j, 0), "beam": (0, 16 * j, 8 * j), "head": (-20, -14 * j, 0)})))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [(0.0, merge(ropes(z=70), {"torso": (-8, 0, 0)})), (0.7, merge(stance(-48, 92, drop=24), ropes(x=20, z=20),
                                                                          {"torso": (40, 0, 0), "head": (30, 0, 0)})),
            (1.0, merge(stance(0, 0, drop=-9), ropes(x=-20, z=130), {"torso": (-22, 0, 0), "head": (-40, 0, 0)})),
            (1.5, ropes(z=6))])

stunned = R.anim("stunned", 2.0, loop="loop")
felled = merge(stance(-86, 92, -30, 110, drop=27), {"torso": (40, 0, 12), "beam": (0, 0, 12), "head": (26, 0, 22)},
               ropes(rx=-70, rz=20, lx=-20, lz=30))
seq(stunned, [(0.0, felled), (0.5, merge(felled, {"head": (30, 18, 10), "torso": (44, 0, 9)})),
              (1.0, merge(felled, {"head": (26, 0, -18)})), (1.5, merge(felled, {"head": (30, -18, 10), "torso": (38, 0, 14)})),
              (2.0, felled)])

death = R.anim("death", 2.2, loop="hold")
seq(death, [
    (0.0, ropes(z=6)),
    (0.4, merge(stance(0, 0, drop=-6), ropes(x=-40, z=110), {"torso": (-26, 0, 0), "head": (-44, 0, 0)})),
    (0.9, merge(stance(-70, 136, drop=30), ropes(x=20, z=40), {"torso": (20, 0, 8), "head": (30, 0, 0)})),
    (1.4, merge(stance(-84, 150, drop=38), ropes(x=-60, z=60), {"torso": (70, 0, 14), "head": (20, 0, 20)})),
    (1.7, merge(stance(-86, 160, drop=42), ropes(x=-90, z=64), {"torso": (84, 0, 16), "beam": (0, 0, 16),
                                                                "head": (4, 0, 34)})),
    (2.2, merge(stance(-86, 160, drop=42), ropes(x=-92, z=66), {"torso": (86, 0, 17), "beam": (0, 0, 18),
                                                                "head": (0, 0, 38)})),
])

SHOTS = {"spawn": [0, 0.5, 1.2, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.3, 0.6], "stride": [0.8, 1.2, 1.6, 1.8],
         "sway": [0.8, 1.6, 2.7, 3.2], "drop": [0.9, 1.4, 2.5], "straddle": [0.7, 1.3, 1.9], "channel": [0, 0.3, 0.9],
         "blast": [0.7, 1.0], "stunned": [0, 0.5, 1.0], "death": [0.4, 1.4, 2.2]}
KEYS = [("stride", 1.05), ("stride", 1.2), ("sway", 1.6), ("sway", 2.7), ("drop", 0.9), ("drop", 1.4),
        ("straddle", 1.3), ("channel", 0.3), ("blast", 1.0), ("stunned", 0.0), ("spawn", 0.5), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (7, 7, 1.5), SHOTS, KEYS, (0, 48, -4), 66)
