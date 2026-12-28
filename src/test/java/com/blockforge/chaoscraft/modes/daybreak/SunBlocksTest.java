package com.blockforge.chaoscraft.modes.daybreak;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The table that says how long each block lasts in the sun. */
class SunBlocksTest {
    private final SunBlocks usual = new SunBlocks(SunBlocks.USUAL, 10);

    @Test
    void everyBlockTheRulesNameHasItsTime() {
        for (var expected : Map.of("GLASS", 2.0, "TINTED_GLASS", 50.0, "WHITE_STAINED_GLASS_PANE", 2.0, "OAK_LEAVES", 3.0,
                "OAK_PLANKS", 6.0, "COBBLESTONE", 15.0, "SMOOTH_STONE", 20.0, "BRICKS", 35.0, "OBSIDIAN", 75.0,
                "STONE", 15.0).entrySet()) {
            assertEquals(expected.getValue(), usual.of(expected.getKey()).seconds(), expected.getKey());
        }
        assertEquals(25, usual.of("COBBLED_DEEPSLATE").seconds());
        assertEquals(15, usual.of("MOSSY_COBBLESTONE").seconds());
    }

    @Test
    void whatIsInNoRowIsAKindOfItsOwn() {
        assertEquals(10, usual.of("BOOKSHELF").seconds());
        assertEquals("BOOKSHELF", usual.of("BOOKSHELF").name());
    }

    @Test
    void theColorsOfOneBlockAreTheSameKind() {
        assertEquals(usual.of("OAK_PLANKS").name(), usual.of("BIRCH_PLANKS").name());
        assertEquals(usual.of("RED_CONCRETE").name(), usual.of("LIME_CONCRETE").name());
        assertEquals(usual.of("RED_CARPET").name(), usual.of("LIME_CARPET").name());
        assertEquals(usual.of("RED_CONCRETE_POWDER").name(), usual.of("LIME_CONCRETE_POWDER").name());
        assertEquals(usual.of("OAK_SLAB").name(), usual.of("BRICK_SLAB").name());
        assertNotEquals(usual.of("OAK_PLANKS").name(), usual.of("OAK_LOG").name());
        assertNotEquals(usual.of("RED_CONCRETE").name(), usual.of("RED_CONCRETE_POWDER").name());
    }

    @Test
    void theRowThatSaysTheMostCounts() {
        SunBlocks table = new SunBlocks(Map.of("*", 1.0, "*STONE", 4.0, "*SANDSTONE", 5.0, "RED_SANDSTONE", 6.0), 9);
        assertEquals(4, table.of("STONE").seconds());
        assertEquals(5, table.of("SANDSTONE").seconds());
        assertEquals(6, table.of("RED_SANDSTONE").seconds());
        assertEquals(9, table.of("DIRT").seconds(), "a row of only stars is not taken");
    }

    @Test
    void starsStandForAnythingAlsoForNothing() {
        for (String name : new String[]{"*STONE*", "**STONE", "S*E", "*", "STONE", "S*O*E", "STONE***", "*TO*N*"}) {
            assertTrue(SunBlocks.fits(name, "STONE"), name);
        }
        for (String name : new String[]{"STON", "*STON", "TONE", "S*X*E", "STONES", "*STONE_*", ""}) {
            assertFalse(SunBlocks.fits(name, "STONE"), name);
        }
        assertTrue(SunBlocks.fits("*A*AB", "AAAB"), "it goes on looking after a wrong start");
    }

    /** Somebody on the panel could stop the server with a name like this. */
    @Test
    void aNameFullOfStarsIsNoWork() {
        assertTimeoutPreemptively(java.time.Duration.ofSeconds(2), () -> {
            for (int i = 0; i < 2000; i++) assertFalse(SunBlocks.fits("*A".repeat(29) + "*Z", "A".repeat(60)));
        });
    }

    @Test
    void aNewFileGetsTheUsualRowsAndRowsCanBeRemoved() {
        YamlConfiguration file = new YamlConfiguration();
        assertEquals(SunBlocks.USUAL, SunBlocks.read(file));
        assertEquals(SunBlocks.USUAL, SunBlocks.read(YamlConfiguration.loadConfiguration(
                new java.io.StringReader(file.saveToString()))), "it is the same after saving");
        assertFalse(file.getComments(SunBlocks.SECTION).isEmpty());

        SunBlocks.write(file, Map.of("DIRT", 3.0));
        assertEquals(Map.of("DIRT", 3.0), SunBlocks.read(file));
        SunBlocks.write(file, Map.of());
        assertEquals(Map.of(), SunBlocks.read(file), "an empty table stays empty");
    }

    @Test
    void badRowsAreRefused() {
        assertNull(SunBlocks.problem("*_PLANKS", 6));
        for (String name : new String[]{null, "", "*", "oak planks", "a.b", "<b>", "X".repeat(61)}) {
            assertNotNull(SunBlocks.problem(name, 6), String.valueOf(name));
        }
        for (double seconds : new double[]{0, -1, Double.NaN, Double.POSITIVE_INFINITY, 1e9}) {
            assertNotNull(SunBlocks.problem("DIRT", seconds), String.valueOf(seconds));
        }
    }
}
