package com.blockforge.chaoscraft.modes.daybreak;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The free space someone is in: every place that can be reached from there without breaking anything. It
 * tells whether they have closed themselves in, and if not, the way by which something can come in.
 *
 * <p>It uses no server types, so it can be tested on its own.
 */
final class Room {
    /** A place in the world. */
    record Cell(int x, int y, int z) {}

    /** What it has to know about the world. */
    interface Cells {
        /** Can something fly through here? */
        boolean free(int x, int y, int z);

        /** Is there nothing but sky over this place? */
        boolean open(int x, int y, int z);

        /** Is there a block that is not part of the land? */
        boolean built(int x, int y, int z);
    }

    private static final int[][] SIDES = {{0, 1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}};
    private static final long NOWHERE = Long.MIN_VALUE;

    /** Each place, and the one before it on the way from where it began. */
    private final Map<Long, Long> from = new HashMap<>();
    private final boolean closed;
    private boolean built;
    private final List<Cell> way;

    /**
     * Looks around from a free place until it finds the sky.
     *
     * @param most after so many places it gives up: whoever is in there has all the room of a cave
     */
    Room(Cells cells, int x, int y, int z, int most) {
        Deque<Cell> next = new ArrayDeque<>();
        next.add(new Cell(x, y, z));
        from.put(HeatMap.pack(x, y, z), NOWHERE);
        Cell sky = null;
        while (!next.isEmpty() && from.size() <= most) {
            Cell cell = next.poll();
            if (cells.open(cell.x, cell.y, cell.z)) {
                sky = cell;
                break;
            }
            long here = HeatMap.pack(cell.x, cell.y, cell.z);
            for (int[] side : SIDES) {
                int nx = cell.x + side[0], ny = cell.y + side[1], nz = cell.z + side[2];
                long there = HeatMap.pack(nx, ny, nz);
                if (from.containsKey(there)) continue;
                if (!cells.free(nx, ny, nz)) {
                    built |= cells.built(nx, ny, nz);
                    continue;
                }
                from.put(there, here);
                next.add(new Cell(nx, ny, nz));
            }
        }
        closed = sky == null && next.isEmpty();
        way = sky == null ? List.of() : wayFrom(sky);
    }

    private List<Cell> wayFrom(Cell sky) {
        List<Cell> way = new ArrayList<>();
        for (long at = HeatMap.pack(sky.x, sky.y, sky.z); at != NOWHERE; at = from.get(at)) {
            way.add(new Cell(HeatMap.unpackX(at), HeatMap.unpackY(at), HeatMap.unpackZ(at)));
        }
        return Collections.unmodifiableList(way);
    }

    /** Is there no way in? */
    boolean closed() {
        return closed;
    }

    /** Is there no way in because somebody has built something, be it only one block in the mouth of a cave? */
    boolean sealed() {
        return closed && built;
    }

    /** From the open air to where they are; empty when there is no way in, or none was found. */
    List<Cell> way() {
        return way;
    }

    /** Every place of it, or as many as it has looked at. */
    List<Cell> cells() {
        List<Cell> cells = new ArrayList<>(from.size());
        for (long at : from.keySet()) cells.add(new Cell(HeatMap.unpackX(at), HeatMap.unpackY(at), HeatMap.unpackZ(at)));
        return cells;
    }

    boolean holds(int x, int y, int z) {
        return from.containsKey(HeatMap.pack(x, y, z));
    }
}
