package com.blockforge.chaoscraft.modes.doom;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LavaSweepTest {

    /** A layer must be covered exactly once, however the tick budgets cut it up. */
    @Test
    void squaresCoverTheLayerOnce() {
        checkLayer(-21, 5, 19, 47);
        checkLayer(0, 0, 15, 15);
        checkLayer(-16, -1, -16, 16);
        checkLayer(100, -200, 163, -150);
        checkLayer(7, 7, 7, 7);
    }

    private static void checkLayer(int minX, int minZ, int maxX, int maxZ) {
        LavaSweep.Squares cursor = new LavaSweep.Squares(minX, minZ, maxX, maxZ);
        Random random = new Random(1);
        for (int layer = 0; layer < 2; layer++) {
            Set<String> seen = new HashSet<>();
            Set<String> squares = new HashSet<>();
            String square = "";
            boolean done = false;
            while (!done) {
                int run = cursor.run(random.nextInt(40) + 1);
                assertTrue(run > 0);
                int x = cursor.x(), z = cursor.z();
                // Once a square is left, it is never returned to
                String now = (x >> 4) + "," + (z >> 4);
                if (!now.equals(square)) assertTrue(squares.add(now), "square filled in two goes");
                square = now;
                assertEquals(x >> 4, (x + run - 1) >> 4);
                for (int i = 0; i < run; i++) {
                    assertTrue(x + i >= minX && x + i <= maxX && z >= minZ && z <= maxZ);
                    assertTrue(seen.add((x + i) + "," + z), "visited twice");
                }
                done = cursor.advance(run);
            }
            assertEquals((maxX - minX + 1) * (maxZ - minZ + 1), seen.size());
            assertEquals(minX, cursor.x());
            assertEquals(minZ, cursor.z());
        }
    }

    @Test
    void aRiseAddsUpToBlocksPerRise() {
        int[][] settings = {{1000, 20}, {1000, 7}, {5, 20}, {1, 1}, {40000, 1}};
        for (int[] setting : settings) {
            int placed = 0;
            for (int tick = 0; tick < setting[1]; tick++) {
                int now = LavaSweep.positionsThisTick(setting[0], setting[1], tick, placed);
                assertTrue(now >= 0 && now <= setting[0] / setting[1] + 1);
                placed += now;
            }
            assertEquals(setting[0], placed);
        }
    }
}
