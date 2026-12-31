#!/usr/bin/env python3
"""Software renderer: draws a .bbmodel (read back from the JSON, not from the
generator) with textures, animation poses and hit areas into PNG contact sheets.

    python me_preview.py <model_id> [anim ...]
"""

import base64
import json
import math
import os
import struct
import sys
import zlib

sys.dont_write_bytecode = True
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from me_bbmodel import png_from_pixels  # noqa: E402
from me_rig import (MODEL_DIR, PREVIEW_DIR, euler_zyx, mat_mul, mat_vec, vadd, vsub,  # noqa: E402
                    vnorm, sample_keys, IDENT, lerp)

BG = (44, 48, 58, 255)


def decode_png(data):
    pos, idat = 8, b""
    w = h = 0
    while pos < len(data):
        n = struct.unpack(">I", data[pos:pos + 4])[0]
        tag = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + n]
        if tag == b"IHDR":
            w, h = struct.unpack(">II", body[:8])
        elif tag == b"IDAT":
            idat += body
        pos += 12 + n
    raw = zlib.decompress(idat)
    stride = w * 4
    px = []
    for y in range(h):
        row = raw[y * (stride + 1):(y + 1) * (stride + 1)]
        if row[0] != 0:
            raise ValueError("only unfiltered PNGs supported")
        px.extend((row[1 + i], row[2 + i], row[3 + i], row[4 + i]) for i in range(0, stride, 4))
    return w, h, px


class Model:
    def __init__(self, path):
        with open(path, encoding="utf-8") as f:
            d = json.load(f)
        self.data = d
        self.elements = {e["uuid"]: e for e in d["elements"]}
        self.textures = []
        for t in d["textures"]:
            self.textures.append(decode_png(base64.b64decode(t["source"].split(",", 1)[1])))
        self.emissive = [t.get("render_mode") == "emissive" for t in d["textures"]]
        self.bones = []  # parents before children

        def walk(group, parent):
            bone = {"name": group["name"], "uuid": group["uuid"], "pivot": tuple(group["origin"]),
                    "rotation": tuple(group.get("rotation", (0, 0, 0))), "parent": parent, "cubes": []}
            self.bones.append(bone)
            for child in group["children"]:
                if isinstance(child, dict):
                    walk(child, bone)
                else:
                    bone["cubes"].append(self.elements[child])

        for g in d["outliner"]:
            walk(g, None)
        self.anims = {}
        for a in d["animations"]:
            channels = {}
            for uid, animator in a["animators"].items():
                for k in animator["keyframes"]:
                    p = k["data_points"][0]
                    channels.setdefault((uid, k["channel"]), []).append(
                        (k["time"], (float(p["x"]), float(p["y"]), float(p["z"])), k["interpolation"]))
            for keys in channels.values():
                keys.sort(key=lambda k: k[0])
            self.anims[a["name"]] = (a, channels)

    def quads(self, anim, t):
        """Yield (tl, tr, bl, uv, texture) in model space for the pose."""
        channels = self.anims[anim][1] if anim else {}
        frames = {}
        for b in self.bones:
            p = b["parent"]
            pm, pt, origin = (frames[p["uuid"]] + (p["pivot"],)) if p else (IDENT, (0, 0, 0), (0, 0, 0))
            rot = sample_keys(channels.get((b["uuid"], "rotation")), t, (0, 0, 0))
            pos = sample_keys(channels.get((b["uuid"], "position")), t, (0, 0, 0))
            scl = sample_keys(channels.get((b["uuid"], "scale")), t, (1, 1, 1))
            m = euler_zyx(b["rotation"][0] - rot[0], b["rotation"][1] - rot[1], b["rotation"][2] + rot[2])
            m = tuple(tuple(m[r][c] * scl[c] for c in range(3)) for r in range(3))
            local = vadd(vsub(b["pivot"], origin), (-pos[0], pos[1], pos[2]))
            frames[b["uuid"]] = (mat_mul(pm, m), vadd(mat_vec(pm, local), pt))
            if b["name"] in ("hitbox", "shadow"):
                continue
            if min(abs(v) for v in scl) < 0.02:
                continue
            bm, bt = frames[b["uuid"]]
            for e in b["cubes"]:
                x1, y1, z1 = e["from"]
                x2, y2, z2 = e["to"]
                cm = euler_zyx(*e.get("rotation", (0, 0, 0)))
                o = tuple(e["origin"])

                def w(x, y, z):
                    v = vadd(mat_vec(cm, vsub((x, y, z), o)), o)
                    return vadd(mat_vec(bm, vsub(v, b["pivot"])), bt)

                corners = {
                    "north": (w(x2, y2, z1), w(x1, y2, z1), w(x2, y1, z1)),
                    "south": (w(x1, y2, z2), w(x2, y2, z2), w(x1, y1, z2)),
                    "east": (w(x2, y2, z2), w(x2, y2, z1), w(x2, y1, z2)),
                    "west": (w(x1, y2, z1), w(x1, y2, z2), w(x1, y1, z1)),
                    "up": (w(x1, y2, z1), w(x2, y2, z1), w(x1, y2, z2)),
                    "down": (w(x1, y1, z2), w(x2, y1, z2), w(x1, y1, z1)),
                }
                for name, (tl, tr, bl) in corners.items():
                    face = e["faces"][name]
                    yield tl, tr, bl, face["uv"], face["texture"]


def camera(yaw, pitch):
    if pitch >= 89:
        return (1, 0, 0), (0, 0, -1), (0, -1, 0)
    y, p = math.radians(yaw), math.radians(pitch)
    f = (-math.sin(y) * math.cos(p), -math.sin(p), math.cos(y) * math.cos(p))
    r = vnorm((f[1] * 0 - f[2] * 1, f[2] * 0 - f[0] * 0, f[0] * 1 - f[1] * 0))
    u = (r[1] * f[2] - r[2] * f[1], r[2] * f[0] - r[0] * f[2], r[0] * f[1] - r[1] * f[0])
    return r, u, f


def dot(a, b):
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def hit_tint(hit, t, x, z):
    """0 none, 1 area that will be swept, 2 dangerous right now. x, z in blocks."""
    dx, dz = x - hit.get("x", 0), z - hit.get("z", 0)
    d = math.hypot(dx, dz)
    if hit["type"] == "circle":
        return 2 if d <= hit["r"] else 0
    if hit["type"] == "lane":
        return 2 if abs(dx) <= hit["width"] / 2 and 0 <= dz <= hit["length"] else 0
    k = min(1.0, max(0.0, (t - hit["from"]) / max(1e-6, hit["to"] - hit["from"])))
    if hit["type"] == "ring":
        r = lerp(hit["rFrom"], hit["rTo"], k)
        return 2 if abs(d - r) <= hit["width"] / 2 else 0
    if not hit["rMin"] <= d <= hit["rMax"]:
        return 0
    a = math.degrees(math.atan2(dx, dz))
    lo, hi = sorted((hit["angleFrom"], hit["angleTo"]))
    if not lo <= a <= hi:
        return 0
    if not hit.get("sweep"):
        return 2
    return 2 if abs(a - lerp(hit["angleFrom"], hit["angleTo"], k)) <= 9 else 1


def render(model, anim, t, yaw, pitch, size, centre, half, hits=()):
    r, u, f = camera(yaw, pitch)
    scale = size / (2.0 * half)
    img = [BG] * (size * size)
    depth = [1e18] * (size * size)
    active = [h for h in hits if h["from"] - 1e-6 <= t <= h["to"] + 1e-6]
    cr, cu = dot(centre, r), dot(centre, u)

    if abs(f[1]) > 0.05:  # floor grid and hit footprints
        for py in range(size):
            oy = (size / 2 - (py + 0.5)) / scale
            for px in range(size):
                ox = (px + 0.5 - size / 2) / scale
                p0 = (centre[0] + r[0] * ox + u[0] * oy, centre[1] + r[1] * ox + u[1] * oy,
                      centre[2] + r[2] * ox + u[2] * oy)
                d = -p0[1] / f[1]
                x, z = p0[0] + f[0] * d, p0[2] + f[2] * d
                bx, bz = x / 16.0, -z / 16.0
                odd = (int(math.floor(bx)) + int(math.floor(bz))) & 1
                col = (66, 70, 80) if odd else (58, 62, 72)
                if abs(bx) < 0.04 or (abs(bz) < 0.04 and abs(bx) < 0.5):
                    col = (110, 116, 130)
                if active:
                    best = max(hit_tint(h, t, bx, bz) for h in active)
                    if best == 2:
                        col = (206, 58, 48)
                    elif best == 1:
                        col = (112, 62, 62)
                img[py * size + px] = col + (255,)
    else:  # side view: floor line and hit heights
        gy = int(size / 2 + cu * scale)
        for py in range(max(0, gy), size):
            for px in range(size):
                img[py * size + px] = (58, 62, 72, 255)
        for h in active:
            for level in (h.get("yMin", 0), h.get("yMax", 0)):
                py = int(gy - level * 16 * scale)
                if 0 <= py < size:
                    for px in range(0, size, 2):
                        img[py * size + px] = (230, 70, 60, 255)

    for tl, tr, bl, uv, tex in model.quads(anim, t):
        e1 = vsub(tr, tl)
        e2 = vsub(bl, tl)
        n = vnorm((e2[1] * e1[2] - e2[2] * e1[1], e2[2] * e1[0] - e2[0] * e1[2], e2[0] * e1[1] - e2[1] * e1[0]))
        if dot(n, f) >= -1e-6:
            continue
        sx0 = size / 2 + (dot(tl, r) - cr) * scale
        sy0 = size / 2 - (dot(tl, u) - cu) * scale
        ax, ay = dot(e1, r) * scale, -dot(e1, u) * scale
        bx, by = dot(e2, r) * scale, -dot(e2, u) * scale
        det = ax * by - ay * bx
        if abs(det) < 1e-6:
            continue
        d0 = dot(vsub(tl, centre), f)
        d1, d2 = dot(e1, f), dot(e2, f)
        tw, th, tpx = model.textures[tex]
        light = 1.0 if model.emissive[tex] else (
            n[0] * n[0] * 0.66 + n[2] * n[2] * 0.84 + n[1] * n[1] * (1.06 if n[1] > 0 else 0.52))
        u1, v1, u2, v2 = uv
        ys = (sy0, sy0 + ay, sy0 + by, sy0 + ay + by)
        xs = (sx0, sx0 + ax, sx0 + bx, sx0 + ax + bx)
        da, db = by / det, -ay / det
        for py in range(max(0, int(min(ys))), min(size, int(max(ys)) + 1)):
            dy = py + 0.5 - sy0
            a0 = ((0.5 - sx0) * by - dy * bx) / det
            b0 = (-(0.5 - sx0) * ay + dy * ax) / det
            lo, hi = max(0, int(min(xs))), min(size - 1, int(max(xs)) + 1)
            for start, step in ((a0, da), (b0, db)):
                if abs(step) < 1e-12:
                    if not 0 <= start <= 1:
                        lo, hi = 1, 0
                else:
                    p, q = (0 - start) / step, (1 - start) / step
                    if p > q:
                        p, q = q, p
                    lo, hi = max(lo, int(math.ceil(p - 1e-9))), min(hi, int(math.floor(q + 1e-9)))
            row = py * size
            for px in range(lo, hi + 1):
                a = a0 + da * px
                b = b0 + db * px
                z = d0 + a * d1 + b * d2
                i = row + px
                if z >= depth[i]:
                    continue
                if tl[1] + a * e1[1] + b * e2[1] < -0.05:  # hidden by the floor
                    continue
                tu = int(u1 + (u2 - u1) * min(0.999, max(0.0, a)))
                tv = int(v1 + (v2 - v1) * min(0.999, max(0.0, b)))
                c = tpx[min(th - 1, tv) * tw + min(tw - 1, tu)]
                if c[3] < 10:
                    continue
                depth[i] = z
                img[i] = (min(255, int(c[0] * light)), min(255, int(c[1] * light)),
                          min(255, int(c[2] * light)), 255)
    return img


_FONT = {
    "A": "01110 10001 10001 11111 10001 10001 10001", "B": "11110 10001 11110 10001 10001 10001 11110",
    "C": "01110 10001 10000 10000 10000 10001 01110", "D": "11110 10001 10001 10001 10001 10001 11110",
    "E": "11111 10000 11110 10000 10000 10000 11111", "F": "11111 10000 11110 10000 10000 10000 10000",
    "G": "01110 10001 10000 10111 10001 10001 01110", "H": "10001 10001 11111 10001 10001 10001 10001",
    "I": "11111 00100 00100 00100 00100 00100 11111", "J": "00111 00010 00010 00010 00010 10010 01100",
    "K": "10001 10010 11100 10010 10001 10001 10001", "L": "10000 10000 10000 10000 10000 10000 11111",
    "M": "10001 11011 10101 10101 10001 10001 10001", "N": "10001 11001 10101 10011 10001 10001 10001",
    "O": "01110 10001 10001 10001 10001 10001 01110", "P": "11110 10001 10001 11110 10000 10000 10000",
    "Q": "01110 10001 10001 10001 10101 10010 01101", "R": "11110 10001 10001 11110 10100 10010 10001",
    "S": "01111 10000 01110 00001 00001 00001 11110", "T": "11111 00100 00100 00100 00100 00100 00100",
    "U": "10001 10001 10001 10001 10001 10001 01110", "V": "10001 10001 10001 10001 10001 01010 00100",
    "W": "10001 10001 10001 10101 10101 11011 10001", "X": "10001 01010 00100 00100 01010 10001 10001",
    "Y": "10001 01010 00100 00100 00100 00100 00100", "Z": "11111 00010 00100 00100 01000 10000 11111",
    "0": "01110 10011 10101 10101 10101 11001 01110", "1": "00100 01100 00100 00100 00100 00100 01110",
    "2": "01110 10001 00001 00110 01000 10000 11111", "3": "11110 00001 01110 00001 00001 00001 11110",
    "4": "00010 00110 01010 10010 11111 00010 00010", "5": "11111 10000 11110 00001 00001 10001 01110",
    "6": "01110 10000 11110 10001 10001 10001 01110", "7": "11111 00001 00010 00100 01000 01000 01000",
    "8": "01110 10001 01110 10001 10001 10001 01110", "9": "01110 10001 10001 01111 00001 00001 01110",
    ".": "00000 00000 00000 00000 00000 01100 01100", "_": "00000 00000 00000 00000 00000 00000 11111",
    "-": "00000 00000 00000 11111 00000 00000 00000", "=": "00000 00000 11111 00000 11111 00000 00000",
}


def label(img, width, x, y, text, scale=2):
    for ch in text.upper():
        glyph = _FONT.get(ch)
        if glyph:
            for gy, row in enumerate(glyph.split()):
                for gx, bit in enumerate(row):
                    if bit == "1":
                        for sy in range(scale):
                            for sx in range(scale):
                                img[(y + gy * scale + sy) * width + x + gx * scale + sx] = (240, 236, 220, 255)
        x += 6 * scale


def sheet(path, cells, columns, size):
    """cells: [(pixels, caption)]"""
    rows = (len(cells) + columns - 1) // columns
    width, height = columns * (size + 4), rows * (size + 4)
    out = [(20, 20, 24, 255)] * (width * height)
    for n, (pixels, caption) in enumerate(cells):
        ox, oy = (n % columns) * (size + 4), (n // columns) * (size + 4)
        for y in range(size):
            out[(oy + y) * width + ox:(oy + y) * width + ox + size] = pixels[y * size:(y + 1) * size]
        label(out, width, ox + 6, oy + 6, caption)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png_from_pixels(out, width, height))
    print("sheet", path)


# per model view setup: turnaround (centre, half) and per-animation (centre, half, yaw, pitch, times)
def load(model_id):
    model = Model(os.path.join(MODEL_DIR, model_id + ".bbmodel"))
    with open(os.path.join(MODEL_DIR, model_id + ".timing.json"), encoding="utf-8") as f:
        timing = json.load(f)
    return model, timing


def turnaround(model_id, centre, half, size=460, anim=None, t=0.0):
    model, _ = load(model_id)
    cells = []
    for name, yaw, pitch in (("front", 0, 6), ("right side", 90, 0), ("three quarter", 35, 20), ("back", 160, 18)):
        cells.append((render(model, anim, t, yaw, pitch, size, centre, half), name))
    sheet(os.path.join(PREVIEW_DIR, model_id + "_turnaround.png"), cells, 4, size)


def animation(model_id, anim, times, centre, half, yaw=38, pitch=22, size=330, top=None, columns=None):
    """One row of posed frames; if top=(centre, half) a second row from above with hit areas."""
    model, timing = load(model_id)
    hits = timing["animations"][anim]["hits"]
    cells = [(render(model, anim, t, yaw, pitch, size, centre, half, hits), "%s %.2f" % (anim, t))
             for t in times]
    if top:
        cells += [(render(model, anim, t, 0, 90, size, top[0], top[1], hits), "top %.2f" % t) for t in times]
    sheet(os.path.join(PREVIEW_DIR, "%s_%s.png" % (model_id, anim)), cells, columns or len(times), size)
