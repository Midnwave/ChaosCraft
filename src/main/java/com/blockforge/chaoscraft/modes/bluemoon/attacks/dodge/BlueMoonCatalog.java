package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class BlueMoonCatalog {
    private BlueMoonCatalog() {}

    public static final List<DodgeSpec> ALL = all();

    private static List<DodgeSpec> all() {
        List<DodgeSpec> all = new ArrayList<>();
        all.addAll(BlueMoonBlocks.LIST);
        all.addAll(BlueMoonArena.LIST);
        all.addAll(BlueMoonBosses.LIST);
        all.addAll(DodgeSpec.in(DodgeSpec.Category.DODGE,
                com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex.BlueMoonReflex.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.BLOCK_DISPLAY,
                com.blockforge.chaoscraft.modes.bluemoon.attacks.display.BlueMoonDisplays.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.ENVIRONMENTAL,
                com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery.BlueMoonScenery.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.UNIQUE,
                com.blockforge.chaoscraft.modes.bluemoon.attacks.unique.BlueMoonUnique.LIST));
        all.addAll(com.blockforge.chaoscraft.modes.bluemoon.attacks.classic.BlueMoonClassics.LIST);
        // You are already running from the moon: nothing else comes after you
        return DodgeSpec.stayingPut(all);
    }
}
