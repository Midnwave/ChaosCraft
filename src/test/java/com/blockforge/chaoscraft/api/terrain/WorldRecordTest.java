package com.blockforge.chaoscraft.api.terrain;

import com.blockforge.chaoscraft.api.terrain.WorldRecord.Change;
import com.blockforge.chaoscraft.api.terrain.WorldRecord.Changes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** What a mode changed in the world, also after a crash. */
class WorldRecordTest {
    private static final List<String> BLOCKS = List.of("air", "grass_block", "dirt", "water[level=0]", "lava[level=0]");

    @TempDir
    Path folder;

    private final List<Changes> open = new ArrayList<>();
    /** Is there no room left on the disk? */
    private boolean full;

    private WorldRecord begin() throws IOException {
        WorldRecord record = new WorldRecord(file(), "ChaosCraft", BLOCKS::get) {
            @Override
            protected void write(ByteBuffer bytes, long at) throws IOException {
                if (!full) {
                    super.write(bytes, at);
                    return;
                }
                super.write(bytes.limit(bytes.limit() / 2), at);
                throw new IOException("no space left");
            }
        };
        open.add(record.changes());
        return record;
    }

    private Path file() {
        return folder.resolve("deep/record.bin");
    }

    private WorldRecord.Left read(List<String> blocks) throws IOException {
        WorldRecord.Left left = WorldRecord.read(file(), blocks::indexOf);
        open.add(left.changes());
        return left;
    }

    /** All that changed, by place. */
    private static List<Change> list(Changes changes) throws IOException {
        List<Change> all = new ArrayList<>();
        for (var chunk : changes.chunks()) all.addAll(changes.read(chunk).changes());
        all.sort(Comparator.comparingLong(Change::place));
        return all;
    }

    @AfterEach
    void letGo() throws IOException {
        for (Changes changes : open) changes.close();
    }

    @Test
    void whatABlockWasAtFirstIsKept() throws IOException {
        WorldRecord record = begin();
        record.changed(7, 1, 2);
        record.changed(7, 2, 0);
        record.changed(8, 3, 0);
        record.flush();
        record.close();

        for (var changes : List.of(record.changes(), read(BLOCKS).changes())) {
            var all = list(changes);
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
        var left = read(later);
        assertEquals("ChaosCraft", left.world());
        var only = list(left.changes());
        assertEquals(1, left.changes().size());
        assertEquals(1, only.size(), "what it was does not exist any more");
        assertEquals(3, only.getFirst().before());
        assertEquals(0, only.getFirst().after());
    }

    @Test
    void aFileThatBreaksOffGivesWhatIsThere() throws IOException {
        WorldRecord record = begin();
        for (int place = 0; place < 100; place++) record.changed(place, 1, 0);
        record.close();
        record.changes().close();
        byte[] whole = Files.readAllBytes(file());
        for (int cut = 1; cut < 30; cut++) {
            Files.write(file(), Arrays.copyOf(whole, whole.length - cut));
            var changes = read(BLOCKS).changes();
            int size = changes.size();
            assertEquals(size, list(changes).size());
            changes.close();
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
        List<Integer> before = list(record.changes()).stream().map(Change::before).toList();
        assertEquals(List.of(3, 0, 1, 1), before);
    }

    /** The land has a hole, somebody builds in there, and that is torn down as well: it is what they have built that comes back. */
    @Test
    void whatWasBuiltForGoodCountsFromThenOn() throws IOException {
        WorldRecord record = begin();
        record.changed(1, 1, 0);
        record.changed(2, 1, 0);
        record.flush();
        record.anew(1, 2, 0);
        record.anew(3, 2, 0);
        for (boolean written : new boolean[]{false, true}) {
            if (written) record.flush();
            assertEquals(List.of(2, 1, 2), list(record.changes()).stream().map(Change::before).toList(), "written: " + written);
        }
        // Only the last time counts, and what happens to it after that changes nothing
        record.anew(2, 3, 0);
        record.anew(2, 2, 4);
        record.changed(2, 4, 0);
        record.close();
        for (Changes changes : List.of(record.changes(), read(BLOCKS).changes())) {
            List<Change> all = list(changes);
            assertEquals(List.of(2, 2, 2), all.stream().map(Change::before).toList());
            assertEquals(List.of(0, 0, 0), all.stream().map(Change::after).toList());
            assertEquals(3, changes.size());
        }
        // A server that does not know dirt any more puts back what was there before that: grass, and water, which is number 2 there
        assertEquals(List.of(1, 2), list(read(List.of("air", "grass_block", "water[level=0]", "lava[level=0]")).changes()).stream().map(Change::before).toList());
    }

    @Test
    void afterACrashEverythingItMadeOfAPlaceIsKnown() throws IOException {
        WorldRecord record = begin();
        record.changed(7, 0, 4);
        record.changed(7, 4, 2);
        record.changed(7, 2, 0);
        record.close();
        var changes = read(BLOCKS).changes();
        var table = changes.read(changes.chunks().iterator().next());
        var change = table.changes().getFirst();
        assertEquals(0, change.before());
        for (int made : new int[]{4, 2, 0}) assertTrue(table.was(change, made), BLOCKS.get(made));
        assertFalse(table.was(change, 1), "grass there was put down by somebody");
    }

    /** Every place is found again where it was, also on the other side of zero and deep under the ground. */
    @Test
    void placesAreKeptByChunk() throws IOException {
        WorldRecord record = begin();
        long[] places = new long[5000];
        Random random = new Random(4);
        for (int i = 0; i < places.length; i++) {
            places[i] = Place.pack(random.nextInt(-40, 40), random.nextInt(-64, 320), random.nextInt(-40, 40));
            record.changed(places[i], 1 + i % 3, 0);
        }
        long[] different = Arrays.stream(places).distinct().sorted().toArray();
        assertEquals(different.length, record.size());
        assertArrayEquals(different, list(record.changes()).stream().mapToLong(Change::place).toArray());
        for (long place : places) assertTrue(record.has(place));
        assertFalse(record.has(Place.pack(200, 64, 0)));
        for (var chunk : record.changes().chunks()) {
            for (var change : record.changes().read(chunk).changes()) {
                assertEquals(chunk.x, Place.x(change.place()) >> 4);
                assertEquals(chunk.z, Place.z(change.place()) >> 4);
            }
        }
    }

    /** A long round, tick by tick: what comes back from the disk is what a list in memory would have said. */
    @Test
    void theDiskKnowsWhatWasThereAfterALongRound() throws IOException {
        WorldRecord record = begin();
        Random random = new Random(9);
        Map<Long, int[]> wanted = new HashMap<>();
        for (int tick = 0; tick < 2000; tick++) {
            for (int i = random.nextInt(60); i > 0; i--) {
                long place = Place.pack(random.nextInt(-24, 24), random.nextInt(40, 60), random.nextInt(-24, 24));
                int[] known = wanted.get(place);
                int before = known == null ? random.nextInt(BLOCKS.size()) : known[1], after = random.nextInt(BLOCKS.size());
                wanted.put(place, new int[]{known == null ? before : known[0], after});
                record.changed(place, before, after);
            }
            record.flush();
        }
        record.close();
        assertEquals(wanted.size(), record.size());
        for (Changes changes : List.of(record.changes(), read(BLOCKS).changes())) {
            assertEquals(wanted.size(), changes.size());
            List<Change> all = list(changes);
            assertEquals(wanted.size(), all.size());
            for (Change change : all) {
                assertArrayEquals(wanted.get(change.place()), new int[]{change.before(), change.after()});
            }
        }
    }

    /** What could not be written is not lost, and half of it on the disk does no harm. */
    @Test
    void aFullDiskLosesNothing() throws IOException {
        WorldRecord record = begin();
        record.changed(1, 1, 0);
        record.flush();
        full = true;
        record.changed(2, 2, 0);
        record.changed(Place.pack(100, 60, 100), 3, 0);
        assertThrows(IOException.class, record::flush);
        record.changed(3, 4, 0);
        assertThrows(IOException.class, record::flush);
        assertEquals(List.of(1, 2, 4, 3), list(record.changes()).stream().map(Change::before).toList());
        full = false;
        record.flush();
        assertEquals(List.of(1, 2, 4, 3), list(read(BLOCKS).changes()).stream().map(Change::before).toList());

        full = true;
        record.changed(4, 3, 0);
        record.close();
        assertEquals(List.of(1, 2, 4, 3, 3), list(record.changes()).stream().map(Change::before).toList());
    }

    /** The file is there until all is put back, and only then it is erased. */
    @Test
    void theFileGoesWhenAllIsPutBack() throws IOException {
        WorldRecord record = begin();
        record.changed(1, 1, 0);
        record.close();
        record.changed(2, 1, 0);
        record.flush();
        assertEquals(1, record.size(), "the round is over");
        assertEquals(1, list(record.changes()).size());
        assertTrue(Files.exists(file()));
        record.changes().delete();
        assertFalse(Files.exists(file()));
    }
}
