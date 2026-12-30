package com.blockforge.chaoscraft.api.hud;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The words that jump about on the screen. */
class FlickerTest {
    private static final List<String> WORDS = List.of("RUN", "HIDE", "RUN", "", "LOOK UP", "NAN", "NO EXIT");

    private static List<String> shown(Flicker flicker, int places) {
        return java.util.stream.IntStream.range(0, places).mapToObj(flicker::at).toList();
    }

    @Test
    void everyPlaceChangesTogetherAndNoneAreTheSame() {
        Flicker flicker = new Flicker(WORDS, 10, 5, new Random(3));
        Set<String> seen = new HashSet<>();
        for (int turn = 0; turn < 200; turn++) {
            List<String> before = shown(flicker, 5);
            assertEquals(5, new HashSet<>(before).size());
            seen.addAll(before);
            for (int tick = 0; tick < 9; tick++) {
                flicker.tick();
                assertEquals(before, shown(flicker, 5));
            }
            flicker.tick();
            assertNotEquals(before, shown(flicker, 5));
        }
        assertEquals(new HashSet<>(WORDS), seen, "every word has its turn");
    }

    @Test
    void oneThatChangesEveryTickNeverStandsStill() {
        Flicker flicker = new Flicker(WORDS, 1, 1, new Random(5));
        for (int tick = 0; tick < 500; tick++) {
            String before = flicker.at(0);
            flicker.tick();
            assertNotEquals(before, flicker.at(0));
        }
    }

    @Test
    void aFrozenWordStaysAndThenItGoesOnByItself() {
        Flicker flicker = new Flicker(List.of("RUN", "HIDE"), 1, 1, new Random(1));
        flicker.freeze("GONE", 40);
        for (int tick = 0; tick < 39; tick++) {
            flicker.tick();
            assertEquals("GONE", flicker.at(0));
        }
        flicker.tick();
        assertNotEquals("GONE", flicker.at(0));
        flicker.freeze("GONE", 40);
        flicker.thaw();
        assertNotEquals("GONE", flicker.at(0));
    }

    @Test
    void fewOrNoWordsLeaveTheOtherPlacesEmpty() {
        Flicker one = new Flicker(List.of("RUN"), 1, 3, new Random(1));
        one.tick();
        assertEquals(List.of("RUN", "", ""), shown(one, 3));
        Flicker none = new Flicker(List.of(), 1, 2, new Random(1));
        none.tick();
        assertEquals(List.of("", ""), shown(none, 2));
        assertEquals("", none.at(7));
    }

    /** Colour codes would break the HUD, and a word that is too long goes over both edges of the screen. */
    @Test
    void theWordsOfArmageddonCanBeShown() {
        var file = YamlConfiguration.loadConfiguration(new InputStreamReader(
                Objects.requireNonNull(getClass().getResourceAsStream("/armageddon.yml")), StandardCharsets.UTF_8));
        for (String part : List.of("screen", "teleport", "health-bar")) {
            List<String> words = file.getStringList(part + ".words");
            assertTrue(words.size() >= 10, part);
            assertEquals(words.size(), new HashSet<>(words).size(), part + " has a word twice");
            for (String word : words) {
                assertFalse(word.contains("\u00a7") || word.contains("<") || word.contains("''"), word);
                assertTrue(word.length() < 160, word);
            }
        }
    }
}