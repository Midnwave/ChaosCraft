package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.terrain.Terrain;
import net.minecraft.core.BlockPos;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.craftbukkit.block.CraftBlockState;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffectType;

/** What is different in the world during a Blood Night. Only registered for as long as it lasts. */
final class NightListener implements Listener {
    private final BloodNightMode mode;

    NightListener(BloodNightMode mode) {
        this.mode = mode;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.NATURAL) return;
        if (!(event.getEntity() instanceof Enemy) || !event.getLocation().getWorld().equals(mode.world())) return;
        if (mode.config().on(BloodSetting.NO_MONSTERS)) event.setCancelled(true);
    }

    /** What players put down is there to stay: when it is torn down, it comes back with the land. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!isOurs(event.getBlock())) return;
        if (event instanceof BlockMultiPlaceEvent several) several.getReplacedBlockStates().forEach(this::placed);
        else placed(event.getBlockReplacedState());
    }

    private void placed(BlockState before) {
        mode.land().stays(new BlockPos(before.getX(), before.getY(), before.getZ()), ((CraftBlockState) before).getHandle(), false);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (isOurs(block)) mode.land().playerBroke(block.getX(), block.getY(), block.getZ());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPour(PlayerBucketEmptyEvent event) {
        Block block = event.getBlock();
        if (block.getType().isAir() && isOurs(block)) mode.land().stays(new BlockPos(block.getX(), block.getY(), block.getZ()), Terrain.AIR, false);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEffect(EntityPotionEffectEvent event) {
        if (event.getNewEffect() == null || !event.getModifiedType().equals(PotionEffectType.NIGHT_VISION) || !(event.getEntity() instanceof Player player)) return;
        if (mode.darkness().refuses(player, event.getNewEffect(), event.getCause())) event.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        mode.left(event.getPlayer());
    }

    private boolean isOurs(Block block) {
        return mode.land() != null && block.getWorld().equals(mode.world());
    }
}
