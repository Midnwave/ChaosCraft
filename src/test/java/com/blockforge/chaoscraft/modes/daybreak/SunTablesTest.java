package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.modes.daybreak.SunTables.BlockRow;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The tables as the panel changes them. */
class SunTablesTest {
    private final SunTables tables = new SunTables(List.of("BRICKS", "OAK_PLANKS", "BIRCH_PLANKS", "GLASS", "RED_STAINED_GLASS", "TINTED_GLASS", "SPONGE"),
            List.of("BRICKS", "TORCH", "OBSIDIAN", SupplyTable.WATER));
    private YamlConfiguration file = new YamlConfiguration();

    /** As it is after a restart. */
    private void again() throws InvalidConfigurationException {
        String text = file.saveToString();
        file = new YamlConfiguration();
        file.loadFromString(text);
    }

    private BlockRow row(String name) {
        return tables.blocks(file).stream().filter(row -> row.name().equals(name)).findFirst().orElse(null);
    }

    @Test
    void blockRowsAreAddedChangedAndRemoved() throws InvalidConfigurationException {
        assertEquals(2, row("*_PLANKS").blocks());
        assertEquals(2, row("*GLASS*").blocks());
        assertNull(tables.block(file, "minecraft:oak_planks", 9.5));
        assertNull(tables.block(file, "red stained glass", 40));
        assertNull(tables.block(file, "BRICKS", 50));
        again();
        assertEquals(9.5, row("OAK_PLANKS").seconds());
        assertEquals(1, row("*_PLANKS").blocks(), "a full name takes its block from the row with a star");
        assertEquals(1, row("*GLASS*").blocks());
        assertEquals(50, row("BRICKS").seconds());
        assertNull(tables.remove(file, "blocks", "OAK_PLANKS"));
        again();
        assertNull(row("OAK_PLANKS"));
        assertNotNull(tables.remove(file, "blocks", "OAK_PLANKS"), "somebody else took it out");
        assertNull(tables.reset(file, "blocks"));
        assertEquals(SunBlocks.USUAL.size(), tables.blocks(file).size());
        assertEquals(35, row("BRICKS").seconds());
    }

    @Test
    void badBlockRowsAreRefused() {
        int before = tables.blocks(file).size();
        assertNotNull(tables.block(file, "CHEESE", 5));
        assertNotNull(tables.block(file, "*_CHEESE", 5));
        assertNotNull(tables.block(file, "*", 5));
        assertNotNull(tables.block(file, "a.b", 5));
        assertNotNull(tables.block(file, "", 5));
        assertNotNull(tables.block(file, "BRICKS", 0));
        assertNotNull(tables.block(file, "BRICKS", Double.NaN));
        assertEquals(before, tables.blocks(file).size());
    }

    @Test
    void suppliesAreAddedChangedAndRemoved() throws InvalidConfigurationException {
        int crate = tables.supplies(file, "crate").size(), kit = tables.supplies(file, "kit").size();
        assertNull(tables.supply(file, "crate", "obsidian", 2, 4, 0.5));
        assertNull(tables.supply(file, "kit", "water bottle", 3, 3, 1));
        again();
        assertEquals(crate, tables.supplies(file, "crate").size(), "it was in there already");
        assertEquals(kit, tables.supplies(file, "kit").size());
        assertTrue(tables.supplies(file, "crate").contains(new SunTables.SupplyRow("OBSIDIAN", 2, 4, 0.5, true)));
        assertNull(tables.remove(file, "crate", "OBSIDIAN"));
        assertEquals(crate - 1, tables.supplies(file, "crate").size());
        assertNull(tables.reset(file, "crate"));
        assertEquals(crate, tables.supplies(file, "crate").size());
        assertNull(tables.supplies(file, "blocks"));
    }

    @Test
    void badSuppliesAreRefused() {
        assertNotNull(tables.supply(file, "crate", "CHEESE", 1, 1, 1));
        assertNotNull(tables.supply(file, "crate", "TORCH", 4, 2, 1));
        assertNotNull(tables.supply(file, "crate", "TORCH", 0, 2, 1));
        assertNotNull(tables.supply(file, "crate", "TORCH", 1, 2, 0));
        assertNotNull(tables.supply(file, "crate", "TORCH", 1, 2, 1.5));
        assertNotNull(tables.supply(file, "elsewhere", "TORCH", 1, 2, 1));
        assertNotNull(tables.reset(file, "elsewhere"));
        assertNotNull(tables.remove(file, "elsewhere", "TORCH"));
    }

    @Test
    void anEmptyTableStaysEmpty() throws InvalidConfigurationException {
        for (var row : tables.supplies(file, "kit")) assertNull(tables.remove(file, "kit", row.item()));
        again();
        assertEquals(0, tables.supplies(file, "kit").size());
    }

    @Test
    void theirPathsAreKnown() {
        assertTrue(SunTables.has("sun-blocks.BRICKS"));
        assertTrue(SunTables.has("crate-items.TORCH.least"));
        assertFalse(SunTables.has("sun.speed"));
    }
}
