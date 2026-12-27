package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class FluffyCatalog {
    private FluffyCatalog() {}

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
        // Only the puzzles keep players in: find the safe spot, or get through the gap
        return DodgeSpec.holding(all,
                "present_shuffle", "simon_squeaks", "brolly_shower", "musical_cushions", "chatter_teeth",
                "donut_drop", "popup_book", "marshmallow_squeeze", "soap_rafts", "toy_piano",
                "inchworm_gate", "sakura_gale", "lucky_dice", "mirror_mirror", "marsh_bounce",
                "blanket_fort", "fox_trail", "fizz_lift");
    }
}
