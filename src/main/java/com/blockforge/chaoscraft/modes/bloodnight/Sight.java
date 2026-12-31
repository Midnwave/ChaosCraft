package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.terrain.Terrain;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.bukkit.Location;

import java.util.IdentityHashMap;
import java.util.Map;

/** Looks along straight lines: how much of what is at the other end can be seen through everything in between. */
final class Sight {
    /** Less than this is as good as nothing. */
    static final double NOTHING = 0.1;
    /** How much of a look each block takes away. */
    private static final double LEAVES = 0.4, PLANT = 0.15, WATER = 0.06, PART = 0.7, THIN = 0.25;
    /** From further away than this nobody makes the giant out, and further to the side than this they do not look, in blocks and in degrees. */
    private static final double FAR = 70, ELSEWHERE = 60;
    /** So high above its feet it is seen first. */
    private static final double CHEST = 4;

    @FunctionalInterface
    interface Cover {
        /** How much of a look a block takes away: 0 for nothing, 1 for all of it. */
        double of(int x, int y, int z);
    }

    private static final Map<BlockState, Double> COVER = new IdentityHashMap<>();

    private Sight() {}

    /** @param state the block, or null where nothing is loaded */
    static double cover(BlockState state) {
        return state == null ? 1 : COVER.computeIfAbsent(state, Sight::work);
    }

    private static double work(BlockState state) {
        if (state.isAir()) return 0;
        Block block = state.getBlock();
        if (block instanceof LeavesBlock) return LEAVES;
        if (state.isSolidRender()) return 1;
        if (block instanceof DoorBlock || block instanceof TrapDoorBlock) return state.getValue(BlockStateProperties.OPEN) ? 0 : 1;
        if (block instanceof TransparentBlock) return 0;
        if (state.liquid()) return state.is(Blocks.WATER) ? WATER : 1;
        if (state.blocksMotion()) return state.canOcclude() ? PART : THIN;
        return block instanceof VegetationBlock ? PLANT : 0;
    }

    /** How much gets through from one place to another, from 0 to 1. What they are in themselves does not count. */
    static double through(Cover cover, double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        int x = floor(fromX), y = floor(fromY), z = floor(fromZ);
        int endX = floor(toX), endY = floor(toY), endZ = floor(toZ);
        double dx = toX - fromX, dy = toY - fromY, dz = toZ - fromZ;
        double nextX = next(fromX, dx), nextY = next(fromY, dy), nextZ = next(fromZ, dz);
        double through = 1;
        // One block after the other, always over the side that comes first
        for (int left = Math.abs(endX - x) + Math.abs(endY - y) + Math.abs(endZ - z); left > 1; left--) {
            if (nextX <= nextY && nextX <= nextZ) {
                x += dx > 0 ? 1 : -1;
                nextX += Math.abs(1 / dx);
            } else if (nextY <= nextZ) {
                y += dy > 0 ? 1 : -1;
                nextY += Math.abs(1 / dy);
            } else {
                z += dz > 0 ? 1 : -1;
                nextZ += Math.abs(1 / dz);
            }
            through *= 1 - cover.of(x, y, z);
            if (through < NOTHING) return 0;
        }
        return through;
    }

    /** The same in the land that is there. */
    static double through(Terrain land, Location from, double x, double y, double z) {
        return through((bx, by, bz) -> cover(land.state(bx, by, bz)), from.getX(), from.getY(), from.getZ(), x, y, z);
    }

    /** Would somebody see the giant if it stood there? @param head where their eyes are, and which way they look */
    static boolean sees(Terrain land, Location head, Location at) {
        if (head.distance(at) > FAR || aside(head.getX(), head.getZ(), head.getYaw(), at.getX(), at.getZ()) > ELSEWHERE) return false;
        return through(land, head, at.getX(), at.getY() + CHEST, at.getZ()) > 0;
    }

    /** How much of the way it is to the first side in one direction, where 1 is all of it. */
    private static double next(double from, double way) {
        if (way == 0) return Double.POSITIVE_INFINITY;
        double side = way > 0 ? Math.floor(from) + 1 : Math.floor(from);
        return Math.abs((side - from) / way);
    }

    private static int floor(double at) {
        return (int) Math.floor(at);
    }

    /** How far to the side of where somebody looks a place is, in degrees from 0 to 180. @param yaw the way they look */
    static double aside(double fromX, double fromZ, float yaw, double toX, double toZ) {
        double off = Math.toDegrees(Math.atan2(fromX - toX, toZ - fromZ)) - yaw;
        return Math.abs(off - 360 * Math.floor((off + 180) / 360));
    }
}
