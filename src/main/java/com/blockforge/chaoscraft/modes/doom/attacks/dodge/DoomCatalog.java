package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class DoomCatalog {
    private DoomCatalog() {}

    public static final List<DodgeSpec> ALL = all();

    private static List<DodgeSpec> all() {
        List<DodgeSpec> all = new ArrayList<>();
        all.addAll(DoomBlocks.LIST);
        all.addAll(DoomArena.LIST);
        all.addAll(DoomBosses.LIST);
        all.addAll(DodgeSpec.in(DodgeSpec.Category.DODGE,
                com.blockforge.chaoscraft.modes.doom.attacks.reflex.DoomReflex.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.BLOCK_DISPLAY,
                com.blockforge.chaoscraft.modes.doom.attacks.display.DoomDisplays.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.ENVIRONMENTAL,
                com.blockforge.chaoscraft.modes.doom.attacks.scenery.DoomScenery.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.UNIQUE,
                com.blockforge.chaoscraft.modes.doom.attacks.unique.DoomUnique.LIST));
        all.addAll(com.blockforge.chaoscraft.modes.doom.attacks.classic.DoomClassics.LIST);
        // Only the puzzles keep players in: find the safe spot, or get through the gap
        return DodgeSpec.holding(all,
                "blast_doors", "carpet_bomber", "ground_zero", "geyser_wall", "portcullis_run",
                "hells_loom", "crusher_ceiling", "furnace_eyes", "scales_of_ash", "hells_metronome",
                "caldera_pulse", "tectonic_shift", "one_grate_each", "hell_organ", "branding_press",
                "branding_wheel", "toll_arches", "cooling_tower", "brimstone_downpour", "comet_ward",
                "pumice_stones", "bellows_leap");
    }
}
