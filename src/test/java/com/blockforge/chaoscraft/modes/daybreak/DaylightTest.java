package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.terrain.Place;
import com.blockforge.chaoscraft.modes.daybreak.HeatMap.Stuff;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Where the day gets to players when the sun itself does not. */
class DaylightTest {
    private static final Stuff STONE = new Stuff("STONE", 15, false, false);
    private static final Stuff GLASS = new Stuff("GLASS", 2, true, false);
    private static final Stuff CHEST = new Stuff("CHEST", 5, false, true);

    /** Flat ground up to y 0, and what is built on it. */
    private static final class Land implements HeatMap.World {
        final Map<Long, Stuff> blocks = new HashMap<>();
        final Set<Long> lava = new HashSet<>();
        int top = 20;
        boolean cavern;

        void put(int x, int y, int z, Stuff stuff) {
            if (stuff == null) blocks.remove(Place.pack(x, y, z));
            else blocks.put(Place.pack(x, y, z), stuff);
        }

        /** A closed house around the middle: walls 3 blocks off, 3 blocks of room, a flat roof. */
        void house(Stuff roof) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    put(x, 4, z, roof);
                    if (Math.abs(x) == 3 || Math.abs(z) == 3) for (int y = 1; y <= 3; y++) put(x, y, z, STONE);
                }
            }
        }

        double day() {
            return Daylight.at(this, new HeatMap(this, null), 0.5, 2.62, 0.5, 0.6);
        }

        @Override
        public Stuff at(int x, int y, int z) {
            return y <= 0 ? STONE : blocks.get(Place.pack(x, y, z));
        }

        @Override
        public boolean placed(int x, int y, int z) {
            return true;
        }

        @Override
        public boolean doomed(int x, int y, int z) {
            return false;
        }

        @Override
        public int highest(int chunkX, int chunkZ) {
            return top;
        }

        @Override
        public boolean cloudy(double p, int z) {
            return false;
        }

        @Override
        public boolean open(int x, int y, int z) {
            return !cavern;
        }

        @Override
        public boolean lava(int x, int y, int z) {
            return lava.contains(Place.pack(x, y, z));
        }
    }

    private Land land;

    @BeforeEach
    void begin() {
        land = new Land();
    }

    @Test
    void theOpenAndTheShadowOfAWallAreInDaylight() {
        assertEquals(1, land.day(), "an open field");
        for (int z = -20; z <= 20; z++) for (int y = 1; y <= 15; y++) land.put(1, y, z, STONE);
        assertEquals(1, land.day(), "right behind a long, high wall");
        for (int x = -20; x <= 20; x++) for (int y = 1; y <= 15; y++) land.put(x, y, 1, STONE);
        assertEquals(1, land.day(), "in the corner of two of them");
    }

    @Test
    void aClosedHouseKeepsItOut() {
        land.house(STONE);
        assertEquals(0, land.day());
    }

    @Test
    void anOpenRoofLetsItInOnWhateverSideTheSunIs() {
        land.house(null);
        assertEquals(1, land.day());
    }

    @Test
    void oneMissingWallLetsItIn() {
        land.house(STONE);
        for (int z = -2; z <= 2; z++) for (int y = 1; y <= 3; y++) land.put(3, y, z, null);
        assertTrue(hotter(land.day()), "through the open side: " + land.day());
    }

    @Test
    void lavaInTheWayKeepsItOut() {
        land.house(STONE);
        for (int z = -2; z <= 2; z++) for (int y = 1; y <= 3; y++) land.put(3, y, z, null);
        assertTrue(land.day() > 0);
        assertNotNull(Daylight.gap(land, new HeatMap(land, null), 0.5, 2.62, 0.5, 0.6));
        for (int z = -2; z <= 2; z++) for (int y = 1; y <= 3; y++) land.lava.add(Place.pack(3, y, z));
        assertEquals(0, land.day());
        assertNull(Daylight.gap(land, new HeatMap(land, null), 0.5, 2.62, 0.5, 0.6));
    }

    /** Does the heat of somebody in this much daylight go up in the morning, when the sun is weakest? */
    private static boolean hotter(double day) {
        return Daylight.heat(0, day, 100 / 6.0, 0.6, 100 / 8.0) > 0;
    }

    @Test
    void deepInATunnelThereIsNone() {
        for (int x = -2; x <= 30; x++) {
            for (int y = 1; y <= 3; y++) {
                land.put(x, y, 1, STONE);
                land.put(x, y, -1, STONE);
            }
            for (int z = -1; z <= 1; z++) land.put(x, 3, z, STONE);
        }
        for (int y = 1; y <= 2; y++) land.put(-2, y, 0, STONE);
        assertEquals(0, land.day());
    }

    @Test
    void aHoleInTheRoofIsFeltMoreRightUnderIt() {
        land.house(STONE);
        land.put(0, 4, 0, null);
        double under = land.day();
        land.put(0, 4, 0, STONE);
        land.put(2, 4, 2, null);
        double beside = land.day();
        assertTrue(hotter(under), "under the hole: " + under);
        assertTrue(beside < under, "beside it: " + beside);
    }

    @Test
    void glassLetsItInAndLayersOfItLess() {
        land.house(GLASS);
        assertEquals(1, land.day(), "one layer");
        for (int y = 5; y <= 12; y++) for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) land.put(x, y, z, GLASS);
        assertTrue(land.day() < 0.2, "nine layers");
    }

    @Test
    void aChestInTheRoofIsAsGoodAsStoneUntilItIsHot() {
        land.house(STONE);
        land.put(0, 4, 0, CHEST);
        assertEquals(0, land.day());
        HeatMap heat = new HeatMap(land, new HeatMap.Fate() {
            @Override
            public void cracked(HeatMap.Hot block, int stage) {}

            @Override
            public void burned(int x, int y, int z, Stuff stuff) {}
        });
        heat.heat(0, 4, 0, 1);
        assertTrue(Daylight.at(land, heat, 0.5, 2.62, 0.5, 0.6) > 0);
    }

    @Test
    void aHugeCavernIsNotTheSky() {
        land.cavern = true;
        assertEquals(0, land.day());
    }

    @Test
    void daylightIsSlowerThanTheSunAndTheSunIsAsBefore() {
        double sun = 100 / 6.0, cool = 100 / 8.0;
        assertEquals(sun, Daylight.heat(1, 0, sun, 0.6, cool), 1e-9, "in the sun");
        assertEquals(sun, Daylight.heat(1, 1, sun, 0.6, cool), 1e-9, "daylight adds nothing to that");
        assertEquals(sun * 0.6, Daylight.heat(0, 1, sun, 0.6, cool), 1e-9, "only daylight");
        assertEquals(-cool, Daylight.heat(0, 0, sun, 0.6, cool), 1e-9, "neither");
        assertEquals(sun * 0.6, Daylight.heat(1 / 3.0, 1, sun, 0.6, cool), 1e-9, "only their feet are in the sun");
        assertTrue(Daylight.heat(0, 0.1, sun, 0.6, cool) < 0, "a crack in the wall does not matter");
        double last = Double.NEGATIVE_INFINITY;
        for (double day : List.of(0.0, 0.25, 0.5, 0.75, 1.0)) {
            double now = Daylight.heat(0, day, sun, 0.6, cool);
            assertTrue(now > last, "the more daylight the hotter");
            last = now;
        }
    }
}
