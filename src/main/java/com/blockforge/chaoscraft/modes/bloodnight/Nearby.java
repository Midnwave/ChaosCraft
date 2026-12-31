package com.blockforge.chaoscraft.modes.bloodnight;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.function.Predicate;

/** Goes through all blocks around a place that are loaded, and leaves out whole parts of the land that do not have what is looked for. */
final class Nearby {
    @FunctionalInterface
    interface Found {
        /** @return whether to go on looking */
        boolean at(int x, int y, int z, BlockState state);
    }

    private Nearby() {}

    /** @param reach how far to each side @param up how far up and down */
    static void look(ServerLevel level, int x, int y, int z, int reach, int up, Predicate<BlockState> what, Found found) {
        int low = Math.max(level.getMinY(), y - up), high = Math.min(level.getMaxY(), y + up);
        for (int chunkX = x - reach >> 4; chunkX <= x + reach >> 4; chunkX++) {
            for (int chunkZ = z - reach >> 4; chunkZ <= z + reach >> 4; chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) continue;
                for (int part = low >> 4; part <= high >> 4; part++) {
                    LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(part));
                    if (section.hasOnlyAir() || !section.maybeHas(what)) continue;
                    int left = chunkX << 4, front = chunkZ << 4, floor = part << 4;
                    for (int by = Math.max(low, floor); by <= Math.min(high, floor + 15); by++) {
                        for (int bx = Math.max(x - reach, left); bx <= Math.min(x + reach, left + 15); bx++) {
                            for (int bz = Math.max(z - reach, front); bz <= Math.min(z + reach, front + 15); bz++) {
                                BlockState state = section.getBlockState(bx & 15, by & 15, bz & 15);
                                if (what.test(state) && !found.at(bx, by, bz, state)) return;
                            }
                        }
                    }
                }
            }
        }
    }
}
