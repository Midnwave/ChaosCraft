package com.blockforge.chaoscraft.modes.daybreak;

import org.junit.jupiter.api.Test;

import java.util.function.IntBinaryOperator;

import static org.junit.jupiter.api.Assertions.*;

/** Lava has to stay under the ground everywhere, also where the ground is not flat. */
class LowGroundTest {
    private static final int BELOW = 6;

    /** Goes over a piece of land and looks whether lava could show anywhere up to 8 blocks to the side. */
    private static void staysUnder(IntBinaryOperator land) {
        LowGround low = new LowGround(land::applyAsInt);
        for (int x = -40; x < 40; x++) {
            for (int z = -40; z < 40; z++) {
                int lava = low.around(x, z) - BELOW;
                for (int side = -8; side <= 8; side++) {
                    assertTrue(lava <= land.applyAsInt(x + side, z) - BELOW, "at " + x + " " + z);
                    assertTrue(lava <= land.applyAsInt(x, z + side) - BELOW, "at " + x + " " + z);
                }
            }
        }
    }

    @Test
    void lavaFillsTheHeatBarFastButNotUpOnTheGround() {
        double shade = 100 / SunSetting.COOL_SECONDS.field().fallback(), above = SunSetting.LAVA_WARMTH.field().fallback();
        assertTrue(100 / (SunSetting.LAVA_HEAT.field().fallback() - shade) < 1, "in it the bar is full in less than a second");
        assertTrue(100 / (above * LowGround.warmth(1) - shade) < 5, "and right above it in a few");
        // Feet on the ground are one block over it
        assertTrue(above * LowGround.warmth(BELOW + 1) < shade / 2, "who stays up in the shade hardly feels it");
        int late = SunSetting.LAST_LAVA.field().fallback() > 0 ? (int) SunSetting.LAST_LAVA.field().fallback() + 1 : 1;
        assertTrue(above * LowGround.warmth(late) - shade < 2, "also in the last minute");
        assertEquals(0, LowGround.warmth(9));
    }

    @Test
    void onFlatLandItIsJustUnderTheGround() {
        LowGround low = new LowGround((x, z) -> 70);
        assertEquals(70, low.around(5, -13));
        staysUnder((x, z) -> 70);
    }

    @Test
    void onHillsAndCliffsItStaysUnderTheLowestPlaceNearby() {
        staysUnder((x, z) -> 80 + (int) (12 * Math.sin(x / 9.0) + 7 * Math.cos(z / 6.0)));
        staysUnder((x, z) -> x < 3 ? 63 : 140);
    }

    @Test
    void onAMountainItIsUnderTheMountainNotUnderTheSea() {
        LowGround low = new LowGround((x, z) -> x < 0 ? 63 : 180);
        assertEquals(180, low.around(60, 0));
        assertEquals(63, low.around(-60, 0));
    }

    @Test
    void theGroundIsRememberedAsItWas() {
        int[] height = {90};
        LowGround low = new LowGround((x, z) -> height[0]);
        assertEquals(90, low.around(0, 0));
        height[0] = 40;
        assertEquals(90, low.around(0, 0), "digging a hole does not take the lava down");
    }

    @Test
    void whatIsNotLoadedDoesNotCount() {
        LowGround low = new LowGround((x, z) -> x >= 16 ? LowGround.UNKNOWN : 75);
        assertEquals(75, low.around(15, 8));
        assertEquals(LowGround.UNKNOWN, low.around(200, 8));
    }
}