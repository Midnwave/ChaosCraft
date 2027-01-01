package com.blockforge.chaoscraft.modes.oblivion;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Random;

/** What each block looks like when Oblivion has got to it. Everything keeps its shape, so that nobody walks into something they do not see. */
final class Corrupted {
    /** From nearly black to purple. They come in veins of the same kind. */
    private static final List<Block> GROUND = List.of(Blocks.BLACK_CONCRETE, Blocks.OBSIDIAN, Blocks.BLACKSTONE, Blocks.PURPLE_TERRACOTTA,
            Blocks.PURPLE_CONCRETE, Blocks.PURPLE_CONCRETE_POWDER, Blocks.AMETHYST_BLOCK);
    private static final List<Block> LEAVES = List.of(Blocks.PURPLE_WOOL, Blocks.PURPLE_CONCRETE_POWDER, Blocks.PURPLE_STAINED_GLASS);
    /** One in so many glows. Each of those makes light, which is work for the computers of the players. */
    private static final int GLOWS = 22;

    private Corrupted() {}

    /** @return what it turns into, or null when it stays as it is: water, stairs, chests and everything else that is not a whole block */
    static BlockState of(BlockState state, int x, int y, int z, Random random) {
        if (state.hasBlockEntity() || !state.getFluidState().isEmpty()) return null;
        Block block = state.getBlock();
        if (state.isSolidRender()) return ground(x, y, z, random).defaultBlockState();
        if (block instanceof LeavesBlock) return LEAVES.get(random.nextInt(LEAVES.size())).defaultBlockState();
        if (block instanceof StainedGlassBlock || state.is(Blocks.GLASS)) return Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
        if (block instanceof VegetationBlock && !(block instanceof DoublePlantBlock) && !state.is(Blocks.LILY_PAD)) return Blocks.WITHER_ROSE.defaultBlockState();
        return null;
    }

    private static Block ground(int x, int y, int z, Random random) {
        if (random.nextInt(GLOWS) == 0) return Blocks.CRYING_OBSIDIAN;
        // Two slow waves across each other, and a little chance
        double wave = Math.sin(x * 0.37 + y * 0.5) + Math.sin(z * 0.41 - y * 0.3);
        double at = (wave + 2) / 4 * GROUND.size() + random.nextDouble() * 2 - 1;
        return GROUND.get((int) Math.max(0, Math.min(GROUND.size() - 1, at)));
    }
}
