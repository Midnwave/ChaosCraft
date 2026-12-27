#!/usr/bin/env python3
"""Per-face UV atlas packing and face painters for me_rig models."""

import math
import random

FACES = ("north", "south", "east", "west", "up", "down")

# name: (base rgb, style, emissive)
MATERIALS = {
    "iron": ((88, 93, 105), "plate", False),
    "iron_dark": ((50, 52, 61), "plate", False),
    "iron_rivet": ((98, 102, 113), "rivet", False),
    "iron_band": ((70, 72, 82), "rivet", False),
    "rust": ((108, 72, 52), "rusted", False),
    "leather": ((104, 66, 40), "leather", False),
    "leather_dark": ((66, 43, 31), "leather", False),
    "cloth": ((98, 88, 72), "cloth", False),
    "cloth_dark": ((58, 49, 52), "cloth", False),
    "skin": ((146, 134, 118), "skin", False),
    "brass": ((178, 136, 54), "brass", False),
    "copper": ((156, 94, 60), "patina", False),
    "stone": ((116, 112, 106), "stone", False),
    "stone_dark": ((80, 76, 76), "stone", False),
    "floor": ((72, 68, 70), "stone", False),
    "bone": ((212, 202, 176), "bone", False),
    "black": ((16, 13, 18), "flat", False),
    "soot": ((34, 24, 24), "stone", False),
    "bar": ((74, 77, 90), "bar", False),
    "ember": ((255, 140, 28), "ember", True),
    "flame": ((255, 120, 20), "flame", True),
    "eye": ((255, 188, 52), "eye", True),
    "vein": ((62, 245, 178), "vein", True),
    "warn": ((255, 96, 24), "eye", True),
}


def clampc(v):
    return 0 if v < 0 else 255 if v > 255 else int(v)


def shade(c, d):
    return (clampc(c[0] + d), clampc(c[1] + d), clampc(c[2] + d))


def mix(a, b, t):
    return (clampc(a[0] + (b[0] - a[0]) * t), clampc(a[1] + (b[1] - a[1]) * t), clampc(a[2] + (b[2] - a[2]) * t))


def value_noise(rng, w, h, cell):
    gw, gh = int(w / cell) + 3, int(h / cell) + 3
    grid = [[rng.uniform(-1, 1) for _ in range(gw)] for _ in range(gh)]
    out = []
    for y in range(h):
        fy = y / cell
        iy = int(fy)
        ty = fy - iy
        for x in range(w):
            fx = x / cell
            ix = int(fx)
            tx = fx - ix
            a = grid[iy][ix] * (1 - tx) + grid[iy][ix + 1] * tx
            b = grid[iy + 1][ix] * (1 - tx) + grid[iy + 1][ix + 1] * tx
            out.append(a * (1 - ty) + b * ty)
    return out


class Canvas:
    def __init__(self, w, h, colour):
        self.w, self.h = w, h
        self.p = [colour] * (w * h)

    def set(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.p[y * self.w + x] = c

    def get(self, x, y):
        return self.p[min(max(y, 0), self.h - 1) * self.w + min(max(x, 0), self.w - 1)]

    def add(self, x, y, d):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.p[y * self.w + x] = shade(self.p[y * self.w + x], d)

    def blend(self, x, y, c, t):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.p[y * self.w + x] = mix(self.p[y * self.w + x], c, t)

    def noise(self, rng, cell, amp):
        n = value_noise(rng, self.w, self.h, cell)
        for i, v in enumerate(n):
            self.p[i] = shade(self.p[i], v * amp)

    def grain(self, rng, amp):
        for i in range(len(self.p)):
            self.p[i] = shade(self.p[i], rng.randint(-amp, amp))

    def bevel(self, light=26, dark=-30):
        w, h = self.w, self.h
        if w < 3 or h < 3:
            return
        for x in range(w):
            self.add(x, 0, light)
            self.add(x, h - 1, dark)
        for y in range(1, h - 1):
            self.add(0, y, light * 0.55)
            self.add(w - 1, y, dark * 0.65)
        if w > 7 and h > 7:
            for x in range(1, w - 1):
                self.add(x, 1, light * 0.3)
                self.add(x, h - 2, dark * 0.4)

    def vgrad(self, top, bottom):
        for y in range(self.h):
            d = top + (bottom - top) * (y / max(1, self.h - 1))
            for x in range(self.w):
                self.add(x, y, d)

    def rivet(self, x, y, base):
        self.set(x, y, shade(base, 62))
        self.set(x + 1, y, shade(base, 22))
        self.set(x, y + 1, shade(base, 10))
        self.set(x + 1, y + 1, shade(base, -38))
        self.add(x, y + 2, -18)
        self.add(x + 1, y + 2, -26)

    def rust(self, rng, amount, colour=(128, 70, 36)):
        spots = max(1, int(self.w * self.h * amount / 40))
        for _ in range(spots):
            cx = rng.randrange(self.w)
            edge = rng.random()
            cy = self.h - 1 - int(rng.random() ** 2 * self.h) if edge < 0.6 else rng.randrange(self.h)
            r = rng.uniform(1.0, 2.8)
            for dy in range(-3, 4):
                for dx in range(-3, 4):
                    d = math.hypot(dx, dy)
                    if d <= r and rng.random() > d / r * 0.6:
                        self.blend(cx + dx, cy + dy, colour if d > r * 0.45 else (160, 92, 40), 0.55)
            if rng.random() < 0.5:  # drip
                for k in range(1, rng.randint(3, 9)):
                    self.blend(cx, cy + k, colour, 0.42 * (1 - k / 10))

    def scratches(self, rng, count, light=30):
        for _ in range(count):
            x, y = rng.randrange(self.w), rng.randrange(self.h)
            dx = rng.choice((-1, 1))
            for k in range(rng.randint(2, max(3, min(self.w, self.h) // 3 + 2))):
                self.add(x + k * dx, y + k, light)
                self.add(x + k * dx, y + k + 1, -light * 0.4)

    def cracks(self, rng, count):
        for _ in range(count):
            x, y = rng.randrange(self.w), rng.randrange(self.h)
            for _k in range(rng.randint(4, max(5, (self.w + self.h) // 3))):
                self.add(x, y, -34)
                self.add(x + 1, y + 1, 16)
                x += rng.choice((-1, 0, 1))
                y += rng.choice((0, 1, 1))


def paint(mat, w, h, face, rng):
    base, style, _ = MATERIALS[mat]
    c = Canvas(w, h, base)
    area = w * h
    side = face not in ("up", "down")
    if style == "flat":
        c.grain(rng, 3)
        return c
    if style in ("plate", "rivet", "bar"):
        c.noise(rng, 6, 10)
        c.grain(rng, 4)
        if side:
            c.vgrad(10, -14)
        if style == "bar":
            for y in range(h):
                c.add(max(0, w // 2 - 1), y, 34)
                c.add(w - 1, y, -28)
        c.rust(rng, 0.16 if mat != "iron_dark" else 0.1)
        c.scratches(rng, area // 90, 24)
        c.bevel()
        if style == "rivet" and w >= 6 and h >= 6:
            xs = [1, w - 3]
            ys = [1, h - 4 if h > 8 else h - 3]
            if w > 22:
                xs = list(range(2, w - 3, max(7, (w - 5) // max(1, (w - 5) // 9))))
            for x in xs:
                for y in ys:
                    c.rivet(x, y, base)
        elif style == "plate" and w > 20 and h > 20:
            sy = h // 2 + rng.randint(-3, 3)
            for x in range(1, w - 1):
                c.add(x, sy, -28)
                c.add(x, sy + 1, 18)
            for x in (2, w - 4):
                c.rivet(x, sy - 4, base)
    elif style == "rusted":
        c.noise(rng, 5, 18)
        c.grain(rng, 8)
        c.rust(rng, 0.5, (92, 48, 26))
        c.rust(rng, 0.25, (156, 92, 44))
        c.bevel(22, -28)
        if w >= 8 and h >= 8:
            for x in (1, w - 3):
                c.rivet(x, 1, base)
    elif style == "leather":
        c.noise(rng, 7, 16)
        c.grain(rng, 6)
        for _ in range(area // 60 + 1):
            x, y = rng.randrange(w), rng.randrange(h)
            for k in range(rng.randint(2, 6)):
                c.add(x + k, y + (k // 3), -20)
                c.add(x + k, y + (k // 3) - 1, 9)
        if side:
            c.vgrad(8, -18)
        c.bevel(20, -28)
        if w >= 7 and h >= 7:
            thread = (196, 172, 128)
            for x in range(2, w - 2):
                if x % 3 != 0:
                    c.blend(x, 2, thread, 0.65)
                    c.blend(x, h - 3, thread, 0.65)
            for y in range(2, h - 2):
                if y % 3 != 0:
                    c.blend(2, y, thread, 0.65)
                    c.blend(w - 3, y, thread, 0.65)
    elif style == "cloth":
        c.noise(rng, 6, 9)
        for y in range(h):
            for x in range(w):
                c.add(x, y, 7 if (x + y) % 2 == 0 else -6)
        if side and w > 5:
            for x in range(rng.randint(1, 3), w, rng.randint(5, 8)):
                for y in range(h // 5, h):
                    c.add(x, y, -18)
                    c.add(x + 1, y, 11)
            for x in range(w):
                if rng.random() < 0.5:
                    c.add(x, h - 1, -34)
        if side:
            c.vgrad(6, -16)
        c.bevel(10, -18)
    elif style == "skin":
        c.noise(rng, 5, 12)
        c.grain(rng, 6)
        for _ in range(area // 70 + 1):
            c.blend(rng.randrange(w), rng.randrange(h), (104, 82, 92), 0.45)
        if side:
            c.vgrad(10, -16)
        c.bevel(12, -22)
    elif style == "brass":
        c.noise(rng, 4, 14)
        c.grain(rng, 5)
        for y in range(h):
            for x in range(w):
                d = (x + y) % 11
                if d in (2, 3):
                    c.add(x, y, 34 if d == 2 else 18)
        for _ in range(area // 45 + 1):
            c.blend(rng.randrange(w), rng.randrange(h), (92, 66, 30), 0.6)
        c.bevel(46, -46)
    elif style == "patina":
        c.noise(rng, 5, 12)
        c.grain(rng, 6)
        c.rust(rng, 0.9, (58, 142, 118))
        c.rust(rng, 0.3, (98, 182, 152))
        c.bevel(28, -30)
    elif style == "stone":
        c.noise(rng, 7, 16)
        c.noise(rng, 3, 9)
        c.grain(rng, 7)
        if side:
            c.vgrad(10, -16)
        c.cracks(rng, area // 260 + (1 if area > 60 else 0))
        c.bevel(20, -30)
        for _ in range((w + h) // 8):
            x = rng.randrange(w)
            c.add(x, 0, -34)
            c.add(x, h - 1, 14)
    elif style == "bone":
        c.noise(rng, 5, 10)
        c.grain(rng, 5)
        if side:
            c.vgrad(14, -38)
        c.bevel(16, -34)
    elif style == "ember":
        for y in range(h):
            for x in range(w):
                d = math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 2
                col = mix((255, 244, 176), (255, 138, 24), min(1, d * 1.5))
                if d > 0.65:
                    col = mix(col, (178, 46, 10), min(1, (d - 0.65) * 2))
                c.set(x, y, col)
        n = value_noise(rng, w, h, 3.5)
        for i, v in enumerate(n):
            if v > 0.3:
                c.p[i] = mix(c.p[i], (255, 252, 214), (v - 0.3) * 1.1)
            elif v < -0.28:
                c.p[i] = mix(c.p[i], (122, 26, 8), (-v - 0.28) * 1.3)
    elif style == "flame":
        for y in range(h):
            t = y / max(1, h - 1)
            for x in range(w):
                col = mix((214, 52, 8), (255, 150, 24), min(1, t * 1.6))
                if t > 0.62:
                    col = mix(col, (255, 236, 150), (t - 0.62) / 0.38)
                c.set(x, y, col)
        c.grain(rng, 14)
    elif style == "eye":
        c.p = [mix(base, (150, 60, 8), 0.45)] * area
        for y in range(h):
            for x in range(w):
                d = math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 2
                if d < 0.85:
                    c.set(x, y, mix((255, 250, 214), base, min(1, d * 1.2)))
    elif style == "vein":
        for y in range(h):
            for x in range(w):
                d = min((x + 0.5) / w, 1 - (x + 0.5) / w, (y + 0.5) / h, 1 - (y + 0.5) / h) * 2
                c.set(x, y, mix((22, 128, 102), base, min(1, d * 2.2)))
        n = value_noise(rng, w, h, 3)
        for i, v in enumerate(n):
            if v > 0.25:
                c.p[i] = mix(c.p[i], (208, 255, 228), (v - 0.25))
    return c


def face_size(face, c):
    dx, dy, dz = (c["to"][i] - c["from"][i] for i in range(3))
    if face in ("north", "south"):
        return dx, dy
    if face in ("east", "west"):
        return dz, dy
    return dx, dz


def _pack(rects, size):
    """rects: [(key, w, h)] -> {key: (x, y)} or None."""
    out = {}
    x = y = shelf = 0
    for key, w, h in sorted(rects, key=lambda r: (-r[2], -r[1])):
        if w + 2 > size:
            return None
        if x + w + 2 > size:
            y += shelf
            x = shelf = 0
        if y + h + 2 > size:
            return None
        out[key] = (x + 1, y + 1)
        x += w + 2
        shelf = max(shelf, h + 2)
    return out


def build_atlases(name, cubes, share=False):
    """share=True lets identical cubes (size and materials) reuse one patch of the atlas."""
    hidden = ("hitbox", "shadow")
    canon, alias = {}, {}
    if share:
        for bone, c in cubes:
            if bone.name in hidden:
                continue
            sig = (tuple(round(c["to"][i] - c["from"][i], 2) for i in range(3)), c["mat"],
                   tuple(sorted(c["faces"].items())))
            alias[c["seed"]] = canon.setdefault(sig, c["seed"])
    for density in (2.0, 1.5, 1.0, 0.75):
        for size in (256, 512):
            groups = ([], [])
            for bone, c in cubes:
                if bone.name in hidden or alias.get(c["seed"], c["seed"]) != c["seed"]:
                    continue
                for face in FACES:
                    mat = c["faces"].get(face, c["mat"])
                    fw, fh = face_size(face, c)
                    w, h = max(1, int(round(fw * density))), max(1, int(round(fh * density)))
                    groups[1 if MATERIALS[mat][2] else 0].append(((c["seed"], face, mat), w, h))
            placed = [_pack(g, size) for g in groups]
            if all(p is not None for p in placed):
                result = _render(name, cubes, size, density, groups, placed)
                for seed, first in alias.items():
                    result[2][seed] = result[2][first]
                return result
    raise RuntimeError("atlas does not fit for " + name)


def _render(name, cubes, size, density, groups, placed):
    images = [[(0, 0, 0, 0)] * (size * size) for _ in range(2)]
    uvs = {}
    for index, (rects, pos) in enumerate(zip(groups, placed)):
        img = images[index]
        for key, w, h in rects:
            seed, face, mat = key
            x0, y0 = pos[key]
            r = random.Random("%s/%d/%s" % (name, seed, face))
            canvas = paint(mat, w, h, face, r)
            for y in range(-1, h + 1):  # 1 px bleed stops seams
                for x in range(-1, w + 1):
                    col = canvas.get(x, y)
                    img[(y0 + y) * size + x0 + x] = (col[0], col[1], col[2], 255)
            uvs.setdefault(seed, {})[face] = {"uv": [x0, y0, x0 + w, y0 + h], "texture": index}
    for bone, c in cubes:
        if c["seed"] not in uvs:
            uvs[c["seed"]] = {f: {"uv": [0, 0, 1, 1], "texture": 0} for f in FACES}
    suffixes = ("main", "glow")
    out = [(suffixes[i], images[i]) for i in range(2) if i == 0 or groups[1]]
    return size, density, uvs, out
