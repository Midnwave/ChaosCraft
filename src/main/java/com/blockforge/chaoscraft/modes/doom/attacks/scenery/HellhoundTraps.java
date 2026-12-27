package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Hellhounds are loose in the arena. Each goes straight for the nearest player, so put an open cage
 * between you and it and let it run in; the door drops behind it.
 */
public class HellhoundTraps extends DoomJob {
    private static final float CAGES = 7;

    private Bone[] cages, doors;
    private float[][] cage, hounds;
    private int[] caged;
    private int[] resting;
    private float[] facing;
    private int count;
    private float[] plan;

    @Override
    protected void make() {
        count = Math.round(stage.option("hounds"));
        int traps = count + 1;
        cage = new float[traps][];
        cages = new Bone[traps];
        doors = new Bone[traps];
        caged = new int[traps];
        java.util.Arrays.fill(caged, -1);
        float turn = stage.random.nextFloat() * TAU;
        for (int i = 0; i < traps; i++) {
            cage[i] = around(i, traps, CAGES, turn);
            cages[i] = bone();
            for (int c = 0; c < 4; c++) {
                float x = c % 2 == 0 ? -1.2f : 1.2f, z = c < 2 ? -1.2f : 1.2f;
                cages[i].add(block("polished_blackstone", x, 1.3f, z, 0.3f, 2.6f, 0.3f));
            }
            for (float side : new float[]{-1.2f, 1.2f}) {
                cages[i].add(block("iron_chain[axis=x]", 0, 2.6f, side, 2.4f, 0.5f, 0.5f));
                cages[i].add(block("iron_chain[axis=z]", side, 2.6f, 0, 0.5f, 0.5f, 2.4f));
            }
            add(cages[i], Shapes.disc("polished_blackstone_pressure_plate", 1.1f, 0.08f, 0.05f, 2));
            doors[i] = bone();
            for (float u = -0.8f; u <= 0.81f; u += 0.4f) {
                doors[i].add(block("iron_bars", u, 0, -1.2f, 0.4f, 2.4f, 0.4f));
                doors[i].add(block("iron_bars", u, 0, 1.2f, 0.4f, 2.4f, 0.4f));
                doors[i].add(block("iron_bars", -1.2f, 0, u, 0.4f, 2.4f, 0.4f));
                doors[i].add(block("iron_bars", 1.2f, 0, u, 0.4f, 2.4f, 0.4f));
            }
        }
        hounds = new float[count][];
        resting = new int[count];
        facing = new float[count];
        for (int i = 0; i < count; i++) {
            // Between two cages, so nobody standing still has one run into a trap for them
            hounds[i] = around(i, traps, 12, turn + TAU / traps / 2);
        }
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return 200 + count * 170;
    }

    @Override
    protected String task() {
        return "Lead the hounds into the cages!";
    }

    private boolean caught(int hound) {
        for (int c : caged) if (c == hound) return true;
        return false;
    }

    /** Even at the fastest settings a hound stays slower than a sprinting player. */
    private float run() {
        return Math.min(0.2f, stage.option("hound-speed") * stage.speed());
    }

    private float bite() {
        return stage.option("bite-radius") * Math.min(1.4f, stage.size());
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (caught(i) || t < resting[i]) continue;
            hits.add(new Hit.Circle(hounds[i][0], hounds[i][1], bite(), 0, 1.6f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        float speed = run();
        for (int i = 0; i < count; i++) {
            if (caught(i)) continue;
            Actor prey = stage.target;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(hounds[i][0], hounds[i][1]) < prey.distanceXZ(hounds[i][0], hounds[i][1])) prey = actor;
            }
            float dx = prey.pos.x - hounds[i][0], dz = prey.pos.z - hounds[i][1];
            float far = (float) Math.hypot(dx, dz);
            if (t < resting[i]) continue;
            if (far < bite() * 0.8f) {
                // It got its bite; it backs off to come again
                resting[i] = t + ticks(34);
                f.sound("entity.wolf.growl", hounds[i][0], 1, hounds[i][1], 2f, 0.5f);
                continue;
            }
            facing[i] = angle(dx, dz);
            float step = Math.min(far, speed);
            hounds[i][0] += dx / far * step;
            hounds[i][1] += dz / far * step;
            for (int c = 0; c < cage.length; c++) {
                if (caged[c] >= 0 || Math.hypot(hounds[i][0] - cage[c][0], hounds[i][1] - cage[c][1]) > 1.2f) continue;
                caged[c] = i;
                hounds[i][0] = cage[c][0];
                hounds[i][1] = cage[c][1];
                f.sound("block.iron_door.close", cage[c][0], 1, cage[c][1], 4f, 0.5f);
                f.sound("entity.wolf.whine", cage[c][0], 1, cage[c][1], 3f, 0.6f);
                f.particle("CRIT", cage[c][0], 1, cage[c][1], 30, 1.2f);
                break;
            }
        }
    }

    @Override
    protected boolean done() {
        int trapped = 0;
        for (int c : caged) if (c >= 0) trapped++;
        return trapped >= count;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 24f);
        for (int c = 0; c < cage.length; c++) {
            f.bone(cages[c]).at(cage[c][0], -3 * (1 - rise), cage[c][1]);
            f.bone(doors[c]).at(cage[c][0], caged[c] >= 0 ? 1.3f : 4.4f - 6 * (1 - rise), cage[c][1]);
            if (caged[c] < 0 && t % 8 == 0) halo(f, 0x66FF66, cage[c][0], cage[c][1], 1.2f, 0.2f, 14);
        }
        for (int i = 0; i < count; i++) {
            float x = hounds[i][0], z = hounds[i][1];
            float y = caught(i) || t < stage.warn() ? 0 : Math.abs(sin(t * 0.5 + i)) * 0.25f;
            f.prop("hound" + i, "mob:wolf", x, y - 2 * (1 - rise), z, facing[i], 2.0f);
            if (caught(i)) {
                if (t % 6 == 0) f.particle("SMOKE", x, 1, z, 4, 0.5f);
            } else if (t % 2 == 0) {
                f.particle("FLAME", x, 1.1f, z, 4, 0.35f);
                f.particle("SMALL_FLAME", x - sin(facing[i]), 0.15f, z - cos(facing[i]), 3, 0.2f);
                if (t % 4 == 0 && t >= resting[i]) halo(f, 0xFF2200, x, z, bite(), 0.15f, 10);
            }
            if (!caught(i) && t % 40 == i * 11 % 40) f.sound("entity.wolf.growl", x, 1, z, 3f, 0.5f);
        }
        if (t == 0) f.sound("entity.wolf.ambient", 0, 2, 8, 4f, 0.5f);
        if (t % 4 == 0) f.particle("CRIMSON_SPORE", 0, 3, 0, 30, 8);
    }

    /** Tries spots to run to against the way the hounds chase, and takes the one that traps soonest. */
    @Override
    public Coach coach(int t, Actor me) {
        if (succeeded() || t < 2) return Coach.NONE;
        if (plan == null || t % 5 == 0) {
            float cost = plan == null ? Float.MAX_VALUE : trial(plan, t, me) - 25;
            List<float[]> spots = new ArrayList<>();
            // Straight behind each open cage from each loose hound, then a spread of places to run to
            for (int c = 0; c < cage.length; c++) {
                for (int i = 0; i < count; i++) {
                    float dx = cage[c][0] - hounds[i][0], dz = cage[c][1] - hounds[i][1];
                    float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
                    if (caged[c] < 0 && !caught(i)) {
                        spots.add(within(cage[c][0] + dx / length * 3.4f, cage[c][1] + dz / length * 3.4f, 0, 0, 12.5f));
                    }
                }
            }
            for (float x = -11.25f; x <= 12; x += 2.5f) {
                for (float z = -11.25f; z <= 12; z += 2.5f) {
                    if (x * x + z * z <= 156) spots.add(new float[]{x, z});
                }
            }
            for (float[] spot : spots) {
                float price = trial(spot, t, me);
                if (price < cost) {
                    cost = price;
                    plan = spot;
                }
            }
        }
        return Coach.run(plan[0], plan[1], "Put a cage between you");
    }

    /**
     * Plays the chase forward with a player running to this spot: ticks until a hound is trapped,
     * or far more if one bites first.
     */
    private float trial(float[] spot, int t, Actor me) {
        float speed = run();
        float px = me.pos.x, pz = me.pos.z, closest = 30;
        float[][] at = new float[count][];
        for (int i = 0; i < count; i++) at[i] = hounds[i].clone();
        for (int k = 1; k <= 120; k++) {
            float dx = spot[0] - px, dz = spot[1] - pz;
            float far = (float) Math.hypot(dx, dz);
            if (far > 0.01f) {
                px += dx / far * Math.min(far, 0.28f);
                pz += dz / far * Math.min(far, 0.28f);
            }
            for (int i = 0; i < count; i++) {
                if (caught(i) || t + k < resting[i]) continue;
                float hx = px - at[i][0], hz = pz - at[i][1];
                float off = Math.max(0.01f, (float) Math.hypot(hx, hz));
                if (t + k >= stage.warn()) {
                    at[i][0] += hx / off * Math.min(off, speed);
                    at[i][1] += hz / off * Math.min(off, speed);
                    if (off - speed < bite() + 0.4f) return 2000 - k;
                }
                closest = Math.min(closest, off);
                for (int c = 0; c < cage.length; c++) {
                    if (caged[c] < 0 && Math.hypot(at[i][0] - cage[c][0], at[i][1] - cage[c][1]) <= 1.15f) return k;
                }
            }
        }
        return 1000 - closest;
    }

    @Override
    protected Coach job(int t, Actor me) {
        return Coach.NONE;
    }
}
