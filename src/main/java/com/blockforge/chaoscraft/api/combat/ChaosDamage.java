package com.blockforge.chaoscraft.api.combat;

import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.util.Vector;

import java.util.UUID;

/**
 * Hurts a player by a share of their max health, or by a set amount.
 *
 * <p>{@code player.damage(x)} is "generic" damage, which skips armour entirely. This uses a damage
 * type armour does apply to, then softens how much the armour counts and caps the hit, so late game
 * gear helps without making anyone untouchable and nobody is one-shot early on.
 *
 * <p>{@link #drain} works a hit out the same way but only takes the health, without the hit landing.
 */
@SuppressWarnings("deprecation") // DamageModifier is the only way to see what armour took off
public final class ChaosDamage implements Listener {

    private static final DamageType TYPE = DamageType.MOB_ATTACK_NO_AGGRO;

    private UUID hurting;
    private double weight;
    private double cap;
    private String deathText;
    private boolean landed;

    /** The player being drained right now, and what was asked for and worked out. */
    private UUID draining;
    private double asked;
    private double takeHealth;
    private double takeAbsorption;
    private java.util.function.Consumer<Player> whenHit = player -> {};

    /** Is a hit or a drain of ours being dealt right now? Its size is not for others to change. */
    public boolean dealing() {
        return hurting != null || draining != null;
    }

    /** Told about everyone a hit or a drain landed on. */
    public void whenHit(java.util.function.Consumer<Player> listener) {
        whenHit = listener;
    }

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

    /**
     * Takes away the health a real hit of this size would have cost, without the hit landing: no
     * knockback, no flinch, no armour wear. The server and every plugin that changes damage (armour,
     * protection, resistance, custom enchants) work the hit out as usual; then it is called off and
     * the amount comes straight off their health. A hit that would kill is left to happen, so totems
     * and the death message work as usual.
     *
     * @param from        who the hit is from, so enchants that answer to a mob's hit count
     * @param armorWeight how much armour and enchants count: 1 as they normally would
     * @return true if it cost them anything (no other plugin cancelled it)
     */
    public boolean drain(Player player, Entity from, double amount, double armorWeight, String death) {
        if (amount <= 0 || player.isDead()) return false;
        int immunity = player.getNoDamageTicks();
        draining = player.getUniqueId();
        asked = amount;
        weight = armorWeight;
        deathText = death;
        landed = false;
        takeHealth = 0;
        takeAbsorption = 0;
        try {
            player.setNoDamageTicks(0);
            player.damage(amount, sourceOf(player, from));
        } finally {
            draining = null;
            if (!player.isDead()) player.setNoDamageTicks(immunity);
        }
        if (!player.isDead()) {
            if (takeAbsorption > 0) {
                player.setAbsorptionAmount(Math.max(0, player.getAbsorptionAmount() - takeAbsorption));
            }
            if (takeHealth > 0) player.setHealth(Math.max(0, player.getHealth() - takeHealth));
        }
        if (landed) whenHit.accept(player);
        return landed;
    }

    /** A hit from a mob, arriving from behind them so that a raised shield does not turn it away. */
    private static DamageSource sourceOf(Player player, Entity from) {
        DamageSource.Builder source = DamageSource.builder(TYPE);
        if (from != null) {
            Vector looking = player.getLocation().getDirection().setY(0);
            if (looking.lengthSquared() < 1e-6) looking = new Vector(0, 0, 1);
            Location behind = player.getLocation().subtract(looking.normalize().multiply(2));
            source.withCausingEntity(from).withDirectEntity(from).withDamageLocation(behind);
        }
        return source.build();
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
        if (landed) whenHit.accept(player);
        return landed;
    }

    private static boolean is(EntityDamageEvent event, UUID wanted) {
        return wanted != null && event.getEntity() instanceof Player player && player.getUniqueId().equals(wanted)
                && event.getDamageSource().getDamageType() == TYPE;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!is(event, hurting)) return;
        Player player = (Player) event.getEntity();
        double raw = event.getDamage();
        if (raw <= 0) return;

        AttributeInstance health = player.getAttribute(Attribute.MAX_HEALTH);
        double amount = PercentDamage.after(raw, through(event, raw), weight,
                health != null ? health.getValue() : 20, cap);
        settle(event, amount, player.getAbsorptionAmount());
        landed = true;
    }

    /** The server makes a mob's hit weaker or stronger by world difficulty; a drain is meant as asked. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrainStart(EntityDamageEvent event) {
        if (is(event, draining)) event.setDamage(asked);
    }

    /** Last of all, when every plugin has had its say: note the cost and call the hit off. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrained(EntityDamageEvent event) {
        if (!is(event, draining)) return;
        Player player = (Player) event.getEntity();
        double raw = event.getDamage();
        if (raw <= 0) return;

        double amount = PercentDamage.after(raw, through(event, raw), weight, Double.MAX_VALUE, 100);
        double absorbed = Math.min(player.getAbsorptionAmount(), amount);
        landed = true;
        if (amount - absorbed >= player.getHealth()) {
            // It kills: let it happen for real
            settle(event, amount, player.getAbsorptionAmount());
            return;
        }
        takeAbsorption = absorbed;
        takeHealth = amount - absorbed;
        event.setCancelled(true);
    }

    /** The fraction of a hit that gets past everything, not counting absorption hearts. */
    private static double through(EntityDamageEvent event, double raw) {
        var absorption = EntityDamageEvent.DamageModifier.ABSORPTION;
        double absorbed = event.isApplicable(absorption) ? -event.getDamage(absorption) : 0;
        return (event.getFinalDamage() + absorbed) / raw;
    }

    /** Makes the event cost exactly this much, absorption hearts first. */
    private static void settle(EntityDamageEvent event, double amount, double hearts) {
        var absorption = EntityDamageEvent.DamageModifier.ABSORPTION;
        for (var modifier : EntityDamageEvent.DamageModifier.values()) {
            if (modifier != EntityDamageEvent.DamageModifier.BASE && event.isApplicable(modifier)) {
                event.setDamage(modifier, 0);
            }
        }
        event.setDamage(EntityDamageEvent.DamageModifier.BASE, amount);
        if (event.isApplicable(absorption)) event.setDamage(absorption, -Math.min(hearts, amount));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        UUID id = event.getEntity().getUniqueId();
        if (deathText != null && (id.equals(hurting) || id.equals(draining))) {
            event.deathMessage(Component.text(event.getEntity().getName() + " " + deathText));
        }
    }
}
