package com.blockforge.chaoscraft.modes.bloodnight;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/** How loud it is to step on something. What each block sounds like says which of these it is. */
enum Ground {
    USUAL, LOUD, QUIET;

    private static final Set<SoundType> CREAKS = Set.of(SoundType.WOOD, SoundType.BAMBOO_WOOD, SoundType.NETHER_WOOD, SoundType.CHERRY_WOOD, SoundType.STEM, SoundType.BAMBOO,
            SoundType.SCAFFOLDING, SoundType.LEAF_LITTER, SoundType.METAL, SoundType.IRON, SoundType.COPPER, SoundType.COPPER_BULB, SoundType.COPPER_GRATE, SoundType.NETHERITE_BLOCK,
            SoundType.ANVIL, SoundType.CHAIN, SoundType.LANTERN, SoundType.GLASS, SoundType.AMETHYST, SoundType.BONE_BLOCK, SoundType.DECORATED_POT);
    private static final Set<SoundType> SOFT = Set.of(SoundType.WOOL, SoundType.MOSS, SoundType.MOSS_CARPET, SoundType.MUD, SoundType.SNOW, SoundType.POWDER_SNOW, SoundType.SAND,
            SoundType.SUSPICIOUS_SAND, SoundType.SOUL_SAND, SoundType.SPONGE, SoundType.WET_SPONGE);

    /**
     * What somebody steps on.
     *
     * @param in    what their feet are in, like a carpet or half a block. Null where nothing is loaded
     * @param below and what is under that
     */
    static BlockState stepped(BlockState in, BlockState below) {
        // Not on a torch or a sign they stand in
        return in != null && !in.isAir() && (in.blocksMotion() || in.is(Blocks.LEAF_LITTER) || of(in) == QUIET) ? in : below;
    }

    /** @param on what they step on, or null */
    static Ground of(BlockState on) {
        if (on == null || on.isAir()) return USUAL;
        // To the game dirt and clay sound like gravel as well
        if (on.is(Blocks.GRAVEL) || on.is(Blocks.SUSPICIOUS_GRAVEL)) return LOUD;
        SoundType sound = on.getSoundType();
        return CREAKS.contains(sound) ? LOUD : SOFT.contains(sound) ? QUIET : USUAL;
    }
}
