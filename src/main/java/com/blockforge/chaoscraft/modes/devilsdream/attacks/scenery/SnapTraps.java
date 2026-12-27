package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightTask;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Something with red eyes lives under the floor and wants your toes. From afar it sidesteps a mousetrap,
 * but close up it charges blind, so let it near with a set trap between you, and keep your own feet off
 * the thing when it snaps. A sprung trap skitters off to set itself somewhere else.
 */
final class SnapTraps extends NightTask {
    private static final int REARM = 60;
    private static final int SKITTER = 34;
    private static final int SLIDE = 22;
    private static final float CHARGE = 6.2f;

    private Bone rat, tail, hole;
    private Bone[] boards, bars;
    private float[][] traps, was;
    private int[] sprungAt;
    private int count, snaps, snapped, stunned, bitAt = -100, heldUntil;
    private float pace, ratX, ratZ, heading;

    @Override
    protected void make() {
        count = Math.round(stage.option("traps"));
        snaps = Math.round(stage.option("snaps"));
        pace = Math.min(0.19f, 0.12f * stage.option("rat-speed") * stage.speed());
        traps = new float[count][];
        was = new float[count][];
        sprungAt = new int[count];
        float turn = roll(0, TAU);
        boards = bones(count);
        bars = bones(count);
        for (int i = 0; i < count; i++) {
            traps[i] = polar(turn + TAU * i / count, 6);
            was[i] = traps[i];
            sprungAt[i] = -1000;
            box(boards[i], "oak_planks", 0, 0.1f, 0, 2.2f, 0.2f, 3.0f);
            box(boards[i], "iron_block", 0, 0.3f, 0, 2.3f, 0.2f, 0.3f);
            box(boards[i], "iron_block", -0.7f, 0.35f, 0, 0.35f, 0.3f, 0.35f);
            box(boards[i], "iron_block", 0.7f, 0.35f, 0, 0.35f, 0.3f, 0.35f);
            box(boards[i], "yellow_concrete", 0, 0.45f, 0.9f, 0.7f, 0.5f, 0.55f);
            box(boards[i], "orange_concrete", 0.15f, 0.72f, 0.9f, 0.2f, 0.05f, 0.2f);
            // The bar hinges at the middle of the board and lies back until sprung
            box(bars[i], "iron_block", -0.95f, 0, 0.65f, 0.16f, 0.16f, 1.3f);
            box(bars[i], "iron_block", 0.95f, 0, 0.65f, 0.16f, 0.16f, 1.3f);
            box(bars[i], "iron_block", 0, 0, 1.3f, 2.06f, 0.22f, 0.22f);
        }
        float[] start = polar(turn + PI / count, 11.5f);
        ratX = start[0];
        ratZ = start[1];
        rat = bone();
        box(rat, "gray_wool", 0, 0.75f, -0.2f, 1.3f, 1.1f, 2.0f);
        box(rat, "gray_wool", 0, 0.8f, 1.05f, 0.95f, 0.85f, 0.85f);
        box(rat, "pink_wool", 0, 0.65f, 1.6f, 0.4f, 0.35f, 0.3f);
        box(rat, "quartz_block", -0.12f, 0.38f, 1.55f, 0.16f, 0.35f, 0.1f);
        box(rat, "quartz_block", 0.12f, 0.38f, 1.55f, 0.16f, 0.35f, 0.1f);
        for (int side = -1; side <= 1; side += 2) {
            box(rat, "redstone_block", side * 0.27f, 1.0f, 1.49f, 0.2f, 0.18f, 0.06f);
            box(rat, "gray_wool", side * 0.45f, 1.45f, 0.85f, 0.55f, 0.55f, 0.14f);
            box(rat, "pink_wool", side * 0.45f, 1.45f, 0.94f, 0.3f, 0.3f, 0.05f);
            box(rat, "pink_wool", side * 0.6f, 0.15f, 0.55f, 0.3f, 0.3f, 0.45f);
            box(rat, "pink_wool", side * 0.6f, 0.15f, -0.9f, 0.3f, 0.3f, 0.45f);
        }
        tail = bone();
        for (int k = 0; k < 7; k++) box(tail, "pink_wool", sin(k * 0.8f) * 0.25f, 0.4f, -1.4f - k * 0.35f, 0.24f - k * 0.02f, 0.24f - k * 0.02f, 0.4f);
        hole = bone();
        box(hole, "bricks", -1.6f, 1.2f, 0, 0.8f, 2.4f, 1.0f);
        box(hole, "bricks", 1.6f, 1.2f, 0, 0.8f, 2.4f, 1.0f);
        box(hole, "bricks", 0, 2.8f, 0, 4.0f, 0.8f, 1.0f);
        box(hole, "black_concrete", 0, 1.2f, 0.3f, 2.4f, 2.4f, 0.2f);
    }

    @Override
    protected int window() {
        return snaps * 170 + 300;
    }

    @Override
    protected String task() {
        return "Lead the thing under the floor into the traps";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private boolean set(int trap, int t) {
        return t - sprungAt[trap] >= REARM;
    }

    /** A new place for a trap: clear of everyone's feet and of the other traps. */
    private float[] fresh(int moving) {
        float[] at = traps[moving];
        for (int tries = 0; tries < 60; tries++) {
            float[] tried = polar(roll(0, TAU), roll(3.5f, 6.5f));
            boolean clear = Math.hypot(tried[0] - ratX, tried[1] - ratZ) > 4;
            for (Actor actor : stage.actors) clear &= actor.distanceXZ(tried[0], tried[1]) > 3.5f;
            for (int i = 0; i < count; i++) {
                if (i != moving) clear &= Math.hypot(tried[0] - traps[i][0], tried[1] - traps[i][1]) > 3.6;
            }
            if (clear) return tried;
        }
        return at;
    }

    private Actor quarry() {
        Actor best = stage.target;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(ratX, ratZ) < best.distanceXZ(ratX, ratZ)) best = actor;
        }
        return best;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (int i = 0; i < count; i++) {
            if (t == sprungAt[i] + SKITTER) {
                was[i] = traps[i];
                traps[i] = fresh(i);
                f.sound("entity.silverfish.step", was[i][0], 0.5f, was[i][1], 4, 0.6f);
            }
            if (set(i, t) && t >= stunned && Math.hypot(ratX - traps[i][0], ratZ - traps[i][1]) < 1.3) {
                sprungAt[i] = t;
                snapped++;
                stunned = t + 34;
                threats.add(new Hit.Circle(traps[i][0], traps[i][1], 1.5f, 0, 2), t + 2, 3);
                f.sound("block.iron_trapdoor.close", traps[i][0], 0.5f, traps[i][1], 5, 0.5f);
                f.sound("entity.rabbit.hurt", traps[i][0], 0.5f, traps[i][1], 5, 0.5f);
                f.particle("CRIT", traps[i][0], 1, traps[i][1], 30, 1);
            }
        }
        if (t == stunned - 1) {
            // It bolts to the far side of the room and comes again
            float[] at = polar(roll(0, TAU), 11.5f);
            for (int k = 0; k < 12; k++) {
                float[] tried = polar(roll(0, TAU), 11.5f);
                if (quarry().distanceXZ(tried[0], tried[1]) > quarry().distanceXZ(at[0], at[1])) at = tried;
            }
            f.particle("LARGE_SMOKE", ratX, 1, ratZ, 20, 0.8f);
            ratX = at[0];
            ratZ = at[1];
            heldUntil = t + 16;
        }
        if (t < stunned || t < heldUntil) return;
        Actor prey = quarry();
        float distance = Math.max(0.01f, prey.distanceXZ(ratX, ratZ));
        float aimX = (prey.pos.x - ratX) / distance, aimZ = (prey.pos.z - ratZ) / distance;
        // From across the room it picks its way round the traps; up close it sees only toes
        boolean careful = distance > CHARGE;
        if (careful) {
            for (int i = 0; i < count; i++) {
                float dx = traps[i][0] - ratX, dz = traps[i][1] - ratZ;
                float far = (float) Math.hypot(dx, dz);
                if (!set(i, t) || far > 3.2f || dx * aimX + dz * aimZ <= 0) continue;
                float side = dx * aimZ - dz * aimX > 0 ? -1 : 1;
                float turn = 1.6f * (3.2f - far) / 1.4f;
                float nx = aimX + aimZ * side * turn, nz = aimZ - aimX * side * turn;
                float length = (float) Math.hypot(nx, nz);
                aimX = nx / length;
                aimZ = nz / length;
            }
        }
        heading = (float) Math.atan2(aimX, aimZ);
        if (distance < 1.3f && prey.air < 1) {
            f.hit(new Hit.Circle(prey.pos.x, prey.pos.z, 0.2f, 0, 1.5f));
            f.sound("entity.fox.bite", ratX, 0.5f, ratZ, 4, 0.6f);
            bitAt = t;
            float[] back = within(ratX - sin(heading) * 4, ratZ - cos(heading) * 4, 12);
            ratX = back[0];
            ratZ = back[1];
            heldUntil = t + 24;
            return;
        }
        float step = Math.min(pace, distance);
        ratX += sin(heading) * step;
        ratZ += cos(heading) * step;
    }

    @Override
    protected boolean done() {
        return snapped >= snaps;
    }

    @Override
    protected List<Hit> zones(int t) {
        List<Hit> hits = new ArrayList<>(threats.at(t));
        // For the coach: give the thing itself a wide berth
        if (snapped < snaps && t >= heldUntil && t >= stunned) hits.add(new Hit.Circle(ratX, ratZ, 1.5f, -1, 3));
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 22f);
        put(f, hole, 0, -5 * (1 - rise), 14.5f);
        for (int i = 0; i < count; i++) {
            float slid = smooth((t - sprungAt[i] - SKITTER) / (float) SLIDE);
            float x = lerp(was[i][0], traps[i][0], slid), z = lerp(was[i][1], traps[i][1], slid);
            float shut = t - sprungAt[i] < REARM - 14 ? clamp01((t - sprungAt[i]) / 2f)
                    : 1 - smooth((t - sprungAt[i] - REARM + 14) / 14f);
            float hop = slid > 0 && slid < 1 ? Math.abs(sin(t * 1.3f)) * 0.4f : 0;
            put(f, boards[i], x, hop - (1 - rise), z);
            put(f, bars[i], x, 0.42f + hop - (1 - rise), z).rotX(-PI + PI * shut * 0.98);
            if (set(i, t) && t % 10 == i % 10 && t > 16) f.particle("WAX_ON", x, 0.8f, z + 0.9f, 3, 0.3f);
        }
        boolean gone = succeeded() && t - succeededAt() > 20;
        float sunk = t < stage.warn() ? -2 * (1 - smooth((t - 10) / 20f)) : 0;
        if (gone) {
            hide(f, rat, tail);
        } else {
            float shake = t < stunned ? sin(t * 2.4f) * 0.15f : 0;
            float bob = t < stunned || t < heldUntil ? 0 : Math.abs(sin(t * 0.8f)) * 0.14f;
            put(f, rat, ratX, sunk + bob, ratZ).rotY(heading).rotZ(shake);
            put(f, tail, ratX, sunk + bob, ratZ).rotY(heading + sin(t * 0.3f) * 0.35f);
            // Its eyes flare when it is close enough to charge blind
            boolean charging = t >= stage.warn() && quarry().distanceXZ(ratX, ratZ) <= CHARGE;
            if (t > 16 && t % 2 == 0) {
                f.dust(0xFF2020, ratX + sin(heading) * 1.6f, 1.0f + sunk, ratZ + cos(heading) * 1.6f,
                        charging ? 6 : 2, 0.2f, charging ? 1.3f : 0.8f);
            }
            if (t % 9 == 0) {
                f.sound("entity.rabbit.ambient", ratX, 0.5f, ratZ, 4, 0.5f);
                f.particle("DUST_PLUME", ratX - sin(heading), 0.1f, ratZ - cos(heading), 4, 0.4f);
            }
            if (t >= stunned && t < heldUntil && t % 4 == 0) f.particle("LARGE_SMOKE", ratX, 0.6f, ratZ, 6, 0.6f);
        }
        if (t == bitAt + 1) f.particle("DAMAGE_INDICATOR", ratX, 1, ratZ, 8, 0.6f);
        if (succeeded() && t == succeededAt() + 20) f.particle("EXPLOSION", ratX, 1, ratZ, 4, 0.8f);
        if (t % 6 == 0) {
            float[] mote = polar(t * 0.23, 3 + (t % 41) / 5f);
            f.particle("SMOKE", mote[0], 0.2f, mote[1], 10, 1.4f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() || snapped >= snaps) return Coach.NONE;
        int best = -1;
        float cost = 1e9f;
        float[] spot = null;
        float fromX = ratX, fromZ = ratZ;
        for (int i = 0; i < count; i++) {
            if (t - sprungAt[i] < REARM - 30) continue;
            float dx = traps[i][0] - fromX, dz = traps[i][1] - fromZ;
            float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
            float[] beyond = within(traps[i][0] + dx / length * 3.6f, traps[i][1] + dz / length * 3.6f, 12.4f);
            float price = me.distanceXZ(beyond[0], beyond[1]) + (i == best ? -3 : 0)
                    + (length < 2.5f ? 8 : 0);
            if (price < cost) {
                cost = price;
                best = i;
                spot = beyond;
            }
        }
        if (spot == null) return Coach.NONE;
        return Coach.run(spot[0], spot[1], "Put a trap between you").lookingAt(ratX, ratZ);
    }
}
