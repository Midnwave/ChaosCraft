package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.Grip.Rules;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Whoever gets away from the giant is remembered, up to three times. */
class GripTest {
    private static final Rules RULES = new Rules(3, 60, 200);
    private static final UUID ONE = new UUID(0, 1), TWO = new UUID(0, 2);

    private final Grip grip = new Grip();
    private int age;

    @BeforeEach
    void begin() {
        age = 0;
    }

    /** It is after somebody for so many ticks. @return after how many of them they got away, or -1 when they did not */
    private int follows(UUID who, double distance, boolean sees, int ticks) {
        for (int i = 1; i <= ticks; i++) if (grip.follow(RULES, who, distance, sees, age++)) return i;
        return -1;
    }

    @Test
    void sixtyBlocksAreEnough() {
        assertEquals(-1, follows(ONE, 10, true, 50));
        assertEquals(-1, follows(ONE, 59, true, 50));
        assertEquals(1, follows(ONE, 61, true, 50));
        assertEquals(1, grip.level(ONE));
        assertEquals(0, grip.level(TWO));
        // That was it, however long they stay away
        assertEquals(-1, follows(ONE, 90, false, 2000));
    }

    @Test
    void soAreTenSecondsOutOfItsSight() {
        follows(ONE, 10, true, 20);
        assertEquals(-1, follows(ONE, 20, false, 199));
        assertEquals(-1, follows(ONE, 20, true, 1));
        assertEquals(200, follows(ONE, 40, false, 400));
    }

    /** Nobody gets away from it who never had it on their heels. */
    @Test
    void whoeverWasFarAwayAllTheTimeDidNotGetAway() {
        assertEquals(-1, follows(ONE, 80, false, 1000));
        assertEquals(-1, follows(ONE, 45, false, 1000));
        assertFalse(grip.leave(RULES, age));
        assertEquals(0, grip.level(ONE));
    }

    @Test
    void itAlsoRemembersWhoItLeavesForSomebodyElse() {
        follows(ONE, 10, true, Grip.HAD + 1);
        assertTrue(grip.leave(RULES, age));
        follows(TWO, 10, true, Grip.HAD / 2);
        assertFalse(grip.leave(RULES, age), "it was hardly after them at all");
        assertFalse(grip.leave(RULES, age), "it is not after anybody");
        assertEquals(1, grip.level(ONE));
        assertEquals(0, grip.level(TWO));
    }

    @Test
    void itRemembersNobodyMoreThanThreeTimes() {
        int times = 0;
        for (int i = 0; i < 10; i++) {
            follows(ONE, 10, true, Grip.AGAIN);
            if (follows(ONE, 70, false, 5) > 0) times++;
        }
        assertEquals(3, times);
        assertEquals(3, grip.level(ONE));
    }

    /** Going back and forth over the line does not count each time. */
    @Test
    void notTwiceInAShortTime() {
        follows(ONE, 10, true, 20);
        assertEquals(1, follows(ONE, 61, true, 10));
        follows(ONE, 10, true, 20);
        assertEquals(-1, follows(ONE, 61, true, 10));
        assertEquals(1, grip.level(ONE));
    }

    /** After a hit it goes away by itself, which is nothing they have managed. */
    @Test
    void aRestIsNoWayToGetAway() {
        follows(ONE, 10, true, 20);
        grip.rests();
        age += 500;
        assertEquals(-1, follows(ONE, 45, false, 1000));
        assertEquals(0, grip.level(ONE));
        // As soon as it has them again it counts as before
        follows(ONE, 10, true, 20);
        assertEquals(200, follows(ONE, 40, false, 400));
    }

    @Test
    void whoeverNeverHelpedBeginsWithOne() {
        grip.begin(RULES, ONE);
        grip.begin(RULES, ONE);
        assertEquals(1, grip.level(ONE));
        grip.begin(new Rules(0, 60, 200), TWO);
        assertEquals(0, grip.level(TWO), "it is turned off");
    }
}
