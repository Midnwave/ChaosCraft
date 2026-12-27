package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/** Blocks, colours and noises the corruption attacks share. Every part made here is looks only. */
final class Glitch {
    private Glitch() {}

    static final int PURPLE = 0xB030FF;
    static final int MAGENTA = 0xFF20D0;
    static final int CYAN = 0x20E0FF;
    static final int RED = 0xFF3050;
    static final int WHITE = 0xFFFFFF;
    static final int GREEN = 0x40FF90;

    /** The bone, to be placed: shown again if it was hidden earlier in the same tick. */
    static Frame.State pose(Frame f, Bone bone) {
        Frame.State state = f.bone(bone);
        state.visible = true;
        return state;
    }

    static Part box(String block, float x, float y, float z, float sx, float sy, float sz) {
        return Part.box(block, x, y, z, sx, sy, sz).ghost();
    }

    static Part beam(String block, float x1, float y1, float z1, float x2, float y2, float z2, float thick) {
        return Shapes.beam(block, new Vector3f(x1, y1, z1), new Vector3f(x2, y2, z2), thick).ghost();
    }

    /** A cube in the missing-texture checkerboard. */
    static void missing(Bone bone, float x, float y, float z, float size) {
        float h = size / 4;
        for (int i = 0; i < 8; i++) {
            int a = i & 1, b = i >> 1 & 1, c = i >> 2 & 1;
            bone.add(box((a + b + c) % 2 == 0 ? "magenta_concrete" : "black_concrete",
                    x + (a * 2 - 1) * h, y + (b * 2 - 1) * h, z + (c * 2 - 1) * h, size / 2, size / 2, size / 2));
        }
    }

    /** The twelve edges of a box around a middle point. */
    static void wire(Bone bone, String block, float x, float y, float z, float sx, float sy, float sz, float t) {
        float hx = sx / 2, hy = sy / 2, hz = sz / 2;
        for (int a = -1; a <= 1; a += 2) {
            for (int b = -1; b <= 1; b += 2) {
                bone.add(box(block, x, y + a * hy, z + b * hz, sx + t, t, t));
                bone.add(box(block, x + a * hx, y, z + b * hz, t, sy + t, t));
                bone.add(box(block, x + a * hx, y + b * hy, z, t, t, sz + t));
            }
        }
    }

    /** A flat ring of thin pieces lying on the floor. */
    static void hoop(Bone bone, String block, float radius, int pieces, float width, float y) {
        float length = (float) (2 * Math.PI * radius / pieces) * 1.08f;
        for (int i = 0; i < pieces; i++) {
            double a = 2 * Math.PI * i / pieces;
            bone.add(box(block, (float) Math.sin(a) * radius, y, (float) Math.cos(a) * radius,
                    length, 0.09f, width).rotY(a));
        }
    }

    /** The edge of the patch an attack holds you in: broken void shards, flush with a fence. */
    static void border(Bone bone, Fence shape) {
        if (shape instanceof Fence.Circle c) {
            circle(bone, c.radius() + 0.4f);
            if (c.inner() > 0) circle(bone, Math.max(0.3f, c.inner() - 0.4f));
        } else if (shape instanceof Fence.Box b) {
            float hx = b.halfX() + 0.4f, hz = b.halfZ() + 0.4f;
            int nx = Math.max(4, Math.round(hx)), nz = Math.max(4, Math.round(hz));
            for (int i = 0; i <= nx; i++) {
                float x = -hx + 2 * hx * i / nx;
                shard(bone, x, -hz, i);
                shard(bone, x, hz, i + 1);
            }
            for (int i = 1; i < nz; i++) {
                float z = -hz + 2 * hz * i / nz;
                shard(bone, -hx, z, i);
                shard(bone, hx, z, i + 1);
            }
        }
    }

    private static void circle(Bone bone, float radius) {
        int n = Math.max(10, Math.min(44, Math.round(radius * 3)));
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n;
            shard(bone, (float) Math.sin(a) * radius, (float) Math.cos(a) * radius, i);
        }
    }

    private static void shard(Bone bone, float x, float z, int i) {
        float h = i % 3 == 0 ? 1.1f : 0.55f;
        bone.add(box(i % 2 == 0 ? "crying_obsidian" : "purple_stained_glass", x, h / 2, z, 0.24f, h, 0.24f)
                .rotY(i * 0.8).rotZ(i % 4 < 2 ? 0.22 : -0.18));
    }

    /** A spike of crystal standing on the floor. */
    static void spike(Bone bone, String block, float x, float z, float height, float width, int turn) {
        bone.add(box(block, x, height / 2, z, width, height, width).rotY(turn * 1.3).rotX(turn % 2 == 0 ? 0.2 : -0.2));
        bone.add(box("amethyst_block", x, height * 0.85f, z, width * 0.55f, height * 0.5f, width * 0.55f)
                .rotY(turn * 0.7).rotZ(turn % 3 == 0 ? 0.25 : -0.25));
    }

    /** A spiky ball of infected matter. */
    static void parasite(Bone bone, String core, String spikes, float radius) {
        for (Part part : Shapes.orb(core, radius)) bone.add(part.ghost());
        for (int i = 0; i < 6; i++) {
            float x = i == 0 ? 1 : i == 1 ? -1 : 0, y = i == 2 ? 1 : i == 3 ? -1 : 0, z = i == 4 ? 1 : i == 5 ? -1 : 0;
            bone.add(beam(spikes, x * radius * 0.6f, y * radius * 0.6f, z * radius * 0.6f,
                    x * radius * 1.8f, y * radius * 1.8f, z * radius * 1.8f, radius * 0.28f));
        }
    }

    /** An eyeball looking along +z: black shell, coloured iris, pupil. */
    static void eye(Bone bone, String iris, float radius) {
        for (Part part : Shapes.orb("sculk", radius)) bone.add(part.ghost());
        bone.add(box(iris, 0, 0, radius * 0.95f, radius * 1.1f, radius * 0.8f, 0.18f));
        bone.add(box(iris, 0, 0, radius * 0.96f, radius * 0.8f, radius * 1.1f, 0.17f));
        bone.add(box("black_concrete", 0, 0, radius * 1.05f, radius * 0.28f, radius * 0.7f, 0.14f));
    }

    static void burst(Frame f, float x, float y, float z, float spread) {
        f.particle("REVERSE_PORTAL", x, y, z, 24, spread);
        f.particle("SCULK_SOUL", x, y, z, 6, spread);
    }

    static void boom(Frame f, float x, float y, float z) {
        f.particle("EXPLOSION", x, y, z, 3, 0.8f);
        f.sound("entity.generic.explode", x, y, z, 1.4f, 0.6f);
        f.sound("block.sculk_shrieker.break", x, y, z, 1.4f, 0.6f);
    }
}
