package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Star grab: ring the school bell to finish whenever you like. Three gold stars lie out on the field,
 * but each one you take makes the paint storm fiercer.
 */
class StarGrab extends LessonJob {
    private static final float BELL = 9f;

    private final Tasks.WeakPoints bell = new Tasks.WeakPoints();
    private final float[][] spots = new float[3][];
    private final boolean[] taken = new boolean[3];
    private Bone frame, gong;
    private Bone[] stars;
    private final Drops paint = new Drops();
    private int grabbed, gap, next, rings, rungAt = -100;

    @Override
    protected void make() {
        rings = Math.round(stage.option("rings"));
        gap = beat(stage.option("splat-gap"), 30);
        bell.add("bell", 0, 2.0f, BELL, 1.0f, rings);
        double side = stage.random.nextBoolean() ? 1 : -1;
        spots[0] = polar(side * 1.9, 5);
        spots[1] = polar(-side * 2.2, 8);
        spots[2] = polar(Math.PI + side * 0.4, 10.5f);
        stars = new Bone[3];
        for (int i = 0; i < 3; i++) {
            stars[i] = bone();
            stars[i].add(School.box("gold_block", 0, 0, 0, 0.7f, 0.7f, 0.16f));
            stars[i].add(School.box("gold_block", 0, 0, 0.001f, 0.7f, 0.7f, 0.16f).rotZ(Math.PI / 4));
        }
        frame = bone();
        for (int k = -1; k <= 1; k += 2) {
            frame.add(School.box("stripped_dark_oak_log", k * 1.5f, 1.9f, 0, 0.35f, 3.8f, 0.35f));
        }
        frame.add(School.box("stripped_dark_oak_log[axis=x]", 0, 3.85f, 0, 3.6f, 0.35f, 0.45f));
        gong = bone();
        gong.add(School.box("gold_block", 0, -0.5f, 0, 0.8f, 0.4f, 0.8f));
        gong.add(School.box("gold_block", 0, -1.1f, 0, 1.1f, 0.8f, 1.1f));
        gong.add(School.box("gold_block", 0, -1.6f, 0, 1.5f, 0.3f, 1.5f));
        gong.add(School.box("polished_blackstone", 0, -1.95f, 0, 0.3f, 0.4f, 0.3f));
        next = stage.warn();
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return 440;
    }

    @Override
    protected String task() {
        return "Ring the bell to finish. Stars if you dare";
    }

    @Override
    protected void work(int t, Frame f) {
        for (int i = 0; i < 3; i++) {
            if (taken[i] || t < stage.warn()) continue;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(spots[i][0], spots[i][1]) <= 1.2f && actor.air < 1.3f) {
                    taken[i] = true;
                    grabbed++;
                    star(f, actor);
                    f.notice("A star! The storm grows fiercer", 0xFFD820);
                    break;
                }
            }
        }
        if (t >= next) {
            for (Actor actor : stage.actors) paint.add(actor.pos.x, actor.pos.z, fit(1.15f), t + 30);
            for (int i = 0; i < grabbed; i++) {
                float[] r = polar(stage.random.nextDouble() * Math.PI * 2, 2 + stage.random.nextFloat() * 8);
                paint.add(r[0], r[1], fit(1.3f), t + 30);
            }
            next = t + Math.max(22, gap - grabbed * 6);
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        return new ArrayList<>(paint.hits(t));
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (bell.strike(id, now)) rungAt = now;
    }

    @Override
    protected boolean done() {
        return bell.allBroken();
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(frame).at(0, -down, BELL);
        int since = t - rungAt;
        f.bone(gong).at(0, 3.7f - down, BELL).rotX(since >= 0 && since < 20 ? sin(since * 0.9) * (1 - since / 20f) * 0.5f : 0);
        if (since == 1) f.sound("block.bell.use", 0, 3, BELL, 5f, 0.9f + (rings - bell.health("bell")) * 0.08f);
        if (running(t) && t >= stage.warn()) bell.declare(f);
        for (int i = 0; i < 3; i++) {
            if (taken[i] || succeeded()) {
                hide(f, stars[i]);
                continue;
            }
            f.bone(stars[i]).at(spots[i][0], 1.0f + sin(t * 0.15 + i) * 0.2f - down, spots[i][1]).rotY(t * 0.1);
            if (t % 7 == i) f.particle("WAX_ON", spots[i][0], 1.4f, spots[i][1], 3, 0.4f);
        }
        paint.show(t, f, "magenta_dye");
        if (running(t) && grabbed > 0 && t % 10 == 0) f.particle("CLOUD", 0, 8, 0, 8 * grabbed, 4f);
        if (passed(t)) f.notice(grabbed == 0 ? "Safe and sound" : "Bell rung with " + grabbed + " in the bag", GOOD);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (t < stage.warn()) return rest("Ready?");
        if (!taken[0]) return Coach.run(spots[0][0], spots[0][1], "One star is worth it");
        return bell.coach(me, "bell", "Ring the bell");
    }
}
