#!/usr/bin/env python3
"""The Boiler Stoker: the gaol's furnace up on two legs, a firebox for a belly, a pressure dial for a face
and a steam piston for each arm (cc_boiler_stoker). Front is -Z. About 4.5 blocks tall. Times match
BoilerStoker.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig, octa,  # noqa: E402
                                 seq, side_box, wave, SIDES)

R = new_rig("cc_boiler_stoker")

# ---------------------------------------------------------------- the drum
R.bone("drum", (0, 22, 0), "turn")
octa(R, "drum", (0, 20, 0), 14, 3, "iron_dark")
octa(R, "drum", (0, 34, 0), 17, 12, "copper_dark")
octa(R, "drum", (0, 49, 0), 14.6, 4, "copper")
octa(R, "drum", (0, 54.4, 0), 10, 2, "iron_dark")
for y in (24, 44):
    octa(R, "drum", (0, y, 0), 18, 1.6, "iron_band")
for k in range(8):
    a = math.radians(k * 45 + 22.5)
    R.cbox("drum", (math.sin(a) * 17.6, 24, math.cos(a) * 17.6), (3, 3, 3), "brass", rot=("y", 45))
    R.cbox("drum", (math.sin(a) * 17.6, 44, math.cos(a) * 17.6), (3, 3, 3), "brass", rot=("y", 45))
# the firebox and its door
R.box("drum", (-9, 24, -18.6), (9, 40, -16), "iron_rivet")
R.box("drum", (-7, 26, -19), (7, 38, -18.6), "flame")
R.box("drum", (-5, 28, -19.3), (5, 34, -19), "ember")
R.bone("door", (-8.6, 32, -20), "drum")
R.box("door", (-8, 25, -21.4), (8, 39, -19.6), "iron_dark")
for x in (-5, -1, 3):
    R.box("door", (x, 27, -21.6), (x + 2, 37, -21.4), "flame")
    R.box("door", (x - 0.6, 26, -22.4), (x, 38, -21.4), "iron_band")
R.box("door", (5.6, 30, -23), (7.4, 34, -21.4), "brass")
# back coal bunker
R.box("drum", (-11, 22, 14), (11, 38, 24), "iron_dark")
for x, y, z in ((-6, 38, 18), (2, 39, 20), (7, 38, 17), (-1, 38, 16)):
    R.cbox("drum", (x, y, z), (6, 4, 6), "soot", rot=("y", 45))

# ---------------------------------------------------------------- the dial face
R.bone("face", (0, 50, -14), "drum")
R.box("face", (-10, 43, -18), (10, 59, -13), "brass")
R.box("face", (-8.4, 44.6, -18.8), (8.4, 57.4, -18), "parchment")
for k in range(7):
    a = math.radians(-90 + 30 * k)
    R.box("face", (math.sin(a) * 6.6 - 0.5, 49 + math.cos(a) * 6.6 - 0.5, -19.1),
          (math.sin(a) * 6.6 + 0.5, 49 + math.cos(a) * 6.6 + 0.5, -18.8), "warn" if k > 4 else "black")
for s, side in SIDES:
    side_box(R, "face", s, 2, 5.4, 51, 53.6, -19.4, -18.8, "hot")
    side_box(R, "face", s, 1.4, 6.4, 53.8, 55.2, -20, -18.8, "iron_dark")
R.box("face", (-4, 45.6, -19.2), (4, 47.2, -18.8), "black")
R.bone("needle", (0, 49, -19.6), "face")
R.box("needle", (-0.6, 48, -20), (0.6, 55.6, -19.4), "crimson")
R.box("needle", (-1.4, 47.8, -20.4), (1.4, 50.2, -19.6), "iron_dark")

# ---------------------------------------------------------------- chimneys
for s, side in SIDES:
    name = "stack_%s" % side
    R.bone(name, (s * 8, 55, 5), "drum")
    R.box(name, (s * 8 - 3.6, 54, 1.4), (s * 8 + 3.6, 68, 8.6), "stone_dark")
    R.box(name, (s * 8 - 4.4, 66, 0.6), (s * 8 + 4.4, 70, 9.4), "iron_band")
    R.box(name, (s * 8 - 2.4, 69.8, 2.6), (s * 8 + 2.4, 70.4, 7.4), "ember")

# ---------------------------------------------------------------- piston arms
for s, side in SIDES:
    arm, rod = "arm_%s" % side, "rod_%s" % side
    R.bone(arm, (s * 21, 42, 0), "drum")
    R.cbox(arm, (s * 20, 42, 0), (9, 9, 9), "brass", rot=("x", 45))
    R.box(arm, (s * 23 - 4.4, 26, -4.4), (s * 23 + 4.4, 45, 4.4), "iron")
    R.box(arm, (s * 23 - 5, 26, -5), (s * 23 + 5, 29, 5), "brass")
    R.bone(rod, (s * 23, 27, 0), arm)
    R.box(rod, (s * 23 - 2.2, 14, -2.2), (s * 23 + 2.2, 44, 2.2), "white_iron")
    R.box(rod, (s * 23 - 6, 4, -6), (s * 23 + 6, 15, 6), "iron_dark")
    R.box(rod, (s * 23 - 6.6, 6, -6.6), (s * 23 + 6.6, 9, 6.6), "iron_rivet")

# ---------------------------------------------------------------- stubby legs
for s, side in SIDES:
    name = "leg_%s" % side
    R.bone(name, (s * 9, 20, 0), "turn")
    R.box(name, (s * 9 - 4, 8, -4), (s * 9 + 4, 20, 4), "iron")
    R.box(name, (s * 9 - 5, 10, -5), (s * 9 + 5, 13, 5), "brass")
    R.box(name, (s * 9 - 6, 0, -9), (s * 9 + 6, 8, 6), "iron_dark")
    R.box(name, (s * 9 - 6.4, 2, -9.4), (s * 9 + 6.4, 4, 6.4), "rust")

hitbox_and_shadow(R, 48, 70, 50, 68)


# ---------------------------------------------------------------- animations
def held(lean=0, turn_=0, up=0, door=0, al=(0, 0, 0), ar=(0, 0, 0), pl=0, pr=0, dial=0, swell=1.0, nod=0,
         ll=0, lr=0, puff=0, sway=0):
    """pl and pr drive the piston rods out; al and ar swing the arms (negative x lifts them forward)."""
    return {"drum": (lean, turn_, sway), "drum@p": (0, up, 0), "drum@s": (swell, 1.0, swell), "face": (nod, 0, 0),
            "door": (0, door, 0), "needle": (0, 0, dial), "arm_l": al, "arm_r": ar, "rod_l@p": (0, -min(pl, 18), 0),
            "rod_r@p": (0, -min(pr, 18), 0), "stack_l@s": (1.0 + puff, 1.0 + puff, 1.0 + puff),
            "stack_r@s": (1.0 + puff, 1.0 + puff, 1.0 + puff), "leg_l": (ll, 0, 0), "leg_r": (lr, 0, 0)}


def both(x=0, z=0):
    return {"al": (x, 0, z), "ar": (x, 0, -z)}


idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "drum", 1.0, rate=2)
wave(idle, "needle", (0, 0, 40), rate=3)
wave(idle, "door", (0, 8, 0), rate=2, base=(0, -8, 0))
wave(idle, "rod_l", (0, 3, 0), rate=2, channel="position")
wave(idle, "rod_r", (0, 3, 0), rate=2, phase=0.5, channel="position")
wave(idle, "arm_l", (5, 0, 3), rate=1, base=(0, 0, -5))
wave(idle, "arm_r", (5, 0, 3), rate=1, phase=0.5, base=(0, 0, 5))

walk = R.anim("walk", 1.2, loop="loop", override=False)
wave(walk, "leg_l", (30, 0, 0), rate=1)
wave(walk, "leg_r", (30, 0, 0), rate=1, phase=0.5)
wave(walk, "leg_l", (0, 3, 0), rate=1, phase=0.25, channel="position")
wave(walk, "leg_r", (0, 3, 0), rate=1, phase=0.75, channel="position")
wave(walk, "drum", (0, 0, 7), rate=1, phase=0.25)
wave(walk, "arm_l", (24, 0, 0), rate=1, phase=0.5)
wave(walk, "arm_r", (24, 0, 0), rate=1)
wave(walk, "needle", (0, 0, 50), rate=4)

spawn = R.anim("spawn", 2.4)
cold = held(lean=28, up=-12, door=0, dial=-90, **both(20))
seq(spawn, [(0.0, merge(cold, {"turn@p": (0, 90, 0)})), (0.45, merge(cold, {"drum@s": (1.14, 0.86, 1.14)})),
            (0.9, cold), (1.1, held(lean=18, up=-6, door=-20, dial=-40, sway=4)),
            (1.3, held(lean=10, up=-2, door=-40, dial=20, sway=-4)),
            (1.6, held(lean=-14, up=4, door=-100, dial=130, puff=0.3, pl=10, pr=10, **both(-30, -50))),
            (2.0, held(lean=-6, door=-60, dial=80, puff=0.1, **both(-10, -24))), (2.4, {})])

pistons = R.anim("pistons", 3.0)
cocked = held(lean=-8, dial=60, **both(-60, -6))
punched = held(lean=12, dial=-30, pl=26, pr=26, **both(-82, -8))
chest = held(lean=-12, dial=100, **both(-70, 30))
middle = held(lean=18, dial=-60, pl=28, pr=28, **both(-78, 46))
seq(pistons, [(0.0, {}), (0.7, cocked), (1.05, merge(cocked, held(lean=-14, dial=90, **both(-54, -8)))),
              (1.2, punched), (1.45, punched), (1.75, chest), (1.88, merge(chest, {"drum": (-16, 0, 0)})),
              (2.0, middle), (2.4, middle), (3.0, {})], interp="linear")

shovel = R.anim("shovel", 3.0)
dug = held(lean=26, turn_=-34, al=(-20, 0, -10), ar=(40, 0, 20), pr=16, dial=40)
thrown = held(lean=-10, turn_=30, al=(10, 0, -24), ar=(-130, 0, 6), pr=20, dial=110, door=-40)
seq(shovel, [(0.0, {}), (0.8, dug), (1.05, merge(dug, {"arm_r": (54, 0, 26)})), (1.3, thrown), (1.6, thrown),
             (1.95, dug), (2.2, thrown), (2.5, thrown), (3.0, {})])

flare = R.anim("flare", 3.2)
drawn = held(lean=16, up=-4, swell=1.12, dial=130, puff=0.2, **both(20, -14))
open_ = held(lean=-22, up=4, door=-122, swell=0.94, dial=-90, puff=0.4, **both(-20, -74))
frames = [(0.0, {}), (0.6, held(dial=70, **both(0, -10))), (1.3, drawn),
          (1.5, merge(drawn, {"drum@s": (1.18, 1.0, 1.18)})), (1.6, open_), (2.0, open_),
          (2.5, held(door=-60, dial=-40)), (3.2, {})]
seq(flare, frames)

vent = R.anim("vent", 3.4)
squat = held(up=-6, swell=1.14, dial=100, ll=-8, lr=-8, **both(-10, -20))
blown = held(up=3, swell=0.94, dial=-60, puff=0.55, lean=-4, **both(-20, -60))
frames = [(0.0, {}), (0.8, squat)]
for t in (1.4, 2.0, 2.6):
    frames += [(t - 0.12, squat), (t, blown), (t + 0.22, blown)]
frames.append((3.4, {}))
seq(vent, frames, interp="linear")

channel = R.anim("channel", 0.8, loop="loop")
frames = []
for k in range(9):
    j = 1 if k % 2 else -1
    frames.append((0.1 * k, held(sway=3 * j, swell=1.04 + 0.04 * j, dial=45 * k, door=-50 - 30 * j, puff=0.2 + 0.2 * j,
                                 pl=8 + 8 * j, pr=8 - 8 * j, **both(-30, -30))))
seq(channel, frames, interp="linear")

blast = R.anim("blast", 1.5)
seq(blast, [(0.0, held(dial=90)), (0.7, held(lean=20, up=-8, swell=1.2, dial=170, puff=0.3, **both(30, -10))),
            (1.0, held(lean=-22, up=10, door=-130, swell=1.3, dial=-170, puff=0.9, pl=20, pr=20, **both(-60, -90))),
            (1.5, {})])

stunned = R.anim("stunned", 1.6, loop="loop")
frames = []
for k in range(9):
    a = math.tau * k / 8
    frames.append((0.2 * k, held(lean=30 + 5 * math.sin(a), up=-9, sway=9 * math.cos(a), door=-104 - 14 * math.sin(a),
                                 dial=-120 + 20 * math.sin(a * 2), pl=18, pr=18, nod=14, puff=-0.1,
                                 **both(14 + 6 * math.cos(a), -18))))
seq(stunned, frames)

death = R.anim("death", 2.2, loop="hold")
wreck = held(lean=74, up=-8, door=-130, dial=-150, nod=30, pl=30, pr=30, puff=-0.3, ll=-70, lr=-60,
             **both(20, -76))
seq(death, [(0.0, {}), (0.4, held(lean=-24, up=6, door=-90, swell=1.24, dial=170, puff=0.6, **both(-90, -60))),
            (0.9, held(lean=14, up=-10, swell=1.1, door=-60, dial=-100, ll=-40, lr=-20, **both(-10, -30))),
            (1.5, merge(wreck, {"face@p": (0, -4, -10), "stack_l": (20, 0, 46), "stack_r": (30, 0, -38)})),
            (2.2, merge(wreck, {"face@p": (6, -18, -20), "face": (80, 0, 20), "stack_l": (30, 0, 80),
                                "stack_l@p": (-10, -6, 0), "stack_r": (50, 0, -70), "stack_r@p": (12, -8, 0),
                                "door@p": (-4, -8, -8)}))])

SHOTS = {"spawn": [0, 0.45, 1.6, 2.4], "idle": [0, 0.6, 1.2], "walk": [0, 0.3, 0.6], "pistons": [0.9, 1.2, 2.0],
         "shovel": [0.9, 1.3], "flare": [1.3, 1.6], "vent": [0.8, 1.4], "channel": [0, 0.3],
         "blast": [0.7, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.4, 1.5, 2.2]}
KEYS = [("pistons", 0.9), ("pistons", 1.2), ("pistons", 2.0), ("shovel", 0.9), ("shovel", 1.3), ("flare", 1.3),
        ("flare", 1.6), ("vent", 1.4), ("stunned", 0.0), ("spawn", 1.6), ("death", 1.5), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (6, 6, 2.5), SHOTS, KEYS, (0, 36, -4), 58)
