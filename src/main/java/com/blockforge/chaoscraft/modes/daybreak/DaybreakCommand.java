package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AttackType;
import com.blockforge.chaoscraft.api.dodge.RigSelfTest;
import com.blockforge.chaoscraft.modes.daybreak.DaybreakMode.Part;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Staff commands: {@code /cc modes daybreak <status|skip|attack|reload|selftest>}. Starting and stopping work as for any mode. */
public final class DaybreakCommand {
    public static final List<String> ACTIONS = List.of("status", "skip", "attack", "reload", "selftest");
    private static final List<String> PARTS = Arrays.stream(Part.values()).map(DaybreakCommand::name).toList();

    private final ChaosCraftPlugin plugin;

    public DaybreakCommand(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    public void run(CommandSender sender, String[] args) {
        if (!(plugin.getModeManager().getMode(DaybreakMode.NAME) instanceof DaybreakMode mode)) return;
        switch (args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT)) {
            case "status" -> status(sender, mode);
            case "skip" -> skip(sender, mode, args);
            case "attack" -> attack(sender, mode, args);
            case "reload" -> {
                plugin.reloadModeSettings(mode);
                say(sender, "daybreak.yml reloaded.", NamedTextColor.GREEN);
            }
            case "selftest" -> selfTest(sender, mode, args);
            default -> {
                say(sender, "/cc modes daybreak start | stop", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak status: how the round is doing", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak skip <" + String.join("|", PARTS) + ">: jump to that part", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak attack <which> [player]: make the sun do that now", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak reload: read daybreak.yml again", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak selftest [x z]: play a whole day on an empty server and look for problems", NamedTextColor.GOLD);
            }
        }
    }

    private void selfTest(CommandSender sender, DaybreakMode mode, String[] args) {
        int[] at = null;
        if (RigSelfTest.isQuick(args)) {
            // Without its fake player there is nobody for the sun to come after
            say(sender, "Daybreak always needs its fake player, and takes about a minute anyway.", NamedTextColor.GRAY);
            args = Arrays.stream(args).filter(arg -> !RigSelfTest.QUICK.equalsIgnoreCase(arg)).toArray(String[]::new);
        }
        if (args.length >= 3) {
            try {
                at = new int[]{Integer.parseInt(args[1]), Integer.parseInt(args[2])};
            } catch (NumberFormatException e) {
                say(sender, "Give x and z as whole numbers, or nothing for the spawn of the world.", NamedTextColor.RED);
                return;
            }
        }
        String problem = Rehearsal.begin(plugin, mode, at, line -> say(sender, line, NamedTextColor.GRAY));
        if (problem != null) say(sender, problem, NamedTextColor.RED);
    }

    private void status(CommandSender sender, DaybreakMode mode) {
        if (!mode.isActive() || mode.getSunWorld() == null) {
            say(sender, "Daybreak is not running.", NamedTextColor.GRAY);
        } else if (mode.isPreparing()) {
            say(sender, "Preparing, sunrise in " + SunTimes.clock(mode.prepareLeft()) + ".", NamedTextColor.YELLOW);
        } else {
            say(sender, "The sun is up for " + SunTimes.clock((long) mode.elapsed()) + " of "
                    + SunTimes.clock(mode.times().length()) + ", at " + Math.round(mode.sky().angle())
                    + " degrees from its highest point. It has burned " + mode.heat().burned() + " blocks and changed "
                    + mode.land().record().size() + ", " + mode.lava().blocks() + " of them to lava, and made "
                    + mode.director().made() + " attacks. There are " + mode.crates().count() + " crates and "
                    + mode.clouds().count() + " ash clouds.", NamedTextColor.YELLOW);
        }
    }

    private void skip(CommandSender sender, DaybreakMode mode, String[] args) {
        int part = args.length < 2 ? -1 : PARTS.indexOf(args[1].toLowerCase(Locale.ROOT));
        if (part < 0) {
            say(sender, "Skip to what? " + String.join(", ", PARTS), NamedTextColor.RED);
        } else if (!mode.isActive() || mode.getSunWorld() == null) {
            say(sender, "Daybreak is not running.", NamedTextColor.RED);
        } else if (Part.values()[part] == Part.PREPARE && !mode.isPreparing()) {
            say(sender, "The sun is already up.", NamedTextColor.RED);
        } else {
            mode.skipTo(Part.values()[part]);
            say(sender, Part.values()[part] == Part.PREPARE ? "Skipped the rest of the time to prepare."
                    : "Skipped to " + PARTS.get(part) + ".", NamedTextColor.GREEN);
        }
    }

    private void attack(CommandSender sender, DaybreakMode mode, String[] args) {
        if (args.length < 2) {
            say(sender, "Which attack? " + String.join(", ", attacks()), NamedTextColor.RED);
            return;
        }
        if (!mode.isActive() || mode.getSunWorld() == null || mode.isPreparing()) {
            say(sender, "The sun is not up. Start Daybreak and use /cc modes daybreak skip prepare.", NamedTextColor.RED);
            return;
        }
        Player target = args.length > 2 ? Bukkit.getPlayerExact(args[2]) : sender instanceof Player self ? self : null;
        if (target == null || !target.getWorld().equals(mode.getSunWorld())) {
            say(sender, "Name a player who is in the world of Daybreak.", NamedTextColor.RED);
            return;
        }
        String problem = mode.director().start(args[1].toLowerCase(Locale.ROOT), target);
        if (problem != null) say(sender, problem + ".", NamedTextColor.RED);
        else say(sender, "The sun does " + args[1].toLowerCase(Locale.ROOT) + " to " + target.getName() + ".", NamedTextColor.GREEN);
    }

    private List<String> attacks() {
        return plugin.getModeManager().getMode(DaybreakMode.NAME).getAttackRegistry().getIds(1, AttackType.ENVIRONMENTAL);
    }

    public List<String> complete(String[] args) {
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) return action.equals("skip") ? PARTS : action.equals("attack") ? attacks() : List.of();
        if (args.length == 3 && action.equals("attack")) return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        return List.of();
    }

    private static String name(Part part) {
        return part.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static void say(CommandSender sender, String text, NamedTextColor color) {
        sender.sendMessage(Component.text(text, color));
    }
}
