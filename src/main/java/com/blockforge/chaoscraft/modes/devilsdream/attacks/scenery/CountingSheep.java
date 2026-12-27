package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightTask;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Sheep go round and round hopping the fences, as they should when you cannot sleep. One of them never
 * hops: it walks straight through. Punch that one, and then the next. The flock stampedes all the while.
 */
final class CountingSheep extends NightTask {
    private static final float RING = 7.6f;
    private static final int FENCES = 4;

    private Bone moon;
    private Bone[] fences, stars;
    private float[] base, born;
    private int[] goneUntil;
    private int count, wolves, found, wolf, every, stampedes, struckAt = -100;
    private float spin, turn;
    private final float[][] runs = new float[3][4];
    private final int[] runAt = {-200, -200, -200};

    @Override
    protected void make() {
        count = Math.round(stage.option("sheep"));
        wolves = Math.round(stage.option("wolves"));
        every = Math.max(30, ticks(stage.option("stampede-ticks")));
        spin = (stage.random.nextBoolean() ? 0.011f : -0.011f) * Math.min(1.5f, stage.speed());
        turn = roll(0, TAU);
        base = new float[count];
        born = new float[count];
        goneUntil = new int[count];
        for (int i = 0; i < count; i++) base[i] = turn + TAU * i / count;
        // Never one that starts within reach of the middle
        wolf = stage.random.nextInt(count);

        fences = bones(FENCES);
        for (Bone fence : fences) {
            for (int k = -2; k <= 2; k++) {
                box(fence, "birch_planks", 0, 0.55f, k * 0.5f, 0.14f, 1.1f, 0.14f);
                box(fence, "birch_planks", 0, 1.15f, k * 0.5f, 0.1f, 0.14f, 0.1f);
            }
            box(fence, "birch_planks", 0, 0.75f, 0, 0.08f, 0.14f, 2.3f);
            box(fence, "birch_planks", 0, 0.4f, 0, 0.08f, 0.14f, 2.3f);
        }
        moon = bone();
        for (int i = -6; i <= 6; i++) {
            double a = i * 0.24;
            float thick = 1.6f - Math.abs(i) * 0.2f;
            box(moon, "glowstone", -cos(a) * 3 + 1.8f, sin(a) * 3, 0, thick, 0.85f, 0.4f);
        }
        stars = bones(8);
        for (Bone star : stars) {
            box(star, "sea_lantern", 0, 0, 0, 0.35f, 0.35f, 0.35f);
            box(star, "iron_chain[axis=y]", 0, 2, 0, 0.3f, 4, 0.3f);
        }
    }

    @Override
    protected int window() {
        return wolves * 140 + 260;
    }

    @Override
    protected String task() {
        return "Punch the sheep that never jumps the fence";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private float[] sheep(int i, int t) {
        return polar(base[i] + spin * t, RING);
    }

    /** How near to one of the fences, 1 at the fence itself. */
    private float atFence(int i, int t) {
        double a = base[i] + spin * t - turn - 0.4;
        double share = a / (TAU / FENCES);
        double off = Math.abs(share - Math.round(share)) * (TAU / FENCES) * RING;
        return clamp01(1 - (float) off / 1.6f);
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn()) {
            // The one that is wrong, and the few others nearest to hand
            float[] here = sheep(wolf, t);
            f.target("sheep" + wolf, here[0], 0.9f, here[1], 0.9f);
            boolean[] offered = new boolean[count];
            for (int n = 0; n < Math.min(5, count - 1); n++) {
                int best = -1;
                double near = 99;
                for (int i = 0; i < count; i++) {
                    if (i == wolf || offered[i] || t < goneUntil[i]) continue;
                    float[] at = sheep(i, t);
                    for (Actor actor : stage.actors) {
                        double d = actor.distanceXZ(at[0], at[1]);
                        if (d < near) {
                            near = d;
                            best = i;
                        }
                    }
                }
                if (best < 0) break;
                offered[best] = true;
                float[] at = sheep(best, t);
                f.target("sheep" + best, at[0], 0.9f, at[1], 0.9f);
            }
        }
        if (roomFor(t) && (t - (stage.warn() - lead())) % every == every / 2) {
            int slot = stampedes % runs.length;
            Actor prey = victim(stampedes++);
            double a = roll(0, TAU);
            float dx = (float) Math.sin(a), dz = (float) Math.cos(a);
            runs[slot] = new float[]{prey.pos.x - dx * 15, prey.pos.z - dz * 15, dx, dz};
            runAt[slot] = t + lead();
            for (int k = 0; k <= 50; k++) {
                float s = k * 0.6f;
                float x = runs[slot][0] + dx * s, z = runs[slot][1] + dz * s;
                threats.addUnmarked(new Hit.Lane(x - dx * 1.2f, z - dz * 1.2f, x + dx * 0.3f, z + dz * 0.3f, 1.1f, -1, 0.7f),
                        runAt[slot] + k, 1);
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("sheep") || now - struckAt < 10) return;
        struckAt = now;
        int i = Integer.parseInt(id.substring(5));
        if (i == wolf) {
            found++;
            goneUntil[i] = now + 40;
            born[i] = now;
            // The disguise moves to whichever sheep is farthest off
            int far = i;
            double best = -1;
            for (int k = 0; k < count; k++) {
                float[] at = sheep(k, now);
                double d = by.distanceXZ(at[0], at[1]);
                if (k != i && d > best) {
                    best = d;
                    far = k;
                }
            }
            wolf = far;
        } else if (now >= goneUntil[i]) {
            float[] at = sheep(i, now + 14);
            threats.add(new Hit.Circle(at[0], at[1], 2.6f, 0, 4), now + 14, 4);
            goneUntil[i] = now + 60;
        }
    }

    @Override
    protected boolean done() {
        return found >= wolves;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        boolean on = !succeeded() && t < deadline();
        for (int i = 0; i < FENCES; i++) {
            double a = turn + 0.4 + TAU * i / FENCES;
            float[] at = polar(a, RING);
            put(f, fences[i], at[0], -2 * (1 - rise), at[1]).rotY(a);
        }
        put(f, moon, 0, 14 + 8 * (1 - rise), 16).rotZ(sin(t * 0.03f) * 0.1f);
        for (int i = 0; i < stars.length; i++) {
            float[] at = polar(TAU * i / stars.length + 0.2, 14.5f);
            put(f, stars[i], at[0], 7 + (i % 3) + sin(t * 0.08f + i) * 0.5f + 10 * (1 - rise), at[1]).rotY(t * 0.04);
        }
        for (int i = 0; i < count; i++) {
            if (t < 12) break;
            float[] at = sheep(i, t);
            float ahead = spin > 0 ? 0.05f : -0.05f;
            float[] next = polar(base[i] + spin * t + ahead, RING);
            float yaw = (float) Math.toDegrees(Math.atan2(-(next[0] - at[0]), next[1] - at[1]));
            boolean bitten = i == wolf && on && t >= stage.warn();
            float hop = bitten ? 0 : sin(atFence(i, t) * PI / 2) * 1.5f;
            if (t < goneUntil[i]) continue;
            f.prop("sheep" + i, "mob:sheep", at[0], hop, at[1], yaw, 1.15f);
            // A wrong one walking through the fence knocks splinters off it
            if (bitten && atFence(i, t) > 0.7f && t % 3 == 0) {
                f.particle("CRIT", at[0], 0.8f, at[1], 8, 0.5f);
                f.sound("block.wood.hit", at[0], 0.8f, at[1], 2, 1.2f);
            }
            if (bitten && t % 16 == 0) f.dust(0xFF2020, at[0], 1.35f, at[1], 2, 0.25f, 0.9f);
            if (hop > 1.3f && t % 4 == 0) f.sound("entity.sheep.ambient", at[0], 1.5f, at[1], 0.6f, 1.2f);
        }
        if (t == struckAt + 1) {
            f.particle("LARGE_SMOKE", 0, 1, 0, 2, 0.2f);
            f.sound("entity.wolf.growl", 0, 1, 0, 3, 0.8f);
        }
        for (int i = 0; i < count; i++) {
            if (t - born[i] > 0 && t - born[i] < 3 && born[i] > 0) {
                float[] at = sheep(i, t);
                f.particle("LARGE_SMOKE", at[0], 1, at[1], 20, 0.7f);
            }
            if (goneUntil[i] - t == 46) {
                float[] at = sheep(i, t);
                f.particle("EXPLOSION", at[0], 1, at[1], 6, 1.2f);
                f.sound("entity.generic.explode", at[0], 1, at[1], 3, 1.2f);
            }
        }
        for (int slot = 0; slot < runs.length; slot++) {
            int since = t - runAt[slot];
            if (!on || since < -lead() || since > 50) continue;
            float[] r = runs[slot];
            if (since < 0) {
                if (t % 4 == 0) {
                    f.warn(new Hit.Lane(r[0], r[1], r[0] + r[2] * 30, r[1] + r[3] * 30, 1.1f, 0, 0.7f), 0xE0E0E0);
                }
                continue;
            }
            float s = since * 0.6f;
            float x = r[0] + r[2] * s, z = r[1] + r[3] * s;
            float yaw = (float) Math.toDegrees(Math.atan2(-r[2], r[3]));
            f.prop("run" + slot + "a", "mob:sheep", x, 0, z, yaw, 0.8f);
            f.prop("run" + slot + "b", "mob:sheep", x - r[2] * 1.2f, 0, z - r[3] * 1.2f, yaw, 0.7f);
            if (since % 3 == 0) f.particle("POOF", x - r[2], 0.2f, z - r[3], 6, 0.4f);
            if (since % 8 == 0) f.sound("entity.sheep.step", x, 0.5f, z, 3, 0.8f);
        }
        if (t % 40 == 5) f.sound("block.note_block.harp", 0, 3, 0, 3, 0.6f + (found % 6) * 0.12f);
        if (t % 4 == 0) {
            float[] mote = polar(t * 0.31, 2 + (t % 23) / 2f);
            f.particle("END_ROD", mote[0], 4, mote[1], 3, 1.5f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() || found >= wolves) return Coach.NONE;
        float[] there = sheep(wolf, t + 12);
        float[] spot = {there[0] * 0.7f, there[1] * 0.7f};
        float[] here = sheep(wolf, t);
        Coach go = Coach.run(spot[0], spot[1], "Find the one that walks through").lookingAt(here[0], here[1]);
        return me.distanceXZ(here[0], here[1]) <= 3.5f ? go.striking("sheep" + wolf) : go;
    }
}
