#!/usr/bin/env python3
"""Painted materials, shapes, and legs and arms that reach where they are told, shared by the Blood Night model
generators (gen_cc_bn_*.py).

Import this first: it sends the models to resources/models/bloodnight before the rig kit loads.
Running it on its own does nothing.
"""

import math
import os
import sys

os.environ.setdefault("ME_OUT", "bloodnight")
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import me_paint  # noqa: E402
from me_paint import mix, value_noise  # noqa: E402
from me_jail_kit import (SIDES, TAU, bob, hitbox_and_shadow, new_rig, octa, seq, side_box, wave)  # noqa: E402,F401
from me_boss_kit import keyed, times  # noqa: E402,F401
import me_preview  # noqa: E402
import me_rig  # noqa: E402
import me_validate  # noqa: E402
from me_rig import (Anim, IDENT, clamp, euler_from_matrix, euler_zyx, lerp, mat_mul, mat_t, mat_vec,  # noqa: E402,F401
                    seg, smooth, vadd, vlen, vmul, vnorm, vsub)


# name: (base rgb, style, emissive)
me_paint.MATERIALS.update({
    "bn_hide": ((33, 18, 20), "bn_hide", False),               # burnt skin, drawn tight over what is under it
    "bn_hide_dark": ((21, 12, 14), "bn_hide", False),
    "bn_ribs": ((27, 15, 17), "bn_ribs", False),               # the same skin where its ribs show through
    "bn_ribs_r": ((27, 15, 17), "bn_ribs_r", False),           # and where they run on round its right side,
    "bn_ribs_l": ((27, 15, 17), "bn_ribs_l", False),           # and its left
    "bn_knob": ((36, 23, 23), "bn_hide", False),               # bone standing up under that skin: its spine, its knuckles
    "bn_raw": ((84, 16, 20), "bn_cord", False),                # flesh laid open
    "bn_cord": ((46, 13, 16), "bn_cord", False),               # the same gone dark, where it wraps a joint
    "bn_gore": ((88, 8, 12), "bn_gore", False),                # wet blood
    "bn_horn_low": ((40, 28, 28), "bn_bone_clean", False),     # a spike: black at its root,
    "bn_horn": ((70, 54, 48), "bn_bone_clean", False),
    "bn_horn_tip": ((124, 106, 90), "bn_bone_clean", False),   # bone at its point
    "bn_bone": ((198, 184, 157), "bn_bone_low", False),        # pale bone standing: old blood round its foot
    "bn_claw": ((198, 184, 157), "bn_bone_high", False),       # pale bone hanging: old blood round its top
    "bn_ivory": ((196, 181, 152), "bn_bone_clean", False),
    "bn_tip": ((232, 222, 198), "bn_bone_clean", False),
    "bn_wet_tip": ((214, 198, 170), "bn_bone_low", False),     # the end of a claw, dipped in blood
    "bn_tooth_low": ((218, 205, 178), "bn_bone_low", False),
    "bn_tooth_high": ((218, 205, 178), "bn_bone_high", False),
    "bn_skull": ((76, 74, 78), "bn_plate", False),             # its head: bone burnt to a dark grey
    "bn_skull_dark": ((48, 46, 50), "bn_plate", False),
    "bn_void": ((9, 4, 7), "flat", False),
    "bn_gum": ((84, 14, 24), "flesh", False),
    "bn_coal": ((136, 18, 10), "bn_ember", True),              # the fire deep in its throat
    "bn_eye": ((255, 30, 20), "bn_spark", True),               # its eyes are red
    "bn_halo": ((126, 10, 8), "bn_halo", True),                # and so is the glow round each of them
    "bn_ball": ((172, 138, 116), "bn_ball", False),            # the white of an eye that is none any more
    "bn_iris": ((226, 22, 14), "bn_iris", True),               # and the red round its pupil
})


def _upright(face):
    return face not in ("up", "down")


def _sinew(c, base, w, h, face, rng, edge=(13, -15)):
    """Dark wet muscle: ropes running down it, clots, thin dull veins and a wet glint."""
    c.noise(rng, 7, 9)
    c.noise(rng, 3, 5)
    lean = rng.choice((-4, -3, 3, 4))
    start = -h
    while start < w + h:
        d = rng.choice((-11, -7, 6, 10))
        for y in range(h):
            if rng.random() < 0.9:
                c.add(start + y // lean, y, d)
        start += rng.randint(2, 4)
    for _ in range(w * h // 150 + 1):
        cx, cy, r = rng.randrange(w), rng.randrange(h), rng.choice((1, 1, 2))
        for dy in range(-r, r + 1):
            for dx in range(-r, r + 1):
                if dx * dx + dy * dy <= r * r:
                    c.blend(cx + dx, cy + dy, (12, 4, 7), 0.5)
    vein = mix(base, (190, 26, 30), 0.6)
    for _ in range(w * h // 240 + (1 if w * h > 90 else 0)):
        x, y = rng.randrange(w), rng.randrange(h)
        for _k in range(rng.randint(4, max(5, (w + h) // 3))):
            c.blend(x, y, vein, 0.7)
            x += rng.choice((-1, 0, 0, 1))
            y += rng.choice((0, 1, 1))
    if _upright(face):
        c.vgrad(9, -13)
    for _ in range(w * h // 120 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        c.blend(x, y, mix(base, (255, 150, 150), 0.6), 0.6)
        c.blend(x + 1, y, mix(base, (255, 120, 120), 0.4), 0.4)
    c.bevel(*edge)


def _cord(c, base, w, h, face, rng):
    """The same muscle where it wraps a joint: its edges are soft, so that it does not read as a block."""
    _sinew(c, base, w, h, face, rng, edge=(5, -7))


def _bone(c, base, w, h, face, rng, root=None):
    """Bone with growth lines and hairline cracks; root says which end the dried blood climbs from."""
    c.noise(rng, 6, 8)
    c.grain(rng, 4)
    if _upright(face):
        c.vgrad(10, -20)
        x = rng.randint(1, 3)
        while x < w:
            for y in range(h):
                if rng.random() < 0.75:
                    c.add(x, y, -13)
            x += rng.randint(3, 6)
    c.cracks(rng, w * h // 220 + (1 if w * h > 60 else 0))
    if root and _upright(face):
        for x in range(w):
            reach = h * rng.uniform(0.22, 0.5)
            for k in range(int(reach) + 1):
                y = h - 1 - k if root == "low" else k
                c.blend(x, y, (92, 14, 18), 0.9 * (1 - k / (reach + 1)) ** 0.8)
    c.bevel(16, -28)


def _bone_low(c, base, w, h, face, rng):
    _bone(c, base, w, h, face, rng, "low")


def _bone_high(c, base, w, h, face, rng):
    _bone(c, base, w, h, face, rng, "high")


def _plate(c, base, w, h, face, rng):
    """The bone of its skull, burnt to a dark grey: pitted, cracked, soot in its hollows and ash on its
    high places, with dried runs of blood from its upper edge. Its edges are left soft: it is bone, not
    metal."""
    c.noise(rng, 6, 9)
    c.noise(rng, 2.5, 5)
    c.grain(rng, 4)
    if _upright(face):
        c.vgrad(8, -12)
    for _ in range(w * h // 130 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        c.add(x, y, -22)
        c.add(x + 1, y + 1, 9)
    for _ in range(w * h // 110 + 1):                 # ash
        c.blend(rng.randrange(w), rng.randrange(h), (132, 128, 130), 0.3)
    c.cracks(rng, w * h // 160 + 1)
    if _upright(face):
        for _ in range(w // 5 + 1):
            if rng.random() < 0.6:
                x, n = rng.randrange(w), rng.randint(2, max(3, h // 2))
                for k in range(n):
                    c.blend(x, k, (96, 14, 18), 0.75 * (1 - k / (n + 1)))
    c.bevel(9, -15)


def _hide(c, base, w, h, face, rng):
    """Burnt skin drawn tight over what is under it: creases that run the length of the part, splits with a
    dull red deep in them, ash lying on it. Its edges are left soft, so that the pieces of a limb read as one
    thing and not as plates laid on each other."""
    c.noise(rng, 9, 7)
    c.noise(rng, 3.5, 5)
    if _upright(face):
        x = rng.randint(0, 3)
        while x < w:
            depth, at = rng.choice((-9, -6, 5)), x
            for y in range(h):
                if rng.random() < 0.86:
                    c.add(at, y, depth)
                if rng.random() < 0.12:
                    at += rng.choice((-1, 1))
            x += rng.randint(3, 7)
    seam = mix(base, (120, 22, 14), 0.75)
    for _ in range(w * h // 170 + 1):
        x, y = rng.randrange(w), rng.randrange(h)
        for _k in range(rng.randint(4, max(5, (w + h) // 3))):
            c.blend(x, y, seam, 0.5)
            c.blend(x + 1, y, (5, 2, 3), 0.35)
            x += rng.choice((-1, 0, 0, 1))
            y += rng.choice((0, 1, 1))
    for _ in range(w * h // 90 + 1):
        c.blend(rng.randrange(w), rng.randrange(h), (98, 88, 86), 0.25)
    if _upright(face):
        c.vgrad(6, -9)
    c.bevel(5, -7)


def _ribs(c, base, w, h, face, rng, fall=0):
    """That skin over a starved chest: the shadow between one rib and the next. On its front and its back
    they fall away from the middle, on its sides they run down toward the front. fall is for a piece that
    carries the front on round a corner: there they go on falling, toward the picture's left (-1) or its
    right (1), from as low as they had come at the edge of a front as wide as this piece."""
    _hide(c, base, w, h, face, rng)
    if not _upright(face):
        return
    shadow, gap, mid = (7, 3, 5), 6.5, (w - 1) / 2.0
    for k in range(int(h / gap) + 2):
        y0 = (k - 0.7) * gap + rng.uniform(-0.6, 0.6)
        for x in range(w):
            if fall:
                y = y0 + 0.26 * (w + (x if fall > 0 else w - 1 - x))
            elif face in ("north", "south"):
                y = y0 + 0.26 * abs(x - mid)
            else:
                y = y0 + 0.2 * (x if face == "east" else w - 1 - x)
            row = int(round(y))
            if rng.random() < 0.9:
                c.blend(x, row, shadow, 0.6)
                c.blend(x, row + 1, shadow, 0.26)
                c.add(x, row - 1, 9)
    if face == "north" and not fall:                # and the hollow down its breast bone
        for y in range(h):
            for x in (int(mid), int(mid) + 1):
                c.blend(x, y, shadow, 0.32)


def _ribs_r(c, base, w, h, face, rng):
    _ribs(c, base, w, h, face, rng, fall=-1)


def _ribs_l(c, base, w, h, face, rng):
    _ribs(c, base, w, h, face, rng, fall=1)


def _gore(c, base, w, h, face, rng):
    """Fresh blood: dark where it runs thick, with wet glints."""
    c.noise(rng, 5, 10)
    for _ in range(w // 3 + 1):
        x, n = rng.randrange(w), rng.randint(2, max(3, h))
        for k in range(n):
            c.blend(x, k, (50, 2, 6), 0.6)
    for _ in range(w * h // 40 + 1):
        c.blend(rng.randrange(w), rng.randrange(h), (236, 96, 86), 0.5)
    c.bevel(14, -20)


def _ember(c, base, w, h, face, rng):
    """Fire seen through a gap: mostly a deep red, flaring orange here and there."""
    hot, deep = mix(base, (255, 176, 70), 0.8), mix(base, (36, 2, 4), 0.75)
    n = value_noise(rng, w, h, 3.0)
    for y in range(h):
        for x in range(w):
            v = n[y * w + x]
            c.set(x, y, mix(base, hot, clamp(v * 1.3)) if v > 0 else mix(base, deep, clamp(-v * 1.5)))


def _spark(c, base, w, h, face, rng):
    """The light of an eye: its own colour, hotter in the middle."""
    hot = mix(base, (255, 214, 170), 0.5)
    for y in range(h):
        for x in range(w):
            d = math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 2
            c.set(x, y, mix(hot, base, clamp(d * 0.9)))


def _halo(c, base, w, h, face, rng):
    """The glow round that light: bright next to it, dying into the dark of the socket."""
    near, far = mix(base, (255, 64, 40), 0.55), mix(base, (12, 6, 8), 0.8)
    for y in range(h):
        for x in range(w):
            d = math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 2
            c.set(x, y, mix(near, far, clamp((d - 0.2) * 1.3)))


def _ball(c, base, w, h, face, rng):
    """The ball of an eye: a sick yellow, raw toward its edges, with burst veins running in from them."""
    c.noise(rng, 4, 8)
    for y in range(h):
        for x in range(w):
            d = math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 2
            c.blend(x, y, (104, 30, 26), clamp((d - 0.5) * 0.9))
    for _ in range((w + h) // 3 + 1):
        a = rng.uniform(0, TAU)
        x, y, n = w / 2 + math.cos(a) * w * 0.6, h / 2 + math.sin(a) * h * 0.6, rng.randint(3, max(4, (w + h) // 3))
        for k in range(n):
            c.blend(int(x), int(y), (166, 10, 12), 0.85 * (1 - k / (n + 1)))
            a = math.atan2(h / 2 - y, w / 2 - x) + rng.uniform(-1.0, 1.0)
            x, y = x + math.cos(a), y + math.sin(a)


def _iris(c, base, w, h, face, rng):
    """Threads of red light running out from its middle: hottest there, nearly black at the rim."""
    hot, rim = mix(base, (255, 176, 92), 0.75), mix(base, (22, 2, 4), 0.8)
    threads = [rng.uniform(-1, 1) for _ in range(26)]
    for y in range(h):
        for x in range(w):
            dx, dy = (x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5
            d = math.hypot(dx, dy) * 2
            thread = threads[int((math.atan2(dy, dx) / TAU + 0.5) * len(threads)) % len(threads)]
            col = mix(hot, base, clamp(d * 2.0)) if d < 0.5 else mix(base, rim, clamp((d - 0.5) * 1.7))
            c.set(x, y, mix(col, hot if thread > 0 else rim, abs(thread) * 0.35))


_STYLES = {"bn_sinew": _sinew, "bn_cord": _cord, "bn_bone_low": _bone_low, "bn_bone_high": _bone_high,
           "bn_bone_clean": _bone, "bn_plate": _plate, "bn_hide": _hide, "bn_ribs": _ribs, "bn_ribs_r": _ribs_r,
           "bn_ribs_l": _ribs_l, "bn_gore": _gore,
           "bn_ember": _ember, "bn_spark": _spark, "bn_halo": _halo, "bn_ball": _ball, "bn_iris": _iris}
_previous = me_paint.paint


def _paint(mat, w, h, face, rng):
    base, style, _ = me_paint.MATERIALS[mat]
    if style not in _STYLES:
        return _previous(mat, w, h, face, rng)
    c = me_paint.Canvas(w, h, base)
    _STYLES[style](c, base, w, h, face, rng)
    return c


me_paint.paint = _paint


def _atlases(name, cubes, share=False):
    """As me_paint.build_atlases, but a model this big may use a 1024 px sheet to keep its detail."""
    hidden = ("hitbox", "shadow")
    canon, alias = {}, {}
    if share:
        for bone, c in cubes:
            if bone.name in hidden:
                continue
            sig = (tuple(round(c["to"][i] - c["from"][i], 2) for i in range(3)), c["mat"],
                   tuple(sorted(c["faces"].items())))
            alias[c["seed"]] = canon.setdefault(sig, c["seed"])
    for density in (2.0, 1.5, 1.0):
        for size in (512, 1024):
            groups = ([], [])
            for bone, c in cubes:
                if bone.name in hidden or alias.get(c["seed"], c["seed"]) != c["seed"]:
                    continue
                for face in me_paint.FACES:
                    mat = c["faces"].get(face, c["mat"])
                    fw, fh = me_paint.face_size(face, c)
                    w, h = max(1, int(round(fw * density))), max(1, int(round(fh * density)))
                    groups[1 if me_paint.MATERIALS[mat][2] else 0].append(((c["seed"], face, mat), w, h))
            placed = [me_paint._pack(g, size) for g in groups]
            if all(p is not None for p in placed):
                result = me_paint._render(name, cubes, size, density, groups, placed)
                for seed, first in alias.items():
                    result[2][seed] = result[2][first]
                return result
    raise RuntimeError("atlas does not fit for " + name)


me_paint.build_atlases = _atlases


# ---------------------------------------------------------------------------
# shapes
# ---------------------------------------------------------------------------
AXES = {"+x": (0, 1), "-x": (0, -1), "+y": (1, 1), "-y": (1, -1), "+z": (2, 1), "-z": (2, -1)}
GROWN = HUNG = LAID = ("bn_horn_low", "bn_horn", "bn_horn_tip")    # a spike: black at its root, bone at its point
BLADE = ("bn_claw", "bn_ivory", "bn_tip", "bn_wet_tip")            # a long claw, its end dipped in blood


def thorn(R, bone, base, length, width, way="+y", rot=None, mats=None, depth=None, cuts=(0.5, 0.8),
          slim=(1.0, 0.62, 0.3)):
    """A spike growing from base along one axis in three shrinking pieces. rot = (axis, degrees) leans
    all of it about its base; depth makes it a blade (width across, depth the other way)."""
    axis, sign = AXES[way]
    if mats is None:
        mats = GROWN if way == "+y" else HUNG if way == "-y" else LAID
    a, b = [k for k in range(3) if k != axis]
    marks = (0.0,) + tuple(cuts) + (1.0,)
    for i in range(3):
        lo, hi = [0.0, 0.0, 0.0], [0.0, 0.0, 0.0]
        lo[axis] = base[axis] + sign * marks[i] * length
        hi[axis] = base[axis] + sign * (marks[i + 1] * length + (0.5 if i < 2 else 0.0))
        lo[a], hi[a] = base[a] - width * slim[i] / 2, base[a] + width * slim[i] / 2
        d = (depth or width) * slim[i]
        lo[b], hi[b] = base[b] - d / 2, base[b] + d / 2
        R.box(bone, lo, hi, mats[i], rot=rot, origin=base)


def horn(R, bone, base, pieces, axis="z", sign=1, mats=GROWN):
    """A horn that curls: each (length, width) piece leans a further 22.5 degrees about the axis, so three
    pieces end at 45. sign picks the way it curls."""
    x, y, z = base
    for i, (length, width) in enumerate(pieces):
        deg = 22.5 * i * sign
        rot = (axis, deg) if i else None
        R.box(bone, (x - width / 2, y - (0.8 if i else 0), z - width / 2), (x + width / 2, y + length, z + width / 2),
              mats[min(i, len(mats) - 1)], rot=rot, origin=(x, y, z))
        r = math.radians(deg)
        if axis == "z":
            x, y = x - math.sin(r) * length, y + math.cos(r) * length
        else:
            y, z = y + math.cos(r) * length, z + math.sin(r) * length


def turned(origin, offset, axis, deg):
    """Where a point `offset` away from origin ends up once a cube turned (axis, deg) about origin carries it."""
    m = euler_zyx(*(deg if a == axis else 0.0 for a in "xyz"))
    return vadd(origin, mat_vec(m, offset))


def claw(R, bone, base, pieces, axis="x", sign=-1, mats=HUNG):
    """A hanging claw that curls: each (length, width) piece turns a further 22.5 degrees about the axis, up
    to the 45 a cube may have; pieces after the third run straight on.
    About x, sign -1 curls it backward (+z) and +1 forward; about z, sign +1 curls it to the right (+x)."""
    x, y, z = base
    for i, (length, width) in enumerate(pieces):
        deg = 22.5 * min(i, 2) * sign
        R.box(bone, (x - width / 2, y - length, z - width / 2), (x + width / 2, y + (0.8 if i else 0), z + width / 2),
              mats[min(i, len(mats) - 1)], rot=(axis, deg) if i else None, origin=(x, y, z))
        r = math.radians(deg)
        if axis == "x":
            y, z = y - math.cos(r) * length, z - math.sin(r) * length
        else:
            x, y = x + math.sin(r) * length, y - math.cos(r) * length


def toe(R, bone, base, length, width, height, deg=0.0, nail=8.0, mat="bn_hide_dark"):
    """A toe lying forward (-z) from base (the middle of its back end), turned deg about the upright axis
    (positive turns its tip to the model's left), with a claw on its tip."""
    x, y, z = base
    rot = ("y", deg) if deg else None
    R.box(bone, (x - width / 2, y - height / 2, z - length), (x + width / 2, y + height / 2, z + 0.5), mat,
          rot=rot, origin=base)
    r = math.radians(deg)
    tip = (x - math.sin(r) * (length - 0.6), y - height * 0.1, z - math.cos(r) * (length - 0.6))
    thorn(R, bone, tip, nail, width * 0.78, "-z", rot=rot, mats=HUNG, depth=height * 0.8)


def tooth(R, bone, at, length, way="-y", width=1.7, depth=1.5):
    """A needle tooth hanging from ('-y') or standing on ('+y') the point at."""
    sign = AXES[way][1]
    x, y, z = at
    cut = y + sign * length * 0.58
    R.box(bone, (x - width / 2, y, z - depth / 2), (x + width / 2, cut, z + depth / 2),
          "bn_tooth_low" if sign > 0 else "bn_tooth_high")
    R.box(bone, (x - width * 0.3, cut - sign * 0.3, z - depth * 0.3),
          (x + width * 0.3, y + sign * length, z + depth * 0.3), "bn_tip")


def crack(R, bone, points, face, width=1.3, proud=0.35, mat="bn_coal"):
    """A glowing split: straight runs between the points, lying on the face that looks along `face`
    ('-z', '+x', ...). Give it runs that follow one axis at a time."""
    axis, sign = AXES[face]
    for a, b in zip(points, points[1:]):
        lo = [min(a[i], b[i]) - width / 2 for i in range(3)]
        hi = [max(a[i], b[i]) + width / 2 for i in range(3)]
        lo[axis], hi[axis] = sorted((a[axis] - sign * 0.5, a[axis] + sign * proud))
        R.box(bone, lo, hi, mat)


# ---------------------------------------------------------------------------
# rest poses
# ---------------------------------------------------------------------------
def _parent_frame(R, bone):
    b = R.bones[bone]
    return R.transform(b.parent.name)[0] if b.parent else IDENT


def point_down(R, bone, direction, yaw=False):
    """Sets the bone's rest turn so that what is built hanging below its pivot points along direction (given
    in the model's own axes, whatever the parents do). The turn is a pitch and a roll, so that a rotation
    key's x always swings the part backward and its z swings it to the model's right. yaw=True uses a pitch
    and a yaw instead, for parts that lie nearly flat."""
    d = vnorm(mat_vec(mat_t(_parent_frame(R, bone)), vnorm(direction)))
    if yaw:
        pitch = math.degrees(math.acos(clamp(-d[1], -1.0, 1.0)))
        R.bones[bone].rotation = (pitch, math.degrees(math.atan2(-d[0], -d[2])), 0.0)
    else:
        R.bones[bone].rotation = (math.degrees(math.asin(clamp(-d[2], -1.0, 1.0))), 0.0,
                                  math.degrees(math.atan2(d[0], -d[1])))


def point_up(R, bone, direction):
    """The same for what is built standing above its pivot."""
    point_down(R, bone, (-direction[0], -direction[1], -direction[2]))


def upright(R, bone, pitch=0.0, roll=0.0):
    """Sets the bone's rest turn so that it stands square to the model however its parents lean; pitch then
    bows it forward and roll lifts its right side."""
    R.bones[bone].rotation = euler_from_matrix(mat_mul(mat_t(_parent_frame(R, bone)), euler_zyx(-pitch, 0, roll)))


def twist(R, bone, degrees):
    """Turns the bone's rest pose about its own upright axis, after point_down has aimed it. A rotation
    key's x still bends it about the x axis it was built on."""
    b = R.bones[bone]
    b.rotation = euler_from_matrix(mat_mul(euler_zyx(*b.rotation), euler_zyx(0, degrees, 0)))


def shift(R, name, d):
    """Moves a bone and everything hanging from it."""
    for n in R.subtree(name):
        b = R.bones[n]
        b.pivot = vadd(b.pivot, d)
        for c in b.cubes:
            for key in ("from", "to", "origin"):
                c[key] = vadd(c[key], d)


# ---------------------------------------------------------------------------
# poses
# ---------------------------------------------------------------------------
def merge(*poses):
    out = {}
    for p in poses:
        out.update(p)
    return out


def moved(right=0.0, up=0.0, forward=0.0):
    """A position key given as the way the bone should visibly go."""
    return (-right, up, -forward)


def envelope(t, t0, t1, fade=0.15):
    """0 outside [t0, t1], 1 inside, with soft ends."""
    return smooth(seg(t, t0, t0 + fade)) * (1 - smooth(seg(t, t1 - fade, t1)))


# ---------------------------------------------------------------------------
# legs that stay where the feet are put
# ---------------------------------------------------------------------------
def _solve3(fn, v, tol=0.03, rounds=16):
    """Damped Newton for three unknowns and three equations."""
    v = list(v)
    r = fn(v)
    err = sum(x * x for x in r)
    damp = 1e-3
    for _ in range(rounds):
        if err < tol * tol:
            break
        cols = []
        for i in range(3):
            w = list(v)
            w[i] += 0.5
            ri = fn(w)
            cols.append([(ri[k] - r[k]) / 0.5 for k in range(3)])
        jtj = [[sum(cols[i][k] * cols[j][k] for k in range(3)) for j in range(3)] for i in range(3)]
        jtr = [sum(cols[i][k] * r[k] for k in range(3)) for i in range(3)]
        better = False
        for _try in range(6):
            a = [[jtj[i][j] + (damp * (1 + jtj[i][i]) if i == j else 0.0) for j in range(3)] for i in range(3)]
            det = (a[0][0] * (a[1][1] * a[2][2] - a[1][2] * a[2][1]) - a[0][1] * (a[1][0] * a[2][2] - a[1][2] * a[2][0])
                   + a[0][2] * (a[1][0] * a[2][1] - a[1][1] * a[2][0]))
            if abs(det) < 1e-12:
                damp *= 10
                continue
            b = [-x for x in jtr]
            step = []
            for i in range(3):
                m = [row[:] for row in a]
                for k in range(3):
                    m[k][i] = b[k]
                step.append((m[0][0] * (m[1][1] * m[2][2] - m[1][2] * m[2][1])
                             - m[0][1] * (m[1][0] * m[2][2] - m[1][2] * m[2][0])
                             + m[0][2] * (m[1][0] * m[2][1] - m[1][1] * m[2][0])) / det)
            big = max(abs(x) for x in step)
            if big > 30:
                step = [x * 30 / big for x in step]
            trial = [v[i] + step[i] for i in range(3)]
            rt = fn(trial)
            et = sum(x * x for x in rt)
            if et < err:
                v, r, err, better = trial, rt, et, True
                damp = max(1e-6, damp * 0.4)
                break
            damp *= 8
        if not better:
            break
    return v, math.sqrt(err)


def _straightest(R, upper, lower, tip, sign):
    """The key (about x, on the lower bone) that stretches a limb of two bones out as far as it goes: the
    joint must not be turned past it."""
    root = R.point(upper, None, 0, R.bones[upper].pivot)
    best, at = -1.0, 0.0
    for i in range(0, 171):
        probe = Anim("probe", 1.0, "once", True)
        probe.key(lower, "rotation", 0, (sign * i, 0, 0))
        d = vlen(vsub(R.point(lower, probe, 0, tip), root))
        if d > best:
            best, at = d, float(sign * i)
    return at


class Leg:
    """A thigh, a shin, a foot (the long bone above the toes) and the toes. solve() turns them so that the
    ball of the foot stands on a spot, with the foot and toes at a chosen slope."""

    def __init__(self, R, side, thigh, shin, foot, toes):
        self.R, self.side = R, side
        self.thigh, self.shin, self.foot, self.toes = thigh, shin, foot, toes
        self.ankle = R.bones[foot].pivot
        self.ball = R.bones[toes].pivot
        self.home = R.point(toes, None, 0, self.ball)
        self.foot_rest = R.transform(foot)[0]
        self.toes_rest = R.transform(toes)[0]
        self.straight = _straightest(R, thigh, shin, self.ankle, -1)
        self.guess = (0.0, 0.0, 0.0)
        self.last = {}

    def solve(self, probe, ball, heel=0.0, droop=0.0):
        """heel > 0 lifts the heel (the foot tips forward over its ball); droop > 0 points the toes down.
        Keys go on probe at time 0. Returns ({bone: rotation key}, how far the ball misses)."""
        R = self.R
        foot_m = mat_mul(euler_zyx(-heel, 0, 0), self.foot_rest)
        toes_m = mat_mul(euler_zyx(-droop, 0, 0), self.toes_rest)
        want = vsub(ball, mat_vec(foot_m, vsub(self.ball, self.ankle)))

        def miss(v):
            probe.key(self.thigh, "rotation", 0, (v[0], 0, v[1]))
            probe.key(self.shin, "rotation", 0, (v[2], 0, 0))
            return vsub(R.point(self.shin, probe, 0, self.ankle), want)

        v, err = _solve3(miss, self.guess)
        if v[2] < self.straight - 1:  # the knee has folded the wrong way: look again from a bent leg
            v, err = _solve3(miss, (v[0], v[1], self.straight + 60.0))
        miss(v)
        self.guess = tuple(v)
        keys = {self.thigh: (v[0], 0.0, v[1]), self.shin: (v[2], 0.0, 0.0)}
        keys[self.foot] = R.keys_for_world_matrix(self.foot, probe, 0, foot_m, self.last.get(self.foot))
        probe.key(self.foot, "rotation", 0, keys[self.foot])
        keys[self.toes] = R.keys_for_world_matrix(self.toes, probe, 0, toes_m, self.last.get(self.toes))
        self.last = keys
        return keys, err

    def reset(self):
        self.guess, self.last = (0.0, 0.0, 0.0), {}


def plant(R, a, legs, feet=None, dt=0.05, loop=False, drivers=("root", "turn", "hips"), tol=0.6):
    """Bakes the legs so that each foot is where feet[side](t) -> (ball, heel, droop) puts it (where it stands
    at rest if it has no entry), whatever the hips do in this animation. Returns the worst miss in units."""
    grid = times(a, dt)
    tables, worst = {}, 0.0
    for leg in legs:
        leg.reset()
    for t in grid:
        probe = Anim("probe", 1.0, "once", True)
        for bone in drivers:
            for channel in ("rotation", "position", "scale"):
                if (bone, channel) in a.channels:
                    probe.key(bone, channel, 0, a.value(bone, channel, t))
        for leg in legs:
            ball, heel, droop = feet[leg.side](t) if feet and leg.side in feet else (leg.home, 0.0, 0.0)
            keys, err = leg.solve(probe, ball, heel, droop)
            worst = max(worst, err)
            for bone, value in keys.items():
                tables.setdefault(bone, {})[round(t, 4)] = value
    for bone, table in tables.items():
        if loop:
            _close_loop(table, grid)
        a.bake(bone, "rotation", lambda t, table=table: table[round(t, 4)], dt=dt, tol=tol)
    plant.between = (0.0, None)                    # how far a foot strays between two keys
    for leg in legs:
        for t in grid[:-1]:
            half = t + dt / 2
            ball = feet[leg.side](half)[0] if feet and leg.side in feet else leg.home
            off = vlen(vsub(R.point(leg.toes, a, half, leg.ball), ball))
            if off > plant.between[0]:
                plant.between = (off, (leg.side, round(half, 3)))
    return worst


def pose_point(R, pose, bone, v):
    """Where a point built on a bone ends up in a pose."""
    a = Anim("probe", 1.0, "once", True)
    for key, value in pose.items():
        name, _, kind = key.partition("@")
        if isinstance(value, (int, float)):
            value = (value, value, value)
        a.key(name, {"": "rotation", "p": "position", "s": "scale"}[kind], 0, value)
    return R.point(bone, a, 0, v)


def cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def axis_turn(axis, deg):
    """The matrix of a right handed turn of deg degrees about an axis."""
    x, y, z = vnorm(axis)
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    k = 1 - c
    return ((c + x * x * k, x * y * k - z * s, x * z * k + y * s),
            (y * x * k + z * s, c + y * y * k, y * z * k - x * s),
            (z * x * k - y * s, z * y * k + x * s, c + z * z * k))


def dot(a, b):
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def frame(first, second):
    """The matrix whose columns are two unit vectors square to each other and the one square to both."""
    third = cross(first, second)
    return tuple((first[i], second[i], third[i]) for i in range(3))


def blend(a, b, k):
    """Part of the way (k from 0 to 1) from one turn to another, both given as matrices."""
    if k <= 0.0:
        return a
    if k >= 1.0:
        return b
    m = [[a[r][c] + (b[r][c] - a[r][c]) * k for c in range(3)] for r in range(3)]
    x = vnorm((m[0][0], m[1][0], m[2][0]))
    y = (m[0][1], m[1][1], m[2][1])
    return frame(x, vnorm(vsub(y, vmul(x, dot(x, y)))))


def carried(a, b, v):
    """v after the shortest turn that takes direction a onto direction b."""
    axis = cross(a, b)
    if vlen(axis) < 1e-6:
        return v
    return mat_vec(axis_turn(axis, math.degrees(math.atan2(vlen(axis), dot(a, b)))), v)


def nearest_key(R, bone, euler, prev=None):
    """The rotation key for a bone turned to an Euler triple. The same turn can be written two ways: this
    takes the one nearest the key before it, so that a run of keys never spins the long way round."""
    prev = prev or (0.0, 0.0, 0.0)
    best = None
    for way in (euler, (euler[0] + 180.0, 180.0 - euler[1], euler[2] + 180.0)):
        key = R.keys_for_euler(bone, way)
        key = tuple(me_rig.unwrap(key[i], prev[i]) for i in range(3))
        off = sum(abs(key[i] - prev[i]) for i in range(3))
        if best is None or off < best[0]:
            best = (off, key)
    return best[1]


def key_for_world(R, bone, probe, world, prev=None):
    """nearest_key for a bone that is to have a matrix in the world, under whatever probe does to its parents."""
    pm, _ = R.parent_frame(bone, probe, 0)
    cols = [vnorm(tuple(pm[r][c] for r in range(3))) for c in range(3)]
    inv = tuple(tuple(cols[r][c] for c in range(3)) for r in range(3))      # rows = the parent's axes
    return nearest_key(R, bone, euler_from_matrix(mat_mul(inv, world)), prev)


class Arm:
    """An upper arm, a forearm and a hand. The elbow is a true hinge, square to both bones as they are at
    rest, whichever way the forearm bone itself was turned to build it. solve() works out exactly how to
    turn the upper arm and bend the elbow so that the wrist is on a spot.

    Which way the elbow points is not left to chance: it is carried round smoothly from one way of reaching
    to the next (out when the arm hangs, out and up when it reaches forward, back and up when it is flung
    wide, forward and up when it crosses the body), so the arm never flips, and at rest it is exactly as built.
    The one way of reaching where that breaks down is in behind its own spine."""

    FOLD = 150.0                                   # an elbow closes this far from straight and no further

    def __init__(self, R, side, shoulder, arm, fore, hand):
        self.R, self.side = R, side
        s = 1.0 if side == "r" else -1.0
        self.shoulder, self.arm, self.fore, self.hand = shoulder, arm, fore, hand
        self.elbow = R.bones[fore].pivot
        self.wrist = R.bones[hand].pivot
        self.rest, m_fore = R.transform(arm)[0], R.transform(fore)[0]
        joint = R.point(arm, None, 0, R.bones[arm].pivot)
        elbow = R.point(arm, None, 0, self.elbow)
        self.home = R.point(fore, None, 0, self.wrist)
        upper, lower = vnorm(vsub(elbow, joint)), vnorm(vsub(self.home, elbow))
        hinge = vnorm(cross(upper, lower))
        self.axis = mat_vec(mat_t(self.rest), hinge)                        # the hinge, as the upper arm sees it
        self.local = mat_mul(mat_t(self.rest), m_fore)                      # the forearm at rest, likewise
        self.built = mat_t(frame(upper, hinge))
        self.bent = math.degrees(math.acos(clamp(dot(upper, lower), -1.0, 1.0)))
        self.upper, self.lower = vlen(vsub(elbow, joint)), vlen(vsub(self.home, elbow))
        self.length = self.upper + self.lower
        self.near = math.sqrt(self.upper ** 2 + self.lower ** 2
                              - 2 * self.upper * self.lower * math.cos(math.radians(180 - self.FOLD)))
        self.middle = vnorm((0.8 * s, 0.0, -0.6))                           # the middle of where it reaches: out and ahead
        self.pointing = vnorm((0.6 * s, 0.6, 0.8))                          # its elbow when it reaches there: out, back, up
        line = vnorm(vsub(self.home, joint))
        pole = vnorm(vsub(vsub(elbow, joint), vmul(line, dot(line, vsub(elbow, joint)))))
        self.bias = 0.0
        field = self.aside(line)
        self.bias = math.degrees(math.atan2(dot(cross(field, pole), line), dot(field, pole)))
        self.last_arm = self.last = self.last_hand = None

    def aside(self, line, roll=0.0):
        """The way the elbow stands off the line from shoulder to wrist."""
        v = carried(self.middle, line, self.pointing)
        if self.bias or roll:
            v = mat_vec(axis_turn(line, self.bias + roll), v)
        return vnorm(vsub(v, vmul(line, dot(v, line))))

    def bend(self, flex, prev=(0.0, 0.0, 0.0)):
        """The forearm's rotation key for an elbow bent flex degrees further than at rest (less if negative:
        -self.bent is a straight arm)."""
        return nearest_key(self.R, self.fore, euler_from_matrix(mat_mul(axis_turn(self.axis, flex), self.local)), prev)

    def solve(self, probe, spot, roll=0.0, pole=None):
        """Keys go on probe at time 0. roll swings the elbow round the line from shoulder to wrist; pole, a
        direction in the world, says outright which way the elbow is to stand off that line instead.
        Returns ({bone: rotation key}, how far out of reach the spot is)."""
        R = self.R
        joint = R.point(self.arm, probe, 0, R.bones[self.arm].pivot)
        to = vsub(spot, joint)
        far = vlen(to)
        l1, l2 = self.upper, self.lower
        d = clamp(far, self.near, (l1 + l2) * 0.999)
        line = vnorm(to)
        aside = self.aside(line, roll)
        if pole is not None:
            off = vsub(pole, vmul(line, dot(pole, line)))
            if vlen(off) > 1e-4:
                aside = vnorm(off)
        ca = clamp((l1 * l1 + d * d - l2 * l2) / (2 * l1 * d), -1.0, 1.0)
        upper = vadd(vmul(line, ca), vmul(aside, math.sqrt(1 - ca * ca)))
        world = mat_mul(mat_mul(frame(upper, vnorm(cross(aside, line))), self.built), self.rest)
        key = key_for_world(R, self.arm, probe, world, self.last_arm)
        probe.key(self.arm, "rotation", 0, key)
        inner = math.degrees(math.acos(clamp((l1 * l1 + l2 * l2 - d * d) / (2 * l1 * l2), -1.0, 1.0)))
        self.last = self.bend(180.0 - inner - self.bent, self.last or (0.0, 0.0, 0.0))
        self.last_arm = key
        return {self.arm: key, self.fore: self.last}, abs(far - d)

    def reset(self):
        self.last_arm = self.last = self.last_hand = None


def _close_loop(table, grid):
    """The last key of a loop is made the same as its first, unless the same pose is only written another way."""
    first, last = table[round(grid[0], 4)], table[round(grid[-1], 4)]
    if max(abs(first[i] - last[i]) for i in range(3)) < 20.0:
        table[round(grid[-1], 4)] = first


def reach(R, a, arms, paths, dt=0.05, drivers=("root", "turn", "hips", "belly", "chest"), rolls=None, tol=0.6,
          loop=False, hands=None, poles=None):
    """Bakes the arms so that each wrist is where paths[side](t) puts it, whatever the body does in this
    animation. rolls[side](t) may swing the elbow round, or poles[side](t) gives the way it is to point.
    hands[side](t) -> (matrix, how firmly from 0 to 1) keeps a hand turned that way in the world (flat on
    the floor, say) whatever the arm above it does. Returns the worst miss in units."""
    tables, worst = {}, 0.0
    grid = times(a, dt)
    reach.jump = (0.0, None)
    for arm in arms:
        arm.reset()
    for t in grid:
        for arm in arms:
            if arm.side not in paths:
                continue
            probe = Anim("probe", 1.0, "once", True)
            for bone in tuple(drivers) + (arm.shoulder,):
                for channel in ("rotation", "position", "scale"):
                    if (bone, channel) in a.channels:
                        probe.key(bone, channel, 0, a.value(bone, channel, t))
            roll = rolls[arm.side](t) if rolls and arm.side in rolls else 0.0
            before = (arm.last_arm, arm.last)
            pole = poles[arm.side](t) if poles and arm.side in poles else None
            keys, err = arm.solve(probe, paths[arm.side](t), roll, pole)
            if err > worst:
                worst, reach.at = err, (arm.side, round(t, 2))
            for was, bone in zip(before, (arm.arm, arm.fore)):              # the fastest any joint turns in one step
                if was is not None:
                    turn = max(abs(keys[bone][i] - was[i]) for i in range(3))
                    if turn > reach.jump[0]:
                        reach.jump = (turn, (bone, round(t, 2)))
            if hands and arm.side in hands:
                want, firm = hands[arm.side](t)
                own = a.value(arm.hand, "rotation", t) if (arm.hand, "rotation") in a.channels else (0.0, 0.0, 0.0)
                if firm > 0.0:
                    probe.key(arm.fore, "rotation", 0, keys[arm.fore])
                    probe.key(arm.hand, "rotation", 0, own)
                    free = R.transform(arm.hand, probe, 0)[0]
                    own = key_for_world(R, arm.hand, probe, blend(free, want, firm), arm.last_hand or own)
                keys[arm.hand] = arm.last_hand = own
            for bone, value in keys.items():
                tables.setdefault(bone, {})[round(t, 4)] = value
    for bone, table in tables.items():
        if loop:
            _close_loop(table, grid)
        a.bake(bone, "rotation", lambda t, table=table: table[round(t, 4)], dt=dt, tol=tol)
    reach.between = (0.0, None)                    # and how far a wrist strays between two keys
    for arm in arms:
        if arm.side in paths:
            for t in grid[:-1]:
                half = t + dt / 2
                off = vlen(vsub(R.point(arm.fore, a, half, arm.wrist), paths[arm.side](half)))
                if off > reach.between[0]:
                    reach.between = (off, (arm.side, round(half, 3)))
    return worst


# ---------------------------------------------------------------------------
# pose to pose, without the overshoot of a plain spline
# ---------------------------------------------------------------------------
def _mono(ts, vs):
    """Slopes of a monotone cubic through (ts, vs): it never swings past a key and it stops at each turn."""
    n = len(ts)
    m = [0.0] * n
    if n < 3:
        return m
    h = [ts[i + 1] - ts[i] for i in range(n - 1)]
    d = [(vs[i + 1] - vs[i]) / h[i] for i in range(n - 1)]
    for i in range(1, n - 1):
        if d[i - 1] * d[i] > 0:
            w1, w2 = 2 * h[i] + h[i - 1], h[i] + 2 * h[i - 1]
            m[i] = (w1 + w2) / (w1 / d[i - 1] + w2 / d[i])
    return m


class Curve:
    """A smooth run through [(time, number or tuple)] that eases in and out and never overshoots a key."""

    def __init__(self, points):
        points = sorted(points, key=lambda p: p[0])
        self.ts = [float(p[0]) for p in points]
        self.scalar = isinstance(points[0][1], (int, float))
        rows = [(float(p[1]),) if self.scalar else tuple(float(x) for x in p[1]) for p in points]
        self.vs = [list(v) for v in zip(*rows)]
        self.ms = [_mono(self.ts, v) for v in self.vs]

    def __call__(self, t):
        ts = self.ts
        if t <= ts[0]:
            out = [v[0] for v in self.vs]
        elif t >= ts[-1]:
            out = [v[-1] for v in self.vs]
        else:
            i = 0
            while ts[i + 1] < t:
                i += 1
            h = ts[i + 1] - ts[i]
            u = (t - ts[i]) / h
            u2, u3 = u * u, u * u * u
            out = [(2 * u3 - 3 * u2 + 1) * v[i] + (u3 - 2 * u2 + u) * h * m[i] + (-2 * u3 + 3 * u2) * v[i + 1]
                   + (u3 - u2) * h * m[i + 1] for v, m in zip(self.vs, self.ms)]
        return out[0] if self.scalar else tuple(out)


def _split(key):
    if key.endswith("@p"):
        return key[:-2], "position", (0.0, 0.0, 0.0)
    if key.endswith("@s"):
        return key[:-2], "scale", (1.0, 1.0, 1.0)
    return key, "rotation", (0.0, 0.0, 0.0)


FINE = {"rotation": 0.7, "position": 0.2, "scale": 0.012}


def flow(a, frames, lag=None, dt=0.05):
    """frames: [(time, pose)], poses as for seq. Unlike seq the parts ease from pose to pose without
    swinging past them. lag: {start of a bone's name: seconds}: those parts run that much behind the rest
    (ahead if negative), which is what makes a body look heavy; they still start and finish on time."""
    every = []
    for _, pose in frames:
        every += [k for k in pose if k not in every]
    length = a.length
    for key in every:
        bone, channel, rest = _split(key)
        points = []
        for t, pose in frames:
            value = pose.get(key, rest)
            if isinstance(value, (int, float)):
                value = (value, value, value)
            points.append((t, value))
        curve = Curve(points)
        delay = 0.0
        for prefix, d in (lag or {}).items():
            if bone.startswith(prefix):
                delay = d
        delay = max(-length / 10, min(length / 10, delay))

        def fn(t, curve=curve, delay=delay):
            return curve(t - delay * (1 - (2 * t / length - 1) ** 4))
        a.bake(bone, channel, fn, dt=dt, tol=FINE[channel])


def shake(a, bone, amp, rate, t0, t1, seed=0.0, channel="rotation", dt=1 / 30.0, fade=0.15):
    """Adds a tremble of amp (per axis) to what the bone already does between t0 and t1."""
    keys = list(a.channels.get((bone, channel), []))
    rest = (1.0, 1.0, 1.0) if channel == "scale" else (0.0, 0.0, 0.0)

    def fn(t):
        base = me_rig.sample_keys(keys, t, rest)
        e = envelope(t, t0, t1, fade)
        return tuple(base[i] + amp[i] * e * math.sin(TAU * rate * (1 + 0.17 * i) * t + seed + 1.9 * i) for i in range(3))
    a.bake(bone, channel, fn, dt=dt, tol=FINE[channel] * 0.5)


def _rest(channel):
    return (1.0, 1.0, 1.0) if channel == "scale" else (0.0, 0.0, 0.0)


def _chance(seed, i):
    """A number from -1 to 1 that is the same every time for the same seed and step."""
    x = math.sin(seed * 12.9898 + i * 78.233) * 43758.5453
    return 2.0 * (x - math.floor(x)) - 1.0


def jitter(a, bone, amp, t0, t1, seed=0.0, channel="rotation", step=0.05, fade=0.1):
    """Throws the bone somewhere new every `step` seconds between t0 and t1, on top of what it already does:
    a shaking too fast for the eye to follow."""
    keys = list(a.channels.get((bone, channel), []))
    rest = _rest(channel)

    def fn(t):
        base = me_rig.sample_keys(keys, t, rest)
        e = envelope(t, t0, t1, fade)
        i = int(round(t / step))
        return tuple(base[k] + amp[k] * e * _chance(seed + 7.1 * k, i) for k in range(3))
    a.bake(bone, channel, fn, dt=step, tol=FINE[channel] * 0.4)


def twitch(a, bone, at, amount, hold=0.08, snap=0.04, channel="rotation"):
    """A jerk: the bone snaps by `amount` at `at`, stays there for `hold` seconds and comes back a little slower."""
    keys = list(a.channels.get((bone, channel), []))
    rest = _rest(channel)

    def fn(t):
        base = me_rig.sample_keys(keys, t, rest)
        u = t - at
        if u <= 0 or u >= snap + hold + 2 * snap:
            return base
        p = u / snap if u < snap else 1.0 if u < snap + hold else 1.0 - (u - snap - hold) / (2 * snap)
        return tuple(base[k] + amount[k] * p for k in range(3))
    a.bake(bone, channel, fn, dt=0.02, tol=FINE[channel] * 0.5)


def stutter(a, t0, t1, step=0.15, only=None):
    """Between t0 and t1 everything (or only the bones whose names start as given) holds still for `step`
    seconds at a time and then jumps on, like a film with frames missing."""
    for (bone, channel), keys in list(a.channels.items()):
        if only and not bone.startswith(tuple(only)):
            continue
        keys, rest = list(keys), _rest(channel)

        def fn(t, keys=keys, rest=rest):
            if t0 <= t < t1:
                t = t0 + math.floor((t - t0) / step + 1e-9) * step
            return me_rig.sample_keys(keys, t, rest)
        a.bake(bone, channel, fn, dt=0.025, tol=FINE[channel] * 0.5)


def lock(R, a, bone, world, dt=0.05, tol=0.4):
    """Bakes the bone's turn so that it keeps facing the way the matrix world(t) says, whatever carries it:
    a head that stays on you while the body under it moves."""
    table, last = {}, None
    for t in times(a, dt):
        last = R.keys_for_world_matrix(bone, a, t, world(t), last)
        table[round(t, 4)] = last
    a.bake(bone, "rotation", lambda t: table[round(t, 4)], dt=dt, tol=tol)


def still(a, bones, pose=None):
    """Keys the bones (at rest, or as the pose has them) for the whole animation, so that this animation
    holds them even while another one is playing underneath."""
    pose = pose or {}
    for bone in bones:
        for key in (bone, bone + "@p", bone + "@s"):
            name, channel, rest = _split(key)
            if key != bone and key not in pose:
                continue
            value = pose.get(key, rest)
            if isinstance(value, (int, float)):
                value = (value, value, value)
            if (name, channel) not in a.channels:
                a.key(name, channel, 0, value, "linear")
                a.key(name, channel, a.length, value, "linear")
