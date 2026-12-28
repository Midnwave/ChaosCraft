package com.blockforge.chaoscraft.services.mobspawn;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The numbers one spawned mob has by itself, with those of its entry in the mode's list put over them. */
final class MobShape {

    private final Map<MobStat, Double> own = new EnumMap<>(MobStat.class);
    private final double ownFlying;
    private Map<MobStat, Double> worn = Map.of();

    /** @param mob as it spawned, before anything is changed */
    MobShape(LivingEntity mob) {
        for (MobStat stat : MobStat.values()) {
            AttributeInstance attribute = mob.getAttribute(stat.attribute());
            if (attribute != null) own.put(stat, attribute.getBaseValue());
        }
        AttributeInstance flying = mob.getAttribute(Attribute.FLYING_SPEED);
        ownFlying = flying == null ? 0 : flying.getBaseValue();
    }

    Map<MobStat, Double> own() {
        return Collections.unmodifiableMap(own);
    }

    /** Gives the mob what the entry says, and its own number back for anything the entry no longer changes. */
    void wear(LivingEntity mob, MobSpawnEntry entry) {
        Map<MobStat, Double> wanted = entry.numbers(own);
        Map<MobStat, Double> exact = entry.rules().stats();
        for (MobStat stat : MobStat.values()) {
            Double value = wanted.getOrDefault(stat, worn.containsKey(stat) ? own.get(stat) : null);
            if (value != null) put(mob, stat, value, exact.containsKey(stat));
            mark(mob, stat, exact.get(stat));
        }
        worn = wanted;
    }

    /**
     * Some plugins give a mob its numbers a moment after it spawns. Those are its own too, and the entry's
     * go over them again.
     */
    void settle(LivingEntity mob, MobSpawnEntry entry) {
        for (MobStat stat : MobStat.values()) {
            AttributeInstance attribute = mob.getAttribute(stat.attribute());
            if (attribute == null) continue;
            Double given = worn.get(stat);
            if (given == null || !same(given, attribute.getBaseValue())) own.put(stat, attribute.getBaseValue());
        }
        wear(mob, entry);
    }

    private void put(LivingEntity mob, MobStat stat, double value, boolean exact) {
        AttributeInstance attribute = mob.getAttribute(stat.attribute());
        if (attribute == null) return;
        double before = attribute.getValue();
        attribute.setBaseValue(value);
        // What it wears counts as well; random bonuses would make the number a lie
        if (exact && stat != MobStat.ARMOR && stat != MobStat.DAMAGE) {
            for (AttributeModifier modifier : List.copyOf(attribute.getModifiers())) {
                if (!passing(modifier.getKey())) attribute.removeModifier(modifier);
            }
        }
        double after = attribute.getValue();
        if (stat == MobStat.HEALTH && !same(before, after) && mob.getHealth() > 0) {
            // As hurt as it was; the server may allow less than was asked for
            mob.setHealth(Math.min(after, Math.max(0.5, mob.getHealth() / before * after)));
        }
        if (stat == MobStat.SPEED && ownFlying > 0) {
            // Flyers have a speed of their own, so they get as much faster or slower
            double base = own.getOrDefault(MobStat.SPEED, 0.0);
            mob.getAttribute(Attribute.FLYING_SPEED).setBaseValue(base > 0 ? ownFlying * value / base : ownFlying);
        }
    }

    /** Potions, armour, enchants and getting angry come and go; those are left alone. */
    private static boolean passing(NamespacedKey key) {
        String name = key.getKey();
        return name.startsWith("effect.") || name.startsWith("armor.") || name.startsWith("enchantment.")
                || name.equals("attacking");
    }

    private static boolean same(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }

    // ---- What was set, kept on the mob itself ----

    private static NamespacedKey key(MobStat stat) {
        return new NamespacedKey("chaoscraft", "mob_" + stat.id());
    }

    private static void mark(Entity mob, MobStat stat, Double value) {
        if (value != null) mob.getPersistentDataContainer().set(key(stat), PersistentDataType.DOUBLE, value);
        else mob.getPersistentDataContainer().remove(key(stat));
    }

    /** The exact number a mode's list gave this mob, or null when it has its own. */
    static Double set(Entity mob, MobStat stat) {
        return mob.getPersistentDataContainer().get(key(stat), PersistentDataType.DOUBLE);
    }

    /** For a mob without an entry of its own. */
    static void setDamage(LivingEntity mob, double damage) {
        mark(mob, MobStat.DAMAGE, damage);
    }
}