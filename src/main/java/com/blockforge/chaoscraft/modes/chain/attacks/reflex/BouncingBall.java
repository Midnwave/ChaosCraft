package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A prisoner's ball the size of a cart bounds along a narrow passage, each leap landing where you are.
 * Backing off only runs you into the end wall: sooner or later you must dart underneath it.
 */
public class BouncingBall extends Reflex {
    private static final float HALF = 1.3f, END = 7;

    private int arc;
    private int[] takeoff;
    private float[][] at;
    private float radius;
    private Bone ball, anchor, walls;
    private Bone[] chain;

    @Override
    protected void build() {
        int bounces = Math.round(stage.option("bounces"));
        arc = beat(stage.option("arc-ticks"), 19);
        radius = 1.5f * clampSize(0.85f, 1.15f);
        takeoff = new int[bounces];
        at = new float[bounces][];
        for (int i = 0; i < bounces; i++) takeoff[i] = stage.warn() - 8 + i * arc;
        ball = bone();
        Gear.spikedBall(ball, 1.35f * clampSize(0.85f, 1.15f));
        anchor = bone();
        Gear.post(anchor, "iron_block", 0, END + 3.5f, 1.6f, 0.6f);
        walls = bone();
        for (int s = -1; s <= 1; s += 2) {
            Gear.bars(walls, s * (HALF + 0.7f), -END - 0.5f, s * (HALF + 0.7f), END + 0.5f, 2.2f, 1.0f);
        }
        Gear.bars(walls, -HALF - 0.7f, -END - 0.5f, HALF + 0.7f, -END - 0.5f, 2.2f, 0.6f);
        chain = rope(14, 0.45f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, END);
    }

    @Override
    public int duration() {
        return takeoff[takeoff.length - 1] + arc + 18;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < takeoff.length; i++) {
            int land = takeoff[i] + arc;
            if (at[i] != null && t >= land && t < land + 3) {
                hits.add(new Hit.Circle(at[i][0], at[i][1], radius, 0, 2.6f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        float rise = smooth(t / 12f);
        put(f, anchor, 0, -2 * (1 - rise), 0);
        put(f, walls, 0, -2.4f * (1 - rise), 0);
        for (int i = 0; i < takeoff.length; i++) {
            if (t == takeoff[i]) {
                float[] to = ahead(arc);
                at[i] = new float[]{Math.max(-0.7f, Math.min(0.7f, to[0])), Math.max(-6.2f, Math.min(6.2f, to[1]))};
                replan();
            }
            if (at[i] != null && t == takeoff[i] + arc) {
                f.sound("item.mace.smash_ground", at[i][0], 0.4f, at[i][1], 3f, 0.6f);
                f.sound("block.anvil.land", at[i][0], 0.4f, at[i][1], 1.6f, 0.5f);
                f.particle("DUST_PLUME", at[i][0], 0.2f, at[i][1], 25, radius);
                f.particle("CRIT", at[i][0], 0.3f, at[i][1], 20, 1f);
            }
        }
        int i = -1;
        while (i < takeoff.length - 1 && t >= takeoff[i + 1]) i++;
        float x = 0, z = END + 2, y = 1.2f;
        if (i >= 0) {
            float fx = i == 0 ? 0 : at[i - 1][0], fz = i == 0 ? END + 2 : at[i - 1][1];
            float u = clamp01((t - takeoff[i]) / (float) arc);
            x = lerp(fx, at[i][0], u);
            z = lerp(fz, at[i][1], u);
            y = 1.2f + 4.2f * 4 * u * (1 - u);
            if (t < takeoff[i] + arc) {
                mark(f, t, new Hit.Circle(at[i][0], at[i][1], radius, 0, 2.6f), 0xFF3020);
                if (t % 3 == 0) f.dust(0x111111, at[i][0], 0.15f, at[i][1], 8, radius * 0.5f * u, 1.5f);
            }
        }
        // It drops in from above as the attack arrives
        put(f, ball, x, y + 6 * Math.max(0, 1 - t / 10f), z).rotX(-t * 0.18).rotZ(t * 0.05);
        stretch(f, chain, 0, 1.4f, END + 3.5f, x, y, z + 1.0f);
        if (t % 7 == 0) f.sound("block.chain.step", x, y, z, 1.6f, 0.6f);
        if (t == stage.warn() - 8) f.notice("Get out from under it: forward is safe too", 0xFFB030);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
