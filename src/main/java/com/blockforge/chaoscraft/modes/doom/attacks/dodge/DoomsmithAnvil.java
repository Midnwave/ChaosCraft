package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A war forge's hammer comes down on your head, then molten spokes burst from where it hit. Step out
 * from under it and stand between two spokes, again and again as it swings faster.
 */
public class DoomsmithAnvil extends DoomZones {
    private static final float YARD = 8.5f;
    private static final float REACH = 10;

    private Bone hammer;
    private Bone[] spokes;
    private float[][] aims;
    private float[] turn;
    private int[] impacts;

    @Override
    protected void build() {
        int strikes = Math.round(stage.option("strikes"));
        aims = new float[strikes][];
        turn = new float[strikes];
        impacts = new int[strikes];
        int at = stage.warn() + 4;
        for (int i = 0; i < strikes; i++) {
            impacts[i] = at;
            at += ticks(i < strikes / 2 ? 46 : 38);
            turn[i] = (float) (stage.random.nextDouble() * Kit.TAU);
        }
        float r = radius();
        hammer = bone();
        for (int k = 0; k < 2; k++) {
            float side = r * 1.55f;
            hammer.add(Kit.block("netherite_block", 0, 0, 0, side, 1.7f, side).rotY(k * Math.PI / 4));
            hammer.add(Kit.block("iron_block", 0, 0.45f, 0, side + 0.2f, 0.35f, side + 0.2f).rotY(k * Math.PI / 4));
            hammer.add(Kit.block("magma_block", 0, -0.87f, 0, side - 0.3f, 0.12f, side - 0.3f).rotY(k * Math.PI / 4));
        }
        hammer.add(Kit.block("chiseled_polished_blackstone", 0, 1.1f, 0, 1.6f, 0.5f, 1.6f));
        hammer.add(Kit.block("polished_basalt", 0, 4.6f, 0, 0.7f, 6.6f, 0.7f));
        for (int i = 0; i < 4; i++) hammer.add(Kit.block("iron_block", 0, 2.4f + i * 1.5f, 0, 0.95f, 0.22f, 0.95f));
        hammer.add(Kit.block("gilded_blackstone", 0, 8.2f, 0, 1.1f, 0.8f, 1.1f).glow(0xFF8800));

        int count = Math.round(stage.option("spokes"));
        spokes = new Bone[count];
        for (int k = 0; k < count; k++) {
            Bone spoke = bone();
            spoke.add(Kit.block("magma_block", 0, 0, 5.8f, 0.75f, 0.45f, 8.4f));
            for (int i = 0; i < 4; i++) {
                spoke.add(Kit.block("orange_stained_glass", 0, 0.6f, 2.4f + i * 2.2f, 0.55f, 1.1f, 0.55f).rotY(Math.PI / 4));
                spoke.add(Kit.block("shroomlight", 0, 0.25f, 3.4f + i * 2.1f, 0.4f, 0.4f, 0.4f));
            }
            spokes[k] = spoke;
        }
        rail(fence(0));
    }

    private float radius() {
        return stage.option("radius") * stage.size();
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return impacts[impacts.length - 1] + ticks(14) + 18;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < impacts.length; i++) {
            if (aims[i] == null) continue;
            float x = aims[i][0], z = aims[i][1];
            if (t >= impacts[i] && t < impacts[i] + 3) hits.add(new Hit.Circle(x, z, radius(), 0, 3));
            int after = t - impacts[i] - ticks(14);
            if (after >= 0 && after < 6) {
                for (int k = 0; k < spokes.length; k++) {
                    hits.add(Kit.lane(x, z, turn[i] + Kit.TAU * k / spokes.length, 1.6f, REACH, 0.9f, 0, 2));
                }
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        for (int i = 0; i < impacts.length; i++) {
            if (t == Math.max(1, impacts[i] - 22)) {
                float x = stage.target.pos.x + stage.target.velocity.x * 6;
                float z = stage.target.pos.z + stage.target.velocity.z * 6;
                aims[i] = Kit.within(x, z, 0, 0, YARD - 0.4f);
                replan();
                sound(f, "block.anvil.use", aims[i][0], aims[i][1], 2f, 0.5f);
            }
        }
        int now = 0;
        while (now < impacts.length - 1 && t >= impacts[now] + ticks(14) + 6) now++;

        int impact = impacts[now];
        float x = stage.target.pos.x, z = stage.target.pos.z, y = 9, tilt = 0;
        if (aims[now] != null) {
            x = aims[now][0];
            z = aims[now][1];
            int drop = impact - t;
            if (drop > 4) {
                float wind = clamp01((22 - drop) / 16f);
                y = 9 + 2 * wind;
                tilt = -0.55f * wind;
            } else if (drop >= 0) {
                float fall = 1 - drop / 4f;
                y = lerp(11, 0.9f, fall * fall);
                tilt = -0.55f * (1 - fall);
            } else {
                y = t - impact < 8 ? 0.9f : 0.9f + 9 * smooth((t - impact - 8) / 10f);
            }
        }
        put(f, hammer, x, y, z).rotX(tilt);
        if (t == impact) {
            sound(f, "item.mace.smash_ground_heavy", x, z, 3f, 0.5f);
            sound(f, "block.anvil.land", x, z, 3f, 0.6f);
            burst(f, "EXPLOSION", x, 0.4f, z, 5, radius() * 0.5f);
            burst(f, "LAVA", x, 0.6f, z, 30, radius() * 0.6f);
        }

        int after = t - impact;
        boolean cracked = aims[now] != null && after >= 1 && after < ticks(14) + 6;
        boolean live = cracked && after >= ticks(14);
        for (int k = 0; k < spokes.length; k++) {
            Frame.State state = put(f, spokes[k], x, live ? 0.25f : 0.02f, z).rotY(turn[now] + Kit.TAU * k / spokes.length);
            if (!cracked) state.hide();
            else if (!live) state.scale(0.3f, 0.12f, clamp01(after / (float) ticks(12)));
            else state.scale(1, 1, 1);
        }
        if (aims[now] != null && after == ticks(14)) {
            sound(f, "item.firecharge.use", x, z, 3f, 0.6f);
            sound(f, "entity.blaze.shoot", x, z, 3f, 0.5f);
            for (int k = 0; k < spokes.length; k++) {
                double a = turn[now] + Kit.TAU * k / spokes.length;
                burst(f, "FLAME", x + sin(a) * 4, 0.6f, z + cos(a) * 4, 10, 0.6f);
            }
        }
    }
}
