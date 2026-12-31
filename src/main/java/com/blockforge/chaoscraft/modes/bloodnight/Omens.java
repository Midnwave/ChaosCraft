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
    /** Ticks between two cracks, at the start and at the end. */
    private static final int SELDOM = 70, OFTEN = 12;
    /** How long the lights stay out. */
    private static final int DARK = 3;
    /** How far the warning is when it screams. */
    private static final double SCREAMS_AT = 0.7;
    /** Nothing is further away than this, next to how far it can be heard at all. */
    private static final double CLOSE = 0.02;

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
            int strength = 1 + (int) (share * 2.99), ticks = lasts(mode.config().whole(BloodSetting.FLASH_LEAST), mode.config().whole(BloodSetting.FLASH_MOST), share, random);
            mode.hud().burst(player, strength, ticks);
            mode.whiteNoise().crack(player, strength, ticks);
            if (mode.config().on(BloodSetting.LIGHTS) && !mode.plugin().getFlashing().isOff(player)) mode.lights().goOut(player, DARK);
        }
        if (screamed || share < SCREAMS_AT) return;
        screamed = true;
        // Everyone hears it from the same direction
        double angle = random.nextDouble() * 2 * Math.PI;
        String scream = mode.config().text(Text.FAR_SCREAM);
        double away = mode.config().number(BloodSetting.FAR_SCREAM_BLOCKS), loud = mode.config().number(BloodSetting.FAR_SCREAM_LOUD);
        if (scream.isBlank() || loud <= 0) return;
        for (Player player : mode.players()) {
            Location from = player.getLocation().add(Math.cos(angle) * away, 0, Math.sin(angle) * away);
            player.playSound(from, scream, SoundCategory.MASTER, volume(away, loud), (float) mode.config().number(BloodSetting.FAR_SCREAM_PITCH));
        }
    }

    /** How many ticks one crack lasts: more and more, the closer the end of the warning is. */
    static int lasts(int least, int most, double share, Random random) {
        return least + random.nextInt(1 + (int) (share * Math.max(0, most - least)));
    }

    /** What the game has to be told so that something so many blocks away is as loud as that, from 0 to 1. Up to a volume of 1 a sound reaches 16 blocks, and with more it reaches further. */
    static float volume(double away, double loud) {
        double far = away / Noise.REACH / Math.max(CLOSE, 1 - loud);
        return (float) (far >= 1 ? far : loud / (1 - away / Noise.REACH));
    }

    private int pause(double share) {
        int most = (int) (SELDOM + (OFTEN - SELDOM) * share);
        return most / 2 + random.nextInt(most / 2 + 1);
    }
}
