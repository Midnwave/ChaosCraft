package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;
import org.joml.Vector3f;

/**
 * Tickling gives you hiccups. Enormous feathers swing down out of the sky, rocking from side to side as
 * feathers do: read which way each one rocks and get off its line.
 */
final class TickleDrift extends FluffyYard {
    private static final int FEATHERS = 10;

    private Bone[] feathers;
    private final float[][] drift = new float[FEATHERS][];
    private int every, sent;
    private final java.util.Set<java.util.UUID> tickled = new java.util.HashSet<>();

    @Override
    protected float yard() {
        return 10;
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks")) + 40;
    }

    @Override
    protected void make() {
        every = Math.max(9, beat(stage.option("every")));
        feathers = new Bone[FEATHERS];
        String[] soft = {"pink_wool", "light_blue_wool", "yellow_wool", "magenta_wool", "lime_wool"};
        for (int i = 0; i < FEATHERS; i++) {
            Bone b = feathers[i] = bone();
            String colour = soft[i % soft.length];
            b.add(Shapes.beam("bone_block", new Vector3f(0, 0, -1.8f), new Vector3f(0, 0, 1.6f), 0.14f).ghost());
            for (int n = 0; n < 6; n++) {
                float z = -0.9f + n * 0.45f, wide = 0.95f - Math.abs(n - 2.5f) * 0.18f;
                for (int side = -1; side <= 1; side += 2) {
                    b.add(FluffyShapes.box(colour, side * wide / 2, 0, z, wide, 0.08f, 0.4f).rotY(side * 0.35));
                }
            }
        }
    }

    /** Where a feather is over the floor: it swings less and less, and ends on the spot it was meant for. */
    private float[] swing(float[] d, int t) {
        float s = d[4] * sin((d[5] - t) * d[6]);
        return new float[]{d[0] + d[2] * s, d[1] + d[3] * s};
    }

    @Override
    protected void play(int t, Frame f) {
        int end = stage.warn() + Math.round(stage.option("active-ticks"));
        if (t >= stage.warn() - 24 && t < end - 20 && t % every == 0) {
            float x, z;
            if (sent % 2 == 0) {
                float[] spot = aim(stage.actors.get(sent / 2 % stage.actors.size()), 0.5f);
                x = spot[0];
                z = spot[1];
            } else {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float far = 2 + stage.random.nextFloat() * 7;
                x = sin(a) * far;
                z = cos(a) * far;
            }
            double axis = stage.random.nextDouble() * Math.PI * 2;
            int lands = t + Math.max(30, beat(42));
            float[] d = {x, z, sin(axis), cos(axis), stage.option("sway"), lands, 0.14f * stage.speed(), t};
            drift[sent++ % FEATHERS] = d;
            plan(lands - Math.max(8, beat(10)), lands + Math.max(6, beat(8)), tick -> {
                float[] at = swing(d, tick);
                return new Hit.Circle(at[0], at[1], 1.0f * size, 0, 2.2f);
            });
        }
        for (int i = 0; i < FEATHERS; i++) {
            float[] d = drift[i];
            Frame.State feather = f.bone(feathers[i]);
            if (d == null || t > d[5] + beat(8) + 6) {
                feather.hide();
                continue;
            }
            float[] at = swing(d, t);
            float high = clamp01((d[5] - t - 8) / Math.max(1, d[5] - d[7] - 8));
            float rock = cos((d[5] - t) * d[6]) * 0.6f;
            double heading = Math.atan2(d[2], d[3]) + Math.PI / 2;
            feather.at(at[0], 0.7f + high * 8, at[1]).rotY(heading).rotZ(rock).scale(size);
            if (t % 3 == 0 && high < 0.3f) f.dust(0xFFC0E8, at[0], 0.15f, at[1], 3, 0.4f, 1.2f);
            if (t == (int) d[5]) f.sound("entity.parrot.fly", at[0], 1, at[1], 3f, 1.6f);
        }
        // A tickle is a hiccup on top of the knock, once each
        for (Hit hit : at(t)) {
            if (!(hit instanceof Hit.Circle c)) continue;
            for (Actor actor : stage.actors) {
                if (actor.air < 2.2f && actor.distanceXZ(c.x(), c.z()) <= c.radius() + Actor.RADIUS
                        && tickled.add(actor.id)) {
                    Hics.give(f, actor);
                    Hics.hic(f, actor.pos.x, 1.5f, actor.pos.z);
                    f.sound("entity.fox.ambient", actor.pos.x, 1, actor.pos.z, 2f, 2f);
                }
            }
        }
        if (t % 6 == 0) f.particle("CHERRY_LEAVES", 0, 5, 0, 10, 7);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return rehearse(t, me);
    }
}
