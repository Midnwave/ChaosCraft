package com.blockforge.chaoscraft.modes.doom;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Which blocks the lava rise turned into lava, so that clearing up removes only
 * those. One bit per block, grouped by chunk section, in the order the sections
 * were first filled. It uses no server types, so it can be tested on its own.
 */
final class LavaLedger {

    private static final int WORDS = 4096 / 64;
    private static final int FILE_VERSION = 1;

    /** The recorded blocks of one chunk section. */
    static final class Section {
        final int chunkX, sectionY, chunkZ;
        private final long[] bits = new long[WORDS];
        private int count;

        private Section(int chunkX, int sectionY, int chunkZ) {
            this.chunkX = chunkX;
            this.sectionY = sectionY;
            this.chunkZ = chunkZ;
        }

        int count() {
            return count;
        }

        private void merge(int word, long more) {
            count += Long.bitCount(more & ~bits[word]);
            bits[word] |= more;
        }
    }

    private final LinkedHashMap<Long, Section> sections = new LinkedHashMap<>();
    // Blocks are recorded a row at a time, so the section rarely changes
    private Section last;

    void add(int x, int y, int z) {
        int index = (y & 15) << 8 | (z & 15) << 4 | (x & 15);
        section(x >> 4, y >> 4, z >> 4).merge(index >> 6, 1L << index);
    }

    boolean isEmpty() {
        return sections.isEmpty();
    }

    long size() {
        long total = 0;
        for (Section section : sections.values()) total += section.count;
        return total;
    }

    /** The section recorded first, or null when nothing is left. */
    Section first() {
        return sections.isEmpty() ? null : sections.values().iterator().next();
    }

    /**
     * Takes one block out of a section, lowest first, and drops the section once
     * it is empty. Returns its position as {@code y << 8 | z << 4 | x} within the
     * section.
     */
    int take(Section section) {
        int word = 0;
        while (section.bits[word] == 0) word++;
        int bit = Long.numberOfTrailingZeros(section.bits[word]);
        section.bits[word] &= ~(1L << bit);
        if (--section.count == 0) drop(section);
        return word << 6 | bit;
    }

    void drop(Section section) {
        sections.remove(key(section.chunkX, section.sectionY, section.chunkZ));
        if (last == section) last = null;
    }

    /** Writes every block of several ledgers. Reading it back gives them as one. */
    static void write(DataOutput out, String world, Collection<LavaLedger> ledgers) throws IOException {
        int total = 0;
        for (LavaLedger ledger : ledgers) total += ledger.sections.size();
        out.writeInt(FILE_VERSION);
        out.writeUTF(world);
        out.writeInt(total);
        for (LavaLedger ledger : ledgers) {
            for (Section section : ledger.sections.values()) {
                out.writeInt(section.chunkX);
                out.writeInt(section.sectionY);
                out.writeInt(section.chunkZ);
                for (long word : section.bits) out.writeLong(word);
            }
        }
    }

    /** What {@link #write} stored: the world's name and its blocks. */
    static Map.Entry<String, LavaLedger> read(DataInput in) throws IOException {
        int version = in.readInt();
        if (version != FILE_VERSION) throw new IOException("unknown lava record version " + version);
        String world = in.readUTF();
        LavaLedger ledger = new LavaLedger();
        for (int left = in.readInt(); left > 0; left--) {
            Section section = ledger.section(in.readInt(), in.readInt(), in.readInt());
            for (int word = 0; word < WORDS; word++) section.merge(word, in.readLong());
            if (section.count == 0) ledger.drop(section);
        }
        return Map.entry(world, ledger);
    }

    private Section section(int chunkX, int sectionY, int chunkZ) {
        Section section = last;
        if (section == null || section.chunkX != chunkX
                || section.sectionY != sectionY || section.chunkZ != chunkZ) {
            section = sections.computeIfAbsent(key(chunkX, sectionY, chunkZ),
                    k -> new Section(chunkX, sectionY, chunkZ));
            last = section;
        }
        return section;
    }

    // 22 bits for each chunk coordinate and 20 for the section height
    private static long key(int chunkX, int sectionY, int chunkZ) {
        return (chunkX & 0x3FFFFFL) << 42 | (chunkZ & 0x3FFFFFL) << 20 | (sectionY & 0xFFFFFL);
    }
}
