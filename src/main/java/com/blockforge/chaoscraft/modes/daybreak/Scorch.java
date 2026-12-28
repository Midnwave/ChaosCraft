package com.blockforge.chaoscraft.modes.daybreak;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;

/**
 * What the sun does to the land by itself. Grass turns to dirt and plants burn away, trees catch fire,
 * lose their leaves and are left as black trunks, and open water sinks until it is gone.
 *
 * <p>Close to players it goes column by column at random moments, so it looks like the land dies slowly.
 * Further off a chunk is done in one go and sent again once, and water always goes that way, because a
 * game that hears about thousands of single blocks has to work out the light for each of them.
 */
final class Scorch {
    private static final BlockState FIRE = Blocks.FIRE.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState COARSE = Blocks.COARSE_DIRT.defaultBlockState();
    private static final BlockState BUSH = Blocks.DEAD_BUSH.defaultBlockState();
    private static final BlockState CHARRED = Blocks.BASALT.defaultBlockState();

    /** Chunks this near to a player are done column by column. */
    private static final int CLOSE = 2;
    private static final int VISITS_PER_TICK = 200;
    private static final int FIRES = 120, FIRE_TICKS = 90;
    /** How far down a column is looked at, from the top of a tree to the ground. */
    private static final int DEEPEST = 48;
    private static final int LAYERS = 3;
    /** Water costs the most, so it only goes in the chunks nearer than this. */
    private static final int WATER_REACH = 3;
    private static final int LOOK_EVERY = 20;

    private record Spot(int x, int z) {}

    private record Visit(int at, int x, int z) {}

    private record Flame(int until, BlockPos pos) {}

    private final Land land;
    private final Random random = new Random();
    private final PriorityQueue<Visit> visits = new PriorityQueue<>((a, b) -> Integer.compare(a.at, b.at));
    private final Set<Spot> scorched = new HashSet<>();
    private final List<Spot> whole = new ArrayList<>();
    private final List<Flame> flames = new ArrayList<>();
    /** When the water of a chunk sinks again; {@link Integer#MAX_VALUE} once it is dry. */
    private final Map<Spot, Integer> water = new HashMap<>();
    private int age;

    Scorch(Land land) {
        this.land = land;
    }

    /**
     * One tick.
     *
     * @param reach   chunks around each player
     * @param seconds how long the land near players takes to die
     * @param sinking blocks of water that go each second, 0 for none
     * @param most    when this many blocks have changed, nothing more is done
     */
    void tick(Collection<? extends Player> players, boolean plants, int reach, double seconds, double sinking, int most) {
        age++;
        douse();
        if (land.record().size() >= most) return;
        if (age % LOOK_EVERY == 1) look(players, plants, reach, (int) (seconds * 20), sinking > 0);
        if (plants) {
            for (int left = VISITS_PER_TICK; left > 0 && !visits.isEmpty() && visits.peek().at <= age; left--) {
                Visit visit = visits.poll();
                if (column(visit.x, visit.z, false)) {
                    visits.add(new Visit(age + 50 + random.nextInt(70), visit.x, visit.z));
                }
            }
            if (!whole.isEmpty()) wholeChunk(whole.removeLast());
        }
        if (sinking > 0) sink((int) Math.max(5, LAYERS * 20 / sinking));
    }

    /** Finds the chunks that players have come near to. */
    private void look(Collection<? extends Player> players, boolean plants, int reach, int ticks, boolean dry) {
        List<Spot> far = new ArrayList<>();
        for (Player player : players) {
            int px = player.getLocation().getBlockX() >> 4, pz = player.getLocation().getBlockZ() >> 4;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    Spot spot = new Spot(px + dx, pz + dz);
                    if (land.chunk(spot.x, spot.z) == null) continue;
                    if (dry && Math.max(Math.abs(dx), Math.abs(dz)) <= WATER_REACH) water.putIfAbsent(spot, age + random.nextInt(60));
                    if (!plants || scorched.contains(spot)) continue;
                    if (Math.max(Math.abs(dx), Math.abs(dz)) > CLOSE) {
                        far.add(spot);
                        continue;
                    }
                    scorched.add(spot);
                    // What comes near later in the day has been in the sun for a while already
                    int within = Math.max(100, ticks - age);
                    for (int i = 0; i < 256; i++) {
                        visits.add(new Visit(age + random.nextInt(within), (spot.x << 4) + (i & 15), (spot.z << 4) + (i >> 4)));
                    }
                }
            }
        }
        Collections.shuffle(far, random);
        // All of the far ones are done by the time the near ones are
        int due = age >= ticks ? far.size() : (int) Math.ceil(far.size() * (double) LOOK_EVERY / (ticks - age + LOOK_EVERY));
        for (Spot spot : far) {
            if (due-- <= 0) break;
            if (scorched.add(spot)) whole.add(spot);
        }
    }

    private void wholeChunk(Spot spot) {
        if (land.chunk(spot.x, spot.z) == null) {
            scorched.remove(spot);
            return;
        }
        for (int i = 0; i < 256; i++) column((spot.x << 4) + (i & 15), (spot.z << 4) + (i >> 4), true);
    }

    /**
     * Burns what is on top of one column.
     *
     * @param atOnce everything in one go instead of a bit at a time
     * @return true when there is more to burn here later
     */
    private boolean column(int x, int z, boolean atOnce) {
        Land.Tell tell = atOnce ? Land.Tell.CHUNK : Land.Tell.BLOCK;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int top = land.top(x, z);
        int leaves = 0;
        for (int y = top; y > top - DEEPEST; y--) {
            BlockState state = land.state(x, y, z);
            if (state == null) return false;
            if (state.isAir() || state.is(Blocks.FIRE)) continue;
            if (land.placed(x, y, z) || state.hasBlockEntity()) return false;
            pos.set(x, y, z);
            if (state.is(BlockTags.LEAVES)) {
                if (atOnce) {
                    land.set(pos, Land.AIR, tell);
                    continue;
                }
                if (leaves++ == 0 && random.nextInt(3) > 0 && light(pos.above().immutable())) return true;
                land.burn(pos);
                embers(x, y, z);
                if (leaves >= 2) return true;
            } else if (state.is(BlockTags.LOGS)) {
                BlockState charred = CHARRED.setValue(BlockStateProperties.AXIS, state.hasProperty(BlockStateProperties.AXIS)
                        ? state.getValue(BlockStateProperties.AXIS) : Direction.Axis.Y);
                land.set(pos, charred, tell);
            } else if (state.is(BlockTags.SNOW) || state.is(BlockTags.ICE)) {
                land.set(pos, Land.AIR, tell);
            } else if (isGround(state)) {
                land.set(pos, random.nextInt(4) == 0 ? COARSE : DIRT, tell);
                return leaves > 0;
            } else if (!state.getFluidState().isEmpty()) {
                return false;
            } else if (state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) {
                boolean bush = random.nextInt(9) == 0 && state.is(BlockTags.REPLACEABLE) && BUSH.canSurvive(land.level, pos);
                if (bush && !state.is(Blocks.DEAD_BUSH)) land.set(pos, BUSH, tell);
                else if (!state.is(Blocks.DEAD_BUSH)) land.set(pos, Land.AIR, tell);
            } else if (!state.is(Blocks.BASALT)) {
                return leaves > 0;
            }
        }
        return leaves > 0;
    }

    private static boolean isGround(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.DIRT_PATH) || state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.PALE_MOSS_BLOCK)
                || state.is(Blocks.CRIMSON_NYLIUM) || state.is(Blocks.WARPED_NYLIUM) || state.is(Blocks.FARMLAND);
    }

    // ---- Fire ----

    /** Sets a fire that goes out by itself, unless enough is burning already. */
    private boolean light(BlockPos pos) {
        if (flames.size() >= FIRES) return false;
        BlockState there = land.state(pos.getX(), pos.getY(), pos.getZ());
        if (there == null || !there.isAir() || !land.set(pos, FIRE, Land.Tell.BLOCK)) return false;
        flames.add(new Flame(age + FIRE_TICKS / 2 + random.nextInt(FIRE_TICKS), pos));
        if (random.nextInt(4) == 0) {
            land.world.playSound(new Location(land.world, pos.getX(), pos.getY(), pos.getZ()),
                    Sound.BLOCK_FIRE_AMBIENT, SoundCategory.AMBIENT, 1f, 0.8f);
        }
        return true;
    }

    private void douse() {
        flames.removeIf(flame -> {
            if (flame.until > age) return false;
            BlockState there = land.state(flame.pos.getX(), flame.pos.getY(), flame.pos.getZ());
            if (there != null && there.is(Blocks.FIRE)) land.set(flame.pos, Land.AIR, Land.Tell.BLOCK);
            return true;
        });
    }

    private void embers(int x, int y, int z) {
        if (random.nextInt(4) != 0) return;
        land.world.spawnParticle(Particle.FLAME, x + 0.5, y + 0.5, z + 0.5, 4, 0.4, 0.4, 0.4, 0.02);
        land.world.spawnParticle(Particle.LARGE_SMOKE, x + 0.5, y + 1, z + 0.5, 2, 0.3, 0.3, 0.3, 0.02);
    }

    // ---- Water ----

    /** Lowers the water of the chunk that has waited longest. */
    private void sink(int pause) {
        Spot next = null;
        int at = age + 1;
        for (var chunk : water.entrySet()) {
            if (chunk.getValue() < at) {
                at = chunk.getValue();
                next = chunk.getKey();
            }
        }
        if (next == null) return;
        water.put(next, lower(next) > 0 ? age + pause : Integer.MAX_VALUE);
    }

    /** Takes the top layers off the open water of a chunk. */
    private int lower(Spot chunk) {
        int gone = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256; i++) {
            int x = (chunk.x << 4) + (i & 15), z = (chunk.z << 4) + (i >> 4), top = land.top(x, z), taken = 0;
            for (int y = top; y > top - DEEPEST && taken < LAYERS; y--) {
                BlockState state = land.state(x, y, z);
                if (state == null) break;
                boolean wet = state.getFluidState().is(FluidTags.WATER);
                if (!wet) {
                    // Through the leaves and plants over it, but not through ground or a roof
                    if (state.isAir() || state.is(BlockTags.LEAVES) || state.is(BlockTags.ICE)
                            || state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) continue;
                    break;
                }
                boolean inBlock = state.hasProperty(BlockStateProperties.WATERLOGGED);
                BlockState dry = inBlock ? state.setValue(BlockStateProperties.WATERLOGGED, false) : Land.AIR;
                if (!land.set(pos.set(x, y, z), dry, Land.Tell.CHUNK)) break;
                gone++;
                taken++;
            }
        }
        if (gone > 60) {
            Location middle = new Location(land.world, (chunk.x << 4) + 8, land.top((chunk.x << 4) + 8, (chunk.z << 4) + 8) + 2,
                    (chunk.z << 4) + 8);
            land.world.spawnParticle(Particle.CLOUD, middle, 25, 6, 1, 6, 0.02);
            land.world.playSound(middle, Sound.BLOCK_FIRE_EXTINGUISH, SoundCategory.AMBIENT, 0.6f, 0.5f);
        }
        return gone;
    }
}
