package com.blockforge.chaoscraft.api.mode;

import java.util.List;
import java.util.regex.Pattern;

/**
 * What a mode can color. The biome datapack has four dials for each, 0 to 255: the first takes the
 * usual color away, the others put red, green and blue in its place.
 */
public enum ModeTint {
    /** Every light source: torches, lava, glowstone, lamps. */
    LIGHT("light-color", "light"),
    /** Sun and moon light, clouds, dark places and night vision. */
    WORLD("world-tint", "world"),
    /** What the fog fades into, instead of the biome's own. */
    FOG("fog-color", "fog_color"),
    /** The glow over the horizon that is usually only there at dusk and dawn. */
    SUNSET("sunset-glow", "sunset");

    static final List<String> DIALS = List.of("base", "red", "green", "blue");
    private static final Pattern COLOR = Pattern.compile("#[0-9a-fA-F]{6}");

    private final String section;
    private final String clock;

    ModeTint(String section, String clock) {
        this.section = section;
        this.clock = clock;
    }

    /** Where a mode's file says whether it is on. */
    public String enabledPath() {
        return section + ".enabled";
    }

    /** Where a mode's file keeps the color. */
    public String colorPath() {
        return section + ".color";
    }

    /** The datapack's name for one of {@link #DIALS}. */
    String clock(String dial) {
        return clock + "_" + dial;
    }

    public static boolean isColor(String text) {
        return text != null && COLOR.matcher(text).matches();
    }

    /** Where the dials stand for a color like #3366FF, or for nothing at all when it is null. */
    static int[] dials(String color) {
        if (!isColor(color)) return new int[DIALS.size()];
        int rgb = Integer.parseInt(color.substring(1), 16);
        return new int[]{255, rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255};
    }
}