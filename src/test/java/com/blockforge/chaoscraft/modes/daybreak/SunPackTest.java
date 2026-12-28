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

/** The resource pack with the drawn sun and, when the server has it, the song. */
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
    void theSongGoesInWhenThereIsOne() throws IOException {
        var with = files(SunPack.build(drawn(), SONG));
        assertArrayEquals(SONG, with.get("assets/chaoscraft/sounds/daybreak.ogg"));
        JsonObject sound = json(with.get("assets/minecraft/sounds.json")).getAsJsonObject("chaoscraft.daybreak")
                .getAsJsonArray("sounds").get(0).getAsJsonObject();
        assertEquals("chaoscraft:daybreak", sound.get("name").getAsString());
        assertTrue(sound.get("stream").getAsBoolean(), "a long song is not loaded all at once");

        var without = files(SunPack.build(drawn(), null));
        assertEquals(files(drawn()).keySet(), without.keySet());
        assertEquals(without.size() + 2, with.size());
    }

    @Test
    void theSamePackIsAlwaysTheSameFile() throws IOException {
        assertArrayEquals(SunPack.build(drawn(), SONG), SunPack.build(drawn(), SONG));
    }

    @Test
    void onlyOggIsTakenForASong() {
        assertTrue(SunPack.isOgg(SONG));
        assertFalse(SunPack.isOgg("ID3 an mp3".getBytes(StandardCharsets.UTF_8)));
        assertFalse(SunPack.isOgg(new byte[0]));
    }
}
