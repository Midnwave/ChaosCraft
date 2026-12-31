package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.test.GameBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** What can be seen from one place to another. */
class SightTest {

    private static double cover(Block block) {
        return Sight.cover(block.defaultBlockState());
    }

    @Test
    void someBlocksHideMoreThanOthers() {
        GameBlocks.load();
        for (Block wall : List.of(Blocks.STONE, Blocks.DIRT, Blocks.OAK_PLANKS, Blocks.OAK_LOG, Blocks.OBSIDIAN, Blocks.LAVA)) assertEquals(1, cover(wall), wall.toString());
        for (Block clear : List.of(Blocks.AIR, Blocks.CAVE_AIR, Blocks.GLASS, Blocks.RED_STAINED_GLASS, Blocks.TINTED_GLASS, Blocks.TORCH, Blocks.RAIL)) assertEquals(0, cover(clear), clear.toString());
        assertTrue(cover(Blocks.OAK_LEAVES) > 0.2 && cover(Blocks.OAK_LEAVES) < 1);
        assertTrue(cover(Blocks.TALL_GRASS) > 0 && cover(Blocks.TALL_GRASS) < cover(Blocks.OAK_LEAVES));
        assertTrue(cover(Blocks.WATER) > 0 && cover(Blocks.WATER) < 0.2);
        assertTrue(cover(Blocks.OAK_FENCE) > 0 && cover(Blocks.OAK_FENCE) < 1);
        BlockState door = Blocks.OAK_DOOR.defaultBlockState();
        assertEquals(1, Sight.cover(door));
        assertEquals(0, Sight.cover(door.setValue(BlockStateProperties.OPEN, true)));
        assertEquals(1, Sight.cover(null), "nobody sees through land that is not loaded");
    }

    @Test
    void aWallIsInTheWay() {
        // One with a window at 0 5 10
        Sight.Cover wall = (x, y, z) -> z == 10 && !(x == 0 && y == 5) ? 1 : 0;
        assertEquals(1, Sight.through(wall, 0.5, 5.5, 0.5, 0.5, 5.5, 20.5));
        assertEquals(0, Sight.through(wall, 0.5, 5.5, 0.5, 3.5, 5.5, 20.5));
        assertEquals(0, Sight.through(wall, 0.5, 1.5, 0.5, 0.5, 1.5, 20.5));
        assertEquals(1, Sight.through(wall, 0.5, 1.5, 0.5, 0.5, 1.5, 9.5), "they are in front of it");
        assertEquals(1, Sight.through(wall, 0.5, 1.5, 0.5, 0.5, 1.5, 10.5), "what somebody is in does not hide them");
    }

    @Test
    void manyLeavesHideSomebody() {
        Sight.Cover leaves = (x, y, z) -> 0.4;
        assertEquals(1, Sight.through(leaves, 0.5, 0.5, 0.5, 1.5, 0.5, 0.5));
        assertEquals(0.6, Sight.through(leaves, 0.5, 0.5, 0.5, 2.5, 0.5, 0.5), 1e-9);
        assertEquals(0.36, Sight.through(leaves, 0.5, 0.5, 0.5, 3.5, 0.5, 0.5), 1e-9);
        assertEquals(0, Sight.through(leaves, 0.5, 0.5, 0.5, 9.5, 0.5, 0.5));
    }

    /** It goes from block to block over their sides, so it always ends where it should and never leaves anything out. */
    @Test
    void theLineIsNeverBroken() {
        Random random = new Random(7);
        for (int i = 0; i < 2000; i++) {
            double[] at = random.doubles(6, -30, 30).toArray();
            if (i % 5 == 0) at[3 + i / 5 % 3] = at[i / 5 % 3];
            int[] last = {floor(at[0]), floor(at[1]), floor(at[2])};
            Set<List<Integer>> been = new HashSet<>();
            Sight.through((x, y, z) -> {
                assertEquals(1, Math.abs(x - last[0]) + Math.abs(y - last[1]) + Math.abs(z - last[2]), "it has left something out");
                assertTrue(been.add(List.of(x, y, z)), "it was there before");
                last[0] = x;
                last[1] = y;
                last[2] = z;
                return 0;
            }, at[0], at[1], at[2], at[3], at[4], at[5]);
            int left = Math.abs(floor(at[3]) - last[0]) + Math.abs(floor(at[4]) - last[1]) + Math.abs(floor(at[5]) - last[2]);
            assertTrue(left <= 1, "it ends " + left + " blocks away from where it should");
        }
    }

    private static int floor(double at) {
        return (int) Math.floor(at);
    }

    @Test
    void knowsHowFarToTheSideSomethingIs() {
        // South, and to the east of somebody who looks south is their left
        assertEquals(0, Sight.aside(0, 0, 0, 0, 5), 1e-6);
        assertEquals(90, Sight.aside(0, 0, 0, 5, 0), 1e-6);
        assertEquals(90, Sight.aside(0, 0, 0, -5, 0), 1e-6);
        assertEquals(180, Sight.aside(0, 0, 0, 0, -5), 1e-6);
        assertEquals(0, Sight.aside(0, 0, 90, -5, 0), 1e-6);
        assertEquals(10, Sight.aside(0, 0, 725, 0, 5) + 5, 1e-6);
        assertEquals(45, Sight.aside(3, 3, -180, 6, 0), 1e-6);
    }
}
