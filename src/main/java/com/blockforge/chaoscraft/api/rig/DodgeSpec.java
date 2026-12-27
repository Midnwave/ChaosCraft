package com.blockforge.chaoscraft.api.rig;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** The description of one dodge attack: what it is called, how it is beaten and what can be tuned. */
public record DodgeSpec(String id, String name, Kind kind, int tier, Set<Move> moves, boolean harmless,
                        String howTo, List<Option> options, Supplier<DodgeScript> script) {

    /** A structure aimed at someone, a set piece for the whole arena, or a ModelEngine boss. */
    public enum Kind { BLOCK, ARENA, MODEL }

    /** What an attack asks of the player, so two that contradict each other are not sent together. */
    public enum Move { JUMP, SNEAK, REPOSITION, KEEP_MOVING, COVER, TEAM, STAND_STILL }

    /** A tunable number with safe limits. */
    public record Option(String name, double value, double min, double max, String label) {}

    public static Option option(String name, double value, double min, double max, String label) {
        return new Option(name, value, min, max, label);
    }

    /** Builds a spec, putting the knobs every attack has in front of its own. */
    public static DodgeSpec of(String id, String name, Kind kind, int tier, Set<Move> moves, boolean harmless,
                               String howTo, int warningTicks, double damage, double damagePercent,
                               Supplier<DodgeScript> script, Option... own) {
        List<Option> options = new ArrayList<>();
        options.add(option("warning-ticks", warningTicks, 10, 200, "Warning before it can hurt (20 = 1 second)"));
        options.add(option("speed", 1.0, 0.4, 2.5, "How fast it moves"));
        options.add(option("size", 1.0, 0.6, 1.8, "How big it is"));
        if (!harmless) {
            options.add(option("damage", damage, 0, 100000, "Damage per hit, half hearts (amount mode)"));
            options.add(option("damage-percent", damagePercent, 0, 100, "Damage per hit, % of health (percent mode)"));
            options.add(option("shackles", 1, 0, 3, "Shackles added per hit"));
        }
        options.addAll(List.of(own));
        return new DodgeSpec(id, name, kind, tier, moves, harmless, howTo, List.copyOf(options), script);
    }

    public Map<String, Double> defaults() {
        Map<String, Double> values = new LinkedHashMap<>();
        for (Option option : options) values.put(option.name(), option.value());
        return values;
    }
}
