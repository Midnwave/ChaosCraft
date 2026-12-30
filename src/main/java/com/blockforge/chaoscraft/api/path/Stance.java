package com.blockforge.chaoscraft.api.path;

/** How something big carries itself, which decides where it fits through and how it gets on. */
public enum Stance {
    /** On its feet. It steps over what is low, climbs, and tears through what stands in its way. */
    UPRIGHT,
    /** On all fours in the open or in a cave that is big enough. It breaks nothing but branches like that. */
    FOURS,
    /** On all fours through a tunnel as wide as it is, which it digs itself where there is none. */
    TUNNEL,
    /** Flat on the ground through a tunnel half as wide. */
    FLAT,
    /** On its way straight down. */
    SHAFT;

    static final Stance[] ALL = values();

    /** Is it in something it digs, with no room to its sides? */
    public boolean isUnderground() {
        return compareTo(TUNNEL) >= 0;
    }
}
