#!/usr/bin/env python3
"""The Decontaminator: a hazmat giant that the growth it was spraying has taken over (cc_co_decontaminator).

Front is -Z, the model's right (+X) holds the spray lance. About 4.6 blocks tall. Times match Decontaminator.java.
"""

import os
import sys

os.environ["ME_OUT"] = "corruption"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_paint  # noqa: E402
from gen_cc_co_kit import (SIDES, finish, hitbox_and_shadow, new_rig, seq, side_box, wave, bob)  # noqa: E402

me_paint.MATERIALS.update({
    "rubber": ((44, 46, 52), "slimy", False),
    "tank": ((118, 128, 136), "plastic", False),
    "tank_red": ((168, 62, 54), "plastic", False),
    "foam": ((226, 240, 232), "fungus", False),
    "eyeglow": ((255, 84, 220), "glow", True),
})

R = new_rig("cc_co_decontaminator")

# ---------------------------------------------------------------- legs and hips
R.bone("hips", (0, 28, 0), "turn")
R.box("hips", (-11, 23, -8), (11, 32, 8), "suit_dark")
for s, side in SIDES:
    leg, shin = "leg_" + side, "shin_" + side
    R.bone(leg, (6.5 * s, 27, 0), "turn")
    side_box(R, leg, s, 1.5, 12, 14, 28, -6, 6, "suit")
    R.bone(shin, (6.8 * s, 15, 0), leg)
    side_box(R, shin, s, 2, 11.5, 5, 16, -5.4, 5.4, "suit")
    side_box(R, shin, s, 1.4, 12.2, 10, 13, -6.2, 6.2, "suit_dark")
    side_box(R, shin, s, 1.2, 12.6, 0, 8, -7, 6.4, "rubber")
    side_box(R, shin, s, 2.2, 11.6, 0, 4.4, -11, -7, "rubber")

# ---------------------------------------------------------------- the trunk
R.bone("torso", (0, 30, 0), "hips")
R.box("torso", (-13, 31, -9), (13, 42, 9), "suit")
R.box("torso", (-15.5, 40, -10), (15.5, 54, 10), "suit")
R.box("torso", (-12.5, 29, -9.8), (12.5, 33, 9.8), "casing")
R.box("torso", (-3, 29.6, -10.6), (3, 32.4, -9.8), "cord_copper")
R.box("torso", (-0.8, 33, -10.4), (0.8, 52, -9.9), "casing_dark")
# a warning plate with a spore on it, and the harness straps
R.box("torso", (-12, 42, -11), (-3, 51, -10), "casing_dark")
R.box("torso", (-10, 44, -11.6), (-5, 49, -11), "eyeglow", rot=("z", 45))
for s in (-1, 1):
    R.box("torso", (7 * s - 1.4, 32, -10.8), (7 * s + 1.4, 54.4, -9.8), "rubber")
# two tanks on its back
for s, mat in ((-1, "tank"), (1, "tank_red")):
    x = 6.5 * s
    R.box("torso", (x - 5, 30, 10), (x + 5, 52, 20), mat)
    R.box("torso", (x - 3.6, 52, 11.4), (x + 3.6, 55, 18.6), mat)
    R.box("torso", (x - 1.6, 55, 13.4), (x + 1.6, 58.6, 16.6), "cord_copper")
    for y in (33, 47):
        R.box("torso", (x - 5.6, y, 9.6), (x + 5.6, y + 2.2, 20.6), "casing_dark")
R.box("torso", (-3, 57, 14), (3, 58.4, 15.6), "casing")
R.box("torso", (-2.4, 39, 19.6), (2.4, 45, 21), "limeglow")

# the growth it was meant to kill, out through the left shoulder
R.bone("growth", (-13, 52, 2), "torso")
R.box("growth", (-20, 48, -6), (-9, 58, 8), "fungus")
R.box("growth", (-23, 44, -2), (-17, 54, 6), "rot")
R.box("growth", (-17, 56, -3), (-11, 63, 4), "fungus_pale")
for x, y, z, w, h in ((-23, 59, -2, 3.6, 10), (-15, 62, 4, 3, 12), (-24, 52, 6, 2.6, 8)):
    R.box("growth", (x, y - 2, z), (x + w * 0.6, y + h * 0.6, z + w * 0.6), "fungus_pale")
    R.box("growth", (x - w * 0.7, y + h * 0.6, z - w * 0.7), (x + w * 1.3, y + h * 0.6 + 3, z + w * 1.3), "fungus")
    R.box("growth", (x - w * 0.3, y + h * 0.6 + 3, z - w * 0.3), (x + w * 0.9, y + h * 0.6 + 4, z + w * 0.9),
          "magglow")
for x, y, z in ((-20.6, 50, -7), (-12, 55, -7), (-23.8, 47, 1), (-9, 50, 9)):
    R.box("growth", (x, y, z), (x + 2.2, y + 2.2, z + 1.2), "magglow")

# ---------------------------------------------------------------- the hood and mask
R.bone("head", (0, 54, -1), "torso")
R.box("head", (-10.5, 53, -10), (10.5, 68, 9), "suit")
R.box("head", (-8.5, 68, -8), (8.5, 72, 7), "suit")
R.box("head", (-9, 58, -11), (9, 68, -10), "casing")
R.box("head", (-7.5, 59, -11.6), (7.5, 67, -11), "visor")
for s in (-1, 1):
    R.box("head", (4 * s - 2, 61.5, -12.2), (4 * s + 2, 64.5, -11.6), "eyeglow")
for x, y, n, turn in ((-6, 65, 6, -45), (-2, 62.5, 4, 22.5), (3, 60, 4.6, 45)):
    R.box("head", (x, y, -12.3), (x + n, y + 0.5, -12), "white", rot=("z", turn))
R.box("head", (-5, 52, -15), (5, 59, -10), "rubber")
R.box("head", (-3, 53, -16.4), (3, 57, -15), "casing")
for s in (-1, 1):
    R.box("head", (7.6 * s - 3, 51, -15), (7.6 * s + 3, 57.6, -10), "tank")
    R.box("head", (7.6 * s - 2, 52.2, -15.8), (7.6 * s + 2, 56.4, -15), "casing_dark")
R.box("head", (8, 66, -6), (11.5, 70, 0), "fungus")

# ---------------------------------------------------------------- arms
for s, side in SIDES:
    arm, fore, hand = "arm_" + side, "fore_" + side, "hand_" + side
    R.bone(arm, (17 * s, 50, 0), "torso", rotation=(0, 0, 6 * s))
    side_box(R, arm, s, 14, 23, 36, 54, -5.5, 5.5, "suit")
    side_box(R, arm, s, 13.6, 23.6, 49, 53, -6, 6, "suit_dark")
    R.bone(fore, (18.5 * s, 37, 0), arm)
    side_box(R, fore, s, 14.5, 22.5, 24, 38, -5, 5, "suit")
    side_box(R, fore, s, 13.8, 23.2, 22, 26, -5.8, 5.8, "casing")
    R.bone(hand, (18.5 * s, 22, 0), fore)
    side_box(R, hand, s, 13.6, 23.6, 13, 23, -6, 6, "rubber")
    side_box(R, hand, s, 14.6, 22.6, 11, 15, -8, -3, "rubber")

# the spray lance in its right hand, and the hose back to the tank
R.bone("lance", (18.5, 17, -2), "hand_r")
R.box("lance", (16, 14.5, -26), (21, 19.5, 6), "tank")
R.box("lance", (15, 13.5, -10), (22, 20.5, -6), "casing")
R.box("lance", (17, 9, -4), (20, 15, 0), "casing_dark")
R.box("lance", (14.6, 13, -31), (22.4, 21, -26), "cord_copper")
R.box("lance", (16.4, 15, -31.6), (20.6, 19, -31), "limeglow")
R.box("lance", (17, 15.5, 5), (20, 18.5, 11), "cord_green")
# the hose coming off the tanks to its belt
R.box("torso", (10, 32, 13), (13, 36, 16), "cord_green")
R.box("torso", (12, 29, 2), (15, 33, 16), "cord_green")

# the foam it throws, hidden until it sprays
R.bone("jet", (18.5, 17, -31), "lance")
for i, (z, half) in enumerate(((0, 3), (-8, 4.6), (-17, 6), (-27, 7.4), (-38, 8.6))):
    R.box("jet", (18.5 - half, 17 - half * 0.7, z - 10 - 31), (18.5 + half, 17 + half * 0.7, z - 31), "foam")
    R.box("jet", (18.5 - half * 0.4, 17 + half * 0.5, z - 8 - 31), (18.5 + half * 0.4, 17 + half * 1.1, z - 3 - 31),
          "limeglow")

hitbox_and_shadow(R, 40, 70, 58, 56)

# ---------------------------------------------------------------- animations


def pose(*parts, **more):
    """Merges pose dicts; a name ending _p moves that bone and one ending _s sizes it."""
    merged = {}
    for part in parts:
        merged.update(part)
    merged.update(more)
    out = {}
    for key, value in merged.items():
        if key.endswith("_p"):
            key = key[:-2] + "@p"
        elif key.endswith("_s"):
            key = key[:-2] + "@s"
        out[key] = value
    return out


def stand(*parts, **more):
    base = {"arm_r": (-22, 0, 4), "fore_r": (-34, 0, 0), "hand_r": (0, 0, 0), "lance": (50, 0, 0),
            "arm_l": (0, 0, -6), "fore_l": (-10, 0, 0), "torso": (6, 0, 0), "head": (0, 0, 0),
            "jet@s": 0.0}
    return pose(base, *parts, **more)


def aim(pitch=0.0, **more):
    """The lance held out level in front, then tipped down by pitch."""
    base = stand(arm_r=(-52, 0, -8), fore_r=(-34, 0, 0), lance=(86 + pitch, 0, 0), arm_l=(-58, 26, 16),
                 fore_l=(-50, 0, 0))
    return pose(base, **more)


idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "torso", 0.9, rate=1)
wave(idle, "torso", (2, 0, 1.6), rate=1, phase=0.1)
wave(idle, "head", (3, 7, 0), rate=1, phase=0.3)
wave(idle, "growth", (0, 0, 4), rate=2)
wave(idle, "growth", (0.06, 0.06, 0.06), rate=2, base=(1, 1, 1), channel="scale")
for name, value in stand().items():
    if "@" not in name and name not in ("torso", "head"):
        wave(idle, name, (2, 0, 0), rate=1, phase=0.2, base=value)
idle.key("jet", "scale", 0, (0, 0, 0), "step")

walk = R.anim("walk", 1.4, loop="loop", override=False)
for s, side in SIDES:
    phase = 0.0 if s > 0 else 0.5
    wave(walk, "leg_" + side, (30, 0, 0), rate=1, phase=phase, dt=0.05)
    walk.bake("shin_" + side, "rotation",
              lambda t, p=phase: (-36 * max(0.0, __import__("math").cos(6.283185 * (t / 1.4 + p))), 0, 0), dt=0.05)
bob(walk, "hips", 2.2, rate=2)
wave(walk, "hips", (0, 7, 3), rate=1)
wave(walk, "torso", (4, 0, 3), rate=2, base=(8, 0, 0))
wave(walk, "arm_l", (24, 0, 0), rate=1, phase=0.0, base=(0, 0, -8))
wave(walk, "arm_r", (8, 0, 0), rate=1, phase=0.5, base=(-24, 0, 4))
for name, value in (("fore_r", (-34, 0, 0)), ("lance", (50, 0, 0)), ("fore_l", (-20, 0, 0))):
    walk.key(name, "rotation", 0, value, "linear")
walk.key("jet", "scale", 0, (0, 0, 0), "step")

spawn = R.anim("spawn", 2.4)
down = stand(hips_p=(0, -16, 0), leg_r=(-74, 0, 8), shin_r=(110, 0, 0), leg_l=(-74, 0, -8), shin_l=(110, 0, 0),
             torso=(46, 0, 0), head=(26, 0, 0), arm_r=(-30, 0, 20), arm_l=(-30, 0, -20))
seq(spawn, [
    (0.0, pose(down, growth_s=0.3)),
    (0.6, pose(down, growth_s=1.35, torso=(52, 0, 6))),
    (1.3, stand(torso=(-14, 0, 0), head=(-18, 0, 0), arm_r=(-10, 0, 40), arm_l=(-10, 0, -40), growth_s=1.2)),
    (1.7, stand(torso=(14, 0, 0), head=(8, 16, 0), growth_s=1.0)),
    (2.0, stand(head=(0, -14, 0), growth_s=1.0)),
    (2.4, stand(growth_s=1.0)),
])

# sweeps the lance low across its whole front, right to left
spray = R.anim("spray", 3.0)
seq(spray, [
    (0.0, stand()),
    (0.6, aim(-4, torso=(8, 40, 0), head=(0, -16, 0))),
    (1.05, aim(4, torso=(18, 66, 0), head=(4, -24, 0), hips_p=(0, -4, 0), leg_r=(-22, 0, 10), shin_r=(30, 0, 0),
              leg_l=(-22, 0, -10), shin_l=(30, 0, 0))),
    (1.2, aim(6, torso=(22, 69, 0), head=(6, -20, 0), jet_s=1.4, hips_p=(0, -5, 0), leg_r=(-26, 0, 10),
              shin_r=(36, 0, 0), leg_l=(-26, 0, -10), shin_l=(36, 0, 0))),
    (1.8, aim(6, torso=(22, 0, 0), head=(6, 0, 0), jet_s=1.4, hips_p=(0, -5, 0), leg_r=(-26, 0, 10),
              shin_r=(36, 0, 0), leg_l=(-26, 0, -10), shin_l=(36, 0, 0))),
    (2.4, aim(6, torso=(22, -69, 0), head=(6, 20, 0), jet_s=1.4, hips_p=(0, -5, 0), leg_r=(-26, 0, 10),
              shin_r=(36, 0, 0), leg_l=(-26, 0, -10), shin_l=(36, 0, 0))),
    (2.55, aim(0, torso=(10, -60, 0), jet_s=0.0)),
    (3.0, stand()),
], interp="linear")
spray.cues.append({"at": 1.2, "name": "spray", "x": 0, "y": 1.0, "z": 2.4})

# raises the lance high and rams it at the floor: the foam comes up as a wall
flush = R.anim("flush", 3.4)
brace = {"hips_p": (0, -6, 0), "leg_r": (-30, 0, 14), "shin_r": (42, 0, 0), "leg_l": (-30, 0, -14),
         "shin_l": (42, 0, 0)}
up = stand(arm_r=(-168, 0, -16), fore_r=(-16, 0, 0), lance=(140, 0, 0), arm_l=(-160, 0, 22), fore_l=(-30, 0, 0),
           torso=(-18, 0, 0), head=(-10, 0, 0))
rammed = stand(brace, arm_r=(-34, 0, -20), fore_r=(-30, 0, 0), lance=(100, 0, 0), arm_l=(-48, 0, 30),
               fore_l=(-40, 0, 0), torso=(32, 0, 0), head=(-20, 0, 0))
seq(flush, [
    (0.0, stand()),
    (0.7, up),
    (1.15, pose(up, torso=(-24, 0, 0), arm_r=(-176, 0, -16))),
    (1.4, pose(rammed, jet_s=0.6)),
    (1.9, pose(rammed, jet_s=1.0, torso=(28, 6, 0))),
    (2.4, pose(rammed, jet_s=1.0, torso=(30, -6, 0))),
    (2.8, pose(rammed, jet_s=0.0)),
    (3.4, stand()),
])
flush.cues.append({"at": 1.4, "name": "flush", "x": 0, "y": 0.2, "z": 2.0})

# hauls its free fist and the lance up and brings both down, then vents its tanks
slam = R.anim("slam", 3.0)
high = stand(arm_r=(-160, 0, -12), fore_r=(-40, 0, 0), arm_l=(-160, 0, 12), fore_l=(-40, 0, 0),
             torso=(-22, 0, 0), head=(-12, 0, 0), lance=(70, 0, 0))
low = stand(brace, arm_r=(-52, 0, -22), fore_r=(-10, 0, 0), arm_l=(-52, 0, 22), fore_l=(-10, 0, 0),
            torso=(46, 0, 0), head=(-26, 0, 0), lance=(70, 0, 0), hips_p=(0, -9, -3))
seq(slam, [
    (0.0, stand()),
    (0.6, high),
    (1.05, pose(high, torso=(-28, 0, 0), hips_p=(0, 3, 0))),
    (1.3, low),
    (1.7, pose(low, torso=(42, 0, 0))),
    (2.1, stand(torso=(-20, 0, 0), head=(-16, 0, 0), arm_r=(-14, 0, 50), arm_l=(-14, 0, -50), growth_s=1.4)),
    (2.5, stand(torso=(-10, 0, 0), arm_r=(-14, 0, 34), arm_l=(-14, 0, -34), growth_s=1.15)),
    (3.0, stand(growth_s=1.0)),
])
slam.cues.append({"at": 1.3, "name": "slam", "x": 0, "y": 0, "z": 2.8})

# pumps its tanks with its free hand while the lance pours gas into the air
channel = R.anim("channel", 1.2, loop="loop")
pumping = stand(arm_r=(-148, 0, 6), fore_r=(-10, 0, 0), lance=(118, 0, 0), jet_s=0.75, torso=(-4, 0, 0),
                head=(-8, 0, 0))
seq(channel, [
    (0.0, pose(pumping, arm_l=(20, 0, -50), fore_l=(-90, 0, 0), growth_s=1.0)),
    (0.3, pose(pumping, arm_l=(46, 0, -30), fore_l=(-110, 0, 0), growth_s=1.25, torso=(2, 6, 0), jet_s=1.0)),
    (0.6, pose(pumping, arm_l=(20, 0, -50), fore_l=(-90, 0, 0), growth_s=1.0)),
    (0.9, pose(pumping, arm_l=(46, 0, -30), fore_l=(-110, 0, 0), growth_s=1.25, torso=(2, -6, 0), jet_s=1.0)),
    (1.2, pose(pumping, arm_l=(20, 0, -50), fore_l=(-90, 0, 0), growth_s=1.0)),
])

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, pose(pumping)),
    (0.7, stand(torso=(34, 0, 0), head=(20, 0, 0), arm_r=(-60, 40, -20), arm_l=(-60, -40, 20), growth_s=1.1,
                hips_p=(0, -5, 0))),
    (1.0, stand(torso=(-26, 0, 0), head=(-30, 0, 0), arm_r=(-20, 0, 96), fore_r=(0, 0, 0), arm_l=(-20, 0, -96),
                fore_l=(0, 0, 0), growth_s=1.8, hips_p=(0, 2, 0))),
    (1.5, stand(growth_s=1.0)),
])

# the shower has got it: down on one knee, head hanging
stunned = R.anim("stunned", 1.8, loop="loop")
knelt = stand(hips_p=(0, -12, 0), leg_r=(-82, 0, 6), shin_r=(86, 0, 0), leg_l=(12, 0, -6), shin_l=(84, 0, 0),
              torso=(30, 0, 0), head=(30, 0, 0), arm_r=(-14, 0, 14), fore_r=(-20, 0, 0), lance=(60, 0, 0),
              arm_l=(-8, 0, -20), growth_s=0.7)
seq(stunned, [
    (0.0, knelt),
    (0.45, pose(knelt, head=(36, 10, 8), torso=(34, 0, 5))),
    (0.9, pose(knelt, head=(28, 0, 0), torso=(30, 0, 0), growth_s=0.6)),
    (1.35, pose(knelt, head=(36, -10, -8), torso=(34, 0, -5))),
    (1.8, knelt),
])

death = R.anim("death", 2.4, loop="hold")
seq(death, [
    (0.0, stand()),
    (0.35, stand(torso=(-24, 0, 0), head=(-30, 0, 0), arm_r=(-60, 0, 80), arm_l=(-60, 0, -80), growth_s=1.6)),
    (0.9, pose(knelt, hips_p=(0, -12, 0), leg_l=(-82, 0, -6), shin_l=(86, 0, 0), growth_s=1.2)),
    (1.5, pose(knelt, hips_p=(0, -16, -8), leg_l=(-60, 0, -6), shin_l=(96, 0, 0), leg_r=(-60, 0, 6),
               shin_r=(96, 0, 0), torso=(68, 0, 8), head=(20, 20, 0), arm_r=(-110, 0, 20), arm_l=(-110, 0, -20),
               growth_s=0.9)),
    (2.4, pose(knelt, hips_p=(0, -20, -12), leg_l=(-18, 0, -12), shin_l=(40, 0, 0), leg_r=(-18, 0, 12),
               shin_r=(40, 0, 0), torso=(82, 0, 10), head=(6, 30, 0), arm_r=(-150, 0, 34), arm_l=(-150, 0, -34),
               fore_r=(0, 0, 0), fore_l=(0, 0, 0), growth_s=0.4)),
])

SHOTS = {"spawn": [0, 0.6, 1.3, 2.4], "idle": [0, 0.8], "walk": [0, 0.35, 0.7],
         "spray": [1.05, 1.2, 1.8, 2.4], "flush": [0.7, 1.15, 1.4, 1.9], "slam": [0.6, 1.05, 1.3, 2.1],
         "channel": [0, 0.3], "blast": [0.7, 1.0], "stunned": [0, 0.9], "death": [0.35, 0.9, 1.5, 2.4]}

if __name__ == "__main__":
    finish(R, (9, 7, 2.5), SHOTS, (0, 34, -4), 62, yaw=40, pitch=14)
