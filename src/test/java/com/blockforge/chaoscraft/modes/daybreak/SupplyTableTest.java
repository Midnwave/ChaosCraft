package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.modes.daybreak.SupplyTable.Of;
import com.blockforge.chaoscraft.modes.daybreak.SupplyTable.Row;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The tables of what is in a crate and in the kit. */
class SupplyTableTest {

    @Test
    void theUsualTablesAreFineAndSurviveTheFile() throws InvalidConfigurationException {
        for (Of of : Of.values()) {
            YamlConfiguration file = new YamlConfiguration();
            assertEquals(of.usual, SupplyTable.read(file, of), "a file without a table gets the usual one");
            YamlConfiguration again = new YamlConfiguration();
            again.loadFromString(file.saveToString());
            assertEquals(of.usual, SupplyTable.read(again, of), of.section);
            assertFalse(again.getComments(of.section).isEmpty());
            assertEquals(of.usual.size(), new SupplyTable(of.usual).rows().size(), "every row can be used");
            assertEquals(of.usual.size(), new HashSet<>(of.usual.stream().map(Row::item).toList()).size(), "no item twice");
        }
    }

    @Test
    void anEmptyTableStaysEmpty() {
        YamlConfiguration file = new YamlConfiguration();
        SupplyTable.write(file, Of.CRATE, List.of());
        assertTrue(SupplyTable.read(file, Of.CRATE).isEmpty());
    }

    @Test
    void badRowsAreRefused() {
        assertNull(SupplyTable.problem(new Row("BRICKS", 1, 64, 0.5)));
        assertNull(SupplyTable.problem(new Row(SupplyTable.WATER, 1, 1, 1)));
        assertNotNull(SupplyTable.problem(new Row("BRICKS; op me", 1, 1, 1)));
        assertNotNull(SupplyTable.problem(new Row("a.b", 1, 1, 1)), "a dot would make another section");
        assertNotNull(SupplyTable.problem(new Row(null, 1, 1, 1)));
        assertNotNull(SupplyTable.problem(new Row("BRICKS", 0, 1, 1)));
        assertNotNull(SupplyTable.problem(new Row("BRICKS", 5, 4, 1)));
        assertNotNull(SupplyTable.problem(new Row("BRICKS", 1, 100_000, 1)));
        assertNotNull(SupplyTable.problem(new Row("BRICKS", 1, 1, 0)));
        assertNotNull(SupplyTable.problem(new Row("BRICKS", 1, 1, 1.5)));
        assertNotNull(SupplyTable.problem(new Row("BRICKS", 1, 1, Double.NaN)));
    }
}
