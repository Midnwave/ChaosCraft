package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A tour of the cleansing shrines of every other mode. The teacher names what you have "caught": get to
 * the shrine that cures it and stand in it before it goes off, keeping out of the drifting sick clouds.
 */
class ShrineTour extends LessonJob {
    private static final String[][] LOOKS = {
            {"Infection", "Purging Light", "smooth_quartz", "quartz_pillar", "sea_lantern"},
            {"Moonsickness", "Moonwell", "prismarine_bricks", "dark_prismarine", "blue_ice"},
            {"Scorch brands", "Quenching Basin", "deepslate_tiles", "polished_deepslate", "soul_lantern"},
            {"Dread", "Night Light", "spruce_planks", "stripped_spruce_log", "shroomlight"},
            {"Hiccups", "Water Bowl", "pink_concrete", "stripped_cherry_log", "light_blue_stained_glass"},
            {"Frostbite", "Warm Hearth", "bricks", "stripped_oak_log", "campfire"}};
    private static final int[] TINTS = {0xF0F8FF, 0x66CCFF, 0x40C0FF, 0xFFD27F, 0x80E0FF, 0xFF8040};
    private static final int[] SICK = {0x8A2BE2, 0x40FFFF, 0xFF8000, 0x880000, 0xFF80C0, 0xC0E8FF};

    private final float[][] places = new float[6][];
    private Bone[] shrines, rings, clouds;
    private int rounds, fuse, hold, sick, burst = -100, cured, missed, filled, calledAt, restUntil;
    private float turn;

    @Override
    protected void make() {
        rounds = Math.round(stage.option("sick"));
        fuse = beat(stage.option("cure-ticks"), 130);
        hold = beat(30, 20);
        turn = 0.03f * stage.speed();
        double base = stage.random.nextDouble() * Math.PI * 2;
        shrines = new Bone[6];
        rings = new Bone[6];
        for (int i = 0; i < 6; i++) {
            places[i] = polar(base + Math.PI * 2 * i / 6, 8);
            String[] look = LOOKS[i];
            Bone b = bone();
            // The shrine stands at the far edge of its circle, so there is room in front of it
            for (Part part : Shapes.disc(look[2], 0.8f, 0.2f, 0.1f, 3)) {
                part.center.add(0, 0, 1.5f);
                b.add(part.ghost());
            }
            b.add(School.box(look[3], 0, 0.9f, 1.5f, 0.55f, 1.6f, 0.55f));
            b.add(School.box(look[2], 0, 1.85f, 1.5f, 1.1f, 0.3f, 1.1f));
            b.add(School.box(look[4], 0, 2.35f, 1.5f, 0.7f, 0.7f, 0.7f));
            shrines[i] = b;
            rings[i] = bone();
            for (Part part : Shapes.ring(look[2], 1.6f, 20, 0.2f, 0.06f, 0.05f)) rings[i].add(part.ghost());
        }
        clouds = new Bone[2];
        for (int c = 0; c < clouds.length; c++) {
            clouds[c] = bone();
            clouds[c].add(School.box("purple_stained_glass", 0, 1.0f, 0, 1.7f, 1.2f, 1.7f));
            clouds[c].add(School.box("gray_stained_glass", 0.3f, 1.5f, -0.2f, 1.2f, 0.9f, 1.2f));
            clouds[c].add(School.box("lime_stained_glass", -0.3f, 0.6f, 0.3f, 1.3f, 0.8f, 1.3f));
        }
        sick = stage.random.nextInt(6);
        calledAt = 6;
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return rounds * (Math.round(stage.option("cure-ticks")) + 20) + 160;
    }

    @Override
    protected String task() {
        return "Lesson: shrines. Stand at the right cure";
    }

    /** When the sickness now caught goes off. */
    private int goesOff() {
        return Math.max(calledAt, stage.warn() - 30) + fuse;
    }

    private void next(int t) {
        // One or two shrines round, so it is always near enough to reach
        int[] steps = {1, 2, 4, 5};
        sick = (sick + steps[stage.random.nextInt(steps.length)]) % 6;
        filled = 0;
        calledAt = t + 14;
        restUntil = t + 14;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t == calledAt) {
            f.notice("You caught " + LOOKS[sick][0] + "! Find the " + LOOKS[sick][1], SICK[sick]);
            f.sound("block.note_block.bell", 0, 2, 0, 3f, 0.8f);
        }
        if (t < restUntil || t < calledAt) return;
        boolean standing = false;
        for (Actor actor : stage.actors) {
            standing |= actor.air < 1.3f && actor.distanceXZ(places[sick][0], places[sick][1]) <= 1.6f;
        }
        if (standing) filled++;
        if (filled >= hold) {
            cured++;
            f.sound("block.beacon.power_select", places[sick][0], 1, places[sick][1], 3f, 1.6f);
            f.particle("HAPPY_VILLAGER", places[sick][0], 1.5f, places[sick][1], 30, 1f);
            if (cured < rounds) next(t);
        } else if (t >= goesOff()) {
            missed++;
            burst = t;
            for (Actor actor : stage.actors) {
                f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.4f, 0, 3));
                f.particle("WITCH", actor.pos.x, 1.2f, actor.pos.z, 30, 0.6f);
            }
            f.notice("The " + LOOKS[sick][0] + " burst! Next one", BAD);
            next(t);
        }
    }

    private float[] cloud(int c, int t) {
        double a = t * turn + c * Math.PI;
        return new float[]{sin(a) * 4.5f, cos(a) * 4.5f};
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int c = 0; c < 2; c++) {
            float[] at = cloud(c, t);
            hits.add(new Hit.Circle(at[0], at[1], fit(1.1f), 0, 2.4f));
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return cured >= rounds;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        for (int i = 0; i < 6; i++) {
            float x = places[i][0];
            float z = places[i][1];
            float yaw = (float) Math.atan2(x, z);
            f.bone(shrines[i]).at(x, -down, z).rotY(yaw);
            float pulse = i == sick && running(t) ? 1 + sin(t * 0.25) * 0.06f : 1;
            f.bone(rings[i]).at(x, -down * 0.2f, z).scale(pulse, 1, pulse);
            if (t % 8 == i) f.dust(TINTS[i], x + sin(yaw) * 1.5f, 2.9f, z + cos(yaw) * 1.5f, 4, 0.3f, 1.2f);
        }
        for (int c = 0; c < 2; c++) {
            float[] at = cloud(c, t);
            if (succeeded()) {
                hide(f, clouds[c]);
            } else {
                f.bone(clouds[c]).at(at[0], down, at[1]).rotY(t * 0.05 + c);
                if (t % 6 == c * 3) f.particle("WITCH", at[0], 1.2f, at[1], 6, 0.6f);
            }
        }
        if (running(t) && t >= restUntil && t >= calledAt) {
            float x = places[sick][0];
            float z = places[sick][1];
            float left = Math.max(0, goesOff() - t) / (float) fuse;
            Actor p = stage.target;
            if (t % 4 == 0) {
                int dots = Math.round(left * 16);
                for (int i = 0; i < dots; i++) {
                    double a = Math.PI * 2 * i / 16;
                    f.dust(SICK[sick], p.pos.x + sin(a) * 0.7f, 2.4f, p.pos.z + cos(a) * 0.7f, 1, 0, 1.2f);
                }
                if (filled > 0) f.particle("END_ROD", x, 0.4f, z, 1 + filled / 4, 0.6f);
            }
        }
        if (t == burst) f.sound("entity.witch.drink", 0, 1, 0, 3f, 0.6f);
        if (passed(t)) {
            f.notice(missed == 0 ? "Every cure first time!" : "Shrine tour passed", GOOD);
            starAll(f);
        }
        if (succeeded() && missed == 0 && t == succeededAt() + 8) starAll(f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (t < calledAt) return rest("Listen for what you have caught");
        float x = places[sick][0];
        float z = places[sick][1];
        if (me.distanceXZ(x, z) < 0.6f) return rest("Stay until it is cured");
        // The clouds keep to the middle, so go round the outside
        double from = Math.atan2(me.pos.x, me.pos.z);
        double round = Math.atan2(x, z) - from;
        round = Math.atan2(Math.sin(round), Math.cos(round));
        if (Math.hypot(me.pos.x, me.pos.z) > 5.5 && Math.abs(round) > 0.6) {
            float[] way = polar(from + Math.signum(round) * 0.5, 7.5f);
            return Coach.run(way[0], way[1], "Round the outside");
        }
        return Coach.run(x, z, LOOKS[sick][1]);
    }
}
