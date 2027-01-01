package com.blockforge.chaoscraft.api.hud;

import java.util.Random;

/** Texts the way BetterHud can show them. */
public final class HudText {
    /** BetterHud would take these for something else than letters. */
    private static final String NOT_SHOWN = "[<>\\[\\]\\\\\u00a7&\\p{Cntrl}]";
    private static final String GIBBERISH = "$?ABCDEFGHJKLPRSTUZ0123456789";

    private HudText() {}

    /** Only what can be shown of it. */
    public static String clean(String text) {
        return text == null ? "" : text.replaceAll(NOT_SHOWN, "").strip();
    }

    /** @param gap how wide a space is there. By itself it is four pixels, however big the letters are */
    public static String spaced(String text, int gap) {
        return text.replace(" ", "<space:" + gap + ">");
    }

    /** A clock nobody can read, as wide as that time, so that nothing jumps. */
    public static String gibberish(String time, Random random) {
        StringBuilder text = new StringBuilder();
        for (char c : time.toCharArray()) text.append(c == ':' ? c : GIBBERISH.charAt(random.nextInt(GIBBERISH.length())));
        return text.toString();
    }
}
