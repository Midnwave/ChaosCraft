package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class FreezingIceCatalog {
    private FreezingIceCatalog() {}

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
        // Only the puzzles keep players in: find the safe spot, or get through the gap
        return DodgeSpec.holding(all,
                "icicle_organ", "snowflake_press", "frost_gifts", "glacier_balance", "winter_chess",
                "white_paws", "two_faced_idol", "igloo_shuffle", "glacier_jaws", "snow_plough",
                "ghost_slalom", "standing_stones", "aurora_curtains", "white_stampede", "headsman_gallery",
                "frost_arcs", "creeping_permafrost", "sixfold", "rattling_shutters", "low_sun",
                "last_fire", "emperor_penguin", "floe_crossing");
    }
}
