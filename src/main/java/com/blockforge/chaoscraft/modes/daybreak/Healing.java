package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.modes.daybreak.WorldRecord.Change;
import com.blockforge.chaoscraft.modes.daybreak.WorldRecord.Changes;
import com.blockforge.chaoscraft.modes.daybreak.WorldRecord.Chunk;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.block.data.CraftBlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Puts the land back as it was, chunk by chunk and a part each tick, first where players are. When the server stops first, the
 * rest is done at once; when it crashes, the file is still there and it is done at the next start.
 */
final class Healing {
    static final String FILE = "world-before.bin";

    private final ChaosCraftPlugin plugin;
    private final World world;
    private final ServerLevel level;
    private final Path file;
    private final List<Chunk> chunks;
    private final Set<Long> built;
    private final int perTick;
    private final Runnable whenDone;
    private final Runnable finishNow = this::finish;
    private BukkitTask task;
    private int next;
    private int healed;
    private boolean done;

    /**
     * @param built what players put down and should stay, or null after a crash, when nobody knows that any more
     * @param file  where the record is, deleted when all is done
     */
    Healing(ChaosCraftPlugin plugin, World world, Changes changes, Set<Long> built, Path file, int perTick,
            Runnable whenDone) {
        this.whenDone = whenDone;
        this.plugin = plugin;
        this.world = world;
        this.level = ((CraftWorld) world).getHandle();
        this.file = file;
        this.built = built == null ? null : new HashSet<>(built);
        this.perTick = Math.max(20, perTick);
        this.chunks = new ArrayList<>(changes.chunks());
        List<Location> players = world.getPlayers().stream().map(Player::getLocation).toList();
        chunks.sort(Comparator.comparingInt((Chunk chunk) -> players.stream().mapToInt(at -> Math.max(
                Math.abs((at.getBlockX() >> 4) - chunk.x), Math.abs((at.getBlockZ() >> 4) - chunk.z))).min().orElse(0))
                .thenComparingInt(chunk -> chunk.x).thenComparingInt(chunk -> chunk.z));
    }

    Healing start() {
        if (!plugin.isEnabled()) {
            finish();
            return this;
        }
        plugin.getModeManager().getPendingCleanups().add(finishNow);
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> work(perTick), 1L, 1L);
        return this;
    }

    boolean isDone() {
        return done;
    }

    /** Somebody has put something down while this was still at work: it stays. */
    void keep(int x, int y, int z) {
        if (built != null) built.add(HeatMap.pack(x, y, z));
    }

    int healed() {
        return healed;
    }

    /** Does everything that is left. */
    void finish() {
        while (!done) work(Integer.MAX_VALUE);
    }

    @SuppressWarnings("deprecation") // refreshChunk is still the way to send a chunk again
    private void work(int limit) {
        for (int count = 0; next < chunks.size() && count < limit; next++) {
            // A chunk is sent again whole, so it is always finished in one go
            Chunk changed = chunks.get(next);
            LevelChunk chunk = level.getChunk(changed.x, changed.z);
            LongOpenHashSet back = new LongOpenHashSet();
            for (Change change : changed.changes()) {
                if (putBack(chunk, changed, change)) back.add(change.place());
            }
            count += changed.size();
            if (back.isEmpty()) continue;
            world.refreshChunk(changed.x, changed.z);
            freeCreatures(changed.x, changed.z, back);
        }
        freePlayers();
        if (next >= chunks.size()) end();
    }

    private boolean putBack(LevelChunk chunk, Chunk changed, Change change) {
        long place = change.place();
        BlockPos pos = new BlockPos(HeatMap.unpackX(place), HeatMap.unpackY(place), HeatMap.unpackZ(place));
        BlockState now = chunk.getBlockState(pos), before = Block.stateById(change.before());
        if (now == before || now.hasBlockEntity()) return false;
        // Somebody built here since. After a crash that is whatever does not look like the sun's work
        boolean theirs = built == null ? !changed.was(change, Block.getId(now)) : built.contains(place);
        if (theirs && !now.isAir() && !now.liquid()) return false;
        chunk.setBlockState(pos, before, Land.FLAGS);
        healed++;
        return true;
    }

    /** Nobody is left stuck in ground that came back. */
    private void freePlayers() {
        for (Player player : world.getPlayers()) {
            if (player.getGameMode() == GameMode.SPECTATOR || player.isDead()) continue;
            if (stuck(player.getLocation())) free(player);
        }
    }

    /** Nor an animal or a villager that stood where the ground was gone. What was in a block before is left there. */
    private void freeCreatures(int chunkX, int chunkZ, LongOpenHashSet back) {
        for (Entity entity : world.getChunkAt(chunkX, chunkZ).getEntities()) {
            if (!(entity instanceof Mob mob)) continue;
            Location at = mob.getLocation();
            boolean here = back.contains(HeatMap.pack(at.getBlockX(), at.getBlockY(), at.getBlockZ()))
                    || back.contains(HeatMap.pack(at.getBlockX(), at.getBlockY() + 1, at.getBlockZ()));
            if (!here) continue;
            if (stuck(at)) free(mob);
            else if (at.getBlock().isLiquid() && !mob.canBreatheUnderwater()) lift(mob, at);
        }
    }

    /** The sea has come back over it: it goes up to where there is air, or it would drown down there. */
    private static void lift(Mob mob, Location at) {
        int up = 0;
        for (; up < 80 && at.getBlock().isLiquid(); up++) at.add(0, 1, 0);
        if (up < 80 && at.getBlock().isPassable()) mob.teleport(at);
    }

    private void free(LivingEntity who) {
        Location at = who.getLocation();
        for (int up = 1; up < 40 && stuck(at); up++) at.add(0, 1, 0);
        who.teleport(stuck(at) ? world.getHighestBlockAt(at).getLocation().add(0.5, 1, 0.5) : at);
    }

    private static boolean stuck(Location feet) {
        // On soul sand or mud the feet are a little way into the block
        Location at = feet.clone().add(0, 0.2, 0);
        return at.getBlock().getType().isOccluding() || at.add(0, 1, 0).getBlock().getType().isOccluding();
    }

    private void end() {
        done = true;
        if (task != null) task.cancel();
        plugin.getModeManager().getPendingCleanups().remove(finishNow);
        whenDone.run();
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            plugin.getLogger().warning("[Daybreak] Could not remove " + FILE + ": " + e.getMessage());
        }
        if (healed > 0) plugin.getLogger().info("[Daybreak] The world is as it was: " + healed + " blocks put back.");
    }

    /**
     * Puts right what a round left behind that never got to its end.
     *
     * @return the work, or null when there is nothing to do or its world is not there yet
     */
    static Healing recover(ChaosCraftPlugin plugin, Path file, int perTick) {
        if (!Files.isRegularFile(file)) return null;
        try {
            WorldRecord.Left left = WorldRecord.read(file, Healing::stateOf);
            World world = Bukkit.getWorld(left.world());
            if (world == null) return null;
            plugin.getLogger().info("[Daybreak] Putting back " + left.changes().size()
                    + " blocks of a round that did not get to its end.");
            return new Healing(plugin, world, left.changes(), null, file, perTick, () -> {}).start();
        } catch (IOException e) {
            plugin.getLogger().warning("[Daybreak] Could not read " + FILE + ": " + e.getMessage());
            try {
                Files.move(file, file.resolveSibling(FILE + ".broken"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException again) {
                plugin.getLogger().warning("[Daybreak] Could not move it aside: " + again.getMessage());
            }
            return null;
        }
    }

    private static int stateOf(String words) {
        try {
            return Block.getId(((CraftBlockData) Bukkit.createBlockData(words)).getState());
        } catch (IllegalArgumentException e) {
            return -1;
        }
    }
}
