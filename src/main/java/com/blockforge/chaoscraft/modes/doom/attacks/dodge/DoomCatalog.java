package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class DoomCatalog {
    private DoomCatalog() {}

    /** Attacks that aim ahead of runners or keep them on a shorter leash: id, ticks ahead, share of the room. */
    private static final String SHARPENED = """
            abyss_hand       14 1
            bouncing_cinders 14 1
            caldera_pulse     0 0.85
            cinder_moths      0 0.85
            cursed_wyrm      20 1
            dam_keystone      0 0.85
            four_horsemen     0 0.85
            headsmans_axe    20 1
            heat_seeker       8 1
            magma_raptor      8 1
            phantom_flock    28 1
            quench_volley     0 0.85
            return_to_sender 36 1
            ripsaw_run       14 1
            short_fuses       0 0.6
            walking_mountain  0 0.85
            """;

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
        // These stand on the ground, so they come up again ahead of a player who walks out.
        // Everything else rolls, floats, creeps or falls, and slides after them.
        List<DodgeSpec> chasing = DodgeSpec.cuttingOff(DodgeSpec.fenced(all, "geyser_wall", "hells_loom", "toll_arches"),
                "behemoth_turret", "bellows_leap", "blast_doors", "branding_wheel", "brimstone_downpour",
                "caldera_pulse", "cinder_lighthouse", "cooling_tower", "crossfire_guns", "crusher_ceiling",
                "dam_keystone", "dead_mans_keys", "death_radar", "devils_cups", "doomsday_bell", "doomsday_clock",
                "doomsmith_anvil", "eye_of_the_blast", "firing_line", "floodgates", "foundry_memory",
                "furnace_eyes", "gargoyle_vigil", "grave_tally", "hell_organ", "hellhound_traps", "hells_metronome",
                "hottest_first", "iron_jaws", "meltdown_core", "mirage_wells", "one_grate_each", "portcullis_run",
                "powder_keg_chain", "pressure_boiler", "quench_the_vents", "quench_volley", "reaper_gauntlet",
                "scales_of_ash", "seesaw_pump", "signal_pyres", "stay_wet", "storm_conductors", "tectonic_shift",
                "thermal_stars", "toppling_spire", "tripline_ballista", "two_faced_idol", "water_towers",
                "wreckers_swing");
        return DodgeSpec.sharpened(chasing, SHARPENED);
    }
}
