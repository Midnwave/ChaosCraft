package com.blockforge.chaoscraft.api.rig;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HitPairTest {
    private static Hit ring(float radius) {
        return new Hit.Ring(0, 0, radius, 0.5f, 0, 0.6f);
    }

    /** Or the ring left behind would seem to have swept everyone between the two. */
    @Test
    void theRingThatStaysIsNotMatchedWithTheOneThatLeft() {
        Hit[] earlier = HitMath.pair(List.of(ring(3.5f)), List.of(ring(8), ring(3)));
        assertEquals(ring(3), earlier[0]);
    }

    @Test
    void aNewRingHasNothingToSweepFrom() {
        Hit[] earlier = HitMath.pair(List.of(ring(0), ring(4.5f)), List.of(ring(4)));
        assertNull(earlier[0]);
        assertEquals(ring(4), earlier[1]);
    }
}
