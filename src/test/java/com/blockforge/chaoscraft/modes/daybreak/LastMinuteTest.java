package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.modes.daybreak.HeatMap.Stuff;
import com.blockforge.chaoscraft.modes.daybreak.LastMinute.Part;
import org.junit.jupiter.api.Test;

import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.*;

/** The end of a round. */
class LastMinuteTest {
    private static final Stuff BRICK = new Stuff("BRICKS", 35, false, false), WOOD = new Stuff("*_PLANKS", 6, false, false),
            CHEST = new Stuff("CHEST", 10, false, true), BEDROCK = new Stuff("BEDROCK", Double.POSITIVE_INFINITY, false, false);

    @Test
    void everythingHappensAtItsSecond() {
        SunTimes times = new SunTimes(4000, 240, 11400, 1200, 23100, 12900);
        int start = times.lastMinute();
        assertEquals(510 * 20, start, "it begins at 8:30");
        int[] seconds = {510, 520, 530, 540, 560, 565};
        Part[] parts = {Part.EYE, Part.WALLS, Part.LAVA, Part.ROCKETS, Part.SILENCE, Part.FLASH};
        for (int i = 0; i < parts.length; i++) {
            assertEquals(parts[i], Part.at((seconds[i] * 20 - start) / 1200.0));
            assertNotEquals(parts[i], Part.at((seconds[i] * 20 - 1 - start) / 1200.0), parts[i] + " does not come early");
        }
        assertEquals(Part.BEFORE, Part.at(-0.001));
        assertEquals(Part.FLASH, Part.at(1));
    }

    private static double lasts(int[] layers, Stuff... wall) {
        IntFunction<Stuff> blocks = i -> i <= wall.length ? wall[i - 1] : null;
        return LastMinute.lasts(blocks, layers);
    }

    @Test
    void aWallIsAsStrongAsAllOfItsLayers() {
        int[] layers = new int[1];
        assertEquals(41, lasts(layers, null, BRICK, WOOD));
        assertEquals(2, layers[0]);
        assertEquals(41, lasts(layers, null, BRICK, null, WOOD), "a gap of one block is part of the wall");
        assertEquals(6, lasts(layers, WOOD, null, null, BRICK), "what stands further off is not");
        assertEquals(1, layers[0]);
    }

    @Test
    void someWallsAreLeftAlone() {
        int[] layers = new int[1];
        assertEquals(-1, lasts(layers), "no wall");
        assertEquals(-1, lasts(layers, WOOD, CHEST));
        assertEquals(-1, lasts(layers, BEDROCK));
        Stuff[] rock = new Stuff[12];
        java.util.Arrays.fill(rock, BRICK);
        assertEquals(-1, lasts(layers, rock), "a hill has no other side");
    }
}
