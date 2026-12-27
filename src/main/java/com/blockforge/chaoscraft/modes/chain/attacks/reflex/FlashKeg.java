package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Powder kegs swing down on chains with their fuses lit. Get clear of the blast, and as it goes off have your
 * back to it, or the flash gets you however far you ran.
 */
public class FlashKeg extends Reflex {
    private static final int DROP = 8;

    private int fuse;
    private int[] land;
    private float[][] at;
    private float blast;
    private Bone keg, spark;
    private Bone[] chain;

    @Override
    protected void build() {
        int kegs = Math.round(stage.option("kegs"));
        fuse = beat(stage.option("fuse-ticks"), 26);
        blast = 3.0f * clampSize(0.85f, 1.2f);
        land = new int[kegs];
        at = new float[kegs][];
        for (int i = 0; i < kegs; i++) land[i] = stage.warn() + DROP + i * (DROP + fuse + 10);
        keg = bone();
        Gear.box(keg, "barrel", 0, 0.8f, 0, 1.3f, 1.6f, 1.3f);
        Gear.box(keg, "barrel", 0, 0.8f, 0, 1.3f, 1.55f, 1.3f).rotY(Math.PI / 4);
        for (float y : new float[]{0.3f, 1.3f}) {
            Gear.box(keg, "iron_block", 0, y, 0, 1.45f, 0.14f, 1.45f);
            Gear.box(keg, "iron_block", 0, y, 0, 1.45f, 0.13f, 1.45f).rotY(Math.PI / 4);
        }
        Gear.box(keg, "red_concrete", 0, 0.8f, 0, 1.52f, 0.34f, 0.4f);
        Gear.box(keg, "red_concrete", 0, 0.8f, 0, 0.4f, 0.34f, 1.52f);
        Gear.box(keg, "black_wool", 0, 1.75f, 0, 0.1f, 0.35f, 0.1f);
        spark = bone();
        Gear.box(spark, "shroomlight", 0, 0, 0, 0.28f, 0.28f, 0.28f).glow(0xFFEE60);
        chain = rope(8, 0.4f);
    }

    @Override
    public int duration() {
        return land[land.length - 1] + fuse + 14;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < land.length; i++) {
            int bang = land[i] + fuse;
            if (at[i] != null && t >= bang && t < bang + 2) {
                hits.add(new Hit.Circle(at[i][0], at[i][1], blast, 0, 3));
                hits.add(new Hit.Stare(at[i][0], at[i][1], at[i][0], at[i][1], 18));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        for (int i = 0; i < land.length; i++) {
            int bang = land[i] + fuse;
            if (t == land[i] - DROP) {
                at[i] = ahead(DROP + fuse);
                replan();
                f.sound("block.chain.fall", at[i][0], 5, at[i][1], 3f, 0.7f);
            }
            if (at[i] == null || t < land[i] - DROP || t >= bang + 6) continue;
            float x = at[i][0], z = at[i][1];
            float u = clamp01((t - land[i] + DROP) / (float) DROP);
            float y = 7 * (1 - u * u);
            if (t < bang) {
                float burn = clamp01((t - land[i]) / (float) fuse);
                put(f, keg, x, y, z).rotY(i).scale(1 + 0.12f * burn * Math.abs(sin(t * burn * 1.4)));
                put(f, spark, x, y + 2.0f - 0.3f * burn, z).rotY(t * 0.7);
                stretch(f, chain, x, y + 1.8f, z, x, y + 8, z);
                if (t % 2 == 0) f.particle("SMALL_FLAME", x, y + 2.05f, z, 3, 0.08f);
                mark(f, t, new Hit.Circle(x, z, blast, 0, 3), 0xFF3020);
                int left = bang - t;
                if (left % (left > 14 ? 7 : 3) == 0) f.sound("block.note_block.pling", x, 1, z, 2f, left > 14 ? 1f : 1.8f);
                if (left == 14) f.notice("Turn your back on it!", 0xFFFFA0);
            }
            if (t == bang) {
                f.sound("entity.generic.explode", x, 1, z, 3f, 0.9f);
                f.sound("entity.firework_rocket.large_blast", x, 1, z, 3f, 1.4f);
                f.particle("EXPLOSION_EMITTER", x, 1, z, 1, 0);
                f.particle("END_ROD", x, 1.5f, z, 80, 0.6f);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 20;
    }
}
