package com.blockforge.chaoscraft.modes.daybreak;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

/**
 * Every block Daybreak changed, and what it was before. It is written to disk as it happens, so that a
 * crash in the middle of a round does not leave the land burned.
 *
 * <p>Blocks are numbers here (the server's block state ids). The file says in words what each number
 * means. It uses no server types, so it can be tested on its own.
 */
final class WorldRecord {
    private static final int VERSION = 1;
    private static final int WORD = 1, CHANGE = 2;
    /** The number of air, on every server. */
    private static final int AIR = 0;

    /** One block: what it was, and what the mode last made of it. */
    static final class Change {
        final long place;
        final int before;
        int after;
        /** Everything it has been since, only known when it was read from a file. */
        private Set<Integer> made;

        private Change(long place, int before, int after) {
            this.place = place;
            this.before = before;
            this.after = after;
        }

        private void becomes(int state) {
            after = state;
            if (made == null) made = new HashSet<>(4);
            made.add(state);
        }

        /** Was it this at some time in the round? Only for a change that was read from a file. */
        boolean was(int state) {
            return made != null && made.contains(state);
        }
    }

    private final Map<Long, Change> changes = new LinkedHashMap<>();
    private final Path file;
    private final IntFunction<String> names;
    private final Set<Integer> named = new HashSet<>();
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
        Change known = changes.get(place);
        if (known == null) changes.put(place, new Change(place, before, after));
        else known.after = after;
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
        return changes.containsKey(place);
    }

    Collection<Change> changes() {
        return changes.values();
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
    record Left(String world, Collection<Change> changes) {}

    /**
     * Reads a file back. One that breaks off in the middle, as after a crash, gives everything up to there.
     *
     * @param states finds a block's number from its words, -1 when there is no such block any more
     */
    static Left read(Path file, ToIntFunction<String> states) throws IOException {
        Map<Long, Change> changes = new LinkedHashMap<>();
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
                        if (before >= 0) changes.computeIfAbsent(place, p -> new Change(p, before, after));
                        Change known = changes.get(place);
                        if (known != null) known.becomes(after);
                    } else {
                        throw new IOException("the file is damaged");
                    }
                }
            } catch (EOFException e) {
                // The server stopped while writing this one
            }
            return new Left(world, changes.values());
        }
    }
}
