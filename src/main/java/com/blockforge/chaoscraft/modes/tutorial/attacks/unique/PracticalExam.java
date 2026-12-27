package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The practical exam: every job from the course, one station after another. Break the pots, carry the
 * egg to its nest, stand on the scales and send the ball back, while the examiner stamps at you.
 */
class PracticalExam extends LessonJob {
    private static final float[][] POTS = {{-6.5f, 3.5f}, {-7, -2.5f}};
    private static final float[] EGG = {6.5f, 3.5f}, NEST = {6.5f, -4};
    private static final float[] SCALE = {0, -7.5f};
    private static final float[] MARK_AT = {0, 3.5f};
    private static final float EXAMINER = 11f;

    private final Tasks.WeakPoints pots = new Tasks.WeakPoints();
    private Tasks.Carry egg;
    private Tasks.Charge scale;
    private Tasks.Volley ball;
    private Bone[] jars, lamps;
    private Bone eggBone, nest, plate, examiner;
    private final Drops stamps = new Drops();
    private int task, returns, gap, passedAt = -100;

    @Override
    protected void make() {
        returns = Math.round(stage.option("returns"));
        gap = beat(stage.option("stamp-gap"), 36);
        jars = new Bone[2];
        for (int i = 0; i < 2; i++) {
            pots.add("pot" + i, POTS[i][0], 0.9f, POTS[i][1], 0.7f, 2);
            jars[i] = bone();
            jars[i].add(School.box("terracotta", 0, 0.5f, 0, 0.9f, 1.0f, 0.9f));
            jars[i].add(School.box("terracotta", 0, 1.15f, 0, 0.45f, 0.35f, 0.45f));
            jars[i].add(School.box("orange_terracotta", 0, 1.4f, 0, 0.65f, 0.15f, 0.65f));
        }
        egg = new Tasks.Carry(EGG[0], EGG[1], NEST[0], NEST[1]);
        scale = new Tasks.Charge(SCALE[0], SCALE[1], 1.7f, beat(40, 24));
        eggBone = bone();
        eggBone.add(School.box("white_concrete", 0, 0.35f, 0, 0.6f, 0.7f, 0.6f));
        eggBone.add(School.box("white_concrete", 0, 0.75f, 0, 0.4f, 0.25f, 0.4f));
        nest = bone();
        for (Part part : Shapes.ring("hay_block", 1.0f, 14, 0.4f, 0.45f, 0.22f)) nest.add(part.ghost());
        plate = bone();
        for (Part part : Shapes.disc("iron_block", 1.6f, 0.12f, 0.08f, 4)) plate.add(part.ghost());
        plate.add(School.box("iron_block", 0, 1.3f, -1.9f, 0.25f, 2.6f, 0.25f));
        plate.add(School.box("white_concrete", 0, 2.9f, -1.9f, 1.2f, 1.2f, 0.2f));
        lamps = new Bone[4];
        float[][] at = {{-8.5f, 0.5f}, {8.5f, 0}, {2.8f, -7.5f}, {0, 8}};
        for (int i = 0; i < 4; i++) {
            lamps[i] = bone();
            lamps[i].add(School.box("stripped_oak_log", at[i][0], 1.0f, at[i][1], 0.2f, 2.0f, 0.2f));
            School.sign(lamps[i], (char) ('1' + i), at[i][0], 3.1f, at[i][1], 0.3f, "yellow_concrete");
        }
        examiner = School.teacher(bone(), 1.3f, "black_wool");
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return 400 + returns * 75;
    }

    @Override
    protected String task() {
        return "Practical exam: do all four stations";
    }

    private void start(int station, int t, Frame f) {
        task = station;
        passedAt = t;
        String[] words = {"", "Station 2: carry the egg to the nest", "Station 3: stand on the scales",
                "Station 4: punch the ball back"};
        f.notice(words[station], 0xFFD84A);
        if (station == 3) {
            ball = new Tasks.Volley(0, 2.6f, EXAMINER - 1, MARK_AT[0], MARK_AT[1], t + 34, beat(44, 34), 16);
        }
    }

    @Override
    protected void work(int t, Frame f) {
        if (t == stage.warn() - 30) f.notice("Station 1: break both pots", 0xFFD84A);
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            for (Actor actor : stage.actors) stamps.add(actor.pos.x, actor.pos.z, fit(1.15f), t + 32);
        }
        if (task == 0 && pots.allBroken()) start(1, t, f);
        if (task == 1) {
            egg.update(stage.actors);
            if (egg.delivered()) start(2, t, f);
        }
        if (task == 2) {
            scale.update(stage.actors);
            if (scale.full()) start(3, t, f);
        }
        if (task == 3 && ball.update(f, t)) {
            f.hit(new Hit.Circle(MARK_AT[0], MARK_AT[1], 1.3f, 0, 3));
            f.particle("EXPLOSION", MARK_AT[0], 0.5f, MARK_AT[1], 3, 0.6f);
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        return new ArrayList<>(stamps.hits(t));
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (id.equals(Tasks.Volley.ID)) {
            if (ball != null) ball.strike(now);
        } else {
            pots.strike(id, now);
        }
    }

    @Override
    protected boolean done() {
        return task == 3 && ball.returned() >= returns;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        boolean live = running(t);
        for (int i = 0; i < 2; i++) {
            if (pots.broken("pot" + i)) hide(f, jars[i]);
            else f.bone(jars[i]).at(POTS[i][0], -down, POTS[i][1]);
        }
        if (live && task == 0) pots.declare(f);
        f.bone(nest).at(NEST[0], -down, NEST[1]);
        f.bone(eggBone).at(egg.x(), (egg.held() && !egg.delivered() ? 2.3f : 0) - down, egg.z());
        f.bone(plate).at(SCALE[0], -down, SCALE[1]);
        for (int i = 0; i < 4; i++) f.bone(lamps[i]).at(0, i == task && live ? sin(t * 0.25) * 0.25f : -down - 0.6f, 0);
        Actor p = stage.target;
        f.bone(examiner).at(0, -down, EXAMINER).rotY(Math.atan2(p.pos.x, p.pos.z - EXAMINER));
        if (live && task == 2 && t % 4 == 0) {
            f.warn(new Hit.Circle(SCALE[0], SCALE[1], 1.7f, 0, 2), 0x60FF60);
            f.particle("END_ROD", SCALE[0], 0.4f, SCALE[1], 1 + (int) (scale.fraction() * 8), 0.8f);
        }
        if (live && task == 3) {
            if (t % 4 == 0) f.warn(new Hit.Circle(MARK_AT[0], MARK_AT[1], 1.3f, 0, 2), 0xFFE040);
            if (ball.flying(t)) {
                float[] at = ball.at(t);
                f.prop("ball", "item:slime_ball", at[0], at[1], at[2], t * 25f, 2.4f);
                f.particle("ITEM_SLIME", at[0], at[1], at[2], 3, 0.2f);
            }
        }
        stamps.show(t, f, "red_dye");
        if (t == passedAt && live) f.sound("entity.player.levelup", 0, 2, 0, 2f, 1.5f);
        if (passed(t)) {
            f.notice("Practical passed with honours!", GOOD);
            f.particle("FIREWORK", 0, 5, 0, 60, 3f);
            starAll(f);
        }
        if (succeeded() && t == succeededAt() + 8) starAll(f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (t < stage.warn() - 30) return rest("Listen");
        if (task == 0) return pots.coach(me, "Break the pots");
        if (task == 1) return egg.coach(me, "Pick up the egg", "Into the nest");
        if (task == 2) return me.distanceXZ(SCALE[0], SCALE[1]) < 0.5f ? rest("Stay on") : scale.coach("Stand on the scales");
        return ball.coach(me, t, "Punch it back");
    }
}
