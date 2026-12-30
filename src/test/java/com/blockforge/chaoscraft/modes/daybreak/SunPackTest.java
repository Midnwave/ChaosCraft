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

/** What is drawn for Daybreak. */
class SunPackTest {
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

    /** The fog and the light of the mode would give it another colour all the time, so it is drawn without them. */
    @Test
    void theSunAlwaysHasTheColoursItWasDrawnWith() throws IOException {
        var files = files(drawn());
        JsonObject overlay = json(files.get("pack.mcmeta")).getAsJsonObject("overlays").getAsJsonArray("entries").get(0).getAsJsonObject();
        assertEquals(84, overlay.get("max_format").getAsInt(), "another version of the game may draw items in another way");
        String shader = new String(files.get(overlay.get("directory").getAsString() + "/assets/minecraft/shaders/core/item.fsh"), StandardCharsets.UTF_8);
        assertTrue(shader.contains("251.0") && shader.contains("ivec3(1, 2, 3)") && shader.contains("vec3(188.0, 74.0, 23.0)"));
        int glow = 0xBC4A17;
        for (SunFace.Look look : SunFace.Look.values()) {
            var picture = javax.imageio.ImageIO.read(new ByteArrayInputStream(
                    files.get("assets/chaoscraft/textures/item/daybreak/" + look.name().toLowerCase(Locale.ROOT) + ".png")));
            assertEquals(8 * picture.getWidth(), picture.getHeight(), "it moves");
            for (int y = 0; y < picture.getHeight(); y++) {
                for (int x = 0; x < picture.getWidth(); x++) {
                    int pixel = picture.getRGB(x, y), alpha = pixel >>> 24;
                    assertTrue(alpha == 0 || alpha == 251 && (pixel & 0x070707) == 0x010203 || alpha < 127 && (pixel & 0xFFFFFF) == glow,
                            look + " has a pixel the shader does not know");
                }
            }
        }
    }
}
