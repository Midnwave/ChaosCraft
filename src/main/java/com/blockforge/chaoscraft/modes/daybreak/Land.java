package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.terrain.Place;
import com.blockforge.chaoscraft.api.terrain.Terrain;
import com.blockforge.chaoscraft.api.terrain.WorldRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.bukkit.World;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * The world while Daybreak runs, and what each block of it is to the sun.
 */
final class Land extends Terrain implements HeatMap.World {
    private static final int TOP_LASTS = 100;
    /** Marks a block the sun shines through, as a map cannot tell null from not known yet. */
    static final HeatMap.Stuff OPEN = new HeatMap.Stuff("", 0, false, false);

    private record Top(int y, int until) {}

    /** Is something in front of the sun on this line? See {@link HeatMap.World#cloudy}. */
    interface BiIntPredicate {
        boolean over(double p, int z);
    }

    private final Supplier<SunBlocks> table;
    private final Map<BlockState, HeatMap.Stuff> stuff = new IdentityHashMap<>();
    private final Map<Long, Top> tops = new HashMap<>();
    private final long seed = System.nanoTime();
    private SunBlocks known;
    private BiIntPredicate shade = (p, z) -> false;
    private double doomed;

    Land(World world, WorldRecord record, Supplier<SunBlocks> table, Logger log) {
        super("Daybreak", world, record, log);
        this.table = table;
    }

    /** Once a tick, before anything else is done to the land. */
    void tick(double doomed) {
        tick();
        this.doomed = doomed;
        if (known != table.get()) {
            known = table.get();
            stuff.clear();
        }
        if (age() % TOP_LASTS == 0) tops.values().removeIf(top -> top.until < age());
    }

    // ---- Reading ----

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
    public boolean doomed(int x, int y, int z) {
        if (doomed <= 0) return false;
        long mixed = (Place.pack(x, y, z) ^ seed) * 0x9E3779B97F4A7C15L;
        return (mixed >>> 40) / (double) (1 << 24) < doomed;
    }

    @Override
    public int highest(int chunkX, int chunkZ) {
        long key = Place.pack(chunkX, 0, chunkZ);
        Top top = tops.get(key);
        if (top != null && top.until >= age()) return top.y;
        int highest = level.getMinY();
        LevelChunk chunk = chunk(chunkX, chunkZ);
        if (chunk != null) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    highest = Math.max(highest, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
                }
            }
        }
        tops.put(key, new Top(highest, age() + TOP_LASTS));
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
}
