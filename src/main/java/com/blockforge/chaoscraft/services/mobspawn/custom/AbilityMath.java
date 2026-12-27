package com.blockforge.chaoscraft.services.mobspawn.custom;

/** The hit checks behind the mob abilities, apart from the server so they can be tested. */
final class AbilityMath {

    /** How far a ground slam's ring reaches. */
    static final double SLAM_REACH = 9;
    /** How far the ring travels each tick. */
    static final double SLAM_SPEED = 0.5;

    private AbilityMath() {}

    /**
     * Whether the ring catches a player.
     *
     * @param distance from the middle of the ring, along the ground
     * @param radius   where the ring is now
     * @param height   the player's feet above the ground the ring runs on
     */
    static boolean ringHits(double distance, double radius, double height) {
        return Math.abs(distance - radius) <= 0.6 && height < 0.65 && height > -2.5;
    }

    /** How far a point is from the line between two others. */
    static double fromSegment(double px, double py, double pz,
                              double ax, double ay, double az,
                              double bx, double by, double bz) {
        double dx = bx - ax;
        double dy = by - ay;
        double dz = bz - az;
        double length = dx * dx + dy * dy + dz * dz;
        double t = length == 0 ? 0 : Math.max(0, Math.min(1,
                ((px - ax) * dx + (py - ay) * dy + (pz - az) * dz) / length));
        double x = ax + dx * t - px;
        double y = ay + dy * t - py;
        double z = az + dz * t - pz;
        return Math.sqrt(x * x + y * y + z * z);
    }

    /**
     * The sideways speed that carries a leaping mob this far. In the air a mob loses 9% of its sideways
     * speed every tick, and a jump of this height lasts about 15 ticks.
     */
    static double leapSpeed(double distance) {
        double carried = (1 - Math.pow(0.91, 15)) / 0.09;
        return Math.min(1.8, distance / carried);
    }
}
