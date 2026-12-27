package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.Bone;
import com.blockforge.chaoscraft.api.rig.Part;
import com.blockforge.chaoscraft.api.rig.Shapes;
import org.joml.Vector3f;

/** Jail-yard and forge pieces shared by the Chain set pieces. Everything built here is looks only. */
final class IronWorks {
    private IronWorks() {}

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

    /** A dark ball bristling with iron spikes. */
    static void spikedBall(Bone bone, float x, float y, float z, float radius) {
        orb(bone, "netherite_block", x, y, z, radius * 0.8f);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            box(bone, "iron_block", x + (float) Math.cos(a) * radius * 0.92f, y, z + (float) Math.sin(a) * radius * 0.92f,
                    radius * 0.5f, radius * 0.18f, radius * 0.18f).rotY(-a);
        }
        box(bone, "iron_block", x, y + radius * 0.92f, z, radius * 0.18f, radius * 0.5f, radius * 0.18f);
        box(bone, "iron_block", x, y - radius * 0.8f, z, radius * 0.18f, radius * 0.4f, radius * 0.18f);
    }

    /** A great lantern: cap, corner bars, glass and a glowing heart, centred on y. */
    static void lantern(Bone bone, String heart, int glow, float y, float s) {
        box(bone, "polished_blackstone", 0, y + 0.75f * s, 0, 1.4f * s, 0.24f * s, 1.4f * s);
        box(bone, "polished_blackstone", 0, y + 0.98f * s, 0, 0.8f * s, 0.24f * s, 0.8f * s);
        box(bone, "polished_blackstone", 0, y - 0.75f * s, 0, 1.3f * s, 0.22f * s, 1.3f * s);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i;
            box(bone, "netherite_block", (float) Math.cos(a) * 0.8f * s, y, (float) Math.sin(a) * 0.8f * s,
                    0.16f * s, 1.4f * s, 0.16f * s);
        }
        box(bone, heart, 0, y, 0, 0.6f * s, 0.9f * s, 0.6f * s).glow(glow);
        box(bone, "orange_stained_glass", 0, y, 0, 1.1f * s, 1.28f * s, 1.1f * s);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * i / 4;
            box(bone, "iron_block", (float) Math.cos(a) * 0.3f * s, y + 1.35f * s + (float) Math.sin(a) * 0.3f * s, 0,
                    0.12f * s, 0.26f * s, 0.12f * s).rotZ(a);
        }
    }

    /** A round cage of iron bars with a hooped top and chains meeting over it. */
    static void cage(Bone bone, float radius, float height, int bars) {
        for (int i = 0; i < bars; i++) {
            double a = Math.PI * 2 * i / bars;
            float x = (float) Math.cos(a) * radius;
            float z = (float) Math.sin(a) * radius;
            box(bone, "iron_block", x, height / 2, z, 0.15f, height, 0.15f).rotY(-a);
        }
        ring(bone, "netherite_block", radius, bars, 0.24f, 0.18f, 0.1f);
        ring(bone, "polished_blackstone", radius, bars, 0.3f, 0.3f, height);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            chain(bone, (float) Math.cos(a) * radius, height, (float) Math.sin(a) * radius,
                    0, height + radius * 0.45f, 0, 0.14f);
        }
    }

    /** A golden key standing upright, about two blocks tall at scale one. */
    static void key(Bone bone, float x, float y, float z, float s) {
        box(bone, "gold_block", x, y, z, 0.2f * s, 1.2f * s, 0.2f * s).glow(0xFFD24A);
        box(bone, "gold_block", x + 0.26f * s, y - 0.45f * s, z, 0.34f * s, 0.16f * s, 0.18f * s);
        box(bone, "gold_block", x + 0.2f * s, y - 0.18f * s, z, 0.24f * s, 0.16f * s, 0.18f * s);
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10;
            box(bone, "gold_block", x + (float) Math.cos(a) * 0.36f * s, y + 0.9f * s + (float) Math.sin(a) * 0.36f * s, z,
                    0.18f * s, 0.26f * s, 0.18f * s).rotZ(a);
        }
    }

    /** A sharpened iron stake standing on the floor. */
    static void stake(Bone bone, float x, float z, float height) {
        box(bone, "iron_block", x, height * 0.4f, z, 0.24f, height * 0.8f, 0.24f);
        box(bone, "netherite_block", x, height * 0.86f, z, 0.14f, height * 0.28f, 0.14f).rotY(Math.PI / 4);
    }
}
