package com.blockforge.chaoscraft.modes.daybreak;

import java.util.ArrayList;
import java.util.List;

/**
 * The lava that comes for one player who hides too deep. It begins a few blocks under their feet and melts its way
 * up through the rock, whether there is a cave or not. When it breaks into the room they are in, it fills it from the
 * bottom. Who walks away from it gets a new one under them a moment later, and the old one runs after them.
 *
 * <p>What somebody has built stops it. It heats that from below until it breaks.
 *
 * <p>It uses no server types, so it can be tested on its own.
 */
final class LavaChase {
    /** What there can be at a place. */
    enum What {
        LAVA, FREE,
        /** Rock and earth, which melt. */
        LAND,
        BUILT,
        /** Nothing gets through here: bedrock, something with contents, or the end of what is loaded. */
        FIRM
    }

    /** The world, as far as it matters here. */
    interface Rock {
        What at(int x, int y, int z);

        /** It never comes higher than this in a column. */
        int top(int x, int z);

        /** Lava takes the place of whatever is there. */
        void pour(int x, int y, int z);

        /** This block of the land is next, and can be seen from above. */
        void glow(int x, int y, int z);

        /** It gnaws at something built. */
        void gnaw(int x, int y, int z);
    }

    /** It begins this far under their feet, and this far when they have run from it. */
    static final int START = 8, AGAIN = 5;
    /** Further than this to the side of where it comes up they have got away from it. */
    private static final int AWAY = 5;
    private static final int WIDE = 2;
    /** A floor thicker than this is melted from the middle on. */
    private static final int THICKEST = 24;
    private static final int[][] BESIDE = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}};

    private int x, z, from, level;
    private boolean begun;

    /** How high it has come. */
    int level() {
        return level;
    }

    /**
     * It comes up by a block.
     *
     * @param px   the block their feet are in
     * @param room the free space they are in
     * @param held what is built stops it
     */
    void rise(Rock rock, int px, int py, int pz, Iterable<Room.Cell> room, boolean held) {
        boolean ran = begun && (Math.abs(px - x) > AWAY || Math.abs(pz - z) > AWAY);
        boolean fell = begun && py < level - 2 && rock.at(px, py, pz) != What.LAVA;
        if (!begun || ran || fell || py - level > START) {
            level = py - (begun ? AGAIN : START);
            // Under a floor somebody has built, however thick it is
            for (int i = 0; held && i < THICKEST && rock.at(px, level, pz) == What.BUILT; i++) level--;
            from = level;
            x = px;
            z = pz;
            begun = true;
        } else if (level < py + 2) {
            level++;
        }
        for (int dx = -WIDE; dx <= WIDE; dx++) {
            for (int dz = -WIDE; dz <= WIDE; dz++) {
                if (Math.abs(dx) == WIDE && Math.abs(dz) == WIDE) continue;
                int cx = px + dx, cz = pz + dz, next = front(rock, cx, cz, held);
                if (next > Math.min(level, rock.top(cx, cz))) continue;
                What what = rock.at(cx, next, cz);
                if (what != What.FREE && what != What.LAND) continue;
                rock.pour(cx, next, cz);
                if (rock.at(cx, next + 1, cz) == What.LAND && rock.at(cx, next + 2, cz) == What.FREE) rock.glow(cx, next + 1, cz);
            }
        }
        spread(rock, room, level);
    }

    /** The lowest place in a column that it has not taken yet. */
    private int front(Rock rock, int cx, int cz, boolean held) {
        int y = from;
        while (y <= level) {
            What what = rock.at(cx, y, cz);
            if (what != What.LAVA && (held || what != What.BUILT)) break;
            y++;
        }
        return y;
    }

    /** Heats what is built and in its way. */
    void gnaw(Rock rock, int px, int pz) {
        if (!begun) return;
        for (int dx = -WIDE; dx <= WIDE; dx++) {
            for (int dz = -WIDE; dz <= WIDE; dz++) {
                if (Math.abs(dx) == WIDE && Math.abs(dz) == WIDE) continue;
                int cx = px + dx, cz = pz + dz, next = front(rock, cx, cz, true);
                if (next > from && next <= Math.min(level, rock.top(cx, cz)) && rock.at(cx, next, cz) == What.BUILT) rock.gnaw(cx, next, cz);
            }
        }
    }

    /**
     * Lava runs on by a block, into every free place beside it or under it. It only climbs up to a level.
     *
     * @return how many places it has taken
     */
    static int spread(Rock rock, Iterable<Room.Cell> room, int level) {
        List<Room.Cell> taken = new ArrayList<>();
        for (Room.Cell cell : room) {
            if (cell.y() > rock.top(cell.x(), cell.z()) || rock.at(cell.x(), cell.y(), cell.z()) != What.FREE) continue;
            if (cell.y() <= level && rock.at(cell.x(), cell.y() - 1, cell.z()) == What.LAVA || isBeside(rock, cell)) taken.add(cell);
        }
        for (Room.Cell cell : taken) rock.pour(cell.x(), cell.y(), cell.z());
        return taken.size();
    }

    private static boolean isBeside(Rock rock, Room.Cell cell) {
        for (int[] side : BESIDE) {
            if (rock.at(cell.x() + side[0], cell.y() + side[1], cell.z() + side[2]) == What.LAVA) return true;
        }
        return false;
    }
}
