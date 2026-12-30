package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.terrain.Healing;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.block.FluidLevelChangeEvent;
import org.bukkit.event.block.LeavesDecayEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.hanging.HangingBreakEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps the land still while Daybreak has its hands on it, from the start until everything is put back:
 * nothing flows, spreads, grows, melts or falls by itself, as that would not be written down. The mode's
 * lava and fire hurt players as the settings say, and leave pets, villagers and animals alone.
 */
final class LandGuard implements Listener {
    private static final int LAVA_EVERY = 10;

    private final ChaosCraftPlugin plugin;
    private final DaybreakConfig config;
    private final World world;
    private final Land land;
    private final Map<UUID, Integer> hurt = new HashMap<>();
    /** Puts the land back, once the round is over. */
    private Healing healing;

    LandGuard(ChaosCraftPlugin plugin, DaybreakConfig config, Land land) {
        this.plugin = plugin;
        this.config = config;
        this.world = land.world;
        this.land = land;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    /** The round is over, and this is at work now. */
    void healing(Healing healing) {
        this.healing = healing;
    }

    /** What somebody puts down after sunset stays, also where the land has not been put back yet. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (healing == null || !event.getBlock().getWorld().equals(world)) return;
        if (event instanceof BlockMultiPlaceEvent several) {
            several.getReplacedBlockStates().forEach(state -> healing.keep(state.getX(), state.getY(), state.getZ()));
        } else {
            healing.keep(event.getBlock().getX(), event.getBlock().getY(), event.getBlock().getZ());
        }
    }

    void stop() {
        HandlerList.unregisterAll(this);
    }

    private void hold(Cancellable event, Block block) {
        if (block.getWorld().equals(world)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        hold(event, event.getBlock());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLevel(FluidLevelChangeEvent event) {
        hold(event, event.getBlock());
    }

    /** Also what lava and water would make of each other. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onForm(BlockFormEvent event) {
        hold(event, event.getBlock());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpread(BlockSpreadEvent event) {
        hold(event, event.getBlock());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFade(BlockFadeEvent event) {
        hold(event, event.getBlock());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onGrow(BlockGrowEvent event) {
        hold(event, event.getBlock());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDecay(LeavesDecayEvent event) {
        hold(event, event.getBlock());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        hold(event, event.getBlock());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        switch (event.getCause()) {
            case LAVA, SPREAD, LIGHTNING -> hold(event, event.getBlock());
            default -> {
                // Players may still light what they like
            }
        }
    }

    /** Sand over a burned block stays up, or it would lie somewhere else when the land comes back. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFall(EntityChangeBlockEvent event) {
        Block block = event.getBlock();
        if (!(event.getEntity() instanceof FallingBlock) || !event.getTo().isAir()) return;
        if (!land.placed(block.getX(), block.getY(), block.getZ())) hold(event, block);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHanging(HangingBreakEvent event) {
        switch (event.getCause()) {
            case PHYSICS, OBSTRUCTION -> hold(event, event.getEntity().getLocation().getBlock());
            default -> {
                // Somebody did it
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        boolean lava = event.getCause() == EntityDamageEvent.DamageCause.LAVA;
        switch (event.getCause()) {
            case LAVA, FIRE, FIRE_TICK, HOT_FLOOR -> {
                if (!event.getEntity().getWorld().equals(world)) return;
            }
            // Fish and the like are left lying where their water was
            case DROWNING, DRYOUT -> {
                if (event.getEntity() instanceof Player || !event.getEntity().getWorld().equals(world)) return;
            }
            default -> {
                return;
            }
        }
        if (!(event.getEntity() instanceof Player player)) {
            if (event.getEntity() instanceof LivingEntity creature && !(creature instanceof Enemy)) {
                event.setCancelled(true);
                creature.setFireTicks(0);
            }
            return;
        }
        if (Difficulty.damage(DaybreakMode.NAME) <= 0) {
            event.setCancelled(true);
            player.setFireTicks(0);
            return;
        }
        if (!lava) return;
        event.setCancelled(true);
        int now = plugin.getServer().getCurrentTick();
        if (now - hurt.getOrDefault(player.getUniqueId(), now - LAVA_EVERY) < LAVA_EVERY) return;
        hurt.put(player.getUniqueId(), now);
        plugin.getChaosDamage().hurtFlat(player, config.number(SunSetting.LAVA_DAMAGE)
                * Difficulty.flatDamage(DaybreakMode.NAME), 1, "went under the ground, where it is hotter still");
    }
}
