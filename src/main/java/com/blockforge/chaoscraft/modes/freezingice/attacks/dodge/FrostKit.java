package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/** Ice structures and cold effects shared by the Freezing Ice attacks. Every block is looks only. */
final class FrostKit {
    private FrostKit() {}

    static Part box(Bone bone, String block, float x, float y, float z, float sx, float sy, float sz) {
        Part part = Part.box(block, x, y, z, sx, sy, sz).ghost();
        bone.add(part);
        return part;
    }

    static void beam(Bone bone, String block, float x1, float y1, float z1, float x2, float y2, float z2, float thick) {
        bone.add(Shapes.beam(block, new Vector3f(x1, y1, z1), new Vector3f(x2, y2, z2), thick).ghost());
    }

    static void orb(Bone bone, String block, float x, float y, float z, float radius) {
        for (Part part : Shapes.orb(block, radius)) {
            part.center.set(x, y, z);
            bone.add(part.ghost());
        }
    }

    static void ring(Bone bone, String block, float radius, int segments, float width, float height, float y) {
        for (Part part : Shapes.ring(block, radius, segments, width, height, y)) bone.add(part.ghost());
    }

    static void disc(Bone bone, String block, float radius, float thickness, float y, int layers) {
        for (Part part : Shapes.disc(block, radius, thickness, y, layers)) bone.add(part.ghost());
    }

    /** An icicle hanging from {@code top}: thick above, sharp below. */
    static void icicle(Bone bone, float x, float top, float z, float length, float width) {
        float a = length * 0.4f, b = length * 0.33f, c = length - a - b;
        box(bone, "packed_ice", x, top - a / 2, z, width, a, width);
        box(bone, "ice", x, top - a - b / 2, z, width * 0.66f, b, width * 0.66f).rotY(Math.PI / 4);
        box(bone, "light_blue_stained_glass", x, top - a - b - c / 2, z, width * 0.3f, c, width * 0.3f);
    }

    /** A spike of ice standing on {@code base}. */
    static void spike(Bone bone, float x, float base, float z, float height, float width) {
        float a = height * 0.4f, b = height * 0.33f, c = height - a - b;
        box(bone, "packed_ice", x, base + a / 2, z, width, a, width);
        box(bone, "ice", x, base + a + b / 2, z, width * 0.66f, b, width * 0.66f).rotY(Math.PI / 4);
        box(bone, "light_blue_stained_glass", x, base + a + b + c / 2, z, width * 0.3f, c, width * 0.3f);
    }

    /** A tall middle spike with smaller ones leaning out of its foot. */
    static void cluster(Bone bone, float x, float z, float height, float spread) {
        spike(bone, x, 0, z, height, height * 0.3f);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + x * 0.7 + z * 0.3;
            float dx = (float) Math.sin(a) * spread, dz = (float) Math.cos(a) * spread;
            beam(bone, i % 2 == 0 ? "ice" : "blue_ice", x, 0, z, x + dx, height * 0.55f, z + dz, height * 0.14f);
        }
    }

    static void boulder(Bone bone, float x, float z, float radius, float height) {
        box(bone, "stone", x, height * 0.4f, z, radius * 1.7f, height * 0.8f, radius * 1.7f);
        box(bone, "andesite", x, height * 0.35f, z, radius * 1.6f, height * 0.7f, radius * 1.6f).rotY(Math.PI / 4);
        box(bone, "cobblestone", x, height * 0.75f, z, radius * 1.3f, height * 0.35f, radius * 1.3f).rotY(0.4);
        box(bone, "snow_block", x, height * 0.95f, z, radius * 1.35f, height * 0.14f, radius * 1.35f).rotY(0.4);
    }

    static void pine(Bone bone, float x, float z, float height) {
        box(bone, "spruce_log", x, height * 0.15f, z, height * 0.12f, height * 0.3f, height * 0.12f);
        for (int i = 0; i < 3; i++) {
            float y = height * (0.35f + 0.22f * i);
            float w = height * (0.55f - 0.14f * i);
            box(bone, "spruce_leaves", x, y, z, w, height * 0.18f, w).rotY(i * 0.6);
            box(bone, "snow_block", x, y + height * 0.1f, z, w * 0.6f, height * 0.05f, w * 0.6f).rotY(i * 0.6);
        }
    }

    /** A circle of low ice shards: the edge of the ground an attack holds you to. */
    static void rim(Bone bone, float radius) {
        int count = Math.round((float) (Math.PI * 2 * radius) / 1.5f);
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count;
            float x = (float) Math.sin(a) * radius, z = (float) Math.cos(a) * radius;
            float h = i % 3 == 0 ? 1.1f : 0.65f;
            beam(bone, i % 2 == 0 ? "packed_ice" : "ice", x, 0, z, x * 1.04f, h, z * 1.04f, 0.28f);
            if (i % 3 == 0) box(bone, "snow_block", x, 0.1f, z, 0.9f, 0.2f, 0.9f).rotY(a);
        }
    }

    /** The same edge around a rectangle. */
    static void rimBox(Bone bone, float halfX, float halfZ) {
        for (int side = -1; side <= 1; side += 2) {
            for (float x = -halfX; x <= halfX + 0.01f; x += 1.6f) {
                beam(bone, "packed_ice", x, 0, side * halfZ, x, 0.8f, side * (halfZ + 0.15f), 0.28f);
            }
            for (float z = -halfZ + 1.6f; z < halfZ - 0.5f; z += 1.6f) {
                beam(bone, "ice", side * halfX, 0, z, side * (halfX + 0.15f), 0.8f, z, 0.28f);
            }
        }
    }

    // ---- Effects ----

    static void shatter(Frame f, float x, float y, float z) {
        f.particle("ITEM_SNOWBALL", x, y, z, 12, 0.6f);
        f.particle("SNOWFLAKE", x, y, z, 12, 0.8f);
        f.sound("block.glass.break", x, y, z, 1.6f, 0.6f);
    }

    static void thud(Frame f, float x, float z) {
        f.particle("EXPLOSION", x, 0.5f, z, 2, 0.8f);
        f.particle("SNOWFLAKE", x, 0.4f, z, 25, 1.4f);
        f.sound("entity.generic.explode", x, 0.5f, z, 1.6f, 0.6f);
        f.sound("block.glass.break", x, 0.5f, z, 2f, 0.5f);
    }

    static void frost(Frame f, float x, float y, float z, int count, float spread) {
        f.particle("SNOWFLAKE", x, y, z, count, spread);
    }

    /** Frostbite for whoever stands inside, as a percentage of the meter. */
    static void chill(Frame f, int percent, float x, float z, float radius) {
        f.affect("frostbite", percent, x, z, radius);
    }

    // ---- Maths ----

    static float heading(float dx, float dz) {
        return (float) Math.atan2(dx, dz);
    }

    static float length(float dx, float dz) {
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** Is a standing player at this spot touched by the zone? */
    static boolean touches(Hit zone, Actor me, float x, float z) {
        Actor probe = new Actor(me.id);
        probe.pos.set(x, 0, z);
        return HitMath.touches(zone, null, probe, java.util.List.of());
    }
}
