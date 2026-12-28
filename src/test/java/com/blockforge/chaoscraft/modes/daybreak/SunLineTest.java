package com.blockforge.chaoscraft.modes.daybreak;

import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Where the sun is at each time of the day. */
class SunLineTest {
    private static void points(double angle, double x, double y) {
        Vector way = SunLine.toSun(angle);
        assertEquals(x, way.getX(), 1e-9);
        assertEquals(y, way.getY(), 1e-9);
        assertEquals(0, way.getZ(), 1e-9);
    }

    @Test
    void itComesUpInTheEastAndSetsInTheWest() {
        points(-90, 1, 0);
        points(0, 0, 1);
        points(90, -1, 0);
        points(-45, Math.sqrt(0.5), Math.sqrt(0.5));
    }
}
