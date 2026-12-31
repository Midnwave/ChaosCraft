package com.blockforge.chaoscraft.api.path;

import com.blockforge.chaoscraft.api.path.Physique.Room;
import com.blockforge.chaoscraft.api.path.Route.Step;
import com.blockforge.chaoscraft.api.path.RouteFinder.Trip;
import com.blockforge.chaoscraft.api.path.RouteFinderTest.Body;
import com.blockforge.chaoscraft.api.test.GameBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.LongStream;

import static com.blockforge.chaoscraft.api.path.TestLand.FLOOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Goes the ways it finds, block by block, and looks at how it gets there. */
class WalkerTest {
    private static final int MOST = 120, ASK = 20;
    /** The most blocks it may get on in one tick, so that it runs and does not jump about. */
    private static final double FARTHEST = 1.8;

    @BeforeAll
    static void loadBlocks() {
        GameBlocks.load();
    }

    /** What happened on the way to somebody. */
    private static final class Hunt {
        final TestLand land;
        final Walker walker;
        final Set<Stance> stances = EnumSet.noneOf(Stance.class);
        /** Seconds it took, or -1 when it never got there. */
        double seconds = -1;
        /** The most blocks in one tick, and the most of that that its legs did on the ground. */
        double farthest, longest;
        int mostAtOnce, bursts, leaps;
        /** Which way it had its face while it climbed. */
        final List<Float> climbed = new ArrayList<>();
        final List<String> diary = new ArrayList<>();

        /** @param most seconds to try */
        Hunt(TestLand land, Physique body, int x, int y, int z, double most) {
            this(land, body, new int[] {0, FLOOR, 0}, new int[] {x, y, z}, 0, most);
        }

        /** @param near how close it has to get */
        Hunt(TestLand land, Physique body, int[] from, int[] to, int near, double most) {
            this(land, body, from, Stance.UPRIGHT, to, near, most);
        }

        /** @param stance how it is there at the start */
        Hunt(TestLand land, Physique body, int[] from, Stance stance, int[] to, int near, double most) {
            this.land = land;
            int x = to[0], y = to[1], z = to[2];
            walker = new Walker(land, body, MOST);
            walker.place(from[0] + 0.5, from[1], from[2] + 0.5, 0, stance);
            for (int tick = 0; tick < most * 20; tick++) {
                if (!walker.isLeaping() && (tick % ASK == 0 || walker.isLost())) {
                    Survey survey = land.survey(walker.blockX(), walker.blockY(), walker.blockZ(), x, y, z, 24);
                    Route route = RouteFinder.find(survey, body, new Trip(walker.blockX(), walker.blockY(), walker.blockZ(), walker.stance(),
                            walker.isTearing(), x, y, z, near, true, true, 6, 14));
                    if (near > 0 && route.arrives() && route.isEmpty()) {
                        seconds = tick / 20.0;
                        assertTrue(walker.gets(x, y, z, near), () -> "it is there and does not get at them: " + String.join("\n", diary));
                        return;
                    }
                    walker.follow(route);
                }
                // Held somewhere on the way it breaks out. Close to somebody it is only their walls
                if (walker.held() >= 60 && Math.hypot(walker.x() - x, walker.z() - z) > 14) {
                    walker.burst(30);
                    bursts++;
                }
                land.tornNow = 0;
                walker.tick();
                mostAtOnce = Math.max(mostAtOnce, land.tornNow);
                if (walker.isLeaping()) leaps++;
                if (walker.isClimbing()) climbed.add(walker.yaw());
                farthest = Math.max(farthest, walker.went());
                if (!walker.isClimbing()) longest = Math.max(longest, walker.strode());
                stances.add(walker.stance());
                write(tick);
                if (near > 0) continue;
                Room room = body.room(walker.stance());
                if (x < room.low(walker.blockX()) || x > room.high(walker.blockX()) || z < room.low(walker.blockZ()) || z > room.high(walker.blockZ())
                        || y < walker.y() - 2 || y > walker.y() + room.reach() || walker.stance() == Stance.SHAFT) continue;
                seconds = (tick + 1) / 20.0;
                return;
            }
        }

        private String last = "";
        private double lastX, lastY, lastZ;

        /** Only when something else happens than before. */
        private void write(int tick) {
            String now = walker.stance() + (walker.isTearing() ? " tears" : walker.isFalling() ? " falls" : walker.isLeaping() ? " leaps" : "");
            if (now.equals(last) && Math.abs(walker.x() - lastX) + Math.abs(walker.y() - lastY) + Math.abs(walker.z() - lastZ) < 3) return;
            last = now;
            lastX = walker.x();
            lastY = walker.y();
            lastZ = walker.z();
            diary.add(String.format("%.1f s: %.1f %.1f %.1f %s", tick / 20.0, lastX, lastY, lastZ, now));
        }

        Hunt arrives(double least, double most) {
            assertTrue(seconds >= least && seconds <= most, () -> "it took " + seconds + " s: " + String.join("\n", diary));
            assertTrue(mostAtOnce <= MOST, () -> mostAtOnce + " blocks in one tick");
            assertTrue(farthest <= FARTHEST, () -> farthest + " blocks in one tick");
            return this;
        }
    }

    @ParameterizedTest
    @EnumSource
    void runsAsFastAsItCan(Body giant) {
        Hunt hunt = new Hunt(new TestLand(), giant.physique(), 60, FLOOR, 25, 20).arrives(3.4, 4.6);
        assertTrue(hunt.land.torn.isEmpty());
        assertEquals(Set.of(Stance.UPRIGHT), hunt.stances);
    }

    @ParameterizedTest
    @EnumSource
    void tearsIntoABox(Body giant) {
        double planks = new Hunt(new TestLand().box(40, FLOOR, 0, 1, 3, 2, Blocks.OAK_PLANKS), giant.physique(), 40, FLOOR, 0, 20).arrives(2.4, 5).seconds;
        double obsidian = new Hunt(new TestLand().box(40, FLOOR, 0, 1, 3, 2, Blocks.OBSIDIAN), giant.physique(), 40, FLOOR, 0, 40).arrives(4, 20).seconds;
        assertTrue(obsidian > planks + 1, () -> planks + " and " + obsidian);
    }

    @ParameterizedTest
    @EnumSource
    void digsDownAndCrawlsToThem(Body giant) {
        int y = FLOOR - 32;
        Hunt hunt = new Hunt(new TestLand().box(40, y, 0, 1, 2, 0, Blocks.AIR), giant.physique(), 40, y, 0, 40).arrives(5, 16);
        assertTrue(hunt.stances.contains(Stance.SHAFT));
        assertTrue(hunt.stances.contains(Stance.TUNNEL) || hunt.stances.contains(Stance.FLAT));
        // It gets at somebody who is up to two blocks below it
        assertEquals(y, hunt.walker.y(), 2);
    }

    @ParameterizedTest
    @EnumSource
    void digsLikeItMay(Body giant) {
        int y = FLOOR - 20;
        for (Stance only : List.of(Stance.TUNNEL, Stance.FLAT)) {
            Physique body = giant.physique().with(only == Stance.FLAT ? Stance.TUNNEL : Stance.FLAT, new Room(5, 5, 0, 5), 0);
            Hunt hunt = new Hunt(new TestLand().box(40, y, 0, 1, 2, 0, Blocks.AIR), body, 40, y, 0, 40).arrives(4, 16);
            assertTrue(hunt.stances.contains(only));
        }
    }

    /** It can turn up in the middle of the rock, with nothing around it that it has dug. */
    @ParameterizedTest
    @EnumSource
    void breaksOutOfTheRockItTurnsUpIn(Body giant) {
        int y = FLOOR - 20;
        for (Stance stance : List.of(Stance.TUNNEL, Stance.FLAT)) {
            Hunt hunt = new Hunt(new TestLand().box(11, y, 0, 1, 2, 0, Blocks.AIR), giant.physique(), new int[] {0, y, 0}, stance, new int[] {11, y, 0}, giant.near(), 10).arrives(0.1, 4);
            assertFalse(hunt.land.torn.isEmpty());
            // And somebody who has got away to the surface in the meantime
            new Hunt(new TestLand(), giant.physique(), new int[] {0, y, 0}, stance, new int[] {20, FLOOR, 5}, giant.near(), 20).arrives(1, 9);
        }
    }

    @ParameterizedTest
    @EnumSource
    void breaksNoChests(Body giant) {
        Hunt hunt = new Hunt(new TestLand().box(40, FLOOR, 0, 1, 3, 2, Blocks.CHEST), giant.physique(), 40, FLOOR, 0, 20).arrives(2.4, 9);
        assertTrue(hunt.land.torn.values().stream().noneMatch(state -> state.is(Blocks.CHEST)));
        assertFalse(hunt.land.refused.isEmpty(), "it never came through them");
    }

    @ParameterizedTest
    @EnumSource
    void doesNotBreakBedrock(Body giant) {
        Hunt hunt = new Hunt(new TestLand().box(40, FLOOR, 0, 4, 8, 1, Blocks.BEDROCK), giant.physique(), 40, FLOOR, 0, 12);
        assertEquals(-1, hunt.seconds);
        assertTrue(hunt.land.refused.stream().noneMatch(state -> state.is(Blocks.BEDROCK)), "it tried to");
    }

    @ParameterizedTest
    @EnumSource
    void walksOnTheBottomOfALake(Body giant) {
        Hunt hunt = new Hunt(new TestLand().fill(16, FLOOR - 20, -24, 80, FLOOR - 1, 24, Blocks.WATER), giant.physique(), 50, FLOOR - 20, 0, 20).arrives(3, 7);
        assertTrue(hunt.land.torn.isEmpty(), () -> hunt.land.torn.size() + " blocks were torn out");
    }

    @ParameterizedTest
    @EnumSource
    void runsOverHillsAndThroughTrees(Body giant) {
        TestLand hill = new TestLand();
        for (int x = 10; x < 50; x++) hill.fill(x, FLOOR, -40, x, FLOOR - 1 + Math.min(x - 9, 50 - x), 40, Blocks.DIRT);
        Hunt over = new Hunt(hill, giant.physique(), 60, FLOOR, 0, 20).arrives(3.4, 7);
        assertTrue(over.land.torn.isEmpty(), () -> over.land.torn.size() + " blocks of the hill were torn out: " + String.join("\n", over.diary));

        TestLand forest = new TestLand();
        for (int x = 8; x < 60; x += 5) {
            for (int z = -30; z <= 30; z += 5) forest.tree(x + (z & 1), z, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        }
        new Hunt(forest, giant.physique(), 60, FLOOR, 0, 30).arrives(3.4, 9);
    }

    /** It looks as fast as its legs are, so it would begin to run at every step up. */
    @Test
    void goesUpStepsWithoutRunning() {
        TestLand steps = new TestLand();
        for (int i = 1; i <= 3; i++) steps.fill(4 * i, FLOOR, -20, 40, FLOOR + 2 * i - 1, 20, Blocks.DIRT);
        double walks = 2.3;
        Physique body = RouteFinderTest.giant().with(Stance.UPRIGHT, new Room(5, 11, 3, 15), walks).with(Stance.FOURS, new Room(5, 6, 2, 3), walks / 2);
        Hunt hunt = new Hunt(steps, body, 18, FLOOR + 6, 0, 20).arrives(5, 12);
        assertEquals(walks / 20, hunt.longest, 0.001);
        assertTrue(hunt.farthest > 3 * hunt.longest, () -> "it never went up a step: " + String.join("\n", hunt.diary));
    }

    /** Somebody who runs through a wood is not any safer than in a field: it is just as fast there, and the trees in its way are gone. */
    @ParameterizedTest
    @EnumSource
    void ripsThroughADenseForest(Body giant) {
        double field = new Hunt(new TestLand(), giant.physique(), 60, FLOOR, 0, 20).arrives(3, 4.2).seconds;
        Hunt wood = new Hunt(new TestLand(TestLand.SOFT_TREES).forest(8, -40, 100, 40), giant.physique(), 60, FLOOR, 0, 20);
        assertEquals(field, wood.seconds, 0.11, () -> String.join("\n", wood.diary));
        assertTrue(wood.mostAtOnce <= MOST && wood.farthest <= FARTHEST);
        Room room = giant.physique().room(Stance.UPRIGHT);
        for (int x = 0; x < 58; x++) {
            for (int y = FLOOR + room.clear(); y < FLOOR + room.height(); y++) {
                for (int z = room.low(0); z <= room.high(0); z++) assertTrue(wood.land.at(x, y, z).isAir(), "something still stands at " + x + " " + y + " " + z);
            }
        }
        // In between them it is still a wood
        assertTrue(wood.land.at(40, FLOOR + 1, 16).is(Blocks.OAK_LOG));
    }

    /**
     * Runs from 0 0 towards a place in a straight line.
     *
     * @param ends how far it gets, give or take two blocks
     * @return how many ticks that took
     */
    private static int runsStraight(TestLand land, Body giant, double toX, double toZ, double ends) {
        return runsStraight(land, giant, Stance.UPRIGHT, toX, toZ, ends);
    }

    private static int runsStraight(TestLand land, Body giant, Stance stance, double toX, double toZ, double ends) {
        Walker walker = new Walker(land, giant.physique(), MOST);
        walker.place(0.5, FLOOR, 0.5, 0, stance);
        Route way = walker.straight(toX, toZ);
        assertEquals(ends, Math.hypot(way.last().x(), way.last().z()), 2, "it ends somewhere else");
        walker.follow(way);
        double whole = Math.hypot(toX - 0.5, toZ - 0.5);
        int ticks = 0;
        for (; ticks < 300 && !walker.isThere(); ticks++) {
            land.tornNow = 0;
            walker.tick();
            double off = Math.abs((walker.x() - 0.5) * (toZ - 0.5) - (walker.z() - 0.5) * (toX - 0.5)) / whole;
            assertTrue(off < 1 && !walker.isLost(), () -> "it is " + off + " blocks beside the line at " + walker.x() + " " + walker.y() + " " + walker.z());
        }
        assertTrue(walker.isThere(), "it does not get there");
        assertEquals(stance, walker.stance());
        return ticks;
    }

    /** Whoever sees which way it runs has to be able to count on that. */
    @ParameterizedTest
    @EnumSource
    void runsInAStraightLineOverUnevenGround(Body giant) {
        for (double angle = 0; angle < 360; angle += 25) {
            double x = 0.5 + 40 * Math.cos(Math.toRadians(angle)), z = 0.5 + 40 * Math.sin(Math.toRadians(angle));
            TestLand field = new TestLand(), rough = new TestLand();
            assertEquals(48, runsStraight(field, giant, x, z, 40), 5);
            assertTrue(field.torn.isEmpty());
            // Bumps and hollows everywhere, up to three blocks high and as many deep
            for (int cx = -50; cx <= 50; cx++) {
                for (int cz = -50; cz <= 50; cz++) {
                    if (Math.abs(cx) < 4 && Math.abs(cz) < 4) continue;
                    int high = (int) Math.round(3 * Math.sin(cx / 5.0) * Math.cos(cz / 4.0));
                    if (high > 0) rough.fill(cx, FLOOR, cz, cx, FLOOR + high - 1, cz, Blocks.STONE);
                    else if (high < 0) rough.fill(cx, FLOOR + high, cz, cx, FLOOR - 1, cz, Blocks.AIR);
                }
            }
            int ticks = runsStraight(rough, giant, x, z, 40);
            assertTrue(ticks < 75, () -> "it takes " + ticks + " ticks for that");
            // Its feet may only take something off the edges
            assertTrue(rough.torn.size() < 40, () -> "it digs itself in: " + rough.torn.size() + " blocks were torn out");
            // On all fours as well, and only slower
            assertEquals(69, runsStraight(new TestLand(), giant, Stance.FOURS, x, z, 40), 5);
            assertTrue(runsStraight(rough, giant, Stance.FOURS, x, z, 40) < 100);
        }
        TestLand wood = new TestLand(TestLand.SOFT_TREES).forest(8, -40, 60, 40);
        assertEquals(runsStraight(new TestLand(), giant, 50.5, 10.5, 51), runsStraight(wood, giant, 50.5, 10.5, 51), 2);
    }

    /** It does not go around anything then, so it ends there. */
    @ParameterizedTest
    @EnumSource
    void runsStraightOnUntilSomethingIsInItsWay(Body giant) {
        // A hollow it is over before it falls, and one that is too wide
        runsStraight(new TestLand().fill(20, FLOOR - 30, -80, 22, FLOOR - 1, 80, Blocks.AIR), giant, 40.5, 0.5, 40);
        runsStraight(new TestLand().fill(20, FLOOR - 30, -80, 30, FLOOR - 1, 80, Blocks.AIR), giant, 40.5, 0.5, 19);
        for (Block block : List.of(Blocks.STONE_BRICKS, Blocks.CHEST, Blocks.BEDROCK, Blocks.OBSIDIAN)) {
            runsStraight(new TestLand().fill(22, FLOOR, -20, 25, FLOOR + 14, 20, block), giant, 40.5, 0.5, 20);
        }
        // Along the bottom of a lake
        TestLand lake = new TestLand();
        for (int x = 10; x <= 60; x++) lake.fill(x, FLOOR - Math.min(x - 9, 12), -20, x, FLOOR - 1, 20, Blocks.WATER);
        runsStraight(lake, giant, 40.5, 0.5, 40);
        assertTrue(lake.torn.isEmpty());
        // And nowhere from within the ground
        Walker walker = new Walker(new TestLand(), giant.physique(), MOST);
        walker.place(0.5, FLOOR - 20, 0.5, 0, Stance.TUNNEL);
        assertTrue(walker.straight(40.5, 0.5).isEmpty());
    }

    @ParameterizedTest
    @EnumSource
    void climbsACliff(Body giant) {
        TestLand cliff = new TestLand().fill(30, FLOOR, -60, 90, FLOOR + 24, 60, Blocks.STONE);
        Hunt hunt = new Hunt(cliff, giant.physique(), 60, FLOOR + 25, 0, 30).arrives(5, 14);
        assertEquals(FLOOR + 25, hunt.walker.y(), 0.6);
        facesTheWall(hunt, -90);
        // From the other three sides
        facesTheWall(new Hunt(new TestLand().fill(-90, FLOOR, -60, -30, FLOOR + 24, 60, Blocks.STONE), giant.physique(), -60, FLOOR + 25, 0, 30).arrives(5, 14), 90);
        facesTheWall(new Hunt(new TestLand().fill(-60, FLOOR, 30, 60, FLOOR + 24, 90, Blocks.STONE), giant.physique(), 0, FLOOR + 25, 60, 30).arrives(5, 14), 0);
        facesTheWall(new Hunt(new TestLand().fill(-60, FLOOR, -90, 60, FLOOR + 24, -30, Blocks.STONE), giant.physique(), 0, FLOOR + 25, -60, 30).arrives(5, 14), 180);
    }

    /** Once it is on it, it does not climb backwards or sideways. */
    private static void facesTheWall(Hunt hunt, float wall) {
        assertTrue(hunt.climbed.size() > 30, () -> "it hardly climbed: " + String.join("\n", hunt.diary));
        for (float yaw : hunt.climbed.subList(10, hunt.climbed.size())) {
            assertEquals(1, Math.cos(Math.toRadians(yaw - wall)), 0.01, () -> "it faces " + yaw + " on a wall at " + wall);
        }
    }

    @Test
    void fallsWhenTheGroundIsGone() {
        TestLand land = new TestLand();
        Walker walker = new Walker(land, RouteFinderTest.giant(), MOST);
        walker.place(0.5, FLOOR, 0.5, 0, Stance.UPRIGHT);
        for (int i = 0; i < 20; i++) walker.tick();
        assertEquals(FLOOR, walker.y());
        land.fill(-4, FLOOR - 30, -4, 4, FLOOR - 1, 4, Blocks.AIR);
        Set<Double> heights = new HashSet<>();
        for (int i = 0; i < 80; i++) {
            walker.tick();
            heights.add(walker.y());
        }
        assertEquals(FLOOR - 30, walker.y());
        assertTrue(heights.size() > 15, "it did not fall, it was suddenly there");
    }

    @ParameterizedTest
    @EnumSource
    void getsOutOfWhatIsPutAroundIt(Body giant) {
        // Webs, water, pistons and bars around it, and it is on its way within seconds
        for (Block block : List.of(Blocks.COBWEB, Blocks.IRON_BARS, Blocks.OBSIDIAN, Blocks.WATER, Blocks.SLIME_BLOCK)) {
            TestLand land = new TestLand().fill(-6, FLOOR, -6, 6, FLOOR + 14, 6, block).fill(-2, FLOOR, -2, 2, FLOOR + 11, 2, Blocks.AIR);
            Hunt hunt = new Hunt(land, giant.physique(), 40, FLOOR, 0, 60);
            // Nothing is as hard as obsidian. It either works its way out of that or breaks out all at once
            boolean hard = block == Blocks.OBSIDIAN;
            assertTrue(hunt.seconds >= 2 && hunt.seconds <= (hard ? 12 : 9), () -> block + " held it for " + hunt.seconds + " s with " + hunt.bursts + " bursts: " + String.join("\n", hunt.diary));
            assertTrue(hunt.bursts <= (hard ? 1 : 0), () -> block + ": " + String.join("\n", hunt.diary));
        }
    }

    @ParameterizedTest
    @EnumSource
    void leapsOverAGap(Body giant) {
        Hunt hunt = new Hunt(new TestLand().fill(30, FLOOR - 40, -80, 34, FLOOR - 1, 80, Blocks.AIR), giant.physique(), 60, FLOOR, 0, 20).arrives(3.2, 4.4);
        // It is in the air for as long as it takes, and not suddenly on the other side
        assertTrue(hunt.leaps > 3, () -> hunt.leaps + " ticks: " + String.join("\n", hunt.diary));
        assertTrue(hunt.land.torn.isEmpty());
    }

    /** It can begin a leap from much higher up than it was meant to, like from the edge of a cliff. */
    @ParameterizedTest
    @EnumSource
    void neverLeapsDownInNoTime(Body giant) {
        Walker walker = new Walker(new TestLand(), giant.physique(), MOST);
        walker.place(0.5, FLOOR + 12, 0.5, 0, Stance.UPRIGHT);
        walker.follow(new Route(List.of(new Step(-3, FLOOR + 12, 0, Stance.UPRIGHT, false), new Step(3, FLOOR, 0, Stance.UPRIGHT, true)), true, 1, 0));
        double farthest = 0;
        for (int i = 0; i < 60 && !walker.isThere(); i++) {
            walker.tick();
            farthest = Math.max(farthest, walker.went());
        }
        assertEquals(FLOOR, walker.y(), 0.01, "it is not down there");
        assertTrue(farthest <= FARTHEST, farthest + " blocks in one tick");
    }

    @ParameterizedTest
    @EnumSource
    void climbsAThickTower(Body giant) {
        int top = FLOOR + 60;
        Hunt hunt = new Hunt(new TestLand().fill(38, FLOOR, -2, 42, top - 1, 2, Blocks.STONE_BRICKS), giant.physique(), 40, top, 0, 30).arrives(6, 14);
        assertTrue(hunt.walker.y() > top - 16);
    }

    /** It strikes at somebody on top of a tower while it hangs on the side of it, so it has to turn to them and not back to the wall. */
    @Test
    void turnsToSomebodyWhileItHangsOnAWall() {
        TestLand land = new TestLand().fill(3, FLOOR, -20, 20, FLOOR + 40, 20, Blocks.STONE_BRICKS);
        Walker walker = new Walker(land, RouteFinderTest.giant(), MOST);
        walker.place(0.5, FLOOR + 15, 0.5, 0, Stance.UPRIGHT);
        for (int i = 0; i < 20; i++) walker.tick();
        assertTrue(walker.isClimbing() && walker.y() == FLOOR + 15, "it does not hold on to the wall");
        assertEquals(-90, walker.yaw(), 0.1, "it has the wall in front of it");
        for (int i = 0; i < 10; i++) {
            walker.turnTo(-10, 0.5);
            walker.tick();
        }
        assertEquals(1, Math.cos(Math.toRadians(walker.yaw() - 90)), 0.001, () -> "it turns back to the wall: " + walker.yaw());
        // In the middle of an attack nobody tells it that any more, and it still keeps looking there
        for (int i = 0; i < 20; i++) walker.stay();
        assertEquals(1, Math.cos(Math.toRadians(walker.yaw() - 90)), 0.001, () -> "it turns back to the wall while it strikes: " + walker.yaw());
        for (int i = 0; i < 20; i++) walker.tick();
        assertEquals(1, Math.cos(Math.toRadians(walker.yaw() + 90)), 0.001, () -> "it never turns back to the wall: " + walker.yaw());
        assertEquals(FLOOR + 15, walker.y());
    }

    @Test
    void fallsIntoAPitThatOpensInFrontOfIt() {
        TestLand land = new TestLand();
        Walker walker = new Walker(land, RouteFinderTest.giant(), MOST);
        walker.place(0.5, FLOOR, 0.5, 0, Stance.UPRIGHT);
        walker.follow(RouteFinder.find(land.survey(0, FLOOR, 0, 60, FLOOR, 0, 24), RouteFinderTest.giant(),
                new Trip(0, FLOOR, 0, Stance.UPRIGHT, false, 60, FLOOR, 0, 0, true, true, 6, 14)));
        for (int i = 0; i < 10; i++) walker.tick();
        land.fill(14, FLOOR - 20, -20, 44, FLOOR - 1, 20, Blocks.AIR);
        for (int i = 0; i < 60 && !walker.isLost(); i++) walker.tick();
        assertTrue(walker.isLost() && walker.x() > 14 && walker.x() < 22, () -> "it went on in the air until " + walker.x());
        for (int i = 0; i < 40; i++) walker.tick();
        assertEquals(FLOOR - 20, walker.y());
    }

    @Test
    void getsAtThemOnlyWithNothingInBetween() {
        TestLand land = new TestLand().fill(5, FLOOR, -3, 5, FLOOR + 3, 3, Blocks.OAK_PLANKS);
        Walker walker = new Walker(land, RouteFinderTest.giant(), MOST);
        walker.place(0.5, FLOOR, 0.5, 0, Stance.UPRIGHT);
        assertTrue(walker.gets(-5, FLOOR, 0, 3) && walker.gets(4, FLOOR, 2, 3) && walker.gets(0, FLOOR + 15, 0, 3));
        assertFalse(walker.gets(-6, FLOOR, 0, 3), "that is too far away");
        assertFalse(walker.gets(0, FLOOR + 16, 0, 3), "that is too high up");
        assertFalse(walker.gets(0, FLOOR - 3, 0, 3), "they are under the ground");
        assertFalse(walker.gets(6, FLOOR, 0, 4), "there is a wall in between");
        land.fill(5, FLOOR, 0, 5, FLOOR + 1, 0, Blocks.AIR);
        assertTrue(walker.gets(6, FLOOR, 0, 4), "it has a hole now");
    }

    /** Nobody thought these up: hills, cliffs, caves, lakes, trees, houses and pits, and somebody hidden there. */
    @ParameterizedTest
    @EnumSource
    void findsEverybodyInTheWild(Body giant) {
        List<String> failed = LongStream.range(0, 48).parallel().mapToObj(number -> {
            WildLand land = new WildLand(number);
            int[] somebody = land.hide(), from = land.awayFrom(somebody, 30);
            Hunt hunt = new Hunt(land, giant.physique(), from, somebody, giant.near(), 30);
            return hunt.seconds >= 0 && hunt.mostAtOnce <= MOST && hunt.farthest <= FARTHEST ? null
                    : number + ": " + hunt.seconds + " s, " + hunt.mostAtOnce + " blocks at once, " + hunt.farthest + " blocks far in one tick\n" + String.join("\n", hunt.diary);
        }).filter(Objects::nonNull).toList();
        assertTrue(failed.isEmpty(), () -> failed.size() + " were not found:\n" + failed.getFirst());
    }

    @Test
    void looksWhereItGoes() {
        // Slanted over hills, where the grid makes a corner every two blocks
        TestLand hill = new TestLand();
        for (int x = 10; x < 50; x++) hill.fill(x, FLOOR, -40, x, FLOOR - 1 + Math.min(x - 9, 50 - x), 60, Blocks.DIRT);
        Walker walker = new Walker(hill, RouteFinderTest.giant(), MOST);
        walker.place(0.5, FLOOR, 0.5, -70, Stance.UPRIGHT);
        walker.follow(RouteFinder.find(hill.survey(0, FLOOR, 0, 60, FLOOR, 22, 24), RouteFinderTest.giant(),
                new Trip(0, FLOOR, 0, Stance.UPRIGHT, false, 60, FLOOR, 22, 0, true, true, 6, 14)));
        double turned = 0;
        int ticks = 0;
        for (; ticks < 200 && !walker.isThere(); ticks++) {
            float was = walker.yaw();
            walker.tick();
            turned += Math.abs(walker.yaw() - was);
        }
        double all = turned;
        assertTrue(walker.isThere());
        assertTrue(all < 220, () -> "it turned by " + all + " degrees on the way");
    }
}
