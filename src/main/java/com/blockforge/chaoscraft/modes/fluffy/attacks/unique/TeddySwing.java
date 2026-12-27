package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;
import org.joml.Vector3f;

/**
 * A teddy on a garden swing as tall as a house. Low in the middle (hop it), at ear height at the ends
 * (duck it), and every time the teddy hiccups the whole swing twists round to come at whoever is fullest.
 */
final class TeddySwing extends FluffyYard {
    private static final float TALL = 9;
    private static final float LIFT = 0.1f;

    private Bone frame, seat, teddy, chains;
    private float[] line;
    private int active, twist;
    private float reach, period;

    @Override
    protected float yard() {
        return stage.option("reach") + 0.5f;
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks")) + 24;
    }

    @Override
    protected void make() {
        active = Math.round(stage.option("active-ticks"));
        twist = Math.max(60, beat(stage.option("hic-every")));
        reach = stage.option("reach");
        // Slower than this and the low part could not be cleared in one jump
        period = Math.max(48, Math.min(130, stage.option("period") / stage.speed()));

        line = new float[duration() + 80];
        java.util.Arrays.fill(line, stage.random.nextFloat() * 6.28f);
        float half = 1.7f * size;
        plan(stage.warn(), stage.warn() + active, t -> {
            float out = out(t), a = lineAt(t), high = height(out);
            return new Hit.Rect(sin(a) * out, cos(a) * out, half, 0.55f, a, high, high + 0.75f);
        });

        frame = bone();
        for (int s = -1; s <= 1; s += 2) {
            for (int lean = -1; lean <= 1; lean += 2) {
                frame.add(Shapes.beam("stripped_cherry_log", new Vector3f(s * 4.6f, 0, lean * 2.2f),
                        new Vector3f(s * 3.0f, TALL, 0), 0.4f).ghost());
            }
        }
        frame.add(Shapes.beam("cherry_planks", new Vector3f(-3.4f, TALL, 0), new Vector3f(3.4f, TALL, 0), 0.5f).ghost());
        seat = bone();
        FluffyShapes.add(seat, "red_concrete", 0, 0.2f, 0, 3.4f * size, 0.4f, 1.1f);
        FluffyShapes.add(seat, "yellow_concrete", 0, 0.45f, 0, 3.4f * size, 0.12f, 1.2f);
        teddy = bone();
        FluffyShapes.ball(teddy, "brown_wool", 0, 1.15f, 0, 0.65f);
        FluffyShapes.teddyHead(teddy, 2.25f, 0.55f, "brown_wool", "white_terracotta");
        chains = bone();
        for (int s = -1; s <= 1; s += 2) FluffyShapes.add(chains, "iron_block", s * 1.6f, 0.5f, 0, 0.12f, 1, 0.12f);
    }

    private float lineAt(int t) {
        return line[Math.max(0, Math.min(line.length - 1, t))];
    }

    /** How far along its line the seat is: 0 in the middle. */
    private float out(int t) {
        return reach * sin((t - stage.warn()) * Math.PI * 2 / period + Math.PI / 2);
    }

    private float height(float out) {
        float part = out / reach;
        return LIFT + 1.6f * part * part;
    }

    /** Settled a second ahead, so there is time to see where it is going. */
    private void turnToward(int t, Actor prey) {
        float from = lineAt(t);
        float to = (float) Math.atan2(prey.pos.x, prey.pos.z);
        // A line has no front: take the shorter way round to it
        float turn = (float) Math.IEEEremainder(to - from, Math.PI);
        for (int k = t + 1; k < line.length; k++) {
            line[k] = from + turn * clamp01((k - t - 20) / 20f);
        }
        replan();
    }

    @Override
    protected void play(int t, Frame f) {
        float rise = smooth(t / 20f);
        int since = t - stage.warn();
        if (since >= 0 && since < active - 60 && since % twist == twist - 20) {
            turnToward(t, Hics.fullest(stage));
            f.sound("entity.fox.sniff", 0, 4, 0, 3f, 1.3f);
            f.notice("hic... the swing's going to twist!", 0xFF9AD5);
        }
        float a = lineAt(t), out = out(since < 0 ? stage.warn() : t), high = height(out);
        float x = sin(a) * out, z = cos(a) * out;
        f.bone(frame).at(0, -TALL * (1 - rise), 0).rotY(a);
        f.bone(seat).at(x, high, z).rotY(a);
        f.bone(teddy).at(x, high + 0.3f, z).rotY(a).rotX(out / reach * -0.35f);
        float hang = (float) Math.atan2(out, TALL - high);
        float length = (float) Math.hypot(out, TALL - high - 0.4f);
        f.bone(chains).at(x, high + 0.4f, z).rotY(a).rotX(-hang).scale(1, length, 1);
        if (since > 0 && since < active) {
            if (since % twist == 0 && since < active - 40) {
                Hics.hic(f, x, high + 2, z);
                f.sound("block.chain.break", 0, 6, 0, 3f, 0.6f);
            }
            if (Math.abs(out) < 0.3f * reach && Math.abs(out(t - 1)) >= 0.3f * reach) {
                f.sound("item.trident.riptide_1", 0, 1, 0, 1f, 1.6f);
            }
            if (t % 3 == 0) f.particle("CLOUD", x, high, z, 2, 0.5f);
            // The line it swings along, drawn on the floor
            if (t % 5 == 0) {
                for (float s = -reach; s <= reach; s += 1) {
                    f.dust(0xFF55AA, sin(a) * s, 0.12f, cos(a) * s, 1, 0, 1.1f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return rehearse(t, me);
    }
}
