package com.blockforge.chaoscraft.api.terrain;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.terrain.WorldRecord.Change;
import com.blockforge.chaoscraft.api.terrain.WorldRecord.Changes;
import com.blockforge.chaoscraft.api.terrain.WorldRecord.Chunk;
import com.blockforge.chaoscraft.api.terrain.WorldRecord.Table;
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
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * Puts the land back as it was, chunk by chunk and for a part of each tick, first where players are. What a chunk was is
 * read from the file and the chunk itself is loaded just before its turn, both without the server waiting for it. The file
 * is erased when all of it is back. When the server stops first, the rest is done at once; when it crashes, the file is
 * still there and it is done at the next start.
 */
public final class Healing {
    public static final String FILE = "world-before.bin";
    /** So many chunks are fetched at the same time. Those that are there first are put back first. */
    private static final int AHEAD = 64;

    /** A chunk that is on its way. */
    private final class Coming {
        final Chunk changes;
        /** What it was, or nothing when that could not be read. */
        final CompletableFuture<Table> table;
        private boolean loaded, held, over;

        /** @param patient there is time to let the chunk load by itself */
        Coming(Chunk changes, boolean patient) {
            this.changes = changes;
            table = CompletableFuture.supplyAsync(() -> read(changes));
            loaded = !patient || world.isChunkLoaded(changes.x, changes.z);
            if (!loaded) world.getChunkAtAsync(changes.x, changes.z).thenRun(() -> {
                loaded = true;
                // It stays until it is its turn
                held = !over && plugin.isEnabled() && world.addPluginChunkTicket(changes.x, changes.z, plugin);
            });
        }

        boolean isThere() {
            return loaded && table.isDone();
        }

        void letGo() {
            over = true;
            if (held) world.removePluginChunkTicket(changes.x, changes.z, plugin);
        }
    }

    private final ChaosCraftPlugin plugin;
    /** What the mode is called in the log. */
    private final String mode;
    private final World world;
    private final ServerLevel level;
    private final Changes changes;
    private final List<Chunk> chunks;
    private final List<Coming> coming = new ArrayList<>();
    private final Set<Long> built;
    private final long nanos;
    private final long begun = System.nanoTime();
    private final Runnable whenDone;
    private final Runnable finishNow = this::finish;
    private BukkitTask task;
    private int next;
    private int healed;
    private int unread;
    private boolean done;

    /**
     * @param mode    what it is called in the log
     * @param changes what to put back, erased when all is done
     * @param built   what players put down and should stay, or null after a crash, when nobody knows that any more
     * @param millis  the time it may take of each tick
     */
    public Healing(ChaosCraftPlugin plugin, String mode, World world, Changes changes, Set<Long> built, int millis, Runnable whenDone) {
        this.whenDone = whenDone;
        this.plugin = plugin;
        this.mode = mode;
        this.world = world;
        this.level = ((CraftWorld) world).getHandle();
        this.changes = changes;
        this.built = built == null ? null : new HashSet<>(built);
        this.nanos = Math.max(1, millis) * 1_000_000L;
        this.chunks = new ArrayList<>(changes.chunks());
        List<Location> players = world.getPlayers().stream().map(Player::getLocation).toList();
        chunks.sort(Comparator.comparingInt((Chunk chunk) -> players.stream().mapToInt(at -> Math.max(
                Math.abs((at.getBlockX() >> 4) - chunk.x), Math.abs((at.getBlockZ() >> 4) - chunk.z))).min().orElse(0))
                .thenComparingInt(chunk -> chunk.x).thenComparingInt(chunk -> chunk.z));
    }

    public Healing start() {
        if (!plugin.isEnabled()) {
            finish();
            return this;
        }
        plugin.getModeManager().getPendingCleanups().add(finishNow);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::work, 1L, 1L);
        return this;
    }

    public boolean isDone() {
        return done;
    }

    /** Somebody has put something down while this was still at work: it stays. */
    public void keep(int x, int y, int z) {
        if (built != null) built.add(Place.pack(x, y, z));
    }

    public int healed() {
        return healed;
    }

    /** Does everything that is left, and waits for it. */
    public void finish() {
        while (!done) {
            fetch(false);
            coming.forEach(this::heal);
            coming.clear();
            endWhenDone();
        }
    }

    /** One tick: puts back what is there until the time is up. */
    private void work() {
        long until = System.nanoTime() + nanos;
        boolean more = true;
        while (more && System.nanoTime() < until) {
            more = false;
            fetch(true);
            for (Iterator<Coming> all = coming.iterator(); all.hasNext() && System.nanoTime() < until; ) {
                Coming one = all.next();
                if (!one.isThere()) continue;
                all.remove();
                heal(one);
                more = true;
            }
        }
        endWhenDone();
    }

    private void fetch(boolean patient) {
        while (coming.size() < AHEAD && next < chunks.size()) coming.add(new Coming(chunks.get(next++), patient));
    }

    /** Puts a whole chunk back, as it is sent again whole as well. */
    @SuppressWarnings("deprecation") // refreshChunk is still the way to send a chunk again
    private void heal(Coming one) {
        Table table = one.table.join();
        if (table == null) {
            unread++;
            one.letGo();
            return;
        }
        int x = one.changes.x, z = one.changes.z;
        LevelChunk chunk = level.getChunk(x, z);
        LongOpenHashSet back = new LongOpenHashSet();
        for (Change change : table.changes()) {
            if (putBack(chunk, table, change)) back.add(change.place());
        }
        if (!back.isEmpty()) {
            world.refreshChunk(x, z);
            freeCreatures(x, z, back);
        }
        one.letGo();
    }

    private void endWhenDone() {
        freePlayers();
        if (coming.isEmpty() && next >= chunks.size()) end();
    }

    private Table read(Chunk chunk) {
        try {
            return changes.read(chunk);
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "[" + mode + "] Could not read what the chunk at " + (chunk.x << 4) + " " + (chunk.z << 4) + " was", e);
            return null;
        }
    }

    private boolean putBack(LevelChunk chunk, Table table, Change change) {
        long place = change.place();
        BlockPos pos = new BlockPos(Place.x(place), Place.y(place), Place.z(place));
        BlockState now = chunk.getBlockState(pos), before = Block.stateById(change.before());
        if (now == before || now.hasBlockEntity()) return false;
        // Somebody built here since. After a crash that is whatever does not look like the mode's work
        boolean theirs = built == null ? !table.was(change, Block.getId(now)) : built.contains(place);
        if (theirs && !now.isAir() && !now.liquid()) return false;
        chunk.setBlockState(pos, before, Terrain.FLAGS);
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
            boolean here = back.contains(Place.pack(at.getBlockX(), at.getBlockY(), at.getBlockZ()))
                    || back.contains(Place.pack(at.getBlockX(), at.getBlockY() + 1, at.getBlockZ()));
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
            if (unread == 0) {
                changes.delete();
            } else {
                changes.close();
                plugin.getLogger().severe("[" + mode + "] " + unread + " chunks are not put back, as the disk could not be read. " + FILE
                        + " is kept, and it is tried again at the next start of the server or of the mode.");
            }
        } catch (IOException e) {
            plugin.getLogger().warning("[" + mode + "] Could not remove " + FILE + ": " + e.getMessage());
        }
        if (healed > 0) plugin.getLogger().info("[" + mode + "] The world is as it was: " + healed + " blocks in " + chunks.size()
                + " chunks put back in " + Math.round((System.nanoTime() - begun) / 1e8) / 10.0 + " seconds.");
    }

    /**
     * Puts right what a round left behind that never got to its end.
     *
     * @return the work, or null when there is nothing to do or its world is not there yet
     */
    public static Healing recover(ChaosCraftPlugin plugin, String mode, Path file, int millis) {
        if (!Files.isRegularFile(file)) return null;
        try {
            WorldRecord.Left left = WorldRecord.read(file, Healing::stateOf);
            World world = Bukkit.getWorld(left.world());
            if (world == null) {
                left.changes().close();
                return null;
            }
            plugin.getLogger().info("[" + mode + "] Putting back " + left.changes().size()
                    + " blocks of a round that did not get to its end.");
            return new Healing(plugin, mode, world, left.changes(), null, millis, () -> {}).start();
        } catch (IOException e) {
            plugin.getLogger().warning("[" + mode + "] Could not read " + FILE + ": " + e.getMessage());
            putAside(plugin, mode, file);
            return null;
        }
    }

    /** Keeps a file that nothing can be done with, so that a new round does not write over it. */
    public static void putAside(ChaosCraftPlugin plugin, String mode, Path file) {
        if (!Files.isRegularFile(file)) return;
        try {
            Files.move(file, file.resolveSibling(FILE + ".broken"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            plugin.getLogger().warning("[" + mode + "] Could not move " + FILE + " aside: " + e.getMessage());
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
