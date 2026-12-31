package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.Pauses.Rules;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** It never teleports all the time: 20 seconds between any two, and 30 to the same player, or 22, 16 and 10 when they got away from it. */
class PausesTest {
    private static final Rules RULES = new Rules(400, 600, 440, 320, 200);
    private static final UUID ONE = new UUID(0, 1), TWO = new UUID(0, 2);

    private final Pauses pauses = new Pauses();

    @Test
    void theFirstTimeIsAtOnce() {
        for (int grip = 0; grip <= 3; grip++) assertEquals(0, pauses.left(RULES, ONE, grip, 0));
    }

    @Test
    void thenNotToAnybodyAndNotToTheSamePlayer() {
        pauses.went(ONE, 100);
        assertEquals(600, pauses.left(RULES, ONE, 0, 100));
        assertEquals(400, pauses.left(RULES, TWO, 0, 100));
        assertEquals(1, pauses.left(RULES, TWO, 0, 499));
        assertEquals(0, pauses.left(RULES, TWO, 0, 500));
        assertEquals(200, pauses.left(RULES, ONE, 0, 500));
        assertEquals(0, pauses.left(RULES, ONE, 0, 700));
    }

    @Test
    void soonerToWhoeverGotAway() {
        pauses.went(ONE, 0);
        assertEquals(440, pauses.left(RULES, ONE, 1, 0));
        assertEquals(320, pauses.left(RULES, ONE, 2, 0));
        assertEquals(200, pauses.left(RULES, ONE, 3, 0));
        assertEquals(200, pauses.left(RULES, ONE, 9, 0));
        // And with that also sooner after somebody else
        assertEquals(400, pauses.left(RULES, TWO, 1, 0));
        assertEquals(320, pauses.left(RULES, TWO, 2, 0));
    }

    /** In a whole chase it always comes as soon as it may, to whoever it may. */
    @Test
    void theyAreNeverCloserTogetherThanThat() {
        int last = -1000, lastOne = -1000, times = 0;
        for (int age = 0; age < 4800; age++) {
            UUID who = age % 7 < 4 ? ONE : TWO;
            if (pauses.left(RULES, who, 0, age) > 0) continue;
            assertTrue(age - last >= RULES.any(0), "only " + (age - last) + " ticks after the last one");
            if (who.equals(ONE)) {
                assertTrue(age - lastOne >= RULES.same(0), "only " + (age - lastOne) + " ticks after the last one to the same player");
                lastOne = age;
            }
            pauses.went(who, age);
            last = age;
            times++;
        }
        assertTrue(times >= 8 && times <= 12, "it came " + times + " times");
    }
}
