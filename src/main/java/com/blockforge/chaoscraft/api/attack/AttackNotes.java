package com.blockforge.chaoscraft.api.attack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the numbers of an attack do, in plain words. The panel shows these texts under each number and the
 * files have them as comments, so both always say the same.
 */
public final class AttackNotes {
    private AttackNotes() {}

    /** @param older how the comments began that earlier versions of the plugin wrote into the files */
    private record Note(String text, List<String> older) {}

    /** The settings any attack can have, by their key in the file. */
    private static final Map<String, Note> COMMON = new LinkedHashMap<>();

    private static void note(String key, String text, String... older) {
        COMMON.put(key, new Note(text, List.of(older)));
    }

    static {
        note("damage-mode", "amount = a hit takes the same half hearts from everyone. percent = it takes a share of each player's max health.",
                "amount = hits take");
        note("enabled", "false = this attack never comes. Its other settings are kept.", "Set to false");
        note("chance", "Compared with the other attacks: 2 = comes twice as often as one with 1, 0 = never.",
                "Relative weight", "How often it is picked compared");
        note("cooldown-ticks", "Once it has begun, it cannot come again for this long. 20 ticks = 1 second.",
                "Minimum ticks", "Shortest time before");
        // From here on only for an attack that is not run by its options alone
        note("duration-ticks", "It is gone again after this long. 20 ticks = 1 second.", "How long (in ticks)");
        note("damage", "What every hit takes from players inside its damage radius. 0 = it does not hurt.", "Base damage");
        note("damage-radius", "Players this close to its middle are hurt. More = further to run to get away from it.",
                "Radius in blocks around");
        note("ticks-between-damage", "How often players inside are hurt: 20 = once a second. Less = much more damage.",
                "How often (in ticks)");
        note("damage-delay-ticks", "Time to get away before it begins to hurt. 20 ticks = 1 second, 0 = it hurts at once.",
                "Number of ticks after spawning");
        note("impact-damage", "For attacks that crash down: what the crash takes, once, from everyone near it.",
                "One-time damage");
        note("impact-radius", "For attacks that crash down: how many blocks from the crash players are still hurt by it.",
                "Radius in blocks of the impact");
        note("damage-on-impact-only", "true = only the crash itself hurts, not standing near it afterwards.",
                "For falling or projectile-style");
        note("tracks-player", "true = the area it hurts in stays on the player it came for, so running does not help.",
                "If true, this attack continuously");
        note("follow-ai-enabled", "true = it creeps toward the nearest player.", "If true, this attack drifts");
        note("follow-ai-walk-speed", "How fast it creeps, in blocks a tick. Players walk 0.22 and sprint 0.28.",
                "Blocks per tick");
        note("modelengine-scale", "Size of its creature: a number such as 1.5, or auto = a wider damage radius makes it bigger.",
                "Scale of the ModelEngine");
        note("hit-damage", "What single hits of this attack take. \"added\" is how much one grows, \"max\" is where that ends.",
                "Damage for the specific hits");
    }

    /** What each hit under "hit-damage" says on the panel. */
    public static final String HIT = "What this one hit of the attack takes. 0 = it does not hurt.";

    public static Set<String> keys() {
        return COMMON.keySet();
    }

    /** What a setting does that any attack can have. */
    public static String of(String key) {
        return COMMON.get(key).text;
    }

    /** How the comments began that older versions wrote above this key. Anything else there is from staff. */
    static List<String> older(String key) {
        return COMMON.get(key).older;
    }

    /** What a short label leaves out: that its number is a time in ticks, or how many of something there are. */
    static String unit(String name, String label) {
        if (label.contains("20 = ")) return "";
        if (name.endsWith("-ticks") || label.startsWith("Ticks ") || label.contains(" ticks")) return "20 ticks = 1 second.";
        // "Throws", "Egg sacs", but not "Crush radius"
        return label.matches("([A-Z][a-z]+ )?[A-Za-z-]+(?<![su])s") ? "How many there are in one attack." : "";
    }
}
