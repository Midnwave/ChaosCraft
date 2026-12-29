package com.blockforge.chaoscraft.modes.daybreak;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import net.minecraft.core.BlockPos;
import org.bukkit.GameMode;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.craftbukkit.block.CraftBlockState;
import org.bukkit.entity.Enemy;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** What is different in the world while Daybreak runs. Only registered for as long as it does. */
final class DaybreakListener implements Listener {
    private final DaybreakMode mode;

    DaybreakListener(DaybreakMode mode) {
        this.mode = mode;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.NATURAL) return;
        if (!(event.getEntity() instanceof Enemy) || !event.getLocation().getWorld().equals(mode.getSunWorld())) return;
        if (mode.getSunConfig().on(SunSetting.NO_MONSTERS)) event.setCancelled(true);
    }

    /** What players put down burns, and a new block is cold. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (event instanceof BlockMultiPlaceEvent several) {
            for (BlockState replaced : several.getReplacedBlockStates()) placed(replaced, event.getItemInHand());
        } else {
            placed(event.getBlockReplacedState(), event.getItemInHand());
        }
        Block block = event.getBlock();
        // Only what gives shade
        if (onOurLand(block) && mode.land().at(block.getX(), block.getY(), block.getZ()) != null) mode.grudge().built(event.getPlayer());
    }

    private void placed(BlockState before, ItemStack from) {
        Block block = before.getBlock();
        if (!onOurLand(block)) return;
        mode.heat().map().forget(block.getX(), block.getY(), block.getZ());
        boolean lent = mode.supplies().isLent(from);
        if (mode.buildsForGood()) {
            mode.land().stays(new BlockPos(block.getX(), block.getY(), block.getZ()), ((CraftBlockState) before).getHandle(), lent);
        } else if (lent) {
            mode.land().lent(new BlockPos(block.getX(), block.getY(), block.getZ()), ((CraftBlockState) before).getHandle(),
                    mode.land().state(block.getX(), block.getY(), block.getZ()));
        } else {
            mode.land().playerPlaced(block.getX(), block.getY(), block.getZ(), ((CraftBlockState) before).getHandle());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (!onOurLand(block)) return;
        mode.heat().map().forget(block.getX(), block.getY(), block.getZ());
        mode.land().playerBroke(block.getX(), block.getY(), block.getZ());
    }

    /** Water someone poured is theirs, so it does not come back at the end. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPour(PlayerBucketEmptyEvent event) {
        Block block = event.getBlock();
        if (!block.getType().isAir() || !onOurLand(block)) return;
        if (mode.buildsForGood()) mode.land().stays(new BlockPos(block.getX(), block.getY(), block.getZ()), Land.AIR, false);
        else mode.land().playerPlaced(block.getX(), block.getY(), block.getZ(), Land.AIR);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onStrike(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() == Action.LEFT_CLICK_BLOCK && block != null && onOurLand(block)) {
            mode.struck(event.getPlayer(), block.getX(), block.getY(), block.getZ());
        }
    }

    /** A cracked block is as good as new with another one of its kind. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRepair(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() == null || block == null
                || event.getItem() == null || event.getItem().getType() != block.getType()
                || event.getPlayer().isSneaking() || !onOurLand(block) || !mode.getSunConfig().on(SunSetting.REPAIR)) return;
        var heat = mode.heat().map();
        if (heat.stage(block.getX(), block.getY(), block.getZ()) < 1) return;
        event.setCancelled(true);
        heat.forget(block.getX(), block.getY(), block.getZ());
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) event.getItem().subtract();
        event.getPlayer().swingHand(event.getHand());
        var middle = block.getLocation().add(0.5, 0.5, 0.5);
        block.getWorld().playSound(middle, block.getBlockData().getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1f, 0.8f);
        block.getWorld().spawnParticle(Particle.WAX_ON, middle, 10, 0.4, 0.4, 0.4, 0);
        mode.grudge().mended(event.getPlayer(), middle);
    }

    /** What the sun's fireworks do is worked out by the attack they belong to. */
    @EventHandler(ignoreCancelled = true)
    public void onBlast(EntityDamageByEntityEvent event) {
        if (event.getDamager().getScoreboardTags().contains(SunAttack.ROCKET)) event.setCancelled(true);
    }

    /** Something to drink cools, and cures who is sick with the sun. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrink(PlayerItemConsumeEvent event) {
        switch (event.getItem().getType()) {
            case POTION, MILK_BUCKET, HONEY_BOTTLE -> mode.drank(event.getPlayer());
            default -> {
                // Food does not help
            }
        }
    }

    /** Glowing and burning would be saved with them. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        mode.left(event.getPlayer());
    }

    @EventHandler
    public void onTouch(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (mode.touched(event.getPlayer(), event.getRightClicked())) event.setCancelled(true);
    }

    @EventHandler
    public void onHit(PrePlayerAttackEntityEvent event) {
        if (mode.touched(event.getPlayer(), event.getAttacked())) event.setCancelled(true);
    }

    /** Things can only be taken out of a crate: what is in it when it burns is gone. */
    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        Inventory crate = event.getView().getTopInventory();
        if (!Crates.isCrate(crate)) return;
        boolean inCrate = event.getRawSlot() >= 0 && event.getRawSlot() < crate.getSize();
        boolean fine = switch (event.getAction()) {
            case NOTHING, PICKUP_ALL, PICKUP_SOME, PICKUP_HALF, PICKUP_ONE, DROP_ALL_SLOT, DROP_ONE_SLOT, DROP_ALL_CURSOR,
                 DROP_ONE_CURSOR, COLLECT_TO_CURSOR, CLONE_STACK -> true;
            case MOVE_TO_OTHER_INVENTORY -> inCrate;
            // A number key takes something out when there is nothing in that place of the hotbar
            case HOTBAR_SWAP -> !inCrate || isEmpty(event.getHotbarButton() < 0 ? event.getWhoClicked().getInventory().getItemInOffHand()
                    : event.getWhoClicked().getInventory().getItem(event.getHotbarButton()));
            default -> !inCrate;
        };
        if (!fine) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        Inventory crate = event.getView().getTopInventory();
        if (Crates.isCrate(crate) && event.getRawSlots().stream().anyMatch(slot -> slot < crate.getSize())) event.setCancelled(true);
    }

    private static boolean isEmpty(ItemStack item) {
        return item == null || item.isEmpty();
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (mode.crates() != null) mode.crates().closed(event.getInventory());
    }

    private boolean onOurLand(Block block) {
        return mode.land() != null && block.getWorld().equals(mode.getSunWorld());
    }
}
