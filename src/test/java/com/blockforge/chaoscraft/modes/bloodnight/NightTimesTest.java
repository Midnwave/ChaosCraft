package com.blockforge.chaoscraft.modes.bloodnight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NightTimesTest {
    private static final NightTimes NIGHT = new NightTimes(300, 3000, 40, 5000);
    private static final double LEAST = BloodSetting.CHASE_LEAST.field().fallback();

    @Test
    void thePartsComeOneAfterTheOther() {
        assertEquals(Phase.STEALTH, NIGHT.at(0));
        assertEquals(Phase.STEALTH, NIGHT.at(2999));
        assertEquals(Phase.SILENCE, NIGHT.at(3000));
        assertEquals(Phase.CHASE, NIGHT.at(3040));
        assertEquals(Phase.CHASE, NIGHT.at(8039));
        assertEquals(Phase.OVER, NIGHT.at(8040));
        for (Phase phase : Phase.values()) if (phase != Phase.WARNING) assertEquals(phase, NIGHT.at(NIGHT.start(phase)));
    }

    @Test
    void theTimerIsWholeSecondsAndTheSongsAreNotCutShort() {
        NightTimes times = new NightTimes(300, 2941, 40, 4925).whole();
        assertEquals(0, times.length() % 20);
        assertEquals(2941, times.stealth());
        assertTrue(times.chase() >= 4925 && times.chase() < 4945);
        assertEquals(NIGHT, NIGHT.whole());
    }

    @Test
    void anotherTimeOnTheTimerChangesTheChase() {
        NightTimes longer = NIGHT.lasting(10_000, LEAST);
        assertEquals(3000, longer.stealth());
        assertEquals(10_000, longer.length());
        for (int length : new int[]{200, 1000, 3000, 4000}) {
            NightTimes shorter = NIGHT.lasting(length, LEAST);
            assertEquals(length, shorter.length());
            assertTrue(shorter.stealth() > 0 && shorter.chase() >= length * 0.29, "there is always a chase: " + shorter);
        }
    }

    /** A night without silence goes right from one song to the other. */
    @Test
    void thereNeedNotBeASilence() {
        NightTimes times = new NightTimes(300, 3000, 0, 5000);
        assertEquals(Phase.STEALTH, times.at(2999));
        assertEquals(Phase.CHASE, times.at(3000));
    }

    @Test
    void theClockIsWhatTheTimerCommandReads() {
        assertEquals("6:42", NightTimes.clock(8040));
        assertEquals("1:05", NightTimes.clock(1281));
        assertEquals("0:00", NightTimes.clock(0));
        assertEquals("0:00", NightTimes.clock(-5));
    }
}
