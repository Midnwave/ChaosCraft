package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class FluffyCatalog {
    private FluffyCatalog() {}

    /** Attacks that aim ahead of runners or keep them on a shorter leash: id, ticks ahead, share of the room. */
    private static final String SHARPENED = """
            bottle_flip     28 1
            bunny_pinata    28 1
            cat_scratch     36 1
            claw_machine    36 1
            crayon_scribble 14 1
            cuckoo_clock     0 0.75
            domino_snake     0 0.75
            hiccup_chick    28 1
            hot_parcel      28 1
            lollipop_timber 36 1
            paper_planes    14 1
            rainbow_errand   0 0.85
            squeaky_floor    0 0.85
            teddy_swing     28 1
            wind_up_racer   28 1
            """;

    public static final List<DodgeSpec> ALL = all();

    private static List<DodgeSpec> all() {
        List<DodgeSpec> all = new ArrayList<>();
        all.addAll(FluffyBlocks.LIST);
        all.addAll(FluffyArena.LIST);
        all.addAll(FluffyBosses.LIST);
        all.addAll(DodgeSpec.in(DodgeSpec.Category.DODGE,
                com.blockforge.chaoscraft.modes.fluffy.attacks.reflex.FluffyReflex.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.BLOCK_DISPLAY,
                com.blockforge.chaoscraft.modes.fluffy.attacks.display.FluffyDisplays.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.ENVIRONMENTAL,
                com.blockforge.chaoscraft.modes.fluffy.attacks.scenery.FluffyScenery.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.UNIQUE,
                com.blockforge.chaoscraft.modes.fluffy.attacks.unique.FluffyUnique.LIST));
        all.addAll(com.blockforge.chaoscraft.modes.fluffy.attacks.classic.FluffyClassics.LIST);
        // These stand on the ground, so they come up again ahead of a player who walks out.
        // Everything else rolls, floats, creeps or falls, and slides after them.
        List<DodgeSpec> chasing = DodgeSpec.cuttingOff(DodgeSpec.fenced(all, "sakura_gale", "fizz_lift"),
                "axolotl_rescue", "ballerina_music_box", "birthday_turntable", "brolly_shower", "bunny_pinata",
                "candy_cannons", "candy_factory", "candy_glass", "choo_choo_cover", "count_backwards",
                "counting_sheep", "cuckoo_clock", "domino_snake", "fizzy_or_still", "fright_boxes",
                "glitter_cannon", "gum_shoes", "honey_flood", "jelly_quake", "lollipop_timber", "lucky_dice",
                "marsh_bounce", "marshmallow_squeeze", "marshmallow_toast", "mirror_mirror", "musical_cushions",
                "panda_sneeze", "paper_bag", "peekaboo", "pollen_run", "popup_book", "present_shuffle",
                "rainbow_errand", "ready_or_not", "say_cheese", "simon_squeaks", "snap_traps", "soap_rafts",
                "squeaky_floor", "teapot_party", "teddy_swing", "toy_piano", "trick_candles", "trickster_bunnies");
        return DodgeSpec.sharpened(chasing, SHARPENED);
    }
}
