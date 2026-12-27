package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The sky goes black and the dark eats whatever it touches. A lantern carried by a skull is the only
 * light: stay in it as it drifts and darts, and stand off when its foot flares.
 */
class LastLantern extends Dart {
    private Bone lantern, ring;
    private float[][] stops;
    private int[] begin, dart;
    private boolean[] flares;

    @Override
    protected void build() {
        int n = count("darts");
        stops = new float[n + 1][];
        begin = new int[n + 1];
        dart = new int[n];
        flares = new boolean[n + 1];
        stops[0] = new float[]{0, 0};
        for (int i = 1; i <= n; i++) {
            float[] from = stops[i - 1];
            for (int tries = 0; ; tries++) {
                double a = stage.random.nextDouble() * TAU;
                float d = 4.2f + stage.random.nextFloat() * 1.3f;
                float x = from[0] + sin(a) * d, z = from[1] + cos(a) * d;
                if (Math.hypot(x, z) <= 7 || tries > 40) {
                    stops[i] = within(x, z, 0, 0, 7);
                    break;
                }
            }
            flares[i] = i == 2 || stage.random.nextFloat() < 0.55f;
        }
        begin[0] = stage.warn() + 10;
        for (int i = 0; i < n; i++) {
            float d = (float) Math.hypot(stops[i + 1][0] - stops[i][0], stops[i + 1][1] - stops[i][1]);
            // Never faster than a player can follow
            dart[i] = Math.max(ticks(stage.option("dart-ticks"), 14), (int) Math.ceil(d / 0.25f));
            begin[i + 1] = begin[i] + hold() + dart[i];
        }
        lantern = bone();
        lantern.add(block("soul_lantern", 0, 2.6f, 0, 1.5f, 1.8f, 1.5f));
        for (float x : new float[]{-0.75f, 0.75f}) {
            for (float z : new float[]{-0.75f, 0.75f}) {
                lantern.add(block("polished_blackstone", x, 2.6f, z, 0.18f, 1.9f, 0.18f));
            }
        }
        lantern.add(block("gold_block", 0, 3.6f, 0, 1.8f, 0.2f, 1.8f));
        lantern.add(block("gold_block", 0, 1.6f, 0, 1.8f, 0.2f, 1.8f));
        lantern.add(block("iron_chain[axis=y]", 0, 4.4f, 0, 0.6f, 1.4f, 0.6f));
        lantern.add(block("bone_block", 0, 5.6f, 0, 1.4f, 1.2f, 1.3f));
        lantern.add(block("black_concrete", -0.32f, 5.65f, -0.66f, 0.35f, 0.35f, 0.04f));
        lantern.add(block("black_concrete", 0.32f, 5.65f, -0.66f, 0.35f, 0.35f, 0.04f));
        lantern.add(block("bone_block", 0, 4.95f, -0.1f, 0.9f, 0.3f, 0.9f));
        ring = bone();
        band(ring, "light_blue_stained_glass", 1, 28, 0.05f, 0.1f, 0.06f);
        rail(fence(0));
    }

    @Override
    float yard() {
        return 10;
    }

    private int hold() {
        return ticks(stage.option("hold-ticks"), 18);
    }

    private float radius() {
        return Math.max(2.2f, Math.min(4.2f, stage.option("light") * stage.size()));
    }

    private float flare() {
        return Math.min(stage.size(), radius() - 1.3f);
    }

    private int flaresAt(int i) {
        return begin[i] + Math.round(hold() * 0.7f);
    }

    @Override
    public int duration() {
        return begin[count("darts")] + hold() + 16;
    }

    /** Where the lantern hangs on a tick. */
    private float[] where(int t) {
        int i = 0;
        while (i < stops.length - 1 && t >= begin[i + 1]) i++;
        if (i == stops.length - 1) return stops[i];
        float k = clamp01((t - begin[i] - hold()) / (float) dart[i]);
        return new float[]{lerp(stops[i][0], stops[i + 1][0], k), lerp(stops[i][1], stops[i + 1][1], k)};
    }

    @Override
    protected int warningColour() {
        return 0x8844FF;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t < begin[0]) return hits;
        float[] p = where(t);
        hits.add(Hit.outside(p[0], p[1], radius(), 0, 3));
        for (int i = 0; i < flares.length; i++) {
            if (flares[i] && t >= flaresAt(i) && t < flaresAt(i) + BITE) {
                hits.add(new Hit.Circle(stops[i][0], stops[i][1], flare(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float[] p = where(t);
        float r = radius();
        f.bone(lantern).at(p[0], 8 * (1 - smooth(t / 24f)) + 0.2f * sin(t * 0.1), p[1]);
        f.bone(ring).at(p[0], 0, p[1]).scale(r, 1, r);
        if (t % 3 == 0) {
            halo(f, 0x66DDFF, p[0], p[1], r, 0.2f, 28);
            // The dark, thick just outside the light
            for (int i = 0; i < 20; i++) {
                double a = TAU * i / 20 + t * 0.02;
                f.particle("SQUID_INK", p[0] + sin(a) * (r + 1), 0.6f, p[1] + cos(a) * (r + 1), 3, 0.3f);
                f.particle("LARGE_SMOKE", p[0] + sin(a) * (r + 3), 1.6f, p[1] + cos(a) * (r + 3), 2, 0.6f);
            }
        }
        for (int i = 0; i < stops.length; i++) {
            if (i < dart.length && t == begin[i] + hold() - 14) {
                f.sound("block.chain.place", p[0], 3, p[1], 4f, 0.5f);
                float dx = stops[i + 1][0] - stops[i][0], dz = stops[i + 1][1] - stops[i][1];
                for (float d = 0.2f; d <= 1; d += 0.1f) {
                    f.dust(0xFFFFFF, stops[i][0] + dx * d, 1.4f, stops[i][1] + dz * d, 2, 0.1f, 1.4f);
                }
            }
            if (i < dart.length && t == begin[i] + hold()) f.sound("entity.vex.charge", p[0], 3, p[1], 3f, 0.6f);
            if (!flares[i]) continue;
            int to = flaresAt(i) - t;
            if (to > 0 && to <= 18 && t % 3 == 0) halo(f, 0xFF4422, stops[i][0], stops[i][1], flare(), 0.15f, 14);
            if (to == 16) f.notice("The lamp spits - step off its foot!", 0xFF6644);
            if (to == 0) {
                boom(f, "entity.generic.explode", stops[i][0], stops[i][1], flare() * 0.5f);
                f.particle("SOUL_FIRE_FLAME", stops[i][0], 0.5f, stops[i][1], 40, flare() * 0.5f);
            }
        }
        if (t == 0) {
            f.sound("ambient.cave", 0, 3, 0, 4f, 0.5f);
            f.notice("Stay in the lantern light!", 0x66DDFF);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        float[] p = where(t + 7);
        float x = p[0], z = p[1];
        for (int i = 0; i < flares.length; i++) {
            if (!flares[i] || t < flaresAt(i) - 18 || t >= flaresAt(i) + BITE) continue;
            float out = (flare() + radius()) / 2;
            float dx = me.pos.x - stops[i][0], dz = me.pos.z - stops[i][1];
            float d = (float) Math.hypot(dx, dz);
            x = stops[i][0] + (d < 0.05f ? out : dx / d * out);
            z = stops[i][1] + (d < 0.05f ? 0 : dz / d * out);
        }
        return Coach.run(x, z, "Stay in the light");
    }
}
