package com.blockforge.chaoscraft.modes.daybreak;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The resource pack with the drawn sun and, when the server has it, the music. */
class SunPackTest {
    private static final byte[] SONG = "OggS, then the music".getBytes(StandardCharsets.UTF_8);

    private static byte[] drawn() throws IOException {
        try (var in = SunPackTest.class.getResourceAsStream("/daybreak/pack.zip")) {
            assertNotNull(in, "run tools/daybreak/make_daybreak.py");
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

    private static JsonObject json(byte[] file) {
        assertNotNull(file);
        return JsonParser.parseString(new String(file, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everyFaceOfTheSunHasItsModelAndPicture() throws IOException {
        var files = files(drawn());
        assertTrue(files.containsKey("pack.mcmeta"));
        for (SunFace.Look look : SunFace.Look.values()) {
            String name = look.name().toLowerCase(Locale.ROOT);
            assertEquals("chaoscraft:item/daybreak/" + name, json(files.get("assets/chaoscraft/items/daybreak/" + name + ".json"))
                    .getAsJsonObject("model").get("model").getAsString());
            assertEquals("chaoscraft:item/daybreak/" + name, json(files.get("assets/chaoscraft/models/item/daybreak/" + name + ".json"))
                    .getAsJsonObject("textures").get("0").getAsString());
            assertTrue(files.containsKey("assets/chaoscraft/textures/item/daybreak/" + name + ".png"), name);
        }
    }

    @Test
    void theSongsGoInThatThereAre() throws IOException {
        Map<String, byte[]> songs = new TreeMap<>();
        for (String name : SunPack.SONGS) songs.put(name, (new String(SONG, StandardCharsets.UTF_8) + name).getBytes(StandardCharsets.UTF_8));
        var with = files(SunPack.build(drawn(), songs));
        for (String name : SunPack.SONGS) {
            assertArrayEquals(songs.get(name), with.get("assets/chaoscraft/sounds/" + name + ".ogg"));
            JsonObject sound = json(with.get("assets/minecraft/sounds.json")).getAsJsonObject("chaoscraft." + name)
                    .getAsJsonArray("sounds").get(0).getAsJsonObject();
            assertEquals("chaoscraft:" + name, sound.get("name").getAsString());
            assertTrue(sound.get("stream").getAsBoolean(), "a long song is not loaded all at once");
        }

        var without = files(SunPack.build(drawn(), Map.of()));
        assertEquals(files(drawn()).keySet(), without.keySet());
        assertEquals(without.size() + 1 + SunPack.SONGS.size(), with.size());

        var one = files(SunPack.build(drawn(), Map.of("daybreak", SONG)));
        assertEquals(1, json(one.get("assets/minecraft/sounds.json")).size(), "no sound without its file");
    }

    @Test
    void theSamePackIsAlwaysTheSameFile() throws IOException {
        assertArrayEquals(SunPack.build(drawn(), Map.of("daybreak", SONG)), SunPack.build(drawn(), Map.of("daybreak", SONG)));
    }

    @Test
    void onlyOggIsTakenForASong() {
        assertTrue(SunPack.isOgg(SONG));
        assertFalse(SunPack.isOgg("ID3 an mp3".getBytes(StandardCharsets.UTF_8)));
        assertFalse(SunPack.isOgg(new byte[0]));
    }
}
