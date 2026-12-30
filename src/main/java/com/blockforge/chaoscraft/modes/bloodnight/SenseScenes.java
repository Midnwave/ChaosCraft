package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import org.bukkit.Location;

import java.util.List;
import java.util.Locale;

/** The first song: it does not know where anybody is. */
final class SenseScenes {
    private static final String PART = "senses";

    private SenseScenes() {}

    static List<Scene> all() {
        return List.of(new Stroll());
    }

    /** It walks around, stops to listen and screams every now and then. */
    static final class Stroll extends Scene {
        private static final int WATCHED = 60 * SECOND;
        /** Blocks it gets on in that time at least. */
        private static final int LEAST = 20;
        private StandIn listens;
        private Location last;
        private double walked;

        Stroll() {
            super(PART, "It walks around and looks for players", true);
        }

        @Override
        List<StandIn> cast(Location home) {
            return List.of(listens = new StandIn("Listener", home));
        }

        @Override
        void write(Script script) {
            begin(script).until(10 * SECOND, "it does not come out of the ground", () -> !mode.giant().isActing())
                    .during(WATCHED, () -> {
                        if (mode.giant() == null) return;
                        Location at = mode.giant().at();
                        if (last != null) walked += at.distance(last);
                        last = at;
                    })
                    .until(0, () -> String.format(Locale.ROOT, "it only got on by %.0f blocks in a minute", walked), () -> walked >= LEAST)
                    .expect("its scream cannot be heard", () -> heard(listens, Text.NATURAL_SCREAM))
                    .then(() -> test.note(String.format(Locale.ROOT, "it walked %.0f blocks in a minute and pushed %d out of its way", walked, mode.land().record().size())));
        }
    }
}
