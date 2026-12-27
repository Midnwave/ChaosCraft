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
        return List.copyOf(all);
    }
}
