package com.blockforge.chaoscraft.api.dodge;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Simple attacks come up as often as asked, however many of each kind a mode has. */
class MixTest {

    @Test
    void simpleAttacksComeUpAsOftenAsAsked() {
        // 40 simple ones among 65 others, then the same with half of the simple ones resting
        for (double simple : new double[]{40, 20, 3}) {
            double scaled = simple * Mix.simpleScale(simple, 65, 1.8);
            assertEquals(1.8, scaled / 65, 1e-9);
        }
    }

    @Test
    void withOnlyOneKindToChooseFromNothingChanges() {
        assertEquals(1, Mix.simpleScale(40, 0, 1.8));
        assertEquals(1, Mix.simpleScale(0, 65, 1.8));
    }

    @Test
    void noneMeansNone() {
        assertEquals(0, Mix.simpleScale(40, 65, 0));
        assertEquals(0, Mix.simpleScale(40, 0, 0));
    }
}