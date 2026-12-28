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
        // These stand on the ground, so they come up again ahead of a player who walks out.
        // Everything else rolls, floats, creeps or falls, and slides after them.
        return DodgeSpec.cuttingOff(DodgeSpec.fenced(all, "z_fight", "open_port"),
                "anchor_overload", "autosave", "bit_flip", "blight_scarecrow", "blind_hands", "buffer_bounce",
                "captcha", "carrion_well", "checksum", "closing_ribs", "cooling_failure", "croaking_pond",
                "ctrl_alt_del", "defrag", "dependency_hell", "grave_hand", "hanging_oak", "head_crash", "hive_burn",
                "life_grid", "load_balancer", "logic_bomb", "meltdown", "memory_leak", "mirror_image", "overclock",
                "page_fold", "parity_error", "patch_cable", "physics_bug", "pingback", "quarantine", "random_seed",
                "ransomware", "recycle_bin", "rooted_maw", "rootkit", "rot_bloom", "rot_heart", "rot_mill",
                "segfault", "sensor_choir", "shriek_organ", "sinking_stones", "siphon_web", "sky_bait",
                "spore_mortar", "stack_smash", "strangler_roots", "target_selector", "thermal_throttle",
                "use_after_free", "voltage_band", "waking_graves", "ward_obelisk");
    }
}
