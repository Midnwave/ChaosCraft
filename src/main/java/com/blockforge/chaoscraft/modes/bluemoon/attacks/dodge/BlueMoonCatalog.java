package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class BlueMoonCatalog {
    private BlueMoonCatalog() {}

    /** Attacks that aim ahead of runners or keep them on a shorter leash: id, ticks ahead, share of the room. */
    private static final String SHARPENED = """
            comet_noose     36 1
            crescent_return 28 1
            drowned_anchor  28 1
            frost_mill      14 1
            frost_stitches   8 1
            gravity_lens    28 1
            ice_fin          8 1
            liar_comets     20 1
            moon_billiards   8 1
            moon_magnet     20 1
            moon_rain       28 1
            moon_shears      8 1
            silver_mirror   28 1
            snow_owl        14 1
            star_bear       36 1
            starfuse        36 1
            your_own_moons  28 1
            yoyo_moon       28 1
            """;

    public static final List<DodgeSpec> ALL = all();

    private static List<DodgeSpec> all() {
        List<DodgeSpec> all = new ArrayList<>();
        all.addAll(BlueMoonBlocks.LIST);
        all.addAll(BlueMoonArena.LIST);
        all.addAll(BlueMoonBosses.LIST);
        all.addAll(DodgeSpec.in(DodgeSpec.Category.DODGE,
                com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex.BlueMoonReflex.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.BLOCK_DISPLAY,
                com.blockforge.chaoscraft.modes.bluemoon.attacks.display.BlueMoonDisplays.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.ENVIRONMENTAL,
                com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery.BlueMoonScenery.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.UNIQUE,
                com.blockforge.chaoscraft.modes.bluemoon.attacks.unique.BlueMoonUnique.LIST));
        all.addAll(com.blockforge.chaoscraft.modes.bluemoon.attacks.classic.BlueMoonClassics.LIST);
        // You are already running from the moon: nothing else comes after you
        return DodgeSpec.sharpened(DodgeSpec.stayingPut(all), SHARPENED);
    }
}
