package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyZone;

import java.util.ArrayList;
import java.util.List;

/**
 * The library shelves have come off their brakes. Whole walls of books roll across the room, each with
 * one gap to slip through, from one side and then another.
 */
class RollingShelves extends ToyZone {
    private static final float HALF = 7.5f;
    private static final float FAR = 10.5f;
    private static final float THICK = 0.55f;
    private static final int PIECES = 16;
    private static final int POOL = 4;

    private Bone room;
    private Bone[][] walls;
    private int waves, gap;
    private float speed, opening;
    private int[] side;
    private float[] hole;

    @Override
    protected void build() {
        rail(Fence.box(0, 0, HALF, HALF));
        waves = Math.round(stage.option("walls"));
        speed = Math.min(0.26f, stage.option("roll-speed") * stage.speed());
        // Slow walls come further apart, so there are never too many crossing the room at once
        gap = Math.max(beat(stage.option("gap-ticks"), 40), Math.round(HALF * 1.5f / speed));
        opening = stage.option("gap-width");
        side = new int[waves];
        hole = new float[waves];
        int last = stage.random.nextInt(4);
        float at = stage.random.nextFloat() * 6 - 3;
        for (int i = 0; i < waves; i++) {
            // Sides take turns between the two directions; each gap is within reach of the last
            last = (i % 2 == 0 ? 0 : 2) + stage.random.nextInt(2);
            side[i] = last;
            float next = at + (stage.random.nextBoolean() ? 1 : -1) * (2.6f + stage.random.nextFloat() * 2.4f);
            if (Math.abs(next) > 5) next = at - Math.signum(next - at) * (2.6f + stage.random.nextFloat() * 1.5f);
            at = Math.max(-5, Math.min(5, next));
            hole[i] = at;
        }

        room = bone();
        for (int k = -1; k <= 1; k += 2) {
            for (int j = -1; j <= 1; j += 2) {
                room.add(Toy.box("stripped_dark_oak_log", k * 9.6f, 2, j * 9.6f, 0.8f, 4, 0.8f));
                room.add(Toy.box("lantern", k * 9.6f, 4.4f, j * 9.6f, 0.8f, 0.8f, 0.8f));
            }
        }
        walls = new Bone[POOL][PIECES];
        for (int w = 0; w < POOL; w++) {
            for (int i = 0; i < PIECES; i++) {
                Bone piece = bone();
                piece.add(Toy.box("bookshelf", 0, 0.95f, 0, 0.98f, 1.9f, 0.9f));
                piece.add(Toy.box("dark_oak_planks", 0, 2.0f, 0, 1.0f, 0.2f, 1.0f));
                walls[w][i] = piece;
            }
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    private int start(int i) {
        return stage.warn() + i * gap;
    }

    private int crossing() {
        return (int) Math.ceil(FAR * 2 / speed);
    }

    @Override
    public int duration() {
        return start(waves - 1) + crossing() + 30;
    }

    /** How far wall {@code i} has got: -FAR to +FAR along its way. */
    private float along(int i, int t) {
        return -FAR + (t - start(i)) * speed;
    }

    private boolean rolling(int i, int t) {
        return t >= start(i) && along(i, t) <= FAR;
    }

    /** A spot on wall {@code i}: {@code across} along the wall, {@code on} along its travel. */
    private float[] spot(int i, float across, float on) {
        return switch (side[i]) {
            case 0 -> new float[]{across, on};
            case 1 -> new float[]{across, -on};
            case 2 -> new float[]{on, across};
            default -> new float[]{-on, across};
        };
    }

    private Hit.Lane stretch(int i, float from, float to, float on) {
        float[] a = spot(i, from, on);
        float[] b = spot(i, to, on);
        return new Hit.Lane(a[0], a[1], b[0], b[1], THICK, 0, 3);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < waves; i++) {
            if (!rolling(i, t)) continue;
            float on = along(i, t);
            float low = hole[i] - opening / 2;
            float high = hole[i] + opening / 2;
            // The ends of a lane are round, so they stop short of the gap
            hits.add(stretch(i, -HALF - 0.5f, low - THICK, on));
            hits.add(stretch(i, high + THICK, HALF + 0.5f, on));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(room).at(0, -down, 0);
        boolean[] used = new boolean[POOL];
        for (int i = 0; i < waves; i++) {
            int w = i % POOL;
            boolean coming = t >= start(i) - 26 && t < start(i);
            if (!rolling(i, t) && !coming) continue;
            used[w] = true;
            float on = coming ? -FAR : along(i, t);
            float rise = coming ? 1 - (start(i) - t) / 26f : 1;
            for (int k = 0; k < PIECES; k++) {
                float across = -7.5f + k;
                if (Math.abs(across - hole[i]) < opening / 2 + 0.4f) {
                    f.bone(walls[w][k]).hide();
                    continue;
                }
                float[] p = spot(i, across, on);
                float wobble = sin(t * 0.7 + k) * 0.02f;
                f.bone(walls[w][k]).at(p[0], (rise - 1) * 2.4f + wobble, p[1]).rotY(side[i] >= 2 ? Math.PI / 2 : 0);
            }
            if (coming && t % 4 == 0) {
                float[] mouth = spot(i, hole[i], -HALF);
                float[] far = spot(i, hole[i], HALF);
                // The gap's path is shown in green, the wall itself in the usual red
                f.warn(new Hit.Lane(mouth[0], mouth[1], far[0], far[1], opening / 2 - 0.2f, 0, 0.1f), 0x50E060);
            }
            if (t == start(i) - 20) f.sound("block.wooden_door.open", spot(i, 0, -HALF)[0], 1, spot(i, 0, -HALF)[1], 4f, 0.5f);
            if (!coming && t % 6 == 0) {
                float[] a = spot(i, -5 + (t / 6 % 3) * 5, on);
                f.particle("POOF", a[0], 0.2f, a[1], 4, 0.5f);
                if (t % 12 == 0) {
                    f.particle("ENCHANT", a[0], 2.6f, a[1], 8, 0.6f);
                    f.sound("block.barrel.close", a[0], 1, a[1], 2f, 0.6f);
                }
            }
        }
        for (int w = 0; w < POOL; w++) {
            if (used[w]) continue;
            for (Bone piece : walls[w]) f.bone(piece).hide();
        }
        if (t == duration() - 24) f.notice("Shhh. Quiet in the library again", 0x80FF80);
        cheer(t, f);
    }
}
