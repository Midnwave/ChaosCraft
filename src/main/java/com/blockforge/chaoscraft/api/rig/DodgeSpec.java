package com.blockforge.chaoscraft.api.rig;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The description of one dodge attack: what it is called, how it is beaten and what can be tuned.
 *
 * @param tier 1 easy, 2 medium, 3 hard. 4 is never picked at random: the mode asks for it by name.
 */
public record DodgeSpec(String id, String name, Kind kind, int tier, Set<Move> moves, boolean harmless,
                        String howTo, List<Option> options, Supplier<DodgeScript> script) {

    /** A structure aimed at someone, a set piece for the whole arena, or a ModelEngine boss. */
    public enum Kind { BLOCK, ARENA, MODEL }

    /**
     * What an attack asks of the player, so two that contradict each other are not sent together.
     * AREA marks a simple "do not stand there" attack that walking or running away also beats.
     */
    public enum Move {
        JUMP, SNEAK, REPOSITION, KEEP_MOVING, COVER, TEAM, STAND_STILL, LOOK_AWAY, WATCH, STRIKE, AREA
    }

    /** A tunable number with safe limits. */
    public record Option(String name, double value, double min, double max, String label) {}

    public static Option option(String name, double value, double min, double max, String label) {
        return new Option(name, value, min, max, label);
    }

    /**
     * Builds a spec, putting the knobs every attack has in front of its own. A boss also gets
     * "health" and "hitbox"; give an option of the same name to change their defaults.
     */
    public static DodgeSpec of(String id, String name, Kind kind, int tier, Set<Move> moves, boolean harmless,
                               String howTo, int warningTicks, double damage, double damagePercent,
                               Supplier<DodgeScript> script, Option... own) {
        Map<String, Option> options = new LinkedHashMap<>();
        put(options, option("warning-ticks", warningTicks, 10, 200, "Warning before it can hurt (20 = 1 second)"));
        put(options, option("speed", 1.0, 0.4, 2.5, "How fast it moves"));
        put(options, option("size", 1.0, 0.6, 1.8, "How big it is"));
        if (!harmless) {
            put(options, option("damage", damage, 0, 100000, "Damage per hit, half hearts (amount mode)"));
            put(options, option("damage-percent", damagePercent, 0, 100, "Damage per hit, % of health (percent mode)"));
            put(options, option("shackles", 1, 0, 3, "Shackles added per hit (Chain mode)"));
        }
        if (kind == Kind.MODEL) {
            put(options, option("health", 500, 20, 200000, "Boss health for one player, half hearts"));
            put(options, option("hitbox", 3, 1, 12, "Height of the part players can hit, blocks"));
        }
        for (Option extra : own) put(options, extra);
        return new DodgeSpec(id, name, kind, tier, moves, harmless, howTo, List.copyOf(new ArrayList<>(options.values())),
                script);
    }

    private static void put(Map<String, Option> options, Option option) {
        options.put(option.name(), option);
    }

    public Map<String, Double> defaults() {
        Map<String, Double> values = new LinkedHashMap<>();
        for (Option option : options) values.put(option.name(), option.value());
        return values;
    }
}
