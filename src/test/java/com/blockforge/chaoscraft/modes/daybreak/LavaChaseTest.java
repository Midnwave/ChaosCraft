package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.terrain.Place;
import com.blockforge.chaoscraft.modes.daybreak.LavaChase.What;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Nobody hides from the sun deep in the rock, unless they have built a floor, and that only for a while. */
class LavaChaseTest {
    private static final int SURFACE = 70, BELOW = 6;

    /** Solid rock up to the surface, with whatever is dug or built in it. */
    private static final class Ground implements LavaChase.Rock {
        final Map<Long, What> changed = new HashMap<>();
        final Map<Long, Integer> gnawed = new HashMap<>();
        final Set<Long> glowed = new HashSet<>();
        int lasts = 1000;

        void put(int x, int y, int z, What what) {
            changed.put(Place.pack(x, y, z), what);
        }

        @Override
        public What at(int x, int y, int z) {
            return changed.getOrDefault(Place.pack(x, y, z), y > SURFACE ? What.FREE : What.LAND);
        }

        @Override
        public int top(int x, int z) {
            return SURFACE - BELOW;
        }

        @Override
        public void pour(int x, int y, int z) {
            assertTrue(y <= top(x, z), "lava stays under the ground");
            assertNotEquals(What.BUILT, at(x, y, z), "it takes nothing that was built");
            assertNotEquals(What.FIRM, at(x, y, z));
            put(x, y, z, What.LAVA);
        }

        @Override
        public void glow(int x, int y, int z) {
            glowed.add(Place.pack(x, y, z));
        }

        @Override
        public void gnaw(int x, int y, int z) {
            if (gnawed.merge(Place.pack(x, y, z), 1, Integer::sum) >= lasts) put(x, y, z, What.FREE);
        }

        List<Room.Cell> room(int x, int y, int z) {
            return new Room(new Room.Cells() {
                @Override
                public boolean free(int cx, int cy, int cz) {
                    return at(cx, cy, cz) == What.FREE || at(cx, cy, cz) == What.LAVA;
                }

                @Override
                public boolean open(int cx, int cy, int cz) {
                    return cy > SURFACE;
                }

                @Override
                public boolean built(int cx, int cy, int cz) {
                    return at(cx, cy, cz) == What.BUILT;
                }
            }, x, y, z, 3000).cells();
        }
    }

    /** How many steps it takes until there is lava around the feet, or -1. */
    private static int until(Ground ground, LavaChase chase, int x, int y, int z, boolean held, int most) {
        for (int step = 1; step <= most; step++) {
            chase.rise(ground, x, y, z, ground.room(x, y + 1, z), held);
            chase.gnaw(ground, x, z);
            if (ground.at(x, y, z) == What.LAVA) return step;
        }
        return -1;
    }

    private static Ground hole(int y, int size, What floor) {
        Ground ground = new Ground();
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                ground.put(x, y, z, What.FREE);
                ground.put(x, y + 1, z, What.FREE);
                if (floor != null) ground.put(x, y - 1, z, floor);
            }
        }
        return ground;
    }

    @Test
    void itComesThroughSolidRockForSomeoneInAHoleOfTheirOwn() {
        Ground ground = hole(37, 1, null);
        int steps = until(ground, new LavaChase(), 0, 37, 0, true, 60);
        assertTrue(steps >= LavaChase.START - 1 && steps <= LavaChase.START + 4, "it took " + steps);
        assertTrue(ground.glowed.contains(Place.pack(0, 36, 0)), "the floor glows before it goes");
    }

    @Test
    void itFillsTheRoomUpToTheirHeads() {
        Ground ground = hole(40, 9, null);
        LavaChase chase = new LavaChase();
        for (int i = 0; i < 40; i++) chase.rise(ground, 4, 40, 4, ground.room(4, 41, 4), true);
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) assertEquals(What.LAVA, ground.at(x, 41, z), "at " + x + " " + z);
        }
    }

    @Test
    void aFloorThatWasBuiltHasToBreakFirst() {
        Ground ground = hole(30, 5, What.BUILT);
        for (int dx = -3; dx <= 7; dx++) {
            for (int dz = -3; dz <= 7; dz++) ground.put(dx, 29, dz, What.BUILT);
        }
        assertEquals(-1, until(ground, new LavaChase(), 2, 30, 2, true, 200), "it stays under the floor");
        assertTrue(ground.gnawed.getOrDefault(Place.pack(2, 29, 2), 0) > 150, "and gnaws at it all the time");
        ground.lasts = 1;
        assertTrue(until(ground, new LavaChase(), 2, 30, 2, true, 40) > 0, "once there is a hole it comes in");
    }

    @Test
    void aThickFloorIsNoWayAround() {
        Ground ground = hole(30, 3, null);
        for (int y = 18; y < 30; y++) {
            for (int x = -3; x <= 5; x++) {
                for (int z = -3; z <= 5; z++) ground.put(x, y, z, What.BUILT);
            }
        }
        LavaChase chase = new LavaChase();
        assertEquals(-1, until(ground, chase, 1, 30, 1, true, 100));
        assertEquals(What.LAVA, ground.at(1, 17, 1), "it begins under the lowest layer");
        assertTrue(ground.gnawed.containsKey(Place.pack(1, 18, 1)) || chase.level() < 30, "and gnaws from there");
    }

    @Test
    void withTheSwitchOffFloorsDoNotStopIt() {
        Ground ground = hole(30, 5, What.BUILT);
        assertTrue(until(ground, new LavaChase(), 2, 30, 2, false, 40) > 0);
        assertEquals(What.BUILT, ground.at(2, 29, 2), "the floor is still there");
    }

    @Test
    void whoRunsAwayIsFollowed() {
        Ground ground = new Ground();
        for (int x = 0; x <= 60; x++) {
            ground.put(x, 40, 0, What.FREE);
            ground.put(x, 41, 0, What.FREE);
        }
        LavaChase chase = new LavaChase();
        assertTrue(until(ground, chase, 0, 40, 0, true, 30) > 0);
        // Three blocks a step is about as fast as somebody walks. The first few are still beside where it came up
        for (int x = 8; x <= 44; x += 3) {
            chase.rise(ground, x, 40, 0, ground.room(x, 41, 0), true);
            assertNotEquals(What.LAVA, ground.at(x, 40, 0), "it does not catch who keeps going");
        }
        assertTrue(until(ground, chase, 47, 40, 0, true, LavaChase.AGAIN + 4) > 0, "but it is there soon when they stop");
    }

    @Test
    void itFollowsDownwards() {
        Ground ground = hole(50, 1, null);
        LavaChase chase = new LavaChase();
        assertTrue(until(ground, chase, 0, 50, 0, true, 30) > 0);
        ground.put(4, 20, 0, What.FREE);
        ground.put(4, 21, 0, What.FREE);
        assertTrue(until(ground, chase, 4, 20, 0, true, 12) > LavaChase.AGAIN - 2, "it begins under them again, and not over them");
    }

    @Test
    void itNeverComesUpToTheSurface() {
        Ground ground = new Ground();
        for (int y = 40; y <= SURFACE; y++) ground.put(0, y, 0, What.FREE);
        LavaChase chase = new LavaChase();
        for (int y = 40; y < SURFACE; y++) {
            for (int i = 0; i < 3; i++) chase.rise(ground, 0, y, 0, ground.room(0, y + 1, 0), true);
        }
        assertEquals(What.LAVA, ground.at(0, SURFACE - BELOW, 0), "a shaft fills up");
        assertEquals(What.FREE, ground.at(0, SURFACE - BELOW + 1, 0));
    }

    @Test
    void whatIsDugLaterFillsFromTheLavaBesideIt() {
        Ground ground = new Ground();
        ground.put(-1, 50, 0, What.LAVA);
        for (int x = 0; x < 6; x++) ground.put(x, 50, 0, What.FREE);
        ground.put(5, 51, 0, What.FREE);
        for (int i = 0; i < 6; i++) assertEquals(1, LavaChase.spread(ground, ground.room(5, 50, 0), Integer.MAX_VALUE));
        LavaChase.spread(ground, ground.room(5, 50, 0), Integer.MAX_VALUE);
        assertEquals(What.LAVA, ground.at(5, 51, 0), "also a step up");
    }
}
