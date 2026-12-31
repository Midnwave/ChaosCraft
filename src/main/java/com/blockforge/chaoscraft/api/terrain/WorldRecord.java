package com.blockforge.chaoscraft.api.terrain;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongArrayList;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

/**
 * Every block a mode changed, and what it was before. It is written to disk as it happens, so that a
 * crash in the middle of a round does not leave the land burned.
 *
 * <p>A dried up sea is millions of blocks, so what they were is only in the file. In memory is no more than
 * which blocks they are, one bit for each, and where in the file those of each chunk can be found.
 *
 * <p>Blocks are numbers here (the server's block state ids). The file says in words what each number
 * means. It uses no server types, so it can be tested on its own.
 */
public class WorldRecord {
    private static final int VERSION = 1;
    /** What there is in the file. After the last one nothing counts any more that was noted about the same block before. */
    private static final int WORD = 1, CHANGE = 2, ANEW = 3;
    /** A change in the file: its kind, the place, what was there and what is there now. */
    private static final int CHANGE_BYTES = 1 + 8 + 4 + 4;
    /** The same for what is not in the file yet, as no block has a number as high as that. */
    private static final long IS_ANEW = Long.MIN_VALUE;
    /** Parts of the file this near to each other are read in one go, but not more than so much at once. */
    private static final int GAP = 4096, AT_ONCE = 1 << 20;
    /** The number of air, on every server. */
    private static final int AIR = 0;

    /** One block: what it was, and what the mode last made of it. */
    public record Change(long place, int before, int after) {}

    private static int spot(long place) {
        return (Place.y(place) & 0xFFF) << 8 | (Place.z(place) & 15) << 4 | Place.x(place) & 15;
    }

    private static long both(int before, int after) {
        return (long) before << 32 | after & 0xFFFFFFFFL;
    }

    /** A chunk where something changed: which blocks, and where in the file it says what they were. */
    public static final class Chunk {
        public final int x, z;
        /** A bit for each block that changed, 64 of them side by side. */
        private final Int2LongOpenHashMap touched = new Int2LongOpenHashMap();
        private int size;
        /** Where each part of the file with changes of this chunk begins, and how many are in it. */
        private final LongArrayList from = new LongArrayList();
        private final IntArrayList many = new IntArrayList();
        /** What is not in the file yet, two numbers for each change; null when there is nothing. */
        private LongArrayList waiting;

        private Chunk(int x, int z) {
            this.x = x;
            this.z = z;
        }

        private boolean has(long place) {
            int spot = spot(place);
            return (touched.get(spot >> 6) >> (spot & 63) & 1) != 0;
        }

        /** @return whether it is the first change there */
        private boolean touch(long place) {
            if (has(place)) return false;
            int spot = spot(place);
            touched.put(spot >> 6, touched.get(spot >> 6) | 1L << (spot & 63));
            size++;
            return true;
        }

        private long end(int part) {
            return from.getLong(part) + (long) many.getInt(part) * CHANGE_BYTES;
        }

        private void isAt(long at, int count) {
            int last = from.size() - 1;
            if (last >= 0 && end(last) == at) {
                many.set(last, many.getInt(last) + count);
            } else {
                from.add(at);
                many.add(count);
            }
        }

        /** How many blocks changed. */
        public int size() {
            return size;
        }
    }

    /** What the file says about one chunk. */
    public static final class Table {
        private static final long NOTHING = -1;

        private final int x, z;
        /** By place in the chunk: what it was in the upper half, what it is now in the lower. */
        private final Int2LongOpenHashMap blocks;
        /** What some of them have been in between. */
        private Int2ObjectOpenHashMap<IntOpenHashSet> between;

        private Table(Chunk chunk) {
            x = chunk.x;
            z = chunk.z;
            blocks = new Int2LongOpenHashMap(chunk.size);
            blocks.defaultReturnValue(NOTHING);
        }

        /** The first change of a place only counts when it is known what was there. @param anew it is as if this were the first one */
        private void note(long place, int before, int after, boolean anew) {
            int spot = spot(place);
            long known = blocks.get(spot);
            if (known == NOTHING && before < 0) return;
            blocks.put(spot, both(known == NOTHING || anew && before >= 0 ? before : (int) (known >> 32), after));
            if (known == NOTHING || (int) known == after) return;
            if (between == null) between = new Int2ObjectOpenHashMap<>();
            between.computeIfAbsent(spot, s -> new IntOpenHashSet(4)).add((int) known);
        }

        public List<Change> changes() {
            List<Change> all = new ArrayList<>(blocks.size());
            for (Int2LongMap.Entry entry : blocks.int2LongEntrySet()) {
                int spot = entry.getIntKey();
                all.add(new Change(Place.pack((x << 4) + (spot & 15), spot >> 8, (z << 4) + (spot >> 4 & 15)),
                        (int) (entry.getLongValue() >> 32), (int) entry.getLongValue()));
            }
            return all;
        }

        /** Did the mode make this of a place at some time in the round? */
        public boolean was(Change change, int state) {
            if (change.after == state) return true;
            IntOpenHashSet others = between == null ? null : between.get(spot(change.place));
            return others != null && others.contains(state);
        }
    }

    /** Everything that changed, by chunk. */
    public static final class Changes {
        private final Map<Long, Chunk> chunks = new LinkedHashMap<>();
        private final Path path;
        private final FileChannel file;
        /** What the numbers in the file are on this server, or null when they are the same. */
        private final Int2IntOpenHashMap states;
        private Chunk last;
        private int size;

        private Changes(Path path, FileChannel file, Int2IntOpenHashMap states) {
            this.path = path;
            this.file = file;
            this.states = states;
        }

        private Chunk chunk(long place, boolean make) {
            int x = Place.x(place) >> 4, z = Place.z(place) >> 4;
            if (last != null && last.x == x && last.z == z) return last;
            long key = (long) x << 32 | z & 0xFFFFFFFFL;
            Chunk chunk = chunks.get(key);
            if (chunk == null) {
                if (!make) return null;
                chunks.put(key, chunk = new Chunk(x, z));
            }
            return last = chunk;
        }

        private Chunk touch(long place) {
            Chunk chunk = chunk(place, true);
            if (chunk.touch(place)) size++;
            return chunk;
        }

        public boolean has(long place) {
            Chunk chunk = chunk(place, false);
            return chunk != null && chunk.has(place);
        }

        public int size() {
            return size;
        }

        public Collection<Chunk> chunks() {
            return chunks.values();
        }

        private int known(int state) {
            return states == null ? state : states.get(state);
        }

        /** Looks up in the file what a chunk was. Any thread may do that once nothing is written down any more. */
        public Table read(Chunk chunk) throws IOException {
            Table table = new Table(chunk);
            int parts = chunk.from.size();
            for (int part = 0; part < parts; ) {
                long from = chunk.from.getLong(part);
                int next = part + 1;
                while (next < parts && chunk.from.getLong(next) - chunk.end(next - 1) <= GAP && chunk.end(next) - from <= AT_ONCE) next++;
                ByteBuffer bytes = ByteBuffer.allocate((int) (chunk.end(next - 1) - from));
                while (bytes.hasRemaining()) {
                    if (file.read(bytes, from + bytes.position()) < 0) throw new EOFException("the file is shorter than it was");
                }
                for (; part < next; part++) {
                    bytes.position((int) (chunk.from.getLong(part) - from));
                    for (int left = chunk.many.getInt(part); left > 0; left--) {
                        int kind = bytes.get();
                        if (kind != CHANGE && kind != ANEW) throw new IOException("the file is damaged");
                        table.note(bytes.getLong(), known(bytes.getInt()), known(bytes.getInt()), kind == ANEW);
                    }
                }
            }
            if (chunk.waiting != null) {
                for (int i = 0; i < chunk.waiting.size(); i += 2) {
                    long noted = chunk.waiting.getLong(i + 1), both = noted & ~IS_ANEW;
                    table.note(chunk.waiting.getLong(i), (int) (both >> 32), (int) both, noted < 0);
                }
            }
            return table;
        }

        /** Lets go of the file, which stays. */
        public void close() throws IOException {
            file.close();
        }

        /** All of it is put back, so nobody needs the file any more. */
        public void delete() throws IOException {
            close();
            Files.deleteIfExists(path);
        }
    }

    private final Changes changes;
    private final IntFunction<String> names;
    private final IntOpenHashSet named = new IntOpenHashSet();
    /** Words that go into the file before the next changes. */
    private final ByteArrayOutputStream words = new ByteArrayOutputStream();
    private final DataOutputStream speller = new DataOutputStream(words);
    /** The chunks with something that is not in the file yet. */
    private final List<Chunk> waiting = new ArrayList<>();
    /** How much of the file is good. What a write that failed has left behind that is written over. */
    private long end;
    private boolean closed;

    /** Begins a new record, in place of what is in the file. */
    public WorldRecord(Path file, String world, IntFunction<String> names) throws IOException {
        this.names = names;
        Files.createDirectories(file.toAbsolutePath().getParent());
        changes = new Changes(file, FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.READ, StandardOpenOption.WRITE), null);
        try {
            speller.writeInt(VERSION);
            speller.writeUTF(world);
            flush();
        } catch (IOException e) {
            changes.close();
            throw e;
        }
    }

    /** Notes that a block became another one. What it was at first is kept however often it changes. */
    public void changed(long place, int before, int after) {
        note(place, before, after, 0);
    }

    /** Notes a change of something that is there for good by now, like a wall that a player has built where there was a hole. That is what comes back, and not what was there before the hole. */
    public void anew(long place, int before, int after) {
        note(place, before, after, IS_ANEW);
    }

    private void note(long place, int before, int after, long kind) {
        if (closed) return;
        name(before);
        name(after);
        Chunk chunk = changes.touch(place);
        if (chunk.waiting == null) {
            chunk.waiting = new LongArrayList();
            waiting.add(chunk);
        }
        chunk.waiting.add(place);
        chunk.waiting.add(both(before, after) | kind);
    }

    /**
     * Notes a change of a block that a player may have put there in this round. Their block is theirs to
     * lose, but what it stood in place of comes back. The block itself can be long gone, like a torch
     * whose wall was taken away.
     *
     * @param under what was there before their block, or null when it is not one of theirs
     */
    public void changed(long place, Integer under, int before, int after) {
        if (under == null || has(place)) changed(place, before, after);
        else if (under != AIR || after != AIR) changed(place, under, after);
    }

    private void name(int state) {
        if (!named.add(state)) return;
        try {
            speller.writeByte(WORD);
            speller.writeInt(state);
            speller.writeUTF(names.apply(state));
        } catch (IOException e) {
            // It only goes to memory here
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Writes what was noted to the file, the changes of each chunk side by side. Once a tick, so the file is
     * never behind the world. When it fails nothing is lost: it stays in memory, and the next time tries again.
     */
    public void flush() throws IOException {
        if (waiting.isEmpty() && words.size() == 0) return;
        int many = 0;
        for (Chunk chunk : waiting) many += chunk.waiting.size() / 2;
        ByteBuffer bytes = ByteBuffer.allocate(words.size() + many * CHANGE_BYTES);
        bytes.put(words.toByteArray());
        for (Chunk chunk : waiting) {
            for (int i = 0; i < chunk.waiting.size(); i += 2) {
                long noted = chunk.waiting.getLong(i + 1);
                bytes.put((byte) (noted < 0 ? ANEW : CHANGE)).putLong(chunk.waiting.getLong(i)).putLong(noted & ~IS_ANEW);
            }
        }
        write(bytes.flip(), end);

        long at = end + words.size();
        for (Chunk chunk : waiting) {
            int count = chunk.waiting.size() / 2;
            chunk.isAt(at, count);
            chunk.waiting = null;
            at += (long) count * CHANGE_BYTES;
        }
        end = at;
        waiting.clear();
        words.reset();
    }

    /** Puts all of this into the file at that place. */
    protected void write(ByteBuffer bytes, long at) throws IOException {
        while (bytes.hasRemaining()) at += changes.file.write(bytes, at);
    }

    /** How many bytes are free on the disk with the file. One that does not say counts as empty. */
    public long room() {
        long free = changes.path.toFile().getUsableSpace();
        return free > 0 ? free : Long.MAX_VALUE;
    }

    public boolean has(long place) {
        return changes.has(place);
    }

    public Changes changes() {
        return changes;
    }

    public int size() {
        return changes.size();
    }

    /** No more changes are noted. The file stays, to put them back from: see {@link Changes#delete}. */
    public void close() {
        if (closed) return;
        closed = true;
        try {
            flush();
        } catch (IOException e) {
            // Then the last of it is read from memory
        }
    }

    /** What a round that never ended left behind. */
    public record Left(String world, Changes changes) {}

    /**
     * Finds out what is in a file. One that breaks off in the middle, as after a crash, gives everything up to there.
     *
     * @param states finds a block's number from its words, -1 when there is no such block any more
     */
    public static Left read(Path file, ToIntFunction<String> states) throws IOException {
        Int2IntOpenHashMap now = new Int2IntOpenHashMap();
        now.defaultReturnValue(-1);
        FileChannel channel = FileChannel.open(file, StandardOpenOption.READ);
        try {
            Changes changes = new Changes(file, channel, now);
            Counting count = new Counting(new BufferedInputStream(Channels.newInputStream(channel), 1 << 16));
            DataInputStream in = new DataInputStream(count);
            int version = in.readInt();
            if (version != VERSION) throw new IOException("unknown version " + version);
            String world = in.readUTF();
            try {
                for (int kind; (kind = in.read()) >= 0; ) {
                    if (kind == WORD) {
                        int number = in.readInt();
                        now.put(number, states.applyAsInt(in.readUTF()));
                    } else if (kind == CHANGE || kind == ANEW) {
                        long at = count.at - 1, place = in.readLong();
                        int before = now.get(in.readInt());
                        in.readInt();
                        // One that is not known any more cannot be put back, see Table.note
                        Chunk chunk = before < 0 ? changes.chunk(place, true) : changes.touch(place);
                        chunk.isAt(at, 1);
                    } else {
                        throw new IOException("the file is damaged");
                    }
                }
            } catch (EOFException e) {
                // The server stopped while writing this one
            }
            return new Left(world, changes);
        } catch (IOException | RuntimeException e) {
            channel.close();
            throw e;
        }
    }

    /** Knows how far it has read. */
    private static final class Counting extends FilterInputStream {
        private long at;

        private Counting(InputStream in) {
            super(in);
        }

        @Override
        public int read() throws IOException {
            int one = in.read();
            if (one >= 0) at++;
            return one;
        }

        @Override
        public int read(byte[] into, int offset, int length) throws IOException {
            int many = in.read(into, offset, length);
            if (many > 0) at += many;
            return many;
        }
    }
}
