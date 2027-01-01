package com.blockforge.chaoscraft.web;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** The boss tab: sensible defaults, refusing bad numbers, and writing only what was asked. */
class BossFieldsTest {

    @TempDir
    Path folder;

    @Test
    void everyFieldIsListedOnceWithADefaultInItsRange() {
        for (String mode : new String[]{"bluemoon", "seer", "daybreak", "bloodnight", "oblivion"}) {
            assertTrue(BossFields.has(mode));
            Set<String> seen = new HashSet<>();
            for (BossFields.Field field : BossFields.of(mode)) {
                assertTrue(seen.add(field.path()), field.path() + " is listed twice");
                assertFalse(field.label().isBlank(), field.path());
                // Blood Night says it in its own tests
                if (!mode.equals("bloodnight")) assertFalse(field.help().isBlank(), field.path() + " has no description");
                assertTrue(field.fallback() >= field.min() && field.fallback() <= field.max(), field.path());
            }
        }
        assertTrue(BossFields.sun("daybreak"));
        assertFalse(BossFields.sun("bluemoon"));
        assertTrue(BossFields.blood("bloodnight"));
        assertFalse(BossFields.blood("daybreak"));
        assertNull(BossFields.tab("chain"));
        assertFalse(BossFields.has("chain"));
        assertTrue(BossFields.of("chain").isEmpty());
    }

    /** What the page puts between the groups goes by their names, so a new name for one would lose it. */
    @Test
    void thePageHasTheTabsAndKnowsTheGroups() throws IOException {
        String page = resource("/web/index.html"), script = resource("/web/app.js");
        Map<String, List<String>> between = Map.of("daybreak", List.of("Blocks in the sun", "Supplies", "The last minute"),
                "bloodnight", List.of("The night", "Players", "The screen", "The giant", "What it breaks"), "oblivion", List.of());
        between.forEach((mode, names) -> {
            String tab = BossFields.tab(mode);
            assertTrue(page.contains("data-tab=\"" + tab + "\""), "no button for " + tab);
            assertTrue(script.contains("async function " + tab + "()"), "nothing on the tab " + tab);
            Set<String> groups = BossFields.of(mode).stream().map(BossFields.Field::group).collect(Collectors.toSet());
            for (String name : names) {
                assertTrue(groups.contains(name), mode + " has no group called " + name);
                assertTrue(script.contains("'" + name + "': {") || script.contains(" " + name + ": {"), "the page does not know " + name);
            }
        });
    }

    private static String resource(String name) throws IOException {
        try (InputStream in = BossFieldsTest.class.getResourceAsStream(name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void theMostASeerCanHaveFitsAMob() {
        double orbs = BossFields.find("seer", "orbs.count").max();
        double each = BossFields.find("seer", "orbs.health-per-orb").max();
        assertTrue(orbs * each <= 1_000_000_000);
    }

    @Test
    void refusesWhatDoesNotFit() {
        BossFields.Field health = BossFields.find("bluemoon", "boss.health");
        assertNull(BossFields.check(health, 2500.0));
        assertNotNull(BossFields.check(health, 0.0));
        assertNotNull(BossFields.check(health, Double.NaN));
        assertNotNull(BossFields.check(health, true));

        BossFields.Field beams = BossFields.find("bluemoon", "boss.super-laser.max-beams");
        assertNotNull(BossFields.check(beams, 2.5));

        BossFields.Field on = BossFields.find("bluemoon", "boss.take-health-only");
        assertNull(BossFields.check(on, false));
        assertNotNull(BossFields.check(on, 1.0));
    }

    @Test
    void damageHasNoLimit() {
        for (String path : new String[]{"player-heat.damage", "player-heat.damage-percent", "last-minute.flash-damage", "lava.damage"}) {
            BossFields.Field field = BossFields.find("daybreak", path);
            assertNull(BossFields.check(field, 5e9), path);
            assertEquals("That needs to be 0 or more", BossFields.check(field, -1.0), path);
        }
        assertNull(BossFields.check(BossFields.find("bluemoon", "boss.super-laser.damage"), 5e9));
        assertNull(BossFields.check(BossFields.find("seer", "boss.beam-damage-per-tick"), 5e9));
    }

    @Test
    void theLaserIsShownAndSavedAsWhatOneHitDoes() throws IOException {
        File file = folder.resolve("bluemoon.yml").toFile();
        Files.writeString(file.toPath(), """
                # The boss
                boss:
                  super-laser:
                    damage: 12.0
                    beam-damage-multiplier: 3.0
                """);
        BossFields.Field damage = BossFields.find("bluemoon", "boss.super-laser.damage");
        assertEquals(36.0, BossFields.value(ModeFiles.load(file), damage));

        ModeFiles.put(file, BossFields.changes(damage, 20.0));
        YamlConfiguration saved = ModeFiles.load(file);
        assertEquals(20.0, BossFields.value(saved, damage));
        assertEquals(1.0, saved.getDouble("boss.super-laser.beam-damage-multiplier"));
        assertTrue(Files.readString(file.toPath()).contains("# The boss"), "comments survive");
    }

    @Test
    void addsAValueTheFileDoesNotHaveYet() throws IOException {
        File file = folder.resolve("bluemoon.yml").toFile();
        Files.writeString(file.toPath(), "boss:\n  enabled: true\n");
        BossFields.Field armor = BossFields.find("bluemoon", "boss.armor");
        assertEquals(10.0, BossFields.value(ModeFiles.load(file), armor));

        ModeFiles.put(file, BossFields.changes(armor, 18.0));
        assertEquals(18.0, ModeFiles.load(file).getDouble("boss.armor"));
        assertTrue(ModeFiles.load(file).getBoolean("boss.enabled"));
    }
}
