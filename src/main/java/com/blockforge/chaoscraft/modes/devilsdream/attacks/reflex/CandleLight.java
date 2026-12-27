package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The room goes black but for one candle, and the candle walks. Outside its light the dark eats you.
 * Its flame leans where it means to go next, except when the draught is lying.
 */
final class CandleLight extends ReflexHunt {
    private static final float YARD = 8;

    private Bone candle, flame, ghost;
    private Bone[] rim;
    private float[][] to;
    private boolean[] lie;
    private int hops, tell, travel, period, first, end;
    private float radius, startX, startZ;

    @Override
    protected void build() {
        hops = count("hops");
        radius = Math.max(1.8f, stage.option("light") * big());
        tell = span(14, 10);
        float speed = 0.22f * Math.max(0.6f, Math.min(1.15f, stage.option("candle-speed") * stage.speed()));
        travel = (int) Math.ceil(9 / speed);
        period = tell + travel + span(8, 6);
        first = stage.warn();
        end = first + hops * period + 10;
        to = new float[hops][];
        lie = new boolean[hops];
        float[] last = {0, 0};
        for (int i = 0; i < hops; i++) {
            float[] spot = last;
            for (int tries = 0; tries < 40; tries++) {
                spot = polar(roll(0, TAU), roll(2.5f, 4.5f));
                if (Math.hypot(spot[0] - last[0], spot[1] - last[1]) >= 4) break;
            }
            to[i] = last = spot;
        }
        for (int left = Math.min(count("feints"), hops - 1), tries = 0; left > 0 && tries < 100; tries++) {
            int i = 1 + stage.random.nextInt(hops - 1);
            if (!lie[i]) {
                lie[i] = true;
                left--;
            }
        }
        startX = stage.target.pos.x;
        startZ = stage.target.pos.z;

        candle = bone();
        disc(candle, "gold_block", 0.75f, 0.18f, 0.1f, 4);
        box(candle, "bone_block", 0, 1.0f, 0, 0.55f, 1.7f, 0.55f);
        box(candle, "smooth_quartz", 0.24f, 1.55f, 0, 0.18f, 0.6f, 0.2f);
        box(candle, "smooth_quartz", -0.18f, 1.3f, 0.24f, 0.18f, 0.9f, 0.18f);
        box(candle, "black_concrete", 0, 1.95f, 0, 0.07f, 0.25f, 0.07f);
        beam(candle, "gold_block", 0.7f, 0.2f, 0, 1.2f, 0.6f, 0, 0.14f);
        flame = bone();
        box(flame, "shroomlight", 0, 0.25f, 0, 0.32f, 0.5f, 0.32f);
        flame.add(part("orange_stained_glass", 0, 0.35f, 0, 0.5f, 0.75f, 0.5f).rotY(PI / 4));
        box(flame, "glowstone", 0, 0.75f, 0, 0.16f, 0.35f, 0.16f);
        rim = circle(30, "ochre_froglight", 0.24f, 0.1f);
        ghost = bone();
        ring(ghost, "yellow_stained_glass", radius, 24, 0.16f, 0.08f, 0.06f);
        hold(Fence.circle(0, 0, YARD));
    }

    @Override
    public int duration() {
        return end + 10;
    }

    private float[] light(int t) {
        int i = Math.max(0, Math.min(hops - 1, (t - first) / period));
        float[] from = i == 0 ? new float[]{startX, startZ} : to[i - 1];
        float go = clamp01((t - first - i * period - tell) / (float) travel);
        return new float[]{lerp(from[0], to[i][0], go), lerp(from[1], to[i][1], go)};
    }

    @Override
    protected List<Hit> live(int t) {
        if (t < first || t >= end) return List.of();
        float[] at = light(t);
        return List.of(Hit.outside(at[0], at[1], radius, -1, 4));
    }

    @Override
    protected void step(int t, Frame f) {
        if (t == 0) {
            startX = stage.target.pos.x;
            startZ = stage.target.pos.z;
        }
        int i = Math.max(0, Math.min(hops - 1, (t - first) / period));
        int into = t - first - i * period;
        float[] at = light(t);
        float rise = smooth(t / 18f);
        float y = -3 * (1 - rise) + Math.abs(sin(t * 0.4f)) * (into >= tell && into < tell + travel ? 0.25f : 0);
        put(f, candle, at[0], y, at[1]).rotY(sin(t * 0.03f));
        boolean telling = t >= first - 12 && into < tell && t < end;
        double lean = 0;
        float heading = 0;
        if (telling) {
            float[] aim = to[i];
            heading = bearing(at[0], at[1], aim[0], aim[1]);
            // A draught blows it the wrong way for the first half
            if (lie[i] && into < tell / 2) heading += PI * 0.7f;
            lean = 0.8;
        }
        put(f, flame, at[0], y + 1.95f, at[1]).rotY(heading).rotX(lean).scale(1 + 0.12f * sin(t * 1.3f));
        pose(f, rim, at[0], at[1], radius, 0.08f);
        Frame.State next = put(f, ghost, to[i][0], 0, to[i][1]);
        if (!telling || lie[i] && into < tell / 2 || into < 0) next.hide();
        if (t % 2 == 0 && t >= first - 16 && t < end) {
            for (int k = 0; k < 9; k++) {
                float a = t * 0.11f + k * TAU / 9;
                float r = radius + 0.8f + (k % 3) * 1.4f;
                f.particle("SQUID_INK", at[0] + sin(a) * r, 0.6f + (k % 2), at[1] + cos(a) * r, 3, 0.5f);
                f.particle("LARGE_SMOKE", at[0] + sin(a + 0.3f) * r, 1.6f, at[1] + cos(a + 0.3f) * r, 2, 0.6f);
            }
        }
        if (t % 4 == 0) f.particle("SMALL_FLAME", at[0], y + 2.7f, at[1], 2, 0.1f);
        if (into == 0 && t >= first && t < end) f.sound("block.candle.ambient", at[0], 1, at[1], 4, 1.4f);
        if (into == tell && t < end) f.sound("entity.breeze.jump", at[0], 1, at[1], 3, 1.6f);
        if (t == first - 14) f.sound("block.candle.extinguish", at[0], 2, at[1], 5, 0.5f);
        if (t == 4) f.notice("Stay inside the candle's light", 0xFFE080);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < 6 || t >= end) return Coach.NONE;
        float[] at = light(t + 4);
        return runTo(me, at[0], at[1], "Stay in the light");
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
