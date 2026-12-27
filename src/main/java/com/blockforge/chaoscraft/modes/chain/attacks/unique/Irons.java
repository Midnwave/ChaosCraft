package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/** Prison ironwork shared by the unique set. Everything built here is looks only. */
final class Irons {
    private Irons() {}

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

    /** An iron ball with a band round it and an eye for the chain, centred on the bone. */
    static void ball(Bone bone, float radius) {
        orb(bone, "netherite_block", 0, 0, 0, radius);
        ring(bone, "iron_block", radius * 1.02f, 12, radius * 0.18f, radius * 0.2f, 0);
        box(bone, "iron_block", 0, radius * 1.1f, 0, radius * 0.45f, radius * 0.35f, radius * 0.16f);
    }

    /** A thick post with a banded foot and a spiked cap. */
    static void post(Bone bone, float x, float z, float height, float width) {
        box(bone, "polished_blackstone", x, 0.2f, z, width * 1.6f, 0.4f, width * 1.6f);
        box(bone, "iron_block", x, height / 2, z, width, height, width);
        box(bone, "netherite_block", x, height * 0.75f, z, width * 1.3f, 0.16f, width * 1.3f);
        box(bone, "netherite_block", x, height + 0.12f, z, width * 0.6f, 0.45f, width * 0.6f).rotY(Math.PI / 4);
    }

    /** A wall of upright bars with a rail along the top. */
    static void bars(Bone bone, float x1, float z1, float x2, float z2, float height, float apart) {
        float length = (float) Math.hypot(x2 - x1, z2 - z1);
        int count = Math.max(1, Math.round(length / apart));
        for (int i = 0; i <= count; i++) {
            float u = i / (float) count;
            box(bone, "iron_block", x1 + (x2 - x1) * u, height / 2, z1 + (z2 - z1) * u, 0.11f, height, 0.11f);
        }
        beam(bone, "polished_blackstone", x1, height, z1, x2, height, z2, 0.2f);
    }

    /** A square cage of bars on a floor plate, its door side (toward -z) left open. */
    static void cell(Bone bone, float half, float height) {
        box(bone, "polished_blackstone", 0, 0.04f, 0, half * 2, 0.08f, half * 2);
        bars(bone, -half, half, half, half, height, 0.55f);
        bars(bone, -half, -half, -half, half, height, 0.55f);
        bars(bone, half, -half, half, half, height, 0.55f);
        beam(bone, "polished_blackstone", -half, height, -half, half, height, -half, 0.2f);
    }

    /** An open iron ring with its hinge and two links of chain, lying flat. */
    static void manacle(Bone bone, String block, float radius) {
        ring(bone, block, radius, 12, radius * 0.28f, radius * 0.3f, 0);
        box(bone, "netherite_block", radius, 0, 0, radius * 0.45f, radius * 0.45f, radius * 0.45f);
        chain(bone, radius, 0, 0, radius + radius * 1.6f, 0, 0, radius * 0.22f);
    }

    /** A golden key lying flat, about a block and a half long at scale one. */
    static void key(Bone bone, float s) {
        box(bone, "gold_block", 0, 0, 0.1f * s, 0.16f * s, 0.14f * s, 0.9f * s).glow(0xFFD24A);
        box(bone, "gold_block", 0.2f * s, 0, 0.42f * s, 0.26f * s, 0.14f * s, 0.14f * s);
        box(bone, "gold_block", 0.17f * s, 0, 0.18f * s, 0.2f * s, 0.14f * s, 0.12f * s);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            box(bone, "gold_block", (float) Math.sin(a) * 0.3f * s, 0, (-0.6f + (float) Math.cos(a) * 0.3f) * s,
                    0.26f * s, 0.16f * s, 0.14f * s).rotY(a);
        }
    }

    /** A gaoler standing about three blocks tall, facing +z. */
    static void warder(Bone bone, float s) {
        for (int side = -1; side <= 1; side += 2) {
            box(bone, "netherite_block", side * 0.28f * s, 0.12f * s, 0.06f * s, 0.34f * s, 0.24f * s, 0.5f * s);
            box(bone, "polished_blackstone", side * 0.28f * s, 0.7f * s, 0, 0.3f * s, 1.0f * s, 0.3f * s);
            box(bone, "gray_concrete", side * 0.66f * s, 1.8f * s, 0, 0.26f * s, 1.0f * s, 0.3f * s);
            box(bone, "iron_block", side * 0.6f * s, 2.32f * s, 0, 0.42f * s, 0.24f * s, 0.46f * s);
        }
        box(bone, "gray_concrete", 0, 1.78f * s, 0, 1.0f * s, 1.2f * s, 0.6f * s);
        box(bone, "brown_terracotta", 0, 1.32f * s, 0, 1.06f * s, 0.16f * s, 0.66f * s);
        box(bone, "gold_block", 0.3f * s, 1.08f * s, 0.36f * s, 0.2f * s, 0.26f * s, 0.06f * s);
        box(bone, "terracotta", 0, 2.66f * s, 0, 0.52f * s, 0.52f * s, 0.52f * s);
        box(bone, "netherite_block", 0, 2.98f * s, 0, 0.62f * s, 0.2f * s, 0.62f * s);
        box(bone, "netherite_block", 0, 2.72f * s, 0.28f * s, 0.54f * s, 0.14f * s, 0.06f * s);
    }

    /** A chain in many short lengths, to be strung between two moving points with {@link #stretch}. */
    static Bone[] rope(java.util.function.Supplier<Bone> bones, int lengths, float thick) {
        Bone[] rope = new Bone[lengths];
        for (int i = 0; i < lengths; i++) {
            rope[i] = bones.get();
            box(rope[i], "iron_chain[axis=z]", 0, 0, 0, thick, thick, 1);
        }
        return rope;
    }

    static void stretch(Frame f, Bone[] rope, float x1, float y1, float z1, float x2, float y2, float z2) {
        float dx = (x2 - x1) / rope.length, dy = (y2 - y1) / rope.length, dz = (z2 - z1) / rope.length;
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        double yaw = Math.atan2(dx, dz);
        double pitch = -Math.atan2(dy, Math.hypot(dx, dz));
        for (int i = 0; i < rope.length; i++) {
            f.bone(rope[i]).at(x1 + dx * (i + 0.5f), y1 + dy * (i + 0.5f), z1 + dz * (i + 0.5f))
                    .rotY(yaw).rotX(pitch).scale(1, 1, Math.max(0.05f, length * 1.06f));
        }
    }

    static void hide(Frame f, Bone[] rope) {
        for (Bone bone : rope) f.bone(bone).hide();
    }

    /** Catches one player and nobody beside them: for judgements that differ from player to player. */
    static void catchOut(Frame f, Actor actor) {
        f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, -0.25f, -1, 30));
    }
}
