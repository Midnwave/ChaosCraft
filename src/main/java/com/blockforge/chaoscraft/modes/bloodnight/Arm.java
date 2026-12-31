package com.blockforge.chaoscraft.modes.bloodnight;

import org.bukkit.Location;

/** Its arm when it reaches into a hole: straight ahead and close to the ground. */
final class Arm {
    /** From its shoulder to the end of its claws, and how high above its feet that is, in blocks at its usual size. */
    private static final double FROM = 1.5, TO = 9.5, HIGH = 1.8;
    /** So far around its hand it feels somebody. */
    private static final double HAND = 3;
    /** The furthest it gets at anybody. */
    static final double REACH = TO + HAND;

    private Arm() {}

    /**
     * Does it get hold of somebody, with nothing firm on the way?
     *
     * @param stands where it stands, and which way it reaches
     * @param who    where they stand
     */
    static boolean gets(Giant giant, Location stands, Location who) {
        double size = giant.size();
        Location shoulder = Giant.on(stands, size, 0, HIGH, FROM), middle = who.clone().add(0, 1, 0), hand = shoulder;
        for (double ahead = FROM; ahead <= TO; ahead++) {
            Location there = Giant.on(stands, size, 0, HIGH, ahead);
            // Nor does its hand stop in the middle of a wall and feel what is behind that
            if (there.distance(middle) < hand.distance(middle) && !giant.isWall(there.getBlockX(), there.getBlockY(), there.getBlockZ())) hand = there;
        }
        return hand.distance(middle) <= HAND * size && giant.wall(shoulder, hand) == null && giant.wall(hand, middle) == null;
    }
}
