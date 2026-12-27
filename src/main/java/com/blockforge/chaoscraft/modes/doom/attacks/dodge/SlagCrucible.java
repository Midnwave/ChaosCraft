package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A crane swings a crucible round the yard and pours a river of slag through where you stand. Each
 * river stays burning for a while, so the floor gets cut up: pick a side that leaves you room.
 */
public class SlagCrucible extends DoomZones {
    private static final float CRANE = 11;
    private static final float LENGTH = 19;
    private static final int PIECES = 12;

    private Bone mast, jib, pot, stream;
    private Bone[][] slag, crust;
    private float[][] starts;
    private float[] headings;

    @Override
    protected void build() {
        int pours = Math.round(stage.option("pours"));
        slag = new Bone[pours][PIECES];
        crust = new Bone[pours][PIECES];
        starts = new float[pours][];
        headings = new float[pours];
        for (int i = 0; i < pours; i++) {
            for (int p = 0; p < PIECES; p++) {
                slag[i][p] = bone();
                slag[i][p].add(Kit.block("magma_block", 0, 0, 0, 1.3f, 0.3f, 1.65f));
                slag[i][p].add(Kit.block("orange_stained_glass", 0, 0.18f, 0, 0.7f, 0.2f, 1.6f));
                crust[i][p] = bone();
                crust[i][p].add(Kit.block("blackstone", 0, 0, 0, 1.3f, 0.24f, 1.65f));
                crust[i][p].add(Kit.block("cracked_polished_blackstone_bricks", 0.2f, 0.08f, 0.1f, 0.7f, 0.2f, 0.9f).rotY(0.5));
            }
        }
        mast = bone();
        for (int i = 0; i < 4; i++) {
            mast.add(Kit.block("iron_block", 0, 1.2f + i * 2.3f, 0, 0.7f, 2.3f, 0.7f));
            mast.add(Kit.block("yellow_concrete", 0, 2.35f + i * 2.3f, 0, 0.95f, 0.25f, 0.95f));
        }
        mast.add(Kit.block("polished_blackstone_bricks", 0, 0.4f, 0, 2.2f, 0.8f, 2.2f));
        jib = bone();
        jib.add(Kit.block("yellow_concrete", 0, 0, 0.6f, 0.45f, 0.45f, 4.6f));
        jib.add(Kit.block("iron_block", 0, -0.4f, 0.6f, 0.2f, 0.2f, 4.4f));
        jib.add(Kit.block("netherite_block", 0, -0.2f, -2.1f, 1.3f, 1, 1));
        jib.add(Kit.block("iron_chain[axis=y]", 0, -1.3f, 2.7f, 0.6f, 2.2f, 0.6f));
        pot = bone();
        pot.add(Kit.block("netherite_block", 0, -0.7f, 0, 2.2f, 0.35f, 2.2f));
        for (float side : new float[]{-1, 1}) {
            pot.add(Kit.block("iron_block", side * 1.05f, 0, 0, 0.3f, 1.5f, 2.4f));
            pot.add(Kit.block("iron_block", 0, 0, side * 1.05f, 2.4f, 1.5f, 0.3f));
        }
        pot.add(Kit.block("magma_block", 0, 0.45f, 0, 1.9f, 0.3f, 1.9f).glow(0xFF6600));
        stream = bone();
        stream.add(Kit.block("orange_stained_glass", 0, -2.6f, 0, 0.7f, 5.2f, 0.7f));
        stream.add(Kit.block("shroomlight", 0, -2.6f, 0, 0.3f, 5.2f, 0.3f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9);
    }

    private int locks(int i) {
        return Math.max(1, stage.warn() - 14) + i * ticks(36);
    }

    private int pours(int i) {
        return locks(i) + Math.max(20, ticks(20));
    }

    private int cools(int i) {
        return pours(i) + ticks(stage.option("burn-ticks"));
    }

    private float pace() {
        return 1.15f * stage.speed();
    }

    @Override
    public int duration() {
        return cools(starts.length - 1) + 10;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < starts.length; i++) {
            if (starts[i] == null || t < pours(i) || t >= cools(i)) continue;
            float front = Math.min(LENGTH, (t - pours(i) + 1) * pace());
            hits.add(Kit.lane(starts[i][0], starts[i][1], headings[i], 0, front, 1.3f * stage.size(), 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0xFF7700;
    }

    @Override
    protected void draw(int t, Frame f) {
        int now = 0;
        while (now < starts.length - 1 && t >= locks(now + 1)) now++;
        if (t == locks(now)) {
            double a = now == 0 ? Math.PI * 0.75 + stage.random.nextDouble() * Math.PI * 0.5
                    : Kit.angle(starts[now - 1][0], starts[now - 1][1]) + 1.5 + stage.random.nextDouble() * 3.2;
            starts[now] = new float[]{sin(a) * CRANE, cos(a) * CRANE};
            float[] aim = Kit.within(stage.target.pos.x, stage.target.pos.z, 0, 0, 8.6f);
            headings[now] = Kit.angle(aim[0] - starts[now][0], aim[1] - starts[now][1]);
            replan();
            sound(f, "block.chain.place", starts[now][0], starts[now][1], 3f, 0.5f);
            sound(f, "block.piston.extend", starts[now][0], starts[now][1], 2f, 0.5f);
        }
        float rise = smooth(t / 14f);
        if (starts[now] == null) {
            f.bone(mast).hide();
            f.bone(jib).hide();
            f.bone(pot).hide();
            f.bone(stream).hide();
        } else {
            float h = headings[now];
            float back = 2.8f;
            float x = starts[now][0] - sin(h) * back, z = starts[now][1] - cos(h) * back;
            put(f, mast, x, -10 * (1 - rise), z);
            put(f, jib, x, 9.6f - 10 * (1 - rise), z).rotY(h);
            float tip = smooth((t - locks(now) - 6) / 8f) * (1 - smooth((t - pours(now) - 18) / 8f));
            put(f, pot, starts[now][0], 6.2f - 10 * (1 - rise), starts[now][1]).rotY(h).rotX(tip * 1.2);
            Frame.State flow = put(f, stream, starts[now][0] + sin(h) * 0.9f, 5.6f, starts[now][1] + cos(h) * 0.9f);
            if (t < pours(now) || t > pours(now) + ticks(18)) flow.hide();
        }
        for (int i = 0; i < starts.length; i++) {
            float front = starts[i] == null ? 0 : Math.min(LENGTH, (t - pours(i) + 1) * pace());
            for (int p = 0; p < PIECES; p++) {
                float d = (p + 0.5f) * LENGTH / PIECES;
                boolean laid = starts[i] != null && t >= pours(i) && d - 0.8f <= front;
                boolean hot = laid && t < cools(i);
                boolean cooled = laid && !hot && t < cools(i) + 20;
                float x = laid ? starts[i][0] + sin(headings[i]) * d : 0;
                float z = laid ? starts[i][1] + cos(headings[i]) * d : 0;
                Frame.State live = put(f, slag[i][p], x, 0.17f, z);
                Frame.State cold = put(f, crust[i][p], x, 0.14f - Math.max(0, t - cools(i) - 8) * 0.03f, z);
                if (hot) live.rotY(headings[i]);
                else live.hide();
                if (cooled) cold.rotY(headings[i]);
                else cold.hide();
                if (hot && t % 12 == p % 12) burst(f, "LAVA", x, 0.4f, z, 1, 0.5f);
            }
            if (starts[i] != null && t == pours(i)) {
                sound(f, "item.bucket.empty_lava", starts[i][0], starts[i][1], 3f, 0.5f);
                sound(f, "block.lava.pop", stage.target.pos.x, stage.target.pos.z, 3f, 0.6f);
            }
            if (starts[i] != null && t == cools(i)) {
                sound(f, "block.lava.extinguish", stage.target.pos.x, stage.target.pos.z, 1.5f, 0.6f);
            }
        }
    }
}
