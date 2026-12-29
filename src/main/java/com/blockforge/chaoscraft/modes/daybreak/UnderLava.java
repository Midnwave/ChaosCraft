package com.blockforge.chaoscraft.modes.daybreak;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The lava under the players. In the chunks around each of them it fills caves and cellars, up to a few
 * blocks under the ground of each place: the lowest ground nearby, so it never shows in the open. It
 * comes from deep down in the first minutes, follows the players and drains behind them.
 *
 * <p>Levels here count down from the ground: 6 is six blocks under it. Only air turns to lava, one
 * layer of a chunk at a time, and a changed chunk is sent again whole.
 *
 * <p>It seeps up through the land, but not through a floor that somebody has built. It gets into a cellar when its
 * floor or a wall has a hole.
 */
final class UnderLava {
    private static final BlockState LAVA = Blocks.LAVA.defaultBlockState();
    /** It begins this much below its place. Deeper caves are left empty unless someone is down there. */
    private static final int DEPTH = 24;
    /** A chunk someone has just come near fills up this many layers at a time, so it is seen coming. */
    private static final int CATCH_UP_LAYERS = 2;
    /** For someone who went deep it begins this many blocks under their feet. */
    private static final int DEEP_START = 8;
    private static final int DRAIN_AFTER = 300;
    private static final int STEPS_PER_TICK = 16;
    private static final int LOOK_EVERY = 10;
    /** It runs on by a block every so many ticks where it finds a hole. */
    private static final int FLOW_EVERY = 12;

    private record Spot(int x, int z) {}

    /** The lava of one chunk. */
    private static final class Pool {
        /** How far it has come up. */
        private int level;
        /** The deepest layer that has been filled. */
        private int bottom;
        /** A second rise from further down, for someone who went deep; -1 for none. */
        private int deep = -1;
        private int deepFrom;
        private int next;
        private int seen;
        /** The lowest ground around each 4 by 4 columns. */
        private final int[] low = new int[16];
        private final List<BlockPos> filled = new ArrayList<>();
        /** Air that is high enough up for lava, but that it cannot get to. */
        private final Set<BlockPos> dry = new HashSet<>();
    }

    private final Land land;
    private final LowGround ground;
    private final Map<Spot, Pool> pools = new HashMap<>();
    private Set<Spot> near = Set.of();
    private int age;
    /** Ticks between two steps up where it is behind. */
    private int pause = 1;
    /** Floors and walls keep it out. */
    private boolean held;

    UnderLava(Land land) {
        this.land = land;
        this.ground = new LowGround(this::groundOf);
    }

    /** The highest block of a column that is not water, a plant, a tree or something players put there. */
    private int groundOf(int x, int z) {
        LevelChunk chunk = land.chunk(x >> 4, z >> 4);
        if (chunk == null) return LowGround.UNKNOWN;
        int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
        for (int bottom = land.level.getMinY(); y > bottom; y--) {
            BlockState state = chunk.getBlockState(x, y, z);
            if (state.isAir() || state.liquid() || state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)
                    || land.placed(x, y, z)
                    || state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) continue;
            break;
        }
        return y;
    }

    /**
     * One tick.
     *
     * @param chunks how many chunks wide the square around each player is
     * @param below  how many blocks under the ground it stops
     * @param risen  how much of the rise is over, 0 to 1
     * @param speed  how fast it comes up where it is behind, in blocks a second
     * @param held   what players built keeps it out until there is a hole
     */
    void tick(Collection<? extends Player> players, int chunks, int below, double risen, double speed, boolean held) {
        age++;
        this.held = held;
        pause = (int) Math.max(1, Math.round(20 * CATCH_UP_LAYERS / speed));
        if (age % LOOK_EVERY == 1) look(players, chunks, below);
        int target = below + (int) Math.ceil(DEPTH * (1 - Math.max(0, Math.min(1, risen))));
        int steps = STEPS_PER_TICK;
        boolean drained = false;
        for (Iterator<Map.Entry<Spot, Pool>> all = pools.entrySet().iterator(); all.hasNext(); ) {
            var entry = all.next();
            Pool pool = entry.getValue();
            if (!near.contains(entry.getKey())) {
                // One chunk a tick: it is sent again as well
                if (!drained && age - pool.seen > DRAIN_AFTER) {
                    drained = true;
                    drain(pool);
                    all.remove();
                }
                continue;
            }
            pool.seen = age;
            if (!pool.dry.isEmpty() && (age + entry.getKey().hashCode()) % FLOW_EVERY == 0) flow(pool);
            if (steps > 0 && age >= pool.next && rise(entry.getKey(), pool, target)) steps--;
        }
    }

    private void look(Collection<? extends Player> players, int chunks, int below) {
        near = new HashSet<>();
        for (Player player : players) {
            Location at = player.getLocation();
            // An even number of chunks leans to the side of the chunk the player is on
            int fromX = Math.floorDiv(at.getBlockX() - chunks * 8 + 8, 16), fromZ = Math.floorDiv(at.getBlockZ() - chunks * 8 + 8, 16);
            for (int x = fromX; x < fromX + chunks; x++) {
                for (int z = fromZ; z < fromZ + chunks; z++) {
                    Spot spot = new Spot(x, z);
                    if (land.chunk(x, z) == null || !near.add(spot)) continue;
                    pools.computeIfAbsent(spot, s -> {
                        Pool pool = new Pool();
                        pool.level = pool.bottom = below + DEPTH + 1;
                        for (int i = 0; i < 16; i++) pool.low[i] = ground.around((s.x << 4) + (i & 3) * 4, (s.z << 4) + (i >> 2) * 4);
                        return pool;
                    });
                }
            }
            deep(at);
        }
    }

    /** Someone is below all of the lava, so it has to come from further down for them. */
    private void deep(Location at) {
        int low = ground.around(at.getBlockX(), at.getBlockZ());
        if (low == LowGround.UNKNOWN) return;
        int level = low - at.getBlockY();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Pool pool = pools.get(new Spot((at.getBlockX() >> 4) + dx, (at.getBlockZ() >> 4) + dz));
                if (pool == null || pool.deep >= 0 || level < pool.bottom - 1) continue;
                pool.deepFrom = pool.bottom;
                pool.bottom = pool.deep = level + DEEP_START;
            }
        }
    }

    /** Lets a pool come up by a layer, or a few when it is behind. */
    private boolean rise(Spot spot, Pool pool, int target) {
        boolean changed = false;
        if (pool.deep >= 0) {
            changed = layer(spot, pool, pool.deep--);
            if (pool.deep < pool.deepFrom) pool.deep = -1;
        } else if (pool.level > target) {
            for (int i = 0; i < CATCH_UP_LAYERS && pool.level > target; i++) changed |= layer(spot, pool, --pool.level);
        } else {
            return false;
        }
        pool.next = age + pause;
        return changed;
    }

    private boolean layer(Spot spot, Pool pool, int level) {
        int before = pool.filled.size();
        for (int i = 0; i < 256; i++) {
            int x = (spot.x << 4) + (i & 15), z = (spot.z << 4) + (i >> 4), low = pool.low[i >> 6 << 2 | (i & 15) >> 2];
            if (low == LowGround.UNKNOWN) continue;
            BlockState there = land.state(x, low - level, z);
            if (there == null || !there.isAir()) continue;
            BlockPos pos = new BlockPos(x, low - level, z);
            if (!seeps(pos)) pool.dry.add(pos);
            else if (land.set(pos, LAVA, Land.Tell.CHUNK)) pool.filled.add(pos);
        }
        return pool.filled.size() > before;
    }

    /** Does it come up here out of what is below? */
    private boolean seeps(BlockPos pos) {
        if (!held) return true;
        for (int down = 1; down <= DEPTH; down++) {
            int y = pos.getY() - down;
            BlockState under = land.state(pos.getX(), y, pos.getZ());
            if (under == null || under.liquid()) return true;
            if (land.at(pos.getX(), y, pos.getZ()) != null) return !land.built(pos.getX(), y, pos.getZ());
        }
        return true;
    }

    /** Runs into what it could not get to before, where lava is under it or next to it by now. */
    private void flow(Pool pool) {
        List<BlockPos> now = new ArrayList<>();
        for (Iterator<BlockPos> all = pool.dry.iterator(); all.hasNext(); ) {
            BlockPos pos = all.next();
            BlockState there = land.state(pos.getX(), pos.getY(), pos.getZ());
            if (there == null) continue;
            if (there.is(Blocks.LAVA)) all.remove();
            else if (there.isAir() && (!held || isBeside(pos))) now.add(pos);
        }
        for (BlockPos pos : now) {
            pool.dry.remove(pos);
            if (land.set(pos, LAVA, Land.Tell.BLOCK)) pool.filled.add(pos);
        }
    }

    private boolean isBeside(BlockPos pos) {
        for (Direction side : Direction.values()) {
            if (side == Direction.UP) continue;
            BlockState next = land.state(pos.getX() + side.getStepX(), pos.getY() + side.getStepY(), pos.getZ() + side.getStepZ());
            if (next != null && next.is(Blocks.LAVA)) return true;
        }
        return false;
    }

    private void drain(Pool pool) {
        for (BlockPos pos : pool.filled) {
            BlockState there = land.state(pos.getX(), pos.getY(), pos.getZ());
            if (there != null && there.is(Blocks.LAVA)) land.set(pos, Land.AIR, Land.Tell.CHUNK);
        }
        pool.filled.clear();
    }

    /** Are they in lava, of any kind? */
    boolean holds(Location feet) {
        int x = feet.getBlockX(), y = feet.getBlockY(), z = feet.getBlockZ();
        BlockState low = land.state(x, y, z), high = land.state(x, y + 1, z);
        return low != null && low.is(Blocks.LAVA) || high != null && high.is(Blocks.LAVA);
    }

    /** How strongly someone feels the lava under them, 0 to 1. Close to it far more than a few blocks up. */
    double warmth(Location feet) {
        int x = feet.getBlockX(), y = feet.getBlockY(), z = feet.getBlockZ();
        for (int down = 0; down <= LowGround.FELT; down++) {
            BlockState state = land.state(x, y - down, z);
            if (state != null && state.is(Blocks.LAVA)) return LowGround.warmth(down);
        }
        return 0;
    }

    /** Lets players hear and see that it is under them. */
    void rumble(Player player) {
        if (warmth(player.getLocation()) <= 0) return;
        Location feet = player.getLocation();
        player.playSound(feet.clone().subtract(0, 3, 0), Sound.BLOCK_LAVA_AMBIENT, SoundCategory.AMBIENT, 0.7f, 0.6f);
        player.spawnParticle(Particle.SMALL_FLAME, feet.add(0, 0.1, 0), 3, 0.6, 0, 0.6, 0.005);
    }

    int blocks() {
        return pools.values().stream().mapToInt(pool -> pool.filled.size()).sum();
    }
}
