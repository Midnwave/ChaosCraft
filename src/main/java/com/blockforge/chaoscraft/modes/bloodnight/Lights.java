package com.blockforge.chaoscraft.modes.bloodnight;

import io.papermc.paper.math.BlockPosition;
import io.papermc.paper.math.Position;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Lets the lights around somebody go out for a moment. Only they see it and nothing in the world changes: they are told that
 * something dark is in the place of each light, and a little later what is really there.
 */
final class Lights {
    /** So far away lights go out, to the sides and up and down, and so many at a time. */
    private static final int REACH = 14, UP = 7, MOST = 100;
    private static final Set<Block> LAMPS = Set.of(Blocks.GLOWSTONE, Blocks.SEA_LANTERN, Blocks.SHROOMLIGHT,
            Blocks.OCHRE_FROGLIGHT, Blocks.VERDANT_FROGLIGHT, Blocks.PEARLESCENT_FROGLIGHT);

    /** Those that are out for one player. */
    private record Out(Player player, World world, Set<BlockPosition> lights, int until) {}

    private final Map<UUID, Out> out = new HashMap<>();
    private int age;

    void goOut(Player player, int ticks) {
        if (out.containsKey(player.getUniqueId())) return;
        Map<BlockPosition, BlockData> dark = around(player.getLocation());
        if (dark.isEmpty()) return;
        player.sendMultiBlockChange(dark);
        out.put(player.getUniqueId(), new Out(player, player.getWorld(), dark.keySet(), age + ticks));
    }

    void tick() {
        age++;
        out.values().removeIf(lights -> {
            if (age < lights.until) return false;
            goOn(lights);
            return true;
        });
    }

    /** At once, everywhere. */
    void goOn() {
        out.values().forEach(Lights::goOn);
        out.clear();
    }

    private static void goOn(Out lights) {
        if (!lights.player.isOnline() || !lights.player.getWorld().equals(lights.world)) return;
        Map<BlockPosition, BlockData> real = new HashMap<>();
        for (BlockPosition at : lights.lights) real.put(at, lights.world.getBlockData(at.blockX(), at.blockY(), at.blockZ()));
        lights.player.sendMultiBlockChange(real);
    }

    /** What is seen instead of each light near a place while they are out. */
    private static Map<BlockPosition, BlockData> around(Location middle) {
        Map<BlockPosition, BlockData> dark = new HashMap<>();
        var level = ((CraftWorld) middle.getWorld()).getHandle();
        int x = middle.getBlockX(), y = middle.getBlockY(), z = middle.getBlockZ();
        int low = Math.max(level.getMinY(), y - UP), high = Math.min(level.getMaxY(), y + UP);
        for (int chunkX = x - REACH >> 4; chunkX <= x + REACH >> 4; chunkX++) {
            for (int chunkZ = z - REACH >> 4; chunkZ <= z + REACH >> 4; chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) continue;
                for (int part = low >> 4; part <= high >> 4; part++) {
                    LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(part));
                    if (section.hasOnlyAir() || !section.maybeHas(state -> dark(state) != null)) continue;
                    int left = SectionPos.sectionToBlockCoord(chunkX), front = SectionPos.sectionToBlockCoord(chunkZ), floor = part << 4;
                    for (int by = Math.max(low, floor); by <= Math.min(high, floor + 15); by++) {
                        for (int bx = Math.max(x - REACH, left); bx <= Math.min(x + REACH, left + 15); bx++) {
                            for (int bz = Math.max(z - REACH, front); bz <= Math.min(z + REACH, front + 15); bz++) {
                                BlockState instead = dark(section.getBlockState(bx & 15, by & 15, bz & 15));
                                if (instead == null) continue;
                                dark.put(Position.block(bx, by, bz), instead.asBlockData());
                                if (dark.size() >= MOST) return dark;
                            }
                        }
                    }
                }
            }
        }
        return dark;
    }

    /** What is seen in the place of a light while it is out, or null for what is no lamp. */
    static BlockState dark(BlockState light) {
        if (light.getLightEmission() == 0) return null;
        if (light.hasProperty(BlockStateProperties.LIT)) return light.setValue(BlockStateProperties.LIT, false);
        Block block = light.getBlock();
        if (block instanceof WallTorchBlock) {
            return Blocks.REDSTONE_WALL_TORCH.defaultBlockState().setValue(RedstoneWallTorchBlock.LIT, false)
                    .setValue(RedstoneWallTorchBlock.FACING, light.getValue(WallTorchBlock.FACING));
        }
        if (block instanceof TorchBlock) return Blocks.REDSTONE_TORCH.defaultBlockState().setValue(RedstoneTorchBlock.LIT, false);
        if (block instanceof LanternBlock) return light.getValue(LanternBlock.WATERLOGGED) ? null : Blocks.AIR.defaultBlockState();
        if (block instanceof EndRodBlock) return Blocks.LIGHTNING_ROD.defaultBlockState().setValue(EndRodBlock.FACING, light.getValue(EndRodBlock.FACING));
        if (light.is(Blocks.JACK_O_LANTERN)) {
            return Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, light.getValue(CarvedPumpkinBlock.FACING));
        }
        return LAMPS.contains(block) ? Blocks.REDSTONE_LAMP.defaultBlockState() : null;
    }
}
