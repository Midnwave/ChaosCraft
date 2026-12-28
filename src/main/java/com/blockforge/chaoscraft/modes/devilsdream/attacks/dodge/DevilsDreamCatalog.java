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
        return DodgeSpec.fenced(all, "endless_hallway");
    }
}
