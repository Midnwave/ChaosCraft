package com.blockforge.chaoscraft.packs;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * What an .ogg file says about itself, which is the only kind of sound Minecraft plays.
 *
 * @param channels 1 or 2. The game can only make a sound with 1 come from a place in the world
 * @param seconds  how long it plays
 */
public record OggSound(int channels, double seconds) {
    private static final byte[] PAGE = "OggS".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] VORBIS = "\u0001vorbis".getBytes(StandardCharsets.US_ASCII);
    /** The first page is much shorter than this, and the last one never longer than 65307 bytes. */
    private static final int HEAD = 4096, TAIL = 66_000;
    /** Where a page says how many samples have been played by its end. */
    private static final int SAMPLES = 6;

    public static boolean isOgg(byte[] sound) {
        return find(sound, PAGE, 0) == 0;
    }

    /** Reads only the beginning and the end of the file. */
    public static OggSound read(Path file) throws IOException {
        try (RandomAccessFile in = new RandomAccessFile(file.toFile(), "r")) {
            byte[] head = new byte[(int) Math.min(HEAD, in.length())], tail = new byte[(int) Math.min(TAIL, in.length())];
            in.readFully(head);
            in.seek(in.length() - tail.length);
            in.readFully(tail);
            return of(head, tail);
        }
    }

    /** The same for a file that has been read already. */
    public static OggSound of(byte[] sound) throws IOException {
        return of(sound, sound);
    }

    static OggSound of(byte[] head, byte[] tail) throws IOException {
        int about = find(head, VORBIS, 0);
        if (!isOgg(head) || about < 0 || about + 16 > head.length) throw new IOException("it is not an .ogg file with Vorbis sound");
        int channels = head[about + 11] & 0xFF;
        long rate = number(head, about + 12, 4);
        int last = -1;
        for (int at = 0; (at = find(tail, PAGE, at)) >= 0; at++) if (at + SAMPLES + 8 <= tail.length) last = at;
        if (rate <= 0 || last < 0) throw new IOException("it does not say how long it is");
        return new OggSound(channels, (double) number(tail, last + SAMPLES, 8) / rate);
    }

    private static long number(byte[] from, int at, int bytes) {
        long number = 0;
        for (int i = bytes - 1; i >= 0; i--) number = number << 8 | from[at + i] & 0xFF;
        return number;
    }

    private static int find(byte[] in, byte[] what, int from) {
        for (int at = from; at + what.length <= in.length; at++) {
            int same = 0;
            while (same < what.length && in[at + same] == what[same]) same++;
            if (same == what.length) return at;
        }
        return -1;
    }
}
