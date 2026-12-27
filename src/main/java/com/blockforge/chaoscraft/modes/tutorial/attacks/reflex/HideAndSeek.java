package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;

import java.util.List;

/**
 * Hide and seek with rules of its own: while the seeker counts you must not peek at them, and once
 * they shout "coming!" you must not take your eyes off them.
 */
class HideAndSeek extends Drill {
    private static final float FAR = 7.5f, NEAR = 4.4f;
    private static final int TURN_TIME = 18;

    private Bone seeker, peek, rest, chest;
    private final Bone[] numbers = new Bone[3];
    private double[] spots;
    private int rounds, count, watch, cycle;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        count = beat(stage.option("count-ticks"), 22);
        watch = beat(stage.option("watch-ticks"), 22);
        cycle = TURN_TIME + count + TURN_TIME + watch;
        spots = new double[rounds];
        double way = stage.random.nextBoolean() ? 1 : -1;
        for (int i = 1; i < rounds; i++) {
            spots[i] = spots[i - 1] + way * (Math.PI / 2 + stage.random.nextDouble() * Math.PI / 2);
        }
        seeker = bone();
        seeker.add(Kit.box("purple_wool", 0, 1.38f, 0, 0.9f, 0.96f, 0.52f));
        seeker.add(Kit.box("stripped_birch_wood", 0, 2.22f, 0, 0.74f, 0.72f, 0.7f));
        seeker.add(Kit.box("orange_wool", 0, 2.66f, 0, 0.84f, 0.2f, 0.8f));
        seeker.add(Kit.box("orange_wool", 0, 2.25f, -0.38f, 0.8f, 0.7f, 0.1f));
        for (int side = -1; side <= 1; side += 2) {
            seeker.add(Kit.box("blue_concrete", side * 0.22f, 0.45f, 0, 0.32f, 0.9f, 0.34f));
            seeker.add(Kit.box("black_concrete", side * 0.22f, 0.08f, 0.08f, 0.36f, 0.16f, 0.5f));
        }
        // Hands over their eyes while counting
        peek = bone();
        for (int side = -1; side <= 1; side += 2) {
            peek.add(Kit.beam("purple_wool", side * 0.55f, 1.75f, 0, side * 0.22f, 2.25f, 0.45f, 0.24f));
            peek.add(Kit.box("stripped_birch_wood", side * 0.2f, 2.3f, 0.45f, 0.3f, 0.3f, 0.14f));
        }
        // Looking for you: eyes wide, arms reaching out
        rest = bone();
        for (int side = -1; side <= 1; side += 2) {
            rest.add(Kit.box("white_concrete", side * 0.18f, 2.32f, 0.37f, 0.22f, 0.2f, 0.04f));
            rest.add(Kit.box("black_concrete", side * 0.18f, 2.32f, 0.4f, 0.1f, 0.12f, 0.03f));
            rest.add(Kit.box("purple_wool", side * 0.6f, 1.6f, 0.45f, 0.26f, 0.28f, 1.0f));
        }
        chest = bone();
        chest.add(Kit.box("stripped_spruce_wood", 0, 0.5f, 0, 1.8f, 1.0f, 1.1f));
        chest.add(Kit.box("red_concrete", 0, 1.12f, 0, 1.9f, 0.26f, 1.2f));
        chest.add(Kit.box("gold_block", 0, 0.9f, 0.6f, 0.3f, 0.36f, 0.1f));
        for (int i = 0; i < 3; i++) {
            numbers[i] = bone();
            Toy.number(numbers[i], i + 1, 0, 0, 0, 0.28f, Toy.BRIGHT[i * 2]);
        }
        yard(Fence.circle(0, 0, 3.5f));
    }

    private int begins(int i) {
        return stage.warn() - TURN_TIME + 4 + i * cycle;
    }

    private int counting(int i) {
        return begins(i) + TURN_TIME;
    }

    private int seeking(int i) {
        return counting(i) + count + TURN_TIME;
    }

    @Override
    public int duration() {
        return begins(rounds) + 26;
    }

    private int round(int t) {
        return Math.max(0, Math.min(rounds - 1, (t - begins(0)) / cycle));
    }

    /** The seeker's place {x, z}: standing still to count, then creeping closer. */
    private float[] place(int t) {
        int i = round(t);
        float out = FAR - clamp01((t - seeking(i)) / (float) watch) * (FAR - NEAR);
        return new float[]{sin(spots[i]) * out, cos(spots[i]) * out};
    }

    @Override
    protected List<Hit> danger(int t) {
        int i = round(t);
        float[] at = place(t);
        if (t >= counting(i) && t < counting(i) + count) return List.of(new Hit.Stare(at[0], at[1], 0, 0, 12));
        if (t >= seeking(i) && t < seeking(i) + watch) return List.of(new Hit.Unseen(at[0], at[1], 0, 0, 12));
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        int i = round(t);
        float[] at = place(t);
        boolean hunting = t >= counting(i) + count && t < begins(i + 1);
        boolean creeping = t > seeking(i) && t < seeking(i) + watch;
        float yaw = (float) Math.atan2(stage.target.pos.x - at[0], stage.target.pos.z - at[1]);
        float bob = creeping ? Math.abs(sin(t * 0.5)) * 0.18f : 0;
        f.bone(chest).at(-6.2f, y, -3).rotY(1.1);
        f.bone(seeker).at(at[0], y + bob, at[1]).rotY(yaw);
        hide(f, peek, rest);
        reveal(f, hunting ? rest : peek).at(at[0], y + bob, at[1]).rotY(yaw);
        for (int n = 0; n < 3; n++) {
            int from = counting(i) + count * (2 - n) / 3, until = counting(i) + count * (3 - n) / 3;
            if (t >= from && t < until) f.bone(numbers[n]).at(at[0], 4.2f, at[1]).rotY(yaw + Math.PI);
            else hide(f, numbers[n]);
            if (t == from) f.sound("block.note_block.cow_bell", at[0], 2, at[1], 4f, 0.8f + n * 0.3f);
        }
        if (t == begins(i)) {
            f.sound("block.note_block.flute", at[0], 2, at[1], 3f, 0.8f);
            f.particle("POOF", at[0], 1, at[1], 20, 0.5f);
            f.notice("Counting... don't peek!", 0xFF5050);
        }
        if (t == counting(i) + count) {
            f.sound("entity.villager.yes", at[0], 2, at[1], 4f, 1.6f);
            f.notice("Coming! Watch them!", 0x50E0FF);
        }
        if (creeping && t % 6 == 0) f.sound("block.wood.hit", at[0], 0, at[1], 2f, 1.3f);
        cheer(t, f);
    }
}
