package com.blockforge.chaoscraft.modes.daybreak;

import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

/**
 * Every block Daybreak changed, and what it was before. It is written to disk as it happens, so that a
 * crash in the middle of a round does not leave the land burned.
 *
 * <p>Blocks are numbers here (the server's block state ids). The file says in words what each number
 * means. It uses no server types, so it can be tested on its own.
 *
 * <p>A dried up sea is millions of blocks, so they are kept as plain numbers in one table per chunk.
 */
final class WorldRecord {
    private static final int VERSION = 1;
    private static final int WORD = 1, CHANGE = 2;
    /** The number of air, on every server. */
    private static final int AIR = 0;

    /** One block: what it was, and what the mode last made of it. */
    record Change(long place, int before, int after) {}

    /** What changed in one chunk. */
    static final class Chunk {
        private static final long NOTHING = -1;

        final int x, z;
        /** By place in the chunk: what it was in the upper half, what it is now in the lower. */
        private final Int2LongOpenHashMap blocks = new Int2LongOpenHashMap();
        /** What some of them have been in between, only known when it was read from a file. */
        private Int2ObjectOpenHashMap<IntOpenHashSet> between;

        private Chunk(int x, int z) {
            this.x = x;
            this.z = z;
            blocks.defaultReturnValue(NOTHING);
        }

        private static int spot(long place) {
            return (HeatMap.unpackY(place) & 0xFFF) << 8 | (HeatMap.unpackZ(place) & 15) << 4 | HeatMap.unpackX(place) & 15;
        }

        private static long both(int before, int after) {
            return (long) before << 32 | after & 0xFFFFFFFFL;
        }

        /** @return whether it is the first change there */
        private boolean note(int spot, int before, int after) {
            long known = blocks.get(spot);
            blocks.put(spot, both(known == NOTHING ? before : (int) (known >> 32), after));
            return known == NOTHING;
        }

        int size() {
            return blocks.size();
        }

        List<Change> changes() {
            List<Change> all = new ArrayList<>(blocks.size());
            for (Int2LongMap.Entry entry : blocks.int2LongEntrySet()) {
                int spot = entry.getIntKey();
                all.add(new Change(HeatMap.pack((x << 4) + (spot & 15), spot >> 8, (z << 4) + (spot >> 4 & 15)),
                        (int) (entry.getLongValue() >> 32), (int) entry.getLongValue()));
            }
            return all;
        }

        /** Was a place this at some time in the round? Only for what was read from a file. */
        boolean was(Change change, int state) {
            if (change.after == state) return true;
            IntOpenHashSet others = between == null ? null : between.get(spot(change.place));
            return others != null && others.contains(state);
        }
    }

    /** Everything that changed, by chunk. */
    static final class Changes {
        private final Map<Long, Chunk> chunks = new LinkedHashMap<>();
        private Chunk last;
        private int size;

        private Chunk chunk(long place, boolean make) {
            int x = HeatMap.unpackX(place) >> 4, z = HeatMap.unpackZ(place) >> 4;
            if (last != null && last.x == x && last.z == z) return last;
            long key = (long) x << 32 | z & 0xFFFFFFFFL;
            Chunk chunk = chunks.get(key);
            if (chunk == null) {
                if (!make) return null;
                chunks.put(key, chunk = new Chunk(x, z));
            }
            return last = chunk;
        }

        private void note(long place, int before, int after) {
            if (chunk(place, true).note(Chunk.spot(place), before, after)) size++;
        }

        /** Notes a change from a file. The first time it only counts when it is known what was there. */
        private void read(long place, int before, int after) {
            Chunk chunk = chunk(place, true);
            int spot = Chunk.spot(place);
            long known = chunk.blocks.get(spot);
            if (known == Chunk.NOTHING && before < 0) return;
            note(place, before, after);
            if (known == Chunk.NOTHING || (int) known == after) return;
            if (chunk.between == null) chunk.between = new Int2ObjectOpenHashMap<>();
            chunk.between.computeIfAbsent(spot, s -> new IntOpenHashSet(4)).add((int) known);
        }

        boolean has(long place) {
            Chunk chunk = chunk(place, false);
            return chunk != null && chunk.blocks.containsKey(Chunk.spot(place));
        }

        int size() {
            return size;
        }

        Collection<Chunk> chunks() {
            return chunks.values();
        }

        /** All of them in one list, by place. There can be millions, so only where there are few. */
        List<Change> list() {
            return chunks.values().stream().flatMap(chunk -> chunk.changes().stream())
                    .sorted(Comparator.comparingLong(Change::place)).toList();
        }
    }

    private final Changes changes = new Changes();
    private final Path file;
    private final IntFunction<String> names;
    private final IntOpenHashSet named = new IntOpenHashSet();
    private DataOutputStream out;
    private boolean unsaved;

    /** Begins a new record, in place of what is in the file. */
    WorldRecord(Path file, String world, IntFunction<String> names) throws IOException {
        this.file = file;
        this.names = names;
        Files.createDirectories(file.toAbsolutePath().getParent());
        out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(file), 1 << 16));
        out.writeInt(VERSION);
        out.writeUTF(world);
        out.flush();
    }

    /** Notes that a block became another one. What it was at first is kept however often it changes. */
    void changed(long place, int before, int after) throws IOException {
        changes.note(place, before, after);
        if (out == null) return;
        name(before);
        name(after);
        out.writeByte(CHANGE);
        out.writeLong(place);
        out.writeInt(before);
        out.writeInt(after);
        unsaved = true;
    }

    /**
     * Notes a change of a block that a player may have put there in this round. Their block is theirs to
     * lose, but what it stood in place of comes back. The block itself can be long gone, like a torch
     * whose wall was taken away.
     *
     * @param under what was there before their block, or null when it is not one of theirs
     */
    void changed(long place, Integer under, int before, int after) throws IOException {
        if (under == null || has(place)) changed(place, before, after);
        else if (under != AIR || after != AIR) changed(place, under, after);
    }

    private void name(int state) throws IOException {
        if (!named.add(state)) return;
        out.writeByte(WORD);
        out.writeInt(state);
        out.writeUTF(names.apply(state));
    }

    /** Hands what was noted to the system. Once a tick, so the file is never behind the world. */
    void flush() throws IOException {
        if (!unsaved || out == null) return;
        unsaved = false;
        out.flush();
    }

    boolean has(long place) {
        return changes.has(place);
    }

    Changes changes() {
        return changes;
    }

    int size() {
        return changes.size();
    }

    /** No more changes go to the file; it stays for a restart until {@link #delete}. */
    void close() {
        try {
            if (out != null) out.close();
        } catch (IOException ignored) {
            // What was flushed before is there
        }
        out = null;
    }

    void delete() throws IOException {
        close();
        Files.deleteIfExists(file);
    }

    /** What a round that never ended left behind. */
    record Left(String world, Changes changes) {}

    /**
     * Reads a file back. One that breaks off in the middle, as after a crash, gives everything up to there.
     *
     * @param states finds a block's number from its words, -1 when there is no such block any more
     */
    static Left read(Path file, ToIntFunction<String> states) throws IOException {
        Changes changes = new Changes();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file), 1 << 16))) {
            int version = in.readInt();
            if (version != VERSION) throw new IOException("unknown version " + version);
            String world = in.readUTF();
            Map<Integer, Integer> now = new HashMap<>();
            try {
                for (int kind; (kind = in.read()) >= 0; ) {
                    if (kind == WORD) {
                        int number = in.readInt();
                        now.put(number, states.applyAsInt(in.readUTF()));
                    } else if (kind == CHANGE) {
                        long place = in.readLong();
                        int before = now.getOrDefault(in.readInt(), -1), after = now.getOrDefault(in.readInt(), -1);
                        changes.read(place, before, after);
                    } else {
                        throw new IOException("the file is damaged");
                    }
                }
            } catch (EOFException e) {
                // The server stopped while writing this one
            }
            return new Left(world, changes);
        }
    }
}
