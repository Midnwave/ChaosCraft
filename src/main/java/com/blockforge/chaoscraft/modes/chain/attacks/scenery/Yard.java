package com.blockforge.chaoscraft.modes.chain.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/** Prison-yard pieces shared by the Chain scenery. Everything built here is looks only. */
final class Yard {
    private Yard() {}

    static Bone box(Bone bone, String block, float x, float y, float z, float sx, float sy, float sz) {
        bone.add(Part.box(block, x, y, z, sx, sy, sz).ghost());
        return bone;
    }

    static Part part(Bone bone, String block, float x, float y, float z, float sx, float sy, float sz) {
        Part part = Part.box(block, x, y, z, sx, sy, sz).ghost();
        bone.add(part);
        return part;
    }

    static void beam(Bone bone, String block, float x1, float y1, float z1, float x2, float y2, float z2, float thick) {
        bone.add(Shapes.beam(block, new Vector3f(x1, y1, z1), new Vector3f(x2, y2, z2), thick).ghost());
    }

    static void chain(Bone bone, float x1, float y1, float z1, float x2, float y2, float z2, float thick) {
        for (Part part : Shapes.chain(new Vector3f(x1, y1, z1), new Vector3f(x2, y2, z2), thick)) bone.add(part.ghost());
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

    /** A golden key lying flat, about a block and a half long. */
    static void key(Bone bone, float y) {
        box(bone, "gold_block", 0, y, 0.1f, 0.16f, 0.12f, 0.9f);
        box(bone, "gold_block", 0.2f, y, 0.42f, 0.26f, 0.12f, 0.14f);
        box(bone, "gold_block", 0.17f, y, 0.18f, 0.2f, 0.12f, 0.12f);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            part(bone, "gold_block", (float) Math.sin(a) * 0.3f, y, -0.6f + (float) Math.cos(a) * 0.3f, 0.26f, 0.14f, 0.14f)
                    .rotY(a).glow(0xFFD24A);
        }
    }

    /** A thick iron post with a banded foot and a spiked cap. */
    static void post(Bone bone, float x, float z, float height, float width) {
        box(bone, "polished_blackstone", x, 0.25f, z, width * 1.6f, 0.5f, width * 1.6f);
        box(bone, "iron_block", x, height / 2, z, width, height, width);
        box(bone, "netherite_block", x, height * 0.72f, z, width * 1.3f, 0.18f, width * 1.3f);
        part(bone, "netherite_block", x, height + 0.12f, z, width * 0.6f, 0.5f, width * 0.6f).rotY(Math.PI / 4);
    }
}
