package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import org.bukkit.Location;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;

import java.util.List;

/** One thing the self-test looks at. It has a night of its own, with fake players who each do something else. */
abstract class Scene {
    /** Ticks until something that was asked for has to be there. */
    static final int SOON = 60;
    static final int SECOND = 20;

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

    /** Looks after what has to be right all the time, every tick. */
    void watch() {}

    /** Is it too long for a quick look? */
    boolean isLong() {
        return false;
    }

    // ---- What many of them need ----

    /** Goes on to the first song. */
    final Script begin(Script script) {
        return script.then(() -> mode.skipTo(Phase.STEALTH))
                .until(SOON, "the first song did not begin after the warning", () -> mode.phase() == Phase.STEALTH);
    }

    /** Have they heard all of it? What staff have turned off cannot be missed. */
    final boolean heard(StandIn who, Text sound) {
        return Noise.of(mode.config().text(sound)).stream().allMatch(noise -> who.heard.contains(noise.sound()));
    }

    /** Shows it, and complains when the mode did not do with it what it should. */
    final <E extends Event & Cancellable> void expect(String what, boolean works, E event) {
        if (test.show(event).isCancelled() == works) test.problem(what + (works ? " does not work" : " works"));
    }
}
