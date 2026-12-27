package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A frozen bell tolls and everyone in earshot turns brittle. A ring of frost round each player is as wide
 * as their frostbite makes it, and when the bell sounds it must touch nothing: no statue and no other ring.
 * The statues slide to new places after every toll.
 */
public class BrittleToll extends FrostJob {
    private static final int SPOTS = 6, STATUES = SPOTS + 1;
    private static final float RING = 7;

    private int tolls, gap, clean;
    private float[] turns;
    private final Bone[] statues = new Bone[STATUES];
    private Bone bell, clapper, tower;

    @Override
    protected void make() {
        tolls = Math.round(stage.option("tolls"));
        gap = Math.max(70, Math.round(stage.option("toll-gap") / stage.speed()));
        turns = new float[tolls + 2];
        float turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < turns.length; i++) {
            turns[i] = turn;
            // Half a step round, so where you stood is where a statue comes to rest
            turn += (stage.random.nextBoolean() ? 1 : -1) * (float) (Math.PI / SPOTS);
        }
        for (int i = 0; i < STATUES; i++) {
            Bone statue = statues[i] = bone();
            ColdKit.person(statue, i % 2 == 0 ? "blue_wool" : "cyan_wool");
            ColdKit.shell(statue, 1.1f, 2.3f);
        }
        tower = bone();
        for (int side = -1; side <= 1; side += 2) {
            beam(tower, "spruce_log", side * 2.4f, 0, -1.2f, side * 1.6f, 7, 0, 0.4f);
            beam(tower, "spruce_log", side * 2.4f, 0, 1.2f, side * 1.6f, 7, 0, 0.4f);
        }
        beam(tower, "dark_oak_log", -2.2f, 7, 0, 2.2f, 7, 0, 0.5f);
        bell = bone();
        box(bell, "gold_block", 0, -0.5f, 0, 0.9f, 0.5f, 0.9f);
        box(bell, "gold_block", 0, -1.1f, 0, 1.3f, 0.8f, 1.3f).rotY(Math.PI / 4);
        box(bell, "raw_gold_block", 0, -1.7f, 0, 1.8f, 0.45f, 1.8f);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + 0.78;
            icicle(bell, sin(a) * 0.8f, -1.9f, cos(a) * 0.8f, 0.7f, 0.22f);
        }
        clapper = bone();
        box(clapper, "iron_block", 0, -2.1f, 0, 0.3f, 0.7f, 0.3f);
    }

    @Override
    protected int window() {
        // The gaps are already timed for the speed
        return Math.round(((tolls + 1) * gap + 20) * stage.speed());
    }

    @Override
    protected String task() {
        return "When the bell tolls, let your frost ring touch no statue and no other ring";
    }

    @Override
    protected float yardRadius() {
        return 14;
    }

    private int tollAt(int i) {
        return stage.warn() + (i + 1) * gap;
    }

    private int next(int t) {
        for (int i = 0; i < turns.length; i++) if (t <= tollAt(i)) return i;
        return turns.length - 1;
    }

    private float[] spot(int toll, int i) {
        float a = turns[toll] + (float) (i * Math.PI * 2 / SPOTS);
        return new float[]{sin(a) * RING, cos(a) * RING};
    }

    /** The first statue never leaves the middle; the others stand between the open places. */
    private float[] statue(int toll, int i) {
        if (i == 0) return new float[]{0, 0};
        float a = turns[toll] + (float) ((i - 0.5) * Math.PI * 2 / SPOTS);
        return new float[]{sin(a) * RING, cos(a) * RING};
    }

    private float radius(Actor actor) {
        return 1.1f + ColdKit.cold(stage, actor) / 100f;
    }

    private boolean touching(int toll, Actor me) {
        for (int i = 0; i < STATUES; i++) {
            float[] at = statue(toll, i);
            if (me.distanceXZ(at[0], at[1]) < radius(me) + 0.55f) return true;
        }
        for (Actor other : stage.actors) {
            if (other != me && me.distanceXZ(other.pos.x, other.pos.z) < radius(me) + radius(other)) return true;
        }
        return false;
    }

    @Override
    protected void work(int t, Frame f) {
        int i = next(t);
        if (t != tollAt(i)) return;
        boolean all = true;
        for (Actor actor : stage.actors) {
            if (!touching(i, actor)) continue;
            all = false;
            ColdKit.bite(f, actor);
            ColdKit.freeze(f, actor, 8);
            shatter(f, actor.pos.x, 1, actor.pos.z);
        }
        if (all) {
            clean++;
            f.sound("block.amethyst_block.chime", 0, 2, 0, 4f, 1.2f);
        }
    }

    @Override
    protected boolean done() {
        return clean >= tolls;
    }

    @Override
    protected void pose(int t, Frame f) {
        int i = next(t);
        int since = t - (i == 0 ? 0 : tollAt(i - 1));
        float slide = i == 0 ? 1 : smooth(since / 26f);
        float rise = smooth(t / 20f);
        for (int k = 0; k < STATUES; k++) {
            float[] to = statue(i, k), was = i == 0 ? to : statue(i - 1, k);
            float sx = lerp(was[0], to[0], slide), sz = lerp(was[1], to[1], slide);
            f.bone(statues[k]).at(sx, -2.6f * (1 - rise), sz).rotY(heading(-sx, -sz));
            if (slide < 1 && t % 4 == 0) frost(f, sx, 0.2f, sz, 4, 0.5f);
        }
        f.bone(tower).at(0, -7 * (1 - rise), 0);
        int left = tollAt(i) - t;
        float swing = left < 30 && left > 0 ? sin(left * 0.3) * 0.4f : since < 24 ? sin(since * 0.4) * 0.6f * (1 - since / 24f) : 0;
        f.bone(bell).at(0, 7 - 7 * (1 - rise), 0).rotZ(swing);
        f.bone(clapper).at(0, 7 - 7 * (1 - rise), 0).rotZ(swing * 1.8f);
        if (succeeded()) return;
        if (left > 0 && left <= 30 && left % 10 == 0) f.sound("block.note_block.bell", 0, 6, 0, 4f, 0.5f);
        if (left == 0) {
            f.sound("block.bell.use", 0, 6, 0, 6f, 0.6f);
            f.sound("block.bell.resonate", 0, 6, 0, 6f, 0.8f);
            for (int k = 0; k < 16; k++) {
                float[] at = around(k, 16, 9, t);
                frost(f, at[0], 1, at[1], 10, 1.2f);
            }
        }
        if (t % 3 == 0 && t >= stage.warn()) {
            for (Actor actor : stage.actors) {
                dustRing(f, actor.pos.x, actor.pos.z, radius(actor), touching(i, actor) ? 0xFF4444 : 0x66FF99, 18);
            }
        }
        if (t % 40 == 0) f.notice("Toll in " + Math.max(1, (left + 10) / 20), 0x9FE8FF);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        float[] spot = spot(next(t), ColdKit.index(stage, me) % SPOTS);
        return Coach.run(spot[0], spot[1], "Find room for your ring");
    }
}
