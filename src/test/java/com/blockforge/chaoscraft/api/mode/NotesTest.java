package com.blockforge.chaoscraft.api.mode;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NotesTest {

    private static YamlConfiguration yaml(String text) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        return yaml;
    }

    @ParameterizedTest
    @ValueSource(strings = {"config", "performance", "packs", "armageddon", "Play", "SettingsConfig", "CodesConfig"})
    void everySettingInTheFilesOfTheJarIsDescribed(String name) throws Exception {
        YamlConfiguration file = new YamlConfiguration();
        try (InputStream in = getClass().getResourceAsStream("/" + name + ".yml")) {
            assertNotNull(in, name);
            file.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        for (String path : file.getKeys(true)) {
            if (!file.isConfigurationSection(path)) assertTrue(Notes.has(file, path), path + " has no description");
        }
    }

    @Test
    void fillingInOnlyAddsLines() throws Exception {
        YamlConfiguration jar = yaml("""
                # The first one
                one: 1
                # A few more
                more:
                  # A list
                  two: [a]
                  # The last one
                  three: 3
                """);
        String server = """
                one: 5

                more:
                  two:
                  # Ours, in the middle of a list
                  - b
                  # Ours
                  three: x
                """;
        String filled = """
                # The first one
                one: 5

                # A few more
                more:
                  # A list
                  two:
                  # Ours, in the middle of a list
                  - b
                  # Ours
                  three: x
                """;
        assertEquals(filled, Notes.fill(server, jar));
        assertEquals(filled, Notes.fill(filled, jar), "nothing is left to do");
    }

    @Test
    void onlyAnOutdatedLineGoesFromAFile() {
        String server = """
                commands:
                # Ours, between two commands
                - one
                - two # Ours
                # Old words of the plugin
                # Ours: not above 5
                limit: 3
                """;
        assertEquals(server.replace("Old words of the plugin", "New words"), Notes.fill(server,
                path -> path.equals("limit") ? List.of("New words") : List.of(), path -> List.of("Old words")));
    }

    @Test
    void aKeyInQuotesIsFoundAsWell() {
        String server = """
                orbs:
                  '1':
                    x: 7
                  "2":
                    x: 8
                """;
        String filled = """
                orbs:
                  '1':
                    # Where it is
                    x: 7
                  "2":
                    # Where it is
                    x: 8
                """;
        assertEquals(filled, Notes.fill(server, path -> path.matches("orbs\\.[12]\\.x") ? List.of("Where it is") : List.of(), path -> List.of()));
    }

    @Test
    void renewingKeepsHeadingsAndWhatStaffWrote() throws Exception {
        YamlConfiguration file = yaml("""
                one: 1
                # Old words of the plugin
                # Ours: not above 5
                two: 2
                # ===== Three =====
                three: 3
                """);
        assertTrue(Notes.renew(file, "two", List.of("Old words"), "New words"));
        assertEquals(List.of("New words", "Ours: not above 5"), file.getComments("two"));
        assertFalse(Notes.renew(file, "two", List.of("Old words"), "New words"), "nothing is left to do");

        assertTrue(Notes.renew(file, "three", List.of(), "The third"));
        assertEquals(List.of("===== Three =====", "The third"), file.getComments("three"));
        assertFalse(Notes.renew(file, "four", List.of(), "The fourth"), "that one is not in the file");
        assertEquals(List.of(1, 2, 3), List.of(file.getInt("one"), file.getInt("two"), file.getInt("three")));
    }
}
