package com.blockforge.chaoscraft.modes.doom;

/**
 * The counting behind the lava fill and cleanup. It uses no server types, so it
 * can be tested on its own.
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

    /** Length of the run along X from {@code x} that stays in one chunk, in the arena and in budget. */
    static int runLength(int x, int maxX, int budget) {
        return Math.min(Math.min(budget, maxX - x + 1), 16 - (x & 15));
    }

    /**
     * A box of blocks (bounds inclusive) walked one chunk section at a time,
     * the lowest layer of sections first. The part of the box inside one
     * section is called a slice.
     */
    static final class Box {

        private final int minX, minY, minZ, maxX, maxY, maxZ;
        private int chunkX, chunkZ, sectionY;
        private int offset; // positions of the current slice already visited

        Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
            this.chunkX = minX >> 4;
            this.chunkZ = minZ >> 4;
            this.sectionY = minY >> 4;
        }

        boolean done() {
            return sectionY > maxY >> 4 || minY > maxY;
        }

        int chunkX() { return chunkX; }
        int chunkZ() { return chunkZ; }
        int sectionY() { return sectionY; }
        int offset() { return offset; }

        /** Number of positions in the current slice. */
        int size() {
            return width() * depth() * (Math.min(maxY, (sectionY << 4) + 15) - firstY() + 1);
        }

        /** World coordinates of the next position to visit. */
        int x() { return firstX() + offset % width(); }
        int y() { return firstY() + offset / (width() * depth()); }
        int z() { return firstZ() + offset / width() % depth(); }

        void advance() {
            offset++;
        }

        void nextSlice() {
            offset = 0;
            if (++chunkX <= maxX >> 4) return;
            chunkX = minX >> 4;
            if (++chunkZ <= maxZ >> 4) return;
            chunkZ = minZ >> 4;
            sectionY++;
        }

        private int firstX() { return Math.max(minX, chunkX << 4); }
        private int firstY() { return Math.max(minY, sectionY << 4); }
        private int firstZ() { return Math.max(minZ, chunkZ << 4); }
        private int width() { return Math.min(maxX, (chunkX << 4) + 15) - firstX() + 1; }
        private int depth() { return Math.min(maxZ, (chunkZ << 4) + 15) - firstZ() + 1; }
    }
}
