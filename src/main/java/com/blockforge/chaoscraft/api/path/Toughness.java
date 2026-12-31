package com.blockforge.chaoscraft.api.path;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.Set;

/**
 * What each block is to something big that tears its way through the world: nothing at all, soft like a tree, so and
 * so much work, or a place it can never get into. All of that is in one number, and adding up the numbers of many
 * blocks says the same about all of them together.
 */
public final class Toughness {
    /** The work of one point of hardness. Stone has 1.5 of them, obsidian 50. */
    public static final int POINT = 10;
    /** The work of one block of stone. */
    public static final int STONE = 15;
    /** What has contents is never broken, but it can squeeze past. */
    private static final int SQUEEZE = 3 * STONE;
    /** Nothing is harder than this, so that all the blocks something big touches can be added up. */
    private static final int MOST = 1_000_000;
    /** Carpets, thin snow and the like do not count. */
    private static final double LOW = 0.26;

    /** One block to stand on, and one that is in the way for good. */
    private static final long FIRM = 1L << 32, NEVER = 1L << 48;
    /** It goes right through this without slowing down, and tears it out on the way. When many blocks are added up that does not say anything any more. */
    private static final long SOFT = 1L << 60, COUNTS = SOFT - 1;
    /** Water, lava, or something that is full of it. The same goes for that. */
    private static final long WET = 1L << 63;
    /** What nobody has looked at. That is so many that are in the way for good that nobody gets in there, whatever is taken off it and when it is added up a few times. */
    static final long OUTSIDE = 512 * NEVER;
    /** What grows like a tree and is in none of the game's lists of them. */
    private static final Set<Block> TREES = Set.of(Blocks.MANGROVE_ROOTS, Blocks.MUDDY_MANGROVE_ROOTS, Blocks.BAMBOO, Blocks.CACTUS, Blocks.MUSHROOM_STEM, Blocks.RED_MUSHROOM_BLOCK,
            Blocks.BROWN_MUSHROOM_BLOCK, Blocks.SHROOMLIGHT, Blocks.AZALEA, Blocks.FLOWERING_AZALEA, Blocks.CHORUS_PLANT, Blocks.CHORUS_FLOWER, Blocks.BIG_DRIPLEAF);

    private final long[] cells;

    /** @param own blocks that are to be harder or softer than they are in the game */
    public Toughness(Map<Block, Double> own) {
        this(own, false);
    }

    /** @param soft it goes right through trees, and through whatever has a hardness of 0 of its own */
    public Toughness(Map<Block, Double> own, boolean soft) {
        cells = new long[Block.BLOCK_STATE_REGISTRY.size()];
        for (BlockState state : Block.BLOCK_STATE_REGISTRY) cells[Block.getId(state)] = look(state, own.get(state.getBlock()), soft) | (state.getFluidState().isEmpty() ? 0 : WET);
    }

    private static boolean isTree(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.WART_BLOCKS) || TREES.contains(state.getBlock());
    }

    private static long look(BlockState state, Double own, boolean soft) {
        VoxelShape shape;
        double hardness;
        try {
            shape = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            hardness = own != null ? own : state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        } catch (RuntimeException e) {
            // It wants to know more about the world than there is here
            return FIRM | SQUEEZE;
        }
        if (shape.isEmpty() || shape.max(Direction.Axis.Y) < LOW) return 0;
        if (state.hasBlockEntity()) return FIRM | SQUEEZE;
        if (hardness < 0) return FIRM | NEVER;
        if (soft && (own == null ? isTree(state) : own == 0)) return SOFT;
        long work = Math.clamp(Math.round(hardness * POINT), 1, MOST);
        // It weighs too much for a tree top
        return state.is(BlockTags.LEAVES) ? work : work | FIRM;
    }

    /** @param state a block, or null when nobody knows what is there */
    public long of(BlockState state) {
        return state == null ? NEVER : cells[Block.getId(state)];
    }

    /** How much work it is to get all of that out of the way. */
    public static int work(long cells) {
        return (int) cells;
    }

    /** How many of them something can stand on. */
    public static int firm(long cells) {
        return (int) (cells >>> 32) & 0xFFFF;
    }

    /** Is something among them that is never out of the way? */
    public static boolean blocked(long cells) {
        return (cells & COUNTS) >>> 48 != 0;
    }

    /** Is nothing among them that is in the way? */
    static boolean open(long cells) {
        return (cells & COUNTS) == 0;
    }

    /** Does it go right through this one block and tear it out on the way? */
    public static boolean soft(long cell) {
        return (cell & SOFT) != 0;
    }

    /** Is this one block full of water or lava? */
    public static boolean wet(long cell) {
        return (cell & WET) != 0;
    }

    /** Does this one block hold somebody who stands on it, however easily something big goes through it? */
    public static boolean solid(long cell) {
        return firm(cell) > 0 || soft(cell);
    }
}
