package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Giant porcelain dolls that only move while nobody is looking at them. Put your back where you can see
 * them all. They vanish and turn up behind you, and when the lights stutter they come on regardless.
 */
final class PorcelainSisters extends NightHunt {
    private static final float REACH = 2.1f;
    private static final float YARD = 9.5f;
    private static final double SEEN = Math.toRadians(52);
    private static final int BLINK = 12;
    private static final String[] DRESS = {"pink_concrete", "light_blue_concrete", "white_concrete",
            "lime_concrete"};
    private static final String[] HAIR = {"black_wool", "yellow_wool", "brown_wool", "orange_wool"};

    private Bone[] bodies, gazes;
    private int count, swapEvery, blinkEvery, length, swaps;
    private float creep, wide;
    private float[][] at;
    private int[] busy;
    private boolean[] moving;

    @Override
    protected void build() {
        count = Math.round(stage.option("sisters"));
        swapEvery = Math.max(40, ticks(stage.option("swap-ticks")));
        length = ticks(stage.option("active-ticks"));
        blinkEvery = Math.max(80, ticks(130));
        creep = 0.1f * stage.option("creep") * Math.min(1.4f, stage.speed());
        wide = Math.max(0.85f, Math.min(1.25f, stage.size()));
        at = new float[count][];
        busy = new int[count];
        moving = new boolean[count];
        bodies = bones(count);
        gazes = bones(count);
        float turn = roll(-0.35f, 0.35f);
        for (int i = 0; i < count; i++) {
            // The first stands behind you, the rest around
            at[i] = polar(PI + turn + i * TAU / count, 7);
            doll(bodies[i], DRESS[i % DRESS.length], HAIR[i % HAIR.length], wide);
            box(gazes[i], "redstone_block", -0.24f * wide, 3.12f, 0.53f * wide, 0.16f, 0.16f, 0.06f);
            box(gazes[i], "redstone_block", 0.24f * wide, 3.12f, 0.53f * wide, 0.16f, 0.16f, 0.06f);
        }
        hold(Fence.circle(0, 0, YARD));
    }

    private static void doll(Bone b, String dress, String hair, float s) {
        for (int i = 0; i < 4; i++) {
            float r = (1.15f - i * 0.2f) * s;
            disc(b, i % 2 == 0 ? dress : "white_wool", r, 0.42f, 0.25f + i * 0.4f, 3);
        }
        box(b, dress, 0, 2.15f, 0, 0.8f * s, 0.9f, 0.5f * s);
        box(b, "white_wool", 0, 2.55f, 0, 1.0f * s, 0.16f, 0.62f * s);
        box(b, "quartz_block", 0, 3.05f, 0, 1.05f * s, 1.0f, 0.95f * s);
        box(b, "black_concrete", -0.24f * s, 3.12f, 0.49f * s, 0.26f * s, 0.3f, 0.04f);
        box(b, "black_concrete", 0.24f * s, 3.12f, 0.49f * s, 0.26f * s, 0.3f, 0.04f);
        box(b, "pink_concrete", -0.36f * s, 2.82f, 0.49f * s, 0.2f * s, 0.14f, 0.03f);
        box(b, "pink_concrete", 0.36f * s, 2.82f, 0.49f * s, 0.2f * s, 0.14f, 0.03f);
        box(b, "red_concrete", 0, 2.72f, 0.49f * s, 0.24f * s, 0.1f, 0.03f);
        b.add(part("gray_concrete", 0.3f * s, 3.4f, 0.49f * s, 0.05f, 0.45f, 0.02f).rotZ(0.6));
        box(b, hair, 0, 3.66f, -0.05f, 1.2f * s, 0.34f, 1.15f * s);
        box(b, hair, 0, 3.0f, -0.55f * s, 1.15f * s, 1.3f, 0.2f);
        for (int side = -1; side <= 1; side += 2) {
            box(b, hair, side * 0.64f * s, 2.95f, 0, 0.26f, 1.2f, 0.7f * s);
            beam(b, "quartz_block", side * 0.5f * s, 2.4f, 0, side * 1.05f * s, 1.55f, 0.35f, 0.2f);
            box(b, "red_wool", side * 0.3f, 3.9f, 0, 0.42f, 0.34f, 0.2f);
        }
    }

    @Override
    public int duration() {
        return stage.warn() + length + 24;
    }

    private boolean blinking(int t) {
        int since = t - stage.warn() - blinkEvery / 2;
        return since >= 0 && since % blinkEvery < BLINK;
    }

    private boolean watched(int i) {
        for (Actor actor : stage.actors) if (actor.looksAt(at[i][0], at[i][1], SEEN)) return true;
        return false;
    }

    private Actor nearest(int i) {
        Actor best = stage.target;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(at[i][0], at[i][1]) < best.distanceXZ(at[i][0], at[i][1])) best = actor;
        }
        return best;
    }

    @Override
    protected void run(int t, Frame f) {
        boolean on = t >= stage.warn() && t < stage.warn() + length;
        boolean blink = on && blinking(t);
        int since = t - stage.warn() - blinkEvery / 2;
        if (on && since >= -22 && (since + blinkEvery) % blinkEvery == blinkEvery - 22) {
            f.sound("block.lever.click", 0, 3, 0, 4, 0.5f);
            f.notice("The lights are failing: get away from them", 0xFFFFFF);
        }
        for (int i = 0; i < count; i++) {
            moving[i] = false;
            if (!on || t < busy[i]) continue;
            Actor prey = nearest(i);
            float distance = prey.distanceXZ(at[i][0], at[i][1]);
            if (distance <= REACH) {
                // Close enough: it brings both arms down where you stand, then reels away
                threats.add(new Hit.Circle(prey.pos.x, prey.pos.z, 1.3f * wide, 0, 3), t + 15, 3);
                busy[i] = t + 24;
                f.sound("entity.vex.charge", at[i][0], 3, at[i][1], 3, 0.6f);
                continue;
            }
            if (!watched(i) || blink) {
                float v = blink ? creep * 2.2f : creep;
                float step = Math.min(v, distance - REACH + 0.05f);
                at[i][0] += (prey.pos.x - at[i][0]) / distance * step;
                at[i][1] += (prey.pos.z - at[i][1]) / distance * step;
                moving[i] = true;
            }
        }
        for (int i = 0; i < count; i++) {
            // Back to the edge of the room once a blow has landed
            if (busy[i] > 0 && t == busy[i] - 2) retreat(i, f);
        }
        if (on && since != 0 && t > stage.warn() + 20 && (t - stage.warn()) % swapEvery == 0) {
            Actor prey = victim(swaps);
            int pick = swaps++ % count;
            if (t >= busy[pick]) {
                f.particle("LARGE_SMOKE", at[pick][0], 2, at[pick][1], 30, 0.7f);
                float[] behind = within(prey.pos.x - prey.facing.x * 6.5f, prey.pos.z - prey.facing.z * 6.5f, 9);
                if (prey.distanceXZ(behind[0], behind[1]) > 4.5f) {
                    at[pick] = behind;
                    f.sound("entity.witch.celebrate", behind[0], 2, behind[1], 3, 1.8f);
                    f.particle("LARGE_SMOKE", behind[0], 2, behind[1], 30, 0.7f);
                }
            }
        }

        float rise = smooth(t / 24f);
        float away = smooth((t - stage.warn() - length) / 20f);
        for (int i = 0; i < count; i++) {
            Actor prey = nearest(i);
            double heading = Math.atan2(prey.pos.x - at[i][0], prey.pos.z - at[i][1]);
            float hop = moving[i] ? Math.abs(sin(t * 0.9f + i)) * 0.18f : 0;
            float raised = t < busy[i] - 9 && t >= busy[i] - 24 ? 0.8f : 0;
            float y = -5 * (1 - rise) - 5 * away + hop + raised;
            put(f, bodies[i], at[i][0], y, at[i][1]).rotY(heading).rotZ(moving[i] ? sin(t * 0.9f + i) * 0.08f : 0);
            Frame.State eyes = put(f, gazes[i], at[i][0], y, at[i][1]).rotY(heading)
                    .rotZ(moving[i] ? sin(t * 0.9f + i) * 0.08f : 0);
            if (!moving[i] && raised == 0) eyes.hide();
            if (moving[i]) {
                if (t % 5 == 0) f.sound("block.decorated_pot.hit", at[i][0], 1, at[i][1], 2, 0.8f);
                if (t % 3 == 0) f.particle("WHITE_ASH", at[i][0], 0.3f, at[i][1], 6, 0.5f);
            }
        }
        if (blink) {
            for (Actor actor : stage.actors) {
                if (t % 3 == 0) f.particle("SQUID_INK", actor.pos.x, 3, actor.pos.z, 14, 1.2f);
            }
            if (t % 4 == 0) f.sound("entity.warden.heartbeat", 0, 2, 0, 4, 1.6f);
        }
        if (t % 7 == 0 && on) {
            float[] tune = {1.5f, 1.19f, 1.0f, 1.19f, 1.5f, 1.68f, 1.5f};
            f.sound("block.note_block.bell", 0, 4, 0, 1.2f, tune[(t / 7) % tune.length] * 0.7f);
        }
        if (t == 4) f.notice("They only move when you look away", 0xFFC0D0);
    }

    private void retreat(int i, Frame f) {
        float best = -1;
        float[] spot = at[i];
        for (int k = 0; k < 8; k++) {
            float[] tried = polar(roll(0, TAU), 7.2f);
            float near = 99;
            for (Actor actor : stage.actors) near = Math.min(near, actor.distanceXZ(tried[0], tried[1]));
            if (near > best) {
                best = near;
                spot = tried;
            }
        }
        f.particle("LARGE_SMOKE", at[i][0], 2, at[i][1], 20, 0.7f);
        at[i] = spot;
        f.particle("LARGE_SMOKE", spot[0], 2, spot[1], 20, 0.7f);
    }

    @Override
    protected int lead() {
        return 16;
    }

    @Override
    public int immunityTicks() {
        return 20;
    }

    /** How far round from a heading the worst of the dolls would be, seen from a spot. */
    private double spread(float x, float z, double heading) {
        double worst = 0;
        for (float[] doll : at) {
            double bearing = Math.atan2(doll[0] - x, doll[1] - z);
            worst = Math.max(worst, Math.abs(wrap(bearing - heading)));
        }
        return worst;
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (t < stage.warn() - 14 || t >= stage.warn() + length) return Coach.NONE;
        // Which way to face now: the nearest dolls count for most
        double bestHeading = 0, bestScore = -1;
        for (int i = 0; i < 48; i++) {
            double heading = TAU * i / 48;
            double score = 0;
            for (float[] doll : at) {
                double bearing = Math.atan2(doll[0] - me.pos.x, doll[1] - me.pos.z);
                if (Math.abs(wrap(bearing - heading)) < SEEN - 0.08) {
                    score += 1 / Math.max(0.5, me.distanceXZ(doll[0], doll[1]) - REACH + 0.5);
                }
            }
            if (score > bestScore) {
                bestScore = score;
                bestHeading = heading;
            }
        }
        float lookX = me.pos.x + (float) Math.sin(bestHeading) * 6, lookZ = me.pos.z + (float) Math.cos(bestHeading) * 6;
        boolean dark = blinking(t) || blinking(t + 14);
        boolean all = spread(me.pos.x, me.pos.z, bestHeading) < SEEN - 0.08;
        double closest = 99;
        for (float[] doll : at) closest = Math.min(closest, me.distanceXZ(doll[0], doll[1]));
        if (all && !dark && closest > REACH + 1) {
            return new Coach(null, null, false, false, false, "Keep them in sight").lookingAt(lookX, lookZ);
        }
        // Otherwise find a place by the wall from which they are all one way
        float[] best = {me.pos.x, me.pos.z};
        double value = -1e9;
        for (int i = 0; i < 24; i++) {
            float[] spot = polar(TAU * i / 24, YARD - 0.6f);
            double mx = 0, mz = 0, near = 99;
            for (float[] doll : at) {
                double bearing = Math.atan2(doll[0] - spot[0], doll[1] - spot[1]);
                mx += Math.sin(bearing);
                mz += Math.cos(bearing);
                near = Math.min(near, Math.hypot(doll[0] - spot[0], doll[1] - spot[1]));
            }
            double worst = spread(spot[0], spot[1], Math.atan2(mx, mz));
            double worth = dark ? near * 1.5 - me.distanceXZ(spot[0], spot[1]) * 0.3
                    : Math.min(near, 7) * 0.8 - Math.max(0, worst - 0.75) * 12 - me.distanceXZ(spot[0], spot[1]) * 0.3;
            if (worth > value) {
                value = worth;
                best = spot;
            }
        }
        return Coach.run(best[0], best[1], dark ? "Run from them!" : "Get them all in front of you")
                .lookingAt(lookX, lookZ);
    }
}
