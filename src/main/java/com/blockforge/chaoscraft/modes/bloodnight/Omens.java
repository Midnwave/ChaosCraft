package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * What happens before the night begins: the static cracks through more and more often, each time the lights go out with it,
 * and once something screams far away.
 */
final class Omens {
    /** Ticks between two cracks, at the start and at the end, and how long one lasts. */
    private static final int SELDOM = 70, OFTEN = 12, SHORT = 3, LONG = 12;
    /** How long the lights stay out. */
    private static final int DARK = 3;
    /** How far the warning is when it screams, how many blocks away that seems to be, and how it sounds from there. */
    private static final double SCREAMS_AT = 0.7, AWAY = 60;
    private static final float LOUD = 6, LOW = 0.7f;

    private final BloodNightMode mode;
    private final Random random = new Random();
    /** When the next one comes for each player, in ticks. */
    private final Map<UUID, Integer> next = new HashMap<>();
    private boolean screamed;

    Omens(BloodNightMode mode) {
        this.mode = mode;
    }

    void begin() {
        next.clear();
        screamed = false;
    }

    /** @param share how much of the warning is over, 0 to 1 */
    void tick(double share) {
        for (Player player : mode.players()) {
            int left = next.merge(player.getUniqueId(), -1, Integer::sum);
            if (left > 0) continue;
            next.put(player.getUniqueId(), pause(share));
            // The very first time it is only about when the next one comes
            if (left < 0) continue;
            int strength = 1 + (int) (share * 2.99), ticks = SHORT + random.nextInt(1 + (int) (share * (LONG - SHORT)));
            mode.hud().burst(player, strength, ticks);
            mode.whiteNoise().crack(player, strength, ticks);
            if (mode.config().on(BloodSetting.LIGHTS) && !mode.plugin().getFlashing().isOff(player)) mode.lights().goOut(player, DARK);
        }
        if (screamed || share < SCREAMS_AT) return;
        screamed = true;
        // Everyone hears it from the same direction
        double angle = random.nextDouble() * 2 * Math.PI;
        String scream = mode.config().text(Text.FAR_SCREAM);
        if (scream.isBlank()) return;
        for (Player player : mode.players()) {
            Location from = player.getLocation().add(Math.cos(angle) * AWAY, 0, Math.sin(angle) * AWAY);
            player.playSound(from, scream, SoundCategory.MASTER, LOUD, LOW);
        }
    }

    private int pause(double share) {
        int most = (int) (SELDOM + (OFTEN - SELDOM) * share);
        return most / 2 + random.nextInt(most / 2 + 1);
    }
}
