package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.dodge.ModelHost;
import org.bukkit.Location;
import org.bukkit.block.Block;

import java.util.List;

/**
 * How well the giant can be seen. The night is almost black, so in the dark it can just be made out, and its eyes from far
 * away. Where there is more light than that it is as light as everything else there.
 */
final class Glow {
    /** Its eyes are parts of their own. */
    private static final List<String> EYES = List.of("eye_r", "eye_l");
    /** It looks again how light it is there after so many ticks. */
    private static final int EVERY = 4;

    private final ModelHost model;
    private final int least, eyes;
    private int looks, lit = -1;
    private boolean glows;

    Glow(ModelHost model, BloodConfig config) {
        this.model = model;
        least = config.whole(BloodSetting.SEEN_IN_THE_DARK);
        eyes = config.whole(BloodSetting.EYES_GLOW);
    }

    /** One tick. @param at where it stands */
    void tick(Location at) {
        if (looks-- > 0) return;
        looks = EVERY;
        Block chest = at.clone().add(0, 1, 0).getBlock();
        int light = Math.max(least, chest.getLightFromBlocks()), sky = chest.getLightFromSky(), now = light << 4 | sky;
        if (now == lit) return;
        lit = now;
        glows = model.light(light, sky);
        for (String eye : EYES) glows &= model.light(eye, Math.max(light, eyes), sky);
    }

    /** Can both of its eyes be seen in the dark? */
    boolean glows() {
        return glows;
    }
}
