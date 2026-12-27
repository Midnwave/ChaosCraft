package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * Donuts wider than the garden drop out of the sky. Running is no use: get into the hole. Then the donut
 * bounces once more, so hop as it comes down again.
 */
final class DonutDrop extends Reflex {
    private static final float OUTER = 12;
    private static final int PIECES = 26;

    private Bone donut;
    private int donuts, fall, bounce, slot;
    private float hole;
    private float[][] holes;

    @Override
    protected float yard() {
        return sized(5.5f);
    }

    @Override
    protected void make() {
        donuts = Math.round(stage.option("donuts"));
        hole = stage.option("hole") * size;
        fall = Math.max(19, beat(stage.option("fall-ticks")));
        bounce = Math.max(15, beat(17));
        slot = fall + bounce + 13;
        end = stage.warn() + donuts * slot + 12;
        holes = new float[donuts][];

        donut = bone();
        float middle = (hole + OUTER) / 2, across = OUTER - hole;
        for (Part part : Shapes.ring("honeycomb_block", middle, PIECES, across, 1.3f, 0.65f)) donut.add(part.ghost());
        for (Part part : Shapes.ring("pink_concrete", middle, PIECES, across * 0.82f, 0.45f, 1.5f)) donut.add(part.ghost());
        for (Part part : Shapes.ring("pink_wool", hole + 0.35f, 14, 0.7f, 0.5f, 1.55f)) donut.add(part.ghost());
        String[] sweets = {"yellow_concrete", "light_blue_concrete", "lime_concrete", "white_concrete", "purple_concrete"};
        for (int i = 0; i < 40; i++) {
            double a = i * 2.4;
            float out = hole + 0.9f + (i % 7) * (across - 1.8f) / 7;
            donut.add(FluffyShapes.box(sweets[i % sweets.length], sin(a) * out, 1.83f, cos(a) * out, 0.22f, 0.18f, 0.75f)
                    .rotY(i * 1.3));
        }
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Get in the hole, then hop the bounce!", 0xFF7AB6);
        int k = Math.max(0, Math.min(donuts - 1, (t - stage.warn()) / slot));
        int d = t - stage.warn() - k * slot;
        if (t >= stage.warn() && d == 0) {
            float[] prey = aim(stage.target, 0.2f);
            float[] spot = null;
            for (int i = 0; i < 12 && spot == null; i++) {
                double a = stage.random.nextFloat() * Math.PI * 2;
                float far = hole + 0.9f + stage.random.nextFloat() * 0.8f;
                float x = prey[0] + sin(a) * far, z = prey[1] + cos(a) * far;
                if (Math.hypot(x, z) <= yard() - 1.2f) spot = new float[]{x, z};
            }
            if (spot == null) {
                float out = Math.max(0.1f, (float) Math.hypot(prey[0], prey[1]));
                float in = Math.max(0, out - hole - 1.2f) / out;
                spot = new float[]{prey[0] * in, prey[1] * in};
            }
            holes[k] = spot;
            plan(t + fall, t + fall + 3,
                    new Hit.Sector(spot[0], spot[1], hole, OUTER + 1, (float) -Math.PI, (float) Math.PI, 0, 3));
            plan(t + fall + bounce, t + fall + bounce + 3, new Hit.Circle(spot[0], spot[1], OUTER + 1, 0, 0.55f));
            f.sound("entity.firework_rocket.launch", spot[0], 6, spot[1], 3f, 0.5f);
        }
        float[] at = holes[k];
        if (at == null || t >= stage.warn() + donuts * slot) {
            f.bone(donut).hide();
            return;
        }
        float y;
        if (d < fall) {
            float p = d / (float) fall;
            y = 16 * (1 - p * p);
        } else if (d < fall + bounce) {
            y = sin(Math.PI * (d - fall) / bounce) * 3.2f;
        } else {
            y = -2.5f * smooth((d - fall - bounce - 4) / 8f);
        }
        f.bone(donut).at(at[0], y, at[1]).rotY(t * 0.02);
        if (d < fall && t % 3 == 0) {
            ring(f, 0x5CFF7A, at[0], 0.15f, at[1], hole - 0.15f, 16);
            f.particle("END_ROD", at[0], 0.4f, at[1], 3, 0.2f);
        }
        if (d < fall && d % 6 == 0) f.sound("block.note_block.flute", at[0], 2, at[1], 2f, 1.8f - d * 0.03f);
        if (d == fall || d == fall + bounce) {
            f.sound("block.honey_block.break", at[0], 0.5f, at[1], 4f, 0.5f);
            f.sound("entity.generic.explode", at[0], 0.5f, at[1], 2f, d == fall ? 0.8f : 1.3f);
            for (int i = 0; i < 20; i++) {
                double a = Math.PI * 2 * i / 20;
                f.particle("POOF", at[0] + sin(a) * (hole + 1.4f), 0.3f, at[1] + cos(a) * (hole + 1.4f), 4, 0.6f);
                FluffyShapes.confetti(f, at[0] + sin(a) * (hole + 3.5f), 0.4f, at[1] + cos(a) * (hole + 3.5f), 0.8f, 1);
            }
        }
    }
}
