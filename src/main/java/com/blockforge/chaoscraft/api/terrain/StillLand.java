package com.blockforge.chaoscraft.api.terrain;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.FallingBlock;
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
import org.bukkit.event.hanging.HangingBreakEvent;

/**
 * Keeps the land still while a mode has its hands on it, from the start until everything is put back:
 * nothing flows, spreads, grows, melts or falls by itself, as that would not be written down.
 */
public class StillLand implements Listener {
    protected final World world;
    private final Terrain land;
    /** Puts the land back, once the round is over. */
    private Healing healing;

    public StillLand(ChaosCraftPlugin plugin, Terrain land) {
        this.world = land.world;
        this.land = land;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    /** The round is over, and this is at work now. */
    public void healing(Healing healing) {
        this.healing = healing;
    }

    /** What somebody puts down after the round stays, also where the land has not been put back yet. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (healing == null || !event.getBlock().getWorld().equals(world)) return;
        if (event instanceof BlockMultiPlaceEvent several) {
            several.getReplacedBlockStates().forEach(state -> healing.keep(state.getX(), state.getY(), state.getZ()));
        } else {
            healing.keep(event.getBlock().getX(), event.getBlock().getY(), event.getBlock().getZ());
        }
    }

    public void stop() {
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

    /** Sand over a block that is gone stays up, or it would lie somewhere else when the land comes back. */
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
}
