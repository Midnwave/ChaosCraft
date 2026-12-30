package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import org.bukkit.Location;

import java.util.List;

/** One thing the self-test looks at. It has a night of its own, with fake players who each do something else. */
abstract class Scene {
    /** The part of the self-test it belongs to, which can also be run alone. */
    final String part;
    /** What it is about, for the report. */
    final String title;
    /** Many ticks of the night go into one of the server. */
    final boolean fast;

    protected NightTest test;
    protected BloodNightMode mode;

    Scene(String part, String title, boolean fast) {
        this.part = part;
        this.title = title;
        this.fast = fast;
    }

    /** Who is there when it begins. @param home the middle of the place, on the ground */
    abstract List<StandIn> cast(Location home);

    /** What happens. The night is not there yet when this is asked. */
    abstract void write(Script script);

    /** Is it too long for a quick look? */
    boolean isLong() {
        return false;
    }
}
