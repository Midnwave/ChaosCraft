package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

import java.util.List;

/** Shapes and sums the unique set shares: screens, racks, wires and the odd virus. */
final class Sys {
    private Sys() {}

    static final int VIRUS = 0xB030FF, BAD = 0xFF3050, CLEAN = 0x40FF90, DATA = 0x20E0FF, GOLD = 0xFFC830,
            WHITE = 0xFFFFFF;
    /** Heights of hits: one that must be left, one that can be hopped, one that can be ducked. */
    static final float FULL = 2.4f, LOW = 0.4f, HEAD = 1.55f, ROOF = 2.6f;
    static final float TAU = (float) (Math.PI * 2);

    static Frame.State pose(Frame f, Bone bone) {
        return Rot.pose(f, bone);
    }

    static Part box(String block, float x, float y, float z, float sx, float sy, float sz) {
        return Rot.box(block, x, y, z, sx, sy, sz);
    }

    static Part beam(String block, float x1, float y1, float z1, float x2, float y2, float z2, float thick) {
        return Rot.beam(block, x1, y1, z1, x2, y2, z2, thick);
    }

    static void hide(Frame f, Bone... bones) {
        for (Bone bone : bones) f.bone(bone).hide();
    }

    static float dist(float ax, float az, float bx, float bz) {
        return (float) Math.hypot(ax - bx, az - bz);
    }

    /** How far a point is from the line between two others. */
    static float segment(float x, float z, float x1, float z1, float x2, float z2) {
        float dx = x2 - x1, dz = z2 - z1;
        float length = dx * dx + dz * dz;
        float p = length < 1e-6f ? 0 : Math.max(0, Math.min(1, ((x - x1) * dx + (z - z1) * dz) / length));
        return dist(x, z, x1 + dx * p, z1 + dz * p);
    }

    /** The player carrying the most infection; the target while nobody carries any. */
    static Actor heaviest(Stage stage) {
        Actor best = stage.target;
        int most = stage.stacks(best);
        for (Actor actor : stage.actors) {
            int stacks = stage.stacks(actor);
            if (stacks > most) {
                most = stacks;
                best = actor;
            }
        }
        return best;
    }

    /** A virus: a dark ball bristling with spikes. */
    static void virus(Bone bone, float x, float y, float z, float r) {
        Rot.orb(bone, "purple_concrete", x, y, z, r);
        for (int i = 0; i < 6; i++) {
            float dx = i == 0 ? 1 : i == 1 ? -1 : 0, dy = i == 2 ? 1 : i == 3 ? -1 : 0, dz = i == 4 ? 1 : i == 5 ? -1 : 0;
            bone.add(beam("crying_obsidian", x + dx * r * 0.6f, y + dy * r * 0.6f, z + dz * r * 0.6f,
                    x + dx * r * 1.7f, y + dy * r * 1.7f, z + dz * r * 1.7f, r * 0.26f));
            bone.add(box("magenta_concrete", x + dx * r * 1.75f, y + dy * r * 1.75f, z + dz * r * 1.75f,
                    r * 0.42f, r * 0.42f, r * 0.42f));
        }
    }

    /** A server rack about two and a half blocks tall. */
    static void rack(Bone bone, float x, float z, String lamp) {
        bone.add(box("polished_blackstone", x, 1.2f, z, 1.1f, 2.4f, 0.8f));
        for (int i = 0; i < 4; i++) {
            float y = 0.45f + i * 0.5f;
            bone.add(box("gray_concrete", x, y, z, 1.14f, 0.3f, 0.84f));
            bone.add(box(lamp, x - 0.3f + (i % 2) * 0.6f, y, z - 0.44f, 0.16f, 0.16f, 0.06f));
            bone.add(box(lamp, x + 0.3f - (i % 2) * 0.6f, y, z + 0.44f, 0.16f, 0.16f, 0.06f));
        }
        bone.add(box("iron_block", x, 2.46f, z, 1.2f, 0.12f, 0.9f));
    }

    /** n small cubes in a row: a number that can be counted at a glance. */
    static void pips(Bone bone, String block, float x, float y, float z, int n, float size) {
        for (int i = 0; i < n; i++) {
            bone.add(box(block, x + (i - (n - 1) / 2f) * size * 1.7f, y, z, size, size, size));
        }
    }

    /** The four edges of a rectangle lying on the floor. */
    static void outline(Bone bone, String block, float hx, float hz, float width, float y) {
        for (int s = -1; s <= 1; s += 2) {
            bone.add(box(block, s * hx, y, 0, width, 0.08f, hz * 2 + width));
            bone.add(box(block, 0, y, s * hz, hx * 2 + width, 0.08f, width));
        }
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

    /** The edge of the patch an attack holds you in: pins off a circuit board. */
    static void border(Bone bone, Fence shape) {
        if (shape instanceof Fence.Circle c) {
            int n = Math.max(12, Math.min(40, Math.round(c.radius() * 2.8f)));
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                pin(bone, c.x() + (float) Math.sin(a) * (c.radius() + 0.45f),
                        c.z() + (float) Math.cos(a) * (c.radius() + 0.45f), i);
            }
        } else if (shape instanceof Fence.Box b) {
            float hx = b.halfX() + 0.45f, hz = b.halfZ() + 0.45f;
            int nx = Math.max(4, Math.round(hx)), nz = Math.max(4, Math.round(hz));
            for (int i = 0; i <= nx; i++) {
                float x = b.x() - hx + 2 * hx * i / nx;
                pin(bone, x, b.z() - hz, i);
                pin(bone, x, b.z() + hz, i + 1);
            }
            for (int i = 1; i < nz; i++) {
                float z = b.z() - hz + 2 * hz * i / nz;
                pin(bone, b.x() - hx, z, i);
                pin(bone, b.x() + hx, z, i + 1);
            }
        }
    }

    private static void pin(Bone bone, float x, float z, int i) {
        bone.add(box("black_concrete", x, 0.3f, z, 0.26f, 0.6f, 0.26f));
        bone.add(box(i % 3 == 0 ? "magenta_stained_glass" : "waxed_copper_block", x, 0.68f, z, 0.18f, 0.2f, 0.18f));
    }

    static void burst(Frame f, float x, float y, float z, float spread) {
        f.particle("REVERSE_PORTAL", x, y, z, 20, spread);
        f.particle("ELECTRIC_SPARK", x, y, z, 10, spread);
    }

    static void boom(Frame f, float x, float y, float z) {
        f.particle("EXPLOSION", x, y, z, 3, 0.8f);
        f.sound("entity.generic.explode", x, y, z, 1.4f, 0.6f);
        f.sound("block.glass.break", x, y, z, 1.4f, 0.5f);
    }

    /** A cheerful little jingle for something done right. */
    static void ding(Frame f, float x, float y, float z) {
        f.sound("block.note_block.chime", x, y, z, 2f, 1.6f);
        f.particle("HAPPY_VILLAGER", x, y, z, 10, 0.5f);
    }

    /** The buzz of something done wrong. */
    static void buzz(Frame f, float x, float y, float z) {
        f.sound("block.note_block.bass", x, y, z, 2f, 0.5f);
        f.particle("ANGRY_VILLAGER", x, y, z, 6, 0.5f);
    }

    static boolean touching(List<Hit> hits, Actor probe) {
        for (Hit hit : hits) if (HitMath.touches(hit, null, probe, List.of())) return true;
        return false;
    }
}
