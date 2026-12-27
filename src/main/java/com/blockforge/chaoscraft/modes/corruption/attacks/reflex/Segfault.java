package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The floor is gone but for one narrow bridge of memory, turning slowly round a drain. Walk with it:
 * it stops and turns back without much warning.
 */
public class Segfault extends Quick {
    private static final float HUB = 5, DRAIN = 2.2f;

    private int run;
    private float half;
    private float[] angle;
    private Bone drain, edge;
    private Bone[] arms;

    @Override
    protected void build() {
        run = Math.round(stage.option("turn-ticks"));
        int reversals = Math.round(stage.option("reversals"));
        half = stage.option("path-width") * stage.size() / 2;
        float spin = Math.min(0.026f, stage.option("spin") * stage.speed());
        angle = new float[stage.warn() + run + 16];
        float a = (float) Math.PI;
        float dir = stage.random.nextBoolean() ? 1 : -1;
        int every = run / (reversals + 1);
        for (int t = 0; t < angle.length; t++) {
            int into = t - stage.warn();
            if (into > 6) {
                int leg = every > 0 ? into % every : into;
                boolean turning = every > 0 && into / every <= reversals && into >= every;
                if (turning && leg == 0) dir = -dir;
                // It eases to a stop before turning back, and eases away again
                float ease = 1;
                if (every > 0 && into / every < reversals) ease = Math.min(ease, (every - leg) / 10f);
                if (turning) ease = Math.min(ease, leg / 10f);
                a += dir * spin * clamp01(ease);
            }
            angle[t] = a;
        }
        for (int t = stage.warn(); t < stage.warn() + run; t++) {
            float nx = cos(angle[t]), nz = -sin(angle[t]);
            float off = half + 6;
            plan(t, 1, new Hit.Rect(nx * off, HUB + nz * off, 6, 10, angle[t], 0, FULL),
                    new Hit.Rect(-nx * off, HUB - nz * off, 6, 10, angle[t], 0, FULL),
                    new Hit.Circle(0, HUB, DRAIN, 0, FULL));
        }

        drain = bone();
        for (int i = 0; i < 5; i++) {
            float side = DRAIN * (1.5f - i * 0.26f);
            drain.add(box(i % 2 == 0 ? "black_concrete" : "crying_obsidian", 0, 0.03f + i * 0.012f, 0, side, 0.03f, side)
                    .rotY(i * 0.5));
        }
        arms = new Bone[2];
        for (int s = 0; s < 2; s++) {
            arms[s] = bone();
            for (int i = 0; i < 7; i++) {
                float z = 2.5f + i * 0.8f;
                arms[s].add(box(i % 2 == 0 ? "end_stone_bricks" : "smooth_quartz", 0, 0.05f, z, half * 2, 0.08f, 0.78f));
                for (int side = -1; side <= 1; side += 2) {
                    arms[s].add(box("verdant_froglight", side * half, 0.14f, z, 0.1f, 0.14f, 0.4f));
                }
            }
        }
        edge = bone();
        for (int i = 0; i < 26; i++) {
            float b = TAU * i / 26;
            edge.add(box("black_concrete", sin(b) * 7.3f, 0.5f, cos(b) * 7.3f, 0.3f, 1f, 0.3f).rotY(b).rotZ(0.3));
            edge.add(box("magenta_concrete", sin(b) * 7.3f, 1.15f, cos(b) * 7.3f, 0.2f, 0.2f, 0.2f).rotY(b));
        }
        yard(Fence.circle(0, HUB, 6.5f));
    }

    @Override
    public int duration() {
        return angle.length;
    }

    private float bridge(int t) {
        return angle[Math.max(0, Math.min(angle.length - 1, t))];
    }

    @Override
    protected void paint(int t, Frame f) {
        float rise = smooth(t / 14f);
        float a = bridge(t);
        pose(f, drain).at(0, 0, HUB).rotY(-t * 0.14f).scale(rise, 1, rise);
        pose(f, edge).at(0, -2 * (1 - rise), HUB).rotY(t * 0.01f);
        for (int s = 0; s < 2; s++) pose(f, arms[s]).at(0, -1.5f * (1 - rise), HUB).rotY(a + s * Math.PI);
        if (t % 2 == 0 && t >= stage.warn() - 10) {
            for (int k = 0; k < 8; k++) {
                float b = a + (k < 4 ? 1.2f : -1.2f) + (k % 4 - 1.5f) * 0.45f;
                float[] p = off(0, HUB, b, 3 + (t + k * 5) % 7 * 0.55f);
                f.particle("SQUID_INK", p[0], 0.2f, p[1], 2, 0.25f);
                if (k % 2 == 0) f.dust(0xB030FF, p[0], 0.5f, p[1], 2, 0.3f, 1.4f);
            }
        }
        if (t % 4 == 0) f.particle("REVERSE_PORTAL", 0, 0.6f, HUB, 14, 0.9f);
        if (t % 24 == 0) f.sound("block.conduit.ambient", 0, 1, HUB, 3f, 0.6f);
        // The grinding stops just before it turns back
        if (t > stage.warn() + 10 && t < stage.warn() + run) {
            float step = Math.abs(bridge(t) - bridge(t - 1)), before = Math.abs(bridge(t - 1) - bridge(t - 2));
            if (step < before - 1e-5f && before >= Math.abs(bridge(t - 2) - bridge(t - 3)) - 1e-5f) {
                f.sound("block.grindstone.use", 0, 1, HUB, 3f, 0.6f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        float now = bridge(t);
        float out = (me.pos.x) * sin(now) + (me.pos.z - HUB) * cos(now);
        float far = Math.max(3.2f, Math.min(5.2f, Math.abs(out)));
        float[] to = off(0, HUB, bridge(t + 2), out < 0 ? -far : far);
        return Coach.run(to[0], to[1], "Stay on the bridge!");
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
