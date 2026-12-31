package com.blockforge.chaoscraft.api.path;

import com.blockforge.chaoscraft.api.test.GameBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** One number for each block, and what many of them add up to. */
class ToughnessTest {
    private static Toughness toughness;

    @BeforeAll
    static void loadBlocks() {
        GameBlocks.load();
        toughness = new Toughness(Map.of(Blocks.OAK_LOG, 0.0, Blocks.GLASS, 0.0), true);
    }

    private static long of(Block block) {
        return toughness.of(block.defaultBlockState());
    }

    @Test
    void knowsWhatIsInTheWay() {
        assertEquals(0, of(Blocks.AIR));
        assertTrue(Toughness.wet(of(Blocks.WATER)) && Toughness.wet(of(Blocks.LAVA)) && !Toughness.wet(of(Blocks.STONE)) && !Toughness.wet(0));
        assertTrue(Toughness.open(of(Blocks.WATER)) && Toughness.work(of(Blocks.WATER)) == 0 && Toughness.firm(of(Blocks.WATER)) == 0 && !Toughness.soft(of(Blocks.WATER)));
        assertEquals(Toughness.STONE, Toughness.work(of(Blocks.STONE)));
        assertEquals(1, Toughness.firm(of(Blocks.STONE)));
        assertFalse(Toughness.blocked(of(Blocks.STONE)) || Toughness.soft(of(Blocks.STONE)));
        assertTrue(Toughness.blocked(of(Blocks.BEDROCK)) && Toughness.blocked(toughness.of(null)));
        assertTrue(Toughness.work(of(Blocks.OBSIDIAN)) > 20 * Toughness.STONE);
    }

    /** It goes right through that, so it is no work, nothing to stand on and nothing to hold on to. */
    @Test
    void knowsWhatIsSoft() {
        for (Block block : new Block[] {Blocks.OAK_LOG, Blocks.GLASS, Blocks.CACTUS, Blocks.BAMBOO, Blocks.MUSHROOM_STEM}) {
            long cell = of(block);
            assertTrue(Toughness.soft(cell) && Toughness.open(cell), block::toString);
            assertEquals(0, Toughness.work(cell) + Toughness.firm(cell), block::toString);
            assertFalse(Toughness.blocked(cell), block::toString);
        }
        // Only when it may
        assertTrue(Toughness.work(new Toughness(Map.of(Blocks.OAK_LOG, 0.0)).of(Blocks.OAK_LOG.defaultBlockState())) > 0);
    }

    /** A way that leaves the part that was looked at would go on forever. */
    @Test
    void nobodyGetsOutOfWhatWasLookedAt() {
        for (TestLand land : new TestLand[] {new TestLand(), new TestLand(TestLand.SOFT_TREES).forest(-8, -8, 8, 8)}) {
            Survey survey = land.survey(0, TestLand.FLOOR, 0, 0, TestLand.FLOOR, 0, 8);
            long inside = survey.in(-1, TestLand.FLOOR - 3, -1, 1, TestLand.FLOOR - 1, 1);
            for (long out : new long[] {survey.in(-9, 70, 0, 0, 72, 0), survey.in(0, 70, 0, 9, 72, 0), survey.in(0, 70, 0, 0, 200, 0), survey.in(0, 70, -9, 0, 72, 9)}) {
                // The sides of something big and three times its legs, less what it has around it already
                for (int times = 1; times <= 4; times++) assertTrue(Toughness.blocked(times * out) && Toughness.blocked(times * (out - inside)) && !Toughness.open(times * out), times + " times");
                assertFalse(Toughness.soft(out));
                assertEquals(0, Toughness.firm(out), "nobody can stand there");
            }
        }
    }

    /** Everything around something big is added up, also in the middle of a wood. */
    @Test
    void manyOfThemAddUp() {
        for (int trees = 1; trees < 100_000; trees = trees * 3 + 1) {
            long all = trees * of(Blocks.OAK_LOG);
            assertTrue(Toughness.open(all) && !Toughness.blocked(all) && Toughness.work(all) == 0 && Toughness.firm(all) == 0, trees + " trees");
            all += 7 * of(Blocks.STONE);
            assertFalse(Toughness.open(all) || Toughness.blocked(all), trees + " trees and stone");
            assertEquals(7 * Toughness.STONE, Toughness.work(all));
            assertEquals(7, Toughness.firm(all));
            assertTrue(Toughness.blocked(all + of(Blocks.BEDROCK)), trees + " trees and bedrock");
        }
    }
}