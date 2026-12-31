package com.blockforge.chaoscraft.api.path;

import com.blockforge.chaoscraft.api.path.RouteFinder.Trip;
import com.blockforge.chaoscraft.api.path.Survey.Area;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** How much of the world it looks at before it goes anywhere. */
class ScoutTest {
    private static final int LOWEST = -64, HIGHEST = 319;
    /** Looking at more than this takes too long. */
    private static final int MOST = 1_050_000;

    private static Area area(int x, int y, int z, int toX, int toY, int toZ) {
        return Scout.area(new Trip(x, y, z, Stance.UPRIGHT, false, toX, toY, toZ, 3, true, true, 6, 14), LOWEST, HIGHEST);
    }

    @Test
    void seesBothOfThem() {
        Random random = new Random(7);
        for (int i = 0; i < 500; i++) {
            int x = random.nextInt(2000) - 1000, z = random.nextInt(2000) - 1000, y = 60 + random.nextInt(30);
            int toX = x + random.nextInt(81) - 40, toZ = z + random.nextInt(81) - 40, toY = y + random.nextInt(61) - 40;
            Area area = area(x, y, z, toX, toY, toZ);
            String told = x + " " + y + " " + z + " to " + toX + " " + toY + " " + toZ + ": " + area;
            // With room around them for something that is that big
            for (int side = -10; side <= 10; side += 20) assertTrue(area.has(x + side, y, z + side) && area.has(toX + side, toY, toZ + side), told);
            assertTrue(area.has(x, y + 14, z) && area.has(toX, toY + 14, toZ) && area.has(toX, toY - 5, toZ), told);
        }
    }

    @Test
    void neverLooksAtTooMuch() {
        Random random = new Random(8);
        for (int i = 0; i < 500; i++) {
            int y = LOWEST + random.nextInt(HIGHEST - LOWEST), toY = LOWEST + random.nextInt(HIGHEST - LOWEST);
            Area area = area(0, y, 0, random.nextInt(400) - 200, toY, random.nextInt(400) - 200);
            assertTrue((long) area.sizeX() * area.sizeY() * area.sizeZ() <= MOST, () -> "too much: " + area);
            assertTrue(area.y() >= LOWEST && area.y() + area.sizeY() - 1 <= HIGHEST, () -> "it is not in the world: " + area);
            assertTrue(area.has(0, y, 0) && area.has(0, toY, 0), () -> area + " from " + y + " to " + toY);
        }
    }

    /** Somebody who is too far away: it looks that way, but not only that way. */
    @Test
    void looksTowardsThem() {
        Area area = area(0, 64, 0, 900, 64, -900);
        assertTrue(area.has(80, 64, -80) && area.has(-15, 64, 15), area.toString());
    }
}
