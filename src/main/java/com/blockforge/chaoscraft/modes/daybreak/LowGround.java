package com.blockforge.chaoscraft.modes.daybreak;

import java.util.HashMap;
import java.util.Map;

/**
 * How low the ground is around a place. Lava is kept under the lowest ground nearby, so that on a
 * mountain or beside a cliff it does not show in the open either. The ground is looked at once for each
 * chunk and then remembered, so digging does not change it. It uses no server types.
 */
final class LowGround {
    /** Cells of 4 by 4 columns that are looked at in each direction: 8 to 11 blocks. */
    private static final int CELLS = 2;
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
        int cellX = x >> 2, cellZ = z >> 2, lowest = Integer.MAX_VALUE;
        for (int cx = cellX - CELLS; cx <= cellX + CELLS; cx++) {
            for (int cz = cellZ - CELLS; cz <= cellZ + CELLS; cz++) {
                int ground = cell(cx, cz);
                if (ground != UNKNOWN) lowest = Math.min(lowest, ground);
            }
        }
        return lowest == Integer.MAX_VALUE ? UNKNOWN : lowest;
    }

    private int cell(int cellX, int cellZ) {
        int chunkX = cellX >> 2, chunkZ = cellZ >> 2;
        int[] cells = chunks.get((long) chunkX << 32 | chunkZ & 0xFFFFFFFFL);
        if (cells == null) {
            cells = look(chunkX, chunkZ);
            if (cells == null) return UNKNOWN;
            chunks.put((long) chunkX << 32 | chunkZ & 0xFFFFFFFFL, cells);
        }
        return cells[(cellZ & 3) << 2 | cellX & 3];
    }

    private int[] look(int chunkX, int chunkZ) {
        int[] cells = new int[16];
        java.util.Arrays.fill(cells, Integer.MAX_VALUE);
        for (int i = 0; i < 256; i++) {
            int x = i & 15, z = i >> 4;
            int ground = heights.ground((chunkX << 4) + x, (chunkZ << 4) + z);
            if (ground == UNKNOWN) return null;
            int cell = (z >> 2) << 2 | x >> 2;
            cells[cell] = Math.min(cells[cell], ground);
        }
        return cells;
    }
}
