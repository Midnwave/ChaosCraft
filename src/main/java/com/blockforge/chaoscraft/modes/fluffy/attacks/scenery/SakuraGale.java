package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * A blossom storm in the cherry garden. Solid walls of petals roar across from side to side, each with
 * one gap in it that drifts as it comes. Get to the gap.
 */
final class SakuraGale extends FluffyYard {
    private static final int WALLS = 3;
    private static final int TUFTS = 24;
    private static final float START = 11.5f;

    private static final class Wall {
        boolean alongX;
        int sign, from;
        float gap, phase;
    }

    private Bone trees;
    private Bone[][] tufts;
    private Wall[] walls;
    private int count, every, travel, made;
    private float pace, gap;

    @Override
    protected float yard() {
        return 10;
    }

    /** A wall is a long walk to get round, so it is shown early. */
    @Override
    protected int lead() {
        return 40;
    }

    @Override
    protected void make() {
        count = Math.round(stage.option("walls"));
        every = Math.max(30, beat(stage.option("every")));
        pace = Math.max(0.16f, Math.min(0.45f, 0.27f * stage.speed()));
        travel = (int) Math.ceil(START * 2 / pace);
        gap = stage.option("gap-width");
        walls = new Wall[count];

        trees = bone();
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            float x = sin(a) * 13, z = cos(a) * 13;
            FluffyShapes.add(trees, "cherry_log", x, 2.0f, z, 0.9f, 4.0f, 0.9f);
            FluffyShapes.ball(trees, "cherry_leaves", x, 5.0f, z, 2.0f);
            FluffyShapes.ball(trees, "pink_wool", x + 1.4f, 4.3f, z + 0.3f, 1.1f);
            FluffyShapes.ball(trees, "cherry_leaves", x - 1.2f, 4.5f, z - 0.7f, 1.3f);
        }
        tufts = new Bone[WALLS][TUFTS];
        String[] petals = {"pink_wool", "cherry_leaves", "pink_stained_glass", "white_wool"};
        for (int w = 0; w < WALLS; w++) {
            for (int i = 0; i < TUFTS; i++) {
                Bone b = bone();
                tufts[w][i] = b;
                String block = petals[(i + w) % petals.length];
                b.add(FluffyShapes.box(block, 0, 0.55f, 0, 0.75f, 0.9f, 0.55f).rotY(i * 0.7));
                b.add(FluffyShapes.box(petals[(i + 2) % petals.length], 0.1f, 1.5f + (i % 3) * 0.2f, 0, 0.5f, 0.6f,
                        0.4f).rotZ(0.6).rotY(i));
            }
        }
    }

    @Override
    public int duration() {
        return stage.warn() + (count - 1) * every + travel + 24;
    }

    /** Where the middle of the gap is, along the wall, at a tick. */
    private float gapAt(Wall wall, int t) {
        return wall.gap + sin((t - wall.from) * 0.045 + wall.phase) * 1.4f;
    }

    private Hit part(Wall wall, int t, boolean left) {
        float at = -wall.sign * (START - (t - wall.from) * pace);
        float middle = gapAt(wall, t);
        float a = left ? -13 : middle + gap / 2;
        float b = left ? middle - gap / 2 : 13;
        float width = 0.6f * size;
        return wall.alongX ? new Hit.Lane(a, at, b, at, width, 0, 2.5f)
                : new Hit.Lane(at, a, at, b, width, 0, 2.5f);
    }

    /** Raises the next wall, its gap somewhere you have to move to. */
    private void raise(int index, int t) {
        Wall wall = new Wall();
        // Turn and turn about, so two walls up at once always cross
        wall.alongX = index % 2 == 0;
        wall.sign = stage.random.nextBoolean() ? 1 : -1;
        wall.from = t;
        wall.phase = stage.random.nextFloat() * 6.28f;
        Actor who = stage.actors.get(index % stage.actors.size());
        float you = wall.alongX ? who.pos.x : who.pos.z;
        float shift = gap / 2 + 1.6f + stage.random.nextFloat() * 2;
        float side = stage.random.nextBoolean() ? 1 : -1;
        if (Math.abs(you + side * shift) > 5) side = -side;
        // Kept toward the middle, where the yard is widest and the gap can be reached from anywhere
        wall.gap = Math.max(-5, Math.min(5, you + side * shift));
        walls[index] = wall;
        plan(t, t + travel, k -> part(wall, k, true));
        plan(t, t + travel, k -> part(wall, k, false));
    }

    @Override
    protected void play(int t, Frame f) {
        float rise = smooth(t / 18f);
        f.bone(trees).at(0, -7 * (1 - rise), 0);
        if (made < count && t >= stage.warn() - 16 + made * every && t > 0) raise(made++, t);
        for (Bone[] wall : tufts) {
            for (Bone tuft : wall) f.bone(tuft).hide();
        }
        for (int i = 0; i < made; i++) {
            Wall wall = walls[i];
            int since = t - wall.from;
            if (since > travel) continue;
            float at = -wall.sign * (START - since * pace);
            float middle = gapAt(wall, t);
            float grow = smooth(since / 12f);
            for (int k = 0; k < TUFTS; k++) {
                float along = -11.5f + k;
                if (Math.abs(along - middle) < gap / 2 + 0.3f) continue;
                float x = wall.alongX ? along : at, z = wall.alongX ? at : along;
                if (Math.hypot(x, z) > 12.5) continue;
                f.bone(tufts[i % WALLS][k]).at(x, sin(t * 0.3 + k) * 0.15f, z)
                        .rotY(wall.alongX ? 0 : Math.PI / 2).scale(size * grow, grow, size * grow);
                if ((k + t) % 9 == 0) f.particle("CHERRY_LEAVES", x, 1.5f, z, 3, 0.5f);
            }
            float x = wall.alongX ? middle : at, z = wall.alongX ? at : middle;
            if (t % 3 == 0 && Math.hypot(x, z) < 11) f.dust(0x7CFF6B, x, 0.15f, z, 4, gap * 0.2f, 1.4f);
            if (since == 0) {
                f.sound("entity.breeze.wind_burst", wall.alongX ? 0 : at, 2, wall.alongX ? at : 0, 3f, 0.7f);
                f.notice("Petal wall: find the gap!", 0xFF7AB8);
            }
            if (since % 14 == 7) f.sound("entity.phantom.flap", x, 1, z, 2f, 1.6f);
        }
        if (t % 5 == 0) f.particle("CHERRY_LEAVES", 0, 5, 0, 14, 7);
    }
}
