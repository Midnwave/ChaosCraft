package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Burning boulders come skipping across the yard in a row. Watch where they bounce: each one only
 * lands every few steps, and the rows are staggered, so stand where they sail over your head.
 */
public class BouncingCinders extends DoomZones {
    private static final float YARD = 9;
    private static final float SPAN = 4;
    private static final float START = -15;
    private static final int HOPS = 8;

    private Bone[][] boulders, shadows;
    private float[][] aims;
    private float[] headings;
    private float[] shift;
    private int lanes;

    @Override
    protected void build() {
        int waves = Math.round(stage.option("waves"));
        lanes = Math.round(stage.option("boulders-per-row"));
        aims = new float[waves][];
        headings = new float[waves];
        shift = new float[waves];
        boulders = new Bone[waves][lanes];
        shadows = new Bone[waves][lanes];
        float s = stage.size();
        for (int w = 0; w < waves; w++) {
            shift[w] = stage.random.nextFloat() * 2 - 1;
            for (int j = 0; j < lanes; j++) {
                Bone boulder = bone();
                Kit.ball(boulder, "netherrack", 0.9f * s, 0);
                boulder.add(Kit.block("magma_block", 0, 0, 0, 1.45f * s, 1.45f * s, 1.45f * s).rotY(0.78).rotZ(0.5));
                boulder.add(Kit.block("blackstone", 0, 0, 0, 1.45f * s, 1.45f * s, 1.45f * s).rotX(0.78).rotY(0.3));
                for (int i = 0; i < 4; i++) {
                    boulder.add(Kit.block("orange_stained_glass", 0, 0.9f * s + i * 0.1f, -0.2f * i, 0.5f - i * 0.1f, 0.5f, 0.5f));
                }
                boulders[w][j] = boulder;
                Bone shadow = bone();
                shadow.add(Kit.block("black_stained_glass", 0, 0.05f, 0, 1.7f * s, 0.06f, 1.7f * s));
                shadow.add(Kit.block("black_stained_glass", 0, 0.055f, 0, 1.7f * s, 0.06f, 1.7f * s).rotY(Math.PI / 4));
                shadows[w][j] = shadow;
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int hop() {
        return ticks(17);
    }

    private int starts(int w) {
        return Math.max(1, stage.warn() - 12) + w * ticks(72);
    }

    @Override
    public int duration() {
        return starts(headings.length - 1) + (HOPS + 1) * hop() + 12;
    }

    /** Where the boulder of one lane comes down for the nth time. */
    private float[] landing(int w, int j, int n) {
        float along = START + n * SPAN + (j % 2 == 0 ? 0 : SPAN / 2);
        float across = (j - (lanes - 1) / 2f) * 3 + shift[w];
        float s = sin(headings[w]), c = cos(headings[w]);
        return new float[]{aims[w][0] + s * along + c * across, aims[w][1] + c * along - s * across};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int w = 0; w < headings.length; w++) {
            if (aims[w] == null) continue;
            for (int j = 0; j < lanes; j++) {
                for (int n = 1; n <= HOPS; n++) {
                    int at = starts(w) + n * hop();
                    if (t < at || t >= at + 3) continue;
                    float[] spot = landing(w, j, n);
                    hits.add(new Hit.Circle(spot[0], spot[1], 1.5f * stage.size(), 0, 2.4f));
                }
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0xFF6600;
    }

    @Override
    protected void draw(int t, Frame f) {
        for (int w = 0; w < headings.length; w++) {
            if (t == starts(w)) {
                aims[w] = Kit.within(stage.target.pos.x, stage.target.pos.z, 0, 0, 7);
                double base = w == 0 ? 0 : headings[w - 1];
                headings[w] = (float) (w == 0 ? stage.random.nextInt(4) * Math.PI / 2
                        : base + (1 + stage.random.nextInt(3)) * Math.PI / 2);
                replan();
                float[] from = landing(w, lanes / 2, 0);
                sound(f, "entity.ghast.shoot", from[0], from[1], 3f, 0.5f);
                sound(f, "item.goat_horn.sound_1", stage.target.pos.x, stage.target.pos.z, 1f, 1.4f);
            }
            for (int j = 0; j < lanes; j++) {
                Frame.State rock = put(f, boulders[w][j], 0, 0, 0);
                Frame.State shadow = put(f, shadows[w][j], 0, 0, 0);
                float hops = (t - starts(w)) / (float) hop();
                if (aims[w] == null || hops < 0 || hops > HOPS + 0.6f) {
                    rock.hide();
                    shadow.hide();
                    continue;
                }
                int n = (int) hops;
                float u = hops - n;
                float[] a = landing(w, j, n), b = landing(w, j, n + 1);
                float x = lerp(a[0], b[0], u), z = lerp(a[1], b[1], u);
                float y = 0.85f * stage.size() + 4 * u * (1 - u) * 4.2f;
                rock.pos.set(x, ground + y, z);
                rock.rotY(headings[w]).rotX((t - starts(w)) * 0.28);
                // The shadow waits at the next landing and grows as the boulder closes in
                shadow.pos.set(b[0], ground, b[1]);
                shadow.scale(0.35f + 0.65f * u);
                if (n >= HOPS) shadow.hide();
                if (u * hop() < 1 && n >= 1) {
                    sound(f, "block.netherrack.break", a[0], a[1], 2f, 0.5f);
                    if (j % 2 == 0) sound(f, "entity.generic.explode", a[0], a[1], 1f, 1.5f);
                    burst(f, "LAVA", a[0], 0.3f, a[1], 8, 0.8f);
                    burst(f, "LARGE_SMOKE", a[0], 0.3f, a[1], 6, 0.7f);
                }
                if (t % 3 == 0) burst(f, "FLAME", x, y + 0.6f, z, 3, 0.4f);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
