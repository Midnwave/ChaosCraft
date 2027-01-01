package com.blockforge.chaoscraft.commands;

import com.blockforge.chaoscraft.api.dodge.DodgeMode;
import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.timer.ModeTimer;
import com.blockforge.chaoscraft.updater.UpdateChecker;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Stream;

/**
 * Main /chaoscraft (alias: /cc) command.
 *
 * Subcommands:
 *   help         — Full help menu (permission-filtered)
 *   modes        — Unified mode management (/cc modes <mode> <cmd>)
 *   timer        — Mode timer management (set/add/remove/pause/resume)
 *   devs         — Developer tools (gui)
 *   debug        — Debug info (attacks)
 *   reload       — Reload all configs
 *   update       — Check for and download updates from GitHub
 *   exempt       — Attack exempt list (add/remove/list)
 *   entertitlescreen / exittitlescreen — Title screen control
 *   item         — Give special items
 *   itemtag      — Item tag management
 *   settings     — Admin settings management
 *   codes        — Admin code management
 *   useragreement — User agreement admin
 *   play         — Execute play scripts
 */
public class ChaosCraftCommand implements CommandExecutor, TabCompleter {

    private final ChaosCraftPlugin plugin;

    private static final List<String> ROOT_SUBS = List.of(
            "help", "modes", "attack", "difficulty", "panel", "packs", "timer", "devs", "reload", "exempt", "debug", "update",
            "function", "entertitlescreen", "exittitlescreen", "item", "itemtag",
            "settings", "codes", "useragreement", "play",
            "kills", "setkills", "addkills", "setskills", "addskills", "setsurvivals", "addsurvivals",
            "badge", "shop", "flashing"
    );

    // Permission required for each subcommand (for tab-complete filtering and help display)
    private static final Map<String, String> SUB_PERMISSIONS = Map.ofEntries(
            Map.entry("help", "chaoscraft.use"),
            Map.entry("modes", "chaoscraft.use"),
            Map.entry("attack", "chaoscraft.admin"),
            Map.entry("difficulty", "chaoscraft.admin"),
            Map.entry("panel", "chaoscraft.admin"),
            Map.entry("packs", "chaoscraft.admin"),
            Map.entry("timer", "chaoscraft.admin"),
            Map.entry("devs", "chaoscraft.devs"),
            Map.entry("reload", "chaoscraft.admin"),
            Map.entry("exempt", "chaoscraft.admin"),
            Map.entry("debug", "chaoscraft.devs"),
            Map.entry("update", "chaoscraft.admin"),
            Map.entry("entertitlescreen", "chaoscraft.titlescreen"),
            Map.entry("exittitlescreen", "chaoscraft.titlescreen"),
            Map.entry("item", "chaoscraft.item.give"),
            Map.entry("itemtag", "chaoscraft.itemtag.use"),
            Map.entry("settings", "chaoscraft.settings.admin"),
            Map.entry("codes", "chaoscraft.codes.create"),
            Map.entry("useragreement", "chaoscraft.useragreement.admin"),
            Map.entry("play", "chaoscraft.play.admin"),
            Map.entry("function", "chaoscraft.admin"),
            Map.entry("kills", "chaoscraft.stats.view"),
            Map.entry("setkills", "chaoscraft.admin"),
            Map.entry("addkills", "chaoscraft.admin"),
            Map.entry("setskills", "chaoscraft.admin"),
            Map.entry("addskills", "chaoscraft.admin"),
            Map.entry("setsurvivals", "chaoscraft.admin"),
            Map.entry("addsurvivals", "chaoscraft.admin"),
            Map.entry("badge", "chaoscraft.badges.admin"),
            Map.entry("shop", "chaoscraft.shop.use"),
            Map.entry("flashing", "chaoscraft.use")
    );

    private static final List<String> TIMER_SUBS = List.of("set", "add", "remove", "pause", "resume");
    private static final List<String> DEVS_SUBS = List.of("gui");
    private static final List<String> EXEMPT_SUBS = List.of("add", "remove", "list");
    private static final List<String> DEBUG_SUBS = List.of("on", "off", "attacks", "bloodnight");
    private static final List<String> UPDATE_SUBS = List.of("check", "download");
    private static final List<String> MODE_ACTIONS = List.of("start", "stop");
    private static final List<String> ON_OFF = List.of("on", "off");
    private static final List<String> FUNCTION_SUBS = List.of(
            "startmodetimer", "stopmodetimer", "addtime", "removetime", "pausetimer", "resumetimer",
            "verifyexittitlescreen",
            "setdoommodepos1", "setdoommodepos2",
            "setorbspawn",
            "startbluemoonskyeffect", "stopbluemoonskyeffect",
            "togglebossinvincibility"
    );

    // Delegates for ported subcommands
    private final EnterTitleScreenCommand enterTitleScreenCmd;
    private final ExitTitleScreenCommand exitTitleScreenCmd;
    private final ItemCommand itemCmd;
    private final ItemTagCommand itemTagCmd;
    private final AdminSettingsCommand adminSettingsCmd;
    private final AdminCodesCommand adminCodesCmd;
    private final UserAgreementCommand userAgreementCmd;
    private final PlayCommand playCmd;
    private final DifficultyCommand difficultyCmd;

    // Mode-specific command handlers (used for /cc modes <mode> delegation)
    private final com.blockforge.chaoscraft.modes.corruption.CorruptionCommand corruptionHandler;
    private final com.blockforge.chaoscraft.modes.devilsdream.DevilsDreamCommand devilsDreamHandler;
    private final com.blockforge.chaoscraft.modes.bluemoon.BlueMoonCommand blueMoonHandler;
    private final com.blockforge.chaoscraft.modes.freezingice.FreezingIceCommand freezingIceHandler;
    private final com.blockforge.chaoscraft.modes.chain.ChainCommand chainHandler;
    private final com.blockforge.chaoscraft.modes.doom.DoomCommand doomHandler;
    private final com.blockforge.chaoscraft.modes.seer.SeerCommand seerHandler;
    private final com.blockforge.chaoscraft.modes.tutorial.TutorialCommand tutorialHandler;
    private final com.blockforge.chaoscraft.modes.fluffy.FluffyCommand fluffyHandler;
    private final com.blockforge.chaoscraft.modes.daybreak.DaybreakCommand daybreakHandler;
    private final com.blockforge.chaoscraft.modes.bloodnight.BloodCommand bloodNightHandler;
    private final com.blockforge.chaoscraft.modes.oblivion.OblivionCommand oblivionHandler;

    // Dev GUI
    private final DevGUI devGUI;

    public ChaosCraftCommand(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
        this.enterTitleScreenCmd = new EnterTitleScreenCommand(plugin);
        this.exitTitleScreenCmd = new ExitTitleScreenCommand(plugin);
        this.itemCmd = new ItemCommand(plugin);
        this.itemTagCmd = new ItemTagCommand();
        this.adminSettingsCmd = new AdminSettingsCommand(plugin);
        this.adminCodesCmd = new AdminCodesCommand(plugin);
        this.userAgreementCmd = new UserAgreementCommand(plugin);
        this.playCmd = new PlayCommand(plugin);
        this.difficultyCmd = new DifficultyCommand(plugin);
        this.corruptionHandler = new com.blockforge.chaoscraft.modes.corruption.CorruptionCommand(plugin);
        this.devilsDreamHandler = new com.blockforge.chaoscraft.modes.devilsdream.DevilsDreamCommand(plugin);
        this.blueMoonHandler = new com.blockforge.chaoscraft.modes.bluemoon.BlueMoonCommand(plugin);
        this.freezingIceHandler = new com.blockforge.chaoscraft.modes.freezingice.FreezingIceCommand(plugin);
        this.chainHandler = new com.blockforge.chaoscraft.modes.chain.ChainCommand(plugin);
        this.doomHandler = new com.blockforge.chaoscraft.modes.doom.DoomCommand(plugin);
        this.seerHandler = new com.blockforge.chaoscraft.modes.seer.SeerCommand(plugin);
        this.tutorialHandler = new com.blockforge.chaoscraft.modes.tutorial.TutorialCommand(plugin);
        this.fluffyHandler = new com.blockforge.chaoscraft.modes.fluffy.FluffyCommand(plugin);
        this.daybreakHandler = new com.blockforge.chaoscraft.modes.daybreak.DaybreakCommand(plugin);
        this.bloodNightHandler = new com.blockforge.chaoscraft.modes.bloodnight.BloodCommand(plugin);
        this.oblivionHandler = new com.blockforge.chaoscraft.modes.oblivion.OblivionCommand(plugin);
        this.devGUI = new DevGUI(plugin);

        // Register the DevGUI listener
        plugin.getServer().getPluginManager().registerEvents(devGUI, plugin);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sendBrief(sender);
            return true;
        }

        // Strip the subcommand name and pass remaining args to delegates
        String[] subArgs = Arrays.copyOfRange(args, 1, args.length);

        return switch (args[0].toLowerCase()) {
            case "help" -> handleHelp(sender);
            case "modes" -> handleModes(sender, command, label, args);
            case "attack" -> {
                DodgeCommands.attack(plugin, sender, subArgs);
                yield true;
            }
            case "difficulty" -> difficultyCmd.handle(sender, subArgs);
            case "panel" -> handlePanel(sender, subArgs);
            case "packs" -> handlePacks(sender, subArgs);
            case "timer" -> handleTimer(sender, args);
            case "devs" -> handleDevs(sender, args);
            case "debug" -> handleDebug(sender, args);
            case "update" -> handleUpdate(sender, args);
            case "reload" -> handleReload(sender);
            case "exempt" -> handleExempt(sender, args);
            case "function" -> handleFunction(sender, args);
            case "flashing" -> handleFlashing(sender, subArgs);
            // Ported subcommands -- delegate to their own command classes
            case "entertitlescreen" -> enterTitleScreenCmd.onCommand(sender, command, label, subArgs);
            case "exittitlescreen" -> exitTitleScreenCmd.onCommand(sender, command, label, subArgs);
            case "item" -> itemCmd.onCommand(sender, command, label, subArgs);
            case "itemtag" -> itemTagCmd.onCommand(sender, command, label, subArgs);
            case "settings" -> adminSettingsCmd.onCommand(sender, command, label, subArgs);
            case "codes" -> adminCodesCmd.onCommand(sender, command, label, subArgs);
            case "useragreement" -> userAgreementCmd.onCommand(sender, command, label, subArgs);
            case "play" -> playCmd.onCommand(sender, command, label, subArgs);
            case "kills", "setkills", "addkills", "setskills", "addskills", "setsurvivals", "addsurvivals" -> {
                var statsService = plugin.getPlayerStatsService();
                if (statsService == null) {
                    sender.sendMessage(Component.text("Stats service not available.", NamedTextColor.RED));
                    yield true;
                }
                yield new com.blockforge.chaoscraft.services.stats.StatsCommand(plugin, statsService)
                        .handle(sender, args[0], subArgs);
            }
            case "badge" -> {
                var badges = badgeCommand();
                if (!sender.hasPermission("chaoscraft.badges.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                } else if (badges == null) {
                    sender.sendMessage(Component.text("Badges are off; the server log says why.", NamedTextColor.RED));
                } else {
                    badges.staff(sender, subArgs);
                }
                yield true;
            }
            case "shop" -> {
                var shopSvc = plugin.getShopService();
                var shopGui = plugin.getShopGUIListener();
                if (shopSvc == null || shopGui == null) {
                    sender.sendMessage(Component.text("Shop service not available.", NamedTextColor.RED));
                    yield true;
                }
                yield new com.blockforge.chaoscraft.services.shop.ShopCommand(plugin, shopSvc, shopGui)
                        .onCommand(sender, command, label, subArgs);
            }
            default -> {
                sender.sendMessage(Component.text("Unknown subcommand: " + args[0] + ". Use /cc help for a full list.", NamedTextColor.RED));
                yield true;
            }
        };
    }

    // ========================
    // Brief info (no args)
    // ========================

    private void sendBrief(CommandSender sender) {
        sender.sendMessage(Component.text("ChaosCraft v" + plugin.getDescription().getVersion(), NamedTextColor.DARK_PURPLE, TextDecoration.BOLD));
        sender.sendMessage(Component.text("Use /cc help for a full list of commands.", NamedTextColor.GRAY));
    }

    // ========================
    // Help (permission-filtered)
    // ========================

    private boolean handleHelp(CommandSender sender) {
        sender.sendMessage(Component.empty());
        sender.sendMessage(Component.text("=== ChaosCraft Help ===", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD));
        sender.sendMessage(Component.text("Commands you have access to:", NamedTextColor.GRAY));
        sender.sendMessage(Component.empty());

        // Core
        helpSection(sender, "Core", NamedTextColor.GOLD);
        helpLine(sender, "/cc help", "chaoscraft.use", "Show this help menu");
        helpLine(sender, "/cc flashing <on|off>", "chaoscraft.use", "Turn flashing pictures off for yourself");
        helpLine(sender, "/cc reload", "chaoscraft.admin", "Reload all configs");
        helpLine(sender, "/cc timer <set|add|remove|pause|resume> [val]", "chaoscraft.admin", "Mode timer management");
        helpLine(sender, "/cc exempt <add|remove|list> [player]", "chaoscraft.admin", "Attack-exempt player management");
        helpLine(sender, "/cc update <check|download>", "chaoscraft.admin", "Plugin updates from GitHub");

        // Modes
        helpSection(sender, "Modes", NamedTextColor.LIGHT_PURPLE);
        helpLine(sender, "/cc modes <mode> start", "chaoscraft.mode.trigger", "Start a game mode");
        helpLine(sender, "/cc modes <mode> stop", "chaoscraft.mode.end", "Stop the active game mode");
        helpLine(sender, "/cc difficulty <mode> <preset>", "chaoscraft.admin", "Difficulty presets");
        helpLine(sender, "/cc attack <mode> <attack|random> [player]", "chaoscraft.admin", "Trigger one attack now");
        helpLine(sender, "/cc attack stop", "chaoscraft.admin", "Clear triggered attacks");
        helpLine(sender, "/cc panel", "chaoscraft.admin", "Open the web panel");
        helpLine(sender, "/cc packs", "chaoscraft.admin", "Resource packs: list, reload, send");
        helpLine(sender, "/badges [player]", "chaoscraft.badges.view", "Open the badge menu");
        helpLine(sender, "/cc badge <give|take|list>", "chaoscraft.badges.admin", "Give or take badges");

        Set<String> modeNames = plugin.getModeManager().getModeNames();
        for (String mode : modeNames) {
            String perm = "chaoscraft." + mode + ".admin";
            if (sender.hasPermission(perm)) {
                sender.sendMessage(Component.text("  /cc modes " + mode + " <cmd>", NamedTextColor.AQUA)
                        .append(Component.text(" — " + capitalize(mode) + " mode admin tools", NamedTextColor.GRAY)));
            }
        }

        // Dev
        helpSection(sender, "Developer", NamedTextColor.RED);
        helpLine(sender, "/cc devs gui", "chaoscraft.devs", "Open the developer GUI (commands, permissions, placeholders)");
        helpLine(sender, "/cc debug [on|off|attacks|bloodnight]", "chaoscraft.devs", "Label every attack in game, list the running ones, or tell everything about the Blood Night that runs");

        // Services
        helpSection(sender, "Services", NamedTextColor.GREEN);
        helpLine(sender, "/cc entertitlescreen <player> [reason]", "chaoscraft.titlescreen", "Force player into title screen");
        helpLine(sender, "/cc exittitlescreen <player> [reason]", "chaoscraft.titlescreen", "Force player out of title screen");
        helpLine(sender, "/settings", "chaoscraft.settings.use", "Open the player settings menu");
        helpLine(sender, "/codes", null, "Enter a promotional code");
        helpLine(sender, "/itemtag <add|remove|list> [tag]", "chaoscraft.itemtag.use", "View/manage item tags");
        helpLine(sender, "/ccperf <action>", "chaoscraft.performance.admin", "MythicMobs performance limiter");

        // Legacy shortcuts
        helpSection(sender, "Shortcuts", NamedTextColor.DARK_GRAY);
        helpLine(sender, "/triggermode <mode>", "chaoscraft.mode.trigger", "Legacy mode start command");
        helpLine(sender, "/endmode", "chaoscraft.mode.end", "Legacy mode stop command");

        sender.sendMessage(Component.empty());
        return true;
    }

    private void helpSection(CommandSender sender, String title, NamedTextColor color) {
        sender.sendMessage(Component.text("--- " + title + " ---", color, TextDecoration.BOLD));
    }

    private void helpLine(CommandSender sender, String command, String permission, String description) {
        // Only show commands the player has permission for (null permission = always show)
        if (permission != null && !sender.hasPermission(permission)) return;
        sender.sendMessage(Component.text("  " + command, NamedTextColor.AQUA)
                .append(Component.text(" — " + description, NamedTextColor.GRAY)));
    }

    // ========================
    // Flashing pictures
    // ========================

    private boolean handleFlashing(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players have a screen that can flash.", NamedTextColor.RED));
            return true;
        }
        var flashing = plugin.getFlashing();
        String wanted = args.length == 0 ? "" : args[0].toLowerCase();
        if (ON_OFF.contains(wanted)) flashing.turn(player, wanted.equals("on"));
        player.sendMessage(Component.text(flashing.isOff(player) ? "Flashing pictures are off for you. /cc flashing on turns them on again."
                : "Flashing pictures are on for you. /cc flashing off turns them off.", NamedTextColor.GRAY));
        return true;
    }

    // ========================
    // Modes subcommand
    // ========================

    private boolean handleModes(CommandSender sender, Command command, String label, String[] args) {
        // args[0] = "modes"
        Set<String> modeNames = plugin.getModeManager().getModeNames();

        if (args.length < 2) {
            sender.sendMessage(Component.text("=== Available Modes ===", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
            for (String mode : modeNames) {
                boolean active = plugin.getModeManager().isAnyModeActive()
                        && mode.equals(plugin.getModeManager().getActiveModeName());
                sender.sendMessage(Component.text("  " + mode, NamedTextColor.AQUA)
                        .append(Component.text(active ? " (ACTIVE)" : "", NamedTextColor.GREEN)));
            }
            sender.sendMessage(Component.text("Usage: /cc modes <mode> <start|stop|...>", NamedTextColor.GRAY));
            return true;
        }

        String modeName = args[1].toLowerCase();
        if (!modeNames.contains(modeName)) {
            sender.sendMessage(Component.text("Unknown mode: " + args[1] + ". Available: " + String.join(", ", modeNames), NamedTextColor.RED));
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage(Component.text("Usage: /cc modes " + modeName + " <start|stop|status|...>", NamedTextColor.GRAY));
            sender.sendMessage(Component.text("Use /cc modes " + modeName + " help for mode-specific commands.", NamedTextColor.GRAY));
            return true;
        }

        String action = args[2].toLowerCase();

        // Handle start/stop universally for all modes
        if ("start".equals(action)) {
            if (!sender.hasPermission("chaoscraft.mode.trigger")) {
                sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                return true;
            }
            if (plugin.getModeManager().isAnyModeActive()) {
                sender.sendMessage(Component.text("A mode is already active: " + plugin.getModeManager().getActiveModeName()
                        + ". Use /cc modes " + modeName + " stop first.", NamedTextColor.RED));
                return true;
            }
            boolean started = plugin.getModeManager().startMode(modeName);
            if (started) {
                sender.sendMessage(Component.text("Started mode: " + modeName, NamedTextColor.GREEN));
            } else {
                sender.sendMessage(Component.text("Failed to start mode: " + modeName, NamedTextColor.RED));
            }
            return true;
        }

        if ("stop".equals(action)) {
            if (!sender.hasPermission("chaoscraft.mode.end")) {
                sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                return true;
            }
            if (!plugin.getModeManager().isAnyModeActive()) {
                sender.sendMessage(Component.text("No mode is currently active.", NamedTextColor.RED));
                return true;
            }
            if (!modeName.equals(plugin.getModeManager().getActiveModeName())) {
                sender.sendMessage(Component.text(capitalize(modeName) + " is not the active mode. Active: "
                        + plugin.getModeManager().getActiveModeName(), NamedTextColor.RED));
                return true;
            }
            plugin.getModeManager().stopActiveMode();
            sender.sendMessage(Component.text("Stopped mode: " + modeName, NamedTextColor.GREEN));
            return true;
        }

        // Delegate remaining subcommands to the mode-specific handler
        // Shift args: ["modes", "chain", "test", "id"] -> ["test", "id"]
        String[] modeArgs = Arrays.copyOfRange(args, 2, args.length);

        // Trying out and checking dodge attacks works the same in every mode. Chain's own handler
        // does it too, because its self test also covers its mobs.
        if (!"chain".equals(modeName) && ("try".equals(action) || "selftest".equals(action))
                && plugin.getModeManager().getMode(modeName) instanceof DodgeMode dodge) {
            if (!sender.hasPermission("chaoscraft." + modeName + ".admin") && !sender.hasPermission("chaoscraft.admin")) {
                sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                return true;
            }
            DodgeCommands.run(plugin, sender, modeName, dodge, modeArgs);
            return true;
        }

        return switch (modeName) {
            case "corruption" -> {
                if (!sender.hasPermission("chaoscraft.corruption.admin") && !sender.hasPermission("chaoscraft.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    yield true;
                }
                yield corruptionHandler.onCommand(sender, command, label, modeArgs);
            }
            case "devilsdream" -> {
                if (!sender.hasPermission("chaoscraft.devilsdream.admin") && !sender.hasPermission("chaoscraft.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    yield true;
                }
                yield devilsDreamHandler.onCommand(sender, command, label, modeArgs);
            }
            case "bluemoon" -> {
                if (!sender.hasPermission("chaoscraft.bluemoon.admin") && !sender.hasPermission("chaoscraft.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    yield true;
                }
                yield blueMoonHandler.onCommand(sender, command, label, modeArgs);
            }
            case "freezingice" -> {
                if (!sender.hasPermission("chaoscraft.freezingice.admin") && !sender.hasPermission("chaoscraft.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    yield true;
                }
                yield freezingIceHandler.onCommand(sender, command, label, modeArgs);
            }
            case "chain" -> {
                if (!sender.hasPermission("chaoscraft.chain.admin") && !sender.hasPermission("chaoscraft.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    yield true;
                }
                yield chainHandler.onCommand(sender, command, label, modeArgs);
            }
            case "doom" -> {
                if (!sender.hasPermission("chaoscraft.doom.admin") && !sender.hasPermission("chaoscraft.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    yield true;
                }
                yield doomHandler.onCommand(sender, command, label, modeArgs);
            }
            case "seer" -> {
                if (!sender.hasPermission("chaoscraft.seer.admin") && !sender.hasPermission("chaoscraft.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    yield true;
                }
                yield seerHandler.onCommand(sender, command, label, modeArgs);
            }
            case "tutorial" -> {
                if (!sender.hasPermission("chaoscraft.tutorial.admin") && !sender.hasPermission("chaoscraft.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    yield true;
                }
                yield tutorialHandler.onCommand(sender, command, label, modeArgs);
            }
            case "fluffy" -> {
                if (!sender.hasPermission("chaoscraft.fluffy.admin") && !sender.hasPermission("chaoscraft.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    yield true;
                }
                yield fluffyHandler.onCommand(sender, command, label, modeArgs);
            }
            case "daybreak" -> {
                boolean builds = modeArgs.length > 0 && modeArgs[0].equalsIgnoreCase("house")
                        && sender.hasPermission(com.blockforge.chaoscraft.modes.daybreak.DaybreakCommand.HOUSE_PERMISSION);
                if (!builds && !sender.hasPermission("chaoscraft.daybreak.admin") && !sender.hasPermission("chaoscraft.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    yield true;
                }
                daybreakHandler.run(sender, modeArgs);
                yield true;
            }
            case "bloodnight" -> {
                if (runsBloodNight(sender)) bloodNightHandler.run(sender, modeArgs);
                else sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                yield true;
            }
            case "oblivion" -> {
                if (runsOblivion(sender)) oblivionHandler.run(sender, modeArgs);
                else sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                yield true;
            }
            default -> {
                sender.sendMessage(Component.text("Mode '" + modeName + "' does not have admin commands yet.", NamedTextColor.YELLOW));
                yield true;
            }
        };
    }

    private static boolean runsBloodNight(CommandSender sender) {
        return sender.hasPermission(com.blockforge.chaoscraft.modes.bloodnight.BloodCommand.PERMISSION) || sender.hasPermission("chaoscraft.admin");
    }

    private static boolean runsOblivion(CommandSender sender) {
        return sender.hasPermission(com.blockforge.chaoscraft.modes.oblivion.OblivionCommand.PERMISSION) || sender.hasPermission("chaoscraft.admin");
    }

    // ========================
    // Timer subcommand
    // ========================

    private boolean handleTimer(CommandSender sender, String[] args) {
        if (!sender.hasPermission("chaoscraft.admin")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /cc timer <set|add|remove|pause|resume> [value]", NamedTextColor.RED));
            return true;
        }

        ModeTimer timer = plugin.getModeTimer();
        switch (args[1].toLowerCase()) {
            case "set" -> {
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /cc timer set <time>  (e.g. 5:00, 1:30:00, 300)", NamedTextColor.RED));
                    return true;
                }
                long seconds = ModeTimer.parseTime(args[2]);
                timer.start(seconds);
                sender.sendMessage(Component.text("Timer set to " + timer.formatMmSs(), NamedTextColor.GREEN));
            }
            case "add" -> {
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /cc timer add <seconds>", NamedTextColor.RED));
                    return true;
                }
                try {
                    long sec = Long.parseLong(args[2]);
                    timer.addTime(sec);
                    sender.sendMessage(Component.text("Added " + sec + "s. Timer: " + timer.formatMmSs(), NamedTextColor.GREEN));
                } catch (NumberFormatException e) {
                    sender.sendMessage(Component.text("Invalid number: " + args[2], NamedTextColor.RED));
                }
            }
            case "remove" -> {
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /cc timer remove <seconds>", NamedTextColor.RED));
                    return true;
                }
                try {
                    long sec = Long.parseLong(args[2]);
                    timer.removeTime(sec);
                    sender.sendMessage(Component.text("Removed " + sec + "s. Timer: " + timer.formatMmSs(), NamedTextColor.GREEN));
                } catch (NumberFormatException e) {
                    sender.sendMessage(Component.text("Invalid number: " + args[2], NamedTextColor.RED));
                }
            }
            case "pause" -> {
                timer.pause();
                sender.sendMessage(Component.text("Timer paused.", NamedTextColor.YELLOW));
            }
            case "resume" -> {
                timer.resume();
                sender.sendMessage(Component.text("Timer resumed.", NamedTextColor.GREEN));
            }
            default -> sender.sendMessage(Component.text("Unknown timer action: " + args[1], NamedTextColor.RED));
        }
        return true;
    }

    // ========================
    // Devs subcommand (now includes GUI)
    // ========================

    private boolean handleDevs(CommandSender sender, String[] args) {
        if (!sender.hasPermission("chaoscraft.devs")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /cc devs <gui>", NamedTextColor.RED));
            return true;
        }

        if (args[1].equalsIgnoreCase("gui")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Component.text("Must be a player.", NamedTextColor.RED));
                return true;
            }
            devGUI.openCommandsPage(player);
            return true;
        }

        sender.sendMessage(Component.text("Unknown devs command: " + args[1], NamedTextColor.RED));
        return true;
    }

    // ========================
    // Debug subcommand
    // ========================

    private boolean handleDebug(CommandSender sender, String[] args) {
        if (!sender.hasPermission("chaoscraft.devs")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }
        switch (args.length < 2 ? (plugin.isDebug() ? "off" : "on") : args[1].toLowerCase()) {
            case "on" -> {
                plugin.setDebug(true);
                sender.sendMessage(Component.text("Debug mode: ON", NamedTextColor.GREEN));
            }
            case "off" -> {
                plugin.setDebug(false);
                sender.sendMessage(Component.text("Debug mode: OFF", NamedTextColor.RED));
            }
            case "attacks" -> {
                List<String> running = plugin.getModeManager().getAllModes().stream()
                        .flatMap(mode -> mode instanceof DodgeMode dodge
                                ? dodge.getDirector().describeRunning().stream() : Stream.empty())
                        .toList();
                if (running.isEmpty()) {
                    sender.sendMessage(Component.text("No attacks are running.", NamedTextColor.GRAY));
                    return true;
                }
                running.forEach(line -> sender.sendMessage(Component.text(line, NamedTextColor.YELLOW)));
            }
            case "bloodnight" -> bloodNightHandler.debug(sender);
            default -> sender.sendMessage(Component.text("Unknown debug target: " + args[1], NamedTextColor.RED));
        }
        return true;
    }

    // ========================
    // Update subcommand
    // ========================

    private boolean handleUpdate(CommandSender sender, String[] args) {
        if (!sender.hasPermission("chaoscraft.admin")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /cc update <check|download>", NamedTextColor.RED));
            return true;
        }

        UpdateChecker updater = plugin.getUpdateChecker();
        if (updater == null) {
            sender.sendMessage(Component.text("Updater is disabled.", NamedTextColor.RED));
            return true;
        }

        switch (args[1].toLowerCase()) {
            case "check" -> updater.checkForUpdate(sender);
            case "download" -> updater.downloadUpdate(sender);
            default -> sender.sendMessage(Component.text("Usage: /cc update <check|download>", NamedTextColor.RED));
        }
        return true;
    }

    // ========================
    // Reload
    // ========================

    private boolean handleReload(CommandSender sender) {
        if (!sender.hasPermission("chaoscraft.admin")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }
        plugin.reload();
        sender.sendMessage(Component.text("ChaosCraft configuration reloaded.", NamedTextColor.GREEN));
        return true;
    }

    // ========================
    // Web panel
    // ========================

    /** panel [logout] — a one-time sign-in link to the web panel, or sign everyone out. */
    private boolean handlePanel(CommandSender sender, String[] args) {
        if (!sender.hasPermission("chaoscraft.admin")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }
        var web = plugin.getWebService();
        if (args.length >= 1 && args[0].equalsIgnoreCase("logout")) {
            sender.sendMessage(Component.text("Signed " + web.signOutEveryone() + " out of the panel.",
                    NamedTextColor.GREEN));
            return true;
        }
        String link = web.signInLink(sender.getName());
        if (link == null) {
            sender.sendMessage(Component.text(
                    "The web panel is off. Set a port in plugins/ChaosCraft/web.yml, then /cc reload.",
                    NamedTextColor.RED));
            return true;
        }
        sender.sendMessage(Component.text("Click to open the ChaosCraft panel", NamedTextColor.GOLD)
                .decorate(TextDecoration.UNDERLINED)
                .clickEvent(net.kyori.adventure.text.event.ClickEvent.openUrl(link))
                .hoverEvent(net.kyori.adventure.text.event.HoverEvent.showText(Component.text(link))));
        sender.sendMessage(Component.text("The link works once, for 5 minutes. Don't share it.",
                NamedTextColor.GRAY));
        // A console cannot click, so it is given the address to copy
        if (!(sender instanceof Player)) sender.sendMessage(Component.text(link, NamedTextColor.WHITE));
        return true;
    }

    // ========================
    // Resource packs
    // ========================

    /** packs [list|reload|send [player]] */
    private boolean handlePacks(CommandSender sender, String[] args) {
        if (!sender.hasPermission("chaoscraft.admin")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }
        var packs = plugin.getPackService();
        String what = args.length == 0 ? "list" : args[0].toLowerCase();
        switch (what) {
            case "reload" -> {
                packs.load();
                sender.sendMessage(Component.text("packs.yml reloaded.", NamedTextColor.GREEN));
            }
            case "send" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Packs sent to " + packs.sendToAll() + " player(s).",
                            NamedTextColor.GREEN));
                    return true;
                }
                Player target = org.bukkit.Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text(args[1] + " is not online.", NamedTextColor.RED));
                    return true;
                }
                sender.sendMessage(Component.text("Sent " + packs.send(target) + " pack(s) to " + target.getName() + ".",
                        NamedTextColor.GREEN));
            }
            case "list" -> packs.summary().forEach(line ->
                    sender.sendMessage(Component.text(line, NamedTextColor.GRAY)));
            default -> sender.sendMessage(Component.text("Usage: /cc packs [list|reload|send [player]]",
                    NamedTextColor.RED));
        }
        return true;
    }

    // ========================
    // Function (startmodetimer, stopmodetimer)
    // ========================

    /** Null when badges could not start. */
    private com.blockforge.chaoscraft.services.badges.BadgeCommand badgeCommand() {
        var badges = plugin.getBadgeService();
        return badges == null ? null
                : new com.blockforge.chaoscraft.services.badges.BadgeCommand(badges, plugin.getBadgeMenu());
    }

    private boolean handleFunction(CommandSender sender, String[] args) {
        if (!sender.hasPermission("chaoscraft.admin")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text(
                    "Usage: /cc function <startmodetimer|stopmodetimer|addtime|removetime|pausetimer|resumetimer>",
                    NamedTextColor.RED));
            return true;
        }

        switch (args[1].toLowerCase()) {
            case "startmodetimer" -> {
                var timerHud = plugin.getModeTimerHud();
                if (timerHud == null) {
                    sender.sendMessage(Component.text("Timer HUD not initialized.", NamedTextColor.RED));
                    return true;
                }
                // Usage: /cc function startmodetimer <duration> <flash_at> [delay_seconds]
                if (args.length < 4) {
                    sender.sendMessage(Component.text(
                            "Usage: /cc function startmodetimer <duration> <flash_at> [delay_seconds]",
                            NamedTextColor.YELLOW));
                    sender.sendMessage(Component.text(
                            "Example: /cc function startmodetimer 2:30 0:30 5",
                            NamedTextColor.GRAY));
                    return true;
                }
                long duration = ModeTimer.parseTime(args[2]);
                long flashAt = ModeTimer.parseTime(args[3]);
                long delay = args.length >= 5 ? ModeTimer.parseTime(args[4]) : 0;
                if (duration <= 0) {
                    sender.sendMessage(Component.text("Invalid duration: " + args[2], NamedTextColor.RED));
                    return true;
                }
                timerHud.startHud(duration, flashAt, delay);
                String msg = "Mode timer started: " + args[2] + " (flash at " + args[3] + " remaining)";
                if (delay > 0) msg += " with " + delay + "s delay";
                sender.sendMessage(Component.text(msg, NamedTextColor.GREEN));
            }
            case "stopmodetimer" -> {
                var timerHud = plugin.getModeTimerHud();
                if (timerHud == null) {
                    sender.sendMessage(Component.text("Timer HUD not initialized.", NamedTextColor.RED));
                    return true;
                }
                timerHud.stopHud();
                sender.sendMessage(Component.text("Mode timer HUD stopped.", NamedTextColor.GREEN));
            }
            case "addtime" -> {
                // /cc function addtime <seconds or MM:SS>
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /cc function addtime <seconds or MM:SS>", NamedTextColor.YELLOW));
                    return true;
                }
                long addSecs = ModeTimer.parseTime(args[2]);
                plugin.getModeTimer().addTime(addSecs);
                sender.sendMessage(Component.text("Added " + addSecs + "s to timer.", NamedTextColor.GREEN));
            }
            case "removetime" -> {
                // /cc function removetime <seconds or MM:SS>
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /cc function removetime <seconds or MM:SS>", NamedTextColor.YELLOW));
                    return true;
                }
                long removeSecs = ModeTimer.parseTime(args[2]);
                plugin.getModeTimer().removeTime(removeSecs);
                sender.sendMessage(Component.text("Removed " + removeSecs + "s from timer.", NamedTextColor.GREEN));
            }
            case "pausetimer" -> {
                plugin.getModeTimer().pause();
                sender.sendMessage(Component.text("Timer paused.", NamedTextColor.GREEN));
            }
            case "resumetimer" -> {
                plugin.getModeTimer().resume();
                sender.sendMessage(Component.text("Timer resumed.", NamedTextColor.GREEN));
            }
            case "verifyexittitlescreen" -> {
                // /cc function verifyexittitlescreen <player>
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /cc function verifyexittitlescreen <player>", NamedTextColor.YELLOW));
                    return true;
                }
                Player target = plugin.getServer().getPlayerExact(args[2]);
                if (target == null || !target.isOnline()) {
                    sender.sendMessage(Component.text("Player not found or offline: " + args[2], NamedTextColor.RED));
                    return true;
                }
                // Run on-player-ready-commands if a mode is active
                plugin.getModeManager().runPlayerReadyCommands(target);
                sender.sendMessage(Component.text("Verified title screen exit for " + target.getName(), NamedTextColor.GREEN));
            }
            case "setdoommodepos1", "setdoommodepos2" -> {
                if (!sender.hasPermission("chaoscraft.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    return true;
                }
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(Component.text("Must be a player to set arena positions.", NamedTextColor.RED));
                    return true;
                }
                var mode = plugin.getModeManager().getMode("doom");
                if (!(mode instanceof com.blockforge.chaoscraft.modes.doom.DoomMode doomMode)) {
                    sender.sendMessage(Component.text("Doom Mode not found!", NamedTextColor.RED));
                    return true;
                }
                var loc = player.getLocation();
                if (args[1].equalsIgnoreCase("setdoommodepos1")) {
                    doomMode.getDoomConfig().setArenaPos1(loc);
                    sender.sendMessage(Component.text("Doom Mode pos1 set to: "
                            + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()
                            + " in world " + (loc.getWorld() != null ? loc.getWorld().getName() : "?"), NamedTextColor.GREEN));
                } else {
                    doomMode.getDoomConfig().setArenaPos2(loc);
                    sender.sendMessage(Component.text("Doom Mode pos2 set to: "
                            + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()
                            + " in world " + (loc.getWorld() != null ? loc.getWorld().getName() : "?"), NamedTextColor.GREEN));
                }
            }
            case "setorbspawn" -> {
                if (!sender.hasPermission("chaoscraft.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    return true;
                }
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(Component.text("Must be a player.", NamedTextColor.RED));
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /cc function setorbspawn <1-10>", NamedTextColor.YELLOW));
                    return true;
                }
                try {
                    int index = Integer.parseInt(args[2]);
                    var mode = plugin.getModeManager().getMode("seer");
                    if (!(mode instanceof com.blockforge.chaoscraft.modes.seer.SeerMode seerMode)) {
                        sender.sendMessage(Component.text("Seer Mode not found!", NamedTextColor.RED));
                        return true;
                    }
                    int maxOrbs = seerMode.getSeerConfig().getOrbCount();
                    if (index < 1 || index > maxOrbs) {
                        sender.sendMessage(Component.text("Orb index must be 1-" + maxOrbs + ".", NamedTextColor.RED));
                        return true;
                    }
                    seerMode.getSeerConfig().setOrbPosition(index, player.getLocation());
                    sender.sendMessage(Component.text("Orb " + index + " position set to: "
                            + player.getLocation().getBlockX() + ", " + player.getLocation().getBlockY() + ", " + player.getLocation().getBlockZ()
                            + " in world " + (player.getWorld() != null ? player.getWorld().getName() : "?"), NamedTextColor.GREEN));
                } catch (NumberFormatException e) {
                    sender.sendMessage(Component.text("Invalid number. Usage: /cc function setorbspawn <1-10>", NamedTextColor.RED));
                }
            }
            case "startbluemoonskyeffect" -> {
                var bmMode = plugin.getModeManager().getMode("bluemoon");
                if (bmMode instanceof com.blockforge.chaoscraft.modes.bluemoon.BlueMoonMode blueMoon) {
                    var skyEffect = blueMoon.getSkyEffect();
                    if (skyEffect.isNightActive()) {
                        sender.sendMessage(Component.text("Sky effect already active.", NamedTextColor.YELLOW));
                    } else {
                        skyEffect.startTransitionToNight(blueMoon.getBlueMoonWorld());
                        sender.sendMessage(Component.text("Blue Moon sky effect starting — transitioning to midnight.", NamedTextColor.LIGHT_PURPLE));
                    }
                } else {
                    // No active mode — still allow for testing via any world
                    if (sender instanceof Player player) {
                        var skyEffect = new com.blockforge.chaoscraft.modes.bluemoon.BlueMoonSkyEffect(plugin);
                        skyEffect.startTransitionToNight(player.getWorld());
                        sender.sendMessage(Component.text("Sky transition started (standalone).", NamedTextColor.GREEN));
                    } else {
                        sender.sendMessage(Component.text("Must be a player or Blue Moon must be active.", NamedTextColor.RED));
                    }
                }
            }
            case "stopbluemoonskyeffect" -> {
                var bmMode = plugin.getModeManager().getMode("bluemoon");
                if (bmMode instanceof com.blockforge.chaoscraft.modes.bluemoon.BlueMoonMode blueMoon) {
                    var skyEffect = blueMoon.getSkyEffect();
                    if (!skyEffect.isNightActive() && !skyEffect.isTransitioning()) {
                        sender.sendMessage(Component.text("Sky effect not active.", NamedTextColor.YELLOW));
                    } else {
                        skyEffect.startTransitionToSunrise(blueMoon.getBlueMoonWorld());
                        sender.sendMessage(Component.text("Transitioning back to sunrise.", NamedTextColor.LIGHT_PURPLE));
                    }
                } else {
                    sender.sendMessage(Component.text("Blue Moon mode not active.", NamedTextColor.RED));
                }
            }
            case "togglebossinvincibility" -> {
                var bmMode2 = plugin.getModeManager().getMode("bluemoon");
                if (bmMode2 instanceof com.blockforge.chaoscraft.modes.bluemoon.BlueMoonMode blueMoon2) {
                    var bm = blueMoon2.getBossManager();
                    boolean current = bm.isBossInvincible();
                    bm.setDebugDisableInvincibility(!bm.isDebugDisableInvincibility());
                    boolean nowDisabled = bm.isDebugDisableInvincibility();
                    sender.sendMessage(Component.text("Boss invincibility " + (nowDisabled ? "DISABLED" : "ENABLED"),
                            nowDisabled ? NamedTextColor.RED : NamedTextColor.GREEN));
                } else {
                    sender.sendMessage(Component.text("Blue Moon mode not loaded.", NamedTextColor.RED));
                }
            }
            default -> sender.sendMessage(Component.text("Unknown function: " + args[1]
                    + ". Use tab completion for available functions.",
                    NamedTextColor.RED));
        }
        return true;
    }

    // ========================
    // Exempt
    // ========================

    private boolean handleExempt(CommandSender sender, String[] args) {
        if (!sender.hasPermission("chaoscraft.admin")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /cc exempt <add|remove|list> [player]", NamedTextColor.RED));
            return true;
        }

        var manager = plugin.getModeManager();
        var activeMode = manager.getActiveMode();

        switch (args[1].toLowerCase()) {
            case "add" -> {
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /cc exempt add <player>", NamedTextColor.RED));
                    return true;
                }
                var target = plugin.getServer().getPlayerExact(args[2]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not found: " + args[2], NamedTextColor.RED));
                    return true;
                }
                if (activeMode != null) {
                    activeMode.addExempt(target);
                }
                sender.sendMessage(Component.text("Added " + target.getName() + " to exempt list.", NamedTextColor.GREEN));
            }
            case "remove" -> {
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /cc exempt remove <player>", NamedTextColor.RED));
                    return true;
                }
                var target = plugin.getServer().getPlayerExact(args[2]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not found: " + args[2], NamedTextColor.RED));
                    return true;
                }
                if (activeMode != null) {
                    activeMode.removeExempt(target);
                }
                sender.sendMessage(Component.text("Removed " + target.getName() + " from exempt list.", NamedTextColor.GREEN));
            }
            case "list" -> {
                if (activeMode == null) {
                    sender.sendMessage(Component.text("No active mode.", NamedTextColor.RED));
                    return true;
                }
                var exemptIds = activeMode.getExemptPlayers();
                if (exemptIds.isEmpty()) {
                    sender.sendMessage(Component.text("No exempt players.", NamedTextColor.GRAY));
                } else {
                    sender.sendMessage(Component.text("Exempt players:", NamedTextColor.GOLD));
                    for (var uuid : exemptIds) {
                        var p = plugin.getServer().getPlayer(uuid);
                        String name = p != null ? p.getName() : uuid.toString();
                        sender.sendMessage(Component.text(" - " + name, NamedTextColor.GRAY));
                    }
                }
            }
            default -> sender.sendMessage(Component.text("Unknown exempt action: " + args[1], NamedTextColor.RED));
        }
        return true;
    }

    // ========================
    // Tab completion (permission-filtered)
    // ========================

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                 @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            // Filter root subcommands by permission
            List<String> filtered = new ArrayList<>();
            for (String sub : ROOT_SUBS) {
                String perm = SUB_PERMISSIONS.get(sub);
                if (perm == null || sender.hasPermission(perm)) {
                    filtered.add(sub);
                }
            }
            return filterStartsWith(filtered, args[0]);
        }

        String sub = args[0].toLowerCase();

        // Check permission before showing any deeper completions
        String requiredPerm = SUB_PERMISSIONS.get(sub);
        if (requiredPerm != null && !sender.hasPermission(requiredPerm)) {
            return List.of();
        }
        if (sub.equals("badge")) {
            var badges = badgeCommand();
            return badges == null ? List.of() : badges.staffTab(Arrays.copyOfRange(args, 1, args.length));
        }

        // Modes subcommand tab completion
        if ("modes".equals(sub)) {
            return tabCompleteModes(sender, args);
        }
        if ("attack".equals(sub)) {
            return DodgeCommands.completeAttack(plugin, sender, Arrays.copyOfRange(args, 1, args.length));
        }
        if ("difficulty".equals(sub)) {
            return difficultyCmd.complete(sender, Arrays.copyOfRange(args, 1, args.length));
        }

        // For ported subcommands, delegate tab completion with shifted args
        if (List.of("entertitlescreen", "exittitlescreen", "item", "itemtag",
                "settings", "codes", "useragreement", "play").contains(sub)) {
            String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
            TabCompleter delegate = switch (sub) {
                case "entertitlescreen" -> enterTitleScreenCmd;
                case "exittitlescreen" -> exitTitleScreenCmd;
                case "item" -> itemCmd;
                case "itemtag" -> itemTagCmd;
                case "settings" -> adminSettingsCmd;
                case "codes" -> adminCodesCmd;
                case "useragreement" -> userAgreementCmd;
                case "play" -> playCmd;
                default -> null;
            };
            if (delegate != null) {
                return delegate.onTabComplete(sender, command, alias, subArgs);
            }
        }

        if (args.length == 2) {
            return switch (sub) {
                case "timer" -> filterStartsWith(TIMER_SUBS, args[1]);
                case "devs" -> filterStartsWith(DEVS_SUBS, args[1]);
                case "debug" -> filterStartsWith(DEBUG_SUBS, args[1]);
                case "update" -> filterStartsWith(UPDATE_SUBS, args[1]);
                case "exempt" -> filterStartsWith(EXEMPT_SUBS, args[1]);
                case "panel" -> filterStartsWith(List.of("logout"), args[1]);
                case "packs" -> filterStartsWith(List.of("list", "reload", "send"), args[1]);
                case "function" -> filterStartsWith(FUNCTION_SUBS, args[1]);
                case "flashing" -> filterStartsWith(ON_OFF, args[1]);
                default -> List.of();
            };
        }

        if (args.length == 3) {
            if (args[0].equalsIgnoreCase("exempt") &&
                    (args[1].equalsIgnoreCase("add") || args[1].equalsIgnoreCase("remove"))) {
                return null; // Default to online player names
            }
        }
        return List.of();
    }

    /**
     * Tab complete for /cc modes <mode> <action> [args...]
     */
    private List<String> tabCompleteModes(CommandSender sender, String[] args) {
        Set<String> modeNames = plugin.getModeManager().getModeNames();

        // /cc modes <mode>
        if (args.length == 2) {
            return filterStartsWith(new ArrayList<>(modeNames), args[1]);
        }

        String modeName = args[1].toLowerCase();
        if (!modeNames.contains(modeName)) return List.of();

        // /cc modes <mode> <action>
        if (args.length == 3) {
            List<String> actions = new ArrayList<>(MODE_ACTIONS); // start, stop

            // Add mode-specific actions based on which mode
            switch (modeName) {
                case "corruption" -> {
                    if (sender.hasPermission("chaoscraft.corruption.admin") || sender.hasPermission("chaoscraft.admin")) {
                        actions.addAll(List.of("status", "debug", "test", "clearattacks",
                                "spawninterval", "toggleexempt", "list", "reload", "corruption", "restore"));
                    }
                }
                case "devilsdream" -> {
                    if (sender.hasPermission("chaoscraft.devilsdream.admin") || sender.hasPermission("chaoscraft.admin")) {
                        actions.addAll(List.of("status", "debug", "test", "clearattacks",
                                "spawninterval", "toggleexempt", "list", "reload", "adaptation", "resetadaptation"));
                    }
                }
                case "bluemoon" -> {
                    if (sender.hasPermission("chaoscraft.bluemoon.admin") || sender.hasPermission("chaoscraft.admin")) {
                        actions.addAll(List.of("status", "debug", "test", "clearattacks",
                                "spawninterval", "toggleexempt", "list", "reload", "boss", "gimmick"));
                    }
                }
                case "freezingice" -> {
                    if (sender.hasPermission("chaoscraft.freezingice.admin") || sender.hasPermission("chaoscraft.admin")) {
                        actions.addAll(List.of("status", "debug", "test", "clearattacks",
                                "spawninterval", "toggleexempt", "list", "reload"));
                    }
                }
                case "chain" -> {
                    if (sender.hasPermission("chaoscraft.chain.admin") || sender.hasPermission("chaoscraft.admin")) {
                        actions.addAll(List.of("status", "debug", "test", "clearattacks",
                                "spawninterval", "toggleexempt", "list", "reload"));
                    }
                }
                case "doom" -> {
                    if (sender.hasPermission("chaoscraft.doom.admin") || sender.hasPermission("chaoscraft.admin")) {
                        actions.addAll(List.of("status", "debug", "test", "clearattacks",
                                "spawninterval", "toggleexempt", "list", "reload"));
                    }
                }
                case "seer" -> {
                    if (sender.hasPermission("chaoscraft.seer.admin") || sender.hasPermission("chaoscraft.admin")) {
                        actions.addAll(List.of("status", "debug", "test", "clearattacks",
                                "spawninterval", "toggleexempt", "list", "reload", "boss", "orbs"));
                    }
                }
                case "fluffy" -> {
                    if (sender.hasPermission("chaoscraft.fluffy.admin") || sender.hasPermission("chaoscraft.admin")) {
                        actions.addAll(List.of("status", "debug", "test", "list", "clearattacks",
                                "spawninterval", "rainspawn", "rainstatus", "flora", "toggleexempt", "reload"));
                    }
                }
                case "daybreak" -> {
                    if (sender.hasPermission("chaoscraft.daybreak.admin") || sender.hasPermission("chaoscraft.admin")) {
                        actions.addAll(com.blockforge.chaoscraft.modes.daybreak.DaybreakCommand.ACTIONS);
                    } else if (sender.hasPermission(com.blockforge.chaoscraft.modes.daybreak.DaybreakCommand.HOUSE_PERMISSION)) {
                        actions.add("house");
                    }
                }
                case "bloodnight" -> {
                    if (runsBloodNight(sender)) actions.addAll(com.blockforge.chaoscraft.modes.bloodnight.BloodCommand.ACTIONS);
                }
                case "oblivion" -> {
                    if (runsOblivion(sender)) actions.addAll(com.blockforge.chaoscraft.modes.oblivion.OblivionCommand.ACTIONS);
                }
            }

            if (!"chain".equals(modeName) && plugin.getModeManager().getMode(modeName) instanceof DodgeMode
                    && (sender.hasPermission("chaoscraft." + modeName + ".admin") || sender.hasPermission("chaoscraft.admin"))) {
                actions.addAll(List.of("try", "selftest"));
            }

            // Filter start/stop by permission
            if (!sender.hasPermission("chaoscraft.mode.trigger")) actions.remove("start");
            if (!sender.hasPermission("chaoscraft.mode.end")) actions.remove("stop");

            return filterStartsWith(actions, args[2]);
        }

        // Deeper tab completion — delegate to mode-specific handlers
        // Shift args: ["modes", "chain", "test", "..."] -> ["test", "..."]
        String[] modeArgs = Arrays.copyOfRange(args, 2, args.length);

        if (!"chain".equals(modeName) && "try".equalsIgnoreCase(args[2])
                && plugin.getModeManager().getMode(modeName) instanceof DodgeMode dodge) {
            if (!sender.hasPermission("chaoscraft." + modeName + ".admin") && !sender.hasPermission("chaoscraft.admin")) {
                return List.of();
            }
            // Past the attack id comes a player name, which the server completes itself
            return modeArgs.length == 2 ? filterStartsWith(DodgeCommands.ids(dodge), modeArgs[1]) : null;
        }
        if (!"chain".equals(modeName) && "selftest".equalsIgnoreCase(args[2])
                && plugin.getModeManager().getMode(modeName) instanceof DodgeMode) {
            return modeArgs.length == 2
                    ? filterStartsWith(List.of(com.blockforge.chaoscraft.api.dodge.RigSelfTest.QUICK), modeArgs[1]) : List.of();
        }

        return switch (modeName) {
            case "corruption" -> {
                if (!sender.hasPermission("chaoscraft.corruption.admin") && !sender.hasPermission("chaoscraft.admin")) yield List.of();
                List<String> result = corruptionHandler.onTabComplete(sender, null, "", modeArgs);
                yield result != null ? result : List.of();
            }
            case "devilsdream" -> {
                if (!sender.hasPermission("chaoscraft.devilsdream.admin") && !sender.hasPermission("chaoscraft.admin")) yield List.of();
                List<String> result = devilsDreamHandler.onTabComplete(sender, null, "", modeArgs);
                yield result != null ? result : List.of();
            }
            case "bluemoon" -> {
                if (!sender.hasPermission("chaoscraft.bluemoon.admin") && !sender.hasPermission("chaoscraft.admin")) yield List.of();
                List<String> result = blueMoonHandler.onTabComplete(sender, null, "", modeArgs);
                yield result != null ? result : List.of();
            }
            case "freezingice" -> {
                if (!sender.hasPermission("chaoscraft.freezingice.admin") && !sender.hasPermission("chaoscraft.admin")) yield List.of();
                List<String> result = freezingIceHandler.onTabComplete(sender, null, "", modeArgs);
                yield result != null ? result : List.of();
            }
            case "chain" -> {
                if (!sender.hasPermission("chaoscraft.chain.admin") && !sender.hasPermission("chaoscraft.admin")) yield List.of();
                List<String> result = chainHandler.onTabComplete(sender, null, "", modeArgs);
                yield result != null ? result : List.of();
            }
            case "doom" -> {
                if (!sender.hasPermission("chaoscraft.doom.admin") && !sender.hasPermission("chaoscraft.admin")) yield List.of();
                List<String> result = doomHandler.onTabComplete(sender, null, "", modeArgs);
                yield result != null ? result : List.of();
            }
            case "seer" -> {
                if (!sender.hasPermission("chaoscraft.seer.admin") && !sender.hasPermission("chaoscraft.admin")) yield List.of();
                List<String> result = seerHandler.onTabComplete(sender, null, "", modeArgs);
                yield result != null ? result : List.of();
            }
            case "tutorial" -> {
                if (!sender.hasPermission("chaoscraft.tutorial.admin") && !sender.hasPermission("chaoscraft.admin")) yield List.of();
                List<String> result = tutorialHandler.onTabComplete(sender, null, "", modeArgs);
                yield result != null ? result : List.of();
            }
            case "fluffy" -> {
                if (!sender.hasPermission("chaoscraft.fluffy.admin") && !sender.hasPermission("chaoscraft.admin")) yield List.of();
                List<String> result = fluffyHandler.onTabComplete(sender, null, "", modeArgs);
                yield result != null ? result : List.of();
            }
            case "daybreak" -> {
                boolean builds = modeArgs.length > 0 && modeArgs[0].equalsIgnoreCase("house")
                        && sender.hasPermission(com.blockforge.chaoscraft.modes.daybreak.DaybreakCommand.HOUSE_PERMISSION);
                if (!builds && !sender.hasPermission("chaoscraft.daybreak.admin") && !sender.hasPermission("chaoscraft.admin")) yield List.of();
                yield filterStartsWith(daybreakHandler.complete(modeArgs), args[args.length - 1]);
            }
            case "bloodnight" -> runsBloodNight(sender) ? filterStartsWith(bloodNightHandler.complete(modeArgs), args[args.length - 1]) : List.of();
            case "oblivion" -> runsOblivion(sender) ? filterStartsWith(oblivionHandler.complete(modeArgs), args[args.length - 1]) : List.of();
            default -> List.of();
        };
    }

    // ========================
    // Helpers
    // ========================

    private List<String> filterStartsWith(List<String> options, String prefix) {
        String lower = prefix.toLowerCase();
        List<String> result = new ArrayList<>();
        for (String opt : options) {
            if (opt.toLowerCase().startsWith(lower)) result.add(opt);
        }
        return result;
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}
