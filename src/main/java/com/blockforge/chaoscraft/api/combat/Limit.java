package com.blockforge.chaoscraft.api.combat;

/** How high a number that staff can set may go, and how that is said. Damage has no limit. */
public final class Limit {
    private Limit() {}

    /** The highest value of a setting that has no highest value. */
    public static final double NONE = Double.MAX_VALUE;

    /** "0 to 5", or "0 or more" when nothing holds it back. */
    public static String range(double least, double most) {
        return most >= NONE ? plain(least) + " or more" : plain(least) + " to " + plain(most);
    }

    /** Whole numbers without a trailing ".0". */
    public static String plain(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}