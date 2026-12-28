package com.blockforge.chaoscraft.api.rig;

import org.joml.Vector3f;

/**
 * How an attack that stands on the ground keeps up with players who walk out of it: it folds into the
 * floor and comes up again ahead of them. The script waits meanwhile, so nothing is skipped and
 * leaving wins no time. Shared by the game and the checks.
 */
public final class CutOff {
    private CutOff() {}

    /** Blocks outside the area before it goes after someone. */
    public static final float TRIGGER = 1.5f;
    /** Ticks someone can stand just outside before it goes after them anyway. */
    public static final int LINGER = 20;
    /** How far inside the near edge they end up. */
    public static final float MARGIN = 1;

    /** Ticks to fold away, to move while there is nothing to see, and to come up again. */
    public static final int FOLD = 6;
    public static final int MOVE = 3;
    public static final int RISE = 8;
    public static final int TOTAL = FOLD + MOVE + RISE;
    /** Ticks after coming up before it can hurt again. */
    public static final int GRACE = 8;
    /** After this many times it slides after them instead, so no attack lasts forever. */
    public static final int MOST = 8;

    /** Is it time to go after someone who has been outside, at this spot now, for so many ticks? */
    public static boolean due(Fence fence, Vector3f feet, int ticksOutside) {
        return ticksOutside >= LINGER || !fence.contains(feet.x, feet.z, TRIGGER);
    }

    /**
     * Where someone should be standing in the attack once it has come up ahead of them.
     *
     * @param from where they were a moment ago
     * @param now  where they are, outside the area
     */
    public static Vector3f landing(Fence fence, Vector3f from, Vector3f now) {
        Vector3f way = new Vector3f(now.x - from.x, 0, now.z - from.z);
        if (way.length() < 0.6f) {
            // Barely moving: straight on from where they walked out
            Vector3f edge = new Vector3f(now);
            fence.hold(edge);
            way.set(now.x - edge.x, 0, now.z - edge.z);
        }
        if (way.length() < 1e-3f) way.set(0, 0, 1);
        return fence.entry(way.x, way.z, MARGIN);
    }
}