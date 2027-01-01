package com.blockforge.chaoscraft.services.mobspawn;

import com.blockforge.chaoscraft.api.combat.Limit;
import org.bukkit.attribute.Attribute;

import java.util.List;
import java.util.function.Supplier;

/**
 * A number of a mob that a mode's list can set. What is set there counts instead of what the mob has by
 * itself, whether that comes from MythicMobs, the creature or the plugin's own mobs.
 */
public enum MobStat {
    HEALTH("health", "Health", "In half hearts. A player and a zombie have 20.", 1, 100000, () -> Attribute.MAX_HEALTH, "Health"),
    DAMAGE("damage", "Damage per hit (half hearts)",
            "Every hit it lands: punches, arrows, blasts and MythicMobs skills. Armor softens it.",
            0.1, Limit.NONE, () -> Attribute.ATTACK_DAMAGE, "Damage"),
    SPEED("speed", "Speed", "A zombie has 0.23. Above 0.36 it outruns a sprinting player.",
            0, 2, () -> Attribute.MOVEMENT_SPEED, "Options.MovementSpeed", "Options.Speed"),
    TRACKING("follow-range", "How far it tracks players (blocks)",
            "It notices and follows players up to this far away.",
            1, 128, () -> Attribute.FOLLOW_RANGE, "Options.FollowRange"),
    ARMOR("armor", "Armor", "On top of what it wears, so it takes more hits. 20 is like full diamond armor.",
            0, 30, () -> Attribute.ARMOR, "Armor", "Options.Armor"),
    KNOCKBACK_RESISTANCE("knockback-resistance", "Knockback resistance (0 to 1)", "0 = hits push it back as usual, 1 = never.",
            0, 1, () -> Attribute.KNOCKBACK_RESISTANCE, "Options.KnockbackResistance"),
    KNOCKBACK("knockback", "Extra knockback of its hits", "How much further its hits throw players. 0 = as usual.",
            0, 5, () -> Attribute.ATTACK_KNOCKBACK, "Options.AttackKnockback");

    private final String id;
    private final String label;
    private final String help;
    private final double min;
    private final double max;
    /** Looked up when needed: attributes only exist on a running server. */
    private final Supplier<Attribute> attribute;
    private final List<String> mythicKeys;

    MobStat(String id, String label, String help, double min, double max, Supplier<Attribute> attribute,
            String... mythicKeys) {
        this.id = id;
        this.label = label;
        this.help = help;
        this.min = min;
        this.max = max;
        this.attribute = attribute;
        this.mythicKeys = List.of(mythicKeys);
    }

    /** How it is written in a mode's mob list. */
    public String id() { return id; }

    public String label() { return label; }

    public String help() { return help; }

    public double min() { return min; }

    public double max() { return max; }

    public Attribute attribute() { return attribute.get(); }

    /** Where a MythicMobs mob's file may have it. */
    public List<String> mythicKeys() { return mythicKeys; }

    /** The value a file gives it, or null when it leaves it to the mob. */
    Double read(Object value) {
        if (!(value instanceof Number number) || !Double.isFinite(number.doubleValue())) return null;
        double wanted = number.doubleValue();
        // For these two, nothing at all has always meant "its own"
        if (wanted <= 0 && (this == HEALTH || this == DAMAGE)) return null;
        return Math.max(min, Math.min(max, wanted));
    }

    public static MobStat byId(String id) {
        for (MobStat stat : values()) {
            if (stat.id.equals(id)) return stat;
        }
        return null;
    }
}