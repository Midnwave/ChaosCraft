package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The lesson on sticking together: the class trophy only rolls while everybody is with it. Escort it to
 * the plinth as a group, hopping the balls, and whoever has the most stars shares one at the end.
 */
class TrophyPush extends LessonJob {
    private final float[] start = new float[2], plinth = new float[2], at = new float[2], way = new float[2];
    private Bone cart, cup, podium, ring;
    private Bone[] balls;
    private final List<float[]> rolls = new ArrayList<>();
    private float reach, pace, ballSpeed;
    private int gap, stalled;
    private boolean moving;

    @Override
    protected void make() {
        reach = stage.option("huddle-radius");
        pace = 0.09f * stage.speed();
        ballSpeed = 0.4f * Math.max(0.9f, stage.speed());
        gap = beat(stage.option("ball-gap"), 36);
        double a = stage.random.nextDouble() * Math.PI * 2;
        float[] s = polar(a, 6);
        float[] p = polar(a + (stage.random.nextBoolean() ? 2.7 : -2.7), 9);
        start[0] = at[0] = s[0];
        start[1] = at[1] = s[1];
        plinth[0] = p[0];
        plinth[1] = p[1];
        float length = (float) Math.hypot(p[0] - s[0], p[1] - s[1]);
        way[0] = (p[0] - s[0]) / length;
        way[1] = (p[1] - s[1]) / length;

        cart = bone();
        cart.add(School.box("spruce_planks", 0, 0.45f, 0, 1.5f, 0.25f, 1.5f));
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                cart.add(School.box("black_concrete", x * 0.7f, 0.28f, z * 0.55f, 0.18f, 0.55f, 0.55f));
                cart.add(School.box("black_concrete", x * 0.7f, 0.28f, z * 0.55f, 0.17f, 0.54f, 0.54f).rotX(Math.PI / 4));
            }
        }
        cup = bone();
        cup.add(School.box("polished_blackstone", 0, 0.75f, 0, 0.8f, 0.35f, 0.8f));
        cup.add(School.box("gold_block", 0, 1.1f, 0, 0.22f, 0.4f, 0.22f));
        cup.add(School.box("gold_block", 0, 1.75f, 0, 0.9f, 0.9f, 0.9f));
        cup.add(School.box("gold_block", 0, 2.25f, 0, 1.15f, 0.12f, 1.15f));
        for (int x = -1; x <= 1; x += 2) {
            cup.add(School.box("gold_block", x * 0.7f, 1.95f, 0, 0.45f, 0.14f, 0.14f));
            cup.add(School.box("gold_block", x * 0.86f, 1.65f, 0, 0.14f, 0.55f, 0.14f));
            cup.add(School.box("gold_block", x * 0.66f, 1.4f, 0, 0.35f, 0.14f, 0.14f));
        }
        podium = bone();
        for (Part part : Shapes.disc("quartz_block", 1.6f, 0.2f, 0.1f, 4)) podium.add(part.ghost());
        for (int x = -1; x <= 1; x += 2) {
            podium.add(School.box("quartz_pillar", x * 1.9f, 1.5f, 0, 0.45f, 3.0f, 0.45f));
            podium.add(School.box("red_wool", x * 1.9f, 3.3f, 0, 0.9f, 0.5f, 0.12f));
        }
        podium.add(School.box("red_wool", 0, 3.0f, 0, 3.4f, 0.3f, 0.1f));
        ring = bone();
        for (Part part : Shapes.ring("yellow_concrete", 1, 26, 0.04f, 0.05f, 0.06f)) ring.add(part.ghost());
        balls = new Bone[3];
        for (int i = 0; i < balls.length; i++) {
            balls[i] = bone();
            for (Part part : Shapes.orb(School.MATS[i * 2], 0.5f)) balls[i].add(part.ghost());
        }
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return 360;
    }

    @Override
    protected String task() {
        return "Lesson: teamwork. All stay by the trophy";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            int side = stage.random.nextBoolean() ? 1 : -1;
            // Rolled from the side so that it meets the trophy where it will be
            float lead = moving ? pace * 26 : 0;
            rolls.add(new float[]{at[0] + way[0] * lead - way[1] * side * 10, at[1] + way[1] * lead + way[0] * side * 10,
                    way[1] * side, -way[0] * side, t + 4});
        }
        boolean all = true;
        for (Actor actor : stage.actors) all &= actor.distanceXZ(at[0], at[1]) <= reach;
        moving = all && t >= stage.warn();
        if (moving) {
            float left = (float) Math.hypot(plinth[0] - at[0], plinth[1] - at[1]);
            float step = Math.min(pace, left);
            at[0] += way[0] * step;
            at[1] += way[1] * step;
            if (t % 9 == 0) f.sound("entity.minecart.riding", at[0], 0.5f, at[1], 0.6f, 1.8f);
            stalled = 0;
        } else if (t >= stage.warn() && ++stalled == 40) {
            f.notice("It only rolls when everyone is inside the ring", BAD);
            stalled = -60;
        }
    }

    private float[] ball(float[] roll, int t) {
        float run = (t - roll[4]) * ballSpeed;
        return run < 0 || run > 20 ? null : new float[]{roll[0] + roll[2] * run, roll[1] + roll[3] * run};
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] roll : rolls) {
            float[] b = ball(roll, t);
            if (b != null) hits.add(new Hit.Circle(b[0], b[1], 0.65f, 0, 0.85f));
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return Math.hypot(plinth[0] - at[0], plinth[1] - at[1]) < 0.2f;
    }

    /** At the end the richest in stars hands one to the poorest; alone or level, everyone earns one. */
    private void share(Frame f) {
        Actor rich = stage.target;
        Actor poor = stage.target;
        for (Actor actor : stage.actors) {
            if (stage.stacks(actor) > stage.stacks(rich)) rich = actor;
            if (stage.stacks(actor) < stage.stacks(poor)) poor = actor;
        }
        if (stage.stacks(rich) - stage.stacks(poor) < 2) {
            starAll(f);
            return;
        }
        stage.release(rich);
        star(f, poor);
        f.notice("A star is shared round", GOOD);
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        float yaw = (float) Math.atan2(way[0], way[1]);
        f.bone(cart).at(at[0], -down, at[1]).rotY(yaw);
        f.bone(cup).at(at[0], -down + (succeeded() ? smooth((t - succeededAt()) / 20f) * 1.2f : 0), at[1])
                .rotY(succeeded() ? t * 0.15 : yaw);
        f.bone(podium).at(plinth[0], -down, plinth[1]).rotY(yaw);
        if (running(t)) f.bone(ring).at(at[0], 0, at[1]).scale(reach, 1, reach);
        else hide(f, ring);
        int shown = 0;
        for (int i = rolls.size() - 1; i >= 0 && shown < balls.length && running(t); i--) {
            float[] roll = rolls.get(i);
            float[] b = ball(roll, t);
            if (b == null) continue;
            f.bone(balls[shown++]).at(b[0], 0.5f, b[1]).rotY(Math.atan2(roll[2], roll[3])).rotX(t * 0.5);
        }
        for (int i = shown; i < balls.length; i++) hide(f, balls[i]);
        if (running(t) && moving && t % 4 == 0) f.particle("HAPPY_VILLAGER", at[0], 2.6f, at[1], 2, 0.5f);
        if (passed(t)) {
            f.notice("Delivered together!", GOOD);
            f.particle("FIREWORK", plinth[0], 3, plinth[1], 40, 1f);
            share(f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        int index = stage.actors.indexOf(me);
        float side = index == 0 ? 0 : index % 2 == 0 ? 0.9f : -0.9f;
        float x = at[0] - way[0] * 0.8f - way[1] * side;
        float z = at[1] - way[1] * 0.8f + way[0] * side;
        return me.distanceXZ(x, z) < 0.3f ? rest("Stay with it") : Coach.run(x, z, "Walk with the trophy");
    }
}
