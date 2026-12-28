package com.blockforge.chaoscraft.modes.doom;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.terrain.StaleChunks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.Player;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

/**
 * Rising lava for Doom Mode.
 *
 * <p>Fills the arena with real lava blocks from the configured start Y upward,
 * a set number of positions per rise, one 16-block square after another. Every
 * block it turns into lava is recorded, and only those are removed when the mode
 * ends: lava that was there before stays. The record is also kept on disk, so
 * that a crash cannot leave the arena full of lava for good.
 *
 * <p>How the cost is kept down:
 * <ul>
 *   <li>Blocks are written with {@code LevelChunk.setBlockState} with onPlace
 *       skipped. Section counts, heightmaps, lighting and saving stay correct,
 *       but new lava gets no scheduled fluid tick of its own. (Lava flow is
 *       cancelled by {@link DoomDamageHandler}, so those ticks did nothing
 *       visible.)</li>
 *   <li>Players are told block by block only about the chunks around them
 *       ({@code sendBlockUpdated}, which the server collects into one packet per
 *       chunk section per tick). Chunks further off are sent again whole, a few a
 *       tick, so a player's game never has to light them itself (see
 *       {@link StaleChunks}).</li>
 *   <li>The chunk and section are looked up once per run of up to 16 blocks.</li>
 *   <li>Cleanup goes straight to the recorded blocks.</li>
 * </ul>
 */
public class DoomLavaRise {

    private final ChaosCraftPlugin plugin;
    private final DoomConfig config;
    private final DoomArenaManager arena;

    private static final BlockState NMS_LAVA = Blocks.LAVA.defaultBlockState();
    private static final BlockState NMS_AIR = Blocks.AIR.defaultBlockState();

    // No onPlace, neighbour updates, shape updates or drops
    private static final int WRITE_FLAGS = Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    private static final Predicate<BlockState> IS_AIR = BlockState::isAir;
    private static final Predicate<BlockState> IS_LAVA = state -> state.is(Blocks.LAVA);

    // Fill state
    private boolean active = false;
    private int currentFillY;      // Y layer currently being swept
    private boolean filling = false;
    private int riseGapCounter = 0;   // ticks waited since last rise ended
    private int riseFillCounter = 0;  // ticks elapsed within current rise
    private int blocksPlacedThisRise = 0; // positions swept in current rise
    // Position within the current Y layer, persists across rises
    private LavaSweep.Squares cursor;

    // Cost of the current layer, shown in the debug log
    private int layerLavaPlaced;
    private long layerNanos;

    // Arena dimensions (cached)
    private int minX, maxX, minZ, maxZ;

    // Saved gamerule state (restored on stop to avoid permanent world changes)
    private Boolean savedDoFireTick = null;
    private Boolean savedMobGriefing = null;

    // What this round has turned into lava, and earlier records still being cleared
    private LavaLedger placed = new LavaLedger();
    private final List<Cleanup> clearing = new ArrayList<>();
    // Chunks changed without players being told yet
    private final StaleChunks stale = new StaleChunks();

    // Chunks sent again because a player has come near, and per tick while clearing up
    private static final int CLOSE_CHUNKS_PER_TICK = 6;
    private static final int CLEANUP_CHUNKS_PER_TICK = 3;
    private String recordWorld = "";

    // The copy of the record on disk
    private static final String RECORD_FILE = "doom-lava-record.bin";
    private static final int SAVE_EVERY_TICKS = 100;
    private boolean recovered = false; // whether what an earlier run left on disk has been dealt with
    private boolean unsaved = false;
    private int ticksSinceSave = 0;
    private long saveNumber = 0;
    private long storedNumber = 0; // guarded by this

    // Tiny floor so 0 or negative values cannot freeze cleanup
    private static final int CLEANUP_BATCH_FLOOR = 100;

    public DoomLavaRise(ChaosCraftPlugin plugin, DoomConfig config, DoomArenaManager arena) {
        this.plugin = plugin;
        this.config = config;
        this.arena = arena;
    }

    /**
     * Start the lava rise system. Called when Doom Mode starts.
     */
    public void start() {
        if (!config.isLavaRiseEnabled()) {
            plugin.debug("[Doom] Lava rise disabled in config.");
            return;
        }
        if (!arena.isConfigured()) {
            plugin.getLogger().warning("[Doom] Cannot start lava rise — arena not configured!");
            return;
        }

        // Last chance for anything left on disk: this round's saves replace it
        recover();
        recovered = true;

        currentFillY = config.getLavaRiseStartY();
        filling = false;
        active = true;
        riseGapCounter = 0;
        riseFillCounter = 0;
        blocksPlacedThisRise = 0;
        layerLavaPlaced = 0;
        layerNanos = 0;
        placed = new LavaLedger();
        unsaved = false;
        ticksSinceSave = 0;

        // Cache arena dimensions
        minX = arena.getMinX();
        maxX = arena.getMaxX();
        minZ = arena.getMinZ();
        maxZ = arena.getMaxZ();
        int xWidth = maxX - minX + 1;
        int zWidth = maxZ - minZ + 1;

        // Begin in the arena's NW corner
        cursor = new LavaSweep.Squares(minX, minZ, maxX, maxZ);

        // Pre-load all arena chunks to avoid stalls during fill
        preloadArenaChunks();

        // Disable fire spread + mob griefing in the arena world. When lava hits
        // the surface it ignites flammable blocks (grass/leaves/trees/wood) which
        // cascades into huge fire-tick + block-update loads → client FPS drops.
        // We save previous values and restore on stop().
        World arenaWorld = arena.getArenaWorld();
        if (arenaWorld != null) {
            recordWorld = arenaWorld.getName();
            savedDoFireTick = arenaWorld.getGameRuleValue(GameRule.DO_FIRE_TICK);
            savedMobGriefing = arenaWorld.getGameRuleValue(GameRule.MOB_GRIEFING);
            arenaWorld.setGameRule(GameRule.DO_FIRE_TICK, false);
            arenaWorld.setGameRule(GameRule.MOB_GRIEFING, false);
        }

        plugin.getLogger().info("[Doom] Lava rise started at Y=" + currentFillY
                + ", max Y=" + config.getLavaRiseMaxY()
                + ", arena=" + xWidth + "x" + zWidth + " (" + (xWidth * zWidth) + " blocks/level)"
                + ", blocks-per-rise=" + config.getBlocksPerRise()
                + ", ticks-per-rise=" + config.getTicksPerRise()
                + ", rise-interval=" + config.getRiseIntervalTicks()
                + ", rise-amount=" + config.getRiseAmount());
    }

    /**
     * Pre-load all chunks that the arena spans. This ensures no async chunk
     * loading during fill operations which would cause stalls.
     */
    private void preloadArenaChunks() {
        World world = arena.getArenaWorld();
        if (world == null) return;

        int minChunkX = minX >> 4;
        int maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4;
        int maxChunkZ = maxZ >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                if (!world.isChunkLoaded(cx, cz)) {
                    world.getChunkAt(cx, cz); // Force-load synchronously
                }
            }
        }
    }

    /**
     * Called every tick from DoomMode.onTick().
     *
     * <p>Cycle: IDLE (waiting rise-interval-ticks) → FILLING (placing
     * blocks-per-rise blocks spread across ticks-per-rise ticks) → IDLE …
     *
     * <p>The cursor and currentFillY persist between rises so each rise picks up
     * where the last one left off. When the current Y layer is fully swept, Y
     * advances by rise-amount.
     */
    public void tick() {
        if (!active) return;

        World world = arena.getArenaWorld();
        if (world != null) {
            stale.viewers(viewers(world), config.getSmoothChunks());
            resend(world, CLOSE_CHUNKS_PER_TICK, Math.max(1, config.getFarChunksPerTick()));
        }

        if (++ticksSinceSave >= SAVE_EVERY_TICKS && unsaved) {
            writeRecord();
        }

        int maxY = Math.min(config.getLavaRiseMaxY(), arena.getMaxY());
        if (currentFillY > maxY) return; // reached ceiling

        if (!filling) {
            riseGapCounter++;
            if (riseGapCounter >= config.getRiseIntervalTicks()) {
                riseGapCounter = 0;
                filling = true;
                riseFillCounter = 0;
                blocksPlacedThisRise = 0;
            } else {
                return;
            }
        }

        processFillTick(maxY);
    }

    /**
     * Sweep this tick's share of the current rise's block budget. Every swept
     * position counts towards the budget, whether or not it was air.
     */
    private void processFillTick(int maxY) {
        World world = arena.getArenaWorld();
        if (world == null) {
            filling = false;
            return;
        }

        int blocksPerRise = Math.max(1, config.getBlocksPerRise());
        int ticksPerRise = Math.max(1, config.getTicksPerRise());
        int remaining = LavaSweep.positionsThisTick(
                blocksPerRise, ticksPerRise, riseFillCounter, blocksPlacedThisRise);

        ServerLevel level = ((CraftWorld) world).getHandle();
        long started = System.nanoTime();
        while (remaining > 0) {
            if (currentFillY > maxY) {
                // Reached ceiling mid-tick — stop
                filling = false;
                return;
            }

            int run = cursor.run(remaining);
            layerLavaPlaced += fillRun(level, cursor.x(), currentFillY, cursor.z(), run);
            remaining -= run;
            blocksPlacedThisRise += run;

            if (cursor.advance(run)) {
                // Layer fully swept — advance Y by rise-amount
                currentFillY += config.getRiseAmount();
                long now = System.nanoTime();
                plugin.debug("[Doom] Lava layer complete (" + layerLavaPlaced + " lava placed, "
                        + millis(layerNanos + now - started) + " ms of server time) — advancing to Y="
                        + currentFillY);
                layerLavaPlaced = 0;
                layerNanos = 0;
                started = now;
            }
        }
        layerNanos += System.nanoTime() - started;

        riseFillCounter++;

        // Rise done when we've placed the full budget OR ran out of ticks
        if (blocksPlacedThisRise >= blocksPerRise || riseFillCounter >= ticksPerRise) {
            filling = false;
        }
    }

    /** The chunks that players who are playing stand in. */
    private static List<StaleChunks.Spot> viewers(World world) {
        List<StaleChunks.Spot> spots = new ArrayList<>();
        for (Player player : world.getPlayers()) {
            if (player.getGameMode() == GameMode.SPECTATOR) continue;
            spots.add(new StaleChunks.Spot(player.getLocation().getBlockX() >> 4,
                    player.getLocation().getBlockZ() >> 4));
        }
        return spots;
    }

    /** Sends whole chunks whose changes players have not been told about. */
    @SuppressWarnings("deprecation") // refreshChunk is still the way to send a chunk again
    private void resend(World world, int close, int others) {
        if (stale.isEmpty()) return;
        for (StaleChunks.Spot spot : stale.due(close, others)) {
            world.refreshChunk(spot.x(), spot.z());
        }
    }

    /**
     * Turn the air in a run along X into lava and record it. The run must not
     * cross a chunk border. Returns how many blocks were changed.
     */
    private int fillRun(ServerLevel level, int x, int y, int z, int length) {
        if (level.isOutsideBuildHeight(y)) return 0;
        LevelChunk chunk = level.getChunk(x >> 4, z >> 4);
        LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
        if (!section.maybeHas(IS_AIR)) return 0; // nothing in this section to fill

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean tell = stale.watched(x >> 4, z >> 4);
        int changed = 0;
        for (int i = 0; i < length; i++) {
            BlockState existing = section.getBlockState((x + i) & 15, y & 15, z & 15);
            if (existing.isAir()) {
                replace(level, chunk, pos.set(x + i, y, z), existing, NMS_LAVA, tell);
                placed.add(x + i, y, z);
                changed++;
            }
        }
        if (changed > 0) {
            unsaved = true;
            if (!tell) stale.mark(x >> 4, z >> 4);
        }
        return changed;
    }

    private static void replace(ServerLevel level, LevelChunk chunk, BlockPos pos,
                                BlockState from, BlockState to, boolean tell) {
        chunk.setBlockState(pos, to, WRITE_FLAGS);
        if (tell) level.sendBlockUpdated(pos, from, to, Block.UPDATE_CLIENTS);
    }

    /**
     * Stop the lava rise system.
     */
    public void stop() {
        active = false;
        filling = false;

        // Restore any gamerules we modified on start
        World w = arena.getArenaWorld();
        if (w != null) {
            if (savedDoFireTick != null) {
                w.setGameRule(GameRule.DO_FIRE_TICK, savedDoFireTick);
                savedDoFireTick = null;
            }
            if (savedMobGriefing != null) {
                w.setGameRule(GameRule.MOB_GRIEFING, savedMobGriefing);
                savedMobGriefing = null;
            }
        }
    }

    /**
     * Remove the lava this round placed, a part each tick. Nothing else is
     * touched: lava that was there before, and any fire, stay as they are.
     */
    public void cleanup() {
        LavaLedger ledger = placed;
        placed = new LavaLedger();
        unsaved = false;

        if (!config.isCleanupOnEnd()) {
            plugin.debug("[Doom] Lava cleanup disabled — lava blocks left in place.");
            writeRecord();
        } else if (ledger.isEmpty()) {
            writeRecord();
        } else {
            clear(recordWorld, ledger);
        }
    }

    /**
     * Deal with lava recorded by a run of the server that never finished cleaning
     * up, such as one that crashed. Safe to call more than once.
     */
    void recover() {
        if (recovered) return;
        Path file = recordFile();
        if (!Files.isRegularFile(file)) {
            recovered = true;
            return;
        }
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            Map.Entry<String, LavaLedger> record = LavaLedger.read(in);
            if (Bukkit.getWorld(record.getKey()) == null) return; // not loaded yet
            recovered = true;
            if (config.isCleanupOnEnd() && !record.getValue().isEmpty()) {
                plugin.getLogger().info("[Doom] Clearing lava left over from a round that did not clean up.");
                recordWorld = record.getKey();
                clear(recordWorld, record.getValue());
            }
        } catch (IOException e) {
            recovered = true;
            plugin.getLogger().warning("[Doom] Could not read " + RECORD_FILE + ": " + e.getMessage());
        }
    }

    private void clear(String world, LavaLedger ledger) {
        int positionsPerTick = Math.max(CLEANUP_BATCH_FLOOR, config.getCleanupBlocksPerTick());
        int maxChanges = config.getCleanupMaxChangesPerTick();
        long changesPerTick = maxChanges > 0 ? Math.max(CLEANUP_BATCH_FLOOR, maxChanges) : Long.MAX_VALUE;
        int maxMillis = config.getCleanupMaxMillisPerTick();
        long nanosPerTick = maxMillis > 0 ? TimeUnit.MILLISECONDS.toNanos(maxMillis) : Long.MAX_VALUE;

        plugin.getLogger().info("[Doom] Starting lava cleanup — " + ledger.size() + " blocks placed by the mode.");

        Cleanup job = new Cleanup(world, ledger);
        clearing.add(job);

        Runnable finishNow = () -> {
            job.run(Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE);
            World cleared = Bukkit.getWorld(world);
            if (cleared != null) resend(cleared, 0, Integer.MAX_VALUE);
        };
        if (!plugin.isEnabled()) {
            finishNow.run();
            return;
        }

        writeRecord();
        var pending = plugin.getModeManager().getPendingCleanups();
        pending.add(finishNow);
        boolean[] cleared = {false};
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            World at = Bukkit.getWorld(world);
            // A new round sends its own chunks, and these go out with them
            if (at != null && !active) {
                stale.viewers(viewers(at), config.getSmoothChunks());
                resend(at, CLOSE_CHUNKS_PER_TICK, CLEANUP_CHUNKS_PER_TICK);
            }
            if (!cleared[0] && job.run(positionsPerTick, changesPerTick, nanosPerTick)) {
                cleared[0] = true;
                pending.remove(finishNow);
            }
            if (cleared[0] && (active || at == null || stale.isEmpty())) task.cancel();
        }, 0L, 1L);
    }

    /** One lava cleanup, resumable from where the last call stopped. */
    private final class Cleanup {

        private final String worldName;
        private final LavaLedger ledger;
        private long removed;
        private long nanos;
        private int calls;

        Cleanup(String worldName, LavaLedger ledger) {
            this.worldName = worldName;
            this.ledger = ledger;
        }

        /**
         * Remove recorded lava until a limit is reached. A recorded block that is
         * no longer lava is left as it is.
         *
         * @return true once the whole record is done
         */
        boolean run(long positionLimit, long changeLimit, long nanoLimit) {
            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                plugin.getLogger().warning("[Doom] Cleanup aborted — world " + worldName + " is not loaded.");
                clearing.remove(this);
                return true;
            }
            ServerLevel level = ((CraftWorld) world).getHandle();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

            long started = System.nanoTime();
            long examined = 0;
            long changed = 0;
            boolean outOfTime = false;
            while (!ledger.isEmpty() && !outOfTime && examined < positionLimit && changed < changeLimit) {
                LavaLedger.Section recorded = ledger.first();
                LevelChunk chunk = level.getChunk(recorded.chunkX, recorded.chunkZ);
                int index = level.getSectionIndexFromSectionY(recorded.sectionY);
                LevelChunkSection section = index >= 0 && index < chunk.getSections().length
                        ? chunk.getSection(index) : null;

                if (section == null || !section.maybeHas(IS_LAVA)) {
                    ledger.drop(recorded);
                } else {
                    while (recorded.count() > 0 && !outOfTime
                            && examined < positionLimit && changed < changeLimit) {
                        int at = ledger.take(recorded);
                        int x = at & 15, y = at >> 8, z = at >> 4 & 15;
                        BlockState existing = section.getBlockState(x, y, z);
                        if (IS_LAVA.test(existing)) {
                            pos.set(recorded.chunkX << 4 | x, recorded.sectionY << 4 | y,
                                    recorded.chunkZ << 4 | z);
                            // Never block by block: taking lava away costs a game more than adding it
                            boolean tell = config.getSmoothChunks() < 0;
                            replace(level, chunk, pos, existing, NMS_AIR, tell);
                            if (!tell) stale.mark(recorded.chunkX, recorded.chunkZ);
                            changed++;
                        }
                        // Reading the clock costs more than a block, so only now and then
                        if ((++examined & 255) == 0) {
                            outOfTime = System.nanoTime() - started >= nanoLimit;
                        }
                    }
                }
                if (!outOfTime) outOfTime = System.nanoTime() - started >= nanoLimit;
            }

            removed += changed;
            nanos += System.nanoTime() - started;
            calls++;
            if (!ledger.isEmpty()) return false;

            clearing.remove(this);
            writeRecord();
            plugin.getLogger().info("[Doom] Lava cleanup complete — removed " + removed
                    + " blocks in " + calls + " ticks, " + millis(nanos) + " ms of server time.");
            return true;
        }
    }

    // ---- The record on disk ----

    private Path recordFile() {
        return plugin.getDataFolder().toPath().resolve(RECORD_FILE);
    }

    /** Save everything still to be cleared, or delete the file when there is nothing. */
    private void writeRecord() {
        ticksSinceSave = 0;
        unsaved = false;
        if (!recovered) return; // an earlier run's record is still waiting

        List<LavaLedger> live = new ArrayList<>();
        if (!placed.isEmpty()) live.add(placed);
        for (Cleanup job : clearing) {
            if (!job.ledger.isEmpty()) live.add(job.ledger);
        }

        byte[] data = null;
        if (!live.isEmpty() && config.isCleanupOnEnd()) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DataOutputStream out = new DataOutputStream(bytes)) {
                LavaLedger.write(out, recordWorld, live);
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e); // writing to memory cannot fail
            }
            data = bytes.toByteArray();
        }

        long number = ++saveNumber;
        byte[] snapshot = data;
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> storeRecord(number, snapshot));
        } else {
            storeRecord(number, snapshot);
        }
    }

    private synchronized void storeRecord(long number, byte[] data) {
        if (number < storedNumber) return; // a newer one is already on disk
        storedNumber = number;
        Path file = recordFile();
        try {
            if (data == null) {
                Files.deleteIfExists(file);
                return;
            }
            Files.createDirectories(file.getParent());
            Path part = file.resolveSibling(RECORD_FILE + ".part");
            Files.write(part, data);
            Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            plugin.getLogger().warning("[Doom] Could not save " + RECORD_FILE + ": " + e.getMessage());
        }
    }

    private static String millis(long nanos) {
        return String.format(java.util.Locale.ROOT, "%.1f", nanos / 1_000_000.0);
    }

    /**
     * Get the current lava Y level (for display/placeholders).
     */
    public int getCurrentLavaY() {
        return currentFillY;
    }

    public boolean isActive() {
        return active;
    }
}
