package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;

/** Building pieces and small sums shared by the reflex drills. Everything built here is looks only. */
final class Kit {
    private Kit() {}

    static final float TURN = (float) (Math.PI * 2);

    static Part box(String block, float x, float y, float z, float sx, float sy, float sz) {
        return Toy.box(block, x, y, z, sx, sy, sz);
    }

    static Part beam(String block, float x1, float y1, float z1, float x2, float y2, float z2, float thick) {
        return Toy.beam(block, x1, y1, z1, x2, y2, z2, thick);
    }

    /** A practice buddy in a wool shirt and cap, about 2.7 blocks tall at size 1, facing +z. */
    static Bone buddy(Bone bone, float s, String shirt, String cap) {
        for (int side = -1; side <= 1; side += 2) {
            bone.add(box("blue_concrete", side * 0.22f * s, 0.45f * s, 0, 0.32f * s, 0.9f * s, 0.34f * s));
            bone.add(box("black_concrete", side * 0.22f * s, 0.08f * s, 0.08f * s, 0.36f * s, 0.16f * s, 0.5f * s));
            bone.add(box(shirt, side * 0.6f * s, 1.45f * s, 0, 0.26f * s, 0.8f * s, 0.3f * s));
            bone.add(box("stripped_birch_wood", side * 0.6f * s, 0.95f * s, 0, 0.24f * s, 0.2f * s, 0.26f * s));
            bone.add(box("black_concrete", side * 0.17f * s, 2.32f * s, 0.36f * s, 0.12f * s, 0.12f * s, 0.04f));
        }
        bone.add(box(shirt, 0, 1.38f * s, 0, 0.9f * s, 0.96f * s, 0.52f * s));
        bone.add(box("stripped_birch_wood", 0, 2.22f * s, 0, 0.74f * s, 0.72f * s, 0.7f * s));
        bone.add(box("red_concrete", 0, 2.06f * s, 0.36f * s, 0.26f * s, 0.07f * s, 0.04f));
        bone.add(box(cap, 0, 2.64f * s, 0, 0.8f * s, 0.16f * s, 0.76f * s));
        bone.add(box(cap, 0, 2.6f * s, 0.46f * s, 0.5f * s, 0.08f * s, 0.24f * s));
        return bone;
    }

    /** An angle brought into 0 up to a full turn. */
    static float wrapTurn(double angle) {
        double a = angle % (Math.PI * 2);
        return (float) (a < 0 ? a + Math.PI * 2 : a);
    }

    /** A number of ticks at the current speed, never shorter than {@code least}. */
    static int beat(Stage stage, float ticks, int least) {
        return Math.max(least, Math.round(ticks / stage.speed()));
    }

    static void countIn(Stage stage, int t, Frame f) {
        int left = stage.warn() - t;
        if (left == 30 || left == 20 || left == 10) {
            f.sound("block.note_block.pling", 0, 1, 0, 1.5f, left == 10 ? 1.5f : 1f);
        }
    }

    static void cheer(int t, int duration, Frame f) {
        if (t == duration - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    /** A dotted line of coloured dust. */
    static void line(Frame f, int rgb, float x1, float z1, float x2, float z2, float y, int dots) {
        for (int i = 0; i < dots; i++) {
            float u = (i + 0.5f) / dots;
            f.dust(rgb, x1 + (x2 - x1) * u, y, z1 + (z2 - z1) * u, 1, 0.02f, 1.1f);
        }
    }

    /** A dotted circle of coloured dust. */
    static void circle(Frame f, int rgb, float x, float z, float radius, float y, int dots) {
        for (int i = 0; i < dots; i++) {
            double a = Math.PI * 2 * i / dots;
            f.dust(rgb, x + (float) Math.sin(a) * radius, y, z + (float) Math.cos(a) * radius, 1, 0.02f, 1.1f);
        }
    }
}
