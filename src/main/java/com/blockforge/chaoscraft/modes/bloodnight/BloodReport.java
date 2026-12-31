package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.Attention.Clue;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMind.Thoughts;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

/** Everything there is to know about the night that runs, line by line, for staff: what the giant does and why, and how it is going for each player. */
final class BloodReport {
    /** One line of it. */
    record Line(String text, NamedTextColor color) {}

    private static final NamedTextColor NIGHT = NamedTextColor.RED, GIANT = NamedTextColor.YELLOW, MIND = NamedTextColor.GOLD, PLAYER = NamedTextColor.GRAY;

    private final BloodNightMode mode;
    private final BloodConfig config;
    private final List<Line> lines = new ArrayList<>();

    private BloodReport(BloodNightMode mode) {
        this.mode = mode;
        this.config = mode.config();
    }

    /** How it is right now. Only while a night runs. */
    static List<Line> of(BloodNightMode mode) {
        BloodReport report = new BloodReport(mode);
        report.night();
        if (mode.giant() != null) {
            report.giant();
            if (mode.phase() == Phase.STEALTH) report.searches();
            if (mode.phase() == Phase.CHASE) report.hunts();
        }
        report.players();
        return report.lines;
    }

    /** Only what the giant does and thinks, all in one line. */
    static String brief(BloodNightMode mode) {
        return of(mode).stream().filter(line -> line.color == GIANT || line.color == MIND).map(Line::text).collect(Collectors.joining(" "));
    }

    private void say(NamedTextColor color, String text, Object... values) {
        lines.add(new Line(String.format(Locale.ROOT, text, values), color));
    }

    private static String seconds(double ticks) {
        return String.format(Locale.ROOT, "%.1f s", Math.max(0, ticks) / 20);
    }

    private static String times(int many) {
        return many == 1 ? "once" : many + " times";
    }

    // ---- The night ----

    private void night() {
        String now = switch (mode.phase()) {
            case WARNING -> "the warning. The first song begins in " + NightTimes.clock(mode.warningLeft());
            case STEALTH -> "it looks for the players. The chase begins in " + NightTimes.clock(mode.times().start(Phase.CHASE) - (long) mode.elapsed());
            case SILENCE -> "silence. The chase begins any moment";
            case CHASE -> "the chase. " + NightTimes.clock(mode.times().length() - (long) mode.elapsed()) + " left";
            case OVER -> "it is over";
        };
        say(NIGHT, "Blood Night: %s. %d blocks have changed.", now, mode.land().record().size());
    }

    // ---- The giant ----

    private void giant() {
        Giant giant = mode.giant();
        say(GIANT, "The giant %s. Size %.2f, %,.0f of %,.0f health.", giant.says(), giant.size(), giant.health(), config.number(BloodSetting.GIANT_HEALTH));
        if (mode.phase() != Phase.CHASE) return;
        Thoughts thoughts = mode.mind().thoughts();
        say(GIANT, "It runs %.1f blocks a second, usually %.1f. Blood hearts that were left: %s, and that makes it %.0f%% faster. Dead so far: %s, and that makes it tear things down %.0f%% faster.",
                giant.speed(), config.number(BloodSetting.RUNS), mode.mind().teleports().hearts(), 100 * (thoughts.hearty() - 1), thoughts.kills(), 100 * (mode.mind().strength() - 1));
    }

    /** What goes on in its head while it does not know where anybody is. */
    private void searches() {
        Stealth stealth = mode.stealth();
        say(MIND, "Its AI: it %s.%s", stealth.stalker().says(), stealth.stalker().lets() ? " It has just hit them and lets them run." : "");
        Attention.Rules rules = stealth.attention().rules();
        say(MIND, "It has a look when it is %.0f%% sure about something, hurries at %.0f%%, and comes for somebody at %.0f%%. Its senses reach %.1f times as far as at the start.",
                100 * rules.looks(), 100 * rules.hurries(), 100 * rules.comes(), stealth.senses().sharp());
        say(MIND, "%d blood hearts still beat, %d red eyes are open.", stealth.hearts().left(), stealth.eyes().places().size());
    }

    /** What goes on in its head when it does. */
    private void hunts() {
        GiantMind mind = mode.mind();
        Thoughts thoughts = mind.thoughts();
        Player prey = mind.prey();
        if (prey == null) say(MIND, "Its AI: it is after nobody right now.");
        else say(MIND, "Its AI: it has been after %s for %s, because %s. They are %.0f blocks away and it %s them.", prey.getName(), seconds(thoughts.since()), why(thoughts),
                mode.giant().distance(prey.getLocation()), thoughts.sees() ? "sees" : "does not see");
        say(MIND, "Right now it %s.", now(thoughts));
        if (prey != null) {
            say(MIND, "It has missed them %s in a row, has not got any closer for %s and is stuck for %s. After %d misses it teleports or falls back, after %s of the others it teleports.",
                    times(thoughts.vain()), seconds(thoughts.waits()), seconds(thoughts.held()), config.whole(BloodSetting.IN_VAIN), seconds(config.ticks(BloodSetting.TELEPORT_NO_WAY)));
        }
        say(MIND, "How much it hurries: %.1f. From 1 on nobody gets a moment to breathe, and from %.1f on it runs right through everybody.%s", mind.hurry(), config.number(BloodSetting.CROWD_FROM),
                mind.isRampant() || thoughts.single() ? " So far " + mind.rampaged() + "." : "");
    }

    private String why(Thoughts thoughts) {
        if (mode.mind().isRampant()) return "it runs through everybody and they were the next";
        if (thoughts.single()) return "it cannot get them when it only runs through everybody";
        if (thoughts.lonely()) return "they had been left alone for too long";
        return mode.playing().size() == 1 ? "nobody else is left" : "they were the easiest to get to";
    }

    private String now(Thoughts thoughts) {
        GiantMind mind = mode.mind();
        Teleports teleports = mind.teleports();
        if (teleports.isOnItsWay()) return "teleports to " + teleports.to().getName() + " and is there in " + seconds(teleports.arrives());
        if (mind.lets() > 0) return "stands there and lets everybody run for " + seconds(mind.lets());
        GiantAttack attack = mode.strikes().doing();
        if (attack != null) return "is in the middle of an attack: " + attack.getId();
        if (mode.strikes().isResting()) return "catches its breath";
        if (thoughts.falls() > 0) return "only stays behind them for another " + seconds(thoughts.falls());
        if (mind.prey() == null) return "waits";
        if (mode.strikes().follows() > 0) return "only stays right behind them for another " + seconds(mode.strikes().follows()) + ", unless they stop";
        return mind.pursuit().isStraight() ? "runs right at them" : "goes to them the quickest way there is";
    }

    // ---- Everybody else ----

    private void players() {
        List<Player> playing = mode.playing();
        say(NIGHT, playing.isEmpty() ? "Nobody is left." : "%d of %d players are still in it:", playing.size(), mode.company());
        for (Player player : playing) {
            List<String> about = new ArrayList<>(List.of(health(player)));
            if (mode.giant() != null) {
                if (mode.phase() == Phase.STEALTH) hides(player, about);
                if (mode.phase() == Phase.CHASE) flees(player, about);
                about.add(String.format(Locale.ROOT, "%.0f blocks away", mode.giant().distance(player.getLocation())));
                int hits = mode.strikes().hits(player);
                about.add(hits == 0 ? "never hit" : "hit " + times(hits));
                if (mode.strikes().isSpared(player)) about.add("nothing hits them for " + seconds(mode.strikes().sparedFor(player)));
            }
            if (mode.isSafe(player)) about.add("safe for now");
            say(PLAYER, "%s", player.getName() + ": " + String.join(", ", about));
        }
        String watching = mode.players().stream().filter(player -> !playing.contains(player)).map(Player::getName).collect(Collectors.joining(", "));
        if (!watching.isEmpty()) say(PLAYER, "Only watching: %s", watching);
    }

    private static String health(Player player) {
        AttributeInstance most = player.getAttribute(Attribute.MAX_HEALTH);
        return String.format(Locale.ROOT, "%,.0f of %,.0f health", player.getHealth(), most == null ? player.getHealth() : most.getValue());
    }

    private void hides(Player player, List<String> about) {
        Stealth stealth = mode.stealth();
        UUID id = player.getUniqueId();
        Clue clue = stealth.attention().about(id);
        about.add(clue == null ? "it knows nothing about them" : String.format(Locale.ROOT, "%.0f%% sure because it %s", 100 * clue.sure, clue.why.says));
        about.add("in one place for " + seconds(stealth.spots().worn(id)) + " (veins at " + seconds(config.ticks(BloodSetting.SPOT_VEINS)) + ", it comes at " + seconds(config.ticks(BloodSetting.SPOT_COMES)) + ")");
        Hider hider = stealth.hider(id);
        if (hider != null) about.add(hider.hidden ? "hidden" : hider.under ? "in a cave" : hider.roofed ? "under a roof" : "in the open");
        about.add(stealth.hearts().hasHelped(id) ? "has helped with a heart" : "has not helped with a heart, so it remembers them when the chase begins");
    }

    private void flees(Player player, List<String> about) {
        GiantMind mind = mode.mind();
        UUID id = player.getUniqueId();
        about.add("grip " + mind.grip().level(id) + " of " + config.whole(BloodSetting.GRIP_MOST));
        int left = mind.teleports().left(player);
        about.add(config.on(BloodSetting.TELEPORTS) ? left == 0 ? "it can teleport to them" : "it can teleport to them in " + seconds(left) : "teleports are off");
        about.add("static " + mode.strength(player));
        if (player != mind.prey()) about.add("alone for " + seconds(mind.alone(id)));
        if (mind.isBelow(player)) about.add("under the ground");
        if (mind.hands().isUnder(player)) about.add("one of its hands is under them");
    }
}
