package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.timer.ModeTimer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** When the song starts, and where the sun is over a round. */
class SunTimesTest {
    private static final SunTimes USUAL = new SunTimes(4000, 240, 11400, 1200, 23100, 12900);

    @Test
    void theIntroOfTheSongIsOverExactlyAtSunrise() {
        int started = -1;
        for (int left = USUAL.prepare(); left >= 0 && started < 0; left--) {
            if (USUAL.songBy(left)) started = left;
        }
        assertEquals(12 * 20, started);
    }

    @Test
    void theSunIsHighestHalfwayAndDownAtTheEnd() {
        assertEquals(23100, USUAL.dayTime(0), 0.001);
        assertEquals(24000 + 6000, USUAL.dayTime(11400 / 2.0), 0.001, "noon at 4:45");
        assertEquals(24000 + 12900, USUAL.dayTime(11400), 0.001);
        assertEquals(24000 + 12900, USUAL.dayTime(99999), 0.001, "it stays down");
        assertEquals(USUAL.dayTime(501) - USUAL.dayTime(500), USUAL.daySpeed(), 1e-6);
    }

    @Test
    void theNightNeverRushesAndEndsBeforeSunrise() {
        for (int prepare : new int[]{300, 1200, 4000, 72000}) {
            SunTimes times = new SunTimes(prepare, 240, 11400, 1200, 23100, 12900);
            assertTrue(times.nightSpeed() > 0 && times.nightSpeed() <= 2, prepare + " ticks");
            assertTrue(times.nightTime(prepare + 240) >= 18000, "dark at the start, also with the music's intro before it");
            assertTrue(times.nightTime(0) < 23100, "still dark at the end");
        }
    }

    /** The start commands can have a time of their own in them. */
    @Test
    void aDayOfAnotherLengthIsStillAWholeDay() {
        SunTimes shorter = USUAL.lasting(6000);
        assertEquals(4800, shorter.lastMinute());
        assertEquals(USUAL.dayTime(11400), shorter.dayTime(6000), 1e-6);
        assertEquals(USUAL.prepare(), shorter.prepare());
        assertEquals(500, USUAL.lasting(1000).last(), "the last minute is never more than half of it");
    }

    @Test
    void theClockReadsLikeATimerAndCanBeReadBack() {
        assertEquals("3:20", SunTimes.clock(4000));
        assertEquals("3:20", SunTimes.clock(3981));
        assertEquals("3:19", SunTimes.clock(3980));
        assertEquals("0:01", SunTimes.clock(1));
        assertEquals("0:00", SunTimes.clock(0));
        assertEquals("9:30", SunTimes.clock(11400));
        assertEquals(570, ModeTimer.parseTime(SunTimes.clock(11400)), "startmodetimer takes it");
    }
}