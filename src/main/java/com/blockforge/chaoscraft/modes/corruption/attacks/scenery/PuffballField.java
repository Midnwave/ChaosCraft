package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Blight;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Nimble;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

import java.util.ArrayDeque;
import java.util.Arrays;

/**
 * A field of rot puffballs. One swells up under your feet and bursts, and the burst sets off its
 * neighbours, and theirs. Read which way the chain is running and get behind it.
 */
public class PuffballField extends Blight {
    private final Nimble nimble = new Nimble(48);
    private Bone[] puffs;
    private Bone litter;
    private float[][] spot;
    private int[] bursts;
    private int count, rounds, chain, round, starts, longest;
    private float blast, link;

    @Override
    protected void build() {
        count = Math.round(stage.option("puffballs"));
        rounds = Math.round(stage.option("chains"));
        chain = Math.max(5, ticks(stage.option("spread-ticks")));
        // A fuller field has smaller bursts that reach less far, so there is always somewhere to be
        float crowd = (float) Math.sqrt(16f / count);
        blast = 2.3f * Math.min(1.25f, stage.size()) * Math.min(1, crowd);
        link = 5.6f * crowd;
        spot = new float[count + 1][2];
        bursts = new int[count + 1];
        Arrays.fill(bursts, -1000);
        starts = stage.warn();
        float turn = stage.random.nextFloat() * 6.283f;
        // Spread evenly, on a spiral with a little jitter
        for (int i = 1; i <= count; i++) {
            float r = 9.2f * (float) Math.sqrt((i - 0.4f) / count);
            float a = turn + i * 2.39996f;
            spot[i][0] = sin(a) * r + stage.random.nextFloat() - 0.5f;
            spot[i][1] = cos(a) * r + stage.random.nextFloat() - 0.5f;
        }
        for (int i = 1; i <= count; i++) longest = Math.max(longest, deepest(depths(i)));
        puffs = new Bone[count + 1];
        for (int i = 0; i <= count; i++) {
            puffs[i] = bone();
            Rot.orb(puffs[i], i % 3 == 0 ? "brown_mushroom_block" : "mushroom_stem", 0, 0.55f, 0, 0.6f);
            puffs[i].add(Rot.box("warped_wart_block", 0.15f, 1.1f, -0.1f, 0.4f, 0.14f, 0.4f).rotY(i));
            puffs[i].add(Rot.box("sculk", 0, 0.08f, 0, 1.3f, 0.14f, 1.3f).rotY(i * 0.7));
        }
        litter = bone();
        for (int i = 0; i < 20; i++) {
            double a = i * 2.1;
            float r = 2 + (i % 9);
            litter.add(Rot.box(i % 2 == 0 ? "warped_roots" : "brown_mushroom", sin(a) * r, 0.35f, cos(a) * r, 0.7f, 0.7f, 0.7f));
        }
        for (int i = 0; i < 7; i++) {
            double a = i * 0.9;
            float x = sin(a) * 12.5f, z = cos(a) * 12.5f;
            litter.add(Rot.box("mushroom_stem", x, 1.8f, z, 0.8f, 3.6f, 0.8f));
            litter.add(Rot.box(i % 2 == 0 ? "brown_mushroom_block" : "warped_wart_block", x, 3.8f, z, 3.2f, 0.8f, 3.2f).rotY(i));
        }
        yard(Fence.circle(0, 0, 10));
    }

    /** Grows one under your feet and works out which burst when. */
    private int ignite(int t) {
        spot[0][0] = stage.target.pos.x;
        spot[0][1] = stage.target.pos.z;
        int[] depth = depths(0);
        for (int i = 0; i <= count; i++) {
            if (depth[i] < 0) {
                bursts[i] = -1000;
                continue;
            }
            bursts[i] = t + notice() + depth[i] * chain;
            plan(bursts[i], 3, new Hit.Circle(spot[i][0], spot[i][1], blast, 0, 2.6f));
        }
        return notice() + deepest(depth) * chain + tail();
    }

    /** How many steps of the chain each puffball is from the one that starts it; -1 if it never goes. */
    private int[] depths(int start) {
        int[] depth = new int[count + 1];
        Arrays.fill(depth, -1);
        depth[start] = 0;
        // The first one always reaches its nearest neighbour
        float near = Float.MAX_VALUE;
        for (int i = 1; i <= count; i++) {
            if (i != start) near = (float) Math.min(near, Math.hypot(spot[i][0] - spot[start][0], spot[i][1] - spot[start][1]));
        }
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty()) {
            int from = queue.poll();
            float reach = from == start ? Math.max(link, near + 0.1f) : link;
            for (int i = 1; i <= count; i++) {
                if (depth[i] >= 0 || Math.hypot(spot[i][0] - spot[from][0], spot[i][1] - spot[from][1]) > reach) continue;
                depth[i] = depth[from] + 1;
                queue.add(i);
            }
        }
        return depth;
    }

    private static int deepest(int[] depth) {
        int most = 0;
        for (int d : depth) most = Math.max(most, d);
        return most;
    }

    private int tail() {
        return Math.max(20, ticks(26));
    }

    @Override
    public int duration() {
        // The longest a chain could run, so the length is known from the start
        return stage.warn() + rounds * (notice() + (longest + 2) * chain + tail()) + 20;
    }

    @Override
    protected void paint(int t, Frame f) {
        if (t == starts && round < rounds) {
            starts = t + ignite(t);
            round++;
            f.sound("block.fungus.place", spot[0][0], 0, spot[0][1], 4f, 0.5f);
        }
        float rise = smooth(t / 20f);
        Rot.pose(f, litter).at(0, -6 * (1 - rise), 0);
        for (int i = 0; i <= count; i++) {
            int until = bursts[i] - t;
            float scale = i == 0 ? 0 : 1 + 0.05f * sin(t * 0.14 + i);
            if (bursts[i] > -1000) {
                if (until > 0 && until <= notice()) {
                    float p = 1 - until / (float) notice();
                    scale = (i == 0 ? smooth(p * 3) : 1) * (1 + p * p * 0.9f) + (p > 0.6f ? 0.08f * sin(t * 2.2) : 0);
                } else if (until <= 0) {
                    scale = i == 0 ? Math.max(0, 0.3f + until / 30f) : 0.25f + 0.75f * smooth((-until - 6) / 24f);
                }
            }
            if (scale < 0.03f) {
                f.bone(puffs[i]).hide();
                continue;
            }
            Rot.pose(f, puffs[i]).at(spot[i][0], -2 * (1 - rise), spot[i][1]).scale(scale);
            if (until > 0 && until <= 20 && t % 4 == 0) {
                Rot.ringDust(f, until <= 8 ? Rot.BLOOD : Rot.AMBER, spot[i][0], spot[i][1], blast, 0.15f, 14);
            }
            // A cap is blown off each one as it goes
            if (bursts[i] > -1000 && until <= 0 && until > -14) {
                f.prop("cap" + i, "item:brown_mushroom", spot[i][0] - until * 0.08f * sin(i), 0.8f + 2.6f * sin(-until / 14f * Math.PI),
                        spot[i][1] - until * 0.08f * cos(i), t * 30, 1.7f);
            }
            if (until == 0) {
                f.particle("WARPED_SPORE", spot[i][0], 1, spot[i][1], 14, blast * 0.6f);
                f.particle("POOF", spot[i][0], 0.8f, spot[i][1], 5, blast * 0.4f);
                f.particle("EXPLOSION", spot[i][0], 0.6f, spot[i][1], 1, 0.2f);
                f.sound("entity.generic.explode", spot[i][0], 0, spot[i][1], 1f, 1.5f);
                f.sound("block.fungus.break", spot[i][0], 0, spot[i][1], 3f, 0.6f);
            }
        }
        if (t % 8 == 0) f.particle("SPORE_BLOSSOM_AIR", 0, 2, 0, 60, 8f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return nimble.advise(t, me, this::at, fence(t), Coach.NONE);
    }
}
