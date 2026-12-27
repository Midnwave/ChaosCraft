package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * A giant music box whose ballerina bunny whirls long ribbons round the floor. Stand on the winding spot
 * until the tune is wound back up, hopping the low ribbons and ducking the high ones.
 */
final class BallerinaMusicBox extends FluffyJob {
    private static final float BOX_Z = 7;

    private Bone box, lid, dancer, spot, crank;
    private Bone[] ribbons;
    private Tasks.Charge wind;
    private boolean winding;
    private float theta, omega;
    private int count;

    @Override
    protected void make() {
        size = stage.size();
        count = Math.round(stage.option("ribbons"));
        omega = 0.046f * stage.speed() * (stage.random.nextBoolean() ? 1 : -1);
        theta = stage.random.nextFloat() * 6.28f;
        double a = (1.7 + stage.random.nextFloat() * 0.4) * (stage.random.nextBoolean() ? 1 : -1);
        wind = new Tasks.Charge(sin(a) * 5, BOX_Z + cos(a) * 5, 1.7f, beat(stage.option("wind-ticks")));

        box = bone();
        FluffyShapes.add(box, "stripped_cherry_log", 0, 0.7f, 0, 3.4f, 1.2f, 3.4f);
        FluffyShapes.add(box, "gold_block", 0, 0.1f, 0, 3.7f, 0.2f, 3.7f);
        FluffyShapes.add(box, "gold_block", 0, 1.35f, 0, 3.6f, 0.15f, 3.6f);
        FluffyShapes.add(box, "pink_wool", 0, 1.45f, 0, 3.0f, 0.12f, 3.0f);
        for (int i = -1; i <= 1; i++) {
            FluffyShapes.add(box, "amethyst_block", i * 1.1f, 0.7f, -1.72f, 0.4f, 0.4f, 0.08f);
        }
        lid = bone();
        FluffyShapes.add(lid, "stripped_cherry_log", 0, 1.6f, 0, 3.4f, 3.2f, 0.3f);
        FluffyShapes.add(lid, "light_blue_stained_glass", 0, 1.6f, -0.2f, 2.6f, 2.4f, 0.1f);
        FluffyShapes.ring(lid, "gold_block", 0, 1.6f, -0.2f, 0.01f, 4, 0.2f, 0.1f);
        FluffyShapes.add(lid, "gold_block", 0, 3.3f, 0, 3.6f, 0.2f, 0.4f);
        dancer = bone();
        FluffyShapes.bunny(dancer, 1.5f, "white_wool");
        FluffyShapes.disc(dancer, "pink_stained_glass", 0, 0.62f, -0.15f, 1.15f, 0.14f);
        FluffyShapes.disc(dancer, "pink_wool", 0, 0.72f, -0.15f, 0.7f, 0.12f);

        ribbons = new Bone[count];
        for (int i = 0; i < count; i++) {
            Bone r = ribbons[i] = bone();
            boolean low = i % 2 == 0;
            String colour = low ? "pink_wool" : "purple_wool";
            for (int k = 0; k < 8; k++) {
                FluffyShapes.add(r, k % 2 == 0 ? colour : "white_wool", 0, 0, 2.2f + k * 1.1f, 0.3f * size, 0.34f,
                        1.12f);
            }
            for (int side = -1; side <= 1; side += 2) {
                r.add(FluffyShapes.box(colour, side * 0.35f, 0, 10.7f, 0.6f, 0.3f, 0.3f).rotY(side * 0.6));
            }
            int from = i;
            dangers.add(stage.warn(), deadline(), t -> new Hit.Lane(sin(angle(from, t)) * 1.9f,
                    BOX_Z + cos(angle(from, t)) * 1.9f, sin(angle(from, t)) * 11, BOX_Z + cos(angle(from, t)) * 11,
                    0.28f * size, low ? 0 : 1.55f, low ? 0.55f : 2.3f));
        }
        spot = bone();
        FluffyShapes.ring(spot, "gold_block", 0, 0.07f, 0, 1.7f, 18, 0.25f, 0.12f);
        FluffyShapes.disc(spot, "yellow_stained_glass", 0, 0.03f, 0, 1.5f, 0.05f);
        crank = bone();
        FluffyShapes.add(crank, "gold_block", 0, 0, 0, 0.25f, 0.25f, 1.4f);
        for (int end = -1; end <= 1; end += 2) {
            FluffyShapes.ring(crank, "gold_block", 0, 0, end * 0.9f, 0.45f, 10, 0.18f, 0.2f);
        }
    }

    private float angle(int ribbon, int t) {
        return theta + ribbon * 6.2832f / count + (t - stage.warn()) * omega;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round(stage.option("wind-ticks") * 1.9f + 160);
    }

    @Override
    protected String task() {
        return "Wind the box: stand on the golden ring";
    }

    @Override
    protected void work(int t, Frame f) {
        winding = wind.update(stage.actors);
        if (winding && t % 6 == 0) {
            f.sound("block.note_block.chime", wind.x, 1, wind.z, 2f, 0.6f + wind.fraction() * 1.4f);
            f.particle("NOTE", wind.x, 2.4f, wind.z, 1, 0.4f);
        }
    }

    @Override
    protected boolean done() {
        return wind.full();
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 18f);
        float down = -6 * (1 - rise);
        f.bone(box).at(0, down, BOX_Z);
        f.bone(lid).at(0, 1.45f + down, BOX_Z + 1.75f).rotX(lerp((float) -Math.PI / 2, 0.25f, rise));
        float twirl = succeeded() ? (t - succeededAt()) * 0.12f : angle(0, Math.max(stage.warn(), t));
        f.bone(dancer).at(0, 1.5f + down + (succeeded() ? 0 : Math.abs(sin(t * 0.2)) * 0.25f), BOX_Z).rotY(twirl);
        for (int i = 0; i < count; i++) {
            Frame.State ribbon = f.bone(ribbons[i]);
            float height = i % 2 == 0 ? 0.3f : 1.9f;
            float unroll = smooth((t - 4) / (float) Math.max(8, stage.warn() - 4));
            ribbon.at(0, height, BOX_Z).rotY(angle(i, Math.max(stage.warn(), t))).scale(1, 1, unroll);
            if (succeeded() || t >= deadline()) ribbon.hide();
            else if (t % 3 == 0) {
                float a = angle(i, Math.max(stage.warn(), t));
                f.particle("END_ROD", sin(a) * 8, height, BOX_Z + cos(a) * 8, 1, 0.1f);
            }
        }
        f.bone(spot).at(wind.x, 0, wind.z).rotY(t * 0.03);
        f.bone(crank).at(wind.x, 3.2f - 1.0f * wind.fraction(), wind.z).rotY(winding ? t * 0.4 : t * 0.02);
        if (!succeeded()) {
            int lit = Math.round(wind.fraction() * 24);
            for (int i = 0; i < lit; i += 1) {
                double a = Math.PI * 2 * i / 24;
                if (t % 4 == 0) f.dust(0x66FF66, wind.x + sin(a) * 1.3f, 0.25f, wind.z + cos(a) * 1.3f, 1, 0, 1.4f);
            }
            if (t > stage.warn() && t % 8 == 0) {
                float[] tune = {1f, 1.19f, 1.5f, 1.33f, 1.19f, 0.89f};
                f.sound("block.note_block.harp", 0, 3, BOX_Z, 2f, tune[t / 8 % tune.length]);
            }
        } else if ((t - succeededAt()) % 4 == 0) {
            f.particle("NOTE", 0, 5, BOX_Z, 4, 1.5f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        return wind.coach("Stand on the ring");
    }
}
