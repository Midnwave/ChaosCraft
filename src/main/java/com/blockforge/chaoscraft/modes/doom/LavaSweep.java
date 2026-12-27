package com.blockforge.chaoscraft.modes.doom;

/**
 * The counting behind the lava fill. It uses no server types, so it can be
 * tested on its own.
 */
final class LavaSweep {

    private LavaSweep() {}

    /**
     * How many positions one tick of a rise covers. {@code ticksDone} and
     * {@code placed} describe the rise so far, so a rise adds up to exactly
     * {@code blocksPerRise} even when it does not divide evenly.
     */
    static int positionsThisTick(int blocksPerRise, int ticksPerRise, int ticksDone, int placed) {
        int target = (int) Math.ceil((double) blocksPerRise * (ticksDone + 1) / ticksPerRise);
        return Math.min(target, blocksPerRise) - placed;
    }

    /**
     * The order one layer is filled in: a 16-block square at a time, lined up
     * with the chunks, row by row inside it. Players' games redraw a chunk
     * section whenever it changes, so finishing one square before starting the
     * next costs them far less than long rows across the whole arena.
     */
    static final class Squares {

        private final int minX, minZ, maxX, maxZ;
        private int x, z; // the next position

        Squares(int minX, int minZ, int maxX, int maxZ) {
            this.minX = minX;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxZ = maxZ;
            this.x = minX;
            this.z = minZ;
        }

        int x() { return x; }
        int z() { return z; }

        /** Length of the run along X from here that stays in this square, in the arena and in budget. */
        int run(int budget) {
            return Math.min(budget, Math.min(maxX, x | 15) - x + 1);
        }

        /** Moves past a run. True when that finished the layer, which starts it again. */
        boolean advance(int run) {
            int firstX = Math.max(minX, x & ~15);
            int lastX = Math.min(maxX, x | 15);
            int firstZ = Math.max(minZ, z & ~15);
            int lastZ = Math.min(maxZ, z | 15);

            x += run;
            if (x <= lastX) return false;
            x = firstX;
            if (++z <= lastZ) return false;
            // Square done: the next one east, or the start of the row of squares below
            z = firstZ;
            x = lastX + 1;
            if (x <= maxX) return false;
            x = minX;
            z = lastZ + 1;
            if (z <= maxZ) return false;
            z = minZ;
            return true;
        }
    }
}
