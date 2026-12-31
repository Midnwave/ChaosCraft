package com.blockforge.chaoscraft.modes.bloodnight;

import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/** Looks whether what a screen says makes sense, for the tests: BetterHud draws whatever it is told. */
final class ScreenCheck {
    /** How many pictures there are of each kind. Zero is none of them. */
    private static final Map<String, Integer> PICTURES = Map.of("title", 2, "fill", 100, "screen", NightScreen.SCREENS, "veil", NightScreen.SCREENS,
            "edges", NightScreen.SCREENS, "giant_far", NightScreen.GIANTS, "giant_near", NightScreen.GIANTS, "giant_face", NightScreen.GIANTS, "black", 1);
    /** Only one of each of these can be up at a time. */
    private static final List<List<String>> EITHER = List.of(List.of("static_1", "static_2", "static_3"), List.of("noise_1", "noise_2", "noise_3"),
            List.of("clock", "time", "time_red"), List.of("screen", "veil"), List.of("giant_far", "giant_near", "giant_face"));
    private static final Pattern NUMBER = Pattern.compile("\\d{1,3}"), TIME = Pattern.compile("\\d+:\\d\\d"), CLOCK = Pattern.compile("|[^:]+:[^:]{2}"),
            SCRATCHY = Pattern.compile("[A-Z !?'-]*"), SPACE = Pattern.compile("<space:\\d+>"), SIGNS = Pattern.compile("[<>]");

    private ScreenCheck() {}

    /** @param screen gives what a placeholder says for its name @return what is wrong in plain words, or null when nothing is */
    static String wrong(UnaryOperator<String> screen) {
        for (String name : NightScreen.NOTHING.keySet()) {
            String says = screen.apply(name);
            if (says == null) return name + " does not say anything";
            if (!isUp(screen) && isUp(name, says)) return name + " says " + says + " although there is no screen";
            Integer most = name.startsWith("static_") || name.startsWith("noise_") ? Integer.valueOf(NightScreen.GRAINS) : PICTURES.get(name);
            if (most != null && !(NUMBER.matcher(says).matches() && Integer.parseInt(says) <= most)) return "there is no picture " + says + " of " + name;
            if (most == null && SIGNS.matcher(SPACE.matcher(says).replaceAll("")).find()) return name + " has signs in it that are no letters: " + says;
        }
        for (List<String> group : EITHER) {
            List<String> up = group.stream().filter(name -> isUp(name, screen.apply(name))).toList();
            if (up.size() > 1) return up + " are up at the same time";
        }
        for (String name : List.of("time", "time_red")) {
            if (has(screen, name) && !TIME.matcher(screen.apply(name)).matches()) return "the time is " + screen.apply(name);
        }
        if (!CLOCK.matcher(screen.apply("clock")).matches()) return "the clock says " + screen.apply("clock");
        for (int place = 1; place <= NightScreen.SPOTS.size(); place++) {
            String scratchy = screen.apply("scary_" + place);
            if (!scratchy.isEmpty() && !screen.apply("word_" + place).isEmpty()) return "there are two words at place " + place;
            if (!isScratchy(scratchy)) return "the scratchy letters do not have all of " + scratchy;
        }
        if (words(screen) > 2) return words(screen) + " words are up at the same time";
        return isScratchy(screen.apply("screen_word")) ? null : "the scratchy letters do not have all of " + screen.apply("screen_word");
    }

    private static boolean isScratchy(String text) {
        return SCRATCHY.matcher(SPACE.matcher(text).replaceAll(" ")).matches();
    }

    static boolean isUp(UnaryOperator<String> screen) {
        return screen.apply("hud").equals("true");
    }

    private static boolean isUp(String name, String says) {
        return !says.equals(NightScreen.NOTHING.get(name));
    }

    /** Is this on it right now? */
    static boolean has(UnaryOperator<String> screen, String name) {
        return isUp(name, screen.apply(name));
    }

    /** How many places have a word right now. */
    static int words(UnaryOperator<String> screen) {
        return (int) IntStream.rangeClosed(1, NightScreen.SPOTS.size()).filter(place -> has(screen, "word_" + place) || has(screen, "scary_" + place)).count();
    }
}
