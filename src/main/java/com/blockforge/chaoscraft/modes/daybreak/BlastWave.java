package com.blockforge.chaoscraft.modes.daybreak;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Finds the blocks a blast gets at. It spreads from its middle through what is free and through what it has
 * just broken, so whatever still stands shelters all that is behind it.
 *
 * <p>It uses no server types, so it can be tested on its own.
 */
final class BlastWave {
    /** What it does to the world. */
    interface Target {
        boolean free(int x, int y, int z);

        /**
         * The blast gets to a block.
         *
         * @param far how far off it is: 0 in the middle, 1 where the blast ends
         * @return whether the block is gone now
         */
        boolean hit(int x, int y, int z, double far);
    }

    private record Cell(int x, int y, int z) {}

    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    private BlastWave() {}

    /** @param x0 the block it begins in, which need not be the one its middle is in, as that may be half a block */
    static void spread(int x0, int y0, int z0, double x, double y, double z, double reach, Target target) {
        int wide = (int) Math.ceil(reach) + 1, side = 2 * wide + 1;
        boolean[] seen = new boolean[side * side * side];
        Deque<Cell> next = new ArrayDeque<>();
        seen[(wide * side + wide) * side + wide] = true;
        if (target.free(x0, y0, z0) || target.hit(x0, y0, z0, 0)) next.add(new Cell(x0, y0, z0));
        while (!next.isEmpty()) {
            Cell cell = next.poll();
            for (int[] step : SIDES) {
                int nx = cell.x + step[0], ny = cell.y + step[1], nz = cell.z + step[2];
                int at = ((nx - x0 + wide) * side + ny - y0 + wide) * side + nz - z0 + wide;
                double dx = nx + 0.5 - x, dy = ny + 0.5 - y, dz = nz + 0.5 - z;
                double far = Math.sqrt(dx * dx + dy * dy + dz * dz) / reach;
                if (far > 1 || seen[at]) continue;
                seen[at] = true;
                if (target.free(nx, ny, nz) || target.hit(nx, ny, nz, far)) next.add(new Cell(nx, ny, nz));
            }
        }
    }
}
