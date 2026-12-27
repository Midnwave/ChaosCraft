package com.blockforge.chaoscraft.api.dodge;

import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;

/** Turns hits on a boss's unseen mob into damage to the boss. Nothing else can hurt it. */
public final class BossListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        BossFight fight = BossFight.of(event.getEntity().getUniqueId());
        if (fight == null) return;
        Player by = null;
        if (event instanceof EntityDamageByEntityEvent hit) {
            if (hit.getDamager() instanceof Player player) by = player;
            else if (hit.getDamager() instanceof Projectile arrow && arrow.getShooter() instanceof Player shooter) {
                by = shooter;
            }
        }
        if (by == null) {
            event.setCancelled(true);
            return;
        }
        double amount = event.getDamage();
        // The mob itself never loses health: the boss keeps its own count
        event.setDamage(0);
        fight.damage(by, amount);
    }
}
