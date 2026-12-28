package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;

import java.util.*;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A heat flash bakes the whole floor and only soaked skin survives it. Water is lobbed in one puddle
 * at a time: get wet late enough that you have not dried out, while steam pipes chase you about.
 */
class StaySoaked extends DoomFree {
    private static final float YARD = 12;
    private static final int LAND = 18;
    private static final int LEAD = 30;

    private Bone catapult, spoon, blob, pool, sun, rays;
    private int flashes;
    private float[][] puddle;
    private final Map<UUID, Integer> wetUntil = new HashMap<>();
    private final Map<UUID, Integer> survived = new HashMap<>();
    private final List<float[]> jets = new ArrayList<>();

    @Override
    protected void build() {
        flashes = Math.round(stage.option("flashes"));
        puddle = new float[flashes][];
        catapult = bone();
        catapult.add(block("spruce_log[axis=x]", 0, 0.5f, 0, 2.6f, 0.6f, 0.6f));
        catapult.add(block("spruce_planks", -1.0f, 1.0f, 0, 0.3f, 1.4f, 1.2f));
        catapult.add(block("spruce_planks", 1.0f, 1.0f, 0, 0.3f, 1.4f, 1.2f));
        spoon = bone();
        spoon.add(block("stripped_spruce_log[axis=z]", 0, 0, -0.9f, 0.3f, 0.3f, 2.2f));
        spoon.add(block("cauldron", 0, 0.1f, -2.1f, 0.9f, 0.7f, 0.9f));
        blob = bone();
        ball(blob, "light_blue_stained_glass", 0.6f, 0, 0, 0);
        pool = bone();
        add(pool, Shapes.disc("blue_stained_glass", 1, 0.08f, 0.1f, 3));
        band(pool, "light_blue_stained_glass", 1.0f, 14, 0.18f, 0.14f, 0.12f);
        sun = bone();
        ball(sun, "orange_stained_glass", 1.8f, 0, 0, 0);
        ball(sun, "shroomlight", 1.1f, 0, 0, 0);
        rays = bone();
        for (int i = 0; i < 8; i++) {
            float a = TAU * i / 8;
            rays.add(block("yellow_stained_glass", sin(a) * 2.7f, cos(a) * 2.7f, 0, 0.3f, 1.2f, 0.3f).rotZ(-a));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int every() {
        return Math.max(80, ticks(stage.option("flash-every")));
    }

    private int starts(int k) {
        return stage.warn() + k * every();
    }

    private int flash(int k) {
        return starts(k) + every() - 1;
    }

    private int wet() {
        return Math.round(stage.option("wet-ticks"));
    }

    /** The water boils off shortly before the flash. */
    private int boils(int k) {
        return flash(k) - 14;
    }

    private float wide() {
        return Brands.limit(1.8f * stage.size(), 1.4f, 2.8f);
    }

    @Override
    public int duration() {
        return flash(flashes - 1) + 30;
    }

    private void lob(int k) {
        Actor who = stage.target;
        float[] best = {0, 6};
        for (int tries = 0; tries < 80; tries++) {
            double a = stage.random.nextDouble() * TAU;
            float r = 5 + stage.random.nextFloat() * 3;
            float x = who.pos.x + sin(a) * r, z = who.pos.z + cos(a) * r;
            if (Math.hypot(x, z) > YARD - 2.5f) continue;
            boolean clear = true;
            for (Actor actor : stage.actors) clear &= actor.distanceXZ(x, z) > 4.5f || actor.distanceXZ(0, 0) > 20;
            best = new float[]{x, z};
            if (clear) break;
        }
        puddle[k] = best;
    }

    private List<Hit> steam(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] jet : jets) {
            if (t >= jet[4] && t < jet[4] + 4) {
                hits.add(new Hit.Lane(jet[0], jet[1], jet[2], jet[3], Brands.limit(1.3f * stage.size(), 1.0f, 1.9f), 0, 2.4f));
            }
        }
        return hits;
    }

    private int round(int t) {
        int k = 0;
        while (k < flashes - 1 && t > flash(k)) k++;
        return k;
    }

    @Override
    protected void draw(int t, Frame f) {
        int k = round(t);
        int since = t - starts(k);
        if (since == 0) {
            lob(k);
            f.sound("block.piston.extend", 0, 1, YARD + 2, 4f, 0.6f);
            if (k == 0) f.notice("Be soaked when the flash comes!", 0x55CCFF);
        }
        // The last jet goes off early enough to leave time to get back in before the water boils off
        int last = boils(k) - starts(k) - LEAD - 14;
        if (since >= 6 && since <= last && (since - 6) % Math.max(15, Math.min(32, last - 6)) == 0) {
            double a = stage.random.nextDouble() * Math.PI;
            float dx = sin(a) * 13, dz = cos(a) * 13;
            Actor me = stage.target;
            jets.add(new float[]{me.pos.x - dx, me.pos.z - dz, me.pos.x + dx, me.pos.z + dz, t + LEAD});
            f.sound("block.copper_bulb.turn_on", me.pos.x, 1, me.pos.z, 3f, 0.6f);
        }
        float rise = smooth(t / 20f);
        f.bone(catapult).at(0, -2 * (1 - rise), YARD + 2);
        float fling = since < 0 ? 0 : since < 4 ? since / 4f : clamp01(1 - (since - 14) / 20f);
        f.bone(spoon).at(0, 1.3f - 2 * (1 - rise), YARD + 2).rotX(0.2 + fling * 1.3);

        Frame.State drop = f.bone(blob);
        Frame.State water = f.bone(pool);
        drop.hide();
        water.hide();
        float[] p = puddle[k];
        if (p != null) {
            if (since >= 0 && since < LAND) {
                float u = since / (float) LAND;
                drop.visible = true;
                drop.at(lerp(0, p[0], u), lerp(2, 0.3f, u) + 8 * u * (1 - u), lerp(YARD + 1, p[1], u)).rotY(t * 0.3).rotX(t * 0.2);
                if (t % 2 == 0) f.particle("FALLING_WATER", drop.pos.x, drop.pos.y, drop.pos.z, 8, 0.4f);
            } else if (since >= LAND && t < boils(k)) {
                float spread = smooth((since - LAND) / 5f);
                float shrink = 1 - 0.35f * clamp01((t - boils(k) + 30) / 30f);
                water.visible = true;
                water.at(p[0], 0, p[1]).scale(wide() * spread * shrink, 1, wide() * spread * shrink);
                if (since == LAND) {
                    f.sound("entity.generic.splash", p[0], 0.5f, p[1], 4f, 0.8f);
                    f.particle("SPLASH", p[0], 0.5f, p[1], 60, 1.4f);
                }
                if (t % 5 == 0) f.particle("BUBBLE_POP", p[0], 0.3f, p[1], 8, wide() * 0.6f);
                if (t > boils(k) - 24 && t % 3 == 0) f.particle("CLOUD", p[0], 0.4f, p[1], 6, wide() * 0.6f);
                for (Actor actor : stage.actors) {
                    if (Brands.on(actor, p[0], p[1], wide() * shrink)) {
                        if (!wetUntil.containsKey(actor.id) || wetUntil.get(actor.id) < t) {
                            f.sound("entity.player.splash", p[0], 0.5f, p[1], 2f, 1.3f);
                        }
                        wetUntil.put(actor.id, t + wet());
                    }
                }
            }
            if (t == boils(k)) Brands.hiss(f, p[0], 0.5f, p[1]);
        }
        for (Actor actor : stage.actors) {
            int left = wetUntil.getOrDefault(actor.id, -1) - t;
            if (left > 0 && t % 4 == 0) {
                // The ring thins as they dry
                f.particle("DRIPPING_WATER", actor.pos.x, actor.air + 2.0f, actor.pos.z, 3, 0.3f);
                halo(f, Brands.COOL, actor.pos.x, actor.pos.z, 0.6f, actor.air + 2.3f, Math.max(1, left / 7));
            }
        }

        int left = flash(k) - t;
        float swell = left >= 0 && left < 40 ? 1 + (40 - left) / 50f : 1;
        f.bone(sun).at(0, 11, 0).rotY(t * 0.02).scale(rise * swell);
        f.bone(rays).at(0, 11, 0).rotZ(t * 0.03).scale(rise * swell);
        if (left > 0 && left <= 40 && left % (left <= 16 ? 4 : 8) == 0) {
            f.sound("block.note_block.bit", 0, 4, 0, 4f, 0.7f + (40 - left) / 40f);
            halo(f, 0xFFD000, 0, 0, YARD * left / 40f + 0.5f, 0.2f, 60);
        }
        if (left == 0) {
            f.sound("entity.blaze.shoot", 0, 2, 0, 4f, 0.5f);
            f.sound("entity.generic.explode", 0, 2, 0, 3f, 0.7f);
            f.particle("FLASH", 0, 4, 0, 1, 0);
            for (int i = 0; i < 40; i++) {
                double a = i * 2.4;
                float r = YARD * (float) Math.sqrt(i / 40f);
                f.particle("FLAME", sin(a) * r, 0.4f, cos(a) * r, 8, 0.8f);
            }
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(0, 0) > 20) continue;
                if (wetUntil.getOrDefault(actor.id, -1) < t) Brands.burn(f, actor);
                else {
                    Brands.hiss(f, actor.pos.x, 1.5f, actor.pos.z);
                    if (survived.merge(actor.id, 1, Integer::sum) % 2 == 0) stage.release(actor);
                }
                wetUntil.remove(actor.id);
            }
        }
        for (float[] jet : jets) {
            int at = t - (int) jet[4];
            if (at < 0 && t % 4 == 0) {
                f.warn(new Hit.Lane(jet[0], jet[1], jet[2], jet[3], 1.3f, 0, 2.4f), 0xDDDDDD);
                f.particle("SMOKE", jet[0] * 0.5f + jet[2] * 0.5f, 0.2f, jet[1] * 0.5f + jet[3] * 0.5f, 6, 0.4f);
            } else if (at >= 0 && at < 4) {
                for (int d = 0; d <= 10; d++) {
                    float u = d / 10f;
                    f.particle("CLOUD", lerp(jet[0], jet[2], u), 1, lerp(jet[1], jet[3], u), 5, 0.4f);
                }
                if (at == 0) f.sound("block.lava.extinguish", (jet[0] + jet[2]) / 2, 1, (jet[1] + jet[3]) / 2, 4f, 0.6f);
            }
        }
        steam(t).forEach(f::hit);
        if (t % 4 == 0) f.particle("ASH", 0, 3, 0, 20, 8);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = round(t);
        float[] p = puddle[k];
        Coach job = Coach.NONE;
        // Wet enough to see the flash out already
        if (p != null && t < boils(k) && wetUntil.getOrDefault(me.id, -1) < flash(k) + 1) {
            job = Coach.run(p[0], p[1], t - starts(k) < LAND ? "Get to where it lands" : "Into the water");
        }
        return DoomParts.weave(t, me, job, this::steam, leash(t));
    }
}
