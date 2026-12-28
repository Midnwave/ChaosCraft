package com.blockforge.chaoscraft.services.badges;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The drawn badge pictures. {@code tools/badges/make_badges.py} makes them all: the pack players get,
 * the list read here and the sheet the web panel shows.
 */
public final class BadgeIcons {

    /**
     * @param item stands in for the picture when a player does not have the pack
     * @param row  where it is in the sheet and in the font
     */
    public record Icon(String id, String name, Material item, int row) {}

    /** The first letter of the font; each picture has one per rarity and one greyed out. */
    private static final int FIRST_LETTER = 0xF4C00;
    private static final int LOOKS = Rarity.values().length + 1;

    private final Map<String, Icon> icons;

    private BadgeIcons(Map<String, Icon> icons) {
        this.icons = Collections.unmodifiableMap(icons);
    }

    public static BadgeIcons read() throws IOException {
        try (InputStream in = BadgeIcons.class.getResourceAsStream("/badges/icons.json")) {
            if (in == null) throw new IOException("badges/icons.json is not in the jar");
            Map<String, Icon> icons = new LinkedHashMap<>();
            for (JsonElement element : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonArray()) {
                JsonObject icon = element.getAsJsonObject();
                String id = icon.get("id").getAsString();
                icons.put(id, new Icon(id, icon.get("name").getAsString(),
                        Material.valueOf(icon.get("item").getAsString()), icons.size()));
            }
            return new BadgeIcons(icons);
        }
    }

    public Set<String> ids() {
        return icons.keySet();
    }

    public Collection<Icon> all() {
        return icons.values();
    }

    public Icon get(String id) {
        return icons.get(id);
    }

    /** The picture as a letter, for chat and the tab list. */
    public static String letter(Icon icon, Rarity rarity) {
        return Character.toString(FIRST_LETTER + icon.row() * LOOKS + rarity.ordinal());
    }

    /** The picture as an item. @param rarity null for the greyed out one */
    public static NamespacedKey model(Icon icon, Rarity rarity) {
        return new NamespacedKey("chaoscraft", "badge/" + icon.id() + "_" + (rarity == null ? "locked" : rarity.id()));
    }
}
