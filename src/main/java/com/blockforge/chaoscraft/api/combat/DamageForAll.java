package com.blockforge.chaoscraft.api.combat;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * One range of damage for every attack of a mode. While a mode has it on, each hit does a random
 * number out of that range instead of the attack's own: one range for attacks that do a set amount,
 * another for those that take a share of health.
 */
public final class DamageForAll {
    private DamageForAll() {}

    public static final String ROOT = "damage-for-all";
    public static final String ENABLED = ROOT + ".enabled";

    /** What a hit may do: anything from the least to the most. */
    public record Range(double least, double most) {
        /** The wrong way round counts as well. */
        public Range {
            if (most < least) {
                double low = most;
                most = least;
                least = low;
            }
        }

        public Range times(double factor) {
            return new Range(least * factor, most * factor);
        }

        public double pick() {
            return most > least ? least + ThreadLocalRandom.current().nextDouble() * (most - least) : least;
        }
    }

    private record Both(Range amount, Range percent) {}

    private static final Map<String, Both> ACTIVE = new ConcurrentHashMap<>();

    /** Puts the settings in a mode's file, switched off. */
    public static void addTo(FileConfiguration file) {
        put(file, "enabled", false, "Every hit of every attack does a random amount between the numbers below,",
                "instead of what each attack is set to. Bosses, mobs, lava and the like keep their own damage.");
        put(file, "amount-min", 10.0, "The least, in half hearts, for attacks that do a set amount.");
        put(file, "amount-max", 30.0, "The most, in half hearts, for attacks that do a set amount.");
        put(file, "percent-min", 5.0, "The least, in % of max health, for attacks set to a share of health.");
        put(file, "percent-max", 20.0, "The most, in % of max health, for attacks set to a share of health.");
    }

    private static void put(FileConfiguration file, String name, Object value, String... comment) {
        file.set(ROOT + "." + name, value);
        file.setComments(ROOT + "." + name, List.of(comment));
    }

    /** Takes over what a mode's file says. */
    public static void read(String mode, ConfigurationSection file) {
        if (file.getBoolean(ENABLED, false)) {
            ACTIVE.put(mode, new Both(range(file, "amount", 10, 30), range(file, "percent", 5, 20)));
        } else {
            ACTIVE.remove(mode);
        }
    }

    private static Range range(ConfigurationSection file, String kind, double least, double most) {
        return new Range(Math.max(0, file.getDouble(ROOT + "." + kind + "-min", least)),
                Math.max(0, file.getDouble(ROOT + "." + kind + "-max", most)));
    }

    /** The range every attack of this mode uses, or null when each has its own number. */
    public static Range of(String mode, boolean percent) {
        Both both = ACTIVE.get(mode);
        return both == null ? null : percent ? both.percent() : both.amount();
    }

    /**
     * What one hit of an attack may do.
     *
     * @param own what the attack itself is set to; one that is set to nothing stays harmless
     */
    public static Range of(String mode, boolean percent, double own) {
        Range all = own > 0 ? of(mode, percent) : null;
        return all == null ? new Range(own, own) : all;
    }
}