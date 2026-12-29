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

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Staff commands: {@code /cc modes daybreak <status|skip|attack|house|reload|selftest|film>}. Starting and stopping work as for any mode. */
public final class DaybreakCommand {
    public static final List<String> ACTIONS = List.of("status", "skip", "attack", "house", "reload", "selftest", "film");
    /** Who has this may build houses, also without being staff. */
    public static final String HOUSE_PERMISSION = "chaoscraft.daybreak.house";
    private static final String UNDO = "undo";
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
            case "house" -> house(sender, mode, args);
            case "reload" -> {
                plugin.reloadModeSettings(mode);
                say(sender, "daybreak.yml reloaded.", NamedTextColor.GREEN);
            }
            case "selftest" -> selfTest(sender, mode, args);
            case "film" -> {
                String problem = Filming.begin(plugin, mode, args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : null,
                        line -> say(sender, line, NamedTextColor.GRAY));
                if (problem != null) say(sender, problem, NamedTextColor.RED);
            }
            default -> {
                say(sender, "/cc modes daybreak start | stop", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak status: how the round is doing", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak skip <" + String.join("|", PARTS) + ">: jump to that part", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak attack <which> [player]: make the sun do that now", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak house [" + String.join("|", HousePlan.NAMES) + "] [player]: build a house around you,"
                        + " without a name any of them", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak house undo: take the last house away again", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak reload: read daybreak.yml again", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak selftest [x z]: play a whole day on an empty server and look for problems", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak selftest <house>: stay in that house all day on an empty server and see how long it holds", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak film [which]: film the attacks again for the web panel, on an empty server", NamedTextColor.GOLD);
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
        HousePlan shelter = null;
        if (args.length == 2) {
            try {
                shelter = HousePlan.NAMES.contains(args[1].toLowerCase(Locale.ROOT)) ? mode.houses().plan(args[1].toLowerCase(Locale.ROOT)) : null;
            } catch (IOException e) {
                say(sender, "That house cannot be read: " + e.getMessage(), NamedTextColor.RED);
                return;
            }
            if (shelter == null) {
                say(sender, "Which house? " + String.join(", ", HousePlan.NAMES), NamedTextColor.RED);
                return;
            }
        }
        String problem = Rehearsal.begin(plugin, mode, at, shelter, line -> say(sender, line, NamedTextColor.GRAY));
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
            String angry = mode.targets().stream().filter(player -> mode.grudge().share(player) >= 0.01)
                    .map(player -> player.getName() + " " + Math.round(mode.grudge().share(player) * Grudge.FULL)).collect(Collectors.joining(", "));
            if (!angry.isEmpty()) say(sender, "How angry it is, out of 100: " + angry, NamedTextColor.RED);
            String stays = mode.targets().stream().filter(player -> mode.siege().share(player) > 0)
                    .map(player -> player.getName() + " " + Math.round(mode.siege().share(player) * 100)).collect(Collectors.joining(", "));
            if (!stays.isEmpty()) say(sender, "Too long in one place, out of 100: " + stays, NamedTextColor.RED);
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
        Player target = args.length > 2 ? Bukkit.getPlayerExact(args[2]) : sender instanceof Player self ? self : null;
        if (target == null) {
            say(sender, "Name a player who is online.", NamedTextColor.RED);
            return;
        }
        String problem = mode.throwAt(target, args[1].toLowerCase(Locale.ROOT));
        if (problem != null) say(sender, problem + ".", NamedTextColor.RED);
        else say(sender, "The sun does " + args[1].toLowerCase(Locale.ROOT) + " to " + target.getName() + ".", NamedTextColor.GREEN);
    }

    private void house(CommandSender sender, DaybreakMode mode, String[] args) {
        String name = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : HousePlan.NAMES.get((int) (Math.random() * HousePlan.NAMES.size()));
        if (name.equals(UNDO)) {
            String problem = mode.houses().undo();
            say(sender, problem == null ? "The house is gone, and what was there before is back." : problem + ".",
                    problem == null ? NamedTextColor.GREEN : NamedTextColor.RED);
            return;
        }
        if (!HousePlan.NAMES.contains(name)) {
            say(sender, "Which house? " + String.join(", ", HousePlan.NAMES) + ", or undo", NamedTextColor.RED);
            return;
        }
        Player player = args.length > 2 ? Bukkit.getPlayerExact(args[2]) : sender instanceof Player self ? self : null;
        if (player == null) {
            say(sender, "Name a player who is online.", NamedTextColor.RED);
            return;
        }
        HousePlan plan;
        try {
            plan = mode.houses().plan(name);
        } catch (IOException e) {
            say(sender, "That house cannot be read: " + e.getMessage(), NamedTextColor.RED);
            return;
        }
        String problem = mode.houses().build(player, plan);
        if (problem != null) {
            say(sender, problem + ".", NamedTextColor.RED);
            return;
        }
        say(sender, plan.title() + ": " + plan.about(), NamedTextColor.GREEN);
        say(sender, "Right-click cracked obsidian inside with obsidian to repair it. " + (mode.houses().isLent(player.getWorld())
                ? "The house goes away when the round is over." : mode.isActive() ? "It is there to stay. To take it away after the round: /cc modes daybreak house undo"
                : "To take it away again: /cc modes daybreak house undo"), NamedTextColor.GRAY);
    }

    private List<String> attacks() {
        return plugin.getModeManager().getMode(DaybreakMode.NAME).getAttackRegistry().getIds(1, AttackType.ENVIRONMENTAL);
    }

    public List<String> complete(String[] args) {
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            return switch (action) {
                case "skip" -> PARTS;
                case "attack", "film" -> attacks();
                case "selftest" -> HousePlan.NAMES;
                case "house" -> Stream.concat(HousePlan.NAMES.stream(), Stream.of(UNDO)).toList();
                default -> List.of();
            };
        }
        if (args.length == 3 && (action.equals("attack") || action.equals("house") && !args[1].equalsIgnoreCase(UNDO))) return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        return List.of();
    }

    private static String name(Part part) {
        return part.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static void say(CommandSender sender, String text, NamedTextColor color) {
        sender.sendMessage(Component.text(text, color));
    }
}
