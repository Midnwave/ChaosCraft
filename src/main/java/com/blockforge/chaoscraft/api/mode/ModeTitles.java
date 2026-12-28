package com.blockforge.chaoscraft.api.mode;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** What players call each mode, from the same list the web panel uses. */
public final class ModeTitles {

    private static final Map<String, String> TITLES = read();

    private ModeTitles() {}

    /** "bluemoon" to "Blue Moon". */
    public static String of(String mode) {
        String title = TITLES.get(mode.toLowerCase(java.util.Locale.ROOT));
        if (title != null) return title;
        return mode.isEmpty() ? mode : Character.toUpperCase(mode.charAt(0)) + mode.substring(1);
    }

    private static Map<String, String> read() {
        Map<String, String> titles = new HashMap<>();
        try (InputStream in = ModeTitles.class.getResourceAsStream("/web/modes.json")) {
            if (in == null) return titles;
            JsonObject modes = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String id : modes.keySet()) {
                JsonObject mode = modes.getAsJsonObject(id);
                if (mode.has("title")) titles.put(id, mode.get("title").getAsString());
            }
        } catch (IOException | RuntimeException e) {
            // The plain names do
        }
        return titles;
    }
}
