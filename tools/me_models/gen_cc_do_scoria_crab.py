#!/usr/bin/env python3
"""Crustback, the Scoria Crab: a crab as wide as a cart under a crust of half-cooled lava, one claw a
hammer of basalt and the other a crucible still holding its melt (cc_do_scoria_crab).

Front is -Z, the model's right is +X. About 3 blocks tall and 5 across. Times match ScoriaCrab.java.
"""

import os
import sys

os.environ["ME_OUT"] = "doom"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_do_kit import (hide, SIDES, bob, finish, hitbox_and_shadow, legs_pose, merge, new_rig, octa,  # noqa: E402
                           seq, side_box, wave, wobble)

R = new_rig("cc_do_scoria_crab")

# ---------------------------------------------------------------- the shell
R.bone("body", (0, 22, 0), "turn")
R.box("body", (-23, 19, -16), (23, 31, 16), "do_crust")
R.box("body", (-19, 31, -13), (19, 37.5, 14), "do_crust")
R.box("body", (-13, 37.5, -9), (13, 43, 10), "do_scoria")
R.box("body", (-6, 43, -5), (7, 46.5, 6), "do_crust_dark")
R.box("body", (-19, 15.5, -12), (19, 19.5, 13), "do_belly")
R.box("body", (-2.6, 15, -10), (2.6, 15.6, 11), "do_magma")                     # the soft seam underneath
R.box("body", (-10, 15.1, -1.5), (10, 15.7, 2.5), "do_magma")
R.box("body", (-17, 29, -18.6), (17, 33.5, -15), "do_basalt")                   # brow
R.box("body", (-25, 22, -13), (-22, 28, 12), "do_crust_dark")
R.box("body", (22, 22, -13), (25, 28, 12), "do_crust_dark")
for s, side in SIDES:
    for i, (z, y) in enumerate(((-10, 29), (0, 30), (10, 28))):
        side_box(R, "body", s, 20, 30 - i, y - 1.6, y + 2.4, z - 2.6, z + 2.6, "do_basalt", rot=("z", 22.5 * s))
        side_box(R, "body", s, 28 - i, 33 - i, y + 1.6, y + 3.6, z - 1.2, z + 1.2, "do_horn", rot=("z", 22.5 * s))
# cracks glowing across the top
for x0, y, z0, w, d in ((-14, 43.2, -2, 8, 1.4), (-8, 43.2, -1, 1.4, 7), (4, 43.2, 2, 9, 1.4), (5, 43.2, -7, 1.4, 9),
                        (-2, 46.7, -3, 1.2, 8), (-4, 46.7, 0, 7, 1.2), (-18, 37.7, 5, 6, 1.4), (13, 37.7, -6, 5, 1.4)):
    R.box("body", (x0, y - 0.3, z0), (x0 + w, y + 0.2, z0 + d), "do_magma")
for x0, y0, w, h in ((-19, 23, 9, 1.3), (-12, 23, 1.3, 5), (6, 27, 10, 1.3), (6, 22, 1.3, 6), (-4, 21, 6, 1.2)):
    R.box("body", (x0, y0, -16.5), (x0 + w, y0 + h, -15.9), "do_magma")
for x, z in ((-9, 7), (8, -5)):                                                  # two little chimneys
    octa(R, "body", (x, 45, z), 3, 3.5, "do_scoria_dark")
    octa(R, "body", (x, 48.7, z), 1.9, 0.3, "do_lava")

# ---------------------------------------------------------------- eyes on stalks, and the mouth
for s, side in SIDES:
    eye = "eye_" + side
    R.bone(eye, (7 * s, 32, -16), "body")
    side_box(R, eye, s, 5.8, 8.2, 31, 42, -19.4, -17, "do_crust_dark")
    side_box(R, eye, s, 4.4, 9.6, 40, 46, -20.8, -15.8, "do_glow")
    side_box(R, eye, s, 6.1, 7.9, 41.6, 44.4, -21.4, -20.8, "black")
    side_box(R, eye, s, 4, 10, 46, 47.6, -21.2, -15.4, "do_crust")                # heavy lids
R.bone("mouth", (0, 23, -16), "body")
for s, side in SIDES:
    side_box(R, "mouth", s, 1, 7, 16, 23.5, -18.6, -16, "do_crust_dark")
    side_box(R, "mouth", s, 3, 5.4, 12.5, 17, -18.2, -16.6, "do_horn")
R.box("mouth", (-8, 23.5, -18), (8, 25.5, -16), "do_basalt")
R.bone("froth", (0, 21, -20), "mouth")
for x, y, z, r in ((-4, 20, -20, 3), (2, 22, -21, 2.4), (5, 19, -20, 2), (-1, 17, -21.5, 2.6), (0, 24, -20, 1.6)):
    R.cbox("froth", (x, y, z), (r, r, r), "do_lava", rot=("y", 45))

# ---------------------------------------------------------------- the hammer claw (right)
R.bone("arm_r", (20, 24, -12), "body")
R.box("arm_r", (19, 20, -25), (29, 29, -10), "do_crust_dark")
R.box("arm_r", (18.4, 19.4, -20), (29.6, 29.6, -16), "do_scoria_dark")
R.bone("claw_r", (25, 25, -25), "arm_r")
R.box("claw_r", (18, 17, -43), (39, 34, -24), "do_basalt")
R.box("claw_r", (16.8, 29, -40), (40.2, 37, -28), "do_crust")
R.box("claw_r", (21, 36, -38), (36, 40, -30), "do_scoria_dark")
for x in (19, 27, 35):
    R.box("claw_r", (x, 33, -43.6), (x + 3.4, 36.4, -40), "do_horn")
R.box("claw_r", (20, 24.4, -43.6), (37, 26.4, -42.8), "do_magma")
R.box("claw_r", (25, 19, -43.6), (27, 30, -42.8), "do_magma")
R.box("claw_r", (23, 16, -52), (35, 22, -41), "do_basalt")                       # fixed lower finger
R.box("claw_r", (26, 17, -55), (32, 21, -52), "do_horn")
R.bone("pincer_r", (29, 29, -42), "claw_r")
R.box("pincer_r", (23, 27, -53), (35, 33, -42), "do_basalt")
R.box("pincer_r", (26, 25, -55), (32, 30, -52), "do_horn")

# ---------------------------------------------------------------- the crucible claw (left)
R.bone("arm_l", (-20, 24, -12), "body")
R.box("arm_l", (-28, 20, -25), (-20, 28, -10), "do_crust_dark")
R.box("arm_l", (-28.6, 19.4, -20), (-19.4, 28.6, -16), "do_scoria_dark")
R.bone("claw_l", (-25, 24, -25), "arm_l")
octa(R, "claw_l", (-27, 23, -33), 9.5, 6, "do_scoria_dark")
octa(R, "claw_l", (-27, 29.6, -33), 10.6, 0.9, "iron_dark")
octa(R, "claw_l", (-27, 30.6, -33), 8, 0.3, "do_lava")
octa(R, "claw_l", (-27, 17, -33), 7, 1.2, "iron_dark")
R.bone("pincer_l", (-27, 32, -23), "claw_l")
R.box("pincer_l", (-31, 33.5, -40), (-23, 37.5, -22), "do_basalt")
R.box("pincer_l", (-29.5, 31.5, -44), (-24.5, 36, -39), "do_horn")
R.bone("drip", (-27, 16, -33), "claw_l")
R.box("drip", (-28, 9, -34), (-26.4, 16, -32.4), "do_lava")
R.box("drip", (-27.6, 5, -33.6), (-26.6, 7, -32.6), "do_magma")

# ---------------------------------------------------------------- six legs
LEGS = []
for s, side in SIDES:
    for i, (z, spread) in enumerate(((-7, 24), (3, 2), (12, -24))):
        leg, shin = "leg_%s%d" % (side, i + 1), "shin_%s%d" % (side, i + 1)
        R.bone(leg, (21 * s, 23, z), "turn", rotation=(0, spread * s, 26 * s))
        side_box(R, leg, s, 20, 37, 20.4, 25.8, z - 2.8, z + 2.8, "do_crust")
        side_box(R, leg, s, 31, 36, 19.6, 26.6, z - 3.3, z + 3.3, "do_scoria_dark")
        R.bone(shin, (36 * s, 23, z), leg, rotation=(0, 0, -26 * s))
        high = R.point(leg, None, 0, (36 * s, 23, z))[1]
        side_box(R, shin, s, 33.6, 38.4, 23 - high * 0.55, 25, z - 2.4, z + 2.4, "do_crust_dark")
        side_box(R, shin, s, 34.6, 37.4, 23 - high + 3, 23 - high * 0.55, z - 1.6, z + 1.6, "do_basalt")
        side_box(R, shin, s, 35.2, 36.8, 23 - high, 23 - high + 3, z - 0.9, z + 0.9, "do_horn")
        LEGS.append((leg, shin, s, i))

hitbox_and_shadow(R, 44, 46, 30, 60)

# ---------------------------------------------------------------- animations


def stride(a, lift=16, swing=14, rate=1.0, knee=10):
    """Legs stepping in two sets of three."""
    for leg, shin, s, i in LEGS:
        phase = 0.0 if (i + (0 if s > 0 else 1)) % 2 == 0 else 0.5

        def up(t, s=s, phase=phase):
            return (0, swing * wobble(t, a.length, rate, phase + 0.25), lift * s * max(0.0, wobble(t, a.length, rate, phase)))

        def bend(t, s=s, phase=phase):
            return (0, 0, -knee * s * max(0.0, wobble(t, a.length, rate, phase)))
        a.bake(leg, "rotation", up, dt=0.05)
        a.bake(shin, "rotation", bend, dt=0.05)


def all_legs(rz_leg, rz_shin=0):
    """Every leg raised (positive) or splayed by the same amount."""
    out = {}
    for leg, shin, s, i in LEGS:
        out[leg] = (0, 0, rz_leg * s)
        out[shin] = (0, 0, rz_shin * s)
    return out


idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "body", 0.9, rate=1)
wave(idle, "arm_r", (3, 4, 0), phase=0.1)
wave(idle, "arm_l", (3, 4, 0), phase=0.6)
wave(idle, "pincer_r", (9, 0, 0), rate=2, base=(-6, 0, 0))
wave(idle, "pincer_l", (9, 0, 0), rate=2, phase=0.5, base=(-6, 0, 0))
wave(idle, "eye_r", (6, 0, 8), rate=1, phase=0.2)
wave(idle, "eye_l", (6, 0, 8), rate=1, phase=0.7)
wave(idle, "mouth", (4, 0, 0), rate=4)

walk = R.anim("walk", 0.8, loop="loop", override=False)
stride(walk)
bob(walk, "body", 1.2, rate=2)
wave(walk, "arm_r", (4, 3, 0))
wave(walk, "arm_l", (4, 3, 0), phase=0.5)
wave(walk, "eye_r", (4, 0, 6))
wave(walk, "eye_l", (4, 0, 6), phase=0.5)

spawn = R.anim("spawn", 2.2)
tucked = merge(all_legs(30, -48), {"turn@p": (0, -46, 0), "arm_r": (10, -30, 0), "arm_l": (10, 30, 0),
                                   "eye_r": (0, 0, 0), "eye_r@s": 0.2, "eye_l@s": 0.2})
seq(spawn, [
    (0.0, tucked),
    (0.7, merge(tucked, {"turn@p": (0, -22, 0), "body": (0, 0, 8)})),
    (1.2, merge(all_legs(8, -12), {"turn@p": (0, 3, 0), "body": (-10, 0, -5), "arm_r": (-40, 18, 0),
                                   "arm_l": (-40, -18, 0), "claw_r": (-14, 0, 0), "claw_l": (-14, 0, 0),
                                   "pincer_r": (-32, 0, 0), "pincer_l": (-32, 0, 0), "eye_r@s": 1.2,
                                   "eye_l@s": 1.2})),
    (1.5, {"body": (3, 0, 0), "pincer_r": (10, 0, 0), "pincer_l": (10, 0, 0), "arm_r": (-30, 14, 0),
           "arm_l": (-30, -14, 0)}),
    (1.75, {"pincer_r": (-28, 0, 0), "pincer_l": (-28, 0, 0), "arm_r": (-26, 10, 0), "arm_l": (-26, -10, 0)}),
    (2.2, {}),
])
spawn.cues.append({"at": 1.2, "name": "roar", "x": 0, "y": 1.5, "z": 1.0})

# runs sideways at you: it crouches and draws its claws in, then the legs blur
scuttle = R.anim("scuttle", 2.6)
crouch = {"body@p": (0, -5, 0), "arm_r": (6, -34, 0), "arm_l": (6, 34, 0), "claw_r": (4, -12, 0),
          "claw_l": (4, 12, 0), "eye_r": (-30, 0, 0), "eye_l": (-30, 0, 0)}
frames = [(0.0, {}), (0.35, merge(all_legs(14, -22), crouch)), (0.95, merge(all_legs(18, -30), crouch, {
    "body@p": (0, -7, 0), "body": (0, 0, -7)}))]
for n in range(8):
    t = 1.05 + n * 0.11
    pose = dict(crouch)
    pose["body@p"] = (0, -2 if n % 2 else -5, 0)
    pose["body"] = (0, 0, 8 if n % 2 else 5)
    for leg, shin, s, i in LEGS:
        out = (n + i + (0 if s > 0 else 1)) % 2
        pose[leg] = (0, 0, (30 if out else -10) * s)
        pose[shin] = (0, 0, (-32 if out else 12) * s)
    frames.append((t, pose))
frames += [(2.0, merge(all_legs(-10, 16), {"body": (0, 0, -14), "body@p": (0, 1, 0), "arm_r": (-30, 20, 0),
                                           "arm_l": (-30, -20, 0)})),
           (2.3, {"body": (0, 0, 6)}), (2.6, {})]
seq(scuttle, frames)

# both claws open wide, then clap together across the front
snap = R.anim("snap", 2.4)
wide = {"arm_r": (-16, 48, 0), "arm_l": (-16, -48, 0), "claw_r": (-6, 20, 0), "claw_l": (-6, -20, 0),
        "pincer_r": (-44, 0, 0), "pincer_l": (-44, 0, 0), "body": (-8, 0, 0), "body@p": (0, 2, 0)}
shut = {"arm_r": (2, -38, 0), "arm_l": (2, 38, 0), "claw_r": (0, -26, 0), "claw_l": (0, 26, 0),
        "pincer_r": (16, 0, 0), "pincer_l": (16, 0, 0), "body": (8, 0, 0), "body@p": (0, -3, 0)}
seq(snap, [
    (0.0, {}), (0.45, wide), (1.05, merge(wide, {"arm_r": (-20, 58, 0), "arm_l": (-20, -58, 0),
                                                  "body": (-11, 0, 0)})),
    (1.2, shut), (1.35, merge(shut, {"body": (10, 0, 0)})), (1.8, merge(shut, {"body": (4, 0, 0)})), (2.4, {}),
])
snap.cues.append({"at": 1.2, "name": "clang", "x": 0, "y": 1.2, "z": 2.6})

# the hammer goes up and comes down
slam = R.anim("slam", 2.6)
raised = {"arm_r": (-62, -10, 0), "claw_r": (-34, -6, 0), "pincer_r": (-6, 0, 0), "body": (-10, 0, 9),
          "body@p": (0, 2, 0), "arm_l": (6, 20, 0)}
down = {"arm_r": (14, -34, 0), "claw_r": (12, -8, 0), "body": (9, 0, -8), "body@p": (0, -4, 0),
        "arm_l": (-12, -10, 0)}
seq(slam, [
    (0.0, {}), (0.6, raised), (1.02, merge(raised, {"arm_r": (-76, -12, 0), "claw_r": (-44, -6, 0),
                                                    "body": (-13, 0, 12)})),
    (1.2, down), (1.32, merge(down, {"arm_r": (8, -32, 0), "body@p": (0, -2, 0)})), (1.9, down), (2.6, {}),
])
slam.cues.append({"at": 1.2, "name": "clang", "x": 1.0, "y": 0.2, "z": 3.0})

# it gargles and spits slag
froth = R.anim("froth", 3.0)
heave = {"body": (-14, 0, 0), "body@p": (0, 4, 0), "arm_r": (-10, 40, 0), "arm_l": (-10, -40, 0),
         "eye_r": (-25, 0, 0), "eye_l": (-25, 0, 0), "froth@s": 1.0}
frames = [(0.0, {"froth@s": 0.0}), (0.5, merge(heave, {"froth@s": 0.5}))]
for n in range(5):
    frames.append((0.65 + n * 0.13, merge(heave, {"froth@s": 1.5 if n % 2 else 1.0, "mouth": (10 if n % 2 else -6, 0, 0)})))
frames += [(1.4, merge(heave, {"body": (14, 0, 0), "body@p": (0, -2, 0), "froth@s": 2.4, "froth@p": (0, 2, -10),
                               "mouth": (24, 0, 0)})),
           (1.65, merge(heave, {"body": (6, 0, 0), "froth@s": 0.3, "froth@p": (0, -8, -20)})),
           (2.2, {"froth@s": 0.6}), (3.0, {"froth@s": 0.0})]
seq(froth, frames)

# claws high, clacking, legs stepping: how it follows you about
channel = R.anim("channel", 1.2, loop="loop")
stride(channel, lift=14, swing=12, rate=2.0)
channel.bake("arm_r", "rotation", lambda t: (-34 + 8 * wobble(t, 1.2, 1), 20, 0), dt=0.1)
channel.bake("arm_l", "rotation", lambda t: (-34 + 8 * wobble(t, 1.2, 1, 0.5), -20, 0), dt=0.1)
channel.bake("claw_r", "rotation", lambda t: (-18, 0, 0), dt=0.4)
channel.bake("claw_l", "rotation", lambda t: (-18, 0, 0), dt=0.4)
channel.bake("pincer_r", "rotation", lambda t: (-18 + 20 * wobble(t, 1.2, 3), 0, 0), dt=0.05)
channel.bake("pincer_l", "rotation", lambda t: (-18 + 20 * wobble(t, 1.2, 3, 0.5), 0, 0), dt=0.05)
bob(channel, "body", 1.4, rate=2)

blast = R.anim("blast", 1.5)
up = merge(all_legs(-12, 14), {"body": (-24, 0, 0), "body@p": (0, 7, 0), "arm_r": (-72, 22, 0),
                               "arm_l": (-72, -22, 0), "claw_r": (-26, 0, 0), "claw_l": (-26, 0, 0),
                               "pincer_r": (-44, 0, 0), "pincer_l": (-44, 0, 0), "froth@s": 2.0})
seq(blast, [
    (0.0, {"froth@s": 0.0}), (0.7, up), (0.88, merge(up, {"body": (-28, 0, 0), "arm_r": (-82, 24, 0),
                                                          "arm_l": (-82, -24, 0)})),
    (1.0, merge(all_legs(16, -26), {"body": (12, 0, 0), "body@p": (0, -8, 0), "arm_r": (16, -22, 0),
                                    "arm_l": (16, 22, 0), "claw_r": (8, 0, 0), "claw_l": (8, 0, 0),
                                    "froth@s": 0.4})),
    (1.5, {"froth@s": 0.0}),
])
blast.cues.append({"at": 1.0, "name": "clang", "x": 0, "y": 0, "z": 1.5})

# the steam flips it onto its back
ON_BACK = {"turn": (0, 0, 180), "turn@p": (0, 48, 0), "body": (6, 0, 0),
           "arm_r": (26, 24, 0), "arm_l": (26, -24, 0), "claw_r": (16, 0, 0), "claw_l": (16, 0, 0),
           "pincer_r": (-30, 0, 0), "pincer_l": (-30, 0, 0)}
flip = R.anim("flip", 0.6, loop="hold")
seq(flip, [
    (0.0, {}),
    (0.15, merge(all_legs(-20, 20), {"turn": (0, 0, 30), "turn@p": (0, 22, 0), "body@p": (0, 4, 0)})),
    (0.35, merge(all_legs(10, 0), {"turn": (0, 0, 120), "turn@p": (0, 52, 0), "arm_r": (20, 20, 0),
                                   "arm_l": (20, -20, 0)})),
    (0.5, merge(ON_BACK, all_legs(-18, 14), {"turn@p": (0, 45, 0)})),
    (0.6, merge(ON_BACK, all_legs(-12, 10))),
])
flip.cues.append({"at": 0.5, "name": "clang", "x": 0, "y": 0.2, "z": 0})

stunned = R.anim("stunned", 1.6, loop="loop")
for key, value in ON_BACK.items():
    bone, channel_name = (key[:-2], "position") if key.endswith("@p") else (key, "rotation")
    stunned.key(bone, channel_name, 0.0, value)
    stunned.key(bone, channel_name, 1.6, value)
for n, (leg, shin, s, i) in enumerate(LEGS):
    stunned.bake(leg, "rotation", lambda t, s=s, n=n: (0, 12 * wobble(t, 1.6, 2, n * 0.17), (-10 + 24 * wobble(t, 1.6, 3, n * 0.29)) * s), dt=0.08)
    stunned.bake(shin, "rotation", lambda t, s=s, n=n: (0, 0, (8 + 22 * wobble(t, 1.6, 3, n * 0.29 + 0.25)) * s), dt=0.08)
wave(stunned, "eye_r", (20, 0, 24), rate=2)
wave(stunned, "eye_l", (20, 0, 24), rate=2, phase=0.5)
wave(stunned, "pincer_r", (14, 0, 0), rate=2, base=(-30, 0, 0))
wave(stunned, "pincer_l", (14, 0, 0), rate=2, phase=0.5, base=(-30, 0, 0))

death = R.anim("death", 2.2, loop="hold")
slumped = merge(all_legs(30, -8), {"body@p": (0, -13, 0), "body": (4, 0, 9), "arm_r": (18, -10, 0),
                                   "arm_l": (18, 14, 0), "claw_r": (12, 0, 0), "claw_l": (10, 0, 22),
                                   "pincer_r": (26, 0, 0), "pincer_l": (-40, 0, 0), "eye_r": (50, 0, -20),
                                   "eye_l": (42, 0, 24), "drip@s": 0.0})
seq(death, [
    (0.0, {}),
    (0.3, merge(all_legs(-18, 22), {"body": (-22, 0, -8), "body@p": (0, 8, 0), "arm_r": (-66, 30, 0),
                                    "arm_l": (-66, -30, 0), "pincer_r": (-48, 0, 0), "pincer_l": (-48, 0, 0)})),
    (0.8, merge(all_legs(12, -20), {"body": (10, 0, -6), "body@p": (0, -4, 0), "arm_r": (-10, 14, 0),
                                    "arm_l": (-24, -20, 0)})),
    (1.4, slumped),
    (1.6, merge(slumped, {"body@p": (0, -11, 0)})),
    (1.8, slumped),
    (2.2, slumped),
])
death.cues.append({"at": 1.4, "name": "clang", "x": 0, "y": 0.2, "z": 0})

hide(R, "froth")

SHOTS = {"spawn": [0, 0.7, 1.2, 1.75, 2.2], "idle": [0, 0.6, 1.2], "walk": [0, 0.2, 0.4],
         "scuttle": [0.35, 0.95, 1.27, 1.5, 2.0], "snap": [0.45, 1.05, 1.2, 1.8], "slam": [0.6, 1.02, 1.2, 1.9],
         "froth": [0.5, 0.9, 1.4, 1.65], "channel": [0, 0.3, 0.6], "blast": [0.7, 1.0],
         "flip": [0.15, 0.35, 0.6], "stunned": [0, 0.4, 0.8], "death": [0.3, 0.8, 1.4, 2.2]}

if __name__ == "__main__":
    finish(R, (7, 5, 1.5), SHOTS, (0, 26, -8), 52, yaw=32, pitch=20)
