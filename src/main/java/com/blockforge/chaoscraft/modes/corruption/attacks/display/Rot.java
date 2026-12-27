package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/** Looks shared by the block display and environmental attacks: rot, sculk and void. */
public final class Rot {
    private Rot() {}

    public static final int PURPLE = 0x9B30FF;
    public static final int SICK = 0x9CE03C;
    public static final int BLOOD = 0xE0203C;
    public static final int SOUL = 0x30E0E0;
    public static final int AMBER = 0xFFB030;
    public static final int WHITE = 0xFFFFFF;

    /** The bone, to be placed: shown again if it was hidden earlier in the same tick. */
    public static Frame.State pose(Frame f, Bone bone) {
        Frame.State state = f.bone(bone);
        state.visible = true;
        return state;
    }

    /** A block that is only for looking at. */
    public static Part box(String block, float x, float y, float z, float sx, float sy, float sz) {
        return Part.box(block, x, y, z, sx, sy, sz).ghost();
    }

    public static Part beam(String block, float x1, float y1, float z1, float x2, float y2, float z2, float thick) {
        return Shapes.beam(block, new Vector3f(x1, y1, z1), new Vector3f(x2, y2, z2), thick).ghost();
    }

    /** A rough ball round a point. */
    public static void orb(Bone bone, String block, float x, float y, float z, float radius) {
        for (Part part : Shapes.orb(block, radius)) {
            part.center.add(x, y, z);
            bone.add(part.ghost());
        }
    }

    /** A filled circle lying flat. */
    public static void disc(Bone bone, String block, float radius, float thickness, float y) {
        for (Part part : Shapes.disc(block, radius, thickness, y, 5)) bone.add(part.ghost());
    }

    /** A flat ring of thin pieces. */
    public static void hoop(Bone bone, String block, float radius, int pieces, float width, float height, float y) {
        float length = (float) (2 * Math.PI * radius / pieces) * 1.08f;
        for (int i = 0; i < pieces; i++) {
            double a = 2 * Math.PI * i / pieces;
            bone.add(box(block, (float) Math.sin(a) * radius, y, (float) Math.cos(a) * radius,
                    length, height, width).rotY(a));
        }
    }

    /** The edge of the patch an attack holds you in: dead roots and sculk stumps, flush with a fence. */
    public static void border(Bone bone, Fence shape) {
        if (shape instanceof Fence.Circle c) {
            circle(bone, c.x(), c.z(), c.radius() + 0.45f);
            if (c.inner() > 0) circle(bone, c.x(), c.z(), Math.max(0.3f, c.inner() - 0.45f));
        } else if (shape instanceof Fence.Box b) {
            float hx = b.halfX() + 0.45f, hz = b.halfZ() + 0.45f;
            int nx = Math.max(4, Math.round(hx)), nz = Math.max(4, Math.round(hz));
            for (int i = 0; i <= nx; i++) {
                float x = b.x() - hx + 2 * hx * i / nx;
                stump(bone, x, b.z() - hz, i);
                stump(bone, x, b.z() + hz, i + 1);
            }
            for (int i = 1; i < nz; i++) {
                float z = b.z() - hz + 2 * hz * i / nz;
                stump(bone, b.x() - hx, z, i);
                stump(bone, b.x() + hx, z, i + 1);
            }
        }
    }

    private static void circle(Bone bone, float x, float z, float radius) {
        int n = Math.max(10, Math.min(44, Math.round(radius * 3)));
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n;
            stump(bone, x + (float) Math.sin(a) * radius, z + (float) Math.cos(a) * radius, i);
        }
    }

    private static void stump(Bone bone, float x, float z, int i) {
        float h = i % 3 == 0 ? 1f : 0.55f;
        bone.add(box(i % 2 == 0 ? "muddy_mangrove_roots" : "sculk", x, h / 2, z, 0.28f, h, 0.28f)
                .rotY(i * 0.9).rotZ(i % 4 < 2 ? 0.25 : -0.2));
    }

    /** A blighted tree, to stand about the rim of an arena. About nine blocks. */
    public static void deadTree(Bone bone, float x, float z, int seed) {
        float h = 3.6f + (seed % 3) * 0.8f;
        bone.add(box(seed % 2 == 0 ? "dark_oak_log" : "stripped_dark_oak_log", x, h / 2, z, 0.7f, h, 0.7f).rotY(seed));
        for (int i = 0; i < 3; i++) {
            double a = seed * 2.3 + i * 2.1;
            float y = h * (0.55f + i * 0.17f), reach = 1.9f - i * 0.3f;
            bone.add(beam("dark_oak_log", x, y, z, x + (float) Math.sin(a) * reach, y + 1.1f,
                    z + (float) Math.cos(a) * reach, 0.24f));
        }
        bone.add(box("sculk", x + 0.3f, h * 0.35f, z, 0.5f, 0.8f, 0.5f).rotY(seed * 0.7));
        bone.add(box("shroomlight", x - 0.36f, h * 0.6f, z + 0.1f, 0.24f, 0.3f, 0.24f));
    }

    /** A wet splash of rot. */
    public static void burst(Frame f, float x, float y, float z, float spread) {
        f.particle("SQUID_INK", x, y, z, 14, spread);
        f.particle("SCULK_SOUL", x, y, z, 5, spread);
        f.particle("ITEM_SLIME", x, y, z, 10, spread);
    }

    /** Something heavy landing or blowing apart. */
    public static void boom(Frame f, float x, float y, float z) {
        f.particle("EXPLOSION", x, y, z, 3, 0.8f);
        f.sound("entity.generic.explode", x, y, z, 1.4f, 0.6f);
        f.sound("block.sculk_shrieker.break", x, y, z, 1.4f, 0.6f);
    }

    /** Dust along a line on the floor, at most {@code most} puffs. */
    public static void trail(Frame f, int rgb, float x1, float z1, float x2, float z2, float y, int most) {
        float length = (float) Math.hypot(x2 - x1, z2 - z1);
        int n = Math.max(2, Math.min(most, Math.round(length * 1.5f)));
        for (int i = 0; i <= n; i++) {
            float p = i / (float) n;
            f.dust(rgb, x1 + (x2 - x1) * p, y, z1 + (z2 - z1) * p, 1, 0.05f, 1.2f);
        }
    }

    /** Dust round a circle on the floor. */
    public static void ringDust(Frame f, int rgb, float x, float z, float radius, float y, int dots) {
        for (int i = 0; i < dots; i++) {
            double a = 2 * Math.PI * i / dots;
            f.dust(rgb, x + (float) Math.sin(a) * radius, y, z + (float) Math.cos(a) * radius, 1, 0, 1.2f);
        }
    }
}
