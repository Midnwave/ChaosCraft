package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A porcelain ballerina wants a partner. Keep inside her ring: closer and her skirts cut you, further and
 * the dark takes you, and her scarf sweeps the floor between. Turn when she turns.
 */
final class PorcelainWaltz extends ReflexHunt {
    private static final float INNER = 1.6f;

    private Bone dancer, skirt, scarf;
    private Bone[] near, far;
    private float[][] stops;
    private int[] spin;
    private int phrases, period, first, end;
    private float outer, turn, start;

    @Override
    protected void build() {
        phrases = count("phrases");
        period = span(46, 38);
        first = stage.warn();
        end = first + phrases * period;
        outer = INNER + stage.option("band") * big();
        turn = 0.045f * stage.option("spin") * Math.max(0.7f, Math.min(1.25f, stage.speed()));
        spin = new int[phrases];
        stops = new float[phrases + 1][];
        int way = stage.random.nextBoolean() ? 1 : -1;
        for (int i = 0; i < phrases; i++) spin[i] = way;
        for (int left = Math.min(count("reversals"), phrases - 1), tries = 0; left > 0 && tries < 100; tries++) {
            int from = 1 + stage.random.nextInt(phrases - 1);
            if (spin[from] != spin[from - 1]) continue;
            for (int i = from; i < phrases; i++) spin[i] = -spin[i];
            left--;
        }
        dancer = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(dancer, "smooth_quartz", side * 0.28f, 0.85f, 0, 0.24f, 1.7f, 0.24f);
            box(dancer, "pink_concrete", side * 0.28f, 0.08f, 0.05f, 0.3f, 0.18f, 0.45f);
        }
        box(dancer, "pink_concrete", 0, 2.55f, 0, 0.85f, 1.1f, 0.55f);
        box(dancer, "white_wool", 0, 3.15f, 0, 1.0f, 0.18f, 0.65f);
        box(dancer, "smooth_quartz", 0, 3.7f, 0, 0.75f, 0.8f, 0.7f);
        box(dancer, "yellow_wool", 0, 4.18f, -0.05f, 0.85f, 0.25f, 0.8f);
        orb(dancer, "yellow_wool", 0, 4.45f, -0.2f, 0.3f);
        for (int side = -1; side <= 1; side += 2) {
            box(dancer, "black_concrete", side * 0.18f, 3.75f, 0.36f, 0.16f, 0.1f, 0.03f);
            beam(dancer, "smooth_quartz", side * 0.45f, 3.0f, 0, side * 1.25f, 3.5f, 0.1f, 0.18f);
            beam(dancer, "smooth_quartz", side * 1.25f, 3.5f, 0.1f, side * 0.6f, 4.6f, 0.1f, 0.15f);
        }
        box(dancer, "red_concrete", 0, 3.45f, 0.36f, 0.2f, 0.07f, 0.03f);
        skirt = bone();
        disc(skirt, "pink_concrete", INNER * 0.95f, 0.14f, 1.75f, 6);
        disc(skirt, "white_wool", INNER * 0.72f, 0.14f, 1.89f, 6);
        ring(skirt, "gold_block", INNER * 0.95f, 24, 0.12f, 0.2f, 1.75f);
        scarf = bone();
        for (int i = 0; i < 8; i++) {
            float r = (i + 0.5f) * (outer + 0.3f) / 8;
            box(scarf, i % 2 == 0 ? "magenta_wool" : "pink_wool", 0, 0, r, 0.3f + i * 0.03f, 0.7f, (outer + 0.3f) / 8 * 1.04f);
        }
        near = circle(20, "amethyst_block", 0.16f, 0.12f);
        far = circle(34, "purpur_block", 0.24f, 0.3f);
    }

    @Override
    public int duration() {
        return end + 16;
    }

    private int phrase(int t) {
        return Math.max(0, Math.min(phrases - 1, (t - first) / period));
    }

    private float[] at(int t) {
        if (stops[0] == null) return new float[]{stage.target.pos.x, stage.target.pos.z};
        int i = phrase(t);
        float[] from = stops[i];
        float[] to = stops[i + 1] == null ? from : stops[i + 1];
        float go = smooth((t - first - i * period) / (float) period);
        return new float[]{lerp(from[0], to[0], go), lerp(from[1], to[1], go)};
    }

    /** Which way her scarf points. */
    private float arm(int t) {
        float angle = start;
        int left = Math.max(0, Math.min(t, end) - first);
        for (int i = 0; i < phrases && left > 0; i++) {
            angle += spin[i] * turn * Math.min(period, left);
            left -= period;
        }
        return angle;
    }

    @Override
    protected List<Hit> live(int t) {
        if (t < first || t >= end) return List.of();
        float[] d = at(t);
        float a = arm(t);
        return List.of(new Hit.Circle(d[0], d[1], INNER, -1, 3),
                Hit.outside(d[0], d[1], outer, -1, 4),
                new Hit.Sector(d[0], d[1], 0, outer + 0.3f, a - 0.12f, a + 0.12f, -1, 3));
    }

    /** Chooses where a phrase ends: drifting after her partner, inside the yard. */
    private void plan(int i) {
        float[] from = stops[i];
        float dx = stage.target.pos.x - from[0], dz = stage.target.pos.z - from[1];
        float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
        float go = Math.min(length, 0.05f * period);
        stops[i + 1] = within(from[0] + dx / length * go + roll(-1.2f, 1.2f),
                from[1] + dz / length * go + roll(-1.2f, 1.2f), 5);
    }

    @Override
    protected void step(int t, Frame f) {
        if (t == 0) {
            float a = roll(0, TAU);
            float[] spot = polar(a, (INNER + outer) / 2);
            stops[0] = new float[]{stage.target.pos.x + spot[0], stage.target.pos.z + spot[1]};
            // The scarf begins on the far side of her from you
            start = a;
            plan(0);
        }
        int i = phrase(t);
        int into = t - first - i * period;
        if (into == 0 && i + 1 < phrases && stops[i + 2] == null) plan(i + 1);
        if (into == 0 && i > 0 && spin[i] != spin[i - 1]) f.sound("block.bell.use", 0, 3, 0, 4, 1.8f);
        float[] d = at(t);
        float a = arm(t);
        boolean turning = i + 1 < phrases && spin[i + 1] != spin[i] && into >= period - 16;
        float rise = smooth(t / 20f) * (1 - smooth((t - end) / 14f));
        float y = -5 * (1 - rise) + Math.abs(sin(t * 0.21f)) * 0.2f;
        put(f, dancer, d[0], y, d[1]).rotY(turning ? a + PI : a).rotZ(sin(t * 0.21f) * 0.05f);
        put(f, skirt, d[0], y, d[1]).rotY(a * 2);
        put(f, scarf, d[0], y + 0.75f, d[1]).rotY(a);
        pose(f, near, d[0], d[1], INNER, 0.06f);
        pose(f, far, d[0], d[1], outer + 0.12f, 0.15f * rise);
        if (t % 6 == 0 && t < end) {
            float[] tune = {0.9f, 1.2f, 1.2f, 1.0f, 1.35f, 1.35f};
            f.sound("block.note_block.harp", d[0], 3, d[1], 3, tune[(t / 6) % tune.length]);
        }
        if (t % 3 == 0 && t >= first && t < end) {
            f.particle("CHERRY_LEAVES", d[0] + sin(a) * outer * 0.8f, 1, d[1] + cos(a) * outer * 0.8f, 4, 0.4f);
            float[] edge = polar(t * 0.4, outer + 0.7f);
            f.particle("SQUID_INK", d[0] + edge[0], 0.5f, d[1] + edge[1], 3, 0.3f);
        }
        if (turning && into % 4 == 0) f.particle("NOTE", d[0], 5.2f, d[1], 3, 0.4f);
        if (t == 4) f.notice("Dance in her ring, away from the scarf", 0xFFA0D0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < 6 || t >= end) return Coach.NONE;
        float[] d = at(t + 3);
        float[] spot = polar(arm(t + 3) + PI, (INNER + outer) / 2);
        return runTo(me, d[0] + spot[0], d[1] + spot[1], "Stay opposite the scarf");
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
