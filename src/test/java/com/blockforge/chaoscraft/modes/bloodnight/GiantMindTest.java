package com.blockforge.chaoscraft.modes.bloodnight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** For how long it leaves players alone after a hit, and how much it hurries, by how many there are. */
class GiantMindTest {
    /** How long its chase is with the song it was made for, in seconds. */
    private static final double SONG = 273;

    @Test
    void whoeverPlaysAloneGetsTheLongestRest() {
        for (int enough : new int[] {(int) BloodSetting.ENOUGH.field().fallback(), (int) BloodSetting.ENOUGH.field().min(), 12, (int) BloodSetting.ENOUGH.field().max()}) {
            assertEquals(1, GiantMind.few(1, enough), 1e-9);
            for (int players = 2; players <= enough; players++) {
                assertTrue(GiantMind.few(players, enough) < GiantMind.few(players - 1, enough), players + " players get as much time as one less");
            }
            for (int players = enough; players <= 300; players++) assertEquals(0, GiantMind.few(players, enough), 1e-9, players + " players");
            // It may ask before anybody is there
            assertEquals(1, GiantMind.few(0, enough), 1e-9);
        }
    }

    private static double hurry(int players, double seconds) {
        return GiantMind.hurry(players, BloodSetting.EACH_TAKES.field().fallback(), seconds);
    }

    /** What its hits do never changes, so with a crowd it has to be faster. */
    @Test
    void theMorePlayersAndTheLessTimeTheMoreItHurries() {
        double crowd = BloodSetting.CROWD_FROM.field().fallback();
        for (int players = 1; players <= 10; players++) assertTrue(hurry(players, SONG) < 1, "it hurries from the start with " + players + " players");
        assertTrue(hurry(24, SONG) >= crowd, "with 24 players it goes after one after the other");
        assertTrue(hurry(50, SONG) >= 4);
        // The same few of them when the night is almost over
        assertTrue(hurry(4, 60) >= crowd);
        for (int players = 1; players <= 50; players++) assertTrue(hurry(players, 100) > hurry(players, 101) && hurry(players + 1, 100) > hurry(players, 100));
        // At the very end, and when staff have turned it off
        assertTrue(Double.isFinite(hurry(50, 0)));
        assertEquals(0, GiantMind.hurry(50, 0, SONG), 1e-9);
    }

    @Test
    void itOnlyRunsFasterWhenItHurries() {
        double most = BloodSetting.HURRY_SPEED.field().fallback();
        for (int players = 1; players <= 10; players++) assertEquals(1, GiantMind.faster(hurry(players, SONG), most), 1e-9, players + " players");
        assertTrue(GiantMind.faster(2, most) > GiantMind.faster(1.5, most));
        assertEquals(1 + most, GiantMind.faster(hurry(50, SONG), most), 1e-9, "it is not as fast as it can with 50 players");
        assertEquals(1 + most, GiantMind.faster(1000, most), 1e-9);
        assertEquals(1, GiantMind.faster(1000, 0), 1e-9);
    }
}
