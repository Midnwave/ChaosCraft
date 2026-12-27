package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class FreezingIceCatalog {
    private FreezingIceCatalog() {}

    public static final List<DodgeSpec> ALL = all();

    private static List<DodgeSpec> all() {
        List<DodgeSpec> all = new ArrayList<>();
        all.addAll(FreezingIceBlocks.LIST);
        all.addAll(FreezingIceArena.LIST);
        all.addAll(FreezingIceBosses.LIST);
        return List.copyOf(all);
    }
}
