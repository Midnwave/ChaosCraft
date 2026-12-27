package com.blockforge.chaoscraft.web;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** The panel's Updates page reads this file as it is, so a slip in it would break the page. */
class UpdateLogTest {
    @Test
    void everyEntryIsCompleteAndNewestComesFirst() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/web/updates.json")) {
            assertNotNull(in, "web/updates.json is missing");
            JsonArray updates = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("updates");
            assertFalse(updates.isEmpty());
            LocalDate newer = LocalDate.MAX;
            for (JsonElement element : updates) {
                JsonObject update = element.getAsJsonObject();
                String title = update.get("title").getAsString();
                assertFalse(title.isBlank());
                assertFalse(update.getAsJsonArray("changes").isEmpty(), title);
                LocalDate date = LocalDate.parse(update.get("date").getAsString());
                assertFalse(date.isAfter(newer), "out of order: " + title);
                newer = date;
            }
        }
    }
}
