package com.blockforge.chaoscraft.api.combat;

import net.kyori.adventure.text.Component;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.UUID;

/**
 * Hurts a player by a share of their max health, or by a set amount.
 *
 * <p>{@code player.damage(x)} is "generic" damage, which skips armour entirely. This uses a damage
 * type armour does apply to, then softens how much the armour counts and caps the hit, so late game
 * gear helps without making anyone untouchable and nobody is one-shot early on.
 */
public final class ChaosDamage implements Listener {

    private static final DamageType TYPE = DamageType.MOB_ATTACK_NO_AGGRO;

    private UUID hurting;
    private double weight;
    private double cap;
    private String deathText;
    private boolean landed;

    /**
     * @param percent     share of max health before armour
     * @param armorWeight how much armour counts, 0 to 1
     * @param capPercent  most one hit may take
     * @param death       what follows the player's name if it kills them, e.g. "was crushed by a Giant Key"
     * @return true if the hit landed (no other plugin cancelled it)
     */
    public boolean hurt(Player player, double percent, double armorWeight, double capPercent, String death) {
        if (percent <= 0 || player.isDead()) return false;
        AttributeInstance health = player.getAttribute(Attribute.MAX_HEALTH);
        double max = health != null ? health.getValue() : 20;
        return hit(player, PercentDamage.raw(max, percent), armorWeight, capPercent, death);
    }

    /**
     * Hurts a player by a set number of half hearts that armour softens. Nothing caps it.
     *
     * @param armorWeight how much armour counts: 1 as it normally would, 0 not at all
     */
    public boolean hurtFlat(Player player, double amount, double armorWeight, String death) {
        if (amount <= 0 || player.isDead()) return false;
        return hit(player, amount, armorWeight, Double.MAX_VALUE, death);
    }

    private boolean hit(Player player, double raw, double armorWeight, double capPercent, String death) {
        hurting = player.getUniqueId();
        weight = armorWeight;
        cap = capPercent;
        deathText = death;
        landed = false;
        try {
            player.setNoDamageTicks(0);
            player.damage(raw, DamageSource.builder(TYPE).build());
        } finally {
            hurting = null;
        }
        return landed;
    }

    @SuppressWarnings("deprecation") // DamageModifier is the only way to see what armour took off
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (hurting == null || !(event.getEntity() instanceof Player player)
                || !player.getUniqueId().equals(hurting)
                || event.getDamageSource().getDamageType() != TYPE) {
            return;
        }
        double raw = event.getDamage();
        if (raw <= 0) return;

        var absorption = EntityDamageEvent.DamageModifier.ABSORPTION;
        double absorbed = event.isApplicable(absorption) ? -event.getDamage(absorption) : 0;
        double through = (event.getFinalDamage() + absorbed) / raw;

        AttributeInstance health = player.getAttribute(Attribute.MAX_HEALTH);
        double amount = PercentDamage.after(raw, through, weight, health != null ? health.getValue() : 20, cap);

        for (var modifier : EntityDamageEvent.DamageModifier.values()) {
            if (modifier != EntityDamageEvent.DamageModifier.BASE && event.isApplicable(modifier)) {
                event.setDamage(modifier, 0);
            }
        }
        event.setDamage(EntityDamageEvent.DamageModifier.BASE, amount);
        if (event.isApplicable(absorption)) {
            event.setDamage(absorption, -Math.min(player.getAbsorptionAmount(), amount));
        }
        landed = true;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        if (hurting != null && deathText != null && event.getEntity().getUniqueId().equals(hurting)) {
            event.deathMessage(Component.text(event.getEntity().getName() + " " + deathText));
        }
    }
}
