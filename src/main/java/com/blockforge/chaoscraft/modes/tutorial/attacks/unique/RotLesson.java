package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The lesson on Corruption's infection: three rot blooms sprout one after another and each patch keeps
 * spreading until its heart is punched out. Reach them early, while the edge is still short.
 */
class RotLesson extends LessonJob {
    private static final float MOST = 6.5f;
    /** How far from a heart the coach stands to punch it. */
    private static final float ARM = 4.0f;

    private final Tasks.WeakPoints hearts = new Tasks.WeakPoints();
    private final float[][] places = new float[3][];
    private final int[] sprout = new int[3];
    private Bone[] patches, edges, blooms;
    private final Drops spores = new Drops();
    private float growth;
    private int gap, killed;

    @Override
    protected void make() {
        growth = stage.option("spread") * stage.speed();
        gap = beat(stage.option("spore-gap"), 30);
        int stagger = beat(70, 44);
        double base = stage.random.nextDouble() * Math.PI * 2;
        patches = new Bone[3];
        edges = new Bone[3];
        blooms = new Bone[3];
        for (int i = 0; i < 3; i++) {
            places[i] = polar(base + Math.PI * 2 * i / 3, 6.5f);
            sprout[i] = stage.warn() + i * stagger;
            hearts.add("heart" + i, places[i][0], 1.1f, places[i][1], 0.8f, Math.round(stage.option("heart-health")));
            patches[i] = bone();
            for (Part part : Shapes.disc("warped_wart_block", 1, 0.06f, 0.02f + i * 0.004f, 4)) {
                patches[i].add(part.ghost());
            }
            edges[i] = bone();
            for (Part part : Shapes.ring("sculk", 1, 22, 0.08f, 0.14f, 0.1f)) edges[i].add(part.ghost());
            blooms[i] = bone();
            blooms[i].add(School.box("crimson_stem", 0, 0.4f, 0, 0.35f, 0.8f, 0.35f));
            blooms[i].add(School.box("nether_wart_block", 0, 1.15f, 0, 0.9f, 0.8f, 0.9f));
            blooms[i].add(School.box("shroomlight", 0, 1.15f, 0, 0.6f, 0.6f, 1.0f));
            for (int k = 0; k < 4; k++) {
                blooms[i].add(School.box("warped_wart_block", 0, 1.55f, 0.55f, 0.35f, 0.2f, 0.6f).rotY(k * Math.PI / 2));
            }
        }
    }

    /** How wide patch i is on tick t. */
    private float radius(int i, int t) {
        if (t < sprout[i] || hearts.broken("heart" + i)) return 0;
        return Math.min(MOST, 0.4f + (t - sprout[i]) * growth);
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return 420;
    }

    @Override
    protected String task() {
        return "Lesson: infection. Cut out each rot heart";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() + 20 && (t - stage.warn() - 20) % gap == 0) {
            for (Actor actor : stage.actors) spores.add(actor.pos.x, actor.pos.z, fit(1.1f), t + 32);
        }
        int gone = 0;
        for (int i = 0; i < 3; i++) if (hearts.broken("heart" + i)) gone++;
        if (gone > killed) {
            killed = gone;
            f.sound("entity.zombie_villager.cure", 0, 1, 0, 1.6f, 1.6f);
            if (killed < 3) f.notice("That patch is dead, " + (3 - killed) + " to go", GOOD);
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>(spores.hits(t));
        for (int i = 0; i < 3; i++) {
            float r = radius(i, t);
            if (r > 0) hits.add(new Hit.Circle(places[i][0], places[i][1], r, 0, 0.5f));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        hearts.strike(id, now);
    }

    @Override
    protected boolean done() {
        return hearts.allBroken();
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        for (int i = 0; i < 3; i++) {
            float x = places[i][0];
            float z = places[i][1];
            float r = radius(i, t);
            if (r > 0 && t < deadline()) {
                f.bone(patches[i]).at(x, 0, z).scale(r, 1, r);
                f.bone(edges[i]).at(x, 0, z).scale(r, 1, r);
                if (t % 6 == i * 2) f.particle("WARPED_SPORE", x, 0.6f, z, 10, r / 2);
            } else {
                hide(f, patches[i], edges[i]);
            }
            if (hearts.broken("heart" + i) || t < sprout[i] - 20) {
                hide(f, blooms[i]);
                continue;
            }
            float grown = smooth((t - sprout[i] + 20) / 20f);
            float throb = 1 + sin(t * 0.3 + i) * 0.07f;
            f.bone(blooms[i]).at(x, -down, z).scale(throb * grown, grown, throb * grown);
            if (t == sprout[i]) f.sound("block.sculk_catalyst.bloom", x, 1, z, 3f, 0.8f);
            if (t >= sprout[i] && t < deadline()) f.target("heart" + i, x, 1.1f, z, 0.8f);
        }
        spores.show(t, f, "rotten_flesh");
        if (passed(t)) {
            f.notice("Rot cured! In Corruption, a Purging Light helps too", GOOD);
            f.particle("END_ROD", 0, 2, 0, 60, 2f);
            starAll(f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        for (int i = 0; i < 3; i++) {
            if (hearts.broken("heart" + i)) continue;
            float[] spot = shortOf(places[i][0], places[i][1], ARM);
            Coach go = Coach.run(spot[0], spot[1], "Punch the heart from outside its patch");
            return t >= sprout[i] && me.distanceXZ(places[i][0], places[i][1]) <= ARM + 0.3f
                    ? go.striking("heart" + i) : go;
        }
        return Coach.NONE;
    }
}
