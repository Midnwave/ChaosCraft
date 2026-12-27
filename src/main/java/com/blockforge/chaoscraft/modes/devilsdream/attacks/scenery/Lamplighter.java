package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightTask;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The lamps are out. Carry fire from the grate to each of them. Every so often the whole dark comes down
 * at once and only lamplight holds it off, so every lamp you light is one more place to run to.
 */
final class Lamplighter extends NightTask {
    private static final float LIGHT = 3.8f;
    private static final float[] GRATE = {0, -7};

    private Bone grate, flame;
    private Bone[] lamps, shades, glows;
    private Tasks.Carry[] carries;
    private float[][] places;
    private int count, surge, swoop, swoops;
    private final float[][] lanes = new float[4][4];
    private final int[] laneAt = {-200, -200, -200, -200};

    @Override
    protected void make() {
        count = Math.round(stage.option("lamps"));
        surge = Math.max(120, ticks(stage.option("surge-ticks")));
        swoop = Math.max(26, ticks(stage.option("swoop-ticks")));
        places = new float[count][];
        carries = new Tasks.Carry[count];
        float side = stage.random.nextBoolean() ? 1 : -1;
        float[] bearings = {1.25f, -1.25f, 0.35f, -0.45f};
        for (int i = 0; i < count; i++) {
            places[i] = polar(side * bearings[i] + roll(-0.15f, 0.15f), 8.6f);
            carries[i] = new Tasks.Carry(GRATE[0], GRATE[1], places[i][0], places[i][1]);
        }
        grate = bone();
        disc(grate, "polished_blackstone", 1.4f, 0.4f, 0.2f, 4);
        for (int k = 0; k < 6; k++) {
            float[] at = polar(TAU * k / 6, 1.1f);
            box(grate, "iron_block", at[0], 0.85f, at[1], 0.18f, 1.0f, 0.18f);
        }
        disc(grate, "magma_block", 0.9f, 0.3f, 0.55f, 4);
        flame = bone();
        for (int i = 0; i < 2; i++) flame.add(com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys
                .part("orange_stained_glass", 0, 0, 0, 0.55f, 0.75f, 0.55f).rotY(PI / 4 * i));
        box(flame, "shroomlight", 0, -0.1f, 0, 0.3f, 0.4f, 0.3f);
        lamps = bones(count);
        shades = bones(count);
        glows = bones(count);
        for (int i = 0; i < count; i++) {
            disc(lamps[i], "dark_oak_planks", 0.8f, 0.25f, 0.12f, 4);
            box(lamps[i], "gold_block", 0, 1.8f, 0, 0.18f, 3.4f, 0.18f);
            box(shades[i], "red_wool", 0, 3.55f, 0, 1.6f, 0.45f, 1.6f);
            box(shades[i], "red_wool", 0, 3.95f, 0, 1.15f, 0.4f, 1.15f);
            box(shades[i], "gold_block", 0, 4.25f, 0, 0.3f, 0.25f, 0.3f);
            box(glows[i], "shroomlight", 0, 3.2f, 0, 0.9f, 0.4f, 0.9f);
        }
    }

    @Override
    protected int window() {
        return count * 180 + 320;
    }

    @Override
    protected String task() {
        return "Carry fire to every lamp. Be in the light when the dark falls";
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private int current() {
        for (int i = 0; i < count; i++) if (!carries[i].delivered()) return i;
        return -1;
    }

    /** The next tick on which the dark comes down. */
    private int surgeAfter(int t) {
        int first = stage.warn() + surge;
        if (t <= first + 4) return first;
        return first + (int) Math.ceil((t - 4 - first) / (double) surge) * surge;
    }

    private boolean lit(float x, float z) {
        if (Math.hypot(x - GRATE[0], z - GRATE[1]) <= LIGHT) return true;
        for (int i = 0; i < count; i++) {
            if (carries[i].delivered() && Math.hypot(x - places[i][0], z - places[i][1]) <= LIGHT) return true;
        }
        return false;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        int i = current();
        if (i >= 0) {
            boolean was = carries[i].held();
            carries[i].update(stage.actors);
            if (!was && carries[i].held()) f.sound("item.firecharge.use", GRATE[0], 1, GRATE[1], 3, 1.4f);
            if (carries[i].delivered()) {
                f.sound("item.flintandsteel.use", places[i][0], 3, places[i][1], 4, 0.7f);
                f.sound("block.beacon.deactivate", places[i][0], 3, places[i][1], 3, 1.6f);
                f.particle("FLAME", places[i][0], 3.2f, places[i][1], 30, 0.6f);
            }
        }
        int until = surgeAfter(t) - t;
        if (roomFor(t) && (t - (stage.warn() - lead())) % swoop == 0 && until > lead() + 30 && until < surge - 20) {
            Actor prey = victim(swoops);
            int slot = swoops++ % lanes.length;
            double a = roll(0, TAU);
            float dx = (float) Math.sin(a) * 14, dz = (float) Math.cos(a) * 14;
            lanes[slot] = new float[]{prey.pos.x - dx, prey.pos.z - dz, prey.pos.x + dx, prey.pos.z + dz};
            laneAt[slot] = t + lead();
            threats.add(new Hit.Lane(lanes[slot][0], lanes[slot][1], lanes[slot][2], lanes[slot][3], 1.3f, 0, 3),
                    laneAt[slot], 4);
        }
    }

    @Override
    protected boolean done() {
        return current() < 0;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        boolean on = !succeeded() && t >= stage.warn() && t < deadline();
        put(f, grate, GRATE[0], -2 * (1 - rise), GRATE[1]);
        int now = current();
        if (now >= 0 && t > 14) {
            Tasks.Carry carry = carries[now];
            float y = carry.held() ? 2.7f : 1.5f;
            put(f, flame, carry.x(), y, carry.z()).rotY(t * 0.3).scale(1, 1 + 0.2f * sin(t * 0.9f), 1);
            if (t % 3 == 0) f.particle("SMALL_FLAME", carry.x(), y + 0.4f, carry.z(), 4, 0.15f);
        } else {
            hide(f, flame);
        }
        for (int i = 0; i < count; i++) {
            float x = places[i][0], z = places[i][1];
            put(f, lamps[i], x, -5 * (1 - rise), z);
            put(f, shades[i], x, -5 * (1 - rise), z);
            Frame.State glow = put(f, glows[i], x, -5 * (1 - rise), z);
            if (!carries[i].delivered()) glow.hide();
            else if (t % 6 == i) f.particle("WAX_ON", x, 2.6f, z, 4, 0.9f);
            if (i == now && t % 8 == 0) f.particle("END_ROD", x, 4.8f, z, 3, 0.2f);
        }
        if (t % 5 == 0 && t > 10) {
            // The edges of each pool of light
            for (int i = -1; i < count; i++) {
                if (i >= 0 && !carries[i].delivered()) continue;
                float[] at = i < 0 ? GRATE : places[i];
                for (int k = 0; k < 20; k++) {
                    double a = TAU * k / 20;
                    f.dust(0xFFD060, at[0] + sin(a) * 2.2f, 0.15f, at[1] + cos(a) * 2.2f, 1, 0, 1.2f);
                }
            }
        }
        if (on) {
            int until = surgeAfter(t) - t;
            if (until == 80) {
                f.sound("entity.warden.sonic_charge", 0, 4, 0, 5, 0.5f);
                f.notice("The dark is falling: get into the light", 0xC080FF);
            }
            if (until > 0 && until < 80) {
                for (int k = 0; k < 10; k++) {
                    float[] at = polar(k * 2.39996 + t * 0.09, 2 + ((t * 3 + k * 37) % 100) / 10f);
                    if (!lit(at[0], at[1])) f.particle("SQUID_INK", at[0], 0.5f + until / 20f, at[1], 6, 0.6f);
                }
                if (until % 10 == 0) f.sound("entity.warden.heartbeat", 0, 2, 0, 5, 1.7f - until / 100f);
            }
            if (until <= 0 && until > -4) {
                for (int cx = -11; cx <= 11; cx += 2) {
                    for (int cz = -11; cz <= 11; cz += 2) {
                        if (Math.hypot(cx, cz) > 13 || lit(cx, cz)) continue;
                        f.hit(new Hit.Rect(cx, cz, 0.7f, 0.7f, 0, -1, 6));
                        if (until == 0) f.particle("SQUID_INK", cx, 1, cz, 5, 0.8f);
                    }
                }
                if (until == 0) f.sound("entity.generic.explode", 0, 2, 0, 5, 0.5f);
            }
        }
        for (int i = 0; i < lanes.length; i++) {
            int since = t - laneAt[i];
            if (!on || since < -lead() || since > 6) continue;
            float[] l = lanes[i];
            float share = clamp01((since + 6) / 12f);
            float x = lerp(l[0], l[2], share), z = lerp(l[1], l[3], share);
            float yaw = (float) Math.toDegrees(Math.atan2(l[0] - l[2], l[3] - l[1]));
            if (since < -6) {
                x = l[0] * 0.8f + l[2] * 0.2f;
                z = l[1] * 0.8f + l[3] * 0.2f;
            }
            f.prop("swoop" + i, "mob:vex", x, since < -6 ? 3 : 1, z, yaw, 2.2f);
            if (since == -lead() + 2) f.sound("entity.vex.ambient", x, 2, z, 4, 0.5f);
            if (since == 0) {
                f.sound("entity.vex.charge", (l[0] + l[2]) / 2, 1, (l[1] + l[3]) / 2, 4, 0.7f);
                for (int k = 2; k <= 12; k++) {
                    float at = k / 14f;
                    f.particle("LARGE_SMOKE", lerp(l[0], l[2], at), 1, lerp(l[1], l[3], at), 4, 0.4f);
                }
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        int i = current();
        if (i < 0 || t < stage.warn()) return Coach.NONE;
        int until = surgeAfter(t) - t;
        float[] best = GRATE;
        for (int k = 0; k < count; k++) {
            if (carries[k].delivered()
                    && me.distanceXZ(places[k][0], places[k][1]) < me.distanceXZ(best[0], best[1])) {
                best = places[k];
            }
        }
        // Only as early as it takes to walk there, with a little to spare
        float shelter = Math.max(0, me.distanceXZ(best[0], best[1]) - LIGHT + 1.2f) / 0.25f + 14;
        boolean finishes = carries[i].held() && me.distanceXZ(places[i][0], places[i][1]) / 0.25f + 10 < until;
        if (until < shelter && until > -5 && !finishes) return Coach.run(best[0], best[1], "Into the light");
        return carries[i].coach(me, "Take a flame", "Light the lamp");
    }
}
