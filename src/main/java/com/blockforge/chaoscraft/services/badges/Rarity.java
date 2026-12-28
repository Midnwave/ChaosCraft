package com.blockforge.chaoscraft.services.badges;

import net.kyori.adventure.text.format.TextColor;

import java.util.Locale;

/** How special a badge is, and the color of its rim. The colors match tools/badges/make_badges.py. */
public enum Rarity {
    COMMON("Common", 0xB9C2CB),
    UNCOMMON("Uncommon", 0x4FD06A),
    RARE("Rare", 0x4DA3FF),
    EPIC("Epic", 0xB866FF),
    LEGENDARY("Legendary", 0xFFB52E);

    private final String label;
    private final TextColor color;

    Rarity(String label, int color) {
        this.label = label;
        this.color = TextColor.color(color);
    }

    public String label() {
        return label;
    }

    public TextColor color() {
        return color;
    }

    /** How it is written in badges.yml. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The rarity with this id, or null. */
    public static Rarity byId(String id) {
        for (Rarity rarity : values()) {
            if (rarity.id().equalsIgnoreCase(id)) return rarity;
        }
        return null;
    }
}
