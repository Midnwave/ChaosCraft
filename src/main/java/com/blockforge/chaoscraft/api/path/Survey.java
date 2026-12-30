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

    /** What a box is that sticks out of the part that was looked at. Whatever is taken off it, nobody can get in. */
    private static final long OUTSIDE = 1L << 60;

    public final Area area;
    /** Everything between the lowest corner and each block. */
    private final long[] sums;
    private final int nextZ, nextX;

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
                }
            }
        }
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
