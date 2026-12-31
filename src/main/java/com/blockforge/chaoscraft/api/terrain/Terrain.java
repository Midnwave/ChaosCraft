package com.blockforge.chaoscraft.api.terrain;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.logging.Logger;

/**
 * The world while a mode that changes it runs. Everything the mode does to blocks goes through here: it is
 * written down in the {@link WorldRecord} so it can be put back, nothing drops, nothing next to it gets an
 * update, and blocks with contents are never touched.
 */
public class Terrain {
    public static final BlockState AIR = Blocks.AIR.defaultBlockState();
    /** No drops, no neighbour updates, no side effects at all. */
    public static final int FLAGS = Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    /** Chunks around each player that hear about each block at once; those further off are sent again whole. */
    private static final int CLOSE_CHUNKS = 3;
    private static final int RESEND_CLOSE = 4, RESEND_FAR = 2;
    /** Nothing changes when the disk has less room than this, in bytes, as the server has to save the world there as well. */
    private static final long ROOM = 512L << 20;
    private static final int LOOK_FOR_ROOM = 100;

    public final World world;
    public final ServerLevel level;
    private final String name;
    private final WorldRecord record;
    private final Logger log;
    private final StaleChunks stale = new StaleChunks();
    /** Where players put something down in this round, and what was there before it. */
    private final Map<Long, BlockState> placed = new HashMap<>();
    /** Blocks the mode has given out, which are only lent. */
    private final Set<Long> lent = new HashSet<>();
    /** What players built that is there for good: when the mode breaks it, it comes back like the land. */
    private final Set<Long> kept = new HashSet<>();
    /** Those of them that were given out. Who takes one down again only gets back what was lent to them. */
    private final Set<Long> borrowed = new HashSet<>();
    /** Those of them the mode has done something to without breaking them, like a door that was blown open. */
    private final Set<Long> swung = new HashSet<>();
    /** Hears about every block that changes, while a film is made. */
    private BiConsumer<BlockPos, BlockState> witness;
    private int age;
    /** What changes cannot be written down, so nothing may: it could not be put back. */
    private boolean stuck;
    private boolean cramped;
    private boolean complained;

    private LevelChunk last;
    private int lastX, lastZ;

    /** @param name what the mode is called in the log */
    public Terrain(String name, World world, WorldRecord record, Logger log) {
        this.name = name;
        this.world = world;
        this.level = ((CraftWorld) world).getHandle();
        this.record = record;
        this.log = log;
    }

    /** Once a tick, before anything else is done to the land. */
    public void tick() {
        age++;
        last = null;
        stale.viewers(viewers(world), CLOSE_CHUNKS);
        resend(RESEND_CLOSE, RESEND_FAR);
    }

    /** Once a tick, after everything: what changed goes to disk, before the server saves the world. */
    public void flush() {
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
        log.warning("[" + name + "] Cannot write down what changes in the world, so all blocks are left alone until that works again: "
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
    public int age() {
        return age;
    }

    // ---- Reading ----

    /** The chunk when it is loaded, or null. */
    public LevelChunk chunk(int chunkX, int chunkZ) {
        if (last != null && lastX == chunkX && lastZ == chunkZ) return last;
        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
        if (chunk == null) return null;
        last = chunk;
        lastX = chunkX;
        lastZ = chunkZ;
        return chunk;
    }

    /** The block there, or null where nothing is loaded or the world ends. */
    public BlockState state(int x, int y, int z) {
        if (level.isOutsideBuildHeight(y)) return null;
        LevelChunk chunk = chunk(x >> 4, z >> 4);
        return chunk == null ? null : chunk.getBlockState(x, y, z);
    }

    /** The highest block of this column that is not air, or the bottom of the world where nothing is loaded. */
    public int top(int x, int z) {
        LevelChunk chunk = chunk(x >> 4, z >> 4);
        return chunk == null ? level.getMinY() : chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
    }

    /** The highest block of this column that something could stand on, leaves left out. */
    public int ground(int x, int z) {
        LevelChunk chunk = chunk(x >> 4, z >> 4);
        return chunk == null ? level.getMinY() : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
    }

    /** Did a player put it there in this round? */
    public boolean placed(int x, int y, int z) {
        return placed.containsKey(Place.pack(x, y, z));
    }

    // ---- Changing ----

    /** How players hear about a change: with the block itself, or when its chunk is sent again. */
    public enum Tell { BLOCK, CHUNK }

    /** @return false when it is not loaded, has contents or already is that */
    public boolean set(BlockPos pos, BlockState to, Tell tell) {
        if (stuck || level.isOutsideBuildHeight(pos)) return false;
        LevelChunk chunk = chunk(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return false;
        BlockState from = chunk.getBlockState(pos);
        if (from == to || from.hasBlockEntity()) return false;
        long place = Place.pack(pos.getX(), pos.getY(), pos.getZ());
        BlockState under = placed.remove(place);
        note(place, kept.contains(place) ? null : under, from, to);
        kept.remove(place);
        swung.remove(place);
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
    public void witness(BiConsumer<BlockPos, BlockState> witness) {
        this.witness = witness;
    }

    /** Makes something else out of a block. When a player had put it there it still counts as theirs, but goes at the end. */
    public boolean turn(BlockPos pos, BlockState to) {
        long place = Place.pack(pos.getX(), pos.getY(), pos.getZ());
        BlockState under = placed.get(place);
        if (!set(pos, to, Tell.BLOCK)) return false;
        if (under != null) {
            placed.put(place, under);
            lent.add(place);
        }
        return true;
    }

    /** Changes how a block stands, like a door that is blown open. It is still whose it was. */
    public void swing(BlockPos pos, BlockState to) {
        BlockState from = state(pos.getX(), pos.getY(), pos.getZ());
        if (stuck || from == null || from == to || from.hasBlockEntity()) return;
        long place = Place.pack(pos.getX(), pos.getY(), pos.getZ());
        if (!placed.containsKey(place) || lent.contains(place) || kept.contains(place)) note(place, null, from, to);
        if (kept.contains(place)) swung.add(place);
        write(chunk(pos.getX() >> 4, pos.getZ() >> 4), pos, from, to, Tell.BLOCK);
    }

    /** @param under what was there before a player put something down, or null when nobody did */
    private void note(long place, BlockState under, BlockState from, BlockState to) {
        int before = Block.getId(from), after = Block.getId(to);
        // What players have built is there for good, also where the mode had made a hole before that
        if (kept.contains(place) && !swung.contains(place) && !lent.contains(place)) record.anew(place, before, after);
        else record.changed(place, under == null ? null : Integer.valueOf(Block.getId(under)), before, after);
    }

    /** Takes a block away, with everything that hung on it or stood on it. */
    public boolean burn(BlockPos pos) {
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
    public void playerPlaced(int x, int y, int z, BlockState before) {
        long place = Place.pack(x, y, z);
        placed.putIfAbsent(place, before);
        lent.remove(place);
        borrowed.remove(place);
    }

    /**
     * A player put a block down that belongs to the land from now on: when the mode breaks it, it comes back.
     *
     * @param before   what was there until then
     * @param borrowed it came from a crate or the kit
     */
    public void stays(BlockPos pos, BlockState before, boolean borrowed) {
        long place = Place.pack(pos.getX(), pos.getY(), pos.getZ());
        placed.putIfAbsent(place, before);
        kept.add(place);
        lent.remove(place);
        if (borrowed) this.borrowed.add(place);
        else this.borrowed.remove(place);
    }

    public void playerBroke(int x, int y, int z) {
        long place = Place.pack(x, y, z);
        BlockState under = placed.remove(place);
        kept.remove(place);
        swung.remove(place);
        // Nothing flows during the round, so the water they had built into has to be put back at the end
        if (under != null && under.liquid() && !record.has(place)) note(place, null, under, AIR);
    }

    /** A block that is only lent for the round, from a crate or the kit: it goes away again at the end. */
    public void lent(BlockPos pos, BlockState before, BlockState now) {
        long place = Place.pack(pos.getX(), pos.getY(), pos.getZ());
        placed.put(place, before);
        lent.add(place);
        note(place, null, before, now);
    }

    /** Puts something in place of whatever is there, for as long as the round lasts or for good. */
    public void build(BlockPos pos, BlockState to, boolean forGood) {
        LevelChunk chunk = level.isOutsideBuildHeight(pos) ? null : chunk(pos.getX() >> 4, pos.getZ() >> 4);
        BlockState from = chunk == null ? null : chunk.getBlockState(pos);
        if (stuck || from == null || from.hasBlockEntity()) return;
        long place = Place.pack(pos.getX(), pos.getY(), pos.getZ());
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
    public boolean takeLent(int x, int y, int z) {
        long place = Place.pack(x, y, z);
        return lent.remove(place) | borrowed.remove(place);
    }

    /** What players built and is still there, so that putting the land back leaves it alone. */
    public Set<Long> built() {
        Set<Long> built = new HashSet<>(placed.keySet());
        built.removeAll(lent);
        built.removeAll(swung);
        return built;
    }

    public WorldRecord record() {
        return record;
    }
}
