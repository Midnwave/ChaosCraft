package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class TutorialCatalog {
    private TutorialCatalog() {}

    public static final List<DodgeSpec> ALL = all();

    private static List<DodgeSpec> all() {
        List<DodgeSpec> all = new ArrayList<>();
        all.addAll(TutorialBlocks.LIST);
        all.addAll(TutorialArena.LIST);
        all.addAll(TutorialBosses.LIST);
        all.addAll(DodgeSpec.in(DodgeSpec.Category.DODGE,
                com.blockforge.chaoscraft.modes.tutorial.attacks.reflex.TutorialReflex.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.BLOCK_DISPLAY,
                com.blockforge.chaoscraft.modes.tutorial.attacks.display.TutorialDisplays.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.ENVIRONMENTAL,
                com.blockforge.chaoscraft.modes.tutorial.attacks.scenery.TutorialScenery.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.UNIQUE,
                com.blockforge.chaoscraft.modes.tutorial.attacks.unique.TutorialUnique.LIST));
        all.addAll(com.blockforge.chaoscraft.modes.tutorial.attacks.classic.TutorialClassics.LIST);
        return DodgeSpec.fenced(all, "falling_schoolhouse", "rolling_shelves");
    }
}
