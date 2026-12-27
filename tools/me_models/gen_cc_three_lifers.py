#!/usr/bin/env python3
"""The Three Lifers: a squat one, a tall one and a one-eyed one, shackled waist to waist with a ball on
each of their ankles and a lock on each chest (cc_three_lifers). Front is -Z. About 2.8 blocks tall and
6 wide. Times match ThreeLifers.java.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_cc_fiend_common import (bob, end, hitbox_and_shadow, link, merge, new_rig, octa,  # noqa: E402
                                 run, seq, side_box, wave, SIDES)

R = new_rig("cc_three_lifers")

# name, x, half width, leg height, torso height, head half width, lock
FOLK = (("fat", -36, 9.5, 11, 14, 5.6, "red_iron"),
        ("tall", 0, 6.5, 18, 17, 4.8, "lamp"),
        ("one", 36, 7.8, 15, 15, 5.2, "magnet"))
HIP = {}
CHAIN_Y = {}

for n, x, w, legs_, body, head_, lock in FOLK:
    hip, neck = legs_, legs_ + body
    HIP[n], CHAIN_Y[n] = hip, hip + 3
    R.bone(n, (x, hip, 0), "turn")
    torso = n + "_torso"
    R.bone(torso, (x, hip, 0), n)
    R.box(torso, (x - w, hip, -4.6), (x + w, neck, 4.6), "stripes")
    R.box(torso, (x - w - 0.8, hip + 0.6, -5.4), (x + w + 0.8, hip + 5, 5.4), "iron_band")
    R.box(torso, (x - w * 0.8, neck - 1, -5), (x + w * 0.8, neck + 1, 5), "rag")
    # the lock on the chest
    R.box(torso, (x - 3.6, hip + 6, -7), (x + 3.6, hip + 12, -4.6), lock)
    R.box(torso, (x - 0.9, hip + 7.4, -7.6), (x + 0.9, hip + 10, -7), "black")
    R.box(torso, (x - 2.6, hip + 12, -6.4), (x - 1.2, hip + 14.6, -5), "iron")
    R.box(torso, (x + 1.2, hip + 12, -6.4), (x + 2.6, hip + 14.6, -5), "iron")
    R.box(torso, (x - 2.6, hip + 14, -6.4), (x + 2.6, hip + 15.4, -5), "iron")

    head = n + "_head"
    R.bone(head, (x, neck, 0), torso)
    h = head_
    R.box(head, (x - h, neck + 0.6, -h), (x + h, neck + h * 2, h), "pink")
    R.box(head, (x - h - 0.4, neck + h * 2 - 2, -h - 0.4), (x + h + 0.4, neck + h * 2 + 2, h + 0.4), "stripes")
    R.box(head, (x - h * 0.7, neck + h * 2 + 2, -h * 0.7), (x + h * 0.7, neck + h * 2 + 3.6, h * 0.7), "stripes")
    for s in (-1, 1):
        R.box(head, (x + s * 2.4 - 1.1, neck + h * 1.05, -h - 0.5), (x + s * 2.4 + 1.1, neck + h * 1.05 + 2, -h), "black")
        R.box(head, (x + s * 2.4 - 1.4, neck + h * 1.05 + 2.4, -h - 0.7), (x + s * 2.4 + 1.4, neck + h * 1.05 + 3.4, -h),
              "fur_dark")
    R.box(head, (x - 2.6, neck + 1.6, -h - 0.4), (x + 2.6, neck + 3.4, -h), "black")
    R.box(head, (x - 2, neck + 3, -h - 0.6), (x - 0.8, neck + 3.8, -h - 0.2), "tooth")
    if n == "fat":
        R.box(head, (x - h - 0.3, neck + 0.2, -h - 0.8), (x + h + 0.3, neck + 2, -1), "fur_dark")
    if n == "tall":
        R.box(head, (x - 1, neck + h * 0.6, -h - 2), (x + 1, neck + h * 1.1, -h), "pink")
    if n == "one":
        R.box(head, (x + 0.8, neck + h * 0.9, -h - 0.9), (x + 4.2, neck + h * 1.55, -h - 0.4), "leather_dark")
        R.box(head, (x - 2, neck - 2.6, -h - 0.6), (x + 2, neck + 1.6, -h + 1.4), "fur_grey")

    for s, side in SIDES:
        arm = "%s_arm%s" % (n, side.upper())
        sx = x + s * (w + 2.2)
        R.bone(arm, (sx, neck - 1.6, 0), torso)
        R.box(arm, (sx - 2.4, neck - 9, -2.8), (sx + 2.4, neck, 2.8), "stripes")
        R.box(arm, (sx - 1.9, neck - 16, -2.3), (sx + 1.9, neck - 9, 2.3), "pink")
        R.box(arm, (sx - 2.6, neck - 15, -3), (sx + 2.6, neck - 12, 3), "iron_rivet")
        R.box(arm, (sx - 2.3, neck - 20, -2.6), (sx + 2.3, neck - 16, 2.6), "pink")
        leg = "%s_leg%s" % (n, side.upper())
        lx = x + s * w * 0.52
        R.bone(leg, (lx, hip, 0), n)
        R.box(leg, (lx - 3, 2.4, -3), (lx + 3, hip, 3), "stripes")
        R.box(leg, (lx - 3.5, 3.4, -3.5), (lx + 3.5, 6, 3.5), "iron_band")
        R.box(leg, (lx - 3.2, 0, -5.4), (lx + 3.2, 2.8, 3.4), "leather_dark")
    ball = n + "_ball"
    R.bone(ball, (x, 5, 16), n)
    octa(R, ball, (x, 5.4, 17), 5.6, 5.4, "iron_dark")
    octa(R, ball, (x, 5.4, 17), 6.4, 1.4, "rust")
    octa(R, ball, (x, 11.4, 17), 2, 1.2, "iron")
    link(R, ball, (x + w * 0.3, 3, 6), "z", "x", "rust", 7, 4.4, 1.6)
    link(R, ball, (x + w * 0.2, 3, 10.4), "z", "y", "iron_dark", 6, 4.4, 1.6)

# the chain from waist to waist; each pivots at the outer one and stretches to the middle
R.bone("chain_a", (-27, 18, 0), "turn")
run(R, "chain_a", (-26, 18, 0), "x", 5, ("iron", "iron_dark"), 6.6, 5, 1.6, step=4.6)
R.bone("chain_c", (28, 20, 0), "turn")
run(R, "chain_c", (26, 20, 0), "-x", 5, ("iron", "iron_dark"), 6.6, 5, 1.6, step=4.6)

hitbox_and_shadow(R, 72, 46, 34, 84)


# ---------------------------------------------------------------- animations
def all3(fn):
    out = {}
    for i, (n, x, w, *_r) in enumerate(FOLK):
        out.update(fn(n, i, x))
    return out


def one(n, lean=0, nod=0, turn_=0, al=(0, 0, 0), ar=(0, 0, 0), ll=(0, 0, 0), lr=(0, 0, 0), up=0, ball=None,
        sway=0):
    out = {n + "@p": (0, up, 0), n + "_torso": (lean, turn_, sway), n + "_head": (nod, -turn_ * 0.5, -sway),
           n + "_armL": al, n + "_armR": ar, n + "_legL": ll, n + "_legR": lr}
    if ball is not None:
        out[n + "_ball@s"] = ball
    return out


def every(**kw):
    return all3(lambda n, i, x: one(n, **kw))


def arms(out_=0, fwd=0):
    """Both arms swung forward (positive lifts them in front) and out from the sides."""
    return {"al": (-fwd, 0, out_), "ar": (-fwd, 0, -out_)}


idle = R.anim("idle", 3.0, loop="loop", override=False)
for i, (n, x, *_r) in enumerate(FOLK):
    wave(idle, n + "_torso", (3, 0, 2.4), rate=1, phase=i * 0.33)
    wave(idle, n + "_head", (5, 18, 0), rate=1, phase=i * 0.37 + 0.2)
    wave(idle, n + "_armL", (6, 0, 3), rate=1, phase=i * 0.21, base=(0, 0, 7))
    wave(idle, n + "_armR", (6, 0, -3), rate=1, phase=i * 0.21 + 0.5, base=(0, 0, -7))
bob(idle, "chain_a", 1.2)
bob(idle, "chain_c", 1.2)

walk = R.anim("walk", 1.0, loop="loop", override=False)
for i, (n, x, *_r) in enumerate(FOLK):
    wave(walk, n + "_legL", (30, 0, 0), rate=1, phase=0.0)
    wave(walk, n + "_legR", (30, 0, 0), rate=1, phase=0.5)
    wave(walk, n + "_armL", (24, 0, 0), rate=1, phase=0.5)
    wave(walk, n + "_armR", (24, 0, 0), rate=1, phase=0.0)
    wave(walk, n + "_torso", (0, 0, 5), rate=1, phase=0.25, base=(8, 0, 0))
    wave(walk, n + "_ball", (0, 0, 2.6), rate=2, phase=i * 0.3, channel="position")
    bob(walk, n, 1.6, rate=2)

spawn = R.anim("spawn", 2.4)
up_ = arms(out_=14, fwd=165)
seq(spawn, [
    (0.0, merge({"turn@p": (0, -52, 0)}, every(nod=-30, **up_))),
    (0.5, merge({"turn@p": (0, -40, 0)}, every(nod=-30, **up_))),
    (1.0, merge({"turn@p": (0, -16, 0)}, all3(lambda n, i, x: one(n, nod=-20, lean=14, al=(-150 - 30 * (i % 2), 0, 14),
                                                                   ar=(-180 + 30 * (i % 2), 0, -14))))),
    (1.45, merge({"turn@p": (0, 6, 0)}, every(lean=-8, **arms(out_=40, fwd=60)))),
    (1.65, every(lean=18, up=-3, nod=10, **arms(out_=20, fwd=10))),
    (2.0, every(lean=-4, **arms(out_=10))),
    (2.4, {}),
])

bowl = R.anim("bowl", 2.8)
wind = every(lean=16, nod=-10, lr=(46, 0, 0), ll=(-10, 0, 0), up=-2, **arms(out_=34, fwd=30))
kick = every(lean=-20, nod=8, lr=(-74, 0, 0), ll=(6, 0, 0), ball=0.0, **arms(out_=52, fwd=40))
seq(bowl, [(0.0, {}), (0.5, every(lean=8, lr=(20, 0, 0))), (1.0, wind), (1.15, merge(wind, every(ball=1.0, lr=(52, 0, 0),
                                                                                                 lean=18, up=-2))),
           (1.2, kick), (1.5, kick), (1.9, every(lean=6, ball=0.0)), (2.3, every(lean=8, ball=0.0, **arms(fwd=30))),
           (2.5, every(ball=1.15, up=1)), (2.8, {})])

skip = R.anim("skip", 3.4)


def rope(t):
    """The two ends swing the chain about them; the middle one hops it."""
    turn_ = -math.degrees(2.6 * max(0, min(t, 2.8) - 1.2))
    hop = abs(math.sin(2.6 * (t - 1.2))) * 7
    pose = {"turn": (0, turn_, 0)}
    pose.update(one("fat", lean=8, sway=10, al=(-20, 0, 80), ar=(-40, 0, -10), ll=(0, 0, 6), up=-1))
    pose.update(one("one", lean=8, sway=-10, ar=(-20, 0, -80), al=(-40, 0, 10), lr=(0, 0, -6), up=-1))
    pose.update(one("tall", up=hop, ll=(-hop * 5, 0, 0), lr=(-hop * 5, 0, 0), al=(-60, 0, 30), ar=(-60, 0, -30)))
    return pose


frames = [(0.0, {}), (0.7, merge(every(lean=12, up=-2), {"fat_armL": (-20, 0, 70), "one_armR": (-20, 0, -70)}))]
frames += [(1.2 + 0.1 * k, rope(1.2 + 0.1 * k)) for k in range(17)]
end_turn = -math.degrees(2.6 * 1.6)
frames += [(3.1, merge({"turn": (0, (end_turn - 360) / 2, 0)}, every(lean=6))), (3.4, {"turn": (0, -360, 0)})]
seq(skip, frames, interp="linear")

# the tall one is swung round the other two on the stretched chain, then the chain whips overhead
fling = R.anim("fling", 3.2)


def swung(turn_, out_, lift, lay, chain_y=0, stretch=3.5, angle=68):
    pose = {"turn": (0, turn_, 0), "tall@p": (0, lift, -out_), "tall": (lay, 0, 0),
            "chain_a": (0, -angle, 0), "chain_a@s": (stretch, 1, 1), "chain_c": (0, angle, 0),
            "chain_c@s": (stretch, 1, 1), "chain_a@p": (0, chain_y, 0), "chain_c@p": (0, chain_y, 0)}
    pose.update(one("fat", lean=-16, al=(-80, 0, 0), ar=(-80, 0, 0), ll=(18, 0, 8), lr=(-18, 0, -8), up=-2))
    pose.update(one("one", lean=-16, al=(-80, 0, 0), ar=(-80, 0, 0), ll=(-18, 0, 8), lr=(18, 0, -8), up=-2))
    pose.update({"tall_armL": (-160, 0, 24), "tall_armR": (-160, 0, -24), "tall_legL": (20, 0, 10), "tall_legR": (-20, 0, -10)})
    return pose


brace = merge(every(lean=-12, up=-3, **arms(fwd=40)), {"tall@p": (0, 2, 6), "tall": (-14, 0, 0)})
frames = [(0.0, {}), (0.8, brace), (1.1, merge(brace, {"turn": (0, -30, 0)}))]
for k in range(9):
    frames.append((1.4 + 0.1 * k, swung(90 * k, 70, 8, 70)))
frames += [(2.35, swung(810, 58, 30, 84, chain_y=14, stretch=3.0, angle=64)),
           (2.5, swung(900, 62, 36, 90, chain_y=17, stretch=3.1, angle=65)),
           (2.7, swung(1000, 40, 24, 50, chain_y=10, stretch=2.2, angle=52)),
           (3.2, {"turn": (0, 1080, 0)})]
seq(fling, frames, interp="linear")

cuff = R.anim("cuff", 3.2)
raised = every(lean=-14, nod=-16, **arms(out_=12, fwd=168))
thrown = every(lean=34, nod=-14, up=-2, **arms(out_=6, fwd=56))
seq(cuff, [(0.0, {}), (0.8, raised), (1.1, merge(raised, every(lean=-18, nod=-18, **arms(out_=14, fwd=178)))),
           (1.2, thrown), (1.5, thrown),
           (1.9, merge(every(lean=-8, **arms(out_=20, fwd=150)), {"tall@p": (0, 20, 0), "tall_legL": (-50, 0, 8),
                                                                  "tall_legR": (-50, 0, -8)})),
           (2.3, merge(every(lean=30, up=-3, **arms(out_=26, fwd=40)), {"tall_torso": (48, 0, 0)})),
           (2.7, merge(every(lean=24, up=-3, **arms(out_=26, fwd=30)), {"tall_torso": (36, 0, 0)})), (3.2, {})])

# chests out, locks offered, straining at the chain
channel = R.anim("channel", 1.0, loop="loop")
frames = []
for k in range(11):
    j = 1 if k % 2 else -1
    frames.append((k * 0.1, merge(every(lean=-12, nod=-10 + 6 * j, sway=3 * j, al=(14, 0, 56 + 6 * j),
                                        ar=(14, 0, -56 - 6 * j)),
                                  {"chain_a@p": (0, j * 1.4, 0), "chain_c@p": (0, -j * 1.4, 0)})))
seq(channel, frames)

blast = R.anim("blast", 1.5)
seq(blast, [(0.0, every(lean=-12, **arms(out_=56))),
            (0.7, every(lean=30, up=-4, nod=20, ll=(0, 0, 14), lr=(0, 0, -14), **arms(out_=20, fwd=30))),
            (1.0, merge(every(lean=-26, up=9, nod=-30, **arms(out_=132, fwd=20)), {"chain_a@p": (0, 8, 0),
                                                                                  "chain_c@p": (0, 8, 0)})),
            (1.5, {})])

stunned = R.anim("stunned", 1.6, loop="loop")


def slumped(roll):
    return merge(all3(lambda n, i, x: one(n, up=-HIP[n] + 4, ll=(-86, 0, 8 + 3 * i), lr=(-86, 0, -8 - 3 * i),
                                           lean=-8 + 6 * math.sin(roll + i * 2.1),
                                           sway=12 * math.cos(roll + i * 2.1),
                                           nod=22 * math.sin(roll + i * 2.1 + 1),
                                           al=(-10, 0, 22), ar=(-10, 0, -22))),
                 {"chain_a@p": (0, -13, 0), "chain_c@p": (0, -13, 0)})


seq(stunned, [(k * 0.2, slumped(math.tau * k / 8)) for k in range(9)])

death = R.anim("death", 2.2, loop="hold")
broken = {"chain_a@p": (-6, -16, -6), "chain_a": (0, 24, -14), "chain_c@p": (6, -18, 4), "chain_c": (0, 30, 12)}
seq(death, [
    (0.0, {}),
    (0.4, every(lean=-24, nod=-30, up=4, **arms(out_=110, fwd=40))),
    (0.9, merge(broken, {"fat": (0, 0, 40), "one": (0, 0, -40), "tall": (36, 0, 0)},
                every(nod=20, **arms(out_=70, fwd=50)), {"fat@p": (-4, -3, 0), "one@p": (4, -3, 0)})),
    (1.4, merge(broken, {"fat": (0, 14, 86), "one": (0, -18, -86), "tall": (86, 0, 0)},
                every(nod=10, **arms(out_=40, fwd=90)),
                {"fat@p": (-10, -HIP["fat"] + 8, 0), "one@p": (10, -HIP["one"] + 8, 0), "tall@p": (0, -HIP["tall"] + 6, -8)})),
    (2.2, merge(broken, {"fat": (0, 16, 90), "one": (0, -20, -90), "tall": (90, 0, 0)},
                every(nod=26, **arms(out_=54, fwd=100)),
                {"fat@p": (-11, -HIP["fat"] + 7.5, 0), "one@p": (11, -HIP["one"] + 7.5, 0), "tall@p": (0, -HIP["tall"] + 5, -8)})),
])

SHOTS = {"spawn": [0, 1.0, 1.45, 2.4], "idle": [0, 0.75, 1.5], "walk": [0, 0.25, 0.5], "bowl": [1.0, 1.2, 2.3],
         "skip": [0.7, 1.4, 2.0], "fling": [0.8, 1.6, 2.5], "cuff": [0.8, 1.2, 2.3],
         "channel": [0, 0.1], "blast": [0.7, 1.0], "stunned": [0, 0.4, 0.8], "death": [0.4, 1.4, 2.2]}
KEYS = [("bowl", 1.0), ("bowl", 1.2), ("skip", 1.6), ("fling", 1.7), ("fling", 2.5), ("cuff", 0.8),
        ("cuff", 1.2), ("channel", 0.1), ("stunned", 0.4), ("spawn", 1.0), ("death", 0.9), ("death", 2.2)]

if __name__ == "__main__":
    end(R, (8, 4, 1.5), SHOTS, KEYS, (0, 22, -2), 56)
