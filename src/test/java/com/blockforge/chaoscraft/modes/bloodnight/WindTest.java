package com.blockforge.chaoscraft.modes.bloodnight;

import org.bukkit.Location;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** Which way the wind blows, and what it takes along. */
class WindTest {
    private final Wind wind = new Wind(new Random(4));

    private static Location at(double x, double z) {
        return new Location(null, x, 64, z);
    }

    @Test
    void itTakesTheirSmellOneWay() {
        // To the south
        wind.turn(0);
        assertTrue(wind.carries(at(0, 0), at(0, 20), 35));
        assertTrue(wind.carries(at(0, 0), at(10, 20), 35), "a little to the side");
        assertFalse(wind.carries(at(0, 0), at(20, 20), 35), "too far to the side");
        assertFalse(wind.carries(at(0, 0), at(0, -20), 35), "it is on the other side");
        // To the west
        wind.turn(90);
        assertTrue(wind.carries(at(0, 0), at(-20, 0), 35));
        assertFalse(wind.carries(at(0, 0), at(20, 0), 35));
        assertTrue(wind.carries(at(0, 0), at(20, 0), 180), "all around");
    }

    @Test
    void itTurnsEveryNowAndThen() {
        double before = wind.way();
        int turns = 0;
        for (int age = 0; age <= 20 * 100; age += 5) {
            if (!wind.tick(age, 700)) {
                assertEquals(before, wind.way());
                continue;
            }
            turns++;
            double by = Math.abs(wind.way() - before);
            assertTrue(Math.min(by, 360 - by) >= 59.9, "somebody has to notice that");
            assertTrue(wind.way() >= 0 && wind.way() < 360);
            before = wind.way();
        }
        assertEquals(2, turns);
        for (int age = 0; age < 20_000; age += 5) assertFalse(wind.tick(age, 0), "never");
    }
}
