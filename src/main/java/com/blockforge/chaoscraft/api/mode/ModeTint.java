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
    WORLD("world-tint", "world");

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

    /** @param done 0 is still {@code from}, 1 is {@code to} */
    static int[] between(int[] from, int[] to, float done) {
        int[] now = new int[from.length];
        for (int i = 0; i < now.length; i++) now[i] = Math.round(from[i] + (to[i] - from[i]) * done);
        return now;
    }
}