package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The first rain in a hundred years, and the ground is so hot it boils away on touching. Get under
 * each fat drop and catch it on the way down, while steam bursts up through your path.
 */
class RainCatcher extends DoomJob {
    private static final float HIGH = 7;

    private Bone cloud, barrel;
    private int need, got;
    private final List<float[]> drops = new ArrayList<>();
    private final List<float[]> vents = new ArrayList<>();
    private Bone[] jets;

    @Override
    protected void make() {
        need = Math.round(stage.option("drops"));
        cloud = bone();
        float[][] puffs = {{0, 0, 3.4f}, {-3.2f, 0.5f, 2.4f}, {3.1f, -0.4f, 2.6f}, {0.8f, 2.8f, 2.2f}, {-1.2f, -2.9f, 2.4f},
                {4.6f, 2.2f, 1.6f}, {-4.8f, -1.8f, 1.7f}};
        for (float[] p : puffs) {
            cloud.add(block("gray_wool", p[0], 0.2f, p[1], p[2], 1.0f, p[2] * 0.8f).rotY(p[0]));
            cloud.add(block("light_gray_wool", p[0] * 0.9f, 0.85f, p[1] * 0.9f, p[2] * 0.7f, 0.7f, p[2] * 0.7f).rotY(p[1]));
        }
        barrel = bone();
        band(barrel, "stripped_spruce_log", 0.75f, 10, 0.22f, 1.1f, 0.55f);
        band(barrel, "iron_block", 0.8f, 10, 0.12f, 0.12f, 0.9f);
        add(barrel, Shapes.disc("blue_stained_glass", 0.68f, 0.1f, 0.6f, 3));
        jets = new Bone[3];
        for (int i = 0; i < jets.length; i++) {
            jets[i] = bone();
            jets[i].add(block("white_stained_glass", 0, 1.3f, 0, 1.1f, 2.6f, 1.1f));
            jets[i].add(block("white_wool", 0, 2.8f, 0, 1.5f, 0.6f, 1.5f).rotY(0.7));
        }
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    private int every() {
        return Math.max(18, ticks(stage.option("drop-every")));
    }

    private float fall() {
        return Math.min(0.12f, 0.075f * stage.speed());
    }

    @Override
    protected int window() {
        // Room for the drops that steam makes you give up
        return need * 56 + 280;
    }

    @Override
    protected String task() {
        return "Catch the rain before it lands!";
    }

    private float burst() {
        return Brands.limit(1.5f * stage.size(), 1.1f, 2.1f);
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] v : vents) {
            if (t >= v[2] && t < v[2] + 4) hits.add(new Hit.Circle(v[0], v[1], burst(), 0, 3));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % Math.max(30, ticks(stage.option("steam-every"))) == 5
                && t < deadline() - 30) {
            float[] spot = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 9);
            vents.add(new float[]{spot[0], spot[1], t + 26});
        }
        if (t >= 4 && (t - 4) % every() == 0) {
            // Never so near that it falls into your lap
            float x = 0, z = 6;
            for (int tries = 0; tries < 60; tries++) {
                double a = stage.random.nextDouble() * TAU;
                float r = 3 + stage.random.nextFloat() * 3.5f;
                float px = stage.target.pos.x + sin(a) * r, pz = stage.target.pos.z + cos(a) * r;
                if (Math.hypot(px, pz) > 8) continue;
                x = px;
                z = pz;
                break;
            }
            drops.add(new float[]{x, z, t, drops.size() % 8});
        }
        for (int i = drops.size() - 1; i >= 0; i--) {
            float[] d = drops.get(i);
            float y = HIGH - (t - d[2]) * fall();
            if (y <= 0.2f) {
                drops.remove(i);
                f.sound("block.fire.extinguish", d[0], 0.3f, d[1], 1.5f, 1.8f);
                f.particle("CLOUD", d[0], 0.3f, d[1], 8, 0.3f);
                continue;
            }
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(d[0], d[1]) > 1.1f || y > 2 + actor.air) continue;
                got++;
                drops.remove(i);
                if (got % 3 == 0) stage.release(actor);
                f.sound("entity.player.splash", d[0], y, d[1], 1f, 1.7f);
                f.sound("block.note_block.chime", d[0], y, d[1], 3f, 0.6f + got * 0.12f);
                f.particle("SPLASH", d[0], y, d[1], 30, 0.4f);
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
        float rise = smooth(t / 20f);
        f.bone(cloud).at(sin(t * 0.02) * 0.6f, HIGH + 0.4f + 5 * (1 - rise), cos(t * 0.017) * 0.6f);
        f.bone(barrel).at(0, -1.4f * (1 - rise), 8.6f).scale(1, 1, 1);
        boolean over = succeeded() || t >= deadline();
        if (!over) {
            for (float[] d : drops) {
                float y = HIGH - (t - d[2]) * fall();
                f.prop("drop" + (int) d[3], "item:heart_of_the_sea", d[0], y, d[1], t * 0.1f, 1.6f);
                if (t % 3 == 0) {
                    f.particle("FALLING_WATER", d[0], y - 0.2f, d[1], 2, 0.1f);
                    halo(f, y < 2 ? 0xFFFFFF : Brands.COOL, d[0], d[1], 0.9f, 0.15f, 8);
                }
            }
        }
        int shown = 0;
        for (float[] v : vents) {
            int since = t - (int) v[2];
            if (since < 0 && since > -26 && t % 3 == 0 && !over) {
                f.particle("WHITE_SMOKE", v[0], 0.2f, v[1], 6, 0.6f);
            }
            if (since >= 0 && since < 8 && shown < jets.length) {
                if (since == 0) f.sound("entity.breeze.wind_burst", v[0], 1, v[1], 3f, 0.7f);
                f.bone(jets[shown++]).at(v[0], 0, v[1]).scale(burst() / 1.5f, Math.min(1, (since + 1) / 3f), burst() / 1.5f);
            }
        }
        while (shown < jets.length) f.bone(jets[shown++]).hide();
        if (t % 4 == 0 && !over) {
            for (int i = 0; i < 6; i++) {
                double a = i * 2.4 + t;
                f.particle("FALLING_WATER", sin(a) * (2 + i), HIGH - 0.3f, cos(a) * (2 + i), 2, 0.4f);
            }
        }
        if (t % 70 == 2) f.sound("entity.lightning_bolt.thunder", 0, 8, 0, 1.5f, 1.3f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        float[] best = null;
        float soonest = Float.MAX_VALUE;
        for (float[] d : drops) {
            float y = HIGH - (t - d[2]) * fall();
            float lands = (y - 0.2f) / fall();
            if (me.distanceXZ(d[0], d[1]) / 0.24f < lands - 4 && lands < soonest) {
                soonest = lands;
                best = d;
            }
        }
        return best == null ? Coach.NONE : Coach.run(best[0], best[1], "Under the drop");
    }
}
