package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.Bone;
import com.blockforge.chaoscraft.api.rig.Part;
import com.blockforge.chaoscraft.api.rig.Shapes;
import org.joml.Vector3f;

/** Prison ironwork for the dodge set. Everything built here is looks only. */
final class Gear {
    private Gear() {}

    static Part box(Bone bone, String block, float x, float y, float z, float sx, float sy, float sz) {
        Part part = Part.box(block, x, y, z, sx, sy, sz).ghost();
        bone.add(part);
        return part;
    }

    static Part beam(Bone bone, String block, float x1, float y1, float z1, float x2, float y2, float z2,
                     float thick) {
        Part part = Shapes.beam(block, new Vector3f(x1, y1, z1), new Vector3f(x2, y2, z2), thick).ghost();
        bone.add(part);
        return part;
    }

    static void chain(Bone bone, float x1, float y1, float z1, float x2, float y2, float z2, float thick) {
        for (Part part : Shapes.chain(new Vector3f(x1, y1, z1), new Vector3f(x2, y2, z2), thick)) {
            bone.add(part.ghost());
        }
    }

    static void ring(Bone bone, String block, float radius, int segments, float width, float height, float y) {
        for (Part part : Shapes.ring(block, radius, segments, width, height, y)) bone.add(part.ghost());
    }

    static void disc(Bone bone, String block, float radius, float height, float y) {
        for (Part part : Shapes.disc(block, radius, height, y, 4)) bone.add(part.ghost());
    }

    static void orb(Bone bone, String block, float x, float y, float z, float radius) {
        for (Part part : Shapes.orb(block, radius)) {
            part.center.set(x, y, z);
            bone.add(part.ghost());
        }
    }

    /** A dark ball bristling with iron spikes, centred on the bone. */
    static void spikedBall(Bone bone, float radius) {
        orb(bone, "netherite_block", 0, 0, 0, radius * 0.82f);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            box(bone, "iron_block", (float) Math.cos(a) * radius * 0.92f, 0, (float) Math.sin(a) * radius * 0.92f,
                    radius * 0.5f, radius * 0.18f, radius * 0.18f).rotY(-a);
        }
        box(bone, "iron_block", 0, radius * 0.92f, 0, radius * 0.18f, radius * 0.5f, radius * 0.18f);
        box(bone, "iron_block", 0, -radius * 0.92f, 0, radius * 0.18f, radius * 0.5f, radius * 0.18f);
    }

    /** A sharpened iron stake standing on the floor. */
    static void stake(Bone bone, float x, float z, float height) {
        box(bone, "iron_block", x, height * 0.4f, z, 0.22f, height * 0.8f, 0.22f);
        box(bone, "netherite_block", x, height * 0.86f, z, 0.13f, height * 0.28f, 0.13f).rotY(Math.PI / 4);
    }

    /** A thick post with a banded foot and a spiked cap. */
    static void post(Bone bone, String block, float x, float z, float height, float width) {
        box(bone, "polished_blackstone", x, 0.2f, z, width * 1.6f, 0.4f, width * 1.6f);
        box(bone, block, x, height / 2, z, width, height, width);
        box(bone, "netherite_block", x, height * 0.75f, z, width * 1.25f, 0.18f, width * 1.25f);
        box(bone, "netherite_block", x, height + 0.12f, z, width * 0.6f, 0.45f, width * 0.6f).rotY(Math.PI / 4);
    }

    /** A wall of upright bars with a rail along the top. */
    static void bars(Bone bone, float x1, float z1, float x2, float z2, float height, float apart) {
        float length = (float) Math.hypot(x2 - x1, z2 - z1);
        int count = Math.max(1, Math.round(length / apart));
        for (int i = 0; i <= count; i++) {
            float u = i / (float) count;
            box(bone, "iron_block", x1 + (x2 - x1) * u, height / 2, z1 + (z2 - z1) * u, 0.13f, height, 0.13f);
        }
        beam(bone, "polished_blackstone", x1, height, z1, x2, height, z2, 0.24f);
    }

    /** One oval chain link lying flat, long along z. */
    static void link(Bone bone, String block, float halfWidth, float halfLength, float y, float thick) {
        float straight = Math.max(0.1f, halfLength - halfWidth * 0.6f);
        for (int side = -1; side <= 1; side += 2) {
            box(bone, block, side * halfWidth, y, 0, thick, thick, straight * 2);
            box(bone, block, 0, y, side * halfLength, halfWidth * 1.1f, thick, thick);
            box(bone, block, side * halfWidth * 0.77f, y, straight + (halfLength - straight) * 0.55f,
                    thick, thick, halfWidth * 0.7f).rotY(-side * Math.PI / 5);
            box(bone, block, side * halfWidth * 0.77f, y, -straight - (halfLength - straight) * 0.55f,
                    thick, thick, halfWidth * 0.7f).rotY(side * Math.PI / 5);
        }
    }

    /** A golden key lying flat, about a block and a half long at scale one. */
    static void key(Bone bone, float s) {
        box(bone, "gold_block", 0, 0, 0.1f * s, 0.16f * s, 0.14f * s, 0.9f * s).glow(0xFFD24A);
        box(bone, "gold_block", 0.2f * s, 0, 0.42f * s, 0.26f * s, 0.14f * s, 0.14f * s);
        box(bone, "gold_block", 0.17f * s, 0, 0.18f * s, 0.2f * s, 0.14f * s, 0.12f * s);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            box(bone, "gold_block", (float) Math.sin(a) * 0.3f * s, 0, (-0.6f + (float) Math.cos(a) * 0.3f) * s,
                    0.26f * s, 0.16f * s, 0.14f * s).rotY(a);
        }
    }
}
