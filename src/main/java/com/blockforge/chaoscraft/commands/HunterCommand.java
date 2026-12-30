package com.blockforge.chaoscraft.commands;

import com.blockforge.chaoscraft.services.words.ArmageddonWords;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * {@code /hunter placeholders <start|stop|freeze6|unfreeze6>}: what is left of the command of ChaosCraftSpecialModes,
 * because Armageddon's script uses it.
 */
public final class HunterCommand implements CommandExecutor, TabCompleter {
    private static final List<String> DOES = List.of("start", "stop", "freeze6", "unfreeze6");

    private final ArmageddonWords words;

    public HunterCommand(ArmageddonWords words) {
        this.words = words;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        String what = args.length == 2 && args[0].equalsIgnoreCase("placeholders") ? args[1].toLowerCase(Locale.ROOT) : "";
        switch (what) {
            case "start" -> words.start();
            case "stop" -> words.stop();
            case "freeze6" -> words.freezeTeleport();
            case "unfreeze6" -> words.thawTeleport();
            default -> sender.sendMessage(Component.text("Usage: /hunter placeholders <" + String.join("|", DOES) + ">", NamedTextColor.RED));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> all = args.length == 1 ? List.of("placeholders") : args.length == 2 && args[0].equalsIgnoreCase("placeholders") ? DOES : List.of();
        String begun = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        return all.stream().filter(one -> one.startsWith(begun)).toList();
    }
}