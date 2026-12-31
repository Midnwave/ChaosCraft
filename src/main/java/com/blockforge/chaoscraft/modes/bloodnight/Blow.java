package com.blockforge.chaoscraft.modes.bloodnight;

/**
 * Where and when something of the giant hits. All of it is as it sees that itself: in blocks to its right, above its feet and
 * ahead of it, at its usual size.
 *
 * @param from when it begins to hit, in seconds, and when that is over
 * @param low  how high above its feet it hits, from here to there
 */
record Blow(double from, double to, double low, double high, Area area) {
    /** How wide its claws are, in blocks to each side. */
    private static final double CLAWS = 0.6;

    @FunctionalInterface
    interface Area {
        /**
         * Is somebody in it?
         *
         * @param since how much of the time it hits was over the last time, and how much of it is now, from 0 to 1
         * @param wide  how far they reach to each side
         */
        boolean has(double since, double now, double right, double ahead, double wide);
    }

    /** Everything around a place. */
    static Area circle(double x, double z, double r) {
        return (since, now, right, ahead, wide) -> Math.hypot(right - x, ahead - z) <= r + wide;
    }

    /** Along a straight line. @param z where it begins ahead of it */
    static Area lane(double x, double z, double length, double width) {
        return (since, now, right, ahead, wide) -> Math.abs(right - x) <= width / 2 + wide && ahead >= z - wide && ahead <= z + length + wide;
    }

    /**
     * A part of a ring.
     *
     * @param first  where it begins, in degrees to its right, and where it ends
     * @param sweeps it goes from one end to the other. Otherwise all of it hits at once
     */
    static Area sector(double x, double z, double least, double most, double first, double last, boolean sweeps) {
        return (since, now, right, ahead, wide) -> {
            double dx = right - x, dz = ahead - z, off = Math.hypot(dx, dz);
            if (off < least - wide || off > most + wide) return false;
            double begins = sweeps ? first + (last - first) * since : first, ends = sweeps ? first + (last - first) * now : last;
            double at = Math.toDegrees(Math.atan2(dx, dz)), more = Math.toDegrees(Math.atan2(wide + CLAWS, off));
            return at >= Math.min(begins, ends) - more && at <= Math.max(begins, ends) + more;
        };
    }

    /**
     * Does it hit somebody between two moments?
     *
     * @param before the moment it was asked about last, in seconds
     * @param up     where their feet are
     * @param wide   how far they reach to each side, and how tall they are
     */
    boolean hits(double before, double now, double right, double up, double ahead, double wide, double tall) {
        if (now < from || before > to || up + tall < low || up > high) return false;
        double lasts = Math.max(1e-6, to - from);
        return area.has(Math.clamp((before - from) / lasts, 0, 1), Math.clamp((now - from) / lasts, 0, 1), right, ahead, wide);
    }
}
