package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.Bone;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/** Faces, hands and horns that several of the dodge attacks wear. Looks only. */
final class Sculpt {
    private Sculpt() {}

    /** A porcelain face looking toward -z, about {@code 2s} tall, centred on its own origin. */
    static void face(Bone b, String skin, float s) {
        box(b, skin, 0, 0.05f * s, 0, 1.5f * s, 1.5f * s, 0.3f * s);
        box(b, skin, 0, -0.88f * s, 0.02f * s, 1.0f * s, 0.42f * s, 0.26f * s);
        box(b, skin, 0, 0.9f * s, 0.02f * s, 1.1f * s, 0.3f * s, 0.26f * s);
        box(b, "black_concrete", -0.36f * s, 0.25f * s, -0.17f * s, 0.42f * s, 0.3f * s, 0.06f * s);
        box(b, "black_concrete", 0.36f * s, 0.25f * s, -0.17f * s, 0.42f * s, 0.3f * s, 0.06f * s);
        box(b, "black_concrete", 0, -0.1f * s, -0.18f * s, 0.14f * s, 0.32f * s, 0.08f * s);
        box(b, "red_concrete", 0, -0.55f * s, -0.17f * s, 0.8f * s, 0.14f * s, 0.06f * s);
        for (int i = -2; i <= 2; i++) {
            box(b, "bone_block", i * 0.15f * s, -0.53f * s, -0.22f * s, 0.09f * s, 0.13f * s, 0.04f * s);
        }
    }

    /** The two pupils that go on a {@link #face}. */
    static void pupils(Bone b, String block, float s, float wide) {
        box(b, block, -0.36f * s, 0.25f * s, -0.23f * s, wide * s, wide * s, 0.06f * s);
        box(b, block, 0.36f * s, 0.25f * s, -0.23f * s, wide * s, wide * s, 0.06f * s);
    }

    /** An open hand standing upright, palm toward -z, fingers up. */
    static void palm(Bone b, String skin, String nail, float s) {
        box(b, skin, 0, 0, 0, 1.2f * s, 1.2f * s, 0.35f * s);
        float[] tall = {0.9f, 1.15f, 1.05f, 0.75f};
        for (int i = 0; i < 4; i++) {
            float x = (-0.45f + 0.3f * i) * s;
            box(b, skin, x, 0.6f * s + tall[i] * s / 2, 0, 0.25f * s, tall[i] * s, 0.3f * s);
            box(b, nail, x, 0.6f * s + tall[i] * s + 0.12f * s, 0, 0.16f * s, 0.26f * s, 0.18f * s);
        }
        beam(b, skin, -0.55f * s, -0.2f * s, 0, -1.05f * s, 0.55f * s, 0, 0.3f * s);
        box(b, skin, 0, -1.1f * s, 0, 0.75f * s, 1.0f * s, 0.3f * s);
    }

    /** Two curling horns over a head whose top is at (0, y, 0). */
    static void horns(Bone b, String block, float y, float wide, float s) {
        for (int side = -1; side <= 1; side += 2) {
            beam(b, block, side * wide, y, 0, side * (wide + 0.55f * s), y + 0.55f * s, 0, 0.42f * s);
            beam(b, block, side * (wide + 0.55f * s), y + 0.55f * s, 0, side * (wide + 0.6f * s), y + 1.25f * s,
                    0, 0.3f * s);
            beam(b, block, side * (wide + 0.6f * s), y + 1.25f * s, 0, side * (wide + 0.3f * s), y + 1.75f * s,
                    -0.15f * s, 0.18f * s);
        }
    }
}
