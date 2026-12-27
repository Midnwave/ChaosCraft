package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The dark closes in round a single nightlight. Punch the lamp to flare it and drive the dark back, then
 * it wanders off and you must reach it again, while long shadow fingers stab in from the edge.
 */
final class Nightlight extends DreamScript {
    private static final float YARD = 9;
    private static final float SMALLEST = 1.6f;
    private static final int FINGER = 4;

    private Bone lamp, glow;
    private Bone[] wall;
    private final Bone[] fingers = new Bone[3];
    private final float[][] stands = new float[12][];
    private final int[] jabAt = new int[3];
    private final float[][][] jabs = new float[3][][];
    private int first, end, lit, punches, now, jab, nextJab;
    private float fromRadius;

    @Override
    protected void build() {
        first = stage.warn();
        end = first + Math.round(stage.option("active-ticks"));
        lit = first;
        fromRadius = YARD;
        float angle = roll(0, TAU);
        for (int i = 0; i < stands.length; i++) {
            angle += roll(1.8f, 4.4f);
            stands[i] = polar(angle, i == 0 ? 2.4f : roll(1.0f, 2.6f));
        }
        lamp = bone();
        Dream.box(lamp, "dark_oak_fence", 0, 0.6f, 0, 0.5f, 1.2f, 0.5f);
        Dream.box(lamp, "polished_blackstone", 0, 1.25f, 0, 0.9f, 0.16f, 0.9f);
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) Dream.box(lamp, "iron_block", x * 0.36f, 1.75f, z * 0.36f, 0.1f, 0.9f, 0.1f);
        }
        Dream.box(lamp, "polished_blackstone", 0, 2.27f, 0, 1.0f, 0.2f, 1.0f);
        Dream.box(lamp, "iron_block", 0, 2.5f, 0, 0.3f, 0.3f, 0.3f);
        glow = bone();
        Dream.orb(glow, "shroomlight", 0, 1.75f, 0, 0.3f);
        wall = wave(40, "black_concrete", "sculk", 0.7f, 2.6f);
        for (int i = 0; i < fingers.length; i++) {
            fingers[i] = bone();
            // One block long along z so it can be stretched; knuckles and claw ride on it
            Dream.box(fingers[i], "black_concrete", 0, 0, 0, 0.75f, 0.6f, 1);
            Dream.box(fingers[i], "coal_block", 0, 0.42f, 0.15f, 0.55f, 0.3f, 0.12f);
            Dream.box(fingers[i], "coal_block", 0, 0.42f, -0.2f, 0.55f, 0.3f, 0.12f);
            Dream.box(fingers[i], "purpur_block", 0, -0.05f, 0.47f, 0.35f, 0.3f, 0.08f);
        }
        nextJab = Math.max(8, first - 6);
        hold(Fence.circle(0, 0, YARD));
    }

    @Override
    public int duration() {
        return end + 16;
    }

    private float radius(int t) {
        float shrink = 0.055f * stage.speed();
        return Math.max(SMALLEST, Math.min(YARD, fromRadius - Math.max(0, t - lit) * shrink));
    }

    private int cooldown() {
        return ticks(34);
    }

    private float[] stand() {
        return stands[punches % stands.length];
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(3);
        float r = radius(t);
        if (r < YARD - 0.2f) hits.add(Hit.outside(0, 0, r, 0, 3.5f));
        for (int i = 0; i < jabs.length; i++) {
            int into = t - (jabAt[i] + lead());
            if (jabs[i] == null || into < 0 || into >= 5) continue;
            float[][] line = jabs[i];
            hits.add(new Hit.Lane(line[0][0], line[0][1], line[1][0], line[1][1], 1.0f * stage.size(), 0, 2.5f));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.equals("lamp") || now < first || now - lit < cooldown() && punches > 0) return;
        fromRadius = Math.min(YARD, radius(now) + 4.5f);
        lit = now;
        punches++;
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        now = t;
        // A new finger is aimed every so often, at where the player is right then
        if (t == nextJab && t + lead() + 8 < end) {
            int slot = jab++ % jabs.length;
            float px = stage.target.pos.x, pz = stage.target.pos.z;
            float a = roll(0, TAU);
            float[] root = {px + sin(a) * 9, pz + cos(a) * 9};
            float[] tip = {px - sin(a) * 1.5f, pz - cos(a) * 1.5f};
            jabs[slot] = new float[][]{root, tip};
            jabAt[slot] = t;
            replan();
            f.sound("block.sculk_shrieker.shriek", root[0], 1, root[1], 1.2f, 1.6f);
            nextJab = t + ticks(stage.option("jab-ticks"));
        }

        float rise = smooth(t / 14f);
        float[] at = stand();
        boolean ready = t >= first && (punches == 0 || t - lit >= cooldown()) && t < end;
        put(f, lamp, at[0], -2.6f * (1 - rise), at[1]);
        Frame.State light = put(f, glow, at[0], -2.6f * (1 - rise), at[1]);
        if (!ready) light.scale(1, 0.999f, 1).hide();
        if (ready) {
            f.target("lamp", at[0], 1.7f, at[1], 0.7f);
            if (t % 5 == 0) f.dust(0xFFC34A, at[0], 1.8f, at[1], 6, 0.5f, 1.2f);
        }
        float r = radius(t);
        if (t >= first - 10 && t < end) {
            arc(f, wall, 0, 0, Math.min(YARD + 0.4f, r + 0.35f), 0, TAU, 1.3f * smooth((t - first + 10) / 10f));
            if (t % 4 == 0) {
                float a = roll(0, TAU);
                f.particle("SQUID_INK", sin(a) * (r + 0.4f), 0.5f, cos(a) * (r + 0.4f), 6, 0.4f);
            }
        } else {
            hide(f, wall);
        }
        for (int i = 0; i < fingers.length; i++) {
            Frame.State finger = f.bone(fingers[i]);
            finger.hide();
            if (jabs[i] == null) continue;
            int into = t - (jabAt[i] + lead());
            if (into < -lead() || into >= 12) continue;
            float out = into < 0 ? 0.12f : into < 6 ? 1 : 1 - (into - 6) / 6f;
            float[] root = jabs[i][0], tip = jabs[i][1];
            span(f, fingers[i], root[0], root[1], lerp(root[0], tip[0], out), lerp(root[1], tip[1], out),
                    into < 0 ? 0.25f : 1.0f).visible = true;
            if (into == 0) {
                f.sound("entity.player.attack.sweep", tip[0], 1, tip[1], 2, 0.5f);
                f.particle("LARGE_SMOKE", tip[0], 1, tip[1], 20, 0.8f);
            }
        }
        if (t == 0) f.sound("ambient.soul_sand_valley.mood", 0, 2, 0, 2, 0.7f);
        if (t == first) f.notice("The dark is closing: punch the nightlight", 0xFFC34A);
        if (t == lit && punches > 0) {
            f.sound("block.respawn_anchor.charge", at[0], 1.5f, at[1], 3, 1.4f);
            f.particle("END_ROD", at[0], 1.8f, at[1], 30, 1.2f);
        }
    }

    /** Somewhere in the light, off every finger that is on its way. */
    private boolean clear(int t, float x, float z) {
        if (Math.hypot(x, z) > radius(t + 24) - 0.5f) return false;
        for (int i = 0; i < jabs.length; i++) {
            if (jabs[i] == null || t - (jabAt[i] + lead()) >= 5) continue;
            float[][] line = jabs[i];
            if (fromLine(x, z, line[0][0], line[0][1], line[1][0], line[1][1]) < 0.5f * stage.size() + 0.7f) return false;
        }
        return true;
    }

    @Override
    public Coach coach(int t, Actor me) {
        boolean ready = t >= first - 10 && (punches == 0 || t - lit >= cooldown()) && t < end;
        float[] at = stand();
        // Wait within arm's reach of the lamp, so it can be punched without crossing anything
        float[] spot = nearest(me, (x, z) -> clear(t, x, z) && Math.hypot(x - at[0], z - at[1]) <= 3, 10);
        boolean stabbing = false;
        for (int i = 0; i < jabs.length; i++) {
            int to = jabAt[i] + lead() - t;
            stabbing |= jabs[i] != null && to > -6 && to < 16;
        }
        // With a finger about to strike, getting off its line comes first
        Coach coach = spot == null || stabbing ? super.coach(t, me)
                : Coach.run(spot[0], spot[1], ready ? "Punch the lamp!" : "Stay in its light");
        return ready && t >= first ? coach.striking("lamp") : coach;
    }
}
