package com.blockforge.chaoscraft.packs;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** How long a song is decides how long its part of the night is. */
class OggSoundTest {
    @TempDir
    Path folder;

    private static void page(ByteBuffer to, long samples) {
        to.put("OggS".getBytes(StandardCharsets.US_ASCII)).put((byte) 0).put((byte) 0).putLong(samples).put(new byte[13]);
    }

    private static byte[] ogg(int channels, int rate, long samples, int length) {
        ByteBuffer file = ByteBuffer.allocate(200 + length).order(ByteOrder.LITTLE_ENDIAN);
        page(file, 0);
        file.put("\u0001vorbis".getBytes(StandardCharsets.US_ASCII)).putInt(0).put((byte) channels).putInt(rate);
        page(file, samples / 2);
        file.position(200 + length - 60);
        page(file, samples);
        return file.array();
    }

    @Test
    void knowsHowLongItIs() throws IOException {
        for (int length : new int[]{0, 500, 300_000}) {
            Path file = Files.write(folder.resolve("song.ogg"), ogg(2, 48_000, 48_000L * 90 + 24_000, length));
            assertEquals(new OggSound(2, 90.5), OggSound.read(file), length + " bytes of music");
        }
        assertEquals(1, OggSound.read(Files.write(folder.resolve("scream.ogg"), ogg(1, 44_100, 44_100, 100))).channels());
    }

    @Test
    void onlyOggIsTakenForASound() throws IOException {
        assertTrue(OggSound.isOgg(ogg(1, 44_100, 10, 0)));
        assertFalse(OggSound.isOgg("ID3 an mp3".getBytes(StandardCharsets.UTF_8)));
        assertFalse(OggSound.isOgg(new byte[0]));
        for (String wrong : new String[]{"", "ID3 an mp3", "OggS but nothing else"}) {
            Path file = Files.writeString(folder.resolve("wrong.ogg"), wrong);
            assertThrows(IOException.class, () -> OggSound.read(file), wrong);
        }
    }
}
