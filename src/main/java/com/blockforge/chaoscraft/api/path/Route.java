package com.blockforge.chaoscraft.api.path;

import java.util.List;

/**
 * A way through the world, block by block.
 *
 * @param steps   where to go, from the first to the last. The first is where it began
 * @param arrives does it lead to the goal, or only closer to it?
 * @param seconds how long it takes
 * @param looked  how many places were looked at to find it
 */
public record Route(List<Step> steps, boolean arrives, double seconds, int looked) {
    /**
     * The block its middle is in, right above the floor, and how it carries itself on the way there.
     *
     * @param leaps it gets there in the air, over a gap in the ground
     */
    public record Step(int x, int y, int z, Stance stance, boolean leaps) {}

    /** Nowhere to go. */
    public static final Route NONE = new Route(List.of(), false, 0, 0);

    public boolean isEmpty() {
        return steps.size() < 2;
    }

    public Step last() {
        return steps.getLast();
    }
}
