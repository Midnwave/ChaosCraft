package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.modes.bloodnight.Giant.Torn;

import java.util.List;

/**
 * What an attack tears out of the ground. How big that is can be changed, and the bigger it is, the more work it may be.
 *
 * @param usual  how far it reaches around its middle at first, in blocks
 * @param stones how many blocks of stone that may be then, or whatever is as hard as those together
 */
record Hole(double usual, int stones) {
    /** What it may tear out when it reaches so far, see {@link Toughness}. */
    int work(double radius) {
        double more = (radius + 0.5) / (usual + 0.5);
        return (int) Math.round(stones * Toughness.STONE * more * more * more);
    }

    /**
     * Tears it out.
     *
     * @param radius how far it reaches, in blocks. 0 = there is no hole
     * @param size   and how much bigger or smaller than that it is because of whose hole it is
     */
    List<Torn> tear(Giant giant, double x, double y, double z, double radius, double size) {
        return radius <= 0 ? List.of() : giant.rip(x, y, z, radius * size, work(radius));
    }
}