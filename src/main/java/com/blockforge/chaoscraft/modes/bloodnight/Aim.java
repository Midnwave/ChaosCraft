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
 */
record Aim(Spot at, Stance stance, boolean upright, boolean grounded, boolean free, boolean wide, boolean reaches, boolean stuck) {
    /** How far away they are along the ground. */
    double far() {
        return at.far();
    }

    double up() {
        return at.up();
    }

    /** How far away they are in all. */
    double off() {
        return Math.hypot(at.far(), at.up());
    }
}
