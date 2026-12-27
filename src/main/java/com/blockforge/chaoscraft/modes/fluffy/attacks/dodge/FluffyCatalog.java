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
        return List.copyOf(all);
    }
}
