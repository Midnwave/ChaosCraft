package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/** Blocks and cold effects shared by the block display and environmental attacks. Every block is looks only. */
public final class IceShapes {
    private IceShapes() {}

    private static final Vector3f FORWARD = new Vector3f(0, 0, 1);

    public static Part box(Bone bone, String block, float x, float y, float z, float sx, float sy, float sz) {
        Part part = Part.box(block, x, y, z, sx, sy, sz).ghost();
        bone.add(part);
        return part;
    }

    public static void beam(Bone bone, String block, float x1, float y1, float z1, float x2, float y2, float z2,
                            float thick) {
        bone.add(Shapes.beam(block, new Vector3f(x1, y1, z1), new Vector3f(x2, y2, z2), thick).ghost());
    }

    public static void orb(Bone bone, String block, float x, float y, float z, float radius) {
        for (Part part : Shapes.orb(block, radius)) {
            part.center.set(x, y, z);
            bone.add(part.ghost());
        }
    }

    public static void ring(Bone bone, String block, float radius, int segments, float width, float height, float y) {
        for (Part part : Shapes.ring(block, radius, segments, width, height, y)) bone.add(part.ghost());
    }

    public static void disc(Bone bone, String block, float radius, float thickness, float y, int layers) {
        for (Part part : Shapes.disc(block, radius, thickness, y, layers)) bone.add(part.ghost());
    }

    /** An icicle hanging from {@code top}. */
    public static void icicle(Bone bone, float x, float top, float z, float length, float width) {
        float a = length * 0.4f, b = length * 0.33f, c = length - a - b;
        box(bone, "packed_ice", x, top - a / 2, z, width, a, width);
        box(bone, "ice", x, top - a - b / 2, z, width * 0.66f, b, width * 0.66f).rotY(Math.PI / 4);
        box(bone, "light_blue_stained_glass", x, top - a - b - c / 2, z, width * 0.3f, c, width * 0.3f);
    }

    /** A spike of ice standing on {@code base}. */
    public static void spike(Bone bone, float x, float base, float z, float height, float width) {
        float a = height * 0.4f, b = height * 0.33f, c = height - a - b;
        box(bone, "packed_ice", x, base + a / 2, z, width, a, width);
        box(bone, "ice", x, base + a + b / 2, z, width * 0.66f, b, width * 0.66f).rotY(Math.PI / 4);
        box(bone, "light_blue_stained_glass", x, base + a + b + c / 2, z, width * 0.3f, c, width * 0.3f);
    }

    /** A circle of low shards marking the ground an attack holds you to. */
    public static void rim(Bone bone, float radius) {
        int count = Math.round((float) (Math.PI * 2 * radius) / 1.7f);
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count;
            float x = (float) Math.sin(a) * radius, z = (float) Math.cos(a) * radius;
            float h = i % 3 == 0 ? 1.1f : 0.6f;
            beam(bone, i % 2 == 0 ? "packed_ice" : "ice", x, 0, z, x * 1.04f, h, z * 1.04f, 0.28f);
        }
    }

    /** The same edge round a rectangle. */
    public static void rimBox(Bone bone, float halfX, float halfZ) {
        for (int side = -1; side <= 1; side += 2) {
            for (float x = -halfX; x <= halfX + 0.01f; x += 1.8f) {
                beam(bone, "packed_ice", x, 0, side * halfZ, x, 0.8f, side * (halfZ + 0.15f), 0.28f);
            }
            for (float z = -halfZ + 1.8f; z < halfZ - 0.5f; z += 1.8f) {
                beam(bone, "ice", side * halfX, 0, z, side * (halfX + 0.15f), 0.8f, z, 0.28f);
            }
        }
    }

    /** A bone holding one bar a block long, to be stretched between two points with {@link #stretch}. */
    public static void bar(Bone bone, String block, float thick) {
        box(bone, block, 0, 0, 0.5f, thick, thick, 1);
    }

    public static Frame.State stretch(Frame f, Bone bone, float x1, float y1, float z1, float x2, float y2, float z2) {
        Frame.State state = f.bone(bone).at(x1, y1, z1);
        Vector3f way = new Vector3f(x2 - x1, y2 - y1, z2 - z1);
        float length = way.length();
        if (length < 1e-3f) {
            state.hide();
            return state;
        }
        state.rot.rotationTo(FORWARD, way.div(length));
        state.scale.set(1, 1, length);
        return state;
    }

    // ---- Effects ----

    public static void shatter(Frame f, float x, float y, float z) {
        f.particle("ITEM_SNOWBALL", x, y, z, 10, 0.6f);
        f.particle("SNOWFLAKE", x, y, z, 10, 0.8f);
        f.sound("block.glass.break", x, y, z, 1.6f, 0.6f);
    }

    public static void thud(Frame f, float x, float z) {
        f.particle("EXPLOSION", x, 0.5f, z, 2, 0.8f);
        f.particle("SNOWFLAKE", x, 0.4f, z, 20, 1.3f);
        f.sound("entity.generic.explode", x, 0.5f, z, 1.6f, 0.6f);
        f.sound("block.glass.break", x, 0.5f, z, 2f, 0.5f);
    }

    public static void frost(Frame f, float x, float y, float z, int count, float spread) {
        f.particle("SNOWFLAKE", x, y, z, count, spread);
    }

    /** Frostbite for whoever stands inside, as a percentage of the meter. */
    public static void chill(Frame f, int percent, float x, float z, float radius) {
        f.affect("frostbite", percent, x, z, radius);
    }

    /** A ring of coloured sparks flat on the floor. */
    public static void dustRing(Frame f, float x, float z, float radius, int colour, int most) {
        int points = Math.max(10, Math.min(most, Math.round(radius * 6)));
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            f.dust(colour, x + (float) Math.sin(a) * radius, 0.2f, z + (float) Math.cos(a) * radius, 1, 0.05f, 1.4f);
        }
    }

    // ---- Maths ----

    public static float heading(float dx, float dz) {
        return (float) Math.atan2(dx, dz);
    }

    public static float length(float dx, float dz) {
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    public static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
