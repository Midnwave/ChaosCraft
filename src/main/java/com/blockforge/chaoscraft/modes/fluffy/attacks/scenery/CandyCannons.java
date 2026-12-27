package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;
import org.joml.Vector3f;

/**
 * Candy cannons round the sweet shop yard lob flaming jawbreakers at you while gumdrops rain down.
 * Punch each jawbreaker back to blow up the cannon that fired it.
 */
final class CandyCannons extends FluffyJob {
    private static final float OUT = 11;
    private static final int DROPS = 12;

    private Bone[] cannons, lollies, drops;
    private float[][] at;
    private int[] health;
    private final float[][] dropAt = new float[DROPS][];
    private Tasks.Volley shot;
    private float[] aimAt;
    private int count, hits, flight, from, next, dropped;
    private boolean struck;

    @Override
    protected void make() {
        size = stage.size();
        count = Math.round(stage.option("cannons"));
        hits = Math.round(stage.option("hits"));
        flight = beat(stage.option("flight-ticks"));
        float turn = stage.random.nextFloat() * 6.28f;

        cannons = new Bone[count];
        lollies = new Bone[count * 3];
        at = new float[count][];
        health = new int[count];
        for (int i = 0; i < count; i++) {
            at[i] = around(i, count, OUT, turn);
            health[i] = hits;
            Bone c = bone();
            cannons[i] = c;
            // Built facing +z, the barrel in stripes
            for (int band = 0; band < 6; band++) {
                String stripe = band % 2 == 0 ? "red_concrete" : "white_concrete";
                FluffyShapes.add(c, stripe, 0, 1.6f + band * 0.14f, -0.9f + band * 0.5f, 1.3f - band * 0.04f,
                        1.3f - band * 0.04f, 0.5f);
            }
            FluffyShapes.add(c, "gold_block", 0, 2.45f, 2.1f, 1.45f, 1.45f, 0.3f);
            FluffyShapes.add(c, "black_concrete", 0, 2.45f, 2.27f, 0.7f, 0.7f, 0.06f);
            for (int side = -1; side <= 1; side += 2) {
                FluffyShapes.add(c, "dark_oak_planks", side * 0.85f, 0.85f, 0, 0.3f, 1.7f, 1.7f);
                FluffyShapes.add(c, "pink_concrete", side * 1.02f, 0.85f, 0, 0.12f, 0.6f, 0.6f);
            }
            FluffyShapes.add(c, "spruce_planks", 0, 0.3f, -0.6f, 1.4f, 0.6f, 2.4f);
            for (int h = 0; h < 3; h++) {
                lollies[i * 3 + h] = bone();
                FluffyShapes.add(lollies[i * 3 + h], "white_concrete", 0, -0.45f, 0, 0.1f, 0.8f, 0.1f);
                FluffyShapes.ball(lollies[i * 3 + h], h == 1 ? "lime_concrete" : "magenta_concrete", 0, 0, 0, 0.26f);
            }
        }
        drops = new Bone[DROPS];
        String[] gum = {"lime_concrete", "orange_concrete", "magenta_concrete", "light_blue_concrete"};
        for (int i = 0; i < DROPS; i++) {
            drops[i] = bone();
            FluffyShapes.add(drops[i], gum[i % 4], 0, 0.45f, 0, 1.3f, 0.9f, 1.3f);
            FluffyShapes.add(drops[i], gum[i % 4], 0, 1.05f, 0, 0.95f, 0.45f, 0.95f);
            FluffyShapes.add(drops[i], "white_wool", 0, 1.35f, 0, 0.5f, 0.25f, 0.5f);
        }
        next = stage.warn();
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return Math.round(count * hits * (stage.option("flight-ticks") * 1.6f + 30) + 140);
    }

    @Override
    protected String task() {
        return "Punch the jawbreakers back!";
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (Tasks.Volley.ID.equals(id)) struck = true;
    }

    private void load(int t) {
        for (int k = 0; k < count && health[from] <= 0; k++) from = (from + 1) % count;
        aimAt = aim(stage.target, 1);
        float x = at[from][0] * 0.82f, z = at[from][1] * 0.82f;
        shot = new Tasks.Volley(x, 2.4f, z, aimAt[0], aimAt[1], t, flight, 0);
        // Gumdrops fall elsewhere while it flies
        for (int i = 0; i < 2; i++) {
            float[] spot = spot(i == 0 ? 4.5f : 3.5f);
            if (spot == null) continue;
            int slot = dropped++ % DROPS;
            dropAt[slot] = new float[]{spot[0], spot[1], t + 26 + i * 6};
            int lands = t + 26 + i * 6;
            dangers.add(lands, lands + 4, new Hit.Circle(spot[0], spot[1], 1.3f * size, 0, 2));
        }
    }

    /** A spot that leaves the place you must stand for this shot alone. */
    private float[] spot(float away) {
        for (int tries = 0; tries < 30; tries++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float far = (float) Math.sqrt(stage.random.nextDouble()) * 10;
            float x = sin(a) * far, z = cos(a) * far;
            if (Math.hypot(x - aimAt[0], z - aimAt[1]) >= away) return new float[]{x, z};
        }
        return null;
    }

    @Override
    protected void work(int t, Frame f) {
        if (shot == null) {
            if (t < next) return;
            load(t);
            f.sound("entity.generic.explode", at[from][0], 2, at[from][1], 2f, 1.6f);
            f.particle("LARGE_SMOKE", at[from][0] * 0.8f, 2.4f, at[from][1] * 0.8f, 20, 0.5f);
        }
        if (struck) {
            struck = false;
            if (shot.strike(t)) {
                float[] ball = shot.at(t);
                f.sound("entity.firework_rocket.blast", ball[0], ball[1], ball[2], 3f, 1.4f);
                f.particle("CRIT", ball[0], ball[1], ball[2], 20, 0.4f);
            }
        }
        if (shot.update(f, t)) {
            f.hit(new Hit.Circle(aimAt[0], aimAt[1], 2.0f * size, 0, 2.5f));
            f.particle("EXPLOSION", aimAt[0], 0.8f, aimAt[1], 6, 1f);
            f.sound("entity.generic.explode", aimAt[0], 1, aimAt[1], 3f, 1.2f);
            shot = null;
            next = t + beat(16);
            from = (from + 1) % count;
        } else if (shot.returned() > 0) {
            health[from]--;
            float x = at[from][0], z = at[from][1];
            f.particle("EXPLOSION", x, 2, z, health[from] <= 0 ? 12 : 4, 1f);
            f.sound("entity.generic.explode", x, 2, z, 3f, health[from] <= 0 ? 0.8f : 1.5f);
            FluffyShapes.confetti(f, x, 2.5f, z, 1.4f, 10);
            shot = null;
            next = t + beat(16);
            from = (from + 1) % count;
        }
    }

    @Override
    protected boolean done() {
        for (int h : health) {
            if (h > 0) return false;
        }
        return true;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 18f);
        for (int i = 0; i < count; i++) {
            float x = at[i][0], z = at[i][1];
            float yaw = (float) Math.atan2(-x, -z);
            boolean dead = health[i] <= 0 || succeeded();
            boolean firing = shot != null && from == i;
            f.bone(cannons[i]).at(x, -3 * (1 - rise) - (dead ? 0.7f : 0), z).rotY(yaw)
                    .rotX(dead ? 0.4f : 0).rotZ(dead ? 0.3f : 0);
            for (int h = 0; h < 3; h++) {
                Frame.State lolly = f.bone(lollies[i * 3 + h]);
                if (h >= health[i] || succeeded()) lolly.hide();
                else lolly.at(x + (h - (health[i] - 1) / 2f) * 0.8f, 4.2f * rise + sin(t * 0.15 + h) * 0.12f, z);
            }
            if (dead && t % 8 == i) f.particle("CAMPFIRE_COSY_SMOKE", x, 1.8f, z, 2, 0.4f);
            if (firing && t % 3 == 0) f.particle("FLAME", x * 0.8f, 2.4f, z * 0.8f, 3, 0.2f);
        }
        for (int i = 0; i < DROPS; i++) {
            float[] drop = dropAt[i];
            if (drop == null || t > drop[2] + 18 || succeeded()) {
                f.bone(drops[i]).hide();
                continue;
            }
            float fall = clamp01(1 - (drop[2] - t) / 26f);
            f.bone(drops[i]).at(drop[0], (1 - fall * fall) * 12, drop[1])
                    .scale(size * (t > drop[2] ? 1 - (t - drop[2]) / 20f : 1));
            if (t == (int) drop[2]) {
                f.sound("block.slime_block.fall", drop[0], 0, drop[1], 2f, 0.8f);
                f.particle("ITEM_SLIME", drop[0], 0.4f, drop[1], 18, 0.8f);
            }
        }
        if (shot != null && shot.flying(t) && !succeeded()) {
            float[] ball = shot.at(t);
            f.prop("jawbreaker", "item:fire_charge", ball[0], ball[1], ball[2], t * 0.4f, 2.4f);
            f.particle(shot.returning() ? "END_ROD" : "FLAME", ball[0], ball[1], ball[2], 3, 0.25f);
            if (!shot.returning() && t % 4 == 0) {
                Hit landing = new Hit.Circle(aimAt[0], aimAt[1], 2.0f * size, 0, 2.5f);
                f.warn(landing, 0xFF9020);
                Vector3f here = new Vector3f(aimAt[0], 0.2f, aimAt[1]);
                f.dust(0xFF9020, here.x, here.y, here.z, 4, 0.5f, 1.6f);
            }
        }
        if (t > stage.warn() && t % 10 == 0 && !succeeded()) f.particle("HAPPY_VILLAGER", 0, 0.3f, 0, 6, 6);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (shot != null) return shot.coach(me, t, "Punch it back!");
        return new Coach(null, null, false, false, false, "Watch the cannons");
    }
}
