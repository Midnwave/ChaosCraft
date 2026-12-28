package com.blockforge.chaoscraft.services.mobspawn;

import org.bukkit.entity.EntityType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a single mob type that can be spawned during a mode: a MythicMobs mob, a vanilla mob, or
 * one of the plugin's own mobs made on the panel (see {@code mobs.yml}).
 *
 * <p>Configuration example in YAML:
 * <pre>
 *   mobs:
 *     - id: "NightmareHound"      # MythicMobs internal mob ID
 *       type: mythicmobs           # "mythicmobs", "vanilla" or "custom"
 *       weight: 10                 # Spawn weight (higher = more likely)
 *       min-count: 1              # Minimum mobs per spawn wave
 *       max-count: 3              # Maximum mobs per spawn wave
 *       health: 1500              # These numbers count instead of the mob's own, which
 *       damage: 20                # is what it has when they are left out: see MobStat
 *       speed: 0.3
 *       follow-range: 40
 *       health-multiplier: 1.0    # Used when health is not set
 *       damage-multiplier: 1.0    # Used when damage is not set
 *       max-alive: 3              # Most of this mob alive at once. 0 = no limit
 *       cooldown-seconds: 30      # Wait before this mob can be picked again
 *       start-after-seconds: 60   # Not before this far into the round
 *       enabled: true
 * </pre>
 */
public class MobSpawnEntry {

    /**
     * Limits and exact numbers on top of the plain entry. A limit of zero means there is none.
     *
     * @param stats the numbers that count instead of the mob's own
     */
    public record Rules(boolean enabled, int maxAlive, int cooldownSeconds, int startAfterSeconds,
                        Map<MobStat, Double> stats) {
        public static final Rules NONE = new Rules(true, 0, 0, 0, Map.of());

        public Rules {
            stats = Map.copyOf(stats);
        }

        public Rules withStats(Map<MobStat, Double> other) {
            return new Rules(enabled, maxAlive, cooldownSeconds, startAfterSeconds, other);
        }
    }

    private final String id;
    private final MobType type;
    private final int weight;
    private final int minCount;
    private final int maxCount;
    private final double healthMultiplier;
    private final double damageMultiplier;
    private final Rules rules;

    /**
     * Optional per-mob override map for the Chain mode chain-attack gimmick.
     * Parsed from YAML's {@code chain-attack:} sub-block on the entry. Keys
     * recognised by ChainAttackSystem:
     * <ul>
     *   <li>{@code enabled} — boolean, override system-wide on/off</li>
     *   <li>{@code reach-radius} — double, override chain reach in blocks</li>
     *   <li>{@code effect} — String, one of PULL / SWING / SLAM / LAUNCH / ANCHOR / DAMAGE_ONLY</li>
     *   <li>{@code damage} — double, override default damage</li>
     *   <li>{@code effect-duration-ticks} — int, override effect duration</li>
     * </ul>
     * Unknown keys are ignored; missing keys fall back to the system defaults.
     * Empty map (never null) when no override block is supplied.
     */
    private final Map<String, Object> chainAttack;

    /** What kind of mob this entry refers to. */
    public enum MobType {
        /** A MythicMobs mob — spawned via MythicMobs API using the internal mob ID. */
        MYTHICMOBS,
        /** A vanilla Minecraft mob — spawned via World.spawnEntity() using EntityType. */
        VANILLA,
        /** A mob defined in the plugin's own mobs.yml, usually from the web panel. */
        CUSTOM
    }

    public MobSpawnEntry(String id, MobType type, int weight, int minCount, int maxCount,
                         double healthMultiplier, double damageMultiplier) {
        this(id, type, weight, minCount, maxCount, healthMultiplier, damageMultiplier,
                Collections.emptyMap(), Rules.NONE);
    }

    public MobSpawnEntry(String id, MobType type, int weight, int minCount, int maxCount,
                         double healthMultiplier, double damageMultiplier,
                         Map<String, Object> chainAttack, Rules rules) {
        this.id = id;
        this.type = type;
        this.weight = Math.max(1, weight);
        this.minCount = Math.max(1, minCount);
        this.maxCount = Math.max(this.minCount, maxCount);
        this.healthMultiplier = Math.max(0.1, healthMultiplier);
        this.damageMultiplier = Math.max(0.1, damageMultiplier);
        this.chainAttack = chainAttack != null
                ? Collections.unmodifiableMap(chainAttack)
                : Collections.emptyMap();
        this.rules = rules != null ? rules : Rules.NONE;
    }

    /** This entry with the given chain-attack settings underneath its own. */
    public MobSpawnEntry withChainDefaults(Map<String, Object> defaults) {
        Map<String, Object> merged = new LinkedHashMap<>(defaults);
        merged.putAll(chainAttack);
        return new MobSpawnEntry(id, type, weight, minCount, maxCount, healthMultiplier, damageMultiplier,
                merged, rules);
    }

    /** This entry with other exact numbers. */
    public MobSpawnEntry withStats(Map<MobStat, Double> stats) {
        return new MobSpawnEntry(id, type, weight, minCount, maxCount, healthMultiplier, damageMultiplier,
                chainAttack, rules.withStats(stats));
    }

    /**
     * What this entry changes about a mob that has these numbers by itself: the ones it sets, and else its
     * multipliers.
     */
    public Map<MobStat, Double> numbers(Map<MobStat, Double> own) {
        Map<MobStat, Double> numbers = new EnumMap<>(MobStat.class);
        Double health = own.get(MobStat.HEALTH);
        Double damage = own.get(MobStat.DAMAGE);
        if (health != null && healthMultiplier != 1) numbers.put(MobStat.HEALTH, health * healthMultiplier);
        if (damage != null && damageMultiplier != 1) numbers.put(MobStat.DAMAGE, damage * damageMultiplier);
        numbers.putAll(rules.stats());
        return numbers;
    }

    /**
     * The mob identifier.
     * For MythicMobs: the internal mob ID (e.g. "NightmareHound").
     * For vanilla: the EntityType name (e.g. "ZOMBIE", "SKELETON").
     * For custom: the id in mobs.yml.
     */
    public String getId() { return id; }

    public MobType getType() { return type; }

    /** Tells two entries for different mobs apart. */
    public String key() { return type.name() + ":" + id; }

    /**
     * Spawn weight — higher values make this mob more likely to be chosen.
     * The probability of this mob being selected = weight / total weight of the mobs allowed right now.
     */
    public int getWeight() { return weight; }

    /** Minimum number of this mob type to spawn per wave. Always >= 1. */
    public int getMinCount() { return minCount; }

    /** Maximum number of this mob type to spawn per wave. Always >= minCount. */
    public int getMaxCount() { return maxCount; }

    /** Health multiplier, used when no exact health is set. */
    public double getHealthMultiplier() { return healthMultiplier; }

    /** Damage multiplier, used when no exact damage is set. */
    public double getDamageMultiplier() { return damageMultiplier; }

    public Rules rules() { return rules; }

    /**
     * Optional per-mob override map for mode-specific gimmicks (currently the
     * Chain mode chain-attack system). Returns an empty map if no override
     * block was set in the YAML. Returned map is unmodifiable.
     */
    public Map<String, Object> getChainAttack() { return chainAttack; }

    /**
     * Resolve the vanilla EntityType from the id string.
     * Returns null if the id does not match any known EntityType.
     */
    public EntityType resolveEntityType() {
        if (type != MobType.VANILLA) return null;
        try {
            return EntityType.valueOf(id.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public String toString() {
        return type.name().toLowerCase() + ":" + id + " (w=" + weight
                + ", " + minCount + "-" + maxCount + ", hp×" + healthMultiplier + ", dmg×" + damageMultiplier + ")";
    }
}
