package com.blockforge.chaoscraft.api.terrain;

/** A block's place in one number. */
public final class Place {
    private Place() {}

    public static long pack(int x, int y, int z) {
        return (x & 0x3FFFFFFL) << 38 | (z & 0x3FFFFFFL) << 12 | (y & 0xFFFL);
    }

    public static int x(long place) {
        return (int) (place >> 38);
    }

    public static int y(long place) {
        return (int) (place << 52 >> 52);
    }

    public static int z(long place) {
        return (int) (place << 26 >> 38);
    }
}
