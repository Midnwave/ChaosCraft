package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * The floor turns to warm bubblegum: stop walking and your shoes stick. Meanwhile a gumball machine
 * lobs gumballs where you are heading, so you have to keep going and keep changing your mind.
 */
final class GumShoes extends Reflex {
    private static final String[] COLOURS = {"pink_concrete", "light_blue_concrete", "lime_concrete",
            "yellow_concrete", "magenta_concrete"};

    private Bone machine, crank;
    private Bone[] balls, splats;
    private int blobs, gap, flight;
    private float splat;
    private float[][] landing;
    private float mouthX, mouthZ;

    @Override
    protected float yard() {
        return sized(6);
    }

    @Override
    protected void make() {
        blobs = Math.round(stage.option("blobs"));
        flight = Math.max(13, beat(14));
        gap = Math.max(16, beat(stage.option("every")));
        splat = stage.option("splat") * size;
        end = stage.warn() + 10 + (blobs - 1) * gap + flight + 24;
        landing = new float[blobs][];
        mouthX = 0;
        mouthZ = yard() + 1.6f;
        dangers.add(stage.warn() + 6, end - 8, new Hit.Idle(0, 0, yard() + 2));

        machine = bone();
        FluffyShapes.add(machine, "red_concrete", 0, 0.7f, 0, 2.2f, 1.4f, 2.2f);
        FluffyShapes.add(machine, "iron_block", 0, 1.55f, 0, 1.5f, 0.35f, 1.5f);
        FluffyShapes.ball(machine, "glass", 0, 3.0f, 0, 1.35f);
        String[] inside = {"pink_wool", "yellow_wool", "lime_wool", "light_blue_wool", "magenta_wool"};
        for (int i = 0; i < 12; i++) {
            float a = i * 2.4f;
            FluffyShapes.ball(machine, inside[i % inside.length], sin(a) * 0.65f, 2.3f + (i % 4) * 0.4f,
                    cos(a) * 0.65f, 0.3f);
        }
        FluffyShapes.add(machine, "red_concrete", 0, 4.45f, 0, 1.2f, 0.4f, 1.2f);
        FluffyShapes.add(machine, "black_concrete", 0, 0.75f, -1.15f, 0.7f, 0.6f, 0.12f);
        crank = bone();
        FluffyShapes.add(crank, "gold_block", 0, 0, 0, 0.9f, 0.18f, 0.18f);
        FluffyShapes.add(crank, "gold_block", 0.45f, 0, -0.15f, 0.26f, 0.26f, 0.26f);
        balls = new Bone[3];
        for (int i = 0; i < balls.length; i++) {
            balls[i] = bone();
            FluffyShapes.ball(balls[i], COLOURS[i], 0, 0, 0, 0.6f);
            FluffyShapes.add(balls[i], "white_concrete", 0.2f, 0.4f, -0.3f, 0.16f, 0.16f, 0.16f);
        }
        splats = new Bone[10];
        for (int i = 0; i < splats.length; i++) {
            splats[i] = bone();
            FluffyShapes.disc(splats[i], COLOURS[i % COLOURS.length], 0, 0, 0, 1, 0.1f);
        }
    }

    private int launch(int i) {
        return stage.warn() + 10 + i * gap;
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Sticky floor! Never stop walking", 0xFF7AC8);
        float rise = -5 * (1 - smooth(t / 16f));
        f.bone(machine).at(mouthX, rise, mouthZ);
        f.bone(crank).at(mouthX, rise + 1.3f, mouthZ - 1.3f).rotZ(t * 0.35);
        if (t == stage.warn()) {
            f.notice("KEEP WALKING", 0xFF4FA0);
            f.sound("block.honey_block.place", 0, 0, 0, 4f, 0.7f);
        }
        if (t >= stage.warn() && t < end - 8 && t % 4 == 0) {
            for (int i = 0; i < 6; i++) {
                double a = stage.random.nextDouble() * Math.PI * 2, r = stage.random.nextDouble() * yard();
                f.dust(0xFF7AC8, (float) (Math.sin(a) * r), 0.08f, (float) (Math.cos(a) * r), 2, 0.3f, 1.4f);
            }
        }
        for (int i = 0; i < blobs; i++) {
            if (t == launch(i)) {
                float[] at = leading(stage.target, flight, 0.4f);
                landing[i] = at;
                plan(t + flight, t + flight + 4, new Hit.Circle(at[0], at[1], splat, 0, 2.2f));
                f.sound("block.dispenser.launch", mouthX, 1, mouthZ, 4f, 0.8f);
                f.sound("block.honey_block.slide", mouthX, 1, mouthZ, 3f, 1.4f);
            }
        }
        for (int b = 0; b < balls.length; b++) {
            Frame.State ball = f.bone(balls[b]).hide();
            for (int i = b; i < blobs; i += balls.length) {
                int s = t - launch(i);
                if (landing[i] == null || s < 0 || s >= flight) continue;
                float p = (s + 1f) / flight;
                ball.visible = true;
                ball.at(lerp(mouthX, landing[i][0], p), lerp(1.2f, 0.4f, p) + sin(Math.PI * p) * 5,
                        lerp(mouthZ, landing[i][1], p)).rotX(s * 0.4).scale(splat / 1.5f);
                mark(t, f, 0xFF4FA0, new Hit.Circle(landing[i][0], landing[i][1], splat, 0, 2.2f));
            }
        }
        for (int n = 0; n < splats.length; n++) {
            Frame.State flat = f.bone(splats[n]).hide();
            for (int i = n; i < blobs; i += splats.length) {
                int s = t - launch(i) - flight;
                if (landing[i] == null || s < 0 || s >= gap * 6) continue;
                flat.visible = true;
                float grow = s < 4 ? (s + 1) / 4f : 1 - smooth((s - gap * 5f) / gap);
                flat.at(landing[i][0], 0.05f + n * 0.004f, landing[i][1]).scale(splat * grow, 1, splat * grow);
                if (s == 0) {
                    f.sound("entity.slime.squish", landing[i][0], 0.3f, landing[i][1], 4f, 0.8f);
                    f.particle("ITEM_SLIME", landing[i][0], 0.4f, landing[i][1], 30, splat * 0.5f);
                    f.dust(0xFF7AC8, landing[i][0], 0.3f, landing[i][1], 40, splat * 0.6f, 1.8f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Circle the yard and turn the other way whenever a new gumball flies
        if (t < stage.warn() - 8 || t >= end - 6) return Coach.NONE;
        int thrown = Math.max(0, Math.floorDiv(t - launch(0), gap) + 1);
        float way = thrown % 2 == 0 ? 1 : -1;
        float ride = Math.min(3.4f, yard() - 1.2f);
        float angle = heading(me.pos.x, me.pos.z) + way * 0.55f;
        float toX = sin(angle) * ride, toZ = cos(angle) * ride;
        for (int i = 0; i < blobs; i++) {
            int s = t - launch(i);
            if (landing[i] == null || s < 0 || s > flight + 3) continue;
            float dx = toX - landing[i][0], dz = toZ - landing[i][1];
            float far = (float) Math.hypot(dx, dz);
            if (far < splat + 0.8f) {
                // Heading into the splat: walk out of it instead
                float ox = me.pos.x - landing[i][0], oz = me.pos.z - landing[i][1];
                float out = (float) Math.hypot(ox, oz);
                if (out < splat + 1.0f) {
                    toX = landing[i][0] + (out < 0.05f ? 1 : ox / out) * (splat + 2.2f);
                    toZ = landing[i][1] + (out < 0.05f ? 0 : oz / out) * (splat + 2.2f);
                }
            }
        }
        float[] to = inside(toX, toZ, 0.4f);
        return Coach.run(to[0], to[1], "Keep walking, change your mind");
    }
}
