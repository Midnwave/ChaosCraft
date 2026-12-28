package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Blight;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Nimble;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The farm has caught it. Sick animals wander into place, and when they shudder the rot jumps: be in
 * nobody's circle, not theirs and not each other's. Then one sneezes a wave to hop.
 */
public class Contagion extends Blight {
    private static final String[] BEASTS = {"mob:sheep", "mob:wolf", "mob:fox", "mob:rabbit", "mob:panda"};
    private static final int WALK = 30;
    /** How near two people have to be for the rot to pass between them. */
    private static final float BETWEEN = 2.4f;

    private final Nimble nimble = new Nimble();
    private final Map<UUID, float[]> chosen = new HashMap<>();
    private Bone farm;
    private Bone[] waves;
    private float[][][] spots;
    private int count, pulses, every, chosenFor = -1;
    private float reach;

    @Override
    protected void build() {
        count = Math.round(stage.option("animals"));
        pulses = Math.round(stage.option("pulses"));
        every = WALK + notice() + Math.max(26, ticks(34));
        reach = stage.option("rot-radius") * Math.min(1.2f, stage.size());
        spots = new float[pulses + 1][count][2];
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < count; i++) {
            float[] at = around(i, count, 8, turn);
            spots[0][i][0] = at[0];
            spots[0][i][1] = at[1];
        }
        farm = bone();
        for (int i = 0; i < 28; i++) {
            float[] at = around(i, 28, 12.4f, 0);
            float[] to = around(i + 1, 28, 12.4f, 0);
            farm.add(Rot.box("dark_oak_fence", at[0], 0.6f, at[1], 0.4f, 1.2f, 0.4f));
            if (i % 4 != 3) farm.add(Rot.beam("dark_oak_planks", at[0], 0.9f, at[1], to[0], 0.9f, to[1], 0.14f));
        }
        for (int i = 0; i < 5; i++) {
            float[] at = around(i, 5, 13.6f, 0.4f);
            farm.add(Rot.box("hay_block", at[0], 0.6f, at[1], 1.6f, 1.2f, 1.2f).rotY(i));
            farm.add(Rot.box("sculk", at[0], 1.35f, at[1], 1.0f, 0.4f, 0.8f).rotY(i + 0.5));
            Rot.deadTree(farm, at[0] * 1.15f, at[1] * 1.15f, i);
        }
        waves = new Bone[2];
        for (int w = 0; w < 2; w++) {
            waves[w] = bone();
            Rot.hoop(waves[w], "warped_wart_block", 1, 24, 0.06f, 0.35f, 0.18f);
        }
        yard(Fence.circle(0, 0, 11));
    }

    private static float[] around(int index, int of, float radius, float turn) {
        double a = turn + Math.PI * 2 * index / of;
        return new float[]{sin(a) * radius, cos(a) * radius};
    }

    /** Picks where they wander this time: one of them comes for you. */
    private void wander(int p) {
        int seeker = stage.random.nextInt(count);
        for (int i = 0; i < count; i++) {
            float x, z;
            if (i == seeker) {
                x = stage.target.pos.x;
                z = stage.target.pos.z;
            } else {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float r = 2 + stage.random.nextFloat() * 7.5f;
                x = sin(a) * r;
                z = cos(a) * r;
            }
            spots[p + 1][i][0] = x;
            spots[p + 1][i][1] = z;
        }
    }

    private int strike(int p) {
        return stage.warn() + p * every + WALK + notice();
    }

    @Override
    public int duration() {
        return stage.warn() + pulses * every + 20;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - stage.warn();
        int p = since < 0 ? -1 : Math.min(pulses - 1, since / every);
        int into = since < 0 ? -1 : since - p * every;
        if (p >= 0 && into == 0 && since / every < pulses) wander(p);
        if (p >= 0 && into == WALK && since / every < pulses) {
            int when = strike(p);
            for (float[] at : spots[p + 1]) plan(when, 3, new Hit.Circle(at[0], at[1], reach, 0, 3));
            // One of them sneezes afterwards
            float[] from = spots[p + 1][stage.random.nextInt(count)];
            float speed = 0.3f * stage.speed();
            for (int k = 0; k * speed < 22; k++) {
                plan(when + 14 + k, 1, new Hit.Ring(from[0], from[1], 1 + k * speed, 0.5f, 0, 0.4f));
            }
            f.sound("entity.zombie.infect", 0, 1, 0, 3f, 0.6f);
            f.notice("BE IN NOBODY'S CIRCLE", Rot.SICK);
        }
        Rot.pose(f, farm).at(0, -5 * (1 - smooth(t / 26f)), 0);
        float walk = p < 0 ? 0 : smooth(into / (float) WALK);
        int due = p < 0 ? strike(0) : strike(p);
        for (int i = 0; i < count; i++) {
            float[] a = spots[p < 0 ? 0 : p][i], b = spots[p < 0 ? 0 : p + 1][i];
            float x = lerp(a[0], b[0], walk), z = lerp(a[1], b[1], walk);
            float shudder = due - t > 0 && due - t < 14 ? 0.15f * sin(t * 2.4 + i) : 0;
            float hop = walk > 0 && walk < 1 ? Math.abs(sin(t * 0.6 + i)) * 0.35f : 0;
            float yaw = walk < 1 ? (float) Math.toDegrees(Math.atan2(a[0] - b[0], b[1] - a[1])) : t + i * 70;
            f.prop("beast" + i, BEASTS[i % BEASTS.length], x + shudder, hop, z, yaw, 1.4f);
            if (t % 5 == 0) Rot.ringDust(f, due - t > 0 && due - t < 20 ? Rot.BLOOD : Rot.SICK, x, z, reach - 0.3f, 0.1f, 14);
            if (t % 9 == i % 9) f.particle("ITEM_SLIME", x, 1.3f, z, 3, 0.4f);
            if (t == due) {
                Rot.burst(f, x, 0.8f, z, reach * 0.6f);
                f.particle("SNEEZE", x, 0.6f, z, 16, reach * 0.5f);
            }
        }
        if (p >= 0 && t == due) f.sound("entity.zombie_villager.converted", 0, 1, 0, 3f, 0.6f);
        // Each player carries the rot too
        List<Actor> actors = stage.actors;
        for (int i = 0; i < actors.size(); i++) {
            Actor one = actors.get(i);
            if (t % 5 == 0) Rot.ringDust(f, Rot.PURPLE, one.pos.x, one.pos.z, BETWEEN / 2, 0.2f, 10);
            if (p < 0 || t < due || t > due + 2) continue;
            for (int k = 0; k < actors.size(); k++) {
                if (k != i && one.distanceXZ(actors.get(k).pos.x, actors.get(k).pos.z) < BETWEEN) {
                    f.hit(new Hit.Circle(one.pos.x, one.pos.z, 0.2f, 0, 3));
                    break;
                }
            }
        }
        for (int w = 0; w < 2; w++) f.bone(waves[w]).hide();
        int slot = 0;
        for (Hit hit : planned(t)) {
            if (hit instanceof Hit.Ring ring && slot < waves.length) {
                Rot.pose(f, waves[slot++]).at(ring.x(), 0, ring.z()).scale(ring.radius(), 1, ring.radius());
            }
        }
        if (t % 8 == 0) f.particle("WARPED_SPORE", 0, 3, 0, 60, 8f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int since = t - stage.warn();
        int p = since < 0 ? -1 : Math.min(pulses - 1, since / every);
        Coach want = Coach.NONE;
        if (p >= 0 && since - p * every > WALK && t <= strike(p) + 2) {
            if (chosenFor != p) {
                chosen.clear();
                chosenFor = p;
                for (Actor actor : stage.actors) chosen.put(actor.id, clear(actor, p));
            }
            float[] spot = chosen.get(me.id);
            if (spot != null) want = Coach.run(spot[0], spot[1], "Stand clear of them all");
        }
        return nimble.advise(t, me, this::at, leash(t), want);
    }

    /** The nearest spot out of every circle that nobody else has taken. */
    private float[] clear(Actor me, int p) {
        return nearest(me, (x, z) -> {
            if (Math.hypot(x, z) > 10.5) return false;
            for (float[] at : spots[p + 1]) {
                if (Math.hypot(x - at[0], z - at[1]) < reach + 0.7f) return false;
            }
            for (float[] other : chosen.values()) {
                if (other != null && Math.hypot(x - other[0], z - other[1]) < BETWEEN + 0.6f) return false;
            }
            return true;
        }, 14);
    }
}
