package com.blockforge.chaoscraft.modes.daybreak;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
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

    /** BetterHud starts every picture of a layout at the same left side, whatever its own align says. */
    @Test
    void everythingOnTheTrackStaysOnTheTrack() throws IOException {
        YamlConfiguration files = read("images");
        ConfigurationSection layout = read("layouts").getConfigurationSection("daybreak_layout");
        assertFalse(layout.contains("offset"), "the widest picture, the bar, is in the middle of the screen");
        int wide = picture(files, "daybreak_bar").getWidth(), little = picture(files, "daybreak_sun").getWidth();
        for (String key : layout.getConfigurationSection("images").getKeys(false)) {
            int x = layout.getInt("images." + key + ".x");
            assertTrue(x >= 0 && x + (key.startsWith("sun_") ? little : wide) <= wide, key + " at " + x);
        }
    }

    @Test
    void theHeatFillsItsFrameInTheCorner() throws IOException {
        YamlConfiguration files = read("images");
        ConfigurationSection corner = read("huds").getConfigurationSection("daybreak_timer_static.layouts.2");
        assertEquals("daybreak_heat_layout", corner.getString("name"));
        assertEquals(0, corner.getInt("x"));
        assertEquals(100, corner.getInt("y"));
        ConfigurationSection layout = read("layouts").getConfigurationSection("daybreak_heat_layout");
        assertEquals("left", layout.getString("offset"));
        BufferedImage frame = picture(files, "daybreak_heat_frame"), fill = picture(files, "daybreak_heat");
        int left = layout.getInt("images.heat.x") - layout.getInt("images.heat_frame.x");
        int top = layout.getInt("images.heat.y") - layout.getInt("images.heat_frame.y");
        int right = left + fill.getWidth() - 1, bottom = top + fill.getHeight() - 1;
        int inside = frame.getRGB(left, top);
        // The same dark ground under all of the fill, and the edge of the frame right around it
        for (int x : new int[]{left, right}) for (int y : new int[]{top, bottom}) assertEquals(inside, frame.getRGB(x, y));
        for (int x : new int[]{left - 1, right + 1}) assertNotEquals(inside, frame.getRGB(x, top));
        for (int y : new int[]{top - 1, bottom + 1}) assertNotEquals(inside, frame.getRGB(left, y));
        assertTrue(layout.getInt("images.heat_frame.y") + frame.getHeight() <= 0, "it is not under the edge of the screen");
        // On 1920 by 1080 with the biggest scale the off hand slot begins at 120
        assertTrue(layout.getInt("images.heat_frame.x") + frame.getWidth() <= 120);
        assertEquals(0, fill.getWidth() % files.getInt("daybreak_heat.split"), "each step is a whole number of pixels");
    }

    private static BufferedImage picture(YamlConfiguration images, String name) throws IOException {
        return ImageIO.read(new File(FOLDER, "assets/" + images.getString(name + ".file")));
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
