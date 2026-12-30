package com.blockforge.chaoscraft.api.path;

/** The blocks something goes through right now. */
public interface Ground {
    /** What a block is to it, see {@link Toughness}. */
    long cell(int x, int y, int z);

    /** Takes a block away. @return false when it stays, so there is no way but to squeeze past it */
    boolean tear(int x, int y, int z);
}
