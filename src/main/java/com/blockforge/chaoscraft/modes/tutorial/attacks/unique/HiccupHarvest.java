package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The lesson on Fluffy's hiccups: gather cotton puffs under a hanging toy mobile. After each "hic!"
 * anyone not sneaking is hopped up into the toys, so hold your breath, then hurry on.
 */
class HiccupHarvest extends LessonJob {
    private static final float HOP = 0.55f;

    private final Tasks.Pickups puffs = new Tasks.Pickups();
    private Bone mobile, golden;
    private Bone[] balls, pillows;
    private int count, gap, got;
    private float goldX, goldZ;
    private boolean goldTaken;

    @Override
    protected void make() {
        count = Math.round(stage.option("puffs"));
        gap = beat(stage.option("hic-gap"), 46);
        double base = stage.random.nextDouble() * Math.PI * 2;
        balls = new Bone[count];
        for (int i = 0; i < count; i++) {
            float[] at = polar(base + Math.PI * 2 * i / count, 5.5f + stage.random.nextInt(4));
            puffs.add(at[0], at[1]);
            balls[i] = bone();
            for (Part part : Shapes.orb("white_wool", 0.35f)) balls[i].add(part.ghost());
            balls[i].add(School.box("pink_wool", 0.2f, 0.25f, 0, 0.2f, 0.2f, 0.2f));
        }
        float[] far = polar(base + Math.PI / count, 10.2f);
        goldX = far[0];
        goldZ = far[1];
        golden = bone();
        for (Part part : Shapes.orb("gold_block", 0.4f)) golden.add(part.ghost());

        mobile = bone();
        mobile.add(School.box("stripped_cherry_log[axis=x]", 0, 5.2f, 0, 14f, 0.25f, 0.25f));
        mobile.add(School.box("stripped_cherry_log[axis=z]", 0, 5.2f, 0, 0.25f, 0.25f, 14f));
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            float r = i % 2 == 0 ? 6.5f : 4.5f;
            float[] p = polar(a, r);
            mobile.add(School.box("white_wool", p[0], 4.4f, p[1], 0.05f, 1.5f, 0.05f));
            mobile.add(School.box(School.MATS[i].replace("concrete", "wool"), p[0], 3.4f, p[1], 0.9f, 0.7f, 0.9f));
            mobile.add(School.box("pink_wool", p[0], 3.9f, p[1], 0.5f, 0.3f, 0.5f));
        }
        pillows = new Bone[4];
        for (int i = 0; i < pillows.length; i++) {
            pillows[i] = bone();
            pillows[i].add(School.box("pink_wool", 0, 0, 0, 1.4f, 0.4f, 1.4f));
            pillows[i].add(School.box("white_wool", 0, 0.2f, 0, 1.0f, 0.3f, 1.0f));
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return count * 38 + 140;
    }

    @Override
    protected String task() {
        return "Gather the puffs. HIC! means sneak";
    }

    /** The tick of the next hop at or after t. */
    private int hop(int t) {
        int first = stage.warn() + 30;
        return t <= first ? first : first + (t - first + gap - 1) / gap * gap;
    }

    @Override
    protected void work(int t, Frame f) {
        int since = t - hop(t - 6);
        if (since == 0) {
            for (Actor actor : stage.actors) {
                if (!actor.sneaking && actor.air <= 0.001f) f.push(actor.pos.x, actor.pos.z, 0.05f, 0, HOP, 0);
            }
        }
        if (since >= 2 && since <= 5) {
            for (Actor actor : stage.actors) {
                if (actor.air > 0.4f) f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.3f, 2.2f, 6));
            }
        }
        int taken = puffs.take(stage.actors);
        if (taken >= 0) {
            got++;
            f.sound("block.wool.break", puffs.x(taken), 1, puffs.z(taken), 2f, 1.3f);
            if (got < count) f.sound("block.note_block.chime", puffs.x(taken), 1, puffs.z(taken), 2f, 0.6f + got * 0.12f);
        }
        if (!goldTaken) {
            for (Actor actor : stage.actors) {
                if (!goldTaken && actor.air < 0.5f && actor.distanceXZ(goldX, goldZ) <= 1.2f) {
                    goldTaken = true;
                    star(f, actor);
                }
            }
        }
    }

    @Override
    protected boolean done() {
        return puffs.all();
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(mobile).at(0, down, 0).rotY(sin(t * 0.02) * 0.25);
        for (int i = 0; i < count; i++) {
            if (puffs.taken(i)) hide(f, balls[i]);
            else f.bone(balls[i]).at(puffs.x(i), 0.5f + sin(t * 0.15 + i) * 0.15f - down, puffs.z(i)).rotY(t * 0.05);
        }
        if (goldTaken || succeeded()) hide(f, golden);
        else f.bone(golden).at(goldX, 0.6f + sin(t * 0.2) * 0.2f - down, goldZ).rotY(t * 0.1);
        int next = hop(t - 7);
        boolean hic = running(t) && t >= next - 20 && t <= next + 8;
        for (int i = 0; i < pillows.length; i++) {
            if (!hic || i >= stage.actors.size()) {
                hide(f, pillows[i]);
                continue;
            }
            Actor actor = stage.actors.get(i);
            float drop = smooth((t - next + 20) / 14f);
            f.bone(pillows[i]).at(actor.pos.x, lerp(5f, 3.3f, drop), actor.pos.z);
        }
        if (running(t) && t == next - 20) {
            f.notice("HIC! Hold your breath: sneak", 0xFF80C0);
            f.sound("entity.fox.sniff", stage.target.pos.x, 1, stage.target.pos.z, 3f, 2f);
        }
        if (running(t) && t == next) f.sound("block.slime_block.place", 0, 1, 0, 3f, 1.7f);
        if (passed(t)) {
            f.notice("Fluff collected! In Fluffy, sneaking holds a hiccup in", GOOD);
            starAll(f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        int next = hop(t - 2);
        if (t >= next - 6 && t <= next + 1) {
            return new Coach(null, null, false, true, false, "HIC! Sneak!");
        }
        return puffs.coach(me, "Gather the puffs");
    }
}
