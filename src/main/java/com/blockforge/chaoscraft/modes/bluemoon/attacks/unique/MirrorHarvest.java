package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A still pool splits the night. Stars hang on the far side that only your reflection can touch: stand so
 * that it lands on them, and hop the ripples that run out from the water's edge.
 */
final class MirrorHarvest extends MoonJob {
    private static final float WAVE = 0.24f, TAKE = 1.3f;

    private final List<Integer> waves = new ArrayList<>();
    private final List<float[]> icicles = new ArrayList<>();
    private final Bone[] spikes = new Bone[4];
    private Bone pool, henge;
    private Bone[] stars;
    private float[][] spots;
    private boolean[] taken;
    private int count, got, gap, drip, nextWave, nextDrip;

    @Override
    protected void make() {
        count = Math.round(stage.option("stars"));
        gap = ticks(stage.option("ripple-gap-ticks"), 34);
        drip = ticks(stage.option("icicle-gap-ticks"), 18);
        nextWave = stage.warn() + 34;
        nextDrip = stage.warn() + 16;
        spots = new float[count][];
        taken = new boolean[count];
        stars = new Bone[count];
        float lane = 15f / count;
        for (int i = 0; i < count; i++) {
            // One in each strip from side to side, so no two sit on top of one another
            float x = -7.5f + lane * (i + 0.2f + 0.6f * stage.random.nextFloat());
            spots[i] = new float[]{x, 3.8f + stage.random.nextFloat() * 4f};
            stars[i] = bone();
            star(stars[i], "pearlescent_froglight", 0, 0, 0, 0.75f * stage.size());
        }
        pool = bone();
        pool.add(box("light_blue_stained_glass", 0, 0.02f, 0, 23, 0.03f, 0.5f));
        for (int side = -1; side <= 1; side += 2) {
            pool.add(box("smooth_quartz", 0, 0.08f, side * 0.34f, 23, 0.14f, 0.16f));
            for (int i = -3; i <= 3; i++) {
                pool.add(box("prismarine_bricks", i * 3.7f, 0.2f, side * 0.34f, 0.3f, 0.4f, 0.3f));
            }
            pool.add(box("calcite", side * 11.6f, 1.6f, 0, 0.7f, 3.2f, 0.9f));
            pool.add(box("sea_lantern", side * 11.6f, 3.4f, 0, 0.5f, 0.4f, 0.6f));
        }
        henge = UniqueKit.henge(bone(), 13.8f, 14);
        for (int i = 0; i < spikes.length; i++) {
            spikes[i] = bone();
            spike(spikes[i], "blue_ice", "light_blue_stained_glass", 0, -0.7f, 0, 1.5f, 0.5f);
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return Math.round((count * 85 + 220) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Only your reflection can touch the stars";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= nextWave) {
            waves.add(t + 16);
            nextWave = t + gap;
            replan();
            f.sound("entity.generic.splash", 0, 0.5f, 0, 4f, 0.7f);
        }
        if (t >= nextDrip) {
            float[] at = UniqueKit.ahead(stage.target, 8, 10.5f);
            icicles.add(new float[]{t + 28, at[0], at[1]});
            nextDrip = t + drip;
            replan();
        }
        for (int i = 0; i < count; i++) {
            if (taken[i] || t < stage.warn() + 8) continue;
            for (Actor actor : stage.actors) {
                if (actor.air >= 1.3f || far(actor.pos.x, -actor.pos.z, spots[i][0], spots[i][1]) > TAKE) continue;
                taken[i] = true;
                got++;
                chime(f, spots[i][0], 1.2f, spots[i][1], 4f, 0.8f + got * 0.14f);
                f.particle("FIREWORK", spots[i][0], 1.2f, spots[i][1], 20, 0.3f);
                if (got % 3 == 0) stage.release(actor);
                if (got < count) f.notice(got + " of " + count + " stars", GOLD);
                break;
            }
        }
    }

    @Override
    protected boolean done() {
        return got >= count;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int born : waves) {
            float d = (t - born) * WAVE;
            if (d < 0 || d > 12) continue;
            hits.add(new Hit.Lane(-12.5f, d, 12.5f, d, 0.4f, 0, 0.55f));
            if (d > 0.3f) hits.add(new Hit.Lane(-12.5f, -d, 12.5f, -d, 0.4f, 0, 0.55f));
        }
        for (float[] drop : icicles) {
            if (t >= drop[0] && t < drop[0] + 3) hits.add(new Hit.Circle(drop[1], drop[2], 1.1f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(pool).at(0, -1 * (1 - rise), 0);
        f.bone(henge).at(0, -4 * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            float x = spots[i][0], z = spots[i][1];
            if (taken[i] || succeeded()) {
                f.bone(stars[i]).hide();
                continue;
            }
            float y = 1.2f + 0.2f * sin(t * 0.12 + i) - 3 * (1 - rise);
            f.bone(stars[i]).at(x, y, z).rotY(t * 0.07 + i);
            if (t % 8 == 0) {
                dustRing(f, GOLD, x, 0.15f, z, 0.7f, 8);
                // Where to stand, faintly, on your own side
                dustRing(f, SILVER, x, 0.15f, -z, TAKE, 10);
            }
        }
        int n = 0;
        for (Actor actor : stage.actors) {
            if (n >= 4 || succeeded()) break;
            float x = actor.pos.x, z = -actor.pos.z;
            f.prop("echo" + n++, "mob:armor_stand", x, actor.air, z, actor.pos.z >= 0 ? 0 : 180, 1f);
            if (t % 3 == 0) {
                f.dust(FROST, x, 1.1f, z, 6, 0.3f, 1f);
                f.dust(FROST, x, 0.1f, z, 3, 0.35f, 1.2f);
            }
        }
        for (Hit hit : hurting(t)) {
            if (hit instanceof Hit.Lane lane && t % 2 == 0) {
                for (float x = -11; x <= 11; x += 1.4f) f.particle("SPLASH", x, 0.2f, lane.z1(), 2, 0.2f);
                dustLine(f, TIDE, -12, 0.3f, lane.z1(), 12, 0.3f, lane.z1(), 30);
            }
        }
        int slot = 0;
        for (float[] drop : icicles) {
            float left = drop[0] - t;
            if (left < -5 || left > 28 || slot >= spikes.length) continue;
            f.bone(spikes[slot++]).at(drop[1], Math.max(0.7f, 0.7f + left * 0.4f), drop[2]).rotZ(PI);
            if (left > 0 && t % 5 == 0) dustRing(f, FROST, drop[1], 0.15f, drop[2], 1.1f, 10);
            if (left == 0) burst(f, drop[1], 0.3f, drop[2], 1.2f);
        }
        for (int i = slot; i < spikes.length; i++) f.bone(spikes[i]).hide();
        if (succeeded() && t == succeededAt() + 1) f.sound("block.conduit.activate", 0, 1, 0, 4f, 1.4f);
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 11, 5);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        int best = -1;
        for (int i = 0; i < count; i++) {
            if (!taken[i] && (best < 0
                    || me.distanceXZ(spots[i][0], -spots[i][1]) < me.distanceXZ(spots[best][0], -spots[best][1]))) {
                best = i;
            }
        }
        return best < 0 ? Coach.NONE : Coach.run(spots[best][0], -spots[best][1], "Lead your reflection to the star");
    }
}
