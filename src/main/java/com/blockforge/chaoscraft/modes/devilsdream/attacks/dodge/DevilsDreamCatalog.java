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
        return List.copyOf(all);
    }
}
