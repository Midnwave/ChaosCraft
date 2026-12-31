package com.blockforge.chaoscraft.api.path;

import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;

/**
 * A part of the world, looked at once so that any box of blocks in it can be added up at once, however big the
 * box is. Finding a way for something ten blocks wide asks for that some hundred thousand times.
 */
public final class Survey {
    /** Where the blocks come from. */
    @FunctionalInterface
    public interface Source {
        /** @return the block there, or null when nobody knows */
        BlockState at(int x, int y, int z);
    }

    /** A part of the world by its lowest corner and its size. */
    public record Area(int x, int y, int z, int sizeX, int sizeY, int sizeZ) {
        public boolean has(int x, int y, int z) {
            return x >= this.x && x < this.x + sizeX && y >= this.y && y < this.y + sizeY && z >= this.z && z < this.z + sizeZ;
        }

        int sums() {
            return (sizeX + 1) * (sizeY + 1) * (sizeZ + 1);
        }
    }

    /** What a box is that sticks out of the part that was looked at. */
    private static final long OUTSIDE = Toughness.OUTSIDE;

    public final Area area;
    /** Everything between the lowest corner and each block. */
    private final long[] sums;
    private final int nextZ, nextX;
    /** How many wet blocks in a row there are from each block downwards, or null when nothing there is wet. */
    private byte[] wet;

    /** @param use an old array to use again when it is big enough, or null */
    public Survey(Area area, Source land, Toughness toughness, long[] use) {
        this.area = area;
        nextZ = area.sizeY + 1;
        nextX = nextZ * (area.sizeZ + 1);
        sums = use != null && use.length >= area.sums() ? use : new long[area.sums()];
        fill(land, toughness);
    }

    private void fill(Source land, Toughness toughness) {
        Arrays.fill(sums, 0, nextX, 0);
        BlockState last = null;
        long cell = toughness.of(null);
        for (int x = 0; x < area.sizeX; x++) {
            int side = (x + 1) * nextX;
            Arrays.fill(sums, side, side + nextZ, 0);
            for (int z = 0; z < area.sizeZ; z++) {
                int at = side + (z + 1) * nextZ;
                long column = 0;
                int deep = 0;
                sums[at] = 0;
                for (int y = 0; y < area.sizeY; y++) {
                    BlockState state = land.at(area.x + x, area.y + y, area.z + z);
                    if (state != last) {
                        last = state;
                        cell = toughness.of(state);
                    }
                    column += cell;
                    at++;
                    sums[at] = column + sums[at - nextX] + sums[at - nextZ] - sums[at - nextX - nextZ];
                    deep = Toughness.wet(cell) ? Math.min(deep + 1, Byte.MAX_VALUE) : 0;
                    if (deep == 0) continue;
                    if (wet == null) wet = new byte[area.sizeX * area.sizeY * area.sizeZ];
                    wet[wet(x, y, z)] = (byte) deep;
                }
            }
        }
    }

    private int wet(int x, int y, int z) {
        return (x * area.sizeZ + z) * area.sizeY + y;
    }

    /** Is a block full of water or lava, and so many in all with those above it? */
    boolean isWet(int x, int y, int z, int blocks) {
        int top = y + blocks - 1;
        return wet != null && area.has(x, y, z) && area.has(x, top, z) && wet[wet(x - area.x, top - area.y, z - area.z)] >= blocks;
    }

    /** The array it is kept in, for the next one. */
    long[] sums() {
        return sums;
    }

    /** All blocks of a box added up, both corners included. Nobody can get out of the part that was looked at. */
    public long in(int x0, int y0, int z0, int x1, int y1, int z1) {
        if (x1 < x0 || y1 < y0 || z1 < z0) return 0;
        int ax = x0 - area.x, ay = y0 - area.y, az = z0 - area.z, bx = x1 - area.x + 1, by = y1 - area.y + 1, bz = z1 - area.z + 1;
        if (ax < 0 || ay < 0 || az < 0 || bx > area.sizeX || by > area.sizeY || bz > area.sizeZ) return OUTSIDE;
        int xa = ax * nextX, xb = bx * nextX, za = az * nextZ, zb = bz * nextZ;
        return sums[xb + zb + by] - sums[xa + zb + by] - sums[xb + za + by] - sums[xb + zb + ay]
                + sums[xa + za + by] + sums[xa + zb + ay] + sums[xb + za + ay] - sums[xa + za + ay];
    }
}
