package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class DevilsDreamCatalog {
    private DevilsDreamCatalog() {}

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
        return DodgeSpec.cuttingOff(DodgeSpec.fenced(all, "endless_hallway"),
                "angry_hearth", "behind_the_tomb", "black_mirror", "breathing_room", "ceiling_press",
                "count_backwards", "counting_sheep", "crawling_wallpaper", "cut_strings", "damned_carousel",
                "devil_says", "devils_gambit", "devils_roulette", "devils_scales", "devils_swing", "domino_fall",
                "eyes_shut", "false_awakening", "flooded_bedroom", "funeral_train", "grandmother_steps",
                "grinning_cat", "jury_of_masks", "lamplighter", "looking_glass", "musical_thrones", "nightlight",
                "nightmare_hopscotch", "off_your_chest", "peekaboo", "phonograph", "pin_and_comb", "pop_goes_devil",
                "pretend_to_sleep", "ring_of_teeth", "ritual_of_wax", "sandman_glass", "sign_the_contract",
                "six_knocks", "snap_traps", "stage_fright", "strike_the_hours", "the_keyhole", "the_maw",
                "thirteenth_hour", "tightrope", "under_the_bed", "winding_key");
    }
}
