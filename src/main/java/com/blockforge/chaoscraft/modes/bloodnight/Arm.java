package com.blockforge.chaoscraft.modes.bloodnight;

import org.bukkit.Location;

/** Its arm when it reaches into a hole: straight ahead and close to the ground. */
final class Arm {
    /** From its shoulder to the end of its claws, and how high above its feet that is, in blocks at its usual size. */
    private static final double FROM = 1.5, TO = 9.5, HIGH = 1.8;
    /** So far around its hand it feels somebody. */
    private static final double HAND = 3;
    /** From here to there above their feet there is something of them it can get hold of, in blocks. */
    private static final double LEGS = 0.4, HEAD = 1.6;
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
        Location shoulder = Giant.on(stands, size, 0, HIGH, FROM), hand = shoulder;
        // The closest part of them, or it would not get at anybody who is further down when it is small
        Location part = who.clone();
        part.setY(Math.clamp(shoulder.getY(), who.getY() + LEGS, who.getY() + HEAD));
        for (double ahead = FROM; ahead <= TO; ahead++) {
            Location there = Giant.on(stands, size, 0, HIGH, ahead);
            // Nor does its hand stop in the middle of a wall and feel what is behind that
            if (there.distance(part) < hand.distance(part) && !giant.isWall(there.getBlockX(), there.getBlockY(), there.getBlockZ())) hand = there;
        }
        return hand.distance(part) <= HAND * size && giant.wall(shoulder, hand) == null && giant.wall(hand, part) == null;
    }
}
