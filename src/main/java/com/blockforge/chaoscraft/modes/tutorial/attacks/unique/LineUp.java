package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Line up by height: tap your fidgeting classmates from the shortest to the tallest. A wrong one and
 * they all wander off again, and the teacher's whistle sends rings across the floor.
 */
class LineUp extends LessonJob {
    private final Tasks.WeakPoints heads = new Tasks.WeakPoints();
    private float[][] places;
    private float[] scale;
    private Bone[] pupils, ticks;
    private Bone teacher;
    private Waves whistles;
    private int count, gap, mistakes, sorted;

    @Override
    protected void make() {
        count = Math.round(stage.option("classmates"));
        gap = beat(stage.option("whistle-gap"), 36);
        whistles = new Waves(0.34f * stage.speed(), 22, 0xFFFFFF);
        double base = stage.random.nextDouble() * Math.PI * 2;
        List<Integer> seats = new ArrayList<>();
        for (int i = 0; i < count; i++) seats.add(i);
        Collections.shuffle(seats, stage.random);
        places = new float[count][];
        scale = new float[count];
        pupils = new Bone[count];
        ticks = new Bone[count];
        for (int rank = 0; rank < count; rank++) {
            places[rank] = polar(base + Math.PI * 2 * seats.get(rank) / count, 6.5f);
            scale[rank] = 0.5f + rank * 0.19f;
            heads.add("pupil" + rank, places[rank][0], 2.0f * scale[rank], places[rank][1], 0.7f, 1);
            pupils[rank] = bone();
            float s = scale[rank];
            String shirt = School.MATS[rank].replace("concrete", "wool");
            for (int k = -1; k <= 1; k += 2) {
                pupils[rank].add(School.box("blue_concrete", k * 0.22f * s, 0.45f * s, 0, 0.32f * s, 0.9f * s, 0.34f * s));
                pupils[rank].add(School.box(shirt, k * 0.6f * s, 1.4f * s, 0, 0.26f * s, 0.8f * s, 0.3f * s));
                pupils[rank].add(School.box("black_concrete", k * 0.17f * s, 2.32f * s, 0.36f * s, 0.12f * s, 0.12f * s,
                        0.04f));
            }
            pupils[rank].add(School.box(shirt, 0, 1.38f * s, 0, 0.9f * s, 0.96f * s, 0.52f * s));
            pupils[rank].add(School.box("stripped_birch_wood", 0, 2.22f * s, 0, 0.74f * s, 0.72f * s, 0.7f * s));
            pupils[rank].add(School.box("brown_wool", 0, 2.64f * s, 0, 0.8f * s, 0.18f * s, 0.76f * s));
            ticks[rank] = bone();
            ticks[rank].add(School.box("lime_concrete", -0.2f, 0, 0, 0.16f, 0.45f, 0.1f).rotZ(0.75));
            ticks[rank].add(School.box("lime_concrete", 0.18f, 0.12f, 0, 0.16f, 0.8f, 0.1f).rotZ(-0.65));
        }
        teacher = School.teacher(bone(), 1.2f, "red_wool");
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return count * 55 + 160;
    }

    @Override
    protected String task() {
        return "Tap them from shortest to tallest";
    }

    private float[] at(int rank, int t) {
        double a = t * 0.035 + rank * 2.1;
        return new float[]{places[rank][0] + sin(a) * 0.5f, places[rank][1] + cos(a) * 0.5f};
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() - 20 && (t - stage.warn() + 20) % gap == 0) whistles.add(0, 10.5f, t + 24);
        for (int rank = 0; rank < count; rank++) {
            float[] p = at(rank, t);
            heads.move("pupil" + rank, p[0], 2.0f * scale[rank], p[1]);
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        return new ArrayList<>(whistles.hits(t));
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (heads.broken(id)) return;
        if (heads.strikeInOrder(id, now)) {
            sorted++;
        } else {
            sorted = 0;
            mistakes++;
        }
    }

    @Override
    protected boolean done() {
        return heads.allBroken();
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        Actor p = stage.target;
        for (int rank = 0; rank < count; rank++) {
            float[] q = at(rank, t);
            boolean placed = heads.broken("pupil" + rank);
            float hop = placed ? 0 : Math.abs(sin(t * 0.2 + rank)) * 0.08f;
            f.bone(pupils[rank]).at(q[0], hop - down, q[1]).rotY(Math.atan2(p.pos.x - q[0], p.pos.z - q[1]));
            if (placed) f.bone(ticks[rank]).at(q[0], 3.0f * scale[rank] + 0.5f, q[1]).rotY(t * 0.08);
            else hide(f, ticks[rank]);
        }
        if (running(t)) heads.declare(f);
        f.bone(teacher).at(0, -down, 10.8f).rotY(Math.PI);
        whistles.show(t, f);
        if (running(t) && t >= stage.warn() - 20 && (t - stage.warn() + 20) % gap == 0) {
            f.sound("block.note_block.flute", 0, 2, 10, 4f, 2f);
        }
        if (passed(t)) {
            f.notice("A perfect line!", GOOD);
            starAll(f);
        }
        if (succeeded() && mistakes == 0 && t == succeededAt() + 8) starAll(f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (t < stage.warn() - 20) return rest("Size them up");
        if (whistles.near(t, me, 5)) return rest("Jump the ring");
        return heads.coach(me, "The shortest one left");
    }
}
