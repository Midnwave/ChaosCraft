package com.blockforge.chaoscraft.api.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PercentDamageTest {

    @Test
    void unarmouredPlayerTakesTheFullShare() {
        double raw = PercentDamage.raw(20, 18);
        assertEquals(3.6, PercentDamage.after(raw, 1.0, 0.5), 1e-9);
    }

    @Test
    void armourCountsForHalf() {
        // Gear that would normally block 80% blocks 40%
        assertEquals(10 * 0.6, PercentDamage.after(10, 0.2, 0.5), 1e-9);
        assertEquals(10 * 0.2, PercentDamage.after(10, 0.2, 1.0), 1e-9);
        assertEquals(10, PercentDamage.after(10, 0.2, 0.0), 1e-9);
    }

    @Test
    void healthDoesNotChangeHowManyHitsItTakes() {
        double small = PercentDamage.after(PercentDamage.raw(20, 18), 1, 0.5);
        double big = PercentDamage.after(PercentDamage.raw(200, 18), 1, 0.5);
        assertEquals(20 / small, 200 / big, 1e-9);
    }

    @Test
    void aHitIsAsBigAsItIsSetTo() {
        assertEquals(18, PercentDamage.after(PercentDamage.raw(20, 90), 1, 0.5), 1e-9);
        assertEquals(60, PercentDamage.after(PercentDamage.raw(20, 300), 1, 0.5), 1e-9);
    }

    @Test
    void weaknessStillCountsInFull() {
        assertTrue(PercentDamage.after(4, 1.5, 0.5) > 4);
    }
}
