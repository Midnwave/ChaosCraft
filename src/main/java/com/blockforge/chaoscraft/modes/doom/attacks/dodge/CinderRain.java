package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/** Burning stones pour out of the sky. Each one rings the ground it is about to hit: stay out. */
public class CinderRain extends DoomZones {
    private static final int FLYING = 5;

    private final Bone[] stones = new Bone[FLYING];
    private final Bone[] marks = new Bone[FLYING];
    private final Bone[] craters = new Bone[FLYING];
    private float[][] spots;

    @Override
    protected void build() {
        spots = new float[Math.round(stage.option("stones"))][];
        float s = reach() / 2.1f;
        String[] shells = {"netherrack", "blackstone", "basalt", "cobbled_deepslate", "nether_bricks"};
        for (int i = 0; i < FLYING; i++) {
            Bone stone = bone();
            Kit.ball(stone, shells[i], 1.0f * s, 0);
            stone.add(Kit.block("magma_block", 0, 0, 0, 1.6f * s, 1.6f * s, 1.6f * s).rotY(0.78).rotX(0.78));
            for (int k = 1; k <= 4; k++) {
                stone.add(Kit.block(k < 3 ? "orange_stained_glass" : "gray_stained_glass", 0, 0.8f * s + k * 0.55f, 0,
                        0.9f - k * 0.14f, 0.55f, 0.9f - k * 0.14f).rotY(k));
            }
            stones[i] = stone;
            Bone mark = bone();
            for (int k = 0; k < 10; k++) {
                double a = Kit.TAU * k / 10;
                mark.add(Kit.block("red_concrete", sin(a) * 2.1f * s, 0.06f, cos(a) * 2.1f * s, 1.1f * s, 0.1f, 0.16f).rotY(a));
            }
            mark.add(Kit.block("orange_stained_glass", 0, 0.05f, 0, 1.2f, 0.07f, 1.2f).rotY(0.78));
            marks[i] = mark;
            Bone crater = bone();
            crater.add(Kit.block("magma_block", 0, 0.08f, 0, 1.8f * s, 0.14f, 1.8f * s));
            for (int k = 0; k < 6; k++) {
                double a = Kit.TAU * k / 6 + 0.3;
                crater.add(Kit.block("blackstone", sin(a) * 1.4f * s, 0.2f, cos(a) * 1.4f * s, 0.7f, 0.35f, 0.4f).rotY(a).rotX(0.4));
            }
            craters[i] = crater;
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9);
    }

    private float reach() {
        return stage.option("blast-radius") * stage.size();
    }

    private int apart() {
        return Math.max(8, ticks(13));
    }

    private int flight() {
        return Math.max(24, ticks(28));
    }

    private int locks(int i) {
        return Math.max(1, stage.warn() - 8) + i * apart();
    }

    private int lands(int i) {
        return locks(i) + flight();
    }

    @Override
    public int duration() {
        return lands(spots.length - 1) + 16;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < spots.length; i++) {
            if (spots[i] == null) continue;
            if (t >= lands(i) && t < lands(i) + 2) {
                hits.add(new Hit.Circle(spots[i][0], spots[i][1], reach(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0xFF4411;
    }

    @Override
    protected void draw(int t, Frame f) {
        for (int i = 0; i < spots.length; i++) {
            if (t != locks(i)) continue;
            Actor who = stage.actors.isEmpty() ? stage.target : stage.actors.get(stage.random.nextInt(stage.actors.size()));
            float x = who.pos.x, z = who.pos.z;
            // Every other stone is meant for someone; the rest fall wide
            if (i % 2 == 1) {
                double a = stage.random.nextDouble() * Kit.TAU;
                float d = 2.5f + stage.random.nextFloat() * 3;
                x += sin(a) * d;
                z += cos(a) * d;
            }
            spots[i] = Kit.within(x, z, 0, 0, 8.5f);
            replan();
            sound(f, "entity.blaze.shoot", spots[i][0], spots[i][1], 2f, 0.5f);
        }
        for (int slot = 0; slot < FLYING; slot++) {
            Frame.State stone = put(f, stones[slot], 0, 0, 0);
            Frame.State mark = put(f, marks[slot], 0, 0, 0);
            Frame.State crater = put(f, craters[slot], 0, 0, 0);
            int live = -1, fallen = -1;
            for (int i = slot; i < spots.length; i += FLYING) {
                if (spots[i] == null) continue;
                if (t < lands(i)) live = i;
                else fallen = i;
            }
            if (live < 0) {
                stone.hide();
                mark.hide();
            } else {
                float u = clamp01((t - locks(live)) / (float) flight());
                stone.pos.set(spots[live][0], ground + 1 + 22 * (1 - u * u), spots[live][1]);
                stone.rotY(t * 0.25 + slot);
                mark.pos.set(spots[live][0], ground, spots[live][1]);
                mark.rotY(t * 0.08).scale(1.2f - 0.2f * u);
                if (t % 3 == 0) burst(f, "FLAME", spots[live][0], 2 + 22 * (1 - u * u), spots[live][1], 4, 0.4f);
            }
            if (fallen < 0 || t > lands(fallen) + apart() * 2) {
                crater.hide();
            } else {
                crater.pos.set(spots[fallen][0], ground, spots[fallen][1]);
                crater.rotY(fallen);
            }
        }
        for (int i = 0; i < spots.length; i++) {
            if (spots[i] == null || t != lands(i)) continue;
            sound(f, "entity.generic.explode", spots[i][0], spots[i][1], 2f, 0.9f + (i % 4) * 0.1f);
            burst(f, "EXPLOSION", spots[i][0], 0.6f, spots[i][1], 5, 0.9f);
            burst(f, "LAVA", spots[i][0], 0.4f, spots[i][1], 14, 1f);
        }
        if (t == 0) {
            sound(f, "entity.ghast.warn", 0, 0, 3f, 0.5f);
            f.notice("Watch the ground!", 0xFF6633);
        }
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
