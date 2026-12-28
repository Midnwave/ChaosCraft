package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class DevilsDreamCatalog {
    private DevilsDreamCatalog() {}

    /** Attacks that aim ahead of runners or keep them on a shorter leash: id, ticks ahead, share of the room. */
    private static final String SHARPENED = """
            blind_the_watchers  0 0.6
            furniture_storm     0 0.6
            last_nights_gallop  0 0.85
            let_them_fight      0 0.85
            off_your_chest      0 0.75
            porcelain_sisters  20 1
            return_to_sender    0 0.6
            sleepwalker        28 1
            strike_the_hours    0 0.85
            winding_key         0 0.85
            """;

    public static final List<DodgeSpec> ALL = all();

    private static List<DodgeSpec> all() {
        List<DodgeSpec> all = new ArrayList<>();
        all.addAll(DevilsDreamBlocks.LIST);
        all.addAll(DevilsDreamArena.LIST);
        all.addAll(DevilsDreamBosses.LIST);
        all.addAll(DodgeSpec.in(DodgeSpec.Category.DODGE,
                com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex.DevilsDreamReflex.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.BLOCK_DISPLAY,
                com.blockforge.chaoscraft.modes.devilsdream.attacks.display.DevilsDreamDisplays.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.ENVIRONMENTAL,
                com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery.DevilsDreamScenery.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.UNIQUE,
                com.blockforge.chaoscraft.modes.devilsdream.attacks.unique.DevilsDreamUnique.LIST));
        all.addAll(com.blockforge.chaoscraft.modes.devilsdream.attacks.classic.DevilsDreamClassics.LIST);
        // These stand on the ground, so they come up again ahead of a player who walks out.
        // Everything else rolls, floats, creeps or falls, and slides after them.
        List<DodgeSpec> chasing = DodgeSpec.cuttingOff(DodgeSpec.fenced(all, "endless_hallway"),
                "angry_hearth", "behind_the_tomb", "black_mirror", "breathing_room", "ceiling_press",
                "count_backwards", "counting_sheep", "crawling_wallpaper", "cut_strings", "damned_carousel",
                "devil_says", "devils_gambit", "devils_roulette", "devils_scales", "devils_swing", "domino_fall",
                "eyes_shut", "false_awakening", "flooded_bedroom", "funeral_train", "grandmother_steps",
                "grinning_cat", "jury_of_masks", "lamplighter", "looking_glass", "musical_thrones", "nightlight",
                "nightmare_hopscotch", "off_your_chest", "peekaboo", "phonograph", "pin_and_comb", "pop_goes_devil",
                "pretend_to_sleep", "ring_of_teeth", "ritual_of_wax", "sandman_glass", "sign_the_contract",
                "six_knocks", "snap_traps", "stage_fright", "strike_the_hours", "the_keyhole", "the_maw",
                "thirteenth_hour", "tightrope", "under_the_bed", "winding_key");
        return DodgeSpec.sharpened(chasing, SHARPENED);
    }
}
