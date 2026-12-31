package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.packs.OggSound;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The noise of the static: nothing from far away, and as loud as it gets right in front of it. */
class WhiteNoiseTest {
    private static final double FROM = BloodSetting.NOISE_FROM.field().fallback(), CLOSE = BloodSetting.NOISE_CLOSE.field().fallback();

    @Test
    void isTheLouderTheCloserItIs() {
        assertEquals(0, WhiteNoise.loud(1000, FROM, CLOSE));
        assertEquals(0, WhiteNoise.loud(FROM, FROM, CLOSE));
        assertEquals(1, WhiteNoise.loud(CLOSE, FROM, CLOSE));
        assertEquals(1, WhiteNoise.loud(0, FROM, CLOSE));
        double last = 0;
        for (double far = FROM - 1; far > CLOSE; far--) {
            double now = WhiteNoise.loud(far, FROM, CLOSE);
            assertTrue(now > last && now < 1, far + " blocks: " + now);
            last = now;
        }
        assertTrue(WhiteNoise.loud((FROM + CLOSE) / 2, FROM, CLOSE) < 0.3, "half way there it is still quiet");
    }

    /** The picture gets stronger with every block, as it did before that could be changed. */
    @Test
    void theStaticGrowsWithEveryBlock() {
        double from = BloodSetting.STATIC_FROM.field().fallback(), close = BloodSetting.STATIC_NEAR.field().fallback();
        for (double far = 0; far < 100; far += 0.5) assertEquals(Math.clamp((64 - far) / (64 - 8), 0, 1), WhiteNoise.near(far, from, close), 1e-9);
    }

    /** Staff can set the two distances to whatever they like, also the wrong way round. */
    @Test
    void distancesThatMakeNoSenseDoNoHarm() {
        for (double[] pair : new double[][]{{5, 32}, {10, 10}, {1, 0}, {1, 512}}) {
            for (double far = 0; far <= 600; far += 0.5) {
                double loud = WhiteNoise.loud(far, pair[0], pair[1]);
                assertTrue(loud >= 0 && loud <= 1, far + " blocks: " + loud);
                assertEquals(far <= pair[1] || far < pair[0], loud > 0, far + " blocks");
            }
        }
    }

    /** One after the other they are one noise: each of them is over when the next one has faded in, and no sooner. */
    @Test
    void theFilesAreALittleLongerThanASecond() throws IOException {
        for (String name : List.of(BloodPack.NOISE, BloodPack.NOISE_FLASH)) {
            try (InputStream in = getClass().getResourceAsStream("/bloodnight/sounds/" + name + ".ogg")) {
                assertNotNull(in, "there is no file for " + name);
                assertEquals(1.25, OggSound.of(in.readAllBytes()).seconds(), 0.01, name);
            }
        }
    }
}