package com.blockforge.chaoscraft.api.path;

import com.blockforge.chaoscraft.api.path.RouteFinder.Trip;
import com.blockforge.chaoscraft.api.path.RouteFinderTest.Body;
import com.blockforge.chaoscraft.api.test.GameBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.blockforge.chaoscraft.api.path.TestLand.FLOOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** One that rips through everything without stopping, and swims where the water is deep. */
class RipsAndSwimsTest {
    private static final int MOST = 120, ASK = 10;

    @BeforeAll
    static void loadBlocks() {
        GameBlocks.load();
    }

    private static int draft(Body giant) {
        return giant == Body.MADE ? 3 : 2;
    }

    private static Physique body(Body giant) {
        return giant.physique().rips(true).swims(12, draft(giant)).turns(480);
    }

    /** How it got to somebody. */
    private record Way(TestLand land, Walker walker, double seconds, boolean swam, List<String> diary) {}

    /** @param each hears about it after each tick, or null */
    private static Way goes(TestLand land, Physique body, int near, int x, int y, int z, double most, Consumer<Walker> each) {
        Walker walker = new Walker(land, body, MOST);
        walker.place(0.5, FLOOR, 0.5, 0, Stance.UPRIGHT);
        boolean swam = false;
        List<String> diary = new ArrayList<>();
        for (int tick = 0; tick < most * 20; tick++) {
            if (!walker.isLeaping() && (tick % ASK == 0 || walker.isLost())) {
                Survey survey = land.survey(walker.blockX(), walker.blockY(), walker.blockZ(), x, y, z, 24);
                walker.follow(RouteFinder.find(survey, body, new Trip(walker.blockX(), walker.blockY(), walker.blockZ(), walker.stance(), walker.isTearing(), x, y, z, near, true, true, 6, 14)));
            }
            land.tornNow = 0;
            walker.tick();
            assertTrue(land.tornNow <= MOST, land.tornNow + " blocks in one tick");
            swam |= walker.isSwimming();
            diary.add(String.format("%d: %.1f %.1f %.1f %s%s", tick, walker.x(), walker.y(), walker.z(), walker.stance(), walker.isTearing() ? " tears" : ""));
            if (each != null) each.accept(walker);
            if (walker.gets(x, y, z, near)) return new Way(land, walker, (tick + 1) / 20.0, swam, diary);
        }
        return new Way(land, walker, -1, swam, diary);
    }

    private static Way goes(TestLand land, Body giant, int x, int y, int z) {
        return goes(land, body(giant), giant.near(), x, y, z, 30, null);
    }

    /** However hard it is, a wall does not cost it any time at all. */
    @ParameterizedTest
    @EnumSource
    void wallsDoNotSlowItDown(Body giant) {
        double open = goes(new TestLand(), giant, 40, FLOOR, 0).seconds;
        assertTrue(open > 1.5 && open < 4, "it takes " + open + " seconds with nothing in the way");
        for (Block walls : List.of(Blocks.OAK_PLANKS, Blocks.DEEPSLATE_BRICKS, Blocks.OBSIDIAN)) {
            for (int thick : new int[] {1, 3}) {
                Way box = goes(new TestLand().box(40, FLOOR, 0, 1, 3, thick, walls), giant, 40, FLOOR, 0);
                assertEquals(open, box.seconds, 0.4, () -> thick + " blocks of " + walls + ": " + String.join("\n", box.diary));
            }
            // One house after the other
            TestLand town = new TestLand();
            for (int x = 8; x <= 32; x += 6) town.fill(x, FLOOR, -20, x + 1, FLOOR + 12, 20, walls);
            Way through = goes(town, giant, 40, FLOOR, 0);
            assertEquals(open, through.seconds, 0.4, () -> "a town of " + walls + ": " + String.join("\n", through.diary));
            assertFalse(through.land.torn.isEmpty());
        }
    }

    /** What nobody can break it does not break either, and it does not dig through a hill when it can run over it. */
    @ParameterizedTest
    @EnumSource
    void bedrockStillStopsItAndHillsStayWhole(Body giant) {
        Way bedrock = goes(new TestLand().box(40, FLOOR, 0, 4, 8, 1, Blocks.BEDROCK), body(giant), giant.near(), 40, FLOOR, 0, 8, null);
        assertEquals(-1, bedrock.seconds);
        assertTrue(bedrock.land.refused.stream().noneMatch(state -> state.is(Blocks.BEDROCK)), "it tried to");
        TestLand hill = new TestLand();
        for (int x = 10; x < 50; x++) hill.fill(x, FLOOR, -40, x, FLOOR - 1 + Math.min(x - 9, 50 - x), 40, Blocks.DIRT);
        Way over = goes(hill, giant, 60, FLOOR, 0);
        assertTrue(over.seconds > 0 && over.seconds < 7, () -> over.seconds + " seconds");
        assertTrue(over.land.torn.size() < 60, () -> over.land.torn.size() + " blocks of the hill were torn out");
    }

    /** In a straight line it goes through a house as well, but not through a mountain. */
    @ParameterizedTest
    @EnumSource
    void runsStraightThroughAHouse(Body giant) {
        for (Block walls : List.of(Blocks.OAK_PLANKS, Blocks.OBSIDIAN)) {
            TestLand house = new TestLand().box(20, FLOOR, 0, 4, 5, 1, walls);
            Walker walker = new Walker(house, body(giant), MOST);
            walker.place(0.5, FLOOR, 0.5, -90, Stance.UPRIGHT);
            walker.follow(walker.straight(40.5, FLOOR, 0.5));
            int ticks = 0;
            for (; ticks < 200 && !walker.isThere(); ticks++) walker.tick();
            assertEquals(40.5, walker.x(), 1, "it ends in front of it");
            assertTrue(ticks < 60, "it takes " + ticks + " ticks");
        }
        Walker walker = new Walker(new TestLand().fill(20, FLOOR, -40, 60, FLOOR + 30, 40, Blocks.STONE), body(giant), MOST);
        walker.place(0.5, FLOOR, 0.5, -90, Stance.UPRIGHT);
        assertTrue(walker.straight(80.5, FLOOR, 0.5).last().x() < 20, "it digs right through a mountain");
        walker = new Walker(new TestLand().fill(20, FLOOR, -40, 22, FLOOR + 30, 40, Blocks.BEDROCK), body(giant), MOST);
        walker.place(0.5, FLOOR, 0.5, -90, Stance.UPRIGHT);
        assertTrue(walker.straight(40.5, FLOOR, 0.5).last().x() < 20, "it goes through bedrock");
    }

    private static TestLand lake(int deep) {
        return new TestLand().fill(12, FLOOR - deep, -60, 90, FLOOR - 1, 60, Blocks.WATER);
    }

    /** Whoever swims far out in the ocean is not safe there, and neither is whoever dives down to the bottom of it. */
    @ParameterizedTest
    @EnumSource
    void swimsAndDives(Body giant) {
        for (int deep : new int[] {6, 20, 40}) {
            Way swimmer = goes(lake(deep), giant, 60, FLOOR - 1, 0);
            assertTrue(swimmer.seconds > 3 && swimmer.seconds < 8, () -> "it takes " + swimmer.seconds + " seconds to somebody on water that is " + deep + " blocks deep, it is at " + swimmer.walker.x() + " " + swimmer.walker.y());
            assertTrue(swimmer.swam && swimmer.land.torn.isEmpty());
            assertTrue(swimmer.walker.y() > FLOOR - 1 - giant.near() - 6, () -> "it is " + swimmer.walker.y() + " high");
            Way diver = goes(lake(deep), giant, 60, FLOOR - deep, 0);
            assertTrue(diver.seconds > 3 && diver.seconds < 10, () -> "it takes " + diver.seconds + " seconds to somebody " + deep + " blocks down");
            // And out again on the other side
            assertTrue(goes(new TestLand().fill(8, FLOOR - deep, -60, 30, FLOOR - 1, 60, Blocks.WATER), giant, 50, FLOOR, 0).seconds > 0, () -> "it does not get out of water that is " + deep + " blocks deep");
        }
    }

    /** Where it can stand it runs, and is just as fast as anywhere else. */
    @ParameterizedTest
    @EnumSource
    void runsThroughShallowWater(Body giant) {
        double open = goes(new TestLand(), giant, 60, FLOOR, 0).seconds;
        Way shallow = goes(lake(1), giant, 60, FLOOR - 1, 0);
        assertFalse(shallow.swam);
        assertEquals(open, shallow.seconds, 0.4);
        // Without that it walks along the bottom, as before
        Way bottom = goes(lake(20), body(giant).swims(0, draft(giant)), giant.near(), 60, FLOOR - 20, 0, 20, null);
        assertTrue(bottom.seconds > 0 && !bottom.swam);
    }

    /** From wherever it comes and wherever it goes, it has its face there. */
    @ParameterizedTest
    @EnumSource
    void neverGoesSideways(Body giant) {
        double[] last = new double[3];
        for (int angle = 0; angle < 360; angle += 45) {
            TestLand town = new TestLand();
            for (int i = 0; i < 6; i++) town.box((int) (18 * Math.cos(i)), FLOOR, (int) (18 * Math.sin(i)), 2, 3, 1, Blocks.STONE_BRICKS);
            int x = (int) Math.round(40 * Math.cos(Math.toRadians(angle))), z = (int) Math.round(40 * Math.sin(Math.toRadians(angle)));
            last[0] = last[1] = 0.5;
            last[2] = 0;
            int from = angle;
            Way way = goes(town, body(giant), giant.near(), x, FLOOR, z, 30, walker -> {
                double dx = walker.x() - last[0], dz = walker.z() - last[1], now = Math.toRadians(walker.yaw()), was = Math.toRadians(last[2]);
                double aside = Math.min(Math.abs(dx * Math.cos(now) + dz * Math.sin(now)), Math.abs(dx * Math.cos(was) + dz * Math.sin(was)));
                last[0] = walker.x();
                last[1] = walker.z();
                last[2] = walker.yaw();
                assertTrue(walker.isLeaping() || aside <= 0.5, () -> "it goes " + aside + " blocks sideways in one tick on its way to " + from + " degrees");
            });
            assertTrue(way.seconds > 0);
        }
    }

    /** One leap, through whatever is in between, and it is there right on time. */
    @ParameterizedTest
    @EnumSource
    void leapsAtAPlace(Body giant) {
        for (int up : new int[] {0, 2, -3}) {
            TestLand land = new TestLand().fill(4, FLOOR, -20, 4, FLOOR + 12, 20, Blocks.OAK_PLANKS);
            if (up > 0) land.fill(6, FLOOR, -20, 20, FLOOR + up - 1, 20, Blocks.STONE);
            if (up < 0) land.fill(6, FLOOR + up, -20, 20, FLOOR - 1, 20, Blocks.AIR);
            Walker walker = new Walker(land, body(giant), MOST);
            walker.place(0.5, FLOOR, 0.5, -90, Stance.UPRIGHT);
            walker.leapTo(8.5, FLOOR + up, 0.5, 9);
            double high = 0;
            for (int tick = 1; tick <= 9; tick++) {
                assertTrue(walker.isLeaping() || tick > 1);
                // Its swing goes on while it is in the air
                walker.stay();
                high = Math.max(high, walker.y());
            }
            assertFalse(walker.isLeaping());
            assertEquals(8.5, walker.x(), 0.01);
            assertEquals(FLOOR + up, walker.y(), 0.01);
            assertTrue(high > FLOOR + Math.max(0, up) + 0.5, "it does not leap, it slides");
        }
        // In front of something that never breaks it is over
        Walker walker = new Walker(new TestLand().fill(5, FLOOR, -20, 5, FLOOR + 12, 20, Blocks.BEDROCK), body(giant), MOST);
        walker.place(0.5, FLOOR, 0.5, -90, Stance.UPRIGHT);
        walker.leapTo(8.5, FLOOR, 0.5, 9);
        for (int tick = 0; tick < 40; tick++) walker.stay();
        assertTrue(walker.x() < 5 && !walker.isLeaping(), () -> walker.x() + " " + walker.y());
    }
}