package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * The hiccups have got loose over the lemonade. Each one bobs up out of reach and dips again: grab it on
 * the dip. A straw stirs round the pond at your ankles and the fizz erupts under your feet.
 */
final class BottledHics extends FluffyJob {
    private Bone pond, straw, jar;
    private Bone[] bubbles;
    private float[][] at;
    private float[] phase;
    private boolean[] caught;
    private int count, got, every, next;
    private float stir, turn;

    @Override
    protected void make() {
        size = stage.size();
        count = Math.round(stage.option("bubbles"));
        every = Math.max(38, beat(stage.option("fizz-every")));
        next = stage.warn() + 10;
        stir = stage.option("stir") * stage.speed() * (stage.random.nextBoolean() ? 1 : -1);
        turn = stage.random.nextFloat() * 6.28f;

        pond = bone();
        FluffyShapes.disc(pond, "yellow_stained_glass", 0, 0.03f, 0, 9.5f, 0.05f);
        FluffyShapes.ring(pond, "yellow_concrete", 0, 0.1f, 0, 3.4f, 24, 0.3f, 0.16f);
        straw = bone();
        for (int i = 0; i < 9; i++) {
            FluffyShapes.add(straw, i % 2 == 0 ? "red_concrete" : "white_concrete", 0, 0.35f, 3.8f + i * 0.9f, 0.45f,
                    0.45f, 0.9f);
        }
        jar = bone();
        FluffyShapes.add(jar, "glass", 0, 1.1f, 0, 1.8f, 2.2f, 1.8f);
        FluffyShapes.add(jar, "spruce_planks", 0, 2.35f, 0, 1.4f, 0.3f, 1.4f);
        bubbles = new Bone[count];
        at = new float[count][];
        phase = new float[count];
        caught = new boolean[count];
        for (int i = 0; i < count; i++) {
            at[i] = around(i, count, i % 2 == 0 ? 8.2f : 5.5f, turn + 0.3f);
            phase[i] = i * 2.3f;
            bubbles[i] = bone();
            FluffyShapes.ball(bubbles[i], "pink_stained_glass", 0, 0, 0, 0.6f);
            FluffyShapes.add(bubbles[i], "white_concrete", 0.2f, 0.2f, -0.45f, 0.16f, 0.16f, 0.05f);
        }
        dangers.add(stage.warn() + 10, deadline(), t -> {
            double a = turn + (t - stage.warn()) * stir;
            return new Hit.Lane(sin(a) * 3.8f, cos(a) * 3.8f, sin(a) * 11.5f, cos(a) * 11.5f, 0.45f, 0, 0.7f);
        });
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round((count * 90 + 220) * stage.speed());
    }

    @Override
    protected String task() {
        return "Catch the runaway hiccups on the dip";
    }

    private float height(int i, int t) {
        return 1.9f + sin(t * 0.135 + phase[i]) * 1.6f;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (int i = 0; i < count; i++) {
            if (caught[i] || height(i, t) > 1.0f) continue;
            for (Actor actor : stage.actors) {
                if (caught[i] || actor.air > 1.3f || actor.distanceXZ(at[i][0], at[i][1]) > 1.3f) continue;
                caught[i] = true;
                got++;
                if (got % 3 == 0) stage.release(actor);
                f.sound("item.bottle.fill_dragonbreath", at[i][0], 1, at[i][1], 3f, 0.9f + got * 0.1f);
                f.particle("BUBBLE_POP", at[i][0], 1, at[i][1], 30, 0.6f);
                f.notice(got + " / " + count + " bottled", 0x7CFF6B);
            }
        }
    }

    @Override
    protected boolean done() {
        return got >= count;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        if (!succeeded() && t >= next && t < deadline() - 30) {
            // Never quite on the same beat as the bobbing, or one dip could be spoilt every time
            next = t + every + stage.random.nextInt(20);
            float[] spot = aim(stage.target, 0.6f);
            int lands = t + Math.max(18, beat(26));
            dangers.add(lands, lands + 4, new Hit.Circle(spot[0], spot[1], 1.3f * size, 0, 3));
            f.sound("block.bubble_column.upwards_ambient", spot[0], 0, spot[1], 3f, 1.4f);
        }
        f.bone(pond).at(0, -0.2f * (1 - rise), 0);
        double a = turn + Math.max(0, t - stage.warn()) * stir;
        Frame.State stick = f.bone(straw).rotY(a).scale(1, rise, rise);
        if (succeeded()) stick.hide();
        f.bone(jar).at(0, -3 * (1 - rise), 0);
        if (got > 0 && t % 8 == 0) f.dust(0xFF9AD5, 0, 1.2f, 0, got, 0.5f, 1.2f);
        for (int i = 0; i < count; i++) {
            Frame.State orb = f.bone(bubbles[i]);
            if (caught[i]) {
                orb.hide();
                continue;
            }
            float y = height(i, t);
            orb.at(at[i][0], y * rise, at[i][1]).rotY(t * 0.05).scale(size);
            boolean low = y <= 1.0f;
            if (t % 4 == 0) f.dust(low ? 0x7CFF6B : 0x808080, at[i][0], 0.15f, at[i][1], 5, 0.6f, 1.2f);
        }
        for (Hit hit : hazards(t)) {
            if (!(hit instanceof Hit.Circle fizz)) continue;
            f.particle("SPLASH", fizz.x(), 0.5f, fizz.z(), 40, 0.9f);
            f.particle("END_ROD", fizz.x(), 1.5f, fizz.z(), 8, 0.8f);
            f.sound("entity.generic.splash", fizz.x(), 0, fizz.z(), 2f, 1.5f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        int best = -1;
        for (int i = 0; i < count; i++) {
            if (!caught[i] && (best < 0
                    || me.distanceXZ(at[i][0], at[i][1]) < me.distanceXZ(at[best][0], at[best][1]))) {
                best = i;
            }
        }
        return best < 0 ? Coach.NONE : Coach.run(at[best][0], at[best][1], "Wait for the dip");
    }
}
