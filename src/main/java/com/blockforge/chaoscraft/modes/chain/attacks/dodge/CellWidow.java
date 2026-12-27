package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A spider with her eggs in an iron cage. She stabs once where you are and then to both sides of it, sweeps
 * the floor with spokes of web (jump them) and leaps onto you. When she sets her eggs down, smash all three
 * sacs before they hatch. Times match the cc_cell_widow model's animations.
 */
public class CellWidow extends JailBoss {
    private static final int SACS = 3, PUNCHES = 3, SPOKES = 4;
    private static final float SAC_AT = 7;

    private final Bone[] sacs = new Bone[SACS];
    private final Bone[] spokes = new Bone[SPOKES];
    private Bone wave;

    private Tasks.WeakPoints weak;
    private final float[][] places = new float[SACS][2];
    private final List<Hit.Circle> jabs = new ArrayList<>();
    private final List<Integer> jabAt = new ArrayList<>();
    private int nextJab;

    @Override
    public String model() {
        return "cc_cell_widow";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("stab", 1.1f, 2.4f), new Move("web", 1.2f, 3.0f), new Move("pounce", 1.3f, 2.6f));
    }

    @Override
    protected float jobSeconds() {
        return 22;
    }

    @Override
    protected String task() {
        return "Smash her three egg sacs before they hatch!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < SACS; i++) {
            Bone sac = sacs[i] = bone();
            sac.add(Part.box("bone_block", 0, 0.55f, 0, 0.9f, 1.1f, 0.9f).ghost());
            sac.add(Part.box("lime_stained_glass", 0, 0.75f, 0, 1.2f, 1.3f, 1.2f).glow(0x55FF66).ghost());
            sac.add(Part.box("cobweb", 0.45f, 0.45f, 0.3f, 1.0f, 1.0f, 1.0f).ghost());
            sac.add(Part.box("cobweb", -0.4f, 0.9f, -0.35f, 0.9f, 0.9f, 0.9f).ghost());
            sac.add(Part.box("white_wool", 0, 0.06f, 0, 1.8f, 0.12f, 1.8f).ghost());
        }
        for (int i = 0; i < SPOKES; i++) {
            Bone spoke = spokes[i] = bone();
            for (float d = 2; d < 11.5f; d += 1) {
                spoke.add(Part.box("cobweb", 0, 0.2f, d, 0.55f, 0.55f, 0.55f).ghost());
            }
            spoke.add(Part.box("white_wool", 0, 0.22f, 6.7f, 0.1f, 0.1f, 10).ghost());
        }
        wave = bone();
        wave.addAll(Shapes.ring("white_wool", 1, 36, 0.05f, 0.22f, 0.14f));
        wave.parts.forEach(Part::ghost);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "stab" -> beside(4);
            case "pounce" -> beside(8);
            default -> new Vector3f(0, 0, 0);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        act.origin.set(pos);
    }

    /** The second and third stabs land to either side of the first. */
    private static Vector3f flank(Act act, int side) {
        return new Vector3f(act.aim.x - cos(act.yaw) * side * 2.8f, 0, act.aim.z + sin(act.yaw) * side * 2.8f);
    }

    private static float sweepAngle(Act act, float u, int spoke) {
        return act.yaw + (float) (Math.PI / 2 * spoke + Math.PI / 4) + Math.max(0, u - 1.2f) * 1.25f;
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        if (act.kind.equals("job")) {
            for (int i = 0; i < jabs.size(); i++) {
                if (t >= jabAt.get(i) && t < jabAt.get(i) + 5) hits.add(jabs.get(i));
            }
            return;
        }
        Vector3f start = act.origin;
        switch (act.kind) {
            case "stab" -> {
                if (during(act, t, 1.1f, 1.25f)) {
                    hits.add(new Hit.Circle(act.aim.x, act.aim.z, 1.8f * size, 0, 2.4f));
                }
                if (during(act, t, 1.65f, 1.8f)) {
                    for (int side = -1; side <= 1; side += 2) {
                        Vector3f at = flank(act, side);
                        hits.add(new Hit.Circle(at.x, at.z, 1.7f * size, 0, 2.4f));
                    }
                }
            }
            case "web" -> {
                if (u < 1.2f || u > 2.8f) return;
                for (int i = 0; i < SPOKES; i++) {
                    float way = sweepAngle(act, u, i);
                    Vector3f a = ahead(start, way, 1.8f), b = ahead(start, way, 11.5f * size);
                    hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 0.35f, 0, 0.45f));
                }
            }
            case "pounce" -> {
                if (during(act, t, 1.3f, 1.45f)) {
                    hits.add(new Hit.Circle(act.aim.x, act.aim.z, 3.2f * size, 0, 2.6f));
                }
                if (u >= 1.55f && u <= 2.3f) {
                    hits.add(new Hit.Ring(act.aim.x, act.aim.z, (3.2f + (u - 1.55f) * 8) * size, 0.4f, 0, 0.55f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "stab" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.spider.ambient", pos.x, 2, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.1f)) stabbed(f, act.aim);
                if (moment(act, t, 1.65f)) {
                    stabbed(f, flank(act, 1));
                    stabbed(f, flank(act, -1));
                }
            }
            case "web" -> {
                if (moment(act, t, 0.7f)) f.sound("entity.spider.death", pos.x, 2, pos.z, 2f, 1.6f);
                if (u >= 1.2f && u <= 2.8f && t % 8 == 0) f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 3f, 0.6f);
            }
            case "pounce" -> {
                float k = clamp01((u - 0.82f) / 0.48f);
                pos.set(act.origin).lerp(act.aim, smooth(k));
                height = sin(Math.PI * k) * 3.5f;
                if (moment(act, t, 0.82f)) f.sound("entity.spider.ambient", pos.x, 2, pos.z, 3f, 1.4f);
                if (moment(act, t, 1.3f)) {
                    height = 0;
                    f.sound("item.mace.smash_ground", act.aim.x, 0, act.aim.z, 3f, 0.8f);
                    burst(f, "CLOUD", act.aim.x, act.aim.z, 2.5f, 14);
                }
            }
            default -> {
            }
        }
    }

    private void stabbed(Frame f, Vector3f at) {
        f.sound("item.trident.hit_ground", at.x, 0, at.z, 3f, 0.6f);
        f.particle("CRIT", at.x, 0.4f, at.z, 24, 0.7f);
        f.particle("SQUID_INK", at.x, 0.4f, at.z, 8, 0.5f);
    }

    // ---- the eggs ----

    @Override
    protected void begin(Act act, Frame f) {
        weak = new Tasks.WeakPoints();
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < SACS; i++) {
            double a = turn + Math.PI * 2 * i / SACS;
            places[i][0] = sin(a) * SAC_AT;
            places[i][1] = cos(a) * SAC_AT;
            weak.add("sac" + i, places[i][0], 0.9f, places[i][1], 0.9f, PUNCHES);
            f.particle("ITEM_SLIME", places[i][0], 0.5f, places[i][1], 20, 0.7f);
            f.sound("block.sculk_shrieker.place", places[i][0], 1, places[i][1], 2f, 0.7f);
        }
        jabs.clear();
        jabAt.clear();
        nextJab = now + 40;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        weak.declare(f);
        if (t >= nextJab && t + lead() < failAt(act)) {
            Vector3f at = stage.target.pos;
            jabs.add(new Hit.Circle(at.x, at.z, 1.7f * size, 0, 2.4f));
            jabAt.add(t + Math.max(24, lead()));
            nextJab = t + Math.round(70 / speed);
            replan();
        }
        for (int i = 0; i < jabs.size(); i++) {
            Hit.Circle c = jabs.get(i);
            int left = jabAt.get(i) - t;
            if (left > 0 && left <= 8) f.prop("jab" + jabAt.get(i), "item:trident", c.x(), left * 0.7f, c.z(), 0, 3);
            if (left == 0) stabbed(f, new Vector3f(c.x(), 0, c.z()));
        }
        if (t % 16 == 0) {
            for (int i = 0; i < SACS; i++) {
                if (!weak.broken("sac" + i)) {
                    f.sound("entity.turtle.egg_crack", places[i][0], 1, places[i][1], 2f, 0.6f + urgency(act, t));
                }
            }
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (weak.strike(id, now) && weak.broken(id)) replan();
    }

    @Override
    protected boolean done() {
        return weak != null && weak.allBroken();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return weak == null ? Coach.NONE : weak.coach(me, "Smash the egg sacs");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        if (!act.kind.equals("pounce")) height = 0;
        boolean eggs = act.kind.equals("job") && act.set && t >= act.go && weak != null && !finished(act)
                && t < failAt(act);
        for (int i = 0; i < SACS; i++) {
            if (!eggs || weak.broken("sac" + i)) {
                f.bone(sacs[i]).hide();
                continue;
            }
            float ripe = urgency(act, t);
            float throb = 1 + 0.08f * sin(t * (0.3 + ripe)) + 0.25f * ripe;
            float cracked = (PUNCHES - weak.health("sac" + i)) * 0.14f;
            f.bone(sacs[i]).at(places[i][0], 0, places[i][1]).scale(throb, throb - cracked, throb);
            if (t % 10 == i) f.particle("ITEM_SLIME", places[i][0], 1.6f, places[i][1], 3, 0.4f);
        }
        float u = act.set ? seconds(act, t) : -99;
        for (int i = 0; i < SPOKES; i++) {
            if (act.kind.equals("web") && u >= 0.6f && u <= 2.8f) {
                f.bone(spokes[i]).at(act.origin.x, 0, act.origin.z).rotY(sweepAngle(act, u, i));
            } else {
                f.bone(spokes[i]).hide();
            }
        }
        if (act.kind.equals("pounce") && u >= 1.55f && u <= 2.3f) {
            float r = (3.2f + (u - 1.55f) * 8) * size;
            f.bone(wave).at(act.aim.x, 0, act.aim.z).scale(r, 1, r);
        } else {
            f.bone(wave).hide();
        }
    }
}
