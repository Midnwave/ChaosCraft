package com.blockforge.chaoscraft.api.terrain;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftChunk;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.plugin.Plugin;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;

/**
 * Keeps the game's own idea of how high the land is right. Each chunk has tables with the highest block of every column. Modes find
 * the ground with them, and the game itself spawns mobs and lets it rain by them. Some tools that edit a world leave them wrong,
 * and then the ground seems to be up in the air. Here such tables are counted again from the blocks that are really there.
 */
public final class Heights implements Listener {
    private static final List<Heightmap.Types> TABLES = List.of(Heightmap.Types.WORLD_SURFACE, Heightmap.Types.MOTION_BLOCKING,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Heightmap.Types.OCEAN_FLOOR);
    /** Ticks until it is said how many were wrong, so that it is one line and not one for each chunk. */
    private static final int COUNTS_FOR = 200;

    private final Plugin plugin;
    private int mended;

    public Heights(Plugin plugin) {
        this.plugin = plugin;
    }

    /** A new chunk has just been counted by the game itself. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onLoad(ChunkLoadEvent event) {
        if (!event.isNewChunk()) mend(event.getChunk());
    }

    /** Looks at everything that is loaded, as something may have edited it since then. */
    public void mendAll() {
        for (World world : plugin.getServer().getWorlds()) for (Chunk chunk : world.getLoadedChunks()) mend(chunk);
    }

    private void mend(Chunk chunk) {
        if (!(((CraftChunk) chunk).getHandle(ChunkStatus.FULL) instanceof LevelChunk land) || !mend(land)) return;
        if (mended++ > 0) return;
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            plugin.getLogger().info("The height tables of " + mended + " chunks were wrong, so the ground seemed to be somewhere else there. They have been counted again.");
            mended = 0;
        }, COUNTS_FOR);
    }

    /** @return whether anything in its tables was wrong */
    private static boolean mend(LevelChunk chunk) {
        if (!isWrong(chunk)) return false;
        boolean changed = false;
        long[][] before = new long[TABLES.size()][];
        for (int i = 0; i < before.length; i++) {
            long[] table = chunk.getOrCreateHeightmapUnprimed(TABLES.get(i)).getRawData();
            before[i] = table.clone();
            // The game leaves a column alone in which it finds nothing
            Arrays.fill(table, 0);
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.copyOf(TABLES));
        for (int i = 0; i < before.length; i++) changed |= !Arrays.equals(before[i], chunk.getOrCreateHeightmapUnprimed(TABLES.get(i)).getRawData());
        if (changed) chunk.markUnsaved();
        return changed;
    }

    private static boolean isWrong(LevelChunk chunk) {
        int filled = chunk.getMinY() + 16 * Math.max(0, chunk.getHighestFilledSectionIndex());
        return isWrong(chunk::getBlockState, of(chunk, Heightmap.Types.WORLD_SURFACE), Heightmap.Types.WORLD_SURFACE.isOpaque(), chunk.getMinY(), chunk.getMaxY(), filled)
                || isWrong(chunk::getBlockState, of(chunk, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES), Heightmap.Types.MOTION_BLOCKING_NO_LEAVES.isOpaque(), chunk.getMinY(), chunk.getMaxY(), chunk.getMinY());
    }

    private static IntBinaryOperator of(LevelChunk chunk, Heightmap.Types table) {
        return (x, z) -> chunk.getHeight(table, x, z);
    }

    /** The block at a place in a chunk. */
    interface Blocks {
        BlockState at(int x, int y, int z);
    }

    /**
     * A quick look at one table: the block it means has to count, and the one above it must not. That finds what tools leave behind,
     * without counting everything again.
     *
     * @param table  the highest block of a column of the chunk, by x and z from 0 to 15, and one less than the bottom where there is none
     * @param counts which blocks it is about
     * @param filled the bottom of the highest part of the chunk that has any blocks in it, so something has to be at least that high
     */
    static boolean isWrong(Blocks blocks, IntBinaryOperator table, Predicate<BlockState> counts, int bottom, int top, int filled) {
        int highest = bottom - 1;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int y = table.applyAsInt(x, z);
                if (y > top || y >= bottom && !counts.test(blocks.at(x, y, z)) || y < top && counts.test(blocks.at(x, y + 1, z))) return true;
                highest = Math.max(highest, y);
            }
        }
        return filled > bottom && highest < filled;
    }
}
