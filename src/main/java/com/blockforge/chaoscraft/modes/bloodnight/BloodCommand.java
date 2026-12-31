package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.attack.AttackType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Staff commands: {@code /cc modes bloodnight <status|skip|attack|show|reload|selftest>}. Starting and stopping work as for any mode. */
public final class BloodCommand {
    public static final List<String> ACTIONS = List.of("status", "skip", "attack", "show", "reload", "selftest");
    public static final String PERMISSION = "chaoscraft.bloodnight.admin";
    private static final List<Phase> PARTS = List.of(Phase.STEALTH, Phase.CHASE);
    private static final String GIANT = "giant";
    /** What can be looked at. */
    private static final List<String> SHOWS = Stream.concat(Stream.of(GIANT), ScreenPreview.PARTS.stream()).toList();

    private final ChaosCraftPlugin plugin;

    public BloodCommand(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    public void run(CommandSender sender, String[] args) {
        if (!(plugin.getModeManager().getMode(BloodNightMode.NAME) instanceof BloodNightMode mode)) return;
        switch (args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT)) {
            case "status" -> status(sender, mode);
            case "skip" -> skip(sender, mode, args);
            case "attack" -> attack(sender, mode, args);
            case "show" -> show(sender, mode, args);
            case "reload" -> {
                plugin.reloadModeSettings(mode);
                mode.getAttackRegistry().reloadConfigs();
                say(sender, "The settings of Blood Night and of its attacks are loaded again.", NamedTextColor.GREEN);
            }
            case "selftest" -> selfTest(sender, mode, args);
            default -> {
                say(sender, "/cc modes bloodnight start | stop", NamedTextColor.GOLD);
                say(sender, "/cc modes bloodnight status: how the night is going", NamedTextColor.GOLD);
                say(sender, "/cc debug bloodnight: everything about the night that runs, what the giant thinks and the grip it has on each player", NamedTextColor.GOLD);
                say(sender, "/cc modes bloodnight skip <" + String.join("|", names()) + ">: jump to that part", NamedTextColor.GOLD);
                say(sender, "/cc modes bloodnight attack <attack> [player]: the giant does that right now, from where it is", NamedTextColor.GOLD);
                say(sender, "/cc modes bloodnight show " + GIANT + " [animation]: look at the giant", NamedTextColor.GOLD);
                say(sender, "/cc modes bloodnight show <" + String.join("|", ScreenPreview.PARTS) + ">: look at a part of the screen", NamedTextColor.GOLD);
                say(sender, "/cc modes bloodnight reload: read its settings files again", NamedTextColor.GOLD);
                say(sender, "/cc modes bloodnight selftest [" + NightTest.QUICK + "|" + String.join("|", NightTest.PARTS)
                        + "]: play nights with fake players on an empty server and look for problems. " + FullNights.ODDS
                        + " says how many of those who know what to do get through with your settings", NamedTextColor.GOLD);
            }
        }
    }

    private void status(CommandSender sender, BloodNightMode mode) {
        if (!mode.isActive() || mode.world() == null) {
            say(sender, "Blood Night is not running.", NamedTextColor.GRAY);
            return;
        }
        String now = switch (mode.phase()) {
            case WARNING -> "The warning, it begins in " + NightTimes.clock(mode.warningLeft()) + ".";
            case STEALTH -> "It looks for the players. The chase begins in " + NightTimes.clock(mode.times().start(Phase.CHASE) - (long) mode.elapsed()) + ".";
            case SILENCE -> "The first song is over, the chase begins any moment.";
            case CHASE -> "The chase, " + NightTimes.clock(mode.times().length() - (long) mode.elapsed()) + " left.";
            case OVER -> "The night is over.";
        };
        List<Player> playing = mode.playing();
        say(sender, now + " " + mode.land().record().size() + " blocks have changed.", NamedTextColor.YELLOW);
        if (mode.giant() != null) say(sender, "The giant " + mode.giant().says() + ", and has " + String.format(Locale.ROOT, "%,.0f", mode.giant().health()) + " health.", NamedTextColor.YELLOW);
        if (mode.phase() == Phase.STEALTH) {
            Stealth stealth = mode.stealth();
            say(sender, "It " + stealth.stalker().says() + ". " + stealth.hearts().left() + " blood hearts still beat, " + stealth.eyes().places().size() + " eyes are open.", NamedTextColor.YELLOW);
        } else if (mode.phase() == Phase.CHASE) {
            Player prey = mode.mind().prey();
            say(sender, String.format(Locale.ROOT, "It runs %.1f blocks a second%s.", mode.giant().speed(), prey == null ? "" : " and is after " + prey.getName()), NamedTextColor.YELLOW);
            for (Player player : playing) {
                say(sender, player.getName() + " got away from it " + mode.mind().grip().level(player.getUniqueId()) + " times. It can teleport to them "
                        + (mode.mind().teleports().isReady(player) ? "right now." : "in " + NightTimes.clock(mode.mind().teleports().left(player)) + "."), NamedTextColor.GRAY);
            }
        }
        say(sender, playing.isEmpty() ? "Nobody is left." : playing.size() + " still in it: "
                + playing.stream().map(Player::getName).collect(Collectors.joining(", ")), NamedTextColor.YELLOW);
    }

    /** {@code /cc debug bloodnight}: everything there is to know about the night that runs. */
    public void debug(CommandSender sender) {
        if (!(plugin.getModeManager().getMode(BloodNightMode.NAME) instanceof BloodNightMode mode) || !mode.isActive() || mode.world() == null) {
            say(sender, "Blood Night is not running.", NamedTextColor.GRAY);
            return;
        }
        BloodReport.of(mode).forEach(line -> say(sender, line.text(), line.color()));
    }

    private void skip(CommandSender sender, BloodNightMode mode, String[] args) {
        int part = args.length < 2 ? -1 : names().indexOf(args[1].toLowerCase(Locale.ROOT));
        if (part < 0) {
            say(sender, "Skip to what? " + String.join(", ", names()), NamedTextColor.RED);
        } else if (!mode.isActive() || mode.world() == null) {
            say(sender, "Blood Night is not running.", NamedTextColor.RED);
        } else if (mode.phase().compareTo(PARTS.get(part)) >= 0) {
            say(sender, "It is past that already.", NamedTextColor.RED);
        } else {
            mode.skipTo(PARTS.get(part));
            say(sender, "Skipped to the " + names().get(part) + " phase.", NamedTextColor.GREEN);
        }
    }

    private void attack(CommandSender sender, BloodNightMode mode, String[] args) {
        AbstractAttack attack = args.length < 2 ? null : mode.getAttackRegistry().get(1, AttackType.BOSS, args[1].toLowerCase(Locale.ROOT));
        Player player = args.length < 3 ? sender instanceof Player self ? self : null : Bukkit.getPlayerExact(args[2]);
        if (attack == null) {
            say(sender, "Which attack? " + String.join(", ", attacks(mode)), NamedTextColor.RED);
        } else if (player == null) {
            say(sender, args.length < 3 ? "At whom? Say which player." : args[2] + " is not here.", NamedTextColor.RED);
        } else {
            String problem = mode.throwAt(player, attack.getId());
            if (problem != null) say(sender, problem + ".", NamedTextColor.RED);
            else say(sender, attack.getId() + " at " + player.getName() + ". " + attack.getConfig().getDesignType(), NamedTextColor.GREEN);
        }
    }

    private static List<String> attacks(BloodNightMode mode) {
        return mode.getAttackRegistry().getIds(1, AttackType.BOSS);
    }

    private void show(CommandSender sender, BloodNightMode mode, String[] args) {
        String part = args.length < 2 ? "" : args[1].toLowerCase(Locale.ROOT);
        if (!(sender instanceof Player player)) {
            say(sender, "Only players have a screen to show it on.", NamedTextColor.RED);
        } else if (part.equals(GIANT)) {
            String problem = GiantPreview.begin(mode, player, args.length < 3 ? null : args[2].toLowerCase(Locale.ROOT));
            if (problem != null) say(sender, problem, NamedTextColor.RED);
        } else if (!ScreenPreview.PARTS.contains(part)) {
            say(sender, "Show what? " + String.join(", ", SHOWS), NamedTextColor.RED);
        } else if (!ScreenPreview.begin(mode, player, part)) {
            say(sender, "The night is running, so that is what you see right now.", NamedTextColor.RED);
        }
    }

    private void selfTest(CommandSender sender, BloodNightMode mode, String[] args) {
        boolean quick = false;
        String part = null;
        for (int i = 1; i < args.length; i++) {
            String word = args[i].toLowerCase(Locale.ROOT);
            if (word.equals(NightTest.QUICK)) {
                quick = true;
            } else if (NightTest.PARTS.contains(word)) {
                part = word;
            } else {
                say(sender, "Which part? " + String.join(", ", NightTest.PARTS) + ", or nothing for all of them", NamedTextColor.RED);
                return;
            }
        }
        String problem = NightTest.begin(plugin, mode, part, quick, line -> say(sender, line, NamedTextColor.GRAY));
        if (problem != null) say(sender, problem, NamedTextColor.RED);
    }

    public List<String> complete(String[] args) {
        if (args.length == 3 && args[0].equalsIgnoreCase("show") && args[1].equalsIgnoreCase(GIANT)) return GiantPreview.names();
        // The server knows best who is here
        if (args.length == 3 && args[0].equalsIgnoreCase("attack")) return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        if (args.length != 2) return List.of();
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "skip" -> names();
            case "attack" -> plugin.getModeManager().getMode(BloodNightMode.NAME) instanceof BloodNightMode mode ? attacks(mode) : List.of();
            case "show" -> SHOWS;
            case "selftest" -> Stream.concat(NightTest.PARTS.stream(), Stream.of(NightTest.QUICK)).toList();
            default -> List.of();
        };
    }

    private static List<String> names() {
        return PARTS.stream().map(part -> part.name().toLowerCase(Locale.ROOT)).toList();
    }

    private static void say(CommandSender sender, String text, NamedTextColor color) {
        sender.sendMessage(Component.text(text, color));
    }
}
