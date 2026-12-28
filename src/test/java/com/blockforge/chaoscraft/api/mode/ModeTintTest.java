package com.blockforge.chaoscraft.api.mode;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** A mode's light colors, and the dials in the datapack they are set with. */
class ModeTintTest {
    @Test
    void aColorSetsAllFourDials() {
        assertArrayEquals(new int[]{255, 0x2E, 0x5B, 0xFF}, ModeTint.dials("#2E5BFF"));
        assertArrayEquals(new int[]{255, 0, 0, 0}, ModeTint.dials("#000000"), "black is a color, not off");
    }

    @Test
    void anythingElseIsOff() {
        for (String text : new String[]{null, "", "blue", "#12", "#12345G", "2E5BFF", "#2E5BFF "}) {
            assertArrayEquals(new int[4], ModeTint.dials(text), String.valueOf(text));
        }
    }

    @Test
    void fadesFromOneToTheOther() {
        int[] off = ModeTint.dials(null);
        int[] blue = ModeTint.dials("#2E5BFF");
        assertArrayEquals(off, ModeTint.between(off, blue, 0));
        assertArrayEquals(blue, ModeTint.between(off, blue, 1));
        assertArrayEquals(new int[]{128, 23, 46, 128}, ModeTint.between(off, blue, 0.5f));
    }

    @Test
    void theDatapackHasEveryDial() {
        Path pack = Path.of("datapacks/chaoscraft_biomes/data/chaoscraft");
        for (ModeTint tint : ModeTint.values()) {
            for (String dial : ModeTint.DIALS) {
                String file = tint.clock(dial) + ".json";
                assertTrue(Files.exists(pack.resolve("world_clock").resolve(file)), "clock " + file);
                assertTrue(Files.exists(pack.resolve("timeline").resolve(file)), "timeline " + file);
            }
        }
    }
}