package com.blockforge.chaoscraft.modes.daybreak;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The timer's BetterHud files, which the commands in daybreak.yml put on the screen. */
class DaybreakHudTest {
    private static final File FOLDER = new File("betterhud/daybreak");

    private static YamlConfiguration read(String kind) {
        File file = new File(FOLDER, kind + "/daybreak.yml");
        assertTrue(file.isFile(), file + ": run tools/daybreak/make_daybreak.py");
        return YamlConfiguration.loadConfiguration(file);
    }

    @Test
    void everyPictureAndLayoutIsThere() {
        YamlConfiguration images = read("images"), layouts = read("layouts"), huds = read("huds");
        for (String image : images.getKeys(false)) {
            assertTrue(new File(FOLDER, "assets/" + images.getString(image + ".file")).isFile(), image);
        }
        for (String layout : layouts.getKeys(false)) {
            ConfigurationSection used = layouts.getConfigurationSection(layout + ".images");
            for (String key : used.getKeys(false)) {
                assertTrue(images.contains(used.getString(key + ".name")), layout + " " + key);
            }
        }
        for (String hud : huds.getKeys(false)) {
            assertTrue(layouts.contains(huds.getString(hud + ".layouts.1.name")), hud);
        }
    }

    @Test
    void theLittleSunHasOnePlaceForEveryStep() {
        ConfigurationSection images = read("layouts").getConfigurationSection("daybreak_layout.images");
        Set<String> places = new HashSet<>();
        int before = Integer.MIN_VALUE;
        for (int step = 0; step < DaybreakMode.STEPS; step++) {
            ConfigurationSection sun = images.getConfigurationSection("sun_" + step);
            assertNotNull(sun, "step " + step);
            assertEquals("papi:chaoscraft_daybreak_step", sun.getString("conditions.1.first"));
            assertTrue(places.add(sun.getString("conditions.1.second")));
            assertTrue(places.contains("'" + step + "'"));
            assertTrue(sun.getInt("x") > before, "it only ever moves on");
            before = sun.getInt("x");
        }
        assertFalse(images.contains("sun_" + DaybreakMode.STEPS));
    }

    @Test
    void theCommandsUseTheseHuds() {
        YamlConfiguration file = new YamlConfiguration();
        DaybreakConfig.fill(file);
        Set<String> huds = read("huds").getKeys(false);
        for (String list : List.of("on-start-commands", "on-player-ready-commands", "on-end-commands")) {
            for (String line : file.getStringList(list)) {
                if (!line.startsWith("betterhud ")) continue;
                assertTrue(huds.contains(line.substring(line.lastIndexOf(' ') + 1)), line);
            }
        }
    }
}
