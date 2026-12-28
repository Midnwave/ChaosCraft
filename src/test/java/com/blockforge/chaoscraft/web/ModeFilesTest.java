package com.blockforge.chaoscraft.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** What the panel may change in a mode's files, and what it must leave alone. */
class ModeFilesTest {
    private static final String YAML = """
            config-version: 4
            # How long a round lasts
            duration: 180
            speed: 1.5
            enabled: true
            title: Chain
            view-distance: 0
            light-color:
              enabled: true
              color: '#FFD88C'
            fog:
              distance: 96
              movement: steady
            simple:
              radius-multiplier: 1.0
              at-once: 4
            on-start-commands:
              - say hello
            mobs:
              # Health of the jailer
              health: 40.0
              run-command: say boo
            """;

    @TempDir
    Path folder;

    private File file() throws IOException {
        Path file = folder.resolve("mode.yml");
        Files.writeString(file, YAML);
        return file.toFile();
    }

    private static ModeFiles.Setting named(List<ModeFiles.Setting> settings, String path) {
        return settings.stream().filter(s -> s.path().equals(path)).findFirst().orElseThrow();
    }

    @Test
    void listsValuesWithTheirHelp() throws IOException {
        List<ModeFiles.Setting> settings = ModeFiles.settings(file());
        assertEquals("How long a round lasts", named(settings, "duration").help());
        assertEquals("whole", named(settings, "duration").type());
        assertTrue(named(settings, "mobs.health").editable());
        assertFalse(named(settings, "on-start-commands").editable(), "commands are only shown");
        assertFalse(named(settings, "mobs.run-command").editable());
        assertTrue(settings.stream().noneMatch(s -> s.path().equals("config-version")));
    }

    @Test
    void savesAValueAndKeepsTheComments() throws IOException {
        File file = file();
        assertNull(ModeFiles.set(file, "duration", 240.0));
        assertNull(ModeFiles.set(file, "enabled", false));
        assertNull(ModeFiles.set(file, "title", "Chains"));
        String saved = Files.readString(file.toPath());
        assertTrue(saved.contains("duration: 240\n"), saved);
        assertTrue(saved.contains("enabled: false"), saved);
        assertTrue(saved.contains("title: Chains"), saved);
        assertTrue(saved.contains("# How long a round lasts"), "comments survive");
    }

    @Test
    void viewDistanceStaysWhereMinecraftAllows() throws IOException {
        File file = file();
        assertNull(ModeFiles.set(file, "view-distance", 1.0));
        assertNull(ModeFiles.set(file, "view-distance", 32.0));
        assertNotNull(ModeFiles.set(file, "view-distance", 33.0));
        assertTrue(Files.readString(file.toPath()).contains("view-distance: 32\n"));
        assertNull(ModeFiles.set(file, "view-distance", 0.0), "0 goes back to the server's own");
    }

    @Test
    void lightColorsAreColors() throws IOException {
        File file = file();
        assertEquals("color", named(ModeFiles.settings(file), "light-color.color").type());
        assertNull(ModeFiles.set(file, "light-color.color", "#2e5bff"));
        assertEquals("#2E5BFF", named(ModeFiles.settings(file), "light-color.color").value());
        assertNotNull(ModeFiles.set(file, "light-color.color", "blue"));
        assertNotNull(ModeFiles.set(file, "light-color.color", 5.0));
        assertNull(ModeFiles.set(file, "light-color.enabled", false));
    }

    @Test
    void fogStaysInsideItsLimits() throws IOException {
        File file = file();
        assertEquals("choice", named(ModeFiles.settings(file), "fog.movement").type());
        assertNull(ModeFiles.set(file, "fog.movement", "breathing"));
        assertNotNull(ModeFiles.set(file, "fog.movement", "sideways"));
        assertNotNull(ModeFiles.set(file, "fog.movement", 3.0));
        assertNull(ModeFiles.set(file, "fog.distance", 24.0));
        assertNotNull(ModeFiles.set(file, "fog.distance", 23.0), "that near, attacks could not be seen coming");
        assertNotNull(ModeFiles.set(file, "fog.distance", 513.0));
        assertEquals("breathing", named(ModeFiles.settings(file), "fog.movement").value());
    }

    @Test
    void simpleAttacksStaySensible() throws IOException {
        File file = file();
        assertNull(ModeFiles.set(file, "simple.radius-multiplier", 2.5));
        assertEquals("That needs to be 0.2 to 5", ModeFiles.set(file, "simple.radius-multiplier", 0.1));
        assertNotNull(ModeFiles.set(file, "simple.at-once", 0.0));
        assertNotNull(ModeFiles.set(file, "simple.at-once", 2.5));
    }

    @Test
    void refusesWhatItShould() throws IOException {
        File file = file();
        String before = Files.readString(file.toPath());
        assertNotNull(ModeFiles.set(file, "on-start-commands", "stop"));
        assertNotNull(ModeFiles.set(file, "mobs.run-command", "op someone"));
        assertNotNull(ModeFiles.set(file, "config-version", 9.0));
        assertNotNull(ModeFiles.set(file, "brand-new", 1.0), "nothing may be added");
        assertNotNull(ModeFiles.set(file, "mobs", "x"));
        assertNotNull(ModeFiles.set(file, "duration", "soon"));
        assertNotNull(ModeFiles.set(file, "duration", -5.0));
        assertNotNull(ModeFiles.set(file, "duration", 2.5));
        assertNotNull(ModeFiles.set(file, "speed", Double.POSITIVE_INFINITY));
        assertNotNull(ModeFiles.set(file, "enabled", "yes"));
        assertNotNull(ModeFiles.set(file, "title", "two\nlines"));
        assertNotNull(ModeFiles.set(file, "title", "x".repeat(201)));
        assertEquals(before, Files.readString(file.toPath()), "a refused change must not touch the file");
    }

    @Test
    void neverSavesOverAFileWithAMistakeInIt() throws IOException {
        Path file = folder.resolve("broken.yml");
        String broken = "duration: 180\n  oops: [\n";
        Files.writeString(file, broken);
        assertThrows(IOException.class, () -> ModeFiles.set(file.toFile(), "duration", 5.0));
        assertThrows(IOException.class, () -> ModeFiles.setAttack(file.toFile(), "a", "chance", 5));
        assertEquals(broken, Files.readString(file));
    }
}
