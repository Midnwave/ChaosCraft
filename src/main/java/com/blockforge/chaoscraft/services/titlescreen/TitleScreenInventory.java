package com.blockforge.chaoscraft.services.titlescreen;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;
import java.util.logging.Level;

/**
 * Holds a player's inventory aside while they are on the title screen.
 *
 * The backup is kept in the player's own data, so it is always saved together
 * with the emptied inventory and cannot be separated from it by a crash.
 */
public final class TitleScreenInventory {

    private TitleScreenInventory() {}

    private static NamespacedKey key(ChaosCraftPlugin plugin) {
        return new NamespacedKey(plugin, "title_screen_inventory");
    }

    /**
     * Move the player's items into the backup. The inventory is only emptied
     * once the backup has been written.
     */
    public static void stash(ChaosCraftPlugin plugin, Player player) {
        restore(plugin, player); // never overwrite an earlier backup
        PersistentDataContainer data = player.getPersistentDataContainer();
        if (data.has(key(plugin), PersistentDataType.BYTE_ARRAY)) return; // could not restore it, so keep it

        try {
            byte[] items = ItemStack.serializeItemsAsBytes(player.getInventory().getContents());
            data.set(key(plugin), PersistentDataType.BYTE_ARRAY, items);
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE,
                    "Could not back up the inventory of " + player.getName() + " - leaving it in place", e);
            return;
        }
        player.getInventory().clear();
    }

    /**
     * Give back a backed-up inventory.
     *
     * @return true if there was a backup and it was restored
     */
    public static boolean restore(ChaosCraftPlugin plugin, Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        byte[] items = data.get(key(plugin), PersistentDataType.BYTE_ARRAY);
        if (items == null) return false;

        try {
            ItemStack[] saved = ItemStack.deserializeItemsFromBytes(items);
            // Anything held right now was picked up or given during the title screen
            ItemStack[] received = Arrays.stream(player.getInventory().getContents())
                    .filter(item -> item != null && !item.isEmpty())
                    .map(ItemStack::clone)
                    .toArray(ItemStack[]::new);
            player.getInventory().setContents(saved);
            for (ItemStack leftover : player.getInventory().addItem(received).values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
            data.remove(key(plugin));
            return true;
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE,
                    "Could not restore the inventory of " + player.getName() + " - the backup is kept", e);
            return false;
        }
    }
}
