package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.modes.bloodnight.Giant.Spot;

/**
 * Where somebody is for the giant right now, and what is in between. That decides what it can do to them.
 *
 * @param at       where they are as it sees that itself
 * @param stance   how it carries itself
 * @param upright  it is on its feet or has the room to get up
 * @param grounded it stands on something, and is not in the middle of a leap or on a wall
 * @param free     nothing firm is between its side and them
 * @param wide     and there is room for a swing as well: they are not in some narrow hole
 * @param reaches  they are close enough to strike them
 * @param stuck    it does not get any closer, and still does not reach them
 * @param size     how big it is next to its usual size
 * @param pace     how fast they are, in blocks a second
 * @param flees    they run away from it, and it is right behind them on its feet
 */
record Aim(Spot at, Stance stance, boolean upright, boolean grounded, boolean free, boolean wide, boolean reaches, boolean stuck, double size, double pace, boolean flees) {
    /** How tall players are, in blocks. */
    static final double TALL = 1.8;

    /** How far away they are along the ground. */
    double far() {
        return at.far();
    }

    /** How far above it their feet are. */
    double up() {
        return at.up();
    }

    /** How much taller they are for it than for one of its usual size. */
    double taller() {
        return TALL / size - TALL;
    }

    /** The same when they are somewhere else. */
    Aim from(Spot at) {
        return new Aim(at, stance, upright, grounded, free, wide, reaches, stuck, size, pace, flees);
    }

    /** The same with nothing in the way. */
    Aim clear() {
        return new Aim(at, stance, upright, grounded, true, true, reaches, stuck, size, pace, flees);
    }

    /** How far away they are in all. */
    double off() {
        return Math.hypot(at.far(), at.up());
    }
}
