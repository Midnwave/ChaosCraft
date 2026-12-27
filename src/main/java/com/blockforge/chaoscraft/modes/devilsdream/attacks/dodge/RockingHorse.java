package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A rocking horse the size of a church rocks its way up and down the nursery. Its runners crush, its
 * nodding head bites the floor, and the only other room is under its belly, ducking.
 */
final class RockingHorse extends DreamScript {
    private static final float RUNNER = 2.4f;
    private static final float SPAN = 12.5f;

    private Bone horse, nursery, shadow;
    private final Bone[] treads = new Bone[2];
    private int passes, first, crossing;
    private float pace;
    private float[] lane;

    @Override
    protected void build() {
        passes = Math.round(stage.option("passes"));
        first = stage.warn();
        pace = stage.speed();
        crossing = Math.round(2 * SPAN / (0.17f * pace));
        lane = new float[passes];

        horse = bone();
        for (int side = -1; side <= 1; side += 2) {
            float x = side * RUNNER;
            for (int i = 0; i < 9; i++) {
                float z = (i - 4) * 0.95f;
                float y = 0.3f + 0.075f * (i - 4) * (i - 4);
                horse.add(Dream.part("crimson_planks", x, y, z, 0.55f, 0.45f, 1.05f).rotX(-(i - 4) * 0.13));
            }
            Dream.beam(horse, "stripped_crimson_stem", x, 0.5f, 2.2f, side * 1.0f, 3.3f, 1.6f, 0.55f);
            Dream.beam(horse, "stripped_crimson_stem", x, 0.5f, -2.2f, side * 1.0f, 3.3f, -1.6f, 0.55f);
        }
        Dream.box(horse, "crimson_stem[axis=z]", 0, 3.5f, 0, 2.4f, 1.9f, 4.8f);
        Dream.box(horse, "red_wool", 0, 4.6f, -0.2f, 2.6f, 0.4f, 2.0f);
        Dream.box(horse, "gold_block", 0, 4.85f, 0.7f, 1.4f, 0.5f, 0.3f);
        Dream.beam(horse, "crimson_stem", 0, 3.9f, 2.0f, 0, 6.0f, 3.4f, 1.2f);
        Dream.box(horse, "crimson_hyphae", 0, 6.2f, 3.9f, 1.3f, 1.3f, 2.2f);
        Dream.box(horse, "bone_block", 0, 5.8f, 5.0f, 1.0f, 0.35f, 0.3f);
        for (int side = -1; side <= 1; side += 2) {
            Dream.box(horse, "shroomlight", side * 0.68f, 6.45f, 4.1f, 0.08f, 0.34f, 0.34f);
            Dream.box(horse, "crimson_hyphae", side * 0.4f, 7.15f, 3.3f, 0.3f, 0.8f, 0.3f);
        }
        for (int i = 0; i < 7; i++) Dream.box(horse, "black_wool", 0, 6.9f - i * 0.42f, 3.0f - i * 0.3f, 0.3f, 0.7f, 0.55f);
        for (int i = 0; i < 4; i++) Dream.box(horse, "black_wool", 0, 3.9f - i * 0.55f, -2.6f - i * 0.3f, 0.8f - i * 0.12f, 0.8f, 0.5f);
        for (int side = 0; side < 2; side++) {
            treads[side] = bone();
            Dream.box(treads[side], "magma_block", 0, 0.1f, 0, 0.75f, 0.16f, 2.8f);
            Dream.box(treads[side], "netherite_block", 0, 0.22f, 0, 0.6f, 0.1f, 2.4f);
        }
        shadow = bone();
        Dream.box(shadow, "purple_stained_glass", 0, 2.45f, 0, 3.4f, 0.1f, 4.6f);
        nursery = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 8; i++) {
                Dream.box(nursery, "stripped_dark_oak_log", side * 7.9f, 0.8f, -7.4f + i * 2.1f, 0.2f, 1.6f, 0.2f);
            }
            Dream.box(nursery, "dark_oak_planks", side * 7.9f, 1.65f, 0, 0.3f, 0.16f, 15.6f);
        }
        hold(Fence.box(0, 0, 7, 7.5f));
    }

    private int passAt(int i) {
        return first + i * (crossing + ticks(8) + rest());
    }

    private int way(int i) {
        return i % 2 == 0 ? 1 : -1;
    }

    /** Which pass is running, or -1 between them. */
    private int passOf(int t) {
        for (int i = 0; i < passes; i++) if (t >= passAt(i) && t <= passAt(i) + crossing) return i;
        return -1;
    }

    private float zOf(int pass, int t) {
        return way(pass) * (-SPAN + 2 * SPAN * (t - passAt(pass)) / crossing);
    }

    private float xOf(int pass, int t) {
        return lane[pass] + 0.5f * sin(t * 0.07f);
    }

    /** Lines a crossing up so that the belly, or one runner or the other, comes right over you. */
    private void aim(int pass) {
        float offset = (stage.random.nextInt(3) - 1) * RUNNER;
        // Where you will be, not where you are: it is no use running for the rail
        float x = Math.max(-7, Math.min(7, stage.target.pos.x + stage.target.velocity.x * 20));
        lane[pass] = Math.max(-4.6f, Math.min(4.6f, x + offset));
        replan();
    }

    private static float rock(int t, float pace) {
        return sin(t * 0.13f * Math.min(1.4f, pace));
    }

    @Override
    public int duration() {
        return passAt(passes - 1) + crossing + 14;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(4);
        int pass = passOf(t);
        if (pass < 0) return hits;
        float x = xOf(pass, t), z = zOf(pass, t), r = rock(t, pace);
        float touch = z + way(pass) * 2.2f * r;
        for (int side = -1; side <= 1; side += 2) {
            hits.add(new Hit.Lane(x + side * RUNNER, touch - 1.4f, x + side * RUNNER, touch + 1.4f, 0.75f, 0, 2.5f));
        }
        hits.add(new Hit.Rect(x, z, 1.55f, 2.3f, 0, 1.65f, 2.5f));
        // The head nods down to the floor at the front of each rock
        hits.add(r > 0.93f ? new Hit.Circle(x, z + way(pass) * 5.2f, 1.5f, 0, 2.5f) : new Hit.Circle(0, -1000, 0, 0, 0));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 16f);
        put(f, nursery, 0, -2 * (1 - rise), 0);
        for (int i = 0; i < passes; i++) if (t == Math.max(1, passAt(i) - 8)) aim(i);
        int pass = passOf(t);
        if (pass < 0) {
            int next = 0;
            while (next < passes - 1 && t > passAt(next) + crossing) next++;
            boolean done = t > passAt(passes - 1) + crossing;
            Frame.State waiting = put(f, horse, xOf(next, t), 0, -way(next) * SPAN).rotY(way(next) > 0 ? 0 : PI);
            if (done) waiting.hide();
            hide(f, treads);
            f.bone(shadow).hide();
        } else {
            float x = xOf(pass, t), z = zOf(pass, t), r = rock(t, pace);
            float yaw = way(pass) > 0 ? 0 : PI;
            float tip = 0.17f * r;
            // Rolling on its runners: the contact point runs forward and back as it tips
            put(f, horse, x, 0.05f + Math.abs(tip) * 0.4f, z).rotY(yaw).rotX(tip);
            float touch = z + way(pass) * 2.2f * r;
            for (int side = 0; side < 2; side++) put(f, treads[side], x + (side * 2 - 1) * RUNNER, 0, touch);
            put(f, shadow, x, 0, z);
            if (r > 0.93f && rock(t - 1, pace) <= 0.93f) {
                f.sound("entity.horse.angry", x, 4, z, 3, 0.5f);
                f.sound("block.anvil.land", x, 0, z + way(pass) * 5.2f, 2, 0.6f);
                f.particle("CLOUD", x, 0.2f, z + way(pass) * 5.2f, 18, 0.9f);
            }
            if (t % 6 == 0) f.sound("block.wood.break", x, 0.4f, touch, 3, 0.5f);
            if (t % 2 == 0) f.particle("LAVA", x + RUNNER, 0.3f, touch, 2, 0.3f);
            if (t % 2 == 1) f.particle("LAVA", x - RUNNER, 0.3f, touch, 2, 0.3f);
        }
        for (int i = 0; i < passes; i++) {
            if (t == passAt(i) - 16 || i == 0 && t == 4) {
                f.sound("entity.horse.ambient", 0, 4, -way(i) * 10, 4, 0.5f);
                f.notice("It rocks your way: duck under its belly or get wide of the runners", 0xE05040);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return steer(t, me, "Stay off the runners");
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
