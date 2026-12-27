package com.blockforge.chaoscraft.api.rig;

import com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge.BlueMoonCatalog;
import com.blockforge.chaoscraft.modes.chain.attacks.dodge.DodgeCatalog;
import com.blockforge.chaoscraft.modes.corruption.attacks.dodge.CorruptionCatalog;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge.DevilsDreamCatalog;
import com.blockforge.chaoscraft.modes.doom.attacks.dodge.DoomCatalog;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyCatalog;
import com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FreezingIceCatalog;
import com.blockforge.chaoscraft.modes.tutorial.attacks.dodge.TutorialCatalog;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every mode's attacks, for the tests that hold them all to the same promises. */
public final class Catalogs {
    private Catalogs() {
    }

    public static Map<String, List<DodgeSpec>> all() {
        Map<String, List<DodgeSpec>> all = new LinkedHashMap<>();
        all.put("chain", DodgeCatalog.ALL);
        all.put("bluemoon", BlueMoonCatalog.ALL);
        all.put("corruption", CorruptionCatalog.ALL);
        all.put("devilsdream", DevilsDreamCatalog.ALL);
        all.put("doom", DoomCatalog.ALL);
        all.put("fluffy", FluffyCatalog.ALL);
        all.put("freezingice", FreezingIceCatalog.ALL);
        all.put("tutorial", TutorialCatalog.ALL);
        return all;
    }
}