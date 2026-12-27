package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Graduation's mortarboard toss. Every cap comes back down: be under your own gold one to catch it and
 * out from under the black ones. A diamond cap now and then, far off, is worth a star.
 */
class CapToss extends LessonJob {
    private record Cap(float x, float z, int land, int kind) {}

    private static final int GOLD = 0, BLACK = 1, DIAMOND = 2;

    private final List<Cap> caps = new ArrayList<>();
    private Bone[] gold, black, shadows;
    private Bone diamond, stand;
    private int need, caught, each, fall, every, waves, bonus;

    @Override
    protected void make() {
        need = Math.round(stage.option("catches"));
        each = Math.round(stage.option("black-caps"));
        fall = beat(40, 34);
        every = Math.max(fall + 14, beat(stage.option("toss-ticks"), 48));
        gold = new Bone[3];
        for (int i = 0; i < gold.length; i++) {
            gold[i] = bone();
            School.cap(gold[i], "gold_block", "red_concrete", 0, 1.2f);
        }
        black = new Bone[10];
        for (int i = 0; i < black.length; i++) {
            black[i] = bone();
            School.cap(black[i], "black_concrete", "white_concrete", 0, 1.3f);
        }
        diamond = bone();
        School.cap(diamond, "diamond_block", "gold_block", 0, 1.2f);
        shadows = new Bone[3];
        for (int i = 0; i < shadows.length; i++) {
            shadows[i] = bone();
            for (Part part : Shapes.ring("yellow_concrete", 1.0f, 16, 0.2f, 0.08f, 0.08f)) shadows[i].add(part.ghost());
        }
        stand = bone();
        for (int k = -2; k <= 2; k++) {
            stand.add(School.box("spruce_planks", k * 2.2f, 0.3f, 12.5f, 2.2f, 0.6f, 1.6f));
            stand.add(School.box("blue_wool", k * 2.2f, 2.6f, 13.4f, 2.0f, 3.2f, 0.2f));
        }
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return need * (Math.round(stage.option("toss-ticks")) + 6) + 150;
    }

    @Override
    protected String task() {
        return "Catch your gold mortarboards";
    }

    /** A spot in the yard some way from someone, and not beside any of the others given. */
    private float[] spot(Actor from, float least, float most, List<float[]> avoid) {
        for (int attempt = 0; attempt < 60; attempt++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float r = least + stage.random.nextFloat() * (most - least);
            float x = from.pos.x + sin(a) * r;
            float z = from.pos.z + cos(a) * r;
            if (Math.hypot(x, z) > 9.5f) continue;
            boolean free = true;
            for (float[] other : avoid) free &= Math.hypot(x - other[0], z - other[1]) >= 2.8f;
            if (free) return new float[]{x, z};
        }
        float length = (float) Math.max(0.1, Math.hypot(from.pos.x, from.pos.z));
        return new float[]{from.pos.z / length * least, -from.pos.x / length * least};
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() - fall + 16 && (t - stage.warn() + fall - 16) % every == 0) {
            List<float[]> golds = new ArrayList<>();
            for (Actor actor : stage.actors) {
                if (golds.size() >= gold.length) break;
                float[] g = spot(actor, 4.2f, 6f, golds);
                golds.add(g);
                caps.add(new Cap(g[0], g[1], t + fall, GOLD));
            }
            int thrown = 0;
            for (Actor actor : stage.actors) {
                boolean clear = true;
                for (float[] g : golds) clear &= actor.distanceXZ(g[0], g[1]) >= 2.2f;
                if (clear && thrown < black.length) {
                    caps.add(new Cap(actor.pos.x, actor.pos.z, t + fall, BLACK));
                    thrown++;
                }
            }
            for (; thrown < each; thrown++) {
                float[] b = spot(stage.target, 2.4f, 7f, golds);
                caps.add(new Cap(b[0], b[1], t + fall, BLACK));
            }
            if (waves % 2 == 1 && bonus < 2) {
                float[] d = spot(stage.target, 7.5f, 9f, golds);
                caps.add(new Cap(d[0], d[1], t + fall + 8, DIAMOND));
            }
            waves++;
            f.sound("entity.firework_rocket.launch", 0, 1, 0, 3f, 1.1f);
        }
        for (Cap cap : caps) {
            if (cap.land != t || cap.kind == BLACK) continue;
            for (Actor actor : stage.actors) {
                if (actor.air < 1.3f && actor.distanceXZ(cap.x, cap.z) <= 1.3f) {
                    if (cap.kind == GOLD) {
                        caught++;
                        if (caught < need) f.notice("Caught! " + (need - caught) + " to go", GOOD);
                    } else {
                        bonus++;
                        star(f, actor);
                    }
                    f.sound("block.note_block.chime", cap.x, 1, cap.z, 3f, 0.8f + caught * 0.15f);
                    break;
                }
            }
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Cap cap : caps) {
            if (cap.kind == BLACK && t >= cap.land && t < cap.land + 3) {
                hits.add(new Hit.Circle(cap.x, cap.z, fit(1.0f), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return caught >= need;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(stand).at(0, -down, 0);
        int golds = 0;
        int blacks = 0;
        boolean jewel = false;
        for (int i = caps.size() - 1; i >= 0 && running(t); i--) {
            Cap cap = caps.get(i);
            int left = cap.land - t;
            if (left < -6 || left > fall + 10) continue;
            float y = left <= 0 ? 0.35f : 0.35f + Math.min(1, left / (float) fall) * 11;
            double spin = left <= 0 ? i : t * 0.3 + i;
            if (cap.kind == BLACK && blacks < black.length) {
                f.bone(black[blacks++]).at(cap.x, y, cap.z).rotY(spin).rotZ(left <= 0 ? 0 : sin(t * 0.4 + i) * 0.3);
            } else if (cap.kind == GOLD && golds < gold.length && left > 0) {
                f.bone(gold[golds]).at(cap.x, y + 0.6f, cap.z).rotY(spin);
                f.bone(shadows[golds]).at(cap.x, 0, cap.z);
                golds++;
                if (t % 4 == 0) f.particle("WAX_ON", cap.x, 0.4f, cap.z, 3, 0.4f);
            } else if (cap.kind == DIAMOND && !jewel && left > 0) {
                jewel = true;
                f.bone(diamond).at(cap.x, y + 0.6f, cap.z).rotY(spin);
                if (t % 3 == 0) f.particle("END_ROD", cap.x, 0.6f, cap.z, 3, 0.5f);
            }
            if (left == 0 && cap.kind == BLACK) {
                f.sound("block.wood.fall", cap.x, 0.5f, cap.z, 2f, 0.6f);
                f.particle("CRIT", cap.x, 0.4f, cap.z, 8, 0.5f);
            }
        }
        for (int i = golds; i < gold.length; i++) hide(f, gold[i], shadows[i]);
        for (int i = blacks; i < black.length; i++) hide(f, black[i]);
        if (!jewel) hide(f, diamond);
        if (passed(t)) {
            f.notice("Every cap caught. Congratulations, graduate!", GOOD);
            f.particle("FIREWORK", 0, 4, 0, 60, 3f);
            starAll(f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        int mine = stage.actors.indexOf(me);
        Cap best = null;
        int seen = 0;
        for (Cap cap : caps) {
            if (cap.kind != GOLD || cap.land < t) continue;
            if (best == null || cap.land < best.land) {
                best = cap;
                seen = 0;
            }
            if (cap.land == best.land && seen++ == mine) best = cap;
        }
        if (best == null) return rest("Watch the sky");
        return me.distanceXZ(best.x, best.z) < 0.4f ? rest("Catch it") : Coach.run(best.x, best.z, "Get under your cap");
    }
}
