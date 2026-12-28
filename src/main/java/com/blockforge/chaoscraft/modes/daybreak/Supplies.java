package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.FurnaceSmeltEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Things from crates and the kit. They are only lent: each one carries the number of its round, and once
 * that is over it is gone from every inventory, also from chests and from players who were away. That is
 * why this listens all the time and not only while Daybreak runs.
 */
final class Supplies implements Listener {
    private final ChaosCraftPlugin plugin;
    private final DaybreakMode mode;
    private final NamespacedKey key;
    private final Random random = new Random();
    private final Set<UUID> given = new HashSet<>();
    /** The number of the round that runs, or null. */
    private String round;

    Supplies(ChaosCraftPlugin plugin, DaybreakMode mode) {
        this.plugin = plugin;
        this.mode = mode;
        this.key = new NamespacedKey(plugin, "daybreak_supply");
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    void begin() {
        round = Long.toString(System.currentTimeMillis(), 36);
        given.clear();
    }

    /** The round is over: takes back what players have on them and what lies around. */
    void end(World world) {
        round = null;
        for (Player player : Bukkit.getOnlinePlayers()) sweep(player);
        for (Item item : world.getEntitiesByClass(Item.class)) {
            if (isLent(item.getItemStack())) item.remove();
        }
    }

    // ---- Marking ----

    /** Marks something as lent, unless the settings let players keep it. */
    ItemStack lend(ItemStack item) {
        if (round != null && mode.getSunConfig().on(SunSetting.LEND)) {
            item.editPersistentDataContainer(data -> data.set(key, PersistentDataType.STRING, round));
        }
        return item;
    }

    private String roundOf(ItemStack item) {
        return item == null || item.isEmpty() ? null : item.getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    boolean isLent(ItemStack item) {
        return roundOf(item) != null;
    }

    /** Is it from a round that is over? */
    private boolean isStale(ItemStack item) {
        String from = roundOf(item);
        return from != null && !from.equals(round);
    }

    private void sweep(Inventory inventory) {
        ItemStack[] items = inventory.getContents();
        for (int slot = 0; slot < items.length; slot++) {
            if (isStale(items[slot])) inventory.setItem(slot, null);
        }
    }

    private void sweep(Player player) {
        sweep(player.getInventory());
        sweep(player.getEnderChest());
        if (isStale(player.getItemOnCursor())) player.setItemOnCursor(null);
    }

    // ---- The kit ----

    /** Gives someone the kit, once a round. */
    void kit(Player player) {
        if (round == null || !mode.getSunConfig().on(SunSetting.KIT) || !given.add(player.getUniqueId())) return;
        for (ItemStack item : mode.getSunConfig().supplies(SupplyTable.Of.KIT).roll(random)) {
            for (ItemStack left : player.getInventory().addItem(lend(item)).values()) {
                player.getWorld().dropItem(player.getLocation(), left);
            }
        }
        player.playSound(player, Sound.ITEM_ARMOR_EQUIP_GENERIC, SoundCategory.PLAYERS, 1f, 0.8f);
    }

    // ---- Where they could stay behind ----

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        sweep(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onOpen(InventoryOpenEvent event) {
        sweep(event.getInventory());
        if (event.getPlayer() instanceof Player player) sweep(player);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPickUp(EntityPickupItemEvent event) {
        if (!isStale(event.getItem().getItemStack())) return;
        event.setCancelled(true);
        event.getItem().remove();
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHopper(InventoryPickupItemEvent event) {
        if (!isStale(event.getItem().getItemStack())) return;
        event.setCancelled(true);
        event.getItem().remove();
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!isStale(event.getItemInHand())) return;
        event.setCancelled(true);
        event.getPlayer().getInventory().setItem(event.getHand(), null);
    }

    /** Nothing can be made out of them, or that would stay. */
    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (isLent(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onSmelt(FurnaceSmeltEvent event) {
        if (isLent(event.getSource())) event.setCancelled(true);
    }

    /** A block from a crate that somebody breaks again is still from a crate. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(BlockDropItemEvent event) {
        Land land = mode.lentLand();
        Block block = event.getBlock();
        if (land == null || !block.getWorld().equals(land.world)) return;
        if (!land.takeLent(block.getX(), block.getY(), block.getZ())) return;
        // After sunset, while the land is still being put back, there is nothing left to lend
        if (round == null) event.setCancelled(true);
        for (Item item : event.getItems()) item.setItemStack(lend(item.getItemStack()));
    }
}
