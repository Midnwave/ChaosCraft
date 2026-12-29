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
import java.util.UUID;

/**
 * The lava under the players. In the chunks around each of them it fills caves and cellars, up to a few
 * blocks under the ground of each place: the lowest ground nearby, so it never shows in the open. It
 * comes from deep down in the first minutes, follows the players and drains behind them.
 *
 * <p>Levels here count down from the ground: 6 is six blocks under it. Only air turns to lava, one
 * layer of a chunk at a time, and a changed chunk is sent again whole.
 *
 * <p>It seeps up through the land, but not through a floor that somebody has built. It gets into a cellar when its
 * floor or a wall has a hole. What is dug later fills up as well, from where the lava already is.
 *
 * <p>Who hides too far under the surface is hunted by it: there it melts its way up to them through the rock, see
 * {@link LavaChase}.
 */
final class UnderLava implements LavaChase.Rock {
    private static final BlockState LAVA = Blocks.LAVA.defaultBlockState(), MAGMA = Blocks.MAGMA_BLOCK.defaultBlockState();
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
    /** How often it gnaws at what is built in its way, and is heard while it is coming. */
    private static final int GNAW_EVERY = 10, HEARD_EVERY = 24;

    private record Spot(int x, int z) {}

    /**
     * How it behaves.
     *
     * @param chunks    how many chunks wide the square around each player is
     * @param below     how many blocks under the ground it stops
     * @param risen     how much of the rise is over, 0 to 1
     * @param speed     how fast it comes up where it is behind, in blocks a second
     * @param held      what players built keeps it out until there is a hole
     * @param hunts     it comes for who is too deep
     * @param tooDeep   who is more than this many blocks under the surface
     * @param huntSpeed how fast it comes for them, in blocks a second
     */
    record Rules(int chunks, int below, double risen, double speed, boolean held, boolean hunts, int tooDeep, double huntSpeed) {}

    /** The lava that is after one player. */
    private static final class Hunt {
        private final LavaChase chase = new LavaChase();
        private int next;
    }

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
        /** What was there where it has melted something. */
        private final Map<BlockPos, BlockState> melted = new HashMap<>();
        /** Air that is high enough up for lava, but that it cannot get to. */
        private final Set<BlockPos> dry = new HashSet<>();
    }

    private final DaybreakMode mode;
    private final Land land;
    private final LowGround ground;
    private final Map<Spot, Pool> pools = new HashMap<>();
    private final Map<UUID, Hunt> hunts = new HashMap<>();
    /** It comes for somebody now, so it may be higher than it is elsewhere. */
    private boolean hunting;
    /** How fast it gnaws at this moment. */
    private double gnaws;
    private int below;
    private Set<Spot> near = Set.of();
    private int age;
    /** Ticks between two steps up where it is behind. */
    private int pause = 1;
    /** Floors and walls keep it out. */
    private boolean held;

    UnderLava(DaybreakMode mode, Land land) {
        this.mode = mode;
        this.land = land;
        this.ground = new LowGround(this::groundOf);
    }

    /** The highest block of a column that is not water, a plant, a tree or something that was built. */
    private int groundOf(int x, int z) {
        LevelChunk chunk = land.chunk(x >> 4, z >> 4);
        if (chunk == null) return LowGround.UNKNOWN;
        int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
        for (int bottom = land.level.getMinY(); y > bottom; y--) {
            BlockState state = chunk.getBlockState(x, y, z);
            if (state.isAir() || state.liquid() || state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)
                    || land.built(x, y, z)
                    || state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) continue;
            break;
        }
        return y;
    }

    /** One tick. */
    void tick(Collection<? extends Player> players, Rules rules) {
        age++;
        held = rules.held;
        below = rules.below;
        pause = (int) Math.max(1, Math.round(20 * CATCH_UP_LAYERS / rules.speed));
        if (age % LOOK_EVERY == 1) look(players, rules.chunks);
        for (Player player : players) {
            hunt(player, rules);
            if (!hunts.containsKey(player.getUniqueId()) && (age + player.getEntityId()) % FLOW_EVERY == 0) {
                LavaChase.spread(this, mode.room(player).cells(), Integer.MAX_VALUE);
            }
        }
        if (age % LOOK_EVERY == 0) hunts.keySet().retainAll(players.stream().map(Player::getUniqueId).toList());
        int target = below + (int) Math.ceil(DEPTH * (1 - Math.max(0, Math.min(1, rules.risen))));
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

    private void look(Collection<? extends Player> players, int chunks) {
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
            // A ravine is not underground
            if (there == null || !there.isAir() || land.open(x, low - level, z)) continue;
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
        pool.melted.forEach((pos, before) -> {
            BlockState there = land.state(pos.getX(), pos.getY(), pos.getZ());
            if (there != null && (there.is(Blocks.LAVA) || there == MAGMA)) land.set(pos, before, Land.Tell.CHUNK);
        });
        pool.melted.clear();
    }

    // ---- Who is too deep ----

    /** Comes for someone, or leaves them alone again once they are up where it does not get. */
    private void hunt(Player player, Rules rules) {
        Location feet = player.getLocation();
        int x = feet.getBlockX(), y = feet.getBlockY(), z = feet.getBlockZ();
        int surface = rules.hunts ? ground.surface(x, z) : LowGround.UNKNOWN;
        Hunt hunt = hunts.get(player.getUniqueId());
        int deep = surface == LowGround.UNKNOWN ? 0 : surface - y;
        if (deep <= (hunt == null ? rules.tooDeep : Math.min(rules.tooDeep, below))) {
            hunts.remove(player.getUniqueId());
            return;
        }
        if (hunt == null) {
            hunts.put(player.getUniqueId(), hunt = new Hunt());
            player.playSound(player, Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, SoundCategory.AMBIENT, 0.8f, 0.5f);
            player.playSound(player, Sound.BLOCK_LAVA_AMBIENT, SoundCategory.AMBIENT, 1.5f, 0.5f);
            mode.tip(player, "Too deep! Lava is coming up under you");
        }
        hunting = true;
        if (age >= hunt.next) {
            hunt.next = age + (int) Math.max(1, Math.round(20 / rules.huntSpeed));
            hunt.chase.rise(this, x, y, z, mode.room(player).cells(), held);
        }
        if (held && age % GNAW_EVERY == 0) {
            gnaws = GNAW_EVERY / 20.0 * mode.grudge().burns(player);
            hunt.chase.gnaw(this, x, z);
        }
        hunting = false;
        if (age % HEARD_EVERY == 0) {
            float near = (float) Math.clamp(1 - (y - hunt.chase.level()) / (double) LavaChase.START, 0, 1);
            player.playSound(feet.clone().subtract(0, 2, 0), Sound.BLOCK_LAVA_POP, SoundCategory.AMBIENT, 0.6f + near, 0.5f + 0.7f * near);
            land.world.spawnParticle(Particle.SMOKE, feet.clone().add(0, 0.1, 0), 4 + (int) (14 * near), 1.2, 0.05, 1.2, 0.01);
        }
    }

    @Override
    public LavaChase.What at(int x, int y, int z) {
        BlockState state = land.state(x, y, z);
        if (state == null) return LavaChase.What.FIRM;
        if (state.isAir()) return LavaChase.What.FREE;
        if (state.is(Blocks.LAVA)) return LavaChase.What.LAVA;
        if (state.hasBlockEntity()) return LavaChase.What.FIRM;
        HeatMap.Stuff stuff = land.at(x, y, z);
        // Water, plants, torches and thin bars are nothing to it
        if (stuff == null) return LavaChase.What.FREE;
        if (stuff.seconds() == Double.POSITIVE_INFINITY) return LavaChase.What.FIRM;
        return land.built(x, y, z) ? LavaChase.What.BUILT : LavaChase.What.LAND;
    }

    @Override
    public int top(int x, int z) {
        if (hunting) {
            int here = ground.here(x, z);
            return here == LowGround.UNKNOWN ? LowGround.UNKNOWN : here - below;
        }
        Pool pool = pools.get(new Spot(x >> 4, z >> 4));
        int low = pool == null ? LowGround.UNKNOWN : pool.low[(z & 15) >> 2 << 2 | (x & 15) >> 2];
        return low == LowGround.UNKNOWN ? LowGround.UNKNOWN : low - pool.level;
    }

    @Override
    public void pour(int x, int y, int z) {
        put(new BlockPos(x, y, z), LAVA);
    }

    @Override
    public void glow(int x, int y, int z) {
        put(new BlockPos(x, y, z), MAGMA);
        land.world.spawnParticle(Particle.LAVA, x + 0.5, y + 1.1, z + 0.5, 1);
    }

    private void put(BlockPos pos, BlockState what) {
        Pool pool = pools.get(new Spot(pos.getX() >> 4, pos.getZ() >> 4));
        BlockState before = land.state(pos.getX(), pos.getY(), pos.getZ());
        if (pool == null || before == null || !land.set(pos, what, Land.Tell.BLOCK)) return;
        mode.heat().map().forget(pos.getX(), pos.getY(), pos.getZ());
        if (before.isAir()) pool.filled.add(pos);
        else pool.melted.putIfAbsent(pos, before);
    }

    @Override
    public void gnaw(int x, int y, int z) {
        HeatMap.Stuff stuff = land.at(x, y, z);
        if (stuff == null) return;
        mode.heat().map().heat(x, y, z, gnaws / stuff.seconds());
        if (Math.random() < 0.1) land.world.playSound(new Location(land.world, x, y, z), Sound.BLOCK_FURNACE_FIRE_CRACKLE, SoundCategory.BLOCKS, 1.2f, 0.6f);
    }

    /** Is it coming for this player? */
    boolean hunts(Player player) {
        return hunts.containsKey(player.getUniqueId());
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
        return pools.values().stream().mapToInt(pool -> pool.filled.size() + pool.melted.size()).sum();
    }
}
