package com.blockforge.chaoscraft.modes.oblivion;

import com.blockforge.chaoscraft.api.hud.WordPlaces;
import com.blockforge.chaoscraft.modes.oblivion.OblivionScreen.Moment;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** What Oblivion puts on the screen: always something BetterHud can draw, and nothing that flickers for whoever does not want that. */
class OblivionScreenTest {
    private static final Path FILES = Path.of("betterhud/oblivion");
    private static final Pattern ASKED = Pattern.compile("papi:chaoscraft_oblivion_(\\w+)");
    /** Made out of files that are not ours to give away, so they are only on the server. */
    private static final String NOT_HERE = "oblivion/(static|noise)(_right)?_\\d+\\.png";
    private static final Map<String, Integer> PICTURES = Map.of("title", OblivionScreen.TITLES, "edges", OblivionScreen.EDGES, "bar", OblivionScreen.BARS,
            "fill", 100, "mark", OblivionScreen.MARKS, "black", 1);
    private static final int TRIGGER = 950, LENGTH = 600;
    /** So many ticks after the song has begun each of them comes. */
    private static final int TIMER = 120, BAR = 90;
    private static final YamlConfiguration USUAL = OblivionConfig.usualWords();

    private static OblivionLook look() {
        return new OblivionLook(1, 2, 120, 18, 60, true, true, 14, 2, TIMER, 3, 5, 200, BAR, 1, "RUN IF YOU CAN", "OBLIVION",
                USUAL.getStringList("words.screen"), USUAL.getStringList("words.bar"));
    }

    /** All of it from the bell to the end of the song, with a laugh in the middle. */
    private static List<Map<String, String>> play(boolean calm, long seed) {
        OblivionScreen screen = new OblivionScreen(look(), new Random(seed));
        List<Map<String, String>> all = new ArrayList<>();
        for (int left = TRIGGER - 1; left >= 0; left--) all.add(screen.tick(new Moment(1 - (double) left / TRIGGER, -1, left, false), calm, "Some_Player2"));
        screen.begin();
        for (int left = LENGTH; left >= 0; left--) {
            if (left == 300) screen.laugh(200);
            // For the first moments nobody knows yet how long the song is
            all.add(screen.tick(new Moment(1, LENGTH - left, left > LENGTH - 3 ? -1 : left, left > LENGTH - 3), calm, "Some_Player2"));
        }
        return all;
    }

    private static boolean has(Map<String, String> up, String what) {
        return !up.get(what).equals(OblivionScreen.NOTHING.get(what));
    }

    private static boolean timer(Map<String, String> up) {
        return Stream.of("title", "clock", "time", "time_last").anyMatch(what -> has(up, what));
    }

    private static long strength(Map<String, String> up) {
        for (int strength = OblivionScreen.STRENGTHS; strength > 0; strength--) if (has(up, "static_" + strength)) return strength;
        return 0;
    }

    private static String plain(String text) {
        return text.replaceAll("<space:\\d+>", " ");
    }

    private static int words(Map<String, String> up) {
        int words = 0;
        for (int place = 1; place <= WordPlaces.SPOTS.size(); place++) if (has(up, "word_" + place)) words++;
        return words;
    }

    @Test
    void whateverHappensItCanBeDrawn() {
        for (long seed = 0; seed < 6; seed++) {
            for (Map<String, String> up : play(seed % 2 == 1, seed)) {
                assertEquals(OblivionScreen.NOTHING.keySet(), up.keySet());
                assertEquals("true", up.get("hud"));
                PICTURES.forEach((what, most) -> assertTrue(Integer.parseInt(up.get(what)) >= 0 && Integer.parseInt(up.get(what)) <= most, what + " " + up.get(what)));
                int strengths = 0;
                for (int strength = 1; strength <= OblivionScreen.STRENGTHS; strength++) {
                    assertTrue(Integer.parseInt(up.get("static_" + strength)) <= OblivionScreen.GRAINS);
                    assertEquals(has(up, "static_" + strength), has(up, "noise_" + strength));
                    if (has(up, "static_" + strength)) strengths++;
                }
                assertTrue(strengths <= 1, "only one strength at a time");
                assertTrue(List.of("clock", "time", "time_last").stream().filter(what -> has(up, what)).count() <= 1, "only one clock");
                assertTrue(words(up) <= 2 && (words(up) == 0 || !has(up, "big")), "nothing is on top of each other");
                up.forEach((what, says) -> assertFalse(plain(says).matches(".*[<>\\[\\]].*"), what + " " + says));
            }
        }
    }

    @Test
    void itGetsWorseAndWorseUntilTheSongBegins() {
        List<Map<String, String>> all = play(false, 3);
        int quarter = TRIGGER / 4;
        long[] bad = new long[4];
        for (int part = 0; part < 4; part++) bad[part] = all.subList(part * quarter, (part + 1) * quarter).stream().filter(up -> strength(up) > 0).count();
        assertTrue(bad[0] > 0 && bad[0] < quarter / 4 && bad[2] > bad[0] && bad[2] > bad[1] && bad[3] > quarter * 9 / 10, Arrays.toString(bad));
        assertTrue(strength(all.getFirst()) >= 2, "it begins with the bell");
        assertEquals(0, all.subList(0, TRIGGER / 5).stream().filter(up -> words(up) > 0 || has(up, "edges") || has(up, "has_bar")).count(), "little by little");
        assertTrue(all.subList(TRIGGER * 9 / 10, TRIGGER).stream().allMatch(up -> has(up, "edges")));
        assertTrue(all.subList(TRIGGER - 60, TRIGGER).stream().allMatch(up -> plain(up.get("big")).equalsIgnoreCase("RUN IF YOU CAN")));
        Map<String, String> first = all.get(TRIGGER);
        assertEquals("1", first.get("black"));
        assertEquals("OBLIVION", first.get("big").toUpperCase(Locale.ROOT));
        for (int at = 0; at < 60; at++) {
            Map<String, String> up = all.get(TRIGGER + at);
            assertTrue(strength(up) == 3 && has(up, "mark") && has(up, "edges"), "tick " + at);
            assertEquals(at < 5, has(up, "black"), "tick " + at);
        }
        assertTrue(all.subList(TRIGGER + 60, TRIGGER + 290).stream().allMatch(up -> strength(up) == 1 && !has(up, "mark") && !has(up, "edges")), "then it is calmer");
    }

    @Test
    void theQuestionMarkComesAndGoesWhileItLaughs() {
        List<Map<String, String>> laugh = play(false, 5).subList(TRIGGER + 300, TRIGGER + 500);
        long there = laugh.stream().filter(up -> has(up, "mark")).count();
        assertTrue(there > 30 && there < 130, there + " of 200 ticks");
        assertTrue(laugh.stream().allMatch(up -> has(up, "edges")));
        assertEquals(3, strength(laugh.getFirst()));
        assertEquals(1, strength(laugh.getLast()));
    }

    @Test
    void theTimerAndTheHealthBarComeAfterTheTrigger() {
        for (boolean calm : new boolean[]{false, true}) {
            List<Map<String, String>> all = play(calm, 9);
            for (int at = 0; at < all.size(); at++) {
                assertEquals(at >= TRIGGER + TIMER, timer(all.get(at)), "timer, tick " + at);
                assertEquals(at >= TRIGGER + BAR, has(all.get(at), "has_bar"), "health bar, tick " + at);
            }
            assertTrue(all.subList(TRIGGER + TIMER + 20, all.size()).stream().allMatch(up -> has(up, "title")));
        }
    }

    @Test
    void theClockCanBeReadForAQuarterOfEachSecond() {
        List<Map<String, String>> song = play(false, 9).subList(TRIGGER, TRIGGER + LENGTH + 1);
        assertEquals(50, readable(song.subList(TIMER, TIMER + 200), LENGTH - TIMER));
        assertEquals("0:00", song.getLast().get("time_last"));
    }

    /** In how many of these ticks the right time is there. In all others there is something as long that means nothing. */
    private static int readable(List<Map<String, String>> ticks, int left) {
        int readable = 0;
        for (Map<String, String> up : ticks) {
            assertEquals(left % 20 >= 15, has(up, "time"));
            if (has(up, "time")) {
                readable++;
                assertEquals("0:" + left / 20, up.get("time"));
            } else {
                assertEquals(4, up.get("clock").length());
            }
            left--;
        }
        return readable;
    }

    @Test
    void capitalAndSmallLettersAreMixed() {
        Set<String> seen = new HashSet<>();
        for (Map<String, String> up : play(false, 11)) if (has(up, "big")) seen.add(plain(up.get("big")));
        assertTrue(seen.size() > 40, "they change all the time");
        for (String word : seen) {
            assertNotEquals(word.toUpperCase(Locale.ROOT), word);
            assertNotEquals(word.toLowerCase(Locale.ROOT), word);
        }
        for (String word : USUAL.getStringList("words.screen")) {
            if (word.chars().filter(Character::isLetter).count() < 3) continue;
            for (long seed = 0; seed < 50; seed++) {
                String mixed = Mixed.of(word, seed);
                assertTrue(mixed.equalsIgnoreCase(word));
                assertTrue(mixed.chars().anyMatch(Character::isUpperCase) && mixed.chars().anyMatch(Character::isLowerCase), mixed);
                assertFalse(Pattern.compile("[A-Z]{3}|[a-z]{3}").matcher(mixed).find(), mixed);
            }
        }
    }

    @Test
    void nothingFlickersForWhoeverDoesNotWantIt() {
        List<Map<String, String>> all = play(true, 13);
        List<String> pictures = List.of("static_1", "static_2", "static_3", "noise_1", "title", "edges", "bar", "fill", "mark", "black", "big");
        int changes = 0;
        for (int at = 1; at < all.size(); at++) {
            Map<String, String> before = all.get(at - 1), now = all.get(at);
            if (pictures.stream().anyMatch(what -> !before.get(what).equals(now.get(what)))) changes++;
            assertFalse(has(now, "black") || strength(now) > 1, "tick " + at);
            assertFalse(has(now, "clock"), "the time can always be read");
        }
        assertTrue(changes <= 14, changes + " changes in 75 seconds");
    }

    @Test
    void theFilesAskForWhatThePluginSays() throws IOException {
        Set<String> asked = new HashSet<>();
        for (String part : List.of("huds", "images", "layouts")) {
            Matcher found = ASKED.matcher(Files.readString(FILES.resolve(part + "/oblivion.yml")));
            while (found.find()) asked.add(found.group(1));
        }
        assertEquals(new TreeSet<>(OblivionScreen.NOTHING.keySet()), new TreeSet<>(asked));
    }

    @Test
    void everyPictureIsThereAndCountedRight() {
        YamlConfiguration images = YamlConfiguration.loadConfiguration(FILES.resolve("images/oblivion.yml").toFile());
        assertTrue(images.getKeys(false).size() > 10);
        for (String name : images.getKeys(false)) {
            ConfigurationSection image = images.getConfigurationSection(name);
            List<String> files = new ArrayList<>(image.getStringList("files"));
            if (image.isString("file")) files.add(image.getString("file"));
            assertFalse(files.isEmpty(), name);
            for (String file : files) assertTrue(file.matches(NOT_HERE) || Files.isRegularFile(FILES.resolve("assets").resolve(file)), file);
            if (!image.isConfigurationSection("setting.listener")) continue;
            Matcher asked = ASKED.matcher(image.getString("setting.listener.value"));
            assertTrue(asked.find(), name);
            int most = image.getInt("setting.listener.max");
            assertEquals(asked.group(1).matches("(static|noise)_\\d") ? OblivionScreen.GRAINS : PICTURES.get(asked.group(1)), most, name);
            assertEquals(most, image.isInt("split") ? image.getInt("split") : files.size(), name + " has another number of pictures");
        }
    }

    @Test
    void theWordsAreWhereThePluginThinksTheyAre() {
        ConfigurationSection places = YamlConfiguration.loadConfiguration(FILES.resolve("huds/oblivion.yml").toFile()).getConfigurationSection("oblivion.layouts");
        int found = 0;
        for (String at : places.getKeys(false)) {
            Matcher word = Pattern.compile("oblivion_word_(\\d)_layout").matcher(places.getString(at + ".name"));
            if (!word.matches()) continue;
            assertEquals(WordPlaces.SPOTS.get(Integer.parseInt(word.group(1)) - 1), new WordPlaces.Spot(places.getInt(at + ".x"), places.getInt(at + ".y")));
            found++;
        }
        assertEquals(WordPlaces.SPOTS.size(), found);
    }
}
