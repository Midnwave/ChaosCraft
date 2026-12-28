package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class FreezingIceCatalog {
    private FreezingIceCatalog() {}

    /** Attacks that aim ahead of runners or keep them on a shorter leash: id, ticks ahead, share of the room. */
    private static final String SHARPENED = """
            brittle_toll        0 0.45
            cave_bats          14 1
            curling_collisions  0 0.75
            fire_and_ice        0 0.6
            frost_hearse       20 1
            frost_mirrors      36 1
            frozen_domino      28 0.75
            ice_fishing         0 0.85
            leaping_pike        0 0.85
            narwhal_lances     36 1
            pale_lantern_moth  28 1
            polar_vortex        0 0.75
            runaway_coat       36 1
            runaway_sled        8 1
            serpent_noose       8 1
            skidding_hound      0 0.85
            thin_ice            0 0.45
            tusker_charge       8 1
            """;

    public static final List<DodgeSpec> ALL = all();

    private static List<DodgeSpec> all() {
        List<DodgeSpec> all = new ArrayList<>();
        all.addAll(FreezingIceBlocks.LIST);
        all.addAll(FreezingIceArena.LIST);
        all.addAll(FreezingIceBosses.LIST);
        all.addAll(DodgeSpec.in(DodgeSpec.Category.DODGE,
                com.blockforge.chaoscraft.modes.freezingice.attacks.reflex.FreezingIceReflex.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.BLOCK_DISPLAY,
                com.blockforge.chaoscraft.modes.freezingice.attacks.display.FreezingIceDisplays.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.ENVIRONMENTAL,
                com.blockforge.chaoscraft.modes.freezingice.attacks.scenery.FreezingIceScenery.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.UNIQUE,
                com.blockforge.chaoscraft.modes.freezingice.attacks.unique.FreezingIceUnique.LIST));
        all.addAll(com.blockforge.chaoscraft.modes.freezingice.attacks.classic.FreezingIceClassics.LIST);
        // These stand on the ground, so they come up again ahead of a player who walks out.
        // Everything else rolls, floats, creeps or falls, and slides after them.
        List<DodgeSpec> chasing = DodgeSpec.cuttingOff(all,
                "antler_totem", "avalanche", "bluffing_snowman", "body_heat", "brittle_toll", "calving_glacier",
                "creeping_permafrost", "dead_lighthouse", "falling_cornice", "frost_arcs", "frost_bloom",
                "frost_drum", "frost_gifts", "frost_mirrors", "frozen_carousel", "frozen_clock", "frozen_fountain",
                "frozen_mourners", "frozen_music_box", "frozen_sleeper", "frozen_travellers", "glacier_balance",
                "glacier_jaws", "headsman_gallery", "heart_of_rime", "hot_spring", "howling_pass", "ice_fishing",
                "ice_pendulums", "ice_turnstile", "icicle_organ", "igloo_shuffle", "last_embers", "last_fire",
                "low_sun", "mirage_fires", "on_the_button", "rattling_shutters", "rime_nest", "roof_slide",
                "signal_fires", "snow_angel", "snow_house", "standing_stones", "stolen_summer", "thaw_order",
                "two_faced_idol", "wailing_graves", "warning_bells", "winter_chess", "winter_eye");
        return DodgeSpec.sharpened(chasing, SHARPENED);
    }
}
