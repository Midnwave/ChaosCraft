#!/usr/bin/env python3
"""The Gang Crawler: a chain gang grown into one long thing, segment after segment of riveted iron, every
pair of legs still wearing its leg irons (cc_gang_crawler). Front is -Z. About 7 blocks long. Times match
GangCrawler.java.
"""

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig, octa,  # noqa: E402
                                 seq, side_box, wave, SIDES)

R = new_rig("cc_gang_crawler")

PITCH = 13.0
COUNT = 8
MIDDLE = 4


def z_of(i):
    """Centre of segment i (1 at the front, COUNT at the back)."""
    return (i - 4.5) * PITCH + 4


def parent_of(i):
    if i == MIDDLE:
        return "turn"
    return "ring%d" % (i + 1 if i < MIDDLE else i - 1)


# segments hang off the middle one, so both ends can rear and whip
order = [4, 3, 2, 1, 5, 6, 7, 8]
for i in order:
    name = "ring%d" % i
    z = z_of(i)
    joint = z + PITCH / 2 if i < MIDDLE else z - PITCH / 2 if i > MIDDLE else z
    R.bone(name, (0, 11, joint), parent_of(i))
    big = 1.0 - abs(i - 3.5) * 0.045
    w, h = 10.5 * big, 6.4 * big
    R.box(name, (-w, 11 - h, z - 5.6), (w, 11 + h, z + 5.6), "iron_dark" if i % 2 else "iron")
    R.box(name, (-w - 0.8, 11 + h - 4, z - 2), (w + 0.8, 11 + h + 0.8, z + 2), "iron_band")
    R.box(name, (-w * 0.6, 11 + h, z - 4.4), (w * 0.6, 11 + h + 2.4, z + 4.4), "rust" if i % 3 == 0 else "iron_rivet")
    R.box(name, (-2, 11 + h + 2, z - 1.4), (2, 11 + h + 4.6, z + 1.4), "iron_dark", rot=("x", 22.5))
    R.box(name, (-w * 0.7, 11 - h - 1.2, z - 4), (w * 0.7, 11 - h, z + 4), "leather_dark")
    link(R, name, (0, 11, z + PITCH / 2), "z", "x" if i % 2 else "y", "rust", 8, 7, 2.2)
    for s, side in SIDES:
        side_box(R, name, s, w, w + 1, 9.6, 12.4, z - 1.6, z + 1.6, "ember")          # vents in its sides
        leg = "leg%d%s" % (i, side)
        R.bone(leg, (w * s, 10, z), name, rotation=(0, 0, 22.5 * s))
        side_box(R, leg, s, w - 1, w + 9, 8.6, 11.6, z - 1.7, z + 1.7, "iron_dark")
        shin = "shin%d%s" % (i, side)
        R.bone(shin, ((w + 8) * s, 10, z), leg, rotation=(0, 0, -22.5 * s))
        side_box(R, shin, s, w + 6.8, w + 9.8, -2.6, 11, z - 1.5, z + 1.5, "iron")
        # the leg iron: a band round the ankle, a short chain and a little ball
        side_box(R, shin, s, w + 5.6, w + 11, -1.4, 1.4, z - 2.8, z + 2.8, "iron_band")
        side_box(R, shin, s, w + 7, w + 9.6, -4.4, -2.4, z - 1.2, z + 1.2, "tooth")
        side_box(R, shin, s, w + 10.6, w + 12.4, -0.8, 0.8, z + 1, z + 3.6, "rust")
        side_box(R, shin, s, w + 10, w + 13, -2.6, 0.4, z + 3.2, z + 6, "black")

# ---------------------------------------------------------------- the head: a gaoler's helm with jaws
R.bone("head", (0, 12, z_of(1) - PITCH / 2), "ring1")
front = z_of(1) - PITCH / 2
R.box("head", (-11, 6, front - 13), (11, 20, front + 1), "iron_dark")
R.box("head", (-12, 17, front - 14), (12, 22, front - 4), "iron_band")          # brim
R.box("head", (-7, 20, front - 11), (7, 25, front), "iron")
R.box("head", (-1.5, 24, front - 10), (1.5, 31, front - 7), "rust")            # crest
R.box("head", (-9.4, 12.4, front - 13.6), (9.4, 15, front - 13), "black")      # visor slit
for s, side in SIDES:
    side_box(R, "head", s, 2.6, 7, 12.8, 14.6, front - 14.2, front - 13.4, "ember")
    feeler = "feeler_" + side
    R.bone(feeler, (7 * s, 22, front - 9), "head")
    for k in range(4):
        link(R, feeler, ((8 + k * 2) * s, 24 + k * 4.4, front - 10 - k * 2), "y", "x" if k % 2 else "z",
             "iron", 6, 4, 1.3)
    side_box(R, feeler, s, 12.6, 16.4, 39, 43, front - 18.6, front - 14.6, "brass")
    jaw = "jaw_" + side
    R.bone(jaw, (8 * s, 8, front - 10), "head")
    side_box(R, jaw, s, 7, 11.6, 5, 9.4, front - 20, front - 9, "iron")
    side_box(R, jaw, s, 4, 9, 5.4, 9, front - 24, front - 19, "iron_band")
    side_box(R, jaw, s, 1.4, 4.6, 6, 8.4, front - 25, front - 22, "tooth")
# tail: a last ball on its chain
tail_z = z_of(COUNT) + PITCH / 2
R.bone("tail", (0, 11, tail_z), "ring8")
link(R, "tail", (0, 11, tail_z + 4), "z", "x", "iron", 9, 6, 1.8)
link(R, "tail", (0, 11, tail_z + 10), "z", "y", "iron_dark", 9, 6, 1.8)
R.bone("ball", (0, 11, tail_z + 14), "tail")
octa(R, "ball", (0, 11, tail_z + 20), 8, 5.6, "iron_dark")
octa(R, "ball", (0, 11, tail_z + 20), 5.6, 7.8, "iron")
for dx, dz in ((9, 0), (-9, 0), (0, 9)):
    R.cbox("ball", (dx, 11, tail_z + 20 + dz), (3, 3, 3), "tooth")

hitbox_and_shadow(R, 36, 32, 20, 64)

# ---------------------------------------------------------------- animations
ALL = range(1, COUNT + 1)


def bend(front_yaw=0.0, back_yaw=0.0, rear=0.0, tail_up=0.0):
    """Curl both ends sideways and lift them: positive rear lifts the head end."""
    out = {}
    for i in (3, 2, 1):
        out["ring%d" % i] = (-rear, front_yaw, 0)
    out["head"] = (rear * 1.2, front_yaw * 0.6, 0)
    for i in (5, 6, 7, 8):
        out["ring%d" % i] = (tail_up, back_yaw, 0)
    out["tail"] = (tail_up, back_yaw, 0)
    return out


def jaws(open_):
    return {"jaw_r": (0, open_, 0), "jaw_l": (0, -open_, 0)}


def stance(spread):
    out = {}
    for i in ALL:
        for s, side in SIDES:
            out["leg%d%s" % (i, side)] = (0, 0, s * spread)
            out["shin%d%s" % (i, side)] = (0, 0, -s * spread * 0.6)
    return out


def ripple_legs(a, rate, amp, lift):
    for i in ALL:
        for s, side in SIDES:
            phase = i * 0.16 + (0 if s > 0 else 0.5)
            wave(a, "leg%d%s" % (i, side), (0, amp, lift), rate=rate, phase=phase, base=(0, 0, 0))
            wave(a, "shin%d%s" % (i, side), (0, 0, -lift * 0.7), rate=rate, phase=phase + 0.2)


idle = R.anim("idle", 2.4, loop="loop", override=False)
for i in ALL:
    bob(idle, "ring%d" % i, 0.5, phase=i * 0.11)
    if i != MIDDLE:
        wave(idle, "ring%d" % i, (0, 3.4, 0), rate=1, phase=i * 0.13)
wave(idle, "feeler_r", (8, 0, 9), rate=2)
wave(idle, "feeler_l", (8, 0, 9), rate=2, phase=0.4)
wave(idle, "jaw_r", (0, 8, 0), rate=1, base=(0, 8, 0))
wave(idle, "jaw_l", (0, -8, 0), rate=1, base=(0, -8, 0))
wave(idle, "tail", (0, 14, 0), rate=1, phase=0.3)

walk = R.anim("walk", 0.8, loop="loop", override=False)
ripple_legs(walk, 1, 20, 14)
for i in ALL:
    if i != MIDDLE:
        wave(walk, "ring%d" % i, (0, 9, 0), rate=1, phase=i * 0.19)
wave(walk, "head", (0, 8, 0), rate=1, phase=0.05)
wave(walk, "tail", (0, 18, 0), rate=1, phase=0.8)

spawn = R.anim("spawn", 2.4)
coiled = merge(bend(front_yaw=44, back_yaw=-44), stance(30), jaws(0), {"turn@p": (0, -24, 0)})
seq(spawn, [
    (0.0, coiled),
    (0.6, merge(coiled, {"turn@p": (0, -8, 0), "turn": (0, 60, 0)})),
    (1.2, merge(bend(front_yaw=20, back_yaw=-18, rear=20), stance(-8), jaws(34), {"turn": (0, 210, 0)})),
    (1.6, merge(bend(rear=24), jaws(40), {"turn": (0, 360, 0), "head": (20, 0, 0)})),
    (1.9, merge(bend(rear=-4), jaws(0), {"turn": (0, 360, 0)})),
    (2.4, {"turn": (0, 360, 0)}),
])

rush = R.anim("rush", 2.8)
coil_up = merge(bend(front_yaw=26, back_yaw=-30, rear=10), stance(18), jaws(36), {"turn@p": (0, -3, 8)})
frames = [(0.0, {}), (0.6, coil_up), (1.1, merge(coil_up, {"turn@p": (0, -4, 12)}))]
for k in range(11):
    t = 1.2 + k * 0.1
    j = 1 if k % 2 else -1
    pose = merge(bend(front_yaw=7 * j, back_yaw=-9 * j, rear=-4), jaws(10 if k % 2 else 34))
    for i in ALL:
        for s, side in SIDES:
            a = 34 if (i + k + (0 if s > 0 else 1)) % 2 == 0 else -34
            pose["leg%d%s" % (i, side)] = (0, a, 0)
    frames.append((t, pose))
frames += [(2.4, merge(bend(front_yaw=-10, back_yaw=8), jaws(12))), (2.8, {})]
seq(rush, frames)

coil = R.anim("coil", 3.8)
reared = merge(bend(front_yaw=10, back_yaw=-36, rear=26), jaws(40), stance(6), {"head": (26, 0, 0)})
slam = merge(bend(front_yaw=34, back_yaw=-40, rear=-8), jaws(0), stance(24), {"turn@p": (0, -4, 0)})
tight = merge(bend(front_yaw=44, back_yaw=-44, rear=2), jaws(16), stance(34), {"turn@p": (0, -3, 0)})
seq(coil, [(0.0, {}), (0.7, reared), (1.3, merge(reared, {"ring1": (-32, 14, 0)})), (1.5, slam), (1.9, slam),
           (2.3, merge(bend(front_yaw=18, back_yaw=-22, rear=12), jaws(30))), (2.5, tight), (3.0, tight), (3.8, {})])

comb = R.anim("comb", 2.8)
gathered = merge(stance(-26), bend(rear=8), jaws(30), {"turn@p": (0, 5, 0)})
stab = merge(stance(36), bend(rear=-3), jaws(0), {"turn@p": (0, -6, 0)})
seq(comb, [(0.0, {}), (0.7, gathered), (1.15, merge(gathered, stance(-32))), (1.3, stab), (1.7, stab),
           (2.1, merge(stance(10), jaws(12))), (2.8, {})])

whip = R.anim("whip", 3.1)
cock_l = merge(bend(front_yaw=14, back_yaw=44, rear=4, tail_up=10), jaws(24), {"tail": (16, 40, 0)})
struck_l = merge(bend(front_yaw=-10, back_yaw=-40, rear=0, tail_up=-4), jaws(0), {"tail": (-8, -44, 0)})
seq(whip, [(0.0, {}), (0.7, cock_l), (1.05, merge(cock_l, {"tail": (26, 46, 0)})), (1.2, struck_l), (1.45, struck_l),
           (1.85, merge(bend(back_yaw=-44, rear=4, tail_up=12), {"tail": (20, -46, 0)})),
           (2.2, merge(bend(front_yaw=10, back_yaw=40, tail_up=-4), {"tail": (-8, 44, 0)})), (2.6, cock_l), (3.1, {})])

channel = R.anim("channel", 1.2, loop="loop")
frames = []
for k in range(13):
    j = math = 1 if k % 2 else -1
    s = [0, 1, 1.7, 2, 1.7, 1, 0, -1, -1.7, -2, -1.7, -1, 0][k]
    frames.append((k * 0.1, merge(bend(front_yaw=12 * s, back_yaw=-12 * s, rear=20), jaws(26 + 14 * j),
                                  {"head": (22 + 8 * j, 6 * s, 0), "tail": (16, 20 * s, 0)})))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [
    (0.0, merge(bend(rear=20), jaws(30))),
    (0.7, merge(bend(front_yaw=44, back_yaw=-44), stance(36), jaws(0), {"turn@p": (0, -6, 0)})),
    (1.0, merge(bend(rear=34, tail_up=26), stance(-30), jaws(44), {"turn@p": (0, 12, 0), "head": (30, 0, 0)})),
    (1.5, {}),
])

stunned = R.anim("stunned", 1.6, loop="loop")
limp = merge(bend(front_yaw=18, back_yaw=-10, rear=-5), stance(34), jaws(30), {"turn@p": (0, -5, 0), "head": (6, 0, 16)})
seq(stunned, [(0.0, limp), (0.4, merge(limp, {"head": (6, 14, 8), "feeler_r": (30, 0, -20)})),
              (0.8, merge(limp, {"head": (6, 0, -16)})),
              (1.2, merge(limp, {"head": (6, -14, 8), "feeler_l": (30, 0, 20)})), (1.6, limp)])

death = R.anim("death", 2.2, loop="hold")
curled = merge(bend(front_yaw=44, back_yaw=-44, rear=0), stance(48), jaws(36))
flat = merge(bend(front_yaw=30, back_yaw=-20), stance(44), jaws(20), {"turn@p": (0, -6, 0)})
seq(death, [
    (0.0, {}),
    (0.4, merge(bend(rear=40, tail_up=30), stance(-28), jaws(46), {"head": (34, 0, 0)})),
    (0.9, merge(bend(front_yaw=-36, back_yaw=36, rear=12), jaws(40))),
    (1.4, curled),
    (1.8, merge(curled, {"turn": (0, 0, 24), "turn@p": (0, -4, 0)})),
    (2.2, merge(flat, {"turn": (0, 0, 28), "turn@p": (0, -6, 0)})),
])

SHOTS = {"spawn": [0, 0.6, 1.2, 2.4], "idle": [0, 0.6, 1.2], "walk": [0, 0.2, 0.4], "rush": [0.6, 1.3, 1.4, 2.4],
         "coil": [0.7, 1.5, 2.5, 3.0], "comb": [0.7, 1.15, 1.3], "whip": [0.7, 1.2, 1.85, 2.2],
         "channel": [0, 0.3, 0.9], "blast": [0.7, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.4, 1.4, 2.2]}
KEYS = [("walk", 0.2), ("rush", 0.6), ("coil", 1.3), ("coil", 2.5), ("comb", 1.3), ("whip", 1.05),
        ("channel", 0.3), ("blast", 1.0), ("stunned", 0.0), ("spawn", 1.2), ("death", 0.4), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (10, 4, 1.5), SHOTS, KEYS, (0, 14, 0), 76)
