package com.blockforge.chaoscraft.api.dodge;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;

/**
 * Hands on hits on the unseen mob of a boss, see {@link HitBody}; nothing else can hurt it. Also keeps the
 * things attacks show for effect from being hurt, used or changed.
 */
public final class BossListener implements Listener {
    /** Scoreboard tag on those things. */
    public static final String PROP = "cc_prop";

    private static boolean prop(Entity entity) {
        return entity.getScoreboardTags().contains(PROP);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPropHurt(EntityDamageEvent event) {
        if (prop(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPropUse(PlayerInteractEntityEvent event) {
        if (prop(event.getRightClicked())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPropUseAt(PlayerInteractAtEntityEvent event) {
        if (prop(event.getRightClicked())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPropDress(PlayerArmorStandManipulateEvent event) {
        if (prop(event.getRightClicked())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPropShear(PlayerShearEntityEvent event) {
        if (prop(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        HitBody body = HitBody.of(event.getEntity().getUniqueId());
        if (body == null) return;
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
        body.hit(by, amount);
    }

    /** It goes where its boss is, so no minecart may pick it up and no portal may take it to another world. */
    @EventHandler(ignoreCancelled = true)
    public void onMount(EntityMountEvent event) {
        if (HitBody.of(event.getEntity().getUniqueId()) != null) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPortal(EntityPortalEvent event) {
        if (HitBody.of(event.getEntity().getUniqueId()) != null) event.setCancelled(true);
    }
}
