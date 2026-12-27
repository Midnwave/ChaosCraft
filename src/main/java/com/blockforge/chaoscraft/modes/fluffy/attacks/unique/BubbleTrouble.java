package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * A kitten in the bath is blowing hiccup bubbles. They float past at ear height, so duck; but on the
 * next "hic" every one of them bursts straight down, so by then do not be under one.
 */
final class BubbleTrouble extends FluffyYard {
    private static final int MOST = 14;

    private Bone tub;
    private final Bone[] bubbles = new Bone[MOST];
    private final float[][] drifting = new float[MOST][];
    private int count, every, rounds, sent;
    private float pace;

    @Override
    protected float yard() {
        return 10;
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("hics")) * gap() + 24;
    }

    private int gap() {
        return Math.max(50, beat(stage.option("hic-every")));
    }

    @Override
    protected void make() {
        count = Math.round(stage.option("bubbles"));
        rounds = Math.round(stage.option("hics"));
        every = gap();
        pace = 0.09f * stage.speed();

        tub = bone();
        FluffyShapes.add(tub, "white_concrete", 0, 0.8f, 0, 4.4f, 1.6f, 2.6f);
        FluffyShapes.add(tub, "light_blue_stained_glass", 0, 1.68f, 0, 3.9f, 0.16f, 2.1f);
        for (int s = -1; s <= 1; s += 2) {
            for (int e = -1; e <= 1; e += 2) FluffyShapes.ball(tub, "gold_block", s * 1.9f, 0.15f, e * 1.0f, 0.3f);
        }
        FluffyShapes.catHead(tub, 2.6f, 0.9f, "orange_wool", "pink_wool", "black_concrete");
        for (int i = 0; i < MOST; i++) {
            bubbles[i] = bone();
            float r = 0.85f * size;
            FluffyShapes.ball(bubbles[i], i % 2 == 0 ? "pink_stained_glass" : "light_blue_stained_glass", 0, 0, 0, r);
            FluffyShapes.add(bubbles[i], "white_concrete", r * 0.35f, r * 0.45f, -r * 0.8f, 0.2f, 0.2f, 0.06f);
        }
    }

    private float[] place(float[] b, int t) {
        float gone = (t - b[4]) * pace;
        return new float[]{b[0] + b[2] * gone, b[1] + b[3] * gone};
    }

    @Override
    protected void play(int t, Frame f) {
        int since = t - stage.warn() + 20;
        if (since >= 0 && since % every == 0 && sent / count < rounds) {
            int pop = t + every - 6;
            for (int i = 0; i < count; i++) {
                float x, z;
                double a = stage.random.nextDouble() * Math.PI * 2;
                float ux = sin(a), uz = cos(a);
                if (i < 2) {
                    // Two that will be right over someone when they burst, the first over the fullest
                    Actor who = i == 0 ? Hics.fullest(stage) : stage.actors.get(sent / count % stage.actors.size());
                    float[] spot = aim(who, 0.3f);
                    x = spot[0] - ux * pace * (pop - t);
                    z = spot[1] - uz * pace * (pop - t);
                } else {
                    float far = 1.5f + stage.random.nextFloat() * 7.5f;
                    double b = stage.random.nextDouble() * Math.PI * 2;
                    x = sin(b) * far;
                    z = cos(b) * far;
                }
                float[] bubble = {x, z, ux, uz, t, pop};
                drifting[sent++ % MOST] = bubble;
                float r = 0.85f * size;
                plan(t + 16, pop, tick -> {
                    float[] at = place(bubble, tick);
                    return new Hit.Circle(at[0], at[1], r, 1.55f, 2.8f);
                });
                float[] end = place(bubble, pop);
                plan(pop, pop + 3, new Hit.Circle(end[0], end[1], r + 0.35f, 0, 3));
            }
            f.sound("block.bubble_column.bubble_pop", 0, 2, 11, 4f, 0.8f);
        }
        float rise = smooth(t / 18f);
        f.bone(tub).at(0, -3 * (1 - rise), 12);
        for (int i = 0; i < MOST; i++) {
            float[] b = drifting[i];
            Frame.State orb = f.bone(bubbles[i]);
            if (b == null || t >= b[5]) {
                orb.hide();
            } else {
                float[] at = place(b, t);
                float grow = smooth((t - b[4]) / 14f);
                float high = 2.15f + sin(t * 0.15 + i) * 0.08f;
                // Shivers just before it goes
                float shiver = b[5] - t < 16 ? sin(t * 2.4) * 0.12f : 0;
                orb.at(at[0] + shiver, high, at[1]).rotY(t * 0.03).scale(grow);
                if (t % 4 == 0) f.dust(b[5] - t < 16 ? 0xFF3060 : 0x60D0FF, at[0], 0.12f, at[1], 3, 0.35f, 1.1f);
                if (t == (int) b[5] - 18 && i % count == 0) {
                    f.sound("entity.fox.sniff", 0, 2, 11, 4f, 1.6f);
                    f.notice("hic... get out from under them!", 0xFF9AD5);
                }
            }
            if (b != null && t == (int) b[5]) {
                float[] at = place(b, t);
                if (i % count == 0) Hics.hic(f, 0, 3, 11);
                f.sound("entity.puffer_fish.blow_out", at[0], 1, at[1], 2f, 1.8f);
                f.particle("SPLASH", at[0], 0.6f, at[1], 30, 0.8f);
                f.particle("BUBBLE_POP", at[0], 1.6f, at[1], 16, 0.8f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return rehearse(t, me);
    }
}
