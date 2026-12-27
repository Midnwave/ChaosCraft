package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Walls of bars sweep the passage, each with two open gates. At the last moment one gate crashes shut, more
 * often than not the one you were making for. Be ready to take the other.
 */
public class LyingDoors extends Reflex {
    private static final float FROM = 13, HALF = 4.4f, DOOR = 0.8f;
    /** The gate shuts this long before its wall reaches you, however fast the wall is. */
    private static final int NOTICE = 24;
    private static final int BARS = 19;

    private float pace;
    private int period;
    private int[] starts, way, slam, slammedAt;
    private float[][] doors;
    private final Bone[][] bars = new Bone[2][BARS];
    private final Bone[] beams = new Bone[2];
    private final Bone[][] gates = new Bone[2][2], lamps = new Bone[2][2], red = new Bone[2][2];

    @Override
    protected void build() {
        int walls = Math.round(stage.option("walls"));
        pace = Math.min(0.36f, stage.option("wall-speed") * stage.speed());
        period = (int) Math.ceil((FROM + 3) / pace) + 4;
        starts = new int[walls];
        way = new int[walls];
        slam = new int[walls];
        slammedAt = new int[walls];
        doors = new float[walls][];
        for (int i = 0; i < walls; i++) {
            starts[i] = stage.warn() - 8 + i * period;
            way[i] = stage.random.nextBoolean() ? 1 : -1;
            slam[i] = -1;
        }
        for (int w = 0; w < 2; w++) {
            for (int i = 0; i < BARS; i++) {
                bars[w][i] = bone();
                Gear.box(bars[w][i], "iron_block", 0, 1.5f, 0, 0.14f, 3.0f, 0.14f);
                Gear.box(bars[w][i], "netherite_block", 0, 3.05f, 0, 0.18f, 0.24f, 0.18f).rotY(Math.PI / 4);
            }
            beams[w] = bone();
            Gear.box(beams[w], "polished_blackstone", 0, 2.85f, 0, HALF * 2, 0.22f, 0.3f);
            for (int s = -1; s <= 1; s += 2) Gear.box(beams[w], "polished_blackstone", s * HALF, 1.5f, 0, 0.4f, 3.1f, 0.4f);
            for (int d = 0; d < 2; d++) {
                gates[w][d] = bone();
                for (int k = -2; k <= 2; k++) {
                    Gear.box(gates[w][d], "iron_block", k * 0.34f, 1.35f, 0, 0.13f, 2.7f, 0.13f);
                }
                for (float y : new float[]{0.35f, 1.35f, 2.4f}) {
                    Gear.box(gates[w][d], "red_concrete", 0, y, 0, DOOR * 2, 0.2f, 0.2f);
                }
                lamps[w][d] = lamp("verdant_froglight", 0x30FF50);
                red[w][d] = lamp("redstone_block", 0xFF2020);
            }
        }
        rail(fence(0));
    }

    private Bone lamp(String block, int glow) {
        Bone lamp = bone();
        Gear.box(lamp, block, 0, 3.35f, 0, 0.45f, 0.45f, 0.45f).glow(glow);
        for (int s = -1; s <= 1; s += 2) Gear.box(lamp, "gold_block", s * DOOR, 1.45f, 0, 0.18f, 2.9f, 0.24f);
        return lamp;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 4.0f, 2.4f);
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + period + 8;
    }

    private float zOf(int i, int t) {
        return way[i] * (FROM - (t - starts[i]) * pace);
    }

    private boolean abroad(int i, int t) {
        return doors[i] != null && t >= starts[i] && zOf(i, t) * way[i] > -3.5f;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < starts.length; i++) {
            if (!abroad(i, t)) continue;
            float z = zOf(i, t);
            float a = doors[i][0], b = doors[i][1];
            span(hits, -HALF, a - DOOR, z);
            span(hits, a + DOOR, b - DOOR, z);
            span(hits, b + DOOR, HALF, z);
            if (slam[i] >= 0 && t >= slammedAt[i]) span(hits, doors[i][slam[i]] - DOOR, doors[i][slam[i]] + DOOR, z);
        }
        return hits;
    }

    private static void span(List<Hit> hits, float from, float to, float z) {
        if (to > from) hits.add(new Hit.Rect((from + to) / 2, z, (to - from) / 2, 0.25f, 0, 0, 3));
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        for (int i = 0; i < starts.length; i++) {
            if (t == starts[i]) {
                // Two gates, one either side of you and neither where you stand
                float px = Math.max(-1.6f, Math.min(1.6f, stage.target.pos.x));
                float a = Math.max(-3.1f, px - 1.3f - stage.random.nextFloat() * 0.8f);
                float b = Math.min(3.1f, px + 1.3f + stage.random.nextFloat() * 0.8f);
                doors[i] = new float[]{a, b};
                replan();
                f.sound("block.iron_door.open", 0, 1, way[i] * FROM, 3f, 0.5f);
            }
            if (!abroad(i, t)) continue;
            float z = zOf(i, t);
            if (slam[i] < 0 && t >= starts[i] + 6 && (z - stage.target.pos.z) * way[i] <= NOTICE * pace) {
                float px = stage.target.pos.x;
                int near = Math.abs(px - doors[i][0]) < Math.abs(px - doors[i][1]) ? 0 : 1;
                slam[i] = stage.random.nextFloat() < 0.75f ? near : 1 - near;
                slammedAt[i] = t;
                replan();
                float x = doors[i][slam[i]];
                f.sound("block.iron_door.close", x, 1, z, 3f, 0.6f);
                f.sound("block.anvil.land", x, 1, z, 2f, 1.4f);
                f.particle("CRIT", x, 1.2f, z, 25, 0.6f);
            }
            int w = i % 2;
            put(f, beams[w], 0, 0, z);
            for (int k = 0; k < BARS; k++) {
                float x = -HALF + 0.4f + k * (HALF * 2 - 0.8f) / (BARS - 1);
                if (Math.abs(x - doors[i][0]) < DOOR || Math.abs(x - doors[i][1]) < DOOR) continue;
                put(f, bars[w][k], x, 0, z);
            }
            for (int d = 0; d < 2; d++) {
                boolean shut = slam[i] == d && t >= slammedAt[i];
                float drop = shut ? smooth((t - slammedAt[i]) / 4f) : 0;
                put(f, gates[w][d], doors[i][d], 2.8f * (1 - drop), z);
                put(f, shut ? red[w][d] : lamps[w][d], doors[i][d], 0, z);
            }
            if (t % 5 == 0) f.sound("block.chain.step", 0, 0.3f, z, 2f, 0.6f);
            if (t % 3 == 0) f.particle("DUST_PLUME", 0, 0.1f, z, 8, 2.5f);
        }
        if (t == stage.warn() / 2) f.notice("Two gates, and one of them is lying", 0xFFB030);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < starts.length; i++) {
            if (doors[i] == null || !abroad(i, t) || (zOf(i, t) - me.pos.z) * way[i] < -0.7f) continue;
            int door = slam[i] >= 0 ? 1 - slam[i]
                    : Math.abs(me.pos.x - doors[i][0]) < Math.abs(me.pos.x - doors[i][1]) ? 0 : 1;
            float z = Math.max(-2, Math.min(2, me.pos.z));
            // Wait just short of the gate until it is known which one stays open
            float x = slam[i] < 0 ? (me.pos.x + doors[i][door]) / 2 : doors[i][door];
            if (Math.abs(me.pos.x - x) < 0.1f) return Coach.NONE;
            return Coach.run(x, z, "Take the open gate");
        }
        return Coach.NONE;
    }
}
