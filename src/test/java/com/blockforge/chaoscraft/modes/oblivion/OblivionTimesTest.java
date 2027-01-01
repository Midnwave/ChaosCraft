package com.blockforge.chaoscraft.modes.oblivion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** When the song begins, how long it lasts, and when it laughs. */
class OblivionTimesTest {

    @Test
    void theSongBeginsSixSecondsBeforeTheTriggerSoundIsOver() {
        OblivionTimes times = OblivionTimes.of(0, 53.504, 6, 0, 246.2537, 20, 1.5, 5);
        assertEquals(950, times.trigger(), "47.5 seconds");
        assertEquals(247 * 20, times.length(), "the timer only knows whole seconds, and cuts nothing off");
        assertEquals("4:07", OblivionTimes.clock(times.length()));
        assertEquals(400, times.line());
        assertEquals(30, times.laugh());
        assertEquals(100, times.answer());
    }

    @Test
    void whatIsSetCountsMoreThanTheSounds() {
        OblivionTimes times = OblivionTimes.of(60, 53.504, 6, 90.2, 246.2537, 0, 0, 2);
        assertEquals(1200, times.trigger());
        assertEquals(91 * 20, times.length());
        assertEquals(0, times.line());
        assertEquals(new OblivionTimes(1200, 600, 0, 0, 40), times.lasting(600));
    }

    @Test
    void itGoesOnWithoutTheSoundsToo() {
        OblivionTimes times = OblivionTimes.of(0, 0, 6, 0, 0, 20, 1.5, 5);
        assertEquals(950, times.trigger());
        assertTrue(times.length() > 200 * 20);
        assertEquals(20, OblivionTimes.of(0, 4, 6, 0, 0, 20, 1.5, 5).trigger(), "a very short sound still leaves a moment");
    }

    @Test
    void theClockCountsASecondThatHasBegun() {
        assertEquals("0:00", OblivionTimes.clock(0));
        assertEquals("0:01", OblivionTimes.clock(1));
        assertEquals("0:10", OblivionTimes.clock(200));
        assertEquals("1:05", OblivionTimes.clock(1281));
        assertEquals("0:00", OblivionTimes.clock(-50));
    }
}
