package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.terrain.Place;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Attacks have to break a wall before they get to what is behind it. */
class WallsTest {
    /** A plain at y 0 with whatever is built on it. */
    private static final class Plain implements Room.Cells, BlastWave.Target {
        private final Map<Long, Double> walls = new HashMap<>();
        private final Set<Long> cracked = new HashSet<>();
        double power;

        /** A hollow box, from corner to corner. */
        Plain house(int half, int high, double lasts) {
            for (int x = -half; x <= half; x++) {
                for (int y = 0; y <= high; y++) {
                    for (int z = -half; z <= half; z++) {
                        if (Math.abs(x) == half || Math.abs(z) == half || y == 0 || y == high) walls.put(Place.pack(x, y, z), lasts);
                    }
                }
            }
            return this;
        }

        @Override
        public boolean free(int x, int y, int z) {
            return y >= 0 && !walls.containsKey(Place.pack(x, y, z));
        }

        @Override
        public boolean open(int x, int y, int z) {
            for (int above = y; above < 40; above++) if (!free(x, above, z)) return false;
            return true;
        }

        @Override
        public boolean built(int x, int y, int z) {
            return walls.containsKey(Place.pack(x, y, z));
        }

        @Override
        public boolean hit(int x, int y, int z, double far) {
            assertTrue(far >= 0 && far <= 1);
            Double lasts = walls.get(Place.pack(x, y, z));
            // The land itself never breaks here
            if (lasts == null) return false;
            cracked.add(Place.pack(x, y, z));
            if (power < lasts) return false;
            walls.remove(Place.pack(x, y, z));
            return true;
        }

        void blast(double x, double y, double z, double reach, double power) {
            this.power = power;
            BlastWave.spread((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), x, y, z, reach, this);
        }

        boolean cracked(int x, int y, int z) {
            return cracked.contains(Place.pack(x, y, z));
        }
    }

    @Test
    void aClosedHouseIsSealed() {
        Room room = new Room(new Plain().house(3, 4, 10), 0, 1, 0, 3000);
        assertTrue(room.closed());
        assertTrue(room.sealed());
        assertTrue(room.way().isEmpty());
        assertTrue(room.holds(2, 3, -2));
        assertFalse(room.holds(4, 1, 0));
    }

    @Test
    void throughAHoleThereIsAWayIn() {
        Plain plain = new Plain().house(3, 4, 10);
        plain.walls.remove(Place.pack(3, 2, 1));
        Room room = new Room(plain, 0, 1, 0, 3000);
        assertFalse(room.closed());
        assertFalse(room.sealed());
        assertEquals(new Room.Cell(0, 1, 0), room.way().getLast(), "it ends where the player is");
        Room.Cell first = room.way().getFirst();
        assertTrue(plain.open(first.x(), first.y(), first.z()), "and begins under the sky");
        assertTrue(room.way().contains(new Room.Cell(3, 2, 1)), "and goes through the hole");
        for (int i = 1; i < room.way().size(); i++) {
            Room.Cell one = room.way().get(i - 1), next = room.way().get(i);
            assertEquals(1, Math.abs(one.x() - next.x()) + Math.abs(one.y() - next.y()) + Math.abs(one.z() - next.z()));
        }
    }

    @Test
    void outsideTheSkyIsRightThere() {
        Room room = new Room(new Plain(), 5, 1, 5, 3000);
        assertFalse(room.closed());
        assertEquals(1, room.way().size());
    }

    @Test
    void aCaveIsClosedButNobodyHasBuiltItAndAHugeOneIsNot() {
        Room.Cells cave = new Room.Cells() {
            @Override
            public boolean free(int x, int y, int z) {
                return Math.abs(x) < 5 && Math.abs(y) < 5 && Math.abs(z) < 5;
            }

            @Override
            public boolean open(int x, int y, int z) {
                return false;
            }

            @Override
            public boolean built(int x, int y, int z) {
                return false;
            }
        };
        Room room = new Room(cave, 0, 0, 0, 3000);
        assertTrue(room.closed());
        assertFalse(room.sealed());
        assertFalse(new Room(cave, 0, 0, 0, 100).closed(), "nobody knows where it ends");
    }

    @Test
    void whatAWallKeepsOffIsNotTouched() {
        Plain plain = new Plain().house(3, 4, 75);
        // A pillar of something soft right behind the wall
        for (int y = 1; y < 4; y++) plain.walls.put(Place.pack(2, y, 0), 1.0);
        plain.blast(4.3, 1.5, 0.5, 4, 40);
        assertTrue(plain.cracked(3, 1, 0), "the wall takes it");
        assertFalse(plain.cracked(2, 1, 0), "what is behind it does not");
        assertFalse(plain.cracked(1, 0, 0), "nor the floor inside");
        assertTrue(new Room(plain, 0, 1, 0, 3000).sealed());
    }

    @Test
    void whenTheWallBreaksItGoesOnInside() {
        Plain plain = new Plain().house(3, 4, 30);
        for (int y = 1; y < 4; y++) plain.walls.put(Place.pack(2, y, 0), 1.0);
        plain.blast(4.3, 1.5, 0.5, 4, 40);
        assertFalse(plain.built(3, 1, 0));
        assertFalse(plain.built(2, 1, 0));
        assertFalse(new Room(plain, 0, 1, 0, 3000).closed());
    }

    @Test
    void fromUnderTheFloorNothingComesUpWhileItHolds() {
        Plain plain = new Plain().house(3, 4, 75);
        plain.walls.put(Place.pack(0, 1, 0), 1.0);
        plain.blast(0.5, 0.5, 0.5, 3, 40);
        assertTrue(plain.cracked(0, 0, 0));
        assertFalse(plain.cracked(0, 1, 0));
        plain.blast(0.5, 0.5, 0.5, 3, 80);
        assertTrue(plain.cracked(0, 1, 0));
    }

    @Test
    void aBlastStaysWithinItsReachWhereverItIs() {
        for (double reach : new double[]{0.5, 1, 1.5, 1.7, 2, 2.5, 3.4, 8}) {
            for (double part : new double[]{0, 0.01, 0.5, 0.99}) {
                Plain plain = new Plain().house(12, 24, 1);
                plain.power = 10;
                // Also when it begins in the block next to its middle
                BlastWave.spread(11, 12, 0, 12 + part, 12.5, 0.5, reach, plain);
                for (long at : plain.cracked) {
                    double x = Place.x(at) + 0.5 - 12 - part, y = Place.y(at) - 12, z = Place.z(at);
                    assertTrue(Math.sqrt(x * x + y * y + z * z) <= reach + 1e-9);
                }
            }
        }
    }
}
