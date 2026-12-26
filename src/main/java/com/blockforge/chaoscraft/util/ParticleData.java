package com.blockforge.chaoscraft.util;

import org.bukkit.Color;
import org.bukkit.Particle;

/**
 * Some particles refuse to spawn without extra data on newer Minecraft versions.
 * Helpers that accept any {@link Particle} pass this as the data argument.
 */
public final class ParticleData {

    private ParticleData() {}

    /** Default data for particles that require it, or null for particles that take none. */
    public static Object of(Particle particle) {
        return switch (particle) {
            case FLASH -> Color.WHITE;
            case DRAGON_BREATH -> 1.0f;
            default -> null;
        };
    }
}
