package com.blockforge.chaoscraft.api.path;

import com.blockforge.chaoscraft.api.path.RouteFinder.Trip;
import com.blockforge.chaoscraft.api.path.Survey.Area;
import com.blockforge.chaoscraft.api.path.Survey.Source;
import com.blockforge.chaoscraft.api.terrain.Terrain;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;

/**
 * Looks for ways while the game goes on: what the land is like is copied at once, which takes about a millisecond,
 * and gone through on another thread, which can take a hundred of them.
 */
public final class Scout {
    /** So many blocks it looks at in all, and how wide, high and close to its edge that is. */
    private static final int BLOCKS = 1_000_000, WIDEST = 129, LEAST_WIDE = 49, LEAST_HIGH = 64, INSIDE = 20;
    /** And so many below and above the lower and the higher one of the two. */
    private static final int BELOW = 16, ABOVE = 32;

    private final Plugin plugin;
    private final Terrain land;
    private final Toughness toughness;
    /** What came out of the last search, until somebody takes it. */
    private final AtomicReference<Route> found = new AtomicReference<>();
    private volatile boolean busy;
    /** Goes up when it has forgotten what it was asked, so that an answer to that comes too late. */
    private volatile int round;
    /** The last survey's array. Only one search at a time uses it. */
    private long[] used;

    public Scout(Plugin plugin, Terrain land, Toughness toughness) {
        this.plugin = plugin;
        this.land = land;
        this.toughness = toughness;
    }

    /** Is it still looking? */
    public boolean isBusy() {
        return busy;
    }

    /** The way it has found, once. Null when there is no new one. */
    public Route take() {
        return found.getAndSet(null);
    }

    /** What it was asked last does not matter any more, as after a teleport. */
    public void forget() {
        round++;
        found.set(null);
    }

    /**
     * Begins to look, unless it still does.
     *
     * @param atOnce waits for it, for when the game runs faster than usual
     */
    public void look(Physique body, Trip trip, boolean atOnce) {
        if (busy) return;
        Area area = area(trip, land.level.getMinY(), land.level.getMaxY());
        Source copy = copy(area);
        int asked = round;
        if (atOnce) {
            search(area, copy, body, trip, asked);
            return;
        }
        busy = true;
        Bukkit.getAsyncScheduler().runNow(plugin, task -> {
            try {
                search(area, copy, body, trip, asked);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.SEVERE, "Looking for a way went wrong", e);
            } finally {
                busy = false;
            }
        });
    }

    private void search(Area area, Source copy, Physique body, Trip trip, int asked) {
        Survey survey = new Survey(area, copy, toughness, used);
        used = survey.sums();
        Route route = RouteFinder.find(survey, body, trip);
        if (asked == round) found.set(route);
    }

    /** What to look at: around where it is, and as much of the way to where it wants to be as there is room for. */
    static Area area(Trip trip, int lowest, int highest) {
        int low = Math.max(lowest, Math.min(trip.y(), trip.toY()) - BELOW), high = Math.min(highest, Math.max(trip.y(), trip.toY()) + ABOVE);
        if (high - low + 1 < LEAST_HIGH) high = Math.min(highest, low + LEAST_HIGH - 1);
        int height = high - low + 1, side = Math.clamp((int) Math.sqrt((double) BLOCKS / height), LEAST_WIDE, WIDEST) | 1;
        int most = side / 2 - INSIDE;
        return new Area(trip.x() + Math.clamp((trip.toX() - trip.x()) / 2, -most, most) - side / 2, low,
                trip.z() + Math.clamp((trip.toZ() - trip.z()) / 2, -most, most) - side / 2, side, height, side);
    }

    private Source copy(Area area) {
        int minX = area.x() >> 4, minZ = area.z() >> 4, minY = area.y() >> 4, lowest = land.level.getMinSectionY();
        int wide = (area.x() + area.sizeX() - 1 >> 4) - minX + 1, deep = (area.z() + area.sizeZ() - 1 >> 4) - minZ + 1, high = (area.y() + area.sizeY() - 1 >> 4) - minY + 1;
        Source[] sections = new Source[wide * deep * high];
        for (int cx = 0; cx < wide; cx++) {
            for (int cz = 0; cz < deep; cz++) {
                LevelChunk chunk = land.chunk(minX + cx, minZ + cz);
                for (int cy = 0; cy < high; cy++) sections[(cx * deep + cz) * high + cy] = copy(chunk, minY + cy - lowest);
            }
        }
        return (x, y, z) -> sections[(((x >> 4) - minX) * deep + (z >> 4) - minZ) * high + (y >> 4) - minY].at(x & 15, y & 15, z & 15);
    }

    private static final Source UNKNOWN = (x, y, z) -> null, EMPTY = (x, y, z) -> Terrain.AIR;

    private static Source copy(LevelChunk chunk, int index) {
        if (chunk == null || index < 0 || index >= chunk.getSections().length) return UNKNOWN;
        LevelChunkSection section = chunk.getSections()[index];
        if (section.hasOnlyAir()) return EMPTY;
        var states = section.getStates().copy();
        return states::get;
    }
}