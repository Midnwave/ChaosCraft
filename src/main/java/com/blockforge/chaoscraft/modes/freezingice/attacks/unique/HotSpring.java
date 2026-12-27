package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Three hot springs steam on the ice, the only way to soak a deep chill out. Each one erupts in its turn.
 * The deep middle soaks twice as fast and washes off more, and is the furthest to slide out of.
 */
public class HotSpring extends FrostJob {
    private static final int POOLS = 3, NOTICE = 34;
    private static final float POOL = 2.3f, DEEP = 0.9f, RING = 6.5f;

    private int need, soak, cycle;
    private float turn;
    private final Bone[] rims = new Bone[POOLS], waters = new Bone[POOLS], jets = new Bone[POOLS];
    private final List<float[]> gusts = new ArrayList<>();
    private Bone drift;

    @Override
    protected void make() {
        need = Math.round(stage.option("soak-ticks"));
        cycle = Math.max(80, Math.round(stage.option("cycle") / stage.speed()));
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < POOLS; i++) {
            Bone rim = rims[i] = bone();
            for (int k = 0; k < 14; k++) {
                double a = k * Math.PI / 7;
                box(rim, k % 3 == 0 ? "andesite" : "cobblestone", sin(a) * (POOL + 0.2f), 0.18f, cos(a) * (POOL + 0.2f),
                        0.9f, 0.36f + (k % 2) * 0.16f, 0.6f).rotY(a);
            }
            waters[i] = bone();
            disc(waters[i], "light_blue_stained_glass", POOL, 0.1f, 0.12f, 4);
            disc(waters[i], "sea_lantern", DEEP, 0.06f, 0.03f, 3);
            Bone jet = jets[i] = bone();
            box(jet, "light_blue_stained_glass", 0, 2.2f, 0, 1.6f, 4.4f, 1.6f).rotY(0.4);
            box(jet, "white_stained_glass", 0, 2.6f, 0, 2.4f, 3.0f, 2.4f).rotY(1.0);
            box(jet, "white_wool", 0, 4.7f, 0, 1.4f, 0.8f, 1.4f).rotY(0.7);
        }
        drift = bone();
        orb(drift, "snow_block", 0, 0, 0, 0.7f);
    }

    @Override
    protected int window() {
        return Math.round((180 + need * 2) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Soak in the hot springs, and get out before they erupt";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private float x(int i) {
        return sin(turn + i * Math.PI * 2 / POOLS) * RING;
    }

    private float z(int i) {
        return cos(turn + i * Math.PI * 2 / POOLS) * RING;
    }

    /** The tick of the pool's next eruption at or after t, counting one still going. */
    private int nextBurst(int i, int t) {
        int first = stage.warn() + 40 + i * cycle / POOLS;
        int k = Math.max(0, (t - first - 6 + cycle) / cycle);
        return first + k * cycle;
    }

    private boolean erupting(int i, int t) {
        int burst = nextBurst(i, t);
        return t >= burst && t < burst + 6;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (int i = 0; i < POOLS; i++) {
            if (erupting(i, t)) zones.add(new Hit.Circle(x(i), z(i), POOL + 0.3f, 0, 5));
        }
        for (float[] gust : gusts) {
            if (t >= gust[4] && t < gust[4] + 3) zones.add(new Hit.Lane(gust[0], gust[1], gust[2], gust[3], 1.6f, 0, 2));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        int gap = Math.max(40, Math.round(stage.option("wind-gap") / stage.speed()));
        if ((t - stage.warn()) % gap == 15) {
            Actor prey = ColdKit.coldest(stage);
            float a = (float) (stage.random.nextDouble() * Math.PI * 2);
            float dx = sin(a) * 9, dz = cos(a) * 9;
            gusts.add(new float[]{prey.pos.x - dx, prey.pos.z - dz, prey.pos.x + dx, prey.pos.z + dz, t + 34});
            replan();
        }
        for (Actor actor : stage.actors) {
            for (int i = 0; i < POOLS; i++) {
                float d = actor.distanceXZ(x(i), z(i));
                if (d > POOL || erupting(i, t) || actor.air > 0.6f) continue;
                boolean deep = d <= DEEP;
                soak += deep ? 2 : 1;
                if (t % (deep ? 8 : 14) == 0) {
                    ColdKit.warm(f, actor, 3);
                    f.particle("HEART", actor.pos.x, 2.2f, actor.pos.z, 2, 0.3f);
                }
                break;
            }
        }
    }

    @Override
    protected boolean done() {
        return soak >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        for (int i = 0; i < POOLS; i++) {
            f.bone(rims[i]).at(x(i), -0.8f * (1 - rise), z(i));
            int left = nextBurst(i, t) - t;
            boolean bubbling = left > 0 && left <= NOTICE && !succeeded();
            f.bone(waters[i]).at(x(i), bubbling ? 0.06f * sin(t * 1.3) : 0, z(i)).scale(rise, 1, rise);
            Frame.State jet = f.bone(jets[i]);
            if (left <= 0 && left > -6 && !succeeded()) jet.at(x(i), 0, z(i)).rotY(t * 0.3).scale(1, smooth((1 - left) / 3f), 1);
            else jet.hide();
            if (t % 3 == 0) f.particle("CLOUD", x(i) + sin(t * 0.3 + i) * 1.2f, 0.4f, z(i) + cos(t * 0.23 + i) * 1.2f, 1, 0.2f);
            if (bubbling && t % 2 == 0) {
                f.particle("BUBBLE_POP", x(i), 0.4f, z(i), 14, 1.1f);
                dustRing(f, x(i), z(i), POOL + 0.3f, 0xFF5533, 16);
            }
            if (bubbling && left % 8 == 0) f.sound("block.bubble_column.upwards_inside", x(i), 0.5f, z(i), 3f, 0.6f);
            if (left == 0 && !succeeded()) {
                f.sound("entity.player.splash.high_speed", x(i), 1, z(i), 4f, 0.7f);
                f.particle("SPLASH", x(i), 2, z(i), 120, 1.5f);
                f.particle("CLOUD", x(i), 3, z(i), 40, 1.2f);
            }
        }
        float[] gust = gusts.isEmpty() ? null : gusts.getLast();
        int due = gust == null ? 99 : (int) gust[4] - t;
        if (gust == null || due > 8 || due < -8 || succeeded()) f.bone(drift).hide();
        else {
            float u = clamp01((8 - due) / 16f);
            float gx = lerp(gust[0], gust[2], u), gz = lerp(gust[1], gust[3], u);
            f.bone(drift).at(gx, 0.8f, gz).rotY(t * 0.7).rotX(t * 0.5);
            frost(f, gx, 0.9f, gz, 14, 0.6f);
            if (due == 0) f.sound("entity.breeze.wind_burst", gx, 1, gz, 2f, 0.8f);
        }
        if (t % 6 == 0 && !succeeded()) {
            int lamps = Math.min(20, soak * 20 / Math.max(1, need));
            for (int k = 0; k < 20; k++) {
                float[] at = around(k, 20, 1.2f, 0);
                f.dust(k < lamps ? 0xFFAA33 : 0x557799, at[0], 3, at[1], 1, 0, 1.2f);
            }
        }
    }

    @Override
    protected Coach wish(int t, Actor me) {
        // Whichever pool has the longest to go before it blows
        int best = 0;
        for (int i = 1; i < POOLS; i++) {
            int mine = nextBurst(i, t) - t - Math.round(me.distanceXZ(x(i), z(i)) * 3);
            int other = nextBurst(best, t) - t - Math.round(me.distanceXZ(x(best), z(best)) * 3);
            if (me.distanceXZ(x(best), z(best)) <= POOL && nextBurst(best, t) - t > 24) break;
            if (mine > other) best = i;
        }
        if (erupting(best, t)) return Coach.NONE;
        int k = ColdKit.index(stage, me);
        return Coach.run(x(best) + sin(k * 2.2) * 0.5f * Math.min(1, k), z(best) + cos(k * 2.2) * 0.5f * Math.min(1, k),
                "Soak while it is quiet");
    }
}
