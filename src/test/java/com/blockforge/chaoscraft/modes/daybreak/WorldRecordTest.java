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
            var all = List.copyOf(changes);
            assertEquals(2, all.size());
            assertEquals(7, all.get(0).place);
            assertEquals(1, all.get(0).before);
            assertEquals(0, all.get(0).after);
            assertEquals(3, all.get(1).before);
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
        var only = List.copyOf(left.changes());
        assertEquals(1, only.size(), "what it was does not exist any more");
        assertEquals(3, only.getFirst().before);
        assertEquals(0, only.getFirst().after);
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
