package com.blockforge.chaoscraft.modes.daybreak;

import org.bukkit.util.Vector;

/** Where the sun is. It goes from east (+X) over the top to west (-X), and never to the north or south. */
final class SunLine {
    private SunLine() {}

    /**
     * The way to the sun, one block long.
     *
     * @param angle degrees past noon, as {@link com.blockforge.chaoscraft.api.sky.SkyClock#angle()} gives it: -90 sunrise, 0 noon, 90 sunset
     */
    static Vector toSun(double angle) {
        double turned = Math.toRadians(angle);
        return new Vector(-Math.sin(turned), Math.cos(turned), 0);
    }
}
