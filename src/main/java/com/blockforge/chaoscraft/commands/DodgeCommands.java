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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;

/** {@code /cc attack} and {@code /cc modes <mode> try|selftest [--quick]}: the same for every mode with dodge attacks. */
final class DodgeCommands {

    private DodgeCommands() {
    }

    static List<String> ids(DodgeMode mode) {
        return mode.getDirector().attacks().stream().map(RigAttack::getId).toList();
    }

    /** The modes that have attacks to trigger, by name. */
    static Map<String, DodgeMode> modes(ChaosCraftPlugin plugin) {
        Map<String, DodgeMode> found = new TreeMap<>();
        for (String name : plugin.getModeManager().getModeNames()) {
            if (plugin.getModeManager().getMode(name) instanceof DodgeMode mode) found.put(name, mode);
        }
        return found;
    }

    private static boolean allowed(CommandSender sender, String modeName) {
        return sender.hasPermission("chaoscraft.admin") || sender.hasPermission("chaoscraft." + modeName + ".admin");
    }

    /**
     * {@code /cc attack <mode> <id|random> [player]} and {@code /cc attack stop}: sends one attack at
     * someone straight away, whether or not a round is running.
     */
    static void attack(ChaosCraftPlugin plugin, CommandSender sender, String[] args) {
        Map<String, DodgeMode> modes = modes(plugin);
        if (args.length >= 1 && args[0].equalsIgnoreCase("stop")) {
            modes.forEach((name, mode) -> {
                if (allowed(sender, name)) mode.getDirector().clear();
            });
            sender.sendMessage(Component.text("Cleared the attacks.", NamedTextColor.GREEN));
            return;
        }
        DodgeMode mode = args.length == 0 ? null : modes.get(args[0].toLowerCase());
        if (mode == null) {
            sender.sendMessage(Component.text("/cc attack <mode> <attack|random> [player]", NamedTextColor.AQUA));
            sender.sendMessage(Component.text("/cc attack stop", NamedTextColor.AQUA));
            sender.sendMessage(Component.text("Modes: " + String.join(", ", modes.keySet()), NamedTextColor.GRAY));
            return;
        }
        String modeName = args[0].toLowerCase();
        if (!allowed(sender, modeName)) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return;
        }
        if (args.length == 1) {
            sender.sendMessage(Component.text(ids(mode).size() + " attacks (press Tab to search):",
                    NamedTextColor.AQUA));
            sender.sendMessage(Component.text(String.join(", ", ids(mode)), NamedTextColor.GRAY));
            return;
        }
        String id = args[1];
        if (id.equalsIgnoreCase("random")) {
            List<RigAttack> ready = mode.getDirector().attacks().stream()
                    .filter(attack -> attack.ready() && !attack.spec().harmless()).toList();
            if (ready.isEmpty()) {
                sender.sendMessage(Component.text("That mode has no attacks ready.", NamedTextColor.RED));
                return;
            }
            id = ready.get(ThreadLocalRandom.current().nextInt(ready.size())).getId();
        }
        String[] rest = args.length >= 3 ? new String[]{"try", id, args[2]} : new String[]{"try", id};
        run(plugin, sender, modeName, mode, rest);
    }

    static List<String> completeAttack(ChaosCraftPlugin plugin, CommandSender sender, String[] args) {
        Map<String, DodgeMode> modes = modes(plugin);
        if (args.length == 1) {
            List<String> words = new ArrayList<>(modes.keySet().stream().filter(n -> allowed(sender, n)).toList());
            words.add("stop");
            return words.stream().filter(w -> w.startsWith(args[0].toLowerCase())).toList();
        }
        DodgeMode mode = modes.get(args[0].toLowerCase());
        if (mode == null || !allowed(sender, args[0].toLowerCase())) return List.of();
        if (args.length == 2) {
            // Matching anywhere in the name finds an attack from the one word someone remembers
            String typed = args[1].toLowerCase();
            List<String> words = new ArrayList<>(ids(mode));
            words.add("random");
            return words.stream().filter(w -> w.contains(typed)).sorted().toList();
        }
        // Past the attack comes a player name, which the server completes itself
        return args.length == 3 ? null : List.of();
    }

    static void run(ChaosCraftPlugin plugin, CommandSender sender, String modeName, DodgeMode mode, String[] args) {
        if (args[0].equalsIgnoreCase("selftest")) {
            World world = mode.getDirector().world();
            if (world == null) {
                sender.sendMessage(Component.text("The " + modeName + " world is not loaded.", NamedTextColor.RED));
                return;
            }
            RigSelfTest.run(plugin, modeName, mode.getDirector().attacks(), world, RigSelfTest.isQuick(args), line -> {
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