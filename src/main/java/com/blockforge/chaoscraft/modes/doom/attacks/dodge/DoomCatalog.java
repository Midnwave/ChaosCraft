package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class DoomCatalog {
    private DoomCatalog() {}

    public static final List<DodgeSpec> ALL = all();

    private static List<DodgeSpec> all() {
        List<DodgeSpec> all = new ArrayList<>();
        all.addAll(DoomBlocks.LIST);
        all.addAll(DoomArena.LIST);
        all.addAll(DoomBosses.LIST);
        return List.copyOf(all);
    }
}
