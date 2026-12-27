package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Curtains of aurora sweep the yard like brushes and leave frost that stays for seconds. The floor
 * fills up behind them: keep walking, and do not paint yourself into a corner.
 */
final class AuroraBrush extends ZoneScript {
    private static final float YARD = 10;
    private static final int STAMP = 12, KEEP = 60;
    private static final String[] COLOURS = {"lime_stained_glass", "cyan_stained_glass", "light_blue_stained_glass",
            "purple_stained_glass", "magenta_stained_glass"};

    private final Bone[][] curtain = new Bone[2][7];
    private final Bone[][] patches = new Bone[2][KEEP / STAMP + 1];
    private int active, leg;
    /** Where each brush's strokes begin and end: stroke i runs from point i to point i + 1. */
    private float[][][] points;
    private boolean[][] aimed;
    private float[] bend;
    private float[][] through;

    @Override
    protected void build() {
        active = Math.round(stage.option("active-ticks"));
        leg = Math.max(30, Math.round(stage.option("turn-ticks") / stage.speed()));
        int strokes = active / leg + 2;
        points = new float[2][strokes + 1][2];
        aimed = new boolean[2][strokes];
        through = new float[2][strokes];
        bend = new float[strokes];
        for (int i = 0; i < strokes; i++) bend[i] = (1.4f + stage.random.nextFloat() * 1.6f) * (stage.random.nextBoolean() ? 1 : -1);
        for (int b = 0; b < 2; b++) {
            float a = stage.random.nextFloat() * Lunar.TAU;
            points[b][0][0] = sin(a) * 7.5f;
            points[b][0][1] = cos(a) * 7.5f;
        }
        float s = stage.size();
        for (int b = 0; b < 2; b++) {
            for (int i = 0; i < curtain[b].length; i++) {
                curtain[b][i] = bone();
                for (int k = 0; k < 4; k++) {
                    curtain[b][i].add(Lunar.box(COLOURS[(i + k + b * 2) % COLOURS.length], 0, 1.2f + k * 1.4f, 0,
                            0.62f, 1.4f, 0.16f));
                }
                curtain[b][i].add(Lunar.box("verdant_froglight", 0, 0.35f, 0, 0.45f, 0.3f, 0.3f));
            }
            for (int i = 0; i < patches[b].length; i++) {
                patches[b][i] = bone();
                Lunar.ghosts(patches[b][i], Shapes.disc(b == 0 ? "cyan_stained_glass" : "purple_stained_glass",
                        1.15f * s, 0.12f, 0.06f, 3));
                Lunar.spike(patches[b][i], "packed_ice", b == 0 ? "verdant_froglight" : "pearlescent_froglight",
                        0.35f, 0.2f, 0.9f, 0.3f);
                Lunar.spike(patches[b][i], "packed_ice", "sea_lantern", -0.4f, -0.3f, 0.6f, 0.26f);
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 8;
    }

    /** The second brush joins a third of the way in. */
    private int starts(int brush) {
        return stage.warn() + (brush == 0 ? 0 : active / 3);
    }

    private float[] brush(int b, int t) {
        int since = Math.max(0, t - starts(b));
        int i = Math.min(aimed[b].length - 1, since / leg);
        // A stroke not yet painted stays where the last one ended
        if (!aimed[b][i]) return new float[]{points[b][i][0], points[b][i][1]};
        float u = Math.min(1, (since - i * leg) / (float) leg);
        float[] from = points[b][i], to = points[b][i + 1];
        float dx = to[0] - from[0], dz = to[1] - from[1];
        float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
        // Curls on the way, but runs true through the spot it was aimed at
        float swell = u < through[b][i] ? sin(Math.PI * u / through[b][i]) * bend[i] * (b == 0 ? 1 : -1) : 0;
        return new float[]{from[0] + dx * u + dz / far * swell, from[1] + dz * u - dx / far * swell};
    }

    /** A new stroke: through where the painted one stands now, and on beyond. */
    private void aim(int b, int i) {
        float[] from = points[b][i];
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        float dx = px - from[0], dz = pz - from[1];
        float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
        float x = px + dx / far * 3.5f, z = pz + dz / far * 3.5f;
        float out = (float) Math.hypot(x, z);
        if (out > 8.4f) {
            x *= 8.4f / out;
            z *= 8.4f / out;
        }
        points[b][i + 1][0] = x;
        points[b][i + 1][1] = z;
        float length = Math.max(0.1f, (float) Math.hypot(x - from[0], z - from[1]));
        through[b][i] = Math.max(0.2f, Math.min(1, far / length));
        aimed[b][i] = true;
        replan();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int b = 0; b < 2; b++) {
            int since = t - starts(b);
            boolean painting = since >= 0 && t < stage.warn() + active;
            float[] p = brush(b, t);
            hits.add(painting ? new Hit.Circle(p[0], p[1], 0.92f * stage.size(), 0, 3)
                    : new Hit.Circle(0, -1000, 0, 0, 0));
            if (since < 0) continue;
            for (int i = Math.max(0, (since - KEEP) / STAMP); i <= since / STAMP; i++) {
                int made = starts(b) + i * STAMP;
                // Paint takes a moment to set, then lasts until it melts
                if (t < made + 14 || t >= made + KEEP || made >= stage.warn() + active) continue;
                float[] q = brush(b, made);
                hits.add(new Hit.Circle(q[0], q[1], 0.85f * stage.size(), 0, 0.95f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int b = 0; b < 2; b++) {
            // Each stroke is chosen a little before it is painted, so its warning shows
            int ahead = t + 28 - starts(b);
            if (ahead >= 0 && ahead % leg == 0 && ahead / leg < aimed[b].length && t + 28 < stage.warn() + active) {
                aim(b, ahead / leg);
            }
            int since = t - starts(b);
            boolean painting = since >= -20 && t < stage.warn() + active;
            float[] p = brush(b, Math.max(starts(b), t));
            float[] q = brush(b, Math.max(starts(b), t) + 3);
            float yaw = Lunar.heading(q[0] - p[0], q[1] - p[1]);
            float drop = 1 - smooth((since + 20) / 20f);
            for (int i = 0; i < curtain[b].length; i++) {
                Frame.State strip = f.bone(curtain[b][i]);
                if (!painting) {
                    strip.hide();
                    continue;
                }
                float across = (i - 3) * 0.34f;
                float wave = 0.3f * sin(t * 0.2f + i * 0.9f);
                strip.at(p[0] + cos(yaw) * across + sin(yaw) * wave, drop * 8 + 0.2f * sin(t * 0.13f + i),
                        p[1] - sin(yaw) * across + cos(yaw) * wave).rotY(yaw).scale(1, 0.85f + 0.2f * sin(t * 0.17f + i * 2), 1);
            }
            for (int i = 0; i < patches[b].length; i++) f.bone(patches[b][i]).hide();
            if (since >= 0) {
                for (int i = Math.max(0, (since - KEEP) / STAMP); i <= since / STAMP; i++) {
                    int made = starts(b) + i * STAMP;
                    if (t >= made + KEEP || made >= stage.warn() + active) continue;
                    float[] spot = brush(b, made);
                    float set = smooth((t - made) / 14f);
                    float melt = 1 - smooth((t - made - KEEP + 12) / 12f);
                    Lunar.on(f, patches[b][i % patches[b].length]).at(spot[0], 0, spot[1]).rotY(made * 0.7)
                            .scale(Math.max(0.05f, set * melt), Math.max(0.05f, set * set * melt), Math.max(0.05f, set * melt));
                }
                if (t % 3 == 0 && painting) f.particle("END_ROD", p[0], 1.5f, p[1], 5, 0.7f);
                if (t % 16 == 0 && painting) f.sound("block.amethyst_block.chime", p[0], 1, p[1], 2.5f, 0.6f + b * 0.5f);
            }
            if (since == 0) f.sound("block.beacon.activate", p[0], 3, p[1], 3f, 1.6f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        // Keep toward the open middle, where there is always another way round
        return Lunar.plan(this::at, t, me, fence(t), me.pos.x * 0.3f, me.pos.z * 0.3f, "Keep a way out");
    }

    @Override
    protected int warningColour() {
        return 0x40FFB0;
    }
}
