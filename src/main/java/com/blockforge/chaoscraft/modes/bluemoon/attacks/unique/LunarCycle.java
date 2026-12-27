package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The month has stuck. The sky shows tonight's moon and the stones round the yard show the nights that
 * follow, all out of order: punch them in the order the moon would pass through them.
 */
final class LunarCycle extends MoonJob {
    private static final float OUT = 8.5f;
    private static final String[] NAMES = {"New Moon", "Waxing Crescent", "First Quarter", "Waxing Gibbous",
            "Full Moon", "Waning Gibbous", "Last Quarter", "Waning Crescent"};
    /** Which of six strips of a face are lit, 0 the leftmost as you look at it. */
    private static final int[][] LIT = {{}, {5}, {3, 4, 5}, {1, 2, 3, 4, 5}, {0, 1, 2, 3, 4, 5},
            {0, 1, 2, 3, 4}, {0, 1, 2}, {0}};

    private final Tasks.WeakPoints points = new Tasks.WeakPoints();
    private final List<float[]> stones = new ArrayList<>();
    private final Bone[] falling = new Bone[4];
    private Bone[] pillars, glows;
    private Bone sky, hand;
    private float[][] spots;
    private int count, tonight, rockGap, nextRock, wrongAt = -100;
    private float start, pace;
    private boolean punished;
    private Actor blame;

    @Override
    protected void make() {
        count = Math.round(stage.option("stones"));
        rockGap = ticks(stage.option("rock-gap-ticks"), 22);
        nextRock = stage.warn() + 24;
        tonight = stage.random.nextInt(8);
        start = stage.random.nextFloat() * TAU;
        // Always quicker than a creep, so nobody is stuck under it
        pace = (stage.random.nextBoolean() ? 1 : -1) * 0.032f * stage.option("beam-speed")
                * clamp(stage.speed(), 0.9f, 1.4f);
        float turn = stage.random.nextFloat() * TAU;
        int[] seats = new int[count];
        for (int i = 0; i < count; i++) seats[i] = i;
        for (int i = count - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = seats[i];
            seats[i] = seats[j];
            seats[j] = swap;
        }
        spots = new float[count][];
        pillars = new Bone[count];
        glows = new Bone[count];
        for (int i = 0; i < count; i++) {
            spots[i] = around(seats[i], count, OUT, turn);
            points.add("phase" + i, spots[i][0], 1.8f, spots[i][1], 0.9f, 1);
            pillars[i] = bone();
            pillars[i].add(box("polished_deepslate", 0, 0.4f, 0.1f, 1.5f, 0.8f, 0.9f));
            pillars[i].add(box("deepslate_tiles", 0, 2f, 0.15f, 2.1f, 2.4f, 0.35f));
            face(pillars[i], (tonight + 1 + i) % 8, 0, 2f, -0.08f, 1.8f);
            glows[i] = bone();
            ring(glows[i], "gold_block", 1.5f, 18, 0.14f, 0.08f, 0.08f);
        }
        sky = bone();
        face(sky, tonight, 0, 0, 0, 5f * stage.size());
        ring(sky, "light_blue_stained_glass", 0.1f, 4, 0.1f, 0.1f, 0);
        hand = bone();
        hand.add(box("white_stained_glass", 0, 2.05f, 7.35f, 0.45f, 0.45f, 7.7f));
        hand.add(box("sea_lantern", 0, 2.05f, 7.35f, 0.16f, 0.16f, 7.7f));
        hand.add(box("iron_chain", 0, 2.05f, 1.95f, 0.2f, 0.2f, 3.1f));
        hand.add(box("calcite", 0, 1f, 0, 0.8f, 2f, 0.8f).rotY(PI / 4));
        for (int i = 0; i < falling.length; i++) {
            falling[i] = bone();
            orb(falling[i], "end_stone", 0.65f, 0, 0, 0);
        }
    }

    /** An upright moon showing one night of the month, its lit side as seen from the -z side. */
    private static void face(Bone bone, int phase, float x, float y, float z, float width) {
        float strip = width / 6;
        boolean[] lit = new boolean[6];
        for (int i : LIT[phase]) lit[i] = true;
        for (int i = 0; i < 6; i++) {
            float off = (i - 2.5f) / 3;
            float tall = width * (float) Math.sqrt(Math.max(0.12f, 1 - off * off));
            // Someone facing +z has -x on their right
            bone.add(box(lit[i] ? "sea_lantern" : "black_concrete", x + (2.5f - i) * strip, y, z,
                    strip * 1.02f, tall, 0.16f));
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return Math.round((count * 100 + 200) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Tonight is " + NAMES[tonight] + ". Punch the nights that follow, in order";
    }

    private float angle(int t) {
        return start + pace * Math.max(0, t - stage.warn());
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        float a = angle(t);
        // The inner ground is left alone: that close, a creeping player could never get out from under it
        hits.add(new Hit.Lane(sin(a) * 3.5f, cos(a) * 3.5f, sin(a) * 11.2f, cos(a) * 11.2f, 0.6f, 1.55f, 2.6f));
        for (float[] stone : stones) {
            if (t >= stone[0] && t < stone[0] + 3) hits.add(new Hit.Circle(stone[1], stone[2], 1.15f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        points.declare(f);
        if (blame != null) {
            wrongAt = t;
            if (!punished) f.affect(UniqueKit.STATUS, 1, blame.pos.x, blame.pos.z, 0.6f);
            punished = true;
            blame = null;
            f.sound("block.beacon.deactivate", 0, 3, 0, 4f, 0.6f);
            f.notice("The month starts over!", BLOOD);
        }
        if (t >= nextRock) {
            float[] at = UniqueKit.ahead(stage.target, 6, 10.5f);
            stones.add(new float[]{t + 34, at[0], at[1]});
            nextRock = t + rockGap;
            replan();
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        boolean stood = points.health(id) > 0;
        if (points.strikeInOrder(id, now)) return;
        // Punching one already lit is harmless; punching one too soon mends them all
        if (stood) blame = by;
    }

    @Override
    protected boolean done() {
        return points.allBroken();
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(sky).at(0, 9 - 9 * (1 - rise), 13);
        if (t % 6 == 0) dustRing(f, FROST, 0, 9, 13, 3.6f * stage.size(), 18);
        for (int i = 0; i < count; i++) {
            float x = spots[i][0], z = spots[i][1];
            boolean lit = points.broken("phase" + i);
            f.bone(pillars[i]).at(x, -4 * (1 - rise), z).rotY(heading(x, z))
                    .rotZ(t - wrongAt < 14 ? 0.12f * sin(t * 2) : 0);
            if (lit) {
                f.bone(glows[i]).at(x, 0, z).rotY(t * 0.05);
                if (t % 8 == 0) f.particle("END_ROD", x, 3.6f, z, 3, 0.4f);
            } else {
                f.bone(glows[i]).hide();
            }
        }
        for (int i = 0; i < count; i++) {
            if (points.broken("phase" + i) && t % 10 == 0) {
                dustLine(f, GOLD, spots[i][0], 3.4f, spots[i][1], 0, 9, 13, 8);
            }
        }
        float a = angle(t);
        if (succeeded()) f.bone(hand).hide();
        else f.bone(hand).at(0, 6 * (1 - rise), 0).rotY(a);
        int slot = 0;
        for (float[] stone : stones) {
            float left = stone[0] - t;
            if (left < -5 || left > 34 || slot >= falling.length) continue;
            f.bone(falling[slot++]).at(stone[1], Math.max(0.3f, left * 0.4f), stone[2]).rotX(t * 0.3);
            if (left > 0 && t % 5 == 0) dustRing(f, BLOOD, stone[1], 0.15f, stone[2], 1.15f, 12);
            if (left == 0) burst(f, stone[1], 0.3f, stone[2], 1.2f);
        }
        for (int i = slot; i < falling.length; i++) f.bone(falling[i]).hide();
        if (!succeeded() && t > stage.warn() && t % 24 == 0) f.sound("block.note_block.bell", 0, 5, 0, 4f, 0.6f);
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 11, 4);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        return points.coach(me, "Punch the next night");
    }
}
