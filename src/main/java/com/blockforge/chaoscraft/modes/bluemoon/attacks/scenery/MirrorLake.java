package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Frozen pools each show a moon rune, and one of them matches the rune hanging in the sky. Punch that
 * one. A wrong pool bursts, and the lake keeps rippling under your feet.
 */
final class MirrorLake extends MoonJob {
    private static final float OUT = 8f;
    private static final int SETTLE = 30;
    /** Runes that look the same from every side: full, new, cross, saltire, corners, diamond. */
    private static final String[] RUNES = {
            ".###.###############.###.",
            ".###.#...##...##...#.###.",
            "..#....#..#####..#....#..",
            "#...#.#.#...#...#.#.#...#",
            "##.####.##.....##.####.##",
            "..#...#.#.#...#.#.#...#..",
    };

    private final List<float[]> ripples = new ArrayList<>();
    private final List<float[]> bursts = new ArrayList<>();
    private final Bone[] sky = new Bone[25];
    private Bone[][] cells;
    private Bone[] pools;
    private Bone frame, woods;
    private float[][] spots;
    private int[] runes;
    private int count, finds, found, answer, began, gap, nextRipple, struck = -100;

    @Override
    protected void make() {
        count = Math.round(stage.option("pools"));
        finds = Math.round(stage.option("finds"));
        gap = ticks(stage.option("ripple-gap-ticks"), 28);
        nextRipple = stage.warn();
        began = stage.warn();
        float turn = stage.random.nextFloat() * TAU;
        spots = new float[count][];
        pools = new Bone[count];
        cells = new Bone[count][25];
        runes = new int[count];
        for (int i = 0; i < count; i++) {
            spots[i] = around(i, count, OUT, turn);
            pools[i] = bone();
            pools[i].add(box("blue_ice", 0, 0.05f, 0, 2.7f, 0.1f, 2.7f));
            pools[i].add(box("blue_ice", 0, 0.04f, 0, 2.7f, 0.1f, 2.7f).rotY(PI / 4));
            ring(pools[i], "prismarine_bricks", 1.85f, 14, 0.35f, 0.25f, 0.12f);
            pools[i].add(box("lily_pad", 1.2f, 0.14f, 1.3f, 0.7f, 0.06f, 0.7f));
            for (int c = 0; c < 25; c++) {
                cells[i][c] = bone();
                cells[i][c].add(box("sea_lantern", (c % 5 - 2) * 0.4f, 0.14f, (c / 5 - 2) * 0.4f, 0.36f, 0.08f, 0.36f));
            }
        }
        for (int c = 0; c < 25; c++) {
            sky[c] = bone();
            sky[c].add(box("sea_lantern", (c % 5 - 2) * 0.85f, 0, (c / 5 - 2) * 0.85f, 0.8f, 0.3f, 0.8f));
        }
        frame = bone();
        ring(frame, "light_blue_stained_glass", 3.4f, 24, 0.3f, 0.3f, 0);
        woods = bone();
        Frostland.shards(woods, stage.random, 13, 18);
        Frostland.trees(woods, stage.random, 14.5f, 8);
        deal();
    }

    /** New runes on the pools, and one of them for the sky. */
    private void deal() {
        int[] all = {0, 1, 2, 3, 4, 5};
        for (int i = all.length - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1), keep = all[i];
            all[i] = all[j];
            all[j] = keep;
        }
        System.arraycopy(all, 0, runes, 0, count);
        answer = stage.random.nextInt(count);
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return finds * 140 + 150;
    }

    @Override
    protected String task() {
        return "Punch the pool that matches the sky";
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] ripple : ripples) {
            if (t < ripple[0]) continue;
            float r = 0.6f + (t - ripple[0]) * 0.34f;
            if (r <= 10) hits.add(new Hit.Ring(ripple[1], ripple[2], r, 0.4f, 0, 0.55f));
        }
        for (float[] burst : bursts) {
            if (t >= burst[0] && t < burst[0] + 3) hits.add(new Hit.Circle(burst[1], burst[2], 2.6f, 0, 6));
        }
        return hits;
    }

    private boolean settled(int t) {
        return t >= began + SETTLE;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= nextRipple) {
            float[] from = spots[stage.random.nextInt(count)];
            ripples.add(new float[]{t + 24, from[0], from[1]});
            nextRipple = t + gap;
            replan();
            f.sound("block.water.ambient", from[0], 1, from[1], 6f, 0.6f);
        }
        if (t == began && found > 0) f.sound("block.amethyst_block.chime", 0, 8, 0, 6f, 0.6f);
        if (!settled(t)) return;
        for (int i = 0; i < count; i++) f.target("pool" + i, spots[i][0], 0.4f, spots[i][1], 0.9f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (now - struck < 16 || !settled(now) || found >= finds) return;
        for (int i = 0; i < count; i++) {
            if (!id.equals("pool" + i)) continue;
            struck = now;
            if (i == answer) {
                found++;
                began = now + 4;
                if (found < finds) deal();
            } else {
                bursts.add(new float[]{now + 18, spots[i][0], spots[i][1]});
                replan();
            }
        }
    }

    @Override
    protected boolean done() {
        return found >= finds;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 26f);
        f.bone(woods).at(0, -5 * (1 - rise), 0);
        float show = smooth((t - began) / (float) SETTLE);
        for (int i = 0; i < count; i++) {
            float x = spots[i][0], z = spots[i][1];
            f.bone(pools[i]).at(x, -0.5f * (1 - rise), z);
            for (int c = 0; c < 25; c++) {
                if (rise >= 1 && !succeeded() && RUNES[runes[i]].charAt(c) == '#' && (t >= began || found == 0)) {
                    f.bone(cells[i][c]).at(x, -0.2f * (1 - (found == 0 ? rise : show)), z);
                } else f.bone(cells[i][c]).hide();
            }
            f.prop("frog" + i, "mob:frog", x * 1.24f, 0.12f, z * 1.24f, heading(-x, -z), 1.1f);
            if (!succeeded() && t % 14 == i * 2) f.particle("END_ROD", x, 0.5f, z, 2, 0.9f);
        }
        for (int c = 0; c < 25; c++) {
            if (!succeeded() && RUNES[runes[answer]].charAt(c) == '#') {
                f.bone(sky[c]).at(0, 8.5f + 3 * (1 - rise), 0);
            } else if (succeeded()) {
                f.bone(sky[c]).at(0, 8.5f, 0).rotY(t * 0.1);
            } else f.bone(sky[c]).hide();
        }
        f.bone(frame).at(0, 8.5f + 3 * (1 - rise), 0).rotY(t * 0.02);
        if (t % 8 == 0) f.particle("END_ROD", 0, 8.5f, 0, 6, 2f);
        for (float[] ripple : ripples) {
            float r = 0.6f + (t - ripple[0]) * 0.34f;
            if (t >= ripple[0] && r <= 10 && t % 2 == 0 && !succeeded()) {
                int dots = Math.min(40, Math.round(r * 7) + 8);
                dustRing(f, TIDE, ripple[1], 0.2f, ripple[2], r, dots);
            }
            if (t == (int) ripple[0]) {
                f.particle("SPLASH", ripple[1], 0.4f, ripple[2], 40, 1.2f);
                f.sound("entity.player.splash", ripple[1], 0.5f, ripple[2], 3f, 0.8f);
            }
            if (t < ripple[0] && t % 5 == 0) f.particle("BUBBLE_POP", ripple[1], 0.4f, ripple[2], 6, 0.8f);
        }
        for (float[] burst : bursts) {
            if (t < burst[0] && t >= burst[0] - 18 && t % 3 == 0) {
                dustRing(f, BLOOD, burst[1], 0.2f, burst[2], 2.6f, 24);
                f.particle("BUBBLE_POP", burst[1], 0.6f, burst[2], 12, 1f);
            }
            if (t == (int) burst[0]) {
                MirrorLake.spout(f, burst[1], burst[2]);
            }
        }
        if (t % 6 == 0) f.particle("CLOUD", sin(t * 0.07) * 9, 0.3f, cos(t * 0.07) * 9, 2, 1.2f);
    }

    private static void spout(Frame f, float x, float z) {
        for (int y = 1; y <= 5; y++) f.particle("SPLASH", x, y, z, 30, 0.8f);
        burst(f, x, 1, z, 3f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (found >= finds || !settled(t)) return Coach.go(me.pos.x, me.pos.z, "Read the sky");
        float[] pool = spots[answer];
        float back = 1 - 2.2f / OUT;
        Coach go = Coach.run(pool[0] * back, pool[1] * back, "Punch the matching pool").lookingAt(pool[0], pool[1]);
        return me.distanceXZ(pool[0], pool[1]) <= 3.5f ? go.striking("pool" + answer) : go;
    }
}
