package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.terrain.Place;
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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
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
 * game that hears about thousands of single blocks has to work out the light for each of them. What is nearest to a
 * player always comes first, also when they fly on faster than the land can burn.
 */
final class Scorch {
    private static final BlockState FIRE = Blocks.FIRE.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState COARSE = Blocks.COARSE_DIRT.defaultBlockState();
    private static final BlockState BUSH = Blocks.DEAD_BUSH.defaultBlockState();
    private static final BlockState CHARRED = Blocks.BASALT.defaultBlockState();

    /** Chunks this near to a player are done column by column. */
    private static final int CLOSE = 2;
    private static final int VISITS_PER_TICK = 240;
    /** So many far chunks burn in a tick at most, and no more once it has taken this long. */
    private static final int WHOLE_PER_TICK = 8;
    private static final long WHOLE_NANOS = 2_500_000;
    /** What was due before a player came near happens within this many ticks. */
    private static final int OVERDUE = 60;
    private static final int FIRES = 120, FIRE_TICKS = 90;
    /** How far down a column is looked at, from the top of a tree to the ground. */
    private static final int DEEPEST = 48;
    private static final int LAYERS = 3;
    /** Water sinks bit by bit in the chunks nearer than this. Further off a chunk is dry in one go. */
    private static final int WATER_NEAR = 3;
    /** A far chunk dries every so many ticks, from the near ones to the edge of sight. */
    private static final int FAR_EVERY = 2;
    /** So many chunks without any water are gone through at once to find one that has some. */
    private static final int FAR_LOOKS = 12;
    /** How far water runs out from under a roof, and how much of it for one chunk. */
    private static final int SEEP_STEPS = 24, SEEP_MOST = 4000;
    private static final int LOOK_EVERY = 20;

    private record Spot(int x, int z) {}

    private record Visit(int at, int x, int z) {}

    private record Flame(int until, BlockPos pos) {}

    /** The water of a chunk that sinks. */
    private static final class Basin {
        /** When it sinks again; {@link Integer#MAX_VALUE} once it is dry. */
        private int next;
        /** Between which heights there was water that is gone now. */
        private int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;

        private Basin(int next) {
            this.next = next;
        }
    }

    private final Land land;
    private final Random random = new Random();
    private final PriorityQueue<Visit> visits = new PriorityQueue<>((a, b) -> Integer.compare(a.at, b.at));
    private final Set<Spot> scorched = new HashSet<>();
    /** The far chunks that burn next, and the same from the furthest to the nearest. */
    private final Set<Spot> whole = new HashSet<>();
    private List<Spot> wholeLine = new ArrayList<>();
    private final List<Flame> flames = new ArrayList<>();
    private final Map<Spot, Basin> water = new HashMap<>();
    /** The chunks further off that still have to dry, the nearest one last. */
    private List<Spot> farWater = new ArrayList<>();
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
     */
    void tick(Collection<? extends Player> players, boolean plants, int reach, double seconds, double sinking) {
        age++;
        douse();
        if (age % LOOK_EVERY == 1) look(players, plants, reach, (int) (seconds * 20), sinking > 0);
        if (plants) {
            for (int left = VISITS_PER_TICK; left > 0 && !visits.isEmpty() && visits.peek().at <= age; left--) {
                Visit visit = visits.poll();
                if (column(visit.x, visit.z, false)) {
                    visits.add(new Visit(age + 50 + random.nextInt(70), visit.x, visit.z));
                }
            }
            long until = System.nanoTime() + WHOLE_NANOS;
            for (int left = WHOLE_PER_TICK; left > 0 && !wholeLine.isEmpty() && System.nanoTime() < until; ) {
                Spot spot = wholeLine.removeLast();
                // Those that have come close in the meantime are done column by column
                if (!whole.remove(spot)) continue;
                wholeChunk(spot);
                left--;
            }
        }
        if (sinking <= 0) return;
        sink((int) Math.max(5, LAYERS * 20 / sinking));
        if (age % FAR_EVERY != 0) return;
        for (int looks = FAR_LOOKS; looks > 0 && !farWater.isEmpty(); looks--) {
            Spot spot = farWater.removeLast();
            if (land.chunk(spot.x, spot.z) == null || water.containsKey(spot)) continue;
            Basin basin = new Basin(Integer.MAX_VALUE);
            water.put(spot, basin);
            if (lower(spot, basin, DEEPEST) == 0) continue;
            seep(spot, basin);
            break;
        }
    }

    /** Finds the chunks that players have come near to. */
    private void look(Collection<? extends Player> players, boolean plants, int reach, int ticks, boolean dry) {
        List<Spot> far = new ArrayList<>();
        Map<Spot, Integer> wet = new HashMap<>(), distance = new HashMap<>();
        for (Player player : players) {
            int px = player.getLocation().getBlockX() >> 4, pz = player.getLocation().getBlockZ() >> 4;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    Spot spot = new Spot(px + dx, pz + dz);
                    if (land.chunk(spot.x, spot.z) == null) continue;
                    int away = Math.max(Math.abs(dx), Math.abs(dz));
                    if (dry && !water.containsKey(spot)) {
                        if (away <= WATER_NEAR) water.put(spot, new Basin(age + random.nextInt(60)));
                        else wet.merge(spot, dx * dx + dz * dz, Math::min);
                    }
                    if (!plants) continue;
                    distance.merge(spot, dx * dx + dz * dz, Math::min);
                    if (away > CLOSE) {
                        if (!scorched.contains(spot)) far.add(spot);
                        continue;
                    }
                    if (!whole.remove(spot) && !scorched.add(spot)) continue;
                    // What comes near later in the day has been in the sun for a while already
                    for (int i = 0; i < 256; i++) {
                        int at = random.nextInt(Math.max(1, ticks));
                        if (at < age) at = age + random.nextInt(OVERDUE);
                        visits.add(new Visit(at, (spot.x << 4) + (i & 15), (spot.z << 4) + (i >> 4)));
                    }
                }
            }
        }
        farWater = new ArrayList<>(wet.keySet());
        farWater.sort((a, b) -> Integer.compare(wet.get(b), wet.get(a)));
        Collections.shuffle(far, random);
        // All of the far ones are done by the time the near ones are
        int due = age >= ticks ? far.size() : (int) Math.ceil(far.size() * (double) LOOK_EVERY / (ticks - age + LOOK_EVERY));
        for (Spot spot : far) {
            if (due-- <= 0) break;
            if (scorched.add(spot)) whole.add(spot);
        }
        // Nobody is near these any more. They burn when somebody comes back
        whole.removeIf(spot -> !distance.containsKey(spot) && scorched.remove(spot));
        wholeLine = new ArrayList<>(whole);
        wholeLine.sort((a, b) -> Integer.compare(distance.getOrDefault(b, 0), distance.getOrDefault(a, 0)));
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
            if (state == null) {
                // When it is not loaded any more the chunk has to be done again once it is
                if (land.chunk(x >> 4, z >> 4) == null) scorched.remove(new Spot(x >> 4, z >> 4));
                return false;
            }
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
        Basin basin = null;
        int at = age + 1;
        for (var chunk : water.entrySet()) {
            if (chunk.getValue().next < at) {
                basin = chunk.getValue();
                at = basin.next;
                next = chunk.getKey();
            }
        }
        if (next == null) return;
        if (land.chunk(next.x, next.z) == null) {
            // Everybody has gone away from it before it was dry
            water.remove(next);
            return;
        }
        int gone = lower(next, basin, LAYERS);
        if (gone > 0) {
            basin.next = age + pause;
            if (gone > 60) steam(next);
        } else {
            basin.next = Integer.MAX_VALUE;
            seep(next, basin);
        }
    }

    /** Can the sun and water that sinks get past this block? */
    private static boolean open(BlockState state) {
        return state.isAir() || state.is(BlockTags.LEAVES) || state.is(BlockTags.ICE)
                || state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    private static boolean isWet(BlockState state) {
        return state.getFluidState().is(FluidTags.WATER);
    }

    /** Takes the water out of a block, whatever else is in it. */
    private boolean dry(BlockPos pos, BlockState state, Basin basin) {
        BlockState dry = state.hasProperty(BlockStateProperties.WATERLOGGED)
                ? state.setValue(BlockStateProperties.WATERLOGGED, false) : Land.AIR;
        if (!land.set(pos, dry, Land.Tell.CHUNK)) return false;
        basin.low = Math.min(basin.low, pos.getY());
        basin.high = Math.max(basin.high, pos.getY());
        return true;
    }

    /** Takes the top layers off the open water of a chunk. */
    private int lower(Spot chunk, Basin basin, int layers) {
        int gone = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256; i++) {
            int x = (chunk.x << 4) + (i & 15), z = (chunk.z << 4) + (i >> 4), top = land.top(x, z), taken = 0;
            for (int y = top; y > top - DEEPEST && taken < layers; y--) {
                BlockState state = land.state(x, y, z);
                if (state == null) break;
                if (isWet(state)) {
                    if (!dry(pos.set(x, y, z), state, basin)) continue;
                    gone++;
                    taken++;
                } else if (!open(state)) {
                    // Through the leaves and plants over it, but not through ground or a roof
                    break;
                }
            }
        }
        return gone;
    }

    private void steam(Spot chunk) {
        Location middle = new Location(land.world, (chunk.x << 4) + 8, land.top((chunk.x << 4) + 8, (chunk.z << 4) + 8) + 2,
                (chunk.z << 4) + 8);
        land.world.spawnParticle(Particle.CLOUD, middle, 25, 6, 1, 6, 0.02);
        land.world.playSound(middle, Sound.BLOCK_FIRE_EXTINGUISH, SoundCategory.AMBIENT, 0.6f, 0.5f);
    }

    /**
     * Once a chunk is dry, the water under cliffs, trees and bridges beside it runs out as well. Nothing flows
     * by itself during the round, so it would stand there like a wall.
     */
    private void seep(Spot chunk, Basin basin) {
        if (basin.low > basin.high) return;
        int fromX = chunk.x << 4, fromZ = chunk.z << 4;
        Map<Long, Integer> roofs = new HashMap<>();
        Deque<BlockPos> now = new ArrayDeque<>(), next = new ArrayDeque<>();
        // One block further on each side, as the water next door may be what is left standing
        for (int x = fromX - 1; x <= fromX + 16; x++) {
            for (int z = fromZ - 1; z <= fromZ + 16; z++) {
                for (int y = basin.low; y <= basin.high; y++) {
                    if (!isCovered(x, y, z, roofs)) continue;
                    BlockPos pos = new BlockPos(x, y, z);
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        BlockState beside = land.state(x + side.getStepX(), y, z + side.getStepZ());
                        if (beside == null || isWet(beside) || !open(beside)) continue;
                        now.add(pos);
                        break;
                    }
                }
            }
        }
        int left = SEEP_MOST;
        for (int step = 0; step < SEEP_STEPS && !now.isEmpty(); step++) {
            for (BlockPos pos : now) {
                BlockState state = land.state(pos.getX(), pos.getY(), pos.getZ());
                if (state == null || !isWet(state) || left-- <= 0 || !dry(pos, state, basin)) continue;
                for (Direction side : Direction.values()) {
                    BlockPos beside = pos.relative(side);
                    if (isCovered(beside.getX(), beside.getY(), beside.getZ(), roofs)) next.add(beside);
                }
            }
            now.clear();
            Deque<BlockPos> empty = now;
            now = next;
            next = empty;
        }
    }

    /** Is there water that has something over it? Open water sinks when it is its turn. */
    private boolean isCovered(int x, int y, int z, Map<Long, Integer> roofs) {
        BlockState state = land.state(x, y, z);
        if (state == null || !isWet(state)) return false;
        return y < roofs.computeIfAbsent(Place.pack(x, 0, z), column -> {
            int top = land.top(x, z);
            for (int at = top; at > top - DEEPEST; at--) {
                BlockState above = land.state(x, at, z);
                if (above == null || !open(above) && !isWet(above)) return at;
            }
            return top - DEEPEST;
        });
    }
}
