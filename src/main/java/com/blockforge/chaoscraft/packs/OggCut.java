package com.blockforge.chaoscraft.packs;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/**
 * Lets a song begin somewhere in the middle. Nothing is encoded again, so it sounds the same: an .ogg file is a row of
 * pages, and those between the first ones, which say how to read the rest, and the wanted place are left out.
 */
final class OggCut {
    /** Where a page has its flags, the samples that have been played by its end, its number, its checksum and how many pieces it has. */
    private static final int FLAGS = 5, SAMPLES = 6, NUMBER = 18, CHECKSUM = 22, PIECES = 26, HEAD = 27;
    /** The flag of a page that begins in the middle of a packet. */
    private static final int CONTINUED = 1;
    /** A piece of this length is not the last one of its packet. */
    private static final int FULL = 255;
    /** So many packets at the beginning of the file say how to read the rest. */
    private static final int SETUP = 3;
    private static final int[] CHECKS = checks();

    private OggCut() {}

    /**
     * The song from some place on.
     *
     * @param share where it is to begin, from 0 to 1. It begins there or a fraction of a second later
     * @return the new file, or null when the song cannot be cut there
     */
    static byte[] from(byte[] song, double share) {
        List<ByteBuffer> pages = pages(song);
        int first = 0;
        for (int packets = 0; packets < SETUP; first++) {
            if (first == pages.size()) return null;
            packets += finished(pages.get(first));
        }
        long wanted = 0;
        for (ByteBuffer page : pages) wanted = Math.max(wanted, (long) (page.getLong(SAMPLES) * share));
        long before = 0;
        int cut = first;
        while (cut < pages.size() && (before < wanted || (pages.get(cut).get(FLAGS) & CONTINUED) != 0)) {
            before = Math.max(before, pages.get(cut++).getLong(SAMPLES));
        }
        if (cut >= pages.size()) return null;
        ByteArrayOutputStream rest = new ByteArrayOutputStream(song.length);
        for (int i = 0; i < first; i++) rest.writeBytes(pages.get(i).array());
        for (int i = cut; i < pages.size(); i++) {
            ByteBuffer page = pages.get(i);
            page.putInt(NUMBER, first + i - cut);
            // A page on which no packet ends says -1
            if (page.getLong(SAMPLES) >= 0) page.putLong(SAMPLES, page.getLong(SAMPLES) - before);
            page.putInt(CHECKSUM, 0).putInt(CHECKSUM, checksum(page.array()));
            rest.writeBytes(page.array());
        }
        return rest.toByteArray();
    }

    private static List<ByteBuffer> pages(byte[] file) {
        List<ByteBuffer> pages = new ArrayList<>();
        for (int at = 0; at + HEAD <= file.length && file[at] == 'O' && file[at + 1] == 'g' && file[at + 2] == 'g' && file[at + 3] == 'S'; ) {
            int pieces = file[at + PIECES] & 0xFF, length = HEAD + pieces;
            for (int i = 0; i < pieces && at + HEAD + i < file.length; i++) length += file[at + HEAD + i] & 0xFF;
            if (at + length > file.length) break;
            byte[] page = new byte[length];
            System.arraycopy(file, at, page, 0, length);
            pages.add(ByteBuffer.wrap(page).order(ByteOrder.LITTLE_ENDIAN));
            at += length;
        }
        return pages;
    }

    /** How many packets end on a page. */
    private static int finished(ByteBuffer page) {
        int packets = 0;
        for (int i = 0; i < (page.get(PIECES) & 0xFF); i++) if ((page.get(HEAD + i) & 0xFF) < FULL) packets++;
        return packets;
    }

    static int checksum(byte[] page) {
        int sum = 0;
        for (byte part : page) sum = sum << 8 ^ CHECKS[sum >>> 24 ^ part & 0xFF];
        return sum;
    }

    /** The checksum of .ogg files is a CRC with 32 bits that starts at 0 and turns nothing around. */
    private static int[] checks() {
        int[] checks = new int[256];
        for (int i = 0; i < checks.length; i++) {
            int check = i << 24;
            for (int bit = 0; bit < 8; bit++) check = check << 1 ^ (check < 0 ? 0x04C11DB7 : 0);
            checks[i] = check;
        }
        return checks;
    }
}
