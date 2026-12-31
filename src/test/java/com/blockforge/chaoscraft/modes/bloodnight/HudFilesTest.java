package com.blockforge.chaoscraft.modes.bloodnight;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** The files for BetterHud and the plugin have to agree about the screen of Blood Night. */
class HudFilesTest {
    private static final Path FOLDER = Path.of("betterhud/bloodnight");
    private static final Pattern ASKED = Pattern.compile("papi:chaoscraft_blood_(\\w+)");
    /** Made out of files that are not ours to give away, so they are only on the server. */
    private static final String NOT_HERE = "bloodnight/((static|noise)(_right)?_\\d+|giant_\\d|bar(_fill|_empty)?)\\.png";

    private static YamlConfiguration read(String part) {
        File file = FOLDER.resolve(part + "/bloodnight.yml").toFile();
        assertTrue(file.isFile(), file.getPath());
        return YamlConfiguration.loadConfiguration(file);
    }

    @Test
    void everythingItAsksForIsKnownAndUsed() throws IOException {
        Set<String> asked = new HashSet<>();
        for (String part : List.of("huds", "images", "layouts", "texts")) {
            Matcher found = ASKED.matcher(Files.readString(FOLDER.resolve(part + "/bloodnight.yml")));
            while (found.find()) asked.add(found.group(1));
        }
        assertEquals(new java.util.TreeSet<>(NightScreen.NOTHING.keySet()), new java.util.TreeSet<>(asked));
    }

    @Test
    void everyPictureIsThereAndCountedRight() {
        YamlConfiguration images = read("images");
        Map<String, Integer> counts = Map.of("title", 2, "fill", 100, "screen", NightScreen.SCREENS, "veil", NightScreen.SCREENS,
                "edges", NightScreen.SCREENS, "giant", NightScreen.GIANTS, "black", 1);
        for (String name : images.getKeys(false)) {
            ConfigurationSection image = images.getConfigurationSection(name);
            List<String> files = new ArrayList<>(image.getStringList("files"));
            if (image.isString("file")) files.add(image.getString("file"));
            assertFalse(files.isEmpty(), name);
            for (String file : files) assertTrue(file.matches(NOT_HERE) || Files.isRegularFile(FOLDER.resolve("assets").resolve(file)), file);
            if (!image.isConfigurationSection("setting.listener")) continue;
            Matcher asked = ASKED.matcher(image.getString("setting.listener.value"));
            assertTrue(asked.find(), name);
            String what = asked.group(1);
            int most = image.getInt("setting.listener.max");
            assertEquals(what.matches("(static|noise)_\\d") ? NightScreen.GRAINS : counts.get(what), most, name);
            assertEquals(most, image.isInt("split") ? image.getInt("split") : files.size(), name + " has another number of pictures");
        }
    }

    @Test
    void everyPartOfItIsThere() {
        Set<String> images = read("images").getKeys(false), used = new HashSet<>();
        YamlConfiguration layouts = read("layouts");
        for (String layout : layouts.getKeys(false)) {
            ConfigurationSection pictures = layouts.getConfigurationSection(layout + ".images");
            if (pictures != null) for (String at : pictures.getKeys(false)) used.add(pictures.getString(at + ".name"));
        }
        assertEquals(images, used);
        ConfigurationSection places = read("huds").getConfigurationSection("blood_night.layouts");
        Set<String> placed = new HashSet<>();
        for (String at : places.getKeys(false)) placed.add(places.getString(at + ".name"));
        assertEquals(layouts.getKeys(false), placed);
    }

    /** As big as the bars of the other modes, and its parts stay together on every screen: they have the same size and begin at the same place. */
    @Test
    void theHealthBarLooksLikeThoseOfTheOtherModes() {
        ConfigurationSection parts = read("layouts").getConfigurationSection("blood_bar_layout.images");
        assertEquals(3, parts.getKeys(false).size());
        ConfigurationSection words = read("layouts").getConfigurationSection("blood_bar_words_layout.texts.1");
        for (ConfigurationSection part : List.of(parts.getConfigurationSection("1"), parts.getConfigurationSection("2"), parts.getConfigurationSection("3"), words)) {
            assertEquals(0, part.getInt("x"));
            assertEquals(0, part.getInt("y"));
            assertEquals(3.2, part.getDouble("render-scale.x"));
            assertEquals(2.5, part.getDouble("render-scale.y"));
            assertTrue(part.getBoolean("render-scale.static-scale"));
        }
    }

    /** Where a word fits is worked out by the plugin, so it has to know where the places are. */
    @Test
    void theWordsAreWhereThePluginThinksTheyAre() {
        ConfigurationSection places = read("huds").getConfigurationSection("blood_night.layouts");
        int found = 0;
        for (String at : places.getKeys(false)) {
            Matcher word = Pattern.compile("blood_word_(\\d)_layout").matcher(places.getString(at + ".name"));
            if (!word.matches()) continue;
            NightScreen.Spot spot = NightScreen.SPOTS.get(Integer.parseInt(word.group(1)) - 1);
            assertEquals(spot, new NightScreen.Spot(places.getInt(at + ".x"), places.getInt(at + ".y")));
            found++;
        }
        assertEquals(NightScreen.SPOTS.size(), found);
    }
}
