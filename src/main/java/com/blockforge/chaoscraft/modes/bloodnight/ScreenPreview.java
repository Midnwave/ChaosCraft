package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Shout;
import com.blockforge.chaoscraft.modes.bloodnight.NightScreen.Moment;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.List;

/** Shows staff a part of the screen, with or without a night. */
final class ScreenPreview extends BukkitRunnable {
    static final List<String> PARTS = List.of("stealth", "chase", "teleport", "found", "blinks", "lights");
    private static final int LENGTH = 200;
    /** What the clock begins at when there is no night: 2:31. */
    private static final int CLOCK = 151 * 20;
    private static final int BLINKS = 3, BLINK = 4, BETWEEN = 18;

    private final BloodNightMode mode;
    private final Player player;
    private final String part;
    /** There is a night, and with it the screen is there anyway. */
    private final boolean night;
    private int length = LENGTH;
    private int age;

    private ScreenPreview(BloodNightMode mode, Player player, String part) {
        this.mode = mode;
        this.player = player;
        this.part = part;
        this.night = mode.isActive();
    }

    /** @return whether there is anything to show that is not on their screen already */
    static boolean begin(BloodNightMode mode, Player player, String part) {
        if (mode.isActive() && (part.equals("stealth") || part.equals("chase"))) return false;
        if (!mode.isActive()) mode.hud().load();
        new ScreenPreview(mode, player, part).runTaskTimer(mode.plugin(), 0L, 1L);
        return true;
    }

    @Override
    public void run() {
        if (age >= length || !player.isOnline() || mode.isActive() != night) {
            cancel();
            if (mode.isActive()) return;
            mode.hud().keep(id -> !id.equals(player.getUniqueId()));
            mode.lights().goOn();
            return;
        }
        switch (part) {
            case "teleport" -> {
                if (age == 0) length = mode.hud().teleport(player) + 2 * BETWEEN;
            }
            case "found" -> {
                if (age > 0) break;
                mode.hud().burst(player, NightScreen.STRENGTHS, BETWEEN);
                mode.hud().shout(player, mode.config().shout(Shout.FOUND, player.getName()), BETWEEN);
                length = 2 * BETWEEN;
            }
            case "blinks" -> {
                if (age % BETWEEN == 0 && age < BLINKS * BETWEEN) mode.hud().blink(player, BLINK);
            }
            case "lights" -> {
                if (age % BETWEEN == 0) mode.lights().goOut(player, BLINK);
            }
            default -> {
                // Only to look at
            }
        }
        if (!night) {
            Phase phase = part.equals("stealth") ? Phase.STEALTH : Phase.CHASE;
            mode.hud().tick(player, new Moment(phase, CLOCK - age, false), mode.strength(phase), 1);
            mode.lights().tick();
        }
        age++;
    }
}
