package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.terrain.StaleChunks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * The world while Daybreak runs. Everything the mode does to blocks goes through here: it is written
 * down in the {@link WorldRecord} so it can be put back, nothing drops, nothing next to it gets an
 * update, and blocks with contents are never touched.
 */
final class Land implements HeatMap.World {
    static final BlockState AIR = Blocks.AIR.defaultBlockState();
    /** No drops, no neighbour updates, no side effects at all. */
    static final int FLAGS = Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    /** Chunks around each player that hear about each block at once; those further off are sent again whole. */
    private static final int CLOSE_CHUNKS = 3;
    private static final int RESEND_CLOSE = 4, RESEND_FAR = 2;
    private static final int TOP_LASTS = 100;
    /** Nothing burns when the disk has less room than this, in bytes, as the server has to save the world there as well. */
    private static final long ROOM = 512L << 20;
    private static final int LOOK_FOR_ROOM = 100;
    /** Marks a block the sun shines through, as a map cannot tell null from not known yet. */
    static final HeatMap.Stuff OPEN = new HeatMap.Stuff("", 0, false, false);

    private record Top(int y, int until) {}

    /** Is something in front of the sun on this line? See {@link HeatMap.World#cloudy}. */
    interface BiIntPredicate {
        boolean over(double p, int z);
    }

    final World world;
    final ServerLevel level;
    private final WorldRecord record;
    private final Logger log;
    private final StaleChunks stale = new StaleChunks();
    /** Where players put something down in this round, and what was there before it. */
    private final Map<Long, BlockState> placed = new HashMap<>();
    /** Blocks from crates and the kit, which are only lent. */
    private final Set<Long> lent = new HashSet<>();
    /** What was built before sunrise and is there for good: when it burns it comes back like the land. */
    private final Set<Long> kept = new HashSet<>();
    /** Those of them from a crate or the kit. Who takes one down again only gets back what was lent to them. */
    private final Set<Long> borrowed = new HashSet<>();
    /** Those of them the sun has done something to without burning them, like a door that was blown open. */
    private final Set<Long> swung = new HashSet<>();
    private final Supplier<SunBlocks> table;
    private final Map<BlockState, HeatMap.Stuff> stuff = new IdentityHashMap<>();
    private final Map<Long, Top> tops = new HashMap<>();
    private final long seed = System.nanoTime();
    private SunBlocks known;
    private BiIntPredicate shade = (p, z) -> false;
    /** Hears about every block that changes, while a film is made. */
    private BiConsumer<BlockPos, BlockState> witness;
    private double doomed;
    private int age;
    /** What changes cannot be written down, so nothing may: it could not be put back. */
    private boolean stuck;
    private boolean cramped;
    private boolean complained;

    private LevelChunk last;
    private int lastX, lastZ;

    Land(World world, WorldRecord record, Supplier<SunBlocks> table, Logger log) {
        this.world = world;
        this.level = ((CraftWorld) world).getHandle();
        this.record = record;
        this.table = table;
        this.log = log;
    }

    /** Once a tick, before anything else is done to the land. */
    void tick(double doomed) {
        age++;
        last = null;
        this.doomed = doomed;
        if (known != table.get()) {
            known = table.get();
            stuff.clear();
        }
        if (age % TOP_LASTS == 0) tops.values().removeIf(top -> top.until < age);
        stale.viewers(viewers(world), CLOSE_CHUNKS);
        resend(RESEND_CLOSE, RESEND_FAR);
    }

    /** Once a tick, after everything: what changed goes to disk, before the server saves the world. */
    void flush() {
        if (age % LOOK_FOR_ROOM == 1) cramped = record.room() < ROOM;
        String problem = cramped ? "the disk is almost full" : null;
        try {
            record.flush();
        } catch (IOException e) {
            problem = e.getMessage();
        }
        stuck = problem != null;
        if (!stuck || complained) return;
        complained = true;
        log.warning("[Daybreak] Cannot write down what changes in the world, so the sun leaves all blocks alone until that works again: "
                + problem);
    }

    private static List<StaleChunks.Spot> viewers(World world) {
        List<StaleChunks.Spot> spots = new ArrayList<>();
        for (Player player : world.getPlayers()) {
            if (player.getGameMode() == GameMode.SPECTATOR) continue;
            spots.add(new StaleChunks.Spot(player.getLocation().getBlockX() >> 4, player.getLocation().getBlockZ() >> 4));
        }
        return spots;
    }

    @SuppressWarnings("deprecation") // refreshChunk is still the way to send a chunk again
    private void resend(int close, int far) {
        for (StaleChunks.Spot spot : stale.nearest(close, far)) world.refreshChunk(spot.x(), spot.z());
    }

    /** Ticks since the round began. */
    int age() {
        return age;
    }

    // ---- Reading ----

    /** The chunk when it is loaded, or null. */
    LevelChunk chunk(int chunkX, int chunkZ) {
        if (last != null && lastX == chunkX && lastZ == chunkZ) return last;
        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
        if (chunk == null) return null;
        last = chunk;
        lastX = chunkX;
        lastZ = chunkZ;
        return chunk;
    }

    /** The block there, or null where nothing is loaded or the world ends. */
    BlockState state(int x, int y, int z) {
        if (level.isOutsideBuildHeight(y)) return null;
        LevelChunk chunk = chunk(x >> 4, z >> 4);
        return chunk == null ? null : chunk.getBlockState(x, y, z);
    }

    /** The highest block of this column that is not air, or the bottom of the world where nothing is loaded. */
    int top(int x, int z) {
        LevelChunk chunk = chunk(x >> 4, z >> 4);
        return chunk == null ? level.getMinY() : chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
    }

    /** The highest block of this column that something could stand on, leaves left out. */
    int ground(int x, int z) {
        LevelChunk chunk = chunk(x >> 4, z >> 4);
        return chunk == null ? level.getMinY() : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
    }

    @Override
    public HeatMap.Stuff at(int x, int y, int z) {
        BlockState state = state(x, y, z);
        if (state == null || state.isAir()) return null;
        HeatMap.Stuff what = stuff.get(state);
        if (what == null) {
            what = look(state, known);
            stuff.put(state, what);
        }
        return what == OPEN ? null : what;
    }

    /** What a block is to the sun, by its shape and its row in the table; {@link #OPEN} when it gives no shade. */
    static HeatMap.Stuff look(BlockState state, SunBlocks table) {
        if (state.liquid() || state.is(BlockTags.BARS) || state.is(BlockTags.FENCES) || state.is(BlockTags.FENCE_GATES)
                || state.is(BlockTags.CHAINS) || state.is(BlockTags.CLIMBABLE)) return OPEN;
        if (state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN)) return OPEN;
        VoxelShape shape = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        if (shape.isEmpty()) return OPEN;
        int full = 0;
        for (Direction.Axis axis : Direction.Axis.values()) {
            if (shape.max(axis) - shape.min(axis) > 0.98) full++;
        }
        // A slab, a door or a pane is thin one way only; what is thinner lets the sun past it
        if (full < 2) return OPEN;
        String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().toUpperCase(Locale.ROOT);
        SunBlocks.Row row = table.of(name);
        boolean endless = state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) < 0;
        return new HeatMap.Stuff(row.name(), endless ? Double.POSITIVE_INFINITY : row.seconds(),
                name.contains("GLASS") && !name.contains("TINTED"), state.hasBlockEntity(), ROCK.stream().anyMatch(state::is));
    }

    /** What mountains are made of. */
    private static final List<TagKey<Block>> ROCK = List.of(BlockTags.OVERWORLD_CARVER_REPLACEABLES, BlockTags.NETHER_CARVER_REPLACEABLES,
            BlockTags.COAL_ORES, BlockTags.IRON_ORES, BlockTags.COPPER_ORES, BlockTags.GOLD_ORES, BlockTags.REDSTONE_ORES,
            BlockTags.LAPIS_ORES, BlockTags.DIAMOND_ORES, BlockTags.EMERALD_ORES);

    /** What else the land is made of, besides rock and trees. */
    private static final Set<Block> GROWN = Set.of(Blocks.CLAY, Blocks.DRIPSTONE_BLOCK, Blocks.AMETHYST_BLOCK, Blocks.BUDDING_AMETHYST,
            Blocks.SMOOTH_BASALT, Blocks.BLACKSTONE, Blocks.MAGMA_BLOCK, Blocks.SCULK, Blocks.BEDROCK, Blocks.BROWN_MUSHROOM_BLOCK,
            Blocks.RED_MUSHROOM_BLOCK, Blocks.MUSHROOM_STEM);

    /** Is there something that somebody has built, in this round or long ago? */
    boolean built(int x, int y, int z) {
        if (placed(x, y, z)) return true;
        BlockState state = state(x, y, z);
        if (state == null || state.isAir() || state.liquid()) return false;
        HeatMap.Stuff what = at(x, y, z);
        if (what == null) return isRailing(state);
        return !what.rock() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.ICE) && !GROWN.contains(state.getBlock());
    }

    /** Is there something solid that belongs to the land? */
    boolean natural(int x, int y, int z) {
        return at(x, y, z) != null && !built(x, y, z);
    }

    /** Can something that flies get through here? The sun shines through bars and fences, but nothing else does. */
    boolean passes(int x, int y, int z) {
        BlockState state = state(x, y, z);
        return state == null || at(x, y, z) == null && !isRailing(state);
    }

    private static boolean isRailing(BlockState state) {
        if (state.is(BlockTags.FENCE_GATES)) return !state.getValue(BlockStateProperties.OPEN);
        return state.is(BlockTags.BARS) || state.is(BlockTags.FENCES) || state.is(BlockTags.WALLS);
    }

    @Override
    public boolean placed(int x, int y, int z) {
        return placed.containsKey(HeatMap.pack(x, y, z));
    }

    @Override
    public boolean doomed(int x, int y, int z) {
        if (doomed <= 0) return false;
        long mixed = (HeatMap.pack(x, y, z) ^ seed) * 0x9E3779B97F4A7C15L;
        return (mixed >>> 40) / (double) (1 << 24) < doomed;
    }

    @Override
    public int highest(int chunkX, int chunkZ) {
        long key = HeatMap.pack(chunkX, 0, chunkZ);
        Top top = tops.get(key);
        if (top != null && top.until >= age) return top.y;
        int highest = level.getMinY();
        LevelChunk chunk = chunk(chunkX, chunkZ);
        if (chunk != null) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    highest = Math.max(highest, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
                }
            }
        }
        tops.put(key, new Top(highest, age + TOP_LASTS));
        return highest;
    }

    @Override
    public boolean cloudy(double p, int z) {
        return shade.over(p, z);
    }

    @Override
    public boolean open(int x, int y, int z) {
        // Where nothing is loaded nobody knows, so nothing is in the way
        return chunk(x >> 4, z >> 4) == null || y > top(x, z);
    }

    @Override
    public boolean lava(int x, int y, int z) {
        BlockState state = state(x, y, z);
        return state != null && state.is(Blocks.LAVA);
    }

    /** What drifts over the land and gives shade. */
    void shade(BiIntPredicate shade) {
        this.shade = shade;
    }

    // ---- Changing ----

    /** How players hear about a change: with the block itself, or when its chunk is sent again. */
    enum Tell { BLOCK, CHUNK }

    /** @return false when it is not loaded, has contents or already is that */
    boolean set(BlockPos pos, BlockState to, Tell tell) {
        if (stuck || level.isOutsideBuildHeight(pos)) return false;
        LevelChunk chunk = chunk(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return false;
        BlockState from = chunk.getBlockState(pos);
        if (from == to || from.hasBlockEntity()) return false;
        long place = HeatMap.pack(pos.getX(), pos.getY(), pos.getZ());
        BlockState under = placed.remove(place);
        note(place, kept.remove(place) ? null : under, from, to);
        write(chunk, pos, from, to, tell);
        return true;
    }

    private void write(LevelChunk chunk, BlockPos pos, BlockState from, BlockState to, Tell tell) {
        chunk.setBlockState(pos, to, FLAGS);
        if (witness != null) witness.accept(pos.immutable(), to);
        if (tell == Tell.BLOCK && stale.watched(pos.getX() >> 4, pos.getZ() >> 4)) {
            level.sendBlockUpdated(pos, from, to, Block.UPDATE_CLIENTS);
        } else {
            stale.mark(pos.getX() >> 4, pos.getZ() >> 4);
        }
    }

    /** @param witness who hears about every block that changes from now on, or null for nobody */
    void witness(BiConsumer<BlockPos, BlockState> witness) {
        this.witness = witness;
    }

    /** Makes something else out of a block. When a player had put it there it still counts as theirs, but goes at the end. */
    boolean turn(BlockPos pos, BlockState to) {
        long place = HeatMap.pack(pos.getX(), pos.getY(), pos.getZ());
        BlockState under = placed.get(place);
        if (!set(pos, to, Tell.BLOCK)) return false;
        if (under != null) {
            placed.put(place, under);
            lent.add(place);
        }
        return true;
    }

    /** Changes how a block stands, like a door that is blown open. It is still whose it was. */
    void swing(BlockPos pos, BlockState to) {
        BlockState from = state(pos.getX(), pos.getY(), pos.getZ());
        if (stuck || from == null || from == to || from.hasBlockEntity()) return;
        long place = HeatMap.pack(pos.getX(), pos.getY(), pos.getZ());
        if (kept.contains(place)) swung.add(place);
        if (!placed.containsKey(place) || lent.contains(place) || kept.contains(place)) note(place, null, from, to);
        write(chunk(pos.getX() >> 4, pos.getZ() >> 4), pos, from, to, Tell.BLOCK);
    }

    /** @param under what was there before a player put something down, or null when nobody did */
    private void note(long place, BlockState under, BlockState from, BlockState to) {
        record.changed(place, under == null ? null : Integer.valueOf(Block.getId(under)), Block.getId(from), Block.getId(to));
    }

    /** Turns a block to ash, with everything that hung on it or stood on it. */
    boolean burn(BlockPos pos) {
        BlockState was = state(pos.getX(), pos.getY(), pos.getZ());
        if (!set(pos, AIR, Tell.BLOCK)) return false;
        // Half a door would only be cleared away by the game later, without anyone writing it down
        BlockPos other = otherHalf(pos, was);
        BlockState half = other == null ? null : state(other.getX(), other.getY(), other.getZ());
        if (half != null && half.getBlock() == was.getBlock() && set(other, AIR, Tell.BLOCK)) dropLoose(other, 0);
        dropLoose(pos, 0);
        return true;
    }

    /** Where the rest of a door, a bed or a tall plant is, or null for a block that is whole. */
    private static BlockPos otherHalf(BlockPos pos, BlockState state) {
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            return state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
        }
        if (!state.hasProperty(BlockStateProperties.BED_PART)) return null;
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return pos.relative(state.getValue(BlockStateProperties.BED_PART) == BedPart.FOOT ? facing : facing.getOpposite());
    }

    private void dropLoose(BlockPos gone, int depth) {
        if (depth > 24) return;
        for (Direction side : Direction.values()) {
            BlockPos at = gone.relative(side);
            BlockState state = state(at.getX(), at.getY(), at.getZ());
            if (state == null || state.isAir() || state.hasBlockEntity() || state.canSurvive(level, at)) continue;
            if (set(at, AIR, Tell.BLOCK)) dropLoose(at, depth + 1);
        }
    }

    // ---- What players do ----

    /** A player put a block down. @param before what was there until then */
    void playerPlaced(int x, int y, int z, BlockState before) {
        long place = HeatMap.pack(x, y, z);
        placed.putIfAbsent(place, before);
        lent.remove(place);
        borrowed.remove(place);
    }

    /**
     * A player put a block down before sunrise, and it belongs to the land from now on.
     *
     * @param before   what was there until then
     * @param borrowed it came from a crate or the kit
     */
    void stays(BlockPos pos, BlockState before, boolean borrowed) {
        long place = HeatMap.pack(pos.getX(), pos.getY(), pos.getZ());
        placed.putIfAbsent(place, before);
        kept.add(place);
        lent.remove(place);
        if (borrowed) this.borrowed.add(place);
        else this.borrowed.remove(place);
    }

    void playerBroke(int x, int y, int z) {
        long place = HeatMap.pack(x, y, z);
        BlockState under = placed.remove(place);
        kept.remove(place);
        swung.remove(place);
        // Nothing flows during the round, so the water they had built into has to be put back at the end
        if (under != null && under.liquid() && !record.has(place)) note(place, null, under, AIR);
    }

    /** A block that is only lent for the round, from a crate or the kit: it goes away again at the end. */
    void lent(BlockPos pos, BlockState before, BlockState now) {
        long place = HeatMap.pack(pos.getX(), pos.getY(), pos.getZ());
        placed.put(place, before);
        lent.add(place);
        note(place, null, before, now);
    }

    /** Puts something in place of whatever is there, for as long as the round lasts or for good. */
    void build(BlockPos pos, BlockState to, boolean forGood) {
        LevelChunk chunk = level.isOutsideBuildHeight(pos) ? null : chunk(pos.getX() >> 4, pos.getZ() >> 4);
        BlockState from = chunk == null ? null : chunk.getBlockState(pos);
        if (stuck || from == null || from.hasBlockEntity()) return;
        long place = HeatMap.pack(pos.getX(), pos.getY(), pos.getZ());
        if (from != to) {
            if (!forGood) note(place, null, from, to);
            write(chunk, pos, from, to, Tell.CHUNK);
        }
        if (to.isAir()) {
            placed.remove(place);
            lent.remove(place);
            kept.remove(place);
        } else if (forGood) {
            stays(pos, from, true);
        } else {
            placed.putIfAbsent(place, from);
            lent.add(place);
        }
    }

    /** A block was broken. @return whether it was one that was only lent */
    boolean takeLent(int x, int y, int z) {
        long place = HeatMap.pack(x, y, z);
        return lent.remove(place) | borrowed.remove(place);
    }

    /** What players built and is still there, so that putting the land back leaves it alone. */
    Set<Long> built() {
        Set<Long> built = new HashSet<>(placed.keySet());
        built.removeAll(lent);
        built.removeAll(swung);
        return built;
    }

    WorldRecord record() {
        return record;
    }
}
