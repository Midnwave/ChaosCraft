package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.Spots.Rules;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Staying in one place, with the settings as they are at first: veins after 20 seconds, and after 32 it comes. */
class SpotsTest {
    private static final UUID ONE = new UUID(0, 1), TWO = new UUID(0, 2);
    private static final int EVERY = Senses.EVERY;

    private final Spots spots = new Spots();
    private final Rules rules = usual();

    private static Rules usual() {
        YamlConfiguration yaml = new YamlConfiguration();
        BloodConfig.complete(yaml);
        return new Rules(ticks(yaml, BloodSetting.SPOT_VEINS), ticks(yaml, BloodSetting.SPOT_COMES), BloodSetting.SPOT_AROUND.read(yaml),
                ticks(yaml, BloodSetting.ROOF_SECONDS), BloodSetting.ROOF_FASTER.read(yaml), ticks(yaml, BloodSetting.ROOF_OUTSIDE));
    }

    private static int ticks(YamlConfiguration yaml, BloodSetting setting) {
        return (int) (setting.read(yaml) * 20);
    }

    /** Somebody stays there. @return seconds until it comes, or -1 when it does not in that time */
    private double stays(UUID who, double x, double z, boolean roof, int seconds) {
        for (int age = EVERY; age <= seconds * 20; age += EVERY) if (spots.stay(rules, who, x, 0, z, roof, EVERY)) return age / 20.0;
        return -1;
    }

    @Test
    void firstTheVeinsAndThenItComes() {
        assertEquals(-1, stays(ONE, 0, 0, false, 19));
        assertEquals(0, spots.veins(rules, ONE));
        assertEquals(-1, stays(ONE, 0, 0, false, 1));
        assertTrue(spots.veins(rules, ONE) > 0);
        assertEquals(-1, stays(ONE, 0, 0, false, 11));
        assertTrue(spots.veins(rules, ONE) > 0.9);
        assertEquals(1, stays(ONE, 0, 0, false, 5));
        assertTrue(spots.isUsed(rules, 0, 0, 0));
    }

    /** Whoever still does not leave has it come back sooner. */
    @Test
    void theNextTimeIsNotAsFarAway() {
        assertEquals(32, stays(ONE, 0, 0, false, 60));
        assertTrue(spots.veins(rules, ONE) > 0);
        assertEquals(12, stays(ONE, 0, 0, false, 60));
    }

    @Test
    void walkingBackAndForthInOneCaveDoesNotHelp() {
        double comes = -1;
        for (int second = 1; second <= 60 && comes < 0; second++) if (stays(ONE, second % 10, 0, false, 1) > 0) comes = second;
        assertEquals(32, comes);
    }

    @Test
    void aUsedUpPlaceIsUsedUpForEveryone() {
        assertEquals(32, stays(ONE, 0, 0, false, 60));
        assertEquals(12, stays(TWO, 20, 0, false, 60), "that is less than 24 blocks away");
        assertEquals(32, stays(new UUID(0, 3), 0, 60, false, 60), "that is far enough");
    }

    /** Going to another place and coming back a little later is worth less than staying away. */
    @Test
    void aPlaceGetsBetterSlowly() {
        assertEquals(-1, stays(ONE, 0, 0, false, 24));
        assertEquals(-1, stays(ONE, 100, 0, false, 15));
        // A third of those fifteen seconds is gone again
        assertEquals(13, stays(ONE, 0, 0, false, 60), 0.25);
    }

    @Test
    void longUnderARoofPlacesWearOutFaster() {
        for (int cave = 0; cave < 3; cave++) assertEquals(-1, stays(ONE, cave * 100, 0, true, 30));
        assertEquals(16, stays(ONE, 900, 0, true, 60), "after 90 seconds in caves it only takes half as long");
        // A moment outside does not change that
        assertEquals(-1, stays(ONE, 1200, 0, false, 5));
        assertEquals(16, stays(ONE, 1500, 0, true, 60));
        // Half a minute does, as long as they keep going
        for (int place = 0; place < 3; place++) assertEquals(-1, stays(ONE, 1800 + place * 100, 0, false, 10));
        assertEquals(32, stays(ONE, 2400, 0, true, 60));
    }

    /** Once it knows how somebody hides, their cave is used up faster. */
    @Test
    void whatItHasLearnedMakesItFaster() {
        for (int age = EVERY; age < 16 * 20; age += EVERY) assertFalse(spots.stay(rules, ONE, 0, 0, 0, true, EVERY, 2));
        assertTrue(spots.stay(rules, ONE, 0, 0, 0, true, EVERY, 2), "after half as long");
    }

    @Test
    void itCanBeTurnedOff() {
        Rules never = new Rules(0, 0, 24, 0, 2, 600);
        for (int age = 0; age < 20 * 300; age += EVERY) assertFalse(spots.stay(never, ONE, 0, 0, 0, true, EVERY));
        assertEquals(0, spots.veins(never, ONE));
        Rules onlyComes = new Rules(0, 800, 24, 0, 2, 600);
        assertTrue(spots.stay(onlyComes, TWO, 0, 0, 0, true, 800));
        assertFalse(spots.stay(onlyComes, TWO, 0, 0, 0, true, 390), "without veins it takes half as long the next time");
        assertTrue(spots.stay(onlyComes, TWO, 0, 0, 0, true, 10));
    }

    @Test
    void itSearchesAroundWhoeverStaysTheLongest() {
        assertNull(spots.longest(List.of(ONE, TWO), 0));
        stays(ONE, 0, 0, false, 10);
        stays(TWO, 500, 0, false, 20);
        assertEquals(TWO, spots.longest(List.of(ONE, TWO), 160));
        assertEquals(ONE, spots.longest(List.of(ONE), 160));
        assertNull(spots.longest(List.of(ONE), 300), "they have not been there for long enough");
    }
}
