#!/usr/bin/env python3
"""Checks the cc_* .bbmodel files and their timing sheets.

    python me_validate.py [model_id ...]
"""

import base64
import json
import os
import struct
import sys
import uuid

sys.dont_write_bytecode = True
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from me_rig import MODEL_DIR  # noqa: E402

MODELS = {
    "cc_gaoler": {"spawn": "once", "idle": "loop", "walk": "loop", "swing_low": "once", "swing_high": "once",
                  "slam": "once", "stunned": "loop", "death": "hold"},
    "cc_chain_leviathan": {"spawn": "once", "breach": "once", "idle": "loop", "death": "hold"},
    "cc_portcullis_colossus": {"spawn": "once", "idle": "loop", "slam_left": "once", "slam_right": "once",
                               "slam_both": "once", "death": "hold"},
}
# These may hit within less than a second: with them it is where you stand that keeps you alive, not how fast you jump
QUICK = ("cc_bn_",)
TAGS = ("h_", "hi_", "b_", "ob_", "p_", "g_", "tag_", "l_", "ih_", "ir_", "il_", "seg_", "segf_", "tl_",
        "tlf_", "ik[", "jig_", "jig[", "col[", "phead_", "prarm_", "plarm_", "pbody_", "prleg_", "plleg_", "limb[")


def validate(model_id):
    errors = []
    err = errors.append
    with open(os.path.join(MODEL_DIR, model_id + ".bbmodel"), encoding="utf-8") as f:
        d = json.load(f)
    res = (d["resolution"]["width"], d["resolution"]["height"])
    seen = set()

    def check_uuid(u):
        try:
            uuid.UUID(u)
        except ValueError:
            err("bad uuid " + u)
        if u in seen:
            err("duplicate uuid " + u)
        seen.add(u)

    elements = {}
    for e in d["elements"]:
        check_uuid(e["uuid"])
        elements[e["uuid"]] = e
    bones, names, used = {}, set(), []

    def walk(g):
        check_uuid(g["uuid"])
        name = g["name"]
        if name in names:
            err("duplicate bone name " + name)
        names.add(name)
        if name not in ("h_head", "hi_head") and name.startswith(TAGS):
            err("bone name would be read as a ModelEngine tag: " + name)
        cubes = []
        bones[g["uuid"]] = (name, g, cubes)
        for c in g["children"]:
            if isinstance(c, dict):
                walk(c)
            elif c in elements:
                used.append(c)
                cubes.append(elements[c])
            else:
                err("outliner child missing: " + c)

    for g in d["outliner"]:
        walk(g)
    if sorted(used) != sorted(elements):
        err("every element must be in the outliner exactly once")

    for name, group, cubes in bones.values():
        for e in cubes:
            if "origin" not in e or len(e["origin"]) != 3:
                err("cube without origin " + e["name"])
            rot = e.get("rotation", [0, 0, 0])
            nonzero = [v for v in rot if abs(v) > 1e-6]
            if len(nonzero) > 1 or any(abs(v) not in (22.5, 45) for v in nonzero):
                err("illegal cube rotation %s on %s" % (rot, e["name"]))
            for i in range(3):
                if e["from"][i] > e["to"][i]:
                    err("from > to on " + e["name"])
                reach = max(abs(e["from"][i] - group["origin"][i]), abs(e["to"][i] - group["origin"][i]))
                if reach > 56 and name not in ("hitbox", "shadow"):   # those two are never item models
                    err("%s reaches %.0f units from the pivot of %s" % (e["name"], reach, name))
            for face, data in e["faces"].items():
                u1, v1, u2, v2 = data["uv"]
                if not (0 <= min(u1, u2) and max(u1, u2) <= res[0] and 0 <= min(v1, v2) and max(v1, v2) <= res[1]):
                    err("uv outside texture on %s %s" % (e["name"], face))
                if not 0 <= data["texture"] < len(d["textures"]):
                    err("bad texture index on " + e["name"])

    for t in d["textures"]:
        raw = base64.b64decode(t["source"].split(",", 1)[1])
        if raw[:8] != b"\x89PNG\r\n\x1a\n" or struct.unpack(">II", raw[16:24]) != res:
            err("texture %s is not a %dx%d PNG" % (t["name"], res[0], res[1]))

    by_name = {n: (g, c) for n, g, c in bones.values()}
    if "hitbox" not in by_name or len(by_name["hitbox"][1]) != 1:
        err("need a hitbox bone with exactly one cube")
    else:
        g, c = by_name["hitbox"]
        if abs((c[0]["to"][0] - c[0]["from"][0]) - (c[0]["to"][2] - c[0]["from"][2])) > 1e-6:
            err("hitbox x and z widths must match")
        if g["origin"][1] <= 0:
            err("eye height (hitbox pivot y) must be above 0")
    if "shadow" not in by_name:
        err("need a shadow bone")

    anims = {a["name"]: a for a in d["animations"]}
    want = MODELS.get(model_id, {})
    for name, loop in want.items():
        if name not in anims:
            err("missing animation " + name)
        elif anims[name]["loop"] != loop:
            err("%s should loop=%s" % (name, loop))
    hitbox_uuid = next((u for u, (n, _, _) in bones.items() if n == "hitbox"), None)
    for a in d["animations"]:
        for uid, animator in a["animators"].items():
            if uid not in bones or bones[uid][0] != animator["name"]:
                err("%s animates an unknown bone %s" % (a["name"], animator["name"]))
            if uid == hitbox_uuid:
                err("hitbox must not be animated")
            for k in animator["keyframes"]:
                if not -1e-6 <= k["time"] <= a["length"] + 1e-6:
                    err("%s key outside length at %s" % (a["name"], k["time"]))
                if k["channel"] not in ("rotation", "position", "scale"):
                    err("bad channel " + k["channel"])
                if k["interpolation"] not in ("linear", "catmullrom", "step"):
                    err("bad interpolation " + k["interpolation"])

    with open(os.path.join(MODEL_DIR, model_id + ".timing.json"), encoding="utf-8") as f:
        timing = json.load(f)
    if timing["model"] != model_id:
        err("timing sheet names another model")
    if set(timing["animations"]) != set(anims):
        err("timing sheet must list every animation")
    fields = {"sector": ("x", "z", "rMin", "rMax", "yMin", "yMax", "angleFrom", "angleTo", "sweep"),
              "circle": ("x", "z", "r", "yMin", "yMax"),
              "lane": ("x", "z", "length", "width", "yMin", "yMax"),
              "ring": ("x", "z", "rFrom", "rTo", "width", "yMin", "yMax")}
    for name, entry in timing["animations"].items():
        length = anims.get(name, {}).get("length", 0)
        if abs(entry["length"] - length) > 1e-6:
            err("%s length differs from the bbmodel" % name)
        for h in entry["hits"]:
            missing = [k for k in ("from", "to") + fields.get(h["type"], ()) if k not in h]
            if h["type"] not in fields or missing:
                err("%s bad hit %s missing %s" % (name, h.get("type"), missing))
                continue
            if not 0 <= h["from"] < h["to"] <= length + 1e-6:
                err("%s hit time outside the animation %s-%s" % (name, h["from"], h["to"]))
            if h["from"] < 1.0 - 1e-6 and not model_id.startswith(QUICK):
                err("%s hit at %.2f has less than 1 s of wind-up" % (name, h["from"]))
            if name == "swing_low" and h["yMax"] > 0.75:
                err("swing_low yMax %.2f is not jumpable" % h["yMax"])
            if name == "swing_high" and (h["yMin"] < 1.55 or h["yMax"] > 2.45):
                err("swing_high %.2f..%.2f cannot be sneaked under" % (h["yMin"], h["yMax"]))
            if h["type"] == "ring" and h["yMax"] > 0.75:
                err("%s ring yMax %.2f is not jumpable" % (name, h["yMax"]))
        for c in entry.get("cues", []):
            if not 0 <= c["at"] <= length + 1e-6:
                err("%s cue outside the animation" % name)

    keys = sum(len(x["keyframes"]) for a in d["animations"] for x in a["animators"].values())
    print("%s: %d cubes, %d bones, %d textures %dx%d, %d animations, %d keyframes -> %s" % (
        model_id, len(elements), len(bones), len(d["textures"]), res[0], res[1], len(anims), keys,
        "OK" if not errors else "%d problems" % len(errors)))
    for e in errors[:30]:
        print("   -", e)
    return errors


if __name__ == "__main__":
    bad = [e for m in (sys.argv[1:] or list(MODELS)) for e in validate(m)]
    sys.exit(1 if bad else 0)
