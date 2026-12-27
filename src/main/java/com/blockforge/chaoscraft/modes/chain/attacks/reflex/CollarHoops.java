package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Iron collars of every size fall so that their rims come down on you. Only the rim bites: a short step in
 * or out is enough, but the next one is already on its way and crosses the first.
 */
public class CollarHoops extends Reflex {
    private static final int SEGMENTS = 18;
    private static final float[] SIZES = {1.2f, 2.0f, 2.8f};

    private int fall;
    private int[] land;
    private float[] radius, angle;
    private float[][] at;
    private Bone[][] hoops;

    @Override
    protected void build() {
        int count = Math.round(stage.option("hoops"));
        fall = beat(stage.option("fall-ticks"), 17);
        int interval = beat(14, 11);
        land = new int[count];
        radius = new float[count];
        angle = new float[count];
        at = new float[count][];
        float size = clampSize(0.85f, 1.2f);
        for (int i = 0; i < count; i++) {
            land[i] = stage.warn() + fall + i * interval;
            radius[i] = SIZES[stage.random.nextInt(SIZES.length)] * size;
            angle[i] = (float) (stage.random.nextDouble() * Math.PI * 2);
        }
        hoops = new Bone[Math.min(count, (fall + 6) / interval + 2)][SEGMENTS];
        for (Bone[] hoop : hoops) {
            for (int i = 0; i < SEGMENTS; i++) {
                hoop[i] = bone();
                Gear.box(hoop[i], "iron_block", 0, 0, 0, 0.36f, 0.3f, 1);
                if (i % 3 == 0) {
                    Gear.box(hoop[i], "netherite_block", 0, -0.3f, 0, 0.2f, 0.4f, 0.2f);
                }
            }
        }
    }

    @Override
    public int duration() {
        return land[land.length - 1] + 14;
    }

    private Hit rim(int i) {
        return new Hit.Ring(at[i][0], at[i][1], radius[i], 0.5f, 0, 2.5f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < land.length; i++) {
            if (at[i] != null && t >= land[i] && t < land[i] + 2) hits.add(rim(i));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        for (int i = 0; i < land.length; i++) {
            if (t == land[i] - fall) {
                float[] to = ahead(fall + 1);
                at[i] = new float[]{to[0] + sin(angle[i]) * radius[i], to[1] + cos(angle[i]) * radius[i]};
                replan();
                f.sound("item.armor.equip_chain", at[i][0], 6, at[i][1], 3f, 0.6f + radius[i] * 0.15f);
            }
            if (at[i] == null || t < land[i] - fall || t >= land[i] + 6) continue;
            float u = clamp01((t - land[i] + fall) / (float) fall);
            float y = 0.2f + 8 * (1 - u * u);
            float sink = smooth((t - land[i] - 3) / 3f);
            float length = (float) (2 * Math.PI * radius[i] / SEGMENTS) * 1.06f;
            Bone[] hoop = hoops[i % hoops.length];
            for (int k = 0; k < SEGMENTS; k++) {
                double a = Math.PI * 2 * k / SEGMENTS;
                put(f, hoop[k], at[i][0] + cos(a) * radius[i], y - sink * 0.6f, at[i][1] + sin(a) * radius[i])
                        .rotY(-a).scale(1, 1, length);
            }
            if (t < land[i]) mark(f, t, rim(i), 0xFF3020);
            if (t == land[i]) {
                f.sound("block.anvil.land", at[i][0], 0.3f, at[i][1], 2.2f, 1.1f);
                f.sound("item.shield.block", at[i][0], 0.3f, at[i][1], 2f, 0.6f);
                for (int k = 0; k < 8; k++) {
                    double a = Math.PI * 2 * k / 8;
                    f.particle("CRIT", at[i][0] + cos(a) * radius[i], 0.3f, at[i][1] + sin(a) * radius[i], 4, 0.2f);
                }
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 8;
    }
}
