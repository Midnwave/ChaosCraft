package com.blockforge.chaoscraft.services.badges;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Passes on what badges need to hear about from the server. */
public final class BadgeWatch implements Listener {

    private final BadgeService badges;

    public BadgeWatch(BadgeService badges) {
        this.badges = badges;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED) badges.preload(event.getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        badges.joined(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        badges.left(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        Object from = event.getDamager() instanceof Projectile shot ? shot.getShooter() : event.getDamager();
        if (event.getEntity() instanceof Player player) {
            if (!(from instanceof Player) && event.getFinalDamage() > 0) badges.wasHit(player);
        } else if (from instanceof Player player && event.getEntity() instanceof LivingEntity target) {
            badges.fought(player, target);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        badges.died(dead);
        Player killer = dead.getKiller();
        if (killer != null && (dead instanceof Enemy || dead.getScoreboardTags().contains("chaoscraft_mob"))) {
            badges.killed(killer);
        }
    }

    /** Last, so it goes in front of whatever the chat plugin makes of the line. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Badge badge = badges.worn(event.getPlayer().getUniqueId());
        if (badge == null) return;
        ChatRenderer line = event.renderer();
        event.renderer((source, name, message, viewer) -> Component.text()
                .append((viewer instanceof Player player ? badges.picture(badge, player)
                        : Component.text("★", badge.rarity().color())).hoverEvent(badges.name(badge).hoverEvent()))
                .appendSpace()
                .append(line.render(source, name, message, viewer))
                .build());
    }
}
