package com.blockforge.chaoscraft.modes.bloodnight;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The eyes and the hearts, and how long what they do takes. */
class GrowthTest {
    @Test
    void anEyeIsGoneWhenItsAnimationIs() throws IOException {
        JsonObject eye = animations(Eyes.MODEL);
        assertEquals(Set.of("grow", "idle", "stare", "shriek", "burst"), eye.keySet());
        assertEquals(Eyes.OPENS, ticks(eye, "grow"));
        assertEquals(Eyes.SHRIEKS, ticks(eye, "shriek"));
        assertEquals(Eyes.BURSTS, ticks(eye, "burst"));
        assertTrue(goesOn(eye, "idle") && goesOn(eye, "stare"));
        assertFalse(goesOn(eye, "shriek") || goesOn(eye, "burst"));
    }

    @Test
    void aHeartIsDoneBeforeItBeatsAgain() throws IOException {
        JsonObject heart = animations(Hearts.MODEL);
        assertEquals(Set.of("grow", "idle", "beat", "squeezed", "wrong", "stop"), heart.keySet());
        assertEquals(Hearts.GROWS, ticks(heart, "grow"));
        assertEquals(Hearts.STOPS, ticks(heart, "stop"));
        assertEquals(Hearts.CALMS, ticks(heart, "squeezed"));
        assertEquals(Hearts.CALMS, ticks(heart, "wrong"));
        assertTrue(ticks(heart, "beat") < BloodSetting.HEART_BEAT.field().fallback() * 20);
    }

    private static int ticks(JsonObject animations, String name) {
        return (int) Math.round(animations.getAsJsonObject(name).get("length").getAsDouble() * 20);
    }

    private static boolean goesOn(JsonObject animations, String name) {
        return animations.getAsJsonObject(name).get("loop").getAsBoolean();
    }

    private static JsonObject animations(String model) throws IOException {
        assertNotNull(GrowthTest.class.getResource("/models/bloodnight/" + model + ".bbmodel"), "there is no model called " + model);
        try (InputStream in = GrowthTest.class.getResourceAsStream("/models/bloodnight/" + model + ".timing.json")) {
            assertNotNull(in, "there is no timing sheet for " + model);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("animations");
        }
    }
}
