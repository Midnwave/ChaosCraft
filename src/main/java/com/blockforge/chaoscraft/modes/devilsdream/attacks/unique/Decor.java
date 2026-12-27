package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.Bone;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/** Things from the dreamer's bedroom that several attacks build. Looks only. */
final class Decor {
    private Decor() {}

    /** A person about two blocks tall standing on their own origin, facing -z. */
    static void person(Bone b, String skin, String shirt, String legs, float s) {
        box(b, legs, -0.18f * s, 0.4f * s, 0, 0.3f * s, 0.8f * s, 0.32f * s);
        box(b, legs, 0.18f * s, 0.4f * s, 0, 0.3f * s, 0.8f * s, 0.32f * s);
        box(b, shirt, 0, 1.15f * s, 0, 0.72f * s, 0.72f * s, 0.4f * s);
        box(b, shirt, -0.52f * s, 1.15f * s, 0, 0.26f * s, 0.72f * s, 0.28f * s);
        box(b, shirt, 0.52f * s, 1.15f * s, 0, 0.26f * s, 0.72f * s, 0.28f * s);
        box(b, skin, 0, 1.78f * s, 0, 0.54f * s, 0.54f * s, 0.54f * s);
        box(b, "black_concrete", -0.13f * s, 1.83f * s, -0.28f * s, 0.11f * s, 0.11f * s, 0.04f);
        box(b, "black_concrete", 0.13f * s, 1.83f * s, -0.28f * s, 0.11f * s, 0.11f * s, 0.04f);
    }

    /** A bed lying along z with its pillow at +z. */
    static void bed(Bone b, String wood, String sheet, float wide, float long_) {
        box(b, wood, 0, 0.2f, 0, wide + 0.2f, 0.24f, long_ + 0.2f);
        box(b, "white_wool", 0, 0.42f, 0, wide, 0.22f, long_);
        box(b, sheet, 0, 0.56f, -long_ * 0.17f, wide + 0.08f, 0.12f, long_ * 0.66f);
        box(b, "smooth_quartz", 0, 0.62f, long_ * 0.36f, wide * 0.65f, 0.2f, long_ * 0.18f);
        box(b, wood, 0, 0.85f, long_ / 2 + 0.16f, wide + 0.3f, 1.4f, 0.2f);
        box(b, wood, 0, 0.55f, -long_ / 2 - 0.16f, wide + 0.3f, 0.8f, 0.2f);
    }

    /** An eyeball looking toward -z. */
    static void eyeball(Bone b, float radius, String iris) {
        orb(b, "smooth_quartz", 0, 0, 0, radius);
        box(b, iris, 0, 0, -radius * 1.05f, radius * 0.95f, radius * 0.95f, radius * 0.18f);
        box(b, "black_concrete", 0, 0, -radius * 1.17f, radius * 0.22f, radius * 0.8f, radius * 0.14f);
    }

    /** A porcelain face looking toward -z, about {@code 2s} tall, centred on its origin. */
    static void face(Bone b, String skin, float s) {
        box(b, skin, 0, 0.05f * s, 0, 1.5f * s, 1.5f * s, 0.3f * s);
        box(b, skin, 0, -0.88f * s, 0.02f * s, 1.0f * s, 0.42f * s, 0.26f * s);
        box(b, skin, 0, 0.9f * s, 0.02f * s, 1.1f * s, 0.3f * s, 0.26f * s);
        box(b, "black_concrete", 0, -0.1f * s, -0.18f * s, 0.14f * s, 0.32f * s, 0.08f * s);
        box(b, "red_concrete", 0, -0.55f * s, -0.17f * s, 0.7f * s, 0.16f * s, 0.06f * s);
    }

    /** A pair of eyes for a {@link #face}: shut lids or open pupils. */
    static void eyes(Bone b, String block, float s, float tall) {
        box(b, block, -0.36f * s, 0.25f * s, -0.19f * s, 0.4f * s, tall * s, 0.08f * s);
        box(b, block, 0.36f * s, 0.25f * s, -0.19f * s, 0.4f * s, tall * s, 0.08f * s);
    }

    /** A thin post with a small cap, its top at {@code height}. */
    static void post(Bone b, String wood, String cap, float height) {
        box(b, wood, 0, height / 2, 0, 0.3f, height, 0.3f);
        box(b, "polished_blackstone", 0, 0.1f, 0, 0.9f, 0.2f, 0.9f);
        box(b, cap, 0, height + 0.12f, 0, 0.6f, 0.24f, 0.6f);
    }

    /** A round night-black skull about {@code s} across facing -z, centred on its origin. */
    static void skull(Bone b, float x, float y, float z, float s) {
        box(b, "bone_block", x, y + 0.1f * s, z, s, 0.75f * s, s);
        box(b, "bone_block", x, y - 0.36f * s, z - 0.06f * s, 0.65f * s, 0.24f * s, 0.75f * s);
        box(b, "black_concrete", x - 0.22f * s, y + 0.08f * s, z - 0.52f * s, 0.26f * s, 0.24f * s, 0.05f);
        box(b, "black_concrete", x + 0.22f * s, y + 0.08f * s, z - 0.52f * s, 0.26f * s, 0.24f * s, 0.05f);
    }
}
