package com.blockforge.chaoscraft.modes.oblivion;

import com.blockforge.chaoscraft.api.test.GameBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** What the ground turns into, and what has to stay as it is. */
class CorruptedTest {
    private final Random random = new Random(4);

    @BeforeAll
    static void load() {
        GameBlocks.load();
    }

    private Block of(Block block) {
        BlockState turned = Corrupted.of(block.defaultBlockState(), 10, 64, 10, random);
        return turned == null ? null : turned.getBlock();
    }

    @Test
    void wholeBlocksStayWholeBlocks() {
        for (Block block : List.of(Blocks.GRASS_BLOCK, Blocks.STONE, Blocks.SAND, Blocks.OAK_LOG, Blocks.OAK_PLANKS, Blocks.DIAMOND_ORE)) {
            for (int i = 0; i < 40; i++) assertTrue(Corrupted.of(block.defaultBlockState(), i * 3, 64, i * 5, random).isSolidRender(), block.toString());
        }
    }

    @Test
    void whatIsNoWholeBlockStays() {
        for (Block block : List.of(Blocks.AIR, Blocks.WATER, Blocks.LAVA, Blocks.CHEST, Blocks.SPAWNER, Blocks.OAK_STAIRS, Blocks.STONE_SLAB, Blocks.TORCH, Blocks.SNOW,
                Blocks.FARMLAND, Blocks.OAK_DOOR, Blocks.LADDER, Blocks.LILY_PAD, Blocks.TALL_GRASS, Blocks.SEAGRASS, Blocks.OAK_FENCE)) {
            assertNull(of(block), block.toString());
        }
        assertEquals(Blocks.WITHER_ROSE, of(Blocks.SHORT_GRASS));
        assertEquals(Blocks.PURPLE_STAINED_GLASS, of(Blocks.GLASS));
        assertNotNull(of(Blocks.OAK_LEAVES));
    }

    @Test
    void mostOfItIsDarkPurpleAndOnlyALittleGlows() {
        Map<Block, Integer> ground = new HashMap<>();
        int all = 0;
        for (int x = 0; x < 100; x++) {
            for (int z = 0; z < 100; z++, all++) ground.merge(Corrupted.of(Blocks.STONE.defaultBlockState(), x, 64, z, random).getBlock(), 1, Integer::sum);
        }
        assertTrue(ground.size() >= 7, ground.toString());
        double glows = (double) ground.get(Blocks.CRYING_OBSIDIAN) / all;
        assertTrue(glows > 0.02 && glows < 0.08, glows + " of it makes light");
        for (Map.Entry<Block, Integer> one : ground.entrySet()) assertTrue(one.getValue() < all * 0.35, one + " of " + all);
    }
}
