package com.blockforge.chaoscraft.modes.bloodnight;

/** The parts of a night, in the order they come. */
public enum Phase {
    /** Something is about to happen. Nobody can be hurt yet, and whoever comes in takes part. */
    WARNING,
    /** It is there and looks for the players. */
    STEALTH,
    /** The first song is over and nothing can be heard. */
    SILENCE,
    /** It knows where they are. */
    CHASE,
    /** The time is over, and it goes. */
    OVER
}
