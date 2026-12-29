package com.blockforge.chaoscraft.modes.daybreak;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.block.data.CraftBlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds a finished house around a player. While the sun is up it is only lent, like what comes from crates, and
 * goes away with everything else at the end. Otherwise it stays, until the one who had it built takes it back.
 */
final class Houses {
    /** So far down a house looks for the ground, and so deep its foundation goes to fill a hole under it. */
    private static final int LOOK_DOWN = 40, FOUNDATION = 12;
    private static final String UNDER_IT = "cobblestone";
    /** So many houses can be taken away again. */
    private static final int KEPT = 10;

    private record Was(BlockPos pos, BlockState before, BlockState now) {}

    private record Built(World world, List<Was> blocks) {}

    private final DaybreakMode mode;
    private final Deque<Built> built = new ArrayDeque<>();
    private final Map<String, HousePlan> plans = new HashMap<>();
    private final Map<String, BlockState> states = new HashMap<>();

    Houses(DaybreakMode mode) {
        this.mode = mode;
    }

    HousePlan plan(String name) throws IOException {
        HousePlan plan = plans.get(name);
        if (plan == null) plans.put(name, plan = HousePlan.load(name));
        return plan;
    }

    /** Is this the world of a round that runs? */
    private boolean isOurs(World world) {
        return mode.land() != null && mode.land().world.equals(world);
    }

    /** Would a house go away again when the round is over? */
    boolean isLent(World world) {
        return isOurs(world) && !mode.buildsForGood();
    }

    /** Builds a house around a player and puts them in it. @return null when it is there, or why not */
    String build(Player player, HousePlan plan) {
        BlockPos corner = corner(player.getLocation(), plan);
        String problem = build(player.getWorld(), corner, plan, isLent(player.getWorld()));
        if (problem != null) return problem;
        Location inside = new Location(player.getWorld(), corner.getX() + plan.startX() + 0.5, corner.getY() + plan.startY(),
                corner.getZ() + plan.startZ() + 0.5);
        double far = Math.max(plan.wide(), Math.max(plan.deep(), plan.high()));
        for (Entity entity : List.copyOf(player.getWorld().getNearbyEntities(inside, far, far, far))) {
            // Players come in, and what else is stuck in a wall ends up on top of it
            if (entity instanceof Player other && (other.equals(player) || stuck(other.getLocation()))) {
                Location to = inside.clone();
                to.setYaw(other.getYaw());
                to.setPitch(other.getPitch());
                other.teleport(to);
            } else if (entity instanceof LivingEntity && !(entity instanceof Player) && stuck(entity.getLocation())) {
                Location up = entity.getLocation();
                for (int i = 0; i < plan.high() + 2 && stuck(up); i++) up.add(0, 1, 0);
                entity.teleport(up);
            }
        }
        Material spare = Material.matchMaterial(plan.spare());
        for (int left = mode.getSunConfig().whole(SunSetting.HOUSE_SPARE); spare != null && left > 0; left -= spare.getMaxStackSize()) {
            ItemStack item = mode.supplies().lend(new ItemStack(spare, Math.min(left, spare.getMaxStackSize())));
            player.getInventory().addItem(item).values().forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest));
        }
        player.getWorld().playSound(inside, Sound.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS, 0.5f, 0.6f);
        player.getWorld().playSound(inside, Sound.BLOCK_DEEPSLATE_BRICKS_PLACE, SoundCategory.BLOCKS, 1f, 0.5f);
        return null;
    }

    /** Where the lowest corner of a house goes, so that whoever stands here ends up inside it. */
    static BlockPos corner(Location feet, HousePlan plan) {
        return new BlockPos(feet.getBlockX() - plan.startX(), groundUnder(((CraftWorld) feet.getWorld()).getHandle(), feet) - plan.ground(),
                feet.getBlockZ() - plan.startZ());
    }

    /**
     * Builds a house, with nobody in it yet.
     *
     * @param lent it goes away when the round is over
     * @return null when it is there, or why not
     */
    String build(World world, BlockPos corner, HousePlan plan, boolean lent) {
        ServerLevel level = ((CraftWorld) world).getHandle();
        if (!isOurs(world) && !mode.isHealed()) return "The land is still being put back. Try again in a moment";
        int x0 = corner.getX(), y0 = corner.getY(), z0 = corner.getZ();
        if (y0 <= world.getMinHeight() || y0 + plan.high() > world.getMaxHeight()) return "There is no room for a house this high up or this deep down";

        Map<BlockPos, BlockState> wanted = new LinkedHashMap<>();
        for (int z = 0; z < plan.deep(); z++) {
            for (int x = 0; x < plan.wide(); x++) {
                String lowest = plan.at(x, 0, z);
                if (lowest != null && !lowest.equals(HousePlan.AIR)) foundation(level, new BlockPos(x0 + x, y0 - 1, z0 + z), wanted);
                for (int y = 0; y < plan.high(); y++) {
                    String kind = plan.at(x, y, z);
                    if (kind != null) wanted.put(new BlockPos(x0 + x, y0 + y, z0 + z), state(kind));
                }
            }
        }
        for (BlockPos pos : wanted.keySet()) {
            BlockState there = level.getBlockState(pos);
            if (there.hasBlockEntity()) {
                return "There is something with contents in the way at " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " ("
                        + there.getBlock().getName().getString() + "). Take it away or stand somewhere else";
            }
        }

        // What cannot be broken stays
        wanted.keySet().removeIf(pos -> level.getBlockState(pos).getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) < 0);
        List<Was> was = new ArrayList<>(wanted.size());
        wanted.forEach((pos, state) -> {
            BlockState before = level.getBlockState(pos);
            if (before != state) was.add(new Was(pos, before, state));
        });
        if (isOurs(world)) {
            wanted.forEach((pos, state) -> {
                mode.land().build(pos, state, !lent);
                mode.heat().map().forget(pos.getX(), pos.getY(), pos.getZ());
            });
            if (lent) return null;
        } else {
            write(world, level, was, false);
        }
        built.add(new Built(world, was));
        if (built.size() > KEPT) built.removeFirst();
        return null;
    }

    /** Takes the last house away and puts back what was there. @return null when it is gone, or why not */
    String undo() {
        if (built.isEmpty()) return "There is no house to take away. After a restart of the server they stay";
        Built last = built.getLast();
        if (isOurs(last.world)) return "Not while Daybreak runs. Try again when it is over";
        if (!mode.isHealed()) return "The land is still being put back. Try again in a moment";
        built.removeLast();
        ServerLevel level = ((CraftWorld) last.world).getHandle();
        // What somebody has built there since then is theirs
        List<Was> back = last.blocks.stream().filter(was -> {
            BlockState now = level.getBlockState(was.pos);
            return !now.hasBlockEntity() && (now.isAir() || now.getBlock() == was.now.getBlock());
        }).toList();
        write(last.world, level, back, true);
        for (Player player : last.world.getPlayers()) {
            Location at = player.getLocation();
            for (int i = 0; i < 40 && stuck(at); i++) at.add(0, 1, 0);
            if (at.getY() != player.getLocation().getY()) player.teleport(at);
        }
        return null;
    }

    @SuppressWarnings("deprecation") // refreshChunk is still the way to send a chunk again
    private static void write(World world, ServerLevel level, List<Was> blocks, boolean back) {
        Set<LevelChunk> changed = new HashSet<>();
        for (Was was : blocks) {
            LevelChunk chunk = level.getChunk(was.pos.getX() >> 4, was.pos.getZ() >> 4);
            chunk.setBlockState(was.pos, back ? was.before : was.now, Land.FLAGS);
            changed.add(chunk);
        }
        for (LevelChunk chunk : changed) world.refreshChunk(chunk.locX, chunk.locZ);
    }

    /** Fills the hole under one of the lowest blocks, when there is ground not too far down. */
    private void foundation(ServerLevel level, BlockPos from, Map<BlockPos, BlockState> wanted) {
        int depth = 0;
        while (depth < FOUNDATION && isLoose(level.getBlockState(from.below(depth)))) depth++;
        if (depth == FOUNDATION) return;
        for (int down = 0; down < depth; down++) wanted.put(from.below(down), state(UNDER_IT));
    }

    /** The y of the block somebody stands on, or of the ground under them when they fly. Water counts as ground. */
    private static int groundUnder(ServerLevel level, Location feet) {
        BlockPos at = new BlockPos(feet.getBlockX(), feet.getBlockY(), feet.getBlockZ());
        for (int down = 0; down <= LOOK_DOWN; down++) {
            BlockState there = level.getBlockState(at.below(down));
            if (!there.getFluidState().isEmpty() || !isLoose(there)) return at.getY() - down;
        }
        return at.getY() - 1;
    }

    private static boolean isLoose(BlockState state) {
        return state.isAir() || state.liquid() || state.is(net.minecraft.tags.BlockTags.LEAVES)
                || state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    private static boolean stuck(Location feet) {
        Location at = feet.clone().add(0, 0.2, 0);
        return at.getBlock().getType().isOccluding() || at.add(0, 1, 0).getBlock().getType().isOccluding();
    }

    private BlockState state(String words) {
        return states.computeIfAbsent(words, w -> ((CraftBlockData) Bukkit.createBlockData(w)).getState());
    }

    /** Reads all of them and every block in them. @return what is wrong, for the self-test */
    List<String> check() {
        List<String> wrong = new ArrayList<>();
        for (String name : HousePlan.NAMES) {
            try {
                for (String kind : plan(name).kinds().values()) {
                    if (state(kind).hasBlockEntity()) wrong.add("the " + name + " has something with contents in it: " + kind);
                }
            } catch (IOException | IllegalArgumentException e) {
                wrong.add("the " + name + " cannot be built: " + e.getMessage());
            }
        }
        return wrong;
    }
}