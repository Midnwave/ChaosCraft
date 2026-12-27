#!/usr/bin/env python3
"""The Three-Throated Cinder: a squat hydra out of the lava with three long necks that do not agree
about who speaks first (cc_do_cinder_hydra).

Front is -Z, the model's right is +X. About 5 blocks tall. Times match CinderHydra.java.
"""

import os
import sys

os.environ["ME_OUT"] = "doom"
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_do_kit import (SIDES, bob, finish, gait, hide, hitbox_and_shadow, merge, new_rig,  # noqa: E402
                           seq, side_box, wave, wobble)

R = new_rig("cc_do_cinder_hydra")

# ---------------------------------------------------------------- body
R.bone("body", (0, 22, 8), "turn")
R.box("body", (-18, 11, -10), (18, 34, 24), "do_scale")
R.box("body", (-14, 33, -5), (14, 40, 20), "do_scale_dark")
R.box("body", (-14, 8, -13), (14, 26, -9), "do_belly")
R.box("body", (-15, 8, -9), (15, 12, 20), "do_belly")
for n, z in enumerate((-3, 5, 13, 21)):
    R.box("body", (-2, 38, z), (2, 47 - n * 1.4, z + 4), "do_horn", rot=("x", -22.5))
    R.box("body", (-3.4, 38.6, z - 1), (3.4, 40.6, z + 5), "do_magma")
for s, side in SIDES:
    for y, z, w in ((18, -4, 10), (25, 8, 9), (15, 12, 8)):
        side_box(R, "body", s, 17.6, 18.8, y, y + 2, z, z + w, "do_magma")

# ---------------------------------------------------------------- tail
R.bone("tail1", (0, 22, 24), "body")
R.box("tail1", (-10, 13, 22), (10, 31, 41), "do_scale")
R.box("tail1", (-2, 30, 28), (2, 36, 33), "do_horn", rot=("x", -22.5))
R.bone("tail2", (0, 19, 40), "tail1")
R.box("tail2", (-7, 12, 39), (7, 26, 56), "do_scale")
R.box("tail2", (-1.6, 25, 45), (1.6, 30, 49), "do_horn", rot=("x", -22.5))
R.bone("tail3", (0, 17, 55), "tail2")
R.box("tail3", (-4, 12, 54), (4, 21, 70), "do_scale_dark")
R.box("tail3", (-5, 12, 68), (5, 22, 76), "do_crust", rot=("y", 45))
R.box("tail3", (-2.4, 16, 70), (2.4, 24, 74), "do_magma", rot=("y", 45))

# ---------------------------------------------------------------- legs
LEGS = []
for s, side in SIDES:
    for end, z in (("f", -3), ("b", 17)):
        leg = "leg_%s%s" % (end, side)
        R.bone(leg, (15 * s, 18, z), "turn")
        side_box(R, leg, s, 14, 26, 7, 23, z - 7, z + 7, "do_scale_dark")
        side_box(R, leg, s, 15, 28, 0, 8, z - 10, z + 6, "do_scale")
        for x in (16, 20.4, 24.8):
            side_box(R, leg, s, x, x + 2.4, 0, 3.2, z - 14, z - 9.6, "do_horn")
        LEGS.append((leg, s, end))

# ---------------------------------------------------------------- three necks
# name, side, base x, segment length, rest of the lower neck, upper neck and head
NECKS = (("r", 1, 11, 19, (-14, 0, -30), (-30, 0, 16), (42, 0, 10)),
         ("m", 0, 0, 23, (-4, 0, 0), (-26, 0, 0), (30, 0, 0)),
         ("l", -1, -11, 19, (-14, 0, 30), (-30, 0, -16), (42, 0, -10)))
HEAD_Y = {}
for n, s, x, length, low, high, level in NECKS:
    a, b, head, jaw, breath = "neck_a_" + n, "neck_b_" + n, "head_" + n, "jaw_" + n, "breath_" + n
    y0, y1, y2 = 30, 30 + length, 30 + 2 * length
    HEAD_Y[n] = y2
    R.bone(a, (x, y0, -5), "body", rotation=low)
    R.box(a, (x - 6, y0 - 3, -11), (x + 6, y1 + 2, 1), "do_scale")
    R.box(a, (x - 4.4, y0 - 2, -12.4), (x + 4.4, y1, -10.6), "do_belly")
    R.box(a, (x - 1.4, y0 + 8, 0), (x + 1.4, y0 + 13, 4), "do_horn", rot=("x", -22.5))
    R.bone(b, (x, y1, -5), a, rotation=high)
    R.box(b, (x - 5, y1 - 2, -10), (x + 5, y2 + 2, 0), "do_scale")
    R.box(b, (x - 3.6, y1 - 1, -11.4), (x + 3.6, y2, -9.6), "do_belly")
    R.box(b, (x - 1.4, y1 + 6, -1), (x + 1.4, y1 + 11, 3), "do_horn", rot=("x", -22.5))
    R.bone(head, (x, y2, -5), b, rotation=level)
    R.box(head, (x - 7.6, y2 - 3, -15), (x + 7.6, y2 + 9, 3), "do_scale")
    R.box(head, (x - 5.6, y2 - 1, -28), (x + 5.6, y2 + 6, -14), "do_scale_dark")
    R.box(head, (x - 8.4, y2 + 7, -14), (x + 8.4, y2 + 10.4, -7), "do_crust")
    R.box(head, (x - 2, y2 + 5.6, -28.6), (x + 2, y2 + 8, -24), "do_horn")
    R.box(head, (x - 4.6, y2 - 2.6, -27), (x + 4.6, y2 - 0.8, -16), "do_magma")
    for k in (-1, 1):
        R.box(head, (x + k * 1.6, y2 + 2.6, -28.8), (x + k * 3.8, y2 + 4.6, -28), "do_glow")
        R.box(head, (x + k * 7.4, y2 + 2.6, -12), (x + k * 8.6, y2 + 6.4, -7), "amber")
        R.box(head, (x + k * 8.4, y2 + 3.2, -10.6), (x + k * 9, y2 + 5.8, -9), "black")
        R.box(head, (x + k * 4.6, y2 + 8, -4), (x + k * 7.4, y2 + 11, 9), "do_horn", rot=("x", -22.5))
    if n == "m":                                                                     # the eldest has a crest
        for k, h in ((-10, 8), (-4, 11), (3, 8)):
            R.box(head, (x - 1.4, y2 + 9, k), (x + 1.4, y2 + 9 + h, k + 4), "do_horn", rot=("x", -22.5))
    R.bone(jaw, (x, y2 - 2, -5), head)
    R.box(jaw, (x - 6, y2 - 8, -26), (x + 6, y2 - 2.6, -5), "do_scale_dark")
    R.box(jaw, (x - 4.4, y2 - 3.2, -24), (x + 4.4, y2 - 2.2, -8), "do_maw")
    for k in (-1, 1):
        for z in (-25.6, -20):
            R.box(jaw, (x + k * 4, y2 - 2.8, z), (x + k * 5.8, y2 + 1.6, z + 1.8), "bone")
    R.bone(breath, (x, y2 - 3, -28), head)
    for dz, r, mat in ((-6, 8, "do_lava"), (-16, 12, "do_magma"), (-28, 16, "do_magma")):
        R.cbox(breath, (x, y2 - 3, -28 + dz), (r, r, r), mat, rot=("y", 45))
        R.cbox(breath, (x, y2 - 3, -28 + dz), (r * 0.6, r * 1.3, r * 0.6), "do_lava", rot=("x", 45))

hitbox_and_shadow(R, 48, 56, 44, 64)

# ---------------------------------------------------------------- animations


def neck(n, a=(0, 0, 0), b=(0, 0, 0), h=(0, 0, 0), jaw=0.0, fire=0.0):
    return {"neck_a_" + n: a, "neck_b_" + n: b, "head_" + n: h, "jaw_" + n: (jaw, 0, 0), "breath_%s@s" % n: fire}


def all_necks(a=(0, 0, 0), b=(0, 0, 0), h=(0, 0, 0), jaw=0.0, fire=0.0):
    out = {}
    for n in ("r", "m", "l"):
        out.update(neck(n, a, b, h, jaw, fire))
    return out


def sway(anim, rate, amp=1.0):
    for n, phase in (("r", 0.0), ("m", 0.37), ("l", 0.68)):
        anim.bake("neck_a_" + n, "rotation", lambda t, p=phase: (
            5 * amp * wobble(t, anim.length, rate, p), 8 * amp * wobble(t, anim.length, rate, p + 0.25), 0), dt=0.1)
        anim.bake("neck_b_" + n, "rotation", lambda t, p=phase: (
            6 * amp * wobble(t, anim.length, rate, p + 0.2), 0, 0), dt=0.1)
        anim.bake("head_" + n, "rotation", lambda t, p=phase: (
            5 * amp * wobble(t, anim.length, rate, p + 0.5), 10 * amp * wobble(t, anim.length, rate, p + 0.4), 0),
            dt=0.1)
        anim.bake("jaw_" + n, "rotation", lambda t, p=phase: (
            5 + 5 * wobble(t, anim.length, rate * 2, p), 0, 0), dt=0.1)


def tail_sway(anim, rate, amp):
    wave(anim, "tail1", (0, amp, 0), rate)
    wave(anim, "tail2", (0, amp, 0), rate, phase=-0.15)
    wave(anim, "tail3", (0, amp, 0), rate, phase=-0.3)


idle = R.anim("idle", 3.0, loop="loop", override=False)
bob(idle, "body", 0.8, rate=1)
sway(idle, 1)
tail_sway(idle, 1, 12)

walk = R.anim("walk", 1.4, loop="loop", override=False)
gait(walk, [("leg_fr", None, 0.0), ("leg_bl", None, 0.0), ("leg_fl", None, 0.5), ("leg_br", None, 0.5)], swing=22)
for leg, s, end in LEGS:
    phase = 0.0 if (end == "f") == (s > 0) else 0.5
    walk.bake(leg, "position", lambda t, p=phase: (0, 4 * max(0.0, wobble(t, 1.4, 1, p + 0.25)), 0), dt=0.05)
bob(walk, "body", 1.4, rate=2)
walk.bake("body", "rotation", lambda t: (0, 0, 4 * wobble(t, 1.4, 1)), dt=0.05)
sway(walk, 1, 0.8)
tail_sway(walk, 1, 18)

curled = all_necks((48, 0, 0), (60, 0, 0), (-30, 0, 0))
spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, merge(curled, {"turn@p": (0, -62, 0)})),
    (0.7, merge(curled, {"turn@p": (0, -10, 0)})),
    (0.95, merge(curled, {"turn@p": (0, 0, 0)})),
    (1.3, merge(curled, neck("m", (-14, 0, 0), (-12, 0, 0), (-10, 0, 0), 38))),
    (1.55, merge(neck("m", (-14, 0, 0), (-12, 0, 0), (-10, 0, 0), 34),
                 neck("r", (-12, 16, 0), (-10, 0, 0), (-8, 10, 0), 36),
                 neck("l", (48, 0, 0), (60, 0, 0), (-30, 0, 0)))),
    (1.85, merge(all_necks((-12, 0, 0), (-10, 0, 0), (-8, 0, 0), 36), {"tail3": (0, 30, 0)})),
    (2.4, all_necks()),
])
spawn.cues.append({"at": 1.85, "name": "roar", "x": 0, "y": 3.5, "z": 1.2})

# the heads strike one after another: its left, its right, then the middle
bite = R.anim("bite", 3.2)
REAR = {"a": (-24, 0, 0), "b": (-20, 0, 0), "h": (6, 0, 0), "jaw": 34}


def strike_pose(n, yaw):
    if n == "m":
        return neck(n, (44, yaw, 0), (30, 0, 0), (-56, 0, 0), 4)
    return neck(n, (42, yaw, 0), (34, 0, 0), (-58, 0, 0), 4)


def reared_pose(n, yaw):
    return neck(n, (REAR["a"][0], yaw, 0), REAR["b"], REAR["h"], REAR["jaw"])


STRIKE_AT = {"l": 1.0, "r": 1.5, "m": 2.0}
# keys for each neck at its own times, so one can coil while another strikes
for n, yaw in (("l", -36), ("r", 36), ("m", 0)):
    at = STRIKE_AT[n]
    rows = [(0.0, neck(n)), (at - 0.42, reared_pose(n, yaw * 0.5)), (at - 0.14, reared_pose(n, yaw)),
            (at, strike_pose(n, yaw)), (at + 0.22, strike_pose(n, yaw)), (at + 0.62, neck(n)), (3.2, neck(n))]
    for t, pose in rows:
        for key, value in pose.items():
            bone, channel = (key[:-2], "scale") if key.endswith("@s") else (key, "rotation")
            v = (value, value, value) if isinstance(value, (int, float)) else value
            bite.key(bone, channel, round(t, 3), v)
for t, z in ((0.0, 0), (0.7, 6), (1.0, -8), (1.25, 0), (1.5, -8), (1.75, 2), (2.0, -12), (2.4, -10), (3.2, 0)):
    bite.key("turn", "position", t, (0, 0, z))
for t, x in ((0.0, 0), (1.0, 6), (1.5, 6), (2.0, 9), (2.6, 3), (3.2, 0)):
    bite.key("body", "rotation", t, (x, 0, 0))
bite.cues.append({"at": 1.0, "name": "whoosh", "x": 0, "y": 1.5, "z": 3.5})

# all three draw breath and throw it out in three fans
breath = R.anim("breath", 3.2)


def fan(a, b, h, jaw, fire, spread):
    return merge(neck("m", a, b, h, jaw, fire),
                 neck("r", (a[0], spread, 0), b, (h[0], spread * 0.6, 0), jaw, fire),
                 neck("l", (a[0], -spread, 0), b, (h[0], -spread * 0.6, 0), jaw, fire))


seq(breath, [
    (0.0, all_necks()),
    (0.9, merge(fan((-28, 0, 0), (-20, 0, 0), (16, 0, 0), 8, 0.0, 16), {"body": (-8, 0, 0), "body@p": (0, 1, 0)})),
    (1.3, merge(fan((-32, 0, 0), (-22, 0, 0), (20, 0, 0), 10, 0.0, 22), {"body": (-10, 0, 0)})),
    (1.4, merge(fan((6, 0, 0), (10, 0, 0), (-14, 0, 0), 40, 0.7, 30), {"body": (7, 0, 0), "body@p": (0, -2, 0)})),
    (1.6, merge(fan((8, 0, 0), (12, 0, 0), (-18, 0, 0), 42, 1.1, 30), {"body": (8, 0, 0), "body@p": (0, -2, 0)})),
    (2.0, merge(fan((8, 0, 0), (12, 0, 0), (-18, 0, 0), 40, 0.95, 30), {"body": (7, 0, 0), "body@p": (0, -2, 0)})),
    (2.15, fan((4, 0, 0), (8, 0, 0), (-12, 0, 0), 30, 0.0, 22)),
    (3.2, all_necks()),
])
breath.cues.append({"at": 1.4, "name": "roar", "x": 0, "y": 2.0, "z": 3.0})

# turns itself right round with its tail out
lash = R.anim("lash", 3.0)
up = all_necks((-16, 0, 0), (-10, 0, 0), (20, 0, 0), 18)
for n, t in enumerate((0.0, 0.5, 0.9, 2.1, 2.5, 3.0)):
    if t in (0.0, 3.0):
        pose = merge(all_necks(), {"tail1": (0, 0, 0), "tail2": (0, 0, 0), "tail3": (0, 0, 0), "body@p": (0, 0, 0)})
    elif t in (0.5, 0.9):
        pose = merge(up, {"tail1": (12, -34, 0), "tail2": (-4, -30, 0), "tail3": (-4, -22, 0), "body@p": (0, -4, 0)})
    else:
        pose = merge(up, {"tail1": (12, 16, 0), "tail2": (-4, 14, 0), "tail3": (-4, 12, 0), "body@p": (0, -4, 0)})
    for key, value in pose.items():
        bone, channel = ((key[:-2], "position") if key.endswith("@p") else
                         (key[:-2], "scale") if key.endswith("@s") else (key, "rotation"))
        v = (value, value, value) if isinstance(value, (int, float)) else value
        lash.key(bone, channel, t, v)
for n in range(31):
    t = round(n * 0.1, 3)
    if t <= 0.9:
        a = 40 * (t / 0.9)
    elif t <= 2.1:
        k = (t - 0.9) / 1.2
        a = 40 - 400 * k
    else:
        a = -360
    lash.key("turn", "rotation", t, (0, a, 0), "linear")
lash.cues.append({"at": 1.0, "name": "whoosh", "x": 0, "y": 1.0, "z": -2.0})

# one head calls while the others hang
for who in ("r", "m", "l"):
    roar = R.anim("roar_" + who, 1.0)
    call = merge(all_necks((14, 0, 0), (12, 0, 0), (10, 0, 0)),
                 neck(who, (-24, 0, 0), (-24, 0, 0), (-12, 0, 0), 46, 0.28),
                 {"body": (-4, 0, 0)})
    seq(roar, [(0.0, all_necks()), (0.18, call), (0.45, merge(call, {"head_" + who: (-16, 8, 0)})),
               (0.7, merge(call, {"head_" + who: (-16, -8, 0)})), (1.0, all_necks())])

# heads held low and waiting, within reach
channel = R.anim("channel", 2.0, loop="loop")
LOW = {"r": ((40, 34, 6), (42, 0, -8), (-66, -10, -6)),
       "m": ((46, 0, 0), (40, 0, 0), (-62, 0, 0)),
       "l": ((40, -34, -6), (42, 0, 8), (-66, 10, 6))}
for n, phase in (("r", 0.0), ("m", 0.33), ("l", 0.66)):
    a, b, h = LOW[n]
    channel.bake("neck_a_" + n, "rotation", lambda t, a=a: a, dt=0.5)
    channel.bake("neck_b_" + n, "rotation", lambda t, b=b, p=phase: (b[0] + 2 * wobble(t, 2.0, 1, p), b[1], b[2]),
                 dt=0.1)
    channel.bake("head_" + n, "rotation", lambda t, h=h, p=phase: (h[0], h[1] + 5 * wobble(t, 2.0, 1, p), h[2]),
                 dt=0.1)
    channel.bake("jaw_" + n, "rotation", lambda t, p=phase: (12 + 8 * wobble(t, 2.0, 2, p), 0, 0), dt=0.1)
tail_sway(channel, 1, 10)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, all_necks()),
    (0.65, merge(all_necks((-34, 0, 0), (-28, 0, 0), (-12, 0, 0), 46), {"body": (-14, 0, 0), "body@p": (0, 4, 0)})),
    (0.86, merge(all_necks((-40, 0, 0), (-32, 0, 0), (-16, 0, 0), 48), {"body": (-17, 0, 0), "body@p": (0, 5, 0)})),
    (1.0, merge(all_necks((30, 0, 0), (28, 0, 0), (-44, 0, 0), 22, 1.3), {"body": (9, 0, 0), "body@p": (0, -6, 0)})),
    (1.2, merge(all_necks((30, 0, 0), (28, 0, 0), (-44, 0, 0), 18, 0.0), {"body": (6, 0, 0)})),
    (1.5, all_necks()),
])
blast.cues.append({"at": 1.0, "name": "clang", "x": 0, "y": 0, "z": 3.0})

stunned = R.anim("stunned", 2.0, loop="loop")


def lolling(k):
    return merge(neck("r", (34, 26 + 6 * k, -6), (34, 0, -6), (-64, 0, -30), 16),
                 neck("m", (39, -8 * k, 0), (32, 0, 0), (-64, 0, 22 * k), 14),
                 neck("l", (34, -26 + 6 * k, 6), (34, 0, 6), (-64, 0, 30), 18),
                 {"body@p": (0, -6, 0), "body": (6, 0, 3 * k), "leg_fr": (-10, 0, 24), "leg_fl": (-10, 0, -24),
                  "leg_br": (10, 0, 24), "leg_bl": (10, 0, -24), "tail2": (0, 14 * k, 0)})


seq(stunned, [(0.0, lolling(1)), (0.5, lolling(0)), (1.0, lolling(-1)), (1.5, lolling(0)), (2.0, lolling(1))])

death = R.anim("death", 2.8, loop="hold")
legs_out = {"leg_fr": (-18, 0, 44), "leg_fl": (-18, 0, -44), "leg_br": (18, 0, 44), "leg_bl": (18, 0, -44),
            "leg_fr@p": (0, 5, 0), "leg_fl@p": (0, 5, 0), "leg_br@p": (0, 5, 0), "leg_bl@p": (0, 5, 0)}
fallen_r = neck("r", (30, 40, -8), (32, 0, -10), (-60, 0, -50), 18)
fallen_l = neck("l", (30, -40, 8), (32, 0, 10), (-60, 0, 50), 18)
fallen_m = neck("m", (36, 6, 0), (32, 0, 0), (-62, 0, 18), 14)
down = {"body@p": (0, -8, 0), "body": (4, 0, 6), "tail1": (-6, 14, 0), "tail2": (-4, 20, 0), "tail3": (0, 24, 0)}
seq(death, [
    (0.0, all_necks()),
    (0.4, merge(all_necks((-30, 0, 0), (-26, 0, 0), (-10, 0, 0), 48), {"body": (-12, 0, 0), "body@p": (0, 3, 0)})),
    (0.9, merge(all_necks((-10, 0, 0), (-8, 0, 0), (0, 0, 0), 30), fallen_l)),
    (1.4, merge(all_necks((-8, 0, 0), (-6, 0, 0), (0, 0, 0), 26), fallen_l, fallen_r, {"body@p": (0, -3, 0)})),
    (2.0, merge(fallen_l, fallen_r, fallen_m, down, legs_out)),
    (2.2, merge(fallen_l, fallen_r, fallen_m, down, legs_out, {"body@p": (0, -6, 0)})),
    (2.8, merge(fallen_l, fallen_r, fallen_m, down, legs_out)),
])
death.cues.append({"at": 2.0, "name": "clang", "x": 0, "y": 0.3, "z": 2.0})

hide(R, "breath_r", "breath_m", "breath_l")


def head_spots(anim="channel", t=0.0):
    """Where each head's face is, in blocks: (right, up, forward)."""
    a = [x for x in R.anims if x.name == anim][0]
    out = {}
    for n, s, x, length, low, high, level in NECKS:
        p = R.point("head_" + n, a, t, (x, HEAD_Y[n] + 1, -18))
        out[n] = (round(p[0] / 16, 2), round(p[1] / 16, 2), round(-p[2] / 16, 2))
    return out


SHOTS = {"spawn": [0.7, 1.3, 1.55, 1.85, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.35, 0.7],
         "bite": [0.58, 1.0, 1.36, 1.5, 2.0], "breath": [0.9, 1.3, 1.6, 2.0], "lash": [0.5, 0.9, 1.3, 1.7, 2.5],
         "roar_r": [0.45], "roar_m": [0.45], "roar_l": [0.45], "channel": [0, 1.0], "blast": [0.65, 1.0],
         "stunned": [0, 1.0], "death": [0.4, 0.9, 1.4, 2.0, 2.8]}

if __name__ == "__main__":
    print("heads", head_spots())
    finish(R, (8, 7, 2), SHOTS, (0, 34, -12), 62, yaw=42, pitch=20)
