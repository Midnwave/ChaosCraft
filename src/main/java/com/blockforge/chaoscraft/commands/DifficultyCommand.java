package com.blockforge.chaoscraft.commands;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.difficulty.DifficultyService;
import com.blockforge.chaoscraft.api.difficulty.Knob;
import com.blockforge.chaoscraft.api.difficulty.Preset;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;

import java.util.*;

/** {@code /cc difficulty}: pick a preset for a mode or nudge one knob. */
public final class DifficultyCommand {
    private final ChaosCraftPlugin plugin;

    public DifficultyCommand(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean handle(CommandSender sender, String[] args) {
        if (!sender.hasPermission("chaoscraft.admin")) {
            return say(sender, "You don't have permission to do that.", NamedTextColor.RED);
        }
        DifficultyService service = plugin.getDifficultyService();
        if (args.length == 0) {
            say(sender, "Difficulty per mode:", NamedTextColor.GOLD);
            for (String mode : plugin.getModeManager().getModeNames()) {
                say(sender, "  " + mode + ": " + name(service, service.active(mode)), NamedTextColor.GRAY);
            }
            return say(sender, "/cc difficulty <mode> <preset>  |  /cc difficulty list", NamedTextColor.GRAY);
        }
        if (args[0].equalsIgnoreCase("list")) {
            say(sender, "Presets:", NamedTextColor.GOLD);
            for (Preset preset : service.presets()) {
                say(sender, "  " + preset.id() + " - " + preset.description(), NamedTextColor.GRAY);
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("delete") && args.length == 2) {
            return service.delete(args[1])
                    ? say(sender, "Deleted your preset " + args[1], NamedTextColor.GREEN)
                    : say(sender, "That is not one of your own presets.", NamedTextColor.RED);
        }

        String mode = args[0].toLowerCase(Locale.ROOT);
        if (!plugin.getModeManager().getModeNames().contains(mode)) {
            return say(sender, "No mode called " + args[0], NamedTextColor.RED);
        }
        if (args.length == 1) {
            say(sender, mode + ": " + name(service, service.active(mode)), NamedTextColor.GOLD);
            Map<String, Double> changes = Difficulty.of(mode).changes();
            if (changes.isEmpty()) return say(sender, "  Nothing changed from the mode's own settings.", NamedTextColor.GRAY);
            changes.forEach((key, value) -> say(sender, "  " + key + ": " + trim(value), NamedTextColor.GRAY));
            return true;
        }
        if (args[1].equalsIgnoreCase("set")) {
            Knob knob = args.length == 4 ? Knob.byKey(args[2]) : null;
            if (knob == null) {
                return say(sender, "Use /cc difficulty " + mode + " set <setting> <number>", NamedTextColor.RED);
            }
            double value;
            try {
                value = Double.parseDouble(args[3]);
            } catch (NumberFormatException e) {
                return say(sender, args[3] + " is not a number.", NamedTextColor.RED);
            }
            service.set(mode, knob, value);
            return say(sender, mode + " " + knob.key() + " is now " + trim(Difficulty.of(mode).get(knob))
                    + " (" + trim(knob.min()) + " to " + trim(knob.max()) + ")", NamedTextColor.GREEN);
        }
        if (args[1].equalsIgnoreCase("save") && args.length >= 3) {
            String title = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
            String id = service.saveAs(mode, title, "Saved from " + mode);
            return id == null
                    ? say(sender, "Pick a different name.", NamedTextColor.RED)
                    : say(sender, "Saved as preset " + id, NamedTextColor.GREEN);
        }
        if (!service.apply(mode, args[1])) {
            return say(sender, "No preset called " + args[1] + ". See /cc difficulty list", NamedTextColor.RED);
        }
        sender.sendMessage(Component.text(mode + " is now on " + name(service, service.active(mode)), NamedTextColor.GREEN)
                .append(Component.text(" [undo]", NamedTextColor.GRAY)
                        .clickEvent(ClickEvent.suggestCommand("/cc difficulty " + mode + " normal"))
                        .hoverEvent(HoverEvent.showText(Component.text("Back to Normal")))));
        return true;
    }

    public List<String> complete(CommandSender sender, String[] args) {
        if (!sender.hasPermission("chaoscraft.admin")) return List.of();
        DifficultyService service = plugin.getDifficultyService();
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(plugin.getModeManager().getModeNames());
            options.add("list");
            options.add("delete");
        } else if (args.length == 2) {
            if (!args[0].equalsIgnoreCase("delete")) {
                options.add("set");
                options.add("save");
            }
            for (Preset preset : service.presets()) {
                if (!args[0].equalsIgnoreCase("delete") || !preset.builtIn()) options.add(preset.id());
            }
        } else if (args.length == 3 && args[1].equalsIgnoreCase("set")) {
            for (Knob knob : Knob.values()) options.add(knob.key());
        }
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
    }

    private static String name(DifficultyService service, String id) {
        Preset preset = service.preset(id);
        return preset == null ? "Custom" : preset.name();
    }

    private static String trim(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private static boolean say(CommandSender sender, String message, NamedTextColor color) {
        sender.sendMessage(Component.text(message, color));
        return true;
    }
}
