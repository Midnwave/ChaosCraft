package com.blockforge.chaoscraft.api.terrain;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Set;

/** Every block of a square of chunks as it is now, to find out later what has become of it. */
public final class LandCopy {
    /** What grows by itself where there was nothing, or less of it. */
    private static final Set<Block> GROWS = Set.of(Blocks.SMALL_AMETHYST_BUD, Blocks.MEDIUM_AMETHYST_BUD, Blocks.LARGE_AMETHYST_BUD,
            Blocks.AMETHYST_CLUSTER, Blocks.POINTED_DRIPSTONE, Blocks.VINE, Blocks.CAVE_VINES, Blocks.CAVE_VINES_PLANT, Blocks.SUGAR_CANE,
            Blocks.CACTUS, Blocks.CACTUS_FLOWER, Blocks.BAMBOO, Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM);

    /** A block that is not what it was. */
    public record Difference(BlockPos pos, BlockState before, BlockState now) {
        /**
         * What the game does by itself: the same block that only stands differently, like wheat that has grown,
         * dirt that grass has spread to, a dry field that is dirt again, or something that grows into the air. The mode
         * makes none of these without writing it down.
         */
        public boolean small() {
            return before.getBlock() == now.getBlock() || natural() || before.is(Blocks.FARMLAND) && now.is(Blocks.DIRT)
                    || (before.isAir() || GROWS.contains(before.getBlock())) && GROWS.contains(now.getBlock());
        }

        /** Dirt that grass has spread to, or a field that is drier or wetter now. That can also happen to one that was put back a while ago. */
        public boolean natural() {
            return before.is(Blocks.DIRT) && now.is(Blocks.GRASS_BLOCK) || before.is(Blocks.FARMLAND) && now.is(Blocks.FARMLAND);
        }

        /** Grass that is dirt now, as something has been lying on it for a while. The game does that, but whoever has put it there should put the grass back. */
        public boolean covered() {
            return before.is(Blocks.GRASS_BLOCK) && now.is(Blocks.DIRT);
        }

        @Override
        public String toString() {
            return pos.getX() + " " + pos.getY() + " " + pos.getZ() + " was " + before + " and is " + now;
        }
    }

    /** One chunk; a part that was all air is null. */
    private record Copy(int x, int z, List<PalettedContainer<BlockState>> parts) {}

    private final ServerLevel level;
    private final Deque<Copy> left = new ArrayDeque<>();
    private final int chunks;

    public LandCopy(ServerLevel level, int chunkX, int chunkZ, int reach) {
        this.level = level;
        for (int x = chunkX - reach; x <= chunkX + reach; x++) {
            for (int z = chunkZ - reach; z <= chunkZ + reach; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                List<PalettedContainer<BlockState>> parts = new ArrayList<>();
                for (LevelChunkSection part : chunk.getSections()) parts.add(part.hasOnlyAir() ? null : part.getStates().copy());
                left.add(new Copy(x, z, parts));
            }
        }
        chunks = left.size();
    }

    /** How many chunks it is of. */
    public int chunks() {
        return chunks;
    }

    public boolean isDone() {
        return left.isEmpty();
    }

    /** What a block was, or null when its chunk is not part of this or has already been compared. */
    public BlockState was(int x, int y, int z) {
        int up = y - level.getMinY(), part = up >> 4;
        for (Copy copy : left) {
            if (copy.x != x >> 4 || copy.z != z >> 4) continue;
            if (part < 0 || part >= copy.parts.size()) return null;
            PalettedContainer<BlockState> states = copy.parts.get(part);
            return states == null ? Blocks.AIR.defaultBlockState() : states.get(x & 15, up & 15, z & 15);
        }
        return null;
    }

    /** Looks at the next chunk and lists what is different in it. */
    public void compareNext(List<Difference> found) {
        Copy copy = left.poll();
        if (copy == null) return;
        LevelChunk chunk = level.getChunk(copy.x, copy.z);
        LevelChunkSection[] now = chunk.getSections();
        for (int i = 0; i < now.length; i++) {
            PalettedContainer<BlockState> before = copy.parts.get(i);
            if (before == null && now[i].hasOnlyAir()) continue;
            int bottom = level.getMinY() + i * 16;
            for (int at = 0; at < 4096; at++) {
                int x = at & 15, z = at >> 4 & 15, y = at >> 8;
                BlockState was = before == null ? Blocks.AIR.defaultBlockState() : before.get(x, y, z);
                BlockState is = now[i].getBlockState(x, y, z);
                if (was == is || was.isAir() && is.isAir()) continue;
                found.add(new Difference(new BlockPos((copy.x << 4) + x, bottom + y, (copy.z << 4) + z), was, is));
            }
        }
    }

    /** Makes a block what it was. @return false when it cannot, as it has contents now */
    public boolean putBack(Difference difference) {
        LevelChunk chunk = level.getChunk(difference.pos.getX() >> 4, difference.pos.getZ() >> 4);
        if (chunk.getBlockState(difference.pos).hasBlockEntity() || difference.before.hasBlockEntity()) return false;
        chunk.setBlockState(difference.pos, difference.before, Terrain.FLAGS);
        return true;
    }
}
