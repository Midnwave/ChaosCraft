package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A balanced lunch: the canteen lays out ten plates. Collect the healthy ones and leave the sweets,
 * which splat whoever touches them, while the dinner lady drops trays.
 */
class BalancedLunch extends LessonJob {
    private static final String[] GOOD_FOOD = {"apple", "bread", "carrot", "melon_slice", "baked_potato",
            "sweet_berries"};
    private static final String[] TREATS = {"cake", "cookie", "pumpkin_pie", "sugar", "honey_bottle"};
    private static final int PLATES = 10;

    private final float[][] plates = new float[PLATES][];
    private final String[] food = new String[PLATES];
    private final boolean[] healthy = new boolean[PLATES];
    private final boolean[] taken = new boolean[PLATES];
    private Bone[] dishes;
    private Bone counter, lady, apple;
    private final Drops trays = new Drops();
    private int need, got, gap;
    private boolean appleTaken;
    private float appleX, appleZ;

    @Override
    protected void make() {
        need = Math.round(stage.option("helpings"));
        gap = beat(stage.option("tray-gap"), 34);
        List<Boolean> kinds = new ArrayList<>();
        for (int i = 0; i < PLATES; i++) kinds.add(i < need);
        Collections.shuffle(kinds, stage.random);
        double base = stage.random.nextDouble() * Math.PI * 2;
        dishes = new Bone[PLATES];
        for (int i = 0; i < PLATES; i++) {
            plates[i] = polar(base + Math.PI * 2 * i / PLATES, 7);
            healthy[i] = kinds.get(i);
            String[] from = healthy[i] ? GOOD_FOOD : TREATS;
            food[i] = from[stage.random.nextInt(from.length)];
            dishes[i] = bone();
            for (Part part : Shapes.disc("white_concrete", 0.8f, 0.06f, 0.04f, 3)) dishes[i].add(part.ghost());
            for (Part part : Shapes.ring("light_gray_concrete", 0.75f, 14, 0.12f, 0.08f, 0.09f)) dishes[i].add(part.ghost());
        }
        float[] far = polar(base + Math.PI / PLATES, 10.5f);
        appleX = far[0];
        appleZ = far[1];
        apple = bone();
        apple.add(School.box("gold_block", 0, 0, 0, 0.5f, 0.45f, 0.5f));
        apple.add(School.box("stripped_oak_log", 0, 0.32f, 0, 0.08f, 0.2f, 0.08f));
        counter = bone();
        counter.add(School.box("smooth_stone", 0, 0.6f, 0, 7f, 1.2f, 1.0f));
        counter.add(School.box("iron_block", 0, 1.25f, -0.2f, 7.2f, 0.1f, 1.5f));
        for (int k = -2; k <= 2; k++) counter.add(School.box("cauldron", k * 1.3f, 1.55f, 0.1f, 0.8f, 0.5f, 0.8f));
        lady = School.teacher(bone(), 1.15f, "white_wool");
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return need * 48 + 190;
    }

    @Override
    protected String task() {
        return "Collect the healthy plates. No sweets!";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            for (Actor actor : stage.actors) trays.add(actor.pos.x, actor.pos.z, fit(1.1f), t + 32);
        }
        if (t < stage.warn()) return;
        for (Actor actor : stage.actors) {
            for (int i = 0; i < PLATES; i++) {
                if (healthy[i] && !taken[i] && actor.air < 1.3f && actor.distanceXZ(plates[i][0], plates[i][1]) <= 1.1f) {
                    taken[i] = true;
                    got++;
                    f.sound("entity.generic.eat", plates[i][0], 1, plates[i][1], 3f, 1.1f);
                    if (got < need) f.notice("Yum, " + food[i].replace('_', ' ') + ". " + (need - got) + " to go", GOOD);
                }
            }
            if (!appleTaken && actor.distanceXZ(appleX, appleZ) <= 1.2f) {
                appleTaken = true;
                star(f, actor);
            }
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>(trays.hits(t));
        for (int i = 0; i < PLATES; i++) {
            if (!healthy[i]) hits.add(new Hit.Circle(plates[i][0], plates[i][1], 0.55f, 0, 1.6f));
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return got >= need;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(counter).at(0, -down, 11.4f);
        Actor p = stage.target;
        f.bone(lady).at(0, -down, 12.4f).rotY(Math.atan2(p.pos.x, p.pos.z - 12.4f));
        for (int i = 0; i < PLATES; i++) {
            f.bone(dishes[i]).at(plates[i][0], -down * 0.2f, plates[i][1]);
            if (!taken[i] && t > 10) {
                f.prop("food" + i, "item:" + food[i], plates[i][0], 0.6f + sin(t * 0.12 + i) * 0.1f, plates[i][1],
                        t * 4f, 1.8f);
            }
        }
        if (appleTaken || succeeded()) {
            hide(f, apple);
        } else {
            f.bone(apple).at(appleX, 0.9f + sin(t * 0.15) * 0.15f - down, appleZ).rotY(t * 0.08);
            if (t % 6 == 0) f.particle("WAX_ON", appleX, 1.4f, appleZ, 3, 0.3f);
        }
        trays.show(t, f, "bowl");
        if (passed(t)) {
            f.notice("A very balanced lunch", GOOD);
            f.sound("entity.player.burp", stage.target.pos.x, 1, stage.target.pos.z, 2f, 1.2f);
            starAll(f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (t < stage.warn()) return rest("Read the plates");
        int best = -1;
        for (int i = 0; i < PLATES; i++) {
            if (healthy[i] && !taken[i] && (best < 0
                    || me.distanceXZ(plates[i][0], plates[i][1]) < me.distanceXZ(plates[best][0], plates[best][1]))) {
                best = i;
            }
        }
        return best < 0 ? Coach.NONE : Coach.run(plates[best][0], plates[best][1], "Take the " + food[best].replace('_', ' '));
    }
}
