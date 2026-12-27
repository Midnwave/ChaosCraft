package com.blockforge.chaoscraft.commands;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.dodge.DodgeMode;
import com.blockforge.chaoscraft.api.dodge.RigAttack;
import com.blockforge.chaoscraft.api.dodge.RigSelfTest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

/** {@code /cc modes <mode> try|selftest}: the same for every mode with dodge attacks. */
final class DodgeCommands {

    private DodgeCommands() {
    }

    static List<String> ids(DodgeMode mode) {
        return mode.getDirector().attacks().stream().map(RigAttack::getId).toList();
    }

    static void run(ChaosCraftPlugin plugin, CommandSender sender, String modeName, DodgeMode mode, String[] args) {
        if (args[0].equalsIgnoreCase("selftest")) {
            World world = mode.getDirector().world();
            if (world == null) {
                sender.sendMessage(Component.text("The " + modeName + " world is not loaded.", NamedTextColor.RED));
                return;
            }
            RigSelfTest.run(plugin, mode.getDirector().attacks(), world, line -> {
                sender.sendMessage(Component.text(line, NamedTextColor.GRAY));
                if (sender instanceof Player) plugin.getLogger().info("[" + modeName + "] " + line);
            });
            return;
        }

        if (args.length < 2) {
            sender.sendMessage(Component.text("Dodge attacks (try <id> [player]):", NamedTextColor.AQUA));
            sender.sendMessage(Component.text(String.join(", ", ids(mode)), NamedTextColor.GRAY));
            return;
        }
        Player player = args.length >= 3 ? Bukkit.getPlayerExact(args[2])
                : sender instanceof Player self ? self : null;
        if (player == null) {
            sender.sendMessage(Component.text("Say which player: try <id> <player>", NamedTextColor.RED));
            return;
        }
        RigAttack attack = mode.getDirector().rig(args[1].toLowerCase());
        if (attack == null) {
            sender.sendMessage(Component.text("No dodge attack called " + args[1], NamedTextColor.RED));
            return;
        }
        if (!attack.ready()) {
            sender.sendMessage(Component.text(attack.spec().name()
                    + " needs ModelEngine with its model loaded (then /meg reload models).", NamedTextColor.RED));
            return;
        }
        mode.getDirector().force(attack, player);
        sender.sendMessage(Component.text(attack.spec().name() + ": " + attack.spec().howTo(), NamedTextColor.GREEN));
    }
}