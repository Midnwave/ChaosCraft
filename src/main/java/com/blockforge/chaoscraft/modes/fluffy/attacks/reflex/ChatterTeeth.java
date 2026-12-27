package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * A giant pair of wind-up chattering teeth hangs over the whole garden and chomps. Every set has one tooth
 * missing somewhere new: be in its gap when the jaws meet.
 */
final class ChatterTeeth extends Reflex {
    private static final int TEETH = 7;
    private static final float WIDE = 1.35f;

    private final Bone[] left = new Bone[TEETH], right = new Bone[TEETH];
    private Bone works;
    private int chomps, bite, slot;
    private float gap;
    private float[][] gaps;
    private float[] ways;

    @Override
    protected float yard() {
        return sized(5.5f);
    }

    @Override
    protected void make() {
        chomps = Math.round(stage.option("chomps"));
        gap = stage.option("gap") * size;
        bite = Math.max(22, beat(stage.option("bite-ticks")));
        slot = bite + 13;
        end = stage.warn() + chomps * slot + 12;
        gaps = new float[chomps][];
        ways = new float[chomps];
        for (int k = 0; k < chomps; k++) ways[k] = stage.random.nextFloat() * (float) Math.PI;
        for (int i = 0; i < TEETH; i++) {
            left[i] = tooth(i);
            right[i] = tooth(i);
        }
        works = bone();
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.ball(works, "white_concrete", side * 1.3f, 1.0f, 0, 0.8f);
            FluffyShapes.add(works, "black_concrete", side * 1.3f, 1.0f, 0.82f, 0.4f, 0.5f, 0.1f);
        }
        FluffyShapes.add(works, "gold_block", 0, 1.0f, -0.6f, 0.3f, 1.2f, 0.3f);
        FluffyShapes.add(works, "gold_block", 0, 1.9f, -0.6f, 2.0f, 0.8f, 0.3f);
    }

    /** One column of the jaw: a row of blunt teeth under a long strip of pink gum. */
    private Bone tooth(int i) {
        Bone b = bone();
        for (int v = -3; v <= 3; v++) {
            float z = v * 2.4f;
            FluffyShapes.add(b, "white_concrete", 0, 0.95f, z, WIDE * 0.86f, 1.1f, 1.8f);
            FluffyShapes.add(b, "quartz_block", 0, 0.25f, z, WIDE * 0.6f, 0.5f, 1.3f);
        }
        FluffyShapes.add(b, "pink_concrete", 0, 1.95f, 0, WIDE, 0.9f, 16.6f);
        FluffyShapes.add(b, i % 2 == 0 ? "red_concrete" : "pink_terracotta", 0, 2.55f, 0, WIDE, 0.35f, 15f);
        return b;
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Get into the gap where the tooth is missing!", 0xFFFFFF);
        int k = Math.max(0, Math.min(chomps - 1, (t - stage.warn()) / slot));
        int d = t - stage.warn() - k * slot;
        if (t >= stage.warn() && d == 0) {
            float[] prey = aim(stage.target, 0.3f);
            float off = gap / 2 + 0.9f + stage.random.nextFloat() * 0.8f;
            if (stage.random.nextBoolean()) off = -off;
            float[] there = turned(prey[0], prey[1], ways[k], off, 0);
            if (Math.hypot(there[0], there[1]) > yard() - 0.8f) {
                off = -off;
                there = turned(prey[0], prey[1], ways[k], off, 0);
            }
            gaps[k] = there;
            for (int side = -1; side <= 1; side += 2) {
                float[] row = turned(there[0], there[1], ways[k], side * (gap / 2 + 9), 0);
                plan(t + bite, t + bite + 3, new Hit.Rect(row[0], row[1], 9, 16, ways[k], 0, 3));
            }
            f.sound("entity.item.pickup", there[0], 2, there[1], 3f, 0.5f);
        }
        float[] mid = gaps[k];
        float way = ways[k];
        if (mid == null) {
            mid = new float[]{0, 0};
        }
        // Clattering as they wind, then down with a snap and back up
        float y;
        if (d < bite - 5) y = 5.5f - 1.5f * smooth(d / (float) bite) + 0.25f * Math.abs(sin(t * 1.1));
        else if (d < bite) y = lerp(4f, -0.2f, smooth((d - bite + 5) / 5f));
        else y = lerp(-0.2f, 5.5f, smooth((d - bite - 4) / 8f));
        y += 7 * (1 - smooth(t / 16f));
        boolean shown = t < stage.warn() + chomps * slot;
        for (int i = 0; i < TEETH; i++) {
            float u = gap / 2 + WIDE * (i + 0.5f);
            for (int side = -1; side <= 1; side += 2) {
                Frame.State tooth = f.bone(side < 0 ? left[i] : right[i]);
                if (!shown) {
                    tooth.hide();
                    continue;
                }
                float[] at = turned(mid[0], mid[1], way, side * u, 0);
                tooth.at(at[0], y, at[1]).rotY(way);
            }
        }
        Frame.State clock = f.bone(works).at(mid[0], y + 2.6f, mid[1]).rotY(way);
        if (!shown) clock.hide();

        if (gaps[k] != null && d >= 0 && d < bite && t % 3 == 0) {
            for (int i = -6; i <= 6; i++) {
                float[] at = turned(mid[0], mid[1], way, 0, i * 0.7f);
                f.dust(0x6CFF6C, at[0], 0.15f, at[1], 1, 0.05f, 1.4f);
            }
        }
        if (d >= 0 && d < bite && d % 5 == 0) {
            f.sound("block.bone_block.hit", mid[0], 3, mid[1], 3f, 0.8f + 1.0f * d / bite);
        }
        if (d == bite && shown) {
            f.sound("entity.generic.eat", mid[0], 1, mid[1], 4f, 0.5f);
            f.sound("block.bone_block.break", mid[0], 1, mid[1], 4f, 0.6f);
            for (int i = 0; i < TEETH; i += 2) {
                float u = gap / 2 + WIDE * (i + 0.5f);
                for (int side = -1; side <= 1; side += 2) {
                    float[] at = turned(mid[0], mid[1], way, side * u, 0);
                    f.particle("CRIT", at[0], 0.4f, at[1], 12, 1.0f);
                    f.particle("POOF", at[0], 0.3f, at[1], 6, 1.0f);
                }
            }
        }
    }
}
