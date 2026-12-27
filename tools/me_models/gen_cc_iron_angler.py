#!/usr/bin/env python3
"""Iron Angler: a deep sea diver with an anglerfish lure, fishing with a barbed hook (cc_iron_angler).

Front is -Z, the model's right hand side is +X. About 5.5 blocks tall. The timings here are the
ones IronAngler.java uses.
"""

import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from me_rig import (Rig, blocks, chain_link, hitbox_and_shadow, lerp, mat_t, mat_vec, seg, smooth,  # noqa: E402
                    aim_down, vadd, vlerp, vmul, vnorm, vsub)
from me_boss_kit import aim, chain_bones, keyed, lay_chain, octa, place, polar, times  # noqa: E402
import me_preview  # noqa: E402

R = Rig("cc_iron_angler")
R.share_textures = True
HAND = (17.5, 25.5, -1)
ROD = (0.0, 100.0, 0.0)          # rest pivot of the rod; every animation places it
ROD_LENGTH = 76.0
LINKS, LINK_LEN, LINK_PITCH = 22, 8.0, 5.8
HOOK_REST = (0.0, -40.0, 0.0)
REST_AZ = 14.0                  # the rod leans out to the right so it never crosses the face

# ---------------------------------------------------------------- skeleton: legs
R.bone("root", (0, 0, 0))
R.bone("turn", (0, 0, 0), "root")


def sbox(bone, s, x0, x1, y0, y1, z0, z1, mat, **kw):
    if "rot" in kw and kw["rot"][0] in ("y", "z"):
        kw["rot"] = (kw["rot"][0], kw["rot"][1] * s)
    if "origin" in kw:
        o = kw["origin"]
        kw["origin"] = (o[0] * s, o[1], o[2])
    R.box(bone, (x0 * s, y0, z0), (x1 * s, y1, z1), mat, **kw)


SIDES = ((1, "r"), (-1, "l"))
for s, side in SIDES:
    leg, shin = "leg_" + side, "shin_" + side
    R.bone(leg, (7 * s, 25, 0), "turn")
    R.bone(shin, (7 * s, 13, 0), leg)
    sbox(leg, s, 3.2, 11.2, 12, 26, -4.2, 4.2, "oilskin_dark")
    sbox(leg, s, 2.8, 11.6, 17, 19.4, -4.6, 4.6, "leather_dark")
    sbox(shin, s, 3, 11.6, 3, 13.5, -4.4, 4.6, "rubber")
    sbox(shin, s, 2.6, 12, 11.4, 14.2, -4.9, 5.1, "leather")
    sbox(shin, s, 3, 11.6, 0.8, 5.6, -9, -4.4, "rubber")
    sbox(shin, s, 2.4, 12.2, 0, 1.6, -9.6, 5, "iron_dark")
    sbox(shin, s, 6, 8.6, 6, 9.4, -5.1, -4.4, "brass")
    sbox(shin, s, 2.6, 12, 6.4, 7.8, -4.8, 4.8, "leather_dark")

# ---------------------------------------------------------------- hips, coat
R.bone("hips", (0, 24, 0), "turn")
R.box("hips", (-11, 22.4, -6), (11, 29, 6), "leather_dark")
R.box("hips", (-11.6, 25.4, -6.6), (11.6, 27.8, 6.6), "leather")
R.box("hips", (-3, 24.4, -7.4), (3, 29, -6.4), "brass")
R.box("hips", (-1.2, 25.6, -7.8), (1.2, 27.8, -7.4), "black")
for x, drop in ((-9, 0), (-5.6, 2.2), (6.4, 1)):                       # spare hooks on the belt
    R.box("hips", (x, 17 - drop, -7.4), (x + 0.9, 26, -6.5), "iron")
    R.box("hips", (x + 0.9, 17 - drop, -7.4), (x + 3, 18 - drop, -6.5), "iron")
    R.box("hips", (x + 2.1, 18 - drop, -7.4), (x + 3, 21 - drop, -6.5), "iron")
R.bone("coil", (12, 24, 0), "hips")                                     # a rope coil on the hip
octa(R, "coil", (12.6, 21.6, 0), 4.4, 0.9, "rope", axis="x")
octa(R, "coil", (13.8, 21.2, 0), 3.4, 0.7, "rope", axis="x")
R.box("coil", (11.8, 20, -1.2), (14.8, 23.4, 1.2), "leather_dark")
R.bone("tail_back", (0, 28, 6), "hips")
R.box("tail_back", (-11.4, 10, 6), (11.4, 28.4, 7.8), "oilskin")
R.box("tail_back", (-10, 7.6, 6.2), (-3, 10, 7.6), "oilskin")
R.box("tail_back", (2, 8.2, 6.2), (9, 10, 7.6), "oilskin")
R.box("tail_back", (-11.8, 13, 5.8), (11.8, 14.6, 8), "brass")
for s, side in SIDES:
    n = "tail_" + side
    R.bone(n, (11 * s, 28, 0), "hips")
    sbox(n, s, 10.8, 12.8, 12.4, 28, -5.6, 6, "oilskin")
    sbox(n, s, 11, 12.6, 10, 12.4, -3, 4, "oilskin")
    sbox(n, s, 10.6, 13.2, 15, 16.4, -5.8, 6.2, "leather_dark")

# ---------------------------------------------------------------- torso
R.bone("torso", (0, 28, 0), "hips", rotation=(-10, 0, 0))
R.box("torso", (-11.6, 27.6, -7.2), (11.6, 38, 7.4), "oilskin")
R.box("torso", (-14.6, 37, -8.4), (14.6, 51, 9), "oilskin")
R.box("torso", (-13, 50, -7.6), (13, 53.4, 8), "oilskin_dark")
for s, side in SIDES:
    sbox("torso", s, 6.4, 9.6, 27.8, 52, -9.4, -8.2, "leather")          # harness straps
    sbox("torso", s, 6, 10, 41, 44.4, -10, -9.2, "brass")
    sbox("torso", s, 11, 14, 29, 36, -8, -6, "leather_dark")            # pouches
    sbox("torso", s, 10.8, 14.2, 34.6, 36.8, -8.4, -6, "leather")
octa(R, "torso", (0, 43.6, -9), 5.2, 1.1, "brass", axis="z")            # pressure gauge
octa(R, "torso", (0, 43.6, -9.9), 3.6, 0.7, "mask", axis="z")
R.box("torso", (-0.4, 43.2, -11.2), (3, 44.1, -10.7), "black", rot=("z", 45), origin=(0, 43.6, -11))
R.box("torso", (-1, 43, -11.4), (0.4, 44.3, -10.8), "iron_dark")
R.box("torso", (-6, 31, -8.4), (6, 36, -7.2), "iron_band")
for x in (-4.6, -1.5, 1.6):
    R.box("torso", (x, 32, -9), (x + 3, 35, -8.4), "iron_rivet")
# the breastplate collar of the diving suit
octa(R, "torso", (0, 53.4, -1), 13.4, 2.6, "copper_dark")
octa(R, "torso", (0, 56.4, -1), 11, 1.2, "brass")
for a in range(0, 360, 45):
    x, z = math.sin(math.radians(a)) * 12.2, -1 + math.cos(math.radians(a)) * 12.2
    R.cbox("torso", (x, 56.4, z), (2.2, 1.8, 2.2), "iron_rivet")
# barnacles grown over the left shoulder
for c, size in (((-12, 51.6, 3), 4.6), ((-14.4, 48.6, 6), 3.4), ((-9.4, 53.6, 5), 2.8), ((13.6, 40, 8), 3)):
    R.cbox("torso", c, (size, size * 0.8, size), "barnacle", rot=("y", 45))
    R.cbox("torso", (c[0], c[1] + size * 0.45, c[2]), (size * 0.45, size * 0.5, size * 0.45), "barnacle")

# the creel: a slatted basket of catch on the back
R.bone("creel", (0, 42, 9), "torso")
R.box("creel", (-9.6, 31, 9.4), (9.6, 49, 17.4), "wood_dark")
for x in (-10.2, -6, -1.6, 2.8, 7.2):
    R.box("creel", (x, 30.4, 16.6), (x + 3, 49.4, 18.4), "wood")
for y in (31, 39, 47.6):
    R.box("creel", (-10.8, y, 9), (10.8, y + 2, 19), "rope")
R.box("creel", (-8, 48.6, 10.4), (8, 50.6, 16.4), "black")
for x, h, lean in ((-6, 8, 22.5), (-1, 11, -22.5), (4.6, 7, 22.5)):     # fish skeletons poking out
    R.box("creel", (x, 49, 13), (x + 1, 49 + h, 14), "bone", rot=("z", lean), origin=(x, 49, 13))
    for k in (3, 5.4, 7.8):
        if k < h:
            R.box("creel", (x - 1.8, 49 + k, 13.1), (x + 2.8, 49 + k + 0.8, 13.9), "bone", rot=("z", lean),
                  origin=(x, 49, 13))
    R.cbox("creel", (x + 0.5 - math.sin(math.radians(lean)) * h, 49 + h * math.cos(math.radians(lean)) + 1, 13.5),
           (3.4, 2.8, 2), "bone", rot=("z", lean))
chain_link(R, "creel", (-11.6, 40, 15), 9, 5.4, 1.4, "rust", plane="z")
chain_link(R, "creel", (-11.6, 33, 15), 9, 5.4, 1.4, "iron_dark", plane="x")
chain_link(R, "creel", (11.6, 36, 13), 9, 5.4, 1.4, "rust", plane="z")

# ---------------------------------------------------------------- shoulders and arms
for s, side in SIDES:
    pad = "pauldron_" + side
    R.bone(pad, (15 * s, 50, 0), "torso")
    sbox(pad, s, 12.6, 22.6, 48, 55, -7.6, 7.6, "copper_dark")
    sbox(pad, s, 13.4, 21.4, 55, 57.4, -5.6, 5.6, "copper_helm")
    sbox(pad, s, 21.6, 23.8, 44, 51, -6.4, 6.4, "iron_band")
    for z in (-5, 0, 5):
        sbox(pad, s, 22.6, 24.6, 49.4, 51.4, z - 1, z + 1, "brass")
    arm, fore, hand = "arm_" + side, "forearm_" + side, "hand_" + side
    R.bone(arm, (17 * s, 49, 0), "torso")
    R.bone(fore, (17.5 * s, 38, 0), arm)
    R.bone(hand, (17.5 * s, 29, 0), fore)
    sbox(arm, s, 14.4, 20.8, 45, 52, -4, 4, "rubber")
    sbox(arm, s, 14.8, 20.4, 37, 46, -3.6, 3.6, "oilskin")
    sbox(arm, s, 14.4, 20.8, 40.4, 42.4, -4, 4, "brass")
    sbox(fore, s, 14.4, 20.8, 29, 40, -3.8, 3.8, "leather")
    sbox(fore, s, 14, 21.2, 29.4, 33, -4.4, 4.4, "copper_helm")
    sbox(fore, s, 14, 21.2, 36.4, 38.4, -4.4, 4.4, "iron_band")
    sbox(hand, s, 14.6, 20.6, 22, 29.6, -4, 3.4, "rubber")
    sbox(hand, s, 14.2, 21, 24, 27, -4.8, -3.8, "iron_dark")
    sbox(hand, s, 12.8, 14.8, 23.4, 27, -3.6, -0.6, "rubber")

# ---------------------------------------------------------------- the diving helmet
R.bone("helmet", (0, 56, -1), "torso", rotation=(8, 0, 0))
R.box("helmet", (-9.6, 56, -10.2), (9.6, 72, 8.6), "copper_helm")
R.box("helmet", (-11.2, 58.6, -8.6), (11.2, 69.4, 7), "copper_helm")
R.box("helmet", (-8, 72, -8.6), (8, 74.6, 7), "copper_helm")
R.box("helmet", (-5.6, 74.6, -6), (5.6, 76.4, 4.6), "copper_dark")
R.box("helmet", (-8, 58, 8.6), (8, 70, 11), "copper_dark")
R.box("helmet", (-10, 56, -10.8), (10, 58, 9.2), "brass")
R.box("helmet", (-1, 76.4, -2.4), (1, 78, 1), "brass")
# the great front porthole
octa(R, "helmet", (0, 64.4, -10.6), 7.6, 1.0, "brass", axis="z")
octa(R, "helmet", (0, 64.4, -11.4), 5.6, 0.5, "black", axis="z")
octa(R, "helmet", (0, 64.4, -11.8), 4.4, 0.35, "teal", axis="z")
R.box("helmet", (-2.2, 59.2, -13), (-1.2, 69.6, -12.2), "iron_dark")
R.box("helmet", (1.2, 59.2, -13), (2.2, 69.6, -12.2), "iron_dark")
R.box("helmet", (-5.4, 63.8, -13.4), (5.4, 65, -12.6), "iron_dark")
for a in range(0, 360, 45):
    x, y = math.sin(math.radians(a)) * 6.7, 64.4 + math.cos(math.radians(a)) * 6.7
    R.cbox("helmet", (x, y, -12), (1.5, 1.5, 1), "iron_rivet")
for s in (-1, 1):                                                       # side ports and air pipes
    octa(R, "helmet", (11.4 * s, 64, -1), 3.8, 0.8, "brass", axis="x")
    octa(R, "helmet", (12.2 * s, 64, -1), 2.4, 0.4, "teal", axis="x")
    sbox("helmet", s, 6, 8.6, 70, 73.6, 6.6, 9.6, "brass")
    sbox("helmet", s, 6.4, 8.2, 66, 71, 9.6, 12.4, "iron_dark")
    sbox("helmet", s, 6.4, 8.2, 58, 66, 11.2, 13.6, "iron_dark")

# ---------------------------------------------------------------- the anglerfish lure
R.bone("lure1", (0, 76, -2), "helmet", rotation=(-20, 0, 0))
R.bone("lure2", (0, 89, -2), "lure1", rotation=(-44, 0, 0))
R.bone("lure3", (0, 100, -2), "lure2", rotation=(-56, 0, 0))
R.bone("orb", (0, 109, -2), "lure3", rotation=(120, 0, 0))              # hangs level under the stalk's end
R.box("lure1", (-1.4, 75.6, -3.4), (1.4, 89.4, -0.6), "copper_dark")
R.box("lure1", (-2, 81, -4), (2, 83, 0), "brass")
R.box("lure2", (-1.1, 89, -3.1), (1.1, 100.4, -0.9), "copper_dark")
R.box("lure2", (-1.7, 93.6, -3.7), (1.7, 95.4, -0.3), "brass")
R.box("lure3", (-0.8, 100, -2.8), (0.8, 109.4, -1.2), "iron_dark")
R.box("orb", (-3, 108, -5), (3, 110, 1), "brass")
R.box("orb", (-3.6, 100.6, -5.6), (3.6, 108, 1.6), "lure")
R.box("orb", (-4.4, 102.6, -4.4), (4.4, 106, 0.4), "lure")
R.box("orb", (-2.4, 102.6, -6.4), (2.4, 106, 2.4), "lure")
for x in (-4.6, 3.4):
    for z in (-6.6, 1.4):
        R.box("orb", (x, 100, z), (x + 1.2, 108.6, z + 1.2), "iron_dark")
R.box("orb", (-4.6, 99, -6.6), (4.6, 100.6, 2.6), "iron_dark")
R.box("orb", (-1, 96.4, -3), (1, 99, -1), "brass")

# ---------------------------------------------------------------- rod, reel, line and hook


def rb(bone, x0, x1, y0, y1, z0, z1, mat, **kw):
    R.box(bone, (ROD[0] + x0, ROD[1] + y0, ROD[2] + z0), (ROD[0] + x1, ROD[1] + y1, ROD[2] + z1), mat, **kw)


R.bone("rod", ROD, "root")
rb("rod", -2.2, 2.2, 8, 11, -2.2, 2.2, "brass")
rb("rod", -1.7, 1.7, -7, 8, -1.7, 1.7, "leather")
rb("rod", -2.1, 2.1, 3, 4.6, -2.1, 2.1, "brass")
rb("rod", -2.1, 2.1, -8.6, -7, -2.1, 2.1, "brass")
rb("rod", -1.5, 1.5, -30, -8.6, -1.5, 1.5, "iron")
rb("rod", -1.9, 1.9, -22, -20.4, -1.9, 1.9, "iron_band")
R.bone("rod_mid", (ROD[0], ROD[1] - 30, ROD[2]), "rod")
rb("rod_mid", -1.2, 1.2, -56, -30, -1.2, 1.2, "iron_dark")
rb("rod_mid", -1.7, 1.7, -32, -29, -1.7, 1.7, "brass")
for y in (-42, -52):
    rb("rod_mid", -1.6, 1.6, y, y + 1.2, -3.4, -1.2, "brass")
R.bone("rod_tip", (ROD[0], ROD[1] - 56, ROD[2]), "rod_mid")
rb("rod_tip", -0.8, 0.8, -ROD_LENGTH, -56, -0.8, 0.8, "iron_dark")
rb("rod_tip", -1.3, 1.3, -57, -55, -1.3, 1.3, "brass")
rb("rod_tip", -1.5, 1.5, -ROD_LENGTH - 0.6, -ROD_LENGTH + 1.4, -1.9, 1.5, "brass")
REEL = (ROD[0], ROD[1] - 13, ROD[2] - 6)
R.bone("reel", REEL, "rod")
rb("rod", -1, 1, -15, -11, -4, -1.4, "iron_dark")
octa(R, "reel", REEL, 5.4, 0.8, "brass", axis="x")
octa(R, "reel", (REEL[0] - 3, REEL[1], REEL[2]), 5.4, 0.8, "brass", axis="x")
octa(R, "reel", (REEL[0] - 1.5, REEL[1], REEL[2]), 3.6, 1.1, "rust", axis="x")
R.box("reel", (REEL[0] + 0.8, REEL[1] - 0.8, REEL[2] - 0.8), (REEL[0] + 3.4, REEL[1] + 0.8, REEL[2] + 0.8),
      "iron")
R.box("reel", (REEL[0] + 2.4, REEL[1] - 1, REEL[2] - 1), (REEL[0] + 3.8, REEL[1] + 5.6, REEL[2] + 1), "iron")
R.box("reel", (REEL[0] + 3.4, REEL[1] + 4.4, REEL[2] - 1), (REEL[0] + 6.4, REEL[1] + 6, REEL[2] + 1), "wood")

line = chain_bones(R, "ln", LINKS, LINK_LEN, 3.8, 1.2, ("iron", "iron_dark"), at=(0, -30, 0))


def hb(x0, x1, y0, y1, z0, z1, mat, **kw):
    hx, hy, hz = HOOK_REST
    if "origin" in kw:
        o = kw["origin"]
        kw["origin"] = (hx + o[0], hy + o[1], hz + o[2])
    R.box("hook", (hx + x0, hy + y0, hz + z0), (hx + x1, hy + y1, hz + z1), mat, **kw)


# built hanging from its eye: 30 units long, the point sweeping back up on the +X side
R.bone("hook", HOOK_REST, "root")
for x0, x1, y0, y1 in ((-2.4, 2.4, -0.2, 1.4), (-2.4, -0.8, -3.4, -0.2), (0.8, 2.4, -3.4, -0.2),
                       (-2.4, 2.4, -5, -3.4)):
    hb(x0, x1, y0, y1, -0.9, 0.9, "brass")
hb(-1.5, 1.5, -23, -5, -1.5, 1.5, "iron")
octa(R, "hook", (HOOK_REST[0], HOOK_REST[1] - 10, HOOK_REST[2]), 3.6, 3.2, "iron_dark")
hb(-3.9, 3.9, -8.4, -7, -3.9, 3.9, "brass")
hb(-1.6, 3.4, -28, -23, -1.6, 1.6, "iron_dark", rot=("z", 45), origin=(0.4, -25, 0))
hb(0, 8.6, -30.4, -27.2, -1.4, 1.4, "iron")
hb(6.6, 10.4, -29.4, -26, -1.5, 1.5, "iron_dark", rot=("z", 45), origin=(8.6, -27.6, 0))
hb(8.4, 11, -27, -16, -1.3, 1.3, "iron")
hb(8.8, 10.6, -16, -12, -0.9, 0.9, "bone")
hb(9.2, 10.2, -12, -9.4, -0.5, 0.5, "bone")
hb(5.6, 8.6, -19.4, -17.8, -0.7, 0.7, "bone", rot=("z", -45), origin=(8.6, -18.6, 0))

hitbox_and_shadow(R, 26, 76, 62, 34)


# ---------------------------------------------------------------- posing helpers
def pose(a, t, arm_r=(-28, 0, 9), fore_r=(-36, 0, 0), arm_l=(-10, 0, -9), fore_l=(-18, 0, 0),
         torso=(0, 0, 0), head=(0, 0, 0), hips=(0, 0, 0), drop=0.0):
    a.key("arm_r", "rotation", t, arm_r)
    a.key("forearm_r", "rotation", t, fore_r)
    a.key("arm_l", "rotation", t, arm_l)
    a.key("forearm_l", "rotation", t, fore_l)
    a.key("torso", "rotation", t, torso)
    a.key("helmet", "rotation", t, head)
    a.key("hips", "rotation", t, hips)
    a.key("hips", "position", t, (0, drop, 0))


def legs(a, t, thigh_r=0, shin_r=0, thigh_l=0, shin_l=0, splay=4):
    a.key("leg_r", "rotation", t, (thigh_r, 0, splay))
    a.key("leg_l", "rotation", t, (thigh_l, 0, -splay))
    a.key("shin_r", "rotation", t, (shin_r, 0, -splay))
    a.key("shin_l", "rotation", t, (shin_l, 0, splay))


def hand(a, t, side="r"):
    return R.point("hand_" + side, a, t, HAND if side == "r" else (-HAND[0], HAND[1], HAND[2]))


def direction(azimuth, elevation):
    """Degrees: azimuth 0 = forward, + = right; elevation above level."""
    a, e = math.radians(azimuth), math.radians(elevation)
    return (math.sin(a) * math.cos(e), math.sin(e), -math.cos(a) * math.cos(e))


def rod_tip(a, t):
    return R.point("rod_tip", a, t, (ROD[0], ROD[1] - ROD_LENGTH, ROD[2]))


def rig_rod(a, grip_fn, dir_fn, bend_fn=None, reel_fn=None, dt=0.05):
    place(R, a, "rod", grip_fn, dt=dt)
    aim(R, a, "rod", dir_fn, dt=dt)
    if bend_fn:
        a.bake("rod_mid", "rotation", lambda t: (bend_fn(t), 0, 0), dt=dt)
        a.bake("rod_tip", "rotation", lambda t: (bend_fn(t) * 1.4, 0, 0), dt=dt)
    if reel_fn:
        a.bake("reel", "rotation", lambda t: (reel_fn(t), 0, 0), dt=dt, tol=4.0)


def rig_hook(a, eye_fn, dir_fn, sag_fn=None, via_fn=None, visible=None, dt=0.05):
    place(R, a, "hook", eye_fn, dt=dt)
    aim(R, a, "hook", dir_fn, dt=dt)

    def path(t):
        tip, eye = rod_tip(a, t), eye_fn(t)
        if via_fn:
            via = via_fn(t, tip, eye)
            if via:
                return [tip] + via + [eye]
        sag = sag_fn(t) if sag_fn else 3.0
        mid = vlerp(tip, eye, 0.55)
        return [tip, (mid[0], max(2.0, mid[1] - sag), mid[2]), eye]

    lay_chain(R, a, line, path, LINK_PITCH, dt=dt, visible=visible)


def dangle(a, t, swing_phase, reach=40.0, sway=1.0):
    """The hook hanging quietly under the rod tip."""
    tip = rod_tip(a, t)
    return (tip[0] + math.sin(swing_phase) * 3 * sway, max(31.0, tip[1] - reach),
            tip[2] + math.cos(swing_phase * 0.5) * 2 * sway)


def flicker(a, t0=0.0, t1=None, amp=0.1, rate=11.0, base=1.0):
    a.bake("orb", "scale", lambda t: (base + math.sin(t * rate) * amp,) * 3, t0=t0, t1=t1, dt=0.05)


DOWN = (0.0, -1.0, 0.0)
TAU = 2 * math.pi

# ---------------------------------------------------------------- idle
idle = R.anim("idle", 2.4, loop="loop", override=False)
for t, k in ((0, 0), (0.6, 0.7), (1.2, 1), (1.8, 0.7), (2.4, 0)):
    pose(idle, t, arm_r=(-28 - 4 * k, 0, 9), fore_r=(-36 - 3 * k, 0, 0), arm_l=(-10 - 3 * k, 0, -9 - 2 * k),
         torso=(2.5 * k, 0, 0), head=(2 * k, 0, 0), drop=-0.9 * k)
    legs(idle, t)
    idle.key("tail_back", "rotation", t, (3 * k, 0, 0))
    idle.key("creel", "rotation", t, (-1.6 * k, 0, 0))
idle.rot("helmet", (0, (0, -7, 0)), (0.8, (3, 3, 2)), (1.6, (0, 9, -2)), (2.4, (0, -7, 0)))
idle.rot("lure1", (0, (0, 0, 0)), (0.6, (-6, 0, 4)), (1.2, (0, 0, 0)), (1.8, (6, 0, -4)), (2.4, (0, 0, 0)))
idle.rot("lure3", (0, (0, 0, 0)), (0.6, (8, 0, -6)), (1.2, (-4, 0, 0)), (1.8, (-8, 0, 6)), (2.4, (0, 0, 0)))
flicker(idle, amp=0.07, rate=TAU / 0.8)


def idle_grip(a):
    return lambda t: hand(a, t)


rig_rod(idle, idle_grip(idle), lambda t: direction(REST_AZ, 56 + math.sin(TAU * t / 2.4) * 2),
        reel_fn=lambda t: 60 * math.sin(TAU * t / 2.4), dt=0.1)
rig_hook(idle, lambda t: dangle(idle, t, TAU * t / 2.4), lambda t: DOWN, dt=0.1)

# ---------------------------------------------------------------- spawn
spawn = R.anim("spawn", 2.4)
spawn.pos("turn", (0, (0, -84, 0)), (0.35, (0, -76, 0)), (1.1, (0, -22, 0)), (1.5, (0, 3, 0)), (1.8, (0, -1, 0)),
          (2.4, (0, 0, 0)))
for t, bow, head, spread, lift in ((0, 34, 30, 4, 0), (0.9, 30, 24, 10, 0), (1.45, -14, -22, 60, -150),
                                   (1.85, -10, -18, 52, -140), (2.4, 0, 0, 9, -28)):
    pose(spawn, t, arm_r=(lift, 0, spread), fore_r=(-36, 0, 0), arm_l=(lift * 0.6, 0, -spread),
         torso=(bow, 0, 0), head=(head, 0, 0))
    legs(spawn, t)
spawn.scl("orb", (0, (0.2, 0.2, 0.2)), (1.4, (0.3, 0.3, 0.3)), (1.6, (2.2, 2.2, 2.2)), (1.9, (0.8, 0.8, 0.8)),
          (2.4, (1, 1, 1)))
spawn.rot("lure1", (0, (60, 0, 0)), (1.1, (40, 0, 0)), (1.6, (-18, 0, 0)), (2.0, (8, 0, 0)), (2.4, (0, 0, 0)))
rig_rod(spawn, idle_grip(spawn),
        lambda t: direction(REST_AZ, keyed([(0, 85), (0.9, 85), (1.45, 75), (2.4, 56)], t)),
        bend_fn=lambda t: math.sin(seg(t, 1.45, 2.4) * TAU * 2) * 12 * (1 - seg(t, 1.45, 2.4)))
rig_hook(spawn, lambda t: dangle(spawn, t, t * 9, reach=40, sway=2.0), lambda t: DOWN,
         visible=lambda t: t > 0.5)
spawn.cues.append({"at": 0.2, "name": "bubble", "x": 0, "y": 0, "z": 0})
spawn.cues.append({"at": 1.45, "name": "roar", "x": 0, "y": 4.0, "z": 0})

# ---------------------------------------------------------------- cast
CAST_LAND, DRAG_START, DRAG_END = 1.5, 2.0, 2.8
LAND = (0.0, 30.0, -9 * 16.0)
NEAR = (0.0, 30.0, -2.5 * 16.0)
cast = R.anim("cast", 3.2)
for t, ax, az, fx, lx, tx, ty, hx, drop, th in (
        (0, -28, 9, -36, -10, 0, 0, 0, 0, 0), (0.35, -80, 26, -60, -40, -4, 18, -4, -0.5, -4),
        (0.95, -172, 24, -48, -75, -16, 34, -12, -1.5, -10), (1.15, -178, 22, -52, -80, -18, 36, -14, -1.8, -10),
        (1.38, -74, 4, -8, 24, 24, -16, -4, -3.5, -26), (1.6, -62, 4, -10, 18, 20, -14, -6, -3.2, -24),
        (2.0, -60, 6, -30, -20, 6, -4, 0, -2, -16), (2.8, -44, 16, -66, -44, -8, 10, 4, -2.5, -14),
        (3.2, -28, 9, -36, -10, 0, 0, 0, 0, 0)):
    pose(cast, t, arm_r=(ax, 0, az), fore_r=(fx, 0, 0), arm_l=(lx, 0, -12), torso=(tx, ty, 0), head=(hx, -ty * 0.6, 0),
         drop=drop)
    legs(cast, t, th, -th * 1.4, -th * 0.4, -th * 0.6)
flicker(cast, amp=0.08)
rig_rod(cast, idle_grip(cast),
        lambda t: direction(keyed([(0, REST_AZ), (0.95, 20), (1.15, 20), (1.38, 0), (2.8, 0), (3.2, REST_AZ)], t),
                            keyed([(0, 56), (0.95, 128), (1.15, 134), (1.38, 14), (1.6, 10), (2.0, 24), (2.8, 52),
                                   (3.2, 56)], t)),
        bend_fn=lambda t: keyed([(0, 0), (0.95, -10), (1.15, -16), (1.3, 20), (1.5, -8), (1.7, 5), (2.0, 10),
                                 (2.8, 16), (3.2, 0)], t),
        reel_fn=lambda t: -900 * seg(t, 1.15, 1.5) + 1800 * seg(t, DRAG_START, DRAG_END))


def cast_eye(t):
    if t < 1.15:
        k = smooth(seg(t, 0.0, 0.9))
        tip = rod_tip(cast, t)
        return (tip[0], max(31.0, tip[1] - lerp(40, 30, k)), tip[2] + 14 * k)
    if t < CAST_LAND:
        k = seg(t, 1.15, CAST_LAND)
        start = cast_eye(1.149)
        p = vlerp(start, LAND, k)
        return (p[0], p[1] + math.sin(math.pi * k) * 40, p[2])
    if t <= DRAG_START:
        hop = math.sin(math.pi * seg(t, CAST_LAND, CAST_LAND + 0.2)) * 5
        return (LAND[0], LAND[1] + hop, LAND[2])
    if t <= DRAG_END:
        k = seg(t, DRAG_START, DRAG_END)
        p = vlerp(LAND, NEAR, k)
        return (p[0], p[1] + abs(math.sin(k * 22)) * 1.6, p[2])
    tip = rod_tip(cast, t)
    return vlerp(NEAR, (tip[0], max(31.0, tip[1] - 40), tip[2]), smooth(seg(t, DRAG_END, 3.2)))


def cast_hook_dir(t):
    if 1.15 <= t < CAST_LAND:
        k = seg(t, 1.15, CAST_LAND)
        return vnorm((0, -1 + 1.6 * math.sin(math.pi * k), 1.2 * math.sin(math.pi * k)))
    return DOWN


rig_hook(cast, cast_eye, cast_hook_dir,
         sag_fn=lambda t: 3 if t < 1.5 else keyed([(1.5, 2), (1.8, 26), (2.0, 8), (2.8, 3), (3.2, 3)], t))
for t0, t1, r in ((CAST_LAND, 1.65, 1.6), (1.65, DRAG_START, 0.95)):
    cast.hits.append({"type": "circle", "from": t0, "to": t1, "x": 0, "z": 9.0, "r": r, "yMin": 0.0, "yMax": 1.8})
for i in range(8):
    k0, k1 = i / 8.0, (i + 1) / 8.0
    cast.hits.append({"type": "circle", "from": round(lerp(DRAG_START, DRAG_END, k0), 3),
                      "to": round(lerp(DRAG_START, DRAG_END, k1), 3), "x": 0,
                      "z": round(lerp(9.0, 2.5, (k0 + k1) / 2), 2), "r": 0.95, "yMin": 0.0, "yMax": 1.6})
cast.cues.append({"at": 1.15, "name": "whip", "x": 0, "y": 4.0, "z": 1.0})
cast.cues.append({"at": CAST_LAND, "name": "splash", "x": 0, "y": 0, "z": 9.0})

# ---------------------------------------------------------------- the draped line sweeps round
SWEEP_FROM, SWEEP_TO, SWEEP_LEN, SWEEP_ANGLE = 1.5, 2.9, 3.6, 140.0
GRIP_R, GRIP_Y = 16.0, 30.0


def sweeping(name, sign):
    """sign +1 starts on the model's right and runs to its left."""
    a = R.anim(name, SWEEP_LEN)

    def angle(t):
        if t < SWEEP_FROM:
            return sign * SWEEP_ANGLE * smooth(seg(t, 0.15, 1.1))
        if t <= SWEEP_TO:
            return sign * lerp(SWEEP_ANGLE, -SWEEP_ANGLE, seg(t, SWEEP_FROM, SWEEP_TO))
        follow = -SWEEP_ANGLE - 8 * math.sin(math.pi * seg(t, SWEEP_TO, 3.1))
        return sign * lerp(follow, 0.0, smooth(seg(t, 3.0, SWEEP_LEN)))

    def weight(t):
        return smooth(seg(t, 0.8, 1.35)) * (1 - smooth(seg(t, 3.0, SWEEP_LEN)))

    a.bake("turn", "rotation", lambda t: (0, angle(t), 0), dt=0.05)
    keys = [0, 0.4, 0.95, 1.35, 1.5, 2.2, 2.9, 3.1, 3.6]
    for t in keys:
        w = 0.0 if t in (0, 3.6) else (0.35 if t in (0.4,) else 1.0)
        pose(a, t, torso=(20 * w, -sign * 6 * w, 0), head=(-18 * w, sign * 6 * w, 0), drop=-3.5 * w,
             hips=(0, 0, 0))
        legs(a, t, -26 * w, 36 * w, 14 * w, 14 * w, splay=4 + 9 * w)
        a.key("tail_back", "rotation", t, (-16 * w, 0, 0))
    flicker(a, amp=0.14, rate=22)

    def grip_world(t):
        return polar(angle(t), GRIP_R, GRIP_Y)

    def grip(t):
        return vlerp(hand(a, t), grip_world(t), weight(t))

    # both arms reach for the grip of the rod held out level
    for side, offset in (("r", 0.0), ("l", -7.0)):
        prev = [None]
        table = {}
        for t in times(a, 0.05):
            m, _ = R.transform("torso", a, t)
            shoulder = R.point("torso", a, t, ((17 if side == "r" else -17), 49, 0))
            aimed = polar(angle(t), GRIP_R + offset, GRIP_Y + 1)
            d = mat_vec(mat_t(m), vsub(aimed, shoulder))
            alpha, psi = aim_down(d, prev[0])
            prev[0] = psi
            w = weight(t)
            rest = R.keys_for_euler("arm_" + side, (alpha, psi, 0))
            idle_keys = (-28, 0, 9) if side == "r" else (-10, 0, -9)
            table[round(t, 4)] = tuple(lerp(idle_keys[i], rest[i], w) for i in range(3))
        a.bake("arm_" + side, "rotation", lambda t, table=table: table[round(t, 4)], dt=0.05)
        a.bake("forearm_" + side, "rotation", lambda t: (-36 * (1 - weight(t)), 0, 0), dt=0.05)

    def rod_dir(t):
        level = direction(angle(t), 0)
        lifted = direction(angle(t) + REST_AZ * (1 - weight(t)), keyed([(0, 56), (0.5, 72), (1.05, 60), (1.35, 0), (3.0, 0),
                                                       (3.6, 56)], t))
        return vnorm(lifted) if t < 1.35 or t > 3.0 else level

    rig_rod(a, grip, rod_dir, bend_fn=lambda t: keyed([(0, 0), (1.5, -3), (1.8, 9), (2.9, 7), (3.15, -12),
                                                      (3.4, 4), (3.6, 0)], t),
            reel_fn=lambda t: -720 * seg(t, 1.0, 1.4) + 1080 * seg(t, 3.0, 3.6))

    def drape(t):
        """0 = hanging, 1 = lying along the floor."""
        return smooth(seg(t, 1.05, 1.45)) * (1 - smooth(seg(t, 2.95, 3.4)))

    def eye(t):
        k = drape(t)
        flat = polar(angle(t), 136, 3.0)
        return vlerp(dangle(a, t, t * 7, sway=1.5), flat, k)

    def hook_dir(t):
        k = drape(t)
        r = math.radians(angle(t))
        return vnorm(vlerp(DOWN, (math.sin(r), 0.0, -math.cos(r)), k))

    def via(t, tip, eye_point):
        k = drape(t)
        down = polar(angle(t), 114, 3.0)
        hang = vlerp(tip, eye_point, 0.5)
        return [vlerp(hang, down, k), vlerp(vlerp(hang, eye_point, 0.5), polar(angle(t), 126, 3.0), k)]

    rig_hook(a, eye, hook_dir, via_fn=via)
    for band in ((1.4, 5.0, 1.7, 2.2), (5.6, 6.8, 0.3, 2.2), (7.5, 10.2, 0.0, 0.55)):
        a.hits.append({"type": "sector", "from": SWEEP_FROM, "to": SWEEP_TO, "x": 0, "z": 0, "rMin": band[0],
                       "rMax": band[1], "yMin": band[2], "yMax": band[3], "angleFrom": SWEEP_ANGLE * sign,
                       "angleTo": -SWEEP_ANGLE * sign, "sweep": True})
    a.cues.append({"at": SWEEP_FROM, "name": "whoosh", "x": 0, "y": 1.5, "z": 4.0})
    return a


sweeping("sweep_right", 1)
sweeping("sweep_left", -1)

# ---------------------------------------------------------------- lure: the light flares twice
FLASH_A, FLASH_B = 1.6, 2.7
lure = R.anim("lure", 3.6)
for t, tx, hx, ax, lx, drop in ((0, 0, 0, -28, -10, 0), (0.5, 8, 10, -10, -30, -2), (1.1, -14, -14, -6, -60, 0),
                                (1.6, -18, -18, -4, -70, 0.6), (2.1, -8, -6, -8, -50, -0.5),
                                (2.7, -19, -20, -4, -74, 0.6), (3.0, -16, -18, -6, -64, 0.3),
                                (3.6, 0, 0, -28, -10, 0)):
    pose(lure, t, arm_r=(ax, 0, 18 if 0 < t < 3.6 else 9), fore_r=(-16 if 0 < t < 3.6 else -36, 0, 0),
         arm_l=(lx, 0, -30 if 0 < t < 3.6 else -9), fore_l=(-30, 0, 0), torso=(tx, 0, 0), head=(hx, 0, 0), drop=drop)
    legs(lure, t)
lure.rot("lure1", (0, (0, 0, 0)), (0.9, (-6, 0, 0)), (1.6, (-10, 0, 0)), (3.0, (-10, 0, 0)), (3.6, (0, 0, 0)))
lure.rot("lure2", (0, (0, 0, 0)), (0.9, (-20, 0, 0)), (1.6, (-26, 0, 0)), (3.0, (-26, 0, 0)), (3.6, (0, 0, 0)))
lure.rot("lure3", (0, (0, 0, 0)), (0.9, (-30, 0, 0)), (1.6, (-38, 0, 0)), (3.0, (-38, 0, 0)), (3.6, (0, 0, 0)))
lure.scl("orb", (0, (1, 1, 1)), (0.6, (0.7, 0.7, 0.7)), (1.35, (1.25, 1.25, 1.25)), (1.6, (2.6, 2.6, 2.6)),
         (1.8, (2.4, 2.4, 2.4)), (1.95, (0.7, 0.7, 0.7)), (2.45, (1.3, 1.3, 1.3)), (2.7, (2.9, 2.9, 2.9)),
         (2.9, (2.6, 2.6, 2.6)), (3.1, (0.6, 0.6, 0.6)), (3.6, (1, 1, 1)))
rig_rod(lure, idle_grip(lure),
        lambda t: direction(keyed([(0, REST_AZ), (0.8, 55), (3.0, 55), (3.6, REST_AZ)], t),
                            keyed([(0, 56), (0.8, 22), (3.0, 22), (3.6, 56)], t)),
        reel_fn=lambda t: 200 * t)
rig_hook(lure, lambda t: dangle(lure, t, t * 3.3, reach=34), lambda t: DOWN)
for at in (FLASH_A, FLASH_B):
    orb = R.point("orb", lure, at + 0.1, (0, 104, -2))
    ox, oy, oz = blocks(orb)
    lure.cues.append({"at": at, "name": "flash", "x": ox, "y": oy, "z": oz})
    print("  lure flash at %.1f: orb right %.2f up %.2f forward %.2f" % (at, ox, oy, oz))

# ---------------------------------------------------------------- net: plant the rod, throw, haul
NET_LAND, HAUL_FROM, HAUL_TO = 1.7, 2.2, 3.8
net = R.anim("net", 4.2)
for t, ar, al, fr, fl, tx, ty, hx, drop, th in (
        (0, (-28, 0, 9), (-10, 0, -9), -36, -18, 0, 0, 0, 0, 0),
        (0.5, (26, 0, 30), (-36, 0, 26), -40, -54, 10, 30, 0, -2, -10),
        (1.0, (50, 0, 36), (-44, 0, 36), -50, -64, 16, 44, -4, -3.5, -16),
        (1.35, (-118, 0, 20), (-112, 0, -16), -10, -10, -14, -16, -12, -0.5, -20),
        (1.7, (-80, 0, 14), (-82, 0, -14), -6, -6, 22, -6, -16, -4, -30),
        (2.2, (-86, 0, -6), (-58, 0, 6), -14, -76, 14, 8, -8, -3.5, -26),
        (2.6, (-30, 0, 14), (-88, 0, 8), -86, -14, -2, -12, 0, -3, -24),
        (3.0, (-88, 0, -8), (-30, 0, -14), -14, -86, 6, 12, -4, -3.2, -26),
        (3.4, (-30, 0, 14), (-88, 0, 8), -86, -14, -6, -12, 0, -3, -24),
        (3.8, (-70, 0, -4), (-60, 0, 4), -50, -50, -12, 0, 6, -2, -18),
        (4.2, (-28, 0, 9), (-10, 0, -9), -36, -18, 0, 0, 0, 0, 0)):
    pose(net, t, arm_r=ar, arm_l=al, fore_r=(fr, 0, 0), fore_l=(fl, 0, 0), torso=(tx, ty, 0),
         head=(hx, -ty * 0.7, 0), drop=drop)
    legs(net, t, th, -th * 1.3, -th * 0.3, -th * 0.5, splay=8)
flicker(net, amp=0.1)
PLANT = (-30.0, 8.0, 6.0)


def planted(t):
    return smooth(seg(t, 0.05, 0.55)) * (1 - smooth(seg(t, 3.75, 4.2)))


rig_rod(net, lambda t: vlerp(hand(net, t), PLANT, planted(t)),
        lambda t: vnorm(vlerp(direction(REST_AZ, 56), (-0.12, 1.0, -0.06), planted(t))),
        bend_fn=lambda t: math.sin(t * 9) * 4 * planted(t))
rig_hook(net, lambda t: dangle(net, t, t * 5, sway=2.0), lambda t: DOWN)
net.cues.append({"at": 1.35, "name": "throw", "x": 0, "y": 4.0, "z": 2.0})
net.cues.append({"at": HAUL_FROM, "name": "haul", "x": 0, "y": 2.0, "z": 0})

# ---------------------------------------------------------------- death: the helmet rolls off
death = R.anim("death", 2.0, loop="hold")
for t, bow, ax, az, lx, drop, th, sh in ((0, 0, -28, 9, -10, 0, 0, 0), (0.25, -22, -90, 56, -96, 1, -6, 8),
                                         (0.6, -14, -70, 50, -74, -1, -14, 24), (1.0, 22, -24, 24, -30, -8, -44, 80),
                                         (1.4, 52, -46, 20, -52, -14, -62, 112), (2.0, 62, -62, 26, -66, -17, -70, 126)):
    pose(death, t, arm_r=(ax, 0, az), arm_l=(lx, 0, -az), fore_r=(-20, 0, 0), fore_l=(-28, 0, 0),
         torso=(bow, 0, bow * 0.12), head=(0, 0, 0), drop=drop)
    legs(death, t, th, sh, th * 0.8, sh * 0.9, splay=12)
    death.key("tail_back", "rotation", t, (bow * 0.4, 0, 0))
    death.key("creel", "rotation", t, (bow * 0.3, 0, bow * 0.15))


def helmet_fall(t):
    start = R.point("torso", death, 0.95, (0, 56, -1))
    k = seg(t, 0.95, 1.55)
    end = (10.0, 11.0, -30.0)
    p = vlerp(start, end, k)
    y = lerp(start[1], end[1], k * k) + math.sin(math.pi * seg(t, 1.55, 1.8)) * 5
    return (p[0], y, p[2])


death.bake("helmet", "position", lambda t: (0, 0, 0) if t < 0.95 else R.offset_for("helmet", death, t, helmet_fall(t)),
           dt=0.05)
death.rot("helmet", (0, (0, 0, 0)), (0.25, (-30, 0, 8)), (0.95, (14, -10, -6)), (1.55, (-30, 30, 62)),
          (1.8, (-42, 36, 82)), (2.0, (-40, 36, 80)))
death.scl("orb", (0, (1, 1, 1)), (0.3, (2.4, 2.4, 2.4)), (0.5, (0.5, 0.5, 0.5)), (0.75, (1.8, 1.8, 1.8)),
          (1.0, (0.3, 0.3, 0.3)), (1.3, (1.0, 1.0, 1.0)), (1.7, (0.15, 0.15, 0.15)), (2.0, (0, 0, 0)))


def fallen(t):
    return smooth(seg(t, 0.45, 1.25))


rig_rod(death, lambda t: vlerp(hand(death, t), (30.0, 3.0, 14.0), fallen(t)),
        lambda t: vnorm(vlerp(direction(REST_AZ, 56), (0.25, 0.0, -1.0), fallen(t))))
rig_hook(death, lambda t: vlerp(dangle(death, t, t * 6, sway=2.0), (44.0, 3.0, -66.0), fallen(t)),
         lambda t: vnorm(vlerp(DOWN, (0.7, 0.0, -0.7), fallen(t))),
         sag_fn=lambda t: lerp(3, 40, fallen(t)))
death.cues.append({"at": 0.3, "name": "roar", "x": 0, "y": 4.0, "z": 0})
death.cues.append({"at": 1.55, "name": "clang", "x": 0.6, "y": 0.5, "z": 1.9})


def previews(only=None):
    mid, half = (0, 46, 0), 62
    if not only:
        me_preview.turnaround("cc_iron_angler", (0, 46, -12), 62, anim="idle", t=0.0)
    wide = ((0, 30, -60), 110)
    top = ((0, 0, -30), 180)
    shots = {
        "idle": ([0, 0.6, 1.2, 1.8], (0, 46, -20), 64, None, 60, 16),
        "spawn": ([0.3, 0.9, 1.3, 1.6, 2.4], mid, 66, None, 38, 18),
        "cast": ([0.5, 1.1, 1.3, 1.55, 2.0, 2.45, 2.8], wide[0], wide[1], top, 72, 16),
        "sweep_right": ([0.6, 1.2, 1.5, 1.9, 2.3, 2.9], (0, 20, -30), 130, top, 30, 26),
        "sweep_left": ([1.5, 2.2, 2.9], (0, 20, -30), 130, top, 30, 26),
        "lure": ([0.5, 1.1, 1.7, 2.2, 2.8], mid, 66, None, 42, 14),
        "net": ([0.5, 1.0, 1.35, 1.7, 2.6, 3.0], mid, 62, None, 40, 16),
        "death": ([0.3, 0.7, 1.1, 1.5, 2.0], (0, 34, -16), 62, None, 42, 20),
    }
    for name, (ts, centre, h, tv, yaw, pitch) in shots.items():
        if only and name not in only:
            continue
        me_preview.animation("cc_iron_angler", name, ts, centre, h, yaw=yaw, pitch=pitch, top=tv)


if __name__ == "__main__":
    R.export(visible_box=(24, 9, 3))
    args = sys.argv[1:]
    if "--no-preview" not in args:
        previews([x for x in args if not x.startswith("-")] or None)
