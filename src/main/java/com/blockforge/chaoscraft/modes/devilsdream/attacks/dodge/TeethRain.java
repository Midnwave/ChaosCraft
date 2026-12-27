package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * It rains teeth. Four canopy beds drift round the room: be under one when the sky opens. The bed that
 * shakes will collapse just after the next downpour, so do not pick that one.
 */
final class TeethRain extends DreamScript {
    private static final int BEDS = 4;
    private static final float YARD = 9;
    private static final float ORBIT = 5;

    private final Bone[] roofs = new Bone[BEDS];
    private final Bone[] frames = new Bone[BEDS];
    private final Bone[] drops = new Bone[36];
    private final float[][] fallen = new float[36][2];
    private Bone clouds;
    private int pours, first, period;
    private int[] doomed;
    private float turned, drift;

    @Override
    protected void build() {
        pours = Math.round(stage.option("downpours"));
        first = stage.warn();
        period = Math.max(56, ticks(62)) + rest();
        turned = roll(0, TAU);
        drift = (stage.random.nextBoolean() ? 1 : -1) * 0.006f * Math.min(1.5f, stage.speed());
        doomed = new int[pours];
        for (int i = 0; i < pours; i++) doomed[i] = stage.random.nextInt(BEDS);

        float half = 1.9f * Math.max(0.9f, Math.min(1.25f, stage.size()));
        for (int i = 0; i < BEDS; i++) {
            roofs[i] = bone();
            roofs[i].add(Part.box("crimson_planks", 0, 3.1f, 0, half * 2, 0.3f, half * 2));
            for (int k = -1; k <= 1; k += 2) {
                Dream.box(roofs[i], "red_wool", k * half, 2.8f, 0, 0.14f, 0.5f, half * 2);
                Dream.box(roofs[i], "red_wool", 0, 2.8f, k * half, half * 2, 0.5f, 0.14f);
            }
            Dream.box(roofs[i], "dark_oak_slab", 0, 3.34f, 0, half * 1.2f, 0.2f, half * 1.2f);
            frames[i] = bone();
            for (int x = -1; x <= 1; x += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    Dream.box(frames[i], "dark_oak_log", x * (half - 0.12f), 1.5f, z * (half - 0.12f), 0.22f, 3.0f, 0.22f);
                }
            }
            Dream.box(frames[i], "white_wool", 0, 0.12f, 0, half * 1.6f, 0.2f, half * 1.8f);
            Dream.box(frames[i], "red_carpet", 0, 0.25f, -0.4f, half * 1.6f, 0.08f, half);
        }
        for (int i = 0; i < drops.length; i++) {
            drops[i] = bone();
            Dream.box(drops[i], "bone_block", 0, 0.6f, 0, 0.42f, 0.7f, 0.42f);
            Dream.box(drops[i], "bone_block", 0, 0.1f, 0, 0.22f, 0.4f, 0.22f);
            Dream.box(drops[i], "red_nether_bricks", 0, 1.02f, 0, 0.5f, 0.2f, 0.5f);
        }
        clouds = bone();
        for (int i = 0; i < 9; i++) {
            double a = TAU * i / 9;
            float r = i == 0 ? 0 : 6;
            Dream.box(clouds, i % 2 == 0 ? "nether_wart_block" : "red_nether_bricks",
                    sin(a) * r, 13 + (i % 3) * 0.4f, cos(a) * r, 4.6f, 1.2f, 4.6f);
        }
        hold(Fence.circle(0, 0, YARD));
    }

    private int pourAt(int i) {
        return first + lead() + i * period;
    }

    private float[] bed(int i, int t) {
        return polar(turned + TAU * i / BEDS + drift * t, ORBIT);
    }

    /** How far a bed has collapsed, 0..1. */
    private float collapse(int bed, int t) {
        for (int i = 0; i < pours; i++) {
            int into = t - (pourAt(i) + 14);
            if (doomed[i] == bed && into >= -3 && into < 22) {
                return into < 0 ? smooth((into + 3) / 3f) * 0.9f : into < 14 ? 1 : 1 - (into - 14) / 8f;
            }
        }
        return 0;
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone roof : roofs) if (roof == bone) return true;
        return false;
    }

    @Override
    public int duration() {
        return pourAt(pours - 1) + 44;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(2);
        for (int i = 0; i < pours; i++) {
            int into = t - pourAt(i);
            if (into >= 0 && into < 3) hits.add(new Hit.Gaze(new Vector3f(0, 90, 0), 0, 0, YARD + 1));
            if (into >= 14 && into < 18) {
                float[] at = bed(doomed[i], pourAt(i) + 14);
                hits.add(new Hit.Circle(at[0], at[1], 2.2f, 0, 3.5f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        int next = 0;
        while (next < pours - 1 && t > pourAt(next) + 16) next++;
        boolean doom = t >= pourAt(next) - lead() && t < pourAt(next) + 14;
        for (int i = 0; i < BEDS; i++) {
            float[] at = bed(i, t);
            float down = collapse(i, t);
            float shake = doom && doomed[next] == i ? sin(t * 2.2) * 0.09f : 0;
            float sink = -4 * (1 - rise);
            put(f, roofs[i], at[0] + shake, sink - 2.8f * down, at[1]);
            put(f, frames[i], at[0] + shake, sink, at[1]).scale(1, Math.max(0.06f, 1 - 0.94f * down), 1);
            if (doom && doomed[next] == i && t % 4 == 0) f.particle("DUST_PLUME", at[0], 3.4f, at[1], 8, 1.2f);
            if (down == 1 && collapse(i, t - 1) < 1) {
                f.sound("entity.zombie.break_wooden_door", at[0], 1, at[1], 3, 0.6f);
                f.particle("CLOUD", at[0], 0.3f, at[1], 30, 1.4f);
            }
        }
        put(f, clouds, 0, 8 * (1 - rise), 0).rotY(t * 0.01);

        for (int i = 0; i < pours; i++) {
            if (t == pourAt(i) - 14) {
                for (int d = 0; d < drops.length; d++) {
                    float r = (float) Math.sqrt((d + 0.5f) / drops.length) * YARD;
                    float a = d * 2.4f + i;
                    fallen[d] = polar(a, r);
                }
                f.sound("item.trident.thunder", 0, 8, 0, 2, 1.6f);
            }
        }
        for (int d = 0; d < drops.length; d++) {
            Frame.State drop = f.bone(drops[d]);
            drop.hide();
            for (int i = 0; i < pours; i++) {
                int into = t - pourAt(i);
                if (into < -8 || into > 8) continue;
                float height = into < 0 ? -into * 1.6f : 0;
                // A tooth that would fall on a bed stops on its roof
                for (int b = 0; b < BEDS; b++) {
                    float[] at = bed(b, t);
                    if (Math.abs(fallen[d][0] - at[0]) < 2 && Math.abs(fallen[d][1] - at[1]) < 2) {
                        height = Math.max(height, 3.4f);
                    }
                }
                drop.visible = true;
                drop.at(fallen[d][0], height + (d % 4) * 0.15f, fallen[d][1]).rotY(d).rotZ((d % 5 - 2) * 0.12);
            }
        }
        for (int i = 0; i < pours; i++) {
            if (t == pourAt(i) - lead()) f.notice("Under a bed! Not the shaking one", 0xE8E0C8);
            if (t > pourAt(i) - lead() && t < pourAt(i) && t % 7 == 0) {
                f.sound("block.pointed_dripstone.drip_lava", 0, 6, 0, 3, 0.6f);
            }
            if (t == pourAt(i)) {
                f.sound("block.bone_block.break", 0, 1, 0, 3, 0.6f);
                f.sound("block.pointed_dripstone.land", 0, 1, 0, 3, 0.6f);
                f.particle("CRIT", 0, 0.4f, 0, 200, 5);
            }
        }
        if (t == 0) f.sound("ambient.crimson_forest.mood", 0, 4, 0, 3, 0.5f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int next = 0;
        while (next < pours - 1 && t > pourAt(next) + 2) next++;
        float[] best = null;
        double bestAway = Double.MAX_VALUE;
        for (int i = 0; i < BEDS; i++) {
            if (i == doomed[next]) continue;
            float[] at = bed(i, Math.max(t, pourAt(next)));
            double away = me.distanceXZ(at[0], at[1]);
            if (away < bestAway) {
                bestAway = away;
                best = at;
            }
        }
        return Coach.run(best[0], best[1], "Shelter under a steady bed");
    }
}
