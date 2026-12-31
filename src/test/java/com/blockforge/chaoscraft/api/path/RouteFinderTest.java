package com.blockforge.chaoscraft.api.path;

import com.blockforge.chaoscraft.api.path.Physique.Room;
import com.blockforge.chaoscraft.api.path.Route.Step;
import com.blockforge.chaoscraft.api.path.RouteFinder.Trip;
import com.blockforge.chaoscraft.api.test.GameBlocks;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static com.blockforge.chaoscraft.api.path.TestLand.FLOOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ways through a little world made of real blocks. */
class RouteFinderTest {
    /** How close to somebody it digs down, and how far off at most. */
    private static final int SHAFT_FROM = 6, SHAFT_TO = 14;

    @BeforeAll
    static void loadBlocks() {
        GameBlocks.load();
    }

    /** About the size of the giant of Blood Night, chasing somebody. */
    static Physique giant() {
        return new Physique(8, 5, 300 * Toughness.STONE, 15 * Toughness.STONE, 0.5, 0.3)
                .with(Stance.UPRIGHT, new Room(5, 11, 3, 15), 16.6)
                .with(Stance.FOURS, new Room(5, 6, 2, 3), 9)
                .with(Stance.TUNNEL, new Room(10, 6, 0, 3), 9)
                .with(Stance.FLAT, new Room(5, 4, 0, 3), 4)
                .with(Stance.SHAFT, new Room(5, 11, 0, 0), 10);
    }

    /** From the ground at 0 0 to somebody. */
    private static Route find(TestLand land, Physique body, int x, int y, int z) {
        Survey survey = land.survey(0, FLOOR, 0, x, y, z, 24);
        return RouteFinder.find(survey, body, new Trip(0, FLOOR, 0, Stance.UPRIGHT, false, x, y, z, 0, true, SHAFT_FROM, SHAFT_TO));
    }

    private static List<Stance> stances(Route route) {
        return route.steps().stream().map(Step::stance).distinct().toList();
    }

    private static String told(Route route) {
        return route + " " + route.steps().stream().map(step -> step.x() + " " + step.y() + " " + step.z() + " " + step.stance()).collect(Collectors.joining(", "));
    }

    @Test
    void runsStraightAcrossAnOpenField() {
        Route route = find(new TestLand(), giant(), 60, FLOOR, 0);
        assertTrue(route.arrives(), () -> told(route));
        assertEquals(List.of(Stance.UPRIGHT), stances(route));
        assertEquals(60 / 16.6, route.seconds(), 0.4);
        assertTrue(route.steps().stream().allMatch(step -> step.y() == FLOOR));
        assertTrue(route.steps().size() <= 4, () -> "it goes around corners in an open field: " + told(route));

        // Also when the grid has no straight line there
        Route slanted = find(new TestLand(), giant(), 60, FLOOR, 25);
        assertTrue(slanted.steps().size() <= 4, () -> told(slanted));
        assertEquals(Math.hypot(60, 25) / 16.6, slanted.seconds(), 0.6);
    }

    @Test
    void leapsOverAGapInTheGround() {
        TestLand land = new TestLand().fill(30, FLOOR - 40, -60, 34, FLOOR - 1, 60, Blocks.AIR);
        Route route = find(land, giant(), 60, FLOOR, 0);
        assertTrue(route.arrives(), () -> told(route));
        assertEquals(1, route.steps().stream().filter(Step::leaps).count(), () -> told(route));
        assertEquals(60 / 16.6, route.seconds(), 0.4);

        // Too wide for that
        Route down = find(new TestLand().fill(30, FLOOR - 10, -60, 45, FLOOR - 1, 60, Blocks.AIR), giant(), 70, FLOOR, 0);
        assertTrue(down.arrives(), () -> told(down));
        assertTrue(down.steps().stream().anyMatch(step -> step.y() == FLOOR - 10), () -> told(down));
    }

    @Test
    void isThereAsSoonAsItCanStrike() {
        TestLand land = new TestLand().fill(38, FLOOR, -2, 42, FLOOR + 59, 2, Blocks.STONE_BRICKS);
        Trip up = new Trip(0, FLOOR, 0, Stance.UPRIGHT, false, 40, FLOOR + 60, 0, 3, true, SHAFT_FROM, SHAFT_TO);
        Route tower = RouteFinder.find(land.survey(0, FLOOR, 0, 40, FLOOR + 60, 0, 24), giant(), up);
        assertTrue(tower.arrives() && tower.last().x() <= 36, () -> "it digs into the tower: " + told(tower));

        // A wall in between has to go first
        TestLand box = new TestLand().box(40, FLOOR, 0, 1, 3, 1, Blocks.STONE_BRICKS);
        Trip there = new Trip(0, FLOOR, 0, Stance.UPRIGHT, false, 40, FLOOR, 0, 3, true, SHAFT_FROM, SHAFT_TO);
        Route wall = RouteFinder.find(box.survey(0, FLOOR, 0, 40, FLOOR, 0, 24), giant(), there);
        Route open = RouteFinder.find(new TestLand().survey(0, FLOOR, 0, 40, FLOOR, 0, 24), giant(), there);
        assertTrue(wall.arrives() && wall.last().x() >= 36, () -> told(wall));
        assertTrue(open.arrives() && open.seconds() < wall.seconds() - 0.4, () -> told(open) + "\n" + told(wall));
    }

    @Test
    void climbsAThickTowerAndLeavesAPoleAlone() {
        int top = FLOOR + 60;
        Route thick = find(new TestLand().fill(38, FLOOR, -2, 42, top - 1, 2, Blocks.STONE_BRICKS), giant(), 40, top, 0);
        assertTrue(thick.arrives(), () -> told(thick));
        assertTrue(thick.last().y() > top - 16, () -> told(thick));

        Route pole = find(new TestLand().fill(40, FLOOR, 0, 40, top - 1, 0, Blocks.STONE_BRICKS), giant(), 40, top, 0);
        assertFalse(pole.arrives(), () -> told(pole));
        assertTrue(Math.abs(pole.last().x() - 40) <= 6 && pole.last().y() == FLOOR, () -> told(pole));
    }

    /** From there it can do the most about somebody who is too high up. It does not run up a hill or into a tunnel only because that is a little higher or quicker. */
    @Test
    void waitsRightBelowWhoeverItCannotGetTo() {
        int top = FLOOR + 100;
        TestLand pole = new TestLand().fill(40, FLOOR, 0, 40, top - 1, 0, Blocks.COBBLESTONE), platform = new TestLand().fill(28, top - 1, -12, 52, top - 1, 12, Blocks.OAK_PLANKS);
        for (TestLand land : List.of(pole, platform)) {
            for (int up = 0; up < 9; up++) land.fill(54 + up, FLOOR + up, -30, 90, FLOOR + up, 30, Blocks.STONE);
            Route route = near(land, 0, FLOOR, 0, 40, top, 0);
            Step last = route.last();
            assertFalse(route.arrives(), () -> told(route));
            assertTrue(Math.abs(last.x() - 40) <= 5 && Math.abs(last.z()) <= 5 && last.y() == FLOOR && last.stance() == Stance.UPRIGHT, () -> told(route));
            // And when it is there it stays there
            Route again = near(land, last.x(), last.y(), last.z(), 40, top, 0);
            assertTrue(again.isEmpty(), () -> told(again));
        }
    }

    /** Close enough to strike, as the giant wants to be, with as much around it as it looks at in the game. */
    private static Route near(TestLand land, int x, int y, int z, int toX, int toY, int toZ) {
        Trip trip = new Trip(x, y, z, Stance.UPRIGHT, false, toX, toY, toZ, 3, true, SHAFT_FROM, SHAFT_TO);
        return RouteFinder.find(new Survey(Scout.area(trip, -64, 319), land, TestLand.TOUGHNESS, null), giant(), trip);
    }

    @Test
    void goesThroughAThinWallAndAroundAThickOne() {
        TestLand thin = new TestLand().fill(30, FLOOR, -24, 30, FLOOR + 20, 24, Blocks.COBBLESTONE);
        Route through = find(thin, giant(), 60, FLOOR, 0);
        assertTrue(through.arrives(), () -> told(through));
        assertTrue(through.steps().stream().filter(step -> step.x() == 30).allMatch(step -> Math.abs(step.z()) < 6), () -> told(through));
        assertTrue(through.seconds() > 60 / 16.6 + 0.4, "a wall costs it time");

        // It ends at 14, so the way around is not far
        TestLand thick = new TestLand().fill(26, FLOOR, -24, 34, FLOOR + 20, 14, Blocks.OBSIDIAN);
        Route around = find(thick, giant(), 60, FLOOR, 0);
        assertTrue(around.arrives(), () -> told(around));
        assertTrue(around.steps().stream().filter(step -> step.x() == 30).allMatch(step -> step.z() >= 14), () -> told(around));
    }

    @Test
    void stepsOverWhatIsLow() {
        Route route = find(new TestLand().fill(30, FLOOR, -24, 30, FLOOR + 1, 24, Blocks.STONE_BRICKS), giant(), 60, FLOOR, 0);
        assertTrue(route.arrives(), () -> told(route));
        assertTrue(route.seconds() < 60 / 16.6 + 0.6, () -> told(route));
        assertTrue(route.steps().stream().anyMatch(step -> step.y() == FLOOR + 2), () -> told(route));
    }

    @Test
    void walksOverHillsWithoutDiggingIntoThem() {
        TestLand hill = new TestLand();
        for (int x = 10; x < 50; x++) hill.fill(x, FLOOR, -40, x, FLOOR - 1 + Math.min(x - 9, 50 - x), 40, Blocks.DIRT);
        Route route = find(hill, giant(), 60, FLOOR, 0);
        assertTrue(route.arrives(), () -> told(route));
        assertEquals(List.of(Stance.UPRIGHT), stances(route));
        assertTrue(route.steps().stream().anyMatch(step -> step.y() >= FLOOR + 17), () -> told(route));
    }

    @Test
    void getsIntoABoxAndTheHarderItIsTheLongerItTakes() {
        double before = 0;
        for (var walls : List.of(Blocks.OAK_PLANKS, Blocks.DEEPSLATE_BRICKS, Blocks.OBSIDIAN)) {
            Route route = find(new TestLand().box(40, FLOOR, 0, 2, 4, 3, walls), giant(), 40, FLOOR, 0);
            assertTrue(route.arrives(), () -> walls + ": " + told(route));
            assertTrue(route.seconds() > before + 0.1, () -> walls + ": " + told(route));
            before = route.seconds();
        }
    }

    @Test
    void digsStraightDownAndCrawls() {
        int y = FLOOR - 32;
        TestLand land = new TestLand().box(40, y, 0, 1, 2, 0, Blocks.AIR);
        Route route = find(land, giant(), 40, y, 0);
        assertTrue(route.arrives(), () -> told(route));
        List<Step> shaft = route.steps().stream().filter(step -> step.stance() == Stance.SHAFT).toList();
        assertTrue(shaft.size() > 25, () -> told(route));
        int off = Math.max(Math.abs(shaft.getLast().x() - 40), Math.abs(shaft.getLast().z()));
        assertTrue(off >= SHAFT_FROM && off <= SHAFT_TO, () -> told(route));
        assertTrue(route.last().stance() == Stance.TUNNEL || route.last().stance() == Stance.FLAT, () -> told(route));
        assertEquals(y, route.last().y());
    }

    @Test
    void takesTheTunnelItMayTake() {
        int y = FLOOR - 32;
        for (Stance only : List.of(Stance.TUNNEL, Stance.FLAT)) {
            Physique body = giant().with(only == Stance.FLAT ? Stance.TUNNEL : Stance.FLAT, new Room(5, 5, 0, 5), 0);
            Route route = find(new TestLand().box(40, y, 0, 1, 2, 0, Blocks.AIR), body, 40, y, 0);
            assertTrue(route.arrives(), () -> told(route));
            assertEquals(only, route.last().stance());
        }
    }

    @Test
    void squeezesFlatThroughWhatIsVeryHard() {
        int y = FLOOR - 32;
        TestLand land = new TestLand().fill(20, y - 12, -20, 60, y + 14, 20, Blocks.OBSIDIAN).box(40, y, 0, 1, 2, 0, Blocks.AIR);
        Route route = find(land, giant(), 40, y, 0);
        assertTrue(route.arrives(), () -> told(route));
        assertEquals(Stance.FLAT, route.last().stance());
    }

    @Test
    void usesACaveThatIsThere() {
        int y = FLOOR - 24;
        // A way down that is wide enough, and a long cave from there
        TestLand land = new TestLand();
        for (int i = 0; i <= 24; i++) land.fill(6 + i, FLOOR - i, -4, 6 + i, FLOOR - i + 14, 4, Blocks.AIR);
        land.fill(30, y, -5, 66, y + 8, 5, Blocks.AIR);
        Route route = find(land, giant(), 60, y, 0);
        assertTrue(route.arrives(), () -> told(route));
        assertFalse(stances(route).contains(Stance.SHAFT), () -> told(route));
        assertFalse(stances(route).contains(Stance.TUNNEL), () -> told(route));
    }

    @Test
    void walksOnTheBottomOfALake() {
        TestLand land = new TestLand().fill(16, FLOOR - 20, -24, 80, FLOOR - 1, 24, Blocks.WATER);
        Route route = find(land, giant(), 50, FLOOR - 20, 0);
        assertTrue(route.arrives(), () -> told(route));
        assertEquals(FLOOR - 20, route.last().y());
        assertFalse(stances(route).contains(Stance.SHAFT), () -> told(route));
    }

    @Test
    void squeezesThroughAWallOfChests() {
        TestLand land = new TestLand().box(40, FLOOR, 0, 1, 3, 2, Blocks.CHEST);
        assertTrue(find(land, giant(), 40, FLOOR, 0).arrives());
    }

    @Test
    void doesNotGetThroughBedrock() {
        TestLand land = new TestLand().box(40, FLOOR, 0, 4, 8, 1, Blocks.BEDROCK);
        Route route = find(land, giant(), 40, FLOOR, 0);
        assertFalse(route.arrives(), () -> told(route));
        assertTrue(Math.abs(route.last().x() - 40) <= 14, () -> told(route));
    }

    @Test
    void goesTowardsWhatIsTooFarAwayToSee() {
        Survey survey = new TestLand().survey(0, FLOOR, 0, 60, FLOOR, 0, 20);
        Route route = RouteFinder.find(survey, giant(), new Trip(0, FLOOR, 0, Stance.UPRIGHT, false, 500, FLOOR, 40, 0, true, SHAFT_FROM, SHAFT_TO));
        assertFalse(route.arrives());
        assertTrue(route.last().x() > 55, () -> told(route));
    }

    @Test
    void breaksNothingWhenItMayNot() {
        TestLand land = new TestLand().fill(30, FLOOR, -24, 30, FLOOR + 20, 24, Blocks.COBBLESTONE);
        Survey survey = land.survey(0, FLOOR, 0, 60, FLOOR, 0, 44);
        Route route = RouteFinder.find(survey, giant(), new Trip(0, FLOOR, 0, Stance.UPRIGHT, false, 60, FLOOR, 0, 0, false, SHAFT_FROM, SHAFT_TO));
        assertTrue(route.arrives(), () -> told(route));
        assertTrue(route.steps().stream().filter(step -> step.x() == 30).allMatch(step -> Math.abs(step.z()) > 24), () -> told(route));
    }

    @Test
    void isQuickEnough() {
        // The worst that can happen: deep down in rock, and nothing to go by
        int y = FLOOR - 50;
        TestLand land = new TestLand().box(50, y, 30, 1, 2, 0, Blocks.AIR);
        Survey survey = land.survey(0, FLOOR, 0, 50, y, 30, 24);
        Trip trip = new Trip(0, FLOOR, 0, Stance.UPRIGHT, false, 50, y, 30, 0, true, SHAFT_FROM, SHAFT_TO);
        for (int i = 0; i < 5; i++) RouteFinder.find(survey, giant(), trip);
        long from = System.nanoTime();
        Route route = RouteFinder.find(survey, giant(), trip);
        double took = (System.nanoTime() - from) / 1e6;
        System.out.printf("the hardest way: %.0f ms, %d places, %.1f s to go%n", took, route.looked(), route.seconds());
        assertTrue(route.arrives(), () -> told(route));
        assertTrue(took < 400, "it took " + took + " ms");
    }
}
