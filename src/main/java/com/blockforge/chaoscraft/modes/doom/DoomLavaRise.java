package com.blockforge.chaoscraft.modes.doom;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;

import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

/**
 * Rising lava for Doom Mode.
 *
 * <p>Fills the arena with real lava blocks from the configured start Y upward,
 * a set number of positions per rise, and removes them when the mode ends.
 *
 * <p>How the cost is kept down:
 * <ul>
 *   <li>Blocks are written with {@code LevelChunk.setBlockState} with onPlace
 *       skipped. Section counts, heightmaps, lighting and saving stay correct,
 *       but new lava gets no scheduled fluid tick of its own. (Lava flow is
 *       cancelled by {@link DoomDamageHandler}, so those ticks did nothing
 *       visible.)</li>
 *   <li>Clients are told through {@code sendBlockUpdated}, which the server
 *       collects into one packet per chunk section per tick.</li>
 *   <li>The chunk and section are looked up once per run of up to 16 blocks.</li>
 *   <li>Cleanup asks each section's palette whether it can hold lava or fire at
 *       all, and skips it if not.</li>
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
    private static final Predicate<BlockState> IS_LAVA_OR_FIRE =
            state -> state.is(Blocks.LAVA) || state.is(Blocks.FIRE);

    // Fill state
    private boolean active = false;
    private int currentFillY;      // Y layer currently being swept
    private boolean filling = false;
    private int riseGapCounter = 0;   // ticks waited since last rise ended
    private int riseFillCounter = 0;  // ticks elapsed within current rise
    private int blocksPlacedThisRise = 0; // positions swept in current rise
    // Sweep cursor — position within the current Y layer, persists across rises
    private int sweepX;
    private int sweepZ;

    // Cost of the current layer, shown in the debug log
    private int layerLavaPlaced;
    private long layerNanos;

    // Arena dimensions (cached)
    private int minX, maxX, minZ, maxZ;

    // Saved gamerule state (restored on stop to avoid permanent world changes)
    private Boolean savedDoFireTick = null;
    private Boolean savedMobGriefing = null;

    // Cleanup padding — lava at the surface flows outward a handful of blocks
    // before the source-distance check halts it, so ~12 is plenty.
    private static final int CLEANUP_PADDING_XZ = 12;
    // Lava flows DOWN not up, so vertical padding is tiny.
    private static final int CLEANUP_PADDING_UP = 2;
    private static final int CLEANUP_PADDING_DOWN = 4;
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

        currentFillY = config.getLavaRiseStartY();
        filling = false;
        active = true;
        riseGapCounter = 0;
        riseFillCounter = 0;
        blocksPlacedThisRise = 0;
        layerLavaPlaced = 0;
        layerNanos = 0;

        // Cache arena dimensions
        minX = arena.getMinX();
        maxX = arena.getMaxX();
        minZ = arena.getMinZ();
        maxZ = arena.getMaxZ();
        int xWidth = maxX - minX + 1;
        int zWidth = maxZ - minZ + 1;

        // Reset sweep cursor to arena's NW corner
        sweepX = minX;
        sweepZ = minZ;

        // Pre-load all arena chunks to avoid stalls during fill
        preloadArenaChunks();

        // Disable fire spread + mob griefing in the arena world. When lava hits
        // the surface it ignites flammable blocks (grass/leaves/trees/wood) which
        // cascades into huge fire-tick + block-update loads → client FPS drops.
        // We save previous values and restore on stop().
        World arenaWorld = arena.getArenaWorld();
        if (arenaWorld != null) {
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
     * <p>The sweep cursor (sweepX/sweepZ/currentFillY) persists between rises
     * so each rise picks up where the last one left off. When the current Y
     * layer is fully swept, Y advances by rise-amount.
     */
    public void tick() {
        if (!active) return;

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

            int run = LavaSweep.runLength(sweepX, maxX, remaining);
            layerLavaPlaced += fillRun(level, sweepX, currentFillY, sweepZ, run);
            remaining -= run;
            blocksPlacedThisRise += run;

            // Advance sweep cursor: X → Z → Y
            sweepX += run;
            if (sweepX > maxX) {
                sweepX = minX;
                sweepZ++;
                if (sweepZ > maxZ) {
                    // Layer fully swept — advance Y by rise-amount, reset XZ
                    sweepZ = minZ;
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
        }
        layerNanos += System.nanoTime() - started;

        riseFillCounter++;

        // Rise done when we've placed the full budget OR ran out of ticks
        if (blocksPlacedThisRise >= blocksPerRise || riseFillCounter >= ticksPerRise) {
            filling = false;
        }
    }

    /**
     * Turn the air in a run along X into lava. The run must not cross a chunk
     * border. Returns how many blocks were changed.
     */
    private int fillRun(ServerLevel level, int x, int y, int z, int length) {
        if (level.isOutsideBuildHeight(y)) return 0;
        LevelChunk chunk = level.getChunk(x >> 4, z >> 4);
        LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
        if (!section.maybeHas(IS_AIR)) return 0; // nothing in this section to fill

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int placed = 0;
        for (int i = 0; i < length; i++) {
            BlockState existing = section.getBlockState((x + i) & 15, y & 15, z & 15);
            if (existing.isAir()) {
                replace(level, chunk, pos.set(x + i, y, z), existing, NMS_LAVA);
                placed++;
            }
        }
        return placed;
    }

    private static void replace(ServerLevel level, LevelChunk chunk, BlockPos pos,
                                BlockState from, BlockState to) {
        chunk.setBlockState(pos, to, WRITE_FLAGS);
        level.sendBlockUpdated(pos, from, to, Block.UPDATE_CLIENTS);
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
     * Clean up all lava blocks placed during the mode.
     *
     * <p>Sweeps a PADDED bounding box around the arena, not just the original
     * arena rectangle. Lava placed at the top layer flows outward onto
     * surrounding terrain — if we only scanned the original bounds, those
     * overflow blocks would stay behind forever. The padded box + LAVA-type
     * check catches every lava block produced by the mode.
     *
     * <p>The Y sweep also extends slightly past currentFillY to catch any
     * lava that flowed up over small walls or into tall air pockets.
     */
    public void cleanup() {
        if (!config.isCleanupOnEnd()) {
            plugin.debug("[Doom] Lava cleanup disabled — lava blocks left in place.");
            return;
        }

        World world = arena.getArenaWorld();
        if (world == null) {
            plugin.getLogger().warning("[Doom] Cleanup aborted — arena world null.");
            return;
        }

        // Always read arena bounds fresh from the arena manager — the cached
        // fields are only set in start(), so if start() was short-circuited or
        // cleanup runs in an unexpected order we'd otherwise sweep an empty box.
        if (!arena.isConfigured()) {
            plugin.getLogger().warning("[Doom] Cleanup aborted — arena not configured.");
            return;
        }

        // Y range: tight to the actual fill range, not the entire arena column.
        // currentFillY is the next-to-fill Y, so the top lava block is at
        // currentFillY-1. Lava can flow a few blocks down past the start-y if
        // terrain dips, hence CLEANUP_PADDING_DOWN. It cannot flow up, so the
        // up padding is tiny.
        int startY = Math.max(world.getMinHeight(),
                config.getLavaRiseStartY() - CLEANUP_PADDING_DOWN);
        int topFill = (currentFillY > 0)
                ? currentFillY
                : Math.min(config.getLavaRiseMaxY(), arena.getMaxY());
        int endY = Math.min(world.getMaxHeight() - 1, topFill + CLEANUP_PADDING_UP);

        // Padded X/Z sweep — extend beyond arena bounds to catch overflow lava
        int sweepMinX = arena.getMinX() - CLEANUP_PADDING_XZ;
        int sweepMaxX = arena.getMaxX() + CLEANUP_PADDING_XZ;
        int sweepMinZ = arena.getMinZ() - CLEANUP_PADDING_XZ;
        int sweepMaxZ = arena.getMaxZ() + CLEANUP_PADDING_XZ;

        int positionsPerTick = Math.max(CLEANUP_BATCH_FLOOR, config.getCleanupBlocksPerTick());
        int maxChanges = config.getCleanupMaxChangesPerTick();
        long changesPerTick = maxChanges > 0 ? Math.max(CLEANUP_BATCH_FLOOR, maxChanges) : Long.MAX_VALUE;
        int maxMillis = config.getCleanupMaxMillisPerTick();
        long nanosPerTick = maxMillis > 0 ? TimeUnit.MILLISECONDS.toNanos(maxMillis) : Long.MAX_VALUE;

        if (startY >= endY) {
            plugin.getLogger().warning("[Doom] Cleanup aborted — invalid Y range ("
                    + startY + " >= " + endY + ").");
            return;
        }

        plugin.getLogger().info("[Doom] Starting lava cleanup — sweep box ["
                + sweepMinX + ".." + sweepMaxX + "] x ["
                + sweepMinZ + ".." + sweepMaxZ + "] y=" + startY + ".." + endY
                + " (up to " + positionsPerTick + " blocks/tick)");

        Cleanup job = new Cleanup(new LavaSweep.Box(
                sweepMinX, startY, sweepMinZ, sweepMaxX, endY, sweepMaxZ));

        Runnable finishNow = () -> job.run(Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE);
        if (!plugin.isEnabled()) {
            finishNow.run();
            return;
        }

        var pending = plugin.getModeManager().getPendingCleanups();
        pending.add(finishNow);
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (job.run(positionsPerTick, changesPerTick, nanosPerTick)) {
                task.cancel();
                pending.remove(finishNow);
            }
        }, 0L, 1L);
    }

    /** One lava cleanup, resumable from where the last call stopped. */
    private final class Cleanup {

        private final LavaSweep.Box box;
        private long removed;
        private long nanos;
        private int calls;

        Cleanup(LavaSweep.Box box) {
            this.box = box;
        }

        /**
         * Remove lava and fire until a limit is reached. Positions in sections
         * that cannot hold either are skipped and do not count.
         *
         * @return true once the whole box is done
         */
        boolean run(long positionLimit, long changeLimit, long nanoLimit) {
            World world = arena.getArenaWorld();
            if (world == null) return true;
            ServerLevel level = ((CraftWorld) world).getHandle();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

            long started = System.nanoTime();
            long examined = 0;
            long changed = 0;
            boolean outOfTime = false;
            while (!box.done() && !outOfTime && examined < positionLimit && changed < changeLimit) {
                LevelChunk chunk = level.getChunk(box.chunkX(), box.chunkZ());
                LevelChunkSection section =
                        chunk.getSection(level.getSectionIndexFromSectionY(box.sectionY()));

                int size = box.size();
                if (section.maybeHas(IS_LAVA_OR_FIRE)) {
                    while (box.offset() < size && !outOfTime
                            && examined < positionLimit && changed < changeLimit) {
                        int x = box.x(), y = box.y(), z = box.z();
                        BlockState existing = section.getBlockState(x & 15, y & 15, z & 15);
                        if (IS_LAVA_OR_FIRE.test(existing)) {
                            replace(level, chunk, pos.set(x, y, z), existing, NMS_AIR);
                            changed++;
                        }
                        box.advance();
                        // Reading the clock costs more than a block, so only now and then
                        if ((++examined & 255) == 0) {
                            outOfTime = System.nanoTime() - started >= nanoLimit;
                        }
                    }
                    if (box.offset() >= size) box.nextSlice();
                } else {
                    box.nextSlice();
                }
                if (!outOfTime) outOfTime = System.nanoTime() - started >= nanoLimit;
            }

            removed += changed;
            nanos += System.nanoTime() - started;
            calls++;
            if (!box.done()) return false;

            plugin.getLogger().info("[Doom] Lava cleanup complete — removed " + removed
                    + " blocks in " + calls + " ticks, " + millis(nanos) + " ms of server time.");
            return true;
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
