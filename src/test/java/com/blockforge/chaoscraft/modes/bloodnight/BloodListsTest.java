package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.mode.ModeConfig;
import com.blockforge.chaoscraft.api.test.GameBlocks;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Words;
import com.blockforge.chaoscraft.modes.bloodnight.BloodLists.Row;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** What the panel can do to the lists of Blood Night, and what it cannot. */
class BloodListsTest {
    private static final String COMMANDS = "commands", BAR = "bar", HARD = BloodLists.HARDNESS;

    private YamlConfiguration file;

    @BeforeAll
    static void load() {
        GameBlocks.load();
    }

    @BeforeEach
    void fresh() {
        file = new YamlConfiguration();
        BloodConfig.fill(file);
        BloodConfig.complete(file);
    }

    private List<String> texts(String list) {
        return BloodLists.texts(file).get(list);
    }

    private Row row(String name) {
        return BloodLists.blocks(file).stream().filter(row -> row.name().equals(name)).findFirst().orElse(null);
    }

    @Test
    void everythingInAFreshFileCanBeInTheLists() {
        assertEquals(List.of("screen", BAR, "teleport", COMMANDS), List.copyOf(BloodLists.texts(file).keySet()));
        BloodLists.texts(file).forEach((list, texts) -> {
            assertFalse(texts.isEmpty(), list);
            for (String text : texts) assertNull(BloodLists.change(file, list, text, text), list + ": " + text);
        });
        for (Row row : BloodLists.blocks(file)) assertTrue(row.known(), row.name());
        assertEquals(new Row("obsidian", 50, 50, true), row("obsidian"));
    }

    @Test
    void wordsCanBeAddedChangedAndTakenOut() {
        int before = texts(BAR).size();
        assertNull(BloodLists.add(file, BAR, "  NOT TODAY "));
        assertEquals("NOT TODAY", texts(BAR).getLast());
        assertNull(BloodLists.change(file, BAR, "NOT TODAY", "%player% AGAIN"));
        assertEquals("%player% AGAIN", texts(BAR).getLast());
        assertNull(BloodLists.add(file, BAR, ""), "an empty one leaves its place blank");
        assertNull(BloodLists.add(file, BAR, ""), "and more often when it is there twice");
        assertNull(BloodLists.remove(file, BAR, ""));
        assertNull(BloodLists.remove(file, BAR, ""));
        assertNull(BloodLists.remove(file, BAR, "%player% AGAIN"));
        assertEquals(before, texts(BAR).size());
        assertFalse(file.getComments(Words.BAR.path()).isEmpty(), "comments survive");

        assertNotNull(BloodLists.add(file, BAR, "<red>RED"));
        assertNotNull(BloodLists.add(file, BAR, "A\nB"));
        assertNotNull(BloodLists.add(file, BAR, "x".repeat(81)));
        assertNotNull(BloodLists.change(file, BAR, "never there", "X"));
        assertNotNull(BloodLists.remove(file, BAR, "never there"));
        assertNotNull(BloodLists.add(file, "on-start-commands", "say hello"));
        assertNotNull(BloodLists.reset(file, "on-start-commands"));
        assertEquals(before, texts(BAR).size());
    }

    @Test
    void onlyNamesOfCommandsAreCommands() {
        assertNull(BloodLists.add(file, COMMANDS, "/Reply"));
        assertNull(BloodLists.add(file, COMMANDS, " /cc   panel "));
        assertTrue(texts(COMMANDS).containsAll(List.of("reply", "cc panel")));
        for (String odd : List.of("", "/", "msg; stop", "say \"hi\"", "$(x)", "%player%", "minecraft:msg", "one two three four five", "msg")) {
            assertNotNull(BloodLists.add(file, COMMANDS, odd), odd);
        }
        assertEquals(7, texts(COMMANDS).size());
        for (String one : new ArrayList<>(texts(COMMANDS))) assertNull(BloodLists.remove(file, COMMANDS, one));
        assertEquals(List.of(), texts(COMMANDS));
        assertNull(BloodLists.reset(file, COMMANDS));
        assertEquals(BloodConfig.COMMANDS, texts(COMMANDS));
    }

    @Test
    void blocksCanBeHarderOrSofter() {
        assertNull(BloodLists.block(file, "Oak Planks", 4.5));
        assertEquals(new Row("oak_planks", 4.5, 2, true), row("oak_planks"));
        assertNull(BloodLists.block(file, "minecraft:obsidian", -1));
        assertEquals(-1, row("obsidian").hardness());
        assertEquals(6, BloodLists.blocks(file).size(), "a block is there only once");
        assertNotNull(BloodLists.block(file, "planks of doom", 3));
        assertNotNull(BloodLists.block(file, "dirt", 100_001));
        assertNotNull(BloodLists.block(file, "dirt", -2));
        assertNotNull(BloodLists.block(file, "dirt", Double.NaN));

        assertNull(BloodLists.remove(file, HARD, "oak_planks"));
        assertNull(row("oak_planks"));
        assertNull(BloodLists.reset(file, HARD));
        assertEquals(50, row("obsidian").hardness());
    }

    /** Somebody has written nonsense into the file. It has to be visible, and it must be possible to get rid of it. */
    @Test
    void whatIsNoBlockCanStillBeTakenOut() {
        file.set(BloodConfig.HARDNESS, List.of("obsidain 50", "dirt", "minecraft:stone=3"));
        assertEquals(List.of(new Row("obsidain", 50, 0, false), new Row("dirt", 0, 0, false), new Row("stone", 3, 1.5, true)), BloodLists.blocks(file));
        assertNull(BloodLists.remove(file, HARD, "obsidain"));
        assertNull(BloodLists.remove(file, HARD, "dirt"));
        assertNull(BloodLists.block(file, "stone", 4));
        assertEquals(List.of("stone 4"), file.getStringList(BloodConfig.HARDNESS));
    }

    @Test
    void knowsWhichSettingsAreItsOwn() {
        assertTrue(BloodLists.has(ModeConfig.ALLOWED_COMMANDS));
        assertTrue(BloodLists.has("words.screen"));
        assertTrue(BloodLists.has("giant.hardness"));
        assertFalse(BloodLists.has("words.found"));
        assertFalse(BloodLists.has("on-start-commands"));
        assertFalse(BloodLists.has("restrictions.blocked-commands"));
    }
}
