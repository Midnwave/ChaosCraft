package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import org.bukkit.attribute.Attribute;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.*;

/**
 * Enforces per-mode player restrictions configured in each mode's YAML:
 * - Block world changes
 * - Block specific commands, or all but a few
 * - Block elytra
 * - Block everything that throws, flies or teleports players ({@link TravelRules})
 * - Spectator mode on death (no respawn), looking on through the eyes of players only ({@link Watching})
 *
 * Water-to-glass is handled separately by mode-specific code (too complex for a generic listener).
 */
public class ModeRestrictionListener implements Listener {

    private final ChaosCraftPlugin plugin;

    // Players in spectator mode because they died during a no-respawn mode
    private final Set<UUID> spectatingPlayers = new HashSet<>();
    // Where spectating players go when the mode ends
    private final Map<UUID, Location> savedLocations = new HashMap<>();
    // So long after dying they are taken out of the death screen, when they are to watch the others
    private static final long RESPAWN_TICKS = 40L;
    private final TravelRules travel;
    private final Watching watching = new Watching();

    // Saved on the player, so anyone who was offline when a mode ended (or when
    // the server stopped) is put back to normal the next time they join.
    private final NamespacedKey spectatorKey;
    private final NamespacedKey knockbackKey;
    private final NamespacedKey slowedKey;

    public ModeRestrictionListener(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
        this.spectatorKey = new NamespacedKey(plugin, "mode_spectator");
        this.knockbackKey = new NamespacedKey(plugin, "mode_knockback");
        this.slowedKey = new NamespacedKey(plugin, "mode_slowed");
        this.travel = new TravelRules(plugin);
        plugin.getServer().getPluginManager().registerEvents(travel, plugin);
        plugin.getServer().getPluginManager().registerEvents(watching, plugin);
    }

    /** Once a tick while a mode runs. */
    public void tick(AbstractMode mode) {
        travel.tick(plugin.getServer().getOnlinePlayers());
        if (mode.getModeConfig().isWatchingPlayersOnly()) watching.tick(mode.playing());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        var data = player.getPersistentDataContainer();

        // Still in the set means the same mode is running and they stay a spectator
        if (data.has(spectatorKey) && !spectatingPlayers.contains(player.getUniqueId())) {
            data.remove(spectatorKey);
            player.setGameMode(GameMode.SURVIVAL);
            player.teleport(player.getWorld().getSpawnLocation());
        }
        if (data.has(knockbackKey)) restoreKnockback(player);
        unslow(player);
    }

    /** Slow a player for a mode mechanic; undone by unslow, mode end or next join. */
    public void slow(Player player, float walkSpeed) {
        player.getPersistentDataContainer().set(slowedKey, PersistentDataType.BYTE, (byte) 1);
        player.setWalkSpeed(walkSpeed);
    }

    public void unslow(Player player) {
        var data = player.getPersistentDataContainer();
        if (!data.has(slowedKey)) return;
        data.remove(slowedKey);
        player.setWalkSpeed(0.2f);
    }

    private void restoreKnockback(Player player) {
        player.getPersistentDataContainer().remove(knockbackKey);
        var kbAttr = player.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
        if (kbAttr != null) kbAttr.setBaseValue(0.0);
    }

    // ========================
    // World Change Restriction
    // ========================

    @EventHandler(priority = EventPriority.HIGH)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        var manager = plugin.getModeManager();
        if (!manager.isAnyModeActive()) return;

        var mode = manager.getActiveMode();
        if (mode.isExempt(event.getPlayer()) || mode.isHome(event.getPlayer().getWorld())) return;

        if (!mode.getModeConfig().isWorldChangeAllowed()) {
            // Teleport them back to the world they came from
            var fromWorld = event.getFrom();
            if (fromWorld != null) {
                Location safeSpawn = fromWorld.getSpawnLocation();
                event.getPlayer().teleport(safeSpawn);
                event.getPlayer().sendMessage(
                        Component.text("You cannot change worlds during this mode!", NamedTextColor.RED));
            }
        }
    }

    // ========================
    // Command Blocking
    // ========================

    @EventHandler(priority = EventPriority.HIGH)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        var manager = plugin.getModeManager();
        if (!manager.isAnyModeActive()) return;

        var mode = manager.getActiveMode();
        Player player = event.getPlayer();
        if (mode.isExempt(player) || player.isOp() || player.hasPermission("chaoscraft.admin")) return;

        String refused = CommandRules.refused(event.getMessage(), mode.getModeConfig().getAllowedCommands(),
                mode.getModeConfig().getBlockedCommands());
        if (refused == null) return;
        event.setCancelled(true);
        player.sendMessage(Component.text("You cannot use /" + refused + " during this mode!", NamedTextColor.RED));
    }

    // ========================
    // Elytra Restriction
    // ========================

    @EventHandler(priority = EventPriority.HIGH)
    public void onGlide(EntityToggleGlideEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        var manager = plugin.getModeManager();
        if (!manager.isAnyModeActive()) return;

        var mode = manager.getActiveMode();
        if (mode.isExempt(player)) return;

        if (!mode.getModeConfig().isElytraAllowed() && event.isGliding()) {
            event.setCancelled(true);
            player.sendMessage(
                    Component.text("Elytra is disabled during this mode!", NamedTextColor.RED));
        }
    }

    // ========================
    // Death → Spectator (no respawn)
    // ========================

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        var manager = plugin.getModeManager();
        if (!manager.isAnyModeActive()) return;

        var mode = manager.getActiveMode();
        Player player = event.getEntity();
        if (mode.isExempt(player) || mode.isPreparing()) return;

        if (!mode.getModeConfig().isRespawnAllowed()) {
            savedLocations.put(player.getUniqueId(), player.getWorld().getSpawnLocation());
            spectatingPlayers.add(player.getUniqueId());
            if (!mode.getModeConfig().isWatchingPlayersOnly()) return;
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline() && player.isDead()) player.spigot().respawn();
            }, RESPAWN_TICKS);
        }
    }

    /** Somebody who did not die may only look on until the mode ends, and is then back where they are now. */
    public void sitOut(Player player) {
        savedLocations.putIfAbsent(player.getUniqueId(), player.getLocation());
        spectatingPlayers.add(player.getUniqueId());
        spectate(player);
    }

    private void spectate(Player player) {
        player.getPersistentDataContainer().set(spectatorKey, PersistentDataType.BYTE, (byte) 1);
        player.setGameMode(GameMode.SPECTATOR);
        if (plugin.getModeManager().getActiveMode().getModeConfig().isWatchingPlayersOnly()) watching.add(player);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onRespawn(PlayerRespawnEvent event) {
        var manager = plugin.getModeManager();
        if (!manager.isAnyModeActive()) return;

        var mode = manager.getActiveMode();
        Player player = event.getPlayer();
        if (mode.isExempt(player)) return;

        if (!mode.getModeConfig().isRespawnAllowed() && spectatingPlayers.contains(player.getUniqueId())) {
            // Put in spectator mode after respawn (1 tick delay to avoid conflicts)
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                // The mode may have ended during this one-tick wait
                if (player.isOnline() && spectatingPlayers.contains(player.getUniqueId())) {
                    spectate(player);
                    player.sendMessage(Component.text("You died! Spectating until the mode ends."
                            + (mode.getModeConfig().isWatchingPlayersOnly() ? " Sneak to look at the next player." : ""), NamedTextColor.GRAY));
                }
            }, 1L);
        }
    }

    // ========================
    // Damage Knockback + Velocity Removal
    // ========================

    /**
     * Cancel ALL knockback during active modes — covers every source including
     * the internal NMS hurt velocity that EntityKnockbackByEntityEvent misses.
     * This fires at the NMS level BEFORE velocity is applied — zero delay.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onKnockback(EntityKnockbackEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        var manager = plugin.getModeManager();
        if (!manager.isAnyModeActive()) return;
        if (manager.getActiveMode().isExempt(player) || manager.getActiveMode().isPreparing()) return;

        event.setCancelled(true);
    }

    /**
     * Remove damage cooldown during active modes.
     * Also sets KNOCKBACK_RESISTANCE to 1.0 as a belt-and-suspenders backup —
     * this zeroes out the NMS velocity math inside hurt() so even if the event
     * doesn't catch it, the player experiences zero velocity change.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamageVelocity(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        var manager = plugin.getModeManager();
        if (!manager.isAnyModeActive()) return;
        if (manager.getActiveMode().isExempt(player) || manager.getActiveMode().isPreparing()) return;

        // Remove damage immunity frames — allow rapid damage during modes
        player.setMaximumNoDamageTicks(0);
        player.setNoDamageTicks(0);

        // Set knockback resistance to 100% — velocity * 0.0 = no velocity change
        var kbAttr = player.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
        if (kbAttr != null && kbAttr.getBaseValue() < 1.0) {
            player.getPersistentDataContainer().set(knockbackKey, PersistentDataType.BYTE, (byte) 1);
            kbAttr.setBaseValue(1.0);
        }

        // Zero out NMS hurtTime — this is what causes the movement freeze/stutter
        // on damage. The red tint + input lock lasts hurtDuration ticks (default 10).
        // Setting hurtTime to 0 immediately after damage removes the stutter.
        try {
            var handle = ((org.bukkit.craftbukkit.entity.CraftPlayer) player).getHandle();
            handle.hurtDuration = 0;
            handle.hurtTime = 0;
            handle.invulnerableTime = 0;
        } catch (Exception ignored) {}
    }

    /**
     * Cancel damage to the Blue Moon boss when it's glowing (invincible during laser).
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onBossDamage(EntityDamageEvent event) {
        var manager = plugin.getModeManager();
        if (!manager.isAnyModeActive()) return;
        if (!(manager.getActiveMode() instanceof com.blockforge.chaoscraft.modes.bluemoon.BlueMoonMode blueMoon)) return;

        Entity entity = event.getEntity();
        if (entity.getScoreboardTags().contains("chaoscraft_bluemoon_boss")) {
            if (entity.isGlowing()) {
                event.setCancelled(true);
                plugin.debug("[BlueMoon] Boss damage BLOCKED (glowing/invincible) — " + event.getDamage());
            } else {
                plugin.debug("[BlueMoon] Boss damage ALLOWED — " + event.getDamage() + " from " + event.getCause());
            }
        }
    }

    // ========================
    // Mode End Cleanup
    // ========================

    /**
     * Called when a mode ends — put every player back to normal. Players who
     * are offline keep their markers and are restored when they next join.
     */
    public void restorePlayers() {
        travel.end();
        watching.clear();
        for (UUID uuid : spectatingPlayers) {
            Player player = plugin.getServer().getPlayer(uuid);
            if (player != null && player.isOnline()) {
                player.getPersistentDataContainer().remove(spectatorKey);
                player.setGameMode(GameMode.SURVIVAL);

                Location saved = savedLocations.get(uuid);
                if (saved != null && saved.isWorldLoaded()) player.teleport(saved);
            }
        }
        spectatingPlayers.clear();
        savedLocations.clear();

        // Restore vanilla defaults for all online players
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            player.setMaximumNoDamageTicks(20);
            restoreKnockback(player);
            unslow(player);
        }
    }

    public boolean isSpectating(UUID uuid) {
        return spectatingPlayers.contains(uuid);
    }
}
