package com.blockforge.chaoscraft.modes.daybreak;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Where the surface of the land is, as it was before anyone dug or built. Lava is kept under the lowest ground nearby,
 * so that on a mountain or beside a cliff it does not show in the open either, and who goes too far under the surface
 * is found by it. The ground is looked at once for each chunk and then remembered.
 *
 * <p>A shaft or a cellar is no ground, however deep it goes: a place that is far lower than everything around it and
 * smaller than 12 by 12 blocks counts as high as what is around it. It uses no server types.
 */
final class LowGround {
    /** Cells of 4 by 4 columns that are looked at in each direction: 8 to 11 blocks. */
    private static final int CELLS = 2;
    /** What is this much lower than all around it is a hole. */
    private static final int HOLE = 8;
    /** So many of the 16 columns of a cell may be a hole. */
    private static final int NARROW = 7;
    static final int UNKNOWN = Integer.MIN_VALUE;
    /** Lava this many blocks under someone's feet is still felt. */
    static final int FELT = 8;

    /** The world, as far as it matters here. */
    interface Heights {
        /** The highest natural block of a column, {@link #UNKNOWN} when it is not loaded. */
        int ground(int x, int z);
    }

    private final Heights heights;
    /** The lowest ground of each cell, 16 for a chunk. */
    private final Map<Long, int[]> chunks = new HashMap<>();
    /** The same without holes, for cells with everything around them loaded. */
    private final Map<Long, Integer> whole = new HashMap<>();

    LowGround(Heights heights) {
        this.heights = heights;
    }

    /** How much of its warmth lava so many blocks under someone's feet has, 0 to 1. Close to it far more than a few blocks up. */
    static double warmth(int down) {
        double near = Math.max(0, 1 - (double) down / (FELT + 1));
        return near * near;
    }

    /** The lowest ground around a column, or {@link #UNKNOWN} when nothing there is loaded. */
    int around(int x, int z) {
        int[] near = near(x, z);
        return near.length == 0 ? UNKNOWN : near[0];
    }

    /** The surface where a column is, or {@link #UNKNOWN}: half of the land around it is higher and half of it lower. */
    int surface(int x, int z) {
        int[] near = near(x, z);
        return near.length == 0 ? UNKNOWN : near[near.length / 2];
    }

    /** The ground right at a column, or {@link #UNKNOWN}. */
    int here(int x, int z) {
        return filled(x >> 2, z >> 2);
    }

    /** The ground of the cells around a column, from low to high. */
    private int[] near(int x, int z) {
        int[] near = new int[(2 * CELLS + 1) * (2 * CELLS + 1)];
        int count = 0;
        for (int cx = (x >> 2) - CELLS; cx <= (x >> 2) + CELLS; cx++) {
            for (int cz = (z >> 2) - CELLS; cz <= (z >> 2) + CELLS; cz++) {
                int ground = filled(cx, cz);
                if (ground != UNKNOWN) near[count++] = ground;
            }
        }
        near = Arrays.copyOf(near, count);
        Arrays.sort(near);
        return near;
    }

    /** The ground of a cell, or of what is around it when it is a hole. */
    private int filled(int cellX, int cellZ) {
        long key = key(cellX, cellZ);
        Integer known = whole.get(key);
        if (known != null) return known;
        int ground = cell(cellX, cellZ);
        if (ground == UNKNOWN) return UNKNOWN;
        // In every square of 3 by 3 cells with this one in it there is something higher, or it is part of lower land
        int rim = Integer.MAX_VALUE;
        boolean all = true;
        for (int mx = cellX - 1; mx <= cellX + 1; mx++) {
            for (int mz = cellZ - 1; mz <= cellZ + 1; mz++) {
                int highest = UNKNOWN;
                for (int cx = mx - 1; cx <= mx + 1; cx++) {
                    for (int cz = mz - 1; cz <= mz + 1; cz++) {
                        int one = cell(cx, cz);
                        all &= one != UNKNOWN;
                        highest = Math.max(highest, one);
                    }
                }
                rim = Math.min(rim, highest);
            }
        }
        if (rim - ground >= HOLE) ground = rim;
        if (all) whole.put(key, ground);
        return ground;
    }

    private int cell(int cellX, int cellZ) {
        int chunkX = cellX >> 2, chunkZ = cellZ >> 2;
        int[] cells = chunks.get(key(chunkX, chunkZ));
        if (cells == null) {
            cells = look(chunkX, chunkZ);
            if (cells == null) return UNKNOWN;
            chunks.put(key(chunkX, chunkZ), cells);
        }
        return cells[(cellZ & 3) << 2 | cellX & 3];
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    private int[] look(int chunkX, int chunkZ) {
        int[] cells = new int[16], columns = new int[16];
        for (int cell = 0; cell < 16; cell++) {
            int fromX = (chunkX << 4) + (cell & 3) * 4, fromZ = (chunkZ << 4) + (cell >> 2) * 4;
            for (int i = 0; i < 16; i++) {
                columns[i] = heights.ground(fromX + (i & 3), fromZ + (i >> 2));
                if (columns[i] == UNKNOWN) return null;
            }
            Arrays.sort(columns);
            cells[cell] = columns[NARROW] - columns[0] >= HOLE ? columns[NARROW] : columns[0];
        }
        return cells;
    }
}
