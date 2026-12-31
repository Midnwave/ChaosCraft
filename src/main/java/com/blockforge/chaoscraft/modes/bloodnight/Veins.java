package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.terrain.Terrain;
import io.papermc.paper.math.BlockPosition;
import io.papermc.paper.math.Position;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Red veins that grow around the feet of whoever stays in one place for too long. Only they see them: they are told that there
 * is something on the ground, and nothing in the world changes.
 */
final class Veins {
    /** How many there are when they begin and right before it comes, and how far they reach then, in blocks. */
    private static final int FEW = 4, MANY = 44;
    private static final double SMALL = 1.8, WIDE = 5.5;
    /** Whoever gets this far away from the middle leaves them behind. */
    private static final double LEFT = 7;
    /** So many new ones at once. */
    private static final int AT_ONCE = 4;
    /** Over one in so many there is a light, or nobody would see them at night. */
    private static final int LIT = 8;
    private static final BlockData LIGHT = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 6).asBlockData();

    private static final class Grown {
        final Player player;
        final Location middle;
        final Set<BlockPosition> veins = new LinkedHashSet<>(), lights = new HashSet<>();

        Grown(Player player, Location middle) {
            this.player = player;
            this.middle = middle;
        }
    }

    private final Terrain land;
    private final Random random;
    private final Map<UUID, Grown> grown = new HashMap<>();

    Veins(Terrain land, Random random) {
        this.land = land;
        this.random = random;
    }

    /** @param share how far they have grown, from 0 for none to 1 @return whether these are the first ones there */
    boolean grow(Player player, double share) {
        UUID id = player.getUniqueId();
        Grown now = grown.get(id);
        Location at = player.getLocation();
        if (now != null && (share <= 0 || !now.middle.getWorld().equals(at.getWorld()) || now.middle.distance(at) > LEFT)) {
            wither(now);
            grown.remove(id);
            now = null;
        }
        if (share <= 0) return false;
        boolean first = now == null;
        if (first) grown.put(id, now = new Grown(player, at));
        int wanted = (int) (FEW + (MANY - FEW) * share), many = Math.min(first ? FEW : AT_ONCE, wanted - now.veins.size());
        Set<BlockPosition> changed = new LinkedHashSet<>();
        for (int i = 0; i < many; i++) add(now, SMALL + (WIDE - SMALL) * share, changed);
        if (!changed.isEmpty()) {
            Map<BlockPosition, BlockData> seen = new HashMap<>();
            Grown all = now;
            changed.forEach(one -> seen.put(one, all.lights.contains(one) ? LIGHT : vein(all, one).asBlockData()));
            player.sendMultiBlockChange(seen);
        }
        return first;
    }

    /** One more next to those that are there, or under their feet when there are none. */
    private void add(Grown grown, double reach, Set<BlockPosition> changed) {
        BlockPosition next = null;
        if (grown.veins.isEmpty()) {
            next = floor(grown.middle.getBlockX(), grown.middle.getBlockY(), grown.middle.getBlockZ());
        } else {
            List<BlockPosition> from = new ArrayList<>(grown.veins);
            for (int tries = 0; tries < 10 && next == null; tries++) {
                BlockPosition one = from.get(random.nextInt(from.size()));
                Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(land.level.getRandom());
                BlockPosition there = floor(one.blockX() + way.getStepX(), one.blockY(), one.blockZ() + way.getStepZ());
                if (there == null || grown.veins.contains(there)) continue;
                if (Math.hypot(there.blockX() + 0.5 - grown.middle.getX(), there.blockZ() + 0.5 - grown.middle.getZ()) <= reach) next = there;
            }
        }
        if (next == null || !grown.veins.add(next)) return;
        changed.add(next);
        if (grown.veins.size() % LIT == 1) light(grown, Position.block(next.blockX(), next.blockY() + 1, next.blockZ()), changed);
        // Those next to it reach out for it
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPosition other = Position.block(next.blockX() + side.getStepX(), next.blockY(), next.blockZ() + side.getStepZ());
            if (grown.veins.contains(other)) changed.add(other);
        }
    }

    private void light(Grown grown, BlockPosition at, Set<BlockPosition> changed) {
        BlockState there = land.state(at.blockX(), at.blockY(), at.blockZ());
        if (there != null && there.isAir() && grown.lights.add(at)) changed.add(at);
    }

    /** The free place on the ground there, at most one block higher or lower, or null. */
    private BlockPosition floor(int x, int y, int z) {
        for (int up : new int[]{0, 1, -1}) {
            BlockState here = land.state(x, y + up, z), under = land.state(x, y + up - 1, z);
            if (here != null && here.isAir() && under != null && under.isSolidRender()) return Position.block(x, y + up, z);
        }
        return null;
    }

    private static BlockState vein(Grown grown, BlockPosition at) {
        BlockState vein = Blocks.REDSTONE_WIRE.defaultBlockState().setValue(RedStoneWireBlock.POWER, 15);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            boolean goes = grown.veins.contains(Position.block(at.blockX() + side.getStepX(), at.blockY(), at.blockZ() + side.getStepZ()));
            vein = vein.setValue(RedStoneWireBlock.PROPERTY_BY_DIRECTION.get(side), goes ? RedstoneSide.SIDE : RedstoneSide.NONE);
        }
        return vein;
    }

    /** What is really there can be seen again. */
    private static void wither(Grown grown) {
        if (!grown.player.isOnline() || !grown.player.getWorld().equals(grown.middle.getWorld()) || grown.veins.isEmpty()) return;
        Map<BlockPosition, BlockData> real = new HashMap<>();
        for (Set<BlockPosition> all : List.of(grown.veins, grown.lights)) {
            for (BlockPosition at : all) real.put(at, grown.middle.getWorld().getBlockData(at.blockX(), at.blockY(), at.blockZ()));
        }
        grown.player.sendMultiBlockChange(real);
    }

    /** Takes them away from everyone who is not one of those. */
    void keep(Set<UUID> those) {
        grown.entrySet().removeIf(one -> {
            if (those.contains(one.getKey())) return false;
            wither(one.getValue());
            return true;
        });
    }
}
