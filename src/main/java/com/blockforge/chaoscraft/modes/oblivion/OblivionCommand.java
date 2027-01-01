package com.blockforge.chaoscraft.modes.oblivion;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Locale;

/** Staff commands: {@code /cc modes oblivion <status|skip|reload>}. Starting and stopping work as for any mode. */
public final class OblivionCommand {
    public static final List<String> ACTIONS = List.of("status", "skip", "reload");
    public static final String PERMISSION = "chaoscraft.oblivion.admin";
    private static final String SONG = "song", LAUGH = "laugh";
    private static final List<String> PARTS = List.of(SONG, LAUGH);

    private final ChaosCraftPlugin plugin;

    public OblivionCommand(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    public void run(CommandSender sender, String[] args) {
        if (!(plugin.getModeManager().getMode(OblivionMode.NAME) instanceof OblivionMode mode)) return;
        switch (args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT)) {
            case "status" -> status(sender, mode);
            case "skip" -> skip(sender, mode, args.length < 2 ? "" : args[1].toLowerCase(Locale.ROOT));
            case "reload" -> {
                plugin.reloadModeSettings(mode);
                say(sender, "The settings of Oblivion are loaded again.", NamedTextColor.GREEN);
            }
            default -> {
                say(sender, "/cc modes oblivion start | stop", NamedTextColor.GOLD);
                say(sender, "/cc modes oblivion status: how far it is", NamedTextColor.GOLD);
                say(sender, "/cc modes oblivion skip <" + String.join("|", PARTS) + ">: jump to the song, or to right before it laughs", NamedTextColor.GOLD);
                say(sender, "/cc modes oblivion reload: read its settings file again", NamedTextColor.GOLD);
            }
        }
    }

    private void status(CommandSender sender, OblivionMode mode) {
        if (!mode.isActive()) {
            say(sender, "Oblivion is not running.", NamedTextColor.GRAY);
        } else if (!mode.sings()) {
            say(sender, "The bell has struck. The song begins in " + OblivionTimes.clock(mode.triggerLeft()) + ".", NamedTextColor.LIGHT_PURPLE);
        } else {
            say(sender, "The song plays, " + OblivionTimes.clock(mode.times().length() - mode.elapsed()) + " left. It "
                    + (mode.hasLaughed() ? "has laughed." : "has not laughed yet."), NamedTextColor.LIGHT_PURPLE);
        }
    }

    private void skip(CommandSender sender, OblivionMode mode, String part) {
        if (!PARTS.contains(part)) {
            say(sender, "Skip to what? " + String.join(", ", PARTS), NamedTextColor.RED);
        } else if (!mode.isActive()) {
            say(sender, "Oblivion is not running.", NamedTextColor.RED);
        } else if (part.equals(SONG) && mode.sings() || part.equals(LAUGH) && mode.hasLaughed()) {
            say(sender, "That is over already.", NamedTextColor.RED);
        } else {
            if (part.equals(SONG)) mode.skipToSong();
            else mode.skipToLaugh();
            say(sender, "On to the " + part + ".", NamedTextColor.GREEN);
        }
    }

    public List<String> complete(String[] args) {
        if (args.length == 1) return ACTIONS;
        return args.length == 2 && args[0].equalsIgnoreCase("skip") ? PARTS : List.of();
    }

    private static void say(CommandSender sender, String text, NamedTextColor color) {
        sender.sendMessage(Component.text(text, color));
    }
}
