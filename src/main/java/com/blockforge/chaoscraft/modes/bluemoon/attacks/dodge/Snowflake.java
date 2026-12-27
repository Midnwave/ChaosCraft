package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A snowflake the size of the arena crystallises, spur by spur, outward from the middle. Each new limb
 * spikes as it sets. Stand in the open wedges, then move before the whole flake shatters at once.
 */
final class Snowflake extends ZoneScript {
    private static final int ARMS = 6, STEPS = 4;
    private static final float SEGMENT = 2.2f, YARD = 9.5f;

    /** One limb in the flake's own space: from the inside end to the outside end, and when it sets. */
    private record Limb(float x1, float z1, float x2, float z2, int step, boolean arm) {}

    private final List<Limb> limbs = new ArrayList<>();
    private Bone[] ice, thread;
    private Bone heart;
    private int flakes, every, cycle;
    private float[] turn;
    private float[][] middle;
    private boolean[] aimed;

    @Override
    protected void build() {
        flakes = Math.round(stage.option("flakes"));
        every = Math.max(11, Math.round(stage.option("limb-ticks") / stage.speed()));
        cycle = stage.warn() + STEPS * every + 36;
        turn = new float[flakes];
        middle = new float[flakes][2];
        aimed = new boolean[flakes];
        for (int i = 0; i < flakes; i++) turn[i] = stage.random.nextFloat() * Lunar.TAU;
        for (int arm = 0; arm < ARMS; arm++) {
            float a = Lunar.TAU * arm / ARMS;
            for (int step = 0; step < STEPS; step++) {
                float r1 = step * SEGMENT, r2 = r1 + SEGMENT;
                limbs.add(new Limb(sin(a) * r1, cos(a) * r1, sin(a) * r2, cos(a) * r2, step, true));
                if (step == 1 || step == 2) {
                    float length = step == 1 ? 2.4f : 1.7f;
                    for (int side = -1; side <= 1; side += 2) {
                        float b = a + side * 1.0f;
                        limbs.add(new Limb(sin(a) * r2, cos(a) * r2, sin(a) * r2 + sin(b) * length,
                                cos(a) * r2 + cos(b) * length, step + 1, false));
                    }
                }
            }
        }
        ice = new Bone[limbs.size()];
        thread = new Bone[limbs.size()];
        for (int i = 0; i < ice.length; i++) {
            Limb limb = limbs.get(i);
            float length = (float) Math.hypot(limb.x2 - limb.x1, limb.z2 - limb.z1);
            ice[i] = bone();
            int spikes = Math.max(2, Math.round(length / 0.75f));
            for (int k = 0; k < spikes; k++) {
                float z = (k + 0.5f) * length / spikes;
                float high = 0.7f + (k % 2) * 0.55f;
                ice[i].add(Lunar.box("blue_ice", 0, high / 2, z, 0.34f, high, 0.34f).rotY(k));
                ice[i].add(Lunar.box("white_stained_glass", 0, high + 0.2f, z, 0.14f, 0.45f, 0.14f));
            }
            thread[i] = Lunar.link(bone(), "light_blue_stained_glass", 0.16f);
        }
        heart = bone();
        Lunar.star(heart, "sea_lantern", 0, 0, 0, 1.4f);
        Lunar.ghosts(heart, Shapes.ring("packed_ice", 0.9f, 6, 0.25f, 0.25f, 0));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int sets(int flake, int step) {
        return flake * cycle + stage.warn() + step * every;
    }

    private int shatters(int flake) {
        return sets(flake, STEPS - 1) + 30;
    }

    @Override
    public int duration() {
        return shatters(flakes - 1) + 30;
    }

    private float[] place(int flake, float x, float z) {
        float s = sin(turn[flake]), c = cos(turn[flake]);
        return new float[]{middle[flake][0] + x * c + z * s, middle[flake][1] - x * s + z * c};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int flake = 0; flake < flakes; flake++) {
            if (!aimed[flake]) continue;
            boolean shatter = t >= shatters(flake) && t < shatters(flake) + 4;
            for (Limb limb : limbs) {
                boolean setting = t >= sets(flake, limb.step) && t < sets(flake, limb.step) + 4;
                if (!setting && !(shatter && !limb.arm)) continue;
                float[] a = place(flake, limb.x1, limb.z1), b = place(flake, limb.x2, limb.z2);
                hits.add(new Hit.Lane(a[0], a[1], b[0], b[1], 0.95f * stage.size(), 0, 2.6f));
            }
            if (shatter) {
                // The six arms go as one piece each
                for (int arm = 0; arm < ARMS; arm++) {
                    float angle = Lunar.TAU * arm / ARMS;
                    float[] a = place(flake, 0, 0), b = place(flake, sin(angle) * STEPS * SEGMENT, cos(angle) * STEPS * SEGMENT);
                    hits.add(new Hit.Lane(a[0], a[1], b[0], b[1], 0.95f * stage.size(), 0, 2.6f));
                }
            }
            if (t >= sets(flake, 0) && t < sets(flake, 0) + 4) {
                hits.add(new Hit.Circle(middle[flake][0], middle[flake][1], 1.5f * stage.size(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int now = Math.min(flakes - 1, t / cycle);
        if (t == now * cycle && !aimed[now]) {
            // Its heart lands where you are
            middle[now][0] = stage.target.pos.x * 0.8f;
            middle[now][1] = stage.target.pos.z * 0.8f;
            aimed[now] = true;
            replan();
            f.sound("block.amethyst_block.resonate", middle[now][0], 3, middle[now][1], 3f, 0.5f);
        }
        float cx = middle[now][0], cz = middle[now][1];
        boolean broken = t >= shatters(now) + 5;
        for (int i = 0; i < ice.length; i++) {
            Limb limb = limbs.get(i);
            float[] a = place(now, limb.x1, limb.z1), b = place(now, limb.x2, limb.z2);
            int sets = sets(now, limb.step);
            Frame.State ghost = f.bone(thread[i]);
            Frame.State solid = f.bone(ice[i]);
            float drawn = clamp01((t - sets + every + stage.warn() * 0.4f) / Math.max(8f, every));
            if (broken || drawn <= 0 || t >= sets) ghost.hide();
            else Lunar.stretch(ghost, a[0], 0.15f, a[1], lerp(a[0], b[0], drawn), 0.15f, lerp(a[1], b[1], drawn));
            if (broken || t < sets) {
                solid.hide();
                continue;
            }
            float rise = smooth((t - sets + 1) / 3f) * (t >= shatters(now) ? 1.6f : 1);
            // Once set it sinks to a low frost you can step over, until the shatter
            if (t >= sets + 6 && t < shatters(now) - 8) rise = 0.25f;
            solid.at(a[0], 0, a[1]).rotY(Lunar.heading(b[0] - a[0], b[1] - a[1])).scale(1, Math.max(0.05f, rise), 1);
        }
        f.bone(heart).at(cx, 2.6f + 0.2f * sin(t * 0.1), cz).rotY(t * 0.05).scale(broken ? 0.2f : 1);
        for (int step = 0; step < STEPS; step++) {
            if (t == sets(now, step)) {
                f.sound("block.amethyst_cluster.place", cx, 1, cz, 3f, 0.6f + step * 0.2f);
                f.sound("block.glass.place", cx, 1, cz, 3f, 0.5f);
                for (int arm = 0; arm < ARMS; arm++) {
                    float a = turn[now] + Lunar.TAU * arm / ARMS;
                    float r = (step + 0.7f) * SEGMENT;
                    f.particle("SNOWFLAKE", cx + sin(a) * r, 1, cz + cos(a) * r, 12, 0.6f);
                }
            }
        }
        if (t == shatters(now) - 24) {
            f.notice("The whole flake is about to shatter", Lunar.FROST);
            f.sound("block.respawn_anchor.charge", cx, 2, cz, 3f, 1.2f);
        }
        if (t == shatters(now)) {
            Lunar.impact(f, cx, cz, 3f);
            f.sound("block.amethyst_block.break", cx, 1, cz, 4f, 0.5f);
            for (int i = 0; i < 24; i++) {
                float a = turn[now] + Lunar.TAU * i / 24;
                f.particle("END_ROD", cx + sin(a) * (2 + i % 3 * 2), 1, cz + cos(a) * (2 + i % 3 * 2), 4, 0.6f);
            }
        }
    }

    @Override
    protected int warningColour() {
        return Lunar.FROST;
    }
}
