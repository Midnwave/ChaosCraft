package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.test.GameBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.blockforge.chaoscraft.modes.bloodnight.Ground.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** What is loud to step on, and what is not. */
class GroundTest {
    @BeforeAll
    static void blocks() {
        GameBlocks.load();
    }

    /** @param in what their feet are in @param below and what is under that */
    private static Ground on(Block in, Block below) {
        return Ground.of(Ground.stepped(in.defaultBlockState(), below.defaultBlockState()));
    }

    private static void all(Ground ground, List<Block> blocks) {
        for (Block block : blocks) assertEquals(ground, on(Blocks.AIR, block), block.toString());
    }

    @Test
    void someBlocksCreakAndSomeAreSoft() {
        all(LOUD, List.of(Blocks.OAK_PLANKS, Blocks.OAK_LOG, Blocks.BAMBOO_PLANKS, Blocks.CRIMSON_PLANKS, Blocks.CHERRY_PLANKS, Blocks.GRAVEL, Blocks.IRON_BLOCK, Blocks.GLASS, Blocks.ICE, Blocks.PACKED_ICE,
                Blocks.BLUE_ICE, Blocks.BONE_BLOCK, Blocks.AMETHYST_BLOCK, Blocks.NETHERITE_BLOCK));
        all(QUIET, List.of(Blocks.MOSS_BLOCK, Blocks.MUD, Blocks.SNOW_BLOCK, Blocks.SAND, Blocks.RED_SAND, Blocks.SOUL_SAND));
        // Some of these sound like gravel to the game
        all(USUAL, List.of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.CLAY, Blocks.DIRT_PATH, Blocks.STONE, Blocks.DEEPSLATE, Blocks.AIR));
    }

    @Test
    void whatLiesOnTheGroundCounts() {
        assertEquals(QUIET, on(Blocks.MOSS_CARPET, Blocks.OAK_PLANKS));
        assertEquals(QUIET, on(Blocks.SNOW, Blocks.GRAVEL));
        assertEquals(LOUD, on(Blocks.LEAF_LITTER, Blocks.GRASS_BLOCK));
        assertEquals(LOUD, on(Blocks.OAK_SLAB, Blocks.MOSS_BLOCK));
        assertEquals(USUAL, on(Blocks.FARMLAND, Blocks.OAK_PLANKS));
    }

    @Test
    void nobodyStepsOnWhatTheyStandIn() {
        assertEquals(USUAL, on(Blocks.TORCH, Blocks.GRASS_BLOCK));
        assertEquals(USUAL, on(Blocks.RAIL, Blocks.STONE));
        assertEquals(QUIET, on(Blocks.TORCH, Blocks.MOSS_BLOCK));
        assertEquals(USUAL, Ground.of(Ground.stepped(null, null)), "nothing is loaded there");
    }
}
