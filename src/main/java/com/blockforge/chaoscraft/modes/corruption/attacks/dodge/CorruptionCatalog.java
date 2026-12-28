package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class CorruptionCatalog {
    private CorruptionCatalog() {}

    public static final List<DodgeSpec> ALL = all();

    private static List<DodgeSpec> all() {
        List<DodgeSpec> all = new ArrayList<>();
        all.addAll(CorruptionBlocks.LIST);
        all.addAll(CorruptionArena.LIST);
        all.addAll(CorruptionBosses.LIST);
        all.addAll(DodgeSpec.in(DodgeSpec.Category.DODGE,
                com.blockforge.chaoscraft.modes.corruption.attacks.reflex.CorruptionReflex.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.BLOCK_DISPLAY,
                com.blockforge.chaoscraft.modes.corruption.attacks.display.CorruptionDisplays.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.ENVIRONMENTAL,
                com.blockforge.chaoscraft.modes.corruption.attacks.scenery.CorruptionScenery.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.UNIQUE,
                com.blockforge.chaoscraft.modes.corruption.attacks.unique.CorruptionUnique.LIST));
        all.addAll(com.blockforge.chaoscraft.modes.corruption.attacks.classic.CorruptionClassics.LIST);
        return DodgeSpec.fenced(all, "z_fight", "open_port");
    }
}
