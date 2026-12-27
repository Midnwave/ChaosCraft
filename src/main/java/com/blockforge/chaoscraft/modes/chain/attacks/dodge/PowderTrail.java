package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Powder kegs stand about the yard on one long fuse. A spark runs along it and the kegs go up in that
 * order: follow the fuse with your eyes and stay where it has already been, or has not yet reached.
 * The second time round there are two sparks.
 */
public class PowderTrail extends ZoneScript {
    private static final int KEGS = 15;
    private static final int PAUSE = 46;

    private final float[][] at = new float[KEGS][];
    private final Bone[] kegs = new Bone[KEGS], scorch = new Bone[KEGS];
    private final List<int[][]> rounds = new ArrayList<>(); // round -> sparks -> keg order
    private final List<Bone[]> fuses = new ArrayList<>();
    private final Bone[] sparks = new Bone[2];
    private float blast;
    private int step, second;

    @Override
    protected void build() {
        float size = stage.size();
        blast = stage.option("blast-radius") * size;
        step = Math.max(8, Math.round(stage.option("spark-ticks") / stage.speed()));
        double turn = stage.random.nextDouble() * Math.PI * 2;
        boolean mirror = stage.random.nextBoolean();
        for (int i = 0; i < 10; i++) {
            double a = turn + (mirror ? -i : i) * Math.PI / 5;
            at[i] = new float[]{sin(a) * 7 * size, cos(a) * 7 * size};
        }
        for (int i = 0; i < 4; i++) {
            double a = turn + i * Math.PI / 2 + Math.PI / 4;
            at[10 + i] = new float[]{sin(a) * 3.4f * size, cos(a) * 3.4f * size};
        }
        at[14] = new float[]{0, 0};
        rounds.add(new int[][]{{0, 1, 2, 3, 11, 14, 13, 4, 5, 6, 7, 8, 12, 10, 9}});
        rounds.add(new int[][]{{5, 6, 7, 12, 14, 10, 1, 2}, {0, 9, 8, 13, 11, 4, 3}});

        for (int i = 0; i < KEGS; i++) {
            kegs[i] = bone();
            IronWorks.box(kegs[i], "barrel", 0, 0.65f, 0, 1.0f, 1.3f, 1.0f);
            IronWorks.box(kegs[i], "iron_block", 0, 0.3f, 0, 1.08f, 0.14f, 1.08f);
            IronWorks.box(kegs[i], "iron_block", 0, 1.0f, 0, 1.08f, 0.14f, 1.08f);
            IronWorks.box(kegs[i], "tnt", 0, 1.42f, 0, 0.45f, 0.3f, 0.45f);
            IronWorks.box(kegs[i], "iron_chain", 0.25f, 1.75f, 0, 0.3f, 0.45f, 0.3f);
            scorch[i] = bone();
            IronWorks.disc(scorch[i], "black_concrete", 1.3f, 0.04f, 0.04f);
        }
        for (int[][] round : rounds) {
            Bone[] lines = new Bone[round.length];
            for (int s = 0; s < round.length; s++) {
                lines[s] = bone();
                for (int k = 1; k < round[s].length; k++) {
                    float[] a = at[round[s][k - 1]];
                    float[] b = at[round[s][k]];
                    IronWorks.beam(lines[s], s == 0 ? "brown_wool" : "red_wool", a[0], 0.1f, a[1], b[0], 0.1f, b[1], 0.16f);
                }
            }
            fuses.add(lines);
        }
        for (int s = 0; s < 2; s++) {
            sparks[s] = bone();
            IronWorks.box(sparks[s], "shroomlight", 0, 0, 0, 0.45f, 0.45f, 0.45f).glow(0xFFB020);
            IronWorks.box(sparks[s], "shroomlight", 0, 0, 0, 0.45f, 0.45f, 0.45f).glow(0xFFB020).rotY(Math.PI / 4);
        }
        second = fireAt(0, KEGS - 1) + PAUSE;
        rail(fence(0));
    }

    /** The tick the k-th keg of a round's spark goes up. */
    private int fireAt(int round, int k) {
        int start = round == 0 ? stage.warn() + 8 : second;
        return start + k * (round == 0 ? step : step + 2);
    }

    @Override
    public Fence fence(int t) {
        // Close enough in that there is no standing between two kegs round the edge
        return Fence.circle(0, 0, 8.5f * stage.size());
    }

    @Override
    public int duration() {
        return fireAt(1, 7) + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int r = 0; r < 2; r++) {
            for (int[] order : rounds.get(r)) {
                for (int k = 0; k < order.length; k++) {
                    int fire = fireAt(r, k);
                    if (t >= fire && t < fire + 3) hits.add(new Hit.Circle(at[order[k]][0], at[order[k]][1], blast, 0, 3));
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int round = t < second - PAUSE / 2 ? 0 : 1;
        float rise = round == 0 ? smooth(t / (stage.warn() * 0.6f)) : smooth((t - second + PAUSE / 2) / 14f);
        int[][] orders = rounds.get(round);
        for (int r = 0; r < 2; r++) {
            for (int s = 0; s < fuses.get(r).length; s++) {
                Frame.State line = f.bone(fuses.get(r)[s]).at(0, -0.5f * (1 - rise), 0);
                if (r != round) line.hide();
            }
        }
        boolean[] gone = new boolean[KEGS];
        for (int[] order : orders) {
            for (int k = 0; k < order.length; k++) {
                int fire = fireAt(round, k);
                if (t >= fire) gone[order[k]] = true;
                if (t == fire) {
                    float[] p = at[order[k]];
                    f.sound("entity.generic.explode", p[0], 1, p[1], 3f, 0.8f + 0.03f * k);
                    f.particle("EXPLOSION", p[0], 1, p[1], 10, blast * 0.55f);
                    f.particle("FLAME", p[0], 0.5f, p[1], 50, blast * 0.5f);
                }
            }
        }
        for (int i = 0; i < KEGS; i++) {
            Frame.State keg = f.bone(kegs[i]).at(at[i][0], -2 * (1 - rise), at[i][1]);
            Frame.State mark = f.bone(scorch[i]).at(at[i][0], 0, at[i][1]);
            if (gone[i]) keg.hide();
            else mark.hide();
        }
        for (int s = 0; s < 2; s++) {
            Frame.State spark = f.bone(sparks[s]);
            if (s >= orders.length || rise < 1) {
                spark.hide();
                continue;
            }
            int[] order = orders[s];
            int k = 0;
            while (k < order.length - 1 && t >= fireAt(round, k)) k++;
            if (t >= fireAt(round, order.length - 1)) {
                spark.hide();
                continue;
            }
            int lead = fireAt(round, 0) - fireAt(round, 1);
            float go = clamp01(1 - (fireAt(round, k) - t) / (float) -lead);
            float[] from = at[order[Math.max(0, k - 1)]];
            float[] to = at[order[k]];
            float x = lerp(from[0], to[0], go);
            float z = lerp(from[1], to[1], go);
            spark.at(x, 0.4f, z).rotY(t * 0.6).rotX(t * 0.4);
            f.particle("SMALL_FLAME", x, 0.4f, z, 6, 0.2f);
            f.particle("SMOKE", x, 0.6f, z, 3, 0.15f);
            if (t % 5 == 0) f.sound("entity.tnt.primed", x, 1, z, 2f, 1.4f);
        }
        if (t == 0) f.sound("block.wood.place", 0, 1, 0, 3f, 0.6f);
        if (t == stage.warn() - 14) f.notice("Watch the spark: the kegs go up in its order", 0xFFA030);
        if (t == second - PAUSE / 2) {
            f.notice("Two sparks this time!", 0xFF5030);
            f.sound("item.flintandsteel.use", 0, 1, 0, 3f, 0.7f);
        }
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
