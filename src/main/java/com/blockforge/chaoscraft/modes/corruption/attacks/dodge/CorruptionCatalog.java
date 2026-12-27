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
        // Only the puzzles keep players in: find the safe spot, or get through the gap
        return DodgeSpec.holding(all,
                "null_pointer", "z_fight", "mirror_image", "screen_burn", "anchor_overload",
                "logic_gate", "life_grid", "random_seed", "sinking_stones", "sagging_sky",
                "buffer_bounce", "merge_conflict", "open_port", "physics_bug", "bit_flip",
                "hard_reboot", "load_balancer", "captcha", "defrag", "ctrl_alt_del",
                "shriek_organ", "rogue_command", "rot_bloom", "overwrite");
    }
}
