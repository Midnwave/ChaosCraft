package com.blockforge.chaoscraft.modes.daybreak;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** What Daybreak changed in the world, also after a crash. */
class WorldRecordTest {
    private static final List<String> BLOCKS = List.of("air", "grass_block", "dirt", "water[level=0]", "lava[level=0]");

    @TempDir
    Path folder;

    private WorldRecord begin() throws IOException {
        return new WorldRecord(folder.resolve("deep/record.bin"), "ChaosCraft", BLOCKS::get);
    }

    @Test
    void whatABlockWasAtFirstIsKept() throws IOException {
        WorldRecord record = begin();
        record.changed(7, 1, 2);
        record.changed(7, 2, 0);
        record.changed(8, 3, 0);
        record.flush();
        record.close();

        for (var changes : List.of(record.changes(), WorldRecord.read(folder.resolve("deep/record.bin"), BLOCKS::indexOf).changes())) {
            var all = changes.list();
            assertEquals(2, all.size());
            assertEquals(7, all.get(0).place());
            assertEquals(1, all.get(0).before());
            assertEquals(0, all.get(0).after());
            assertEquals(3, all.get(1).before());
        }
    }

    @Test
    void theFileUsesWordsSoNumbersMayChange() throws IOException {
        WorldRecord record = begin();
        record.changed(1, 1, 4);
        record.changed(2, 3, 0);
        record.close();
        // Another version of the game: other numbers, and one block is gone
        List<String> later = List.of("lava[level=0]", "air", "new_block", "grass_block");
        var left = WorldRecord.read(folder.resolve("deep/record.bin"), later::indexOf);
        assertEquals("ChaosCraft", left.world());
        var only = left.changes().list();
        assertEquals(1, only.size(), "what it was does not exist any more");
        assertEquals(3, only.getFirst().before());
        assertEquals(0, only.getFirst().after());
    }

    @Test
    void aFileThatBreaksOffGivesWhatIsThere() throws IOException {
        WorldRecord record = begin();
        for (int place = 0; place < 100; place++) record.changed(place, 1, 0);
        record.close();
        Path file = folder.resolve("deep/record.bin");
        byte[] whole = Files.readAllBytes(file);
        for (int cut = 1; cut < 30; cut++) {
            Files.write(file, Arrays.copyOf(whole, whole.length - cut));
            int size = WorldRecord.read(file, BLOCKS::indexOf).changes().size();
            assertTrue(size == 99 || size == 98, cut + " bytes less gives " + size);
        }
    }

    @Test
    void whatAPlayersBlockStoodInPlaceOfComesBack() throws IOException {
        WorldRecord record = begin();
        // Built in the open: only their own block is lost
        record.changed(1, 0, 2, 0);
        assertFalse(record.has(1));
        // Built into a lake: the water has to come back
        record.changed(2, 3, 2, 0);
        // Their torch is long gone, and now there is lava in its place
        record.changed(3, 0, 0, 4);
        // The lava drains again
        record.changed(3, null, 4, 0);
        // Burned land that somebody built on, and that burned again
        record.changed(4, null, 1, 0);
        record.changed(4, 0, 2, 0);
        // Not a player's
        record.changed(5, null, 1, 2);
        List<Integer> before = record.changes().list().stream().map(WorldRecord.Change::before).toList();
        assertEquals(List.of(3, 0, 1, 1), before);
    }

    @Test
    void afterACrashEverythingItMadeOfAPlaceIsKnown() throws IOException {
        WorldRecord record = begin();
        record.changed(7, 0, 4);
        record.changed(7, 4, 2);
        record.changed(7, 2, 0);
        record.close();
        var chunk = WorldRecord.read(folder.resolve("deep/record.bin"), BLOCKS::indexOf).changes().chunks().iterator().next();
        var change = chunk.changes().getFirst();
        assertEquals(0, change.before());
        for (int made : new int[]{4, 2, 0}) assertTrue(chunk.was(change, made), BLOCKS.get(made));
        assertFalse(chunk.was(change, 1), "grass there was put down by somebody");
    }

    /** Every place is found again where it was, also on the other side of zero and deep under the ground. */
    @Test
    void placesAreKeptByChunk() throws IOException {
        WorldRecord record = begin();
        long[] places = new long[5000];
        java.util.Random random = new java.util.Random(4);
        for (int i = 0; i < places.length; i++) {
            places[i] = HeatMap.pack(random.nextInt(-40, 40), random.nextInt(-64, 320), random.nextInt(-40, 40));
            record.changed(places[i], 1 + i % 3, 0);
        }
        long[] different = Arrays.stream(places).distinct().sorted().toArray();
        assertEquals(different.length, record.size());
        assertArrayEquals(different, record.changes().list().stream().mapToLong(WorldRecord.Change::place).toArray());
        for (long place : places) assertTrue(record.has(place));
        assertFalse(record.has(HeatMap.pack(200, 64, 0)));
        for (var chunk : record.changes().chunks()) {
            for (var change : chunk.changes()) {
                assertEquals(chunk.x, HeatMap.unpackX(change.place()) >> 4);
                assertEquals(chunk.z, HeatMap.unpackZ(change.place()) >> 4);
            }
        }
    }

    @Test
    void afterDeletingThereIsNothing() throws IOException {
        WorldRecord record = begin();
        record.changed(1, 1, 0);
        record.delete();
        assertFalse(Files.exists(folder.resolve("deep/record.bin")));
        record.changed(2, 1, 0);
        record.flush();
        assertFalse(Files.exists(folder.resolve("deep/record.bin")));
    }
}
