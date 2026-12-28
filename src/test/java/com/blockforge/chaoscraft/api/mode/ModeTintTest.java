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
        assertEquals(40, ModeColors.between(40, 200, 0));
        assertEquals(120, ModeColors.between(40, 200, 0.5f));
        assertEquals(200, ModeColors.between(40, 200, 1));
    }

    @Test
    void withNoModeEveryDialIsOff() {
        assertTrue(ModeColors.dials(tint -> null, ModeConfig.USUAL_STARS).values().stream().allMatch(at -> at == 0));
    }

    @Test
    void theDatapackHasEveryDial() {
        Path pack = Path.of("datapacks/chaoscraft_biomes/data/chaoscraft");
        var dials = new java.util.ArrayList<>(ModeColors.dials(tint -> null, ModeConfig.USUAL_STARS).keySet());
        dials.add(ModeFog.CLOCK);
        assertEquals(19, dials.size());
        for (String dial : dials) {
            assertTrue(Files.exists(pack.resolve("world_clock").resolve(dial + ".json")), "clock " + dial);
            assertTrue(Files.exists(pack.resolve("timeline").resolve(dial + ".json")), "timeline " + dial);
        }
    }
}