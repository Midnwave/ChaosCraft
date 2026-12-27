package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyJob;

import java.util.ArrayList;
import java.util.List;

/**
 * Campfire safety lesson: the bonfire has got too big. Fetch bucket after bucket of water and put it
 * out while it spits embers at you.
 */
class CampfireSafety extends ToyJob {
    private static final float YARD = 13f;
    private static final float FIRE_Z = 6f;
    private static final float GOAL_Z = 3.4f;

    private Bone camp, goal;
    private Bone[] flames, troughs, tents;
    private Tasks.Carry[] carries;
    private int trips, trip, gap, fuse, pouredAt = -100;
    private float ember;
    private final List<float[]> embers = new ArrayList<>();

    @Override
    protected void make() {
        trips = Math.round(stage.option("trips"));
        gap = beat(stage.option("ember-gap"), 22);
        fuse = beat(32, 26);
        ember = stage.option("ember-size") * stage.size();
        carries = new Tasks.Carry[trips];
        troughs = new Bone[trips];
        double a = Math.toRadians(100 + stage.random.nextFloat() * 160);
        for (int i = 0; i < trips; i++) {
            float x = sin(a) * 9;
            float z = cos(a) * 9;
            carries[i] = new Tasks.Carry(x, z, 0, GOAL_Z);
            troughs[i] = bone();
            Toy.round(troughs[i], "barrel", x, 0, z, 0.75f, 0.5f);
            troughs[i].add(Toy.box("blue_stained_glass", x, 0.55f, z, 1.1f, 0.12f, 1.1f));
            a = Math.toRadians(100 + ((Math.toDegrees(a) - 100 + 80 + stage.random.nextFloat() * 50) % 160));
        }

        camp = bone();
        for (int i = 0; i < 14; i++) {
            double s = Math.PI * 2 * i / 14;
            camp.add(Toy.box(i % 2 == 0 ? "cobblestone" : "stone", sin(s) * 1.7f, 0.2f, FIRE_Z + cos(s) * 1.7f, 0.6f, 0.4f, 0.6f).rotY(s));
        }
        for (int i = 0; i < 8; i++) {
            double s = Math.PI * 2 * i / 8;
            camp.add(Toy.beam(i % 2 == 0 ? "oak_log" : "dark_oak_log", sin(s) * 1.4f, 0.1f, FIRE_Z + cos(s) * 1.4f,
                    -sin(s) * 0.15f, 2.3f, FIRE_Z - cos(s) * 0.15f, 0.3f));
        }
        flames = new Bone[5];
        for (int i = 0; i < flames.length; i++) {
            flames[i] = bone();
            flames[i].add(Toy.box("fire", 0, 0.9f, 0, 1.6f, 1.8f, 1.6f));
            flames[i].add(Toy.box("orange_stained_glass", 0, 0.45f, 0, 0.5f, 0.9f, 0.5f).rotY(0.7));
        }
        tents = new Bone[3];
        for (int i = 0; i < tents.length; i++) {
            tents[i] = bone();
            String cloth = i == 0 ? "green_wool" : i == 1 ? "orange_wool" : "light_blue_wool";
            for (int k = -1; k <= 1; k += 2) {
                tents[i].add(Toy.box(cloth, k * 0.8f, 1.0f, 0, 0.15f, 2.6f, 2.6f).rotZ(k * 0.7));
            }
            tents[i].add(Toy.box("stripped_oak_log[axis=z]", 0, 2.05f, 0, 0.2f, 0.2f, 3.0f));
        }
        goal = bone();
        Toy.ring(goal, "light_blue_concrete", 0, 0.08f, GOAL_Z, 1.3f, 16, 0.18f, 0.06f);
    }

    @Override
    protected float yardRadius() {
        return YARD;
    }

    @Override
    protected int window() {
        return trips * 190 + 140;
    }

    @Override
    protected String task() {
        return "Fetch water and put the fire out";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() - 10 && (t - stage.warn() + 10) % gap == 0) {
            for (Actor actor : stage.actors) {
                float x = actor.pos.x + actor.velocity.x * fuse * 0.3f;
                float z = actor.pos.z + actor.velocity.z * fuse * 0.3f;
                embers.add(new float[]{x, z, t + fuse});
            }
        }
        if (t < stage.warn()) return;
        Tasks.Carry carry = carries[trip];
        boolean held = carry.held();
        carry.update(stage.actors);
        if (!held && carry.held()) f.sound("item.bucket.fill", carry.x(), 1, carry.z(), 3f, 1.2f);
        if (carry.delivered()) {
            pouredAt = t;
            if (trip < trips - 1) {
                trip++;
                f.notice("Good! Fetch another bucket", 0x80C0FF);
            }
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Circle(0, FIRE_Z, 1.5f, 0, 3));
        for (float[] e : embers) {
            if (t >= e[2] && t < e[2] + 3) hits.add(new Hit.Circle(e[0], e[1], ember, 0, 2));
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return carries[trips - 1].delivered();
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(camp).at(0, -down, 0);
        for (int i = 0; i < tents.length; i++) {
            double a = Math.PI * (0.62 + i * 0.38);
            f.bone(tents[i]).at(sin(a) * 12, -down, cos(a) * 12).rotY(a);
        }
        int poured = 0;
        for (Tasks.Carry carry : carries) if (carry.delivered()) poured++;
        float left = 1 - poured / (float) trips;
        for (int i = 0; i < flames.length; i++) {
            double a = Math.PI * 2 * i / flames.length;
            float r = i == 0 ? 0 : 0.8f;
            float big = succeeded() ? 0 : (0.45f + left * 0.75f) * (1 + sin(t * 0.7 + i * 2) * 0.14f);
            if (!succeeded() && t >= deadline()) big *= 1.8f;
            if (big <= 0) f.bone(flames[i]).hide();
            else f.bone(flames[i]).at(sin(a) * r, 0.2f - down, FIRE_Z + cos(a) * r).rotY(i + t * 0.05).scale(big);
        }
        if (!succeeded()) {
            f.particle("FLAME", 0, 2.2f, FIRE_Z, (int) (6 + left * 14), 0.7f);
            f.particle("CAMPFIRE_COSY_SMOKE", 0, 4, FIRE_Z, 1, 0.5f);
            if (t % 12 == 0) f.sound("block.campfire.crackle", 0, 1, FIRE_Z, 3f, 0.8f);
        } else if (t % 8 == 0) {
            f.particle("CLOUD", 0, 1, FIRE_Z, 6, 0.8f);
        }
        for (int i = 0; i < trips; i++) f.bone(troughs[i]).at(0, -down, 0);
        Tasks.Carry carry = carries[trip];
        if (!carry.delivered()) {
            float y = carry.held() ? 2.6f : 1.2f + sin(t * 0.12) * 0.2f;
            f.prop("bucket", "item:water_bucket", carry.x(), y, carry.z(), t * 4, 1.8f);
            f.bone(goal).at(0, -down * 0.2f, 0);
            if (t % 8 == 0 && t < deadline()) {
                if (carry.held()) f.dust(0x40A0FF, 0, 0.6f, GOAL_Z, 8, 0.8f, 1.4f);
                else f.particle("END_ROD", carry.x(), 2, carry.z(), 3, 0.25f);
            }
        } else {
            hide(f, goal);
        }
        if (t == pouredAt) {
            f.sound("item.bucket.empty", 0, 2, FIRE_Z, 3f, 1f);
            f.sound("block.fire.extinguish", 0, 1, FIRE_Z, 3f, 0.8f);
            f.particle("SPLASH", 0, 2, FIRE_Z, 120, 1.4f);
            f.particle("LARGE_SMOKE", 0, 1.5f, FIRE_Z, 40, 1f);
        }
        for (int i = Math.max(0, embers.size() - 20); i < embers.size() && !succeeded(); i++) {
            float[] e = embers.get(i);
            int into = t - ((int) e[2] - fuse);
            if (into < 0 || into > fuse + 3) continue;
            if (into < fuse) {
                float u = into / (float) fuse;
                f.prop("ember" + i, "item:fire_charge", lerp(0, e[0], u), 2 + 6 * u * (1 - u) - 1.7f * u * u,
                        lerp(FIRE_Z, e[1], u), t * 30, 1.2f);
                if (t % 4 == 0) f.warn(new Hit.Circle(e[0], e[1], ember, 0, 2), 0xFF5020);
                if (t % 3 == 0) f.particle("SMOKE", lerp(0, e[0], u), 2 + 6 * u * (1 - u) - 1.7f * u * u, lerp(FIRE_Z, e[1], u), 2, 0.1f);
            } else if (into == fuse) {
                f.sound("item.firecharge.use", e[0], 0.5f, e[1], 2f, 1.1f);
                f.particle("LAVA", e[0], 0.3f, e[1], 10, ember * 0.4f);
                f.particle("FLAME", e[0], 0.5f, e[1], 25, ember * 0.6f);
            }
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (t < stage.warn()) return new Coach(null, null, false, false, false, "That fire is too big!");
        return carries[trip].coach(me, "Fetch the water", "Pour it on the fire");
    }
}
