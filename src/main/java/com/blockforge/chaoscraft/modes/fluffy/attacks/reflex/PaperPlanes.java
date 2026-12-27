package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * Giant paper planes swoop at you. White ones level off at head height: duck. Red ones nose-dive into
 * your spot: get away. Holding sneak all the time leaves you far too slow for the red ones.
 */
final class PaperPlanes extends Reflex {
    private Bone[] planes;
    private int count, gap, flight;
    private float crash;
    private boolean[] dive;
    private float[][] spots;
    private float[] ways;

    @Override
    protected float yard() {
        return sized(6);
    }

    @Override
    protected void make() {
        count = Math.round(stage.option("planes"));
        gap = Math.max(17, beat(stage.option("every")));
        flight = Math.max(19, beat(22));
        crash = stage.option("crash-radius") * size;
        end = stage.warn() + (count - 1) * gap + flight + 30;
        planes = new Bone[count];
        dive = new boolean[count];
        spots = new float[count][];
        ways = new float[count];
        for (int k = 0; k < count; k++) {
            dive[k] = k == 0 || stage.random.nextBoolean();
            if (k >= 2 && dive[k] == dive[k - 1] && dive[k] == dive[k - 2]) dive[k] = !dive[k];
            ways[k] = stage.random.nextFloat() * (float) (Math.PI * 2);
            planes[k] = bone();
            fold(planes[k], dive[k] ? "red_concrete" : "white_concrete", dive[k] ? "orange_concrete" : "light_gray_concrete");
        }
    }

    /** A folded paper plane, nose toward +z. */
    private void fold(Bone b, String paper, String crease) {
        float s = size;
        for (int side = -1; side <= 1; side += 2) {
            b.add(FluffyShapes.box(paper, side * 0.95f * s, 0.05f * s, -0.45f * s, 1.5f * s, 0.08f * s, 1.3f * s)
                    .rotZ(side * 0.14));
            b.add(FluffyShapes.box(paper, side * 0.45f * s, 0, 0.45f * s, 0.75f * s, 0.08f * s, 1.3f * s)
                    .rotY(-side * 0.22));
        }
        FluffyShapes.add(b, paper, 0, 0, 1.35f * s, 0.3f * s, 0.1f * s, 0.8f * s);
        FluffyShapes.add(b, crease, 0, -0.3f * s, -0.1f * s, 0.08f * s, 0.55f * s, 2.3f * s);
    }

    private int launch(int k) {
        return stage.warn() + k * gap;
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("White planes: duck. Red planes: MOVE!", 0xFF5A4A);
        float speed = 12f / flight;
        for (int k = 0; k < count; k++) {
            int from = launch(k);
            Frame.State plane = f.bone(planes[k]);
            if (t < from) {
                plane.hide();
                continue;
            }
            if (t == from) {
                spots[k] = aim(stage.target, 0.3f);
                float[] spot = spots[k];
                if (dive[k]) {
                    plan(from + flight, from + flight + 3, new Hit.Circle(spot[0], spot[1], crash, 0, 3));
                } else {
                    for (int at = from; at < from + flight + (int) (9 / speed); at++) {
                        float s = speed * (at - from - flight);
                        if (s < -5) continue;
                        float[] p = turned(spot[0], spot[1], ways[k], 0, s);
                        plan(at, at + 1, new Hit.Rect(p[0], p[1], 1.7f * size, 0.5f, ways[k], 1.55f, 2.4f));
                    }
                }
                f.sound("entity.breeze.shoot", spot[0], 3, spot[1], 2f, dive[k] ? 0.7f : 1.5f);
                f.sound(dive[k] ? "block.note_block.bass" : "block.note_block.chime", spot[0], 2, spot[1], 3f,
                        dive[k] ? 0.7f : 1.6f);
            }
            float[] spot = spots[k];
            int d = t - from;
            if (dive[k]) {
                if (d > flight + 9) {
                    plane.hide();
                    continue;
                }
                float left = 1 - clamp01(d / (float) flight);
                float[] p = turned(spot[0], spot[1], ways[k], 0, -9 * left);
                plane.at(p[0], 0.4f + 8.5f * left, p[1]).rotY(ways[k]).rotX(0.75);
                if (d < flight) mark(t, f, 0xFF3030, new Hit.Circle(spot[0], spot[1], crash, 0, 3));
                if (d == flight) {
                    f.sound("entity.generic.explode", spot[0], 0.5f, spot[1], 2f, 1.5f);
                    f.sound("block.bamboo.break", spot[0], 0.5f, spot[1], 3f, 0.6f);
                    f.particle("EXPLOSION", spot[0], 0.5f, spot[1], 4, crash * 0.5f);
                    f.particle("POOF", spot[0], 0.3f, spot[1], 20, crash * 0.6f);
                }
            } else {
                float s = speed * (d - flight);
                if (s > 11) {
                    plane.hide();
                    continue;
                }
                float high = clamp01((-5 - s) / 7);
                float[] p = turned(spot[0], spot[1], ways[k], 0, s);
                plane.at(p[0], 2.05f + 5 * high, p[1]).rotY(ways[k]).rotX(0.55 * high).rotZ(0.08 * sin(t * 0.5));
                if (t % 3 == 0) f.particle("CLOUD", p[0], 2.0f, p[1], 2, 0.4f);
                if (d == flight - 3) f.sound("entity.player.attack.sweep", spot[0], 2, spot[1], 3f, 1.7f);
            }
        }
    }
}
