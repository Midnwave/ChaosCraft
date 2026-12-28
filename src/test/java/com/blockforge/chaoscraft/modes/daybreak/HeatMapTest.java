package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.modes.daybreak.HeatMap.Rules;
import com.blockforge.chaoscraft.modes.daybreak.HeatMap.Stuff;
import com.blockforge.chaoscraft.modes.daybreak.HeatMap.Watcher;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** What burns in the sun, and how long walls and roofs hold. */
class HeatMapTest {
    private static final Rules RULES = new Rules(0.6, 1.5, 20, 16, true);
    private static final Stuff STONE = new Stuff("STONE", 15, false, false);
    private static final Stuff OBSIDIAN = new Stuff("OBSIDIAN", 75, false, false);
    private static final Stuff BEDROCK = new Stuff("BEDROCK", Double.POSITIVE_INFINITY, false, false);
    private static final Stuff CHEST = new Stuff("CHEST", 5, false, true);

    /** A small world made of a map, with everything in it placed by players unless it says so. */
    private static final class Land implements HeatMap.World, HeatMap.Fate {
        final Map<Long, Stuff> blocks = new HashMap<>();
        final Set<Long> natural = new HashSet<>();
        final List<String> burned = new ArrayList<>();
        final Map<Long, Integer> cracks = new HashMap<>();
        final HeatMap heat = new HeatMap(this, this);
        boolean clouds;

        void put(int x, int y, int z, Stuff stuff) {
            blocks.put(HeatMap.pack(x, y, z), stuff);
        }

        /** A layer of blocks around the middle. */
        void layer(int y, int reach, Stuff stuff) {
            for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) put(x, y, z, stuff);
        }

        boolean there(int x, int y, int z) {
            return blocks.containsKey(HeatMap.pack(x, y, z));
        }

        /** Lets the sun shine for one second. */
        void second(double angle, double strength, Watcher... watchers) {
            Vector way = SunLine.toSun(angle);
            heat.begin(way.getX(), way.getY(), List.of(watchers), 1, strength, RULES, 20);
            for (int tick = 0; tick < 20; tick++) heat.run();
            heat.finish();
        }

        /** Seconds until the block over the middle is gone. */
        int until(int y, double angle, double strength, Watcher watcher) {
            for (int second = 1; second < 5000; second++) {
                second(angle, strength, watcher);
                if (!there(0, y, 0)) return second;
            }
            return Integer.MAX_VALUE;
        }

        @Override
        public Stuff at(int x, int y, int z) {
            return blocks.get(HeatMap.pack(x, y, z));
        }

        @Override
        public boolean placed(int x, int y, int z) {
            return !natural.contains(HeatMap.pack(x, y, z));
        }

        @Override
        public boolean doomed(int x, int y, int z) {
            return false;
        }

        @Override
        public int highest(int chunkX, int chunkZ) {
            return 40;
        }

        @Override
        public boolean cloudy(double p, int z) {
            return clouds;
        }

        @Override
        public void cracked(HeatMap.Hot block, int stage) {
            cracks.put(HeatMap.pack(block.x, block.y, block.z), stage);
        }

        @Override
        public void burned(int x, int y, int z, Stuff stuff) {
            blocks.remove(HeatMap.pack(x, y, z));
            burned.add(x + " " + y + " " + z);
        }
    }

    private static Watcher at(double x, double y, double z) {
        return new Watcher(x, y, z, 1);
    }

    @Test
    void aRoofLastsAsLongAsTheTableSaysAtNoon() {
        Land land = new Land();
        land.layer(5, 3, STONE);
        assertEquals(15, land.until(5, 0, 1, at(0.5, 1, 0.5)), 1);

        Land twice = new Land();
        twice.layer(5, 3, STONE);
        assertEquals(8, twice.until(5, 0, 2, at(0.5, 1, 0.5)), 1);
    }

    @Test
    void tenLayersOfObsidianAreNotSafeForever() {
        Land land = new Land();
        for (int y = 5; y < 15; y++) land.layer(y, 2, OBSIDIAN);
        int seconds = land.until(5, 0, 1, at(0.5, 1, 0.5));
        assertTrue(seconds > 160 && seconds < 220, "about three minutes, not " + seconds);
    }

    @Test
    void differentBlocksHoldLongerThanTheSameAgain() {
        Land same = new Land(), mixed = new Land();
        for (int y = 5; y < 10; y++) {
            same.layer(y, 2, new Stuff("BRICKS", 35, false, false));
            mixed.layer(y, 2, new Stuff("BLOCK_" + y, 35, false, false));
        }
        int one = same.until(5, 0, 1, at(0.5, 1, 0.5)), five = mixed.until(5, 0, 1, at(0.5, 1, 0.5));
        assertEquals(175, five, 6);
        assertTrue(five > one * 1.9, five + " against " + one);
    }

    @Test
    void theSameBlockWithOthersInBetweenIsStillTheSame() {
        Land land = new Land();
        for (int y = 5; y < 11; y++) land.layer(y, 2, y % 2 == 0 ? STONE : OBSIDIAN);
        // Three of each: 15 and 75 seconds, each times 1 + 0.6 + 0.36
        assertEquals(90 * 1.96, land.until(5, 0, 1, at(0.5, 1, 0.5)), 8);
    }

    @Test
    void theEastWallBurnsInTheMorningAndTheRoofAtNoon() {
        Land morning = new Land(), noon = new Land();
        for (Land land : List.of(morning, noon)) {
            land.layer(5, 3, STONE);
            for (int y = 0; y < 5; y++) for (int z = -3; z <= 3; z++) land.put(3, y, z, STONE);
        }
        for (int second = 0; second < 20; second++) {
            morning.second(-80, 1, at(0.5, 1, 0.5));
            noon.second(0, 1, at(0.5, 1, 0.5));
        }
        assertFalse(morning.there(3, 2, 0), "the wall towards the sun is gone");
        assertTrue(morning.there(0, 5, 0), "the roof is only grazed");
        assertFalse(noon.there(0, 5, 0), "the roof is gone");
        assertTrue(noon.there(3, 2, 0), "the wall is under the roof");
    }

    @Test
    void theLandOverSomeoneBurnsAndTheLandBesideThemDoesNot() {
        Land land = new Land();
        land.layer(5, 14, STONE);
        land.natural.addAll(land.blocks.keySet());
        for (int second = 0; second < 40; second++) land.second(0, 1, at(0.5, 2, 0.5));
        assertFalse(land.there(0, 5, 0));
        assertTrue(land.there(10, 5, 0));

        Land open = new Land();
        open.layer(-1, 14, STONE);
        open.natural.addAll(open.blocks.keySet());
        for (int second = 0; second < 40; second++) open.second(0, 1, at(0.5, 1, 0.5));
        assertTrue(open.burned.isEmpty(), "the ground under someone is not in front of them");
    }

    @Test
    void cracksHealInTheShade() {
        Land land = new Land();
        land.layer(5, 2, STONE);
        for (int second = 0; second < 10; second++) land.second(0, 1, at(0.5, 1, 0.5));
        long middle = HeatMap.pack(0, 5, 0);
        assertTrue(land.cracks.get(middle) >= 5);
        land.clouds = true;
        for (int second = 0; second < 25; second++) land.second(0, 1, at(0.5, 1, 0.5));
        assertEquals(-1, land.cracks.get(middle));
        assertFalse(land.heat.hot().iterator().hasNext());
    }

    @Test
    void aChestStaysButStopsGivingShade() {
        Land land = new Land();
        land.put(0, 5, 0, CHEST);
        land.put(0, 3, 0, STONE);
        for (int second = 0; second < 30; second++) land.second(0, 1, at(0.5, 1, 0.5));
        assertTrue(land.there(0, 5, 0));
        assertTrue(land.heat.through(0, 5, 0));
        assertFalse(land.there(0, 3, 0), "the sun came through and burned what was under it");
    }

    @Test
    void whatNeverBurnsStopsTheSun() {
        Land land = new Land();
        land.layer(8, 4, BEDROCK);
        land.layer(5, 2, STONE);
        for (int second = 0; second < 60; second++) land.second(0, 3, at(0.5, 1, 0.5));
        assertTrue(land.burned.isEmpty());
    }

    @Test
    void aBlockIsHeatedOnceHoweverManyStandUnderIt() {
        Land land = new Land();
        land.layer(5, 3, STONE);
        Watcher[] crowd = {at(0.5, 1, 0.5), at(1.5, 1, 0.5), at(0.5, 1, 1.5), at(-0.5, 1, 0.5)};
        for (int second = 0; second < 13; second++) land.second(0, 1, crowd);
        assertTrue(land.there(0, 5, 0));
    }

    @Test
    void placesSurviveBeingPacked() {
        for (int[] place : new int[][]{{0, 0, 0}, {-1, -64, -1}, {29_999_999, 319, -29_999_999}, {1331, 107, -657}}) {
            long packed = HeatMap.pack(place[0], place[1], place[2]);
            assertEquals(place[0], HeatMap.unpackX(packed));
            assertEquals(place[1], HeatMap.unpackY(packed));
            assertEquals(place[2], HeatMap.unpackZ(packed));
        }
    }
}
