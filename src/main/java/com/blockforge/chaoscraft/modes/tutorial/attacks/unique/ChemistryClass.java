package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Chemistry class: carry flasks to the cauldron in the order of the recipe. Touching the wrong bottle
 * pops it in your face, and the brew spits more the longer you take.
 */
class ChemistryClass extends LessonJob {
    private static final String[] NAMES = {"red", "blue", "green", "yellow"};
    private static final String[] GLASS = {"red_stained_glass", "blue_stained_glass", "lime_stained_glass",
            "yellow_stained_glass"};
    private static final String[] SOLID = {"red_concrete", "blue_concrete", "lime_concrete", "yellow_concrete"};
    private static final int[] TINTS = {0xE04040, 0x4060E0, 0x70D020, 0xFFE030};

    private final float[][] benches = new float[4][];
    private Bone[] tables, flasks, recipe;
    private Bone cauldron, brew, board;
    private final Drops spits = new Drops();
    private Waves foam;
    private int[] order;
    private int step, holding = -1, gap, spat, mistakes, touched = -1, pouredAt = -100;

    @Override
    protected void make() {
        int length = Math.round(stage.option("ingredients"));
        gap = beat(stage.option("bubble-gap"), 24);
        foam = new Waves(0.28f * stage.speed(), 11, 0x80FF80);
        double base = stage.random.nextDouble() * Math.PI * 2;
        tables = new Bone[4];
        flasks = new Bone[4];
        for (int i = 0; i < 4; i++) {
            benches[i] = polar(base + i * Math.PI / 2, 7);
            tables[i] = bone();
            tables[i].add(School.box("smooth_stone", 0, 0.75f, 0, 1.3f, 0.15f, 1.3f));
            tables[i].add(School.box("iron_block", 0, 0.35f, 0, 0.35f, 0.7f, 0.35f));
            flasks[i] = bone();
            flasks[i].add(School.box(SOLID[i], 0, 0.3f, 0, 0.45f, 0.45f, 0.45f));
            flasks[i].add(School.box(GLASS[i], 0, 0.38f, 0, 0.65f, 0.7f, 0.65f));
            flasks[i].add(School.box(GLASS[i], 0, 0.9f, 0, 0.24f, 0.4f, 0.24f));
            flasks[i].add(School.box("stripped_oak_log", 0, 1.16f, 0, 0.28f, 0.14f, 0.28f));
        }
        List<Integer> all = new ArrayList<>(List.of(0, 1, 2, 3));
        Collections.shuffle(all, stage.random);
        order = new int[length];
        for (int i = 0; i < length; i++) order[i] = all.get(i);
        cauldron = bone();
        for (int k = 0; k < 10; k++) {
            double a = Math.PI * 2 * k / 10;
            cauldron.add(School.box("polished_blackstone", sin(a) * 1.15f, 0.65f, cos(a) * 1.15f, 0.76f, 1.3f, 0.25f)
                    .rotY(a));
        }
        cauldron.add(School.box("netherite_block", 0, 0.1f, 0, 1.8f, 0.2f, 1.8f));
        brew = bone();
        for (Part part : Shapes.disc("slime_block", 1.0f, 0.15f, 0, 3)) brew.add(part.ghost());
        board = School.board(bone(), length * 1.4f + 0.8f, 2.0f, 4.4f);
        recipe = new Bone[length];
        for (int i = 0; i < length; i++) {
            recipe[i] = bone().add(School.box(SOLID[order[i]], 0, 0, 0, 0.9f, 0.9f, 0.12f));
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round(stage.option("ingredients")) * 120 + 160;
    }

    @Override
    protected String task() {
        return "Mix the recipe, one flask at a time, in order";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            float x;
            float z;
            if (spat++ % 3 == 0) {
                x = stage.target.pos.x;
                z = stage.target.pos.z;
            } else {
                float[] r = polar(stage.random.nextDouble() * Math.PI * 2, 2 + stage.random.nextFloat() * 5);
                x = r[0];
                z = r[1];
            }
            // Nothing lands while a ring of foam is crossing: one thing to dodge at a time
            int since = Math.floorMod(t + 30 - stage.warn() - 54, 100);
            if (since > 34 && since < 90) spits.add(x, z, fit(1.05f), t + 30);
        }
        if (t >= stage.warn() + 30 && (t - stage.warn() - 30) % 100 == 0) foam.add(0, 0, t + 24);
        if (step >= order.length) return;
        Actor p = stage.target;
        if (holding < 0) {
            int near = -1;
            for (int i = 0; i < 4; i++) {
                if (p.air < 1.3f && p.distanceXZ(benches[i][0], benches[i][1]) <= 1.2f) near = i;
            }
            if (near == order[step]) {
                holding = near;
                f.sound("item.bottle.fill", benches[near][0], 1, benches[near][1], 3f, 1f);
            } else if (near >= 0 && near != touched) {
                mistakes++;
                f.notice("Wrong one! The recipe wants " + NAMES[order[step]], BAD);
                f.sound("entity.splash_potion.break", benches[near][0], 1, benches[near][1], 3f, 0.8f);
            }
            touched = near;
        } else if (p.distanceXZ(0, 0) <= 1.9f) {
            step++;
            pouredAt = t;
            f.sound("item.bottle.empty", 0, 1, 0, 3f, 0.8f);
            f.sound("block.brewing_stand.brew", 0, 1, 0, 3f, 1f);
            if (step < order.length) f.notice("In it goes. Now the " + NAMES[order[step]], GOOD);
            holding = -1;
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>(spits.hits(t));
        hits.addAll(foam.hits(t));
        // The bottles not wanted yet are touchy
        if (step < order.length && holding < 0) {
            for (int i = 0; i < 4; i++) {
                if (i != order[step]) hits.add(new Hit.Circle(benches[i][0], benches[i][1], 0.8f, 0, 2));
            }
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return step >= order.length;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        Actor p = stage.target;
        for (int i = 0; i < 4; i++) {
            f.bone(tables[i]).at(benches[i][0], -down, benches[i][1]);
            if (holding == i) {
                float yaw = (float) Math.atan2(p.facing.x, p.facing.z);
                f.bone(flasks[i]).at(p.pos.x + sin(yaw) * 0.8f, 0.9f + p.air, p.pos.z + cos(yaw) * 0.8f);
            } else {
                f.bone(flasks[i]).at(benches[i][0], 0.82f - down, benches[i][1]);
            }
        }
        f.bone(cauldron).at(0, -down, 0);
        f.bone(brew).at(0, 0.9f - down + sin(t * 0.3) * 0.05f, 0).rotY(t * 0.04);
        f.bone(board).at(0, -down, 9.2f);
        for (int i = 0; i < order.length; i++) {
            float x = (i - (order.length - 1) / 2f) * 1.4f;
            float bob = i == step && running(t) ? sin(t * 0.25) * 0.15f : 0;
            f.bone(recipe[i]).at(x, 4.4f - down + bob, 9.0f).scale(i < step ? 0.4f : 1);
        }
        spits.show(t, f, "slime_ball");
        foam.show(t, f);
        if (t % 5 == 0 && !succeeded()) {
            int tint = step > 0 ? TINTS[order[Math.min(order.length, step) - 1]] : 0x80FF80;
            f.dust(tint, 0, 1.6f, 0, 8, 0.6f, 1.6f);
        }
        if (t == pouredAt) f.particle("EXPLOSION", 0, 1.8f, 0, 2, 0.4f);
        if (passed(t)) {
            f.notice(mistakes == 0 ? "A perfect potion!" : "Potion brewed", GOOD);
            f.particle("TOTEM_OF_UNDYING", 0, 2, 0, 50, 1f);
            starAll(f);
        }
        if (succeeded() && mistakes == 0 && t == succeededAt() + 8) starAll(f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (step >= order.length) return Coach.NONE;
        if (foam.near(t, me, 5)) return rest("Hop the foam");
        if (holding >= 0) return Coach.run(0, 0, "Pour it in");
        float[] b = benches[order[step]];
        return Coach.run(b[0], b[1], "Fetch the " + NAMES[order[step]] + " flask");
    }
}
