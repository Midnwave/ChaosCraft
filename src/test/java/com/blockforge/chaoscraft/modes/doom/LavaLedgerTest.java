package com.blockforge.chaoscraft.modes.doom;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LavaLedgerTest {

    /** Cleanup must get back exactly the blocks that were recorded, no others. */
    @Test
    void givesBackExactlyWhatWasAdded() {
        LavaLedger ledger = new LavaLedger();
        Set<String> added = fill(ledger, new Random(1), 5000);
        assertEquals(added.size(), ledger.size());
        assertEquals(added, drain(ledger));
        assertTrue(ledger.isEmpty());
        assertNull(ledger.first());
    }

    @Test
    void survivesBeingSavedAndReadBack() throws IOException {
        LavaLedger first = new LavaLedger();
        LavaLedger second = new LavaLedger();
        Set<String> added = fill(first, new Random(2), 3000);
        added.addAll(fill(second, new Random(3), 3000));
        // The same block in both counts once
        first.add(1, 2, 3);
        second.add(1, 2, 3);
        added.add("1,2,3");

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LavaLedger.write(new DataOutputStream(bytes), "world_doom", List.of(first, second));
        Map.Entry<String, LavaLedger> read =
                LavaLedger.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));

        assertEquals("world_doom", read.getKey());
        assertEquals(added.size(), read.getValue().size());
        assertEquals(added, drain(read.getValue()));
    }

    private static Set<String> fill(LavaLedger ledger, Random random, int count) {
        Set<String> added = new HashSet<>();
        for (int i = 0; i < count; i++) {
            int x = random.nextInt(100) - 50;
            int y = random.nextInt(90) - 64;
            int z = random.nextInt(100) - 50;
            ledger.add(x, y, z);
            added.add(x + "," + y + "," + z);
        }
        return added;
    }

    private static Set<String> drain(LavaLedger ledger) {
        Set<String> taken = new HashSet<>();
        while (!ledger.isEmpty()) {
            LavaLedger.Section section = ledger.first();
            int at = ledger.take(section);
            int x = section.chunkX << 4 | at & 15;
            int y = section.sectionY << 4 | at >> 8;
            int z = section.chunkZ << 4 | at >> 4 & 15;
            assertTrue(taken.add(x + "," + y + "," + z), "given twice");
        }
        return taken;
    }
}
