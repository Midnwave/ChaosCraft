#!/usr/bin/env python3
"""The Oubliette Rat King: five gaol rats whose chain tails have knotted into one, with their crowned
king sat on the knot (cc_rat_king). Front is -Z. About 3 blocks tall and 5 across. Times match RatKing.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig, octa,  # noqa: E402
                                 seq, side_box, wave, SIDES)

R = new_rig("cc_rat_king")

# ---------------------------------------------------------------- the knot: a ball of fouled chain
R.bone("knot", (0, 8, 0), "turn")
octa(R, "knot", (0, 8, 0), 9, 6, "iron_dark")
octa(R, "knot", (0, 14, 0), 7, 2.4, "rust")
for i, (x, y, z, ax, fl) in enumerate(((-8, 12, -4, "z", "y"), (8, 10, 3, "z", "x"), (2, 15, -6, "x", "y"),
                                       (-4, 7, 9, "x", "z"), (6, 14, 6, "y", "x"), (-9, 6, 4, "y", "z"),
                                       (9, 7, -6, "x", "z"), (-2, 3, -9, "x", "y"))):
    link(R, "knot", (x, y, z), ax, fl, "iron" if i % 2 else "iron_rivet", 9, 6.4, 2.2)
R.box("knot", (-3, 9, -11), (3, 15, -8.5), "brass")                          # the padlock that holds it all
R.box("knot", (-1, 10.5, -11.6), (1, 13, -10.8), "black")

# ---------------------------------------------------------------- the king, sat upright on top
R.bone("king", (0, 17, 1), "knot")
R.box("king", (-8, 16, -3), (8, 30, 10), "fur_dark")                         # haunches and belly
R.box("king", (-6.5, 17, -5), (6.5, 27, -3), "fur")
R.box("king", (-7, 29, -4), (7, 37, 7), "fur_dark")                          # chest
R.box("king", (-5, 28, -5.5), (5, 35, -4), "fur_grey")
for s, side in SIDES:
    side_box(R, "king", s, 7.5, 12, 16, 25, -1, 9, "fur_dark")               # thighs
    side_box(R, "king", s, 8, 12, 14.5, 17, -7, 3, "pink")                   # feet
    side_box(R, "king", s, 8.4, 9.6, 14.5, 16, -9.5, -7, "tooth")
    side_box(R, "king", s, 10.4, 11.6, 14.5, 16, -9.5, -7, "tooth")
    out = 3.5 if side == "r" else 0                                          # the key arm is held wide
    R.bone("arm_" + side, (6.5 * s, 34, -1), "king")
    side_box(R, "arm_" + side, s, 6.5, 10.5 + out / 2, 26, 36, -4, 2, "fur_grey")
    side_box(R, "arm_" + side, s, 5.5 + out, 9.5 + out, 24, 28, -10, -3, "fur_dark")
    side_box(R, "arm_" + side, s, 5 + out, 8.5 + out, 23.5, 26.5, -13, -10, "pink")
# the great key in its right paw
R.cbox("arm_r", (11, 28, -12), (1.8, 20, 1.8), "gold")
R.cbox("arm_r", (11, 39.5, -12), (7, 1.8, 1.8), "gold")
R.cbox("arm_r", (8.4, 41.6, -12), (1.8, 3.4, 1.8), "gold")
R.cbox("arm_r", (13.6, 41.6, -12), (1.8, 3.4, 1.8), "gold")
R.cbox("arm_r", (11, 43.4, -12), (7, 1.8, 1.8), "gold")
R.cbox("arm_r", (13.5, 19.5, -12), (3.4, 2, 1.8), "brass")
R.cbox("arm_r", (13.1, 23, -12), (2.6, 1.6, 1.8), "brass")

R.bone("king_head", (0, 37, -1), "king")
R.box("king_head", (-6.5, 35, -9), (6.5, 46, 3), "fur_grey")
R.box("king_head", (-4, 35.5, -15), (4, 41.5, -9), "fur_grey")               # snout
R.box("king_head", (-2, 39.5, -17), (2, 42, -15), "pink")
for s, side in SIDES:
    side_box(R, "king_head", s, 2.6, 5.4, 41.5, 44, -9.8, -9, "blood")       # eyes
    side_box(R, "king_head", s, 2.4, 5.8, 44, 45.2, -10.2, -9, "fur_dark")   # brow
    side_box(R, "king_head", s, 0.3, 1.9, 33, 35.8, -14.6, -13.2, "tooth")   # incisors
    R.bone("ear_" + side, (5.5 * s, 45, -1), "king_head")
    side_box(R, "ear_" + side, s, 4.5, 11, 45, 52, -2, 0, "fur_dark", rot=("z", -22.5 * s))
    side_box(R, "ear_" + side, s, 5.6, 9.8, 46, 50.8, -2.6, -2, "pink", rot=("z", -22.5 * s))
    for k, z in enumerate((-13.5, -11.5)):
        side_box(R, "king_head", s, 4, 11, 37.5 + k * 1.6, 38 + k * 1.6, z, z + 0.5, "bone")   # whiskers
R.box("king_head", (-4.5, 33.6, -13), (4.5, 35.2, -5), "fur")                # jaw
# a crown of old keys on an iron band
R.box("king_head", (-6.8, 45.4, -7), (6.8, 47.4, 2), "iron_band")
for x, z, h in ((-5.6, -6, 5), (0, -6.4, 7), (5.6, -6, 5), (-5.6, 1, 4), (5.6, 1, 4)):
    R.cbox("king_head", (x, 47.4 + h / 2, z), (1.3, h, 1.3), "gold")
    R.cbox("king_head", (x, 47.4 + h + 1, z), (3.4, 2.2, 1.3), "gold")
    R.cbox("king_head", (x, 47.4 + h + 1, z), (1.2, 0.9, 1.6), "black")
R.cbox("king_head", (0, 46.4, -7.4), (2.6, 2.6, 1), "blood")

# ---------------------------------------------------------------- five gaol rats, tails in the knot
ANGLES = (36, 108, 180, 252, 324)
for i, angle in enumerate(ANGLES):
    rat, body, head = "rat%d" % i, "ratbody%d" % i, "rathead%d" % i
    coat = ("fur", "fur_grey", "fur_dark", "fur", "fur_grey")[i]
    R.bone(rat, (0, 6, 0), "turn", rotation=(0, angle, 0))
    previous = rat
    for k, (y, z) in enumerate(((7, -11), (5.5, -16), (4.5, -21))):
        name = "rtail%d_%d" % (i, k)
        R.bone(name, (0, y, z + 2.6), previous)
        link(R, name, (0, y, z), "z", "y" if k % 2 == 0 else "x", "iron" if k % 2 == 0 else "iron_dark", 7.4, 4.6, 1.6)
        previous = name
    R.bone(body, (0, 8, -29), rat)
    R.box(body, (-5.5, 3, -35), (5.5, 13, -23), coat)
    R.box(body, (-6, 4, -30), (6, 14, -24), coat)                             # hump of the hips
    R.box(body, (-4.5, 2.4, -34), (4.5, 4, -25), "fur")
    R.box(body, (-6.4, 8, -28.6), (6.4, 10.4, -26.4), "iron_band")            # collar strap round the hips
    for s, side in SIDES:
        for part, z, hip in (("hind", -26, 7), ("fore", -34, 6)):
            leg = "%s%d%s" % (part, i, side)
            R.bone(leg, (4.8 * s, hip, z), body)
            side_box(R, leg, s, 3.6, 6.8, 1.2, hip + 1, z - 2, z + 2, "fur_dark")
            side_box(R, leg, s, 3.6, 7.2, 0, 1.4, z - 4.6, z + 1.6, "pink")
    R.bone(head, (0, 10, -34.5), body)
    R.box(head, (-4.5, 6, -42), (4.5, 14, -34), coat)
    R.box(head, (-2.6, 6.4, -47), (2.6, 11, -42), coat)
    R.box(head, (-1.3, 9.4, -48.4), (1.3, 11.2, -46.8), "pink")
    R.box(head, (-1.6, 4.4, -46), (-0.3, 6.4, -44.8), "tooth")
    R.box(head, (0.3, 4.4, -46), (1.6, 6.4, -44.8), "tooth")
    for s, side in SIDES:
        side_box(R, head, s, 2, 4.2, 10.6, 12.6, -42.6, -42, "blood")
        side_box(R, head, s, 2.6, 7.4, 12.6, 17.4, -37, -35.6, "pink", rot=("z", -22.5 * s))
        side_box(R, head, s, 2, 8, 12, 18.2, -35.6, -34.8, "fur_dark", rot=("z", -22.5 * s))
        side_box(R, head, s, 2.6, 7.6, 8.2, 8.7, -46, -45.5, "bone")

hitbox_and_shadow(R, 30, 46, 34, 56)

# ---------------------------------------------------------------- animations
ALL = range(5)


def rats(**parts):
    """The same pose on every rat: body=, head=, fore=, hind=, tail= (tail turns the first link)."""
    out = {}
    for i in ALL:
        for key, value in parts.items():
            name, _, channel = key.partition("__")
            suffix = "@" + channel if channel else ""
            if name in ("body", "head"):
                out["rat%s%d%s" % (name, i, suffix)] = value
            elif name == "tail":
                out["rtail%d_0%s" % (i, suffix)] = value
            else:
                out["%s%dr%s" % (name, i, suffix)] = value
                out["%s%dl%s" % (name, i, suffix)] = value
    return out


idle = R.anim("idle", 2.4, loop="loop", override=False)
bob(idle, "king", 0.8)
wave(idle, "king_head", (3, 8, 0), rate=1, phase=0.2)
wave(idle, "ear_r", (0, 0, 8), rate=2)
wave(idle, "ear_l", (0, 0, 8), rate=2, phase=0.5)
wave(idle, "arm_l", (6, 0, 0), rate=1, phase=0.4)
for i in ALL:
    wave(idle, "rathead%d" % i, (8, 12, 0), rate=1, phase=i * 0.2)
    bob(idle, "ratbody%d" % i, 0.7, rate=2, phase=i * 0.3)
    wave(idle, "rtail%d_1" % i, (0, 9, 0), rate=1, phase=i * 0.2)

walk = R.anim("walk", 0.8, loop="loop", override=False)
bob(walk, "king", 1.4, rate=2)
wave(walk, "knot", (3, 0, 4), rate=1)
for i in ALL:
    phase = i * 0.17
    wave(walk, "ratbody%d" % i, (0, 6, 0), rate=1, phase=phase)
    bob(walk, "ratbody%d" % i, 1.2, rate=2, phase=phase)
    wave(walk, "rathead%d" % i, (6, 0, 0), rate=2, phase=phase)
    for k, (leg, side, shift) in enumerate((("fore", "r", 0.0), ("fore", "l", 0.5), ("hind", "r", 0.5),
                                            ("hind", "l", 0.0))):
        wave(walk, "%s%d%s" % (leg, i, side), (30, 0, 0), rate=1, phase=phase + shift)

spawn = R.anim("spawn", 2.4)
seq(spawn, [
    (0.0, merge(rats(body__p=(0, 0, 16), head=(30, 0, 0)), {"knot@p": (0, -6, 0), "king@p": (0, -22, 0),
                                                            "king@s": 0.3})),
    (0.7, merge(rats(body__p=(0, 0, 12), head=(10, 0, 0)), {"knot@p": (0, 2, 0), "king@p": (0, -18, 0),
                                                            "king@s": 0.5})),
    (1.3, merge(rats(body__p=(0, 1, -4), head=(-24, 0, 0), fore=(-30, 0, 0)),
                {"king@p": (0, 3, 0), "king_head": (-24, 0, 0), "arm_r": (-70, 0, -20), "arm_l": (-50, 0, 30)})),
    (1.7, merge(rats(body__p=(0, 0, 0), head=(14, 0, 0)), {"king": (6, 0, 0), "king_head": (10, 0, 0),
                                                           "arm_r": (-20, 0, 0)})),
    (2.4, {}),
])

scurry = R.anim("scurry", 2.6)
crouch = merge(rats(head=(16, 0, 0), body=(-10, 0, 0), tail=(-14, 0, 0)),
               {"knot@p": (0, -2, 0), "king": (-16, 0, 0), "king_head": (-10, 0, 0), "arm_r": (30, 0, -14),
                "arm_l": (30, 0, 14)})
frames = [(0.0, {}), (0.5, crouch), (1.1, merge(crouch, {"king": (-22, 0, 0)}))]
for k in range(8):
    t = 1.2 + k * 0.1
    a = 38 if k % 2 == 0 else -38
    frames.append((t, merge(rats(head=(-8, 0, 0), fore=(a, 0, 0), hind=(-a, 0, 0), body__p=(0, 3 if k % 2 else 0, 0)),
                            {"king": (26, 0, 0), "knot": (12, 0, 0), "knot@p": (0, 3, 0), "arm_r": (-80, 0, -10),
                             "ear_r": (-30, 0, 0), "ear_l": (-30, 0, 0)})))
frames += [(2.15, merge(rats(head=(20, 0, 0)), {"king": (-10, 0, 0), "knot": (-6, 0, 0)})), (2.6, {})]
seq(scurry, frames)

lash = R.anim("lash", 3.0)
low = merge(rats(body=(-8, 0, 0), head=(12, 0, 0), tail=(0, 0, 0), body__p=(0, -1, -3)),
            {"knot@p": (0, -2, 0), "arm_r": (-60, 0, -40), "arm_l": (-40, 0, 40), "king_head": (8, 0, 0)})
seq(lash, [
    (0.0, {}),
    (0.6, merge(low, {"turn": (0, 34, 0), "king": (-10, 16, 0)})),
    (1.1, merge(low, {"turn": (0, 46, 0), "king": (-14, 24, 0)})),
    (1.2, merge(low, {"turn": (0, 0, 0), "king": (4, -12, 0)})),
    (1.6, merge(low, {"turn": (0, -32, 0), "king": (4, -16, 0)})),
    (2.0, merge(low, {"turn": (0, -64, 0), "king": (4, -16, 0)})),
    (2.4, merge(low, {"turn": (0, -96, 0), "king": (4, -16, 0)})),
    (2.8, merge(low, {"turn": (0, -128, 0), "king": (2, -10, 0)})),
    (3.0, {"turn": (0, -360, 0)}),
], interp="linear")

swarm = R.anim("swarm", 2.8)
rear = merge(rats(body=(34, 0, 0), head=(-20, 0, 0), fore=(-60, 0, 0), body__p=(0, 5, 3)),
             {"king": (-14, 0, 0), "arm_r": (-130, 0, -30), "arm_l": (-130, 0, 30), "king_head": (-22, 0, 0),
              "knot@p": (0, 2, 0)})
fling = merge(rats(body=(-18, 0, 0), head=(14, 0, 0), fore=(-40, 0, 0), hind=(40, 0, 0), body__p=(0, 4, -11)),
              {"king": (20, 0, 0), "arm_r": (-40, 0, -10), "arm_l": (-40, 0, 10), "king_head": (14, 0, 0)})
seq(swarm, [(0.0, {}), (0.7, rear), (1.1, merge(rear, {"king@p": (0, 2, 0)})), (1.3, fling), (1.7, fling),
            (2.8, {})])

gnaw = R.anim("gnaw", 2.8)
coil = merge(rats(body__p=(0, 0, 9), head=(20, 0, 0), body=(-6, 0, 0)), {"knot@p": (0, 4, 0), "king": (-20, 0, 0),
             "arm_r": (-150, 0, 0), "arm_l": (-120, 0, 20)})
wide = merge(rats(body__p=(0, 0, -13), head=(-26, 0, 0), fore=(-30, 0, 0), hind=(24, 0, 0)),
             {"knot@p": (0, -2, 0), "king": (24, 0, 0), "arm_r": (-30, 0, 0), "arm_l": (-40, 0, 20),
              "king_head": (20, 0, 0)})
shut = merge(rats(body__p=(0, 0, 7), head=(34, 0, 0), body=(-14, 0, 0)), {"knot@p": (0, -3, 0), "king": (10, 0, 0),
             "king_head": (24, 0, 0), "arm_r": (-10, 0, 0)})
seq(gnaw, [(0.0, {}), (0.5, coil), (0.95, merge(coil, {"knot@p": (0, 6, 0)})), (1.1, shut), (1.4, shut),
           (1.7, merge(coil, {"knot@p": (0, 3, 0)})), (1.9, wide), (2.2, wide), (2.8, {})])

channel = R.anim("channel", 0.8, loop="loop")
frames = []
for k in range(9):
    j = 1 if k % 2 else -1
    frames.append((k * 0.1, merge(rats(body=(20, 0, 0), head=(-28 + 8 * j, 6 * j, 0), body__p=(0, 3, 2)),
                                  {"king": (-12, 0, 3 * j), "king_head": (-26, 0, -4 * j),
                                   "arm_r": (-150, 0, -12 + 6 * j), "arm_l": (-140, 0, 16), "knot@p": (0, 1 + j, 0),
                                   "ear_r": (0, 0, 14 * j), "ear_l": (0, 0, 14 * j)})))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, merge(rats(body=(20, 0, 0), head=(-28, 0, 0)), {"arm_r": (-150, 0, 0), "arm_l": (-140, 0, 0)})),
    (0.7, merge(rats(body__p=(0, 0, 10), head=(20, 0, 0)), {"knot@p": (0, 6, 0), "king": (-22, 0, 0),
                                                            "arm_r": (-170, 0, -10), "arm_l": (-170, 0, 10)})),
    (1.0, merge(rats(body__p=(0, 6, -16), head=(-36, 0, 0), fore=(-50, 0, 0), hind=(50, 0, 0)),
                {"knot@p": (0, -4, 0), "knot@s": 1.25, "king": (18, 0, 0), "king_head": (-30, 0, 0),
                 "arm_r": (-30, 0, -60), "arm_l": (-30, 0, 60)})),
    (1.5, {}),
])

stunned = R.anim("stunned", 1.6, loop="loop")
flat = merge(rats(body__p=(0, -2, -4), head=(34, 0, 0), fore=(-50, 0, 0), hind=(50, 0, 0)),
             {"king": (30, 0, 10), "king_head": (24, 0, 22), "arm_r": (20, 0, -30), "arm_l": (10, 0, 20),
              "ear_r": (30, 0, 0), "ear_l": (30, 0, 0), "knot@p": (0, -3, 0)})
seq(stunned, [(0.0, flat), (0.4, merge(flat, {"king": (30, 14, -2), "king_head": (26, 16, 6)})),
              (0.8, merge(flat, {"king": (32, 0, -10), "king_head": (24, 0, -22)})),
              (1.2, merge(flat, {"king": (30, -14, 0), "king_head": (26, -16, 6)})), (1.6, flat)])

death = R.anim("death", 2.2, loop="hold")
up = {}
for i in ALL:
    up["ratbody%d" % i] = (0, 0, 180 if i % 2 else -180)
    up["ratbody%d@p" % i] = (0, -1, -10)
    up["rathead%d" % i] = (-20, 24 if i % 2 else -24, 0)
    for leg in ("fore", "hind"):
        up["%s%dr" % (leg, i)] = (-30 if leg == "fore" else 30, 0, 30)
        up["%s%dl" % (leg, i)] = (-30 if leg == "fore" else 30, 0, -30)
seq(death, [
    (0.0, {}),
    (0.4, merge(rats(body=(30, 0, 0), head=(-36, 0, 0), body__p=(0, 7, 0)), {"knot@p": (0, 6, 0),
                "king": (-26, 0, 0), "king_head": (-34, 0, 0), "arm_r": (-160, 0, -30), "arm_l": (-160, 0, 30)})),
    (1.1, merge(up, {"knot@p": (0, -5, 0), "king": (40, 0, 20), "king@p": (0, -6, -6), "arm_r": (30, 0, -60)})),
    (2.2, merge(up, {"knot@p": (0, -5, 0), "knot@s": 0.9, "king": (68, 0, 30), "king@p": (0, 1, -9),
                     "king_head": (10, 0, 30), "arm_r": (40, 0, -70), "arm_l": (30, 0, 60)})),
])

SHOTS = {"spawn": [0, 0.7, 1.3, 2.4], "idle": [0, 0.6, 1.2], "walk": [0, 0.2, 0.4], "scurry": [0.5, 1.1, 1.3, 2.15],
         "lash": [0.6, 1.2, 2.0, 2.8], "swarm": [0.7, 1.3, 1.7], "gnaw": [0.95, 1.1, 1.9],
         "channel": [0, 0.1, 0.2], "blast": [0.7, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.4, 1.1, 2.2]}
KEYS = [("scurry", 1.3), ("lash", 1.6), ("swarm", 0.9), ("swarm", 1.4), ("gnaw", 1.2), ("gnaw", 2.0),
        ("channel", 0.2), ("blast", 1.0), ("stunned", 0.0), ("spawn", 1.3), ("death", 1.1), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (6, 5, 1.5), SHOTS, KEYS, (0, 24, -2), 48)
