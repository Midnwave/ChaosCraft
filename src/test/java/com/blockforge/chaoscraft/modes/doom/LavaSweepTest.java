package com.blockforge.chaoscraft.modes.doom;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LavaSweepTest {

    /** Cleanup must reach every block of its box, however its ticks cut it up. */
    @Test
    void boxVisitsEveryBlockOnce() {
        checkBox(-21, -68, 5, 19, -30, 47);
        checkBox(0, 0, 0, 15, 15, 15);
        checkBox(-16, -1, -1, -16, 0, 16);
        checkBox(100, 60, -200, 163, 97, -150);
    }

    private static void checkBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        LavaSweep.Box box = new LavaSweep.Box(minX, minY, minZ, maxX, maxY, maxZ);
        Set<String> seen = new HashSet<>();
        Random random = new Random(1);
        int highestSection = minY >> 4;
        while (!box.done()) {
            assertTrue(box.sectionY() >= highestSection, "lower sections come first");
            highestSection = box.sectionY();
            int size = box.size();
            // A "tick" that stops part way through the slice
            for (int i = random.nextInt(900) + 1; i > 0 && box.offset() < size; i--) {
                int x = box.x(), y = box.y(), z = box.z();
                assertTrue(x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ);
                assertEquals(box.chunkX(), x >> 4);
                assertEquals(box.chunkZ(), z >> 4);
                assertEquals(box.sectionY(), y >> 4);
                assertTrue(seen.add(x + "," + y + "," + z), "visited twice");
                box.advance();
            }
            if (box.offset() >= size) box.nextSlice();
        }
        assertEquals((maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1), seen.size());
    }

    @Test
    void emptyBoxIsDone() {
        assertTrue(new LavaSweep.Box(0, 10, 0, 5, 9, 5).done());
        assertFalse(new LavaSweep.Box(0, 10, 0, 5, 10, 5).done());
    }

    @Test
    void runsStayInOneChunkAndCoverTheRow() {
        int x = -37;
        int maxX = 40;
        while (x <= maxX) {
            int run = LavaSweep.runLength(x, maxX, 1000);
            assertTrue(run > 0);
            assertEquals(x >> 4, (x + run - 1) >> 4);
            x += run;
        }
        assertEquals(maxX + 1, x);
        assertEquals(3, LavaSweep.runLength(0, 100, 3));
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
