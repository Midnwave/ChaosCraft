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
        return List.copyOf(all);
    }
}
