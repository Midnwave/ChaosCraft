package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.modes.daybreak.Grudge.Anger;
import com.blockforge.chaoscraft.modes.daybreak.SunFace.Look;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** What the sun has against who repairs. */
class GrudgeTest {
    private static final double REPAIR = SunSetting.ANGER_REPAIR.field().fallback(), KEEPS = SunSetting.ANGER_KEEPS.field().fallback();
    private static final double A_SECOND = Grudge.FULL / SunSetting.ANGER_FADES.field().fallback();

    @Test
    void eachRepairMakesItAngrierAndItStrikesBackAtEveryQuarter() {
        Anger anger = new Anger();
        int struck = 0;
        double last = 0;
        for (int i = 0; i < 16; i++) {
            if (anger.add(REPAIR, KEEPS)) struck++;
            assertTrue(anger.points() > last);
            last = anger.points();
        }
        assertEquals(96, last, 1e-9);
        assertEquals(3, struck, "at 25, 50 and 75");
        assertTrue(anger.add(REPAIR, KEEPS), "when it is full");
        assertTrue(anger.add(REPAIR, KEEPS), "and then every time");
        assertEquals(1, anger.share());
        assertFalse(anger.add(0, KEEPS), "a switched off repair is no reason");
    }

    @Test
    void itCalmsDownButNeverForgetsAllOfIt() {
        Anger anger = new Anger();
        for (int i = 0; i < 10; i++) anger.add(REPAIR, KEEPS);
        double before = anger.points();
        anger.calm(A_SECOND * 10);
        assertEquals(before - A_SECOND * 10, anger.points(), 1e-9);
        anger.calm(1000);
        assertEquals(10 * REPAIR * KEEPS, anger.points(), 1e-9);
        // The more they have done all day, the angrier it stays
        for (int i = 0; i < 1000; i++) anger.add(REPAIR, KEEPS);
        anger.calm(1000);
        assertEquals(70, anger.points(), 1e-9);

        Anger forgiving = new Anger();
        forgiving.add(50, 0);
        forgiving.calm(1000);
        assertEquals(0, forgiving.points());
    }

    /** Somebody who mends now and then gets by, somebody who never stops does not. */
    @Test
    void aFewRepairsAreFineAndMendingWithoutABreakIsNot() {
        Anger careful = new Anger(), busy = new Anger();
        for (int second = 0; second < 300; second++) {
            if (second % 20 == 0) careful.add(REPAIR, KEEPS);
            if (second % 4 == 0) busy.add(REPAIR, KEEPS);
            careful.calm(A_SECOND);
            busy.calm(A_SECOND);
            assertTrue(careful.share() < 0.5, "at second " + second);
        }
        assertTrue(busy.share() > 0.9);
    }

    @Test
    void itsEyeOpensTheAngrierItIs() {
        assertEquals(Look.SUN, Grudge.look(0, 0, 50));
        assertEquals(Look.SUN, Grudge.look(0.4, 0, 50));
        assertEquals(Look.EYE_NARROW, Grudge.look(0.5, 0, 50));
        assertEquals(Look.EYE_HALF, Grudge.look(0.8, 0, 50));
        assertEquals(Look.EYE_OPEN, Grudge.look(1, 0, 50));
        assertEquals(Look.EYE_SHUT, Grudge.look(1, 0, 110), "it blinks");
        assertEquals(Look.EYE_OPEN, Grudge.look(0.06, 20, 50), "it looks at who has just mended something");
    }
}
