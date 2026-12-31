package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Ground;
import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.api.path.Walker;
import com.blockforge.chaoscraft.api.test.GameBlocks;
import com.blockforge.chaoscraft.modes.bloodnight.Giant.Spot;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Move;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import com.blockforge.chaoscraft.modes.bloodnight.Melee.Kind;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Its claws, its feet and its jaws, out in the open where nothing is in the way. */
class MeleeTest {
    private static final double WIDE = 0.3, TALL = 1.8, TICK = 0.05;
    /** How fast players sprint, in blocks a second, and how long they need to see what is coming, in seconds. */
    private static final double SPRINTS = 5.6, SEES = 0.2;
    private static final int FLOOR = 64;

    private static final Map<Pose, Move> MOVES = GiantMoves.read();
    /** Only there when the blocks of the game are. */
    private static Toughness toughness;

    /** Nothing but a floor. */
    private static final Ground OPEN = new Ground() {
        @Override
        public long cell(int x, int y, int z) {
            return toughness.of((y < FLOOR ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        }

        @Override
        public boolean tear(int x, int y, int z) {
            return true;
        }
    };

    @BeforeAll
    static void load() {
        GameBlocks.load();
        toughness = new Toughness(Map.of());
    }

    private static Kind kind(String id) {
        return Melee.KINDS.stream().filter(kind -> kind.id().equals(id)).findFirst().orElseThrow();
    }

    private static Walker walker(Stance stance) {
        Walker walker = new Walker(OPEN, Gait.HUNT.physique(setting -> setting.field().fallback()), 1);
        walker.place(0.5, FLOOR, 0.5, 0, stance);
        return walker;
    }

    private static Aim aim(Stance stance, double far, double up) {
        return new Aim(new Spot(0, up, far), stance, stance == Stance.UPRIGHT || stance == Stance.FOURS, true, true, true, true, false);
    }

    /** When it hits somebody who does that, in seconds, or -1 when it does not. */
    private static double hits(Kind kind, double up, Moves who) {
        for (Blow blow : MOVES.get(kind.pose()).blows()) {
            for (double now = 0; now < 3; now += TICK) {
                double[] at = who.at(now);
                if (blow.hits(now - TICK, now, at[0], up, at[1], WIDE, TALL)) return now;
            }
        }
        return -1;
    }

    /** Where somebody is after so many seconds: to its right and ahead of it. */
    private interface Moves {
        double[] at(double seconds);
    }

    /** Whoever it can get at it can also do something to, at the latest when it has come a little closer. */
    @ParameterizedTest
    @EnumSource(value = Stance.class, names = {"UPRIGHT", "FOURS", "TUNNEL", "FLAT"})
    void thereIsAlwaysSomethingItCanDo(Stance stance) {
        Walker walker = walker(stance);
        int reached = 0, atOnce = 0;
        for (int near : new int[] {Giant.NEAR, 1}) {
            for (int dx = -14; dx <= 14; dx++) {
                for (int dz = -14; dz <= 14; dz++) {
                    for (int up = -3; up <= 17; up++) {
                        if (!walker.gets(dx, FLOOR + up, dz, near)) continue;
                        double far = Math.hypot(dx, dz);
                        Aim aim = aim(stance, far, up);
                        boolean fits = Melee.KINDS.stream().anyMatch(kind -> kind.fits().test(aim));
                        if (near == 1) {
                            assertTrue(fits, "it can do nothing to somebody " + far + " blocks away and " + up + " above it, when it is " + stance);
                            continue;
                        }
                        reached++;
                        if (fits) atOnce++;
                    }
                }
            }
        }
        assertTrue(reached > 100);
        assertTrue(atOnce >= 0.8 * reached, "only " + atOnce + " of " + reached + " places are good enough when it is " + stance);
    }

    /** What it picks for a place also hits whoever stands still there. */
    @Test
    void whatFitsHits() {
        for (Kind kind : Melee.KINDS) {
            int tried = 0;
            for (Stance stance : new Stance[] {Stance.UPRIGHT, Stance.FOURS, Stance.TUNNEL, Stance.FLAT}) {
                for (double far = 0; far <= 13; far += 0.25) {
                    for (double up = -3; up <= 16; up += 0.25) {
                        if (!kind.fits().test(aim(stance, far, up))) continue;
                        tried++;
                        double ahead = far;
                        assertTrue(hits(kind, up, now -> new double[] {0, ahead}) >= 0, kind.id() + " misses somebody " + far + " blocks away and " + up + " above its feet");
                    }
                }
            }
            assertTrue(tried > 20, kind.id() + " hardly ever fits");
        }
    }

    /** It turns to somebody for a moment, and has to be done with that before it hits. */
    @Test
    void itDoesNotTurnWhileItHits() {
        for (Kind kind : Melee.KINDS) for (Blow blow : MOVES.get(kind.pose()).blows()) assertTrue(kind.aims() < blow.from(), kind.id() + " still turns while it hits");
    }

    /** It goes still before it bites. Whoever runs to the side right then gets away, and whoever stays where they are does not. */
    @Test
    void whoeverStepsAsideIsNotBitten() {
        Kind bite = kind("bite");
        assertTrue(hits(bite, 0, now -> new double[] {0, 6.3}) > 0);
        for (double far = 4.4; far <= 8.2; far += 0.2) {
            double ahead = far;
            double when = hits(bite, 0, now -> new double[] {SPRINTS * Math.max(0, now - bite.aims() - SEES), ahead});
            assertEquals(-1, when, "it bites somebody who runs away from " + far + " blocks ahead of it");
        }
        // Going straight back is no good
        assertTrue(hits(bite, 0, now -> new double[] {0, 5 + SPRINTS / 2 * Math.max(0, now - bite.aims() - SEES)}) > 0);
    }

    /** Whoever is under it when it lifts its foot still gets out, when they run at once. */
    @Test
    void thereIsTimeToGetOutFromUnderIt() {
        Kind stomp = kind("stomp");
        assertTrue(hits(stomp, 0, now -> new double[] {0, 1.5}) > 0);
        for (int aside = 0; aside < 360; aside += 15) {
            double x = Math.sin(Math.toRadians(aside)), z = Math.cos(Math.toRadians(aside));
            double when = hits(stomp, 0, now -> {
                double far = 2 + SPRINTS * Math.max(0, now - SEES);
                return new double[] {far * x, far * z};
            });
            assertEquals(-1, when, "it steps on somebody who runs away to " + aside + " degrees");
        }
    }

    /** Behind something firm nobody is hit, so where a hit comes from has to be on their side of it. */
    @Test
    void whereItComesFrom() {
        for (Kind kind : Melee.KINDS) {
            Spot from = kind.from().apply(new Spot(3, 0, 6));
            assertTrue(from.right() > 0 && from.ahead() > 0 && from.far() < 6.7, kind.id() + " comes from " + from);
            assertTrue(from.up() > 0 && from.up() < 12, kind.id() + " comes from " + from);
        }
        assertEquals(3.2, Melee.ABOVE.apply(new Spot(0, 0, 0)).up(), 1e-9);
    }

    /** Chests and the like never break, so if they stopped it a room made of them would be the safest place there is. */
    @Test
    void nobodyIsSafeBehindWhatNeverBreaks() {
        for (Block block : List.of(Blocks.CHEST, Blocks.BARREL, Blocks.FURNACE, Blocks.SHULKER_BOX, Blocks.WATER, Blocks.TORCH, Blocks.AIR)) {
            assertFalse(Giant.stops(block.defaultBlockState(), toughness), block + " stops it");
        }
        for (Block block : List.of(Blocks.STONE, Blocks.OAK_PLANKS, Blocks.OBSIDIAN, Blocks.GLASS, Blocks.OAK_DOOR, Blocks.BEDROCK)) {
            assertTrue(Giant.stops(block.defaultBlockState(), toughness), block + " does not stop it");
        }
        assertFalse(Giant.stops(null, toughness));
    }

    @Test
    void theyAreAllDifferent() {
        List<Pose> poses = Melee.KINDS.stream().map(Kind::pose).toList();
        assertEquals(poses.size(), poses.stream().distinct().count());
        assertEquals(Melee.KINDS.size(), Melee.KINDS.stream().map(Kind::answer).distinct().count());
    }
}
