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
        // Only the puzzles keep players in: find the safe spot, or get through the gap
        return DodgeSpec.holding(all,
                "musical_thrones", "the_maw", "black_mirror", "devils_gambit", "teeth_rain",
                "devils_roulette", "devils_coin", "pin_and_comb", "one_flash", "endless_hallway",
                "ring_of_teeth", "dream_catcher", "bedtime_story", "funeral_train", "sign_the_contract",
                "one_blanket", "nightmare_hopscotch", "sleepwalk_backwards", "go_back", "flooded_bedroom",
                "crawling_wallpaper");
    }
}
