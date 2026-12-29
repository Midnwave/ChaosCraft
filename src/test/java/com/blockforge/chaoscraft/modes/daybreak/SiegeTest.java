package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.modes.daybreak.Siege.Rules;
import com.blockforge.chaoscraft.modes.daybreak.Siege.Stay;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The longer somebody stays in one place, the more of the sun they get there. */
class SiegeTest {
    private static final Rules RULES = new Rules(60, 180, 16, 120);

    private static void pass(Stay stay, int seconds, double x, boolean seen, boolean closed) {
        for (int i = 0; i < seconds * 2; i++) stay.pass(0.5, x, 0, seen, closed, RULES);
    }

    @Test
    void itGetsWorseTheLongerTheyStay() {
        Stay stay = new Stay();
        pass(stay, 60, 0, true, false);
        assertEquals(0, stay.share());
        assertEquals(0, stay.step());
        pass(stay, 1, 0, true, false);
        assertEquals(1, stay.step());
        // Walking around in there does not help
        for (int i = 0; i < 178; i++) stay.pass(0.5, i % 2 == 0 ? -7 : 7, 5, true, false, RULES);
        assertEquals(0.5, stay.share(), 1e-9);
        assertEquals(2, stay.step());
        pass(stay, 500, 0, true, false);
        assertEquals(1, stay.share());
        assertEquals(3, stay.step());
    }

    @Test
    void aStepOutOfTheDoorAndBackDoesNotHelpButStayingAwayDoes() {
        Stay stay = new Stay();
        pass(stay, 400, 0, true, false);
        pass(stay, 5, 17, true, false);
        assertEquals(0, stay.share(), "there it is new");
        pass(stay, 1, 2, true, false);
        // Five seconds of 120 are forgotten, and one more has gone by
        assertEquals((240 - 10 + 1 - 60) / 180.0, stay.share(), 1e-9, "it still knows the old place");
        pass(stay, 60, 300, true, false);
        pass(stay, 1, 0, true, false);
        assertEquals((231 - 120 + 1 - 60) / 180.0, stay.share(), 1e-9);
        pass(stay, 60, 300, true, false);
        pass(stay, 1, 0, true, false);
        assertEquals(0, stay.share());
    }

    @Test
    void aHouseThatIsShutIsOnePlaceHoweverBigItIs() {
        Stay shut = new Stay(), open = new Stay();
        for (int i = 0; i < 1000; i++) {
            shut.pass(0.5, i % 100, 0, true, true, RULES);
            open.pass(0.5, i, 0, true, false, RULES);
        }
        assertEquals(1, shut.share());
        assertEquals(0, open.share(), "who keeps moving is never found");
        // Out of the door the house is still where they were last
        pass(shut, 5, 99, true, false);
        assertEquals(1, shut.share());
        pass(shut, 5, 140, true, false);
        assertEquals(0, shut.share());
    }

    @Test
    void behindCloudsItLearnsNothingButGoesOnForgetting() {
        Stay stay = new Stay();
        pass(stay, 150, 0, true, false);
        assertEquals(0.5, stay.share(), 1e-9);
        pass(stay, 25, 0, false, false);
        assertEquals(0.5, stay.share(), 1e-9, "sitting there while it is hidden changes nothing");
        pass(stay, 25, 100, false, false);
        pass(stay, 1, 0, false, false);
        assertEquals((150 - 50 - 60) / 180.0, stay.share(), 1e-9, "being away does");
    }
}