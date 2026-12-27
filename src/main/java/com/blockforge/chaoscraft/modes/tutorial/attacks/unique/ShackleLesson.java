package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The lesson on Chain's shackles: a padded practice chain clips on and a winch reels you toward its
 * padded ball. Lean away and punch the three padlocks that keep the shackle shut.
 */
class ShackleLesson extends LessonJob {
    private static final float WINCH = 7.5f;

    private final Tasks.WeakPoints locks = new Tasks.WeakPoints();
    private final float[][] posts = new float[3][];
    private Bone frame, drum, tether, ball;
    private Bone[] stands, padlocks;
    private float pull, swing, phase;
    private int health, open;

    @Override
    protected void make() {
        health = Math.round(stage.option("lock-health"));
        pull = stage.option("reel") * Math.min(1.3f, stage.speed());
        swing = 0.06f * stage.speed();
        phase = stage.random.nextFloat() * 6.28f;
        stands = new Bone[3];
        padlocks = new Bone[3];
        for (int i = 0; i < 3; i++) {
            posts[i] = polar(Math.PI + (i - 1) * 1.75, 7.5f);
            locks.add("lock" + i, posts[i][0], 1.4f, posts[i][1], 0.7f, health);
            stands[i] = bone();
            stands[i].add(School.box("stripped_oak_log", 0, 0.5f, 0, 0.4f, 1.0f, 0.4f));
            stands[i].add(School.box("white_wool", 0, 0.1f, 0, 1.1f, 0.2f, 1.1f));
            padlocks[i] = bone();
            padlocks[i].add(School.box("gold_block", 0, 0, 0, 0.75f, 0.65f, 0.4f));
            padlocks[i].add(School.box("black_concrete", 0, -0.02f, 0.21f, 0.14f, 0.24f, 0.02f));
            for (int side = -1; side <= 1; side += 2) {
                padlocks[i].add(School.box("iron_block", side * 0.24f, 0.5f, 0, 0.14f, 0.4f, 0.14f));
            }
            padlocks[i].add(School.box("iron_block", 0, 0.75f, 0, 0.62f, 0.14f, 0.14f));
        }
        frame = bone();
        for (int side = -1; side <= 1; side += 2) {
            frame.add(School.box("stripped_dark_oak_log", side * 1.5f, 1.2f, 0, 0.4f, 2.4f, 0.4f));
            frame.add(School.box("white_wool", side * 1.5f, 1.0f, 0, 0.7f, 1.4f, 0.7f));
            frame.add(School.box("iron_block", side * 1.85f, 1.6f, 0, 0.3f, 0.14f, 0.14f));
            frame.add(School.box("red_concrete", side * 2.0f, 1.35f, 0, 0.14f, 0.6f, 0.14f));
        }
        drum = bone();
        drum.add(School.box("stripped_oak_log[axis=x]", 0, 0, 0, 2.7f, 0.9f, 0.9f));
        drum.add(School.box("stripped_oak_log[axis=x]", 0, 0, 0, 2.6f, 0.89f, 0.89f).rotX(Math.PI / 4));
        for (int i = -2; i <= 2; i++) drum.add(School.box("iron_chain[axis=x]", i * 0.3f, 0.48f, 0, 0.3f, 0.5f, 0.5f));
        tether = bone();
        for (int i = 0; i < 12; i++) {
            tether.add(School.box("iron_chain[axis=z]", 0, 0, (i + 0.5f) / 12f, 0.5f, 0.5f, 1f / 12));
        }
        ball = bone();
        for (Part part : Shapes.orb("red_wool", 0.75f)) ball.add(part.ghost());
        ball.add(School.box("white_wool", 0, 0, 0, 1.5f, 0.22f, 1.5f));
    }

    private float[] ballAt(int t) {
        double a = phase + t * swing;
        return new float[]{sin(a) * 3.2f, WINCH + cos(a) * 3.2f};
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return 3 * (Math.round(stage.option("lock-health")) * 8 + 60) + 120;
    }

    @Override
    protected String task() {
        return "Lesson: shackles. Break the padlocks";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (Actor actor : stage.actors) {
            float dx = -actor.pos.x;
            float dz = WINCH - actor.pos.z;
            float away = (float) Math.hypot(dx, dz);
            if (t % 3 == 0 && away > 0.6f) {
                f.push(actor.pos.x, actor.pos.z, 0.05f, dx / away * pull, 0, dz / away * pull);
            }
        }
        int broken = 0;
        for (int i = 0; i < 3; i++) if (locks.broken("lock" + i)) broken++;
        if (broken > open) {
            open = broken;
            f.sound("block.iron_door.open", 0, 1, WINCH, 3f, 1.4f);
            if (open < 3) f.notice("A lock gives way, " + (3 - open) + " to go", GOOD);
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Circle(0, WINCH, fit(1.9f), 0, 4));
        float[] b = ballAt(t);
        hits.add(new Hit.Circle(b[0], b[1], fit(0.8f), 0, 2.2f));
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        locks.strike(id, now);
    }

    @Override
    protected boolean done() {
        return locks.allBroken();
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(frame).at(0, -down, WINCH);
        f.bone(drum).at(0, 1.7f - down, WINCH).rotX(succeeded() ? 0 : t * 0.15);
        for (int i = 0; i < 3; i++) {
            float x = posts[i][0];
            float z = posts[i][1];
            float yaw = (float) Math.atan2(-x, -z);
            f.bone(stands[i]).at(x, -down, z).rotY(yaw);
            if (locks.broken("lock" + i)) hide(f, padlocks[i]);
            else f.bone(padlocks[i]).at(x, 1.4f - down + sin(t * 0.12 + i) * 0.08f, z).rotY(yaw);
        }
        float[] b = ballAt(t);
        f.bone(ball).at(b[0], 0.9f - down, b[1]).rotY(t * 0.2);
        Actor p = stage.target;
        if (!succeeded() && t >= stage.warn() && t < deadline()) {
            float dx = -p.pos.x;
            float dz = WINCH - p.pos.z;
            float length = (float) Math.hypot(dx, dz);
            f.bone(tether).at(p.pos.x, 1.0f, p.pos.z).rotY(Math.atan2(dx, dz)).scale(1, 1, length);
            if (t % 12 == 0) f.sound("block.chain.step", p.pos.x, 1, p.pos.z, 1.6f, 0.7f);
            if (t % 4 == 0) f.particle("CRIT", b[0], 0.9f, b[1], 2, 0.4f);
        } else {
            hide(f, tether);
        }
        if (!succeeded() && t < deadline()) locks.declare(f);
        if (t == stage.warn()) f.sound("block.chain.place", p.pos.x, 1, p.pos.z, 3f, 0.6f);
        if (passed(t)) {
            f.notice("Shackle off! In Chain, three of those haul you away", GOOD);
            starAll(f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        return locks.coach(me, "Punch the padlocks, and lean away from the winch");
    }
}
