package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import org.bukkit.Location;

import java.util.List;

/** The white noise: together with the static during the warning, and when staff want that also the louder the closer it is. */
final class NoiseScenes {
    private static final String PART = "senses";

    private NoiseScenes() {}

    static List<Scene> all() {
        return List.of(new Static());
    }

    static final class Static extends Scene {
        /** So much further away than it can be heard from they are at first, in blocks, and for so long, in seconds. */
        private static final int FURTHER = 12, FAR = 3;
        private StandIn listener;

        Static() {
            super(PART, "The static can be heard when it cracks through during the warning, and when the giant is close if that is turned on", true);
        }

        @Override
        List<StandIn> cast() {
            on(BloodSetting.NOISE, BloodSetting.NOISE_FROM, BloodSetting.NOISE_CLOSE);
            off(BloodSetting.NOISE_NEAR);
            return List.of(listener = new StandIn("Listener", home));
        }

        /** So many blocks above the giant, wherever it has gone by now. */
        private Location over(double blocks) {
            return mode.giant().at().add(0, blocks, 0);
        }

        private boolean isOff(Text sound) {
            return mode.config().text(sound).isBlank();
        }

        @Override
        void write(Script script) {
            double from = BloodSetting.NOISE_FROM.field().fallback(), close = BloodSetting.NOISE_CLOSE.field().fallback();
            script.until(mode.config().ticks(BloodSetting.WARNING), "the static cannot be heard during the warning", () -> heard(listener, Text.NOISE_FLASH))
                    .until(SOON, "the noise goes on when the static is gone", () -> isOff(Text.NOISE_FLASH) || listener.stopped.contains(mode.config().text(Text.NOISE_FLASH)))
                    .expect("the noise is there without any static during the warning", () -> isOff(Text.NOISE) || !heard(listener, Text.NOISE));
            begin(script).during(SECOND, () -> listener.at(over(close)))
                    .expect("the noise can be heard when it is close, although that is turned off", () -> isOff(Text.NOISE) || !heard(listener, Text.NOISE))
                    .then(() -> {
                        listener.at(over(from + FURTHER));
                        mode.config().pretend(BloodSetting.NOISE_NEAR, 1);
                    })
                    .during(FAR * SECOND, () -> listener.at(over(from + FURTHER)))
                    .expect("the noise can be heard although it is far away", () -> isOff(Text.NOISE) || !heard(listener, Text.NOISE))
                    .until(SECOND, "the noise cannot be heard when it is close", () -> {
                        listener.at(over(close));
                        return heard(listener, Text.NOISE);
                    });
        }
    }
}