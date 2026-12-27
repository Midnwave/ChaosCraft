package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The last cooling tower is breaking up and its ice is raining onto the hot floor. Grab the blocks
 * while there is still something to grab: each one shrinks where it lies.
 */
class MeltingIce extends DoomJob {
    private static final int DROP = 20;

    private Bone tower, crown;
    private Bone[] ice;
    private final float[][] at = new float[2][];
    private final int[] born = new int[2];
    private int need, got;
    private final List<float[]> debris = new ArrayList<>();

    @Override
    protected void make() {
        need = Math.round(stage.option("blocks"));
        tower = bone();
        float[] radius = {4.0f, 3.4f, 2.9f, 2.8f, 3.1f};
        for (int i = 0; i < radius.length; i++) {
            for (Part part : Shapes.ring(i % 2 == 0 ? "stone_bricks" : "cracked_stone_bricks", radius[i], 16, 0.6f, 1.6f, 0.8f + i * 1.6f)) {
                // A great bite out of the side that faces the yard
                if (i >= 3 && part.center.z < -1.4f) continue;
                tower.add(part.ghost());
            }
        }
        crown = bone();
        band(crown, "blue_ice", 2.3f, 12, 0.7f, 0.8f, 0);
        ice = new Bone[2];
        for (int i = 0; i < 2; i++) {
            ice[i] = bone();
            ice[i].add(block("packed_ice", 0, 0.5f, 0, 1.0f, 1.0f, 1.0f));
            ice[i].add(block("ice", 0, 0.5f, 0, 1.25f, 0.75f, 0.75f).rotY(0.4));
            ice[i].add(block("blue_ice", 0.15f, 1.05f, -0.1f, 0.45f, 0.45f, 0.45f).rotY(0.8));
        }
        born[0] = born[1] = -999;
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private int melt() {
        return Math.max(75, ticks(stage.option("melt-ticks")));
    }

    @Override
    protected int window() {
        return need * 70 + 140;
    }

    @Override
    protected String task() {
        return "Grab the ice before it melts!";
    }

    private float crush() {
        return Brands.limit(1.7f * stage.size(), 1.3f, 2.4f);
    }

    private float ringAt(int t) {
        int since = t - stage.warn() - 50;
        if (since < 0) return -1;
        float radius = 1 + (since % 100) * 0.3f * Math.min(1.4f, stage.speed());
        return radius < 24 ? radius : -1;
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] d : debris) {
            if (t >= d[2] && t < d[2] + 3) hits.add(new Hit.Circle(d[0], d[1], crush(), 0, 3));
        }
        float radius = ringAt(t);
        if (radius > 0) hits.add(new Hit.Ring(0, 14, radius, 0.6f, 0, 0.7f));
        return hits;
    }

    /** A new block falls a good few steps from the one it is meant for. */
    private void drop(int i, int t) {
        Actor me = stage.target;
        float[] best = {0, 6};
        for (int tries = 0; tries < 80; tries++) {
            double a = stage.random.nextDouble() * TAU;
            float r = 4.5f + stage.random.nextFloat() * 4;
            float x = me.pos.x + sin(a) * r, z = me.pos.z + cos(a) * r;
            if (Math.hypot(x, z) > 10) continue;
            float[] other = at[1 - i];
            if (other != null && Math.hypot(x - other[0], z - other[1]) < 3) continue;
            best = new float[]{x, z};
            break;
        }
        at[i] = best;
        born[i] = t;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % Math.max(34, ticks(stage.option("debris-every"))) == 14
                && t < deadline() - 30) {
            float[] spot = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 12);
            debris.add(new float[]{spot[0], spot[1], t + 28});
        }
        if (got >= need) return;
        for (int i = 0; i < 2; i++) {
            if (at[i] == null || t > born[i] + DROP + melt()) {
                if (at[i] != null) Brands.hiss(f, at[i][0], 0.4f, at[i][1]);
                // The second starts a little later so the two do not melt together
                drop(i, at[i] == null && i == 1 ? t + 30 : t);
                continue;
            }
            if (t < born[i] + DROP) continue;
            for (Actor actor : stage.actors) {
                if (!Brands.on(actor, at[i][0], at[i][1], 1.3f)) continue;
                got++;
                if (got % 2 == 0) stage.release(actor);
                f.sound("block.glass.break", at[i][0], 1, at[i][1], 2.5f, 1.5f);
                f.sound("entity.item.pickup", at[i][0], 1, at[i][1], 3f, 0.7f + got * 0.1f);
                f.particle("SNOWFLAKE", at[i][0], 0.8f, at[i][1], 25, 0.6f);
                drop(i, t + 6);
                break;
            }
        }
    }

    @Override
    protected boolean done() {
        return got >= need;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 26f);
        f.bone(tower).at(0, -9 * (1 - rise), 14);
        f.bone(crown).at(0, 8.6f - 9 * (1 - rise), 14).rotY(t * 0.02);
        for (int i = 0; i < 2; i++) {
            Frame.State block = f.bone(ice[i]);
            if (at[i] == null || t < born[i] || succeeded() || t >= deadline()) {
                block.hide();
                continue;
            }
            float falling = clamp01((t - born[i]) / (float) DROP);
            float melted = clamp01((t - born[i] - DROP) / (float) melt());
            block.at(at[i][0], 9 * (1 - falling * falling), at[i][1]).scale(1 - 0.75f * melted).rotY(i + born[i]);
            if (t == born[i] + DROP) f.sound("block.glass.place", at[i][0], 1, at[i][1], 3f, 0.6f);
            if (t % 4 == 0 && falling >= 1) {
                f.particle("DRIPPING_WATER", at[i][0], 1.2f * (1 - melted), at[i][1], 4, 0.5f);
                int dots = Math.round(14 * (1 - melted));
                for (int d = 0; d < dots; d++) {
                    double a = TAU * d / 14;
                    f.dust(Brands.COOL, at[i][0] + sin(a) * 1.2f, 0.15f, at[i][1] + cos(a) * 1.2f, 1, 0, 1.2f);
                }
            }
        }
        for (float[] d : debris) {
            int left = (int) d[2] - t;
            if (left < 0 || left > 28 || succeeded()) continue;
            f.prop("debris" + ((int) d[2]) % 8, "item:cracked_stone_bricks", d[0], 1 + left * 0.45f, d[1], t * 0.3f, 2.5f);
            if (left == 0) {
                f.sound("block.stone.break", d[0], 1, d[1], 4f, 0.5f);
                f.particle("EXPLOSION", d[0], 0.4f, d[1], 3, 0.8f);
            }
        }
        float radius = ringAt(t);
        if (radius > 0 && !succeeded() && t < deadline() && t % 2 == 0) {
            for (int i = 0; i < 30; i++) {
                double a = PI / 2 + PI * i / 29;
                float x = sin(a) * radius, z = 14 + cos(a) * radius;
                if (Math.hypot(x, z) < 12.5f) f.particle("CLOUD", x, 0.3f, z, 1, 0.1f);
            }
            if (radius < 2) f.sound("block.deepslate.break", 0, 1, 14, 4f, 0.5f);
        }
        if (t % 3 == 0) f.particle("LARGE_SMOKE", 0, 8.5f, 14, 2, 1.5f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        int best = -1;
        float near = Float.MAX_VALUE;
        for (int i = 0; i < 2; i++) {
            if (at[i] == null) continue;
            float far = me.distanceXZ(at[i][0], at[i][1]);
            int left = born[i] + DROP + melt() - t;
            if (far / 0.22f < left - 6 && far < near) {
                near = far;
                best = i;
            }
        }
        if (best < 0) best = at[0] != null && (at[1] == null || born[0] > born[1]) ? 0 : 1;
        return at[best] == null ? Coach.NONE : Coach.run(at[best][0], at[best][1], "Grab the ice");
    }
}
