package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.modes.daybreak.DaybreakMode.Part;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Staff commands: {@code /cc modes daybreak <status|skip|reload>}. Starting and stopping work as for any mode. */
public final class DaybreakCommand {
    public static final List<String> ACTIONS = List.of("status", "skip", "reload");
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
            case "reload" -> {
                plugin.reloadModeSettings(mode);
                say(sender, "daybreak.yml reloaded.", NamedTextColor.GREEN);
            }
            default -> {
                say(sender, "/cc modes daybreak start | stop", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak status: how the round is doing", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak skip <" + String.join("|", PARTS) + ">: jump to that part", NamedTextColor.GOLD);
                say(sender, "/cc modes daybreak reload: read daybreak.yml again", NamedTextColor.GOLD);
            }
        }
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
                    + mode.land().record().size() + ", " + mode.lava().blocks() + " of them to lava.", NamedTextColor.YELLOW);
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

    public List<String> complete(String[] args) {
        return args.length == 2 && args[0].equalsIgnoreCase("skip") ? PARTS : List.of();
    }

    private static String name(Part part) {
        return part.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static void say(CommandSender sender, String text, NamedTextColor color) {
        sender.sendMessage(Component.text(text, color));
    }
}
