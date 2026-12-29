package com.blockforge.chaoscraft.api.rig;

import com.blockforge.chaoscraft.api.combat.Limit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The description of one attack: what it is called, how it is beaten and what can be tuned.
 *
 * @param tier     1 easy, 2 medium, 3 hard. 4 is never picked at random: the mode asks for it by name.
 * @param category which of the mode's sets it counts toward
 */
public record DodgeSpec(String id, String name, Kind kind, int tier, Set<Move> moves, boolean harmless,
                        String howTo, List<Option> options, Supplier<DodgeScript> script, Category category) {

    /** A structure aimed at someone, a set piece for the whole arena, or a ModelEngine boss. */
    public enum Kind { BLOCK, ARENA, MODEL }

    /**
     * The sets every mode is filled with. DODGE asks for a particular move, BLOCK_DISPLAY is a big
     * structure that strikes, ENVIRONMENTAL turns the arena against you, MODEL_ENGINE is a creature,
     * UNIQUE is something only that mode could have, and CLASSIC is the simple kind: it appears, stays a
     * while and hurts whoever is within its radius ({@link Aura}).
     */
    public enum Category { BLOCK_DISPLAY, DODGE, ENVIRONMENTAL, MODEL_ENGINE, UNIQUE, CLASSIC }

    /** "keep-up": it slides along with players who walk out of its area. */
    public static final int COMES_ALONG = 1;
    /** "keep-up": it folds away and comes up again ahead of them. */
    public static final int CUTS_OFF = 2;

    /** The same attacks, counted in another category. */
    public static List<DodgeSpec> in(Category category, List<DodgeSpec> specs) {
        return specs.stream().map(spec -> new DodgeSpec(spec.id, spec.name, spec.kind, spec.tier, spec.moves,
                spec.harmless, spec.howTo, spec.options, spec.script, category)).toList();
    }

    /** The same attacks, none of them coming after anyone: for modes where players are already on the run. */
    public static List<DodgeSpec> stayingPut(List<DodgeSpec> specs) {
        return specs.stream().map(spec -> spec.with("keep-up", 0).with(Aura.CHASE, 0)).toList();
    }

    /**
     * The same attacks, with the chain edge switched on for those named: walls that come at you,
     * which walking round the end of would beat.
     */
    public static List<DodgeSpec> fenced(List<DodgeSpec> specs, String... ids) {
        return with(specs, "chain-edge", 1, ids);
    }

    /**
     * The same attacks, with those named cutting players off instead of sliding after them: things
     * that stand on the ground, which look better coming up again ahead than being dragged along.
     */
    public static List<DodgeSpec> cuttingOff(List<DodgeSpec> specs, String... ids) {
        return with(specs, "keep-up", CUTS_OFF, ids);
    }

    /**
     * The same attacks, some of them harder to get away from by running about: one a line,
     * {@code id aim-ahead keep-up-room}. The numbers come from trying them out on stand-in players who
     * run in circles or hide in corners, and are the gentlest that catch them.
     */
    public static List<DodgeSpec> sharpened(List<DodgeSpec> specs, String table) {
        List<DodgeSpec> result = specs;
        for (String row : table.split("\n")) {
            if (row.isBlank()) continue;
            String[] cell = row.trim().split("\\s+");
            result = with(result, "aim-ahead", Double.parseDouble(cell[1]), cell[0]);
            result = with(result, "keep-up-room", Double.parseDouble(cell[2]), cell[0]);
        }
        return result;
    }

    private static List<DodgeSpec> with(List<DodgeSpec> specs, String setting, double value, String... ids) {
        List<String> missing = new ArrayList<>(List.of(ids));
        List<DodgeSpec> result = specs.stream()
                .map(spec -> missing.remove(spec.id) ? spec.with(setting, value) : spec).toList();
        if (!missing.isEmpty()) throw new IllegalArgumentException("No attack called " + missing);
        return result;
    }

    /** This attack with one of its settings starting at another value. */
    private DodgeSpec with(String setting, double value) {
        List<Option> changed = options.stream().map(option -> option.name().equals(setting)
                ? option.at(value) : option).toList();
        return new DodgeSpec(id, name, kind, tier, moves, harmless, howTo, changed, script, category);
    }

    /**
     * What an attack asks of the player, so two that contradict each other are not sent together.
     * AREA marks a simple "do not stand there" attack that walking or running away also beats.
     * STRIKE onwards, apart from AREA, are jobs to get done: break it, punch something back, gather,
     * carry, hold a spot, group up, spread out, lure it, find the real one, or do things in order.
     */
    public enum Move {
        JUMP, SNEAK, REPOSITION, KEEP_MOVING, COVER, TEAM, STAND_STILL, LOOK_AWAY, WATCH, STRIKE, AREA,
        REFLECT, GATHER, CARRY, HOLD, HUDDLE, SCATTER, LURE, UNMASK, ORDER
    }

    /**
     * A tunable number with safe limits.
     *
     * @param words for one that is really a choice: what 0, 1, 2... stand for. Empty for a plain number.
     */
    public record Option(String name, double value, double min, double max, String label, List<String> words) {

        /** The same option starting at another value. */
        public Option at(double other) {
            return new Option(name, other, min, max, label, words);
        }
    }

    public static Option option(String name, double value, double min, double max, String label) {
        return new Option(name, value, min, max, label, List.of());
    }

    /** One of a few ways, counted from 0. The panel shows the words instead of a number. */
    public static Option choice(String name, int value, String label, String... words) {
        return new Option(name, value, 0, words.length - 1, label, List.of(words));
    }

    /** Something that is on or off: 1 or 0 in the files, a switch on the panel. */
    public static Option toggle(String name, boolean on, String label) {
        return choice(name, on ? 1 : 0, label, "off", "on");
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
            put(options, option("damage", damage, 0, Limit.NONE, "Damage per hit, half hearts (amount mode)"));
            put(options, option("damage-percent", damagePercent, 0, Limit.NONE, "Damage per hit, % of health (percent mode)"));
            put(options, option("shackles", 1, 0, 3, "Shackles or status stacks added per hit"));
            // Walking off is no way out of most attacks. Only simple "do not stand there" attacks
            // are meant to be walked away from.
            boolean creature = kind == Kind.MODEL;
            boolean follows = !moves.contains(Move.AREA);
            put(options, creature ? toggle("keep-up", follows, "Comes after players who walk off")
                    : choice("keep-up", follows ? COMES_ALONG : 0, "When players walk off",
                    "stays put", "slides after them", "cuts them off"));
            if (creature) {
                put(options, option("keep-up-speed", 8, 0, 16, "How fast it comes after them, blocks a second "
                        + "(sprinting is 5.6). It goes faster still after anyone who is faster"));
            }
            put(options, option("keep-up-room", 1, 0.3, 1,
                    "Room to move before it comes along (1 = its whole area, 0.5 = half way to the edge)"));
            put(options, option("aim-ahead", 0, 0, 40,
                    "How far ahead of a runner it aims, in ticks (0 = at where they are now)"));
            // Not "walls": many attacks already count their walls under that name
            put(options, toggle("chain-edge", false, "Chain edge that keeps players inside"));
        }
        if (kind == Kind.MODEL) {
            put(options, option("health", 500, 20, 200000, "Boss health for one player, half hearts"));
            put(options, option("hitbox", 3, 1, 12, "Height of the part players can hit, blocks"));
        }
        for (Option extra : own) put(options, extra);
        return new DodgeSpec(id, name, kind, tier, moves, harmless, howTo, List.copyOf(new ArrayList<>(options.values())),
                script, switch (kind) {
                    case BLOCK -> Category.BLOCK_DISPLAY;
                    case ARENA -> Category.ENVIRONMENTAL;
                    case MODEL -> Category.MODEL_ENGINE;
                });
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
