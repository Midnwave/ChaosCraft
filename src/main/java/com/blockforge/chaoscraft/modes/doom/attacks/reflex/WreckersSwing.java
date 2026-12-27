package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A demolition crane swings its spiked ball through wherever you stand. The crane turns for every
 * swing and winds back a little less each time: read the line, step off it.
 */
class WreckersSwing extends Dart {
    private static final float CHAIN = 8, FAR = 1.134f;
    private static final float MAST_X = 9, MAST_Z = 10, TOP = 13;

    private Bone mast, jib, chain;
    private int[] begin;
    private float[][] at;
    private float[] way;
    private boolean[] known;
    private float radius;

    @Override
    protected void build() {
        int n = count("swings");
        radius = Math.min(2, stage.option("ball-size") * stage.size());
        begin = new int[n];
        at = new float[n][];
        way = new float[n];
        known = new boolean[n];
        int t = stage.warn();
        for (int i = 0; i < n; i++) {
            begin[i] = t;
            way[i] = stage.random.nextFloat() * TAU;
            t = swing(i) + swingTicks() + ticks(8, 6);
        }
        mast = bone();
        for (float x : new float[]{-0.8f, 0.8f}) {
            for (float z : new float[]{-0.8f, 0.8f}) mast.add(block("iron_block", x, TOP / 2, z, 0.25f, TOP, 0.25f));
        }
        for (int k = 1; k < 7; k++) {
            float y = k * TOP / 7;
            mast.add(block("iron_bars", 0, y, -0.8f, 1.6f, 0.2f, 0.2f));
            mast.add(block("iron_bars", 0, y, 0.8f, 1.6f, 0.2f, 0.2f));
            mast.add(block("iron_block", -0.8f, y, 0, 0.14f, 0.14f, 1.6f));
            mast.add(block("iron_block", 0.8f, y, 0, 0.14f, 0.14f, 1.6f));
        }
        mast.add(block("yellow_terracotta", 0, TOP + 0.6f, 0, 2.2f, 1.2f, 2.2f));
        mast.add(block("black_concrete", 0, TOP + 0.6f, -1.15f, 1.4f, 0.6f, 0.1f));
        jib = bone().add(block("yellow_terracotta", 0, 0, 0.5f, 0.45f, 0.45f, 1));
        chain = bone();
        for (int k = 0; k < CHAIN - 1; k++) chain.add(block("iron_chain[axis=y]", 0, -k - 0.5f, 0, 0.5f, 1.05f, 0.5f));
        ball(chain, "netherite_block", radius * 0.85f, 0, -CHAIN, 0);
        for (int k = 0; k < 6; k++) {
            float x = k < 2 ? (k * 2 - 1) * radius : 0;
            float y = k >= 2 && k < 4 ? ((k - 2) * 2 - 1) * radius : 0;
            float z = k >= 4 ? ((k - 4) * 2 - 1) * radius : 0;
            chain.add(block("iron_block", x, y - CHAIN, z, 0.32f, 0.32f, 0.32f).rotY(PI / 4));
        }
        rail(fence(0));
    }

    private int windup(int i) {
        return ticks(stage.option("wind-up") - i, 12);
    }

    private int swing(int i) {
        return begin[i] + windup(i);
    }

    private int swingTicks() {
        return ticks(18, 12);
    }

    @Override
    public int duration() {
        return swing(begin.length - 1) + swingTicks() + 24;
    }

    private float height() {
        return CHAIN + radius * 0.7f;
    }

    /** Angle of the chain from straight down during swing i. */
    private double phi(int i, int t) {
        return -FAR * Math.cos(PI * clamp01((t - swing(i)) / (float) swingTicks()));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < begin.length; i++) {
            if (!known[i] || t < swing(i) || t > swing(i) + swingTicks()) continue;
            double a = phi(i, t);
            float s = CHAIN * sin(a), y = height() - CHAIN * cos(a);
            if (y - radius > 1.1f) continue;
            hits.add(new Hit.Circle(at[i][0] + sin(way[i]) * s, at[i][1] + cos(way[i]) * s, radius, 0,
                    Math.min(3.5f, y + radius)));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 22f);
        float px = 0, pz = 0;
        double h = way[0], a = -FAR * rise;
        for (int i = 0; i < begin.length; i++) {
            if (t == begin[i]) {
                at[i] = headed(8, windup(i) + swingTicks() * 0.5f);
                known[i] = true;
                replan();
                f.sound("block.iron_trapdoor.open", at[i][0], 3, at[i][1], 3f, 0.5f);
                f.sound("block.chain.place", at[i][0], 3, at[i][1], 3f, 0.5f);
            }
            if (!known[i] || t < begin[i]) continue;
            px = at[i][0];
            pz = at[i][1];
            h = way[i];
            a = t < swing(i) ? -FAR : phi(i, t);
            if (t == swing(i)) f.sound("entity.player.attack.sweep", px, 2, pz, 3f, 0.5f);
            if (t == swing(i) + swingTicks() / 2) {
                f.sound("entity.iron_golem.attack", px, 1, pz, 3f, 0.5f);
                f.particle("LARGE_SMOKE", px, 0.3f, pz, 20, 1.2f);
            }
        }
        float py = height();
        f.bone(mast).at(MAST_X, -15 * (1 - rise), MAST_Z);
        float dx = px - MAST_X, dy = py - TOP, dz = pz - MAST_Z;
        float flat = (float) Math.hypot(dx, dz);
        f.bone(jib).at(MAST_X, TOP - 15 * (1 - rise), MAST_Z).rotY(angle(dx, dz))
                .rotX(-Math.atan2(dy, flat)).scale(1, 1, (float) Math.hypot(flat, dy));
        f.bone(chain).at(px, py + 3 * (1 - rise), pz).rotY(h).rotX(-a);
        if (t % 4 == 0 && t >= stage.warn()) {
            for (float d = -6; d <= 6; d += 2) f.dust(0xFFCC22, px + sin(h) * d, 0.12f, pz + cos(h) * d, 1, 0.1f, 1);
        }
    }
}
