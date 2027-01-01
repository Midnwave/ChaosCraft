package com.blockforge.chaoscraft.packs;

import com.blockforge.chaoscraft.packs.SoundPack.Sound;
import com.blockforge.chaoscraft.packs.SoundPack.Track;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The resource packs of the modes: what the jar has, and the sounds that are on the server. */
class SoundPackTest {
    private static final Track SONG = new Track(new Sound("hymn", true), "OggS, then the music".getBytes(StandardCharsets.UTF_8));
    private static final Track SCREAM = new Track(new Sound("scream", false), "OggS, then aaah".getBytes(StandardCharsets.UTF_8));

    private static byte[] drawn(String mode) throws IOException {
        try (var in = SoundPackTest.class.getResourceAsStream("/" + mode + "/pack.zip")) {
            assertNotNull(in, "run tools/" + mode + "/make_" + mode + ".py");
            return in.readAllBytes();
        }
    }

    private static Map<String, byte[]> files(byte[] pack) throws IOException {
        Map<String, byte[]> files = new TreeMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(pack))) {
            for (ZipEntry entry; (entry = in.getNextEntry()) != null; ) files.put(entry.getName(), in.readAllBytes());
        }
        return files;
    }

    private static JsonObject sounds(Map<String, byte[]> files) {
        return JsonParser.parseString(new String(files.get("assets/minecraft/sounds.json"), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static JsonObject sound(Map<String, byte[]> files, String name) {
        return sounds(files).getAsJsonObject("chaoscraft." + name).getAsJsonArray("sounds").get(0).getAsJsonObject();
    }

    @ParameterizedTest
    @ValueSource(strings = {"daybreak", "bloodnight", "oblivion"})
    void theSoundsGoInThatThereAre(String mode) throws IOException {
        var with = files(SoundPack.build(drawn(mode), List.of(SONG, SCREAM)));
        for (Track track : List.of(SONG, SCREAM)) {
            String name = track.sound().name();
            assertArrayEquals(track.file(), with.get("assets/chaoscraft/sounds/" + name + ".ogg"));
            assertEquals("chaoscraft:" + name, sound(with, name).get("name").getAsString());
        }
        assertTrue(sound(with, "hymn").get("stream").getAsBoolean(), "a long song is not loaded all at once");
        assertFalse(sound(with, "scream").get("stream").getAsBoolean(), "a short sound has to be there at once");
        assertTrue(sound(with, "scream").get("preload").getAsBoolean(), "also the very first time");
        assertFalse(sound(with, "hymn").get("preload").getAsBoolean());

        var without = files(SoundPack.build(drawn(mode), List.of()));
        assertEquals(files(drawn(mode)).keySet(), without.keySet());
        assertTrue(without.containsKey("pack.mcmeta"));
        assertEquals(without.size() + 3, with.size());
        assertEquals(1, sounds(files(SoundPack.build(drawn(mode), List.of(SONG)))).size(), "no sound without its file");
    }

    @Test
    void theSamePackIsAlwaysTheSameFile() throws IOException {
        assertArrayEquals(SoundPack.build(drawn("daybreak"), List.of(SONG)), SoundPack.build(drawn("daybreak"), List.of(SONG)));
    }
}
