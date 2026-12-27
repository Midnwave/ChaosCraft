package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The group project: a model castle that needs sawing, gluing and painting. Each bench fills while
 * someone works at it, so split up if you can, and watch for falling planks and the caretaker's broom.
 */
class GroupProject extends LessonJob {
    private static final String[] TOOLS = {"saw", "glue", "paint"};
    private static final String[] DONE = {"The walls are up", "The roof is on", "Painted and flying its flag"};

    private final Tasks.Charge[] benches = new Tasks.Charge[3];
    private final boolean[] finished = new boolean[3];
    private Bone[] tables, parts;
    private Bone base, broom;
    private final Drops planks = new Drops();
    private int gap;
    private float spin, phase;

    @Override
    protected void make() {
        int work = beat(stage.option("work-ticks"), 30);
        gap = beat(stage.option("plank-gap"), 36);
        spin = 0.035f * stage.speed();
        phase = stage.random.nextFloat() * 6.28f;
        double turn = stage.random.nextDouble() * Math.PI * 2;
        tables = new Bone[3];
        for (int i = 0; i < 3; i++) {
            float[] at = polar(turn + Math.PI * 2 * i / 3, 7);
            benches[i] = new Tasks.Charge(at[0], at[1], 1.7f, work);
            Bone b = bone();
            b.add(School.box("oak_planks", 0, 0.85f, 1.6f, 1.8f, 0.16f, 0.9f));
            b.add(School.box("stripped_oak_log", -0.75f, 0.4f, 1.6f, 0.16f, 0.8f, 0.7f));
            b.add(School.box("stripped_oak_log", 0.75f, 0.4f, 1.6f, 0.16f, 0.8f, 0.7f));
            if (i == 0) b.add(School.box("stonecutter[facing=north]", 0, 1.3f, 1.6f, 0.9f, 0.7f, 0.9f));
            else if (i == 1) b.add(School.box("honey_block", 0, 1.2f, 1.6f, 0.5f, 0.55f, 0.5f));
            else {
                for (int k = -1; k <= 1; k++) b.add(School.box(School.MATS[k + 2], k * 0.55f, 1.15f, 1.6f, 0.4f, 0.45f, 0.4f));
            }
            tables[i] = b;
        }
        base = bone();
        base.add(School.box("green_concrete", 0, 0.1f, 0, 3.0f, 0.2f, 3.0f));
        parts = new Bone[3];
        parts[0] = bone();
        for (int x = -1; x <= 1; x += 2) {
            parts[0].add(School.box("stone_bricks", x * 0.95f, 0.8f, 0, 0.3f, 1.2f, 1.6f));
            parts[0].add(School.box("stone_bricks", 0, 0.8f, x * 0.95f, 1.6f, 1.2f, 0.3f));
            for (int z = -1; z <= 1; z += 2) parts[0].add(School.box("cobblestone", x * 1.05f, 1.1f, z * 1.05f, 0.6f, 1.8f, 0.6f));
        }
        parts[1] = bone();
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                parts[1].add(School.box("red_nether_bricks", x * 1.05f, 2.2f, z * 1.05f, 0.7f, 0.4f, 0.7f));
                parts[1].add(School.box("red_nether_bricks", x * 1.05f, 2.55f, z * 1.05f, 0.35f, 0.35f, 0.35f));
            }
        }
        parts[1].add(School.box("bricks", 0, 1.55f, 0, 1.9f, 0.3f, 1.9f));
        parts[2] = bone();
        parts[2].add(School.box("stripped_oak_log", 0, 2.6f, 0, 0.12f, 1.8f, 0.12f));
        parts[2].add(School.box("yellow_wool", 0.4f, 3.25f, 0, 0.7f, 0.45f, 0.08f));
        parts[2].add(School.box("dark_oak_door[half=lower]", 0, 0.65f, -1.12f, 0.6f, 0.9f, 0.1f));
        broom = bone();
        broom.add(School.box("stripped_birch_wood", 0, 0.3f, 6.5f, 0.2f, 0.2f, 8f));
        for (int i = 0; i < 6; i++) broom.add(School.box("hay_block", 0, 0.2f, 3.2f + i * 1.3f, 0.45f, 0.4f, 0.8f));
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return 3 * (Math.round(stage.option("work-ticks")) + 80) + 150;
    }

    @Override
    protected String task() {
        return "Group project: saw, glue and paint";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            for (Actor actor : stage.actors) {
                // Never a plank on someone as the broom comes by: one thing to dodge at a time
                if (broomGap(actor, t + 32) > 0.9) planks.add(actor.pos.x, actor.pos.z, fit(1.1f), t + 32);
            }
        }
        if (t < stage.warn()) return;
        for (int i = 0; i < 3; i++) {
            if (finished[i]) continue;
            if (benches[i].update(stage.actors) && t % 8 == 0) {
                String sound = i == 0 ? "ui.stonecutter.take_result" : i == 1 ? "block.honey_block.place" : "item.brush.brushing.generic";
                f.sound(sound, benches[i].x, 1, benches[i].z, 2f, 1f);
                f.particle("END_ROD", benches[i].x, 0.5f, benches[i].z, 2 + (int) (benches[i].fraction() * 6), 0.8f);
            }
            if (benches[i].full()) {
                finished[i] = true;
                f.notice(DONE[i], GOOD);
                f.sound("block.anvil.use", 0, 2, 0, 1.5f, 1.6f);
            }
        }
    }

    private float angle(int t) {
        return phase + (t - stage.warn()) * spin;
    }

    /** How far round from this player the broom is on a tick, in radians. */
    private double broomGap(Actor actor, int t) {
        double gap = Math.atan2(actor.pos.x, actor.pos.z) - angle(t);
        return Math.abs(Math.atan2(Math.sin(gap), Math.cos(gap)));
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>(planks.hits(t));
        float a = angle(t);
        hits.add(new Hit.Lane(sin(a) * 2.8f, cos(a) * 2.8f, sin(a) * 10.5f, cos(a) * 10.5f, 0.35f, 0, 0.4f));
        return hits;
    }

    @Override
    protected boolean done() {
        return finished[0] && finished[1] && finished[2];
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(base).at(0, -down, 0);
        for (int i = 0; i < 3; i++) {
            float yaw = (float) Math.atan2(benches[i].x, benches[i].z);
            f.bone(tables[i]).at(benches[i].x, -down, benches[i].z).rotY(yaw);
            float part = benches[i].fraction();
            if (part > 0) f.bone(parts[i]).at(0, -down, 0).scale(1, Math.max(0.05f, part), 1);
            else hide(f, parts[i]);
            if (!finished[i] && running(t) && t % 6 == 0) {
                f.warn(new Hit.Circle(benches[i].x, benches[i].z, 1.7f, 0, 2), 0x60C0FF);
            }
        }
        if (running(t) && t >= stage.warn() - 30) {
            f.bone(broom).at(0, -down, 0).rotY(angle(t));
            if (t % 14 == 0 && t >= stage.warn()) {
                f.sound("item.brush.brushing.gravel", sin(angle(t)) * 6, 0.5f, cos(angle(t)) * 6, 2f, 0.8f);
            }
        } else {
            hide(f, broom);
        }
        planks.show(t, f, "oak_planks");
        if (passed(t)) {
            f.notice("Top marks for the whole group", GOOD);
            f.particle("FIREWORK", 0, 4, 0, 50, 1.5f);
            starAll(f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        float away = (float) Math.hypot(me.pos.x, me.pos.z);
        for (int k = 0; k <= 6; k++) {
            if (away > 2.5f && broomGap(me, t + k) * away < 0.7) return rest("Jump the broom");
        }
        int mine = Math.max(0, stage.actors.indexOf(me));
        for (int k = 0; k < 3; k++) {
            int i = (mine + k) % 3;
            if (finished[i]) continue;
            return me.distanceXZ(benches[i].x, benches[i].z) < 0.6f ? rest("Keep working")
                    : benches[i].coach("To the " + TOOLS[i] + " bench");
        }
        return Coach.NONE;
    }
}
