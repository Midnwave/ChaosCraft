package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.Knees.Sound;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** For how long somebody can sneak around: 20 seconds here, then a crack every 2 seconds until they have had 3 seconds of rest. */
class KneesTest {
    private static final int EVERY = Senses.EVERY;

    private final Knees knees = new Knees();

    /** @return each sound with the second it comes in */
    private List<String> creeps(boolean creeps, double seconds) {
        List<String> heard = new ArrayList<>();
        for (int age = EVERY; age <= seconds * 20; age += EVERY) {
            Sound sound = knees.tick(creeps, EVERY, 400, 40, 60);
            if (sound != Sound.NONE) heard.add(sound + " " + age / 20.0);
        }
        return heard;
    }

    @Test
    void theyCanHearItComing() {
        assertEquals(List.of("SOON 16.0", "CRACK 20.0", "CRACK 22.0", "CRACK 24.0"), creeps(true, 25));
    }

    @Test
    void aShortRestHelps() {
        assertEquals(List.of("SOON 16.0"), creeps(true, 19));
        assertEquals(List.of(), creeps(false, 3));
        assertEquals(List.of("SOON 16.0"), creeps(true, 19));
    }

    @Test
    void stoppingForAMomentDoesNot() {
        creeps(true, 15);
        assertEquals(List.of(), creeps(false, 2));
        assertEquals(List.of("SOON 1.0", "CRACK 5.0"), creeps(true, 6));
        // Not even when they do that again and again
        assertEquals(List.of(), creeps(false, 2));
        assertEquals(List.of("CRACK 1.0"), creeps(true, 1));
        assertEquals(List.of(), creeps(false, 2.75));
        assertEquals(List.of("CRACK 2.0"), creeps(true, 2));
    }
}
