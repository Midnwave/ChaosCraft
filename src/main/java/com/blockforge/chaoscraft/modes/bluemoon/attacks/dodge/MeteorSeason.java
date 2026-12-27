package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A meteor shower out of a blue moon's sky. Watch the growing shadows, keep off the smouldering craters,
 * and when the great one comes, be at the far side of the arena from it.
 */
final class MeteorSeason extends ZoneScript {
    private static final float YARD = 11;
    private static final int FALL = 16, BURN = 36, SLOTS = 14;
    private static final String[] ROCK = {"blackstone", "crying_obsidian", "blue_ice", "tuff"};

    private static final class Fall {
        int lock, land;
        float dx, dz, x, z, size;
        boolean aimed, atPlayer;
    }

    private final List<Fall> falls = new ArrayList<>();
    private final Bone[] rocks = new Bone[SLOTS];
    private final Bone[] shadows = new Bone[SLOTS];
    private final Bone[] craters = new Bone[SLOTS];
    private Bone giant, giantShadow, giantCrater, moon;
    private int bigLock, bigLand;
    private float bigX, bigZ;
    private boolean bigAimed;
    private float[] escape;

    @Override
    protected void build() {
        int count = Math.round(stage.option("meteors"));
        float gap = Math.max(4, stage.option("rain-ticks") / stage.speed());
        for (int i = 0; i < count; i++) {
            Fall fall = new Fall();
            fall.land = stage.warn() + Math.round(i * gap);
            fall.lock = Math.max(0, fall.land - stage.warn());
            fall.atPlayer = i % 3 == 0;
            float a = stage.random.nextFloat() * Lunar.TAU;
            float r = fall.atPlayer ? stage.random.nextFloat() * 0.8f : 2 + stage.random.nextFloat() * 6.5f;
            fall.dx = sin(a) * r;
            fall.dz = cos(a) * r;
            fall.size = 0.8f + stage.random.nextFloat() * 0.6f;
            falls.add(fall);
        }
        bigLock = falls.getLast().land + 10;
        bigLand = bigLock + stage.warn() + 20;

        for (int i = 0; i < SLOTS; i++) {
            rocks[i] = bone();
            Lunar.orb(rocks[i], ROCK[i % ROCK.length], 0.85f, 0, 0, 0);
            rocks[i].add(Lunar.box("magma_block", 0.3f, 0.2f, -0.3f, 0.8f, 0.8f, 0.8f).rotY(0.6).rotX(0.4));
            for (int k = 1; k <= 2; k++) {
                float w = 1.1f - k * 0.3f;
                rocks[i].add(Lunar.box(k == 1 ? "orange_stained_glass" : "light_blue_stained_glass",
                        0.3f * k, 1.1f * k, -0.2f * k, w, 1.3f, w).rotY(k));
            }
            shadows[i] = bone();
            Lunar.ghosts(shadows[i], Shapes.disc("black_stained_glass", 1.6f, 0.05f, 0.06f, 3));
            Lunar.floorRing(shadows[i], "red_concrete", 1.6f, 10);
            craters[i] = bone();
            Lunar.ghosts(craters[i], Shapes.ring("cobbled_deepslate", 1.4f, 8, 0.55f, 0.4f, 0.2f));
            craters[i].add(Lunar.box("magma_block", 0, 0.05f, 0, 1.6f, 0.1f, 1.6f).rotY(0.4));
        }
        giant = bone();
        Lunar.moon(giant, "blue_ice", "deepslate", 3f * stage.size(), 46);
        for (int k = 1; k <= 4; k++) {
            float w = 4.6f - k * 0.8f;
            giant.add(Lunar.box("light_blue_stained_glass", 0, 2.4f + k * 1.6f, 0, w, 1.7f, w).rotY(k * 0.7));
        }
        giantShadow = bone();
        Lunar.floorRing(giantShadow, "red_concrete", blast(), 36);
        Lunar.floorRing(giantShadow, "red_concrete", blast() * 0.55f, 20);
        giantCrater = bone();
        Lunar.ghosts(giantCrater, Shapes.ring("cobbled_deepslate", 3.6f, 22, 1f, 0.9f, 0.4f));
        moon = bone();
        Lunar.crescent(moon, "sea_lantern", "blue_ice", 3f, 1.2f, 0, 13);
    }

    @Override
    public int duration() {
        return bigLand + 40;
    }

    private float radius(Fall fall) {
        return 1.7f * fall.size * stage.size();
    }

    /** The great one's reach, held to what can still be run from. */
    private float blast() {
        return 7.5f * Math.min(1.1f, stage.size());
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Fall fall : falls) {
            if (!fall.aimed || t < fall.land) continue;
            if (t <= fall.land + 3) hits.add(new Hit.Circle(fall.x, fall.z, radius(fall), 0, 3));
            // The cold ahead of the great one snuffs the small fires out, so the way is clear
            else if (t < Math.min(fall.land + BURN, bigLock)) {
                hits.add(new Hit.Circle(fall.x, fall.z, radius(fall) * 0.48f, 0, 1f));
            }
        }
        if (bigAimed && t >= bigLand && t <= bigLand + 5) {
            hits.add(new Hit.Circle(bigX, bigZ, blast(), 0, 5));
        }
        return hits;
    }

    @Override
    protected int lead() {
        return Math.max(30, Math.min(40, stage.warn() + 8));
    }

    @Override
    protected void show(int t, Frame f) {
        for (Fall fall : falls) {
            if (t != fall.lock || fall.aimed) continue;
            fall.x = (fall.atPlayer ? stage.target.pos.x : 0) + fall.dx;
            fall.z = (fall.atPlayer ? stage.target.pos.z : 0) + fall.dz;
            fall.aimed = true;
            replan();
        }
        if (t == bigLock) {
            bigX = stage.target.pos.x;
            bigZ = stage.target.pos.z;
            bigAimed = true;
            replan();
            f.notice("The great one. Run!", Lunar.BLOOD);
            f.sound("entity.ender_dragon.growl", bigX, 10, bigZ, 4f, 0.5f);
        }
        for (int i = 0; i < SLOTS; i++) {
            Lunar.on(f,rocks[i]).hide();
            Lunar.on(f,shadows[i]).hide();
            Lunar.on(f,craters[i]).hide();
        }
        for (int i = 0; i < falls.size(); i++) {
            Fall fall = falls.get(i);
            if (!fall.aimed || t >= fall.land + BURN || t >= bigLock && t > fall.land + 3) continue;
            int slot = i % SLOTS;
            float scale = fall.size * stage.size();
            if (t < fall.land) {
                float soon = 1 - clamp01((fall.land - t) / (float) stage.warn());
                Lunar.on(f,shadows[slot]).at(fall.x, 0, fall.z).scale(scale * (0.35f + 0.65f * soon), 1, scale * (0.35f + 0.65f * soon));
                if (t >= fall.land - FALL) {
                    float u = (t - fall.land + FALL) / (float) FALL;
                    Lunar.on(f,rocks[slot]).at(fall.x + (1 - u) * 4, lerp(20, 0.5f, u * u), fall.z - (1 - u) * 2.5f)
                            .rotY(t * 0.3).rotZ(0.2).scale(scale);
                    f.particle("FLAME", fall.x + (1 - u) * 4, lerp(20, 0.5f, u * u) + 1, fall.z - (1 - u) * 2.5f, 4, 0.3f);
                }
                if (t == fall.land - FALL) f.sound("entity.ghast.shoot", fall.x, 8, fall.z, 1.6f, 0.5f);
            } else {
                float cool = 1 - smooth((t - fall.land - BURN + 12) / 12f);
                Lunar.on(f,craters[slot]).at(fall.x, 0, fall.z).rotY(i).scale(scale, scale * Math.max(0.05f, cool), scale);
                if (t == fall.land) Lunar.impact(f, fall.x, fall.z, 2f);
                else if (t % 5 == 0) f.particle("SMOKE", fall.x, 0.3f, fall.z, 4, 0.6f);
            }
        }
        Frame.State big = Lunar.on(f,giant), shadow = Lunar.on(f,giantShadow), hole = Lunar.on(f,giantCrater);
        if (!bigAimed || t > bigLand) big.hide();
        else {
            float u = clamp01((t - bigLock) / (float) (bigLand - bigLock));
            big.at(bigX, lerp(34, 1.5f, u * u * u), bigZ).rotY(t * 0.06).rotX(t * 0.04);
        }
        if (bigAimed && t < bigLand) shadow.at(bigX, 0, bigZ).rotY(t * 0.02);
        else shadow.hide();
        if (bigAimed && t > bigLand) hole.at(bigX, 0, bigZ).scale(smooth((t - bigLand) / 4f));
        else hole.hide();
        if (t == bigLand) {
            f.sound("entity.generic.explode", bigX, 1, bigZ, 6f, 0.5f);
            f.sound("item.mace.smash_ground_heavy", bigX, 1, bigZ, 6f, 0.5f);
            f.particle("EXPLOSION_EMITTER", bigX, 1, bigZ, 2, 1f);
            for (int i = 0; i < 24; i++) {
                float a = Lunar.TAU * i / 24;
                f.particle("CAMPFIRE_COSY_SMOKE", bigX + sin(a) * 5, 0.5f, bigZ + cos(a) * 5, 4, 0.8f);
                f.particle("SNOWFLAKE", bigX + sin(a) * 6.5f, 0.5f, bigZ + cos(a) * 6.5f, 8, 0.8f);
            }
        }
        Lunar.on(f,moon).at(-9, 16, 9).rotY(0.7).rotX(-1.35).scale(smooth(t / 20f));
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        if (bigAimed && t <= bigLand && Math.hypot(me.pos.x - bigX, me.pos.z - bigZ) < blast() + 0.8f) {
            if (escape == null) escape = wayOut(me);
            return Coach.run(escape[0], escape[1], "Get clear of the great one!");
        }
        return Lunar.plan(this::at, t, me, fence(t), me.pos.x * 0.8f, me.pos.z * 0.8f, "Out from under the shadows");
    }

    /** The straight run out of the great one's reach that crosses the fewest craters. */
    private float[] wayOut(Actor me) {
        float out = blast() + 1.5f;
        float a = Lunar.heading(me.pos.x - bigX, me.pos.z - bigZ);
        // Straight away from it, or through the middle of the yard if that runs out of room
        if (Math.hypot(bigX + sin(a) * out, bigZ + cos(a) * out) > YARD) a = Lunar.heading(-bigX + 0.01f, -bigZ);
        return new float[]{bigX + sin(a) * out, bigZ + cos(a) * out};
    }

    @Override
    protected int warningColour() {
        return 0xFF8030;
    }
}
