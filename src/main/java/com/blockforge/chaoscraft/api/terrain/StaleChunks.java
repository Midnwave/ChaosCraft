package com.blockforge.chaoscraft.api.terrain;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Which chunks changed without players being told, and when to send each again. It uses no server
 * types, so it can be tested on its own.
 *
 * <p>Telling a player's game about lava block by block makes it work out the lighting for every one
 * of them, which when a lot of it comes at once brings it to a crawl. Only the chunks around players
 * are told that way. The rest are sent again whole, lighting included, a few at a time.
 */
public final class StaleChunks {

    /** A chunk, by its chunk coordinates. */
    public record Spot(int x, int z) {}

    private final Set<Spot> waiting = new LinkedHashSet<>();
    private List<Spot> viewers = List.of();
    private int reach = -1;

    /**
     * @param viewers the chunks players are standing in
     * @param reach   how many chunks around each of them get every block at once; below 0 everything does
     */
    public void viewers(List<Spot> viewers, int reach) {
        this.viewers = viewers;
        this.reach = reach;
    }

    /** True when changes in this chunk should be told block by block. */
    public boolean watched(int x, int z) {
        if (reach < 0) return true;
        for (Spot viewer : viewers) {
            if (Math.abs(viewer.x() - x) <= reach && Math.abs(viewer.z() - z) <= reach) return true;
        }
        return false;
    }

    /** Notes a change that was not told. */
    public void mark(int x, int z) {
        waiting.add(new Spot(x, z));
    }

    public boolean isEmpty() {
        return waiting.isEmpty();
    }

    public void clear() {
        waiting.clear();
    }

    /**
     * The chunks to send again now, which are forgotten: first those a player has come close to, then
     * the ones that have waited longest.
     *
     * @param close  most chunks to send because a player is near
     * @param others most chunks to send of the rest
     */
    public List<Spot> due(int close, int others) {
        List<Spot> due = new ArrayList<>();
        // With everything told block by block there is nothing "close" to hurry for
        if (reach >= 0) {
            for (Iterator<Spot> left = waiting.iterator(); left.hasNext() && due.size() < close; ) {
                Spot spot = left.next();
                if (!watched(spot.x(), spot.z())) continue;
                due.add(spot);
                left.remove();
            }
        }
        for (Iterator<Spot> left = waiting.iterator(); left.hasNext() && others > 0; others--) {
            due.add(left.next());
            left.remove();
        }
        return due;
    }
}
