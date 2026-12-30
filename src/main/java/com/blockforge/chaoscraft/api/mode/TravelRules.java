package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Player;
import org.bukkit.entity.WindCharge;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerRiptideEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Keeps players on their own two feet during modes that say so: ender pearls, chorus fruit, wind charges,
 * riptide, portals, happy ghasts and flying do not work.
 */
final class TravelRules implements Listener {
    private static final Set<TeleportCause> TRAVEL = EnumSet.of(TeleportCause.ENDER_PEARL, TeleportCause.CONSUMABLE_EFFECT,
            TeleportCause.NETHER_PORTAL, TeleportCause.END_PORTAL, TeleportCause.END_GATEWAY);
    private static final int CHECK_EVERY = 20, SAY_EVERY = 60, FALL_TICKS = 200;

    private final ChaosCraftPlugin plugin;
    /** Who could fly before the mode took that away. */
    private final Set<UUID> grounded = new HashSet<>();
    private final Map<UUID, Integer> told = new HashMap<>();
    private int age;

    TravelRules(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean holds(Player player) {
        AbstractMode mode = plugin.getModeManager().getActiveMode();
        return mode != null && mode.isActive() && !mode.getModeConfig().isTravelAllowed() && !mode.isExempt(player);
    }

    private void refuse(Cancellable event, Player player, String what) {
        if (!holds(player)) return;
        event.setCancelled(true);
        Integer before = told.put(player.getUniqueId(), age);
        if (before == null || age - before > SAY_EVERY) player.sendMessage(Component.text(what + " during this mode!", NamedTextColor.RED));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (TRAVEL.contains(event.getCause())) refuse(event, event.getPlayer(), "You cannot teleport");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent event) {
        refuse(event, event.getPlayer(), "Portals do not work");
    }

    /** They keep what they wanted to throw. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onThrow(PlayerLaunchProjectileEvent event) {
        if (event.getProjectile() instanceof EnderPearl) refuse(event, event.getPlayer(), "Ender pearls do not work");
        else if (event.getProjectile() instanceof WindCharge) refuse(event, event.getPlayer(), "Wind charges do not work");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRiptide(PlayerRiptideEvent event) {
        refuse(event, event.getPlayer(), "Riptide does not work");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMount(EntityMountEvent event) {
        if (event.getEntity() instanceof Player player && event.getMount() instanceof HappyGhast) refuse(event, player, "You cannot fly");
    }

    /** Whoever was already in the air when the mode began comes down softly. */
    void tick(Collection<? extends Player> players) {
        if (age++ % CHECK_EVERY != 0) return;
        for (Player player : players) {
            boolean walks = player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE;
            if (!walks || player.isDead() || !holds(player)) continue;
            boolean flies = player.getAllowFlight(), rides = player.getVehicle() instanceof HappyGhast;
            boolean glides = player.isGliding() && !plugin.getModeManager().getActiveMode().getModeConfig().isElytraAllowed();
            if (!flies && !rides && !glides) continue;
            if (flies) {
                grounded.add(player.getUniqueId());
                player.setFlying(false);
                player.setAllowFlight(false);
            }
            if (rides) player.leaveVehicle();
            if (glides) player.setGliding(false);
            player.setFallDistance(0);
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, FALL_TICKS, 0, false, false));
        }
    }

    /** The mode is over: whoever could fly before can again. */
    void end() {
        for (UUID id : grounded) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) player.setAllowFlight(true);
        }
        grounded.clear();
        told.clear();
        age = 0;
    }
}
