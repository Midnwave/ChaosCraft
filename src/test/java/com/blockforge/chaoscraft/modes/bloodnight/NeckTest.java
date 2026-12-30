package com.blockforge.chaoscraft.modes.bloodnight;

import org.bukkit.Location;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Where the giant looks. */
class NeckTest {
    private static final Location EYES = new Location(null, 0, 70, 0);

    private static Location at(double x, double y, double z) {
        return new Location(null, x, y, z);
    }

    /** After enough ticks for anything. */
    private static Neck looking(float body, Location what, double looks) {
        Neck neck = new Neck(body);
        for (int i = 0; i < 100; i++) neck.turn(body, EYES, what, looks);
        return neck;
    }

    @Test
    void looksAtThem() {
        // South is 0, west is 90
        assertEquals(0, looking(0, at(0, 70, 20), 1).yaw(), 0.1);
        assertEquals(45, looking(0, at(-20, 70, 20), 1).yaw(), 0.1);
        assertEquals(-45, looking(0, at(20, 70, 20), 1).yaw(), 0.1);
        assertEquals(-35, looking(0, at(0, 120, 20), 1).pitch(), 0.1, "it cannot look higher than its neck lets it");
        assertEquals(45, looking(0, at(0, 50, 20), 1).pitch(), 0.1);
    }

    @Test
    void cannotLookBehindItself() {
        assertEquals(Neck.SIDE, looking(0, at(-20, 70, -5), 1).yaw(), 0.1);
        assertEquals(-Neck.SIDE, looking(0, at(20, 70, -5), 1).yaw(), 0.1);
        assertEquals(90 + Neck.SIDE / 2, looking(90, at(-5, 70, -20), 0.5).yaw(), 1);
    }

    @Test
    void looksAheadWhenThereIsNothingToSee() {
        Neck neck = looking(120, at(-20, 60, 20), 1);
        for (int i = 0; i < 100; i++) assertEquals(0, neck.turn(120, EYES, null, 1));
        assertEquals(120, neck.yaw(), 0.1);
        assertEquals(0, neck.pitch(), 0.1);
        // The same when it is busy with something else
        assertEquals(120, looking(120, at(-20, 60, 20), 0).yaw(), 0.1);
    }

    @Test
    void turnsTheShortWayAndNotAtOnce() {
        Neck neck = new Neck(170);
        float last = neck.yaw();
        // To the other side of north, where the numbers begin again
        for (int i = 0; i < 40; i++) {
            float side = neck.turn(170, EYES, at(10, 70, -20), 1);
            assertTrue(side > 0 && side < 60, "it is " + side + " to its side");
            float step = neck.yaw() - last;
            assertTrue(step >= 0 && step < 40, "it turned by " + step + " in one tick");
            last = neck.yaw();
        }
        assertEquals(170 + 36.6, last, 0.2);
    }
}
