package com.blockforge.chaoscraft.services.badges;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** {@code /badges [player]} for everyone, {@code /cc badge give|take|list} for staff. */
public final class BadgeCommand implements TabExecutor {

    private static final List<String> STAFF = List.of("give", "take", "list");

    private final BadgeService badges;
    private final BadgeMenu menu;

    public BadgeCommand(BadgeService badges, BadgeMenu menu) {
        this.badges = badges;
        this.menu = menu;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
                             @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            say(sender, "Only players can open the menu. Try /cc badge list <player>.", NamedTextColor.RED);
            return true;
        }
        if (args.length == 0) {
            menu.open(player, player);
            return true;
        }
        UUID owner = badges.find(args[0]);
        if (owner == null) say(sender, args[0] + " has never been here.", NamedTextColor.RED);
        else menu.open(player, Bukkit.getOfflinePlayer(owner));
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
                                      @NotNull String[] args) {
        return args.length == 1 ? null : List.of(); // null: the players who are on
    }

    /** {@code args} is what follows /cc badge. The caller has checked that the sender is staff. */
    public void staff(CommandSender sender, String[] args) {
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (action.equals("list") && args.length <= 2) {
            list(sender, args.length == 2 ? args[1] : null);
            return;
        }
        if (!action.equals("give") && !action.equals("take") || args.length != 3) {
            say(sender, "/cc badge give <player> <badge>, /cc badge take <player> <badge>, /cc badge list [player]",
                    NamedTextColor.YELLOW);
            return;
        }
        UUID player = badges.find(args[1]);
        Badge badge = badges.store().get(args[2].toLowerCase(Locale.ROOT));
        if (player == null) {
            say(sender, args[1] + " has never been here.", NamedTextColor.RED);
        } else if (badge == null) {
            say(sender, "There is no badge called " + args[2] + ". /cc badge list shows them.", NamedTextColor.RED);
        } else if (action.equals("give")) {
            boolean given = badges.give(player, badge, sender.getName());
            say(sender, given ? "Gave " + args[1] + " the badge " + badge.name()
                    + (Bukkit.getPlayer(player) == null ? ". They will hear about it when they join." : ".")
                    : args[1] + " already has the badge " + badge.name() + ".",
                    given ? NamedTextColor.GREEN : NamedTextColor.YELLOW);
        } else {
            boolean taken = badges.take(player, badge);
            say(sender, taken ? "Took the badge " + badge.name() + " from " + args[1] + "."
                    : args[1] + " does not have the badge " + badge.name() + ".",
                    taken ? NamedTextColor.GREEN : NamedTextColor.YELLOW);
        }
    }

    private void list(CommandSender sender, String name) {
        UUID player = name == null ? null : badges.find(name);
        if (name != null && player == null) {
            say(sender, name + " has never been here.", NamedTextColor.RED);
            return;
        }
        var owned = player == null ? badges.store().all() : badges.badges(player).keySet();
        say(sender, player == null ? owned.size() + " badges:" : name + " has " + owned.size() + " badges.",
                NamedTextColor.GOLD);
        Instant now = Instant.now();
        for (Badge badge : owned) {
            String timing = badge.timing(now);
            sender.sendMessage(Component.text(" " + badge.id() + " ", NamedTextColor.GRAY).append(badges.name(badge))
                    .append(Component.text(timing.isEmpty() ? "" : " (" + timing + ")", NamedTextColor.DARK_GRAY)));
        }
    }

    /** {@code args} is what follows /cc badge. */
    public List<String> staffTab(String[] args) {
        return switch (args.length) {
            case 1 -> starting(STAFF, args[0]);
            case 2 -> null; // the players who are on
            case 3 -> args[0].equalsIgnoreCase("list") ? List.of()
                    : starting(badges.store().all().stream().map(Badge::id).toList(), args[2]);
            default -> List.of();
        };
    }

    private static List<String> starting(List<String> all, String typed) {
        return all.stream().filter(one -> one.startsWith(typed.toLowerCase(Locale.ROOT))).toList();
    }

    private static void say(CommandSender sender, String text, NamedTextColor color) {
        sender.sendMessage(Component.text(text, color));
    }
}
