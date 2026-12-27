package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Lost souls drift up out of the lava. Gather them all before the gate shuts, while wraiths scream
 * across the arena along lines they mark first.
 */
public class SoulHarvest extends DoomJob {
    private static final int MARK = 30;
    private static final float GATE = 14.5f;

    private Bone gate, veil;
    private float[][] homes;
    private int[] taken;
    private final List<float[]> wraiths = new ArrayList<>();
    private int count, got;

    @Override
    protected void make() {
        count = Math.round(stage.option("souls"));
        homes = new float[count][];
        taken = new int[count];
        java.util.Arrays.fill(taken, -1);
        float turn = stage.random.nextFloat() * TAU;
        for (int i = 0; i < count; i++) homes[i] = around(i, count, i % 2 == 0 ? 7 : 10, turn);
        gate = bone();
        for (float x : new float[]{-3, 3}) {
            gate.add(block("polished_blackstone_bricks", x, 3, GATE, 1.2f, 6, 1.2f));
            gate.add(block("soul_lantern", x, 6.5f, GATE, 0.8f, 0.9f, 0.8f));
        }
        for (int i = 0; i <= 8; i++) {
            double a = PI * i / 8;
            gate.add(block("chiseled_polished_blackstone", (float) Math.cos(a) * 3, 6 + (float) Math.sin(a) * 2.2f,
                    GATE, 0.9f, 1.3f, 0.9f).rotZ(a));
        }
        veil = bone();
        veil.add(block("light_blue_stained_glass", 0, 3, GATE, 4.8f, 6, 0.15f));
        veil.add(block("soul_fire", 0, 0.6f, GATE - 0.3f, 1.2f, 1.2f, 1.2f));
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return 160 + count * 42;
    }

    @Override
    protected String task() {
        return "Gather the souls!";
    }

    private float[] soul(int i, int t) {
        float drift = stage.option("drift");
        double a = t * 0.035 * stage.speed() + i * 2.1;
        return new float[]{homes[i][0] + sin(a) * drift, homes[i][1] + cos(a) * drift};
    }

    private float wide() {
        return stage.option("wraith-width") * stage.size();
    }

    @Override
    protected int colour() {
        return 0x66CCFF;
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] w : wraiths) {
            int since = t - (int) w[3] - MARK;
            if (since >= 0 && since < 4) {
                float s = sin(w[2]) * 16, c = cos(w[2]) * 16;
                hits.add(new Hit.Lane(w[0] - s, w[1] - c, w[0] + s, w[1] + c, wide(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        int every = ticks(stage.option("wraith-every"));
        if (t >= stage.warn() && (t - stage.warn()) % every == 0 && t < deadline() - MARK) {
            float[] at = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 12);
            wraiths.add(new float[]{at[0], at[1], stage.random.nextFloat() * TAU, t});
            f.sound("entity.vex.charge", at[0], 2, at[1], 3f, 0.6f);
        }
        for (int i = 0; i < count; i++) {
            if (taken[i] >= 0) continue;
            float[] at = soul(i, t);
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(at[0], at[1]) <= 1.4f && actor.air < 1.3f) {
                    taken[i] = t;
                    got++;
                    f.sound("block.amethyst_block.chime", at[0], 1, at[1], 3f, 0.6f + got * 0.08f);
                    f.particle("SOUL", at[0], 1.2f, at[1], 16, 0.4f);
                    break;
                }
            }
        }
    }

    @Override
    protected boolean done() {
        return got >= count;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 30f);
        float shut = succeeded() ? smooth((t - succeededAt()) / 20f) : 0;
        f.bone(gate).at(0, -9 * (1 - rise), 0);
        f.bone(veil).at(0, -9 * (1 - rise), 0).scale(1, Math.max(0.02f, 1 - shut - urgency() * 0.6f), 1);
        if (t % 4 == 0) f.particle("SOUL_FIRE_FLAME", 0, 1.5f, GATE - 0.5f, 8, 1.6f);
        if (t % 5 == 0) f.particle("SOUL", 0, 0.5f, 0, 8, 9);
        for (int i = 0; i < count; i++) {
            float[] at = soul(i, t);
            float up = -2 * (1 - smooth((t - i * 2) / 20f)) + 1 + sin(t * 0.12 + i) * 0.2f;
            if (taken[i] < 0) {
                f.prop("soul" + i, "mob:allay", at[0], up, at[1], t * 0.05f, 1.3f);
                if (t % 4 == 0) f.particle("SOUL_FIRE_FLAME", at[0], up, at[1], 2, 0.25f);
                if (t % 10 == 0) halo(f, 0x66EEFF, at[0], at[1], 0.9f, 0.15f, 8);
            } else {
                // Off to the gate
                float u = (t - taken[i]) / 24f;
                if (u >= 1) continue;
                float[] from = soul(i, taken[i]);
                f.prop("soul" + i, "mob:allay", lerp(from[0], 0, u), 1.2f + 2 * u + 3 * u * (1 - u),
                        lerp(from[1], GATE, u), 0, 1.3f - u * 0.8f);
                f.particle("END_ROD", lerp(from[0], 0, u), 1.2f + 2 * u + 3 * u * (1 - u), lerp(from[1], GATE, u), 1, 0.1f);
            }
        }
        for (int i = 0; i < wraiths.size(); i++) {
            float[] w = wraiths.get(i);
            int since = t - (int) w[3];
            if (since < 0 || since > MARK + 10 || succeeded()) continue;
            float along = -16 + 32 * clamp01((since - MARK + 6) / 12f);
            float s = sin(w[2]), c = cos(w[2]);
            f.prop("wraith" + i % 6, "mob:vex", w[0] + s * along, 1.2f, w[1] + c * along, w[2], 2.6f);
            if (since < MARK && since % 4 == 0) {
                for (float d = -14; d <= 14; d += 2) f.dust(0x3388FF, w[0] + s * d, 0.2f, w[1] + c * d, 1, 0.2f, 1.3f);
            }
            if (since == MARK) {
                for (float d = -12; d <= 12; d += 1.5f) f.particle("SCULK_SOUL", w[0] + s * d, 0.8f, w[1] + c * d, 3, 0.4f);
                f.sound("entity.vex.death", w[0], 1, w[1], 3f, 0.5f);
            }
        }
        if (t == 0) f.sound("entity.warden.nearby_close", 0, 2, 8, 3f, 1.2f);
        if (t % 45 == 20) f.sound("particle.soul_escape", 0, 1, 0, 4f, 0.8f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        int best = -1;
        float nearest = Float.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            float[] at = soul(i, t + 6);
            float far = me.distanceXZ(at[0], at[1]);
            if (taken[i] < 0 && far < nearest) {
                nearest = far;
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        float[] at = soul(best, t + 6);
        return Coach.run(at[0], at[1], "Gather the souls");
    }
}
