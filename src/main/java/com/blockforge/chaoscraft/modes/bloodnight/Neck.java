package com.blockforge.chaoscraft.modes.bloodnight;

import org.bukkit.Location;

/** Turns the giant's head to something, as far and as fast as its neck lets it. */
final class Neck {
    /** How far it goes to each side, up and down, in degrees. */
    static final float SIDE = 70;
    private static final float UP = -35, DOWN = 55;
    /** How fast it is at least, in degrees a tick. The further it has to go the faster it is. */
    private static final float TURNS = 12;

    private float yaw, pitch;

    Neck(float yaw) {
        this.yaw = yaw;
    }

    /**
     * One tick of it.
     *
     * @param body  the way its body stands
     * @param what  what it looks at, or null for straight ahead
     * @param looks how far it can turn right now, from 0 to 1
     * @return how far to the side of its body that is, in degrees
     */
    float turn(float body, Location eyes, Location what, double looks) {
        float side = 0, down = 0;
        if (what != null) {
            double dx = what.getX() - eyes.getX(), dy = what.getY() - eyes.getY(), dz = what.getZ() - eyes.getZ();
            side = around((float) Math.toDegrees(Math.atan2(-dx, dz)) - body);
            down = Math.clamp((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), UP, DOWN);
        }
        yaw += slowly(around(body + Math.clamp(side, -SIDE, SIDE) * (float) looks - yaw));
        pitch += slowly(down * (float) looks - pitch);
        return side;
    }

    float yaw() {
        return yaw;
    }

    float pitch() {
        return pitch;
    }

    private static float slowly(float off) {
        float most = TURNS + Math.abs(off) / 4;
        return Math.clamp(off, -most, most);
    }

    private static float around(float degrees) {
        return degrees - 360 * (float) Math.floor((degrees + 180) / 360);
    }
}
