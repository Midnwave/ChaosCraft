package com.blockforge.chaoscraft.modes.bloodnight;

import java.util.List;
import java.util.Locale;

/**
 * A word as BetterHud can show it. Words in capitals get the scratchy letters, everything else, like the lines
 * that look like errors, gets plain ones.
 *
 * @param text  what is asked for, with {@code %player%} where the name of whoever looks at it belongs
 * @param shout it is all in capitals
 */
record HudWord(String text, boolean shout) {
    static final HudWord NONE = new HudWord("", false);
    private static final String NAME = "%player%";
    /** BetterHud would take these for something else than letters. */
    private static final String NOT_SHOWN = "[<>\\[\\]\\\\\u00a7&\\p{Cntrl}]";

    static HudWord of(String text) {
        String clean = clean(text == null ? "" : text), own = clean.replace(NAME, "");
        return clean.isEmpty() ? NONE : new HudWord(clean, own.equals(own.toUpperCase(Locale.ROOT)));
    }

    static List<HudWord> of(List<String> words) {
        return words.stream().map(HudWord::of).toList();
    }

    private static String clean(String text) {
        return text.replaceAll(NOT_SHOWN, "").strip();
    }

    /** What it says to one player. */
    String to(String player) {
        if (!text.contains(NAME)) return text;
        String name = clean(player);
        return text.replace(NAME, shout ? name.toUpperCase(Locale.ROOT) : name);
    }

    /** The scratchy font has no digits and only a few signs. Whatever has one it does not know gets plain letters. */
    boolean isScratchy(String player) {
        return shout && to(player).chars().allMatch(c -> c >= 'A' && c <= 'Z' || " !?'-".indexOf(c) >= 0);
    }

    /**
     * The text for the HUD.
     *
     * @param gap how wide a space is there. By itself it is four pixels, however big the letters are
     */
    String shown(String player, int gap) {
        return to(player).replace(" ", "<space:" + gap + ">");
    }
}
