#!/usr/bin/env python3
"""Rig toolkit for the cc_* ModelEngine models: nested bones, a packed and painted
UV atlas, emissive texture, smooth animations, forward kinematics and export.

Conventions (Blockbench 4.x "free" format, which ModelEngine reads):
  * 16 units = 1 block. The model faces north (-Z) and its right hand side is +X.
  * Group and cube rotation: Euler order ZYX, degrees.
  * Animation rotation keys: X and Y are applied negated, Z as written.
  * Animation position keys: X is applied negated.
Timing sheets use blocks: x = model right, z = model forward, y = up.
"""

import json
import math
import os
import random
import sys

sys.dont_write_bytecode = True
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from me_bbmodel import Builder, make_uuid, png_from_pixels, make_keyframe  # noqa: E402

if os.name == "nt":  # drawing previews is heavy: run below normal priority so the computer stays usable
    import ctypes
    _kernel = ctypes.windll.kernel32
    _kernel.GetCurrentProcess.restype = ctypes.c_void_p
    _kernel.SetPriorityClass.argtypes = [ctypes.c_void_p, ctypes.c_uint32]
    _kernel.SetPriorityClass(_kernel.GetCurrentProcess(), 0x4000)
    if (os.cpu_count() or 1) >= 4:  # the first half of the cores only, so the other half stays free
        _kernel.SetProcessAffinityMask.argtypes = [ctypes.c_void_p, ctypes.c_size_t]
        _kernel.SetProcessAffinityMask(_kernel.GetCurrentProcess(), (1 << (os.cpu_count() // 2)) - 1)

REPO = os.path.dirname(os.path.dirname(HERE))
# Which folder under resources/models the model is written to. A generator for another mode
# sets ME_OUT (for example "doom") before it imports the kit.
MODEL_DIR = os.path.join(REPO, "src", "main", "resources", "models",
                         *os.environ.get("ME_OUT", "chain/me_attacks").split("/"))
PREVIEW_DIR = os.path.join("D:\\", "CC", "claude-files", "previews")

FACES = ("north", "south", "east", "west", "up", "down")


# ---------------------------------------------------------------------------
# vector / matrix
# ---------------------------------------------------------------------------
def vadd(a, b):
    return (a[0] + b[0], a[1] + b[1], a[2] + b[2])


def vsub(a, b):
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


def vmul(a, s):
    return (a[0] * s, a[1] * s, a[2] * s)


def vlen(a):
    return math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2])


def vnorm(a):
    n = vlen(a)
    return (0.0, -1.0, 0.0) if n < 1e-9 else (a[0] / n, a[1] / n, a[2] / n)


def vlerp(a, b, t):
    return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t)


def lerp(a, b, t):
    return a + (b - a) * t


def clamp(v, lo=0.0, hi=1.0):
    return max(lo, min(hi, v))


def smooth(t):
    t = clamp(t)
    return t * t * (3 - 2 * t)


def seg(t, t0, t1):
    """0..1 progress of t inside [t0, t1]."""
    return clamp((t - t0) / (t1 - t0))


IDENT = ((1.0, 0.0, 0.0), (0.0, 1.0, 0.0), (0.0, 0.0, 1.0))


def mat_mul(a, b):
    return tuple(tuple(a[r][0] * b[0][c] + a[r][1] * b[1][c] + a[r][2] * b[2][c]
                       for c in range(3)) for r in range(3))


def mat_vec(m, v):
    return (m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
            m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
            m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2])


def mat_t(m):
    return tuple(tuple(m[c][r] for c in range(3)) for r in range(3))


def euler_zyx(rx, ry, rz):
    """Rz * Ry * Rx, degrees."""
    a, b, c = math.radians(rx), math.radians(ry), math.radians(rz)
    ca, sa, cb, sb, cc, sc = math.cos(a), math.sin(a), math.cos(b), math.sin(b), math.cos(c), math.sin(c)
    return ((cc * cb, cc * sb * sa - sc * ca, cc * sb * ca + sc * sa),
            (sc * cb, sc * sb * sa + cc * ca, sc * sb * ca - cc * sa),
            (-sb, cb * sa, cb * ca))


def euler_from_matrix(m):
    sy = clamp(-m[2][0], -1.0, 1.0)
    ry = math.asin(sy)
    if abs(sy) < 0.99999:
        rx = math.atan2(m[2][1], m[2][2])
        rz = math.atan2(m[1][0], m[0][0])
    else:
        rx = math.atan2(-m[1][2], m[1][1])
        rz = 0.0
    return (math.degrees(rx), math.degrees(ry), math.degrees(rz))


def unwrap(angle, previous):
    if previous is None:
        return angle
    while angle - previous > 180:
        angle -= 360
    while angle - previous < -180:
        angle += 360
    return angle


def aim_down(direction, prev_yaw=None):
    """Pitch/yaw (Euler x, y) that turn the local -Y axis onto `direction`."""
    d = vnorm(direction)
    alpha = math.degrees(math.acos(clamp(-d[1], -1.0, 1.0)))
    flat = math.hypot(d[0], d[2])
    psi = math.degrees(math.atan2(-d[0], -d[2])) if flat > 1e-6 else (prev_yaw or 0.0)
    psi = unwrap(psi, prev_yaw)
    if flat < 0.2:  # nearly straight down or up: yaw is meaningless, ease it out
        psi = lerp(prev_yaw if prev_yaw is not None else 0.0, psi, flat / 0.2)
    return alpha, psi


# ---------------------------------------------------------------------------
# keyframe sampling (mirrors Blockbench)
# ---------------------------------------------------------------------------
def _catmull(p0, p1, p2, p3, a):
    a2 = a * a
    a3 = a2 * a
    return tuple(0.5 * ((2 * p1[i]) + (-p0[i] + p2[i]) * a
                        + (2 * p0[i] - 5 * p1[i] + 4 * p2[i] - p3[i]) * a2
                        + (-p0[i] + 3 * p1[i] - 3 * p2[i] + p3[i]) * a3) for i in range(3))


def sample_keys(keys, t, default):
    """keys: sorted [(time, (x, y, z), interpolation)]."""
    if not keys:
        return default
    if t <= keys[0][0]:
        return keys[0][1]
    if t >= keys[-1][0]:
        return keys[-1][1]
    lo, hi = 0, len(keys) - 1
    while hi - lo > 1:
        mid = (lo + hi) // 2
        if keys[mid][0] <= t:
            lo = mid
        else:
            hi = mid
    before, after = keys[lo], keys[hi]
    a = (t - before[0]) / (after[0] - before[0])
    if before[2] == "step":
        return before[1]
    if before[2] == "linear" and after[2] in ("linear", "step"):
        return vlerp(before[1], after[1], a)
    p0 = keys[lo - 1][1] if lo > 0 else before[1]
    p3 = keys[hi + 1][1] if hi + 1 < len(keys) else after[1]
    return _catmull(p0, before[1], after[1], p3, a)


def reduce_keys(keys, tol):
    """Drop baked keys that a straight line between neighbours already covers."""
    if len(keys) <= 2:
        return keys
    out = [keys[0]]
    anchor = 0
    for i in range(1, len(keys) - 1):
        t0, v0 = keys[anchor][0], keys[anchor][1]
        t1, v1 = keys[i + 1][0], keys[i + 1][1]
        ok = True
        for j in range(anchor + 1, i + 1):
            v = vlerp(v0, v1, (keys[j][0] - t0) / (t1 - t0))
            if max(abs(v[c] - keys[j][1][c]) for c in range(3)) > tol:
                ok = False
                break
        if not ok:
            out.append(keys[i])
            anchor = i
    out.append(keys[-1])
    return out


# ---------------------------------------------------------------------------
# rig
# ---------------------------------------------------------------------------
class Bone:
    def __init__(self, name, pivot, parent, rotation):
        self.name = name
        self.pivot = tuple(float(v) for v in pivot)
        self.parent = parent
        self.rotation = tuple(float(v) for v in rotation)
        self.children = []
        self.cubes = []
        self.uuid = make_uuid()


class Anim:
    def __init__(self, name, length, loop, override):
        self.name = name
        self.length = float(length)
        self.loop = loop
        self.override = override
        self.channels = {}
        self.hits = []
        self.cues = []
        self.speed = 0.0        # how many blocks a second the floor goes by under its feet, for the timing sheet

    def _list(self, bone, channel):
        return self.channels.setdefault((bone, channel), [])

    def key(self, bone, channel, t, value, interp="catmullrom"):
        keys = self._list(bone, channel)
        t = round(float(t), 4)
        keys[:] = [k for k in keys if abs(k[0] - t) > 1e-4]
        keys.append((t, tuple(float(v) for v in value), interp))
        keys.sort(key=lambda k: k[0])

    def keys(self, bone, channel, pairs, interp="catmullrom"):
        for t, value in pairs:
            self.key(bone, channel, t, value, interp)

    def rot(self, bone, *pairs):
        self.keys(bone, "rotation", pairs)

    def pos(self, bone, *pairs):
        self.keys(bone, "position", pairs)

    def scl(self, bone, *pairs):
        self.keys(bone, "scale", pairs)

    def bake(self, bone, channel, fn, t0=0.0, t1=None, dt=0.05, interp="linear", tol=None):
        t1 = self.length if t1 is None else t1
        n = max(1, int(math.ceil((t1 - t0) / dt - 1e-6)))
        samples = []
        for i in range(n + 1):
            t = t0 + (t1 - t0) * i / n
            samples.append((round(t, 4), tuple(float(v) for v in fn(t)), interp))
        if tol is None:
            tol = {"rotation": 1.0, "position": 0.3, "scale": 0.02}[channel]
        samples = reduce_keys(samples, tol)
        self.channels[(bone, channel)] = samples

    def value(self, bone, channel, t):
        default = (1.0, 1.0, 1.0) if channel == "scale" else (0.0, 0.0, 0.0)
        return sample_keys(self.channels.get((bone, channel)), t, default)


class Rig:
    def __init__(self, name):
        self.name = name
        self.bones = {}
        self.roots = []
        self.anims = []
        self._cube_count = 0
        self.share_textures = False

    # -- structure ---------------------------------------------------------
    def bone(self, name, pivot, parent=None, rotation=(0, 0, 0)):
        if name in self.bones:
            raise ValueError("duplicate bone " + name)
        p = self.bones[parent] if parent else None
        b = Bone(name, pivot, p, rotation)
        self.bones[name] = b
        (p.children if p else self.roots).append(b)
        return name

    def box(self, bone, frm, to, mat, rot=None, origin=None, name=None, faces=None):
        """rot = (axis, degrees); only 0, +-22.5, +-45 on a single axis."""
        b = self.bones[bone]
        lo = tuple(float(min(frm[i], to[i])) for i in range(3))
        hi = tuple(float(max(frm[i], to[i])) for i in range(3))
        rotation = [0.0, 0.0, 0.0]
        if rot:
            axis, deg = rot
            if round(abs(deg), 3) not in (0.0, 22.5, 45.0):
                raise ValueError("cube rotation %s not allowed (%s)" % (deg, bone))
            rotation["xyz".index(axis)] = float(deg)
        if origin is None:
            origin = tuple((lo[i] + hi[i]) / 2 for i in range(3))
        self._cube_count += 1
        b.cubes.append({"from": lo, "to": hi, "mat": mat, "rotation": rotation,
                        "origin": tuple(float(v) for v in origin),
                        "name": name or "%s_%d" % (bone, self._cube_count),
                        "faces": faces or {}, "seed": self._cube_count})

    def cbox(self, bone, centre, size, mat, **kw):
        lo = tuple(centre[i] - size[i] / 2 for i in range(3))
        hi = tuple(centre[i] + size[i] / 2 for i in range(3))
        self.box(bone, lo, hi, mat, **kw)

    def anim(self, name, length, loop="once", override=None):
        if override is None:
            override = name not in ("idle", "walk")
        a = Anim(name, length, loop, override)
        self.anims.append(a)
        return a

    def hide_unused(self, prefixes):
        """Scale parked effect parts to nothing in every animation that never moves them."""
        for a in self.anims:
            for name, bone in self.bones.items():
                if not name.startswith(prefixes) or (name, "scale") in a.channels:
                    continue
                node = bone
                while node and (node.name, "position") not in a.channels:
                    node = node.parent
                if node is None:
                    a.key(name, "scale", 0, (0, 0, 0), "step")

    # -- kinematics ----------------------------------------------------------
    def transform(self, bone, anim=None, t=0.0):
        """(M, T): a model-space point v on this bone ends up at M*(v-pivot)+T."""
        b = self.bones[bone]
        if b.parent:
            pm, pt = self.transform(b.parent.name, anim, t)
            origin = b.parent.pivot
        else:
            pm, pt, origin = IDENT, (0.0, 0.0, 0.0), (0.0, 0.0, 0.0)
        rot, pos, scale = (0, 0, 0), (0, 0, 0), (1, 1, 1)
        if anim:
            rot = anim.value(bone, "rotation", t)
            pos = anim.value(bone, "position", t)
            scale = anim.value(bone, "scale", t)
        local = vadd(vsub(b.pivot, origin), (-pos[0], pos[1], pos[2]))
        m = euler_zyx(b.rotation[0] - rot[0], b.rotation[1] - rot[1], b.rotation[2] + rot[2])
        m = tuple(tuple(m[r][c] * scale[c] for c in range(3)) for r in range(3))
        return mat_mul(pm, m), vadd(mat_vec(pm, local), pt)

    def point(self, bone, anim, t, v):
        m, tr = self.transform(bone, anim, t)
        return vadd(mat_vec(m, vsub(v, self.bones[bone].pivot)), tr)

    def parent_frame(self, bone, anim, t):
        b = self.bones[bone]
        return self.transform(b.parent.name, anim, t) if b.parent else (IDENT, (0.0, 0.0, 0.0))

    def offset_for(self, bone, anim, t, world):
        """Position key that puts the bone's pivot at `world`."""
        b = self.bones[bone]
        pm, pt = self.parent_frame(bone, anim, t)
        inv = mat_t(pm)
        scale2 = sum(pm[r][0] ** 2 for r in range(3)) or 1e-9
        local = vmul(mat_vec(inv, vsub(world, pt)), 1.0 / scale2)
        origin = b.parent.pivot if b.parent else (0.0, 0.0, 0.0)
        off = vsub(local, vsub(b.pivot, origin))
        return (-off[0], off[1], off[2])

    def keys_for_euler(self, bone, euler):
        s = self.bones[bone].rotation
        return (s[0] - euler[0], s[1] - euler[1], euler[2] - s[2])

    def keys_for_world_matrix(self, bone, anim, t, world_m, prev=None):
        pm, _ = self.parent_frame(bone, anim, t)
        cols = [vnorm(tuple(pm[r][c] for r in range(3))) for c in range(3)]
        rm = tuple(tuple(cols[c][r] for c in range(3)) for r in range(3))
        k = self.keys_for_euler(bone, euler_from_matrix(mat_mul(mat_t(rm), world_m)))
        if prev is not None:
            k = tuple(unwrap(k[i], prev[i]) for i in range(3))
        return k

    def vertices(self, bones, anim, t):
        for name in bones:
            m, tr = self.transform(name, anim, t)
            b = self.bones[name]
            for c in b.cubes:
                cm = euler_zyx(*c["rotation"])
                for x in (c["from"][0], c["to"][0]):
                    for y in (c["from"][1], c["to"][1]):
                        for z in (c["from"][2], c["to"][2]):
                            v = vadd(mat_vec(cm, vsub((x, y, z), c["origin"])), c["origin"])
                            yield vadd(mat_vec(m, vsub(v, b.pivot)), tr)

    def subtree(self, name):
        out = [name]
        for c in self.bones[name].children:
            out += self.subtree(c.name)
        return out

    # -- export -------------------------------------------------------------
    def export(self, visible_box, hitbox=None):
        from me_paint import build_atlases
        cubes = [(b, c) for b in self.bones.values() for c in b.cubes]
        size, density, uvs, images = build_atlases(self.name, cubes, self.share_textures)
        builder = Builder(self.name, resolution=(size, size), visible_box=visible_box)
        ids = {}
        for bone, c in cubes:
            faces = uvs[c["seed"]]
            ids[c["seed"]] = builder.add_cube(c["name"], list(c["from"]), list(c["to"]), faces,
                                              origin=list(c["origin"]), rotation=list(c["rotation"]))

        def group(b):
            children = [ids[c["seed"]] for c in b.cubes] + [group(k) for k in b.children]
            return builder.make_group(b.name, list(b.pivot), children,
                                      rotation=list(b.rotation), group_uuid=b.uuid)

        builder.outliner = [group(b) for b in self.roots]
        for index, (suffix, pixels) in enumerate(images):
            builder.add_texture("%s_%s" % (self.name, suffix), png_from_pixels(pixels, size, size))
            tex = builder.textures[index]
            tex.update({"width": size, "height": size, "uv_width": size, "uv_height": size})
            if suffix == "glow":
                tex["render_mode"] = "emissive"
        for a in self.anims:
            animators = {}
            for (bone, channel), keys in a.channels.items():
                b = self.bones[bone]
                entry = animators.setdefault(b.uuid, {"name": bone, "type": "bone", "keyframes": []})
                for t, v, interp in keys:
                    entry["keyframes"].append(make_keyframe(
                        channel, t, round(v[0], 3), round(v[1], 3), round(v[2], 3), interp))
            builder.add_animation(a.name, a.length, animators, loop=a.loop, override=a.override)
        path = os.path.join(MODEL_DIR, self.name + ".bbmodel")
        builder.write(path)
        timing = {"model": self.name, "animations": {}}
        for a in self.anims:
            entry = {"length": a.length, "loop": a.loop == "loop", "hits": a.hits}
            if a.cues:
                entry["cues"] = a.cues
            if a.speed:
                entry["speed"] = a.speed
            timing["animations"][a.name] = entry
        timing_path = os.path.join(MODEL_DIR, self.name + ".timing.json")
        with open(timing_path, "w", encoding="utf-8") as f:
            json.dump(timing, f, indent=1)
        print("wrote %s (%d KB), %d cubes, %d bones, atlas %d px @ %.2g px/unit" % (
            path, os.path.getsize(path) // 1024, len(cubes), len(self.bones), size, density))
        return path, timing_path


def blocks(p):
    """Model units -> timing sheet (right, up, forward) in blocks."""
    return (round(p[0] / 16.0, 3), round(p[1] / 16.0, 3), round(-p[2] / 16.0, 3))


def units(x, y, z):
    """Timing sheet blocks -> model units."""
    return (x * 16.0, y * 16.0, -z * 16.0)


def hitbox_and_shadow(rig, width, height, eye, shadow):
    rig.bone("hitbox", (0, eye, 0))
    rig.box("hitbox", (-width / 2, 0, -width / 2), (width / 2, height, width / 2), "black", name="hitbox")
    rig.bone("shadow", (0, 0, 0))
    rig.box("shadow", (-shadow / 2, 0, -shadow / 2), (shadow / 2, 1, shadow / 2), "black", name="shadow")


def chain_link(rig, bone, centre, length, width, thick, mat, plane="x", cap_mat=None):
    """An oval link hanging along Y. plane 'x' lies in XY, plane 'z' in ZY."""
    cx, cy, cz = centre
    w, h, t = width / 2.0, length / 2.0, thick / 2.0
    cap = cap_mat or mat
    if plane == "x":
        rig.box(bone, (cx - w, cy - h + thick, cz - t), (cx - w + thick, cy + h - thick, cz + t), mat)
        rig.box(bone, (cx + w - thick, cy - h + thick, cz - t), (cx + w, cy + h - thick, cz + t), mat)
        rig.box(bone, (cx - w + thick * 0.5, cy + h - thick, cz - t), (cx + w - thick * 0.5, cy + h, cz + t), cap)
        rig.box(bone, (cx - w + thick * 0.5, cy - h, cz - t), (cx + w - thick * 0.5, cy - h + thick, cz + t), cap)
    else:
        rig.box(bone, (cx - t, cy - h + thick, cz - w), (cx + t, cy + h - thick, cz - w + thick), mat)
        rig.box(bone, (cx - t, cy - h + thick, cz + w - thick), (cx + t, cy + h - thick, cz + w), mat)
        rig.box(bone, (cx - t, cy + h - thick, cz - w + thick * 0.5), (cx + t, cy + h, cz + w - thick * 0.5), cap)
        rig.box(bone, (cx - t, cy - h, cz - w + thick * 0.5), (cx + t, cy - h + thick, cz + w - thick * 0.5), cap)


def rng(seed):
    return random.Random(seed)
