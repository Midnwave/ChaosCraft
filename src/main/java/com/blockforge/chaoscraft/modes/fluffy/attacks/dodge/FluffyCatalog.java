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
        return DodgeSpec.fenced(all, "sakura_gale", "fizz_lift");
    }
}
