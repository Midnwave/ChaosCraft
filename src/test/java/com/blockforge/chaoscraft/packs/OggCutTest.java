package com.blockforge.chaoscraft.packs;

import com.blockforge.chaoscraft.packs.SoundPack.Sound;
import com.blockforge.chaoscraft.packs.SoundPack.Track;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** A song that begins in the middle: the pages in between are gone, and the rest still belongs together. */
class OggCutTest {
    private static final int RATE = 1000, STREAM = 77;

    /** One page as it is in a file. @param packet what is on it, as one packet @param open the packet goes on on the next page */
    private static byte[] page(int number, long samples, int flags, boolean open, byte[]... packets) {
        ByteArrayOutputStream pieces = new ByteArrayOutputStream(), body = new ByteArrayOutputStream();
        for (int i = 0; i < packets.length; i++) {
            for (int left = packets[i].length; left >= 0; left -= 255) {
                if (left == 0 && open && i == packets.length - 1) break;
                pieces.write(Math.min(left, 255));
            }
            body.writeBytes(packets[i]);
        }
        ByteBuffer page = ByteBuffer.allocate(27 + pieces.size() + body.size()).order(ByteOrder.LITTLE_ENDIAN);
        page.put("OggS".getBytes(StandardCharsets.US_ASCII)).put((byte) 0).put((byte) flags).putLong(samples).putInt(STREAM).putInt(number).putInt(0);
        page.put((byte) pieces.size()).put(pieces.toByteArray()).put(body.toByteArray());
        page.putInt(22, OggCut.checksum(page.array()));
        return page.array();
    }

    private static byte[] head() {
        ByteBuffer head = ByteBuffer.allocate(30).order(ByteOrder.LITTLE_ENDIAN);
        return head.put("\u0001vorbis".getBytes(StandardCharsets.US_ASCII)).putInt(0).put((byte) 2).putInt(RATE).array();
    }

    /** A song of ten seconds, half a second on each page, and what is on each of them says which it is. */
    private static byte[] song() {
        ByteArrayOutputStream song = new ByteArrayOutputStream();
        song.writeBytes(page(0, 0, 2, false, head()));
        // The other two that say how to read it, on two pages
        song.writeBytes(page(1, -1, 0, true, "comment".getBytes(StandardCharsets.UTF_8), new byte[510]));
        song.writeBytes(page(2, 0, 1, false, new byte[30]));
        for (int i = 1; i <= 20; i++) {
            // In the middle there is a packet that is too long for one page
            boolean open = i == 10, goesOn = i == 11;
            song.writeBytes(page(i + 2, i * 500L, (goesOn ? 1 : 0) | (i == 20 ? 4 : 0), open, ("piece " + i).getBytes(StandardCharsets.UTF_8), new byte[open ? 255 : 40]));
        }
        return song.toByteArray();
    }

    private static List<ByteBuffer> pages(byte[] file) {
        List<ByteBuffer> pages = new ArrayList<>();
        for (int at = 0; at < file.length; ) {
            int pieces = file[at + 26] & 0xFF, length = 27 + pieces;
            for (int i = 0; i < pieces; i++) length += file[at + 27 + i] & 0xFF;
            ByteBuffer page = ByteBuffer.allocate(length).order(ByteOrder.LITTLE_ENDIAN);
            page.put(file, at, length);
            pages.add(page);
            at += length;
        }
        return pages;
    }

    private static String text(ByteBuffer page) {
        return new String(page.array(), StandardCharsets.ISO_8859_1);
    }

    @Test
    void goesOnWhereItShould() throws IOException {
        byte[] song = song(), rest = OggCut.from(song, 0.3);
        assertNotNull(rest);
        List<ByteBuffer> pages = pages(rest);
        // Three pages that say how to read it, and those from the seventh one on
        assertEquals(3 + 14, pages.size());
        for (int i = 0; i < 3; i++) assertArrayEquals(pages(song).get(i).array(), pages.get(i).array());
        assertTrue(text(pages.get(3)).contains("piece 7"));
        assertEquals(new OggSound(2, 7), OggSound.of(rest, rest));
        for (int i = 0; i < pages.size(); i++) {
            ByteBuffer page = pages.get(i);
            assertEquals(i, page.getInt(18), "the pages are not counted right");
            int sum = page.getInt(22);
            assertEquals(sum, OggCut.checksum(page.putInt(22, 0).array()), "the checksum of page " + i + " is wrong");
        }
        assertEquals(4, pages.getLast().get(5), "the last page still says that it is the last");
    }

    /** What goes on from the page before cannot be the beginning. */
    @Test
    void neverBeginsInTheMiddleOfAPacket() {
        List<ByteBuffer> pages = pages(OggCut.from(song(), 0.5));
        assertTrue(text(pages.get(3)).contains("piece 12"));
        assertEquals(500, pages.get(3).getLong(6));
    }

    @Test
    void whatCannotBeCutIsLeftOut() {
        assertNull(OggCut.from(new byte[0], 0.5));
        assertNull(OggCut.from("ID3 an mp3".getBytes(StandardCharsets.UTF_8), 0.5));
        assertNull(OggCut.from(page(0, 0, 2, false, head()), 0.5));
        assertNull(OggCut.from(song(), 1), "there is nothing after the end");
        assertArrayEquals(song(), OggCut.from(song(), 0));
    }

    @Test
    void thePackHasThePartsOfASong() {
        List<Track> tracks = new ArrayList<>();
        SoundPack.add(tracks, new Sound("hymn", true, List.of(30, 100)), song());
        SoundPack.add(tracks, new Sound("scream", false), song());
        assertEquals(List.of("hymn", "hymn_30", "scream"), tracks.stream().map(track -> track.sound().name()).toList());
        assertTrue(tracks.get(1).sound().song());
        assertArrayEquals(OggCut.from(song(), 0.3), tracks.get(1).file());
    }

    /** As it is worked out everywhere else: the first page of an empty stream of libogg. */
    @Test
    void theChecksumIsTheOneOfOgg() {
        assertEquals(0, OggCut.checksum(new byte[27]));
        assertEquals(0x04C11DB7, OggCut.checksum(new byte[]{1}));
        assertEquals(0x89A1897F, OggCut.checksum("123456789".getBytes(StandardCharsets.US_ASCII)));
    }
}
