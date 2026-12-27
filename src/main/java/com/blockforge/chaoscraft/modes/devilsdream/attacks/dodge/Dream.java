package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.Bone;
import com.blockforge.chaoscraft.api.rig.Part;
import com.blockforge.chaoscraft.api.rig.Shapes;
import org.joml.Vector3f;

/** The furniture of the nightmare. Everything built here is looks only. */
final class Dream {
    private Dream() {}

    static Part part(String block, float x, float y, float z, float sx, float sy, float sz) {
        return Part.box(block, x, y, z, sx, sy, sz).ghost();
    }

    static Bone box(Bone bone, String block, float x, float y, float z, float sx, float sy, float sz) {
        return bone.add(part(block, x, y, z, sx, sy, sz));
    }

    static Bone ring(Bone bone, String block, float radius, int segments, float width, float height, float y) {
        for (Part part : Shapes.ring(block, radius, segments, width, height, y)) bone.add(part.ghost());
        return bone;
    }

    static Bone disc(Bone bone, String block, float radius, float thickness, float y, int layers) {
        for (Part part : Shapes.disc(block, radius, thickness, y, layers)) bone.add(part.ghost());
        return bone;
    }

    static Bone orb(Bone bone, String block, float x, float y, float z, float radius) {
        for (Part part : Shapes.orb(block, radius)) {
            part.center.add(x, y, z);
            bone.add(part.ghost());
        }
        return bone;
    }

    static Bone beam(Bone bone, String block, float ax, float ay, float az, float bx, float by, float bz, float thick) {
        return bone.add(Shapes.beam(block, new Vector3f(ax, ay, az), new Vector3f(bx, by, bz), thick).ghost());
    }

    /** A door frame facing -z, with nothing but dark behind it. */
    static void doorFrame(Bone bone, float width, float height) {
        float half = width / 2;
        box(bone, "crimson_hyphae", -half - 0.2f, height / 2, 0, 0.4f, height, 0.5f);
        box(bone, "crimson_hyphae", half + 0.2f, height / 2, 0, 0.4f, height, 0.5f);
        box(bone, "polished_blackstone_bricks", 0, height + 0.25f, 0, width + 1.1f, 0.5f, 0.65f);
        box(bone, "black_concrete", 0, height / 2, 0.18f, width, height, 0.08f);
        box(bone, "polished_blackstone", 0, 0.08f, -0.25f, width + 0.6f, 0.16f, 0.5f);
        box(bone, "wither_skeleton_skull", 0, height + 0.75f, 0, 0.9f, 0.9f, 0.9f);
    }

    /** The leaf of a door, hinged on its own origin and reaching toward +x. */
    static void doorLeaf(Bone bone, float width, float height) {
        box(bone, "crimson_planks", width / 2, height / 2, -0.1f, width - 0.05f, height - 0.05f, 0.16f);
        box(bone, "crimson_stem", width / 2, height * 0.73f, -0.2f, width * 0.66f, height * 0.3f, 0.07f);
        box(bone, "crimson_stem", width / 2, height * 0.28f, -0.2f, width * 0.66f, height * 0.34f, 0.07f);
        box(bone, "gold_block", width - 0.28f, height * 0.5f, -0.25f, 0.18f, 0.18f, 0.14f);
    }

    /** An eyeball looking toward -z: white, iris and slit pupil. */
    static void eyeball(Bone bone, float radius, String iris) {
        orb(bone, "smooth_quartz", 0, 0, 0, radius);
        box(bone, iris, 0, 0, -radius * 1.05f, radius * 0.95f, radius * 0.95f, radius * 0.18f);
        box(bone, "black_concrete", 0, 0, -radius * 1.17f, radius * 0.22f, radius * 0.8f, radius * 0.14f);
    }

    /** One eyelid: a curved row of dark blocks across the front of an eyeball. */
    static void lid(Bone bone, float radius, String block) {
        for (int i = -3; i <= 3; i++) {
            double a = Math.toRadians(i * 24);
            float x = (float) Math.sin(a) * radius * 1.28f;
            float z = -(float) Math.cos(a) * radius * 1.28f;
            bone.add(part(block, x, 0, z, radius * 0.6f, radius * 0.78f, radius * 0.2f).rotY(-a));
        }
    }

    /** A hand lying palm down, fingers toward +z, about {@code s * 2} wide. */
    static void hand(Bone bone, String skin, String claw, float s) {
        box(bone, skin, 0, 0, 0, 1.8f * s, 0.7f * s, 1.6f * s);
        box(bone, skin, 0, 0.1f * s, -1.2f * s, 1.2f * s, 0.6f * s, 0.9f * s);
        float[] length = {1.3f, 1.7f, 1.55f, 1.15f};
        for (int i = 0; i < 4; i++) {
            float x = (-0.66f + 0.44f * i) * s;
            float reach = length[i] * s;
            box(bone, skin, x, 0.05f * s, 0.75f * s + reach / 2, 0.36f * s, 0.42f * s, reach);
            box(bone, claw, x, -0.12f * s, 0.75f * s + reach + 0.18f * s, 0.2f * s, 0.24f * s, 0.45f * s);
        }
        bone.add(part(skin, -1.15f * s, 0, 0.2f * s, 0.45f * s, 0.45f * s, 1.3f * s).rotY(-0.7));
        bone.add(part(claw, -1.65f * s, -0.1f * s, 0.8f * s, 0.22f * s, 0.24f * s, 0.45f * s).rotY(-0.7));
    }

    /** A porcelain face looking toward -z, about {@code 2s} tall. */
    static void mask(Bone bone, String face, String eye, float s) {
        box(bone, face, 0, 0.1f * s, 0, 1.4f * s, 1.5f * s, 0.3f * s);
        box(bone, face, 0, -0.85f * s, 0.02f * s, 0.95f * s, 0.45f * s, 0.26f * s);
        box(bone, face, 0, 0.98f * s, 0.02f * s, 1.05f * s, 0.3f * s, 0.26f * s);
        box(bone, "black_concrete", -0.34f * s, 0.3f * s, -0.18f * s, 0.34f * s, 0.24f * s, 0.08f * s);
        box(bone, "black_concrete", 0.34f * s, 0.3f * s, -0.18f * s, 0.34f * s, 0.24f * s, 0.08f * s);
        box(bone, eye, -0.34f * s, 0.3f * s, -0.23f * s, 0.11f * s, 0.11f * s, 0.05f * s);
        box(bone, eye, 0.34f * s, 0.3f * s, -0.23f * s, 0.11f * s, 0.11f * s, 0.05f * s);
        box(bone, "red_concrete", 0, -0.5f * s, -0.18f * s, 0.62f * s, 0.12f * s, 0.08f * s);
        box(bone, "black_concrete", 0, -0.05f * s, -0.2f * s, 0.14f * s, 0.34f * s, 0.14f * s);
    }

    /** A skull about {@code s} across, facing -z. */
    static void skull(Bone bone, float x, float y, float z, float s) {
        box(bone, "bone_block", x, y + 0.12f * s, z, s, 0.75f * s, s);
        box(bone, "bone_block", x, y - 0.38f * s, z - 0.06f * s, 0.7f * s, 0.26f * s, 0.8f * s);
        box(bone, "black_concrete", x - 0.22f * s, y + 0.08f * s, z - 0.51f * s, 0.26f * s, 0.24f * s, 0.05f * s);
        box(bone, "black_concrete", x + 0.22f * s, y + 0.08f * s, z - 0.51f * s, 0.26f * s, 0.24f * s, 0.05f * s);
        box(bone, "black_concrete", x, y - 0.16f * s, z - 0.51f * s, 0.12f * s, 0.14f * s, 0.05f * s);
    }

    /** A thick candle standing on the floor, its wick at the top. */
    static void candle(Bone bone, float height, float width) {
        box(bone, "bone_block", 0, height / 2, 0, width, height, width);
        box(bone, "smooth_quartz", width * 0.42f, height - 0.35f, 0, width * 0.3f, 0.7f, width * 0.35f);
        box(bone, "smooth_quartz", -width * 0.3f, height - 0.6f, width * 0.42f, width * 0.3f, 1.0f, width * 0.3f);
        box(bone, "polished_blackstone", 0, 0.12f, 0, width + 0.5f, 0.24f, width + 0.5f);
        box(bone, "black_concrete", 0, height + 0.15f, 0, 0.1f, 0.3f, 0.1f);
    }

    static void flame(Bone bone, float s, String outer, String inner) {
        bone.add(part(outer, 0, 0, 0, 0.55f * s, 0.8f * s, 0.55f * s).rotY(Math.PI / 4));
        box(bone, inner, 0, 0.55f * s, 0, 0.3f * s, 0.55f * s, 0.3f * s);
    }
}
