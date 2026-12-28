package com.blockforge.chaoscraft.modes.daybreak;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** When the clouds hide the sun. */
class ShadeBreaksTest {
    private static final double LAST_MINUTE = 510 * 20;

    @Test
    void theyAreSpreadEvenlyAndNoonStaysBare() {
        ShadeBreaks breaks = new ShadeBreaks(4, 25 * 20, LAST_MINUTE);
        int seen = 0, shaded = 0, last = -1;
        for (int tick = 0; tick < 570 * 20; tick++) {
            int now = breaks.at(tick);
            if (now >= 0) {
                shaded++;
                assertTrue(tick < LAST_MINUTE, "none in the last minute");
                assertTrue(breaks.left(tick) > 0 && breaks.left(tick) <= 500);
            } else {
                assertEquals(0, breaks.left(tick));
            }
            if (now >= 0 && now != last) {
                assertEquals(seen++, now, "one after another");
            }
            last = now;
        }
        assertEquals(4, seen);
        assertEquals(4 * 500, shaded, 4);
        assertEquals(-1, breaks.at(285 * 20), "the sun is out at noon");
        assertEquals(-1, breaks.at(0), "and at sunrise");
    }

    @Test
    void theyNeverRunIntoEachOther() {
        ShadeBreaks breaks = new ShadeBreaks(20, 300 * 20, LAST_MINUTE);
        for (int i = 0; i + 1 < 20; i++) {
            double end = breaks.start(i) + breaks.ticks();
            assertTrue(end < breaks.start(i + 1), "sun between " + i + " and the next");
            assertEquals(-1, breaks.at((end + breaks.start(i + 1)) / 2));
        }
        assertTrue(breaks.start(0) > 0);
    }

    @Test
    void thereCanBeNone() {
        ShadeBreaks breaks = new ShadeBreaks(0, 500, LAST_MINUTE);
        for (int tick = 0; tick < 12000; tick += 50) assertEquals(-1, breaks.at(tick));
    }
}
