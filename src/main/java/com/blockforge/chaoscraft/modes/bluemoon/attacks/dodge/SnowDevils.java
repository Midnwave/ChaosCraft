package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Three frost tornadoes hunt the yard, each changing its mind every couple of seconds and flinging rings
 * of ice as it does. At the end they wind into one great one that throws ring after ring.
 */
final class SnowDevils extends ZoneScript {
    private static final float YARD = 9.5f, WIDE = 1.35f, RING_SPEED = 0.42f;
    private static final int DEVILS = 3;

    private static final class Devil {
        final Bone[] layers = new Bone[7];
        float[][] path;
        int thrown = -1;
    }

    private final Devil[] devils = new Devil[DEVILS];
    private final Bone[][] rings = new Bone[DEVILS][18];
    private int active, leg, merges;

    @Override
    protected void build() {
        active = Math.round(stage.option("active-ticks"));
        leg = Math.max(36, Math.round(stage.option("turn-ticks") / stage.speed()));
        merges = stage.warn() + Math.round(active * 0.68f);
        float turn = stage.random.nextFloat() * Lunar.TAU;
        String[] blocks = {"snow_block", "white_stained_glass", "packed_ice", "light_blue_stained_glass"};
        for (int d = 0; d < DEVILS; d++) {
            devils[d] = new Devil();
            devils[d].path = new float[active + stage.warn() + 80][2];
            float a = turn + Lunar.TAU * d / DEVILS;
            for (float[] p : devils[d].path) {
                p[0] = sin(a) * 7.5f;
                p[1] = cos(a) * 7.5f;
            }
            for (int k = 0; k < 7; k++) {
                Bone layer = bone();
                float r = (0.35f + k * 0.2f) * stage.size();
                int pieces = 5 + k / 2;
                for (int i = 0; i < pieces; i++) {
                    float b = Lunar.TAU * i / pieces;
                    layer.add(Lunar.box(blocks[(i + k) % 4], sin(b) * r, (i % 2) * 0.2f, cos(b) * r,
                            r * 0.8f, 0.22f + k * 0.02f, 0.24f).rotY(b + 0.3f));
                }
                devils[d].layers[k] = layer;
            }
            for (int i = 0; i < rings[d].length; i++) rings[d][i] = Lunar.link(bone(), "packed_ice", 0.28f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 20;
    }

    /** When each devil last turned (and so flung a ring). */
    private int turnTick(int d, int t) {
        int first = stage.warn() + d * leg / DEVILS;
        if (t < first) return -1;
        return first + (t - first) / leg * leg;
    }

    /** Works out where a devil goes for the leg after a tick, toward where the player stands then. */
    private void aim(int d, int t) {
        Devil devil = devils[d];
        float[] from = devil.path[t];
        boolean merged = t >= merges;
        float gx = merged ? 0 : stage.target.pos.x, gz = merged ? 0 : stage.target.pos.z;
        if (!merged && d > 0) {
            // The others cut off the ways out rather than all chasing alike
            float a = Lunar.heading(gx - from[0], gz - from[1]) + (d == 1 ? 1.4f : -1.4f);
            gx += sin(a) * 2.6f;
            gz += cos(a) * 2.6f;
        }
        float dx = gx - from[0], dz = gz - from[1];
        float far = (float) Math.hypot(dx, dz);
        float reach = Math.min(far, 0.13f * Math.min(1.35f, stage.speed()) * leg * (merged ? 1.4f : 1));
        float ex = far < 0.01f ? from[0] : from[0] + dx / far * reach;
        float ez = far < 0.01f ? from[1] : from[1] + dz / far * reach;
        for (int i = t + 1; i < devil.path.length; i++) {
            float u = smooth((i - t) / (float) leg);
            devil.path[i][0] = lerp(from[0], ex, u);
            devil.path[i][1] = lerp(from[1], ez, u);
        }
        replan();
    }

    private float[] spot(int d, int t) {
        float[][] path = devils[d].path;
        return path[Math.max(0, Math.min(path.length - 1, t))];
    }

    private Hit.Ring ring(int d, int t) {
        int great = merges + leg;
        if (t >= great) {
            // The great one throws its own rings, one at a time, from the middle
            int born = great + (t - great) / 26 * 26;
            float r = 1.5f + (t - born) * RING_SPEED;
            if (d == 0 && born < stage.warn() + active && r < 12) return new Hit.Ring(0, 0, r, 0.45f, 0, 0.55f);
        } else {
            int born = turnTick(d, t - 6);
            // Each devil flings one every other turn, so the rings come singly
            if (born >= 0 && born < merges - 24 && ((born - stage.warn() - d * leg / DEVILS) / leg + d) % 2 == 0) {
                float r = 1.2f + (t - born - 6) * RING_SPEED;
                if (r < 5.5f) return new Hit.Ring(spot(d, born)[0], spot(d, born)[1], r, 0.45f, 0, 0.55f);
            }
        }
        return new Hit.Ring(0, -1000, 0, 0, 0, 0);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int d = 0; d < DEVILS; d++) {
            hits.add(ring(d, t));
            if (t >= stage.warn() + active) continue;
            float[] p = spot(d, t);
            // Once they are one, it is wider
            float grown = 1 + 0.9f * smooth((t - merges - leg) / 30f);
            hits.add(new Hit.Circle(p[0], p[1], WIDE * stage.size() * grown, 0, 3));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float appear = smooth(t / Math.max(10f, stage.warn()));
        float gone = smooth((t - stage.warn() - active) / 14f);
        float merged = smooth((t - merges - leg) / 30f);
        for (int d = 0; d < DEVILS; d++) {
            if (turnTick(d, t) == t && devils[d].thrown != t && t < stage.warn() + active) {
                devils[d].thrown = t;
                aim(d, t);
                float[] here = spot(d, t);
                f.sound("entity.breeze.inhale", here[0], 1, here[1], 2.5f, 0.6f);
            }
            float[] p = spot(d, t);
            for (int k = 0; k < 7; k++) {
                Frame.State layer = f.bone(devils[d].layers[k]);
                float sway = sin(t * 0.14f + k * 0.8f + d * 2) * 0.09f * k;
                layer.at(p[0] + sway, (0.3f + k * 0.55f * (1 + merged * 0.5f)) * appear, p[1] - sway)
                        .rotY(t * (0.55f - k * 0.05f) * (d % 2 == 0 ? 1 : -1))
                        .scale(Math.max(0.01f, appear * (1 - gone) * (1 + merged * 0.9f)));
            }
            if (t % 3 == 0 && gone < 1) f.particle("CLOUD", p[0], 0.3f, p[1], 6, 0.9f);
            if (t % 16 == d * 5) f.sound("entity.breeze.whirl", p[0], 1, p[1], 1.4f, 0.7f + d * 0.15f);
            Hit.Ring wave = ring(d, t);
            for (int i = 0; i < rings[d].length; i++) {
                Frame.State piece = f.bone(rings[d][i]);
                if (wave.width() == 0 || t < stage.warn()) {
                    piece.hide();
                    continue;
                }
                float a = Lunar.TAU * i / 18, b = Lunar.TAU * (i + 1) / 18;
                Lunar.stretch(piece, wave.x() + sin(a) * wave.radius(), 0.25f, wave.z() + cos(a) * wave.radius(),
                        wave.x() + sin(b) * wave.radius(), 0.25f, wave.z() + cos(b) * wave.radius());
            }
            if (wave.width() > 0 && wave.radius() < 1.3f) f.sound("block.glass.break", wave.x(), 0.5f, wave.z(), 2f, 1.4f);
        }
        if (t == merges) {
            f.notice("They are winding into one!", Lunar.FROST);
            f.sound("entity.warden.roar", 0, 3, 0, 2f, 1.6f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        float a = Lunar.heading(me.pos.x, me.pos.z) + 0.6f;
        return Lunar.plan(this::at, t, me, fence(t), sin(a) * 6, cos(a) * 6, "Keep ahead of them");
    }

    @Override
    protected int warningColour() {
        return Lunar.FROST;
    }
}
