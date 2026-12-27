package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/** The things a training ground is furnished with. Everything here is looks only. */
final class Props {
    private Props() {}

    static Part box(String block, float x, float y, float z, float sx, float sy, float sz) {
        return Part.box(block, x, y, z, sx, sy, sz).ghost();
    }

    static Bone ghost(Bone bone) {
        bone.parts.forEach(Part::ghost);
        return bone;
    }

    static Part beam(String block, float x1, float y1, float z1, float x2, float y2, float z2, float thick) {
        return Shapes.beam(block, new Vector3f(x1, y1, z1), new Vector3f(x2, y2, z2), thick).ghost();
    }

    /** A bar from one point to another, painted in turns of two colours. */
    static void striped(Bone bone, String a, String b, Vector3f from, Vector3f to, float thick, int pieces) {
        Vector3f step = new Vector3f(to).sub(from).div(pieces);
        for (int i = 0; i < pieces; i++) {
            Vector3f start = new Vector3f(step).mul(i).add(from);
            Vector3f end = new Vector3f(start).add(step);
            bone.add(Shapes.beam(i % 2 == 0 ? a : b, start, end, thick).ghost());
        }
    }

    /** A straw practice dummy, about three blocks tall at size 1, facing +z. */
    static void dummy(Bone bone, float s, String shirt) {
        bone.add(box("oak_planks", 0, 0.08f * s, 0, 1.1f * s, 0.16f * s, 1.1f * s));
        bone.add(box("stripped_oak_log", 0, 0.5f * s, 0, 0.3f * s, 0.9f * s, 0.3f * s));
        bone.add(box("hay_block", 0, 1.4f * s, 0, 0.9f * s, 1.1f * s, 0.6f * s));
        bone.add(box(shirt, 0, 1.3f * s, 0.01f * s, 0.96f * s, 0.6f * s, 0.66f * s));
        bone.add(box("target", 0, 1.4f * s, 0.36f * s, 0.42f * s, 0.42f * s, 0.1f * s));
        bone.add(box("stripped_oak_log[axis=x]", 0, 1.78f * s, 0, 2.1f * s, 0.2f * s, 0.2f * s));
        bone.add(box("hay_block", -1.1f * s, 1.78f * s, 0, 0.32f * s, 0.36f * s, 0.36f * s));
        bone.add(box("hay_block", 1.1f * s, 1.78f * s, 0, 0.32f * s, 0.36f * s, 0.36f * s));
        bone.add(box("carved_pumpkin[facing=south]", 0, 2.35f * s, 0, 0.75f * s, 0.75f * s, 0.75f * s));
        bone.add(box("red_wool", 0, 2.82f * s, 0, 0.6f * s, 0.2f * s, 0.6f * s));
    }

    private static final String[] DIGITS = {
            "111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001",
            "111100111001111", "111100111101111", "111001001001001", "111101111101111", "111101111001111"};

    /** A number painted flat on the floor, the right way up for someone looking toward +z. */
    static void floorNumber(Bone bone, int digit, float cx, float y, float cz, float cell, String block) {
        String rows = DIGITS[digit];
        for (int i = 0; i < 15; i++) {
            if (rows.charAt(i) != '1') continue;
            bone.add(box(block, cx + (1 - i % 3) * cell, y, cz + (2 - i / 3) * cell, cell, 0.05f, cell));
        }
    }

    /** A number standing up, readable from the -z side; its middle is at (cx, cy, cz). */
    static void signNumber(Bone bone, int digit, float cx, float cy, float cz, float cell, String block) {
        String rows = DIGITS[digit];
        for (int i = 0; i < 15; i++) {
            if (rows.charAt(i) != '1') continue;
            bone.add(box(block, cx + (1 - i % 3) * cell, cy + (2 - i / 3) * cell, cz, cell, cell, 0.12f));
        }
    }
}
