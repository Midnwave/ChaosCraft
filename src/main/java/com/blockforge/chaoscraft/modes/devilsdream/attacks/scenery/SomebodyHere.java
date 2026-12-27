package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightTask;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Nobody is there. Their footprints are, walking up to you, and their breath. Punch the empty air above
 * the newest print until each of them is gone, before they get near enough to take hold.
 */
final class SomebodyHere extends NightTask {
    private static final int PRINTS = 7;

    private static final class Visitor {
        float x, z, heading;
        int health, struckAt = -100, waits, steps;
    }

    private Visitor[] visitors;
    private Bone[] bodies;
    private Bone[][] prints;
    private Bone coat;
    private int count, punches;
    private float walk;
    private float[][][] trail;

    @Override
    protected void make() {
        count = Math.round(stage.option("visitors"));
        punches = Math.round(stage.option("punches"));
        walk = Math.min(0.13f, 0.065f * stage.option("walk") * stage.speed());
        visitors = new Visitor[count];
        bodies = bones(count);
        prints = new Bone[count][];
        trail = new float[count][PRINTS][];
        float turn = roll(0, TAU);
        for (int i = 0; i < count; i++) {
            Visitor v = new Visitor();
            float[] at = polar(turn + TAU * i / count, roll(9.5f, 11.5f));
            v.x = at[0];
            v.z = at[1];
            v.health = punches;
            visitors[i] = v;
            // What you see of them for a moment when you hit one
            box(bodies[i], "white_stained_glass", 0, 1.3f, 0, 0.85f, 1.6f, 0.5f);
            box(bodies[i], "white_stained_glass", 0, 2.45f, 0, 0.6f, 0.65f, 0.6f);
            box(bodies[i], "white_stained_glass", -0.2f, 0.25f, 0, 0.26f, 0.5f, 0.3f);
            box(bodies[i], "white_stained_glass", 0.2f, 0.25f, 0, 0.26f, 0.5f, 0.3f);
            box(bodies[i], "white_stained_glass", -0.6f, 1.2f, 0.25f, 0.2f, 1.7f, 0.25f);
            box(bodies[i], "white_stained_glass", 0.6f, 1.2f, 0.25f, 0.2f, 1.7f, 0.25f);
            box(bodies[i], "black_concrete", -0.14f, 2.5f, 0.31f, 0.13f, 0.22f, 0.03f);
            box(bodies[i], "black_concrete", 0.14f, 2.5f, 0.31f, 0.13f, 0.22f, 0.03f);
            prints[i] = bones(PRINTS);
            for (Bone print : prints[i]) {
                box(print, "black_concrete", 0, 0.02f, -0.12f, 0.36f, 0.03f, 0.55f);
                box(print, "black_concrete", 0, 0.02f, 0.3f, 0.42f, 0.03f, 0.22f);
                for (int k = -1; k <= 1; k++) box(print, "black_concrete", k * 0.14f, 0.02f, 0.5f, 0.1f, 0.03f, 0.1f);
            }
        }
        coat = bone();
        box(coat, "dark_oak_log", 0, 2.2f, 0, 0.4f, 4.4f, 0.4f);
        box(coat, "dark_oak_planks", 0, 0.15f, 0, 2.2f, 0.3f, 0.3f);
        box(coat, "dark_oak_planks", 0, 0.15f, 0, 0.3f, 0.3f, 2.2f);
        box(coat, "dark_oak_planks", 0, 4.2f, 0, 2.0f, 0.2f, 0.2f);
        box(coat, "black_wool", 0.1f, 2.7f, -0.3f, 1.4f, 2.5f, 0.4f);
        box(coat, "black_wool", 0, 4.6f, 0, 1.5f, 0.2f, 1.5f);
        box(coat, "black_wool", 0, 5.0f, 0, 0.85f, 0.65f, 0.85f);
    }

    @Override
    protected int window() {
        return count * (punches * 16 + 80) + 280;
    }

    @Override
    protected String task() {
        return "Punch the air where their footprints end";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private Actor nearest(Visitor v) {
        Actor best = stage.target;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(v.x, v.z) < best.distanceXZ(v.x, v.z)) best = actor;
        }
        return best;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() - 30) return;
        for (int i = 0; i < count; i++) {
            Visitor v = visitors[i];
            if (v.health <= 0) continue;
            if (t >= stage.warn()) f.target("visitor" + i, v.x, 1.4f, v.z, 0.8f);
            Actor prey = nearest(v);
            float distance = prey.distanceXZ(v.x, v.z);
            v.heading = (float) Math.atan2(prey.pos.x - v.x, prey.pos.z - v.z);
            if (t < v.waits) continue;
            if (distance <= 2.3f && roomFor(t)) {
                // Close enough to take hold
                threats.add(new Hit.Circle(prey.pos.x, prey.pos.z, 1.4f, 0, 3), t + 18, 3);
                v.waits = t + 60;
                f.sound("entity.zombie.ambient", v.x, 2, v.z, 3, 0.5f);
                continue;
            }
            float step = Math.min(walk, Math.max(0, distance - 2.2f));
            v.x += sin(v.heading) * step;
            v.z += cos(v.heading) * step;
            // A print every stride
            if (t % 10 == i % 10) {
                float side = v.steps % 2 == 0 ? 0.3f : -0.3f;
                trail[i][v.steps % PRINTS] = new float[]{v.x + cos(v.heading) * side, v.z - sin(v.heading) * side,
                        v.heading};
                v.steps++;
                f.sound("block.wood.step", v.x, 0.2f, v.z, 2.5f, 0.6f);
            }
        }
        // Having lunged, they draw back into the dark
        for (int i = 0; i < count; i++) {
            Visitor v = visitors[i];
            if (v.health > 0 && t == v.waits - 38) {
                float[] back = within(v.x - sin(v.heading) * 5, v.z - cos(v.heading) * 5, 12);
                v.x = back[0];
                v.z = back[1];
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("visitor")) return;
        Visitor v = visitors[id.charAt(7) - '0'];
        if (v.health <= 0 || now - v.struckAt < 8) return;
        v.health--;
        v.struckAt = now;
        float[] back = within(v.x - sin(v.heading) * 1.2f, v.z - cos(v.heading) * 1.2f, 12.5f);
        v.x = back[0];
        v.z = back[1];
    }

    @Override
    protected boolean done() {
        for (Visitor v : visitors) if (v.health > 0) return false;
        return true;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        put(f, coat, 0, -6 * (1 - rise), 14.5f);
        for (int i = 0; i < count; i++) {
            Visitor v = visitors[i];
            boolean alive = v.health > 0;
            if (alive && t - v.struckAt < 16 || !alive && t - v.struckAt < 30) {
                float fade = alive ? 1 : 1 - smooth((t - v.struckAt - 8) / 22f);
                put(f, bodies[i], v.x, 0, v.z).rotY(v.heading).scale(1, Math.max(0.05f, fade), 1);
            } else {
                hide(f, bodies[i]);
            }
            if (t == v.struckAt + 1) {
                f.sound(alive ? "entity.vex.hurt" : "entity.vex.death", v.x, 1.5f, v.z, 3, 0.5f);
                f.particle(alive ? "CRIT" : "SOUL", v.x, 1.6f, v.z, alive ? 20 : 30, 0.6f);
            }
            if (alive && t > 16 && t % 7 == i) {
                f.particle("WHITE_SMOKE", v.x + sin(v.heading) * 0.5f, 2.4f, v.z + cos(v.heading) * 0.5f, 6, 0.15f);
            }
            for (int k = 0; k < PRINTS; k++) {
                float[] print = trail[i][k];
                if (print == null || !alive) {
                    hide(f, prints[i][k]);
                    continue;
                }
                put(f, prints[i][k], print[0], 0, print[1]).rotY(print[2]);
                if (k == Math.floorMod(v.steps - 1, PRINTS) && t % 4 == 0) {
                    f.dust(0x8020C0, print[0], 0.15f, print[1], 3, 0.25f, 1.0f);
                }
            }
        }
        if (t % 50 == 20) f.sound("entity.phantom.ambient", 0, 3, 14, 3, 0.5f);
        if (t % 4 == 0) {
            float[] mote = polar(t * 0.17, 4 + (t % 37) / 4f);
            f.particle("ASH", mote[0], 2, mote[1], 16, 2);
        }
        if (t == 4) f.notice("Somebody is in the room", 0xB090FF);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        int best = -1;
        for (int i = 0; i < count; i++) {
            if (visitors[i].health > 0 && (best < 0
                    || me.distanceXZ(visitors[i].x, visitors[i].z) < me.distanceXZ(visitors[best].x, visitors[best].z))) {
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        Visitor v = visitors[best];
        float dx = v.x - me.pos.x, dz = v.z - me.pos.z;
        float distance = (float) Math.hypot(dx, dz);
        float go = distance > 3 ? (distance - 3) / distance : 0;
        Coach coach = (go > 0 ? Coach.run(me.pos.x + dx * go, me.pos.z + dz * go, "Follow the prints")
                : new Coach(null, null, false, false, false, "Punch!")).lookingAt(v.x, v.z);
        return distance <= 3.5f ? coach.striking("visitor" + best) : coach;
    }
}
