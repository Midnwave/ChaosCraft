package com.blockforge.chaoscraft.api.terrain;

import com.blockforge.chaoscraft.api.test.GameBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.function.IntBinaryOperator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeightsTest {
    private static final int BOTTOM = -64, TOP = 319;

    @BeforeAll
    static void load() {
        GameBlocks.load();
    }

    /** Stone up to a height that is a little different in each column, and on some of it there is a tree or water. */
    private static BlockState land(int x, int y, int z) {
        int ground = ground(x, z);
        if (y <= ground) return Blocks.STONE.defaultBlockState();
        if (x == 3 && y <= ground + 4) return Blocks.OAK_LEAVES.defaultBlockState();
        if (x == 5 && y <= ground + 1) return Blocks.SHORT_GRASS.defaultBlockState();
        return Blocks.AIR.defaultBlockState();
    }

    private static int ground(int x, int z) {
        return 100 + (x + z) % 7;
    }

    private static int surface(int x, int z) {
        return ground(x, z) + (x == 3 ? 4 : x == 5 ? 1 : 0);
    }

    private static boolean surfaceIsWrong(Heights.Blocks blocks, IntBinaryOperator table, int filled) {
        return Heights.isWrong(blocks, table, Heightmap.Types.WORLD_SURFACE.isOpaque(), BOTTOM, TOP, filled);
    }

    private static boolean groundIsWrong(IntBinaryOperator table) {
        return Heights.isWrong(HeightsTest::land, table, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES.isOpaque(), BOTTOM, TOP, BOTTOM);
    }

    @Test
    void aTableThatIsRightIsLeftAlone() {
        assertFalse(surfaceIsWrong(HeightsTest::land, HeightsTest::surface, 96));
        assertFalse(groundIsWrong(HeightsTest::ground));
    }

    /** What an edit has left behind near the spawn: the top of a part of the chunk that is all air. */
    @Test
    void groundUpInTheAirIsWrong() {
        assertTrue(surfaceIsWrong(HeightsTest::land, (x, z) -> 223, 96));
        assertTrue(groundIsWrong((x, z) -> 223));
        assertTrue(groundIsWrong((x, z) -> x == 9 && z == 15 ? 223 : ground(x, z)), "a single column");
        assertTrue(groundIsWrong((x, z) -> 400));
    }

    @Test
    void groundUnderOtherBlocksIsWrong() {
        assertTrue(surfaceIsWrong(HeightsTest::land, HeightsTest::ground, 96), "leaves and grass on it");
        assertTrue(groundIsWrong((x, z) -> x == 0 && z == 0 ? 60 : ground(x, z)));
        assertTrue(groundIsWrong((x, z) -> BOTTOM - 1 + (x == 2 ? 1 : 0)));
    }

    /** Something that floats is not right above any ground, but it is in a part of the chunk that the table says is empty. */
    @Test
    void somethingThatFloatsAboveEverythingIsNotForgotten() {
        Heights.Blocks blocks = (x, y, z) -> y == 200 ? Blocks.GLASS.defaultBlockState() : land(x, y, z);
        assertTrue(surfaceIsWrong(blocks, HeightsTest::surface, 192));
        assertFalse(surfaceIsWrong(blocks, (x, z) -> 200, 192));
    }

    @Test
    void anEmptyChunkIsFine() {
        Heights.Blocks nothing = (x, y, z) -> Blocks.AIR.defaultBlockState();
        assertFalse(surfaceIsWrong(nothing, (x, z) -> BOTTOM - 1, BOTTOM));
        assertTrue(surfaceIsWrong(nothing, (x, z) -> 223, BOTTOM));
    }

    @Test
    void blocksUpToTheTopOfTheWorldAreFine() {
        Heights.Blocks full = (x, y, z) -> Blocks.STONE.defaultBlockState();
        assertFalse(surfaceIsWrong(full, (x, z) -> TOP, 304));
    }
}
