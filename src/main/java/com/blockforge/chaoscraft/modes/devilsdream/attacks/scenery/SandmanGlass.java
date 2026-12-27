package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightTask;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The Sandman's two hourglasses are running out. Stand in each one's circle to turn it over before the
 * time is gone; step off and the sand runs back. He throws sand up under you and sweeps the floor with it.
 */
final class SandmanGlass extends NightTask {
    private static final float REACH = 2.4f;

    private Bone face;
    private Bone[] frames, upper, lower;
    private Bone[] dunes;
    private float[][] glass;
    private final float[] filled = new float[2];
    private int needed, every, geysers;
    private float drain;
    private final float[][] spouts = new float[6][];
    private final int[] spoutAt = {-200, -200, -200, -200, -200, -200};
    private int sweepAt = -200, sweepWay = 1;

    @Override
    protected void make() {
        needed = Math.round(stage.option("turn-ticks"));
        every = Math.max(24, ticks(stage.option("geyser-ticks")));
        drain = stage.option("drain");
        float side = stage.random.nextBoolean() ? 1 : -1;
        glass = new float[][]{polar(side * roll(1.0f, 1.5f), 8.4f), polar(-side * roll(1.9f, 2.4f), 8.4f)};

        frames = bones(2);
        upper = bones(2);
        lower = bones(2);
        for (int i = 0; i < 2; i++) {
            Bone frame = frames[i];
            for (int y = 0; y < 2; y++) disc(frame, "dark_oak_planks", 1.6f, 0.35f, y == 0 ? 0.3f : 6.1f, 4);
            for (int k = 0; k < 3; k++) {
                float[] at = polar(TAU * k / 3, 1.35f);
                box(frame, "stripped_dark_oak_log", at[0], 3.2f, at[1], 0.28f, 5.6f, 0.28f);
            }
            float[] widths = {1.9f, 1.5f, 0.95f, 0.4f, 0.95f, 1.5f, 1.9f};
            for (int k = 0; k < widths.length; k++) {
                box(frame, "white_stained_glass", 0, 0.85f + k * 0.77f, 0, widths[k], 0.74f, widths[k]);
            }
            box(upper[i], "sand", 0, 0.5f, 0, 1.35f, 1.0f, 1.35f);
            box(lower[i], "sand", 0, 0.5f, 0, 1.7f, 1.0f, 1.7f);
        }
        face = bone();
        box(face, "sandstone", 0, 0, 0, 5, 5.5f, 1.2f);
        box(face, "black_concrete", -1.2f, 0.7f, -0.65f, 1.3f, 0.2f, 0.08f);
        box(face, "black_concrete", 1.2f, 0.7f, -0.65f, 1.3f, 0.2f, 0.08f);
        box(face, "smooth_sandstone", 0, -0.2f, -0.75f, 0.8f, 1.6f, 0.4f);
        box(face, "black_concrete", 0, -1.5f, -0.65f, 2.0f, 0.18f, 0.08f);
        box(face, "blue_wool", 0, 3.3f, 0, 5.6f, 1.2f, 1.6f);
        box(face, "blue_wool", 1.0f, 4.4f, 0, 3, 1.1f, 1.3f);
        box(face, "gold_block", 2.8f, 4.6f, 0, 0.9f, 0.9f, 0.9f);
        box(face, "white_wool", 0, -3.2f, -0.2f, 3.6f, 1.6f, 0.8f);
        dunes = bones(12);
        for (Bone dune : dunes) {
            box(dune, "sand", 0, 0.2f, 0, 2.3f, 0.4f, 0.8f);
            box(dune, "sandstone", 0, 0.45f, 0, 1.5f, 0.25f, 0.5f);
        }
    }

    @Override
    protected int window() {
        return needed * 4 + 320;
    }

    @Override
    protected String task() {
        return "Turn over both hourglasses";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private float sweepZ(int t) {
        return sweepWay * (-13 + (t - sweepAt) * 0.34f);
    }

    @Override
    protected List<Hit> zones(int t) {
        List<Hit> hits = new ArrayList<>(threats.at(t));
        if (t >= sweepAt && t < sweepAt + 77) {
            float z = sweepZ(t);
            hits.add(new Hit.Lane(-13, z, 13, z, 0.6f, -1, 0.7f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (int i = 0; i < 2; i++) {
            if (filled[i] >= needed) continue;
            boolean on = false;
            for (Actor actor : stage.actors) {
                on |= actor.air < 1.3f && actor.distanceXZ(glass[i][0], glass[i][1]) <= REACH;
            }
            if (on) {
                filled[i] = Math.min(needed, filled[i] + 1);
                if (t % 10 == 0) {
                    f.sound("block.note_block.hat", glass[i][0], 2, glass[i][1], 3, 0.6f + filled[i] / needed);
                }
                if (filled[i] >= needed) {
                    f.sound("block.amethyst_block.resonate", glass[i][0], 3, glass[i][1], 4, 0.8f);
                    f.particle("END_ROD", glass[i][0], 3.5f, glass[i][1], 40, 1.3f);
                }
            } else {
                filled[i] = Math.max(0, filled[i] - drain);
            }
        }
        if (!roomFor(t) || (t - (stage.warn() - lead())) % every != 0) return;
        Actor prey = victim(geysers);
        int slot = geysers++ % spouts.length;
        spouts[slot] = new float[]{prey.pos.x, prey.pos.z};
        spoutAt[slot] = t + lead();
        threats.add(new Hit.Circle(prey.pos.x, prey.pos.z, 1.2f, 0, 4), t + lead(), 4);
        if (geysers % 4 == 0 && t > sweepAt + 80) {
            sweepAt = t + lead();
            sweepWay = stage.random.nextBoolean() ? 1 : -1;
        }
    }

    @Override
    protected boolean done() {
        return filled[0] >= needed && filled[1] >= needed;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        boolean on = !succeeded() && t < deadline();
        put(f, face, 0, 8 - 14 * (1 - rise), 15.5f).rotZ(sin(t * 0.04f) * 0.1f);
        for (int i = 0; i < 2; i++) {
            float x = glass[i][0], z = glass[i][1];
            float share = filled[i] / needed;
            put(f, frames[i], x, -7 * (1 - rise), z).rotY(share * PI);
            Frame.State top = put(f, upper[i], x, 3.55f - 7 * (1 - rise), z).scale(1, Math.max(0.02f, 1.9f * (1 - share)), 1);
            put(f, lower[i], x, 0.55f - 7 * (1 - rise), z).scale(1, Math.max(0.02f, 1.9f * share), 1);
            if (share >= 1) top.hide();
            if (on && share < 1) {
                if (t % 4 == 0) {
                    f.particle("DUST_PLUME", x, 3.1f, z, 3, 0.1f);
                    for (int k = 0; k < 18; k++) {
                        double a = TAU * k / 18;
                        f.dust(k < share * 18 ? 0x60FF80 : 0xFFC040, x + sin(a) * REACH, 0.15f, z + cos(a) * REACH,
                                1, 0, 1.2f);
                    }
                }
            }
        }
        for (int i = 0; i < spouts.length; i++) {
            int since = t - spoutAt[i];
            if (!on || since < -lead() || since > 14) continue;
            float[] at = spouts[i];
            if (since < 0 && t % 3 == 0) f.particle("DUST_PLUME", at[0], 0.15f, at[1], 6, 0.6f);
            if (since == 0) {
                f.sound("item.brush.brushing.sand", at[0], 1, at[1], 4, 0.5f);
                f.sound("entity.breeze.wind_burst", at[0], 1, at[1], 3, 0.8f);
            }
            if (since >= 0 && since < 10) {
                for (int y = 0; y < 5; y++) f.dust(0xE0C080, at[0], y * 0.7f, at[1], 8, 0.5f, 2.0f);
            }
        }
        for (int i = 0; i < dunes.length; i++) {
            if (!on || t < sweepAt - lead() || t >= sweepAt + 77) {
                hide(f, dunes[i]);
                continue;
            }
            float z = sweepZ(Math.max(t, sweepAt));
            put(f, dunes[i], -12.6f + i * 2.3f, t < sweepAt ? -0.3f : 0, z);
        }
        if (on && t == sweepAt - 20) f.notice("Sand wave: jump it", 0xE0C080);
        if (on && t >= sweepAt && t < sweepAt + 77 && t % 6 == 0) {
            f.sound("item.brush.brushing.gravel", 0, 0.5f, sweepZ(t), 4, 0.6f);
        }
        if (t % 3 == 0) {
            float[] mote = polar(t * 0.43, 1 + (t % 31) / 2.6f);
            f.dust(0xFFE0A0, mote[0], 3 + (t % 5), mote[1], 12, 1.8f, 0.9f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        int pick = filled[0] < needed ? 0 : 1;
        if (filled[0] < needed && filled[1] < needed && me.distanceXZ(glass[1][0], glass[1][1])
                < me.distanceXZ(glass[0][0], glass[0][1])) {
            pick = 1;
        }
        return Coach.run(glass[pick][0], glass[pick][1], "Stand by the hourglass");
    }
}
