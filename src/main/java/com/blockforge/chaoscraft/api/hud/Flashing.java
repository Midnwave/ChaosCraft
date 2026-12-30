package com.blockforge.chaoscraft.api.hud;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Who does not want screens that flash, which can be dangerous for people with epilepsy. It is kept with the
 * player, so it is still known the next time they come.
 */
public final class Flashing {
    private final NamespacedKey off;

    public Flashing(Plugin plugin) {
        this.off = new NamespacedKey(plugin, "no_flashing");
    }

    public boolean isOff(Player player) {
        return player.getPersistentDataContainer().has(off);
    }

    public void turn(Player player, boolean on) {
        if (on) player.getPersistentDataContainer().remove(off);
        else player.getPersistentDataContainer().set(off, PersistentDataType.BOOLEAN, true);
    }

    /** The line that tells somebody about it before it begins. */
    public Component warning(Player player) {
        boolean calm = isOff(player);
        String command = "/cc flashing " + (calm ? "on" : "off");
        return Component.text(calm ? "Flashing pictures are off for you. " : "This mode has flashing pictures. ", NamedTextColor.GRAY)
                .append(Component.text(calm ? "[Turn them on]" : "[Turn them off for me]", NamedTextColor.YELLOW)
                        .clickEvent(ClickEvent.runCommand(command))
                        .hoverEvent(HoverEvent.showText(Component.text(command, NamedTextColor.GRAY))));
    }
}
